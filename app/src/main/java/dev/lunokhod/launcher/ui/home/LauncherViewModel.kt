package dev.lunokhod.launcher.ui.home

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.lunokhod.launcher.LunokhodApp
import dev.lunokhod.launcher.data.AppEntry
import dev.lunokhod.launcher.data.AppNotificationSummary
import dev.lunokhod.launcher.data.AppPopupData
import dev.lunokhod.launcher.data.AppRepository
import dev.lunokhod.launcher.data.AppShortcutItem
import dev.lunokhod.launcher.data.ClockConfig
import dev.lunokhod.launcher.data.ClockStyle
import dev.lunokhod.launcher.data.CustomFontEntry
import dev.lunokhod.launcher.data.FeelConfig
import dev.lunokhod.launcher.data.FontConfig
import dev.lunokhod.launcher.data.IconConfig
import dev.lunokhod.launcher.data.IconPackInfo
import dev.lunokhod.launcher.data.LauncherConfig
import dev.lunokhod.launcher.data.NotificationBridge
import dev.lunokhod.launcher.data.NotificationItem
import dev.lunokhod.launcher.data.NowPlayingState
import dev.lunokhod.launcher.data.PopupFolder
import dev.lunokhod.launcher.data.PopupShortcutRef
import dev.lunokhod.launcher.data.PopupWidgetSpec
import dev.lunokhod.launcher.data.SystemStatus
import dev.lunokhod.launcher.data.ThemeConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale
import java.util.UUID

@Immutable
sealed interface HomeFavoriteItem {
    val stableKey: String

    @Immutable
    data class App(val entry: AppEntry) : HomeFavoriteItem {
        override val stableKey: String get() = "fav_app_${entry.componentKey}"
    }

    @Immutable
    data class Folder(
        val folder: PopupFolder,
        val resolvedApps: List<AppEntry>
    ) : HomeFavoriteItem {
        override val stableKey: String get() = "fav_folder_${folder.id}"
    }
}

@Immutable
sealed interface DrawerEntry {
    val stableKey: String
    val sortLabel: String
    val sectionChar: Char

    @Immutable
    data class App(val entry: AppEntry) : DrawerEntry {
        override val stableKey: String get() = "all_app_${entry.componentKey}"
        override val sortLabel: String get() = entry.displayLabel
        override val sectionChar: Char get() = entry.sectionChar
    }

    @Immutable
    data class Folder(
        val folder: PopupFolder,
        val resolvedApps: List<AppEntry>
    ) : DrawerEntry {
        override val stableKey: String get() = "all_folder_${folder.id}"
        override val sortLabel: String get() = folder.name
        override val sectionChar: Char get() = AppRepository.sectionLetterFor(folder.name)
    }
}

@Immutable
data class LauncherUiState(
    val config: LauncherConfig = LauncherConfig(),
    val allVisibleApps: List<AppEntry> = emptyList(),
    val appsByKey: Map<String, AppEntry> = emptyMap(),
    val favoriteItems: List<HomeFavoriteItem> = emptyList(),
    val hiddenApps: List<AppEntry> = emptyList(),
    val sectionOrder: List<Char> = listOf('★'),
    val drawerBySection: Map<Char, List<DrawerEntry>> = emptyMap(),
    val iconPacks: List<IconPackInfo> = emptyList(),
    val notifications: Map<String, AppNotificationSummary> = emptyMap()
)

@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as LunokhodApp
    val preferences = app.preferences
    val appRepository = app.appRepository
    val iconPackManager = app.iconPackManager
    val fontManager = app.fontManager
    val widgetHostManager = app.widgetHostManager
    private val statusProvider = app.systemStatusProvider

    private val _iconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())

    private val _homeResetSignal = MutableStateFlow(0)
    val homeResetSignal: StateFlow<Int> = _homeResetSignal.asStateFlow()

    val configFlow: StateFlow<LauncherConfig> = preferences.configFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherConfig())

    /** Isolated clock/status stream so 1s/1m ticks NEVER recompose the app list or alphabet rail. */
    val statusFlow: StateFlow<SystemStatus> = configFlow
        .map { cfg ->
            cfg.clock.showSeconds ||
                cfg.clock.style == ClockStyle.KINETIC_WAVE ||
                cfg.clock.style == ClockStyle.SCALLOP_ANALOG
        }
        .distinctUntilChanged()
        .flatMapLatest { highFreq -> statusProvider.observeStatus(highFrequency = highFreq) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), statusProvider.snapshot())

    /** Isolated media stream so media updates only touch the clock header. */
    val nowPlayingFlow: StateFlow<NowPlayingState?> = NotificationBridge.nowPlaying

    /** Full active notification details for Niagara Pro Pop-ups. */
    val notificationsDetailFlow: StateFlow<Map<String, List<NotificationItem>>> =
        NotificationBridge.notificationsDetailByPackage

    private val decoratedAppsFlow = combine(
        appRepository.rawApps,
        configFlow
    ) { raw, cfg ->
        val collator = Collator.getInstance(Locale.getDefault()).apply {
            strength = Collator.PRIMARY
        }
        val customLabels = cfg.feel.customLabels
        val decorated = raw.map { entry ->
            val override = customLabels[entry.componentKey]
            if (!override.isNullOrBlank()) {
                entry.copy(
                    displayLabel = override,
                    searchKey = AppRepository.normalizeForSearch(override),
                    sectionChar = AppRepository.sectionLetterFor(override)
                )
            } else entry
        }.sortedWith { a, b -> collator.compare(a.displayLabel, b.displayLabel) }

        val hiddenSet = cfg.feel.hiddenApps
        val visible = decorated.filter { it.componentKey !in hiddenSet }
        val hidden = decorated.filter { it.componentKey in hiddenSet }

        val byKey = visible.associateBy { it.componentKey }
        val foldersById = cfg.popups.folders.associateBy { it.id }

        // Build interleaved Favorites list (pinned apps + pop-up folders in exact user order)
        val favItems = cfg.feel.favorites.mapNotNull { key ->
            if (PopupFolder.isFolderFavoriteKey(key)) {
                val folder = foldersById[PopupFolder.extractFolderId(key)]
                if (folder != null) {
                    HomeFavoriteItem.Folder(
                        folder = folder,
                        resolvedApps = folder.appKeys.mapNotNull { byKey[it] }
                    )
                } else null
            } else {
                byKey[key]?.let { HomeFavoriteItem.App(it) }
            }
        }

        // Apps hidden inside App-List folders (Niagara Pro clean drawer option)
        val hiddenByFolders = cfg.popups.folders
            .filter { it.showInAppList && it.hideAppsFromAppList }
            .flatMap { it.appKeys }
            .toSet()

        // Build Alphabetical Drawer entries mixing apps + folders with showInAppList=true
        val drawerEntries = buildList {
            for (item in visible) {
                if (item.componentKey !in hiddenByFolders) {
                    add(DrawerEntry.App(item))
                }
            }
            for (folder in cfg.popups.folders) {
                if (folder.showInAppList) {
                    add(
                        DrawerEntry.Folder(
                            folder = folder,
                            resolvedApps = folder.appKeys.mapNotNull { byKey[it] }
                        )
                    )
                }
            }
        }.sortedWith { a, b -> collator.compare(a.sortLabel, b.sortLabel) }

        val grouped = linkedMapOf<Char, MutableList<DrawerEntry>>()
        for (entry in drawerEntries) {
            grouped.getOrPut(entry.sectionChar) { mutableListOf() }.add(entry)
        }
        val sortedSectionKeys = grouped.keys.sortedWith(
            compareBy<Char> { if (it == '#') 1 else 0 }.thenBy { it }
        )
        val sections = buildList {
            add('★')
            addAll(sortedSectionKeys)
        }

        AppsProjection(
            visible = visible,
            byKey = byKey,
            favorites = favItems,
            hidden = hidden,
            sections = sections,
            drawerBySection = sortedSectionKeys.associateWith { grouped[it].orEmpty() }
        )
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        configFlow,
        decoratedAppsFlow,
        _iconPacks,
        NotificationBridge.notificationsByPackage
    ) { cfg, proj, packs, notifs ->
        LauncherUiState(
            config = cfg,
            allVisibleApps = proj.visible,
            appsByKey = proj.byKey,
            favoriteItems = proj.favorites,
            hiddenApps = proj.hidden,
            sectionOrder = proj.sections,
            drawerBySection = proj.drawerBySection,
            iconPacks = packs,
            notifications = notifs
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LauncherUiState())

    init {
        refreshIconPacks()

        viewModelScope.launch {
            appRepository.packageChangeCounter.collect { counter ->
                if (counter > 0) {
                    iconPackManager.clearCache()
                    refreshIconPacks()
                }
            }
        }

        // First-run smart favorite seeding — awaits real persisted DataStore (never fake StateFlow initial default!)
        viewModelScope.launch {
            val persisted = preferences.configFlow.first()
            if (!persisted.feel.favoritesInitialized) {
                val apps = appRepository.rawApps.first { it.isNotEmpty() }
                val seeded = appRepository.suggestDefaultFavorites(apps)
                preferences.updateFeel { feel ->
                    if (feel.favoritesInitialized) feel
                    else feel.copy(
                        favorites = seeded,
                        favoritesInitialized = true
                    )
                }
            }
        }
    }

    fun prewarmIcons(containerBgArgb: Int, monochromeTintArgb: Int) {
        val apps = uiState.value.allVisibleApps
        val cfg = configFlow.value
        if (apps.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            for (entry in apps) {
                iconPackManager.loadAppIcon(
                    componentName = entry.componentName,
                    fallbackDrawable = { appRepository.getBadgedDrawable(entry.componentKey) },
                    iconPackPackage = cfg.icons.iconPackPackage,
                    perAppOverride = cfg.feel.customIconOverrides[entry.componentKey],
                    styleMode = cfg.icons.styleMode,
                    iconShape = cfg.icons.shape,
                    containerBgArgb = containerBgArgb,
                    monochromeTintArgb = monochromeTintArgb
                )
            }
        }
    }

    fun onHomeButtonPressed() {
        _homeResetSignal.value = _homeResetSignal.value + 1
    }

    fun refreshIconPacks() {
        viewModelScope.launch {
            _iconPacks.value = iconPackManager.discoverIconPacks()
        }
    }

    fun selectIconPack(packageName: String?) {
        viewModelScope.launch {
            iconPackManager.clearCache()
            preferences.updateIcons { it.copy(iconPackPackage = packageName) }
        }
    }

    fun updateClock(transform: (ClockConfig) -> ClockConfig) {
        viewModelScope.launch { preferences.updateClock(transform) }
    }

    fun updateHomeWidgets(widgets: List<PopupWidgetSpec>) {
        viewModelScope.launch { preferences.updateHomeWidgets { widgets } }
    }

    fun updateFont(transform: (FontConfig) -> FontConfig) {
        viewModelScope.launch { preferences.updateFont(transform) }
    }

    fun updateIcons(transform: (IconConfig) -> IconConfig) {
        viewModelScope.launch {
            iconPackManager.clearCache()
            preferences.updateIcons(transform)
        }
    }

    fun updateTheme(transform: (ThemeConfig) -> ThemeConfig) {
        viewModelScope.launch { preferences.updateTheme(transform) }
    }

    fun updateFeel(transform: (FeelConfig) -> FeelConfig) {
        viewModelScope.launch { preferences.updateFeel(transform) }
    }

    fun toggleFavorite(favoriteKey: String) {
        viewModelScope.launch {
            preferences.updateFeel { feel ->
                val list = feel.favorites.toMutableList()
                if (favoriteKey in list) list.remove(favoriteKey)
                else list.add(favoriteKey)
                feel.copy(favorites = list)
            }
        }
    }

    fun moveFavorite(favoriteKey: String, delta: Int) {
        viewModelScope.launch {
            preferences.updateFeel { feel ->
                val list = feel.favorites.toMutableList()
                val idx = list.indexOf(favoriteKey)
                val target = idx + delta
                if (idx >= 0 && target in list.indices) {
                    val item = list.removeAt(idx)
                    list.add(target, item)
                }
                feel.copy(favorites = list)
            }
        }
    }

    // --- Niagara Pro Pop-up Folders & App Pop-ups CRUD ---

    fun createPopupFolder(
        name: String = "New Folder",
        initialAppKeys: List<String> = emptyList(),
        pinToFavorites: Boolean = true
    ): PopupFolder {
        val folder = PopupFolder(
            id = UUID.randomUUID().toString().take(8),
            name = name,
            appKeys = initialAppKeys.distinct()
        )
        viewModelScope.launch {
            preferences.updatePopups { popups ->
                popups.copy(folders = popups.folders + folder)
            }
            if (pinToFavorites) {
                preferences.updateFeel { feel ->
                    feel.copy(favorites = feel.favorites + folder.favoriteKey)
                }
            }
        }
        return folder
    }

    fun updatePopupFolder(folder: PopupFolder) {
        viewModelScope.launch {
            preferences.updatePopups { popups ->
                val exists = popups.folders.any { it.id == folder.id }
                val updated = if (exists) {
                    popups.folders.map { if (it.id == folder.id) folder else it }
                } else {
                    popups.folders + folder
                }
                popups.copy(folders = updated)
            }
        }
    }

    fun toggleFolderFavorite(folderId: String) {
        toggleFavorite("${PopupFolder.FOLDER_KEY_PREFIX}$folderId")
    }

    fun addAppToFolder(folderId: String, appComponentKey: String) {
        viewModelScope.launch {
            preferences.updatePopups { popups ->
                val updated = popups.folders.map { f ->
                    if (f.id == folderId && appComponentKey !in f.appKeys) {
                        f.copy(appKeys = f.appKeys + appComponentKey)
                    } else f
                }
                popups.copy(folders = updated)
            }
        }
    }

    fun deletePopupFolder(folderId: String) {
        viewModelScope.launch {
            val target = configFlow.value.popups.folders.firstOrNull { it.id == folderId }
            target?.widgets?.forEach { w -> widgetHostManager.deleteWidgetId(w.appWidgetId) }
            preferences.updatePopups { popups ->
                popups.copy(folders = popups.folders.filterNot { it.id == folderId })
            }
            preferences.updateFeel { feel ->
                feel.copy(favorites = feel.favorites.filterNot { it == "${PopupFolder.FOLDER_KEY_PREFIX}$folderId" })
            }
        }
    }

    fun updateAppPopup(data: AppPopupData) {
        viewModelScope.launch {
            preferences.updatePopups { popups ->
                val next = popups.appPopups.toMutableMap()
                if (data.isCustomized) next[data.componentKey] = data
                else next.remove(data.componentKey)
                popups.copy(appPopups = next)
            }
        }
    }

    fun renameApp(componentKey: String, newName: String?) {
        viewModelScope.launch {
            preferences.updateFeel { feel ->
                val next = feel.customLabels.toMutableMap()
                if (newName.isNullOrBlank()) next.remove(componentKey)
                else next[componentKey] = newName
                feel.copy(customLabels = next)
            }
        }
    }

    fun setCustomAppIcon(componentKey: String, overrideSpec: String?) {
        viewModelScope.launch {
            iconPackManager.clearCache()
            preferences.updateFeel { feel ->
                val next = feel.customIconOverrides.toMutableMap()
                if (overrideSpec.isNullOrBlank()) next.remove(componentKey)
                else next[componentKey] = overrideSpec
                feel.copy(customIconOverrides = next)
            }
        }
    }

    fun hideApp(componentKey: String) {
        viewModelScope.launch {
            preferences.updateFeel { feel ->
                feel.copy(
                    hiddenApps = feel.hiddenApps + componentKey,
                    favorites = feel.favorites - componentKey
                )
            }
        }
    }

    fun unhideApp(componentKey: String) {
        viewModelScope.launch {
            preferences.updateFeel { feel ->
                feel.copy(hiddenApps = feel.hiddenApps - componentKey)
            }
        }
    }

    fun importCustomFont(uri: Uri, onResult: (Result<CustomFontEntry>) -> Unit) {
        viewModelScope.launch {
            val res = fontManager.importFontFromUri(uri)
            res.onSuccess { entry ->
                preferences.updateFont { font ->
                    font.copy(
                        uiFontId = entry.id,
                        customFonts = font.customFonts + entry
                    )
                }
            }
            onResult(res)
        }
    }

    fun deleteCustomFont(entry: CustomFontEntry) {
        viewModelScope.launch {
            fontManager.deleteCustomFont(entry)
            preferences.updateFont { font ->
                val nextList = font.customFonts.filterNot { it.id == entry.id }
                font.copy(
                    uiFontId = if (font.uiFontId == entry.id) "bricolage_grotesque" else font.uiFontId,
                    clockFontId = if (font.clockFontId == entry.id) "match_clock_design" else font.clockFontId,
                    customFonts = nextList
                )
            }
        }
    }

    fun launchApp(
        entry: AppEntry,
        sourceView: android.view.View? = null,
        sourceBounds: android.graphics.Rect? = null
    ) {
        appRepository.launchApp(entry, sourceView, sourceBounds)
    }

    fun launchShortcut(shortcut: AppShortcutItem) {
        appRepository.launchShortcut(shortcut)
    }

    fun launchShortcutRef(ref: PopupShortcutRef) {
        appRepository.launchShortcutRef(ref)
    }

    private data class AppsProjection(
        val visible: List<AppEntry>,
        val byKey: Map<String, AppEntry>,
        val favorites: List<HomeFavoriteItem>,
        val hidden: List<AppEntry>,
        val sections: List<Char>,
        val drawerBySection: Map<Char, List<DrawerEntry>>
    )
}
