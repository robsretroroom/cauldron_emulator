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
}
