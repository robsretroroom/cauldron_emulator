package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.swordfish.lemuroid.app.flint.GameScreen
import com.swordfish.lemuroid.app.flint.ui.firelight.FireApp
import com.swordfish.lemuroid.app.flint.ui.firelight.FireMark
import com.swordfish.lemuroid.app.flint.ui.firelight.FirePal
import com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle
import java.io.File

/**
 * The border around the game, drawn in front of the game view with a hole exactly at the game's rectangle ([hole], in
 * pixels of this box). The on-screen controls and everything else of the game screen stay in front of it; it takes no
 * touches and no focus. As the boards "Border: …".
 */
@Composable
fun GameBorder(
    border: GameScreen.Border,
    hole: Rect,
    pal: FirePal,
    /** The game's wide picture or background, for "The game's own art". Without one: Embers. */
    art: File?,
    modifier: Modifier = Modifier,
) {
    val kind = if (border == GameScreen.Border.ART && art == null) GameScreen.Border.EMBERS else border
    if (kind == GameScreen.Border.BLACK) return
    val holePath = Path().apply { addRect(hole) }
    // everything below is cut out at the game's rectangle
    Box(modifier.fillMaxSize().drawWithContent { clipPath(holePath, ClipOp.Difference) { this@drawWithContent.drawContent() } }) {
        when (kind) {
            GameScreen.Border.EMBERS -> Embers(pal)
            GameScreen.Border.ART -> {
                Box(Modifier.fillMaxSize().background(Color.Black))
                val ctx = LocalContext.current
                // a still picture, never the live game: blurred like Showcase's backdrop, darkened, with a vignette
                AsyncImage(
                    coil.request.ImageRequest.Builder(ctx).data(art).allowHardware(false).transformations(BlurTransformation(24)).build(),
                    null,
                    Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Color.Black.copy(alpha = 0.45f))
                    drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)), center = center, radius = size.maxDimension * 0.7f))
                }
            }
            GameScreen.Border.MARK -> Mark(pal, hole)
            GameScreen.Border.HANDHELD -> Handheld(pal, hole)
            else -> {}
        }
    }
}

private fun Modifier.background(c: Color) = this.drawWithContent { drawRect(c); drawContent() }

/** The Firelight background: a soft warm glow at the lower corners and a few still embers at the sides. */
@Composable
private fun Embers(pal: FirePal) {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(pal.bg)
        val glow = Color(0xFFE0702E)
        listOf(Offset(0f, size.height), Offset(size.width, size.height)).forEach { c ->
            drawRect(Brush.radialGradient(listOf(glow.copy(alpha = 0.32f), Color.Transparent), center = c, radius = size.height * 0.75f))
        }
        // the same embers every time: fixed places on each side
        val spots = listOf(0.08f to 0.22f, 0.04f to 0.47f, 0.11f to 0.66f, 0.06f to 0.85f, 0.13f to 0.36f, 0.09f to 0.93f, 0.03f to 0.12f)
        spots.forEachIndexed { i, (x, y) ->
            val r = (if (i % 3 == 0) 2.6f else 1.8f) * density
            val a = if (i % 2 == 0) 0.75f else 0.45f
            listOf(x, 1f - x).forEach { px ->
                val p = Offset(size.width * px, size.height * (if (px < 0.5f) y else 1f - y * 0.9f))
                drawCircle(glow.copy(alpha = a * 0.35f), r * 3.5f, p)
                drawCircle(Color(0xFFFFB454).copy(alpha = a), r, p)
            }
        }
    }
}

/**
 * Black with the Cauldron logo and name at 55 %: with borders only at the sides, logo over name in the middle of the left
 * border; as soon as there is a border at the bottom, logo and name in one row in the middle of the lower edge.
 */
@Composable
private fun Mark(
    pal: FirePal,
    hole: Rect,
) {
    Box(Modifier.fillMaxSize().background(Color.Black))
    val d = LocalDensity.current
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val hPx = constraints.maxHeight.toFloat()
        val bottom = hPx - hole.bottom
        if (bottom >= with(d) { 56.dp.toPx() }) {
            // a border at the bottom: logo and name in one row in the middle of the lower edge
            Row(
                Modifier.offset { IntOffset(0, hole.bottom.toInt()) }.width(maxWidth).height(with(d) { bottom.toDp() }).alpha(0.55f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            ) {
                FireMark(FireApp.Cauldron, pal, 30.dp, label = null)
                Spacer(Modifier.width(10.dp))
                BasicText("Cauldron", style = fireTitle(20.sp, pal.text))
            }
        } else if (hole.left >= with(d) { 64.dp.toPx() }) {
            // borders only at the sides: logo over name in the middle of the left border
            Column(
                Modifier.width(with(d) { hole.left.toDp() }).height(maxHeight).alpha(0.55f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            ) {
                FireMark(FireApp.Cauldron, pal, 44.dp, label = null)
                BasicText("Cauldron", style = fireTitle(22.sp, pal.text))
            }
        }
    }
}

/** A plain dark body and bezel in the kit's colours, a small power light; no console logos or names. */
@Composable
private fun Handheld(
    pal: FirePal,
    hole: Rect,
) {
    val f = pal
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Color(0xFF0E0A08))
        // the body: rounded, a shade lighter than the room
        val m = 10.dp.toPx()
        drawRoundRect(f.solid, Offset(m, m), Size(size.width - 2 * m, size.height - 2 * m), CornerRadius(28.dp.toPx()))
        // the bezel: dark, 18 around the screen, a thin line at its edge
        val b = 18.dp.toPx()
        val bezel = RoundRect(hole.left - b, hole.top - b, hole.right + b, hole.bottom + b, CornerRadius(14.dp.toPx()))
        drawPath(Path().apply { addRoundRect(bezel) }, Color(0xFF070504))
        drawPath(Path().apply { addRoundRect(bezel) }, f.line, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
        // the power light, left of the screen in the bezel's height
        val light = Offset((hole.left - b - 22.dp.toPx()).coerceAtLeast(m + 14.dp.toPx()), hole.top + hole.height * 0.3f)
        drawCircle(Color(0xFFFF5A2E).copy(alpha = 0.35f), 7.dp.toPx(), light)
        drawCircle(Color(0xFFFF6A3A), 3.dp.toPx(), light)
    }
}
