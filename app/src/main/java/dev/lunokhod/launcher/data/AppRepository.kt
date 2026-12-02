package dev.lunokhod.launcher.data

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

@Immutable
data class AppEntry(
    val componentKey: String,
    val componentName: ComponentName,
    val packageName: String,
    val originalLabel: String,
    val displayLabel: String,
    val searchKey: String,
    val sectionChar: Char,
    val userHandle: UserHandle,
    val isWorkProfile: Boolean
)

@Immutable
data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val shortLabel: String,
    val longLabel: String,
    val shortcutInfo: ShortcutInfo
)

class AppRepository(private val context: Context) {

    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _rawApps = MutableStateFlow<List<AppEntry>>(emptyList())
    val rawApps: StateFlow<List<AppEntry>> = _rawApps.asStateFlow()

    private val _packageChangeCounter = MutableStateFlow(0)
    val packageChangeCounter: StateFlow<Int> = _packageChangeCounter.asStateFlow()

    private val activityInfoMap = HashMap<String, LauncherActivityInfo>()

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = notifyChanged()
        override fun onPackageAdded(packageName: String, user: UserHandle) = notifyChanged()
        override fun onPackageChanged(packageName: String, user: UserHandle) = notifyChanged()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = notifyChanged()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = notifyChanged()
    }

    init {
        runCatching { launcherApps.registerCallback(callback) }
        refreshApps()
    }

    private fun notifyChanged() {
        _packageChangeCounter.value = _packageChangeCounter.value + 1
        refreshApps()
    }

    fun refreshApps() {
        scope.launch {
            val loaded = queryAllLaunchableApps()
            _rawApps.value = loaded
        }
    }

    private suspend fun queryAllLaunchableApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val myUser = Process.myUserHandle()
        val profiles = runCatching { userManager.userProfiles }.getOrDefault(listOf(myUser))
        val collator = Collator.getInstance(Locale.getDefault()).apply {
            strength = Collator.PRIMARY
        }

        val freshInfoMap = HashMap<String, LauncherActivityInfo>(256)
        val entries = mutableListOf<AppEntry>()

        for (profile in profiles) {
            val activities = runCatching {
                launcherApps.getActivityList(null, profile)
            }.getOrDefault(emptyList())

            for (info in activities) {
                val component = info.componentName
                if (isLauncherPackage(component.packageName, context.packageName)) continue

                val key = buildComponentKey(component, profile, myUser)
                val label = info.label?.toString()?.trim().orEmpty().ifBlank { component.packageName }
                freshInfoMap[key] = info

                entries.add(
                    AppEntry(
                        componentKey = key,
                        componentName = component,
                        packageName = component.packageName,
                        originalLabel = label,
                        displayLabel = label,
                        searchKey = normalizeForSearch(label),
                        sectionChar = sectionLetterFor(label),
                        userHandle = profile,
                        isWorkProfile = profile != myUser
                    )
                )
            }
        }

        synchronized(activityInfoMap) {
            activityInfoMap.clear()
            activityInfoMap.putAll(freshInfoMap)
        }

        entries.sortedWith { a, b -> collator.compare(a.displayLabel, b.displayLabel) }
    }

    fun getBadgedDrawable(componentKey: String): Drawable? {
        val info = synchronized(activityInfoMap) { activityInfoMap[componentKey] }
        if (info != null) {
            return runCatching { info.getBadgedIcon(0) }.getOrNull()
        }
        return null
    }

    fun launchApp(entry: AppEntry, sourceView: android.view.View? = null, sourceBounds: Rect? = null): Boolean {
        return runCatching {
            val opts = if (sourceView != null && sourceBounds != null) {
                ActivityOptions.makeClipRevealAnimation(
                    sourceView,
                    sourceBounds.left,
                    sourceBounds.top,
                    sourceBounds.width().coerceAtLeast(1),
                    sourceBounds.height().coerceAtLeast(1)
                ).toBundle()
            } else null

            launcherApps.startMainActivity(entry.componentName, entry.userHandle, sourceBounds, opts)
            true
        }.getOrElse {
            runCatching {
                val launch = context.packageManager.getLaunchIntentForPackage(entry.packageName)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (launch != null) {
                    context.startActivity(launch)
                    true
                } else false
            }.getOrDefault(false)
        }
    }

    fun launchClockApp(): Boolean {
        val intents = listOf(
            Intent("android.intent.action.SHOW_ALARMS"),
            Intent(Intent.ACTION_MAIN).apply {
                component = ComponentName("com.google.android.deskclock", "com.android.deskclock.DeskClock")
            }
        )
        for (intent in intents) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val ok = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }

    fun launchCalendarApp(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_CALENDAR)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    suspend fun getShortcutsForApp(entry: AppEntry): List<AppShortcutItem> = withContext(Dispatchers.IO) {
        if (!launcherApps.hasShortcutHostPermission()) return@withContext emptyList()
        runCatching {
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(entry.packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            launcherApps.getShortcuts(query, entry.userHandle)
                .orEmpty()
                .filter { it.isEnabled }
                .take(5)
                .map { s ->
                    AppShortcutItem(
                        id = s.id,
                        packageName = s.`package`,
                        shortLabel = s.shortLabel?.toString().orEmpty().ifBlank { s.id },
                        longLabel = s.longLabel?.toString().orEmpty().ifBlank { s.shortLabel?.toString().orEmpty() },
                        shortcutInfo = s
                    )
                }
        }.getOrDefault(emptyList())
    }

    fun getShortcutIcon(shortcut: AppShortcutItem): Drawable? {
        return loadShortcutIcon(shortcut.shortcutInfo)
            ?: getShortcutAppIcon(shortcut.packageName, shortcut.shortcutInfo.userHandle)
    }

    fun getShortcutIcon(shortcut: PopupShortcutRef): Drawable? {
        val user = Process.myUserHandle()
        val info = runCatching {
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(shortcut.packageName)
                setShortcutIds(listOf(shortcut.shortcutId))
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            launcherApps.getShortcuts(query, user)?.firstOrNull()
        }.getOrNull()
        return info?.let(::loadShortcutIcon) ?: getShortcutAppIcon(shortcut.packageName, user)
    }

    private fun loadShortcutIcon(info: ShortcutInfo): Drawable? = runCatching {
        launcherApps.getShortcutIconDrawable(info, context.resources.displayMetrics.densityDpi)
    }.getOrNull()

    private fun getShortcutAppIcon(packageName: String, user: UserHandle): Drawable? = runCatching {
        launcherApps.getActivityList(packageName, user).firstOrNull()
            ?.getBadgedIcon(context.resources.displayMetrics.densityDpi)
    }.getOrNull() ?: runCatching {
        context.packageManager.getApplicationIcon(packageName)
    }.getOrNull()

    fun launchShortcut(shortcut: AppShortcutItem): Boolean {
        return runCatching {
            launcherApps.startShortcut(shortcut.shortcutInfo, null, null)
            true
        }.getOrDefault(false)
    }

    fun launchShortcutRef(ref: PopupShortcutRef): Boolean {
        return runCatching {
            launcherApps.startShortcut(
                ref.packageName,
                ref.shortcutId,
                null,
                null,
                Process.myUserHandle()
            )
            true
        }.getOrDefault(false)
    }

    suspend fun getAllShortcutsForPackages(packages: List<String>): List<AppShortcutItem> = withContext(Dispatchers.IO) {
        if (!launcherApps.hasShortcutHostPermission()) return@withContext emptyList()
        val user = Process.myUserHandle()
        buildList {
            for (pkg in packages.distinct()) {
                runCatching {
                    val query = LauncherApps.ShortcutQuery().apply {
                        setPackage(pkg)
                        setQueryFlags(
                            LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                                LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                                LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                        )
                    }
                    launcherApps.getShortcuts(query, user)
                        .orEmpty()
                        .filter { it.isEnabled }
                        .take(5)
                        .forEach { s ->
                            add(
                                AppShortcutItem(
                                    id = s.id,
                                    packageName = s.`package`,
                                    shortLabel = s.shortLabel?.toString().orEmpty().ifBlank { s.id },
                                    longLabel = s.longLabel?.toString().orEmpty().ifBlank { s.shortLabel?.toString().orEmpty() },
                                    shortcutInfo = s
                                )
                            )
                        }
                }
            }
        }
    }

    fun openAppInfo(entry: AppEntry) {
        runCatching {
            launcherApps.startAppDetailsActivity(entry.componentName, entry.userHandle, null, null)
        }.onFailure {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", entry.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun requestUninstall(entry: AppEntry) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", entry.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun suggestDefaultFavorites(apps: List<AppEntry>): List<String> {
        val preferredKeywords = listOf(
            listOf("dialer", "phone", "telefon"),
            listOf("messaging", "messages", "wiadomo", "whatsapp", "telegram", "signal"),
            listOf("chrome", "firefox", "browser", "brave", "vivaldi", "helium"),
            listOf("camera", "aparat"),
            listOf("photos", "gallery", "galeria"),
            listOf("settings", "ustawienia")
        )
        val picked = mutableListOf<String>()
        for (group in preferredKeywords) {
            val match = apps.firstOrNull { app ->
                app.componentKey !in picked && group.any { kw ->
                    app.packageName.lowercase().contains(kw) || app.originalLabel.lowercase().contains(kw)
                }
            }
            if (match != null) picked.add(match.componentKey)
        }
        if (picked.size < 5) {
            for (app in apps) {
                if (app.componentKey !in picked) {
                    picked.add(app.componentKey)
                    if (picked.size >= 6) break
                }
            }
        }
        return picked
    }

    fun openHomeLauncherSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun isDefaultLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.resolveActivity(
                    intent,
                    android.content.pm.PackageManager.ResolveInfoFlags.of(android.content.pm.PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.resolveActivity(intent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
            }
        }.getOrNull()
        return resolved?.activityInfo?.packageName == context.packageName
    }

    companion object {
        /** Exclude both installed build variants, including entries from other profiles. */
        fun isLauncherPackage(packageName: String, applicationId: String): Boolean {
            val releaseId = applicationId.removeSuffix(".debug")
            return packageName == releaseId || packageName == "$releaseId.debug"
        }

        fun buildComponentKey(component: ComponentName, profile: UserHandle, myUser: UserHandle): String {
            val base = "${component.packageName}/${component.className}"
            return if (profile == myUser) base else "$base#${profile.hashCode()}"
        }

        fun normalizeForSearch(input: String): String {
            val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
            return decomposed
                .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
                .replace('ł', 'l')
                .replace('Ł', 'L')
                .lowercase(Locale.ROOT)
                .trim()
        }

        fun sectionLetterFor(label: String): Char {
            val normalized = normalizeForSearch(label)
            val first = normalized.firstOrNull { it.isLetterOrDigit() } ?: return '#'
            return if (first in 'a'..'z') first.uppercaseChar() else '#'
        }
    }
}
