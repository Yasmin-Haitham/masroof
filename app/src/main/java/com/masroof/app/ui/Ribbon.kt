package com.masroof.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/** Seven evenly spaced heights from the left edge to the right one, as shares of the drawing's height. */
private val crest = floatArrayOf(0.56f, 0.54f, 0.51f, 0.48f, 0.42f, 0.325f, 0.295f)
private val ribbon = floatArrayOf(0.705f, 0.765f, 0.772f, 0.745f, 0.69f, 0.655f, 0.615f)
private val fold = floatArrayOf(0.58f, 0.655f, 0.725f, 0.745f, 0.69f, 0.655f, 0.615f)

private const val STEPS = 48

/** The flowing light behind Home. A wave travels along it while the glow slowly swells and fades. */
@Composable
fun BreathingRibbon(modifier: Modifier) {
    val turn by rememberInfiniteTransition(label = "ribbon").animateFloat(
        0f, 1f, infiniteRepeatable(tween(14_000, easing = LinearEasing)), label = "turn"
    )
    // Read while drawing, so a frame only redraws and never lays the screen out again.
    Canvas(modifier) { ribbon(turn) }
}

/** [turn] runs 0..1 and ends where it starts: one pass of the wave, two breaths. */
fun DrawScope.ribbon(turn: Float) {
    val angle = turn * 2 * PI.toFloat()
    val breath = 0.5f + 0.5f * sin(2 * angle)
    val strength = 0.7f + 0.3f * breath
    val swell = 0.9f + 0.2f * breath

    fun height(points: FloatArray, shift: Float, x: Float) =
        (smooth(points, x) + 0.016f * sin(angle - x * 5f + shift) + 0.008f * (breath - 0.5f)) * size.height
    fun line(points: FloatArray, shift: Float) = List(STEPS + 1) { i ->
        val x = i / STEPS.toFloat()
        Offset(x * size.width, height(points, shift, x))
    }
    val top = line(crest, 0f)
    val main = line(ribbon, 1.4f)
    val inner = line(fold, 1.4f) // Sways with the ribbon, so the two meet where the fold closes.

    /** Soft round light at ([x], [y]), with a radius given as a share of the width. */
    fun light(color: Color, alpha: Float, x: Float, y: Float, radius: Float) {
        val center = Offset(x * size.width, y)
        val r = radius * swell * size.width
        val c = color.copy(alpha = alpha * strength)
        drawCircle(Brush.radialGradient(0f to c, 0.35f to c.copy(alpha = c.alpha * 0.55f), 0.7f to c.copy(alpha = c.alpha * 0.14f), 1f to Color.Transparent, center = center, radius = r), r, center)
    }
    fun across(vararg stops: Pair<Float, Color>) = Brush.horizontalGradient(*stops, endX = size.width)

    val glowTeal = Color(0xFF26A69D)
    clipPath(closed(main, 0f)) {
        light(Color(0xFF14607A), 0.5f, 0.35f, 0.6f * size.height, 0.75f)
        light(DeepPurple, 0.75f, 1f, height(ribbon, 1.4f, 1f), 0.6f)
    }
    clipPath(closed(top, 0f)) {
        light(glowTeal, 0.6f, 1f, height(crest, 0f, 1f), 0.36f)
        light(glowTeal, 0.65f, 0.84f, height(crest, 0f, 0.84f), 0.26f)
        light(glowTeal, 0.3f, 0.68f, height(crest, 0f, 0.68f), 0.2f)
    }
    clipPath(closed(main, size.height)) {
        light(Color(0xFFB36FDC), 0.9f, 1f, height(ribbon, 1.4f, 1f), 0.42f)
        light(Color(0xFF8A62C8), 0.5f, 0.8f, height(ribbon, 1.4f, 0.8f), 0.3f)
        light(Color(0xFF5E62B0), 0.3f, 0.58f, height(ribbon, 1.4f, 0.58f), 0.22f)
    }
    drawPath(
        path(inner + main.asReversed()),
        across(0f to Color.Transparent, 0.32f to Teal.copy(alpha = 0.42f * strength), 0.5f to Teal.copy(alpha = 0.3f * strength))
    )
    val thin = Stroke(1.dp.toPx())
    drawPath(path(top), across(0.55f to Color.Transparent, 0.85f to Teal.copy(alpha = 0.6f), 1f to Teal.copy(alpha = 0.35f)), style = thin)
    drawPath(path(main), across(0f to Color.Transparent, 0.4f to Teal.copy(alpha = 0.5f), 1f to Color(0xFFC99BEA).copy(alpha = 0.8f)), style = thin)
}

/** Everything between [edge] and the horizontal line at [y]. */
private fun DrawScope.closed(edge: List<Offset>, y: Float) = path(edge + Offset(size.width, y) + Offset(0f, y))

private fun path(points: List<Offset>) = Path().apply {
    moveTo(points[0].x, points[0].y)
    points.forEach { lineTo(it.x, it.y) }
}

/** A smooth curve (Catmull-Rom) through evenly spaced [points]. */
private fun smooth(points: FloatArray, x: Float): Float {
    val at = x * (points.size - 1)
    val i = at.toInt().coerceAtMost(points.size - 2)
    val t = at - i
    val a = points[(i - 1).coerceAtLeast(0)]
    val b = points[i]
    val c = points[i + 1]
    val d = points[(i + 2).coerceAtMost(points.size - 1)]
    return b + 0.5f * t * (c - a + t * (2 * a - 5 * b + 4 * c - d + t * (3 * (b - c) + d - a)))
}
