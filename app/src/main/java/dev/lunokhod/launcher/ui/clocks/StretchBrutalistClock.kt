package dev.lunokhod.launcher.ui.clocks

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lunokhod.launcher.R
import dev.lunokhod.launcher.data.ClockConfig
import dev.lunokhod.launcher.data.CustomFontEntry
import dev.lunokhod.launcher.data.FontManager
import kotlinx.coroutines.delay

/**
 * Style 6: Android 16 Adaptive Stretch Brutalist Clock.
 * Monumental wide/condensed Roboto Flex typography anchored by a sculpted vertical
 * gradient accent rail. Supports live variable-width elastic stretching on pulse/tick
 * and Android 16's signature Sharp vs. Rounded treatment.
 */
@Composable
fun StretchBrutalistClock(
    time: TimeParts,
    config: ClockConfig,
    clockFontId: String,
    customFonts: List<CustomFontEntry>,
    fontManager: FontManager,
    palette: ClockPalette,
    pulseTrigger: Int,
    modifier: Modifier = Modifier
) {
    var stretched by remember { mutableStateOf(false) }
    LaunchedEffect(pulseTrigger, time.minute) {
        if (pulseTrigger > 0) {
            stretched = true
            delay(280)
            stretched = false
        }
    }

    val liveWidth by animateFloatAsState(
        targetValue = (config.width + if (stretched) 26f else 0f).coerceIn(55f, 150f),
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 260f),
        label = "stretchWidth"
    )
    val liveWeight by animateFloatAsState(
        targetValue = (config.weight + if (stretched) 120f else 0f).coerceIn(250f, 1000f),
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 280f),
        label = "stretchWeight"
    )

    val stretchFont = fontManager.getClockFontFamily(
        clockFontId = clockFontId,
        preferredResId = R.font.roboto_flex,
        weight = liveWeight,
        width = liveWidth,
        opticalSize = 144f,
        customFonts = customFonts
    )

    val shadow = Shadow(
        color = Color.Black.copy(alpha = 0.24f),
        offset = Offset(0f, 5f),
        blurRadius = 18f
    )
    val barCorner = if (config.sharpCorners) 2.dp else 99.dp
    val badgeCorner = if (config.sharpCorners) 4.dp else 14.dp

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Sculpted Swiss/M3E vertical gradient spine
        Box(
            modifier = Modifier
                .width(7.dp)
                .height((96 * config.scale).dp)
                .clip(RoundedCornerShape(barCorner))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(palette.hourColor, palette.minuteColor, palette.accentColor)
                    )
                )
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                SpringDigit(
                    char = time.h1,
                    color = palette.hourColor,
                    fontFamily = stretchFont,
                    fontSize = (78f * config.scale).sp,
                    lineHeight = (74f * config.scale).sp,
                    shadow = shadow
                )
                SpringDigit(
                    char = time.h2,
                    color = palette.hourColor,
                    fontFamily = stretchFont,
                    fontSize = (78f * config.scale).sp,
                    lineHeight = (74f * config.scale).sp,
                    shadow = shadow
                )
                Text(
                    text = ":",
                    color = palette.accentColor,
                    style = TextStyle(
                        fontFamily = stretchFont,
                        fontSize = (64f * config.scale).sp,
                        lineHeight = (70f * config.scale).sp,
                        shadow = shadow
                    ),
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                SpringDigit(
                    char = time.m1,
                    color = palette.minuteColor,
                    fontFamily = stretchFont,
                    fontSize = (78f * config.scale).sp,
                    lineHeight = (74f * config.scale).sp,
                    shadow = shadow
                )
                SpringDigit(
                    char = time.m2,
                    color = palette.minuteColor,
                    fontFamily = stretchFont,
                    fontSize = (78f * config.scale).sp,
                    lineHeight = (74f * config.scale).sp,
                    shadow = shadow
                )
            }

            if (config.showSeconds || time.amPm != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (config.showSeconds) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(badgeCorner))
                                .background(palette.primaryTileBg)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "SEC ${time.secondText}",
                                color = palette.primaryTileFg,
                                style = TextStyle(
                                    fontFamily = stretchFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = (11f * config.scale).sp,
                                    letterSpacing = 0.8.sp,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                    if (time.amPm != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(badgeCorner))
                                .background(palette.tertiaryTileBg)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = time.amPm,
                                color = palette.tertiaryTileFg,
                                style = TextStyle(
                                    fontFamily = stretchFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = (11f * config.scale).sp,
                                    letterSpacing = 0.8.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
