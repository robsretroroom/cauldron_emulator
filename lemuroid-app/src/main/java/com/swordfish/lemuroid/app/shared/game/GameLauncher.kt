package com.swordfish.lemuroid.app.shared.game

import android.app.Activity
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.shared.main.GameLaunchTaskHandler
import com.swordfish.lemuroid.common.displayToast
import com.swordfish.lemuroid.lib.core.CoresSelection
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

class GameLauncher(
    private val coresSelection: CoresSelection,
    private val gameLaunchTaskHandler: GameLaunchTaskHandler,
) {
    @OptIn(DelicateCoroutinesApi::class)
    fun launchGameAsync(
        activity: Activity,
        game: Game,
        loadSave: Boolean,
    ): Boolean {
        if (GameProcessLock.isHeldByAnotherProcess(activity.applicationContext)) {
            val open = com.swordfish.lemuroid.app.flint.RunningGame.last(activity.applicationContext)
            // the same game: it simply carries on where it was, in whichever task it runs (one started from Hearth has
            // its own), with no message
            if (open != null && open.id == game.id && com.swordfish.lemuroid.app.flint.RunningGame.bringToFront(activity, open.taskId)) return false
            // another game, started in the library: the window from the board "Game still running", over the dimmed library
            if (activity is com.swordfish.lemuroid.app.mobile.feature.main.MainActivity) {
                com.swordfish.lemuroid.app.flint.ui.LibrarySwitch.ask(open?.title ?: "", game.customName ?: game.title) {
                    launchGameAsync(activity, game, loadSave)
                }
                return false
            }
            activity.displayToast(R.string.game_process_another_game_running)
            return false
        }
        // the screen that starts it stays until the game has drawn: a second press then starts nothing
        if (!com.swordfish.lemuroid.app.flint.GameStarting.begin()) return false
        // which game is open, and in which task: for a later start from Hearth and for the "game running" notification
        com.swordfish.lemuroid.app.flint.RunningGame.started(
            activity.applicationContext,
            game.id,
            game.customName ?: game.title,
            game.fileName,
            (activity as? ExternalGameLauncherActivity)?.hearthPath,
            activity.taskId,
        )

        GlobalScope.launch {
            try {
                val system = GameSystem.findById(game.systemId)
                val systemDefault = coresSelection.getCoreConfigForSystem(system)
                // Cauldron: a game can use another core than its system (Game settings in the library)
                val override = com.swordfish.lemuroid.app.flint.FlintPrefs.gameCore(activity.applicationContext, game.id)
                val coreConfig = system.systemCoreConfigs.firstOrNull { it.coreID.name == override } ?: systemDefault
                gameLaunchTaskHandler.handleGameStart(activity.applicationContext)
                BaseGameActivity.launchGame(activity, coreConfig, game, loadSave)
            } catch (e: Throwable) {
                // nothing started: the library answers again
                com.swordfish.lemuroid.app.flint.GameStarting.end()
                throw e
            }
        }

        return true
    }
}
