package com.swordfish.lemuroid.app.flint.ui

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.flint.Pad
import androidx.compose.foundation.layout.size
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity
import com.swordfish.lemuroid.app.mobile.feature.gamemenu.states.GameMenuStatesViewModel
import com.swordfish.lemuroid.app.mobile.feature.gamemenu.tilt.TiltConfigurationMenuEntry
import com.swordfish.lemuroid.app.shared.GameMenuContract
import com.swordfish.lemuroid.app.shared.coreoptions.CoreOptionsPreferenceHelper
import com.swordfish.lemuroid.app.shared.settings.ControllerConfigsManager
import com.swordfish.lemuroid.lib.core.CoreVariablesManager
import com.swordfish.lemuroid.lib.library.GameSystem

/** The pages of the game menu: home, save states, and the settings tabs. B goes back one page, and from the first page back to the game. */
class GameMenuNav {
    var page by mutableStateOf("home")
    var tab by mutableIntStateOf(0)

    fun back(): Boolean {
        if (page == "home") return false
        page = "home"
        return true
    }
}

/** Bumped after a change inside the menu, so the rows show the new value. */
private object MenuVersion {
    var value by mutableIntStateOf(0)
}

private val settingTabs = listOf("Display", "Controls", "Core options", "Speed")

@Composable
fun FlintGameMenu(
    req: GameMenuActivity.GameMenuRequest,
    nav: GameMenuNav,
    saveStates: GameMenuStatesViewModel,
    loadStates: GameMenuStatesViewModel,
    onResult: (Intent.() -> Unit) -> Unit,
    onClose: () -> Unit,
) {
    FlintTheme {
        val p = LocalPal.current
        val ctx = LocalContext.current
        val system = remember(req.game.systemId) { GameSystem.findById(req.game.systemId) }
        val quickSlot = FlintPrefs.quickSlot(ctx)
        PadEffect {
            when (it) {
                Pad.L1 ->
                    if (nav.page == "settings") {
                        nav.tab = (nav.tab - 1 + settingTabs.size) % settingTabs.size
                    } else if (nav.page == "home" && req.coreConfig.statesSupported) {
                        onResult { putExtra(GameMenuContract.RESULT_SAVE, quickSlot) }
                    }
                Pad.R1 ->
                    if (nav.page == "settings") {
                        nav.tab = (nav.tab + 1) % settingTabs.size
                    } else if (nav.page == "home" && req.coreConfig.statesSupported) {
                        onResult { putExtra(GameMenuContract.RESULT_LOAD, quickSlot) }
                    }
                else -> {}
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize().background(Color(0x73000000)).systemBarsPadding()) {
            val compact = maxWidth < 600.dp
            val wide = nav.page != "home"
            val panelWidth = if (compact) maxWidth else if (wide) minOf(maxWidth, 820.dp) else 400.dp
            CompositionLocalProvider(LocalCompact provides compact, LocalBack provides { if (!nav.back()) onClose() }) {
                Column(
                    Modifier.width(panelWidth).fillMaxHeight()
                        .lift(16.dp, RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp))
                        .clip(RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp))
                        .background(p.surface),
                ) {
                    Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Cover(req.game, Modifier.height(64.dp), letterSize = 16)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Label(req.game.displayName(), size = 20, weight = FontWeight.SemiBold, maxLines = 1)
                            val played = playTime(FlintPrefs.playMinutes(ctx, req.game.id))
                            SubLabel(stringResource(system.shortTitleResId) + (if (played != null) " · $played played" else " · " + req.coreConfig.coreID.coreDisplayName), size = 13, maxLines = 1)
                        }
                        if (wide && !compact) StatusBar()
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (nav.page) {
                            "states" -> StatesPage(loadStates, onResult)
                            "settings" -> SettingsPage(req, nav, onResult)
                            "disk" ->
                                LazyColumn(
                                    Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) { diskPage(req, onResult) }
                            else ->
                                LazyColumn(
                                    Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    homePage(req, nav, quickSlot, onResult, onClose)
                                }
                        }
                    }
                    if (!compact) {
                        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.weight(1f))
                            HintItems(
                                when (nav.page) {
                                    "states" -> listOf("A" to "Load", "X" to "Save here", "B" to "Back")
                                    "settings" -> listOf("L1/R1" to "Tab", "A" to "Change", "B" to "Back")
                                    else -> listOf("A" to "Select", "B" to "Resume")
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    value: String? = null,
    danger: Boolean = false,
    first: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val p = LocalPal.current
    val fr = if (first) rememberAutoFocus() else null
    FocusBox(onClick, Modifier.fillMaxWidth().height(46.dp), RoundedCornerShape(50), elevate = false, focusRequester = fr) {
        Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                androidx.compose.material3.Icon(icon, null, tint = if (danger) Danger else p.text, modifier = Modifier.padding(end = 14.dp).width(20.dp))
            }
            Label(label, Modifier.weight(1f), 15, if (danger) Danger else p.text, FontWeight.Medium)
            if (value != null) Label(value, size = 13, color = p.sub)
            if (trailing != null) trailing()
        }
    }
}

private fun LazyListScope.homePage(
    req: GameMenuActivity.GameMenuRequest,
    nav: GameMenuNav,
    quickSlot: Int,
    onResult: (Intent.() -> Unit) -> Unit,
    onClose: () -> Unit,
) {
    item { MenuRow("Resume", FlintIcons.play, first = true) { onClose() } }
    if (req.coreConfig.statesSupported) {
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickButton(Modifier.weight(1f), FlintIcons.save, "Quick save", "Slot ${quickSlot + 1}", "L1") {
                    onResult { putExtra(GameMenuContract.RESULT_SAVE, quickSlot) }
                }
                QuickButton(Modifier.weight(1f), FlintIcons.load, "Quick load", "Slot ${quickSlot + 1}", "R1") {
                    onResult { putExtra(GameMenuContract.RESULT_LOAD, quickSlot) }
                }
            }
        }
        item { MenuRow("Save states", FlintIcons.states) { nav.page = "states" } }
    }
    item {
        MenuRow("Display & shader", FlintIcons.display) {
            nav.tab = 0
            nav.page = "settings"
        }
    }
    item {
        MenuRow("Controls", FlintIcons.pad) {
            nav.tab = 1
            nav.page = "settings"
        }
    }
    if (req.coreOptions.isNotEmpty() || req.advancedCoreOptions.isNotEmpty()) {
        item {
            MenuRow("Core options", FlintIcons.chip, req.coreConfig.coreID.coreDisplayName) {
                nav.tab = 2
                nav.page = "settings"
            }
        }
    }
    item { MenuRow("Restart game", FlintIcons.restart) { onResult { putExtra(GameMenuContract.RESULT_RESET, true) } } }
    if (req.numDisks > 1) item { MenuRow("Swap disc", FlintIcons.disk, "Disc ${req.currentDisk + 1} of ${req.numDisks}") { nav.page = "disk" } }
    item { MenuRow("Screenshot", FlintIcons.camera) { onResult { putExtra(GameMenuContract.RESULT_SCREENSHOT, true) } } }
    item {
        val ctx = LocalContext.current
        MenuRow(if (FlintPrefs.fromHearth(ctx)) "Back to Hearth" else "Back to library", FlintIcons.quit, danger = true) {
            onResult { putExtra(GameMenuContract.RESULT_QUIT, true) }
        }
    }
}

@Composable
private fun QuickButton(
    modifier: Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    sub: String,
    key: String,
    onClick: () -> Unit,
) {
    val p = LocalPal.current
    FocusBox(onClick, modifier.height(54.dp), RoundedCornerShape(12.dp), background = p.surface2, elevate = false) {
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(icon, null, tint = p.text, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Label(title, size = 14, weight = FontWeight.SemiBold)
                Label(sub, size = 12, color = p.sub)
            }
            if (!LocalCompact.current) {
                Box(Modifier.clip(RoundedCornerShape(50)).background(p.bg).padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Label(key, size = 12, weight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** The in-game settings, with the same L1/R1 tab bar as Settings. */
@Composable
private fun SettingsPage(
    req: GameMenuActivity.GameMenuRequest,
    nav: GameMenuNav,
    onResult: (Intent.() -> Unit) -> Unit,
) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!LocalCompact.current) HintKey("L1")
            Segmented(settingTabs, nav.tab, Modifier.weight(1f, fill = false)) { nav.tab = it }
            if (!LocalCompact.current) HintKey("R1")
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            when (nav.tab) {
                0 -> displayPage(ctx)
                1 -> controlsPage(req, ctx, onResult)
                2 ->
                    if (req.coreOptions.isEmpty() && req.advancedCoreOptions.isEmpty()) {
                        item { SubLabel("This core has no options.", Modifier.padding(8.dp), 14) }
                    } else {
                        optionsPage(req, ctx)
                    }
                else -> speedPage(req, ctx, onResult)
            }
        }
    }
}

private fun LazyListScope.speedPage(
    req: GameMenuActivity.GameMenuRequest,
    ctx: android.content.Context,
    onResult: (Intent.() -> Unit) -> Unit,
) {
    if (req.fastForwardSupported) {
        item {
            MenuRow("Fast forward", FlintIcons.fastForward, first = true, trailing = { Switch(req.fastForwardEnabled) }) {
                onResult { putExtra(GameMenuContract.RESULT_ENABLE_FAST_FORWARD, !req.fastForwardEnabled) }
            }
        }
        item {
            MenuVersion.value
            val speeds = listOf(2, 3, 4, 8)
            val names = listOf("2×", "3×", "4×", "Max")
            val cur = speeds.indexOf(FlintPrefs.int(ctx, "flint_ff_speed", 3)).coerceAtLeast(0)
            MenuRow("Fast forward speed", null, names[cur]) {
                FlintPrefs.setInt(ctx, "flint_ff_speed", speeds[(cur + 1) % speeds.size])
                MenuVersion.value++
            }
        }
    }
    item {
        MenuRow("Mute sound", FlintIcons.mute, first = !req.fastForwardSupported, trailing = { Switch(!req.audioEnabled) }) {
            onResult { putExtra(GameMenuContract.RESULT_ENABLE_AUDIO, !req.audioEnabled) }
        }
    }
}

private fun LazyListScope.displayPage(ctx: android.content.Context) {
    val key = ctx.getString(R.string.pref_key_shader_filter)
    val values = ctx.resources.getStringArray(R.array.pref_key_shader_filter_values).toList()
    val names = ctx.resources.getStringArray(R.array.pref_key_shader_filter_display_names).toList()
    item { SubLabel("Changes apply the next time you start a game.", Modifier.padding(6.dp), 13) }
    values.forEachIndexed { i, v ->
        item {
            MenuVersion.value
            val cur = FlintPrefs.string(ctx, key, values.first()) == v
            MenuRow(names.getOrElse(i) { v }, null, first = i == 0, trailing = { if (cur) androidx.compose.material3.Icon(FlintIcons.check, null, tint = LocalPal.current.accent) }) {
                FlintPrefs.setString(ctx, key, v)
                MenuVersion.value++
            }
        }
    }
    item {
        MenuVersion.value
        val hdKey = ctx.getString(R.string.pref_key_hd_mode)
        val hd = FlintPrefs.bool(ctx, hdKey, false)
        MenuRow("HD mode", null, trailing = { Switch(hd) }) {
            FlintPrefs.setBool(ctx, hdKey, !hd)
            MenuVersion.value++
        }
    }
}

private fun LazyListScope.optionsPage(
    req: GameMenuActivity.GameMenuRequest,
    ctx: android.content.Context,
) {
    val all = req.coreOptions + req.advancedCoreOptions
    all.forEachIndexed { i, opt ->
        item {
            MenuVersion.value
            val prefKey = CoreVariablesManager.computeSharedPreferenceKey(opt.getKey(), req.game.systemId)
            val values = opt.getEntriesValues()
            if (values.toSet() == CoreOptionsPreferenceHelper.BOOLEAN_SET) {
                val on = FlintPrefs.bool(ctx, prefKey, opt.getCurrentValue() == "enabled")
                MenuRow(opt.getDisplayName(ctx), null, first = i == 0, trailing = { Switch(on) }) {
                    FlintPrefs.setBool(ctx, prefKey, !on)
                    MenuVersion.value++
                }
            } else {
                val names = opt.getEntries(ctx)
                val cur = values.indexOf(FlintPrefs.string(ctx, prefKey, opt.getCurrentValue())).coerceAtLeast(0)
                MenuRow(opt.getDisplayName(ctx), null, names.getOrElse(cur) { "" }, first = i == 0) {
                    FlintPrefs.setString(ctx, prefKey, values[(cur + 1) % values.size])
                    MenuVersion.value++
                }
            }
        }
    }
}

private fun LazyListScope.controlsPage(
    req: GameMenuActivity.GameMenuRequest,
    ctx: android.content.Context,
    onResult: (Intent.() -> Unit) -> Unit,
) {
    item {
        MenuVersion.value
        val modes = listOf("auto", "always", "never")
        val names = listOf("Auto", "Always", "Never")
        val cur = modes.indexOf(FlintPrefs.touchMode(ctx)).coerceAtLeast(0)
        MenuRow("On-screen controller", FlintIcons.touch, names[cur], first = true) {
            FlintPrefs.setTouchMode(ctx, modes[(cur + 1) % modes.size])
            MenuVersion.value++
        }
    }
    item { MenuRow("Edit on-screen controller", FlintIcons.edit) { onResult { putExtra(GameMenuContract.RESULT_EDIT_TOUCH_CONTROLS, true) } } }
    req.coreConfig.controllerConfigs.filter { it.value.size >= 2 }.toSortedMap().forEach { (port, configs) ->
        item {
            MenuVersion.value
            val key = ControllerConfigsManager.getSharedPreferencesId(req.game.systemId, req.coreConfig.coreID, port)
            val names = configs.map { it.name }
            val cur = names.indexOf(FlintPrefs.string(ctx, key, names.first())).coerceAtLeast(0)
            MenuRow("Controller ${port + 1}", FlintIcons.pad, ctx.getString(configs[cur].displayName)) {
                FlintPrefs.setString(ctx, key, names[(cur + 1) % names.size])
                MenuVersion.value++
            }
        }
    }
    if (req.allTiltConfigurations.isNotEmpty()) {
        val entries = req.allTiltConfigurations.map { TiltConfigurationMenuEntry.fromTiltConfiguration(it) }
        entries.forEach { e ->
            item {
                val cur = e.configuration == req.currentTiltConfiguration
                MenuRow(
                    "Tilt: " + ctx.getString(e.descriptionId),
                    null,
                    trailing = { if (cur) androidx.compose.material3.Icon(FlintIcons.check, null, tint = LocalPal.current.accent) },
                ) { onResult { putExtra(GameMenuContract.RESULT_CHANGE_TILT_CONFIG, e.configuration) } }
            }
        }
    }
}

private fun LazyListScope.diskPage(
    req: GameMenuActivity.GameMenuRequest,
    onResult: (Intent.() -> Unit) -> Unit,
) {
    (0 until req.numDisks).forEach { i ->
        item {
            MenuRow(
                "Disc ${i + 1}",
                FlintIcons.disk,
                first = i == req.currentDisk,
                trailing = { if (i == req.currentDisk) androidx.compose.material3.Icon(FlintIcons.check, null, tint = LocalPal.current.accent) },
            ) { onResult { putExtra(GameMenuContract.RESULT_CHANGE_DISK, i) } }
        }
    }
}

@Composable
private fun StatesPage(
    vm: GameMenuStatesViewModel,
    onResult: (Intent.() -> Unit) -> Unit,
) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val state by vm.uiStates.collectAsState(initial = GameMenuStatesViewModel.State())
    val first = rememberAutoFocus(state.entries.size)
    var focusedSlot by remember { mutableIntStateOf(FlintPrefs.quickSlot(ctx)) }
    PadEffect {
        if (it == Pad.X) {
            FlintPrefs.setQuickSlot(ctx, focusedSlot)
            onResult { putExtra(GameMenuContract.RESULT_SAVE, focusedSlot) }
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label("Save states", size = 18, weight = FontWeight.SemiBold)
            Spacer(Modifier.width(10.dp))
            SubLabel(state.entries.count { it.enabled }.toString() + " of " + state.entries.size + " used. Quick save and quick load use the last slot you picked.", size = 13, maxLines = 1)
        }
        Spacer(Modifier.height(10.dp))
        LazyVerticalGrid(
            GridCells.Adaptive(170.dp),
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(state.entries) { i, e ->
                FocusBox(
                    {
                        if (e.enabled) {
                            FlintPrefs.setQuickSlot(ctx, i)
                            onResult { putExtra(GameMenuContract.RESULT_LOAD, i) }
                        } else {
                            FlintPrefs.setQuickSlot(ctx, i)
                            onResult { putExtra(GameMenuContract.RESULT_SAVE, i) }
                        }
                    },
                    Modifier.fillMaxWidth(),
                    RoundedCornerShape(16.dp),
                    background = p.surface2,
                    elevate = false,
                    focusRequester = if (i == 0) first else null,
                    onFocus = { focusedSlot = i },
                ) {
                    Column(Modifier.padding(8.dp)) {
                        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(10.dp)).background(p.bg), contentAlignment = Alignment.Center) {
                            val bmp = e.preview
                            if (bmp != null) {
                                Image(bmp.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            } else {
                                SubLabel(if (e.enabled) "No picture" else "Empty", size = 13)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Label(e.title, size = 14, weight = FontWeight.SemiBold)
                        SubLabel(if (e.enabled) e.description else "A or X saves here", size = 12, maxLines = 1)
                    }
                }
            }
        }
    }
}
