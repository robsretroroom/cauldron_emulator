package app.hearth.cauldron

import android.app.Activity
import android.view.KeyEvent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.GameDetails
import com.swordfish.lemuroid.app.flint.Meta
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.mobile.feature.gamemenu.GameMenuActivity
import com.swordfish.lemuroid.app.mobile.feature.main.MainActivity
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.db.entity.Game
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What has to fit: the words of a game's page held sideways, and the pause menu on 3:2. And the window that waits for the confirm button. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = com.swordfish.lemuroid.app.LemuroidApplication::class)
class FitsTest : FirelightShots() {
    // ---- a game's page held sideways ----

    private val longName = "Donkey Kong Country 2: Diddy's Kong Quest and the Long Way Home Across Crocodile Isle"
    private val longText =
        "Samus Aran returns to Zebes to recover the last Metroid. Explore a vast, interconnected world, find new powers and open the way back to places you already passed. " +
            "Every door remembers which weapon opened it, every wall may hide a tunnel, and somewhere below Norfair something very old is waiting for the one who destroyed it once before. " +
            "Take your time, draw your own map, and never trust a room that is quiet."

    /** What a page has more of than usual. */
    private class Case(val name: String, val logo: Boolean = false, val title: Boolean = false, val facts: Boolean = false, val text: Boolean = false, val save: Boolean = false, val shader: Boolean = false)

    private val cases = listOf(
        Case("a high logo", logo = true),
        Case("a name of two lines", title = true),
        Case("four long facts", facts = true),
        Case("a long description", text = true),
        Case("an auto save", save = true),
        Case("a core and a shader", shader = true),
        Case("all, with a logo", logo = true, facts = true, text = true, save = true, shader = true),
        Case("all, with a name", title = true, facts = true, text = true, save = true, shader = true),
    )

    /** One game for each of [cases]. */
    private val games = listOf("Chrono Trigger", "Donkey Kong Country 2", "EarthBound", "F-Zero", "Final Fantasy VI", "Kirby Super Star", "Mega Man X", "Secret of Mana")

    /** A logo as tall as the kit draws one. */
    private fun highLogo(): java.io.File {
        val bmp = android.graphics.Bitmap.createBitmap(240, 300, android.graphics.Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(bmp).drawRoundRect(0f, 0f, 240f, 300f, 60f, 60f, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE8A13C.toInt() })
        return java.io.File(app.filesDir, "sample_logo_high.png").also { f -> f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
    }

    private fun seedPages(art: Boolean) {
        seedLibrary()
        controllerInUse(true)
        val db = androidx.room.Room.databaseBuilder(app, com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase::class.java, com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase.DB_NAME).allowMainThreadQueries().build()
        cases.forEachIndexed { i, c ->
            val g: Game = sampleGame(games[i])
            listOf("hero", "wide", "logo").forEach { Meta.clearArt(app, g, it, keepFile = false) }
            if (art) Meta.useArtFile(app, g, "hero", sampleScene(app, g.title, i, 1280, 720, "hero").path)
            if (c.logo) Meta.useArtFile(app, g, "logo", highLogo().path) else if (!c.title) Meta.useArtFile(app, g, "logo", sampleLogo(app, "Super Metroid").path)
            Meta.setDetails(app, g, if (c.facts) GameDetails("21 November 1995", "Platform, Adventure, Action and Puzzle", "Nintendo Research & Development 1", "Nintendo of America and Rare Limited", if (c.text) longText else "A short one.")
                else GameDetails("1994", "Action", "Nintendo", "Nintendo", if (c.text) longText else "A short one."))
            if (c.save) {
                val states = com.swordfish.lemuroid.lib.storage.DirectoriesManager(app).getStatesDirectory()
                GameSystem.findById(g.systemId).systemCoreConfigs.forEach { k -> java.io.File(states, k.coreID.coreName).apply { mkdirs() }.let { java.io.File(it, g.fileName + ".state").writeBytes(ByteArray(64) { 1 }) } }
            }
            if (c.shader) {
                // the longest names there are
                val res = com.swordfish.lemuroid.R.array.pref_key_shader_filter_display_names
                val at = app.resources.getStringArray(res).let { n -> n.indices.maxByOrNull { n[it].length }!! }
                FlintPrefs.setGameShader(app, g.id, app.resources.getStringArray(com.swordfish.lemuroid.R.array.pref_key_shader_filter_values)[at])
                FlintPrefs.setGameCore(app, g.id, com.swordfish.lemuroid.lib.library.CoreID.values().maxByOrNull { it.coreDisplayName.length }!!.name)
            }
            db.gameDao().update(listOf(g.copy(lastPlayedAt = System.currentTimeMillis() - 30 * 3_600_000L, customName = if (c.title) longName else null)))
        }
        db.close()
    }

    private fun texts(n: SemanticsNode) = n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

    private fun layout(n: SemanticsNode) = ArrayList<TextLayoutResult>().also { n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(it) }.first()

    /** Where the item really is, also what something else would cut off. */
    private fun whole(n: SemanticsNode) = Rect(n.positionInWindow, androidx.compose.ui.geometry.Size(n.size.width.toFloat(), n.size.height.toFloat()))

    /** What is wrong with the page that is open. */
    private fun wrong(
        a: Activity,
        c: Case,
        art: Boolean,
    ): List<String> {
        val bad = ArrayList<String>()
        val all = nodes(a, false).filter { it.layoutInfo.isPlaced }
        val window = Rect(0f, 0f, a.window.decorView.width.toFloat(), a.window.decorView.height.toFloat())
        fun words(vararg w: String) = all.filter { n -> texts(n).any { t -> w.any { it in t } } }
        val name = if (c.title) longName else null
        val head = all.filter { n -> if (name != null) texts(n).any { it == name } else n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { it in games } && n.config.getOrNull(SemanticsActions.OnClick) == null }
        val last = words("Played ").lastOrNull() ?: return listOf("no last line: " + onScreen(a))
        val about = words(if (c.text) "Samus Aran" else "A short one.").lastOrNull()
        val own = if (c.shader) words("Shader: ").lastOrNull() else null
        val facts = listOf("Release date", "Genre", "Developer", "Publisher").map { f -> words(f).lastOrNull() ?: return listOf("no $f") }
        val buttons = nodes(a, true).filter { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && n.boundsInWindow.top > window.height * 0.15f && n.size.height > 40 * unit }.filter { it.size.height < 60 * unit && it.size.width < 260 * unit }
        if (buttons.size < 3) bad += "only ${buttons.size} buttons"
        val play = buttons.firstOrNull { "Play" in it.said() || "Continue" in it.said() }
        buttons.forEach { if (it.size.width < 46 * unit) bad += "a button is only ${it.size.width / unit} wide" }
        if (play == null) bad += "no main button"
        if (c.shader && own == null) bad += "the shader is nowhere"
        if (c.shader && words("Core: ").isEmpty()) bad += "the core is nowhere"
        if (c.save && "Auto save" !in texts(last).first()) bad += "no auto save in ${texts(last)}, with ${hints(a)}"

        // from top to bottom, one below the other
        val parts = listOfNotNull(head.lastOrNull()?.let { "the name" to whole(it) }, play?.let { "the buttons" to whole(it) }, "the facts" to facts.map { whole(it) }.reduce { x, y -> x.expandedBy(y) },
            about?.let { "the description" to whole(it) }, "the last line" to whole(last), own?.takeIf { it.id != last.id }?.let { "the shader" to whole(it) })
        if (head.isEmpty()) bad += "no name and no logo"
        parts.zipWithNext().forEach { (x, y) -> if (x.second.bottom > y.second.top + 0.5f) bad += "${x.first} ${x.second} runs into ${y.first} ${y.second}" }
        parts.forEach { (w, r) -> if (r.top < 56 * unit - 0.5f || r.bottom > window.bottom || r.left < 0 || r.right > window.right) bad += "$w is not on the page: $r of $window" }
        // nothing cut through the middle of a line
        (listOfNotNull(about, last, own) + if (name != null) head.takeLast(1) else emptyList()).forEach { n ->
            val l = layout(n)
            if (l.getLineBottom(l.lineCount - 1) > n.size.height + 1.5f) bad += "a line is cut: ${texts(n).first().take(30)}"
        }
        if (name != null && head.isNotEmpty() && layout(head.last()).lineCount != 2) bad += "the name has ${layout(head.last()).lineCount} lines"
        // the hints
        val keys = all.filter { n -> n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { Regex("(A|B|X|Y), .+").matches(it) } }.map { whole(it) }
        if (keys.size != 4) bad += "${keys.size} hints"
        listOfNotNull("the last line" to whole(last), own?.let { "the shader" to whole(it) }).forEach { (w, r) -> if (keys.any { it.overlaps(r) }) bad += "$w $r runs into the hints $keys" }
        // the lowest line and the one above it are always whole; only one wider than the whole screen may be cut
        listOfNotNull(last, own?.takeIf { it.id != last.id }).forEach { n ->
            if (layout(n).isLineEllipsized(0) && n.size.width < window.width - 90 * unit) bad += "a line is cut: ${texts(n)}, ${n.size.width / unit} wide"
        }
        // what gives way: first the third line, then the logo, then the rest
        val n = about?.let { layout(it).lineCount } ?: 0
        if (c.logo && head.isNotEmpty()) {
            val share = head.last().size.height / (150f * (if (window.width / unit < 640f) 0.75f else 1f)) / unit
            println("FITS ${c.name}, art $art: logo ${"%.2f".format(share)}, $n lines")
            if (share < 2f / 3f - 0.02f) bad += "the logo is only $share of its size"
            if (c.text && n == 3 && share < 0.99f) bad += "three lines and a smaller logo"
            if (c.text && n < 2 && share > 2f / 3f + 0.03f) bad += "$n lines, and the logo is still $share"
        } else {
            println("FITS ${c.name}, art $art: $n lines")
        }
        nodes(a, false).mapNotNull { it.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) }.forEach { if (it.maxValue() > 0.5f) bad += "the page scrolls" }
        return bad
    }

    private fun fits(
        name: String,
        art: Boolean,
    ) {
        val bad = ArrayList<String>()
        // the worst one comes last, for the picture: with a logo on a picture, with a name on two lines without one
        val order = cases.indices.sortedBy { if (it == (if (art) 6 else 7)) 99 else it }
        real(name, MainActivity::class.java, prepare = { seedPages(art) }, then = { controllerInUse(true) }, after = order.flatMap { i ->
            listOf<(Activity) -> Unit>(
                { a -> flint(a).open(Screen.GamePage(sampleId(games[i]))) },
                { a ->
                    bad += wrong(a, cases[i], art).map { "${cases[i].name}: $it" }
                    if (i != order.last()) flint(a).back()
                },
            )
        })
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    @Test fun realPageFull() = fits("real_page_full", true)

    @Test fun realPageFullNoArt() = fits("real_page_full_no_art", false)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realPageFull43() = fits("real_page_full_43", true)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realPageFull43NoArt() = fits("real_page_full_43_no_art", false)

    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun realPageFullClassic() = fits("real_page_full_classic", true)

    @Config(qualifiers = "w472dp-h411dp-land-420dpi")
    @Test fun realPageFullClassicNoArt() = fits("real_page_full_classic_no_art", false)

    @Config(qualifiers = "w720dp-h480dp-land-mdpi")
    @Test fun realPageFull32() = fits("real_page_full_32", true)

    @Config(qualifiers = "w720dp-h480dp-land-mdpi")
    @Test fun realPageFull32NoArt() = fits("real_page_full_32_no_art", false)

    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    @Test fun realPageFull1610() = fits("real_page_full_1610", true)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realPageFullSquare() = fits("real_page_full_square", true)

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realPageFullSquareNoArt() = fits("real_page_full_square_no_art", false)

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realPageFullPhone() = fits("real_page_full_phone", true)

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realPageFullPhoneNoArt() = fits("real_page_full_phone_no_art", false)

    /** Android's large letters change nothing: Cauldron has its own size of letters. */
    @Config(qualifiers = "w720dp-h480dp-land-mdpi")
    @Test fun pageFullWithLargeLetters() {
        org.robolectric.RuntimeEnvironment.setFontScale(1.3f)
        try {
            fits("", true)
        } finally {
            org.robolectric.RuntimeEnvironment.setFontScale(1f)
        }
    }

    // ---- the pause menu on 3:2 ----

    private val tiles = listOf("Fast forward", "Sound", "Show frame rate", "Touch controls", "Picture", "Controller", "Core options")

    private fun tile(
        a: Activity,
        name: String,
    ) = nodes(a, true).first { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && name in texts(n) }

    /** One column, every name whole; the edge goes through a tile; on the way down and up the one with the focus is always whole. */
    private fun pause32(
        name: String,
        tip: Boolean = false,
    ) = real(name, GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots(); controllerInUse(true); if (tip) gameIsSlow(true) }, intent = { pauseIntent() }, onActivity = { await(it, "Slot 2") }, after = listOf { a ->
        val rows = tiles.map { tile(a, it) }
        rows.forEach { assertEquals("one column", rows[0].positionInWindow.x, it.positionInWindow.x, 1f) }
        rows.zipWithNext().forEach { (x, y) -> assertTrue("4 to 10 apart", (y.positionInWindow.y - x.positionInWindow.y - x.size.height) / unit in 3.5f..10.5f) }
        nodes(a, false).filter { n -> texts(n).any { it in tiles } }.forEach { n -> assertFalse("${texts(n)} is cut", layout(n).let { t -> (0 until t.lineCount).any { t.isLineEllipsized(it) } }) }
        val seen = rows.map { it.boundsInWindow.height / it.size.height }
        println("FITS pause, tip $tip: $seen")
        assertEquals("one is cut by the edge: $seen", 1, seen.count { it in 0.6f..0.9f })
        val scroll = nodes(a, false).mapNotNull { it.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) }.maxOf { it.maxValue() }
        assertTrue("it scrolls", scroll > 0f)
        // down through all of them and up again
        fun go(
            code: Int,
            until: String,
            how: String,
        ) {
            repeat(12) {
                val f = nodes(a, true).last { it.config.getOrNull(SemanticsProperties.Focused) == true }
                assertEquals("$how, ${texts(f)}: whole", f.size.height.toFloat(), f.boundsInWindow.height, 1.5f)
                if (until in texts(f) || until in f.said()) return
                key(a, code)
                frames(16)
            }
            throw AssertionError("$how: never at $until, but at ${focused(a)}")
        }
        var tries = 0
        while (focused(a).none { it in tiles } && tries++ < 8) {
            key(a, if (focused(a).any { it.startsWith("Slot") }) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_DOWN)
            frames(16)
        }
        go(KeyEvent.KEYCODE_DPAD_DOWN, "Core options", "down")
        go(KeyEvent.KEYCODE_DPAD_UP, "Fast forward", "up")
        go(KeyEvent.KEYCODE_DPAD_UP, "Restart", "up, to the buttons")
    })

    @Config(qualifiers = "w720dp-h480dp-land-mdpi")
    @Test fun realPause32() = pause32("real_pause_32")

    @Config(qualifiers = "w720dp-h480dp-land-xhdpi")
    @Test fun pause32Large() = pause32("")

    @Config(qualifiers = "w720dp-h480dp-land-mdpi")
    @Test fun pause32ByTouch() =
        real("", GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots() }, intent = { pauseIntent() }, onActivity = { await(it, "Slot 2") }, after = listOf { a ->
            assertEquals(1, tiles.map { tile(a, it) }.count { it.boundsInWindow.height / it.size.height in 0.6f..0.9f })
        })

    /** A 4:3 handheld has the same layout: the saves two by two at the left, "This game" in one column that scrolls. */
    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realPause43Handheld() = pause32("real_pause_43_handheld")

    /** The row with the focus is whole, clear of the bar and of the rows beside it, [down] rows below the first. */
    private fun pause43At(
        name: String,
        down: Int,
        row: String,
    ) = real(name, GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots(); controllerInUse(true) }, intent = { pauseIntent() }, onActivity = { await(it, "Slot 2") },
        keys = listOf(KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_RIGHT) + List(down) { KeyEvent.KEYCODE_DPAD_DOWN },
        after = listOf { a ->
            assertTrue("" + focused(a), row in focused(a))
            val n = tile(a, row)
            assertEquals("whole", n.size.height.toFloat(), n.boundsInWindow.height, 1.5f)
            val bar = nodes(a, true).first { "A, Select" in it.said() }.boundsInWindow.center.y - com.swordfish.lemuroid.app.flint.ui.firelight.FireSpec.BAR.value / 2 * unit
            assertTrue("clear of the bar: ${n.boundsInWindow.bottom}, $bar", n.boundsInWindow.bottom <= bar - 2 * unit)
            tiles.filter { it != row }.map { tile(a, it).boundsInWindow }.filter { it.height > 0 }.forEach { assertTrue("clear of the others", it.bottom <= n.boundsInWindow.top - 2 || it.top >= n.boundsInWindow.bottom + 2) }
        })

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realPause43Middle() = pause43At("real_pause_43_middle", 2, "Touch controls")

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realPause43End() = pause43At("real_pause_43_end", 6, "Core options")

    /** On a larger 4:3 screen all seven fit: nothing scrolls, and they stand 4 apart as before. */
    @Config(qualifiers = "w1024dp-h768dp-land-mdpi")
    @Test fun pauseWithRoom() =
        real("real_pause_43_room", GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots(); controllerInUse(true) }, intent = { pauseIntent() }, onActivity = { await(it, "Slot 2") }, after = listOf { a ->
            val rows = tiles.map { tile(a, it) }
            rows.zipWithNext().forEach { (x, y) -> assertEquals("4 apart", 4f, (y.positionInWindow.y - x.positionInWindow.y - x.size.height) / unit, 1f) }
            rows.forEach { assertEquals("whole", it.size.height.toFloat(), it.boundsInWindow.height, 1f) }
        })

    /** Scrolled to its last tile. */
    @Config(qualifiers = "w720dp-h480dp-land-mdpi")
    @Test fun realPause32End() =
        real("real_pause_32_end", GameMenuActivity::class.java, prepare = { seedLibrary(); seedSlots(); controllerInUse(true) }, intent = { pauseIntent() }, onActivity = { await(it, "Slot 2") },
            keys = listOf(KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_RIGHT) + List(6) { KeyEvent.KEYCODE_DPAD_DOWN },
            after = listOf { a -> assertTrue("" + focused(a), "Core options" in focused(a)) })

    // ---- the window that waits for the confirm button ----

    private fun nothing(
        a: Activity,
        how: String,
    ) {
        assertTrue("$how: " + flint(a).dialog, (flint(a).dialog as? Dlg.Info)?.close == "Cancel")
        assertEquals("$how: something has the focus", emptyList<String>(), nodes(a, true).filter { it.config.getOrNull(SemanticsProperties.Focused) == true }.map { "" + it.said() })
        assertEquals("$how: no hints", emptyList<String>(), hints(a))
    }

    /** Opens it on its own row or card, looks, and leaves it in every way there is. */
    private fun waits(
        row: String,
        open: (String, List<(Activity) -> Unit>) -> Unit,
        name: String,
    ) {
        fun leave(
            how: String,
            act: (Activity) -> Unit,
            left: (Activity) -> Unit,
        ) = listOf<(Activity) -> Unit>(
            { a -> before = focused(a); assertTrue("before $how: $before", row in before); press(a, row) },
            { a -> nothing(a, how) },
            { a ->
                // the D-pad doesn't bring it back
                listOf(KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT).forEach { key(a, it); frames(6); nothing(a, "$how, after the D-pad") }
                act(a)
            },
            left,
        )
        val question: (Int) -> (Activity) -> Unit = { at -> { a ->
            val d = flint(a).dialog as Dlg.Pick
            assertEquals(listOf("A", "B"), d.options)
            assertEquals("the one in use", at, d.index)
            assertTrue("the question has a focus", hasFocus(a))
            key(a, KeyEvent.KEYCODE_BACK)
        } }
        val closed: (Activity) -> Unit = { a ->
            assertEquals(null, flint(a).dialog)
            assertEquals("the next A or B is an ordinary one", null, com.swordfish.lemuroid.app.flint.ConfirmLearn.onKey)
            assertEquals("the focus is where it was", before.first(), focused(a).firstOrNull())
        }
        if (name.isNotEmpty()) {
            open(name, listOf<(Activity) -> Unit>({ a -> press(a, row) }, { a -> nothing(a, "the picture") }))
            return
        }
        open("", leave("Start", { a -> key(a, KeyEvent.KEYCODE_BUTTON_START) }, closed) +
            leave("a tap on Cancel", { a -> nodes(a, true).last { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && "Cancel" in n.said() }.boundsInWindow.let { finger(a, it.center.x, it.center.y) } }, closed) +
            leave("A", { a -> key(a, KeyEvent.KEYCODE_BUTTON_A) }, question(0)) + closed +
            leave("B", { a -> key(a, KeyEvent.KEYCODE_BUTTON_B) }, { a -> assertEquals(listOf("A", "B"), (flint(a).dialog as Dlg.Pick).options); assertTrue("B confirms now", FlintPrefs.nintendoLayout(app)); key(a, KeyEvent.KEYCODE_BACK) }) + closed)
    }

    private var before = emptyList<String>()

    @Test fun waitsInTheSetup() = inTheSetup("")

    @Test fun realWaitsInTheSetup() = inTheSetup("real_waits_setup")

    @Test fun waitsInTheSettings() = inTheSettings("")

    @Test fun realWaitsInTheSettings() = inTheSettings("real_waits_settings")

    private fun inTheSetup(name: String) =
        waits("Confirm button", { n, steps -> setupShot(n, 0, controller = true, after = listOf<(Activity) -> Unit>({ a -> var i = 0; while ("Confirm button" !in focused(a) && i++ < 6) { key(a, KeyEvent.KEYCODE_DPAD_UP); frames(10) } }) + steps) }, name)

    private fun inTheSettings(name: String) =
        waits("Learn the confirm button", { n, steps ->
            real(n, MainActivity::class.java, prepare = { seedLibrary() }, then = { st ->
                controllerInUse(true)
                com.swordfish.lemuroid.app.flint.ui.openSetting(st, com.swordfish.lemuroid.app.flint.ui.settingsEntries.first { it.title == "Learn the confirm button" })
            }, after = steps)
        }, name)
}

private fun Rect.expandedBy(o: Rect) = Rect(minOf(left, o.left), minOf(top, o.top), maxOf(right, o.right), maxOf(bottom, o.bottom))
