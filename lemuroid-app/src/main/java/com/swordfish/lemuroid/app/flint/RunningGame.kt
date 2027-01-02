package com.swordfish.lemuroid.app.flint

import android.app.ActivityManager
import android.content.Context
import com.swordfish.lemuroid.app.shared.game.GameProcessLock

/**
 * Which game is open in Cauldron, and in which task: written when a game starts (main process), read by Cauldron's
 * first screen before its first frame and by the "game running" notification (the game's own process). A game counts as
 * open only while its part of Cauldron (":game") holds the game lock, so an entry left over after a crash means nothing.
 */
object RunningGame {
    data class Info(
        val id: Int,
        val title: String,
        val file: String,
        val hearthPath: String?,
        val taskId: Int,
    )

    private const val KEY = "cauldron_running_game"

    fun started(
        ctx: Context,
        id: Int,
        title: String,
        file: String,
        hearthPath: String?,
        taskId: Int,
    ) {
        val line = listOf(id.toString(), taskId.toString(), title, file, hearthPath ?: "").joinToString("\u001F")
        FlintPrefs.p(ctx).edit().putString(KEY, line).commit()
    }

    fun clear(ctx: Context) {
        FlintPrefs.p(ctx).edit().remove(KEY).commit()
    }

    /** The game written last, whether or not it still runs. */
    fun last(ctx: Context): Info? {
        val parts = FlintPrefs.p(ctx).getString(KEY, null)?.split('\u001F') ?: return null
        if (parts.size < 5) return null
        return Info(parts[0].toIntOrNull() ?: -1, parts[2], parts[3], parts[4].ifBlank { null }, parts[1].toIntOrNull() ?: -1)
    }

    /**
     * The game that is open now, or null: none is, or the last one has only just ended and its part of Cauldron is still
     * closing ([GameStarting.waitForEndingGame] waits for that). Asked on the main thread before a first frame: one quick
     * look at the lock file.
     */
    fun open(ctx: Context): Info? {
        if (GameStarting.justEnded()) return null
        if (!GameProcessLock.isHeldByAnotherProcess(ctx.applicationContext)) return null
        return last(ctx) ?: Info(-1, "", "", null, -1)
    }

    /** Whether [info] is the game that a start from Hearth ([hearthPath]) or from a shortcut ([gameId]) asks for. */
    fun isSame(
        info: Info,
        hearthPath: String?,
        gameId: Int?,
    ): Boolean {
        if (gameId != null) return info.id == gameId
        if (hearthPath == null) return false
        if (info.hearthPath != null) return info.hearthPath == hearthPath
        // started in the library: the same file, by its name
        val name = hearthPath.substringAfterLast('/')
        return name.isNotBlank() && (info.file == name || android.net.Uri.decode(info.file).substringAfterLast('/') == name)
    }

    /** Brings the task the open game runs in to the front; false if Android doesn't know it any more. */
    fun bringToFront(
        ctx: Context,
        taskId: Int,
    ): Boolean {
        if (taskId < 0) return false
        val am = ctx.getSystemService(ActivityManager::class.java) ?: return false
        val task = am.appTasks.firstOrNull { runCatching { it.taskInfo.taskId == taskId }.getOrDefault(false) } ?: return false
        return runCatching { task.moveToFront() }.isSuccess
    }
}
