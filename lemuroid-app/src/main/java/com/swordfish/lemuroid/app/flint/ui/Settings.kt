package com.swordfish.lemuroid.app.flint.ui

import android.content.Intent
import android.view.InputDevice
import android.view.KeyEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.BuildConfig
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.Pad
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.flint.Scrapers
import com.swordfish.lemuroid.app.mobile.feature.input.GamePadBindingActivity
import com.swordfish.lemuroid.app.mobile.feature.input.GamePadShortcutBindingActivity
import com.swordfish.lemuroid.app.shared.input.InputBindingUpdater
import com.swordfish.lemuroid.app.shared.input.InputDeviceManager
import com.swordfish.lemuroid.app.shared.input.InputKey
import com.swordfish.lemuroid.app.shared.input.lemuroiddevice.getLemuroidInputDevice
import com.swordfish.lemuroid.app.shared.input.ShortcutBindingUpdater
import kotlinx.coroutines.launch

private val tabNames = listOf("Library", "Appearance", "Emulation", "Controls", "System")

@Composable
fun SettingsScreen(
    st: FlintState,
    startTab: Int,
) {
    var tab by remember { mutableIntStateOf(startTab.coerceIn(0, tabNames.size - 1)) }
    val changed: () -> Unit = { SettingsVersion.value++ }
    PadEffect(enabled = st.dialog == null) {
        when (it) {
            Pad.L1 -> tab = (tab - 1 + tabNames.size) % tabNames.size
            Pad.R1 -> tab = (tab + 1) % tabNames.size
            else -> {}
        }
    }
    Frame(
        "Settings",
        listOf("A" to "Change", "B" to "Back"),
        headerCenter = {
            androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Label("Settings", size = 24, weight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            }
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            androidx.compose.foundation.layout.Row(
                Modifier.padding(horizontal = sidePad()),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!LocalCompact.current) HintKey("L1")
                Segmented(tabNames, tab, Modifier.weight(1f, fill = false)) { tab = it }
                if (!LocalCompact.current) HintKey("R1")
            }
            val first = rememberAutoFocus(tab)
            val ctx = LocalContext.current
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = sidePad(), vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (tab) {
                    0 -> library(st, first, changed)
                    1 -> appearance(st, first, changed)
                    2 -> emulation(st, first, changed, ctx)
                    3 -> controls(st, first, changed)
                    else -> system(st, first, changed)
                }
            }
        }
    }
}

private fun LazyListScope.library(
    st: FlintState,
    first: androidx.compose.ui.focus.FocusRequester,
    changed: () -> Unit,
) {
    val ctx = st.context
    row { SectionTitle("Games") }
    row {
        SettingRow(
            "Game folder",
            "One folder per system inside it, like Hearth/roms. Shared with Hearth",
            FolderActions.currentFolder(st) ?: "Not set",
            icon = FlintIcons.folder,
            focusRequester = first,
        ) { FolderActions.chooseFolder(st) }
    }
    row { SettingRow("Use Hearth's folders", "Opens the picker at Hearth/roms. Tap Use this folder", icon = FlintIcons.folder) { FolderActions.useHearthFolders(st) } }
    row { SettingRow("Create the Hearth folder structure", "Makes Hearth/roms with one folder per system, like Hearth's setup", icon = FlintIcons.newFolder) { FolderActions.createHearthFolders(st) } }
    row { SettingRow("Rescan games", "Finds new and removed games", icon = FlintIcons.rescan) { FolderActions.rescan(st) } }
    row { SettingRow("Stop scanning", icon = FlintIcons.stop) { FolderActions.stopScan(st) } }
    row {
        ToggleRow("Favorites and hidden games from Hearth", "Read from Hearth's newest backup in Documents/Hearth, each time Flint starts", FlintPrefs.shareWithHearth(ctx)) {
            FlintPrefs.setShareWithHearth(ctx, it)
            if (it && FlintPrefs.hearthFolder(ctx) == null) st.connectHearth { changed() } else if (it) st.applyHearth(announce = true)
            st.hiddenVersion++
            changed()
        }
    }
    row {
        val hidden = (FlintPrefs.hidden(ctx) + FlintPrefs.hearthHidden(ctx)).sorted()
        SettingRow("Hidden games", if (hidden.isEmpty()) "Hide a game with X, Options" else "Pick one to show it again", hidden.size.toString(), icon = FlintIcons.hide) {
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
    row { SectionTitle("Artwork and details") }
    row {
        SettingRow("Take over Hearth's keys", "From a Hearth backup in Documents/Hearth (made with Include API keys on)", icon = FlintIcons.key) {
            st.importHearthBackup { changed() }
        }
    }
    Scrapers.all.filter { it.needsKey() }.forEach { s ->
        row {
            val set = FlintPrefs.key(ctx, s.name).isNotBlank()
            SettingRow(
                s.name + " key",
                keyHelp(s.name),
                icon = FlintIcons.key,
                trailing = { Pill(if (set) "Set" else "Not set", set) },
            ) {
                st.dialog =
                    Dlg.Text(s.name + " key", FlintPrefs.key(ctx, s.name), keyHelp(s.name)) {
                        FlintPrefs.setKey(ctx, s.name, it)
                        changed()
                    }
            }
        }
    }
    row {
        val order = FlintPrefs.scraperOrder(ctx)
        SettingRow("Scraper order", order.joinToString(", "), order.first() + " first", icon = FlintIcons.order) {
            st.dialog =
                Dlg.Pick("Which source goes first?", order, 0) { i ->
                    val picked = order[i]
                    FlintPrefs.setScraperOrder(ctx, listOf(picked) + order.filter { it != picked })
                    changed()
                }
        }
    }
    row {
        ToggleRow("Replace existing", "Also replace covers and details that are already there", FlintPrefs.replaceExisting(ctx)) {
            FlintPrefs.setReplaceExisting(ctx, it)
            changed()
        }
    }
    row {
        ToggleRow("Get artwork after a scan", "New games get a cover and details by themselves", FlintPrefs.autoScrape(ctx)) {
            FlintPrefs.setAutoScrape(ctx, it)
            changed()
        }
    }
    row {
        if (st.scraping()) {
            SettingRow("Stop getting artwork", st.activity, icon = FlintIcons.stop) { st.stopScrape() }
        } else {
            SettingRow("Get missing artwork", "Covers and details from your sources, in the cover shape you chose", icon = FlintIcons.art) { st.scrape() }
        }
    }
}

private fun LazyListScope.appearance(
    st: FlintState,
    first: androidx.compose.ui.focus.FocusRequester,
    changed: () -> Unit,
) {
    val ctx = st.context
    row {
        val connected = FlintPrefs.hearthFolder(ctx) != null
        ToggleRow(
            "Follow Hearth",
            "Theme, accent colour and sounds come from Hearth's newest backup" + if (connected) "" else ". Asks for the Documents/Hearth folder once",
            FlintPrefs.followHearth(ctx),
            first,
        ) {
            FlintPrefs.setFollowHearth(ctx, it)
            if (it && !connected) st.connectHearth { changed() } else if (it) st.applyHearth(announce = true)
            changed()
        }
    }
    row {
        val names = listOf("Dark", "Light", "Black (AMOLED)")
        SettingRow("Theme", "Dark grey, off-white or pure black, like Hearth", names[FlintPrefs.theme(ctx)], icon = FlintIcons.theme) {
            st.dialog =
                Dlg.Pick("Theme", names, FlintPrefs.theme(ctx)) {
                    FlintPrefs.setTheme(ctx, it)
                    ThemeVersion.value++
                    changed()
                }
        }
    }
    row {
        SettingRow("Accent colour", "The accent colours from Hearth", accentNames[FlintPrefs.accent(ctx).coerceIn(0, accentNames.size - 1)], icon = FlintIcons.drop) {
            st.dialog =
                Dlg.Pick("Accent colour", accentNames, FlintPrefs.accent(ctx)) {
                    FlintPrefs.setAccent(ctx, it)
                    ThemeVersion.value++
                    changed()
                }
        }
    }
    row { SectionTitle("Library") }
    row {
        val shapes = FlintPrefs.coverRatios
        val cur = shapes.indexOf(FlintPrefs.coverRatio(ctx)).coerceAtLeast(0)
        SettingRow("Cover shape", "Same shapes as Hearth. New covers are fetched in this shape", shapes[cur], icon = FlintIcons.cover) {
            st.dialog =
                Dlg.Pick("Cover shape", listOf("2:3 (SteamGridDB, tall)", "3:4 (box art)", "1:1 (square)", "16:9 (wide)"), cur) {
                    FlintPrefs.setCoverRatio(ctx, shapes[it])
                    ThemeVersion.value++
                    changed()
                }
        }
    }
    row {
        val names = listOf("On the selected cover", "On all covers", "None")
        SettingRow("Titles on covers", null, names[FlintPrefs.coverTitles(ctx)], icon = FlintIcons.label) {
            st.dialog =
                Dlg.Pick("Titles on covers", names, FlintPrefs.coverTitles(ctx)) {
                    FlintPrefs.setCoverTitles(ctx, it)
                    ThemeVersion.value++
                    changed()
                }
        }
    }
    row { SectionTitle("Motion") }
    row {
        ToggleRow("Animations", "Short and simple. Off: instant changes, no splash and no setup animation", FlintPrefs.animations(ctx)) {
            FlintPrefs.setAnimations(ctx, it)
            changed()
        }
    }
    row { SectionTitle("Sound") }
    row {
        ToggleRow("Interface sounds", "Soft ticks when you move, select or go back. They follow your system volume", FlintPrefs.uiSounds(ctx)) {
            FlintPrefs.setUiSounds(ctx, it)
            com.swordfish.lemuroid.app.flint.Sounds.reload(ctx)
            changed()
        }
    }
    row {
        val names = listOf("Ember wood (default)", "Hearth glow", "Chime")
        SettingRow(
            "Sound style",
            "Ember wood: soft knocks with a faint crackle. Hearth glow: warm, rounded tones. Chime: airy bell tones",
            names[FlintPrefs.soundStyle(ctx)].removeSuffix(" (default)"),
            icon = FlintIcons.soundStyle,
        ) {
            st.dialog =
                Dlg.Pick("Sound style", names, FlintPrefs.soundStyle(ctx)) {
                    FlintPrefs.setSoundStyle(ctx, it)
                    com.swordfish.lemuroid.app.flint.Sounds.reload(ctx)
                    com.swordfish.lemuroid.app.flint.Sounds.select()
                    changed()
                }
        }
    }
}

private fun keyHelp(name: String) =
    when (name) {
        "SteamGridDB" -> "Covers in 2:3. Free key at steamgriddb.com, Preferences, API"
        "TheGamesDB" -> "Covers, descriptions and details"
        "IGDB" -> "Covers and details. Enter clientId:clientSecret of a free Twitch app"
        "ScreenScraper" -> "Covers and details. Enter devid|devpassword|user|password"
        else -> "Covers, no key needed. Works best with standard file names"
    }

private fun LazyListScope.emulation(
    st: FlintState,
    first: androidx.compose.ui.focus.FocusRequester,
    changed: () -> Unit,
    ctx: android.content.Context,
) {
    fun key(id: Int) = ctx.getString(id)
    fun toggle(
        title: String,
        sub: String?,
        id: Int,
        default: Boolean,
    ) {
        row {
            ToggleRow(title, sub, FlintPrefs.bool(ctx, key(id), default)) {
                FlintPrefs.setBool(ctx, key(id), it)
                changed()
            }
        }
    }

    fun list(
        title: String,
        sub: String?,
        id: Int,
        values: Int,
        names: Int,
        default: String,
    ) {
        row {
            val v = ctx.resources.getStringArray(values).toList()
            val n = ctx.resources.getStringArray(names).toList()
            val cur = v.indexOf(FlintPrefs.string(ctx, key(id), default)).coerceAtLeast(0)
            SettingRow(title, sub, n.getOrElse(cur) { "" }) {
                st.dialog =
                    Dlg.Pick(title, n, cur) {
                        FlintPrefs.setString(ctx, key(id), v[it])
                        changed()
                    }
            }
        }
    }
    row { SectionTitle("Cores per system") }
    row { CoresList(st, first) }
    row { SectionTitle("Picture") }
    list("Shader", "Default for every game. A game can have its own under Game settings", R.string.pref_key_shader_filter, R.array.pref_key_shader_filter_values, R.array.pref_key_shader_filter_display_names, "auto")
    toggle("HD mode", "Sharper picture for 3D systems, needs more power", R.string.pref_key_hd_mode, false)
    list("Picture position", "Where the picture sits on tall screens", R.string.pref_key_viewport_alignment, R.array.pref_key_viewport_alignment_values, R.array.pref_key_viewport_alignment_display_names, "center")
    toggle("Hide the system bars", null, R.string.pref_key_enable_immersive_mode, false)
    row { SectionTitle("Speed and sound") }
    row {
        val speeds = listOf(2, 3, 4, 8)
        val names = listOf("2×", "3×", "4×", "Max")
        val cur = speeds.indexOf(FlintPrefs.int(ctx, "flint_ff_speed", 3)).coerceAtLeast(0)
        SettingRow("Fast forward speed", "Turn fast forward on in the game menu or with your shortcut", names[cur], icon = FlintIcons.fastForward) {
            st.dialog =
                Dlg.Pick("Fast forward speed", names, cur) {
                    FlintPrefs.setInt(ctx, "flint_ff_speed", speeds[it])
                    changed()
                }
        }
    }
    toggle("Open games directly", "Skip the loading screen when a game is ready", R.string.pref_key_allow_direct_game_load, true)
    toggle("Low latency audio", "Less delay, can crackle on some devices", R.string.pref_key_low_latency_audio, false)
}

private fun LazyListScope.controls(
    st: FlintState,
    first: androidx.compose.ui.focus.FocusRequester,
    changed: () -> Unit,
) {
    val ctx = st.context
    row { SectionTitle("Controller") }
    row {
        val names = listOf("Standard: the button labeled A confirms", "Swapped: the button labeled B confirms")
        val i = if (FlintPrefs.nintendoLayout(ctx)) 1 else 0
        SettingRow(
            "Button layout",
            "Which button confirms. If the wrong one does, switch this or use Learn the confirm button",
            if (i == 1) "Swapped" else "Standard",
            icon = FlintIcons.confirm,
            focusRequester = first,
        ) {
            st.dialog =
                Dlg.Pick("Button layout", names, i) {
                    FlintPrefs.setNintendoLayout(ctx, it == 1)
                    changed()
                }
        }
    }
    row {
        SettingRow("Learn the confirm button", "Press the button that should confirm and Flint sets the layout", "Start", icon = FlintIcons.learn) {
            st.dialog = Dlg.Info("Press the confirm button", "Press the button you want to confirm with in Flint's menus.")
            com.swordfish.lemuroid.app.flint.ConfirmLearn.onKey = { code ->
                FlintPrefs.setNintendoLayout(ctx, code == android.view.KeyEvent.KEYCODE_BUTTON_B)
                st.dialog = null
                st.say(if (code == android.view.KeyEvent.KEYCODE_BUTTON_B) "The button labeled B confirms now" else "The button labeled A confirms now")
                changed()
            }
        }
    }
    row {
        ToggleRow("Rumble", "Controllers that support it", FlintPrefs.bool(ctx, ctx.getString(R.string.pref_key_enable_rumble), false)) {
            FlintPrefs.setBool(ctx, ctx.getString(R.string.pref_key_enable_rumble), it)
            changed()
        }
    }
    row {
        ToggleRow("Rumble on this device", null, FlintPrefs.bool(ctx, ctx.getString(R.string.pref_key_enable_device_rumble), false)) {
            FlintPrefs.setBool(ctx, ctx.getString(R.string.pref_key_enable_device_rumble), it)
            changed()
        }
    }
    row { SectionTitle("On-screen controller") }
    row {
        val modes = listOf("auto", "always", "never")
        val names = listOf("Auto: only when no controller is connected", "Always show", "Never show")
        val cur = modes.indexOf(FlintPrefs.touchMode(ctx)).coerceAtLeast(0)
        SettingRow("Show it", names[cur].substringBefore(':'), listOf("Auto", "Always", "Never")[cur], icon = FlintIcons.touch) {
            st.dialog =
                Dlg.Pick("On-screen controller", names, cur) {
                    FlintPrefs.setTouchMode(ctx, modes[it])
                    changed()
                }
        }
    }
    row {
        SettingRow("Edit layout", "Move, resize and fade the buttons: in a game, open the menu, Controls, Edit on-screen controller", icon = FlintIcons.edit) {}
    }
    row {
        val k = ctx.getString(R.string.pref_key_haptic_feedback_mode)
        val v = ctx.resources.getStringArray(R.array.pref_key_haptic_feedback_mode_values).toList()
        val n = ctx.resources.getStringArray(R.array.pref_key_haptic_feedback_mode_display_names).toList()
        val cur = v.indexOf(FlintPrefs.string(ctx, k, "press")).coerceAtLeast(0)
        SettingRow("Vibration of touch controls", null, n.getOrElse(cur) { "" }, icon = FlintIcons.rumble) {
            st.dialog =
                Dlg.Pick("Vibration of touch controls", n, cur) {
                    FlintPrefs.setString(ctx, k, v[it])
                    changed()
                }
        }
    }
    row { SectionTitle("Controllers and shortcuts") }
    row { ControllersBlock(st, changed) }
}

private fun LazyListScope.system(
    st: FlintState,
    first: androidx.compose.ui.focus.FocusRequester,
    changed: () -> Unit,
) {
    val ctx = st.context
    row { SectionTitle("Saves") }
    row {
        val k = ctx.getString(R.string.pref_key_autosave)
        ToggleRow("Auto save when you leave a game", "Into the auto save slot, next to the four save slots", FlintPrefs.bool(ctx, k, true), first) {
            FlintPrefs.setBool(ctx, k, it)
            changed()
        }
    }
    row {
        val names = listOf("Ask", "Always", "Never")
        SettingRow("Continue where you left off", "When a game has an auto save: ask, always continue, or always start fresh", names[FlintPrefs.resumeMode(ctx)], icon = FlintIcons.play) {
            st.dialog =
                Dlg.Pick("Continue where you left off", listOf("Ask each time", "Always continue", "Never, always start fresh"), FlintPrefs.resumeMode(ctx)) {
                    FlintPrefs.setResumeMode(ctx, it)
                    changed()
                }
        }
    }
    row {
        ToggleRow("Save in the background", "Saves when the screen turns off or you switch apps, so an empty battery loses nothing", FlintPrefs.backgroundSave(ctx)) {
            FlintPrefs.setBackgroundSave(ctx, it)
            changed()
        }
    }
    row { SectionTitle("Backup") }
    row { SettingRow("Back up", "Settings and scraper keys to a file you pick, for example in Documents/Flint", icon = FlintIcons.backup) { st.backUp() } }
    row { SettingRow("Restore", "From a Flint backup file", icon = FlintIcons.restore) { st.restore() } }
    row { SectionTitle("Updates") }
    row {
        val u = st.update
        SettingRow(
            if (u != null) "Flint " + u.version + " is available" else "Check for Flint updates",
            "This is Flint " + com.swordfish.lemuroid.BuildConfig.VERSION_NAME + ". Updates come from GitHub",
            if (u != null) "Download" else "Check now",
            icon = FlintIcons.sync,
        ) {
            if (u != null) com.swordfish.lemuroid.app.flint.Updates.open(ctx, u) else st.checkUpdate(true)
        }
    }
    row {
        ToggleRow("Check once a day", "A note appears when a new Flint is out", FlintPrefs.autoUpdateCheck(ctx)) {
            FlintPrefs.setAutoUpdateCheck(ctx, it)
            changed()
        }
    }
    row {
        SettingRow("Update the downloaded cores", "Gets the newest build of every core that is downloaded", icon = FlintIcons.chip) {
            st.scope.launch {
                st.activity = "Updating cores"
                val r =
                    runCatching {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            val have = com.swordfish.lemuroid.lib.library.CoreID.values().filter { core ->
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
    }
    row { SectionTitle("About") }
    row {
        SettingRow("Flint " + com.swordfish.lemuroid.BuildConfig.VERSION_NAME, "The emulator for Hearth: pick a game in Hearth, Flint lights it", icon = FlintIcons.flint) {
            st.dialog =
                Dlg.Info(
                    "Credits and license",
                    "Flint is a fork of Lemuroid (github.com/Swordfish90/Lemuroid) by Filippo Scognamiglio and contributors, and uses LibretroDroid and the libretro cores. " +
                        "Like Lemuroid it is free software under the GNU GPL v3. Every core keeps its own license; some are for non-commercial use only. " +
                        "The source is at github.com/paulghimboasa/flint.",
                )
        }
    }
    row { SettingRow("Run the setup again", icon = FlintIcons.tune) { st.open(Screen.Setup) } }
}

@Composable
private fun ControllersBlock(
    st: FlintState,
    changed: () -> Unit,
) {
    val ctx = LocalContext.current
    val devices by remember { st.inputDevices.getDistinctGamePadsObservable() }.collectAsState(initial = emptyList())
    val bindingsOf by remember { st.inputDevices.getInputBindingsObservable() }.collectAsState(initial = null)
    val shortcuts by remember { st.inputDevices.getGameShortcutsObservable() }.collectAsState(initial = emptyMap())
    var open by remember { mutableStateOf<InputDevice?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (devices.isEmpty()) SubLabel("No controller connected. Built-in controls count as one.", Modifier.padding(6.dp))
        devices.forEach { device ->
            val key = InputDeviceManager.computeEnabledGamePadPreference(device)
            val enabled = FlintPrefs.bool(ctx, key, device.getLemuroidInputDevice().isEnabledByDefault(ctx))
            ToggleRow(device.name, "Use this controller in games", enabled) {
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
                shortcuts[device].orEmpty().filter { it.type in device.getLemuroidInputDevice().getSupportedShortcuts() }.forEach { sc ->
                    SettingRow(sc.type.displayName(), null, sc.name, Modifier.padding(start = 24.dp)) {
                        ctx.startActivity(
                            Intent(ctx, GamePadShortcutBindingActivity::class.java).apply {
                                putExtra(ShortcutBindingUpdater.REQUEST_DEVICE, device)
                                putExtra(ShortcutBindingUpdater.REQUEST_SHORTCUT_TYPE, sc.type.name)
                            },
                        )
                    }
                }
            }
        }
        SettingRow("Reset all button mappings", icon = FlintIcons.restart) {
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

/** Bumped after every change, so the rows read their values again. */
private object SettingsVersion {
    var value by mutableIntStateOf(0)
}

private fun LazyListScope.row(content: @Composable () -> Unit) =
    item {
        SettingsVersion.value
        content()
    }
