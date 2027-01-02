package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * Favorites and hidden games shared with Hearth, both ways, format v1 as agreed with Hearth.
 *
 * - Each app writes only its own file (Cauldron: cauldron-shared.json) and reads the other's (hearth-shared.json), in Hearth/Shared
 *   and, for a few versions, in the old place Documents/Hearth too. Hearth's file read from both counts per game and field: the newer time wins.
 * - A game's key is its path after the last folder named "Roms" (case ignored), with "/"; without such a folder, the full path.
 * - "fav"/"favAt" and "hidden"/"hiddenAt" are merged separately: the newer time wins. A missing entry counts as never set.
 *   Removing is written as false with a new time; entries are never deleted.
 * - Each file is a complete snapshot: Cauldron also writes what it took from Hearth's file, with the original times, and keeps
 *   every entry and field it does not know (an unmounted SD card, a moved ROM, newer fields).
 * - A file that does not parse counts as not there. The other app's file is never changed or deleted.
 * - Cauldron writes through the folder access Android gave it, straight into its file, emptied first ("wt").
 *
 * The last snapshot is also kept in Cauldron's own storage: comparing with it shows what was changed in Cauldron since.
 * While the Hearth folder isn't there (its SD card is out) only this one is written, with the time of each change, and nothing
 * goes to the old place instead. The first round with the folder back writes the shared file.
 */
object SharedFavorites {
    const val OWN = "cauldron-shared.json"
    const val OTHER = "hearth-shared.json"
    private val lock = Mutex()

    /** The key of a game: "snes/Chrono Trigger.sfc" for a file in .../Roms/snes. Works for paths and Android document links. */
    fun keyOf(pathOrUri: String): String {
        var p = Uri.decode(pathOrUri)
        if (p.startsWith("content://")) {
            // .../document/primary:Hearth/Roms/snes/x.sfc  ->  primary:Hearth/Roms/snes/x.sfc
            p = p.substringAfterLast("/document/", p)
            val vol = p.substringBefore(':', "")
            val rest = p.substringAfter(':')
            p = if (vol.isEmpty()) rest else if (vol == "primary") "/storage/emulated/0/$rest" else "/storage/$vol/$rest"
        }
        p = p.replace('\\', '/')
        val parts = p.split('/')
        val i = parts.indexOfLast { it.equals("Roms", ignoreCase = true) }
        return if (i >= 0 && i < parts.size - 1) parts.drop(i + 1).joinToString("/") else p
    }

    private class Entry(val key: String, val json: JSONObject) {
        fun fav(): Boolean? = if (json.has("fav")) json.optBoolean("fav") else null

        fun favAt(): Long = json.optLong("favAt", 0L)

        fun hidden(): Boolean? = if (json.has("hidden")) json.optBoolean("hidden") else null

        fun hiddenAt(): Long = json.optLong("hiddenAt", 0L)
    }

    /** Entries by lower-case key; a file that is missing, unreadable or of another format gives null. */
    private fun parse(text: String?): Pair<JSONObject, Map<String, Entry>>? {
        if (text.isNullOrBlank()) return null
        return runCatching {
            val root = JSONObject(text)
            if (root.optInt("format", -1) != 1) return null
            val games = root.optJSONObject("games") ?: JSONObject()
            val out = LinkedHashMap<String, Entry>()
            games.keys().forEach { k -> games.optJSONObject(k)?.let { out[k.lowercase()] = Entry(k, it) } }
            root to out
        }.getOrNull()
    }

    /** Hearth/Shared (made when missing), then the old place, Documents/Hearth. */
    private fun places(ctx: Context): List<DocumentFile> = SuiteFolder.sharedPlaces(ctx, create = true)

    private fun readDoc(
        ctx: Context,
        f: DocumentFile?,
    ): String? = runCatching { f?.uri?.let { u -> ctx.contentResolver.openInputStream(u)?.use { it.bufferedReader().readText() } } }.getOrNull()

    private fun baseline(ctx: Context) = File(ctx.filesDir, OWN)

    /** True when Hearth writes its exchange file, so its favorites and hidden games come from there and not from its backup. */
    fun hearthWrites(ctx: Context): Boolean = places(ctx).any { it.findFile(OTHER) != null }

    /**
     * One round: Cauldron's changes since the last round are stamped with the current time, merged with Hearth's file
     * (newer time wins, per field), applied to Cauldron's library, and written to Cauldron's file. Returns how many games changed here.
     */
    suspend fun sync(
        ctx: Context,
        db: RetrogradeDatabase,
    ): Int =
        lock.withLock {
            withContext(Dispatchers.IO) {
                if (!FlintPrefs.shareWithHearth(ctx)) return@withContext 0
                val dirs = places(ctx)
                val away = SuiteFolder.away(ctx)
                if (dirs.isEmpty() && !away) return@withContext 0
                val now = System.currentTimeMillis()

                // what Cauldron wrote last time: its own copy first, the shared file if that copy is gone
                val ownText = runCatching { baseline(ctx).takeIf { it.exists() }?.readText() }.getOrNull() ?: dirs.firstNotNullOfOrNull { readDoc(ctx, it.findFile(OWN)) }
                val (ownRoot, own) = parse(ownText) ?: (JSONObject() to emptyMap())
                val merged = LinkedHashMap<String, Entry>()
                own.forEach { (k, e) -> merged[k] = Entry(e.key, JSONObject(e.json.toString())) }

                // 1. changes made in Cauldron since then get the current time
                val games = db.gameDao().flintAll()
                val hidden = FlintPrefs.hidden(ctx)
                val byKey = HashMap<String, Game>()
                for (g in games) {
                    val key = keyOf(g.fileUri)
                    val lk = key.lowercase()
                    byKey[lk] = g
                    val e = merged[lk]
                    val fav = g.isFavorite
                    val hid = HearthLink.nameOf(g.fileUri) in hidden
                    if (e == null) {
                        // never written: only what is set needs an entry. Favorites from before sharing have no time (0); once
                        // there is a snapshot, a new one was set since then
                        if (fav || hid) {
                            val at = if (ownText == null) 0L else now
                            val o = JSONObject()
                            if (fav) o.put("fav", true).put("favAt", at)
                            if (hid) o.put("hidden", true).put("hiddenAt", at)
                            merged[lk] = Entry(key, o)
                        }
                    } else {
                        if ((e.fav() ?: false) != fav) e.json.put("fav", fav).put("favAt", now)
                        if ((e.hidden() ?: false) != hid) e.json.put("hidden", hid).put("hiddenAt", now)
                    }
                }

                // 2. Hearth's file: per field, the newer time wins; entries only Hearth knows are taken whole
                dirs.mapNotNull { parse(readDoc(ctx, it.findFile(OTHER)))?.second }.flatMap { it.entries }.forEach { (lk, h) ->
                    val e = merged[lk]
                    if (e == null) {
                        merged[lk] = Entry(h.key, JSONObject(h.json.toString()))
                    } else {
                        if (h.fav() != null && (e.fav() == null || h.favAt() > e.favAt())) e.json.put("fav", h.fav()!!).put("favAt", h.favAt())
                        if (h.hidden() != null && (e.hidden() == null || h.hiddenAt() > e.hiddenAt())) e.json.put("hidden", h.hidden()!!).put("hiddenAt", h.hiddenAt())
                    }
                }

                // 3. apply to Cauldron's library
                var changed = 0
                var newHidden = hidden
                merged.forEach { (lk, e) ->
                    val g = byKey[lk] ?: return@forEach
                    val fav = e.fav()
                    if (fav != null && fav != g.isFavorite) {
                        db.gameDao().update(g.copy(isFavorite = fav))
                        changed++
                    }
                    val hid = e.hidden()
                    val name = HearthLink.nameOf(g.fileUri)
                    if (hid != null && hid != (name in newHidden)) {
                        newHidden = if (hid) newHidden + name else newHidden - name
                        changed++
                    }
                }
                if (newHidden != hidden) FlintPrefs.setHidden(ctx, newHidden)

                // 4. write the snapshot: Cauldron's own copy, then the shared file
                val root = JSONObject(ownRoot.toString())
                root.put("format", 1)
                root.put("app", "cauldron")
                root.put("writtenAt", now)
                val gamesJson = JSONObject()
                merged.values.forEach { gamesJson.put(it.key, it.json) }
                root.put("games", gamesJson)
                val text = root.toString(1)
                // only when something changed (or the shared file is missing), so a round without changes writes nothing
                val before = ownRoot.optJSONObject("games")?.toString()
                val new = before != gamesJson.toString() || !baseline(ctx).exists()
                if (new) runCatching { baseline(ctx).writeText(text) }
                val targets = SuiteFolder.sharedTargets(ctx)
                if (away) {
                    if (new) FlintPrefs.setSharedWaiting(ctx, true)
                } else if (new || FlintPrefs.sharedWaiting(ctx) || targets.any { it.findFile(OWN) == null }) {
                    val written = targets.map { d -> SuiteFolder.writeFile(ctx, d, OWN, text) }
                    FlintPrefs.setSharedWaiting(ctx, written.any { !it })
                }
                changed
            }
        }
}
