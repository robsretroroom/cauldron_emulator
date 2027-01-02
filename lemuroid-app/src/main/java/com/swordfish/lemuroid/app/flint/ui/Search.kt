package com.swordfish.lemuroid.app.flint.ui

import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusProperties
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.lazy.itemsIndexed
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSearchKeyHeight
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSearchRows
import com.swordfish.lemuroid.app.flint.ui.firelight.fireText
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSearchOrder
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSearchKey
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSearchHints
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSearchScreen
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSearchEmpty
import com.swordfish.lemuroid.app.flint.ui.firelight.FireApp
import com.swordfish.lemuroid.app.flint.ui.firelight.FireKeys
import com.swordfish.lemuroid.app.flint.ui.firelight.fireListFade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.Pad
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import com.swordfish.lemuroid.app.flint.ui.firelight.FireKey
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireType
import com.swordfish.lemuroid.app.flint.ui.firelight.fireGlass
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalItemFocused

/** Which keyboard a text field has: see [rememberWhichKeys]. */
class WhichKeys(private val touched: androidx.compose.runtime.MutableState<Boolean>, private val upright: Boolean, private val phone: Boolean) {
    /** Android's keyboard, with a real text field; otherwise the app's own keys. */
    val android: Boolean get() = phone || (upright && touched.value)

    /** What a finger on the field does while the app's own keys are there: Android's keyboard, held upright only. */
    val onTouch: (() -> Unit)? get() = if (upright && !android) ({ touched.value = true }) else null
}

/**
 * The guide, "Which keyboard". Held upright, a finger gets Android's keyboard: when the screen was opened by touch or its
 * field is touched, also with a controller connected or built in. Opened with a button: the app's own keys, because
 * Android's keyboard can't be used with a controller. Held sideways: the app's own keys, except on a narrow screen without
 * a controller.
 */
@Composable
fun rememberWhichKeys(): WhichKeys {
    val touched = remember { mutableStateOf(com.swordfish.lemuroid.app.flint.LastInput.finger) }
    return WhichKeys(touched, upright(), LocalCompact.current && !LocalController.current)
}

/**
 * A text field's value with its caret: what the app's own keys typed stays when Android's keyboard takes over, and typing
 * goes on at its end ([atEnd]).
 */
@Composable
fun rememberCaret(
    text: String,
    atEnd: Boolean = true,
): androidx.compose.runtime.MutableState<androidx.compose.ui.text.input.TextFieldValue> {
    fun made(end: Boolean) = androidx.compose.ui.text.input.TextFieldValue(text, androidx.compose.ui.text.TextRange(if (end) text.length else 0))
    val state = remember { mutableStateOf(made(atEnd)) }
    // changed by something else (X deletes, Select clears)
    if (state.value.text != text) state.value = made(true)
    return state
}

/** A finger on the whole field; no focus stop, so the D-pad moves as before. */
fun Modifier.fingerTap(onTap: (() -> Unit)?): Modifier =
    if (onTap == null) this else pointerInput(Unit) { detectTapGestures { onTap() } }

/**
 * Hearth's on-screen keyboard, the same keys and buttons: five rows of round keys and Shift, Space, Delete, Clear.
 * A types the focused key; the controller shortcuts (X delete, Y space, L1 shift, Select clear) are handled by the screen.
 */
@Composable
fun HearthKeyboard(
    onType: (String) -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit,
    shift: Boolean = false,
    onShift: () -> Unit = {},
    first: FocusRequester? = null,
    /** The key that gets [first], where the focus starts. */
    start: String = "q",
    /** Told the key with the focus, so the focus can go back to it. */
    onKey: (FocusRequester) -> Unit = {},
    /** In a search: on a low screen there is one row fewer, and the keys are lower, so three results stand below them. */
    search: Boolean = false,
) {
    val room = LocalScreenSize.current
    val rows = if (search) fireSearchRows(room.width, room.height, shift) else if (shift) FireKeys.SHIFTED else FireKeys.PLAIN
    // the kit's sizes: smaller ones on a screen below 800 wide
    val key = fireSearchKey(LocalScreenSize.current.width)
    val high = if (search) fireSearchKeyHeight(room.width, room.height) else key
    val gap = if (key == FireKeys.KEY) FireKeys.GAP else FireKeys.GAP_SMALL
    val at = FireKeys.PLAIN.indexOfFirst { start in it }.let { r -> r to FireKeys.PLAIN[r].indexOf(start) }
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        rows.forEachIndexed { r, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEachIndexed { c, ch ->
                    KeyButton(ch.toString(), if (at == r to c) first else null, high, key, onKey = onKey) { onType(ch.toString()) }
                }
            }
        }
        // Shift, Space, Delete and Clear as wide keys across the width of the rows; Shift lit while it is on
        val width = key * 10 + gap * 9
        val wide = listOf(1.4f, 3f, 1.4f, 1.2f)
        val total = wide.sum()
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            WideKey("Shift", (width - gap * 3) * (wide[0] / total), high, shift, onKey, onShift)
            WideKey("Space", (width - gap * 3) * (wide[1] / total), high, false, onKey) { onType(" ") }
            WideKey("Delete", (width - gap * 3) * (wide[2] / total), high, false, onKey, onDelete)
            WideKey("Clear", (width - gap * 3) * (wide[3] / total), high, false, onKey, onClear)
        }
    }
}

@Composable
private fun KeyButton(
    glyph: String,
    fr: FocusRequester?,
    size: Dp,
    width: Dp = size,
    onKey: (FocusRequester) -> Unit = {},
    onClick: () -> Unit,
) {
    val own = fr ?: remember { FocusRequester() }
    // Hearth's keys, drawn by the kit; the focus stays this app's own
    FocusBox(onClick, Modifier.size(width, size), RoundedCornerShape(FireKeys.RADIUS), focusRequester = own, onFocus = { onKey(own) }, plain = true) {
        FireKey(glyph, LocalFire.current, LocalItemFocused.current, size = size, width = width, animate = LocalFireAnimate.current)
    }
}

@Composable
private fun WideKey(
    label: String,
    width: Dp,
    height: Dp,
    lit: Boolean,
    onKey: (FocusRequester) -> Unit,
    onClick: () -> Unit,
) {
    val own = remember { FocusRequester() }
    FocusBox(onClick, Modifier.size(width, height), RoundedCornerShape(FireKeys.RADIUS), focusRequester = own, onFocus = { onKey(own) }, plain = true) {
        FireKey(label, LocalFire.current, LocalItemFocused.current, size = height, width = width, lit = lit, animate = LocalFireAnimate.current)
    }
}

/**
 * A search, the same in Hearth, Cauldron, Skewer and Woodpile, and in the settings (the kit's [FireSearchScreen]): the arrow, the field
 * and the clock, the keys, the results always in their box, under the keys on a screen held upright. The focus starts on Q.
 * On the keys: L1 Shift, R1 to the results, X, Y and Select once something is typed. On a result: L1 back to the key it came from, X
 * its [options]. B closes the search from both. [row] draws a result with its focus; its last value says that the box is very narrow.
 */
@Composable
internal fun <T : Any> SearchPage(
    st: FlintState,
    query: String,
    onQuery: (String) -> Unit,
    hint: String,
    found: List<T>,
    id: (T) -> Any,
    count: String,
    /** In the box while nothing is typed. */
    title: String,
    /** The sentence when nothing is found, with what was typed. */
    nothing: (String) -> String,
    /** What A does on a result, in one word. */
    open: String,
    options: ((T) -> Unit)?,
    /** False while the results still belong to what was typed before. */
    ready: Boolean = true,
    /** One line under very narrow results, about the one with the focus. */
    foot: (@Composable (T?) -> Unit)? = null,
    row: @Composable (T, FocusRequester?, () -> Unit, Boolean) -> Unit,
) {
    val f = LocalFire.current
    val scope = rememberCoroutineScope()
    var shift by remember { mutableStateOf(false) }
    // Android's keyboard for a finger on a screen held upright, else the app's own keys
    val which = rememberWhichKeys()
    val android = which.android
    // Q has the focus, also when the screen is turned and the keys come back; with Android's keyboard the field
    val first = rememberAutoFocus(android)
    val field = remember { FocusRequester() }
    var lastKey by remember(android) { mutableStateOf<FocusRequester?>(null) }
    val top = remember { FocusRequester() }
    var at by remember { mutableStateOf<T?>(null) }
    var onResult by remember { mutableStateOf(false) }
    // while a game's menu is open the page's hints stay as they are, so the results count as if they still had the focus; it comes back a moment after the menu closed
    val inResults = remember { booleanArrayOf(false) }
    val away = st.dialog != null
    LaunchedEffect(away) {
        if (!away) {
            delay(400)
            onResult = inResults[0]
        }
    }
    val list = rememberLazyListState()
    LaunchedEffect(query) { list.scrollToItem(0) }

    fun toKeys() {
        runCatching { (if (android) field else lastKey ?: first).requestFocus() }
    }
    // the result whose menu was open is gone when the menu closes (its game was hidden): the focus goes to the one that took its place,
    // else to the one before it, else back to the keys
    val taker = remember { FocusRequester() }
    var takes by remember { mutableStateOf<Any?>(null) }
    val left = remember { arrayOf<Any?>(null, -1) }
    androidx.compose.runtime.SideEffect {
        if (st.dialog is Dlg.Options && left[0] == null) at?.let {
            left[0] = id(it)
            left[1] = found.indexOfFirst { t -> id(t) == id(it) }
        }
    }
    LaunchedEffect(st.dialog == null, found.map(id)) {
        val gone = left[0]
        if (st.dialog != null || gone == null) return@LaunchedEffect
        val place = left[1] as Int
        if (place < 0 || found.any { id(it) == gone }) {
            delay(900)
            left[0] = null
            return@LaunchedEffect
        }
        delay(240)
        left[0] = null
        com.swordfish.lemuroid.app.flint.Sounds.quiet()
        val to = place.coerceAtMost(found.lastIndex)
        if (to < 0) {
            toKeys()
            return@LaunchedEffect
        }
        takes = id(found[to])
        list.scrollToItem(to)
        delay(60)
        runCatching { (if (to == 0) top else taker).requestFocus() }
    }
    // the result with the focus is gone, and it was the last one (its game was hidden)
    LaunchedEffect(found.isEmpty()) {
        if (found.isEmpty() && onResult) {
            onResult = false
            toKeys()
        }
    }

    fun type(s: String) {
        // a space only after something else, never two
        if (s == " " && (query.isEmpty() || query.endsWith(" "))) return
        onQuery(query + s)
        shift = false
    }

    PadEffect(enabled = st.dialog == null) {
        when (it) {
            Pad.L1 -> if (onResult) toKeys() else shift = !shift
            Pad.R1 ->
                if (!onResult && found.isNotEmpty()) {
                    scope.launch {
                        list.scrollToItem(0)
                        androidx.compose.runtime.withFrameNanos { }
                        runCatching { top.requestFocus() }
                    }
                }
            Pad.X -> if (onResult) at?.let { t -> options?.invoke(t) } else onQuery(query.dropLast(1))
            Pad.Y -> if (!onResult) type(" ")
            Pad.SELECT -> if (!onResult) onQuery("")
            else -> {}
        }
    }

    // held upright and on a square screen the results stand below the keys (the kit's rule)
    val below = LocalScreenSize.current.let { com.swordfish.lemuroid.app.flint.ui.firelight.fireSearchBelow(it.width, it.height) }
    val none =
        when {
            query.isBlank() -> FireSearchEmpty(title, if (android) "Type above. Results show up here." else if (below) "Pick letters above. Results show up here." else "Pick letters on the left. Results show up here.")
            found.isEmpty() && ready -> FireSearchEmpty("Nothing found", nothing(query.trim()))
            else -> null
        }
    val hints =
        if (android && !onResult) {
            // in a real text field the buttons type nothing
            (if (found.isEmpty()) emptyList() else listOf("R1" to "Results")) + listOf("B" to "Back")
        } else {
            fireSearchHints(query.isNotEmpty(), found.isNotEmpty(), onResult, open, options != null).map { it.key to it.label }
        }
    val back = LocalBack.current
    var onBack by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        if (upright()) StatusStrip()
        FireSearchScreen(
            FireApp.Cauldron,
            query,
            hint,
            count,
            f,
            Modifier.weight(1f),
            keys = !android,
            upright = below,
            low = searchLow(),
            headerRight = { if (!upright()) StatusBar() },
            keyGrid = {
                HearthKeyboard(onType = ::type, onDelete = { onQuery(query.dropLast(1)) }, onClear = { onQuery("") }, shift = shift, onShift = { shift = !shift }, first = first, start = "q", search = true, onKey = { lastKey = it })
            },
            backFocused = onBack,
            backModifier = Modifier.focusProperties { canFocus = !FocusPark.headerShut }.then(focusStop({ back?.invoke() }, { onBack = it }, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)),
            typing = !onResult,
            fieldModifier = Modifier.fingerTap(which.onTouch),
            field = if (android) ({ m -> AndroidField(query, onQuery, hint, field, m) }) else null,
            empty = none,
            side = sidePad(),
            animate = LocalFireAnimate.current,
            bar = { HintBar(hints) },
        ) {
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().onFocusChanged { inResults[0] = it.hasFocus; if (st.dialog == null) onResult = it.hasFocus }) {
                val narrow = maxWidth < 200.dp
                Column(Modifier.fillMaxSize()) {
                    LazyColumn(Modifier.weight(1f).fillMaxWidth().fireListFade(list), list, contentPadding = PaddingValues(bottom = 4.dp + pillRoom()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        itemsIndexed(found, key = { _, t -> id(t) }) { i, t -> row(t, if (i == 0) top else if (takes == id(t)) taker else null, { at = t }, narrow) }
                    }
                    if (narrow && foot != null) foot(at?.takeIf { onResult })
                }
            }
        }
    }
        WorkPill()
    }
}

/** Whether the keys of a search make room for the results below them: the Classic, a square or a very low screen. */
@Composable
internal fun searchLow(): Boolean = LocalScreenSize.current.let { com.swordfish.lemuroid.app.flint.ui.firelight.fireSearchLow(it.width, it.height) }

/** The field with Android's keyboard, in the same place and look as the kit's. */
@Composable
private fun AndroidField(
    query: String,
    onQuery: (String) -> Unit,
    hint: String,
    field: FocusRequester,
    modifier: Modifier,
) {
    val f = LocalFire.current
    LaunchedEffect(Unit) {
        delay(150)
        runCatching { field.requestFocus() }
    }
    Row(
        modifier.clip(RoundedCornerShape(50)).fireGlass(f, RoundedCornerShape(50)).padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        com.swordfish.lemuroid.app.flint.ui.firelight.FireIcon(com.swordfish.lemuroid.app.flint.ui.firelight.FireIcons.search, f.text, size = 18.dp, stroke = 2f)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) SubLabel(hint, size = FireType.ROW, maxLines = 1)
            var typed by rememberCaret(query)
            BasicTextField(
                typed,
                {
                    typed = it
                    onQuery(it.text)
                },
                singleLine = true,
                textStyle = fireText(FireType.ROW, f.text),
                cursorBrush = SolidColor(f.accent),
                modifier = Modifier.fillMaxWidth().focusRequester(field),
            )
        }
    }
}

/** Search in every system: the names that begin with the letters first. A does the same as in the library. */
@Composable
fun SearchScreen(st: FlintState) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var query by remember { mutableStateOf("") }
    // with what they were looked for, so the box doesn't say "Nothing found" before the answer is there
    val answer by remember(query) {
        val q = query.trim()
        if (q.isEmpty()) flowOf("" to emptyList()) else st.db.gameDao().flintSearch(q).map { q to it }
    }.collectAsState(initial = "" to emptyList<Game>(), context = kotlinx.coroutines.Dispatchers.Main.immediate)
    val hidden = remember(st.hiddenVersion) { st.hiddenNames() }
    val found =
        remember(answer, hidden, query.isBlank()) {
            if (query.isBlank()) emptyList() else fireSearchOrder(answer.second.filter { com.swordfish.lemuroid.app.flint.HearthLink.nameOf(it.fileUri) !in hidden }, answer.first) { it.displayName() }
        }

    fun system(g: Game) = runCatching { ctx.getString(GameSystem.findById(g.systemId).titleResId) }.getOrDefault(g.systemId)
    val count = found.size.toString() + if (found.size == 1) " game" else " games"
    SearchPage(
        st, query, { query = it }, "Type a title",
        found, { it.id }, count,
        title = "Search your games", nothing = { "No game has \"$it\" in its name." },
        open = st.openWord(),
        options = { st.optionsByX(it) },
        ready = answer.first == query.trim(),
        // very narrow results (Retroid Classic) have only the names; the system of the one with the focus stands under them
        foot = { SubLabel(if (it == null) count else system(it), Modifier.padding(top = 6.dp, start = 16.dp), FireType.SMALL, 1) },
    ) { g, fr, onFocus, narrow ->
        FocusBox(
            { st.openGame(g) },
            Modifier.fillMaxWidth().heightIn(min = if (narrow) 48.dp else 52.dp),
            RoundedCornerShape(FireSpec.ROW_RADIUS),
            elevate = false,
            focusRequester = fr,
            onFocus = onFocus,
            onLongClick = { st.dialog = Dlg.Options(g) },
        ) {
            Row(Modifier.align(Alignment.CenterStart).padding(horizontal = 16.dp, vertical = if (searchLow()) 4.dp else 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!narrow) Cover(g, Modifier.height(38.dp), letterSize = 12, radius = 8.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Label(g.displayName(), weight = FontWeight.SemiBold)
                    if (!narrow) SubLabel(system(g), size = FireType.SMALL, maxLines = 1)
                }
            }
        }
    }
}
