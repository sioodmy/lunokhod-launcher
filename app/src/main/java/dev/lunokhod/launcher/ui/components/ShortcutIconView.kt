package dev.lunokhod.launcher.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import dev.lunokhod.launcher.data.AppRepository
import dev.lunokhod.launcher.data.AppShortcutItem
import dev.lunokhod.launcher.data.PopupShortcutRef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ShortcutIconView(shortcut: AppShortcutItem, appRepository: AppRepository) {
    ShortcutIcon(shortcut, shortcut.shortLabel, appRepository) {
        appRepository.getShortcutIcon(shortcut)
    }
}

@Composable
fun ShortcutIconView(shortcut: PopupShortcutRef, appRepository: AppRepository) {
    ShortcutIcon(shortcut, shortcut.label, appRepository) {
        appRepository.getShortcutIcon(shortcut)
    }
}

@Composable
private fun ShortcutIcon(
    shortcutKey: Any,
    label: String,
    appRepository: AppRepository,
    loadDrawable: () -> Drawable?
) {
    val size = 28.dp
    val sizePx = with(LocalDensity.current) { size.roundToPx() }.coerceAtLeast(1)
    val bitmap by produceState<ImageBitmap?>(null, shortcutKey, appRepository, sizePx) {
        value = null
        value = withContext(Dispatchers.IO) {
            loadDrawable()?.toBitmap(sizePx, sizePx)?.asImageBitmap()
        }
    }

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = label.take(1).uppercase(),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
