package dev.lunokhod.launcher.ui.clocks

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lunokhod.launcher.R
import dev.lunokhod.launcher.data.ClockConfig
import dev.lunokhod.launcher.data.CustomFontEntry
import dev.lunokhod.launcher.data.FontManager
import kotlin.math.PI
import kotlin.math.sin

/**
 * Style 5: Kinetic Wave Capsule Clock.
 * Sculpted nested tonal M3 Expressive capsules paired with a live animated
 * sinusoidal Material 3 Expressive wavy progress track showing minute/hour flow.
 */
@Composable
fun KineticWaveClock(
    time: TimeParts,
    config: ClockConfig,
    clockFontId: String,
    customFonts: List<CustomFontEntry>,
    fontManager: FontManager,
    palette: ClockPalette,
    modifier: Modifier = Modifier
) {
    val font = fontManager.getClockFontFamily(
        clockFontId = clockFontId,
        preferredResId = R.font.space_grotesk,
        weight = config.weight.coerceIn(400f, 750f),
        width = config.width,
        customFonts = customFonts
    )

    val infinite = rememberInfiniteTransition(label = "wavyPhase")
    val wavePhaseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val targetProgress = if (config.showSeconds) time.minuteFraction else time.hourFraction
    val animatedProgressState = animateFloatAsState(
        targetValue = targetProgress.coerceIn(0.05f, 1f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 200f),
        label = "waveProgress"
    )
    val wavePath = remember { Path() }

    val cornerOuter = if (config.sharpCorners) 10.dp else 28.dp
    val cornerInner = if (config.sharpCorners) 6.dp else 18.dp
    val digitSize = (54f * config.scale).sp
    val lineHeight = (56f * config.scale).sp

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Hours pill
            Box(
                modifier = Modifier
                    .clip(
                        RoundedCornerShape(
                            topStart = cornerOuter,
                            bottomStart = cornerOuter,
                            topEnd = cornerInner,
                            bottomEnd = cornerInner
                        )
                    )
                    .background(palette.primaryTileBg)
                    .padding(horizontal = (16 * config.scale).dp, vertical = (6 * config.scale).dp),
                contentAlignment = Alignment.Center
            ) {
                Row {
                    SpringDigit(time.h1, palette.primaryTileFg, font, digitSize, lineHeight)
                    SpringDigit(time.h2, palette.primaryTileFg, font, digitSize, lineHeight)
                }
            }

            // Minutes capsule with complementary tonal fill
            Box(
                modifier = Modifier
                    .clip(
                        RoundedCornerShape(
                            topStart = cornerInner,
                            bottomStart = cornerInner,
                            topEnd = cornerOuter,
                            bottomEnd = cornerOuter
                        )
                    )
                    .background(palette.secondaryTileBg)
                    .padding(horizontal = (16 * config.scale).dp, vertical = (6 * config.scale).dp),
                contentAlignment = Alignment.Center
            ) {
                Row {
                    SpringDigit(time.m1, palette.secondaryTileFg, font, digitSize, lineHeight)
                    SpringDigit(time.m2, palette.secondaryTileFg, font, digitSize, lineHeight)
                }
            }

            if (config.showSeconds || time.amPm != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(if (config.sharpCorners) 6.dp else 16.dp))
                        .background(palette.tertiaryTileBg)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (config.showSeconds) time.secondText else time.amPm.orEmpty(),
                        color = palette.tertiaryTileFg,
                        style = TextStyle(
                            fontFamily = font,
                            fontWeight = FontWeight.Bold,
                            fontSize = (14f * config.scale).sp,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Live Material 3 Expressive Wavy Progress Track — reads animated states strictly in draw phase!
        Canvas(
            modifier = Modifier
                .width((212 * config.scale).dp)
                .height(16.dp)
        ) {
            val wavePhase = wavePhaseState.value
            val animatedProgress = animatedProgressState.value
            val midY = size.height * 0.5f
            val strokePx = 4.dp.toPx()
            val ampPx = 3.6.dp.toPx()
            val wavelength = 24.dp.toPx()
            val activeEndX = (size.width * animatedProgress).coerceIn(strokePx, size.width - strokePx)

            // Inactive calm straight track
            drawLine(
                color = palette.dialSurface.copy(alpha = 0.72f),
                start = Offset(activeEndX + 6.dp.toPx(), midY),
                end = Offset(size.width, midY),
                strokeWidth = strokePx * 0.85f,
                cap = StrokeCap.Round
            )

            // Active animated sinusoidal M3E wave (reuses Path, zero allocations)
            wavePath.rewind()
            val step = 3f
            var x = 0f
            var first = true
            while (x <= activeEndX) {
                val theta = (x / wavelength) * (2.0 * PI) - wavePhase
                val y = midY + sin(theta).toFloat() * ampPx
                if (first) {
                    wavePath.moveTo(x, y)
                    first = false
                } else {
                    wavePath.lineTo(x, y)
                }
                x += step
            }
            drawPath(
                path = wavePath,
                color = palette.accentColor,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Glowing progress head orb
            val endTheta = (activeEndX / wavelength) * (2.0 * PI) - wavePhase
            val endY = midY + sin(endTheta).toFloat() * ampPx
            drawCircle(
                color = palette.hourColor,
                radius = 4.8.dp.toPx(),
                center = Offset(activeEndX, endY)
            )
        }
    }
}
