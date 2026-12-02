package dev.lunokhod.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lunokhod.launcher.data.IconPackInfo
import dev.lunokhod.launcher.data.IconPackManager
import dev.lunokhod.launcher.data.PackDrawableEntry

@Composable
fun IconPickerDialog(
    appName: String,
    activePackPackage: String?,
    availablePacks: List<IconPackInfo>,
    hasOverride: Boolean,
    iconPackManager: IconPackManager,
    onSelect: (packPkg: String, drawableName: String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var selectedPackPkg by remember(activePackPackage, availablePacks) {
        mutableStateOf(activePackPackage ?: availablePacks.firstOrNull()?.packageName)
    }
    var filter by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf<List<PackDrawableEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(selectedPackPkg) {
        val pkg = selectedPackPkg ?: return@LaunchedEffect
        loading = true
        entries = iconPackManager.listPackDrawables(pkg)
        loading = false
    }

    val filtered = remember(entries, filter) {
        val q = filter.trim().lowercase()
        if (q.isEmpty()) entries.take(160)
        else entries.filter { it.drawableName.lowercase().contains(q) || it.displayName.lowercase().contains(q) }.take(160)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Icon for $appName",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (availablePacks.isEmpty()) {
                    Text(
                        text = "No third-party icon packs detected yet. Install any ADW/Nova/Lawnchair-compatible icon pack from Play Store or F-Droid and it will appear here automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(availablePacks, key = { it.packageName }) { pack ->
                            FilterChip(
                                selected = selectedPackPkg == pack.packageName,
                                onClick = { selectedPackPkg = pack.packageName },
                                label = { Text(pack.label, maxLines = 1) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = filter,
                        onValueChange = { filter = it },
                        singleLine = true,
                        placeholder = { Text("Search pack icons…") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(270.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            loading -> LoadingIndicator()
                            filtered.isEmpty() -> Text(
                                text = "No matching icons in this pack.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            else -> {
                                val pkg = selectedPackPkg.orEmpty()
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(4),
                                    contentPadding = PaddingValues(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(filtered, key = { it.drawableName }) { entry ->
                                        PackDrawableCell(
                                            packPkg = pkg,
                                            entry = entry,
                                            iconPackManager = iconPackManager,
                                            onClick = { onSelect(pkg, entry.drawableName) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
        dismissButton = {
            if (hasOverride) {
                TextButton(onClick = onReset) { Text("Reset default") }
            }
        }
    )
}

@Composable
private fun PackDrawableCell(
    packPkg: String,
    entry: PackDrawableEntry,
    iconPackManager: IconPackManager,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val bmp by produceState<ImageBitmap?>(initialValue = null, packPkg, entry.drawableName) {
        value = iconPackManager.loadPackDrawablePreview(packPkg, entry.drawableName)
    }
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(cs.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        bmp?.let {
            Image(
                bitmap = it,
                contentDescription = entry.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(40.dp)
            )
        }
    }
}
