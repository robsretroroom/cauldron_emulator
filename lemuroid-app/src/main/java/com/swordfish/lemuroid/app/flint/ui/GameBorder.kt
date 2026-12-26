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
import androidx.compose.ui.geometry.Size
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
 * touches and no focus. Black draws nothing; the bezel is board "Bezel ideas", A.
 */
@Composable
fun GameBorder(
    border: GameScreen.Border,
    hole: Rect,
    @Suppress("UNUSED_PARAMETER") pal: FirePal,
    modifier: Modifier = Modifier,
) {
    if (border == GameScreen.Border.BLACK) return
    val holePath = Path().apply { addRect(hole) }
    // everything below is cut out at the game's rectangle
    Box(modifier.fillMaxSize().drawWithContent { clipPath(holePath, ClipOp.Difference) { this@drawWithContent.drawContent() } }) {
        Bezel(hole)
    }
}

/**
 * A warm, dark bezel lit softly from below; the game in a black lens with rounded corners and a thin amber line along its
 * top; a glowing power ember with "POWER" under it, centred in the space left of the lens. No names or logos.
 */
@Composable
private fun Bezel(hole: Rect) {
    val d = LocalDensity.current
    val lens = with(d) { 12.dp.toPx() }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Color(0xFF100906))
        drawRect(
            Brush.radialGradient(
                0f to Color(0xFF3A1E0E),
                0.55f to Color(0xFF1A0E08),
                1f to Color(0xFF100906),
                center = Offset(size.width / 2f, size.height * 1.2f),
                radius = size.maxDimension * 0.8f,
            ),
        )
        val r = RoundRect(hole.left - lens, hole.top - lens, hole.right + lens, hole.bottom + lens, CornerRadius(16.dp.toPx()))
        val lensPath = Path().apply { addRoundRect(r) }
        drawPath(lensPath, Color(0xFF0A0604))
        drawPath(lensPath, Color(0x1AFFF1E2), style = Stroke(1.5.dp.toPx()))
        // the amber line along the lens' top
        val lineH = 2.5.dp.toPx()
        drawRoundRect(
            Brush.horizontalGradient(
                0f to Color.Transparent,
                0.2f to Color(0xFFFFB454),
                0.8f to Color(0xFFFFB454),
                1f to Color.Transparent,
                startX = r.left,
                endX = r.right,
            ),
            Offset(r.left, r.top - 1.dp.toPx()),
            Size(r.width, lineH),
            CornerRadius(lineH / 2f),
            alpha = 0.55f,
        )
    }
    // the power ember: centred in the space left of the lens, when there is room for it
    val side = hole.left - lens
    if (side >= with(d) { 44.dp.toPx() }) {
        val colW = with(d) { side.toDp() }
        val cy = hole.top + hole.height / 2f
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(side / 2f, cy - 6.dp.toPx())
            drawCircle(Brush.radialGradient(listOf(Color(0xA6FF963C), Color.Transparent), center = c, radius = 14.dp.toPx()), 14.dp.toPx(), c)
            drawCircle(Color(0xFFFFB454), 6.dp.toPx(), c)
        }
        Box(Modifier.offset { IntOffset(0, (cy + with(d) { 8.dp.toPx() }).toInt()) }.width(colW), contentAlignment = Alignment.TopCenter) {
            BasicText(
                "POWER",
                style = TextStyle(color = Color(0xFFC9B49A), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp, textAlign = TextAlign.Center),
            )
        }
    }
}
