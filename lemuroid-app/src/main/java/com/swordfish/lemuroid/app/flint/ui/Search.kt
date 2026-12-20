package com.swordfish.lemuroid.app.flint.ui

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
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.shape.RoundedCornerShape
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

/** The keys of Hearth's search: a full QWERTY with digits and symbols, each with its shifted partner. */
private val plainRows = listOf("1234567890", "qwertyuiop", "asdfghjkl;", "zxcvbnm,./", "-=[]\\'`")
private val shiftedRows = listOf("!@#$%^&*()", "QWERTYUIOP", "ASDFGHJKL:", "ZXCVBNM<>?", "_+{}|\"~")

/** Hearth's search field: a pill showing what was typed, or the hint. */
@Composable
fun SearchField(
    text: String,
    hint: String,
) {
    val p = LocalPal.current
    Box(Modifier.fillMaxWidth().height(40.dp).lift(2.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(p.surface).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
        Label(if (text.isEmpty()) hint else text, size = 18, color = if (text.isEmpty()) p.sub else p.text)
    }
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
    val gap = if (small) 2.dp else 3.dp
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        rows.forEachIndexed { r, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEachIndexed { c, ch ->
                    KeyButton(ch.toString(), if (r == 0 && c == 0) first else null, if (small) 30.dp else 33.dp) { onType(ch.toString()) }
                }
            }
        }
        Spacer(Modifier.height(1.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            HButton(onShift, label = "Shift", kind = if (shift) BtnKind.Primary else BtnKind.Normal, size = 36.dp)
            HButton({ onType(" ") }, label = "Space", size = 36.dp)
            HButton(onDelete, label = "Delete", size = 36.dp)
            HButton(onClear, label = "Clear", size = 36.dp)
        }
    }
}

@Composable
private fun KeyButton(
    glyph: String,
    fr: FocusRequester?,
    size: Dp,
    onClick: () -> Unit,
) {
    val p = LocalPal.current
    FocusBox(onClick, Modifier.size(size), RoundedCornerShape(50), background = p.btn, focusRequester = fr) {
        Label(glyph, Modifier.align(Alignment.Center), 15, weight = FontWeight.Medium)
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
    val first = rememberAutoFocus()
    // the phone's own keyboard only on a narrow screen without a controller; with a controller, Hearth's on-screen keys
    val compact = LocalCompact.current && !LocalController.current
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

    val results2 = @Composable { mod: Modifier ->
        when {
            query.isBlank() ->
                Box(mod, contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Label("Search every system", size = 22, weight = FontWeight.SemiBold)
                        SubLabel(if (compact) "Type a title above." else "Pick letters on the left. Results show up here.", size = 16, maxLines = 3)
                    }
                }
            visible.isEmpty() ->
                Box(mod, contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Label("Nothing found", size = 22, weight = FontWeight.SemiBold)
                        SubLabel("No game title contains \"$query\".", size = 16)
                    }
                }
            else ->
              androidx.compose.foundation.layout.BoxWithConstraints(mod) {
                if (maxWidth < 200.dp) {
                    // very narrow results (Retroid Classic): no system headings; the system of the focused result in one line under the list
                    Column(Modifier.fillMaxSize()) {
                        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(groups.flatMap { it.second }, key = { it.id }) { g ->
                                FocusBox(
                                    { st.play(g) },
                                    Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    RoundedCornerShape(14.dp),
                                    background = p.surface,
                                    elevate = false,
                                    onFocus = { focused = g },
                                    onLongClick = { st.dialog = Dlg.Options(g) },
                                ) {
                                    Label(g.displayName(), Modifier.align(Alignment.CenterStart).padding(horizontal = 12.dp), 16)
                                }
                            }
                        }
                        val ctx = androidx.compose.ui.platform.LocalContext.current
                        val f = focused?.takeIf { x -> visible.any { it.id == x.id } }
                        val sys = f?.let { g -> runCatching { ctx.getString(GameSystem.findById(g.systemId).titleResId) }.getOrNull() }
                        Label(sys ?: "${visible.size} games", Modifier.padding(top = 6.dp, start = 4.dp), 13, p.sub)
                    }
                } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    groups.forEach { (sid, list) ->
                        item(key = "h-$sid") {
                            val ctx = androidx.compose.ui.platform.LocalContext.current
                            val name = remember(sid) { runCatching { ctx.getString(GameSystem.findById(sid).titleResId) }.getOrDefault(sid) }
                            SectionTitle("$name  ·  ${list.size}")
                        }
                        items(list, key = { it.id }) { g ->
                            FocusBox(
                                { st.play(g) },
                                Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                RoundedCornerShape(14.dp),
                                background = p.surface,
                                elevate = false,
                                onFocus = { focused = g },
                                onLongClick = { st.dialog = Dlg.Options(g) },
                            ) {
                                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (compact) {
                                        Cover(g, Modifier.height(40.dp), letterSize = 14)
                                        Spacer(Modifier.width(12.dp))
                                    }
                                    Label(g.displayName(), Modifier.weight(1f), 18)
                                }
                            }
                        }
                    }
                }
                }
              }
        }
    }

    Frame(
        "Search",
        if (compact) listOf("A" to "Play", "B" to "Back") else listOf("A" to "Type or play", "X" to "Delete", "Y" to "Space", "B" to "Back", "L1" to "Shift", "Select" to "Clear"),
    ) {
        if (compact) {
            // on a phone the system keyboard is the better tool, like in Hearth
            val field = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                delay(150)
                runCatching { field.requestFocus() }
            }
            Column(Modifier.fillMaxSize().padding(horizontal = sidePad())) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.surface).padding(14.dp)) {
                    if (query.isEmpty()) Label("Type a title", size = 18, color = p.sub)
                    BasicTextField(
                        query,
                        { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = p.text, fontSize = 18.sp),
                        cursorBrush = SolidColor(p.accent),
                        modifier = Modifier.fillMaxWidth().focusRequester(field),
                    )
                }
                Spacer(Modifier.height(10.dp))
                results2(Modifier.weight(1f).fillMaxWidth())
            }
        } else if (upright()) {
            // held upright with a controller: plenty of height, so the results go under the keys (beside them they'd get ~103 units)
            Column(Modifier.fillMaxSize().padding(horizontal = sidePad())) {
                SearchField(query, "Type a title")
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    HearthKeyboard(onType = ::type, onDelete = { query = query.dropLast(1) }, onClear = { query = "" }, shift = shift, onShift = { shift = !shift }, first = first)
                }
                Spacer(Modifier.height(12.dp))
                results2(Modifier.weight(1f).fillMaxWidth())
            }
        } else {
            Row(Modifier.fillMaxSize().padding(horizontal = sidePad()), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                // from 800 units: 33-unit keys and the cover of the result; below: 30-unit keys, no cover, more room for the results
                val wideSearch = LocalScreenSize.current.width >= 800.dp
                Column(Modifier.width(if (wideSearch) 400.dp else 318.dp)) {
                    SearchField(query, "Type a title")
                    Spacer(Modifier.height(6.dp))
                    HearthKeyboard(onType = ::type, onDelete = { query = query.dropLast(1) }, onClear = { query = "" }, shift = shift, onShift = { shift = !shift }, first = first, small = !wideSearch)
                }
                results2(Modifier.weight(1f).fillMaxHeight())
                // only the cover of the highlighted result
                val shown = focused?.takeIf { f -> visible.any { it.id == f.id } }
                if (shown != null && wideSearch) {
                    Column(Modifier.width(112.dp).fillMaxHeight().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Cover(shown, Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        Label(shown.displayName(), size = 13, maxLines = 2, weight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}
