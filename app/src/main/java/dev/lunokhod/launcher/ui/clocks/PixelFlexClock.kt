package dev.lunokhod.launcher.ui.clocks

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialShapes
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lunokhod.launcher.R
import dev.lunokhod.launcher.data.ClockConfig
import dev.lunokhod.launcher.data.CustomFontEntry
import dev.lunokhod.launcher.data.FontManager
import dev.lunokhod.launcher.ui.theme.ExpressiveShapes
import kotlinx.coroutines.delay

/**
 * Style 1: Android 16 Flagship Material 3 Expressive Variable Stacked Clock.
 * Oversized stacked HH over MM using Roboto Flex multi-axis variation +
 * a living rotating M3 Expressive Sunny/Cookie accent badge.
 */
@Composable
fun PixelFlexClock(
    time: TimeParts,
    config: ClockConfig,
    clockFontId: String,
    customFonts: List<CustomFontEntry>,
    fontManager: FontManager,
    palette: ClockPalette,
    pulseTrigger: Int,
    modifier: Modifier = Modifier
) {
    var weightPulse by remember { mutableStateOf(false) }
    LaunchedEffect(pulseTrigger, time.minute) {
        if (pulseTrigger > 0) {
            weightPulse = true
            delay(240)
            weightPulse = false
        }
    }

    val animatedWeight by animateFloatAsState(
        targetValue = (config.weight + if (weightPulse) 140f else 0f).coerceIn(200f, 1000f),
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 320f),
        label = "flexWeight"
    )
    val animatedWidth by animateFloatAsState(
        targetValue = (config.width + if (weightPulse) 12f else 0f).coerceIn(60f, 140f),
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 320f),
        label = "flexWidth"
    )

    val hourFont = fontManager.getClockFontFamily(
        clockFontId = clockFontId,
        preferredResId = R.font.roboto_flex,
        weight = animatedWeight,
        width = animatedWidth,
        opticalSize = 128f,
        customFonts = customFonts
    )
    val minuteFont = fontManager.getClockFontFamily(
        clockFontId = clockFontId,
        preferredResId = R.font.roboto_flex,
        weight = (animatedWeight - 80f).coerceIn(240f, 960f),
        width = (animatedWidth + 6f).coerceIn(60f, 140f),
        opticalSize = 128f,
        customFonts = customFonts
    )

    // Zero idle GPU redraws when showSeconds=false! Spins continuously only when showSeconds=true,
    // otherwise gives a playful spring twist on each minute tick or tap.
    val spinState = if (config.showSeconds) {
        val infiniteTransition = rememberInfiniteTransition(label = "flexBadgeSpin")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 28_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "badgeAngle"
        )
    } else null
    val impulseAngleState = animateFloatAsState(
        targetValue = ((time.minute + pulseTrigger) * 45f) % 360f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 240f),
        label = "badgeImpulseAngle"
    )

    val digitSize = (78f * config.scale).sp
    val lineHeight = (68f * config.scale).sp
    val shadow = remember {
        Shadow(
            color = Color.Black.copy(alpha = 0.24f),
            offset = Offset(0f, 5f),
            blurRadius = 14f
        )
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy((-6).dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SpringDigit(
                    char = time.h1,
                    color = palette.hourColor,
                    fontFamily = hourFont,
                    fontSize = digitSize,
                    lineHeight = lineHeight,
                    shadow = shadow
                )
                SpringDigit(
                    char = time.h2,
                    color = palette.hourColor,
                    fontFamily = hourFont,
                    fontSize = digitSize,
                    lineHeight = lineHeight,
                    shadow = shadow
                )

                // Expressive rotating M3 shape badge — rotates purely on GPU via graphicsLayer (0 recompositions!)
                Spacer(modifier = Modifier.width(10.dp))
                val badgeShape = if (config.sharpCorners) ExpressiveShapes.sunnyShape else ExpressiveShapes.cookie7Shape
                val badgeSize = (if (config.showSeconds || time.amPm != null) 42 else 26).dp * config.scale
                Box(
                    modifier = Modifier
                        .offset(y = (-4).dp)
                        .size(badgeSize),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(badgeSize)
                            .graphicsLayer { rotationZ = spinState?.value ?: impulseAngleState.value }
                            .clip(badgeShape)
                            .background(palette.tertiaryTileBg)
                    )
                    val badgeLabel = when {
                        config.showSeconds -> time.secondText
                        time.amPm != null -> time.amPm
                        else -> null
                    }
                    if (badgeLabel != null) {
                        Text(
                            text = badgeLabel,
                            color = palette.tertiaryTileFg,
                            style = TextStyle(
                                fontFamily = hourFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = (13f * config.scale).sp,
                                letterSpacing = (-0.3).sp
                            )
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size((8 * config.scale).dp)
                                .clip(ExpressiveShapes.circlePolyShape)
                                .background(palette.tertiaryTileFg)
                        )
                    }
                }
            }

            // Slight staggered horizontal offset gives the unmistakable Android 16 expressive silhouette
            Row(
                modifier = Modifier.offset(x = (14 * config.scale).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpringDigit(
                    char = time.m1,
                    color = palette.minuteColor,
                    fontFamily = minuteFont,
                    fontSize = digitSize,
                    lineHeight = lineHeight,
                    shadow = shadow
                )
                SpringDigit(
                    char = time.m2,
                    color = palette.minuteColor,
                    fontFamily = minuteFont,
                    fontSize = digitSize,
                    lineHeight = lineHeight,
                    shadow = shadow
                )
            }
        }
    }
}

@Composable
internal fun SpringDigit(
    char: Char,
    color: Color,
    fontFamily: FontFamily,
    fontSize: androidx.compose.ui.unit.TextUnit,
    lineHeight: androidx.compose.ui.unit.TextUnit,
    shadow: Shadow? = null,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = char,
        transitionSpec = {
            (slideInVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { height -> height / 3 } +
                fadeIn(tween(220)) +
                scaleIn(
                    initialScale = 0.86f,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 360f)
                ))
                .togetherWith(
                    slideOutVertically(tween(180)) { height -> -height / 3 } +
                        fadeOut(tween(140))
                )
        },
        modifier = modifier,
        label = "springDigit"
    ) { targetChar ->
        Text(
            text = targetChar.toString(),
            color = color,
            style = TextStyle(
                fontFamily = fontFamily,
                fontSize = fontSize,
                lineHeight = lineHeight,
                letterSpacing = (-2.5).sp,
                shadow = shadow,
                fontFeatureSettings = "tnum"
            )
        )
    }
}
