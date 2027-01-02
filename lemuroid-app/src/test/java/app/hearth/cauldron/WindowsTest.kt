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

/**
 * The guide's two tests of every app, and the one of "About this setting": every window opens on the smallest screens with every
 * button at its full height, every list that scrolls has a fade, and every text of the About panel is shown to its end.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = com.swordfish.lemuroid.app.LemuroidApplication::class)
class WindowsTest : FirelightShots() {
    // ---- what is on the screen ----

    /** What is wrong with the button [name], or null. */
    private fun wrong(
        a: Activity,
        name: String,
    ): String? {
        // the key in the hint bar has its letter beside the word; a button has only its name
        val n = nodes(a, true).lastOrNull { it.config.getOrNull(SemanticsActions.OnClick) != null && ((it.said().distinct().size == 1 && if (name.endsWith("(")) it.said()[0].startsWith(name) else it.said().distinct() == listOf(name)) || it.config.getOrNull(SemanticsActions.OnClick)?.label == name) } ?: return "is not there"
        val seen = n.boundsInWindow
        val high = n.size.height / unit
        return when {
            high < 39.5f -> "is only $high high"
            seen.height < n.size.height - 1.5f || seen.width < n.size.width - 1.5f -> "is cut off: ${seen.width} x ${seen.height} of ${n.size}"
            else -> null
        }
    }

    // the middle of the two keys of "L1/R1": each is 40 wide, 4 apart
    private val FIRST = 20
    private val SECOND = 64

    // ---- every window ----

    private class Win(val name: String, val kind: Any, val buttons: List<String>, val open: (FlintState) -> Unit)

    private val long = "Cauldron keeps the saves of this game in the Hearth folder, one file for every slot, and the automatic one from when you last left it. ".repeat(6).trim()
    private val rows = List(24) { "Choice number ${it + 1}" }

    private fun windows(sideways: Boolean): List<Win> {
        val game = sampleGame("Super Metroid")

        fun win(
            name: String,
            d: Dlg,
            vararg buttons: String,
        ) = Win(name, d.javaClass, buttons.toList()) { it.dialog = d }
        return listOf(
            win("a game's sheet", Dlg.Options(game)),
            win("how it plays", Dlg.HowItPlays(game)),
            win("artwork and name", Dlg.ArtworkAndName(game)),
            win("accounts and keys", Dlg.Keys(null), "Close"),
            win("artwork", Dlg.Covers(game), "Done"),
            win("artwork, the covers", Dlg.Covers(game), "Upload my own", "Remove", "Done"),
            // sideways the text has a page of its own
            win("a text", Dlg.Text("SteamGridDB key", "0123456789abcdef".repeat(4), long.take(200), key = true) {}, *(if (sideways) arrayOf("Done", "Paste") else arrayOf("Cancel", "Done"))),
            win("a choice", Dlg.Pick("Which core plays these games?", rows, 0, subs = rows.map { "What this choice means, in a line of its own" }) {}),
            win("a question", Dlg.Confirm("Get artwork and details again?", long, "Start", second = "Only for some" to {}) {}, "Cancel", "Only for some", "Start"),
            win("a message", Dlg.Info("Nothing found for this game", long), "Close"),
            win("a button to press", Dlg.Capture("Press a button for Select", long) {}, "Cancel"),
            win("a number", Dlg.Slider("Background blur of the Showcase", 0, 100, 40, "%", 5) {}, "Cancel", "Done"),
            win("the Start menu", Dlg.StartMenu),
            win("go on or start again", Dlg.Resume(game, 1_766_000_000_000L), "Continue", "Start fresh"),
            win("the notification", Dlg.Notifications {}, "Not now", "Continue"),
            win("an update", Dlg.Update(Updates.Release("9.9.9", "https://example.org/a.apk", null, "https://example.org", true, "- $long\n- $long\n- $long")), "Later", "Update"),
            win("what changed", Dlg.Changes, "Close"),
            win("about", Dlg.About, "Close"),
            win("the view", Dlg.View),
            win("replace artwork", Dlg.Replace(), "Cancel", "Choose platforms"),
            win("for which platforms", Dlg.ReplacePlatforms(2, false), "Back", "Done"),
            Win("what goes on", Dlg.Work.javaClass, listOf("Close", "Stop")) { it.activity = "Artwork 48 of 112"; frames(4); it.dialog = Dlg.Work },
            Win("another game is open", LibrarySwitch.javaClass, listOf("Cancel", "Start")) { LibrarySwitch.ask("Donkey Kong Country 2: Diddy's Kong Quest", "The Legend of Zelda: A Link to the Past") {} },
            Win("the open game wasn't saved", LibrarySwitch.javaClass, listOf("Close")) { LibrarySwitch.state.value = StillRunning.Failed("Donkey Kong Country 2: Diddy's Kong Quest") },
        )
    }

    private fun everyWindow(sideways: Boolean) =
        real("", MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true) }, after = listOf { a ->
            Updates.notesForPictures = List(12) { "- $long" }.joinToString("\n")
            val st = flint(a)
            val cm = app.getSystemService(android.content.ClipboardManager::class.java)
            cm.setPrimaryClip(android.content.ClipData.newPlainText("a", "abc"))
            val all = windows(sideways)
            val kinds = Dlg::class.java.declaredClasses.filter { Dlg::class.java.isAssignableFrom(it) }.toSet()
            assertEquals("a window this test doesn't know", emptySet<Any>(), kinds - all.map { it.kind }.toSet())
            val bad = ArrayList<String>()
            all.forEach { w ->
                w.open(st)
                frames(16)
                if (w.name == "artwork, the covers") key(a, android.view.KeyEvent.KEYCODE_BUTTON_R1)
                Thread.sleep(150)
                frames(4)
                w.buttons.forEach { b -> wrong(a, b)?.let { bad += "${w.name}: \"$b\" $it" } }
                if (w.name == "a choice" && "Choice number 1" !in onScreen(a)) bad += "a choice: its rows are not there"
                if (!hasFocus(a)) bad += "${w.name}: nothing has the focus"
                val glass = com.swordfish.lemuroid.app.flint.ui.TestImages.glass
                if (glass.isNotEmpty()) bad += "${w.name}: with the glass look: $glass"
                glass.clear()
                st.dialog = null
                st.activity = null
                LibrarySwitch.state.value = null
                frames(6)
            }
            assertTrue(bad.joinToString("\n"), bad.isEmpty())
        })

    /** An open window has its own hints in the bar, and none of the page's; closed, the page's are back. */
    @Test fun everyWindowHasItsOwnHints() =
        real("", MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true) }, after = listOf { a ->
            val st = flint(a)
            fun bar() = nodes(a, true).flatMap { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }.filter { Regex("(A|B|X|Y|Start|L2 or R2|L1 or R1), .+").matches(it) }.toSet()
            val page = bar()
            assertTrue("the library's own: $page", "X, Options" in page && "Start, Menu" in page)
            val bad = ArrayList<String>()
            windows(true).forEach { w ->
                w.open(st)
                frames(16)
                val want =
                    when (w.name) {
                        // the page's bar stays behind both menus
                        "the Start menu", "a game's sheet" -> page
                        // it stands over the bar
                        "artwork", "artwork, the covers" -> emptySet()
                        "a message", "what changed", "about" -> setOf("A, Close")
                        "a button to press" -> emptySet()
                        "the open game wasn't saved" -> setOf("A, Close")
                        "a number" -> setOf("A, Done", "B, Cancel")
                        "for which platforms" -> setOf("A, Select", "B, Cancel", "Start, Done")
                        // a page of its own, with its own bar
                        "a text" -> null
                        else -> setOf("A, Select", "B, Back")
                    }
                if (want != null && bar() != want) bad += "${w.name}: ${bar()} and not $want"
                st.dialog = null
                st.activity = null
                LibrarySwitch.state.value = null
                frames(6)
                if (bar() != page) bad += "${w.name} closed: ${bar()}"
            }
            assertTrue(bad.joinToString("\n"), bad.isEmpty())
        })

    /** A hint's touch area is as high as the bar: a finger at the very bottom of the screen still presses it, A too. */
    @Test fun hintsAreAsHighAsTheBar() =
        real("", MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(Screen.Settings(SettingsPage.PLAYING)) }, after = listOf { a ->
            val low = a.window.decorView.height - 3f
            // the item with the focus can't be pressed by a key in these tests (TestImages.controller), so this counts the presses
            val T = com.swordfish.lemuroid.app.flint.ui.TestImages
            T.presses = 0
            val row = focused(a)
            assertTrue("a row has the focus", row.isNotEmpty())
            finger(a, hint(a, "A, Select").center.x, low)
            assertEquals("A presses", 1, T.presses)
            assertEquals("and the focus stays where it was", row, focused(a))
            flint(a).dialog = Dlg.Confirm("A question", "Yes or no", "Yes") { throw AssertionError("B is no yes") }
            frames(16)
            finger(a, hint(a, "A, Select").center.x, low)
            assertEquals("A in a window too", 2, T.presses)
            finger(a, hint(a, "B, Back").center.x, low)
            assertEquals("B closes the window", null, flint(a).dialog)
            frames(16)
            finger(a, hint(a, "B, Back").center.x, low)
            assertTrue("B goes back: " + flint(a).current, flint(a).current != Screen.Settings(SettingsPage.PLAYING))
        })

    /** "L1/R1" in a bar the kit draws itself: a finger on the first key does what L1 does (back a page, up in the text), on the second what R1 does. */
    @Test fun tapOnL1R1InSettings() =
        real("", MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(Screen.Settings(SettingsPage.PLAYING)) }, after = listOf { a ->
            val seen = mutableListOf(flint(a).current)
            hint(a, "L1 or R1, Page").let { finger(a, it.left + FIRST * unit, it.center.y) }
            seen += flint(a).current
            hint(a, "L1 or R1, Page").let { finger(a, it.left + SECOND * unit, it.center.y) }
            seen += flint(a).current
            assertTrue("L1 goes to another page: $seen", seen[1] != seen[0])
            assertEquals("and R1 back again: $seen", seen[0], seen[2])
        })

    @Test fun tapOnL1R1InTheLicences() =
        real("", MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(Screen.Licences) }, after = listOf { a ->
            // the text of the licence is the one that scrolls by a multiple of pixels, the list counts otherwise
            fun down() = nodes(a, false).mapNotNull { it.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) }.maxOf { it.value() }
            assertEquals("at the top", 0f, down())
            hint(a, "L1 or R1, Scroll").let { finger(a, it.left + SECOND * unit, it.center.y) }
            frames(16)
            val once = down()
            assertTrue("R1 scrolls the text down: $once", once > 0f)
            hint(a, "L1 or R1, Scroll").let { finger(a, it.left + FIRST * unit, it.center.y) }
            frames(16)
            assertTrue("and L1 up again: $once, " + down(), down() < once)
        })

    @Test fun tapOnL1R1InThePauseMenu() =
        real("", GameMenuActivity::class.java, prepare = { seedLibrary() }, intent = { pauseIntent() }, after = listOf { a ->
            val nav = a.javaClass.getDeclaredField("flintNav").apply { isAccessible = true }.get(a) as GameMenuNav
            nav.tab = 0
            nav.page = "settings"
            frames(16)
            hint(a, "L1 or R1, Page").let { finger(a, it.left + SECOND * unit, it.center.y) }
            assertEquals("R1: the next page", 1, nav.tab)
            frames(16)
            hint(a, "L1 or R1, Page").let { finger(a, it.left + FIRST * unit, it.center.y) }
            assertEquals("L1: the page before", 0, nav.tab)
        })

    /** The question before an update that has no backup (the card is out): the focus is on "Not now", and that only closes it. */
    @Test fun realUpdateWithoutBackup() =
        real("real_update_without_backup", MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            it.open(Screen.Settings(SettingsPage.SYSTEM))
        }, after = listOf(
            { a -> flint(a).dialog = flint(a).withoutBackup("The Hearth folder can't be reached, so Cauldron could not make a backup first. Is its SD card out?") { throw AssertionError("not without asking") } },
            { a -> assertTrue("" + focused(a), "Not now" in focused(a)) },
        ))

    /** Held upright with a camera in the display, as Android reports it: the strip as high as the cutout, the header right below, the room only once. */
    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realCameraUpright() {
        val high = 48
        real("real_camera_upright", MainActivity::class.java, prepare = { seedLibrary() }, onActivity = { a ->
            val decor = a.window.decorView
            val hole = android.graphics.Rect(decor.width / 2 - 16, 0, decor.width / 2 + 16, high)
            val cutout = android.view.DisplayCutout(android.graphics.Insets.of(0, high, 0, 0), null, hole, null, null)
            // what the window hands to its views from now on, as on a phone with a camera in the display
            val root = decor.rootView.parent
            val insets = root.javaClass.getDeclaredField("mInsetsController").apply { isAccessible = true }.get(root)
            val state = insets.javaClass.getDeclaredField("mState").apply { isAccessible = true }.get(insets)
            state.javaClass.getMethod("setDisplayCutout", android.view.DisplayCutout::class.java).invoke(state, cutout)
            // the room it takes, which Android tells apart from the hole itself
            val type = android.view.WindowInsets.Type.displayCutout()
            val room = state.javaClass.getMethod("getOrCreateSource", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType).invoke(state, type, type)
            room.javaClass.getMethod("setFrame", android.graphics.Rect::class.java).invoke(room, android.graphics.Rect(0, 0, decor.width, high))
            room.javaClass.getMethod("setVisible", Boolean::class.javaPrimitiveType).invoke(room, true)
            root.javaClass.getDeclaredField("mLastWindowInsets").apply { isAccessible = true }.set(root, null)
            // Android's own round to every view, which doesn't come by itself here
            decor.dispatchApplyWindowInsets(decor.rootWindowInsets)
            decor.requestLayout()
        }, after = listOf { a ->
            assertEquals("Android reports it", high, a.window.decorView.rootWindowInsets.displayCutout?.safeInsetTop)
            fun box(word: String) = nodes(a, false).first { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == word } }.boundsInWindow
            assertEquals("the time beside the camera", high / 2f, box("9:41").center.y, 1.5f)
            assertEquals("28 from the side", 28f * unit, box("9:41").left, 1.5f)
            assertEquals("the battery too", a.window.decorView.width - 28f * unit, box("82%").right, 1.5f)
            assertEquals("the header, 56 high, right below it", high + 28f * unit, box("SNES").center.y, 2.5f)
        })
    }

    /** A phone held sideways: the lowest screen there is. */
    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun everyWindowOnAPhoneSideways() = everyWindow(true)

    /** The Retroid Classic: low and narrow. */
    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun everyWindowOnTheClassic() = everyWindow(true)

    /** A phone held upright: the narrowest. */
    @Config(qualifiers = "w360dp-h740dp-port-xhdpi")
    @Test fun everyWindowOnAPhoneUpright() = everyWindow(false)

    /** The windows over the pause menu, which has a card of its own for them. */
    private fun everyWindowInTheGame() =
        real("", GameMenuActivity::class.java, prepare = { seedLibrary() }, intent = { pauseIntent() }, after = listOf { a ->
            val nav = a.javaClass.getDeclaredField("flintNav").apply { isAccessible = true }.get(a) as GameMenuNav
            val bad = ArrayList<String>()
            listOf(
                Dlg.Pick("Which core plays these games?", rows, 0) {} to emptyList<String>(),
                Dlg.Confirm("Delete the save in slot 2?", long, "Delete", danger = true) {} to listOf("Cancel", "Delete"),
                Dlg.Slider("Volume of the game", 0, 100, 40, "%", 5) {} to listOf("Cancel", "Done"),
                Dlg.Capture("Press a button for Select", long) {} to listOf("Cancel"),
            ).forEach { (d, buttons) ->
                nav.pick = d
                frames(16)
                buttons.forEach { b -> wrong(a, b)?.let { bad += "${d.javaClass.simpleName} in the game: \"$b\" $it" } }
                val glass = com.swordfish.lemuroid.app.flint.ui.TestImages.glass
                if (glass.isNotEmpty()) bad += "${d.javaClass.simpleName} in the game, with the glass look: $glass"
                glass.clear()
                nav.pick = null
                frames(6)
            }
            assertTrue(bad.joinToString("\n"), bad.isEmpty())
        })

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun inTheGameOnAPhoneSideways() = everyWindowInTheGame()

    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun inTheGameOnTheClassic() = everyWindowInTheGame()

    // ---- the page for a text ----

    /** The page for a text, held sideways: typed with the controller, with a real keyboard, pasted, and done. */
    @Test fun realTextPage() {
        var got: String? = null
        real("real_text_page", MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            app.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("a", "\uFEFF new-key\n"))
            it.dialog = Dlg.Text("Name of the new collection", "", "A list of your own") { t -> got = t }
        }, after = listOf(
            { a -> assertTrue("the focus starts on Q: " + focused(a), "q" in focused(a)); press(a, "Shift") },
            { a -> press(a, "Q") },
            { a -> assertTrue("Shift is for one key", "q" in onScreen(a)); press(a, "w") },
            { a -> key(a, android.view.KeyEvent.KEYCODE_BUTTON_Y) },
            { a -> key(a, android.view.KeyEvent.KEYCODE_E) },
            { a -> assertTrue("" + onScreen(a), "Qw e" in onScreen(a)); key(a, android.view.KeyEvent.KEYCODE_BUTTON_X) },
            { a -> assertTrue("" + onScreen(a), "Qw " in onScreen(a)); key(a, android.view.KeyEvent.KEYCODE_DEL) },
        ))
        assertEquals("not done yet", null, got)
    }

    @Test fun textPageDone() {
        var got: String? = null
        val steps =
            listOf<(Activity) -> Unit>(
                // a key replaces the old one as a whole
                { a -> press(a, "Paste") },
                { a ->
                    assertTrue("as dots: " + onScreen(a), "\u2022".repeat(7) in onScreen(a))
                    assertFalse("the key itself is nowhere to be seen", onScreen(a).any { "new-key" in it })
                    key(a, android.view.KeyEvent.KEYCODE_BUTTON_START)
                },
                { a ->
                    assertEquals("new-key", got)
                    assertEquals(null, flint(a).dialog)
                    // B leaves everything as it was
                    flint(a).dialog = Dlg.Text("Name of the game", "old", "Empty restores \"Super Metroid\"") { got = it }
                },
                { a -> press(a, "Clear") },
                { a -> key(a, android.view.KeyEvent.KEYCODE_BUTTON_B) },
                { a -> assertEquals(null, flint(a).dialog); assertEquals("new-key", got) },
            )
        real("", MainActivity::class.java, prepare = { seedLibrary() }, then = {
            app.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("a", "\uFEFF new-key\n"))
            it.dialog = Dlg.Text("SteamGridDB key", "old-key", key = true) { t -> got = t }
        }, after = steps)
    }

    /** The same on the narrowest screen held sideways, with a text longer than the field and the longest words. */
    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun realTextPageClassic() =
        real("real_text_page_classic", MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            it.dialog = Dlg.Text("ScreenScraper key", "devid|devpassword|somebody|secret", "A free account at screenscraper.fr, and developer access. Also used for details. Enter devid|devpassword|user|password", key = true) {}
        })
}
