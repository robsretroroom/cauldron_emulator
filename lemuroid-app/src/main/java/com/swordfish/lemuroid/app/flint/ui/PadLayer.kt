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
import com.swordfish.lemuroid.app.flint.PadLayouts.El
import com.swordfish.lemuroid.app.flint.PadLayouts.Kind
import com.swordfish.touchinput.radial.ui.LemuroidButtonForeground
import com.swordfish.touchinput.radial.ui.LemuroidControlBackground
import com.swordfish.touchinput.radial.ui.LemuroidCrossForeground
import com.swordfish.touchinput.radial.ui.N64CButtonsForeground
import gg.padkit.PadKitScope
import androidx.compose.foundation.shape.CircleShape
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronTouchShape
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.FireTouchControl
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
    Box(Modifier.fillMaxSize()) {
        els.filter { !it.hidden }.forEach { e ->
            Box(
                Modifier
                    .offset((e.x * wDp - e.size / 2f).dp, (e.y * hDp - e.size / 2f).dp)
                    .size(e.size.dp)
                    .alpha(e.opacity.coerceIn(0.15f, 1f)),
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
                            foreground = { dir -> com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadCross(look, dir.value, e.size.dp) },
                        )
                    Kind.CBUTTONS ->
                        ControlCross(
                            id = Id.DiscreteDirection(e.source),
                            allowDiagonals = false,
                            background = { },
                            foreground = { dir -> com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadCButtons(look, f, dir.value) },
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
            update(moving()) { e ->
                val hx = e.size / 2f / wDp
                val hy = e.size / 2f / hDp
                e.copy(x = (e.x + dx).coerceIn(hx, 1f - hx), y = (e.y + dy).coerceIn(hy, 1f - hy))
            }
        }

        fun snapNow() {
            if (!snap) return
            update(moving()) { e -> e.copy(x = (e.x * 100f).let { kotlin.math.round(it) } / 100f, y = (e.y * 100f).let { kotlin.math.round(it) } / 100f) }
        }

        fun resize(k: Float) {
            push()
            update(moving()) { it.copy(size = (it.size * k).coerceIn(32f, 260f)) }
        }

        fun nextSelection(d: Int) {
            val visible = els.map { it.id }
            val i = visible.indexOf(selected).let { if (it < 0) 0 else it }
            selected = visible[(i + d + visible.size) % visible.size]
            alone = false
        }

        fun saveChoice(i: Int) {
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
                saving ->
                    when (code) {
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            saveIndex = (saveIndex - 1).coerceAtLeast(0)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            saveIndex = (saveIndex + 1).coerceAtMost(5)
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                            saveChoice(saveIndex)
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BACK -> {
                            saving = false
                            true
                        }
                        else -> true
                    }
                code == KeyEvent.KEYCODE_DPAD_LEFT -> {
                    push()
                    move(-0.01f, 0f)
                    true
                }
                code == KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    push()
                    move(0.01f, 0f)
                    true
                }
                code == KeyEvent.KEYCODE_DPAD_UP -> {
                    push()
                    move(0f, -0.01f)
                    true
                }
                code == KeyEvent.KEYCODE_DPAD_DOWN -> {
                    push()
                    move(0f, 0.01f)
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
                    } else {
                        alone = !alone
                    }
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_X -> {
                    if (linkMode) {
                        linkPicked(els, picked)
                    } else {
                        push()
                        update(listOfNotNull(selected)) { it.copy(hidden = !it.hidden) }
                    }
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_Y -> {
                    push()
                    selected?.let { id -> update(listOf(id)) { it.copy(group = it.id) } }
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_SELECT -> {
                    linkMode = !linkMode
                    picked.clear()
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_START -> {
                    saving = true
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_B || code == KeyEvent.KEYCODE_BACK -> {
                    if (linkMode) linkMode = false else saving = true
                    true
                }
                else -> false
            }
        })
        DisposableEffect(Unit) {
            PadEditorKeys.handler = { keys(it) }
            onDispose { PadEditorKeys.handler = null }
        }

        val density = LocalDensity.current
        Box(Modifier.fillMaxSize().background(f.bg.copy(alpha = 0.55f))) {
            // a light grid helps line buttons up
            if (snap) {
                Column(Modifier.fillMaxSize()) {
                    repeat(20) {
                        Box(Modifier.fillMaxWidth().weight(1f).border(0.5.dp, f.text.copy(alpha = 0.06f)))
                    }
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
                        // the selected one glows in the accent, as a focused tile
                        .then(if (isSel) Modifier.shadow(10.dp, shape, ambientColor = f.accent, spotColor = f.accent) else Modifier)
                        .clip(shape)
                        .background(if (isSel) f.accent.copy(alpha = 0.18f) else f.text.copy(alpha = 0.04f + 0.06f * e.opacity))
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
                                }
                                selected = e.id
                            }
                        }
                        .pointerInput(e.id + "drag") {
                            detectDragGestures(
                                onDragStart = {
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
                    linkMode = !linkMode
                    picked.clear()
                }
                Chip("Snap", null, snap) { snap = !snap }
                Chip("Undo", null, false) { undo() }
                Chip("Done", null, false) { saving = true }
            }

            // the selected button's panel, or the link panel
            val s = sel()
            Box(Modifier.align(Alignment.Center)) {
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
                } else if (s != null && !saving) {
                    ButtonPanel(
                        s,
                        alone,
                        els.count { it.group == s.group } > 1,
                        onSize = { v ->
                            update(moving()) { it.copy(size = v) }
                        },
                        onOpacity = { v -> update(moving()) { it.copy(opacity = v) } },
                        onAlone = { alone = !alone },
                        onHide = {
                            push()
                            update(listOf(s.id)) { it.copy(hidden = !it.hidden) }
                        },
                        onReset = {
                            push()
                            val d = defaults.firstOrNull { it.id == s.id }
                            if (d != null) update(listOf(s.id)) { d }
                        },
                        onUnlink = {
                            push()
                            update(listOf(s.id)) { it.copy(group = it.id) }
                            alone = false
                        },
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
                    if (linkMode) {
                        listOf("A" to "Pick", "X" to "Link", "Select" to "Leave link mode")
                    } else {
                        listOf("D-pad" to "Move", "L1 R1" to "Next button", "L2 R2" to "Size", "A" to if (alone) "Move with group" else "Move alone", "X" to "Hide", "Start" to "Done")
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
    onClick: () -> Unit,
) {
    val f = LocalFire.current
    val shape = RoundedCornerShape(17.dp)
    Row(
        Modifier.heightIn(min = 34.dp).clip(shape)
            .then(if (on) Modifier.background(f.accent, shape) else Modifier.background(f.text.copy(alpha = 0.08f), shape).border(1.dp, f.line, shape))
            .pointerInput(label) { detectTapGestures { onClick() } }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = if (on) f.onAccent else f.text, modifier = Modifier.size(16.dp))
        Label(label, size = 14, color = if (on) f.onAccent else f.text, weight = FontWeight.SemiBold)
    }
}

@Composable
private fun ButtonPanel(
    e: El,
    alone: Boolean,
    hasGroup: Boolean,
    onSize: (Float) -> Unit,
    onOpacity: (Float) -> Unit,
    onAlone: () -> Unit,
    onHide: () -> Unit,
    onReset: () -> Unit,
    onUnlink: () -> Unit,
) {
    val p = LocalPal.current
    Column(
        Modifier.width(360.dp).shadow(24.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)).fireSolid(LocalFire.current, RoundedCornerShape(22.dp)).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                style = fireTitle(22.sp, p.text),
                maxLines = 1,
            )
            if (hasGroup) Pill(if (alone) "Moves alone" else "Moves with its group", !alone)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label("Size", Modifier.width(70.dp), 14)
            Slider(
                e.size,
                onSize,
                Modifier.weight(1f),
                valueRange = 32f..260f,
                colors = SliderDefaults.colors(thumbColor = p.text, activeTrackColor = p.accent, inactiveTrackColor = LocalFire.current.coal),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label("Opacity", Modifier.width(70.dp), 14)
            Slider(
                e.opacity,
                onOpacity,
                Modifier.weight(1f),
                valueRange = 0.15f..1f,
                colors = SliderDefaults.colors(thumbColor = p.text, activeTrackColor = p.accent, inactiveTrackColor = LocalFire.current.coal),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (hasGroup) Chip(if (alone) "Move with group" else "Move alone", null, alone, onAlone)
            Chip(if (e.hidden) "Show" else "Hide", KitIcons.hide, e.hidden, onHide)
            Chip("Reset", null, false, onReset)
            if (hasGroup) Chip("Unlink", null, false, onUnlink)
        }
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
            Chip("Link $picked picked", null, picked >= 2, onLink)
            Chip("Unlink", null, false, onUnlink)
            Chip("Default groups", null, false, onDefaults)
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
                        .pointerInput(i) { detectTapGestures { onChoose(i) } }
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
