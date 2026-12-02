package dev.lunokhod.launcher.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lunokhod_launcher_prefs"
)

enum class ClockStyle(
    val displayName: String,
    val subtitle: String,
    val tag: String
) {
    PIXEL_FLEX(
        displayName = "Pixel Flex",
        subtitle = "Android 16 variable stacked numerals with breathing shape accent",
        tag = "M3E Flagship"
    ),
    MORPH_SHAPES(
        displayName = "Morph Tiles",
        subtitle = "Sculptural 2×2 MaterialShapes tiles that morph on every tick",
        tag = "Shape Morph"
    ),
    SCALLOP_ANALOG(
        displayName = "Scallop Dial",
        subtitle = "12-sided cookie analog timepiece with plump M3E hands",
        tag = "Analog"
    ),
    EDITORIAL_RIBBON(
        displayName = "Editorial Duo",
        subtitle = "Variable grotesque hours paired with soft Fraunces serif",
        tag = "Editorial"
    ),
    KINETIC_WAVE(
        displayName = "Kinetic Wave",
        subtitle = "Nested tonal capsules crowned with a live wavy seconds rail",
        tag = "Wavy Motion"
    ),
    STRETCH_BRUTALIST(
        displayName = "Adaptive Stretch",
        subtitle = "Elastic wide-axis digits with sharp/rounded corner toggle",
        tag = "Variable Axis"
    )
}

enum class ClockColorTint(val displayName: String) {
    WALLPAPER_AUTO("Adaptive"),
    PRIMARY("Primary"),
    TERTIARY("Tertiary"),
    SECONDARY("Secondary"),
    DUO_TONE("Duo-Tone"),
    HIGH_CONTRAST("Pure Crisp")
}

enum class ExpressiveIconShape(val displayName: String) {
    SYSTEM("System"),
    SQUIRCLE("Squircle"),
    CIRCLE("Circle"),
    COOKIE_7("Cookie"),
    CLOVER_4("Clover"),
    ARCH("Arch"),
    PUFFY("Puffy"),
    GEM("Gem"),
    SLANTED("Slanted")
}

enum class IconStyleMode(val displayName: String, val subtitle: String) {
    ORIGINAL("Original", "Full color icons or active icon pack"),
    MONOCHROME_M3("Monochrome M3", "Material You tinted monochrome glyphs"),
    TONAL_CONTAINER("Tonal Frame", "Icons nestled inside expressive tonal shapes")
}

enum class LauncherPalette(val displayName: String, val accentHex: Long) {
    DYNAMIC_WALLPAPER("Wallpaper You", 0xFFEA580C),
    LUNAR_TERRACOTTA("Lunar Terracotta", 0xFFE56B4E),
    COSMIC_INDIGO("Cosmic Indigo", 0xFF7B8CDE),
    SAGE_MEADOW("Sage Meadow", 0xFF6B9E78),
    ROSE_QUARTZ("Rose Quartz", 0xFFD97B93),
    OBSIDIAN_MONO("Obsidian Mono", 0xFFCFCFCF)
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class HapticIntensity(val displayName: String, val amplitudeScale: Float) {
    OFF("Off", 0f),
    SUBTLE("Subtle", 0.45f),
    EXPRESSIVE("Expressive", 0.80f),
    CRISP("Crisp", 1.0f)
}

@Immutable
data class CustomFontEntry(
    val id: String,
    val displayName: String,
    val fileName: String
)

@Immutable
data class ClockConfig(
    val style: ClockStyle = ClockStyle.PIXEL_FLEX,
    val colorTint: ClockColorTint = ClockColorTint.DUO_TONE,
    val weight: Float = 780f,
    val width: Float = 104f,
    val scale: Float = 1.0f,
    val sharpCorners: Boolean = false,
    val use24Hour: Boolean = true,
    val showSeconds: Boolean = false,
    val showDate: Boolean = true,
    val showNextAlarm: Boolean = true,
    val showBatteryPill: Boolean = true,
    val showMediaPill: Boolean = true,
    val analogShapeVariant: Int = 0
)

@Immutable
data class FontConfig(
    val uiFontId: String = "bricolage_grotesque",
    val clockFontId: String = "match_clock_design",
    val appLabelScale: Float = 1.0f,
    val appLabelShadow: Float = 0.7f,
    val customFonts: List<CustomFontEntry> = emptyList()
)

@Immutable
data class IconConfig(
    val iconPackPackage: String? = null,
    val styleMode: IconStyleMode = IconStyleMode.ORIGINAL,
    val shape: ExpressiveIconShape = ExpressiveIconShape.COOKIE_7,
    val sizeDp: Int = 44,
    val showIcons: Boolean = true,
    val showInlineNotifications: Boolean = true
)

@Immutable
data class ThemeConfig(
    val palette: LauncherPalette = LauncherPalette.DYNAMIC_WALLPAPER,
    val mode: ThemeMode = ThemeMode.DARK,
    val wallpaperScrimAlpha: Float = 0.36f
)

@Immutable
data class FeelConfig(
    val hapticIntensity: HapticIntensity = HapticIntensity.EXPRESSIVE,
    val leftHandedRail: Boolean = false,
    val swipeDownOpensNotifications: Boolean = true,
    val showBottomActionPill: Boolean = false,
    val showStatusBar: Boolean = true,
    val widgetTopMarginDp: Int = 34,
    val widgetAppsGapDp: Int = 34,
    val widgetHeightDp: Int = 300,
    val favorites: List<String> = emptyList(),
    val hiddenApps: Set<String> = emptySet(),
    val customLabels: Map<String, String> = emptyMap(),
    val customIconOverrides: Map<String, String> = emptyMap(),
    val favoritesInitialized: Boolean = false
)

@Immutable
data class PopupConfig(
    val folders: List<PopupFolder> = emptyList(),
    val appPopups: Map<String, AppPopupData> = emptyMap()
)

@Immutable
data class LauncherConfig(
    val clock: ClockConfig = ClockConfig(),
    val font: FontConfig = FontConfig(),
    val icons: IconConfig = IconConfig(),
    val theme: ThemeConfig = ThemeConfig(),
    val feel: FeelConfig = FeelConfig(),
    val popups: PopupConfig = PopupConfig(),
    val homeWidgets: List<PopupWidgetSpec> = emptyList()
)

class LauncherPreferences(private val context: Context) {

    private object Keys {
        val HOME_WIDGETS_JSON = stringPreferencesKey("home_widgets_json")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val CLOCK_TINT = stringPreferencesKey("clock_tint")
        val CLOCK_WEIGHT = floatPreferencesKey("clock_weight")
        val CLOCK_WIDTH = floatPreferencesKey("clock_width")
        val CLOCK_SCALE = floatPreferencesKey("clock_scale")
        val CLOCK_SHARP = booleanPreferencesKey("clock_sharp")
        val CLOCK_24H = booleanPreferencesKey("clock_24h")
        val CLOCK_SECONDS = booleanPreferencesKey("clock_seconds")
        val CLOCK_DATE = booleanPreferencesKey("clock_date")
        val CLOCK_ALARM = booleanPreferencesKey("clock_alarm")
        val CLOCK_BATTERY = booleanPreferencesKey("clock_battery")
        val CLOCK_MEDIA = booleanPreferencesKey("clock_media")
        val CLOCK_ANALOG_SHAPE = intPreferencesKey("clock_analog_shape")

        val UI_FONT_ID = stringPreferencesKey("ui_font_id")
        val CLOCK_FONT_ID = stringPreferencesKey("clock_font_id")
        val APP_LABEL_SCALE = floatPreferencesKey("app_label_scale")
        val APP_LABEL_SHADOW = floatPreferencesKey("app_label_shadow")
        val CUSTOM_FONTS = stringPreferencesKey("custom_fonts")

        val ICON_PACK_PKG = stringPreferencesKey("icon_pack_pkg")
        val ICON_STYLE_MODE = stringPreferencesKey("icon_style_mode")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
        val SHOW_ICONS = booleanPreferencesKey("show_icons")
        val SHOW_INLINE_NOTIFS = booleanPreferencesKey("show_inline_notifs")

        val PALETTE = stringPreferencesKey("palette")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SCRIM_ALPHA = floatPreferencesKey("scrim_alpha")

        val HAPTIC_INTENSITY = stringPreferencesKey("haptic_intensity")
        val LEFT_HANDED_RAIL = booleanPreferencesKey("left_handed_rail")
        val SWIPE_DOWN_NOTIFS = booleanPreferencesKey("swipe_down_notifs")
        val SHOW_BOTTOM_PILL = booleanPreferencesKey("show_bottom_pill")
        val SHOW_STATUS_BAR = booleanPreferencesKey("show_status_bar")
        val WIDGET_TOP_MARGIN = intPreferencesKey("widget_top_margin_dp")
        val WIDGET_APPS_GAP = intPreferencesKey("widget_apps_gap_dp")
        val WIDGET_HEIGHT = intPreferencesKey("widget_height_dp")
        val FAVORITES = stringPreferencesKey("favorites_ordered")
        val HIDDEN_APPS = stringPreferencesKey("hidden_apps")
        val CUSTOM_LABELS = stringPreferencesKey("custom_labels")
        val CUSTOM_ICON_OVERRIDES = stringPreferencesKey("custom_icon_overrides")
        val FAVORITES_INIT = booleanPreferencesKey("favorites_initialized")
        val POPUP_FOLDERS_JSON = stringPreferencesKey("popup_folders_json")
        val APP_POPUPS_JSON = stringPreferencesKey("app_popups_json")
    }

    val configFlow: Flow<LauncherConfig> = context.launcherDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { prefs ->
            LauncherConfig(
                clock = ClockConfig(
                    style = enumOrDefault(prefs[Keys.CLOCK_STYLE], ClockStyle.PIXEL_FLEX),
                    colorTint = enumOrDefault(prefs[Keys.CLOCK_TINT], ClockColorTint.DUO_TONE),
                    weight = prefs[Keys.CLOCK_WEIGHT] ?: 780f,
                    width = prefs[Keys.CLOCK_WIDTH] ?: 104f,
                    scale = prefs[Keys.CLOCK_SCALE] ?: 1.0f,
                    sharpCorners = prefs[Keys.CLOCK_SHARP] ?: false,
                    use24Hour = prefs[Keys.CLOCK_24H] ?: true,
                    showSeconds = prefs[Keys.CLOCK_SECONDS] ?: false,
                    showDate = prefs[Keys.CLOCK_DATE] ?: true,
                    showNextAlarm = prefs[Keys.CLOCK_ALARM] ?: true,
                    showBatteryPill = prefs[Keys.CLOCK_BATTERY] ?: true,
                    showMediaPill = prefs[Keys.CLOCK_MEDIA] ?: true,
                    analogShapeVariant = prefs[Keys.CLOCK_ANALOG_SHAPE] ?: 0
                ),
                font = FontConfig(
                    uiFontId = prefs[Keys.UI_FONT_ID] ?: "bricolage_grotesque",
                    clockFontId = prefs[Keys.CLOCK_FONT_ID] ?: "match_clock_design",
                    appLabelScale = prefs[Keys.APP_LABEL_SCALE] ?: 1.0f,
                    appLabelShadow = (prefs[Keys.APP_LABEL_SHADOW] ?: 0.7f).coerceIn(0f, 1f),
                    customFonts = decodeCustomFonts(prefs[Keys.CUSTOM_FONTS].orEmpty())
                ),
                icons = IconConfig(
                    iconPackPackage = prefs[Keys.ICON_PACK_PKG]?.takeIf { it.isNotBlank() },
                    styleMode = enumOrDefault(prefs[Keys.ICON_STYLE_MODE], IconStyleMode.ORIGINAL),
                    shape = enumOrDefault(prefs[Keys.ICON_SHAPE], ExpressiveIconShape.COOKIE_7),
                    sizeDp = prefs[Keys.ICON_SIZE_DP] ?: 44,
                    showIcons = prefs[Keys.SHOW_ICONS] ?: true,
                    showInlineNotifications = prefs[Keys.SHOW_INLINE_NOTIFS] ?: true
                ),
                theme = ThemeConfig(
                    palette = enumOrDefault(prefs[Keys.PALETTE], LauncherPalette.DYNAMIC_WALLPAPER),
                    mode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.DARK),
                    wallpaperScrimAlpha = prefs[Keys.SCRIM_ALPHA] ?: 0.36f
                ),
                feel = FeelConfig(
                    hapticIntensity = enumOrDefault(prefs[Keys.HAPTIC_INTENSITY], HapticIntensity.EXPRESSIVE),
                    leftHandedRail = prefs[Keys.LEFT_HANDED_RAIL] ?: false,
                    swipeDownOpensNotifications = prefs[Keys.SWIPE_DOWN_NOTIFS] ?: true,
                    showBottomActionPill = prefs[Keys.SHOW_BOTTOM_PILL] ?: false,
                    showStatusBar = prefs[Keys.SHOW_STATUS_BAR] ?: true,
                    widgetTopMarginDp = (prefs[Keys.WIDGET_TOP_MARGIN] ?: 34).coerceIn(0, 480),
                    widgetAppsGapDp = (prefs[Keys.WIDGET_APPS_GAP] ?: 34).coerceIn(0, 240),
                    widgetHeightDp = (prefs[Keys.WIDGET_HEIGHT] ?: 300).coerceIn(180, 480),
                    favorites = decodeList(prefs[Keys.FAVORITES].orEmpty()),
                    hiddenApps = decodeList(prefs[Keys.HIDDEN_APPS].orEmpty()).toSet(),
                    customLabels = decodeMap(prefs[Keys.CUSTOM_LABELS].orEmpty()),
                    customIconOverrides = decodeMap(prefs[Keys.CUSTOM_ICON_OVERRIDES].orEmpty()),
                    favoritesInitialized = prefs[Keys.FAVORITES_INIT] ?: false
                ),
                homeWidgets = PopupJsonCodec.decodeHomeWidgets(prefs[Keys.HOME_WIDGETS_JSON].orEmpty()),
                popups = PopupConfig(
                    folders = PopupJsonCodec.decodeFolders(prefs[Keys.POPUP_FOLDERS_JSON].orEmpty()),
                    appPopups = PopupJsonCodec.decodeAppPopups(prefs[Keys.APP_POPUPS_JSON].orEmpty())
                )
            )
        }

    suspend fun updateClock(transform: (ClockConfig) -> ClockConfig) {
        context.launcherDataStore.edit { prefs ->
            val current = ClockConfig(
                style = enumOrDefault(prefs[Keys.CLOCK_STYLE], ClockStyle.PIXEL_FLEX),
                colorTint = enumOrDefault(prefs[Keys.CLOCK_TINT], ClockColorTint.DUO_TONE),
                weight = prefs[Keys.CLOCK_WEIGHT] ?: 780f,
                width = prefs[Keys.CLOCK_WIDTH] ?: 104f,
                scale = prefs[Keys.CLOCK_SCALE] ?: 1.0f,
                sharpCorners = prefs[Keys.CLOCK_SHARP] ?: false,
                use24Hour = prefs[Keys.CLOCK_24H] ?: true,
                showSeconds = prefs[Keys.CLOCK_SECONDS] ?: false,
                showDate = prefs[Keys.CLOCK_DATE] ?: true,
                showNextAlarm = prefs[Keys.CLOCK_ALARM] ?: true,
                showBatteryPill = prefs[Keys.CLOCK_BATTERY] ?: true,
                showMediaPill = prefs[Keys.CLOCK_MEDIA] ?: true,
                analogShapeVariant = prefs[Keys.CLOCK_ANALOG_SHAPE] ?: 0
            )
            val next = transform(current)
            prefs[Keys.CLOCK_STYLE] = next.style.name
            prefs[Keys.CLOCK_TINT] = next.colorTint.name
            prefs[Keys.CLOCK_WEIGHT] = next.weight.coerceIn(200f, 1000f)
            prefs[Keys.CLOCK_WIDTH] = next.width.coerceIn(60f, 140f)
            prefs[Keys.CLOCK_SCALE] = next.scale.coerceIn(0.75f, 1.30f)
            prefs[Keys.CLOCK_SHARP] = next.sharpCorners
            prefs[Keys.CLOCK_24H] = next.use24Hour
            prefs[Keys.CLOCK_SECONDS] = next.showSeconds
            prefs[Keys.CLOCK_DATE] = next.showDate
            prefs[Keys.CLOCK_ALARM] = next.showNextAlarm
            prefs[Keys.CLOCK_BATTERY] = next.showBatteryPill
            prefs[Keys.CLOCK_MEDIA] = next.showMediaPill
            prefs[Keys.CLOCK_ANALOG_SHAPE] = next.analogShapeVariant
        }
    }

    suspend fun updateFont(transform: (FontConfig) -> FontConfig) {
        context.launcherDataStore.edit { prefs ->
            val current = FontConfig(
                uiFontId = prefs[Keys.UI_FONT_ID] ?: "bricolage_grotesque",
                clockFontId = prefs[Keys.CLOCK_FONT_ID] ?: "match_clock_design",
                appLabelScale = prefs[Keys.APP_LABEL_SCALE] ?: 1.0f,
                appLabelShadow = (prefs[Keys.APP_LABEL_SHADOW] ?: 0.7f).coerceIn(0f, 1f),
                customFonts = decodeCustomFonts(prefs[Keys.CUSTOM_FONTS].orEmpty())
            )
            val next = transform(current)
            prefs[Keys.UI_FONT_ID] = next.uiFontId
            prefs[Keys.CLOCK_FONT_ID] = next.clockFontId
            prefs[Keys.APP_LABEL_SCALE] = next.appLabelScale.coerceIn(0.85f, 1.30f)
            prefs[Keys.APP_LABEL_SHADOW] = next.appLabelShadow.coerceIn(0f, 1f)
            prefs[Keys.CUSTOM_FONTS] = encodeCustomFonts(next.customFonts)
        }
    }

    suspend fun updateIcons(transform: (IconConfig) -> IconConfig) {
        context.launcherDataStore.edit { prefs ->
            val current = IconConfig(
                iconPackPackage = prefs[Keys.ICON_PACK_PKG]?.takeIf { it.isNotBlank() },
                styleMode = enumOrDefault(prefs[Keys.ICON_STYLE_MODE], IconStyleMode.ORIGINAL),
                shape = enumOrDefault(prefs[Keys.ICON_SHAPE], ExpressiveIconShape.COOKIE_7),
                sizeDp = prefs[Keys.ICON_SIZE_DP] ?: 44,
                showIcons = prefs[Keys.SHOW_ICONS] ?: true,
                showInlineNotifications = prefs[Keys.SHOW_INLINE_NOTIFS] ?: true
            )
            val next = transform(current)
            prefs[Keys.ICON_PACK_PKG] = next.iconPackPackage.orEmpty()
            prefs[Keys.ICON_STYLE_MODE] = next.styleMode.name
            prefs[Keys.ICON_SHAPE] = next.shape.name
            prefs[Keys.ICON_SIZE_DP] = next.sizeDp.coerceIn(34, 58)
            prefs[Keys.SHOW_ICONS] = next.showIcons
            prefs[Keys.SHOW_INLINE_NOTIFS] = next.showInlineNotifications
        }
    }

    suspend fun updateTheme(transform: (ThemeConfig) -> ThemeConfig) {
        context.launcherDataStore.edit { prefs ->
            val current = ThemeConfig(
                palette = enumOrDefault(prefs[Keys.PALETTE], LauncherPalette.DYNAMIC_WALLPAPER),
                mode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.DARK),
                wallpaperScrimAlpha = prefs[Keys.SCRIM_ALPHA] ?: 0.36f
            )
            val next = transform(current)
            prefs[Keys.PALETTE] = next.palette.name
            prefs[Keys.THEME_MODE] = next.mode.name
            prefs[Keys.SCRIM_ALPHA] = next.wallpaperScrimAlpha.coerceIn(0f, 0.78f)
        }
    }

    suspend fun updateFeel(transform: (FeelConfig) -> FeelConfig) {
        context.launcherDataStore.edit { prefs ->
            val current = FeelConfig(
                hapticIntensity = enumOrDefault(prefs[Keys.HAPTIC_INTENSITY], HapticIntensity.EXPRESSIVE),
                leftHandedRail = prefs[Keys.LEFT_HANDED_RAIL] ?: false,
                swipeDownOpensNotifications = prefs[Keys.SWIPE_DOWN_NOTIFS] ?: true,
                showBottomActionPill = prefs[Keys.SHOW_BOTTOM_PILL] ?: false,
                showStatusBar = prefs[Keys.SHOW_STATUS_BAR] ?: true,
                widgetTopMarginDp = (prefs[Keys.WIDGET_TOP_MARGIN] ?: 34).coerceIn(0, 480),
                widgetAppsGapDp = (prefs[Keys.WIDGET_APPS_GAP] ?: 34).coerceIn(0, 240),
                widgetHeightDp = (prefs[Keys.WIDGET_HEIGHT] ?: 300).coerceIn(180, 480),
                favorites = decodeList(prefs[Keys.FAVORITES].orEmpty()),
                hiddenApps = decodeList(prefs[Keys.HIDDEN_APPS].orEmpty()).toSet(),
                customLabels = decodeMap(prefs[Keys.CUSTOM_LABELS].orEmpty()),
                customIconOverrides = decodeMap(prefs[Keys.CUSTOM_ICON_OVERRIDES].orEmpty()),
                favoritesInitialized = prefs[Keys.FAVORITES_INIT] ?: false
            )
            val next = transform(current)
            prefs[Keys.HAPTIC_INTENSITY] = next.hapticIntensity.name
            prefs[Keys.LEFT_HANDED_RAIL] = next.leftHandedRail
            prefs[Keys.SWIPE_DOWN_NOTIFS] = next.swipeDownOpensNotifications
            prefs[Keys.SHOW_BOTTOM_PILL] = next.showBottomActionPill
            prefs[Keys.SHOW_STATUS_BAR] = next.showStatusBar
            prefs[Keys.WIDGET_TOP_MARGIN] = next.widgetTopMarginDp.coerceIn(0, 480)
            prefs[Keys.WIDGET_APPS_GAP] = next.widgetAppsGapDp.coerceIn(0, 240)
            prefs[Keys.WIDGET_HEIGHT] = next.widgetHeightDp.coerceIn(180, 480)
            prefs[Keys.FAVORITES] = encodeList(next.favorites)
            prefs[Keys.HIDDEN_APPS] = encodeList(next.hiddenApps.toList())
            prefs[Keys.CUSTOM_LABELS] = encodeMap(next.customLabels)
            prefs[Keys.CUSTOM_ICON_OVERRIDES] = encodeMap(next.customIconOverrides)
            prefs[Keys.FAVORITES_INIT] = next.favoritesInitialized
        }
    }

    suspend fun updateHomeWidgets(transform: (List<PopupWidgetSpec>) -> List<PopupWidgetSpec>) {
        context.launcherDataStore.edit { prefs ->
            val current = PopupJsonCodec.decodeHomeWidgets(prefs[Keys.HOME_WIDGETS_JSON].orEmpty())
            prefs[Keys.HOME_WIDGETS_JSON] = PopupJsonCodec.encodeHomeWidgets(transform(current))
        }
    }

    suspend fun updatePopups(transform: (PopupConfig) -> PopupConfig) {
        context.launcherDataStore.edit { prefs ->
            val current = PopupConfig(
                folders = PopupJsonCodec.decodeFolders(prefs[Keys.POPUP_FOLDERS_JSON].orEmpty()),
                appPopups = PopupJsonCodec.decodeAppPopups(prefs[Keys.APP_POPUPS_JSON].orEmpty())
            )
            val next = transform(current)
            prefs[Keys.POPUP_FOLDERS_JSON] = PopupJsonCodec.encodeFolders(next.folders)
            prefs[Keys.APP_POPUPS_JSON] = PopupJsonCodec.encodeAppPopups(next.appPopups)
        }
    }

    companion object {
        private const val ITEM_SEP = "\u001E"
        private const val PAIR_SEP = "\u001F"

        private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
            if (raw.isNullOrBlank()) return default
            return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
        }

        internal fun encodeList(items: List<String>): String =
            items.filter { it.isNotBlank() }.distinct().joinToString(ITEM_SEP)

        internal fun decodeList(raw: String): List<String> =
            if (raw.isBlank()) emptyList() else raw.split(ITEM_SEP).filter { it.isNotBlank() }

        internal fun encodeMap(map: Map<String, String>): String =
            map.entries
                .filter { it.key.isNotBlank() && it.value.isNotBlank() }
                .joinToString(ITEM_SEP) { "${it.key}$PAIR_SEP${it.value}" }

        internal fun decodeMap(raw: String): Map<String, String> {
            if (raw.isBlank()) return emptyMap()
            return buildMap {
                for (entry in raw.split(ITEM_SEP)) {
                    val idx = entry.indexOf(PAIR_SEP)
                    if (idx > 0 && idx < entry.length - 1) {
                        put(entry.substring(0, idx), entry.substring(idx + 1))
                    }
                }
            }
        }

        internal fun encodeCustomFonts(list: List<CustomFontEntry>): String =
            list.joinToString(ITEM_SEP) { "${it.id}$PAIR_SEP${it.displayName}$PAIR_SEP${it.fileName}" }

        internal fun decodeCustomFonts(raw: String): List<CustomFontEntry> {
            if (raw.isBlank()) return emptyList()
            return raw.split(ITEM_SEP).mapNotNull { entry ->
                val parts = entry.split(PAIR_SEP)
                if (parts.size == 3 && parts.all { it.isNotBlank() }) {
                    CustomFontEntry(id = parts[0], displayName = parts[1], fileName = parts[2])
                } else null
            }
        }
    }
}
