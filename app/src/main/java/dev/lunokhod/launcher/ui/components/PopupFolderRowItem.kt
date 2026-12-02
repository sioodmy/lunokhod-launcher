package dev.lunokhod.launcher.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lunokhod.launcher.data.AppEntry
import dev.lunokhod.launcher.data.AppNotificationSummary
import dev.lunokhod.launcher.data.AppRepository
import dev.lunokhod.launcher.data.IconConfig
import dev.lunokhod.launcher.data.IconPackManager
import dev.lunokhod.launcher.data.PopupFolder
import dev.lunokhod.launcher.ui.haptics.LocalHapticEngine

private val FolderRowShape = RoundedCornerShape(22.dp)

/**
 * Tactile row for a Niagara Pro Pop-up Folder on the Home Favorites list or All Apps drawer.
 * Aggregates active notifications across every app inside the folder.
 */
@Composable
fun PopupFolderRowItem(
    folder: PopupFolder,
    folderApps: List<AppEntry>,
    iconConfig: IconConfig,
    customIconOverrides: Map<String, String>,
    appLabelScale: Float,
    notificationsByPackage: Map<String, AppNotificationSummary>,
    appRepository: AppRepository,
    iconPackManager: IconPackManager,
    onOpenPopup: () -> Unit,
    onLongPressFolder: () -> Unit,
    appLabelShadow: Float = 0f,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticEngine.current
    val view = LocalView.current

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "folderRowPress"
    )

    // Aggregate unread notifications from all apps bundled in this folder
    val folderNotifs = remember(folderApps, notificationsByPackage) {
        folderApps.mapNotNull { notificationsByPackage[it.packageName] }
            .distinctBy { it.packageName }
            .sortedByDescending { it.timestamp }
    }
    val totalNotifCount = remember(folderNotifs) { folderNotifs.sumOf { it.count } }
    val latestNotif = folderNotifs.firstOrNull()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = pressScaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(FolderRowShape)
            .background(
                if (isPressed) cs.surfaceContainerHigh.copy(alpha = 0.52f)
                else Color.Transparent
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.clockMorph()
                    onOpenPopup()
                },
                onLongClick = {
                    haptics.swipeThreshold(view)
                    onLongPressFolder()
                }
            )
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconConfig.showIcons) {
            PopupFolderIconView(
                iconStyle = folder.iconStyle,
                previewApps = folderApps,
                iconConfig = iconConfig,
                customIconOverrides = customIconOverrides,
                appRepository = appRepository,
                iconPackManager = iconPackManager
            )
            Spacer(modifier = Modifier.width(16.dp))
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = folder.name,
                    color = cs.onSurface,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = (17.5f * appLabelScale).sp,
                        fontWeight = FontWeight.SemiBold,
                        shadow = wallpaperLabelShadow(appLabelShadow)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                if (iconConfig.showInlineNotifications && totalNotifCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(cs.primaryContainer.copy(alpha = 0.94f))
                            .padding(horizontal = 7.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = totalNotifCount.toString(),
                            color = cs.onPrimaryContainer,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Pop-up folder",
                        tint = cs.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (iconConfig.showInlineNotifications && latestNotif != null) {
                val snippet = remember(latestNotif.title, latestNotif.text) {
                    buildString {
                        if (latestNotif.title.isNotBlank()) append(latestNotif.title)
                        if (latestNotif.title.isNotBlank() && latestNotif.text.isNotBlank()) append(" · ")
                        if (latestNotif.text.isNotBlank()) append(latestNotif.text)
                    }
                }
                if (snippet.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = snippet,
                        color = cs.onSurfaceVariant.copy(alpha = 0.90f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
