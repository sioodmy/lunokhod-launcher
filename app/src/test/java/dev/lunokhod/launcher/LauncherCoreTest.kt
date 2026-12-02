package dev.lunokhod.launcher

import dev.lunokhod.launcher.data.AppPopupData
import dev.lunokhod.launcher.data.AppRepository
import dev.lunokhod.launcher.data.CustomFontEntry
import dev.lunokhod.launcher.data.LauncherPreferences
import dev.lunokhod.launcher.data.PopupFolder
import dev.lunokhod.launcher.data.PopupFolderIconStyle
import dev.lunokhod.launcher.data.PopupJsonCodec
import dev.lunokhod.launcher.data.PopupShortcutRef
import dev.lunokhod.launcher.data.PopupWidgetSpec
import dev.lunokhod.launcher.data.WidgetHeightPreset
import dev.lunokhod.launcher.ui.clocks.toTimeParts
import dev.lunokhod.launcher.ui.components.evaluateSimpleMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class LauncherCoreTest {

    @Test
    fun `launcher hides both installed variants without hiding similarly named apps`() {
        val release = "dev.lunokhod.launcher"
        val debug = "$release.debug"
        for (runningPackage in listOf(release, debug)) {
            assertTrue(AppRepository.isLauncherPackage(release, runningPackage))
            assertTrue(AppRepository.isLauncherPackage(debug, runningPackage))
            assertFalse(AppRepository.isLauncherPackage("$release.tools", runningPackage))
            assertFalse(AppRepository.isLauncherPackage("com.android.settings", runningPackage))
        }
    }

    @Test
    fun `home widgets preserve order and size across persistence and tolerate missing data`() {
        val widgets = listOf(
            PopupWidgetSpec(8, "calendar", ".Widget", "Calendar", WidgetHeightPreset.TALL),
            PopupWidgetSpec(3, "weather", ".Widget", "Weather", WidgetHeightPreset.COMPACT)
        )
        assertEquals(widgets, PopupJsonCodec.decodeHomeWidgets(PopupJsonCodec.encodeHomeWidgets(widgets)))
        assertEquals(emptyList<PopupWidgetSpec>(), PopupJsonCodec.decodeHomeWidgets(""))
        assertEquals(emptyList<PopupWidgetSpec>(), PopupJsonCodec.decodeHomeWidgets("invalid"))
        assertEquals(emptyList<PopupWidgetSpec>(), PopupJsonCodec.decodeHomeWidgets("[{\"id\":-1}]"))
    }

    @Test
    fun `polish diacritics normalize cleanly for search and alphabet sections`() {
        assertEquals("zabka", AppRepository.normalizeForSearch("Żabka"))
        assertEquals('Z', AppRepository.sectionLetterFor("Żabka"))
        assertEquals("lacznosc", AppRepository.normalizeForSearch("Łączność"))
        assertEquals('L', AppRepository.sectionLetterFor("Łączność"))
        assertEquals('S', AppRepository.sectionLetterFor("Świat"))
        assertEquals('#', AppRepository.sectionLetterFor("1Password"))
    }

    @Test
    fun `instant launcher math evaluator handles expressions and rejects non-math`() {
        assertEquals("168", evaluateSimpleMath("24*7"))
        assertEquals("180", evaluateSimpleMath("(24*7)+12"))
        assertEquals("36", evaluateSimpleMath("15% * 240"))
        assertEquals("12.5", evaluateSimpleMath("25 / 2"))
        assertNull(evaluateSimpleMath("10 / 0"))
        assertNull(evaluateSimpleMath("spotify"))
        assertNull(evaluateSimpleMath("42"))
    }

    @Test
    fun `preference list, map and custom font codecs round-trip cleanly`() {
        val list = listOf("a/A", "b/B", "c/C")
        assertEquals(list, LauncherPreferences.decodeList(LauncherPreferences.encodeList(list)))

        val map = mapOf("com.foo/.Bar" to "My Bar", "com.baz/.Qux" to "Qux App")
        assertEquals(map, LauncherPreferences.decodeMap(LauncherPreferences.encodeMap(map)))

        val fonts = listOf(CustomFontEntry("custom:my_font.ttf", "My Font", "my_font.ttf"))
        assertEquals(fonts, LauncherPreferences.decodeCustomFonts(LauncherPreferences.encodeCustomFonts(fonts)))
    }

    @Test
    fun `clock time parts handle 24h and 12h midnight and noon edge cases`() {
        val midnight = ZonedDateTime.of(2026, 12, 2, 0, 5, 30, 0, ZoneId.of("UTC"))
        val t24 = midnight.toTimeParts(use24Hour = true)
        assertEquals("00", t24.hourText)
        assertEquals("05", t24.minuteText)
        assertEquals("30", t24.secondText)
        assertNull(t24.amPm)

        val t12 = midnight.toTimeParts(use24Hour = false)
        assertEquals("12", t12.hourText)
        assertEquals("AM", t12.amPm)

        val afternoon = ZonedDateTime.of(2026, 12, 2, 15, 42, 0, 0, ZoneId.of("UTC"))
        val pm12 = afternoon.toTimeParts(use24Hour = false)
        assertEquals("03", pm12.hourText)
        assertEquals("42", pm12.minuteText)
        assertEquals("PM", pm12.amPm)
    }

    @Test
    fun `niagara popup folders and app popups JSON codec round-trips cleanly`() {
        val folder = PopupFolder(
            id = "media01",
            name = "Media",
            iconStyle = PopupFolderIconStyle.MUSIC,
            appKeys = listOf("com.spotify.music/.MainActivity", "com.google.android.youtube/.Home"),
            shortcuts = listOf(PopupShortcutRef("com.spotify.music", "liked", "Liked Songs")),
            widgets = listOf(PopupWidgetSpec(42, "com.spotify.music", ".Widget", "Spotify", WidgetHeightPreset.TALL)),
            showInAppList = true,
            hideAppsFromAppList = true
        )
        val decodedFolders = PopupJsonCodec.decodeFolders(PopupJsonCodec.encodeFolders(listOf(folder)))
        assertEquals(listOf(folder), decodedFolders)

        val appPopup = AppPopupData(
            componentKey = "com.whatsapp/.Main",
            bundledAppKeys = listOf("org.thoughtcrime.securesms/.Main"),
            shortcuts = listOf(PopupShortcutRef("com.whatsapp", "chat1", "Mom")),
            widgets = listOf(PopupWidgetSpec(99, "com.whatsapp", ".Widget", "Chats", WidgetHeightPreset.COMPACT))
        )
        val decodedPopups = PopupJsonCodec.decodeAppPopups(
            PopupJsonCodec.encodeAppPopups(mapOf(appPopup.componentKey to appPopup))
        )
        assertEquals(mapOf(appPopup.componentKey to appPopup), decodedPopups)
    }
}
