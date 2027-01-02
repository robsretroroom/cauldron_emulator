package app.hearth.cauldron

import com.swordfish.lemuroid.app.flint.ui.firelight.LocalFireBand
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.app.flint.ui.firelight.*
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.*
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The library, Showcase, the search, and Look and sound (the accents); and the boards of the canvas that belong to them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = android.app.Application::class)
class LibraryShotsTest : FirelightShots() {
    @Test fun library() = board("cauldron_library") { pal -> Library(pal) }

    /** As the app shows it: no band under the bar, and the covers fade out above it. */
    @Test fun libraryClear() = board("cauldron_library_clear") { pal ->
        androidx.compose.runtime.CompositionLocalProvider(LocalFireBand provides false) { Library(pal) }
    }

    @Test fun pauseWide() = board("cauldron_pause", art = { GameStill() }) { pal ->
        FireCauldronPause(pal, "Super Metroid", "Paused · 14 h played", slots, quick, "action:0", logoAspect = 7.5f, logo = { WideLogo() }, slotArt = { i -> Box(Modifier.fillMaxSize().background(covers[(i * 3) % 8])) })
    }

    @Test fun pauseTall() = board("cauldron_pause_tall", art = { GameStill() }) { pal ->
        FireCauldronPause(pal, "Super Metroid", "Paused · 14 h played", slots, quick, "action:0", logoAspect = 0.9f, logo = { WideLogo() }, slotArt = { i -> Box(Modifier.fillMaxSize().background(covers[(i * 3) % 8])) })
    }

    @Test fun gamePage() = board("cauldron_game", art = { PageArt() }) { Page(it, true, true) }

    @Test fun gamePageTitle() = board("cauldron_game_title", art = { PageArt() }) { Page(it, true, false) }

    @Test fun gamePageNoCover() = board("cauldron_game_nocover", art = { PageArt() }) { Page(it, false, true) }

    @Test fun settings() = board("settings_cauldron") { pal ->
        FireSettingsHome(FireApp.Cauldron, "Cauldron", CauldronSettingsCards, pal, 0, barLeft = { FireButton("Search settings", pal, false, height = 42.dp) })
    }

    @Test fun handover() = board("handover_cauldron") { pal -> FireStarting(FireApp.Cauldron, "Super Metroid", pal, progress = 0.42f) }

    /** The on-screen controls over a game in the default style (Glass), as the board "On-screen controls", A pressed. */
    @Test fun touch() = board("cauldron_touch", art = { PageArt() }) { pal ->
        val look = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.cauldronPadLook(com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadStyle.Glass, pal)
        @androidx.compose.runtime.Composable
        fun key(x: Int, y: Int, l: String, round: Boolean = true, w: Int = 70, h: Int = 70, p: Boolean = false) =
            Box(Modifier.offset(x.dp, y.dp)) { com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadKey(look, round, p, w.dp, h.dp, label = l) }
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.offset(60.dp, 380.dp)) { com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadCross(look, androidx.compose.ui.geometry.Offset.Zero, 180.dp) }
            key(1000, 435, "Y")
            key(1072, 363, "X")
            key(1144, 435, "A", p = true)
            key(1072, 507, "B")
            key(40, 124, "L", round = false, w = 150, h = 52)
            key(1090, 124, "R", round = false, w = 150, h = 52)
            key(500, 655, "Select", round = false, w = 118, h = 42)
            key(660, 655, "Start", round = false, w = 118, h = 42)
        }
    }

    @Test fun setPlaying() = board("set_playing") { pal ->
        FireSettingsPage(
            FireApp.Cauldron, "Cauldron", "Playing", fireSettingsTabs(CauldronSettingsCards), fireSettingsTabIndex(1), pal,
            headerRight = { FireIconButton(FireIcons.search, "Search", pal, false); FireStatus("16:48", 82, pal) },
            barLeft = { FireButton("Search settings", pal, false, height = 42.dp) },
            about = { FireAboutPanel("Shader", "Soft CRT gives the glow of an old television; Sharp shows clean pixels. You can change it for one game from the pause menu.", pal) },
        ) {
            FireSettingGroup("Picture", pal)
            FireSettingRow("Shader", pal, true, sub = "How the picture is drawn") { FireSettingValue("CRT soft", pal, true) }
            FireSettingRow("Integer scaling", pal, false, sub = "Sharp pixels, a little smaller") { FireSwitch(false, pal) }
            FireSettingRow("Frame rate shown", pal, false) { FireSwitch(false, pal) }
            FireSettingGroup("Speed and saves", pal)
            FireSettingRow("Fast forward speed", pal, false) { FireSettingValue("3×", pal, false) }
            FireSettingRow("Auto save", pal, false, sub = "Saves when you leave a game") { FireSwitch(true, pal) }
            FireSettingRow("Rewind", pal, false, sub = "Uses more memory") { FireSwitch(false, pal) }
        }
    }

    @Test fun splash() = board("splash_cauldron") { pal -> FireSplashFrame("Cauldron", pal, 75f) { FireMark(FireApp.Cauldron, pal, FireSplashSpec.LOGO) } }

    @Test fun controls() = board("cauldron_controls", art = { GameStill() }) { pal ->
        FireCauldronMenuPage("Controls", "Super Metroid · Paused", pal, "On-screen controls",
            "Auto shows them only while no controller is connected. They look like the button hints: A on screen is the same A as everywhere else.") {
            FireSettingGroup("On-screen", pal)
            FireSettingRow("On-screen controls", pal, true, sub = "Shown when no controller is connected") { FireSettingValue("Auto", pal, true) }
            FireSettingRow("Edit on-screen layout", pal, false, sub = "Move, resize and link single buttons") { FireSettingValue("", pal, false) }
            FireSettingGroup("Controllers", pal)
            FireSettingRow("Button layout", pal, false, sub = "Applies the next time the game starts") { FireSettingValue("Standard", pal, false) }
            FireSettingRow("Rumble", pal, false) { FireSwitch(true, pal) }
            FireSettingRow("Controller 1", pal, false, sub = "Retroid Pocket built-in", ember = true) { FireSettingValue("Player 1", pal, false) }
            FireSettingRow("Controller 2", pal, false, sub = "Not connected", ember = false) { FireSettingValue("Player 2", pal, false) }
        }
    }

    @Test fun coreOptions() = board("cauldron_core_options", art = { GameStill() }) { pal ->
        FireCauldronMenuPage("Core options", "Snes9x · Super Metroid", pal, "Shader",
            "Soft CRT gives the glow of an old television; Sharp shows clean pixels. This game only; the default is in Settings.",
            hints = listOf(FireHint("A", "Change"), FireHint("Y", "Reset"), FireHint("B", "Back to the menu"))) {
            FireSettingGroup("Picture", pal)
            FireSettingRow("Shader", pal, true, sub = "How the picture is drawn") { FireSettingValue("CRT soft", pal, true) }
            FireSettingRow("Aspect ratio", pal, false) { FireSettingValue("4:3", pal, false) }
            FireSettingRow("Overscan", pal, false, sub = "Hide the edges the TV used to hide") { FireSwitch(false, pal) }
            FireSettingGroup("Emulation", pal)
            FireSettingRow("Audio interpolation", pal, false) { FireSettingValue("Gaussian", pal, false) }
            FireSettingRow("Overclock SuperFX", pal, false) { FireSettingValue("100%", pal, false) }
            FireSettingRow("Reduce sprite flicker", pal, false) { FireSwitch(true, pal) }
        }
    }

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLibrary() = real("real_library", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() })

    /** B on the library with nowhere left to go: the message before Cauldron closes, with the key (a controller). */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realCloseHint() = real("real_close_hint", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.closeHintMs = 600_000; it.backOrClose(byController = true) })

    /** The same after Android's back: the words alone. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realCloseHintTouch() = real("real_close_hint_touch", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.closeHintMs = 600_000; it.backOrClose(byController = false) })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realShowcase() = real("real_showcase", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(showcase = true) })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realShowcaseUpright() = real("real_showcase_upright", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(showcase = true) })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSearch() =
        real("real_search", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Search)
        })

    /** The search with an "e" typed: Delete, Space and Clear are in the bar again. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSearchTyped() =
        real("real_search_typed", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Search)
        }, after = listOf({ a -> press(a, "e") }))

    /** On a result: L1 leads back to the keys, A does what it does in the library. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSearchResult() =
        real("real_search_result", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Search)
        }, after = listOf({ a -> press(a, "m") }, { a -> press(a, "e") }, { a -> key(a, android.view.KeyEvent.KEYCODE_BUTTON_R1) }, { a -> key(a, android.view.KeyEvent.KEYCODE_DPAD_DOWN) }))

    /** Letters that no game has. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSearchNothing() =
        real("real_search_nothing", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Search)
        }, after = listOf({ a -> press(a, "q") }, { a -> press(a, "q") }))

    /** The narrowest screen held sideways: small keys, only the names of the games. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun realSearchClassic() =
        real("real_search_classic", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            it.open(com.swordfish.lemuroid.app.flint.Screen.Search)
        }, after = listOf({ a -> press(a, "e") }, { a -> key(a, android.view.KeyEvent.KEYCODE_BUTTON_R1) }))

    /** 4:3 with a controller: only "Random" at the left of the bar, the search is in the header. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun realLibraryClassic() =
        real("real_library_classic", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true) })

    /** Held upright, opened with a button: Cauldron's own keys. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realSearchUpright() =
        real("real_search_upright", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            it.open(com.swordfish.lemuroid.app.flint.Screen.Search)
        })

    /** Held upright, opened with a finger: a real text field for Android's keyboard, also with a controller. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realSearchUprightFinger() =
        real("real_search_upright_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            com.swordfish.lemuroid.app.flint.LastInput.finger = true
            it.open(com.swordfish.lemuroid.app.flint.Screen.Search)
        })

    /** The list view, as Hearth's: plain rows in one panel, the focused row with its details, the cover at the right. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLibraryList() =
        real("real_library_list", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
            seedLibrary()
            com.swordfish.lemuroid.app.flint.FlintPrefs.setGridView(org.robolectric.RuntimeEnvironment.getApplication(), false)
        })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLibraryLight() =
        real("real_library_light", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(theme = com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_LIGHT) })

    /** The library grid with SNES in 4:3 (landscape box art), held sideways: four covers in a row. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLibrary43() =
        real("real_library_43", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(snesShape = "4:3") })

    /** Favorites in 4:3 with covers of every shape: tall ones cropped, box art filling, the square and the wide one whole. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFavorites43() =
        real("real_favorites_43", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(mixed = true, favShape = "4:3") })

    /** Favorites in 16:9: the wide picture fills, the square one and the box art stay whole. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFavorites169() =
        real("real_favorites_169", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(mixed = true, favShape = "16:9") })

    /** Favorites in the upright Showcase, the square cover of Super Metroid (played last) in the middle, shown whole. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realShowcaseUprightFavorites() =
        real("real_showcase_upright_favorites", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(showcase = true, mixed = true) })

    /** The library with a collection of the player's: its tab after Recent, with its count, opened. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLibraryCollection() =
        real("real_library_collection", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
            seedLibrary()
            val app = org.robolectric.RuntimeEnvironment.getApplication()
            val db = androidx.room.Room.databaseBuilder(app, com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase::class.java, com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase.DB_NAME)
                .allowMainThreadQueries().build()
            val files = kotlinx.coroutines.runBlocking { db.gameDao().flintAll() }.take(3).map { it.fileUri }
            db.close()
            val id = com.swordfish.lemuroid.app.flint.Collections.create(app, "Couch co-op")
            files.forEach { com.swordfish.lemuroid.app.flint.Collections.toggle(app, id, it) }
            com.swordfish.lemuroid.app.flint.FlintPrefs.setLastTab(app, com.swordfish.lemuroid.app.flint.Collections.tabKey(id))
        })

    /** The SNES tab while Hearth sets SNES to 4:3: Cauldron's own shape (2:3) stays saved. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLibraryHearthShapes() =
        real("real_library_hearth_shapes", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
            seedLibrary()
            hearthShapes(org.robolectric.RuntimeEnvironment.getApplication(), "snes=4:3,nes=2:3,favorites=2:3")
        }, then = { hearthFound() })

    /** Look and sound with Match Hearth on, the focus on Theme, which Hearth sets: greyed, "Set in Hearth", and why at the right. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLockedRow() =
        real("real_locked_row", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
            seedLibrary()
            hearthShapes(org.robolectric.RuntimeEnvironment.getApplication(), "snes=4:3,favorites=2:3")
        }, then = {
            hearthFound()
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.LOOK))
        })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareLibraryDark() = flareScreen("real_flare_library_dark", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_DARK)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareShowcaseDark() = flareScreen("real_flare_showcase_dark", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_DARK, showcase = true)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareLookDark() = flareLook("real_flare_look_dark", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_DARK)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareLibraryLight() = flareScreen("real_flare_library_light", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_LIGHT)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareShowcaseLight() = flareScreen("real_flare_showcase_light", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_LIGHT, showcase = true)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareLookLight() = flareLook("real_flare_look_light", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_LIGHT)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareLibraryAmoled() = flareScreen("real_flare_library_amoled", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_AMOLED)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareShowcaseAmoled() = flareScreen("real_flare_showcase_amoled", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_AMOLED, showcase = true)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareLookAmoled() = flareLook("real_flare_look_amoled", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_AMOLED)

    /** Look and sound: the four themes as rows, the accent, Animations as a switch. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsLook() =
        real("real_settings_look", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.LOOK)) })

    /** "Follow system" while Android is light. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "+notnight")
    @Test fun realFollowSystem() =
        real("real_follow_system", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(theme = com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_SYSTEM) }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.LOOK)) })

    // ---- rc19 ----

    /** Look and sound while Hearth sets the look, the focus on a colour: at full strength, no A in the bar, Hearth's name at the right. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realAccentFromHearth() =
        real("real_accent_from_hearth", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
            seedLibrary()
            hearthShapes(org.robolectric.RuntimeEnvironment.getApplication(), "snes=4:3,favorites=2:3")
        }, then = {
            hearthFound()
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.LOOK))
        }, keys = List(2) { android.view.KeyEvent.KEYCODE_DPAD_DOWN })

    /** What the heading over the colours says. */
    @Test fun theHeadingOverTheColours() {
        val names = com.swordfish.lemuroid.app.flint.ui.accentNames
        fun h(focused: String?, chosen: String, hearth: Boolean = false) = com.swordfish.lemuroid.app.flint.ui.accentHeading(focused?.let { names.indexOf(it) }, names.indexOf(chosen), hearth).replace("  ", " ")
        assertEquals("Accent colour \u00B7 Amber", h(null, "Amber"))
        assertEquals("Accent colour \u00B7 Blue", h("Blue", "Amber"))
        assertEquals("Accent colour \u00B7 Flare, with grey surfaces", h(null, "Flare"))
        assertEquals("Accent colour \u00B7 Flare, with grey surfaces", h("Flare", "Amber"))
        assertEquals("Accent colour \u00B7 Set in Hearth", h("Blue", "Amber", hearth = true))
        assertEquals("a colour of Hearth's Cauldron doesn't know has no check mark", -1, com.swordfish.lemuroid.app.flint.ui.accentNamed("Turquoise"))
    }
}
