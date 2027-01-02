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

    private fun validJson(text: String) = runCatching { JSONObject(text) }.isSuccess

    @Synchronized
    private fun load(ctx: Context): MutableMap<String, GameDetails> {
        cache?.let { return it }
        val map = HashMap<String, GameDetails>()
        // saved with Durable: a broken file gives its last good copy, never an empty list that is then saved over it
        val r = Durable.read(file(ctx)) { validJson(it) }
        runCatching {
            if (r.text != null) {
                val root = JSONObject(r.text)
                root.keys().forEach { k ->
                    val o = root.getJSONObject(k)
                    fun s(n: String) = o.optString(n, "").ifBlank { null }
                    map[k] = GameDetails(s("released"), s("genre"), s("developer"), s("publisher"), s("summary"))
                }
            }
        }
        if (r.fromBackup) PictureLog.add("The details file was broken: read its last good copy")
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
        // one writer at a time, a temporary file flushed to the disk and renamed; a failure is logged, not swallowed
        runCatching { Durable.write(file(ctx), root.toString()) { validJson(it) } }.onFailure { PictureLog.add("Could not save the details: " + it.javaClass.simpleName) }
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
    ) = Keys.ready(s, FlintPrefs.key(ctx, s.name))

    /** As in Hearth: the preferred source first, then (with "Try the other sources" on) every other one that can be tried. */
    fun chain(ctx: Context): List<Scraper> {
        val order = FlintPrefs.scraperOrder(ctx).mapNotNull { n -> Scrapers.all.firstOrNull { it.name == n } }
        if (!FlintPrefs.scraperFallback(ctx)) return order.take(1).filter { usable(ctx, it) }
        return order.filter { usable(ctx, it) }
    }

    /** Hero, logo and wide cover: SteamGridDB first (it has all three), then the rest of the chain, as in Hearth. */
    fun artChain(ctx: Context): List<Scraper> {
        val first = Scrapers.SteamGridDb
        return (if (usable(ctx, first)) listOf(first) else emptyList()) + chain(ctx).filter { it !== first }
    }

    fun canFetchArt(ctx: Context) = artChain(ctx).isNotEmpty()

    fun scrapeGame(game: Game): ScrapeGame = ScrapeGame(cleanTitle(game.displayName()), Uri.decode(game.fileName))

    /** A fixed list for the picture tests, which have no internet. Null on a device. */
    @Volatile var coversForPictures: List<CoverCandidate>? = null

    /** The same for the wide covers, the backgrounds and the logos. */
    @Volatile var artForPictures: List<CoverCandidate>? = null

    /** Covers of one source, for the picker's tab of that source. */
    suspend fun coversFrom(
        ctx: Context,
        game: Game,
        s: Scraper,
    ): Result<List<CoverCandidate>> =
        withContext(Dispatchers.IO) {
            coversForPictures?.let { return@withContext Result.success(it) }
            runCatching { s.searchFor(scrapeGame(game), scraperSystem(game.systemId), FlintPrefs.gameCoverRatio(ctx, game.systemId), FlintPrefs.key(ctx, s.name)) }
        }

    /** Wide capsules, backgrounds or logos ([kind] "wide", "hero", "logo") of one source. */
    suspend fun artFrom(
        ctx: Context,
        game: Game,
        s: Scraper,
        kind: String,
    ): Result<List<CoverCandidate>> =
        withContext(Dispatchers.IO) {
            artForPictures?.let { return@withContext Result.success(it) }
            runCatching { s.artCandidates(scrapeGame(game), scraperSystem(game.systemId), FlintPrefs.key(ctx, s.name), kind) }
        }

    /** Cover candidates from every source of the chain. Errors of single sources are skipped. */
    suspend fun coverCandidates(
        ctx: Context,
        game: Game,
    ): List<CoverCandidate> = chain(ctx).flatMap { coversFrom(ctx, game, it).getOrDefault(emptyList()).take(10) }

    /**
     * Downloads [url] as the game's cover and stores it in Lemuroid's database as its custom cover. [byPlayer]: chosen in the
     * picture window (a removed cover counts again); false for a search by itself, which never brings a removed one back.
     */
    suspend fun setCover(
        ctx: Context,
        db: RetrogradeDatabase,
        game: Game,
        url: String,
        /** The window of pictures keeps the replaced file until it closes, so a choice can be taken back. */
        keepOld: Boolean = false,
        byPlayer: Boolean = true,
    ): Game =
        withContext(Dispatchers.IO) {
            if (!byPlayer && Pictures.COVER in book(ctx).get(keyOf(game)).removed) return@withContext game
            val dest =
                book(ctx).replace(keyOf(game), Pictures.COVER, byPlayer, keepOld = true, why = if (byPlayer) "chosen" else "found by the search") { f -> Net.download(url, f) }
                    ?: throw java.io.IOException("Not a picture")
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
            val dest =
                book(ctx).replace(keyOf(game), Pictures.COVER, byPlayer = true, keepOld = true, why = "uploaded") { f ->
                    ctx.contentResolver.openInputStream(uri)!!.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                } ?: throw java.io.IOException("Not a picture")
            useCover(ctx, db, game, dest, keepOld)
        }

    /** Makes a cover file that is already in Cauldron's folder the cover again (taking a choice back). */
    suspend fun useCoverFile(
        ctx: Context,
        db: RetrogradeDatabase,
        game: Game,
        file: File,
    ): Game =
        withContext(Dispatchers.IO) {
            book(ctx).use(keyOf(game), Pictures.COVER, file.path)
            useCover(ctx, db, game, file, keepOld = true)
        }

    /** The database learns the new cover first; only then does the old file go (unless the picture window keeps it). */
    private suspend fun useCover(
        ctx: Context,
        db: RetrogradeDatabase,
        game: Game,
        dest: File,
        keepOld: Boolean = false,
    ): Game {
        val old = db.gameDao().selectById(game.id)?.customCoverUri?.let { Uri.parse(it).path }
        val updated = game.copy(customCoverUri = Uri.fromFile(dest).toString())
        db.gameDao().update(updated)
        if (!keepOld && old != null && old != dest.path && File(old).parentFile?.path == coversDir(ctx).path) File(old).delete()
        return updated
    }

    /** The file of the game's [kind] picture, also the cover's. Null without one, or when it isn't Cauldron's own. */
    fun pictureFile(
        ctx: Context,
        game: Game,
        kind: String,
    ): File? = (if (kind == Pictures.COVER) game.customCoverUri?.let { Uri.parse(it).path } else artPath(ctx, game, kind))?.let { File(it) }?.takeIf { it.isFile }

    /** A picture the player chose, from a backup: it is the player's choice again, so no search replaces it. */
    suspend fun restorePicture(
        ctx: Context,
        db: RetrogradeDatabase,
        game: Game,
        kind: String,
        bytes: ByteArray,
        code: String,
    ): Boolean =
        withContext(Dispatchers.IO) {
            // read again: the cover may have changed since the list was made
            val now = db.gameDao().selectById(game.id) ?: return@withContext false
            val same = pictureFile(ctx, now, kind)?.takeIf { it.length() == bytes.size.toLong() && it.readBytes().contentEquals(bytes) }
            if (same != null) {
                book(ctx).use(keyOf(now), kind, same.path)
            } else {
                val f = book(ctx).replace(keyOf(now), kind, byPlayer = true, keepOld = kind == Pictures.COVER, why = "from the backup") { it.writeBytes(bytes) } ?: return@withContext false
                if (kind == Pictures.COVER) useCover(ctx, db, now, f)
            }
            setPickedCode(ctx, now, kind, code)
            changed()
            true
        }

    /** Goes back to the cover Lemuroid found by itself. The player removed it: a search by itself doesn't bring one back. */
    suspend fun clearCover(
        ctx: Context,
        db: RetrogradeDatabase,
        game: Game,
        keepFiles: Boolean = false,
    ): Game =
        withContext(Dispatchers.IO) {
            val old = db.gameDao().selectById(game.id)?.customCoverUri?.let { Uri.parse(it).path }
            val updated = game.copy(customCoverUri = null)
            db.gameDao().update(updated)
            book(ctx).remove(keyOf(game), Pictures.COVER, keepFile = true)
            if (!keepFiles && old != null && File(old).parentFile?.path == coversDir(ctx).path) File(old).delete()
            updated
        }

    /**
     * Tries each source of the chain until one gives a cover that downloads and is a picture (its first three). An error
     * means "try the next one". [manual]: fetched by hand, so a cover the player removed may come back.
     */
    suspend fun findAndSaveCover(
        ctx: Context,
        db: RetrogradeDatabase,
        game: Game,
        manual: Boolean = false,
    ): Boolean {
        if (!online(ctx)) return false
        if (manual) book(ctx).allowAgain(keyOf(game))
        if (Pictures.COVER in book(ctx).get(keyOf(game)).removed) return false
        val since = book(ctx).stamp(keyOf(game), Pictures.COVER)
        for (s in chain(ctx)) {
            val r = coversFrom(ctx, game, s)
            for (c in r.getOrNull().orEmpty().take(3)) {
                // the player chose a cover while this was looking: the player's choice counts
                if (book(ctx).stamp(keyOf(game), Pictures.COVER) != since) return false
                if (runCatching { setCover(ctx, db, game, c.url, byPlayer = false) }.isSuccess) {
                    // found by a search: no longer one the player chose
                    setPickedCode(ctx, game, "cover", null)
                    return true
                }
            }
        }
        return false
    }

    // ---------- hero, logo and wide capsule ----------

    @Volatile private var bookOf: PictureBook? = null

    /** The library of pictures (Pictures.kt): which pictures each game uses, kept safe. */
    fun book(ctx: Context): PictureBook {
        val dir = ctx.filesDir
        bookOf?.takeIf { it.artDir.parentFile == dir }?.let { return it }
        return synchronized(this) {
            bookOf?.takeIf { it.artDir.parentFile == dir } ?: PictureBook(File(dir, "cauldron_art.json"), artDir(ctx), coversDir(ctx)).also {
                PictureLog.dir = dir
                bookOf = it
            }
        }
    }

    fun artDir(ctx: Context) = File(ctx.filesDir, "cauldron_art").apply { mkdirs() }

    /** Bumped when a hero, logo or capsule changes, so the screens show the new one. */
    var artVersion by androidx.compose.runtime.mutableIntStateOf(0)

    private fun changed() {
        android.os.Handler(android.os.Looper.getMainLooper()).post { artVersion++ }
    }

    fun art(
        ctx: Context,
        game: Game,
    ): ArtFiles = book(ctx).get(keyOf(game)).let { a -> a.copy(hero = a.hero.existing(), logo = a.logo.existing(), wide = a.wide.existing()) }

    /** There and not empty: cheap enough for every drawing; the check at the start looks closer (Pictures.isPicture). */
    private fun String?.existing(): String? = this?.takeIf { File(it).let { f -> f.isFile && f.length() > 0 } }

    /** Downloads [url] as the game's [kind] picture, chosen by the player. The old file goes once the new one is saved. */
    suspend fun setArtFromUrl(
        ctx: Context,
        game: Game,
        kind: String,
        url: String,
        picked: Boolean = true,
        keepOld: Boolean = false,
    ): Boolean =
        withContext(Dispatchers.IO) {
            val ok = runCatching { book(ctx).replace(keyOf(game), kind, byPlayer = picked, keepOld = keepOld, why = "chosen") { f -> Net.download(url, f) } }.getOrNull() != null
            if (ok) changed()
            ok
        }

    suspend fun setArtFromUri(
        ctx: Context,
        game: Game,
        kind: String,
        uri: Uri,
        keepOld: Boolean = false,
    ): Boolean =
        withContext(Dispatchers.IO) {
            val ok =
                runCatching {
                    book(ctx).replace(keyOf(game), kind, byPlayer = true, keepOld = keepOld, why = "uploaded") { f ->
                        ctx.contentResolver.openInputStream(uri)!!.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                    }
                }.getOrNull() != null
            if (ok) changed()
            ok
        }

    /** The player removed the [kind] picture: it doesn't come back by itself. */
    fun clearArt(
        ctx: Context,
        game: Game,
        kind: String,
        keepFile: Boolean = false,
    ) {
        book(ctx).remove(keyOf(game), kind, keepFile)
        artVersion++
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
    ) {
        book(ctx).use(keyOf(game), kind, path)
        artVersion++
    }

    /**
     * A short code of a picture's address, kept to know which picture of a list is the one in use. Never the address itself:
     * it can carry a login (ScreenScraper).
     */
    fun artCode(url: String): String =
        java.security.MessageDigest.getInstance("SHA-1").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }.take(12)

    /** Kept by the game's file (its code), never by its number; the number's note from before is read once and moved over. */
    fun pickedCode(
        ctx: Context,
        game: Game,
        kind: String,
    ): String? {
        val prefs = FlintPrefs.p(ctx)
        val key = "cauldron_pick_${Pictures.code(keyOf(game))}_$kind"
        prefs.getString(key, null)?.let { return it }
        val old = "cauldron_pick_${game.id}_$kind"
        val was = prefs.getString(old, null) ?: return null
        prefs.edit().putString(key, was).remove(old).apply()
        return was
    }

    fun setPickedCode(
        ctx: Context,
        game: Game,
        kind: String,
        code: String?,
    ) {
        val key = "cauldron_pick_${Pictures.code(keyOf(game))}_$kind"
        FlintPrefs.p(ctx).edit().apply { if (code == null) remove(key) else putString(key, code) }.remove("cauldron_pick_${game.id}_$kind").apply()
    }

    /**
     * When the window of pictures closes: the files of [game] that are no longer in use go. Only files no game uses at all:
     * one with an older name (by the game's number) is checked against every game, not only this one.
     */
    suspend fun dropUnused(
        ctx: Context,
        db: RetrogradeDatabase,
        game: Game,
    ): Unit = withContext(Dispatchers.IO) {
        val all = db.gameDao().flintAll()
        val inUse = HashSet<String>()
        all.forEach { g ->
            g.customCoverUri?.let { Uri.parse(it).path }?.let { inUse += it }
            book(ctx).get(keyOf(g)).let { a -> listOfNotNull(a.hero, a.logo, a.wide, a.cover).forEach { inUse += it } }
        }
        val code = Pictures.code(keyOf(game))
        fun mine(f: File): Boolean = f.name.startsWith("$code-") || f.name.startsWith("${game.id}_") || f.name.startsWith("${game.id}-")
        val files: List<File> = coversDir(ctx).listFiles()?.toList().orEmpty() + artDir(ctx).listFiles()?.toList().orEmpty()
        files.filter { f -> mine(f) && f.path !in inUse && f.name.endsWith(".img") }.forEach { f -> f.delete() }
        Unit
    }

    /** Whether the device can reach the internet now. A search waits for it, and "no answer" is never "nothing found". */
    fun online(ctx: Context): Boolean =
        runCatching {
            val cm = ctx.getSystemService(android.net.ConnectivityManager::class.java)
            val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            caps != null && caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(true)


    /**
     * Looks up hero, logo and wide capsule of one game along the art chain and keeps what it finds, each kind on its own.
     * One search per game at a time ([manual] waits for a running one, a search by itself skips). A source that throws gave
     * no answer: what it could have had stays open. [manual]: fetched by hand, so removed kinds and kinds no source had come
     * back. True when something was found.
     */
    suspend fun fetchArt(
        ctx: Context,
        game: Game,
        manual: Boolean = false,
        /** The kinds to replace with what is found now ("Get again"); null fills only what is missing. */
        replace: List<String>? = null,
        /** Asked for by the player ("Get missing artwork"): looks again for what no source had. */
        byHand: Boolean = false,
    ): Boolean {
        val key = keyOf(game)
        return book(ctx).oneSearch(key, wait = manual || byHand || replace != null) search@{
            if (!online(ctx)) return@search false
            val book = book(ctx)
            if (manual) book.allowAgain(key)
            if (byHand) book.askAgain(key)
            val kinds = replace?.filter { it !in book.get(key).removed } ?: book.wanted(key)
            if (kinds.isEmpty()) return@search false
            val since = kinds.associateWith { book.stamp(key, it) }
            val before = kinds.associateWith { book.get(key).of(it) }
            var got = GameArt(null, null, null)
            var any = false
            var all = true
            val g = scrapeGame(game)
            val sources = artChain(ctx)
            for (s in sources) {
                if (kinds.all { k -> got.of(k) != null }) break
                val r = withContext(Dispatchers.IO) { runCatching { s.art(g, scraperSystem(game.systemId), FlintPrefs.key(ctx, s.name)) } }
                if (r.isSuccess) {
                    any = true
                    got = got.or(r.getOrThrow())
                } else {
                    all = false
                }
            }
            if (sources.isEmpty()) all = false
            // by hand, a found picture replaces the one there; by itself only what is missing is filled. Either way a kind the
            // player changed while this ran keeps the player's choice
            val n =
                withContext(Dispatchers.IO) {
                    book.found(key, kinds, since, kinds.associateWith { got.of(it) }, any, all, replaceExisting = replace != null) { url, f -> Net.download(url, f) }
                }
            // a new picture from the search is not the player's choice; when no chosen one is left, the game has none
            kinds.filter { book.get(key).of(it) != before[it] }.forEach { setPickedCode(ctx, game, it, null) }
            if (replace != null && kinds.size == Pictures.ART_KINDS.size && kinds.all { k -> book.get(key).of(k).let { it == null || it != before[k] } }) book.nothingPicked(key)
            changed()
            n > 0
        } ?: false
    }

    private fun GameArt.of(kind: String) = when (kind) { Pictures.WIDE -> wide; Pictures.LOGO -> logo; else -> hero }

    private val artLooked = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<String, Boolean>())

    /**
     * Showcase and the game page call this for the game on screen: any kind that is missing (background, logo or wide
     * capsule) is looked for in the background, once per game and session after a source has answered; without an answer
     * (no internet) it is tried again the next time.
     */
    fun ensureArt(
        ctx: Context,
        scope: kotlinx.coroutines.CoroutineScope,
        game: Game,
    ) {
        val key = keyOf(game)
        // by itself only while artwork comes automatically (Settings, Artwork: "Get artwork for new games")
        if (key in artLooked || !canFetchArt(ctx) || !FlintPrefs.autoScrape(ctx)) return
        if (book(ctx).wanted(key).isEmpty()) return
        artLooked.add(key)
        scope.launch {
            runCatching { fetchArt(ctx, game) }
            // without the internet nothing was answered: the next time the game is on screen it is tried again
            if (!online(ctx)) artLooked.remove(key)
        }
    }

    /**
     * The check at every start: what is noted is compared with the files; a lost entry whose file is still there is linked
     * again without the internet, and the database gets back a cover it lost. Pictures that are really gone are dropped,
     * so the next search can fetch them.
     */
    suspend fun checkOnStart(
        ctx: Context,
        db: RetrogradeDatabase,
    ): List<Game> = withContext(Dispatchers.IO) {
        runCatching {
            val games = db.gameDao().flintAll()
            val fixes = book(ctx).check(games.map { PictureGame(it.id, keyOf(it), it.displayName(), it.customCoverUri?.let { u -> Uri.parse(u).path }) })
            fixes.forEach { (id, path) ->
                val g = games.firstOrNull { it.id == id } ?: return@forEach
                db.gameDao().update(g.copy(customCoverUri = path?.let { Uri.fromFile(File(it)).toString() }))
            }
            if (fixes.isNotEmpty()) changed()
            // the games that lost a picture, freshly read: what the database has now
            val lost = book(ctx).lastLost
            db.gameDao().flintAll().filter { keyOf(it) in lost }
        }.onFailure { PictureLog.add("The check at the start stopped: " + it.javaClass.simpleName) }.getOrDefault(emptyList())
    }

    /** A game whose file moved or was renamed (by Cauldron, when the player asks): its pictures and details go with it. */
    fun gameMoved(
        ctx: Context,
        oldUri: String,
        newUri: String,
    ) {
        book(ctx).moved(oldUri, newUri)
        synchronized(this) {
            val m = load(ctx)
            m.remove(oldUri)?.let { d ->
                m[newUri] = d
                store(ctx)
            }
        }
        val prefs = FlintPrefs.p(ctx)
        val e = prefs.edit()
        listOf(Pictures.COVER, Pictures.HERO, Pictures.LOGO, Pictures.WIDE).forEach { k ->
            prefs.getString("cauldron_pick_${Pictures.code(oldUri)}_$k", null)?.let { v ->
                e.putString("cauldron_pick_${Pictures.code(newUri)}_$k", v).remove("cauldron_pick_${Pictures.code(oldUri)}_$k")
            }
        }
        e.apply()
    }

    // ---------- details ----------

    /** Sources that can give game details, in Hearth's order: TheGamesDB, IGDB, ScreenScraper. Only those with a key. */
    fun detailSources(ctx: Context): List<Scraper> = listOf(Scrapers.TheGamesDb, Scrapers.Igdb, Scrapers.ScreenScraper).filter { usable(ctx, it) }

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
     * Whether the player chose or uploaded the game's [kind] picture (cover, wide, hero, logo). Kept as a code since the window
     * marks the picture in use; a choice from before that is only known for a game's pictures together, so then all count.
     */
    fun chosen(
        ctx: Context,
        game: Game,
        kind: String,
    ): Boolean {
        if (pickedCode(ctx, game, kind) != null) return true
        if (kind == Pictures.COVER) return false
        return book(ctx).get(keyOf(game)).picked && Pictures.ART_KINDS.none { pickedCode(ctx, game, it) != null }
    }

    /** A picture chosen before Cauldron noted which ones: the code its mark gets. */
    private const val BEFORE = "before"

    /**
     * Once, at the first start with this version: a game of which only is known that it has pictures of the player's own, not
     * which, gets every picture that is really there marked as one, so all of them go into the backup.
     */
    fun markOnce(
        ctx: Context,
        games: List<Game>,
    ) {
        val p = FlintPrefs.p(ctx)
        if (p.getBoolean("cauldron_picks_marked", false)) return
        games.filter { g -> book(ctx).get(keyOf(g)).picked && Pictures.ART_KINDS.none { pickedCode(ctx, g, it) != null } }.forEach { g ->
            (Pictures.ART_KINDS + Pictures.COVER).forEach { k ->
                if (pickedCode(ctx, g, k) == null && pictureFile(ctx, g, k)?.let { Pictures.isPicture(it) } == true) setPickedCode(ctx, g, k, BEFORE)
            }
        }
        p.edit().putBoolean("cauldron_picks_marked", true).apply()
    }

    /** The player chose the game's [kind] picture, and its file is gone. One the player removed isn't. */
    fun goneCode(
        ctx: Context,
        game: Game,
        kind: String,
    ): String? =
        pickedCode(ctx, game, kind)?.takeIf { kind !in book(ctx).get(keyOf(game)).removed && pictureFile(ctx, game, kind)?.let { Pictures.isPicture(it) } != true }

    /** The game has a picture the player chose, which "Get again" would replace. */
    fun mine(
        ctx: Context,
        game: Game,
    ): Boolean =
        (game.customCoverUri != null && chosen(ctx, game, Pictures.COVER)) ||
            art(ctx, game).let { a -> Pictures.ART_KINDS.any { a.of(it) != null && chosen(ctx, game, it) } }

    enum class Get {
        /** For new games, by itself: what is missing. */
        NEW,

        /** Asked for: what is missing, also what no source had before. */
        MISSING,

        /** Again for many games: replaces, but never what the player chose, uploaded or removed. */
        AGAIN,

        /** Again for one game, or when the player says so: replaces everything. */
        AGAIN_ALL,
    }

    /** How many games got new artwork, and how many new details. */
    class Got(val artwork: Int, val details: Int)

    /**
     * Gets the artwork (cover, wide capsule, background and logo) and the details (text) of [games], each only when asked for:
     * neither brings the other along. What is there is only replaced once something new is found.
     */
    suspend fun getAll(
        ctx: Context,
        db: RetrogradeDatabase,
        games: List<Game>,
        how: Get,
        artwork: Boolean,
        details: Boolean,
        /** After each game: whether its search could reach the internet. */
        done: (Game, Boolean) -> Unit = { _, _ -> },
        progress: (Int, Int) -> Unit,
    ): Got {
        var art = 0
        var text = 0
        val again = how == Get.AGAIN || how == Get.AGAIN_ALL
        val all = how == Get.AGAIN_ALL
        games.forEachIndexed { i, g ->
            progress(i + 1, games.size)
            val reached = online(ctx)
            var got = false
            if (artwork) {
                // read again: the cover may have changed since the list was made
                val game = db.gameDao().selectById(g.id) ?: g
                if (chain(ctx).isNotEmpty() && (game.customCoverUri == null || all || (again && !chosen(ctx, game, Pictures.COVER)))) {
                    if (findAndSaveCover(ctx, db, game, manual = all)) got = true
                }
                if (canFetchArt(ctx)) {
                    val replace =
                        when {
                            all -> Pictures.ART_KINDS
                            again -> Pictures.ART_KINDS.filter { !chosen(ctx, game, it) }
                            else -> null
                        }
                    if (fetchArt(ctx, game, manual = all, replace = replace, byHand = how == Get.MISSING)) got = true
                }
            }
            if (got) art++
            if (details && (again || details(ctx, g) == null)) {
                fetchDetails(ctx, g)?.let {
                    setDetails(ctx, g, it)
                    text++
                }
            }
            done(g, reached && online(ctx))
        }
        return Got(art, text)
    }
}
