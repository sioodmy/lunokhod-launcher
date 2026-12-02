package dev.lunokhod.launcher.ui.components

import android.graphics.Rect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lunokhod.launcher.data.AppEntry
import dev.lunokhod.launcher.data.AppNotificationSummary
import dev.lunokhod.launcher.data.AppRepository
import dev.lunokhod.launcher.data.IconConfig
import dev.lunokhod.launcher.data.IconPackManager
import dev.lunokhod.launcher.ui.haptics.LocalHapticEngine
import dev.lunokhod.launcher.ui.theme.ExpressiveShapes
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Ultra-smooth Tactile Niagara App Row optimized for 90/120Hz scrolling:
 * - Zero state writes during scroll (LayoutCoordinates stored in plain ref, bounds computed only on tap)
 * - Swipe-right offset & scale read strictly in layout/draw phases
 * - No per-row blur Shadow offscreen layers
 */
@Composable
fun AppRowItem(
    app: AppEntry,
    iconConfig: IconConfig,
    perAppOverride: String?,
    appLabelScale: Float,
    notification: AppNotificationSummary?,
    isFavorite: Boolean,
    showFavoriteMarker: Boolean,
    hasCustomPopup: Boolean = false,
    appRepository: AppRepository,
    iconPackManager: IconPackManager,
    onLaunch: (Rect?) -> Unit,
    onOpenActions: () -> Unit,
    onSwipeRightPopup: (() -> Unit)? = null,
    appLabelShadow: Float = 0f,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticEngine.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val swipeThresholdPx = with(density) { 54.dp.toPx() }
    val maxSwipePx = with(density) { 86.dp.toPx() }
    val dragOffset = remember { Animatable(0f) }
    var isSwiping by remember { mutableStateOf(false) }
    var thresholdCrossed by remember { mutableStateOf(false) }

    // Plain ref avoids allocating Rects or triggering state reads on every scroll pixel
    val coordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "appRowPress"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(app.componentKey) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        thresholdCrossed = false
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (dragAmount > 0f || dragOffset.value > 0f) {
                            change.consume()
                            if (!isSwiping) isSwiping = true
                            val damped = if (dragOffset.value > swipeThresholdPx) dragAmount * 0.32f else dragAmount * 0.78f
                            val next = (dragOffset.value + damped).coerceIn(0f, maxSwipePx)
                            scope.launch { dragOffset.snapTo(next) }
                            if (!thresholdCrossed && next >= swipeThresholdPx) {
                                thresholdCrossed = true
                                haptics.swipeThreshold(view)
                            } else if (thresholdCrossed && next < swipeThresholdPx * 0.75f) {
                                thresholdCrossed = false
                            }
                        }
                    },
                    onDragEnd = {
                        val trigger = dragOffset.value >= swipeThresholdPx
                        scope.launch {
                            dragOffset.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.56f, stiffness = 380f)
                            )
                            isSwiping = false
                            thresholdCrossed = false
                        }
                        if (trigger) {
                            if (onSwipeRightPopup != null) onSwipeRightPopup() else onOpenActions()
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            dragOffset.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 400f))
                            isSwiping = false
                            thresholdCrossed = false
                        }
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        // Only compose swipe action pill while actively swiping right
        if (isSwiping) {
            Box(
                modifier = Modifier
                    .padding(start = 6.dp)
                    .size(38.dp)
                    .graphicsLayer {
                        val p = (dragOffset.value / swipeThresholdPx).coerceIn(0f, 1.2f)
                        val s = 0.55f + 0.50f * p.coerceAtMost(1.1f)
                        scaleX = s
                        scaleY = s
                        alpha = p.coerceIn(0f, 1f)
                    }
                    .clip(ExpressiveShapes.cookie7Shape)
                    .background(if (thresholdCrossed) cs.primary else cs.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "App actions",
                    tint = if (thresholdCrossed) cs.onPrimary else cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Main tactile row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coordsRef[0] = it }
                .offset { IntOffset(dragOffset.value.roundToInt(), 0) }
                .graphicsLayer {
                    val s = pressScaleState.value
                    scaleX = s
                    scaleY = s
                }
                .clip(RoundedCornerShape(22.dp))
                .background(
                    if (isPressed) cs.surfaceContainerHigh.copy(alpha = 0.52f)
                    else Color.Transparent
                )
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        haptics.appLaunch(view)
                        val c = coordsRef[0]
                        val rect = if (c != null && c.isAttached) {
                            val b = c.boundsInWindow()
                            Rect(
                                b.left.roundToInt(),
                                b.top.roundToInt(),
                                b.right.roundToInt(),
                                b.bottom.roundToInt()
                            )
                        } else null
                        onLaunch(rect)
                    },
                    onLongClick = {
                        haptics.swipeThreshold(view)
                        onOpenActions()
                    }
                )
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (iconConfig.showIcons) {
                AppIconView(
                    app = app,
                    iconConfig = iconConfig,
                    perAppOverride = perAppOverride,
                    appRepository = appRepository,
                    iconPackManager = iconPackManager
                )
                Spacer(modifier = Modifier.width(16.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = app.displayLabel,
                        color = cs.onSurface,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = (17.5f * appLabelScale).sp,
                            fontWeight = FontWeight.Medium,
                            shadow = wallpaperLabelShadow(appLabelShadow)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (showFavoriteMarker && isFavorite) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Favorite",
                            tint = cs.primary.copy(alpha = 0.88f),
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    if (iconConfig.showInlineNotifications && notification != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(cs.primaryContainer.copy(alpha = 0.92f))
                                .padding(horizontal = 7.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = notification.count.toString(),
                                color = cs.onPrimaryContainer,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (hasCustomPopup) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Has pop-up",
                            tint = cs.onSurfaceVariant.copy(alpha = 0.48f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (iconConfig.showInlineNotifications && notification != null) {
                    val snippet = remember(notification.title, notification.text) {
                        buildString {
                            if (notification.title.isNotBlank()) append(notification.title)
                            if (notification.title.isNotBlank() && notification.text.isNotBlank()) append(" · ")
                            if (notification.text.isNotBlank()) append(notification.text)
                        }
                    }
                    if (snippet.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = snippet,
                            color = cs.onSurfaceVariant.copy(alpha = 0.90f),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
