package dev.lunokhod.launcher.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/** Text-only shadow, scaled with display density and contrasted against the label color. */
@Composable
fun wallpaperLabelShadow(strength: Float): Shadow? {
    if (strength <= 0f) return null
    val color = if (MaterialTheme.colorScheme.onSurface.luminance() > 0.5f) Color.Black else Color.White
    return with(LocalDensity.current) {
        Shadow(
            color = color.copy(alpha = strength.coerceIn(0f, 1f)),
            offset = Offset(0f, 1.dp.toPx()),
            blurRadius = 3.dp.toPx()
        )
    }
}
