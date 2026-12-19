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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.HearthLink
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.flint.Scrapers

private val steps = listOf("Welcome", "Games", "Artwork", "Done")

@Composable
fun SetupScreen(st: FlintState) {
    val ctx = LocalContext.current
    val p = LocalPal.current
    val compact = LocalCompact.current
    var step by remember { mutableIntStateOf(FlintPrefs.setupStep(ctx).coerceIn(0, steps.size - 1)) }
    androidx.compose.runtime.LaunchedEffect(step) { FlintPrefs.setSetupStep(ctx, step) }
    var version by remember { mutableIntStateOf(0) }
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
        if (FlintPrefs.autoScrape(ctx)) st.scrape(quiet = true)
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalBack provides back) {
        Row(Modifier.fillMaxSize()) {
            if (!compact) {
                // like Hearth's setup: the stone is whole from the start, and its spark grows with every step
                val spark by androidx.compose.animation.core.animateFloatAsState(
                    0.32f + 0.68f * step / (steps.size - 1),
                    androidx.compose.animation.core.tween(if (FlintPrefs.animations(ctx)) 500 else 0),
                    label = "setupSpark",
                )
                Column(
                    Modifier.width(320.dp).fillMaxHeight()
                        .background(Brush.radialGradient(listOf(p.accent.copy(alpha = 0.10f + 0.05f * step), Color.Transparent))),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    FlintMark(150.dp, spark = spark)
                    Spacer(Modifier.height(18.dp))
                    Column(Modifier.padding(start = 40.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        steps.forEachIndexed { i, s ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(if (i <= step) p.accent else p.line))
                                Spacer(Modifier.width(10.dp))
                                Label(s, size = 14, color = if (i == step) p.text else p.sub, weight = if (i == step) FontWeight.SemiBold else FontWeight.Normal)
                            }
                        }
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = if (compact) 20.dp else 12.dp, end = if (compact) 20.dp else 44.dp, top = 24.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (compact) FlintMark(64.dp)
                    Label("STEP ${step + 1} OF ${steps.size}", size = 12, color = p.accent, weight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    when (step) {
                        0 -> Welcome { step = 1 }
                        1 -> Games(st) { step = 2 }
                        2 -> Artwork(st, version, { version++ }) { step = 3 }
                        else -> Done(st) { finish() }
                    }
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
    Label(title, size = 30, weight = FontWeight.SemiBold, maxLines = 2)
    Spacer(Modifier.height(8.dp))
    SubLabel(body, size = 15, maxLines = 6)
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun Buttons(content: @Composable () -> Unit) {
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { content() }
}

@Composable
private fun Welcome(next: () -> Unit) {
    val ctx = LocalContext.current
    fun granted() =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { next() }
    val fr = rememberAutoFocus()
    val hearth = remember { FolderActions.hearthFolderExists() }
    StepText("Flint plays your games", "The emulator for Hearth, in the same look. It also works on its own, with its own library.")
    if (hearth) SettingRow("Hearth is installed", "Flint uses the same folders, covers and scraper keys", trailing = { Pill("Found", true) }) {}
    SubLabel("About two minutes. Nothing is downloaded until you start a game. Android asks once to allow notifications: a running game shows one.", Modifier.padding(top = 10.dp), 13, 3)
    Buttons {
        HButton({
            if (!granted() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else next()
        }, label = "Start", kind = BtnKind.Primary, focusRequester = fr)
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
    StepText("Where are your games?", "Flint asks for access once you pick, then uses the same layout as Hearth: Hearth/roms with one folder per system.")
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
        SettingRow("Choose another folder", "Pick any folder. Flint looks for one subfolder per system", icon = FlintIcons.folder) {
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
        "Flint gets covers in 2:3 and game details from the same sources as Hearth, in the same fallback order. Without keys it uses libretro's free covers.",
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (shared != null) {
            SettingRow("Use Hearth's keys and order", "Found in Hearth's settings", focusRequester = fr, trailing = { Pill("Found", true) }) {
                val n = HearthLink.importInto(ctx, shared)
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
        // version is read so the rows show a key as set right after it is entered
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
                        FlintPrefs.setKey(ctx, s.name, it)
                        changed()
                    }
            }
        }
    }
    Buttons {
        HButton(next, label = "Continue", kind = BtnKind.Primary)
        HButton(next, label = "Set up later")
    }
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
    StepText("Ready to play", "Hearth can now start your games in Flint.")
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
