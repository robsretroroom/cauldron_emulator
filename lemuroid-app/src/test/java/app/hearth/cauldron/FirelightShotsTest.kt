package app.hearth.cauldron

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layoutId
import com.swordfish.lemuroid.app.flint.ui.firelight.LocalFireBand
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.takahirom.roborazzi.captureRoboImage
import com.swordfish.lemuroid.app.flint.ui.firelight.*
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Draws Cauldron's Firelight screens with the canvas's sample data at the canvas's size (1280 by 720) into
 * build/screens/firelight, to lay beside the boards of "Firelight — all four apps".
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = android.app.Application::class)
class FirelightShotsTest {
    @get:Rule(order = 0)
    val register =
        object : org.junit.rules.TestWatcher() {
            override fun starting(description: org.junit.runner.Description) {
                val app = org.robolectric.RuntimeEnvironment.getApplication()
                org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(
                    android.content.ComponentName(app, androidx.activity.ComponentActivity::class.java),
                )
            }
        }

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private val covers = listOf(0xFF4B2A5A, 0xFF2E4A3A, 0xFF6A3A26, 0xFF2C3E5E, 0xFF5E2A3C, 0xFF4A4A26, 0xFF2A5056, 0xFF5A3A6A).map { Color(it) }

    private fun board(name: String, art: (@Composable () -> Unit)? = null, content: @Composable (FirePal) -> Unit) {
        val pal = firePal(FireMode.Dark)
        rule.setContent {
            CauldronFireType {
                FireBackdrop(pal, art = if (art != null) ({ art() }) else null) { content(pal) }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screens/firelight/$name.png")
    }

    /** The canvas's stand-in for a game: a dark scene, blurred once and darkened, as the pause menu shows the still. */
    @Composable
    private fun GameStill() {
        Box(Modifier.fillMaxSize().blur(8.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Color(0xFF1A1630))
                drawRect(Color(0xFF3A2C4A), topLeft = androidx.compose.ui.geometry.Offset(0f, 520f), size = androidx.compose.ui.geometry.Size(size.width, 200f))
                drawRect(Color(0xFF4A3A5E), topLeft = androidx.compose.ui.geometry.Offset(120f, 440f), size = androidx.compose.ui.geometry.Size(160f, 80f))
                drawRect(Color(0xFF4A3A5E), topLeft = androidx.compose.ui.geometry.Offset(760f, 380f), size = androidx.compose.ui.geometry.Size(240f, 140f))
                drawRect(Color(0xFFE8A44A), topLeft = androidx.compose.ui.geometry.Offset(560f, 456f), size = androidx.compose.ui.geometry.Size(40f, 64f))
            }
        }
        Box(Modifier.fillMaxSize().background(Color(0xCC120805)))
    }

    /** The canvas's stand-in artwork of a game page. */
    @Composable
    private fun PageArt() {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Color(0xFF1E1030))
            drawCircle(Color(0xFF3E2452), 210f, androidx.compose.ui.geometry.Offset(1010f, 190f))
            drawCircle(Color(0xFF683466), 150f, androidx.compose.ui.geometry.Offset(1010f, 190f))
        }
    }

    /** The canvas's stand-in game logo: wide. */
    @Composable
    private fun WideLogo() {
        BasicText("SUPER METROID", softWrap = false, maxLines = 1, style = TextStyle(color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic))
    }

    private val tabs = listOf("All", "Favorites", "Recent", "|", "SNES", "GBA", "PS1", "N64", "MD").map { if (it == "|") FireTab("", true) else FireTab(it) }

    @Test fun library() = board("cauldron_library") { pal -> Library(pal) }

    /** As the app shows it: no band under the bar, and the covers fade out above it. */
    @Test fun libraryClear() = board("cauldron_library_clear") { pal ->
        androidx.compose.runtime.CompositionLocalProvider(LocalFireBand provides false) { Library(pal) }
    }

    @Composable
    private fun Library(pal: FirePal) {
        val titles = listOf("Chrono Trigger", "Donkey Kong Country 2", "EarthBound", "F-Zero", "Final Fantasy VI", "Kirby Super Star", "Mega Man X", "Secret of Mana", "Star Fox", "Super Mario Kart", "Super Mario World", "Super Metroid", "Yoshi’s Island", "A Link to the Past")
        FireCauldronLibrary(
            pal, tabs, 4, "Super Metroid", "Played 2 h ago · 14 h · slot 2 saved",
            listOf(CauldronRecent("GBA", "Minish Cap", "yesterday"), CauldronRecent("PS1", "Spyro 2", "3 days ago")), titles, 0,
            contCover = { Box(Modifier.fillMaxSize().background(covers[0])) },
            coverArt = { i -> Box(Modifier.fillMaxSize().background(covers[i % 8])) },
        )
    }

    private val slots = listOf(CauldronSlot(1, true, "Maridia · 2 h ago"), CauldronSlot(2, true, "Norfair · today"), CauldronSlot(3, true, "Crateria · 3 d"), CauldronSlot(4, false, "Empty"))
    private val quick = listOf(
        CauldronQuick(FireIcons.fastForward, "Fast forward", "On", true), CauldronQuick(FireIcons.mute, "Mute", "Off"),
        CauldronQuick(FireIcons.touch, "On-screen controls", "Auto", true), CauldronQuick(FireIcons.display, "Picture", "Shader: CRT soft"),
        CauldronQuick(FireIcons.pad, "Controls", "Controller 1"), CauldronQuick(FireIcons.chip, "Core options", "Snes9x"),
        CauldronQuick(FireIcons.bolt, "Frame rate", "Hidden"), CauldronQuick(FireIcons.volume, "Volume", "80%"),
    )

    @Test fun pauseWide() = board("cauldron_pause", art = { GameStill() }) { pal ->
        FireCauldronPause(pal, "Super Metroid", "Paused · 14 h played", slots, quick, "action:0", logoAspect = 7.5f, logo = { WideLogo() }, slotArt = { i -> Box(Modifier.fillMaxSize().background(covers[(i * 3) % 8])) })
    }

    @Test fun pauseTall() = board("cauldron_pause_tall", art = { GameStill() }) { pal ->
        FireCauldronPause(pal, "Super Metroid", "Paused · 14 h played", slots, quick, "action:0", logoAspect = 0.9f, logo = { WideLogo() }, slotArt = { i -> Box(Modifier.fillMaxSize().background(covers[(i * 3) % 8])) })
    }

    @Composable
    private fun Page(pal: FirePal, withCover: Boolean, logo: Boolean) {
        FireGamePage(
            FireApp.Cauldron, "Super Metroid", "SNES · 112 games",
            listOf(FireFact("Released", "1994"), FireFact("Genre", "Action"), FireFact("Developer", "Nintendo R&D1"), FireFact("Played", "14 h")),
            "Samus Aran returns to Zebes to recover the last Metroid. Explore a vast, interconnected world, find new powers and open the way back to places you already passed.",
            "Snes9x · last saved in slot 2, today", pal,
            logoBox = { FireLogoBox("Super Metroid", pal, FireLogoSpec.PAGE_W, FireLogoSpec.PAGE_H, logoAspect = if (logo) 7.5f else null, logo = { WideLogo() }) },
            back = { FireIconButton(FireIcons.back, "Back", pal, false) },
            headerRight = { FireIconButton(FireIcons.search, "Search", pal, false); FireStatus("16:48", 82, pal) },
            buttons = {
                FireButton("Play", pal, true, style = FireButtonStyle.Primary, icon = FireIcons.play, height = 48.dp)
                FireButton("Options", pal, false, height = 48.dp)
                FireButton("Favorite", pal, false, icon = FireIcons.star, height = 48.dp)
            },
            cover = if (withCover) ({ FireBigCover(pal) { Box(Modifier.fillMaxSize().background(covers[0])) } }) else null,
        )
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

    /**
     * The real app, started as on a device with no data of its own yet, and drawn as it is. As screens move to Firelight,
     * these pictures show the real thing next to the boards. A screen that needs saved data or a device feature may draw
     * its first-run or empty state, or fail here: the picture step never stops the build.
     */
    private fun real(
        name: String,
        activity: Class<out android.app.Activity>,
        /** Prepares the app's settings and data before it starts; they always start from a fresh install. */
        prepare: () -> Unit = {},
        /** Runs once the first screen is there, with Cauldron's own state: opens another screen. */
        then: ((com.swordfish.lemuroid.app.flint.FlintState) -> Unit)? = null,
        /** What the activity is started with, made after [prepare]. */
        intent: (() -> android.content.Intent)? = null,
        /** Runs once the first screen is there, with the activity itself (the pause menu's pages). */
        onActivity: ((android.app.Activity) -> Unit)? = null,
        /** Pressed one after the other at the very end (KeyEvent.KEYCODE_DPAD_DOWN …), to move the focus as the D-pad does. */
        keys: List<Int> = emptyList(),
        /** Tapped before [keys], in pixels of the picture: A doesn't press an item here (TestImages.controller puts the focus around it). */
        taps: List<Pair<Float, Float>> = emptyList(),
    ) {
        freshInstall()
        prepare()
        val a = (if (intent != null) org.robolectric.Robolectric.buildActivity(activity, intent()) else org.robolectric.Robolectric.buildActivity(activity)).setup().get()
        // as on a handheld once a button is pressed: out of touch mode, so the screens can give an item the focus and it shows
        runCatching {
            val info = android.view.View::class.java.getDeclaredField("mAttachInfo").apply { isAccessible = true }.get(a.window.decorView)
            info.javaClass.getDeclaredField("mInTouchMode").apply { isAccessible = true }.setBoolean(info, false)
        }
        val main = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        fun settle() {
            main.idleFor(java.time.Duration.ofSeconds(6))
            // the database answers on its own threads: give their results time to reach the screen and Compose a frame for them
            repeat(40) {
                Thread.sleep(50)
                main.idleFor(java.time.Duration.ofMillis(200))
                runCatching { rule.mainClock.advanceTimeBy(200) }
            }
        }
        settle()
        if (onActivity != null) {
            onActivity(a)
            settle()
        }
        if (then != null) {
            val st = a.javaClass.getDeclaredField("flint").apply { isAccessible = true }.get(a) as com.swordfish.lemuroid.app.flint.FlintState
            then(st)
            settle()
        }
        taps.forEach { (x, y) ->
            val t = android.os.SystemClock.uptimeMillis()
            val down = android.view.MotionEvent.obtain(t, t, android.view.MotionEvent.ACTION_DOWN, x, y, 0)
            a.dispatchTouchEvent(down)
            main.idleFor(java.time.Duration.ofMillis(40))
            val up = android.view.MotionEvent.obtain(t, t + 40, android.view.MotionEvent.ACTION_UP, x, y, 0)
            a.dispatchTouchEvent(up)
            settle()
        }
        keys.forEach { k ->
            a.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, k))
            a.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, k))
            settle()
        }
        a.window.decorView.captureRoboImage("build/screens/firelight/$name.png")
    }

    // MainActivity is injected by Dagger, so this one test runs with Cauldron's own application instead of the plain one
    // the boards use.
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realStart() = real("real_start", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java)

    /**
     * The tests share one run, and settings can outlive a test: every real screen starts from the settings of a fresh
     * install (each key a test sets, back at its default) and the fixed clock and battery.
     */
    private fun freshInstall() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        // Hearth's last answer is read once per process: forget it, so a test that sets one (shapes from Hearth) is alone
        runCatching { com.swordfish.lemuroid.app.flint.HearthTheme::class.java.getDeclaredField("loaded").apply { isAccessible = true }.setBoolean(null, false) }
        // a test's screen is never closed as on a device, so a locked row it left with the focus would keep A out of the next hints
        @Suppress("UNCHECKED_CAST")
        (Class.forName("com.swordfish.lemuroid.app.flint.ui.LockedFocus").getDeclaredField("row\$delegate").apply { isAccessible = true }.get(null) as androidx.compose.runtime.MutableState<Any?>).value = null
        // no finger yet, and the volume of the library
        com.swordfish.lemuroid.app.flint.LastInput.finger = false
        controllerInUse(false)
        com.swordfish.lemuroid.app.flint.Sounds.forLibrary()
        com.swordfish.lemuroid.app.flint.Sounds.hearthVolume = null
        com.swordfish.lemuroid.app.flint.ui.StatusFixed.time = "9:41"
        com.swordfish.lemuroid.app.flint.ui.StatusFixed.battery = 82
        com.swordfish.lemuroid.app.flint.ui.TestImages.software = true
        com.swordfish.lemuroid.app.flint.ui.TestImages.controller = true
        com.swordfish.lemuroid.app.flint.FlintPrefs.p(app).edit()
            .putBoolean("flint_setup_done", false)
            // the setup starts at its first step, not at the one the test before left
            .remove("flint_setup_step")
            .putBoolean("cauldron_tour_done", false)
            .putBoolean("flint_animations", true)
            .putBoolean("cauldron_tip_art", false)
            .putBoolean("cauldron_tip_bios", false)
            .putInt("flint_theme", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_DARK)
            .putInt("cauldron_library_style", 0)
            .remove("flint_accent")
            .remove("flint_last_tab")
            .remove("flint_grid_view")
            .remove("flint_fav_cover_ratio")
            .remove("flint_follow_hearth")
            .remove("flint_hearth_buttons")
            .remove("flint_collections")
            // per game settings (a game's own shader) don't outlive their test
            .also { e -> com.swordfish.lemuroid.app.flint.FlintPrefs.p(app).all.keys.filter { it.startsWith("flint_game_shader_") || it.startsWith("flint_game_core_") }.forEach { e.remove(it) } }
            .remove("cauldron_hearth_theme")
            // looked today: no test asks GitHub by itself
            .putLong("flint_update_last", System.currentTimeMillis())
            .remove("cauldron_update_found")
            .remove("cauldron_update_told")
            .remove("cauldron_letters_swapped")
            .remove("flint_from_hearth")
            .remove("cauldron_game_buttons")
            .remove("flint_nintendo_layout")
            .also { e -> listOf("SNES", "GBA", "PSX").forEach { e.remove("flint_cover_ratio_$it"); e.remove("cauldron_border_$it"); e.remove("cauldron_whole_pixels_$it") } }
            .commit()
        // every sample game counts as known, so nothing is searched for
        java.io.File(app.filesDir, "cauldron_known_games.txt").delete()
        com.swordfish.lemuroid.app.flint.Updates.notesForPictures = null
        com.swordfish.lemuroid.app.flint.Meta.coversForPictures = null
        // nor does a shot's auto save (a game with one shows Continue)
        runCatching { com.swordfish.lemuroid.lib.storage.DirectoriesManager(app).getStatesDirectory().listFiles()?.forEach { it.deleteRecursively() } }
    }

    /**
     * Cauldron after the setup, with sample games: no splash or tour, animations off, a fixed clock and battery, and the
     * canvas's games (Super Metroid played last, Minish Cap and Spyro 2 before it), none with a cover yet.
     */
    private fun seedLibrary(
        theme: Int = 0,
        showcase: Boolean = false,
        /** Favorites with covers of every shape (square, box art, wide, tall), opened on the Favorites tab. */
        mixed: Boolean = false,
        favShape: String? = null,
        /** SNES's own cover shape, and its covers drawn as landscape box art (as US/EU SNES boxes). */
        snesShape: String? = null,
    ) {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        com.swordfish.lemuroid.app.flint.FlintPrefs.p(app).edit()
            .putBoolean("flint_setup_done", true)
            .putBoolean("cauldron_tour_done", true)
            .putBoolean("flint_animations", false)
            .putBoolean("cauldron_tip_art", true)
            .putBoolean("cauldron_tip_bios", true)
            .putInt("flint_theme", theme)
            .putInt("cauldron_library_style", if (showcase) 1 else 0)
            .commit()
        val db = androidx.room.Room.databaseBuilder(app, com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase::class.java, com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase.DB_NAME)
            .allowMainThreadQueries().fallbackToDestructiveMigration().build()
        val now = System.currentTimeMillis()
        val snes = listOf(
            "Chrono Trigger", "Donkey Kong Country 2", "EarthBound", "F-Zero", "Final Fantasy VI", "Kirby Super Star", "Mega Man X",
            "Secret of Mana", "Star Fox", "Super Mario Kart", "Super Mario World", "Super Metroid", "Yoshi's Island", "A Link to the Past",
        )
        fun game(system: String, title: String, played: Long? = null, fav: Boolean = false) =
            com.swordfish.lemuroid.lib.library.db.entity.Game(
                fileName = "$title.rom", fileUri = "file:///storage/emulated/0/Hearth/Roms/$system/$title.rom", title = title, systemId = system,
                developer = null, coverFrontUrl = null, lastIndexedAt = now, lastPlayedAt = played, isFavorite = fav,
            )
        val favs = if (mixed) setOf("Chrono Trigger", "Super Metroid", "Super Mario World", "Star Fox", "Minish Cap") else setOf("Chrono Trigger")
        val all =
            snes.map { t -> game("snes", t, if (t == "Super Metroid") now - 2 * 3_600_000L else null, fav = t in favs) } +
                game("gba", "Minish Cap", now - 86_400_000L, fav = "Minish Cap" in favs) + game("psx", "Spyro 2", now - 3 * 86_400_000L)
        // the covers' own shapes: tall by default; with [mixed] a square one, box art, a wide one; with [snesShape] SNES box art
        fun size(g: com.swordfish.lemuroid.lib.library.db.entity.Game): Pair<Int, Int> =
            when {
                mixed && g.title == "Super Metroid" -> 400 to 400
                mixed && g.title == "Super Mario World" -> 420 to 300
                mixed && g.title == "Star Fox" -> 920 to 430
                snesShape != null && g.systemId == "snes" -> 420 to 300
                else -> 300 to 420
            }
        // every game with a cover drawn here; the first ones with a background, a wide picture, a logo and details too
        val withCovers = all.mapIndexed { i, g -> g.copy(customCoverUri = android.net.Uri.fromFile(sampleCover(app, g.title, i, size(g).first, size(g).second)).toString()) }
        db.gameDao().insert(withCovers)
        val stored = withCovers.map { g -> db.gameDao().selectByFileUri(g.fileUri)!! }
        db.close()
        stored.forEachIndexed { i, g ->
            if (i < 6 || g.title == "Super Metroid") {
                com.swordfish.lemuroid.app.flint.Meta.useArtFile(app, g, "hero", sampleScene(app, g.title, i, 1280, 720, "hero").path)
                com.swordfish.lemuroid.app.flint.Meta.useArtFile(app, g, "wide", sampleScene(app, g.title, i, 920, 430, "wide").path)
                com.swordfish.lemuroid.app.flint.Meta.useArtFile(app, g, "logo", sampleLogo(app, g.title).path)
                com.swordfish.lemuroid.app.flint.Meta.setDetails(app, g, sampleDetails[g.title] ?: sampleDetails.getValue("Super Metroid"))
            }
        }
        com.swordfish.lemuroid.app.flint.FlintPrefs.p(app).edit().putString("flint_last_tab", if (mixed) "fav" else "SNES").commit()
        if (favShape != null) com.swordfish.lemuroid.app.flint.FlintPrefs.setFavCoverRatio(app, favShape)
        if (snesShape != null) com.swordfish.lemuroid.app.flint.FlintPrefs.setSystemCoverRatio(app, "SNES", snesShape)
    }

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLibrary() = real("real_library", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() })

    /** B on the library with nowhere left to go: the message before Cauldron closes, with the key (a controller). */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realCloseHint() = real("real_close_hint", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.closeHintMs = 600_000; it.backOrClose(byController = true) })

    /** The same after Android's back: the words alone. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realCloseHintTouch() = real("real_close_hint_touch", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.closeHintMs = 600_000; it.backOrClose(byController = false) })

    private val coverColors = listOf(0xFF4B2A5A, 0xFF2E4A3A, 0xFF6A3A26, 0xFF2C3E5E, 0xFF5E2A3C, 0xFF4A4A26, 0xFF2A5056, 0xFF5A3A6A)

    private val sampleDetails =
        mapOf(
            "Super Metroid" to com.swordfish.lemuroid.app.flint.GameDetails(
                released = "1994", genre = "Action", developer = "Nintendo R&D1", publisher = "Nintendo",
                summary = "Samus Aran returns to Zebes to recover the last Metroid. Explore a vast, interconnected world, find new powers and open the way back to places you already passed.",
            ),
            "Chrono Trigger" to com.swordfish.lemuroid.app.flint.GameDetails(
                released = "1995", genre = "Role-playing", developer = "Square", publisher = "Square",
                summary = "A fair, a broken teleporter and a trip through time: Crono and his friends travel between eras to stop a disaster that ends the world.",
            ),
        )

    /** A cover drawn for the tests: a deep colour, a lighter shape, the title in large letters at the bottom. */
    private fun sampleCover(app: android.content.Context, title: String, i: Int, w: Int = 300, h: Int = 420): java.io.File {
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        val base = coverColors[i % coverColors.size].toInt()
        c.drawColor(base)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.color = android.graphics.Color.argb(90, 255, 220, 180)
        c.drawCircle(w * 0.7f, h * 0.32f, w * 0.34f, paint)
        // no name painted in: the app's own name bar is what the pictures check
        paint.color = android.graphics.Color.argb(70, 0, 0, 0)
        val hill = android.graphics.Path().apply {
            moveTo(0f, h * 0.8f); quadTo(w * 0.4f, h * 0.62f, w.toFloat(), h * 0.76f); lineTo(w.toFloat(), h.toFloat()); lineTo(0f, h.toFloat()); close()
        }
        c.drawPath(hill, paint)
        val f = java.io.File(app.filesDir, "sample_cover_$i.png")
        f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        return f
    }

    /** A wide scene drawn for the tests: sky, hills and a sun, in the game's colour. */
    private fun sampleScene(app: android.content.Context, title: String, i: Int, w: Int, h: Int, kind: String): java.io.File {
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        val base = coverColors[i % coverColors.size].toInt()
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.shader = android.graphics.LinearGradient(0f, 0f, 0f, h.toFloat(), base, android.graphics.Color.rgb(20, 14, 24), android.graphics.Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null
        paint.color = android.graphics.Color.argb(200, 230, 150, 90)
        c.drawCircle(w * 0.72f, h * 0.34f, h * 0.16f, paint)
        paint.color = android.graphics.Color.argb(255, 30, 22, 36)
        val hills = android.graphics.Path().apply {
            moveTo(0f, h * 0.75f); quadTo(w * 0.25f, h * 0.55f, w * 0.5f, h * 0.72f); quadTo(w * 0.75f, h * 0.88f, w.toFloat(), h * 0.66f)
            lineTo(w.toFloat(), h.toFloat()); lineTo(0f, h.toFloat()); close()
        }
        c.drawPath(hills, paint)
        val f = java.io.File(app.filesDir, "sample_${kind}_$i.png")
        f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        return f
    }

    /** A logo drawn for the tests: the title in bold capitals on a see-through background. */
    private fun sampleLogo(app: android.content.Context, title: String): java.io.File {
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.textSize = 72f
        paint.isFakeBoldText = true
        paint.textSkewX = -0.2f
        paint.color = android.graphics.Color.WHITE
        val text = title.uppercase()
        val w = paint.measureText(text).toInt() + 40
        val bmp = android.graphics.Bitmap.createBitmap(w, 110, android.graphics.Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(bmp).drawText(text, 20f, 82f, paint)
        val f = java.io.File(app.filesDir, "sample_logo_" + title.hashCode() + ".png")
        f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        return f
    }

    /** The id of a sample game, by its title. */
    private fun sampleId(title: String): Int {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val db = androidx.room.Room.databaseBuilder(app, com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase::class.java, com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase.DB_NAME)
            .allowMainThreadQueries().build()
        val id = kotlinx.coroutines.runBlocking { db.gameDao().selectByFileUri("file:///storage/emulated/0/Hearth/Roms/snes/$title.rom")?.id } ?: 1
        db.close()
        return id
    }

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realGamePage() =
        real("real_game_page", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.GamePage(sampleId("Super Metroid")))
        })

    /** A still of a game as the pause menu gets it: a dark scene with a few shapes, saved where the game saves it. */
    private fun sampleStill(): String {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val bmp = android.graphics.Bitmap.createBitmap(640, 360, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        c.drawColor(android.graphics.Color.rgb(28, 18, 40))
        val paint = android.graphics.Paint()
        paint.color = android.graphics.Color.rgb(90, 40, 70); c.drawRect(0f, 250f, 640f, 360f, paint)
        paint.color = android.graphics.Color.rgb(140, 70, 40); c.drawRect(280f, 170f, 320f, 250f, paint)
        paint.color = android.graphics.Color.rgb(60, 90, 120); c.drawRect(60f, 120f, 200f, 250f, paint)
        paint.color = android.graphics.Color.rgb(200, 120, 60); c.drawCircle(500f, 110f, 40f, paint)
        val f = java.io.File(app.cacheDir, "cauldron_pause_still.jpg")
        f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it) }
        return f.path
    }

    /** The pause menu over Super Metroid, as the game opens it: four empty slots, fast forward and sound. */
    private fun pauseIntent(): android.content.Intent {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val game = com.swordfish.lemuroid.lib.library.db.entity.Game(
            id = sampleId("Super Metroid"), fileName = "Super Metroid.rom", fileUri = "file:///storage/emulated/0/Hearth/Roms/snes/Super Metroid.rom",
            title = "Super Metroid", systemId = "snes", developer = null, coverFrontUrl = null, lastIndexedAt = 0L,
        )
        val system = com.swordfish.lemuroid.lib.library.GameSystem.findById("snes")
        return android.content.Intent(app, com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java)
            .putExtra(com.swordfish.lemuroid.app.shared.GameMenuContract.EXTRA_CORE_OPTIONS, arrayOf<com.swordfish.lemuroid.app.shared.coreoptions.LemuroidCoreOption>())
            .putExtra(com.swordfish.lemuroid.app.shared.GameMenuContract.EXTRA_ADVANCED_CORE_OPTIONS, arrayOf<com.swordfish.lemuroid.app.shared.coreoptions.LemuroidCoreOption>())
            .putExtra(com.swordfish.lemuroid.app.shared.GameMenuContract.EXTRA_GAME, game)
            .putExtra(com.swordfish.lemuroid.app.shared.GameMenuContract.EXTRA_SYSTEM_CORE_CONFIG, system.systemCoreConfigs.first())
            .putExtra(com.swordfish.lemuroid.app.shared.GameMenuContract.EXTRA_AUDIO_ENABLED, true)
            .putExtra(com.swordfish.lemuroid.app.shared.GameMenuContract.EXTRA_FAST_FORWARD_SUPPORTED, true)
            .putExtra(com.swordfish.lemuroid.app.shared.GameMenuContract.EXTRA_FAST_FORWARD, true)
            .putExtra(com.swordfish.lemuroid.app.shared.GameMenuContract.EXTRA_DISKS, 1)
            .putExtra(com.swordfish.lemuroid.app.shared.GameMenuContract.EXTRA_CURRENT_DISK, 0)
            .putExtra("cauldron_still", sampleStill())
    }

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realPause() =
        real("real_pause", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary() }, intent = { pauseIntent() })

    /** The focus on an empty save slot: A saves there. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realPauseEmptySlot() =
        real("real_pause_empty_slot", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary() }, intent = { pauseIntent() }, keys = listOf(android.view.KeyEvent.KEYCODE_DPAD_DOWN))

    /** Opens a page of the pause menu's game settings: 0 Picture, 1 Controls, 2 Core options. */
    private fun ingame(name: String, tab: Int) =
        real(name, com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary() }, intent = { pauseIntent() }, onActivity = { a ->
            val nav = a.javaClass.getDeclaredField("flintNav").apply { isAccessible = true }.get(a) as com.swordfish.lemuroid.app.flint.ui.GameMenuNav
            nav.tab = tab
            nav.page = "settings"
        })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realIngamePicture() = ingame("real_ingame_picture", 0)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realIngameControls() = ingame("real_ingame_controls", 1)

    /** A choice over the pause menu (Button style): the picked row has the focus, as soon as the window is open. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realIngameButtonStyle() =
        real("real_ingame_button_style", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary() }, intent = { pauseIntent() }, onActivity = { a ->
            val nav = a.javaClass.getDeclaredField("flintNav").apply { isAccessible = true }.get(a) as com.swordfish.lemuroid.app.flint.ui.GameMenuNav
            nav.tab = 1
            nav.page = "settings"
            nav.pick = com.swordfish.lemuroid.app.flint.Dlg.Pick("On-screen style", listOf("Dark", "Light", "Outline"), 1) {}
        })

    /** "Press a button for A" over the pause menu: any button, B too; the bar runs down, Cancel by touch. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realIngamePressButton() =
        real("real_ingame_press_button", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary() }, intent = { pauseIntent() }, onActivity = { a ->
            val nav = a.javaClass.getDeclaredField("flintNav").apply { isAccessible = true }.get(a) as com.swordfish.lemuroid.app.flint.ui.GameMenuNav
            nav.tab = 1
            nav.page = "settings"
            nav.pick = com.swordfish.lemuroid.app.flint.Dlg.Capture("Press a button for A", "The game's A, for every game with Snes9x. Any button of your controller, also B. Wait 5 seconds to keep the one it has.") {}
        })

    /** Button opacity over the pause menu: Hearth's slider dialog, the bar focused. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realIngameButtonOpacity() =
        real("real_ingame_button_opacity", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary() }, intent = { pauseIntent() }, onActivity = { a ->
            val nav = a.javaClass.getDeclaredField("flintNav").apply { isAccessible = true }.get(a) as com.swordfish.lemuroid.app.flint.ui.GameMenuNav
            nav.tab = 1
            nav.page = "settings"
            nav.pick = com.swordfish.lemuroid.app.flint.ui.buttonOpacityDialog(a) {}
        })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realIngameCore() = ingame("real_ingame_core", 2)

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
        }, taps = listOf(197f to 194f))

    /** Search settings: "aa" typed, then X deletes one: "a" finds settings, "aa" none. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsSearch() =
        real("real_settings_search", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SEARCH))
        }, keys = listOf(android.view.KeyEvent.KEYCODE_BUTTON_X), taps = listOf(70f to 317f, 70f to 317f))

    /** A controller built in or connected, as on a handheld held upright (the tests' machine has none). */
    private fun controllerInUse(on: Boolean) {
        val c = com.swordfish.lemuroid.app.flint.ui.firelight.FireController
        @Suppress("UNCHECKED_CAST")
        (c.javaClass.getDeclaredField("inUse\$delegate").apply { isAccessible = true }.get(c) as androidx.compose.runtime.MutableState<Boolean>).value = on
    }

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

    /** The same for Search settings. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realSettingsSearchUprightFinger() =
        real("real_settings_search_upright_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            com.swordfish.lemuroid.app.flint.LastInput.finger = true
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SEARCH))
        })

    /** A text field in a window, held upright and opened with a button: Cauldron's own keys under it. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realTextDialogUpright() =
        real("real_text_dialog_upright", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Text("Name of the new collection", "") {}
        })

    /** The same window opened with a finger: Android's keyboard. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realTextDialogUprightFinger() =
        real("real_text_dialog_upright_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            com.swordfish.lemuroid.app.flint.LastInput.finger = true
            it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Text("Name of the new collection", "") {}
        })

    /** An update that downloads: the kit's row for downloads. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realUpdateDownloading() =
        real("real_update_downloading", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SYSTEM))
            it.update = com.swordfish.lemuroid.app.flint.Updates.Release("9.0.0", "", null, "", false)
            it.updating = true
            it.updateProgress = 0.52f
        })

    /** The same while the size is not known, as a core that downloads has it: no number. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realUpdateDownloadingNoSize() =
        real("real_update_downloading_no_size", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SYSTEM))
            it.update = com.swordfish.lemuroid.app.flint.Updates.Release("9.0.0", "", null, "", false)
            it.updating = true
            it.updateProgress = null
        })

    /** Whose sound volume counts: the guide's "Sound volume" and "Handover". */
    @Test fun whoseVolume() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val p = com.swordfish.lemuroid.app.flint.FlintPrefs
        val s = com.swordfish.lemuroid.app.flint.Sounds
        fun check(
            what: String,
            want: Int,
        ) = org.junit.Assert.assertEquals(what, want, s.volumeNow(app))
        freshInstall()
        p.setSoundVolume(app, 35)
        try {
            s.hearthVolume = 80
            check("Match Hearth off: its own", 35)
            org.junit.Assert.assertFalse(s.hearthSetsVolume(app))
            p.setFollowHearth(app, true)
            check("Match Hearth on: Hearth's", 80)
            org.junit.Assert.assertTrue(s.hearthSetsVolume(app))
            s.hearthVolume = -1
            check("an older Hearth: the kit's", 60)
            s.hearthVolume = null
            check("Hearth not installed: its own", 35)
            org.junit.Assert.assertFalse(s.hearthSetsVolume(app))
            p.setFollowHearth(app, false)
            s.hearthVolume = 80
            s.forHearthsGame(0)
            check("a game from Hearth, silent", 0)
            s.forHearthsGame(25)
            check("a game from Hearth", 25)
            s.forHearthsGame(null)
            check("a game from an older Hearth: soundVolume", 80)
            s.forLibrary()
            check("back in the library: its own", 35)
        } finally {
            p.p(app).edit().remove("flint_sound_volume").commit()
            freshInstall()
        }
    }

    /** Android's "Remove animations" counts like the Animations switch being off. */
    @Test fun removeAnimations() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val p = com.swordfish.lemuroid.app.flint.FlintPrefs
        freshInstall()
        val scale = android.provider.Settings.Global.ANIMATOR_DURATION_SCALE
        android.provider.Settings.Global.putFloat(app.contentResolver, scale, 1f)
        org.junit.Assert.assertTrue(p.moves(app))
        android.provider.Settings.Global.putFloat(app.contentResolver, scale, 0f)
        org.junit.Assert.assertFalse(p.moves(app))
        android.provider.Settings.Global.putFloat(app.contentResolver, scale, 1f)
        p.setAnimations(app, false)
        org.junit.Assert.assertFalse(p.moves(app))
        freshInstall()
    }

    /** A sample game, as the database has it. */
    private fun sampleGame(title: String): com.swordfish.lemuroid.lib.library.db.entity.Game {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val db = androidx.room.Room.databaseBuilder(app, com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase::class.java, com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase.DB_NAME)
            .allowMainThreadQueries().build()
        val g = db.gameDao().selectByFileUri("file:///storage/emulated/0/Hearth/Roms/snes/$title.rom")!!
        db.close()
        return g
    }

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realStartMenu() =
        real("real_start_menu", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.dialog = com.swordfish.lemuroid.app.flint.Dlg.StartMenu
        })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realGameSheet() =
        real("real_game_sheet", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Options(sampleGame("Super Metroid"))
        })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realConfirm() =
        real("real_confirm", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Confirm("Delete the saves of Super Metroid?", "The auto save and the four save slots go. Progress the game keeps by itself (in-game saves) stays.", "Delete", danger = true) {}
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

    /** SNES's own page, as Hearth's Platform settings: its cover shape, its core and its BIOS files. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSystemPage() =
        real("real_system_page", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(snesShape = "4:3") }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.SystemPage("SNES"))
        })

    /** Settings: the eight cards of the Settings board. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettings() =
        real("real_settings", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings())
        })

    /** Settings, Playing: the page with its tabs, groups and About this setting. */
    /** Settings, Controls: the Button style tiles, Glass in use, as the board "Button style tiles as the kit draws them". */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realButtonStyle() =
        cauldronShot("real_button_style") {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(Modifier.width(780.dp)) { com.swordfish.lemuroid.app.flint.ui.ButtonStyleTiles {} }
            }
        }

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsPlaying() =
        real("real_settings_playing", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.PLAYING))
        })

    /** Up from the first card, and from a page's first row, reaches the back button. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsBack() =
        real("real_settings_back", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings())
        }, keys = listOf(android.view.KeyEvent.KEYCODE_DPAD_UP))

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsPageBack() =
        real("real_settings_page_back", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.PLAYING))
        }, keys = listOf(android.view.KeyEvent.KEYCODE_DPAD_UP))

    /** The tour, card 2: the hole around the tabs. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realTour2() =
        real("real_tour_2", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.tour = 1 })

    /** The tour, card 3: the hole around the first game, the card beside it. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realTour3() =
        real("real_tour_3", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.tour = 2 })

    /**
     * The borders around the game, as the boards "Border: …": the game's rectangle worked out as on the game screen
     * (GameScreen.gameRect, Fill or Whole pixels), a stand-in for the game drawn in it, the border in front with its hole.
     * SNES for every border, the Game Boy Color for the handheld frame.
     */
    private fun borderShot(
        name: String,
        border: com.swordfish.lemuroid.app.flint.GameScreen.Border,
        whole: Boolean,
        system: String = "snes",
        /** Held upright: the game gets the area above the on-screen controls, laid out as on the game screen. */
        upright: Boolean = false,
    ) {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        com.swordfish.lemuroid.app.flint.ui.TestImages.software = true
        val pal = firePal(FireMode.Dark)
        rule.setContent {
            CauldronFireType {
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
                    // the device's real screen: all of it held sideways; held upright, what the game screen's layout leaves
                    // above the two pads (stand-ins, square as the pads)
                    val upArea = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
                    if (upright) {
                        androidx.constraintlayout.compose.ConstraintLayout(
                            constraintSet = com.swordfish.lemuroid.app.mobile.feature.game.GameScreenLayout.buildConstraintSet(false, true),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Box(Modifier.layoutId(com.swordfish.lemuroid.app.mobile.feature.game.GameScreenLayout.CONSTRAINTS_GAME_VIEW).onGloballyPositioned { upArea.value = it.boundsInRoot() })
                            Box(Modifier.layoutId(com.swordfish.lemuroid.app.mobile.feature.game.GameScreenLayout.CONSTRAINTS_LEFT_PAD).aspectRatio(1f))
                            Box(Modifier.layoutId(com.swordfish.lemuroid.app.mobile.feature.game.GameScreenLayout.CONSTRAINTS_RIGHT_PAD).aspectRatio(1f))
                        }
                    }
                    val area = if (upright) upArea.value ?: return@BoxWithConstraints else androidx.compose.ui.geometry.Rect(0f, 0f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
                    val spec = com.swordfish.lemuroid.app.flint.GameScreen.spec(system)!!
                    val r = com.swordfish.lemuroid.app.flint.GameScreen.gameRect(area, spec.aspect, if (whole) spec.ntsc else null, "center", border.inset, border.marginDp)
                    // the game: sky, clouds, hills and the ground, in whole blocks like a game's pixels
                    Canvas(Modifier.fillMaxSize()) {
                        val px = r.width / 64f
                        fun block(x: Float, y: Float, w: Float, h: Float, c: Color) =
                            drawRect(c, androidx.compose.ui.geometry.Offset(r.left + x * px, r.top + y * px), androidx.compose.ui.geometry.Size(w * px, h * px))
                        val rows = r.height / px
                        drawRect(Color(0xFF5A8FE8), androidx.compose.ui.geometry.Offset(r.left, r.top), androidx.compose.ui.geometry.Size(r.width, r.height))
                        block(8f, 6f, 8f, 2f, Color.White); block(10f, 5f, 4f, 1f, Color.White)
                        block(40f, 9f, 9f, 2f, Color.White); block(42f, 8f, 5f, 1f, Color.White)
                        block(6f, rows - 18f, 18f, 8f, Color(0xFF3E8E41)); block(26f, rows - 22f, 22f, 12f, Color(0xFF2F7A35)); block(48f, rows - 16f, 16f, 6f, Color(0xFF3E8E41))
                        block(0f, rows - 10f, 64f, 2f, Color(0xFFF2B38A)); block(0f, rows - 8f, 64f, 8f, Color(0xFFB8541E))
                        block(14f, rows - 14f, 3f, 4f, Color(0xFF2A4FD0)); block(14f, rows - 16f, 3f, 2f, Color(0xFFE8B090))
                    }
                    com.swordfish.lemuroid.app.flint.ui.GameBorder(border, r, pal)
                }
            }
        }
        // the blurred art loads on its own thread
        repeat(25) {
            Thread.sleep(150)
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200))
            rule.mainClock.advanceTimeBy(200)
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screens/firelight/$name.png")
    }

    @Test fun borderBlackFill() = borderShot("border_black_fill", com.swordfish.lemuroid.app.flint.GameScreen.Border.BLACK, false)

    @Test fun borderBlackWhole() = borderShot("border_black_whole", com.swordfish.lemuroid.app.flint.GameScreen.Border.BLACK, true)

    @Test fun borderBezelFill() = borderShot("border_bezel_fill", com.swordfish.lemuroid.app.flint.GameScreen.Border.BEZEL, false)

    @Test fun borderBezelWhole() = borderShot("border_bezel_whole", com.swordfish.lemuroid.app.flint.GameScreen.Border.BEZEL, true)

    @Test fun borderBezelFillGbc() = borderShot("border_bezel_fill_gbc", com.swordfish.lemuroid.app.flint.GameScreen.Border.BEZEL, false, "gbc")

    @Test fun borderBezelFillGba() = borderShot("border_bezel_fill_gba", com.swordfish.lemuroid.app.flint.GameScreen.Border.BEZEL, false, "gba")

    // the same rectangle and border on other screens: 4:3, 1:1, a phone held upright
    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun borderBezelWhole43() = borderShot("border_bezel_whole_43", com.swordfish.lemuroid.app.flint.GameScreen.Border.BEZEL, true)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun borderBezelWhole11() = borderShot("border_bezel_whole_11", com.swordfish.lemuroid.app.flint.GameScreen.Border.BEZEL, true, "gbc")

    @Config(qualifiers = "w412dp-h915dp-port-mdpi")
    @Test fun borderBezelFillUpright() = borderShot("border_bezel_fill_upright", com.swordfish.lemuroid.app.flint.GameScreen.Border.BEZEL, false, upright = true)

    @Config(qualifiers = "w412dp-h915dp-port-mdpi")
    @Test fun borderBezelWholeUpright() = borderShot("border_bezel_whole_upright", com.swordfish.lemuroid.app.flint.GameScreen.Border.BEZEL, true, "gbc", upright = true)

    /** A system's page with the new Screen rows: Border and Screen size. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSystemPageScreen() =
        real("real_system_page_screen", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
            seedLibrary(snesShape = "4:3")
            com.swordfish.lemuroid.app.flint.GameScreen.setBorder(org.robolectric.RuntimeEnvironment.getApplication(), "SNES", com.swordfish.lemuroid.app.flint.GameScreen.Border.BEZEL)
            com.swordfish.lemuroid.app.flint.GameScreen.setWholePixels(org.robolectric.RuntimeEnvironment.getApplication(), "SNES", true)
        }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.SystemPage("SNES"))
        })

    /** A bright wide picture (sky and sand), for the banner's hardest case: words on light. */
    private fun brightScene(app: android.content.Context, w: Int, h: Int, kind: String): java.io.File {
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.shader = android.graphics.LinearGradient(0f, 0f, 0f, h.toFloat(), android.graphics.Color.rgb(170, 215, 255), android.graphics.Color.rgb(250, 235, 190), android.graphics.Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null
        paint.color = android.graphics.Color.rgb(255, 250, 220); c.drawCircle(w * 0.7f, h * 0.3f, h * 0.14f, paint)
        paint.color = android.graphics.Color.rgb(235, 200, 140); c.drawRect(0f, h * 0.7f, w.toFloat(), h.toFloat(), paint)
        val f = java.io.File(app.filesDir, "bright_${kind}.png")
        f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        return f
    }

    /** The game page held sideways over a game, after [setUp] (theme, art, saves) with the library seeded. */
    private fun gamePage(
        name: String,
        title: String = "Super Metroid",
        theme: Int = 0,
        setUp: (android.content.Context, com.swordfish.lemuroid.lib.library.db.entity.Game) -> Unit = { _, _ -> },
    ) = real(name, com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
        seedLibrary(theme = theme)
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        setUp(app, sampleGame(title))
    }, then = {
        it.open(com.swordfish.lemuroid.app.flint.Screen.GamePage(sampleId(title)))
    })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realGamePageLight() = gamePage("real_game_page_light", theme = com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_LIGHT)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realGamePageAmoled() = gamePage("real_game_page_amoled", theme = com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_AMOLED)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realGamePage43() = gamePage("real_game_page_43")

    /** A bright picture and a name on two lines, without a logo. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realGamePageBright() =
        gamePage("real_game_page_bright", "Donkey Kong Country 2") { app, g ->
            com.swordfish.lemuroid.app.flint.Meta.useArtFile(app, g, "hero", brightScene(app, 1280, 720, "hero").path)
            com.swordfish.lemuroid.app.flint.Meta.useArtFile(app, g, "wide", brightScene(app, 920, 430, "wide").path)
            com.swordfish.lemuroid.app.flint.Meta.clearArt(app, g, "logo", keepFile = false)
            // a name on two lines: the game renamed, as from its sheet
            val db = androidx.room.Room.databaseBuilder(app, com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase::class.java, com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase.DB_NAME)
                .allowMainThreadQueries().build()
            db.gameDao().update(listOf(g.copy(customName = "Donkey Kong Country 2: Diddy's Kong Quest")))
            db.close()
        }

    /** A game with an auto save: Continue and Start fresh, and the line when it was saved. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realGamePageAutoSave() =
        gamePage("real_game_page_autosave") { app, g ->
            // for each SNES core: which one plays the game comes from the core choice, which this shot doesn't fix
            val states = com.swordfish.lemuroid.lib.storage.DirectoriesManager(app).getStatesDirectory()
            com.swordfish.lemuroid.lib.library.GameSystem.findById(g.systemId).systemCoreConfigs.forEach { c ->
                val dir = java.io.File(states, c.coreID.coreName)
                dir.mkdirs()
                java.io.File(dir, g.fileName + ".state").writeBytes(ByteArray(64) { 1 })
            }
        }

    /** A game with its own shader: the extra line moves the name, and the fade with it. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realGamePageShader() =
        gamePage("real_game_page_shader") { app, g -> com.swordfish.lemuroid.app.flint.FlintPrefs.setGameShader(app, g.id, "crt") }

    /** A game without a wide picture: today's plain background. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realGamePageNoArt() = gamePage("real_game_page_no_art", "Mega Man X")

    /** Held upright: unchanged. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realGamePageUpright() = gamePage("real_game_page_upright")

    /** Hearth's answer with cover shapes, while Match Hearth is on (column coverShapes). */
    private fun hearthShapes(app: android.content.Context, shapes: String) {
        val row =
            listOf(
                "format=1", "mode=dark", "isDark=1", "accentName=Orange", "confirm=bottom",
                "bg=#FF140B08", "surface=#FF1F120C", "surface2=#FF2A1810", "text=#FFFFF3E6", "sub=#FFE8C9AE", "line=#24FFC496",
                "accent=#FFFFA24D", "onAccent=#FF2A1208", "btn=#FF2A1810", "coverShapes=$shapes",
            ).joinToString("\n")
        com.swordfish.lemuroid.app.flint.FlintPrefs.p(app).edit().putBoolean("flint_follow_hearth", true).putString("cauldron_hearth_theme", row).commit()
    }

    /** A step of the setup, as the boards "Setup, …": [step] 0 welcome, 1 games, 2 artwork, 3 done. */
    private fun setupShot(
        name: String,
        step: Int,
        hearth: Boolean = false,
    ) = real(name, com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        com.swordfish.lemuroid.app.flint.FlintPrefs.p(app).edit().putInt("flint_setup_step", step).commit()
        if (hearth) hearthShapes(app, "snes=2:3")
    }, then = { if (hearth) hearthFound() })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSetupWelcome() = setupShot("real_setup_welcome", 0)

    /** The first step with Hearth on the device: Use Hearth's button layout beside the button layout. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSetupWelcomeHearth() = setupShot("real_setup_welcome_hearth", 0, hearth = true)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSetupGames() = setupShot("real_setup_games", 1)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSetupArtwork() = setupShot("real_setup_artwork", 2)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSetupGamesHearth() = setupShot("real_setup_games_hearth", 1, hearth = true)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSetupDone() = setupShot("real_setup_done", 3)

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

    /** Settings, System, Licences, as the board "Licences". */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLicences() =
        real("real_licences", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Licences)
        })

    /** The licences with the focus on the back button: up from the first row. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLicencesBack() =
        real("real_licences_back", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Licences)
        }, keys = listOf(android.view.KeyEvent.KEYCODE_DPAD_UP))

    /** Cauldron's own screens drawn alone, with its theme (the splash, the crash screen, the layout editor). */
    private fun cauldronShot(
        name: String,
        settleMs: Long = 0,
        /** After the fresh settings: a theme, an accent. */
        prepare: () -> Unit = {},
        content: @Composable () -> Unit,
    ) {
        freshInstall()
        prepare()
        com.swordfish.lemuroid.app.flint.FlintPrefs.p(org.robolectric.RuntimeEnvironment.getApplication()).edit().putBoolean("flint_setup_done", true).commit()
        if (settleMs > 0) rule.mainClock.autoAdvance = false
        rule.setContent {
            com.swordfish.lemuroid.app.flint.ui.FlintTheme {
                com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.ProvideFire { content() }
            }
        }
        if (settleMs > 0) {
            rule.mainClock.advanceTimeBy(settleMs)
        } else {
            repeat(10) {
                Thread.sleep(50)
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200))
            }
            rule.waitForIdle()
        }
        rule.onRoot().captureRoboImage("build/screens/firelight/$name.png")
    }

    /** A game still open and Hearth starts another, as the board "Game still running" (a stand-in for the game behind). */
    private fun stillRunning(
        name: String,
        state: com.swordfish.lemuroid.app.flint.ui.StillRunning,
        settleMs: Long = 0,
    ) = cauldronShot(name, settleMs) {
        androidx.compose.foundation.layout.Box(
            androidx.compose.ui.Modifier.fillMaxSize().background(
                androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color(0xFF6FB8F0), androidx.compose.ui.graphics.Color(0xFF3E9A4A))),
            ),
        ) {
            com.swordfish.lemuroid.app.flint.ui.StillRunningScreen(state, "Super Mario World", {}, {})
        }
    }

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realStillRunningAsk() = stillRunning("real_still_running_ask", com.swordfish.lemuroid.app.flint.ui.StillRunning.Ask("Zelda"))

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realStillRunningSaving() = stillRunning("real_still_running_saving", com.swordfish.lemuroid.app.flint.ui.StillRunning.Saving("Zelda"), 600)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realStillRunningFailed() = stillRunning("real_still_running_failed", com.swordfish.lemuroid.app.flint.ui.StillRunning.Failed("Zelda"))

    /** The splash at its fullest (0.8 s in), as the board "Splash". */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSplash() = cauldronShot("real_splash", 800) { com.swordfish.lemuroid.app.flint.ui.LaunchSplash {} }

    /** The crash screen, as the board "Crash screen". */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realCrash() =
        cauldronShot("real_crash") {
            com.swordfish.lemuroid.app.shared.gamecrash.CrashScreen("Super Metroid", "Snes9x", "Game crashed: core error 3 (snes9x_libretro.so)", {}, {})
        }

    /** The on-screen layout editor over a game, as the board "On-screen layout editor" (SNES, the d-pad picked). */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLayoutEditor() =
        cauldronShot("real_layout_editor") {
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                val w = maxWidth.value
                val h = maxHeight.value
                // a game behind it: sky, grass, ground
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxWidth().weight(0.56f).background(Color(0xFF8AB8EA)))
                    Box(Modifier.fillMaxWidth().weight(0.14f).background(Color(0xFF3F8A3A)))
                    Box(Modifier.fillMaxWidth().weight(0.30f).background(Color(0xFFB0743A)))
                }
                val d = com.swordfish.lemuroid.app.flint.PadLayouts.defaults(com.swordfish.touchinput.radial.settings.TouchControllerID.SNES, false, w, h)
                com.swordfish.lemuroid.app.flint.ui.PadEditor(d, d, com.swordfish.lemuroid.app.flint.PadLayouts.Scope.SYSTEM, "SNES", w, h, { _, _ -> }, {})
            }
        }

    /** One press, one sound, as Hearth's: a window that opens is heard as A; Save closing it goes up; Cancel goes down; a key that opens one is heard. */
    @Test fun soundsOnePress() {
        val S = com.swordfish.lemuroid.app.flint.Sounds
        val got = mutableListOf<com.swordfish.lemuroid.app.flint.ui.firelight.FireSound>()
        S.heard = { got += it }
        try {
            S.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select) { S.opened() }
            S.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select) { S.closed() }
            S.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back) { S.closed() }
            S.tap(null) { S.opened() }
            S.tap(null) { }
            S.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select) { S.play(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Launch) }
            S.tap(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select) { S.closed(); S.opened() }
            org.junit.Assert.assertEquals(listOf(com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select, com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select, com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Back, com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select, com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Launch, com.swordfish.lemuroid.app.flint.ui.firelight.FireSound.Select), got)
        } finally {
            S.heard = null
        }
    }

    /** The editor with the button window open (X) on button A, the focus on Size, as the board "Layout editor". */
    private fun editorWindow(
        name: String,
        press: Boolean = true,
    ) {
        // the hints and the window's focus as with a controller (the override is the screen's "controller" mode)
        com.swordfish.lemuroid.app.flint.ui.ScaleOverride.controller = 1
        try {
            editorWindowShot(name, press)
        } finally {
            com.swordfish.lemuroid.app.flint.ui.ScaleOverride.controller = null
        }
    }

    private fun editorWindowShot(
        name: String,
        press: Boolean,
    ) =
        cauldronShot(name, 700) {
            run {
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                    val w = maxWidth.value
                    val h = maxHeight.value
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxWidth().weight(0.56f).background(Color(0xFF8AB8EA)))
                        Box(Modifier.fillMaxWidth().weight(0.14f).background(Color(0xFF3F8A3A)))
                        Box(Modifier.fillMaxWidth().weight(0.30f).background(Color(0xFFB0743A)))
                    }
                    val d = com.swordfish.lemuroid.app.flint.PadLayouts.defaults(com.swordfish.touchinput.radial.settings.TouchControllerID.SNES, h > w, w, h)
                    // button A first, so it is the one picked
                    val start = d.sortedBy { it.label != "A" }
                    com.swordfish.lemuroid.app.flint.ui.PadEditor(start, d, com.swordfish.lemuroid.app.flint.PadLayouts.Scope.SYSTEM, "SNES", w, h, { _, _ -> }, {})
                    androidx.compose.runtime.LaunchedEffect(Unit) {
                        kotlinx.coroutines.delay(50)
                        if (press) com.swordfish.lemuroid.app.flint.ui.PadEditorKeys.handler?.invoke(android.view.KeyEvent.KEYCODE_BUTTON_X)
                    }
                }
            }
        }

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLayoutEditorWindow() = editorWindow("real_layout_editor_window")

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realLayoutEditorWindowUpright() = editorWindow("real_layout_editor_window_upright")

    /** The editor with a controller on a phone-shaped screen: the bar's hints wrap to a second row, never cut off. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w854dp-h480dp-land-mdpi")
    @Test fun realLayoutEditorController() = editorWindow("real_layout_editor_controller", press = false)

    /** The on-screen controls' parts in the three styles over sky and ground, as the board "every part in each style". */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realPadStyles() = padStyles("real_pad_styles")

    private fun padStyles(
        name: String,
        prepare: () -> Unit = {},
    ) =
        cauldronShot(name, prepare = prepare) {
            val f = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.LocalFire.current
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().weight(0.45f).background(Color(0xFF4D86BF)))
                Box(Modifier.fillMaxWidth().weight(0.55f).background(Color(0xFF6A3F1D)))
            }
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadStyle.values().forEach { st ->
                    val look = com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.cauldronPadLook(st, f)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadCross(look, androidx.compose.ui.geometry.Offset.Zero, 110.dp)
                            com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadCross(look, androidx.compose.ui.geometry.Offset(1f, 0f), 110.dp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf("X", "Y", "A", "B").forEach { l ->
                                com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadKey(look, round = true, pressed = l == "A", width = 52.dp, height = 52.dp, label = l)
                            }
                            com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadKey(look, round = true, pressed = false, width = 52.dp, height = 52.dp, icon = androidx.compose.ui.res.painterResource(com.swordfish.touchinput.controller.R.drawable.psx_circle))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf("L1", "R1", "OPT 1").forEach { l ->
                                com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadKey(look, round = false, pressed = l == "R1", width = 90.dp, height = 42.dp, label = l)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadKey(look, round = false, pressed = false, width = 96.dp, height = 40.dp, label = "Select")
                            com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadKey(look, round = false, pressed = false, width = 96.dp, height = 40.dp, label = "Coin", icon = androidx.compose.ui.res.painterResource(com.swordfish.touchinput.controller.R.drawable.button_coin))
                            com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadKey(look, round = true, pressed = true, width = 46.dp, height = 46.dp, icon = androidx.compose.ui.res.painterResource(com.swordfish.touchinput.controller.R.drawable.button_menu))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                                com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadStickBase(look)
                                com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadKey(look, round = true, pressed = false, width = 48.dp, height = 48.dp)
                            }
                            Box(Modifier.size(110.dp)) {
                                com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.CauldronPadCButtons(look, f, androidx.compose.ui.geometry.Offset(1f, 0f))
                            }
                        }
                    }
                }
            }
        }

    /** As if Hearth had just answered (no Hearth in the tests): its saved answer counts, and the screens read the shapes again. */
    private fun hearthFound() {
        val f = com.swordfish.lemuroid.app.flint.HearthTheme::class.java.getDeclaredField("answer\$delegate").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        (f.get(com.swordfish.lemuroid.app.flint.HearthTheme) as androidx.compose.runtime.MutableState<Any>).value = com.swordfish.lemuroid.app.flint.HearthTheme.Answer.FOUND
        com.swordfish.lemuroid.app.flint.ui.SettingsVersion.value++
    }

    /** The SNES tab while Hearth sets SNES to 4:3: Cauldron's own shape (2:3) stays saved. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLibraryHearthShapes() =
        real("real_library_hearth_shapes", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
            seedLibrary()
            hearthShapes(org.robolectric.RuntimeEnvironment.getApplication(), "snes=4:3,nes=2:3,favorites=2:3")
        }, then = { hearthFound() })

    /** SNES's page while Hearth sets its shape: "Set in Hearth". */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSystemPageHearth() =
        real("real_system_page_hearth", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
            seedLibrary()
            hearthShapes(org.robolectric.RuntimeEnvironment.getApplication(), "snes=4:3,favorites=2:3")
        }, then = {
            hearthFound()
            it.open(com.swordfish.lemuroid.app.flint.Screen.SystemPage("SNES"))
        })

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

    /** The setup's first step with Hearth's button layout in use, and no letter from Hearth: Cauldron asks for it itself. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSetupLetter() =
        real("real_setup_letter", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
            val app = org.robolectric.RuntimeEnvironment.getApplication()
            com.swordfish.lemuroid.app.flint.FlintPrefs.p(app).edit().putInt("flint_setup_step", 0).putBoolean("flint_hearth_buttons", true).commit()
            hearthShapes(app, "snes=2:3")
        }, then = { hearthFound() })

    /** Search settings before anything is typed: its line in the middle of the room for the results. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsSearchEmpty() =
        real("real_settings_search_empty", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SEARCH))
        })

    /** The same held upright with a controller: the keys above. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realSettingsSearchEmptyUpright() =
        real("real_settings_search_empty_upright", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SEARCH))
        })

    /** The page of a system with a single core: no "X Change core", X has nothing to choose. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSystemPageOneCore() =
        real("real_system_page_one_core", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.SystemPage("N64"))
        })

    /** Settings, Cores and BIOS with a controller, [down] presses of the D-pad below Update cores. */
    private fun coresPage(
        name: String,
        down: Int,
    ) = real(name, com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
        controllerInUse(true)
        it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.CORES))
    }, keys = List(down) { android.view.KeyEvent.KEYCODE_DPAD_DOWN })

    /** On Update cores: no X in the bar. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realCoresUpdateRow() = coresPage("real_cores_update_row", 0)

    /** On a system with several cores: X Change core. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realCoresSystemRow() = coresPage("real_cores_system_row", 1)

    /** SNES's own page, on a BIOS file or its last row: what is only read has no A Select. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSystemPageBios() =
        real("real_system_page_bios", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            it.open(com.swordfish.lemuroid.app.flint.Screen.SystemPage("PSX"))
        }, keys = List(4) { android.view.KeyEvent.KEYCODE_DPAD_DOWN })

    /** The cores to choose from, the focus on the one with New and Fastest beside it. */
    private fun corePick(
        name: String,
        theme: Int,
    ) = real(name, com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(theme = theme) }, then = {
        it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Pick(
            "Core for Super Nintendo", listOf("Snes9x", "bsnes", "Snes9x 2010"), 2,
            subs = listOf("The usual core.", "The most accurate SNES core.", "The lightest SNES core. Some games look or sound a little less accurate."),
            tags = listOf(emptyList(), listOf("New"), listOf("Fastest", "New")),
        ) {}
    })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realCorePick() = corePick("real_core_pick", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_DARK)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realCorePickLight() = corePick("real_core_pick_light", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_LIGHT)

    /** Another controller chosen in the pause menu: Restart now has the focus. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realIngameRestartNow() =
        real("real_ingame_restart_now", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary() }, intent = { pauseIntent() }, onActivity = { a ->
            val nav = a.javaClass.getDeclaredField("flintNav").apply { isAccessible = true }.get(a) as com.swordfish.lemuroid.app.flint.ui.GameMenuNav
            nav.tab = 1
            nav.page = "settings"
            nav.pick = com.swordfish.lemuroid.app.flint.ui.restartQuestion(a, "Spyro 2", 0, "DualShock", true) {}
        })

    /** The same without save states: what it costs, and the focus on Later. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realIngameRestartNowNoStates() =
        real("real_ingame_restart_now_no_states", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary() }, intent = { pauseIntent() }, onActivity = { a ->
            val nav = a.javaClass.getDeclaredField("flintNav").apply { isAccessible = true }.get(a) as com.swordfish.lemuroid.app.flint.ui.GameMenuNav
            nav.tab = 1
            nav.page = "settings"
            nav.pick = com.swordfish.lemuroid.app.flint.ui.restartQuestion(a, "Spyro 2", 0, "DualShock", false) {}
        })

    /** Only a game that asks for it starts again, never one that simply ended or crashed. */
    @Test fun startsAgainOnlyWhenAsked() {
        val B = com.swordfish.lemuroid.app.shared.game.BaseGameActivity
        val g = com.swordfish.lemuroid.lib.library.db.entity.Game(
            id = 7, fileName = "a.rom", fileUri = "file:///a.rom", title = "A", systemId = "psx", developer = null, coverFrontUrl = null, lastIndexedAt = 0L,
        )
        fun data(again: Boolean) = android.content.Intent().putExtra(B.PLAY_GAME_RESULT_GAME, g).putExtra(B.PLAY_GAME_RESULT_START_AGAIN, again)
        val ok = android.app.Activity.RESULT_OK
        org.junit.Assert.assertEquals(7, B.gameToStartAgain(ok, data(true))?.id)
        org.junit.Assert.assertNull(B.gameToStartAgain(ok, data(false)))
        org.junit.Assert.assertNull(B.gameToStartAgain(B.RESULT_ERROR, data(true)))
        org.junit.Assert.assertNull(B.gameToStartAgain(ok, null))
    }

    // ---- Flare, the accent with grey surfaces, on Dark, Light and AMOLED

    /** Flare chosen in the theme [theme] (FlintPrefs.THEME_…): the last of the accents. */
    private fun flare(theme: Int) {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        com.swordfish.lemuroid.app.flint.FlintPrefs.p(app).edit().putInt("flint_theme", theme).commit()
        com.swordfish.lemuroid.app.flint.FlintPrefs.setAccent(app, com.swordfish.lemuroid.app.flint.ui.accentNames.indexOf("Flare"))
    }

    private fun flareScreen(
        name: String,
        theme: Int,
        showcase: Boolean = false,
        then: ((com.swordfish.lemuroid.app.flint.FlintState) -> Unit)? = null,
        keys: List<Int> = emptyList(),
    ) = real(name, com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(showcase = showcase); flare(theme) }, then = then, keys = keys)

    /** The page with the accents, scrolled to them: two full rows of six. */
    private fun flareLook(
        name: String,
        theme: Int,
    ) = flareScreen(name, theme, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.LOOK)) }, keys = List(5) { android.view.KeyEvent.KEYCODE_DPAD_DOWN })

    private fun flarePause(
        name: String,
        theme: Int,
    ) = real(name, com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary(); flare(theme) }, intent = { pauseIntent() })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareLibraryDark() = flareScreen("real_flare_library_dark", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_DARK)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareShowcaseDark() = flareScreen("real_flare_showcase_dark", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_DARK, showcase = true)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareLookDark() = flareLook("real_flare_look_dark", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_DARK)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareStartMenuDark() = flareScreen("real_flare_start_menu_dark", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_DARK, then = { it.dialog = com.swordfish.lemuroid.app.flint.Dlg.StartMenu })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlarePauseDark() = flarePause("real_flare_pause_dark", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_DARK)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlarePadStylesDark() = padStyles("real_flare_pad_styles_dark") { flare(com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_DARK) }

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareLibraryLight() = flareScreen("real_flare_library_light", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_LIGHT)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareShowcaseLight() = flareScreen("real_flare_showcase_light", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_LIGHT, showcase = true)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareLookLight() = flareLook("real_flare_look_light", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_LIGHT)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareStartMenuLight() = flareScreen("real_flare_start_menu_light", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_LIGHT, then = { it.dialog = com.swordfish.lemuroid.app.flint.Dlg.StartMenu })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlarePauseLight() = flarePause("real_flare_pause_light", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_LIGHT)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlarePadStylesLight() = padStyles("real_flare_pad_styles_light") { flare(com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_LIGHT) }

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareLibraryAmoled() = flareScreen("real_flare_library_amoled", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_AMOLED)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareShowcaseAmoled() = flareScreen("real_flare_showcase_amoled", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_AMOLED, showcase = true)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareLookAmoled() = flareLook("real_flare_look_amoled", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_AMOLED)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareStartMenuAmoled() = flareScreen("real_flare_start_menu_amoled", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_AMOLED, then = { it.dialog = com.swordfish.lemuroid.app.flint.Dlg.StartMenu })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlarePauseAmoled() = flarePause("real_flare_pause_amoled", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_AMOLED)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlarePadStylesAmoled() = padStyles("real_flare_pad_styles_amoled") { flare(com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_AMOLED) }

    // ---- kit 31 ----

    /** Presses a button of the kit by its name, as a screen reader does: no pixels to find. */
    private fun press(
        a: android.app.Activity,
        name: String,
    ) {
        fun roots(v: android.view.View): List<androidx.compose.ui.node.RootForTest> =
            (if (v is androidx.compose.ui.node.RootForTest) listOf(v) else emptyList()) +
                (if (v is android.view.ViewGroup) (0 until v.childCount).flatMap { roots(v.getChildAt(it)) } else emptyList())
        val click =
            // merged: a button of Cauldron's own is found by the word in it, one of the kit by its name
            roots(a.window.decorView).flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = true) }
                .first { n ->
                    n.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick)?.let { c ->
                        c.label == name || n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().any { it.text == name }
                    } == true
                }.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick)!!
        click.action!!.invoke()
    }

    /** Two used save slots of Super Metroid, saved at a fixed time. */
    private fun seedSlots(count: Int = 2) {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val core = com.swordfish.lemuroid.lib.library.GameSystem.findById("snes").systemCoreConfigs.first().coreID.coreName
        val dir = java.io.File(com.swordfish.lemuroid.lib.storage.DirectoriesManager(app).getStatesDirectory(), core).apply { mkdirs() }
        (1..count).forEach { i ->
            java.io.File(dir, "Super Metroid.rom.slot$i").apply {
                writeBytes(byteArrayOf(1))
                setLastModified(1_766_000_000_000L + i * 3_600_000L)
            }
        }
    }

    /** Look and sound: the four themes as rows, the accent, Animations as a switch. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsLook() =
        real("real_settings_look", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.LOOK)) })

    /** The Hearth page with what Cauldron takes over from Hearth. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsHearth() =
        real("real_settings_hearth", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.HEARTH)) })

    /** Controls: Controller first, Button layout with its two choices. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsControls() =
        real("real_settings_controls", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.CONTROLS)) })

    /** System with a new version: the row with its ember. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realUpdateRow() =
        real("real_update_row", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SYSTEM))
            it.update = com.swordfish.lemuroid.app.flint.Updates.Release(
                "9.0.0", "", null, "", false,
                "It installs over earlier versions. Make a backup first.\n\n- **Covers load faster** in every view\n- Hearth\u2019s sounds in Cauldron\n- A long point that does not fit on one line of the dialog and is cut at its end, whatever else it still has to say\n- A fourth point\n",
            )
        })

    /** System after a look on GitHub without news: "Up to date" at the right of the one row. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realUpdateNone() =
        real("real_update_none", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SYSTEM))
            it.updateAnswer = com.swordfish.lemuroid.app.flint.ui.firelight.FireUpdateAnswer.UpToDate
        })

    /** The dialog of a new version: a warning, three points of the release, the focus on Update. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realUpdateDialog() =
        real("real_update_dialog", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            val r = com.swordfish.lemuroid.app.flint.Updates.Release(
                "9.0.0", "", null, "", false,
                "It installs over earlier versions. Make a backup first.\n\n- **Covers load faster** in every view\n- Hearth\u2019s sounds in Cauldron\n- A long point that does not fit on one line of the dialog and is cut at its end, whatever else it still has to say\n- A fourth point\n",
            )
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SYSTEM))
            it.update = r
            it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Update(r)
        })

    /** "Follow system" while Android is light. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "+notnight")
    @Test fun realFollowSystem() =
        real("real_follow_system", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(theme = com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_SYSTEM) }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.LOOK)) })

    /** A phone held upright without a controller: Settings with a round search button, no hints. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realSettingsFinger() =
        real("real_settings_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings()) })

    /** The same for a page of the pause menu: a round back button, no hints and no L1 or R1. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realIngamePictureFinger() = ingame("real_ingame_picture_finger", 0)

    /** Used save slots by touch have a round button. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realPauseSlotsFinger() =
        real("real_pause_slots_finger", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots() }, intent = { pauseIntent() })

    /** Its small menu. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realPauseSlotMenu() =
        real("real_pause_slot_menu", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots() }, intent = { pauseIntent() }, onActivity = { press(it, "More for Slot 1") })

    /** The tour by touch: Skip tour between Back and Next. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realTour2Finger() =
        real("real_tour_2_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.tour = 1 })

    /** The tour's last card by touch, with games: Start playing ends it, so there is no Skip tour. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realTour5Finger() =
        real("real_tour_5_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.tour = 4 })

    /** The last card by touch without any game: both buttons start something, so Skip tour has a row of its own. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realTour5DemoFinger() =
        real("real_tour_5_demo_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
            com.swordfish.lemuroid.app.flint.FlintPrefs.p(org.robolectric.RuntimeEnvironment.getApplication()).edit()
                .putBoolean("flint_setup_done", true).putBoolean("cauldron_tour_done", true).putBoolean("flint_animations", false).commit()
        }, then = { it.tour = 4 })

    // ---- kit 32 ----

    /** Artwork and details, as in Hearth. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsArtwork() =
        real("real_settings_artwork", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.ARTWORK)) })

    /** The same page on a phone: the whole order at once. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realSettingsArtworkFinger() =
        real("real_settings_artwork_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.ARTWORK)) })

    /** Controls on a phone: the letter on the button, and the touch controls. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realSettingsControlsFinger() =
        real("real_settings_controls_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.CONTROLS)) })

    /** System on a phone: the lines of the update switches, the pictures log under Help. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realSettingsSystemFinger() =
        real("real_settings_system_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SYSTEM)) })

    /** The artwork window opens on what the game has. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realArtworkInUse() =
        real("real_artwork_in_use", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Covers(sampleGame("Super Metroid")) })

    /** The same on a phone, two by two. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realArtworkInUseFinger() =
        real("real_artwork_in_use_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Covers(sampleGame("Super Metroid")) })

    /** Get again for one game with pictures of the player's own: the choice says so first. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realGetAgain() =
        real("real_get_again", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.askAgain("Super Metroid", mine = true) {} })

    /** Replace artwork and details, the first step. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realReplace() =
        real("real_replace", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Replace() })

    /** The second step. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realReplacePlatforms() =
        real("real_replace_platforms", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.dialog = com.swordfish.lemuroid.app.flint.Dlg.ReplacePlatforms(2, false) })

    /** What changed with more points than fit: they scroll. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realWhatChanged() =
        real("real_what_changed", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SYSTEM)); com.swordfish.lemuroid.app.flint.Updates.notesForPictures = (1..9).joinToString("\n") { n -> "- **Point $n:** something is new in this version, and it is told in one or two sentences so everybody knows what to expect." }; it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Changes })

    /** After the press: which letter is on that button. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLetterQuestion() =
        real("real_letter_question", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.askConfirmButton {}; com.swordfish.lemuroid.app.flint.ConfirmLearn.onKey!!.invoke(android.view.KeyEvent.KEYCODE_BUTTON_B) })

    /** The button that confirms says B: every hint shows the printed letters. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLettersSwapped() =
        real("real_letters_swapped", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(); com.swordfish.lemuroid.app.flint.FlintPrefs.p(org.robolectric.RuntimeEnvironment.getApplication()).edit().putString("cauldron_letters_swapped", "yes").commit() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.CONTROLS)) })

    /** Used slots with their short date. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realPauseSlots() =
        real("real_pause_slots", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots() }, intent = { pauseIntent() })

    /** Restart asks first; the first empty slot is offered. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realPauseRestart() =
        real("real_pause_restart", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots() }, intent = { pauseIntent() }, onActivity = { press(it, "Restart") })

    /** All four slots used: the oldest one goes, and the question says so. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realPauseRestartFull() =
        real("real_pause_restart_full", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots(4) }, intent = { pauseIntent() }, onActivity = { press(it, "Restart") })

    /** Saving over a slot and taking it back: the old save, its picture and its date are there again. */
    @Test fun aSaveCanBeTakenBack() =
        kotlinx.coroutines.runBlocking {
            val app = org.robolectric.RuntimeEnvironment.getApplication()
            val dirs = com.swordfish.lemuroid.lib.storage.DirectoriesManager(app)
            val m = com.swordfish.lemuroid.lib.saves.StatesManager(dirs)
            val core = com.swordfish.lemuroid.lib.library.GameSystem.findById("snes").systemCoreConfigs.first().coreID
            val g = com.swordfish.lemuroid.lib.library.db.entity.Game(id = 1, fileName = "undo.rom", fileUri = "file:///undo.rom", title = "Undo", systemId = "snes", developer = null, coverFrontUrl = null, lastIndexedAt = 0L)
            fun save(n: Int) = com.swordfish.lemuroid.lib.saves.SaveState(ByteArray(64) { n.toByte() }, com.swordfish.lemuroid.lib.saves.SaveState.Metadata(0, 1))
            assertNull("an empty slot has nothing to bring back", m.keepSlot(g, core, 2))
            assertTrue(m.setSlotSave(g, save(1), core, 2))
            val picture = java.io.File(java.io.File(dirs.getStatesPreviewDirectory(), core.coreName).apply { mkdirs() }, "undo.rom.slot3.jpg").apply { writeText("old") }
            java.io.File(java.io.File(dirs.getStatesDirectory(), core.coreName), "undo.rom.slot3").setLastModified(1_700_000_000_000L)
            val kept = m.keepSlot(g, core, 2)!!
            assertTrue(m.setSlotSave(g, save(2), core, 2))
            picture.writeText("new")
            assertEquals(2, m.getSlotSave(g, core, 2)!!.state[0].toInt())
            assertTrue(m.putBack(kept))
            assertEquals(1, m.getSlotSave(g, core, 2)!!.state[0].toInt())
            assertEquals("old", picture.readText())
            assertEquals(1_700_000_000_000L, m.getSavedSlotsInfo(g, core)[2].date)
        }

    /** The printed letters: nothing changes before an answer; then the print stays right when the layout changes; Hearth's letter counts over it. */
    @Test fun printedLetters() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        freshInstall()
        val l = com.swordfish.lemuroid.app.flint.ButtonLetters
        val p = com.swordfish.lemuroid.app.flint.FlintPrefs
        fun all() = listOf("A", "B", "X", "Y").joinToString("") { l.shown(app, it) }
        assertNull(l.of(app))
        assertEquals("ABXY", all())
        p.setNintendoLayout(app, true)
        assertEquals("as before kit 32: the hints name what a button does", "ABXY", all())
        // the button Android calls B confirms, and it says A: the print is the other way round
        l.answer(app, "A")
        assertEquals("ABXY", all())
        assertEquals("A confirms", com.swordfish.lemuroid.app.flint.ui.buttonLayout(app))
        p.setNintendoLayout(app, false)
        assertEquals("BAYX", all())
        assertEquals("B confirms", com.swordfish.lemuroid.app.flint.ui.buttonLayout(app))
        // Hearth: the button Android calls A confirms, and it says A
        val colors = com.swordfish.lemuroid.app.flint.HearthRow.COLORS.associateWith { "#FF101010" }
        fun hearth(letter: String?) = com.swordfish.lemuroid.app.flint.HearthRow.of(colors + mapOf("format" to "1", "isDark" to "1", "confirm" to "bottom", "confirmLetter" to letter))!!
        assertEquals("A", hearth("A").confirmLetter)
        assertNull(hearth("").confirmLetter)
        assertNull(hearth(null).confirmLetter)
        p.p(app).edit().putBoolean("flint_hearth_buttons", true).putString("cauldron_hearth_theme", hearth("A").text()).commit()
        com.swordfish.lemuroid.app.flint.HearthTheme::class.java.getDeclaredField("loaded").apply { isAccessible = true }.setBoolean(null, false)
        assertEquals("A", l.hearth(app))
        assertEquals("ABXY", all())
        freshInstall()
    }

    /** Only games that come after the update are new; a game that was away and comes back is not. */
    @Test fun onlyNewGamesAreSearchedFor() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val n = com.swordfish.lemuroid.app.flint.NewGames
        fun g(name: String) = com.swordfish.lemuroid.lib.library.db.entity.Game(id = 0, fileName = name, fileUri = "file:///$name", title = name, systemId = "snes", developer = null, coverFrontUrl = null, lastIndexedAt = 0L)
        java.io.File(app.filesDir, "cauldron_known_games.txt").delete()
        n.start(app, listOf(g("a"), g("b")), setupDone = true)
        assertEquals(emptyList<String>(), n.of(app, listOf(g("a"), g("b"))).map { it.title })
        assertEquals(listOf("c"), n.of(app, listOf(g("a"), g("c"))).map { it.title })
        n.add(app, listOf(g("c")))
        n.start(app, listOf(g("d")), setupDone = true)
        assertEquals("the start notes nothing twice", listOf("d"), n.of(app, listOf(g("a"), g("b"), g("c"), g("d"))).map { it.title })
        java.io.File(app.filesDir, "cauldron_known_games.txt").delete()
        n.start(app, listOf(g("a")), setupDone = false)
        assertEquals("in a first setup every game is new", 1, n.of(app, listOf(g("a"))).size)
    }

    /** The one switch of before sets both new ones, and each goes its own way afterwards. */
    @Test fun oneSwitchBecomesTwo() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val p = com.swordfish.lemuroid.app.flint.FlintPrefs
        p.p(app).edit().remove("flint_auto_details").putBoolean("flint_auto_scrape", false).commit()
        assertFalse(p.autoDetails(app))
        p.setAutoScrape(app, true)
        assertFalse("the details stay as they were", p.autoDetails(app))
        p.p(app).edit().remove("flint_auto_details").remove("flint_auto_scrape").commit()
        assertTrue(p.autoDetails(app) && p.autoScrape(app))
    }

    // ---- kit 33 ----

    /** Twelve covers to choose from, without the internet. */
    private fun coverList() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        com.swordfish.lemuroid.app.flint.Meta.coversForPictures =
            (1..12).map { n -> android.net.Uri.fromFile(sampleCover(app, "Cover $n", n)).toString().let { com.swordfish.lemuroid.app.flint.CoverCandidate(it, it, "SteamGridDB") } }
    }

    /** R1 in the artwork window: the covers, the focus on the one in use, the keys at both ends of the tabs. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realArtworkCovers() =
        real("real_artwork_covers", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(); coverList() }, then = { it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Covers(sampleGame("Super Metroid")) }, keys = listOf(android.view.KeyEvent.KEYCODE_BUTTON_R1))

    /** The same on a phone: the tabs and the list end softly where more follows. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realArtworkCoversFinger() =
        real("real_artwork_covers_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(); coverList() }, then = { it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Covers(sampleGame("Super Metroid")) }, keys = listOf(android.view.KeyEvent.KEYCODE_BUTTON_R1))

    /** L1 from the first tab goes round to the last one. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realArtworkRound() =
        real("real_artwork_round", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Covers(sampleGame("Super Metroid")) }, keys = listOf(android.view.KeyEvent.KEYCODE_BUTTON_L1))

    /** Started by Hearth: the way back shows Hearth's logo. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realPauseFromHearth() =
        real("real_pause_from_hearth", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary(); com.swordfish.lemuroid.app.flint.FlintPrefs.setFromHearth(org.robolectric.RuntimeEnvironment.getApplication(), true) }, intent = { pauseIntent() })

    /** "By the letters": as before until somebody has said which letter is printed, then by the print. The other two never ask. */
    @Test fun gameButtonsByTheLetters() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        freshInstall()
        val b = com.swordfish.lemuroid.app.flint.GameButtons
        val l = com.swordfish.lemuroid.app.flint.ButtonLetters
        val a = android.view.KeyEvent.KEYCODE_BUTTON_A
        val bb = android.view.KeyEvent.KEYCODE_BUTTON_B
        val x = android.view.KeyEvent.KEYCODE_BUTTON_X
        val y = android.view.KeyEvent.KEYCODE_BUTTON_Y
        fun all() = listOf(a, bb, x, y).map { b.physicalFor(app, it) }
        b.setLayout(app, com.swordfish.lemuroid.app.flint.GameButtons.Layout.LETTERS)
        assertEquals("nobody has answered", listOf(a, bb, x, y), all())
        l.answer(app, "A")
        assertEquals("printed as Android reports it", listOf(a, bb, x, y), all())
        l.answer(app, "B")
        assertEquals("the button that says A is the one Android calls B", listOf(bb, a, y, x), all())
        val letters = all()
        b.setLayout(app, com.swordfish.lemuroid.app.flint.GameButtons.Layout.POSITION)
        assertEquals(listOf(bb, a, y, x), all())
        b.setLayout(app, com.swordfish.lemuroid.app.flint.GameButtons.Layout.MENU)
        assertEquals("the menu layout as it was", listOf(a, bb, x, y), all())
        // Hearth's letter counts over the own answer
        val colors = com.swordfish.lemuroid.app.flint.HearthRow.COLORS.associateWith { "#FF101010" }
        val row = com.swordfish.lemuroid.app.flint.HearthRow.of(colors + mapOf("format" to "1", "isDark" to "1", "confirm" to "bottom", "confirmLetter" to "A"))!!
        com.swordfish.lemuroid.app.flint.FlintPrefs.p(app).edit().putBoolean("flint_hearth_buttons", true).putString("cauldron_hearth_theme", row.text()).commit()
        com.swordfish.lemuroid.app.flint.HearthTheme::class.java.getDeclaredField("loaded").apply { isAccessible = true }.setBoolean(null, false)
        b.setLayout(app, com.swordfish.lemuroid.app.flint.GameButtons.Layout.LETTERS)
        assertEquals(listOf(a, bb, x, y), all())
        assertFalse(letters == all())
        freshInstall()
    }
}
