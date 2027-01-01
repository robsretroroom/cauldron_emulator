package app.hearth.cauldron

import android.app.Activity
import android.view.KeyEvent
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.flint.ui.SettingsPage
import com.swordfish.lemuroid.app.flint.ui.TourTargets
import com.swordfish.lemuroid.app.flint.ui.openSetting
import com.swordfish.lemuroid.app.flint.ui.settingsEntries
import com.swordfish.lemuroid.app.mobile.feature.main.MainActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Kit 42: the way through the settings, closing Cauldron, the tour, and the setup's cards and messages. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = com.swordfish.lemuroid.app.LemuroidApplication::class)
class WaysTest : FirelightShots() {
    private val b = KeyEvent.KEYCODE_BUTTON_B
    private val r1 = KeyEvent.KEYCODE_BUTTON_R1
    private val l1 = KeyEvent.KEYCODE_BUTTON_L1
    private val start = KeyEvent.KEYCODE_BUTTON_START
    private val home = Screen.Settings()

    private fun lib(
        then: ((com.swordfish.lemuroid.app.flint.FlintState) -> Unit)? = null,
        steps: List<(Activity) -> Unit>,
    ) = real("", MainActivity::class.java, prepare = {
        seedLibrary()
        controllerInUse(true)
    }, then = then, after = steps)

    // ---- the settings ----

    /** The first page starts on the page that was open last: opened with A, with L1 or R1, by a tap on a tab, and left with B. */
    @Test fun theCardThatWasOpenLast() =
        lib({ it.open(Screen.Settings()) }, listOf(
            { a -> assertTrue("after a new start the first card: " + focused(a), "Library" in focused(a)); assertEquals(null, flint(a).lastSettingsPage); press(a, "Playing") },
            { a -> assertEquals(Screen.Settings(SettingsPage.PLAYING), flint(a).current); key(a, b) },
            { a -> assertEquals(home, flint(a).current); assertTrue("B: " + focused(a), "Playing" in focused(a)); press(a, "Playing") },
            { a -> key(a, r1) },
            { a -> other = title(a); assertTrue("R1 went on", flint(a).lastSettingsPage != SettingsPage.PLAYING); key(a, b) },
            { a -> assertEquals(home, flint(a).current); assertEquals("after R1", other, focused(a).first()); press(a, "Playing") },
            { a -> key(a, l1) },
            { a -> other = title(a); key(a, b) },
            { a -> assertEquals("after L1", other, focused(a).first()); press(a, "Playing") },
            { a -> press(a, "System") },
            { a -> assertEquals(Screen.Settings(SettingsPage.SYSTEM), flint(a).current); key(a, b) },
            { a -> assertTrue("after a tab: " + focused(a), "System" in focused(a)); key(a, b) },
            // left altogether and opened again
            { a -> assertFalse("" + flint(a).current, flint(a).current is Screen.Settings); flint(a).open(Screen.Settings()) },
            { a -> assertTrue("opened again: " + focused(a), "System" in focused(a)) },
        ))

    private var other = ""

    private val names = mapOf(
        SettingsPage.LIBRARY to "Library", SettingsPage.ARTWORK to "Artwork", SettingsPage.PLAYING to "Playing", SettingsPage.CORES to "Cores and BIOS",
        SettingsPage.HEARTH to "Hearth", SettingsPage.LOOK to "Look and sound", SettingsPage.CONTROLS to "Controls", SettingsPage.SYSTEM to "System",
    )

    private fun title(a: Activity) = names.getValue(flint(a).lastSettingsPage!!)

    /** Back from a page inside a page, and from a window, on the row that was left. */
    @Test fun backOnTheRowThatWasLeft() =
        lib({ it.open(Screen.Settings(SettingsPage.CONTROLS)) }, listOf(
            { a -> press(a, "Controllers and shortcuts") },
            { a -> assertEquals(Screen.Settings(SettingsPage.CONTROLLERS), flint(a).current); assertEquals(SettingsPage.CONTROLS, flint(a).lastSettingsPage); key(a, b) },
            { a -> assertEquals(Screen.Settings(SettingsPage.CONTROLS), flint(a).current); assertEquals("Controllers and shortcuts", focused(a).firstOrNull()); inView(a, "Controllers and shortcuts") },
            { a -> flint(a).replaceTop(Screen.Settings(SettingsPage.SYSTEM)) },
            { a -> press(a, "Licences") },
            { a -> assertFalse("" + flint(a).current, flint(a).current is Screen.Settings); key(a, b) },
            { a -> assertEquals("Licences", focused(a).firstOrNull()); flint(a).replaceTop(Screen.Settings(SettingsPage.PLAYING)) },
            { a -> var n = 0; while (focused(a).firstOrNull() != "Fast forward speed" && n++ < 20) { key(a, KeyEvent.KEYCODE_DPAD_DOWN); frames(8) }; assertEquals("Fast forward speed", focused(a).firstOrNull()); press(a, "Fast forward speed") },
            { a -> assertTrue("its list: " + flint(a).dialog, flint(a).dialog is Dlg.Pick); key(a, b) },
            { a -> assertEquals("Fast forward speed", focused(a).firstOrNull()) },
        ))

    private fun inView(
        a: Activity,
        what: String,
    ) {
        val n = nodes(a, true).last { it.config.getOrNull(SemanticsProperties.Focused) == true }
        assertTrue("$what is cut off: ${n.boundsInWindow} of ${n.size}", n.boundsInWindow.height >= n.size.height - 1.5f)
    }

    /** Every result of the settings' search opens its page with the focus on its row, in full view. */
    private fun everyResult(part: Int) =
        lib(null, listOf { a ->
            val bad = ArrayList<String>()
            // (the weekly backup is only there with the Hearth folder, in the search too: a test of its own)
            settingsEntries.filterIndexed { i, _ -> i % 2 == part }.filter { it.title != "Weekly backup" }.forEach { e ->
                flint(a).open(Screen.Settings(SettingsPage.SEARCH))
                frames(8)
                openSetting(flint(a), e)
                // the BIOS files are read on another thread, so here the clock goes no faster than the real one
                if (e.title == "BIOS files") repeat(30) { Thread.sleep(60); frames(1) }
                frames(40)
                val f = focusedName(a)
                val n = nodes(a, true).lastOrNull { it.config.getOrNull(SemanticsProperties.Focused) == true }
                // the first file stands for the group
                // a key has its row in the window "Accounts and keys"
                val known = (e.key != null && e.key in f && flint(a).dialog is com.swordfish.lemuroid.app.flint.Dlg.Keys) || (e.title == "BIOS files" && "Missing" in f) || f.any { w -> e.rows.any { it == w } } || com.swordfish.lemuroid.app.flint.ui.RowFocus.last.let { it in e.rows && n != null }
                if (!known) bad += "${e.title}: on $f, last ${com.swordfish.lemuroid.app.flint.ui.RowFocus.last}"
                else if (n!!.boundsInWindow.height < n.size.height - 1.5f) bad += "${e.title}: cut off, ${n.boundsInWindow} of ${n.size}"
                if (flint(a).dialog != null) { flint(a).dialog = null; frames(8) }
                flint(a).back()
                frames(4)
                if (flint(a).current is Screen.Settings) flint(a).back()
                frames(4)
            }
            assertTrue(bad.joinToString("\n"), bad.isEmpty())
        })

    @Test fun everyResultOnItsRow() = everyResult(0)

    @Test fun theWeeklyBackupOnItsRow() =
        real("", MainActivity::class.java, prepare = {
            seedLibrary()
            controllerInUse(true)
            FlintPrefs.setSuiteFolder(app, android.net.Uri.fromFile(java.io.File(app.filesDir, "weekly/Hearth").apply { mkdirs() }).toString())
        }, after = listOf(
            { a -> flint(a).open(Screen.Settings(SettingsPage.SEARCH)) },
            { a -> openSetting(flint(a), settingsEntries.single { it.title == "Weekly backup" }) },
            { a -> assertEquals("Weekly backup", focused(a).firstOrNull()); inView(a, "Weekly backup") },
        ))

    @Test fun everyOtherResultOnItsRow() = everyResult(1)

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun everyResultOnAPhoneSideways() = everyResult(1)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun everyResultUpright() = everyResult(0)

    /** What the searches say without a result. */
    @Test fun nothingFound() =
        lib({ it.open(Screen.Search) }, listOf(
            { a -> press(a, "z"); frames(4); press(a, "z") },
            { a -> assertTrue("" + onScreen(a), onScreen(a).containsAll(listOf("Nothing found", "No game has \"zz\" in its name."))); flint(a).back(); flint(a).open(Screen.Settings(SettingsPage.SEARCH)) },
            { a -> press(a, "z"); frames(4); press(a, "z") },
            { a -> assertTrue("" + onScreen(a), onScreen(a).containsAll(listOf("Nothing found", "No setting matches \"zz\"."))) },
        ))

    /** On a square screen the results stand below the keys, and down leads to them. */
    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realSearchSquare() =
        real("real_search_square", MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true); it.open(Screen.Search) }, after = listOf(
            { a -> press(a, "s") },
            { a -> key(a, r1) },
            { a ->
                val f = nodes(a, true).last { it.config.getOrNull(SemanticsProperties.Focused) == true }.boundsInWindow
                val q = nodes(a, true).last { "q" in it.said() }.boundsInWindow
                assertTrue("below the keys: $f, $q", f.top > q.bottom)
            },
        ))

    // ---- closing ----

    private val byB: (Activity) -> Unit = { a -> key(a, b) }

    /** Android's back as it comes: pressed and let go. */
    private val byBack: (Activity) -> Unit = { a ->
        val t = android.os.SystemClock.uptimeMillis()
        a.dispatchKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK, 0))
        a.dispatchKeyEvent(KeyEvent(t, t + 40, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK, 0))
    }

    private fun message(a: Activity) = onScreen(a).filter { "to close Cauldron" in it }.joinToString(" ")

    private fun closes(
        first: (Activity) -> Unit,
        second: (Activity) -> Unit,
        says: String,
    ) = lib(null, listOf { a ->
        // something that is being written while Cauldron closes
        var written = false
        flint(a).scope.launch {
            delay(4000)
            written = true
        }
        first(a)
        frames(6)
        assertTrue("\"${message(a)}\" " + hints(a), says in message(a))
        assertFalse("one press closes nothing", a.isFinishing)
        second(a)
        frames(2)
        assertTrue("the second press closes", a.isFinishing)
        frames(80)
        assertTrue("what was being written went on", written)
    })

    @Test fun closingWithB() = closes(byB, byB, "again to close Cauldron")

    @Test fun closingWithBack() = closes(byBack, byBack, "Go back again to close Cauldron")

    @Test fun closingWithBThenBack() = closes(byB, byBack, "again to close Cauldron")

    @Test fun closingWithBackThenB() = closes(byBack, byB, "Go back again to close Cauldron")

    /** Any other press, or a tap, takes the message away, and so do 3 seconds: the next press is a first one again. */
    @Test fun theMessageGoes() =
        lib(null, listOf(byB, byBack).flatMap { go ->
            listOf<(Activity) -> Unit>({ a ->
                listOf<Pair<String, (Activity) -> Unit>>(
                    "another key" to { x -> key(x, KeyEvent.KEYCODE_DPAD_RIGHT) },
                    "a tap" to { x -> tap(x, 640f, 30f) },
                    "3 seconds" to { _ -> frames(54) },
                ).forEach { (what, act) ->
                    go(a)
                    frames(6)
                    assertTrue("$what: the message is there", "to close Cauldron" in message(a) && flint(a).closeHint != null)
                    act(a)
                    frames(8)
                    assertEquals("$what takes it away", null, flint(a).closeHint)
                    assertEquals("$what takes it away", "", message(a))
                    if (flint(a).dialog != null) flint(a).closeAll()
                    go(a)
                    frames(4)
                    assertFalse("$what: the next press is a first one", a.isFinishing)
                    key(a, KeyEvent.KEYCODE_DPAD_LEFT)
                    frames(4)
                }
            })
        })

    /** Back closes a window and leaves a page, one step at a time, before it says anything. */
    @Test fun backGoesOneStep() =
        lib({ it.open(Screen.Settings(SettingsPage.PLAYING)); it.dialog = Dlg.View }, listOf(
            byBack,
            { a -> assertEquals(null, flint(a).dialog); assertEquals(Screen.Settings(SettingsPage.PLAYING), flint(a).current); byBack(a) },
            { a -> assertFalse("" + flint(a).current, flint(a).current == Screen.Settings(SettingsPage.PLAYING)); assertEquals("", message(a)) },
        ))

    // ---- the tour ----

    private val cards = 5

    /** Start ends the tour on every card, also after going back one, and the library behind never opens its menu for it. */
    private fun startEnds(demo: Boolean) =
        real("", MainActivity::class.java, prepare = {
            if (demo) FlintPrefs.p(app).edit().putBoolean("flint_setup_done", true).putBoolean("cauldron_tour_done", true).putBoolean("flint_animations", false).commit() else seedLibrary()
            controllerInUse(true)
        }, after = (0 until cards).flatMap { c ->
            listOf<(Activity) -> Unit>(
                { a -> flint(a).tour = c },
                { a -> key(a, start) },
                { a -> assertEquals("card $c", null, flint(a).tour); assertEquals("card $c: the page got the press", null, flint(a).dialog) },
            ) + if (c == 0) emptyList() else listOf<(Activity) -> Unit>(
                { a -> flint(a).tour = c },
                { a -> key(a, b) },
                { a -> assertEquals("back from card $c", c - 1, flint(a).tour); key(a, start) },
                { a -> assertEquals("back from card $c", null, flint(a).tour); assertEquals("back from card $c: the page got the press", null, flint(a).dialog) },
            )
        })

    @Test fun startEndsTheTour() = startEnds(false)

    @Test fun startEndsTheTourWithoutGames() = startEnds(true)

    /** The hint "Start Skip tour" on every card with a controller, a button only without the hint, never both; the last card with games has neither. */
    private fun skip(
        pad: Boolean,
        demo: Boolean,
    ) = real("", MainActivity::class.java, prepare = {
        if (demo) FlintPrefs.p(app).edit().putBoolean("flint_setup_done", true).putBoolean("cauldron_tour_done", true).putBoolean("flint_animations", false).commit() else seedLibrary()
        controllerInUse(pad)
        com.swordfish.lemuroid.app.flint.LastInput.finger = !pad
    }, after = (0 until cards).flatMap { c ->
        listOf<(Activity) -> Unit>({ a -> flint(a).tour = c }, { a ->
            val hint = "Start, Skip tour" in hints(a)
            val button = nodes(a, true).any { it.config.getOrNull(SemanticsActions.OnClick) != null && it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { t -> t.text == "Skip tour" } || (it.config.getOrNull(SemanticsActions.OnClick) != null && "Skip tour" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()) }
            val last = c == cards - 1 && !demo
            assertFalse("card $c: both", hint && button)
            // on a wide screen the hints are there by touch too: they are touch buttons
            if (pad) assertEquals("card $c, the hint: " + hints(a), !last, hint)
            if (!pad) assertEquals("card $c, the button", !hint && !last, button)
            covered(a, c)
            wholeWords(a, c)
            assertTrue("card $c, with the glass look: " + com.swordfish.lemuroid.app.flint.ui.TestImages.glass, com.swordfish.lemuroid.app.flint.ui.TestImages.glass.isEmpty())
        })
    })

    /** The card stands beside what it points at, never on it, and whole on the screen. */
    private fun covered(
        a: Activity,
        c: Int,
    ) {
        if (c != 1 && c != 2) return
        val target = TourTargets.shown
        assertTrue("card $c points at nothing", target != null)
        val card = nodes(a, true).filter { it.config.getOrNull(SemanticsActions.OnClick) != null || it.config.getOrNull(SemanticsProperties.Text).orEmpty().isNotEmpty() }
            .filter { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text in listOf("Your systems", "A game", "Next") } || "Next" in n.said() }.map { it.boundsInWindow }.filter { it.width > 0 }
        assertTrue("card $c isn't there", card.isNotEmpty())
        val top = card.minOf { it.top } - 16 * unit
        val bottom = card.maxOf { it.bottom } + 12 * unit
        val left = card.minOf { it.left }
        val right = card.maxOf { it.right }
        assertFalse("card $c ($left $top $right $bottom) covers $target", left < target!!.right && right > target.left && top < target.bottom && bottom > target.top)
        val low = a.window.decorView.height - if (showsBar(a)) 52 * unit else 0f
        assertTrue("card $c ($left $top $right $bottom) isn't whole on the screen", left >= 0 && top >= 0 && right <= a.window.decorView.width && bottom <= low)
    }

    /** No button of a card is cut to "…". */
    private fun wholeWords(
        a: Activity,
        c: Int,
    ) = nodes(a, false).filter { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text in listOf("Back", "Next", "Skip tour", "Start playing", "Look for new games", "Make Hearth\u2019s folders") } }.forEach { n ->
        val r = ArrayList<androidx.compose.ui.text.TextLayoutResult>()
        n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(r)
        r.forEach { l -> assertFalse("card $c: ${n.said()} is cut", (0 until l.lineCount).any { l.isLineEllipsized(it) }) }
    }

    private fun showsBar(a: Activity) = "A, Next" in hints(a)

    @Test fun skipWithAController() = skip(pad = true, demo = false)

    @Test fun skipWithAControllerWithoutGames() = skip(pad = true, demo = true)

    @Test fun skipByTouch() = skip(pad = false, demo = false)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun skipOn43() = skip(pad = true, demo = false)

    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun skipOnTheClassic() = skip(pad = true, demo = false)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun skipOnASquareScreen() = skip(pad = true, demo = false)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun skipOn43WithoutGames() = skip(pad = true, demo = true)

    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun skipOnTheClassicWithoutGames() = skip(pad = true, demo = true)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun skipOnASquareScreenWithoutGames() = skip(pad = true, demo = true)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun skipOnASquareScreenByTouch() = skip(pad = false, demo = false)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun skipUpright() = skip(pad = true, demo = false)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun skipUprightByTouch() = skip(pad = false, demo = true)

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun skipSideways() = skip(pad = true, demo = false)

    /**
     * With a finger: nothing behind a tour can be pressed, beside the card, on the lit item and on the dimmed bar; the card's buttons and the
     * tour's own hints work.
     */
    private fun byFinger(
        pad: Boolean,
        demo: Boolean = false,
    ) = real("", MainActivity::class.java, prepare = {
        if (demo) FlintPrefs.p(app).edit().putBoolean("flint_setup_done", true).putBoolean("cauldron_tour_done", true).putBoolean("flint_animations", false).commit() else seedLibrary()
        controllerInUse(pad)
        com.swordfish.lemuroid.app.flint.LastInput.finger = true
    }, after = listOf<(Activity) -> Unit>(
        { a -> flint(a).tour = 2 },
        { a ->
            val T = com.swordfish.lemuroid.app.flint.ui.TestImages
            T.presses = 0
            fun same(what: String) {
                assertEquals("$what: the card stays", 2, flint(a).tour)
                assertEquals("$what: nothing opens", null, flint(a).dialog)
                assertEquals("$what: and no other screen", com.swordfish.lemuroid.app.flint.Screen.Library, flint(a).current)
                assertEquals("$what: nothing is pressed", 0, T.presses)
            }
            val lit = TourTargets.shown!!
            repeat(2) { finger(a, lit.center.x, lit.center.y) }
            same("the lit item")
            val w = a.window.decorView.width.toFloat()
            val h = a.window.decorView.height.toFloat()
            finger(a, w - 30 * unit, 30 * unit)
            same("the header")
            finger(a, 20 * unit, h * 0.7f)
            same("beside the card")
            if (!showsBar(a)) listOf(0.2f, 0.5f, 0.8f).forEach { x ->
                finger(a, w * x, h - 40 * unit)
                same("the bar under it")
            }
        },
        { a -> finger(a, button(a, "Next").center.x, button(a, "Next").center.y); assertEquals("Next", 3, flint(a).tour) },
        { a -> finger(a, button(a, "Back").center.x, button(a, "Back").center.y); assertEquals("Back", 2, flint(a).tour) },
        { a ->
            val at = if (showsBar(a)) hint(a, "Start, Skip tour") else button(a, "Skip tour")
            finger(a, at.center.x, at.center.y)
            assertEquals("Skip tour", null, flint(a).tour)
            assertEquals("and the page got nothing", null, flint(a).dialog)
        },
    ))

    /** A button of the card, not the hint with the same word. */
    private fun button(
        a: Activity,
        name: String,
    ) = nodes(a, true).first { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == name } }.boundsInWindow

    @Test fun nothingBehindTheTour() = byFinger(pad = true)

    @Test fun nothingBehindTheTourWithoutGames() = byFinger(pad = true, demo = true)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun nothingBehindTheTourOn43() = byFinger(pad = true)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun nothingBehindTheTourSquare() = byFinger(pad = false)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun nothingBehindTheTourUpright() = byFinger(pad = false)

    /** The card about a game, where there is little room beside it. */
    private fun gameCard(name: String) =
        real(name, MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            it.tour = 2
        })

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realTour343() = gameCard("real_tour_3_43")

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realTour3Square() = gameCard("real_tour_3_square")

    /** Without a controller the words are longer and there is "Skip tour" too. */
    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realTour3SquareFinger() =
        real("real_tour_3_square_finger", MainActivity::class.java, prepare = { seedLibrary() }, then = {
            com.swordfish.lemuroid.app.flint.LastInput.finger = true
            it.tour = 2
        })

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realTour3SquareDemo() =
        real("real_tour_3_square_demo", MainActivity::class.java, prepare = {
            FlintPrefs.p(app).edit().putBoolean("flint_setup_done", true).putBoolean("cauldron_tour_done", true).putBoolean("flint_animations", false).commit()
        }, then = {
            controllerInUse(true)
            it.tour = 2
        })

    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun realTour5ClassicDemo() =
        real("real_tour_5_classic_demo", MainActivity::class.java, prepare = {
            FlintPrefs.p(app).edit().putBoolean("flint_setup_done", true).putBoolean("cauldron_tour_done", true).putBoolean("flint_animations", false).commit()
        }, then = {
            controllerInUse(true)
            it.tour = 4
        })

    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun realTour3Classic() = gameCard("real_tour_3_classic")

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realTour3Upright() = gameCard("real_tour_3_upright")

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realTour3Sideways() = gameCard("real_tour_3_sideways")

    // ---- the setup ----

    /** Before the button is learned the card asks for it; the window that waits says what to do, and Cancel changes nothing. */
    @Test fun theCardOfTheConfirmButton() {
        setupShot("", 0, controller = true, after = listOf(
            { a -> assertTrue("" + onScreen(a), "Press here, then press the button you use to confirm" in onScreen(a)); press(a, "Confirm button") },
            { a -> val d = flint(a).dialog as Dlg.Info; assertEquals(listOf("Press the button you use to confirm", "Then choose the letter on it.", "Cancel"), listOf(d.title, d.body, d.close)); assertTrue("Cancel" in onScreen(a)); press(a, "Cancel") },
            { a -> assertEquals(null, flint(a).dialog); assertTrue("" + onScreen(a), "Press here, then press the button you use to confirm" in onScreen(a)) },
        ))
    }

    /** Learned: the card says the printed letter in words. In the question the letter in use is the chosen one. */
    private fun learned(
        name: String,
        code: Int,
        now: Int,
        letter: String,
    ) = setupShot(name, 0, controller = true, after = listOf(
        { a -> press(a, "Confirm button") },
        { _ -> com.swordfish.lemuroid.app.flint.ConfirmLearn.onKey!!.invoke(code) },
        { a ->
            val d = flint(a).dialog as Dlg.Pick
            assertEquals(listOf("A", "B"), d.options)
            assertEquals("the one in use", now, d.index)
            press(a, letter)
        },
        { a ->
            assertEquals(null, flint(a).dialog)
            assertTrue("" + onScreen(a), "$letter confirms. Press to change" in onScreen(a))
            // the short message "Confirm button set" goes first
            flint(a).toast = null
        },
    ))

    @Test fun realSetupConfirmLearned() = learned("real_setup_confirm_learned", KeyEvent.KEYCODE_BUTTON_A, 0, "A")

    @Test fun theLetterThatIsPrinted() = learned("", KeyEvent.KEYCODE_BUTTON_B, 1, "B")

    /** A message stands 12 above the setup's large buttons, the one for closing too. */
    private fun messageOver(
        name: String,
        pad: Boolean,
    ) = setupShot(name, 0, controller = pad, after = listOf(
        { a -> if (!pad) com.swordfish.lemuroid.app.flint.LastInput.finger = true; flint(a).closeHintMs = 600_000; flint(a).backOrClose(byController = pad) },
        { a ->
            val words = nodes(a, false).filter { n -> n.said().any { "to close Cauldron" in it } }.maxOf { it.boundsInWindow.bottom }
            val button = com.swordfish.lemuroid.app.flint.ui.SetupButtonsAt.top!!
            assertTrue("above the buttons: $words, $button", words < button)
            assertTrue("and close to them: ${(button - words) / unit}", (button - words) / unit in 12f..30f)
        },
    ))

    @Test fun realSetupMessage() = messageOver("real_setup_message", true)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun setupMessageOn43() = messageOver("", true)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun setupMessageSquare() = messageOver("", true)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realSetupMessageUpright() = messageOver("real_setup_message_upright", false)

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun setupMessageSideways() = messageOver("", false)
}
