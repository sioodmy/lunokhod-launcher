package dev.lunokhod.launcher.ui.clocks

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.lunokhod.launcher.data.ClockConfig
import dev.lunokhod.launcher.data.ClockStyle
import dev.lunokhod.launcher.data.CustomFontEntry
import dev.lunokhod.launcher.data.FontManager
import dev.lunokhod.launcher.data.NowPlayingState
import dev.lunokhod.launcher.data.SystemStatus
import dev.lunokhod.launcher.ui.components.MediaNowPlayingPill
import dev.lunokhod.launcher.ui.haptics.LocalHapticEngine

/**
 * Unified expressive clock showcase container for the Niagara Home header and live Clock Studio preview.
 * Handles smooth M3E transitions between all 6 clock faces, spring touch feedback, At-a-Glance chips,
 * and the sculpted Now Playing media pill.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpressiveClockHost(
    status: SystemStatus,
    clockConfig: ClockConfig,
    clockFontId: String,
    customFonts: List<CustomFontEntry>,
    fontManager: FontManager,
    nowPlaying: NowPlayingState?,
    onClockClick: () -> Unit,
    onClockLongPress: () -> Unit,
    onDateClick: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaOpenApp: () -> Unit,
    modifier: Modifier = Modifier,
    showAtAGlance: Boolean = true
) {
    val haptics = LocalHapticEngine.current
    val cs = MaterialTheme.colorScheme
    val palette = remember(clockConfig.colorTint, cs) {
        resolveClockPalette(clockConfig.colorTint, cs)
    }
    val timeParts = remember(status.now, clockConfig.use24Hour) {
        status.now.toTimeParts(clockConfig.use24Hour)
    }

    var pulseTrigger by remember { mutableIntStateOf(0) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "clockPressScale"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        pulseTrigger += 1
                        haptics.clockMorph()
                        onClockClick()
                    },
                    onLongClick = {
                        haptics.swipeThreshold()
                        onClockLongPress()
                    }
                )
        ) {
            AnimatedContent(
                targetState = clockConfig.style,
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(
                        initialScale = 0.90f,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 300f)
                    )) togetherWith fadeOut(tween(150))
                },
                label = "clockStyleSwitch"
            ) { style ->
                when (style) {
                    ClockStyle.PIXEL_FLEX -> PixelFlexClock(
                        time = timeParts,
                        config = clockConfig,
                        clockFontId = clockFontId,
                        customFonts = customFonts,
                        fontManager = fontManager,
                        palette = palette,
                        pulseTrigger = pulseTrigger
                    )
                    ClockStyle.MORPH_SHAPES -> MorphShapesClock(
                        time = timeParts,
                        config = clockConfig,
                        clockFontId = clockFontId,
                        customFonts = customFonts,
                        fontManager = fontManager,
                        palette = palette,
                        pulseTrigger = pulseTrigger
                    )
                    ClockStyle.SCALLOP_ANALOG -> ScallopAnalogClock(
                        time = timeParts,
                        status = status,
                        config = clockConfig,
                        clockFontId = clockFontId,
                        customFonts = customFonts,
                        fontManager = fontManager,
                        palette = palette
                    )
                    ClockStyle.EDITORIAL_RIBBON -> EditorialRibbonClock(
                        time = timeParts,
                        config = clockConfig,
                        clockFontId = clockFontId,
                        customFonts = customFonts,
                        fontManager = fontManager,
                        palette = palette
                    )
                    ClockStyle.KINETIC_WAVE -> KineticWaveClock(
                        time = timeParts,
                        config = clockConfig,
                        clockFontId = clockFontId,
                        customFonts = customFonts,
                        fontManager = fontManager,
                        palette = palette
                    )
                    ClockStyle.STRETCH_BRUTALIST -> StretchBrutalistClock(
                        time = timeParts,
                        config = clockConfig,
                        clockFontId = clockFontId,
                        customFonts = customFonts,
                        fontManager = fontManager,
                        palette = palette,
                        pulseTrigger = pulseTrigger
                    )
                }
            }
        }

        if (showAtAGlance) {
            val showDateChip = clockConfig.showDate && clockConfig.style != ClockStyle.SCALLOP_ANALOG
            val showAlarmChip = clockConfig.showNextAlarm && !status.nextAlarmLabel.isNullOrBlank()
            val showBatteryChip = clockConfig.showBatteryPill

            if (showDateChip || showAlarmChip || showBatteryChip) {
                Spacer(modifier = Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showDateChip) {
                        AtAGlancePill(
                            icon = Icons.Rounded.CalendarToday,
                            label = status.formattedDate,
                            bgColor = cs.surfaceContainerHigh.copy(alpha = 0.72f),
                            fgColor = cs.onSurface,
                            sharp = clockConfig.sharpCorners,
                            onClick = {
                                haptics.appLaunch()
                                onDateClick()
                            }
                        )
                    }
                    if (showAlarmChip) {
                        AtAGlancePill(
                            icon = Icons.Rounded.Alarm,
                            label = status.nextAlarmLabel.orEmpty(),
                            bgColor = cs.tertiaryContainer.copy(alpha = 0.76f),
                            fgColor = cs.onTertiaryContainer,
                            sharp = clockConfig.sharpCorners,
                            onClick = {
                                haptics.appLaunch()
                                onClockClick()
                            }
                        )
                    }
                    if (showBatteryChip) {
                        AtAGlancePill(
                            icon = if (status.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                            label = "${status.batteryPercent}%",
                            bgColor = if (status.isCharging) {
                                cs.primaryContainer.copy(alpha = 0.80f)
                            } else {
                                cs.surfaceContainerHigh.copy(alpha = 0.66f)
                            },
                            fgColor = if (status.isCharging) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            sharp = clockConfig.sharpCorners,
                            onClick = null
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = clockConfig.showMediaPill && nowPlaying != null,
                enter = fadeIn(tween(240)) + expandVertically(spring(dampingRatio = 0.7f, stiffness = 320f)),
                exit = fadeOut(tween(180)) + shrinkVertically()
            ) {
                nowPlaying?.let { media ->
                    Column {
                        Spacer(modifier = Modifier.height(12.dp))
                        MediaNowPlayingPill(
                            media = media,
                            onPlayPause = onMediaPlayPause,
                            onNext = onMediaNext,
                            onPrev = onMediaPrev,
                            onOpenApp = onMediaOpenApp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AtAGlancePill(
    icon: ImageVector,
    label: String,
    bgColor: Color,
    fgColor: Color,
    sharp: Boolean,
    onClick: (() -> Unit)?
) {
    val shape = RoundedCornerShape(if (sharp) 8.dp else 99.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(bgColor)
            .then(
                if (onClick != null) {
                    Modifier.combinedClickable(onClick = onClick)
                } else Modifier
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = fgColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
