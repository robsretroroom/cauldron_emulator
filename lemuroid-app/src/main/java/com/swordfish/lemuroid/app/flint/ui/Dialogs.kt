@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.swordfish.lemuroid.app.flint.CoverCandidate
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.Meta
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Draws the open dialog over the screen. Focus stays inside it until it closes. */
@Composable
fun DialogHost(st: FlintState) {
    val d = st.dialog ?: return
    val p = LocalPal.current
    Box(
        Modifier.fillMaxSize().background(Color(0x99000000)).clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { st.dialog = null },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(24.dp)
                .widthIn(max = if (d is Dlg.Covers) 760.dp else 520.dp)
                .lift(12.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(p.surface)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .focusProperties { exit = { FocusRequester.Cancel } }
                .focusGroup()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (d) {
                is Dlg.Options -> OptionsDialog(st, d.game)
                is Dlg.Covers -> CoversDialog(st, d.game)
                is Dlg.Text -> TextDialog(st, d)
                is Dlg.Pick -> PickDialog(st, d)
                is Dlg.Confirm -> ConfirmDialog(st, d)
                is Dlg.Info -> InfoDialog(st, d)
            }
        }
    }
}

@Composable
private fun DialogTitle(
    title: String,
    sub: String? = null,
) {
    Column {
        Label(title, size = 20, weight = FontWeight.SemiBold, maxLines = 2)
        if (sub != null) SubLabel(sub, size = 14, maxLines = 4)
    }
}

private data class Opt(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val action: () -> Unit)

@Composable
private fun OptionsDialog(
    st: FlintState,
    game: Game,
) {
    val first = rememberAutoFocus()
    DialogTitle(game.displayName(), "Options")
    LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val rows =
            buildList<Opt> {
                add(Opt("Play", FlintIcons.play) { st.dialog = null; st.games.onGamePlay(game) })
                add(Opt("Start fresh (skip the auto save)", FlintIcons.restart) { st.dialog = null; st.games.onGameRestart(game) })
                add(
                    Opt(if (game.isFavorite) "Remove from favorites" else "Add to favorites", FlintIcons.favorite) {
                        st.dialog = null
                        st.games.onFavoriteToggle(game, !game.isFavorite)
                    },
                )
                add(Opt("Change cover", FlintIcons.image) { st.dialog = Dlg.Covers(game) })
                add(
                    Opt("Get details again", FlintIcons.art) {
                        st.dialog = null
                        st.scrape(listOf(game), replace = true)
                    },
                )
                add(
                    Opt("Rename", FlintIcons.edit) {
                        st.dialog = Dlg.Text("Rename", game.displayName()) { name ->
                            if (name.isBlank()) st.games.onClearCustomName(game) else st.games.onSetCustomName(game, name)
                        }
                    },
                )
                if (game.customName != null) add(Opt("Use the original name", FlintIcons.close) { st.dialog = null; st.games.onClearCustomName(game) })
                if (st.games.supportShortcuts()) add(Opt("Add to the home screen", FlintIcons.pad) { st.dialog = null; st.games.onCreateShortcut(game) })
            }
        itemsIndexed(rows) { i, (label, icon, action) ->
            SettingRow(label, icon = icon, focusRequester = if (i == 0) first else null, onClick = action)
        }
    }
}

@Composable
private fun CoversDialog(
    st: FlintState,
    game: Game,
) {
    val ctx = LocalContext.current
    var loading by remember { mutableStateOf(true) }
    var list by remember { mutableStateOf<List<CoverCandidate>>(emptyList()) }
    val first = remember { FocusRequester() }
    LaunchedEffect(game.id) {
        list = Meta.coverCandidates(ctx, game)
        loading = false
        delay(80)
        runCatching { first.requestFocus() }
    }
    DialogTitle(
        "Cover for " + game.displayName(),
        when {
            loading -> "Looking in " + Meta.usableScrapers(ctx).joinToString(", ") { it.name }
            list.isEmpty() -> "No covers found. Add scraper keys under Settings, or pick a picture from your files."
            else -> "Pick one. They are in the order of your sources."
        },
    )
    if (list.isNotEmpty()) {
        LazyVerticalGrid(
            GridCells.Adaptive(104.dp),
            Modifier.heightIn(max = 380.dp),
            contentPadding = PaddingValues(4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(list) { i, c ->
                FocusBox(
                    {
                        st.dialog = null
                        st.scope.launch {
                            runCatching { Meta.setCover(ctx, st.db, game, c.url) }
                                .onSuccess { st.say("Cover changed") }
                                .onFailure { st.say("Could not download that cover") }
                        }
                    },
                    Modifier.fillMaxWidth(),
                    RoundedCornerShape(10.dp),
                    elevate = false,
                    focusRequester = if (i == 0) first else null,
                ) {
                    Column {
                        AsyncImage(
                            model = c.thumb,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().aspectRatio(LocalCoverRatio.current).clip(RoundedCornerShape(10.dp)),
                        )
                        SubLabel(c.source, Modifier.padding(4.dp), 11, 1)
                    }
                }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        HButton({
            st.dialog = null
            st.pickImage { uri -> st.games.onSetCustomCoverUri(game, uri.toString()) }
        }, label = "From a file", focusRequester = if (list.isEmpty() && !loading) first else null)
        if (game.customCoverUri != null) {
            HButton({
                st.dialog = null
                st.games.onClearCustomCoverUri(game)
            }, label = "Use the default cover")
        }
        Spacer(Modifier.weight(1f))
        HButton({ st.dialog = null }, label = "Cancel")
    }
}

@Composable
private fun TextDialog(
    st: FlintState,
    d: Dlg.Text,
) {
    val p = LocalPal.current
    var value by remember { mutableStateOf(d.value) }
    val fr = rememberAutoFocus()
    DialogTitle(d.title, d.hint)
    OutlinedTextField(
        value = value,
        onValueChange = { value = it },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().focusRequester(fr),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions =
            KeyboardActions(onDone = {
                st.dialog = null
                d.onDone(value)
            }),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedTextColor = p.text,
                unfocusedTextColor = p.text,
                focusedBorderColor = p.accent,
                unfocusedBorderColor = p.line,
                cursorColor = p.accent,
            ),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Spacer(Modifier.weight(1f))
        HButton({ st.dialog = null }, label = "Cancel")
        HButton({
            st.dialog = null
            d.onDone(value)
        }, label = "Save", kind = BtnKind.Primary)
    }
}

@Composable
private fun PickDialog(
    st: FlintState,
    d: Dlg.Pick,
) {
    val first = rememberAutoFocus()
    DialogTitle(d.title)
    LazyColumn(Modifier.heightIn(max = 400.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        itemsIndexed(d.options) { i, o ->
            SettingRow(
                o,
                focusRequester = if (i == d.index.coerceAtLeast(0)) first else null,
                trailing = { if (i == d.index) androidx.compose.material3.Icon(FlintIcons.check, null, tint = LocalPal.current.accent) },
            ) {
                st.dialog = null
                d.onPick(i)
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    st: FlintState,
    d: Dlg.Confirm,
) {
    val fr = rememberAutoFocus()
    DialogTitle(d.title, d.body)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Spacer(Modifier.weight(1f))
        HButton({ st.dialog = null }, label = "Cancel", focusRequester = fr)
        HButton({
            st.dialog = null
            d.onYes()
        }, label = d.action, kind = if (d.danger) BtnKind.Danger else BtnKind.Primary)
    }
}

@Composable
private fun InfoDialog(
    st: FlintState,
    d: Dlg.Info,
) {
    val fr = rememberAutoFocus()
    Label(d.title, size = 20, weight = FontWeight.SemiBold, maxLines = 2)
    Text(d.body, color = LocalPal.current.sub, fontSize = 14.sp)
    Row {
        Spacer(Modifier.weight(1f))
        HButton({ st.dialog = null }, label = "OK", kind = BtnKind.Primary, focusRequester = fr)
    }
}

/** A short message at the bottom of the screen. */
@Composable
fun ToastHost(st: FlintState) {
    val t = st.toast ?: return
    val p = LocalPal.current
    Box(Modifier.fillMaxSize().padding(bottom = 84.dp), contentAlignment = Alignment.BottomCenter) {
        Box(
            Modifier.lift(8.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(p.surface2).padding(horizontal = 18.dp, vertical = 11.dp),
        ) {
            Label(t, size = 15, maxLines = 2)
        }
    }
}
