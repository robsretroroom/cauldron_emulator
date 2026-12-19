package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.net.Uri

/**
 * Reads the settings Hearth shares with Cauldron: scraper keys, the order of the sources and the ROM folder.
 *
 * Hearth answers on the content provider `content://app.hearth.home.flint/settings` with two columns,
 * `name` and `value`. Names: the scraper names (SteamGridDB, TheGamesDB, IGDB, ScreenScraper), `order`
 * (scraper names joined by commas) and `romRoot` (a path). Until Hearth has this, the query finds nothing.
 */
object HearthLink {
    private val uri = Uri.parse("content://app.hearth.home.flint/settings")

    fun read(ctx: Context): Map<String, String>? =
        runCatching {
            ctx.contentResolver.query(uri, arrayOf("name", "value"), null, null, null)?.use { c ->
                val out = HashMap<String, String>()
                while (c.moveToNext()) {
                    val n = c.getString(0) ?: continue
                    val v = c.getString(1) ?: continue
                    out[n] = v
                }
                out
            }
        }.getOrNull()?.takeIf { it.isNotEmpty() }

    /**
     * Reads a Hearth backup file (Documents/Hearth/hearth-backup-*.json). Hearth only puts the API keys in it
     * when "Include API keys" is on in its backup settings. Returns the same names as [read], or null when the file is no Hearth backup.
     */
    fun readBackup(
        ctx: Context,
        file: Uri,
    ): Map<String, String>? =
        runCatching {
            val text = ctx.contentResolver.openInputStream(file)?.use { it.bufferedReader().readText() } ?: return null
            val s = org.json.JSONObject(text).getJSONObject("settings")
            fun f(n: String) = s.optString(n, "").trim()
            val out = HashMap<String, String>()
            f("steamGridKey").takeIf { it.isNotBlank() }?.let { out["SteamGridDB"] = it }
            f("gamesDbKey").takeIf { it.isNotBlank() }?.let { out["TheGamesDB"] = it }
            if (f("igdbId").isNotBlank() && f("igdbSecret").isNotBlank()) out["IGDB"] = f("igdbId") + ":" + f("igdbSecret")
            if (f("ssDevId").isNotBlank()) out["ScreenScraper"] = listOf(f("ssDevId"), f("ssDevPass"), f("ssUser"), f("ssPass")).joinToString("|")
            // Hearth's preferred scraper: 0 SteamGridDB, 1 ScreenScraper, 2 TheGamesDB, 3 Libretro, 4 IGDB
            val first = listOf("SteamGridDB", "ScreenScraper", "TheGamesDB", "Libretro", "IGDB").getOrNull(s.optInt("scraper", 0))
            if (first != null) out["order"] = (listOf(first) + Scrapers.all.map { it.name }.filter { it != first }).joinToString(",")
            f("romRoot").takeIf { it.isNotBlank() }?.let { out["romRoot"] = it }
            out
        }.getOrNull()

    /** What Cauldron takes from Hearth's newest backup when it follows Hearth. */
    class Look(
        val theme: Int?,
        val accent: Int?,
        val animations: Boolean?,
        val uiSounds: Boolean?,
        val soundStyle: Int?,
        val favorites: Set<String>,
        val hidden: Set<String>,
        val keys: Map<String, String>,
        val nintendoLayout: Boolean? = null,
    )

    /** The newest hearth-backup-*.json in the Documents/Hearth folder the person allowed Cauldron to read. */
    fun newestBackup(ctx: Context): Uri? =
        runCatching {
            val tree = FlintPrefs.hearthFolder(ctx)?.let { Uri.parse(it) } ?: return null
            val dir = androidx.documentfile.provider.DocumentFile.fromTreeUri(ctx, tree) ?: return null
            dir.listFiles()
                .filter { (it.name ?: "").startsWith("hearth-backup-") && (it.name ?: "").endsWith(".json") }
                .maxByOrNull { it.name ?: "" }?.uri
        }.getOrNull()

    /** The file name a game is known by in both apps (Hearth keeps paths, Cauldron keeps document links). */
    fun nameOf(pathOrUri: String): String {
        val decoded = Uri.decode(pathOrUri)
        return decoded.substringAfterLast('/').substringAfterLast(':').lowercase()
    }

    fun readLook(
        ctx: Context,
        file: Uri,
    ): Look? =
        runCatching {
            val text = ctx.contentResolver.openInputStream(file)?.use { it.bufferedReader().readText() } ?: return null
            val root = org.json.JSONObject(text)
            val s = root.getJSONObject("settings")
            val theme =
                when (s.optString("theme", "")) {
                    "LIGHT" -> FlintPrefs.THEME_LIGHT
                    "AMOLED" -> FlintPrefs.THEME_AMOLED
                    "DARK", "SYSTEM" -> FlintPrefs.THEME_DARK
                    else -> null
                }
            // Hearth keeps games per system ("games": {"snes": [...], ...}); older backups had one list
            val pathById = HashMap<String, String>()
            fun take(arr: org.json.JSONArray?) {
                if (arr == null) return
                for (i in 0 until arr.length()) {
                    val g = arr.optJSONObject(i) ?: continue
                    pathById[g.optString("id")] = g.optString("path")
                }
            }
            take(root.optJSONArray("games"))
            root.optJSONObject("games")?.let { byId -> byId.keys().forEach { take(byId.optJSONArray(it)) } }
            val fav = HashSet<String>()
            val hid = HashSet<String>()
            root.optJSONObject("meta")?.let { meta ->
                meta.keys().forEach { id ->
                    val m = meta.optJSONObject(id) ?: return@forEach
                    val path = pathById[id] ?: return@forEach
                    if (path.isBlank()) return@forEach
                    if (m.optBoolean("favorite", false)) fav.add(nameOf(path))
                    if (m.optBoolean("hidden", false)) hid.add(nameOf(path))
                }
            }
            Look(
                theme,
                if (s.has("accent")) s.optInt("accent", 0) else null,
                if (s.has("animations")) s.optBoolean("animations", true) else null,
                if (s.has("uiSounds")) s.optBoolean("uiSounds", true) else null,
                if (s.has("uiSoundStyle")) s.optInt("uiSoundStyle", 0) else null,
                fav,
                hid,
                readBackup(ctx, file).orEmpty(),
                if (s.has("nintendoLayout")) s.optBoolean("nintendoLayout", false) else null,
            )
        }.getOrNull()

    /** Copies Hearth's keys and source order into Cauldron. Returns how many keys were taken over. */
    fun importInto(
        ctx: Context,
        shared: Map<String, String>,
    ): Int {
        var n = 0
        Scrapers.all.filter { it.needsKey() }.forEach { s ->
            val v = shared[s.name]
            if (!v.isNullOrBlank()) {
                FlintPrefs.setKey(ctx, s.name, v)
                n++
            }
        }
        shared["order"]?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.let { if (it.isNotEmpty()) FlintPrefs.setScraperOrder(ctx, it) }
        return n
    }

    /** One of Hearth's systems and the folder Hearth reads it from. */
    class SystemFolder(val id: String, val name: String, val folder: String)

    /** Hearth's ROM folder and each system's folder, from a backup. Null when the file is no Hearth backup. */
    class Folders(val romRoot: String, val systems: List<SystemFolder>)

    fun readFolders(
        ctx: Context,
        file: Uri,
    ): Folders? =
        runCatching {
            val text = ctx.contentResolver.openInputStream(file)?.use { it.bufferedReader().readText() } ?: return null
            val root = org.json.JSONObject(text)
            val s = root.getJSONObject("settings")
            val list = ArrayList<SystemFolder>()
            root.optJSONArray("systems")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    if (id == "android" || id == "pc") continue
                    list.add(SystemFolder(id, o.optString("name", id), o.optString("folder", "")))
                }
            }
            Folders(s.optString("romRoot", ""), list)
        }.getOrNull()

    /** A path like /storage/9C33-6BBD/Hearth/Roms as the document id the folder picker understands (9C33-6BBD:Hearth/Roms). */
    fun documentIdOf(path: String): String? {
        val p = path.trimEnd('/')
        return when {
            p.startsWith("/storage/emulated/0") -> "primary:" + p.removePrefix("/storage/emulated/0").trimStart('/')
            p.startsWith("/sdcard") -> "primary:" + p.removePrefix("/sdcard").trimStart('/')
            p.startsWith("/storage/") -> {
                val rest = p.removePrefix("/storage/")
                rest.substringBefore('/') + ":" + rest.substringAfter('/', "")
            }
            else -> null
        }
    }
}
