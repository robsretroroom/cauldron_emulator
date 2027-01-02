package app.hearth.cauldron

import android.app.Activity
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.ui.ScaleSpec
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
 *
 * This is what the picture tests share. Their classes run at the same time, four at once (tools/firelight-parts.py has the list):
 * [ActionsTest], [LibraryShotsTest], [SettingsShotsTest], [GameShotsTest], [MenusTest], [SetupShotsTest], [SetupStepsTest], [WaysTest], [WindowsTest] and [WindowsUseTest]. A new
 * picture goes into the one it belongs to; keep them about equally long. Every class has a process of its own, so nothing one leaves reaches another.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = android.app.Application::class)
abstract class FirelightShots {
    /** Keeps every test as quick as the first (the kit's own file). */
    @get:Rule(order = -1) val quickClock = QuickClock()

    /** No waiting for the clock of the tests before (the kit's own file). */
    @get:Rule(order = -1) val freshFrames = FreshFrames()

    @get:Rule(order = 0)
    val register =
        object : org.junit.rules.TestWatcher() {
            // what a menu lies on doesn't depend on when it is looked at: solid, unless a test gives it a screen
            override fun finished(description: org.junit.runner.Description) {
                FireStill.test = null
            }

            override fun starting(description: org.junit.runner.Description) {
                FireStill.test = FireTestStill(null)
                val app = org.robolectric.RuntimeEnvironment.getApplication()
                org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(
                    android.content.ComponentName(app, androidx.activity.ComponentActivity::class.java),
                )
            }
        }

    @get:Rule(order = 1)
    val rule = createComposeRule()

    protected val covers = listOf(0xFF4B2A5A, 0xFF2E4A3A, 0xFF6A3A26, 0xFF2C3E5E, 0xFF5E2A3C, 0xFF4A4A26, 0xFF2A5056, 0xFF5A3A6A).map { Color(it) }

    protected fun board(name: String, art: (@Composable () -> Unit)? = null, content: @Composable (FirePal) -> Unit) {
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
    protected fun GameStill() {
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
    protected fun PageArt() {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Color(0xFF1E1030))
            drawCircle(Color(0xFF3E2452), 210f, androidx.compose.ui.geometry.Offset(1010f, 190f))
            drawCircle(Color(0xFF683466), 150f, androidx.compose.ui.geometry.Offset(1010f, 190f))
        }
    }

    /** The canvas's stand-in game logo: wide. */
    @Composable
    protected fun WideLogo() {
        BasicText("SUPER METROID", softWrap = false, maxLines = 1, style = TextStyle(color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic))
    }

    protected val tabs = listOf("All", "Favorites", "Recent", "|", "SNES", "GBA", "PS1", "N64", "MD").map { if (it == "|") FireTab("", true) else FireTab(it) }

    @Composable
    protected fun Library(pal: FirePal) {
        val titles = listOf("Chrono Trigger", "Donkey Kong Country 2", "EarthBound", "F-Zero", "Final Fantasy VI", "Kirby Super Star", "Mega Man X", "Secret of Mana", "Star Fox", "Super Mario Kart", "Super Mario World", "Super Metroid", "Yoshi’s Island", "A Link to the Past")
        FireCauldronLibrary(
            pal, tabs, 4, "Super Metroid", "Played 2 h ago · 14 h · slot 2 saved",
            listOf(CauldronRecent("GBA", "Minish Cap", "yesterday"), CauldronRecent("PS1", "Spyro 2", "3 days ago")), titles, 0,
            contCover = { Box(Modifier.fillMaxSize().background(covers[0])) },
            coverArt = { i -> Box(Modifier.fillMaxSize().background(covers[i % 8])) },
        )
    }

    protected val slots = listOf(CauldronSlot(1, true, "Maridia · 2 h ago"), CauldronSlot(2, true, "Norfair · today"), CauldronSlot(3, true, "Crateria · 3 d"), CauldronSlot(4, false, "Empty"))

    protected val quick = listOf(
        CauldronQuick(FireIcons.fastForward, "Fast forward", "On", true), CauldronQuick(FireIcons.mute, "Mute", "Off"),
        CauldronQuick(FireIcons.touch, "On-screen controls", "Auto", true), CauldronQuick(FireIcons.display, "Picture", "Shader: CRT soft"),
        CauldronQuick(FireIcons.pad, "Controls", "Controller 1"), CauldronQuick(FireIcons.chip, "Core options", "Snes9x"),
        CauldronQuick(FireIcons.bolt, "Frame rate", "Hidden"), CauldronQuick(FireIcons.volume, "Volume", "80%"),
    )

    @Composable
    protected fun Page(pal: FirePal, withCover: Boolean, logo: Boolean) {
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

    /**
     * The real app, started as on a device with no data of its own yet, and drawn as it is. As screens move to Firelight,
     * these pictures show the real thing next to the boards. A screen that needs saved data or a device feature may draw
     * its first-run or empty state, or fail here: the picture step never stops the build.
     */
    protected fun real(
        /** The picture's name; empty for a test that only looks where things are. */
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
        /** Done one after the other after everything else: pressing a button by its name, looking where the focus is. */
        after: List<(android.app.Activity) -> Unit> = emptyList(),
        /** The items themselves take the focus, as on a device with a controller, so a real A presses the one that has it. */
        realKeys: Boolean = false,
    ) {
        freshInstall()
        prepare()
        if (realKeys) com.swordfish.lemuroid.app.flint.ui.TestImages.controller = false
        val a = (if (intent != null) org.robolectric.Robolectric.buildActivity(activity, intent()) else org.robolectric.Robolectric.buildActivity(activity)).setup().get()
        // as on a handheld once a button is pressed: out of touch mode, so the screens can give an item the focus and it shows
        runCatching {
            val info = android.view.View::class.java.getDeclaredField("mAttachInfo").apply { isAccessible = true }.get(a.window.decorView)
            info.javaClass.getDeclaredField("mInTouchMode").apply { isAccessible = true }.setBoolean(info, false)
        }
        if (realKeys) {
            // Android tells Compose when a button is pressed; this machine doesn't
            roots(a.window.decorView).forEach { r ->
                val modes = r.javaClass.methods.first { it.name == "getInputModeManager" }.apply { isAccessible = true }.invoke(r)
                val set = (modes.javaClass.methods + modes.javaClass.declaredMethods).first { it.name.startsWith("setInputMode") }.apply { isAccessible = true }
                // 2 is InputMode.Keyboard, a value class
                set.invoke(modes, 2)
            }
        }
        showing = a
        val main = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        fun settle() {
            main.idleFor(java.time.Duration.ofSeconds(6))
            // the database answers on its own threads: give their results time to reach the screen and Compose a frame for them
            repeat(40) {
                Thread.sleep(50)
                main.idleFor(java.time.Duration.ofMillis(200))
                runCatching { rule.mainClock.advanceTimeBy(200) }
                layOut()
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
        after.forEach {
            it(a)
            settle()
        }
        if (name.isNotEmpty()) a.window.decorView.captureRoboImage("build/screens/firelight/$name.png")
    }

    /**
     * The tests share one run, and settings can outlive a test: every real screen starts from the settings of a fresh
     * install (each key a test sets, back at its default) and the fixed clock and battery.
     */
    protected fun freshInstall() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        // Hearth's last answer is read once per process: forget it, so a test that sets one (shapes from Hearth) is alone
        runCatching { com.swordfish.lemuroid.app.flint.HearthTheme::class.java.getDeclaredField("loaded").apply { isAccessible = true }.setBoolean(null, false) }
        // a test's screen is never closed as on a device, so a locked row it left with the focus would keep A out of the next hints
        @Suppress("UNCHECKED_CAST")
        (Class.forName("com.swordfish.lemuroid.app.flint.ui.LockedFocus").getDeclaredField("row\$delegate").apply { isAccessible = true }.get(null) as androidx.compose.runtime.MutableState<Any?>).value = null
        // the pause menu's activity leaves "Simulate screen" as it was for its game, and the setup's buttons of the test before are never taken away
        com.swordfish.lemuroid.app.flint.ui.ScaleOverride.sim = null
        com.swordfish.lemuroid.app.flint.ui.RowFocus.wanted = emptyList()
        com.swordfish.lemuroid.app.flint.ui.RowFocus.last = null
        com.swordfish.lemuroid.app.flint.ui.SetupButtonsAt.forget()
        com.swordfish.lemuroid.app.flint.ui.BarAt.forget()
        com.swordfish.lemuroid.app.flint.GameNote.now = null
        gameIsSlow(false)
        com.swordfish.lemuroid.app.flint.ui.TestImages.glass.clear()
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
            .remove("cauldron_vibration")
            .remove("cauldron_see_through")
            .remove("cauldron_key_refused")
            .remove("cauldron_notifications_refused")
            .also { e -> com.swordfish.lemuroid.app.flint.Scrapers.all.forEach { e.remove("flint_key_" + it.name) } }
            .remove("flint_accent")
            .remove("flint_last_tab")
            .remove("flint_grid_view")
            .remove("flint_fav_cover_ratio")
            .remove("flint_follow_hearth")
            .remove("cauldron_match_by_hand")
            .remove("cauldron_game_page_first")
            .remove("cauldron_setup_layout_by_hand")
            .remove("cauldron_setup_confirm_by_hand")
            .remove("flint_suite_folder")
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
        com.swordfish.lemuroid.app.flint.Meta.artForPictures = null
        // no game is on its way
        com.swordfish.lemuroid.app.flint.GameStarting.end()
        // nor does a shot's auto save (a game with one shows Continue)
        runCatching { com.swordfish.lemuroid.lib.storage.DirectoriesManager(app).getStatesDirectory().listFiles()?.forEach { it.deleteRecursively() } }
    }

    /**
     * Cauldron after the setup, with sample games: no splash or tour, animations off, a fixed clock and battery, and the
     * canvas's games (Super Metroid played last, Minish Cap and Spyro 2 before it), none with a cover yet.
     */
    protected fun seedLibrary(
        theme: Int = 0,
        showcase: Boolean = false,
        /** Favorites with covers of every shape (square, box art, wide, tall), opened on the Favorites tab. */
        mixed: Boolean = false,
        favShape: String? = null,
        /** SNES's own cover shape, and its covers drawn as landscape box art (as US/EU SNES boxes). */
        snesShape: String? = null,
    ) {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        com.swordfish.lemuroid.app.flint.FlintPrefs.setHidden(app, emptySet())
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

    protected val coverColors = listOf(0xFF4B2A5A, 0xFF2E4A3A, 0xFF6A3A26, 0xFF2C3E5E, 0xFF5E2A3C, 0xFF4A4A26, 0xFF2A5056, 0xFF5A3A6A)

    protected val sampleDetails =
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
    protected fun sampleCover(app: android.content.Context, title: String, i: Int, w: Int = 300, h: Int = 420): java.io.File {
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
    protected fun sampleScene(app: android.content.Context, title: String, i: Int, w: Int, h: Int, kind: String): java.io.File {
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
    protected fun sampleLogo(app: android.content.Context, title: String): java.io.File {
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
    protected fun sampleId(title: String): Int {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val db = androidx.room.Room.databaseBuilder(app, com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase::class.java, com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase.DB_NAME)
            .allowMainThreadQueries().build()
        val id = kotlinx.coroutines.runBlocking { db.gameDao().selectByFileUri("file:///storage/emulated/0/Hearth/Roms/snes/$title.rom")?.id } ?: 1
        db.close()
        return id
    }

    /** A still of a game as the pause menu gets it: a dark scene with a few shapes, saved where the game saves it. */
    protected fun sampleStill(): String {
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
    /** The real page after a crash: its button has the focus, and A (or B) goes back to the library. */
    protected fun crashPage(
        name: String,
        press: Int? = null,
    ) = real(
        name, com.swordfish.lemuroid.app.shared.gamecrash.GameCrashActivity::class.java, prepare = { controllerInUse(true) },
        intent = {
            android.content.Intent(org.robolectric.RuntimeEnvironment.getApplication(), com.swordfish.lemuroid.app.shared.gamecrash.GameCrashActivity::class.java)
                .putExtra("EXTRA_MESSAGE", "Game crashed: core error 3 (snes9x_libretro.so)").putExtra("EXTRA_GAME_TITLE", "Super Metroid").putExtra("EXTRA_CORE_NAME", "Snes9x")
        },
        after = listOfNotNull(
            { a ->
                org.junit.Assert.assertEquals("the focus", listOf("Back to library"), focused(a))
                org.junit.Assert.assertTrue("the raw error shows", nodes(a, false).none { n -> n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().any { "core error" in it.text } })
            },
            press?.let { k -> { a: android.app.Activity -> org.junit.Assert.assertFalse(a.isFinishing); key(a, k) } },
            press?.let { { a: android.app.Activity -> org.junit.Assert.assertTrue("it goes back to the library", a.isFinishing) } },
        ),
        realKeys = press != null,
    )

    protected fun pauseIntent(): android.content.Intent {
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

    /** Opens a page of the pause menu's game settings: 0 Picture, 1 Controls, 2 Core options. */
    protected fun ingame(name: String, tab: Int) =
        real(name, com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary() }, intent = { pauseIntent() }, onActivity = { a ->
            val nav = a.javaClass.getDeclaredField("flintNav").apply { isAccessible = true }.get(a) as com.swordfish.lemuroid.app.flint.ui.GameMenuNav
            nav.tab = tab
            nav.page = "settings"
        })

    /** A controller built in or connected, as on a handheld held upright (the tests' machine has none). */
    protected fun controllerInUse(on: Boolean) {
        val c = com.swordfish.lemuroid.app.flint.ui.firelight.FireController
        // the first screen of a process looks for a controller, finds none here and would take back what is set below: the first test of a class then
        // stood without one
        c.javaClass.getDeclaredField("started").apply { isAccessible = true }.setBoolean(c, true)
        @Suppress("UNCHECKED_CAST")
        (c.javaClass.getDeclaredField("inUse\$delegate").apply { isAccessible = true }.get(c) as androidx.compose.runtime.MutableState<Boolean>).value = on
    }

    /** A sample game, as the database has it. */
    protected fun sampleGame(title: String): com.swordfish.lemuroid.lib.library.db.entity.Game {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val db = androidx.room.Room.databaseBuilder(app, com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase::class.java, com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase.DB_NAME)
            .allowMainThreadQueries().build()
        val g = db.gameDao().selectByFileUri("file:///storage/emulated/0/Hearth/Roms/snes/$title.rom")!!
        db.close()
        return g
    }

    /**
     * The borders around the game, as the boards "Border: …": the game's rectangle worked out as on the game screen
     * (GameScreen.gameRect, Fill or Whole pixels), a stand-in for the game drawn in it, the border in front with its hole.
     * SNES for every border, the Game Boy Color for the handheld frame.
     */
    protected fun borderShot(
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

    /** A bright wide picture (sky and sand), for the banner's hardest case: words on light. */
    protected fun brightScene(app: android.content.Context, w: Int, h: Int, kind: String): java.io.File {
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
    protected fun gamePage(
        name: String,
        title: String = "Super Metroid",
        theme: Int = 0,
        /** With a controller in use, as on a 4:3 handheld: the hints are there. */
        pad: Boolean = false,
        setUp: (android.content.Context, com.swordfish.lemuroid.lib.library.db.entity.Game) -> Unit = { _, _ -> },
    ) = real(name, com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
        seedLibrary(theme = theme)
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        setUp(app, sampleGame(title))
    }, then = {
        if (pad) controllerInUse(true)
        it.open(com.swordfish.lemuroid.app.flint.Screen.GamePage(sampleId(title)))
    })

    /** Hearth's answer with cover shapes, while Match Hearth is on (column coverShapes). */
    protected fun hearthShapes(app: android.content.Context, shapes: String, match: Boolean = true) {
        val row =
            listOf(
                "format=1", "mode=dark", "isDark=1", "accentName=Orange", "confirm=bottom",
                "bg=#FF140B08", "surface=#FF1F120C", "surface2=#FF2A1810", "text=#FFFFF3E6", "sub=#FFE8C9AE", "line=#24FFC496",
                "accent=#FFFFA24D", "onAccent=#FF2A1208", "btn=#FF2A1810", "coverShapes=$shapes",
            ).joinToString("\n")
        com.swordfish.lemuroid.app.flint.FlintPrefs.p(app).edit().also { if (match) it.putBoolean("flint_follow_hearth", true) }.putString("cauldron_hearth_theme", row).commit()
    }

    /** A step of the setup, as the boards "Setup, …": [step] is the number it is saved with, 0 welcome, 1 games, 2 artwork, 4 look, 3 done. */
    protected fun setupShot(
        name: String,
        step: Int,
        hearth: Boolean = false,
        accent: String? = null,
        keys: List<Int> = emptyList(),
        after: List<(android.app.Activity) -> Unit> = emptyList(),
        controller: Boolean = false,
    ) = real(name, com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        com.swordfish.lemuroid.app.flint.FlintPrefs.p(app).edit().putInt("flint_setup_step", step).commit()
        if (accent != null) com.swordfish.lemuroid.app.flint.FlintPrefs.setAccent(app, com.swordfish.lemuroid.app.flint.ui.accentNames.indexOf(accent))
        if (hearth) hearthShapes(app, "snes=2:3")
    }, then = { if (controller) controllerInUse(true); if (hearth) hearthFound() }, keys = keys, after = after)

    /** Cauldron's own screens drawn alone, with its theme (the splash, the crash screen, the layout editor). */
    protected fun cauldronShot(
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
    protected fun stillRunning(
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

    /** The editor with the button window open (X) on button A, the focus on Size, as the board "Layout editor". */
    protected fun editorWindow(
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

    protected fun editorWindowShot(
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

    protected fun padStyles(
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
    protected fun hearthFound() {
        val f = com.swordfish.lemuroid.app.flint.HearthTheme::class.java.getDeclaredField("answer\$delegate").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        (f.get(com.swordfish.lemuroid.app.flint.HearthTheme) as androidx.compose.runtime.MutableState<Any>).value = com.swordfish.lemuroid.app.flint.HearthTheme.Answer.FOUND
        com.swordfish.lemuroid.app.flint.ui.SettingsVersion.value++
    }

    /** Settings, Cores and BIOS with a controller, [down] presses of the D-pad below Update cores. */
    protected fun coresPage(
        name: String,
        down: Int,
    ) = real(name, com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
        controllerInUse(true)
        it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.CORES))
    }, keys = List(down) { android.view.KeyEvent.KEYCODE_DPAD_DOWN })

    /** The cores to choose from, the focus on the one with New and Fastest beside it. */
    protected fun corePick(
        name: String,
        theme: Int,
    ) = real(name, com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(theme = theme) }, then = {
        it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Pick(
            "Core for Super Nintendo", listOf("Snes9x", "bsnes", "Snes9x 2010"), 2,
            subs = listOf("The usual core.", "The most accurate SNES core.", "The lightest SNES core. Some games look or sound a little less accurate."),
            tags = listOf(emptyList(), listOf("New"), listOf("Fastest", "New")),
        ) {}
    })

    // ---- Flare, the accent with grey surfaces, on Dark, Light and AMOLED

    /** Flare chosen in the theme [theme] (FlintPrefs.THEME_…): the last of the accents. */
    protected fun flare(theme: Int) {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        com.swordfish.lemuroid.app.flint.FlintPrefs.p(app).edit().putInt("flint_theme", theme).commit()
        com.swordfish.lemuroid.app.flint.FlintPrefs.setAccent(app, com.swordfish.lemuroid.app.flint.ui.accentNames.indexOf("Flare"))
    }

    protected fun flareScreen(
        name: String,
        theme: Int,
        showcase: Boolean = false,
        then: ((com.swordfish.lemuroid.app.flint.FlintState) -> Unit)? = null,
        keys: List<Int> = emptyList(),
    ) = real(name, com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(showcase = showcase); flare(theme) }, then = then, keys = keys)

    /** The page with the accents, scrolled to them: two full rows of six. */
    protected fun flareLook(
        name: String,
        theme: Int,
    ) = flareScreen(name, theme, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.LOOK)) }, keys = List(6) { android.view.KeyEvent.KEYCODE_DPAD_DOWN })

    protected fun flarePause(
        name: String,
        theme: Int,
    ) = real(name, com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary(); flare(theme) }, intent = { pauseIntent() })

    // ---- kit 31 ----

    protected fun roots(v: android.view.View): List<androidx.compose.ui.node.RootForTest> =
        (if (v is androidx.compose.ui.node.RootForTest) listOf(v) else emptyList()) +
            (if (v is android.view.ViewGroup) (0 until v.childCount).flatMap { roots(v.getChildAt(it)) } else emptyList())

    /** The words of an item and of what is in it. A part of the kit says its name: "Random", or a hint "Start, Menu", which has the word "Menu". */
    private fun words(n: androidx.compose.ui.semantics.SemanticsNode): List<String> =
        n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().map { it.text } +
            n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty().flatMap { listOf(it, it.substringAfter(", ")) }.distinct() +
            n.children.flatMap { words(it) }

    /** The hints of the bar as a screen reader says them ("A, Play"), from left to right. Behind a window the page's own are still there, but not for it. */
    protected fun hints(a: android.app.Activity): List<String> =
        nodes(a, true).filter { n -> n.layoutInfo.isPlaced && n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty().any { HINT.matches(it) } }
            .sortedBy { it.positionInWindow.x }.map { it.config[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription].first() }

    private val HINT = Regex("(L1|R1|L2|R2|L1 or R1|L2 or R2|A|B|X|Y|Select|Start), .+")

    /** One press of a key of the controller. */
    protected fun key(
        a: android.app.Activity,
        code: Int,
    ) {
        a.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, code))
        a.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, code))
    }

    /** Every item on the screen as a screen reader knows it; [merged]: a button together with its words. */
    protected fun nodes(
        a: android.app.Activity,
        merged: Boolean,
    ) = roots(a.window.decorView).flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = merged) }

    /** Every word on the screen. */
    protected fun onScreen(a: android.app.Activity): List<String> = roots(a.window.decorView).flatMap { words(it.semanticsOwner.rootSemanticsNode) }

    /** The words of the item with the focus, or nothing when the focus is lost. */
    protected fun focused(a: android.app.Activity): List<String> =
        roots(a.window.decorView).flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = true) }
            .filter { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Focused) == true }.flatMap { words(it) }.distinct()

    /** What a screen reader says of the item with the focus: its words, or the name of one that has none (a colour). */
    protected fun focusedName(a: android.app.Activity): List<String> =
        focused(a) + nodes(a, true).filter { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Focused) == true }
            .flatMap { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty() }

    /** The activity that [real] shows. */
    private var showing: android.app.Activity? = null

    /**
     * What a device does with its next frame: Compose often only asks for a drawing when something has to be measured again (rows that
     * have just been read), and this machine never draws between two steps, so the new rows would wait for ever.
     */
    protected fun layOut() {
        showing?.let { a -> roots(a.window.decorView).forEach { (it as? androidx.compose.ui.platform.ViewRootForTest)?.takeIf { v -> v.hasPendingMeasureOrLayout }?.measureAndLayoutForTest() } }
    }

    /**
     * Waits until something with this name is on the screen (the save slots are read on another thread), at most 20 seconds;
     * a test whose data never comes fails here instead of drawing an empty screen.
     */
    protected fun await(
        a: android.app.Activity,
        name: String,
    ) {
        val main = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        repeat(400) {
            val there =
                roots(a.window.decorView).flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = false) }.any { n ->
                    n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().any { it.text == name } ||
                        name in n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty()
                }
            if (there) return
            Thread.sleep(50)
            main.idleFor(java.time.Duration.ofMillis(200))
            runCatching { rule.mainClock.advanceTimeBy(200) }
            layOut()
        }
        throw AssertionError("\"$name\" never came on the screen")
    }

    /** Presses a button of the kit by its name, as a screen reader does: no pixels to find. */
    protected fun press(
        a: android.app.Activity,
        name: String,
    ) {
        // a button of the kit inside a card (the round one of a save slot) is merged into the card, whose own press does something
        // else: its press carries its name, so it is looked for by itself first
        val own =
            roots(a.window.decorView).flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = false) }
                .mapNotNull { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick) }
                .firstOrNull { it.label == name }
        if (own != null) {
            own.action!!.invoke()
            return
        }
        val click =
            // merged: a button of Cauldron's own is found by the word in it, one of the kit by its name
            roots(a.window.decorView).flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = true) }
                .first { n ->
                    n.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick)?.let { c ->
                        c.label == name || n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().any { it.text == name } ||
                            name in n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty()
                    } == true
                }.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick)!!
        click.action!!.invoke()
    }

    /** Two used save slots of Super Metroid, saved at a fixed time. */
    /** The game ran slowly: the pause menu shows its tip. */
    protected fun gameIsSlow(on: Boolean) {
        @Suppress("UNCHECKED_CAST")
        (com.swordfish.lemuroid.app.flint.SpeedWatch::class.java.getDeclaredField("slow\$delegate").apply { isAccessible = true }.get(null) as androidx.compose.runtime.MutableState<Boolean>).value = on
    }

    protected fun seedSlots(count: Int = 2) {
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

    // ---- kit 33 ----

    /** Twelve covers to choose from, without the internet. */
    protected fun coverList() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        com.swordfish.lemuroid.app.flint.Meta.coversForPictures =
            (1..12).map { n -> android.net.Uri.fromFile(sampleCover(app, "Cover $n", n)).toString().let { com.swordfish.lemuroid.app.flint.CoverCandidate(it, it, "SteamGridDB") } }
        com.swordfish.lemuroid.app.flint.Meta.artForPictures =
            (1..12).map { n -> android.net.Uri.fromFile(sampleLogo(app, "Logo $n")).toString().let { com.swordfish.lemuroid.app.flint.CoverCandidate(it, it, "SteamGridDB") } }
    }

    // ---- what the tests that press and look share ----

    protected val app get() = org.robolectric.RuntimeEnvironment.getApplication()

    /** Pixels of one of Cauldron's units, as HearthScale works it out. */
    protected val unit: Float
        get() {
            val m = app.resources.displayMetrics
            val short = minOf(m.widthPixels, m.heightPixels) / m.density
            return m.density * (short / ScaleSpec.REF_SHORT_DP).coerceIn(ScaleSpec.RATIO_MIN, ScaleSpec.RATIO_MAX) * ScaleSpec.FACTOR
        }

    /** Lets the screen draw what has changed. */
    protected fun frames(n: Int = 8) =
        repeat(n) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(60))
            runCatching { rule.mainClock.advanceTimeBy(60) }
            layOut()
        }

    protected fun SemanticsNode.said() =
        config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().flatMap { listOf(it, it.substringAfter(", ")) }.distinct()

    /** Whether anything has the focus; a cover has no words of its own. */
    protected fun hasFocus(a: Activity) = nodes(a, true).any { it.config.getOrNull(SemanticsProperties.Focused) == true }

    /**
     * Whether Showcase's row of covers has the focus. The row doesn't say so itself, so by what counts: right goes to the next game
     * (the first press on a screen without the focus would only look for one), and left goes back.
     */
    protected fun rowHasFocus(a: Activity): Boolean {
        fun first() = onScreen(a).any { it.startsWith("1 / ") }
        if (!first()) return false
        key(a, android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
        frames(12)
        val moved = onScreen(a).any { it.startsWith("2 / ") }
        key(a, android.view.KeyEvent.KEYCODE_DPAD_LEFT)
        frames(12)
        return moved && first()
    }

    protected fun flint(a: Activity) = a.javaClass.getDeclaredField("flint").apply { isAccessible = true }.get(a) as FlintState

    /** A finger at [x], [y] of the window. */
    protected fun finger(
        a: Activity,
        x: Float,
        y: Float,
    ) {
        val t = android.os.SystemClock.uptimeMillis()
        a.dispatchTouchEvent(android.view.MotionEvent.obtain(t, t, android.view.MotionEvent.ACTION_DOWN, x, y, 0))
        frames(1)
        a.dispatchTouchEvent(android.view.MotionEvent.obtain(t, t + 40, android.view.MotionEvent.ACTION_UP, x, y, 0))
        frames(12)
    }

    protected fun hint(
        a: Activity,
        name: String,
    ) = nodes(a, true).last { name in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }.boundsInWindow

    protected fun tap(
        a: Activity,
        x: Float,
        y: Float,
    ) {
        val t = android.os.SystemClock.uptimeMillis()
        a.dispatchTouchEvent(android.view.MotionEvent.obtain(t, t, android.view.MotionEvent.ACTION_DOWN, x, y, 0))
        a.dispatchTouchEvent(android.view.MotionEvent.obtain(t, t + 20, android.view.MotionEvent.ACTION_UP, x, y, 0))
    }
}
