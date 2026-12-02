package dev.lunokhod.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.toPath
import dev.lunokhod.launcher.ui.haptics.LocalHapticEngine
import dev.lunokhod.launcher.ui.theme.ExpressiveShapes
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * High-performance Niagara Alphabet Wave Scrubber (0 recompositions during thumb glide!):
 * - touchY & waveStrength are read strictly in graphicsLayer / offset phases
 * - onSectionSelected fires ONLY when the active section letter actually changes
 * - Floating MaterialShapes badge morphs smoothly between RoundedPolygons per letter
 */
@Composable
fun AlphabetWaveRail(
    sections: List<Char>,
    activeSection: Char?,
    isLeftHanded: Boolean,
    onSectionSelected: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    if (sections.isEmpty()) return

    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticEngine.current
    val view = LocalView.current
    val density = LocalDensity.current

    val railHeightState = remember { mutableFloatStateOf(1f) }
    val touchYState = remember { mutableFloatStateOf(0f) }
    var isTouching by remember { mutableStateOf(false) }
    var currentIndex by remember { mutableIntStateOf(-1) }

    val waveStrengthState = animateFloatAsState(
        targetValue = if (isTouching) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "railWaveStrength"
    )

    val maxArchPx = with(density) { 40.dp.toPx() }
    val sigmaPx = with(density) { 64.dp.toPx() }
    val invTwoSigmaSq = 1f / (2f * sigmaPx * sigmaPx)
    val directionSign = if (isLeftHanded) 1f else -1f
    val bubbleSizePx = with(density) { 74.dp.roundToPx() }
    val bubbleXOffsetPx = with(density) { if (isLeftHanded) 76.dp.roundToPx() else (-76).dp.roundToPx() }

    Box(
        modifier = modifier
            .width(44.dp)
            .fillMaxHeight()
            .onSizeChanged { railHeightState.floatValue = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(sections) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val h = railHeightState.floatValue
                    isTouching = true
                    touchYState.floatValue = down.position.y.coerceIn(0f, h)
                    haptics.railEnter(view)

                    var lastEmitted = -1
                    fun maybeEmit(y: Float) {
                        val frac = (y / railHeightState.floatValue).coerceIn(0f, 0.9999f)
                        val idx = (frac * sections.size).toInt().coerceIn(0, sections.lastIndex)
                        if (idx != lastEmitted) {
                            lastEmitted = idx
                            currentIndex = idx
                            haptics.alphabetTick(view)
                            onSectionSelected(sections[idx])
                        }
                    }

                    maybeEmit(touchYState.floatValue)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        change.consume()
                        val nextY = change.position.y.coerceIn(0f, railHeightState.floatValue)
                        touchYState.floatValue = nextY
                        maybeEmit(nextY)
                    }

                    isTouching = false
                    currentIndex = -1
                    haptics.railExit(view)
                }
            },
        contentAlignment = if (isLeftHanded) Alignment.CenterStart else Alignment.CenterEnd
    ) {
        val count = sections.size.coerceAtLeast(1)
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(34.dp)
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            sections.forEachIndexed { index, ch ->
                val isSelected = (isTouching && index == currentIndex) || (!isTouching && activeSection == ch)

                Text(
                    text = ch.toString(),
                    color = if (isSelected) cs.primary else cs.onSurface.copy(alpha = 0.72f),
                    fontSize = if (ch == '★') 12.sp else 11.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    modifier = Modifier.graphicsLayer {
                        val ws = waveStrengthState.value
                        if (ws > 0.005f) {
                            val step = railHeightState.floatValue / count
                            val centerY = (index + 0.5f) * step
                            val dist = touchYState.floatValue - centerY
                            val gaussian = exp(-(dist * dist) * invTwoSigmaSq) * ws
                            val scale = 1f + 0.62f * gaussian + if (isSelected) 0.12f else 0f
                            translationX = directionSign * maxArchPx * gaussian
                            scaleX = scale
                            scaleY = scale
                        } else {
                            translationX = 0f
                            scaleX = 1f
                            scaleY = 1f
                        }
                    }
                )
            }
        }

        // Floating Morphing MaterialShapes Thumb Bubble — positioned in layout phase (no recomposition on move!)
        val activeChar = if (currentIndex in sections.indices) sections[currentIndex] else activeSection
        AnimatedVisibility(
            visible = isTouching && activeChar != null,
            enter = fadeIn() + scaleIn(
                initialScale = 0.55f,
                animationSpec = spring(dampingRatio = 0.56f, stiffness = 420f)
            ),
            exit = fadeOut() + scaleOut(targetScale = 0.62f),
            modifier = Modifier
                .align(if (isLeftHanded) Alignment.TopStart else Alignment.TopEnd)
                .offset {
                    val maxY = (railHeightState.floatValue - bubbleSizePx).roundToInt().coerceAtLeast(0)
                    val clampedY = (touchYState.floatValue - bubbleSizePx * 0.5f)
                        .roundToInt()
                        .coerceIn(0, maxY)
                    IntOffset(x = bubbleXOffsetPx, y = clampedY)
                }
        ) {
            MorphingRailBubble(
                letter = activeChar ?: '★',
                shapeIndex = currentIndex.coerceAtLeast(0)
            )
        }
    }
}

@Composable
private fun MorphingRailBubble(
    letter: Char,
    shapeIndex: Int
) {
    val cs = MaterialTheme.colorScheme
    val steps = ExpressiveShapes.precomputedMorphCycle
    val stepIdx = shapeIndex % steps.size
    val progress = remember { Animatable(1f) }

    LaunchedEffect(stepIdx) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.56f, stiffness = 400f)
        )
    }

    val cached = steps[stepIdx]
    val androidPath = remember { android.graphics.Path() }
    val matrix = remember { android.graphics.Matrix() }
    val bgColor = cs.primaryContainer

    Box(
        modifier = Modifier.size(74.dp),
        contentAlignment = Alignment.Center
    ) {
        // Direct Canvas drawPath using precomputed Morph (ZERO solver math, ZERO stencil clip!)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = progress.value.coerceIn(0f, 1f)
            androidPath.rewind()
            cached.morph.toPath(p, androidPath)

            val scale = min(size.width / cached.width, size.height / cached.height)
            matrix.reset()
            matrix.postTranslate(-cached.centerX, -cached.centerY)
            matrix.postRotate((1f - p) * 18f)
            matrix.postScale(scale, scale)
            matrix.postTranslate(size.width * 0.5f, size.height * 0.5f)
            androidPath.transform(matrix)

            drawPath(path = androidPath.asComposePath(), color = bgColor)
        }
        Text(
            text = letter.toString(),
            color = cs.onPrimaryContainer,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Black
        )
    }
}
