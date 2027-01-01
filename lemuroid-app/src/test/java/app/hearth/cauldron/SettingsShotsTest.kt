package app.hearth.cauldron

import androidx.compose.ui.semantics.getOrNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.swordfish.lemuroid.app.flint.ui.firelight.*
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The pages of Settings, a system's own page and the choices that open there. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = android.app.Application::class)
class SettingsShotsTest : FirelightShots() {
    /** Search settings: "aa" typed, then X deletes one: "a" finds settings, "aa" none. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsSearch() =
        real("real_settings_search", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SEARCH))
        }, after = listOf({ a -> press(a, "a") }, { a -> press(a, "a") }, { a -> key(a, android.view.KeyEvent.KEYCODE_BUTTON_X) }))

    /** The same for Search settings. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realSettingsSearchUprightFinger() =
        real("real_settings_search_upright_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            com.swordfish.lemuroid.app.flint.LastInput.finger = true
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SEARCH))
        })

    /** Whose sound volume counts: the guide's "Sound volume" and "Handover". */
    @Test fun whoseVolume() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val p = com.swordfish.lemuroid.app.flint.FlintPrefs
        val s = com.swordfish.lemuroid.app.flint.Sounds
        fun check(
            what: String,
            want: Int,
        ) = org.junit.Assert.assertEquals(what, want, s.volumeNow(app))
        freshInstall()
        p.setSoundVolume(app, 35)
        try {
            s.hearthVolume = 80
            check("Match Hearth off: its own", 35)
            org.junit.Assert.assertFalse(s.hearthSetsVolume(app))
            p.setFollowHearth(app, true)
            check("Match Hearth on: Hearth's", 80)
            org.junit.Assert.assertTrue(s.hearthSetsVolume(app))
            s.hearthVolume = -1
            check("an older Hearth: the kit's", 60)
            s.hearthVolume = null
            check("Hearth not installed: its own", 35)
            org.junit.Assert.assertFalse(s.hearthSetsVolume(app))
            p.setFollowHearth(app, false)
            s.hearthVolume = 80
            s.forHearthsGame(0)
            check("a game from Hearth, silent", 0)
            s.forHearthsGame(25)
            check("a game from Hearth", 25)
            s.forHearthsGame(null)
            check("a game from an older Hearth: soundVolume", 80)
            s.forLibrary()
            check("back in the library: its own", 35)
        } finally {
            p.p(app).edit().remove("flint_sound_volume").commit()
            freshInstall()
        }
    }

    /** Android's "Remove animations" counts like the Animations switch being off. */
    @Test fun removeAnimations() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val p = com.swordfish.lemuroid.app.flint.FlintPrefs
        freshInstall()
        val scale = android.provider.Settings.Global.ANIMATOR_DURATION_SCALE
        android.provider.Settings.Global.putFloat(app.contentResolver, scale, 1f)
        org.junit.Assert.assertTrue(p.moves(app))
        android.provider.Settings.Global.putFloat(app.contentResolver, scale, 0f)
        org.junit.Assert.assertFalse(p.moves(app))
        android.provider.Settings.Global.putFloat(app.contentResolver, scale, 1f)
        p.setAnimations(app, false)
        org.junit.Assert.assertFalse(p.moves(app))
        freshInstall()
    }

    /** SNES's own page, as Hearth's Platform settings: its cover shape, its core and its BIOS files. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSystemPage() =
        real("real_system_page", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(snesShape = "4:3") }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.SystemPage("SNES"))
        })

    /** Settings: the eight cards of the Settings board. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettings() =
        real("real_settings", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings())
        })

    /** Settings, Playing: the page with its tabs, groups and About this setting. */
    /** Settings, Controls: the Button style tiles, Glass in use, as the board "Button style tiles as the kit draws them". */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realButtonStyle() =
        cauldronShot("real_button_style") {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(Modifier.width(780.dp)) { com.swordfish.lemuroid.app.flint.ui.ButtonStyleTiles {} }
            }
        }

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsPlaying() =
        real("real_settings_playing", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.PLAYING))
        })

    /** Up from the first card, and from a page's first row, reaches the back button. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsBack() =
        real("real_settings_back", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings())
        }, keys = listOf(android.view.KeyEvent.KEYCODE_DPAD_UP))

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsPageBack() =
        real("real_settings_page_back", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.PLAYING))
        }, keys = listOf(android.view.KeyEvent.KEYCODE_DPAD_UP))

    /** A system's page with the new Screen rows: Border and Screen size. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSystemPageScreen() =
        real("real_system_page_screen", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
            seedLibrary(snesShape = "4:3")
            com.swordfish.lemuroid.app.flint.GameScreen.setBorder(org.robolectric.RuntimeEnvironment.getApplication(), "SNES", com.swordfish.lemuroid.app.flint.GameScreen.Border.BEZEL)
            com.swordfish.lemuroid.app.flint.GameScreen.setWholePixels(org.robolectric.RuntimeEnvironment.getApplication(), "SNES", true)
        }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.SystemPage("SNES"))
        })

    /** Settings, System, Licences, as the board "Licences". */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLicences() =
        real("real_licences", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Licences)
        })

    /** The licences with the focus on the back button: up from the first row. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLicencesBack() =
        real("real_licences_back", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Licences)
        }, keys = listOf(android.view.KeyEvent.KEYCODE_DPAD_UP))

    /** The [names] that are on the page, from top to bottom: by where they stand, as the item with the focus is drawn last. */
    private fun fromTheTop(
        a: android.app.Activity,
        names: List<String>,
    ): List<String> {
        val all = nodes(a, false).flatMap { n -> n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().map { it.text to n.positionInWindow } }
        // the leftmost: "About this setting" says the name of the row with the focus once more
        return names.mapNotNull { name -> all.filter { it.first == name }.minByOrNull { it.second.x } }.sortedBy { it.second.y }.map { it.first }
    }

    private val licencesHere: (com.swordfish.lemuroid.app.flint.FlintState) -> Unit = { it.open(com.swordfish.lemuroid.app.flint.Screen.Licences) }

    /** Every part with its own row, name, owner and whole licence, Fraunces too; the app first, then what it is based on. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun everyLicence() {
        fun of(l: String) = com.swordfish.lemuroid.app.flint.ui.noticeOf(l)
        assertEquals("OkHttp" to "Square, Inc.", of("OkHttp, Square, Inc."))
        assertEquals("Coil" to "Coil Contributors", of("Coil, Coil Contributors"))
        real("", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = licencesHere, after = listOf(
            { a ->
                val rows = listOf("Cauldron", "Lemuroid", "Retrograde", "LibretroDroid", "Fraunces", "PadKit", "Coil", "Compose Settings", "Public Suffix List", "Game database", "Stella")
                assertEquals(rows, fromTheTop(a, rows))
                press(a, "Fraunces")
            },
            { a ->
                val all = onScreen(a)
                assertTrue("" + all.map { it.take(60) }, all.any { "The Fraunces Project Authors" in it && "SIL Open Font License 1.1" in it })
                val text = all.first { "PERMISSION & CONDITIONS" in it }
                assertTrue("to its last words", text.trimEnd().endsWith("OTHER DEALINGS IN THE FONT SOFTWARE."))
            },
        ))
    }

    /** The kit leaves out lines drawn with dashes or equals signs, in every licence; every other word stays, in its order. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun licencesWithoutDrawnLines() {
        val assets = org.robolectric.RuntimeEnvironment.getApplication().assets
        fun texts(dir: String): List<String> = assets.list(dir).orEmpty().map { "$dir/$it" }.flatMap { if (assets.list(it).isNullOrEmpty()) listOf(it) else texts(it) }.filter { !it.endsWith(".json") }
        val drawn = Regex("[ \\t]*(-{5,}|={5,})[ \\t\\r]*")
        fun words(lines: List<String>) = lines.joinToString("\n").split(Regex("\\s+")).filter { it.isNotEmpty() }
        fun shown(text: String) = com.swordfish.lemuroid.app.flint.ui.firelight.fireLicenceText(com.swordfish.lemuroid.app.flint.ui.plain(text))
        var gone = 0
        texts("licences").also { assertTrue("" + it, it.size > 20) }.forEach { name ->
            val before = assets.open(name).bufferedReader().use { it.readText() }.trimEnd().lines()
            val after = shown(before.joinToString("\n")).lines()
            gone += before.count { drawn.matches(it) }
            assertEquals("$name: a drawn line is left", 0, after.count { drawn.matches(it) })
            assertEquals(name, words(before.filterNot { drawn.matches(it) }.map { it.replace(Regex("^#+ +"), "") }), words(after))
        }
        assertTrue("$gone lines", gone > 50)
        assertEquals("four are none", "a\n----\nb", shown("a\n----\nb"))
    }

    /** A phone held upright: first the list, then the text on a page of its own, and B goes back to the row. */
    private fun licencesNarrow(
        name: String,
        open: Boolean,
        prepare: () -> Unit = {},
    ) = real(name, com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(); prepare() }, then = {
        controllerInUse(true)
        licencesHere(it)
    }, after = listOf<(android.app.Activity) -> Unit>(
        { a ->
            assertFalse("only the list", onScreen(a).any { "GNU GENERAL PUBLIC LICENSE" in it })
            assertTrue("" + onScreen(a), "Open" in onScreen(a))
            press(a, "Lemuroid")
        },
        { a ->
            assertTrue("the text", onScreen(a).any { "GNU GENERAL PUBLIC LICENSE" in it })
            assertFalse("without the list", "LibretroDroid" in onScreen(a))
            if (!open) key(a, android.view.KeyEvent.KEYCODE_BUTTON_B)
        },
        { a -> if (!open) assertTrue("back on its row: " + focused(a), "Lemuroid" in focused(a)) },
    ))

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realLicencesUpright() = licencesNarrow("real_licences_upright", open = false)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realLicencesUprightText() = licencesNarrow("real_licences_upright_text", open = true)

    /** "Simulate screen" on a wide screen: the kit's parts are as narrow as the simulated one. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun licencesOnASimulatedScreen() =
        try {
            licencesNarrow("", open = false) {
                val app = org.robolectric.RuntimeEnvironment.getApplication()
                val i = com.swordfish.lemuroid.app.flint.ui.SIM_SCREENS.indexOfFirst { (it.second?.first ?: 9999f) < 760f }
                assertTrue("there is a narrow one", i > 0)
                com.swordfish.lemuroid.app.flint.FlintPrefs.setSimScreen(app, i)
            }
        } finally {
            com.swordfish.lemuroid.app.flint.FlintPrefs.setSimScreen(org.robolectric.RuntimeEnvironment.getApplication(), 0)
        }

    /** "About Cauldron", over the group About. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realAbout() =
        real("real_about", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SYSTEM))
        }, after = listOf({ a -> press(a, "About Cauldron") }))

    /** The guide's "Same order everywhere": the groups and rows of the shared pages, from top to bottom. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun sameOrderEverywhere() {
        val P = com.swordfish.lemuroid.app.flint.ui.SettingsPage
        val app = org.robolectric.RuntimeEnvironment.getApplication()

        fun check(
            page: Int,
            vararg rows: String,
        ): (android.app.Activity) -> Unit = { a ->
            assertEquals("page $page: " + onScreen(a), rows.toList(), fromTheTop(a, rows.toList()))
        }
        lateinit var st: com.swordfish.lemuroid.app.flint.FlintState
        fun go(page: Int): (android.app.Activity) -> Unit = { st.replaceTop(com.swordfish.lemuroid.app.flint.Screen.Settings(page)) }
        real("", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
            seedLibrary()
            // the weekly backup has its row only with the Hearth folder
            com.swordfish.lemuroid.app.flint.FlintPrefs.setSuiteFolder(app, android.net.Uri.fromFile(java.io.File(app.filesDir, "order/Hearth").apply { mkdirs() }).toString())
        }, then = {
            st = it
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(P.SYSTEM))
        }, after = listOf(
            check(
                P.SYSTEM, "UPDATES", "Check automatically", "Include pre-releases", "What changed", "Updates from", "SAVES", "Back up saves now", "Restore saves",
                "BACKUP", "Back up now", "Weekly backup", "Include API keys", "Restore", "ACCESS", "Notifications",
                "HELP", "Show the tour", "Run the setup again", "Copy the pictures log", "Screen", "Simulate screen", "ABOUT", "About Cauldron", "Source code", "Licences",
            ),
            go(P.HEARTH), check(P.HEARTH, "Match Hearth", "Use Hearth's button layout", "Hearth folder", "Share favorites and hidden games"),
            go(P.LOOK), check(P.LOOK, "THEME", "LIBRARY", "SOUND AND FEEL", "Interface sounds", "Sound volume", "Vibration", "Animations"),
            go(P.CONTROLS), check(P.CONTROLS, "BUTTONS", "Controller", "Button layout", "Learn the confirm button", "Letter on the button", "Game buttons", "CONTROLLERS"),
        ))
    }

    /** SNES's page while Hearth sets its shape: "Set in Hearth". */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSystemPageHearth() =
        real("real_system_page_hearth", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
            seedLibrary()
            hearthShapes(org.robolectric.RuntimeEnvironment.getApplication(), "snes=4:3,favorites=2:3")
        }, then = {
            hearthFound()
            it.open(com.swordfish.lemuroid.app.flint.Screen.SystemPage("SNES"))
        })

    /** Search settings before anything is typed: its line in the middle of the room for the results. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsSearchEmpty() =
        real("real_settings_search_empty", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SEARCH))
        })

    /** The same held upright with a controller: the keys above. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realSettingsSearchEmptyUpright() =
        real("real_settings_search_empty_upright", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SEARCH))
        })

    /** The page of a system with a single core: no "X Change core", X has nothing to choose. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSystemPageOneCore() =
        real("real_system_page_one_core", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            it.open(com.swordfish.lemuroid.app.flint.Screen.SystemPage("N64"))
        })

    /** On Update cores: no X in the bar. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realCoresUpdateRow() = coresPage("real_cores_update_row", 0)

    /** On a system with several cores: X Change core. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realCoresSystemRow() = coresPage("real_cores_system_row", 1)

    /** SNES's own page, on a BIOS file or its last row: what is only read has no A Select. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSystemPageBios() =
        real("real_system_page_bios", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = {
            controllerInUse(true)
            it.open(com.swordfish.lemuroid.app.flint.Screen.SystemPage("PSX"))
        }, keys = List(4) { android.view.KeyEvent.KEYCODE_DPAD_DOWN })

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realCorePick() = corePick("real_core_pick", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_DARK)

    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realCorePickLight() = corePick("real_core_pick_light", com.swordfish.lemuroid.app.flint.FlintPrefs.THEME_LIGHT)

    /** The Hearth page with what Cauldron takes over from Hearth. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsHearth() =
        real("real_settings_hearth", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.HEARTH)) })

    /** Controls: Controller first, Button layout with its two choices. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsControls() =
        real("real_settings_controls", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.CONTROLS)) })

    /** A phone held upright without a controller: Settings with a round search button, no hints. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realSettingsFinger() =
        real("real_settings_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings()) })

    // ---- kit 32 ----

    /** Artwork and details, as in Hearth. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realSettingsArtwork() =
        real("real_settings_artwork", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.ARTWORK)) })

    /** The same page on a phone: the whole order at once. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realSettingsArtworkFinger() =
        real("real_settings_artwork_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.ARTWORK)) })

    /** Controls on a phone: the letter on the button, and the touch controls. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realSettingsControlsFinger() =
        real("real_settings_controls_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.CONTROLS)) })

    /** System on a phone: the lines of the update switches, the pictures log under Help. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realSettingsSystemFinger() =
        real("real_settings_system_finger", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SYSTEM)) })

    /** Get again for one game with pictures of the player's own: the choice says so first. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realGetAgain() =
        real("real_get_again", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.askAgain("Super Metroid", mine = true) {} })

    /** Replace artwork and details, the first step. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realReplace() =
        real("real_replace", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.dialog = com.swordfish.lemuroid.app.flint.Dlg.Replace() })

    /** The second step. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realReplacePlatforms() =
        real("real_replace_platforms", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.dialog = com.swordfish.lemuroid.app.flint.Dlg.ReplacePlatforms(2, false) })

    /** After the press: which letter is on that button. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLetterQuestion() =
        real("real_letter_question", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary() }, then = { it.askConfirmButton {}; com.swordfish.lemuroid.app.flint.ConfirmLearn.onKey!!.invoke(android.view.KeyEvent.KEYCODE_BUTTON_B) })

    /** The button that confirms says B: every hint shows the printed letters. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class)
    @Test fun realLettersSwapped() =
        real("real_letters_swapped", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = { seedLibrary(); com.swordfish.lemuroid.app.flint.FlintPrefs.p(org.robolectric.RuntimeEnvironment.getApplication()).edit().putString("cauldron_letters_swapped", "yes").commit() }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.CONTROLS)) })

    /** The printed letters: nothing changes before an answer; then the print stays right when the layout changes; Hearth's letter counts over it. */
    @Test fun printedLetters() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        freshInstall()
        val l = com.swordfish.lemuroid.app.flint.ButtonLetters
        val p = com.swordfish.lemuroid.app.flint.FlintPrefs
        fun all() = listOf("A", "B", "X", "Y").joinToString("") { l.shown(app, it) }
        assertNull(l.of(app))
        assertEquals("ABXY", all())
        p.setNintendoLayout(app, true)
        assertEquals("as before kit 32: the hints name what a button does", "ABXY", all())
        // the button Android calls B confirms, and it says A: the print is the other way round
        l.answer(app, "A")
        assertEquals("ABXY", all())
        assertEquals("A confirms", com.swordfish.lemuroid.app.flint.ui.buttonLayout(app))
        p.setNintendoLayout(app, false)
        assertEquals("BAYX", all())
        assertEquals("B confirms", com.swordfish.lemuroid.app.flint.ui.buttonLayout(app))
        // Hearth: the button Android calls A confirms, and it says A
        val colors = com.swordfish.lemuroid.app.flint.HearthRow.COLORS.associateWith { "#FF101010" }
        fun hearth(letter: String?) = com.swordfish.lemuroid.app.flint.HearthRow.of(colors + mapOf("format" to "1", "isDark" to "1", "confirm" to "bottom", "confirmLetter" to letter))!!
        assertEquals("A", hearth("A").confirmLetter)
        assertNull(hearth("").confirmLetter)
        assertNull(hearth(null).confirmLetter)
        p.p(app).edit().putBoolean("flint_hearth_buttons", true).putString("cauldron_hearth_theme", hearth("A").text()).commit()
        com.swordfish.lemuroid.app.flint.HearthTheme::class.java.getDeclaredField("loaded").apply { isAccessible = true }.setBoolean(null, false)
        assertEquals("A", l.hearth(app))
        assertEquals("ABXY", all())
        freshInstall()
    }

    /** The one switch of before sets both new ones, and each goes its own way afterwards. */
    @Test fun oneSwitchBecomesTwo() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val p = com.swordfish.lemuroid.app.flint.FlintPrefs
        p.p(app).edit().remove("flint_auto_details").putBoolean("flint_auto_scrape", false).commit()
        assertFalse(p.autoDetails(app))
        p.setAutoScrape(app, true)
        assertFalse("the details stay as they were", p.autoDetails(app))
        p.p(app).edit().remove("flint_auto_details").remove("flint_auto_scrape").commit()
        assertTrue(p.autoDetails(app) && p.autoScrape(app))
    }

    // ---- rc19 ----

    /** System on a phone with the Hearth folder connected: Weekly backup and Include API keys under Back up now, both as they are at first. */
    @Config(application = com.swordfish.lemuroid.app.LemuroidApplication::class, qualifiers = "w576dp-h1280dp-port-mdpi")
    @Test fun realSettingsBackup() =
        real("real_settings_backup", com.swordfish.lemuroid.app.mobile.feature.main.MainActivity::class.java, prepare = {
            seedLibrary()
            val app = org.robolectric.RuntimeEnvironment.getApplication()
            val dir = java.io.File(app.filesDir, "Hearth").apply { mkdirs() }
            com.swordfish.lemuroid.app.flint.FlintPrefs.setSuiteFolder(app, android.net.Uri.fromFile(dir).toString())
        }, then = { it.open(com.swordfish.lemuroid.app.flint.Screen.Settings(com.swordfish.lemuroid.app.flint.ui.SettingsPage.SYSTEM)) })
}
