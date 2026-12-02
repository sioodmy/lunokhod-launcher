package dev.lunokhod.launcher.ui.components

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lunokhod.launcher.data.AppEntry
import dev.lunokhod.launcher.data.AppPopupData
import dev.lunokhod.launcher.data.AppRepository
import dev.lunokhod.launcher.data.AppShortcutItem
import dev.lunokhod.launcher.data.AvailableWidgetInfo
import dev.lunokhod.launcher.data.IconConfig
import dev.lunokhod.launcher.data.IconPackManager
import dev.lunokhod.launcher.data.PopupFolder
import dev.lunokhod.launcher.data.PopupFolderIconStyle
import dev.lunokhod.launcher.data.PopupShortcutRef
import dev.lunokhod.launcher.data.PopupWidgetSpec
import dev.lunokhod.launcher.data.WidgetBindOutcome
import dev.lunokhod.launcher.data.WidgetHeightPreset
import dev.lunokhod.launcher.data.WidgetHostManager
import dev.lunokhod.launcher.ui.haptics.LocalHapticEngine
import dev.lunokhod.launcher.ui.theme.ExpressiveShapes

private enum class EditorTab(val label: String) {
    APPS("Apps"),
    WIDGETS("Widgets"),
    SHORTCUTS("Shortcuts")
}

/**
 * Full Niagara Pro Pop-up Editor supporting both Pop-up Folders and App Pop-ups:
 * - Rename, 2×2 Mosaic or 16 M3E Glyphs, Home Favorites / App List visibility, Hide bundled apps
 * - Searchable multi-select App bundler + reordering
 * - Real Android Widget picker with ACTION_APPWIDGET_BIND & widget configuration activity flow
 * - App Shortcut picker
 */
@Composable
fun PopupEditorSheet(
    folder: PopupFolder?,
    isFolderPinnedToFavorites: Boolean,
    primaryApp: AppEntry?,
    appPopupData: AppPopupData?,
    allApps: List<AppEntry>,
    iconConfig: IconConfig,
    customIconOverrides: Map<String, String>,
    appRepository: AppRepository,
    iconPackManager: IconPackManager,
    widgetHostManager: WidgetHostManager,
    onUpdateFolder: (PopupFolder) -> Unit,
    onToggleFolderFavorite: (String) -> Unit,
    onMoveFolderFavorite: (String, Int) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onUpdateAppPopup: (AppPopupData) -> Unit,
    onDismiss: () -> Unit,
    homeWidgets: List<PopupWidgetSpec>? = null,
    onUpdateHomeWidgets: (List<PopupWidgetSpec>) -> Unit = {},
    onEditHomeLayout: () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticEngine.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTab by remember { mutableStateOf(if (homeWidgets != null) EditorTab.WIDGETS else EditorTab.APPS) }
    var appFilter by remember { mutableStateOf("") }
    var showWidgetPicker by remember { mutableStateOf(false) }

    // Pending widget bind/configure state
    var pendingWidgetId by rememberSaveable { mutableIntStateOf(-1) }
    var pendingWidgetInfo by rememberSaveable { mutableStateOf<AppWidgetProviderInfo?>(null) }
    var pendingWidgetLabel by rememberSaveable { mutableStateOf("") }

    fun commitAddedWidget(widgetId: Int, info: AppWidgetProviderInfo, label: String) {
        val spec = PopupWidgetSpec(
            appWidgetId = widgetId,
            providerPackage = info.provider.packageName,
            providerClass = info.provider.className,
            label = label.ifBlank { "Widget" },
            heightPreset = WidgetHeightPreset.MEDIUM
        )
        if (homeWidgets != null) {
            onUpdateHomeWidgets(homeWidgets + spec)
        } else if (folder != null) {
            onUpdateFolder(folder.copy(widgets = folder.widgets + spec))
        } else if (primaryApp != null) {
            val base = appPopupData ?: AppPopupData(primaryApp.componentKey)
            onUpdateAppPopup(base.copy(widgets = base.widgets + spec))
        }
        haptics.confirm()
    }

    val widgetConfigLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        val info = pendingWidgetInfo
        val label = pendingWidgetLabel
        pendingWidgetId = -1
        pendingWidgetInfo = null
        if (result.resultCode == Activity.RESULT_OK && id >= 0 && info != null) {
            commitAddedWidget(id, info, label)
        } else if (id >= 0) {
            widgetHostManager.deleteWidgetId(id)
        }
    }

    fun proceedAfterBind(widgetId: Int, info: AppWidgetProviderInfo, label: String) {
        if (widgetHostManager.needsConfiguration(info)) {
            pendingWidgetId = widgetId
            pendingWidgetInfo = info
            pendingWidgetLabel = label
            val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = info.configure
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            }
            runCatching {
                widgetConfigLauncher.launch(cfgIntent)
            }.onFailure {
                pendingWidgetId = -1
                pendingWidgetInfo = null
                widgetHostManager.deleteWidgetId(widgetId)
            }
        } else {
            commitAddedWidget(widgetId, info, label)
        }
    }

    val widgetBindLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        val info = pendingWidgetInfo
        val label = pendingWidgetLabel
        pendingWidgetId = -1
        pendingWidgetInfo = null
        if (result.resultCode == Activity.RESULT_OK && id >= 0 && info != null) {
            proceedAfterBind(id, info, label)
        } else if (id >= 0) {
            widgetHostManager.deleteWidgetId(id)
        }
    }

    val currentAppKeys = folder?.appKeys ?: appPopupData?.bundledAppKeys.orEmpty()
    val currentWidgets = homeWidgets ?: folder?.widgets ?: appPopupData?.widgets.orEmpty()
    val currentShortcuts = folder?.shortcuts ?: appPopupData?.shortcuts.orEmpty()

    fun updateAppKeys(next: List<String>) {
        if (folder != null) {
            onUpdateFolder(folder.copy(appKeys = next))
        } else if (primaryApp != null) {
            val base = appPopupData ?: AppPopupData(primaryApp.componentKey)
            onUpdateAppPopup(base.copy(bundledAppKeys = next))
        }
    }

    fun updateWidgets(next: List<PopupWidgetSpec>) {
        if (homeWidgets != null) {
            onUpdateHomeWidgets(next)
        } else if (folder != null) {
            onUpdateFolder(folder.copy(widgets = next))
        } else if (primaryApp != null) {
            val base = appPopupData ?: AppPopupData(primaryApp.componentKey)
            onUpdateAppPopup(base.copy(widgets = next))
        }
    }

    fun updateShortcuts(next: List<PopupShortcutRef>) {
        if (folder != null) {
            onUpdateFolder(folder.copy(shortcuts = next))
        } else if (primaryApp != null) {
            val base = appPopupData ?: AppPopupData(primaryApp.componentKey)
            onUpdateAppPopup(base.copy(shortcuts = next))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp)
        ) {
            // Sheet Title Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (homeWidgets != null) "Home Widget Stack" else if (folder != null) "Edit Pop-up Folder" else "Edit ${primaryApp?.displayLabel.orEmpty()} Pop-up",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (homeWidgets != null) "The built-in clock is always first. Swipe to switch widgets." else "Bundle apps, live Android widgets & shortcuts",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                if (folder != null) {
                    IconButton(
                        onClick = {
                            haptics.softDismiss()
                            onDeleteFolder(folder.id)
                            onDismiss()
                        }
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete folder", tint = cs.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }

            if (homeWidgets != null) {
                TextButton(onClick = onEditHomeLayout) {
                    Text("Position & spacing")
                }
            }

            // Folder-specific customization (Name, Icon style, Placement toggles)
            if (folder != null) {
                Spacer(modifier = Modifier.height(8.dp))
                var nameDraft by remember(folder.id) { mutableStateOf(folder.name) }
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { next ->
                        nameDraft = next
                        onUpdateFolder(folder.copy(name = next.ifBlank { "Folder" }))
                    },
                    singleLine = true,
                    label = { Text("Folder name") },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PopupFolderIconStyle.entries) { style ->
                        val selected = folder.iconStyle == style
                        FilterChip(
                            selected = selected,
                            onClick = {
                                haptics.alphabetTick()
                                onUpdateFolder(folder.copy(iconStyle = style))
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = folderGlyphFor(style),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(style.displayName) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Compact placement switches
                Surface(
                    color = cs.surfaceContainerHigh,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        CompactToggleRow(
                            label = "Show on Home Favorites",
                            checked = isFolderPinnedToFavorites,
                            onChange = {
                                haptics.alphabetTick()
                                onToggleFolderFavorite(folder.id)
                            }
                        )
                        if (isFolderPinnedToFavorites) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = cs.secondaryContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            haptics.alphabetTick()
                                            onMoveFolderFavorite(folder.id, -1)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, null, tint = cs.onSecondaryContainer, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Move up", style = MaterialTheme.typography.labelMedium, color = cs.onSecondaryContainer)
                                    }
                                }
                                Surface(
                                    color = cs.secondaryContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            haptics.alphabetTick()
                                            onMoveFolderFavorite(folder.id, +1)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, null, tint = cs.onSecondaryContainer, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Move down", style = MaterialTheme.typography.labelMedium, color = cs.onSecondaryContainer)
                                    }
                                }
                            }
                        }
                        CompactToggleRow(
                            label = "Show in Alphabetical App List",
                            checked = folder.showInAppList,
                            onChange = { checked ->
                                haptics.alphabetTick()
                                onUpdateFolder(folder.copy(showInAppList = checked))
                            }
                        )
                        if (folder.showInAppList) {
                            CompactToggleRow(
                                label = "Hide bundled apps from App List",
                                checked = folder.hideAppsFromAppList,
                                onChange = { checked ->
                                    haptics.alphabetTick()
                                    onUpdateFolder(folder.copy(hideAppsFromAppList = checked))
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3 M3 Expressive Content Tabs: Apps / Widgets / Shortcuts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (if (homeWidgets != null) listOf(EditorTab.WIDGETS) else EditorTab.entries).forEach { tab ->
                    val selected = selectedTab == tab
                    val count = when (tab) {
                        EditorTab.APPS -> currentAppKeys.size
                        EditorTab.WIDGETS -> currentWidgets.size
                        EditorTab.SHORTCUTS -> currentShortcuts.size
                    }
                    Surface(
                        color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                haptics.alphabetTick()
                                selectedTab = tab
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val icon = when (tab) {
                                EditorTab.APPS -> Icons.Rounded.Apps
                                EditorTab.WIDGETS -> Icons.Rounded.Widgets
                                EditorTab.SHORTCUTS -> Icons.Rounded.Bolt
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (count > 0) "${tab.label} ($count)" else tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Tab Body
            when (selectedTab) {
                EditorTab.APPS -> {
                    val selectableApps = remember(allApps, primaryApp, appFilter, currentAppKeys) {
                        val excludeKey = primaryApp?.componentKey
                        val selectedSet = currentAppKeys.toSet()
                        val q = AppRepository.normalizeForSearch(appFilter)
                        val base = allApps.filter { app ->
                            app.componentKey != excludeKey &&
                                (q.isBlank() || app.searchKey.contains(q) || app.packageName.lowercase().contains(q))
                        }
                        // Selected apps stay neatly at top in their chosen order
                        val byKey = base.associateBy { it.componentKey }
                        val orderedSelected = currentAppKeys.mapNotNull { byKey[it] }
                        val rest = base.filterNot { it.componentKey in selectedSet }
                        orderedSelected + rest
                    }

                    OutlinedTextField(
                        value = appFilter,
                        onValueChange = { appFilter = it },
                        singleLine = true,
                        placeholder = { Text("Filter apps…") },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(selectableApps, key = { it.componentKey }) { app ->
                            val idxInSelected = currentAppKeys.indexOf(app.componentKey)
                            val isSelected = idxInSelected >= 0
                            Surface(
                                color = if (isSelected) cs.primaryContainer.copy(alpha = 0.65f) else cs.surfaceContainerHigh,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val next = currentAppKeys.toMutableList()
                                        if (isSelected) {
                                            next.remove(app.componentKey)
                                            haptics.softDismiss()
                                        } else {
                                            next.add(app.componentKey)
                                            haptics.confirm()
                                        }
                                        updateAppKeys(next)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppIconView(
                                        app = app,
                                        iconConfig = iconConfig,
                                        perAppOverride = customIconOverrides[app.componentKey],
                                        appRepository = appRepository,
                                        iconPackManager = iconPackManager,
                                        sizeOverride = 36.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = app.displayLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSelected) {
                                        if (idxInSelected > 0) {
                                            IconButton(
                                                onClick = {
                                                    haptics.alphabetTick()
                                                    val next = currentAppKeys.toMutableList()
                                                    val item = next.removeAt(idxInSelected)
                                                    next.add(idxInSelected - 1, item)
                                                    updateAppKeys(next)
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(Icons.Rounded.ArrowUpward, "Move up", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        if (idxInSelected < currentAppKeys.lastIndex) {
                                            IconButton(
                                                onClick = {
                                                    haptics.alphabetTick()
                                                    val next = currentAppKeys.toMutableList()
                                                    val item = next.removeAt(idxInSelected)
                                                    next.add(idxInSelected + 1, item)
                                                    updateAppKeys(next)
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(Icons.Rounded.ArrowDownward, "Move down", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = cs.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                EditorTab.WIDGETS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (homeWidgets != null) {
                            Text("1 · Built-in clock · Always first", style = MaterialTheme.typography.labelLarge, color = cs.primary)
                        }
                        Button(
                            onClick = {
                                haptics.appLaunch()
                                showWidgetPicker = true
                            },
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Add Android Widget")
                        }

                        if (currentWidgets.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No widgets attached yet. Add any installed widget (Calendar, Spotify, Weather, Notes…) — multiple widgets automatically form a swipeable Widget Stack!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                itemsIndexed(currentWidgets, key = { _, w -> w.appWidgetId }) { idx, spec ->
                                    Surface(
                                        color = cs.surfaceContainerHigh,
                                        shape = ExpressiveShapes.segmentedItemShape(idx, currentWidgets.size, 20.dp, 6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Widgets, null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = if (homeWidgets != null) "${idx + 2} · ${spec.label}" else spec.label,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = cs.onSurface,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (homeWidgets != null) {
                                                    IconButton(
                                                        enabled = idx > 0,
                                                        onClick = {
                                                            val next = currentWidgets.toMutableList()
                                                            next.add(idx - 1, next.removeAt(idx))
                                                            updateWidgets(next)
                                                        },
                                                        modifier = Modifier.size(30.dp)
                                                    ) { Icon(Icons.Rounded.ArrowUpward, "Move widget earlier", modifier = Modifier.size(16.dp)) }
                                                    IconButton(
                                                        enabled = idx < currentWidgets.lastIndex,
                                                        onClick = {
                                                            val next = currentWidgets.toMutableList()
                                                            next.add(idx + 1, next.removeAt(idx))
                                                            updateWidgets(next)
                                                        },
                                                        modifier = Modifier.size(30.dp)
                                                    ) { Icon(Icons.Rounded.ArrowDownward, "Move widget later", modifier = Modifier.size(16.dp)) }
                                                }
                                                IconButton(
                                                    onClick = {
                                                        haptics.softDismiss()
                                                        widgetHostManager.deleteWidgetId(spec.appWidgetId)
                                                        updateWidgets(currentWidgets.filterNot { it.appWidgetId == spec.appWidgetId })
                                                    },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Close, "Remove widget", tint = cs.error, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                WidgetHeightPreset.entries.forEach { preset ->
                                                    FilterChip(
                                                        selected = spec.heightPreset == preset,
                                                        onClick = {
                                                            haptics.alphabetTick()
                                                            updateWidgets(
                                                                currentWidgets.map {
                                                                    if (it.appWidgetId == spec.appWidgetId) it.copy(heightPreset = preset)
                                                                    else it
                                                                }
                                                            )
                                                        },
                                                        label = { Text(preset.displayName) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                EditorTab.SHORTCUTS -> {
                    var candidateShortcuts by remember { mutableStateOf<List<AppShortcutItem>>(emptyList()) }
                    var loadingShortcuts by remember { mutableStateOf(true) }

                    LaunchedEffect(currentAppKeys, primaryApp) {
                        loadingShortcuts = true
                        val pkgs = buildList {
                            primaryApp?.packageName?.let { add(it) }
                            val byKey = allApps.associateBy { it.componentKey }
                            currentAppKeys.forEach { key -> byKey[key]?.packageName?.let { add(it) } }
                            if (isEmpty()) {
                                allApps.take(25).forEach { add(it.packageName) }
                            }
                        }
                        candidateShortcuts = appRepository.getAllShortcutsForPackages(pkgs)
                        loadingShortcuts = false
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            loadingShortcuts -> LoadingIndicator()
                            candidateShortcuts.isEmpty() -> Text(
                                text = "No app shortcuts available. Make sure Lunokhod is set as your default Home app and bundle apps that provide Android shortcuts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            else -> {
                                val pinnedKeys = currentShortcuts.map { "${it.packageName}|${it.shortcutId}" }.toSet()
                                LazyColumn(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    items(candidateShortcuts, key = { "${it.packageName}|${it.id}" }) { sc ->
                                        val refKey = "${sc.packageName}|${sc.id}"
                                        val isPinned = refKey in pinnedKeys
                                        Surface(
                                            color = if (isPinned) cs.primaryContainer.copy(alpha = 0.70f) else cs.surfaceContainerHigh,
                                            shape = RoundedCornerShape(18.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    val next = currentShortcuts.toMutableList()
                                                    if (isPinned) {
                                                        next.removeAll { it.packageName == sc.packageName && it.shortcutId == sc.id }
                                                        haptics.softDismiss()
                                                    } else {
                                                        next.add(PopupShortcutRef(sc.packageName, sc.id, sc.shortLabel))
                                                        haptics.confirm()
                                                    }
                                                    updateShortcuts(next)
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                ShortcutIconView(shortcut = sc, appRepository = appRepository)
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = sc.shortLabel,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isPinned) cs.onPrimaryContainer else cs.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = sc.packageName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = cs.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (isPinned) {
                                                    Icon(Icons.Rounded.Check, null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWidgetPicker) {
        WidgetPickerDialog(
            widgetHostManager = widgetHostManager,
            onPick = { picked ->
                showWidgetPicker = false
                when (val outcome = widgetHostManager.allocateAndBind(picked.providerInfo)) {
                    is WidgetBindOutcome.Bound -> {
                        proceedAfterBind(outcome.appWidgetId, outcome.info, "${picked.appLabel} · ${picked.widgetLabel}")
                    }
                    is WidgetBindOutcome.NeedsBindPermission -> {
                        pendingWidgetId = outcome.appWidgetId
                        pendingWidgetInfo = outcome.info
                        pendingWidgetLabel = "${picked.appLabel} · ${picked.widgetLabel}"
                        runCatching {
                            widgetBindLauncher.launch(outcome.bindIntent)
                        }.onFailure {
                            pendingWidgetId = -1
                            pendingWidgetInfo = null
                            widgetHostManager.deleteWidgetId(outcome.appWidgetId)
                        }
                    }
                }
            },
            onDismiss = { showWidgetPicker = false }
        )
    }
}

@Composable
private fun CompactToggleRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun WidgetPickerDialog(
    widgetHostManager: WidgetHostManager,
    onPick: (AvailableWidgetInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var filter by remember { mutableStateOf("") }
    var allWidgets by remember { mutableStateOf<List<AvailableWidgetInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        allWidgets = widgetHostManager.listAvailableWidgets()
        loading = false
    }

    val filtered = remember(allWidgets, filter) {
        val q = filter.trim().lowercase()
        if (q.isEmpty()) allWidgets
        else allWidgets.filter {
            it.appLabel.lowercase().contains(q) || it.widgetLabel.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Android Widget") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    singleLine = true,
                    placeholder = { Text("Search widgets…") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        loading -> LoadingIndicator()
                        filtered.isEmpty() -> Text(
                            text = "No matching widgets found.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        else -> {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(vertical = 2.dp)
                            ) {
                                items(filtered, key = { it.provider.flattenToShortString() }) { item ->
                                    Surface(
                                        color = cs.surfaceContainerHigh,
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onPick(item) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 64.dp, height = 44.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(cs.surfaceContainerHighest),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (item.preview != null) {
                                                    Image(
                                                        bitmap = item.preview,
                                                        contentDescription = item.widgetLabel,
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier.padding(4.dp)
                                                    )
                                                } else {
                                                    Icon(Icons.Rounded.Widgets, null, tint = cs.primary)
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.appLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = cs.primary,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = item.widgetLabel,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = cs.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
