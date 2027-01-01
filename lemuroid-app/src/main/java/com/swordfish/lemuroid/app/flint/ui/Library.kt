package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.ui.focus.focusProperties
import com.swordfish.lemuroid.app.flint.ui.firelight.FireIcons
import com.swordfish.lemuroid.app.flint.ui.firelight.FireTouchItem
import com.swordfish.lemuroid.app.flint.ui.firelight.FireTouchBar
import com.swordfish.lemuroid.app.flint.ui.firelight.FireBarButton
import com.swordfish.lemuroid.app.flint.ui.firelight.fireListFade
import kotlinx.coroutines.flow.map
import com.swordfish.lemuroid.app.flint.ui.firelight.FireScrollTab
import com.swordfish.lemuroid.app.flint.ui.firelight.FireScrollTabLabel
import com.swordfish.lemuroid.app.flint.ui.firelight.FireScrollTabs
import com.swordfish.lemuroid.app.flint.ui.firelight.FireScrollTabsSpec
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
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
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import com.swordfish.lemuroid.app.flint.ui.firelight.FireApp
import com.swordfish.lemuroid.app.flint.ui.firelight.FireBackdrop
import com.swordfish.lemuroid.app.flint.ui.firelight.FireCover
import com.swordfish.lemuroid.app.flint.ui.firelight.FireDimMark
import com.swordfish.lemuroid.app.flint.ui.firelight.FireEmberDot
import com.swordfish.lemuroid.app.flint.ui.firelight.FireFocusKind
import com.swordfish.lemuroid.app.flint.ui.firelight.FireHintKey
import com.swordfish.lemuroid.app.flint.ui.firelight.FireLoadingLine
import com.swordfish.lemuroid.app.flint.ui.firelight.FireMark
import com.swordfish.lemuroid.app.flint.ui.firelight.FireMissingCover
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireStateScreen
import com.swordfish.lemuroid.app.flint.ui.firelight.FireType
import com.swordfish.lemuroid.app.flint.ui.firelight.fireBarFade
import com.swordfish.lemuroid.app.flint.ui.firelight.fireCaps
import com.swordfish.lemuroid.app.flint.ui.firelight.fireGlass
import com.swordfish.lemuroid.app.flint.ui.firelight.fireInk
import com.swordfish.lemuroid.app.flint.ui.firelight.fireFocus
import com.swordfish.lemuroid.app.flint.ui.firelight.fireFocusFill
import com.swordfish.lemuroid.app.flint.ui.firelight.fireLongName
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSideFade
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSolid
import com.swordfish.lemuroid.app.flint.ui.firelight.fireText
import com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalItemFocused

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
    val counts by remember { st.db.gameDao().selectSystemsWithCount() }.collectAsState(initial = null, context = kotlinx.coroutines.Dispatchers.Main.immediate)
    val favorites by remember { st.db.gameDao().flintFavorites() }.collectAsState(initial = emptyList(), context = kotlinx.coroutines.Dispatchers.Main.immediate)
    val recents by remember { st.db.gameDao().flintRecents() }.collectAsState(initial = emptyList(), context = kotlinx.coroutines.Dispatchers.Main.immediate)
    val scanning by remember { PendingOperationsMonitor(ctx).anyLibraryOperationInProgress() }.collectAsState(initial = false, context = kotlinx.coroutines.Dispatchers.Main.immediate)
    val hidden = remember(st.hiddenVersion) { st.hiddenNames() }
    // the player's own lists, as tabs after Recent; their counts are of the games still in the library
    val cols = remember(com.swordfish.lemuroid.app.flint.Collections.version.intValue) { com.swordfish.lemuroid.app.flint.Collections.all(ctx) }
    val allFiles by remember { st.db.gameDao().flintAllFlow() }.collectAsState(initial = emptyList(), context = kotlinx.coroutines.Dispatchers.Main.immediate)
    val present = remember(allFiles) { allFiles.map { it.fileUri }.toSet() }

    val presentMetas =
        remember(counts) {
            val ids = counts.orEmpty().filter { it.count > 0 }.map { it.systemId }.toSet()
            MetaSystemID.values().filter { m -> m.systemIDs.any { it.dbname in ids } }
        }
    val systemLabels = presentMetas.map { systemShortName(it) }
    val tabs =
        remember(presentMetas, favorites.isNotEmpty(), recents.isNotEmpty(), systemLabels, counts, cols, present) {
            buildList {
                if (favorites.isNotEmpty()) add(LibTab("fav", "Favorites", null))
                if (recents.isNotEmpty()) add(LibTab("recent", "Recent", null))
                cols.forEach { c -> add(LibTab(com.swordfish.lemuroid.app.flint.Collections.tabKey(c.id), c.name, null, c.files.count { it in present })) }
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
    // the Start menu offers this system's page while its tab is open
    androidx.compose.runtime.SideEffect {
        st.systemTab = tab?.meta?.name
        st.recentTab = tab?.key == "recent"
        // and the collection's Rename and Delete while a collection's tab is open
        st.collectionTab = com.swordfish.lemuroid.app.flint.Collections.idOfTab(tab?.key)
    }
    var grid by remember { mutableStateOf(FlintPrefs.gridView(ctx)) }
    var sort by remember { mutableIntStateOf(FlintPrefs.sort(ctx)) }
    var showcase by remember { mutableStateOf(FlintPrefs.libraryStyle(ctx) == 1) }
    LaunchedEffect(st.dialog, SettingsVersion.value) {
        // the Start menu changes view and sort in place; read them again at once
        grid = FlintPrefs.gridView(ctx)
        sort = FlintPrefs.sort(ctx)
        showcase = FlintPrefs.libraryStyle(ctx) == 1
    }

    fun openSystem(t: LibTab) {
        t.meta?.let { st.open(Screen.SystemPage(it.name)) }
    }

    fun moveTab(d: Int) {
        if (tabs.isEmpty() || tab == null) return
        if (tabs.size > 1) com.swordfish.lemuroid.app.flint.Sounds.tab()
        val i = (tabs.indexOf(tab) + d + tabs.size) % tabs.size
        tabKey = tabs[i].key
        FlintPrefs.setLastTab(ctx, tabs[i].key)
    }

    val gamesFlow: Flow<Pair<String, List<Game>>> =
        remember(tab?.key, com.swordfish.lemuroid.app.flint.Collections.version.intValue) {
            val col = com.swordfish.lemuroid.app.flint.Collections.idOfTab(tab?.key)?.let { com.swordfish.lemuroid.app.flint.Collections.get(ctx, it) }
            when {
                tab == null -> flowOf(emptyList<Game>())
                tab.key == "fav" -> st.db.gameDao().flintFavorites()
                tab.key == "recent" -> st.db.gameDao().flintRecents()
                col != null -> col.files.toSet().let { files -> st.db.gameDao().flintAllFlow().map { all -> all.filter { it.fileUri in files } } }
                else -> st.db.gameDao().flintBySystems(tab.meta!!.systemIDs.map { it.dbname })
            }.let { all -> val key = tab?.key ?: ""; all.map { key to it } }
        }
    // the games with the tab they are of: after L1 or R1 the old tab's games stay until the new ones are here, and the focus is set for the new ones
    val answer by gamesFlow.collectAsState(initial = "" to emptyList(), context = kotlinx.coroutines.Dispatchers.Main.immediate)
    val (gamesOf, raw) = answer
    val games =
        remember(answer, hidden, sort) {
            val visible = raw.filter { com.swordfish.lemuroid.app.flint.HearthLink.nameOf(it.fileUri) !in hidden }
            when {
                gamesOf == "recent" -> visible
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
    // asked for again once the games are there, as the lists below do: before that there is no cover to give the focus to
    val showFr = rememberAutoFocus(Triple(tab?.key, showcase, showGames.isEmpty()))
    if (showcase) {
        LaunchedEffect(at, showGames) { focused = showGames.getOrNull(at) }
        LaunchedEffect(jump.shownAt) { jump.target?.let { t -> games.getOrNull(t)?.let { g -> showAt = showGames.indexOfFirst { it.id == g.id }.coerceAtLeast(0) } } }
    }

    // the game whose menu was open is gone from this list when the menu closes (hidden, no favorite any more, out of the collection):
    // the focus goes to the game that took its place, else to the one before it, else to the tab
    val inOrder = if (showcase) showGames else continueList.firstOrNull()?.takeIf { grid && tab?.key != "recent" }?.let { c -> listOf(c) + games.filter { it.id != c.id } } ?: games
    val left = remember { MenuPlace() }
    val tabFr = remember { FocusRequester() }
    androidx.compose.runtime.SideEffect {
        val g = (st.dialog as? Dlg.Options)?.game
        if (g != null && left.id != g.id) {
            left.id = g.id
            left.at = inOrder.indexOfFirst { it.id == g.id }
            left.tab = tab?.key
            left.chosen = tabKey
        }
    }
    LaunchedEffect(st.dialog == null, tab?.key, inOrder.map { it.id }) {
        val id = left.id
        if (st.dialog != null || id == null) return@LaunchedEffect
        // the player has gone on to another tab meanwhile
        if (tabKey != left.chosen) {
            left.id = null
            return@LaunchedEffect
        }
        // (a tab can go with its last game: Favorites)
        if (left.at < 0 || (tab?.key == left.tab && inOrder.any { it.id == id })) {
            // still there. The list may only change a moment later
            kotlinx.coroutines.delay(900)
            left.id = null
            return@LaunchedEffect
        }
        // after what the closing window and a new list do by themselves
        kotlinx.coroutines.delay(240)
        val next = inOrder.getOrNull(left.at.coerceAtMost(inOrder.lastIndex))?.takeIf { tab?.key == left.tab }
        left.id = null
        com.swordfish.lemuroid.app.flint.Sounds.quiet()
        when {
            next == null -> runCatching { tabFr.requestFocus() }
            showcase -> {
                showAt = showGames.indexOfFirst { it.id == next.id }.coerceAtLeast(0)
                runCatching { showFr.requestFocus() }
            }
            else -> jump.to = next.id
        }
    }

    PadEffect(enabled = st.dialog == null && st.tour == null) { pad ->
        when (pad) {
            Pad.L1 -> moveTab(-1)
            Pad.R1 -> moveTab(1)
            Pad.L2, Pad.R2 -> if (alphabetical) jump.letter(games, focused, if (pad == Pad.R2) 1 else -1)
            Pad.X -> focused?.let { st.dialog = Dlg.Options(it) }
            Pad.Y -> focused?.let { st.games.onFavoriteToggle(it, !it.isFavorite) }
            // opening the menu sounds as A does on a row that opens one (Select); closing it plays Back
            Pad.START -> {
                com.swordfish.lemuroid.app.flint.Sounds.select()
                st.dialog = Dlg.StartMenu
            }
            else -> {}
        }
    }

    val compact = LocalCompact.current
    val fire = LocalFire.current
    // also for an empty list: the last picture then fades into the plain room instead of being cut off
    if (showcase) ShowcaseBackground(focused)
    // what Cauldron is busy with: the loading line under the header and a solid pill with Stop for a finger, on every screen size
    val busy = st.activity ?: if (scanning && tabs.isNotEmpty()) "Looking for new games" else null
    // as Hearth: a system's tab shows its own cover shape; Favorites and Recent, which mix systems, one shape of their own
    val tabRatio =
        remember(tab?.key, SettingsVersion.value, com.swordfish.lemuroid.app.flint.HearthTheme.last(ctx)) {
            ratioValue(if (tab?.meta == null) FlintPrefs.favCoverRatio(ctx) else FlintPrefs.systemCoverRatio(ctx, tab.meta.name))
        }
    androidx.compose.runtime.CompositionLocalProvider(LocalCoverRatio provides tabRatio) {
    Box(Modifier.fillMaxSize()) {
    Frame(
        title = "Cauldron",
        hints = emptyList(),
        headerCenter = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FireMark(FireApp.Cauldron, fire, 34.dp, label = null)
                Spacer(Modifier.width(12.dp))
                if (upright() && tabs.isNotEmpty()) {
                    // the board "Library held upright": the tabs beside the logo, fading out where they go on
                    Row(Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                        Tabs(tabs, tab, onPick = {
                            tabKey = it.key
                            FlintPrefs.setLastTab(ctx, it.key)
                        }, onMove = ::moveTab, onHold = ::openSystem, focus = tabFr)
                    }
                } else if (compact || tabs.isEmpty()) {
                    // the board "Empty library": with no tabs the header shows the name in the serif
                    androidx.compose.foundation.text.BasicText("Cauldron", style = fireTitle(if (compact) FireType.CARD_TITLE else FireType.SCREEN_TITLE, fire.text), maxLines = 1)
                } else {
                    Row(Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                        Tabs(tabs, tab, onPick = {
                            tabKey = it.key
                            FlintPrefs.setLastTab(ctx, it.key)
                        }, onMove = ::moveTab, onHold = ::openSystem, focus = tabFr)
                    }
                }
                // the board "Library, busy": what Cauldron is busy with sits in the header right after the tabs
                if (busy != null && !compact) {
                    Spacer(Modifier.width(8.dp))
                    BusyPill(busy, stoppable = st.activity != null) { st.stopScrape() }
                }
            }
        },
        trailing = {
            // on a phone without a controller the search is in the bar
            if (!compact || LocalController.current) HButton({ st.open(Screen.Search) }, icon = KitIcons.search)
        },
        bar = {
            LibraryBar(
                if (tabs.isEmpty()) {
                    listOf("A" to "Select", "Start" to "Menu")
                } else {
                    (if (alphabetical && games.isNotEmpty()) listOf("L2/R2" to "Letter") else emptyList()) + listOf("A" to st.openWord(), "X" to "Options", "Y" to "Favorite", "Start" to "Menu")
                },
                // from the tab that is shown, without its hidden games
                random = if (games.isEmpty()) null else ({ st.random(games) }),
                search = { st.open(Screen.Search) },
                menu = { st.dialog = Dlg.StartMenu },
            )
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            if (compact && !upright() && tabs.isNotEmpty()) {
                Box(Modifier.padding(horizontal = 12.dp)) {
                    Tabs(tabs, tab, onPick = {
                        tabKey = it.key
                        FlintPrefs.setLastTab(ctx, it.key)
                    }, onMove = ::moveTab, onHold = ::openSystem, focus = tabFr)
                }
            }
            when {
                counts == null -> Box(Modifier.fillMaxSize())
                tabs.isEmpty() && scanning -> Scanning(st)
                tabs.isEmpty() -> EmptyLibrary(st, scanning)
                showcase && showGames.isNotEmpty() ->
                    if (upright()) {
                        ShowcasePortrait(st, showGames, at, { showAt = it }, lastGame?.id, showFr, uniform = tab?.meta == null)
                    } else {
                        ShowcaseRow(st, showGames, at, { showAt = it }, lastGame?.id, showFr, uniform = tab?.meta == null)
                    }
                grid ->
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f)) {
                            GameGrid(st, games, gamesOf, if (gamesOf == "recent") emptyList() else continueList, continueList.firstOrNull()?.id, jump) { focused = it }
                        }
                    }
                else ->
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f)) { GameList(st, games, gamesOf, continueList.firstOrNull()?.id, jump, alphabetical) { focused = it } }
                    }
            }
        }
        LetterBubble(jump)
        if (st.tour == null && games.isNotEmpty()) Tips(st, counts.orEmpty().filter { it.count > 0 }.map { it.systemId })
    }
    if (busy != null) BusyLine(busy, stoppable = st.activity != null, pill = compact) { st.stopScrape() }
    }
    }
}

/**
 * What Cauldron is busy with, as Hearth shows it: the loading line under the header (how far, where "3 of 20" says so) and,
 * at the top, the words on a solid pill with "Stop" for a finger when it can be stopped; a controller has it in the Start menu. Nothing covers the games or the hints.
 */
@Composable
private fun BusyLine(
    text: String,
    stoppable: Boolean,
    pill: Boolean,
    stop: () -> Unit,
) {
    val f = LocalFire.current
    val m = Regex("(\\d+) of (\\d+)").find(text)
    val part = m?.let { (it.groupValues[1].toFloatOrNull() ?: 0f) / (it.groupValues[2].toFloatOrNull() ?: 1f).coerceAtLeast(1f) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        FireLoadingLine(f, Modifier.padding(top = FireSpec.HEADER), progress = part, animate = LocalFireAnimate.current)
        // held upright or on a narrow screen the header has no room: the pill sits at the top, over the middle
        if (pill) Box(Modifier.padding(top = 6.dp, start = 16.dp, end = 16.dp)) { BusyPill(text, stoppable, stop) }
    }
}

/** "Artwork 3 of 20  Stop" on a glass pill 40 high, as on the board. */
@Composable
private fun BusyPill(
    text: String,
    stoppable: Boolean,
    stop: () -> Unit,
) {
    val f = LocalFire.current
    Row(
        Modifier.height(40.dp).fireGlass(f, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Label(text, size = FireType.HINT, maxLines = 1)
        if (stoppable) {
            Label("Stop", Modifier.clip(RoundedCornerShape(50)).focusProperties { canFocus = false }.clickable { stop() }.padding(horizontal = 4.dp, vertical = 8.dp), FireType.HINT, f.accentText, FontWeight.SemiBold)
        }
    }
}

/**
 * The library's bar, by the kit: "Random" at the left and the hints ([FireBarButton]); on a phone without a controller Random, Search
 * and Menu ([FireTouchBar]). [random] null: there is no game to pick from, so there is no button.
 */
@Composable
internal fun LibraryBar(
    hints: List<Pair<String, String>>,
    random: (() -> Unit)?,
    search: () -> Unit,
    menu: () -> Unit,
) {
    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    // the bar starts anew when "Random" comes or goes, so each button keeps its own focus
    val withRandom = random != null
    var at by remember(withRandom) { mutableStateOf<String?>(null) }

    @Composable
    fun stop(
        name: String,
        act: () -> Unit,
    ) = focusStop(act, { if (it) at = name else if (at == name) at = null })
    if (LocalCompact.current && !LocalController.current) {
        val items =
            listOfNotNull(
                random?.let { FireTouchItem("Random", FireIcons.random) to stop("Random", it) },
                FireTouchItem("Search", FireIcons.search) to stop("Search", search),
                FireTouchItem("Menu", FireIcons.more) to stop("Menu", menu).tourTarget("menu"),
            )
        androidx.compose.runtime.key(withRandom) { FireTouchBar(items.map { it.first }, f, Modifier.isBar(), focused = items.indexOfFirst { it.first.label == at }.takeIf { it >= 0 }, animate = anim, itemModifier = { items[it].second }) }
    } else {
        HintBar(hints) { if (random != null) FireBarButton("Random", FireIcons.random, f, at == "Random", stop("Random", random), animate = anim) }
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
                "With a free SteamGridDB key, Cauldron finds more and better ones. Or take the keys from Hearth.",
                "Add a key",
                onLater = {
                    FlintPrefs.setTipShown(ctx, "art")
                    hidden = hidden + "art"
                },
                onAction = {
                    FlintPrefs.setTipShown(ctx, "art")
                    hidden = hidden + "art"
                    st.open(Screen.Settings(SettingsPage.ARTWORK))
                },
            )
        biosSystem != null && "bios" !in hidden && !FlintPrefs.tipShown(ctx, "bios") ->
            TipBar(
                "$biosSystem needs a BIOS file",
                "Copy it into Roms/bios and look for new games. Settings, Cores and BIOS lists what Cauldron found.",
                "Show which",
                onLater = {
                    FlintPrefs.setTipShown(ctx, "bios")
                    hidden = hidden + "bios"
                },
                onAction = {
                    FlintPrefs.setTipShown(ctx, "bios")
                    hidden = hidden + "bios"
                    st.open(Screen.Settings(SettingsPage.CORES))
                },
            )
    }
}

/** The game whose menu is or was open, where it stood in the list, and in which tab. */
private class MenuPlace {
    var id: Int? = null
    var at = -1
    var tab: String? = null
    var chosen: String? = null
}

/** Jumping by letter with L2 and R2: scrolls to the first game of the next or previous letter and puts the focus on it. */
class JumpState {
    var target by mutableStateOf<Int?>(null)

    /** The number of a game that gets the focus, without the letter. */
    var to by mutableStateOf<Int?>(null)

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
            Modifier.width(220.dp).clip(RoundedCornerShape(FireSpec.TILE_RADIUS)).fireSolid(LocalFire.current, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            androidx.compose.foundation.text.BasicText(c.toString(), style = fireTitle(FireType.JUMP, p.text, FontWeight.Medium), maxLines = 1)
            Label(jump.shownTitle + " · " + jump.shownCount + (if (jump.shownCount == 1) " game" else " games"), Modifier.padding(horizontal = 14.dp), FireType.BODY, p.sub)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                (i - 2..i + 2).forEach { k ->
                    if (k in letters.indices) Label(letters[k].toString(), size = FireType.MENU_TITLE, color = if (k == i) p.text else p.sub, weight = FontWeight.SemiBold)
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
    /** Held on a system's tab: its own page, as Hearth's Platform settings. */
    onHold: ((LibTab) -> Unit)? = null,
    /** Goes to the open tab. */
    focus: FocusRequester? = null,
) {
    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    // the kit's row (FireScrollTabs) draws and scrolls; focus, taps, sounds and holding a tab stay Cauldron's own
    val state = androidx.compose.foundation.lazy.rememberLazyListState()
    val fadePx = with(LocalDensity.current) { FireScrollTabsSpec.FADE.toPx() }
    val scope = rememberCoroutineScope()
    // the tab with the controller's focus is kept clear of the faded ends (Hearth uses LocalBringIntoViewSpec, which this Compose lacks)
    fun keepClear(i: Int) {
        val info = state.layoutInfo
        val shown = info.visibleItemsInfo.find { it.index == i }
        scope.launch {
            if (shown == null) {
                state.scrollToItem(i)
                return@launch
            }
            val start = shown.offset - (if (i > 0) fadePx else 0f) - info.viewportStartOffset
            val end = shown.offset + shown.size + (if (i < tabs.lastIndex) fadePx else 0f) - info.viewportEndOffset
            val by = if (start < 0) start else if (end > 0) end else 0f
            if (by != 0f) { if (anim) state.animateScrollBy(by) else state.scrollBy(by) }
        }
    }
    val fireTabs =
        remember(tabs) {
            // a thin line between the collections (Favorites, Recent) and the systems; counts only on system tabs; no "All" tab
            // counts on system tabs and on the player's collections; Favorites and Recent show none
            tabs.mapIndexed { i, t -> FireScrollTab(t.key, t.label, if (t.meta != null || t.key.startsWith("col:")) t.count else null, lineBefore = t.meta != null && i > 0 && tabs[i - 1].meta == null) }
        }
    FireScrollTabs(
        fireTabs,
        current?.key ?: "",
        f,
        Modifier.tourTarget("tabs"),
        state = state,
        maxWidth = if (LocalCompact.current) null else FireScrollTabsSpec.MAX_WIDTH,
        // the L1 and R1 keys follow the rule of the button hints
        keys = showHints(),
        animate = anim,
        // L1 and R1 are hints: a finger can press them, the controller has the buttons themselves
        onL1 = { onMove(-1) },
        onR1 = { onMove(1) },
    ) { i, ft, on ->
        val t = tabs[i]
        FocusBox(
            { onPick(t) },
            Modifier,
            RoundedCornerShape(50),
            background = null,
            elevate = false,
            onFocus = { keepClear(i) },
            focusRequester = if (t.key == current?.key) focus else null,
            onLongClick = if (t.meta != null && onHold != null) ({ onHold(t) }) else null,
        ) {
            FireScrollTabLabel(ft, on, LocalItemFocused.current, f, anim)
        }
    }
}


@Composable
fun Cover(
    game: Game,
    modifier: Modifier = Modifier,
    showTitle: Boolean = false,
    letterSize: Int = 34,
    /** Hearth's corners for each place a cover is shown: 14 in grids and rows, 18 beside the list, 8 in search, 6 in a small list. */
    radius: Dp = 14.dp,
    /** The game's own system shape: a cover that stands alone (list, search, sheets) keeps it, also in Favorites and Recent. */
    ratio: Float = coverRatioOf(game),
) {
    val f = LocalFire.current
    val shape = RoundedCornerShape(radius)
    Box(modifier.aspectRatio(ratio).clip(shape), contentAlignment = Alignment.Center) {
        CoverArt(game, letterSize)
        if (showTitle) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(f.tint(Color(0xC7160A06))).padding(10.dp)) {
                androidx.compose.foundation.text.BasicText(game.displayName(), style = fireText(FireType.SMALL, f.tint(Color(0xFFFFF3E6)), FontWeight.SemiBold), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * The least width of a grid column. The tall and square shapes grow with their shape, as before; the wide ones as Hearth's:
 * at least 160 for 4:3 (four covers in a row on a 16:9 handheld) and 200 for 16:9.
 */
private fun gridColumn(
    ratio: Float,
    compact: Boolean,
): Dp =
    when {
        ratio > 1.6f -> 200.dp
        ratio > 1.2f -> 160.dp
        else -> ((if (compact) 104 else 112) * (ratio / (2f / 3f)).coerceIn(1f, 2.4f)).dp
    }

/**
 * A game's cover filling its box, or Firelight's warm tile with the name in the serif when there is none.
 *
 * [uniform] is for Favorites and Recent, which mix systems in one shape (the box's, [LocalCoverRatio]). As Hearth there: a tall
 * picture is cropped to fill; a square or wide one is shown whole on bars in the tile's colour, unless it is close to the shape
 * (see [coverFills]). On a system's own tab every cover fills its shape.
 */
@Composable
fun androidx.compose.foundation.layout.BoxScope.CoverArt(
    game: Game,
    letterSize: Int = 34,
    uniform: Boolean = false,
) {
    val f = LocalFire.current
    val url = game.displayCoverUrl()
    // the warm tile with the name stays until the picture is really there, so a cover (and the Continue card) never looks empty
    var shown by remember(url) { mutableStateOf(false) }
    // the picture's own width / height, once it has loaded
    var own by remember(url) { mutableStateOf(0f) }
    val fill = !uniform || own <= 0f || coverFills(own, LocalCoverRatio.current)
    if (!shown) FireMissingCover(game.displayName(), f, Modifier.fillMaxSize(), showTitle = letterSize > 20)
    if (shown && !fill) Box(Modifier.fillMaxSize().background(f.solid))
    if (url != null) {
        AsyncImage(
            model = url,
            contentDescription = game.displayName(),
            contentScale = if (fill) ContentScale.Crop else ContentScale.Fit,
            onError = { shown = false },
            onSuccess = { s ->
                val size = s.painter.intrinsicSize
                if (size.isSpecified && size.height > 0f) own = size.width / size.height
                shown = true
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * Hearth's rule for covers in Favorites and Recent: does a picture of width / height [pic] fill a tile of shape [tile]?
 * Tall pictures (up to 0.95) are cropped to fill. Square and wide ones fill only within 0.12 of the shape; in 4:3 a picture
 * wider than 1.2 fills too, in 16:9 one wider than 1.6 (so SteamGridDB's wide pictures have no bars). The rest show whole.
 */
internal fun coverFills(
    pic: Float,
    tile: Float,
): Boolean =
    when {
        pic <= 0.95f -> true
        kotlin.math.abs(pic - tile) <= 0.12f -> true
        kotlin.math.abs(tile - 4f / 3f) < 0.01f && pic > 1.2f -> true
        kotlin.math.abs(tile - 16f / 9f) < 0.01f && pic > 1.6f -> true
        else -> false
    }

/** Hearth's star that marks a favourite on covers and in lists: small, filled, yellow, at the top right of the cover. */
@Composable
fun FavStar(
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 18.dp,
) = com.swordfish.lemuroid.app.flint.ui.firelight.FireIcon(com.swordfish.lemuroid.app.flint.ui.firelight.FireIcons.star, LocalFire.current.star, modifier, size, stroke = 1.2f, filled = true, label = "Favorite")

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

/**
 * Hearth's Continue card (its systems page): the game's wide picture over the words "CONTINUE · SNES", its name in the
 * serif and when it was played. Without a wide picture or a background, only the words.
 */
@Composable
private fun ContinueCard(
    st: FlintState,
    g: Game,
    focusRequester: FocusRequester?,
    onFocus: (Game) -> Unit,
    modifier: Modifier,
) {
    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    val ctx = LocalContext.current
    Meta.artVersion
    val art = remember(g.fileUri, Meta.artVersion) { Meta.art(ctx, g) }
    val picture = remember(art) { listOfNotNull(art.wide, art.hero).map { java.io.File(it) }.firstOrNull { it.exists() } }
    // systemShortName reads string resources, so it runs here, not inside remember
    val meta = remember(g.systemId) { MetaSystemID.values().firstOrNull { m -> m.systemIDs.any { it.dbname == g.systemId } } }
    val system = meta?.let { systemShortName(it) }
    val caps = if (system != null) "Continue \u00B7 $system" else "Continue"
    // the corners of the covers beside it (14), as one item of their grid
    val shape = RoundedCornerShape(14.dp)
    FocusBox(
        { st.games.onGamePlay(g) },
        modifier,
        shape,
        focusRequester = focusRequester,
        onFocus = { onFocus(g) },
        onLongClick = { st.dialog = Dlg.Options(g) },
        kind = FireFocusKind.Grow,
        plain = true,
    ) {
        val on = LocalItemFocused.current
        androidx.compose.foundation.layout.BoxWithConstraints(
            Modifier.fillMaxSize().fireFocus(on, FireFocusKind.Grow, 14.dp, f, anim).clip(shape)
                .fireFocusFill(on, f, shape, anim, Modifier.fireGlass(f, shape)),
        ) {
            // the picture as wide as the card, as high as the words below it leave room for
            // as Hearth's WidePicture: the wide picture or the background; else the cover, sharp in the middle over a blurred copy
            // of itself; with none of them, only the words
            val cover = g.displayCoverUrl()
            val pictureH = if (picture == null && cover == null) 0.dp else minOf(maxWidth / (460f / 215f), maxHeight - 72.dp).coerceAtLeast(0.dp)
            Column(Modifier.fillMaxSize()) {
                if (picture != null) {
                    AsyncImage(picture, null, Modifier.fillMaxWidth().height(pictureH), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                } else if (cover != null) {
                    Box(Modifier.fillMaxWidth().height(pictureH).clipToBounds()) {
                        BlurredCover(cover, Modifier.matchParentSize())
                        Box(Modifier.fillMaxHeight().aspectRatio(coverRatioOf(g)).align(Alignment.Center)) { CoverArt(g, 15) }
                    }
                }
                Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp), verticalArrangement = Arrangement.Center) {
                    androidx.compose.foundation.text.BasicText(caps.uppercase(), style = com.swordfish.lemuroid.app.flint.ui.firelight.fireCaps(fireInk(on, f.onFocusAccent, f.accentText, anim)), maxLines = 1)
                    androidx.compose.foundation.text.BasicText(g.displayName(), Modifier.padding(vertical = 2.dp), style = fireTitle(if (pictureH == 0.dp) FireType.TILE_NAME else 20.sp, fireInk(on, f.onFocus, f.text, anim)), maxLines = if (pictureH == 0.dp) 2 else 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    androidx.compose.foundation.text.BasicText(playedLine(ctx, g), style = fireText(FireType.SMALL, fireInk(on, f.onFocusSub, f.sub, anim)), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }
            if (g.isFavorite && pictureH > 0.dp) FavStar(Modifier.align(Alignment.TopEnd).padding(8.dp))
        }
    }
}

/** The star at the top right and "Last played" at the bottom left, 8 from the edges, on every cover. [named]: the name lies over the cover there, so the sign goes. */
@Composable
internal fun androidx.compose.foundation.layout.BoxScope.CoverMarks(
    g: Game,
    lastId: Int?,
    named: Boolean = false,
) {
    if (g.id == lastId && !named) LastPlayedChip(Modifier.align(Alignment.BottomStart).padding(8.dp))
    if (g.isFavorite) FavStar(Modifier.align(Alignment.TopEnd).padding(8.dp))
}

/** Side by side covers stand 24 apart, 16 on a phone held upright and on a square screen; below each other always 24. */
@Composable
internal fun coverGap(): Dp = LocalScreenSize.current.let { if (upright() || it.width < it.height * 1.2f) 16.dp else FireSpec.GAP }

/** The library's columns; three covers in a row below 700 units, so names don't break in the middle of a word. */
@Composable
internal fun coverColumns(): GridCells =
    if (LocalScreenSize.current.width < 700.dp) GridCells.Fixed(3) else GridCells.Adaptive(gridColumn(LocalCoverRatio.current, LocalCompact.current))

@Composable
private fun GameGrid(
    st: FlintState,
    allGames: List<Game>,
    tabKey: String,
    continueList: List<Game>,
    /** The game played last: its cover has the sign. */
    lastId: Int?,
    jump: JumpState,
    onFocus: (Game) -> Unit,
) {
    val ctx = LocalContext.current
    val compact = LocalCompact.current
    // the game on the Continue card is only there, not once more among the covers
    val games = remember(allGames, continueList) { continueList.firstOrNull()?.let { c -> allGames.filter { it.id != c.id } } ?: allGames }
    val state = rememberLazyGridState()
    val first = rememberAutoFocus(tabKey + allGames.size.coerceAtMost(1))
    var focusedId by remember { mutableStateOf<Int?>(null) }
    val requesters = remember(tabKey) { HashMap<Int, FocusRequester>() }
    val titles = remember(ThemeVersion.value) { FlintPrefs.coverTitles(ctx) }
    val header = if (continueList.isNotEmpty()) 1 else 0
    LaunchedEffect(tabKey) { state.scrollToItem(0) }
    LaunchedEffect(jump.target) {
        val t = jump.target ?: return@LaunchedEffect
        val g = allGames.getOrNull(t) ?: return@LaunchedEffect
        // the letters count every game of the tab; the one on the Continue card is that card
        val at = games.indexOfFirst { it.id == g.id }
        state.scrollToItem(if (at < 0) 0 else at + header)
        delay(60)
        runCatching { (if (at < 0) first else requesters[g.id])?.requestFocus() }
        jump.target = null
    }
    LaunchedEffect(jump.to) {
        val id = jump.to ?: return@LaunchedEffect
        val at = games.indexOfFirst { it.id == id }
        state.scrollToItem(if (at < 0) 0 else at + header)
        delay(60)
        com.swordfish.lemuroid.app.flint.Sounds.quiet()
        runCatching { (if (at < 0) first else requesters[id])?.requestFocus() }
        jump.to = null
    }
    val select: (Game) -> Unit = { g ->
        focusedId = g.id
        onFocus(g)
    }
    val tap = rememberTapToPlay(st, focusedId, select)
    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    LazyVerticalGrid(
        columns = coverColumns(),
        state = state,
        modifier = Modifier.fillMaxSize().fireBarFade(),
        contentPadding = PaddingValues(horizontal = sidePad(), vertical = FireSpec.EDGE),
        horizontalArrangement = Arrangement.spacedBy(coverGap()),
        verticalArrangement = Arrangement.spacedBy(FireSpec.GAP),
    ) {
        // as on Hearth's systems page: the Continue card is one item of the grid, two covers wide and one cover high
        if (header == 1) {
            item(span = { GridItemSpan(minOf(2, maxLineSpan)) }, key = "continue") {
                val ratio = LocalCoverRatio.current
                val gap = coverGap()
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val coverH = (maxWidth - gap) / 2 / ratio
                    // the first game of the grid: the tour points at it
                    ContinueCard(st, continueList.first(), first, select, Modifier.fillMaxWidth().height(coverH).tourTarget("game"))
                }
            }
        }
        itemsIndexed(games, key = { _, g -> g.id }) { i, g ->
            val fr = requesters.getOrPut(g.id) { if (i == 0 && header == 0) first else FocusRequester() }
            FocusBox(
                { tap(g) },
                // beside the Continue card: the tour points at this one where the wide card leaves no room for its own
                Modifier.fillMaxWidth().then(if (i == 0) Modifier.tourTarget(if (header == 0) "game" else "game beside") else Modifier),
                RoundedCornerShape(14.dp),
                elevate = false,
                focusRequester = fr,
                onFocus = { select(g) },
                onLongClick = { st.dialog = Dlg.Options(g) },
                kind = FireFocusKind.Grow,
                plain = true,
            ) {
                val on = LocalItemFocused.current
                // the star is part of the cover: drawn with it, it never shows before its tile
                val named = titles == 1 || (titles == 0 && focusedId == g.id)
                FireCover(
                    g.displayName(), f, on, Modifier.fillMaxWidth().aspectRatio(LocalCoverRatio.current),
                    showTitle = named, animate = anim,
                    art = {
                        CoverArt(g, 34, uniform = tabKey == "fav" || tabKey == "recent" || tabKey.startsWith("col:"))
                        CoverMarks(g, lastId, named)
                    },
                )
            }
        }
    }
}

@Composable
private fun GameList(
    st: FlintState,
    games: List<Game>,
    tabKey: String,
    lastId: Int?,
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
    LaunchedEffect(jump.to) {
        val id = jump.to ?: return@LaunchedEffect
        state.scrollToItem(games.indexOfFirst { it.id == id }.coerceAtLeast(0))
        delay(60)
        com.swordfish.lemuroid.app.flint.Sounds.quiet()
        runCatching { requesters[id]?.requestFocus() }
        jump.to = null
    }
    val select: (Game) -> Unit = { g ->
        current = g
        onFocus(g)
    }
    val tap = rememberTapToPlay(st, current?.id, select)
    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    // Hearth's list: plain rows in one panel, the names in the serif, the details only on the focused row; the cover of that
    // game at the right with when it was played. Starting fresh stays in the game's sheet and the question about resuming.
    Row(Modifier.fillMaxSize().padding(start = sidePad(), end = sidePad(), top = 6.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        val panel = RoundedCornerShape(FireSpec.TILE_RADIUS)
        LazyColumn(
            Modifier.weight(1f).fillMaxHeight().fireGlass(f, panel).clip(panel).fireListFade(state),
            state = state,
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            itemsIndexed(games, key = { _, g -> g.id }) { i, g ->
                // only the first row has the one that is asked for when the tab opens
                val fr = if (i == 0) first.also { requesters[g.id] = it } else requesters[g.id]?.takeIf { it !== first } ?: FocusRequester().also { requesters[g.id] = it }
                val tall = current?.id == g.id && !compact
                val details =
                    if (tall) {
                        val d = remember(g.fileUri, st.detailsVersion) { Meta.details(ctx, g) }
                        listOfNotNull(d?.year(), d?.genre?.substringBefore(','), d?.developer ?: g.developer, d?.publisher)
                    } else {
                        emptyList()
                    }
                FocusBox(
                    { tap(g) },
                    (if (i == 0) Modifier.tourTarget("game") else Modifier).fillMaxWidth().heightIn(min = 46.dp),
                    focusRequester = fr,
                    onFocus = { select(g) },
                    onLongClick = { st.dialog = Dlg.Options(g) },
                ) {
                    val q = LocalPal.current
                    Row(
                        Modifier.padding(horizontal = if (compact) 12.dp else 18.dp, vertical = if (tall && details.isNotEmpty()) 12.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (compact) {
                            Cover(g, Modifier.height(40.dp), letterSize = 12, radius = 6.dp)
                            Spacer(Modifier.width(4.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            // as Hearth's list: a favorite's star before the name, only the focused row's name in the
                            // serif (21), the others plain 17
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (g.isFavorite) {
                                    FavStar(size = 15.dp)
                                    Spacer(Modifier.width(8.dp))
                                }
                                androidx.compose.foundation.text.BasicText(
                                    g.displayName(),
                                    Modifier.weight(1f, fill = false).fireLongName(LocalItemFocused.current, anim),
                                    style = if (tall) fireTitle(FireType.LIST_NAME_FOCUSED, q.text) else fireText(FireType.LIST_NAME, q.text),
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                            }
                            if (details.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    details.forEach { Label(it, size = FireType.SMALL, color = q.sub) }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (!compact) {
            val g = current ?: games.firstOrNull()
            if (g != null) {
                // the LibraryList board: the cover as high as the panel beside it leaves room for, less the line under it and some
                // air below that, so the line always stays fully visible (measured, not worked out from the screen's height)
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxHeight()) {
                val room = (maxHeight - 14.dp - 20.dp - 32.dp).coerceAtLeast(0.dp)
                // as Hearth's list: each cover keeps its own system's shape, also in Favorites and Recent
                val r = coverRatioOf(g)
                val coverW = minOf(room * r, 240.dp)
                Column(Modifier.width(coverW), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box {
                        Cover(g, Modifier.width(coverW), letterSize = 30, radius = 18.dp)
                        CoverMarks(g, lastId)
                    }
                    val last = g.lastPlayedAt
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FireEmberDot(last != null, f)
                        val time = playTime(FlintPrefs.playMinutes(ctx, g.id))
                        androidx.compose.foundation.text.BasicText(
                            if (last == null) "Not played yet" else if (time != null) "$time played" else "Last played",
                            Modifier.padding(start = 8.dp).weight(1f),
                            style = fireText(FireType.SMALL, f.sub),
                            maxLines = 1,
                        )
                        if (last != null) androidx.compose.foundation.text.BasicText(agoText(last), style = fireText(FireType.SMALL, f.sub), maxLines = 1)
                    }
                }
                }
            }
        }
    }
}

/** The first scan: what Cauldron has found so far, system by system. */
@Composable
private fun Scanning(st: FlintState) {
    val p = LocalPal.current
    val counts by remember { st.db.gameDao().selectSystemsWithCount() }.collectAsState(initial = emptyList(), context = kotlinx.coroutines.Dispatchers.Main.immediate)
    val found = counts.filter { it.count > 0 }
    Row(Modifier.fillMaxSize().padding(horizontal = 40.dp), horizontalArrangement = Arrangement.spacedBy(56.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(320.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FireDimMark(FireApp.Cauldron, LocalFire.current)
            androidx.compose.foundation.text.BasicText("Looking for games", style = fireTitle(FireType.STATE_TITLE, p.text), maxLines = 1)
            SubLabel("Cauldron reads your games folder. Covers come in afterwards, so you can start playing now.", size = FireType.BODY, maxLines = 3)
            FireLoadingLine(LocalFire.current, animate = LocalFireAnimate.current)
            SubLabel(found.sumOf { it.count }.toString() + " games found", size = FireType.SMALL)
        }
        // the list of systems only where both columns fit beside each other
        if (found.isNotEmpty() && LocalScreenSize.current.width >= 800.dp) {
            Column(
                Modifier.width(320.dp).clip(RoundedCornerShape(FireSpec.TILE_RADIUS)).fireGlass(LocalFire.current, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                found.take(9).forEach { c ->
                    val name = GameSystem.all().firstOrNull { it.id.dbname == c.systemId }?.let { stringResource(it.titleResId) } ?: c.systemId
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FireEmberDot(true, LocalFire.current)
                        Spacer(Modifier.width(12.dp))
                        Label(name, Modifier.weight(1f), FireType.HINT)
                        Label(c.count.toString() + " games", size = FireType.HINT, color = p.sub)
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
    val f = LocalFire.current
    val folder = FolderActions.currentFolder(st)
    // without a folder: choose one, or take Hearth's; with one: look again, or choose another
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        // the dimmed logo only where the text and the buttons leave room for it
        val roomy = maxHeight > 300.dp
        FireStateScreen(
            // Cauldron's systems come by themselves with their games, so an empty library has no games at all
            if (scanning) "Looking for games" else "No games yet",
            if (folder == null) {
                "Choose the folder that holds your games."
            } else {
                "Copy your games into " + (if (folder.contains("/")) "…/$folder" else folder) + ", one folder per system, then press Look for new games. Each system shows up as soon as it has a game."
            },
            f,
            mark = { if (roomy) FireDimMark(FireApp.Cauldron, f) },
        ) {
            // two buttons, never three: below each other where one row is too narrow
            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (folder == null) {
                    HButton({ FolderActions.chooseFolder(st) }, label = "Choose a folder", kind = BtnKind.Page, size = 44.dp, focusRequester = first)
                    HButton({ FolderActions.useHearthFolders(st) }, mark = com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Hearth, label = "Use Hearth's folders", size = 44.dp)
                } else {
                    HButton({ FolderActions.rescan(st) }, label = "Look for new games", kind = BtnKind.Page, size = 44.dp, focusRequester = first)
                    HButton({ FolderActions.chooseFolder(st) }, label = "Choose another folder", size = 44.dp)
                }
            }
        }
    }
}

/** Units wide from which the library bar also shows the L2/R2 "Jump to a letter" hint (Cauldron only, not in [ScaleSpec]). */
private const val LETTER_HINT_FROM = 760f
