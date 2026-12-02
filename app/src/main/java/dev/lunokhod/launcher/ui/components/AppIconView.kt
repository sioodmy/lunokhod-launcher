package dev.lunokhod.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.lunokhod.launcher.data.AppEntry
import dev.lunokhod.launcher.data.AppRepository
import dev.lunokhod.launcher.data.IconConfig
import dev.lunokhod.launcher.data.IconPackManager
import dev.lunokhod.launcher.data.IconStyleMode

/**
 * Zero-clip GPU quad icon view!
 * Icon masking (Cookie7, Clover4, Arch, Puffy, etc.) and tonal container backgrounds
 * are pre-baked onto the cached [ImageBitmap] once on Dispatchers.IO inside [IconPackManager],
 * eliminating Skia Vulkan stencil clips during 90/120Hz scrolling.
 */
@Composable
fun AppIconView(
    app: AppEntry,
    iconConfig: IconConfig,
    perAppOverride: String?,
    appRepository: AppRepository,
    iconPackManager: IconPackManager,
    modifier: Modifier = Modifier,
    sizeOverride: Dp? = null
) {
    val cs = MaterialTheme.colorScheme
    val size = sizeOverride ?: iconConfig.sizeDp.dp
    val monoTintArgb = cs.onPrimaryContainer.toArgb()
    val containerBgArgb = when (iconConfig.styleMode) {
        IconStyleMode.MONOCHROME_M3 -> cs.primaryContainer.copy(alpha = 0.92f).toArgb()
        IconStyleMode.TONAL_CONTAINER -> cs.surfaceContainerHigh.copy(alpha = 0.88f).toArgb()
        IconStyleMode.ORIGINAL -> cs.surfaceContainerHigh.copy(alpha = 0.25f).toArgb()
    }

    val cached = remember(
        app.componentKey,
        iconConfig.iconPackPackage,
        perAppOverride,
        iconConfig.styleMode,
        iconConfig.shape,
        containerBgArgb,
        monoTintArgb
    ) {
        iconPackManager.getCachedAppIcon(
            componentName = app.componentName,
            iconPackPackage = iconConfig.iconPackPackage,
            perAppOverride = perAppOverride,
            styleMode = iconConfig.styleMode,
            iconShape = iconConfig.shape,
            containerBgArgb = containerBgArgb,
            monochromeTintArgb = monoTintArgb
        )
    }

    val imageBitmap by produceState<ImageBitmap?>(
        initialValue = cached,
        keys = arrayOf<Any?>(
            app.componentKey,
            iconConfig.iconPackPackage,
            perAppOverride,
            iconConfig.styleMode,
            iconConfig.shape,
            containerBgArgb,
            monoTintArgb
        )
    ) {
        if (cached != null) {
            value = cached
        } else {
            value = iconPackManager.loadAppIcon(
                componentName = app.componentName,
                fallbackDrawable = { appRepository.getBadgedDrawable(app.componentKey) },
                iconPackPackage = iconConfig.iconPackPackage,
                perAppOverride = perAppOverride,
                styleMode = iconConfig.styleMode,
                iconShape = iconConfig.shape,
                containerBgArgb = containerBgArgb,
                monochromeTintArgb = monoTintArgb
            )
        }
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        val bmp = imageBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = app.displayLabel,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(cs.surfaceContainerHigh.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = app.displayLabel.take(1).uppercase(),
                    color = cs.onPrimaryContainer,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (app.isWorkProfile) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(cs.tertiaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Work,
                    contentDescription = "Work profile",
                    tint = cs.onTertiaryContainer,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}
