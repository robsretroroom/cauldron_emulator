package com.swordfish.lemuroid.app.shared.main

import kotlinx.coroutines.launch
import android.app.Activity
import android.content.Context
import android.content.Intent
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.shared.game.BaseGameActivity
import com.swordfish.lemuroid.app.shared.gamecrash.GameCrashActivity
import com.swordfish.lemuroid.app.shared.savesync.SaveSyncWork
import com.swordfish.lemuroid.app.shared.storage.cache.CacheCleanerWork
import com.swordfish.lemuroid.ext.feature.review.ReviewManager
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.delay

private fun Intent.serializableExtraOrNull(key: String): com.swordfish.lemuroid.lib.library.db.entity.Game? =
    runCatching { @Suppress("DEPRECATION") getSerializableExtra(key) as? com.swordfish.lemuroid.lib.library.db.entity.Game }.getOrNull()

class GameLaunchTaskHandler(
    private val reviewManager: ReviewManager,
    private val retrogradeDb: RetrogradeDatabase,
) {
    fun handleGameStart(context: Context) {
        cancelBackgroundWork(context)
    }

    suspend fun handleGameFinish(
        enableRatingFlow: Boolean,
        activity: Activity,
        resultCode: Int,
        data: Intent?,
    ) {
        rescheduleBackgroundWork(activity.applicationContext)
        when (resultCode) {
            Activity.RESULT_OK -> handleSuccessfulGameFinish(activity, enableRatingFlow, data)
            // Cauldron's crash screen: what stopped (the core's own message, or what went wrong), with the game and its core
            BaseGameActivity.RESULT_ERROR ->
                GameCrashActivity.launch(
                    activity,
                    data?.getStringExtra(BaseGameActivity.PLAY_GAME_RESULT_ERROR) ?: "The game stopped",
                    data?.getStringExtra(BaseGameActivity.PLAY_GAME_RESULT_GAME_TITLE),
                    data?.getStringExtra(BaseGameActivity.PLAY_GAME_RESULT_CORE_NAME),
                )
            BaseGameActivity.RESULT_UNEXPECTED_ERROR ->
                GameCrashActivity.launch(
                    activity,
                    "Game crashed: " + (data?.getStringExtra(BaseGameActivity.PLAY_GAME_RESULT_ERROR) ?: "unknown error"),
                    data?.getStringExtra(BaseGameActivity.PLAY_GAME_RESULT_GAME_TITLE),
                    data?.getStringExtra(BaseGameActivity.PLAY_GAME_RESULT_CORE_NAME),
                )
        }
    }

    private fun cancelBackgroundWork(context: Context) {
        SaveSyncWork.cancelAutoWork(context)
        SaveSyncWork.cancelManualWork(context)
        CacheCleanerWork.cancelCleanCacheLRU(context)
    }

    private fun rescheduleBackgroundWork(context: Context) {
        // Let's slightly delay the sync. Maybe the user wants to play another game.
        SaveSyncWork.enqueueAutoWork(context, 5)
        CacheCleanerWork.enqueueCleanCacheLRU(context)
    }

    private suspend fun handleSuccessfulGameFinish(
        activity: Activity,
        enableRatingFlow: Boolean,
        data: Intent?,
    ) {
        val duration =
            data?.extras?.getLong(BaseGameActivity.PLAY_GAME_RESULT_SESSION_DURATION)
                ?: 0L
        // Cauldron: minutes played per game, for the library and the Continue card
        (data?.serializableExtraOrNull(BaseGameActivity.PLAY_GAME_RESULT_GAME))?.let { g ->
            com.swordfish.lemuroid.app.flint.FlintPrefs.addPlayTime(activity.applicationContext, g.id, duration)
        }
        val game = data?.extras?.getSerializable(BaseGameActivity.PLAY_GAME_RESULT_GAME) as Game

        updateGamePlayedTimestamp(game)
        // Cauldron: the game's saves into Hearth/Saves/<system>/ after every game, when Cauldron has the Hearth folder
        val ctx = activity.applicationContext
        kotlinx.coroutines.GlobalScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { com.swordfish.lemuroid.app.flint.SuiteFolder.backUp(ctx, game) }
        }
        if (enableRatingFlow) {
            displayReviewRequest(activity, duration)
        }
    }

    private suspend fun displayReviewRequest(
        activity: Activity,
        durationMillis: Long,
    ) {
        delay(500)
        reviewManager.launchReviewFlow(activity, durationMillis)
    }

    private suspend fun updateGamePlayedTimestamp(game: Game) {
        retrogradeDb.gameDao().update(game.copy(lastPlayedAt = System.currentTimeMillis()))
    }
}
