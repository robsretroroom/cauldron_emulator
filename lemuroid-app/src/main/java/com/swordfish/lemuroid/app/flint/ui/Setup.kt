package com.swordfish.lemuroid.app.flint.ui

import com.swordfish.lemuroid.app.flint.ui.firelight.FireHearthWords
import com.swordfish.lemuroid.app.flint.ui.firelight.FireType
import kotlinx.coroutines.launch
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalItemFocused
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.sp
import com.swordfish.lemuroid.app.flint.ui.firelight.fireBarFade
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireEmberDot
import com.swordfish.lemuroid.app.flint.ui.firelight.fireGlass
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.HearthLink
import com.swordfish.lemuroid.app.flint.HearthTheme
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.flint.Scrapers

/**
 * The steps: everything about Hearth is on the first one (kit 32). [saved] is the number a setup that was left is noted with.
 * It never changes, so an update in the middle of the setup goes on at the right step: Look came later and has a new one.
 */
enum class SetupStep(val saved: Int, val title: String) {
    WELCOME(0, "Welcome"),
    GAMES(1, "Games"),
    ARTWORK(2, "Artwork"),
    LOOK(4, "Look"),
    DONE(3, "Done"),
    ;

    companion object {
        /** The steps there are now: Look only while Cauldron's look is its own. */
        fun shown(hearthSetsTheme: Boolean) = entries.filter { it != LOOK || !hearthSetsTheme }

        /** The step noted as [saved], or the one after it when it isn't there now. */
        fun of(
            saved: Int,
            shown: List<SetupStep>,
        ): SetupStep = (entries.firstOrNull { it.saved == saved } ?: WELCOME).let { if (it in shown) it else DONE }
    }
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun SetupScreen(st: FlintState) {
    val ctx = LocalContext.current
    val p = LocalPal.current
    val compact = LocalCompact.current
    var saved by remember { mutableIntStateOf(FlintPrefs.setupStep(ctx)) }
    // read again for every press: Match Hearth on the first step, or a backup, changes which steps there are
    fun shown() = SetupStep.shown(hearthSetsTheme(ctx))
    fun at() = SetupStep.of(saved, shown())
    fun go(by: Int) {
        val all = shown()
        saved = all[(all.indexOf(at()) + by).coerceIn(0, all.size - 1)].saved
    }
    ThemeVersion.value
    val steps = shown()
    val now = at()
    val step = steps.indexOf(now)
    androidx.compose.runtime.LaunchedEffect(now) { FlintPrefs.setSetupStep(ctx, now.saved) }
    var version by remember { mutableIntStateOf(0) }
    // Hearth is asked directly: right after installing both, its folder may not exist yet
    androidx.compose.runtime.LaunchedEffect(Unit) { HearthTheme.refresh(ctx) }
    val back: () -> Unit = { if (at() != SetupStep.WELCOME) go(-1) else if (st.canGoBack()) st.back() }
    androidx.compose.runtime.DisposableEffect(Unit) {
        st.backHandler = {
            if (at() != SetupStep.WELCOME) {
                go(-1)
                true
            } else {
                false
            }
        }
        onDispose { st.backHandler = null }
    }

    fun finish() {
        FlintPrefs.setSetupDone(ctx, true)
        FlintPrefs.setSetupStep(ctx, 0)
        // the setup animation picks up the stone where the Done step leaves it, then fades into the library: each time the setup
        // is finished, also after "Run the setup again" (kit 38)
        if (FlintPrefs.moves(ctx)) st.setupAnimation = true
        st.replace(Screen.Library)
        st.setupFinished()
    }

    // the kit's setup frame (kit 25), at Hearth's sizes: the glass panel at the left with the logo, which grows with each
    // step, and the steps as embers; "STEP n OF m", the step's title and sentence, the step, then its buttons. On a
    // narrow screen no panel, the logo small above the first step's title
    val buttons = remember { androidx.compose.runtime.mutableStateOf<Pair<Any, @Composable () -> Unit>?>(null) }
    val words = remember { androidx.compose.runtime.mutableStateOf<Pair<String, String>?>(null) }
    val mainButton = remember { FocusRequester() }
    val mainThere = remember { booleanArrayOf(false) }
    androidx.compose.runtime.CompositionLocalProvider(LocalSetupMain provides (mainButton to mainThere), LocalBack provides back, LocalSetupButtons provides buttons, LocalSetupText provides words) {
        // the last line stands clear of Android's own bar, where that shows, and above an open keyboard
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom))) {
            // held upright the kit's strip beside the camera comes first, as Hearth's setup
            if (upright()) StatusStrip()
            com.swordfish.lemuroid.app.flint.ui.firelight.FireSetupFrame(
                com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Cauldron,
                LocalFire.current,
                steps.map { it.title },
                step,
                words.value?.first ?: "",
                modifier = Modifier.weight(1f),
                text = words.value?.second,
                compact = compact,
                // held upright: the logo at the top, the words near the thumb
                upright = upright(),
                // the kit grows the logo from step to step: the fire, and a bubble with each step
                animate = FlintPrefs.moves(ctx),
                content = {
                    // the step takes what the title and the buttons leave: its rows scroll before a button is lost
                    // down from the step leads to its main button, as before the two were equally wide: never by chance to "Back"
                    Box(
                        Modifier.weight(1f, fill = false)
                            .focusProperties { exit = { if (it == androidx.compose.ui.focus.FocusDirection.Down && mainThere[0]) mainButton else FocusRequester.Default } }
                            .focusGroup(),
                    ) {
                        when (now) {
                            SetupStep.WELCOME -> Welcome(st, version, { version++ }) { go(1) }
                            SetupStep.GAMES -> Games(st, version, { version++ }) { go(1) }
                            SetupStep.ARTWORK -> Artwork(st, version, { version++ }) { go(1) }
                            SetupStep.LOOK -> Look { go(1) }
                            SetupStep.DONE -> Done(st) { finish() }
                        }
                    }
                },
                // a step names its buttons a moment after it is there
                buttons = { buttons.value?.second?.invoke() },
            )
        }
    }
}

/** Where a step's title and sentence go: the kit's frame draws them above the step. */
private val LocalSetupText =
    androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.runtime.MutableState<Pair<String, String>?>?> { null }

@Composable
private fun StepText(
    title: String,
    body: String,
) {
    // the kit's frame draws them (FireSetupFrame's title and text)
    val slot = LocalSetupText.current
    androidx.compose.runtime.SideEffect { slot?.value = title to body }
}

/** The button that goes on ("Next", "Skip" and the last step's own), and whether it is there. */
private val LocalSetupMain = androidx.compose.runtime.staticCompositionLocalOf<Pair<FocusRequester, BooleanArray>?> { null }

/** Where a step's buttons go: the large row at the bottom, never scrolled away. */
private val LocalSetupButtons =
    androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.runtime.MutableState<Pair<Any, @Composable () -> Unit>?>?> { null }

@Composable
private fun Buttons(content: @Composable () -> Unit) {
    val slot = LocalSetupButtons.current ?: return
    val token = remember { Any() }
    androidx.compose.runtime.SideEffect { slot.value = token to content }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { if (slot.value?.first === token) slot.value = null } }
}

/** One of the large buttons at the bottom of every step. [main]: in the accent. */
@Composable
private fun WideButton(
    label: String,
    onClick: () -> Unit,
    main: Boolean = false,
    key: String? = null,
    back: Boolean = false,
    focusRequester: FocusRequester? = null,
    sound: com.swordfish.lemuroid.app.flint.ui.firelight.FireSound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select,
) {
    var on by remember { mutableStateOf(false) }
    val goesOn = LocalSetupMain.current?.takeIf { !back }
    if (goesOn != null) {
        androidx.compose.runtime.DisposableEffect(goesOn) {
            goesOn.second[0] = true
            onDispose { goesOn.second[0] = false }
        }
    }
    // where the row begins, for the messages above it: the highest of its buttons
    val me = remember { Any() }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { SetupButtonsAt.gone(me) } }
    com.swordfish.lemuroid.app.flint.ui.firelight.FireWideButton(
        label,
        LocalFire.current,
        on,
        Modifier.onGloballyPositioned { SetupButtonsAt.put(me, it.positionInWindow().y) }.then(if (goesOn != null) Modifier.focusRequester(goesOn.first) else Modifier).then(focusStop(onClick, { on = it }, focusRequester, sound)),
        main = main,
        key = key,
        animate = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate.current,
    )
}

/** "Back" beside "Next", from the second step on. While a controller is in use it shows the key that goes back, with the printed letter. */
@Composable
private fun BackButton() {
    val back = LocalBack.current ?: return
    WideButton("Back", back, key = if (LocalController.current) keyShown("B") else null, back = true, sound = com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back)
}

@Composable
private fun Welcome(
    st: FlintState,
    version: Int,
    changed: () -> Unit,
    next: () -> Unit,
) {
    val ctx = LocalContext.current
    // an older Hearth has no live theme: then only its folder is offered
    val live = HearthTheme.answer == HearthTheme.Answer.FOUND
    val here = remember { FolderActions.hearthFolderExists() } || live
    val fr = rememberAutoFocus(live)
    StepText("Welcome to Cauldron", "A few short steps, all changeable later in Settings.")
    version
    ThemeVersion.value
    if (!here) {
        // without Hearth the button stands alone: a card, not a row. Once it is answered it says the letter, in words, without an ember
        val letter = com.swordfish.lemuroid.app.flint.ButtonLetters.of(ctx)?.confirm
        StepCards(
            StepCard(FireHearthWords.CONFIRM, if (letter == null) FireHearthWords.CONFIRM_SUB else FireHearthWords.confirmSet(letter)) { st.askConfirmButton(changed) },
            first = fr,
        )
    } else {
        StepPanel {
            // everything about Hearth, when it is on the device
            if (live) {
                MatchHearthRow(fr, changed)
                HearthButtonsRow(null, changed)
            }
            val connected = FlintPrefs.suiteFolder(ctx) != null
            SettingRow(
                "Connect Hearth's folder",
                "Favorites, hidden games, artwork keys and save backups",
                focusRequester = if (live) null else fr,
                mark = com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Hearth,
                trailing = { EmberValue(if (connected) "Connected" else "Not connected", connected) },
            ) {
                st.connectHearth {
                    st.importHearthBackupFromFolder()
                    // its games too, unless a folder is chosen already
                    st.scope.launch {
                        FolderActions.takeHearthGames(st)
                        changed()
                    }
                }
            }
            if (live && hearthSetsButtons(ctx)) {
                // Hearth sets the button; the letter only once somebody has answered there
                if (com.swordfish.lemuroid.app.flint.ButtonLetters.hearth(ctx) == null) ButtonLetterRow({}, null, changed)
            } else {
                val letter = com.swordfish.lemuroid.app.flint.ButtonLetters.of(ctx)?.confirm
                SettingRow(FireHearthWords.CONFIRM, if (letter == null) FireHearthWords.CONFIRM_SUB else FireHearthWords.confirmSet(letter)) { st.askConfirmButton(changed) }
            }
        }
    }
    Buttons { WideButton("Next", next, main = true) }
}

/** Rows in one box, the kit's ([FireSetupRows]): it scrolls where they don't fit, and never ends between two of them. */
@Composable
private fun StepPanel(content: @Composable () -> Unit) =
    androidx.compose.runtime.CompositionLocalProvider(LocalDenseRows provides true) {
        val scroll = androidx.compose.foundation.rememberScrollState()
        com.swordfish.lemuroid.app.flint.ui.firelight.FireSetupRows(LocalFire.current, Modifier.panelMark(scroll), scroll) { content() }
    }

/** A choice of a step that stands without Hearth's rows. [done], for one of the setup's tasks: a coal before its title until it is done, then a lit ember. */
private class StepCard(val title: String, val sub: String, val done: Boolean? = null, val act: () -> Unit)

/** The kit's option cards: two per row, also when there is only one, and one per row held upright. [first] is the first card's. */
@Composable
private fun StepCards(
    vararg cards: StepCard,
    first: FocusRequester? = null,
) {
    val f = LocalFire.current
    val perRow = if (upright()) 1 else 2
    Column(
        Modifier
            // the air Hearth leaves under the step's sentence, for the card that grows
            .padding(top = 6.dp)
            // a card with the focus grows and glows over its edge, and the edge of a list would cut that off
            .layout { m, c ->
                val b = CARD_BLEED.roundToPx()
                val pl = m.measure(c.copy(minWidth = 0, minHeight = 0, maxWidth = c.maxWidth + 2 * b, maxHeight = if (c.hasBoundedHeight) c.maxHeight + 2 * b else c.maxHeight))
                layout((pl.width - 2 * b).coerceIn(c.minWidth, c.maxWidth), (pl.height - 2 * b).coerceAtLeast(c.minHeight)) { pl.place(-b, -b) }
            }
            .panelScroll()
            .padding(CARD_BLEED),
        // rows of cards 12 apart, two cards beside each other 24, in every shape
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        cards.toList().chunked(perRow).forEachIndexed { r, row ->
            // two cards beside each other are equally high
            Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                row.forEachIndexed { c, card ->
                    FocusBox(card.act, Modifier.weight(1f).fillMaxHeight(), plain = true, focusRequester = first.takeIf { r == 0 && c == 0 }) {
                        com.swordfish.lemuroid.app.flint.ui.firelight.FireOptionCard(
                            card.title,
                            card.sub,
                            f,
                            LocalItemFocused.current,
                            Modifier.fillMaxSize(),
                            com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFireAnimate.current,
                            task = card.done?.let { com.swordfish.lemuroid.app.flint.ui.firelight.FireSetupTask(done = it, next = true) },
                        )
                    }
                }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** How far the cards' list reaches over its own room on every side, for the glow of a card. As Hearth's. */
private val CARD_BLEED = 14.dp

/** A row's value with an ember before it: lit for what is ready (Found, Set, Connected), a coal for what is not. */
@Composable
private fun EmberValue(
    text: String,
    lit: Boolean,
) {
    val f = LocalFire.current
    val p = LocalPal.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // "Set" with a lit ember, "Not set" with nothing, not even a coal (the guide's Embers)
        if (lit) FireEmberDot(true, f)
        Label(text, size = FireType.BODY, color = p.sub, maxLines = 1)
    }
}

@Composable
private fun Games(
    st: FlintState,
    version: Int,
    changed: () -> Unit,
    next: () -> Unit,
) {
    val ctx = LocalContext.current
    val fr = rememberAutoFocus()
    val nextFr = remember { FocusRequester() }
    val found = remember { FolderActions.hearthFolderExists() }
    var current by remember { mutableStateOf(FolderActions.currentFolder(st)) }
    // the guide's setup rule: an answered question shows its answer, and the focus goes on to Next. The choice is read
    // again when Android's folder picker hands back, so it shows even when the picker's answer arrives after the step
    // was drawn again
    var answered by remember { mutableIntStateOf(0) }
    fun took() {
        val now = FolderActions.currentFolder(st)
        if (now != null && now != current) answered++
        current = now
    }
    val owner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) took() }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    androidx.compose.runtime.LaunchedEffect(answered) {
        if (answered > 0) {
            kotlinx.coroutines.delay(120)
            com.swordfish.lemuroid.app.flint.Sounds.quiet()
            runCatching { nextFr.requestFocus() }
        }
    }
    // a restored backup is an answer too: the focus goes on to what comes next, the folder of the games or Next
    var restores by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(restores) {
        if (restores > 0) {
            kotlinx.coroutines.delay(120)
            com.swordfish.lemuroid.app.flint.Sounds.quiet()
            runCatching { (if (current == null) fr else nextFr).requestFocus() }
        }
    }
    val hearthChosen = current?.trim('/')?.equals("Hearth/Roms", ignoreCase = true) == true
    val connected = version >= 0 && FlintPrefs.suiteFolder(ctx) != null
    // a backup of Cauldron's own in the connected folder comes before anything it would replace; it appears as soon as the
    // folder is connected, also on this step
    var backup by remember { mutableStateOf<FlintState.OwnBackup?>(null) }
    var restored by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(connected, answered, version) { backup = if (FlintPrefs.suiteFolder(ctx) != null) st.newestOwnBackup() else null }
    StepText("Where are your games?", "Android asks once if Cauldron may read the folder you choose.")
    // the folder of the player's own, once it is chosen
    val own = current?.takeIf { !hearthChosen }
    if (!hearthChosen && !found && !connected) {
        // without Hearth there are two ways, side by side
        StepCards(
            if (own != null) {
                StepCard("Folder chosen", "$own. Press to change", done = true) { FolderActions.chooseFolder(st) { took() } }
            } else {
                StepCard("Choose a folder", "Cauldron looks in every folder inside it", done = false) { FolderActions.chooseFolder(st) { took() } }
            },
            StepCard("Create a Hearth folder", "No games yet? One empty folder for every system") { FolderActions.createHearthFolders(st) { took() } },
            first = fr,
        )
    } else {
        StepPanel {
            backup?.let { b ->
                SettingRow("Restore a backup", "Found: " + b.day, trailing = { if (restored) EmberValue("Restored", true) }) {
                    st.dialog =
                        st.asksToRestore("of " + b.day, inSetup = true) {
                            restored = st.restoreInSetup(b)
                            if (restored) restores++
                            changed()
                        }
                }
            }
            // below Hearth's rows it is a row like them
            val chooseRow: @Composable () -> Unit = {
                if (own != null) {
                    SettingRow("Folder chosen", "$own. Press to change", trailing = { EmberValue("Chosen", true) }) {
                        FolderActions.chooseFolder(st) { took() }
                    }
                } else {
                    SettingRow("Choose a folder", "Cauldron looks in every folder inside it") {
                        FolderActions.chooseFolder(st) { took() }
                    }
                }
            }
            if (hearthChosen) {
                SettingRow("Hearth's folders chosen", current + ". Press to change", focusRequester = fr, mark = com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Hearth, trailing = { EmberValue("Chosen", true) }) {
                    FolderActions.useHearthFolders(st) { took(); changed() }
                }
            } else {
                // one choice in Android's picker gives both: Hearth's folder and its games
                SettingRow("Use Hearth's folders", "The same games in both apps", focusRequester = fr, mark = com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Hearth, trailing = { EmberValue("Found", true) }) {
                    FolderActions.useHearthFolders(st) { took(); changed() }
                }
            }
            chooseRow()
        }
    }
    Buttons {
        BackButton()
        // without a folder the setup goes on too; its last step says what is missing
        val has = current != null
        WideButton(com.swordfish.lemuroid.app.flint.ui.firelight.fireSetupNext(skippable = true, allDone = has), next, main = has, focusRequester = nextFr)
    }
}

@Composable
private fun Artwork(
    st: FlintState,
    version: Int,
    changed: () -> Unit,
    next: () -> Unit,
) {
    val ctx = LocalContext.current
    val fr = rememberAutoFocus()
    StepText(
        "Artwork and details",
        "Covers come by themselves. With a free key, Cauldron finds more and better ones.",
    )
    // one key first, the others behind one row. Hearth's keys come over by themselves when Hearth shares them and Cauldron has none of
    // its own yet ("From Hearth" under them); connecting Hearth's folder also brings them from Hearth's backup
    val fromHearth = remember { mutableStateOf(emptySet<String>()) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val shared = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.swordfish.lemuroid.app.flint.HearthLink.read(ctx) } ?: return@LaunchedEffect
        val missing = Scrapers.all.filter { it.needsKey() && FlintPrefs.key(ctx, it.name).isBlank() && !shared[it.name].isNullOrBlank() }.map { it.name }
        if (missing.isEmpty()) return@LaunchedEffect
        st.takeOverKeys(shared.filterKeys { it in missing || it == "order" })
        fromHearth.value = missing.toSet()
        st.say("Took over " + missing.size + " key" + (if (missing.size == 1) "" else "s") + " from Hearth", ok = true)
        changed()
    }
    StepPanel {
        KeyRows(st, version, changed, fr, fromHearth.value)
    }
    // a step that can be skipped: "Skip" until the key that matters most is set, then "Next" (fireSetupNext). Skip goes
    // forward, so it sounds like Select. `version` changes with every key set, so the word follows.
    val set = remember(version) { FlintPrefs.key(ctx, Scrapers.SteamGridDb.name).isNotBlank() }
    Buttons {
        BackButton()
        WideButton(com.swordfish.lemuroid.app.flint.ui.firelight.fireSetupNext(skippable = true, allDone = set), next, main = set)
    }
}

/** SteamGridDB's key, and "More sources", which opens the others in its place. [version] is read so a row shows its key as set right after it is entered. */
@Composable
private fun KeyRows(
    st: FlintState,
    version: Int,
    changed: () -> Unit,
    first: FocusRequester,
    fromHearth: Set<String>,
) {
    val ctx = LocalContext.current
    val main = Scrapers.SteamGridDb.name
    var more by remember { mutableStateOf(false) }
    val moreFr = remember { FocusRequester() }

    @Composable
    fun row(
        name: String,
        focus: FocusRequester?,
    ) {
        val set = version >= 0 && FlintPrefs.key(ctx, name).isNotBlank()
        SettingRow(
            "$name key",
            (if (name in fromHearth && set) "From Hearth · " else "") + (if (name == main) "The most covers. Free at steamgriddb.com" else keyHelp(name)),
            focusRequester = focus,
            trailing = { EmberValue(if (set) "Set" else "Not set", set) },
        ) {
            st.dialog =
                Dlg.Text("$name key", FlintPrefs.key(ctx, name), keyEntry(name), key = true) {
                    st.saveKey(name, it)
                    changed()
                }
        }
    }
    row(main, first)
    val others = Scrapers.all.filter { it.needsKey() && it.name != main }.map { it.name }
    if (!more) {
        val ready = version >= 0 && others.any { FlintPrefs.key(ctx, it).isNotBlank() }
        SettingRow("More sources", others.dropLast(1).joinToString(", ") + " and " + others.last(), trailing = { if (ready) EmberValue("Set", true) else Label("\u203A", size = FireType.ARROW, color = LocalPal.current.sub) }) { more = true }
    } else {
        others.forEachIndexed { i, n -> row(n, if (i == 0) moreFr else null) }
        // the row that opened them is gone: the focus goes on to the first of them
        androidx.compose.runtime.LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(60)
            com.swordfish.lemuroid.app.flint.Sounds.quiet()
            runCatching { moreFr.requestFocus() }
        }
    }
}

/** Theme and accent colour, only while Hearth doesn't set them. A takes one at once; the words of the colours are the heading's. */
@Composable
private fun Look(next: () -> Unit) {
    val ctx = LocalContext.current
    ThemeVersion.value
    val fr = rememberAutoFocus()
    StepText("Make it yours", "You find both in Settings too.")
    Column(Modifier.fillMaxWidth().panelScroll(), verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Segmented(themeChoices.map { it.second }, themeChoices.indexOfFirst { it.first == FlintPrefs.theme(ctx) }, focusRequester = fr) {
            FlintPrefs.setTheme(ctx, themeChoices[it].first)
            choseOwnTheme(ctx)
        }
        AccentColours(FlintPrefs.accent(ctx).coerceIn(0, accentNames.size - 1), heading = { SectionTitle(it) }) {
            FlintPrefs.setAccent(ctx, it)
            choseOwnTheme(ctx)
        }
    }
    Buttons {
        BackButton()
        WideButton("Next", next, main = true)
    }
}

@Composable
private fun Done(
    st: FlintState,
    finish: () -> Unit,
) {
    val ctx = LocalContext.current
    var folder by remember { mutableStateOf(FolderActions.currentFolder(st)) }
    val fr = rememberAutoFocus(folder == null)
    if (folder == null) {
        StepText("Almost ready", "No games folder yet. Cauldron needs one to find your games; Settings, Library has it too.")
        StepCards(StepCard("Choose a folder", "Cauldron looks in every folder inside it", done = false) { FolderActions.chooseFolder(st) { folder = FolderActions.currentFolder(st) } }, first = fr)
    } else {
        StepText("All set", "Covers keep loading in the background. You can start playing now.")
    }
    Buttons {
        BackButton()
        // the notification question in Cauldron's own dialog first, then Android's (guide: Permissions); either answer goes on
        WideButton(if (folder == null) "Open the library" else "Start playing", {
            if (!FlintPrefs.notificationsAllowed(ctx)) st.dialog = Dlg.Notifications(finish) else finish()
        }, main = true, focusRequester = if (folder == null) null else fr)
    }
}
