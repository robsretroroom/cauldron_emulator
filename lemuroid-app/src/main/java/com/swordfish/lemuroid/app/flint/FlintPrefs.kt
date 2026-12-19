package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.content.SharedPreferences
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper

/**
 * Flint's own settings. They live in the same multi-process preferences file as Lemuroid's,
 * so the in-game menu (which runs in the game's process) sees the same theme.
 */
object FlintPrefs {
    private fun p(ctx: Context): SharedPreferences = SharedPreferencesHelper.getSharedPreferences(ctx.applicationContext)

    const val THEME_DARK = 0
    const val THEME_LIGHT = 1
    const val THEME_AMOLED = 2

    fun theme(ctx: Context) = p(ctx).getInt("flint_theme", THEME_DARK)

    fun setTheme(
        ctx: Context,
        v: Int,
    ) = p(ctx).edit().putInt("flint_theme", v).apply()

    fun accent(ctx: Context) = p(ctx).getInt("flint_accent", 0)

    fun setAccent(
        ctx: Context,
        v: Int,
    ) = p(ctx).edit().putInt("flint_accent", v).apply()

    fun nintendoLayout(ctx: Context) = p(ctx).getBoolean("flint_nintendo_layout", false)

    fun setNintendoLayout(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("flint_nintendo_layout", v).apply()

    fun gridView(ctx: Context) = p(ctx).getBoolean("flint_grid_view", true)

    fun setGridView(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("flint_grid_view", v).apply()

    fun setupDone(ctx: Context) = p(ctx).getBoolean("flint_setup_done", false)

    fun setSetupDone(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("flint_setup_done", v).apply()

    /** Where the setup stopped, so it carries on there if Android restarts Flint in between. */
    fun setupStep(ctx: Context) = p(ctx).getInt("flint_setup_step", 0)

    fun setSetupStep(
        ctx: Context,
        v: Int,
    ) = p(ctx).edit().putInt("flint_setup_step", v).apply()

    /** On-screen controller: auto (only without a controller), always or never. */
    fun touchMode(ctx: Context) = p(ctx).getString("flint_touch_mode", "auto") ?: "auto"

    fun setTouchMode(
        ctx: Context,
        v: String,
    ) = p(ctx).edit().putString("flint_touch_mode", v).apply()

    /** Cover shape, the same choices as Hearth: 2:3, 3:4, 1:1 or 16:9. */
    val coverRatios = listOf("2:3", "3:4", "1:1", "16:9")

    fun coverRatio(ctx: Context) = (p(ctx).getString("flint_cover_ratio", "2:3") ?: "2:3").takeIf { it in coverRatios } ?: "2:3"

    fun setCoverRatio(
        ctx: Context,
        v: String,
    ) = p(ctx).edit().putString("flint_cover_ratio", v).apply()

    fun lastTab(ctx: Context) = p(ctx).getString("flint_last_tab", null)

    fun setLastTab(
        ctx: Context,
        v: String,
    ) = p(ctx).edit().putString("flint_last_tab", v).apply()

    /** API keys of the scrapers, by scraper name. */
    fun key(
        ctx: Context,
        scraper: String,
    ): String = p(ctx).getString("flint_key_$scraper", "") ?: ""

    fun setKey(
        ctx: Context,
        scraper: String,
        v: String,
    ) = p(ctx).edit().putString("flint_key_$scraper", v.trim()).apply()

    /** Scraper names, first tried first. */
    fun scraperOrder(ctx: Context): List<String> {
        val saved = p(ctx).getString("flint_scraper_order", null)?.split(",")?.filter { it.isNotBlank() }
        val all = Scrapers.all.map { it.name }
        return if (saved.isNullOrEmpty()) all else saved.filter { it in all } + all.filter { it !in saved }
    }

    fun setScraperOrder(
        ctx: Context,
        v: List<String>,
    ) = p(ctx).edit().putString("flint_scraper_order", v.joinToString(",")).apply()

    fun replaceExisting(ctx: Context) = p(ctx).getBoolean("flint_replace_existing", false)

    fun setReplaceExisting(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("flint_replace_existing", v).apply()

    /** Scrape covers and details by itself after a library scan. */
    fun autoScrape(ctx: Context) = p(ctx).getBoolean("flint_auto_scrape", true)

    fun setAutoScrape(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("flint_auto_scrape", v).apply()

    // Lemuroid's own settings, read and written with the same keys
    fun bool(
        ctx: Context,
        key: String,
        default: Boolean,
    ) = p(ctx).getBoolean(key, default)

    fun setBool(
        ctx: Context,
        key: String,
        v: Boolean,
    ) = p(ctx).edit().putBoolean(key, v).apply()

    fun string(
        ctx: Context,
        key: String,
        default: String,
    ) = p(ctx).getString(key, default) ?: default

    fun setString(
        ctx: Context,
        key: String,
        v: String,
    ) = p(ctx).edit().putString(key, v).apply()

    fun int(
        ctx: Context,
        key: String,
        default: Int,
    ) = p(ctx).getInt(key, default)

    fun setInt(
        ctx: Context,
        key: String,
        v: Int,
    ) = p(ctx).edit().putInt(key, v).apply()
}
