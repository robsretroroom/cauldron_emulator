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
