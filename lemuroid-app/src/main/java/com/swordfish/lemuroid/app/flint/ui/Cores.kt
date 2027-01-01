package com.swordfish.lemuroid.app.flint.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.sp
import com.swordfish.lemuroid.app.flint.ui.firelight.FireType
import com.swordfish.lemuroid.app.flint.ui.firelight.fireListFade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.app.flint.CoreSpeed
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.Pad
import com.swordfish.lemuroid.lib.bios.BiosManager.BiosInfo
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private fun coreFile(
    st: FlintState,
    core: CoreID,
): File? =
    // the app's own folder of libraries can be missing (the picture tests have none): then only the downloaded cores
    sequenceOf(st.context.applicationInfo.nativeLibraryDir?.let { File(it) }, st.directories.getCoresDirectory()).filterNotNull()
        .flatMap { it.walkBottomUp() }
        .firstOrNull { it.name == core.libretroFileName }

@Composable
fun CoresScreen(st: FlintState) {
    val first = rememberAutoFocus()
    Frame("Cores and BIOS", listOf("A" to "Download", "X" to "Change core", "B" to "Back")) {
        val at = androidx.compose.foundation.lazy.rememberLazyListState()
        LazyColumn(
            Modifier.fillMaxSize().fireListFade(at),
            at,
            contentPadding = PaddingValues(horizontal = sidePad(), vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { CoresList(st, first) }
        }
    }
}

/**
 * One row per system (its core, ready or not), then the BIOS files. X changes the core of the focused system; on a page of one
 * system it is always that system's.
 */
@Composable
fun CoresList(
    st: FlintState,
    first: androidx.compose.ui.focus.FocusRequester?,
    /** Only these systems (database ids) and their BIOS files: a system's own page. Null: every system. */
    only: Set<String>? = null,
    /** Told whether the focus (or the last tap) is on a system with a choice of cores: only there X Change core is in the bar. */
    onCoreRow: (Boolean) -> Unit = {},
) {
    val ctx = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf<CoreID?>(null) }
    // how far the core that downloads is, 0 to 1; null until its size is known
    var progress by remember { mutableStateOf<Float?>(null) }
    val counts by remember { st.db.gameDao().selectSystemsWithCount() }.collectAsState(initial = emptyList(), context = kotlinx.coroutines.Dispatchers.Main.immediate)
    val withGames = counts.filter { it.count > 0 }.map { it.systemId }.toSet()
    val systems = remember(withGames, only) { GameSystem.all().filter { only == null || it.id.dbname in only }.sortedBy { if (it.id.dbname in withGames) 0 else 1 } }
    var selected by remember { mutableStateOf<Map<String, CoreID>>(emptyMap()) }
    var installed by remember { mutableStateOf<Set<CoreID>>(emptySet()) }
    var bios by remember { mutableStateOf<BiosInfo?>(null) }

    LaunchedEffect(version) {
        // what was read is shown from the main thread, also in the tests, whose own way would go on where it was read
        withContext(Dispatchers.Main.immediate) {
            selected =
                withContext(Dispatchers.IO) {
                    GameSystem.all().associate { it.id.dbname to st.coresSelection.getCoreConfigForSystem(it).coreID }
                }
            installed = withContext(Dispatchers.IO) { CoreID.values().filter { coreFile(st, it) != null }.toSet() }
            bios = st.biosManager.getBiosInfoAsync()
        }
    }

    fun download(
        core: CoreID,
        fresh: Boolean,
    ) {
        if (busy != null) return
        busy = core
        progress = null
        st.scope.launch {
            val r =
                runCatching {
                    withContext(Dispatchers.IO) {
                        if (fresh) coreFile(st, core)?.takeIf { it.canWrite() }?.delete()
                        st.coreUpdater.downloadCores(ctx, listOf(core)) { share -> st.scope.launch { if (busy == core) progress = share } }
                    }
                }
            busy = null
            version++
            r.exceptionOrNull()?.let { st.logged("Core " + core.coreDisplayName, it) }
            st.say(core.coreDisplayName + if (r.isSuccess) " is ready" else " did not download. Does the internet work?", ok = r.isSuccess)
        }
    }

    fun changeCore(system: GameSystem) {
        val cores = system.systemCoreConfigs.map { it.coreID }
        // nothing to choose: X has no hint there either
        if (cores.size < 2) return
        val cur = cores.indexOf(selected[system.id.dbname]).coerceAtLeast(0)
        val fastest = CoreSpeed.fastest(system)
        st.dialog =
            Dlg.Pick(
                "Core for " + ctx.getString(system.titleResId),
                cores.map { it.coreDisplayName },
                cur,
                subs = cores.map { CoreSpeed.note(it) },
                tags = cores.map { listOfNotNull("Fastest".takeIf { _ -> it == fastest }, "New".takeIf { _ -> it in CoreSpeed.new }) },
            ) { i ->
                st.scope.launch {
                    st.coresSelection.updateCoreConfigForSystem(system, cores[i])
                    version++
                    if (cores[i] !in installed) download(cores[i], false)
                }
            }
    }

    // the row that has the focus, or that a finger tapped last; none on a BIOS file or any other row
    val rows = remember { mutableMapOf<String, androidx.compose.ui.focus.FocusRequester>() }
    fun rowOf(s: GameSystem) = if (first != null && s == systems.first()) first else rows.getOrPut(s.id.dbname) { androidx.compose.ui.focus.FocusRequester() }
    val at = LastFocus.focused
    val onSystem = systems.firstOrNull { rowOf(it) === at }
    androidx.compose.runtime.SideEffect { onCoreRow((onSystem?.systemCoreConfigs?.size ?: 0) > 1) }

    PadEffect(enabled = st.dialog == null) {
        // X only where its hint is: on a system with a choice of cores, or anywhere on the page of just that system. Not
        // before it is known which core each system uses, so the pick list marks the right one
        if (it == Pad.X && selected.isNotEmpty()) (onSystem ?: systems.singleOrNull()?.takeIf { only != null })?.let { s -> changeCore(s) }
    }

    androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val controller = LocalController.current
        // by touch there is no X: holding a system does the same
        val how = if (controller) keyShown("X") + " picks another" else "hold a system to pick another"
        if (only == null) {
            SubLabel("One core per system, used by all of its games unless a game has its own under Game settings. Cores download by themselves the first time you start a game. Each system names its fastest core; $how.", size = FireType.SMALL, maxLines = 3)
        } else {
            GroupTitle("Core")
            SubLabel(
                if (systems.any { it.systemCoreConfigs.size > 1 }) {
                    "Used by all of this system's games unless a game has its own under Game settings. " + how.replaceFirstChar { it.uppercase() } + "."
                } else {
                    "Used by all of this system's games. There is no other core to choose."
                },
                Modifier.padding(horizontal = 14.dp),
                size = FireType.SMALL,
                maxLines = 2,
            )
        }
        val p = LocalPal.current
        val found = remember(bios) { bios?.detected?.map { it.libretroFileName }?.toSet() }
        systems.forEach { system ->
            val core = selected[system.id.dbname] ?: system.systemCoreConfigs.first().coreID
            val config = system.systemCoreConfigs.firstOrNull { it.coreID == core } ?: system.systemCoreConfigs.first()
            val ready = core in installed
            val others = system.systemCoreConfigs.size - 1
            val fastest = CoreSpeed.fastest(system)
            val noBios = found != null && CoreSpeed.biosMissing(config, found)
            val sub =
                core.coreDisplayName +
                    (if (others > 0) " · $others more to choose from" else "") +
                    (if (system.id.dbname in withGames) "" else " · no games yet")
            SettingRow(
                stringResource(system.titleResId),
                sub,
                // beside the panel, which has the rest, only the core: two signs may stand at the right
                line = core.coreDisplayName,
                focusRequester = rowOf(system),
                onLongClick = if (others > 0) ({ if (selected.isNotEmpty()) changeCore(system) }) else null,
                // without a size from the server the bar's light moves, and there is no number
                download = if (busy == core) RowDownload(progress, core.coreDisplayName, "Downloading") else null,
                below = {
                    // the fastest core: a lit ember when it is the one in use, a coal with the way to switch when not (the guide's Embers)
                    val inUse = core == fastest
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        com.swordfish.lemuroid.app.flint.ui.firelight.FireEmberDot(inUse, com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current)
                        Spacer(Modifier.width(8.dp))
                        Label(
                            if (inUse) "Fastest core, in use" else "Fastest: " + fastest.coreDisplayName + if (controller) " · " + keyShown("X") + " to switch" else "",
                            size = FireType.SMALL,
                            color = LocalPal.current.sub,
                            weight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                },
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (noBios) Pill("BIOS missing", false)
                        when {
                            ready -> Pill("Ready", true)
                            else -> Pill("Download", false)
                        }
                    }
                },
            ) {
                if (ready) {
                    st.dialog =
                        Dlg.Confirm(
                            core.coreDisplayName,
                            if (core.buildbotName != null) "Download the newest build of this core again?" else "Download this core again?",
                            "Download",
                        ) { download(core, true) }
                } else {
                    download(core, false)
                }
            }
        }
        GroupTitle("BIOS files")
        SubLabel(
            "Some systems need BIOS files. Copy them into the bios folder of your games folder (Hearth/Roms/bios) and look for new games: Cauldron finds and keeps the ones it knows.",
            Modifier.padding(horizontal = 14.dp),
            size = FireType.SMALL,
            maxLines = 3,
        )
        val b = bios
        if (b != null) {
            val files = (b.detected + b.notDetected).filter { only == null || it.systemID.dbname in only }
            if (only != null && files.isEmpty()) SubLabel("This system needs none.", Modifier.padding(horizontal = 14.dp), size = FireType.SMALL)
            files.forEachIndexed { i, f ->
                val ok = f in b.detected
                val own = remember { androidx.compose.ui.focus.FocusRequester() }
                if (i == 0) TakesRowFocus("BIOS files", own)
                // (a file's name is one long word, which the panel's title would break: there its description stands on top)
                SettingRow(f.displayName(), f.description + " · " + f.systemID.dbname.uppercase(), panelTitle = f.description, more = f.displayName() + " · " + f.systemID.dbname.uppercase(), focusRequester = own, modifier = Modifier.onlyRead(), icon = null, sound = null, trailing = { Pill(if (ok) "Found" else "Missing", ok) }) {}
            }
        }
    }
}
