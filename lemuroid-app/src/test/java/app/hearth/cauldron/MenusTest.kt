package app.hearth.cauldron

import android.app.Activity
import android.view.KeyEvent
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.swordfish.lemuroid.app.flint.Collections
import com.swordfish.lemuroid.app.flint.Dlg
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.Screen
import com.swordfish.lemuroid.app.mobile.feature.main.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Kit 42: a game's menu with its two small windows, the Start menu, a game's page, and where the focus is after each. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = com.swordfish.lemuroid.app.LemuroidApplication::class)
class MenusTest : FirelightShots() {
    private val b = KeyEvent.KEYCODE_BUTTON_B
    private val x = KeyEvent.KEYCODE_BUTTON_X

    private fun texts(n: SemanticsNode) = n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

    /** The rows of the open window from top to bottom, each with all its words. */
    private fun rows(a: Activity) =
        nodes(a, true).filter { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && texts(n).isNotEmpty() && generateSequence(n.parent) { it.parent }.any { it.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null } }
            .sortedBy { it.positionInWindow.y }.map { texts(it) }

    /** Presses a row of the open window, never what has the same name behind it (a tab, the star of a cover). */
    private fun pressRow(
        a: Activity,
        name: String,
    ) {
        val n = nodes(a, true).last { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && texts(n).firstOrNull() == name && generateSequence(n.parent) { it.parent }.any { it.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) != null } }
        n.config[SemanticsActions.OnClick].action!!.invoke()
    }

    private val gameMenu = listOf("Play", "Start fresh", "Favorite", "Collections", "How it plays", "Artwork and details", "Description", "Delete saves", "Hide this game")

    /** "Description" is only there for a game that has one. */
    private fun rowsOf(game: com.swordfish.lemuroid.lib.library.db.entity.Game) =
        gameMenu.filter { it != "Description" || !com.swordfish.lemuroid.app.flint.Meta.details(app, game)?.summary.isNullOrBlank() }

    private fun menu(a: Activity) = rows(a).map { it.first() }.filter { it in gameMenu || it == "Show again" || it == "Shader" }

    /** Super Metroid in a collection, and a launcher that takes shortcuts. */
    private fun seed(showcase: Boolean = false) {
        seedLibrary(showcase = showcase)
        Collections.toggle(app, Collections.create(app, "Evenings"), sampleGame("Super Metroid").fileUri)
        org.robolectric.shadow.api.Shadow.extract<org.robolectric.shadows.ShadowShortcutManager>(app.getSystemService(android.content.pm.ShortcutManager::class.java)).setIsRequestPinShortcutSupported(true)
        controllerInUse(true)
    }

    private fun shot(
        name: String,
        d: () -> Dlg,
        theme: Int = FlintPrefs.THEME_DARK,
        look: (Activity) -> Unit = {},
    ) = real(name, MainActivity::class.java, prepare = {
        seed()
        FlintPrefs.p(app).edit().putInt("flint_theme", theme).commit()
    }, then = {
        controllerInUse(true)
        // as with X on the game: "X Options" in the bar stays lit
        val w = d()
        if (w is Dlg.Options) it.optionsByX(w.game) else it.dialog = w
    }, after = listOf(look))

    private fun metroid() = sampleGame("Super Metroid")

    // ---- the pictures ----

    /** The picture on 16:9 is "real_game_sheet". */
    @Test fun theRowsOfTheMenu() =
        shot("", { Dlg.Options(metroid()) }) { a ->
            assertEquals(gameMenu, menu(a))
            val r = rows(a).associate { it.first() to it.drop(1) }
            assertEquals("only what says more than the name", listOf("Ignore the auto save and start from the beginning"), r["Start fresh"])
            assertEquals(listOf("Off"), r["Favorite"])
            assertEquals("how many hold it", listOf("1"), r["Collections"])
            assertEquals(listOf<String>(), r["Artwork and details"])
            assertEquals(listOf<String>(), r["Description"])
            assertTrue("the page's hints stay: " + hints(a), hints(a).containsAll(listOf("A, Play", "X, Options", "Start, Menu")))
        }

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realGameMenu43() = shot("real_game_menu_43", { Dlg.Options(metroid()) })

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realGameMenuUpright() = shot("real_game_menu_upright", { Dlg.Options(metroid()) })

    @Config(qualifiers = "w720dp-h720dp-mdpi")
    @Test fun realGameMenuSquare() = shot("real_game_menu_square", { Dlg.Options(metroid()) })

    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    @Test fun realGameMenuPhoneSideways() = shot("real_game_menu_phone_sideways", { Dlg.Options(metroid()) })

    @Test fun realGameMenuLight() = shot("real_game_menu_light", { Dlg.Options(metroid()) }, FlintPrefs.THEME_LIGHT)

    @Test fun realGameMenuAmoled() = shot("real_game_menu_amoled", { Dlg.Options(metroid()) }, FlintPrefs.THEME_AMOLED)

    @Test fun realHowItPlays() = shot("real_how_it_plays", { Dlg.HowItPlays(metroid()) }) { a -> assertEquals(listOf("A, Select", "B, Back"), hints(a)) }

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realHowItPlays43() = shot("real_how_it_plays_43", { Dlg.HowItPlays(metroid()) })

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realHowItPlaysUpright() = shot("real_how_it_plays_upright", { Dlg.HowItPlays(metroid()) })

    @Test fun realHowItPlaysLight() = shot("real_how_it_plays_light", { Dlg.HowItPlays(metroid()) }, FlintPrefs.THEME_LIGHT)

    @Test fun realHowItPlaysAmoled() = shot("real_how_it_plays_amoled", { Dlg.HowItPlays(metroid()) }, FlintPrefs.THEME_AMOLED)

    @Test fun realArtworkAndName() = shot("real_artwork_and_name", { Dlg.ArtworkAndName(metroid()) }) { a -> assertEquals(listOf("Change artwork", "Download again", "Change name"), rows(a).map { it.first() }.filter { it in listOf("Change name", "Change artwork", "Download again") }) }

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realArtworkAndName43() = shot("real_artwork_and_name_43", { Dlg.ArtworkAndName(metroid()) })

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realArtworkAndNameUpright() = shot("real_artwork_and_name_upright", { Dlg.ArtworkAndName(metroid()) })

    @Test fun realArtworkAndNameLight() = shot("real_artwork_and_name_light", { Dlg.ArtworkAndName(metroid()) }, FlintPrefs.THEME_LIGHT)

    @Test fun realArtworkAndNameAmoled() = shot("real_artwork_and_name_amoled", { Dlg.ArtworkAndName(metroid()) }, FlintPrefs.THEME_AMOLED)

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun realStartMenu43() = shot("real_start_menu_43", { Dlg.StartMenu })

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun realStartMenuUpright() = shot("real_start_menu_upright", { Dlg.StartMenu })

    // ---- the same menu from everywhere ----

    @Test fun oneMenuFromTheListsAndTheSearch() =
        real("", MainActivity::class.java, prepare = { seed() }, after = listOf(
            { a -> key(a, x) },
            { a -> assertEquals("from the grid", gameMenu, menu(a)); key(a, b) },
            { a -> FlintPrefs.setGridView(app, false); com.swordfish.lemuroid.app.flint.ui.SettingsVersion.value++; assertEquals(null, flint(a).dialog) },
            { a -> key(a, x) },
            { a -> assertTrue("" + flint(a).dialog, flint(a).dialog is Dlg.Options); assertEquals("from the list", rowsOf((flint(a).dialog as Dlg.Options).game), menu(a)); key(a, b) },
            { a -> flint(a).open(Screen.Search) },
            { a -> listOf("s", "u", "p", "e", "r").forEach { press(a, it); frames(4) } },
            { a -> key(a, KeyEvent.KEYCODE_BUTTON_R1) },
            { a -> key(a, x) },
            { a -> assertTrue("" + flint(a).dialog, flint(a).dialog is Dlg.Options); assertEquals("from the search", gameMenu.first(), menu(a).first()); assertTrue("the results' hints stay: " + hints(a), "X, Options" in hints(a)); key(a, b) },
            { a -> assertTrue("back on the result: " + focused(a), focused(a).any { it.startsWith("Super") }) },
        ))

    @Test fun oneMenuFromShowcaseAndThePage() =
        real("", MainActivity::class.java, prepare = { seed(showcase = true) }, after = listOf(
            { a -> key(a, x) },
            { a -> assertEquals("from Showcase", gameMenu, menu(a)); assertTrue("" + hints(a), "X, Options" in hints(a) && "Start, Menu" in hints(a)); key(a, b) },
            { a -> assertTrue("the row has the focus again", rowHasFocus(a)); flint(a).open(Screen.GamePage(metroid().id)) },
            { a ->
                assertEquals("A, X, Y, B", listOf("A, Play", "X, Options", "Y, Favorite", "B, Back"), hints(a))
                assertTrue("Play has the focus: " + focused(a), "Play" in focused(a))
                key(a, x)
            },
            { a -> assertEquals("from the page", gameMenu, menu(a)); assertEquals("the page's hints stay", listOf("A, Play", "X, Options", "Y, Favorite", "B, Back"), hints(a)); key(a, b) },
            { a -> assertEquals(null, flint(a).dialog); assertTrue("the page has a focus: " + focused(a), hasFocus(a)) },
        ))

    // ---- the way in and back ----

    /** From the menu into [row], one step back with B: the menu again, on that row. */
    private fun thereAndBack(row: String) =
        listOf<(Activity) -> Unit>(
            { a -> press(a, row) },
            { a -> assertFalse("$row opened nothing", flint(a).dialog is Dlg.Options); assertTrue("$row: nothing has the focus", hasFocus(a)); key(a, b) },
            { a -> assertTrue("$row: " + flint(a).dialog, flint(a).dialog is Dlg.Options); assertEquals(row, focused(a).firstOrNull()) },
        )

    @Test fun backOnTheRowOfTheMenu() =
        real("", MainActivity::class.java, prepare = { seed() }, then = { it.dialog = Dlg.Options(metroid()) }, after = listOf("Collections", "How it plays", "Artwork and details", "Description").flatMap { thereAndBack(it) } +
            listOf<(Activity) -> Unit>({ a -> key(a, b) }, { a -> assertEquals("and B closes the menu", null, flint(a).dialog) }))

    /** Everything a small window opens leads back into it, on the same row: closed with B, and after a choice. */
    @Test fun backInTheSmallWindow() {
        fun inside(
            row: String,
            window: Class<*>,
            leave: (Activity) -> Unit = { a -> key(a, b) },
        ) = listOf<(Activity) -> Unit>(
            { a -> press(a, row) },
            { a -> assertFalse("$row opened nothing", window.isInstance(flint(a).dialog)); leave(a) },
            { a -> assertTrue("$row: " + flint(a).dialog, window.isInstance(flint(a).dialog)); assertEquals(row, focused(a).firstOrNull()) },
        )
        val how = Dlg.HowItPlays::class.java
        val names = Dlg.ArtworkAndName::class.java
        real("", MainActivity::class.java, prepare = { seed(); coverList() }, then = { it.dialog = Dlg.Options(metroid()) }, after =
            listOf<(Activity) -> Unit>({ a -> press(a, "How it plays") }) +
                inside("Shader", how) +
                inside("Shader", how) { a -> (flint(a).dialog as Dlg.Pick).let { p -> press(a, p.options[2]) } } +
                listOf<(Activity) -> Unit>(
                    { a ->
                        assertTrue("chosen", FlintPrefs.gameShader(app, metroid().id).isNotBlank())
                        assertTrue("" + rows(a), rows(a).any { it.first() == "All to default" })
                        press(a, "All to default")
                    },
                    { a ->
                        assertTrue("the default again", FlintPrefs.gameShader(app, metroid().id).isBlank())
                        assertTrue("the window stays: " + flint(a).dialog, how.isInstance(flint(a).dialog))
                        assertFalse("its row went", rows(a).any { it.first() == "All to default" })
                        assertEquals("the focus stays in the window", "Shader", focused(a).firstOrNull())
                        key(a, b)
                    },
                    { a -> assertEquals("How it plays", focused(a).firstOrNull()); press(a, "Artwork and details") },
                ) +
                inside("Change artwork", names) + inside("Download again", names) + inside("Change name", names) +
                listOf<(Activity) -> Unit>({ a -> key(a, b) }, { a -> assertEquals("Artwork and details", focused(a).firstOrNull()) }))
    }

    /** A new name shows in the menu at once, and the menu stays on its row. */
    @Test fun renamedFromTheMenu() =
        real("", MainActivity::class.java, prepare = { seed() }, then = { it.dialog = Dlg.Options(metroid()) }, after = listOf(
            { a -> press(a, "Artwork and details") },
            { a -> press(a, "Change name") },
            { a -> (flint(a).dialog as Dlg.Text).let { d -> flint(a).dialog = null; d.onDone("Zebes") } },
            { a -> assertTrue("" + flint(a).dialog, flint(a).dialog is Dlg.ArtworkAndName); key(a, b) },
            { a -> assertTrue("" + onScreen(a).take(40), "Zebes" in onScreen(a)); assertEquals("Artwork and details", focused(a).firstOrNull()) },
        ))

    /** In and out of a collection: the list stays or comes back to the menu, whose number is right. */
    @Test fun collectionsFromTheMenu() =
        real("", MainActivity::class.java, prepare = { seed() }, then = { it.dialog = Dlg.Options(metroid()) }, after = listOf(
            { a -> press(a, "Collections") },
            { a -> pressRow(a, "Evenings") },
            { a -> if (flint(a).dialog !is Dlg.Options) key(a, b) },
            { a -> assertEquals("Collections", focused(a).firstOrNull()); assertTrue("" + focused(a), "0" in focused(a)) },
        ))

    /** A system with one core has no "Core" and no value; with nothing else to choose, "Shader" stands in the menu itself. */
    @Test fun oneCoreOnly() {
        val one = com.swordfish.lemuroid.lib.library.GameSystem.all().first { it.systemCoreConfigs.size == 1 }
        real("", MainActivity::class.java, prepare = { seed() }, then = { it.dialog = Dlg.Options(metroid().copy(systemId = one.id.dbname, id = 9_999)) }, after = listOf(
            { a -> assertEquals("no value", listOf("How it plays"), rows(a).first { it.first() == "How it plays" }); press(a, "How it plays") },
            { a ->
                assertFalse("" + rows(a), rows(a).any { it.first() == "Core" })
                org.robolectric.shadow.api.Shadow.extract<org.robolectric.shadows.ShadowShortcutManager>(app.getSystemService(android.content.pm.ShortcutManager::class.java)).setIsRequestPinShortcutSupported(false)
                flint(a).closeAll()
            },
            { a -> flint(a).dialog = Dlg.Options(metroid().copy(systemId = one.id.dbname, id = 9_999)) },
            { a -> assertEquals(gameMenu.map { if (it == "How it plays") "Shader" else it }, menu(a)); press(a, "Shader") },
            { a -> key(a, b) },
            { a -> assertTrue(flint(a).dialog is Dlg.Options); assertEquals("Shader", focused(a).firstOrNull()) },
        ))
    }

    // ---- where the focus goes when the game is gone ----

    /** The game that has the focus in the library, as X finds it. */
    private fun at(
        a: Activity,
        who: (String) -> Unit,
    ) {
        key(a, x)
        frames(20)
        val d = flint(a).dialog as? Dlg.Options
        flint(a).dialog = null
        frames(20)
        who(d?.game?.title ?: "nobody")
    }

    /** The game that took the place of [title] in the open tab, or the one before it when it was the last. Except in the list, the one played last comes first. */
    private fun takes(
        title: String,
        hidden: Set<String>,
        list: Boolean,
    ): String {
        val az = listOf(
            "A Link to the Past", "Chrono Trigger", "Donkey Kong Country 2", "EarthBound", "F-Zero", "Final Fantasy VI", "Kirby Super Star", "Mega Man X",
            "Secret of Mana", "Star Fox", "Super Mario Kart", "Super Mario World", "Super Metroid", "Yoshi's Island",
        )
        val shown = (if (list) az else listOf("Super Metroid") + (az - "Super Metroid")) - hidden
        val at = shown.indexOf(title)
        assertTrue("$title isn't in the tab", at >= 0)
        return (shown - title).let { it[at.coerceAtMost(it.lastIndex)] }
    }

    private fun gone(
        what: String,
        list: Boolean = false,
        showcase: Boolean = false,
    ) = real("", MainActivity::class.java, prepare = {
        seed(showcase = showcase)
        if (list) FlintPrefs.setGridView(app, false)
    }, after = listOf(
        // the one beside or below the first focus
        { a -> key(a, if (list) KeyEvent.KEYCODE_DPAD_DOWN else KeyEvent.KEYCODE_DPAD_RIGHT) },
        { a -> key(a, x) },
        { a -> first = (flint(a).dialog as Dlg.Options).game.title; press(a, "Hide this game") },
        { a -> assertEquals("$what: hiding closes the menu", null, flint(a).dialog); assertTrue("$what: nothing has the focus", if (showcase) rowHasFocusAnywhere(a) else hasFocus(a)) },
        { a -> at(a) { second = it }; assertEquals("$what: after $first", takes(first, emptySet(), list), second) },
        // and once more: it goes on down the list
        { a -> key(a, x) },
        { a -> press(a, "Hide this game") },
        { a -> at(a) { third = it }; assertEquals("$what: after $second", takes(second, setOf(first), list), third) },
    ))

    private var first = ""
    private var second = ""
    private var third = ""

    /** Showcase, wherever its row is: left or right goes on. */
    private fun rowHasFocusAnywhere(a: Activity): Boolean {
        fun place() = onScreen(a).firstNotNullOfOrNull { Regex("^\\d+ / \\d+").find(it)?.value }
        val before = place()
        key(a, KeyEvent.KEYCODE_DPAD_RIGHT)
        frames(12)
        val moved = place() != before
        key(a, KeyEvent.KEYCODE_DPAD_LEFT)
        frames(12)
        return moved
    }

    @Test fun hiddenInTheGrid() = gone("grid")

    @Test fun hiddenInTheList() = gone("list", list = true)

    @Test fun hiddenInShowcase() = gone("Showcase", showcase = true)

    /** Favorites: the last of the row goes, the one before it gets the focus; with the only one the focus goes to a tab. */
    @Test fun noFavoriteAnyMore() =
        real("", MainActivity::class.java, prepare = {
            seedLibrary(mixed = true)
            controllerInUse(true)
        }, after = listOf<(Activity) -> Unit>(
            { a -> repeat(4) { key(a, KeyEvent.KEYCODE_DPAD_RIGHT); frames(6) } },
            { a -> key(a, x) },
            { a -> first = (flint(a).dialog as Dlg.Options).game.title; pressRow(a, "Favorite") },
            { a -> assertTrue("the menu stays open", flint(a).dialog is Dlg.Options); assertEquals(listOf("Favorite", "Off"), focused(a).ifEmpty { rows(a).first { it.first() == "Favorite" } }.let { if (it.first() == "Favorite") it else rows(a).first { r -> r.first() == "Favorite" } }); key(a, b) },
            { a -> assertTrue("nothing has the focus", hasFocus(a)); at(a) { second = it }; assertTrue("$second for $first", second != "nobody" && second != first) },
        ) + List(4) {
            listOf<(Activity) -> Unit>(
                { a -> key(a, x) },
                { a -> pressRow(a, "Favorite") },
                { a -> key(a, b) },
                { a -> assertTrue("nothing has the focus", hasFocus(a)) },
            )
        }.flatten() + listOf<(Activity) -> Unit>({ a -> assertTrue("a tab has the focus: " + focusedName(a), focusedName(a).any { it in listOf("Recent", "SNES", "GBA", "PS1", "All", "Favorites") }) }))

    // ---- the Start menu ----

    @Test fun sortByIsNotOnRecent() =
        real("", MainActivity::class.java, prepare = { seed() }, after = listOf(
            { a -> key(a, KeyEvent.KEYCODE_BUTTON_START) },
            { a ->
                assertEquals(listOf("Settings", "View", "Sort by", "Look for new games", "Platform settings"), rows(a).map { it.first() }.filter { it in listOf("Settings", "View", "Sort by", "Look for new games", "Platform settings") })
                press(a, "Sort by")
            },
            { a -> assertTrue("" + onScreen(a), onScreen(a).containsAll(listOf("Sort by", "A to Z", "Last played", "Most played"))); press(a, "Most played") },
            { a -> assertEquals(2, FlintPrefs.sort(app)); FlintPrefs.setSort(app, 0); turnTo(a) { flint(a).recentTab } },
            { a -> key(a, KeyEvent.KEYCODE_BUTTON_START) },
            { a -> assertTrue("" + rows(a), rows(a).none { it.first().startsWith("Sort") } && rows(a).any { it.first() == "View" }) },
        ))

    private fun turnTo(
        a: Activity,
        there: () -> Boolean,
    ) {
        var left = 12
        while (!there()) {
            assertTrue("the tab was never open", left-- > 0)
            key(a, KeyEvent.KEYCODE_BUTTON_R1)
            frames(16)
        }
    }

    // ---- by touch ----

    /** A window that was opened with a finger: "A" of its bar presses something in it, never what lies behind it. */
    @Test fun aAfterAFinger() {
        val T = com.swordfish.lemuroid.app.flint.ui.TestImages
        val open = listOf<Pair<String, () -> Dlg>>(
            "a game's menu" to { Dlg.Options(metroid()) },
            "How it plays" to { Dlg.HowItPlays(metroid()) },
            "Artwork and details" to { Dlg.ArtworkAndName(metroid()) },
            "the Start menu" to { Dlg.StartMenu },
            "View" to { Dlg.View },
            "a question" to { Dlg.Confirm("A question", "Yes or no", "Yes") { } },
        )
        real("", MainActivity::class.java, prepare = { seed() }, after = open.flatMap { (name, d) ->
            listOf<(Activity) -> Unit>(
                { a ->
                    // a finger on the background of the library first, so nothing has the focus
                    com.swordfish.lemuroid.app.flint.LastInput.finger = true
                    flint(a).dialog = d()
                },
                { a ->
                    val h = hints(a).firstOrNull { it.startsWith("A, ") }
                    if (name == "the Start menu" || name == "a game's menu") {
                        // the bar under it is dimmed and still the library's: a finger there closes the menu and presses nothing
                        T.presses = 0
                        val here = flint(a).current
                        hint(a, h!!).let { finger(a, it.center.x, it.center.y) }
                        assertEquals("$name: nothing behind it is pressed", 0, T.presses)
                        assertEquals("$name closes", null, flint(a).dialog)
                        assertEquals("$name: and nothing else opens", here, flint(a).current)
                    } else if (h != null) {
                        T.presses = 0
                        val inside = com.swordfish.lemuroid.app.flint.ui.LastFocus.focused
                        assertTrue("$name: A would press nothing of its own", inside != null)
                        hint(a, h).let { finger(a, it.center.x, it.center.y) }
                        assertEquals("$name: A presses", 1, T.presses)
                        assertTrue("$name: what A pressed isn't in the window", inside === com.swordfish.lemuroid.app.flint.ui.LastFocus.focused)
                    }
                    flint(a).closeAll()
                },
            )
        })
    }

    // ---- a game's page ----

    private fun facts() =
        real("", MainActivity::class.java, prepare = { seed(showcase = true) }, then = { it.open(Screen.GamePage(metroid().id)) }, after = listOf { a ->
            val w = onScreen(a)
            listOf("Release date", "Genre").forEach { assertTrue("$it: $w", it in w && it.uppercase() !in w) }
        })

    @Test fun factsInSmallLetters() = facts()

    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun factsInSmallLettersOn43() = facts()

    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun factsInSmallLettersUpright() = facts()

    // ---- windows ----

    /** The window that asks for nothing but a "Close", a "Cancel" …: none of these stands there as a main button, and no name for scanning but one. */
    @Test fun quietButtonsAndOneName() {
        val ui = java.io.File("src/main/java/com/swordfish/lemuroid/app/flint")
        val bad = ArrayList<String>()
        var seen = 0
        ui.walkTopDown().filter { it.extension == "kt" }.forEach { f ->
            f.readLines().forEachIndexed { i, line ->
                val m = Regex("label = \"(Cancel|Not now|Later|Close|Back|Skip tour|OK)\"").find(line)
                if (m != null && "HButton(" in line || (m != null && line.trimStart().startsWith("}, label"))) {
                    seen++
                    if (f.name in listOf("Dialogs.kt", "StillRunning.kt", "Tour.kt") && "BtnKind.Quiet" !in line) bad += "${f.name}:${i + 1} $line"
                }
                if (Regex("\"[^\"]*([Rr]escan|[Ss]can again|[Ss]canning|[Ss]can stopped|[Ss]can is|the scan)[^\"]*\"").containsMatchIn(line)) bad += "${f.name}:${i + 1} $line"
            }
        }
        // in a file that holds only windows, cards and tips every button says what it is: without a kind it would be glass
        listOf("Dialogs.kt", "StillRunning.kt", "Tour.kt").forEach { name ->
            val s = java.io.File(ui, "ui/$name").readText()
            var i = s.indexOf("HButton(")
            while (i >= 0) {
                var open = 0
                var end = i + 7
                do {
                    if (s[end] == '(') open++ else if (s[end] == ')') open--
                    end++
                } while (open > 0)
                val call = s.substring(i, end)
                if ("BtnKind.Quiet" !in call && "BtnKind.Primary" !in call) bad += "$name: glass: " + call.take(120)
                i = s.indexOf("HButton(", end)
            }
        }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
        assertTrue("$seen buttons", seen >= 8)
    }

    /** Large letters of Android change nothing here: Cauldron has its own size of letters. */
    @Test fun largeLettersFit() {
        val seen = ArrayList<List<Float>>()
        listOf(1f, 1.3f).forEach { s ->
            org.robolectric.RuntimeEnvironment.setFontScale(s)
            try {
                // the games stay from the first run
                real("", MainActivity::class.java, prepare = {
                    if (seen.isEmpty()) seed() else FlintPrefs.p(app).edit().putBoolean("flint_setup_done", true).putBoolean("cauldron_tour_done", true).putBoolean("flint_animations", false).putString("flint_last_tab", "SNES").commit()
                    controllerInUse(true)
                }, then = { it.dialog = Dlg.Options(metroid()) }, after = listOf { a -> seen += nodes(a, true).filter { texts(it).firstOrNull() in gameMenu }.map { it.size.height.toFloat() } })
            } finally {
                org.robolectric.RuntimeEnvironment.setFontScale(1f)
            }
        }
        assertTrue(seen[0].size >= 8)
        assertEquals(seen[0], seen[1])
    }
}
