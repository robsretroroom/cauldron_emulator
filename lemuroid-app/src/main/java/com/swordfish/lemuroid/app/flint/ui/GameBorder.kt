package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swordfish.lemuroid.app.flint.GameScreen
import com.swordfish.lemuroid.app.flint.ui.firelight.FirePal

/**
 * The border around the game, drawn in front of the game view with a hole exactly at the game's rectangle ([hole], in
 * pixels of this box). The on-screen controls and everything else of the game screen stay in front of it; it takes no
 * touches and no focus. Black draws nothing; the bezel is board "Bezel power light", 1.
 */
@Composable
fun GameBorder(
    border: GameScreen.Border,
    hole: Rect,
    pal: FirePal,
    modifier: Modifier = Modifier,
) {
    if (border == GameScreen.Border.BLACK) return
    val holePath = Path().apply { addRect(hole) }
    // everything below is cut out at the game's rectangle
    Box(modifier.fillMaxSize().drawWithContent { clipPath(holePath, ClipOp.Difference) { this@drawWithContent.drawContent() } }) {
        Bezel(hole, pal)
    }
}

/**
 * Plain black; the game in a dark lens with rounded corners and a thin rim; a glowing power light with "POWER" under it,
 * a quarter of the way down the game, centred in the space left of the lens (board "Bezel power light", B). No names or
 * logos. Its colours are its own with every accent; only with Flare the lens, its rim and the word are grey, as all of Flare's
 * surfaces are. The light keeps its amber.
 */
@Composable
private fun Bezel(
    hole: Rect,
    pal: FirePal,
) {
    fun own(c: Color): Color = if (pal.neutral) pal.tint(c) else c
    val d = LocalDensity.current
    val lens = with(d) { 12.dp.toPx() }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Color.Black)
        val r = RoundRect(hole.left - lens, hole.top - lens, hole.right + lens, hole.bottom + lens, CornerRadius(16.dp.toPx()))
        val lensPath = Path().apply { addRoundRect(r) }
        drawPath(lensPath, if (pal.neutral) Color(0xFF070707) else Color(0xFF0A0604))
        drawPath(lensPath, own(Color(0x29FFF1E2)), style = Stroke(1.5.dp.toPx()))
    }
    // the power light: only when there is room for it left of the lens
    val side = hole.left - lens
    if (side >= with(d) { 44.dp.toPx() }) {
        val colW = with(d) { side.toDp() }
        val cy = hole.top + hole.height * 0.25f
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(side / 2f, cy)
            drawCircle(Brush.radialGradient(listOf(Color(0xA6FF963C), Color.Transparent), center = c, radius = 14.dp.toPx()), 14.dp.toPx(), c)
            drawCircle(Color(0xFFFFB454), 6.dp.toPx(), c)
        }
        Box(Modifier.offset { IntOffset(0, (cy + with(d) { 15.dp.toPx() }).toInt()) }.width(colW), contentAlignment = Alignment.TopCenter) {
            BasicText(
                "POWER",
                style = TextStyle(color = own(Color(0xFFC9B49A)), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp, textAlign = TextAlign.Center),
            )
        }
    }
}
