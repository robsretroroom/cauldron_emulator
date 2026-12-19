package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.swordfish.lemuroid.app.shared.GameInteractor
import com.swordfish.lemuroid.lib.bios.BiosManager
import com.swordfish.lemuroid.lib.core.CoreUpdater
import com.swordfish.lemuroid.lib.core.CoresSelection
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.storage.DirectoriesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed class Screen {
    data object Library : Screen()

    data object Search : Screen()

    data class Settings(val tab: Int = 0) : Screen()

    data object Cores : Screen()

    data object Setup : Screen()
}

sealed class Dlg {
    data class Options(val game: Game) : Dlg()

    data class Covers(val game: Game) : Dlg()

    data class Text(val title: String, val value: String, val hint: String? = null, val onDone: (String) -> Unit) : Dlg()

    data class Pick(val title: String, val options: List<String>, val index: Int, val onPick: (Int) -> Unit) : Dlg()

    data class Confirm(val title: String, val body: String, val action: String, val danger: Boolean = false, val onYes: () -> Unit) : Dlg()

    data class Info(val title: String, val body: String) : Dlg()
}

/** Everything the Flint screens share: where you are, the open dialog, messages and background jobs. */
class FlintState(
    val context: Context,
    val db: RetrogradeDatabase,
    val games: GameInteractor,
    val coresSelection: CoresSelection,
    val coreUpdater: CoreUpdater,
    val biosManager: BiosManager,
    val directories: DirectoriesManager,
    val inputDevices: com.swordfish.lemuroid.app.shared.input.InputDeviceManager,
) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val stack = mutableStateListOf<Screen>(if (FlintPrefs.setupDone(context)) Screen.Library else Screen.Setup)
    val current: Screen get() = stack.last()

    var dialog by mutableStateOf<Dlg?>(null)
    var toast by mutableStateOf<String?>(null)

    /** A background job's progress line, shown in the header. Null when nothing runs. */
    var activity by mutableStateOf<String?>(null)

    /** Bumped when Flint's own data (covers, details) changed, so lists draw again. */
    var detailsVersion by mutableStateOf(0)

    /** Set by the activity: opens Android's folder picker, starting at [initial] when given. */
    var pickFolder: (initial: Uri?, cb: (Uri) -> Unit) -> Unit = { _, _ -> }

    /** Set by the activity: opens Android's file picker for one document. */
    var pickDocument: (cb: (Uri) -> Unit) -> Unit = { _ -> }

    /** Takes over the scraper keys and order from a Hearth backup the person picks. */
    fun importHearthBackup(then: () -> Unit = {}) {
        pickDocument { uri ->
            val shared = HearthLink.readBackup(context, uri)
            when {
                shared == null -> say("That file is not a Hearth backup")
                shared.keys.none { it in Scrapers.all.map { s -> s.name } } ->
                    dialog =
                        Dlg.Info(
                            "No keys in this backup",
                            "Hearth only saves the API keys in a backup when Include API keys is on. In Hearth, turn on Include API keys in the Back up section of Settings, tap Back up now, then pick that new file here.",
                        )
                else -> {
                    val n = HearthLink.importInto(context, shared)
                    say("Took over $n key" + (if (n == 1) "" else "s") + " from Hearth")
                }
            }
            then()
        }
    }

    /** Set by the activity: opens Android's picture picker. */
    var pickImage: (cb: (Uri) -> Unit) -> Unit = { _ -> }

    fun open(s: Screen) {
        stack.add(s)
    }

    fun replace(s: Screen) {
        stack.clear()
        stack.add(s)
    }

    fun canGoBack() = stack.size > 1

    /** A screen can take the back button first (the setup goes back one step). Returns true when it handled it. */
    var backHandler: (() -> Boolean)? = null

    /** Returns false when there is nowhere to go back to (the activity then closes). */
    fun back(): Boolean {
        if (dialog != null) {
            dialog = null
            return true
        }
        if (backHandler?.invoke() == true) return true
        if (stack.size > 1) {
            stack.removeAt(stack.size - 1)
            return true
        }
        return false
    }

    private var toastJob: Job? = null

    fun say(text: String) {
        toast = text
        toastJob?.cancel()
        toastJob =
            scope.launch {
                delay(2600)
                toast = null
            }
    }

    private var scrapeJob: Job? = null

    fun scraping() = scrapeJob?.isActive == true

    /** Scrapes covers and details for [list] (all games when null) in the background. */
    fun scrape(
        list: List<Game>? = null,
        replace: Boolean = FlintPrefs.replaceExisting(context),
        quiet: Boolean = false,
    ) {
        if (scraping()) return
        if (Meta.usableScrapers(context).isEmpty()) {
            if (!quiet) say("Add a scraper key under Settings, Artwork & details first")
            return
        }
        scrapeJob =
            scope.launch {
                val games = list ?: db.gameDao().flintAll()
                val n =
                    Meta.scrapeAll(context, db, games, replace) { i, total ->
                        activity = "Artwork $i of $total"
                    }
                activity = null
                detailsVersion++
                if (!quiet || n > 0) say(if (n == 0) "Nothing new found" else "Updated $n game" + if (n == 1) "" else "s")
            }
    }

    fun stopScrape() {
        scrapeJob?.cancel()
        activity = null
    }
}
