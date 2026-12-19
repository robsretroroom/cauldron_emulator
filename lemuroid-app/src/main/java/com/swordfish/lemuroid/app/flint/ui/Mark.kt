package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp

private val Amber = Color(0xFFFFB454)
private val Clay = Color(0xFFD98A35)
private val Coral = Color(0xFFFF7A45)

/** One bubble of the cauldron: x on the 48 grid, radius, and how far it has risen (0 to 1, it pops near the end). */
data class Bubble(val x: Float, val r: Float, val progress: Float)

/** The three resting bubbles of the logo. */
val logoBubbles = listOf(Bubble(20f, 2f, -1f), Bubble(27f, 1.5f, -2f), Bubble(24f, 1.1f, -3f))

private val potRim = "M9 16h30v3H9z"
private val potBody = "M11 19h26c0 9-5 14-13 14s-13-5-13-14z"
private val flamePaths =
    listOf(
        "M24,37c-4.4,0 -7,-2.8 -7,-6.4c0,-3 2,-5 3.7,-7c0.6,1.6 1.5,2.4 2.5,3c0,-3.2 1.6,-6.4 4,-8.6c0.4,4 4.8,6.2 4.8,12.2c0,3.8 -3,6.8 -8,6.8z" to Amber,
        "M24,37c-2.2,0 -3.6,-1.4 -3.6,-3.2c0,-1.9 1.4,-3 2.2,-4.2c0.5,0.9 1.2,1.3 1.7,1.7c0.4,-1.4 1.3,-2.4 2,-3.3c0.9,2 1.3,3.2 1.3,4.8c0,2.4 -1.8,4.2 -3.6,4.2z" to Coral,
    )
private val archPaths =
    listOf(
        "M7.000 21.100A17 17 0 0 1 9.322 13.423L12.670 15.625A13 13 0 0 0 11.000 21.100Z" to Amber,
        "M10.311 11.920A17 17 0 0 1 16.450 6.769L18.037 10.448A13 13 0 0 0 13.659 14.122Z" to Amber,
        "M17.825 5.412A17.7 17.7 0 0 1 30.175 5.412L28.032 10.380A12.3 12.3 0 0 0 19.968 10.380Z" to Coral,
        "M31.550 6.769A17 17 0 0 1 37.689 11.920L34.341 14.122A13 13 0 0 0 29.963 10.448Z" to Amber,
        "M38.678 13.423A17 17 0 0 1 41.000 21.100L37.000 21.100A13 13 0 0 0 35.330 15.625Z" to Amber,
        "M7.000,22.900H11.000V31.550H7.000Z" to Amber,
        "M37.000,22.900H41.000V31.550H37.000Z" to Amber,
        "M7.000,33.350H11.000V42.000H7.000Z" to Amber,
        "M37.000,33.350H41.000V42.000H37.000Z" to Amber,
    )

/**
 * The Cauldron mark on a 48 by 48 grid: a pot over Hearth's flame, with bubbles.
 * [flame] scales the flame (1 is the logo, the setup grows it from 0.32); [arch] fades in Hearth's arch for the hand-over;
 * [bubbles] are the logo's resting bubbles or rising ones for the animations; [potDy] lowers the pot into place.
 */
@Composable
fun CauldronMark(
    size: Dp,
    modifier: Modifier = Modifier,
    flame: Float = 1f,
    flameDy: Float = 4f,
    potAlpha: Float = 1f,
    potDy: Float = 0f,
    bubbles: List<Bubble> = logoBubbles,
    arch: Float = 0f,
    archScale: Float = 1f,
    rimGlow: Float = 0f,
) {
    val parsed =
        remember {
            Parsed(
                PathParser().parsePathString(potRim).toPath(),
                PathParser().parsePathString(potBody).toPath(),
                flamePaths.map { (d, c) -> PathParser().parsePathString(d).toPath() to c },
                archPaths.map { (d, c) -> PathParser().parsePathString(d).toPath() to c },
            )
        }
    Canvas(modifier.size(size)) {
        val k = this.size.width / 48f
        scale(k, k, pivot = Offset.Zero) {
            if (arch > 0f) {
                withTransform({ scale(archScale, archScale, Offset(24f, 24f)) }) {
                    parsed.arch.forEach { (path, c) -> drawPath(path, c, alpha = arch.coerceIn(0f, 1f)) }
                }
            }
            if (flame > 0f) {
                withTransform({
                    translate(0f, flameDy)
                    scale(flame * 0.6f, flame * 0.6f, Offset(24f, 37f))
                }) {
                    parsed.flame.forEach { (path, c) -> drawPath(path, c) }
                }
            }
            if (potAlpha > 0f) {
                translate(0f, potDy) { drawPot(parsed, potAlpha.coerceIn(0f, 1f), bubbles, rimGlow) }
            }
        }
    }
}

private class Parsed(
    val rim: androidx.compose.ui.graphics.Path,
    val body: androidx.compose.ui.graphics.Path,
    val flame: List<Pair<androidx.compose.ui.graphics.Path, Color>>,
    val arch: List<Pair<androidx.compose.ui.graphics.Path, Color>>,
)

private fun DrawScope.drawPot(
    p: Parsed,
    alpha: Float,
    bubbles: List<Bubble>,
    rimGlow: Float,
) {
    val legs = Stroke(width = 2.4f, cap = StrokeCap.Round)
    drawLine(Clay, Offset(15f, 31f), Offset(12f, 37f), 2.4f, StrokeCap.Round, alpha = alpha)
    drawLine(Clay, Offset(33f, 31f), Offset(36f, 37f), 2.4f, StrokeCap.Round, alpha = alpha)
    drawPath(p.rim, Clay, alpha = alpha)
    drawPath(p.body, Amber, alpha = alpha)
    if (rimGlow > 0f) drawLine(Coral, Offset(9f, 16f), Offset(39f, 16f), 1.2f, alpha = (rimGlow * alpha).coerceIn(0f, 1f))
    bubbles.forEach { b ->
        when {
            // resting bubbles of the logo use negative progress
            b.progress < 0f -> {
                val y = when (b.progress) { -1f -> 11f; -2f -> 8f; else -> 12.5f }
                drawCircle(Coral, b.r, Offset(b.x, y), alpha = alpha)
            }
            b.progress in 0f..1f -> {
                val t = b.progress
                val y = 16f - 10f * t
                val r = b.r * (0.5f + 0.7f * (t / 0.6f).coerceAtMost(1f))
                if (t < 0.82f) {
                    drawCircle(Coral, r, Offset(b.x, y), alpha = alpha)
                } else {
                    val q = (t - 0.82f) / 0.18f
                    drawCircle(Coral, r, Offset(b.x, y), alpha = alpha * 0.6f * (1f - q))
                    listOf(-1f to -0.6f, 1f to -0.6f, 0f to -1f).forEach { (dx, dy) ->
                        val s = 1.4f + 2.4f * q
                        drawLine(
                            Coral, Offset(b.x + dx * s, y + dy * s), Offset(b.x + dx * (s + 1.2f), y + dy * (s + 1.2f)),
                            1f, StrokeCap.Round, alpha = alpha * (1f - q),
                        )
                    }
                }
            }
        }
    }
    legs.hashCode()
}

/** Bubbles that rise one after another forever, for screens that wait (starting a game, scanning). [t] is seconds. */
fun loopBubbles(t: Float): List<Bubble> {
    val period = 1.6f
    return listOf(Bubble(21f, 1.8f, 0f), Bubble(27f, 1.5f, 0.55f), Bubble(24f, 1.3f, 1.1f)).map { b ->
        val local = ((t - b.progress) % period + period) % period
        b.copy(progress = (local / 0.7f).let { if (it > 1f) 2f else it })
    }
}
