package app.hearth.cauldron

import android.app.Activity
import android.view.KeyEvent
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.swordfish.lemuroid.app.flint.Backup
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.FlintState
import com.swordfish.lemuroid.app.flint.GameStarting
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.flint.ui.SettingsPage
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSettingWords
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireStill
import com.swordfish.lemuroid.app.flint.ui.firelight.FireTestStill
import com.swordfish.lemuroid.app.flint.ui.isList
import com.swordfish.lemuroid.app.mobile.feature.main.MainActivity
import com.swordfish.lemuroid.lib.library.CoreID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What came with the round 0.3.0-rc32: see-through menus, the bar behind a window, one press in one app, the sign for running work, a whole row of pictures. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = com.swordfish.lemuroid.app.LemuroidApplication::class)
class Round32Test : FirelightShots() {
    private val b = KeyEvent.KEYCODE_BUTTON_B

    private fun shot(
        name: String,
        theme: Int = FlintPrefs.THEME_DARK,
        pad: Boolean = true,
        prepare: () -> Unit = {},
        vararg after: (Activity) -> Unit,
    ) = real(name, MainActivity::class.java, prepare = { seedLibrary(theme = theme); prepare() }, then = { if (pad) controllerInUse(true) }, after = after.toList())

    // ---- see-through menus ----

    private fun picture(a: Activity): android.graphics.Bitmap {
        val v = a.window.decorView
        val bmp = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(bmp))
        return bmp
    }

    /** [open] over the library with the switch on. */
    private fun glass(
        name: String,
        theme: Int = FlintPrefs.THEME_DARK,
        open: (FlintState) -> Dlg,
    ) = shot(name, theme, prepare = { FlintPrefs.setSeeThrough(app, true) }, after = arrayOf(
        { a -> FireStill.test = FireTestStill(picture(a)); flint(a).dialog = open(flint(a)) },
        { a -> assertTrue(flint(a).dialog != null) },
    ))

    private val sort = { _: FlintState -> Dlg.Pick("Sort by", listOf("A to Z", "Last played", "Most played"), 0) {} }

    @Test fun realGlassHowItPlays() = glass("real_glass_how_it_plays") { Dlg.HowItPlays(sampleGame("Super Metroid")) }

    @Test fun realGlassSortByLight() = glass("real_glass_sort_by_light", FlintPrefs.THEME_LIGHT, sort)

    @Test fun realGlassView() = glass("real_glass_view") { Dlg.View }

    @Test fun realGlassStartAmoled() = glass("real_glass_start_amoled", FlintPrefs.THEME_AMOLED) { Dlg.StartMenu }

    @Test fun realGlassSortByAmoled() = glass("real_glass_sort_by_amoled", FlintPrefs.THEME_AMOLED, sort)

    @Test fun realGlassQuestion() = glass("real_glass_question") { Dlg.Confirm("Reset all touch layouts?", "Every system and game goes back to the default layout.", "Reset", danger = true) {} }

    /** Only a list to choose one thing from is see-through: not what restores or replaces, and not the question for a letter. */
    @Test fun whatIsSolid() =
        shot("", after = arrayOf({ a ->
            val st = flint(a)
            val game = sampleGame("Super Metroid")
            listOf(Dlg.HowItPlays(game), Dlg.ArtworkAndName(game), sort(st)).forEach { assertTrue("" + it, it.isList()) }
            listOf(
                Dlg.Covers(game), Dlg.Keys(), Dlg.Info("a", "b"), Dlg.Confirm("a", "b", "c") {}, Dlg.Resume(game, 0L), Dlg.Replace(), Dlg.ReplacePlatforms(2, false), Dlg.Work,
                Dlg.Notifications {}, Dlg.Text("a", "b") {},
            ).forEach { assertFalse("" + it, it.isList()) }
            st.askAgain("Super Metroid") {}
            assertEquals("Download again", (st.dialog as Dlg.Pick).title)
            assertFalse("Download again is solid", st.dialog!!.isList())
            st.dialog = null
            st.askConfirmButton {}
            com.swordfish.lemuroid.app.flint.ConfirmLearn.onKey!!.invoke(KeyEvent.KEYCODE_BUTTON_A)
            assertEquals("Which letter is on that button?", (st.dialog as Dlg.Pick).title)
            assertFalse("the letter's question is solid", st.dialog!!.isList())
        }))

    /** The glass shows the page, never the window that was open before: one still from the first window to the last, also past a solid one. */
    @Config(shadows = [NoPixelCopy::class])
    @Test fun theStillIsThePages() =
        shot("", prepare = { FlintPrefs.setSeeThrough(app, true) }, after = arrayOf({ a ->
            FireStill.test = null
            val stills = com.swordfish.lemuroid.app.flint.ui.firelight.FireStills
            val st = flint(a)
            val list = Dlg.ArtworkAndName(sampleGame("Super Metroid"))
            val before = stills.taken
            st.dialog = list
            frames(12)
            assertEquals("one for the list", before + 1, stills.taken)
            st.openOver(Dlg.Covers(list.game), list)
            frames(20)
            assertTrue("" + st.dialog, st.dialog is Dlg.Covers)
            st.dialog = null
            frames(12)
            assertEquals(list, st.dialog)
            assertEquals("no other after the solid window", before + 1, stills.taken)
            st.closeAll()
            frames(12)
            st.dialog = list
            frames(12)
            assertEquals("a new one the next time", before + 2, stills.taken)
        }))

    /** Off at first, right below the theme, turned by a press; in the search, and in the backup like the others. */
    @Test fun theSwitch() =
        real("real_see_through_on", MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true); it.open(Screen.Settings(SettingsPage.LOOK)) }, after = listOf(
            { a ->
                assertFalse("off at first", FlintPrefs.seeThrough(app))
                val all = nodes(a, true).filter { it.config.getOrNull(SemanticsActions.OnClick) != null }
                fun top(w: String) = all.first { w in it.said() }.positionInWindow.y
                val at = top(FireSettingWords.SEE_THROUGH)
                assertTrue("right below the theme", at > top("Follow system") && at - top("Follow system") < 80 * unit)
                assertTrue(FireSettingWords.SEE_THROUGH_SUB in onScreen(a))
                repeat(4) { key(a, KeyEvent.KEYCODE_DPAD_DOWN); frames(8) }
                assertTrue("" + focused(a), FireSettingWords.SEE_THROUGH in focused(a))
                press(a, FireSettingWords.SEE_THROUGH)
            },
            { a ->
                assertTrue("on", FlintPrefs.seeThrough(app))
                assertTrue(com.swordfish.lemuroid.app.flint.ui.settingsEntries.any { it.title == FireSettingWords.SEE_THROUGH })
                val saved = Backup.write(app, emptyList())
                FlintPrefs.setSeeThrough(app, false)
                assertTrue("it is in the backup", saved.getJSONObject("settings").getBoolean("cauldron_see_through"))
                // a backup from before the switch leaves it as it is, as every setting it doesn't name
                val old = org.json.JSONObject(saved.toString()).apply { getJSONObject("settings").remove("cauldron_see_through") }
                Backup.readSettings(app, old)
                assertFalse("an older backup doesn't turn it on", FlintPrefs.seeThrough(app))
                Backup.readSettings(app, saved)
                assertTrue("and this one does", FlintPrefs.seeThrough(app))
            },
        ))

    @Test fun theSwitchOnAmoled() =
        real("", MainActivity::class.java, prepare = { seedLibrary(theme = FlintPrefs.THEME_AMOLED) }, then = { it.open(Screen.Settings(SettingsPage.LOOK)) }, after = listOf({ a ->
            assertTrue("" + onScreen(a), FireSettingWords.SEE_THROUGH_AMOLED in onScreen(a))
            press(a, FireSettingWords.SEE_THROUGH)
        }, { assertTrue("it can still be used", FlintPrefs.seeThrough(app)) }))

    // ---- the bar behind a window ----

    /** The dimmed layer covers the bar too: the ground at its left is as much darker as the page above it, and the page's button is gone. */
    @Test fun theBarIsDimmedToo() =
        shot("", after = arrayOf({ a ->
            val h = a.window.decorView.height
            val x = (6 * unit).toInt()
            val ys = listOf(h - (40 * unit).toInt(), h - (76 * unit).toInt())

            fun bright(p: android.graphics.Bitmap) = ys.map { y -> p.getPixel(x, y).let { android.graphics.Color.red(it) + android.graphics.Color.green(it) + android.graphics.Color.blue(it) } }
            val page = bright(picture(a))
            val random = nodes(a, true).any { "Random" in it.said() }
            assertTrue("the page's button", random)
            flint(a).dialog = Dlg.Confirm("A question", "Yes or no", "Yes") {}
            frames(16)
            val open = bright(picture(a))
            val share = open.zip(page).map { (o, p) -> o / p.toFloat() }
            println("BAR $page $open")
            assertTrue("both are dimmed: $share", share.all { it < 0.75f })
            assertEquals("evenly: $share", share[0], share[1], 0.08f)
            assertFalse("the page's button isn't there", nodes(a, true).any { "Random" in it.said() })
            // a finger beside the hints does nothing, one on the page closes the window
            finger(a, 20 * unit, h - 20 * unit)
            assertTrue("still open", flint(a).dialog != null)
            finger(a, 20 * unit, 200 * unit)
            assertEquals("closed", null, flint(a).dialog)
            frames(16)
            assertTrue("back again", nodes(a, true).any { "Random" in it.said() })
        }))

    // ---- one press in one app ----

    private fun send(
        a: Activity,
        action: Int,
        code: Int = b,
        flags: Int = 0,
    ) {
        val t = android.os.SystemClock.uptimeMillis()
        a.dispatchKeyEvent(KeyEvent(t, t, action, code, 0, 0, 0, 0, flags))
        frames(6)
    }

    @Test fun aPressCountsOnlyWhereItBegan() =
        shot("", after = arrayOf({ a ->
            val st = flint(a)
            val page = Screen.Settings(SettingsPage.LOOK)

            fun open() {
                st.open(page)
                frames(12)
                assertEquals(page, st.current)
            }
            open()
            send(a, KeyEvent.ACTION_UP)
            assertEquals("let go here, pressed elsewhere", page, st.current)
            send(a, KeyEvent.ACTION_DOWN)
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            // gone to the back and in front again, as Android tells it
            val life = (a as androidx.activity.ComponentActivity).lifecycle as androidx.lifecycle.LifecycleRegistry
            listOf(androidx.lifecycle.Lifecycle.Event.ON_PAUSE, androidx.lifecycle.Lifecycle.Event.ON_STOP, androidx.lifecycle.Lifecycle.Event.ON_START, androidx.lifecycle.Lifecycle.Event.ON_RESUME).forEach { life.handleLifecycleEvent(it) }
            frames(6)
            send(a, KeyEvent.ACTION_UP)
            assertEquals("pressed here, gone to the back meanwhile", page, st.current)
            send(a, KeyEvent.ACTION_DOWN)
            send(a, KeyEvent.ACTION_UP, flags = KeyEvent.FLAG_CANCELED)
            assertEquals("Android canceled it", page, st.current)
            send(a, KeyEvent.ACTION_DOWN)
            assertEquals("not when it goes down", page, st.current)
            send(a, KeyEvent.ACTION_UP)
            assertTrue("a whole press goes back: " + st.current, st.current != page)
            open()
            send(a, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK)
            send(a, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK)
            assertTrue("Android's own back too", st.current != page)
        }))

    // ---- the sign for running work ----

    private fun sign(a: Activity) = nodes(a, true).filter { n -> n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { it in signs } }

    private val signs = listOf("Artwork 48 of 112", "Artwork 112 of 112", "Updating cores", "Looking for new games", "Downloading", "Downloading 43%")

    /** Where everything is that isn't the sign: nothing may move when work begins and ends. */
    private fun places(a: Activity) =
        nodes(a, true).filter { n -> n.said().isNotEmpty() && n.said().none { it in signs } && n.boundsInWindow.height > 0 && n.boundsInWindow.width > 0 }.map { it.said().first() to it.positionInWindow }

    private fun work(
        name: String,
        pad: Boolean = true,
        theme: Int = FlintPrefs.THEME_DARK,
        screen: Screen? = null,
        over: Dlg? = null,
        start: (FlintState) -> Unit = { it.activity = "Artwork and details 48 of 112" },
    ) = shot(name, theme, pad, after = arrayOf(
        { a -> if (screen != null) flint(a).open(screen) },
        { a ->
            val before = places(a)
            val focus = focusedName(a)
            start(flint(a))
            frames(2)
            assertEquals("none for the first 0.3 seconds", 0, sign(a).size)
            frames(12)
            val s = sign(a)
            assertEquals("one sign: " + onScreen(a), 1, s.size)
            val box = s[0].boundsInWindow
            assertTrue("in the header: $box", box.width > 0 && box.bottom <= (if (pad) 60 else 110) * unit)
            assertTrue("no focus stop", s[0].config.getOrNull(SemanticsProperties.Focused) == null)
            assertEquals("the focus stays", focus, focusedName(a))
            // the quiet word beside a title gives way to the sign, nothing else
            val quiet = setOf("Settings", "Platform settings")
            assertEquals("nothing moves", before.filter { it.first !in quiet }, places(a).filter { it.first !in quiet })
            if (over != null) flint(a).dialog = over
        },
    ))

    @Test fun realWorkLibrary() = work("real_work_library")

    @Test fun realWorkLibraryNoNumber() = work("real_work_library_no_number") { it.updatingCores = true }

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realWorkLibrary43() = work("real_work_library_43", theme = FlintPrefs.THEME_LIGHT)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realWorkLibrarySquare() = work("real_work_library_square")

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realWorkLibraryUpright() = work("real_work_library_upright", pad = false)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realWorkLibraryUprightPad() = work("real_work_library_upright_pad")

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realWorkLibrarySideways() = work("real_work_library_sideways")

    /** 3:2, and as wide as a Retroid Pocket G2: there the tabs leave less room. */
    @Config(qualifiers = "w720dp-h480dp-land-mdpi")
    @Test fun realWorkLibrary32() = work("real_work_library_32")

    @Config(qualifiers = "w853dp-h480dp-land-mdpi")
    @Test fun realWorkLibraryG2() = work("real_work_library_g2")

    /**
     * Over tabs: when work begins and ends nothing in the header changes by a single pixel but the sign itself, with the first, a middle and the
     * last tab open. A finger on the sign opens its window, also on the battery where only the ember stands, and its area lies on no tab and no button.
     */
    private fun besideTabs(
        tab: String,
        pad: Boolean,
        number: Boolean = true,
    ) = shot("", pad = pad, prepare = {
        com.swordfish.lemuroid.app.flint.Collections.create(app, "Evenings")
        FlintPrefs.p(app).edit().putString("flint_last_tab", tab).commit()
    }, after = arrayOf({ a ->
        val st = flint(a)
        val upright = a.window.decorView.height > a.window.decorView.width
        val how = "$tab, controller $pad"
        val before = places(a)
        val focus = focusedName(a)
        val page = picture(a)
        if (number) st.activity = "Artwork 48 of 112" else st.updatingCores = true
        frames(16)
        val s = sign(a).single()
        val box = s.boundsInWindow
        assertEquals("$how: nothing moves", before, places(a))
        assertEquals("$how: the focus stays", focus, focusedName(a))
        val busy = picture(a)
        val out = ArrayList<Pair<Int, Int>>()
        for (y in 0 until (130 * unit).toInt()) for (x in 0 until page.width) {
            if (page.getPixel(x, y) != busy.getPixel(x, y) && (x < box.left - 2 || x > box.right + 2 || y < box.top - 8 * unit || y > box.bottom + 8 * unit)) out += x to y
        }
        assertTrue("$how: something beside the sign changed: " + out.take(5), out.isEmpty())
        if (upright) assertTrue("$how: in the strip at the top: $box", box.top <= 1 && box.bottom <= 30 * unit)
        // what a finger can press in the header: none of it lies under the sign
        val others = nodes(a, true).filter { it.id != s.id && it.config.getOrNull(SemanticsActions.OnClick) != null && it.boundsInWindow.top < 110 * unit && it.boundsInWindow.width > 0 }
        others.forEach { n -> assertFalse("$how: over ${n.said()}: $box, ${n.boundsInWindow}", n.boundsInWindow.overlaps(box.deflate(0.5f))) }
        finger(a, minOf(box.left + 24 * unit, box.center.x), box.center.y)
        frames(12)
        assertEquals("$how: a finger on the ember", Dlg.Work, st.dialog)
        st.dialog = null
        frames(12)
        val battery = nodes(a, false).first { "82%" in it.said() }.boundsInWindow
        if (box.right >= battery.right) {
            finger(a, battery.center.x, battery.center.y)
            frames(12)
            assertEquals("$how: a finger on the battery", Dlg.Work, st.dialog)
            st.dialog = null
            frames(12)
        } else {
            assertFalse("$how: an ember alone has the battery too", upright)
        }
        st.activity = null
        st.updatingCores = false
        frames(16)
        assertEquals("$how: no sign any more", 0, sign(a).size)
        assertEquals("$how: and nothing has moved", before, places(a))
    }))

    @Test fun firstTab() = besideTabs("fav", true)

    @Test fun lastTab() = besideTabs("PSX", true)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun firstTabUpright() = besideTabs("fav", false)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun middleTabUpright() = besideTabs("SNES", false, number = false)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun lastTabUpright() = besideTabs("PSX", false)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun firstTabUprightPad() = besideTabs("fav", true)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun middleTabUprightPad() = besideTabs("SNES", true)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun lastTabUprightPad() = besideTabs("PSX", true)

    @Config(qualifiers = "w720dp-h480dp-land-mdpi")
    @Test fun firstTab32() = besideTabs("fav", true)

    @Config(qualifiers = "w720dp-h480dp-land-mdpi")
    @Test fun middleTab32() = besideTabs("SNES", false)

    @Config(qualifiers = "w720dp-h480dp-land-mdpi")
    @Test fun lastTab32() = besideTabs("PSX", true)

    @Config(qualifiers = "w853dp-h480dp-land-mdpi")
    @Test fun firstTabG2() = besideTabs("fav", false)

    @Config(qualifiers = "w853dp-h480dp-land-mdpi")
    @Test fun middleTabG2() = besideTabs("SNES", true, number = false)

    @Config(qualifiers = "w853dp-h480dp-land-mdpi")
    @Test fun lastTabG2() = besideTabs("PSX", true)

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun lastTabSideways() = besideTabs("PSX", false)

    /** The phone's letters 1.3 times as large. */
    private fun large(run: () -> Unit) {
        org.robolectric.RuntimeEnvironment.setFontScale(1.3f)
        try { run() } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f) }
    }

    @Test fun realWorkLibraryLarge() = large { work("real_work_library_large") }

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realWorkLibrary43Large() = large { work("real_work_library_43_large") }

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realWorkLibrarySquareLarge() = large { work("real_work_library_square_large") }

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realWorkLibrarySidewaysLarge() = large { work("real_work_library_sideways_large") }

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realWorkLibraryUprightLarge() = large { work("real_work_library_upright_large", pad = false) }

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun lastTabUprightLarge() = large { besideTabs("PSX", true) }

    @Config(qualifiers = "w720dp-h480dp-land-mdpi")
    @Test fun lastTab32Large() = large { besideTabs("PSX", true) }

    @Test fun realWorkSettings() = work("real_work_settings", screen = Screen.Settings(SettingsPage.ARTWORK)) { it.activity = "Artwork 112 of 112" }

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realWorkSettings43() = work("real_work_settings_43", screen = Screen.Settings(SettingsPage.LOOK))

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realWorkSettingsSquare() = work("real_work_settings_square", screen = Screen.Settings(SettingsPage.ARTWORK)) { it.updatingCores = true }

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realWorkSettingsUpright() = work("real_work_settings_upright", pad = false, screen = Screen.Settings(SettingsPage.CONTROLS))

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realWorkSettingsSideways() = work("real_work_settings_sideways", screen = Screen.Settings(SettingsPage.CONTROLS))

    @Test fun realWorkSystemPage() = work("real_work_system_page", screen = Screen.SystemPage(com.swordfish.lemuroid.lib.library.MetaSystemID.SNES.name))

    @Test fun realWorkUnderAWindow() = work("real_work_under_a_window", over = Dlg.Confirm("Reset all touch layouts?", "Every system and game goes back to the default layout.", "Reset", danger = true) {})

    /** On the sharp picture of a game's page it has the clock's ground. */
    @Test fun realWorkGamePage() =
        shot("real_work_game_page", after = arrayOf(
            { a -> flint(a).open(Screen.GamePage(sampleId("Super Metroid"))) },
            { a -> flint(a).activity = "Artwork 48 of 112"; frames(14); assertEquals(1, sign(a).size) },
        ))

    /** A tap on the sign opens the window; while it is open there is no sign; Close keeps the work going, Stop ends it; done, the window closes by itself. */
    @Test fun realWorkWindow() =
        shot("real_work_window", after = arrayOf(
            { a ->
                val st = flint(a)
                st.activity = "Artwork and details 48 of 112"
                frames(14)
                sign(a).single().boundsInWindow.center.let { finger(a, it.x, it.y) }
                frames(16)
                assertEquals(Dlg.Work, st.dialog)
                assertEquals("no sign meanwhile", 0, sign(a).size)
                assertTrue("" + onScreen(a), onScreen(a).containsAll(listOf("Artwork and details", "48 of 112 games", "Stop", "Close")))
                assertEquals(listOf("A, Select", "B, Back"), hints(a))
                fun left(w: String) = nodes(a, true).last { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && n.said() == listOf(w) }.boundsInWindow
                assertTrue("Stop stands first", left("Stop").right < left("Close").left)
                assertTrue("the focus is on Close: " + focused(a), "Close" in focused(a))
                key(a, b)
                frames(16)
                assertEquals("B closes it", null, st.dialog)
                assertTrue("and stops nothing", st.activity != null)
                st.dialog = Dlg.Work
                frames(16)
                st.activity = null
                frames(16)
                assertEquals("done", null, st.dialog)
                st.activity = "Artwork 3 of 20"
                frames(14)
                st.dialog = Dlg.Work
                frames(16)
                press(a, "Stop")
                frames(16)
                assertEquals("stopped", null, st.activity)
                assertEquals(0, sign(a).size)
                st.updatingCores = true
                st.dialog = Dlg.Work
                frames(16)
                assertFalse("what can't be stopped has no Stop: " + onScreen(a), "Stop" in onScreen(a))
                assertEquals(listOf("A, Close"), hints(a))
                st.updatingCores = false
                frames(16)
                st.activity = "Artwork and details 48 of 112"
                frames(14)
                st.dialog = Dlg.Work
            },
        ))

    private fun window(name: String, pad: Boolean = true) = shot(name, pad = pad, after = arrayOf({ a ->
        flint(a).activity = "Artwork and details 48 of 112"
        frames(14)
        flint(a).dialog = Dlg.Work
    }))

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realWorkWindow43() = window("real_work_window_43")

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realWorkWindowSquareLarge() = large { window("real_work_window_square_large") }

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realWorkWindowSidewaysLarge() = large { window("real_work_window_sideways_large") }

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realWorkWindowUpright() = window("real_work_window_upright", pad = false)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realWorkWindowUprightLarge() = large { window("real_work_window_upright_large", pad = false) }

    @Test fun whereThereIsNoSign() =
        shot("", after = arrayOf({ a ->
            val st = flint(a)
            st.activity = "Artwork 48 of 112"
            frames(14)
            assertEquals(1, sign(a).size)
            GameStarting.begin()
            frames(6)
            assertEquals("a game starts", 0, sign(a).size)
            GameStarting.end()
            frames(6)
            assertEquals(1, sign(a).size)
            st.open(Screen.Setup)
            frames(16)
            assertEquals("in the setup", 0, sign(a).size)
        }))

    /** A core's download: in its row while "Cores and BIOS" is open, the sign on every other page, its row again afterwards, and never twice. */
    @Test fun aCoresDownload() =
        shot("", after = arrayOf({ a ->
            val st = flint(a)
            st.open(Screen.Settings(SettingsPage.CORES))
            frames(20)
            val core = CoreID.SNES9X
            st.coreLoading = core
            st.coreShare = 0.43f
            await(a, "43%")
            frames(14)
            assertEquals("its row shows it", 0, sign(a).size)
            st.open(Screen.Settings(SettingsPage.LOOK))
            frames(20)
            assertEquals("the sign everywhere else: " + onScreen(a), 1, sign(a).size)
            var asked = 0
            st.downloadCore(core) { asked++ }
            Thread.sleep(200)
            frames(14)
            assertEquals("not a second time", 0, asked)
            assertTrue("" + onScreen(a), "Still downloading, 43%" in onScreen(a))
            st.open(Screen.Settings(SettingsPage.CORES))
            await(a, "43%")
            frames(14)
            assertEquals("back in its row", 0, sign(a).size)
            st.coreLoading = null
            frames(14)
            assertEquals(0, sign(a).size)
        }))

    // ---- a whole row of pictures ----

    /** The pictures of the open tab; the tabs themselves are lower. */
    private fun tilesOf(a: Activity): List<SemanticsNode> =
        nodes(a, true).filter { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && n.size.height > 42 * unit && n.said().none { it.startsWith("Artwork for") } && n.said().any { Regex("In use|Picture set before|Picture \\d+|Cover|Wide cover|Background|Logo").matches(it) } }

    /** On every tab up to [last]: the first row of pictures whole, with room for the edge of its focus, above the buttons. The picture is the last tab's. */
    private fun pictures(
        name: String,
        last: Int,
        pad: Boolean = true,
        theme: Int = FlintPrefs.THEME_DARK,
    ) {
        val bad = ArrayList<String>()
        shot(name, theme, pad, prepare = { coverList() }, after = arrayOf({ a ->
            flint(a).dialog = Dlg.Covers(sampleGame("Super Metroid"))
            frames(20)
            (0..last).forEach { tab ->
                if (tab > 0) key(a, KeyEvent.KEYCODE_BUTTON_R1)
                Thread.sleep(250)
                frames(20)
                val all = tilesOf(a)
                if (all.isEmpty()) {
                    bad += "tab $tab: no pictures: " + onScreen(a)
                    return@forEach
                }
                // in "In use" the pictures of a row stand on one line, everywhere else they begin on one
                val row = all.filter { n -> if (tab == 0) kotlin.math.abs(n.positionInWindow.y + n.size.height - all[0].positionInWindow.y - all[0].size.height) < 3 else n.positionInWindow.y < all.minOf { it.positionInWindow.y } + 2 }
                val done = nodes(a, true).last { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && "Done" in n.said() }.boundsInWindow
                row.forEach { n ->
                    if (n.boundsInWindow.height < n.size.height - 1.5f) bad += "tab $tab: ${n.said()} isn't whole: ${n.boundsInWindow} of ${n.size}"
                    if (n.boundsInWindow.bottom > done.top - 10 * unit) bad += "tab $tab: ${n.said()} too near the buttons: ${n.boundsInWindow.bottom}, ${done.top}"
                }
            }
        }))
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    @Test fun realPicturesCover() = pictures("real_pictures_cover", 1)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realPicturesCover43() = pictures("real_pictures_cover_43", 1)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realPicturesCoverSquare() = pictures("real_pictures_cover_square", 1, theme = FlintPrefs.THEME_LIGHT)

    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun realPicturesCoverClassic() = pictures("real_pictures_cover_classic", 1)

    @Config(qualifiers = "w720dp-h480dp-land-mdpi")
    @Test fun realPicturesCover32() = pictures("real_pictures_cover_32", 1)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realPicturesCoverUpright() = pictures("real_pictures_cover_upright", 1, pad = false)

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realPicturesCoverSideways() = pictures("real_pictures_cover_sideways", 1)

    @Test fun realPicturesLogo() = pictures("real_pictures_logo", 4)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realPicturesLogo43() = pictures("real_pictures_logo_43", 4)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realPicturesLogoSquare() = pictures("real_pictures_logo_square", 4, theme = FlintPrefs.THEME_LIGHT)

    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun realPicturesLogoClassic() = pictures("real_pictures_logo_classic", 4)

    @Config(qualifiers = "w720dp-h480dp-land-mdpi")
    @Test fun realPicturesLogo32() = pictures("real_pictures_logo_32", 4)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realPicturesLogoUpright() = pictures("real_pictures_logo_upright", 4, pad = false)

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realPicturesLogoSideways() = pictures("real_pictures_logo_sideways", 4)

    // ---- the library on 4:3 ----

    /** About a quarter of the next covers shows below "Continue", and its words are whole. */
    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun theNextCoversShow() =
        shot("", after = arrayOf({ a ->
            val bar = nodes(a, true).first { "A, Play" in it.said() }.boundsInWindow.center.y - FireSpec.BAR.value / 2 * unit
            val covers = nodes(a, true).filter { n -> n.config.getOrNull(SemanticsActions.OnLongClick) != null && n.size.height > 60 * unit }
            val tops = covers.map { it.positionInWindow.y }.distinct().sorted()
            assertTrue("two rows: $tops", tops.size >= 2)
            val next = covers.first { it.positionInWindow.y == tops[1] }
            val share = (bar - next.positionInWindow.y) / next.size.height
            println("NEXT $share of ${next.size}")
            assertTrue("about a quarter: $share", share in 0.2f..0.36f)
            val card = covers.filter { it.positionInWindow.y == tops[0] }.maxByOrNull { it.size.width }!!.boundsInWindow
            listOf("Super Metroid", "Played today").forEach { w ->
                val n = nodes(a, false).first { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { t -> t.text == w } }
                assertTrue("$w is whole in its card", n.boundsInWindow.bottom <= card.bottom && n.boundsInWindow.height >= n.size.height - 1)
            }
        }))
}
