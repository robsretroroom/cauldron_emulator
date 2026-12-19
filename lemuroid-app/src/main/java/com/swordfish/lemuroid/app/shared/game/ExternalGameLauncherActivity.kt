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
import com.swordfish.lemuroid.app.tv.channel.ChannelUpdateWork
import com.swordfish.lemuroid.app.tv.shared.TVHelper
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Cauldron: Hearth starts a game with action app.hearth.flint.PLAY and the file's path in "path".
        // The screen opens on Hearth's own Starting picture and hands over to Cauldron's.
        val hearthPath = if (intent.action == HEARTH_PLAY || intent.action == HEARTH_PLAY_OLD) intent.getStringExtra("path") else null
        com.swordfish.lemuroid.app.flint.FlintPrefs.setFromHearth(applicationContext, hearthPath != null)
        if (hearthPath != null) startTitle.value = android.net.Uri.decode(hearthPath).substringAfterLast('/').substringBeforeLast('.')
        setContent {
            com.swordfish.lemuroid.app.flint.ui.FlintTheme {
                com.swordfish.lemuroid.app.flint.ui.StartingScreen(startTitle.value, null, fromHearth = hearthPath != null, showBar = true)
            }
        }
        if (savedInstanceState == null) {
            val gameId = if (hearthPath != null) null else intent.data?.pathSegments?.let { it[it.size - 1].toInt() }!!

            lifecycleScope.launch {
                loadingState.value = true
                try {
                    if (hearthPath != null) loadGameByPath(hearthPath) else loadGame(gameId!!)
                } catch (e: Throwable) {
                    displayErrorMessage()
                }
                loadingState.value = false
            }


        }
    }

    private suspend fun loadGame(gameId: Int) {
        waitPendingOperations()

        val game =
            retrogradeDatabase.gameDao().selectById(gameId)
                ?: throw IllegalArgumentException("Game not found: $gameId")

        startTitle.value = game.customName ?: game.title
        delay(animationDuration().toLong())

        val gameLaunchSuccessful =
            gameLauncher.launchGameAsync(
                this,
                game,
                true,
                TVHelper.isTV(applicationContext),
            )

        if (!gameLaunchSuccessful) {
            finish()
        }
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
            return
        }
        startTitle.value = game.customName ?: game.title
        val wait = 1300L - (System.currentTimeMillis() - startedAt)
        if (wait > 0) delay(wait)
        val ok = gameLauncher.launchGameAsync(this, game, true, false)
        if (!ok) finish()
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
                val isLeanback = data?.extras?.getBoolean(BaseGameActivity.PLAY_GAME_RESULT_LEANBACK) == true

                GlobalScope.safeLaunch {
                    if (isLeanback) {
                        ChannelUpdateWork.enqueue(applicationContext)
                    }
                    gameLaunchTaskHandler.handleGameFinish(false, this@ExternalGameLauncherActivity, resultCode, data)
                    finish()
                }
            }
        }
    }
}
