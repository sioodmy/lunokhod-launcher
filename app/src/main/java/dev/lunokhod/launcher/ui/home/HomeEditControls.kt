package dev.lunokhod.launcher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

@Composable
internal fun HomeDragHandle(label: String, onDrag: (Float) -> Unit, onFinish: () -> Unit) {
    val density = LocalDensity.current
    val drag by rememberUpdatedState(onDrag)
    val finish by rememberUpdatedState(onFinish)
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().pointerInput(Unit) {
            detectVerticalDragGestures(
                onVerticalDrag = { change, amount -> change.consume(); drag(amount / density.density) },
                onDragEnd = { finish() }, onDragCancel = { finish() }
            )
        }
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.DragHandle, contentDescription = label)
            Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
internal fun ReorderableHomeRow(
    editing: Boolean,
    onMove: (Int) -> Boolean,
    onFinish: () -> Unit,
    content: @Composable () -> Unit
) {
    var offset by remember { mutableFloatStateOf(0f) }
    var height by remember { mutableIntStateOf(1) }
    var dragging by remember { mutableStateOf(false) }
    val move by rememberUpdatedState(onMove)
    val finish by rememberUpdatedState(onFinish)
    Row(
        Modifier.fillMaxWidth().onSizeChanged { height = it.height.coerceAtLeast(1) }
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer { translationY = offset }
            .then(if (dragging) Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(20.dp)) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f)) {
            content()
            // Keep app taps and horizontal gestures out of layout editing.
            if (editing) Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures {} })
        }
        if (editing) {
            Icon(Icons.Rounded.DragHandle, "Drag to reorder",
                modifier = Modifier.size(48.dp).padding(10.dp).pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { dragging = true },
                        onVerticalDrag = { change, amount ->
                            change.consume()
                            offset += amount
                            val direction = if (offset > 0) 1 else -1
                            if (kotlin.math.abs(offset) > height / 2f && move(direction)) {
                                offset -= direction * (height + 2)
                            }
                        },
                        onDragEnd = { offset = 0f; dragging = false; finish() },
                        onDragCancel = { offset = 0f; dragging = false; finish() }
                    )
                })
        }
    }
}
