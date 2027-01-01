package com.swordfish.lemuroid.app.flint.ui

import com.swordfish.lemuroid.app.flint.ui.firelight.FireMark
import com.swordfish.lemuroid.app.flint.ui.firelight.fireBarFade
import com.swordfish.lemuroid.app.flint.ui.firelight.FireType
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSolid
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import android.view.InputDevice
import android.view.KeyEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.FlintState
import kotlinx.coroutines.launch

/**
 * The first-time tour, built like Hearth's: Welcome, Your systems, A game, While you play, and an end card.
 * It runs once after the setup and again from Settings, System. With an empty library it runs on demo games that
 * exist only on screen (see [DemoLibrary]) and ends with "Now add your games".
 */
const val TOUR_STEPS = 5

/** The room the card about a game needs above or below it, and how narrow it may get beside it. */
private val CARD_ROOM = 225.dp
private val CARD_LEAST = 240.dp

/** Where the parts the tour points at are on screen, by name ("tabs", "game", "hints"), in window coordinates. */
object TourTargets {
    val map = mutableStateMapOf<String, Rect>()

    /** What the open card points at, in window coordinates. */
    var shown: Rect? = null
}

/** Marks a part of the screen the tour can point at. */
fun Modifier.tourTarget(key: String): Modifier = this.onGloballyPositioned { TourTargets.map[key] = it.boundsInWindow() }

/** The button that opens the pause menu on the connected controller, as Cauldron's default shortcut picks it. */
fun pauseButtons(ctx: android.content.Context): String {
    var pads = 0
    var sticks = false
    for (id: Int in (InputDevice.getDeviceIds() ?: IntArray(0))) {
        val d: InputDevice = InputDevice.getDevice(id) ?: continue
        if ((d.sources and InputDevice.SOURCE_GAMEPAD) != InputDevice.SOURCE_GAMEPAD) continue
        pads++
        val has: BooleanArray? = d.hasKeys(KeyEvent.KEYCODE_BUTTON_THUMBL, KeyEvent.KEYCODE_BUTTON_THUMBR)
        if (has != null && has.all { b -> b }) sticks = true
    }
    if (pads == 0) return "the menu button on the screen"
    return if (sticks) "[L3] + [R3]" else "[Select] + [Start]"
}

/** The card's text with the buttons named as in Hearth's tour: [L1] becomes the word L1, a little stronger than the text. */
@Composable
private fun keyText(s: String): androidx.compose.ui.text.AnnotatedString {
    val f = LocalFire.current
    val ctx = LocalContext.current
    return buildAnnotatedString {
        var i = 0
        val re = Regex("\\[([^\\]]+)\\]")
        for (m in re.findAll(s)) {
            append(s.substring(i, m.range.first))
            // as Hearth's tour: the button's name as a word of the text, only a little stronger
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = f.text)) { append(com.swordfish.lemuroid.app.flint.ButtonLetters.shown(ctx, m.groupValues[1])) }
            i = m.range.last + 1
        }
        append(s.substring(i))
    }
}

/**
 * The tour over the library, as the approved tour boards (Hearth's tour): the screen dims; the item a card explains keeps
 * a hole 12 larger than itself, with its own focus glow and no ring of its own (the tabs on card 2, the first game on card
 * 3); cards 1, 4 and 5 stand in the middle. Start ends the tour on every card, and the hints say so, except on a last card whose button
 * only does the same.
 */
@Composable
fun TourOverlay(
    st: FlintState,
    step: Int,
    demo: Boolean,
) {
    val ctx = LocalContext.current
    val f = LocalFire.current
    val density = LocalDensity.current
    val compact = LocalCompact.current
    val showcase = FlintPrefs.libraryStyle(ctx) == 1
    var origin by remember { mutableStateOf(Offset.Zero) }
    var cardH by remember { mutableStateOf(0) }

    fun close() {
        FlintPrefs.setTourDone(ctx, true)
        st.tour = null
    }
    PadEffect {
        if (it == com.swordfish.lemuroid.app.flint.Pad.START) {
            // a moment later, so the library behind it never takes the same press for opening its menu
            st.scope.launch {
                com.swordfish.lemuroid.app.flint.Sounds.back()
                close()
            }
        }
    }

    val key =
        when (step) {
            1 -> "tabs"
            2 -> "game"
            else -> null
        }
    // the tabs are a pill, a game has the covers' corners
    val corner = if (step == 1) 20.dp else 14.dp

    BoxWithConstraints(
        Modifier.fillMaxSize()
            .onGloballyPositioned { origin = it.positionInWindow() }
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        // the card: 400 wide; under the tabs, beside the first game, in the middle without a hole
        val fullW = minOf(com.swordfish.lemuroid.app.flint.ui.firelight.FireTourSpec.CARD_WIDTH, maxWidth - 32.dp)
        val edge = with(density) { 16.dp.toPx() }
        val gap = with(density) { (com.swordfish.lemuroid.app.flint.ui.firelight.FireTourSpec.HOLE + 12.dp).toPx() }
        val barPx = with(density) { FireSpec.BAR.toPx() }
        fun at(name: String) = TourTargets.map[name]?.translate(-origin.x, -origin.y)
        val named = key?.let { at(it) }
        // On 4:3 and square screens a card of 400 fits nowhere around the game: then it is as narrow as the room beside it, with fewer
        // words. The wide Continue card leaves no room at all, so there the cover beside it is the game.
        val fullPx = with(density) { fullW.toPx() }
        val high = with(density) { CARD_ROOM.toPx() }
        val tight = step == 2 && named != null && named.right + gap + fullPx >= wPx - edge && named.bottom + gap + high >= hPx - barPx && named.top - gap - high < 8
        val least = with(density) { CARD_LEAST.toPx() }
        val roomRight = if (tight) wPx - edge - gap - named!!.right else 0f
        val beside = if (tight && roomRight < least) at("game beside")?.takeIf { it.left >= named!!.right && it.left - gap - edge >= least } else null
        val narrow = tight && (beside != null || roomRight >= least)
        val target = beside ?: named
        val cardWPx = if (!narrow) fullPx else minOf(fullPx, if (beside != null) beside.left - gap - edge else roomRight)
        val cardW = with(density) { cardWPx.toDp() }
        androidx.compose.runtime.SideEffect { TourTargets.shown = target?.translate(origin.x, origin.y) }
        com.swordfish.lemuroid.app.flint.ui.firelight.FireTourVeil(f, target, corner)
        val x: Float
        val y: Float
        when {
            target == null -> {
                x = (wPx - cardWPx) / 2
                y = ((hPx - barPx - cardH) / 2).coerceAtLeast(8f)
            }
            beside != null -> {
                x = target.left - gap - cardWPx
                y = (target.top - with(density) { 14.dp.toPx() }).coerceIn(8f, (hPx - barPx - cardH).coerceAtLeast(8f))
            }
            step == 2 && (narrow || target.right + gap + cardWPx < wPx - edge) -> {
                x = target.right + gap
                y = (target.top - with(density) { 14.dp.toPx() }).coerceIn(8f, (hPx - barPx - cardH).coerceAtLeast(8f))
            }
            target.bottom + gap + cardH < hPx - barPx -> {
                x = target.left.coerceAtMost(wPx - cardWPx - edge).coerceAtLeast(edge)
                y = target.bottom + gap
            }
            target.top - gap - cardH >= 8 -> {
                x = target.left.coerceAtMost(wPx - cardWPx - edge).coerceAtLeast(edge)
                y = target.top - gap - cardH
            }
            // fits neither under nor over the part (a phone held upright): at the bottom, above the hints
            else -> {
                x = (wPx - cardWPx) / 2
                y = (hPx - barPx - cardH - edge).coerceAtLeast(8f)
            }
        }
        Box(
            Modifier.offset { IntOffset(x.toInt(), y.toInt()) }.width(cardW)
                .onSizeChanged { cardH = it.height }
                .holdFocus(step).focusGroup(),
        ) {
            androidx.compose.runtime.CompositionLocalProvider(LocalNoGlass provides true) { TourCard(st, step, demo, showcase, narrow, onClose = ::close) }
        }
        // the hints over the veil: Start skips the tour
        if (showHints()) {
            // the library's own hints don't show through: the tour's bar stands on the room's colour, the whole width
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(f.bg)) {
                com.swordfish.lemuroid.app.flint.ui.firelight.FireBottomBar(
                    f,
                    // the last card's "Start playing" only ends the tour, so there is no hint for it there (Start still does)
                    // A is always "Next"; only the last card names what it does there
                    fireHints(listOf("A" to (if (step < TOUR_STEPS - 1) "Next" else if (demo) "Look for new games" else "Start playing"), "B" to "Back") + (if (step == TOUR_STEPS - 1 && !demo) emptyList() else listOf("Start" to "Skip tour"))),
                    side = sidePad(),
                    // a solid band over the library's own hints, so the two never show through each other
                    band = true,
                )
            }
        }
    }
}

@Composable
private fun TourCard(
    st: FlintState,
    step: Int,
    demo: Boolean,
    showcase: Boolean,
    /** Little room beside the game: fewer words. */
    narrow: Boolean,
    onClose: () -> Unit,
) {
    val ctx = LocalContext.current
    val f = LocalFire.current
    val next = rememberAutoFocus(step)
    // without the hints there is no "Start Skip tour" to tap
    val byTouch = !showHints()
    // the wording follows whether a controller is in use, not the screen width (as in Hearth)
    val pad = LocalController.current
    val (title, body, badge) =
        when (step) {
            0 ->
                Triple(
                    "Welcome to Cauldron",
                    (if (demo) "Your library is empty, so this tour uses sample games marked Demo. " else "") +
                        "Four short cards show the buttons that matter. You can see this tour again in Settings, System.",
                    null,
                )
            1 ->
                Triple(
                    "Your systems",
                    (if (pad) "[L1] and [R1] move between Favorites, Recent and each system. " else "Tap a tab for Favorites, Recent or a system; swipe the row for more. ") +
                        (if (demo) "Your own systems appear here once you add games." else if (pad) "A tap on a tab works too. Hold a system's tab for its platform settings." else "Hold a system's tab for its platform settings."),
                    if (demo) "Demo" else null,
                )
            2 ->
                Triple(
                    "A game",
                    when {
                        pad && showcase && FlintPrefs.gamePageFirst(ctx) ->
                            "[A] opens its page: background, logo, Continue or Start fresh. [X] opens its menu, [Y] marks a favorite. The game you played last comes first."
                        narrow && pad -> "[A] plays it. [X] opens its menu. [Y] marks a favorite. [L2] and [R2] jump by letter."
                        narrow -> "Tap a game to pick it, tap it again to play. Hold it for its menu."
                        pad -> "[A] plays it. [X] opens its menu: how it plays, artwork, hide, delete saves. [Y] marks a favorite. [L2] and [R2] jump by letter."
                        showcase && FlintPrefs.gamePageFirst(ctx) ->
                            "Tap a game to pick it, tap it again for its page: background, logo, Continue or Start fresh. Hold it for its menu. The game you played last comes first."
                        else -> "Tap a game to pick it, tap it again to play. Hold it for its menu: how it plays, artwork, hide, delete saves."
                    },
                    if (demo) "Demo" else null,
                )
            3 ->
                Triple(
                    "While you play",
                    if (pad) {
                        pauseButtons(ctx).replaceFirstChar { it.uppercase() } + " pauses a game (on the touch screen, the menu button). Save to a slot or load one; " +
                            "[Select] right after a load undoes it. Cauldron saves by itself when you leave, and Continue starts from there."
                    } else {
                        "The menu button on the screen pauses a game. Save to a slot or load one; tap the note that appears right after a load to undo it. " +
                            "Cauldron saves by itself when you leave, and Continue starts from there."
                    },
                    null,
                )
            else ->
                if (demo) {
                    Triple("Now add your games", "Copy your games into one folder per system, like snes or psx, then look for them. The demo games disappear now.", null)
                } else {
                    Triple(
                        "You\u2019re set",
                        (if (pad) "After the tour, [Start] opens the menu, the magnifier searches every system, and Settings has the rest. " else "Menu has the view, sorting and Settings; Search looks through every system. ") +
                            "Using Hearth? Settings, Hearth shares favorites and hidden games between the two.",
                        null,
                    )
                }
        }
    // the kit's tour card (FireTourCard), with the buttons in the text as small keys: solid, 400 wide, "2 OF 5" and five embers
    Column(
        Modifier.fillMaxWidth().fireSolid(f, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.text.BasicText("${step + 1} OF $TOUR_STEPS", Modifier.weight(1f), style = com.swordfish.lemuroid.app.flint.ui.firelight.fireCaps(f.accentText))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(TOUR_STEPS) { i -> com.swordfish.lemuroid.app.flint.ui.firelight.FireEmberDot(i <= step, f, size = 6.dp) } }
        }
        if (step == 0) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CauldronMark(64.dp) }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.foundation.text.BasicText(title, style = fireTitle(FireType.CARD_TITLE, f.text))
            if (badge != null) Pill(badge)
        }
        androidx.compose.foundation.text.BasicText(keyText(body), style = com.swordfish.lemuroid.app.flint.ui.firelight.fireText(FireType.BODY, f.sub).copy(lineHeight = 23.sp))
        if (step == TOUR_STEPS - 1 && demo) {
            val folder = com.swordfish.lemuroid.app.flint.ui.FolderActions.currentFolder(st) ?: "Hearth/Roms"
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(f.text.copy(alpha = 0.08f)).padding(horizontal = 12.dp, vertical = 10.dp)) {
                Label("Games: $folder/<system>", size = FireType.SMALL, maxLines = 2)
                Label("BIOS files: Roms/bios", size = FireType.SMALL)
            }
        }
        if (step == TOUR_STEPS - 1 && demo) {
            // two long names: below each other where one row is too narrow for both (a phone held upright, the Classic)
            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
            androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HButton({
                    onClose()
                    FolderActions.createHearthFolders(st)
                }, label = "Make Hearth\u2019s folders", kind = BtnKind.Quiet)
                HButton({
                    onClose()
                    FolderActions.rescan(st)
                }, focusRequester = next, label = "Look for new games", kind = BtnKind.Primary)
            }
        } else {
            val skip: @Composable () -> Unit = { HButton({ onClose() }, label = "Skip tour", kind = BtnKind.Quiet, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back) }
            TourButtons(
                left = {
                    if (step > 0) HButton({ st.tour = step - 1 }, label = "Back", kind = BtnKind.Quiet, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
                    // the last card's "Start playing" only ends the tour, as this would
                    if (byTouch && step < TOUR_STEPS - 1) skip()
                },
            ) {
                HButton({
                    if (step == TOUR_STEPS - 1) {
                        onClose()
                    } else {
                        st.tour = step + 1
                    }
                }, focusRequester = next, label = if (step == TOUR_STEPS - 1) "Start playing" else "Next", kind = BtnKind.Primary)
            }
        }
        // both buttons of the last card start something, so leaving gets a button of its own
        if (byTouch && step == TOUR_STEPS - 1 && demo) HButton({ onClose() }, label = "Skip tour", kind = BtnKind.Quiet, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
    }
}

/** A card's buttons (the guide): "Back" with "Skip tour" right beside it, [main] at the far right; where they don't fit in one line [main] stands alone below, at the right. */
@Composable
private fun TourButtons(
    left: @Composable () -> Unit,
    main: @Composable () -> Unit,
) = androidx.compose.ui.layout.Layout(contents = listOf(left, main), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) { (l, m), c ->
    val gap = 10.dp.roundToPx()
    val loose = c.copy(minWidth = 0, minHeight = 0)
    val some = l.map { it.measure(loose) }
    val last = m.map { it.measure(loose) }
    val row = some.sumOf { it.width } + gap * (some.size - 1).coerceAtLeast(0)
    val end = last.sumOf { it.width }
    val one = some.isEmpty() || row + gap + end <= c.maxWidth
    val high = some.maxOfOrNull { it.height } ?: 0
    val lastHigh = last.maxOfOrNull { it.height } ?: 0
    layout(c.maxWidth, if (one) maxOf(high, lastHigh) else high + gap + lastHigh) {
        val line = if (one) maxOf(high, lastHigh) else high
        var x = 0
        some.forEach { it.placeRelative(x, (line - it.height) / 2); x += it.width + gap }
        last.forEach { it.placeRelative(c.maxWidth - end, if (one) (line - it.height) / 2 else high + gap) }
    }
}

// ---------- demo library: made-up games, on screen only ----------

private val demoGames =
    listOf(
        Triple("Sample Quest", Color(0xFF6B4E9B), Color(0xFF2B2350)), Triple("Pixel Racer", Color(0xFF2E7D8C), Color(0xFF16323A)),
        Triple("Star Drifter", Color(0xFFB5654A), Color(0xFF3A1F1A)), Triple("Castle Run", Color(0xFF5E8C3A), Color(0xFF1F3318)),
        Triple("Moon Patrol X", Color(0xFF8C6A2E), Color(0xFF33260F)), Triple("Tiny Knights", Color(0xFF3A5E8C), Color(0xFF172536)),
        Triple("Neon Ball", Color(0xFF8C3A6A), Color(0xFF351628)),
    )

/** What the library shows behind the tour when it is empty: a few systems and seven Demo covers. Never saved, never started. */
@Composable
fun DemoLibrary() {
    val f = LocalFire.current
    val compact = LocalCompact.current
    val systems = listOf("SNES" to 4, "GBA" to 2, "PSX" to 1).map { (t, n) -> com.swordfish.lemuroid.app.flint.ui.firelight.FireScrollTab(t, t, n) }

    // the library's own row of tabs, only to be looked at
    @Composable
    fun DemoTabs() =
        com.swordfish.lemuroid.app.flint.ui.firelight.FireScrollTabs(
            systems, "SNES", f, Modifier.tourTarget("tabs"),
            maxWidth = if (compact) null else com.swordfish.lemuroid.app.flint.ui.firelight.FireScrollTabsSpec.MAX_WIDTH,
            keys = showHints(), animate = false,
        )
    Frame(
        "Cauldron",
        emptyList(),
        headerCenter = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FireMark(com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Cauldron, f, 34.dp, label = null)
                Spacer(Modifier.width(12.dp))
                if (compact && !upright()) {
                    androidx.compose.foundation.text.BasicText("Cauldron", style = fireTitle(FireType.CARD_TITLE, f.text), maxLines = 1)
                } else {
                    DemoTabs()
                }
            }
        },
        bar = {
            // the real library's bar, here just for show
            LibraryBar(listOf("A" to "Play", "X" to "Options", "Y" to "Favorite", "Start" to "Menu"), {}, {}, {})
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            if (compact && !upright()) Box(Modifier.padding(horizontal = 12.dp)) { DemoTabs() }
            // the library's own grid
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                coverColumns(),
                Modifier.weight(1f).fillMaxWidth().fireBarFade(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = sidePad(), vertical = FireSpec.EDGE),
                horizontalArrangement = Arrangement.spacedBy(coverGap()),
                verticalArrangement = Arrangement.spacedBy(FireSpec.GAP),
                userScrollEnabled = false,
            ) {
                items(demoGames.size) { i ->
                    val (t, a, b) = demoGames[i]
                    com.swordfish.lemuroid.app.flint.ui.firelight.FireCover(
                        t, f, false,
                        Modifier.fillMaxWidth().aspectRatio(LocalCoverRatio.current).then(if (i == 0) Modifier.tourTarget("game") else Modifier),
                        animate = false,
                        art = {
                            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(a, b))))
                            Box(Modifier.padding(8.dp).clip(RoundedCornerShape(50)).background(f.solid).padding(horizontal = 9.dp, vertical = 3.dp)) {
                                Label("DEMO", size = FireType.CAPS, color = f.text, weight = FontWeight.SemiBold, maxLines = 1)
                            }
                        },
                    )
                }
            }
        }
    }
}

// ---------- one-time tips ----------

/** A small card at the bottom, shown once: a title, one line, Later and one action. */
@Composable
fun TipBar(
    title: String,
    body: String,
    action: String,
    onLater: () -> Unit,
    onAction: () -> Unit,
) {
    val p = LocalPal.current
    val compact = LocalCompact.current
    // 12 above whatever bar is there, measured as for a message: some pages end at the bar, others go on below it. On a solid card: one look for
    // every overlay
    var end by remember { mutableStateOf(0f) }
    val top = BarAt.top
    val below = if (top == null) 0.dp else with(androidx.compose.ui.platform.LocalDensity.current) { (end - top).toDp() }
    val air = (below + com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec.EDGE).coerceAtLeast(0.dp)
    androidx.compose.runtime.CompositionLocalProvider(LocalNoGlass provides true) { Box(Modifier.onGloballyPositioned { end = it.positionInWindow().y + it.size.height }.fillMaxSize().padding(bottom = air, start = 16.dp, end = 16.dp), contentAlignment = Alignment.BottomCenter) {
        val card = Modifier.widthIn(max = 640.dp).fillMaxWidth()
            .clip(RoundedCornerShape(18.dp)).fireSolid(com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
        if (compact) {
            // a narrow phone: the text gets the whole width, the buttons go underneath
            Column(card, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Label(title, size = FireType.ROW, weight = FontWeight.SemiBold, maxLines = 2)
                SubLabel(body, size = FireType.BODY, maxLines = 4)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    HButton(onLater, label = "Later", kind = BtnKind.Quiet, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
                    HButton(onAction, label = action, kind = BtnKind.Primary)
                }
            }
        } else {
            Row(card, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Label(title, size = FireType.ROW, weight = FontWeight.SemiBold, maxLines = 2)
                    SubLabel(body, size = FireType.BODY, maxLines = 3)
                }
                HButton(onLater, label = "Later", kind = BtnKind.Quiet, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
                HButton(onAction, label = action, kind = BtnKind.Primary)
            }
        }
    } }
}
