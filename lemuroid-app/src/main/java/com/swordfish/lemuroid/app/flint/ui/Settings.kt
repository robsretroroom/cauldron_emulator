package com.swordfish.lemuroid.app.flint.ui

import com.swordfish.lemuroid.app.flint.ui.firelight.fireSearchOrder
import com.swordfish.lemuroid.app.flint.ui.firelight.FireType
import android.content.Intent
import android.view.InputDevice
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.HearthLink
import com.swordfish.lemuroid.app.flint.Meta
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.mobile.feature.input.GamePadBindingActivity
import com.swordfish.lemuroid.app.mobile.feature.input.GamePadShortcutBindingActivity
import com.swordfish.lemuroid.app.shared.input.InputBindingUpdater
import com.swordfish.lemuroid.app.shared.input.InputDeviceManager
import com.swordfish.lemuroid.app.shared.input.InputKey
import com.swordfish.lemuroid.app.shared.input.lemuroiddevice.getLemuroidInputDevice
import com.swordfish.lemuroid.app.shared.input.ShortcutBindingUpdater
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireTheme
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSettingWords
import com.swordfish.lemuroid.app.flint.ui.firelight.fireBarFade
import com.swordfish.lemuroid.app.flint.ui.firelight.fireGlass
import com.swordfish.lemuroid.app.flint.ui.firelight.fireListFade
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalItemFocused
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Settings pages. HOME shows the eight cards of the Settings board; each card opens a page, L1 and R1 go from page to page,
 * B goes back to the cards. CONTROLLERS, IMPORT and SEARCH are pages inside a page.
 */
object SettingsPage {
    const val HOME = -1
    const val LIBRARY = 0
    const val HEARTH = 1
    const val LOOK = 2
    const val PLAYING = 3
    const val CONTROLS = 4
    const val SYSTEM = 5
    const val SEARCH = 6
    const val CONTROLLERS = 7

    /** Merged into Playing (Picture and Speed); kept so an older link still lands there. */
    const val ADVANCED = 8
    const val IMPORT = 9
    const val ARTWORK = 10
    const val CORES = 11
}

/** One card of the Settings board: its page, icon and words; [mark] an app's own logo in place of the icon (kit 19). */
private class SetCard(val page: Int, val icon: List<String>, val title: String, val sub: String, val mark: com.swordfish.lemuroid.app.flint.ui.firelight.FireApp? = null)

/** The eight cards and pages in the board's order: Cauldron's five, then the three every app shares. */
private val setCards =
    listOf(
        SetCard(SettingsPage.LIBRARY, com.swordfish.lemuroid.app.flint.ui.firelight.FireIcons.folder, "Library", "Games folder, hidden games"),
        SetCard(SettingsPage.ARTWORK, com.swordfish.lemuroid.app.flint.ui.firelight.FireIcons.image, "Artwork", "Covers, details, keys"),
        SetCard(SettingsPage.PLAYING, com.swordfish.lemuroid.app.flint.ui.firelight.FireIcons.play, "Playing", "Saves, shader, speed"),
        SetCard(SettingsPage.CORES, com.swordfish.lemuroid.app.flint.ui.firelight.FireIcons.chip, "Cores and BIOS", "A core per system, BIOS files"),
        // Hearth's real logo, dark on focus (the board "Hearth's real logo on a card, a row and a button")
        SetCard(SettingsPage.HEARTH, emptyList(), "Hearth", "Folders, favorites, keys", mark = com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Hearth),
        SetCard(SettingsPage.LOOK, com.swordfish.lemuroid.app.flint.ui.firelight.FireIcons.theme, "Look and sound", "Theme, accent, sounds"),
        SetCard(SettingsPage.CONTROLS, com.swordfish.lemuroid.app.flint.ui.firelight.FireIcons.pad, "Controls", "Buttons and controllers"),
        SetCard(SettingsPage.SYSTEM, com.swordfish.lemuroid.app.flint.ui.firelight.FireIcons.system, "System", "Backup, updates, licences"),
    )

/** Bumped after every change. Each page reads it at its top, so every value on the page is read again at once. */
object SettingsVersion {
    var value by mutableIntStateOf(0)
}

private fun changed() {
    SettingsVersion.value++
}

@Composable
fun SettingsScreen(
    st: FlintState,
    page: Int,
) {
    // the page that was open last, however it was opened: its card has the focus on the first page, and L1 and R1 open it from there. A
    // page inside a page counts as the one it belongs to
    val card = if (page == SettingsPage.CONTROLLERS) SettingsPage.CONTROLS else if (page == SettingsPage.IMPORT) SettingsPage.HEARTH else page
    SideEffect { if (setCards.any { it.page == card }) st.lastSettingsPage = card }
    when (page) {
        SettingsPage.LIBRARY -> LibraryPage(st)
        SettingsPage.ARTWORK -> ArtworkPage(st)
        SettingsPage.PLAYING, SettingsPage.ADVANCED -> PlayingPage(st)
        SettingsPage.CORES -> CoresPage(st)
        SettingsPage.HEARTH -> HearthPage(st)
        SettingsPage.LOOK -> LookPage(st)
        SettingsPage.CONTROLS -> ControlsPage(st)
        SettingsPage.SYSTEM -> SystemPage(st)
        SettingsPage.SEARCH -> SettingsSearch(st)
        SettingsPage.CONTROLLERS -> ControllersPage(st)
        SettingsPage.IMPORT -> ImportHearthPage(st)
        else -> SettingsHome(st)
    }
}

// ----------------------------------------------------------------------------------------------------------- home

@Composable
private fun SettingsHome(st: FlintState) {
    SettingsVersion.value
    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    // the card of the page that was open last has the focus; after a new start the first one
    val last = remember { setCards.indexOfFirst { it.page == st.lastSettingsPage }.coerceAtLeast(0) }
    val first = rememberAutoFocus()
    PadEffect(enabled = st.dialog == null) {
        when (it) {
            com.swordfish.lemuroid.app.flint.Pad.Y -> st.open(Screen.Settings(SettingsPage.SEARCH))
            // from the cards L1 and R1 open the page that was open last, as Hearth
            com.swordfish.lemuroid.app.flint.Pad.L1, com.swordfish.lemuroid.app.flint.Pad.R1 -> {
                com.swordfish.lemuroid.app.flint.Sounds.tab()
                st.open(Screen.Settings(st.lastSettingsPage ?: setCards.first().page))
            }
            else -> {}
        }
    }
    // the kit's first page of Settings (kit 23), as Hearth's: the back button (a focus stop) and "Settings" in the header,
    // the clock and battery at the right, every card in one scrolling grid (Cauldron's five, then the three every app has)
    val back = LocalBack.current
    val own = setCards.size - com.swordfish.lemuroid.app.flint.ui.firelight.FireSettingsBottomRow.size
    val specs =
        setCards.map { c ->
            val badge = if (c.page == SettingsPage.SYSTEM && st.update?.let { com.swordfish.lemuroid.app.flint.Updates.isNewer(it.version, com.swordfish.lemuroid.BuildConfig.VERSION_NAME) } == true) "Update" else null
            com.swordfish.lemuroid.app.flint.ui.firelight.FireCardSpec(c.icon, c.title, c.sub, badge, mark = c.mark)
        }
    var focused by remember { mutableIntStateOf(-1) }
    var backFocused by remember { mutableStateOf(false) }
    fun open(i: Int) {
        st.open(Screen.Settings(setCards[i].page))
    }
    val cardMods = setCards.indices.map { i -> focusStop({ open(i) }, { if (it) focused = i else if (focused == i) focused = -1 }, if (i == last) first else null) }
    val backMod =
        if (back == null) {
            Modifier
        } else {
            // shut for a moment while a page is swapped, so the focus never stops on it on the way (see FocusPark); before the
            // focus stop, as it only counts for what comes after it
            Modifier.focusProperties { canFocus = !FocusPark.headerShut }
                .then(focusStop(back, { backFocused = it }, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back))
        }
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        if (upright()) StatusStrip()
        com.swordfish.lemuroid.app.flint.ui.firelight.FireSettingsHome(
            com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Cauldron,
            "Cauldron",
            specs.take(own),
            f,
            focused,
            Modifier.weight(1f),
            animate = anim,
            headerRight = { if (!upright()) StatusBar() },
            // the kit's bar has no sign for running work: Cauldron's stands below ([KitBar])
            bar = !showHints(),
            hints = emptyList(),
            cardModifier = { cardMods[it] },
            onCard = { i -> com.swordfish.lemuroid.app.flint.Sounds.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select) { open(i) } },
            onBack = back?.let { b -> { com.swordfish.lemuroid.app.flint.Sounds.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back) { b() } } },
            backFocused = backFocused,
            backModifier = backMod,
            shared = specs.drop(own),
            // without hints there is no "Y Search" to tap: a round button at the right of the bar
            barLeft = {
                if (!showHints()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        com.swordfish.lemuroid.app.flint.ui.firelight.FireIconButton(com.swordfish.lemuroid.app.flint.ui.firelight.FireIcons.search, "Search", f, focused = false, animate = anim) {
                            com.swordfish.lemuroid.app.flint.Sounds.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select) { st.open(Screen.Settings(SettingsPage.SEARCH)) }
                        }
                    }
                }
            },
        )
        if (showHints()) KitBar(kitHints(listOf("A" to "Open", "Y" to "Search", "B" to "Back", "L1/R1" to "Page")))
    }
        // in the corner that the round button leaves free
        WorkPill()
    }
}

/**
 * One of the eight pages, as the Settings board and Hearth's settings: the page's name in the serif with "Settings" beside it,
 * the pages as tabs on their own row (L1 and R1, or a finger, switch them), the rows in a glass panel with groups in small
 * capitals, and "About this setting" at the right: what the focused row does, in full.
 */
@Composable
private fun TabPage(
    st: FlintState,
    page: Int,
    /** What else the bar shows after A, while it does something. */
    more: List<Pair<String, String>> = emptyList(),
    content: @Composable () -> Unit,
) {
    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    val at = setCards.indexOfFirst { it.page == page }.coerceAtLeast(0)
    val card = setCards[at]
    fun go(d: Int) {
        com.swordfish.lemuroid.app.flint.Sounds.tab()
        FocusPark.park()
        st.replaceTop(Screen.Settings(setCards[(at + d + setCards.size) % setCards.size].page))
    }
    PadEffect(enabled = st.dialog == null) {
        when (it) {
            com.swordfish.lemuroid.app.flint.Pad.L1 -> go(-1)
            com.swordfish.lemuroid.app.flint.Pad.R1 -> go(1)
            else -> {}
        }
    }
    var aboutTitle by remember(page) { mutableStateOf(card.title) }
    var aboutText by remember(page) { mutableStateOf(card.sub) }
    val sink = remember(page) { AboutSink({ null }) { t, d -> aboutTitle = t; aboutText = d.ifBlank { card.sub } } }
    val wide = LocalScreenSize.current.width >= 700.dp
    // the kit's page (kit 23), as Hearth's: the back button (a focus stop), the page's name with "Settings" beside it, the
    // clock and battery; Cauldron's own pages as tabs, a line, then the three every app has; the rows in a glass panel
    // that fades at its ends, and "About this setting" at the right
    val back = LocalBack.current
    var backFocused by remember { mutableStateOf(false) }
    val backMod =
        if (back == null) {
            Modifier
        } else {
            Modifier.focusProperties { canFocus = !FocusPark.headerShut }
                .then(focusStop(back, { backFocused = it }, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back))
        }
    val own = setCards.size - com.swordfish.lemuroid.app.flint.ui.firelight.FireSettingsBottomRow.size
    val tabs = com.swordfish.lemuroid.app.flint.ui.firelight.fireSettingsTabs(setCards.take(own).map { com.swordfish.lemuroid.app.flint.ui.firelight.FireCardSpec(it.icon, it.title, it.sub) })
    val list = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        if (upright()) StatusStrip()
        com.swordfish.lemuroid.app.flint.ui.firelight.FireSettingsPage(
            com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Cauldron,
            "Cauldron",
            card.title,
            tabs,
            com.swordfish.lemuroid.app.flint.ui.firelight.fireSettingsTabIndex(at, own),
            f,
            Modifier.weight(1f),
            side = sidePad(),
            animate = anim,
            headerRight = { if (!upright()) StatusBar() },
            keys = showHints(),
            // without hints there is no bar at all: the page gets its room. With them Cauldron's stands below ([KitBar]), which has the sign for running work
            bar = false,
            hints = emptyList(),
            tabModifier = { t ->
                // the line between the groups is an entry of its own: it takes no taps
                val i = if (t < own) t else t - 1
                if (t == own) {
                    Modifier
                } else {
                    Modifier.clickable(interactionSource = androidx.compose.foundation.interaction.MutableInteractionSource(), indication = null) {
                        if (i != at) {
                            com.swordfish.lemuroid.app.flint.Sounds.tab()
                            FocusPark.park()
                            st.replaceTop(Screen.Settings(setCards[i].page))
                        }
                    }
                }
            },
            onBack = back?.let { b -> { com.swordfish.lemuroid.app.flint.Sounds.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back) { b() } } },
            backFocused = backFocused,
            backModifier = backMod,
            listState = list,
            onL1 = { go(-1) },
            onR1 = { go(1) },
            about =
                if (wide) {
                    {
                        // while one of the four themes has the focus: a small picture of Cauldron in it
                        val ctx = LocalContext.current
                        val theme = if (page == SettingsPage.LOOK && !hearthSetsTheme(ctx)) FireTheme.entries.firstOrNull { it.word == aboutTitle } else null
                        if (theme != null) {
                            com.swordfish.lemuroid.app.flint.ui.firelight.FireThemePanel(
                                com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Cauldron,
                                theme,
                                accentColors[FlintPrefs.accent(ctx).coerceIn(0, accentColors.size - 1)],
                                f,
                            )
                        } else {
                            com.swordfish.lemuroid.app.flint.ui.firelight.FireAboutPanel(aboutTitle, aboutText, f, Modifier.width(244.dp))
                        }
                    }
                } else {
                    null
                },
        ) {
            CompositionLocalProvider(LocalAbout provides if (wide) sink else null) {
                content()
                Spacer(Modifier.size(12.dp + pillRoom()))
            }
        }
        if (showHints()) KitBar(kitHints(whileItWorks(listOf("A" to "Select") + more + listOf("B" to "Back", "L1/R1" to "Page"))))
    }
        WorkPill()
    }
}

/** The three styles of the on-screen controls as tiles (the guide; one setting for all games). */
@Composable
internal fun ButtonStyleTiles(changed: () -> Unit) {
    readsSettings()
    val ctx = LocalContext.current
    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    val about = LocalAbout.current
    val chosen = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadStyle.of(FlintPrefs.padStyle(ctx))
    val subs = listOf("The default", "Dark letters", "Lines only")
    val abouts =
        listOf(
            "Glass: dark glass with cream letters. Hides little and stays readable on every game. The default. Your layouts stay as they are",
            "Hint keys: light keys with dark letters, as in the hint bar. The easiest to see; covers a little more of the game. Your layouts stay as they are",
            "Outlined: lines only, see-through. Covers the least, but is harder to see on bright games. Your layouts stay as they are",
        )
    if (about != null) abouts.forEach { AboutSink.watch?.invoke(about, "Touch controls style", it) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
        com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadStyle.values().forEachIndexed { i, st ->
            val own = remember { FocusRequester() }
            if (st == chosen) TakesRowFocus("Touch controls style", own)
            FocusBox(
                {
                    FlintPrefs.setPadStyle(ctx, st.key)
                    PadStyleVersion.value.intValue++
                    changed()
                },
                Modifier.weight(1f).height(132.dp),
                RoundedCornerShape(18.dp),
                kind = com.swordfish.lemuroid.app.flint.ui.firelight.FireFocusKind.Grow,
                plain = true,
                focusRequester = own,
                onFocus = {
                    RowFocus.last = "Touch controls style"
                    about?.onAbout("Touch controls style", abouts[i])
                },
            ) {
                com.swordfish.lemuroid.app.flint.ui.firelight.FireIconTile(
                    st.title,
                    f,
                    LocalItemFocused.current,
                    Modifier.fillMaxSize(),
                    sub = subs[i],
                    animate = anim,
                    picked = st == chosen,
                ) { ButtonStylePreview(st) }
            }
        }
    }
}

/** A strip of game (the picture keeps its own colours) with the D-pad, B and a pressed A in [style]. */
@Composable
private fun ButtonStylePreview(style: com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadStyle) {
    val f = LocalFire.current
    val look = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.cauldronPadLook(style, f)
    Box(Modifier.fillMaxSize()) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF2B4F8A), Color(0xFF6AA7D6))), size = size.copy(height = size.height * 0.72f))
            drawRect(Color(0xFF4FAE3C), topLeft = androidx.compose.ui.geometry.Offset(0f, size.height * 0.72f), size = size.copy(height = size.height * 0.05f))
            drawRect(Color(0xFF7A4A22), topLeft = androidx.compose.ui.geometry.Offset(0f, size.height * 0.77f), size = size.copy(height = size.height * 0.23f))
        }
        Box(Modifier.align(Alignment.CenterStart).padding(start = 10.dp)) {
            com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadCross(look, androidx.compose.ui.geometry.Offset.Zero, 52.dp)
        }
        Box(Modifier.align(Alignment.CenterEnd).padding(end = 34.dp, top = 22.dp)) {
            com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadKey(look, round = true, pressed = false, width = 22.dp, height = 22.dp, label = "B")
        }
        Box(Modifier.align(Alignment.CenterEnd).padding(end = 8.dp, bottom = 14.dp)) {
            com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadKey(look, round = true, pressed = true, width = 22.dp, height = 22.dp, label = "A")
        }
    }
}

/** A group's name above its rows, in small capitals (the kit's). */
@Composable
private fun Group(name: String) = GroupTitle(name)

/** A settings page: title, rows in a column that scrolls, and the hint bar. */
@Composable
private fun Page(
    st: FlintState,
    title: String,
    hints: List<Pair<String, String>> = listOf("A" to "Select", "B" to "Back"),
    content: @Composable () -> Unit,
) {
    Frame(title, hints, titleSub = "Settings") {
        Column(
            Modifier.fillMaxSize().panelScroll().padding(horizontal = sidePad(), vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            content()
            Spacer(Modifier.size(12.dp + pillRoom()))
        }
    }
}

// -------------------------------------------------------------------------------------------------------- library

@Composable
private fun LibraryPage(st: FlintState) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val first = rememberAutoFocus()
    val scanning by remember { com.swordfish.lemuroid.app.shared.library.PendingOperationsMonitor(ctx).isDirectoryScanInProgress() }.collectAsState(initial = false, context = kotlinx.coroutines.Dispatchers.Main.immediate)
    TabPage(st, SettingsPage.LIBRARY) {
        Group("View")
        val view = LibraryView.of(ctx)
        SettingRow("View", "How your games are shown", view.title, opens = true, focusRequester = first) { st.dialog = Dlg.View }
        // only Showcase has a page of its own for a game
        if (view == com.swordfish.lemuroid.app.flint.ui.firelight.FireView.Showcase) {
            ToggleRow("Open game page first", keyShown("A") + " opens the page, not the game", FlintPrefs.gamePageFirst(ctx)) {
                FlintPrefs.setGamePageFirst(ctx, it)
                changed()
            }
        }
        Group("Games")
        SettingRow("Games folder", "Cauldron looks through every folder inside it and finds each game's system by itself. One folder per system, like Hearth/Roms, works best", FolderActions.currentFolder(st) ?: "Not set", line = "Every folder inside it is searched") {
            FolderActions.chooseFolder(st) { changed() }
        }
        if (scanning) {
            SettingRow("Stop looking for games", "Cauldron is looking right now") { FolderActions.stopScan(st) }
        } else {
            SettingRow("Look for new games", "Finds new games in the games folder and forgets missing ones", line = "Finds new games and forgets missing ones") { FolderActions.rescan(st) }
        }
        val hidden = (FlintPrefs.hidden(ctx) + FlintPrefs.hearthHidden(ctx)).sorted()
        SettingRow(
            "Hidden games",
            if (hidden.isEmpty()) "Hide a game in its menu (" + keyShown("X") + " on a game)" else FlintPrefs.hidden(ctx).size.toString() + " hidden here, " + FlintPrefs.hearthHidden(ctx).size + " hidden in Hearth. Pick one to show it again",
            hidden.size.toString(),
            line = if (hidden.isEmpty()) null else FlintPrefs.hidden(ctx).size.toString() + " here, " + FlintPrefs.hearthHidden(ctx).size + " in Hearth",
            opens = hidden.isNotEmpty(),
        ) {
            if (hidden.isEmpty()) return@SettingRow
            st.dialog =
                Dlg.Pick("Show a game again", hidden, -1) { i ->
                    val n = hidden[i]
                    FlintPrefs.setHidden(ctx, FlintPrefs.hidden(ctx) - n)
                    FlintPrefs.setHearthHidden(ctx, FlintPrefs.hearthHidden(ctx) - n)
                    st.hiddenVersion++
                    changed()
                }
        }
    }
}

// -------------------------------------------------------------------------------------------------------- artwork

@Composable
private fun ArtworkPage(st: FlintState) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val first = rememberAutoFocus()
    TabPage(st, SettingsPage.ARTWORK) {
        Group("Artwork")
        ToggleRow(
            "Get artwork for new games",
            "Covers, wide covers, backgrounds and logos",
            FlintPrefs.autoScrape(ctx),
            first,
            more = "Pictures only: covers, wide covers, backgrounds and logos. Details have a switch of their own.",
        ) {
            FlintPrefs.setAutoScrape(ctx, it)
            changed()
        }
        if (st.scraping() && !st.gettingDetails) {
            SettingRow("Stop getting artwork", st.activity) { st.stopScrape() }
        } else {
            SettingRow("Get missing artwork", "For every game, now", "Start") { st.getMissingArtwork() }
        }
        val order = FlintPrefs.scraperOrder(ctx)
        SettingRow("Preferred source", "Asked first for covers", order.first(), opens = true) {
            st.dialog =
                Dlg.Pick("Preferred source", order, 0) { i ->
                    val picked = order[i]
                    FlintPrefs.setScraperOrder(ctx, listOf(picked) + order.filter { it != picked })
                    changed()
                }
        }
        ToggleRow("Try the other sources too", "When the first one finds nothing", FlintPrefs.scraperFallback(ctx)) {
            FlintPrefs.setScraperFallback(ctx, it)
            changed()
        }
        Group("Details")
        ToggleRow("Get details for new games", "Release date, genre, developer, publisher and description", FlintPrefs.autoDetails(ctx), line = "Release date, genre, description and more") {
            FlintPrefs.setAutoDetails(ctx, it)
            changed()
        }
        if (st.scraping() && st.gettingDetails) {
            SettingRow("Stop getting details", st.activity) { st.stopScrape() }
        } else {
            SettingRow("Get missing details", "For every game, now", "Start") { st.getMissingDetails() }
        }
        SettingRow(
            "Sources for details",
            "TheGamesDB, then IGDB, then ScreenScraper",
            Meta.detailSources(ctx).size.toString() + " of 3 ready",
            line = if (onThreeTwo()) "Asked one after the other" else "TheGamesDB, then IGDB, then ScreenScraper",
            more = "TheGamesDB, then IGDB, then ScreenScraper. Only the ones with a key are asked.",
            modifier = Modifier.onlyRead(),
            sound = null,
        ) {}
        Group("Again")
        SettingRow("Replace artwork and details", "You choose what, and for which platforms", opens = true) { st.dialog = Dlg.Replace() }
        Group("Accounts and keys")
        // one row, as Hearth's: its window has a row for each part of each key
        val keys = keyRows(ctx)
        val set = keys.count { it.lit }
        SettingRow(
            KEYS, "For SteamGridDB, TheGamesDB, IGDB and ScreenScraper", "$set of ${keys.size} set", lit = set > 0, opens = true,
            line = if (onThreeTwo()) "For artwork and details" else "For SteamGridDB, TheGamesDB, IGDB and ScreenScraper",
            more = "For SteamGridDB, TheGamesDB, IGDB and ScreenScraper. They stay on this device, and out of backups unless you allow it.",
        ) { st.dialog = Dlg.Keys() }
    }
}

@Composable
private fun ImportHearthPage(st: FlintState) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val first = rememberAutoFocus(st.hearthFolders)
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (com.swordfish.lemuroid.app.flint.SuiteFolder.connected(ctx)) st.loadHearthFolders()
    }
    Page(st, "Import from Hearth", listOf("A" to "Choose", "B" to "Back")) {
        val f = st.hearthFolders
        if (!com.swordfish.lemuroid.app.flint.SuiteFolder.connected(ctx)) {
            SubLabel("Cauldron reads Hearth's newest backup in the Hearth folder. Android asks once to open that folder.", Modifier.padding(4.dp), FireType.BODY, 3)
            SettingRow("Connect Hearth", "Opens the picker at the Hearth folder. Tap Use this folder, then Allow", mark = com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Hearth, focusRequester = first) {
                st.connectHearth {
                    st.loadHearthFolders()
                    changed()
                }
            }
        } else if (f == null) {
            SubLabel("Reading Hearth's backup…", Modifier.padding(4.dp), FireType.BODY)
            SettingRow("Read again", "In Hearth: Settings, Back up now, so there is a backup", icon = null, focusRequester = first) { st.loadHearthFolders() }
        } else {
            val root = f.romRoot
            SettingRow(
                "Use Hearth's games folder",
                if (root.isBlank()) "Hearth has no games folder set" else root.replace("/storage/emulated/0", "Internal storage") + ". Tap Use this folder, then Allow",
                mark = com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Hearth,
                focusRequester = first,
            ) {
                val id = HearthLink.documentIdOf(root) ?: FolderActions.hearthRomsDocId()
                FolderActions.useFolderAt(st, id) {
                    st.say("Using Hearth's games folder", ok = true)
                    changed()
                }
            }
            if (st.importHearthKeysAvailable()) {
                SettingRow("Take over Hearth's keys", "ScreenScraper, SteamGridDB, TheGamesDB and IGDB, as far as the backup has them", icon = null) {
                    st.importHearthBackupFromFolder()
                    changed()
                }
            }
            GroupTitle("Systems in Hearth")
            f.systems.forEach { s ->
                val inside = root.isNotBlank() && s.folder.startsWith(root.trimEnd('/'))
                SettingRow(
                    s.name,
                    s.folder.replace("/storage/emulated/0", "Internal storage").ifBlank { "No folder" },
                    trailing = { Pill(if (inside) "Included" else "Outside the games folder", inside) },
                ) {
                    if (!inside) {
                        st.dialog =
                            Dlg.Info(
                                s.name + " is outside Hearth's games folder",
                                "Cauldron reads one games folder and every folder inside it. Move these games into " +
                                    (root.ifBlank { "Hearth/Roms" }) + "/" + s.id + " (or set this folder in Hearth) and look for new games.",
                            )
                    }
                }
            }
        }
    }
}

// --------------------------------------------------------------------------------------------------------- hearth

@Composable
private fun HearthPage(st: FlintState) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val first = rememberAutoFocus()
    val connected = com.swordfish.lemuroid.app.flint.SuiteFolder.connected(ctx)
    val suite = FlintPrefs.suiteFolder(ctx) != null
    TabPage(st, SettingsPage.HEARTH) {
        Group("Hearth")
        // what Cauldron takes over from Hearth: its look, its volume and the button that confirms
        MatchHearthRow(first) { changed() }
        HearthButtonsRow { changed() }
        // the one Hearth folder of the suite: favorites, hidden games, keys, backups and the save backups
        SettingRow(
            "Hearth folder",
            if (suite) {
                (com.swordfish.lemuroid.app.flint.SuiteFolder.shown(ctx) ?: "Hearth") + ". Favorites, hidden games, artwork keys, backups and save backups. " + keyShown("A") + " picks it again"
            } else {
                "Favorites, hidden games, artwork keys, backups and save backups. Android asks once to open it"
            },
            if (suite) "Connected" else "Connect",
            line = if (onThreeTwo()) "Favorites, keys and backups" else "Favorites, hidden games, keys and backups",
            mark = com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Hearth,
        ) {
            st.connectHearth { changed() }
        }
        ToggleRow("Share favorites and hidden games", "A star or a hidden game in Hearth shows here too, and the other way round", FlintPrefs.shareWithHearth(ctx), line = "A change in one app shows in the other") {
            FlintPrefs.setShareWithHearth(ctx, it)
            if (it && !connected) st.connectHearth { changed() } else if (it) st.applyHearth(announce = true)
            st.hiddenVersion++
            changed()
        }
        SettingRow("Use Hearth's games folder", "The same games in both apps. It also shows what Hearth knows about each system", line = "The same games in both apps", mark = com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Hearth) { st.open(Screen.Settings(SettingsPage.IMPORT)) }
        if (st.importHearthKeysAvailable()) {
            SettingRow("Take over Hearth's keys", "ScreenScraper, SteamGridDB, TheGamesDB and IGDB, as far as Hearth's backup has them", line = "As far as Hearth's backup has them") {
                st.importHearthBackupFromFolder()
                changed()
            }
        }
        SettingRow("Make Hearth's folder layout", "Hearth/Roms with one folder per system and Roms/bios, on the SD card or internal storage", line = "One folder per system, and one for BIOS files") {
            FolderActions.createHearthFolders(st) { changed() }
        }
        if (connected) {
            SettingRow("Read again", "After changing something in Hearth: in Hearth, Settings, Back up now, then read it again here", line = "After a change in Hearth and a backup there") {
                st.applyHearth(announce = true)
                changed()
            }
        }
    }
}

// ----------------------------------------------------------------------------------------------- look and sound

private const val ACCENT_ABOUT = "Tints the glow of the focused item, the embers and the main buttons. The whole look follows it."

/** "See-through menus", right below the theme: Hearth's value and locked while Hearth is matched and says it, else Cauldron's own switch. AMOLED stays solid, and the line says so. */
@Composable
private fun SeeThroughRow(
    st: FlintState,
    changed: () -> Unit,
) {
    readsSettings()
    val ctx = LocalContext.current
    val amoled = LocalFire.current.mode == com.swordfish.lemuroid.app.flint.ui.firelight.FireMode.Amoled
    val line = if (amoled) FireSettingWords.SEE_THROUGH_AMOLED else FireSettingWords.SEE_THROUGH_SUB
    val theirs = hearthSeeThrough(ctx)
    if (theirs != null) {
        SetInHearthRow(
            FireSettingWords.SEE_THROUGH,
            if (theirs) "On" else "Off",
            "Set in Hearth: Match Hearth is on, so Cauldron takes Hearth's choice. Turn Match Hearth off in Settings, Hearth, to choose here.",
            line = line,
            onTap = { st.say(HEARTH_SETS) },
        )
        return
    }
    ToggleRow(
        FireSettingWords.SEE_THROUGH,
        line,
        FlintPrefs.seeThrough(ctx),
        more = FireSettingWords.SEE_THROUGH_ABOUT,
    ) {
        FlintPrefs.setSeeThrough(ctx, it)
        changed()
    }
}

@Composable
private fun LookPage(st: FlintState) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val first = rememberAutoFocus()
    val follow = hearthSetsTheme(ctx)
    val locked: () -> Unit = { st.say(HEARTH_SETS) }
    val hearthRow = com.swordfish.lemuroid.app.flint.HearthTheme.last(ctx)
    TabPage(st, SettingsPage.LOOK) {
        Group("Theme")
        if (follow) {
            val mode = mapOf("light" to "Light", "dark" to "Dark", "amoled" to "AMOLED", "system" to "Follow system")[hearthRow?.mode.orEmpty()]
            SetInHearthRow("Theme", mode, "Set in Hearth: Match Hearth is on, so Cauldron takes Hearth's theme. Turn Match Hearth off in Settings, Hearth, to choose here.", onTap = locked, focusRequester = first)
            SeeThroughRow(st) { changed() }
            // the colours stay to be seen, locked; the heading says who sets them, so "About this setting" names Hearth's
            val about = LocalAbout.current
            val theirs = accentNamed(hearthRow?.accentName)
            val named = accentNames.getOrNull(theirs)?.let { ", $it" }.orEmpty()
            val why = "Set in Hearth: Match Hearth is on, so Cauldron takes Hearth's accent colour$named. Turn Match Hearth off in Settings, Hearth, to choose here."
            if (about != null) AboutSink.watch?.invoke(about, "Accent colour", why)
            AccentColours(
                theirs,
                Modifier.padding(horizontal = 12.dp),
                setInHearth = true,
                onTap = locked,
                onFocus = { about?.onAbout("Accent colour", why) },
            ) {}
        } else {
            // four rows as Hearth's, a lit ember on the one in use; saved by number, so the order here is only for the eye
            val now = FlintPrefs.theme(ctx)
            listOf(
                FlintPrefs.THEME_LIGHT to FireTheme.Light,
                FlintPrefs.THEME_DARK to FireTheme.Dark,
                FlintPrefs.THEME_AMOLED to FireTheme.Amoled,
                FlintPrefs.THEME_SYSTEM to FireTheme.System,
            ).forEachIndexed { i, (theme, words) ->
                SettingRow(words.word, words.sub, more = words.about, focusRequester = if (i == 0) first else null, ember = now == theme) {
                    FlintPrefs.setTheme(ctx, theme)
                    choseOwnTheme(ctx)
                    changed()
                }
            }
            SeeThroughRow(st) { changed() }
            // as Hearth's Look page: the colours on the page itself, a check on the one in use
            val about = LocalAbout.current
            if (about != null) AboutSink.watch?.invoke(about, "Accent colour", ACCENT_ABOUT)
            AccentColours(
                FlintPrefs.accent(ctx).coerceIn(0, accentNames.size - 1),
                Modifier.padding(horizontal = 12.dp),
                onFocus = { about?.onAbout("Accent colour", ACCENT_ABOUT) },
            ) {
                FlintPrefs.setAccent(ctx, it)
                choseOwnTheme(ctx)
                changed()
            }
        }
        Group("Library")
        if (LibraryView.of(ctx) == com.swordfish.lemuroid.app.flint.ui.firelight.FireView.Showcase) {
            fun said(b: Int) = if (b == 0) "Off" else b.toString()
            val hearths = FlintPrefs.hearthBlur(ctx)
            if (hearths != null) {
                SetInHearthRow("Background blur", said(hearths), "Set in Hearth: Match Hearth is on, so Cauldron takes Hearth's background blur. Turn Match Hearth off in Settings, Hearth, to choose here.", line = "Only behind the Showcase row", onTap = locked)
            } else {
                // the same 0 to 30 slider as Hearth's Background blur
                val blur = FlintPrefs.ownBlur(ctx).coerceIn(0, 30)
                SettingRow("Background blur", "Only behind the Showcase row; the game page stays sharp", said(blur), line = "Only behind the Showcase row", opens = true) {
                    st.dialog =
                        Dlg.Slider("Background blur", 0, 30, blur, "", onMove = { FlintPrefs.setShowcaseBlur(ctx, it) }, onCancel = { FlintPrefs.setShowcaseBlur(ctx, blur) }) {
                            FlintPrefs.setShowcaseBlur(ctx, it)
                            changed()
                        }
                }
            }
        }
        val shapes = FlintPrefs.coverRatios
        // as Hearth: each system has its own shape (on its page: hold its tab); Favorites and Recent mix systems and have one
        val favHearth = FlintPrefs.hearthCoverRatio(ctx, "favorites")
        if (favHearth != null) {
            SetInHearthRow("Favorites and Recent cover shape", favHearth, "Set in Hearth: Match Hearth is on, so Cauldron takes Hearth's cover shapes. Turn Match Hearth off in Settings, Hearth, to choose here.", line = "One shape for both lists", onTap = locked)
        } else {
            val fav = shapes.indexOf(FlintPrefs.ownFavCoverRatio(ctx)).coerceAtLeast(0)
            SettingRow("Favorites and Recent cover shape", "One shape for both lists. A system's own shape is on its page: hold its tab", shapes[fav], line = "One shape for both lists", opens = true) {
                st.dialog =
                    Dlg.Pick("Favorites and Recent cover shape", shapes, fav) {
                        FlintPrefs.setFavCoverRatio(ctx, shapes[it])
                        changed()
                    }
            }
        }
        SegRow("Titles on covers", "The game's name on its cover: on the selected cover, on all, or on none", listOf("Selected", "All", "None"), FlintPrefs.coverTitles(ctx), line = "The game's name on its cover") {
            FlintPrefs.setCoverTitles(ctx, it)
            ThemeVersion.value++
            changed()
        }
        Group("Sound and feel")
        ToggleRow(FireSettingWords.SOUNDS, FireSettingWords.SOUNDS_SUB, FlintPrefs.uiSounds(ctx), more = "Small ticks and pops when you move, select or go back") {
            FlintPrefs.setUiSounds(ctx, it)
            com.swordfish.lemuroid.app.flint.Sounds.reload(ctx)
            changed()
        }
        val snd = com.swordfish.lemuroid.app.flint.Sounds
        if (snd.hearthSetsVolume(ctx)) {
            // Hearth's "Sound volume" counts while Match Hearth is on and Hearth is installed, as its look does
            SetInHearthRow(FireSettingWords.VOLUME, snd.volumeNow(ctx).toString() + "%", "Set in Hearth: Match Hearth is on, so Cauldron's menu sounds are as loud as Hearth's. Turn Match Hearth off in Settings, Hearth, to choose here.", line = FireSettingWords.VOLUME_SUB, onTap = locked)
        } else {
            val now = FlintPrefs.soundVolume(ctx)
            SettingRow(FireSettingWords.VOLUME, FireSettingWords.VOLUME_SUB, "$now%", more = "How loud the menu sounds are next to your games and videos", opens = true) {
                st.dialog =
                    Dlg.Slider(
                        FireSettingWords.VOLUME, 0, 100, now, "%", step = 5,
                        onMove = { snd.tryVolume(it) },
                        onCancel = { snd.reload(ctx) },
                    ) { v ->
                        FlintPrefs.setSoundVolume(ctx, v)
                        snd.reload(ctx)
                        changed()
                    }
            }
        }
        // only in the menus: what shakes in a game stands under Controls
        ToggleRow(FireSettingWords.VIBRATION, FireSettingWords.VIBRATION_SUB_GAMES, FlintPrefs.vibration(ctx), more = "A short tick when the focus moves, in the menus and not in games. Rumble in games is under Controls.") {
            FlintPrefs.setVibration(ctx, it)
            com.swordfish.lemuroid.app.flint.Sounds.reload(ctx)
            changed()
        }
        ToggleRow(FireSettingWords.ANIMATIONS, FireSettingWords.ANIMATIONS_SUB, FlintPrefs.animations(ctx), more = "Off: instant changes, no splash and no setup animation") {
            FlintPrefs.setAnimations(ctx, it)
            changed()
        }
    }
}

// -------------------------------------------------------------------------------------------------------- playing

@Composable
private fun PlayingPage(st: FlintState) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val first = rememberAutoFocus()
    @Composable
    fun toggle(
        title: String,
        sub: String?,
        id: Int,
        default: Boolean,
        line: String? = null,
    ) {
        val key = ctx.getString(id)
        ToggleRow(title, sub, FlintPrefs.bool(ctx, key, default), line = line) {
            FlintPrefs.setBool(ctx, key, it)
            changed()
        }
    }
    TabPage(st, SettingsPage.PLAYING) {
        Group("Saves")
        val autoKey = ctx.getString(R.string.pref_key_autosave)
        ToggleRow("Auto save when you leave a game", "Into the auto save, next to the four save slots", FlintPrefs.bool(ctx, autoKey, true), first, line = "Next to the four save slots") {
            FlintPrefs.setBool(ctx, autoKey, it)
            changed()
        }
        SegRow("Starting a saved game", "What A does when a game has an auto save", listOf("Ask", "Continue", "Start fresh"), FlintPrefs.resumeMode(ctx)) {
            FlintPrefs.setResumeMode(ctx, it)
            changed()
        }
        ToggleRow("Save when leaving the app", "Also when the screen turns off, so an empty battery loses nothing", FlintPrefs.backgroundSave(ctx), line = "Also when the screen turns off") {
            FlintPrefs.setBackgroundSave(ctx, it)
            changed()
        }
        Group("Picture")
        val shaderKey = ctx.getString(R.string.pref_key_shader_filter)
        val values = ctx.resources.getStringArray(R.array.pref_key_shader_filter_values).toList()
        val names = ctx.resources.getStringArray(R.array.pref_key_shader_filter_display_names).toList()
        val cur = values.indexOf(FlintPrefs.string(ctx, shaderKey, "auto")).coerceAtLeast(0)
        if (names.size <= 5) {
            SegRow("Default shader", "Each game can have its own in its menu", names, cur) {
                FlintPrefs.setString(ctx, shaderKey, values[it])
                changed()
            }
        } else {
            SettingRow("Default shader", "Each game can have its own in its menu", names.getOrElse(cur) { "" }, opens = true) {
                st.dialog =
                    Dlg.Pick("Default shader", names, cur) {
                        FlintPrefs.setString(ctx, shaderKey, values[it])
                        changed()
                    }
            }
        }
        toggle("HD mode", "Sharper picture for 3D systems, needs more power", R.string.pref_key_hd_mode, false, "Sharper 3D, needs more power")
        Group("Speed")
        val speeds = listOf(2, 3, 4, 8)
        SegRow("Fast forward speed", "How fast a game runs while fast forward is on", listOf("2×", "3×", "4×", "Max"), speeds.indexOf(FlintPrefs.int(ctx, "flint_ff_speed", 3)).coerceAtLeast(0), line = "While fast forward is on") {
            FlintPrefs.setInt(ctx, "flint_ff_speed", speeds[it])
            changed()
        }
        toggle("Low-latency audio", "Less delay, can crackle on some devices", R.string.pref_key_low_latency_audio, false)
        toggle("Open games directly", "Skip the loading screen when a game is ready", R.string.pref_key_allow_direct_game_load, true, "Skips the loading screen")
    }
}

// ------------------------------------------------------------------------------------------------- cores and bios

@Composable
private fun CoresPage(st: FlintState) {
    val first = rememberAutoFocus()
    var onCore by remember { mutableStateOf(false) }
    TabPage(st, SettingsPage.CORES, more = if (onCore) listOf("X" to "Change core") else emptyList()) {
        Group("Cores")
        SettingRow("Update cores", "Gets the newest build of every core that is downloaded", line = "The newest build of every one you have", focusRequester = first) { updateCores(st) }
        CoresList(st, null, onCoreRow = { onCore = it })
    }
}

// ------------------------------------------------------------------------------------------------------- controls

@Composable
private fun ControlsPage(st: FlintState) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val first = rememberAutoFocus()
    TabPage(st, SettingsPage.CONTROLS) {
        Group("Buttons")
        // Auto: hints and wording follow whether a controller is found (built in, connected, or a button pressed)
        SegRow(
            "Controller",
            "Shows button hints or touch buttons",
            listOf("Auto", "On", "Off"),
            FlintPrefs.controllerMode(ctx),
            more = "Shows button hints or touch buttons on a narrow screen. On a wide screen the hints always stay.",
            focusRequester = first,
        ) {
            FlintPrefs.setControllerMode(ctx, it)
            SettingsVersion.value++
        }
        // as Hearth: the layout, learning it from a press, and the letter printed on that button
        if (hearthSetsButtons(ctx)) {
            val locked: () -> Unit = { st.say(HEARTH_SETS) }
            val why = "Set in Hearth: Use Hearth's button layout is on. Turn it off in Settings, Hearth, to choose here."
            SetInHearthRow(FireSettingWords.LAYOUT, buttonLayout(ctx), why, line = FireSettingWords.LAYOUT_SUB, onTap = locked)
            SetInHearthRow(FireSettingWords.LEARN, null, why, line = "Press the button you use", onTap = locked)
            ButtonLetterRow(locked) { changed() }
        } else {
            ButtonLayoutRow { changed() }
            SettingRow(FireSettingWords.LEARN, FireSettingWords.LEARN_SUB, "Start", more = "Press here, then press the button you use to confirm") { st.askConfirmButton { changed() } }
            ButtonLetterRow({}) { changed() }
        }
        // which of the controller's buttons is the game's A, in every game (each core can have its own in the pause menu)
        Group("In games")
        GameButtonsRow { changed() }
        Group("Controllers")
        SettingRow("Controllers and shortcuts", "What is connected, a button test, the mapping and shortcuts", line = "Mapping, shortcuts and a button test") { st.open(Screen.Settings(SettingsPage.CONTROLLERS)) }
        val rumbleKey = ctx.getString(R.string.pref_key_enable_rumble)
        ToggleRow("Rumble", "Controllers that support it", FlintPrefs.bool(ctx, rumbleKey, false)) {
            FlintPrefs.setBool(ctx, rumbleKey, it)
            changed()
        }
        val deviceRumble = ctx.getString(R.string.pref_key_enable_device_rumble)
        ToggleRow("Rumble on this device", null, FlintPrefs.bool(ctx, deviceRumble, false)) {
            FlintPrefs.setBool(ctx, deviceRumble, it)
            changed()
        }
        Group("Touch controls")
        val modes = listOf("auto", "always", "never")
        SegRow(
            "Touch controls",
            "Auto hides them while a controller is connected. Edit their layout while a game runs",
            listOf("Auto", "Show", "Hide"),
            modes.indexOf(FlintPrefs.touchMode(ctx)).coerceAtLeast(0),
            line = "Auto: hidden with a controller",
        ) {
            FlintPrefs.setTouchMode(ctx, modes[it])
            changed()
        }
        // the board "Settings, Controls: Button style" with the kit's tiles (FireIconTile, picked): three tiles, each a strip
        // of game with the D-pad, B and a pressed A in its style, the lit ember on the one in use
        Group("Touch controls style")
        ButtonStyleTiles { changed() }
        // all buttons at once, on top of each button's own opacity from the layout editor
        val opacity = FlintPrefs.padOpacity(ctx)
        SettingRow("Touch controls opacity", "How see-through all touch controls are, in every game", "$opacity%", line = "In every game", opens = true) {
            st.dialog = buttonOpacityDialog(ctx) { changed() }
        }
        FadeRow { changed() }
        // only offered when a layout was changed: with none, there is nothing to put back (where they are edited is in the
        // row above)
        val n = com.swordfish.lemuroid.app.flint.PadLayouts.savedCount(ctx)
        if (n > 0) {
            SettingRow("Reset touch layouts", "$n changed. Puts every system and game back to the default layout", n.toString(), line = "Back to the default layout", opens = true) {
                st.dialog =
                    Dlg.Confirm("Reset all touch layouts?", "Every system and game goes back to the default layout.", "Reset", danger = true) {
                        com.swordfish.lemuroid.app.flint.PadLayouts.resetAll(ctx)
                        changed()
                    }
            }
        }
        val k = ctx.getString(R.string.pref_key_haptic_feedback_mode)
        val v = ctx.resources.getStringArray(R.array.pref_key_haptic_feedback_mode_values).toList()
        val names = ctx.resources.getStringArray(R.array.pref_key_haptic_feedback_mode_display_names).toList()
        SegRow("Touch vibration", "How the touch controls answer a press", names, v.indexOf(FlintPrefs.string(ctx, k, "press")).coerceAtLeast(0)) {
            FlintPrefs.setString(ctx, k, v[it])
            changed()
        }
    }
}

@Composable
private fun ControllersPage(st: FlintState) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val devices by remember { st.inputDevices.getDistinctGamePadsObservable() }.collectAsState(initial = emptyList(), context = kotlinx.coroutines.Dispatchers.Main.immediate)
    val bindingsOf by remember { st.inputDevices.getInputBindingsObservable() }.collectAsState(initial = null, context = kotlinx.coroutines.Dispatchers.Main.immediate)
    val shortcuts by remember { st.inputDevices.getGameShortcutsObservable() }.collectAsState(initial = emptyMap(), context = kotlinx.coroutines.Dispatchers.Main.immediate)
    var open by remember { mutableStateOf<InputDevice?>(null) }
    var testing by remember { mutableStateOf(false) }
    val first = rememberAutoFocus(devices.size)
    Page(st, "Controllers") {
        if (testing) {
            ButtonTest { testing = false }
            return@Page
        }
        if (devices.isEmpty()) SubLabel("No controller found. Built-in controls count as one once Android reports them.", Modifier.padding(6.dp), FireType.BODY, 3)
        devices.forEachIndexed { i, device ->
            val key = InputDeviceManager.computeEnabledGamePadPreference(device)
            val enabled = FlintPrefs.bool(ctx, key, device.getLemuroidInputDevice().isEnabledByDefault(ctx))
            ToggleRow(device.name, "Use this controller in games", enabled, if (i == 0) first else null) {
                FlintPrefs.setBool(ctx, key, it)
                changed()
            }
            SettingRow("Buttons of " + device.name, if (open == device) "Pick a button to change it" else "Change which button does what", icon = KitIcons.pad) {
                open = if (open == device) null else device
            }
            if (open == device) {
                val bindings = bindingsOf?.invoke(device).orEmpty()
                val reverse = bindings.entries.associate { (k, v) -> v to k }
                device.getLemuroidInputDevice().getCustomizableKeys().forEach { retroKey ->
                    val input = reverse[retroKey] ?: InputKey(KeyEvent.KEYCODE_UNKNOWN)
                    SettingRow(retroKey.displayName(ctx), null, input.displayName(), Modifier.padding(start = 24.dp)) {
                        ctx.startActivity(
                            Intent(ctx, GamePadBindingActivity::class.java).apply {
                                putExtra(InputBindingUpdater.REQUEST_DEVICE, device)
                                putExtra(InputBindingUpdater.REQUEST_RETRO_KEY, retroKey.keyCode)
                            },
                        )
                    }
                }
            }
            // every action a button combination can start, set or not: only the pause menu has one by default
            val set = shortcuts[device].orEmpty().associateBy { it.type }
            device.getLemuroidInputDevice().getSupportedShortcuts().forEach { type ->
                val s = set[type]
                fun bind() =
                    ctx.startActivity(
                        Intent(ctx, GamePadShortcutBindingActivity::class.java).apply {
                            putExtra(ShortcutBindingUpdater.REQUEST_DEVICE, device)
                            putExtra(ShortcutBindingUpdater.REQUEST_SHORTCUT_TYPE, type.name)
                        },
                    )
                SettingRow("Shortcut: " + type.displayName(), null, s?.name ?: "Not set", icon = KitIcons.keys) {
                    if (s == null) {
                        bind()
                    } else {
                        val menu = type == com.swordfish.lemuroid.app.shared.settings.GameShortcutType.MENU
                        st.dialog =
                            Dlg.Pick(type.displayName(), listOf("Change", if (menu) "Back to the default" else "Clear"), -1) { i ->
                                st.dialog = null
                                if (i == 0) {
                                    bind()
                                } else {
                                    st.scope.launch { st.inputDevices.clearShortcutBinding(device, type) }
                                }
                            }
                    }
                }
            }
        }
        SettingRow("Test buttons", "See every press, find a button that sticks", icon = null, focusRequester = if (devices.isEmpty()) first else null) { testing = true }
        SettingRow("Reset all button mappings", "Every controller goes back to its default buttons", icon = KitIcons.restart) {
            st.dialog =
                Dlg.Confirm("Reset all button mappings?", "Every controller goes back to its default buttons.", "Reset", danger = true) {
                    st.scope.launch {
                        st.inputDevices.resetAllBindings()
                        st.say("Button mappings reset", ok = true)
                    }
                }
        }
    }
}

/** Shows the name of every button and stick as it is pressed. B twice in a row leaves. */
@Composable
private fun ButtonTest(onDone: () -> Unit) {
    val p = LocalPal.current
    var last by remember { mutableStateOf(listOf<String>()) }
    var lastB by remember { mutableStateOf(0L) }
    val fr = rememberAutoFocus()
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.surface)
            .onPreviewKeyEvent { e ->
                val n = e.nativeKeyEvent
                if (n.action == KeyEvent.ACTION_DOWN && n.repeatCount == 0) {
                    last = (listOf(KeyEvent.keyCodeToString(n.keyCode).removePrefix("KEYCODE_").replace('_', ' ')) + last).take(8)
                    if (n.keyCode == KeyEvent.KEYCODE_BUTTON_B || n.keyCode == KeyEvent.KEYCODE_BACK) {
                        val now = System.currentTimeMillis()
                        if (now - lastB < 600) onDone()
                        lastB = now
                    }
                }
                true
            }
            .focusRequester(fr)
            .focusable()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Label("Press any button", size = FireType.MENU_TITLE, weight = FontWeight.SemiBold)
        SubLabel("Each press shows here, newest first. Press " + com.swordfish.lemuroid.app.flint.ButtonLetters.printed(LocalContext.current, "B") + " twice quickly to leave.", size = FireType.BODY)
        last.forEachIndexed { i, s -> Label(s, size = if (i == 0) FireType.MENU_TITLE else FireType.BODY, color = if (i == 0) p.accent else p.sub) }
    }
}

// --------------------------------------------------------------------------------------------------------- system

/** This row is only there with the Hearth folder, and so is its entry in the search. */
private const val WEEKLY = "Weekly backup"

@Composable
private fun SystemPage(st: FlintState) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val first = rememberAutoFocus()
    // read again whenever Cauldron comes back to the front (from Android's settings)
    var resumed by remember { mutableIntStateOf(0) }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner) {
        val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) resumed++ }
        owner.lifecycle.addObserver(o)
        onDispose { owner.lifecycle.removeObserver(o) }
    }

    TabPage(st, SettingsPage.SYSTEM) {
        resumed
        // the kit's one row: it checks, says what came of it, shows a new version and its download; then how updates are found
        Group("Updates")
        UpdateRow(st, first)
        ToggleRow(com.swordfish.lemuroid.app.flint.ui.firelight.FireUpdateWords.AUTOMATIC, com.swordfish.lemuroid.app.flint.ui.firelight.FireUpdateWords.AUTOMATIC_SUB, FlintPrefs.autoUpdateCheck(ctx)) {
            FlintPrefs.setAutoUpdateCheck(ctx, it)
            changed()
        }
        ToggleRow(com.swordfish.lemuroid.app.flint.ui.firelight.FireUpdateWords.TEST_VERSIONS, com.swordfish.lemuroid.app.flint.ui.firelight.FireUpdateWords.TEST_VERSIONS_SUB, FlintPrefs.includePrereleases(ctx)) {
            FlintPrefs.setIncludePrereleases(ctx, it)
            st.forgetUpdate()
            changed()
        }
        SettingRow(FireSettingWords.CHANGED, FireSettingWords.CHANGED_SUB) { st.dialog = Dlg.Changes }
        // the address in the second line, whole
        SettingRow("Updates from", com.swordfish.lemuroid.app.flint.Updates.repo(ctx), more = "The project on GitHub whose releases are updates, as owner/name") {
            st.dialog =
                Dlg.Text("Updates from", com.swordfish.lemuroid.app.flint.Updates.repo(ctx), "owner/name") { v ->
                    FlintPrefs.setUpdateRepo(ctx, if (v.trim() == com.swordfish.lemuroid.app.flint.Updates.REPO) "" else v)
                    st.forgetUpdate()
                    changed()
                }
        }
        // the saves of every game, copied to Hearth/Saves/<system> after each game and here on request
        Group("Saves")
        SettingRow("Back up saves now", "Every game's saves into Hearth/Saves. Cauldron also does it after every game", if (st.savesBusy) "Copying" else null, line = "Every game's saves, into Hearth/Saves") { st.backUpSaves() }
        SettingRow("Restore saves", "All games or one, from Hearth/Saves. A save that differs here is only replaced after asking", line = "All games or one, from Hearth/Saves") { st.restoreSaves() }
        Group("Backup")
        val keys = if (FlintPrefs.backupKeys(ctx)) ", keys" else ""
        SettingRow(
            "Back up now",
            if (FlintPrefs.suiteFolder(ctx) != null) "Settings$keys, playtime, favorites and the pictures you chose, into Hearth/Backups" else "Settings$keys, playtime and favorites, to a file. Pictures you chose need the Hearth folder",
            line = if (FlintPrefs.suiteFolder(ctx) != null) "Into Hearth/Backups" else "To a file you choose",
        ) { st.backUp() }
        // by itself only into the Hearth folder, so without one there is nothing to switch
        if (FlintPrefs.suiteFolder(ctx) != null) {
            ToggleRow(WEEKLY, "Keeps the newest ten", FlintPrefs.weeklyBackup(ctx)) {
                FlintPrefs.setWeeklyBackup(ctx, it)
                changed()
            }
        }
        ToggleRow("Include API keys", "Off by default. Anyone with the file could use them", FlintPrefs.backupKeys(ctx), line = "Anyone with the file could use them") {
            FlintPrefs.setBackupKeys(ctx, it)
            changed()
        }
        SettingRow("Restore", "From Cauldron's newest backup in the Hearth folder, or a file you pick", line = "From the Hearth folder or a file") { st.restore() }
        // what Android has to allow
        Group("Access")
        // as in the other apps: ember or coal, the word, and after a no where it can still be allowed. Cauldron says why before Android asks
        val allowed = FlintPrefs.notificationsAllowed(ctx)
        val keepsGoing = "Keeps a running game going while you use another app"
        SettingRow(
            "Notifications",
            if (!allowed && FlintPrefs.notificationsRefused(ctx)) "Allow in Android settings" else keepsGoing,
            if (allowed) "Allowed" else "Not allowed",
            line = if (!allowed && FlintPrefs.notificationsRefused(ctx)) null else "Keeps a running game going",
            more = keepsGoing,
            ember = allowed,
            opens = true,
        ) {
            if (allowed) openNotificationSettings(ctx) else st.dialog = Dlg.Notifications { changed() }
        }
        Group("Help")
        SettingRow("Show the tour", "The short tour from after the setup: systems, games, playing", line = "The short tour from after the setup") {
            st.replace(Screen.Library)
            st.tour = 0
        }
        SettingRow(FireSettingWords.SETUP, FireSettingWords.SETUP_SUB, more = "Folders, buttons and Hearth, step by step. Your settings stay as they are.") {
            FlintPrefs.newSetup(ctx)
            st.open(Screen.Setup)
        }
        // what happened to the pictures, without web addresses, to paste where help is asked for
        SettingRow("Copy the pictures log", "When pictures were saved, replaced, linked again, lost or removed. For a bug report", line = "For a bug report") {
            val text = com.swordfish.lemuroid.app.flint.PictureLog.text().ifBlank { "Nothing has happened to the pictures yet." }
            val cm = ctx.getSystemService(android.content.ClipboardManager::class.java)
            cm?.setPrimaryClip(android.content.ClipData.newPlainText("Cauldron pictures log", text))
            st.say("Pictures log copied", ok = true)
        }
        // the same diagnostic line as Hearth's: how this screen is laid out (no icon: it is information, not a setting)
        val scr = LocalScreenSize.current
        val mode = FlintPrefs.controllerMode(ctx)
        val pad = com.swordfish.lemuroid.app.flint.ui.firelight.FireController
        SettingRow(
            "Screen",
            "${scr.width.value.roundToInt()} x ${scr.height.value.roundToInt()} units, " +
                (if (LocalCompact.current) "compact" else "wide") + " layout" + (if (upright()) ", upright" else "") + " · " +
                when {
                    mode == 1 -> "controller set to On"
                    mode == 2 -> "controller set to Off"
                    pad.inUse -> "controller in use (" + (pad.device ?: "unknown device") + ")"
                    else -> "controller not detected"
                } + " · spec " + ScaleSpec.VERSION,
            line = "${scr.width.value.roundToInt()} x ${scr.height.value.roundToInt()} units",
        ) {}
        // for testing every layout on one device: draws the app in a box of that many units
        val sim = FlintPrefs.simScreen(ctx)
        SettingRow("Simulate screen", "Experimental, for testing layouts. The game picture and the touch controls are not simulated", SIM_SCREENS.getOrNull(sim)?.first ?: "Real screen", line = "For testing layouts", opens = true) {
            st.dialog =
                Dlg.Pick("Simulate screen", SIM_SCREENS.map { it.first }, sim) { i ->
                    FlintPrefs.setSimScreen(ctx, i)
                    SettingsVersion.value++
                }
        }
        // the kit's group, the same in every app
        Group("About")
        val words = com.swordfish.lemuroid.app.flint.ui.firelight.FireAboutWords
        SettingRow(words.about(com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Cauldron), words.version(com.swordfish.lemuroid.BuildConfig.VERSION_NAME)) { st.dialog = Dlg.About }
        SettingRow(words.SOURCE, "github.com/" + com.swordfish.lemuroid.app.flint.Updates.REPO) {
            runCatching { com.swordfish.lemuroid.app.flint.Updates.openPage(ctx, "https://github.com/" + com.swordfish.lemuroid.app.flint.Updates.REPO) }
                .onFailure { st.logged("Source code: browser", it); st.say("No browser opened", ok = false) }
        }
        SettingRow(words.LICENCES, words.LICENCES_SUB) { st.open(Screen.Licences) }
    }
}

/** Cauldron's own update, the kit's one row ([com.swordfish.lemuroid.app.flint.ui.firelight.FireUpdateRow]): a press looks for a new version, or opens its dialog. */
@Composable
private fun UpdateRow(
    st: FlintState,
    first: FocusRequester,
) {
    val state = st.updateState()
    val about = LocalAbout.current
    var on by remember { mutableStateOf(false) }
    // beside the panel its words follow what the row does right now
    LaunchedEffect(on, state.title, state.about) { if (on) about?.onAbout(state.title, state.about) }
    if (about != null) AboutSink.watch?.invoke(about, state.title, state.about)
    TakesRowFocus("Check for updates", first)
    DisposableEffect(Unit) {
        st.updateSeen = true
        onDispose { st.updateSeen = false }
    }
    FocusBox(
        {
            RowFocus.last = "Check for updates"
            val new = st.update
            when {
                st.updating -> st.stillDownloading()
                new != null -> st.dialog = Dlg.Update(new)
                else -> st.checkUpdate(true)
            }
        },
        Modifier.fillMaxWidth().onFocusChanged {
            on = it.hasFocus
            if (on) RowFocus.last = "Check for updates"
        },
        plain = true,
        focusRequester = first,
    ) {
        com.swordfish.lemuroid.app.flint.ui.firelight.FireUpdateRow(state, LocalFire.current, LocalItemFocused.current, animate = LocalFireAnimate.current)
    }
}

private fun updateCores(st: FlintState) {
    val ctx = st.context
    if (st.coresBusy()) return
    st.updatingCores = true
    st.scope.launch {
        val r =
            runCatching {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val have =
                        com.swordfish.lemuroid.lib.library.CoreID.values().filter { core ->
                            sequenceOf(java.io.File(ctx.applicationInfo.nativeLibraryDir), st.directories.getCoresDirectory())
                                .flatMap { it.walkBottomUp() }.any { it.name == core.libretroFileName }
                        }
                    have.forEach { core ->
                        st.directories.getCoresDirectory().walkBottomUp().filter { it.name == core.libretroFileName }.forEach { it.delete() }
                    }
                    st.coreUpdater.downloadCores(ctx, have)
                    have.size
                }
            }
        st.updatingCores = false
        r.exceptionOrNull()?.let { st.logged("Update cores", it) }
        st.say(r.map { if (it == 1) "Updated 1 core" else "Updated $it cores" }.getOrElse { "The cores did not update. Does the internet work?" }, ok = r.isSuccess)
    }
}

// --------------------------------------------------------------------------------------------------------- search

/** One setting of the search. [rows]: the names of its row on [page], the best first, where that isn't [title] or the row can be missing right now. */
internal class SettingsEntry(
    val title: String,
    val where: String,
    val page: Int,
    vararg rows: String,
    /** Words that find it too, never shown: what it was called before. */
    val also: String = "",
    /** The row of "Accounts and keys" it stands for: its window opens on it. */
    val key: String? = null,
) {
    val rows = if (rows.isEmpty()) listOf(title) else rows.toList()
}

/** Opens the page of [e] with the focus on its row. */
internal fun openSetting(
    st: FlintState,
    e: SettingsEntry,
) {
    st.open(Screen.Settings(e.page))
    RowFocus.wanted = e.rows
    if (e.key == null) return
    // the row that opens the window has the focus first, so it gets it back when the window closes
    RowFocus.then = { if (st.dialog == null && st.current == Screen.Settings(e.page)) st.dialog = Dlg.Keys(e.key) }
}

internal val settingsEntries =
    listOf(
        SettingsEntry("View", "Library, View", SettingsPage.LIBRARY),
        SettingsEntry("Grid", "Library, View", SettingsPage.LIBRARY, "View"),
        SettingsEntry("List", "Library, View", SettingsPage.LIBRARY, "View"),
        SettingsEntry("Showcase", "Library, View", SettingsPage.LIBRARY, "View"),
        SettingsEntry("Open game page first", "Library, View", SettingsPage.LIBRARY, "Open game page first", "View"),
        SettingsEntry("Games folder", "Library", SettingsPage.LIBRARY),
        SettingsEntry("Look for new games", "Library", SettingsPage.LIBRARY, "Look for new games", "Stop looking for games"),
        SettingsEntry("Hidden games", "Library", SettingsPage.LIBRARY),
        SettingsEntry("Get artwork for new games", "Artwork", SettingsPage.ARTWORK, also = "Wide cover, Wide capsule"),
        SettingsEntry("Get missing artwork", "Artwork", SettingsPage.ARTWORK, "Get missing artwork", "Stop getting artwork", also = "Wide cover, Wide capsule"),
        SettingsEntry("Preferred source", "Artwork", SettingsPage.ARTWORK),
        SettingsEntry("Try the other sources too", "Artwork", SettingsPage.ARTWORK),
        SettingsEntry("Get details for new games", "Artwork, Details", SettingsPage.ARTWORK),
        SettingsEntry("Get missing details", "Artwork, Details", SettingsPage.ARTWORK, "Get missing details", "Stop getting details"),
        SettingsEntry("Sources for details", "Artwork, Details", SettingsPage.ARTWORK),
        SettingsEntry("Replace artwork and details", "Artwork, Again", SettingsPage.ARTWORK, also = "Download again, Get again, Change artwork, Choose artwork"),
        SettingsEntry(KEYS, "Artwork", SettingsPage.ARTWORK),
    ) + com.swordfish.lemuroid.app.flint.Keys.parts.map {
        SettingsEntry(it.title, "Artwork, Accounts and keys", SettingsPage.ARTWORK, KEYS, also = it.source.name + " key", key = it.title)
    } + listOf(
        SettingsEntry("Copy the pictures log", "System, Help", SettingsPage.SYSTEM),
        SettingsEntry("Notifications", "System, Access", SettingsPage.SYSTEM),
        SettingsEntry("Auto save", "Playing, Saves", SettingsPage.PLAYING, "Auto save when you leave a game"),
        SettingsEntry("Starting a saved game", "Playing, Saves", SettingsPage.PLAYING),
        SettingsEntry("Save when leaving the app", "Playing, Saves", SettingsPage.PLAYING),
        SettingsEntry("Default shader", "Playing, Picture", SettingsPage.PLAYING),
        SettingsEntry("HD mode", "Playing, Picture", SettingsPage.PLAYING),
        SettingsEntry("Fast forward speed", "Playing, Speed", SettingsPage.PLAYING),
        SettingsEntry("Low-latency audio", "Playing, Speed", SettingsPage.PLAYING),
        SettingsEntry("Open games directly", "Playing, Speed", SettingsPage.PLAYING),
        SettingsEntry("Cores and BIOS", "Cores and BIOS", SettingsPage.CORES, "Update cores"),
        SettingsEntry("Update cores", "Cores and BIOS", SettingsPage.CORES),
        SettingsEntry("BIOS files", "Cores and BIOS", SettingsPage.CORES),
        SettingsEntry("Hearth's folder", "Hearth", SettingsPage.HEARTH, "Hearth folder"),
        SettingsEntry("Connect Hearth", "Hearth", SettingsPage.HEARTH, "Hearth folder"),
        SettingsEntry("Share favorites and hidden games", "Hearth", SettingsPage.HEARTH),
        SettingsEntry("Use Hearth's games folder", "Hearth", SettingsPage.HEARTH),
        SettingsEntry("Import from Hearth", "Hearth", SettingsPage.HEARTH, "Use Hearth's games folder"),
        SettingsEntry("Take over Hearth's keys", "Hearth", SettingsPage.HEARTH, "Take over Hearth's keys", "Hearth folder"),
        SettingsEntry("Systems in Hearth", "Hearth", SettingsPage.HEARTH, "Use Hearth's games folder"),
        SettingsEntry("Make Hearth's folder layout", "Hearth", SettingsPage.HEARTH),
        SettingsEntry("Match Hearth", "Hearth", SettingsPage.HEARTH),
        SettingsEntry("Use Hearth's look", "Hearth", SettingsPage.HEARTH, "Match Hearth"),
        SettingsEntry("Theme", "Look and sound", SettingsPage.LOOK, "Theme", "Light"),
        SettingsEntry("Follow system", "Look and sound, Theme", SettingsPage.LOOK, "Follow system", "Theme"),
        SettingsEntry(FireSettingWords.SEE_THROUGH, "Look and sound, Theme", SettingsPage.LOOK),
        SettingsEntry("Accent colour", "Look and sound", SettingsPage.LOOK),
        SettingsEntry("Background blur", "Look and sound, Library", SettingsPage.LOOK, "Background blur", "Favorites and Recent cover shape"),
        SettingsEntry("Favorites and Recent cover shape", "Look and sound, Library", SettingsPage.LOOK),
        SettingsEntry("Cover shape", "Platform settings: hold a system's tab; Favorites and Recent in Look and sound", SettingsPage.LOOK, "Favorites and Recent cover shape"),
        SettingsEntry("Titles on covers", "Look and sound, Library", SettingsPage.LOOK),
        SettingsEntry("Interface sounds", "Look and sound", SettingsPage.LOOK),
        SettingsEntry("Sound volume", "Look and sound", SettingsPage.LOOK),
        SettingsEntry(FireSettingWords.VIBRATION, "Look and sound", SettingsPage.LOOK),
        SettingsEntry("Animations", "Look and sound", SettingsPage.LOOK),
        SettingsEntry("Controller", "Controls, Buttons", SettingsPage.CONTROLS),
        SettingsEntry("Use Hearth's button layout", "Hearth", SettingsPage.HEARTH),
        SettingsEntry("Button layout", "Controls, Buttons", SettingsPage.CONTROLS),
        SettingsEntry("Game buttons", "Controls, In games", SettingsPage.CONTROLS),
        SettingsEntry(FireSettingWords.LEARN, "Controls, Buttons", SettingsPage.CONTROLS),
        SettingsEntry("Letter on the button", "Controls, Buttons", SettingsPage.CONTROLS),
        SettingsEntry("Controllers and shortcuts", "Controls, Controllers", SettingsPage.CONTROLS),
        SettingsEntry("Test buttons", "Controls, Controllers", SettingsPage.CONTROLLERS),
        SettingsEntry("Rumble", "Controls, Controllers", SettingsPage.CONTROLS),
        SettingsEntry("Touch controls", "Controls, Touch controls", SettingsPage.CONTROLS),
        SettingsEntry("Touch controls style", "Controls, Touch controls", SettingsPage.CONTROLS),
        SettingsEntry("Touch controls opacity", "Controls, Touch controls", SettingsPage.CONTROLS),
        SettingsEntry("Fade when not touched", "Controls, Touch controls", SettingsPage.CONTROLS),
        SettingsEntry("Reset touch layouts", "Controls, Touch controls", SettingsPage.CONTROLS, "Reset touch layouts", "Touch controls opacity"),
        SettingsEntry("Touch vibration", "Controls, Touch controls", SettingsPage.CONTROLS),
        SettingsEntry("Check for updates", "System, Updates", SettingsPage.SYSTEM),
        SettingsEntry("What changed", "System, Updates", SettingsPage.SYSTEM),
        SettingsEntry("Check automatically", "System, Updates", SettingsPage.SYSTEM),
        SettingsEntry("Include pre-releases", "System, Updates", SettingsPage.SYSTEM),
        SettingsEntry("Updates from", "System, Updates", SettingsPage.SYSTEM),
        SettingsEntry("Back up saves now", "System, Saves", SettingsPage.SYSTEM),
        SettingsEntry("Restore saves", "System, Saves", SettingsPage.SYSTEM),
        SettingsEntry("Hearth folder", "Hearth", SettingsPage.HEARTH),
        SettingsEntry("Back up now", "System, Backup", SettingsPage.SYSTEM),
        SettingsEntry(WEEKLY, "System, Backup", SettingsPage.SYSTEM),
        SettingsEntry("Include API keys", "System, Backup", SettingsPage.SYSTEM),
        SettingsEntry("Restore", "System, Backup", SettingsPage.SYSTEM),
        SettingsEntry("About Cauldron", "System, About", SettingsPage.SYSTEM),
        SettingsEntry("Source code", "System, About", SettingsPage.SYSTEM),
        SettingsEntry("Licences", "System, About", SettingsPage.SYSTEM),
        SettingsEntry("Show the tour", "System, Help", SettingsPage.SYSTEM),
        SettingsEntry("Run the setup again", "System, Help", SettingsPage.SYSTEM),
        SettingsEntry("Screen", "System, Help", SettingsPage.SYSTEM),
        SettingsEntry("Simulate screen", "System, Help", SettingsPage.SYSTEM),
    )

@Composable
private fun SettingsSearch(st: FlintState) {
    val folder = FlintPrefs.suiteFolder(LocalContext.current) != null
    var q by remember { mutableStateOf("") }
    val found =
        remember(q) {
            if (q.isBlank()) emptyList() else fireSearchOrder(settingsEntries.filter { (folder || it.title != WEEKLY) && (it.title.contains(q.trim(), true) || it.where.contains(q.trim(), true) || it.also.contains(q.trim(), true)) }, q) { it.title }
        }
    SearchPage(
        st, q, { q = it }, "Type a setting",
        found, { it.title + it.where },
        found.size.toString() + if (found.size == 1) " setting" else " settings",
        title = "Search the settings", nothing = { "No setting matches \"$it\"." },
        open = "Open", options = null,
    ) { e, fr, onFocus, _ ->
        androidx.compose.runtime.CompositionLocalProvider(LocalDenseRows provides searchLow()) { SettingRow(e.title, e.where, focusRequester = fr, onFocus = onFocus) { openSetting(st, e) } }
    }
}
