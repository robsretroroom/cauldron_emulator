package com.swordfish.lemuroid.app.flint.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.core.content.ContextCompat
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.HearthLink
import com.swordfish.lemuroid.app.flint.HearthTheme
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.flint.Scrapers

private val steps = listOf("Welcome", "Games", "Hearth", "Done")

/** The steps as the side card names them. */
private val stepNames = listOf("Welcome", "Games", "Controls", "Done")

@Composable
fun SetupScreen(st: FlintState) {
    val ctx = LocalContext.current
    val p = LocalPal.current
    val compact = LocalCompact.current
    var step by remember { mutableIntStateOf(FlintPrefs.setupStep(ctx).coerceIn(0, steps.size - 1)) }
    androidx.compose.runtime.LaunchedEffect(step) { FlintPrefs.setSetupStep(ctx, step) }
    var version by remember { mutableIntStateOf(0) }
    // the third step is about Hearth when it is on this device; without Hearth it sets up covers instead. Hearth is asked
    // directly: right after installing both, its folder may not exist yet
    androidx.compose.runtime.LaunchedEffect(Unit) { HearthTheme.refresh(ctx) }
    val folderHere = remember { FolderActions.hearthFolderExists() || FlintPrefs.hearthFolder(ctx) != null }
    val hearthHere = folderHere || HearthTheme.answer == HearthTheme.Answer.FOUND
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
        Row(Modifier.fillMaxSize()) {
            if (!compact) {
                // like Hearth's setup: the pot is there from the start, and the flame under it grows with every step
                val flame by androidx.compose.animation.core.animateFloatAsState(
                    0.32f + 0.68f * step / (steps.size - 1),
                    androidx.compose.animation.core.tween(if (FlintPrefs.animations(ctx)) 500 else 0),
                    label = "setupFlame",
                )
                // the board "Setup, welcome": a glass card at the left with the logo, its flame growing with each step, and
                // the steps with an ember: lit for the step you are on, a coal for the others
                val f = LocalFire.current
                Box(Modifier.width(setupPanelWidth()).fillMaxHeight().padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = FireSpec.BAR + 12.dp)) {
                    Column(
                        Modifier.fillMaxSize().fireGlass(f, RoundedCornerShape(FireSpec.CARD_RADIUS)).padding(top = 44.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(30.dp),
                    ) {
                        com.swordfish.lemuroid.app.flint.ui.firelight.FireMark(com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Cauldron, f, SETUP_MARK, flame = flame, label = null)
                        Column(Modifier.width(110.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            stepNames.forEachIndexed { i, name ->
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
                    Modifier.weight(1f).fillMaxWidth().clipToBounds().fireBarFade().verticalScroll(rememberScrollState())
                        .padding(start = if (compact) 20.dp else 20.dp, end = if (compact) 20.dp else 24.dp, top = if (compact) 20.dp else 40.dp, bottom = 12.dp),
                    verticalArrangement = if (compact) Arrangement.Center else Arrangement.Top,
                ) {
                    if (compact) com.swordfish.lemuroid.app.flint.ui.firelight.FireMark(com.swordfish.lemuroid.app.flint.ui.firelight.FireApp.Cauldron, LocalFire.current, 64.dp, flame = 0.32f + 0.68f * step / (steps.size - 1), label = null)
                    androidx.compose.foundation.text.BasicText("Step ${step + 1} of ${steps.size}".uppercase(), style = com.swordfish.lemuroid.app.flint.ui.firelight.fireCaps(p.accent), maxLines = 1)
                    Spacer(Modifier.height(10.dp))
                    when (step) {
                        0 -> Welcome { step = 1 }
                        1 -> Games(st) { step = 2 }
                        2 -> if (hearthHere) HearthStep(st, version, { version++ }) { step = 3 } else Artwork(st, version, { version++ }) { step = 3 }
                        else -> Done(st) { finish() }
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
private fun Welcome(next: () -> Unit) {
    val ctx = LocalContext.current
    fun granted() =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { next() }
    val fr = rememberAutoFocus()
    val folder = remember { FolderActions.hearthFolderExists() }
    val hearth = folder || HearthTheme.answer == HearthTheme.Answer.FOUND
    var layoutVersion by remember { mutableIntStateOf(0) }
    StepText("Welcome to Cauldron", "Plays your games with the look of Hearth. Three short steps, all changeable later in Settings.")
    // the board: the rows in one glass panel, without icons; "Found" as the row's value
    Column(Modifier.fillMaxWidth().fireGlass(LocalFire.current, RoundedCornerShape(FireSpec.CARD_RADIUS)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        layoutVersion
        val swapped = FlintPrefs.nintendoLayout(ctx)
        SegRow("Button layout", confirmText(ctx), listOf("Standard", "Swapped"), if (swapped) 1 else 0, focusRequester = fr) {
            chooseConfirm(ctx, it == 1)
            layoutVersion++
        }
        SettingRow("Learn the confirm button", "Press the button you use to confirm") {
            com.swordfish.lemuroid.app.flint.ConfirmLearn.onKey = { code ->
                chooseConfirm(ctx, code == android.view.KeyEvent.KEYCODE_BUTTON_B)
                layoutVersion++
            }
        }
        if (hearth) SettingRow("Hearth is on this device", "Cauldron uses the same folders, look and covers", "Found") {}
    }
    Buttons {
        HButton({
            if (!granted() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else next()
        }, label = "Start")
    }
}

@Composable
private fun Games(
    st: FlintState,
    next: () -> Unit,
) {
    val fr = rememberAutoFocus()
    val found = remember { FolderActions.hearthFolderExists() }
    var current by remember { mutableStateOf(FolderActions.currentFolder(st)) }
    StepText("Where are your games?", "Cauldron asks for access once you pick, then uses the same layout as Hearth: Hearth/roms with one folder per system.")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingRow(
            "Use Hearth's folders",
            "Opens the folder picker at Hearth/roms. Tap Use this folder, then Allow.",
            icon = FlintIcons.folder,
            focusRequester = fr,
            trailing = { if (found) Pill("Found", true) },
        ) {
            FolderActions.useHearthFolders(st) {
                current = FolderActions.currentFolder(st)
                next()
            }
        }
        SettingRow("Create the Hearth folder structure", "Makes Hearth/roms with a folder per system, exactly like Hearth's setup does", icon = FlintIcons.newFolder) {
            FolderActions.createHearthFolders(st) {
                current = FolderActions.currentFolder(st)
                next()
            }
        }
        SettingRow("Pick another folder", "Cauldron looks inside every folder below it", icon = FlintIcons.folder) {
            FolderActions.chooseFolder(st) {
                current = FolderActions.currentFolder(st)
                next()
            }
        }
    }
    if (current != null) {
        Buttons { HButton(next, label = "Continue with $current", kind = BtnKind.Primary) }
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
    val shared = remember { HearthLink.read(ctx) }
    StepText(
        "Artwork and details",
        "Cauldron gets covers in 2:3 and game details from the same sources as Hearth, in the same fallback order. Without keys it uses libretro's free covers.",
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (shared != null) {
            SettingRow("Use Hearth's keys and order", "Found in Hearth's settings", focusRequester = fr, trailing = { Pill("Found", true) }) {
                val n = st.takeOverKeys(shared)
                st.say("Took over $n key" + (if (n == 1) "" else "s") + " from Hearth")
                changed()
            }
        }
        SettingRow(
            "Take over Hearth's keys",
            "Pick a Hearth backup from Documents/Hearth. It needs Include API keys on in Hearth's backup settings.",
            icon = FlintIcons.key,
            focusRequester = if (shared == null) fr else null,
        ) { st.importHearthBackup { changed() } }
        KeyRows(st, version, changed)
    }
    Buttons {
        HButton(next, label = "Continue", kind = BtnKind.Primary)
        HButton(next, label = "Set up later")
    }
}

/** One row for each source that needs a key. [version] is read so a row shows its key as set right after it is entered. */
@Composable
private fun KeyRows(
    st: FlintState,
    version: Int,
    changed: () -> Unit,
) {
    val ctx = LocalContext.current
    Scrapers.all.filter { it.needsKey() }.forEachIndexed { i, s ->
        val set = version >= 0 && FlintPrefs.key(ctx, s.name).isNotBlank()
        SettingRow(
            s.name + " key",
            when (s.name) {
                "SteamGridDB" -> "Covers in 2:3, best first"
                "TheGamesDB" -> "Descriptions and details"
                "IGDB" -> "clientId:clientSecret of a free Twitch app"
                else -> "devid|devpassword|user|password"
            },
            focusRequester = null,
            trailing = { Pill(if (set) "Set" else "Not set", set) },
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
    val connected = version >= 0 && FlintPrefs.hearthFolder(ctx) != null
    StepText(
        "Hearth is on this device",
        (if (live) "Cauldron can look and feel the same. " else "") + "Connecting Hearth's folder is optional: it shares favorites, hidden games and artwork keys.",
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (live) {
            MatchHearthRow(fr, changed)
            HearthButtonsRow(changed = changed)
        }
        SettingRow(
            if (connected) "Hearth's folder is connected" else "Connect Hearth's folder",
            "Favorites, hidden games, artwork keys. Android asks once to open Documents/Hearth",
            icon = FlintIcons.hearth,
            focusRequester = if (live) null else fr,
            trailing = { if (connected) Pill("Done", true) },
        ) {
            st.connectHearth {
                st.importHearthBackupFromFolder()
                changed()
            }
        }
        if (!connected) {
            SectionTitle("Or enter artwork keys here")
            KeyRows(st, version, changed)
        }
    }
    Buttons { HButton(next, label = "Continue", kind = BtnKind.Primary) }
}

@Composable
private fun Done(
    st: FlintState,
    finish: () -> Unit,
) {
    val ctx = LocalContext.current
    val p = LocalPal.current
    val fr = rememberAutoFocus()
    val counts by remember { st.db.gameDao().selectSystemsWithCount() }.collectAsState(initial = emptyList())
    val keys = Scrapers.all.count { it.needsKey() && FlintPrefs.key(ctx, it.name).isNotBlank() }
    val games = counts.sumOf { it.count }
    val systems = counts.count { it.count > 0 }
    StepText("All set", "Covers keep loading in the background. You can start playing now.")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(
            games.toString() to "games in $systems systems",
            (if (keys == 0) "Libretro" else "$keys") to (if (keys == 0) "covers, no keys" else "scraper keys"),
            (FolderActions.currentFolder(st) ?: "Later") to "game folder",
        ).forEach { (n, l) ->
            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(p.surface).padding(horizontal = 16.dp, vertical = 12.dp)) {
                Label(n, size = 22, color = p.accent, weight = FontWeight.Bold)
                SubLabel(l, size = 13, maxLines = 1)
            }
        }
    }
    SubLabel("Each system's core downloads the first time you start one of its games.", Modifier.padding(top = 10.dp), 13, 2)
    Buttons { HButton(finish, label = "Open the library", kind = BtnKind.Primary, focusRequester = fr) }
}
