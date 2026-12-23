package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.net.Uri
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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

    /** Keys of the scrapers that can be used now (Libretro needs none), in the chosen order. */
    fun usableScrapers(ctx: Context): List<Scraper> =
        FlintPrefs.scraperOrder(ctx)
            .mapNotNull { n -> Scrapers.all.firstOrNull { it.name == n } }
            .filter { usable(ctx, it) }

    fun usable(
        ctx: Context,
        s: Scraper,
    ) = !s.needsKey() || FlintPrefs.key(ctx, s.name).isNotBlank()

    /** As in Hearth: the preferred source first, then (with "Try the other sources" on) every other one that can be tried. */
    fun chain(ctx: Context): List<Scraper> {
        val order = FlintPrefs.scraperOrder(ctx).mapNotNull { n -> Scrapers.all.firstOrNull { it.name == n } }
        if (!FlintPrefs.scraperFallback(ctx)) return order.take(1).filter { usable(ctx, it) }
        return order.filter { usable(ctx, it) }
    }

    /** Hero, logo and wide capsule: SteamGridDB first (it has all three), then the rest of the chain, as in Hearth. */
    fun artChain(ctx: Context): List<Scraper> {
        val first = Scrapers.SteamGridDb
        return (if (usable(ctx, first)) listOf(first) else emptyList()) + chain(ctx).filter { it !== first }
    }

    fun canFetchArt(ctx: Context) = artChain(ctx).isNotEmpty()

    fun scrapeGame(game: Game): ScrapeGame = ScrapeGame(cleanTitle(game.displayName()), Uri.decode(game.fileName))

    /** Covers of one source, for the picker's tab of that source. */
    suspend fun coversFrom(
        ctx: Context,
        game: Game,
        s: Scraper,
    ): Result<List<CoverCandidate>> =
        withContext(Dispatchers.IO) {
            runCatching { s.searchFor(scrapeGame(game), scraperSystem(game.systemId), FlintPrefs.coverRatio(ctx), FlintPrefs.key(ctx, s.name)) }
        }

    /** Wide capsules, backgrounds or logos ([kind] "wide", "hero", "logo") of one source. */
    suspend fun artFrom(
        ctx: Context,
        game: Game,
        s: Scraper,
        kind: String,
    ): Result<List<CoverCandidate>> =
        withContext(Dispatchers.IO) {
            runCatching { s.artCandidates(scrapeGame(game), scraperSystem(game.systemId), FlintPrefs.key(ctx, s.name), kind) }
        }

    /** Cover candidates from every source of the chain. Errors of single sources are skipped. */
    suspend fun coverCandidates(
        ctx: Context,
        game: Game,
    ): List<CoverCandidate> = chain(ctx).flatMap { coversFrom(ctx, game, it).getOrDefault(emptyList()).take(10) }

    /** Downloads [url] as the game's cover and stores it in Lemuroid's database as its custom cover. */
    suspend fun setCover(
        ctx: Context,
        db: RetrogradeDatabase,
        game: Game,
        url: String,
        /** The window of pictures keeps the replaced file until it closes, so a choice can be taken back. */
        keepOld: Boolean = false,
    ): Game =
        withContext(Dispatchers.IO) {
            val dest = File(coversDir(ctx), "${game.id}_${System.currentTimeMillis()}.img")
            Net.download(url, dest)
            useCover(ctx, db, game, dest, keepOld)
        }

    /** Copies a picture the player picked into Cauldron's own folder and makes it the cover, so it stays readable. */
    suspend fun setCoverFromUri(
        ctx: Context,
        db: RetrogradeDatabase,
        game: Game,
        uri: Uri,
        keepOld: Boolean = false,
    ): Game =
        withContext(Dispatchers.IO) {
            val dest = File(coversDir(ctx), "${game.id}_${System.currentTimeMillis()}.img")
            ctx.contentResolver.openInputStream(uri)!!.use { i -> dest.outputStream().use { o -> i.copyTo(o) } }
            useCover(ctx, db, game, dest, keepOld)
        }

    /** Makes a cover file that is already in Cauldron's folder the cover again (taking a choice back). */
    suspend fun useCoverFile(
        ctx: Context,
        db: RetrogradeDatabase,
        game: Game,
        file: File,
    ): Game = withContext(Dispatchers.IO) { useCover(ctx, db, game, file, keepOld = true) }

    private suspend fun useCover(
        ctx: Context,
        db: RetrogradeDatabase,
        game: Game,
        dest: File,
        keepOld: Boolean = false,
    ): Game {
        // drop older covers of the same game
        if (!keepOld) coversDir(ctx).listFiles()?.filter { it.name.startsWith("${game.id}_") && it != dest }?.forEach { it.delete() }
        val updated = game.copy(customCoverUri = Uri.fromFile(dest).toString())
        db.gameDao().update(updated)
        return updated
    }

    /** Goes back to the cover Lemuroid found by itself. */
    suspend fun clearCover(
        ctx: Context,
        db: RetrogradeDatabase,
        game: Game,
        keepFiles: Boolean = false,
    ): Game =
        withContext(Dispatchers.IO) {
            if (!keepFiles) coversDir(ctx).listFiles()?.filter { it.name.startsWith("${game.id}_") }?.forEach { it.delete() }
            val updated = game.copy(customCoverUri = null)
            db.gameDao().update(updated)
            updated
        }

    /** Tries each source of the chain until one gives a cover that downloads (its first three). An error means "try the next one". */
    suspend fun findAndSaveCover(
        ctx: Context,
        db: RetrogradeDatabase,
        game: Game,
    ): Boolean {
        for (s in chain(ctx)) {
            val r = coversFrom(ctx, game, s)
            for (c in r.getOrNull().orEmpty().take(3)) {
                if (runCatching { setCover(ctx, db, game, c.url) }.isSuccess) return true
            }
        }
        return false
    }

    // ---------- hero, logo and wide capsule ----------

    private var artCache: MutableMap<String, ArtFiles>? = null

    private fun artFile(ctx: Context) = File(ctx.filesDir, "cauldron_art.json")

    fun artDir(ctx: Context) = File(ctx.filesDir, "cauldron_art").apply { mkdirs() }

    @Synchronized
    private fun loadArt(ctx: Context): MutableMap<String, ArtFiles> {
        artCache?.let { return it }
        val map = HashMap<String, ArtFiles>()
        runCatching {
            val f = artFile(ctx)
            if (f.exists()) {
                val root = JSONObject(f.readText())
                root.keys().forEach { k ->
                    val o = root.getJSONObject(k)
                    fun s(n: String) = o.optString(n, "").ifBlank { null }
                    map[k] = ArtFiles(s("hero"), s("logo"), s("wide"), o.optBoolean("tried", false), o.optBoolean("picked", false))
                }
            }
        }
        artCache = map
        return map
    }

    @Synchronized
    private fun storeArt(ctx: Context) {
        val map = artCache ?: return
        val root = JSONObject()
        map.forEach { (k, a) ->
            root.put(
                k,
                JSONObject().apply {
                    a.hero?.let { put("hero", it) }
                    a.logo?.let { put("logo", it) }
                    a.wide?.let { put("wide", it) }
                    put("tried", a.tried)
                    put("picked", a.picked)
                },
            )
        }
        runCatching { artFile(ctx).writeText(root.toString()) }
    }

    /** Bumped when a hero, logo or capsule changes, so the screens show the new one. */
    var artVersion by androidx.compose.runtime.mutableIntStateOf(0)

    fun art(
        ctx: Context,
        game: Game,
    ): ArtFiles = loadArt(ctx)[keyOf(game)]?.let { a -> a.copy(hero = a.hero.existing(), logo = a.logo.existing(), wide = a.wide.existing()) } ?: ArtFiles()

    private fun String?.existing(): String? = this?.takeIf { File(it).exists() }

    private fun editArt(
        ctx: Context,
        game: Game,
        f: (ArtFiles) -> ArtFiles,
    ) {
        val map = loadArt(ctx)
        map[keyOf(game)] = f(map[keyOf(game)] ?: ArtFiles())
        storeArt(ctx)
        artVersion++
    }

    private fun ArtFiles.of(kind: String) = when (kind) { "wide" -> wide; "logo" -> logo; else -> hero }

    private fun ArtFiles.with(
        kind: String,
        path: String?,
    ) = when (kind) { "wide" -> copy(wide = path); "logo" -> copy(logo = path); else -> copy(hero = path) }

    private fun newArtFile(
        ctx: Context,
        game: Game,
        kind: String,
    ) = File(artDir(ctx), "${game.id}-$kind-${System.currentTimeMillis()}.img")

    /** Downloads [url] as the game's [kind] picture. The old file goes once the new one is saved. */
    suspend fun setArtFromUrl(
        ctx: Context,
        game: Game,
        kind: String,
        url: String,
        picked: Boolean = true,
        keepOld: Boolean = false,
    ): Boolean =
        withContext(Dispatchers.IO) {
            val dest = newArtFile(ctx, game, kind)
            if (runCatching { Net.download(url, dest) }.isFailure) {
                dest.delete()
                return@withContext false
            }
            val old = art(ctx, game).of(kind)
            withContext(Dispatchers.Main) { editArt(ctx, game) { it.with(kind, dest.path).copy(tried = true, picked = it.picked || picked) } }
            if (!keepOld && old != null && old != dest.path) File(old).delete()
            true
        }

    suspend fun setArtFromUri(
        ctx: Context,
        game: Game,
        kind: String,
        uri: Uri,
        keepOld: Boolean = false,
    ): Boolean =
        withContext(Dispatchers.IO) {
            val dest = newArtFile(ctx, game, kind)
            val ok = runCatching { ctx.contentResolver.openInputStream(uri)!!.use { i -> dest.outputStream().use { o -> i.copyTo(o) } } }.isSuccess
            if (!ok) {
                dest.delete()
                return@withContext false
            }
            val old = art(ctx, game).of(kind)
            withContext(Dispatchers.Main) { editArt(ctx, game) { it.with(kind, dest.path).copy(tried = true, picked = true) } }
            if (!keepOld && old != null && old != dest.path) File(old).delete()
            true
        }

    fun clearArt(
        ctx: Context,
        game: Game,
        kind: String,
        keepFile: Boolean = false,
    ) {
        if (!keepFile) art(ctx, game).of(kind)?.let { File(it).delete() }
        editArt(ctx, game) { it.with(kind, null) }
    }

    /** The file of a game's picture of [kind] (hero, wide, logo), or null. */
    fun artPath(
        ctx: Context,
        game: Game,
        kind: String,
    ): String? = art(ctx, game).of(kind)

    /** Makes a picture file that is already in Cauldron's folder the game's [kind] picture again (taking a choice back). */
    fun useArtFile(
        ctx: Context,
        game: Game,
        kind: String,
        path: String,
    ) = editArt(ctx, game) { it.with(kind, path).copy(picked = true) }

    /**
     * A short code of a picture's address, kept to know which picture of a list is the one in use. Never the address itself:
     * it can carry a login (ScreenScraper).
     */
    fun artCode(url: String): String =
        java.security.MessageDigest.getInstance("SHA-1").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }.take(12)

    fun pickedCode(
        ctx: Context,
        game: Game,
        kind: String,
    ): String? = FlintPrefs.p(ctx).getString("cauldron_pick_${game.id}_$kind", null)

    fun setPickedCode(
        ctx: Context,
        game: Game,
        kind: String,
        code: String?,
    ) = FlintPrefs.p(ctx).edit().apply { if (code == null) remove("cauldron_pick_${game.id}_$kind") else putString("cauldron_pick_${game.id}_$kind", code) }.apply()

    /** When the window of pictures closes: the files of [game] that are no longer in use go. */
    suspend fun dropUnused(
        ctx: Context,
        db: RetrogradeDatabase,
        game: Game,
    ) = withContext(Dispatchers.IO) {
        val cover = db.gameDao().selectById(game.id)?.customCoverUri?.let { Uri.parse(it).path }
        coversDir(ctx).listFiles()?.filter { it.name.startsWith("${game.id}_") && it.path != cover }?.forEach { it.delete() }
        val a = art(ctx, game)
        val keep = setOfNotNull(a.hero, a.logo, a.wide)
        artDir(ctx).listFiles()?.filter { it.name.startsWith("${game.id}-") && it.path !in keep }?.forEach { it.delete() }
    }

    /** Looks up hero, logo and wide capsule of one game along the art chain and keeps what it finds. True when something was found. */
    suspend fun fetchArt(
        ctx: Context,
        game: Game,
    ): Boolean {
        var got = GameArt(null, null, null)
        val g = scrapeGame(game)
        for (s in artChain(ctx)) {
            if (got.hero != null && got.logo != null && got.wide != null) break
            val r = withContext(Dispatchers.IO) { runCatching { s.art(g, scraperSystem(game.systemId), FlintPrefs.key(ctx, s.name)) } }
            r.getOrNull()?.let { got = got.or(it) }
        }
        var found = false
        got.hero?.let { if (setArtFromUrl(ctx, game, "hero", it, picked = false)) found = true }
        got.logo?.let { if (setArtFromUrl(ctx, game, "logo", it, picked = false)) found = true }
        got.wide?.let { if (setArtFromUrl(ctx, game, "wide", it, picked = false)) found = true }
        withContext(Dispatchers.Main) { editArt(ctx, game) { it.copy(tried = true) } }
        return found
    }

    private val artLooked = HashSet<String>()

    /** Showcase and the game page call this for the game on screen: it looks once per game and session, in the background. */
    fun ensureArt(
        ctx: Context,
        scope: kotlinx.coroutines.CoroutineScope,
        game: Game,
    ) {
        if (art(ctx, game).hero != null || keyOf(game) in artLooked || !canFetchArt(ctx)) return
        artLooked.add(keyOf(game))
        scope.launch { runCatching { fetchArt(ctx, game) } }
    }

    // ---------- details ----------

    /** Sources that can give game details, in Hearth's order: TheGamesDB, IGDB, ScreenScraper. Only those with a key. */
    fun detailSources(ctx: Context): List<Scraper> = listOf(Scrapers.TheGamesDb, Scrapers.Igdb, Scrapers.ScreenScraper).filter { FlintPrefs.key(ctx, it.name).isNotBlank() }

    /** One game's details: the first source that has something wins, and later sources fill what it left empty. */
    suspend fun fetchDetails(
        ctx: Context,
        game: Game,
    ): GameDetails? =
        withContext(Dispatchers.IO) {
            val g = scrapeGame(game)
            val sys = scraperSystem(game.systemId)
            var got: GameInfo? = null
            for (s in detailSources(ctx)) {
                val key = FlintPrefs.key(ctx, s.name)
                val info =
                    runCatching {
                        when (s) {
                            Scrapers.TheGamesDb -> Scrapers.TheGamesDb.details(g.title, key)
                            Scrapers.Igdb -> Scrapers.Igdb.details(g.title, key)
                            else -> Scrapers.ScreenScraper.details(g, sys, key)
                        }
                    }.getOrNull() ?: continue
                val cur = got
                got = if (cur == null) info else GameInfo(cur.released ?: info.released, cur.genre ?: info.genre, cur.developer ?: info.developer, cur.publisher ?: info.publisher, cur.summary ?: info.summary)
                val c = got
                if (c.released != null && c.genre != null && c.developer != null && c.publisher != null && c.summary != null) break
            }
            got?.let { GameDetails(it.released, it.genre, it.developer, it.publisher, it.summary) }
        }

    /**
     * Fills in covers, details and (with [art]) hero, logo and wide capsule. With [replace] off, games that already have
     * them keep them; pictures the player picked stay either way. Returns how many games got something new.
     */
    suspend fun scrapeAll(
        ctx: Context,
        db: RetrogradeDatabase,
        games: List<Game>,
        replace: Boolean,
        art: Boolean = false,
        covers: Boolean = true,
        details: Boolean = true,
        progress: (Int, Int) -> Unit,
    ): Int {
        var changed = 0
        val chainOk = chain(ctx).isNotEmpty()
        games.forEachIndexed { i, game ->
            progress(i + 1, games.size)
            var got = false
            if (covers && chainOk && (replace || game.customCoverUri == null)) {
                if (findAndSaveCover(ctx, db, game)) got = true
            }
            if (details && (replace || details(ctx, game) == null)) {
                fetchDetails(ctx, game)?.let {
                    setDetails(ctx, game, it)
                    got = true
                }
            }
            val a = art(ctx, game)
            if (art && canFetchArt(ctx) && !a.picked && (replace || a.hero == null)) {
                if (fetchArt(ctx, game)) got = true
            }
            if (got) changed++
        }
        return changed
    }
}

/** Hero, logo and wide capsule of a game, as files Cauldron keeps. [picked]: the player chose or uploaded one, so automatic passes leave them. */
data class ArtFiles(
    val hero: String? = null,
    val logo: String? = null,
    val wide: String? = null,
    val tried: Boolean = false,
    val picked: Boolean = false,
)
