package dev.lunokhod.launcher.ui.theme

import android.graphics.Matrix
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import dev.lunokhod.launcher.data.ExpressiveIconShape
import kotlin.math.min

/**
 * High-performance Material 3 Expressive [RoundedPolygon] Compose [Shape].
 * Precomputes the unit-centered path & bounds ONCE at construction and caches
 * the transformed [Outline] per size so repeated layout/draw passes do zero math.
 */
class RoundedPolygonShape(
    polygon: RoundedPolygon,
    private val rotationDegrees: Float = 0f
) : Shape {
    private val unitPath = AndroidPath()
    private val unitWidth: Float
    private val unitHeight: Float

    @Volatile
    private var cachedWidth = -1f
    @Volatile
    private var cachedHeight = -1f
    @Volatile
    private var cachedOutline: Outline.Generic? = null

    init {
        val rawPath = AndroidPath()
        polygon.toPath(rawPath)
        val bounds = FloatArray(4)
        polygon.calculateBounds(bounds, approximate = false)
        unitWidth = (bounds[2] - bounds[0]).coerceAtLeast(0.001f)
        unitHeight = (bounds[3] - bounds[1]).coerceAtLeast(0.001f)
        val cx = (bounds[0] + bounds[2]) * 0.5f
        val cy = (bounds[1] + bounds[3]) * 0.5f

        val m = Matrix()
        m.postTranslate(-cx, -cy)
        if (rotationDegrees != 0f) {
            m.postRotate(rotationDegrees)
        }
        rawPath.transform(m, unitPath)
    }

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val existing = cachedOutline
        if (existing != null && cachedWidth == size.width && cachedHeight == size.height) {
            return existing
        }

        val scale = min(size.width / unitWidth, size.height / unitHeight)
        val matrix = Matrix().apply {
            postScale(scale, scale)
            postTranslate(size.width * 0.5f, size.height * 0.5f)
        }
        val outPath = AndroidPath()
        unitPath.transform(matrix, outPath)
        val outline = Outline.Generic(outPath.asComposePath())
        cachedWidth = size.width
        cachedHeight = size.height
        cachedOutline = outline
        return outline
    }
}

/**
 * Fluidly morphs between two [RoundedPolygon]s via [Morph] at any [progress] in 0f..1f.
 * Caches morph bounds once so per-frame morph animation allocates minimally.
 */
class MorphPolygonShape(
    private val morph: Morph,
    private val progress: Float,
    private val rotationDegrees: Float = 0f
) : Shape {
    private val polyWidth: Float
    private val polyHeight: Float
    private val centerX: Float
    private val centerY: Float

    init {
        val bounds = FloatArray(4)
        morph.calculateBounds(bounds, approximate = true)
        polyWidth = (bounds[2] - bounds[0]).coerceAtLeast(0.001f)
        polyHeight = (bounds[3] - bounds[1]).coerceAtLeast(0.001f)
        centerX = (bounds[0] + bounds[2]) * 0.5f
        centerY = (bounds[1] + bounds[3]) * 0.5f
    }

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val clamped = progress.coerceIn(0f, 1f)
        val androidPath = AndroidPath()
        morph.toPath(clamped, androidPath)

        val scale = min(size.width / polyWidth, size.height / polyHeight)
        val matrix = Matrix().apply {
            postTranslate(-centerX, -centerY)
            if (rotationDegrees != 0f) postRotate(rotationDegrees)
            postScale(scale, scale)
            postTranslate(size.width * 0.5f, size.height * 0.5f)
        }
        androidPath.transform(matrix)
        return Outline.Generic(androidPath.asComposePath())
    }
}

object ExpressiveShapes {
    /** Pre-built singleton shapes for zero-allocation reuse across all lists and clocks. */
    val cookie7Shape: Shape by lazy { RoundedPolygonShape(MaterialShapes.Cookie7Sided) }
    val clover4Shape: Shape by lazy { RoundedPolygonShape(MaterialShapes.Clover4Leaf) }
    val sunnyShape: Shape by lazy { RoundedPolygonShape(MaterialShapes.Sunny) }
    val softBurstShape: Shape by lazy { RoundedPolygonShape(MaterialShapes.SoftBurst) }
    val ovalShape: Shape by lazy { RoundedPolygonShape(MaterialShapes.Oval) }
    val flowerShape: Shape by lazy { RoundedPolygonShape(MaterialShapes.Flower) }
    val circlePolyShape: Shape by lazy { RoundedPolygonShape(MaterialShapes.Circle) }
    val archShape: Shape by lazy { RoundedPolygonShape(MaterialShapes.Arch) }
    val puffyShape: Shape by lazy { RoundedPolygonShape(MaterialShapes.Puffy) }
    val gemShape: Shape by lazy { RoundedPolygonShape(MaterialShapes.Gem) }
    val slantedShape: Shape by lazy { RoundedPolygonShape(MaterialShapes.Slanted) }

    val morphCycle: List<RoundedPolygon> by lazy {
        listOf(
            MaterialShapes.Cookie7Sided,
            MaterialShapes.Clover4Leaf,
            MaterialShapes.SoftBurst,
            MaterialShapes.PuffyDiamond,
            MaterialShapes.Cookie9Sided,
            MaterialShapes.Sunny,
            MaterialShapes.Flower,
            MaterialShapes.Arch,
            MaterialShapes.Bun,
            MaterialShapes.Oval
        )
    }

    /**
     * Pre-computed consecutive Morph + bounds pairs so scrubbing the Alphabet Wave Rail
     * NEVER runs the cubic-bezier feature-mapping solver on the UI thread.
     */
    data class CachedMorph(
        val morph: Morph,
        val width: Float,
        val height: Float,
        val centerX: Float,
        val centerY: Float
    )

    val precomputedMorphCycle: List<CachedMorph> by lazy {
        val list = morphCycle
        List(list.size) { i ->
            val from = list[i]
            val to = list[(i + 1) % list.size]
            val m = Morph(from, to)
            val b = FloatArray(4)
            m.calculateBounds(b, approximate = true)
            CachedMorph(
                morph = m,
                width = (b[2] - b[0]).coerceAtLeast(0.001f),
                height = (b[3] - b[1]).coerceAtLeast(0.001f),
                centerX = (b[0] + b[2]) * 0.5f,
                centerY = (b[1] + b[3]) * 0.5f
            )
        }
    }

    val analogDials: List<Pair<String, RoundedPolygon>> by lazy {
        listOf(
            "12-Cookie" to MaterialShapes.Cookie12Sided,
            "Sunny" to MaterialShapes.Sunny,
            "8-Clover" to MaterialShapes.Clover8Leaf,
            "Flower" to MaterialShapes.Flower,
            "9-Cookie" to MaterialShapes.Cookie9Sided,
            "Soft Burst" to MaterialShapes.SoftBurst
        )
    }

    val analogDialShapes: List<Shape> by lazy {
        analogDials.map { RoundedPolygonShape(it.second) }
    }

    private val systemIconShape = RoundedCornerShape(28)
    private val squircleIconShape = RoundedCornerShape(32)

    fun iconShapeFor(shape: ExpressiveIconShape): Shape = when (shape) {
        ExpressiveIconShape.SYSTEM -> systemIconShape
        ExpressiveIconShape.SQUIRCLE -> squircleIconShape
        ExpressiveIconShape.CIRCLE -> CircleShape
        ExpressiveIconShape.COOKIE_7 -> cookie7Shape
        ExpressiveIconShape.CLOVER_4 -> clover4Shape
        ExpressiveIconShape.ARCH -> archShape
        ExpressiveIconShape.PUFFY -> puffyShape
        ExpressiveIconShape.GEM -> gemShape
        ExpressiveIconShape.SLANTED -> slantedShape
    }

    /**
     * Builds a crisp [AndroidPath] scaled to [sizePx] for pre-baking icon masks on a background
     * Canvas so LazyColumn rows render as single unclipped GPU textured quads (zero stencil clip!).
     */
    fun buildAndroidMaskPath(shape: ExpressiveIconShape, sizePx: Int): AndroidPath {
        val s = sizePx.toFloat()
        val path = AndroidPath()
        when (shape) {
            ExpressiveIconShape.SYSTEM -> {
                val r = s * 0.28f
                path.addRoundRect(0f, 0f, s, s, r, r, AndroidPath.Direction.CW)
            }
            ExpressiveIconShape.SQUIRCLE -> {
                val r = s * 0.34f
                path.addRoundRect(0f, 0f, s, s, r, r, AndroidPath.Direction.CW)
            }
            ExpressiveIconShape.CIRCLE -> {
                path.addCircle(s * 0.5f, s * 0.5f, s * 0.5f, AndroidPath.Direction.CW)
            }
            else -> {
                val poly = when (shape) {
                    ExpressiveIconShape.COOKIE_7 -> MaterialShapes.Cookie7Sided
                    ExpressiveIconShape.CLOVER_4 -> MaterialShapes.Clover4Leaf
                    ExpressiveIconShape.ARCH -> MaterialShapes.Arch
                    ExpressiveIconShape.PUFFY -> MaterialShapes.Puffy
                    ExpressiveIconShape.GEM -> MaterialShapes.Gem
                    ExpressiveIconShape.SLANTED -> MaterialShapes.Slanted
                    else -> MaterialShapes.Circle
                }
                poly.toPath(path)
                val bounds = FloatArray(4)
                poly.calculateBounds(bounds, approximate = false)
                val w = (bounds[2] - bounds[0]).coerceAtLeast(0.001f)
                val h = (bounds[3] - bounds[1]).coerceAtLeast(0.001f)
                val cx = (bounds[0] + bounds[2]) * 0.5f
                val cy = (bounds[1] + bounds[3]) * 0.5f
                val scale = min(s / w, s / h)
                val m = Matrix().apply {
                    postTranslate(-cx, -cy)
                    postScale(scale, scale)
                    postTranslate(s * 0.5f, s * 0.5f)
                }
                path.transform(m)
            }
        }
        return path
    }

    fun segmentedItemShape(
        index: Int,
        count: Int,
        outerRadius: Dp = 24.dp,
        innerRadius: Dp = 6.dp
    ): RoundedCornerShape = when {
        count <= 1 -> RoundedCornerShape(outerRadius)
        index == 0 -> RoundedCornerShape(
            topStart = outerRadius,
            topEnd = outerRadius,
            bottomStart = innerRadius,
            bottomEnd = innerRadius
        )
        index == count - 1 -> RoundedCornerShape(
            topStart = innerRadius,
            topEnd = innerRadius,
            bottomStart = outerRadius,
            bottomEnd = outerRadius
        )
        else -> RoundedCornerShape(innerRadius)
    }
}
