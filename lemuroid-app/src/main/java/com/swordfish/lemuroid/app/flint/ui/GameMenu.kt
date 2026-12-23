package com.swordfish.lemuroid.app.flint.ui

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.Pad
import com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity
import com.swordfish.lemuroid.app.mobile.feature.gamemenu.states.GameMenuStatesViewModel
import com.swordfish.lemuroid.app.mobile.feature.gamemenu.tilt.TiltConfigurationMenuEntry
import com.swordfish.lemuroid.app.shared.GameMenuContract
import com.swordfish.lemuroid.app.shared.coreoptions.CoreOptionsPreferenceHelper
import com.swordfish.lemuroid.app.shared.settings.ControllerConfigsManager
import com.swordfish.lemuroid.lib.core.CoreVariablesManager
import com.swordfish.lemuroid.lib.library.GameSystem

/** Where the pause menu is: the main page, or the game settings beside the game (Picture, Controls, Core). */
class GameMenuNav {
    var page by mutableStateOf("home")
    var tab by mutableIntStateOf(0)

    fun back(): Boolean {
        if (page == "home") return false
        page = "home"
        return true
    }
}

private val settingTabs = listOf("Picture", "Controls", "Core")

/**
 * The pause menu, in one page: Resume and the actions, the save slots with their pictures (A load, X save here,
 * Y delete), quick switches, and the way into the game settings. Game settings open beside the game.
 */
@Composable
fun FlintGameMenu(
    req: GameMenuActivity.GameMenuRequest,
    nav: GameMenuNav,
    saveStates: GameMenuStatesViewModel,
    loadStates: GameMenuStatesViewModel,
    onResult: (Intent.() -> Unit) -> Unit,
    onClose: () -> Unit,
    onDeleteSlot: (Int) -> Unit = {},
) {
    // over a running game items sit on solid panels, never on glass
    FlintTheme { com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.ProvideFire(surface = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.FireSurface.Solid) {
        val ctx = LocalContext.current
        PadEffect {
            when (it) {
                Pad.L1 -> if (nav.page == "settings") nav.tab = (nav.tab - 1 + settingTabs.size) % settingTabs.size
                Pad.R1 -> if (nav.page == "settings") nav.tab = (nav.tab + 1) % settingTabs.size
                else -> {}
            }
        }
        Box(Modifier.fillMaxSize().displayCutoutPadding()) {
          HearthScale {
            val compact = LocalCompact.current
            CompositionLocalProvider(LocalBack provides { if (!nav.back()) onClose() }) {
                when (nav.page) {
                    "settings" -> SidePanel(compact) { SettingsPanel(req, nav, onResult) }
                    "disk" -> SidePanel(compact) { DiskPanel(req, onResult) }
                    else -> HomePage(req, nav, loadStates, onResult, onClose, onDeleteSlot)
                }
            }
          }
        }
        ctx.hashCode()
    } }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun HomePage(
    req: GameMenuActivity.GameMenuRequest,
    nav: GameMenuNav,
    loadStates: GameMenuStatesViewModel,
    onResult: (Intent.() -> Unit) -> Unit,
    onClose: () -> Unit,
    onDeleteSlot: (Int) -> Unit,
) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val compact = LocalCompact.current
    val first = rememberAutoFocus()
    val played = playTime(FlintPrefs.playMinutes(ctx, req.game.id))
    var focusedSlot by remember { mutableIntStateOf(-1) }
    val deleted = remember { mutableStateListOf<Int>() }
    val state by loadStates.uiStates.collectAsState(initial = GameMenuStatesViewModel.State())
    var version by remember { mutableIntStateOf(0) }
    PadEffect {
        when (it) {
            Pad.X ->
                if (focusedSlot >= 0) {
                    FlintPrefs.setQuickSlot(ctx, focusedSlot)
                    onResult { putExtra(GameMenuContract.RESULT_SAVE, focusedSlot) }
                }
            Pad.Y ->
                if (focusedSlot >= 0 && state.entries.getOrNull(focusedSlot)?.enabled == true && focusedSlot !in deleted) {
                    onDeleteSlot(focusedSlot)
                    deleted.add(focusedSlot)
                }
            else -> {}
        }
    }
    Column(
        Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(p.veil(0.95f), p.veil(0.90f), p.veil(0.70f)))),
    ) {
        Row(Modifier.fillMaxWidth().height(68.dp).padding(horizontal = sidePad()), verticalAlignment = Alignment.CenterVertically) {
            CauldronMark(30.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Label(req.game.displayName(), size = 20, weight = FontWeight.SemiBold)
                SubLabel("Paused" + (if (played != null) " · $played played" else ""), size = 13, maxLines = 1)
            }
            if (!upright()) StatusBar()
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = sidePad(), vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // the buttons wrap to a second row where they don't fit (a phone held upright, the Retroid Classic, multi-disc games)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HButton(onClose, icon = FlintIcons.play, label = "Resume", kind = BtnKind.Primary, size = 44.dp, focusRequester = first)
                HButton({ onResult { putExtra(GameMenuContract.RESULT_RESET, true) } }, icon = FlintIcons.restart, label = "Restart", size = 44.dp)
                HButton({ onResult { putExtra(GameMenuContract.RESULT_SCREENSHOT, true) } }, icon = FlintIcons.camera, label = "Screenshot", size = 44.dp)
                if (req.numDisks > 1) HButton({ nav.page = "disk" }, icon = FlintIcons.disk, label = "Disc ${req.currentDisk + 1}/${req.numDisks}", size = 44.dp)
                HButton(
                    { onResult { putExtra(GameMenuContract.RESULT_QUIT, true) } },
                    icon = FlintIcons.quit,
                    label = if (FlintPrefs.fromHearth(ctx)) "Back to Hearth" else "Back to library",
                    size = 44.dp,
                )
            }
            SpeedTip(req)
            if (req.coreConfig.statesSupported) {
                SectionTitle("Saves")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
                    itemsIndexed(state.entries) { i, e ->
                        val used = e.enabled && i !in deleted
                        SlotCard(
                            "Slot ${i + 1}",
                            if (used) e.description else "Empty",
                            if (used) e.preview else null,
                            used,
                            onFocus = { focusedSlot = i },
                            onBlur = { if (focusedSlot == i) focusedSlot = -1 },
                        ) {
                            FlintPrefs.setQuickSlot(ctx, i)
                            onResult { putExtra(if (used) GameMenuContract.RESULT_LOAD else GameMenuContract.RESULT_SAVE, i) }
                        }
                    }
                }
            }
            SectionTitle("Quick")
            val modes = listOf("auto", "always", "never")
            version
            // tiles at least 200 units wide: three a row on wide screens, two on narrow ones held sideways, one on a phone held upright
            val avail = LocalScreenSize.current.width - sidePad() * 2
            val cols = if (upright()) 1 else ((avail.value + 12f) / 212f).toInt().coerceIn(1, 3)
            val quick = mutableListOf<@Composable (Modifier) -> Unit>()
            if (req.fastForwardSupported) {
                quick +=
                    { m ->
                        QuickToggle(m, FlintIcons.fastForward, "Fast forward", req.fastForwardEnabled) {
                            onResult { putExtra(GameMenuContract.RESULT_ENABLE_FAST_FORWARD, !req.fastForwardEnabled) }
                        }
                    }
            }
            quick += { m -> QuickToggle(m, FlintIcons.mute, "Mute", !req.audioEnabled) { onResult { putExtra(GameMenuContract.RESULT_ENABLE_AUDIO, !req.audioEnabled) } } }
            quick +=
                { m ->
                    QuickToggle(m, FlintIcons.bolt, "Frame rate", com.swordfish.lemuroid.app.flint.SpeedWatch.showFps) {
                        val on = !com.swordfish.lemuroid.app.flint.SpeedWatch.showFps
                        com.swordfish.lemuroid.app.flint.SpeedWatch.showFps = on
                        FlintPrefs.setShowFps(ctx, on)
                    }
                }
            quick +=
                { m ->
                    val tm = modes.indexOf(FlintPrefs.touchMode(ctx)).coerceAtLeast(0)
                    QuickChoice(m, FlintIcons.touch, "On-screen controls", listOf("Auto", "Show", "Hide")[tm]) {
                        FlintPrefs.setTouchMode(ctx, modes[(tm + 1) % modes.size])
                        version++
                    }
                }
            TileRows(quick, cols)
            TileRows(
                listOf<@Composable (Modifier) -> Unit>(
                    { m ->
                        NavCard(m, FlintIcons.display, "Picture") {
                            nav.tab = 0
                            nav.page = "settings"
                        }
                    },
                    { m ->
                        NavCard(m, FlintIcons.pad, "Controls") {
                            nav.tab = 1
                            nav.page = "settings"
                        }
                    },
                    { m ->
                        NavCard(m, FlintIcons.chip, "Core options") {
                            nav.tab = 2
                            nav.page = "settings"
                        }
                    },
                ),
                cols,
            )
            Spacer(Modifier.height(4.dp))
        }
        if (showHints()) {
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = sidePad()), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                HintItems(
                    if (focusedSlot >= 0) {
                        listOf("A" to "Load", "X" to "Save here", "Y" to "Delete", "B" to "Resume")
                    } else {
                        listOf("A" to "Select", "B" to "Resume")
                    },
                )
            }
        }
    }
}

@Composable
private fun SlotCard(
    title: String,
    sub: String,
    preview: android.graphics.Bitmap?,
    used: Boolean,
    onFocus: () -> Unit,
    onBlur: () -> Unit,
    onClick: () -> Unit,
) {
    val p = LocalPal.current
    FocusBox(
        onClick,
        Modifier.width(166.dp).onFocusChanged { if (it.hasFocus) onFocus() else onBlur() },
        RoundedCornerShape(16.dp),
        background = p.surface,
        elevate = false,
        onFocus = onFocus,
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp)).background(p.bg)
                    .then(if (used) Modifier else Modifier.border(1.5.dp, p.line, RoundedCornerShape(10.dp))),
                contentAlignment = Alignment.Center,
            ) {
                if (preview != null) {
                    Image(preview.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    SubLabel(if (used) "No picture" else "Empty", size = 14)
                }
            }
            Column(Modifier.padding(horizontal = 4.dp)) {
                Label(title, size = 15, weight = FontWeight.SemiBold)
                SubLabel(sub, size = 13, maxLines = 1)
            }
        }
    }
}

/** Tiles in rows of [cols], equal widths; a short last row keeps the same tile width. */
@Composable
private fun TileRows(
    tiles: List<@Composable (Modifier) -> Unit>,
    cols: Int,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.chunked(cols).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { t -> t(Modifier.weight(1f)) }
                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * The speed warning: the game kept running slowly and its system has a faster core. One choice sets that core for this game
 * only; the other stops asking for this game.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SpeedTip(req: GameMenuActivity.GameMenuRequest) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val system = remember(req.game.systemId) { com.swordfish.lemuroid.lib.library.GameSystem.findById(req.game.systemId) }
    val fastest = remember(system) { com.swordfish.lemuroid.app.flint.CoreSpeed.fastest(system) }
    val current = req.coreConfig.coreID
    var answer by remember { mutableIntStateOf(0) } // 1 switched, 2 not for this game
    val show =
        com.swordfish.lemuroid.app.flint.SpeedWatch.slow && fastest != current && answer != 2 &&
            (answer == 1 || (!FlintPrefs.speedTipOff(ctx, req.game.id) && FlintPrefs.gameCore(ctx, req.game.id) != fastest.name))
    if (!show) return
    Column(
        Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp)).background(p.surface).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(FlintIcons.bolt, null, tint = p.warn(), modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Label(
                if (answer == 1) "This game starts with ${fastest.coreDisplayName} next time" else "This game runs slowly with ${current.coreDisplayName}",
                size = 16,
                weight = FontWeight.SemiBold,
                maxLines = 2,
            )
        }
        if (answer == 1) {
            SubLabel("Go back to the library and start it again to use it now. Game settings can change it back.", size = 13, maxLines = 3)
        } else {
            SubLabel(
                "${fastest.coreDisplayName} is the fastest core for ${ctx.getString(system.titleResId)}. " + (com.swordfish.lemuroid.app.flint.CoreSpeed.note(fastest) ?: ""),
                size = 13,
                maxLines = 3,
            )
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HButton({
                    FlintPrefs.setGameCore(ctx, req.game.id, fastest.name)
                    answer = 1
                }, label = "Use ${fastest.coreDisplayName} for this game", kind = BtnKind.Primary, size = 44.dp)
                HButton({
                    FlintPrefs.setSpeedTipOff(ctx, req.game.id)
                    answer = 2
                }, label = "Not for this game", size = 44.dp)
            }
        }
    }
}

@Composable
private fun QuickToggle(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    on: Boolean,
    onClick: () -> Unit,
) {
    val p = LocalPal.current
    FocusBox(onClick, modifier.heightIn(min = 56.dp), RoundedCornerShape(14.dp), background = p.surface, elevate = false) {
        Row(Modifier.align(Alignment.CenterStart).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = p.accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Label(title, Modifier.weight(1f), 15, weight = FontWeight.Medium)
            Switch(on)
        }
    }
}

@Composable
private fun QuickChoice(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    val p = LocalPal.current
    FocusBox(onClick, modifier.heightIn(min = 56.dp), RoundedCornerShape(14.dp), background = p.surface, elevate = false) {
        Row(Modifier.align(Alignment.CenterStart).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = p.accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Label(title, Modifier.weight(1f), 15, weight = FontWeight.Medium)
            Label(value, size = 15, color = p.accent, weight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun NavCard(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
) {
    val p = LocalPal.current
    FocusBox(onClick, modifier.heightIn(min = 52.dp), RoundedCornerShape(14.dp), background = p.surface, elevate = false) {
        Row(Modifier.align(Alignment.CenterStart).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = p.accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Label(title, Modifier.weight(1f), 15)
            Icon(FlintIcons.back, null, tint = p.sub, modifier = Modifier.size(18.dp).graphicsFlip())
        }
    }
}

private fun Modifier.graphicsFlip(): Modifier = this.graphicsLayer { scaleX = -1f }

/** The game settings sit at the right, so the paused game stays visible beside them. */
@Composable
private fun SidePanel(
    compact: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPal.current
    Box(Modifier.fillMaxSize().background(Color(0x40000000)), contentAlignment = Alignment.CenterEnd) {
        Column(
            Modifier.fillMaxHeight().width(sheetWidth(560.dp, 420.dp))
                .lift(16.dp, RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp))
                .clip(RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp))
                .background(p.surface.copy(alpha = 0.97f))
                .holdFocus(Unit)
                .focusGroup(),
        ) { content() }
    }
}

/** Bumped after a change inside the game settings, so every row shows its new value. */
private object MenuVersion {
    var value by mutableIntStateOf(0)
}

@Composable
private fun ColumnScope.SettingsPanel(
    req: GameMenuActivity.GameMenuRequest,
    nav: GameMenuNav,
    onResult: (Intent.() -> Unit) -> Unit,
) {
    val ctx = LocalContext.current
    val back = LocalBack.current
    MenuVersion.value
    Row(Modifier.fillMaxWidth().height(68.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (back != null) HButton(back, icon = FlintIcons.back)
        // L1/R1 only where the panel has room for them beside the back button and the three tabs (not on the Retroid Classic)
        val roomForKeys = showHints() && sheetWidth(560.dp, 420.dp) >= 460.dp
        if (roomForKeys) HintKey("L1")
        Segmented(settingTabs, nav.tab, Modifier.weight(1f, fill = false)) { nav.tab = it }
        if (roomForKeys) HintKey("R1")
    }
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val first = rememberAutoFocus(nav.tab)
        when (nav.tab) {
            0 -> PicturePage(req, ctx, first)
            1 -> ControlsPage(req, ctx, first, onResult)
            else -> CorePage(req, ctx, first)
        }
    }
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.weight(1f))
        HintItems(listOf("A" to "Change", "B" to "Back"))
    }
}

@Composable
private fun PicturePage(
    req: GameMenuActivity.GameMenuRequest,
    ctx: android.content.Context,
    first: androidx.compose.ui.focus.FocusRequester,
) {
    val key = ctx.getString(R.string.pref_key_shader_filter)
    val values = ctx.resources.getStringArray(R.array.pref_key_shader_filter_values).toList()
    val names = ctx.resources.getStringArray(R.array.pref_key_shader_filter_display_names).toList()
    val system = remember(req.game.systemId) { GameSystem.findById(req.game.systemId) }
    SubLabel("Picture changes apply the next time the game starts.", Modifier.padding(4.dp), 13, 2)
    val own = FlintPrefs.gameShader(ctx, req.game.id)
    val ownIdx = (values.indexOf(own) + 1).coerceAtLeast(0)
    SettingRow("Shader for this game", "Default follows the shader for every game", (listOf("Default") + names).getOrElse(ownIdx) { "Default" }, icon = FlintIcons.display, focusRequester = first) {
        val next = (ownIdx + 1) % (names.size + 1)
        FlintPrefs.setGameShader(ctx, req.game.id, if (next == 0) "" else values[next - 1])
        MenuVersion.value++
    }
    val cur = values.indexOf(FlintPrefs.string(ctx, key, values.first())).coerceAtLeast(0)
    SettingRow("Shader for every game", androidx.compose.ui.res.stringResource(system.shortTitleResId) + " and all other systems", names.getOrElse(cur) { "" }) {
        FlintPrefs.setString(ctx, key, values[(cur + 1) % values.size])
        MenuVersion.value++
    }
    val hdKey = ctx.getString(R.string.pref_key_hd_mode)
    ToggleRow("HD mode", "Sharper picture for 3D systems, needs more power", FlintPrefs.bool(ctx, hdKey, false)) {
        FlintPrefs.setBool(ctx, hdKey, it)
        MenuVersion.value++
    }
}

@Composable
private fun ControlsPage(
    req: GameMenuActivity.GameMenuRequest,
    ctx: android.content.Context,
    first: androidx.compose.ui.focus.FocusRequester,
    onResult: (Intent.() -> Unit) -> Unit,
) {
    val modes = listOf("auto", "always", "never")
    SegRow(
        "On-screen controls",
        "Auto hides them while a controller is connected",
        listOf("Auto", "Show", "Hide"),
        modes.indexOf(FlintPrefs.touchMode(ctx)).coerceAtLeast(0),
        FlintIcons.touch,
        focusRequester = first,
    ) {
        FlintPrefs.setTouchMode(ctx, modes[it])
        MenuVersion.value++
    }
    SettingRow("Edit on-screen layout", "Move, resize and link single buttons", icon = FlintIcons.edit) {
        onResult { putExtra(GameMenuContract.RESULT_EDIT_TOUCH_CONTROLS, true) }
    }
    if (hearthSetsButtons(ctx)) {
        SetByHearthRow("Button layout", confirmText(ctx), FlintIcons.confirm)
    } else {
        SegRow("Button layout", confirmText(ctx) + " in menus", listOf("Standard", "Swapped"), if (FlintPrefs.nintendoLayout(ctx)) 1 else 0, FlintIcons.confirm) {
            chooseConfirm(ctx, it == 1)
            MenuVersion.value++
        }
    }
    val rumble = ctx.getString(R.string.pref_key_enable_rumble)
    ToggleRow("Rumble", null, FlintPrefs.bool(ctx, rumble, false)) {
        FlintPrefs.setBool(ctx, rumble, it)
        MenuVersion.value++
    }
    req.coreConfig.controllerConfigs.filter { it.value.size >= 2 }.toSortedMap().forEach { (port, configs) ->
        val key = ControllerConfigsManager.getSharedPreferencesId(req.game.systemId, req.coreConfig.coreID, port)
        val names = configs.map { it.name }
        val cur = names.indexOf(FlintPrefs.string(ctx, key, names.first())).coerceAtLeast(0)
        SettingRow("Controller ${port + 1}", "Applies the next time the game starts", ctx.getString(configs[cur].displayName), icon = FlintIcons.pad) {
            FlintPrefs.setString(ctx, key, names[(cur + 1) % names.size])
            MenuVersion.value++
        }
    }
    if (req.allTiltConfigurations.isNotEmpty()) {
        req.allTiltConfigurations.map { TiltConfigurationMenuEntry.fromTiltConfiguration(it) }.forEach { e ->
            val cur = e.configuration == req.currentTiltConfiguration
            SettingRow("Tilt: " + ctx.getString(e.descriptionId), null, trailing = { if (cur) Icon(FlintIcons.check, null, tint = LocalPal.current.accent) }) {
                onResult { putExtra(GameMenuContract.RESULT_CHANGE_TILT_CONFIG, e.configuration) }
            }
        }
    }
}

@Composable
private fun CorePage(
    req: GameMenuActivity.GameMenuRequest,
    ctx: android.content.Context,
    first: androidx.compose.ui.focus.FocusRequester,
) {
    val all = req.coreOptions + req.advancedCoreOptions
    SubLabel(req.coreConfig.coreID.coreDisplayName + ". Changes apply the next time the game starts.", Modifier.padding(4.dp), 13, 2)
    if (all.isEmpty()) {
        SettingRow("This core has no options", null, focusRequester = first) {}
        return
    }
    all.forEachIndexed { i, opt ->
        val prefKey = CoreVariablesManager.computeSharedPreferenceKey(opt.getKey(), req.game.systemId)
        val values = opt.getEntriesValues()
        val fr = if (i == 0) first else null
        if (values.toSet() == CoreOptionsPreferenceHelper.BOOLEAN_SET) {
            ToggleRow(opt.getDisplayName(ctx), null, FlintPrefs.bool(ctx, prefKey, opt.getCurrentValue() == "enabled"), fr) {
                FlintPrefs.setBool(ctx, prefKey, it)
                MenuVersion.value++
            }
        } else {
            val names = opt.getEntries(ctx)
            val cur = values.indexOf(FlintPrefs.string(ctx, prefKey, opt.getCurrentValue())).coerceAtLeast(0)
            if (names.size in 2..4 && names.all { it.length <= 10 }) {
                SegRow(opt.getDisplayName(ctx), null, names, cur, focusRequester = fr) {
                    FlintPrefs.setString(ctx, prefKey, values[it])
                    MenuVersion.value++
                }
            } else {
                SettingRow(opt.getDisplayName(ctx), null, names.getOrElse(cur) { "" }, focusRequester = fr) {
                    FlintPrefs.setString(ctx, prefKey, values[(cur + 1) % values.size])
                    MenuVersion.value++
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.DiskPanel(
    req: GameMenuActivity.GameMenuRequest,
    onResult: (Intent.() -> Unit) -> Unit,
) {
    val back = LocalBack.current
    Row(Modifier.fillMaxWidth().height(68.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        if (back != null) HButton(back, icon = FlintIcons.back)
        Spacer(Modifier.width(12.dp))
        Label("Swap disc", size = 20, weight = FontWeight.SemiBold)
    }
    Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val first = rememberAutoFocus()
        (0 until req.numDisks).forEach { i ->
            SettingRow(
                "Disc ${i + 1}",
                if (i == req.currentDisk) "In the drive now" else null,
                icon = FlintIcons.disk,
                focusRequester = if (i == req.currentDisk) first else null,
                trailing = { if (i == req.currentDisk) Icon(FlintIcons.check, null, tint = LocalPal.current.accent) },
            ) { onResult { putExtra(GameMenuContract.RESULT_CHANGE_DISK, i) } }
        }
    }
}
