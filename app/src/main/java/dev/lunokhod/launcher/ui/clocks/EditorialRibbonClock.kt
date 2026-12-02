package dev.lunokhod.launcher.ui.clocks

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lunokhod.launcher.R
import dev.lunokhod.launcher.data.ClockConfig
import dev.lunokhod.launcher.data.CustomFontEntry
import dev.lunokhod.launcher.data.FontManager
import dev.lunokhod.launcher.ui.theme.ExpressiveShapes

/**
 * Style 4: Editorial Duo-Tone Clock.
 * Pairs chunky wide Roboto Flex hours with lush soft Fraunces editorial serif minutes
 * framed inside a sculpted tonal capsule and a living breathing colon.
 */
@Composable
fun EditorialRibbonClock(
    time: TimeParts,
    config: ClockConfig,
    clockFontId: String,
    customFonts: List<CustomFontEntry>,
    fontManager: FontManager,
    palette: ClockPalette,
    modifier: Modifier = Modifier
) {
    val hourFont = fontManager.getClockFontFamily(
        clockFontId = clockFontId,
        preferredResId = R.font.roboto_flex,
        weight = config.weight.coerceIn(500f, 1000f),
        width = config.width.coerceIn(70f, 130f),
        opticalSize = 112f,
        customFonts = customFonts
    )
    val serifMinuteFont = fontManager.getClockFontFamily(
        clockFontId = clockFontId,
        preferredResId = R.font.fraunces,
        weight = (config.weight * 0.78f).coerceIn(300f, 800f),
        width = 100f,
        soft = 100f,
        customFonts = customFonts
    )

    val colonScaleState = if (config.showSeconds) {
        val infinite = rememberInfiniteTransition(label = "editorialPulse")
        infinite.animateFloat(
            initialValue = 0.82f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "colonScale"
        )
    } else null

    val shadow = remember {
        Shadow(
            color = Color.Black.copy(alpha = 0.20f),
            offset = Offset(0f, 4f),
            blurRadius = 12f
        )
    }
    val pillShape = remember(config.sharpCorners) {
        RoundedCornerShape(if (config.sharpCorners) 10.dp else 28.dp)
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SpringDigit(
            char = time.h1,
            color = palette.hourColor,
            fontFamily = hourFont,
            fontSize = (74f * config.scale).sp,
            lineHeight = (74f * config.scale).sp,
            shadow = shadow
        )
        SpringDigit(
            char = time.h2,
            color = palette.hourColor,
            fontFamily = hourFont,
            fontSize = (74f * config.scale).sp,
            lineHeight = (74f * config.scale).sp,
            shadow = shadow
        )

        Spacer(modifier = Modifier.width(8.dp))

        // Breathing M3 Expressive colon — reads state ONLY in draw phase (0 recompositions/sec!)
        Column(
            modifier = Modifier.graphicsLayer {
                val s = colonScaleState?.value ?: 1f
                scaleX = s
                scaleY = s
            },
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size((11 * config.scale).dp)
                    .clip(ExpressiveShapes.clover4Shape)
                    .background(palette.accentColor)
            )
            Box(
                modifier = Modifier
                    .size(width = (9 * config.scale).dp, height = (16 * config.scale).dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(palette.minuteColor)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Editorial soft-serif minute ribbon
        Box(
            modifier = Modifier
                .clip(pillShape)
                .background(palette.tertiaryTileBg)
                .padding(horizontal = (16 * config.scale).dp, vertical = (4 * config.scale).dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                SpringDigit(
                    char = time.m1,
                    color = palette.tertiaryTileFg,
                    fontFamily = serifMinuteFont,
                    fontSize = (64f * config.scale).sp,
                    lineHeight = (68f * config.scale).sp
                )
                SpringDigit(
                    char = time.m2,
                    color = palette.tertiaryTileFg,
                    fontFamily = serifMinuteFont,
                    fontSize = (64f * config.scale).sp,
                    lineHeight = (68f * config.scale).sp
                )
            }
        }

        if (config.showSeconds || time.amPm != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (time.amPm != null) {
                    Text(
                        text = time.amPm,
                        color = palette.subtleText,
                        style = TextStyle(
                            fontFamily = hourFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = (12f * config.scale).sp
                        )
                    )
                }
                if (config.showSeconds) {
                    Text(
                        text = time.secondText,
                        color = palette.accentColor,
                        style = TextStyle(
                            fontFamily = serifMinuteFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = (18f * config.scale).sp,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
        }
    }
}
