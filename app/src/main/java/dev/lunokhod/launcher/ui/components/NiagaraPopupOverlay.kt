package dev.lunokhod.launcher.ui.components

import android.graphics.Rect
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dev.lunokhod.launcher.data.AppEntry
import dev.lunokhod.launcher.data.AppNotificationSummary
import dev.lunokhod.launcher.data.AppPopupData
import dev.lunokhod.launcher.data.AppRepository
import dev.lunokhod.launcher.data.AppShortcutItem
import dev.lunokhod.launcher.data.IconConfig
import dev.lunokhod.launcher.data.IconPackManager
import dev.lunokhod.launcher.data.NotificationBridge
import dev.lunokhod.launcher.data.NotificationItem
import dev.lunokhod.launcher.data.PopupFolder
import dev.lunokhod.launcher.data.PopupShortcutRef
import dev.lunokhod.launcher.data.PopupWidgetSpec
import dev.lunokhod.launcher.data.WidgetHostManager
import dev.lunokhod.launcher.ui.haptics.LocalHapticEngine
import dev.lunokhod.launcher.ui.theme.ExpressiveShapes
import java.text.DateFormat
import java.util.Date

sealed interface ActivePopupTarget {
    data class Folder(val folderId: String) : ActivePopupTarget
    data class App(val componentKey: String) : ActivePopupTarget
}

/**
 * Niagara Pro Pop-up Overlay (Material 3 Expressive Edition).
 * Hosts full interactive notifications, real Android Widget stacks (AppWidgetHost),
 * bundled apps, and dynamic/custom app shortcuts right over the live wallpaper.
 */
@Composable
fun NiagaraPopupOverlay(
    target: ActivePopupTarget,
    folder: PopupFolder?,
    primaryApp: AppEntry?,
    appPopupData: AppPopupData?,
    appsByKey: Map<String, AppEntry>,
    favoriteKeys: Set<String>,
    iconConfig: IconConfig,
    customIconOverrides: Map<String, String>,
    appLabelScale: Float,
    notificationsByPackage: Map<String, AppNotificationSummary>,
    notificationsDetailByPackage: Map<String, List<NotificationItem>>,
    appRepository: AppRepository,
    iconPackManager: IconPackManager,
    widgetHostManager: WidgetHostManager,
    onLaunchApp: (AppEntry, Rect?) -> Unit,
    onOpenAppContext: (AppEntry) -> Unit,
    onOpenEditor: () -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onLaunchShortcutRef: (PopupShortcutRef) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticEngine.current
    val config = LocalConfiguration.current
    val maxCardHeight = (config.screenHeightDp * 0.78f).dp
    val widgetWidthDp = (config.screenWidthDp - 72).coerceAtLeast(220)

    val title = folder?.name ?: primaryApp?.displayLabel ?: "Pop-up"
    val bundledApps = remember(folder, appPopupData, appsByKey) {
        val keys = folder?.appKeys ?: appPopupData?.bundledAppKeys.orEmpty()
        keys.mapNotNull { appsByKey[it] }
    }
    val widgets: List<PopupWidgetSpec> = folder?.widgets ?: appPopupData?.widgets.orEmpty()
    val pinnedShortcuts: List<PopupShortcutRef> = folder?.shortcuts ?: appPopupData?.shortcuts.orEmpty()

    // Live dynamic/manifest shortcuts for App Pop-ups (Niagara signature!)
    var liveAppShortcuts by remember(primaryApp?.componentKey) {
        mutableStateOf<List<AppShortcutItem>>(emptyList())
    }
    LaunchedEffect(primaryApp?.componentKey) {
        liveAppShortcuts = if (primaryApp != null) {
            appRepository.getShortcutsForApp(primaryApp)
        } else emptyList()
    }

    // Full notifications for this app OR all apps in this folder
    val activeNotifications = remember(primaryApp, bundledApps, notificationsDetailByPackage) {
        val pkgs = buildSet {
            primaryApp?.packageName?.let { add(it) }
            bundledApps.forEach { add(it.packageName) }
        }
        pkgs.flatMap { notificationsDetailByPackage[it].orEmpty() }
            .sortedByDescending { it.timestamp }
            .take(6)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    haptics.softDismiss()
                    onDismiss()
                }
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = cs.surfaceContainerLow.copy(alpha = 0.97f),
            shape = RoundedCornerShape(32.dp),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxCardHeight)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {} // absorb clicks inside the card
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Sculpted Expressive Pop-up Header (long-press title to edit, just like Niagara!)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (folder != null) {
                        PopupFolderIconView(
                            iconStyle = folder.iconStyle,
                            previewApps = bundledApps,
                            iconConfig = iconConfig,
                            customIconOverrides = customIconOverrides,
                            appRepository = appRepository,
                            iconPackManager = iconPackManager,
                            sizeOverride = 44.dp
                        )
                    } else if (primaryApp != null) {
                        AppIconView(
                            app = primaryApp,
                            iconConfig = iconConfig,
                            perAppOverride = customIconOverrides[primaryApp.componentKey],
                            appRepository = appRepository,
                            iconPackManager = iconPackManager,
                            sizeOverride = 44.dp
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    if (primaryApp != null) {
                                        haptics.appLaunch()
                                        onLaunchApp(primaryApp, null)
                                        onDismiss()
                                    } else {
                                        haptics.alphabetTick()
                                        onOpenEditor()
                                    }
                                },
                                onLongClick = {
                                    haptics.swipeThreshold()
                                    onOpenEditor()
                                }
                            )
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = buildString {
                            if (bundledApps.isNotEmpty()) append("${bundledApps.size} apps")
                            if (widgets.isNotEmpty()) {
                                if (isNotEmpty()) append(" · ")
                                append("${widgets.size} widget${if (widgets.size > 1) "s" else ""}")
                            }
                            if (pinnedShortcuts.isNotEmpty() || liveAppShortcuts.isNotEmpty()) {
                                val scCount = (pinnedShortcuts.size + liveAppShortcuts.size)
                                if (isNotEmpty()) append(" · ")
                                append("$scCount shortcuts")
                            }
                            if (isEmpty()) {
                                append(if (folder != null) "Pop-up folder" else "App pop-up")
                            }
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }

                    // Edit Pop-up Pill
                    Surface(
                        color = cs.primaryContainer,
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier.clickable {
                            haptics.appLaunch()
                            onOpenEditor()
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit pop-up",
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (primaryApp != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = {
                                haptics.alphabetTick()
                                onDismiss()
                                onOpenAppContext(primaryApp)
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "App actions",
                                tint = cs.onSurfaceVariant
                            )
                        }
                    }
                }

                // 1. FULL INTERACTIVE NOTIFICATIONS (Niagara Pro!)
                if (activeNotifications.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        PopupSectionLabel(icon = Icons.Rounded.Notifications, text = "Notifications")
                        activeNotifications.forEachIndexed { idx, notif ->
                            val timeStr = remember(notif.timestamp) {
                                DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(notif.timestamp))
                            }
                            Surface(
                                color = cs.surfaceContainerHigh,
                                shape = ExpressiveShapes.segmentedItemShape(idx, activeNotifications.size, 20.dp, 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.appLaunch()
                                        if (NotificationBridge.openNotification(notif.key)) {
                                            onDismiss()
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = notif.title.ifBlank { "Notification" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Text(
                                                text = timeStr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant
                                            )
                                        }
                                        if (notif.text.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = notif.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant,
                                                maxLines = 4,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (notif.isClearable) {
                                        IconButton(
                                            onClick = {
                                                haptics.softDismiss()
                                                NotificationBridge.dismissNotification(notif.key)
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Dismiss notification",
                                                tint = cs.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. LIVE EMBEDDED ANDROID WIDGETS / WIDGET STACK (Niagara Pro!)
                if (widgets.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PopupSectionLabel(
                            icon = Icons.Rounded.Widgets,
                            text = if (widgets.size > 1) "Widget Stack (${widgets.size})" else "Widget"
                        )
                        if (widgets.size == 1) {
                            EmbeddedWidgetHostCard(
                                spec = widgets.first(),
                                widthDp = widgetWidthDp,
                                widgetHostManager = widgetHostManager
                            )
                        } else {
                            val pagerState = rememberPagerState(pageCount = { widgets.size })
                            HorizontalPager(
                                state = pagerState,
                                pageSpacing = 10.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) { page ->
                                EmbeddedWidgetHostCard(
                                    spec = widgets[page],
                                    widthDp = widgetWidthDp,
                                    widgetHostManager = widgetHostManager
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(widgets.size) { i ->
                                    val selected = pagerState.currentPage == i
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.dp)
                                            .height(6.dp)
                                            .width(if (selected) 18.dp else 6.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) cs.primary else cs.outlineVariant)
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. BUNDLED APPS
                if (bundledApps.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        bundledApps.forEach { app ->
                            AppRowItem(
                                app = app,
                                iconConfig = iconConfig,
                                perAppOverride = customIconOverrides[app.componentKey],
                                appLabelScale = appLabelScale,
                                notification = notificationsByPackage[app.packageName],
                                isFavorite = app.componentKey in favoriteKeys,
                                showFavoriteMarker = false,
                                hasCustomPopup = false,
                                appRepository = appRepository,
                                iconPackManager = iconPackManager,
                                onLaunch = { bounds ->
                                    onLaunchApp(app, bounds)
                                    onDismiss()
                                },
                                onOpenActions = {
                                    onDismiss()
                                    onOpenAppContext(app)
                                }
                            )
                        }
                    }
                }

                // 4. PINNED & LIVE APP SHORTCUTS
                val dedupedLive = remember(liveAppShortcuts, pinnedShortcuts) {
                    val pinnedIds = pinnedShortcuts.map { "${it.packageName}|${it.shortcutId}" }.toSet()
                    liveAppShortcuts.filterNot { "${it.packageName}|${it.id}" in pinnedIds }
                }
                val totalShortcuts = pinnedShortcuts.size + dedupedLive.size
                if (totalShortcuts > 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        PopupSectionLabel(icon = Icons.Rounded.Bolt, text = "Shortcuts")
                        var idx = 0
                        pinnedShortcuts.forEach { ref ->
                            val rowIdx = idx++
                            Surface(
                                color = cs.surfaceContainerHigh,
                                shape = ExpressiveShapes.segmentedItemShape(rowIdx, totalShortcuts, 20.dp, 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.appLaunch()
                                        onLaunchShortcutRef(ref)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ShortcutIconView(shortcut = ref, appRepository = appRepository)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = ref.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        dedupedLive.forEach { item ->
                            val rowIdx = idx++
                            Surface(
                                color = cs.surfaceContainerHigh,
                                shape = ExpressiveShapes.segmentedItemShape(rowIdx, totalShortcuts, 20.dp, 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.appLaunch()
                                        onLaunchShortcut(item)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ShortcutIconView(shortcut = item, appRepository = appRepository)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = item.shortLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Empty State CTA
                if (bundledApps.isEmpty() && widgets.isEmpty() && totalShortcuts == 0 && activeNotifications.isEmpty()) {
                    Surface(
                        color = cs.surfaceContainerHigh,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.appLaunch()
                                onOpenEditor()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(cs.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, null, tint = cs.onPrimaryContainer)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Customize this pop-up",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "Add related apps, live Android widgets, or shortcuts.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EmbeddedWidgetHostCard(
    spec: PopupWidgetSpec,
    widthDp: Int,
    widgetHostManager: WidgetHostManager,
    heightDp: Int = spec.heightPreset.heightDp
) {
    // Recreate the Android host when the selected size changes so the provider
    // receives fresh AppWidget size options as well as new layout bounds.
    androidx.compose.runtime.key(spec.appWidgetId, widthDp, heightDp) {
        SizedWidgetHostCard(spec, widthDp, widgetHostManager, heightDp)
    }
}

@Composable
private fun SizedWidgetHostCard(
    spec: PopupWidgetSpec,
    widthDp: Int,
    widgetHostManager: WidgetHostManager,
    heightDp: Int
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surfaceContainerHigh,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
    ) {
        AndroidView(
            factory = { ctx ->
                FrameLayout(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    val hostView = widgetHostManager.createHostView(ctx, spec, widthDp - 12, heightDp - 12)
                    if (hostView != null) {
                        (hostView.parent as? ViewGroup)?.removeView(hostView)
                        addView(
                            hostView,
                            FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                }
            },
            update = { frame ->
                if (frame.childCount == 0) {
                    val hostView = widgetHostManager.createHostView(frame.context, spec, widthDp - 12, heightDp - 12)
                    if (hostView != null) {
                        (hostView.parent as? ViewGroup)?.removeView(hostView)
                        frame.addView(
                            hostView,
                            FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
        )
    }
}

@Composable
private fun PopupSectionLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    val cs = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
    ) {
        Icon(icon, null, tint = cs.primary, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = cs.primary
        )
    }
}
