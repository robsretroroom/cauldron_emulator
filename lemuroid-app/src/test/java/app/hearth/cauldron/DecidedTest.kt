package app.hearth.cauldron

import android.app.Activity
import android.view.KeyEvent
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.LastInput
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.flint.Updates
import com.swordfish.lemuroid.app.flint.ui.BarAt
import com.swordfish.lemuroid.app.flint.ui.SettingsPage
import com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity
import com.swordfish.lemuroid.app.mobile.feature.main.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What was decided for kit 43, with the pictures of the screens that have none elsewhere, in every shape. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = com.swordfish.lemuroid.app.LemuroidApplication::class)
class DecidedTest : FirelightShots() {
    private val game get() = sampleGame("Super Metroid")

    private fun empty() {
        FlintPrefs.p(app).edit().putBoolean("flint_setup_done", true).putBoolean("cauldron_tour_done", true).putBoolean("flint_animations", false).commit()
    }

    private fun box(
        a: Activity,
        word: String,
    ) = nodes(a, false).first { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == word } }.boundsInWindow

    // ---- a value on a bar ----

    private val blur = Dlg.Slider("Background blur", 0, 30, 12, "") {}

    private fun slider(name: String) =
        real(name, MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true); it.open(Screen.Settings(SettingsPage.LOOK)); it.dialog = blur }, after = listOf { a ->
            assertTrue("" + onScreen(a), onScreen(a).containsAll(listOf("Background blur", "12", "Cancel", "Done")))
            assertTrue("the hints: " + hints(a), hints(a).containsAll(listOf("A, Done", "B, Cancel")))
        })

    @Test fun realSlider() = slider("real_slider")

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realSlider43() = slider("real_slider_43")

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realSliderSquare() = slider("real_slider_square")

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realSliderUpright() = slider("real_slider_upright")

    /** Right and left change it at once; B brings the old value back; Done keeps the new one; a finger changes it and is no Done. */
    @Test fun theSlider() {
        var now = 40
        var kept: Int? = null
        fun d() = Dlg.Slider("Sound volume", 0, 100, 40, "%", 5, onMove = { now = it }, onCancel = { now = 40 }) { kept = it }
        real("", MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true); it.dialog = d() }, after = listOf(
            { a -> key(a, KeyEvent.KEYCODE_DPAD_RIGHT) },
            { a -> assertEquals("heard at once", 45, now); assertTrue("45%" in onScreen(a)); key(a, KeyEvent.KEYCODE_BUTTON_B) },
            { a -> assertEquals(null, flint(a).dialog); assertEquals("B: as it was", 40, now); assertEquals(null, kept); flint(a).dialog = d() },
            { a -> key(a, KeyEvent.KEYCODE_DPAD_LEFT) },
            { a -> assertEquals(35, now); press(a, "Done") },
            { a -> assertEquals(null, flint(a).dialog); assertEquals(35, kept); kept = null; flint(a).dialog = d() },
            { a ->
                val bar = nodes(a, true).first { it.config.getOrNull(SemanticsActions.SetProgress) != null }.boundsInWindow
                finger(a, bar.left + bar.width * 0.75f, bar.center.y)
                assertTrue("a finger moves it: $now", now in 70..95)
                finger(a, bar.right - 12 * unit, bar.center.y)
                assertTrue("and beside the bar it is no Done", flint(a).dialog is Dlg.Slider)
                // a tap beside the window
                finger(a, 20 * unit, 90 * unit)
                assertEquals(null, flint(a).dialog)
                assertEquals("the old value again", 40, now)
                assertEquals(null, kept)
            },
        ))
    }

    // ---- the page after a crash ----

    private fun crash(name: String) = crashPage(name)

    @Test fun aGoesBackAfterACrash() = crashPage("", KeyEvent.KEYCODE_BUTTON_A)

    @Test fun bGoesBackAfterACrash() = crashPage("", KeyEvent.KEYCODE_BUTTON_B)

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realCrashPhoneSideways() = crash("real_crash_phone_sideways")

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realCrashSquare() = crash("real_crash_square")

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realCrash43() = crash("real_crash_43")

    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun realCrashClassic() = crash("real_crash_classic")

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realCrashUpright() = crash("real_crash_upright")

    // ---- the library without games ----

    private fun without(
        name: String,
        folder: Boolean,
    ) = real(name, MainActivity::class.java, prepare = {
        empty()
        com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper.getLegacySharedPreferences(app).edit().also { e ->
            val k = app.getString(com.swordfish.lemuroid.lib.R.string.pref_key_extenral_folder)
            if (folder) e.putString(k, "content://com.android.externalstorage.documents/tree/primary%3AHearth%2FRoms") else e.remove(k)
        }.commit()
        controllerInUse(true)
    }, after = listOf { a ->
        val all = listOf("Choose a folder", "Use Hearth's folders", "Look for new games", "Choose another folder")
        val want = if (folder) listOf("Look for new games", "Choose another folder") else listOf("Choose a folder", "Use Hearth's folders")
        assertEquals(want.toSet(), nodes(a, true).filter { it.config.getOrNull(SemanticsActions.OnClick) != null }.flatMap { it.said() }.filter { it in all }.toSet())
        assertTrue("the focus: " + focused(a), want[0] in focused(a))
    })

    @Test fun realEmpty() = without("real_empty", false)

    @Test fun realEmptyFolder() = without("real_empty_folder", true)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realEmpty43() = without("real_empty_43", false)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realEmptySquare() = without("real_empty_square", true)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realEmptyUpright() = without("real_empty_upright", true)

    // ---- where the library opens ----

    /** The list view opens every tab on its first row, also while the old tab's games are still there; the grid on the game played last. */
    @Test fun everyTabOpensOnItsFirst() =
        real("", MainActivity::class.java, prepare = { seedLibrary(); FlintPrefs.setGridView(app, false); controllerInUse(true) }, after = (1..8).flatMap { n ->
            listOf<(Activity) -> Unit>(
                { a -> key(a, if (n % 3 == 0) KeyEvent.KEYCODE_BUTTON_L1 else KeyEvent.KEYCODE_BUTTON_R1) },
                { a ->
                    val rows = nodes(a, true).filter { r -> r.config.getOrNull(SemanticsActions.OnLongClick) != null && generateSequence(r.parent) { it.parent }.any { it.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null } }.sortedBy { it.positionInWindow.y }
                    assertTrue("turn $n: no games", rows.isNotEmpty())
                    assertTrue("turn $n: the first row ${rows[0].said()}, the focus " + focused(a), focused(a).isNotEmpty() && focused(a)[0] in rows[0].said())
                },
            )
        })

    // ---- the search on low screens ----

    private fun threeResults(name: String) =
        real(name, MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true); it.open(Screen.Search) }, after = listOf(
            { a -> press(a, "s") },
            { a ->
                val rows = nodes(a, true).filter { r -> r.config.getOrNull(SemanticsActions.OnLongClick) != null }.sortedBy { it.positionInWindow.y }
                assertTrue("only ${rows.size}", rows.size >= 3)
                rows.take(3).forEach { r ->
                    assertEquals("${r.said()} is cut", r.size.height.toFloat(), r.boundsInWindow.height, 1.5f)
                    assertTrue("${r.said()} is ${r.size.height / unit} high", r.size.height / unit <= 52.5f)
                }
                key(a, KeyEvent.KEYCODE_BUTTON_R1)
            },
        ))

    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun threeResultsOnTheClassic() = threeResults("")

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun threeResultsSquare() = threeResults("")

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realSearchPhoneSideways() =
        real("real_search_phone_sideways", MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true); it.open(Screen.Search) }, after = listOf({ a -> press(a, "s") }, { a -> key(a, KeyEvent.KEYCODE_BUTTON_R1) }))

    // ---- a game's page ----

    private fun page(
        name: String,
        title: String = "Super Metroid",
    ) = gamePage(name, title, pad = true)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realGamePageScreen43() = page("real_game_page_screen_43")

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realGamePageScreen43NoArt() = page("real_game_page_screen_43_no_art", "Mega Man X")

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realGamePageSquare() = page("real_game_page_square")

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realGamePageSquareNoArt() = page("real_game_page_square_no_art", "Mega Man X")

    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun realGamePageClassic() = page("real_game_page_classic")

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realGamePagePhoneSideways() = page("real_game_page_phone_sideways")

    // ---- covers ----

    /** The star, and "Last played" on the cover of the last game: on every cover but the one whose name lies over it. */
    @Test fun realRecentMarks() =
        real("real_recent_marks", MainActivity::class.java, prepare = { seedLibrary(mixed = true); FlintPrefs.setLastTab(app, "recent") }, then = { controllerInUse(true) }, after = listOf(
            { a -> assertFalse("the name lies over it", "Last played" in onScreen(a)); key(a, KeyEvent.KEYCODE_DPAD_RIGHT) },
            { a -> assertTrue("" + onScreen(a), "Last played" in onScreen(a)) },
        ))

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realLibrarySquare() = real("real_library_square", MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true) })

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realLibraryScreen43() = real("real_library_screen_43", MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true) })

    // ---- the tour without games ----

    private fun demo(
        name: String,
        card: Int,
        pad: Boolean = true,
    ) = real(name, MainActivity::class.java, prepare = { empty() }, then = {
        if (pad) controllerInUse(true) else LastInput.finger = true
        it.tour = card
    })

    @Test fun realTourDemo() = demo("real_tour_2_demo", 1)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realTourDemo43() = demo("real_tour_3_43_demo", 2)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realTourDemoUpright() = demo("real_tour_3_upright_demo", 2, pad = false)

    // ---- the setup's first step with Hearth ----

    private fun welcome(name: String) =
        setupShot(name, 0, hearth = true, controller = true, after = listOf { a ->
            val w = onScreen(a)
            assertTrue("" + w, w.containsAll(listOf("Match Hearth", "Theme, accent colour and sound volume come from Hearth", "Use Hearth's button layout", "Connect Hearth's folder", "Next")))
            val next = nodes(a, true).first { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && "Next" in n.said() }
            assertEquals("Next is whole", next.size.height.toFloat(), next.boundsInWindow.height, 1.5f)
            assertTrue("the title too", box(a, "Welcome to Cauldron").height > 10 * unit)
            // nothing of the step is cut by its edge, the last line neither
            if (name == "real_setup_hearth_43") {
                val cut = nodes(a, false).filter { n -> n.config.getOrNull(SemanticsProperties.Text) != null && n.boundsInWindow.height < n.size.height - 1.5f }
                assertEquals(emptyList<String>(), cut.map { "" + it.said() })
            }
        })

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realSetupHearth43() = welcome("real_setup_hearth_43")

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realSetupHearthSquare() = welcome("real_setup_hearth_square")

    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun realSetupHearthClassic() = welcome("real_setup_hearth_classic")

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realSetupHearthUpright() = welcome("real_setup_hearth_upright")

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realSetupHearthPhoneSideways() = welcome("real_setup_hearth_phone_sideways")

    // ---- the Start menu ----

    private fun menu(name: String) = real(name, MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true); it.dialog = Dlg.StartMenu })

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realStartMenuSquare() = menu("real_start_menu_square")

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realStartMenuPhoneSideways() = menu("real_start_menu_phone_sideways")

    // ---- messages ----

    /** 12 above whatever bar is there: the hints, or the large touch buttons on a phone. */
    private fun message(
        name: String,
        pad: Boolean,
        text: String,
        ok: Boolean?,
    ) = real(name, MainActivity::class.java, prepare = { seedLibrary() }, then = {
        if (pad) controllerInUse(true) else LastInput.finger = true
        it.say(text, 600_000, ok)
    }, after = listOf { a ->
        val words = box(a, text)
        val bar = BarAt.top!!
        assertTrue("above the bar: ${words.bottom}, $bar", words.bottom < bar)
        assertTrue("and close to it: ${(bar - words.bottom) / unit}", (bar - words.bottom) / unit in 12f..34f)
    })

    @Test fun realMessageDone() = message("real_message_done", true, "Backed up settings and 3 pictures to the Hearth folder", true)

    @Test fun realMessageFailed() = message("real_message_failed", true, "The Hearth folder is out of reach. Is its SD card in?", false)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realMessageUpright() = message("real_message_upright", false, "Backed up settings, keys and 12 pictures. 3 pictures could not be copied", false)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun messageSquare() = message("", true, "Key saved. For its covers make SteamGridDB the preferred source", true)

    /** Every message in the source fits: no longer than the longest that has a picture on a phone. */
    @Test fun messagesAreShort() {
        val bad = ArrayList<String>()
        java.io.File("src/main/java/com/swordfish/lemuroid/app").walkTopDown().filter { it.extension == "kt" }.forEach { f ->
            Regex("\\bsay\\(\"([^\"$]+)\"").findAll(f.readText()).forEach { m -> if (m.groupValues[1].length > 76) bad += f.name + ": " + m.groupValues[1] }
        }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    // ---- an update that loads ----

    private val release = Updates.Release("9.9.9", "https://example.org/a.apk", "https://example.org/a.apk.sha256", "https://example.org", true, "- One\n- Two\n- Three")

    /** A press on its row, and on Update, only says how far it is: no window, no second download. */
    @Test fun stillDownloading() =
        real("", MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            it.update = release
            it.updating = true
            it.updateProgress = 0.52f
            it.open(Screen.Settings(SettingsPage.SYSTEM))
        }, after = listOf(
            { a -> press(a, "Version 9.9.9 is available") },
            { a ->
                assertEquals("no window", null, flint(a).dialog)
                flint(a).toast = null
                flint(a).installUpdate()
                assertEquals("Still downloading, 52%", flint(a).toast)
                assertEquals("nothing started anew", 0.52f, flint(a).updateProgress)
                assertEquals(null, flint(a).dialog)
            },
        ))

    /** "Install apps" allowed in Android: back in Cauldron the update goes on by itself. Not allowed: it doesn't ask again by itself. */
    @Test fun goesOnAfterTheSetting() =
        real("", MainActivity::class.java, prepare = { seedLibrary() }, then = { it.update = release }, after = listOf { a ->
            val st = flint(a)
            val pm = org.robolectric.Shadows.shadowOf(app.packageManager)
            pm.setCanRequestPackageInstalls(false)
            st.installUpdate()
            val d = st.dialog as Dlg.Confirm
            assertFalse("nothing is loaded yet", st.updating)
            st.dialog = null
            d.onYes()
            st.cameBack()
            assertFalse("not allowed: nothing", st.updating)
            assertEquals(null, st.dialog)
            st.installUpdate()
            (st.dialog as Dlg.Confirm).let { st.dialog = null; it.onYes() }
            pm.setCanRequestPackageInstalls(true)
            st.cameBack()
            assertTrue("it loads", st.updating)
        })

    // ---- B always goes back ----

    /** Also while artwork is searched: the message for closing comes at once, and the search goes on. It can be stopped in the menu. */
    @Test fun bDoesNotStopTheSearch() =
        real("", MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            com.swordfish.lemuroid.app.flint.FlintState::class.java.getDeclaredField("scrapeJob").apply { isAccessible = true }.set(it, kotlinx.coroutines.Job())
            it.activity = "Artwork 3 of 20"
        }, after = listOf(
            { a ->
                frames(8)
                assertTrue("its sign: " + onScreen(a), "Artwork 3 of 20" in onScreen(a))
                flint(a).closeHintMs = 600_000
                assertFalse(flint(a).backOrClose(byController = true))
                assertEquals("the message", true, flint(a).closeHint)
                assertTrue("the search goes on", flint(a).scraping())
                flint(a).dropCloseHint()
                flint(a).dialog = Dlg.StartMenu
            },
            { a -> press(a, "Stop getting artwork") },
            { a -> assertFalse("stopped", flint(a).scraping()); assertEquals(null, flint(a).activity) },
        ))

    // ---- restoring asks ----

    @Test fun realRestoreAsks() = restoreAsks("real_restore_asks")

    private fun restoreAsks(name: String) =
        real(name, MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            it.open(Screen.Settings(SettingsPage.SYSTEM))
            it.dialog = it.asksToRestore("of 24 December 2026") { throw AssertionError("not without asking") }
        }, after = listOf { a -> assertTrue("" + focused(a), "Cancel" in focused(a)) })

    /** The settings ask too, whatever file it is. */
    @Test fun restoringFromAFileAsks() =
        real("", MainActivity::class.java, prepare = { seedLibrary() }, after = listOf(
            { a ->
                flint(a).pickDocument = { it(android.net.Uri.parse("content://nowhere/a.json")) }
                flint(a).restore()
            },
            { a -> assertEquals("Restore the backup you picked?", (flint(a).dialog as Dlg.Confirm).title) },
        ))

    // ---- windows and tips ----

    private fun window(
        name: String,
        d: () -> Dlg,
    ) = real(name, MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true); it.dialog = d() })

    @Test fun realContinue() = window("real_continue") { Dlg.Resume(game, System.currentTimeMillis() - 2 * 3_600_000L) }

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realContinueUpright() = window("real_continue_upright") { Dlg.Resume(game, System.currentTimeMillis() - 2 * 3_600_000L) }

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realReplacePlatformsSquare() = window("real_replace_platforms_square") { Dlg.ReplacePlatforms(2, false) }

    private fun tip(
        name: String,
        pad: Boolean,
    ) = real(name, MainActivity::class.java, prepare = {
        seedLibrary()
        FlintPrefs.p(app).edit().putBoolean("cauldron_tip_art", false).putBoolean("cauldron_tip_bios", true).also { e -> listOf("SteamGridDB", "TheGamesDB").forEach { e.remove("flint_key_$it") } }.commit()
    }, then = { if (pad) controllerInUse(true) else LastInput.finger = true }, after = listOf { a ->
        assertTrue("" + onScreen(a), "Better covers and backgrounds" in onScreen(a))
        assertTrue("with the glass look: " + com.swordfish.lemuroid.app.flint.ui.TestImages.glass, com.swordfish.lemuroid.app.flint.ui.TestImages.glass.isEmpty())
        // the card's lower edge: 12 of its own air below the buttons, then 12 to the bar
        val later = nodes(a, true).first { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && "Later" in n.said() }.boundsInWindow
        val words = box(a, "Later")
        val inside = (BarAt.top!! - maxOf(later.bottom, words.bottom)) / unit
        assertTrue("$inside above the bar", inside in 23f..38f)
    })

    @Test fun realTip() = tip("real_tip", true)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realTipUpright() = tip("real_tip_upright", false)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realTip43() = tip("real_tip_43", true)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realContinue43() = window("real_continue_43") { Dlg.Resume(game, System.currentTimeMillis() - 2 * 3_600_000L) }

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realTipSquare() = tip("real_tip_square", true)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realContinueSquare() = window("real_continue_square") { Dlg.Resume(game, System.currentTimeMillis() - 2 * 3_600_000L) }

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realReplacePlatforms43() = window("real_replace_platforms_43") { Dlg.ReplacePlatforms(2, false) }

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realReplacePlatformsUpright() = window("real_replace_platforms_upright") { Dlg.ReplacePlatforms(2, false) }

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realRestoreAsks43() = restoreAsks("real_restore_asks_43")

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realRestoreAsksSquare() = restoreAsks("real_restore_asks_square")

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realRestoreAsksUpright() = restoreAsks("real_restore_asks_upright")

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realTipPhoneSideways() = tip("real_tip_phone_sideways", true)

    // ---- messages that say something worked or failed ----

    /** Each has its ember or its coal: [ok] is given wherever the words say so. */
    @Test fun everyMessageHasItsEmber() {
        val bad = ArrayList<String>()
        var seen = 0
        val told = Regex("(?i)could not|did not|can't be|cannot|out of reach|no browser|backed up|\\bsaved\\b|restored|deleted|updated|is ready|created|took over|connected|copied|added to|took|\\bset\\b|reset")
        java.io.File("src/main/java/com/swordfish/lemuroid/app").walkTopDown().filter { it.extension == "kt" }.forEach { f ->
            val s = f.readText()
            Regex("(?<!fun )\\b(say|showToast)\\(").findAll(s).forEach { m ->
                var i = m.range.last + 1
                var open = 1
                while (open > 0) {
                    if (s[i] == '(') open++ else if (s[i] == ')') open--
                    i++
                }
                val call = s.substring(m.range.first, i)
                val words = Regex("\"([^\"]*)\"").findAll(call).joinToString(" ") { it.groupValues[1] }
                if (told.containsMatchIn(words)) {
                    seen++
                    if ("ok =" !in call && !Regex(", (ok|false|true)\\)$").containsMatchIn(call)) bad += f.name + ": " + call.take(140)
                }
            }
        }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
        assertTrue("$seen messages", seen >= 30)
    }

    /** "Back up saves now" without the folder in reach: a coal. */
    @Test fun savesOutOfReach() =
        real("", MainActivity::class.java, prepare = { seedLibrary(); FlintPrefs.p(app).edit().putString("flint_suite_folder", "content://nowhere/tree/x").commit() }, then = { it.backUpSaves() }, after = listOf { a ->
            val st = flint(a)
            if (st.toast == "Could not reach the Hearth folder") assertEquals(false, st.toastOk) else assertTrue("" + st.toast, st.toast == null || st.toastOk != true)
        })

    // ---- the pause menu in the other shapes ----

    private fun at43(a: Activity) = listOf("Fast forward" to "On", "Sound" to "On", "Show frame rate" to "Off", "Touch controls" to "Auto", "Picture" to "Shader: Default", "Controller" to "None connected", "Core options" to "Snes9x").map { (n, v) ->
        nodes(a, true).first { r -> r.config.getOrNull(SemanticsActions.OnClick) != null && n in r.said() && v in r.said() }
    }

    /** On a large 4:3 screen (1024 x 768; on a handheld's 960 x 720 the menu scrolls) "This game" is one column: all seven above the bar with nothing to scroll, names and values whole, and the focus goes there and back. */
    @Config(qualifiers = "w1024dp-h768dp-land-mdpi")
    @Test fun thisGameOn43() =
        real("", GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots(); controllerInUse(true) }, intent = { pauseIntent() }, onActivity = { await(it, "Slot 2") }, after = listOf(
            { a ->
                val rows = at43(a)
                val bar = nodes(a, false).first { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == "Resume" } && n.boundsInWindow.top > a.window.decorView.height * 0.8f }.boundsInWindow.top
                rows.forEach { r ->
                    assertEquals("${r.said()} is cut", r.size.height.toFloat(), r.boundsInWindow.height, 1.5f)
                    assertTrue("${r.said()} under the bar", r.boundsInWindow.bottom < bar)
                    assertEquals("one column", rows[0].boundsInWindow.left, r.boundsInWindow.left, 1f)
                }
                rows.zipWithNext().forEach { (x, y) -> assertEquals("4 apart", 4f, (y.boundsInWindow.top - x.boundsInWindow.bottom) / unit, 1f) }
                nodes(a, false).filter { n -> n.config.getOrNull(SemanticsProperties.Text) != null && rows.any { it.boundsInWindow.contains(n.boundsInWindow.center) } }.forEach { n ->
                    val out = ArrayList<androidx.compose.ui.text.TextLayoutResult>()
                    n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out)
                    out.forEach { t -> assertFalse("${n.said()} is cut", (0 until t.lineCount).any { t.isLineEllipsized(it) }) }
                }
                nodes(a, false).mapNotNull { it.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) }.forEach { assertEquals("nothing scrolls", 0f, it.maxValue(), 0.5f) }
                key(a, KeyEvent.KEYCODE_DPAD_DOWN)
            },
            { a -> assertTrue("" + focused(a), "Slot 1" in focused(a)); key(a, KeyEvent.KEYCODE_DPAD_RIGHT) },
            { a -> assertTrue("" + focused(a), "Slot 2" in focused(a)); key(a, KeyEvent.KEYCODE_DPAD_RIGHT) },
            { a ->
                assertTrue("into the column: " + focused(a), at43(a).any { focused(a).firstOrNull() in it.said() })
                key(a, KeyEvent.KEYCODE_DPAD_LEFT)
            },
            { a -> assertTrue("and back: " + focused(a), focused(a).any { it.startsWith("Slot ") }) },
        ))

    /** A square screen, scrolled down to "This game". */
    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realPauseSquareThisGame() =
        real("real_pause_square_this_game", GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots(); controllerInUse(true) }, intent = { pauseIntent() }, onActivity = { await(it, "Slot 2") },
            keys = List(7) { KeyEvent.KEYCODE_DPAD_DOWN }, after = listOf { a -> assertTrue("" + focused(a), "Core options" in focused(a)) })

    private fun slow(name: String) =
        real(name, GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots(); controllerInUse(true); gameIsSlow(true) }, intent = { pauseIntent() }, onActivity = { await(it, "Slot 2") }, after = listOf { a ->
            assertTrue("" + onScreen(a), onScreen(a).containsAll(listOf("This game runs slowly with Snes9x", "Not for this game")))
            assertTrue("with the glass look: " + com.swordfish.lemuroid.app.flint.ui.TestImages.glass, "Not for this game" !in com.swordfish.lemuroid.app.flint.ui.TestImages.glass)
        })

    @Test fun realPauseTip() = slow("real_pause_tip")

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realPauseTip43() = slow("real_pause_tip_43")

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realPauseTipSquare() = slow("real_pause_tip_square")

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realPauseTipUpright() = slow("real_pause_tip_upright")

    private fun pause(name: String) = real(name, GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots() }, intent = { pauseIntent() }, then = null)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realPause43() = pause("real_pause_43")

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realPauseSquare() = pause("real_pause_square")

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realPauseUpright() = pause("real_pause_upright")
}
