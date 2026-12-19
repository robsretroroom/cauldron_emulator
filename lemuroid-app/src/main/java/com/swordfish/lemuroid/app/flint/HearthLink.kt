package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.net.Uri

/**
 * Reads the settings Hearth shares with Flint: scraper keys, the order of the sources and the ROM folder.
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

    /** Copies Hearth's keys and source order into Flint. Returns how many keys were taken over. */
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
}
