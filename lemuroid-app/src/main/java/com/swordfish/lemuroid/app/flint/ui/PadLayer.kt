package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.shadow
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.app.flint.PadLayouts
import com.swordfish.lemuroid.app.flint.Sounds
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSound
import com.swordfish.lemuroid.app.flint.PadLayouts.El
import com.swordfish.lemuroid.app.flint.PadLayouts.Kind
import com.swordfish.touchinput.radial.ui.LemuroidButtonForeground
import com.swordfish.touchinput.radial.ui.LemuroidControlBackground
import com.swordfish.touchinput.radial.ui.LemuroidCrossForeground
import com.swordfish.touchinput.radial.ui.N64CButtonsForeground
import gg.padkit.PadKitScope
import androidx.compose.foundation.shape.CircleShape
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.fire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.FireSurface
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.ProvideFire
import com.swordfish.lemuroid.app.flint.ui.firelight.FireFocusKind
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireType
import com.swordfish.lemuroid.app.flint.ui.firelight.fireFocus
import com.swordfish.lemuroid.app.flint.ui.firelight.fireFocusFill
import com.swordfish.lemuroid.app.flint.ui.firelight.fireInk
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSolid
import com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle
import gg.padkit.controls.ControlAnalog
import gg.padkit.controls.ControlButton
import gg.padkit.controls.ControlCross
import gg.padkit.ids.Id

/** The game activity asks this first for each key while the layout editor is open. */
object PadEditorKeys {
    var handler: ((Int) -> Boolean)? = null
}

/**
 * Draws Cauldron's on-screen controller: each button at its own place, size and opacity, in Firelight's look (the hint keys'
 * letters and shapes, outlined and see-through; a pressed button fills with the cream of focus).
 */
@Composable
fun PadKitScope.CauldronPad(
    els: List<El>,
    wDp: Float,
    hDp: Float,
) {
    val ctx = LocalContext.current
    val f = remember(ThemeVersion.value) { currentPalette(ctx).fire() }
    // the chosen style (Settings, Controls; the pause menu), read again each time the game comes back
    val style = remember(ThemeVersion.value, PadStyleVersion.value.intValue) { com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadStyle.of(com.swordfish.lemuroid.app.flint.FlintPrefs.padStyle(ctx)) }
    val look = remember(f, style) { com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.cauldronPadLook(style, f) }
    // Button opacity (Settings and the pause menu): all buttons at once, times each button's own opacity
    val all = remember(PadStyleVersion.value.intValue) { com.swordfish.lemuroid.app.flint.FlintPrefs.padOpacity(ctx) / 100f }
    // Fade when not touched: after that many seconds without a touch the buttons fade out; any touch brings them back
    val fadeAfter = remember(PadStyleVersion.value.intValue) { com.swordfish.lemuroid.app.flint.FlintPrefs.padFade(ctx) }
    var touchedAt by remember { mutableStateOf(android.os.SystemClock.uptimeMillis()) }
    var faded by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(fadeAfter, touchedAt) {
        faded = false
        if (fadeAfter > 0) {
            kotlinx.coroutines.delay(fadeAfter * 1000L)
            faded = true
        }
    }
    val shown by androidx.compose.animation.core.animateFloatAsState(if (faded) 0f else 1f, androidx.compose.animation.core.tween(if (faded) 600 else 120), label = "fade")
    Box(
        Modifier.fillMaxSize().pointerInput(Unit) {
            // only watches: the touch still goes to the buttons
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    touchedAt = android.os.SystemClock.uptimeMillis()
                }
            }
        },
    ) {
        els.filter { !it.hidden }.forEach { e ->
            // a button's and the D-pad's touch area is a little larger than what is drawn (as Delta's padding), so a press
            // just beside it still counts; the drawing stays its size, in the middle
            val touch = if (e.kind == Kind.BUTTON || e.kind == Kind.CROSS) e.size * TOUCH_AREA else e.size
            Box(
                Modifier
                    .offset((e.x * wDp - touch / 2f).dp, (e.y * hDp - touch / 2f).dp)
                    .size(touch.dp)
                    .alpha(e.opacity.coerceIn(0.15f, 1f) * all * shown),
            ) {
                // face buttons, extras and the pause button are round, the others pills as wide as their place; a part with a
                // picture shows it (the PlayStation shapes, Coin, the microphone…), Select and Start their names
                val round = e.group == "face" || e.group == "extras" || e.key == PadLayouts.MENU
                val icon = e.icon?.let { androidx.compose.ui.res.painterResource(it) }
                val label =
                    when {
                        e.label != null -> if (e.group == "system") e.label.lowercase().replaceFirstChar { it.uppercase() } else e.label
                        e.icon == com.swordfish.touchinput.controller.R.drawable.button_coin -> "Coin"
                        e.key == android.view.KeyEvent.KEYCODE_BUTTON_SELECT -> "Select"
                        e.key == android.view.KeyEvent.KEYCODE_BUTTON_START -> "Start"
                        else -> null
                    }
                // Select and Start show their names, not the old pictures
                val shownIcon = if (e.key == android.view.KeyEvent.KEYCODE_BUTTON_SELECT || e.key == android.view.KeyEvent.KEYCODE_BUTTON_START) null else icon
                when (e.kind) {
                    Kind.BUTTON ->
                        ControlButton(
                            id = Id.Key(e.key),
                            background = { },
                            foreground = { pressed ->
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadKey(
                                        look,
                                        round = round,
                                        pressed = pressed.value,
                                        width = e.size.dp,
                                        height = if (round) e.size.dp else (e.size * 0.46f).dp,
                                        label = label,
                                        icon = shownIcon,
                                    )
                                }
                            },
                        )
                    Kind.CROSS ->
                        ControlCross(
                            id = Id.DiscreteDirection(e.source),
                            background = { },
                            // the pad reports up as a positive y; drawn, up is the top arm
                            foreground = { dir ->
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadCross(look, androidx.compose.ui.geometry.Offset(dir.value.x, -dir.value.y), e.size.dp)
                                }
                            },
                        )
                    Kind.CBUTTONS ->
                        ControlCross(
                            id = Id.DiscreteDirection(e.source),
                            allowDiagonals = false,
                            background = { },
                            foreground = { dir -> com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadCButtons(look, f, androidx.compose.ui.geometry.Offset(dir.value.x, -dir.value.y)) },
                        )
                    Kind.ANALOG ->
                        ControlAnalog(
                            id = Id.ContinuousDirection(e.source),
                            analogPressId = e.pressKey?.let { Id.Key(it) },
                            // the stick's room, and the knob, a round key that follows the thumb
                            background = { com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadStickBase(look) },
                            foreground = { pressed ->
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadKey(look, round = true, pressed = pressed.value, width = (e.size * 0.44f).dp, height = (e.size * 0.44f).dp)
                                }
                            },
                        )
                }
            }
        }
    }
}

/** Bumped when the on-screen controls' style changes, so a running game draws it at once. */
/**
 * Hearth's slider dialog for Button opacity, in steps of 5 %. The buttons follow while it moves (behind the pause menu they
 * show once the game is back); Cancel puts the old value back.
 */
fun buttonOpacityDialog(
    ctx: android.content.Context,
    changed: () -> Unit,
): com.swordfish.lemuroid.app.flint.Dlg.Slider {
    val before = com.swordfish.lemuroid.app.flint.FlintPrefs.padOpacity(ctx)
    return com.swordfish.lemuroid.app.flint.Dlg.Slider(
        "On-screen opacity", 20, 100, before, "%", step = 5,
        onMove = {
            com.swordfish.lemuroid.app.flint.FlintPrefs.setPadOpacity(ctx, it)
            PadStyleVersion.value.intValue++
        },
        onCancel = {
            com.swordfish.lemuroid.app.flint.FlintPrefs.setPadOpacity(ctx, before)
            PadStyleVersion.value.intValue++
        },
    ) {
        com.swordfish.lemuroid.app.flint.FlintPrefs.setPadOpacity(ctx, it)
        PadStyleVersion.value.intValue++
        changed()
    }
}

/** How much larger than the drawn button its touch area is. */
private const val TOUCH_AREA = 1.15f

object PadStyleVersion {
    val value = androidx.compose.runtime.mutableIntStateOf(0)
}

private val groupColors =
    mapOf(
        "face" to Color(0xFFFFB454),
        "dpad" to Color(0xFF7FB2FF),
        "shoulders" to Color(0xFF8FD19E),
        "system" to Color(0xFFC89BFF),
        "sticks" to Color(0xFF4DD6E8),
        "cbuttons" to Color(0xFFF2D14B),
        "extras" to Color(0xFFFF7EB6),
    )

private fun colorOf(group: String): Color = groupColors[group] ?: Color(0xFFFF7EB6)

/**
 * The on-screen layout editor. Every button is outlined over the paused game. Drag a button (or the D-pad and L1/R1 to pick
 * one), change its size and opacity, hide it, move it alone or with its group, and link buttons into groups. Done asks who
 * the layout is for: this game, every game of the system, or every system with this pad shape.
 */
@Composable
fun PadEditor(
    start: List<El>,
    defaults: List<El>,
    savedFor: PadLayouts.Scope?,
    systemName: String,
    wDp: Float,
    hDp: Float,
    onSave: (List<El>, PadLayouts.Scope?) -> Unit,
    onCancel: () -> Unit,
) {
    FlintTheme { ProvideFire(surface = FireSurface.Solid) {
        val p = LocalPal.current
        val f = LocalFire.current
        val els = remember { mutableStateListOf<El>().also { it.addAll(start) } }
        val history = remember { mutableStateListOf<List<El>>() }
        var selected by remember { mutableStateOf(start.firstOrNull()?.id) }
        var alone by remember { mutableStateOf(false) }
        var linkMode by remember { mutableStateOf(false) }
        val picked = remember { mutableStateListOf<String>() }
        var snap by remember { mutableStateOf(true) }
        var saving by remember { mutableStateOf(false) }
        var saveIndex by remember { mutableStateOf(0) }
        // the button's window (the board "Layout editor"): X or a tap opens it; what changes in it is taken back by Cancel
        var window by remember { mutableStateOf(false) }
        var windowIndex by remember { mutableStateOf(0) }
        var windowStart by remember { mutableStateOf<List<El>>(emptyList()) }
        var windowAlone by remember { mutableStateOf(false) }
        // held upright the window puts Cancel and Apply in a row of their own
        val uprightNow = hDp > wDp

        fun push() {
            history.add(els.toList())
            if (history.size > 40) history.removeAt(0)
        }

        fun undo() {
            val last = history.removeLastOrNull() ?: return
            els.clear()
            els.addAll(last)
        }

        fun sel(): El? = els.firstOrNull { it.id == selected }

        /** The buttons that move with the selected one: its group, or only itself when it moves alone. */
        fun moving(): List<String> {
            val s = sel() ?: return emptyList()
            return if (alone) listOf(s.id) else els.filter { it.group == s.group }.map { it.id }
        }

        fun update(
            ids: List<String>,
            f: (El) -> El,
        ) {
            for (i in els.indices) if (els[i].id in ids) els[i] = f(els[i])
        }

        fun move(
            dx: Float,
            dy: Float,
        ) {
            // the group moves as one: it stops as soon as one of its buttons reaches the edge, so the buttons never pile up
            // against it or change places
            val group = els.filter { it.id in moving() }
            if (group.isEmpty()) return
            fun limit(
                d: Float,
                lo: Float,
                hi: Float,
            ) = if (lo > hi) 0f else d.coerceIn(lo, hi)
            val mx = limit(dx, group.maxOf { it.size / 2f / wDp - it.x }, group.minOf { 1f - it.size / 2f / wDp - it.x })
            val my = limit(dy, group.maxOf { it.size / 2f / hDp - it.y }, group.minOf { 1f - it.size / 2f / hDp - it.y })
            update(group.map { it.id }) { e -> e.copy(x = e.x + mx, y = e.y + my) }
        }

        /** With Snap on, every button of the move sits with its middle on the nearest line of the grid (every 5 %). */
        fun snapNow() {
            if (!snap) return
            // the selected button's middle goes onto the nearest line, and its group moves with it by the same step
            val s = sel() ?: return
            move(kotlin.math.round(s.x * GRID) / GRID - s.x, kotlin.math.round(s.y * GRID) / GRID - s.y)
        }

        /** One D-pad press: a cell of the grid with Snap on, a small step with Snap off. */
        fun nudge(
            sx: Int,
            sy: Int,
        ) {
            push()
            val before = sel()?.let { it.x to it.y }
            val step = if (snap) 1f / GRID else 0.01f
            move(sx * step, sy * step)
            snapNow()
            // a tick per step, the edge's bump where it can't go further
            Sounds.step(sel()?.let { it.x to it.y } != before)
        }

        fun hasGroupNow(): Boolean = sel()?.let { s -> els.count { it.group == s.group } > 1 } == true

        /** What the window holds, in the order the controller goes through it. */
        fun windowItems(): List<String> =
            listOf("size", "opacity") + (if (hasGroupNow()) listOf("alone") else emptyList()) + listOf("hide", "reset") +
                (if (hasGroupNow()) listOf("unlink") else emptyList()) + listOf("cancel", "apply")

        fun openWindow() {
            if (sel() == null || linkMode || saving) return
            windowStart = els.toList()
            windowAlone = alone
            windowIndex = 0
            window = true
            Sounds.opened()
        }

        fun cancelWindow() {
            els.clear()
            els.addAll(windowStart)
            alone = windowAlone
            window = false
            Sounds.closed()
        }

        fun applyWindow() {
            if (els.toList() != windowStart) {
                history.add(windowStart)
                if (history.size > 40) history.removeAt(0)
            }
            window = false
            // Apply goes up, as every A that closes a window
            Sounds.play(FireSound.Select)
        }

        fun defaultSize(e: El): Float = defaults.firstOrNull { it.id == e.id }?.size ?: e.size

        /** Size and opacity change in steps of 5 % (of the default size, and of full opacity), on screen at once. */
        fun stepSize(d: Int) {
            val s = sel() ?: return
            val base = defaultSize(s)
            val pc = kotlin.math.round(s.size / base * 20f) / 20f + d * 0.05f
            update(moving()) { it.copy(size = (pc * base).coerceIn(32f, 260f)) }
            Sounds.step(sel()?.size != s.size)
        }

        fun stepOpacity(d: Int) {
            val s = sel() ?: return
            val v = (kotlin.math.round(s.opacity * 20f) / 20f + d * 0.05f).coerceIn(0.15f, 1f)
            update(moving()) { it.copy(opacity = v) }
            Sounds.step(v != s.opacity)
        }

        fun windowDo(item: String) {
            val s = sel() ?: return
            when (item) {
                "alone" -> {
                    alone = !alone
                    Sounds.switched()
                }
                "hide" -> {
                    update(listOf(s.id)) { it.copy(hidden = !it.hidden) }
                    // hiding goes down, showing it again up
                    Sounds.play(if (s.hidden) FireSound.Select else FireSound.Back)
                }
                "reset" -> {
                    defaults.firstOrNull { it.id == s.id }?.let { d -> update(listOf(s.id)) { d } }
                    Sounds.play(FireSound.Select)
                }
                "unlink" -> {
                    Sounds.play(FireSound.Select)
                    update(listOf(s.id)) { it.copy(group = it.id) }
                    alone = false
                    windowIndex = windowIndex.coerceAtMost(windowItems().size - 1)
                }
                "cancel" -> cancelWindow()
                "apply" -> applyWindow()
            }
        }

        /** The window's keys: up and down between Size, Opacity and the buttons, left and right change or move along a row. */
        fun windowKey(code: Int): Boolean {
            val items = windowItems()
            val i = windowIndex.coerceIn(0, items.size - 1)
            val actions = items.size - 2
            val inActions = i >= actions
            // upright the buttons stand in two rows: the tools, then Cancel and Apply
            val rowStart = if (i < 2) i else if (uprightNow && inActions) actions else 2
            val rowEnd = if (i < 2) i else if (uprightNow && !inActions) actions - 1 else items.size - 1
            val was = windowIndex
            when (code) {
                KeyEvent.KEYCODE_DPAD_UP ->
                    windowIndex =
                        when {
                            i == 0 -> 0
                            i == 1 -> 0
                            uprightNow && inActions -> 2
                            else -> 1
                        }
                KeyEvent.KEYCODE_DPAD_DOWN ->
                    windowIndex =
                        when {
                            i < 2 -> i + 1
                            uprightNow && !inActions -> items.size - 1
                            else -> i
                        }
                KeyEvent.KEYCODE_DPAD_LEFT ->
                    when (i) {
                        0 -> stepSize(-1)
                        1 -> stepOpacity(-1)
                        else -> windowIndex = (i - 1).coerceAtLeast(rowStart)
                    }
                KeyEvent.KEYCODE_DPAD_RIGHT ->
                    when (i) {
                        0 -> stepSize(1)
                        1 -> stepOpacity(1)
                        else -> windowIndex = (i + 1).coerceAtMost(rowEnd)
                    }
                KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> if (i >= 2) windowDo(items[i])
                KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BACK -> cancelWindow()
            }
            // the focus moved inside the window: a tick, or the bump at its edge (the value rows make their own)
            val moves = code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN || (i >= 2 && (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT))
            if (moves) Sounds.step(windowIndex != was)
            return true
        }

        fun resize(k: Float) {
            push()
            val before = sel()?.size
            update(moving()) { it.copy(size = (it.size * k).coerceIn(32f, 260f)) }
            Sounds.step(sel()?.size != before)
        }

        fun nextSelection(d: Int) {
            val visible = els.map { it.id }
            val i = visible.indexOf(selected).let { if (it < 0) 0 else it }
            selected = visible[(i + d + visible.size) % visible.size]
            alone = false
            Sounds.step(true)
        }

        fun saveChoice(i: Int) {
            // Keep editing closes the window, leaving without saving leads back; the rest save and go up
            when (i) {
                4 -> Sounds.closed()
                5 -> Sounds.play(FireSound.Back)
                else -> Sounds.play(FireSound.Select)
            }
            when (i) {
                0 -> onSave(els.toList(), PadLayouts.Scope.GAME)
                1 -> onSave(els.toList(), PadLayouts.Scope.SYSTEM)
                2 -> onSave(els.toList(), PadLayouts.Scope.SHAPE)
                3 -> onSave(defaults, null)
                4 -> saving = false
                else -> onCancel()
            }
        }

        // the controller drives the editor while it is open
        val keys by rememberUpdatedState<(Int) -> Boolean>({ code ->
            when {
                window -> windowKey(code)
                saving ->
                    when (code) {
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            Sounds.step(saveIndex > 0)
                            saveIndex = (saveIndex - 1).coerceAtLeast(0)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            Sounds.step(saveIndex < 5)
                            saveIndex = (saveIndex + 1).coerceAtMost(5)
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                            saveChoice(saveIndex)
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BACK -> {
                            saving = false
                            Sounds.closed()
                            true
                        }
                        else -> true
                    }
                code == KeyEvent.KEYCODE_DPAD_LEFT -> {
                    nudge(-1, 0)
                    true
                }
                code == KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    nudge(1, 0)
                    true
                }
                code == KeyEvent.KEYCODE_DPAD_UP -> {
                    nudge(0, -1)
                    true
                }
                code == KeyEvent.KEYCODE_DPAD_DOWN -> {
                    nudge(0, 1)
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_L1 -> {
                    nextSelection(-1)
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_R1 -> {
                    nextSelection(1)
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_L2 -> {
                    resize(0.92f)
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_R2 -> {
                    resize(1.08f)
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_A -> {
                    if (linkMode) {
                        selected?.let { if (it in picked) picked.remove(it) else picked.add(it) }
                        Sounds.play(FireSound.Select)
                    } else {
                        alone = !alone
                        Sounds.switched()
                    }
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_X -> {
                    if (linkMode) {
                        linkPicked(els, picked)
                        Sounds.play(FireSound.Select)
                    } else {
                        // X opens the button's window, as X opens a game's options everywhere else
                        openWindow()
                    }
                    true
                }
                // Y unlinked a button before; that is the window's Unlink button now
                code == KeyEvent.KEYCODE_BUTTON_Y -> true
                code == KeyEvent.KEYCODE_BUTTON_SELECT -> {
                    linkMode = !linkMode
                    picked.clear()
                    Sounds.switched()
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_START -> {
                    saving = true
                    Sounds.opened()
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_B || code == KeyEvent.KEYCODE_BACK -> {
                    if (linkMode) {
                        linkMode = false
                        Sounds.closed()
                    } else {
                        // B asks where to save: a window opens
                        saving = true
                        Sounds.opened()
                    }
                    true
                }
                else -> false
            }
        })
        DisposableEffect(Unit) {
            // one key, one sound (Hearth's Sounds.tap): what it did says it, or nothing when it did nothing
            PadEditorKeys.handler = { code -> Sounds.tap(null) { keys(code) } }
            onDispose { PadEditorKeys.handler = null }
        }

        val density = LocalDensity.current
        Box(Modifier.fillMaxSize().background(f.bg.copy(alpha = 0.55f))) {
            // the grid over the whole screen (the board): a line every 5 %, the middle lines a little stronger
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val px = 1.dp.toPx()
                for (i in 1 until GRID.toInt()) {
                    val c = f.text.copy(alpha = if (i * 2 == GRID.toInt()) 0.16f else 0.08f)
                    val x = size.width * i / GRID
                    val y = size.height * i / GRID
                    drawLine(c, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height), px)
                    drawLine(c, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), px)
                }
            }
            els.forEach { e ->
                val isSel = e.id == selected
                val inGroup = sel()?.let { !alone && it.group == e.group && it.id != e.id } == true
                val color = f.tint(colorOf(e.group))
                // the board "On-screen layout editor": the d-pad a rounded square, long labels a pill, other buttons round
                val shape =
                    when {
                        e.kind == Kind.CROSS -> RoundedCornerShape((e.size * 0.2f).dp)
                        e.kind == Kind.BUTTON && (e.label?.length ?: 0) > 3 -> RoundedCornerShape(16.dp)
                        else -> CircleShape
                    }
                Box(
                    Modifier
                        .offset((e.x * wDp - e.size / 2f).dp, (e.y * hDp - e.size / 2f).dp)
                        .size(e.size.dp)
                        .alpha(if (e.hidden) 0.35f else 1f)
                        // the selected one: the accent ring and a glow outside it only; the fill stays the plain one
                        .then(if (isSel) Modifier.glowOutside(shape, f.accent) else Modifier)
                        .clip(shape)
                        .background(f.text.copy(alpha = 0.04f + 0.06f * e.opacity))
                        .border(
                            2.dp,
                            when {
                                isSel -> f.accent
                                e.id in picked -> f.text
                                linkMode || inGroup -> color
                                else -> f.text.copy(alpha = 0.55f)
                            },
                            shape,
                        )
                        .pointerInput(e.id) {
                            detectTapGestures {
                                if (linkMode) {
                                    if (e.id in picked) picked.remove(e.id) else picked.add(e.id)
                                    Sounds.play(FireSound.Select)
                                }
                                if (!window) {
                                    selected = e.id
                                    // a tap opens the button's window; a drag only moves
                                    if (!linkMode) openWindow()
                                }
                            }
                        }
                        .pointerInput(e.id + "drag") {
                            detectDragGestures(
                                onDragStart = {
                                    if (window) applyWindow()
                                    push()
                                    selected = e.id
                                },
                                onDragEnd = { snapNow() },
                            ) { change, amount ->
                                change.consume()
                                with(density) { move(amount.x.toDp().value / wDp, amount.y.toDp().value / hDp) }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        e.label != null -> Label(e.label, size = 15, color = f.text, weight = FontWeight.Bold)
                        e.icon != null -> Icon(painterResource(e.icon), null, tint = f.text, modifier = Modifier.size((e.size * 0.42f).dp))
                        e.kind == Kind.CROSS -> Label("D-pad", size = 14, color = f.text, weight = FontWeight.SemiBold)
                        e.kind == Kind.CBUTTONS -> Label("C", size = 16, color = f.text, weight = FontWeight.Bold)
                        e.kind == Kind.ANALOG -> Label("Stick", size = 14, color = f.text, weight = FontWeight.SemiBold)
                    }
                }
            }

            // the strip, the button's panel and the hints at the size of every other screen (the board's), the buttons
            // themselves at their real size, as they are in the game
            HearthScale { Box(Modifier.fillMaxSize()) {
            // top strip: what is being edited, and the switches
            Row(
                Modifier.align(Alignment.TopCenter).padding(top = 12.dp, start = 16.dp, end = 16.dp).clip(RoundedCornerShape(26.dp)).fireSolid(f, RoundedCornerShape(26.dp))
                    .padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Label(
                    if (linkMode) "Link mode" else "Editing: " + when (savedFor) {
                        PadLayouts.Scope.GAME -> "this game"
                        PadLayouts.Scope.SYSTEM -> "all $systemName games"
                        PadLayouts.Scope.SHAPE -> "this pad shape"
                        null -> "default layout"
                    },
                    // one line, as the board; a long name is cut with "…" and the switches keep their room
                    Modifier.weight(1f, fill = false),
                    size = 15,
                    weight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Chip("Link", null, linkMode) {
                    if (window) applyWindow()
                    linkMode = !linkMode
                    picked.clear()
                }
                Chip("Snap", null, snap) {
                    snap = !snap
                    Sounds.switched()
                }
                Chip("Undo", null, false) { undo() }
                Chip("Done", null, false) {
                    if (window) applyWindow()
                    saving = true
                    Sounds.opened()
                }
            }

            // the selected button's panel, or the link panel
            val s = sel()
            // under the two strips, so the window never covers them
            Box(Modifier.align(Alignment.Center).padding(top = if (LocalController.current) 110.dp else 60.dp)) {
                if (linkMode) {
                    LinkPanel(
                        picked.size,
                        onLink = {
                            push()
                            linkPicked(els, picked)
                        },
                        onUnlink = {
                            push()
                            update(picked.toList() + listOfNotNull(selected)) { it.copy(group = it.id) }
                            picked.clear()
                        },
                        onDefaults = {
                            push()
                            val byId = defaults.associateBy { it.id }
                            for (i in els.indices) byId[els[i].id]?.let { d -> els[i] = els[i].copy(group = d.group) }
                        },
                    )
                } else if (s != null && !saving && window) {
                    val items = windowItems()
                    ButtonWindow(
                        s,
                        alone,
                        hasGroupNow(),
                        sizePercent = kotlin.math.round(s.size / defaultSize(s) * 100f).toInt(),
                        sizeFraction = (s.size - 32f) / (260f - 32f),
                        focused = if (LocalController.current) items.getOrNull(windowIndex) else null,
                        upright = uprightNow,
                        onStepSize = { stepSize(it) },
                        onStepOpacity = { stepOpacity(it) },
                        onDo = { windowDo(it) },
                    )
                }
            }

            // second strip, under the first: what the buttons do here (the bottom of the screen stays free for Select and Start);
            // only while a controller is in use, as every hint (the board is drawn for a finger)
            if (LocalController.current) Row(
                Modifier.align(Alignment.TopCenter).padding(top = 70.dp).clip(RoundedCornerShape(26.dp)).fireSolid(f, RoundedCornerShape(26.dp))
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HintItems(
                    when {
                        linkMode -> listOf("A" to "Pick", "X" to "Link", "Select" to "Leave link mode")
                        window -> listOf("D-pad" to "Choose", "\u25C0 \u25B6" to "Change", "A" to "Press", "B" to "Cancel")
                        else -> listOf("D-pad" to "Move", "L1 R1" to "Next button", "L2 R2" to "Size", "A" to if (alone) "Move with group" else "Move alone", "X" to "Edit button", "Start" to "Done")
                    },
                )
            }

            if (saving) SavePanel(systemName, saveIndex) { saveChoice(it) }
            } }
        }
    } }
}

private fun linkPicked(
    els: MutableList<El>,
    picked: MutableList<String>,
) {
    if (picked.size < 2) return
    val g = "g" + System.currentTimeMillis()
    for (i in els.indices) if (els[i].id in picked) els[i] = els[i].copy(group = g)
    picked.clear()
}

@Composable
private fun Chip(
    label: String,
    icon: ImageVector?,
    on: Boolean,
    focused: Boolean = false,
    /** What a tap sounds like when what it does has no sound of its own: Back for Undo and Cancel. */
    tapSound: FireSound = if (label == "Undo" || label == "Cancel") FireSound.Back else FireSound.Select,
    onClick: () -> Unit,
) {
    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    val shape = RoundedCornerShape(20.dp)
    // the controller's place in the button window: the kit's Dense focus (cream, or the cream ring on the accent)
    val ringPal = if (on) f.copy(innerRing = f.focusFill) else f
    Row(
        Modifier.heightIn(min = if (focused || on) 40.dp else 34.dp)
            .fireFocus(focused, FireFocusKind.Dense, 20.dp, ringPal, anim)
            .clip(shape)
            .then(
                when {
                    on -> Modifier.background(f.accent, shape)
                    focused -> Modifier.fireFocusFill(true, f, shape, anim)
                    else -> Modifier.background(f.text.copy(alpha = 0.08f), shape).border(1.dp, f.line, shape)
                },
            )
            // a finger's press, one sound: what it did says it (a window opens or closes), else A's
            .pointerInput(label) { detectTapGestures { Sounds.tap(tapSound) { onClick() } } }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val ink = if (on) f.onAccent else fireInk(focused, f.onFocus, f.text, anim)
        if (icon != null) Icon(icon, null, tint = ink, modifier = Modifier.size(16.dp))
        Label(label, size = 14, color = ink, weight = FontWeight.SemiBold)
    }
}

/** The grid of the layout editor: 20 cells across and down, a line every 5 %. Snap puts a button's middle on a line. */
private const val GRID = 20f

/** The selected button of the editor: the accent ring, and a glow that stays outside the button (never under its fill). */
private fun Modifier.glowOutside(
    shape: androidx.compose.ui.graphics.Shape,
    accent: Color,
): Modifier =
    drawBehind {
        val ring = 2.5.dp.toPx()
        for (i in 6 downTo 1) {
            val grow = ring + i * 2.dp.toPx()
            val o = shape.createOutline(androidx.compose.ui.geometry.Size(size.width + grow * 2, size.height + grow * 2), layoutDirection, this)
            translate(-grow, -grow) {
                drawOutline(o, accent.copy(alpha = 0.07f * (7 - i) / 6f), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
            }
        }
        val o = shape.createOutline(androidx.compose.ui.geometry.Size(size.width + ring, size.height + ring), layoutDirection, this)
        translate(-ring / 2f, -ring / 2f) { drawOutline(o, accent, style = androidx.compose.ui.graphics.drawscope.Stroke(ring)) }
    }

/**
 * The button's window (the boards "Layout editor" and "Layout editor window"): a solid dialog, Size and Opacity with their
 * value, − and +, then Move alone, Hide, Reset and Unlink, and Cancel and Apply. Held sideways one row, 640 wide; upright the
 * tools spread over the width and Cancel and Apply stand under them at the right. [focused] is the item the controller is on.
 */
@Composable
private fun ButtonWindow(
    e: El,
    alone: Boolean,
    hasGroup: Boolean,
    sizePercent: Int,
    sizeFraction: Float,
    focused: String?,
    upright: Boolean,
    onStepSize: (Int) -> Unit,
    onStepOpacity: (Int) -> Unit,
    onDo: (String) -> Unit,
) {
    val f = LocalFire.current
    val p = LocalPal.current
    val shape = RoundedCornerShape(FireSpec.CARD_RADIUS)
    Column(
        Modifier
            .padding(horizontal = FireSpec.EDGE)
            .widthIn(max = com.swordfish.lemuroid.app.flint.ui.firelight.FireDialogSpec.WIDE)
            .fillMaxWidth()
            .clip(shape)
            .fireSolid(f, shape)
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // the name in the serif, as the board
            androidx.compose.foundation.text.BasicText(
                when (e.kind) {
                    Kind.CROSS -> "D-pad"
                    Kind.ANALOG -> "Stick"
                    Kind.CBUTTONS -> "C buttons"
                    Kind.BUTTON -> "Button " + (e.label ?: when (e.key) {
                        KeyEvent.KEYCODE_BUTTON_SELECT -> "Select"
                        KeyEvent.KEYCODE_BUTTON_START -> "Start"
                        KeyEvent.KEYCODE_BUTTON_MODE -> "Menu"
                        else -> ""
                    })
                },
                Modifier.weight(1f),
                style = fireTitle(24.sp, p.text),
                maxLines = 1,
            )
            if (hasGroup) Pill(if (alone) "Moves alone" else "Moves with its group", !alone)
        }
        ValueRow("Size", "$sizePercent%", sizeFraction, focused == "size", onStepSize)
        ValueRow("Opacity", "${kotlin.math.round(e.opacity * 100f).toInt()}%", (e.opacity - 0.15f) / 0.85f, focused == "opacity", onStepOpacity)
        val tools: @Composable () -> Unit = {
            if (hasGroup) Chip(if (alone) "Move with group" else "Move alone", null, false, focused == "alone") { onDo("alone") }
            Chip(if (e.hidden) "Show" else "Hide", KitIcons.hide, false, focused == "hide") { onDo("hide") }
            Chip("Reset", null, false, focused == "reset") { onDo("reset") }
            if (hasGroup) Chip("Unlink", null, false, focused == "unlink") { onDo("unlink") }
        }
        val actions: @Composable () -> Unit = {
            Chip("Cancel", null, false, focused == "cancel") { onDo("cancel") }
            Chip("Apply", null, true, focused == "apply") { onDo("apply") }
        }
        if (upright) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) { tools() }
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) { actions() }
        } else {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                tools()
                Spacer(Modifier.weight(1f))
                actions()
            }
        }
    }
}

/** A value of the window: its name, a bar, and the kit's stepper (− value +). Left and right with the controller. */
@Composable
private fun ValueRow(
    name: String,
    value: String,
    fraction: Float,
    on: Boolean,
    onStep: (Int) -> Unit,
) {
    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    val shape = RoundedCornerShape(14.dp)
    // on the cream of the focus the ink turns dark, as in every focused row
    val ink = if (on) f.copy(text = f.onFocus) else f
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .fireFocus(on, FireFocusKind.Dense, 14.dp, f, anim)
            .clip(shape)
            .fireFocusFill(on, f, shape, anim)
            .padding(start = 14.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Label(name, Modifier.width(72.dp), 15, color = fireInk(on, f.onFocus, f.text, anim))
        com.swordfish.lemuroid.app.flint.ui.firelight.FireBarTrack(
            fraction.coerceIn(0f, 1f),
            f,
            if (on) f.onFocus.copy(alpha = 0.18f) else f.text.copy(alpha = 0.12f),
            Modifier.weight(1f),
            height = 8.dp,
        )
        com.swordfish.lemuroid.app.flint.ui.firelight.FireStepper(
            value,
            ink,
            minusModifier = Modifier.pointerInput(name) { detectTapGestures { Sounds.tap(null) { onStep(-1) } } },
            plusModifier = Modifier.pointerInput(name + "+") { detectTapGestures { Sounds.tap(null) { onStep(1) } } },
        )
    }
}

@Composable
private fun LinkPanel(
    picked: Int,
    onLink: () -> Unit,
    onUnlink: () -> Unit,
    onDefaults: () -> Unit,
) {
    val p = LocalPal.current
    Column(
        Modifier.widthIn(max = 400.dp).clip(RoundedCornerShape(FireSpec.TILE_RADIUS)).fireSolid(LocalFire.current, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        androidx.compose.foundation.text.BasicText("Groups", style = fireTitle(FireType.CARD_TITLE, p.text))
        SubLabel("Buttons in a group move and resize together; the colour shows which belong together. Pick buttons, then Link. Unlink lets a button move alone.", size = 14, maxLines = 4)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Link $picked picked", null, picked >= 2, onClick = onLink)
            Chip("Unlink", null, false, onClick = onUnlink)
            Chip("Default groups", null, false, onClick = onDefaults)
        }
    }
}

/** Where to save the layout. The controller moves the highlight (the game keeps the focus), a finger taps a row. */
@Composable
private fun SavePanel(
    systemName: String,
    index: Int,
    onChoose: (Int) -> Unit,
) {
    val p = LocalPal.current
    val rows =
        listOf(
            // plain rows as in Hearth's pick dialog: icons in every row or in none (the guide), and here not every choice has one
            "Only this game" to "Other $systemName games keep their layout",
            "All $systemName games" to null,
            "Every system with this pad shape" to null,
            "Back to default" to "Forget the changes for this game, its system and this pad shape",
            "Keep editing" to null,
            "Leave without saving" to null,
        )
    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    Box(Modifier.fillMaxSize().background(f.scrim), contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(horizontal = FireSpec.EDGE).widthIn(max = com.swordfish.lemuroid.app.flint.ui.firelight.FireDialogSpec.MAX_WIDTH).fillMaxWidth().clip(RoundedCornerShape(FireSpec.CARD_RADIUS)).fireSolid(f, RoundedCornerShape(FireSpec.CARD_RADIUS)).padding(com.swordfish.lemuroid.app.flint.ui.firelight.FireDialogSpec.PADDING),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            androidx.compose.foundation.text.BasicText("Save layout for", Modifier.padding(bottom = 6.dp), style = fireTitle(FireType.DIALOG_TITLE, f.text))
            rows.forEachIndexed { i, (t, sub) ->
                val on = i == index
                val shape = RoundedCornerShape(14.dp)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 44.dp)
                        .fireFocus(on, FireFocusKind.Dense, 14.dp, f, anim)
                        .clip(shape)
                        .fireFocusFill(on, f, shape, anim)
                        .pointerInput(i) { detectTapGestures { Sounds.tap(null) { onChoose(i) } } }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Label(t, size = 16, color = fireInk(on, f.onFocus, f.text, anim), weight = FontWeight.Medium)
                        if (sub != null) Label(sub, size = 13, color = fireInk(on, f.onFocusSub, f.sub, anim), maxLines = 1)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { HintItems(listOf("A" to "Choose", "B" to "Keep editing")) }
        }
    }
}

/**
 * Whether the on-screen controller shows: Show always, Hide never, Auto only while no controller is connected.
 * Read again every time the game comes back (after the pause menu), and when a controller connects or leaves.
 */
@Composable
fun rememberPadVisible(): Boolean {
    val ctx = LocalContext.current
    var mode by remember { mutableStateOf(com.swordfish.lemuroid.app.flint.FlintPrefs.touchMode(ctx)) }
    var pads by remember { mutableStateOf(hasGamepad()) }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs =
            androidx.lifecycle.LifecycleEventObserver { _, e ->
                if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                    mode = com.swordfish.lemuroid.app.flint.FlintPrefs.touchMode(ctx)
                    pads = hasGamepad()
                }
            }
        owner.lifecycle.addObserver(obs)
        val im = ctx.getSystemService(android.hardware.input.InputManager::class.java)
        val listener =
            object : android.hardware.input.InputManager.InputDeviceListener {
                override fun onInputDeviceAdded(id: Int) {
                    pads = hasGamepad()
                }

                override fun onInputDeviceRemoved(id: Int) {
                    pads = hasGamepad()
                }

                override fun onInputDeviceChanged(id: Int) {
                    pads = hasGamepad()
                }
            }
        im?.registerInputDeviceListener(listener, null)
        onDispose {
            owner.lifecycle.removeObserver(obs)
            im?.unregisterInputDeviceListener(listener)
        }
    }
    return when (mode) {
        "always" -> true
        "never" -> false
        else -> !pads
    }
}

private fun hasGamepad(): Boolean =
    android.view.InputDevice.getDeviceIds().any { id ->
        val d = android.view.InputDevice.getDevice(id) ?: return@any false
        val s = d.sources
        !d.isVirtual && ((s and android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD ||
            (s and android.view.InputDevice.SOURCE_JOYSTICK) == android.view.InputDevice.SOURCE_JOYSTICK)
    }

/** The note after loading a save slot: Select (or a tap) goes back to where the game was. */
@Composable
fun UndoNote(
    text: String,
    onUndo: () -> Unit,
) {
    val p = LocalPal.current
    Row(
        Modifier.heightIn(min = 52.dp).clip(RoundedCornerShape(26.dp)).fireSolid(LocalFire.current, RoundedCornerShape(26.dp))
            .pointerInput(text) { detectTapGestures { onUndo() } }
            .padding(start = 20.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Label(text, size = 15)
        if (com.swordfish.lemuroid.app.flint.Controller.inUse) HintItems(listOf("Select" to "Undo")) else Label("Tap to undo", size = 14, color = p.sub)
    }
}

/** Fade when not touched (the board "Pause menu Controls page"): Off, or after 3, 5 or 10 seconds; a touch brings them back. */
@Composable
fun FadeRow(changed: () -> Unit) {
    val ctx = LocalContext.current
    val picker = LocalPicker.current
    val secs = listOf(0, 3, 5, 10)
    val names = listOf("Off", "After 3 seconds", "After 5 seconds", "After 10 seconds")
    val cur = secs.indexOf(com.swordfish.lemuroid.app.flint.FlintPrefs.padFade(ctx)).coerceAtLeast(0)
    SettingRow("Fade when not touched", "The on-screen buttons fade out when not used; a touch brings them back", names[cur]) {
        picker?.invoke(
            com.swordfish.lemuroid.app.flint.Dlg.Pick("Fade when not touched", names, cur) { i ->
                com.swordfish.lemuroid.app.flint.FlintPrefs.setPadFade(ctx, secs[i])
                PadStyleVersion.value.intValue++
                changed()
            },
        )
    }
}

/** Game buttons in Settings: which of the controller's buttons is the game's A, in every game. */
@Composable
fun GameButtonsRow(changed: () -> Unit) {
    val ctx = LocalContext.current
    val picker = LocalPicker.current
    val gb = com.swordfish.lemuroid.app.flint.GameButtons
    val layouts = gb.Layout.values().toList()
    val layout = gb.layout(ctx)
    SettingRow("Game buttons", "Which button is the game's A, in every game. Each core can have its own in the pause menu", layout.title) {
        picker?.invoke(
            com.swordfish.lemuroid.app.flint.Dlg.Pick("Game buttons", layouts.map { it.title }, layouts.indexOf(layout), subs = layouts.map { it.sub }) { i ->
                gb.setLayout(ctx, layouts[i])
                changed()
            },
        )
    }
}
