package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.background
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

/** The steps: with Hearth on the device its own step comes before Artwork, so the keys can always be entered here. */
private fun stepNames(hearth: Boolean) = if (hearth) listOf("Welcome", "Games", "Hearth", "Artwork", "Done") else listOf("Welcome", "Games", "Artwork", "Done")

@Composable
fun SetupScreen(st: FlintState) {
    val ctx = LocalContext.current
    val p = LocalPal.current
    val compact = LocalCompact.current
    var step by remember { mutableIntStateOf(FlintPrefs.setupStep(ctx).coerceIn(0, 4)) }
    androidx.compose.runtime.LaunchedEffect(step) { FlintPrefs.setSetupStep(ctx, step) }
    var version by remember { mutableIntStateOf(0) }
    // the third step is about Hearth when it is on this device; without Hearth it sets up covers instead. Hearth is asked
    // directly: right after installing both, its folder may not exist yet
    androidx.compose.runtime.LaunchedEffect(Unit) { HearthTheme.refresh(ctx) }
    val folderHere = remember { FolderActions.hearthFolderExists() || com.swordfish.lemuroid.app.flint.SuiteFolder.connected(ctx) }
    val hearthHere = folderHere || HearthTheme.answer == HearthTheme.Answer.FOUND
    val steps = stepNames(hearthHere)
    if (step > steps.size - 1) step = steps.size - 1
    val back: () -> Unit = { if (step > 0) step-- else if (st.canGoBack()) st.back() }
    androidx.compose.runtime.DisposableEffect(Unit) {
        st.backHandler = {
            if (step > 0) {
                step--
                true
            } else {
                false
            }
        }
        onDispose { st.backHandler = null }
    }

    fun finish() {
        val firstTime = !FlintPrefs.setupDone(ctx)
        FlintPrefs.setSetupDone(ctx, true)
        FlintPrefs.setSetupStep(ctx, 0)
        // the setup animation picks up the stone where the Done step leaves it, then fades into the library
        if (firstTime && FlintPrefs.animations(ctx)) st.setupAnimation = true
        st.replace(Screen.Library)
        st.setupFinished()
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalBack provides back) {
      Column(Modifier.fillMaxSize()) {
        // held upright the kit's strip beside the camera comes first, as Hearth's setup
        if (upright()) StatusStrip()
        Row(Modifier.weight(1f).fillMaxWidth()) {
            if (!compact) {
                // like Hearth's setup: the pot is there from the start, and the flame under it grows with every step
                val flame by androidx.compose.animation.core.animateFloatAsState(
                    com.swordfish.lemuroid.app.flint.ui.firelight.fireSetupFlame(step, steps.size),
                    androidx.compose.animation.core.tween(if (FlintPrefs.animations(ctx)) 500 else 0),
                    label = "setupFlame",
                )
                // the board "Setup, welcome": a glass card at the left with the logo, its flame growing with each step, and
                // the steps with an ember: lit for the step you are on, a coal for the others
                val f = LocalFire.current
                Box(Modifier.width(setupPanelWidth()).fillMaxHeight().padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = FireSpec.BAR + 12.dp)) {
                    Column(
                        Modifier.fillMaxSize().fireGlass(f, RoundedCornerShape(24.dp)).padding(top = 44.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(30.dp),
                    ) {
                        com.swordfish.lemuroid.app.flint.ui.firelight.FireMark(com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Cauldron, f, SETUP_MARK, flame = flame, label = null)
                        Column(Modifier.width(110.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            steps.forEachIndexed { i, name ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(Modifier.width(10.dp), contentAlignment = Alignment.Center) { FireEmberDot(i == step, f) }
                                    Label(name, size = 14, color = if (i == step) f.text else f.sub, weight = if (i == step) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
            val buttons = remember { androidx.compose.runtime.mutableStateOf<Pair<Any, @Composable () -> Unit>?>(null) }
            Column(Modifier.weight(1f).fillMaxHeight()) {
              androidx.compose.runtime.CompositionLocalProvider(LocalSetupButtons provides buttons) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().clipToBounds().panelScroll()
                        .padding(start = if (compact) 20.dp else 20.dp, end = if (compact) 20.dp else 24.dp, top = if (compact) 20.dp else 40.dp, bottom = 12.dp),
                    verticalArrangement = if (compact) Arrangement.Center else Arrangement.Top,
                ) {
                    if (compact) com.swordfish.lemuroid.app.flint.ui.firelight.FireMark(com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Cauldron, LocalFire.current, 64.dp, flame = com.swordfish.lemuroid.app.flint.ui.firelight.fireSetupFlame(step, steps.size), label = null)
                    androidx.compose.foundation.text.BasicText("Step ${step + 1} of ${steps.size}".uppercase(), style = com.swordfish.lemuroid.app.flint.ui.firelight.fireCaps(p.accent), maxLines = 1)
                    Spacer(Modifier.height(10.dp))
                    when (step) {
                        0 -> Welcome(st) { step = 1 }
                        1 -> Games(st) { step = 2 }
                        // each step by its name, so the Hearth step is there only with Hearth and Artwork always
                        else ->
                            when (steps[step]) {
                                "Hearth" -> HearthStep(st, version, { version++ }) { step++ }
                                "Artwork" -> Artwork(st, version, { version++ }) { step++ }
                                else -> Done(st) { finish() }
                            }
                    }
                }
              }
                // the step's buttons stay above the hint bar, whatever the step holds
                buttons.value?.let { (_, content) ->
                    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = if (compact) 20.dp else 24.dp, top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { content() }
                }
                HintBar(listOf("A" to "Select", "B" to "Back"))
            }
        }
      }
    }
}

@Composable
private fun StepText(
    title: String,
    body: String,
) {
    // titles in the serif
    androidx.compose.foundation.text.BasicText(
        title,
        style = com.swordfish.lemuroid.app.flint.ui.firelight.fireTitle(34.sp, LocalPal.current.text).copy(lineHeight = 37.sp),
        maxLines = 2,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(10.dp))
    SubLabel(body, size = 15, maxLines = 6)
    Spacer(Modifier.height(14.dp))
}

/** Where a step's buttons go: under the step, above the hint bar, never scrolled away. */
private val LocalSetupButtons =
    androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.runtime.MutableState<Pair<Any, @Composable () -> Unit>?>?> { null }

@Composable
private fun Buttons(content: @Composable () -> Unit) {
    val slot = LocalSetupButtons.current
    if (slot == null) {
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { content() }
        return
    }
    val token = remember { Any() }
    androidx.compose.runtime.SideEffect { slot.value = token to content }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { if (slot.value?.first === token) slot.value = null } }
}

@Composable
private fun Welcome(
    st: FlintState,
    next: () -> Unit,
) {
    val ctx = LocalContext.current
    val fr = rememberAutoFocus()
    val folder = remember { FolderActions.hearthFolderExists() }
    val hearth = folder || HearthTheme.answer == HearthTheme.Answer.FOUND
    var layoutVersion by remember { mutableIntStateOf(0) }
    StepText("Welcome to Cauldron", "Plays your games with the look of Hearth. A few short steps, all changeable later in Settings.")
    // the board: the rows in one glass panel, without icons; "Found" as the row's value
    // with Hearth answering: the confirm button can come from Hearth, here where the button layout is chosen (as in
    // Settings, Controls: the switch first, then the two rows, which Hearth then sets)
    val live = HearthTheme.answer == HearthTheme.Answer.FOUND
    StepPanel {
        layoutVersion
        ThemeVersion.value
        if (live) HearthButtonsRow(fr) { layoutVersion++ }
        if (live && hearthSetsButtons(ctx)) {
            val locked: () -> Unit = { st.say("Set by Hearth. Turn off Use Hearth's button layout to choose it here") }
            SetByHearthRow("Confirm button in menus", confirmText(ctx), null, locked)
            SetByHearthRow("Learn the confirm button", null, null, locked)
        } else {
            val swapped = FlintPrefs.nintendoLayout(ctx)
            SegRow("Confirm button in menus", "Which button confirms in Cauldron's menus; the other one goes back", listOf("The bottom button", "The right button"), if (swapped) 1 else 0, focusRequester = if (live) null else fr) {
                chooseConfirm(ctx, it == 1)
                layoutVersion++
            }
            SettingRow("Learn the confirm button", "Press the button you use to confirm") {
                com.swordfish.lemuroid.app.flint.ConfirmLearn.onKey = { code ->
                    chooseConfirm(ctx, code == android.view.KeyEvent.KEYCODE_BUTTON_B)
                    layoutVersion++
                }
            }
        }
        // an older Hearth without the live theme: only that it is here
        if (hearth && !live) SettingRow("Hearth is on this device", "Cauldron uses the same folders, look and covers", "Found") {}
    }
    Buttons {
        // the notification question in Cauldron's own dialog first, then Android's (guide: Permissions); either answer goes on
        HButton({
            if (!FlintPrefs.notificationsAllowed(ctx)) st.dialog = com.swordfish.lemuroid.app.flint.Dlg.Notifications(next) else next()
        }, label = "Next")
    }
}

/** The boards' setup panel: the rows in one glass card, without icons. */
@Composable
private fun StepPanel(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) =
    androidx.compose.runtime.CompositionLocalProvider(LocalDenseRows provides true) {
        // the board's rows: three fit above the step's buttons
        Column(Modifier.fillMaxWidth().fireGlass(LocalFire.current, RoundedCornerShape(FireSpec.CARD_RADIUS)).padding(6.dp), verticalArrangement = Arrangement.spacedBy(0.dp), content = content)
    }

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
        Label(text, size = 15, color = p.sub, maxLines = 1)
    }
}

@Composable
private fun Games(
    st: FlintState,
    next: () -> Unit,
) {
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
    val hearthChosen = current?.trim('/')?.equals("Hearth/Roms", ignoreCase = true) == true
    StepText("Where are your games?", "Cauldron asks for access once you pick, then uses the same layout as Hearth: Hearth/roms with one folder per system.")
    StepPanel {
        if (hearthChosen) {
            SettingRow("Hearth's folders chosen", current + ". Press to change", focusRequester = fr, trailing = { EmberValue("Chosen", true) }) {
                FolderActions.useHearthFolders(st) { took() }
            }
        } else {
            SettingRow(
                "Use Hearth's folders",
                "Opens the folder picker at Hearth. Tap Use this folder, then Allow: the games come from its Roms folder",
                focusRequester = fr,
                trailing = { if (found) EmberValue("Found", true) },
            ) {
                FolderActions.useHearthFolders(st) { took() }
            }
        }
        // what is already there isn't offered again: with Hearth's folders on the device, nothing needs creating
        if (!found && !hearthChosen) {
            SettingRow("Create the Hearth folder structure", "Makes Hearth/roms with a folder per system, as Hearth's setup does") {
                FolderActions.createHearthFolders(st) { took() }
            }
        }
        if (current != null && !hearthChosen) {
            SettingRow("Folder chosen", current + ". Press to change", trailing = { EmberValue("Chosen", true) }) {
                FolderActions.chooseFolder(st) { took() }
            }
        } else {
            SettingRow("Pick another folder", "Cauldron looks inside every folder below it") {
                FolderActions.chooseFolder(st) { took() }
            }
        }
    }
    if (current != null) {
        Buttons { HButton(next, label = "Next", focusRequester = nextFr) }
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
        "Covers, backgrounds and details come from these sources. A free key makes them much better; you can add them later in Settings, Artwork.",
    )
    // the three keys, as the board. Hearth's keys come over by themselves when Hearth shares them and Cauldron has none of
    // its own yet ("From Hearth" under them); connecting Hearth's folder also brings them from Hearth's backup
    val fromHearth = remember { mutableStateOf(emptySet<String>()) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val shared = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.swordfish.lemuroid.app.flint.HearthLink.read(ctx) } ?: return@LaunchedEffect
        val missing = Scrapers.all.filter { it.needsKey() && FlintPrefs.key(ctx, it.name).isBlank() && !shared[it.name].isNullOrBlank() }.map { it.name }
        if (missing.isEmpty()) return@LaunchedEffect
        st.takeOverKeys(shared.filterKeys { it in missing || it == "order" })
        fromHearth.value = missing.toSet()
        st.say("Took over " + missing.size + " key" + (if (missing.size == 1) "" else "s") + " from Hearth")
        changed()
    }
    StepPanel {
        KeyRows(st, version, changed, fr, fromHearth.value)
    }
    Buttons {
        HButton(next, label = "Next")
        HButton(next, label = "Set up later")
    }
}

/** One row for each source that needs a key. [version] is read so a row shows its key as set right after it is entered. */
@Composable
private fun KeyRows(
    st: FlintState,
    version: Int,
    changed: () -> Unit,
    first: FocusRequester? = null,
    fromHearth: Set<String> = emptySet(),
) {
    val ctx = LocalContext.current
    // the board's three; ScreenScraper's four-part login stays in Settings, Artwork
    val order = listOf("SteamGridDB", "TheGamesDB", "IGDB")
    Scrapers.all.filter { it.needsKey() && it.name in order }.sortedBy { order.indexOf(it.name) }.forEachIndexed { i, s ->
        val set = version >= 0 && FlintPrefs.key(ctx, s.name).isNotBlank()
        SettingRow(
            s.name + " key",
            (if (s.name in fromHearth && set) "From Hearth · " else "") +
                when (s.name) {
                    "SteamGridDB" -> "Covers in 2:3, backgrounds, logos and wide capsules"
                    "TheGamesDB" -> "Descriptions and details"
                    "IGDB" -> "Covers and details"
                    else -> "Covers and details"
                },
            focusRequester = if (i == 0) first else null,
            trailing = { EmberValue(if (set) "Set" else "Not set", set) },
        ) {
            st.dialog =
                Dlg.Text(s.name + " key", FlintPrefs.key(ctx, s.name)) {
                    st.saveKey(s.name, it)
                    changed()
                }
        }
    }
}

@Composable
private fun HearthStep(
    st: FlintState,
    version: Int,
    changed: () -> Unit,
    next: () -> Unit,
) {
    val ctx = LocalContext.current
    // older versions of Hearth have no live theme: then only the folder is offered
    val live = HearthTheme.answer == HearthTheme.Answer.FOUND
    val fr = rememberAutoFocus(live)
    val connected = version >= 0 && FlintPrefs.suiteFolder(ctx) != null
    StepText(
        "Hearth is on this device",
        (if (live) "Cauldron can look and feel the same. " else "") + "Connecting Hearth's folder is optional: it shares favorites, hidden games and artwork keys.",
    )
    StepPanel {
        if (live) {
            MatchHearthRow(fr, changed)
            // Hearth's button layout is chosen on the first step, where the button layout is
        }
        SettingRow(
            "Connect Hearth's folder",
            "Favorites, hidden games, artwork keys and save backups",
            focusRequester = if (live) null else fr,
            trailing = { EmberValue(if (connected) "Connected" else "Not connected", connected) },
        ) {
            st.connectHearth {
                st.importHearthBackupFromFolder()
                changed()
            }
        }
    }
    Buttons { HButton(next, label = "Next") }
}

@Composable
private fun Done(
    st: FlintState,
    finish: () -> Unit,
) {
    val fr = rememberAutoFocus()
    StepText("All set", "Covers keep loading in the background. You can start playing now.")
    // the board "Setup, done": one button, with the focus
    Buttons { HButton(finish, label = "Start playing", focusRequester = fr) }
}
