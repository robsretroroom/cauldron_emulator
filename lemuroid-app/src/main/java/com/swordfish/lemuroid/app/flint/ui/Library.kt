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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** One tab of the library: All, Favorites, Recent or one system. */
data class LibTab(val key: String, val label: String, val meta: MetaSystemID?, val count: Int? = null)

@Composable
fun systemShortName(meta: MetaSystemID): String {
    val first = meta.systemIDs.firstOrNull()?.let { id -> GameSystem.all().firstOrNull { it.id == id } }
    return if (first != null && meta.systemIDs.size == 1) stringResource(first.shortTitleResId) else stringResource(meta.titleResId)
}

val sortNames = listOf("A–Z", "Last played", "Most played")

/** "Played today", "3 days ago", or "Never played". */
fun playedLine(
    ctx: android.content.Context,
    g: Game,
): String {
    val at = g.lastPlayedAt ?: return "Never played"
    val days = ((System.currentTimeMillis() - at) / 86_400_000L).toInt()
    val ago =
        when {
            days <= 0 -> "Played today"
            days == 1 -> "Played yesterday"
            days < 7 -> "Played $days days ago"
            days < 31 -> "Played " + (days / 7) + " week" + (if (days / 7 == 1) "" else "s") + " ago"
            else -> "Played in " + java.text.SimpleDateFormat("MMMM", java.util.Locale.getDefault()).format(java.util.Date(at))
        }
    val t = playTime(FlintPrefs.playMinutes(ctx, g.id))
    return if (t == null) ago else "$ago · $t"
}

fun playTime(minutes: Long): String? =
    when {
        minutes <= 0 -> null
        minutes < 60 -> "$minutes min"
        else -> (minutes / 60).toString() + " h " + (minutes % 60).toString().padStart(2, '0') + " min"
    }

private fun letterOf(g: Game): Char {
    val c = g.displayName().trim().firstOrNull()?.uppercaseChar() ?: '#'
    return if (c in 'A'..'Z') c else '#'
}

@Composable
fun LibraryScreen(st: FlintState) {
    val ctx = LocalContext.current
    val counts by remember { st.db.gameDao().selectSystemsWithCount() }.collectAsState(initial = null)
    val favorites by remember { st.db.gameDao().flintFavorites() }.collectAsState(initial = emptyList())
    val recents by remember { st.db.gameDao().flintRecents() }.collectAsState(initial = emptyList())
    val scanning by remember { PendingOperationsMonitor(ctx).anyLibraryOperationInProgress() }.collectAsState(initial = false)
    val hidden = remember(st.hiddenVersion) { st.hiddenNames() }

    val presentMetas =
        remember(counts) {
            val ids = counts.orEmpty().filter { it.count > 0 }.map { it.systemId }.toSet()
            MetaSystemID.values().filter { m -> m.systemIDs.any { it.dbname in ids } }
        }
    val systemLabels = presentMetas.map { systemShortName(it) }
    val tabs =
        remember(presentMetas, favorites.isNotEmpty(), recents.isNotEmpty(), systemLabels, counts) {
            buildList {
                if (presentMetas.isNotEmpty()) add(LibTab("all", "All", null))
                if (favorites.isNotEmpty()) add(LibTab("fav", "Favorites", null))
                if (recents.isNotEmpty()) add(LibTab("recent", "Recent", null))
                presentMetas.forEachIndexed { i, m ->
                    val n = counts.orEmpty().filter { c -> m.systemIDs.any { it.dbname == c.systemId } }.sumOf { it.count }
                    add(LibTab(m.name, systemLabels[i], m, n))
                }
            }
        }
    val empty = counts != null && tabs.isEmpty()
    androidx.compose.runtime.SideEffect { st.tourDemo = empty }
    if (empty && st.tour != null) {
        DemoLibrary()
        return
    }
    var tabKey by remember { mutableStateOf(FlintPrefs.lastTab(ctx)) }
    val tab = tabs.firstOrNull { it.key == tabKey } ?: tabs.firstOrNull { it.meta != null } ?: tabs.firstOrNull()
    var grid by remember { mutableStateOf(FlintPrefs.gridView(ctx)) }
    var sort by remember { mutableIntStateOf(FlintPrefs.sort(ctx)) }
    var showcase by remember { mutableStateOf(FlintPrefs.libraryStyle(ctx) == 1) }
    LaunchedEffect(st.dialog, SettingsVersion.value) {
        // the Start menu changes view and sort in place; read them again at once
        grid = FlintPrefs.gridView(ctx)
        sort = FlintPrefs.sort(ctx)
        showcase = FlintPrefs.libraryStyle(ctx) == 1
    }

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
                tab.key == "all" -> st.db.gameDao().flintAllFlow()
                tab.key == "fav" -> st.db.gameDao().flintFavorites()
                tab.key == "recent" -> st.db.gameDao().flintRecents()
                else -> st.db.gameDao().flintBySystems(tab.meta!!.systemIDs.map { it.dbname })
            }
        }
    val raw by gamesFlow.collectAsState(initial = emptyList())
    val games =
        remember(raw, hidden, sort, tab?.key) {
            val visible = raw.filter { com.swordfish.lemuroid.app.flint.HearthLink.nameOf(it.fileUri) !in hidden }
            when {
                tab?.key == "recent" -> visible
                sort == 1 -> visible.sortedByDescending { it.lastPlayedAt ?: 0L }
                sort == 2 -> visible.sortedByDescending { FlintPrefs.playMinutes(ctx, it.id) }
                else -> visible
            }
        }
    val continueList = remember(recents, hidden) { recents.filter { com.swordfish.lemuroid.app.flint.HearthLink.nameOf(it.fileUri) !in hidden }.take(3) }
    var focused by remember { mutableStateOf<Game?>(null) }
    val jump = remember { JumpState() }
    val alphabetical = sort == 0 && tab?.key != "recent"

    // Showcase: the game played last comes first (as the wide capsule) when it belongs to this tab
    val lastGame = remember(continueList, games) { continueList.firstOrNull()?.let { l -> games.firstOrNull { it.id == l.id } } }
    val showGames = remember(games, lastGame?.id) { if (lastGame != null) listOf(lastGame) + games.filter { it.id != lastGame.id } else games }
    var showAt by remember(tab?.key) { mutableIntStateOf(0) }
    val at = showAt.coerceIn(0, (showGames.size - 1).coerceAtLeast(0))
    val showFr = rememberAutoFocus(tab?.key to showcase)
    if (showcase) {
        LaunchedEffect(at, showGames) { focused = showGames.getOrNull(at) }
        LaunchedEffect(jump.shownAt) { jump.target?.let { t -> games.getOrNull(t)?.let { g -> showAt = showGames.indexOfFirst { it.id == g.id }.coerceAtLeast(0) } } }
    }

    PadEffect(enabled = st.dialog == null && st.tour == null) { pad ->
        when (pad) {
            Pad.L1 -> moveTab(-1)
            Pad.R1 -> moveTab(1)
            Pad.L2, Pad.R2 -> if (alphabetical) jump.letter(games, focused, if (pad == Pad.R2) 1 else -1)
            Pad.X -> focused?.let { st.dialog = Dlg.Options(it) }
            Pad.Y -> focused?.let { st.games.onFavoriteToggle(it, !it.isFavorite) }
            Pad.START -> st.dialog = Dlg.StartMenu
            else -> {}
        }
    }

    val compact = LocalCompact.current
    if (showcase && showGames.isNotEmpty()) ShowcaseBackground(focused)
    Frame(
        title = "Cauldron",
        hints = emptyList(),
        headerCenter = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FlintMark(30.dp)
                Spacer(Modifier.width(12.dp))
                if (compact) {
                    Label("Cauldron", size = 22, weight = FontWeight.SemiBold)
                } else {
                    Tabs(tabs, tab, onPick = {
                        tabKey = it.key
                        FlintPrefs.setLastTab(ctx, it.key)
                    }, onMove = ::moveTab)
                }
            }
        },
        trailing = {
            val act = st.activity ?: if (scanning && tabs.isNotEmpty()) "Scanning your games" else null
            if (act != null && !compact) {
                Pill(act)
                Spacer(Modifier.width(12.dp))
            }
            if (!compact) HButton({ st.open(Screen.Search) }, icon = FlintIcons.search)
        },
        bar = {
          androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
            val wideBar = maxWidth >= LETTER_HINT_FROM.dp
            Row(
                Modifier.fillMaxWidth().height(if (compact && !LocalController.current) 76.dp else if (compact) 56.dp else 64.dp).padding(horizontal = sidePad()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (compact && !LocalController.current) {
                    HButton({ st.open(Screen.Search) }, icon = FlintIcons.search, label = "Search")
                    Spacer(Modifier.weight(1f))
                    HButton({ st.dialog = Dlg.StartMenu }, icon = FlintIcons.more, label = "Menu")
                } else if (compact) {
                    // narrow screen with a controller (a 4:3 handheld, the Retroid Classic): Search, then the button hints, as in Hearth
                    HButton({ st.open(Screen.Search) }, icon = FlintIcons.search)
                    Spacer(Modifier.weight(1f))
                    val a = if (showcase && FlintPrefs.gamePageFirst(ctx)) "Open" else "Play"
                    Row(Modifier.tourTarget("hints"), verticalAlignment = Alignment.CenterVertically) { HintItems(listOf("A" to a, "X" to "Game", "Y" to "Favorite")) }
                    HintItems(listOf("Start" to "Menu"))
                } else {
                    // on a narrow screen (4:3, Retroid Classic) only the four button hints fit: the letter-jump hint is left out
                    if (alphabetical && games.isNotEmpty() && wideBar) HintItems(listOf("L2" to "", "R2" to "Jump to a letter"))
                    Spacer(Modifier.weight(1f))
                    val a = if (showcase && FlintPrefs.gamePageFirst(ctx)) "Open" else "Play"
                    Row(Modifier.tourTarget("hints"), verticalAlignment = Alignment.CenterVertically) { HintItems(listOf("A" to a, "X" to "Game", "Y" to "Favorite")) }
                    HintItems(listOf("Start" to "Menu"))
                }
            }
          }
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            if (compact && tabs.isNotEmpty()) {
                Box(Modifier.padding(horizontal = 12.dp)) {
                    Tabs(tabs, tab, onPick = {
                        tabKey = it.key
                        FlintPrefs.setLastTab(ctx, it.key)
                    }, onMove = ::moveTab, keys = LocalController.current)
                }
            }
            when {
                counts == null -> Box(Modifier.fillMaxSize())
                tabs.isEmpty() && scanning -> Scanning(st)
                tabs.isEmpty() -> EmptyLibrary(st, scanning)
                showcase && showGames.isNotEmpty() ->
                    if (upright()) {
                        ShowcasePortrait(st, showGames, at, { showAt = it }, lastGame?.id, showFr)
                    } else {
                        ShowcaseRow(st, showGames, at, { showAt = it }, lastGame?.id, showFr)
                    }
                grid ->
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f)) {
                            GameGrid(st, games, tab?.key ?: "", if (tab?.key == "recent") emptyList() else continueList, jump) { focused = it }
                        }
                    }
                else ->
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f)) { GameList(st, games, tab?.key ?: "", jump, alphabetical) { focused = it } }
                    }
            }
        }
        LetterBubble(jump)
        if (st.tour == null && games.isNotEmpty()) Tips(st, counts.orEmpty().filter { it.count > 0 }.map { it.systemId })
    }
}

/** One-time tips, one at a time: an artwork key when there is none, a BIOS file when a system in the library needs one. */
@Composable
private fun Tips(
    st: FlintState,
    systemIds: List<String>,
) {
    val ctx = LocalContext.current
    if (!FlintPrefs.tourDone(ctx)) return
    var hidden by remember { mutableStateOf(setOf<String>()) }
    val noKey = listOf("SteamGridDB", "TheGamesDB").all { FlintPrefs.key(ctx, it).isBlank() }
    var biosSystem by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(systemIds) {
        if (FlintPrefs.tipShown(ctx, "bios")) return@LaunchedEffect
        biosSystem =
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                systemIds.firstNotNullOfOrNull { id ->
                    runCatching {
                        val system = GameSystem.findById(id)
                        val core = st.coresSelection.getCoreConfigForSystem(system)
                        val dir = st.directories.getSystemDirectory()
                        if (core.requiredBIOSFiles.any { !java.io.File(dir, it).exists() }) ctx.getString(system.titleResId) else null
                    }.getOrNull()
                }
            }
    }
    when {
        noKey && "art" !in hidden && !FlintPrefs.tipShown(ctx, "art") ->
            TipBar(
                "Better covers and backgrounds",
                "A free SteamGridDB key gives covers, backgrounds and logos. Or take the keys from Hearth.",
                "Add a key",
                onLater = {
                    FlintPrefs.setTipShown(ctx, "art")
                    hidden = hidden + "art"
                },
                onAction = {
                    FlintPrefs.setTipShown(ctx, "art")
                    hidden = hidden + "art"
                    st.open(Screen.Settings(SettingsPage.LIBRARY))
                },
            )
        biosSystem != null && "bios" !in hidden && !FlintPrefs.tipShown(ctx, "bios") ->
            TipBar(
                "$biosSystem needs a BIOS file",
                "Copy it into Roms/bios and look for games again. Settings, Playing, Cores and BIOS lists what Cauldron found.",
                "Show which",
                onLater = {
                    FlintPrefs.setTipShown(ctx, "bios")
                    hidden = hidden + "bios"
                },
                onAction = {
                    FlintPrefs.setTipShown(ctx, "bios")
                    hidden = hidden + "bios"
                    st.open(Screen.Cores)
                },
            )
    }
}

/** Jumping by letter with L2 and R2: scrolls to the first game of the next or previous letter and puts the focus on it. */
class JumpState {
    var target by mutableStateOf<Int?>(null)

    /** The letter jumped to, shown big in the middle for a moment, and the game it landed on. */
    var shown by mutableStateOf<Char?>(null)
    var shownCount by mutableStateOf(0)
    var shownTitle by mutableStateOf("")
    var shownAt by mutableStateOf(0L)

    fun letter(
        games: List<Game>,
        from: Game?,
        dir: Int,
    ) {
        if (games.isEmpty()) return
        val cur = from?.let { letterOf(it) } ?: letterOf(games.first())
        val letters = games.map { letterOf(it) }.distinct()
        val i = letters.indexOf(cur)
        val next = letters.getOrNull((i + dir).coerceIn(0, letters.size - 1)) ?: return
        target = games.indexOfFirst { letterOf(it) == next }.takeIf { it >= 0 }
        shown = next
        shownCount = games.count { letterOf(it) == next }
        shownTitle = target?.let { games[it].displayName() } ?: ""
        shownAt = System.currentTimeMillis()
    }
}

/** The letter L2 / R2 jumped to: big and readable in the middle of the screen, with its neighbours, for a moment. */
@Composable
private fun LetterBubble(jump: JumpState) {
    val p = LocalPal.current
    val c = jump.shown ?: return
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(jump.shownAt) {
        visible = true
        kotlinx.coroutines.delay(900)
        visible = false
    }
    if (!visible) return
    val letters = "#ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    val i = letters.indexOf(c).coerceAtLeast(0)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.width(220.dp).lift(12.dp, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp)).background(p.surface).padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Label(c.toString(), size = 88, color = p.accent, weight = FontWeight.Bold)
            Label(jump.shownTitle + " · " + jump.shownCount + (if (jump.shownCount == 1) " game" else " games"), Modifier.padding(horizontal = 14.dp), 15, p.sub)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                (i - 2..i + 2).forEach { k ->
                    if (k in letters.indices) Label(letters[k].toString(), size = 20, color = if (k == i) p.text else p.sub, weight = FontWeight.SemiBold)
                }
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
    Row(Modifier.tourTarget("tabs"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (keys) HButton({ onMove(-1) }, label = "L1")
        Row(
            Modifier.weight(1f, fill = false).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { i, t ->
                // a thin line between the collections (All, Favorites, Recent) and the systems
                if (t.meta != null && i > 0 && tabs[i - 1].meta == null) {
                    Box(Modifier.padding(horizontal = 6.dp).size(width = 1.dp, height = 22.dp).background(p.text.copy(alpha = 0.16f)))
                }
                val on = t == current
                FocusBox(
                    { onPick(t) },
                    Modifier.height(40.dp),
                    RoundedCornerShape(50),
                    background = if (on) p.accent else Color.Transparent,
                    elevate = false,
                ) {
                    Row(Modifier.align(Alignment.Center).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Label(t.label, size = 15, color = if (on) p.onAccent else p.text.copy(alpha = 0.85f), weight = if (on) FontWeight.SemiBold else FontWeight.Medium)
                        if (t.count != null) {
                            Spacer(Modifier.width(6.dp))
                            Label(t.count.toString(), size = 13, color = if (on) p.onAccent.copy(alpha = 0.75f) else p.sub, weight = FontWeight.SemiBold)
                        }
                    }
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
                if (!showTitle && letterSize > 20) Label(game.displayName(), size = 12, color = p.sub, maxLines = 3)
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

/** Touch picks a game with the first tap and plays it with the second; a controller plays it with A right away. */
@Composable
private fun rememberTapToPlay(
    st: FlintState,
    selected: Int?,
    select: (Game) -> Unit,
): (Game) -> Unit {
    val mode = LocalInputModeManager.current
    return { g ->
        if (mode.inputMode == InputMode.Touch && selected != g.id) select(g) else st.play(g)
    }
}

@Composable
private fun ContinueRow(
    st: FlintState,
    list: List<Game>,
    focusRequester: FocusRequester?,
    onFocus: (Game) -> Unit,
) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val first = list.firstOrNull() ?: return
    // shorter on a compact screen held sideways (4:3, Retroid Classic): the tab row under the header takes the height there
    Row(Modifier.fillMaxWidth().height(if (LocalCompact.current && !upright()) 84.dp else 112.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        FocusBox(
            { st.games.onGamePlay(first) },
            Modifier.weight(1f).fillMaxHeight(),
            RoundedCornerShape(16.dp),
            background = p.surface2,
            focusRequester = focusRequester,
            onFocus = { onFocus(first) },
            onLongClick = { st.dialog = Dlg.Options(first) },
        ) {
            Row(Modifier.fillMaxSize().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Cover(first, Modifier.fillMaxHeight(), letterSize = 22)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Label("CONTINUE", size = 12, color = p.accent, weight = FontWeight.Bold)
                    Label(first.displayName(), size = 19, weight = FontWeight.SemiBold)
                    SubLabel(playedLine(ctx, first), size = 13, maxLines = 1)
                }
                if (showHints()) {
                    HintKey("A")
                    Label("Continue", Modifier.padding(start = 6.dp, end = 8.dp), 14, p.sub)
                }
            }
        }
        if (!LocalCompact.current) {
            list.drop(1).forEach { g ->
                FocusBox(
                    { st.games.onGamePlay(g) },
                    Modifier.width(132.dp).fillMaxHeight(),
                    RoundedCornerShape(16.dp),
                    background = p.surface,
                    elevate = false,
                    onFocus = { onFocus(g) },
                    onLongClick = { st.dialog = Dlg.Options(g) },
                ) {
                    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Label(stringResource(GameSystem.findById(g.systemId).shortTitleResId), size = 11, color = p.sub, weight = FontWeight.SemiBold)
                        Column {
                            Label(g.displayName(), size = 14, weight = FontWeight.SemiBold, maxLines = 2)
                            SubLabel(playedLine(ctx, g).substringBefore(" · ").removePrefix("Played "), size = 12, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameGrid(
    st: FlintState,
    games: List<Game>,
    tabKey: String,
    continueList: List<Game>,
    jump: JumpState,
    onFocus: (Game) -> Unit,
) {
    val ctx = LocalContext.current
    val compact = LocalCompact.current
    val state = rememberLazyGridState()
    val first = rememberAutoFocus(tabKey + games.size.coerceAtMost(1))
    var focusedId by remember { mutableStateOf<Int?>(null) }
    val requesters = remember(tabKey) { HashMap<Int, FocusRequester>() }
    val titles = remember(ThemeVersion.value) { FlintPrefs.coverTitles(ctx) }
    val header = if (continueList.isNotEmpty()) 1 else 0
    LaunchedEffect(tabKey) { state.scrollToItem(0) }
    LaunchedEffect(jump.target) {
        val t = jump.target ?: return@LaunchedEffect
        val g = games.getOrNull(t) ?: return@LaunchedEffect
        state.scrollToItem(t + header)
        delay(60)
        runCatching { requesters[g.id]?.requestFocus() }
        jump.target = null
    }
    val select: (Game) -> Unit = { g ->
        focusedId = g.id
        onFocus(g)
    }
    val tap = rememberTapToPlay(st, focusedId, select)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(((if (compact) 104 else 112) * (LocalCoverRatio.current / (2f / 3f)).coerceIn(1f, 2.4f)).dp),
        state = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = sidePad(), vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (header == 1) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "continue") {
                ContinueRow(st, continueList, first, select)
            }
        }
        itemsIndexed(games, key = { _, g -> g.id }) { i, g ->
            val fr = requesters.getOrPut(g.id) { if (i == 0 && header == 0) first else FocusRequester() }
            FocusBox(
                { tap(g) },
                Modifier.fillMaxWidth().then(if (i == 0) Modifier.tourTarget("game") else Modifier),
                RoundedCornerShape(12.dp),
                elevate = false,
                focusRequester = fr,
                onFocus = { select(g) },
                onLongClick = { st.dialog = Dlg.Options(g) },
            ) {
                Box {
                    Cover(g, Modifier.fillMaxWidth(), showTitle = titles == 1 || (titles == 0 && focusedId == g.id))
                    if (g.isFavorite) {
                        Icon(FlintIcons.favorite, null, tint = LocalPal.current.accent, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(18.dp))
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
    jump: JumpState,
    alphabetical: Boolean,
    onFocus: (Game) -> Unit,
) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val compact = LocalCompact.current
    val first = rememberAutoFocus(tabKey + games.size.coerceAtMost(1))
    var current by remember(tabKey) { mutableStateOf(games.firstOrNull()) }
    val state = rememberLazyListState()
    val requesters = remember(tabKey) { HashMap<Int, FocusRequester>() }
    LaunchedEffect(tabKey) { state.scrollToItem(0) }
    LaunchedEffect(jump.target) {
        val t = jump.target ?: return@LaunchedEffect
        val g = games.getOrNull(t) ?: return@LaunchedEffect
        state.scrollToItem(t)
        delay(60)
        runCatching { requesters[g.id]?.requestFocus() }
        jump.target = null
    }
    val select: (Game) -> Unit = { g ->
        current = g
        onFocus(g)
    }
    val tap = rememberTapToPlay(st, current?.id, select)
    Row(Modifier.fillMaxSize().padding(start = sidePad(), end = if (compact) sidePad() else 0.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        LazyColumn(
            Modifier.weight(1f).fillMaxSize(),
            state = state,
            contentPadding = PaddingValues(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(games, key = { _, g -> g.id }) { i, g ->
                val fr = requesters.getOrPut(g.id) { if (i == 0) first else FocusRequester() }
                FocusBox(
                    { tap(g) },
                    (if (i == 0) Modifier.tourTarget("game") else Modifier).fillMaxWidth().heightIn(min = 66.dp),
                    RoundedCornerShape(16.dp),
                    background = p.surface,
                    elevate = false,
                    focusRequester = fr,
                    onFocus = { select(g) },
                    onLongClick = { st.dialog = Dlg.Options(g) },
                ) {
                    Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 16.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Cover(g, Modifier.height(54.dp), letterSize = 15)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Label(g.displayName(), size = 16, weight = FontWeight.SemiBold)
                            SubLabel(playedLine(ctx, g), size = 13, maxLines = 1)
                        }
                        if (g.isFavorite) Icon(FlintIcons.favorite, null, tint = p.accent, modifier = Modifier.padding(end = 8.dp).size(16.dp))
                        if (g.lastPlayedAt != null) Box(Modifier.size(8.dp).clip(CircleShape).background(p.accent))
                    }
                }
            }
        }
        if (!compact) {
            val g = current ?: games.firstOrNull()
            if (g != null) GameDetailPane(st, g, Modifier.width(minOf(300.dp, LocalScreenSize.current.width * 0.4f)).padding(end = sidePad()))
        }
    }
}

@Composable
private fun GameDetailPane(
    st: FlintState,
    g: Game,
    modifier: Modifier,
) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val d = remember(g.fileUri, st.detailsVersion) { Meta.details(ctx, g) }
    val minutes = remember(g.id, g.lastPlayedAt) { FlintPrefs.playMinutes(ctx, g.id) }
    Column(modifier.fillMaxHeight().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row {
            Cover(g, Modifier.height(if (LocalCoverRatio.current > 1.2f) 72.dp else 144.dp), letterSize = 30)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Label(g.displayName(), size = 18, weight = FontWeight.SemiBold, maxLines = 2)
                val line = listOfNotNull(d?.developer ?: g.developer, d?.year(), d?.genre?.substringBefore(',')).joinToString(" · ")
                if (line.isNotBlank()) SubLabel(line, size = 12, maxLines = 2)
                Spacer(Modifier.height(8.dp))
                playTime(minutes)?.let { InfoLine(FlintIcons.clock, "$it played") }
                val core = FlintPrefs.gameCore(ctx, g.id).ifBlank { null }
                InfoLine(FlintIcons.chip, core?.lowercase()?.replaceFirstChar { it.uppercase() } ?: stringResource(GameSystem.findById(g.systemId).shortTitleResId))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (g.lastPlayedAt != null) {
                HButton({ st.games.onGamePlay(g) }, Modifier.weight(1f), FlintIcons.play, "Continue", BtnKind.Primary)
                HButton({ st.games.onGameRestart(g) }, Modifier.weight(1f), label = "Start fresh")
            } else {
                HButton({ st.games.onGameRestart(g) }, Modifier.weight(1f), FlintIcons.play, "Play", BtnKind.Primary)
            }
        }
        if (d?.summary != null) Label(d.summary, size = 12, color = p.text.copy(alpha = 0.8f), maxLines = 4)
    }
}

@Composable
private fun InfoLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        Icon(icon, null, tint = LocalPal.current.sub, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Label(text, size = 12, color = LocalPal.current.text.copy(alpha = 0.85f))
    }
}

/** The first scan: what Cauldron has found so far, system by system. */
@Composable
private fun Scanning(st: FlintState) {
    val p = LocalPal.current
    val counts by remember { st.db.gameDao().selectSystemsWithCount() }.collectAsState(initial = emptyList())
    val found = counts.filter { it.count > 0 }
    Row(Modifier.fillMaxSize().padding(horizontal = 40.dp), horizontalArrangement = Arrangement.spacedBy(56.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(320.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlintMark(110.dp)
            Label("Looking for games", size = 26, weight = FontWeight.SemiBold)
            SubLabel("Cauldron reads your ROM folder. Covers come in after the scan, so you can start playing now.", size = 14, maxLines = 3)
            androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)), color = p.accent, trackColor = p.surface2)
            SubLabel(found.sumOf { it.count }.toString() + " games found", size = 13)
        }
        // the list of systems only where both columns fit beside each other
        if (found.isNotEmpty() && LocalScreenSize.current.width >= 800.dp) {
            Column(
                Modifier.width(320.dp).clip(RoundedCornerShape(18.dp)).background(p.surface).padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                found.take(9).forEach { c ->
                    val name = GameSystem.all().firstOrNull { it.id.dbname == c.systemId }?.let { stringResource(it.titleResId) } ?: c.systemId
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(p.accent))
                        Spacer(Modifier.width(12.dp))
                        Label(name, Modifier.weight(1f), 14)
                        Label(c.count.toString() + " games", size = 14, color = p.accent)
                    }
                }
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
                "Choose your ROM folder. Cauldron finds the games in one folder per system, like Hearth's Hearth/roms.",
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

/** Units wide from which the library bar also shows the L2/R2 "Jump to a letter" hint (Cauldron only, not in [ScaleSpec]). */
private const val LETTER_HINT_FROM = 760f
