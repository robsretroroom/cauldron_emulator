package com.swordfish.lemuroid.app.flint

import android.os.SystemClock

/**
 * A game is on its way: from the press that starts it until the game has drawn and the screen that started it has
 * stopped, or the game has ended. Meanwhile the library (or Cauldron's Starting screen) is still on screen, as Android
 * shows no launch window for the game; a second press, or any other button, must do nothing, and the game must not
 * start twice. Only the main process asks; after [LIMIT] a start that never arrived no longer holds anything up.
 */
object GameStarting {
    private const val LIMIT = 20_000L

    @Volatile private var since = 0L

    /** True while a game is on its way. */
    val active: Boolean
        get() = since != 0L && SystemClock.elapsedRealtime() - since < LIMIT

    /** The same for what is drawn: the sign for running work goes while a game starts. Ask [active] as well, which also knows a start that never arrived. */
    val seen = androidx.compose.runtime.mutableStateOf(false)

    /** Marks a start; false if one is already on its way, and then nothing must be started. */
    @Synchronized
    fun begin(): Boolean {
        if (active) return false
        since = SystemClock.elapsedRealtime()
        seen.value = true
        return true
    }

    /** The game has drawn (the screen that started it stopped), ended, or could not start. */
    fun end() {
        since = 0L
        seen.value = false
    }

    @Volatile private var endedAt = 0L

    /** A game ended less than [ENDING] ago: its part of Cauldron may still be closing. */
    fun justEnded(): Boolean = endedAt != 0L && SystemClock.elapsedRealtime() - endedAt < ENDING

    /** A game has ended: its own part of Cauldron (":game") still lives on for a moment and closes by itself. */
    fun gameEnded() {
        endedAt = SystemClock.elapsedRealtime()
        end()
    }

    /**
     * Before a start: if a game ended only just now and its part of Cauldron is still closing, wait for it, up to
     * [ENDING] after its end, instead of taking it for a game that is still open. A game still open stays open.
     */
    suspend fun waitForEndingGame(context: android.content.Context) {
        val until = endedAt + ENDING
        while (SystemClock.elapsedRealtime() < until &&
            com.swordfish.lemuroid.app.shared.game.GameProcessLock.isHeldByAnotherProcess(context)
        ) {
            kotlinx.coroutines.delay(100)
        }
    }

    /** Before the same game starts again: true once its part of Cauldron has really closed, false if it doesn't within [CLOSING]. */
    suspend fun waitUntilClosed(context: android.content.Context): Boolean {
        val until = SystemClock.elapsedRealtime() + CLOSING
        while (com.swordfish.lemuroid.app.shared.game.GameProcessLock.isHeldByAnotherProcess(context)) {
            if (SystemClock.elapsedRealtime() >= until) return false
            kotlinx.coroutines.delay(100)
        }
        return true
    }

    private const val ENDING = 3_000L
    private const val CLOSING = 10_000L
}
