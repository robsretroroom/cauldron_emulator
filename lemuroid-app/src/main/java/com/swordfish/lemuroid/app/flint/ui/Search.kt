package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.Pad
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.flow.flowOf

@Composable
fun SearchScreen(st: FlintState) {
    val p = LocalPal.current
    var query by remember { mutableStateOf("") }
    val results by remember(query) {
        if (query.isBlank()) flowOf(emptyList()) else st.db.gameDao().flintSearch(query.trim())
    }.collectAsState(initial = emptyList<Game>())
    var focused by remember { mutableStateOf<Game?>(null) }
    val field = rememberAutoFocus()

    PadEffect(enabled = st.dialog == null) {
        when (it) {
            Pad.X -> focused?.let { g -> st.dialog = Dlg.Options(g) }
            Pad.Y -> focused?.let { g -> st.games.onFavoriteToggle(g, !g.isFavorite) }
            Pad.SELECT -> query = ""
            else -> {}
        }
    }

    Frame(
        "Search",
        listOf("A" to "Play", "X" to "Options", "Select" to "Clear", "B" to "Back"),
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = sidePad()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Label("Type a game name", color = p.sub) },
                modifier = Modifier.fillMaxWidth().focusRequester(field),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = RoundedCornerShape(50),
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedTextColor = p.text,
                        unfocusedTextColor = p.text,
                        focusedBorderColor = p.accent,
                        unfocusedBorderColor = p.line,
                        cursorColor = p.accent,
                        focusedContainerColor = p.surface,
                        unfocusedContainerColor = p.surface,
                    ),
            )
            if (query.isNotBlank() && results.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { SubLabel("No game matches \"$query\"", size = 16) }
            } else {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    LazyVerticalGrid(
                        GridCells.Adaptive(if (LocalCompact.current) 104.dp else 120.dp),
                        Modifier.weight(1f).fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(results, key = { it.id }) { g ->
                            FocusBox(
                                { st.games.onGamePlay(g) },
                                Modifier.fillMaxWidth(),
                                RoundedCornerShape(12.dp),
                                elevate = false,
                                onFocus = { focused = g },
                                onLongClick = { st.dialog = Dlg.Options(g) },
                            ) { Cover(g, Modifier.fillMaxWidth()) }
                        }
                    }
                    if (!LocalCompact.current) {
                        val g = focused
                        if (g != null && g in results) {
                            Column(Modifier.width(260.dp).padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Cover(g, Modifier.fillMaxWidth())
                                Label(g.displayName(), size = 18, maxLines = 2)
                            }
                        }
                    }
                }
            }
        }
    }
}
