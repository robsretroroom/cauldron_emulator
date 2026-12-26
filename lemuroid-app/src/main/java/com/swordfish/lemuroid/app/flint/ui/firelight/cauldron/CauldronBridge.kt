package com.swordfish.lemuroid.app.flint.ui.firelight.cauldron

import com.swordfish.lemuroid.app.flint.ui.firelight.LocalFireBand
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.app.flint.ui.firelight.FireFocusKind
import com.swordfish.lemuroid.app.flint.ui.firelight.FireMode
import com.swordfish.lemuroid.app.flint.ui.firelight.FirePal
import com.swordfish.lemuroid.app.flint.ui.firelight.fireFocus
import com.swordfish.lemuroid.app.flint.ui.firelight.fireFocusFill
import com.swordfish.lemuroid.app.flint.ui.firelight.fireFocusShare
import com.swordfish.lemuroid.app.flint.ui.firelight.fireInk
import com.swordfish.lemuroid.app.flint.ui.firelight.fireMix
import com.swordfish.lemuroid.app.flint.ui.firelight.fireGlass
import com.swordfish.lemuroid.app.flint.ui.firelight.firePal
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSolid
import com.swordfish.lemuroid.app.flint.ui.Pal
import com.swordfish.lemuroid.app.flint.ui.LocalPal

/*
 * The bridge from Cauldron's own drawing parts to Firelight.
 *
 * Cauldron's screens are drawn by its own small kit: ui/Kit.kt (FocusBox, HButton, SettingRow, Switch, HintKey, HintBar). Those parts decide focus (focus requesters, onFocus,
 * long press, where focus goes) and that stays exactly as it is. Only what they draw moves to Firelight, through this
 * file:
 *
 *  1. Wrap the app's root once in [ProvideFire]: it gives every screen the Firelight palette ([LocalFire]) and type.
 *  2. In the app's own parts, replace the drawing (background, border, shadow, the focus ring) by [fireItem] and the
 *     text colours by [onItem] / [onItemSub]. Keep every focus and click modifier where it is, in the same order.
 *  3. Then move whole screens onto the layouts of Cauldron's kit, one at a time, as docs/FIRELIGHT-MOVE.md lists them.
 */

/** The Firelight palette for Cauldron's palette: its theme picks Dark, Light or AMOLED, and its accent tints the glow. */
fun Pal.fire(): FirePal = firePal(
    when {
        !dark -> FireMode.Light
        bg == Color.Black -> FireMode.Amoled
        else -> FireMode.Dark
    },
    accent,
)

/** The Firelight palette of Cauldron's current theme, outside a composition that provides it (over the game). */
fun fireOf(ctx: android.content.Context): FirePal = com.swordfish.lemuroid.app.flint.ui.currentPalette(ctx).fire()

/** The Firelight palette of the screen being drawn. */
val LocalFire = staticCompositionLocalOf { firePal(FireMode.Dark) }

/**
 * Cauldron's palette with Firelight's colours in it, so every part that still reads [LocalPal] (labels, icons, panels)
 * draws in Firelight's colours: background, text, the second line, edges and the accent. Surfaces are Firelight's solid.
 */
fun FirePal.asPal(): Pal = Pal(
    bg = bg,
    surface = solid,
    surface2 = androidx.compose.ui.graphics.lerp(solid, text, 0.08f),
    text = text,
    sub = sub,
    line = line,
    accent = accent,
    onAccent = onAccent,
    dark = isDark,
    btn = solid,
)

/** Firelight's animations: Cauldron's Animations switch and Android's "Remove animations" both turn them off. */
val LocalFireAnimate = staticCompositionLocalOf { true }

/** True inside an item drawn by [fireItem] while it has the focus: everything in it uses the dark text colours. */
val LocalItemFocused = staticCompositionLocalOf { false }

/** What items sit on in this part of the screen: glass over Cauldron's own screens, solid over a running game. */
val LocalItemSurface = staticCompositionLocalOf { FireSurface.Glass }

/**
 * Gives [content] the Firelight palette of [pal], Firelight's type (Fraunces for titles), bottom bars without a band
 * (the screens over a running game pass band = true) and [LocalPal] with Firelight's colours. [surface] is what items
 * sit on: [FireSurface.Solid] over a running game.
 */
@Composable
fun ProvideFire(pal: Pal = LocalPal.current, surface: FireSurface = FireSurface.Glass, content: @Composable () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val fire = pal.fire()
    val animate = com.swordfish.lemuroid.app.flint.FlintPrefs.animations(ctx) && systemAnimations(ctx)
    CompositionLocalProvider(
        LocalFire provides fire,
        LocalFireBand provides false,
        LocalPal provides fire.asPal(),
        LocalFireAnimate provides animate,
        LocalItemSurface provides surface,
    ) { CauldronFireType(content) }
}

/** False when Android's "Remove animations" is on. */
private fun systemAnimations(ctx: android.content.Context): Boolean =
    runCatching { android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }.getOrDefault(true)

/** What an item sits on when it is not focused. */
enum class FireSurface { Glass, Solid, None }

/**
 * Firelight's drawing of one focusable item, in place of the app's own background, border, shadow and ring: the focus
 * glow ([FireFocusKind.Grow] for tiles and cards, [FireFocusKind.Dense] for rows, keys, tabs and buttons), the cream
 * fill when [focused], and glass, solid or nothing otherwise. It draws only; it never takes or moves focus.
 */
@Composable
fun Modifier.fireItem(
    focused: Boolean,
    kind: FireFocusKind = FireFocusKind.Dense,
    radius: Dp = 12.dp,
    surface: FireSurface = FireSurface.Glass,
    animate: Boolean = LocalFireAnimate.current,
    /** The fill while not focused, in place of [surface]: the accent of a page's main button. */
    rest: Color? = null,
): Modifier {
    val pal = LocalFire.current
    val shape = RoundedCornerShape(radius)
    val under = when {
        rest != null -> Modifier.background(rest, shape)
        surface == FireSurface.Glass -> Modifier.fireGlass(pal, shape)
        surface == FireSurface.Solid -> Modifier.fireSolid(pal, shape)
        else -> Modifier
    }
    return this
        .fireFocus(focused, kind, radius, pal, animate)
        .clip(shape)
        .fireFocusFill(focused, pal, shape, animate, under)
}

/** The text colour on an item drawn by [fireItem], fading with its fill. */
@Composable
fun onItem(focused: Boolean): Color = LocalFire.current.let { fireInk(focused, it.onFocus, it.text, LocalFireAnimate.current) }

/** The colour of a second line on an item drawn by [fireItem], fading with its fill. */
@Composable
fun onItemSub(focused: Boolean): Color = LocalFire.current.let { fireInk(focused, it.onFocusSub, it.sub, LocalFireAnimate.current) }

/**
 * [LocalPal] for what is drawn inside a focusable item: while it is focused, its text, second line and accent turn to
 * Firelight's dark text colours (fading with the fill), so the app's labels and icons stay readable on the cream.
 */
@Composable
fun Pal.inside(focused: Boolean, onAccentFill: Boolean = false): Pal {
    val f = LocalFire.current
    val a = LocalFireAnimate.current
    val t = fireFocusShare(focused, a)
    if (t <= 0f && !onAccentFill) return this
    val baseText = if (onAccentFill) onAccent else text
    val baseSub = if (onAccentFill) onAccent else sub
    val baseAccent = if (onAccentFill) onAccent else accent
    return Pal(
        bg, surface, surface2,
        fireMix(baseText, f.onFocus, t),
        fireMix(baseSub, f.onFocusSub, t),
        line,
        fireMix(baseAccent, f.onFocusAccent, t),
        onAccent, dark, btn,
    )
}
