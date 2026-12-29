package com.swordfish.lemuroid.app.flint.ui

import com.swordfish.lemuroid.app.flint.ui.firelight.fireListFade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.Pad
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import com.swordfish.lemuroid.app.flint.ui.firelight.FireField
import com.swordfish.lemuroid.app.flint.ui.firelight.FireKey
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireType
import com.swordfish.lemuroid.app.flint.ui.firelight.fireCaps
import com.swordfish.lemuroid.app.flint.ui.firelight.fireGlass
import com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalItemFocused

/** The keys of Hearth's search: a full QWERTY with digits and symbols, each with its shifted partner. */
private val plainRows = listOf("1234567890", "qwertyuiop", "asdfghjkl;", "zxcvbnm,./", "-=[]\\'`")
private val shiftedRows = listOf("!@#$%^&*()", "QWERTYUIOP", "ASDFGHJKL:", "ZXCVBNM<>?", "_+{}|\"~")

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

/** Hearth's search field, for Cauldron's own keys: a pill showing what was typed, or the hint, with the caret although the focus is on a key. [onTouch]: a finger on it asks for Android's keyboard. */
@Composable
fun SearchField(
    text: String,
    hint: String,
    onTouch: (() -> Unit)? = null,
) {
    FireField(text, hint, LocalFire.current, focused = false, modifier = Modifier.fillMaxWidth().fingerTap(onTouch), height = 42.dp, textSize = 17f, animate = LocalFireAnimate.current, typing = true)
}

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
    /** 30-unit keys with 2-unit gaps (318 units wide instead of 357), for screens under 800 units wide. */
    small: Boolean = false,
) {
    val rows = if (shift) shiftedRows else plainRows
    // the board "Search": keys 36 wide and 34 high with 5 between them
    val gap = if (small) 2.dp else 5.dp
    val keyW = if (small) 30.dp else 36.dp
    val key = if (small) 30.dp else 34.dp
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        rows.forEachIndexed { r, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEachIndexed { c, ch ->
                    KeyButton(ch.toString(), if (r == 0 && c == 0) first else null, key, keyW) { onType(ch.toString()) }
                }
            }
        }
        // Shift, Space, Delete and Clear as wide keys across the width of the rows; Shift lit while it is on
        val width = keyW * 10 + gap * 9
        val wide = listOf(1.4f, 3f, 1.4f, 1.2f)
        val total = wide.sum()
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            WideKey("Shift", (width - gap * 3) * (wide[0] / total), key, shift, onShift)
            WideKey("Space", (width - gap * 3) * (wide[1] / total), key, false) { onType(" ") }
            WideKey("Delete", (width - gap * 3) * (wide[2] / total), key, false, onDelete)
            WideKey("Clear", (width - gap * 3) * (wide[3] / total), key, false, onClear)
        }
    }
}

@Composable
private fun KeyButton(
    glyph: String,
    fr: FocusRequester?,
    size: Dp,
    width: Dp = size,
    onClick: () -> Unit,
) {
    // Hearth's keys, drawn by the kit; the focus stays this app's own
    FocusBox(onClick, Modifier.size(width, size), RoundedCornerShape(10.dp), focusRequester = fr, plain = true) {
        FireKey(glyph, LocalFire.current, LocalItemFocused.current, size = size, width = width, animate = LocalFireAnimate.current)
    }
}

@Composable
private fun WideKey(
    label: String,
    width: Dp,
    height: Dp,
    lit: Boolean,
    onClick: () -> Unit,
) {
    FocusBox(onClick, Modifier.size(width, height), RoundedCornerShape(10.dp), plain = true) {
        FireKey(label, LocalFire.current, LocalItemFocused.current, size = height, width = width, lit = lit, animate = LocalFireAnimate.current)
    }
}

/** Search, the same as Hearth's: the keyboard on the left, results grouped by system, and the cover of the result you are on. */
@Composable
fun SearchScreen(st: FlintState) {
    val p = LocalPal.current
    var query by remember { mutableStateOf("") }
    var shift by remember { mutableStateOf(false) }
    val results by remember(query) {
        if (query.isBlank()) flowOf(emptyList()) else st.db.gameDao().flintSearch(query.trim())
    }.collectAsState(initial = emptyList<Game>())
    val hidden = remember(st.hiddenVersion) { st.hiddenNames() }
    val visible = remember(results, hidden) { results.filter { com.swordfish.lemuroid.app.flint.HearthLink.nameOf(it.fileUri) !in hidden } }
    var focused by remember { mutableStateOf<Game?>(null) }
    // Android's keyboard for a finger on a screen held upright, else Hearth's on-screen keys
    val which = rememberWhichKeys()
    val compact = which.android
    // the first key has the focus, also when the screen is turned and the keys come back
    val first = rememberAutoFocus(compact)
    // the search starts empty every time
    DisposableEffect(Unit) { onDispose { query = "" } }

    fun type(s: String) {
        if (s == " " && query.isEmpty()) return
        query += s
        shift = false
    }

    PadEffect(enabled = st.dialog == null) {
        when (it) {
            Pad.X -> query = query.dropLast(1)
            Pad.Y -> type(" ")
            Pad.L1 -> shift = !shift
            Pad.SELECT -> query = ""
            else -> {}
        }
    }

    val groups =
        remember(visible) {
            visible.groupBy { it.systemId }.toList().sortedBy { (sid, _) -> sid }
        }

    val fire = LocalFire.current
    val results2 = @Composable { m: Modifier ->
      Column(m.clip(RoundedCornerShape(FireSpec.TILE_RADIUS)).fireGlass(fire, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(horizontal = 10.dp)) {
        if (visible.isNotEmpty()) {
            androidx.compose.foundation.text.BasicText((visible.size.toString() + if (visible.size == 1) " game" else " games").uppercase(), Modifier.padding(start = 14.dp, top = 14.dp, bottom = 4.dp), style = fireCaps(fire.sub), maxLines = 1)
        }
        val mod = Modifier.weight(1f).fillMaxWidth()
        when {
            query.isBlank() ->
                Box(mod, contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        androidx.compose.foundation.text.BasicText("Search every system", style = fireTitle(FireType.CARD_TITLE, fire.text), maxLines = 1)
                        SubLabel(if (compact) "Type a title above." else if (upright()) "Pick letters above. Results show up here." else "Pick letters on the left. Results show up here.", size = 16, maxLines = 3, align = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            visible.isEmpty() ->
                Box(mod, contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        androidx.compose.foundation.text.BasicText("Nothing found", style = fireTitle(FireType.CARD_TITLE, fire.text), maxLines = 1)
                        SubLabel("No game title contains \"$query\".", size = 16, align = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            else ->
              androidx.compose.foundation.layout.BoxWithConstraints(mod) {
                // the list ends softly where more of it lies (the guide, "The same everywhere", 5)
                val at = rememberLazyListState()
                if (maxWidth < 200.dp) {
                    // very narrow results (Retroid Classic): no system headings; the system of the focused result in one line under the list
                    Column(Modifier.fillMaxSize()) {
                        LazyColumn(Modifier.weight(1f).fillMaxWidth().fireListFade(at), at, contentPadding = PaddingValues(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(groups.flatMap { it.second }, key = { it.id }) { g ->
                                FocusBox(
                                    { st.play(g) },
                                    Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    RoundedCornerShape(14.dp),
                                    elevate = false,
                                    onFocus = { focused = g },
                                    onLongClick = { st.dialog = Dlg.Options(g) },
                                ) {
                                    androidx.compose.foundation.text.BasicText(g.displayName(), Modifier.align(Alignment.CenterStart).padding(horizontal = 12.dp), style = fireTitle(16.sp, LocalPal.current.text, FontWeight.Medium), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                }
                            }
                        }
                        val ctx = androidx.compose.ui.platform.LocalContext.current
                        val f = focused?.takeIf { x -> visible.any { it.id == x.id } }
                        val sys = f?.let { g -> runCatching { ctx.getString(GameSystem.findById(g.systemId).titleResId) }.getOrNull() }
                        Label(sys ?: "${visible.size} games", Modifier.padding(top = 6.dp, start = 4.dp), 13, p.sub)
                    }
                } else {
                // as Hearth's results: one list, each with its cover (46 high, corners 8), its name and its system under it
                LazyColumn(Modifier.fillMaxSize().fireListFade(at), at, contentPadding = PaddingValues(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    groups.forEach { (sid, list) ->
                        items(list, key = { it.id }) { g ->
                            val ctx = androidx.compose.ui.platform.LocalContext.current
                            val system = remember(sid) { runCatching { ctx.getString(GameSystem.findById(sid).titleResId) }.getOrDefault(sid) }
                            FocusBox(
                                { st.play(g) },
                                Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                RoundedCornerShape(FireSpec.ROW_RADIUS),
                                elevate = false,
                                onFocus = { focused = g },
                                onLongClick = { st.dialog = Dlg.Options(g) },
                            ) {
                                Row(Modifier.padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Cover(g, Modifier.height(46.dp), letterSize = 12, radius = 8.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Label(g.displayName(), size = 16, weight = FontWeight.SemiBold, maxLines = 1)
                                        Label(system, size = 13, color = LocalPal.current.sub, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
                }
              }
        }
      }
    }

    // the field takes the header's place, next to the back arrow, as in Hearth: no "Search" title. On a phone used by touch
    // it is a real text field for the phone's keyboard
    val field = remember { FocusRequester() }
    Frame(
        "Search",
        // A only plays once there are results; while nothing is typed there is nothing to delete or clear, and a space does nothing
        when {
            compact -> (if (visible.isEmpty()) emptyList() else listOf("A" to "Play")) + listOf("B" to "Back")
            query.isEmpty() -> listOf("A" to "Type", "B" to "Back", "L1" to "Shift")
            else -> listOf("A" to if (visible.isEmpty()) "Type" else "Type or play", "X" to "Delete", "Y" to "Space", "B" to "Back", "L1" to "Shift", "Select" to "Clear")
        },
        headerCenter = {
            if (compact) {
                Box(Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(50)).fireGlass(fire, RoundedCornerShape(50)).padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) Label("Type a title", size = 17, color = p.sub)
                    var typed by rememberCaret(query)
                    BasicTextField(
                        typed,
                        {
                            typed = it
                            query = it.text
                        },
                        singleLine = true,
                        textStyle = TextStyle(color = p.text, fontSize = 17.sp),
                        cursorBrush = SolidColor(fire.accent),
                        modifier = Modifier.fillMaxWidth().focusRequester(field),
                    )
                }
            } else {
                SearchField(query, "Type a title", which.onTouch)
            }
        },
    ) {
        if (compact) {
            // on a phone the system keyboard is the better tool, like in Hearth
            LaunchedEffect(Unit) {
                delay(150)
                runCatching { field.requestFocus() }
            }
            Column(Modifier.fillMaxSize().padding(horizontal = sidePad())) {
                Spacer(Modifier.height(6.dp))
                results2(Modifier.weight(1f).fillMaxWidth())
            }
        } else if (upright()) {
            // held upright with a controller: plenty of height, so the results go under the keys (beside them they'd get ~103 units)
            Column(Modifier.fillMaxSize().padding(horizontal = sidePad())) {
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    HearthKeyboard(onType = ::type, onDelete = { query = query.dropLast(1) }, onClear = { query = "" }, shift = shift, onShift = { shift = !shift }, first = first)
                }
                Spacer(Modifier.height(12.dp))
                results2(Modifier.weight(1f).fillMaxWidth())
            }
        } else {
            Row(Modifier.fillMaxSize().padding(start = sidePad(), end = sidePad(), bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                // from 800 units the board's keys (405 wide); below, 30-unit keys and more room for the results
                val wideSearch = LocalScreenSize.current.width >= 800.dp
                Column(Modifier.width(if (wideSearch) 405.dp else 318.dp).padding(top = 6.dp)) {
                    HearthKeyboard(onType = ::type, onDelete = { query = query.dropLast(1) }, onClear = { query = "" }, shift = shift, onShift = { shift = !shift }, first = first, small = !wideSearch)
                }
                results2(Modifier.weight(1f).fillMaxHeight())

            }
        }
    }
}
