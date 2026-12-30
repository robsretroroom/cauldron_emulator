package app.hearth.cauldron

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.swordfish.lemuroid.app.flint.ui.firelight.*
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The game page, the pause menu, the borders and the touch controls. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = android.app.Application::class)
class GameShotsTest : FirelightShots() {
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realGamePage() =
        real("real_game_page", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.GamePage(sampleId("Super Metroid")))
        })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realPause() =
        real("real_pause", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary() }, intent = { pauseIntent() })

    /** The focus on an empty save slot: A saves there. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realPauseEmptySlot() =
        real("real_pause_empty_slot", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary() }, intent = { pauseIntent() }, keys = listOf(android.view.KeyEvent.KEYCODE_DPAD_DOWN))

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
    @Test fun realGameSheet() =
        real("real_game_sheet", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Options(sampleGame("Super Metroid"))
        })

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

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realStillRunningAsk() = stillRunning("real_still_running_ask", com.swordfish.lemuroid.app.flint.ui.StillRunning.Ask("Zelda"))

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realStillRunningSaving() = stillRunning("real_still_running_saving", com.swordfish.lemuroid.app.flint.ui.StillRunning.Saving("Zelda"), 600)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realStillRunningFailed() = stillRunning("real_still_running_failed", com.swordfish.lemuroid.app.flint.ui.StillRunning.Failed("Zelda"))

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

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlarePauseDark() = flarePause("real_flare_pause_dark", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_DARK)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlarePadStylesDark() = padStyles("real_flare_pad_styles_dark") { flare(com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_DARK) }

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlarePauseLight() = flarePause("real_flare_pause_light", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_LIGHT)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlarePadStylesLight() = padStyles("real_flare_pad_styles_light") { flare(com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_LIGHT) }

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlarePauseAmoled() = flarePause("real_flare_pause_amoled", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_AMOLED)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realFlarePadStylesAmoled() = padStyles("real_flare_pad_styles_amoled") { flare(com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_AMOLED) }

    /** The same for a page of the pause menu: a round back button, no hints and no L1 or R1. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realIngamePictureFinger() = ingame("real_ingame_picture_finger", 0)

    /** Used save slots by touch have a round button. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realPauseSlotsFinger() =
        real("real_pause_slots_finger", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots() }, intent = { pauseIntent() }, onActivity = { await(it, "More for Slot 2") })

    /** Its small menu. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realPauseSlotMenu() =
        real("real_pause_slot_menu", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots() }, intent = { pauseIntent() }, onActivity = { await(it, "More for Slot 1"); press(it, "More for Slot 1") }, after = listOf({ a -> await(a, "Save here") }))

    /** Used slots with their short date. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realPauseSlots() =
        real("real_pause_slots", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots() }, intent = { pauseIntent() }, onActivity = { await(it, "Slot 4") })

    /** Restart asks first; the first empty slot is offered. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realPauseRestart() =
        real("real_pause_restart", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots() }, intent = { pauseIntent() }, onActivity = { await(it, "Slot 1"); press(it, "Restart") })

    /** All four slots used: the oldest one goes, and the question says so. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realPauseRestartFull() =
        real("real_pause_restart_full", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots(4) }, intent = { pauseIntent() }, onActivity = { await(it, "Slot 1"); press(it, "Restart") })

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

    // ---- a start from Roost (kit 38) ----

    private val app get() = org.robolectric.RuntimeEnvironment.getApplication()

    /** A picture Hearth hands out: bands of colour, [w] x [h]. */
    private fun picture(
        address: String,
        w: Int,
        h: Int,
        vararg colors: Int,
    ) {
        val b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b)
        val p = android.graphics.Paint()
        colors.forEachIndexed { i, color -> p.color = color; c.drawRect(0f, h * i / colors.size.toFloat(), w.toFloat(), h * (i + 1) / colors.size.toFloat(), p) }
        val bytes = java.io.ByteArrayOutputStream().also { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        org.robolectric.Shadows.shadowOf(app.contentResolver).registerInputStreamSupplier(android.net.Uri.parse(address)) { java.io.ByteArrayInputStream(bytes) }
    }

    private val coverAt = "content://app.hearth.home.start/cover"
    private val artAt = "content://app.hearth.home.start/art"
    private val shutAt = "content://app.hearth.home.start/shut"

    private fun pictures() {
        picture(coverAt, 1280, 1920, 0xFF2B4A5E.toInt(), 0xFFC98852.toInt(), 0xFF5C4A5E.toInt(), 0xFF1B2A2A.toInt())
        picture(artAt, 1600, 900, 0xFF402530.toInt(), 0xFF5C3A4A.toInt(), 0xFF2E5A44.toInt(), 0xFF1F4A34.toInt())
        org.robolectric.Shadows.shadowOf(app.contentResolver).registerInputStreamSupplier(android.net.Uri.parse(shutAt)) { throw SecurityException("no right to read it") }
    }

    /** Hearth's start of a game Cauldron doesn't have, so the usual message comes and nothing else opens. */
    private fun startIntent(vararg more: Pair<String, String>) =
        android.content.Intent(app, com.swordfish.lemuroid.app.shared.game.ExternalGameLauncherActivity::class.java)
            .setAction(com.swordfish.lemuroid.app.shared.game.ExternalGameLauncherActivity.HEARTH_PLAY)
            .putExtra("path", "/storage/emulated/0/Hearth/Roms/snes/Lantern Valley.sfc")
            .putExtra("title", "Lantern Valley").putExtra("hearthMode", "dark").putExtra("hearthAccentBase", "#FFFF8A3C").putExtra("hearthVolume", "70")
            .also { i -> more.forEach { (k, v) -> i.putExtra(k, v) } }

    /** What Roost was told, each time. */
    private fun told() = org.robolectric.Shadows.shadowOf(app).broadcastIntents.filter { it.action == FireGameCardSpec.SHOWS }

    private fun roostStart(
        name: String,
        vararg more: Pair<String, String>,
        roost: Boolean = true,
        look: (android.app.Activity) -> Unit = {},
    ) {
        val heard = mutableListOf<FireSound>()
        com.swordfish.lemuroid.app.flint.Sounds.heard = { synchronized(heard) { heard += it } }
        try {
            real(name, com.swordfish.lemuroid.app.shared.game.ExternalGameLauncherActivity::class.java, prepare = {
                seedLibrary()
                pictures()
                // the test before left its screen open, and the same game started twice starts nothing more
                com.swordfish.lemuroid.app.shared.game.ExternalGameLauncherActivity::class.java.getDeclaredField("current").apply { isAccessible = true }.set(null, null)
            }, intent = { startIntent(*(if (roost) more.toList() + ("hearthStart" to "roost") else more.toList()).toTypedArray()) }, after = listOf({ a ->
                assertTrue("" + onScreen(a), "Lantern Valley" in onScreen(a))
                assertEquals("the lockscreen's card: " + onScreen(a), roost, "STARTING" in onScreen(a))
                assertEquals("the pot answers Hearth, never Roost: $heard", !roost, FireSound.AnswerCauldron in heard)
                val kept = com.swordfish.lemuroid.app.flint.RoostStart.last(app)
                assertEquals("the game's part knows it too", roost, kept != null)
                look(a)
                assertEquals("a failed start tells Roost once, one from Hearth never", if (roost) 1 else 0, told().size)
                assertTrue("the usual message for a game that isn't there", org.robolectric.shadows.ShadowDialog.getLatestDialog()?.isShowing == true)
                // the pot moves for ever: it must not run on into the next test
                @Suppress("UNCHECKED_CAST")
                (a.javaClass.getDeclaredField("gone").apply { isAccessible = true }.get(a) as androidx.compose.runtime.MutableState<Boolean>).value = name.isEmpty()
            }))
        } finally {
            com.swordfish.lemuroid.app.flint.Sounds.heard = null
            com.swordfish.lemuroid.app.flint.FlintPrefs.p(app).edit().remove("flint_from_hearth").remove("cauldron_roost_start").remove("cauldron_hearth_title").commit()
        }
    }

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realRoostStart() = roostStart("real_roost_start", "hearthCover" to coverAt, "hearthArt" to artAt)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realRoostStartCover() = roostStart("real_roost_start_cover", "hearthCover" to coverAt)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realRoostStartPlain() = roostStart("real_roost_start_plain")

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun roostStartUnreadable() = roostStart("", "hearthCover" to shutAt, "hearthArt" to shutAt)

    /** From Hearth itself, and from an older Hearth: its Starting picture and the pot, whatever else is sent. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun hearthStartAsBefore() = roostStart("", "hearthCover" to coverAt, roost = false) { a -> assertTrue("" + onScreen(a), "Starting" in onScreen(a)) }

    /** Which pictures the card gets. */
    @Test fun roostPictures() {
        pictures()
        fun read(
            cover: String,
            art: String,
        ) = com.swordfish.lemuroid.app.flint.RoostStart("dark", "#FFFF8A3C", cover, art).pictures(app, true)
        fun same(
            a: android.graphics.Bitmap?,
            b: android.graphics.Bitmap?,
        ) = a != null && b != null && a.sameAs(b)
        val both = read(coverAt, artAt)
        assertTrue("the cover is read small: ${both.cover?.width}", both.cover!!.width in 200..400)
        val cover = read(coverAt, "")
        assertFalse("the artwork's glow", same(both.glow, cover.glow))
        assertTrue("the cover's glow without artwork", cover.glow != null)
        assertTrue("and where the artwork can't be read", same(cover.glow, read(coverAt, shutAt).glow))
        val none = read(shutAt, "")
        assertNull(none.cover)
        assertNull(none.glow)
        // only what another app hands out to read
        val i = startIntent("hearthStart" to "roost", "hearthCover" to "file:///sdcard/a.png", "hearthArt" to "https://example.invalid/a.png")
        val s = com.swordfish.lemuroid.app.flint.RoostStart.of(i)!!
        assertEquals("", s.cover + s.art)
        assertNull("an older Hearth", com.swordfish.lemuroid.app.flint.RoostStart.of(startIntent()))
        // Hearth's colours, also with Match Hearth off; what can't be read leaves the others
        assertEquals(firePal(FireMode.Amoled, Color(0xFF4C8DFF)), s.copy(mode = "amoled", accent = "#FF4C8DFF").pal(firePal(FireMode.Light)))
        assertEquals(firePal(FireMode.Light), s.copy(accent = "no colour").pal(firePal(FireMode.Light)))
    }

    /** The card stays until the game shows, then fades over it in a quarter of a second; at once without animations. */
    private fun fades(moves: Boolean) {
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        val ready = androidx.compose.runtime.mutableStateOf(false)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(LocalFireAnimate provides moves) {
                com.swordfish.lemuroid.app.flint.ui.FadeOverGame(ready.value, { gate.await() }) { androidx.compose.foundation.text.BasicText("the card") }
            }
        }
        fun there() = rule.onAllNodes(androidx.compose.ui.test.hasText("the card")).fetchSemanticsNodes().isNotEmpty()
        rule.mainClock.advanceTimeBy(5000)
        assertTrue("while the game loads", there())
        ready.value = true
        rule.mainClock.advanceTimeBy(500)
        assertTrue("until its first picture", there())
        gate.complete(Unit)
        rule.mainClock.advanceTimeBy(100)
        assertEquals("then it fades, or is gone at once", moves, there())
        rule.mainClock.advanceTimeBy(300)
        assertFalse(there())
    }

    @Test fun roostCardFades() = fades(true)

    @Test fun roostCardGoesAtOnce() = fades(false)

    // ---- a start from Roost without a gap (kit 39) ----

    /** Draws [content] with Cauldron's theme and lets a second pass. */
    private fun drawn(content: @androidx.compose.runtime.Composable () -> Unit) {
        rule.setContent { com.swordfish.lemuroid.app.flint.ui.FlintTheme { ProvideFire { content() } } }
        repeat(10) {
            Thread.sleep(50)
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(100))
        }
        rule.waitForIdle()
    }

    private val start = com.swordfish.lemuroid.app.flint.RoostStart("dark", "#FFFF8A3C", "", "")

    /** The card on the game's own screen tells Roost, alone and with nothing in it, and only once for a start. */
    @Test fun roostIsToldFromTheGamesScreen() {
        com.swordfish.lemuroid.app.flint.RoostStart.begin(app)
        drawn { com.swordfish.lemuroid.app.flint.ui.RoostOverGame(start, "Lantern Valley", null, false) {} }
        assertEquals(1, told().size)
        val i = told()[0]
        assertEquals("app.hearth.roost", i.`package`)
        assertTrue("in the foreground", i.flags and android.content.Intent.FLAG_RECEIVER_FOREGROUND != 0)
        assertTrue("nothing in it", i.data == null && (i.extras == null || i.extras!!.isEmpty))
        com.swordfish.lemuroid.app.flint.RoostStart.tell(app)
        assertEquals("the game's end says nothing more", 1, told().size)
        com.swordfish.lemuroid.app.flint.RoostStart.begin(app)
        com.swordfish.lemuroid.app.flint.RoostStart.tell(app)
        assertEquals("the next start does", 2, told().size)
    }

    /** Not before Android's change between the two windows is over, 600 ms after the card at the latest, and always before the card goes. */
    private fun toldWhen(look: (over: () -> Unit, gameShows: () -> Unit) -> Unit) {
        val over = kotlinx.coroutines.CompletableDeferred<Unit>()
        val shows = kotlinx.coroutines.CompletableDeferred<Unit>()
        com.swordfish.lemuroid.app.flint.RoostStart.begin(app)
        drawn {
            androidx.compose.runtime.CompositionLocalProvider(LocalFireAnimate provides true) {
                com.swordfish.lemuroid.app.flint.ui.RoostOverGame(start, "Lantern Valley", null, true, { over.await() }) { shows.await() }
            }
        }
        assertEquals("the card is there, the change still runs", 0, told().size)
        look({ over.complete(Unit) }, { shows.complete(Unit) })
        rule.mainClock.advanceTimeBy(2000)
        assertEquals("once for a start", 1, told().size)
    }

    @Test fun roostIsToldWhenTheChangeIsOver() =
        toldWhen { over, _ ->
            over()
            rule.mainClock.advanceTimeBy(50)
            assertEquals(1, told().size)
        }

    @Test fun roostIsToldAfterAWhileAnyway() =
        toldWhen { _, _ ->
            rule.mainClock.advanceTimeBy(700)
            assertEquals(1, told().size)
        }

    @Test fun roostIsToldBeforeTheCardFades() =
        toldWhen { _, shows ->
            // else looking at the screen would let the fade run to its end
            rule.mainClock.autoAdvance = false
            shows()
            rule.mainClock.advanceTimeBy(50)
            assertEquals(1, told().size)
            assertTrue("the card is still there", rule.onAllNodes(androidx.compose.ui.test.hasText("Lantern Valley")).fetchSemanticsNodes().isNotEmpty())
        }

    /** The same card on the small screen before the game's says nothing. */
    @Test fun roostIsNotToldFromTheScreenBefore() {
        com.swordfish.lemuroid.app.flint.RoostStart.begin(app)
        drawn { com.swordfish.lemuroid.app.flint.ui.RoostStartingScreen(start, "Lantern Valley") }
        assertEquals(0, told().size)
    }

    /** The game's screen of a start from Hearth or from the library has no card of Roost's, so nothing can say it. */
    @Test fun noRoostStartWithoutRoost() {
        val P = com.swordfish.lemuroid.app.flint.FlintPrefs
        try {
            P.p(app).edit().putBoolean("flint_from_hearth", true).remove("cauldron_roost_start").commit()
            assertNull("from Hearth", com.swordfish.lemuroid.app.flint.RoostStart.last(app))
            // what an earlier start from Roost left behind doesn't count for a game from the library
            P.p(app).edit().putBoolean("flint_from_hearth", false).putString("cauldron_roost_start", start.text()).commit()
            assertNull("from the library", com.swordfish.lemuroid.app.flint.RoostStart.last(app))
        } finally {
            P.p(app).edit().remove("flint_from_hearth").remove("cauldron_roost_start").commit()
        }
    }
}
