package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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

/** Position of [t] between [a] and [b], from 0 to 1. */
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

private fun ease(x: Float) = FastOutSlowInEasing.transform(x.coerceIn(0f, 1f))

/** Seconds since this composable appeared, updated every frame. */
@Composable
private fun rememberSeconds(): Float {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { t = (it - start) / 1e9f }
        }
    }
    return t
}

/**
 * The splash when Cauldron opens: the short version of the setup animation, so both read as one.
 * The flame grows under the pot, two bubbles rise, then it fades into the library (1.15 s).
 */
@Composable
fun LaunchSplash(onDone: () -> Unit) {
    val p = LocalPal.current
    val t = rememberSeconds()
    LaunchedEffect(Unit) {
        // Cauldron's short splash sound, two bubbles, as the animation starts
        Sounds.opening()
        delay(1150)
        onDone()
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { Sounds.stopSplash() } }
    val flame = lerp(0.32f, 1f, ease(seg(t, 0f, 0.35f)))
    val fade = 1f - seg(t, 0.9f, 1.15f)
    // the board "Splash": the warm room, the pot 150 high and "Cauldron" in the serif (44) under it, 18 apart
    val f = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current
    Box(Modifier.fillMaxSize().alpha(fade).pointerInput(Unit) { detectTapGestures { onDone() } }, contentAlignment = Alignment.Center) {
        com.swordfish.lemuroid.app.flint.ui.firelight.FireBackdrop(f)
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            CauldronMark(150.dp, flame = flame, bubbles = listOf(Bubble(22f, 2f, (t - 0.3f) / 0.5f), Bubble(27f, 1.5f, (t - 0.45f) / 0.5f)))
            androidx.compose.foundation.text.BasicText(
                "Cauldron",
                Modifier.alpha(seg(t, 0f, 0.2f)),
                style = com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle(44.sp, p.text),
                maxLines = 1,
            )
        }
    }
}

private const val SETUP_S = 5.2f

/**
 * Plays once after the setup, on Hearth's 5.2 second timeline. It carries on from the Done step: the pot with its full flame
 * glides to the middle, three bubbles rise and pop, the flame flares and the rim glows, "Cauldron" comes in under it, and
 * everything fades into the library. Any button or a tap skips it.
 */
@Composable
fun SetupAnimation(onDone: () -> Unit) {
    val p = LocalPal.current
    val clock = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        clock.animateTo(SETUP_S, tween((SETUP_S * 1000).toInt(), easing = LinearEasing))
        onDone()
    }
    // Cauldron's splash sound, its bubbles and flare timed to the picture; skipping the splash stops it
    LaunchedEffect(Unit) { Sounds.setupSplash() }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { Sounds.stopSplash() } }
    val t = clock.value
    val glide = ease(seg(t, 0f, 0.6f))
    val starts = listOf(0.75f, 1.05f, 1.35f, 3.0f, 3.8f)
    val pulse = starts.take(3).sumOf { s -> (0.12f * (1f - kotlin.math.abs(t - (s + 0.45f)) / 0.25f).coerceAtLeast(0f)).toDouble() }.toFloat()
    val flare = 0.3f * (1f - kotlin.math.abs(t - 1.75f) / 0.4f).coerceAtLeast(0f)
    val bubbles =
        listOf(Bubble(20f, 2.2f, 0f), Bubble(28f, 1.8f, 0f), Bubble(24f, 1.5f, 0f), Bubble(21f, 1.6f, 0f), Bubble(27f, 1.4f, 0f))
            .mapIndexed { i, b -> b.copy(progress = (t - starts[i]) / 0.6f) }
    val fade = 1f - seg(t, 4.6f, 5.2f)
    val word = seg(t, 1.8f, 2.4f)
    BoxWithConstraints(Modifier.fillMaxSize().background(p.bg).pointerInput(Unit) { detectTapGestures { onDone() } }) {
        val compact = LocalCompact.current
        // where the Done step leaves the pot: the logo at the top of the setup's side card
        val startX: Dp = if (compact) maxWidth / 2 else setupPanelWidth() / 2
        val startY: Dp = if (compact) 120.dp else SETUP_MARK_Y
        val endX: Dp = maxWidth / 2
        val endY: Dp = maxHeight / 2 - 30.dp
        val startSize = if (compact) 96f else SETUP_MARK.value
        val size = lerp(startSize, 190f, glide)
        val cx = startX + (endX - startX) * glide
        val cy = startY + (endY - startY) * glide
        val glow = (0.25f + 0.1f * seg(t, 1.5f, 1.9f)) * glide * fade
        Box(
            Modifier.offset(cx - 260.dp, cy - 260.dp).size(520.dp).alpha(glow)
                .background(Brush.radialGradient(listOf(p.accent.copy(alpha = 0.9f), Color.Transparent))),
        )
        CauldronMark(
            size.dp,
            Modifier.offset(cx - (size / 2).dp, cy - (size / 2).dp).alpha(fade),
            flame = 1f + pulse + flare,
            bubbles = if (t < 0.6f) emptyList() else bubbles,
            rimGlow = flare * 2f,
        )
        Column(Modifier.fillMaxWidth().offset(y = endY + 113.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.alpha(word * fade).graphicsLayer { translationY = 8.dp.toPx() * (1f - word) }) {
                Label("Cauldron", size = 34, weight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(2.dp))
            Box(Modifier.alpha(seg(t, 2.2f, 2.8f) * 0.85f * fade)) { Label("by Rob\u2019s Retro Room", size = 13, color = p.sub) }
        }
    }
}

/** Width of the setup's side panel, where the pot sits during the setup. */
/** The setup's side card with the logo and the steps (the board "Setup, welcome": 200 wide, 16 from the edges). */
val SETUP_PANEL = 232.dp

/** Where the logo sits in that card: its size, and its middle from the top of the screen. */
val SETUP_MARK = 96.dp
val SETUP_MARK_Y = 16.dp + 44.dp + SETUP_MARK / 2

/**
 * The screen while a game starts: the kit's FireStarting, laid out exactly as Hearth's, with Cauldron's moving logo as its
 * mark. When Hearth started the game, it opens on Hearth's own Starting picture: the arch fades, Hearth's flame settles
 * low, the pot comes down over it and bubbles. The words never move, only the mark changes; then the loading line fills.
 * What the loading is busy with (a core being fetched) stands low on the screen, out of the kit's frame.
 */
@Composable
fun StartingScreen(
    title: String,
    message: String?,
    fromHearth: Boolean,
    showBar: Boolean,
) {
    val p = LocalPal.current
    val t = rememberSeconds()
    // without Hearth the pot is there from the start
    val h = if (fromHearth) t else t + 1.6f
    val k = ease(seg(h, 0.3f, 0.7f))
    val pot = ease(seg(h, 0.55f, 0.95f))
    val bubbles =
        if (h < 1.6f) {
            listOf(Bubble(20f, 2f, (h - 0.95f) / 0.55f), Bubble(27f, 1.6f, (h - 1.15f) / 0.55f), Bubble(24f, 1.3f, (h - 1.35f) / 0.55f))
        } else {
            loopBubbles(h)
        }
    val ready = h >= 2.0f
    // the core and game give no share of their loading, so the line fills steadily and slows down towards its end
    val progress = if (showBar && ready) 0.92f * (1f - kotlin.math.exp(-(h - 2.0f) / 2.5f)) else null
    // Cauldron answers Hearth's launch with its bubbles as its pot lands; started from Cauldron, the launch already sounded
    LaunchedEffect(Unit) { if (fromHearth) Sounds.answer() }
    val f = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current
    Box(Modifier.fillMaxSize()) {
        com.swordfish.lemuroid.app.flint.ui.firelight.FireStarting(
            com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Cauldron,
            title,
            f,
            Modifier.fillMaxSize(),
            progress = progress,
        ) {
            CauldronMark(
                64.dp,
                flame = lerp(1f / 0.6f, 1f, k),
                flameDy = lerp(0f, 4f, k),
                arch = 1f - seg(h, 0.35f, 0.75f),
                archScale = lerp(1f, 0.9f, seg(h, 0.35f, 0.75f)),
                potAlpha = pot,
                potDy = lerp(-14f, 0f, pot),
                bubbles = bubbles,
            )
        }
        if (message != null && ready) {
            Label(message, Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp, start = 24.dp, end = 24.dp), size = 13, color = p.sub, maxLines = 2)
        }
    }
}
