package com.swordfish.lemuroid.app.flint.ui

import android.content.Intent
import android.view.InputDevice
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.focus.focusRequester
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
import com.swordfish.lemuroid.app.flint.Scrapers
import com.swordfish.lemuroid.app.mobile.feature.input.GamePadBindingActivity
import com.swordfish.lemuroid.app.mobile.feature.input.GamePadShortcutBindingActivity
import com.swordfish.lemuroid.app.shared.input.InputBindingUpdater
import com.swordfish.lemuroid.app.shared.input.InputDeviceManager
import com.swordfish.lemuroid.app.shared.input.InputKey
import com.swordfish.lemuroid.app.shared.input.lemuroiddevice.getLemuroidInputDevice
import com.swordfish.lemuroid.app.shared.input.ShortcutBindingUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Settings pages. HOME shows six tiles; each tile opens a page. B goes back one level. */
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
    const val ADVANCED = 8
    const val IMPORT = 9
}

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
    when (page) {
        SettingsPage.LIBRARY -> LibraryPage(st)
        SettingsPage.HEARTH -> HearthPage(st)
        SettingsPage.LOOK -> LookPage(st)
        SettingsPage.PLAYING -> PlayingPage(st)
        SettingsPage.CONTROLS -> ControlsPage(st)
        SettingsPage.SYSTEM -> SystemPage(st)
        SettingsPage.SEARCH -> SettingsSearch(st)
        SettingsPage.CONTROLLERS -> ControllersPage(st)
        SettingsPage.ADVANCED -> AdvancedPage(st)
        SettingsPage.IMPORT -> ImportHearthPage(st)
        else -> SettingsHome(st)
    }
}

// ----------------------------------------------------------------------------------------------------------- home

@Composable
private fun SettingsHome(st: FlintState) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val first = rememberAutoFocus()
    PadEffect(enabled = st.dialog == null) { if (it == com.swordfish.lemuroid.app.flint.Pad.Y) st.open(Screen.Settings(SettingsPage.SEARCH)) }
    val hearth = FlintPrefs.hearthFolder(ctx) != null
    val tiles =
        listOf(
            Tile(FlintIcons.folder, "Library", "Games folder, covers, hidden games", SettingsPage.LIBRARY),
            Tile(FlintIcons.hearth, "Hearth", if (hearth) "Folder connected" else "Theme, buttons, favorites, folders", SettingsPage.HEARTH),
            Tile(FlintIcons.theme, "Look and sound", (if (FlintPrefs.followHearth(ctx)) "Matches Hearth · " else "") + (if (FlintPrefs.uiSounds(ctx)) "Sounds " + com.swordfish.lemuroid.app.flint.Sounds.volumeNow(ctx) + " %" else "Sounds off"), SettingsPage.LOOK),
            Tile(FlintIcons.chip, "Playing", "Cores, shaders, saves, speed", SettingsPage.PLAYING),
            Tile(FlintIcons.pad, "Controls", "Buttons, controllers, on-screen controls", SettingsPage.CONTROLS),
            Tile(FlintIcons.flint, "System", "Backup, updates, about", SettingsPage.SYSTEM, if (st.update != null) "Update" else null),
        )
    Frame(
        "Settings",
        emptyList(),
        bar = {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = sidePad()), verticalAlignment = Alignment.CenterVertically) {
                Label("Cauldron " + com.swordfish.lemuroid.app.flint.Updates.NAMED_VERSION, size = 14, color = LocalPal.current.sub)
                Spacer(Modifier.weight(1f))
                // the hints only with a controller or a wide screen, as on the other screens (a phone held upright: only the version)
                if (showHints()) HintItems(listOf("A" to "Open", "Y" to "Search settings", "B" to "Back"))
            }
        },
    ) {
        val compact = LocalCompact.current
        // three tiles a row on any screen held sideways (two rows fit in 467 units), two on a phone held upright
        val cols = if (upright()) 2 else 3
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = sidePad(), vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            tiles.chunked(cols).forEachIndexed { r, rowTiles ->
                // every tile the same size: tall enough for a two-line description, and a row's tiles stay even
                Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    rowTiles.forEachIndexed { c, t ->
                        TileBox(t, Modifier.weight(1f).fillMaxHeight(), if (r == 0 && c == 0) first else null) { st.open(Screen.Settings(t.page)) }
                    }
                    repeat(cols - rowTiles.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private class Tile(val icon: ImageVector, val title: String, val sub: String, val page: Int, val badge: String? = null)

@Composable
private fun TileBox(
    t: Tile,
    modifier: Modifier,
    fr: FocusRequester?,
    onClick: () -> Unit,
) {
    val p = LocalPal.current
    FocusBox(onClick, modifier.heightIn(min = 140.dp), RoundedCornerShape(18.dp), background = p.surface, elevate = false, focusRequester = fr) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(t.icon, null, tint = p.accent, modifier = Modifier.size(26.dp))
                Spacer(Modifier.weight(1f))
                if (t.badge != null) Pill(t.badge, false)
            }
            Column {
                Label(t.title, size = 18, weight = FontWeight.SemiBold)
                SubLabel(t.sub, size = 14, maxLines = 2)
            }
        }
    }
}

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
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = sidePad(), vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            content()
            Spacer(Modifier.size(12.dp))
        }
    }
}

// -------------------------------------------------------------------------------------------------------- library

@Composable
private fun LibraryPage(st: FlintState) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val first = rememberAutoFocus()
    val scanning by remember { com.swordfish.lemuroid.app.shared.library.PendingOperationsMonitor(ctx).isDirectoryScanInProgress() }.collectAsState(initial = false)
    Page(st, "Library") {
        SettingRow("Games folder", "One folder per system inside it, like Hearth/Roms", FolderActions.currentFolder(st) ?: "Not set", icon = FlintIcons.folder, focusRequester = first) {
            FolderActions.chooseFolder(st) { changed() }
        }
        if (scanning) {
            SettingRow("Stop looking for games", "A scan is running", icon = FlintIcons.stop) { FolderActions.stopScan(st) }
        } else {
            SettingRow("Look for new games", "Finds new and removed games in the games folder", icon = FlintIcons.rescan) { FolderActions.rescan(st) }
        }
        SettingRow("Import from Hearth", "Hearth's games folder and each system's folder", icon = FlintIcons.sync) { st.open(Screen.Settings(SettingsPage.IMPORT)) }
        SettingRow("Make Hearth's folder layout", "Hearth/Roms with one folder per system and Roms/bios, on the SD card or internal storage", icon = FlintIcons.newFolder) {
            FolderActions.createHearthFolders(st) { changed() }
        }
        SectionTitle("Artwork")
        if (st.scraping()) {
            SettingRow("Stop getting artwork", st.activity, icon = FlintIcons.stop) { st.stopScrape() }
        } else {
            SettingRow("Get missing artwork", "Covers, backgrounds, logos and details for games that have none", icon = FlintIcons.art) { st.scrape() }
        }
        val order = FlintPrefs.scraperOrder(ctx)
        SettingRow("Preferred source", "Covers come from here first", order.first(), icon = FlintIcons.order) {
            st.dialog =
                Dlg.Pick("Preferred source", order, 0) { i ->
                    val picked = order[i]
                    FlintPrefs.setScraperOrder(ctx, listOf(picked) + order.filter { it != picked })
                    changed()
                }
        }
        ToggleRow("Try the other sources", "When the preferred source has nothing, the others are tried one by one", FlintPrefs.scraperFallback(ctx)) {
            FlintPrefs.setScraperFallback(ctx, it)
            changed()
        }
        // what happened to the pictures, without web addresses, to paste where help is asked for
        SettingRow("Copy the pictures log", "When pictures were saved, replaced, linked again, lost or removed", icon = FlintIcons.details) {
            val text = com.swordfish.lemuroid.app.flint.PictureLog.text().ifBlank { "Nothing has happened to the pictures yet." }
            val cm = ctx.getSystemService(android.content.ClipboardManager::class.java)
            cm?.setPrimaryClip(android.content.ClipData.newPlainText("Cauldron pictures log", text))
            st.say("Pictures log copied")
        }
        SectionTitle("Details")
        val detailSrc = Meta.detailSources(ctx).map { it.name }
        SettingRow(
            "Where details come from",
            "TheGamesDB, then IGDB, then ScreenScraper. Later ones fill in what the first left empty",
            if (detailSrc.isEmpty()) "No key yet" else detailSrc.joinToString(", "),
            icon = FlintIcons.details,
        ) {}
        SectionTitle("Keys")
        Scrapers.all.filter { it.needsKey() }.forEach { s ->
            val set = FlintPrefs.key(ctx, s.name).isNotBlank()
            SettingRow(s.name + " key", keyHelp(s.name), icon = FlintIcons.key, trailing = { Pill(if (set) "Set" else "Not set", set) }) {
                st.dialog =
                    Dlg.Text(s.name + " key", FlintPrefs.key(ctx, s.name), keyHelp(s.name) + (if (s === Scrapers.SteamGridDb) ". Once it is saved, Cauldron gets the missing covers, backgrounds and logos of all systems" else "")) {
                        st.saveKey(s.name, it)
                        changed()
                    }
            }
        }
        ToggleRow("Get artwork after a scan", "New games, and pictures that got lost, get covers, backgrounds, logos and details by themselves", FlintPrefs.autoScrape(ctx)) {
            FlintPrefs.setAutoScrape(ctx, it)
            changed()
        }
        ToggleRow("Replace existing", "Also replace artwork and details that are already there. Pictures you picked stay", FlintPrefs.replaceExisting(ctx)) {
            FlintPrefs.setReplaceExisting(ctx, it)
            changed()
        }
        val shapes = FlintPrefs.coverRatios
        SegRow("Cover shape", "How covers are cut in the grid", shapes, shapes.indexOf(FlintPrefs.coverRatio(ctx)).coerceAtLeast(0), FlintIcons.cover) {
            FlintPrefs.setCoverRatio(ctx, shapes[it])
            ThemeVersion.value++
            changed()
        }
        SegRow("Titles on covers", null, listOf("Selected", "All", "None"), FlintPrefs.coverTitles(ctx), FlintIcons.label) {
            FlintPrefs.setCoverTitles(ctx, it)
            ThemeVersion.value++
            changed()
        }
        val hidden = (FlintPrefs.hidden(ctx) + FlintPrefs.hearthHidden(ctx)).sorted()
        SettingRow(
            "Hidden games",
            if (hidden.isEmpty()) "Hide a game from its sheet (X on a game)" else FlintPrefs.hidden(ctx).size.toString() + " hidden here, " + FlintPrefs.hearthHidden(ctx).size + " hidden in Hearth",
            hidden.size.toString(),
            icon = FlintIcons.hide,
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

private fun keyHelp(name: String) =
    when (name) {
        "SteamGridDB" -> "Covers in 2:3, backgrounds, logos and wide capsules. Free key at steamgriddb.com, Preferences, API"
        "TheGamesDB" -> "Covers, descriptions and details"
        "IGDB" -> "Covers and details. Enter clientId:clientSecret of a free Twitch app"
        "ScreenScraper" -> "Covers and details. Enter devid|devpassword|user|password"
        else -> "Covers, no key needed. Works best with standard file names"
    }

@Composable
private fun ImportHearthPage(st: FlintState) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val first = rememberAutoFocus(st.hearthFolders)
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (FlintPrefs.hearthFolder(ctx) != null) st.loadHearthFolders()
    }
    Page(st, "Import from Hearth", listOf("A" to "Choose", "B" to "Back")) {
        val f = st.hearthFolders
        if (FlintPrefs.hearthFolder(ctx) == null) {
            SubLabel("Cauldron reads Hearth's newest backup in Documents/Hearth. Android asks once to open that folder.", Modifier.padding(4.dp), 14, 3)
            SettingRow("Connect Hearth", "Opens the picker at Documents/Hearth. Tap Use this folder, then Allow", icon = FlintIcons.hearth, focusRequester = first) {
                st.connectHearth {
                    st.loadHearthFolders()
                    changed()
                }
            }
        } else if (f == null) {
            SubLabel("Reading Hearth's backup…", Modifier.padding(4.dp), 14)
            SettingRow("Read again", "In Hearth: Settings, Back up now, so there is a backup", icon = FlintIcons.sync, focusRequester = first) { st.loadHearthFolders() }
        } else {
            val root = f.romRoot
            SettingRow(
                "Use Hearth's games folder",
                if (root.isBlank()) "Hearth has no games folder set" else root.replace("/storage/emulated/0", "Internal storage") + ". Tap Use this folder, then Allow",
                icon = FlintIcons.folder,
                focusRequester = first,
            ) {
                val id = HearthLink.documentIdOf(root) ?: FolderActions.hearthRomsDocId()
                FolderActions.useFolderAt(st, id) {
                    st.say("Using Hearth's games folder")
                    changed()
                }
            }
            if (st.importHearthKeysAvailable()) {
                SettingRow("Take over Hearth's scraper keys", "ScreenScraper, SteamGridDB, TheGamesDB and IGDB, as far as the backup has them", icon = FlintIcons.key) {
                    st.importHearthBackupFromFolder()
                    changed()
                }
            }
            SectionTitle("Systems in Hearth")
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
    val connected = FlintPrefs.hearthFolder(ctx) != null
    Page(st, "Hearth") {
        MatchHearthRow(first) { changed() }
        HearthButtonsRow { changed() }
        SectionTitle("Hearth's folder")
        if (connected) {
            SettingRow("Connected to Hearth", "Reads Hearth's newest backup in Documents/Hearth", "Read again", icon = FlintIcons.hearth) {
                st.applyHearth(announce = true)
                changed()
            }
        } else {
            SettingRow("Connect Hearth's folder", "For favorites, hidden games and artwork keys. Tap Use this folder, then Allow", icon = FlintIcons.hearth) {
                st.connectHearth { changed() }
            }
        }
        ToggleRow("Share favorites and hidden games", "A star or a hidden game in Hearth shows here too", FlintPrefs.shareWithHearth(ctx)) {
            FlintPrefs.setShareWithHearth(ctx, it)
            if (it && !connected) st.connectHearth { changed() } else if (it) st.applyHearth(announce = true)
            st.hiddenVersion++
            changed()
        }
        SettingRow("Import Hearth's folders", "Use the games folder Hearth uses", icon = FlintIcons.folder) { st.open(Screen.Settings(SettingsPage.IMPORT)) }
    }
}

// ----------------------------------------------------------------------------------------------- look and sound

@Composable
private fun LookPage(st: FlintState) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val first = rememberAutoFocus()
    val follow = hearthSetsTheme(ctx)
    val locked: () -> Unit = { st.say("Set by Hearth. Turn off Match Hearth to choose it here") }
    val hearthRow = com.swordfish.lemuroid.app.flint.HearthTheme.last(ctx)
    Page(st, "Look and sound") {
        MatchHearthRow(first) { changed() }
        val themes = listOf("Dark", "Light", "Black")
        if (follow) {
            val mode = mapOf("light" to "Light", "dark" to "Dark", "amoled" to "Black", "system" to "Follow system")[hearthRow?.mode.orEmpty()]
            SetByHearthRow("Theme", mode, FlintIcons.theme, locked)
            SetByHearthRow("Accent", hearthRow?.accentName?.ifBlank { null }, FlintIcons.drop, locked)
        } else {
            SegRow("Theme", null, themes, FlintPrefs.theme(ctx), FlintIcons.theme) {
                FlintPrefs.setTheme(ctx, it)
                choseOwnTheme(ctx)
                changed()
            }
            SettingRow("Accent", null, accentNames[FlintPrefs.accent(ctx).coerceIn(0, accentNames.size - 1)], icon = FlintIcons.drop) {
                st.dialog =
                    Dlg.Pick("Accent", accentNames, FlintPrefs.accent(ctx)) {
                        FlintPrefs.setAccent(ctx, it)
                        choseOwnTheme(ctx)
                        changed()
                    }
            }
        }
        SectionTitle("Library")
        SegRow("Library style", "Classic: grid or list. Showcase: one row over the game's picture", listOf("Classic", "Showcase"), FlintPrefs.libraryStyle(ctx).coerceIn(0, 1), FlintIcons.grid) {
            FlintPrefs.setLibraryStyle(ctx, it)
            changed()
        }
        if (FlintPrefs.libraryStyle(ctx) == 1) {
            ToggleRow("Open the game page first", "A on a game opens its page. Off: A starts the game right away", FlintPrefs.gamePageFirst(ctx)) {
                FlintPrefs.setGamePageFirst(ctx, it)
                changed()
            }
            // the same 0 to 30 slider as Hearth's Background blur
            val blur = FlintPrefs.showcaseBlur(ctx).coerceIn(0, 30)
            SettingRow("Background blur", "Only behind the Showcase row; the game page stays sharp", if (blur == 0) "Off" else blur.toString(), icon = FlintIcons.blur) {
                st.dialog =
                    Dlg.Slider("Background blur", 0, 30, blur, "") {
                        FlintPrefs.setShowcaseBlur(ctx, it)
                        changed()
                    }
            }
            if (st.scraping()) {
                SettingRow("Stop getting pictures", st.activity, icon = FlintIcons.stop) { st.stopScrape() }
            } else {
                SettingRow("Pictures for Showcase", "Background, logo and wide capsule from SteamGridDB, then the other sources", "Get missing", icon = FlintIcons.image) {
                    st.scrape(replace = false, onlyShowcase = true)
                }
            }
        }
        SectionTitle("Look")
        SegRow("Animations", "Off: instant changes, no splash and no setup animation", listOf("On", "Off"), if (FlintPrefs.animations(ctx)) 0 else 1, FlintIcons.motion) {
            FlintPrefs.setAnimations(ctx, it == 0)
            changed()
        }
        ToggleRow("Interface sounds", "Small ticks and pops when you move, select or go back", FlintPrefs.uiSounds(ctx)) {
            FlintPrefs.setUiSounds(ctx, it)
            com.swordfish.lemuroid.app.flint.Sounds.reload(ctx)
            changed()
        }
        val snd = com.swordfish.lemuroid.app.flint.Sounds
        if (snd.hearthSetsVolume()) {
            // Hearth's "Sound volume" counts while Hearth is installed, as its look does
            SetByHearthRow("Sound volume", snd.volumeNow(ctx).toString() + "%", FlintIcons.sound)
        } else {
            val now = FlintPrefs.soundVolume(ctx)
            SettingRow("Sound volume", "How loud the menu sounds are next to the games", "$now%", icon = FlintIcons.sound) {
                st.dialog =
                    Dlg.Slider(
                        "Sound volume", 0, 100, now, "%", step = 5,
                        onMove = { snd.tryVolume(it) },
                        onCancel = { snd.reload(ctx) },
                    ) { v ->
                        FlintPrefs.setSoundVolume(ctx, v)
                        snd.reload(ctx)
                        changed()
                    }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------------- playing

@Composable
private fun PlayingPage(st: FlintState) {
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
    Page(st, "Playing") {
        resumed
        // as the guide's Permissions rule: a coal and "Allow in Android settings" while it is off, a lit ember and "On" when allowed
        val allowed = FlintPrefs.notificationsAllowed(ctx)
        SettingRow(
            "Notifications",
            "Shows a running game, tap it to go back",
            icon = FlintIcons.bell,
            focusRequester = first,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.swordfish.lemuroid.app.flint.ui.firelight.FireEmberDot(allowed, com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current)
                    Label(if (allowed) "On" else "Allow in Android settings", size = 15, color = LocalPal.current.sub, maxLines = 1)
                }
            },
        ) {
            runCatching {
                ctx.startActivity(
                    android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
        SettingRow("Cores and BIOS", "Which core each system uses, and the BIOS files Cauldron found", icon = FlintIcons.chip) { st.open(Screen.Cores) }
        val shaderKey = ctx.getString(R.string.pref_key_shader_filter)
        val values = ctx.resources.getStringArray(R.array.pref_key_shader_filter_values).toList()
        val names = ctx.resources.getStringArray(R.array.pref_key_shader_filter_display_names).toList()
        val cur = values.indexOf(FlintPrefs.string(ctx, shaderKey, "auto")).coerceAtLeast(0)
        if (names.size <= 5) {
            SegRow("Default shader", "Each game can have its own from its sheet", names, cur, FlintIcons.display) {
                FlintPrefs.setString(ctx, shaderKey, values[it])
                changed()
            }
        } else {
            SettingRow("Default shader", "Each game can have its own from its sheet", names.getOrElse(cur) { "" }, icon = FlintIcons.display) {
                st.dialog =
                    Dlg.Pick("Default shader", names, cur) {
                        FlintPrefs.setString(ctx, shaderKey, values[it])
                        changed()
                    }
            }
        }
        val autoKey = ctx.getString(R.string.pref_key_autosave)
        ToggleRow("Auto save when you leave a game", "Into the auto save, next to the four save slots", FlintPrefs.bool(ctx, autoKey, true)) {
            FlintPrefs.setBool(ctx, autoKey, it)
            changed()
        }
        SegRow("Starting a saved game", "What A does when a game has an auto save", listOf("Ask", "Continue", "Start fresh"), FlintPrefs.resumeMode(ctx), FlintIcons.autosave) {
            FlintPrefs.setResumeMode(ctx, it)
            changed()
        }
        val speeds = listOf(2, 3, 4, 8)
        SegRow("Fast forward speed", null, listOf("2×", "3×", "4×", "Max"), speeds.indexOf(FlintPrefs.int(ctx, "flint_ff_speed", 3)).coerceAtLeast(0), FlintIcons.fastForward) {
            FlintPrefs.setInt(ctx, "flint_ff_speed", speeds[it])
            changed()
        }
        ToggleRow("Save when leaving the app", "Also when the screen turns off, so an empty battery loses nothing", FlintPrefs.backgroundSave(ctx)) {
            FlintPrefs.setBackgroundSave(ctx, it)
            changed()
        }
        SettingRow("Advanced", "HD mode, low-latency audio, loading screen", icon = FlintIcons.layers) { st.open(Screen.Settings(SettingsPage.ADVANCED)) }
    }
}

@Composable
private fun AdvancedPage(st: FlintState) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val first = rememberAutoFocus()

    @Composable
    fun toggle(
        title: String,
        sub: String?,
        id: Int,
        default: Boolean,
        fr: FocusRequester? = null,
    ) {
        val key = ctx.getString(id)
        ToggleRow(title, sub, FlintPrefs.bool(ctx, key, default), fr) {
            FlintPrefs.setBool(ctx, key, it)
            changed()
        }
    }
    Page(st, "Advanced") {
        toggle("HD mode", "Sharper picture for 3D systems, needs more power", R.string.pref_key_hd_mode, false, first)
        toggle("Low-latency audio", "Less delay, can crackle on some devices", R.string.pref_key_low_latency_audio, false)
        toggle("Open games directly", "Skip the loading screen when a game is ready", R.string.pref_key_allow_direct_game_load, true)
    }
}

// ------------------------------------------------------------------------------------------------------- controls

@Composable
private fun ControlsPage(st: FlintState) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val first = rememberAutoFocus()
    Page(st, "Controls") {
        // Auto: hints and wording follow whether a controller is found (built in, connected, or a button pressed)
        SegRow(
            "Controller",
            when (FlintPrefs.controllerMode(ctx)) {
                1 -> "Always show button hints and button names"
                2 -> "Touch only: no button hints"
                else -> "Auto: button hints when a controller is found"
            },
            listOf("Auto", "On", "Off"),
            FlintPrefs.controllerMode(ctx),
        ) {
            FlintPrefs.setControllerMode(ctx, it)
            SettingsVersion.value++
        }
        HearthButtonsRow(first) { changed() }
        // two rows, like Hearth: the layout, and learning it from a button press
        if (hearthSetsButtons(ctx)) {
            val locked: () -> Unit = { st.say("Set by Hearth. Turn off Use Hearth's button layout to choose it here") }
            SetByHearthRow("Button layout", confirmText(ctx), FlintIcons.confirm, locked)
            SetByHearthRow("Learn the confirm button", null, FlintIcons.learn, locked)
        } else {
            SegRow("Button layout", confirmText(ctx), listOf("Standard", "Swapped"), if (FlintPrefs.nintendoLayout(ctx)) 1 else 0, FlintIcons.confirm) {
                chooseConfirm(ctx, it == 1)
                changed()
            }
            SettingRow("Learn the confirm button", "Press the button you use to confirm", icon = FlintIcons.learn) {
                st.dialog = Dlg.Info("Press the confirm button", "Press the button you want to confirm with in Cauldron's menus.")
                com.swordfish.lemuroid.app.flint.ConfirmLearn.onKey = { code ->
                    chooseConfirm(ctx, code == KeyEvent.KEYCODE_BUTTON_B)
                    st.dialog = null
                    st.say(confirmText(ctx) + " now")
                    changed()
                }
            }
        }
        SettingRow("Controllers and shortcuts", "What is connected, a button test, the mapping and shortcuts", icon = FlintIcons.pad) { st.open(Screen.Settings(SettingsPage.CONTROLLERS)) }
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
        SectionTitle("On-screen controls")
        val modes = listOf("auto", "always", "never")
        SegRow(
            "On-screen controls",
            "Auto hides them while a controller is connected",
            listOf("Auto", "Show", "Hide"),
            modes.indexOf(FlintPrefs.touchMode(ctx)).coerceAtLeast(0),
            FlintIcons.touch,
        ) {
            FlintPrefs.setTouchMode(ctx, modes[it])
            changed()
        }
        val n = com.swordfish.lemuroid.app.flint.PadLayouts.savedCount(ctx)
        SettingRow(
            "On-screen layouts",
            if (n == 0) "Edit them in a game: pause, Controls, Edit on-screen layout" else "$n changed. Pick to put them all back to the default",
            if (n == 0) null else n.toString(),
            icon = FlintIcons.edit,
        ) {
            if (n > 0) {
                st.dialog =
                    Dlg.Confirm("Reset all on-screen layouts?", "Every system and game goes back to the default layout.", "Reset", danger = true) {
                        com.swordfish.lemuroid.app.flint.PadLayouts.resetAll(ctx)
                        changed()
                    }
            }
        }
        val k = ctx.getString(R.string.pref_key_haptic_feedback_mode)
        val v = ctx.resources.getStringArray(R.array.pref_key_haptic_feedback_mode_values).toList()
        val names = ctx.resources.getStringArray(R.array.pref_key_haptic_feedback_mode_display_names).toList()
        SegRow("On-screen vibration", null, names, v.indexOf(FlintPrefs.string(ctx, k, "press")).coerceAtLeast(0), FlintIcons.rumble) {
            FlintPrefs.setString(ctx, k, v[it])
            changed()
        }
    }
}

@Composable
private fun ControllersPage(st: FlintState) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val devices by remember { st.inputDevices.getDistinctGamePadsObservable() }.collectAsState(initial = emptyList())
    val bindingsOf by remember { st.inputDevices.getInputBindingsObservable() }.collectAsState(initial = null)
    val shortcuts by remember { st.inputDevices.getGameShortcutsObservable() }.collectAsState(initial = emptyMap())
    var open by remember { mutableStateOf<InputDevice?>(null) }
    var testing by remember { mutableStateOf(false) }
    val first = rememberAutoFocus(devices.size)
    Page(st, "Controllers") {
        if (testing) {
            ButtonTest { testing = false }
            return@Page
        }
        if (devices.isEmpty()) SubLabel("No controller found. Built-in controls count as one once Android reports them.", Modifier.padding(6.dp), 14, 3)
        devices.forEachIndexed { i, device ->
            val key = InputDeviceManager.computeEnabledGamePadPreference(device)
            val enabled = FlintPrefs.bool(ctx, key, device.getLemuroidInputDevice().isEnabledByDefault(ctx))
            ToggleRow(device.name, "Use this controller in games", enabled, if (i == 0) first else null) {
                FlintPrefs.setBool(ctx, key, it)
                changed()
            }
            SettingRow("Buttons of " + device.name, if (open == device) "Pick a button to change it" else "Change which button does what", icon = FlintIcons.pad) {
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
            val sc = shortcuts[device].orEmpty().filter { it.type in device.getLemuroidInputDevice().getSupportedShortcuts() }
            sc.forEach { s ->
                SettingRow("Shortcut: " + s.type.displayName(), null, s.name, icon = FlintIcons.shortcuts) {
                    ctx.startActivity(
                        Intent(ctx, GamePadShortcutBindingActivity::class.java).apply {
                            putExtra(ShortcutBindingUpdater.REQUEST_DEVICE, device)
                            putExtra(ShortcutBindingUpdater.REQUEST_SHORTCUT_TYPE, s.type.name)
                        },
                    )
                }
            }
        }
        SettingRow("Test buttons", "See every press, find a button that sticks", icon = FlintIcons.test, focusRequester = if (devices.isEmpty()) first else null) { testing = true }
        SettingRow("Reset all button mappings", "Every controller goes back to its default buttons", icon = FlintIcons.restart) {
            st.dialog =
                Dlg.Confirm("Reset all button mappings?", "Every controller goes back to its default buttons.", "Reset", danger = true) {
                    st.scope.launch {
                        st.inputDevices.resetAllBindings()
                        st.say("Button mappings reset")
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
        Label("Press any button", size = 18, weight = FontWeight.SemiBold)
        SubLabel("Each press shows here, newest first. Press B twice quickly to leave.", size = 14)
        last.forEachIndexed { i, s -> Label(s, size = if (i == 0) 22 else 15, color = if (i == 0) p.accent else p.sub) }
    }
}

// --------------------------------------------------------------------------------------------------------- system

@Composable
private fun SystemPage(st: FlintState) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val first = rememberAutoFocus()
    Page(st, "System") {
        val u = st.update
        if (u != null) {
            SettingRow("Cauldron " + u.version + " is ready", "You have " + com.swordfish.lemuroid.BuildConfig.VERSION_NAME + " · from GitHub", "Update", icon = FlintIcons.download, focusRequester = first) {
                com.swordfish.lemuroid.app.flint.Updates.open(ctx, u)
            }
        } else {
            SettingRow("Check for updates", "This is Cauldron " + com.swordfish.lemuroid.app.flint.Updates.NAMED_VERSION, "Check now", icon = FlintIcons.sync, focusRequester = first) { st.checkUpdate(true) }
        }
        ToggleRow("Check once a day", "A note appears when a new Cauldron is out", FlintPrefs.autoUpdateCheck(ctx)) {
            FlintPrefs.setAutoUpdateCheck(ctx, it)
            changed()
        }
        ToggleRow("Include pre-releases", "Release candidates and betas, before the release", FlintPrefs.includePrereleases(ctx)) {
            FlintPrefs.setIncludePrereleases(ctx, it)
            changed()
        }
        SettingRow("Update cores", "Gets the newest build of every core that is downloaded", icon = FlintIcons.chip) { updateCores(st) }
        SettingRow("Back up", "Settings, keys, playtime and on-screen layouts to a file you pick", icon = FlintIcons.backup) { st.backUp() }
        SettingRow("Restore", "From a Cauldron backup file", icon = FlintIcons.restore) { st.restore() }
        SettingRow("About Cauldron", "Based on Lemuroid · GPLv3 · licenses", icon = FlintIcons.flint) {
            st.dialog =
                Dlg.Info(
                    "Cauldron " + com.swordfish.lemuroid.app.flint.Updates.NAMED_VERSION,
                    "The emulator for Hearth. Copyright (C) 2026 Paul Ghimboasa (Rob's Retro Room). " +
                        "Based on Lemuroid (github.com/Swordfish90/Lemuroid), copyright Filippo Scognamiglio and contributors, and Retrograde, " +
                        "with LibretroDroid and the libretro cores.\n\nCauldron is free software under the GNU General Public License v3: you may share and change it under its terms. " +
                        "It comes with ABSOLUTELY NO WARRANTY. Every core keeps its own license; some are for non-commercial use only.\n\n" +
                        "Source code: github.com/" + com.swordfish.lemuroid.app.flint.Updates.REPO,
                )
        }
        // closing the popup puts the focus back on this row
        val licences = remember { FocusRequester() }
        val wasOpen = remember { booleanArrayOf(false) }
        LaunchedEffect(st.dialog) {
            if (st.dialog == Dlg.Licences) {
                wasOpen[0] = true
            } else if (wasOpen[0]) {
                wasOpen[0] = false
                delay(80)
                runCatching { licences.requestFocus() }
            }
        }
        SettingRow("Licences", "The full licence text and notices", icon = FlintIcons.licences, focusRequester = licences) { st.dialog = Dlg.Licences }
        SettingRow("Show the tour", "The short tour from after the setup: systems, games, playing", icon = FlintIcons.tour) {
            st.replace(Screen.Library)
            st.tour = 0
        }
        SettingRow("Run the setup again", icon = FlintIcons.tune) { st.open(Screen.Setup) }
        // the same diagnostic line as Hearth's: how this screen is laid out (no icon: it is information, not a setting)
        val scr = LocalScreenSize.current
        val mode = FlintPrefs.controllerMode(ctx)
        val pad = com.swordfish.lemuroid.app.flint.Controller
        SettingRow(
            "Screen",
            "${scr.width.value.roundToInt()} x ${scr.height.value.roundToInt()} units, " +
                (if (LocalCompact.current) "compact" else "wide") + " layout" + (if (upright()) ", upright" else "") + " · " +
                when {
                    mode == 1 -> "controller set to On"
                    mode == 2 -> "controller set to Off"
                    pad.inUse -> "controller in use (" + (pad.source ?: "unknown device") + ")"
                    else -> "controller not detected"
                } + " · spec " + ScaleSpec.VERSION,
        ) {}
        // for testing every layout on one device: draws the app in a box of that many units
        val sim = FlintPrefs.simScreen(ctx)
        SettingRow("Simulate screen", "Experimental, for testing layouts. The game picture and on-screen controls are not simulated", SIM_SCREENS.getOrNull(sim)?.first ?: "Real screen") {
            st.dialog =
                Dlg.Pick("Simulate screen", SIM_SCREENS.map { it.first }, sim) { i ->
                    FlintPrefs.setSimScreen(ctx, i)
                    SettingsVersion.value++
                }
        }
    }
}

private fun updateCores(st: FlintState) {
    val ctx = st.context
    st.scope.launch {
        st.activity = "Updating cores"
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
        st.activity = null
        st.say(r.map { "Updated $it cores" }.getOrElse { "Could not update the cores: " + (it.message ?: "error") })
    }
}

// --------------------------------------------------------------------------------------------------------- search

private class Entry(val title: String, val where: String, val page: Int)

private val entries =
    listOf(
        Entry("Games folder", "Library", SettingsPage.LIBRARY),
        Entry("Look for new games", "Library", SettingsPage.LIBRARY),
        Entry("Import from Hearth", "Library", SettingsPage.IMPORT),
        Entry("Make Hearth's folder layout", "Library", SettingsPage.LIBRARY),
        Entry("Get missing artwork", "Library", SettingsPage.LIBRARY),
        Entry("Scraper keys", "Library", SettingsPage.LIBRARY),
        Entry("Preferred source", "Library, Artwork", SettingsPage.LIBRARY),
        Entry("Try the other sources", "Library, Artwork", SettingsPage.LIBRARY),
        Entry("Where details come from", "Library, Details", SettingsPage.LIBRARY),
        Entry("Replace existing", "Library", SettingsPage.LIBRARY),
        Entry("Cover shape", "Library", SettingsPage.LIBRARY),
        Entry("Titles on covers", "Library", SettingsPage.LIBRARY),
        Entry("Hidden games", "Library", SettingsPage.LIBRARY),
        Entry("Connect Hearth", "Hearth", SettingsPage.HEARTH),
        Entry("Use Hearth's look", "Hearth", SettingsPage.HEARTH),
        Entry("Share favorites and hidden games", "Hearth", SettingsPage.HEARTH),
        Entry("Use Hearth's button layout", "Hearth", SettingsPage.HEARTH),
        Entry("Theme", "Look and sound", SettingsPage.LOOK),
        Entry("Accent", "Look and sound", SettingsPage.LOOK),
        Entry("Library style", "Look and sound", SettingsPage.LOOK),
        Entry("Showcase", "Look and sound, Library style", SettingsPage.LOOK),
        Entry("Open the game page first", "Look and sound", SettingsPage.LOOK),
        Entry("Background blur", "Look and sound", SettingsPage.LOOK),
        Entry("Pictures for Showcase", "Look and sound", SettingsPage.LOOK),
        Entry("Animations", "Look and sound", SettingsPage.LOOK),
        Entry("Copy the pictures log", "Library", SettingsPage.LIBRARY),
        Entry("Interface sounds", "Look and sound", SettingsPage.LOOK),
        Entry("Sound volume", "Look and sound", SettingsPage.LOOK),
        Entry("Cores and BIOS", "Playing", SettingsPage.PLAYING),
        Entry("Default shader", "Playing", SettingsPage.PLAYING),
        Entry("Auto save", "Playing", SettingsPage.PLAYING),
        Entry("Starting a saved game", "Playing", SettingsPage.PLAYING),
        Entry("Fast forward speed", "Playing", SettingsPage.PLAYING),
        Entry("Save when leaving the app", "Playing", SettingsPage.PLAYING),
        Entry("HD mode", "Playing, Advanced", SettingsPage.ADVANCED),
        Entry("Low-latency audio", "Playing, Advanced", SettingsPage.ADVANCED),
        Entry("Open games directly", "Playing, Advanced", SettingsPage.ADVANCED),
        Entry("Match Hearth", "Look and sound", SettingsPage.LOOK),
        Entry("Use Hearth's button layout", "Controls", SettingsPage.CONTROLS),
        Entry("Button layout", "Controls", SettingsPage.CONTROLS),
        Entry("Learn the confirm button", "Controls", SettingsPage.CONTROLS),
        Entry("Controllers and shortcuts", "Controls", SettingsPage.CONTROLLERS),
        Entry("Test buttons", "Controls, Controllers", SettingsPage.CONTROLLERS),
        Entry("Rumble", "Controls", SettingsPage.CONTROLS),
        Entry("On-screen controls", "Controls", SettingsPage.CONTROLS),
        Entry("On-screen layouts", "Controls", SettingsPage.CONTROLS),
        Entry("On-screen vibration", "Controls", SettingsPage.CONTROLS),
        Entry("Check for updates", "System", SettingsPage.SYSTEM),
        Entry("Update cores", "System", SettingsPage.SYSTEM),
        Entry("Back up", "System", SettingsPage.SYSTEM),
        Entry("Restore", "System", SettingsPage.SYSTEM),
        Entry("About Cauldron", "System", SettingsPage.SYSTEM),
        Entry("Licences", "System", SettingsPage.SYSTEM),
        Entry("Show the tour", "System", SettingsPage.SYSTEM),
        Entry("Simulate screen", "System", SettingsPage.SYSTEM),
        Entry("Screen", "System", SettingsPage.SYSTEM),
        Entry("Controller", "Controls", SettingsPage.CONTROLS),
        Entry("Run the setup again", "System", SettingsPage.SYSTEM),
    )

@Composable
private fun SettingsSearch(st: FlintState) {
    val p = LocalPal.current
    var q by remember { mutableStateOf("") }
    val results = remember(q) { if (q.isBlank()) emptyList() else entries.filter { it.title.contains(q.trim(), true) || it.where.contains(q.trim(), true) } }
    // the phone's own keyboard only on a narrow screen without a controller (as in Search)
    val compact = LocalCompact.current && !LocalController.current
    Frame("Search settings", listOf("A" to "Type or open", "X" to "Delete", "Y" to "Space", "B" to "Back")) {
        val wideKeys = LocalScreenSize.current.width >= 800.dp
        val keys = @Composable { mod: Modifier ->
            Column(mod) {
                SearchField(q, "Type a setting")
                Spacer(Modifier.size(6.dp))
                HearthKeyboard(onType = { q += it }, onDelete = { q = q.dropLast(1) }, onClear = { q = "" }, small = !wideKeys)
            }
        }
        val list = @Composable { mod: Modifier ->
            Column(mod.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (compact) {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.surface).padding(14.dp)) {
                        if (q.isEmpty()) Label("Type a setting", size = 18, color = p.sub)
                        BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = p.text, fontSize = 18.sp), cursorBrush = SolidColor(p.accent), modifier = Modifier.fillMaxWidth())
                    }
                }
                if (q.isBlank()) {
                    SubLabel(if (compact) "Type a setting above." else "Pick letters with the keys. Matching settings show up here.", Modifier.padding(8.dp), 15, 3)
                } else if (results.isEmpty()) {
                    SubLabel("No setting matches \"$q\".", Modifier.padding(8.dp), 15)
                } else {
                    results.forEach { e -> SettingRow(e.title, e.where) { st.open(Screen.Settings(e.page)) } }
                }
            }
        }
        if (!compact && upright()) {
            // held upright with a controller: the matching settings under the keys, as in Search
            Column(Modifier.fillMaxSize().padding(horizontal = sidePad()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { keys(Modifier) }
                list(Modifier.weight(1f).fillMaxWidth())
            }
        } else {
            Row(Modifier.fillMaxSize().padding(horizontal = sidePad()), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                if (!compact) keys(Modifier.width(if (wideKeys) 400.dp else 318.dp))
                list(Modifier.weight(1f))
            }
        }
    }
}
