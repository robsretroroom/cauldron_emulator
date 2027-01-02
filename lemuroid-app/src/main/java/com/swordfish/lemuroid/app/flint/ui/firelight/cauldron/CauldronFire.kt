package com.swordfish.lemuroid.app.flint.ui.firelight.cauldron

import androidx.compose.ui.graphics.addOutline
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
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
val CauldronSetupSteps = listOf("Welcome", "Games", "Artwork", "Look", "Done")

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
                                BasicText("Continue", style = fireText(FireType.HINT, if (focused == 0) pal.onFocusSub else pal.sub, FontWeight.SemiBold))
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
                                BasicText(r.whenPlayed, style = fireText(FireType.CAPS, if (on) pal.onFocusSub else pal.sub), maxLines = 1)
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
        FireBottomBar(pal, hints, left = { FireHintItem(FireHint("L2/R2", "Letter"), pal) })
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
                    BasicText(played.uppercase(), style = fireCaps(pal.sub))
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
            BasicText("SAVES", style = fireCaps(pal.sub))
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
                            BasicText("Slot ${s.number}", Modifier.weight(1f), style = fireText(FireType.HINT, if (on) pal.onFocus else pal.text, FontWeight.SemiBold))
                            BasicText(s.sub, style = fireText(FireType.CAPS, if (on) pal.onFocusSub else pal.sub), maxLines = 1)
                        }
                    }
                }
            }
            BasicText("QUICK", style = fireCaps(pal.sub))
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
                                BasicText(q.label, style = fireText(FireType.HINT, if (on) pal.onFocus else pal.text, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (q.on) FireEmberDot(true, pal, size = 6.dp)
                                    BasicText(q.value, style = fireText(FireType.CAPS, if (on) pal.onFocusSub else pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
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

/**
 * The three looks of Cauldron's on-screen controls (the guide's "On-screen controls (Cauldron)", boards "On-screen
 * controls" and "On-screen controls, all parts"): one setting for all games. The shapes are the same in all three; only
 * fill, edge and letters change. The style never changes a part's place or size.
 */
/** The on-screen buttons' three styles; shown as Dark, Light and Outline (named by what they look like). The keys stay as saved. */
enum class CauldronPadStyle(val key: String, val title: String) {
    /** Dark warm glass, a soft edge, cream letters: hides the least of the game. The default. */
    Glass("glass", "Glass"),
    /** The hint bar's light keys with dark letters. */
    Keys("keys", "Hint keys"),
    /** An even 2.5 line, see-through. */
    Outline("outline", "Outlined"),
    ;

    companion object {
        fun of(key: String?): CauldronPadStyle = values().firstOrNull { it.key == key } ?: Glass
    }
}

/** One style's colours, through the palette's tint so they follow the accent (the guide: no warm colour of a part's own). */
class CauldronPadLook(
    val fill: Color,
    val edge: Color,
    val edgeWidth: Dp,
    val ink: Color,
    /** A stick's room: lighter than its knob in Hint keys, so the knob stands out. */
    val baseFill: Color,
    val baseEdge: Color,
    val baseEdgeWidth: Dp,
    /** Pressed: cream with the focus glow; in Hint keys, which are light already, dark brown with cream letters. */
    val pressFill: Color,
    val pressInk: Color,
    val ring: Color,
    val glow: Color,
)

fun cauldronPadLook(style: CauldronPadStyle, pal: FirePal): CauldronPadLook {
    val cream = pal.tint(Color(0xFFFFF1E2))
    return when (style) {
        CauldronPadStyle.Glass ->
            CauldronPadLook(
                pal.tint(Color(0x9E1C0E08)), pal.tint(Color(0x6BFFD6AA)), 1.5.dp, cream,
                pal.tint(Color(0x9E1C0E08)), pal.tint(Color(0x6BFFD6AA)), 1.5.dp,
                pal.focusFill, pal.onFocus, pal.ring, pal.glow,
            )
        CauldronPadStyle.Keys ->
            CauldronPadLook(
                pal.tint(Color(0xD9FFE7CF)), Color.Transparent, 0.dp, pal.tint(Color(0xFF3A1A08)),
                pal.tint(Color(0x52FFE7CF)), pal.tint(Color(0x99FFE7CF)), 2.dp,
                pal.tint(Color(0xFF2A1208)), cream, pal.ring, pal.glow,
            )
        CauldronPadStyle.Outline ->
            CauldronPadLook(
                pal.tint(Color(0x26140A06)), pal.tint(Color(0xE0FFE7CF)), 2.5.dp, cream,
                pal.tint(Color(0x26140A06)), pal.tint(Color(0xE0FFE7CF)), 2.5.dp,
                pal.focusFill, pal.onFocus, pal.ring, pal.glow,
            )
    }
}

/** The focus glow round a pressed part, outside its edge only (the kit's GLOW), drawn behind it. */
private fun Modifier.padGlow(
    on: Boolean,
    look: CauldronPadLook,
    shape: androidx.compose.ui.graphics.Shape,
): Modifier =
    if (!on) {
        this
    } else {
        this.drawBehind {
            val outline = shape.createOutline(size, layoutDirection, this)
            val paint =
                android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = look.glow.toArgb()
                    maskFilter = android.graphics.BlurMaskFilter(FireSpec.GLOW.toPx(), android.graphics.BlurMaskFilter.Blur.NORMAL)
                }
            drawIntoCanvas { c ->
                val path = androidx.compose.ui.graphics.Path().apply { addOutline(outline) }
                c.nativeCanvas.drawPath(path.asAndroidPath(), paint)
            }
        }
    }

/**
 * A round or pill-shaped on-screen button: [label] in bold, or [icon] (a one-colour drawable, tinted with the letters), or
 * both side by side (Coin). Pressed: [CauldronPadLook.pressFill] with the ring and the focus glow.
 */
@Composable
fun CauldronPadKey(
    look: CauldronPadLook,
    round: Boolean,
    pressed: Boolean,
    width: Dp,
    height: Dp,
    label: String? = null,
    icon: androidx.compose.ui.graphics.painter.Painter? = null,
) {
    val shape = RoundedCornerShape(50)
    val ink = if (pressed) look.pressInk else look.ink
    Row(
        Modifier.size(width, height)
            .padGlow(pressed, look, shape)
            .clip(shape)
            .background(if (pressed) look.pressFill else look.fill, shape)
            .then(
                if (pressed) {
                    Modifier.border(2.dp, look.ring, shape)
                } else if (look.edgeWidth > 0.dp) {
                    Modifier.border(look.edgeWidth, look.edge, shape)
                } else {
                    Modifier
                },
            ),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val textSize = if (round) (minOf(width, height).value * if ((label?.length ?: 0) > 2) 0.24f else 0.36f).sp else (height.value * if ((label?.length ?: 0) > 2) 0.34f else 0.4f).sp
        if (icon != null) {
            androidx.compose.foundation.Image(
                icon,
                null,
                Modifier.size(minOf(width, height) * if (round) 0.44f else 0.5f),
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(ink),
            )
        }
        if (label != null) BasicText(label, style = fireText(textSize, ink, FontWeight.Bold), maxLines = 1)
    }
}

/** The rounded D-pad with an arrow in each arm; the pressed arm ([dir], the held direction) lights up. */
@Composable
fun CauldronPadCross(
    look: CauldronPadLook,
    dir: androidx.compose.ui.geometry.Offset,
    size: Dp,
) {
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val w = this.size.width
        val c = w / 2
        val a = w * 0.42f
        val l = w * 0.5f - 1.dp.toPx()
        val r = w * 0.1f
        fun arm(x0: Float, y0: Float, x1: Float, y1: Float) = androidx.compose.ui.geometry.RoundRect(x0, y0, x1, y1, androidx.compose.ui.geometry.CornerRadius(r))
        val cross =
            androidx.compose.ui.graphics.Path().apply {
                addRoundRect(arm(c - a / 2, c - l, c + a / 2, c + l))
                op(this, androidx.compose.ui.graphics.Path().apply { addRoundRect(arm(c - l, c - a / 2, c + l, c + a / 2)) }, androidx.compose.ui.graphics.PathOperation.Union)
            }
        val any = dir != androidx.compose.ui.geometry.Offset.Zero
        if (any) {
            val paint =
                android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = look.glow.toArgb()
                    maskFilter = android.graphics.BlurMaskFilter(FireSpec.GLOW.toPx(), android.graphics.BlurMaskFilter.Blur.NORMAL)
                }
            drawIntoCanvas { it.nativeCanvas.drawPath(cross.asAndroidPath(), paint) }
        }
        drawPath(cross, look.fill)
        if (look.edgeWidth > 0.dp) drawPath(cross, look.edge, style = androidx.compose.ui.graphics.drawscope.Stroke(look.edgeWidth.toPx()))
        // the pressed arms, from the centre out
        val arms =
            listOf(
                Triple(dir.y < -0.3f, arm(c - a / 2, c - l, c + a / 2, c), 0f),
                Triple(dir.y > 0.3f, arm(c - a / 2, c, c + a / 2, c + l), 180f),
                Triple(dir.x < -0.3f, arm(c - l, c - a / 2, c, c + a / 2), -90f),
                Triple(dir.x > 0.3f, arm(c, c - a / 2, c + l, c + a / 2), 90f),
            )
        arms.forEach { (on, rr, _) -> if (on) drawPath(androidx.compose.ui.graphics.Path().apply { addRoundRect(rr) }, look.pressFill) }
        val tip = w * 0.17f
        val chev = w * 0.05f
        listOf(
            Triple(androidx.compose.ui.geometry.Offset(c, c - l + tip), 0f, arms[0].first),
            Triple(androidx.compose.ui.geometry.Offset(c, c + l - tip), 180f, arms[1].first),
            Triple(androidx.compose.ui.geometry.Offset(c - l + tip, c), -90f, arms[2].first),
            Triple(androidx.compose.ui.geometry.Offset(c + l - tip, c), 90f, arms[3].first),
        ).forEach { (o, deg, on) ->
            rotate(deg, o) {
                val pth =
                    androidx.compose.ui.graphics.Path().apply {
                        moveTo(o.x - chev, o.y + chev * 0.6f)
                        lineTo(o.x, o.y - chev * 0.6f)
                        lineTo(o.x + chev, o.y + chev * 0.6f)
                    }
                drawPath(pth, if (on) look.pressInk else look.ink, style = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.022f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            }
        }
    }
}

/** A stick's room, behind its knob (the knob is a [CauldronPadKey] that follows the thumb). */
@Composable
fun CauldronPadStickBase(look: CauldronPadLook) {
    Box(
        Modifier.fillMaxSize().clip(CircleShape).background(look.baseFill, CircleShape)
            .then(if (look.baseEdgeWidth > 0.dp) Modifier.border(look.baseEdgeWidth, look.baseEdge, CircleShape) else Modifier),
    )
}

/** N64's C-buttons: four small round arrow buttons around a C; the one held ([dir]) is pressed. */
@Composable
fun CauldronPadCButtons(
    look: CauldronPadLook,
    pal: FirePal,
    dir: androidx.compose.ui.geometry.Offset,
) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val d = maxWidth * 0.34f
        @Composable
        fun one(
            align: Alignment,
            deg: Float,
            on: Boolean,
        ) = Box(Modifier.align(align)) {
            Box(contentAlignment = Alignment.Center) {
                CauldronPadKey(look, round = true, pressed = on, width = d, height = d)
                androidx.compose.foundation.Canvas(Modifier.size(d * 0.4f)) {
                    rotate(deg) {
                        val w = size.width
                        val pth =
                            androidx.compose.ui.graphics.Path().apply {
                                moveTo(w * 0.15f, w * 0.65f)
                                lineTo(w * 0.5f, w * 0.3f)
                                lineTo(w * 0.85f, w * 0.65f)
                            }
                        drawPath(pth, if (on) look.pressInk else look.ink, style = androidx.compose.ui.graphics.drawscope.Stroke(w * 0.14f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                    }
                }
            }
        }
        one(Alignment.TopCenter, 0f, dir.y < -0.3f)
        one(Alignment.BottomCenter, 180f, dir.y > 0.3f)
        one(Alignment.CenterStart, -90f, dir.x < -0.3f)
        one(Alignment.CenterEnd, 90f, dir.x > 0.3f)
        BasicText("C", Modifier.align(Alignment.Center), style = fireText((maxWidth.value * 0.13f).sp, pal.tint(Color(0xFFFFE7CF)), FontWeight.Bold))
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
    /** The bar stands also while it has no hint: a window that waits for a button has none. */
    bar: Boolean = hints.isNotEmpty(),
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
    /** The L1 and R1 keys beside the tabs, by the rule of the button hints; a tap on one turns the page ([onKey]). */
    keys: Boolean = true,
    onKey: ((Int) -> Unit)? = null,
    /** The highlight slides to the new tab. */
    animate: Boolean = true,
    aboutWidth: Dp = 248.dp,
    /** Shown in the middle of the list's panel instead of the list (a core without options). */
    empty: (@Composable ColumnScope.() -> Unit)? = null,
    /** The clock and the battery at the right of the header. */
    status: @Composable RowScope.() -> Unit = {},
    /** A finger's way back, as on the settings pages: a round button in place of the mark. For a narrow screen without a controller. */
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize()) {
        // as Hearth's settings and the board: the mark and the page's name in the serif with the game beside it, the clock
        // at the right; the pages as tabs on their own row under it
        FireHeader(side = side, right = { status() }) {
            if (onBack == null) {
                FireBrand(FireApp.Cauldron, title, pal, sub = sub)
            } else {
                FireScreenTitle(title, pal, onBack = onBack, animate = animate)
                // on the title's baseline, and cut where the screen ends
                BasicText(sub, Modifier.weight(1f).padding(start = 2.dp, top = 8.dp), style = fireText(FireType.BODY, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (tabs.isNotEmpty()) {
            FireTabs(tabs, active, pal, Modifier.padding(start = side, end = side, bottom = 6.dp), focused = false, keys = keys, animate = animate, tabModifier = tabModifier, onL1 = onKey?.let { { it(-1) } }, onR1 = onKey?.let { { it(1) } })
        }
        Row(Modifier.weight(1f).padding(start = side, end = side, top = 6.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val shape = RoundedCornerShape(FireSpec.CARD_RADIUS)
            Box(Modifier.weight(1f).fillMaxHeight().fireSolid(pal, shape).clip(shape)) {
                if (empty != null) {
                    Column(Modifier.fillMaxSize().padding(horizontal = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically), content = empty)
                } else {
                    // where more of the list lies its edge fades, never cut hard
                    val at = rememberScrollState()
                    Column(
                        Modifier.fillMaxSize().fireListFade(at).verticalScroll(at).padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = FireSpec.EDGE),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        content = content,
                    )
                }
            }
            if (about) FireAboutPanel(aboutTitle, aboutText, pal, Modifier.width(aboutWidth), solid = true, extra = aboutExtra)
        }
        // over the game: the hints have to stay readable. Without any (a phone without a controller) the page reaches down
        // without hints a window lies over it, whose dimmed layer shows no edge above the bar
        if (bar) FireBottomBar(pal, hints, side = side, band = hints.isNotEmpty())
    }
}
