package app.hearth.cauldron

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.swordfish.lemuroid.app.flint.PadLayouts
import com.swordfish.lemuroid.app.flint.ui.Bubble
import com.swordfish.lemuroid.app.flint.ui.CauldronMark
import com.swordfish.lemuroid.app.flint.ui.CauldronPad
import com.swordfish.lemuroid.app.flint.ui.FlintIcons
import com.swordfish.lemuroid.app.flint.ui.FlintTheme
import com.swordfish.lemuroid.app.flint.ui.HearthKeyboard
import com.swordfish.lemuroid.app.flint.ui.HintItems
import com.swordfish.lemuroid.app.flint.ui.hearthPalette
import com.swordfish.lemuroid.app.flint.ui.Label
import com.swordfish.lemuroid.app.flint.ui.LicencesPopup
import com.swordfish.lemuroid.app.flint.ui.LocalPal
import com.swordfish.lemuroid.app.flint.ui.PadEditor
import com.swordfish.lemuroid.app.flint.ui.SearchField
import com.swordfish.lemuroid.app.flint.ui.SectionTitle
import com.swordfish.lemuroid.app.flint.ui.SegRow
import com.swordfish.lemuroid.app.flint.ui.SettingRow
import com.swordfish.lemuroid.app.flint.ui.StartingScreen
import com.swordfish.lemuroid.app.flint.ui.ToggleRow
import com.swordfish.lemuroid.app.flint.ui.rememberAutoFocus
import com.swordfish.touchinput.radial.LemuroidPadTheme
import com.swordfish.touchinput.radial.LocalLemuroidPadTheme
import com.swordfish.touchinput.radial.settings.TouchControllerID
import gg.padkit.PadKit
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Draws Cauldron's building blocks at a handheld's size (960 by 540 dp) and saves each as a picture in build/screens,
 * so a build can be checked by eye before it goes out: focus rings, spacing, switches that change, the pad and its editor.
 */
@OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-mdpi", application = android.app.Application::class)
class ScreensTest {
    // the release build has no test manifest, so the empty activity the compose rule opens is registered first
    @get:Rule(order = 0)
    val register =
        object : org.junit.rules.TestWatcher() {
            override fun starting(description: org.junit.runner.Description) {
                val app = org.robolectric.RuntimeEnvironment.getApplication()
                org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(
                    android.content.ComponentName(app, androidx.activity.ComponentActivity::class.java),
                )
            }
        }

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private fun shot(name: String) = rule.onRoot().captureRoboImage("build/screens/$name.png")

    private fun screen(content: @Composable () -> Unit) {
        rule.setContent {
            FlintTheme {
                Box(Modifier.fillMaxSize().background(LocalPal.current.bg)) { content() }
            }
        }
        rule.waitForIdle()
    }

    @Test fun settingsRows() {
        screen {
            var on by remember { mutableStateOf(false) }
            var seg by remember { mutableStateOf(0) }
            val first = rememberAutoFocus()
            Column(Modifier.padding(horizontal = 28.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingRow("Games folder", "One folder per system inside it, like Hearth/Roms", "Hearth/Roms", icon = FlintIcons.folder, focusRequester = first) {}
                ToggleRow("Interface sounds", "Soft ticks when you move, select or go back", on) { on = it }
                SegRow("On-screen controls", "Auto hides them while a controller is connected", listOf("Auto", "Show", "Hide"), seg, FlintIcons.touch) { seg = it }
                SectionTitle("Covers and details")
                SettingRow("Sources and order", "Libretro, SteamGridDB", "Libretro first", icon = FlintIcons.order) {}
                Row { HintItems(listOf("A" to "Change", "B" to "Back")) }
            }
        }
        shot("01_settings_rows_focused")
        rule.onNodeWithText("Interface sounds").performClick()
        rule.onNodeWithText("Show").performClick()
        rule.waitForIdle()
        shot("02_settings_rows_after_toggle")
    }

    @Test fun searchKeyboard() {
        screen {
            val first = rememberAutoFocus()
            Row(Modifier.padding(28.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(Modifier.width(400.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SearchField("mega", "Type a title")
                    HearthKeyboard(onType = {}, onDelete = {}, onClear = {}, first = first)
                }
                Label("Results show here", size = 18)
            }
        }
        shot("03_search_keyboard")
    }

    @Test fun licences() {
        screen { LicencesPopup {} }
        // the text is read from the app's files in the background
        rule.waitUntil(5000) { rule.onAllNodesWithText("Notices").fetchSemanticsNodes().isNotEmpty() }
        rule.mainClock.advanceTimeBy(600)
        shot("08_licences_top")
        // the buttons alone must reach the very last paragraph
        rule.onRoot().performKeyInput { repeat(1200) { pressKey(androidx.compose.ui.input.key.Key.DirectionDown) } }
        rule.waitForIdle()
        rule.onNodeWithText("why-not-lgpl.html", substring = true).assertExists()
        shot("08_licences_end")
    }

    @Test fun marks() {
        screen {
            Row(Modifier.padding(28.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                CauldronMark(150.dp)
                CauldronMark(150.dp, flame = 0.32f, bubbles = emptyList())
                CauldronMark(150.dp, flame = 1.3f, bubbles = listOf(Bubble(20f, 2f, 0.5f), Bubble(27f, 1.6f, 0.9f)), rimGlow = 0.6f)
                CauldronMark(150.dp, flame = 1.66f, flameDy = 0f, arch = 1f, potAlpha = 0f, bubbles = emptyList())
            }
        }
        shot("04_marks_logo_setup_flare_hearth")
    }

    @Test fun starting() {
        // the starting screen animates for ever, so the clock is moved by hand
        rule.mainClock.autoAdvance = false
        rule.setContent {
            FlintTheme { StartingScreen("Chrono Trigger", null, fromHearth = true, showBar = true) }
        }
        rule.mainClock.advanceTimeBy(800)
        shot("05_starting_from_hearth_0.8s")
        rule.mainClock.advanceTimeBy(1600)
        shot("05_starting_2.4s")
    }

    @Test fun startingInHearthLight() {
        // Hearth's light theme, sent with the start: the screen takes it from the first frame
        val pal = hearthPalette(listOf("#FFF4F1EA", "#FF1B1C1F", "#FF6A6D74", "#FFC98A2E", "false"))!!
        rule.mainClock.autoAdvance = false
        rule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(LocalPal provides pal) {
                StartingScreen("Chrono Trigger", null, fromHearth = true, showBar = true)
            }
        }
        rule.mainClock.advanceTimeBy(16)
        shot("05_starting_hearth_light_first_frame")
        rule.mainClock.advanceTimeBy(2200)
        shot("05_starting_hearth_light_2.2s")
    }

    private fun pad(
        id: TouchControllerID,
        name: String,
    ) {
        val els = PadLayouts.defaults(id, false, 960f, 540f)
        screen {
            CompositionLocalProvider(LocalLemuroidPadTheme provides LemuroidPadTheme()) {
                PadKit(Modifier.fillMaxSize()) { CauldronPad(els, 960f, 540f) }
            }
        }
        shot("06_pad_$name")
    }

    @Test fun padSnes() = pad(TouchControllerID.SNES, "snes")

    @Test fun padPsx() = pad(TouchControllerID.PSX_DUALSHOCK, "psx")

    @Test fun padN64() = pad(TouchControllerID.N64, "n64")

    @Test fun padGba() = pad(TouchControllerID.GBA, "gba")

    @Test fun editor() {
        val els = PadLayouts.defaults(TouchControllerID.SNES, false, 960f, 540f)
        screen { PadEditor(els, els, null, "SNES", 960f, 540f, onSave = { _, _ -> }, onCancel = {}) }
        shot("07_pad_editor")
    }
}
