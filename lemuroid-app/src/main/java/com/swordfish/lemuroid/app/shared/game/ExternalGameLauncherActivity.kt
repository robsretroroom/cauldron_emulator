package com.swordfish.lemuroid.app.shared.game

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import android.view.View
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.shared.ImmersiveActivity
import com.swordfish.lemuroid.app.shared.library.PendingOperationsMonitor
import com.swordfish.lemuroid.app.shared.main.GameLaunchTaskHandler
import com.swordfish.lemuroid.app.utils.android.displayErrorDialog
import com.swordfish.lemuroid.common.animationDuration
import com.swordfish.lemuroid.common.coroutines.launchOnState
import com.swordfish.lemuroid.common.coroutines.safeLaunch
import com.swordfish.lemuroid.common.longAnimationDuration
import com.swordfish.lemuroid.lib.core.CoresSelection
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * This activity is used as an entry point when launching games from external shortcuts. This activity
 * still runs in the main process so it can peek into background job status and wait for them to
 * complete.
 */
@OptIn(FlowPreview::class)
class ExternalGameLauncherActivity : ImmersiveActivity() {
    companion object {
        const val HEARTH_PLAY = "app.hearth.cauldron.PLAY"

        /** The action Hearth used while the emulator was called Cauldron. Still accepted. */
        const val HEARTH_PLAY_OLD = "app.hearth.flint.PLAY"

        private const val KEY_LAUNCHED = "cauldron_launched"

        /** The screen that is starting a game now, so a second start from Hearth starts nothing. */
        private var current: java.lang.ref.WeakReference<ExternalGameLauncherActivity>? = null
    }

    @Inject
    lateinit var retrogradeDatabase: RetrogradeDatabase

    @Inject
    lateinit var gameLaunchTaskHandler: GameLaunchTaskHandler

    @Inject
    lateinit var coresSelection: CoresSelection

    @Inject
    lateinit var gameLauncher: GameLauncher

    private val loadingState = MutableStateFlow(true)
    private val startTitle = androidx.compose.runtime.mutableStateOf("")
    private val startedAt = System.currentTimeMillis()

    /**
     * The game was handed the screen: once it has drawn over this screen (this screen stopped), or ended, this
     * see-through screen draws nothing, so the way back to Hearth shows Hearth at once and never Starting again.
     */
    private val gone = androidx.compose.runtime.mutableStateOf(false)
    private var launched = false

    /** Which game this screen starts: Hearth's path, or the game's address when the start comes from elsewhere. */
    private var gameKey: String? = null

    /** The path Hearth sent (a start from Hearth), for [com.swordfish.lemuroid.app.flint.RunningGame]. */
    internal var hearthPath: String? = null

    /** How loud Hearth's sounds are (its "hearthVolume", 0 to 100, 0 silent), or null when it sent none. */
    private var hearthVolume: Int? = null

    /** The start comes from Roost, the lockscreen: its card in place of Hearth's Starting picture and the pot. */
    private var roost: com.swordfish.lemuroid.app.flint.RoostStart? = null

    /** A game is still open and another one is asked for: the question, then saving (board "Game still running"). */
    private val still = androidx.compose.runtime.mutableStateOf<com.swordfish.lemuroid.app.flint.ui.StillRunning?>(null)

    private val keyRouter by lazy {
        com.swordfish.lemuroid.app.flint.KeyRouter(this) { if (still.value !is com.swordfish.lemuroid.app.flint.ui.StillRunning.Saving) backToHearth() }
    }

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        val q = still.value ?: return super.dispatchKeyEvent(event)
        // while saving, no button does anything: closing before the save is written could lose progress
        if (q is com.swordfish.lemuroid.app.flint.ui.StillRunning.Saving) return true
        return keyRouter.handle(event) { super.dispatchKeyEvent(it) } ?: super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        gameKey = intent.getStringExtra("path") ?: intent.dataString
        // An older Starting screen is still there (still loading, or showing a message): the same game started again
        // (A pressed twice) starts nothing more; another game closes the old screen and starts. Once the old screen
        // has handed its game over, or the game is on screen, a new start goes on as before.
        val other = current?.get()
        if (savedInstanceState == null && other != null && !other.isFinishing && !other.gone.value) {
            if (other.launched || other.gameKey == gameKey) {
                // started from Roost once more: the old screen answers if it still has to, else what it shows is seen at once
                if (roostOf(intent) != null && (other.roost == null || com.swordfish.lemuroid.app.flint.RoostStart.told(applicationContext))) {
                    com.swordfish.lemuroid.app.flint.RoostStart.begin(applicationContext)
                    com.swordfish.lemuroid.app.flint.RoostStart.tell(applicationContext)
                }
                finish()
                overridePendingTransition(0, 0)
                return
            }
            other.finish()
        }
        current = java.lang.ref.WeakReference(this)
        // Android closed Cauldron while the game ran and makes this screen again to hand it the game's end: no Starting
        launched = savedInstanceState?.getBoolean(KEY_LAUNCHED) == true
        gone.value = launched

        // Cauldron: Hearth starts a game with action app.hearth.cauldron.PLAY and the file's path in "path".
        // The screen opens on Hearth's own Starting picture and hands over to Cauldron's.
        val hearthPath = if (intent.action == HEARTH_PLAY || intent.action == HEARTH_PLAY_OLD) intent.getStringExtra("path") else null
        this.hearthPath = hearthPath
        roost = roostOf(intent)
        if (roost != null && savedInstanceState == null) com.swordfish.lemuroid.app.flint.RoostStart.begin(applicationContext)
        // Hearth sends every value as text; a number is understood too
        @Suppress("DEPRECATION")
        hearthVolume = if (hearthPath == null) null else intent.extras?.get("hearthVolume")?.toString()?.trim()?.toIntOrNull()?.coerceIn(0, 100)
        // before anything here makes a sound: as loud as Hearth, also with Match Hearth off
        if (hearthPath != null) com.swordfish.lemuroid.app.flint.Sounds.forHearthsGame(hearthVolume) else com.swordfish.lemuroid.app.flint.Sounds.forLibrary()
        val gameId = if (hearthPath != null) null else intent.data?.pathSegments?.lastOrNull()?.toIntOrNull()
        // the first frame must look exactly like Hearth's Starting screen, so the title is Hearth's when it sends one,
        // otherwise the file name without its tags, and it does not change afterwards
        if (hearthPath != null) {
            startTitle.value = intent.getStringExtra("title")?.takeIf { it.isNotBlank() }
                ?: com.swordfish.lemuroid.app.flint.Meta.cleanTitle(android.net.Uri.decode(hearthPath).substringAfterLast('/').substringBeforeLast('.'))
        }
        // Hearth's colors for the starting screen, here and in the game's own loading screen (another process). Kept in
        // memory at once for the first frame; written to disk before the game starts ([saveHandover]), not before the frame.
        val colors =
            if (hearthPath == null) {
                null
            } else {
                listOf("hearthBg", "hearthText", "hearthSub", "hearthAccent", "hearthDark").map { intent.getStringExtra(it) ?: "" }
                    .let { if (it.all { c -> c.isNotBlank() }) it else emptyList() }
            }
        // A game is still open (decided before the first frame, so Starting is never drawn then). The same game: it
        // simply carries on, this screen closes without drawing anything. Another game: the question.
        val open = if (savedInstanceState == null) com.swordfish.lemuroid.app.flint.RunningGame.open(applicationContext) else null
        if (open != null && com.swordfish.lemuroid.app.flint.RunningGame.isSame(open, hearthPath, gameId)) {
            if (open.taskId != taskId) com.swordfish.lemuroid.app.flint.RunningGame.bringToFront(this, open.taskId)
            // no card this time: Roost's goes once the game has had a moment to come to the front
            android.os.Handler(mainLooper).postDelayed({ tellRoost() }, 300)
            finish()
            overridePendingTransition(0, 0)
            return
        }
        if (open != null) {
            still.value = com.swordfish.lemuroid.app.flint.ui.StillRunning.Ask(open.title)
        } else if (!launched) {
            handover(hearthPath != null, colors).apply()
        }
        // the whole screen from the first frame, behind the bars and the camera too: nothing of Hearth shows through
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        // the bars hidden before the first frame too, not only once the screen has the focus (the clock flashed)
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
        hideSystemUI()
        setContent {
            val q = still.value
            if (q != null) {
                com.swordfish.lemuroid.app.flint.ui.FlintTheme(hearth = true) {
                    com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.ProvideFire {
                        com.swordfish.lemuroid.app.flint.ui.HearthScale {
                            com.swordfish.lemuroid.app.flint.ui.StillRunningScreen(q, startTitle.value.ifBlank { "the new game" }, onStart = { switchGame(gameId, colors) }, onBack = { backToHearth() })
                        }
                    }
                }
            } else if (!gone.value) {
                com.swordfish.lemuroid.app.flint.ui.FlintTheme(hearth = true) {
                    com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.ProvideFire {
                        com.swordfish.lemuroid.app.flint.ui.HearthScale {
                            val r = roost
                            if (r != null) {
                                com.swordfish.lemuroid.app.flint.ui.RoostStartingScreen(r, startTitle.value)
                            } else {
                                com.swordfish.lemuroid.app.flint.ui.StartingScreen(startTitle.value, null, fromHearth = hearthPath != null, showBar = true)
                            }
                        }
                    }
                }
            }
        }
        // Cauldron's answer to Hearth's launch plays as the handover animation starts; it only starts loading here
        com.swordfish.lemuroid.app.flint.Sounds.init(applicationContext)
        if (savedInstanceState == null && open == null) beginLoading(gameId, colors)
        // the question has to be seen: Roost's card would hide it. As the game's card: told once Android's change to this window is over
        if (open != null) {
            window.decorView.postOnAnimation {
                window.decorView.postOnAnimation {
                    lifecycleScope.launch {
                        kotlinx.coroutines.withTimeoutOrNull(com.swordfish.lemuroid.app.flint.ui.ENTER_MS) { entered.await() }
                        tellRoost()
                    }
                }
            }
        }
    }

    private fun roostOf(intent: Intent) =
        if ((intent.action == HEARTH_PLAY || intent.action == HEARTH_PLAY_OLD) && intent.getStringExtra("path") != null) com.swordfish.lemuroid.app.flint.RoostStart.of(intent) else null

    /** Roost's card may go, when the game's screen hasn't said so already: there is something else to see. */
    private fun tellRoost() {
        if (roost != null) com.swordfish.lemuroid.app.flint.RoostStart.tell(applicationContext)
    }

    private fun beginLoading(
        gameId: Int?,
        colors: List<String>?,
    ) {
        val path = hearthPath
        lifecycleScope.launch {
            loadingState.value = true
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { handover(path != null, colors).commit() }
            try {
                if (path != null) loadGameByPath(path) else loadGame(gameId!!)
            } catch (e: Throwable) {
                displayErrorMessage()
            }
            loadingState.value = false
        }
    }

    /**
     * Start in the question: save the open game, close it only once the save is written and its part of Cauldron has
     * closed, then the new game's normal Starting screen. If the save fails, the old game stays open as it was.
     */
    private fun switchGame(
        gameId: Int?,
        colors: List<String>?,
    ) {
        val q = still.value as? com.swordfish.lemuroid.app.flint.ui.StillRunning.Ask ?: return
        still.value = com.swordfish.lemuroid.app.flint.ui.StillRunning.Saving(q.title)
        lifecycleScope.launch {
            if (com.swordfish.lemuroid.app.flint.SwitchGame.saveAndClose(applicationContext)) {
                handover(hearthPath != null, colors).apply()
                still.value = null
                beginLoading(gameId, colors)
            } else {
                still.value = com.swordfish.lemuroid.app.flint.ui.StillRunning.Failed(q.title)
            }
        }
    }

    /**
     * Cancel, B and OK: back to Hearth, the open game stays as it was. When the game runs in this task, closing only this
     * screen would show it: the whole task goes to the back first, so the game neither shows nor runs for a moment.
     */
    private fun backToHearth() {
        moveTaskToBack(true)
        finish()
        overridePendingTransition(0, 0)
    }

    /** What the game part reads of the handover: from Hearth or not, Hearth's colors, the title and the volume. */
    private fun handover(
        fromHearth: Boolean,
        colors: List<String>?,
    ): android.content.SharedPreferences.Editor =
        com.swordfish.lemuroid.app.flint.FlintPrefs.p(applicationContext).edit().apply {
            putBoolean("flint_from_hearth", fromHearth)
            if (colors != null) putString("cauldron_hearth_colors", colors.joinToString("|"))
            if (fromHearth) putString("cauldron_hearth_title", startTitle.value)
            // for the pause menu, in the game's own process
            if (fromHearth) putInt("cauldron_hearth_volume", hearthVolume ?: -1)
            putString(com.swordfish.lemuroid.app.flint.RoostStart.KEY, roost?.text())
            // always a change, so the write to disk really happens before the game part reads it
            putLong("cauldron_handover_at", System.currentTimeMillis())
        }

    /**
     * A start from Hearth runs in a task of its own (taskAffinity "<package>.play"), so Cauldron's library is never right
     * behind this see-through screen. In the recent apps that task shows the game's title, beside the library's card.
     */
    private fun nameTask() {
        // the label alone, with the constructor that every Android version from 12 on has (the Builder needs 13)
        @Suppress("DEPRECATION")
        if (startTitle.value.isNotBlank()) setTaskDescription(android.app.ActivityManager.TaskDescription(startTitle.value))
    }

    /** "Restart now" in the pause menu: the game has saved and closed. Starting again, not Hearth, until it is back. */
    private fun startAgain(
        game: com.swordfish.lemuroid.lib.library.db.entity.Game,
        resultCode: Int,
        data: Intent?,
    ) {
        if (startTitle.value.isBlank()) startTitle.value = game.customName ?: game.title
        launched = false
        gone.value = false
        com.swordfish.lemuroid.app.flint.GameStarting.gameEnded()
        com.swordfish.lemuroid.app.flint.RunningGame.clear(applicationContext)
        lifecycleScope.launch {
            runCatching { gameLaunchTaskHandler.handleGameFinish(false, this@ExternalGameLauncherActivity, resultCode, data) }
            val closed = com.swordfish.lemuroid.app.flint.GameStarting.waitUntilClosed(applicationContext)
            if (!isFinishing) started(closed && gameLauncher.launchGameAsync(this@ExternalGameLauncherActivity, game, true))
        }
    }

    /** The game takes the screen from here: see [gone]. */
    private fun started(ok: Boolean) {
        if (ok) {
            launched = true
        } else {
            tellRoost()
            finish()
        }
    }

    override fun onStop() {
        super.onStop()
        if (launched) {
            gone.value = true
            com.swordfish.lemuroid.app.flint.GameStarting.end()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_LAUNCHED, launched)
    }

    override fun onDestroy() {
        if (current?.get() === this) current = null
        super.onDestroy()
    }

    private suspend fun loadGame(gameId: Int) {
        waitPendingOperations()

        val game =
            retrogradeDatabase.gameDao().selectById(gameId)
                ?: throw IllegalArgumentException("Game not found: $gameId")

        startTitle.value = game.customName ?: game.title
        nameTask()
        delay(animationDuration().toLong())

        com.swordfish.lemuroid.app.flint.GameStarting.waitForEndingGame(applicationContext)
        if (!isFinishing) started(gameLauncher.launchGameAsync(this, game, true))
    }

    /** Finds the game Hearth asks for by its file path. Cauldron's library must contain the same folder (Hearth/roms). */
    private suspend fun loadGameByPath(path: String) {
        waitPendingOperations()
        var game = findByPath(path)
        if (game == null) {
            // maybe the game is new: scan once and look again
            com.swordfish.lemuroid.app.shared.library.LibraryIndexScheduler.scheduleLibrarySync(applicationContext)
            delay(1500)
            waitPendingOperations()
            game = findByPath(path)
        }
        if (game == null) {
            displayErrorDialog(
                "Cauldron has not found this game. Open Cauldron once, choose Hearth/roms as the ROM folder and let it scan.",
                getString(R.string.ok),
            ) { finish() }
            tellRoost()
            return
        }
        val wait = 1300L - (System.currentTimeMillis() - startedAt)
        // the time is for the animation from Hearth's picture to the pot, which a start from Roost doesn't have
        if (wait > 0 && roost == null) delay(wait)
        nameTask()
        com.swordfish.lemuroid.app.flint.GameStarting.waitForEndingGame(applicationContext)
        if (!isFinishing) started(gameLauncher.launchGameAsync(this, game, true))
    }

    private suspend fun findByPath(path: String): com.swordfish.lemuroid.lib.library.db.entity.Game? {
        val clean = path.trimEnd('/')
        val volumeAndRel =
            when {
                clean.startsWith("/storage/emulated/0/") -> "primary:" + clean.removePrefix("/storage/emulated/0/")
                clean.startsWith("/sdcard/") -> "primary:" + clean.removePrefix("/sdcard/")
                clean.startsWith("/storage/") -> clean.removePrefix("/storage/").let { it.substringBefore('/') + ":" + it.substringAfter('/') }
                else -> clean
            }
        val name = clean.substringAfterLast('/')
        val all = retrogradeDatabase.gameDao().flintAll()
        return all.firstOrNull { android.net.Uri.decode(it.fileUri).endsWith(volumeAndRel) }
            ?: all.firstOrNull { android.net.Uri.decode(it.fileUri).endsWith("/" + name) || it.fileName == name }
    }

    private suspend fun waitPendingOperations() {
        getLoadingLiveData()
            .filter { !it }
            .first()
    }

    private fun displayErrorMessage() {
        displayErrorDialog(R.string.game_loader_error_load_game, R.string.ok) { finish() }
        tellRoost()
    }

    private fun getLoadingLiveData(): Flow<Boolean> {
        return PendingOperationsMonitor(applicationContext).anyOperationInProgress()
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        when (requestCode) {
            BaseGameActivity.REQUEST_PLAY_GAME -> {
                val again = BaseGameActivity.gameToStartAgain(resultCode, data)
                if (again != null) {
                    startAgain(again, resultCode, data)
                    return
                }
                // it ended before its card stood on the screen: the crash screen has to be seen
                tellRoost()
                // the game has ended: Hearth shows at once (the crash screen still comes, as its own screen)
                gone.value = true
                com.swordfish.lemuroid.app.flint.GameStarting.gameEnded()
                com.swordfish.lemuroid.app.flint.RunningGame.clear(applicationContext)
                GlobalScope.safeLaunch {
                    gameLaunchTaskHandler.handleGameFinish(false, this@ExternalGameLauncherActivity, resultCode, data)
                    finish()
                }
            }
        }
    }
}
