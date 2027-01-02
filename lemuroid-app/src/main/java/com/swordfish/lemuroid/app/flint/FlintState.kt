package com.swordfish.lemuroid.app.flint

import com.swordfish.lemuroid.app.flint.ui.firelight.FireUpdateAnswer
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed class Screen {
    data object Library : Screen()

    data object Search : Screen()

    data class Settings(val tab: Int = -1) : Screen()

    data object Cores : Screen()

    /** One system's own page, as Hearth's Platform settings: its cover shape, its core and its BIOS files. [meta] is its tab. */
    data class SystemPage(val meta: String) : Screen()

    data object Setup : Screen()

    /** Settings, System, Licences: the list and the text side by side. */
    data object Licences : Screen()

    /** Showcase's page of one game: hero, logo, Continue, details. */
    data class GamePage(val gameId: Int) : Screen()
}

sealed class Dlg {
    /** X on a game, or holding it: everything about it. [at] is the row that gets the focus, null for the first. */
    data class Options(val game: Game, val at: String? = null) : Dlg()

    /** The two small windows of a game's menu. B goes back to the menu, on the row they were opened from. */
    data class HowItPlays(val game: Game, val at: String? = null) : Dlg()

    data class ArtworkAndName(val game: Game, val at: String? = null) : Dlg()

    data class Covers(val game: Game) : Dlg()

    /** "Accounts and keys": a row for each part of each key. [at] is the one that gets the focus, by its name. */
    data class Keys(val at: String? = null) : Dlg()

    /** How the games are shown: Grid, List or Showcase. */
    data object View : Dlg()

    /** One text. [key]: an API key or login, which a pasted one replaces as a whole. */
    /** [key]: a part of an artwork source's key. Paste replaces the old one as a whole. [secret]: it shows as dots, as in Hearth. */
    data class Text(val title: String, val value: String, val hint: String? = null, val key: Boolean = false, val secret: Boolean = key, val onDone: (String) -> Unit) : Dlg() {
        /** What the field shows of [typed]. */
        fun seen(typed: String) = if (secret) "\u2022".repeat(typed.length) else typed
    }

    /** A choice from a list. [subs] adds a line under each option, [tags] small labels beside it (such as Fastest). */
    data class Pick(
        val title: String,
        val options: List<String>,
        val index: Int,
        val subs: List<String?>? = null,
        val tags: List<List<String>>? = null,
        /** One of the rows is or can be the current one: they have an ember or a coal. A list of actions has none. */
        val choice: Boolean = index >= 0,
        /** What it is about, small under the title: the game's or the platform's name. */
        val about: String? = null,
        /** Never see-through: it restores or replaces something, or it belongs to a question. Any other list is, with "See-through menus". */
        val solid: Boolean = false,
        val onPick: (Int) -> Unit,
    ) : Dlg()

    /** [no] is the button beside [action]: Cancel, or Later for something that can wait. [second] is a third one between them. */
    data class Confirm(val title: String, val body: String, val action: String, val danger: Boolean = false, val no: String = "Cancel", val second: Pair<String, () -> Unit>? = null,
        /** The main action puts something in place (Restore) and sounds like A, though the focus starts on Cancel. */
        val up: Boolean = false, val onYes: () -> Unit) : Dlg()

    data class Info(val title: String, val body: String, val close: String = "Close") : Dlg()

    /** "Press a button for A" (the pause menu's own buttons): any controller button, B too; Cancel by touch or a 5 s wait. */
    data class Capture(val title: String, val body: String, val onKey: (Int) -> Unit) : Dlg()

    /** A number on a bar, as Hearth's slider: left and right with the controller, a tap or a drag with a finger. */
    data class Slider(
        val title: String,
        val min: Int,
        val max: Int,
        val value: Int,
        val unit: String,
        /** How far one press of left or right goes. */
        val step: Int = 1,
        /** While it moves, before Save (the sound volume is heard at once). */
        val onMove: ((Int) -> Unit)? = null,
        /** Closed without Save: what [onMove] changed goes back. */
        val onCancel: (() -> Unit)? = null,
        val onSave: (Int) -> Unit,
    ) : Dlg()

    data object StartMenu : Dlg()

    /** What goes on behind the screen, opened by a tap on its sign in the header: how far it is, and "Stop" where it can be stopped. */
    data object Work : Dlg()

    data class Resume(val game: Game, val savedAt: Long) : Dlg()

    /** Our own question before Android's about the notification (guide: Permissions). [then] runs after either answer. */
    data class Notifications(val then: () -> Unit) : Dlg()

    /** A new version of Cauldron: what changed, Later and Update (the kit's dialog). */
    data class Update(val release: Updates.Release) : Dlg()

    /** "What changed": every point of the installed version, in the kit's dialog, without the internet. */
    data object Changes : Dlg()

    /** "About Cauldron": the version, what it is based on and its licence. */
    data object About : Dlg()

    /** "Replace artwork and details": what, and whether the player's own pictures too; then for which platforms. */
    data class Replace(val what: Int = 2, val mine: Boolean = false) : Dlg()

    data class ReplacePlatforms(val what: Int, val mine: Boolean) : Dlg()
}

/** Everything the Cauldron screens share: where you are, the open dialog, messages and background jobs. */
class FlintState(
    val context: Context,
    val db: RetrogradeDatabase,
    val games: GameInteractor,
    val coresSelection: CoresSelection,
    val coreUpdater: CoreUpdater,
    val biosManager: BiosManager,
    val directories: DirectoriesManager,
    val inputDevices: com.swordfish.lemuroid.app.shared.input.InputDeviceManager,
    val statesManager: com.swordfish.lemuroid.lib.saves.StatesManager,
) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    init {
        FlintPrefs.settleHearthButtons(context)
        // starting a game without the notification allowed asks once, in Cauldron's own dialog
        games.askNotifications = { start -> dialog = Dlg.Notifications(start) }
        games.tell = { say(it) }
        // pictures are never lost: what is noted is compared with the files at every start (Pictures.kt)
        scope.launch {
            val lost = Meta.checkOnStart(context, db)
            kotlinx.coroutines.withContext(Dispatchers.IO) { runCatching { Meta.markOnce(context, db.gameDao().flintAll()) } }
            // the player's own pictures before any search: what a restore still keeps for games found since, and one that is
            // gone here but still in the backup folder
            runCatching { Backup.applyGames(context, db) }
            runCatching { Backup.bringBack(context, db) }
            kotlinx.coroutines.withContext(Dispatchers.IO) { NewGames.start(context, db.gameDao().flintAll(), FlintPrefs.setupDone(context)) }
            // as Hearth: with automatic artwork on, only the pictures that are really gone are fetched again
            if (lost.isNotEmpty() && FlintPrefs.autoScrape(context) && FlintPrefs.setupDone(context) && Meta.usableScrapers(context).isNotEmpty()) {
                // read again: a name that just came back from a backup counts for the search
                val ids = lost.map { it.id }.toSet()
                getMissingArtwork(db.gameDao().flintAll().filter { it.id in ids }, quiet = true)
            }
            // what a search for new games had to leave (no internet, or Cauldron was closed) goes on at the next start
            if (FlintPrefs.setupDone(context)) getForNewGames()
            // the weekly backup says nothing, only when a picture is missing from it (as Hearth's)
            val weekly = runCatching { Backup.weekly(context, db) }.getOrNull()
            if (weekly != null && weekly.failed > 0) say("Weekly backup saved. " + picturesOf(weekly.failed) + " could not be copied", 5000, ok = false)
        }
    }

    private val stack = mutableStateListOf<Screen>(if (FlintPrefs.setupDone(context)) Screen.Library else Screen.Setup)
    val current: Screen get() = stack.last()

    private var dialogState by mutableStateOf<Dlg?>(null)
    private var dialogOpener: androidx.compose.ui.focus.FocusRequester? = null
    private var screenBeforeDialog: Screen? = null

    /**
     * The open dialog. As Hearth's: when it closes, the focus goes straight back to the item that opened the first of them
     * (asked for while the dialog is still there, so it never stops on the screen's first item), if the screen is the same.
     */
    var dialog: Dlg?
        get() = dialogState
        set(v) {
            // a window opened from a game's menu closes: back to where it was opened, one step
            if (v == null && under.isNotEmpty()) {
                ConfirmLearn.onKey = null
                dialogState = under.removeAt(under.size - 1)
                return
            }
            if (dialogState == null) under.clear()
            if (v != null && dialogState == null) {
                menuByX = openingByX
                if (v is Dlg.Options) menuAt = if (current is Screen.GamePage) null else com.swordfish.lemuroid.app.flint.ui.LastFocus.place()
                dialogOpener = com.swordfish.lemuroid.app.flint.ui.LastFocus.focused
                screenBeforeDialog = current
                // as Hearth's: every dialog that opens is heard, whatever opened it (a key, a hint, a background job)
                if (!byItself) Sounds.opened()
            }
            if (v == null && dialogState != null) {
                Sounds.closed()
                val back = dialogOpener
                dialogOpener = null
                if (current == screenBeforeDialog) com.swordfish.lemuroid.app.flint.ui.FocusHolders.giveBack(back)
            }
            // the window that waits for the confirm button was closed: the next A or B is an ordinary press again
            if (v !== waitsForConfirm) ConfirmLearn.onKey = null
            dialogState = v
        }

    private var byItself = false

    /** A window that opens by itself, with something to tell: it chimes, as a message does, and is no press's own. */
    private fun tell(d: Dlg) {
        byItself = true
        dialog = d
        byItself = false
        if (inFront) Sounds.message()
    }

    private var openingByX = false

    /** The open menu of a game was opened with X, or with a finger on "X Options" in the bar: that hint stays lit. Not by holding the game or by its "…" button. */
    var menuByX by mutableStateOf(false)
        private set

    /** X on a game. */
    fun optionsByX(game: Game) {
        openingByX = true
        dialog = Dlg.Options(game)
        openingByX = false
    }

    /** Where the game lies that the small menu on X belongs to, in the window; null puts the menu in the middle (a game's own page). */
    var menuAt: androidx.compose.ui.geometry.Rect? = null
        private set

    /** What the open window goes back to when it closes: a game's menu, and a small window of it. */
    private val under = ArrayList<Dlg>()

    /** Opens [d] over the window that is open. When it closes, [back] is there again: that window, with the row that was left. */
    fun openOver(
        d: Dlg,
        back: Dlg,
    ) {
        under += back
        dialogState = d
    }

    /** Closes the open window and everything it was opened from: a game starts, or another app comes. */
    fun closeAll() {
        under.clear()
        dialog = null
    }

    private var waitsForConfirm: Dlg? = null

    /** [d] is the window that waits for the confirm button: A and B are its answer. */
    internal fun asksForConfirm(d: Dlg) = d === waitsForConfirm

    /** There is no backup before the update: whether to go on without one. The focus is on "Not now". */
    internal fun withoutBackup(
        question: String,
        install: () -> Unit,
    ) = Dlg.Confirm("Update without a backup?", question, "Update anyway", danger = true, no = "Not now") { install() }

    /** "Confirm button", in the setup and in Settings: the button that is pressed confirms, then its letter is asked for once. */
    fun askConfirmButton(changed: () -> Unit) {
        val d = Dlg.Info("Press the button you use to confirm", "Then choose the letter on it.", close = "Cancel")
        waitsForConfirm = d
        dialog = d
        ConfirmLearn.onCancel = { if (dialog === d) dialog = null }
        ConfirmLearn.onKey = { code ->
            com.swordfish.lemuroid.app.flint.ui.chooseConfirm(context, code == android.view.KeyEvent.KEYCODE_BUTTON_B)
            changed()
            val now = ButtonLetters.of(context)?.confirm ?: if (FlintPrefs.nintendoLayout(context)) "B" else "A"
            dialog =
                Dlg.Pick("Which letter is on that button?", listOf("A", "B"), if (now == "B") 1 else 0, solid = true) { i ->
                    ButtonLetters.answer(context, if (i == 1) "B" else "A")
                    say("Confirm button set", ok = true)
                    changed()
                }
        }
    }
    var toast by mutableStateOf<String?>(null)

    /** A background job's progress line, shown in the header. Null when nothing runs. */
    var activity by mutableStateOf<String?>(null)

    /** Bumped when Cauldron's own data (covers, details) changed, so lists draw again. */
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
                shared == null -> say("That file is not a Hearth backup", ok = false)
                shared.keys.none { it in Scrapers.all.map { s -> s.name } } ->
                    dialog =
                        Dlg.Info(
                            "No keys in this backup",
                            "Hearth only saves the API keys in a backup when Include API keys is on. In Hearth, turn on Include API keys in the Back up section of Settings, tap Back up now, then pick that new file here.",
                        )
                else -> {
                    val n = takeOverKeys(shared)
                    say("Took over $n key" + (if (n == 1) "" else "s") + " from Hearth", ok = true)
                }
            }
            then()
        }
    }

    /** Set by the activity: asks where to save a new file. */
    var createDocument: (name: String, cb: (Uri) -> Unit) -> Unit = { _, _ -> }

    /**
     * Writes everything the player can't get back otherwise ([Backup]): as cauldron-backup-<time>.json into Hearth/Backups
     * (and, for a few versions, the old place Documents/Hearth) with the pictures the player chose beside it when Cauldron has
     * the Hearth folder, else into a single file the person picks, which holds no pictures.
     */
    fun backUp() {
        val stamp = Backup.stamp()
        val keys = FlintPrefs.backupKeys(context)
        if (FlintPrefs.suiteFolder(context) != null) {
            scope.launch {
                val r = runCatching { Backup.toHearth(context, db, stamp) }.getOrNull()
                val pictures = r?.pictures?.takeIf { it > 0 }?.let { picturesOf(it) }
                val what = if (keys && pictures != null) "settings, keys and $pictures" else listOfNotNull("settings", if (keys) "keys" else null, pictures).joinToString(" and ")
                when {
                    r?.notFound == true -> say("The Hearth folder is out of reach. Is its SD card in?", ok = false)
                    r == null || !r.written -> say("The backup could not be saved. Is there room left?", ok = false)
                    r.failed > 0 -> say("Backed up $what. " + picturesOf(r.failed) + " could not be copied", 5000, ok = false)
                    else -> say("Backed up $what to the Hearth folder", ok = true)
                }
            }
            return
        }
        createDocument("cauldron-backup-$stamp.json") { uri ->
            scope.launch {
                val ok =
                    kotlinx.coroutines.withContext(Dispatchers.IO) {
                        runCatching {
                            val o = Backup.write(context, db.gameDao().flintAll())
                            context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(o.toString(2).toByteArray()) } != null
                        }.getOrDefault(false)
                    }
                say(if (ok) "Backed up settings" + (if (keys) " and keys" else "") + ", but no pictures" else "The backup could not be saved there. Pick another place", ok = ok)
            }
        }
    }

    private fun picturesOf(n: Int) = "$n picture" + if (n == 1) "" else "s"

    /** Restores from the newest of Cauldron's backups in the Hearth folder (or the old place), else from a file the person picks. */
    fun restore() {
        scope.launch {
            val newest = newestOwnBackup()
            if (newest == null) {
                restoreFromFile()
            } else {
                dialog =
                    Dlg.Pick("Restore settings", listOf("Newest backup in the Hearth folder", "Pick a file"), -1, subs = listOf(newest.name, null), solid = true) { i ->
                        dialog = if (i == 0) asksToRestore("of " + newest.day) { restoreFrom(newest.uri) } else null
                        if (i != 0) restoreFromFile()
                    }
            }
        }
    }

    private fun restoreFromFile() = pickDocument { uri -> dialog = asksToRestore("you picked") { restoreFrom(uri) } }

    /** Before any backup is restored, in the settings and in the setup: what is replaced and what stays. The focus is on Cancel. */
    internal fun asksToRestore(
        which: String,
        /** In the setup what was chosen by hand there stays. */
        inSetup: Boolean = false,
        act: () -> Unit,
    ) = Dlg.Confirm(
        "Restore the backup $which?",
        "Its settings, collections, hidden games, names and pictures replace the ones here; its favorites are added. " +
            (if (inSetup) "What you chose in this setup stays. " else "") + "Your games and their saves stay as they are.",
        "Restore",
        danger = true,
        up = true,
    ) { act() }

    /** One of Cauldron's own backups in the Hearth folder; [day] is written out: "12 December 2026". */
    class OwnBackup(val uri: Uri, val name: String, val day: String)

    suspend fun newestOwnBackup(): OwnBackup? =
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            runCatching {
                SuiteFolder.backupPlaces(context, create = false).flatMap { it.listFiles().toList() }
                    .filter { f -> Backup.isOwn(f.name) }
                    .maxByOrNull { (it.name ?: "").substringAfter("-backup-") }
                    ?.let { f ->
                        val l = java.util.Locale.ENGLISH
                        val text = java.text.SimpleDateFormat("d MMMM yyyy", l)
                        // the date in its name; the file's own can be that of a copy
                        val at = Regex("""\d{4}-?\d{2}-?\d{2}""").find(f.name ?: "")?.value?.replace("-", "")?.let { runCatching { java.text.SimpleDateFormat("yyyyMMdd", l).parse(it) }.getOrNull() }
                        OwnBackup(f.uri, f.name ?: "", text.format(at ?: java.util.Date(f.lastModified())))
                    }
            }.getOrNull()
        }

    /**
     * "Restore a backup" in the setup: like Restore, but what the player set by hand in this setup stays
     * ([FlintPrefs.keepSetupChoices]; the printed letter is in no backup). True when it worked.
     */
    fun restoreInSetup(b: OwnBackup): Boolean = restoreFrom(b.uri, then = FlintPrefs.keepSetupChoices(context))

    private fun restoreFrom(
        uri: Uri,
        /** Runs once the backup's settings are in, before anything reads them. */
        then: () -> Unit = {},
    ): Boolean {
        val n =
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() } ?: ""
                val o = org.json.JSONObject(text)
                Backup.readSettings(context, o).also {
                    Backup.keepGames(context, o)
                    then()
                }
            }.getOrNull()
        if (n == null) {
            say("That file is not a Cauldron backup", ok = false)
        } else {
            Sounds.reload(context)
            com.swordfish.lemuroid.app.flint.ui.ThemeVersion.value++
            hiddenVersion++
            // then what belongs to single games, with the pictures the player chose; games that come later get theirs then
            scope.launch {
                val r = runCatching { Backup.applyGames(context, db) }.getOrDefault(Backup.Applied())
                detailsVersion++
                val all = "Restored ${n + r.settings} settings" + if (r.pictures > 0) " and " + picturesOf(r.pictures) else ""
                if (r.missing > 0) say(all + ". " + picturesOf(r.missing) + if (r.missing == 1) " was not found" else " were not found", 5000, ok = false) else say(all, ok = true)
            }
        }
        return n != null
    }

    /** Set by the activity: opens Android's picture picker. */
    var pickImage: (cb: (Uri) -> Unit) -> Unit = { _ -> }

    /** The settings page that was open last: its card has the focus on the first page. Known until Cauldron is closed. */
    var lastSettingsPage: Int? = null

    /** The row each settings page was left from, for a page inside it. */
    private val rowsLeft = HashMap<Int, String>()

    fun open(s: Screen) {
        val from = (current as? Screen.Settings)?.tab ?: -1
        // from a page to a page inside it: its row gets the focus back
        if (from >= 0 && from != com.swordfish.lemuroid.app.flint.ui.SettingsPage.SEARCH) com.swordfish.lemuroid.app.flint.ui.RowFocus.last?.let { rowsLeft[from] = it }
        com.swordfish.lemuroid.app.flint.ui.RowFocus.none()
        stack.add(s)
    }

    fun replace(s: Screen) {
        com.swordfish.lemuroid.app.flint.ui.RowFocus.none()
        stack.clear()
        stack.add(s)
    }

    /** Swaps only the screen on top (a settings page for another, with L1/R1), so B still goes back past it. */
    fun replaceTop(s: Screen) {
        com.swordfish.lemuroid.app.flint.ui.RowFocus.none()
        if (stack.isEmpty()) stack.add(s) else stack[stack.size - 1] = s
    }

    /**
     * The message "Press B again to close Cauldron" (true: with the key, a controller's B) or "Go back again to close
     * Cauldron" (false: Android's back), or null. Shown for 3 seconds; a second back meanwhile closes Cauldron.
     */
    var closeHint by mutableStateOf<Boolean?>(null)
        private set
    private var closeJob: Job? = null

    /** Counts the close messages, so a tap can tell the one it brought from the one that was there before. */
    var closeHints = 0
        private set

    /** Any other press or tap takes the close message away. */
    fun dropCloseHint() {
        closeJob?.cancel()
        closeHint = null
    }

    /** How long the close message stays: 3 seconds (the guide); the picture test waits longer than that. */
    internal var closeHintMs = 3000L

    /**
     * The guide's closing rule: B (or Android's back) always goes back one step. Only with nowhere left to go (the library,
     * or the setup's first step at the very first start) the first one shows the message, and a second one within 3
     * seconds closes. True when Cauldron should close now.
     */
    fun backOrClose(byController: Boolean): Boolean {
        // the window for a game that is still open (a back gesture, too): Cancel
        if (com.swordfish.lemuroid.app.flint.ui.LibrarySwitch.state.value != null) {
            com.swordfish.lemuroid.app.flint.ui.LibrarySwitch.cancel()
            return false
        }
        if (back()) {
            closeHint = null
            return false
        }
        if (closeHint != null) {
            closeJob?.cancel()
            closeHint = null
            return true
        }
        // one message at a time
        toast = null
        toastJob?.cancel()
        closeHint = byController
        closeHints++
        closeJob?.cancel()
        closeJob =
            scope.launch {
                delay(closeHintMs)
                closeHint = null
            }
        return false
    }

    fun canGoBack() = stack.size > 1

    /** A screen can take the back button first (the setup goes back one step). Returns true when it handled it. */
    var backHandler: (() -> Boolean)? = null

    /** True while the library is empty, so the tour runs on demo games. */
    var tourDemo by mutableStateOf(false)

    /** The system whose tab is open in the library (its MetaSystemID name), or null on Favorites and Recent. */
    var systemTab: String? = null

    /** The tab Recent is open in the library: its games have an order of their own, so the Start menu has no "Sort by". */
    var recentTab by mutableStateOf(false)

    /** The collection whose tab is open in the library, for the Start menu's Rename and Delete. */
    var collectionTab by mutableStateOf<String?>(null)

    /** The step of the first-time tour on screen, or null. */
    var tour by mutableStateOf<Int?>(null)

    /** Returns false when there is nowhere to go back to (the activity then closes). */
    fun back(): Boolean {
        tour?.let { t ->
            // B in the tour: one card back; on the first card it skips the tour
            if (t > 0) {
                tour = t - 1
            } else {
                FlintPrefs.setTourDone(context, true)
                tour = null
            }
            return true
        }
        if (dialog != null) {
            dialog = null
            return true
        }
        if (backHandler?.invoke() == true) return true
        if (stack.size > 1) {
            stack.removeAt(stack.size - 1)
            com.swordfish.lemuroid.app.flint.ui.RowFocus.wanted = listOfNotNull((current as? Screen.Settings)?.let { rowsLeft.remove(it.tab) })
            return true
        }
        return false
    }

    private var toastJob: Job? = null

    /** Cauldron's own screens are on the display (set by the activity). */
    var inFront = true

    /** What stands before the message: a lit ember for done (true), a coal for failed (false), nothing where it only explains (null). */
    var toastOk by mutableStateOf<Boolean?>(null)
        private set

    /** What went wrong, in the system's own words, for the log: a message never shows it. */
    fun logged(
        what: String,
        e: Throwable?,
    ) = timber.log.Timber.w(e, what)

    fun say(
        text: String,
        ms: Long = 3000,
        ok: Boolean? = null,
        /** Whether it chimes. By itself: with an ember or a coal always; without one not right after a press, which has made its own sound. */
        news: Boolean? = null,
    ) {
        // one message at a time: a new one takes the place of the close message too
        closeHint = null
        closeJob?.cancel()
        toast = text
        toastOk = ok
        // the chime is for news: found, finished or didn't work. Only while Cauldron's screens are in front: never over a running
        // game or another app
        if (inFront && (news ?: (ok != null || !Sounds.rightAfterPress()))) Sounds.message()
        toastJob?.cancel()
        toastJob =
            scope.launch {
                delay(ms)
                toast = null
            }
    }

    private var scrapeJob: Job? = null

    fun scraping() = scrapeJob?.isActive == true

    /** What is searched for right now, for the row that stops it. */
    var gettingDetails by mutableStateOf(false)
        private set

    private val needsKey = "Details need a key. Enter one in Settings, Artwork"

    private fun gamesOf(n: Int) = "$n game" + if (n == 1) "" else "s"

    /** One search at a time, with its line in the header. [say] gets what came of it: null details means there is no source with a key. */
    private fun get(
        list: List<Game>?,
        how: Meta.Get,
        artwork: Boolean,
        details: Boolean,
        done: (Game, Boolean) -> Unit = { _, _ -> },
        after: (Int, Int?) -> Unit,
    ) {
        if (scraping()) return
        val text = details && Meta.detailSources(context).isNotEmpty()
        if (!artwork && !text) {
            after(0, null)
            return
        }
        val word = if (artwork && text) "Artwork and details" else if (artwork) "Artwork" else "Details"
        gettingDetails = !artwork
        scrapeJob =
            scope.launch {
                runCatching { Backup.applyGames(context, db) }
                val got =
                    Meta.getAll(context, db, list ?: db.gameDao().flintAll(), how, artwork, text, done) { i, total ->
                        activity = "$word $i of $total"
                    }
                activity = null
                detailsVersion++
                after(got.artwork, if (details && !text) null else got.details)
            }
    }

    /** "Get missing artwork", for every game or for [list]: never replaces a picture. */
    fun getMissingArtwork(
        list: List<Game>? = null,
        quiet: Boolean = false,
    ) = get(list, if (quiet) Meta.Get.NEW else Meta.Get.MISSING, artwork = true, details = false) { n, _ ->
        if (n > 0) say("Artwork for " + gamesOf(n), ok = true) else if (!quiet) say("No new artwork found", news = true)
    }

    /** "Get missing details": only the text, no pictures. */
    fun getMissingDetails(list: List<Game>? = null) =
        get(list, Meta.Get.MISSING, artwork = false, details = true) { _, n ->
            say(if (n == null) needsKey else if (n > 0) "Details for " + gamesOf(n) else "No new details found", ok = if ((n ?: 0) > 0) true else null, news = if (n == null) null else true)
        }

    /**
     * The games that are new since the last search, by themselves: all four pictures and the details, as the two switches
     * say. Games that were there before never start a search; for them there is "Get missing artwork".
     */
    fun getForNewGames() {
        scope.launch {
            while (scraping()) scrapeJob?.join()
            // the player's own pictures from a backup first, then the search gets what is still missing
            if (runCatching { Backup.applyGames(context, db) }.getOrNull()?.let { it.settings + it.pictures > 0 } == true) detailsVersion++
            val fresh = kotlinx.coroutines.withContext(Dispatchers.IO) { NewGames.of(context, db.gameDao().flintAll()) }
            if (fresh.isEmpty()) return@launch
            val artwork = FlintPrefs.autoScrape(context) && Meta.usableScrapers(context).isNotEmpty()
            val details = FlintPrefs.autoDetails(context) && Meta.detailSources(context).isNotEmpty()
            if (!artwork && !details) {
                kotlinx.coroutines.withContext(Dispatchers.IO) { NewGames.add(context, fresh) }
                return@launch
            }
            // without the internet a game stays new, so it gets its pictures the next time
            get(fresh, Meta.Get.NEW, artwork, details, { g, reached -> if (reached) NewGames.add(context, listOf(g)) }) { a, d ->
                val t = d ?: 0
                if (a > 0 && t > 0) say("Artwork and details for " + gamesOf(maxOf(a, t)), ok = true) else if (a > 0) say("Artwork for " + gamesOf(a), ok = true) else if (t > 0) say("Details for " + gamesOf(t), ok = true)
            }
        }
    }

    /** "Download again" for one game ([mine]: it has artwork the player chose, and that goes too) or a whole platform: asks what. 0 artwork, 1 details, 2 both. */
    fun askAgain(
        name: String,
        mine: Boolean = false,
        /** The window it is asked from, which is there again afterwards. */
        from: Dlg? = null,
        act: (Int) -> Unit,
    ) {
        val warn = "Replaces the pictures you chose yourself too"
        val d =
            Dlg.Pick(
                "Download again", listOf("Artwork", "Details", "Both"), -1,
                subs = listOf(if (mine) warn else "Cover, background and logo", "Release date, genre, description and more", if (mine) warn else null),
                about = name,
                // it replaces what is there
                solid = true,
                onPick = act,
            )
        if (from == null) dialog = d else openOver(d, from)
    }

    /** [what] as [askAgain] gives it. [keepMine]: pictures the player chose or uploaded stay. */
    fun getAgain(
        list: List<Game>,
        what: Int,
        keepMine: Boolean,
    ) = get(list, if (keepMine) Meta.Get.AGAIN else Meta.Get.AGAIN_ALL, artwork = what != 1, details = what != 0) { a, d ->
        val art = a > 0
        val text = (d ?: 0) > 0
        say(
            when {
                what == 0 -> if (art) "Artwork updated" else "No new artwork found"
                what == 1 -> if (d == null) needsKey else if (text) "Details updated" else "No new details found"
                d == null -> (if (art) "Artwork updated. " else "No new artwork found. ") + needsKey
                art && text -> "Artwork and details updated"
                art -> "Artwork updated. No new details found"
                text -> "Details updated. No new artwork found"
                else -> "No new artwork or details found"
            },
            if (what == 2 && d == null) 5000 else 3000,
            ok = if (art || text) true else null,
            news = if (what == 1 && d == null) null else true,
        )
    }

    /** Saves a source's key. A new SteamGridDB key gets the missing covers and Showcase pictures of every system right away. */
    fun saveKey(
        source: String,
        key: String,
    ) = watchCoverKey { FlintPrefs.setKey(context, source, key) }

    /**
     * Saves one part of a key as it was typed, and only when it is another one. A sign that parts the stored text can't be in it: then nothing is saved and a
     * message says which sign.
     */
    fun saveKeyPart(
        p: Keys.Part,
        typed: String,
    ) {
        val stored = FlintPrefs.key(context, p.source.name)
        val v = typed.trim()
        if (v == Keys.get(p, stored)) {
            // the same one again is looked at again when SteamGridDB has refused it
            if (p.source === Scrapers.SteamGridDb && FlintPrefs.keyRefused(context)) getMissingCovers()
            return
        }
        val sign = Keys.breaks(p, v)
        if (sign != null) say("Not saved: there can be no \"$sign\" in " + p.name, 5000, ok = false) else saveKey(p.source.name, Keys.with(p, stored, v))
    }

    /** Copies Hearth's keys and source order. Returns how many keys were taken over. A new SteamGridDB key counts as entered here. */
    fun takeOverKeys(shared: Map<String, String>): Int = watchCoverKey { HearthLink.importInto(context, shared) }

    private fun <T> watchCoverKey(change: () -> T): T {
        val name = Scrapers.SteamGridDb.name
        val before = FlintPrefs.key(context, name)
        val result = change()
        val now = FlintPrefs.key(context, name)
        if (now.isNotBlank() && now != before) getMissingCovers()
        return result
    }

    private var keyJob: Job? = null

    /** A key was entered during the first setup: the covers follow once the setup is done. */
    private var coversAfterSetup = false

    /** Called when the setup closes. */
    fun setupFinished() {
        // the games of a first setup are all new, also when their search has to wait for the internet
        NewGames.begin(context)
        getForNewGames()
        // waits for the line above, then adds what it left out
        if (coversAfterSetup) getMissingCovers()
        coversAfterSetup = false
    }

    /**
     * Gets the covers and the Showcase pictures (background, logo, wide cover) that games of any system have none of,
     * after checking the new SteamGridDB key.
     * What is there stays. Waits for a running scan or artwork job first.
     */
    private fun getMissingCovers() {
        keyJob?.cancel()
        keyJob =
            scope.launch {
                val source = Scrapers.SteamGridDb
                val key = FlintPrefs.key(context, source.name)
                val error = kotlinx.coroutines.withContext(Dispatchers.IO) { source.check(key) }
                // no internet says nothing about the key: what was known of it stays
                if (error == null || error == Scrapers.SteamGridDb.REFUSED) {
                    FlintPrefs.setKeyRefused(context, if (error == null) null else key)
                    com.swordfish.lemuroid.app.flint.ui.SettingsVersion.value++
                }
                if (error != null) {
                    say(error, ok = false)
                    return@launch
                }
                if (!FlintPrefs.setupDone(context)) {
                    coversAfterSetup = true
                    return@launch
                }
                if (source !in Meta.chain(context)) {
                    say("Key saved. For its covers make SteamGridDB the preferred source", ok = true)
                    return@launch
                }
                com.swordfish.lemuroid.app.shared.library.PendingOperationsMonitor(context).isDirectoryScanInProgress().first { !it }
                // the search for new games starts at the same moment and goes first, since it also gets the details
                delay(500)
                while (scraping()) scrapeJob?.join()
                val games = db.gameDao().flintAll()
                val missing =
                    kotlinx.coroutines.withContext(Dispatchers.IO) {
                        games.filter { g -> g.customCoverUri == null || Meta.art(context, g).let { it.hero == null || it.logo == null || it.wide == null } }
                    }
                if (missing.isEmpty()) {
                    say("Key saved. No artwork is missing", ok = true)
                    return@launch
                }
                say("Key saved. Getting missing artwork", ok = true)
                getMissingArtwork(missing)
            }
    }

    /** Bumped when hidden games change, so the lists filter again. */
    var hiddenVersion by mutableStateOf(0)

    fun hiddenNames(): Set<String> = FlintPrefs.hidden(context) + (if (FlintPrefs.shareWithHearth(context)) FlintPrefs.hearthHidden(context) else emptySet())

    fun isHidden(game: Game) = HearthLink.nameOf(game.fileUri) in hiddenNames()

    fun setHidden(
        game: Game,
        hide: Boolean,
    ) {
        val n = HearthLink.nameOf(game.fileUri)
        FlintPrefs.setHidden(context, if (hide) FlintPrefs.hidden(context) + n else FlintPrefs.hidden(context) - n)
        if (!hide && n in FlintPrefs.hearthHidden(context)) FlintPrefs.setHearthHidden(context, FlintPrefs.hearthHidden(context) - n)
        hiddenVersion++
        say(if (hide) "Hidden. Show it again from Settings, Library" else "Shown again", ok = true)
    }

    /** Plays the splash once Cauldron opens; the setup animation once after the setup. */
    var splash by mutableStateOf(FlintPrefs.moves(context) && FlintPrefs.setupDone(context))
    var setupAnimation by mutableStateOf(false)

    suspend fun coreOf(game: Game): com.swordfish.lemuroid.lib.library.SystemCoreConfig {
        val system = com.swordfish.lemuroid.lib.library.GameSystem.findById(game.systemId)
        val override = FlintPrefs.gameCore(context, game.id)
        return system.systemCoreConfigs.firstOrNull { it.coreID.name == override } ?: coresSelection.getCoreConfigForSystem(system)
    }

    /** Starts a game. With an auto save it asks Continue or Start fresh, as set under Settings, System. */
    fun play(game: Game) {
        FlintPrefs.setFromHearth(context, false)
        val autosave = FlintPrefs.bool(context, context.getString(com.swordfish.lemuroid.R.string.pref_key_autosave), true)
        when {
            !autosave -> games.onGamePlay(game)
            FlintPrefs.resumeMode(context) == 1 -> games.onGamePlay(game)
            FlintPrefs.resumeMode(context) == 2 -> games.onGameRestart(game)
            else ->
                scope.launch {
                    val info = runCatching { statesManager.getAutoSaveInfo(game, coreOf(game).coreID) }.getOrNull()
                    if (info != null && info.exists) dialog = Dlg.Resume(game, info.date) else games.onGamePlay(game)
                }
        }
    }

    /** A on a game in Showcase: its page first (when that is on), otherwise the game starts as with A in Classic. */
    fun openGame(game: Game) {
        if (opensPage) open(Screen.GamePage(game.id)) else play(game)
    }

    private val opensPage get() = FlintPrefs.libraryStyle(context) == 1 && FlintPrefs.gamePageFirst(context)

    /** The word for A on a game in the library and in the search: what [openGame] does. */
    fun openWord(): String = if (opensPage) "Open" else "Play"

    private var lastRandom: Int? = null

    /** "Random": opens the page of one of [games], whatever "Open game page first" says. It never starts the game. */
    fun random(games: List<Game>) {
        val g = randomGame(games, lastRandom) ?: return
        lastRandom = g.id
        open(Screen.GamePage(g.id))
    }

    /** From the game page: Continue (from the auto save) or Start fresh, without asking again. */
    fun playNow(
        game: Game,
        fresh: Boolean,
    ) {
        FlintPrefs.setFromHearth(context, false)
        if (fresh) games.onGameRestart(game) else games.onGamePlay(game)
    }

    /** When the game's auto save was made, or null without one. */
    suspend fun autoSaveAt(game: Game): Long? =
        runCatching { statesManager.getAutoSaveInfo(game, coreOf(game).coreID) }.getOrNull()?.takeIf { it.exists }?.date

    /** Deletes the auto save and the four slots of a game. */
    fun deleteSaves(game: Game) {
        scope.launch {
            val n =
                kotlinx.coroutines.withContext(Dispatchers.IO) {
                    val base = java.io.File(directories.getStatesDirectory(), coreOf(game).coreID.coreName)
                    val names = listOf("${game.fileName}.state") + (1..4).map { "${game.fileName}.slot$it" }
                    names.flatMap { listOf(java.io.File(base, it), java.io.File(base, "$it.metadata")) }.count { it.exists() && it.delete() }
                }
            say(if (n == 0) "There were no saves" else "Saves deleted", ok = if (n == 0) null else true)
        }
    }

    /**
     * Asks once for the Hearth folder of the suite, opening Android's picker where Hearth says it is (without Hearth, at the
     * top of internal storage, where the person picks or makes a folder called Hearth). Then reads Hearth's newest backup.
     */
    fun connectHearth(then: () -> Unit = {}) {
        pickFolder(SuiteFolder.pickerStart(context)) { uri ->
            scope.launch {
                val ok = kotlinx.coroutines.withContext(Dispatchers.IO) { SuiteFolder.take(context, uri) }
                if (!ok) {
                    dialog = Dlg.Info("Pick the Hearth folder", "Choose the folder called Hearth, the one with Roms in it. Without Hearth, make a folder called Hearth on internal storage or the SD card and choose it.")
                    return@launch
                }
                hearthFolderTaken()
                then()
            }
        }
    }

    /** After the Hearth folder was chosen (Settings, the Hearth step, or Use Hearth's folders in the setup). */
    fun hearthFolderTaken() {
        say("Connected the Hearth folder", ok = true)
        scope.launch {
            if (kotlinx.coroutines.withContext(Dispatchers.IO) { HearthLink.newestBackup(context) } != null) applyHearth(announce = true)
            syncShared()
        }
    }

    /** True while saves are being copied to or from the Hearth folder. */
    var savesBusy by mutableStateOf(false)

    /** Settings, Back up saves now: every game's saves into Hearth/Saves; asks for the folder first when there is none. */
    fun backUpSaves() {
        if (FlintPrefs.suiteFolder(context) == null) {
            connectHearth { backUpSaves() }
            return
        }
        if (savesBusy) return
        savesBusy = true
        scope.launch {
            val n = kotlinx.coroutines.withContext(Dispatchers.IO) { runCatching { SuiteFolder.backUpAll(context, db) }.getOrDefault(-1) }
            savesBusy = false
            say(
                when {
                    n < 0 -> "Could not reach the Hearth folder"
                    n == 0 -> "The saves in the Hearth folder are up to date"
                    else -> "Backed up $n save file" + (if (n == 1) "" else "s")
                },
                ok = if (n < 0) false else if (n == 0) null else true,
            )
        }
    }

    /** Settings, Restore saves: all games or one; a save that is different on this device is only replaced after asking. */
    fun restoreSaves() {
        if (FlintPrefs.suiteFolder(context) == null) {
            connectHearth { restoreSaves() }
            return
        }
        scope.launch {
            val games = kotlinx.coroutines.withContext(Dispatchers.IO) { runCatching { SuiteFolder.gamesWithBackups(context, db) }.getOrDefault(emptyList()) }
            if (games.isEmpty()) {
                say("No saves in the Hearth folder yet")
                return@launch
            }
            dialog =
                Dlg.Pick("Restore saves", listOf("All games") + games.map { it.displayName() }, -1, solid = true) { i ->
                    dialog = null
                    restoreSavesOf(if (i == 0) games else listOf(games[i - 1]))
                }
        }
    }

    private fun restoreSavesOf(games: List<Game>) {
        scope.launch {
            val plan = kotlinx.coroutines.withContext(Dispatchers.IO) { games.flatMap { SuiteFolder.plan(context, it) } }
            val conflicts = plan.count { it.conflict }
            fun go() =
                scope.launch {
                    val n = kotlinx.coroutines.withContext(Dispatchers.IO) { SuiteFolder.restore(context, plan) }
                    say(if (n == 0) "Nothing to restore: the saves here are the same" else "Restored $n save file" + (if (n == 1) "" else "s"), ok = if (n == 0) null else true)
                }
            when {
                plan.isEmpty() -> say("Nothing to restore: the saves here are the same")
                conflicts == 0 ->
                    dialog =
                        Dlg.Confirm(
                            "Restore " + plan.size + " save file" + (if (plan.size == 1) "" else "s") + "?",
                            "They come back from the Hearth folder. No save on this device is replaced.",
                            "Restore",
                            danger = true,
                            up = true,
                        ) { go() }
                else ->
                    dialog =
                        Dlg.Confirm(
                            "Replace $conflicts save" + (if (conflicts == 1) "" else "s") + " on this device?",
                            "They differ from the backup in the Hearth folder. The ones here are replaced by the backup and can't be brought back. All others stay.",
                            "Restore",
                            danger = true,
                            up = true,
                        ) { go() }
            }
        }
    }

    /** One round of sharing favorites and hidden games with Hearth through the exchange files in Documents/Hearth. */
    fun syncShared() {
        if (!SuiteFolder.connected(context) || !FlintPrefs.shareWithHearth(context)) return
        scope.launch {
            val n = runCatching { SharedFavorites.sync(context, db) }.getOrDefault(0)
            if (n > 0) hiddenVersion++
        }
    }

    /** Takes favorites, hidden games and (when there are none here) the keys from Hearth's newest backup. */
    fun applyHearth(announce: Boolean = false) {
        scope.launch {
            val file = kotlinx.coroutines.withContext(Dispatchers.IO) { HearthLink.newestBackup(context) } ?: return@launch
            val look = kotlinx.coroutines.withContext(Dispatchers.IO) { HearthLink.readLook(context, file) } ?: return@launch
            var marked = 0
            // a Hearth that writes the exchange file shares favorites and hidden games through it (both ways, with times);
            // only an older Hearth's backup is read for them
            val viaFile = kotlinx.coroutines.withContext(Dispatchers.IO) { SharedFavorites.hearthWrites(context) }
            if (viaFile) {
                FlintPrefs.setHearthHidden(context, emptySet())
                syncShared()
            } else if (FlintPrefs.shareWithHearth(context)) {
                FlintPrefs.setHearthHidden(context, look.hidden)
                hiddenVersion++
                marked =
                    kotlinx.coroutines.withContext(Dispatchers.IO) {
                        db.gameDao().flintAll().filter { !it.isFavorite && HearthLink.nameOf(it.fileUri) in look.favorites }
                            .onEach { db.gameDao().update(it.copy(isFavorite = true)) }.size
                    }
            }
            if (look.keys.isNotEmpty() && Scrapers.all.filter { it.needsKey() }.all { FlintPrefs.key(context, it.name).isBlank() }) {
                takeOverKeys(look.keys)
            }
            if (announce) say("Read Hearth's backup" + if (marked > 0) ", $marked favorites" else "", ok = true)
        }
    }

    fun importHearthKeysAvailable() = SuiteFolder.connected(context)

    /** Takes the scraper keys from Hearth's newest backup in the connected Documents/Hearth folder. */
    fun importHearthBackupFromFolder() {
        scope.launch {
            val file = kotlinx.coroutines.withContext(Dispatchers.IO) { HearthLink.newestBackup(context) }
            val shared = file?.let { kotlinx.coroutines.withContext(Dispatchers.IO) { HearthLink.readBackup(context, it) } }
            when {
                shared == null -> say("No Hearth backup found. In Hearth: Settings, Back up now", ok = false)
                shared.keys.none { it in Scrapers.all.map { s -> s.name } } ->
                    dialog = Dlg.Info("No keys in this backup", "Hearth only saves the API keys in a backup when Include API keys is on. Turn it on in Hearth, back up again, then try here.")
                else -> {
                    val n = takeOverKeys(shared)
                    say("Took over $n key" + (if (n == 1) "" else "s") + " from Hearth", ok = true)
                }
            }
        }
    }

    /** Hearth's ROM folder and system folders, read for Settings, Library, Import from Hearth. */
    var hearthFolders by mutableStateOf<HearthLink.Folders?>(null)

    fun loadHearthFolders() {
        scope.launch {
            val file = kotlinx.coroutines.withContext(Dispatchers.IO) { HearthLink.newestBackup(context) }
            hearthFolders = file?.let { kotlinx.coroutines.withContext(Dispatchers.IO) { HearthLink.readFolders(context, it) } }
            if (file == null) say("No Hearth backup found. In Hearth: Settings, Back up now", ok = false)
        }
    }

    /** The newest Cauldron on GitHub, when it is newer than this one; kept from the last look ([Updates.found]). */
    var update by mutableStateOf(Updates.found(context))

    /** What the last look on GitHub said, for the right end of the row. */
    var updateAnswer by mutableStateOf<FireUpdateAnswer?>(null)

    /** A new version nobody has been told about yet: FlintApp says so once nothing is in the way (the splash, the setup, the tour). */
    var updateNews by mutableStateOf<String?>(null)

    private var looking = false

    /** The player has pressed "Check for updates", and the answer is still to come. */
    private var asked = false

    /** The kit's words for the row and the dialog. */
    fun updateState() =
        com.swordfish.lemuroid.app.flint.ui.firelight.FireUpdate(
            "Cauldron",
            com.swordfish.lemuroid.BuildConfig.VERSION_NAME,
            com.swordfish.lemuroid.BuildConfig.UPDATE_NAME,
            updateAnswer,
            update?.version,
            if (updating) com.swordfish.lemuroid.app.flint.ui.firelight.FireDownload(updateProgress) else null,
        )

    /** Looks on GitHub. Pressed ([manual]) the row says what came of it; by itself only a new version is told, once. */
    fun checkUpdate(manual: Boolean) {
        if (manual) {
            updateAnswer = FireUpdateAnswer.Looking
            asked = true
        }
        if (looking) return
        looking = true
        scope.launch {
            val r = kotlinx.coroutines.withContext(Dispatchers.IO) { Updates.latest(Updates.repo(context), FlintPrefs.includePrereleases(context)) }
            looking = false
            // the answer to a press stands in the row, and chimes
            if (asked && inFront) Sounds.message()
            val pressed = asked
            asked = false
            if (r == null) {
                // without internet the day's look is still to come, and what was found before stays
                updateAnswer = FireUpdateAnswer.Unreachable.takeIf { updateAnswer != null }
                return@launch
            }
            FlintPrefs.setLastUpdateCheck(context, System.currentTimeMillis())
            val new = Updates.offered(r)
            // a download that runs keeps its version
            if (!updating) {
                update = new
                Updates.keep(context, new)
            }
            updateAnswer = FireUpdateAnswer.UpToDate
            if (new != null) {
                if (updateSeen || pressed) {
                    // the row on the screen says it itself
                    if (!pressed && inFront && FlintPrefs.updateTold(context) != new.version) Sounds.message()
                    FlintPrefs.setUpdateTold(context, new.version)
                } else {
                    tellUpdate(new.version)
                }
            }
        }
    }

    /** True while the row is on the screen: it says it itself. */
    var updateSeen by mutableStateOf(false)

    private fun tellUpdate(version: String) {
        if (FlintPrefs.updateTold(context) != version) updateNews = version
    }

    /** "Check automatically": at the start and when Cauldron comes back to the front, at most once a day. */
    fun autoCheckUpdate() {
        if (!FlintPrefs.autoUpdateCheck(context)) return
        // found earlier, but Cauldron was closed before it could say so
        update?.let { tellUpdate(it.version) }
        if (kotlin.math.abs(System.currentTimeMillis() - FlintPrefs.lastUpdateCheck(context)) >= 24 * 3_600_000L) checkUpdate(false)
    }

    /** After a change of what is looked for (the repository, pre-releases): what was found no longer counts. */
    fun forgetUpdate() {
        update = null
        updateAnswer = null
        updateNews = null
        Updates.keep(context, null)
        FlintPrefs.setLastUpdateCheck(context, 0L)
    }

    /** True while an update is being downloaded and checked: one download at a time. */
    var updating by mutableStateOf(false)

    /** How far the download is, 0 to 1, or null while that isn't known (the server gave no size). */
    var updateProgress by mutableStateOf<Float?>(null)

    /** "Install apps" is being allowed in Android's settings: the update goes on once Cauldron is in front again ([cameBack]). */
    private var waitsForInstall = false

    /** Cauldron is in front again. Came the player back from Android's setting with the permission, the update goes on by itself. */
    fun cameBack() {
        if (!waitsForInstall) return
        waitsForInstall = false
        if (Updates.canInstall(context)) installUpdate()
    }

    /** A press on the update's row, or on Update, while it loads: nothing starts a second time. */
    fun stillDownloading() = say(com.swordfish.lemuroid.app.flint.ui.firelight.fireStillDownloading(updateProgress), news = false)

    /**
     * As Hearth's: downloads the update inside Cauldron into its cache (update.apk, never more than one), checks it against
     * the release's SHA-256 and only then opens Android's installer, which asks before installing. A file that doesn't match
     * is deleted and not installed; a download that fails leaves nothing and offers the release page instead.
     */
    fun installUpdate() {
        val u = update ?: return
        // a second one would start into the same file
        if (updating) {
            stillDownloading()
            return
        }
        waitsForInstall = false
        if (!Updates.canInstall(context)) {
            dialog =
                Dlg.Confirm(
                    "Allow Cauldron to install updates?",
                    "Android hands an update to its installer only once you allow Cauldron to install apps. Turn on \"Allow from this source\", then come back: the update goes on by itself.",
                    "Open Android settings",
                ) {
                    waitsForInstall = true
                    runCatching { Updates.installSettings(context) }.onFailure {
                        waitsForInstall = false
                        logged("Install apps: Android's setting", it)
                        say("Android's setting did not open. Look for Install unknown apps there", ok = false)
                    }
                }
            return
        }
        updating = true
        updateProgress = null
        scope.launch {
            var shown = -1
            val r =
                kotlinx.coroutines.withContext(Dispatchers.IO) {
                    runCatching {
                        Updates.download(u, Updates.apkFile(context), { done, total ->
                            if (total > 0) {
                                val pct = (done * 100 / total).toInt()
                                // the line moves in whole percents, so the screen isn't redrawn for every piece
                                if (pct != shown) {
                                    shown = pct
                                    scope.launch { updateProgress = pct / 100f }
                                }
                            }
                        })
                    }
                }
            // the row stays as it is while the backup is made, so Update can't be pressed twice
            val backup = if (r.isSuccess) Backup.beforeUpdate(context, db) else null
            updating = false
            updateProgress = null
            r.onSuccess { apk ->
                val install = { runCatching { Updates.install(context, apk) }.onFailure { e ->
                    logged("Update: Android's installer", e)
                    say("Android's installer did not open. Try Update again", ok = false)
                } }
                val question = backup?.question
                if (question == null) {
                    if (backup != null && backup.failed > 0) say("Backup saved. " + picturesOf(backup.failed) + " could not be copied", 5000, ok = false)
                    else if (inFront) Sounds.message()
                    install()
                } else {
                    tell(withoutBackup(question) { install() })
                }
            }
                .onFailure { e ->
                    logged("Update", e)
                    if (e is Updates.DownloadFailed) {
                        tell(
                            Dlg.Confirm(
                                "The update could not be downloaded",
                                "Nothing was installed. Look whether the internet works, then try again. The release page in the browser has the file too.",
                                "Open the release page",
                            ) { runCatching { Updates.openPage(context, u.pageUrl) }.onFailure { b -> logged("Update: browser", b); say("No browser opened. The page is on GitHub", ok = false) } },
                        )
                    } else {
                        say(if (e is Updates.NotChecked) "The file did not pass its check. Nothing was installed" else "The update did not work. Nothing was installed", 5000, ok = false)
                    }
                }
        }
    }

    /** At start, in the background: the downloaded update.apk goes once it is installed or of no use (see [Updates.cleanUp]). */
    fun cleanUpUpdate() {
        scope.launch(Dispatchers.IO) { runCatching { Updates.cleanUp(context) } }
    }

    /** The core that "Cores and BIOS" is downloading, null for none. It goes on when that page is left. */
    var coreLoading by mutableStateOf<com.swordfish.lemuroid.lib.library.CoreID?>(null)
        internal set

    /** How far it is, 0 to 1; null until its size is known. */
    var coreShare by mutableStateOf<Float?>(null)
        internal set

    /** Every downloaded core gets its newest build. */
    var updatingCores by mutableStateOf(false)
        internal set

    /** Counts up when a core was downloaded, so an open list of cores looks again. */
    var coresVersion by mutableIntStateOf(0)
        private set

    /** An open page shows the core that downloads in its own row, so the header has no sign for it. */
    var coreRowSeen by mutableStateOf(false)

    /** Downloads [core], one at a time: what is on its way already isn't loaded twice. [before] runs first, in the background. */
    fun downloadCore(
        core: com.swordfish.lemuroid.lib.library.CoreID,
        before: () -> Unit = {},
    ) {
        if (coresBusy()) return
        coreLoading = core
        coreShare = null
        scope.launch {
            val r =
                runCatching {
                    kotlinx.coroutines.withContext(Dispatchers.IO) {
                        before()
                        coreUpdater.downloadCores(context, listOf(core)) { share -> scope.launch { if (coreLoading == core) coreShare = share } }
                    }
                }
            coreLoading = null
            coresVersion++
            r.exceptionOrNull()?.let { logged("Core " + core.coreDisplayName, it) }
            say(core.coreDisplayName + if (r.isSuccess) " is ready" else " did not download. Does the internet work?", ok = r.isSuccess)
        }
    }

    /** A core is being downloaded already: says so, and nothing is started. */
    fun coresBusy(): Boolean {
        if (coreLoading == null && !updatingCores) return false
        say(com.swordfish.lemuroid.app.flint.ui.firelight.fireStillDownloading(coreShare.takeIf { coreLoading != null }), news = false)
        return true
    }

    fun stopScrape() {
        keyJob?.cancel()
        scrapeJob?.cancel()
        activity = null
    }
}

/** One of [games] by chance, not the one it was the [last] time unless there is no other. */
internal fun randomGame(
    games: List<Game>,
    last: Int?,
): Game? = games.filter { it.id != last }.ifEmpty { games }.randomOrNull()
