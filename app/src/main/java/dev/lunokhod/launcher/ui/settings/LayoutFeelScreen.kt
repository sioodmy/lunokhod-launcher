package dev.lunokhod.launcher.ui.settings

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.lunokhod.launcher.data.AppEntry
import dev.lunokhod.launcher.data.HapticIntensity
import dev.lunokhod.launcher.data.LauncherConfig
import dev.lunokhod.launcher.data.LauncherPalette
import dev.lunokhod.launcher.data.ThemeMode
import dev.lunokhod.launcher.ui.haptics.LocalHapticEngine
import dev.lunokhod.launcher.ui.home.LauncherViewModel
import dev.lunokhod.launcher.ui.theme.ExpressiveShapes
import dev.lunokhod.launcher.ui.theme.RoundedPolygonShape
import kotlin.math.roundToInt

@Composable
fun LayoutFeelScreen(
    config: LauncherConfig,
    hiddenApps: List<AppEntry>,
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticEngine.current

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
                title = "Theme, Haptics & Feel",
                subtitle = "Monet palette, tactile choreography & one-handed ergonomics",
                onBack = onBack
            )
        }

        item {
            SectionHeading("Home Widget Position & Spacing")
            Surface(
                color = cs.surfaceContainerHigh,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Move the entire clock/widget stack. Y is measured below the status bar, or from the top edge when it is hidden.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    HapticSliderRow(
                        label = "Stack Y / top margin",
                        valueText = "${config.feel.widgetTopMarginDp} dp",
                        value = config.feel.widgetTopMarginDp.toFloat(),
                        range = 0f..480f,
                        stepBucket = 4f,
                        onChange = { value ->
                            viewModel.updateFeel { it.copy(widgetTopMarginDp = value.roundToInt()) }
                        }
                    )
                    HapticSliderRow(
                        label = "Gap before apps",
                        valueText = "${config.feel.widgetAppsGapDp} dp",
                        value = config.feel.widgetAppsGapDp.toFloat(),
                        range = 0f..240f,
                        stepBucket = 4f,
                        onChange = { value ->
                            viewModel.updateFeel { it.copy(widgetAppsGapDp = value.roundToInt()) }
                        }
                    )
                    TextButton(onClick = {
                        haptics.confirm()
                        viewModel.updateFeel { it.copy(widgetTopMarginDp = 34, widgetAppsGapDp = 34) }
                    }) {
                        Text("Reset position & spacing")
                    }
                }
            }
        }

        // Expressive Palette Picker
        item {
            SectionHeading("Color Palette")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(LauncherPalette.entries) { palette ->
                    val selected = config.theme.palette == palette
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(if (selected) cs.primaryContainer else cs.surfaceContainerHigh)
                            .then(
                                if (selected) Modifier.border(1.5.dp, cs.primary, RoundedCornerShape(22.dp))
                                else Modifier
                            )
                            .clickable {
                                haptics.clockMorph()
                                viewModel.updateTheme { it.copy(palette = palette) }
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedPolygonShape(MaterialShapes.Sunny))
                                .background(Color(palette.accentHex))
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = palette.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) cs.onPrimaryContainer else cs.onSurface
                        )
                    }
                }
            }
        }

        // Theme Mode (System / Dark / Light)
        item {
            SectionHeading("Surface Tone")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = config.theme.mode == mode,
                        onClick = {
                            haptics.alphabetTick()
                            viewModel.updateTheme { it.copy(mode = mode) }
                        },
                        label = { Text(mode.displayName) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Wallpaper Scrim Readability Slider
        item {
            Surface(
                color = cs.surfaceContainerHigh,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(18.dp)) {
                    HapticSliderRow(
                        label = "Wallpaper Scrim Contrast",
                        valueText = "${(config.theme.wallpaperScrimAlpha * 100).roundToInt()}%",
                        value = config.theme.wallpaperScrimAlpha,
                        range = 0f..0.75f,
                        stepBucket = 0.05f,
                        onChange = { v -> viewModel.updateTheme { it.copy(wallpaperScrimAlpha = v) } }
                    )
                }
            }
        }

        // Haptic Engine Choreography Intensity
        item {
            SectionHeading("Tactile Haptics")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HapticIntensity.entries.forEach { level ->
                    val selected = config.feel.hapticIntensity == level
                    Surface(
                        color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                haptics.intensity = level
                                haptics.confirm()
                                viewModel.updateFeel { it.copy(hapticIntensity = level) }
                            }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = level.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Niagara Ergonomics
        item {
            SectionHeading("One-Handed Ergonomics")
            val toggles = listOf(
                Triple("Left-Handed Mode", "Alphabet position: left when on, right when off", config.feel.leftHandedRail) to { v: Boolean ->
                    viewModel.updateFeel { it.copy(leftHandedRail = v) }
                },
                Triple("Swipe Down for Notifications", "Off makes swipe-down open Instant Search instead", config.feel.swipeDownOpensNotifications) to { v: Boolean ->
                    viewModel.updateFeel { it.copy(swipeDownOpensNotifications = v) }
                },
                Triple("Floating Search Pill", "Show a minimal Search pill at the bottom of Home", config.feel.showBottomActionPill) to { v: Boolean ->
                    viewModel.updateFeel { it.copy(showBottomActionPill = v) }
                },
                Triple("Show Status Bar", "Hide for ultra-clean immersive wallpaper canvas", config.feel.showStatusBar) to { v: Boolean ->
                    viewModel.updateFeel { it.copy(showStatusBar = v) }
                }
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                toggles.forEachIndexed { idx, (meta, setter) ->
                    val (title, desc, checked) = meta
                    ExpressiveSwitchRow(
                        title = title,
                        subtitle = desc,
                        checked = checked,
                        shape = ExpressiveShapes.segmentedItemShape(idx, toggles.size),
                        onCheckedChange = {
                            haptics.alphabetTick()
                            setter(it)
                        }
                    )
                }
            }
        }

        // Hidden Apps Manager
        if (hiddenApps.isNotEmpty()) {
            item {
                SectionHeading("Hidden Apps (${hiddenApps.size})")
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    hiddenApps.forEachIndexed { idx, app ->
                        Surface(
                            color = cs.surfaceContainerHigh,
                            shape = ExpressiveShapes.segmentedItemShape(idx, hiddenApps.size),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.displayLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = cs.onSurface
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        haptics.confirm()
                                        viewModel.unhideApp(app.componentKey)
                                    }
                                ) {
                                    Icon(Icons.Rounded.Visibility, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                                    Text("Restore")
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(26.dp)) }
    }
}
