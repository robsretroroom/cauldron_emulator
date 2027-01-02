@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.ui.focus.focusTarget
import androidx.compose.runtime.CompositionLocalProvider
import com.swordfish.lemuroid.app.flint.ui.firelight.FireMenuRows
import com.swordfish.lemuroid.app.flint.ui.firelight.FireTouchSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireType
import com.swordfish.lemuroid.app.flint.ui.firelight.fireListFade
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInWindow
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSideFade
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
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
import com.swordfish.lemuroid.app.flint.ui.firelight.fireFloat
import com.swordfish.lemuroid.app.flint.ui.firelight.fireSolid
import com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalItemFocused

/** Draws the open dialog over the screen. Focus stays inside it until it closes. */
@Composable
fun DialogHost(st: FlintState) {
    val d = st.dialog ?: return
    // what lies behind see-through menus is the page, also when a list comes back after a solid window
    com.swordfish.lemuroid.app.flint.ui.firelight.FireStillKeep(LocalFire.current)
    InWindow { DialogOf(st, d) }
}

@Composable
private fun DialogOf(
    st: FlintState,
    d: Dlg,
) {
    if (d is Dlg.Options) {
        GameSheetHost(st, d)
        return
    }
    if (d is Dlg.Update) {
        UpdateHost(st, d)
        return
    }
    if (d == Dlg.Changes) {
        ChangesHost(st)
        return
    }
    if (d == Dlg.About) {
        AboutHost(st)
        return
    }
    if (d == Dlg.StartMenu) {
        StartMenuHost(st)
        return
    }
    if (d == Dlg.View) {
        ViewHost(st)
        return
    }
    if (d is Dlg.Text) {
        TextHost(st, d)
        return
    }
    if (d is Dlg.Slider) {
        SliderHost(d, { st.dialog = null })
        return
    }
    DialogCard(st, d)
}

/** A text: held sideways, where Cauldron's own keys are, a page of its own ([TextPage]); else a window. Turning the device keeps what was typed. */
@Composable
private fun TextHost(
    st: FlintState,
    d: Dlg.Text,
) {
    val which = rememberWhichKeys()
    val text = remember(d) { mutableStateOf(d.value) }
    if (!which.android && !upright()) {
        // a page over the whole screen with a header of its own, no window: its buttons look as on every page
        CompositionLocalProvider(LocalNoGlass provides false) { TextPage(st, d, text) }
    } else DialogCard(st, d, which, text)
}

/** A window that only offers a list to choose one thing from, or what a game's row leads to: see-through with "See-through menus". Every other window is solid. */
internal fun Dlg.isList(): Boolean = this is Dlg.HowItPlays || this is Dlg.ArtworkAndName || this is Dlg.Pick && !solid

@Composable
private fun DialogCard(
    st: FlintState,
    d: Dlg,
    which: WhichKeys? = null,
    text: androidx.compose.runtime.MutableState<String>? = null,
) {
    val f = LocalFire.current
    val onKeys = remember { mutableStateOf(true) }
    // A and B are both the answer, so no item has the focus: it waits on a spot of the window that is no item and isn't seen
    val nowhere = if (st.asksForConfirm(d)) remember { FocusRequester() } else null
    // the artwork window covers the bar on a low screen
    val overBar = d is Dlg.Covers && artworkLow()
    WindowHints(
            when {
                // it stands where the hints would be: the page's own don't show around it either
                overBar -> emptyList()
                // the pressed button is the answer, A and B too
                d is Dlg.Capture || st.asksForConfirm(d) -> emptyList()
                d is Dlg.Info -> listOf("A" to d.close)
                // on the app's own keys, as on the page for a text: see TextDialog
                d is Dlg.Text && which?.android == false -> textHints(text?.value.orEmpty(), onKeys.value)
                // several are chosen, and B takes the choice back
                d is Dlg.ReplacePlatforms -> listOf("A" to "Select", "B" to "Cancel", "Start" to "Done")
                // Android's keyboard types the letters; B takes them back
                d is Dlg.Text -> listOf("A" to "Select", "B" to "Cancel")
                d == Dlg.Work && LocalRunning.current?.stop == null -> ONLY_CLOSE
                else -> SELECT_BACK
            },
    )
    Box(Modifier.fillMaxSize()) {
        // the dimmed layer that closes the dialog is a box of its own, behind the card (never around it)
        FireScrim(f, Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { st.dialog = null })
        // overlays stop above the hint bar. The buttons always keep their full height: what stands above them takes what they
        // leave and scrolls (WindowPart), by finger, and with the controller as the focus moves
        // the artwork window needs the whole height of a low screen, over the hint bar, so its buttons stay in view
        Box(Modifier.fillMaxSize().padding(bottom = if (overBar) 0.dp else FireSpec.BAR), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .padding(FireSpec.EDGE)
                // as Hearth's (kit 15): 520, a choice with long rows 640, the cover picker 720
                .widthIn(max = dialogWidth(d))
                .fillMaxWidth()
                .clip(RoundedCornerShape(FireSpec.CARD_RADIUS))
                .then(
                    if (d.isList()) {
                        Modifier.fireFloat(f, RoundedCornerShape(FireSpec.CARD_RADIUS), animate = LocalFireAnimate.current)
                    } else {
                        Modifier.fireSolid(f, RoundedCornerShape(FireSpec.CARD_RADIUS))
                    },
                )
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .holdFocus(d, nowhere)
                .focusGroup()
                .then(if (nowhere != null) Modifier.focusRequester(nowhere).focusTarget() else Modifier)
                .padding(com.swordfish.lemuroid.app.flint.ui.firelight.FireDialogSpec.PADDING),
            verticalArrangement = Arrangement.spacedBy(if (overBar) 8.dp else 12.dp),
        ) {
            when (d) {
                is Dlg.HowItPlays -> HowItPlaysDialog(st, d)
                is Dlg.ArtworkAndName -> ArtworkAndNameDialog(st, d)
                is Dlg.Options, is Dlg.Update, Dlg.Changes, Dlg.About, Dlg.View -> {}
                is Dlg.Replace -> ReplaceDialog(st, d)
                is Dlg.ReplacePlatforms -> ReplacePlatformsDialog(st, d)
                is Dlg.Covers -> CoversDialog(st, d.game)
                is Dlg.Keys -> KeysDialog(st, d)
                is Dlg.Text -> TextDialog(st, d, which ?: rememberWhichKeys(), text ?: remember(d) { mutableStateOf(d.value) }, onKeys)
                is Dlg.Pick -> PickDialog(st, d)
                is Dlg.Confirm -> ConfirmDialog(st, d)
                is Dlg.Info -> InfoDialog(st, d)
                is Dlg.Slider, Dlg.StartMenu -> {}
                Dlg.Work -> WorkDialog(st)
                is Dlg.Resume -> ResumeDialog(st, d)
                is Dlg.Notifications -> NotificationsDialog(st, d)
                is Dlg.Capture -> CaptureBody(d, { st.dialog = null })
            }
        }
        }
    }
}

/** A new version of Cauldron: the kit's dialog, the focus on Update. Later only closes it; the row and the badge stay. */
@Composable
private fun UpdateHost(
    st: FlintState,
    d: Dlg.Update,
) {
    val f = LocalFire.current
    val update = rememberAutoFocus()
    var onLater by remember { mutableStateOf(false) }
    var onUpdate by remember { mutableStateOf(false) }
    val close = { st.dialog = null }
    WindowHints(SELECT_BACK)
    Box(Modifier.fillMaxSize()) {
        FireScrim(f, Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() })
        Box(Modifier.fillMaxSize().padding(bottom = FireSpec.BAR), contentAlignment = Alignment.Center) {
            com.swordfish.lemuroid.app.flint.ui.firelight.FireUpdateDialog(
                st.updateState(),
                remember(d) { com.swordfish.lemuroid.app.flint.ui.firelight.fireUpdateNotes(d.release.notes) },
                f,
                Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}.holdFocus(d, update).focusGroup(),
                laterFocused = onLater,
                updateFocused = onUpdate,
                laterModifier = focusStop(close, { onLater = it }, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back),
                updateModifier =
                    focusStop({
                        close()
                        st.installUpdate()
                    }, { onUpdate = it }, update),
                animate = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate.current,
            )
        }
    }
}

/** The window "View", from the Start menu and from Settings, Library: the kit's. Choosing closes it, and so do B and a tap beside it. */
@Composable
private fun ViewHost(st: FlintState) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val f = LocalFire.current
    val now = remember { LibraryView.of(ctx) }
    val first = rememberAutoFocus()
    var at by remember { mutableStateOf<Int?>(null) }
    val rows =
        LibraryView.ALL.mapIndexed { i, v ->
            focusStop({
                st.dialog = null
                LibraryView.choose(ctx, v)
            }, { if (it) at = i else if (at == i) at = null }, if (v == now) first else null)
        }
    WindowHints(SELECT_BACK)
    Box(Modifier.fillMaxSize()) {
        FireScrim(f, Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { st.dialog = null })
        Box(Modifier.fillMaxSize().padding(bottom = FireSpec.BAR), contentAlignment = Alignment.Center) {
            com.swordfish.lemuroid.app.flint.ui.firelight.FireViewWindow(
                LibraryView.ALL,
                now,
                at,
                f,
                // a tap on the card itself does nothing
                Modifier.pointerInput(Unit) { detectTapGestures { } }.holdFocus(Dlg.View, first).focusGroup(),
                animate = LocalFireAnimate.current,
                rowModifier = { rows[it] },
            )
        }
    }
}

/** What changed in the installed version: the kit's dialog. Up and down scroll its points, Close has the focus. */
@Composable
private fun ChangesHost(st: FlintState) {
    val ctx = LocalContext.current
    val f = LocalFire.current
    val fr = rememberAutoFocus()
    var onClose by remember { mutableStateOf(true) }
    val close = { st.dialog = null }
    val scroll = androidx.compose.foundation.rememberScrollState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val stepPx = with(androidx.compose.ui.platform.LocalDensity.current) { 96.dp.toPx() }
    WindowHints(ONLY_CLOSE)
    Box(Modifier.fillMaxSize()) {
        FireScrim(f, Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() })
        Box(Modifier.fillMaxSize().padding(bottom = FireSpec.BAR), contentAlignment = Alignment.Center) {
            com.swordfish.lemuroid.app.flint.ui.firelight.FireChangesDialog(
                "Cauldron",
                com.swordfish.lemuroid.BuildConfig.VERSION_NAME,
                remember { com.swordfish.lemuroid.app.flint.Updates.installedNotes(ctx) },
                f,
                Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .onPreviewKeyEvent { e ->
                        val by =
                            when (e.nativeKeyEvent.keyCode) {
                                android.view.KeyEvent.KEYCODE_DPAD_DOWN -> stepPx
                                android.view.KeyEvent.KEYCODE_DPAD_UP -> -stepPx
                                else -> return@onPreviewKeyEvent false
                            }
                        if (e.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) scope.launch { scroll.animateScrollTo((scroll.value + by).toInt().coerceIn(0, scroll.maxValue)) }
                        true
                    }
                    .holdFocus(Dlg.Changes, fr)
                    .focusGroup(),
                name = com.swordfish.lemuroid.BuildConfig.UPDATE_NAME,
                closeFocused = onClose,
                closeModifier = focusStop(close, { onClose = it }, fr, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back),
                animate = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate.current,
                scroll = scroll,
            )
        }
    }
}

/** "About Cauldron": the kit's window. Up and down scroll it on a low screen, Close has the focus. */
@Composable
private fun AboutHost(st: FlintState) {
    val f = LocalFire.current
    val fr = rememberAutoFocus()
    var onClose by remember { mutableStateOf(true) }
    val close = { st.dialog = null }
    val scroll = androidx.compose.foundation.rememberScrollState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val stepPx = with(androidx.compose.ui.platform.LocalDensity.current) { 96.dp.toPx() }
    WindowHints(ONLY_CLOSE)
    Box(Modifier.fillMaxSize()) {
        FireScrim(f, Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() })
        Box(Modifier.fillMaxSize().padding(bottom = FireSpec.BAR), contentAlignment = Alignment.Center) {
            com.swordfish.lemuroid.app.flint.ui.firelight.FireAboutDialog(
                com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Cauldron,
                com.swordfish.lemuroid.BuildConfig.VERSION_NAME,
                "The emulator for Hearth.",
                f,
                Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .onPreviewKeyEvent { e ->
                        val by = if (e.key == Key.DirectionDown) stepPx else if (e.key == Key.DirectionUp) -stepPx else return@onPreviewKeyEvent false
                        if (e.type == KeyEventType.KeyDown) scope.launch { scroll.animateScrollTo((scroll.value + by).toInt().coerceIn(0, scroll.maxValue)) }
                        true
                    }
                    .holdFocus(Dlg.About, fr)
                    .focusGroup(),
                basedOn =
                    listOf(
                        "Based on Lemuroid by Filippo Scognamiglio and contributors, and on Retrograde.",
                        "With LibretroDroid and the libretro cores. Every core keeps its own licence; some are for non-commercial use only.",
                    ),
                scroll = scroll,
            ) {
                com.swordfish.lemuroid.app.flint.ui.firelight.FireButton(
                    "Close",
                    f,
                    onClose,
                    focusStop(close, { onClose = it }, fr, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back),
                    style = com.swordfish.lemuroid.app.flint.ui.firelight.FireButtonStyle.Quiet,
                    animate = LocalFireAnimate.current,
                )
            }
        }
    }
}

/** How wide a dialog gets, as Hearth's (kit 15, FireDialogSpec): 520; a choice with long rows 640; the cover picker 720. */
private fun dialogWidth(d: Dlg): Dp =
    when (d) {
        is Dlg.Covers -> com.swordfish.lemuroid.app.flint.ui.firelight.FireDialogSpec.COVER
        is Dlg.Pick -> pickWidth(d)
        else -> com.swordfish.lemuroid.app.flint.ui.firelight.FireDialogSpec.MAX_WIDTH
    }

/** A choice whose rows carry a second line or tags (cores) has long rows: WIDE, as Hearth's two-folder choice. */
private fun pickWidth(d: Dlg.Pick): Dp =
    if (d.subs.orEmpty().any { !it.isNullOrBlank() } || d.tags.orEmpty().any { it.isNotEmpty() }) {
        com.swordfish.lemuroid.app.flint.ui.firelight.FireDialogSpec.WIDE
    } else {
        com.swordfish.lemuroid.app.flint.ui.firelight.FireDialogSpec.MAX_WIDTH
    }

/**
 * A pick list over the pause menu, which has no dialogs of its own: the same card, dimmed layer and rows as in the library.
 * [close] runs when it closes without a choice.
 */
@Composable
fun PickOverlay(
    d: Dlg.Pick,
    close: () -> Unit,
) = CardOverlay(d, pickWidth(d), close) { first -> PickList(d, close, first) }

/** A question over the pause menu, in the same card. */
@Composable
fun ConfirmOverlay(
    d: Dlg.Confirm,
    close: () -> Unit,
) = CardOverlay(d, com.swordfish.lemuroid.app.flint.ui.firelight.FireDialogSpec.MAX_WIDTH, close) { first -> ConfirmBody(d, close, first) }

@Composable
private fun CardOverlay(
    d: Dlg,
    width: Dp,
    close: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.(FocusRequester) -> Unit,
) {
    val f = LocalFire.current
    InWindow {
    // the picked row is asked for by name: the pause menu's page under the list doesn't let its focus go, so holdFocus
    // clears it first and then asks for this row (not for the card as a whole, which had the focus without a lit row)
    val first = rememberAutoFocus()
    WindowHints(SELECT_BACK)
    Box(Modifier.fillMaxSize()) {
        FireScrim(f, Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() })
        Box(Modifier.fillMaxSize().padding(bottom = FireSpec.BAR), contentAlignment = Alignment.Center) {
            Column(
                Modifier
                    .padding(FireSpec.EDGE)
                    .widthIn(max = width)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(FireSpec.CARD_RADIUS))
                    .fireSolid(f, RoundedCornerShape(FireSpec.CARD_RADIUS))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .holdFocus(d, first, over = true)
                    .focusGroup()
                    .padding(com.swordfish.lemuroid.app.flint.ui.firelight.FireDialogSpec.PADDING),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) { content(first) }
        }
    }
    }
}

/** What stands above a window's buttons: it takes the height they leave, and scrolls with soft ends when that is not enough. */
@Composable
internal fun androidx.compose.foundation.layout.ColumnScope.WindowPart(
    gap: Dp = 12.dp,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) = Column(Modifier.weight(1f, fill = false).panelScroll(), verticalArrangement = Arrangement.spacedBy(gap), content = content)

/**
 * The words of a window that has nothing but them and its buttons (a question, a message). They are shown in full: too long for the
 * screen they scroll, by finger, and with up and down, which have nothing else to do there ([keys] goes on the buttons).
 */
@Composable
internal fun androidx.compose.foundation.layout.ColumnScope.WindowWords(
    title: String,
    body: String?,
    buttons: @Composable (keys: Modifier) -> Unit,
) {
    val scroll = androidx.compose.foundation.rememberScrollState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val step = with(androidx.compose.ui.platform.LocalDensity.current) { 96.dp.toPx() }
    DialogTitle(title)
    if (body != null) {
        androidx.compose.foundation.text.BasicText(body, Modifier.weight(1f, fill = false).panelScroll(scroll), style = com.swordfish.lemuroid.app.flint.ui.firelight.fireText(com.swordfish.lemuroid.app.flint.ui.firelight.FireType.BODY, LocalFire.current.sub).copy(lineHeight = 22.sp))
    }
    buttons(
        Modifier.onPreviewKeyEvent { e ->
            val by = if (e.key == Key.DirectionDown) step else if (e.key == Key.DirectionUp) -step else return@onPreviewKeyEvent false
            // at its end the press goes on: to a second line of buttons
            if (scroll.maxValue == Int.MAX_VALUE || !(if (by > 0) scroll.canScrollForward else scroll.canScrollBackward)) return@onPreviewKeyEvent false
            if (e.type == KeyEventType.KeyDown) scope.launch { scroll.animateScrollTo((scroll.value + by).toInt().coerceIn(0, scroll.maxValue)) }
            true
        },
    )
}

@Composable
internal fun DialogTitle(
    title: String,
    sub: String? = null,
    lines: Int = 2,
) {
    // the kit's dialog title (the serif 26) and body (15), as FireDialogCard draws them
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        androidx.compose.foundation.text.BasicText(title, style = fireTitle(com.swordfish.lemuroid.app.flint.ui.firelight.FireType.DIALOG_TITLE, LocalFire.current.text), maxLines = lines, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        if (sub != null) androidx.compose.foundation.text.BasicText(sub, style = com.swordfish.lemuroid.app.flint.ui.firelight.fireText(com.swordfish.lemuroid.app.flint.ui.firelight.FireType.BODY, LocalFire.current.sub).copy(lineHeight = 22.sp), maxLines = 14)
    }
}

/** A small window's title, and below it, small and quiet, the game or the platform it is about, in one line. */
@Composable
private fun AboutTitle(
    title: String,
    about: String,
) = Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    DialogTitle(title)
    SubLabel(about, size = FireType.SMALL, maxLines = 1)
}

/**
 * X on a game: everything about it, in the kit's small menu beside the game; in the middle where neither side has room, and on the game's own page. The same
 * menu in the library, the search, Showcase and on the game's page.
 */
@Composable
private fun GameSheetHost(
    st: FlintState,
    d: Dlg.Options,
) {
    PadEffect {
        // closed a moment later, so the page doesn't take the same press for opening it again
        if (it == com.swordfish.lemuroid.app.flint.Pad.X) st.scope.launch { com.swordfish.lemuroid.app.flint.Sounds.back(); st.dialog = null }
    }
    Box(Modifier.fillMaxSize()) {
        // the page's bar stays, dimmed; "X Options" in it stays lit where that opened the menu
        MenuScrim(if (st.menuByX && showHints()) "X" else null) { st.dialog = null }
        MenuOnX(st.menuAt, overButtons = st.current == com.swordfish.lemuroid.app.flint.Screen.Library && touchBar(), Modifier.holdFocus(d.game.id).focusGroup()) { GameSheet(st, asItIsNow(st, d.game), d.at) }
    }
}

/**
 * Where the menu on X stands: beside what it belongs to ([item], in the window), else in the middle, its lower edge on the Start menu's line. It grows upwards from there, below the
 * header as long as it fits; one that is too high for that reaches over the header, to 12 from the top or below the strip, and only then does it scroll.
 * [overButtons]: the library has Random, Search and Menu at the bottom in place of the hints.
 */
@Composable
internal fun MenuOnX(
    item: androidx.compose.ui.geometry.Rect?,
    overButtons: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) = androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    var origin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var size by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val line = if (overButtons) MENU_OVER_BUTTONS + FireSpec.EDGE else com.swordfish.lemuroid.app.flint.ui.firelight.FireMenuSpec.LOW
    // held upright the strip with the time stays free
    val strip = if (upright()) TourTargets.map["strip"]?.let { it.bottom - origin.y }?.coerceAtLeast(0f) ?: 0f else 0f
    val edge = with(density) { FireSpec.EDGE.toPx() }
    val bottom = constraints.maxHeight - with(density) { line.toPx() }
    val highest = strip + edge
    val header = strip + with(density) { FireSpec.HEADER.toPx() }
    val most = (bottom - highest).coerceAtLeast(1f)
    val top = if (size.height <= bottom - header) header else highest
    val at =
        com.swordfish.lemuroid.app.flint.ui.firelight.firePopupPlace(
            item?.translate(-origin),
            androidx.compose.ui.geometry.Size(size.width.toFloat(), size.height.toFloat()),
            androidx.compose.ui.geometry.Rect(edge, top, constraints.maxWidth - edge, maxOf(top + 1f, bottom)),
            edge,
        )
    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() })
    com.swordfish.lemuroid.app.flint.ui.firelight.FirePopupMenu(
        LocalFire.current,
        Modifier
            .offset { androidx.compose.ui.unit.IntOffset(at.x.toInt(), at.y.toInt()) }
            .heightIn(max = with(density) { most.toDp() })
            .onSizeChanged { size = it }
            // measured first, so it never jumps
            .graphicsLayer { alpha = if (size.height > 0) 1f else 0f }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .then(modifier),
        animate = LocalFireAnimate.current,
        content = content,
    )
}

/** [game] as the library has it now: its name or its star can change while its menu is open. */
@Composable
private fun asItIsNow(
    st: FlintState,
    game: Game,
): Game {
    val all by remember { st.db.gameDao().flintAllFlow() }.collectAsState(initial = null, context = kotlinx.coroutines.Dispatchers.Main.immediate)
    return all?.firstOrNull { it.id == game.id } ?: game
}

// the rows' names, by which a menu finds the row again that was left
private const val HOW = "How it plays"
private const val NAMES = "Artwork and details"
private const val CHANGE_ART = "Change artwork"
internal const val DOWNLOAD_AGAIN = "Download again"
private const val CHANGE_NAME = "Change name"
private const val SHADER = "Shader"
private const val COLLECTIONS = "Collections"
private const val DESCRIPTION = "Description"

private fun coresOf(game: Game) = com.swordfish.lemuroid.lib.library.GameSystem.findById(game.systemId).systemCoreConfigs.map { it.coreID }

/** The rows of the small window "How it plays" for [game], in their order. */
private fun howRows(
    ctx: android.content.Context,
    st: FlintState,
    game: Game,
): List<String> =
    listOfNotNull(
        "Core".takeIf { coresOf(game).size > 1 },
        SHADER,
        "All to default".takeIf { FlintPrefs.gameCore(ctx, game.id).isNotBlank() || FlintPrefs.gameShader(ctx, game.id).isNotBlank() },
        "Add to the home screen".takeIf { st.games.supportShortcuts() },
    )

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.GameSheet(
    st: FlintState,
    game: Game,
    at: String?,
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    SettingsVersion.value
    val first = rememberAutoFocus()
    val system = remember(game.systemId) { com.swordfish.lemuroid.lib.library.GameSystem.findById(game.systemId) }
    var fav by remember(game.id, game.isFavorite) { mutableStateOf(game.isFavorite) }
    Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        androidx.compose.foundation.text.BasicText(game.displayName(), style = fireTitle(FireType.MENU_TITLE, LocalFire.current.text), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        SubLabel(androidx.compose.ui.res.stringResource(system.shortTitleResId) + " · " + playedLine(ctx, game), size = FireType.SMALL, maxLines = 1)
    }
    val how = howRows(ctx, st, game)
    // the row that was left: a window with one row stands in the menu itself, and what was chosen in it can make it two
    val back = if (at == SHADER && how.size > 1) HOW else if (at == HOW && how.size == 1) SHADER else at

    fun on(name: String) = if (name == (back ?: "Play")) first else null
    // the core that plays it now, its own or its system's
    val core by androidx.compose.runtime.produceState<String?>(null, game.id, SettingsVersion.value) {
        // taken on the main thread, as everything else that was read: in the tests it would stay on the thread it was read on
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) { value = runCatching { st.coreOf(game).coreID.coreDisplayName }.getOrNull() }
    }
    val about = remember(game.fileUri, st.detailsVersion) { com.swordfish.lemuroid.app.flint.Meta.details(ctx, game)?.summary }
    val lists = com.swordfish.lemuroid.app.flint.Collections.all(ctx).count { game.fileUri in it.files }
    val hidden = st.isHidden(game)
    MenuRows(Modifier.fillMaxWidth()) {
        row { SettingRow("Play", icon = KitIcons.play, focusRequester = on("Play")) {
            st.closeAll()
            st.play(game)
        } }
        row { SettingRow("Start fresh", "Ignore the auto save and start from the beginning", icon = KitIcons.restart) {
            st.closeAll()
            st.games.onGameRestart(game)
        } }
        row { SettingRow("Favorite", icon = KitIcons.star, trailing = { OnOff(fav) }) {
            fav = !fav
            st.games.onFavoriteToggle(game, fav)
        } }
        // the player's own lists: add the game to one, take it out, or make a new one with it
        row { SettingRow(COLLECTIONS, null, lists.toString(), icon = KitIcons.layers, focusRequester = on(COLLECTIONS)) {
            st.openOver(collectionsPick(st, game), Dlg.Options(game, COLLECTIONS))
        } }
        if (how.size > 1) {
            row { SettingRow(HOW, null, core?.takeIf { coresOf(game).size > 1 }, icon = KitIcons.sliders, focusRequester = on(HOW)) { st.openOver(Dlg.HowItPlays(game), Dlg.Options(game, HOW)) } }
        } else {
            row { ShaderRow(st, game, on(SHADER)) { Dlg.Options(game, SHADER) } }
        }
        row { SettingRow(NAMES, icon = KitIcons.image, focusRequester = on(NAMES)) { st.openOver(Dlg.ArtworkAndName(game), Dlg.Options(game, NAMES)) } }
        if (!about.isNullOrBlank()) row { SettingRow(DESCRIPTION, icon = KitIcons.document, focusRequester = on(DESCRIPTION)) { st.openOver(Dlg.Info(game.displayName(), about), Dlg.Options(game, DESCRIPTION)) } }
        row { SettingRow("Delete saves", "The auto save and the four save slots", icon = KitIcons.trash) {
            st.dialog =
                Dlg.Confirm("Delete the saves?", "The auto save and the four save slots of " + game.displayName() + " are deleted. Progress the game keeps by itself stays. This can't be undone.", "Delete", danger = true) {
                    st.deleteSaves(game)
                }
        } }
        row { SettingRow(if (hidden) "Show again" else "Hide this game", icon = KitIcons.hide, sound = if (hidden) com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select else com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back) {
            st.closeAll()
            st.setHidden(game, !hidden)
        } }
    }
}

/** "On" with a lit ember, "Off" with a coal. */
@Composable
private fun OnOff(on: Boolean) =
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        FireEmberDot(on, LocalFire.current)
        Label(if (on) "On" else "Off", size = FireType.BODY, color = LocalPal.current.sub)
    }

/** A game's own shader. [back]: where its list was opened, which is there again afterwards. */
@Composable
private fun ShaderRow(
    st: FlintState,
    game: Game,
    focusRequester: FocusRequester?,
    back: () -> Dlg,
) {
    readsSettings()
    val ctx = LocalContext.current
    val values = ctx.resources.getStringArray(com.swordfish.lemuroid.R.array.pref_key_shader_filter_values).toList()
    val names = ctx.resources.getStringArray(com.swordfish.lemuroid.R.array.pref_key_shader_filter_display_names).toList()
    val at = (values.indexOf(FlintPrefs.gameShader(ctx, game.id)) + 1).coerceAtLeast(0)
    SettingRow(SHADER, null, (listOf("Default") + names).getOrElse(at) { "Default" }, opens = true, icon = KitIcons.display, focusRequester = focusRequester) {
        st.openOver(
            Dlg.Pick("Shader for " + game.displayName(), listOf("System default") + names, at) { i ->
                FlintPrefs.setGameShader(ctx, game.id, if (i == 0) "" else values[i - 1])
                SettingsVersion.value++
            },
            back(),
        )
    }
}

/** The small window "How it plays" of a game's menu. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.HowItPlaysDialog(
    st: FlintState,
    d: Dlg.HowItPlays,
) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val game = asItIsNow(st, d.game)
    val fr = rememberAutoFocus()
    val shader = remember { FocusRequester() }
    val rows = howRows(ctx, st, game)
    val at = d.at?.takeIf { it in rows } ?: rows.first()
    AboutTitle(HOW, game.displayName())
    MenuRows {
        val cores = coresOf(game)
        if ("Core" in rows) row {
            val system = remember(game.systemId) { com.swordfish.lemuroid.lib.library.GameSystem.findById(game.systemId) }
            // which core is the fastest for the system (Cauldron's note)
            val fastest = com.swordfish.lemuroid.app.flint.CoreSpeed.fastest(system).coreDisplayName
            val now = (cores.indexOfFirst { it.name == FlintPrefs.gameCore(ctx, game.id) } + 1).coerceAtLeast(0)
            // its list comes back here
            androidx.compose.runtime.CompositionLocalProvider(LocalPicker provides { st.openOver(it, Dlg.HowItPlays(game, "Core")) }) {
                SegRow(
                    "Core",
                    (if (now == 0) "System default \u00B7 " else "") + "Fastest: " + fastest,
                    listOf("Default") + cores.map { it.coreDisplayName },
                    now,
                    icon = KitIcons.chip,
                    focusRequester = if (at == "Core") fr else null,
                ) { i ->
                    FlintPrefs.setGameCore(ctx, game.id, if (i == 0) "" else cores[i - 1].name)
                    SettingsVersion.value++
                }
            }
        }
        row { ShaderRow(st, game, if (at == SHADER) fr else shader) { Dlg.HowItPlays(game, SHADER) } }
        // both of this game's own choices back to the system's, in one go. The row goes with it, so the focus goes to the one above first
        if ("All to default" in rows) row {
            SettingRow("All to default", icon = KitIcons.restart) {
                runCatching { (if (at == SHADER) fr else shader).requestFocus() }
                FlintPrefs.setGameCore(ctx, game.id, "")
                FlintPrefs.setGameShader(ctx, game.id, "")
                SettingsVersion.value++
            }
        }
        if ("Add to the home screen" in rows) row {
            SettingRow("Add to the home screen", icon = KitIcons.home) {
                st.closeAll()
                st.games.onCreateShortcut(game)
            }
        }
    }
}

/** The small window "Artwork and details" of a game's menu. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.ArtworkAndNameDialog(
    st: FlintState,
    d: Dlg.ArtworkAndName,
) {
    val ctx = LocalContext.current
    val game = asItIsNow(st, d.game)
    val fr = rememberAutoFocus()

    fun on(name: String) = if (name == (d.at ?: CHANGE_ART)) fr else null

    fun here(name: String) = Dlg.ArtworkAndName(game, name)
    AboutTitle(NAMES, game.displayName())
    MenuRows {
        row { SettingRow(CHANGE_ART, "Cover, background and logo", icon = KitIcons.image, focusRequester = on(CHANGE_ART)) { st.openOver(Dlg.Covers(game), here(CHANGE_ART)) } }
        row { SettingRow(DOWNLOAD_AGAIN, "Replaces artwork, details or both", icon = KitIcons.download, focusRequester = on(DOWNLOAD_AGAIN)) {
            st.askAgain(game.displayName(), com.swordfish.lemuroid.app.flint.Meta.mine(ctx, game), here(DOWNLOAD_AGAIN)) { what -> st.getAgain(listOf(game), what, keepMine = false) }
        } }
        row { SettingRow(CHANGE_NAME, if (game.customName.isNullOrBlank()) "The right name finds better artwork" else "Your own name. Clear it to undo", icon = KitIcons.rename, focusRequester = on(CHANGE_NAME)) {
            st.openOver(
                Dlg.Text("Name of the game", game.displayName(), "Empty restores \"${game.title}\"") { name ->
                    if (name.isBlank()) st.games.onClearCustomName(game) else st.games.onSetCustomName(game, name)
                },
                here(CHANGE_NAME),
            )
        } }
    }
}

/** The rows of a menu or of a small window, one [MenuRowList.row] each, drawn by the kit ([FireMenuRows]): where not all fit, the list ends within a row. */
internal class MenuRowList {
    val rows = ArrayList<@Composable () -> Unit>()

    fun row(content: @Composable () -> Unit) {
        rows += content
    }
}

@Composable
internal fun androidx.compose.foundation.layout.ColumnScope.MenuRows(
    modifier: Modifier = Modifier,
    build: MenuRowList.() -> Unit,
) {
    val rows = MenuRowList().apply(build).rows
    val scroll = androidx.compose.foundation.rememberScrollState()
    FireMenuRows(rows.size, modifier.panelMark(scroll), scroll) { i -> rows.getOrNull(i)?.invoke() }
}

/** The library has Random, Search and Menu at the bottom in place of the hints ([LibraryBar]). */
@Composable
internal fun touchBar(): Boolean = LocalCompact.current && !LocalController.current

/** From the screen's lower edge to the upper edge of those buttons. */
private val MENU_OVER_BUTTONS = FireTouchSpec.HEIGHT - 10.dp

/**
 * The dimmed layer behind the Start menu and behind the menu on X. The page's bar stays as it is under it; what opened the menu stays lit,
 * with a ring: the hint of [key] in the bar, or the [button] of that name. Both null: nothing is lit. A tap anywhere closes the menu.
 */
@Composable
private fun MenuScrim(
    key: String?,
    button: String? = null,
    close: () -> Unit,
) {
    var at by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val opener = (if (button != null) button else if (key != null) "hint-$key" else null)?.let { TourTargets.map[it] }?.translate(-at)
    val ring = if (button != null) opener else if (key != null) TourTargets.map["key-$key"]?.translate(-at) else null
    // the word beside a key gets a little air at its end
    val air = if (button != null) 0f else with(androidx.compose.ui.platform.LocalDensity.current) { 10.dp.toPx() }
    FireMenuScrim(
        LocalFire.current,
        opener?.let { it.copy(right = it.right + air) },
        ring,
        Modifier.fillMaxSize()
            .onGloballyPositioned { at = it.positionInWindow() }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() },
    )
}

/**
 * The Start menu of the library, opened where it is opened from: at the bottom right, right above "Start Menu" in the hint
 * bar (or the Menu button on a phone used by touch), growing upwards at most to the header. The dimmed layer leaves "Start
 * Menu" lit with a ring around the key. Start or B closes it.
 */
@Composable
private fun StartMenuHost(st: FlintState) {
    val f = LocalFire.current
    // what opened it: the Menu button on a phone used by touch, "Start Menu" in the hints everywhere else
    val byButton = touchBar()
    PadEffect {
        // closed a moment later, so the library doesn't take the same press for opening it again
        if (it == com.swordfish.lemuroid.app.flint.Pad.START) st.scope.launch { com.swordfish.lemuroid.app.flint.Sounds.back(); st.dialog = null }
    }
    Box(Modifier.fillMaxSize()) {
        MenuScrim(if (byButton) null else "Start", button = if (byButton) "menu" else null) { st.dialog = null }
        // right above what opened it, in line with the right edge of the content
        val below = if (byButton) MENU_OVER_BUTTONS else com.swordfish.lemuroid.app.flint.ui.firelight.FireMenuSpec.LOW - FireSpec.EDGE
        Box(
            Modifier.fillMaxSize().padding(top = FireSpec.HEADER - FireSpec.EDGE, bottom = below, end = sidePad() - FireSpec.EDGE),
            contentAlignment = Alignment.BottomEnd,
        ) {
            // its first entry (Settings) takes the focus when it opens, asked for until it has it
            val first = remember { FocusRequester() }
            FireMenuPanel(
                "Menu",
                f,
                Modifier
                    .holdFocus(Dlg.StartMenu, first)
                    .focusGroup(),
                animate = LocalFireAnimate.current,
            ) {
                StartMenuDialog(st, first)
            }
        }
    }
}

/** The Start menu's entries, Hearth's list rows with an icon: Settings first, then View and Sort by, which show their value and open a window. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.StartMenuDialog(
    st: FlintState,
    first: FocusRequester,
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        delay(80)
        com.swordfish.lemuroid.app.flint.Sounds.quiet()
        runCatching { first.requestFocus() }
    }
    SettingsVersion.value
    // what is searched for right now: the row that stops it
    val stops = if (st.activity != null && st.scraping()) "Stop getting " + (if (st.gettingDetails) "details" else "artwork") else null
    MenuRows {
        row { SettingRow("Settings", null, icon = KitIcons.settings, focusRequester = first) {
            st.dialog = null
            st.open(com.swordfish.lemuroid.app.flint.Screen.Settings())
        } }
        val view = LibraryView.of(ctx)
        row { SettingRow("View", null, view.title, opens = true, icon = KitIcons.view(view)) { st.dialog = Dlg.View } }
        // the tab Recent has its own order, so there is nothing to choose
        if (!st.recentTab) {
            val sorts = listOf("A to Z", "Last played", "Most played")
            val sort = FlintPrefs.sort(ctx).coerceIn(0, sorts.lastIndex)
            row { SettingRow("Sort by", null, sorts[sort], opens = true, icon = KitIcons.sortBy) {
                st.dialog =
                    Dlg.Pick("Sort by", sorts, sort) {
                        FlintPrefs.setSort(ctx, it)
                        SettingsVersion.value++
                    }
            } }
        }
        row { SettingRow("Look for new games", null, icon = KitIcons.lookForGames) {
            st.dialog = null
            FolderActions.rescan(st)
        } }
        // while a system's tab is open: its own page (Hearth's Platform settings, with Hearth's platform icon)
        st.systemTab?.let { meta ->
            row { SettingRow("Platform settings", null, icon = KitIcons.platform) {
                st.dialog = null
                st.open(com.swordfish.lemuroid.app.flint.Screen.SystemPage(meta))
            } }
        }
        if (stops != null) row { SettingRow(stops, null, icon = KitIcons.stop) {
            st.dialog = null
            st.stopScrape()
        } }
        // while a collection's tab is open: rename it, or delete the list (its games stay in the library)
        st.collectionTab?.let { id ->
            val c = com.swordfish.lemuroid.app.flint.Collections.get(ctx, id)
            if (c != null) {
                row { SettingRow("Rename collection", null, icon = KitIcons.rename) {
                    st.dialog =
                        Dlg.Text("Name of the collection", c.name) { name ->
                            if (name.isNotBlank()) com.swordfish.lemuroid.app.flint.Collections.rename(ctx, id, name)
                        }
                } }
                row { SettingRow("Delete collection", null, icon = KitIcons.trash) {
                    st.dialog =
                        Dlg.Confirm("Delete " + c.name + "?", "Only the list goes. Its games stay in the library.", "Delete") {
                            com.swordfish.lemuroid.app.flint.Collections.delete(ctx, id)
                        }
                } }
            }
        }
    }
}

/**
 * The collections of [game]: each list with "In it" beside the ones that hold it (picking one adds or takes it out), then
 * New collection, which asks for a name and puts the game in it. It lies over the game's menu, which is there again after each.
 */
internal fun collectionsPick(
    st: FlintState,
    game: com.swordfish.lemuroid.lib.library.db.entity.Game,
): Dlg {
    val ctx = st.context
    val cols = com.swordfish.lemuroid.app.flint.Collections.all(ctx)
    return Dlg.Pick(
        "Collections",
        cols.map { it.name } + "New collection",
        -1,
        subs = cols.map { c -> c.files.size.let { n -> "$n " + if (n == 1) "game" else "games" } } + "A new list with this game in it",
        tags = cols.map { c -> if (game.fileUri in c.files) listOf("In it") else emptyList() } + listOf(emptyList()),
    ) { i ->
        if (i < cols.size) {
            val c = cols[i]
            com.swordfish.lemuroid.app.flint.Collections.toggle(ctx, c.id, game.fileUri)
            st.say(if (game.fileUri in c.files) "Taken out of " + c.name else "Added to " + c.name, ok = true)
        } else {
            st.openOver(
                Dlg.Text("Name of the new collection", "") { name ->
                    if (name.isNotBlank()) {
                        val id = com.swordfish.lemuroid.app.flint.Collections.create(ctx, name)
                        com.swordfish.lemuroid.app.flint.Collections.toggle(ctx, id, game.fileUri)
                        st.say("Added to " + name.trim(), ok = true)
                    }
                },
                Dlg.Options(game, "Collections"),
            )
        }
    }
}

/** Starting a game that has an auto save: continue from it or start fresh. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.ResumeDialog(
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
    Row(Modifier.weight(1f, fill = false).panelScroll(), verticalAlignment = Alignment.CenterVertically) {
        Cover(d.game, Modifier.height(86.dp), letterSize = 22, radius = 8.dp)
        Spacer(Modifier.width(16.dp))
        Column {
            androidx.compose.foundation.text.BasicText("Continue " + d.game.displayName() + "?", style = fireTitle(FireType.DIALOG_TITLE, LocalFire.current.text), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            SubLabel("Auto save from $ago, when you left the game.", size = FireType.BODY, maxLines = 2)
            SubLabel("To stop asking: Settings, Playing, Starting a saved game.", size = FireType.SMALL, maxLines = 2)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
        HButton({
            st.dialog = null
            st.games.onGameRestart(d.game)
        }, label = "Start fresh", kind = BtnKind.Quiet)
        HButton({
            st.dialog = null
            st.games.onGamePlay(d.game)
        }, label = "Continue", kind = BtnKind.Primary, focusRequester = fr)
    }
}

/**
 * Hearth's picture window: the kind of picture (cover, wide cover, background, logo) with a lit ember when it has one,
 * one tab per source, ten pictures at a time with "Load more", your own picture from a file, and Remove. It stays open
 * after a choice, so all four can be set in one go; only Done or B closes it. The picture in use has a check mark, and a
 * picture that is not in the list (uploaded, from before) stands first. What was replaced is deleted only when the window
 * closes, so a choice can be taken back. L1 and R1 switch the kinds from everywhere in the window, round and round.
 */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.CoversDialog(
    st: FlintState,
    game: Game,
) {
    val ctx = LocalContext.current
    val f = LocalFire.current
    val anim = LocalFireAnimate.current
    val sources = remember { com.swordfish.lemuroid.app.flint.Scrapers.all }
    val order = remember { FlintPrefs.scraperOrder(ctx) }
    val kinds = listOf("Cover", "Wide cover", "Background", "Logo")
    // the tabs: what the game has now, then 0 cover, 1 wide cover, 2 background, 3 logo
    var page by remember { mutableStateOf(0) }
    val kind = (page - 1).coerceAtLeast(0)
    var tab by remember { mutableStateOf(sources.indexOfFirst { it.name == order.firstOrNull() }.coerceAtLeast(0)) }
    var results by remember { mutableStateOf<Map<Int, Result<List<CoverCandidate>>>>(emptyMap()) }
    var shown by remember(tab, kind) { mutableStateOf(10) }
    var focusIdx by remember(tab, kind) { mutableStateOf(-1) }
    val first = rememberAutoFocus()
    // after a switch with L1 and R1 the focus goes to the first picture, the one in use; while the list is still loading it
    // waits on the tab, and stays wherever the player takes it meanwhile
    val tile = remember { FocusRequester() }
    val landing = remember { PictureLanding() }
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    fun turnTo(p: Int) {
        com.swordfish.lemuroid.app.flint.Sounds.tab()
        com.swordfish.lemuroid.app.flint.Sounds.quiet()
        // the tab holds the focus until the new picture is there, so it is never lost with the old list
        runCatching { first.requestFocus() }
        page = p
        landing.turn++
    }
    PadEffect {
        when (it) {
            com.swordfish.lemuroid.app.flint.Pad.L1 -> turnTo((page + kinds.size) % (kinds.size + 1))
            com.swordfish.lemuroid.app.flint.Pad.R1 -> turnTo((page + 1) % (kinds.size + 1))
            else -> {}
        }
    }
    fun codeKind(k: Int) = when (k) { 0 -> "cover"; 1 -> "wide"; 3 -> "logo"; else -> "hero" }
    val artKind = when (kind) { 1 -> "wide"; 3 -> "logo"; else -> "hero" }
    val key = tab * 4 + kind
    // the game's own system shape, as Hearth's picture window
    val coverRatio = coverRatioOf(game)
    // as Hearth: a cover in its system's shape; the wide cover, the background and the logo all as 16:9 tiles
    val ratio = if (kind == 0) coverRatio else 16f / 9f
    LaunchedEffect(key, page > 0) {
        // "In use" shows what is there: nothing is searched for yet
        if (page > 0 && !results.containsKey(key)) {
            val s = sources[tab]
            val r = if (kind == 0) Meta.coversFrom(ctx, game, s) else Meta.artFrom(ctx, game, s, artKind)
            r.exceptionOrNull()?.let { st.logged("Artwork from " + s.name, it) }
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
    val openedCodes = remember { codes.toList() }
    // which code belongs to a file, so a picture taken back is known again
    val codeOfFile = remember { mutableMapOf<String, String?>().apply { opened.forEachIndexed { i, f -> if (f != null) put(f, openedCodes[i]) } } }
    var saving by remember { mutableStateOf<String?>(null) }
    // the files that were replaced go once the window closes
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { st.scope.launch { Meta.dropUnused(ctx, st.db, game) } } }

    fun chose(k: Int, path: String?, code: String?) {
        inUse[k] = path
        if (path != null) codeOfFile[path] = code
        codes[k] = code
        Meta.setPickedCode(ctx, game, codeKind(k), code)
    }

    val low = artworkLow()
    DialogTitle("Artwork for " + game.displayName(), lines = if (low) 1 else 2)
    // as Hearth's picture window: the kinds, each with an ember behind its word (lit when it has a picture), then the sources
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        TabKey("L1")
        PictureSegments(
            listOf("In use") + kinds, page, { if (it != page) com.swordfish.lemuroid.app.flint.Sounds.tab(); page = it }, first, listOf(null) + inUse.map { it != null },
            Modifier.weight(1f, fill = false), onTab = { landing.onTab = it },
        )
        TabKey("R1")
    }
    if (page == 0) {
        PicturesInUse(kinds, inUse.map { it?.takeIf { f -> java.io.File(f).exists() } }, coverRatio, tile) { i -> turnTo(i + 1) }
        LandOnPicture(landing, true, tile, first) {}
        Row {
            Spacer(Modifier.weight(1f))
            HButton({ st.dialog = null }, label = "Done", kind = BtnKind.Primary)
        }
        return
    }
    if (!low) Spacer(Modifier.height(6.dp))
    PictureSegments(sources.map { it.name }, tab, { if (it != tab) com.swordfish.lemuroid.app.flint.Sounds.tab(); tab = it })
    if (!low) Spacer(Modifier.height(4.dp))
    val r = results[key]
    val s = sources[tab]
    // the picture in use stands first, whatever the source and wherever it came from. It is settled when this list opens, so
    // nothing jumps after a choice; and it is not in the list a second time
    val lead = remember(key) { inUse[kind]?.takeIf { java.io.File(it).exists() } }
    val leadCode = remember(key) { codes[kind] }
    val found = r?.getOrNull().orEmpty()
    val all = remember(found, leadCode, lead) { if (lead == null || leadCode == null) found else found.filter { Meta.artCode(it.url) != leadCode } }
    val listed = remember(all) { all.map { Meta.artCode(it.url) }.toSet() }
    // then the one from when the window opened, and one uploaded meanwhile, unless this source has them
    val own =
        listOfNotNull(lead) +
            listOfNotNull(opened[kind] to openedCodes[kind], (inUse[kind] to codes[kind]).takeIf { it.second == "upload" })
                .mapNotNull { (f, c) -> f?.takeIf { it != lead && c !in listed && java.io.File(it).exists() }?.let { it to c } }.map { it.first }.distinct()
    val message =
        when {
            r == null -> "Searching " + s.name + "…"
            r.isFailure ->
                if (r.exceptionOrNull()?.message == "No API key" || !Meta.usable(ctx, s)) {
                    "Add your " + s.name + " API key in Settings, Artwork."
                } else {
                    s.name + " did not answer. Look whether the internet works, or try another source."
                }
            found.isEmpty() -> if (kind == 0) "No covers found for this title." else "Nothing found here. SteamGridDB has the most wide pictures and logos."
            else -> null
        }
    val visible = all.take(shown)
    LandOnPicture(landing, own.isNotEmpty() || visible.isNotEmpty(), tile, first) { gridState.scrollToItem(0) }
    // new pictures start below the old ones, out of view: scroll there so the first new one is built and takes the focus
    LaunchedEffect(focusIdx) { if (focusIdx >= 0) runCatching { gridState.animateScrollToItem(focusIdx + own.size) } }
    // what the title, the tabs and the buttons leave
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f, fill = false).fireListFade(gridState)) {
    LazyVerticalGrid(
        // Hearth's tiles: 100 wide for the tall and square covers, 140 for 4:3, 190 for 16:9 (and every other kind); smaller where else not even
        // one row would be whole
        GridCells.Fixed(
            pictureColumns(
                maxWidth - FireSpec.EDGE * 2,
                // clear of the soft end below it
                maxHeight - FireSpec.EDGE - maxOf(FireSpec.EDGE, FireSpec.LIST_FADE),
                ratio,
                when {
                    ratio > 1.6f -> 190.dp
                    ratio > 1.2f -> 140.dp
                    else -> 100.dp
                },
            ),
        ),
        state = gridState,
        contentPadding = PaddingValues(FireSpec.EDGE),
        horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP),
        verticalArrangement = Arrangement.spacedBy(FireSpec.GAP),
    ) {
        items(own.size, key = { "own" + own[it] }) { n ->
            val file = own[n]
            FocusBox(
                {
                    if (inUse[kind] != file) {
                        val k = kind
                        st.scope.launch {
                            if (k == 0) Meta.useCoverFile(ctx, st.db, game, java.io.File(file)) else Meta.useArtFile(ctx, game, artKind, file)
                            chose(k, file, codeOfFile[file])
                        }
                    }
                },
                Modifier.fillMaxWidth(),
                RoundedCornerShape(12.dp),
                elevate = false,
                focusRequester = if (n == 0) tile else null,
                kind = FireFocusKind.Grow,
                plain = true,
            ) {
                FirePictureTile(f, LocalItemFocused.current, inUse[kind] == file, Modifier.fillMaxWidth().aspectRatio(ratio), animate = anim) {
                    AsyncImage(model = java.io.File(file), contentDescription = if (inUse[kind] == file) "In use" else "Picture set before", contentScale = if (kind == 3) ContentScale.Fit else ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
        }
        itemsIndexed(visible, key = { i, c -> i.toString() + c.url }) { i, c ->
            val ownFr = remember { FocusRequester() }
            val itemFr = if (i == 0 && own.isEmpty()) tile else ownFr
            if (i == focusIdx) {
                LaunchedEffect(focusIdx, shown) {
                    delay(60)
                    if (runCatching { itemFr.requestFocus() }.isSuccess) focusIdx = -1
                }
            }
            val code = remember(c.url) { Meta.artCode(c.url) }
            FocusBox(
                {
                    if ((codes[kind] == code && inUse[kind] != null) || saving != null) return@FocusBox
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
                        if (path != null) chose(k, path, code) else st.say("That picture did not load. Try another one", ok = false)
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
                    f, LocalItemFocused.current, codes[kind] == code && inUse[kind] != null, Modifier.fillMaxWidth().aspectRatio(ratio),
                    note = if (saving == code) "Saving…" else null, animate = anim,
                ) {
                    AsyncImage(model = c.thumb, contentDescription = "Picture " + (i + 1), contentScale = if (kind == 3) ContentScale.Fit else ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
        }
        // as Hearth: what is going on, and Load more, at the end of the pictures, across the whole width
        if (message != null) item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) { SubLabel(message, size = FireType.ROW, maxLines = 3) }
        if (shown < all.size) {
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                // in the middle of the window, as in Hearth
                Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                    HButton({
                        focusIdx = shown
                        shown += 10
                    }, label = "Load more", kind = BtnKind.Quiet, size = 44.dp)
                }
            }
        }
    }
    }
    if (!low) Spacer(Modifier.height(4.dp))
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
                    if (path != null) chose(k, path, "upload") else st.say("That picture can't be read. Try another one", ok = false)
                }
            }
        }, label = "Upload my own", kind = BtnKind.Quiet)
        // as Hearth: it stays in its place without a picture, only greyed, so the focus does not get lost
        HButton({
            val k = kind
            if (k == 0) st.scope.launch { Meta.clearCover(ctx, st.db, game, keepFiles = true) } else Meta.clearArt(ctx, game, artKind, keepFile = true)
            chose(k, null, null)
        }, label = "Remove", kind = BtnKind.Quiet, enabled = inUse[kind] != null, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
        Spacer(Modifier.weight(1f))
        HButton({ st.dialog = null }, label = "Done", kind = BtnKind.Primary)
    }
}

/** A handheld or a phone held sideways, 4:3 and square too: too low for the artwork window's own measures with the hint bar under it. */
@Composable
private fun artworkLow(): Boolean = !upright() && LocalScreenSize.current.height < 600.dp

/** How many pictures of [ratio] stand side by side in [width], each at least [least] wide, or as many more as it takes for a whole row in [height]. */
internal fun pictureColumns(
    width: Dp,
    height: Dp,
    ratio: Float,
    least: Dp,
): Int {
    val gap = FireSpec.GAP
    var n = ((width + gap) / (least + gap)).toInt().coerceAtLeast(1)
    while (n < 12 && (width - gap * (n - 1)) / n / ratio > height) n++
    return n
}

/** Where the focus goes after L1 and R1 in the artwork window: [turn] counts the switches, [done] is the last one it has followed. */
private class PictureLanding {
    var turn by mutableStateOf(0)
    var done = 0
    var waits = false

    /** The focus is on the tab of the kind on screen. */
    var onTab = false
}

/** Takes the focus to the first picture after a switch; without one ([there]) to the tab, and on to the picture once it comes. */
@Composable
private fun LandOnPicture(
    l: PictureLanding,
    there: Boolean,
    tile: FocusRequester,
    tab: FocusRequester,
    toTop: suspend () -> Unit,
) {
    LaunchedEffect(l.turn, there) {
        val turn = l.turn
        if (turn == l.done) return@LaunchedEffect
        // the new page is laid out first
        delay(60)
        if (!there) {
            com.swordfish.lemuroid.app.flint.Sounds.quiet()
            runCatching { tab.requestFocus() }
            l.waits = true
            return@LaunchedEffect
        }
        val left = l.waits && !l.onTab
        l.waits = false
        l.done = turn
        // the player went somewhere else while the list was loading
        if (left) return@LaunchedEffect
        runCatching { toTop() }
        com.swordfish.lemuroid.app.flint.Sounds.quiet()
        runCatching { tile.requestFocus() }
    }
}

/** What the game has now: cover, wide cover, background and logo side by side, two by two held upright. A opens the tab of that kind. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.PicturesInUse(
    names: List<String>,
    files: List<String?>,
    coverRatio: Float,
    first: FocusRequester,
    open: (Int) -> Unit,
) {
    val f = LocalFire.current
    val anim = LocalFireAnimate.current

    @Composable
    fun one(
        i: Int,
        modifier: Modifier,
        ratio: Float,
    ) = Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val file = files[i]
        // the tab plays the sound
        FocusBox({ open(i) }, Modifier.fillMaxWidth(), RoundedCornerShape(12.dp), elevate = false, focusRequester = if (i == 0) first else null, kind = FireFocusKind.Grow, plain = true, sound = null) {
            FirePictureTile(f, LocalItemFocused.current, false, Modifier.fillMaxWidth().aspectRatio(ratio), animate = anim) {
                if (file != null) {
                    AsyncImage(model = java.io.File(file), contentDescription = names[i], contentScale = if (i == 3) ContentScale.Fit else ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Box(
                        Modifier.fillMaxSize().background(f.solid).drawBehind {
                            val w = 1.5.dp.toPx()
                            drawRoundRect(
                                f.sub.copy(alpha = 0.55f), androidx.compose.ui.geometry.Offset(w / 2, w / 2), androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                                androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()),
                                androidx.compose.ui.graphics.drawscope.Stroke(w, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
                            )
                        },
                        contentAlignment = Alignment.Center,
                    ) { SubLabel("None yet", size = FireType.BODY, maxLines = 1) }
                }
            }
        }
        Label(names[i], size = FireType.HINT, weight = FontWeight.Medium)
    }
    val flat = 16f / 9f
    val gap = Arrangement.spacedBy(FireSpec.GAP)
    // two by two held upright and on a square screen
    val two = LocalCompact.current && LocalScreenSize.current.let { it.width < it.height * 1.25f }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f, fill = false)) {
    val cover = (coverRatio * 1.35f).coerceIn(0.8f, 1.8f)
    // the first row is always whole, with its words: where the height isn't enough all pictures get smaller, the words never
    val words = with(androidx.compose.ui.platform.LocalDensity.current) { (FireType.HINT * 1.5f).toDp() } + 8.dp
    val high = (maxHeight - FireSpec.EDGE * 2 - words).coerceAtLeast(40.dp)
    val widest = maxWidth - FireSpec.EDGE * 2
    val rowWide =
        if (two) {
            minOf(widest, high * minOf(coverRatio, flat) * 2 + FireSpec.GAP)
        } else {
            // the height of a flat one is the measure: a flat one is [flat] of it wide, the cover [cover]
            val unit = minOf(high, high * coverRatio / cover)
            minOf(widest, unit * (cover + flat * 3) + FireSpec.GAP * 3)
        }
    Column(Modifier.panelScroll().padding(FireSpec.EDGE).width(rowWide), verticalArrangement = gap) {
        if (two) {
            Row(horizontalArrangement = gap, verticalAlignment = Alignment.Bottom) {
                one(0, Modifier.weight(1f), coverRatio)
                one(3, Modifier.weight(1f), flat)
            }
            Row(horizontalArrangement = gap, verticalAlignment = Alignment.Bottom) {
                one(1, Modifier.weight(1f), flat)
                one(2, Modifier.weight(1f), flat)
            }
        } else {
            // the cover is higher than the flat ones
            Row(horizontalArrangement = gap, verticalAlignment = Alignment.Bottom) {
                one(0, Modifier.weight(cover), coverRatio)
                for (i in 1..3) one(i, Modifier.weight(flat), flat)
            }
        }
    }
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.TextDialog(
    st: FlintState,
    d: Dlg.Text,
    which: WhichKeys,
    text: androidx.compose.runtime.MutableState<String>,
    /** Whether the focus is on the keys, for the hints. */
    onKeys: androidx.compose.runtime.MutableState<Boolean>,
) {
    var value by text

    fun done() {
        st.dialog = null
        d.onDone(value)
    }
    // held upright and opened with a button: the app's own keys, as in Search (the guide, "Which keyboard"); held sideways they
    // have a page of their own (TextPage), and this window has Android's keyboard
    val own = !which.android
    val keysFirst = remember { own }
    val fr = rememberAutoFocus(own)
    WindowPart {
    DialogTitle(d.title, d.hint)
    // Hearth's field: a rounded rectangle with a 2 wide accent outline and the accent caret
    val f = LocalFire.current
    val shape = RoundedCornerShape(FireSpec.ROW_RADIUS)
    // left and right move the cursor here, which is no end of a list
    androidx.compose.runtime.DisposableEffect(own) {
        com.swordfish.lemuroid.app.flint.Sounds.typing = !own
        onDispose { com.swordfish.lemuroid.app.flint.Sounds.typing = false }
    }
    if (own) {
        var shift by remember { mutableStateOf(false) }
        fun type(s: String) {
            value += s
            shift = false
        }
        PadEffect {
            when (it) {
                com.swordfish.lemuroid.app.flint.Pad.X -> value = value.dropLast(1)
                com.swordfish.lemuroid.app.flint.Pad.Y -> type(" ")
                com.swordfish.lemuroid.app.flint.Pad.L1 -> shift = !shift
                com.swordfish.lemuroid.app.flint.Pad.SELECT -> value = ""
                com.swordfish.lemuroid.app.flint.Pad.START -> done()
                else -> {}
            }
        }
        // the same field, with the caret at its end, where the keys write; a text longer than the field shows its end
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clip(shape).background(f.text.copy(alpha = 0.08f)).border(2.dp, f.accent, shape)
                .fingerTap(which.onTouch)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val end = androidx.compose.foundation.rememberScrollState()
            LaunchedEffect(value, end.maxValue) { end.scrollTo(end.maxValue) }
            val soft = with(androidx.compose.ui.platform.LocalDensity.current) { FireSpec.LIST_FADE.toPx() }
            androidx.compose.foundation.text.BasicText(
                d.seen(value),
                Modifier.weight(1f, fill = false).fireSideFade({ (end.value / soft).coerceIn(0f, 1f) }, { 0f }).horizontalScroll(end, enabled = false),
                style = com.swordfish.lemuroid.app.flint.ui.firelight.fireText(FireType.ROW, f.text),
                maxLines = 1,
                softWrap = false,
            )
            Box(Modifier.padding(start = 1.dp).width(2.dp).height(22.dp).background(f.accent))
        }
        Box(Modifier.fillMaxWidth().onFocusChanged { onKeys.value = it.hasFocus }, contentAlignment = Alignment.Center) {
            HearthKeyboard(onType = ::type, onDelete = { value = value.dropLast(1) }, onClear = { value = "" }, shift = shift, onShift = { shift = !shift }, first = fr)
        }
    } else {
    // the caret starts where it always did; after the app's own keys, behind what they typed
    var typed by rememberCaret(value, atEnd = keysFirst)
    androidx.compose.foundation.text.BasicTextField(
        value = typed,
        onValueChange = {
            typed = it
            value = it.text
        },
        singleLine = true,
        textStyle = com.swordfish.lemuroid.app.flint.ui.firelight.fireText(FireType.ROW, f.text),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(f.accent),
        visualTransformation = if (d.secret) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        modifier = Modifier.fillMaxWidth().focusRequester(fr),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions =
            KeyboardActions(onDone = { done() }),
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .clip(shape).background(f.text.copy(alpha = 0.08f)).border(2.dp, f.accent, shape)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) { inner() }
        },
    )
    }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Spacer(Modifier.weight(1f))
        HButton({ st.dialog = null }, label = "Cancel", kind = BtnKind.Quiet, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
        HButton(::done, label = "Done", kind = BtnKind.Primary)
    }
}

/** What a key's row says: its words, its state, and whether an ember stands before that. */
internal class KeyRow(val part: com.swordfish.lemuroid.app.flint.Keys.Part, val sub: String, val state: String, val lit: Boolean)

/** The eight rows of "Accounts and keys", as Hearth's, in the settings and in the setup. */
internal fun keyRows(ctx: android.content.Context): List<KeyRow> =
    com.swordfish.lemuroid.app.flint.Keys.parts.map { p ->
        val set = com.swordfish.lemuroid.app.flint.Keys.get(p, FlintPrefs.key(ctx, p.source.name)).isNotBlank()
        val refused = set && p.source === com.swordfish.lemuroid.app.flint.Scrapers.SteamGridDb && FlintPrefs.keyRefused(ctx)
        KeyRow(
            p,
            if (refused) "SteamGridDB did not accept this key. Check it and enter it again" else p.sub,
            if (!set) "Not set" else if (refused) "Not accepted" else "Set",
            set && !refused,
        )
    }

/** The window for one part of a key. */
internal fun keyText(
    st: FlintState,
    p: com.swordfish.lemuroid.app.flint.Keys.Part,
    changed: () -> Unit,
) = Dlg.Text(p.title, com.swordfish.lemuroid.app.flint.Keys.get(p, FlintPrefs.key(st.context, p.source.name)), key = true, secret = p.secret) {
    st.saveKeyPart(p, it)
    changed()
}

internal const val KEYS = "Accounts and keys"

/** Every key and account for artwork and details, as Hearth's window: a row for each part. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.KeysDialog(
    st: FlintState,
    d: Dlg.Keys,
) {
    val ctx = LocalContext.current
    SettingsVersion.value
    val fr = rememberAutoFocus()
    val rows = keyRows(ctx)
    val first = remember { rows.indexOfFirst { it.part.title == d.at }.coerceAtLeast(0) }
    DialogTitle(KEYS)
    WindowPart(2.dp) {
        rows.forEachIndexed { i, r ->
            SettingRow(r.part.title, r.sub, r.state, lit = r.lit, focusRequester = if (i == first) fr else null) {
                st.openOver(keyText(st, r.part) { SettingsVersion.value++ }, Dlg.Keys(r.part.title))
            }
        }
        SubLabel("Used for both artwork and details. Libretro needs no key. Keys stay on this device and are left out of backups unless you allow it.", Modifier.padding(horizontal = 14.dp, vertical = 9.dp), FireType.BODY, 6)
    }
    Row {
        Spacer(Modifier.weight(1f))
        HButton({ st.dialog = null }, label = "Close", kind = BtnKind.Quiet, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.PickDialog(
    st: FlintState,
    d: Dlg.Pick,
) = PickList(d, { st.dialog = null })

/** Hearth's pick dialog: plain rows, the lit ember before the name of the current choice, a coal before the others; the current one has the focus. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.PickList(
    d: Dlg.Pick,
    close: () -> Unit,
    picked: FocusRequester? = null,
) {
    val first = picked ?: rememberAutoFocus()
    if (d.about != null) AboutTitle(d.title, d.about) else DialogTitle(d.title)
    val marks = d.choice
    val at = androidx.compose.foundation.lazy.rememberLazyListState()
    LazyColumn(Modifier.weight(1f, fill = false).fireListFade(at), at, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        itemsIndexed(d.options) { i, o ->
            val tags = d.tags?.getOrNull(i).orEmpty()
            val tagRow: (@Composable () -> Unit)? =
                if (tags.isEmpty()) {
                    null
                } else {
                    {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            tags.forEach { t -> Pill(t, color = if (t == "Fastest") LabelFastest else if (t == "New") LabelNew else null) }
                        }
                    }
                }
            SettingRow(
                o,
                d.subs?.getOrNull(i),
                focusRequester = if (i == d.index.coerceAtLeast(0)) first else null,
                ember = if (marks) i == d.index else null,
                trailing = tagRow,
            ) {
                close()
                d.onPick(i)
            }
        }
    }
}

/**
 * A number on a bar: the kit's window ([FireSliderDialog]), the same in every app. The focus starts on the bar; left and right change the
 * value, A is Done. Cancel, B and a tap beside it bring the old value back. A finger changes it while it moves, and one sound plays when it
 * lets go. [over]: over the pause menu.
 */
@Composable
private fun SliderHost(
    d: Dlg.Slider,
    close: () -> Unit,
    over: Boolean = false,
) {
    val f = LocalFire.current
    val step = d.step.coerceAtLeast(1)
    fun share(x: Int) = (x - d.min).toFloat() / (d.max - d.min).coerceAtLeast(1)
    val bar = rememberAutoFocus()
    var v by remember(d) { mutableStateOf(com.swordfish.lemuroid.app.flint.ui.firelight.fireSliderStep(share(d.value), d.min, d.max, step)) }
    val done = remember(d) { booleanArrayOf(false) }
    var onBar by remember { mutableStateOf(false) }
    var onCancel by remember { mutableStateOf(false) }
    var onDone by remember { mutableStateOf(false) }

    fun set(x: Int) {
        if (x == v) return
        v = x
        d.onMove?.invoke(x)
    }

    fun finish() {
        done[0] = true
        close()
        d.onSave(v)
    }
    // B, the dimmed layer or Cancel: what moved goes back
    androidx.compose.runtime.DisposableEffect(d) { onDispose { if (!done[0]) d.onCancel?.invoke() } }
    WindowHints(com.swordfish.lemuroid.app.flint.ui.firelight.fireSliderHints(!onCancel && !onDone).map { it.key to it.label })
    Box(Modifier.fillMaxSize()) {
        FireScrim(f, Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() })
        Box(Modifier.fillMaxSize().padding(bottom = FireSpec.BAR), contentAlignment = Alignment.Center) {
            com.swordfish.lemuroid.app.flint.ui.firelight.FireSliderDialog(
                d.title, v, d.min, d.max, step, com.swordfish.lemuroid.app.flint.ui.firelight.fireSliderWord(v, d.unit), f,
                // a tap on the card itself does nothing
                Modifier.pointerInput(Unit) { detectTapGestures { } }.holdFocus(d, bar, over = over).focusGroup(),
                barFocused = onBar,
                cancelFocused = onCancel,
                doneFocused = onDone,
                barModifier =
                    Modifier
                        .onPreviewKeyEvent { e ->
                            val right = e.key == Key.DirectionRight
                            if (!right && e.key != Key.DirectionLeft) return@onPreviewKeyEvent false
                            if (e.type == KeyEventType.KeyDown) {
                                val next = (v + if (right) step else -step).coerceIn(d.min, d.max)
                                val moved = next != v
                                set(next)
                                com.swordfish.lemuroid.app.flint.Sounds.step(moved)
                            }
                            true
                        }
                        .then(focusStop(::finish, { onBar = it }, bar))
                        // a finger beside the bar itself is no Done
                        .pointerInput(Unit) { detectTapGestures { } },
                cancelModifier = focusStop(close, { onCancel = it }, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back),
                doneModifier = focusStop(::finish, { onDone = it }),
                animate = LocalFireAnimate.current,
                onSlide = ::set,
                onLetGo = { com.swordfish.lemuroid.app.flint.Sounds.step(true) },
            )
        }
    }
}

/** A value over the pause menu (Touch controls opacity). */
@Composable
fun SliderOverlay(
    d: Dlg.Slider,
    close: () -> Unit,
) = InWindow { SliderHost(d, close, over = true) }

/** "Press a button for A" over the pause menu, the same card as [PickOverlay]. */
@Composable
fun CaptureOverlay(
    d: Dlg.Capture,
    close: () -> Unit,
) {
    val f = LocalFire.current
    WindowHints(emptyList())
    Box(Modifier.fillMaxSize()) {
        FireScrim(f, Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() })
        Box(Modifier.fillMaxSize().padding(bottom = FireSpec.BAR), contentAlignment = Alignment.Center) {
            Column(
                Modifier
                    .padding(FireSpec.EDGE)
                    .widthIn(max = com.swordfish.lemuroid.app.flint.ui.firelight.FireDialogSpec.MAX_WIDTH)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(FireSpec.CARD_RADIUS))
                    .fireSolid(f, RoundedCornerShape(FireSpec.CARD_RADIUS))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(com.swordfish.lemuroid.app.flint.ui.firelight.FireDialogSpec.PADDING),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) { CaptureBody(d, close) }
        }
    }
}

/**
 * Waits for one button of the controller (B too, so B can't cancel here): it goes to [Dlg.Capture.onKey] and the window
 * closes. The bar runs down for 5 seconds; then, or with Cancel by touch, the button keeps what it had.
 */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.CaptureBody(
    d: Dlg.Capture,
    close: () -> Unit,
) {
    var left by remember { mutableStateOf(1f) }
    androidx.compose.runtime.DisposableEffect(d) {
        com.swordfish.lemuroid.app.flint.KeyCapture.onKey = { code ->
            com.swordfish.lemuroid.app.flint.KeyCapture.onKey = null
            com.swordfish.lemuroid.app.flint.Sounds.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select) {
                d.onKey(code)
                close()
            }
        }
        onDispose { com.swordfish.lemuroid.app.flint.KeyCapture.onKey = null }
    }
    androidx.compose.runtime.LaunchedEffect(d) {
        // the time itself, not an animation: with Android's "Remove animations" an animation ends at once, and so did the wait
        val start = androidx.compose.runtime.withFrameNanos { it }
        while (left > 0f) androidx.compose.runtime.withFrameNanos { left = (1f - (it - start) / 5e9f).coerceAtLeast(0f) }
        close()
    }
    WindowPart { DialogTitle(d.title, d.body) }
    com.swordfish.lemuroid.app.flint.ui.firelight.FireBarTrack(left, LocalFire.current, LocalFire.current.text.copy(alpha = 0.12f), height = 6.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        HButton(close, label = "Cancel", kind = BtnKind.Quiet, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
    }
}

/** Step 1 of "Replace artwork and details", as in Hearth: what to replace, and whether the player's own pictures go too. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.ReplaceDialog(
    st: FlintState,
    d: Dlg.Replace,
) {
    val fr = rememberAutoFocus()
    var what by remember { mutableStateOf(d.what) }
    var mine by remember { mutableStateOf(d.mine) }
    DialogTitle("Replace artwork and details")
    WindowPart(2.dp) {
        listOf(
            "Artwork" to "Cover, background and logo",
            "Details" to "Release date, genre, description and more",
            "Both" to null,
        ).forEachIndexed { i, (name, sub) -> SettingRow(name, sub, focusRequester = if (i == d.what) fr else null, ember = what == i) { what = i } }
        if (what != 1) ToggleRow("Also replace artwork I chose myself", "Off: pictures you picked or uploaded stay as they are", mine) { mine = it }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Spacer(Modifier.weight(1f))
        HButton({ st.dialog = null }, label = "Cancel", kind = BtnKind.Quiet, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
        HButton({ st.dialog = Dlg.ReplacePlatforms(what, mine) }, label = "Choose platforms", kind = BtnKind.Primary)
    }
}

/** Step 2: the platforms that have games. None is chosen at first. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.ReplacePlatformsDialog(
    st: FlintState,
    d: Dlg.ReplacePlatforms,
) {
    val ctx = LocalContext.current
    val fr = rememberAutoFocus()
    var games by remember { mutableStateOf<List<Game>>(emptyList()) }
    LaunchedEffect(Unit) { games = st.db.gameDao().flintAll() }
    val platforms =
        com.swordfish.lemuroid.lib.library.MetaSystemID.values()
            .map { m -> m to m.systemIDs.map { it.dbname }.let { ids -> games.filter { it.systemId in ids } } }
            .filter { it.second.isNotEmpty() }
    var picked by remember { mutableStateOf(emptySet<String>()) }
    DialogTitle("Choose platforms")
    val at = androidx.compose.foundation.lazy.rememberLazyListState()
    LazyColumn(Modifier.weight(1f, fill = false).fireListFade(at), at, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        item {
            val every = platforms.isNotEmpty() && picked.size == platforms.size
            SettingRow("All platforms", null, focusRequester = fr, ember = every) { picked = if (every) emptySet() else platforms.map { it.first.name }.toSet() }
        }
        items(platforms.size) { i ->
            val (m, list) = platforms[i]
            SettingRow(ctx.getString(m.titleResId), list.size.toString() + if (list.size == 1) " game" else " games", ember = m.name in picked) {
                picked = if (m.name in picked) picked - m.name else picked + m.name
            }
        }
    }
    fun done() {
        if (picked.isEmpty()) return
        st.dialog = null
        st.getAgain(platforms.filter { it.first.name in picked }.flatMap { it.second }, d.what, keepMine = !d.mine)
    }
    PadEffect { if (it == com.swordfish.lemuroid.app.flint.Pad.START) com.swordfish.lemuroid.app.flint.Sounds.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select) { done() } }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        SubLabel(picked.size.toString() + " selected", Modifier.weight(1f), FireType.BODY, 1)
        HButton({ st.dialog = Dlg.Replace(d.what, d.mine) }, label = "Back", kind = BtnKind.Quiet, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
        HButton(::done, label = "Done", kind = BtnKind.Primary, enabled = picked.isNotEmpty())
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.ConfirmDialog(
    st: FlintState,
    d: Dlg.Confirm,
) = ConfirmBody(d, { st.dialog = null })

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.ConfirmBody(
    d: Dlg.Confirm,
    close: () -> Unit,
    focus: FocusRequester? = null,
) {
    val fr = focus ?: rememberAutoFocus()
    val back = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back
    // three buttons may need two lines on a phone
    WindowWords(d.title, d.body) { keys -> androidx.compose.foundation.layout.FlowRow(
        keys.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HButton(close, label = d.no, kind = BtnKind.Quiet, focusRequester = if (d.danger) fr else null, sound = back)
        d.second?.let { (words, act) ->
            HButton({
                close()
                act()
            }, label = words, kind = BtnKind.Quiet)
        }
        HButton({
            close()
            d.onYes()
        }, label = d.action, kind = BtnKind.Primary, focusRequester = if (d.danger) null else fr, sound = if (d.danger && !d.up) back else com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select)
    } }
}

/**
 * The notification question, as the guide's Permissions rule and Hearth's notification access: our dialog says why first,
 * then Android asks. Either answer goes on with what asked ([Dlg.Notifications.then]); the dialog stays until Android's
 * answer is back.
 */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.NotificationsDialog(
    st: FlintState,
    d: Dlg.Notifications,
) {
    val fr = rememberAutoFocus()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // after a no Android asks no more by itself: then its settings are the way
    val closed = remember { androidAsksNoMore(ctx) }
    fun done() {
        com.swordfish.lemuroid.app.flint.FlintPrefs.setNotificationsAsked(ctx, true)
        st.dialog = null
        d.then()
    }
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { yes ->
        FlintPrefs.setNotificationsRefused(ctx, !yes)
        done()
    }
    WindowWords(
        "Let Cauldron show a notification?",
        "While a game runs, Cauldron shows a notification you can tap to go back to it. Nothing leaves your device. " + if (closed) "Android's settings open next." else "Android asks next.",
    ) { keys -> Row(keys, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Spacer(Modifier.weight(1f))
        HButton({ done() }, label = "Not now", kind = BtnKind.Quiet, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
        HButton({
            if (closed) {
                done()
                openNotificationSettings(ctx)
            } else if (android.os.Build.VERSION.SDK_INT >= 33) launcher.launch(android.Manifest.permission.POST_NOTIFICATIONS) else done()
        }, label = "Continue", kind = BtnKind.Primary, focusRequester = fr)
    } }
}

/** Android has been told no and doesn't ask again. */
internal fun androidAsksNoMore(ctx: android.content.Context): Boolean {
    if (!FlintPrefs.notificationsRefused(ctx) || FlintPrefs.notificationsAllowed(ctx)) return false
    var c: android.content.Context? = ctx
    while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
    return (c as? android.app.Activity)?.shouldShowRequestPermissionRationale("android.permission.POST_NOTIFICATIONS") != true
}

/** Android's own page about Cauldron's notifications. */
internal fun openNotificationSettings(ctx: android.content.Context) {
    runCatching {
        ctx.startActivity(
            android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/** A message with only Close: no button in the accent. A long text is shown in full and scrolls inside the card. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.InfoDialog(
    st: FlintState,
    d: Dlg.Info,
) {
    // the window that waits for the confirm button: "Cancel" is there for a finger, and Start does the same
    val waits = st.asksForConfirm(d)
    val fr = if (waits) null else rememberAutoFocus()
    WindowWords(d.title, d.body) { keys -> Row(keys) {
        Spacer(Modifier.weight(1f))
        HButton({ st.dialog = null }, if (waits) Modifier.focusProperties { canFocus = false } else Modifier, label = d.close, kind = BtnKind.Quiet, focusRequester = fr, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
    } }
}

/** Where something at the bottom of the screen begins, in the window's pixels: the highest of what is there. */
internal open class TopOf {
    var top by mutableStateOf<Float?>(null)
        private set
    private val all = HashMap<Any, Float>()

    fun put(
        who: Any,
        y: Float,
    ) {
        all[who] = y
        top = all.values.minOrNull()
    }

    fun gone(who: Any) {
        all -= who
        top = all.values.minOrNull()
    }

    /** For the tests: their screens are never closed as on a device. */
    fun forget() {
        all.clear()
        top = null
    }
}

/** Where the large buttons of the setup begin, and where the screen that holds the messages ends. */
internal object SetupButtonsAt : TopOf() {
    var end by mutableStateOf(0f)
}

/** Where the bar at the bottom begins: the hints, or the large touch buttons of the library on a phone. */
internal object BarAt : TopOf()

/** Says where this bar begins, for the messages above it. */
@Composable
internal fun Modifier.isBar(): Modifier {
    val me = remember { Any() }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { BarAt.gone(me) } }
    return this.onGloballyPositioned { BarAt.put(me, it.positionInWindow().y) }
}

/** Asks where the messages' screen ends: they stand above the bar, wherever that is. */
private fun messageBelow(): Modifier = Modifier.onGloballyPositioned { SetupButtonsAt.end = it.positionInWindow().y + it.size.height }

/** How far above the lower edge a message stands: 12 above whatever bar is there, in the setup 12 above its large buttons. */
@Composable
private fun messageAir(st: FlintState): Dp {
    val top = if (st.current == com.swordfish.lemuroid.app.flint.Screen.Setup) SetupButtonsAt.top else BarAt.top
    if (top == null || SetupButtonsAt.end <= top) return FireSpec.EDGE
    return with(androidx.compose.ui.platform.LocalDensity.current) { (SetupButtonsAt.end - top).toDp() } + FireSpec.EDGE
}

/**
 * A short message at the bottom of the screen: the kit's solid pill, 12 above the bar, with a lit ember for done, a coal for failed and
 * nothing where it only explains. One line, two on a narrow screen.
 */
@Composable
fun ToastHost(st: FlintState) {
    val t = st.toast ?: return
    Box(messageBelow().fillMaxSize().padding(bottom = messageAir(st)).padding(horizontal = sidePad()), contentAlignment = Alignment.BottomCenter) {
        com.swordfish.lemuroid.app.flint.ui.firelight.FireMessage(t, LocalFire.current, ok = st.toastOk)
    }
}

/**
 * The message before Cauldron closes (the guide's "A message to finish a step"): the kit's FireKeyMessage, with B drawn
 * as the hint bar's key for a controller, the words alone for Android's back. 12 above the hint bar, never takes focus.
 */
@Composable
fun CloseHintHost(st: FlintState) {
    val withKey = st.closeHint ?: return
    val f = LocalFire.current
    // FireSpec.EDGE above the bar, as every message; it is more than the glow's FireSpec.REACH, so the glow has its room
    Box(messageBelow().fillMaxSize().padding(bottom = messageAir(st), start = FireSpec.REACH, end = FireSpec.REACH), contentAlignment = Alignment.BottomCenter) {
        if (withKey) {
            com.swordfish.lemuroid.app.flint.ui.firelight.FireKeyMessage("Press", f, key = keyShown("B"), after = "again to close Cauldron")
        } else {
            com.swordfish.lemuroid.app.flint.ui.firelight.FireKeyMessage("Go back again to close Cauldron", f)
        }
    }
}

/**
 * Hearth's segmented choice in the picture window: a glass pill, the chosen word in a quiet light pill, and behind each word
 * an ember ([lit]: lit when that kind has a picture, a coal when not). [focus] goes on the chosen one.
 */
@Composable
private fun PictureSegments(
    options: List<String>,
    index: Int,
    onChange: (Int) -> Unit,
    focus: FocusRequester? = null,
    /** An ember behind the word: lit or a coal, null for none. */
    lit: List<Boolean?>? = null,
    modifier: Modifier = Modifier,
    /** Whether the chosen word has the focus. */
    onTab: ((Boolean) -> Unit)? = null,
) {
    val f = LocalFire.current
    val shape = RoundedCornerShape(50)
    // where more words follow the end fades softly, and the chosen one is always in view
    val scroll = androidx.compose.foundation.rememberScrollState()
    val soft = with(androidx.compose.ui.platform.LocalDensity.current) { 34.dp.toPx() }
    val chosen = remember { intArrayOf(0, 0) }
    LaunchedEffect(index, scroll.maxValue) {
        delay(30)
        val room = scroll.viewportSize
        if (scroll.maxValue in 1 until Int.MAX_VALUE && room > 0) {
            val (from, to) = chosen
            val edge = soft.toInt()
            if (from - edge < scroll.value) scroll.animateScrollTo((from - edge).coerceAtLeast(0))
            if (to + edge > scroll.value + room) scroll.animateScrollTo((to + edge - room).coerceAtMost(scroll.maxValue))
        }
    }
    Row(
        modifier.clip(shape).fireGlass(f, shape)
            .fireSideFade({ (scroll.value / soft).coerceIn(0f, 1f) }, { ((scroll.maxValue - scroll.value) / soft).coerceIn(0f, 1f) })
            .horizontalScroll(scroll).padding(3.dp),
    ) {
        options.forEachIndexed { i, o ->
            val m =
                (if (i == index && focus != null) Modifier.focusRequester(focus) else Modifier)
                    .then(if (i == index && onTab != null) Modifier.onFocusChanged { onTab(it.hasFocus) } else Modifier)
                    .then(
                        if (i != index) Modifier else Modifier.onGloballyPositioned {
                            val x = it.positionInParent().x.toInt()
                            chosen[0] = x
                            chosen[1] = x + it.size.width
                        },
                    )
            FocusBox({ onChange(i) }, m.heightIn(min = 40.dp), shape, background = if (i == index) f.text.copy(alpha = 0.14f) else null, elevate = false) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 9.dp).align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Label(o, size = FireType.BODY, weight = if (i == index) FontWeight.SemiBold else FontWeight.Medium)
                    lit?.getOrNull(i)?.let { FireEmberDot(it, f, size = 7.dp) }
                }
            }
        }
    }
}
