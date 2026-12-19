package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.Meta
import com.swordfish.lemuroid.app.flint.Pad
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.shared.library.PendingOperationsMonitor
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** One tab of the library: Favorites, Recent or one system. */
data class LibTab(val key: String, val label: String, val meta: MetaSystemID?)

@Composable
fun systemShortName(meta: MetaSystemID): String {
    val first = meta.systemIDs.firstOrNull()?.let { id -> GameSystem.all().firstOrNull { it.id == id } }
    return if (first != null && meta.systemIDs.size == 1) stringResource(first.shortTitleResId) else stringResource(meta.titleResId)
}

@Composable
fun LibraryScreen(st: FlintState) {
    val ctx = LocalContext.current
    val counts by remember { st.db.gameDao().selectSystemsWithCount() }.collectAsState(initial = null)
    val favorites by remember { st.db.gameDao().flintFavorites() }.collectAsState(initial = emptyList())
    val recents by remember { st.db.gameDao().flintRecents() }.collectAsState(initial = emptyList())
    val scanning by remember { PendingOperationsMonitor(ctx).anyLibraryOperationInProgress() }.collectAsState(initial = false)

    val presentMetas =
        remember(counts) {
            val ids = counts.orEmpty().filter { it.count > 0 }.map { it.systemId }.toSet()
            MetaSystemID.values().filter { m -> m.systemIDs.any { it.dbname in ids } }
        }
    val systemLabels = presentMetas.map { systemShortName(it) }
    val tabs =
        remember(presentMetas, favorites.isNotEmpty(), recents.isNotEmpty(), systemLabels) {
            buildList {
                if (favorites.isNotEmpty()) add(LibTab("fav", "Favorites", null))
                if (recents.isNotEmpty()) add(LibTab("recent", "Recent", null))
                presentMetas.forEachIndexed { i, m -> add(LibTab(m.name, systemLabels[i], m)) }
            }
        }
    var tabKey by remember { mutableStateOf(FlintPrefs.lastTab(ctx)) }
    val tab = tabs.firstOrNull { it.key == tabKey } ?: tabs.firstOrNull { it.meta != null } ?: tabs.firstOrNull()
    var grid by remember { mutableStateOf(FlintPrefs.gridView(ctx)) }

    fun moveTab(d: Int) {
        if (tabs.isEmpty() || tab == null) return
        val i = (tabs.indexOf(tab) + d + tabs.size) % tabs.size
        tabKey = tabs[i].key
        FlintPrefs.setLastTab(ctx, tabs[i].key)
    }

    val gamesFlow: Flow<List<Game>> =
        remember(tab?.key) {
            when {
                tab == null -> flowOf(emptyList())
                tab.key == "fav" -> st.db.gameDao().flintFavorites()
                tab.key == "recent" -> st.db.gameDao().flintRecents()
                else -> st.db.gameDao().flintBySystems(tab.meta!!.systemIDs.map { it.dbname })
            }
        }
    val games by gamesFlow.collectAsState(initial = emptyList())
    var focused by remember { mutableStateOf<Game?>(null) }

    PadEffect(enabled = st.dialog == null) { pad ->
        when (pad) {
            Pad.L1 -> moveTab(-1)
            Pad.R1 -> moveTab(1)
            Pad.X -> focused?.let { st.dialog = Dlg.Options(it) }
            Pad.Y -> focused?.let { st.games.onFavoriteToggle(it, !it.isFavorite) }
            Pad.START -> st.open(Screen.Settings())
            Pad.SELECT -> {
                grid = !grid
                FlintPrefs.setGridView(ctx, grid)
            }
        }
    }

    val compact = LocalCompact.current
    Frame(
        title = "Flint",
        hints = emptyList(),
        headerCenter = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FlintMark(30.dp)
                Spacer(Modifier.width(12.dp))
                if (compact) {
                    Label("Flint", size = 22, weight = FontWeight.SemiBold)
                } else {
                    Tabs(tabs, tab, onPick = {
                        tabKey = it.key
                        FlintPrefs.setLastTab(ctx, it.key)
                    }, onMove = ::moveTab)
                }
            }
        },
        trailing = {
            val act = st.activity ?: if (scanning) "Scanning your games" else null
            if (act != null && !compact) {
                Pill(act)
                Spacer(Modifier.width(12.dp))
            }
            if (!compact) HButton({ st.open(Screen.Search) }, icon = FlintIcons.search)
        },
        bar = {
            Row(
                Modifier.fillMaxWidth().height(if (compact) 72.dp else 64.dp).padding(horizontal = sidePad()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HButton({ st.open(Screen.Settings()) }, icon = FlintIcons.settings, label = "Settings")
                HButton({
                    grid = !grid
                    FlintPrefs.setGridView(ctx, grid)
                }, icon = if (grid) FlintIcons.list else FlintIcons.grid)
                if (compact) HButton({ st.open(Screen.Search) }, icon = FlintIcons.search)
                Spacer(Modifier.weight(1f))
                if (!compact) HintItems(listOf("A" to "Play", "X" to "Options", "Y" to "Favorite", "Start" to "Menu"))
            }
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            if (compact && tabs.isNotEmpty()) {
                Box(Modifier.padding(horizontal = 12.dp)) {
                    Tabs(tabs, tab, onPick = {
                        tabKey = it.key
                        FlintPrefs.setLastTab(ctx, it.key)
                    }, onMove = ::moveTab, keys = false)
                }
            }
            when {
                counts == null -> Box(Modifier.fillMaxSize())
                tabs.isEmpty() -> EmptyLibrary(st, scanning)
                grid -> GameGrid(st, games, tab?.key ?: "") { focused = it }
                else -> GameList(st, games, tab?.key ?: "") { focused = it }
            }
        }
    }
}

@Composable
private fun Tabs(
    tabs: List<LibTab>,
    current: LibTab?,
    onPick: (LibTab) -> Unit,
    onMove: (Int) -> Unit,
    keys: Boolean = true,
) {
    val p = LocalPal.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (keys) HButton({ onMove(-1) }, label = "L1")
        Row(Modifier.weight(1f, fill = false).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            tabs.forEach { t ->
                val on = t == current
                FocusBox(
                    { onPick(t) },
                    Modifier.height(40.dp),
                    RoundedCornerShape(50),
                    background = if (on) p.text.copy(alpha = 0.14f) else Color.Transparent,
                    elevate = false,
                ) {
                    Label(
                        t.label,
                        Modifier.align(Alignment.Center).padding(horizontal = 14.dp),
                        15,
                        if (on) p.text else p.sub,
                        if (on) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }
        if (keys) HButton({ onMove(1) }, label = "R1")
    }
}

@Composable
fun Cover(
    game: Game,
    modifier: Modifier = Modifier,
    showTitle: Boolean = false,
    letterSize: Int = 34,
) {
    val p = LocalPal.current
    val shape = RoundedCornerShape(12.dp)
    Box(modifier.aspectRatio(LocalCoverRatio.current).lift(3.dp, shape).clip(shape).background(p.surface2), contentAlignment = Alignment.Center) {
        val url = game.displayCoverUrl()
        var failed by remember(url) { mutableStateOf(url == null) }
        if (failed) {
            Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Label(game.displayName().take(1).uppercase(), size = letterSize, color = p.accent, weight = FontWeight.SemiBold)
                if (!showTitle) Label(game.displayName(), size = 12, color = p.sub, maxLines = 3)
            }
        }
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = game.displayName(),
                contentScale = ContentScale.Crop,
                onError = { failed = true },
                onSuccess = { failed = false },
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (showTitle) {
            Box(
                Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
                    .padding(start = 10.dp, end = 10.dp, top = 22.dp, bottom = 9.dp),
            ) {
                Label(game.displayName(), size = 13, color = Color.White, weight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun GameGrid(
    st: FlintState,
    games: List<Game>,
    tabKey: String,
    onFocus: (Game) -> Unit,
) {
    val compact = LocalCompact.current
    val state = rememberLazyGridState()
    val first = rememberAutoFocus(tabKey + games.size.coerceAtMost(1))
    var focusedId by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(tabKey) { state.scrollToItem(0) }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(((if (compact) 104 else 128) * (LocalCoverRatio.current / (2f / 3f)).coerceIn(1f, 2.4f)).dp),
        state = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = sidePad(), vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        itemsIndexed(games, key = { _, g -> g.id }) { i, g ->
            FocusBox(
                { st.games.onGamePlay(g) },
                Modifier.fillMaxWidth(),
                RoundedCornerShape(12.dp),
                elevate = false,
                focusRequester = if (i == 0) first else null,
                onFocus = {
                    focusedId = g.id
                    onFocus(g)
                },
                onLongClick = { st.dialog = Dlg.Options(g) },
            ) {
                Box {
                    Cover(g, Modifier.fillMaxWidth(), showTitle = focusedId == g.id)
                    if (g.isFavorite) {
                        androidx.compose.material3.Icon(
                            FlintIcons.favorite,
                            null,
                            tint = LocalPal.current.accent,
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GameList(
    st: FlintState,
    games: List<Game>,
    tabKey: String,
    onFocus: (Game) -> Unit,
) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val compact = LocalCompact.current
    val first = rememberAutoFocus(tabKey + games.size.coerceAtMost(1))
    var current by remember(tabKey) { mutableStateOf(games.firstOrNull()) }
    val state = rememberLazyListState()
    LaunchedEffect(tabKey) { state.scrollToItem(0) }
    Row(Modifier.fillMaxSize().padding(horizontal = sidePad()), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        LazyColumn(
            Modifier.weight(1f).fillMaxSize(),
            state = state,
            contentPadding = PaddingValues(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(games, key = { _, g -> g.id }) { i, g ->
                val details = remember(g.fileUri, st.detailsVersion) { Meta.details(ctx, g) }
                FocusBox(
                    { st.games.onGamePlay(g) },
                    Modifier.fillMaxWidth().heightIn(min = 66.dp),
                    RoundedCornerShape(16.dp),
                    background = p.surface,
                    elevate = false,
                    focusRequester = if (i == 0) first else null,
                    onFocus = {
                        current = g
                        onFocus(g)
                    },
                    onLongClick = { st.dialog = Dlg.Options(g) },
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Cover(g, Modifier.height(54.dp), letterSize = 15)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Label(g.displayName(), size = 16, weight = FontWeight.SemiBold)
                            val line = listOfNotNull(details?.year(), details?.genre?.substringBefore(',')).joinToString(" · ")
                            SubLabel(line.ifBlank { g.developer ?: "" }, size = 13, maxLines = 1)
                        }
                        if (g.isFavorite) androidx.compose.material3.Icon(FlintIcons.favorite, null, tint = p.accent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        if (!compact) {
            val g = current ?: games.firstOrNull()
            if (g != null) GameDetailPane(st, g, Modifier.width(250.dp))
        }
    }
}

@Composable
private fun GameDetailPane(
    st: FlintState,
    g: Game,
    modifier: Modifier,
) {
    val ctx = LocalContext.current
    val d = remember(g.fileUri, st.detailsVersion) { Meta.details(ctx, g) }
    Column(modifier.fillMaxSize().padding(top = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Cover(g, Modifier.height(if (LocalCoverRatio.current > 1.2f) 110.dp else 160.dp))
        Column(Modifier.fillMaxWidth()) {
            Label(g.displayName(), size = 15, weight = FontWeight.SemiBold, maxLines = 2)
            val line = listOfNotNull(d?.developer ?: g.developer, d?.year(), d?.genre).joinToString(" · ")
            if (line.isNotBlank()) SubLabel(line, size = 12, maxLines = 2)
            if (d?.summary != null) {
                Spacer(Modifier.height(4.dp))
                Label(d.summary, size = 12, color = LocalPal.current.text.copy(alpha = 0.8f), maxLines = 4)
            }
        }
    }
}

@Composable
private fun EmptyLibrary(
    st: FlintState,
    scanning: Boolean,
) {
    val first = rememberAutoFocus()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FlintMark(96.dp)
            Label(if (scanning) "Looking for your games" else "No games yet", size = 22, weight = FontWeight.SemiBold)
            SubLabel(
                if (scanning) {
                    "Flint is scanning your ROM folder. Games show up here as they are found."
                } else {
                    "Choose your ROM folder. Flint finds the games in one folder per system, like Hearth's Hearth/roms."
                },
                Modifier.padding(horizontal = 40.dp),
                15,
                4,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HButton({ FolderActions.useHearthFolders(st) }, label = "Use Hearth's folders", kind = BtnKind.Primary, focusRequester = first)
                HButton({ FolderActions.chooseFolder(st) }, label = "Choose a folder")
                HButton({ FolderActions.rescan(st) }, icon = FlintIcons.rescan)
            }
        }
    }
}
