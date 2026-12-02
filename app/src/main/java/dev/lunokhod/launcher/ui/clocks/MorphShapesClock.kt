package dev.lunokhod.launcher.ui.clocks

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import dev.lunokhod.launcher.R
import dev.lunokhod.launcher.data.ClockConfig
import dev.lunokhod.launcher.data.CustomFontEntry
import dev.lunokhod.launcher.data.FontManager
import dev.lunokhod.launcher.ui.haptics.LocalHapticEngine
import dev.lunokhod.launcher.ui.theme.ExpressiveShapes
import dev.lunokhod.launcher.ui.theme.MorphPolygonShape

/**
 * Style 2: Signature Google Material 3 Expressive 2×2 Morphing Shape Tiles Clock.
 * Each digit lives inside a living RoundedPolygon from MaterialShapes that smoothly
 * morphs using androidx.graphics.shapes.Morph with spring overshoot whenever the digit
 * ticks or when the user playfully taps a tile.
 */
@Composable
fun MorphShapesClock(
    time: TimeParts,
    config: ClockConfig,
    clockFontId: String,
    customFonts: List<CustomFontEntry>,
    fontManager: FontManager,
    palette: ClockPalette,
    pulseTrigger: Int,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticEngine.current
    val digitFont = fontManager.getClockFontFamily(
        clockFontId = clockFontId,
        preferredResId = R.font.bricolage_grotesque,
        weight = config.weight.coerceIn(500f, 800f),
        width = config.width.coerceIn(75f, 100f),
        opticalSize = 72f,
        customFonts = customFonts
    )

    val tileSize = (64 * config.scale).dp
    val gap = (6 * config.scale).dp

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                MorphingDigitTile(
                    digit = time.h1,
                    shapeSeedOffset = 0 + pulseTrigger,
                    bgColor = palette.primaryTileBg,
                    fgColor = palette.primaryTileFg,
                    fontFamily = digitFont,
                    tileSize = tileSize,
                    scale = config.scale,
                    onTileTap = { haptics.clockMorph() }
                )
                MorphingDigitTile(
                    digit = time.h2,
                    shapeSeedOffset = 3 + pulseTrigger,
                    bgColor = palette.secondaryTileBg,
                    fgColor = palette.secondaryTileFg,
                    fontFamily = digitFont,
                    tileSize = tileSize,
                    scale = config.scale,
                    modifier = Modifier.offset(y = (5 * config.scale).dp),
                    onTileTap = { haptics.clockMorph() }
                )
            }
            Row(
                modifier = Modifier.offset(x = (12 * config.scale).dp),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                MorphingDigitTile(
                    digit = time.m1,
                    shapeSeedOffset = 5 + pulseTrigger,
                    bgColor = palette.tertiaryTileBg,
                    fgColor = palette.tertiaryTileFg,
                    fontFamily = digitFont,
                    tileSize = tileSize,
                    scale = config.scale,
                    onTileTap = { haptics.clockMorph() }
                )
                MorphingDigitTile(
                    digit = time.m2,
                    shapeSeedOffset = 8 + pulseTrigger,
                    bgColor = palette.dialSurface,
                    fgColor = palette.hourColor,
                    fontFamily = digitFont,
                    tileSize = tileSize,
                    scale = config.scale,
                    modifier = Modifier.offset(y = (-4 * config.scale).dp),
                    onTileTap = { haptics.clockMorph() }
                )
            }
        }

        if (config.showSeconds || time.amPm != null) {
            Box(
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(if (config.sharpCorners) 8.dp else 99.dp))
                    .background(palette.tertiaryTileBg.copy(alpha = 0.88f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (config.showSeconds) ":${time.secondText}" else time.amPm.orEmpty(),
                    color = palette.tertiaryTileFg,
                    style = TextStyle(
                        fontFamily = digitFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = (13f * config.scale).sp,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}

@Composable
private fun MorphingDigitTile(
    digit: Char,
    shapeSeedOffset: Int,
    bgColor: Color,
    fgColor: Color,
    fontFamily: FontFamily,
    tileSize: Dp,
    scale: Float,
    modifier: Modifier = Modifier,
    onTileTap: () -> Unit
) {
    val shapes = ExpressiveShapes.morphCycle
    var localTapCount by remember { mutableIntStateOf(0) }
    val targetIdx = ((digit.digitToIntOrNull() ?: 0) + shapeSeedOffset + localTapCount) % shapes.size

    var fromIdx by remember { mutableIntStateOf(targetIdx) }
    var toIdx by remember { mutableIntStateOf(targetIdx) }
    val progress = remember { Animatable(1f) }
    val popScale = remember { Animatable(1f) }

    LaunchedEffect(targetIdx) {
        if (targetIdx != toIdx) {
            fromIdx = toIdx
            toIdx = targetIdx
            progress.snapTo(0f)
            popScale.snapTo(0.88f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.50f, stiffness = 260f)
            )
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = 360f)
            )
        }
    }

    val morph = remember(fromIdx, toIdx) {
        Morph(shapes[fromIdx], shapes[toIdx])
    }
    val rotation = ((toIdx - fromIdx) * 18f) * (1f - progress.value)
    val morphShape = MorphPolygonShape(
        morph = morph,
        progress = progress.value,
        rotationDegrees = rotation
    )

    Box(
        modifier = modifier
            .size(tileSize)
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            }
            .clip(morphShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        bgColor,
                        bgColor.copy(alpha = (bgColor.alpha * 0.86f).coerceIn(0.6f, 1f))
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                localTapCount += 1
                onTileTap()
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = digit.toString(),
            color = fgColor,
            style = TextStyle(
                fontFamily = fontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (36f * scale).sp,
                fontFeatureSettings = "tnum"
            )
        )
    }
}
