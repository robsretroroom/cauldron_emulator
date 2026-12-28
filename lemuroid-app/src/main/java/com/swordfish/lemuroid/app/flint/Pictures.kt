package com.swordfish.lemuroid.app.flint

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Pictures are never lost (FIRELIGHT.md, "Shared parts"): Cauldron's own version. Covers, backgrounds, logos and wide
// capsules are files Cauldron keeps; what each game uses is noted in a library file. Nothing in here touches Android, so
// the tests run it as it is (PicturesTest).

/**
 * Saving a file so that it survives the device going off at any moment: one writer at a time, to a temporary file that is
 * flushed to the disk and then renamed. The last good copy stays beside it (name.bak) and is read when the file is broken.
 * A broken file is never taken for an empty library: it is kept as name.broken before anything is written over it.
 */
object Durable {
    private val lock = Any()

    /** What [read] found: the text, where it came from, and whether the file itself was broken. */
    class Read(val text: String?, val fromBackup: Boolean, val broken: Boolean)

    fun bak(file: File) = File(file.path + ".bak")

    private fun tmp(file: File) = File(file.path + ".tmp")

    /** Reads [file], or its last good copy when [file] is missing, empty or not [good]. */
    fun read(
        file: File,
        good: (String) -> Boolean,
    ): Read =
        synchronized(lock) {
            val main = runCatching { file.takeIf { it.exists() }?.readText() }.getOrNull()
            if (main != null && main.isNotBlank() && runCatching { good(main) }.getOrDefault(false)) return Read(main, false, false)
            val broken = file.exists()
            val backup = runCatching { bak(file).takeIf { it.exists() }?.readText() }.getOrNull()
            if (backup != null && backup.isNotBlank() && runCatching { good(backup) }.getOrDefault(false)) return Read(backup, true, broken)
            Read(null, false, broken)
        }

    /**
     * Writes [text] to [file]. The copy that is there now becomes the backup only when it is [good]; a broken one is kept as
     * name.broken (once) and the backup stays as it is.
     */
    fun write(
        file: File,
        text: String,
        good: (String) -> Boolean,
    ) = synchronized(lock) {
        file.parentFile?.mkdirs()
        val t = tmp(file)
        FileOutputStream(t).use { o ->
            o.write(text.toByteArray(Charsets.UTF_8))
            o.flush()
            o.fd.sync()
        }
        if (file.exists()) {
            val now = runCatching { file.readText() }.getOrNull()
            if (now != null && now.isNotBlank() && runCatching { good(now) }.getOrDefault(false)) {
                // the good copy becomes the backup in one step; if the device goes off right now, the backup is read
                if (!file.renameTo(bak(file))) throw IOException("Could not keep the last good copy of " + file.name)
            } else {
                val kept = File(file.path + ".broken")
                if (!kept.exists()) runCatching { file.copyTo(kept) }
            }
        }
        if (!t.renameTo(file)) throw IOException("Could not save " + file.name)
        syncDir(file.parentFile)
    }

    /** Makes a rename in [dir] reach the disk as well (where the system allows it). */
    fun syncDir(dir: File?) {
        if (dir == null) return
        runCatching { java.nio.channels.FileChannel.open(dir.toPath(), java.nio.file.StandardOpenOption.READ).use { it.force(true) } }
    }
}

object Pictures {
    /** The kinds of picture a game can have. */
    const val COVER = "cover"
    const val HERO = "hero"
    const val LOGO = "logo"
    const val WIDE = "wide"
    val ART_KINDS = listOf(HERO, LOGO, WIDE)

    /**
     * A name for a game that never changes: a short code of where its file is (its fileUri). Not the number the database
     * gives it, which it can give out again to another game.
     */
    fun code(fileUri: String): String =
        MessageDigest.getInstance("SHA-1").digest(fileUri.toByteArray()).joinToString("") { "%02x".format(it) }.take(12)

    /** A new file's name: the game, the kind and the time, so it is known again without the library file. */
    fun fileName(
        fileUri: String,
        kind: String,
        time: Long = System.currentTimeMillis(),
    ) = code(fileUri) + "-" + kind + "-" + time + ".img"

    /** The newest picture in [dir] of the game with [fileUri] and [kind], by its name; null when there is none that is a picture. */
    fun newest(
        dir: File,
        fileUri: String,
        kind: String,
    ): File? {
        val start = code(fileUri) + "-" + kind + "-"
        return dir.listFiles()
            ?.filter { it.name.startsWith(start) && it.name.endsWith(".img") }
            ?.sortedByDescending { it.name.removePrefix(start).removeSuffix(".img").toLongOrNull() ?: 0L }
            ?.firstOrNull { isPicture(it) }
    }

    /**
     * Whether [head], the first bytes of a file, are those of a picture: PNG, JPEG, GIF, WebP, BMP, or HEIF and AVIF (what
     * many phones' galleries hand over). An error page is not one.
     */
    fun looksLikePicture(head: ByteArray): Boolean {
        fun at(
            i: Int,
            vararg b: Int,
        ) = head.size >= i + b.size && b.indices.all { head[i + it] == b[it].toByte() }
        return at(0, 0x89, 0x50, 0x4E, 0x47) ||
            at(0, 0xFF, 0xD8, 0xFF) ||
            at(0, 0x47, 0x49, 0x46, 0x38) ||
            (at(0, 0x52, 0x49, 0x46, 0x46) && at(8, 0x57, 0x45, 0x42, 0x50)) ||
            at(0, 0x42, 0x4D) ||
            at(4, 0x66, 0x74, 0x79, 0x70)
    }

    /** A file that is really a picture: there, not empty, not only zeros, and a picture by its first bytes. */
    fun isPicture(f: File): Boolean {
        if (!f.isFile || f.length() < 16) return false
        return runCatching {
            f.inputStream().use { i ->
                val head = ByteArray(4096)
                val n = i.read(head)
                if (n < 16) return@use false
                // only zeros: what is left of a file that was never written to the disk
                if ((0 until n).all { head[it] == 0.toByte() }) return@use false
                looksLikePicture(head.copyOf(n))
            }
        }.getOrDefault(false)
    }

    /**
     * Saves a new picture: [fill] writes it into a temporary file, which is flushed to the disk, checked to be a picture,
     * and only then renamed to [dest]. Returns [dest], or null (and nothing is left behind) when it was no picture.
     */
    fun save(
        dest: File,
        fill: (File) -> Unit,
    ): File? {
        dest.parentFile?.mkdirs()
        val t = File(dest.path + ".part")
        try {
            fill(t)
            FileOutputStream(t, true).use { it.fd.sync() }
            if (!isPicture(t)) {
                t.delete()
                return null
            }
            if (!t.renameTo(dest)) {
                t.delete()
                return null
            }
            Durable.syncDir(dest.parentFile)
            return dest
        } catch (e: Exception) {
            t.delete()
            throw e
        }
    }
}

/**
 * A short log of what happened to the pictures: saved, replaced, linked again, lost, removed, and why. No web addresses,
 * they can hold a login. The player can copy it (Settings, Library).
 */
object PictureLog {
    @Volatile var dir: File? = null
    private const val MAX = 300
    private val lock = Any()

    private fun file() = dir?.let { File(it, "cauldron-pictures.log") }

    fun add(line: String) {
        val f = file() ?: return
        // an address never goes in, whatever the caller wrote
        val clean = line.replace(Regex("https?://\\S+"), "(address)")
        synchronized(lock) {
            runCatching {
                val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(Date())
                val lines = (if (f.exists()) f.readLines() else emptyList()) + "$stamp  $clean"
                f.writeText(lines.takeLast(MAX).joinToString("\n") + "\n")
            }
        }
    }

    fun text(): String = synchronized(lock) { runCatching { file()?.readText() }.getOrNull().orEmpty() }
}

/** Hero, logo and wide capsule of a game, as files Cauldron keeps, and a note of its cover. */
data class ArtFiles(
    val hero: String? = null,
    val logo: String? = null,
    val wide: String? = null,
    /** A source has answered for this game at least once. */
    val tried: Boolean = false,
    /** The player chose or uploaded one, so automatic passes leave them. */
    val picked: Boolean = false,
    /** The cover file in use (the database has it too; this copy brings it back when the database loses it). */
    val cover: String? = null,
    /** The kinds the player removed: they don't come back by themselves. */
    val removed: Set<String> = emptySet(),
    /** The kinds every source answered for without having one: not searched for again by itself. */
    val none: Set<String> = emptySet(),
) {
    fun of(kind: String): String? =
        when (kind) {
            Pictures.WIDE -> wide
            Pictures.LOGO -> logo
            Pictures.COVER -> cover
            else -> hero
        }

    fun with(
        kind: String,
        path: String?,
    ): ArtFiles =
        when (kind) {
            Pictures.WIDE -> copy(wide = path)
            Pictures.LOGO -> copy(logo = path)
            Pictures.COVER -> copy(cover = path)
            else -> copy(hero = path)
        }

    fun isEmpty() = hero == null && logo == null && wide == null && cover == null && removed.isEmpty() && none.isEmpty() && !tried && !picked
}

/** A game as the check at the start sees it: its number now, its file, its name, and the cover file the database has. */
data class PictureGame(val id: Int, val fileUri: String, val title: String, val coverPath: String?)

/**
 * The library of pictures: for each game (by its file, never by its number) which pictures it uses, which kinds the player
 * removed and which no source has. Saved with [Durable]. [artDir] and [coversDir] hold the pictures themselves.
 */
class PictureBook(private val file: File, val artDir: File, val coversDir: File) {
    private var map: MutableMap<String, ArtFiles>? = null

    /** The file was broken and no good copy was there: started empty, the broken file is kept beside it. */
    @Volatile var damaged = false
        private set

    /** The games whose pictures the last [check] found lost (by file), to fetch again when automatic artwork is on. */
    @Volatile var lastLost: Set<String> = emptySet()
        private set

    /** Player changes per game and kind, so a search that began before one doesn't overwrite it. */
    private val stamps = HashMap<String, Int>()

    private val running = HashMap<String, kotlinx.coroutines.sync.Mutex>()

    /**
     * One search per game at a time: [wait] (fetched by hand) waits for a running one; a search by itself gives way and
     * returns null.
     */
    suspend fun <T> oneSearch(
        key: String,
        wait: Boolean,
        block: suspend () -> T,
    ): T? {
        val lock = synchronized(running) { running.getOrPut(key) { kotlinx.coroutines.sync.Mutex() } }
        if (!wait && !lock.tryLock()) return null
        if (wait) lock.lock()
        try {
            return block()
        } finally {
            lock.unlock()
        }
    }

    private fun valid(text: String) = runCatching { org.json.JSONObject(text) }.isSuccess

    @Synchronized
    private fun all(): MutableMap<String, ArtFiles> {
        map?.let { return it }
        val r = Durable.read(file) { valid(it) }
        val m = HashMap<String, ArtFiles>()
        if (r.text != null) {
            val root = org.json.JSONObject(r.text)
            root.keys().forEach { k ->
                val o = root.getJSONObject(k)
                fun s(n: String) = o.optString(n, "").ifBlank { null }
                fun set(n: String) = o.optJSONArray(n)?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } ?: emptySet()
                m[k] = ArtFiles(s("hero"), s("logo"), s("wide"), o.optBoolean("tried", false), o.optBoolean("picked", false), s("cover"), set("removed"), set("none"))
            }
            if (r.fromBackup) PictureLog.add("The pictures library was broken: read its last good copy")
        } else if (r.broken) {
            damaged = true
            PictureLog.add("The pictures library was broken and had no good copy: started empty, the broken file is kept")
        }
        map = m
        return m
    }

    @Synchronized
    private fun save() {
        val root = org.json.JSONObject()
        all().forEach { (k, a) ->
            if (a.isEmpty()) return@forEach
            root.put(
                k,
                org.json.JSONObject().apply {
                    a.hero?.let { put("hero", it) }
                    a.logo?.let { put("logo", it) }
                    a.wide?.let { put("wide", it) }
                    a.cover?.let { put("cover", it) }
                    put("tried", a.tried)
                    put("picked", a.picked)
                    if (a.removed.isNotEmpty()) put("removed", org.json.JSONArray(a.removed.sorted()))
                    if (a.none.isNotEmpty()) put("none", org.json.JSONArray(a.none.sorted()))
                },
            )
        }
        Durable.write(file, root.toString()) { valid(it) }
    }

    @Synchronized
    fun get(key: String): ArtFiles = all()[key] ?: ArtFiles()

    /** Changes the entry of [key] and saves it at once. */
    @Synchronized
    fun edit(
        key: String,
        f: (ArtFiles) -> ArtFiles,
    ): ArtFiles {
        val m = all()
        val n = f(m[key] ?: ArtFiles())
        m[key] = n
        save()
        return n
    }

    @Synchronized
    fun stamp(
        key: String,
        kind: String,
    ): Int = stamps["$key|$kind"] ?: 0

    @Synchronized
    private fun bump(
        key: String,
        kind: String,
    ) {
        stamps["$key|$kind"] = stamp(key, kind) + 1
    }

    /**
     * A new picture of [kind] for the game with [fileUri]: [fill] writes it, it is checked and saved as a file, noted, and
     * only then is the old file deleted (unless [keepOld], the picture window, which deletes when it closes). [byPlayer]: the
     * player chose it, so a removed kind counts again and a search running now leaves it. Returns the new file, or null.
     */
    fun replace(
        fileUri: String,
        kind: String,
        byPlayer: Boolean,
        keepOld: Boolean,
        why: String,
        fill: (File) -> Unit,
    ): File? {
        val dir = if (kind == Pictures.COVER) coversDir else artDir
        val dest = Pictures.save(File(dir, Pictures.fileName(fileUri, kind)), fill) ?: run {
            PictureLog.add("Not saved: the $kind for ${Pictures.code(fileUri)} was no picture ($why)")
            return null
        }
        val old = get(fileUri).of(kind)
        if (byPlayer) bump(fileUri, kind)
        edit(fileUri) { a ->
            val n = a.with(kind, dest.path)
            if (byPlayer) n.copy(tried = true, picked = n.picked || kind != Pictures.COVER, removed = n.removed - kind, none = n.none - kind) else n.copy(tried = true)
        }
        PictureLog.add((if (old != null) "Replaced" else "Saved") + " the $kind of ${Pictures.code(fileUri)} ($why)")
        if (!keepOld && old != null && old != dest.path) File(old).delete()
        return dest
    }

    /** Makes a file that is already kept the picture of [kind] again (a choice taken back in the picture window). */
    fun use(
        fileUri: String,
        kind: String,
        path: String,
    ) {
        bump(fileUri, kind)
        edit(fileUri) { a -> a.with(kind, path).copy(picked = a.picked || kind != Pictures.COVER, removed = a.removed - kind, none = a.none - kind) }
    }

    /** The player removed the picture of [kind]: it stays removed until the player chooses one or fetches again by hand. */
    fun remove(
        fileUri: String,
        kind: String,
        keepFile: Boolean,
    ) {
        val old = get(fileUri).of(kind)
        bump(fileUri, kind)
        edit(fileUri) { a -> a.with(kind, null).copy(removed = a.removed + kind) }
        PictureLog.add("Removed the $kind of ${Pictures.code(fileUri)} (the player)")
        if (!keepFile && old != null) File(old).delete()
    }

    /** Fetching by hand: what the player removed, and what no source had, may come back. */
    fun allowAgain(fileUri: String) {
        if (get(fileUri).let { it.removed.isEmpty() && it.none.isEmpty() }) return
        edit(fileUri) { it.copy(removed = emptySet(), none = emptySet()) }
    }

    /** "Get missing artwork" asks again for what no source had. What the player removed stays away. */
    fun askAgain(fileUri: String) {
        if (get(fileUri).none.isNotEmpty()) edit(fileUri) { it.copy(none = emptySet()) }
    }

    /** None of the game's wide capsule, background and logo is the player's own choice any more. */
    fun nothingPicked(fileUri: String) {
        if (get(fileUri).picked) edit(fileUri) { it.copy(picked = false) }
    }

    /** What [kind] of [fileUri] uses now, if it is really a picture. */
    fun valid(
        fileUri: String,
        kind: String,
    ): String? = get(fileUri).of(kind)?.takeIf { Pictures.isPicture(File(it)) }

    /** The kinds a search by itself looks for: missing, not removed by the player, not known to be nowhere. */
    fun wanted(
        fileUri: String,
        kinds: List<String> = Pictures.ART_KINDS,
    ): List<String> {
        val a = get(fileUri)
        return kinds.filter { k -> k !in a.removed && k !in a.none && a.of(k).let { it == null || !File(it).exists() || File(it).length() == 0L } }
    }

    /**
     * What a search found, applied on what is noted now, not on what was noted when it began: a kind the player changed
     * meanwhile ([since], from [stamp]) or that has a picture now is left as it is. [answered]: whether every source asked
     * answered; then a kind none of them had is noted as nowhere, so it isn't searched for at every start.
     */
    fun found(
        fileUri: String,
        kinds: List<String>,
        since: Map<String, Int>,
        got: Map<String, String?>,
        anyAnswered: Boolean,
        allAnswered: Boolean,
        /** Fetched by hand: a found picture replaces the one there (which goes only once the new one is saved). */
        replaceExisting: Boolean = false,
        download: (String, File) -> Unit,
    ): Int {
        var n = 0
        for (k in kinds) {
            if (stamp(fileUri, k) != (since[k] ?: 0)) continue
            val a = get(fileUri)
            if (k in a.removed) continue
            val has = a.of(k)?.let { Pictures.isPicture(File(it)) } == true
            if (has && !replaceExisting) continue
            val url = got[k]
            if (url != null) {
                val saved = runCatching { replace(fileUri, k, byPlayer = false, keepOld = false, why = "found by the search") { f -> download(url, f) } }.getOrNull()
                if (saved != null) n++
            } else if (allAnswered && !has) {
                edit(fileUri) { it.copy(none = it.none + k) }
                PictureLog.add("No source has the $k of ${Pictures.code(fileUri)}: not searched for again by itself")
            }
        }
        if (anyAnswered) edit(fileUri) { it.copy(tried = true) }
        return n
    }

    /**
     * The check at every start: what is noted is compared with the files. A noted picture whose file is gone, empty or only
     * zeros is lost; a file of the game that is still there is linked again without the internet. A lost one with no file is
     * dropped, so it can be fetched again. Pictures the player removed stay removed. Returns the cover each game should
     * have in the database now, where that differs from [PictureGame.coverPath] (null: none).
     */
    fun check(games: List<PictureGame>): Map<Int, String?> {
        val covers = HashMap<Int, String?>()
        val changes = HashMap<String, Pair<ArtFiles, ArtFiles>>()
        val lost = HashSet<String>()
        for (g in games) {
            val key = g.fileUri
            val a = get(key)
            var n = a
            for (k in Pictures.ART_KINDS) {
                val path = n.of(k)
                if (path != null && Pictures.isPicture(File(path))) continue
                if (k in n.removed) {
                    if (path != null) n = n.with(k, null)
                    continue
                }
                val again = Pictures.newest(artDir, key, k)
                if (again != null) {
                    n = n.with(k, again.path)
                    PictureLog.add((if (path == null) "Linked again" else "Lost, linked again") + ": the $k of ${g.title}")
                } else if (path != null) {
                    n = n.with(k, null)
                    lost += key
                    PictureLog.add("Lost: the $k of ${g.title} (the file is gone or empty)")
                }
            }
            // the cover: the database's own, Cauldron's note of it, or a file of the game that is still there
            val own = g.coverPath?.takeIf { File(it).parentFile?.path == coversDir.path }
            val ownOk = own != null && Pictures.isPicture(File(own))
            when {
                ownOk -> if (n.cover != own) n = n.copy(cover = own)
                Pictures.COVER in n.removed -> {
                    if (own != null) covers[g.id] = null
                    if (n.cover != null) n = n.copy(cover = null)
                }
                g.coverPath != null && own == null -> {} // a cover from elsewhere (Lemuroid's own): left alone
                else -> {
                    val again = n.cover?.let { File(it) }?.takeIf { Pictures.isPicture(it) } ?: Pictures.newest(coversDir, key, Pictures.COVER)
                    if (again != null) {
                        covers[g.id] = again.path
                        n = n.copy(cover = again.path)
                        PictureLog.add((if (own == null) "Linked again" else "Lost, linked again") + ": the cover of ${g.title}")
                    } else if (own != null || n.cover != null) {
                        if (own != null) covers[g.id] = null
                        n = n.copy(cover = null)
                        lost += key
                        PictureLog.add("Lost: the cover of ${g.title} (the file is gone or empty)")
                    }
                }
            }
            if (n != a) changes[key] = a to n
        }
        lastLost = lost
        // saved once for all games; an entry the player changed while this looked stays as the player left it
        if (changes.isNotEmpty()) {
            synchronized(this) {
                val m = all()
                var any = false
                changes.forEach { (k, v) ->
                    if ((m[k] ?: ArtFiles()) == v.first) {
                        m[k] = v.second
                        any = true
                    }
                }
                if (any) save()
            }
        }
        return covers
    }

    /** A game whose file moved or was renamed: its pictures and their entries go with it, so nothing is lost or fetched again. */
    fun moved(
        oldUri: String,
        newUri: String,
    ) {
        if (oldUri == newUri) return
        synchronized(this) {
            val m = all()
            val a = m.remove(oldUri) ?: return
            m[newUri] = a
            save()
        }
        PictureLog.add("Moved: the pictures of ${Pictures.code(oldUri)} now belong to ${Pictures.code(newUri)}")
    }
}
