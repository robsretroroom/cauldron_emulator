package app.hearth.cauldron

import androidx.compose.ui.semantics.getOrNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import androidx.compose.foundation.layout.size
import com.swordfish.lemuroid.app.flint.ui.firelight.*
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The setup, the tour, the splash, the updates and the windows. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = android.app.Application::class)
class SetupShotsTest : FirelightShots() {
    // MainActivity is injected by Dagger, so this one test runs with Cauldron's own application instead of the plain one
    // the boards use.
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realStart() = real("real_start", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java)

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

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realStartMenu() =
        real("real_start_menu", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.dialog = com.swordfish.lemuroid.app.flint.Dlg.StartMenu
        })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realConfirm() =
        real("real_confirm", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Confirm("Delete the saves of Super Metroid?", "The auto save and the four save slots go. Progress the game keeps by itself (in-game saves) stays.", "Delete", danger = true) {}
        })

    /** The tour, card 2: the hole around the tabs. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realTour2() =
        real("real_tour_2", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.tour = 1 })

    /** The tour, card 3: the hole around the first game, the card beside it. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realTour3() =
        real("real_tour_3", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.tour = 2 })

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

    /** The splash at its fullest (0.8 s in), as the board "Splash". */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSplash() = cauldronShot("real_splash", 800) { com.swordfish.lemuroid.app.flint.ui.LaunchSplash {} }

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

    /** The setup's first step with Hearth's button layout in use, and no letter from Hearth: Cauldron asks for it itself. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSetupLetter() =
        real("real_setup_letter", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
            val app = org.robolectric.RuntimeEnvironment.getApplication()
            com.swordfish.lemuroid.app.flint.FlintPrefs.p(app).edit().putInt("flint_setup_step", 0).putBoolean("flint_hearth_buttons", true).commit()
            hearthShapes(app, "snes=2:3")
        }, then = { hearthFound() })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareStartMenuDark() = flareScreen("real_flare_start_menu_dark", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_DARK, then = { it.dialog = com.swordfish.lemuroid.app.flint.Dlg.StartMenu })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareStartMenuLight() = flareScreen("real_flare_start_menu_light", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_LIGHT, then = { it.dialog = com.swordfish.lemuroid.app.flint.Dlg.StartMenu })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlareStartMenuAmoled() = flareScreen("real_flare_start_menu_amoled", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_AMOLED, then = { it.dialog = com.swordfish.lemuroid.app.flint.Dlg.StartMenu })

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

    /** The artwork window opens on what the game has. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realArtworkInUse() =
        real("real_artwork_in_use", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Covers(sampleGame("Super Metroid")) })

    /** The same on a phone, two by two. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realArtworkInUseFinger() =
        real("real_artwork_in_use_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Covers(sampleGame("Super Metroid")) })

    /** What changed with more points than fit: they scroll. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realWhatChanged() =
        real("real_what_changed", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SYSTEM)); com.swordfish.lemuroid.app.flint.Updates.notesForPictures = (1..9).joinToString("\n") { n -> "- **Point $n:** something is new in this version, and it is told in one or two sentences so everybody knows what to expect." }; it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Changes })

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

    // ---- rc19 ----

    /** Look, the step before the last, only while Cauldron's look is its own: the heading names the colour with the focus. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSetupLook() = setupShot("real_setup_look", 4, keys = listOf(android.view.KeyEvent.KEYCODE_DPAD_DOWN, android.view.KeyEvent.KEYCODE_DPAD_RIGHT))

    /** Flare chosen: grey surfaces, and the heading says so. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSetupLookFlare() =
        setupShot("real_setup_look_flare", 4, accent = "Flare", after = listOf { a ->
            assertTrue("the focus starts on the theme in use: " + focused(a), "Dark" in focused(a))
            assertTrue("" + onScreen(a), "ACCENT COLOUR  \u00B7  FLARE, WITH GREY SURFACES" in onScreen(a))
        })

    /** On a phone held upright: the themes scroll sideways, the title and the buttons stay. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realSetupLookFinger() = setupShot("real_setup_look_finger", 4)

    /** A setup that was left before the update goes on where it was: the numbers of rc18 still mean the same steps. */
    @Test fun aSetupLeftBeforeTheUpdate() {
        val s = com.swordfish.lemuroid.app.flint.ui.SetupStep
        listOf(false, true).forEach { hearth ->
            assertEquals(listOf("Welcome", "Games", "Artwork", "Done"), (0..3).map { s.of(it, s.shown(hearth)).title })
        }
        assertEquals(listOf("Welcome", "Games", "Artwork", "Look", "Done"), s.shown(false).map { it.title })
        assertEquals(listOf("Welcome", "Games", "Artwork", "Done"), s.shown(true).map { it.title })
        assertEquals("Look", s.of(4, s.shown(false)).title)
        assertEquals("left on Look, and Hearth sets the look now", "Done", s.of(4, s.shown(true)).title)
        assertEquals("a number nobody knows", "Welcome", s.of(9, s.shown(false)).title)
    }

    /** On the step Games with a backup in the Hearth folder: another theme and accent, and Match Hearth on. */
    private fun restoring(
        name: String,
        hearth: Boolean,
        after: List<(android.app.Activity) -> Unit>,
    ) = real(name, com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val dir = java.io.File(app.filesDir, "Hearth/Backups").apply { mkdirs() }
        java.io.File(dir, "cauldron-backup-20261212-0900.json").writeText("""{"flint":1,"settings":{"flint_theme":1,"flint_accent":2,"flint_follow_hearth":true},"games":[]}""")
        com.swordfish.lemuroid.app.flint.FlintPrefs.p(app).edit().putInt("flint_setup_step", 1).commit()
        com.swordfish.lemuroid.app.flint.FlintPrefs.setSuiteFolder(app, android.net.Uri.fromFile(dir.parentFile).toString())
        if (hearth) hearthShapes(app, "snes=2:3", match = false)
    }, then = { if (hearth) hearthFound() }, after = listOf<(android.app.Activity) -> Unit>({ a -> key(a, android.view.KeyEvent.KEYCODE_DPAD_UP) }, { a -> assertTrue("the focus is on the row that is pressed: " + focused(a), "Restore a backup" in focused(a)) }) + after)

    /** Restored without Hearth on the device: the focus goes on to the folder of the games, and Look has the backup's theme and colour. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSetupGamesRestored() =
        restoring("real_setup_games_restored", hearth = false, after = listOf(
            { a -> assertTrue("" + onScreen(a), "STEP 2 OF 5" in onScreen(a)); press(a, "Restore a backup") },
            { a ->
                assertTrue("the focus goes on: " + focused(a), "Use Hearth's folders" in focused(a))
                assertTrue("Hearth is missing, so Look stays", "STEP 2 OF 5" in onScreen(a))
            },
        ))

    /** The same all the way: the focus is never lost, Look shows what the backup brought. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun restoredThenLook() =
        restoring("", hearth = false, after = listOf(
            { a -> press(a, "Restore a backup") },
            { a -> press(a, "Skip") },
            { a -> assertTrue("" + focused(a), focused(a).isNotEmpty()); press(a, "Skip") },
            { a ->
                assertTrue("" + onScreen(a), "Make it yours" in onScreen(a) && "STEP 4 OF 5" in onScreen(a) && "ACCENT COLOUR  \u00B7  BLUE" in onScreen(a))
                assertTrue("the backup's theme: " + focused(a), "Light" in focused(a))
                press(a, "Next")
            },
            { a -> assertTrue("" + onScreen(a), "STEP 5 OF 5" in onScreen(a)); assertTrue(focused(a).isNotEmpty()) },
        ))

    /** Restored with Hearth there: the backup turns Match Hearth on, Look goes, and the count follows at once. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun restoredWithHearth() =
        restoring("", hearth = true, after = listOf(
            { a -> assertTrue("" + onScreen(a), "STEP 2 OF 5" in onScreen(a) && "Look" in onScreen(a)); press(a, "Restore a backup") },
            { a ->
                assertTrue("" + onScreen(a), "STEP 2 OF 4" in onScreen(a) && "Look" !in onScreen(a))
                assertTrue("" + focused(a), "Use Hearth's folders" in focused(a))
                press(a, "Skip")
            },
            { a -> assertTrue("STEP 3 OF 4" in onScreen(a)); press(a, "Skip") },
            { a -> assertTrue("" + onScreen(a), "STEP 4 OF 4" in onScreen(a) && "Almost ready" in onScreen(a)) },
        ))

    /** Match Hearth switched on the first step: the steps follow at once, and again when it is switched off. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun matchHearthChangesTheSteps() =
        setupShot("", 0, hearth = true, after = listOf(
            { a -> assertTrue("" + onScreen(a), "STEP 1 OF 4" in onScreen(a)); press(a, "Match Hearth") },
            { a -> assertTrue("" + onScreen(a), "STEP 1 OF 5" in onScreen(a) && "Look" in onScreen(a)); press(a, "Match Hearth") },
            // switched on, Cauldron asks Hearth again, and there is none in the tests
            { hearthFound() },
            { a -> assertTrue("" + onScreen(a), "STEP 1 OF 4" in onScreen(a) && "Look" !in onScreen(a)) },
        ))

    /** The large row of the setup: 56 high, no hints, and the key that goes back in "Back" only while a controller is in use. */
    private fun setupButtons(
        a: android.app.Activity,
        controller: Boolean,
    ) {
        val all = nodes(a, true).filter { n -> n.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick) != null }
        val words = { n: androidx.compose.ui.semantics.SemanticsNode -> n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().map { it.text } }
        val back = all.single { words(it) == listOf("Back") }
        val next = all.single { words(it).singleOrNull() in listOf("Next", "Skip") }
        assertEquals("beside each other", back.positionInWindow.y, next.positionInWindow.y, 1f)
        assertEquals("equally wide", back.size.width.toFloat(), next.size.width.toFloat(), 2f)
        assertEquals("equally high", back.size.height, next.size.height)
        assertTrue("Next at the right", next.positionInWindow.x > back.positionInWindow.x)
        assertTrue("no hints: " + onScreen(a), onScreen(a).none { it == "A, Select" || it == "B, Back" })
        val key = nodes(a, false).any { n -> words(n) == listOf("B") }
        // drawn in the button, but a screen reader only says "Back": the words of the button above don't have it
        assertEquals("the key that goes back", controller, key)
        assertEquals(controller, com.swordfish.lemuroid.app.flint.controllerInUse(a))
    }

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSetupGamesController() = setupShot("real_setup_games_controller", 1, controller = true, after = listOf({ a -> setupButtons(a, controller = true) }))

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realSetupGames43() = setupShot("real_setup_games_43", 1, controller = true, after = listOf({ a -> setupButtons(a, controller = true) }))

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realSetupGames43Finger() = setupShot("real_setup_games_43_finger", 1, controller = false, after = listOf({ a -> setupButtons(a, controller = false) }))

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realSetupGamesSquare() = setupShot("real_setup_games_square", 1, controller = true, after = listOf({ a -> setupButtons(a, controller = true) }))

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realSetupGamesSquareFinger() = setupShot("real_setup_games_square_finger", 1, controller = false, after = listOf({ a -> setupButtons(a, controller = false) }))

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realSetupGamesSideways() = setupShot("real_setup_games_sideways", 1, controller = true, after = listOf({ a -> setupButtons(a, controller = true) }))

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realSetupGamesSidewaysFinger() = setupShot("real_setup_games_sideways_finger", 1, controller = false, after = listOf({ a -> setupButtons(a, controller = false) }))

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realSetupGamesUpright() = setupShot("real_setup_games_upright", 1, controller = true, after = listOf({ a -> setupButtons(a, controller = true) }))

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realSetupGamesUprightFinger() = setupShot("real_setup_games_upright_finger", 1, controller = false, after = listOf({ a -> setupButtons(a, controller = false) }))

    /** From the last row down leads to the main button, as before the large row: "Next" or "Skip", never "Back". */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun downLeadsToNext() =
        listOf(1, 2).forEach { step ->
            val down = List(8) { { a: android.app.Activity -> if (focused(a).none { it in setOf("Back", "Skip", "Next") }) key(a, android.view.KeyEvent.KEYCODE_DPAD_DOWN) } }
            setupShot("", step, after = down + listOf<(android.app.Activity) -> Unit>({ a -> assertTrue("step $step: " + focused(a), focused(a).any { it == "Next" || it == "Skip" }) }))
        }

    private fun card(
        a: android.app.Activity,
        title: String,
    ) = nodes(a, true).single { n -> n.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick) != null && n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().firstOrNull()?.text == title }

    /** Two cards side by side, equally large; one alone is as wide as one of two. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun cardsOfTheSetup() {
        var one = 0
        setupShot("", 1, after = listOf({ a ->
            val choose = card(a, "Choose a folder")
            val create = card(a, "Create a Hearth folder")
            assertEquals(choose.size, create.size)
            assertEquals("in one line", choose.positionInWindow.y, create.positionInWindow.y, 0.5f)
            assertTrue("beside it", create.positionInWindow.x > choose.positionInWindow.x + choose.size.width)
            assertTrue("" + focused(a), "Choose a folder" in focused(a))
            key(a, android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
            one = choose.size.width
        }, { a ->
            assertTrue("" + focused(a), "Create a Hearth folder" in focused(a))
            key(a, android.view.KeyEvent.KEYCODE_DPAD_DOWN)
        }, { a -> assertTrue("" + focused(a), "Skip" in focused(a)) }))
        setupShot("", 0, after = listOf({ a -> assertEquals(one.toFloat(), card(a, "Confirm button").size.width.toFloat(), 1f) }))
    }

    /** Held upright one card per row. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun cardsOfTheSetupUpright() =
        setupShot("", 1, after = listOf({ a ->
            val choose = card(a, "Choose a folder")
            val create = card(a, "Create a Hearth folder")
            assertEquals(choose.size.width, create.size.width)
            assertTrue("below it", create.positionInWindow.y > choose.positionInWindow.y + choose.size.height)
        }))

    /** A folder that is chosen: its card says which, with a lit ember. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSetupGamesChosen() =
        real("real_setup_games_chosen", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
            val app = org.robolectric.RuntimeEnvironment.getApplication()
            com.swordfish.lemuroid.app.flint.FlintPrefs.p(app).edit().putInt("flint_setup_step", 1).commit()
            com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper.getLegacySharedPreferences(app).edit()
                .putString(app.getString(com.swordfish.lemuroid.lib.R.string.pref_key_extenral_folder), "content://com.android.externalstorage.documents/tree/primary%3AGames").commit()
        }, after = listOf({ a -> assertTrue("" + onScreen(a), "Folder chosen" in onScreen(a) && "Games. Press to change" in onScreen(a) && "Next" in onScreen(a)) }))

    /** The tour's hints: A is always called "Next", and only the last card names what it does. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun tourHints() {
        lateinit var st: com.swordfish.lemuroid.app.flint.FlintState
        real("", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { st = it; it.tour = 0 }, after = (0..4).flatMap { step ->
            listOf<(android.app.Activity) -> Unit>(
                { st.tour = step },
                { a -> assertTrue("card $step: " + onScreen(a), (if (step < 4) "A, Next" else "A, Start playing") in onScreen(a) && "A, Select" !in onScreen(a)) },
            )
        })
    }

    /** From every step down leads to its buttons, and up leads back: the buttons stand in the line of the hints now. */
    private fun downAndUp(
        step: Int,
        classic: Boolean = false,
    ) {
        val buttons = setOf("Back", "Skip", "Next", "Finish", "Open the library")
        fun onButton(a: android.app.Activity) = focused(a).any { it in buttons }
        var went = 0
        val down =
            List(14) {
                { a: android.app.Activity ->
                    if (!onButton(a)) {
                        went++
                        key(a, android.view.KeyEvent.KEYCODE_DPAD_DOWN)
                    }
                }
            }
        setupShot("", step, hearth = false, controller = classic, after = listOf<(android.app.Activity) -> Unit>({ a -> if (onButton(a)) key(a, android.view.KeyEvent.KEYCODE_DPAD_UP) }) + down + listOf<(android.app.Activity) -> Unit>(
            { a -> assertTrue("step $step, down $went times: " + focused(a), onButton(a)); key(a, android.view.KeyEvent.KEYCODE_DPAD_UP) },
            { a ->
                val on = focusedName(a)
                assertTrue("step $step, and up again: $on", on.isNotEmpty() && on.none { it in buttons })
                if (step == 4) assertTrue("the lowest rows are the colours: $on", on.any { it in com.swordfish.lemuroid.app.flint.ui.accentNames })
            },
        ))
    }

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun setupDownAndUpWelcome() = downAndUp(0)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun setupDownAndUpGames() = downAndUp(1)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun setupDownAndUpArtwork() = downAndUp(2)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun setupDownAndUpLook() = downAndUp(4)

    /** 4:3 with a controller: the buttons stand in the line of the hints there too. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun setupDownAndUpClassicArtwork() = downAndUp(2, classic = true)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun setupDownAndUpClassicLook() = downAndUp(4, classic = true)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun realSetupClassic() = setupShot("real_setup_classic", 2, hearth = false, controller = true)

    /** On the lowest screen, where the rows scroll. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun setupDownAndUpLow() = downAndUp(2)
}
