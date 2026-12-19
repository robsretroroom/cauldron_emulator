package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.net.Uri
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/** Details of a game from the scrapers. Lemuroid's database has no room for them, so Cauldron keeps them in its own file. */
data class GameDetails(
    val released: String? = null,
    val genre: String? = null,
    val developer: String? = null,
    val publisher: String? = null,
    val summary: String? = null,
) {
    fun year(): String? = released?.let { Regex("(19|20)\\d\\d").find(it)?.value }
}

object Meta {
    /** The short system names the scrapers know (the same as Hearth's). */
    fun scraperSystem(systemId: String): String? {
        val id = SystemID.values().firstOrNull { it.dbname == systemId } ?: return null
        return when (id) {
            SystemID.NES -> "nes"
            SystemID.SNES -> "snes"
            SystemID.GENESIS -> "md"
            SystemID.GB -> "gb"
            SystemID.GBC -> "gbc"
            SystemID.GBA -> "gba"
            SystemID.N64 -> "n64"
            SystemID.SMS -> "sms"
            SystemID.PSP -> "psp"
            SystemID.NDS -> "nds"
            SystemID.GG -> "gg"
            SystemID.ATARI2600 -> "a2600"
            SystemID.PSX -> "psx"
            SystemID.FBNEO -> "arcade"
            SystemID.MAME2003PLUS -> "arcade"
            SystemID.PC_ENGINE -> "pce"
            SystemID.LYNX -> "lynx"
            SystemID.ATARI7800 -> "a7800"
            SystemID.SEGACD -> "scd"
            SystemID.NGP -> "ngp"
            SystemID.NGC -> "ngp"
            SystemID.WS -> "ws"
            SystemID.WSC -> "ws"
            SystemID.DOS -> "dos"
            SystemID.NINTENDO_3DS -> "n3ds"
            SystemID.DREAMCAST -> "dc"
            SystemID.SATURN -> "saturn"
            SystemID.SEGA32X -> "32x"
        }
    }

    /** "Chrono Trigger (USA) [!]" becomes "Chrono Trigger", which the search of most scrapers handles better. */
    fun cleanTitle(title: String): String = title.replace(Regex("\\s*[\\(\\[][^\\)\\]]*[\\)\\]]"), "").trim().ifBlank { title }

    private var cache: MutableMap<String, GameDetails>? = null

    private fun file(ctx: Context) = File(ctx.filesDir, "flint_details.json")

    @Synchronized
    private fun load(ctx: Context): MutableMap<String, GameDetails> {
        cache?.let { return it }
        val map = HashMap<String, GameDetails>()
        runCatching {
            val f = file(ctx)
            if (f.exists()) {
                val root = JSONObject(f.readText())
                root.keys().forEach { k ->
                    val o = root.getJSONObject(k)
                    fun s(n: String) = o.optString(n, "").ifBlank { null }
                    map[k] = GameDetails(s("released"), s("genre"), s("developer"), s("publisher"), s("summary"))
                }
            }
        }
        cache = map
        return map
    }

    @Synchronized
    private fun store(ctx: Context) {
        val map = cache ?: return
        val root = JSONObject()
        map.forEach { (k, d) ->
            root.put(
                k,
                JSONObject().apply {
                    d.released?.let { put("released", it) }
                    d.genre?.let { put("genre", it) }
                    d.developer?.let { put("developer", it) }
                    d.publisher?.let { put("publisher", it) }
                    d.summary?.let { put("summary", it) }
                },
            )
        }
        runCatching { file(ctx).writeText(root.toString()) }
    }

    private fun keyOf(game: Game) = game.fileUri

    fun details(
        ctx: Context,
        game: Game,
    ): GameDetails? = load(ctx)[keyOf(game)]

    fun setDetails(
        ctx: Context,
        game: Game,
        d: GameDetails,
    ) {
        load(ctx)[keyOf(game)] = d
        store(ctx)
    }

    fun coversDir(ctx: Context) = File(ctx.filesDir, "flint_covers").apply { mkdirs() }

    /** Keys of the scrapers that can be used now (Libretro needs none). */
    fun usableScrapers(ctx: Context): List<Scraper> =
        FlintPrefs.scraperOrder(ctx)
            .mapNotNull { n -> Scrapers.all.firstOrNull { it.name == n } }
            .filter { !it.needsKey() || FlintPrefs.key(ctx, it.name).isNotBlank() }

    fun scrapeGame(game: Game): ScrapeGame = ScrapeGame(cleanTitle(game.displayName()), Uri.decode(game.fileName))

    /** Cover candidates from every usable scraper, in the chosen order. Errors of single sources are skipped. */
    suspend fun coverCandidates(
        ctx: Context,
        game: Game,
    ): List<CoverCandidate> =
        withContext(Dispatchers.IO) {
            val g = scrapeGame(game)
            val sys = scraperSystem(game.systemId)
            usableScrapers(ctx).flatMap { s ->
                runCatching { s.searchFor(g, sys, FlintPrefs.coverRatio(ctx), FlintPrefs.key(ctx, s.name)).take(10) }.getOrDefault(emptyList())
            }
        }

    /** Downloads [url] as the game's cover and stores it in Lemuroid's database as its custom cover. */
    suspend fun setCover(
        ctx: Context,
        db: RetrogradeDatabase,
        game: Game,
        url: String,
    ): Game =
        withContext(Dispatchers.IO) {
            val dest = File(coversDir(ctx), "${game.id}_${System.currentTimeMillis()}.img")
            Net.download(url, dest)
            // drop older covers of the same game
            coversDir(ctx).listFiles()?.filter { it.name.startsWith("${game.id}_") && it != dest }?.forEach { it.delete() }
            val updated = game.copy(customCoverUri = Uri.fromFile(dest).toString())
            db.gameDao().update(updated)
            updated
        }

    /** The first details any usable source has, in the chosen order. */
    suspend fun fetchDetails(
        ctx: Context,
        game: Game,
    ): GameDetails? =
        withContext(Dispatchers.IO) {
            val g = scrapeGame(game)
            val sys = scraperSystem(game.systemId)
            for (s in usableScrapers(ctx)) {
                val key = FlintPrefs.key(ctx, s.name)
                val info =
                    runCatching {
                        when (s) {
                            Scrapers.TheGamesDb -> Scrapers.TheGamesDb.details(g.title, key)
                            Scrapers.Igdb -> Scrapers.Igdb.details(g.title, key)
                            Scrapers.ScreenScraper -> Scrapers.ScreenScraper.details(g, sys, key)
                            else -> null
                        }
                    }.getOrNull() ?: continue
                return@withContext GameDetails(info.released, info.genre, info.developer, info.publisher, info.summary)
            }
            null
        }

    /**
     * Fills in covers and details. With [replace] off, games that already have a Cauldron cover or details keep them.
     * Returns how many games got something new.
     */
    suspend fun scrapeAll(
        ctx: Context,
        db: RetrogradeDatabase,
        games: List<Game>,
        replace: Boolean,
        progress: (Int, Int) -> Unit,
    ): Int {
        var changed = 0
        games.forEachIndexed { i, game ->
            progress(i + 1, games.size)
            var got = false
            if (replace || game.customCoverUri == null) {
                val first = coverCandidates(ctx, game).firstOrNull()
                if (first != null) {
                    runCatching { setCover(ctx, db, game, first.url) }.onSuccess { got = true }
                }
            }
            if (replace || details(ctx, game) == null) {
                fetchDetails(ctx, game)?.let {
                    setDetails(ctx, game, it)
                    got = true
                }
            }
            if (got) changed++
        }
        return changed
    }
}
