package dev.lunokhod.launcher.ui.settings

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lunokhod.launcher.data.AppEntry
import dev.lunokhod.launcher.data.AppRepository
import dev.lunokhod.launcher.data.ExpressiveIconShape
import dev.lunokhod.launcher.data.IconPackInfo
import dev.lunokhod.launcher.data.IconPackManager
import dev.lunokhod.launcher.data.IconStyleMode
import dev.lunokhod.launcher.data.LauncherConfig
import dev.lunokhod.launcher.ui.components.AppIconView
import dev.lunokhod.launcher.ui.haptics.LocalHapticEngine
import dev.lunokhod.launcher.ui.home.LauncherViewModel
import dev.lunokhod.launcher.ui.theme.ExpressiveShapes
import dev.lunokhod.launcher.ui.theme.RoundedPolygonShape
import kotlin.math.roundToInt

@Composable
fun IconsStudioScreen(
    config: LauncherConfig,
    sampleApps: List<AppEntry>,
    iconPacks: List<IconPackInfo>,
    appRepository: AppRepository,
    iconPackManager: IconPackManager,
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticEngine.current
    val icons = config.icons

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioTopBar(
                title = "Icon Packs & Shapes",
                subtitle = "Custom icon packs, M3 Monochrome & MaterialShapes",
                onBack = onBack
            )
        }

        // Live 4-App Showcase Stage
        item {
            Surface(
                color = cs.surfaceContainerHighest,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (sampleApps.isEmpty()) {
                            Text(
                                text = "Installed app previews appear here",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        } else {
                            sampleApps.forEach { app ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(68.dp)
                                ) {
                                    AppIconView(
                                        app = app,
                                        iconConfig = icons,
                                        perAppOverride = config.feel.customIconOverrides[app.componentKey],
                                        appRepository = appRepository,
                                        iconPackManager = iconPackManager
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = app.displayLabel,
                                        style = MaterialTheme.typography.labelSmall,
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

        // Icon Rendering Style Mode
        item {
            SectionHeading("Icon Treatment")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconStyleMode.entries.forEach { mode ->
                    val selected = icons.styleMode == mode
                    Surface(
                        color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (selected) Modifier.border(1.5.dp, cs.primary, RoundedCornerShape(20.dp))
                                else Modifier
                            )
                            .clickable {
                                haptics.alphabetTick()
                                viewModel.updateIcons { it.copy(styleMode = mode) }
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Material 3 Expressive Shape Mask Selector
        item {
            SectionHeading("Material 3 Expressive Icon Shape")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ExpressiveIconShape.entries) { shapeOpt ->
                    val selected = icons.shape == shapeOpt
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(if (selected) cs.primaryContainer else cs.surfaceContainerHigh)
                            .clickable {
                                haptics.clockMorph()
                                viewModel.updateIcons { it.copy(shape = shapeOpt) }
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(ExpressiveShapes.iconShapeFor(shapeOpt))
                                .background(if (selected) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.45f))
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = shapeOpt.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) cs.onPrimaryContainer else cs.onSurface
                        )
                    }
                }
            }
        }

        // Installed Third-Party Icon Packs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeading("Installed Icon Packs (${iconPacks.size})")
                IconButton(onClick = {
                    haptics.alphabetTick()
                    viewModel.refreshIconPacks()
                }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Rescan icon packs", tint = cs.primary)
                }
            }

            val totalRows = iconPacks.size + 1
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                // Built-in / System entry
                val systemSelected = icons.iconPackPackage == null
                Surface(
                    color = if (systemSelected) cs.primaryContainer else cs.surfaceContainerHigh,
                    shape = ExpressiveShapes.segmentedItemShape(0, totalRows),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.confirm()
                            viewModel.selectIconPack(null)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedPolygonShape(MaterialShapes.Cookie7Sided))
                                .background(if (systemSelected) cs.primary else cs.surfaceContainerHighest),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Apps,
                                null,
                                tint = if (systemSelected) cs.onPrimary else cs.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "System Adaptive Icons",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (systemSelected) cs.onPrimaryContainer else cs.onSurface
                            )
                            Text(
                                text = "Original icons with M3 Expressive shape & monochrome support",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (systemSelected) cs.onPrimaryContainer.copy(alpha = 0.8f) else cs.onSurfaceVariant
                            )
                        }
                        if (systemSelected) {
                            Icon(Icons.Rounded.Check, null, tint = cs.primary)
                        }
                    }
                }

                iconPacks.forEachIndexed { idx, pack ->
                    val selected = icons.iconPackPackage == pack.packageName
                    val previewBmp = remember(pack.packageName) {
                        pack.previewIcon?.let { d ->
                            val b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                            val c = Canvas(b)
                            d.setBounds(0, 0, 96, 96)
                            d.draw(c)
                            b
                        }
                    }
                    Surface(
                        color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                        shape = ExpressiveShapes.segmentedItemShape(idx + 1, totalRows),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.confirm()
                                viewModel.selectIconPack(pack.packageName)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(cs.surfaceContainerHighest),
                                contentAlignment = Alignment.Center
                            ) {
                                if (previewBmp != null) {
                                    Image(
                                        bitmap = previewBmp.asImageBitmap(),
                                        contentDescription = pack.label,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pack.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) cs.onPrimaryContainer else cs.onSurface
                                )
                                Text(
                                    text = pack.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) cs.onPrimaryContainer.copy(alpha = 0.78f) else cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (selected) {
                                Icon(Icons.Rounded.Check, null, tint = cs.primary)
                            }
                        }
                    }
                }
            }

            if (iconPacks.isEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Install any Nova, Lawnchair, ADW, or Arcticons icon pack and tap refresh — Lunokhod supports appfilter.xml, calendar icons, icon masking, and per-app overrides.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }

        // Size & Display Switches
        item {
            SectionHeading("Sizing & Display")
            Surface(
                color = cs.surfaceContainerHigh,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(18.dp)) {
                    HapticSliderRow(
                        label = "Icon Size",
                        valueText = "${icons.sizeDp} dp",
                        value = icons.sizeDp.toFloat(),
                        range = 34f..58f,
                        stepBucket = 2f,
                        onChange = { v -> viewModel.updateIcons { it.copy(sizeDp = v.roundToInt()) } }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveSwitchRow(
                    title = "Show App Icons",
                    subtitle = "Turn off for ultra-minimalist typographic Niagara mode",
                    checked = icons.showIcons,
                    shape = ExpressiveShapes.segmentedItemShape(0, 2),
                    onCheckedChange = { v ->
                        haptics.alphabetTick()
                        viewModel.updateIcons { it.copy(showIcons = v) }
                    }
                )
                ExpressiveSwitchRow(
                    title = "Inline Notification Previews",
                    subtitle = "Show badge count & message preview directly under app names",
                    checked = icons.showInlineNotifications,
                    shape = ExpressiveShapes.segmentedItemShape(1, 2),
                    onCheckedChange = { v ->
                        haptics.alphabetTick()
                        viewModel.updateIcons { it.copy(showInlineNotifications = v) }
                    }
                )
            }
            Spacer(modifier = Modifier.height(26.dp))
        }
    }
}
