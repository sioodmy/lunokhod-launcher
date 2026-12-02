package dev.lunokhod.launcher.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lunokhod.launcher.data.AppEntry
import dev.lunokhod.launcher.data.AppRepository
import dev.lunokhod.launcher.data.IconConfig
import dev.lunokhod.launcher.data.IconPackManager
import dev.lunokhod.launcher.data.PopupFolderIconStyle
import dev.lunokhod.launcher.ui.theme.ExpressiveShapes

fun folderGlyphFor(style: PopupFolderIconStyle): ImageVector = when (style) {
    PopupFolderIconStyle.MOSAIC, PopupFolderIconStyle.FOLDER -> Icons.Rounded.Folder
    PopupFolderIconStyle.CHAT -> Icons.Rounded.ChatBubble
    PopupFolderIconStyle.MUSIC -> Icons.Rounded.MusicNote
    PopupFolderIconStyle.CAMERA -> Icons.Rounded.CameraAlt
    PopupFolderIconStyle.WORK -> Icons.Rounded.Work
    PopupFolderIconStyle.FINANCE -> Icons.Rounded.AccountBalance
    PopupFolderIconStyle.GAMES -> Icons.Rounded.SportsEsports
    PopupFolderIconStyle.TRAVEL -> Icons.Rounded.Flight
    PopupFolderIconStyle.HEALTH -> Icons.Rounded.Favorite
    PopupFolderIconStyle.CODE -> Icons.Rounded.Code
    PopupFolderIconStyle.SHOPPING -> Icons.Rounded.ShoppingBag
    PopupFolderIconStyle.NEWS -> Icons.AutoMirrored.Rounded.MenuBook
    PopupFolderIconStyle.STAR -> Icons.Rounded.Star
    PopupFolderIconStyle.ROCKET -> Icons.Rounded.RocketLaunch
    PopupFolderIconStyle.BOLT -> Icons.Rounded.Bolt
}

/**
 * Material 3 Expressive Pop-up Folder icon:
 * Renders either a live 2×2 mini-app mosaic or a sculpted M3 glyph inside the user's
 * active ExpressiveIconShape drawn via zero-clip Canvas drawPath.
 */
@Composable
fun PopupFolderIconView(
    iconStyle: PopupFolderIconStyle,
    previewApps: List<AppEntry>,
    iconConfig: IconConfig,
    customIconOverrides: Map<String, String>,
    appRepository: AppRepository,
    iconPackManager: IconPackManager,
    modifier: Modifier = Modifier,
    sizeOverride: Dp? = null
) {
    val cs = MaterialTheme.colorScheme
    val size = sizeOverride ?: iconConfig.sizeDp.dp
    val shape = iconConfig.shape
    val bgColor = if (iconStyle == PopupFolderIconStyle.MOSAIC && previewApps.isNotEmpty()) {
        cs.surfaceContainerHighest.copy(alpha = 0.88f)
    } else {
        cs.primaryContainer.copy(alpha = 0.94f)
    }

    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val path = ExpressiveShapes
                    .buildAndroidMaskPath(shape, size.roundToPx().coerceAtLeast(1))
                    .asComposePath()
                onDrawBehind {
                    drawPath(path = path, color = bgColor)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (iconStyle == PopupFolderIconStyle.MOSAIC && previewApps.isNotEmpty()) {
            val miniSize = size * 0.34f
            val gap = (size * 0.045f).coerceAtLeast(2.dp)
            val items = previewApps.take(4)
            Column(
                verticalArrangement = Arrangement.spacedBy(gap),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(size * 0.12f)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    items.getOrNull(0)?.let { app ->
                        AppIconView(
                            app = app,
                            iconConfig = iconConfig,
                            perAppOverride = customIconOverrides[app.componentKey],
                            appRepository = appRepository,
                            iconPackManager = iconPackManager,
                            sizeOverride = miniSize
                        )
                    }
                    items.getOrNull(1)?.let { app ->
                        AppIconView(
                            app = app,
                            iconConfig = iconConfig,
                            perAppOverride = customIconOverrides[app.componentKey],
                            appRepository = appRepository,
                            iconPackManager = iconPackManager,
                            sizeOverride = miniSize
                        )
                    }
                }
                if (items.size > 2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        items.getOrNull(2)?.let { app ->
                            AppIconView(
                                app = app,
                                iconConfig = iconConfig,
                                perAppOverride = customIconOverrides[app.componentKey],
                                appRepository = appRepository,
                                iconPackManager = iconPackManager,
                                sizeOverride = miniSize
                            )
                        }
                        items.getOrNull(3)?.let { app ->
                            AppIconView(
                                app = app,
                                iconConfig = iconConfig,
                                perAppOverride = customIconOverrides[app.componentKey],
                                appRepository = appRepository,
                                iconPackManager = iconPackManager,
                                sizeOverride = miniSize
                            )
                        }
                    }
                }
            }
        } else {
            Icon(
                imageVector = folderGlyphFor(iconStyle),
                contentDescription = null,
                tint = cs.onPrimaryContainer,
                modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}
