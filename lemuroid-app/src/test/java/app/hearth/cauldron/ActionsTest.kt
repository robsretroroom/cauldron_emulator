package app.hearth.cauldron

import android.app.Activity
import android.view.KeyEvent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.swordfish.lemuroid.app.flint.Collections
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.flint.ui.SettingsPage
import com.swordfish.lemuroid.app.mobile.feature.main.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The guide's rule "An action leaves a menu only if it has another place in every form". Every action of the menus stands here by name,
 * as they were before the menus of kit 42, and each has to be reached sideways, held upright and on 4:3, with a controller and by touch.
 * The first name is the action, the others are what its row is or was called. A menu may be built anew: only the place of an action may change.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = com.swordfish.lemuroid.app.LemuroidApplication::class)
class ActionsTest : FirelightShots() {
    private val ofAGame =
        listOf(
            listOf("Play"),
            listOf("Start fresh"),
            listOf("Description", "Read the description"),
            listOf("Choose artwork"),
            listOf("Get again"),
            listOf("Favorite", "Add to favorites", "Remove from favorites"),
            listOf("Collections"),
            listOf("Rename"),
            listOf("Core"),
            listOf("Shader"),
            listOf("All to default"),
            listOf("Add to the home screen"),
            listOf("Delete saves"),
            listOf("Hide this game", "Show again"),
        )

    private val ofTheLibrary = listOf(listOf("Settings"), listOf("View"), listOf("Sort", "Sort by"), listOf("Look for new games"), listOf("Platform settings"))

    private val ofACollection = listOf(listOf("Settings"), listOf("View"), listOf("Sort", "Sort by"), listOf("Look for new games"), listOf("Rename collection"), listOf("Delete collection"))

    /** The settings, page by page. */
    private val ofTheSettings =
        listOf(
            SettingsPage.LIBRARY to listOf("Games folder", "Look for new games", "Hidden games", "View"),
            SettingsPage.ARTWORK to listOf("Get missing artwork", "Preferred source", "Try the other sources too", "Get details for new games", "Get missing details", "Sources for details", "Replace artwork and details", "SteamGridDB key", "ScreenScraper key", "TheGamesDB key", "IGDB key", "Get artwork for new games"),
            SettingsPage.PLAYING to listOf("Starting a saved game", "Save when leaving the app", "Default shader", "HD mode", "Fast forward speed", "Low-latency audio", "Open games directly", "Auto save when you leave a game"),
            SettingsPage.CORES to listOf("Update cores", "Super Nintendo", "PlayStation Portable"),
            SettingsPage.HEARTH to listOf("Use Hearth's button layout", "Hearth folder", "Share favorites and hidden games", "Use Hearth's games folder", "Systems in Hearth", "Make Hearth's folder layout", "Match Hearth"),
            SettingsPage.LOOK to listOf("Dark", "AMOLED", "Follow system", "Favorites and Recent cover shape", "Titles on covers", "Interface sounds", "Sound volume", "Animations", "Light"),
            SettingsPage.CONTROLS to listOf("Button layout", "Learn the confirm button", "Letter on the button", "Game buttons", "Controllers and shortcuts", "Rumble", "Rumble on this device", "Touch controls", "Touch controls opacity", "Fade when not touched", "Touch vibration", "Controller"),
            SettingsPage.SYSTEM to listOf("Check for updates", "Check automatically", "Include pre-releases", "What changed", "Updates from", "Back up saves now", "Restore saves", "Back up now", "Include API keys", "Restore", "Notifications", "Show the tour", "Run the setup again", "Copy the pictures log", "Screen", "Simulate screen", "About Cauldron", "Source code", "Licences"),
            SettingsPage.CONTROLLERS to listOf("Reset all button mappings", "Test buttons"),
            SettingsPage.IMPORT to listOf("Connect Hearth"),
        )

    /** Rows that open a small window with more actions in it. */
    private val windows = listOf("How it plays", "Artwork and name")

    private fun titles(n: SemanticsNode) = n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

    /** The rows of the open menu, by their names. */
    private fun rows(a: Activity) = nodes(a, true).filter { it.config.getOrNull(SemanticsActions.OnClick) != null && titles(it).isNotEmpty() }

    /** In something that scrolls and holds several rows: the menu, not the bar or the header. */
    private fun inMenu(n: SemanticsNode) = generateSequence(n.parent) { it.parent }.any { it.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null }

    /** Goes down from the first row to the last; the names of all that had the focus on the way. */
    private fun walk(a: Activity): Set<String> {
        val seen = LinkedHashSet<String>()
        assertTrue("the menu opens with the focus on a row", focused(a).isNotEmpty())
        repeat(40) {
            val at = focused(a)
            assertTrue("the focus is lost after $seen", at.isNotEmpty())
            val name = at.first()
            // the row with the focus is in full view
            val row = nodes(a, true).last { it.config.getOrNull(SemanticsProperties.Focused) == true }
            assertTrue("$name is cut off: ${row.boundsInWindow} of ${row.size}", row.boundsInWindow.height >= row.size.height - 1.5f)
            if (!seen.add(name)) return seen
            key(a, KeyEvent.KEYCODE_DPAD_DOWN)
            frames(12)
        }
        return seen
    }

    /** What a finger can reach: every row, after scrolling to it, in full view above the bar. */
    private fun feel(a: Activity): Set<String> {
        val seen = LinkedHashSet<String>()
        rows(a).filter { inMenu(it) }.map { titles(it).first() }.distinct().forEach { name ->
            // the library under the menu may have a word of the same name, and a bar measures copies that are never seen
            fun row() = rows(a).filter { titles(it).firstOrNull() == name && it.layoutInfo.isPlaced }.let { all -> all.lastOrNull { inMenu(it) } }
            var tries = 0
            while (tries++ < 80) {
                val r = row() ?: break
                if (r.boundsInWindow.height >= r.size.height - 1.5f && r.boundsInWindow.width > 0f) {
                    seen += name
                    break
                }
                val list = generateSequence(r.parent) { it.parent }.firstOrNull { it.config.getOrNull(SemanticsActions.ScrollBy) != null } ?: break
                // cut off at its top, or not to be seen at all and above the middle
                val seen0 = r.boundsInWindow
                val up = if (seen0.height > 0f) seen0.top > r.positionInWindow.y + 0.5f else r.positionInWindow.y < app.resources.displayMetrics.heightPixels / 2
                list.config[SemanticsActions.ScrollBy].action!!.invoke(0f, if (up) -60f else 60f)
                frames(6)
            }
        }
        return seen
    }

    /** Every action that can be reached in the open menu and in the small windows it opens. */
    private fun reached(
        a: Activity,
        pad: Boolean,
    ): Set<String> {
        fun here() = if (pad) walk(a) else feel(a)
        val all = LinkedHashSet(here())
        windows.filter { it in all }.forEach { w ->
            press(a, w)
            frames(16)
            all += here()
            flint(a).back()
            frames(16)
        }
        return all
    }

    private fun check(
        a: Activity,
        what: String,
        wanted: List<List<String>>,
        pad: Boolean,
    ) {
        val there = reached(a, pad)
        val missing = wanted.filter { names -> names.none { it in there } }.map { it.first() }
        assertEquals("$what, ${if (pad) "with a controller" else "by touch"}: can't be reached: $missing. There: $there", emptyList<String>(), missing)
    }

    /** Super Metroid with everything a row can depend on: a description, a shader and a core of its own, a collection. */
    private fun seed() {
        seedLibrary()
        val g = sampleGame("Super Metroid")
        FlintPrefs.setGameShader(app, g.id, app.resources.getStringArray(com.swordfish.lemuroid.R.array.pref_key_shader_filter_values)[1])
        val c = Collections.create(app, "Evenings")
        Collections.toggle(app, c, g.fileUri)
        org.robolectric.shadow.api.Shadow.extract<org.robolectric.shadows.ShadowShortcutManager>(app.getSystemService(android.content.pm.ShortcutManager::class.java)).setIsRequestPinShortcutSupported(true)
    }

    private fun everyAction(pad: Boolean) =
        real("", MainActivity::class.java, prepare = {
            seed()
            controllerInUse(pad)
        }, after = listOf({ a ->
            // X, or holding: the game with the focus
            if (pad) key(a, KeyEvent.KEYCODE_BUTTON_X) else hold(a)
            frames(20)
            check(a, "a game's menu", ofAGame, pad)
        }, { a ->
            while (flint(a).dialog != null) flint(a).back()
            frames(12)
            turnTo(a) { flint(a).systemTab != null }
            flint(a).dialog = com.swordfish.lemuroid.app.flint.Dlg.StartMenu
            frames(20)
            check(a, "the menu of the library", ofTheLibrary, pad)
        }, { a ->
            flint(a).dialog = null
            frames(12)
            turnTo(a) { flint(a).collectionTab != null }
            flint(a).dialog = com.swordfish.lemuroid.app.flint.Dlg.StartMenu
            frames(20)
            check(a, "the menu of a collection", ofACollection, pad)
        }))

    /** R1 until the tab that is wanted is open. */
    private fun turnTo(
        a: Activity,
        there: () -> Boolean,
    ) {
        var left = 12
        while (!there()) {
            assertTrue("the tab was never open", left-- > 0)
            key(a, KeyEvent.KEYCODE_BUTTON_R1)
            frames(16)
        }
    }

    /** A finger that stays on the first game. */
    private fun hold(a: Activity) {
        val r = com.swordfish.lemuroid.app.flint.ui.TourTargets.map["game"]!!
        val t = android.os.SystemClock.uptimeMillis()
        a.dispatchTouchEvent(android.view.MotionEvent.obtain(t, t, android.view.MotionEvent.ACTION_DOWN, r.center.x, r.center.y, 0))
        frames(16)
        a.dispatchTouchEvent(android.view.MotionEvent.obtain(t, t + 960, android.view.MotionEvent.ACTION_UP, r.center.x, r.center.y, 0))
        frames(8)
    }

    @Test fun everyActionSideways() = everyAction(true)

    @Test fun everyActionSidewaysByTouch() = everyAction(false)

    @Config(qualifiers = "w1024dp-h768dp-land-mdpi")
    @Test fun everyActionOn43() = everyAction(true)

    @Config(qualifiers = "w1024dp-h768dp-land-mdpi")
    @Test fun everyActionOn43ByTouch() = everyAction(false)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun everyActionUpright() = everyAction(true)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun everyActionUprightByTouch() = everyAction(false)

    /** Every row of the settings, page by page: it is enough that it is there. */
    @Test fun everySettingIsThere() =
        real("", MainActivity::class.java, prepare = { seed() }, after = listOf { a ->
            val missing = ArrayList<String>()
            ofTheSettings.forEach { (p, wanted) ->
                flint(a).replaceTop(Screen.Settings(p))
                frames(24)
                val there = rows(a).flatMap { titles(it) }.toSet()
                missing += wanted.filter { it !in there }.map { "$p: $it" }
            }
            assertEquals("rows that are gone from the settings", emptyList<String>(), missing)
        })
}
