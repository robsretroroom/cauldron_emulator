package com.swordfish.lemuroid.app.flint.ui

import com.swordfish.lemuroid.app.flint.ui.firelight.fireSolid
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

/**
 * The first-time tour, built like Hearth's: Welcome, Your systems, A game, While you play, and an end card.
 * It runs once after the setup and again from Settings, System. With an empty library it runs on demo games that
 * exist only on screen (see [DemoLibrary]) and ends with "Now add your games".
 */
const val TOUR_STEPS = 5

/** Where the parts the tour points at are on screen, by name ("tabs", "game", "hints"), in window coordinates. */
object TourTargets {
    val map = mutableStateMapOf<String, Rect>()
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

/** Text with [X]-style key names drawn as small key chips. */
@Composable
private fun keyText(s: String): androidx.compose.ui.text.AnnotatedString {
    val p = LocalPal.current
    return buildAnnotatedString {
        var i = 0
        val re = Regex("\\[([^\\]]+)\\]")
        for (m in re.findAll(s)) {
            append(s.substring(i, m.range.first))
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = p.text, background = p.surface2)) { append("\u2009" + m.groupValues[1] + "\u2009") }
            i = m.range.last + 1
        }
        append(s.substring(i))
    }
}

@Composable
fun TourOverlay(
    st: FlintState,
    step: Int,
    demo: Boolean,
) {
    val ctx = LocalContext.current
    val p = LocalPal.current
    val density = LocalDensity.current
    val compact = LocalCompact.current
    val showcase = FlintPrefs.libraryStyle(ctx) == 1
    var origin by remember { mutableStateOf(Offset.Zero) }
    var cardH by remember { mutableStateOf(0) }

    fun close() {
        FlintPrefs.setTourDone(ctx, true)
        st.tour = null
    }

    val targets =
        when (step) {
            1 -> listOf("tabs")
            2 -> listOf("game", "hints")
            else -> emptyList()
        }.mapNotNull { TourTargets.map[it] }.map { it.translate(-origin.x, -origin.y) }

    BoxWithConstraints(
        Modifier.fillMaxSize()
            .onGloballyPositioned { origin = it.positionInWindow() }
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        val ringPx = with(density) { 3.dp.toPx() }
        val padPx = with(density) { 8.dp.toPx() }
        val accent = p.accent
        Canvas(Modifier.fillMaxSize()) {
            val path = Path().apply { fillType = PathFillType.EvenOdd; addRect(Rect(0f, 0f, size.width, size.height)) }
            targets.forEach { r -> path.addRoundRect(RoundRect(r.inflate(padPx), CornerRadius(16.dp.toPx()))) }
            drawPath(path, Color(0xCC0A0B0E))
            targets.forEach { r ->
                val o = r.inflate(padPx + ringPx / 2)
                drawRoundRect(accent, Offset(o.left, o.top), Size(o.width, o.height), CornerRadius(18.dp.toPx()), style = Stroke(ringPx))
            }
        }
        // the card: under the first outlined part when it fits, otherwise above it; in the middle without one
        val cardW = if (compact) maxWidth - 32.dp else minOf(380.dp, maxWidth - 32.dp)
        val cardWPx = with(density) { cardW.toPx() }
        val edge = with(density) { 16.dp.toPx() }
        val gap = with(density) { 20.dp.toPx() }
        val anchor = targets.firstOrNull()
        val x =
            // max before min: on a narrow screen the card fills the width and the range is empty (or, by rounding, below zero)
            if (anchor == null) (wPx - cardWPx) / 2 else anchor.left.coerceAtMost(wPx - cardWPx - edge).coerceAtLeast(edge)
        val y =
            when {
                anchor == null -> (hPx - cardH) / 2
                anchor.bottom + gap + cardH < hPx - 8 -> anchor.bottom + gap
                anchor.top - gap - cardH >= 8 -> anchor.top - gap - cardH
                // fits neither under nor over the part (a phone held upright): at the bottom of the screen
                else -> (hPx - cardH - with(density) { 16.dp.toPx() }).coerceAtLeast(8f)
            }
        Box(
            Modifier.offset { IntOffset(x.toInt(), y.toInt()) }.width(cardW)
                .onSizeChanged { cardH = it.height }
                .lift(16.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)).background(p.surface)
                .holdFocus(step).focusGroup()
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            TourCard(st, step, demo, showcase, onClose = ::close)
        }
    }
}

@Composable
private fun TourCard(
    st: FlintState,
    step: Int,
    demo: Boolean,
    showcase: Boolean,
    onClose: () -> Unit,
) {
    val ctx = LocalContext.current
    val p = LocalPal.current
    val next = rememberAutoFocus(step)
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
                    (if (pad) "[L1] [R1] move between All, Favorites, Recent and each system. " else "Tap a tab for All, Favorites, Recent or a system; swipe the row for more. ") +
                        (if (demo) "Your own systems appear here once you add games." else if (pad) "A tap on a tab works too." else ""),
                    if (demo) "Demo" else null,
                )
            2 ->
                Triple(
                    "A game",
                    when {
                        pad && showcase && FlintPrefs.gamePageFirst(ctx) ->
                            "[A] opens its page: background, logo, Continue or Start fresh. [X] opens its sheet, [Y] marks a favorite. The game you played last comes first."
                        pad -> "[A] plays it. [X] opens its sheet: core, shader, pictures, hide, delete saves. [Y] marks a favorite. [L2] [R2] jump by letter."
                        showcase && FlintPrefs.gamePageFirst(ctx) ->
                            "Tap a game to pick it, tap it again for its page: background, logo, Continue or Start fresh. Hold it for its sheet. The game you played last comes first."
                        else -> "Tap a game to pick it, tap it again to play. Hold it for its sheet: core, shader, pictures, hide, delete saves."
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
                    "Preview",
                )
            else ->
                if (demo) {
                    Triple("Now add your games", "Copy your games into one folder per system, like snes or psx, then look for them. The demo games disappear now.", null)
                } else {
                    Triple(
                        "You\u2019re set",
                        (if (pad) "[Start] opens the menu, the magnifier searches every system, and Settings has the rest. " else "Menu has the view, sorting and Settings; Search looks through every system. ") +
                            "Using Hearth? Settings, Hearth shares favorites and hidden games between the two.",
                        null,
                    )
                }
        }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label("${step + 1} OF $TOUR_STEPS", Modifier.weight(1f), 13, p.sub, FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (k in 0 until TOUR_STEPS) {
                    Box(Modifier.size(width = if (k == step) 18.dp else 7.dp, height = 7.dp).clip(RoundedCornerShape(4.dp)).background(if (k == step) p.accent else p.surface2))
                }
            }
        }
        if (step == 0) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CauldronMark(64.dp) }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Label(title, size = if (step == 0) 22 else 19, weight = FontWeight.SemiBold)
            if (badge != null) {
                Box(Modifier.clip(RoundedCornerShape(9.dp)).background(p.accent.copy(alpha = 0.16f)).padding(horizontal = 9.dp, vertical = 3.dp)) {
                    Label(badge, size = 13, color = p.accent, weight = FontWeight.Bold)
                }
            }
        }
        androidx.compose.material3.Text(keyText(body), color = p.sub, fontSize = 14.sp, lineHeight = 21.sp, textAlign = if (step == 0) TextAlign.Center else TextAlign.Start)
        if (step == TOUR_STEPS - 1 && demo) {
            val folder = com.swordfish.lemuroid.app.flint.ui.FolderActions.currentFolder(st) ?: "Hearth/Roms"
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.surface2).padding(horizontal = 12.dp, vertical = 10.dp)) {
                Label("Games: $folder/<system>", size = 13, maxLines = 2)
                Label("BIOS files: Roms/bios", size = 13)
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                step == 0 -> {
                    HButton({ onClose() }, label = "Skip", sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
                    Spacer(Modifier.weight(1f))
                    HButton({ st.tour = 1 }, focusRequester = next, label = "Start the tour", kind = BtnKind.Primary)
                }
                step == TOUR_STEPS - 1 && demo -> {
                    HButton({
                        onClose()
                        FolderActions.createHearthFolders(st)
                    }, label = "Make Hearth\u2019s folders")
                    Spacer(Modifier.weight(1f))
                    HButton({
                        onClose()
                        FolderActions.rescan(st)
                    }, focusRequester = next, label = "Look for games", kind = BtnKind.Primary)
                }
                else -> {
                    HButton({ st.tour = step - 1 }, label = "Back", sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
                    Spacer(Modifier.weight(1f))
                    HButton({
                        if (step == TOUR_STEPS - 1) {
                            onClose()
                        } else {
                            st.tour = step + 1
                        }
                    }, focusRequester = next, label = if (step == TOUR_STEPS - 1) "Start playing" else "Next", kind = BtnKind.Primary)
                }
            }
        }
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
    val p = LocalPal.current
    val compact = LocalCompact.current
    Frame(
        "Cauldron",
        listOf("A" to "Play", "X" to "Options", "Y" to "Favorite", "Start" to "Menu"),
        headerCenter = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FlintMark(30.dp)
                Spacer(Modifier.width(6.dp))
                Row(Modifier.tourTarget("tabs"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (showHints()) HintKey("L1")
                    listOf("All" to null, "SNES" to "4", "GBA" to "2", "PSX" to "1").forEach { (t, n) ->
                        val on = t == "SNES"
                        Row(
                            Modifier.height(40.dp).clip(RoundedCornerShape(50)).background(if (on) p.accent else Color.Transparent).padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Label(t, size = 15, color = if (on) p.onAccent else p.text, weight = if (on) FontWeight.SemiBold else FontWeight.Medium)
                            if (n != null) Label(" $n", size = 13, color = if (on) p.onAccent else p.sub)
                        }
                    }
                    if (showHints()) HintKey("R1")
                }
            }
        },
        bar = {
            // like the real library: on a phone held upright no button hints, only Search and Menu (here just for show)
            Row(Modifier.fillMaxWidth().height(if (compact && !LocalController.current) 76.dp else 64.dp).padding(horizontal = sidePad()), verticalAlignment = Alignment.CenterVertically) {
                if (compact && !LocalController.current) {
                    HButton({}, icon = FlintIcons.search, label = "Search")
                    Spacer(Modifier.weight(1f))
                    HButton({}, icon = FlintIcons.more, label = "Menu")
                } else {
                    Spacer(Modifier.weight(1f))
                    Row(Modifier.tourTarget("hints"), verticalAlignment = Alignment.CenterVertically) { HintItems(listOf("A" to "Play", "X" to "Options", "Y" to "Favorite")) }
                    HintItems(listOf("Start" to "Menu"))
                }
            }
        },
    ) {
        val cols = if (compact) 3 else 7
        Column(Modifier.fillMaxSize().padding(horizontal = sidePad(), vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            demoGames.chunked(cols).forEachIndexed { r, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    row.forEachIndexed { c, (t, a, b) ->
                        Box(
                            Modifier.weight(1f).aspectRatio(2f / 3f).then(if (r == 0 && c == 0) Modifier.tourTarget("game") else Modifier)
                                .clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(a, b))),
                        ) {
                            Box(Modifier.padding(8.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xD9F2F3F5)).padding(horizontal = 7.dp, vertical = 2.dp)) {
                                Label("DEMO", size = 12, color = Color(0xFF14161B), weight = FontWeight.Bold)
                            }
                            Label(t, Modifier.align(Alignment.BottomStart).padding(10.dp), 14, Color.White, FontWeight.SemiBold, maxLines = 2)
                        }
                    }
                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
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
    // above the hint bar (or the bar of touch buttons), on a solid card: one look for every overlay
    Box(Modifier.fillMaxSize().padding(bottom = (if (compact && !LocalController.current) 76.dp else com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec.BAR) + com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec.EDGE, start = 16.dp, end = 16.dp), contentAlignment = Alignment.BottomCenter) {
        val card = Modifier.widthIn(max = 600.dp).fillMaxWidth()
            .clip(RoundedCornerShape(18.dp)).fireSolid(com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
        if (compact) {
            // a narrow phone: the text gets the whole width, the buttons go underneath
            Column(card, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Label(title, size = 16, weight = FontWeight.SemiBold, maxLines = 2)
                SubLabel(body, size = 14, maxLines = 4)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    HButton(onLater, label = "Later", sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
                    HButton(onAction, label = action, kind = BtnKind.Primary)
                }
            }
        } else {
            Row(card, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Label(title, size = 16, weight = FontWeight.SemiBold, maxLines = 2)
                    SubLabel(body, size = 14, maxLines = 3)
                }
                HButton(onLater, label = "Later", sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
                HButton(onAction, label = action, kind = BtnKind.Primary)
            }
        }
    }
}
