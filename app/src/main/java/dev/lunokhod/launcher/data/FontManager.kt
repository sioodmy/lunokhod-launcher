package dev.lunokhod.launcher.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import dev.lunokhod.launcher.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class FontDescriptor(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val isVariable: Boolean,
    val supportsWidth: Boolean = false,
    val supportsSoft: Boolean = false,
    val isCustom: Boolean = false,
    val resId: Int? = null,
    val customFileName: String? = null
)

class FontManager(private val context: Context) {

    private val customDir: File = File(context.filesDir, "custom_fonts").apply { mkdirs() }
    private val uiFontCache = ConcurrentHashMap<String, FontFamily>()
    private val variableClockCache = ConcurrentHashMap<String, FontFamily>()

    val builtInFonts: List<FontDescriptor> = listOf(
        FontDescriptor(
            id = "bricolage_grotesque",
            displayName = "Bricolage Grotesque",
            subtitle = "Expressive variable grotesque with soulful warmth",
            isVariable = true,
            supportsWidth = true,
            resId = R.font.bricolage_grotesque
        ),
        FontDescriptor(
            id = "roboto_flex",
            displayName = "Roboto Flex",
            subtitle = "Google Material 3 Expressive 13-axis variable font",
            isVariable = true,
            supportsWidth = true,
            resId = R.font.roboto_flex
        ),
        FontDescriptor(
            id = "plus_jakarta_sans",
            displayName = "Plus Jakarta Sans",
            subtitle = "Geometric, airy, effortless modern legibility",
            isVariable = true,
            resId = R.font.plus_jakarta_sans
        ),
        FontDescriptor(
            id = "fraunces",
            displayName = "Fraunces",
            subtitle = "Soft editorial variable serif with organic curves",
            isVariable = true,
            supportsSoft = true,
            resId = R.font.fraunces
        ),
        FontDescriptor(
            id = "space_grotesk",
            displayName = "Space Grotesk",
            subtitle = "Sculpted technical sans built for Lunokhod",
            isVariable = true,
            resId = R.font.space_grotesk
        ),
        FontDescriptor(
            id = "jetbrains_mono",
            displayName = "JetBrains Mono",
            subtitle = "Precision minimalist monospace",
            isVariable = true,
            resId = R.font.jetbrains_mono
        ),
        FontDescriptor(
            id = "system",
            displayName = "System Default",
            subtitle = "Follows your Android system typeface",
            isVariable = false
        )
    )

    fun allFonts(customFonts: List<CustomFontEntry>): List<FontDescriptor> {
        val customs = customFonts.mapNotNull { entry ->
            val file = File(customDir, entry.fileName)
            if (file.exists()) {
                FontDescriptor(
                    id = entry.id,
                    displayName = entry.displayName,
                    subtitle = "Imported font (${entry.fileName})",
                    isVariable = false,
                    isCustom = true,
                    customFileName = entry.fileName
                )
            } else null
        }
        return builtInFonts + customs
    }

    fun getUiFontFamily(fontId: String, customFonts: List<CustomFontEntry>): FontFamily {
        uiFontCache[fontId]?.let { return it }

        val resolved = when (fontId) {
            "system" -> FontFamily.Default
            "bricolage_grotesque" -> buildWeightedVariableFamily(R.font.bricolage_grotesque)
            "roboto_flex" -> buildWeightedVariableFamily(R.font.roboto_flex)
            "plus_jakarta_sans" -> buildWeightedVariableFamily(R.font.plus_jakarta_sans)
            "fraunces" -> buildWeightedVariableFamily(R.font.fraunces)
            "space_grotesk" -> buildWeightedVariableFamily(R.font.space_grotesk)
            "jetbrains_mono" -> buildWeightedVariableFamily(R.font.jetbrains_mono)
            else -> {
                val entry = customFonts.firstOrNull { it.id == fontId }
                if (entry != null) {
                    val file = File(customDir, entry.fileName)
                    if (file.exists()) {
                        runCatching { FontFamily(Typeface.createFromFile(file)) }
                            .getOrDefault(FontFamily.Default)
                    } else FontFamily.Default
                } else {
                    buildWeightedVariableFamily(R.font.bricolage_grotesque)
                }
            }
        }
        uiFontCache[fontId] = resolved
        return resolved
    }

    /**
     * Builds a real multi-axis variable [FontFamily] for Material 3 Expressive clocks.
     * Quantizes axes to clean 5-unit buckets so live slider dragging stays 120fps without cache bloat.
     */
    fun getClockFontFamily(
        clockFontId: String,
        preferredResId: Int,
        weight: Float,
        width: Float,
        opticalSize: Float = 96f,
        soft: Float = 50f,
        customFonts: List<CustomFontEntry>
    ): FontFamily {
        val qWeight = ((weight / 10f).toInt() * 10).coerceIn(200, 1000)
        val qWidth = ((width / 4f).toInt() * 4).coerceIn(60, 140)
        val qSoft = ((soft / 10f).toInt() * 10).coerceIn(0, 100)

        if (clockFontId != "match_clock_design") {
            val custom = customFonts.firstOrNull { it.id == clockFontId }
            if (custom != null) {
                return getUiFontFamily(clockFontId, customFonts)
            }
            if (clockFontId == "system") return FontFamily.Default
        }

        val targetResId = when (clockFontId) {
            "match_clock_design" -> preferredResId
            "roboto_flex" -> R.font.roboto_flex
            "bricolage_grotesque" -> R.font.bricolage_grotesque
            "plus_jakarta_sans" -> R.font.plus_jakarta_sans
            "fraunces" -> R.font.fraunces
            "space_grotesk" -> R.font.space_grotesk
            "jetbrains_mono" -> R.font.jetbrains_mono
            else -> preferredResId
        }

        val key = "$targetResId:$qWeight:$qWidth:$qSoft"
        variableClockCache[key]?.let { return it }

        val settings = when (targetResId) {
            R.font.roboto_flex -> FontVariation.Settings(
                FontVariation.weight(qWeight),
                FontVariation.width(qWidth.toFloat().coerceIn(25f, 151f)),
                FontVariation.opticalSizing(androidx.compose.ui.unit.TextUnit(opticalSize, androidx.compose.ui.unit.TextUnitType.Sp))
            )
            R.font.bricolage_grotesque -> FontVariation.Settings(
                FontVariation.weight(qWeight.coerceIn(200, 800)),
                FontVariation.width(qWidth.toFloat().coerceIn(75f, 100f)),
                FontVariation.opticalSizing(androidx.compose.ui.unit.TextUnit(opticalSize.coerceIn(12f, 96f), androidx.compose.ui.unit.TextUnitType.Sp))
            )
            R.font.fraunces -> FontVariation.Settings(
                FontVariation.weight(qWeight.coerceIn(100, 900)),
                FontVariation.Setting("SOFT", qSoft.toFloat()),
                FontVariation.Setting("WONK", 1f)
            )
            else -> FontVariation.Settings(
                FontVariation.weight(qWeight.coerceIn(200, 800))
            )
        }

        val family = FontFamily(
            Font(
                resId = targetResId,
                weight = FontWeight(qWeight.coerceIn(100, 1000)),
                variationSettings = settings
            )
        )
        if (variableClockCache.size > 160) {
            variableClockCache.clear()
        }
        variableClockCache[key] = family
        return family
    }

    private fun buildWeightedVariableFamily(resId: Int): FontFamily = FontFamily(
        Font(resId = resId, weight = FontWeight.Light, variationSettings = FontVariation.Settings(FontVariation.weight(300))),
        Font(resId = resId, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(resId = resId, weight = FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(resId = resId, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(resId = resId, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
        Font(resId = resId, weight = FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800)))
    )

    suspend fun importFontFromUri(uri: Uri): Result<CustomFontEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val rawName = queryDisplayName(uri) ?: "custom_font_${System.currentTimeMillis()}.ttf"
            val ext = rawName.substringAfterLast('.', "ttf").lowercase()
            require(ext == "ttf" || ext == "otf") {
                "Please choose a .ttf or .otf font file."
            }
            val cleanBase = rawName.substringBeforeLast('.')
                .replace(Regex("[^A-Za-z0-9_\\- ]"), "")
                .trim()
                .ifBlank { "Custom Font" }
            val safeFile = "${cleanBase.lowercase().replace(' ', '_')}_${System.currentTimeMillis() % 10000}.$ext"
            val dest = File(customDir, safeFile)

            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: error("Could not read selected font file.")

            // Validate the typeface parses cleanly before persisting
            val tf = runCatching { Typeface.createFromFile(dest) }.getOrNull()
            if (tf == null || dest.length() < 1024L) {
                dest.delete()
                error("Selected file is not a valid TrueType or OpenType font.")
            }

            val id = "custom:$safeFile"
            uiFontCache[id] = FontFamily(tf)

            CustomFontEntry(
                id = id,
                displayName = cleanBase,
                fileName = safeFile
            )
        }
    }

    fun deleteCustomFont(entry: CustomFontEntry) {
        uiFontCache.remove(entry.id)
        File(customDir, entry.fileName).delete()
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }
}
