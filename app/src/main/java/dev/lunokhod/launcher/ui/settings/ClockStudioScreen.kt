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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.lunokhod.launcher.data.ClockColorTint
import dev.lunokhod.launcher.data.ClockStyle
import dev.lunokhod.launcher.data.FontManager
import dev.lunokhod.launcher.data.LauncherConfig
import dev.lunokhod.launcher.data.SystemStatus
import dev.lunokhod.launcher.ui.clocks.ExpressiveClockHost
import dev.lunokhod.launcher.ui.haptics.LocalHapticEngine
import dev.lunokhod.launcher.ui.home.LauncherViewModel
import dev.lunokhod.launcher.ui.theme.ExpressiveShapes
import dev.lunokhod.launcher.ui.theme.RoundedPolygonShape
import kotlin.math.roundToInt

@Composable
fun ClockStudioScreen(
    config: LauncherConfig,
    status: SystemStatus,
    fontManager: FontManager,
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticEngine.current
    val clock = config.clock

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
                title = "Expressive Clocks",
                subtitle = "Google Material 3 Expressive timepieces",
                onBack = onBack
            )
        }

        // Live Interactive Clock Stage
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(32.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                cs.surfaceContainerHighest,
                                cs.primaryContainer.copy(alpha = 0.35f),
                                cs.tertiaryContainer.copy(alpha = 0.28f)
                            )
                        )
                    )
                    .padding(horizontal = 22.dp, vertical = 26.dp)
            ) {
                ExpressiveClockHost(
                    status = status,
                    clockConfig = clock,
                    clockFontId = config.font.clockFontId,
                    customFonts = config.font.customFonts,
                    fontManager = fontManager,
                    nowPlaying = null,
                    onClockClick = {},
                    onClockLongPress = {},
                    onDateClick = {},
                    onMediaPlayPause = {},
                    onMediaNext = {},
                    onMediaPrev = {},
                    onMediaOpenApp = {},
                    showAtAGlance = true
                )
            }
        }

        // 6 Signature M3E Clocks Carousel
        item {
            SectionHeading("Clock Faces")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(ClockStyle.entries) { style ->
                    val selected = clock.style == style
                    Surface(
                        color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .width(168.dp)
                            .then(
                                if (selected) Modifier.border(2.dp, cs.primary, RoundedCornerShape(24.dp))
                                else Modifier
                            )
                            .clickable {
                                haptics.clockMorph()
                                viewModel.updateClock { it.copy(style = style) }
                            }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (selected) cs.primary else cs.surfaceContainerHighest)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = style.tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = style.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (selected) cs.onPrimaryContainer else cs.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = style.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) cs.onPrimaryContainer.copy(alpha = 0.82f) else cs.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }

        // Analog Dial MaterialShapes Picker (shown when Scallop Analog is selected)
        if (clock.style == ClockStyle.SCALLOP_ANALOG) {
            item {
                SectionHeading("Analog Dial Shape")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExpressiveShapes.analogDials.forEachIndexed { idx, (name, poly) ->
                        item(key = name) {
                            val selected = clock.analogShapeVariant == idx
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (selected) cs.primaryContainer else cs.surfaceContainerHigh)
                                    .clickable {
                                        haptics.clockMorph()
                                        viewModel.updateClock { it.copy(analogShapeVariant = idx) }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedPolygonShape(poly))
                                        .background(if (selected) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.45f))
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Color Role Tinting
        item {
            SectionHeading("Color Role")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ClockColorTint.entries) { tint ->
                    FilterChip(
                        selected = clock.colorTint == tint,
                        onClick = {
                            haptics.alphabetTick()
                            viewModel.updateClock { it.copy(colorTint = tint) }
                        },
                        label = { Text(tint.displayName) }
                    )
                }
            }
        }

        // Variable Typography Axis Controls (Android 16 Weight / Width / Scale)
        item {
            SectionHeading("Variable Axes & Proportions")
            Surface(
                color = cs.surfaceContainerHigh,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HapticSliderRow(
                        label = "Weight (wght)",
                        valueText = clock.weight.roundToInt().toString(),
                        value = clock.weight,
                        range = 200f..1000f,
                        stepBucket = 40f,
                        onChange = { v -> viewModel.updateClock { it.copy(weight = v) } }
                    )
                    HapticSliderRow(
                        label = "Width (wdth)",
                        valueText = "${clock.width.roundToInt()}%",
                        value = clock.width,
                        range = 60f..140f,
                        stepBucket = 5f,
                        onChange = { v -> viewModel.updateClock { it.copy(width = v) } }
                    )
                    HapticSliderRow(
                        label = "Clock Size",
                        valueText = "${(clock.scale * 100).roundToInt()}%",
                        value = clock.scale,
                        range = 0.75f..1.30f,
                        stepBucket = 0.05f,
                        onChange = { v -> viewModel.updateClock { it.copy(scale = v) } }
                    )
                }
            }
        }

        // Expressive Toggles
        item {
            SectionHeading("Details & At a Glance")
            val toggles = listOf(
                Triple("Sharp Corners", "Android 16 crisp edge geometry instead of pills", clock.sharpCorners) to { v: Boolean ->
                    viewModel.updateClock { it.copy(sharpCorners = v) }
                },
                Triple("24-Hour Time", "Use 00–23 format", clock.use24Hour) to { v: Boolean ->
                    viewModel.updateClock { it.copy(use24Hour = v) }
                },
                Triple("Live Seconds & Motion", "Show seconds badge, smooth analog orb & wave", clock.showSeconds) to { v: Boolean ->
                    viewModel.updateClock { it.copy(showSeconds = v) }
                },
                Triple("Date Capsule", "Show localized date pill below clock", clock.showDate) to { v: Boolean ->
                    viewModel.updateClock { it.copy(showDate = v) }
                },
                Triple("Next Alarm Chip", "Display upcoming system alarm time", clock.showNextAlarm) to { v: Boolean ->
                    viewModel.updateClock { it.copy(showNextAlarm = v) }
                },
                Triple("Battery Pill", "Show battery level & charging indicator", clock.showBatteryPill) to { v: Boolean ->
                    viewModel.updateClock { it.copy(showBatteryPill = v) }
                },
                Triple("Now Playing Pill", "Show sculpted media controller under clock", clock.showMediaPill) to { v: Boolean ->
                    viewModel.updateClock { it.copy(showMediaPill = v) }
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
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
internal fun HapticSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    stepBucket: Float,
    onChange: (Float) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticEngine.current
    var lastBucket by remember { mutableIntStateOf((value / stepBucket).roundToInt()) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(cs.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = { next ->
                val bucket = (next / stepBucket).roundToInt()
                if (bucket != lastBucket) {
                    lastBucket = bucket
                    haptics.sliderTick()
                }
                onChange(next)
            },
            valueRange = range
        )
    }
}

@Composable
internal fun ExpressiveSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    shape: RoundedCornerShape,
    onCheckedChange: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surfaceContainerHigh,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
