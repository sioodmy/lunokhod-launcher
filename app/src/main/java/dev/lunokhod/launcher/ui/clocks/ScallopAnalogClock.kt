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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lunokhod.launcher.R
import dev.lunokhod.launcher.data.ClockConfig
import dev.lunokhod.launcher.data.CustomFontEntry
import dev.lunokhod.launcher.data.FontManager
import dev.lunokhod.launcher.data.SystemStatus
import dev.lunokhod.launcher.ui.theme.ExpressiveShapes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Style 3: Google Clock Material 3 Expressive Scalloped Cookie Analog Timepiece.
 * Combines a living sculpted 12-sided cookie / sunny / clover dial with plump rounded
 * M3 hands and a companion editorial date + digital whisper column.
 */
@Composable
fun ScallopAnalogClock(
    time: TimeParts,
    status: SystemStatus,
    config: ClockConfig,
    clockFontId: String,
    customFonts: List<CustomFontEntry>,
    fontManager: FontManager,
    palette: ClockPalette,
    modifier: Modifier = Modifier
) {
    val dialShapes = ExpressiveShapes.analogDialShapes
    val dialShape = dialShapes[config.analogShapeVariant.coerceIn(0, dialShapes.lastIndex)]

    val slowDriftState = if (config.showSeconds) {
        val infinite = rememberInfiniteTransition(label = "analogBezel")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 90_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dialRotation"
        )
    } else null

    val hourAngleTarget = ((time.hour12 % 12) + time.minute / 60f) * 30f
    val minuteAngleTarget = (time.minute + time.second / 60f) * 6f
    val secondAngleTarget = time.second * 6f

    val hourAngleState = animateFloatAsState(
        targetValue = hourAngleTarget,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 220f),
        label = "hourAngle"
    )
    val minuteAngleState = animateFloatAsState(
        targetValue = minuteAngleTarget,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 240f),
        label = "minuteAngle"
    )
    val secondAngleState = animateFloatAsState(
        targetValue = secondAngleTarget,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 300f),
        label = "secondAngle"
    )

    val labelFont = fontManager.getClockFontFamily(
        clockFontId = clockFontId,
        preferredResId = R.font.bricolage_grotesque,
        weight = config.weight.coerceIn(400f, 800f),
        width = config.width.coerceIn(75f, 100f),
        customFonts = customFonts
    )

    val dialSize = (138 * config.scale).dp

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier.size(dialSize),
            contentAlignment = Alignment.Center
        ) {
            // Rotating scalloped bezel layer runs purely on GPU (zero recompositions)
            Box(
                modifier = Modifier
                    .size(dialSize)
                    .graphicsLayer {
                        rotationZ = slowDriftState?.value ?: 0f
                    }
                    .clip(dialShape)
                    .background(palette.dialSurface)
            )
            Canvas(modifier = Modifier.size(dialSize)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val radius = size.minDimension * 0.43f

                // Subtle inner machined dial recess
                drawCircle(
                    color = palette.dialRim.copy(alpha = 0.14f),
                    radius = radius * 0.94f,
                    center = Offset(cx, cy)
                )

                // Subtle cardinal pill ticks & minor hour dots
                for (i in 0 until 12) {
                    val rad = (i * 30.0 - 90.0) * PI / 180.0
                    val cosA = cos(rad).toFloat()
                    val sinA = sin(rad).toFloat()
                    if (i % 3 == 0) {
                        val inner = radius * 0.76f
                        val outer = radius * 0.89f
                        drawLine(
                            color = palette.dialRim.copy(alpha = 0.80f),
                            start = Offset(cx + cosA * inner, cy + sinA * inner),
                            end = Offset(cx + cosA * outer, cy + sinA * outer),
                            strokeWidth = size.minDimension * 0.034f,
                            cap = StrokeCap.Round
                        )
                    } else {
                        val pos = radius * 0.83f
                        drawCircle(
                            color = palette.dialRim.copy(alpha = 0.50f),
                            radius = size.minDimension * 0.016f,
                            center = Offset(cx + cosA * pos, cy + sinA * pos)
                        )
                    }
                }

                // Plump M3 Expressive Hour Hand with subtle counterweight tail
                val hRad = (hourAngleState.value - 90f) * (PI / 180.0)
                val hLen = radius * 0.52f
                val hTail = radius * 0.12f
                drawLine(
                    color = palette.hourColor,
                    start = Offset(cx - cos(hRad).toFloat() * hTail, cy - sin(hRad).toFloat() * hTail),
                    end = Offset(cx + cos(hRad).toFloat() * hLen, cy + sin(hRad).toFloat() * hLen),
                    strokeWidth = size.minDimension * 0.092f,
                    cap = StrokeCap.Round
                )

                // Sleek Rounded Minute Hand with counterweight tail
                val mRad = (minuteAngleState.value - 90f) * (PI / 180.0)
                val mLen = radius * 0.78f
                val mTail = radius * 0.14f
                drawLine(
                    color = palette.minuteColor,
                    start = Offset(cx - cos(mRad).toFloat() * mTail, cy - sin(mRad).toFloat() * mTail),
                    end = Offset(cx + cos(mRad).toFloat() * mLen, cy + sin(mRad).toFloat() * mLen),
                    strokeWidth = size.minDimension * 0.056f,
                    cap = StrokeCap.Round
                )

                // Floating Sculptural Second Orb (or subtle accent dot)
                if (config.showSeconds) {
                    val sRad = (secondAngleState.value - 90f) * (PI / 180.0)
                    val sOrbit = radius * 0.80f
                    drawCircle(
                        color = palette.accentColor,
                        radius = size.minDimension * 0.044f,
                        center = Offset(cx + cos(sRad).toFloat() * sOrbit, cy + sin(sRad).toFloat() * sOrbit)
                    )
                }

                // Crisp center pivot jewel
                drawCircle(
                    color = palette.accentColor,
                    radius = size.minDimension * 0.048f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = palette.dialSurface,
                    radius = size.minDimension * 0.018f,
                    center = Offset(cx, cy)
                )
            }
        }

        // Companion vertical editorial date & digital whisper
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(if (config.sharpCorners) 6.dp else 99.dp))
                    .background(palette.primaryTileBg)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = status.dayOfWeekFull.uppercase(),
                    color = palette.primaryTileFg,
                    style = TextStyle(
                        fontFamily = labelFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = (11f * config.scale).sp,
                        letterSpacing = 1.1.sp
                    )
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = status.dayAndMonthShort,
                color = palette.hourColor,
                style = TextStyle(
                    fontFamily = labelFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (28f * config.scale).sp,
                    letterSpacing = (-0.6).sp
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = buildString {
                    append(time.hourText)
                    append(":")
                    append(time.minuteText)
                    if (config.showSeconds) append(":${time.secondText}")
                    if (time.amPm != null) append(" ${time.amPm}")
                },
                color = palette.subtleText,
                style = TextStyle(
                    fontFamily = labelFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (15f * config.scale).sp,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}
