package com.swordfish.lemuroid.app.flint

import android.content.Context
import com.swordfish.lemuroid.lib.library.db.entity.Game
import java.io.File

/**
 * Which games are new: only those get their artwork and details by themselves. A game counts as known once a search for it
 * is done (or nothing is to be searched for), by its file, for good: a card that was away for a while brings no new games. With the
 * update to kit 32 every game that is there is known, so the update starts no search.
 */
object NewGames {
    private fun file(ctx: Context) = File(ctx.filesDir, "cauldron_known_games.txt")

    @Synchronized
    private fun known(ctx: Context): Set<String> = runCatching { file(ctx).readLines().filter { it.isNotBlank() }.toSet() }.getOrDefault(emptySet())

    /** At the start: the first time after the update everything that is there is known. During the first setup nothing is. */
    @Synchronized
    fun start(
        ctx: Context,
        games: List<Game>,
        setupDone: Boolean,
    ) {
        if (!file(ctx).exists() && setupDone) add(ctx, games)
    }

    /** The first setup is done: from here on it is noted which games were searched for. */
    @Synchronized
    fun begin(ctx: Context) {
        if (!file(ctx).exists()) add(ctx, emptyList())
    }

    fun of(
        ctx: Context,
        games: List<Game>,
    ): List<Game> = known(ctx).let { k -> games.filter { it.fileUri !in k } }

    @Synchronized
    fun add(
        ctx: Context,
        games: List<Game>,
    ) {
        val all = known(ctx) + games.map { it.fileUri }
        runCatching {
            val f = file(ctx)
            val next = File(f.path + ".new")
            next.writeText(all.joinToString("\n"))
            next.renameTo(f)
        }
    }
}
