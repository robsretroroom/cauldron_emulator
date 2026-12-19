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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.verticalScroll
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
import com.swordfish.lemuroid.app.flint.FlintPrefs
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
    if (d is Dlg.Options) {
        GameSheetHost(st, d.game)
        return
    }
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
                is Dlg.Options -> {}
                is Dlg.Covers -> CoversDialog(st, d.game)
                is Dlg.Text -> TextDialog(st, d)
                is Dlg.Pick -> PickDialog(st, d)
                is Dlg.Confirm -> ConfirmDialog(st, d)
                is Dlg.Info -> InfoDialog(st, d)
                Dlg.StartMenu -> StartMenuDialog(st)
                is Dlg.Resume -> ResumeDialog(st, d)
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

/** X on a game: one sheet with everything about it, sliding in from the right. Replaces the old Options list and Game settings screen. */
@Composable
private fun GameSheetHost(
    st: FlintState,
    game: Game,
) {
    val p = LocalPal.current
    Box(
        Modifier.fillMaxSize().background(Color(0x99000000)).clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { st.dialog = null },
        contentAlignment = Alignment.CenterEnd,
    ) {
        Column(
            Modifier
                .fillMaxHeight()
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .lift(16.dp, RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp))
                .clip(RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp))
                .background(p.surface)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .focusProperties { exit = { FocusRequester.Cancel } }
                .focusGroup(),
        ) { GameSheet(st, game) }
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.GameSheet(
    st: FlintState,
    game: Game,
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val p = LocalPal.current
    SettingsVersion.value
    val first = rememberAutoFocus()
    val system = remember(game.systemId) { com.swordfish.lemuroid.lib.library.GameSystem.findById(game.systemId) }
    val cores = system.systemCoreConfigs.map { it.coreID }
    val shaderValues = ctx.resources.getStringArray(com.swordfish.lemuroid.R.array.pref_key_shader_filter_values).toList()
    val shaderNames = ctx.resources.getStringArray(com.swordfish.lemuroid.R.array.pref_key_shader_filter_display_names).toList()
    var fav by remember(game.id) { mutableStateOf(game.isFavorite) }
    Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Cover(game, Modifier.height(66.dp), letterSize = 16)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Label(game.displayName(), size = 20, weight = FontWeight.SemiBold, maxLines = 2)
            SubLabel(androidx.compose.ui.res.stringResource(system.shortTitleResId) + " · " + playedLine(ctx, game), size = 14, maxLines = 1)
        }
    }
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 18.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SectionTitle("This game")
        SettingRow("Start fresh", "Ignore the auto save and start from the beginning", icon = FlintIcons.play, focusRequester = first) {
            st.dialog = null
            st.games.onGameRestart(game)
        }
        ToggleRow("Favorite", null, fav) {
            fav = it
            st.games.onFavoriteToggle(game, it)
        }
        SettingRow("Cover and details", "Pick another cover, rename, get details again", icon = FlintIcons.art) {
            st.dialog =
                Dlg.Pick("Cover and details", listOf("Pick another cover", "Get details again", "Rename") + (if (game.customName != null) listOf("Use the original name") else emptyList()), -1) { i ->
                    when (i) {
                        0 -> st.dialog = Dlg.Covers(game)
                        1 -> st.scrape(listOf(game), replace = true)
                        2 ->
                            st.dialog =
                                Dlg.Text("Rename", game.displayName()) { name ->
                                    if (name.isBlank()) st.games.onClearCustomName(game) else st.games.onSetCustomName(game, name)
                                }
                        else -> st.games.onClearCustomName(game)
                    }
                }
        }
        SettingRow(if (st.isHidden(game)) "Show this game again" else "Hide game", "Shown again from Settings, Library, Hidden games", icon = FlintIcons.hide) {
            st.dialog = null
            st.setHidden(game, !st.isHidden(game))
        }
        if (st.games.supportShortcuts()) {
            SettingRow("Add to the home screen", null, icon = FlintIcons.shortcuts) {
                st.dialog = null
                st.games.onCreateShortcut(game)
            }
        }
        SectionTitle("How it plays")
        if (cores.size > 1) {
            val cur = FlintPrefs.gameCore(ctx, game.id)
            SegRow(
                "Core",
                "System default follows Settings, Playing",
                listOf("Default") + cores.map { it.coreDisplayName },
                (cores.indexOfFirst { it.name == cur } + 1).coerceAtLeast(0),
                FlintIcons.chip,
            ) { i ->
                FlintPrefs.setGameCore(ctx, game.id, if (i == 0) "" else cores[i - 1].name)
                SettingsVersion.value++
            }
        }
        val curShader = FlintPrefs.gameShader(ctx, game.id)
        val idx = (shaderValues.indexOf(curShader) + 1).coerceAtLeast(0)
        SettingRow("Shader", "Default follows Settings, Playing", (listOf("Default") + shaderNames).getOrElse(idx) { "Default" }, icon = FlintIcons.display) {
            st.dialog =
                Dlg.Pick("Shader for " + game.displayName(), listOf("System default") + shaderNames, idx) { i ->
                    FlintPrefs.setGameShader(ctx, game.id, if (i == 0) "" else shaderValues[i - 1])
                    st.dialog = Dlg.Options(game)
                }
        }
        SettingRow("Delete saves", "The auto save and the four save slots", icon = FlintIcons.delete) {
            st.dialog =
                Dlg.Confirm("Delete the saves of " + game.displayName() + "?", "The auto save and the four save slots go. Progress the game keeps by itself (in-game saves) stays.", "Delete", danger = true) {
                    st.deleteSaves(game)
                }
        }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), horizontalArrangement = Arrangement.End) {
        HintItems(listOf("A" to "Change", "B" to "Close"))
    }
}

/** The Start menu of the library: view and sort change in the row, Look for new games, Settings. */
@Composable
private fun StartMenuDialog(st: FlintState) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val first = rememberAutoFocus()
    SettingsVersion.value
    DialogTitle("Menu")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SegRow("View", null, listOf("Grid", "List"), if (FlintPrefs.gridView(ctx)) 0 else 1, FlintIcons.grid, focusRequester = first) {
            FlintPrefs.setGridView(ctx, it == 0)
            SettingsVersion.value++
        }
        SegRow("Sort", null, listOf("A–Z", "Recent", "Most played"), FlintPrefs.sort(ctx), FlintIcons.sort) {
            FlintPrefs.setSort(ctx, it)
            SettingsVersion.value++
        }
        SettingRow("Look for new games", FolderActions.currentFolder(st)?.let { "In $it" }, icon = FlintIcons.rescan) {
            st.dialog = null
            FolderActions.rescan(st)
        }
        SettingRow("Settings", null, icon = FlintIcons.settings) {
            st.dialog = null
            st.open(com.swordfish.lemuroid.app.flint.Screen.Settings())
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { HintItems(listOf("A" to "Change", "B" to "Close")) }
}

/** Starting a game that has an auto save: continue from it or start fresh. */
@Composable
private fun ResumeDialog(
    st: FlintState,
    d: Dlg.Resume,
) {
    val fr = rememberAutoFocus()
    val ago =
        ((System.currentTimeMillis() - d.savedAt) / 60_000L).let { m ->
            when {
                m < 1 -> "just now"
                m < 60 -> "$m min ago"
                m < 1440 -> (m / 60).toString() + " h ago"
                else -> (m / 1440).toString() + " days ago"
            }
        }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Cover(d.game, Modifier.height(86.dp), letterSize = 22)
        Spacer(Modifier.width(16.dp))
        Column {
            Label("Continue " + d.game.displayName() + "?", size = 19, weight = FontWeight.SemiBold, maxLines = 2)
            SubLabel("Auto save from $ago, when you left the game.", size = 14, maxLines = 2)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
        HButton({
            st.dialog = null
            st.games.onGameRestart(d.game)
        }, label = "Start fresh")
        HButton({
            st.dialog = null
            st.games.onGamePlay(d.game)
        }, icon = FlintIcons.play, label = "Continue", kind = BtnKind.Primary, focusRequester = fr)
    }
    SubLabel("Settings, System, Continue where you left off: Ask", size = 12)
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
