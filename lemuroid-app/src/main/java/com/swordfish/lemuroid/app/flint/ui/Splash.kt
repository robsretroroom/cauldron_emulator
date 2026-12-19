package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.app.flint.Sounds
import kotlinx.coroutines.delay

/** Position of [t] between [a] and [b], from 0 to 1. Times are in percent of the whole animation, as in Hearth. */
private fun seg(
    t: Float,
    a: Float,
    b: Float,
) = ((t - a) / (b - a)).coerceIn(0f, 1f)

private fun lerp(
    a: Float,
    b: Float,
    f: Float,
) = a + (b - a) * f

/** The splash when Flint opens: the mark and the name, like Hearth's, for a moment before the library. */
@Composable
fun LaunchSplash(onDone: () -> Unit) {
    val p = LocalPal.current
    var fading by remember { mutableStateOf(false) }
    val a by animateFloatAsState(if (fading) 0f else 1f, tween(250), label = "splashFade")
    LaunchedEffect(Unit) {
        delay(900)
        fading = true
        delay(260)
        onDone()
    }
    Box(Modifier.fillMaxSize().alpha(a).background(p.bg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlintMark(88.dp)
            Label("Flint", size = 28, weight = FontWeight.SemiBold)
        }
    }
}

private const val SETUP_MS = 5200

/**
 * Plays once after the setup, on Hearth's 5.2 second timeline. It carries on from the Done step: the same whole stone with
 * its full spark glides to the middle, three light strikes make the spark flicker, the real strike makes it flare and settle,
 * "Flint" rises, and everything fades into the library. Any button or a tap skips it.
 */
@Composable
fun SetupAnimation(onDone: () -> Unit) {
    val p = LocalPal.current
    val clock = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        clock.animateTo(100f, tween(SETUP_MS, easing = LinearEasing))
        onDone()
    }
    LaunchedEffect(Unit) {
        var at = 0f
        suspend fun cue(
            percent: Float,
            action: () -> Unit,
        ) {
            delay(((percent - at) * SETUP_MS / 100f).toLong().coerceAtLeast(0))
            at = percent
            action()
        }
        cue(14f) { Sounds.stone() }
        cue(20f) { Sounds.stone() }
        cue(26f) { Sounds.stone() }
        cue(29f) { Sounds.crackle() }
        cue(32f) { Sounds.ignite() }
    }
    val t = clock.value
    val glide = FastOutSlowInEasing.transform(seg(t, 0f, 12f))
    val flicker = listOf(15f, 21f, 27f).sumOf { c -> (if (t in (c - 1f)..(c + 1.5f)) 0.12 * (1 - kotlin.math.abs(t - c) / 1.5) else 0.0) }.toFloat()
    val spark =
        when {
            t < 31f -> 1f + flicker.coerceAtLeast(0f)
            t < 36f -> lerp(1f, 1.45f, seg(t, 31f, 36f))
            t < 42f -> lerp(1.45f, 0.92f, seg(t, 36f, 42f))
            else -> lerp(0.92f, 1f, seg(t, 42f, 50f))
        }
    val turn =
        when {
            t < 31f -> 0f
            t < 36f -> 12f * seg(t, 31f, 36f)
            t < 42f -> lerp(12f, 4f, seg(t, 36f, 42f))
            else -> lerp(4f, 0f, seg(t, 42f, 50f))
        }
    val embers = if (t < 38f) seg(t, 32f, 38f) else 1f - seg(t, 38f, 50f)
    val streak =
        listOf(14f to 0.7f, 20f to 0.7f, 26f to 0.7f).maxOf { (c, v) -> if (t in c..(c + 1.5f)) v * (1f - seg(t, c, c + 1.5f)) else 0f }
            .coerceAtLeast(if (t in 29f..32f) (if (t < 30f) seg(t, 29f, 30f) else 1f - seg(t, 30f, 32f)) else 0f)
    val glow = (if (t < 30f) 0.3f * seg(t, 0f, 12f) else lerp(0.3f, 1f, seg(t, 30f, 53f))) * (1f - seg(t, 84f, 100f))
    val fade = 1f - seg(t, 84f, 99f)
    val word = seg(t, 50f, 59f) * fade
    val by = seg(t, 58f, 65f) * 0.85f * fade
    BoxWithConstraints(
        Modifier.fillMaxSize().background(p.bg.copy(alpha = 1f - seg(t, 90f, 100f))).pointerInput(Unit) { detectTapGestures { onDone() } },
    ) {
        val compact = maxWidth < 600.dp
        // where the Done step leaves the stone: the middle of the 320 dp side column, a little above centre
        val startX: Dp = if (compact) maxWidth / 2 else 160.dp
        val startY: Dp = maxHeight / 2 - (if (compact) 0.dp else 60.dp)
        val endX: Dp = maxWidth / 2
        val endY: Dp = maxHeight / 2 - 30.dp
        val startSize = if (compact) 64f else 150f
        val size = lerp(startSize, 210f, glide)
        val cx = startX + (endX - startX) * glide
        val cy = startY + (endY - startY) * glide
        Box(
            Modifier.offset(endX - 210.dp, endY - 210.dp).size(420.dp).alpha(glow)
                .background(Brush.radialGradient(listOf(p.accent.copy(alpha = 0.25f), Color(0xFFFF7A45).copy(alpha = 0.08f), Color.Transparent))),
        )
        FlintMark(
            size.dp,
            Modifier.offset(cx - (size / 2).dp, cy - (size / 2).dp).alpha(fade),
            spark = spark,
            sparkTurn = turn,
            embers = embers,
            streak = streak,
        )
        Column(Modifier.fillMaxWidth().offset(y = endY + 105.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.alpha(word).graphicsLayer { translationY = 8.dp.toPx() * (1f - seg(t, 50f, 59f)) }) {
                Label("Flint", size = 32, weight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(2.dp))
            Box(Modifier.alpha(by)) { Label("by Rob\u2019s Retro Room", size = 12, color = p.sub) }
        }
    }
}

/**
 * The screen while a game starts: the mark, "Starting" and the game's name, then a bar while the core and the game load.
 * When Hearth started the game, it opens on Hearth's own Starting picture, and Hearth's flame rises to become Flint's spark.
 */
@Composable
fun StartingScreen(
    title: String,
    message: String?,
    fromHearth: Boolean,
    showBar: Boolean,
) {
    val p = LocalPal.current
    val clock = remember { Animatable(if (fromHearth) 0f else 1f) }
    LaunchedEffect(fromHearth) {
        if (fromHearth) {
            delay(500)
            clock.animateTo(1f, tween(700, easing = LinearEasing))
        }
    }
    val h = clock.value
    Box(Modifier.fillMaxSize().background(p.bg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(64.dp)) {
                if (h < 1f) {
                    val go = FastOutSlowInEasing.transform(seg(h, 0.05f, 0.75f))
                    HearthMark(
                        64.dp,
                        archAlpha = 1f - seg(h, 0f, 0.5f),
                        archScale = lerp(1f, 0.88f, seg(h, 0f, 0.5f)),
                        flameAlpha = 1f - seg(h, 0.7f, 0.9f),
                        flameTo = go,
                        flameScale = lerp(1f, 0.35f, go),
                    )
                }
                FlintMark(
                    64.dp,
                    stoneAlpha = seg(h, 0.35f, 0.85f),
                    sparkAlpha = seg(h, 0.6f, 0.85f),
                    spark = if (h < 0.85f) lerp(0.4f, 1.25f, seg(h, 0.6f, 0.85f)) else lerp(1.25f, 1f, seg(h, 0.85f, 1f)),
                )
            }
            Label("Starting", size = 14, color = p.sub)
            Label(title, size = 24, weight = FontWeight.SemiBold, maxLines = 2)
            Box(Modifier.height(24.dp), contentAlignment = Alignment.Center) {
                if (showBar && h >= 1f) {
                    androidx.compose.material3.LinearProgressIndicator(
                        Modifier.width(160.dp).height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = p.accent,
                        trackColor = p.surface2,
                    )
                }
            }
            if (message != null && h >= 1f) Label(message, size = 13, color = p.sub)
        }
    }
}
