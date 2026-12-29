package com.swordfish.lemuroid.app.flint.ui

import com.swordfish.lemuroid.app.flint.ui.firelight.FireType
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swordfish.lemuroid.app.flint.PadLayouts
import com.swordfish.lemuroid.app.flint.PadLayouts.El
import com.swordfish.lemuroid.app.flint.PadLayouts.Kind
import com.swordfish.lemuroid.app.flint.Sounds
import com.swordfish.lemuroid.app.flint.ui.firelight.FireFocusKind
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSound
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.FireSurface
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.ProvideFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.fire
import com.swordfish.lemuroid.app.flint.ui.firelight.fireFocus
import com.swordfish.lemuroid.app.flint.ui.firelight.fireFocusFill
import com.swordfish.lemuroid.app.flint.ui.firelight.fireInk
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSolid
import com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle

/** The grid of the layout editor: 20 cells across and down, a line every 5 %. Snap puts a button's middle on a line. */
private const val GRID = 20f

/**
 * The fixed groups (the board "Layout editor simpler"): the D-pad, the face buttons, the N64's C buttons, the shoulder
 * buttons, Select and Start; each stick, each extra and the menu key on their own. Groups saved by the old editor's Link
 * mode keep their places, but move with these groups now.
 */
private fun groupOf(
    e: El,
    defaults: Map<String, El>,
): String {
    val base = defaults[e.id]?.group ?: e.group
    return when {
        e.key == PadLayouts.MENU -> e.id
        base == "sticks" || base == "extras" -> e.id
        else -> base
    }
}

/** The name of a part, as the window's title says it. */
private fun partName(e: El): String =
    when (e.kind) {
        Kind.CROSS -> "D-pad"
        Kind.ANALOG -> "Stick"
        Kind.CBUTTONS -> "C buttons"
        Kind.BUTTON ->
            "Button " + (
                e.label?.let { if (e.group == "system") it.lowercase().replaceFirstChar { c -> c.uppercase() } else it }
                    ?: when (e.key) {
                        KeyEvent.KEYCODE_BUTTON_SELECT -> "Select"
                        KeyEvent.KEYCODE_BUTTON_START -> "Start"
                        PadLayouts.MENU -> "Menu"
                        else -> ""
                    }
            )
    }

private fun groupName(group: String): String? =
    when (group) {
        "face" -> "Face buttons"
        "dpad" -> "D-pad"
        "shoulders" -> "Shoulder buttons"
        "system" -> "Select and Start"
        "cbuttons" -> "C buttons"
        else -> null
    }

/** A part drawn as it is in the game, in the chosen style, not pressed. */
@Composable
private fun PadPart(
    e: El,
    look: com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadLook,
) {
    val f = LocalFire.current
    val round = e.group == "face" || e.group == "extras" || e.key == PadLayouts.MENU
    val label =
        when {
            e.label != null -> if (e.group == "system") e.label.lowercase().replaceFirstChar { it.uppercase() } else e.label
            e.icon == com.swordfish.touchinput.controller.R.drawable.button_coin -> "Coin"
            e.key == KeyEvent.KEYCODE_BUTTON_SELECT -> "Select"
            e.key == KeyEvent.KEYCODE_BUTTON_START -> "Start"
            else -> null
        }
    val icon = if (e.key == KeyEvent.KEYCODE_BUTTON_SELECT || e.key == KeyEvent.KEYCODE_BUTTON_START) null else e.icon?.let { androidx.compose.ui.res.painterResource(it) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (e.kind) {
            Kind.BUTTON ->
                com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadKey(
                    look,
                    round = round,
                    pressed = false,
                    width = e.size.dp,
                    height = if (round) e.size.dp else (e.size * 0.46f).dp,
                    label = label,
                    icon = icon,
                )
            Kind.CROSS -> com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadCross(look, androidx.compose.ui.geometry.Offset.Zero, e.size.dp)
            Kind.CBUTTONS -> com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadCButtons(look, f, androidx.compose.ui.geometry.Offset.Zero)
            Kind.ANALOG ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadStickBase(look)
                    com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadKey(look, round = true, pressed = false, width = (e.size * 0.44f).dp, height = (e.size * 0.44f).dp)
                }
        }
    }
}

/**
 * The on-screen layout editor (the board "Layout editor simpler", third version). The buttons as they are in the game; a
 * tap picks a group, a second tap one of its buttons; a drag moves what is picked, the ring's handle makes it bigger or
 * smaller, Edit opens its window; a button dropped on another swaps with it. One bar: whose layout it is (Only this game),
 * Snap, Undo, Reset, Done. Done saves at once; leaving with B or Back after a change asks first.
 */
/** The layout's name at the bar's start, in the title type so it stands out (board "Editor bar name", 1). */
@Composable
private fun BarTitle(
    title: String,
    modifier: Modifier = Modifier,
) = androidx.compose.foundation.text.BasicText(title, modifier, style = fireTitle(FireType.MENU_TITLE, LocalFire.current.text), maxLines = 1)

/**
 * The bar's parts in one row while they fit. Otherwise, with a controller, two rows of four columns, each column
 * starting at the same place and the name first; by touch, the name and the switch on top with the four buttons
 * spread evenly under them (board "Editor bar name", B3-1).
 */
@Composable
private fun BarRows(
    touch: Boolean,
    content: @Composable () -> Unit,
) = androidx.compose.ui.layout.Layout(content) { ms, c ->
    val ps = ms.map { it.measure(c.copy(minWidth = 0, minHeight = 0)) }
    val gap = (if (touch) 8.dp else FireSpec.HINT_GAP).roundToPx()
    val rowGap = 6.dp.roundToPx()
    val oneW = ps.sumOf { it.width } + gap * (ps.size - 1)
    if (oneW <= c.maxWidth) {
        val h = ps.maxOf { it.height }
        layout(oneW, h) {
            var x = 0
            ps.forEach {
                it.placeRelative(x, (h - it.height) / 2)
                x += it.width + gap
            }
        }
    } else if (touch) {
        val top = ps.take(2)
        val bot = ps.drop(2)
        val g1 = 14.dp.roundToPx()
        val w = maxOf(top.sumOf { it.width } + g1 * (top.size - 1), bot.sumOf { it.width } + gap * (bot.size - 1))
        val h1 = top.maxOf { it.height }
        val h2 = bot.maxOf { it.height }
        layout(w, h1 + rowGap + h2) {
            var x = 0
            top.forEach {
                it.placeRelative(x, (h1 - it.height) / 2)
                x += it.width + g1
            }
            val step = if (bot.size > 1) (w - bot.sumOf { it.width }) / (bot.size - 1) else 0
            x = 0
            bot.forEach {
                it.placeRelative(x, h1 + rowGap + (h2 - it.height) / 2)
                x += it.width + step
            }
        }
    } else {
        val cols = 4
        val colGap = FireSpec.HINT_GAP_LEAST.roundToPx()
        val rows = ps.chunked(cols)
        val colW = IntArray(cols) { i -> rows.maxOf { r -> r.getOrNull(i)?.width ?: 0 } }
        val rowH = rows.map { r -> r.maxOf { it.height } }
        layout(colW.sum() + colGap * (cols - 1), rowH.sum() + rowGap * (rows.size - 1)) {
            var y = 0
            rows.forEachIndexed { ri, r ->
                var x = 0
                r.forEachIndexed { i, p ->
                    p.placeRelative(x, y + (rowH[ri] - p.height) / 2)
                    x += colW[i] + colGap
                }
                y += rowH[ri] + rowGap
            }
        }
    }
}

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
        val ctx = LocalContext.current
        val f = LocalFire.current
        val anim = LocalFireAnimate.current
        val density = LocalDensity.current
        // outside HearthScale, so asked the way it asks: the screen's controller mode, else a controller in use
        val controller =
            when (ScaleOverride.controller ?: com.swordfish.lemuroid.app.flint.FlintPrefs.controllerMode(ctx)) {
                1 -> true
                2 -> false
                else -> com.swordfish.lemuroid.app.flint.ui.firelight.FireController.inUse
            }
        val look =
            remember(ThemeVersion.value, PadStyleVersion.value.intValue) {
                com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.cauldronPadLook(
                    com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadStyle.of(com.swordfish.lemuroid.app.flint.FlintPrefs.padStyle(ctx)),
                    currentPalette(ctx).fire(),
                )
            }
        val all = remember { com.swordfish.lemuroid.app.flint.FlintPrefs.padOpacity(ctx) / 100f }
        val defaultsById = remember(defaults) { defaults.associateBy { it.id } }
        val els = remember { mutableStateListOf<El>().also { it.addAll(start) } }
        val history = remember { mutableStateListOf<List<El>>() }
        var snap by remember { mutableStateOf(true) }
        var onlyGame by remember { mutableStateOf(savedFor == PadLayouts.Scope.GAME) }
        // what is picked: the group of [sel], or [sel] alone when [one]
        var sel by remember { mutableStateOf<String?>(if (controller) start.firstOrNull()?.id else null) }
        var one by remember { mutableStateOf(false) }
        var oneNote by remember { mutableStateOf(0) }
        var window by remember { mutableStateOf(false) }
        var windowIndex by remember { mutableStateOf(0) }
        var windowStart by remember { mutableStateOf<List<El>>(emptyList()) }
        var options by remember { mutableStateOf(false) }
        var optionsIndex by remember { mutableStateOf(0) }
        var leaving by remember { mutableStateOf(false) }
        var leaveIndex by remember { mutableStateOf(2) }
        var resetting by remember { mutableStateOf(false) }
        var swapTarget by remember { mutableStateOf<String?>(null) }
        var dragStart by remember { mutableStateOf<El?>(null) }
        val upright = hDp > wDp

        fun el(id: String?): El? = els.firstOrNull { it.id == id }

        fun groupIds(id: String?): List<String> {
            val s = el(id) ?: return emptyList()
            val g = groupOf(s, defaultsById)
            return els.filter { groupOf(it, defaultsById) == g }.map { it.id }
        }

        fun picked(): List<String> = if (sel == null) emptyList() else if (one) listOf(sel!!) else groupIds(sel)

        fun push() {
            history.add(els.toList())
            if (history.size > 40) history.removeAt(0)
        }

        fun update(
            ids: List<String>,
            change: (El) -> El,
        ) {
            for (i in els.indices) if (els[i].id in ids) els[i] = change(els[i])
        }

        /** Moves what is picked as one: it stops as soon as one of its parts reaches the edge. */
        fun move(
            dx: Float,
            dy: Float,
        ) {
            val group = els.filter { it.id in picked() }
            if (group.isEmpty()) return
            fun limit(
                d: Float,
                lo: Float,
                hi: Float,
            ) = if (lo > hi) 0f else d.coerceIn(lo, hi)
            val mx = limit(dx, group.maxOf { it.size / 2f / wDp - it.x }, group.minOf { 1f - it.size / 2f / wDp - it.x })
            val my = limit(dy, group.maxOf { it.size / 2f / hDp - it.y }, group.minOf { 1f - it.size / 2f / hDp - it.y })
            update(group.map { it.id }) { it.copy(x = it.x + mx, y = it.y + my) }
        }

        fun snapNow() {
            if (!snap) return
            val s = el(sel) ?: return
            move(kotlin.math.round(s.x * GRID) / GRID - s.x, kotlin.math.round(s.y * GRID) / GRID - s.y)
        }

        fun nudge(
            sx: Int,
            sy: Int,
        ) {
            if (sel == null) return
            push()
            val before = el(sel)?.let { it.x to it.y }
            val step = if (snap) 1f / GRID else 0.01f
            move(sx * step, sy * step)
            snapNow()
            Sounds.step(el(sel)?.let { it.x to it.y } != before)
        }

        /** Makes what is picked bigger or smaller from its middle: the gaps between its parts grow with them. */
        fun scaleBy(k: Float) {
            val group = els.filter { it.id in picked() }
            if (group.isEmpty()) return
            val cx = group.map { it.x }.average().toFloat()
            val cy = group.map { it.y }.average().toFloat()
            val kk = group.minOf { (it.size * k).coerceIn(32f, 260f) / it.size }.coerceAtMost(group.maxOf { (it.size * k).coerceIn(32f, 260f) / it.size })
            update(group.map { it.id }) { it.copy(size = it.size * kk, x = cx + (it.x - cx) * kk, y = cy + (it.y - cy) * kk) }
            move(0f, 0f)
        }

        fun defaultSize(e: El): Float = defaultsById[e.id]?.size ?: e.size

        fun stepSize(d: Int) {
            val s = el(sel) ?: return
            val base = defaultSize(s)
            val target = (kotlin.math.round(s.size / base * 20f) / 20f + d * 0.05f) * base
            val before = s.size
            scaleBy(target / s.size)
            Sounds.step(el(sel)?.size != before)
        }

        fun stepOpacity(d: Int) {
            val s = el(sel) ?: return
            val v = (kotlin.math.round(s.opacity * 20f) / 20f + d * 0.05f).coerceIn(0.15f, 1f)
            update(picked()) { it.copy(opacity = v) }
            Sounds.step(v != s.opacity)
        }

        fun canHide(): Boolean = picked().none { el(it)?.key == PadLayouts.MENU }

        fun hideToggle() {
            val hidden = picked().all { el(it)?.hidden == true }
            update(picked()) { it.copy(hidden = !hidden) }
            Sounds.play(if (hidden) FireSound.Select else FireSound.Back)
        }

        // Arrangement: the four face buttons A, B, X, Y as on the console's pad, or with A at the bottom; two face buttons
        // in their order or the other way round
        fun faces(): List<El> = els.filter { groupOf(it, defaultsById) == "face" }

        fun hasArrangement(): Boolean {
            if (sel == null || one || el(sel)?.let { groupOf(it, defaultsById) } != "face") return false
            val labels = faces().mapNotNull { it.label }.toSet()
            return faces().size == 2 || labels == setOf("A", "B", "X", "Y")
        }

        fun arrangementAlt(): Boolean {
            val fs = faces()
            if (fs.size == 2) return (fs[0].x > fs[1].x) != (defaultsById[fs[0].id]!!.x > defaultsById[fs[1].id]!!.x)
            val bottom = fs.maxByOrNull { it.y } ?: return false
            return bottom.label == "A"
        }

        fun toggleArrangement() {
            val fs = faces()
            if (fs.size == 2) {
                val (a, b) = fs
                update(listOf(a.id)) { it.copy(x = b.x, y = b.y) }
                update(listOf(b.id)) { it.copy(x = a.x, y = a.y) }
            } else {
                // the four places, wherever the group stands now: right, bottom, left and top of its middle
                val cx = fs.map { it.x }.average().toFloat()
                val cy = fs.map { it.y }.average().toFloat()
                fun place(e: El) =
                    when {
                        kotlin.math.abs(e.x - cx) * wDp >= kotlin.math.abs(e.y - cy) * hDp -> if (e.x > cx) "right" else "left"
                        else -> if (e.y > cy) "bottom" else "top"
                    }
                val spots = fs.associate { place(it) to (it.x to it.y) }
                val want =
                    if (arrangementAlt()) {
                        mapOf("A" to "right", "B" to "bottom", "Y" to "left", "X" to "top")
                    } else {
                        mapOf("A" to "bottom", "B" to "right", "X" to "left", "Y" to "top")
                    }
                fs.forEach { e ->
                    val spot = spots[want[e.label]] ?: return@forEach
                    update(listOf(e.id)) { it.copy(x = spot.first, y = spot.second) }
                }
            }
            Sounds.switched()
        }

        fun swap(
            a: El,
            b: El,
        ) {
            update(listOf(a.id)) { it.copy(x = b.x, y = b.y, size = b.size) }
            update(listOf(b.id)) { it.copy(x = a.x, y = a.y, size = a.size) }
        }

        fun windowItems(): List<String> =
            listOf("size", "opacity") + (if (hasArrangement()) listOf("arrange") else emptyList()) +
                (if (canHide()) listOf("hide") else emptyList()) + listOf("cancel", "apply")

        fun openWindow() {
            if (sel == null || options) return
            windowStart = els.toList()
            windowIndex = 0
            window = true
            Sounds.opened()
        }

        fun cancelWindow() {
            els.clear()
            els.addAll(windowStart)
            window = false
            Sounds.closed()
        }

        fun applyWindow() {
            if (els.toList() != windowStart) {
                history.add(windowStart)
                if (history.size > 40) history.removeAt(0)
            }
            window = false
            Sounds.play(FireSound.Select)
        }

        fun windowDo(item: String) {
            when (item) {
                "arrange" -> toggleArrangement()
                "hide" -> hideToggle()
                "cancel" -> cancelWindow()
                "apply" -> applyWindow()
            }
        }

        fun windowKey(code: Int): Boolean {
            val items = windowItems()
            val i = windowIndex.coerceIn(0, items.size - 1)
            val values = if (hasArrangement()) 3 else 2
            val actions = items.size - 2
            val was = windowIndex
            when (code) {
                KeyEvent.KEYCODE_DPAD_UP -> windowIndex = if (i <= values - 1) (i - 1).coerceAtLeast(0) else if (upright && i >= actions && actions > values) values else values - 1
                KeyEvent.KEYCODE_DPAD_DOWN -> windowIndex = if (i < values) i + 1 else if (upright && i < actions) items.size - 1 else i
                KeyEvent.KEYCODE_DPAD_LEFT ->
                    when (items[i]) {
                        "size" -> stepSize(-1)
                        "opacity" -> stepOpacity(-1)
                        "arrange" -> toggleArrangement()
                        else -> windowIndex = (i - 1).coerceAtLeast(values)
                    }
                KeyEvent.KEYCODE_DPAD_RIGHT ->
                    when (items[i]) {
                        "size" -> stepSize(1)
                        "opacity" -> stepOpacity(1)
                        "arrange" -> toggleArrangement()
                        else -> windowIndex = (i + 1).coerceAtMost(items.size - 1)
                    }
                KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> if (i >= values - (if (hasArrangement()) 1 else 0) && items[i] != "size" && items[i] != "opacity") windowDo(items[i])
                KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BACK -> cancelWindow()
            }
            val moves = code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN || (i >= values && (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT))
            if (moves) Sounds.step(windowIndex != was)
            return true
        }

        fun pickTap(e: El) {
            val g = groupOf(e, defaultsById)
            val pickedGroup = el(sel)?.let { groupOf(it, defaultsById) }
            when {
                // a second tap on a button of the picked group: just that button (a group of one has nothing finer)
                !one && pickedGroup == g && groupIds(e.id).size > 1 -> {
                    sel = e.id
                    one = true
                    oneNote++
                }
                // a tap on the button picked alone: the whole group again
                one && sel == e.id -> one = false
                else -> {
                    sel = e.id
                    one = false
                }
            }
            Sounds.play(FireSound.Select)
        }

        fun nextGroup(d: Int) {
            val order = els.map { groupOf(it, defaultsById) }.distinct()
            if (order.isEmpty()) return
            if (one) {
                val ids = groupIds(sel)
                val i = ids.indexOf(sel).coerceAtLeast(0)
                sel = ids[(i + d + ids.size) % ids.size]
            } else {
                val cur = el(sel)?.let { groupOf(it, defaultsById) }
                val i = order.indexOf(cur)
                val next = order[((if (i < 0) -1 else i) + d + order.size) % order.size]
                sel = els.first { groupOf(it, defaultsById) == next }.id
            }
            Sounds.step(true)
        }

        fun done() {
            onSave(els.toList(), if (onlyGame) PadLayouts.Scope.GAME else PadLayouts.Scope.SYSTEM)
        }

        fun leave() {
            if (els.toList() == start) {
                Sounds.play(FireSound.Back)
                onCancel()
            } else {
                leaving = true
                leaveIndex = 2
                Sounds.opened()
            }
        }

        fun leaveChoice(i: Int) {
            leaving = false
            when (i) {
                0 -> Sounds.closed()
                1 -> {
                    Sounds.play(FireSound.Back)
                    onCancel()
                }
                else -> {
                    Sounds.play(FireSound.Select)
                    done()
                }
            }
        }

        fun undo() {
            val last = history.removeLastOrNull() ?: return
            els.clear()
            els.addAll(last)
        }

        val bar = listOf("only", "snap", "undo", "reset", "done")

        fun barDo(item: String) {
            when (item) {
                "only" -> {
                    onlyGame = !onlyGame
                    Sounds.switched()
                }
                "snap" -> {
                    snap = !snap
                    Sounds.switched()
                }
                "undo" -> {
                    undo()
                    Sounds.play(FireSound.Back)
                }
                "reset" -> {
                    resetting = true
                    Sounds.opened()
                }
                "done" -> {
                    Sounds.play(FireSound.Select)
                    done()
                }
            }
        }

        val keys by rememberUpdatedState<(Int) -> Boolean>({ code ->
            when {
                leaving ->
                    when (code) {
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            Sounds.step(leaveIndex > 0)
                            leaveIndex = (leaveIndex - 1).coerceAtLeast(0)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            Sounds.step(leaveIndex < 2)
                            leaveIndex = (leaveIndex + 1).coerceAtMost(2)
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                            leaveChoice(leaveIndex)
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BACK -> {
                            leaveChoice(0)
                            true
                        }
                        else -> true
                    }
                resetting ->
                    when (code) {
                        KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                            push()
                            els.clear()
                            els.addAll(defaults)
                            resetting = false
                            Sounds.play(FireSound.Select)
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BACK -> {
                            resetting = false
                            Sounds.closed()
                            true
                        }
                        else -> true
                    }
                window -> windowKey(code)
                options ->
                    when (code) {
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            Sounds.step(optionsIndex > 0)
                            optionsIndex = (optionsIndex - 1).coerceAtLeast(0)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            Sounds.step(optionsIndex < bar.size - 1)
                            optionsIndex = (optionsIndex + 1).coerceAtMost(bar.size - 1)
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                            barDo(bar[optionsIndex])
                            true
                        }
                        KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_BUTTON_SELECT -> {
                            options = false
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
                    nextGroup(-1)
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_R1 -> {
                    nextGroup(1)
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_L2 -> {
                    push()
                    scaleBy(0.92f)
                    Sounds.step(true)
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_R2 -> {
                    push()
                    scaleBy(1.08f)
                    Sounds.step(true)
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_A -> {
                    if (sel != null && groupIds(sel).size > 1) {
                        one = !one
                        if (one) oneNote++
                        Sounds.switched()
                    }
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_X -> {
                    openWindow()
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_Y -> {
                    // swaps the button picked alone with the next one of its group
                    if (one) {
                        val ids = groupIds(sel)
                        val i = ids.indexOf(sel)
                        val other = el(ids[(i + 1) % ids.size])
                        val me = el(sel)
                        if (me != null && other != null && other.id != me.id) {
                            push()
                            swap(me, other)
                            Sounds.play(FireSound.Select)
                        }
                    }
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_SELECT -> {
                    options = true
                    optionsIndex = 0
                    Sounds.opened()
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_START -> {
                    Sounds.play(FireSound.Select)
                    done()
                    true
                }
                code == KeyEvent.KEYCODE_BUTTON_B || code == KeyEvent.KEYCODE_BACK -> {
                    leave()
                    true
                }
                else -> false
            }
        })
        DisposableEffect(Unit) {
            // one key, one sound (Hearth's Sounds.tap)
            PadEditorKeys.handler = { code -> Sounds.tap(null) { keys(code) } }
            onDispose { PadEditorKeys.handler = null }
        }

        Box(
            Modifier.fillMaxSize().background(f.bg.copy(alpha = 0.45f)).pointerInput(Unit) {
                // a tap on empty space picks nothing
                detectTapGestures {
                    if (!window && !leaving && !resetting) {
                        sel = null
                        one = false
                    }
                }
            },
        ) {
            // the grid over the whole screen: a line every 5 %, the middle lines a little stronger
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
            // the parts, as in the game
            els.forEach { e ->
                val partShape = if (e.kind == Kind.CROSS) RoundedCornerShape((e.size * 0.2f).dp) else CircleShape
                Box(
                    Modifier
                        .offset((e.x * wDp - e.size / 2f).dp, (e.y * hDp - e.size / 2f).dp)
                        .size(e.size.dp)
                        .alpha(if (e.hidden) 0.3f else e.opacity.coerceIn(0.15f, 1f) * all)
                        .pointerInput(e.id) {
                            detectTapGestures {
                                if (!window) Sounds.tap(null) { pickTap(e) }
                            }
                        }
                        .pointerInput(e.id + "drag") {
                            detectDragGestures(
                                onDragStart = {
                                    if (window) applyWindow()
                                    if (e.id !in picked()) {
                                        sel = e.id
                                        one = false
                                    }
                                    push()
                                    dragStart = el(e.id)
                                },
                                onDragEnd = {
                                    val target = el(swapTarget)
                                    val me = el(sel)
                                    val from = dragStart
                                    if (one && target != null && me != null && from != null) {
                                        // dropped on another button: the two trade places (the dragged one from where it started)
                                        update(listOf(me.id)) { it.copy(x = target.x, y = target.y, size = target.size) }
                                        update(listOf(target.id)) { it.copy(x = from.x, y = from.y, size = from.size) }
                                        Sounds.play(FireSound.Select)
                                    } else {
                                        snapNow()
                                    }
                                    swapTarget = null
                                    dragStart = null
                                },
                                onDragCancel = {
                                    swapTarget = null
                                    dragStart = null
                                },
                            ) { change, amount ->
                                change.consume()
                                with(density) { move(amount.x.toDp().value / wDp, amount.y.toDp().value / hDp) }
                                if (one) {
                                    val me = el(sel)
                                    swapTarget =
                                        me?.let { m ->
                                            els.firstOrNull { o ->
                                                o.id != m.id && o.kind == Kind.BUTTON && m.kind == Kind.BUTTON &&
                                                    kotlin.math.hypot((o.x - m.x) * wDp, (o.y - m.y) * hDp) < o.size / 2f
                                            }?.id
                                        }
                                }
                            }
                        },
                ) {
                    PadPart(e, look)
                    // hidden in the game: faint here, with a crossed-out eye, so it can be picked and shown again
                    if (e.hidden) {
                        Icon(KitIcons.hide, null, tint = f.text, modifier = Modifier.align(Alignment.TopEnd).size(18.dp))
                    }
                }
                // the button it would swap with: a dashed ring
                if (swapTarget == e.id) {
                    Box(
                        Modifier
                            .offset((e.x * wDp - e.size / 2f - 6f).dp, (e.y * hDp - e.size / 2f - 6f).dp)
                            .size((e.size + 12f).dp)
                            .drawBehind {
                                drawCircle(f.text, style = Stroke(2.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
                            },
                    )
                }
            }
            // the ring round what is picked, its handle and the Edit pill
            val ids = picked()
            val group = els.filter { it.id in ids }
            if (group.isNotEmpty() && !leaving && !resetting) {
                val pad = 10f
                val x0 = group.minOf { it.x * wDp - it.size / 2f } - pad
                val y0 = group.minOf { it.y * hDp - it.size / 2f } - pad
                val x1 = group.maxOf { it.x * wDp + it.size / 2f } + pad
                val y1 = group.maxOf { it.y * hDp + it.size / 2f } + pad
                val w = x1 - x0
                val h = y1 - y0
                val shape = if (group.size == 1 && group[0].kind != Kind.CROSS) CircleShape else RoundedCornerShape(minOf(40f, minOf(w, h) / 2f).dp)
                Box(Modifier.offset(x0.dp, y0.dp).size(w.dp, h.dp).glowOutside(shape, f.accent))
                if (!window) {
                    // the handle: pulled outwards bigger, inwards smaller
                    Box(
                        Modifier
                            .offset((x1 - 16f).dp, (y1 - 16f).dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(f.accent)
                            .pointerInput(ids) {
                                detectDragGestures(onDragStart = { push() }) { change, amount ->
                                    change.consume()
                                    val grow = with(density) { (amount.x + amount.y).toDp().value }
                                    scaleBy(1f + grow / maxOf(w, h))
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.foundation.Canvas(Modifier.size(16.dp)) {
                            val s = size.width
                            val c = f.onAccent
                            val st = Stroke(2.4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            drawLine(c, androidx.compose.ui.geometry.Offset(s * 0.15f, s * 0.85f), androidx.compose.ui.geometry.Offset(s * 0.85f, s * 0.15f), st.width, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            drawLine(c, androidx.compose.ui.geometry.Offset(s * 0.55f, s * 0.15f), androidx.compose.ui.geometry.Offset(s * 0.85f, s * 0.15f), st.width, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            drawLine(c, androidx.compose.ui.geometry.Offset(s * 0.85f, s * 0.15f), androidx.compose.ui.geometry.Offset(s * 0.85f, s * 0.45f), st.width, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        }
                    }
                    // Edit, above the ring (under it when there is no room above)
                    val pillY = if (y0 > 110f) y0 - 44f else y1 + 10f
                    Box(
                        Modifier
                            .offset((x0 + w / 2f - 40f).dp, pillY.dp)
                            .size(80.dp, 34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(f.accent)
                            .pointerInput(ids) { detectTapGestures { Sounds.tap(null) { openWindow() } } },
                        contentAlignment = Alignment.Center,
                    ) { Label("Edit", size = FireType.HINT, color = f.onAccent, weight = FontWeight.Bold) }
                }
            }

            HearthScale { Box(Modifier.fillMaxSize()) {
                val title = if (onlyGame) "This game's layout" else "$systemName layout"
                // the one bar: with a controller the layout's name and the hints, Select shows the options
                if (controller && !options) {
                    val hints = hintsInOrder(
                        when {
                            window -> listOf("D-pad" to "Choose", "\u25C0/\u25B6" to "Change", "A" to "Press", "B" to "Cancel")
                            one -> listOf("D-pad" to "Move", "L1/R1" to "Next button", "L2/R2" to "Size", "A" to "Whole group", "X" to "Edit", "Y" to "Swap", "Start" to "Done")
                            else -> listOf("D-pad" to "Move", "L1/R1" to "Next group", "L2/R2" to "Size", "A" to "Just this button", "X" to "Edit", "Select" to "Options", "Start" to "Done")
                        },
                    )
                    Column(
                        Modifier.align(Alignment.TopCenter).padding(top = 12.dp, start = 12.dp, end = 12.dp).clip(RoundedCornerShape(26.dp)).fireSolid(f, RoundedCornerShape(26.dp))
                            .padding(horizontal = 16.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (upright) {
                            // held upright: the name, then the hints in two rows
                            BarTitle(title)
                            hints.chunked((hints.size + 1) / 2).forEach { part ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(FireSpec.HINT_GAP)) { part.forEach { HintItem(it.key, it.label, byName = true) } }
                            }
                        } else {
                            // one row while it fits; otherwise two rows in four lined-up columns, the name first (board "Editor bar name", B3-1)
                            BarRows(touch = false) {
                                BarTitle(title, Modifier.padding(end = 10.dp))
                                hints.forEach { HintItem(it.key, it.label, byName = true) }
                            }
                        }
                    }
                } else {
                    val chips: @Composable () -> Unit = {
                        BarSwitch("Only this game", onlyGame, controller && options && optionsIndex == 0) { Sounds.tap(null) { barDo("only") } }
                        EditorChip("Snap", null, snap, controller && options && optionsIndex == 1) { Sounds.tap(null) { barDo("snap") } }
                        EditorChip("Undo", null, false, controller && options && optionsIndex == 2) { Sounds.tap(null) { barDo("undo") } }
                        EditorChip("Reset", null, false, controller && options && optionsIndex == 3) { Sounds.tap(null) { barDo("reset") } }
                        EditorChip("Done", null, false, controller && options && optionsIndex == 4) { Sounds.tap(null) { barDo("done") } }
                    }
                    Column(
                        Modifier.align(Alignment.TopCenter).padding(top = 12.dp, start = 12.dp, end = 12.dp).clip(RoundedCornerShape(26.dp)).fireSolid(f, RoundedCornerShape(26.dp))
                            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (upright) {
                            // held upright: the name and the switch, then Snap, Undo, Reset and Done
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BarTitle(title, Modifier.weight(1f))
                                BarSwitch("Only this game", onlyGame, controller && options && optionsIndex == 0) { Sounds.tap(null) { barDo("only") } }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EditorChip("Snap", null, snap, controller && options && optionsIndex == 1) { Sounds.tap(null) { barDo("snap") } }
                                EditorChip("Undo", null, false, controller && options && optionsIndex == 2) { Sounds.tap(null) { barDo("undo") } }
                                EditorChip("Reset", null, false, controller && options && optionsIndex == 3) { Sounds.tap(null) { barDo("reset") } }
                                Spacer(Modifier.weight(1f))
                                EditorChip("Done", null, false, controller && options && optionsIndex == 4) { Sounds.tap(null) { barDo("done") } }
                            }
                        } else {
                            // one row while it fits; otherwise the name and the switch, with Snap, Undo, Reset and Done spread under them
                            BarRows(touch = true) {
                                BarTitle(title)
                                chips()
                            }
                        }
                    }
                }

                // the notes: one button picked, and what letting go does
                val me = el(sel)
                val target = el(swapTarget)
                val note =
                    when {
                        target != null && me != null -> "Let go to swap ${partName(me).removePrefix("Button ")} and ${partName(target).removePrefix("Button ")}"
                        else -> null
                    }
                var showOne by remember { mutableStateOf(false) }
                LaunchedEffect(oneNote) {
                    if (oneNote > 0) {
                        showOne = true
                        kotlinx.coroutines.delay(2500)
                        showOne = false
                    }
                }
                val shown = note ?: if (showOne && one && me != null && !controller) "Just ${partName(me).removePrefix("Button ")}. Tap again for the whole group" else null
                if (shown != null) {
                    Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 90.dp).clip(RoundedCornerShape(22.dp)).fireSolid(f, RoundedCornerShape(22.dp)).padding(horizontal = 18.dp, vertical = 9.dp)) {
                        Label(shown, size = FireType.BODY, weight = FontWeight.Medium)
                    }
                }

                // the window of what is picked
                if (window && me != null) {
                    val items = windowItems()
                    Box(Modifier.align(Alignment.Center).padding(top = if (controller) 70.dp else 60.dp)) {
                        EditWindow(
                            title = if (one || groupIds(sel).size == 1) partName(me) else groupName(groupOf(me, defaultsById)) ?: partName(me),
                            size = kotlin.math.round(me.size / defaultSize(me) * 100f).toInt(),
                            sizeFraction = (me.size - 32f) / (260f - 32f),
                            opacity = me.opacity,
                            arrangement = if (hasArrangement()) (if (faces().size == 2) (if (arrangementAlt()) "The other way round" else "As on the $systemName pad") else if (arrangementAlt()) "A at the bottom" else "As on the $systemName pad") else null,
                            hidden = if (canHide()) picked().all { el(it)?.hidden == true } else null,
                            focused = if (controller) items.getOrNull(windowIndex) else null,
                            upright = upright,
                            onStepSize = { stepSize(it) },
                            onStepOpacity = { stepOpacity(it) },
                            onDo = { windowDo(it) },
                        )
                    }
                }
                if (resetting) {
                    SmallDialog(
                        "Back to the default?",
                        "This layout goes back to how it was at first. Undo takes it back.",
                        listOf("Cancel", "Reset"),
                        if (controller) 1 else -1,
                    ) { i ->
                        if (i == 1) {
                            push()
                            els.clear()
                            els.addAll(defaults)
                            Sounds.play(FireSound.Select)
                        } else {
                            Sounds.closed()
                        }
                        resetting = false
                    }
                }
                if (leaving) {
                    SmallDialog(
                        "Save the $title?".replace("Save the This game's layout?", "Save this game's layout?"),
                        if (onlyGame) "Only this game gets it." else "Every $systemName game gets it, unless it has its own.",
                        listOf("Keep editing", "Don't save", "Save"),
                        if (controller) leaveIndex else -1,
                    ) { i -> leaveChoice(i) }
                }
            } }
        }
    } }
}

/** A switch in the editor's bar ("Only this game"). */
@Composable
private fun BarSwitch(
    label: String,
    on: Boolean,
    focused: Boolean,
    onClick: () -> Unit,
) {
    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.heightIn(min = 34.dp)
            .fireFocus(focused, FireFocusKind.Dense, 20.dp, f, anim)
            .clip(shape)
            .then(if (focused) Modifier.fireFocusFill(true, f, shape, anim) else Modifier.border(1.dp, f.line, shape))
            .pointerInput(label) { detectTapGestures { onClick() } }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Label(label, size = FireType.HINT, color = fireInk(focused, f.onFocus, f.text, anim), weight = FontWeight.SemiBold)
        Box(Modifier.size(40.dp, 24.dp).clip(RoundedCornerShape(12.dp)).background(if (on) f.accent else f.text.copy(alpha = 0.16f))) {
            Box(Modifier.align(if (on) Alignment.CenterEnd else Alignment.CenterStart).padding(3.dp).size(18.dp).clip(CircleShape).background(if (on) f.onAccent else f.text))
        }
    }
}

/** A chip of the editor: the bar's buttons and the window's tools. */
@Composable
private fun EditorChip(
    label: String,
    icon: ImageVector?,
    on: Boolean,
    focused: Boolean = false,
    onClick: () -> Unit,
) {
    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    val shape = RoundedCornerShape(20.dp)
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
            .pointerInput(label) { detectTapGestures { onClick() } }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val ink = if (on) f.onAccent else fireInk(focused, f.onFocus, f.text, anim)
        if (icon != null) Icon(icon, null, tint = ink, modifier = Modifier.size(16.dp))
        Label(label, size = FireType.HINT, color = ink, weight = FontWeight.SemiBold)
    }
}

/** The selected part: the accent ring, and a glow that stays outside it (never under its fill). */
private fun Modifier.glowOutside(
    shape: Shape,
    accent: Color,
): Modifier =
    drawBehind {
        val ring = 2.5.dp.toPx()
        for (i in 6 downTo 1) {
            val grow = ring + i * 2.dp.toPx()
            val o = shape.createOutline(androidx.compose.ui.geometry.Size(size.width + grow * 2, size.height + grow * 2), layoutDirection, this)
            translate(-grow, -grow) {
                drawOutline(o, accent.copy(alpha = 0.07f * (7 - i) / 6f), style = Stroke(2.dp.toPx()))
            }
        }
        val o = shape.createOutline(androidx.compose.ui.geometry.Size(size.width + ring, size.height + ring), layoutDirection, this)
        translate(-ring / 2f, -ring / 2f) { drawOutline(o, accent, style = Stroke(ring)) }
    }

/**
 * The window of what is picked (the board "Layout editor simpler", panel 4): Size and Opacity with their values, − and +,
 * Arrangement for the face buttons, Hide (Show for a hidden one; never for the menu key), Cancel and Apply. Held sideways
 * one row; upright Cancel and Apply stand under the tools at the right.
 */
@Composable
private fun EditWindow(
    title: String,
    size: Int,
    sizeFraction: Float,
    opacity: Float,
    arrangement: String?,
    hidden: Boolean?,
    focused: String?,
    upright: Boolean,
    onStepSize: (Int) -> Unit,
    onStepOpacity: (Int) -> Unit,
    onDo: (String) -> Unit,
) {
    val f = LocalFire.current
    val p = LocalPal.current
    val anim = LocalFireAnimate.current
    val shape = RoundedCornerShape(FireSpec.CARD_RADIUS)
    Column(
        Modifier
            .padding(horizontal = FireSpec.EDGE)
            .widthIn(max = com.swordfish.lemuroid.app.flint.ui.firelight.FireDialogSpec.MAX_WIDTH)
            .fillMaxWidth()
            .clip(shape)
            .fireSolid(f, shape)
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        androidx.compose.foundation.text.BasicText(title, Modifier.padding(horizontal = 4.dp), style = fireTitle(FireType.DIALOG_TITLE, p.text), maxLines = 1)
        EditValueRow("Size", "$size%", sizeFraction, focused == "size") { Sounds.tap(null) { onStepSize(it) } }
        EditValueRow("Opacity", "${kotlin.math.round(opacity * 100f).toInt()}%", (opacity - 0.15f) / 0.85f, focused == "opacity") { Sounds.tap(null) { onStepOpacity(it) } }
        if (arrangement != null) {
            val on = focused == "arrange"
            val rs = RoundedCornerShape(14.dp)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .fireFocus(on, FireFocusKind.Dense, 14.dp, f, anim)
                    .clip(rs)
                    .fireFocusFill(on, f, rs, anim)
                    .pointerInput(arrangement) { detectTapGestures { Sounds.tap(null) { onDo("arrange") } } }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Label("Arrangement", Modifier.weight(1f), FireType.BODY, color = fireInk(on, f.onFocus, f.text, anim))
                Label("$arrangement \u203A", size = FireType.BODY, color = fireInk(on, f.onFocusSub, f.sub, anim))
            }
        }
        val tools: @Composable () -> Unit = {
            if (hidden != null) EditorChip(if (hidden) "Show" else "Hide", KitIcons.hide, false, focused == "hide") { Sounds.tap(null) { onDo("hide") } }
        }
        val actions: @Composable () -> Unit = {
            EditorChip("Cancel", null, false, focused == "cancel") { Sounds.tap(FireSound.Back) { onDo("cancel") } }
            EditorChip("Apply", null, true, focused == "apply") { Sounds.tap(FireSound.Select) { onDo("apply") } }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            tools()
            Spacer(Modifier.weight(1f))
            actions()
        }
    }
}

/** A value of the window: its name, a bar, and the kit's stepper (− value +). Left and right with the controller. */
@Composable
private fun EditValueRow(
    name: String,
    value: String,
    fraction: Float,
    on: Boolean,
    onStep: (Int) -> Unit,
) {
    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    val shape = RoundedCornerShape(14.dp)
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
        Label(name, Modifier.width(72.dp), FireType.BODY, color = fireInk(on, f.onFocus, f.text, anim))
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
            minusModifier = Modifier.pointerInput(name) { detectTapGestures { onStep(-1) } },
            plusModifier = Modifier.pointerInput(name + "+") { detectTapGestures { onStep(1) } },
        )
    }
}

/** A small question of the editor (Back to the default, Save the layout): the buttons in a row, the last in the accent. */
@Composable
private fun SmallDialog(
    title: String,
    body: String,
    buttons: List<String>,
    focused: Int,
    onChoose: (Int) -> Unit,
) {
    val f = LocalFire.current
    Box(Modifier.fillMaxSize().background(f.scrim).pointerInput(Unit) { detectTapGestures { } }, contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(horizontal = FireSpec.EDGE).widthIn(max = com.swordfish.lemuroid.app.flint.ui.firelight.FireDialogSpec.MAX_WIDTH).fillMaxWidth()
                .clip(RoundedCornerShape(FireSpec.CARD_RADIUS)).fireSolid(f, RoundedCornerShape(FireSpec.CARD_RADIUS))
                .padding(com.swordfish.lemuroid.app.flint.ui.firelight.FireDialogSpec.PADDING),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            androidx.compose.foundation.text.BasicText(title, style = fireTitle(com.swordfish.lemuroid.app.flint.ui.firelight.FireType.DIALOG_TITLE, f.text))
            SubLabel(body, size = FireType.BODY, maxLines = 4)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                buttons.forEachIndexed { i, b ->
                    EditorChip(b, null, i == buttons.size - 1, focused == i) { Sounds.tap(if (i == 0) FireSound.Back else null) { onChoose(i) } }
                }
            }
        }
    }
}
