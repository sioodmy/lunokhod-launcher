package dev.lunokhod.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import dev.lunokhod.launcher.ui.theme.ExpressiveShapes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class IconPackInfo(
    val packageName: String,
    val label: String,
    val previewIcon: Drawable?
)

data class PackDrawableEntry(
    val drawableName: String,
    val displayName: String
)

private data class ParsedIconPack(
    val packageName: String,
    val resources: Resources,
    val componentMap: Map<String, String>,
    val packageFallbackMap: Map<String, String>,
    val calendarPrefixes: Map<String, String>,
    val iconBacks: List<String>,
    val iconMask: String?,
    val iconUpon: String?,
    val scaleFactor: Float
)

/**
 * Full-featured Android Icon Pack engine supporting ADW, Nova, Lawnchair, Smart, Go, Apex packs:
 * - Parses res/xml/appfilter.xml & assets/appfilter.xml
 * - Dynamic calendar day-of-month icons
 * - iconback / iconmask / iconupon / scale compositing for unthemed apps
 * - Per-app custom icon overrides
 * - Material You Monochrome extraction (Android 13+ monochrome layer + smart luminance fallback)
 */
class IconPackManager(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    private val imageBitmapCache = object : LruCache<String, ImageBitmap>(32 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            ((value.width * value.height * 4) / 1024).coerceAtLeast(1)
    }

    private val parsedPacks = ConcurrentHashMap<String, ParsedIconPack>()
    private val maskPathCache = ConcurrentHashMap<ExpressiveIconShape, android.graphics.Path>()

    private fun getMaskPath(shape: ExpressiveIconShape): android.graphics.Path =
        maskPathCache.getOrPut(shape) { ExpressiveShapes.buildAndroidMaskPath(shape, ICON_PX) }

    companion object {
        private const val ICON_PX = 132

        private val ICON_PACK_INTENT_ACTIONS = listOf(
            "org.adw.launcher.THEMES",
            "org.adw.launcher.icons.ACTION_PICK_ICON",
            "com.novalauncher.THEME",
            "com.anddoes.launcher.THEME",
            "com.teslacoilsw.launcher.THEME",
            "com.gau.go.launcherex.theme",
            "com.fede.launcher.THEME_ICONPACK",
            "ginlemon.smartlauncher.THEMES"
        )
    }

    fun clearCache() {
        imageBitmapCache.evictAll()
    }

    fun invalidatePack(packageName: String) {
        parsedPacks.remove(packageName)
        imageBitmapCache.evictAll()
    }

    private fun buildCacheKey(
        componentName: ComponentName,
        iconPackPackage: String?,
        perAppOverride: String?,
        styleMode: IconStyleMode,
        iconShape: ExpressiveIconShape,
        containerBgArgb: Int,
        monochromeTintArgb: Int,
        dayOfMonth: Int
    ): String = buildString(80) {
        append(componentName.flattenToShortString())
        append('|').append(iconPackPackage.orEmpty())
        append('|').append(perAppOverride.orEmpty())
        append('|').append(styleMode.ordinal)
        append('|').append(iconShape.ordinal)
        append('|').append(containerBgArgb)
        append('|').append(if (styleMode == IconStyleMode.MONOCHROME_M3) monochromeTintArgb else 0)
        append('|').append(dayOfMonth)
    }

    /** Instant O(1) synchronous memory lookup so LazyColumn scroll renders on frame 0 without flashing. */
    fun getCachedAppIcon(
        componentName: ComponentName,
        iconPackPackage: String?,
        perAppOverride: String?,
        styleMode: IconStyleMode,
        iconShape: ExpressiveIconShape,
        containerBgArgb: Int,
        monochromeTintArgb: Int
    ): ImageBitmap? {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        val key = buildCacheKey(
            componentName, iconPackPackage, perAppOverride, styleMode,
            iconShape, containerBgArgb, monochromeTintArgb, day
        )
        return imageBitmapCache.get(key)
    }

    suspend fun discoverIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
        val found = linkedMapOf<String, IconPackInfo>()
        for (action in ICON_PACK_INTENT_ACTIONS) {
            val intent = Intent(action)
            val resolved = runCatching {
                pm.queryIntentActivities(intent, PackageManager.GET_META_DATA)
            }.getOrDefault(emptyList())

            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg == context.packageName || found.containsKey(pkg)) continue
                val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: continue
                val label = runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrDefault(pkg)
                val icon = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull()
                found[pkg] = IconPackInfo(
                    packageName = pkg,
                    label = label,
                    previewIcon = icon
                )
            }
        }
        found.values.sortedBy { it.label.lowercase() }
    }

    suspend fun loadAppIcon(
        componentName: ComponentName,
        fallbackDrawable: () -> Drawable?,
        iconPackPackage: String?,
        perAppOverride: String?,
        styleMode: IconStyleMode,
        iconShape: ExpressiveIconShape,
        containerBgArgb: Int,
        monochromeTintArgb: Int
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        val cacheKey = buildCacheKey(
            componentName, iconPackPackage, perAppOverride, styleMode,
            iconShape, containerBgArgb, monochromeTintArgb, day
        )
        imageBitmapCache.get(cacheKey)?.let { return@withContext it }

        // 1. Check per-app explicit override ("packPkg|drawableName")
        val overrideBitmap = perAppOverride?.let { spec ->
            val sep = spec.indexOf('|')
            if (sep > 0 && sep < spec.length - 1) {
                val pkg = spec.substring(0, sep)
                val drawableName = spec.substring(sep + 1)
                loadDrawableFromPack(pkg, drawableName)?.let { drawableToBitmap(it, ICON_PX) }
            } else null
        }

        // 2. Active icon pack lookup + masking fallback
        val baseBitmap = overrideBitmap ?: run {
            if (!iconPackPackage.isNullOrBlank()) {
                val pack = getOrParsePack(iconPackPackage)
                if (pack != null) {
                    resolveFromPack(pack, componentName, day)
                        ?: fallbackDrawable()?.let { maskUnthemedIcon(pack, it, componentName.packageName) }
                } else {
                    fallbackDrawable()?.let { renderSystemDrawable(it, styleMode, monochromeTintArgb) }
                }
            } else {
                fallbackDrawable()?.let { renderSystemDrawable(it, styleMode, monochromeTintArgb) }
            }
        } ?: return@withContext null

        val styledBitmap = if (styleMode == IconStyleMode.MONOCHROME_M3 && (iconPackPackage != null || overrideBitmap != null)) {
            tintBitmapMonochrome(baseBitmap, monochromeTintArgb)
        } else {
            baseBitmap
        }

        // 3. Pre-bake the ExpressiveIconShape mask + container background onto a single cached
        // transparent Bitmap so LazyColumn draws pure unclipped GPU quads (ZERO stencil buffer overhead!).
        val baked = bakeIconIntoShape(styledBitmap, styleMode, iconShape, containerBgArgb)
        val imageBitmap = baked.asImageBitmap()
        imageBitmapCache.put(cacheKey, imageBitmap)
        imageBitmap
    }

    private fun bakeIconIntoShape(
        src: Bitmap,
        styleMode: IconStyleMode,
        iconShape: ExpressiveIconShape,
        containerBgArgb: Int
    ): Bitmap {
        val out = Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val maskPath = getMaskPath(iconShape)

        canvas.save()
        canvas.clipPath(maskPath)
        if ((containerBgArgb ushr 24) != 0) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = containerBgArgb }
            canvas.drawRect(0f, 0f, ICON_PX.toFloat(), ICON_PX.toFloat(), bgPaint)
        }

        val padFrac = when (styleMode) {
            IconStyleMode.MONOCHROME_M3 -> 0.16f
            IconStyleMode.TONAL_CONTAINER -> 0.14f
            IconStyleMode.ORIGINAL -> 0f
        }
        val pad = (ICON_PX * padFrac).roundToInt()
        val dst = Rect(pad, pad, ICON_PX - pad, ICON_PX - pad)
        val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(src, null, dst, bmpPaint)
        canvas.restore()
        return out
    }

    suspend fun listPackDrawables(packPackage: String): List<PackDrawableEntry> = withContext(Dispatchers.IO) {
        val pack = getOrParsePack(packPackage) ?: return@withContext emptyList()
        val names = linkedSetOf<String>()

        // Try drawable.xml first (standard icon pack catalog), then fall back to appfilter values
        runCatching {
            val resId = pack.resources.getIdentifier("drawable", "xml", packPackage)
            if (resId != 0) {
                val parser = pack.resources.getXml(resId)
                parseDrawableCatalog(parser, names)
            } else {
                pack.resources.assets.open("drawable.xml").use { stream ->
                    val factory = XmlPullParserFactory.newInstance()
                    val parser = factory.newPullParser()
                    parser.setInput(stream, "UTF-8")
                    parseDrawableCatalog(parser, names)
                }
            }
        }

        if (names.isEmpty()) {
            names.addAll(pack.componentMap.values)
        }

        names.asSequence()
            .filter { it.isNotBlank() }
            .sorted()
            .map { name ->
                PackDrawableEntry(
                    drawableName = name,
                    displayName = name.replace('_', ' ')
                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                )
            }
            .toList()
    }

    suspend fun loadPackDrawablePreview(packPackage: String, drawableName: String): ImageBitmap? = withContext(Dispatchers.IO) {
        val key = "preview:$packPackage:$drawableName"
        imageBitmapCache.get(key)?.let { return@withContext it }
        val bmp = loadDrawableFromPack(packPackage, drawableName)?.let { drawableToBitmap(it, 128).asImageBitmap() }
        if (bmp != null) imageBitmapCache.put(key, bmp)
        bmp
    }

    private fun parseDrawableCatalog(parser: XmlPullParser, out: MutableSet<String>) {
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val drawable = parser.getAttributeValue(null, "drawable")
                if (!drawable.isNullOrBlank()) out.add(drawable)
            }
            event = parser.next()
        }
    }

    private fun getOrParsePack(packPackage: String): ParsedIconPack? {
        parsedPacks[packPackage]?.let { return it }

        val resources = runCatching { pm.getResourcesForApplication(packPackage) }.getOrNull()
            ?: return null

        val componentMap = HashMap<String, String>(512)
        val packageFallbackMap = HashMap<String, String>(256)
        val calendarPrefixes = HashMap<String, String>()
        val iconBacks = mutableListOf<String>()
        var iconMask: String? = null
        var iconUpon: String? = null
        var scaleFactor = 1.0f

        fun consumeParser(parser: XmlPullParser) {
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    when (parser.name.lowercase()) {
                        "item" -> {
                            val component = parser.getAttributeValue(null, "component")
                            val drawable = parser.getAttributeValue(null, "drawable")
                            if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                                val normalized = normalizeComponentInfo(component)
                                componentMap[normalized] = drawable
                                val pkg = extractPackageFromNormalized(normalized)
                                if (pkg != null && !packageFallbackMap.containsKey(pkg)) {
                                    packageFallbackMap[pkg] = drawable
                                }
                            }
                        }
                        "calendar" -> {
                            val component = parser.getAttributeValue(null, "component")
                            val prefix = parser.getAttributeValue(null, "prefix")
                            if (!component.isNullOrBlank() && !prefix.isNullOrBlank()) {
                                calendarPrefixes[normalizeComponentInfo(component)] = prefix
                            }
                        }
                        "iconback" -> {
                            for (i in 0 until parser.attributeCount) {
                                val v = parser.getAttributeValue(i)
                                if (!v.isNullOrBlank()) iconBacks.add(v)
                            }
                        }
                        "iconmask" -> {
                            if (parser.attributeCount > 0) {
                                iconMask = parser.getAttributeValue(0)
                            }
                        }
                        "iconupon" -> {
                            if (parser.attributeCount > 0) {
                                iconUpon = parser.getAttributeValue(0)
                            }
                        }
                        "scale" -> {
                            parser.getAttributeValue(null, "factor")?.toFloatOrNull()?.let {
                                scaleFactor = it.coerceIn(0.45f, 1.35f)
                            }
                        }
                    }
                }
                event = parser.next()
            }
        }

        // 1. Prefer res/xml/appfilter.xml
        val xmlResId = resources.getIdentifier("appfilter", "xml", packPackage)
        if (xmlResId != 0) {
            runCatching { consumeParser(resources.getXml(xmlResId)) }
        }

        // 2. Fallback to assets/appfilter.xml
        if (componentMap.isEmpty()) {
            runCatching {
                resources.assets.open("appfilter.xml").use { stream ->
                    val factory = XmlPullParserFactory.newInstance()
                    val parser = factory.newPullParser()
                    parser.setInput(stream, "UTF-8")
                    consumeParser(parser)
                }
            }
        }

        val parsed = ParsedIconPack(
            packageName = packPackage,
            resources = resources,
            componentMap = componentMap,
            packageFallbackMap = packageFallbackMap,
            calendarPrefixes = calendarPrefixes,
            iconBacks = iconBacks,
            iconMask = iconMask,
            iconUpon = iconUpon,
            scaleFactor = scaleFactor
        )
        parsedPacks[packPackage] = parsed
        return parsed
    }

    private fun resolveFromPack(
        pack: ParsedIconPack,
        componentName: ComponentName,
        dayOfMonth: Int
    ): Bitmap? {
        val fullKey = "${componentName.packageName}/${componentName.className}"

        // Dynamic calendar icon support
        pack.calendarPrefixes[fullKey]?.let { prefix ->
            val calDrawable = loadDrawableFromPack(pack, "$prefix$dayOfMonth")
            if (calDrawable != null) return drawableToBitmap(calDrawable, ICON_PX)
        }

        val drawableName = pack.componentMap[fullKey]
            ?: pack.packageFallbackMap[componentName.packageName]
            ?: return null

        val drawable = loadDrawableFromPack(pack, drawableName) ?: return null
        return drawableToBitmap(drawable, ICON_PX)
    }

    private fun maskUnthemedIcon(pack: ParsedIconPack, original: Drawable, seedKey: String): Bitmap {
        val hasMasking = pack.iconBacks.isNotEmpty() || pack.iconMask != null || pack.iconUpon != null
        if (!hasMasking) return drawableToBitmap(original, ICON_PX)

        val result = Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        // 1. Optional iconback chosen deterministically per package
        if (pack.iconBacks.isNotEmpty()) {
            val backName = pack.iconBacks[abs(seedKey.hashCode()) % pack.iconBacks.size]
            loadDrawableFromPack(pack, backName)?.let { back ->
                back.setBounds(0, 0, ICON_PX, ICON_PX)
                back.draw(canvas)
            }
        }

        // 2. Draw scaled original icon onto intermediate layer so iconmask cuts cleanly
        val iconLayer = Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888)
        val iconCanvas = Canvas(iconLayer)
        val scaledSize = (ICON_PX * pack.scaleFactor).roundToInt().coerceIn(32, ICON_PX)
        val offset = (ICON_PX - scaledSize) / 2
        original.setBounds(offset, offset, offset + scaledSize, offset + scaledSize)
        original.draw(iconCanvas)

        // 3. Apply iconmask (standard icon packs use opaque black mask for alpha punch-out)
        pack.iconMask?.let { maskName ->
            loadDrawableFromPack(pack, maskName)?.let { maskDrawable ->
                val maskBmp = drawableToBitmap(maskDrawable, ICON_PX)
                val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
                }
                iconCanvas.drawBitmap(maskBmp, 0f, 0f, maskPaint)
            }
        }

        canvas.drawBitmap(iconLayer, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))

        // 4. Optional iconupon overlay (gloss / rim)
        pack.iconUpon?.let { uponName ->
            loadDrawableFromPack(pack, uponName)?.let { upon ->
                upon.setBounds(0, 0, ICON_PX, ICON_PX)
                upon.draw(canvas)
            }
        }

        return result
    }

    private fun renderSystemDrawable(
        drawable: Drawable,
        styleMode: IconStyleMode,
        monochromeTintArgb: Int
    ): Bitmap {
        if (styleMode == IconStyleMode.MONOCHROME_M3) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
                val mono = drawable.monochrome
                if (mono != null) {
                    val bmp = Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    // Adaptive icon foregrounds have 18/108 inset on each side; zoom slightly so glyph fills shape cleanly
                    val pad = (-ICON_PX * 0.14f).roundToInt()
                    mono.setBounds(pad, pad, ICON_PX - pad, ICON_PX - pad)
                    mono.colorFilter = PorterDuffColorFilter(monochromeTintArgb, PorterDuff.Mode.SRC_IN)
                    mono.draw(canvas)
                    mono.colorFilter = null
                    return bmp
                }
            }
            val raw = drawableToBitmap(drawable, ICON_PX)
            return tintBitmapMonochrome(raw, monochromeTintArgb)
        }
        return drawableToBitmap(drawable, ICON_PX)
    }

    private fun tintBitmapMonochrome(source: Bitmap, tintArgb: Int): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val r = ((tintArgb shr 16) and 0xFF) / 255f
        val g = ((tintArgb shr 8) and 0xFF) / 255f
        val b = (tintArgb and 0xFF) / 255f

        // Preserve subtle internal luminance contrast while harmonizing to the M3 monochrome hue
        val cm = ColorMatrix(
            floatArrayOf(
                0.299f * r, 0.587f * r, 0.114f * r, 0f, 36f * r,
                0.299f * g, 0.587f * g, 0.114f * g, 0f, 36f * g,
                0.299f * b, 0.587f * b, 0.114f * b, 0f, 36f * b,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    private fun loadDrawableFromPack(packPackage: String, drawableName: String): Drawable? {
        val pack = getOrParsePack(packPackage) ?: return null
        return loadDrawableFromPack(pack, drawableName)
    }

    private fun loadDrawableFromPack(pack: ParsedIconPack, drawableName: String): Drawable? {
        val resId = pack.resources.getIdentifier(drawableName, "drawable", pack.packageName)
            .takeIf { it != 0 }
            ?: pack.resources.getIdentifier(drawableName, "mipmap", pack.packageName)
        if (resId == 0) return null
        return runCatching { pack.resources.getDrawable(resId, null) }.getOrNull()
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = Rect(0, 0, sizePx, sizePx)
        drawable.bounds = rect
        drawable.draw(canvas)
        return bmp
    }

    private fun normalizeComponentInfo(raw: String): String {
        val inner = raw.removePrefix("ComponentInfo{").removeSuffix("}").trim()
        val slash = inner.indexOf('/')
        if (slash <= 0) return inner
        val pkg = inner.substring(0, slash)
        val cls = inner.substring(slash + 1)
        val expanded = if (cls.startsWith(".")) "$pkg$cls" else cls
        return "$pkg/$expanded"
    }

    private fun extractPackageFromNormalized(normalized: String): String? {
        val slash = normalized.indexOf('/')
        return if (slash > 0) normalized.substring(0, slash) else null
    }
}
