package app.hearth.cauldron

import android.app.Activity
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.flint.Updates
import com.swordfish.lemuroid.app.flint.ui.AboutSink
import com.swordfish.lemuroid.app.flint.ui.GameMenuNav
import com.swordfish.lemuroid.app.flint.ui.LibrarySwitch
import com.swordfish.lemuroid.app.flint.ui.LibraryView
import com.swordfish.lemuroid.app.flint.ui.ScaleSpec
import com.swordfish.lemuroid.app.flint.ui.SettingsPage
import com.swordfish.lemuroid.app.flint.ui.StillRunning
import com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity
import com.swordfish.lemuroid.app.mobile.feature.main.MainActivity
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.MetaSystemID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** What Cauldron does in use: the view, the Start menu by touch, "Random", the hints, the searches, "About this setting", lists, the setup's last line. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = com.swordfish.lemuroid.app.LemuroidApplication::class)
class WindowsUseTest : FirelightShots() {
    // ---- the view of the games ----

    /** The window "View" over the library in Showcase: three rows, the ember on the current one. */
    @Test fun realViewWindow() =
        real("real_view_window", MainActivity::class.java, prepare = { seedLibrary(showcase = true) }, then = { it.dialog = Dlg.StartMenu }, after = listOf(
            { a ->
                val menu = listOf("Settings", "View", "Sort by", "Look for new games", "Platform settings")
                assertEquals("the order of the Start menu", menu,
                    // from top to bottom: the row with the focus is drawn last
                    nodes(a, true).filter { it.config.getOrNull(SemanticsActions.OnClick) != null }.sortedBy { it.positionInWindow.y }.flatMap { it.said() }.filter { it in menu })
                assertTrue("" + focused(a), "Settings" in focused(a))
                key(a, android.view.KeyEvent.KEYCODE_DPAD_DOWN)
            },
            { a -> assertTrue("" + focused(a), focused(a).containsAll(listOf("View", "Showcase"))); press(a, "View") },
            { a -> assertTrue("" + focused(a), focused(a).containsAll(listOf("Showcase", "One row of covers over the game's picture"))) },
        ))

    /** Each view chosen in the window is there at once, and Settings, Library names it too. */
    @Test fun choosingTheView() =
        real("", MainActivity::class.java, prepare = { seedLibrary() }, after = listOf("List", "Showcase", "Grid").flatMap { v ->
            listOf<(Activity) -> Unit>(
                { a -> flint(a).dialog = Dlg.StartMenu },
                { a -> press(a, "View") },
                { a -> press(a, v) },
                { a ->
                    assertEquals(null, flint(a).dialog)
                    assertEquals(v, LibraryView.of(app).title)
                    assertTrue("$v: nothing has the focus", if (v == "Showcase") rowHasFocus(a) else hasFocus(a))
                    flint(a).open(Screen.Settings(SettingsPage.LIBRARY))
                },
                { a ->
                    assertTrue("the first row, with the view: " + focused(a), focused(a).containsAll(listOf("View", v)))
                    assertEquals(v == "Showcase", "Open game page first" in onScreen(a))
                    flint(a).backOrClose(byController = true)
                },
            )
        })

    /** In Showcase the row of covers has the focus, and gets it back when the Start menu closes or the view is chosen there. */
    @Test fun showcaseKeepsTheFocus() {
        fun look(how: String, row: Boolean = true): (Activity) -> Unit = { a -> assertTrue("$how: nothing has the focus", if (row) rowHasFocus(a) else hasFocus(a)) }
        real("", MainActivity::class.java, prepare = { seedLibrary(showcase = true) }, after = listOf(
            look("at the start"),
            { a -> key(a, android.view.KeyEvent.KEYCODE_BUTTON_START) },
            { a -> assertEquals(Dlg.StartMenu, flint(a).dialog); key(a, android.view.KeyEvent.KEYCODE_BUTTON_B) },
            look("the menu closed"),
            { a -> flint(a).dialog = Dlg.View },
            { a -> press(a, "Grid") },
            look("changed to Grid", row = false),
            { a -> flint(a).dialog = Dlg.View },
            { a -> press(a, "Showcase") },
            look("and back"),
        ))
    }

    /** Settings, Library in Showcase: the group View comes first. */
    @Test fun realSettingsLibrary() =
        real("real_settings_library", MainActivity::class.java, prepare = { seedLibrary(showcase = true) }, then = { it.open(Screen.Settings(SettingsPage.LIBRARY)) })

    /** Without a controller "Menu" is in the bar and opens the Start menu; there is no "View" beside it. */
    private fun menuByTouch(name: String) =
        real(name, MainActivity::class.java, prepare = { seedLibrary() }, then = {
            com.swordfish.lemuroid.app.flint.LastInput.finger = true
            controllerInUse(false)
        }, after = listOf(
            { a -> assertTrue("" + onScreen(a), "Menu" in onScreen(a) && "Random" in onScreen(a) && "View" !in onScreen(a)) },
            { a ->
                // "Menu" of the bar: a button with the word, or the hint with its key
                nodes(a, true).last { "Menu" in it.said() && it.config.getOrNull(SemanticsActions.OnClick) != null }.config.getOrNull(SemanticsActions.OnClick)!!.action!!.invoke()
            },
            { a -> assertEquals(Dlg.StartMenu, flint(a).dialog); flint(a).dialog = null },
        ))

    @Config(qualifiers = "w360dp-h740dp-port-xhdpi")
    @Test fun menuByTouchUpright() = menuByTouch("")

    /** The bar of a phone held upright: Random, Search and Menu. */
    @Config(qualifiers = "w360dp-h740dp-port-xhdpi")
    @Test fun realLibraryByTouchUpright() =
        real("real_library_touch_upright", MainActivity::class.java, prepare = { seedLibrary() }, then = {
            com.swordfish.lemuroid.app.flint.LastInput.finger = true
            controllerInUse(false)
        })

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun menuByTouchSideways() = menuByTouch("")

    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun menuByTouchOnTheClassic() = menuByTouch("")

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun menuByTouchOnASquareScreen() = menuByTouch("")

    /** The window "View": choosing closes it, and so do B and a tap beside it, which change nothing. */
    @Test fun theViewWindowCloses() =
        real("", MainActivity::class.java, prepare = { seedLibrary() }, after = listOf(
            { a -> flint(a).dialog = Dlg.View },
            { a -> assertTrue("the current one has the focus: " + focused(a), "Grid" in focused(a)); key(a, android.view.KeyEvent.KEYCODE_DPAD_DOWN) },
            { a -> assertTrue("" + focused(a), "List" in focused(a)); key(a, android.view.KeyEvent.KEYCODE_BUTTON_B) },
            { a ->
                assertEquals(null, flint(a).dialog)
                assertEquals("Grid", LibraryView.of(app).title)
                flint(a).dialog = Dlg.View
            },
            { a -> tap(a, 20f, 300f) },
            { a -> assertEquals("a tap beside it", null, flint(a).dialog); assertEquals("Grid", LibraryView.of(app).title) },
        ))

    // ---- "Random" ----

    /** Never the same twice in a row, never a hidden one; a single game is always the one. */
    @Test fun randomPicks() {
        seedLibrary()
        val few = List(3) { sampleGame("Super Metroid").copy(id = it + 1) }
        fun pick(l: List<com.swordfish.lemuroid.lib.library.db.entity.Game>, not: Int?) = com.swordfish.lemuroid.app.flint.randomGame(l, not)
        var last: Int? = null
        val seen = HashSet<Int>()
        repeat(200) {
            val g = pick(few, last)!!
            assertTrue("twice in a row", g.id != last)
            last = g.id
            seen += g.id
        }
        assertEquals(setOf(1, 2, 3), seen)
        assertEquals(1, pick(few.take(1), 1)!!.id)
        assertEquals(null, pick(emptyList(), 1))
    }

    /** It opens a page of the tab that is shown and never starts a game, also with "Open game page first" off. */
    @Test fun randomOpensThePage() {
        val pages = ArrayList<Int>()
        var shown = emptySet<Int>()
        fun look(a: Activity) {
            val s = flint(a).current
            assertTrue("a page: $s", s is Screen.GamePage)
            pages += (s as Screen.GamePage).gameId
            assertTrue("of this tab, and not hidden", s.gameId in shown)
            assertTrue("nothing asks to start it", flint(a).dialog == null)
            flint(a).backOrClose(byController = true)
        }
        real("", MainActivity::class.java, prepare = { seedLibrary() }, after = listOf<(Activity) -> Unit>({ a ->
            com.swordfish.lemuroid.app.flint.FlintPrefs.setGamePageFirst(app, false)
            val st = flint(a)
            val snes = kotlinx.coroutines.runBlocking { st.db.gameDao().flintAll() }.filter { it.systemId == "snes" }
            // all but two are hidden
            snes.drop(2).forEach { st.setHidden(it, true) }
            shown = snes.take(2).map { it.id }.toSet()
        }) + List(4) { listOf<(Activity) -> Unit>({ a -> press(a, "Random") }, ::look) }.flatten() + listOf({ a ->
            assertEquals("the other one every time: $pages", 2, pages.zipWithNext().count { (x, y) -> x != y }.coerceAtMost(2))
            assertTrue("" + pages, pages.zipWithNext().all { (x, y) -> x != y })
            // the last two are hidden too: no game, no button
            val st = flint(a)
            kotlinx.coroutines.runBlocking { st.db.gameDao().flintAll() }.filter { it.id in shown }.forEach { st.setHidden(it, true) }
        }, { a -> assertTrue("" + onScreen(a), "Random" !in onScreen(a)) }))
    }

    /** Down leads from the games to "Random", and up back. */
    @Test fun randomWithTheController() =
        real("", MainActivity::class.java, prepare = { seedLibrary(showcase = true) }, after = listOf(
            { a -> key(a, android.view.KeyEvent.KEYCODE_DPAD_DOWN) },
            { a -> assertTrue("" + focused(a), "Random" in focused(a)); key(a, android.view.KeyEvent.KEYCODE_DPAD_UP) },
            { a -> assertTrue("up leads back to the games", rowHasFocus(a)) },
        ))

    // ---- the hints ----

    /** L and R keys, A, X, Y, B, Select, Start, on every screen; with the letters swapped by what a button does. */
    @Test fun hintsInOrder() {
        val order = listOf("L", "R", "A", "X", "Y", "B", "Select", "Start")
        fun check(a: Activity, swapped: Boolean = false) {
            val h = hints(a)
            val at = h.map { t ->
                val k = t.substringBefore(',')
                val role = if (!swapped) k else mapOf("A" to "B", "B" to "A", "X" to "Y", "Y" to "X")[k] ?: k
                order.indexOf(if (role.length > 1 && role[0] in "LR") role.take(1) else role).coerceAtLeast(0).let { if (it == 1) 0 else it }
            }
            assertTrue("no hints on " + flint(a).current, h.isNotEmpty())
            assertEquals("" + h, at.sorted(), at)
        }
        val screens = listOf(Screen.Search, Screen.Settings(SettingsPage.LIBRARY), Screen.Settings(), Screen.Settings(SettingsPage.SEARCH), Screen.SystemPage("SNES"), Screen.GamePage(1))
        real("", MainActivity::class.java, prepare = { seedLibrary() }, after = listOf<(Activity) -> Unit>({ a ->
            check(a)
            assertEquals(listOf("L2 or R2, Letter", "A, Play", "X, Options", "Y, Favorite", "Start, Menu"), hints(a))
        }) + screens.flatMap { s -> listOf<(Activity) -> Unit>({ a -> flint(a).open(s) }, { a -> check(a) }, { a -> flint(a).backOrClose(byController = true) }) })
    }

    // ---- the search ----

    /** The way through the search with a controller, the same in the settings. */
    private fun throughTheSearch(
        s: Screen,
        letter: String,
        options: Boolean,
    ) {
        val r1 = android.view.KeyEvent.KEYCODE_BUTTON_R1
        val l1 = android.view.KeyEvent.KEYCODE_BUTTON_L1
        real("", MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(s) }, after = listOf<(Activity) -> Unit>(
            { a ->
                assertTrue("the focus starts on Q: " + focused(a), "q" in focused(a))
                assertEquals(listOf("L1, Shift", "A, Type", "B, Back"), hints(a))
                // no space before a letter, and nothing to go to
                key(a, android.view.KeyEvent.KEYCODE_BUTTON_Y)
                key(a, r1)
            },
            { a -> assertTrue("" + focused(a), "q" in focused(a)); assertEquals(3, hints(a).size); key(a, l1) },
            { a -> assertTrue("Shift: " + focused(a), "Q" in focused(a)); key(a, l1) },
            { a -> press(a, letter) },
            { a -> assertEquals(listOf("L1, Shift", "R1, Results", "A, Type", "X, Delete", "Y, Space", "B, Back", "Select, Clear"), hints(a)); key(a, r1) },
            { a ->
                assertTrue("on a result: " + focused(a), focused(a).size >= 2)
                assertEquals(listOfNotNull("L1, Keys", if (options) "A, Play" else "A, Open", if (options) "X, Options" else null, "B, Back"), hints(a))
                key(a, l1)
            },
            { a -> assertTrue("back on the keys: " + focused(a), "q" in focused(a)); key(a, r1) },
            { a -> key(a, android.view.KeyEvent.KEYCODE_BUTTON_X) },
            { a ->
                if (options) assertTrue("" + flint(a).dialog, flint(a).dialog is Dlg.Options) else assertEquals(null, flint(a).dialog)
                assertTrue("X deleted nothing", letter in onScreen(a))
                if (options) flint(a).dialog = null
            },
            { a -> key(a, android.view.KeyEvent.KEYCODE_BUTTON_B) },
            { a -> assertTrue("B closes it from a result: " + flint(a).current, flint(a).current != s) },
        ))
    }

    @Test fun throughTheGames() = throughTheSearch(Screen.Search, "s", options = true)

    @Test fun throughTheSettings() = throughTheSearch(Screen.Settings(SettingsPage.SEARCH), "s", options = false)

    /** A on a result opens the game's page where the library does, and the hint says so. Names that begin with the letters come first. */
    @Test fun aOnAResult() =
        real("", MainActivity::class.java, prepare = { seedLibrary(showcase = true) }, then = { it.open(Screen.Search) }, after = listOf(
            { a -> press(a, "s") },
            { a -> key(a, android.view.KeyEvent.KEYCODE_BUTTON_R1) },
            { a ->
                assertTrue("" + hints(a), "A, Open" in hints(a))
                assertTrue("the first begins with S: " + focused(a), focused(a).first().startsWith("S"))
                press(a, focused(a).first())
            },
            { a -> assertTrue("" + flint(a).current, flint(a).current is Screen.GamePage) },
        ))

    /** The small capitals over a group start where the text of the rows starts. */
    @Test fun groupsInLineWithTheirRows() =
        real("", MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(Screen.Settings(SettingsPage.LIBRARY)) }, after = listOf({ a ->
            fun x(w: String) = nodes(a, false).filter { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { t -> t.text == w } }.minOf { it.positionInWindow.x }
            assertEquals(x("Games folder"), x("GAMES"), 1.5f)
            assertEquals(x("Games folder"), x("VIEW"), 1.5f)
        }))

    // ---- "About this setting" ----

    /** Texts told by the pages, each with the panel it is for. */
    private class Told(val sink: AboutSink, val title: String, val text: String)

    /** Runs [turn], which shows a page, and gives the texts it has for its panel. */
    // TEMPORARY
    private val applies = java.util.Collections.synchronizedList(ArrayList<String>())
    private val observer = androidx.compose.runtime.snapshots.Snapshot.registerApplyObserver { _, _ -> applies += Thread.currentThread().name.substringBefore(" @") }
    private val lost = ArrayList<String>()

    private fun told(turn: () -> Unit): List<Told> {
        val all = LinkedHashMap<String, Told>()
        AboutSink.watch = { s, t, x -> all[t + "\n" + x] = Told(s, t, x) }
        turn()
        frames(12)
        AboutSink.watch = null
        return all.values.toList()
    }

    /** Shows [t] in the panel; what is wrong with it, or null. */
    private fun shown(
        a: Activity,
        where: String,
        t: Told,
        picture: Boolean = false,
    ): String? {
        t.sink.onAbout(t.title, t.text)
        frames(2)
        // the row with the focus told its own text again (its values had just arrived)
        var again = 0
        val seen = ArrayList<String>()
        repeat(6) {
            val w = onScreen(a)
            val i = w.indexOf("ABOUT THIS SETTING")
            if (i < 0 || (t.title in w.drop(i) && t.text in w.drop(i))) return@repeat
            again++
            seen += w.drop(i).drop(1).take(1) + focused(a)
            lost += "$where/${t.title} $again after ${applies.takeLast(12).map { if ("Main" in it) "M" else "x" }.joinToString("")}"
            frames(6)
            // the panel already has this text and only missed being drawn again: the same text once more would change nothing
            t.sink.onAbout("", " ")
            frames(1)
            t.sink.onAbout(t.title, t.text)
            frames(2)
        }
        val all = nodes(a, false)
        val at = all.indexOfFirst { "ABOUT THIS SETTING" in it.said() }
        if (at < 0) return "$where: no panel"

        fun cut(n: SemanticsNode): Boolean {
            val r = ArrayList<TextLayoutResult>()
            n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(r)
            // too high for the room it has, or a word wider than the panel; not a hair of rounding
            return r.isEmpty() || r.first().let { l -> l.didOverflowHeight || (0 until l.lineCount).any { l.getLineRight(it) > n.size.width + 2 * unit } }
        }
        // under the heading of the panel, in line with it: the title, then the text
        val below = all.filter { n -> n.said().isNotEmpty() && kotlin.math.abs(n.positionInWindow.x - all[at].positionInWindow.x) < 2 && n.positionInWindow.y > all[at].positionInWindow.y }.sortedBy { it.positionInWindow.y }
        if (below.size < 2) return "$where: \"${t.title}\" has no room at all"
        val (title, text) = below
        if (t.title !in title.said() || (t.text.isNotBlank() && t.text !in text.said())) return "$where: the panel shows ${title.said()} ${text.said()} for ${t.title}: ${t.text} (the focus: ${focused(a)}; tried again $again times; $seen)"
        if (cut(title) || cut(text)) return "$where: \"${t.title}\" doesn't fit (${t.text.length}): ${t.text}"
        if (picture) {
            val p = all.firstOrNull { "The paused game" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() } ?: return "$where: no picture under \"${t.title}\""
            // a picture of the game is worth something from about half the panel's width on
            if (p.size.width / unit < 100f) return "$where: \"${t.title}\" leaves the picture ${p.size.width / unit} wide (${t.text.length}): ${t.text}"
        }
        return null
    }

    private fun finish(
        bad: List<String>,
        count: Int,
        least: Int,
    ) {
        println("ABOUT $count texts")
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
        assertTrue("only $count texts", count >= least)
    }

    /** Every settings page and every system's page, on the lowest screen that shows the panel. */
    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun aboutInTheSettings() = aboutOfTheSettings()

    private fun aboutOfTheSettings() =
        real("", MainActivity::class.java, prepare = { seedLibrary() }, after = listOf { a ->
            val st = flint(a)
            val bad = ArrayList<String>()
            var count = 0

            fun page(
                name: String,
                s: Screen,
            ) = told { st.open(s) }.forEach { t ->
                count++
                shown(a, name, t)?.let { bad += it }
            }

            fun settings(how: String) =
                listOf(
                    "Library" to SettingsPage.LIBRARY, "Artwork" to SettingsPage.ARTWORK, "Playing" to SettingsPage.PLAYING, "Cores and BIOS" to SettingsPage.CORES,
                    "Hearth" to SettingsPage.HEARTH, "Look and sound" to SettingsPage.LOOK, "Controls" to SettingsPage.CONTROLS, "System" to SettingsPage.SYSTEM,
                ).forEach { (n, p) -> page("$n$how", Screen.Settings(p)) }
            settings("")
            MetaSystemID.values().forEach { page("the page of ${it.name}", Screen.SystemPage(it.name)) }
            // and with Hearth there, which sets some of them
            val folder = File(app.filesDir, "Hearth").apply { mkdirs() }
            com.swordfish.lemuroid.app.flint.FlintPrefs.setSuiteFolder(app, android.net.Uri.fromFile(folder).toString())
            hearthShapes(app, "snes=2:3")
            com.swordfish.lemuroid.app.flint.FlintPrefs.setHearthButtons(app, true)
            com.swordfish.lemuroid.app.flint.HearthTheme::class.java.getDeclaredField("loaded").apply { isAccessible = true }.setBoolean(null, false)
            hearthFound()
            settings(", with Hearth")
            page("the page of SNES, with Hearth", Screen.SystemPage("SNES"))
            finish(bad, count, 150)
        })

    // TEMPORARY: ten times
    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun ten0() {
        aboutOfTheSettings()
        throw AssertionError("PASSED, lost " + lost + ", applies " + applies.toList().groupingBy { it.replace(Regex("\\d+"), "") }.eachCount())
    }

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun ten1() {
        aboutOfTheSettings()
        throw AssertionError("PASSED, lost " + lost + ", applies " + applies.toList().groupingBy { it.replace(Regex("\\d+"), "") }.eachCount())
    }

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun ten2() {
        aboutOfTheSettings()
        throw AssertionError("PASSED, lost " + lost + ", applies " + applies.toList().groupingBy { it.replace(Regex("\\d+"), "") }.eachCount())
    }

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun ten3() {
        aboutOfTheSettings()
        throw AssertionError("PASSED, lost " + lost + ", applies " + applies.toList().groupingBy { it.replace(Regex("\\d+"), "") }.eachCount())
    }

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun ten4() {
        aboutOfTheSettings()
        throw AssertionError("PASSED, lost " + lost + ", applies " + applies.toList().groupingBy { it.replace(Regex("\\d+"), "") }.eachCount())
    }

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun ten5() {
        aboutOfTheSettings()
        throw AssertionError("PASSED, lost " + lost + ", applies " + applies.toList().groupingBy { it.replace(Regex("\\d+"), "") }.eachCount())
    }

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun ten6() {
        aboutOfTheSettings()
        throw AssertionError("PASSED, lost " + lost + ", applies " + applies.toList().groupingBy { it.replace(Regex("\\d+"), "") }.eachCount())
    }

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun ten7() {
        aboutOfTheSettings()
        throw AssertionError("PASSED, lost " + lost + ", applies " + applies.toList().groupingBy { it.replace(Regex("\\d+"), "") }.eachCount())
    }

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun ten8() {
        aboutOfTheSettings()
        throw AssertionError("PASSED, lost " + lost + ", applies " + applies.toList().groupingBy { it.replace(Regex("\\d+"), "") }.eachCount())
    }

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun ten9() {
        aboutOfTheSettings()
        throw AssertionError("PASSED, lost " + lost + ", applies " + applies.toList().groupingBy { it.replace(Regex("\\d+"), "") }.eachCount())
    }

    /** The pause menu's three pages, with the names of every core and every core's options. */
    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun aboutInTheGame() =
        real("", GameMenuActivity::class.java, prepare = { seedLibrary() }, intent = {
            val one = GameSystem.all().flatMap { it.systemCoreConfigs }.flatMap { it.exposedSettings }.first()
            val option = com.swordfish.lemuroid.app.shared.coreoptions.LemuroidCoreOption(one, com.swordfish.lemuroid.app.shared.coreoptions.CoreOption(com.swordfish.lemuroid.lib.core.CoreVariable(one.key, "a"), "Something", listOf("a", "b")))
            pauseIntent().putExtra(com.swordfish.lemuroid.app.shared.GameMenuContract.EXTRA_CORE_OPTIONS, arrayOf(option))
        }, after = listOf { a ->
            val nav = a.javaClass.getDeclaredField("flintNav").apply { isAccessible = true }.get(a) as GameMenuNav
            val mine = GameSystem.findById("snes").systemCoreConfigs.first()
            val cores = GameSystem.all().flatMap { it.systemCoreConfigs }
            val names = cores.map { it.coreID.coreDisplayName }.distinct()
            val systems = GameSystem.all().map { app.getString(it.shortTitleResId) }.distinct()
            val system = app.getString(GameSystem.findById("snes").shortTitleResId)
            val options = cores.flatMap { it.exposedSettings + it.exposedAdvancedSettings }.map { app.getString(it.titleId) }.distinct()
            nav.page = "settings"
            val bad = ArrayList<String>()
            var count = 0
            listOf("Picture", "Controller", "Core options").forEachIndexed { i, page ->
                val texts = told { nav.tab = i }
                assertTrue("$page has no texts", texts.isNotEmpty())
                val more =
                    if (i == 2) {
                        // the longest name of a core and the longest of an option are enough: the text is always the same
                        val core = names.maxByOrNull { it.length }!!
                        options.map { Told(texts.first().sink, it, texts.first().text.replace(mine.coreID.coreDisplayName, core)) }
                    } else {
                        texts.filter { mine.coreID.coreDisplayName in it.title + it.text }.flatMap { t -> names.map { n -> Told(t.sink, t.title.replace(mine.coreID.coreDisplayName, n), t.text.replace(mine.coreID.coreDisplayName, n)) } } +
                            texts.filter { system in it.text }.flatMap { t -> systems.map { n -> Told(t.sink, t.title, t.text.replace(system, n)) } }
                    }
                (texts + more).distinctBy { it.title + "\n" + it.text }.forEach { t ->
                    count++
                    shown(a, page, t, picture = i == 0)?.let { bad += it }
                }
            }
            finish(bad, count, 60)
        })

    // ---- every list that scrolls ----

    /** Lists without a fade, each with its reason: the file, and what stands in the line. */
    private val withoutFade =
        mapOf(
            "Showcase.kt: HorizontalPager(" to "one cover at a time on a phone held upright; the ones beside it are already smaller and dimmed",
        )

    /** Screens of Lemuroid's own that nothing in Cauldron opens any more. */
    private val notOpened = listOf("mobile/feature/", "utils/android/settings/")

    @Test fun everyListThatScrollsFades() {
        val lists = Regex("""\b(verticalScroll|horizontalScroll|LazyColumn|LazyRow|LazyVerticalGrid|LazyHorizontalGrid|LazyVerticalStaggeredGrid|HorizontalPager|VerticalPager|scrollable)\(""")
        val root = File("src/main/java/com/swordfish/lemuroid/app")
        val bad = ArrayList<String>()
        val used = HashSet<String>()
        var seen = 0
        root.walkTopDown().filter { it.extension == "kt" && notOpened.none { n -> n in it.path } }.forEach { f ->
            val lines = f.readLines()
            lines.forEachIndexed { i, line ->
                if (line.trimStart().startsWith("import ") || line.trimStart().startsWith("*") || line.trimStart().startsWith("//")) return@forEachIndexed
                val m = lists.find(line) ?: return@forEachIndexed
                seen++
                // the fade stands in the same chain of modifiers: in the line itself, a line above it, or the lines of the call
                val end = (i until minOf(i + 20, lines.size)).firstOrNull { lines[it].trimEnd().endsWith(") {") } ?: (i + 2)
                val around = lines.subList((i - 2).coerceAtLeast(0), (end + 1).coerceAtMost(lines.size)).joinToString("\n")
                if (Regex("""\bfire(List|Side|Bar|Edge)Fade\(""").containsMatchIn(around)) return@forEachIndexed
                val name = f.name + ": " + m.value
                if (name in withoutFade) used += name else bad += "${f.name}:${i + 1} scrolls without a fade: ${line.trim()}"
            }
        }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
        assertEquals("an exception nobody needs any more", withoutFade.keys, used)
        assertTrue("only $seen lists found", seen >= 12)
        // and really nobody opens Lemuroid's own
        listOf("mobile/feature/main/MainActivity.kt" to "MainScreen(", "mobile/feature/gamemenu/GameMenuActivity.kt" to "GameMenuScreen(").forEach { (file, call) ->
            assertEquals("$call is opened", 1, File(root, file).readText().split(call).size - 1)
        }
    }

    // ---- kit 38 ----

    /** "Run the setup again" and its last step: the splash plays, the tour stays away. Left early: neither. */
    private fun setupAgain(
        moves: Boolean,
        finish: Boolean,
    ) = real("", MainActivity::class.java, prepare = {
        seedLibrary()
        // else the question about notifications comes first
        org.robolectric.Shadows.shadowOf(app).grantPermissions("android.permission.POST_NOTIFICATIONS")
        com.swordfish.lemuroid.app.flint.FlintPrefs.p(app).edit().putBoolean("flint_animations", moves).putBoolean("cauldron_tour_done", true).putInt("flint_setup_step", if (finish) 3 else 0).commit()
    }, then = { it.open(Screen.Setup) }, after = listOf(
        { a ->
            val st = flint(a)
            assertTrue("" + onScreen(a), st.current == Screen.Setup)
            if (finish) press(a, if ("Start playing" in onScreen(a)) "Start playing" else "Open the library") else key(a, android.view.KeyEvent.KEYCODE_BUTTON_B)
            val splash = st.setupAnimation
            // an animation must not run on into the next test
            st.setupAnimation = false
            com.swordfish.lemuroid.app.flint.FlintPrefs.setAnimations(app, false)
            assertEquals("the splash, animations $moves, finished $finish", moves && finish, splash)
            assertTrue(st.current != Screen.Setup)
        },
        { a -> assertEquals("the tour doesn't start again by itself", null, flint(a).tour) },
    ))

    @Test fun splashAfterTheSetupAgain() = setupAgain(moves = true, finish = true)

    @Test fun noSplashWithoutAnimations() = setupAgain(moves = false, finish = true)

    @Test fun noSplashWhenTheSetupIsLeft() = setupAgain(moves = true, finish = false)

    /** The setup on 4:3: the first press on a controller brings the key into "Back", never hints, and Next stays where it is, with the focus. */
    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun setupNextStaysOnTheClassic() {
        fun next(a: Activity) = nodes(a, false).first { "Next" in it.said() }.positionInWindow
        var before = androidx.compose.ui.geometry.Offset.Zero
        val down = List(14) { { a: Activity -> if ("Next" !in focused(a)) key(a, if (focused(a).any { it == "Back" || it == "Skip" }) android.view.KeyEvent.KEYCODE_DPAD_RIGHT else android.view.KeyEvent.KEYCODE_DPAD_DOWN) } }
        setupShot("", 4, after = down + listOf<(Activity) -> Unit>(
            { a ->
                assertTrue("Next has the focus: " + focused(a), "Next" in focused(a))
                assertTrue("no key yet", nodes(a, false).none { "B" in it.said() })
                before = next(a)
                controllerInUse(true)
            },
            { a ->
                assertTrue("the key that goes back", nodes(a, false).any { "B" in it.said() })
                assertTrue("no hints: " + onScreen(a), "Select" !in onScreen(a))
                assertEquals("Next stands where it stood", before, next(a))
                assertTrue("and keeps the focus: " + focused(a), "Next" in focused(a))
            },
        ))
    }

    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun realSetupClassicFinger() = setupShot("real_setup_classic_finger", 2)

    /** A slot's "…" is an element of its own for screen readers: its press opens the small menu, the card's own loads. */
    @Config(qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun moreOfASlotForScreenReaders() =
        real("", GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots() }, intent = { pauseIntent() }, onActivity = { a ->
            await(a, "More for Slot 1")
            // merged: the elements as a screen reader steps through them
            val all = nodes(a, true).filter { it.config.getOrNull(SemanticsActions.OnClick) != null }
            val more = all.filter { "More for Slot 1" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
            assertEquals("one element says it", 1, more.size)
            assertTrue("and it is not the card: " + more[0].said(), "Slot 1" !in more[0].said())
            assertTrue("the card is still there", all.any { "Slot 1" in it.said() })
            assertEquals(androidx.compose.ui.semantics.Role.Button, more[0].config.getOrNull(SemanticsProperties.Role))
            more[0].config[SemanticsActions.OnClick].action!!.invoke()
        }, after = listOf({ a -> await(a, "Save here"); assertTrue("" + onScreen(a), onScreen(a).any { it.startsWith("Delete") }) }))

    /** Background blur: Hearth's value while Match Hearth is on, with the lock; the own one stays saved. */
    @Test fun realSettingsBlurHearth() {
        val P = com.swordfish.lemuroid.app.flint.FlintPrefs
        fun theme(more: String) {
            hearthShapes(app, "snes=2:3$more")
            com.swordfish.lemuroid.app.flint.HearthTheme::class.java.getDeclaredField("loaded").apply { isAccessible = true }.setBoolean(null, false)
        }
        try {
            real("real_settings_blur_hearth", MainActivity::class.java, prepare = {
                seedLibrary()
                P.p(app).edit().putInt("cauldron_library_style", 1).putInt("cauldron_showcase_blur", 7).commit()
                theme("\nbackgroundBlur=20")
            }, then = { hearthFound(); it.open(Screen.Settings(SettingsPage.LOOK)) }, after = listOf<(Activity) -> Unit>({ a ->
                assertEquals(20, P.showcaseBlur(app))
                assertTrue("" + onScreen(a), onScreen(a).any { it.startsWith("20") && "Set in Hearth" in it })
            }) + List(12) { { a: Activity -> if ("Background blur" !in focused(a)) key(a, android.view.KeyEvent.KEYCODE_DPAD_DOWN) } } + listOf<(Activity) -> Unit>({ a -> assertTrue("" + focused(a), "Background blur" in focused(a)) }))
            assertEquals("the own value stays", 7, P.ownBlur(app))
            hearthFound()
            P.setFollowHearth(app, false)
            assertEquals("without Match Hearth", 7, P.showcaseBlur(app))
            theme("")
            hearthFound()
            assertEquals("an older Hearth", 7, P.showcaseBlur(app))
            theme("\nbackgroundBlur=99")
            assertEquals("never more than 30", 30, P.showcaseBlur(app))
        } finally {
            P.p(app).edit().remove("cauldron_showcase_blur").commit()
        }
    }

    // ---- kit 39: the setup's last line on a phone held upright ----

    private fun setupLine(step: Int) {
        val names = listOf("Back", "Skip", "Next", "Start playing", "Open the library")
        fun buttons(a: Activity) = nodes(a, true).filter { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && n.said().any { it in names } }
        fun insets(
            a: Activity,
            type: Int,
            high: Int,
        ) {
            val i = androidx.core.view.WindowInsetsCompat.Builder().setInsets(type, androidx.core.graphics.Insets.of(0, 0, 0, high)).build()
            // whatever the test machine's window says itself, Cauldron's content always hears this
            val content = a.findViewById<android.view.View>(android.R.id.content)
            androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(content) { _, _ -> i }
            androidx.core.view.ViewCompat.dispatchApplyWindowInsets(content, i)
            // a device lays out again when it draws; the test machine doesn't draw between two steps
            roots(a.window.decorView).forEach { (it as android.view.View).requestLayout() }
        }
        fun whole(
            a: Activity,
            free: Int,
            where: String,
        ) {
            val high = a.window.decorView.height
            val wide = a.window.decorView.width
            val all = buttons(a)
            assertTrue("$where, step $step: " + onScreen(a), all.isNotEmpty())
            all.forEach { n ->
                val b = n.boundsInWindow
                assertTrue("$where, step $step, ${n.said()} in sight: $b of $wide x $high", b.left >= 0 && b.right <= wide && b.width >= n.size.width - 1.5f && b.height >= n.size.height - 1.5f)
                assertTrue("$where, step $step, ${n.said()} above $free: $b of $high", b.bottom <= high - free)
            }
            nodes(a, false).filter { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text in names } }.forEach { n ->
                val r = ArrayList<TextLayoutResult>()
                n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(r)
                assertTrue("$where, step $step, ${n.said()} can't be measured", r.isNotEmpty())
                val l = r.first()
                assertTrue("$where, step $step, ${n.said()} is cut: ${l.lineCount} lines, ${l.getLineRight(0)} of ${n.size.width}", l.lineCount == 1 && !l.isLineEllipsized(0) && l.getLineRight(0) <= n.size.width + 2)
            }
        }
        var before = emptyList<String>()
        val down = List(8) { { a: Activity -> if (focused(a).none { it in names }) key(a, android.view.KeyEvent.KEYCODE_DPAD_DOWN) } }
        setupShot("", step, after = down + listOf<(Activity) -> Unit>(
            { a ->
                before = focused(a)
                assertTrue("a button has the focus, step $step: $before", before.any { it in names })
                whole(a, 0, "plain")
                insets(a, androidx.core.view.WindowInsetsCompat.Type.navigationBars(), 96)
            },
            { a ->
                whole(a, 96, "Android's bar")
                assertEquals(before, focused(a))
                insets(a, androidx.core.view.WindowInsetsCompat.Type.ime(), a.window.decorView.height * 2 / 5)
            },
            { a ->
                whole(a, a.window.decorView.height * 2 / 5, "the keyboard")
                assertEquals(before, focused(a))
                insets(a, androidx.core.view.WindowInsetsCompat.Type.ime(), 0)
                controllerInUse(true)
            },
            { a ->
                whole(a, 0, "with hints")
                assertEquals(before, focused(a))
            },
        ))
    }

    @Config(qualifiers = "w360dp-h740dp-port-xhdpi")
    @Test fun setupLineGames360() = setupLine(1)

    @Config(qualifiers = "w360dp-h740dp-port-xhdpi")
    @Test fun setupLineArtwork360() = setupLine(2)

    @Config(qualifiers = "w360dp-h740dp-port-xhdpi")
    @Test fun setupLineLook360() = setupLine(4)

    @Config(qualifiers = "w360dp-h740dp-port-xhdpi")
    @Test fun setupLineDone360() = setupLine(3)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun setupLineGames411() = setupLine(1)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun setupLineArtwork411() = setupLine(2)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun setupLineLook411() = setupLine(4)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun setupLineDone411() = setupLine(3)
}
