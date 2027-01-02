package app.hearth.cauldron

import android.app.Activity
import android.view.KeyEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.swordfish.lemuroid.app.flint.Backup
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.flint.Sounds
import com.swordfish.lemuroid.app.flint.Updates
import com.swordfish.lemuroid.app.flint.ui.HEARTH_SETS
import com.swordfish.lemuroid.app.flint.ui.SettingsPage
import com.swordfish.lemuroid.app.flint.ui.accentColors
import com.swordfish.lemuroid.app.flint.ui.accentNames
import com.swordfish.lemuroid.app.flint.ui.palette
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSound
import com.swordfish.lemuroid.app.flint.ui.firelight.FireStill
import com.swordfish.lemuroid.app.flint.ui.firelight.FireTestStill
import com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.fire
import com.swordfish.lemuroid.app.mobile.feature.main.MainActivity
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/** What came with the round 0.3.0-rc31: accents, the chime, the preview of a theme, the keys' window, the small menu, and the settings in every shape. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = com.swordfish.lemuroid.app.LemuroidApplication::class)
class RoundTest : FirelightShots() {
    private val down = KeyEvent.KEYCODE_DPAD_DOWN
    private val b = KeyEvent.KEYCODE_BUTTON_B

    private fun settings(
        name: String,
        page: Int,
        theme: Int = FlintPrefs.THEME_DARK,
        pad: Boolean = true,
        keys: List<Int> = emptyList(),
        prepare: () -> Unit = {},
        after: List<(Activity) -> Unit> = emptyList(),
    ) = real(name, MainActivity::class.java, prepare = { seedLibrary(theme = theme); prepare() }, then = {
        if (pad) controllerInUse(true)
        it.open(Screen.Settings(page))
    }, keys = keys, after = after)

    // ---- the accent on Light ----

    @Test fun accentsOnLight() {
        val want =
            mapOf(
                "Amber" to 0xB7803A, "Mint" to 0x57A08B, "Blue" to 0x4A78B7, "Violet" to 0x7562B7, "Pink" to 0xB75982, "Red" to 0xB74B4B, "Orange" to 0xB77335, "Yellow" to 0xAE9533,
                "Lime" to 0x76A03E, "Cyan" to 0x3599A6, "Grey" to 0x8F9299, "Flare" to 0xB4510A,
            )
        assertEquals(want.keys.toList(), accentNames)
        accentNames.forEachIndexed { i, n ->
            val got = palette(FlintPrefs.THEME_LIGHT, i).fire().accent
            val w = Color(0xFF000000L or want.getValue(n).toLong())
            listOf(got.red to w.red, got.green to w.green, got.blue to w.blue).forEach { (g, x) -> assertTrue("$n: $got", abs(g - x) * 255 <= 1.5f) }
            assertEquals("$n on Dark stays as it is", accentColors[i], palette(FlintPrefs.THEME_DARK, i).accent)
        }
    }

    /** A colour that Hearth sends is darkened already. */
    @Test fun hearthsAccentIsUsedAsItIs() {
        freshInstall()
        hearthShapes(app, "snes=2:3")
        FlintPrefs.p(app).edit().putString("cauldron_hearth_theme", FlintPrefs.p(app).getString("cauldron_hearth_theme", "")!!.replace("mode=dark", "mode=light").replace("isDark=1", "isDark=0").replace("accent=#FFFFA24D", "accent=#FFB77335").replace("bg=#FF140B08", "bg=#FFF5EBDD")).commit()
        com.swordfish.lemuroid.app.flint.HearthTheme::class.java.getDeclaredField("loaded").apply { isAccessible = true }.setBoolean(null, false)
        assertEquals(Color(0xFFB77335), com.swordfish.lemuroid.app.flint.ui.currentPalette(app).fire().accent)
        val sent = com.swordfish.lemuroid.app.flint.ui.hearthPalette(listOf("#FFF5EBDD", "#FF2A1208", "#FF6A4A38", "#FFB77335", "false"))!!
        assertEquals("and with a game Hearth starts", Color(0xFFB77335), sent.fire().accent)
    }

    // ---- the chime ----

    private val heard = java.util.Collections.synchronizedList(ArrayList<FireSound>())

    private fun chimes() = heard.count { it == FireSound.Notify }

    private fun listening(steps: List<(Activity) -> Unit>) {
        Sounds.heard = { heard += it }
        try {
            real("", MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true) }, after = steps)
        } finally {
            Sounds.heard = null
        }
    }

    /** What [act] is heard as, once everything it leads to is over. */
    private fun sound(
        what: String,
        vararg want: FireSound,
        act: (Activity) -> Unit,
    ) = listOf<(Activity) -> Unit>({ a -> heard.clear(); act(a) }, { _ -> assertEquals(what, want.toList(), heard.toList()) })

    private val select = FireSound.Select

    @Test fun theChimeIsForNews() =
        listening(
            sound("a message with an ember, in place of the press", FireSound.Notify) { a -> Sounds.tap(select) { flint(a).say("Done", ok = true) } } +
                sound("with a coal too, whatever else the press did", FireSound.Notify) { a -> Sounds.tap(FireSound.Back) { Sounds.opened(); flint(a).say("Failed", ok = false) } } +
                sound("one that only explains the press is silent", select) { a -> Sounds.tap(select) { flint(a).say("Looking for new games") } } +
                sound("also a moment later", select) { a -> Sounds.tap(select) { flint(a).scope.launch { flint(a).say("There were no saves") } } } +
                sound("later, by itself, it chimes", FireSound.Notify) { a -> frames(20); flint(a).say("No new artwork found") } +
                sound("still downloading", select) { a -> Sounds.tap(select) { flint(a).stillDownloading() } } +
                sound("never while Cauldron isn't on the screen") { a -> flint(a).inFront = false; flint(a).say("Done", ok = true); flint(a).inFront = true } +
                sound("B again to close") { a -> flint(a).backOrClose(true); flint(a).dropCloseHint() },
        )

    /** A row that Hearth sets: a finger gets the message, the controller's A nothing at all, no sound and no hint. */
    @Test fun aRowThatHearthSets() {
        Sounds.heard = { heard += it }
        try {
            settings("", SettingsPage.LOOK, prepare = { hearthShapes(app, "snes=4:3,favorites=2:3"); FlintPrefs.p(app).edit().putBoolean("flint_follow_hearth", true).commit() }, after = listOf(
                // found while the page is open: its rows change, so it is opened again
                { a -> hearthFound(); flint(a).open(Screen.Settings(SettingsPage.SYSTEM)) },
                { a -> flint(a).open(Screen.Settings(SettingsPage.LOOK)) },
                { a ->
                    assertTrue("" + focused(a), "Theme" in focused(a))
                    assertFalse("" + hints(a), hints(a).any { it.startsWith("A,") })
                    heard.clear()
                    flint(a).toast = null
                    key(a, KeyEvent.KEYCODE_DPAD_CENTER)
                    key(a, KeyEvent.KEYCODE_ENTER)
                },
                { a ->
                    assertEquals("A says nothing", null, flint(a).toast)
                    assertEquals("and makes no sound", emptyList<FireSound>(), heard.toList())
                    val r = nodes(a, true).first { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && "Theme" in n.said() }.boundsInWindow
                    finger(a, r.center.x, r.center.y)
                    assertEquals(HEARTH_SETS, flint(a).toast)
                    assertEquals("no chime", 0, chimes())
                },
            ))
        } finally {
            Sounds.heard = null
        }
    }

    // ---- vibration ----

    /** Off at first; on, one tick for each move, none when a page moves the focus by itself. In a backup, and an old one without it leaves it as it is. */
    @Test fun vibration() {
        freshInstall()
        assertFalse(FlintPrefs.vibration(app))
        Sounds.reload(app)
        assertEquals(null, Sounds.tick)
        val old = Backup.write(app, emptyList())
        assertFalse("cauldron_vibration" in old.toString())
        FlintPrefs.setVibration(app, true)
        val new = Backup.write(app, emptyList())
        Backup.readSettings(app, old)
        assertTrue("an old backup leaves it", FlintPrefs.vibration(app))
        FlintPrefs.setVibration(app, false)
        Backup.readSettings(app, old)
        assertFalse(FlintPrefs.vibration(app))
        Backup.readSettings(app, new)
        assertTrue("a new one brings it back", FlintPrefs.vibration(app))
        Sounds.reload(app)
        assertTrue(Sounds.tick != null)
        var n = 0
        Sounds.tick = { n++ }
        Sounds.quiet(60_000)
        Sounds.move()
        assertEquals("not by itself", 0, n)
        Sounds::class.java.getDeclaredField("quietUntil").apply { isAccessible = true }.setLong(null, 0L)
        Sounds.move()
        assertEquals(1, n)
        FlintPrefs.p(app).edit().remove("cauldron_vibration").commit()
        Sounds.reload(app)
    }

    // ---- accounts and keys ----

    private fun someKeys() {
        FlintPrefs.setKey(app, "SteamGridDB", "not-a-real-key")
        FlintPrefs.setKeyRefused(app, "not-a-real-key")
        FlintPrefs.setKey(app, "TheGamesDB", "x")
        FlintPrefs.setKey(app, "IGDB", "my-id:x")
    }

    private fun keysWindow(
        name: String,
        theme: Int = FlintPrefs.THEME_DARK,
    ) = settings(name, SettingsPage.ARTWORK, theme, prepare = ::someKeys, after = listOf { a -> press(a, "Accounts and keys") })

    @Test fun realKeys() = keysWindow("real_keys")

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realKeys43() = keysWindow("real_keys_43", FlintPrefs.THEME_LIGHT)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realKeysSquare() = keysWindow("real_keys_square")

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realKeysUpright() = keysWindow("real_keys_upright")

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realKeysPhoneSideways() = keysWindow("real_keys_phone_sideways")

    /** Opening and leaving writes nothing; the focus comes back to the row; a part changes alone; a sign that would break it is refused. */
    @Test fun aKeyInItsWindow() =
        settings("", SettingsPage.ARTWORK, prepare = ::someKeys, after = listOf(
            { a -> assertTrue("" + onScreen(a), "3 of 8 set" in onScreen(a)); press(a, "Accounts and keys") },
            { a ->
                assertTrue("" + onScreen(a), "Not accepted" in onScreen(a))
                press(a, "IGDB client id")
            },
            { a ->
                val d = flint(a).dialog as Dlg.Text
                assertEquals("my-id", d.value)
                assertFalse("it can be read", d.secret)
                flint(a).dialog = null
                d.onDone(" my-id ")
            },
            { a ->
                assertEquals("my-id:x", FlintPrefs.key(app, "IGDB"))
                assertTrue("" + focused(a), "IGDB client id" in focused(a))
                press(a, "IGDB client id")
            },
            { a ->
                val d = flint(a).dialog as Dlg.Text
                flint(a).dialog = null
                d.onDone("a:b")
                assertTrue("" + flint(a).toast, "\":\"" in flint(a).toast.orEmpty())
            },
            { a ->
                assertEquals("nothing was saved", "my-id:x", FlintPrefs.key(app, "IGDB"))
                press(a, "IGDB client secret")
            },
            { a -> val d = flint(a).dialog as Dlg.Text; assertTrue("dots", d.secret); flint(a).dialog = null; d.onDone("") },
            { a -> assertEquals("the place stays", "my-id:", FlintPrefs.key(app, "IGDB")); key(a, b) },
            { a ->
                assertEquals(null, flint(a).dialog)
                assertTrue("back on its row: " + focused(a), "Accounts and keys" in focused(a))
                assertTrue("" + onScreen(a), "2 of 8 set" in onScreen(a))
            },
        ))

    /** The search finds each of the eight, and what they were called before, and opens the window on it. */
    @Test fun theSearchFindsTheKeys() {
        val all = com.swordfish.lemuroid.app.flint.ui.settingsEntries
        com.swordfish.lemuroid.app.flint.Keys.parts.forEach { p -> assertTrue(p.title, all.any { it.title == p.title && it.key == p.title }) }
        fun finds(q: String) = all.filter { it.title.contains(q, true) || it.where.contains(q, true) || it.also.contains(q, true) }.map { it.title }
        assertTrue("IGDB client id" in finds("IGDB key"))
        assertTrue("Replace artwork and details" in finds("Get again"))
        assertTrue("Get artwork for new games" in finds("Wide capsule"))
        assertTrue("Get artwork for new games" in finds("Wide cover"))
        assertTrue("Vibration" in finds("vibr"))
        real("", MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true); com.swordfish.lemuroid.app.flint.ui.openSetting(it, all.first { e -> e.title == "ScreenScraper user name" }) }, after = listOf(
            { a -> assertTrue("" + flint(a).dialog, flint(a).dialog is Dlg.Keys); assertTrue("" + focused(a), "ScreenScraper user name" in focused(a)); key(a, b) },
            { a -> assertTrue("" + focused(a), "Accounts and keys" in focused(a)) },
        ))
    }

    // ---- notifications ----

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realAccess() =
        real("real_access_43", MainActivity::class.java, prepare = { seedLibrary(); FlintPrefs.setNotificationsRefused(app, true) }, then = {
            controllerInUse(true)
            com.swordfish.lemuroid.app.flint.ui.openSetting(it, com.swordfish.lemuroid.app.flint.ui.settingsEntries.first { e -> e.title == "Notifications" })
        }, after = listOf(
            { a ->
                val r = focused(a)
                assertTrue("" + r, "Notifications" in r && "Allow in Android settings" in r && "Not allowed" in r && "\u203A" in r)
                press(a, "Notifications")
            },
            { a -> assertTrue("Cauldron's own window first: " + flint(a).dialog, flint(a).dialog is Dlg.Notifications); assertTrue("" + onScreen(a), onScreen(a).any { "Android's settings open next" in it }); key(a, b) },
        ))

    // ---- the small menu on X, and the glass ----

    /** What lies behind a menu: the same page without it. */
    private fun behind(a: Activity): android.graphics.Bitmap {
        val v = a.window.decorView
        val bmp = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(bmp))
        return bmp
    }

    private fun glass(
        name: String,
        theme: Int,
        open: (Activity) -> Unit,
    ) = real(name, MainActivity::class.java, prepare = { seedLibrary(theme = theme); FlintPrefs.setSeeThrough(app, true) }, then = { controllerInUse(true) }, after = listOf(
        { a -> FireStill.test = FireTestStill(behind(a)); open(a) },
        { a -> assertTrue("" + flint(a).dialog, flint(a).dialog != null) },
    ))

    @Test fun realGlassStartDark() = glass("real_glass_start_dark", FlintPrefs.THEME_DARK) { a -> flint(a).dialog = Dlg.StartMenu }

    @Test fun realGlassStartLight() = glass("real_glass_start_light", FlintPrefs.THEME_LIGHT) { a -> flint(a).dialog = Dlg.StartMenu }

    private fun beside(a: Activity) {
        key(a, KeyEvent.KEYCODE_DPAD_RIGHT)
        frames(16)
        key(a, KeyEvent.KEYCODE_BUTTON_X)
    }

    @Test fun realGlassGameDark() = glass("real_glass_game_dark", FlintPrefs.THEME_DARK, ::beside)

    @Test fun realGlassGameLight() = glass("real_glass_game_light", FlintPrefs.THEME_LIGHT, ::beside)

    /** Beside the game and never over it; between the header and the bar; 300 wide. [room]: one of its sides has room. */
    private fun place(room: Boolean) =
        real("", MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true) }, after = listOf(::beside, { a ->
            val item = flint(a).menuAt!!
            val rows = nodes(a, true).filter { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && n.said().firstOrNull() in listOf("Play", "Favorite") && n.size.width > 200 * unit }.map { it.boundsInWindow }
            val left = rows.minOf { it.left } - 8 * unit
            val right = rows.maxOf { it.right } + 8 * unit
            assertEquals("300 wide", 300f, (right - left) / unit, 2f)
            val w = a.window.decorView.width
            assertTrue("$left to $right of $w", left >= 11 * unit && right <= w - 11 * unit)
            if (room) assertTrue("beside $item: $left to $right", left >= item.right || right <= item.left) else assertEquals("in the middle", w / 2f, (left + right) / 2, 2f)
            assertTrue(rows.minOf { it.top } >= 56 * unit)
        }))

    @Test fun theMenuStandsBesideTheGame() = place(true)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun theMenuStandsInTheMiddle() = place(false)

    // ---- the tour's buttons ----

    /** "Back", right beside it "Skip tour", "Next" at the far right: in one line, or alone below at the right. */
    private fun tourButtons(one: Boolean) =
        real("", MainActivity::class.java, prepare = { seedLibrary() }, then = { it.tour = 2 }, after = listOf { a ->
            fun at(w: String) = nodes(a, true).last { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && n.said() == listOf(w) }.boundsInWindow
            val back = at("Back")
            val skip = at("Skip tour")
            val next = at("Next")
            assertEquals("beside each other", 10f, (skip.left - back.right) / unit, 1f)
            assertEquals(back.center.y, skip.center.y, 2f)
            assertTrue("$next isn't at the right of $skip", next.right > skip.right)
            if (one) assertEquals("one line", back.center.y, next.center.y, 2f) else assertTrue("below", next.top > back.bottom)
        })

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun tourButtonsOnAPhone() = tourButtons(true)

    @Config(qualifiers = "w600dp-h600dp-mdpi")
    @Test fun tourButtonsOnANarrowCard() {
        FlintPrefs.p(app)
        real("real_tour_3_buttons", MainActivity::class.java, prepare = { seedLibrary(); FlintPrefs.setControllerMode(app, 2) }, then = { it.tour = 2 }, after = listOf { _ -> FlintPrefs.setControllerMode(app, 0) })
    }

    // ---- the settings and the library in every shape, on Light and AMOLED ----

    @Test fun realThemePreview() = settings("real_theme_preview", SettingsPage.LOOK, keys = List(3) { down }, after = listOf { a -> assertTrue("" + onScreen(a), "PREVIEW \u00B7 FOLLOW SYSTEM" in onScreen(a)) })

    @Test fun realThemePreviewLight() = settings("real_theme_preview_light", SettingsPage.LOOK, FlintPrefs.THEME_LIGHT, keys = listOf(down))

    /** From a theme on to the colours: "About this setting" is back. */
    @Test fun thePreviewGoesWithTheFocus() =
        settings("", SettingsPage.LOOK, after = listOf(
            { a -> assertTrue("" + onScreen(a), "PREVIEW \u00B7 LIGHT" in onScreen(a)); repeat(4) { key(a, down); frames(6) } },
            { a -> assertTrue("" + onScreen(a), "ABOUT THIS SETTING" in onScreen(a) && onScreen(a).none { it.startsWith("PREVIEW") }) },
        ))

    /** "Sound and feel" with "Vibration". */
    @Test fun realFeel() = settings("real_sound_and_feel", SettingsPage.LOOK, after = listOf { a -> repeat(12) { if ("Vibration" !in focused(a)) { key(a, down); frames(10) } }; assertTrue("" + focused(a), "Vibration" in focused(a)) })

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realSettings43Light() = settings("real_settings_look_43_light", SettingsPage.LOOK, FlintPrefs.THEME_LIGHT)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realSettings43Amoled() = settings("real_settings_artwork_43_amoled", SettingsPage.ARTWORK, FlintPrefs.THEME_AMOLED)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realSettingsSquareLight() = settings("real_settings_controls_square_light", SettingsPage.CONTROLS, FlintPrefs.THEME_LIGHT)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realSettingsSquareAmoled() = settings("real_settings_system_square_amoled", SettingsPage.SYSTEM, FlintPrefs.THEME_AMOLED)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realSettingsUprightLight() = settings("real_settings_look_upright_light", SettingsPage.LOOK, FlintPrefs.THEME_LIGHT, pad = false)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realSettingsUprightAmoled() = settings("real_settings_system_upright_amoled", SettingsPage.SYSTEM, FlintPrefs.THEME_AMOLED, pad = false)

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realSettingsSidewaysLight() = settings("real_settings_playing_sideways_light", SettingsPage.PLAYING, FlintPrefs.THEME_LIGHT)

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realSettingsSidewaysAmoled() = settings("real_settings_look_sideways_amoled", SettingsPage.LOOK, FlintPrefs.THEME_AMOLED)

    private fun library(
        name: String,
        theme: Int,
        pad: Boolean = true,
    ) = real(name, MainActivity::class.java, prepare = { seedLibrary(theme = theme) }, then = { if (pad) controllerInUse(true) })

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realLibrary43Light() = library("real_library_43_light", FlintPrefs.THEME_LIGHT)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realLibrary43Amoled() = library("real_library_43_amoled", FlintPrefs.THEME_AMOLED)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realLibrarySquareLight() = library("real_library_square_light", FlintPrefs.THEME_LIGHT)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realLibrarySquareAmoled() = library("real_library_square_amoled", FlintPrefs.THEME_AMOLED)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realLibraryUprightLight() = library("real_library_upright_light", FlintPrefs.THEME_LIGHT, pad = false)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realLibraryUprightAmoled() = library("real_library_upright_amoled", FlintPrefs.THEME_AMOLED, pad = false)

    // ---- a change shows at once ----

    /** What a row shows: its words, and "On" or "Off" of a switch. */
    private fun shows(n: SemanticsNode) = n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + listOfNotNull(n.config.getOrNull(SemanticsProperties.StateDescription))

    private fun rowsOf(a: Activity) = nodes(a, true).filter { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && shows(n).isNotEmpty() && generateSequence(n.parent) { it.parent }.any { it.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null } }

    /**
     * Presses every row of the page that is open: a switch has to turn, and a row that opens a choice has to show the next one, without
     * leaving the page. [window] is the open choice, [close] closes it. Gives how many rows could be changed, and adds to [bad] what stayed as it was.
     */
    private fun everyChange(
        a: Activity,
        page: String,
        window: () -> Dlg?,
        close: () -> Unit,
        bad: MutableList<String>,
        skip: Set<String> = emptySet(),
    ): Int {
        var changed = 0
        rowsOf(a).map { shows(it).first() }.distinct().filter { it !in skip }.forEach { title ->
            fun row() = rowsOf(a).firstOrNull { shows(it).first() == title }
            val n = row() ?: return@forEach
            val before = shows(n)
            val switch = n.config.getOrNull(SemanticsProperties.StateDescription)
            if (switch == null && "\u203A" !in before) return@forEach
            n.config.getOrNull(SemanticsActions.OnClick)!!.action!!.invoke()
            frames(12)
            val d = window()
            val chosen = if (d is Dlg.Pick && d.index >= 0 && d.options.size > 1) (d.index + 1) % d.options.size else null
            if (d != null) {
                close()
                if (chosen != null) (d as Dlg.Pick).onPick(chosen)
                frames(20)
                // what a choice asks next ("Restart now")
                if (window() != null) close()
                frames(12)
            }
            if (switch == null && chosen == null) return@forEach
            changed++
            val after = row()?.let { shows(it) }
            if (after != null && after == before) bad += "$page: \"$title\" still shows $before"
            // as it was again: the next row, and what the app remembers in memory for the next test (a simulated screen)
            if (switch != null) row()?.config?.getOrNull(SemanticsActions.OnClick)?.action?.invoke() else (d as Dlg.Pick).onPick(d.index)
            frames(12)
            if (window() != null) { close(); frames(12) }
        }
        return changed
    }

    /** In the pause menu: Picture, Controller and Core options. */
    @Test fun everyChangeInTheGameShowsAtOnce() {
        val bad = ArrayList<String>()
        real("", com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity::class.java, prepare = { seedLibrary() }, intent = {
            val key = com.swordfish.lemuroid.lib.library.GameSystem.all().flatMap { it.systemCoreConfigs }.flatMap { it.exposedSettings }.filter { it.values.isEmpty() }.distinctBy { it.key }.distinctBy { app.getString(it.titleId) }.take(2)

            fun option(
                i: Int,
                name: String,
                values: List<String>,
            ) = com.swordfish.lemuroid.app.shared.coreoptions.LemuroidCoreOption(key[i], com.swordfish.lemuroid.app.shared.coreoptions.CoreOption(com.swordfish.lemuroid.lib.core.CoreVariable(key[i].key, values[0]), name, values))
            pauseIntent().putExtra(com.swordfish.lemuroid.app.shared.GameMenuContract.EXTRA_CORE_OPTIONS, arrayOf(option(0, "A switch", listOf("disabled", "enabled")), option(1, "A choice", listOf("a", "b", "c"))))
        }, after = listOf { a ->
            val nav = a.javaClass.getDeclaredField("flintNav").apply { isAccessible = true }.get(a) as com.swordfish.lemuroid.app.flint.ui.GameMenuNav
            // the tiles of the menu itself: those that don't go back to the game
            listOf("Show frame rate", "Touch controls").forEach { title ->
                fun tile() = nodes(a, true).first { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && title in shows(n) }
                val before = shows(tile())
                tile().config.getOrNull(SemanticsActions.OnClick)!!.action!!.invoke()
                frames(12)
                if (shows(tile()) == before) bad += "the tile \"$title\" still shows $before"
            }
            nav.page = "settings"
            listOf("Picture" to 3, "Controller" to 6, "Core options" to 2).forEachIndexed { i, (page, least) ->
                nav.tab = i
                frames(20)
                val n = everyChange(a, page, { nav.pick }, { nav.pick = null }, bad)
                if (n < least) bad += "only $n rows on $page"
            }
        })
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    /** In the settings, every page, and on a platform's own page. */
    @Test fun everyChangeInTheSettingsShowsAtOnce() {
        val bad = ArrayList<String>()
        real("", MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true) }, after = listOf { a ->
            val st = flint(a)
            var all = 0
            val pages = listOf("Library" to SettingsPage.LIBRARY, "Artwork" to SettingsPage.ARTWORK, "Playing" to SettingsPage.PLAYING, "Hearth" to SettingsPage.HEARTH, "Look and sound" to SettingsPage.LOOK, "Controls" to SettingsPage.CONTROLS, "Controllers" to SettingsPage.CONTROLLERS, "System" to SettingsPage.SYSTEM)
            (pages.map { (n, p) -> n to Screen.Settings(p) } + ("SNES" to Screen.SystemPage("SNES"))).forEach { (name, page) ->
                st.open(page)
                frames(30)
                all += everyChange(a, name, { st.dialog }, { st.dialog = null }, bad)
                st.back()
                frames(20)
            }
            assertTrue("only $all rows", all >= 25)
        })
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    /** "How it plays" of a game: its shader. */
    @Test fun theShaderOfAGameShowsAtOnce() =
        real("", MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true); it.dialog = Dlg.HowItPlays(sampleGame("Super Metroid")) }, after = listOf(
            { a -> press(a, "Shader") },
            { a -> val d = flint(a).dialog as Dlg.Pick; flint(a).dialog = null; d.onPick(2) },
            { a ->
                assertTrue("" + flint(a).dialog, flint(a).dialog is Dlg.HowItPlays)
                val row = nodes(a, true).first { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && "Shader" in n.said() }
                assertFalse("" + shows(row), "Default" in shows(row))
            },
        ))
}
