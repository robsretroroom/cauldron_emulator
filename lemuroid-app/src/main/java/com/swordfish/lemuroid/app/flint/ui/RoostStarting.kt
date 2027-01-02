package com.swordfish.lemuroid.app.flint.ui

import android.os.SystemClock
import android.view.ViewTreeObserver
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.swordfish.lemuroid.app.flint.RoostStart
import com.swordfish.lemuroid.app.flint.ui.firelight.FireGameCardSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireStartingCard
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** How long the first picture of the screen waits for the cover and the artwork; the screen before it stays until then. */
private const val HOLD_MS = 300L

/** How long the card waits for the game's first picture once the game is there. */
private const val GAME_MS = 3000L

/** Roost hears of the card this long after it is there at the latest, when Android doesn't say that its change is over. */
internal const val ENTER_MS = 600L

/**
 * The Starting screen of a game started from Roost, in place of Hearth's picture and the pot: the kit's card, exactly where
 * Roost left it, in Hearth's colours and without a sound. Only the drawing waits a moment for the pictures, so the card doesn't
 * change after its first frame; the game's start never does. [onShown] is called once, when the card is really on the screen (its
 * second frame).
 */
@Composable
fun RoostStartingScreen(
    start: RoostStart,
    title: String,
    message: String? = null,
    onShown: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val own = LocalFire.current
    val pal = remember(start, own) { start.pal(own) }
    var pictures by remember(start) { mutableStateOf<RoostStart.Pictures?>(null) }
    LaunchedEffect(start) { pictures = withContext(Dispatchers.IO) { start.pictures(ctx.applicationContext, pal.isDark) } }
    DisposableEffect(start) {
        val from = SystemClock.uptimeMillis()
        var drawn = false
        val hold =
            ViewTreeObserver.OnPreDrawListener {
                val go = pictures != null || SystemClock.uptimeMillis() - from > HOLD_MS
                if (go && !drawn) {
                    drawn = true
                    // this frame is drawn now, the next one after the first callback
                    view.postOnAnimation { view.postOnAnimation { onShown() } }
                }
                go
            }
        view.viewTreeObserver.addOnPreDrawListener(hold)
        onDispose { view.viewTreeObserver.removeOnPreDrawListener(hold) }
    }
    var long by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(FireGameCardSpec.NOTE_MS)
        long = true
    }
    FireStartingCard(title, pictures?.cover, pictures?.glow, pal, Modifier.fillMaxSize(), note = message?.takeIf { long }, animate = LocalFireAnimate.current)
}

/**
 * The card on the game's own screen, over the game until it shows: only this one tells Roost that its own card may go. It does so once
 * the card is there and Android's change between the two windows is over ([entered] returns), [ENTER_MS] after the card at the
 * latest and always before the card fades. Nothing waits for it: neither the game nor the card.
 */
@Composable
fun RoostOverGame(
    start: RoostStart,
    title: String,
    message: String?,
    ready: Boolean,
    entered: suspend () -> Unit = {},
    gameShows: suspend () -> Unit,
) {
    val ctx = LocalContext.current.applicationContext
    var there by remember { mutableStateOf(false) }
    LaunchedEffect(there) {
        if (!there) return@LaunchedEffect
        withTimeoutOrNull(ENTER_MS) { entered() }
        RoostStart.tell(ctx)
    }
    FadeOverGame(ready, gameShows, beforeFade = { RoostStart.tell(ctx) }) { HearthScale { RoostStartingScreen(start, title, message) { there = true } } }
}

/**
 * [card] over the game: it stays until the game shows its first picture ([gameShows] returns), then fades away over it, at once
 * without animations. It takes no touches, and the game never waits for it. [beforeFade] runs right before the card goes.
 */
@Composable
fun FadeOverGame(
    ready: Boolean,
    gameShows: suspend () -> Unit,
    beforeFade: () -> Unit = {},
    card: @Composable () -> Unit,
) {
    val moves = LocalFireAnimate.current
    val alpha = remember { Animatable(1f) }
    var gone by remember { mutableStateOf(false) }
    LaunchedEffect(ready) {
        if (!ready) return@LaunchedEffect
        withTimeoutOrNull(GAME_MS) { gameShows() }
        beforeFade()
        if (moves) alpha.animateTo(0f, tween(FireGameCardSpec.FADE_MS))
        gone = true
    }
    if (!gone) Box(Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha.value }) { card() }
}
