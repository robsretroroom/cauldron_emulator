package app.hearth.cauldron

import android.app.Activity
import android.view.KeyEvent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.swordfish.lemuroid.app.flint.Backup
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.HearthTheme
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.flint.ui.MenuRows
import com.swordfish.lemuroid.app.flint.ui.SettingsPage
import com.swordfish.lemuroid.app.flint.ui.firelight.FireMenuSpec
import com.swordfish.lemuroid.app.flint.ui.firelight.FireSettingWords
import com.swordfish.lemuroid.app.flint.ui.seeThroughNow
import com.swordfish.lemuroid.app.mobile.feature.main.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/** What came with the round 0.3.0-rc33: the page's bar behind the menu on X, the one place of the sign for running work, see-through menus from Hearth. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = com.swordfish.lemuroid.app.LemuroidApplication::class)
class Round33Test : FirelightShots() {
    private val b = KeyEvent.KEYCODE_BUTTON_B
    private val x = KeyEvent.KEYCODE_BUTTON_X
    private val start = KeyEvent.KEYCODE_BUTTON_START

    private fun shot(
        name: String,
        theme: Int = FlintPrefs.THEME_DARK,
        pad: Boolean = true,
        showcase: Boolean = false,
        prepare: () -> Unit = {},
        vararg after: (Activity) -> Unit,
    ) = real(name, MainActivity::class.java, prepare = { seedLibrary(theme = theme, showcase = showcase); prepare() }, then = { if (pad) controllerInUse(true) }, after = after.toList())

    private fun picture(a: Activity): android.graphics.Bitmap {
        val v = a.window.decorView
        val bmp = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(bmp))
        return bmp
    }

    /** The hints of the bar with their places. */
    private fun bar(a: Activity) = hints(a).map { h -> h to nodes(a, true).last { h in it.said() }.boundsInWindow }

    // ---- the menu on X ----

    /** The lower edge of the open menu: from the bar upwards the first point that has the menu's own colour, below the middle of the last row. */
    private fun lowerEdge(a: Activity): Int {
        fun list(n: androidx.compose.ui.semantics.SemanticsNode) = generateSequence(n.parent) { it.parent }.firstOrNull { it.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null }?.id
        val all = nodes(a, true).filter { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && list(n) != null }
        // the first row of either menu; the library's list behind it has rows too
        val menu = list(all.last { it.said().firstOrNull() in listOf("Play", "Continue", "Settings") })
        val rows = all.filter { list(it) == menu && it.boundsInWindow.height > 0 }
        val row = rows.last().boundsInWindow
        val p = picture(a)
        val at = row.center.x.toInt()
        // beside the first row
        val own = rows.first().boundsInWindow.let { p.getPixel((it.left - 4 * unit).toInt(), it.center.y.toInt()) }
        return (p.height - 1 downTo 0).first { y -> p.getPixel(at, y) == own && p.getPixel(at, y - 3) == own }
    }

    private fun grey(c: Int) = android.graphics.Color.red(c) + android.graphics.Color.green(c) + android.graphics.Color.blue(c)

    /** How bright the ground of a hint's key is: a point in the key above its letter. */
    private fun key(
        a: Activity,
        p: android.graphics.Bitmap,
        hint: String,
    ): Int = nodes(a, true).last { hint in it.said() }.boundsInWindow.let { grey(p.getPixel((it.left + 20 * unit).toInt(), (it.center.y - 14 * unit).toInt())) }

    private fun menuOnX(
        name: String = "",
        showcase: Boolean = false,
        open: List<(Activity) -> Unit> = emptyList(),
        startMenu: Boolean = true,
    ) = shot(name, showcase = showcase, after = (open + listOf<(Activity) -> Unit>({ a ->
        val st = flint(a)
        val before = bar(a)
        assertTrue("" + before, before.any { it.first == "X, Options" })
        val page = picture(a)
        val lit = key(a, page, "X, Options")
        key(a, x)
        // from the first picture on it stands in its place
        for (i in 0 until 12) { frames(1); if (st.dialog != null && nodes(a, true).any { it.said().firstOrNull() == "Favorite" && it.config.getOrNull(SemanticsActions.OnClick) != null }) break }
        val first = lowerEdge(a)
        frames(16)
        assertTrue("X opens: " + st.dialog, st.dialog is Dlg.Options)
        assertEquals("the page's hints stay, each in its place", before, bar(a))
        val edge = lowerEdge(a)
        assertEquals("it doesn't move", first, edge)
        // its border, 1.5 wide, is not its ground
        assertEquals("60 over the screen's edge", a.window.decorView.height - (FireMenuSpec.LOW.value + 1.5f) * unit, edge.toFloat(), 2.5f)
        val p = picture(a)
        assertTrue("X Options stays lit: " + key(a, p, "X, Options") + " of " + lit, key(a, p, "X, Options") > lit * 0.95f)
        val other = before.first { it.first != "X, Options" }.first
        assertTrue("$other is dimmed", key(a, p, other) < key(a, page, other) * 0.85f)
        key(a, x)
        frames(24)
        assertEquals("X closes", null, st.dialog)
        assertEquals("and the page is as before", before, bar(a))
        key(a, x)
        frames(16)
        assertTrue("and opens again", st.dialog is Dlg.Options)
        key(a, b)
        frames(20)
        assertEquals("B closes", null, st.dialog)
        if (startMenu) {
            key(a, start)
            frames(16)
            assertEquals(Dlg.StartMenu, st.dialog)
            assertEquals("both menus end on one line", edge.toFloat(), lowerEdge(a).toFloat(), 1f)
            key(a, start)
            frames(20)
            assertEquals(null, st.dialog)
        }
        // a finger on a dimmed hint, on the lit one and beside the menu only closes it
        listOf(other, "X, Options").forEach { h ->
            key(a, x)
            frames(16)
            bar(a).first { it.first == h }.second.center.let { finger(a, it.x, it.y) }
            frames(24)
            assertEquals("a finger on $h", null, st.dialog)
        }
        // not opened with X: nothing in the bar is lit
        st.dialog = Dlg.Options(sampleGame("Super Metroid"))
        frames(16)
        val q = picture(a)
        assertTrue("nothing is lit", key(a, q, "X, Options") < lit * 0.85f)
        st.dialog = null
        frames(20)
        key(a, x)
        frames(16)
    })).toTypedArray())

    @Test fun theMenuOnX() = menuOnX()

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun theMenuOnX43() = menuOnX()

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun theMenuOnXSquare() = menuOnX()

    @Config(qualifiers = "w720dp-h480dp-land-mdpi")
    @Test fun realMenuOnX32() = menuOnX("real_menu_on_x_32")

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun theMenuOnXSideways() = menuOnX()

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun theMenuOnXUpright() = menuOnX()

    @Test fun realMenuOnXShowcase() = menuOnX("real_menu_on_x_showcase", showcase = true)

    @Test fun realMenuOnXPage() = menuOnX("real_menu_on_x_page", open = listOf { a -> flint(a).open(Screen.GamePage(sampleId("Super Metroid"))) }, startMenu = false)

    @Test fun realMenuOnXSearch() =
        menuOnX("real_menu_on_x_search", startMenu = false, open = listOf(
            { a -> flint(a).open(Screen.Search) },
            { a -> listOf("s", "u", "p", "e", "r").forEach { press(a, it); frames(4) } },
            { a -> key(a, KeyEvent.KEYCODE_BUTTON_R1) },
        ))

    /** On a phone used by touch both menus stand 12 over Random, Search and Menu. */
    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realMenuOnXTouch() =
        shot("real_menu_on_x_touch", pad = false, after = arrayOf({ a ->
            val st = flint(a)
            st.dialog = Dlg.Options(sampleGame("Super Metroid"))
            frames(16)
            val edge = lowerEdge(a)
            val buttons = nodes(a, true).first { "Random" in it.said() }.boundsInWindow.top
            assertTrue("over the buttons: $edge, $buttons", edge < buttons && edge > buttons - 20 * unit)
            st.dialog = null
            frames(20)
            st.dialog = Dlg.StartMenu
            frames(16)
            assertEquals("both on one line", edge.toFloat(), lowerEdge(a).toFloat(), 1f)
            st.dialog = null
            frames(20)
            st.dialog = Dlg.Options(sampleGame("Super Metroid"))
        }))

    /**
     * The menu on X with one row more each time, up to far more than fit: always on the line; below the header as long as it fits there; over the header when it doesn't, to 12 from the top or
     * below the strip; and it scrolls only when that isn't enough either.
     */
    private fun everyLength(upright: Boolean = false) {
        freshInstall()
        FlintPrefs.p(app).edit().putBoolean("flint_setup_done", true).putBoolean("flint_animations", false).commit()
        var n by androidx.compose.runtime.mutableStateOf(1)
        var px = 1f
        rule.setContent {
            com.swordfish.lemuroid.app.flint.ui.FlintTheme {
                com.swordfish.lemuroid.app.flint.ui.firelight.cauldron.ProvideFire {
                    com.swordfish.lemuroid.app.flint.ui.HearthScale {
                        px = androidx.compose.ui.platform.LocalDensity.current.density
                        androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.fillMaxSize()) { if (upright) com.swordfish.lemuroid.app.flint.ui.StatusStrip() }
                        com.swordfish.lemuroid.app.flint.ui.MenuOnX(null, false, androidx.compose.ui.Modifier.testTag("menu")) {
                            com.swordfish.lemuroid.app.flint.ui.DialogTitle("A game")
                            MenuRows { repeat(n) { i -> row { com.swordfish.lemuroid.app.flint.ui.SettingRow("Row $i") {} } } }
                        }
                    }
                }
            }
        }
        val all = ArrayList<String>()
        val bad = ArrayList<String>()
        var first = 0f
        var step = 0f
        var over = 0
        var scrolled = 0
        for (rows in 1..22) {
            n = rows
            repeat(3) { rule.waitForIdle(); layOut(); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(100)) }
            rule.waitForIdle()
            val node = rule.onNodeWithTag("menu").fetchSemanticsNode()
            val box = node.boundsInRoot
            val high = rule.onRoot().fetchSemanticsNode().size.height
            val line = high - FireMenuSpec.LOW.value * px
            val strip = if (upright) 24 * px else 0f
            val list = rule.onNode(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)).fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
            val scrolls = list.maxValue() > 0.5f
            if (rows == 1) first = box.height
            if (rows == 2) step = box.height - first
            val whole = first + step * (rows - 1)
            val below = line - strip - 56 * px
            val most = line - strip - 12 * px
            all += "$rows rows: ${box.top.toInt()} to ${box.bottom.toInt()}, whole ${whole.toInt()}, below the header ${below.toInt()}, most ${most.toInt()}, scrolls $scrolls"
            if (abs(box.bottom - line) > 2) bad += "$rows: not on the line, ${box.bottom} and $line"
            if (whole <= below - 2 && (box.top < strip + 56 * px - 2 || scrolls)) bad += "$rows: it fits below the header"
            if (whole > below + 2 && whole <= most - 2) { over++; if (scrolls || abs(box.height - whole) > 3) bad += "$rows: it fits over the header, whole" }
            if (whole > most + 2) { scrolled++; if (!scrolls) bad += "$rows: too long, it has to scroll" }
            if (box.top < strip + 12 * px - 2) bad += "$rows: over the top, ${box.top}"
            // what rc32 had room for: 68 from the lower edge up to 56 from the top
            if (whole <= high - (68 + 56) * px - 2 && scrolls) bad += "$rows: it didn't scroll in rc32"
        }
        println("MENU " + all.joinToString("\nMENU "))
        assertTrue((bad + all).joinToString("\n"), bad.isEmpty())
        assertTrue("some go over the header, some scroll: $over, $scrolled\n" + all.joinToString("\n"), over > 0 && scrolled > 0)
    }

    @Test fun everyLengthOfTheMenu() = everyLength()

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun everyLengthOfTheMenu43() = everyLength()

    @Config(qualifiers = "w720dp-h480dp-land-mdpi")
    @Test fun everyLengthOfTheMenu32() = everyLength()

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun everyLengthOfTheMenuSquare() = everyLength()

    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun everyLengthOfTheMenuClassic() = everyLength()

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun everyLengthOfTheMenuSideways() = everyLength()

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun everyLengthOfTheMenuUpright() = everyLength(upright = true)

    // ---- the sign for running work ----

    private fun signs(a: Activity) = nodes(a, true).filter { n -> n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { it == "Artwork 48 of 112" } }

    private val pages =
        listOf(
            Screen.Library, Screen.Search, Screen.Settings(SettingsPage.HOME), Screen.Settings(SettingsPage.LOOK), Screen.Settings(SettingsPage.SYSTEM), Screen.Settings(SettingsPage.SEARCH),
            Screen.Cores, Screen.SystemPage(com.swordfish.lemuroid.lib.library.MetaSystemID.SNES.name), Screen.Licences,
        )

    /** Every page with and without work: nothing but the sign differs, not by a pixel; there is one, never two, and no button or word of the page lies under it. */
    private fun everywhere(
        pad: Boolean,
        /** How many signs a game's page has: only held upright, in the strip. */
        onGame: Int,
        /** Where four hints fill the bar: "Page" goes while the sign is there (Paul, 2 January). */
        full: Screen? = null,
    ) = shot("", pad = pad, after = arrayOf({ a ->
        val st = flint(a)
        val v = a.window.decorView
        val upright = v.height > v.width * 1.05f
        val bad = ArrayList<String>()
        (pages + Screen.GamePage(sampleId("Super Metroid"))).forEach { page ->
            st.open(page)
            frames(20)
            Thread.sleep(150)
            frames(20)
            // until the page stands still: its pictures are read beside the screen
            var before = picture(a)
            for (i in 0 until 40) {
                Thread.sleep(60)
                frames(10)
                val next = picture(a)
                val same = next.sameAs(before)
                before = next
                if (same && i > 2) break
            }
            val said = hints(a)
            st.activity = "Artwork and details 48 of 112"
            frames(16)
            val s = signs(a)
            val want = if (page is Screen.GamePage) onGame else 1
            if (hints(a) != (if (page == full) said - "L1 or R1, Page" else said)) bad += "$page: $said, with work ${hints(a)}"
            if (s.size != want) bad += "$page: ${s.size} signs"
            val busy = picture(a)
            val box = s.firstOrNull()?.boundsInWindow
            var out = 0
            val where = android.graphics.Rect()
            for (y in 0 until v.height) for (px in 0 until v.width) {
                if (before.getPixel(px, y) != busy.getPixel(px, y) && (box == null || px < box.left - 12 * unit || px > box.right + 12 * unit || y < box.top - 2 * unit || y > box.bottom + 2 * unit)) { if (out++ == 0) where.set(px, y, px, y) else where.union(px, y) }
            }
            if (out > 0 && page != full) bad += "$page: $out points beside the sign changed, in $where"
            if (box != null) {
                if (upright && (box.bottom > 30 * unit || box.left > v.width / 3f)) bad += "$page: not in the strip, $box"
                if (!upright && (box.top < v.height - 140 * unit || box.right > v.width / 2f)) bad += "$page: not at the bottom left, $box"
                nodes(a, true).filter { it.id != s[0].id && it.config.getOrNull(SemanticsActions.OnClick) != null && it.config.getOrNull(SemanticsActions.ScrollBy) == null && hints(a).any { h -> h in it.said() } && it.boundsInWindow.overlaps(box.deflate(4 * unit)) }
                    .forEach { bad += "$page: over ${it.said()}" }
                finger(a, box.center.x, box.center.y)
                frames(12)
                if (st.dialog != Dlg.Work) bad += "$page: a finger on it gives ${st.dialog}"
                val open = signs(a).size
                if (upright && open != 1) bad += "$page: in the strip it stays, $open"
                if (!upright && hints(a).isNotEmpty() && open != 0) bad += "$page: with a window open the bar has none, $open"
                st.dialog = null
                frames(12)
            }
            st.activity = null
            frames(16)
        }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }))

    @Test fun everyPage() = everywhere(true, 0)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun everyPage43() = everywhere(true, 0)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun everyPageSquare() = everywhere(true, 0, full = Screen.Settings(SettingsPage.HOME))

    /** The same with the ember alone, where nobody knows how much there is: it takes the room of the percentage. */
    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun emberAloneSquare() =
        shot("real_work_library_square_ember", after = arrayOf({ a ->
            val before = bar(a)
            assertTrue("" + before, before.any { it.first == "X, Options" })
            flint(a).updatingCores = true
            frames(16)
            assertEquals("no hint moves", before, bar(a))
            assertTrue(nodes(a, true).any { "Updating cores" in it.said() })
        }))

    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun everyPageClassic() = everywhere(true, 0)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun everyPage43Touch() = everywhere(false, 0)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun everyPageSquareTouch() = everywhere(false, 0)

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun everyPageSideways() = everywhere(false, 0)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun everyPageUpright() = everywhere(false, 1)

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun everyPageUprightPad() = everywhere(true, 1)

    private fun work(
        name: String,
        page: Screen?,
        pad: Boolean = true,
        showcase: Boolean = false,
        menu: Boolean = false,
        toTheEnd: Boolean = false,
    ) = shot(name, pad = pad, showcase = showcase, after = arrayOf(
        { a -> if (page != null) flint(a).open(page) },
        { a ->
            if (toTheEnd) {
                nodes(a, true).filter { it.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null }.forEach { n -> repeat(6) { n.config.getOrNull(SemanticsActions.ScrollBy)?.action?.invoke(0f, 4000f); frames(8) } }
            }
            flint(a).activity = "Artwork and details 48 of 112"
            frames(16)
            if (menu) {
                key(a, x)
                frames(12)
                assertEquals("with a menu open it stays", 1, signs(a).size)
            }
        },
    ))

    @Test fun realWorkMenu() = work("real_work_menu", null, menu = true)

    @Test fun realWorkHome() = work("real_work_settings_home", Screen.Settings(SettingsPage.HOME))

    @Test fun realWorkSearch() = work("real_work_search", Screen.Search)

    @Test fun realWorkLicences() = work("real_work_licences", Screen.Licences)

    @Test fun realWorkShowcase() = work("real_work_showcase", null, showcase = true)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realWorkTouchLibrary() = work("real_work_touch_library", null, pad = false)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realWorkTouchLibraryEnd() = work("real_work_touch_library_end", null, pad = false, toTheEnd = true)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realWorkTouchShowcase() = work("real_work_touch_showcase", null, pad = false, showcase = true)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realWorkTouchHome() = work("real_work_touch_home", Screen.Settings(SettingsPage.HOME), pad = false, toTheEnd = true)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realWorkTouchLook() = work("real_work_touch_look", Screen.Settings(SettingsPage.LOOK), pad = false, toTheEnd = true)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realWorkTouchSystem() = work("real_work_touch_platform", Screen.SystemPage(com.swordfish.lemuroid.lib.library.MetaSystemID.SNES.name), pad = false, toTheEnd = true)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realWorkTouchLicences() = work("real_work_touch_licences", Screen.Licences, pad = false, toTheEnd = true)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realWorkTouchSearch() = work("real_work_touch_search", Screen.Search, pad = false)

    // ---- see-through menus from Hearth ----

    /** Hearth, answering with these values. */
    private class Hearth : android.content.ContentProvider() {
        val says = LinkedHashMap<String, String>()

        override fun onCreate() = true

        override fun query(u: android.net.Uri, p: Array<String>?, s: String?, sa: Array<String>?, o: String?): android.database.Cursor =
            android.database.MatrixCursor(says.keys.toTypedArray()).apply { addRow(says.values.toTypedArray()) }

        override fun getType(u: android.net.Uri): String? = null

        override fun insert(u: android.net.Uri, v: android.content.ContentValues?): android.net.Uri? = null

        override fun delete(u: android.net.Uri, s: String?, sa: Array<String>?) = 0

        override fun update(u: android.net.Uri, v: android.content.ContentValues?, s: String?, sa: Array<String>?) = 0
    }

    private fun hearth(seeThrough: String?): Hearth {
        val h = Hearth()
        listOf(
            "format=1", "mode=dark", "isDark=1", "accentName=Orange", "confirm=bottom", "bg=#FF140B08", "surface=#FF1F120C", "surface2=#FF2A1810", "text=#FFFFF3E6", "sub=#FFE8C9AE",
            "line=#24FFC496", "accent=#FFFFA24D", "onAccent=#FF2A1208", "btn=#FF2A1810",
        ).forEach { h.says[it.substringBefore("=")] = it.substringAfter("=") }
        if (seeThrough != null) h.says["seeThrough"] = seeThrough
        org.robolectric.shadows.ShadowContentResolver.registerProviderInternal(com.swordfish.lemuroid.BuildConfig.HEARTH_PACKAGE + ".theme", h)
        return h
    }

    private fun says(
        a: Activity,
        want: Boolean,
        what: String,
    ) {
        repeat(40) {
            if (seeThroughNow(a) == want) return
            Thread.sleep(50)
            frames(4)
        }
        assertEquals(what, want, seeThroughNow(a))
    }

    private fun locked(a: Activity) = onScreen(a).any { "Set in Hearth" in it && (it.startsWith("On") || it.startsWith("Off")) }

    private fun fromHearth(
        name: String,
        value: String,
        theme: String = "dark",
        pad: Boolean = true,
    ) = shot(name, pad = pad, prepare = {
        FlintPrefs.p(app).edit().putBoolean("flint_follow_hearth", true).commit()
        hearth(value).says.also { if (theme == "amoled") { it["bg"] = "#FF000000"; it["surface"] = "#FF0A0A0A" }; it["mode"] = theme }
    }, after = arrayOf(
        { a -> says(a, value == "1", "from Hearth"); flint(a).open(Screen.Settings(SettingsPage.LOOK)) },
        { a -> frames(20); assertTrue("" + onScreen(a), FireSettingWords.SEE_THROUGH in onScreen(a)) },
    ))

    @Test fun realSeeThroughHearthOn() = fromHearth("real_see_through_hearth_on", "1")

    @Test fun realSeeThroughHearthOff() = fromHearth("real_see_through_hearth_off", "0")

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realSeeThroughHearth43() = fromHearth("real_see_through_hearth_43", "1")

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realSeeThroughHearthSquare() = fromHearth("real_see_through_hearth_square", "1")

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realSeeThroughHearthUpright() = fromHearth("real_see_through_hearth_upright", "1", pad = false)

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realSeeThroughHearthSideways() = fromHearth("real_see_through_hearth_sideways", "1")

    @Test fun realSeeThroughHearthAmoled() = fromHearth("real_see_through_hearth_amoled", "1", theme = "amoled")

    /** Hearth changes it while Cauldron is open; an older Hearth says nothing; matching ends; and a backup has the own choice. */
    @Test fun seeThroughFollowsHearth() {
        lateinit var h: Hearth
        shot("", prepare = {
            FlintPrefs.p(app).edit().putBoolean("flint_follow_hearth", true).commit()
            h = hearth("1")
        }, after = arrayOf({ a ->
            val st = flint(a)
            says(a, true, "Hearth says on")
            assertFalse("the own choice stays", FlintPrefs.seeThrough(a))
            st.open(Screen.Settings(SettingsPage.LOOK))
            frames(20)
            assertTrue("locked: " + onScreen(a), locked(a))
            press(a, FireSettingWords.SEE_THROUGH)
            frames(12)
            assertFalse("a press changes nothing", FlintPrefs.seeThrough(a))
            assertFalse("a backup has the own choice", Backup.write(a, emptyList()).getJSONObject("settings").optBoolean("cauldron_see_through", false))
            h.says["seeThrough"] = "0"
            HearthTheme.refresh(a)
            says(a, false, "changed while Cauldron is open")
            FlintPrefs.setSeeThrough(a, true)
            assertFalse("Hearth's counts, not the own", seeThroughNow(a))
            assertTrue("and the backup has the own", Backup.write(a, emptyList()).getJSONObject("settings").getBoolean("cauldron_see_through"))
            h.says.remove("seeThrough")
            HearthTheme.refresh(a)
            says(a, true, "an older Hearth: the own choice")
            com.swordfish.lemuroid.app.flint.ui.SettingsVersion.value++
            frames(12)
            assertFalse("and the row isn't locked: " + onScreen(a), FireSettingWords.SEE_THROUGH in onScreen(a) && onScreen(a).any { it == "On \u00B7 Set in Hearth" })
            h.says["seeThrough"] = "0"
            HearthTheme.refresh(a)
            says(a, false, "Hearth again")
            FlintPrefs.setFollowHearth(a, false)
            assertTrue("without Match Hearth the own choice", seeThroughNow(a))
        }))
    }

    /** "About this setting" at 800 x 400: the long text whole. */
    @Config(qualifiers = "w800dp-h400dp-land-mdpi")
    @Test fun realSeeThroughAbout() =
        real("real_see_through_about", MainActivity::class.java, prepare = { seedLibrary() }, then = { controllerInUse(true); it.open(Screen.Settings(SettingsPage.LOOK)) }, realKeys = true, after = listOf(
            { a -> repeat(4) { key(a, KeyEvent.KEYCODE_DPAD_DOWN); frames(8) } },
            { a ->
                val n = nodes(a, false).last { FireSettingWords.SEE_THROUGH_ABOUT in it.said() }
                val r = ArrayList<androidx.compose.ui.text.TextLayoutResult>()
                n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(r)
                assertFalse("whole", r.any { it.hasVisualOverflow })
                assertTrue("" + n.boundsInWindow, abs(n.boundsInWindow.height - n.size.height) < 2f)
            },
        ))
}
