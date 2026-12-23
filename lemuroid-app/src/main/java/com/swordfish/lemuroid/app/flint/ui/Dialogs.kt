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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.focus.onFocusChanged
import com.swordfish.lemuroid.app.flint.ui.firelight.FireEmberDot
import com.swordfish.lemuroid.app.flint.ui.firelight.FirePictureTile
import com.swordfish.lemuroid.app.flint.ui.firelight.FireFocusKind
import com.swordfish.lemuroid.app.flint.ui.firelight.FireMenuPanel
import com.swordfish.lemuroid.app.flint.ui.firelight.FireMenuScrim
import com.swordfish.lemuroid.app.flint.ui.firelight.FireScrim
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.fireFocus
import com.swordfish.lemuroid.app.flint.ui.firelight.fireGlass
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSolid
import com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalItemFocused

/** Draws the open dialog over the screen. Focus stays inside it until it closes. */
@Composable
fun DialogHost(st: FlintState) {
    // when the dialogs close, the focus goes straight back to the item that opened the first of them
    val open = st.dialog != null
    var opener by remember { mutableStateOf<FocusRequester?>(null) }
    LaunchedEffect(open) {
        if (open) {
            opener = LastFocus.focused
        } else {
            val o = opener ?: return@LaunchedEffect
            opener = null
            // the dialog has let go of the focus by now (its own requests ended with it)
            delay(40)
            runCatching { o.requestFocus() }
        }
    }
    val d = st.dialog ?: return
    val f = LocalFire.current
    if (d is Dlg.Options) {
        GameSheetHost(st, d.game)
        return
    }
    if (d == Dlg.Licences) {
        LicencesPopup { st.dialog = null }
        return
    }
    if (d == Dlg.StartMenu) {
        StartMenuHost(st)
        return
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // the dimmed layer that closes the dialog is a box of its own, behind the card (never around it)
        FireScrim(f, Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { st.dialog = null })
        // never taller than the screen: what doesn't fit scrolls (by finger, and with the controller as the focus moves)
        Column(
            Modifier
                .padding(if (LocalCompact.current) 12.dp else 24.dp)
                .widthIn(max = if (d is Dlg.Covers) 720.dp else 560.dp)
                .fillMaxWidth()
                .heightIn(max = LocalScreenSize.current.height - 16.dp)
                .clip(RoundedCornerShape(FireSpec.CARD_RADIUS))
                .fireSolid(f, RoundedCornerShape(FireSpec.CARD_RADIUS))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .holdFocus(d)
                .focusGroup()
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(if (LocalCompact.current) 18.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (d) {
                is Dlg.Options, Dlg.Licences -> {}
                is Dlg.Covers -> CoversDialog(st, d.game)
                is Dlg.Text -> TextDialog(st, d)
                is Dlg.Pick -> PickDialog(st, d)
                is Dlg.Confirm -> ConfirmDialog(st, d)
                is Dlg.Info -> InfoDialog(st, d)
                is Dlg.Slider -> SliderDialog(st, d)
                Dlg.StartMenu -> {}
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
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        androidx.compose.foundation.text.BasicText(title, style = fireTitle(22.sp, LocalFire.current.text), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        if (sub != null) SubLabel(sub, size = 14, maxLines = 4)
    }
}

/** X on a game: one sheet with everything about it, sliding in from the right. Replaces the old Options list and Game settings screen. */
@Composable
private fun GameSheetHost(
    st: FlintState,
    game: Game,
) {
    val f = LocalFire.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
        FireScrim(f, Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { st.dialog = null })
        val shape = RoundedCornerShape(topStart = FireSpec.CARD_RADIUS, bottomStart = FireSpec.CARD_RADIUS)
        Column(
            Modifier
                .fillMaxHeight()
                .width(sheetWidth(480.dp, 360.dp))
                .clip(shape)
                .fireSolid(f, shape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .holdFocus(game.id)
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
            androidx.compose.foundation.text.BasicText(game.displayName(), style = fireTitle(22.sp, LocalFire.current.text), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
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
                "Default follows Settings, Playing. Fastest: " + com.swordfish.lemuroid.app.flint.CoreSpeed.fastest(system).coreDisplayName,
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
    Row(Modifier.fillMaxWidth().height(FireSpec.BAR).padding(horizontal = 18.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        HintItems(listOf("A" to "Change", "B" to "Close"))
    }
}

/**
 * The Start menu of the library at the bottom right, right above "Start Menu" in the hint bar (or the Menu button), growing
 * upwards at most to the header, over a lighter dimmed layer that closes it.
 */
@Composable
private fun StartMenuHost(st: FlintState) {
    val f = LocalFire.current
    Box(Modifier.fillMaxSize()) {
        FireMenuScrim(f, null, null, Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { st.dialog = null })
        Box(
            Modifier.fillMaxSize().padding(top = FireSpec.HEADER, bottom = FireSpec.BAR, end = sidePad() - FireSpec.EDGE),
            contentAlignment = Alignment.BottomEnd,
        ) {
            FireMenuPanel(
                "Menu",
                f,
                Modifier
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .holdFocus(Dlg.StartMenu)
                    .focusGroup()
                    .verticalScroll(androidx.compose.foundation.rememberScrollState()),
            ) { StartMenuDialog(st) }
        }
    }
}

/** The Start menu's entries: view and sort change in the row, Look for new games, Settings. */
@Composable
private fun StartMenuDialog(st: FlintState) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val first = rememberAutoFocus()
    SettingsVersion.value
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
            androidx.compose.foundation.text.BasicText("Continue " + d.game.displayName() + "?", style = fireTitle(22.sp, LocalFire.current.text), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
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

/**
 * Hearth's picture window: the kind of picture (cover, wide capsule, background, logo) with a lit ember when it has one,
 * one tab per source, ten pictures at a time with "Load more", your own picture from a file, and Remove. It stays open
 * after a choice, so all four can be set in one go; only Done or B closes it. The picture in use has a check mark, and a
 * picture that is not in the list (uploaded, from before) stands first. What was replaced is deleted only when the window
 * closes, so a choice can be taken back.
 */
@Composable
private fun CoversDialog(
    st: FlintState,
    game: Game,
) {
    val ctx = LocalContext.current
    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    val sources = remember { com.swordfish.lemuroid.app.flint.Scrapers.all }
    val order = remember { FlintPrefs.scraperOrder(ctx) }
    val kinds = listOf("Cover", "Wide capsule", "Background", "Logo")
    // 0 cover, 1 wide capsule, 2 background, 3 logo
    var kind by remember { mutableStateOf(0) }
    var tab by remember { mutableStateOf(sources.indexOfFirst { it.name == order.firstOrNull() }.coerceAtLeast(0)) }
    var results by remember { mutableStateOf<Map<Int, Result<List<CoverCandidate>>>>(emptyMap()) }
    var shown by remember(tab, kind) { mutableStateOf(10) }
    var focusIdx by remember(tab, kind) { mutableStateOf(-1) }
    val first = rememberAutoFocus()
    fun codeKind(k: Int) = when (k) { 0 -> "cover"; 1 -> "wide"; 3 -> "logo"; else -> "hero" }
    val artKind = when (kind) { 1 -> "wide"; 3 -> "logo"; else -> "hero" }
    val key = tab * 4 + kind
    val coverRatio = LocalCoverRatio.current
    val ratio = when (kind) { 0 -> coverRatio; 1 -> 460f / 215f; 2 -> 16f / 9f; else -> 2f }
    LaunchedEffect(key) {
        if (!results.containsKey(key)) {
            val s = sources[tab]
            val r = if (kind == 0) Meta.coversFrom(ctx, game, s) else Meta.artFrom(ctx, game, s, artKind)
            results = results + (key to r)
        }
    }
    // what each kind shows now (its file) and which picture of a list that is (its code); the files when the window opened
    val opened =
        remember {
            listOf(
                game.customCoverUri?.let { android.net.Uri.parse(it).path },
                Meta.artPath(ctx, game, "wide"),
                Meta.artPath(ctx, game, "hero"),
                Meta.artPath(ctx, game, "logo"),
            )
        }
    val inUse = remember { androidx.compose.runtime.mutableStateListOf(*opened.toTypedArray()) }
    val codes = remember { androidx.compose.runtime.mutableStateListOf(*(0..3).map { Meta.pickedCode(ctx, game, codeKind(it)) }.toTypedArray()) }
    var saving by remember { mutableStateOf<String?>(null) }
    // the files that were replaced go once the window closes
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { st.scope.launch { Meta.dropUnused(ctx, st.db, game) } } }

    fun chose(k: Int, path: String?, code: String?) {
        inUse[k] = path
        codes[k] = code
        Meta.setPickedCode(ctx, game, codeKind(k), code)
    }

    DialogTitle("Pictures for " + game.displayName())
    // the kinds, each with an ember that is lit when it has a picture
    Row(Modifier.focusRequester(first), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        kinds.forEachIndexed { i, k ->
            FocusBox({ kind = i }, Modifier.height(38.dp), RoundedCornerShape(50), background = if (i == kind) f.text.copy(alpha = 0.14f) else Color.Transparent, elevate = false) {
                Row(Modifier.align(Alignment.Center).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FireEmberDot(inUse[i] != null, f, size = 6.dp)
                    Label(k, size = 14, weight = if (i == kind) FontWeight.SemiBold else FontWeight.Medium)
                }
            }
        }
    }
    Segmented(sources.map { it.name }, tab) { tab = it }
    val r = results[key]
    val s = sources[tab]
    val own = opened[kind]?.takeIf { java.io.File(it).exists() }
    when {
        r == null -> SubLabel("Searching " + s.name + "…", size = 15)
        r.isFailure -> {
            val msg = r.exceptionOrNull()?.message ?: "Something went wrong"
            SubLabel(if (msg == "No API key" || (s.needsKey() && FlintPrefs.key(ctx, s.name).isBlank())) "Add your " + s.name + " key under Settings, Library." else msg, size = 15, maxLines = 3)
        }
        r.getOrNull().orEmpty().isEmpty() && own == null ->
            SubLabel(if (kind == 0) "No covers found for this title." else "Nothing found here. SteamGridDB has the most wide capsules, backgrounds and logos.", size = 15, maxLines = 2)
        else -> {
            val all = r.getOrNull().orEmpty()
            val visible = all.take(shown)
            val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
            // new pictures start below the old ones, out of view: scroll there so the first new one is built and takes the focus
            LaunchedEffect(focusIdx) { if (focusIdx >= 0) runCatching { gridState.animateScrollToItem(focusIdx + (if (own != null) 1 else 0)) } }
            LazyVerticalGrid(
                GridCells.Adaptive(if (kind == 0) 104.dp else 200.dp),
                Modifier.heightIn(max = dlgMax(260.dp)),
                state = gridState,
                contentPadding = PaddingValues(FireSpec.EDGE),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // the picture in use (or the one from before) that is not in this list stands first
                if (own != null) {
                    item(key = "own") {
                        FocusBox(
                            {
                                if (inUse[kind] != own) {
                                    st.scope.launch {
                                        if (kind == 0) Meta.useCoverFile(ctx, st.db, game, java.io.File(own)) else Meta.useArtFile(ctx, game, artKind, own)
                                        chose(kind, own, null)
                                    }
                                }
                            },
                            Modifier.fillMaxWidth(),
                            RoundedCornerShape(12.dp),
                            elevate = false,
                            kind = FireFocusKind.Grow,
                            plain = true,
                        ) {
                            FirePictureTile(f, LocalItemFocused.current, inUse[kind] == own && codes[kind] == null, Modifier.fillMaxWidth().aspectRatio(ratio), animate = anim) {
                                AsyncImage(model = java.io.File(own), contentDescription = "The picture from before", contentScale = if (kind == 3) ContentScale.Fit else ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                        }
                    }
                }
                itemsIndexed(visible, key = { i, c -> i.toString() + c.url }) { i, c ->
                    val itemFr = remember { FocusRequester() }
                    if (i == focusIdx) {
                        LaunchedEffect(focusIdx, shown) {
                            delay(60)
                            if (runCatching { itemFr.requestFocus() }.isSuccess) focusIdx = -1
                        }
                    }
                    val code = remember(c.url) { Meta.artCode(c.url) }
                    FocusBox(
                        {
                            if (codes[kind] == code || saving != null) return@FocusBox
                            saving = code
                            val k = kind
                            st.scope.launch {
                                val path =
                                    if (k == 0) {
                                        runCatching { Meta.setCover(ctx, st.db, game, c.url, keepOld = true) }.getOrNull()?.customCoverUri?.let { android.net.Uri.parse(it).path }
                                    } else if (Meta.setArtFromUrl(ctx, game, artKind, c.url, keepOld = true)) {
                                        Meta.artPath(ctx, game, artKind)
                                    } else {
                                        null
                                    }
                                if (path != null) chose(k, path, code) else st.say("Could not download that picture")
                                saving = null
                            }
                        },
                        Modifier.fillMaxWidth(),
                        RoundedCornerShape(12.dp),
                        elevate = false,
                        focusRequester = itemFr,
                        kind = FireFocusKind.Grow,
                        plain = true,
                    ) {
                        FirePictureTile(
                            f, LocalItemFocused.current, codes[kind] == code, Modifier.fillMaxWidth().aspectRatio(ratio),
                            note = if (saving == code) "Saving…" else null, animate = anim,
                        ) {
                            AsyncImage(model = c.thumb, contentDescription = "Picture " + (i + 1), contentScale = if (kind == 3) ContentScale.Fit else ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
                if (shown < all.size) {
                    item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                        HButton({
                            focusIdx = shown
                            shown += 10
                        }, label = "Load more")
                    }
                }
            }
        }
    }
    // the buttons below the pictures; Upload and Remove keep the window open, Done closes it
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        HButton({
            val k = kind
            st.pickImage { uri ->
                st.scope.launch {
                    val path =
                        if (k == 0) {
                            runCatching { Meta.setCoverFromUri(ctx, st.db, game, uri, keepOld = true) }.getOrNull()?.customCoverUri?.let { android.net.Uri.parse(it).path }
                        } else if (Meta.setArtFromUri(ctx, game, artKind, uri, keepOld = true)) {
                            Meta.artPath(ctx, game, artKind)
                        } else {
                            null
                        }
                    if (path != null) chose(k, path, "upload") else st.say("Could not read that picture")
                }
            }
        }, label = "Upload my own")
        if (inUse[kind] != null) {
            HButton({
                val k = kind
                if (k == 0) st.scope.launch { Meta.clearCover(ctx, st.db, game, keepFiles = true) } else Meta.clearArt(ctx, game, artKind, keepFile = true)
                chose(k, null, null)
            }, label = "Remove")
        }
        Spacer(Modifier.weight(1f))
        HButton({ st.dialog = null }, label = "Done", kind = BtnKind.Primary)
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
    // Firelight's field: a pill with a 2 wide accent caret; the ring of focus while it has it
    val f = LocalFire.current
    var fieldFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(50)
    androidx.compose.foundation.text.BasicTextField(
        value = value,
        onValueChange = { value = it },
        singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(color = f.text, fontSize = 17.sp),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(f.accent),
        modifier = Modifier.fillMaxWidth().focusRequester(fr).onFocusChanged { fieldFocused = it.isFocused },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions =
            KeyboardActions(onDone = {
                st.dialog = null
                d.onDone(value)
            }),
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .fireFocus(fieldFocused, FireFocusKind.Dense, 24.dp, f, LocalFireAnimate.current)
                    .clip(shape).fireGlass(f, shape).padding(horizontal = 18.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) { inner() }
        },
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
    LazyColumn(Modifier.heightIn(max = dlgMax(400.dp)), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        itemsIndexed(d.options) { i, o ->
            SettingRow(
                o,
                d.subs?.getOrNull(i),
                focusRequester = if (i == d.index.coerceAtLeast(0)) first else null,
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        d.tags?.getOrNull(i)?.forEach { t -> Pill(t, color = if (t == "Fastest") LocalPal.current.accent else null) }
                        if (i == d.index) FireEmberDot(true, LocalFire.current)
                    }
                },
            ) {
                st.dialog = null
                d.onPick(i)
            }
        }
    }
}

/** A number on a bar, the same as Hearth's slider: left and right with the controller, a tap or a drag with a finger. */
@Composable
private fun SliderDialog(
    st: FlintState,
    d: Dlg.Slider,
) {
    val p = LocalPal.current
    val fr = rememberAutoFocus()
    var v by remember { mutableStateOf(d.value.coerceIn(d.min, d.max)) }
    val span = (d.max - d.min).coerceAtLeast(1)
    DialogTitle(d.title)
    FocusBox(
        {},
        Modifier.fillMaxWidth().heightIn(min = 56.dp).onPreviewKeyEvent { e ->
            val left = e.key == Key.DirectionLeft
            val right = e.key == Key.DirectionRight
            if (!left && !right) return@onPreviewKeyEvent false
            if (e.type == KeyEventType.KeyDown) v = (v + if (right) 1 else -1).coerceIn(d.min, d.max)
            true
        },
        RoundedCornerShape(50),
        focusRequester = fr,
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            val frac = (v - d.min).toFloat() / span
            Box(
                Modifier
                    .weight(1f)
                    .height(28.dp)
                    .pointerInput(d.min, d.max) {
                        detectTapGestures { o -> v = d.min + ((o.x / size.width).coerceIn(0f, 1f) * span).toInt() }
                    }
                    .pointerInput(d.min, d.max) {
                        detectHorizontalDragGestures { change, _ ->
                            v = d.min + ((change.position.x / size.width).coerceIn(0f, 1f) * span).toInt()
                        }
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                val inside = LocalPal.current
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(if (LocalItemFocused.current) inside.text.copy(alpha = 0.2f) else LocalFire.current.coal))
                Box(Modifier.fillMaxWidth(frac).height(8.dp).clip(RoundedCornerShape(50)).background(inside.accent))
            }
            Spacer(Modifier.width(14.dp))
            Label(if (v == d.min && d.min == 0) "Off" else v.toString() + d.unit, Modifier.width(48.dp), 17, weight = FontWeight.Medium)
        }
    }
    SubLabel("Left and right change the value.", Modifier.padding(top = 2.dp), 13, 1)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Spacer(Modifier.weight(1f))
        HButton({ st.dialog = null }, label = "Cancel")
        HButton({
            st.dialog = null
            d.onSave(v)
        }, label = "Save", kind = BtnKind.Primary)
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
    DialogTitle(d.title)
    Text(d.body, color = LocalPal.current.sub, fontSize = 14.sp)
    Row {
        Spacer(Modifier.weight(1f))
        HButton({ st.dialog = null }, label = "OK", focusRequester = fr)
    }
}

/** A short message at the bottom of the screen. */
@Composable
fun ToastHost(st: FlintState) {
    val t = st.toast ?: return
    val f = LocalFire.current
    Box(Modifier.fillMaxSize().padding(bottom = FireSpec.BAR + FireSpec.EDGE), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier.padding(horizontal = 24.dp).clip(RoundedCornerShape(50)).fireSolid(f, RoundedCornerShape(50)).padding(horizontal = 18.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FireEmberDot(true, f)
            Label(t, size = 15, maxLines = 1)
        }
    }
}
