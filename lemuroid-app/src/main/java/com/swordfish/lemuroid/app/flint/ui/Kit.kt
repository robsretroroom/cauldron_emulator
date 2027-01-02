@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import com.swordfish.lemuroid.app.flint.ui.firelight.fireWorkRoom
import androidx.compose.foundation.gestures.detectTapGestures
import com.swordfish.lemuroid.app.flint.ui.firelight.fireText
import com.swordfish.lemuroid.app.flint.ui.firelight.fireInOrder
import com.swordfish.lemuroid.app.flint.ui.firelight.FireType
import com.swordfish.lemuroid.app.flint.ui.firelight.FireHintItem
import com.swordfish.lemuroid.app.flint.ui.firelight.FireHint
import com.swordfish.lemuroid.app.flint.ui.firelight.FireBottomBar
import com.swordfish.lemuroid.app.flint.ui.firelight.markAsIcon
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.HearthTheme
import com.swordfish.lemuroid.app.flint.InputBus
import com.swordfish.lemuroid.app.flint.LongPress
import com.swordfish.lemuroid.app.flint.Pad
import kotlinx.coroutines.delay
import com.swordfish.lemuroid.app.flint.ui.firelight.FireEmberDot
import com.swordfish.lemuroid.app.flint.ui.firelight.fireListFade
import com.swordfish.lemuroid.app.flint.ui.firelight.FireFocusKind
import com.swordfish.lemuroid.app.flint.ui.firelight.FireMode
import com.swordfish.lemuroid.app.flint.ui.firelight.firePal
import com.swordfish.lemuroid.app.flint.ui.firelight.isFlare
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.fireEdgeFade
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.layout.onSizeChanged
import com.swordfish.lemuroid.app.flint.ui.firelight.FireHintKey
import com.swordfish.lemuroid.app.flint.ui.firelight.FireStatus
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSwitch
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSettingWords
import com.swordfish.lemuroid.app.flint.ui.firelight.fireGlass
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSideFade
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSolid
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.FireSurface
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalItemFocused
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalItemSurface
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.fireItem
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.inside
import java.util.Date
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.modifier.modifierLocalProvider
import androidx.compose.ui.modifier.modifierLocalConsumer
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent

/** Hearth's palette, so Cauldron and Hearth look like one family. */
class Pal(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val text: Color,
    val sub: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
    val dark: Boolean,
    val btn: Color,
)

// the accent is saved by its position: a new one only ever goes at the end
val accentNames = listOf("Amber", "Mint", "Blue", "Violet", "Pink", "Red", "Orange", "Yellow", "Lime", "Cyan", "Grey", "Flare")
val accentColors =
    listOf(
        Color(0xFFFFB454), Color(0xFF7CE0C3), Color(0xFF6AA9FF), Color(0xFFA58BFF), Color(0xFFFF7EB6), Color(0xFFFF6B6B),
        Color(0xFFFFA24D), Color(0xFFF2D14B), Color(0xFFA6E05A), Color(0xFF4DD6E8), Color(0xFFC8CDD6),
        // Flare, the kit's FireFlare: the surfaces around it are grey
        Color(0xFFFF7A1F),
    )

/** The text on the accent: the kit's with Flare (near-black, white on Light), else [own]. */
private fun onAccentOf(accent: Color, dark: Boolean, own: Color): Color = if (isFlare(accent)) firePal(if (dark) FireMode.Dark else FireMode.Light, accent).onAccent else own

/**
 * A see-through layer for text in the theme's colours to sit on, over a game or a picture: near-black in the dark themes,
 * the theme's own background in Light, a little stronger there so dark text on it stays easy to read.
 */
fun Pal.veil(alpha: Float): Color = if (dark) Color(0xFF0A0B0E).copy(alpha = alpha) else bg.copy(alpha = (alpha + 0.08f).coerceAtMost(0.97f))

fun palette(
    theme: Int,
    accent: Int,
): Pal {
    val base = accentColors[accent.coerceIn(0, accentColors.size - 1)]
    val mode = if (theme == FlintPrefs.THEME_LIGHT) FireMode.Light else if (theme == FlintPrefs.THEME_AMOLED) FireMode.Amoled else FireMode.Dark
    // the accent as it is saved, darker on Light; every other colour is the kit's
    val own = com.swordfish.lemuroid.app.flint.ui.firelight.fireAccent(mode, base)
    return firePal(mode, own).let { Pal(if (mode == FireMode.Amoled) Color.Black else it.bg, it.solid, lerp(it.solid, it.text, 0.08f), it.text, it.sub, it.line, own, it.onAccent, it.isDark, it.solid) }
}

val LocalPal = staticCompositionLocalOf { palette(FlintPrefs.THEME_DARK, 0) }

/** True on narrow screens (a phone held upright). Layouts stack instead of sitting side by side. */
val LocalCompact = staticCompositionLocalOf { false }

/** An on-screen back button for touch use. Null when there is nothing to go back to. */
val LocalBack = staticCompositionLocalOf<(() -> Unit)?> { null }

/** Rows a little tighter: the results of the settings' search on a low screen, and the setup's steps held sideways. */
val LocalDenseRows = staticCompositionLocalOf { false }

/** Rows with 9 above and below their words, as the kit's: the setup on a phone, where a line takes two. */
val LocalAiryRows = staticCompositionLocalOf { false }

/**
 * Width divided by height of the covers on the screen at hand. The library provides its tab's shape: the system's own, or
 * the Favorites and Recent shape on those two tabs. Where one game's cover stands alone, [coverRatioOf] gives its system's.
 */
val LocalCoverRatio = staticCompositionLocalOf { 2f / 3f }

/** The cover shape of [game]'s system, as Hearth's platform box art shape. Read again after every settings change. */
@Composable
fun coverRatioOf(game: com.swordfish.lemuroid.lib.library.db.entity.Game): Float {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val v = SettingsVersion.value
    // read here, so a new answer from Hearth (its cover shapes, while Match Hearth is on) draws the covers again
    val hearth = com.swordfish.lemuroid.app.flint.HearthTheme.last(ctx)
    return remember(game.systemId, v, hearth) { ratioValue(com.swordfish.lemuroid.app.flint.FlintPrefs.gameCoverRatio(ctx, game.systemId)) }
}

fun ratioValue(r: String): Float {
    val w = r.substringBefore(':').toFloatOrNull() ?: 2f
    val h = r.substringAfter(':').toFloatOrNull() ?: 3f
    return if (h == 0f) 2f / 3f else w / h
}

/** Bumped when a setting that changes the look is saved, so the theme is read again. */
object ThemeVersion {
    var value by mutableIntStateOf(0)
}

/**
 * For everything that shows a saved setting and can change it. Compose draws a part of a page again only when something it has read itself
 * has changed, and a saved setting is nothing it knows of: a part that doesn't read one of these counts keeps showing the old value
 * until the page is opened anew (HD mode in the pause menu, rc29). Called first in such a part.
 */
internal fun readsSettings() {
    ThemeVersion.value
    SettingsVersion.value
    PadStyleVersion.value.intValue
    MenuVersion.value
}

/**
 * Hearth's own colors, as Hearth sent them when it started a game: background, text, secondary text, accent ("#AARRGGBB")
 * and "true"/"false" for dark. The surfaces are mixed from background and text the way Hearth's palettes are. Null if a value is missing.
 */
fun hearthPalette(v: List<String>): Pal? {
    if (v.size < 5) return null
    fun c(s: String) = runCatching { Color(android.graphics.Color.parseColor(s.trim())) }.getOrNull()
    val bg = c(v[0]) ?: return null
    val text = c(v[1]) ?: return null
    val sub = c(v[2]) ?: return null
    val accent = c(v[3]) ?: return null
    val dark = v[4].trim().equals("true", true)
    val s1 = lerp(bg, text, 0.06f)
    val s2 = lerp(bg, text, 0.12f)
    // text on the accent: dark brown or cream, whichever stands out more, as the kit decides it (FirePalette)
    val brown = Color(0xFF2A1208)
    val cream = Color(0xFFFFF3E6)
    val onAccent = if ((accent.luminance() + 0.05f) / (brown.luminance() + 0.05f) >= (cream.luminance() + 0.05f) / (accent.luminance() + 0.05f)) brown else cream
    return Pal(bg, s1, s2, text, sub, text.copy(alpha = 0.13f), accent, onAccentOf(accent, dark, onAccent), dark, s2)
}

/** Hearth's theme while Match Hearth is on (the last one received), else Cauldron's own. Every color is used as Hearth sends it. */
fun currentPalette(ctx: Context): Pal {
    val h = if (FlintPrefs.followHearth(ctx)) HearthTheme.last(ctx) else null
    if (h == null) return palette(FlintPrefs.themeNow(ctx), FlintPrefs.accent(ctx))
    fun c(name: String) = Color(h.color(name))
    return Pal(c("bg"), c("surface"), c("surface2"), c("text"), c("sub"), c("line"), c("accent"), c("onAccent"), h.dark, c("btn"))
}

/**
 * Cauldron's theme. With [hearth] set and the game started by Hearth, Hearth's colors are used instead of Cauldron's own,
 * so the starting screen looks like part of Hearth from the first frame to the game.
 */
@Composable
fun FlintTheme(
    hearth: Boolean = false,
    content: @Composable () -> Unit,
) {
    val ctx = LocalContext.current
    val version = ThemeVersion.value
    // always asked, also without Match Hearth: whether Hearth is there, its folder, and its volume for a game it starts
    HearthTheme.Follow(true)
    // "Follow system": read again when Android turns dark or light
    val night = androidx.compose.ui.platform.LocalConfiguration.current.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
    val pal =
        remember(version, hearth, HearthTheme.last(ctx), night) {
            (if (hearth && FlintPrefs.fromHearth(ctx)) hearthPalette(FlintPrefs.hearthColors(ctx)) else null) ?: currentPalette(ctx)
        }
    val scheme =
        if (pal.dark) {
            darkColorScheme(primary = pal.accent, onPrimary = pal.onAccent, background = pal.bg, surface = pal.surface, onSurface = pal.text, onBackground = pal.text)
        } else {
            lightColorScheme(primary = pal.accent, onPrimary = pal.onAccent, background = pal.bg, surface = pal.surface, onSurface = pal.text, onBackground = pal.text)
        }
    val ratio = remember(version) { ratioValue(FlintPrefs.coverRatio(ctx)) }
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalPal provides pal, LocalCoverRatio provides ratio) { content() }
    }
}

/** True while a controller is in use: built into the handheld, connected, or a button was just pressed. Phones without one stay touch-style. */
val LocalController = staticCompositionLocalOf { false }

/** The screen in layout units (the short side is about 467 on every device). */
val LocalScreenSize = staticCompositionLocalOf { androidx.compose.ui.unit.DpSize(640.dp, 467.dp) }

/** A side sheet or panel: the whole width on a screen held upright, else a share of it, never so narrow that its rows break. */
@Composable
fun sheetWidth(wanted: Dp, least: Dp): Dp {
    val s = LocalScreenSize.current
    return if (s.height > s.width) s.width else minOf(wanted, maxOf(least, s.width * 0.62f), s.width)
}

/** A screen held upright (taller than wide). Layouts made for a phone held upright use this, not [LocalCompact]: a narrow handheld held sideways is compact but not upright. */
@Composable
fun upright(): Boolean = LocalScreenSize.current.let { it.height > it.width * ScaleSpec.UPRIGHT_RATIO }

/** The setup's side card with the pot and the steps, with its margins: at most 45% of the screen. */
@Composable
fun setupPanelWidth(): Dp = minOf(SETUP_PANEL, LocalScreenSize.current.width * 0.45f)

/** Screens to simulate for testing (Settings, System): name and size in units. Index 0 is the real screen. */
val SIM_SCREENS: List<Pair<String, Pair<Float, Float>?>> =
    listOf(
        "Real screen" to null,
        "16:9 handheld, 830 x 467" to (830f to 467f),
        "4:3 handheld, 623 x 467" to (623f to 467f),
        "Retroid Classic, 536 x 467" to (536f to 467f),
        "Phone upright, 467 x 1012" to (467f to 1012f),
    )

/** Set by the game menu from its launch extras (it runs in its own process), so it follows the same simulation and controller setting. */
object ScaleOverride {
    var sim: Int? = null
    var controller: Int? = null
}

/**
 * Sizes and lays out the interface exactly as Hearth does (AppRoot), with the numbers from [ScaleSpec]: one layout unit
 * is a fixed share of the screen's short side, so the short side is about 467 units on every device and text and
 * buttons look the same size everywhere, in portrait and landscape. The phone's font size setting is not applied (font
 * scale 1). Narrower than [ScaleSpec.COMPACT_BELOW] units: the touch-style (compact) layout. Recalculated on rotation,
 * split screen and folding.
 *
 * With a simulated screen (Settings, System) the app is drawn in a box of exactly that many units, as large as fits.
 * The on-screen controls are not inside this, so their saved sizes stay as they are.
 */
/**
 * For the picture tests, off on a device: pictures decoded in software, without fading in, so the test can draw them; and
 * the screen in controller mode, as a handheld is once a button is pressed, so the focused item shows.
 */
object TestImages {
    @Volatile var software = false
    @Volatile var controller = false

    /** How often a finger on "A" has pressed the item with the focus. */
    @Volatile var presses = 0

    /** Every button with the glass look in a window, a tour's card or a tip: there must be none. */
    val glass: MutableSet<String> = java.util.Collections.synchronizedSet(LinkedHashSet())
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun HearthScale(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    if (TestImages.controller) {
        val im = androidx.compose.ui.platform.LocalInputModeManager.current
        LaunchedEffect(Unit) {
            // after the test has taken the window out of touch mode, before the screen's first item asks for the focus
            delay(30)
            runCatching { im.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard) }
        }
    }
    remember { com.swordfish.lemuroid.app.flint.ui.firelight.FireController.start(ctx) }
    SettingsVersion.value
    val sim = ScaleOverride.sim ?: FlintPrefs.simScreen(ctx)
    val mode = ScaleOverride.controller ?: FlintPrefs.controllerMode(ctx)
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val base = androidx.compose.ui.platform.LocalDensity.current
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        val simSize = SIM_SCREENS.getOrNull(sim)?.second
        val pxPerUnit: Float
        val unitsW: Float
        val unitsH: Float
        if (simSize == null) {
            val shortDp = minOf(widthPx, heightPx) / base.density
            val ratio = (shortDp / ScaleSpec.REF_SHORT_DP).coerceIn(ScaleSpec.RATIO_MIN, ScaleSpec.RATIO_MAX)
            pxPerUnit = base.density * ratio * ScaleSpec.FACTOR
            unitsW = widthPx / pxPerUnit
            unitsH = heightPx / pxPerUnit
        } else {
            // exactly the simulated units, drawn as large as the real screen allows
            unitsW = simSize.first
            unitsH = simSize.second
            pxPerUnit = minOf(widthPx / unitsW, heightPx / unitsH)
        }
        val controller =
            when (mode) {
                1 -> true
                2 -> false
                else -> com.swordfish.lemuroid.app.flint.ui.firelight.FireController.inUse
            }
        val inner =
            @Composable {
                CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(pxPerUnit, 1f),
                    LocalCompact provides (unitsW < ScaleSpec.COMPACT_BELOW),
                    LocalController provides controller,
                    // the kit's parts ask how wide the screen is: while one is simulated, as wide as its box
                    com.swordfish.lemuroid.app.flint.ui.firelight.LocalFireWidth provides (if (simSize == null) null else unitsW.dp),
                    LocalScreenSize provides androidx.compose.ui.unit.DpSize(unitsW.dp, unitsH.dp),
                ) { content() }
            }
        if (simSize == null) {
            inner()
        } else {
            Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                Box(Modifier.size(with(base) { (unitsW * pxPerUnit).toDp() }, with(base) { (unitsH * pxPerUnit).toDp() }).clipToBounds()) {
                    inner()
                    // a reminder that this is not the real screen
                    Box(Modifier.align(Alignment.TopEnd).padding(6.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xCC000000)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                        Text("Simulating " + SIM_SCREENS[sim].first, color = Color.White, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

private val tightStyle =
    TextStyle(
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
    )

/** One text in the plain font, as the kit writes it ([fireText]): the weight Medium, nothing between the letters. [size] from [FireType]. */
@Composable
fun Label(
    text: String,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.TextUnit = FireType.ROW,
    color: Color? = null,
    weight: FontWeight = FontWeight.Medium,
    maxLines: Int = 1,
    align: androidx.compose.ui.text.style.TextAlign? = null,
) {
    val style = fireText(size, color ?: LocalPal.current.text, weight)
    androidx.compose.foundation.text.BasicText(
        text,
        modifier,
        // whole paragraphs get the kit's air between their lines
        style = style.copy(textAlign = align ?: style.textAlign, lineHeight = if (maxLines > 2) size * 1.45f else style.lineHeight),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun SubLabel(
    text: String,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.TextUnit = FireType.BODY,
    maxLines: Int = 2,
    align: androidx.compose.ui.text.style.TextAlign? = null,
) = Label(text, modifier, size, LocalPal.current.sub, maxLines = maxLines, align = align)

/** A soft drop shadow that follows [shape]. Dark themes get a stronger one. */
@Composable
fun Modifier.lift(
    elevation: Dp,
    shape: Shape,
    tint: Color = Color.Black,
): Modifier {
    if (elevation <= 0.dp) return this
    val e = if (LocalPal.current.dark) elevation * 1.6f else elevation
    return this.shadow(e, shape, clip = false, ambientColor = tint, spotColor = tint)
}

/** The item that has the controller's focus right now, so a dialog can give the focus back to what opened it. */
object LastFocus {
    // a state, so a hint can follow it (X Change core); a finger that taps an item sets it too
    var focused: FocusRequester? by mutableStateOf(null)

    /** Where that item lies, for the small menu that opens beside it (X on a game). */
    internal var at: Pair<FocusRequester, androidx.compose.ui.layout.LayoutCoordinates>? = null

    /** The item's place in the window, null while it isn't known. */
    fun place(): androidx.compose.ui.geometry.Rect? = at?.takeIf { it.first === focused && it.second.isAttached }?.second?.let { androidx.compose.ui.geometry.Rect(it.positionInWindow(), androidx.compose.ui.geometry.Size(it.size.width.toFloat(), it.size.height.toFloat())) }
}

/** True for everything in a window. What gets the focus when a window opens is then what the hint "A" presses, also when a finger opened it. */
val LocalInWindow = staticCompositionLocalOf { false }

/**
 * For a window over a page that keeps its own state (the pause menu's lists, the question about a game that is still open): while it is
 * open nothing behind it counts as the item with the focus.
 */
@Composable
internal fun InWindow(content: @Composable () -> Unit) {
    androidx.compose.runtime.DisposableEffect(Unit) {
        val before = LastFocus.focused
        LastFocus.focused = null
        onDispose { LastFocus.focused = before }
    }
    CompositionLocalProvider(LocalInWindow provides true, LocalNoGlass provides true, content = content)
}

/** In a window, a tour's card or a tip no button has the glass look (the guide, "Dialogs"). */
internal val LocalNoGlass = staticCompositionLocalOf { false }

/**
 * The row of a settings page that gets the focus when the page opens: the one a search has found, or the one that was left for a page
 * inside it. [wanted]: its names, the best first, as a row can be missing right now. [last]: the row that had the focus last.
 */
object RowFocus {
    var wanted: List<String> = emptyList()

    /** What comes once the wanted row has the focus (or the page's first item, where that row isn't there after all). */
    var then: (() -> Unit)? = null

    /** Another page: nothing is waited for any more. */
    internal fun none() {
        wanted = emptyList()
        then = null
    }

    internal fun arrived() {
        val next = then
        then = null
        next?.invoke()
    }

    var last: String? = null
}

/** Gives [fr] the focus when it stands for the row that is wanted. */
@Composable
fun TakesRowFocus(
    name: String,
    fr: FocusRequester,
) {
    val at = RowFocus.wanted.indexOf(name)
    if (at < 0) return
    LaunchedEffect(name) {
        // the better names go first
        delay(90L + at * 150)
        if (name !in RowFocus.wanted) return@LaunchedEffect
        RowFocus.wanted = emptyList()
        // asked for again while nothing has taken it: the row may not have its place yet
        // (to its end, also when the row is drawn anew meanwhile)
        kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
            val before = LastFocus.focused
            var left = 6
            while (left-- > 0 && LastFocus.focused === before) {
                com.swordfish.lemuroid.app.flint.Sounds.quiet()
                runCatching { fr.requestFocus() }
                delay(60)
            }
            RowFocus.arrived()
        }
    }
}

/**
 * Cauldron's hints for a part of the kit that draws its own bottom bar (settings, setup): each key does what tapping it
 * does elsewhere in Cauldron; on a phone without a controller there are none, as [HintBar]. None either while a window shows its own
 * ([WindowBar]): the page's would stand dimmed under them, and its buttons do nothing then.
 */
@Composable
fun kitHints(hints: List<Pair<String, String>>): List<com.swordfish.lemuroid.app.flint.ui.firelight.FireHint> {
    return if (showHints() && LocalWindowHints.current?.now == null) fireHints(hints) else emptyList()
}

/**
 * The hints of the open window. They stand in place of the page's own, whose buttons do nothing then (the guide), bright over the dimmed
 * layer that covers the page and its bar ([WindowBar]). One for the
 * library and one for the pause menu; null where windows don't change the bar: in the setup, which has no hints, and in Hearth's question.
 */
class WindowHintsHolder {
    internal val open = androidx.compose.runtime.mutableStateListOf<Pair<Any, List<Pair<String, String>>>>()
    val now: List<Pair<String, String>>? get() = open.lastOrNull()?.second?.let { whileItWorks(it) }
}

val LocalWindowHints = staticCompositionLocalOf<WindowHintsHolder?> { null }

/** For every window with a choice. */
internal val SELECT_BACK = listOf("A" to "Select", "B" to "Back")

/** For a window whose only button is Close. */
internal val ONLY_CLOSE = listOf("A" to "Close")

/** Says what the bar shows while this window is open. Empty: no hint, where every button of the controller is the answer. */
@Composable
internal fun WindowHints(hints: List<Pair<String, String>>) {
    val holder = LocalWindowHints.current ?: return
    val token = remember { Any() }
    androidx.compose.runtime.DisposableEffect(holder, hints) {
        holder.open += token to hints
        onDispose { holder.open.removeAll { it.first === token } }
    }
}

/**
 * The hints of the open window at their place in the bar, over the dimmed layer, which covers the whole screen: bright, without a ground or a
 * band of their own. It comes after every window in the code. A finger beside a hint does nothing, as on the page's bar.
 */
@Composable
internal fun WindowBar() {
    val hints = LocalWindowHints.current?.now ?: return
    if (!showHints()) return
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        BarOfHints(hints, Modifier.pointerInput(Unit) { detectTapGestures { } }, window = true)
    }
}

/**
 * What [FocusBox] gives an item, as a modifier for a part of the kit that draws the item itself and takes the app's focus
 * handling (a settings card, the header's back button): the focus with its sound, A (and a tap, where the kit has none
 * of its own) with one sound, and the item remembered for a dialog to give the focus back to.
 */
@Composable
fun focusStop(
    onClick: () -> Unit,
    onFocused: (Boolean) -> Unit,
    focusRequester: FocusRequester? = null,
    sound: com.swordfish.lemuroid.app.flint.ui.firelight.FireSound? = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select,
): Modifier {
    val own = focusRequester ?: remember { FocusRequester() }
    val was = remember { booleanArrayOf(false) }
    val click by rememberUpdatedState(onClick)
    val focused by rememberUpdatedState(onFocused)
    return Modifier
        .focusRequester(own)
        .onFocusChanged {
            if (it.isFocused && !was[0]) com.swordfish.lemuroid.app.flint.Sounds.move()
            was[0] = it.isFocused
            if (it.isFocused) LastFocus.focused = own
            focused(it.isFocused)
        }
        // the picture tests only: Robolectric keeps Compose's touch mode, where clickable items take no focus
        .then(if (TestImages.controller) Modifier.focusable() else Modifier)
        .clickable(remember { MutableInteractionSource() }, null) {
            LastFocus.focused = own
            com.swordfish.lemuroid.app.flint.Sounds.tap(sound) { click() }
        }
}

/** The one building block for everything that can be focused with a controller. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun FocusBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(FireSpec.ROW_RADIUS),
    background: Color? = null,
    /** A thin line around the item while it doesn't have the focus. */
    outline: Color? = null,
    onFocus: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    elevate: Boolean = true,
    focusRequester: FocusRequester? = null,
    /** Firelight's focus: Grow for tiles, cards and covers, Dense (the default) for rows, keys, tabs and buttons. */
    kind: FireFocusKind = FireFocusKind.Dense,
    /** The corner of the focus ring; a pill ([RoundedCornerShape] 50) needs none. */
    radius: Dp? = null,
    /** Draws nothing itself: a part of the Firelight kit inside draws the item and its focus, reading [LocalItemFocused]. */
    plain: Boolean = false,
    /**
     * What a press sounds like when what it does has no sound of its own: Select (A goes up), Back for what cancels, leads
     * back or removes, null for none. A press whose action plays a sound (a game starts, a favourite, a message) plays only that.
     */
    sound: com.swordfish.lemuroid.app.flint.ui.firelight.FireSound? = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select,
    content: @Composable BoxScope.() -> Unit,
) {
    val p = LocalPal.current
    var focused by remember { mutableStateOf(false) }
    val focused0 = remember { booleanArrayOf(false) }
    val own = focusRequester ?: remember { FocusRequester() }
    // Firelight draws the item: glass (solid over a game) or nothing at rest, the accent for a main button, cream while focused
    val accentFill = background != null && background == p.accent
    val surface =
        when {
            background == null || background == Color.Transparent -> FireSurface.None
            else -> LocalItemSurface.current
        }
    // the app's surfaces become glass (solid over a game); another colour is the item's own rest fill (a quiet active tab)
    val ownRest = background != null && !accentFill && background != Color.Transparent && background != p.surface && background != p.surface2 && background != p.btn
    // as Hearth's rows: the focus has the row's corners, 16 (FireSpec.ROW_RADIUS), unless the item says otherwise
    val corner = radius ?: if (shape == RoundedCornerShape(50) || shape == CircleShape) 999.dp else if (shape == RoundedCornerShape(FireSpec.ROW_RADIUS)) FireSpec.ROW_RADIUS else 12.dp
    val longClick by rememberUpdatedState(onLongClick)
    SideEffect { if (focused) LongPress.current = longClick }
    // a growing item is scrolled into view with room for its glow (FireSpec.REACH) on every side
    val bring = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    var itemSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val airPx = with(androidx.compose.ui.platform.LocalDensity.current) { FireSpec.REACH.toPx() }
    val grows = kind == FireFocusKind.Grow
    // every focused item is scrolled in with air around it, as Hearth's lists do (LocalBringIntoViewSpec, 26 above and below):
    // a growing one with room for its glow (FireSpec.REACH) on every side, a row with room above and below, so the lowest
    // row of a panel never ends at the panel's edge
    val rowAirPx = with(androidx.compose.ui.platform.LocalDensity.current) { FireSpec.LIST_AIR.toPx() }
    // the scrolling panel the item lies in (Modifier.panelScroll), and where the item is
    var panel by remember { mutableStateOf<PanelScroll?>(null) }
    var itemAt by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    LaunchedEffect(focused) {
        if (focused && itemSize.width > 0) {
            delay(16)
            // when the item and everything above it fit in the panel, the panel goes right back to its top, so the group
            // title above the first row is never left scrolled away
            val pn = panel
            val view = pn?.coords
            val at = itemAt
            if (pn != null && view != null && at != null && view.isAttached && at.isAttached) {
                val top = runCatching { view.localPositionOf(at, androidx.compose.ui.geometry.Offset.Zero).y }.getOrNull()
                if (top != null && top + pn.state.value + itemSize.height + rowAirPx <= view.size.height) {
                    runCatching { pn.state.animateScrollTo(0) }
                    return@LaunchedEffect
                }
            }
            val r =
                if (grows) {
                    androidx.compose.ui.geometry.Rect(-airPx, -airPx, itemSize.width + airPx, itemSize.height + airPx)
                } else {
                    androidx.compose.ui.geometry.Rect(0f, -rowAirPx, itemSize.width.toFloat(), itemSize.height + rowAirPx)
                }
            runCatching { bring.bringIntoView(r) }
        }
    }
    Box(
        modifier
            .bringIntoViewRequester(bring).onSizeChanged { itemSize = it }
            .onGloballyPositioned { itemAt = it; if (LastFocus.focused === own) LastFocus.at = own to it }
            .modifierLocalConsumer { panel = ModifierLocalPanel.current }
            .then(if (plain) Modifier else Modifier.fireItem(focused, kind, corner, surface, rest = if (accentFill) p.accent else if (ownRest) background else null))
            .then(if (outline != null && !focused) Modifier.border(1.dp, outline, shape) else Modifier)
            .focusRequester(own)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused && !focused0[0]) com.swordfish.lemuroid.app.flint.Sounds.move()
                focused0[0] = it.isFocused
                if (it.isFocused) {
                    LongPress.current = longClick
                    LastFocus.focused = own
                    itemAt?.let { at -> LastFocus.at = own to at }
                    onFocus?.invoke()
                }
            }
            // the picture tests only: Robolectric keeps Compose's touch mode, where clickable items take no focus
            .then(if (TestImages.controller) Modifier.focusable() else Modifier)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    // a finger does not move the focus: what it pressed is what a dialog gives the focus back to
                    LastFocus.focused = own
                    // one press, one sound (Hearth's Sounds.tap): what the action says most (a window opening, a game
                    // starting, a favourite), else this item's own; A goes up also when it closes a window
                    com.swordfish.lemuroid.app.flint.Sounds.tap(sound) { onClick() }
                },
                onLongClick = onLongClick?.let { lc -> { LastFocus.focused = own; itemAt?.let { at -> LastFocus.at = own to at }; lc() } },
            ),
    ) {
        CompositionLocalProvider(LocalPal provides p.inside(focused, accentFill), LocalItemFocused provides focused) { content() }
    }
}

/**
 * Normal: glass. Primary: a dialog's main action. Page: a page's main action (Play). Both in the accent, and cream only with the focus.
 * Quiet: every button beside the main one in a window, and a Close that stands alone (the kit's FireButtonStyle.Quiet).
 */
enum class BtnKind { Normal, Primary, Danger, Page, Quiet }

/** The one button of the app. Always a full pill: with only an icon it is a circle. */
@Composable
fun HButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    label: String? = null,
    kind: BtnKind = BtnKind.Normal,
    /** An app's own logo in place of [icon] (Hearth's for "Use Hearth's folders"), in the colour of the button's text. */
    mark: com.swordfish.lemuroid.app.flint.ui.firelight.FireApp? = null,
    size: Dp = 40.dp,
    enabled: Boolean = true,
    focusRequester: FocusRequester? = null,
    onFocus: (() -> Unit)? = null,
    /** Back for a button that cancels or leads back (Cancel, Close, Not now, Later). */
    sound: com.swordfish.lemuroid.app.flint.ui.firelight.FireSound? = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select,
) {
    val p = LocalPal.current
    // Firelight: the accent only for a main action; deleting keeps the normal look (red is only for switching off)
    val main = kind == BtnKind.Primary || kind == BtnKind.Page
    if (TestImages.controller && LocalNoGlass.current && kind == BtnKind.Normal) SideEffect { TestImages.glass += label ?: "a round button" }
    val f = LocalFire.current
    val quiet = kind == BtnKind.Quiet
    val fill = if (main) p.accent else if (quiet) f.text.copy(alpha = 0.08f) else p.btn
    val iconOnly = label == null
    val sizeMod = if (iconOnly) Modifier.size(size) else Modifier.heightIn(min = size)
    FocusBox(
        if (enabled) onClick else ({}),
        modifier.then(sizeMod).then(if (enabled) Modifier else Modifier.alpha(0.4f)),
        RoundedCornerShape(50),
        background = fill,
        outline = if (quiet) f.line else null,
        focusRequester = focusRequester,
        onFocus = onFocus,
        sound = sound,
    ) {
        // the boards: Delete and Save filled with the accent, the text on it as the kit picks it (dark brown on the orange).
        // Focused, the button is cream with the focus colours like every other.
        val focused = LocalItemFocused.current
        val fg = if (main && !focused) p.onAccent else LocalPal.current.text
        Row(
            Modifier.align(Alignment.Center).padding(horizontal = if (iconOnly) 0.dp else 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (mark != null) {
                com.swordfish.lemuroid.app.flint.ui.firelight.FireMark(mark, LocalFire.current.markAsIcon(fg), 22.dp, label = null)
            } else if (icon != null) {
                Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(20.dp))
            }
            if (label != null) Label(label, size = FireType.BODY, color = fg, weight = if (main) FontWeight.SemiBold else FontWeight.Medium)
        }
    }
}

/**
 * Told which setting has the focus, so a page with "About this setting" can say what it does: the row's description, or
 * [fallback] for a row without one.
 */
class AboutSink(val fallback: (String) -> String?, val onAbout: (String, String) -> Unit) {
    companion object {
        /** For the test that every text fits: told every text a page has for its panel, also without the focus. Null on a device. */
        @Volatile var watch: ((AboutSink, String, String) -> Unit)? = null

        /** For the test that every line under a name fits beside the panel: told each one that is cut. Null on a device. */
        @Volatile var cut: ((String, String) -> Unit)? = null
    }
}

val LocalAbout = staticCompositionLocalOf<AboutSink?> { null }

/**
 * What a row stands for is being downloaded, drawn as in every Firelight app (the kit's FireDownloading): [name], under it
 * [text], at the right the percentage and under both the bar. [progress] 0 to 1, or null while the size is not known.
 */
class RowDownload(val progress: Float?, val name: String, val text: String)

@Composable
fun SettingRow(
    title: String,
    sub: String? = null,
    value: String? = null,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    /** The line under the name beside "About this setting", where it has one line of room; without it [sub]. */
    line: String? = null,
    /** What "About this setting" says; without it [sub]. */
    more: String? = null,
    /** The title of "About this setting"; without it [title]. */
    panelTitle: String = title,
    /** The row opens a choice: "\u203A" stands after its value, as the kit draws it. */
    opens: Boolean = false,
    focusRequester: FocusRequester? = null,
    onFocus: (() -> Unit)? = null,
    /** Holding the row, or A on it. */
    onLongClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    /** An app's own logo in place of [icon] (Hearth's for "Connect Hearth"), in the icon's colour. */
    mark: com.swordfish.lemuroid.app.flint.ui.firelight.FireApp? = null,
    /** Kept for older calls; rows no longer stack, the value always stands on the right. */
    wide: Boolean = false,
    /** An extra line under the description, such as the fastest-core hint. */
    below: (@Composable () -> Unit)? = null,
    /** An ember before the title, for the rows of a choice: lit on the current one, a coal on the others. Null where nothing is chosen. */
    ember: Boolean? = null,
    /** A lit ember right before [value]: something entered that is in use now (a key that is set), as Hearth's. */
    lit: Boolean = false,
    /** What a press sounds like when the action has none of its own (Back for Close or Hide). */
    sound: com.swordfish.lemuroid.app.flint.ui.firelight.FireSound? = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select,
    /** Can't be changed here ([SetInHearthRow]): as the kit's locked rows at 60 % with a small lock, and at full strength with the focus. */
    locked: Boolean = false,
    /** While it downloads: takes the place of the row's words, its value and what stands behind them. */
    download: RowDownload? = null,
    onClick: () -> Unit,
) {
    val p = LocalPal.current
    val about = LocalAbout.current
    // beside an About panel, which has it in full, the line is one line; an empty one is none
    val subLines = if (about != null) 1 else 2
    val shownSub = (if (about != null) line ?: sub else sub)?.takeIf { it.isNotBlank() }
    val said = more ?: sub ?: about?.fallback?.invoke(title) ?: ""
    val own = focusRequester ?: remember { FocusRequester() }
    TakesRowFocus(title, own)
    val focusAll: () -> Unit = {
        RowFocus.last = title
        onFocus?.invoke()
        about?.onAbout?.invoke(panelTitle, said)
    }
    if (about != null) AboutSink.watch?.invoke(about, panelTitle, said)
    // Hearth's plain list row: nothing at rest, the cream of focus; the value on the right, in the quiet colour
    FocusBox({ RowFocus.last = title; onClick() }, modifier.fillMaxWidth().heightIn(min = if (shownSub == null && download == null) 44.dp else if (LocalDenseRows.current) 48.dp else 52.dp), background = null, elevate = false, focusRequester = own, onFocus = focusAll, onLongClick = onLongClick, sound = sound) {
        val p = LocalPal.current
        val f = LocalFire.current
        val on = LocalItemFocused.current
        Row(Modifier.align(Alignment.CenterStart).fillMaxWidth().alpha(if (locked && !on) FireSpec.LOCKED_ALPHA else 1f).padding(horizontal = 14.dp, vertical = if (LocalDenseRows.current) 4.dp else if (LocalAiryRows.current) 9.dp else 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (ember != null) FireEmberDot(ember, f)
            // as in the other apps: the colour of the row's words, the accent only with the focus
            val iconInk = com.swordfish.lemuroid.app.flint.ui.firelight.fireInk(on, f.onFocusAccent, f.text, com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate.current)
            if (mark != null) {
                com.swordfish.lemuroid.app.flint.ui.firelight.FireMark(mark, f.markAsIcon(iconInk), 20.dp, label = null)
            } else if (icon != null) {
                Icon(icon, null, tint = iconInk, modifier = Modifier.size(20.dp))
            }
            if (download != null) {
                com.swordfish.lemuroid.app.flint.ui.firelight.FireDownloading(download.progress, f, on, Modifier.weight(1f), com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate.current) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Label(download.name, size = FireType.ROW, weight = FontWeight.SemiBold, maxLines = 2)
                        SubLabel(download.text, size = FireType.SMALL, maxLines = 1)
                    }
                }
            } else {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Label(title, size = FireType.ROW, weight = FontWeight.SemiBold, maxLines = 2)
                    if (shownSub != null) RowLine(title, shownSub, subLines, beside = about != null)
                    if (below != null) below()
                }
                if (lit) com.swordfish.lemuroid.app.flint.ui.firelight.FireEmberDot(true, f)
                if (value != null) Label(value, Modifier.widthIn(max = 220.dp), FireType.BODY, p.sub, FontWeight.Medium)
                if (trailing != null) trailing()
                if (opens) Label("\u203A", size = FireType.ARROW, color = p.sub)
                // the kit's small lock: Hearth sets this row, the line or the value says so in words
                if (locked) com.swordfish.lemuroid.app.flint.ui.firelight.FireIcon(com.swordfish.lemuroid.app.flint.ui.firelight.FireIcons.lock, p.sub, size = 18.dp)
            }
        }
    }
}

/** The line under a row's name. */
@Composable
private fun RowLine(
    title: String,
    text: String,
    lines: Int,
    beside: Boolean,
) {
    val p = LocalPal.current
    androidx.compose.foundation.text.BasicText(
        text,
        style = fireText(FireType.SMALL, p.sub, FontWeight.Medium),
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { if (beside && it.hasVisualOverflow) AboutSink.cut?.invoke(title, text) },
    )
}

/**
 * Opens a pick list (Hearth's pick dialog). Provided by the library (its dialogs) and by the pause menu (its own); without
 * one, a row with a value moves on to the next value instead.
 */
/** Opens a choice ([com.swordfish.lemuroid.app.flint.Dlg.Pick]) or Hearth's slider dialog ([com.swordfish.lemuroid.app.flint.Dlg.Slider]). */
val LocalPicker = staticCompositionLocalOf<((com.swordfish.lemuroid.app.flint.Dlg) -> Unit)?> { null }

@Composable
fun Switch(checked: Boolean) {
    // on or off in words too, for a screen reader
    FireSwitch(checked, LocalFire.current, Modifier.semantics { stateDescription = if (checked) "On" else "Off" }, onFocusFill = LocalItemFocused.current)
}

@Composable
fun ToggleRow(
    title: String,
    sub: String? = null,
    checked: Boolean,
    focusRequester: FocusRequester? = null,
    /** As [SettingRow]'s: the line beside "About this setting", and what the panel says. */
    line: String? = null,
    more: String? = null,
    onChange: (Boolean) -> Unit,
) = SettingRow(title, sub, line = line, more = more, focusRequester = focusRequester, trailing = { Switch(checked) }) { onChange(!checked) }

/**
 * The locked row that has the focus, if one has. The guide ("Screen layout", 3): a hint is only there while its button does
 * something, so A leaves the bar then ([whileItWorks]) and is back on the next row.
 */
private object LockedFocus {
    private var row by mutableStateOf<Any?>(null)
    val on get() = row != null

    fun set(
        who: Any,
        focused: Boolean,
    ) {
        if (focused) row = who else if (row === who) row = null
    }
}

/** A page's hints without A while the focus is on a locked row, where A does nothing. */
fun whileItWorks(hints: List<Pair<String, String>>): List<Pair<String, String>> = if (LockedFocus.on) hints.filter { it.first != "A" } else hints

/** The keys that press an item: on a locked row they do nothing. */
private val pressKeys =
    setOf(
        androidx.compose.ui.input.key.Key.DirectionCenter,
        androidx.compose.ui.input.key.Key.Enter,
        androidx.compose.ui.input.key.Key.NumPadEnter,
        androidx.compose.ui.input.key.Key.Spacebar,
    )

/** For a row that is only read (a BIOS file): still a focus stop, but A does nothing on it and leaves the bar ([whileItWorks]). */
@Composable
fun Modifier.onlyRead(): Modifier {
    val me = remember { Any() }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { LockedFocus.set(me, false) } }
    return this.onFocusChanged { LockedFocus.set(me, it.hasFocus) }.onPreviewKeyEvent { it.key in pressKeys }
}

/** What a tap on a row that Hearth sets says; A does nothing there. */
internal const val HEARTH_SETS = "Hearth sets this. See Settings, Hearth"

/**
 * A setting that Hearth decides right now (the guide, "Every row of a list is a focus stop"): greyed until it has the focus, with
 * a small lock, "Set in Hearth", still a focus stop, and A does nothing. [why] is for "About this setting": why it can't be changed here, and where it can. A finger's
 * tap may say it in a message ([onTap]). Drawn as Cauldron's other rows, with the kit's strength for a locked one.
 */
@Composable
fun SetInHearthRow(
    title: String,
    value: String?,
    why: String,
    /** A shorter [value] for beside an About panel, where "Set in Hearth" stands behind it. */
    short: String? = value,
    /** The setting's usual line, which stays beside an About panel; there the value says who sets it. */
    line: String? = null,
    focusRequester: FocusRequester? = null,
    onTap: (() -> Unit)? = null,
) {
    val about = LocalAbout.current != null
    val me = remember { Any() }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { LockedFocus.set(me, false) } }
    SettingRow(
        title,
        // beside an About panel the panel says why, and the value says "Set in Hearth"; the line stays the setting's own
        if (about) why else "Set in Hearth",
        if (about) listOfNotNull(short, "Set in Hearth").joinToString(" \u00B7 ") else value,
        Modifier.onFocusChanged { LockedFocus.set(me, it.hasFocus) }.onPreviewKeyEvent { it.key in pressKeys },
        line = line.orEmpty(),
        focusRequester = focusRequester,
        // a tap that says nothing makes no sound either
        sound = if (onTap == null) null else com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select,
        locked = true,
        onClick = { onTap?.invoke() },
    )
}

/** A row of short choices side by side in one glass pill, as Hearth's: every word is a focus stop of its own, A takes it. What doesn't fit scrolls. */
@Composable
fun Segmented(
    options: List<String>,
    index: Int,
    modifier: Modifier = Modifier,
    /** Goes to the choice in use. */
    focusRequester: FocusRequester? = null,
    onChange: (Int) -> Unit,
) {
    val f = LocalFire.current
    val scroll = rememberScrollState()
    var at by remember { mutableStateOf<Int?>(null) }
    val moves = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate.current
    val to = at ?: index
    LaunchedEffect(to, scroll.maxValue) {
        if (scroll.maxValue in 1 until Int.MAX_VALUE && options.size > 1) {
            val x = scroll.maxValue * to / (options.size - 1)
            if (moves) scroll.animateScrollTo(x) else scroll.scrollTo(x)
        }
    }
    val soft = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.toPx() }
    Row(
        modifier.clip(CircleShape).fireGlass(f, CircleShape)
            .fireSideFade({ (scroll.value / soft).coerceIn(0f, 1f) }, { ((scroll.maxValue - scroll.value) / soft).coerceIn(0f, 1f) })
            .horizontalScroll(scroll).padding(3.dp),
    ) {
        options.forEachIndexed { i, o ->
            FocusBox(
                { onChange(i) },
                Modifier.onFocusChanged { if (it.hasFocus) at = i else if (at == i) at = null }.heightIn(min = 40.dp),
                RoundedCornerShape(50),
                background = if (i == index) f.text.copy(alpha = 0.14f) else null,
                focusRequester = if (i == index) focusRequester else null,
            ) {
                Label(o, Modifier.align(Alignment.Center).padding(horizontal = 16.dp, vertical = 9.dp), FireType.BODY, weight = if (i == index) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

/**
 * The heading over the accent colours (the guide, "Colours, type and logos"): it names the one with the focus, else the
 * chosen one, and for Flare what else it does. While Hearth sets the colour it says that, whichever has the focus.
 */
fun accentHeading(
    focused: Int?,
    chosen: Int,
    setInHearth: Boolean = false,
): String {
    val name = accentNames.getOrNull(focused ?: chosen)
    return "Accent colour  \u00B7  " +
        when {
            setInHearth || name == null -> "Set in Hearth"
            name == "Flare" -> "Flare, with grey surfaces"
            else -> name
        }
}

/** Hearth's accent by its name, or -1 for one Cauldron doesn't know. */
fun accentNamed(name: String?): Int = accentNames.indexOfFirst { it.equals(name, true) }

/**
 * The accent colours with their heading, the same in Settings and in the setup: round swatches, six to a row, a check mark on
 * the one in use. [setInHearth]: Hearth sets the colour. Then they are locked as every locked row: at 60 %, the one with the
 * focus at full strength, A does nothing and leaves the hints; a finger's tap may say why ([onTap]).
 */
@Composable
fun AccentColours(
    chosen: Int,
    modifier: Modifier = Modifier,
    setInHearth: Boolean = false,
    onTap: () -> Unit = {},
    onFocus: () -> Unit = {},
    heading: @Composable (String) -> Unit = { GroupTitle(it, lock = setInHearth) },
    onChoose: (Int) -> Unit,
) {
    var at by remember { mutableStateOf<Int?>(null) }
    val me = remember { List(accentColors.size) { Any() } }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { me.forEach { LockedFocus.set(it, false) } } }
    heading(accentHeading(at, chosen, setInHearth))
    accentColors.chunked(6).forEachIndexed { r, row ->
        Row(modifier.padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEachIndexed { c, color ->
                val i = r * 6 + c
                val own = remember { FocusRequester() }
                if (i == chosen.coerceAtLeast(0)) TakesRowFocus("Accent colour", own)
                FocusBox(
                    { if (setInHearth) onTap() else onChoose(i) },
                    Modifier
                        .onFocusChanged {
                            if (it.hasFocus) at = i else if (at == i) at = null
                            LockedFocus.set(me[i], setInHearth && it.hasFocus)
                        }
                        .then(if (setInHearth) Modifier.onPreviewKeyEvent { it.key in pressKeys } else Modifier),
                    CircleShape,
                    onFocus = {
                        RowFocus.last = "Accent colour"
                        onFocus()
                    },
                    focusRequester = own,
                ) {
                    Box(
                        // a circle has no words: a screen reader says its colour, and whether it is the one in use
                        Modifier.semantics {
                            contentDescription = accentNames[i]
                            selected = chosen == i
                        }.alpha(if (setInHearth && !LocalItemFocused.current) FireSpec.LOCKED_ALPHA else 1f).padding(7.dp).size(38.dp).clip(CircleShape).background(color),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (chosen == i) {
                            com.swordfish.lemuroid.app.flint.ui.firelight.FireIcon(com.swordfish.lemuroid.app.flint.ui.firelight.FireIcons.check, LocalPal.current.onAccent, Modifier, 20.dp, stroke = 3f)
                        }
                    }
                }
            }
        }
    }
}

/** The themes in their order (the guide: Light, Dark, AMOLED, Follow system); saved by number, so the order is only for the eye. */
val themeChoices =
    listOf(
        FlintPrefs.THEME_LIGHT to "Light",
        FlintPrefs.THEME_DARK to "Dark",
        FlintPrefs.THEME_AMOLED to "AMOLED",
        FlintPrefs.THEME_SYSTEM to "Follow system",
    )

/** The narrowest screens with "About this setting" (3:2): a row has less room beside it there, so some lines are shorter. */
@Composable
internal fun onThreeTwo() = LocalScreenSize.current.width < 760.dp

/** Match Hearth: the colors. Shown on the Hearth page and in the setup. */
@Composable
fun MatchHearthRow(
    focusRequester: FocusRequester? = null,
    changed: () -> Unit,
) {
    readsSettings()
    val ctx = LocalContext.current
    ThemeVersion.value // read here: the parameters stay the same when the switch changes
    val on = FlintPrefs.followHearth(ctx)
    val missing = on && HearthTheme.answer == HearthTheme.Answer.MISSING
    val sub = if (missing) HEARTH_MISSING else com.swordfish.lemuroid.app.flint.ui.firelight.FireHearthWords.matchSub()
    ToggleRow(com.swordfish.lemuroid.app.flint.ui.firelight.FireHearthWords.MATCH, sub, on, focusRequester, line = if (!missing && onThreeTwo()) "Theme, colour and sound volume" else sub) {
        FlintPrefs.setFollowHearth(ctx, it)
        // the player's own press: a backup restored in the setup leaves it as it is
        FlintPrefs.setMatchByHand(ctx, true)
        // the sound volume follows Hearth's only while this is on
        com.swordfish.lemuroid.app.flint.Sounds.reload(ctx)
        if (it) HearthTheme.refresh(ctx)
        ThemeVersion.value++
        changed()
    }
}

/** The confirm button from Hearth. Shown on the Hearth page and in the setup. */
@Composable
fun HearthButtonsRow(
    focusRequester: FocusRequester? = null,
    changed: () -> Unit,
) {
    readsSettings()
    val ctx = LocalContext.current
    ThemeVersion.value
    val on = FlintPrefs.hearthButtons(ctx)
    ToggleRow(com.swordfish.lemuroid.app.flint.ui.firelight.FireHearthWords.LAYOUT, if (on && HearthTheme.answer == HearthTheme.Answer.MISSING) HEARTH_MISSING else com.swordfish.lemuroid.app.flint.ui.firelight.FireHearthWords.LAYOUT_SUB, on, focusRequester) {
        FlintPrefs.setHearthButtons(ctx, it)
        FlintPrefs.markLayoutByHand(ctx)
        if (it) HearthTheme.refresh(ctx)
        ThemeVersion.value++
        changed()
    }
}

private const val HEARTH_MISSING = "Hearth not found. It needs Hearth 0.2.0 or newer"

/** Hearth decides the theme right now. False when it doesn't answer, so the choices here open up again. */
fun hearthSetsTheme(ctx: Context) = FlintPrefs.followHearth(ctx) && HearthTheme.answer != HearthTheme.Answer.MISSING

/** Hearth decides the confirm button right now. */
fun hearthSetsButtons(ctx: Context) = FlintPrefs.hearthButtons(ctx) && HearthTheme.answer != HearthTheme.Answer.MISSING && HearthTheme.last(ctx)?.right != null

/** A theme or accent was chosen here: Match Hearth goes off, in case it was still on without an answer. */
fun choseOwnTheme(ctx: Context) {
    FlintPrefs.setFollowHearth(ctx, false)
    com.swordfish.lemuroid.app.flint.Sounds.reload(ctx)
    ThemeVersion.value++
}

/** The confirm button was chosen here: the right one ([right]) or the bottom one. */
fun chooseConfirm(
    ctx: Context,
    right: Boolean,
) {
    FlintPrefs.setNintendoLayout(ctx, right)
    FlintPrefs.markConfirmByHand(ctx)
    // on without an answer: the choice here wins. With an answer that has no button in it, the switch can stay on
    if (HearthTheme.answer != HearthTheme.Answer.FOUND || HearthTheme.last(ctx)?.right != null) FlintPrefs.setHearthButtons(ctx, false)
    ThemeVersion.value++
}

/** The choices of "Button layout", named as in every Firelight app, always with the printed letter. */
val BUTTON_LAYOUTS = listOf("A confirms", "B confirms")

/** What "Button layout" says about its choices, as in every Firelight app. */
const val BUTTON_LAYOUT_ABOUT = "Which button confirms in Cauldron's menus; the other one goes back"

private fun layoutIndex(ctx: Context): Int {
    val l = com.swordfish.lemuroid.app.flint.ButtonLetters.of(ctx)
    return if (if (l != null) l.confirm == "B" else FlintPrefs.nintendoLayout(ctx)) 1 else 0
}

/** The layout in use. */
fun buttonLayout(ctx: Context) = BUTTON_LAYOUTS[layoutIndex(ctx)]

/** "Button layout": the button with this letter confirms. */
@Composable
fun ButtonLayoutRow(
    focusRequester: FocusRequester? = null,
    changed: () -> Unit,
) {
    readsSettings()
    val ctx = LocalContext.current
    ThemeVersion.value
    SegRow(FireSettingWords.LAYOUT, FireSettingWords.LAYOUT_SUB, BUTTON_LAYOUTS, layoutIndex(ctx), more = BUTTON_LAYOUT_ABOUT, focusRequester = focusRequester) {
        val swapped = com.swordfish.lemuroid.app.flint.ButtonLetters.of(ctx)?.swapped == true
        chooseConfirm(ctx, (it == 1) != swapped)
        changed()
    }
}

/** "Letter on the button": set in Hearth only while Hearth sends one; else it is asked for here, also under Hearth's layout. */
@Composable
fun ButtonLetterRow(
    onLocked: () -> Unit,
    focusRequester: FocusRequester? = null,
    changed: () -> Unit,
) {
    readsSettings()
    val ctx = LocalContext.current
    val picker = LocalPicker.current
    ThemeVersion.value
    val letters = com.swordfish.lemuroid.app.flint.ButtonLetters
    val hearth = if (hearthSetsButtons(ctx)) letters.hearth(ctx) else null
    if (hearth != null) {
        SetInHearthRow(FireSettingWords.LETTER, hearth, "Set in Hearth: Use Hearth's button layout is on. Turn it off in Settings, Hearth, to choose here.", line = FireSettingWords.LETTER_SUB, onTap = onLocked, focusRequester = focusRequester)
        return
    }
    val now = letters.of(ctx)?.confirm
    SettingRow(FireSettingWords.LETTER, FireSettingWords.LETTER_SUB, now ?: "Not set", more = "The letter printed on the button that confirms. The hints show it", opens = true, focusRequester = focusRequester) {
        picker?.invoke(
            com.swordfish.lemuroid.app.flint.Dlg.Pick(FireSettingWords.LETTER, listOf("A", "B"), if (now == null) -1 else if (now == "B") 1 else 0, choice = true) { i ->
                letters.answer(ctx, if (i == 1) "B" else "A")
                changed()
            },
        )
    }
}

/** A group's name in small capitals, over the settings below it: it starts where the text of the rows starts ([SettingRow], 14). */
@Composable
fun GroupTitle(
    text: String,
    lock: Boolean = false,
) = Box(Modifier.offset(x = (-4).dp)) { com.swordfish.lemuroid.app.flint.ui.firelight.FireSettingGroup(text, LocalFire.current, lock = lock) }

@Composable
fun SectionTitle(text: String) {
    androidx.compose.foundation.text.BasicText(
        text.uppercase(),
        Modifier.padding(start = 6.dp, top = 14.dp, bottom = 4.dp),
        style = com.swordfish.lemuroid.app.flint.ui.firelight.fireCaps(LocalPal.current.sub),
        maxLines = 1,
    )
}

/** Cycles through options with A, so one row replaces a group of radio buttons. */
@Composable
fun ChoiceRow(
    title: String,
    sub: String? = null,
    options: List<String>,
    index: Int,
    onChange: (Int) -> Unit,
) {
    SettingRow(title, sub, options.getOrElse(index) { "" }) { onChange((index + 1) % options.size) }
}

/**
 * The labels beside a core: the same strong yellow and green in every theme and accent, on the focus too (Paul's decision), as
 * the favourite's gold star keeps its own colour. They are labels, not signs for on and off: those are embers.
 */
val LabelFastest = Color(0xFFFFC800)
val LabelNew = Color(0xFF2FB85A)
private val LabelInk = Color(0xFF1C1A08)

@Composable
fun Pill(
    text: String,
    ok: Boolean? = null,
    /** A label's own colour, solid, with dark words. */
    color: Color? = null,
) {
    // as Hearth's: a lit ember when [ok], a coal when not, the words in the quiet colour; a quiet pill when it is neither
    // (the guide's Embers: one sign for on and off, no green or amber)
    val p = LocalPal.current
    if (ok == null) {
        val c = if (color != null) LabelInk else p.sub
        Box(Modifier.clip(RoundedCornerShape(50)).background(color ?: p.text.copy(alpha = 0.10f)).padding(horizontal = 10.dp, vertical = 3.dp)) {
            Label(text, size = FireType.SMALL, color = c)
        }
    } else {
        Row(Modifier.padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            com.swordfish.lemuroid.app.flint.ui.firelight.FireEmberDot(ok, LocalFire.current)
            Label(text, size = FireType.SMALL, color = p.sub)
        }
    }
}

private fun padFor(key: String): Pad? =
    when (key) {
        "X" -> Pad.X
        "Y" -> Pad.Y
        "L1" -> Pad.L1
        "R1" -> Pad.R1
        "L2" -> Pad.L2
        "R2" -> Pad.R2
        "Start" -> Pad.START
        "Select" -> Pad.SELECT
        else -> null
    }

/**
 * What a finger on a hint does: the same as the controller button. B goes back the way the controller's B does (through
 * the screen's key handling), so it works on every screen and in every dialog, also where there is no back arrow.
 */
@Composable
internal fun hintAction(key: String): (() -> Unit)? {
    val ctx = LocalContext.current
    val back = LocalBack.current
    val pad = padFor(key)
    // only the library's and the pause menu's activities route Back like the controller's B; in a running game it stays the screen's own
    val routed = ctx.findActivity().let { it is com.swordfish.lemuroid.app.mobile.feature.main.MainActivity || it is com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity }
    val mode = androidx.compose.ui.platform.LocalInputModeManager.current
    return when {
        pad != null -> ({ InputBus.events.tryEmit(pad); Unit })
        key == "A" -> ctx.findActivity()?.takeIf { it !is com.swordfish.lemuroid.app.shared.game.BaseGameActivity }?.let { a -> { pressFocused(a, mode) } }
        key == "B" && back != null && !routed -> back
        key == "B" && routed -> ({
            val a = ctx.findActivity()
            if (a != null) {
                val t = android.os.SystemClock.uptimeMillis()
                a.dispatchKeyEvent(android.view.KeyEvent(t, t, android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_BACK, 0))
                a.dispatchKeyEvent(android.view.KeyEvent(t, t, android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_BACK, 0))
            }
            Unit
        })
        else -> null
    }
}

/** A finger on "A": the item that has the focus is pressed, as by the controller. The finger took the focus away, so it gets it back first. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
private fun pressFocused(
    a: android.app.Activity,
    mode: androidx.compose.ui.input.InputModeManager,
) {
    val at = LastFocus.focused ?: return
    com.swordfish.lemuroid.app.flint.Sounds.quiet()
    mode.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard)
    // an item that is gone can't be pressed
    if (runCatching { at.requestFocus() }.isFailure) return
    TestImages.presses++
    val t = android.os.SystemClock.uptimeMillis()
    a.dispatchKeyEvent(android.view.KeyEvent(t, t, android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_CENTER, 0))
    a.dispatchKeyEvent(android.view.KeyEvent(t, t, android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_DPAD_CENTER, 0))
}

private tailrec fun Context.findActivity(): android.app.Activity? =
    when (this) {
        is android.app.Activity -> this
        is android.content.ContextWrapper -> baseContext.findActivity()
        else -> null
    }

/**
 * Hints by the role of their button ("A" confirms) in the order of every bar ([fireInOrder]). The role decides the place and what
 * gives way first; the letter that is drawn comes last ([keyShown]).
 */
internal fun hintsInOrder(hints: List<Pair<String, String>>): List<FireHint> = fireInOrder(hints.map { (k, v) -> FireHint(k, v) })

/** Hints for a bar the kit draws, each also a touch target that does what its button does: of two keys ("L1/R1") each its own. */
@Composable
fun fireHints(hints: List<Pair<String, String>>): List<FireHint> = hintsInOrder(hints).map { it.copy(key = keyShown(it.key), onFirst = if ("/" in it.key) hintAction(it.key.substringBefore("/")) else null, onClick = hintAction(it.key.substringAfter("/"))) }

/**
 * One hint as the kit draws it, whose word a finger can press too. [role]: the button by what it does. Its place is known, so the
 * Start menu can open right above it; not [known] where a window shows the same key for a moment. [byName]: the names are Android's, not what the buttons do in the menus (the layout editor).
 */
@Composable
fun HintItem(
    role: String,
    word: String,
    byName: Boolean = false,
    modifier: Modifier = Modifier,
    known: Boolean = true,
) {
    val f = LocalFire.current
    val ctx = LocalContext.current
    val keys = role.split("/")
    val letters = keys.map { if (byName) com.swordfish.lemuroid.app.flint.ButtonLetters.printed(ctx, it) else keyShown(it) }
    val acts by rememberUpdatedState(keys.map { k -> hintAction(k).takeUnless { byName && (k == "A" || k == "L2" || k == "R2") } })
    val tap =
        when {
            acts.all { it == null } -> Modifier
            keys.size == 1 -> Modifier.focusProperties { canFocus = false }.clickable(remember { MutableInteractionSource() }, null) { acts[0]?.invoke() }
            // two keys: a finger on the first one presses that, everything after it the second
            else -> Modifier.pointerInput(role) { detectTapGestures { p -> (if (p.x < (FireSpec.HINT_KEY + 2.dp).toPx()) acts[0] else acts[1])?.invoke() } }
        }
    // rounded down as the kit's row does: a hint as high as the bar stands on the same pixel as the others
    val middle = androidx.compose.ui.Alignment { size, space, _ -> androidx.compose.ui.unit.IntOffset(0, (space.height - size.height) / 2) }
    Box((if (known) modifier.tourTarget("hint-$role") else modifier).then(tap), contentAlignment = middle) {
        FireHintItem(FireHint(letters.joinToString("/"), word), f)
        // where the key itself is: the ring around it while the Start menu is open. Never seen or read
        if (role == "Start" && known) Box(Modifier.alpha(0f).clearAndSetSemantics { }) { FireHintKey(role, f, Modifier.tourTarget("key-$role")) }
    }
}

/** A hint key in Firelight's look. A finger can press it; the controller never stops on it (it has the button itself). */
@Composable
fun HintKey(key: String) {
    FireHintKey(keyShown(key), LocalFire.current, onTap = hintAction(key))
}

/** The quiet L1 or R1 at the end of a row of tabs, as the kit's tab rows have it: by the rule of the hints, and a finger can press it. */
@Composable
fun TabKey(key: String) {
    if (!showHints()) return
    val act = hintAction(key)
    Box(
        Modifier.heightIn(min = FireSpec.HINT_KEY).widthIn(min = FireSpec.HINT_KEY).focusProperties { canFocus = false }
            .clickable(remember { MutableInteractionSource() }, null, onClick = { act?.invoke() }),
        contentAlignment = Alignment.Center,
    ) { FireHintKey(key, LocalFire.current, dim = true, size = FireSpec.HINT_KEY_COMPACT) }
}

/** The letter to draw for a button of the hints: the printed one, once somebody has said which it is ([com.swordfish.lemuroid.app.flint.ButtonLetters]). */
@Composable
fun keyShown(role: String): String = com.swordfish.lemuroid.app.flint.ButtonLetters.shown(LocalContext.current, role)

/** Where the hints of the bar begin, in the window's pixels, for a page whose words stand beside them. */
internal val LocalHintsAt = staticCompositionLocalOf<TopOf?> { null }

/** Tells [LocalHintsAt] where this hint begins. */
@Composable
private fun Modifier.beginsAt(): Modifier {
    val at = LocalHintsAt.current ?: return this
    val me = remember { Any() }
    androidx.compose.runtime.DisposableEffect(at) { onDispose { at.gone(me) } }
    return this.onGloballyPositioned { at.put(me, it.positionInWindow().x) }
}

/** The bar of a screen: the hints, and at the left the app's own button where the screen has one. Without hints there is no bar. */
@Composable
fun HintBar(
    hints: List<Pair<String, String>>,
    left: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
) {
    if (!showHints()) return
    val covered = LocalWindowHints.current?.now != null
    // while a window shows its own hints ([WindowBar]) this bar stays as it is, unseen and untouched: nothing of the page moves, and the
    // app's button can get the focus back when the window closes
    val unseen =
        if (!covered) {
            Modifier
        } else {
            Modifier.alpha(0f).clearAndSetSemantics { }.pointerInput(Unit) {
                awaitPointerEventScope { while (true) awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial).changes.forEach { it.consume() } }
            }
        }
    BarOfHints(hints, Modifier.isBar().then(unseen), left = left)
}

/** The hints of a screen's bar, or of the open [window] in the same place. */
@Composable
private fun BarOfHints(
    hints: List<Pair<String, String>>,
    modifier: Modifier,
    window: Boolean = false,
    left: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
) {
    val roles = hintsInOrder(hints)
    // the bar measures the letters that are drawn; each hint finds its button again by its place in the list
    // with its action the touch area is as high as the bar; two keys are as high themselves, each its own half
    val shown = roles.map { it.copy(key = keyShown(it.key), onClick = if ("/" in it.key) null else hintAction(it.key)) }
    FireBottomBar(
        LocalFire.current,
        shown,
        modifier,
        side = sidePad(),
        band = false,
        item = { h ->
            roles.getOrNull(shown.indexOf(h))?.let {
                // the places the page knows its own hints by stay theirs while a window shows others
                HintItem(it.key, it.label, modifier = (if (window) Modifier else Modifier.beginsAt()).then(if ("/" in it.key) Modifier.height(FireSpec.BAR) else Modifier), known = !window)
            }
        },
        left = left,
    )
}

/** Side margin of a screen: tighter on a narrow phone. */
@Composable
fun sidePad(): Dp = if (LocalCompact.current) 16.dp else 28.dp

/** The kit's rule for the button hints and the L1 and R1 keys: always on a wide screen, on a narrow one while a controller is in use. */
@Composable
fun showHints(): Boolean = com.swordfish.lemuroid.app.flint.ui.firelight.fireShowsHints(LocalScreenSize.current.width, LocalController.current)

/** Standard screen: title row (with a back button for touch), content, hint bar. */
@Composable
fun Frame(
    title: String,
    hints: List<Pair<String, String>>,
    trailing: @Composable () -> Unit = {},
    headerCenter: (@Composable () -> Unit)? = null,
    status: Boolean = true,
    bar: (@Composable () -> Unit)? = null,
    /** A quiet word beside the title, as Hearth's settings: "Look and sound  Settings". */
    titleSub: String? = null,
    /** The words lie right on a sharp picture (a game page held sideways): the clock sits on a label of its own. */
    onArt: Boolean = false,
    /** The app's own button at the left of the bar. */
    barLeft: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    /** The tabs stand in the header ([headerCenter]): the sign for running work never takes room from them. */
    tabs: Boolean = false,
    content: @Composable () -> Unit,
) {
    val back = LocalBack.current
    val side = sidePad()
    val compact = LocalCompact.current
    Column(Modifier.fillMaxSize()) {
        // held upright the kit's strip beside the camera takes the system's status bar's place: the time and the battery
        val runs = com.swordfish.lemuroid.app.flint.ui.firelight.LocalFireWork.current
        if (status && upright()) StatusStrip(runs.takeIf { tabs })
        // the sign for running work: the kit asks how wide this row wants to be, and shows as much of it as has room. Beside tabs it is no
        // part of the row at all
        val work = runs.takeUnless { tabs }
        val room = remember { com.swordfish.lemuroid.app.flint.ui.firelight.FireWorkRoom() }
        val at = remember { HeaderPlaces() }
        Box {
        Row(Modifier.fillMaxWidth().height(FireSpec.HEADER).padding(horizontal = side).fireWorkRoom(room, work != null), verticalAlignment = Alignment.CenterVertically) {
            if (back != null) {
                // shut for a moment while a page is swapped, so the focus never stops on it on the way (see FocusPark)
                HButton(back, Modifier.focusProperties { canFocus = !FocusPark.headerShut }, icon = KitIcons.back, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
                Spacer(Modifier.width(12.dp))
            }
            if (headerCenter != null) {
                Box(Modifier.weight(1f)) {
                    if (tabs) Box(Modifier.onGloballyPositioned { at.tabs = it.positionInWindow().x + it.size.width }) { headerCenter() } else headerCenter()
                }
            } else {
                // screen titles in the serif
                TitleAndWord(Modifier.weight(1f)) {
                    androidx.compose.foundation.text.BasicText(
                        title,
                        style = com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle(com.swordfish.lemuroid.app.flint.ui.firelight.FireType.SCREEN_TITLE, LocalFire.current.text),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (titleSub != null && !compact) {
                        androidx.compose.foundation.text.BasicText(
                            titleSub,
                            style = com.swordfish.lemuroid.app.flint.ui.firelight.fireText(com.swordfish.lemuroid.app.flint.ui.firelight.FireType.BODY, LocalFire.current.sub),
                            maxLines = 1,
                        )
                    }
                }
            }
            if (work != null) {
                Spacer(Modifier.width(12.dp))
                val sign = @Composable { com.swordfish.lemuroid.app.flint.ui.firelight.FireWorkSign(work, room) }
                if (onArt) com.swordfish.lemuroid.app.flint.ui.firelight.FireArtLabel(LocalFire.current) { sign() } else sign()
                Spacer(Modifier.width(12.dp))
            }
            if (tabs) {
                Box(Modifier.onGloballyPositioned { at.buttons = it.positionInWindow().x; at.buttonsEnd = at.buttons + it.size.width }) { trailing() }
            } else {
                trailing()
            }
            // the clock and battery on every screen held sideways (a narrow handheld too), not on a phone held upright
            if (status && !upright()) {
                Spacer(Modifier.width(16.dp))
                if (onArt) com.swordfish.lemuroid.app.flint.ui.firelight.FireArtLabel(LocalFire.current) { Box(Modifier.offset(x = (-4).dp)) { StatusBar() } } else StatusBar()
            }
        }
        if (tabs && runs != null && !upright()) {
            Box(Modifier.matchParentSize().padding(horizontal = side).onGloballyPositioned { at.right = it.positionInWindow().x + it.size.width }) {
                if (at.right > 0f) SignBesideTabs(runs, at)
            }
        }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
        if (bar != null) bar() else HintBar(hints, barLeft)
    }
}

/** A screen's title and, 12 beside it, the quiet word: only where the whole word has room, and the first thing that goes for the sign of running work. */
@Composable
private fun TitleAndWord(
    modifier: Modifier,
    content: @Composable () -> Unit,
) = androidx.compose.ui.layout.Layout(content, modifier, TitlePolicy)

private object TitlePolicy : androidx.compose.ui.layout.MeasurePolicy {
    override fun androidx.compose.ui.layout.MeasureScope.measure(
        measurables: List<androidx.compose.ui.layout.Measurable>,
        constraints: androidx.compose.ui.unit.Constraints,
    ): androidx.compose.ui.layout.MeasureResult {
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val t = measurables[0].measure(loose)
        val gap = 12.dp.roundToPx()
        val w = measurables.getOrNull(1)?.takeIf { t.width + gap + it.maxIntrinsicWidth(androidx.compose.ui.unit.Constraints.Infinity) <= constraints.maxWidth }?.measure(loose)
        val h = maxOf(t.height, w?.height ?: 0)
        return layout(constraints.constrainWidth(constraints.maxWidth), constraints.constrainHeight(h)) {
            t.placeRelative(0, Alignment.CenterVertically.align(t.height, h))
            w?.placeRelative(t.width + gap, Alignment.CenterVertically.align(w.height, h))
        }
    }

    override fun androidx.compose.ui.layout.IntrinsicMeasureScope.maxIntrinsicWidth(
        measurables: List<androidx.compose.ui.layout.IntrinsicMeasurable>,
        height: Int,
    ): Int = measurables[0].maxIntrinsicWidth(height)
}

/** Gives a controller something to be on as soon as a screen appears. */
@Composable
fun rememberAutoFocus(key: Any? = Unit): FocusRequester {
    val fr = remember { FocusRequester() }
    val window = LocalInWindow.current
    LaunchedEffect(key) {
        delay(80)
        if (window) {
            LastFocus.focused = fr
        } else if (RowFocus.wanted.isNotEmpty()) {
            // a certain row of this page gets the focus; only when it isn't there after all, the page's first item
            var left = 15
            while (RowFocus.wanted.isNotEmpty() && left-- > 0) delay(80)
            if (RowFocus.wanted.isEmpty()) return@LaunchedEffect
            RowFocus.wanted = emptyList()
        }
        // the focus a new screen or dialog sets by itself makes no tick
        com.swordfish.lemuroid.app.flint.Sounds.quiet()
        runCatching { fr.requestFocus() }
        if (!window) RowFocus.arrived()
    }
    return fr
}

/**
 * For popups and side sheets, as in Hearth: when [key] changes (a popup opens), whatever had the focus is let go and the
 * popup asks for the focus again and again (for about four seconds) until it really has it. The controller can't leave it.
 * Put it before focusGroup() on the popup's outer column.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun Modifier.holdFocus(
    key: Any?,
    /** The popup's first item: asked for itself, so the focus never stays on the popup as a whole without a row. */
    first: FocusRequester? = null,
    /**
     * A popup over a page (a choice or slider over the pause menu): it stays the newest even when the page under it comes
     * in later (the pause menu opened straight onto a choice), so the page never takes the focus back from it.
     */
    over: Boolean = false,
): Modifier {
    val fr = remember { FocusRequester() }
    var has by remember { mutableStateOf(false) }
    val fm = androidx.compose.ui.platform.LocalFocusManager.current
    // the newest popup on the screen holds the focus; one under it (the pause menu's page under a pick list) waits until
    // it is on top again instead of taking the focus back, as Hearth has only one dialog at a time
    val token = remember { Any() }
    androidx.compose.runtime.DisposableEffect(token) {
        if (over) {
            FocusHolders.over += token
            FocusHolders.open += token
        } else {
            // a page goes under every popup that is already open
            val at = FocusHolders.open.indexOfFirst { it in FocusHolders.over }
            if (at < 0) FocusHolders.open += token else FocusHolders.open.add(at, token)
        }
        onDispose {
            FocusHolders.open -= token
            FocusHolders.over -= token
        }
    }
    LaunchedEffect(key, FocusHolders.open.lastOrNull() === token) {
        if (FocusHolders.open.lastOrNull() !== token) return@LaunchedEffect
        // the popup's own first item asks first (rememberAutoFocus, 80 ms); only if that fails does this step in
        delay(140)
        var tries = 0
        while (tries < 30 && FocusHolders.open.lastOrNull() === token) {
            if (!has) {
                com.swordfish.lemuroid.app.flint.Sounds.quiet()
                runCatching { fm.clearFocus(true) }
                if (first == null || runCatching { first.requestFocus() }.isFailure) runCatching { fr.requestFocus() }
            }
            tries++
            delay(if (tries < 8) 80 else 200)
        }
    }
    // only the newest holder keeps the focus in: a page under a popup lets it go to the popup
    return this.focusProperties { exit = { if (FocusHolders.letsGo || FocusHolders.open.lastOrNull() !== token) FocusRequester.Default else FocusRequester.Cancel } }
        .focusRequester(fr)
        .onFocusChanged { has = it.hasFocus }
}

/**
 * Clear of the camera, as Hearth's. Held sideways the kit's fireCameraSides: the cutout and FIRE_CAMERA_GAP beside it.
 * Held upright nothing moves: the kit's strip beside the camera (StatusStrip) takes the status bar's place at the top of
 * every full screen.
 */
@Composable
fun Modifier.clearOfCamera(): Modifier {
    val conf = androidx.compose.ui.platform.LocalConfiguration.current
    val uprightNow = conf.screenHeightDp > conf.screenWidthDp * ScaleSpec.UPRIGHT_RATIO
    return if (uprightNow) this else this.padding(com.swordfish.lemuroid.app.flint.ui.firelight.fireCameraSides())
}

/** A scrolling panel's scroll and its own place on the screen, for the items in it (see [panelScroll]). */
class PanelScroll(val state: androidx.compose.foundation.ScrollState) {
    var coords: androidx.compose.ui.layout.LayoutCoordinates? = null
}

val ModifierLocalPanel = androidx.compose.ui.modifier.modifierLocalOf<PanelScroll?> { null }

/**
 * Every panel and list that scrolls (in place of verticalScroll). An end where more of it lies fades softly. A focused row whose rows above it all fit takes the
 * panel back to its very top, so a group's title above the first row stays in view, as in Hearth, where the list is at
 * its top then.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun Modifier.panelScroll(
    /** How far the list is, when the page needs to know it. */
    state: androidx.compose.foundation.ScrollState = androidx.compose.foundation.rememberScrollState(),
): Modifier {
    return this.panelMark(state)
        .fireListFade(state)
        .verticalScroll(state)
}

/** For a part of the kit that scrolls with [state] by itself: its rows know their panel, as in [panelScroll]. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
internal fun Modifier.panelMark(state: androidx.compose.foundation.ScrollState): Modifier {
    val p = remember(state) { PanelScroll(state) }
    return this.onGloballyPositioned { p.coords = it }.modifierLocalProvider(ModifierLocalPanel) { p }
}

/** The popups that hold the focus, the newest last (see [holdFocus]). */
object FocusHolders {
    val open = androidx.compose.runtime.mutableStateListOf<Any>()

    /** The holders in [open] that are popups over a page (holdFocus with over): always above the pages. */
    internal val over = mutableSetOf<Any>()

    /** True for the moment a closing popup hands the focus back: the only time it may leave the popup (Hearth's dialogLetsGo). */
    var letsGo = false
        private set

    /**
     * As Hearth: call right before a popup closes. The focus goes straight back to [to], the item that opened it, while
     * the popup is still there, so it never stops on the screen's first item on the way; once more 160 ms later, unless
     * another popup has opened meanwhile.
     */
    fun giveBack(to: FocusRequester?) {
        if (to == null) return
        val depth = open.size
        com.swordfish.lemuroid.app.flint.Sounds.quiet()
        letsGo = true
        runCatching { to.requestFocus() }
        letsGo = false
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            if (open.size < depth) {
                com.swordfish.lemuroid.app.flint.Sounds.quiet()
                runCatching { to.requestFocus() }
            }
        }, 160)
    }
}

/**
 * As Hearth's parkFocus: when a page is swapped for another one (Settings with L1/R1), the row with the focus goes away
 * with its page and Android would put the focus on the back arrow until the new page asks for it. [park] moves it to an
 * unseen place first ([FocusParkSpot], at the app's root) and shuts the header's buttons for a moment; from there it goes
 * straight to the new page's first row.
 */
object FocusPark {
    val spot = FocusRequester()
    var on by mutableStateOf(false)
    var headerShut by mutableStateOf(false)
    private var parked = false

    fun park() {
        on = true
        headerShut = true
        runCatching { spot.requestFocus() }
        val h = android.os.Handler(android.os.Looper.getMainLooper())
        h.postDelayed({ headerShut = false }, 300)
        // by touch nothing has the focus, so there is nothing to keep: then the spot closes again
        h.postDelayed({ if (!parked) on = false }, 600)
    }

    internal fun changed(focused: Boolean) {
        if (parked && !focused) on = false
        parked = focused
    }
}

/** The unseen place of [FocusPark]: only focusable while a page is swapped, so the D-pad never finds it. */
@Composable
fun FocusParkSpot() {
    Box(
        Modifier.size(1.dp)
            .focusProperties { canFocus = FocusPark.on }
            .focusRequester(FocusPark.spot)
            .onFocusChanged { FocusPark.changed(it.isFocused) }
            .focusable(),
    )
}

/** Listens for the controller buttons that Compose does not handle (L1, R1, X, Y and so on). */
@Composable
fun PadEffect(
    enabled: Boolean = true,
    onPad: (Pad) -> Unit,
) {
    val handler by rememberUpdatedState(onPad)
    val on by rememberUpdatedState(enabled)
    LaunchedEffect(Unit) {
        // as Hearth's: a button's press plays one sound for whatever it does (a window it opens, a page it turns)
        InputBus.events.collect { if (on) com.swordfish.lemuroid.app.flint.Sounds.tap(null) { handler(it) } }
    }
}

/** A fixed clock and battery for the picture tests, so their pictures don't change by themselves. Null on a device. */
object StatusFixed {
    @Volatile var time: String? = null
    @Volatile var battery: Int? = null
}

/** The time and the battery, read again every half minute. */
@Composable
private fun rememberStatus(): Pair<String, Int?> {
    val ctx = LocalContext.current
    var time by remember { mutableStateOf("") }
    var level by remember { mutableStateOf(-1) }
    LaunchedEffect(Unit) {
        while (true) {
            time = StatusFixed.time ?: android.text.format.DateFormat.getTimeFormat(ctx).format(Date())
            level = StatusFixed.battery ?: batteryLevel(ctx)
            delay(30_000)
        }
    }
    return time to level.takeIf { it >= 0 }
}

@Composable
fun StatusBar() {
    val (time, battery) = rememberStatus()
    FireStatus(time, battery, LocalFire.current)
}

/** The kit's strip beside the camera, for screens held upright (the board "Library held upright"). */
@Composable
fun StatusStrip(
    /** Work that goes on, where the header below has no room for its sign (tabs): only its ember, left of the battery. */
    work: com.swordfish.lemuroid.app.flint.ui.firelight.FireWorkNow? = null,
) {
    val (time, battery) = rememberStatus()
    val f = LocalFire.current
    if (work == null) {
        com.swordfish.lemuroid.app.flint.ui.firelight.FireCameraStrip(time, battery, f)
        return
    }
    androidx.compose.foundation.layout.Box {
        com.swordfish.lemuroid.app.flint.ui.firelight.FireCameraStrip(time, battery, f)
        // where the kit's strip has the battery: 28 from the edge, or beside a camera in that corner
        val camera = com.swordfish.lemuroid.app.flint.ui.firelight.rememberFireCamera()
        val measure = androidx.compose.ui.text.rememberTextMeasurer()
        val style = com.swordfish.lemuroid.app.flint.ui.firelight.fireText(com.swordfish.lemuroid.app.flint.ui.firelight.FireType.SMALL, f.sub, FontWeight.SemiBold)
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
            val end = if (camera != null && camera.right > maxWidth * 3 / 4) maxWidth - camera.left + com.swordfish.lemuroid.app.flint.ui.firelight.FIRE_CAMERA_GAP else 28.dp
            val wide = with(androidx.compose.ui.platform.LocalDensity.current) { (if (battery == null) 0 else measure.measure("$battery%", style, softWrap = false, maxLines = 1).size.width).toDp() }
            // as high as the strip and no higher, so no finger for a tab or a button below lands on it
            WorkEmber(work, Modifier.fillMaxHeight().padding(end = if (end > 28.dp) end - 4.dp else 0.dp), before = 20.dp, after = 10.dp + wide + if (end > 28.dp) 4.dp else end)
        }
    }
}

/**
 * The sign for running work as its ember alone, for a place between other things: [before] of room at its left and [after] at its right belong to
 * it for a finger (the time or the battery stands there). Read out it says all its words.
 */
@Composable
private fun WorkEmber(
    work: com.swordfish.lemuroid.app.flint.ui.firelight.FireWorkNow,
    modifier: Modifier,
    before: Dp,
    after: Dp,
) {
    val tap by rememberUpdatedState(work.onTap)
    Box(
        modifier.pointerInput(Unit) { detectTapGestures { tap?.invoke() } }
            .clearAndSetSemantics {
                contentDescription = work.words
                role = androidx.compose.ui.semantics.Role.Button
                onClick { tap?.invoke(); true }
            }.padding(start = before, end = after),
        contentAlignment = Alignment.Center,
    ) { com.swordfish.lemuroid.app.flint.ui.firelight.FireWorkEmber(com.swordfish.lemuroid.app.flint.ui.firelight.FireWork.Working, work.pal, animate = work.animate) }
}

/** Where things stand in a header with tabs, in the window's pixels: what the sign for running work goes by. Known before any work begins. */
private class HeaderPlaces {
    var right by mutableStateOf(0f)

    /** Where the tabs end, where the buttons after them begin and end. */
    var tabs by mutableStateOf(0f)
    var buttons by mutableStateOf(0f)
    var buttonsEnd by mutableStateOf(0f)
}

/**
 * The sign in a header with tabs. It lies over the free room and takes none: between the tabs and the buttons where it fits there, as its ember
 * and the percentage; else the ember alone in the gap between the last button and the time, and a finger on the time opens it too.
 */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.SignBesideTabs(
    work: com.swordfish.lemuroid.app.flint.ui.firelight.FireWorkNow,
    at: HeaderPlaces,
) {
    val measure = androidx.compose.ui.text.rememberTextMeasurer()
    val style = com.swordfish.lemuroid.app.flint.ui.firelight.fireText(com.swordfish.lemuroid.app.flint.ui.firelight.FireType.BODY, work.pal.text, FontWeight.Medium)
    with(androidx.compose.ui.platform.LocalDensity.current) {
        // the kit's sign: 4 of room at both sides, the ember 8, and 8 beside it the percentage
        val wide = 16.dp.toPx() + if (work.share == null) 0f else 8.dp.toPx() + measure.measure("100%", style, softWrap = false, maxLines = 1).size.width
        if (at.buttons - at.tabs >= wide + 24.dp.toPx()) {
            val room = remember { com.swordfish.lemuroid.app.flint.ui.firelight.FireWorkRoom().also { it.size = com.swordfish.lemuroid.app.flint.ui.firelight.FireWorkSize.Percent } }
            Box(Modifier.align(Alignment.CenterEnd).padding(end = (at.right - at.buttons).toDp() + 12.dp)) { com.swordfish.lemuroid.app.flint.ui.firelight.FireWorkSign(work, room) }
        } else {
            // in the middle of the 24 between the button and the time
            WorkEmber(work, Modifier.align(Alignment.CenterEnd).height(44.dp).width((at.right - at.buttonsEnd).toDp()), before = 8.dp, after = ((at.right - at.buttonsEnd).toDp() - 16.dp).coerceAtLeast(0.dp))
        }
    }
}

private fun batteryLevel(ctx: Context): Int {
    val i: Intent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return -1
    val l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val s = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    return if (l < 0 || s <= 0) -1 else l * 100 / s
}

/** Kept for older call sites: draws the Cauldron mark. [spark] grows the flame. */
@Composable
fun FlintMark(
    size: Dp,
    modifier: Modifier = Modifier,
    spark: Float = 1f,
    sparkAlpha: Float = 1f,
    stoneAlpha: Float = 1f,
    sparkTurn: Float = 0f,
    embers: Float = 0f,
    streak: Float = 0f,
) = CauldronMark(size, modifier.then(Modifier.alpha(stoneAlpha.coerceIn(0f, 1f))), flame = spark, bubbles = if (spark >= 0.99f) logoBubbles else emptyList())

/** Hearth's mark (arch and flame), for the moment Hearth hands a game over to Cauldron. */
@Composable
fun HearthMark(
    size: Dp,
    modifier: Modifier = Modifier,
    archAlpha: Float = 1f,
    archScale: Float = 1f,
    flameAlpha: Float = 1f,
    flameTo: Float = 0f,
    flameScale: Float = 1f,
) {
    val arch = remember { hearthArch.map { (d, c) -> PathParser().parsePathString(d).toPath() to c } }
    val flame = remember { hearthFlame.map { (d, c) -> PathParser().parsePathString(d).toPath() to c } }
    Canvas(modifier.size(size)) {
        val k = this.size.width / 48f
        scale(k, k, pivot = Offset.Zero) {
            if (archAlpha > 0f) {
                withTransform({ scale(archScale, archScale, Offset(24f, 24f)) }) {
                    arch.forEach { (path, c) -> drawPath(path, c, alpha = archAlpha) }
                }
            }
            if (flameAlpha > 0f) {
                // the flame rises to where Cauldron's spark sits
                withTransform({
                    translate(12.5f * flameTo, -21.5f * flameTo)
                    scale(flameScale, flameScale, Offset(24f, 37f))
                }) {
                    flame.forEach { (path, c) -> drawPath(path, c, alpha = flameAlpha) }
                }
            }
        }
    }
}

private val hearthArch =
    listOf(
        "M7.000 21.100A17 17 0 0 1 9.322 13.423L12.670 15.625A13 13 0 0 0 11.000 21.100Z" to Color(0xFFFFB454),
        "M10.311 11.920A17 17 0 0 1 16.450 6.769L18.037 10.448A13 13 0 0 0 13.659 14.122Z" to Color(0xFFFFB454),
        "M17.825 5.412A17.7 17.7 0 0 1 30.175 5.412L28.032 10.380A12.3 12.3 0 0 0 19.968 10.380Z" to Color(0xFFFF7A45),
        "M31.550 6.769A17 17 0 0 1 37.689 11.920L34.341 14.122A13 13 0 0 0 29.963 10.448Z" to Color(0xFFFFB454),
        "M38.678 13.423A17 17 0 0 1 41.000 21.100L37.000 21.100A13 13 0 0 0 35.330 15.625Z" to Color(0xFFFFB454),
        "M7.000,22.900H11.000V31.550H7.000Z" to Color(0xFFFFB454),
        "M37.000,22.900H41.000V31.550H37.000Z" to Color(0xFFFFB454),
        "M7.000,33.350H11.000V42.000H7.000Z" to Color(0xFFFFB454),
        "M37.000,33.350H41.000V42.000H37.000Z" to Color(0xFFFFB454),
    )

private val hearthFlame =
    listOf(
        "M24,37c-4.4,0 -7,-2.8 -7,-6.4c0,-3 2,-5 3.7,-7c0.6,1.6 1.5,2.4 2.5,3c0,-3.2 1.6,-6.4 4,-8.6c0.4,4 4.8,6.2 4.8,12.2c0,3.8 -3,6.8 -8,6.8z" to Color(0xFFFFB454),
        "M24,37c-2.2,0 -3.6,-1.4 -3.6,-3.2c0,-1.9 1.4,-3 2.2,-4.2c0.5,0.9 1.2,1.3 1.7,1.7c0.4,-1.4 1.3,-2.4 2,-3.3c0.9,2 1.3,3.2 1.3,4.8c0,2.4 -1.8,4.2 -3.6,4.2z" to Color(0xFFFF7A45),
    )

/**
 * A setting with a few choices, as Hearth's rows: the value on the right; A opens the pick list, left and right with the
 * controller step through the values in place.
 */
@Composable
fun SegRow(
    title: String,
    sub: String? = null,
    options: List<String>,
    index: Int,
    icon: ImageVector? = null,
    line: String? = null,
    more: String? = null,
    focusRequester: FocusRequester? = null,
    onChange: (Int) -> Unit,
) {
    val n = options.size
    val cur = index.coerceIn(0, (n - 1).coerceAtLeast(0))
    val picker = LocalPicker.current
    SettingRow(
        title,
        sub,
        options.getOrElse(cur) { "" },
        modifier =
            Modifier.onPreviewKeyEvent { e ->
                if (e.type != androidx.compose.ui.input.key.KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val step =
                    when (e.key) {
                        androidx.compose.ui.input.key.Key.DirectionLeft -> -1
                        androidx.compose.ui.input.key.Key.DirectionRight -> 1
                        else -> return@onPreviewKeyEvent false
                    }
                val next = cur + step
                if (next in 0 until n) {
                    com.swordfish.lemuroid.app.flint.Sounds.move()
                    onChange(next)
                } else {
                    com.swordfish.lemuroid.app.flint.Sounds.edge()
                }
                true
            },
        icon = icon,
        line = line,
        more = more,
        opens = picker != null,
        focusRequester = focusRequester,
    ) {
        if (n == 0) return@SettingRow
        if (picker != null) picker(com.swordfish.lemuroid.app.flint.Dlg.Pick(title, options, cur) { onChange(it) }) else onChange((cur + 1) % n)
    }
}
