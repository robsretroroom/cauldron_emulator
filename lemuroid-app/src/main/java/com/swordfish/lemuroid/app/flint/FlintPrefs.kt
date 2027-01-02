package com.swordfish.lemuroid.app.flint

import android.content.Context
import android.content.SharedPreferences
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper

/**
 * Cauldron's own settings. They live in the same multi-process preferences file as Lemuroid's,
 * so the in-game menu (which runs in the game's process) sees the same theme.
 */
object FlintPrefs {
    fun p(ctx: Context): SharedPreferences = FreshPrefs.of(SharedPreferencesHelper.getSharedPreferences(ctx.applicationContext))

    const val THEME_DARK = 0
    const val THEME_LIGHT = 1
    const val THEME_AMOLED = 2

    /** Dark or Light, as Android is. Saved by its number like the others, so a new one only ever goes at the end. */
    const val THEME_SYSTEM = 3

    fun theme(ctx: Context) = p(ctx).getInt("flint_theme", THEME_DARK)

    /** The theme to draw: with "Follow system" what Android has right now. */
    fun themeNow(ctx: Context): Int {
        val t = theme(ctx)
        if (t != THEME_SYSTEM) return t
        val night = ctx.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        return if (night == android.content.res.Configuration.UI_MODE_NIGHT_YES) THEME_DARK else THEME_LIGHT
    }

    fun setTheme(
        ctx: Context,
        v: Int,
    ) = p(ctx).edit().putInt("flint_theme", v).apply()

    fun accent(ctx: Context) = p(ctx).getInt("flint_accent", 0)

    fun setAccent(
        ctx: Context,
        v: Int,
    ) = p(ctx).edit().putInt("flint_accent", v).apply()

    /** True when the right button (KEYCODE_BUTTON_B) confirms: as Hearth says while that switch is on, else as chosen here. */
    fun nintendoLayout(ctx: Context): Boolean = (if (hearthButtons(ctx)) HearthTheme.last(ctx)?.right else null) ?: ownNintendoLayout(ctx)

    /** Cauldron's own choice. It stays saved while Hearth's is used. */
    fun ownNintendoLayout(ctx: Context) = p(ctx).getBoolean("flint_nintendo_layout", false)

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

    /** Where the setup stopped, so it carries on there if Android restarts Cauldron in between. */
    fun setupStep(ctx: Context) = p(ctx).getInt("flint_setup_step", 0)

    fun setSetupStep(
        ctx: Context,
        v: Int,
    ) = p(ctx).edit().putInt("flint_setup_step", v).apply()

    /** On-screen controller: auto (only without a controller), always or never. */
    /** The frame rate in a corner while playing. */
    fun showFps(ctx: Context) = p(ctx).getBoolean("cauldron_show_fps", false)

    fun setShowFps(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("cauldron_show_fps", v).apply()

    /** "Not for this game" on the speed warning. */
    fun speedTipOff(
        ctx: Context,
        gameId: Int,
    ) = p(ctx).getBoolean("cauldron_speed_tip_off_$gameId", false)

    fun setSpeedTipOff(
        ctx: Context,
        gameId: Int,
    ) = p(ctx).edit().putBoolean("cauldron_speed_tip_off_$gameId", true).apply()

    /**
     * How see-through all on-screen buttons are, in percent (20 to 100, 100 the default). One setting for all games, on top of
     * each button's own opacity from the layout editor.
     */
    fun padOpacity(ctx: Context) = p(ctx).getInt("cauldron_pad_opacity", 100).coerceIn(20, 100)

    fun setPadOpacity(
        ctx: Context,
        v: Int,
    ) = p(ctx).edit().putInt("cauldron_pad_opacity", v.coerceIn(20, 100)).apply()

    /** Fade when not touched: seconds without a touch before the on-screen buttons fade out, 0 for never (the default). */
    fun padFade(ctx: Context) = p(ctx).getInt("cauldron_pad_fade", 0)

    fun setPadFade(
        ctx: Context,
        v: Int,
    ) = p(ctx).edit().putInt("cauldron_pad_fade", v).apply()

    /** The on-screen controls' style: glass (the default), keys or outline (CauldronPadStyle). One setting for all games. */
    fun padStyle(ctx: Context) = p(ctx).getString("cauldron_pad_style", "glass") ?: "glass"

    fun setPadStyle(
        ctx: Context,
        v: String,
    ) = p(ctx).edit().putString("cauldron_pad_style", v).apply()

    fun touchMode(ctx: Context) = p(ctx).getString("flint_touch_mode", "auto") ?: "auto"

    fun setTouchMode(
        ctx: Context,
        v: String,
    ) = p(ctx).edit().putString("flint_touch_mode", v).apply()

    /** Cover shapes, the same choices and order as Hearth: 2:3, 3:4, 1:1, 4:3 (landscape boxes, US/EU SNES and N64) or 16:9. */
    val coverRatios = listOf("2:3", "3:4", "1:1", "4:3", "16:9")

    /**
     * The one cover shape Cauldron had before each system got its own. It is no longer set anywhere: it is where every system's
     * shape and the Favorites and Recent shape start, so nothing changes until a shape is picked.
     */
    fun coverRatio(ctx: Context) = (p(ctx).getString("flint_cover_ratio", "2:3") ?: "2:3").takeIf { it in coverRatios } ?: "2:3"

    /**
     * The shape Hearth sets for a system while Cauldron follows Hearth ("Match Hearth") and Hearth sends its shapes
     * (column coverShapes): matched to Hearth's system ids as the system folders from Hearth's backup are (the folder
     * names of FlintSystems.folderAliases, or the system's own id). Null: Cauldron's own shape counts (a system Hearth
     * doesn't have, an older Hearth without the column, no link).
     */
    fun hearthCoverRatio(
        ctx: Context,
        meta: String,
    ): String? {
        if (!followHearth(ctx) || HearthTheme.answer == HearthTheme.Answer.MISSING) return null
        val shapes = HearthTheme.last(ctx)?.shapes?.takeIf { it.isNotEmpty() } ?: return null
        if (meta == "favorites") return shapes["favorites"]
        val m = com.swordfish.lemuroid.lib.library.MetaSystemID.values().firstOrNull { it.name == meta } ?: return null
        for (id in m.systemIDs) {
            val names = (com.swordfish.lemuroid.lib.library.FlintSystems.folderAliases[id].orEmpty() + id.dbname).map { it.lowercase() }
            names.firstNotNullOfOrNull { shapes[it] }?.let { return it }
        }
        return null
    }

    /** A system's cover shape (as Hearth's platform box art shape), by its tab: the MetaSystemID's name. Hearth's first. */
    fun systemCoverRatio(
        ctx: Context,
        meta: String,
    ) = hearthCoverRatio(ctx, meta) ?: ownSystemCoverRatio(ctx, meta)

    /** Cauldron's own shape for a system: stays saved while Hearth sets it. */
    fun ownSystemCoverRatio(
        ctx: Context,
        meta: String,
    ) = p(ctx).getString("flint_cover_ratio_$meta", null)?.takeIf { it in coverRatios } ?: coverRatio(ctx)

    fun setSystemCoverRatio(
        ctx: Context,
        meta: String,
        v: String,
    ) = p(ctx).edit().putString("flint_cover_ratio_$meta", v).apply()

    /** The cover shape of the system a game belongs to (its database system id). */
    fun gameCoverRatio(
        ctx: Context,
        systemId: String,
    ): String {
        val meta = com.swordfish.lemuroid.lib.library.MetaSystemID.values().firstOrNull { m -> m.systemIDs.any { it.dbname == systemId } }
        return if (meta == null) coverRatio(ctx) else systemCoverRatio(ctx, meta.name)
    }

    /** One shape for the covers of Favorites and Recent, which mix systems (Hearth's favCoverShape). */
    fun favCoverRatio(ctx: Context) = hearthCoverRatio(ctx, "favorites") ?: ownFavCoverRatio(ctx)

    fun ownFavCoverRatio(ctx: Context) = p(ctx).getString("flint_fav_cover_ratio", null)?.takeIf { it in coverRatios } ?: coverRatio(ctx)

    fun setFavCoverRatio(
        ctx: Context,
        v: String,
    ) = p(ctx).edit().putString("flint_fav_cover_ratio", v).apply()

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

    /** A mark of the key that SteamGridDB itself has refused, never the key. Another key has another mark, so it is never taken for refused. */
    private fun mark(key: String) = java.security.MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).take(8).joinToString("") { "%02x".format(it) }

    fun keyRefused(ctx: Context): Boolean = key(ctx, Scrapers.SteamGridDb.name).let { it.isNotBlank() && p(ctx).getString("cauldron_key_refused", "") == mark(it) }

    /** Notes the [key] as refused, or with null that none is. */
    fun setKeyRefused(
        ctx: Context,
        key: String?,
    ) = p(ctx).edit().putString("cauldron_key_refused", key?.let { mark(it) }.orEmpty()).apply()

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

    /** As in Hearth: when the preferred source has nothing, try the others one by one. On by default. */
    fun scraperFallback(ctx: Context) = p(ctx).getBoolean("cauldron_scraper_fallback", true)

    fun setScraperFallback(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("cauldron_scraper_fallback", v).apply()

    /** 0 grid or list ([gridView]), 1 Showcase. The app asks LibraryView. */
    fun libraryStyle(ctx: Context) = p(ctx).getInt("cauldron_library_style", 0)

    fun setLibraryStyle(
        ctx: Context,
        v: Int,
    ) = p(ctx).edit().putInt("cauldron_library_style", v).apply()

    /** Showcase only: A opens the game page first. Off: A starts the game. */
    fun gamePageFirst(ctx: Context) = p(ctx).getBoolean("cauldron_game_page_first", true)

    fun setGamePageFirst(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("cauldron_game_page_first", v).apply()

    /** Blur behind the Showcase row, 0 (off) to 30: Hearth's Background blur while it sets it ([hearthBlur]), else Cauldron's own. */
    fun showcaseBlur(ctx: Context): Int = hearthBlur(ctx) ?: ownBlur(ctx)

    /** Cauldron's own value, which stays saved while Hearth's counts. */
    fun ownBlur(ctx: Context) = p(ctx).getInt("cauldron_showcase_blur", 12)

    /** Hearth's Background blur while Match Hearth is on; null without it, or from an older Hearth that doesn't send it. */
    fun hearthBlur(ctx: Context): Int? =
        if (!followHearth(ctx) || HearthTheme.answer == HearthTheme.Answer.MISSING) null else HearthTheme.last(ctx)?.backgroundBlur

    fun setShowcaseBlur(
        ctx: Context,
        v: Int,
    ) = p(ctx).edit().putInt("cauldron_showcase_blur", v).apply()

    /** The first-time tour has run (or was skipped). */
    /** Controller: 0 Auto (detected), 1 On, 2 Off. Decides the button hints and the wording. */
    fun controllerMode(ctx: Context) = p(ctx).getInt("cauldron_controller_mode", 0)

    /** The same as the kit's setting: Auto, On, Off. */
    fun controller(ctx: Context): com.swordfish.lemuroid.app.flint.ui.firelight.FireControllerMode =
        com.swordfish.lemuroid.app.flint.ui.firelight.FireControllerMode.values().getOrElse(controllerMode(ctx)) { com.swordfish.lemuroid.app.flint.ui.firelight.FireControllerMode.Auto }

    fun setControllerMode(
        ctx: Context,
        v: Int,
    ) = p(ctx).edit().putInt("cauldron_controller_mode", v).apply()

    /** For testing layouts: 0 the real screen, else one of [com.swordfish.lemuroid.app.flint.ui.SIM_SCREENS]. */
    fun simScreen(ctx: Context) = p(ctx).getInt("cauldron_sim_screen", 0)

    fun setSimScreen(
        ctx: Context,
        v: Int,
    ) = p(ctx).edit().putInt("cauldron_sim_screen", v).apply()

    fun tourDone(ctx: Context) = p(ctx).getBoolean("cauldron_tour_done", false)

    fun setTourDone(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("cauldron_tour_done", v).apply()

    /** One-time tips ("art", "bios"): true once shown. */
    fun tipShown(
        ctx: Context,
        name: String,
    ) = p(ctx).getBoolean("cauldron_tip_$name", false)

    fun setTipShown(
        ctx: Context,
        name: String,
    ) = p(ctx).edit().putBoolean("cauldron_tip_$name", true).apply()

    /** "Get artwork for new games": pictures only. */
    fun autoScrape(ctx: Context) = p(ctx).getBoolean("flint_auto_scrape", true)

    fun setAutoScrape(
        ctx: Context,
        v: Boolean,
    ) {
        // until kit 32 this one switch did both: the details keep what it said
        if (!p(ctx).contains("flint_auto_details")) setAutoDetails(ctx, autoDetails(ctx))
        p(ctx).edit().putBoolean("flint_auto_scrape", v).apply()
    }

    /** "Get details for new games": text only. As the one switch of before says, until it is set. */
    fun autoDetails(ctx: Context) = p(ctx).getBoolean("flint_auto_details", autoScrape(ctx))

    fun setAutoDetails(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("flint_auto_details", v).apply()

    // ---- 0.3.0 ----

    /** Short animations, the setup animation and the splash. Off: instant changes, like Hearth's Animations switch. */
    fun animations(ctx: Context) = p(ctx).getBoolean("flint_animations", true)

    /**
     * Whether anything moves or fades: the Animations switch, and Android's "Remove animations", which counts like the
     * switch being off (the guide). What draws asks this; only the switch itself asks [animations].
     */
    fun moves(ctx: Context) =
        animations(ctx) &&
            runCatching { android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }.getOrDefault(true)

    fun setAnimations(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("flint_animations", v).apply()

    fun uiSounds(ctx: Context) = p(ctx).getBoolean("flint_ui_sounds", true)

    fun setUiSounds(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("flint_ui_sounds", v).apply()

    /** How loud the menu sounds are, 0 to 100 in steps of 5, 60 at first. Used unless Match Hearth is on and Hearth answers. */
    fun soundVolume(ctx: Context) = p(ctx).getInt("flint_sound_volume", 60).coerceIn(0, 100)

    fun setSoundVolume(
        ctx: Context,
        v: Int,
    ) = p(ctx).edit().putInt("flint_sound_volume", v.coerceIn(0, 100)).apply()

    /** "Vibration" under "Sound and feel": a short tick when the focus moves in the menus. Off at first. Rumble in games is Lemuroid's own. */
    fun vibration(ctx: Context) = p(ctx).getBoolean("cauldron_vibration", false)

    fun setVibration(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("cauldron_vibration", v).apply()

    /** "See-through menus", Cauldron's own choice, off at first. While Hearth is matched its value counts instead ([com.swordfish.lemuroid.app.flint.ui.seeThroughNow]) and this one stays saved. */
    fun seeThrough(ctx: Context) = p(ctx).getBoolean("cauldron_see_through", false)

    fun setSeeThrough(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("cauldron_see_through", v).apply()

    /** The Documents/Hearth folder Cauldron may read, for favorites, hidden games and artwork keys. */
    fun hearthFolder(ctx: Context) = p(ctx).getString("flint_hearth_folder", null)

    fun setHearthFolder(
        ctx: Context,
        v: String?,
    ) = p(ctx).edit().putString("flint_hearth_folder", v).apply()

    /** The one Hearth folder of the suite (Hearth/, with Saves, Backups, Shared and suite.json), as Android's folder access. */
    fun suiteFolder(ctx: Context) = p(ctx).getString("flint_suite_folder", null)

    fun setSuiteFolder(
        ctx: Context,
        v: String?,
    ) = p(ctx).edit().putString("flint_suite_folder", v).apply()

    /** Match Hearth: theme and accent come from Hearth (see [HearthTheme]). Cauldron's own stay saved. */
    fun followHearth(ctx: Context) = p(ctx).getBoolean("flint_follow_hearth", false)

    fun setFollowHearth(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("flint_follow_hearth", v).apply()

    /** In the setup that runs the player pressed the switch "Match Hearth" itself: a backup restored in it leaves the switch as it is. */
    fun matchByHand(ctx: Context) = p(ctx).getBoolean("cauldron_match_by_hand", false)

    fun setMatchByHand(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("cauldron_match_by_hand", v).apply()

    /** In this setup the player pressed the switch "Use Hearth's button layout", or learned the confirm button. */
    private const val LAYOUT_BY_HAND = "cauldron_setup_layout_by_hand"
    private const val CONFIRM_BY_HAND = "cauldron_setup_confirm_by_hand"

    fun markLayoutByHand(ctx: Context) = p(ctx).edit().putBoolean(LAYOUT_BY_HAND, true).apply()

    fun markConfirmByHand(ctx: Context) = p(ctx).edit().putBoolean(CONFIRM_BY_HAND, true).apply()

    /** The setup is run again from its beginning: nothing in it has been set by hand yet. */
    fun newSetup(ctx: Context) = p(ctx).edit().remove(LAYOUT_BY_HAND).remove(CONFIRM_BY_HAND).remove("cauldron_match_by_hand").apply()

    /**
     * What the player set by hand in the setup that runs stays when a backup is restored in the setup: Match Hearth, "Use Hearth's button layout" and the
     * confirm button. Whoever learned the confirm button also keeps Hearth's layout off. Whatever nobody touched comes from the
     * backup. Notes it now; the result puts it back after the backup.
     */
    fun keepSetupChoices(ctx: Context): () -> Unit {
        val p = p(ctx)
        val confirm = p.getBoolean(CONFIRM_BY_HAND, false)
        val layout = confirm || p.getBoolean(LAYOUT_BY_HAND, false)
        val keys =
            listOfNotNull(
                if (layout) "flint_hearth_buttons" else null,
                if (confirm) "flint_nintendo_layout" else null,
                if (matchByHand(ctx)) "flint_follow_hearth" else null,
            )
        val chosen = keys.associateWith { if (p.contains(it)) p.getBoolean(it, false) else null }
        return {
            val e = p.edit()
            chosen.forEach { (k, v) -> if (v == null) e.remove(k) else e.putBoolean(k, v) }
            e.apply()
        }
    }

    /** Favorites and hidden games shared with Hearth (read from Hearth's newest backup). */
    fun shareWithHearth(ctx: Context) = p(ctx).getBoolean("flint_share_hearth", true)

    fun setShareWithHearth(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("flint_share_hearth", v).apply()

    /** Hidden games, by their file name. */
    fun hidden(ctx: Context): Set<String> = p(ctx).getStringSet("flint_hidden", emptySet()).orEmpty()

    fun setHidden(
        ctx: Context,
        v: Set<String>,
    ) = p(ctx).edit().putStringSet("flint_hidden", v).apply()

    /** Games Hearth hides, from its newest backup. */
    fun hearthHidden(ctx: Context): Set<String> = p(ctx).getStringSet("flint_hearth_hidden", emptySet()).orEmpty()

    fun setHearthHidden(
        ctx: Context,
        v: Set<String>,
    ) = p(ctx).edit().putStringSet("flint_hearth_hidden", v).apply()

    /** Library order: 0 A to Z, 1 last played, 2 most played. */
    fun sort(ctx: Context) = p(ctx).getInt("flint_sort", 0).coerceIn(0, 2)

    fun setSort(
        ctx: Context,
        v: Int,
    ) = p(ctx).edit().putInt("flint_sort", v).apply()

    /** Titles on covers: 0 only the selected one, 1 all, 2 none. */
    fun coverTitles(ctx: Context) = p(ctx).getInt("flint_cover_titles", 0).coerceIn(0, 2)

    fun setCoverTitles(
        ctx: Context,
        v: Int,
    ) = p(ctx).edit().putInt("flint_cover_titles", v).apply()

    /** Continue where you left off: 0 ask, 1 always, 2 never. */
    fun resumeMode(ctx: Context) = p(ctx).getInt("flint_resume", 0).coerceIn(0, 2)

    fun setResumeMode(
        ctx: Context,
        v: Int,
    ) = p(ctx).edit().putInt("flint_resume", v).apply()

    /** Saves the game when the screen turns off or another app comes to the front. */
    fun backgroundSave(ctx: Context) = p(ctx).getBoolean("flint_bg_save", true)

    fun setBackgroundSave(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("flint_bg_save", v).apply()

    /** The slot quick save and quick load use (0 to 3). */
    fun quickSlot(ctx: Context) = p(ctx).getInt("flint_quick_slot", 0).coerceIn(0, 3)

    fun setQuickSlot(
        ctx: Context,
        v: Int,
    ) = p(ctx).edit().putInt("flint_quick_slot", v.coerceIn(0, 3)).apply()

    /** Minutes played, per game id. */
    fun playMinutes(
        ctx: Context,
        gameId: Int,
    ) = p(ctx).getLong("flint_play_$gameId", 0L)

    fun addPlayTime(
        ctx: Context,
        gameId: Int,
        millis: Long,
    ) {
        if (millis <= 0) return
        val cur = playMinutes(ctx, gameId)
        p(ctx).edit().putLong("flint_play_$gameId", cur + (millis + 30_000) / 60_000).apply()
    }

    /** The game was started by Hearth, so leaving it goes back to Hearth. */
    fun fromHearth(ctx: Context) = p(ctx).getBoolean("flint_from_hearth", false)

    fun setFromHearth(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("flint_from_hearth", v).commit()

    /** Hearth's colors from the last start by Hearth: bg, text, sub, accent as #AARRGGBB, and dark. Empty when not known. */
    fun hearthColors(ctx: Context): List<String> = p(ctx).getString("cauldron_hearth_colors", "")!!.split('|').filter { it.isNotBlank() }

    fun setHearthColors(
        ctx: Context,
        v: List<String>,
    ) = p(ctx).edit().putString("cauldron_hearth_colors", v.joinToString("|")).commit()

    /** Hearth's volume from the last start by Hearth ("hearthVolume"), 0 to 100. Null when it sent none. */
    fun handedVolume(ctx: Context): Int? = p(ctx).getInt("cauldron_hearth_volume", -1).takeIf { it in 0..100 }

    /** Per-game choices; empty means the system's default from the Emulation tab. */
    fun gameCore(
        ctx: Context,
        gameId: Int,
    ) = p(ctx).getString("flint_game_core_$gameId", "") ?: ""

    fun setGameCore(
        ctx: Context,
        gameId: Int,
        v: String,
    ) = p(ctx).edit().putString("flint_game_core_$gameId", v).apply()

    fun gameShader(
        ctx: Context,
        gameId: Int,
    ) = p(ctx).getString("flint_game_shader_$gameId", "") ?: ""

    fun setGameShader(
        ctx: Context,
        gameId: Int,
        v: String,
    ) = p(ctx).edit().putString("flint_game_shader_$gameId", v).apply()

    /** The notification question was answered once (setup or the first game): games start without asking again. */
    fun notificationsAsked(ctx: Context) = p(ctx).getBoolean("cauldron_notifications_asked", false)

    fun setNotificationsAsked(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("cauldron_notifications_asked", v).apply()

    /** Android's own question about the notification was answered with no. Once it asks no more, only its settings can allow it. */
    fun notificationsRefused(ctx: Context) = p(ctx).getBoolean("cauldron_notifications_refused", false)

    fun setNotificationsRefused(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("cauldron_notifications_refused", v).apply()

    /** True while Android lets Cauldron show its notification (always below Android 13). */
    fun notificationsAllowed(ctx: Context): Boolean =
        android.os.Build.VERSION.SDK_INT < 33 ||
            androidx.core.content.ContextCompat.checkSelfPermission(ctx, "android.permission.POST_NOTIFICATIONS") == android.content.pm.PackageManager.PERMISSION_GRANTED

    /**
     * Cauldron updates: true offers pre-releases (rc, beta) too, as Hearth's "Include pre-releases". Until the player has set
     * the switch it is on while a test version is installed; after that the player's choice counts.
     */
    fun includePrereleases(
        ctx: Context,
        installed: String = com.swordfish.lemuroid.BuildConfig.VERSION_NAME,
    ) = p(ctx).getBoolean("flint_update_prereleases", Updates.isPre(installed))

    fun setIncludePrereleases(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("flint_update_prereleases", v).apply()

    /** "Weekly backup", on for everyone who never set it, as Hearth's. */
    fun weeklyBackup(ctx: Context) = p(ctx).getBoolean("cauldron_backup_weekly", true)

    fun setWeeklyBackup(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("cauldron_backup_weekly", v).apply()

    /** "Include API keys", off by default, as Hearth's: whoever has the file could use them. */
    fun backupKeys(ctx: Context) = p(ctx).getBoolean("cauldron_backup_keys", false)

    fun setBackupKeys(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("cauldron_backup_keys", v).apply()

    /** When this install made its last backup into the Hearth folder, by hand or by itself (0: never), and the print of what was in it. */
    fun lastBackup(ctx: Context) = p(ctx).getLong("cauldron_backup_last", 0L)

    fun backupPrint(ctx: Context) = p(ctx).getString("cauldron_backup_print", "") ?: ""

    fun setLastBackup(
        ctx: Context,
        at: Long,
        print: String,
    ) = p(ctx).edit().putLong("cauldron_backup_last", at).putString("cauldron_backup_print", print).apply()

    /** What was changed while the Hearth folder wasn't there still has to go into the shared file (see [SharedFavorites]). */
    fun sharedWaiting(ctx: Context) = p(ctx).getBoolean("cauldron_shared_waiting", false)

    fun setSharedWaiting(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("cauldron_shared_waiting", v).apply()

    /** Cauldron updates: "Check automatically", on for everyone who never set it: a look on GitHub at most once a day. */
    fun autoUpdateCheck(ctx: Context) = p(ctx).getBoolean("cauldron_update_auto", true)

    fun setAutoUpdateCheck(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("cauldron_update_auto", v).apply()

    /** The new version found last ([Updates.found]), and the one a message has told about. Neither goes into a backup. */
    fun updateFound(ctx: Context) = p(ctx).getString("cauldron_update_found", "") ?: ""

    fun setUpdateFound(
        ctx: Context,
        v: String,
    ) = p(ctx).edit().putString("cauldron_update_found", v).apply()

    fun updateTold(ctx: Context) = p(ctx).getString("cauldron_update_told", "") ?: ""

    fun setUpdateTold(
        ctx: Context,
        v: String,
    ) = p(ctx).edit().putString("cauldron_update_told", v).apply()

    /** Cauldron updates: the GitHub repository (owner/name) releases come from; empty is Cauldron's own. */
    fun updateRepo(ctx: Context) = p(ctx).getString("cauldron_update_repo", "") ?: ""

    fun setUpdateRepo(
        ctx: Context,
        v: String,
    ) = p(ctx).edit().putString("cauldron_update_repo", v.trim()).apply()

    fun lastUpdateCheck(ctx: Context) = p(ctx).getLong("flint_update_last", 0L)

    fun setLastUpdateCheck(
        ctx: Context,
        v: Long,
    ) = p(ctx).edit().putLong("flint_update_last", v).apply()

    /** The setup animation has played (it plays once, after the setup). */
    fun setupAnimationDue(ctx: Context) = p(ctx).getBoolean("flint_setup_anim_due", false)

    fun setSetupAnimationDue(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("flint_setup_anim_due", v).apply()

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

    /** Take Hearth's button layout (which button confirms) along with its look. */
    /** The confirm button comes from Hearth (see [HearthTheme]). */
    fun hearthButtons(ctx: Context) = p(ctx).getBoolean("flint_hearth_buttons", false)

    /**
     * Once after the update to 0.2.0. The button switch used to be on for everyone but did nothing without Hearth's folder.
     * Now it works without one, so it only stays on where the folder is connected. Elsewhere the buttons would swap unasked.
     */
    fun settleHearthButtons(ctx: Context) {
        if (p(ctx).getBoolean("cauldron_hearth_buttons_settled", false)) return
        val on = hearthFolder(ctx) != null && p(ctx).getBoolean("flint_hearth_buttons", true)
        p(ctx).edit().putBoolean("flint_hearth_buttons", on).putBoolean("cauldron_hearth_buttons_settled", true).apply()
    }

    fun setHearthButtons(
        ctx: Context,
        v: Boolean,
    ) = p(ctx).edit().putBoolean("flint_hearth_buttons", v).apply()
}
