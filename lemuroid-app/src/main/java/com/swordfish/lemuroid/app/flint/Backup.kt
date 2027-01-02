package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import com.swordfish.lemuroid.app.flint.ui.firelight.HearthFolder
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * Cauldron's backup (the guide, "Backups hold everything the player can't get back otherwise"): every setting except what
 * belongs only to this device, and every picture the player chose or uploaded, as a file in Backups/Artwork/cauldron.
 *
 * The JSON: "settings", as ever; and "games", for what belongs to one game: its own settings, the name the player gave
 * it, whether it is a favorite, the collections it is in, and its pictures. A game is named by its system and its file, never by the number the database gives it: another install gives that number to another
 * game. What belongs to a game that isn't in the library yet (a restore in the setup) waits until the game is found.
 */
object Backup {
    /** Only for this device, or only for the moment: in no backup, and never taken from one. */
    val DEVICE_ONLY =
        setOf(
            // folders: Android gives the access to this install only
            "flint_suite_folder", "flint_hearth_folder", "external_folder", "legacy_external_folder",
            // which key SteamGridDB refused (a mark, never the key)
            "cauldron_key_refused",
            // the letters printed on this device's own buttons
            "cauldron_letters_swapped",
            // this install has marked the pictures chosen in older versions
            "cauldron_picks_marked",
            // when this install made its last backup, and what was in it
            "cauldron_backup_last", "cauldron_backup_print",
            // where the first start is
            "flint_setup_done", "flint_setup_step", "flint_setup_anim_due", "cauldron_tour_done", "cauldron_notifications_asked", "cauldron_notifications_refused", "cauldron_hearth_buttons_settled", "cauldron_match_by_hand",
            "cauldron_setup_layout_by_hand", "cauldron_setup_confirm_by_hand",
            // what runs right now, and what Hearth said last
            "flint_from_hearth", "cauldron_running_game", "cauldron_switch_result", "cauldron_handover_at",
            "cauldron_hearth_theme", "cauldron_hearth_colors", "cauldron_hearth_title", "cauldron_hearth_volume", "cauldron_roost_start",
            // the last look for an update
            "flint_update_last", "cauldron_update_found", "cauldron_update_told",
            // the last look for saves elsewhere
            "last_save_sync",
            // favorites or hidden games changed while the Hearth folder wasn't there: still to be written into it
            "cauldron_shared_waiting",
            // another screen's size, for testing
            "cauldron_sim_screen",
        )

    /**
     * What is in the backup, so BackupTest can tell a setting nobody has thought about. The backup itself doesn't read this
     * list: it takes everything that isn't in [DEVICE_ONLY]. A name with a "_" at its end stands for all that start with it.
     */
    val IN_BACKUP =
        setOf(
            "flint_theme", "flint_accent", "flint_animations", "flint_ui_sounds", "flint_sound_volume", "cauldron_vibration", "cauldron_see_through", "flint_nintendo_layout", "flint_touch_mode",
            "flint_grid_view", "flint_sort", "flint_last_tab", "flint_cover_titles", "flint_cover_ratio", "flint_cover_ratio_", "flint_fav_cover_ratio",
            "flint_hidden", "flint_hearth_hidden", "flint_collections", "flint_follow_hearth", "flint_hearth_buttons", "flint_share_hearth",
            "flint_auto_scrape", "flint_auto_details", "flint_scraper_order", "flint_key_", "flint_resume", "flint_bg_save", "flint_quick_slot",
            "flint_ff_speed", "flint_update_prereleases", "cauldron_update_auto", "cauldron_update_repo",
            "cauldron_controller_mode", "cauldron_game_buttons", "cauldron_own_buttons_", "cauldron_pad_", "cauldron_pad_style", "cauldron_pad_opacity", "cauldron_pad_fade",
            "cauldron_border_", "cauldron_whole_pixels_", "cauldron_show_fps", "cauldron_library_style", "cauldron_game_page_first", "cauldron_showcase_blur",
            "cauldron_scraper_fallback", "cauldron_tip_", "cauldron_backup_weekly", "cauldron_backup_keys",
            // of one game, and the picture it chose: under "games"
            "flint_play_", "flint_game_core_", "flint_game_shader_", "cauldron_speed_tip_off_", "cauldron_pick_",
            // Lemuroid's own
            "haptic_feedback_mode", "tilt_sensitivity_index", "hd_mode_quality", "autosave", "low_latency_audio", "enable_rumble", "enable_device_rumble",
            "max_cache_size_bytes", "allow_direct_game_load", "enable_immersive_mode", "save_sync_auto", "save_sync_enable", "save_sync_cores",
            "shader_filter_0", "hd_mode", "viewport_alignment",
        )

    // ------------------------------------------------------------------------------------------------------ settings

    private const val PICK = "cauldron_pick_"

    /** The keys of the artwork sources, the ScreenScraper login among them. Only in a backup when the player allows it. */
    private const val KEY = "flint_key_"

    /** The settings of one game, saved under its number (#). */
    private val PER_GAME =
        listOf("flint_play_#", "flint_game_core_#", "flint_game_shader_#", "cauldron_speed_tip_off_#", "cauldron_pad_game_#_p", "cauldron_pad_game_#_l")
            .map { it to Regex("^" + it.replace("#", "(\\d+)") + "$") }

    /** The game's number in [key], and the key with a # in its place. Null when it isn't about one game. */
    private fun perGame(key: String): Pair<Int, String>? =
        PER_GAME.firstNotNullOfOrNull { (name, r) -> r.find(key)?.groupValues?.get(1)?.toIntOrNull()?.let { it to name } }

    private fun toJson(v: Any?): Any? =
        when (v) {
            is Set<*> -> JSONObject().put("set", JSONArray(v.map { it.toString() }))
            is Long -> JSONObject().put("long", v)
            is Float -> JSONObject().put("float", v.toDouble())
            else -> v
        }

    private fun put(
        e: SharedPreferences.Editor,
        k: String,
        v: Any,
    ): Boolean {
        when (v) {
            is JSONObject ->
                when {
                    v.has("set") -> e.putStringSet(k, v.getJSONArray("set").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() })
                    v.has("long") -> e.putLong(k, v.getLong("long"))
                    v.has("float") -> e.putFloat(k, v.getDouble("float").toFloat())
                    else -> return false
                }
            is Boolean -> e.putBoolean(k, v)
            is Int -> e.putInt(k, v)
            is Long -> e.putLong(k, v)
            // a backup from before kit 33
            is Double -> e.putFloat(k, v.toFloat())
            is String -> e.putString(k, v)
            else -> return false
        }
        return true
    }

    /** The whole backup. [pictures]: what [copyPictures] gave, by the game's file. */
    fun write(
        ctx: Context,
        games: List<Game>,
        pictures: Map<String, JSONObject> = emptyMap(),
    ): JSONObject {
        val settings = JSONObject()
        val own = HashMap<Int, JSONObject>()
        val keys = FlintPrefs.backupKeys(ctx)
        FlintPrefs.p(ctx).all.toSortedMap().forEach { (k, v) ->
            if (k in DEVICE_ONLY || k.startsWith(PICK) || v == null) return@forEach
            if (k.startsWith(KEY) && (!keys || v.toString().isBlank())) return@forEach
            val g = perGame(k)
            if (g == null) settings.put(k, toJson(v)) else own.getOrPut(g.first) { JSONObject() }.put(g.second, toJson(v))
        }
        val list = JSONArray()
        games.forEach { g ->
            val s = own[g.id]
            val p = pictures[g.fileUri]
            val c = Collections.of(ctx, g.fileUri)
            if (s == null && p == null && c.isEmpty() && !g.isFavorite && g.customName.isNullOrBlank()) return@forEach
            list.put(
                name(g).apply {
                    s?.let { put("settings", it) }
                    if (!g.customName.isNullOrBlank()) put(NAME, g.customName)
                    if (g.isFavorite) put("favorite", true)
                    if (c.isNotEmpty()) put("collections", JSONArray(c))
                    p?.let { put("pictures", it) }
                },
            )
        }
        // what a restore still keeps for games that aren't here yet stays in the next backup too
        waiting(ctx).filter { find(it, games) == null }.forEach { list.put(JSONObject(it.toString()).apply { remove("later") }) }
        return JSONObject().put("flint", 1).put("settings", settings).put("games", list)
    }

    /**
     * Takes the settings of a backup, also of an old one. What it doesn't hold stays as it is, so without keys in it this
     * device keeps its own; an empty key counts as none. How many were taken.
     */
    fun readSettings(
        ctx: Context,
        backup: JSONObject,
    ): Int {
        val o = backup.getJSONObject("settings")
        val e = FlintPrefs.p(ctx).edit()
        var n = 0
        o.keys().forEach { k ->
            val v = o.get(k)
            val noKey = k.startsWith(KEY) && v.toString().isBlank()
            if (k !in DEVICE_ONLY && !k.startsWith("flint_setup_") && !k.startsWith(PICK) && !noKey && put(e, k, v)) n++
        }
        e.apply()
        return n
    }

    // --------------------------------------------------------------------------------------------------------- games

    /** The name the player gave the game ("Rename"); the title Cauldron found is not in the backup. */
    private const val NAME = "ownName"

    private fun folder(g: Game) = Uri.decode(g.fileUri).substringAfterLast(':').substringBeforeLast('/', "").trim('/')

    private fun name(g: Game) = JSONObject().put("system", g.systemId).put("file", g.fileName).put("folder", folder(g))

    /** The game a backup means: the same system and file. Of two with one name, the one whose folder is most alike. */
    private fun find(
        o: JSONObject,
        games: List<Game>,
    ): Game? {
        val at = o.optString("folder").split('/').reversed()
        return games.filter { it.systemId == o.optString("system") && it.fileName == o.optString("file") }
            .maxByOrNull { g -> folder(g).split('/').reversed().zip(at).takeWhile { (a, b) -> a.equals(b, true) }.size }
    }

    private fun waitingFile(ctx: Context) = File(ctx.filesDir, "cauldron_restore.json")

    private fun good(t: String) = runCatching { JSONObject(t).getJSONArray("games") }.isSuccess

    private fun waiting(ctx: Context): List<JSONObject> =
        runCatching {
            val f = waitingFile(ctx)
            if (!f.exists()) return emptyList()
            val a = JSONObject(Durable.read(f, ::good).text ?: return emptyList()).getJSONArray("games")
            (0 until a.length()).map { a.getJSONObject(it) }
        }.getOrDefault(emptyList())

    private fun setWaiting(
        ctx: Context,
        list: List<JSONObject>,
    ) {
        val f = waitingFile(ctx)
        if (list.isEmpty()) {
            f.delete()
            Durable.bak(f).delete()
        } else {
            Durable.write(f, JSONObject().put("games", JSONArray(list)).toString(), ::good)
        }
    }

    /** Remembers what the backup says about single games; [applyGames] gives it to them, now and whenever new ones are found. */
    fun keepGames(
        ctx: Context,
        backup: JSONObject,
    ) {
        val a = backup.optJSONArray("games") ?: return
        setWaiting(ctx, (0 until a.length()).mapNotNull { a.optJSONObject(it) })
    }

    /** What came of a restore: settings of single games, pictures, and pictures whose file wasn't there. */
    class Applied(val settings: Int = 0, val pictures: Int = 0, val missing: Int = 0)

    private val lock = Mutex()

    /**
     * Gives every game that is there what the backup kept for it. Runs before every search for artwork, so the player's
     * pictures are back first and the search only gets what is still missing. Right after a restore the backup's picture
     * takes the place of a chosen one; for a game that was found later, a picture chosen meanwhile stays. The same with the
     * game's name, which the search uses.
     */
    suspend fun applyGames(
        ctx: Context,
        db: RetrogradeDatabase,
        placeOf: () -> Place? = { place(ctx, create = false) },
    ): Applied =
        withContext(Dispatchers.IO) {
            if (!waitingFile(ctx).exists()) return@withContext Applied()
            lock.withLock {
                val place = placeOf()
                val games = db.gameDao().flintAll()
                val library = games.map { it.fileUri }.toSet()
                val stay = ArrayList<JSONObject>()
                var settings = 0
                var pictures = 0
                var missing = 0
                // connected but out of reach (the card is not in): the pictures wait for it
                val later = place == null && FlintPrefs.suiteFolder(ctx) != null
                val there = place?.files().orEmpty()
                for (o in waiting(ctx)) {
                    val g = find(o, games)
                    if (g == null) {
                        stay += o.put("later", true)
                        continue
                    }
                    o.optJSONObject("settings")?.let { s ->
                        val e = FlintPrefs.p(ctx).edit()
                        s.keys().forEach { k -> if (PER_GAME.any { it.first == k } && put(e, k.replace("#", g.id.toString()), s.get(k))) settings++ }
                        e.apply()
                    }
                    val named = o.optString(NAME)
                    if (named.isNotBlank()) {
                        db.gameDao().selectById(g.id)?.takeIf { it.customName != named && !(o.optBoolean("later") && !it.customName.isNullOrBlank()) }
                            ?.let { db.gameDao().update(it.copy(customName = named)) }
                    }
                    // on Cauldron's own way, as if the player had pressed it: sharing with Hearth carries it on
                    if (o.optBoolean("favorite")) db.gameDao().selectById(g.id)?.takeIf { !it.isFavorite }?.let { db.gameDao().update(it.copy(isFavorite = true)) }
                    o.optJSONArray("collections")?.let { c -> Collections.found(ctx, (0 until c.length()).map { c.getString(it) }, g.fileUri, library) }
                    val p = o.optJSONObject("pictures") ?: continue
                    if (later) {
                        stay += o.put("later", true).apply { listOf("settings", NAME, "favorite", "collections").forEach { remove(it) } }
                        continue
                    }
                    for (kind in KINDS) {
                        val one = p.optJSONObject(kind) ?: continue
                        if (o.optBoolean("later") && Meta.chosen(ctx, g, kind)) continue
                        val file = one.optString("file")
                        val bytes = if (OWN.matches(file) && file in there) place?.read(file) else null
                        val ok = bytes != null && runCatching { Meta.restorePicture(ctx, db, g, kind, bytes, one.optString("code").ifBlank { "upload" }) }.getOrDefault(false)
                        if (ok) pictures++ else missing++
                    }
                }
                setWaiting(ctx, stay)
                Applied(settings, pictures, missing)
            }
        }

    // ------------------------------------------------------------------------------------------------------ pictures

    private val KINDS = listOf(Pictures.COVER, Pictures.WIDE, Pictures.HERO, Pictures.LOGO)

    /** A picture's name in the folder: what is in it (so each is there only once) and its type. */
    private val OWN = Regex("[0-9a-f]{40}\\.(png|jpg|gif|webp|bmp|img)")

    private const val NO_MEDIA = ".nomedia"

    /** The folder with the pictures; the tests have one of their own. */
    interface Place {
        /** Every file and its size. */
        fun files(): Map<String, Long>

        fun read(name: String): ByteArray?

        fun write(
            name: String,
            bytes: ByteArray,
        ): Boolean

        fun delete(name: String): Boolean
    }

    /** Backups/Artwork/cauldron in the Hearth folder, or null without one. */
    fun place(
        ctx: Context,
        create: Boolean,
    ): Place? {
        var d = SuiteFolder.dir(ctx) ?: return null
        for (p in HearthFolder.artwork("cauldron").split('/')) d = SuiteFolder.sub(d, p, create) ?: return null
        val dir = d
        return object : Place {
            private var seen: MutableMap<String, androidx.documentfile.provider.DocumentFile>? = null

            private fun all() = seen ?: dir.listFiles().filter { it.isFile && it.name != null }.associateBy { it.name!! }.toMutableMap().also { seen = it }

            override fun files() = all().mapValues { it.value.length() }

            override fun read(name: String) = runCatching { all()[name]?.let { f -> ctx.contentResolver.openInputStream(f.uri)?.use { it.readBytes() } } }.getOrNull()

            override fun write(
                name: String,
                bytes: ByteArray,
            ): Boolean =
                runCatching {
                    val f = all()[name] ?: dir.createFile("application/octet-stream", name) ?: return false
                    // Android may give a new file another name; then it isn't the one the backup would look for
                    if (f.name != name) {
                        f.delete()
                        return false
                    }
                    ctx.contentResolver.openOutputStream(f.uri, "wt")?.use { it.write(bytes) } ?: return false
                    all()[name] = f
                    f.length() == bytes.size.toLong()
                }.getOrDefault(false)

            override fun delete(name: String) = runCatching { all().remove(name)?.delete() == true }.getOrDefault(false)
        }
    }

    private fun nameOf(bytes: ByteArray): String {
        fun at(
            i: Int,
            s: String,
        ) = bytes.size >= i + s.length && s.indices.all { bytes[i + it] == s[it].code.toByte() }
        val type =
            when {
                at(1, "PNG") -> "png"
                bytes[0] == 0xFF.toByte() -> "jpg"
                at(0, "GIF") -> "gif"
                at(8, "WEBP") -> "webp"
                at(0, "BM") -> "bmp"
                else -> "img"
            }
        return sha1(bytes) + "." + type
    }

    private fun sha1(bytes: ByteArray) = MessageDigest.getInstance("SHA-1").digest(bytes).joinToString("") { "%02x".format(it) }

    /** What the backup says about the pictures, by the game's file; how many there are, and how many couldn't be copied. */
    class Copied(val games: Map<String, JSONObject>, val count: Int, val failed: Int)

    /** Copies the pictures the player chose or uploaded into [place], only those that aren't there yet. */
    fun copyPictures(
        ctx: Context,
        games: List<Game>,
        place: Place,
    ): Copied {
        val out = HashMap<String, JSONObject>()
        val there = HashMap(place.files())
        // Android's gallery leaves a folder with this file alone
        if (NO_MEDIA !in there) place.write(NO_MEDIA, ByteArray(0))
        var count = 0
        var failed = 0
        for (g in games) {
            for (kind in KINDS) {
                if (!Meta.chosen(ctx, g, kind)) continue
                val f = Meta.pictureFile(ctx, g, kind)?.takeIf { Pictures.isPicture(it) } ?: continue
                val bytes = runCatching { f.readBytes() }.getOrNull() ?: continue
                val name = nameOf(bytes)
                val size = bytes.size.toLong()
                if (there[name] != size) {
                    if (!place.write(name, bytes)) {
                        failed++
                        continue
                    }
                    there[name] = size
                }
                count++
                out.getOrPut(g.fileUri) { JSONObject() }.put(kind, JSONObject().put("file", name).put("code", Meta.pickedCode(ctx, g, kind) ?: "upload"))
            }
        }
        return Copied(out, count, failed)
    }

    /**
     * Deletes the pictures none of the kept [backups] (their texts) names any more. With one that can't be read nothing goes:
     * it may name any of them. Only files with a name as Cauldron gives them.
     */
    fun dropPictures(
        ctx: Context,
        backups: List<String?>,
        place: Place,
    ): Int {
        val named = HashSet<String>()
        fun names(games: JSONArray?) {
            games ?: return
            for (i in 0 until games.length()) {
                val p = games.optJSONObject(i)?.optJSONObject("pictures") ?: continue
                p.keys().forEach { k -> p.optJSONObject(k)?.optString("file")?.let { named += it } }
            }
        }
        for (t in backups) {
            val o = t?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return 0
            names(o.optJSONArray("games"))
        }
        names(JSONArray(waiting(ctx)))
        return place.files().keys.filter { OWN.matches(it) && it !in named }.count { place.delete(it) }
    }

    /**
     * At the start: a picture the player chose whose file is gone comes back from the backup folder, from the newest of the
     * [backups] (their texts, the newest first) that names just this picture. How many came back.
     */
    suspend fun bringBack(
        ctx: Context,
        db: RetrogradeDatabase,
        placeOf: () -> Place? = { place(ctx, create = false) },
        backups: () -> List<String> = { ownBackups(ctx) },
    ): Int =
        withContext(Dispatchers.IO) {
            val gone = db.gameDao().flintAll().flatMap { g -> KINDS.mapNotNull { k -> Meta.goneCode(ctx, g, k)?.let { Triple(g, k, it) } } }
            if (gone.isEmpty()) return@withContext 0
            lock.withLock {
                val place = placeOf() ?: return@withLock 0
                val there = place.files()
                val named = backups().mapNotNull { t -> runCatching { JSONObject(t).optJSONArray("games") }.getOrNull() }.map { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } }
                gone.count { (g, k, code) ->
                    val file =
                        named.firstNotNullOfOrNull { list ->
                            list.filter { find(it, listOf(g)) != null }.mapNotNull { it.optJSONObject("pictures")?.optJSONObject(k) }
                                .firstOrNull { it.optString("code") == code }?.optString("file")?.takeIf { OWN.matches(it) && it in there }
                        }
                    val bytes = file?.let { place.read(it) }
                    bytes != null && runCatching { Meta.restorePicture(ctx, db, g, k, bytes, code) }.getOrDefault(false)
                }
            }
        }

    /** Cauldron's own backups in the Hearth folder (and the old place), the newest first. */
    private fun ownBackups(ctx: Context): List<String> =
        SuiteFolder.backupPlaces(ctx, create = false).flatMap { it.listFiles().toList() }.filter { isOwn(it.name) }
            .sortedByDescending { (it.name ?: "").substringAfter("-backup-") }.mapNotNull { SuiteFolder.read(ctx, it) }

    /** Whether [name] is one of Cauldron's own backups. */
    fun isOwn(name: String?) = name != null && (name.startsWith("cauldron-backup-") || name.startsWith("flint-backup-")) && name.endsWith(".json")

    // ------------------------------------------------------------------------------------------------ the weekly backup

    /** So many backups stay, those made by hand among them, as in Hearth. */
    const val KEEP = 10

    private const val WEEK = 7L * 24 * 3600 * 1000

    /** The time in a backup's name. */
    fun stamp(at: Long = System.currentTimeMillis()): String = java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US).format(java.util.Date(at))

    private val DATED = Regex("(cauldron|flint)-backup-\\d{8}-\\d{4,6}\\.json")

    /**
     * Which of the files [names] in one folder go, so that ten stay: Cauldron's own backups with the oldest dates. One that got
     * another name stays. [fresh], the one just written, is never among them: after the device's clock was set back its
     * name can look like the oldest.
     */
    fun tooOld(
        names: List<String>,
        fresh: String,
    ): Set<String> =
        names.filter { DATED.matches(it) && it != fresh }.sortedByDescending { it.substringAfter("-backup-") }.drop(if (fresh in names) KEEP - 1 else KEEP).toSet()

    /** The same text for the same content, whatever order Android gives it in. */
    private fun plain(v: Any?): String =
        when (v) {
            is JSONObject -> v.keys().asSequence().toList().sorted().joinToString(",", "{", "}") { it + ":" + plain(v.opt(it)) }
            is JSONArray -> (0 until v.length()).map { plain(v.opt(it)) }.sorted().joinToString(",", "[", "]")
            else -> v.toString()
        }

    /** A short print of what [backup] holds, with the pictures it names: another one means something has changed since. */
    fun print(backup: JSONObject): String {
        val o = JSONObject(backup.toString())
        // only where the player was last: no reason for a backup
        o.getJSONObject("settings").remove("flint_last_tab")
        return sha1(plain(o).toByteArray())
    }

    /** A week since the last backup, by hand or by itself. A clock that was set back counts as due. */
    fun due(
        ctx: Context,
        now: Long = System.currentTimeMillis(),
    ): Boolean = FlintPrefs.weeklyBackup(ctx) && FlintPrefs.setupDone(ctx) && now - FlintPrefs.lastBackup(ctx) !in 0 until WEEK

    /**
     * At the start, as in Hearth: a backup by itself, only with the Hearth folder within reach and only when something changed
     * since the last one. Pictures that couldn't be copied are tried again first: one that works now is a change, one that
     * fails again is none, so a picture that can never be copied doesn't push out older backups.
     */
    suspend fun weekly(
        ctx: Context,
        db: RetrogradeDatabase,
        now: Long = System.currentTimeMillis(),
    ): Done? = if (due(ctx, now)) toHearth(ctx, db, stamp(now), onlyWhenChanged = true).takeIf { it.written } else null

    /** What a backup into the Hearth folder did. [notFound]: the folder isn't there now (its SD card is out), so nothing was written. [unchanged]: the last one holds it all. */
    class Done(val written: Boolean, val pictures: Int, val failed: Int, val notFound: Boolean = false, val unchanged: Boolean = false)

    /** What came of the backup before an update. [question]: why there is none, to ask whether to go on; null when nothing has to be asked. */
    class BeforeUpdate(val question: String? = null, val failed: Int = 0)

    /**
     * Right before Android installs an update (the guide, "A backup before every update"): a backup by the rules of the weekly one, also
     * with "Weekly backup" off. Without a Hearth folder none can be made, so it asks first. Never throws, so the update always goes on
     * or asks.
     */
    suspend fun beforeUpdate(
        ctx: Context,
        db: RetrogradeDatabase,
        now: Long = System.currentTimeMillis(),
    ): BeforeUpdate {
        if (FlintPrefs.suiteFolder(ctx) == null) return BeforeUpdate("Cauldron has no Hearth folder, so it can't make a backup first. You can connect one in Settings, Hearth.")
        val r =
            try {
                toHearth(ctx, db, stamp(now), onlyWhenChanged = true)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        return when {
            r?.notFound == true -> BeforeUpdate("The Hearth folder can't be reached, so Cauldron could not make a backup first. Is its SD card out?")
            r == null || !(r.written || r.unchanged) -> BeforeUpdate("Cauldron could not write a backup into the Hearth folder first. Is there room for it?")
            else -> BeforeUpdate(failed = if (r.written) r.failed else 0)
        }
    }

    /** Whether a backup of Cauldron's own is in Hearth/Backups; a copy in the old place doesn't count. */
    private fun anyInHearth(ctx: Context) = SuiteFolder.sub(SuiteFolder.dir(ctx), HearthFolder.BACKUPS, false)?.listFiles().orEmpty().any { it.isFile && isOwn(it.name) }

    /**
     * A whole backup into the Hearth folder (and, for a few versions, the old place): the pictures first, then the file that
     * names them. [onlyWhenChanged]: none when it would hold what the last one held, as long as there still is one.
     */
    suspend fun toHearth(
        ctx: Context,
        db: RetrogradeDatabase,
        stamp: String,
        onlyWhenChanged: Boolean = false,
    ): Done =
        withContext(Dispatchers.IO) {
            lock.withLock {
                if (SuiteFolder.dir(ctx) == null) return@withLock Done(false, 0, 0, notFound = true)
                val games = db.gameDao().flintAll()
                val place = place(ctx, create = true)
                // the backup is written also when the folder for the pictures can't be: then all of them count as not copied
                val copied =
                    place?.let { runCatching { copyPictures(ctx, games, it) }.getOrNull() }
                        ?: Copied(emptyMap(), 0, games.sumOf { g -> KINDS.count { Meta.chosen(ctx, g, it) && Meta.pictureFile(ctx, g, it) != null } })
                val backup = write(ctx, games, copied.games)
                val print = print(backup)
                if (onlyWhenChanged && print == FlintPrefs.backupPrint(ctx) && anyInHearth(ctx)) return@withLock Done(false, copied.count, copied.failed, unchanged = true)
                val places = SuiteFolder.backupTargets(ctx)
                val name = HearthFolder.backupPrefix("cauldron") + stamp + ".json"
                val written = places.filter { SuiteFolder.writeFile(ctx, it, name, backup.toString(2)) }
                // the newest ten stay, in each place; only where the new one was written
                written.forEach { d ->
                    runCatching {
                        val files = d.listFiles().filter { it.isFile }
                        val go = tooOld(files.mapNotNull { it.name }, name)
                        files.filter { it.name in go }.forEach { it.delete() }
                    }
                }
                if (written.isNotEmpty()) FlintPrefs.setLastBackup(ctx, System.currentTimeMillis(), print)
                if (written.isNotEmpty() && place != null) {
                    runCatching { dropPictures(ctx, places.flatMap { it.listFiles().toList() }.filter { isOwn(it.name) }.map { SuiteFolder.read(ctx, it) }, place) }
                }
                Done(written.isNotEmpty(), copied.count, copied.failed)
            }
        }
}
