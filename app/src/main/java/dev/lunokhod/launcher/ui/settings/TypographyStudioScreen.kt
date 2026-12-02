package dev.lunokhod.launcher.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lunokhod.launcher.data.FontManager
import dev.lunokhod.launcher.data.LauncherConfig
import dev.lunokhod.launcher.ui.haptics.LocalHapticEngine
import dev.lunokhod.launcher.ui.home.LauncherViewModel
import dev.lunokhod.launcher.ui.components.wallpaperLabelShadow
import dev.lunokhod.launcher.ui.theme.ExpressiveShapes
import dev.lunokhod.launcher.ui.theme.RoundedPolygonShape
import kotlin.math.roundToInt

@Composable
fun TypographyStudioScreen(
    config: LauncherConfig,
    fontManager: FontManager,
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticEngine.current
    val allFonts = remember(config.font.customFonts) {
        fontManager.allFonts(config.font.customFonts)
    }

    var importBanner by remember { mutableStateOf<String?>(null) }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importCustomFont(uri) { result ->
                result.onSuccess { entry ->
                    haptics.confirm()
                    importBanner = "Imported & applied \"${entry.displayName}\""
                }.onFailure { err ->
                    haptics.softDismiss()
                    importBanner = err.message ?: "Failed to import font file."
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioTopBar(
                title = "Typography & Fonts",
                subtitle = "Bundled variable fonts + custom .ttf / .otf import",
                onBack = onBack
            )
        }

        // Live Specimen Preview Card
        item {
            Surface(
                color = cs.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Lunokhod 14:32",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Zażółć gęślą jaźń · The quick brown fox",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = (17.5f * config.font.appLabelScale).sp,
                            shadow = wallpaperLabelShadow(config.font.appLabelShadow)
                        ),
                        color = cs.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            haptics.appLaunch()
                            fontPickerLauncher.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/octet-stream", "*/*"))
                        },
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Import .ttf / .otf font")
                    }
                    importBanner?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.primary
                        )
                    }
                }
            }
        }

        // App Label Size Slider
        item {
            SectionHeading("App Label Scale")
            Surface(
                color = cs.surfaceContainerHigh,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(18.dp)) {
                    HapticSliderRow(
                        label = "App Name Size",
                        valueText = "${(config.font.appLabelScale * 100).roundToInt()}%",
                        value = config.font.appLabelScale,
                        range = 0.85f..1.30f,
                        stepBucket = 0.05f,
                        onChange = { scale -> viewModel.updateFont { it.copy(appLabelScale = scale) } }
                    )
                }
            }
        }

        item {
            SectionHeading("App Label Shadow")
            Surface(
                color = cs.surfaceContainerHigh,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(18.dp)) {
                    HapticSliderRow(
                        label = "Shadow Intensity",
                        valueText = if (config.font.appLabelShadow == 0f) "Off" else "${(config.font.appLabelShadow * 100).roundToInt()}%",
                        value = config.font.appLabelShadow,
                        range = 0f..1f,
                        stepBucket = 0.05f,
                        onChange = { strength -> viewModel.updateFont { it.copy(appLabelShadow = strength) } }
                    )
                }
            }
        }

        // Launcher UI Font List
        item {
            SectionHeading("Launcher Typeface")
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                allFonts.forEachIndexed { idx, descriptor ->
                    val selected = config.font.uiFontId == descriptor.id
                    val previewFamily = remember(descriptor.id, config.font.customFonts) {
                        fontManager.getUiFontFamily(descriptor.id, config.font.customFonts)
                    }
                    Surface(
                        color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                        shape = ExpressiveShapes.segmentedItemShape(idx, allFonts.size),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.confirm()
                                viewModel.updateFont { it.copy(uiFontId = descriptor.id) }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = descriptor.displayName,
                                        fontFamily = previewFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = if (selected) cs.onPrimaryContainer else cs.onSurface
                                    )
                                    if (descriptor.isVariable) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(if (selected) cs.primary else cs.surfaceContainerHighest)
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "VAR",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = descriptor.subtitle,
                                    fontFamily = previewFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) cs.onPrimaryContainer.copy(alpha = 0.8f) else cs.onSurfaceVariant
                                )
                            }

                            if (descriptor.isCustom) {
                                IconButton(
                                    onClick = {
                                        val entry = config.font.customFonts.firstOrNull { it.id == descriptor.id }
                                        if (entry != null) {
                                            haptics.softDismiss()
                                            viewModel.deleteCustomFont(entry)
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete font",
                                        tint = cs.error
                                    )
                                }
                            }

                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedPolygonShape(MaterialShapes.Cookie7Sided))
                                        .background(cs.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Check, null, tint = cs.onPrimary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Independent Clock Typeface Override
        item {
            SectionHeading("Clock Typeface Override")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "match_clock_design") {
                    FilterChip(
                        selected = config.font.clockFontId == "match_clock_design",
                        onClick = {
                            haptics.alphabetTick()
                            viewModel.updateFont { it.copy(clockFontId = "match_clock_design") }
                        },
                        label = { Text("Clock's Signature Font") }
                    )
                }
                items(allFonts, key = { "clock_${it.id}" }) { desc ->
                    FilterChip(
                        selected = config.font.clockFontId == desc.id,
                        onClick = {
                            haptics.alphabetTick()
                            viewModel.updateFont { it.copy(clockFontId = desc.id) }
                        },
                        label = { Text(desc.displayName) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(26.dp))
        }
    }
}
