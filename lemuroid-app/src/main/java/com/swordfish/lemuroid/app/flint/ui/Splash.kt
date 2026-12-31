package com.swordfish.lemuroid.app.flint.ui

import com.swordfish.lemuroid.app.flint.ui.firelight.FireType
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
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
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.mutableStateOf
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
    // the board "Splash": the warm room, the pot 150 high and "Cauldron" in the serif (32) under it, 18 apart
    val f = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current
    Box(Modifier.fillMaxSize().alpha(fade).pointerInput(Unit) { detectTapGestures { onDone() } }, contentAlignment = Alignment.Center) {
        com.swordfish.lemuroid.app.flint.ui.firelight.FireBackdrop(f)
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            CauldronMark(150.dp, flame = flame, bubbles = listOf(Bubble(22f, 2f, (t - 0.3f) / 0.5f), Bubble(27f, 1.5f, (t - 0.45f) / 0.5f)))
            androidx.compose.foundation.text.BasicText(
                "Cauldron",
                Modifier.alpha(seg(t, 0f, 0.2f)),
                style = com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle(FireType.SPLASH_NAME, p.text),
                maxLines = 1,
            )
        }
    }
}

private const val SETUP_S = 5.2f

/**
 * Plays each time the setup is finished, in the kit's splash frame (FireSplashFrame: Hearth's 5.2 seconds, the logo 210 wide, the name
 * 32 in the serif, "by Rob's Retro Room" 12, the same glow and fade). Cauldron's own animation goes inside: the pot with
 * its full flame glides from where the Done step left it into the frame's logo place, three bubbles rise and pop, the
 * flame flares and the rim glows. Any button or a tap skips it.
 */
@Composable
fun SetupAnimation(onDone: () -> Unit) {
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
    val f = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val compact = LocalCompact.current
    val screenW = LocalScreenSize.current.width
    // where the Done step leaves the pot: the logo in the kit's setup panel (FireSetupFrame: 236 wide, the logo and the steps together
    // in the middle of its height), held upright at the top under the strip (FireSetupUpright); 4:3 has none there, so in the middle
    val spec = com.swordfish.lemuroid.app.flint.ui.firelight.FireSetupSpec
    val upright = upright()
    val screenH = LocalScreenSize.current.height
    val stepCount = SetupStep.shown(hearthSetsTheme(androidx.compose.ui.platform.LocalContext.current)).size
    val panelH = screenH - com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec.EDGE * 2
    val strip = maxOf(24.dp, with(density) { WindowInsets.displayCutout.union(WindowInsets.statusBars).getTop(density).toDp() })
    val startX: Dp = if (compact) screenW / 2 else com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec.EDGE + spec.PANEL_WIDTH / 2
    val startY: Dp =
        when {
            compact && upright -> strip + spec.TOP_UPRIGHT + spec.LOGO_UPRIGHT / 2
            compact -> 120.dp
            else -> com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec.EDGE + (panelH - (spec.LOGO + 16.dp + 22.dp * stepCount)) / 2 + spec.LOGO / 2
        }
    val startSize = if (!compact) spec.LOGO.value else if (upright) spec.LOGO_UPRIGHT.value else 96f
    val logo = com.swordfish.lemuroid.app.flint.ui.firelight.FireSplashSpec.LOGO
    // the middle of the frame's logo place, measured, so the glide ends exactly there
    var centre by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
    com.swordfish.lemuroid.app.flint.ui.firelight.FireSplashFrame(
        "Cauldron",
        f,
        t / SETUP_S * 100f,
        Modifier.pointerInput(Unit) { detectTapGestures { onDone() } },
    ) {
        val size = lerp(startSize, logo.value, glide)
        val c = centre
        val dx = if (c == null) 0.dp else (startX - with(density) { c.x.toDp() }) * (1f - glide)
        val dy = if (c == null) 0.dp else (startY - with(density) { c.y.toDp() }) * (1f - glide)
        Box(
            Modifier.fillMaxSize().onGloballyPositioned { centre = it.boundsInRoot().center },
            contentAlignment = Alignment.Center,
        ) {
            CauldronMark(
                size.dp,
                Modifier.offset(dx, dy).alpha(if (c == null) 0f else 1f),
                flame = 1f + pulse + flare,
                bubbles = if (t < 0.6f) emptyList() else bubbles,
                rimGlow = flare * 2f,
            )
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
    // Cauldron answers Hearth's launch with its bubbles as its pot lands; started from Cauldron, the launch already sounded
    LaunchedEffect(Unit) { if (fromHearth) Sounds.answer() }
    val f = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current
    Box(Modifier.fillMaxSize()) {
        com.swordfish.lemuroid.app.flint.ui.firelight.FireStarting(
            com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Cauldron,
            title,
            f,
            Modifier.fillMaxSize(),
            // the core and game give no share of their loading: the kit's line with a moving light and no fill level
            // (kit 16), a plain line without animations; never a made-up fill
            loading = showBar && ready,
            animate = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate.current,
            mark = {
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
            },
        )
        if (message != null && ready) {
            Label(message, Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp, start = 24.dp, end = 24.dp), size = FireType.SMALL, color = p.sub, maxLines = 2)
        }
    }
}
