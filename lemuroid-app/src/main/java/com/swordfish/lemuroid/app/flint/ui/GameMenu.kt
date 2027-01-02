package com.swordfish.lemuroid.app.flint.ui

import com.swordfish.lemuroid.app.flint.ui.firelight.FireType
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSideFade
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
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clipToBounds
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
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.Pad
import com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity
import com.swordfish.lemuroid.app.mobile.feature.gamemenu.states.GameMenuStatesViewModel
import com.swordfish.lemuroid.app.mobile.feature.gamemenu.tilt.TiltConfigurationMenuEntry
import com.swordfish.lemuroid.app.shared.GameMenuContract
import com.swordfish.lemuroid.app.shared.input.lemuroiddevice.getLemuroidInputDevice
import com.swordfish.lemuroid.app.shared.coreoptions.CoreOptionsPreferenceHelper
import com.swordfish.lemuroid.app.shared.settings.ControllerConfigsManager
import com.swordfish.lemuroid.lib.core.CoreVariablesManager
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.app.flint.Meta
import androidx.compose.ui.draw.drawBehind
import com.swordfish.lemuroid.app.flint.ui.firelight.FireApp
import com.swordfish.lemuroid.app.flint.ui.firelight.FireBottomBar
import com.swordfish.lemuroid.app.flint.ui.firelight.FireEmberDot
import com.swordfish.lemuroid.app.flint.ui.firelight.FireFocusKind
import com.swordfish.lemuroid.app.flint.ui.firelight.FireLogoBox
import com.swordfish.lemuroid.app.flint.ui.firelight.FireLogoSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireMark
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.fireCaps
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSolid
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.FireCauldronMenuPage
import androidx.compose.ui.unit.sp
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalItemFocused

/** The small menu of a used save slot, opened by its round button; [button] is that button in the window, in pixels. */
class SlotMenu(val title: String, val time: String, val button: androidx.compose.ui.geometry.Rect, val onSave: () -> Unit, val onDelete: () -> Unit)

/** Where the pause menu is: the main page, or the game settings beside the game (Picture, Controls, Core). */
class GameMenuNav {
    var page by mutableStateOf("home")
    var tab by mutableIntStateOf(0)

    private var pickState by mutableStateOf<com.swordfish.lemuroid.app.flint.Dlg?>(null)

    /** The pick list or slider dialog open over the pause menu (it has no dialogs of its own), or null. Heard as it opens and closes. */
    var pick: com.swordfish.lemuroid.app.flint.Dlg?
        get() = pickState
        set(v) {
            if (v != null && pickState == null) com.swordfish.lemuroid.app.flint.Sounds.opened()
            if (v == null && pickState != null) com.swordfish.lemuroid.app.flint.Sounds.closed()
            pickState = v
        }

    /** A short message over the pause menu: why a row can't be changed here. */
    var note by mutableStateOf<String?>(null)

    private var slotState by mutableStateOf<SlotMenu?>(null)

    /** The small menu of a save slot, or null. Heard as it opens and closes, unless what was chosen in it is heard itself ([closeSlot]). */
    var slot: SlotMenu?
        get() = slotState
        set(v) {
            if (v != null && slotState == null) com.swordfish.lemuroid.app.flint.Sounds.opened()
            if (v == null && slotState != null) com.swordfish.lemuroid.app.flint.Sounds.closed()
            slotState = v
        }

    fun closeSlot() {
        slotState = null
    }

    /** L1 and R1: the page before or after, around. */
    fun turn(d: Int) {
        com.swordfish.lemuroid.app.flint.Sounds.tab()
        tab = (tab + d + settingTabs.size) % settingTabs.size
    }

    fun back(): Boolean {
        if (slot != null) {
            slot = null
            return true
        }
        if (pick != null) {
            pick = null
            return true
        }
        if (page == "home") return false
        page = "home"
        return true
    }
}

/** Shows a short message over the pause menu. */
private val LocalMenuNote = androidx.compose.runtime.staticCompositionLocalOf<(String) -> Unit> { {} }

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
        PadEffect(enabled = nav.pick == null && nav.slot == null) {
            when (it) {
                Pad.L1 -> if (nav.page == "settings") nav.turn(-1)
                Pad.R1 -> if (nav.page == "settings") nav.turn(1)
                else -> {}
            }
        }
        // the still of the game, blurred, reaches every edge; only what is on it keeps clear of the camera
        val stillPictures = rememberPauseStill()
        CompositionLocalProvider(LocalPauseStill provides stillPictures) {
        PauseStill()
        Box(Modifier.fillMaxSize().clearOfCamera()) {
          HearthScale {
            val compact = LocalCompact.current
            CompositionLocalProvider(LocalBack provides { if (!nav.back()) onClose() }, LocalPicker provides { nav.pick = it }, LocalMenuNote provides { nav.note = it }, LocalWindowHints provides remember { WindowHintsHolder() }) {
                // held upright the kit's strip beside the camera comes first, as on every full screen; nothing moves below the cutout
                androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
                    if (upright()) StatusStrip()
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (nav.page) {
                            "settings" -> SettingsPanel(req, nav, onResult)
                            "disk" -> SidePanel(compact) { DiskPanel(req, onResult) }
                            else -> HomePage(req, nav, loadStates, onResult, onClose, onDeleteSlot)
                        }
                    }
                }
                nav.note?.let { text ->
                    androidx.compose.runtime.LaunchedEffect(text) {
                        kotlinx.coroutines.delay(3000)
                        nav.note = null
                    }
                    Box(Modifier.fillMaxSize().padding(bottom = FireSpec.BAR + FireSpec.EDGE, start = sidePad(), end = sidePad()), contentAlignment = Alignment.BottomCenter) {
                        com.swordfish.lemuroid.app.flint.ui.firelight.FireMessage(text, LocalFire.current, ok = null)
                    }
                }
                nav.slot?.let { m -> SlotMenuHost(m, { nav.slot = null }, { nav.closeSlot() }) }
                // Hearth's pick list over the menu; closing it gives the focus back to the row that opened it
                nav.pick?.let { d ->
                    val opener = remember(d) { LastFocus.focused }
                    // as Hearth: the focus goes back while the list is still there, so it never stops on the first row
                    val close = { FocusHolders.giveBack(opener); nav.pick = null }
                    when (d) {
                        is com.swordfish.lemuroid.app.flint.Dlg.Pick -> PickOverlay(d, close)
                        is com.swordfish.lemuroid.app.flint.Dlg.Confirm -> ConfirmOverlay(d, close)
                        is com.swordfish.lemuroid.app.flint.Dlg.Slider -> SliderOverlay(d, close)
                        is com.swordfish.lemuroid.app.flint.Dlg.Capture -> CaptureOverlay(d, close)
                        else -> {}
                    }
                }
                // the hints of whichever window is open, over its dimmed layer
                WindowBar()
            }
          }
        }
        }
        ctx.hashCode()
    } }
}

/**
 * Behind the pause menu: a still of the game taken as the menu opened, blurred once and darkened (the live game is never
 * blurred). Until the still is there, a dark layer over the game.
 */
/** The still of the game, sharp (the Picture page shows it) and blurred (behind the menu); null until it is read. */
class PauseStillPictures(val sharp: androidx.compose.ui.graphics.ImageBitmap, val blurred: androidx.compose.ui.graphics.ImageBitmap)

private val LocalPauseStill = androidx.compose.runtime.staticCompositionLocalOf<PauseStillPictures?> { null }

/** Reads the still the game saved as the menu opened, once, away from the screen's thread. */
@Composable
private fun rememberPauseStill(): PauseStillPictures? {
    val ctx = LocalContext.current
    val path = remember { (ctx as? android.app.Activity)?.intent?.getStringExtra("cauldron_still") }
    var still by remember { mutableStateOf<PauseStillPictures?>(null) }
    androidx.compose.runtime.LaunchedEffect(path) {
        if (path == null) return@LaunchedEffect
        repeat(40) {
            val file = java.io.File(path)
            if (file.exists() && file.length() > 0) {
                still =
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        runCatching {
                            val bmp = android.graphics.BitmapFactory.decodeFile(file.path)
                            PauseStillPictures(bmp.asImageBitmap(), BlurTransformation(16).transform(bmp, coil.size.Size.ORIGINAL).asImageBitmap())
                        }.getOrNull()
                    }
                return@LaunchedEffect
            }
            kotlinx.coroutines.delay(50)
        }
    }
    return still
}

@Composable
private fun PauseStill() {
    val f = LocalFire.current
    val still = LocalPauseStill.current?.blurred
    val shown by androidx.compose.animation.core.animateFloatAsState(if (still != null) 1f else 0f, androidx.compose.animation.core.tween(if (LocalFireAnimate.current) 220 else 0), label = "still")
    Box(Modifier.fillMaxSize().background(f.bg.copy(alpha = 0.86f))) {
        val picture = still
        if (picture != null) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = shown }) {
                Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(f.bg.copy(alpha = if (f.isDark) 0.62f else 0.76f)))
            }
        }
    }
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
    // taken on the main thread, whatever thread read them: the row of slots must not change while it is measured. On a device it is that way anyway
    val state by loadStates.uiStates.collectAsState(GameMenuStatesViewModel.State(), kotlinx.coroutines.Dispatchers.Main.immediate)
    var version by remember { mutableIntStateOf(0) }

    // Y on a slot and "Delete…" in its small menu ask the same
    fun askDelete(i: Int) {
        val e = state.entries.getOrNull(i) ?: return
        nav.pick =
            com.swordfish.lemuroid.app.flint.Dlg.Confirm("Delete the save in slot ${i + 1}?", "From ${e.description}. It can\u2019t be brought back.", "Delete", danger = true) {
                onDeleteSlot(i)
                deleted.add(i)
            }
    }

    // the first empty slot, else the oldest save; the question names it, and what goes. A game without save states can only restart
    fun askRestart() {
        val slots = state.entries.take(com.swordfish.lemuroid.lib.saves.StatesManager.MAX_STATES)
        fun used(i: Int) = slots[i].enabled && i !in deleted
        val slot = if (!req.coreConfig.statesSupported) null else slots.indices.firstOrNull { !used(it) } ?: slots.indices.minByOrNull { slots[it].savedAt }
        val where =
            when {
                slot == null -> ""
                used(slot) -> "\n\u201CSave and restart\u201D saves in slot ${slot + 1} first and replaces the save from ${SlotTimes.day(ctx, slots[slot].savedAt)}."
                else -> "\n\u201CSave and restart\u201D saves in slot ${slot + 1} first."
            }
        nav.pick =
            com.swordfish.lemuroid.app.flint.Dlg.Confirm(
                "Restart ${req.game.displayName()}?",
                "It starts from the beginning. What you did since your last save is lost.$where",
                "Restart",
                danger = true,
                second =
                    slot?.let { i ->
                        "Save and restart" to {
                            FlintPrefs.setQuickSlot(ctx, i)
                            onResult {
                                putExtra(GameMenuContract.RESULT_SAVE, i)
                                putExtra(GameMenuContract.RESULT_RESET, true)
                            }
                        }
                    },
            ) { onResult { putExtra(GameMenuContract.RESULT_RESET, true) } }
    }
    PadEffect {
        when (it) {
            Pad.X ->
                if (focusedSlot >= 0) {
                    FlintPrefs.setQuickSlot(ctx, focusedSlot)
                    onResult { putExtra(GameMenuContract.RESULT_SAVE, focusedSlot) }
                }
            Pad.Y ->
                if (focusedSlot >= 0 && state.entries.getOrNull(focusedSlot)?.enabled == true && focusedSlot !in deleted) askDelete(focusedSlot)
            else -> {}
        }
    }
    val f = LocalFire.current
    val logo = remember(req.game.id) { Meta.art(ctx, req.game).logo?.let { java.io.File(it) }?.takeIf { it.exists() } }
    val logoAspect = remember(logo) { logo?.let { logoRatio(it) } }
    val logoArt: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? =
        if (logo == null) {
            null
        } else {
            {
                // on Light a light logo has nothing around it: a soft dark halo in its own shape, which takes no room of its own
                if (!f.isDark) {
                    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                        val aspect = logoAspect ?: 1f
                        val w = minOf(maxWidth, maxHeight * aspect)
                        val h = w / aspect
                        val air = h * HaloTransformation.PAD
                        coil.compose.AsyncImage(
                            coil.request.ImageRequest.Builder(ctx).data(logo).allowHardware(false).transformations(TrimTransformation, HaloTransformation(0xFF1E0F09.toInt(), lightOnly = true)).build(),
                            null,
                            Modifier.layout { m, c ->
                                val p = m.measure(androidx.compose.ui.unit.Constraints.fixed((w + air * 2).roundToPx(), (h + air * 2).roundToPx()))
                                // where the logo itself stands: at the lower left
                                layout(c.maxWidth, c.maxHeight) { p.place(-air.roundToPx(), c.maxHeight - p.height + air.roundToPx()) }
                            },
                            contentScale = ContentScale.FillBounds,
                        )
                    }
                }
                coil.compose.AsyncImage(
                    coil.request.ImageRequest.Builder(ctx).data(logo).transformations(TrimTransformation).build(),
                    req.game.displayName(),
                    Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomStart,
                )
            }
        }
    val modes = listOf("auto", "always", "never")
    version
    // the quick tiles: the switches, then the pages of the game's settings; no Volume tile (the volume keys do that)
    val quick = mutableListOf<@Composable (Modifier) -> Unit>()
    if (req.fastForwardSupported) {
        quick +=
            { m ->
                QuickToggle(m, KitIcons.fastForward, "Fast forward", req.fastForwardEnabled) {
                    onResult { putExtra(GameMenuContract.RESULT_ENABLE_FAST_FORWARD, !req.fastForwardEnabled) }
                }
            }
    }
    quick += { m -> QuickToggle(m, if (req.audioEnabled) KitIcons.volume else KitIcons.mute, "Sound", req.audioEnabled) { onResult { putExtra(GameMenuContract.RESULT_ENABLE_AUDIO, !req.audioEnabled) } } }
    quick +=
        { m ->
            QuickToggle(m, KitIcons.bolt, "Show frame rate", com.swordfish.lemuroid.app.flint.SpeedWatch.showFps) {
                val on = !com.swordfish.lemuroid.app.flint.SpeedWatch.showFps
                com.swordfish.lemuroid.app.flint.SpeedWatch.showFps = on
                FlintPrefs.setShowFps(ctx, on)
            }
        }
    quick +=
        { m ->
            val tm = modes.indexOf(FlintPrefs.touchMode(ctx)).coerceAtLeast(0)
            QuickChoice(m, KitIcons.touch, "Touch controls", listOf("Auto", "Show", "Hide")[tm], on = tm != 2) {
                FlintPrefs.setTouchMode(ctx, modes[(tm + 1) % modes.size])
                version++
            }
        }
    quick +=
        { m ->
            NavCard(m, KitIcons.display, "Picture", FlintPrefs.gameShader(ctx, req.game.id).ifBlank { null }?.let { "Shader: $it" } ?: "Shader: Default") {
                nav.tab = 0
                nav.page = "settings"
            }
        }
    quick +=
        { m ->
            // what the game is played with right now: the connected controller's name
            NavCard(m, KitIcons.pad, "Controller", playingWith() ?: "None connected") {
                nav.tab = 1
                nav.page = "settings"
            }
        }
    quick +=
        { m ->
            NavCard(m, KitIcons.chip, "Core options", req.coreConfig.coreID.coreDisplayName) {
                nav.tab = 2
                nav.page = "settings"
            }
        }
    val slots: @Composable (Int, GameMenuStatesViewModel.StateEntry, Modifier, Boolean) -> Unit = { i, e, m, row ->
        val used = e.enabled && i !in deleted
        SlotCard(
            "Slot ${i + 1}",
            if (used) e.savedAt else null,
            if (used) e.preview else null,
            used,
            m,
            row,
            onMore =
                if (!used || showHints()) {
                    null
                } else {
                    { button ->
                        nav.slot =
                            SlotMenu(
                                "Slot ${i + 1}",
                                e.description,
                                button,
                                onSave = {
                                    FlintPrefs.setQuickSlot(ctx, i)
                                    onResult { putExtra(GameMenuContract.RESULT_SAVE, i) }
                                },
                                onDelete = { askDelete(i) },
                            )
                    }
                },
            onFocus = { focusedSlot = i },
            onBlur = { if (focusedSlot == i) focusedSlot = -1 },
        ) {
            FlintPrefs.setQuickSlot(ctx, i)
            onResult { putExtra(if (used) GameMenuContract.RESULT_LOAD else GameMenuContract.RESULT_SAVE, i) }
        }
    }
    // held sideways on a wide screen everything fits at once: the four slots two by two, the quick tiles in two columns beside them
    // and on a 4:3 handheld with its controller, where the saves in a row would leave no room for a whole row of "This game". By touch alone a
    // slot needs its own button for more, which has no room in the small cards
    val handheld43 = compact && showHints() && LocalScreenSize.current.let { it.width > it.height * 1.25f && it.width < it.height * 1.55f }
    val sideBySide = !compact && !upright() || handheld43
    // on 4:3 two columns would cut the names, so the tiles stand below each other there, as rows, 4 apart where all seven fit above the bar
    val on43 = sideBySide && LocalScreenSize.current.let { it.width < 768.dp && it.height >= 492.dp }
    // on 3:2 (720 x 480) the names would be cut too: one column as well, which goes on below the edge and scrolls
    val on32 = sideBySide && !on43 && LocalScreenSize.current.let { it.width / it.height < 1.55f }
    val oneColumn = on43 || on32
    val scroll = androidx.compose.foundation.rememberScrollState()
    // where the part that scrolls ends, in the window
    var end by remember { mutableStateOf<Float?>(null) }
    Column(Modifier.fillMaxSize()) {
        // PAUSED · 14 H PLAYED and the game's logo (or its name in the serif); the clock, the battery and Cauldron's logo at the top right
        // as on the board "Pause menu": 14 from the top, the name in the serif 30 (or the game's logo as high)
        Row(Modifier.fillMaxWidth().padding(start = sidePad(), end = sidePad(), top = 14.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                androidx.compose.foundation.text.BasicText(("Paused" + (if (played != null) " · $played played" else "")).uppercase(), style = fireCaps(f.sub), maxLines = 1)
                Spacer(Modifier.height(2.dp))
                FireLogoBox(
                    req.game.displayName(), f, minOf(FireLogoSpec.PAUSE_W, LocalScreenSize.current.width - sidePad() * 2 - 64.dp), if (sideBySide) 36.dp else FireLogoSpec.PAUSE_H,
                    titleSize = if (sideBySide) 30f else 34f, logoAspect = logoAspect, minAspect = FireLogoSpec.PAUSE_MIN_ASPECT,
                    logo = logoArt,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!upright()) StatusBar()
                Spacer(Modifier.width(16.dp))
                FireMark(FireApp.Cauldron, f, 36.dp, label = null)
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().onGloballyPositioned { end = it.positionInWindow().y + it.size.height }.clipToBounds().panelScroll(scroll).padding(start = sidePad(), end = sidePad(), top = 10.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (sideBySide) 18.dp else 12.dp),
        ) {
            // the buttons wrap to a second row where they don't fit (a phone held upright, the Retroid Classic, multi-disc games)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HButton(onClose, icon = KitIcons.play, label = "Resume", kind = BtnKind.Page, size = 40.dp, focusRequester = first)
                HButton({ onResult { putExtra(GameMenuContract.RESULT_SCREENSHOT, true) } }, icon = KitIcons.camera, label = "Screenshot", size = 40.dp)
                if (req.numDisks > 1) HButton({ nav.page = "disk" }, icon = null, label = "Disc ${req.currentDisk + 1}/${req.numDisks}", size = 40.dp)
                HButton(
                    { onResult { putExtra(GameMenuContract.RESULT_QUIT, true) } },
                    // where it leads: Hearth's own logo, or the books of Cauldron's library
                    icon = KitIcons.library,
                    mark = if (FlintPrefs.fromHearth(ctx)) FireApp.Hearth else null,
                    label = if (FlintPrefs.fromHearth(ctx)) "Back to Hearth" else "Back to library",
                    size = 40.dp,
                    sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back,
                )
                // last, never beside Resume, and it asks first
                HButton({ askRestart() }, icon = KitIcons.restart, label = "Restart", size = 40.dp)
            }
            SpeedTip(req)
            if (sideBySide) {
                // the board: the four slots two by two in a column 296 wide, the quick tiles in two columns beside them
                Row(horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                    if (req.coreConfig.statesSupported) {
                        Column(Modifier.width(296.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            BlockTitle("Saves")
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                state.entries.take(4).chunked(2).forEachIndexed { r, pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        pair.forEachIndexed { c, e -> slots(r * 2 + c, e, Modifier.weight(1f), true) }
                                        repeat(2 - pair.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BlockTitle("This game")
                        CompositionLocalProvider(LocalWholeName provides oneColumn) { if (oneColumn) TileColumn(quick, scroll) { end } else TileRows(quick, 2, gap = 8.dp) }
                    }
                }
            } else {
                if (req.coreConfig.statesSupported) {
                    SectionTitle("Saves")
                    val at = androidx.compose.foundation.lazy.rememberLazyListState()
                    // no wider than the air beside a slot with the focus, which is never dimmed
                    LazyRow(Modifier.fireSideFade({ if (at.canScrollBackward) 1f else 0f }, { if (at.canScrollForward) 1f else 0f }, FireSpec.REACH), at, horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(vertical = FireSpec.EDGE)) {
                        itemsIndexed(state.entries) { i, e -> slots(i, e, Modifier.width(slotWidth()), false) }
                    }
                }
                SectionTitle("This game")
                // two tiles a row held sideways, one on a phone held upright
                TileRows(quick, if (upright()) 1 else 2)
            }
            if (!oneColumn) Spacer(Modifier.height(4.dp))
        }
        if (showHints()) {
            // over the game the bar keeps its warm band, so the hints stay readable
            FireBottomBar(
                f,
                kitHints(
                    if (focusedSlot >= 0) {
                        val used = state.entries.getOrNull(focusedSlot)?.enabled == true && focusedSlot !in deleted
                        // in an empty slot A saves (X does the same there), and there is nothing to delete
                        if (used) listOf("A" to "Load", "X" to "Save here", "Y" to "Delete", "B" to "Resume") else listOf("A" to "Save here", "B" to "Resume")
                    } else {
                        listOf("A" to "Select", "B" to "Resume")
                    },
                ),
                side = sidePad(),
                // under a window's dimmed layer there is no edge above the bar
                band = LocalWindowHints.current?.now == null,
            )
        }
    }
}

/** SAVES and QUICK above the two blocks side by side: the caps of the board, without the air of a section title. */
@Composable
private fun BlockTitle(text: String) =
    androidx.compose.foundation.text.BasicText(
        text.uppercase(),
        Modifier.padding(start = 6.dp),
        style = com.swordfish.lemuroid.app.flint.ui.firelight.fireCaps(LocalPal.current.sub),
        maxLines = 1,
    )

/**
 * A save slot: its picture (or a dashed empty frame), "Slot n" and when. In the 2×2 grid ([row]) the picture sits at the left
 * of the words, so all four fit beside the quick tiles.
 */
@Composable
private fun SlotCard(
    title: String,
    /** When it was saved, null for an empty slot. */
    savedAt: Long?,
    preview: android.graphics.Bitmap?,
    used: Boolean,
    modifier: Modifier,
    row: Boolean,
    /** The round button of a used slot for a finger, with where it is; null where the hints say what X and Y do. */
    onMore: ((androidx.compose.ui.geometry.Rect) -> Unit)?,
    onFocus: () -> Unit,
    onBlur: () -> Unit,
    onClick: () -> Unit,
) {
    val p = LocalPal.current
    FocusBox(
        onClick,
        modifier.onFocusChanged { if (it.hasFocus) onFocus() else onBlur() },
        RoundedCornerShape(16.dp),
        background = p.surface,
        elevate = false,
        onFocus = onFocus,
        kind = FireFocusKind.Grow,
        radius = 16.dp,
    ) {
        val inside = LocalPal.current
        val f = LocalFire.current
        val pic = RoundedCornerShape(if (row) 10.dp else 12.dp)
        val picture: @Composable (Modifier) -> Unit = { m ->
            Box(
                (if (row) m else m.aspectRatio(16f / 9f)).clip(pic)
                    .then(
                        if (used) {
                            Modifier.background(f.bg)
                        } else {
                            // an empty slot: a dashed frame
                            Modifier.drawBehind {
                                drawRoundRect(
                                    f.line.copy(alpha = 0.9f),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 6f))),
                                )
                            }
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (preview != null) {
                    Image(preview.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else if (used) {
                    SubLabel("No picture", size = FireType.CAPS)
                }
            }
        }
        if (row) {
            // the Main board's slot in the 2×2 grid: the picture 52 high across the card, "Slot n" and when under it, so the lower
            // slots end well above the hint bar
            Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                picture(Modifier.fillMaxWidth().height(52.dp))
                Column(Modifier.padding(horizontal = 4.dp).padding(bottom = 2.dp)) {
                    Label(title, size = FireType.HINT, weight = FontWeight.SemiBold)
                    SlotDate(savedAt, inside.sub)
                }
            }
        } else {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                picture(Modifier.fillMaxWidth())
                if (onMore != null) {
                    Row(Modifier.padding(start = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Label(title, size = FireType.HINT, weight = FontWeight.SemiBold)
                            SlotDate(savedAt, inside.sub)
                        }
                        val at = remember { arrayOf(androidx.compose.ui.geometry.Rect.Zero) }
                        com.swordfish.lemuroid.app.flint.ui.firelight.FireIconButton(
                            com.swordfish.lemuroid.app.flint.ui.firelight.FireIcons.more,
                            "More for $title",
                            f,
                            focused = false,
                            // an element of its own for screen readers: else it is read as a part of the card, whose press loads the slot
                            modifier = Modifier.onGloballyPositioned { at[0] = it.boundsInWindow() }.semantics(mergeDescendants = true) {},
                            style = com.swordfish.lemuroid.app.flint.ui.firelight.FireButtonStyle.Solid,
                            animate = LocalFireAnimate.current,
                        ) { onMore(at[0]) }
                    }
                } else {
                    Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Label(title, Modifier.weight(1f), FireType.HINT, weight = FontWeight.SemiBold)
                        SlotDate(savedAt, inside.sub)
                    }
                }
            }
        }
    }
}

/** When a slot was saved, short: "Dec 17, 8:33 PM", by the device's language and its 12 or 24 hour clock. */
private object SlotTimes {
    private fun text(
        at: Long,
        parts: String,
    ): String {
        val l = java.util.Locale.getDefault()
        return java.text.SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(l, parts), l).format(java.util.Date(at))
    }

    fun day(
        ctx: android.content.Context,
        at: Long,
    ): String = text(at, "MMMd")

    fun time(
        ctx: android.content.Context,
        at: Long,
    ): String = text(at, if (android.text.format.DateFormat.is24HourFormat(ctx)) "Hm" else "hma")
}

/** The date on a slot's card. Where it doesn't fit on one line, the time stands on a second one. */
@Composable
private fun SlotDate(
    savedAt: Long?,
    color: Color,
) {
    if (savedAt == null) {
        Label("Empty", size = FireType.CAPS, color = color, maxLines = 1)
        return
    }
    val ctx = LocalContext.current
    val day = remember(savedAt) { SlotTimes.day(ctx, savedAt) }
    val time = remember(savedAt) { SlotTimes.time(ctx, savedAt) }
    // the first of the two that fits: nothing of the other is drawn
    androidx.compose.ui.layout.SubcomposeLayout { room ->
        val one = subcompose(0) { Label("$day, $time", size = FireType.CAPS, color = color, maxLines = 1) }.first()
        val fits = !room.hasBoundedWidth || one.maxIntrinsicWidth(androidx.compose.ui.unit.Constraints.Infinity) <= room.maxWidth
        val what =
            if (fits) {
                one
            } else {
                subcompose(1) {
                    Column {
                        Label(day, size = FireType.CAPS, color = color, maxLines = 1)
                        Label(time, size = FireType.CAPS, color = color, maxLines = 1)
                    }
                }.first()
            }
        val p = what.measure(room.copy(minWidth = 0, minHeight = 0))
        layout(p.width, p.height) { p.place(0, 0) }
    }
}

/**
 * A save slot's small menu for a finger (the kit's [com.swordfish.lemuroid.app.flint.ui.firelight.FirePopupMenu]): under its button, or above it where there is no room, always
 * inside the screen and never over the button, which stays lit. A tap beside it closes it, so it needs no Cancel.
 */
@Composable
private fun SlotMenuHost(
    m: SlotMenu,
    close: () -> Unit,
    /** Closes without a sound: what was chosen makes its own. */
    chosen: () -> Unit,
) {
    val f = LocalFire.current
    val first = rememberAutoFocus(m)
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        var at by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        var high by remember { mutableIntStateOf(0) }
        val button = m.button.translate(-at)
        com.swordfish.lemuroid.app.flint.ui.firelight.FireMenuScrim(
            f,
            button,
            null,
            Modifier.fillMaxSize()
                .onGloballyPositioned { at = it.positionInWindow() }
                .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { close() },
        )
        val density = androidx.compose.ui.platform.LocalDensity.current
        val edge = with(density) { FireSpec.EDGE.toPx() }
        val gap = with(density) { 8.dp.toPx() }
        val wide = with(density) { com.swordfish.lemuroid.app.flint.ui.firelight.FireMenuSpec.POPUP_WIDTH.toPx() }
        val x = (button.right - wide).coerceIn(edge, maxOf(edge, constraints.maxWidth - wide - edge))
        val under = button.bottom + gap
        val y = if (under + high + edge <= constraints.maxHeight) under else maxOf(edge, button.top - gap - high)
        com.swordfish.lemuroid.app.flint.ui.firelight.FirePopupMenu(
            f,
            Modifier
                .offset { androidx.compose.ui.unit.IntOffset(x.toInt(), y.toInt()) }
                .onSizeChanged { high = it.height }
                // measured first, so it never jumps
                .graphicsLayer { alpha = if (high > 0) 1f else 0f }
                .holdFocus(m, first, over = true)
                .focusGroup(),
            // over a game: solid
            overContent = true,
            animate = LocalFireAnimate.current,
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Label(m.title, size = FireType.ROW, weight = FontWeight.SemiBold)
                SubLabel(m.time, size = FireType.SMALL, maxLines = 1)
            }
            MenuRows {
                row {
                    FocusBox({ chosen(); m.onSave() }, Modifier.fillMaxWidth(), plain = true, focusRequester = first) {
                        com.swordfish.lemuroid.app.flint.ui.firelight.FireRow("Save here", f, LocalItemFocused.current, sub = "Replaces this save", animate = LocalFireAnimate.current)
                    }
                }
                row {
                    FocusBox({ chosen(); m.onDelete() }, Modifier.fillMaxWidth(), plain = true) {
                        com.swordfish.lemuroid.app.flint.ui.firelight.FireRow("Delete\u2026", f, LocalItemFocused.current, animate = LocalFireAnimate.current)
                    }
                }
            }
        }
    }
}

/** Four save slots share the width of the menu, each between 150 and 220 wide (a narrow screen scrolls them). */
@Composable
private fun slotWidth(): androidx.compose.ui.unit.Dp =
    ((LocalScreenSize.current.width - sidePad() * 2 - 14.dp * 3) / 4).coerceIn(150.dp, 220.dp)

/**
 * Tiles below each other, 4 apart. Where more follow below the edge of the screen ([end], in the window) they stand up to 10 apart, so the
 * edge goes through one of which enough is left to read it through the soft fade: one sees that it goes on.
 */
@Composable
private fun TileColumn(
    tiles: List<@Composable (Modifier) -> Unit>,
    scroll: androidx.compose.foundation.ScrollState,
    end: () -> Float?,
) {
    // where the first one begins while nothing is scrolled
    var top by remember { mutableStateOf<Float?>(null) }
    androidx.compose.ui.layout.Layout({ tiles.forEach { it(Modifier) } }, Modifier.fillMaxWidth().onGloballyPositioned { top = it.positionInWindow().y + scroll.value }) { parts, c ->
        val all = parts.map { it.measure(c.copy(minWidth = c.maxWidth, minHeight = 0)) }
        val room = end()?.let { e -> top?.let { e - it } }

        // how much of the tile at the edge is seen, or null where the edge goes through none
        fun seen(gap: Int): Float? {
            var y = 0f
            all.forEach { p ->
                if (room != null && room > y && room < y + p.height) return (room - y) / p.height
                y += p.height + gap
            }
            return null
        }
        val least = 4.dp.roundToPx()
        val fits = room == null || all.sumOf { it.height } + least * (all.size - 1) <= room
        val gap = if (fits) least else (least..10.dp.roundToPx()).minByOrNull { seen(it)?.let { s -> kotlin.math.abs(s - 0.75f) } ?: 1f } ?: least
        layout(c.maxWidth, all.sumOf { it.height } + gap * (all.size - 1).coerceAtLeast(0)) {
            var y = 0
            all.forEach { it.placeRelative(0, y); y += it.height + gap }
        }
    }
}

/** Tiles in rows of [cols], equal widths; a short last row keeps the same tile width. */
@Composable
private fun TileRows(
    tiles: List<@Composable (Modifier) -> Unit>,
    cols: Int,
    gap: androidx.compose.ui.unit.Dp = 12.dp,
) {
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        tiles.chunked(cols).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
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
        Modifier.fillMaxWidth().fireSolid(LocalFire.current, RoundedCornerShape(18.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(KitIcons.bolt, null, tint = p.accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Label(
                if (answer == 1) "This game starts with ${fastest.coreDisplayName} next time" else "This game runs slowly with ${current.coreDisplayName}",
                size = FireType.ROW,
                weight = FontWeight.SemiBold,
                maxLines = 2,
            )
        }
        if (answer == 1) {
            SubLabel("Go back to the library and start it again to use it now. Game settings can change it back.", size = FireType.SMALL, maxLines = 3)
        } else {
            SubLabel(
                "${fastest.coreDisplayName} is the fastest core for ${ctx.getString(system.titleResId)}. " + (com.swordfish.lemuroid.app.flint.CoreSpeed.note(fastest) ?: ""),
                size = FireType.SMALL,
                maxLines = 3,
            )
            CompositionLocalProvider(LocalNoGlass provides true) { androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HButton({
                    FlintPrefs.setGameCore(ctx, req.game.id, fastest.name)
                    answer = 1
                }, label = "Use ${fastest.coreDisplayName} for this game", kind = BtnKind.Primary, size = 40.dp)
                HButton({
                    FlintPrefs.setSpeedTipOff(ctx, req.game.id)
                    answer = 2
                }, label = "Not for this game", kind = BtnKind.Quiet, size = 40.dp)
            } }
        }
    }
}

/** The tiles stand in one column: the name whole at the left, the value at the right. */
private val LocalWholeName = androidx.compose.runtime.staticCompositionLocalOf { false }

/**
 * A quick tile of the pause menu: icon, name, and below it its state, with a lit ember when it is on. Tiles stand close
 * together in their two columns, so their focus is the dense one, inside the tile.
 */
@Composable
private fun QuickTile(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    value: String,
    on: Boolean,
    onClick: () -> Unit,
) {
    val p = LocalPal.current
    // the board: one line 36 high, the icon, the name and at the right its state, with a lit ember when it is on
    FocusBox(onClick, modifier.height(36.dp), RoundedCornerShape(18.dp), background = p.surface, elevate = false, kind = FireFocusKind.Dense, radius = 18.dp) {
        val inside = LocalPal.current
        val f = LocalFire.current
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, null, tint = com.swordfish.lemuroid.app.flint.ui.firelight.fireInk(LocalItemFocused.current, f.onFocusAccent, f.text, com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate.current), modifier = Modifier.size(16.dp))
            if (LocalWholeName.current) {
                // the name is always whole; only a very long value (a controller's name) gives way
                Label(title, size = FireType.HINT, weight = FontWeight.SemiBold, maxLines = 1)
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                    if (on) FireEmberDot(true, f)
                    Label(value, Modifier.weight(1f, fill = false), size = FireType.SMALL, color = inside.sub, maxLines = 1)
                }
            } else {
                Label(title, Modifier.weight(1f), FireType.HINT, weight = FontWeight.SemiBold)
                if (on) FireEmberDot(true, f)
                Label(value, size = FireType.SMALL, color = inside.sub, maxLines = 1)
            }
        }
    }
}

/** A switch among the quick tiles: says its state, On or Off. */
@Composable
private fun QuickToggle(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    on: Boolean,
    onClick: () -> Unit,
) = QuickTile(modifier, icon, title, if (on) "On" else "Off", on, onClick)

@Composable
private fun QuickChoice(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    value: String,
    on: Boolean = true,
    onClick: () -> Unit,
) = QuickTile(modifier, icon, title, value, on, onClick)

/** A tile that opens a page of the game's settings; [value] says what is set there. */
@Composable
private fun NavCard(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
) = QuickTile(modifier, icon, title, value, false, onClick)

private fun Modifier.graphicsFlip(): Modifier = this.graphicsLayer { scaleX = -1f }

/** The game settings sit at the right, so the paused game stays visible beside them. */
@Composable
private fun SidePanel(
    compact: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    val f = LocalFire.current
    val shape = RoundedCornerShape(topStart = FireSpec.CARD_RADIUS, bottomStart = FireSpec.CARD_RADIUS)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
        Column(
            Modifier.fillMaxHeight().width(sheetWidth(560.dp, 420.dp))
                .clip(shape)
                .fireSolid(f, shape)
                .holdFocus(Unit)
                .focusGroup(),
        ) { content() }
    }
}

/** Bumped after a change inside the game settings, so every row shows its new value. */
internal object MenuVersion {
    var value by mutableIntStateOf(0)
}

/**
 * Picture, Controls and Core options: a page over the still of the game (FireCauldronMenuPage), the settings on the left
 * and what the focused one does at the right. L1 and R1 switch pages; B goes back to the menu.
 */
@Composable
private fun SettingsPanel(
    req: GameMenuActivity.GameMenuRequest,
    nav: GameMenuNav,
    onResult: (Intent.() -> Unit) -> Unit,
) {
    val ctx = LocalContext.current
    val f = LocalFire.current
    MenuVersion.value
    val titles = listOf("Picture", "Controller", "Core options")
    val intro =
        listOf(
            "Shaders and the HD mode apply after a restart of the game.",
            "The controller for this game: its buttons, and the touch controls.",
            "Settings of the " + req.coreConfig.coreID.coreDisplayName + " core. They apply as soon as you go back to the game.",
        )
    var aboutTitle by remember(nav.tab) { mutableStateOf(titles[nav.tab]) }
    var aboutText by remember(nav.tab) { mutableStateOf(intro[nav.tab]) }
    val core = req.coreConfig.coreID.coreDisplayName
    // core options reach the core as the game goes on (Cauldron hands them over each time the game comes back)
    val coreLine = "A setting of the $core core. It applies as soon as you go back to the game."
    val fallback: (String) -> String? = { title ->
        when {
            nav.tab == 2 -> coreLine
            title == "Rumble" -> "The controller shakes when the game asks for it, where the controller can."
            title == "HD mode" -> "Sharper picture for 3D systems; it needs more power. It applies after a restart of the game."
            title.startsWith("Tilt: ") -> "Tilting the device presses these buttons in this game. Choose it to use it."
            else -> null
        }
    }
    val sink = remember(nav.tab) { AboutSink(fallback) { t, d -> aboutTitle = t; aboutText = d } }
    val width = LocalScreenSize.current.width
    val wide = width >= 700.dp
    val picture: (@Composable ColumnScope.() -> Unit)? = if (nav.tab == 0) { { GamePicture(req, pictureRoom(aboutTitle, aboutText)) } } else { null }
    val noOptions = nav.tab == 2 && (req.coreOptions + req.advancedCoreOptions).isEmpty()
    val emptyState: (@Composable ColumnScope.() -> Unit)? =
        if (noOptions) {
            {
                if (LocalScreenSize.current.height > 300.dp) com.swordfish.lemuroid.app.flint.ui.firelight.FireDimMark(com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Cauldron, f)
                androidx.compose.foundation.text.BasicText("No options", style = com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle(com.swordfish.lemuroid.app.flint.ui.firelight.FireType.CARD_TITLE, f.text), maxLines = 1)
                SubLabel("The $core core has no settings to change.", size = FireType.BODY, maxLines = 3)
            }
        } else {
            null
        }
    FireCauldronMenuPage(
        titles[nav.tab],
        req.game.displayName() + " \u00B7 Paused",
        f,
        if (noOptions) titles[2] else aboutTitle,
        if (noOptions) "Settings the emulator core offers for this system. $core offers none." else aboutText,
        Modifier.holdFocus(nav.tab to noOptions).focusGroup(),
        // a page without settings has nothing for A to change
        hints = kitHints(whileItWorks(listOf("L1/R1" to "Page") + (if (noOptions) emptyList() else listOf("A" to "Change")) + listOf("B" to "Back to the menu"))),
        bar = showHints(),
        side = sidePad(),
        about = wide,
        aboutExtra = picture,
        tabs = titles.map { com.swordfish.lemuroid.app.flint.ui.firelight.FireTab(it) },
        active = nav.tab,
        keys = showHints(),
        animate = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate.current,
        tabModifier = { i ->
            Modifier.clickable(interactionSource = androidx.compose.foundation.interaction.MutableInteractionSource(), indication = null) {
                if (i != nav.tab) {
                    com.swordfish.lemuroid.app.flint.Sounds.tab()
                    nav.tab = i
                }
            }
        },
        onKey = { nav.turn(it) },
        // the board: 248 wide
        aboutWidth = ABOUT_WIDE,
        status = { if (!upright()) StatusBar() },
        empty = emptyState,
        onBack = if (showHints()) null else ({ com.swordfish.lemuroid.app.flint.Sounds.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back) { nav.back() } }),
    ) {
        val first = rememberAutoFocus(nav.tab)
        CompositionLocalProvider(LocalAbout provides sink) {
            when (nav.tab) {
                0 -> PicturePage(req, ctx, first)
                1 -> ControlsPage(req, ctx, first, onResult)
                else -> CorePage(req, ctx, first)
            }
        }
    }
}

/** How high the paused game is under the words of its panel: [panel] is the panel's height inside its edges, 0 until it is known. */
private class PictureRoom {
    var panel by mutableIntStateOf(0)
    var high by mutableStateOf(PICTURE_LEAST)

    /** A little more air above the picture, where there is room for it. */
    var air by mutableStateOf(0.dp)
}

/** The width of the panel on the pages in the game, and what is free inside it. */
private val ABOUT_WIDE = 248.dp
private val ABOUT_FREE = ABOUT_WIDE - 48.dp

/** The smallest the paused game gets: a little over half the panel's width. */
private val PICTURE_LEAST = 57.dp

/** The words of the panel come first, whole; the picture takes what is left below them, up to the panel's width. Measured as the kit's panel does. */
@Composable
private fun pictureRoom(
    title: String,
    text: String,
): PictureRoom {
    val f = LocalFire.current
    val it = remember { PictureRoom() }
    val words = androidx.compose.ui.text.rememberTextMeasurer()
    with(androidx.compose.ui.platform.LocalDensity.current) {
        val wide = androidx.compose.ui.unit.Constraints(maxWidth = ABOUT_FREE.roundToPx())
        val high =
            listOf(
                "ABOUT THIS SETTING" to com.swordfish.lemuroid.app.flint.ui.firelight.fireCaps(f.sub),
                title to com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle(FireType.CARD_TITLE, f.text),
                text to com.swordfish.lemuroid.app.flint.ui.firelight.fireText(FireType.BODY, f.sub).copy(lineHeight = 24.sp),
            ).sumOf { (t, s) -> words.measure(t, s, constraints = wide).size.height }
        // 10 between each of the three, before the picture's column and inside it
        if (it.panel > 0) {
            val left = (it.panel - high).toDp() - 41.dp
            it.air = if (left >= PICTURE_LEAST + 6.dp) 6.dp else 0.dp
            it.high = (left - it.air).coerceIn(PICTURE_LEAST, ABOUT_FREE * 9f / 16f)
        }
    }
    return it
}

/**
 * The paused game on the Picture page: sharp, 16:9, the width of the panel, drawn with the shader chosen here, so a change
 * shows at once. The shader is drawn over the still the way it looks (scan lines, the LCD grid, sharp or smooth pixels);
 * the game itself uses it from its next start.
 */
@Composable
private fun GamePicture(
    req: GameMenuActivity.GameMenuRequest,
    room: PictureRoom,
) {
    val ctx = LocalContext.current
    val f = LocalFire.current
    MenuVersion.value
    val still = LocalPauseStill.current?.sharp
    val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
    val own = FlintPrefs.gameShader(ctx, req.game.id)
    val every = FlintPrefs.string(ctx, ctx.getString(R.string.pref_key_shader_filter), "auto")
    val chosen = own.ifBlank { every }
    val system = remember(req.game.systemId) { GameSystem.findById(req.game.systemId) }
    val shader =
        when (chosen) {
            "crt", "lcd", "sharp", "smooth" -> chosen
            // Auto: what the system uses
            else ->
                when (system.id) {
                    com.swordfish.lemuroid.lib.library.SystemID.GBA, com.swordfish.lemuroid.lib.library.SystemID.GBC, com.swordfish.lemuroid.lib.library.SystemID.GB,
                    com.swordfish.lemuroid.lib.library.SystemID.PSP, com.swordfish.lemuroid.lib.library.SystemID.NDS, com.swordfish.lemuroid.lib.library.SystemID.GG,
                    com.swordfish.lemuroid.lib.library.SystemID.LYNX, com.swordfish.lemuroid.lib.library.SystemID.NGP, com.swordfish.lemuroid.lib.library.SystemID.NGC,
                    com.swordfish.lemuroid.lib.library.SystemID.WS, com.swordfish.lemuroid.lib.library.SystemID.WSC, com.swordfish.lemuroid.lib.library.SystemID.NINTENDO_3DS,
                    -> "lcd"
                    else -> "crt"
                }
        }
    Spacer(Modifier.height(room.air))
    // (the panel is two up: the column with what stands under the words, then the panel itself, inside its edges)
    Box(Modifier.onGloballyPositioned { room.panel = it.parentLayoutCoordinates?.parentLayoutCoordinates?.size?.height ?: 0 }.height(room.high).aspectRatio(16f / 9f, matchHeightConstraintsFirst = true).clip(shape).background(f.bg)) {
        if (still != null) {
            Image(
                still,
                "The paused game",
                Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                filterQuality = if (shader == "smooth") androidx.compose.ui.graphics.FilterQuality.Medium else androidx.compose.ui.graphics.FilterQuality.None,
            )
            when (shader) {
                // dark lines between the rows, as on a tube
                "crt" ->
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        val step = 3.dp.toPx()
                        var y = 0f
                        while (y < size.height) {
                            drawRect(Color.Black.copy(alpha = 0.28f), topLeft = androidx.compose.ui.geometry.Offset(0f, y + step * 0.55f), size = androidx.compose.ui.geometry.Size(size.width, step * 0.45f))
                            y += step
                        }
                    }
                // a fine grid between the cells, as on a handheld's screen
                "lcd" ->
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        val step = 2.5.dp.toPx()
                        val line = Color.Black.copy(alpha = 0.18f)
                        var x = 0f
                        while (x < size.width) {
                            drawLine(line, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height), 0.6f)
                            x += step
                        }
                        var y = 0f
                        while (y < size.height) {
                            drawLine(line, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), 0.6f)
                            y += step
                        }
                    }
                else -> {}
            }
        } else {
            SubLabel("The picture of the game is not there yet.", Modifier.align(Alignment.Center).padding(12.dp), FireType.SMALL, 2)
        }
    }
}

@Composable
private fun PicturePage(
    req: GameMenuActivity.GameMenuRequest,
    ctx: android.content.Context,
    first: androidx.compose.ui.focus.FocusRequester,
) {
    readsSettings()
    val key = ctx.getString(R.string.pref_key_shader_filter)
    val values = ctx.resources.getStringArray(R.array.pref_key_shader_filter_values).toList()
    val names = ctx.resources.getStringArray(R.array.pref_key_shader_filter_display_names).toList()
    val system = remember(req.game.systemId) { GameSystem.findById(req.game.systemId) }
    if (LocalScreenSize.current.width < 700.dp) SubLabel("Shaders and the HD mode apply after a restart of the game.", Modifier.padding(6.dp), FireType.SMALL, 2)
    val own = FlintPrefs.gameShader(ctx, req.game.id)
    val ownIdx = (values.indexOf(own) + 1).coerceAtLeast(0)
    SegRow("Shader for this game", "Default follows the shader for every game", listOf("Default") + names, ownIdx, line = "Default: as for every game", focusRequester = first) {
        FlintPrefs.setGameShader(ctx, req.game.id, if (it == 0) "" else values[it - 1])
        MenuVersion.value++
    }
    val cur = values.indexOf(FlintPrefs.string(ctx, key, values.first())).coerceAtLeast(0)
    SegRow("Shader for every game", androidx.compose.ui.res.stringResource(system.shortTitleResId) + " and all other systems", names, cur, line = "For all systems") {
        FlintPrefs.setString(ctx, key, values[it])
        MenuVersion.value++
    }
    val hdKey = ctx.getString(R.string.pref_key_hd_mode)
    ToggleRow("HD mode", "Sharper picture for 3D systems, needs more power", FlintPrefs.bool(ctx, hdKey, false), line = "Sharper 3D, needs more power") {
        FlintPrefs.setBool(ctx, hdKey, it)
        MenuVersion.value++
    }
}

/** The pause menu's process has the controller's shortcuts through its own input manager (set by GameMenuActivity). */
object MenuInput {
    @Volatile var devices: com.swordfish.lemuroid.app.shared.input.InputDeviceManager? = null
}

/**
 * The board "Pause menu Controls page": Game buttons, Controller and On-screen, in the order they matter while playing; with
 * no controller connected the on-screen buttons come first. Names say what they change.
 */
@Composable
private fun ControlsPage(
    req: GameMenuActivity.GameMenuRequest,
    ctx: android.content.Context,
    first: androidx.compose.ui.focus.FocusRequester,
    onResult: (Intent.() -> Unit) -> Unit,
) {
    val withController = playingWith() != null
    if (withController) {
        GameButtonsSection(req, ctx, first)
        ControllerSection(req, ctx, null, onResult)
        OnScreenSection(req, ctx, null, withController, onResult)
    } else {
        OnScreenSection(req, ctx, first, withController, onResult)
        GameButtonsSection(req, ctx, null)
        ControllerSection(req, ctx, null, onResult)
    }
}

/** Game buttons (every game), then the switch for the core's own buttons and, when on, a row per button of its pad. */
@Composable
private fun GameButtonsSection(
    req: GameMenuActivity.GameMenuRequest,
    ctx: android.content.Context,
    first: androidx.compose.ui.focus.FocusRequester?,
) {
    readsSettings()
    val picker = LocalPicker.current
    val GB = com.swordfish.lemuroid.app.flint.GameButtons
    GroupTitle("Game buttons")
    val layouts = com.swordfish.lemuroid.app.flint.GameButtons.Layout.values().toList()
    val layout = GB.layout(ctx)
    SettingRow("Game buttons", "Which button is the game's A, in every game", layout.title, line = "Which one is the game's A", opens = true, focusRequester = first) {
        picker?.invoke(
            com.swordfish.lemuroid.app.flint.Dlg.Pick("Game buttons", layouts.map { it.title }, layouts.indexOf(layout), subs = layouts.map { it.sub }) { i ->
                GB.setLayout(ctx, layouts[i])
                MenuVersion.value++
            },
        )
    }
    val core = req.coreConfig.coreID
    val pad = req.coreConfig.controllerConfigs[0]?.firstOrNull()?.touchControllerID ?: return
    val buttons = remember(pad) { com.swordfish.lemuroid.app.flint.PadLayouts.gameButtons(pad) }
    val on = GB.ownOn(ctx, core.coreName)
    ToggleRow(
        "Own buttons for " + core.coreDisplayName,
        if (on) "These buttons for every game with " + core.coreDisplayName else "Off: every game with " + core.coreDisplayName + " uses the layout above",
        on,
        line = if (on) "For every game with this core" else "Off: the layout above",
    ) {
        GB.setOwnOn(ctx, core.coreName, it)
        MenuVersion.value++
    }
    if (on) {
        val map = GB.ownComplete(ctx, core.coreName, buttons.map { it.first })
        buttons.forEach { (game, name) ->
            val physical = map[game] ?: return@forEach
            SettingRow(name, null, trailing = { com.swordfish.lemuroid.app.flint.ui.firelight.FireHintKey(com.swordfish.lemuroid.app.flint.ButtonLetters.printed(ctx, keyName(physical)), LocalFire.current, dim = !LocalItemFocused.current, size = FireSpec.HINT_KEY_COMPACT) }) {
                picker?.invoke(
                    com.swordfish.lemuroid.app.flint.Dlg.Capture(
                        "Press a button for $name",
                        "The game's $name, for every game with ${core.coreDisplayName}. Any button of your controller, also the one that goes back. Wait 5 seconds to keep the one it has.",
                    ) { code ->
                        GB.assign(ctx, core.coreName, buttons.map { it.first }, game, code)
                        MenuVersion.value++
                    },
                )
            }
        }
    }
}

/** The name of a controller button as its hint key shows it. */
private fun keyName(code: Int): String =
    when (code) {
        android.view.KeyEvent.KEYCODE_BUTTON_A -> "A"
        android.view.KeyEvent.KEYCODE_BUTTON_B -> "B"
        android.view.KeyEvent.KEYCODE_BUTTON_X -> "X"
        android.view.KeyEvent.KEYCODE_BUTTON_Y -> "Y"
        android.view.KeyEvent.KEYCODE_BUTTON_L1 -> "L1"
        android.view.KeyEvent.KEYCODE_BUTTON_R1 -> "R1"
        android.view.KeyEvent.KEYCODE_BUTTON_L2 -> "L2"
        android.view.KeyEvent.KEYCODE_BUTTON_R2 -> "R2"
        android.view.KeyEvent.KEYCODE_BUTTON_THUMBL -> "L3"
        android.view.KeyEvent.KEYCODE_BUTTON_THUMBR -> "R3"
        android.view.KeyEvent.KEYCODE_BUTTON_SELECT -> "Select"
        android.view.KeyEvent.KEYCODE_BUTTON_START -> "Start"
        android.view.KeyEvent.KEYCODE_BUTTON_MODE -> "Home"
        else -> com.swordfish.lemuroid.app.shared.input.InputKey(code).displayName()
    }

/** The controller each port had when the game started: this process lives as long as the game, and the first menu reads it before anything changes. */
private val startedWith = mutableMapOf<String, String>()

/** "Restart now" after another controller was chosen (the mockup "Restart now"): what a restart does with the player's place. */
internal fun restartQuestion(
    ctx: android.content.Context,
    game: String,
    port: Int,
    pad: String,
    statesSupported: Boolean,
    onYes: () -> Unit,
): com.swordfish.lemuroid.app.flint.Dlg.Confirm {
    // without the auto save (switched off, or a core without save states) the game starts from its beginning
    val keeps = statesSupported && FlintPrefs.bool(ctx, ctx.getString(R.string.pref_key_autosave), true)
    val after =
        if (keeps) {
            "Cauldron saves where you are, starts the game again and carries on there."
        } else {
            "The game starts from its beginning, as there is no auto save. Save inside the game first."
        }
    return com.swordfish.lemuroid.app.flint.Dlg.Confirm("Restart $game now?", "Controller ${port + 1} changes to $pad with the next start. $after", "Restart now", danger = !keeps, no = "Later", onYes = onYes)
}

/** Rumble, the pad the game sees per port, Tilt, the menus' confirm button and the controller's shortcuts. */
@Composable
private fun ControllerSection(
    req: GameMenuActivity.GameMenuRequest,
    ctx: android.content.Context,
    first: androidx.compose.ui.focus.FocusRequester?,
    onResult: (Intent.() -> Unit) -> Unit,
) {
    readsSettings()
    val picker = LocalPicker.current
    GroupTitle("Controller")
    val rumble = ctx.getString(R.string.pref_key_enable_rumble)
    ToggleRow("Rumble", null, FlintPrefs.bool(ctx, rumble, false), first) {
        FlintPrefs.setBool(ctx, rumble, it)
        MenuVersion.value++
    }
    req.coreConfig.controllerConfigs.filter { it.value.size >= 2 }.toSortedMap().forEach { (port, configs) ->
        val key = ControllerConfigsManager.getSharedPreferencesId(req.game.systemId, req.coreConfig.coreID, port)
        val names = configs.map { it.name }
        val cur = names.indexOf(FlintPrefs.string(ctx, key, names.first())).coerceAtLeast(0)
        val titles = configs.map { ctx.getString(it.displayName) }
        val inUse = startedWith.getOrPut(key) { names[cur] }
        // asked once the list is closed and its row has the focus back, so Later leads back to that row
        var ask by remember(key) { mutableStateOf<Int?>(null) }
        androidx.compose.runtime.LaunchedEffect(ask) {
            val i = ask ?: return@LaunchedEffect
            kotlinx.coroutines.delay(250)
            ask = null
            picker?.invoke(
                restartQuestion(ctx, req.game.displayName(), port, titles[i], req.coreConfig.statesSupported) {
                    onResult { putExtra(GameMenuContract.RESULT_START_AGAIN, true) }
                },
            )
        }
        SettingRow("Controller ${port + 1}", "The pad the game sees. A change applies the next time the game starts", titles[cur], line = "From the next start of the game", opens = true) {
            picker?.invoke(
                com.swordfish.lemuroid.app.flint.Dlg.Pick("Controller ${port + 1}", titles, cur, subs = titles.map { "Applies the next time the game starts" }) { i ->
                    FlintPrefs.setString(ctx, key, names[i])
                    MenuVersion.value++
                    // nothing to restart for when it is the one the game has already
                    if (i != cur && names[i] != inUse) ask = i
                },
            )
        }
    }
    if (req.allTiltConfigurations.isNotEmpty()) {
        val entries = req.allTiltConfigurations.map { TiltConfigurationMenuEntry.fromTiltConfiguration(it) }
        val cur = entries.indexOfFirst { it.configuration == req.currentTiltConfiguration }.coerceAtLeast(0)
        val titles = entries.map { ctx.getString(it.descriptionId) }
        SettingRow("Tilt", "What tilting the device does in this game", titles.getOrNull(cur), line = "In this game", opens = true) {
            picker?.invoke(
                com.swordfish.lemuroid.app.flint.Dlg.Pick("Tilt", titles, cur) { i ->
                    onResult { putExtra(GameMenuContract.RESULT_CHANGE_TILT_CONFIG, entries[i].configuration) }
                },
            )
        }
    }
    if (hearthSetsButtons(ctx)) {
        val note = LocalMenuNote.current
        SetInHearthRow("Button layout", buttonLayout(ctx), "Set in Hearth: Use Hearth's button layout is on. Turn it off in Cauldron's Settings, Hearth, to choose here.", line = com.swordfish.lemuroid.app.flint.ui.firelight.FireSettingWords.LAYOUT_SUB, onTap = { note(HEARTH_SETS) })
    } else {
        ButtonLayoutRow { MenuVersion.value++ }
    }
    ShortcutsRow()
}

/** The controller in use's button combinations (pause menu, fast-forward, saving), the same list as in Settings. */
@Composable
private fun ShortcutsRow() {
    val ctx = LocalContext.current
    val picker = LocalPicker.current
    val manager = MenuInput.devices ?: return
    val device =
        remember {
            android.view.InputDevice.getDeviceIds().asSequence().mapNotNull { android.view.InputDevice.getDevice(it) }.firstOrNull { d ->
                !d.isVirtual && (d.sources and android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD
            }
        } ?: return
    val all by remember { manager.getGameShortcutsObservable() }.collectAsState(initial = emptyMap())
    val set = all[device].orEmpty().associateBy { it.type }
    val types = device.getLemuroidInputDevice().getSupportedShortcuts()
    val menu = set[com.swordfish.lemuroid.app.shared.settings.GameShortcutType.MENU]
    SettingRow("Shortcuts", menu?.let { "Pause menu: " + it.name } ?: "Button combinations for this controller", opens = true) {
        picker?.invoke(
            com.swordfish.lemuroid.app.flint.Dlg.Pick("Shortcuts", types.map { it.displayName() }, -1, subs = types.map { set[it]?.name ?: "Not set" }) { i ->
                ctx.startActivity(
                    Intent(ctx, com.swordfish.lemuroid.app.mobile.feature.input.GamePadShortcutBindingActivity::class.java).apply {
                        putExtra(com.swordfish.lemuroid.app.shared.input.ShortcutBindingUpdater.REQUEST_DEVICE, device)
                        putExtra(com.swordfish.lemuroid.app.shared.input.ShortcutBindingUpdater.REQUEST_SHORTCUT_TYPE, types[i].name)
                    },
                )
            },
        )
    }
}

/** On-screen: shown or hidden, style, opacity, fading, and the layout editor with the layout in use. */
@Composable
private fun OnScreenSection(
    req: GameMenuActivity.GameMenuRequest,
    ctx: android.content.Context,
    first: androidx.compose.ui.focus.FocusRequester?,
    withController: Boolean,
    onResult: (Intent.() -> Unit) -> Unit,
) {
    readsSettings()
    val picker = LocalPicker.current
    val modes = listOf("auto", "always", "never")
    GroupTitle("Touch controls")
    val mode = FlintPrefs.touchMode(ctx)
    SegRow(
        "Touch controls",
        when {
            mode == "auto" && withController -> "Hidden while a controller is connected"
            mode == "auto" -> "Shown: no controller is connected"
            else -> "Auto hides them while a controller is connected. Show and Hide keep them that way."
        },
        listOf("Auto", "Show", "Hide"),
        modes.indexOf(mode).coerceAtLeast(0),
        line = if (mode == "auto") (if (withController) "Hidden: a controller is there" else "Shown: no controller") else "In every game",
        focusRequester = first,
    ) {
        FlintPrefs.setTouchMode(ctx, modes[it])
        MenuVersion.value++
    }
    val styles = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadStyle.values().toList()
    val style = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadStyle.of(FlintPrefs.padStyle(ctx))
    SettingRow("Touch controls style", "How the touch controls look, in every game", style.title, line = "In every game", opens = true) {
        picker?.invoke(
            com.swordfish.lemuroid.app.flint.Dlg.Pick("Touch controls style", styles.map { it.title }, styles.indexOf(style)) { i ->
                FlintPrefs.setPadStyle(ctx, styles[i].key)
                PadStyleVersion.value.intValue++
                MenuVersion.value++
            },
        )
    }
    val opacity = FlintPrefs.padOpacity(ctx)
    SettingRow("Touch controls opacity", "All touch controls at once, in every game", "$opacity%", line = "In every game", opens = true) {
        picker?.invoke(buttonOpacityDialog(ctx) { MenuVersion.value++ })
    }
    FadeRow { MenuVersion.value++ }
    val inUse = remember(MenuVersion.value) { layoutInUse(ctx, req) }
    SettingRow("Edit touch layout", inUse?.let { "In use: $it" } ?: "Move and resize the buttons", opens = true) {
        onResult { putExtra(GameMenuContract.RESULT_EDIT_TOUCH_CONTROLS, true) }
    }
}

/** Whose on-screen layout this game uses, in the editor bar's words. */
private fun layoutInUse(
    ctx: android.content.Context,
    req: GameMenuActivity.GameMenuRequest,
): String? {
    val pad = req.coreConfig.controllerConfigs[0]?.firstOrNull()?.touchControllerID ?: return null
    val portrait = ctx.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT
    val dm = ctx.resources.displayMetrics
    val w = dm.widthPixels / dm.density
    val h = dm.heightPixels / dm.density
    val system = runCatching { ctx.getString(GameSystem.findById(req.game.systemId).shortTitleResId) }.getOrDefault(req.game.systemId)
    return when (com.swordfish.lemuroid.app.flint.PadLayouts.load(ctx, pad, req.game.id, req.game.systemId, portrait, w, h).second) {
        com.swordfish.lemuroid.app.flint.PadLayouts.Scope.GAME -> "This game's layout"
        else -> "$system layout"
    }
}

/** The core's own options, plain rows with the value on the right; a core without options shows the empty state instead. */
@Composable
private fun CorePage(
    req: GameMenuActivity.GameMenuRequest,
    ctx: android.content.Context,
    first: androidx.compose.ui.focus.FocusRequester,
) {
    readsSettings()
    val all = req.coreOptions + req.advancedCoreOptions
    if (all.isEmpty()) return
    if (LocalScreenSize.current.width < 700.dp) SubLabel("Settings of the " + req.coreConfig.coreID.coreDisplayName + " core. They apply as soon as you go back to the game.", Modifier.padding(6.dp), FireType.SMALL, 2)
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
            SegRow(opt.getDisplayName(ctx), null, names, cur, focusRequester = fr) {
                FlintPrefs.setString(ctx, prefKey, values[it])
                MenuVersion.value++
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
        if (back != null) HButton(back, icon = KitIcons.back)
        Spacer(Modifier.width(12.dp))
        androidx.compose.foundation.text.BasicText("Swap disc", style = com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle(FireType.MENU_TITLE, LocalFire.current.text), maxLines = 1)
    }
    Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val first = rememberAutoFocus()
        (0 until req.numDisks).forEach { i ->
            SettingRow(
                "Disc ${i + 1}",
                if (i == req.currentDisk) "In the drive now" else null,
                focusRequester = if (i == req.currentDisk) first else null,
                ember = i == req.currentDisk,
            ) { onResult { putExtra(GameMenuContract.RESULT_CHANGE_DISK, i) } }
        }
    }
}

/** The name of the connected controller (a real one, not a virtual device), or null when none is connected. */
private fun playingWith(): String? =
    android.view.InputDevice.getDeviceIds().asSequence().mapNotNull { android.view.InputDevice.getDevice(it) }.firstOrNull { d ->
        !d.isVirtual &&
            ((d.sources and android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD ||
                (d.sources and android.view.InputDevice.SOURCE_JOYSTICK) == android.view.InputDevice.SOURCE_JOYSTICK)
    }?.name?.takeIf { it.isNotBlank() }
