package dev.lunokhod.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lunokhod.launcher.data.AppEntry
import dev.lunokhod.launcher.data.AppRepository
import dev.lunokhod.launcher.data.AppShortcutItem
import dev.lunokhod.launcher.data.IconConfig
import dev.lunokhod.launcher.data.IconPackInfo
import dev.lunokhod.launcher.data.IconPackManager
import dev.lunokhod.launcher.data.PopupFolder
import dev.lunokhod.launcher.ui.haptics.LocalHapticEngine
import dev.lunokhod.launcher.ui.theme.ExpressiveShapes

@Composable
fun AppContextSheet(
    app: AppEntry,
    isFavorite: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    iconConfig: IconConfig,
    perAppOverride: String?,
    availablePacks: List<IconPackInfo>,
    popupFolders: List<PopupFolder>,
    hasCustomPopup: Boolean,
    appRepository: AppRepository,
    iconPackManager: IconPackManager,
    onToggleFavorite: () -> Unit,
    onMoveFavoriteUp: () -> Unit,
    onMoveFavoriteDown: () -> Unit,
    onEditAppPopup: () -> Unit,
    onAddToFolder: (String) -> Unit,
    onCreateFolderWithApp: () -> Unit,
    onRename: (String?) -> Unit,
    onPickCustomIcon: (String?) -> Unit,
    onHideApp: () -> Unit,
    onOpenInfo: () -> Unit,
    onUninstall: () -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticEngine.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var shortcuts by remember(app.componentKey) { mutableStateOf<List<AppShortcutItem>>(emptyList()) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }

    LaunchedEffect(app.componentKey) {
        shortcuts = appRepository.getShortcutsForApp(app)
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
                .padding(bottom = 22.dp)
        ) {
            // Hero App Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AppIconView(
                    app = app,
                    iconConfig = iconConfig,
                    perAppOverride = perAppOverride,
                    appRepository = appRepository,
                    iconPackManager = iconPackManager,
                    sizeOverride = 54.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.displayLabel,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 4 Expressive Action Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionTile(
                    icon = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    label = if (isFavorite) "Unpin" else "Pin",
                    containerColor = if (isFavorite) cs.primaryContainer else cs.surfaceContainerHigh,
                    contentColor = if (isFavorite) cs.onPrimaryContainer else cs.onSurface,
                    onClick = {
                        if (isFavorite) haptics.softDismiss() else haptics.confirm()
                        onToggleFavorite()
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Edit,
                    label = "Rename",
                    containerColor = cs.surfaceContainerHigh,
                    contentColor = cs.onSurface,
                    onClick = {
                        haptics.appLaunch()
                        showRenameDialog = true
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Palette,
                    label = "Icon",
                    containerColor = if (perAppOverride != null) cs.tertiaryContainer else cs.surfaceContainerHigh,
                    contentColor = if (perAppOverride != null) cs.onTertiaryContainer else cs.onSurface,
                    onClick = {
                        haptics.appLaunch()
                        showIconPicker = true
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.VisibilityOff,
                    label = "Hide",
                    containerColor = cs.surfaceContainerHigh,
                    contentColor = cs.onSurface,
                    onClick = {
                        haptics.softDismiss()
                        onHideApp()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Reorder Controls when Pinned
            if (isFavorite && (canMoveUp || canMoveDown)) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = cs.secondaryContainer.copy(alpha = if (canMoveUp) 1f else 0.4f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = canMoveUp) {
                                haptics.alphabetTick()
                                onMoveFavoriteUp()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, null, tint = cs.onSecondaryContainer, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Move up", style = MaterialTheme.typography.labelLarge, color = cs.onSecondaryContainer)
                        }
                    }
                    Surface(
                        color = cs.secondaryContainer.copy(alpha = if (canMoveDown) 1f else 0.4f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = canMoveDown) {
                                haptics.alphabetTick()
                                onMoveFavoriteDown()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, null, tint = cs.onSecondaryContainer, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Move down", style = MaterialTheme.typography.labelLarge, color = cs.onSecondaryContainer)
                        }
                    }
                }
            }

            // Niagara Pro Pop-up Actions (Edit App Pop-up + Add to Pop-up Folder)
            Spacer(modifier = Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Surface(
                    color = if (hasCustomPopup) cs.primaryContainer else cs.surfaceContainerHigh,
                    shape = ExpressiveShapes.segmentedItemShape(0, 2, outerRadius = 20.dp, innerRadius = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.clockMorph()
                            onDismiss()
                            onEditAppPopup()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Widgets,
                            contentDescription = null,
                            tint = if (hasCustomPopup) cs.onPrimaryContainer else cs.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Edit app pop-up",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (hasCustomPopup) cs.onPrimaryContainer else cs.onSurface
                            )
                            Text(
                                text = "Swipe right to open bundled apps, widgets & shortcuts",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasCustomPopup) cs.onPrimaryContainer.copy(alpha = 0.8f) else cs.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    color = cs.surfaceContainerHigh,
                    shape = ExpressiveShapes.segmentedItemShape(1, 2, outerRadius = 20.dp, innerRadius = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.appLaunch()
                            if (popupFolders.isEmpty()) {
                                onDismiss()
                                onCreateFolderWithApp()
                            } else {
                                showFolderPicker = true
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (popupFolders.isEmpty()) Icons.Rounded.CreateNewFolder else Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = cs.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (popupFolders.isEmpty()) "Create pop-up folder with app" else "Add to pop-up folder",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurface
                        )
                    }
                }
            }

            // Real Android App Shortcuts (Niagara Pop-Up Style)
            if (shortcuts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "SHORTCUTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    shortcuts.forEachIndexed { idx, shortcut ->
                        Surface(
                            color = cs.surfaceContainerHigh,
                            shape = ExpressiveShapes.segmentedItemShape(idx, shortcuts.size, outerRadius = 20.dp, innerRadius = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics.appLaunch()
                                    onLaunchShortcut(shortcut)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ShortcutIconView(shortcut = shortcut, appRepository = appRepository)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = shortcut.shortLabel,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // System Actions Segmented Group
            Spacer(modifier = Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Surface(
                    color = cs.surfaceContainerHigh,
                    shape = ExpressiveShapes.segmentedItemShape(0, 2, outerRadius = 20.dp, innerRadius = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.appLaunch()
                            onOpenInfo()
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Info, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("App info", style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                    }
                }

                Surface(
                    color = cs.surfaceContainerHigh,
                    shape = ExpressiveShapes.segmentedItemShape(1, 2, outerRadius = 20.dp, innerRadius = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.softDismiss()
                            onUninstall()
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, null, tint = cs.error, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Uninstall", style = MaterialTheme.typography.bodyLarge, color = cs.error)
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        var draft by remember(app.displayLabel) { mutableStateOf(app.displayLabel) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename app") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    label = { Text("Display name") },
                    placeholder = { Text(app.originalLabel) }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.confirm()
                        val trimmed = draft.trim()
                        onRename(if (trimmed.isBlank() || trimmed == app.originalLabel) null else trimmed)
                        showRenameDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onRename(null)
                        showRenameDialog = false
                    }
                ) { Text("Reset") }
            }
        )
    }

    if (showFolderPicker) {
        AlertDialog(
            onDismissRequest = { showFolderPicker = false },
            title = { Text("Add to pop-up folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    popupFolders.forEach { folder ->
                        val alreadyIn = app.componentKey in folder.appKeys
                        Surface(
                            color = if (alreadyIn) cs.primaryContainer else cs.surfaceContainerHigh,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics.confirm()
                                    onAddToFolder(folder.id)
                                    showFolderPicker = false
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(folderGlyphFor(folder.iconStyle), null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (alreadyIn) cs.onPrimaryContainer else cs.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (alreadyIn) {
                                    Text("Added", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                                }
                            }
                        }
                    }
                    Surface(
                        color = cs.tertiaryContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.clockMorph()
                                showFolderPicker = false
                                onDismiss()
                                onCreateFolderWithApp()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CreateNewFolder, null, tint = cs.onTertiaryContainer, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "New pop-up folder…",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = cs.onTertiaryContainer
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFolderPicker = false }) { Text("Cancel") }
            }
        )
    }

    if (showIconPicker) {
        IconPickerDialog(
            appName = app.displayLabel,
            activePackPackage = iconConfig.iconPackPackage,
            availablePacks = availablePacks,
            hasOverride = perAppOverride != null,
            iconPackManager = iconPackManager,
            onSelect = { packPkg, drawableName ->
                haptics.confirm()
                onPickCustomIcon("$packPkg|$drawableName")
                showIconPicker = false
            },
            onReset = {
                haptics.softDismiss()
                onPickCustomIcon(null)
                showIconPicker = false
            },
            onDismiss = { showIconPicker = false }
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1
        )
    }
}
