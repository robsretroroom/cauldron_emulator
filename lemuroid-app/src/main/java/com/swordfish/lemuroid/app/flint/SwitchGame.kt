package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.swordfish.lemuroid.app.shared.game.GameProcessLock
import kotlinx.coroutines.delay

/**
 * "Zelda is still running. Save and close it, and start Mario?": Cauldron's first screen (main process) asks the open
 * game (its own process, ":game") to save and close, and waits until the save is really written and the game's part of
 * Cauldron has closed. Only then may the new game start; if the save fails, the old game stays open as it was.
 */
object SwitchGame {
    private const val KEY = "cauldron_switch_result"
    private const val LIMIT = 20_000L

    fun action(ctx: Context) = ctx.packageName + ".SAVE_AND_CLOSE"

    /** True once the open game has saved and closed; false if it couldn't save (it then stays open) or didn't answer. */
    suspend fun saveAndClose(ctx: Context): Boolean {
        val app = ctx.applicationContext
        val id = SystemClock.elapsedRealtimeNanos().toString()
        // no clearing first: each request has its own id, and an older answer never matches it
        app.sendBroadcast(Intent(action(app)).setPackage(app.packageName).putExtra(EXTRA_ID, id))
        val until = SystemClock.elapsedRealtime() + LIMIT
        var saved = false
        while (SystemClock.elapsedRealtime() < until) {
            when (FlintPrefs.p(app).getString(KEY, null)) {
                "$id:failed" -> return false
                "$id:saved" -> saved = true
            }
            // the save is written and the game's part of Cauldron has closed: the new game can start, with no
            // "Please close the current game"
            if (saved && !GameProcessLock.isHeldByAnotherProcess(app)) return true
            delay(100)
        }
        return false
    }

    /** The game's answer, from its own process. */
    fun report(
        ctx: Context,
        id: String,
        ok: Boolean,
    ) {
        FlintPrefs.p(ctx).edit().putString(KEY, "$id:${if (ok) "saved" else "failed"}").commit()
    }

    const val EXTRA_ID = "id"
}
