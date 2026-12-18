package com.aura.fx.effects.fx

import android.graphics.Matrix
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import kotlinx.coroutines.delay
import android.graphics.Path as AndroidPath

/**
 * Material 3 Expressive shapes (the official MaterialShapes set: cookies, clovers, sunny, burst...)
 * and the tools to morph between them. MaterialShapes are normalised to a 0..1 square.
 */
object AuraShapes {
    /** The playful set the effects cycle through. */
    val Cycle: List<RoundedPolygon> by lazy {
        listOf(
            MaterialShapes.Cookie9Sided,
            MaterialShapes.Clover4Leaf,
            MaterialShapes.Sunny,
            MaterialShapes.Cookie12Sided,
            MaterialShapes.SoftBurst,
            MaterialShapes.Flower,
            MaterialShapes.Puffy,
            MaterialShapes.Cookie6Sided,
        )
    }

    /** Softer shapes for calm, slow effects. */
    val Calm: List<RoundedPolygon> by lazy {
        listOf(
            MaterialShapes.Circle,
            MaterialShapes.Cookie12Sided,
            MaterialShapes.Sunny,
            MaterialShapes.Cookie9Sided,
            MaterialShapes.Clover8Leaf,
        )
    }
}

/** A Compose [Shape] from a MaterialShapes polygon, usable with clip, background and border. */
@Stable
class PolygonShape(private val polygon: RoundedPolygon, private val rotation: Float = 0f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val p = polygon.toPath(AndroidPath())
        p.transform(fitMatrix(size.width, size.height, rotation))
        return Outline.Generic(p.asComposePath())
    }
}

/**
 * A reveal through a MaterialShape: at [progress] 0 nothing shows, at 1 the shape (centred,
 * turning a little as it grows) is big enough to cover the whole area.
 */
@Stable
class ShapeReveal(private val polygon: RoundedPolygon, private val progress: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val d = kotlin.math.hypot(size.width, size.height) * 1.35f * progress.coerceAtLeast(0f)
        val p = polygon.toPath(AndroidPath())
        p.transform(Matrix().apply {
            setTranslate(-0.5f, -0.5f)
            postScale(d, d)
            postRotate((1f - progress) * 90f)
            postTranslate(size.width / 2f, size.height / 2f)
        })
        return Outline.Generic(p.asComposePath())
    }
}

/** A Compose [Shape] part-way through a morph, for clipping content to a shape in motion. */
@Stable
class MorphShape(private val morph: Morph, private val progress: Float, private val rotation: Float = 0f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val p = morph.toPath(progress, AndroidPath())
        p.transform(fitMatrix(size.width, size.height, rotation))
        return Outline.Generic(p.asComposePath())
    }
}

private fun fitMatrix(w: Float, h: Float, rotation: Float) = Matrix().apply {
    setScale(w, h)
    if (rotation != 0f) postRotate(rotation, w / 2f, h / 2f)
}

/** Reusable drawing of polygons and morphs, with no allocation per frame. */
class ShapePainter {
    private val path = AndroidPath()
    private val matrix = Matrix()

    fun DrawScope.drawMorph(
        morph: Morph,
        progress: Float,
        color: Color,
        center: Offset,
        diameter: Float,
        rotation: Float = 0f,
        alpha: Float = 1f,
        style: DrawStyle = Fill,
    ) {
        path.rewind()
        morph.toPath(progress, path)
        place(center, diameter, rotation)
        drawPath(path.asComposePath(), color, alpha = alpha, style = style)
    }

    fun DrawScope.drawPolygon(
        polygon: RoundedPolygon,
        color: Color,
        center: Offset,
        diameter: Float,
        rotation: Float = 0f,
        alpha: Float = 1f,
        style: DrawStyle = Fill,
    ) {
        path.rewind()
        polygon.toPath(path)
        place(center, diameter, rotation)
        drawPath(path.asComposePath(), color, alpha = alpha, style = style)
    }

    private fun place(center: Offset, diameter: Float, rotation: Float) {
        matrix.setTranslate(-0.5f, -0.5f)
        matrix.postScale(diameter, diameter)
        matrix.postRotate(rotation)
        matrix.postTranslate(center.x, center.y)
        path.transform(matrix)
    }
}

/**
 * Steps through [shapes] forever, morphing each into the next on an expressive spring (it
 * overshoots a touch, so the shape "pops" into place like Material's loading indicator).
 * Returns the current morph and its progress; draw them with [ShapePainter].
 */
class ShapeCycle(val morphs: List<Morph>) {
    var index by mutableIntStateOf(0)
        internal set
    internal val progress = Animatable(0f)
    val morph: Morph get() = morphs[index]
    val value: Float get() = progress.value
}

@Composable
fun rememberShapeCycle(
    shapes: List<RoundedPolygon> = AuraShapes.Cycle,
    holdMs: Long = 1400,
    running: Boolean = true,
): ShapeCycle {
    val cycle = remember(shapes) {
        ShapeCycle(shapes.indices.map { Morph(shapes[it], shapes[(it + 1) % shapes.size]) })
    }
    LaunchedEffect(cycle, running) {
        while (running) {
            delay(holdMs)
            cycle.progress.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 180f))
            cycle.index = (cycle.index + 1) % cycle.morphs.size
            cycle.progress.snapTo(0f)
        }
    }
    return cycle
}

/** A single shape that keeps morphing and slowly turning: the signature Material 3 Expressive motif. */
@Composable
fun MorphingBlob(
    color: Color,
    modifier: Modifier = Modifier,
    shapes: List<RoundedPolygon> = AuraShapes.Cycle,
    holdMs: Long = 1400,
    degreesPerSecond: Float = 18f,
    time: State<Float> = rememberFrameTime(),
) {
    val cycle = rememberShapeCycle(shapes, holdMs)
    val painter = remember { ShapePainter() }
    Canvas(modifier) {
        with(painter) {
            drawMorph(cycle.morph, cycle.value, color, center, size.minDimension, time.value * degreesPerSecond)
        }
    }
}
