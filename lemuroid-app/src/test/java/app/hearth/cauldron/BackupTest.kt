package app.hearth.cauldron

import com.swordfish.lemuroid.app.flint.Backup
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.Meta
import com.swordfish.lemuroid.app.flint.Pictures
import com.swordfish.lemuroid.lib.library.db.RetrogradeDatabase
import com.swordfish.lemuroid.lib.library.db.entity.Game
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** The backup holds everything the player can't get back otherwise (FIRELIGHT.md, "The Hearth folder"). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class BackupTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private lateinit var db: RetrogradeDatabase

    /** The folder Backups/Artwork/cauldron, without Android's folder access. */
    private class Folder : Backup.Place {
        val all = HashMap<String, ByteArray>()
        var writes = 0

        override fun files() = all.mapValues { it.value.size.toLong() }

        override fun read(name: String) = all[name]

        override fun write(
            name: String,
            bytes: ByteArray,
        ): Boolean {
            if (name != ".nomedia") writes++
            all[name] = bytes
            return true
        }

        override fun delete(name: String) = all.remove(name) != null
    }

    @Before fun setUp() {
        FlintPrefs.p(app).let { p -> p.edit().also { e -> p.all.keys.forEach { e.remove(it) } }.commit() }
        // the library of pictures is read again, as after a start
        Meta::class.java.getDeclaredField("bookOf").apply { isAccessible = true }.set(null, null)
        app.filesDir.listFiles()?.forEach { it.deleteRecursively() }
        newInstall()
    }

    @After fun tearDown() = db.close()

    private fun newInstall() {
        db = androidx.room.Room.inMemoryDatabaseBuilder(app, RetrogradeDatabase::class.java).allowMainThreadQueries().build()
    }

    private fun add(
        system: String,
        file: String,
        folder: String = "Roms/$system",
    ): Game {
        val uri = "content://com.android.externalstorage.documents/tree/primary%3ARoms/document/" + android.net.Uri.encode("primary:$folder/$file")
        db.gameDao().insert(listOf(Game(fileName = file, fileUri = uri, title = file, systemId = system, developer = null, coverFrontUrl = null, lastIndexedAt = 0L)))
        return db.gameDao().selectByFileUri(uri)!!
    }

    private fun png(n: Int) = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) + ByteArray(64) { (it + n).toByte() }

    private fun now(g: Game) = runBlocking { db.gameDao().selectById(g.id)!! }

    private fun bytes(
        g: Game,
        kind: String,
    ) = Meta.pictureFile(app, now(g), kind)?.readBytes()

    private suspend fun choose(
        g: Game,
        kind: String,
        n: Int,
    ) = assertTrue(Meta.restorePicture(app, db, g, kind, png(n), "code$n"))

    private suspend fun backup(f: Folder): String {
        val games = db.gameDao().flintAll()
        return Backup.write(app, games, Backup.copyPictures(app, games, f).games).toString()
    }

    /** Another device: no settings, no pictures, a new database that gives out its numbers from the start. */
    private fun anotherDevice() {
        db.close()
        setUp()
    }

    /** Every name of a setting in the code stands in one of the two lists. A new one makes this fail until somebody has decided. */
    @Test fun everySettingIsInTheBackupOrBelongsToTheDevice() {
        // files, folders, what screens hand to each other, and two controller types: no settings
        val other =
            setOf(
                "cauldron_art", "cauldron_known_games", "cauldron_restore", "cauldron_pause_still", "cauldron_still", "cauldron_sim", "cauldron_controller", "cauldron_launched",
                "flint_covers", "flint_details", "flint_dreamcast", "flint_saturn",
            )
        val names = HashSet<String>()
        val roots = listOf("src/main/java", "../retrograde-app-shared/src/main/java").map { File(it) }
        roots.forEach { assertTrue("not found: " + it.absolutePath, it.isDirectory) }
        roots.flatMap { it.walkTopDown().toList() }.filter { it.extension == "kt" && it.name != "Backup.kt" }.forEach { f ->
            Regex("\"((?:flint|cauldron)_[A-Za-z0-9_]*)").findAll(f.readText()).forEach { names += it.groupValues[1] }
        }
        assertTrue("the settings were found", names.size > 60)
        val known = Backup.IN_BACKUP + Backup.DEVICE_ONLY + other
        assertEquals("in neither the backup nor DEVICE_ONLY", emptyList<String>(), names.filter { it !in known }.sorted())
        assertEquals("in both", emptySet<String>(), Backup.IN_BACKUP.intersect(Backup.DEVICE_ONLY))
        // Lemuroid's own: these are rows that do something, not settings
        val rows =
            setOf(
                "rescan", "stop_rescan", "display_bios_info", "advanced_settings", "open_cores_selection", "open_gamepad_settings", "open_save_sync_settings",
                "save_sync_force_refresh", "reset_gamepad_bindings", "reset_settings", "save_sync_configure",
            )
        val lemuroid =
            listOf("src/main/res/values/keys.xml", "../retrograde-app-shared/src/main/res/values/keys.xml").flatMap { f ->
                Regex("<string name=\"pref_key_[^\"]*\"[^>]*>([^<]*)<").findAll(File(f).readText()).map { it.groupValues[1] }.toList()
            }
        assertTrue(lemuroid.size > 20)
        assertEquals("Lemuroid's, in neither", emptyList<String>(), lemuroid.filter { it !in known && it !in rows })
    }

    @Test fun everySettingComesBack() =
        runBlocking {
            FlintPrefs.p(app).edit()
                .putInt("flint_theme", 2).putInt("cauldron_controller_mode", 1).putString("cauldron_game_buttons", "letters").putString("cauldron_own_buttons_snes9x", "96:97")
                .putString("cauldron_pad_system_snes_l", "[]").putBoolean("cauldron_update_auto", false).putFloat("some_number", 1f).putLong("some_long", 5L)
                .putStringSet("flint_hidden", setOf("a", "b")).putBoolean("enable_rumble", true).putString("pref_key_core_selection_snes", "x")
                .putString("flint_suite_folder", "here").putString("cauldron_letters_swapped", "yes").putBoolean("flint_setup_done", true).commit()
            val text = Backup.write(app, emptyList()).toString()
            anotherDevice()
            FlintPrefs.p(app).edit().putString("flint_suite_folder", "there").commit()
            assertEquals(11, Backup.readSettings(app, JSONObject(text)))
            val p = FlintPrefs.p(app)
            assertEquals(2, p.getInt("flint_theme", 0))
            assertEquals(1, p.getInt("cauldron_controller_mode", 0))
            assertEquals("letters", p.getString("cauldron_game_buttons", null))
            assertEquals("96:97", p.getString("cauldron_own_buttons_snes9x", null))
            assertEquals("[]", p.getString("cauldron_pad_system_snes_l", null))
            assertFalse(p.getBoolean("cauldron_update_auto", true))
            assertEquals(1f, p.getFloat("some_number", 0f))
            assertEquals(5L, p.getLong("some_long", 0L))
            assertEquals(setOf("a", "b"), p.getStringSet("flint_hidden", null))
            assertTrue(p.getBoolean("enable_rumble", false))
            assertEquals("the folder of this device stays", "there", p.getString("flint_suite_folder", null))
            assertFalse(p.contains("cauldron_letters_swapped"))
            assertFalse(p.contains("flint_setup_done"))
        }

    @Test fun anOldBackupStillRestores() {
        FlintPrefs.p(app).edit().putInt("cauldron_pad_opacity", 40).commit()
        val old = JSONObject("""{"flint":1,"settings":{"flint_theme":1,"flint_play_7":{"long":12},"flint_hidden":{"set":["x"]},"flint_suite_folder":"old"}}""")
        assertEquals(3, Backup.readSettings(app, old))
        Backup.keepGames(app, old)
        assertEquals(1, FlintPrefs.theme(app))
        assertEquals(12L, FlintPrefs.playMinutes(app, 7))
        assertEquals("what it doesn't hold stays", 40, FlintPrefs.padOpacity(app))
        assertEquals(null, FlintPrefs.suiteFolder(app))
    }

    /** The number of a game is another one on the next install: its settings and pictures still go to the right game. */
    @Test fun whatBelongsToAGameFindsItAgain() =
        runBlocking {
            val folder = Folder()
            val mario = add("snes", "Mario.sfc")
            val zelda = add("snes", "Zelda.sfc")
            FlintPrefs.addPlayTime(app, zelda.id, 3_600_000)
            FlintPrefs.setGameCore(app, zelda.id, "core")
            FlintPrefs.p(app).edit().putString("cauldron_pad_game_${zelda.id}_l", "[1]").commit()
            choose(zelda, Pictures.COVER, 1)
            choose(zelda, Pictures.HERO, 2)
            val text = backup(folder)
            assertFalse("no number of the database", text.contains("_${zelda.id}\"") || text.contains("game_${zelda.id}_"))

            anotherDevice()
            val z = add("snes", "Zelda.sfc", "Games/snes")
            val m = add("snes", "Mario.sfc", "Games/snes")
            assertEquals("the numbers are the other way round", mario.id, z.id)
            Backup.readSettings(app, JSONObject(text))
            Backup.keepGames(app, JSONObject(text))
            val r = Backup.applyGames(app, db, { folder })
            assertEquals(listOf(3, 2, 0), listOf(r.settings, r.pictures, r.missing))
            assertEquals(60L, FlintPrefs.playMinutes(app, z.id))
            assertEquals(0L, FlintPrefs.playMinutes(app, m.id))
            assertEquals("core", FlintPrefs.gameCore(app, z.id))
            assertEquals("[1]", FlintPrefs.p(app).getString("cauldron_pad_game_${z.id}_l", null))
            assertArrayEquals(png(1), bytes(z, Pictures.COVER))
            assertArrayEquals(png(2), bytes(z, Pictures.HERO))
            assertEquals("code1", Meta.pickedCode(app, now(z), Pictures.COVER))
            assertTrue("no search replaces it", Meta.chosen(app, now(z), Pictures.HERO))
        }

    @Test fun onlyChosenPicturesAndEachOnlyOnce() =
        runBlocking {
            val folder = Folder()
            val a = add("snes", "A.sfc")
            val b = add("snes", "B.sfc")
            choose(a, Pictures.COVER, 1)
            choose(b, Pictures.COVER, 1)
            choose(b, Pictures.LOGO, 2)
            // found by a search: not the player's
            Meta.book(app).replace(a.fileUri, Pictures.WIDE, byPlayer = false, keepOld = false, why = "found") { it.writeBytes(png(9)) }
            val first = backup(folder)
            assertEquals("and .nomedia, empty", 3, folder.all.size)
            assertEquals(0, folder.all[".nomedia"]!!.size)
            assertEquals(2, folder.writes)
            assertFalse(first.contains("\"wide\""))
            backup(folder)
            assertEquals("only what is new is copied", 2, folder.writes)
            choose(a, Pictures.COVER, 3)
            backup(folder)
            assertEquals(3, folder.writes)
        }

    @Test fun aPictureGoesOnlyWhenNoBackupNamesIt() =
        runBlocking {
            val folder = Folder()
            val a = add("snes", "A.sfc")
            choose(a, Pictures.COVER, 1)
            val first = backup(folder)
            choose(a, Pictures.COVER, 2)
            val second = backup(folder)
            folder.all["my own.png"] = png(5)
            assertEquals(0, Backup.dropPictures(app, listOf(first, second), folder))
            assertEquals("one that can't be read may name it", 0, Backup.dropPictures(app, listOf(null, second), folder))
            assertEquals(0, Backup.dropPictures(app, listOf("{broken", second), folder))
            assertEquals(1, Backup.dropPictures(app, listOf(second), folder))
            assertEquals("another file is never touched", 3, folder.all.size)
            assertTrue("my own.png" in folder.all)
        }

    /** In the setup the games aren't there yet: what belongs to them waits, and stays in a backup made meanwhile. */
    @Test fun aGameFoundLaterGetsItsPictures() =
        runBlocking {
            val folder = Folder()
            choose(add("snes", "A.sfc"), Pictures.COVER, 1)
            choose(add("gba", "B.gba"), Pictures.COVER, 2)
            val text = backup(folder)
            anotherDevice()
            Backup.keepGames(app, JSONObject(text))
            assertEquals(0, Backup.applyGames(app, db, { folder }).pictures)
            assertEquals("still in the next backup", 0, Backup.dropPictures(app, listOf(backup(folder)), folder))
            val a = add("snes", "A.sfc")
            assertEquals(1, Backup.applyGames(app, db, { folder }).pictures)
            assertArrayEquals(png(1), bytes(a, Pictures.COVER))
            // chosen before the backup's one could come: the player's newer choice stays
            val b = add("gba", "B.gba")
            choose(b, Pictures.COVER, 7)
            Backup.applyGames(app, db, { folder })
            assertArrayEquals(png(7), bytes(b, Pictures.COVER))
        }

    @Test fun aMissingFileIsCounted() =
        runBlocking {
            val folder = Folder()
            val a = add("snes", "A.sfc")
            choose(a, Pictures.COVER, 1)
            val text = backup(folder)
            folder.all.clear()
            choose(a, Pictures.COVER, 2)
            Backup.keepGames(app, JSONObject(text))
            val r = Backup.applyGames(app, db, { folder })
            assertEquals(0 to 1, r.pictures to r.missing)
            assertArrayEquals("what is there stays", png(2), bytes(a, Pictures.COVER))
        }

    /** Restored first, the folder of the games chosen afterwards: favorites, collections and pictures find their games. */
    @Test fun favoritesAndCollectionsFindTheirGames() =
        runBlocking {
            val folder = Folder()
            val a = add("snes", "A.sfc")
            val b = add("snes", "B.sfc")
            db.gameDao().update(a.copy(isFavorite = true))
            val c = com.swordfish.lemuroid.app.flint.Collections
            val id = c.create(app, "Mine")
            c.toggle(app, id, a.fileUri)
            c.toggle(app, id, b.fileUri)
            choose(b, Pictures.COVER, 4)
            val text = backup(folder)
            anotherDevice()
            Backup.readSettings(app, JSONObject(text))
            Backup.keepGames(app, JSONObject(text))
            Backup.applyGames(app, db, { folder })
            val b2 = add("snes", "B.sfc", "Hearth/Roms/snes")
            val a2 = add("snes", "A.sfc", "Hearth/Roms/snes")
            Backup.applyGames(app, db, { folder })
            assertTrue(now(a2).isFavorite)
            assertFalse(now(b2).isFavorite)
            assertEquals(listOf(a2.fileUri, b2.fileUri), c.get(app, id)!!.files)
            assertArrayEquals(png(4), bytes(b2, Pictures.COVER))
        }

    /** Chosen before Cauldron noted which: all that are really there are marked, once. */
    @Test fun oldChoicesAreMarkedOnce() =
        runBlocking {
            val folder = Folder()
            val a = add("snes", "A.sfc")
            val b = add("snes", "B.sfc")
            val book = Meta.book(app)
            book.replace(a.fileUri, Pictures.HERO, byPlayer = true, keepOld = false, why = "chosen") { it.writeBytes(png(1)) }
            book.replace(a.fileUri, Pictures.LOGO, byPlayer = false, keepOld = false, why = "found") { it.writeBytes(png(2)) }
            book.replace(b.fileUri, Pictures.HERO, byPlayer = false, keepOld = false, why = "found") { it.writeBytes(png(3)) }
            Meta.markOnce(app, db.gameDao().flintAll())
            assertEquals("before", Meta.pickedCode(app, a, Pictures.HERO))
            assertEquals("before", Meta.pickedCode(app, a, Pictures.LOGO))
            assertEquals("not there", null, Meta.pickedCode(app, a, Pictures.WIDE))
            assertEquals("only found by a search", null, Meta.pickedCode(app, b, Pictures.HERO))
            backup(folder)
            assertEquals(2, folder.writes)
            Meta.setPickedCode(app, a, Pictures.HERO, null)
            Meta.setPickedCode(app, a, Pictures.LOGO, null)
            Meta.markOnce(app, db.gameDao().flintAll())
            assertEquals("only once", null, Meta.pickedCode(app, a, Pictures.HERO))
        }

    @Test fun aPictureThatIsGoneComesBack() =
        runBlocking {
            val folder = Folder()
            val a = add("snes", "A.sfc")
            choose(a, Pictures.COVER, 1)
            choose(a, Pictures.WIDE, 2)
            val text = backup(folder)
            assertEquals("nothing is gone", 0, Backup.bringBack(app, db, { folder }, { listOf(text) }))
            Meta.pictureFile(app, now(a), Pictures.COVER)!!.delete()
            Meta.pictureFile(app, now(a), Pictures.WIDE)!!.delete()
            Meta.checkOnStart(app, db)
            assertEquals("without the folder it waits", 0, Backup.bringBack(app, db, { null }, { listOf(text) }))
            assertEquals(2, Backup.bringBack(app, db, { folder }, { listOf("{broken", text) }))
            assertArrayEquals(png(1), bytes(a, Pictures.COVER))
            assertArrayEquals(png(2), bytes(a, Pictures.WIDE))
            // removed by the player: it stays away
            Meta.clearArt(app, now(a), Pictures.WIDE)
            assertEquals(0, Backup.bringBack(app, db, { folder }, { listOf(text) }))
        }

    /** A picture that can't be copied is counted and not named; the rest of the backup is there. */
    @Test fun aPictureThatCannotBeCopied() =
        runBlocking {
            val full = object : Backup.Place {
                override fun files() = emptyMap<String, Long>()

                override fun read(name: String): ByteArray? = null

                override fun write(
                    name: String,
                    bytes: ByteArray,
                ) = false

                override fun delete(name: String) = false
            }
            val a = add("snes", "A.sfc")
            choose(a, Pictures.COVER, 1)
            FlintPrefs.setTheme(app, 2)
            val c = Backup.copyPictures(app, db.gameDao().flintAll(), full)
            assertEquals(0 to 1, c.count to c.failed)
            assertEquals(2, Backup.write(app, db.gameDao().flintAll(), c.games).getJSONObject("settings").getInt("flint_theme"))
        }

    /** The newest ten stay, by hand or by itself; only files with a name as Cauldron gives them can go. */
    @Test fun theNewestTenStay() {
        val names = (1..12).map { "cauldron-backup-202612%02d-0900.json".format(it) }
        assertEquals(emptySet<String>(), Backup.tooOld(names.take(10), names[9]))
        assertEquals(setOf(names[0], names[1]), Backup.tooOld(names.shuffled(), names[11]))
        val others = listOf("flint-backup-20250101-0900.json", "cauldron-backup-mine.json", "hearth-backup-20200101-090000.json", "photo.png")
        assertEquals("the old name counts too, others never go", setOf(names[0], names[1], others[0]), Backup.tooOld(names + others, names[11]))
    }

    /** The clock was set back (an empty battery): the new backup has the oldest name and still stays, and ten stay in all. */
    @Test fun theOneJustWrittenStays() {
        val names = (1..10).map { "cauldron-backup-202612%02d-0900.json".format(it) }
        val fresh = "cauldron-backup-20250101-0003.json"
        assertEquals(setOf(names[0]), Backup.tooOld(names + fresh, fresh))
        assertEquals("the next one is right again: then it is an old one like any other", setOf(fresh), Backup.tooOld(names + fresh, names[9]))
    }

    @Test fun aWeekAfterTheLastOne() {
        val day = 24L * 3600 * 1000
        val now = 1_800_000_000_000L
        assertFalse("not before the setup is done", Backup.due(app, now))
        FlintPrefs.p(app).edit().putBoolean("flint_setup_done", true).commit()
        assertTrue("on by default, and there was none yet", Backup.due(app, now))
        FlintPrefs.setLastBackup(app, now - 6 * day, "x")
        assertFalse(Backup.due(app, now))
        FlintPrefs.setLastBackup(app, now - 7 * day, "x")
        assertTrue(Backup.due(app, now))
        FlintPrefs.setLastBackup(app, now + day, "x")
        assertTrue("the clock was set back", Backup.due(app, now))
        FlintPrefs.setWeeklyBackup(app, false)
        assertFalse(Backup.due(app, now))
    }

    /** Without a change there is no weekly backup. */
    @Test fun onlyWhenSomethingChanged() =
        runBlocking {
            val a = add("snes", "A.sfc")
            val folder = Folder()
            suspend fun print() = db.gameDao().flintAll().let { games -> Backup.print(Backup.write(app, games, Backup.copyPictures(app, games, folder).games)) }
            FlintPrefs.p(app).edit().putStringSet("flint_hidden", setOf("a", "b", "c")).commit()
            var last = print()
            FlintPrefs.setLastBackup(app, 5L, last)
            FlintPrefs.p(app).edit().putString("flint_last_tab", "gba").putStringSet("flint_hidden", setOf("c", "a", "b")).commit()
            assertEquals("the last tab, the backup itself and another order are no change", last, print())

            suspend fun changes(what: String) {
                val now = print()
                assertFalse(what, now == last)
                last = now
            }
            FlintPrefs.setTheme(app, 2)
            changes("a setting")
            FlintPrefs.addPlayTime(app, a.id, 3_600_000)
            changes("playtime")
            db.gameDao().update(now(a).copy(isFavorite = true))
            changes("a favorite")
            db.gameDao().update(now(a).copy(customName = "Aladdin"))
            changes("a name")
            db.gameDao().update(now(a).copy(customName = null))
            changes("no name of its own any more")
            choose(a, Pictures.COVER, 1)
            changes("a picture")
        }

    /** Names the player gave a game: the only thing changed on it is enough, and it finds its game on another install. */
    @Test fun namesComeBack() =
        runBlocking {
            val a = add("snes", "A.sfc")
            add("snes", "B.sfc")
            val c = add("snes", "C.sfc")
            db.gameDao().update(now(a).copy(customName = "Aladdin"))
            db.gameDao().update(now(c).copy(customName = "Contra"))
            val o = Backup.write(app, db.gameDao().flintAll())
            assertEquals("only games with something of their own", 2, o.getJSONArray("games").length())
            val text = o.toString()

            anotherDevice()
            val b2 = add("snes", "B.sfc")
            val a2 = add("snes", "A.sfc")
            db.gameDao().update(now(a2).copy(customName = "Newer"))
            db.gameDao().update(now(b2).copy(customName = "Mine"))
            Backup.keepGames(app, JSONObject(text))
            Backup.applyGames(app, db, { null })
            assertEquals("right after a restore the backup's counts", "Aladdin", now(a2).customName)
            assertEquals("a game without a name in the backup keeps its own", "Mine", now(b2).customName)
            // found later: it gets its name before any search, and one given meanwhile stays
            val c2 = add("snes", "C.sfc")
            Backup.applyGames(app, db, { null })
            assertEquals("Contra", now(c2).customName)

            anotherDevice()
            Backup.keepGames(app, JSONObject(text))
            Backup.applyGames(app, db, { null })
            val c3 = add("snes", "C.sfc")
            db.gameDao().update(now(c3).copy(customName = "Meanwhile"))
            Backup.applyGames(app, db, { null })
            assertEquals("Meanwhile", now(c3).customName)
        }

    /** With the card out only the pictures wait: the name comes at once, and not a second time over a newer one. */
    @Test fun aNameDoesNotWaitForThePictures() =
        runBlocking {
            val folder = Folder()
            val a = add("snes", "A.sfc")
            choose(a, Pictures.COVER, 1)
            db.gameDao().update(now(a).copy(customName = "Aladdin"))
            val text = backup(folder)
            anotherDevice()
            val a2 = add("snes", "A.sfc")
            FlintPrefs.setSuiteFolder(app, "content://out")
            Backup.keepGames(app, JSONObject(text))
            Backup.applyGames(app, db, { null })
            assertEquals("Aladdin", now(a2).customName)
            db.gameDao().update(now(a2).copy(customName = null))
            Backup.applyGames(app, db, { folder })
            assertEquals("removed meanwhile", null, now(a2).customName)
            assertArrayEquals(png(1), bytes(a2, Pictures.COVER))
        }

    @Test fun anOldBackupLeavesTheNames() =
        runBlocking {
            val a = add("snes", "A.sfc")
            db.gameDao().update(now(a).copy(customName = "Mine"))
            Backup.keepGames(app, JSONObject("""{"games":[{"system":"snes","file":"A.sfc","folder":"Roms/snes","favorite":true}]}"""))
            Backup.applyGames(app, db, { null })
            assertEquals("Mine", now(a).customName)
            assertTrue(now(a).isFavorite)
        }

    /** A backup restored in the setup: Match Hearth set by hand in this setup stays; else the backup decides, as for the button layout. */
    @Test fun matchHearthInTheSetup() {
        fun after(
            backup: Boolean,
            before: () -> Unit,
        ): Boolean {
            FlintPrefs.p(app).let { p -> p.edit().also { e -> p.all.keys.forEach { e.remove(it) } }.commit() }
            before()
            val hand = FlintPrefs.matchByHand(app)
            val back = FlintPrefs.keepSetupChoices(app)
            Backup.readSettings(app, JSONObject("""{"settings":{"flint_follow_hearth":$backup,"cauldron_match_by_hand":true}}"""))
            back()
            assertEquals("what comes from a backup is not set by hand", hand, FlintPrefs.matchByHand(app))
            return FlintPrefs.followHearth(app)
        }

        // the switch itself, pressed
        fun press(on: Boolean) {
            FlintPrefs.setFollowHearth(app, on)
            FlintPrefs.setMatchByHand(app, true)
        }
        assertFalse("set by hand to off", after(true) { press(false) })
        assertTrue("set by hand to on", after(false) { press(true) })
        assertTrue("never touched", after(true) {})
        assertFalse("never touched", after(false) {})
        // a second backup right after: still nobody pressed the switch
        after(true) {}
        val again = FlintPrefs.keepSetupChoices(app)
        Backup.readSettings(app, JSONObject("""{"settings":{"flint_follow_hearth":false}}"""))
        again()
        assertFalse(FlintPrefs.followHearth(app))
        // pressed in an earlier setup, in Settings, or before anybody noted it: the setup that is run again starts afresh
        assertTrue("an earlier setup", after(true) { press(false); FlintPrefs.newSetup(app) })
        assertFalse("an earlier setup", after(false) { press(true); FlintPrefs.newSetup(app) })
        assertTrue("saved long ago", after(true) { FlintPrefs.setFollowHearth(app, false) })
        assertFalse("pressed again in this one", after(true) { press(true); FlintPrefs.newSetup(app); press(false) })
        // running the setup again changes nothing by itself
        press(true)
        FlintPrefs.newSetup(app)
        assertTrue(FlintPrefs.followHearth(app))
    }

    /** The button layout in the setup: whatever nobody touched in this setup comes from the backup, what was set by hand stays. */
    @Test fun buttonLayoutInTheSetup() {
        val left = """{"settings":{"flint_hearth_buttons":true,"flint_nintendo_layout":true,"cauldron_setup_layout_by_hand":true,"cauldron_setup_confirm_by_hand":true}}"""
        val right = """{"settings":{"flint_hearth_buttons":false,"flint_nintendo_layout":false}}"""

        /** "Use Hearth's button layout" and "the right button confirms" (Cauldron's own choice) after the backup. */
        fun after(
            backup: String,
            before: () -> Unit,
        ): Pair<Boolean, Boolean> {
            FlintPrefs.p(app).let { p -> p.edit().also { e -> p.all.keys.forEach { e.remove(it) } }.commit() }
            before()
            val back = FlintPrefs.keepSetupChoices(app)
            Backup.readSettings(app, JSONObject(backup))
            back()
            return FlintPrefs.hearthButtons(app) to FlintPrefs.ownNintendoLayout(app)
        }
        assertEquals("nobody touched it", true to true, after(left) {})
        assertEquals("nobody touched it", false to false, after(right) {
            // set by itself at the first start, and long before this setup
            FlintPrefs.setHearthButtons(app, true)
            FlintPrefs.setNintendoLayout(app, true)
        })
        assertEquals("the switch was pressed, the confirm button wasn't", false to true, after(left) {
            FlintPrefs.setHearthButtons(app, false)
            FlintPrefs.markLayoutByHand(app)
        })
        assertEquals("the switch was pressed", true to false, after(right) {
            FlintPrefs.setHearthButtons(app, true)
            FlintPrefs.markLayoutByHand(app)
        })
        assertEquals("the confirm button was learned: Hearth's layout stays off too", false to false, after(left) { com.swordfish.lemuroid.app.flint.ui.chooseConfirm(app, false) })
        assertEquals("learned, the right one", false to true, after(right) { com.swordfish.lemuroid.app.flint.ui.chooseConfirm(app, true) })
        assertEquals("the setup is run again: nothing in it was touched yet", true to true, after(left) {
            com.swordfish.lemuroid.app.flint.ui.chooseConfirm(app, false)
            FlintPrefs.markLayoutByHand(app)
            FlintPrefs.newSetup(app)
        })
        // the marks of another device's setup are in no backup
        after(left) {}
        assertEquals("a second backup right after decides again", false, FlintPrefs.keepSetupChoices(app).let { Backup.readSettings(app, JSONObject(right)); it(); FlintPrefs.hearthButtons(app) })
    }

    /** The view of the games chosen before 0.3.0-rc20 stays, on the device and from an older backup: it is saved as it always was. */
    @Test fun theViewStays() {
        fun view(json: String): com.swordfish.lemuroid.app.flint.ui.firelight.FireView {
            FlintPrefs.p(app).let { p -> p.edit().also { e -> p.all.keys.forEach { e.remove(it) } }.commit() }
            Backup.readSettings(app, JSONObject(json))
            return com.swordfish.lemuroid.app.flint.ui.LibraryView.of(app)
        }
        val views = com.swordfish.lemuroid.app.flint.ui.LibraryView.ALL.associateBy { it.title }
        assertEquals("nothing chosen", views["Grid"], view("""{"settings":{"flint_theme":1}}"""))
        assertEquals(views["Grid"], view("""{"settings":{"flint_grid_view":true,"cauldron_library_style":0}}"""))
        assertEquals(views["List"], view("""{"settings":{"flint_grid_view":false}}"""))
        assertEquals(views["List"], view("""{"settings":{"flint_grid_view":false,"cauldron_library_style":0}}"""))
        assertEquals(views["Showcase"], view("""{"settings":{"flint_grid_view":true,"cauldron_library_style":1,"cauldron_game_page_first":false}}"""))
        assertFalse(FlintPrefs.gamePageFirst(app))
        // and an older version still reads what is chosen now
        views.values.forEach { v ->
            com.swordfish.lemuroid.app.flint.ui.LibraryView.choose(app, v)
            assertEquals(v, com.swordfish.lemuroid.app.flint.ui.LibraryView.of(app))
            val all = FlintPrefs.p(app).all
            assertEquals(if (v == views["Showcase"]) 1 else 0, all["cauldron_library_style"])
            if (v != views["Showcase"]) assertEquals(v == views["Grid"], all["flint_grid_view"])
        }
    }

    // ---- the whole way into a Hearth folder, a plain one here ----

    private val hearth get() = File(app.filesDir, "card/Hearth")
    private val old get() = File(app.filesDir, "Documents/Hearth")

    /** The backups in Hearth/Backups or the old place, the oldest name first. */
    private fun backups(d: File = File(hearth, "Backups")) = d.listFiles().orEmpty().map { it.name }.filter { Backup.isOwn(it) }.sorted()

    private fun connect(withOld: Boolean = true) {
        hearth.mkdirs()
        old.mkdirs()
        FlintPrefs.setSuiteFolder(app, android.net.Uri.fromFile(hearth).toString())
        if (withOld) FlintPrefs.p(app).edit().putString("flint_hearth_folder", android.net.Uri.fromFile(old).toString()).commit()
        FlintPrefs.p(app).edit().putBoolean("flint_setup_done", true).commit()
    }

    private val day = 24L * 3600 * 1000

    /** The start of Cauldron [days] after the last backup: whether it made one. */
    private suspend fun start(days: Int = 8) = Backup.weekly(app, db, System.currentTimeMillis() + days * day) != null

    @Test fun theWeeklyBackup() =
        runBlocking {
            connect()
            add("snes", "A.sfc")
            assertTrue("the first one", start(0))
            assertEquals(1, backups().size)
            assertEquals("both places", backups(), backups(old))
            FlintPrefs.setTheme(app, 2)
            assertFalse("not before a week is over", start(6))
            assertTrue("a week, and a change", start(7))
            assertFalse("a week, and nothing new", start(8))
            assertEquals(2, backups().size)
            FlintPrefs.setLastBackup(app, System.currentTimeMillis() + 400 * day, FlintPrefs.backupPrint(app))
            assertFalse("the last one in the future counts as due, but nothing changed", start(0))
            FlintPrefs.setTheme(app, 1)
            assertTrue("in the future, and a change", start(9))
            assertEquals(3, backups().size)
            assertTrue("by hand always, also without a change", Backup.toHearth(app, db, Backup.stamp(System.currentTimeMillis() + 10 * day)).written)
            assertEquals(4, backups().size)
        }

    /** Deleted, or another Hearth folder: there has to be one again, also when nothing changed. A copy in the old place is none. */
    @Test fun noneInTheHearthFolderCountsAsChanged() =
        runBlocking {
            connect()
            assertTrue(start(0))
            assertFalse(start(8))
            File(hearth, "Backups").listFiles()!!.filter { it.isFile }.forEach { it.delete() }
            assertEquals(1, backups(old).size)
            assertTrue(start(8))
            assertEquals(1, backups().size)
        }

    /** With ten there and the clock set back: the new one stays, with the picture only it names. */
    @Test fun theClockWasSetBack() =
        runBlocking {
            connect()
            val b = File(hearth, "Backups").apply { mkdirs() }
            (1..10).forEach { File(b, "cauldron-backup-202612%02d-0900.json".format(it)).writeText("""{"flint":1,"settings":{},"games":[]}""") }
            val a = add("snes", "A.sfc")
            choose(a, Pictures.COVER, 1)
            assertTrue(Backup.toHearth(app, db, "20250101-0003").written)
            assertEquals(10, backups().size)
            assertEquals("cauldron-backup-20250101-0003.json", backups().first())
            assertEquals("its picture is still there", 1, File(b, "Artwork/cauldron").listFiles()!!.count { it.name.endsWith(".png") })
        }

    /** A picture that can't be copied is no reason for a backup; once it can be, it is one. */
    @Test fun aFailedPictureIsNoReasonForABackup() =
        runBlocking {
            connect()
            val a = add("snes", "A.sfc")
            choose(a, Pictures.COVER, 1)
            // a file where the folder for the pictures should be
            val artwork = File(hearth, "Backups/Artwork").apply { parentFile!!.mkdirs(); writeText("x") }
            assertTrue(start(0))
            assertFalse("it failed again, and nothing else changed", start(8))
            assertFalse(start(30))
            assertEquals(1, backups().size)
            artwork.delete()
            assertTrue("now it could be copied", start(30))
            assertEquals(2, backups().size)
            assertEquals(1, File(hearth, "Backups/Artwork/cauldron").listFiles()!!.count { it.name.endsWith(".png") })
            assertFalse(start(60))
        }

    // ---- the SD card with the Hearth folder is out ----

    private val drawer get() = File(app.filesDir, "drawer")

    private fun cardOut() = assertTrue(hearth.renameTo(drawer))

    private fun cardIn() = assertTrue(drawer.renameTo(hearth))

    private fun everything(d: File) = d.walkTopDown().filter { it.isFile }.map { it.path + it.readText() }.toList().sorted()

    @Test fun nothingIsWrittenElsewhereWhileTheCardIsOut() =
        runBlocking {
            connect()
            val a = add("snes", "A.sfc")
            choose(a, Pictures.COVER, 1)
            assertTrue(start(0))
            com.swordfish.lemuroid.app.flint.SharedFavorites.sync(app, db)
            assertEquals("both copies while the folder is there", listOf(true, true), listOf(hearth, old).map { d -> d.walkTopDown().any { it.name == "cauldron-shared.json" } })
            cardOut()
            val before = everything(old)
            FlintPrefs.setTheme(app, 2)
            db.gameDao().update(now(a).copy(isFavorite = true))
            assertFalse("the weekly backup waits", start(8))
            val byHand = Backup.toHearth(app, db, "20270101-0900")
            assertTrue(byHand.notFound && !byHand.written)
            com.swordfish.lemuroid.app.flint.SharedFavorites.sync(app, db)
            assertEquals("nothing in the old place", before, everything(old))
            assertFalse("and no new Hearth folder", hearth.exists())
            assertTrue("reading there stays allowed", com.swordfish.lemuroid.app.flint.SuiteFolder.backupPlaces(app, create = false).isNotEmpty())
            cardIn()
            assertTrue("the card is back: the weekly backup is due", start(8))
            assertEquals(2, backups().size)
            assertEquals(backups(), backups(old))
        }

    // ---- the backup before an update ----

    private suspend fun beforeUpdate(days: Int = 0) = Backup.beforeUpdate(app, db, System.currentTimeMillis() + days * day)

    @Test fun beforeAnUpdate() =
        runBlocking {
            add("snes", "A.sfc")
            assertTrue("without a Hearth folder it asks first", beforeUpdate().question!!.contains("no Hearth folder"))
            assertFalse("and nothing is written", hearth.exists())
            connect()
            // it doesn't wait for a week, and doesn't need the weekly backup
            FlintPrefs.setWeeklyBackup(app, false)
            assertEquals(null, beforeUpdate().question)
            assertEquals(1, backups().size)
            assertEquals("nothing new: none, and nothing is asked", null, beforeUpdate(1).question)
            assertEquals(1, backups().size)
            FlintPrefs.setTheme(app, 2)
            assertEquals(null, beforeUpdate(2).question)
            assertEquals(2, backups().size)
            // it is among the ten
            (3..14).forEach {
                FlintPrefs.setTheme(app, it % 2)
                assertEquals(null, beforeUpdate(it).question)
            }
            assertEquals(10, backups().size)
        }

    @Test fun beforeAnUpdateWithoutTheCard() =
        runBlocking {
            connect()
            add("snes", "A.sfc")
            assertEquals(null, beforeUpdate().question)
            cardOut()
            assertTrue("asked also when nothing changed", beforeUpdate(1).question!!.contains("can't be reached"))
            assertFalse("no new Hearth folder", hearth.exists())
            assertEquals("nothing in the old place", 1, backups(old).size)
            cardIn()
            assertEquals(null, beforeUpdate(2).question)
        }

    @Test fun beforeAnUpdateThatCannotBeWritten() =
        runBlocking {
            connect(withOld = false)
            add("snes", "A.sfc")
            // a file where the folder for the backups should be
            File(hearth, "Backups").writeText("x")
            assertTrue(beforeUpdate().question!!.contains("could not write"))
        }

    /** Ten in each place, each counted for itself. */
    @Test fun tenInEachPlace() =
        runBlocking {
            connect()
            (10..21).forEach { assertTrue(Backup.toHearth(app, db, "202612$it-0900").written) }
            assertEquals(10, backups().size)
            assertEquals(backups(), backups(old))
            assertEquals("cauldron-backup-20261212-0900.json", backups().first())
        }

    /** A star set while the card is out goes into the shared file once it is back, with the time it was set. */
    @Test fun favoritesWaitForTheCard() =
        runBlocking {
            connect()
            val shared = com.swordfish.lemuroid.app.flint.SharedFavorites
            val a = add("snes", "A.sfc")
            val b = add("snes", "B.sfc")
            db.gameDao().update(now(a).copy(isFavorite = true))
            shared.sync(app, db)
            fun file(d: File) = JSONObject(d.walkTopDown().first { it.name == "cauldron-shared.json" }.readText()).getJSONObject("games")
            cardOut()
            val from = System.currentTimeMillis()
            db.gameDao().update(now(a).copy(isFavorite = false))
            db.gameDao().update(now(b).copy(isFavorite = true))
            FlintPrefs.setHidden(app, setOf("a.sfc"))
            shared.sync(app, db)
            val to = System.currentTimeMillis()
            shared.sync(app, db)
            assertFalse("the old place doesn't get it", file(old).has("snes/B.sfc"))
            Thread.sleep(30)
            cardIn()
            shared.sync(app, db)
            listOf(File(hearth, "Shared"), old).forEach { d ->
                val g = file(d)
                assertFalse(g.getJSONObject("snes/A.sfc").getBoolean("fav"))
                assertTrue(g.getJSONObject("snes/A.sfc").getBoolean("hidden"))
                assertTrue(g.getJSONObject("snes/B.sfc").getBoolean("fav"))
                assertTrue("the time of the change", g.getJSONObject("snes/A.sfc").getLong("favAt") in from..to)
                assertTrue(g.getJSONObject("snes/A.sfc").getLong("hiddenAt") in from..to)
                assertTrue("also of a game that had no entry", g.getJSONObject("snes/B.sfc").getLong("favAt") in from..to)
            }
            val written = File(hearth, "Shared/cauldron-shared.json").readText()
            shared.sync(app, db)
            assertEquals("once is enough", written, File(hearth, "Shared/cauldron-shared.json").readText())
        }

    /** Keys and the ScreenScraper login only when the player allows it; the device's own stay when the file has none. */
    @Test fun keysOnlyWhenAllowed() {
        FlintPrefs.setKey(app, "SteamGridDB", "secret-1")
        FlintPrefs.setKey(app, "ScreenScraper", "name:secret-2")
        FlintPrefs.setKey(app, "TheGamesDB", "")
        val without = Backup.write(app, emptyList()).toString()
        assertFalse("off by default", without.contains("secret") || without.contains("flint_key_"))
        FlintPrefs.setBackupKeys(app, true)
        val with = Backup.write(app, emptyList()).toString()
        assertTrue(with.contains("secret-1") && with.contains("secret-2"))
        assertFalse("an empty one isn't a key", with.contains("flint_key_TheGamesDB"))

        FlintPrefs.setKey(app, "SteamGridDB", "mine")
        Backup.readSettings(app, JSONObject(without))
        assertEquals("a file without keys leaves them", "mine", FlintPrefs.key(app, "SteamGridDB"))
        Backup.readSettings(app, JSONObject("""{"settings":{"flint_key_SteamGridDB":""}}"""))
        assertEquals("an old file with an empty key too", "mine", FlintPrefs.key(app, "SteamGridDB"))
        Backup.readSettings(app, JSONObject(with))
        assertEquals("a file with keys restores them", "secret-1", FlintPrefs.key(app, "SteamGridDB"))
        assertEquals("name:secret-2", FlintPrefs.key(app, "ScreenScraper"))
    }
}
