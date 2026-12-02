package dev.lunokhod.launcher.data

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

enum class PopupFolderIconStyle(val displayName: String) {
    MOSAIC("2×2 Mosaic"),
    FOLDER("Folder"),
    CHAT("Messages"),
    MUSIC("Media"),
    CAMERA("Photo"),
    WORK("Work"),
    FINANCE("Finance"),
    GAMES("Games"),
    TRAVEL("Travel"),
    HEALTH("Health"),
    CODE("Dev"),
    SHOPPING("Shopping"),
    NEWS("Reading"),
    STAR("Star"),
    ROCKET("Space"),
    BOLT("Utilities")
}

enum class WidgetHeightPreset(val displayName: String, val heightDp: Int) {
    COMPACT("Compact", 136),
    MEDIUM("Medium", 210),
    TALL("Tall", 300)
}

@Immutable
data class PopupWidgetSpec(
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val label: String,
    val heightPreset: WidgetHeightPreset = WidgetHeightPreset.MEDIUM
)

@Immutable
data class PopupShortcutRef(
    val packageName: String,
    val shortcutId: String,
    val label: String
)

/**
 * Standalone Niagara Pro Pop-up Folder that can live in Favorites, in the Alphabetical App List, or both.
 */
@Immutable
data class PopupFolder(
    val id: String,
    val name: String,
    val iconStyle: PopupFolderIconStyle = PopupFolderIconStyle.MOSAIC,
    val appKeys: List<String> = emptyList(),
    val shortcuts: List<PopupShortcutRef> = emptyList(),
    val widgets: List<PopupWidgetSpec> = emptyList(),
    val showInAppList: Boolean = false,
    val hideAppsFromAppList: Boolean = false
) {
    val favoriteKey: String get() = "$FOLDER_KEY_PREFIX$id"

    companion object {
        const val FOLDER_KEY_PREFIX = "folder:"

        fun isFolderFavoriteKey(key: String): Boolean = key.startsWith(FOLDER_KEY_PREFIX)
        fun extractFolderId(key: String): String = key.removePrefix(FOLDER_KEY_PREFIX)
    }
}

/**
 * Niagara Pro App Pop-up customization attached to any installed app (opened via swipe right!).
 */
@Immutable
data class AppPopupData(
    val componentKey: String,
    val bundledAppKeys: List<String> = emptyList(),
    val shortcuts: List<PopupShortcutRef> = emptyList(),
    val widgets: List<PopupWidgetSpec> = emptyList()
) {
    val isCustomized: Boolean
        get() = bundledAppKeys.isNotEmpty() || shortcuts.isNotEmpty() || widgets.isNotEmpty()
}

/**
 * Bulletproof zero-dependency JSON codec for DataStore persistence (100% R8 safe).
 */
object PopupJsonCodec {

    fun encodeHomeWidgets(widgets: List<PopupWidgetSpec>): String = encodeWidgets(widgets).toString()

    fun decodeHomeWidgets(raw: String): List<PopupWidgetSpec> =
        runCatching { decodeWidgets(JSONArray(raw)) }.getOrDefault(emptyList())

    fun encodeFolders(folders: List<PopupFolder>): String {
        val arr = JSONArray()
        for (f in folders) {
            val obj = JSONObject()
            obj.put("id", f.id)
            obj.put("name", f.name)
            obj.put("iconStyle", f.iconStyle.name)
            obj.put("appKeys", JSONArray(f.appKeys))
            obj.put("shortcuts", encodeShortcuts(f.shortcuts))
            obj.put("widgets", encodeWidgets(f.widgets))
            obj.put("showInAppList", f.showInAppList)
            obj.put("hideAppsFromAppList", f.hideAppsFromAppList)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeFolders(raw: String): List<PopupFolder> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name").ifBlank { "Folder" }
                    val style = runCatching {
                        PopupFolderIconStyle.valueOf(obj.optString("iconStyle"))
                    }.getOrDefault(PopupFolderIconStyle.MOSAIC)
                    add(
                        PopupFolder(
                            id = id,
                            name = name,
                            iconStyle = style,
                            appKeys = decodeStringArray(obj.optJSONArray("appKeys")),
                            shortcuts = decodeShortcuts(obj.optJSONArray("shortcuts")),
                            widgets = decodeWidgets(obj.optJSONArray("widgets")),
                            showInAppList = obj.optBoolean("showInAppList", false),
                            hideAppsFromAppList = obj.optBoolean("hideAppsFromAppList", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeAppPopups(map: Map<String, AppPopupData>): String {
        val arr = JSONArray()
        for ((_, data) in map) {
            if (!data.isCustomized) continue
            val obj = JSONObject()
            obj.put("componentKey", data.componentKey)
            obj.put("bundledAppKeys", JSONArray(data.bundledAppKeys))
            obj.put("shortcuts", encodeShortcuts(data.shortcuts))
            obj.put("widgets", encodeWidgets(data.widgets))
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeAppPopups(raw: String): Map<String, AppPopupData> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            buildMap {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val key = obj.optString("componentKey").takeIf { it.isNotBlank() } ?: continue
                    val item = AppPopupData(
                        componentKey = key,
                        bundledAppKeys = decodeStringArray(obj.optJSONArray("bundledAppKeys")),
                        shortcuts = decodeShortcuts(obj.optJSONArray("shortcuts")),
                        widgets = decodeWidgets(obj.optJSONArray("widgets"))
                    )
                    if (item.isCustomized) put(key, item)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeShortcuts(list: List<PopupShortcutRef>): JSONArray {
        val arr = JSONArray()
        for (s in list) {
            arr.put(
                JSONObject().apply {
                    put("pkg", s.packageName)
                    put("id", s.shortcutId)
                    put("label", s.label)
                }
            )
        }
        return arr
    }

    private fun decodeShortcuts(arr: JSONArray?): List<PopupShortcutRef> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val pkg = o.optString("pkg")
                val id = o.optString("id")
                val label = o.optString("label")
                if (pkg.isNotBlank() && id.isNotBlank()) {
                    add(PopupShortcutRef(pkg, id, label.ifBlank { id }))
                }
            }
        }
    }

    private fun encodeWidgets(list: List<PopupWidgetSpec>): JSONArray {
        val arr = JSONArray()
        for (w in list) {
            arr.put(
                JSONObject().apply {
                    put("id", w.appWidgetId)
                    put("pkg", w.providerPackage)
                    put("cls", w.providerClass)
                    put("label", w.label)
                    put("height", w.heightPreset.name)
                }
            )
        }
        return arr
    }

    private fun decodeWidgets(arr: JSONArray?): List<PopupWidgetSpec> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optInt("id", -1)
                if (id < 0) continue
                val preset = runCatching {
                    WidgetHeightPreset.valueOf(o.optString("height"))
                }.getOrDefault(WidgetHeightPreset.MEDIUM)
                add(
                    PopupWidgetSpec(
                        appWidgetId = id,
                        providerPackage = o.optString("pkg"),
                        providerClass = o.optString("cls"),
                        label = o.optString("label").ifBlank { "Widget" },
                        heightPreset = preset
                    )
                )
            }
        }
    }

    private fun decodeStringArray(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i)
                if (s.isNotBlank()) add(s)
            }
        }
    }
}
