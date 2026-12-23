package com.swordfish.lemuroid.app.flint.ui.firelight.cauldron

import com.swordfish.lemuroid.app.flint.ui.firelight.fireBarFade
import com.swordfish.lemuroid.app.flint.ui.firelight.LocalFireBand
import com.swordfish.lemuroid.app.flint.ui.firelight.*
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.flint.ui.firelight.FireApp
import com.swordfish.lemuroid.app.flint.ui.firelight.FireBottomBar
import com.swordfish.lemuroid.app.flint.ui.firelight.FireButton
import com.swordfish.lemuroid.app.flint.ui.firelight.FireButtonStyle
import com.swordfish.lemuroid.app.flint.ui.firelight.FireCardSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireContinueTile
import com.swordfish.lemuroid.app.flint.ui.firelight.FireCover
import com.swordfish.lemuroid.app.flint.ui.firelight.FireEmberDot
import com.swordfish.lemuroid.app.flint.ui.firelight.FireFocusKind
import com.swordfish.lemuroid.app.flint.ui.firelight.FireFontScale
import com.swordfish.lemuroid.app.flint.ui.firelight.FireHeader
import com.swordfish.lemuroid.app.flint.ui.firelight.FireHint
import com.swordfish.lemuroid.app.flint.ui.firelight.FireHintItem
import com.swordfish.lemuroid.app.flint.ui.firelight.FireHintKey
import com.swordfish.lemuroid.app.flint.ui.firelight.FireIcon
import com.swordfish.lemuroid.app.flint.ui.firelight.FireIcons
import com.swordfish.lemuroid.app.flint.ui.firelight.FireLogoBox
import com.swordfish.lemuroid.app.flint.ui.firelight.FireLogoSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireMark
import com.swordfish.lemuroid.app.flint.ui.firelight.FirePal
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireTab
import com.swordfish.lemuroid.app.flint.ui.firelight.FireTabs
import com.swordfish.lemuroid.app.flint.ui.firelight.FireType
import com.swordfish.lemuroid.app.flint.ui.firelight.LocalFireSerif
import com.swordfish.lemuroid.app.flint.ui.firelight.fireCaps
import com.swordfish.lemuroid.app.flint.ui.firelight.fireFocus
import com.swordfish.lemuroid.app.flint.ui.firelight.fireGlass
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSolid
import com.swordfish.lemuroid.app.flint.ui.firelight.fireText
import com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle

// Cauldron's own Firelight parts: the screens only Cauldron has, drawn exactly as the canvas "Firelight — all four apps"
// shows them. Not shared with the other apps. Each layout only draws: Cauldron passes its data, which item is focused,
// and its own focus handling through the item modifiers, so where focus goes stays as it is.

/** Fraunces, bundled (OFL), for the titles. */
val CauldronFraunces = FontFamily(
    Font(R.font.fraunces_medium, FontWeight.Medium),
    Font(R.font.fraunces_semibold, FontWeight.SemiBold),
)

/** Wrap Cauldron's root in this: titles in Fraunces, the font size followed up to 1.3. */
@Composable
fun CauldronFireType(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalFireSerif provides CauldronFraunces) { FireFontScale(content) }
}

/** Cauldron's own three settings cards (top row). */
val CauldronSettingsCards = listOf(
    FireCardSpec(FireIcons.folder, "Library", "Games folder, covers, hidden games"),
    FireCardSpec(FireIcons.play, "Playing", "Cores, shaders, saves, speed"),
    FireCardSpec(FireIcons.home, "Hearth", "Folder, favorites, Hearth\u2019s buttons"),
)

/** The steps of Cauldron's setup, for FireSetupFrame. */
val CauldronSetupSteps = listOf("Welcome", "Games", "Controls", "Done")

/** A recent game beside the Continue tile: its platform, title and when. */
data class CauldronRecent(val platform: String, val title: String, val whenPlayed: String)

/**
 * The library: logo and tab row; the Continue tile (cover, CONTINUE, title, what was played and saved, the A badge) with
 * two recent games beside it; the covers, seven to a row; the bar with "L2/R2 Jump to a letter" and the hints.
 * Item -1 is none, 0 the Continue tile, 1 and 2 the recent games, 3 on the covers.
 */
@Composable
fun FireCauldronLibrary(
    pal: FirePal,
    tabs: List<FireTab>,
    activeTab: Int,
    contTitle: String?,
    contSub: String,
    recent: List<CauldronRecent>,
    titles: List<String>,
    focused: Int,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    columns: Int = 7,
    itemModifier: (Int) -> Modifier = { Modifier },
    tabModifier: (Int) -> Modifier = { Modifier },
    contCover: @Composable () -> Unit = {},
    coverArt: (@Composable BoxScope.(Int) -> Unit)? = null,
    hints: List<FireHint> = listOf(FireHint("A", "Play"), FireHint("X", "Game"), FireHint("Y", "Favorite"), FireHint("Start", "Menu")),
) {
    Column(modifier.fillMaxSize()) {
        FireHeader {
            FireMark(FireApp.Cauldron, pal, 34.dp, label = null)
            FireTabs(tabs, activeTab, pal, focused = false, animate = animate, tabModifier = tabModifier)
        }
        Column(Modifier.weight(1f).then(if (LocalFireBand.current) Modifier else Modifier.fireBarFade()).verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = FireSpec.EDGE), verticalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
            if (contTitle != null) {
                Row(Modifier.fillMaxWidth().height(118.dp), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                    FireContinueTile(
                        "Continue", contTitle, contSub, pal, focused == 0, itemModifier(0).weight(1f).fillMaxHeight(), titleSize = 26f, animate = animate,
                        cover = { Box(Modifier.size(72.dp, 94.dp).clip(RoundedCornerShape(10.dp))) { contCover() } },
                        trailing = {
                            Row(Modifier.padding(end = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                FireHintKey("A", pal.copy(hintKey = if (focused == 0) pal.onFocus else pal.hintKey, onHintKey = if (focused == 0) pal.focusFill else pal.onHintKey))
                                BasicText("Continue", style = fireText(14.sp, if (focused == 0) pal.onFocusSub else pal.sub, FontWeight.SemiBold))
                            }
                        },
                    )
                    recent.take(2).forEachIndexed { i, r ->
                        val on = focused == i + 1
                        val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
                        Column(
                            itemModifier(i + 1).width(160.dp).fillMaxHeight()
                                .fireFocus(on, FireFocusKind.Grow, FireSpec.TILE_RADIUS, pal, animate)
                                .clip(shape)
                                .then(if (on) Modifier.background(pal.focusFill, shape) else Modifier.fireGlass(pal, shape))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            BasicText(r.platform.uppercase(), style = fireText(11.sp, if (on) pal.onFocusSub else pal.sub, FontWeight.SemiBold).copy(letterSpacing = 0.09.sp * 11))
                            Column {
                                BasicText(r.title, style = fireTitle(17.sp, if (on) pal.onFocus else pal.text, FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                BasicText(r.whenPlayed, style = fireText(12.sp, if (on) pal.onFocusSub else pal.sub), maxLines = 1)
                            }
                        }
                    }
                }
            }
            titles.chunked(columns).forEachIndexed { r, row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                    row.forEachIndexed { c, t ->
                        val i = 3 + r * columns + c
                        FireCover(t, pal, focused == i, itemModifier(i).weight(1f).aspectRatio(0.75f), animate = animate, art = coverArt?.let { a -> { a(i - 3) } })
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        FireBottomBar(pal, hints, left = { FireHintItem(FireHint("L2/R2", "Jump to a letter"), pal) })
    }
}

/** A save slot of the pause menu: its picture (or a dashed empty box), "Slot n" and where and when. */
data class CauldronSlot(val number: Int, val used: Boolean, val sub: String)

/** A quick switch of the pause menu: icon, name, its value, and whether it is on (a lit ember). */
data class CauldronQuick(val icon: List<String>, val label: String, val value: String, val on: Boolean = false)

/**
 * The pause menu over the game: the still of the game, blurred once and darkened, is drawn by Cauldron behind it.
 * "PAUSED · 14 H PLAYED", the game's logo (420 by 56; a logo narrower than 2.5 times its height gives way to the serif
 * title) and Cauldron's logo; Resume, Restart, Screenshot, Back to Hearth; the save slots; the quick switches; the bar.
 * Everything is solid: nothing is see-through over the game. [focus] names the focused part: "action:0", "slot:2",
 * "quick:5"; [modifierOf] takes the same names.
 */
@Composable
fun FireCauldronPause(
    pal: FirePal,
    title: String,
    played: String,
    slots: List<CauldronSlot>,
    quick: List<CauldronQuick>,
    focus: String?,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    logoAspect: Float? = null,
    logo: (@Composable BoxScope.() -> Unit)? = null,
    slotArt: @Composable BoxScope.(Int) -> Unit = {},
    modifierOf: (String) -> Modifier = { Modifier },
    actions: List<Pair<String, List<String>>> = listOf("Resume" to FireIcons.play, "Restart" to FireIcons.restart, "Screenshot" to FireIcons.camera, "Back to Hearth" to FireIcons.home),
    hints: List<FireHint> = listOf(FireHint("A", "Load"), FireHint("X", "Save here"), FireHint("Y", "Delete"), FireHint("B", "Resume")),
) {
    Column(modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).padding(start = 40.dp, end = 40.dp, top = 28.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    BasicText(played.uppercase(), style = fireCaps(pal.sub).copy(fontSize = 13.sp))
                    Spacer(Modifier.height(8.dp))
                    FireLogoBox(title, pal, FireLogoSpec.PAUSE_W, FireLogoSpec.PAUSE_H, titleSize = 40f, logoAspect = logoAspect, minAspect = FireLogoSpec.PAUSE_MIN_ASPECT, logo = logo)
                }
                FireMark(FireApp.Cauldron, pal, 40.dp, label = null)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.forEachIndexed { i, (label, icon) ->
                    FireButton(label, pal, focus == "action:$i", modifierOf("action:$i"), style = FireButtonStyle.Solid, icon = icon, animate = animate, height = 48.dp)
                }
            }
            BasicText("SAVES", style = fireCaps(pal.sub).copy(fontSize = 13.sp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                slots.forEachIndexed { i, s ->
                    val on = focus == "slot:$i"
                    val shape = RoundedCornerShape(18.dp)
                    Column(
                        modifierOf("slot:$i").weight(1f)
                            .fireFocus(on, FireFocusKind.Grow, 18.dp, pal, animate)
                            .clip(shape)
                            .then(if (on) Modifier.background(pal.focusFill, shape) else Modifier.fireSolid(pal, shape))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val pic = RoundedCornerShape(12.dp)
                        Box(
                            Modifier.fillMaxWidth().height(96.dp).clip(pic)
                                .then(if (s.used) Modifier else Modifier.drawBehind {
                                    drawRoundRect(pal.line.copy(alpha = 0.9f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 6f))))
                                }),
                        ) { if (s.used) slotArt(i) }
                        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            BasicText("Slot ${s.number}", Modifier.weight(1f), style = fireText(14.sp, if (on) pal.onFocus else pal.text, FontWeight.SemiBold))
                            BasicText(s.sub, style = fireText(12.sp, if (on) pal.onFocusSub else pal.sub), maxLines = 1)
                        }
                    }
                }
            }
            BasicText("QUICK", style = fireCaps(pal.sub).copy(fontSize = 13.sp))
            quick.chunked(4).forEachIndexed { r, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEachIndexed { c, q ->
                        val i = r * 4 + c
                        val on = focus == "quick:$i"
                        val shape = RoundedCornerShape(18.dp)
                        Row(
                            modifierOf("quick:$i").weight(1f).height(64.dp)
                                .fireFocus(on, FireFocusKind.Grow, 18.dp, pal, animate)
                                .clip(shape)
                                .then(if (on) Modifier.background(pal.focusFill, shape) else Modifier.fireSolid(pal, shape))
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FireIcon(q.icon, if (on) pal.onFocusAccent else if (q.on) pal.accent else pal.sub.copy(alpha = 0.75f), size = 20.dp, stroke = 2f)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BasicText(q.label, style = fireText(14.sp, if (on) pal.onFocus else pal.text, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (q.on) FireEmberDot(true, pal, size = 6.dp)
                                    BasicText(q.value, style = fireText(12.sp, if (on) pal.onFocusSub else pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        FireBottomBar(pal, hints, band = true) // over the game: the hints have to stay readable
    }
}

/** How an on-screen control looks: round face buttons, pill shoulders and Start and Select, the D-pad cross. */
enum class CauldronTouchShape { Round, Pill, Cross }

/**
 * One on-screen control in the hint keys' style: outlined and see-through, its letter in the middle; [pressed] fills it
 * with the cream of focus. The letters and shapes are the same as the hint badges, so A looks like A everywhere.
 * Shown on touch only.
 */
@Composable
fun FireTouchControl(label: String, shape: CauldronTouchShape, pal: FirePal, modifier: Modifier = Modifier, pressed: Boolean = false, size: Dp = 64.dp) {
    val fill = if (pressed) pal.focusFill else pal.tint(Color(0x29FFE7CF))
    val edge = pal.tint(Color(0x73FFE7CF))
    val fg = if (pressed) pal.onFocus else pal.tint(Color(0xFFFFE7CF))
    when (shape) {
        CauldronTouchShape.Cross -> androidx.compose.foundation.Canvas(modifier.size(size)) {
            val u = this.size.width / 190f
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(70 * u, 10 * u); lineTo(120 * u, 10 * u); lineTo(120 * u, 70 * u); lineTo(180 * u, 70 * u); lineTo(180 * u, 120 * u)
                lineTo(120 * u, 120 * u); lineTo(120 * u, 180 * u); lineTo(70 * u, 180 * u); lineTo(70 * u, 120 * u); lineTo(10 * u, 120 * u)
                lineTo(10 * u, 70 * u); lineTo(70 * u, 70 * u); close()
            }
            drawPath(p, fill)
            drawPath(p, edge, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
        }
        else -> {
            val s = RoundedCornerShape(50)
            Box(
                modifier.then(if (shape == CauldronTouchShape.Round) Modifier.size(size) else Modifier.size(size * 1.6f, size * 0.6f))
                    .clip(s).background(fill, s).border(1.5.dp, if (pressed) Color.Transparent else edge, s),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(label, style = fireText(if (shape == CauldronTouchShape.Round) (size.value / 3 + 4).sp else 13.sp, fg, FontWeight.Bold), maxLines = 1)
            }
        }
    }
}

/**
 * A page of Cauldron's menu in the game (Picture, Controls, Core options), solid over the still game, as the canvas boards
 * FCauldronPicture, FCauldronControls and FCauldronCoreOptions show it: Cauldron's mark and the pages as tabs (L1 and R1
 * switch them) in the header with the game at the right, the settings at the left ([content]: plain rows, the list clipped
 * to its panel and faded at its edge), what the focused one does in the About panel at the right ([aboutWidth], 380 of the
 * canvas's 1280), and the hints.
 */
@Composable
fun FireCauldronMenuPage(
    title: String,
    sub: String,
    pal: FirePal,
    aboutTitle: String,
    aboutText: String,
    modifier: Modifier = Modifier,
    hints: List<FireHint> = listOf(FireHint("A", "Change"), FireHint("B", "Back to the menu")),
    /** 28 from the sides; 16 on compact screens. */
    side: Dp = 28.dp,
    /** The About panel; left out where the screen is too narrow for it beside the list. */
    about: Boolean = true,
    /** Under the description in the About panel (the Picture page's live picture of the game). */
    aboutExtra: (@Composable ColumnScope.() -> Unit)? = null,
    /** The pages as tabs, [active] the shown one; empty shows [title] in the serif instead. */
    tabs: List<FireTab> = emptyList(),
    active: Int = 0,
    tabModifier: (Int) -> Modifier = { Modifier },
    onKey: ((Int) -> Unit)? = null,
    aboutWidth: Dp = 380.dp,
    /** Shown in the middle of the list's panel instead of the list (a core without options). */
    empty: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize()) {
        FireHeader(side = side, right = { BasicText(sub, style = fireText(FireType.BODY, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis) }) {
            if (tabs.isEmpty()) {
                FireBrand(FireApp.Cauldron, title, pal)
            } else {
                FireMark(FireApp.Cauldron, pal, 34.dp, label = null)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FireHintKey("L1", pal, dim = true, size = FireSpec.HINT_KEY_COMPACT, onTap = onKey?.let { k -> { k(-1) } })
                    FireTabs(tabs, active, pal, focused = false, keys = false, tabModifier = tabModifier)
                    FireHintKey("R1", pal, dim = true, size = FireSpec.HINT_KEY_COMPACT, onTap = onKey?.let { k -> { k(1) } })
                }
            }
        }
        Row(Modifier.weight(1f).padding(horizontal = side, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
            val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
            Box(Modifier.weight(1f).fillMaxHeight().fireSolid(pal, shape).clip(shape)) {
                if (empty != null) {
                    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically), content = empty)
                } else {
                    // the list is cut off at the panel and fades out over its lowest edge, never hard
                    Column(
                        Modifier.fillMaxSize().fireBarFade().verticalScroll(rememberScrollState()).padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = FireSpec.EDGE),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        content = content,
                    )
                }
            }
            if (about) FireAboutPanel(aboutTitle, aboutText, pal, Modifier.width(aboutWidth), solid = true, extra = aboutExtra)
        }
        FireBottomBar(pal, hints, side = side, band = true) // over the game: the hints have to stay readable
    }
}
