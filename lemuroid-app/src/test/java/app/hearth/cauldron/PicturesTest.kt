package app.hearth.cauldron

import com.swordfish.lemuroid.app.flint.Durable
import com.swordfish.lemuroid.app.flint.PictureBook
import com.swordfish.lemuroid.app.flint.PictureGame
import com.swordfish.lemuroid.app.flint.PictureLog
import com.swordfish.lemuroid.app.flint.Pictures
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Pictures are never lost (FIRELIGHT.md): Cauldron's library of pictures and its saving, tried against what went wrong
 * in Hearth. Robolectric only for org.json; nothing here draws.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class PicturesTest {
    private lateinit var root: File
    private lateinit var store: File
    private lateinit var art: File
    private lateinit var covers: File

    private val smw = "content://roms/snes/Super%20Mario%20World.sfc"
    private val metroid = "content://roms/snes/Super%20Metroid.sfc"

    @Before fun setUp() {
        root = kotlin.io.path.createTempDirectory("pictures").toFile()
        store = File(root, "cauldron_art.json")
        art = File(root, "art").apply { mkdirs() }
        covers = File(root, "covers").apply { mkdirs() }
        PictureLog.dir = root
    }

    private fun book() = PictureBook(store, art, covers)

    /** A small real PNG header and some bytes: enough to count as a picture. */
    private fun png(f: File): File {
        f.parentFile?.mkdirs()
        f.writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) + ByteArray(64) { (it + 1).toByte() })
        return f
    }

    private fun json(t: String) = runCatching { org.json.JSONObject(t) }.isSuccess

    // ---- saving ----

    @Test fun stoppedWhileWritingTheTemporaryFileKeepsTheLastSave() {
        Durable.write(store, """{"a":1}""") { json(it) }
        // the device went off while the next save was being written: half a temporary file
        File(store.path + ".tmp").writeText("""{"a":""")
        val r = Durable.read(store) { json(it) }
        assertEquals("""{"a":1}""", r.text)
    }

    @Test fun stoppedBetweenTheTwoRenamesReadsTheLastGoodCopy() {
        Durable.write(store, """{"a":1}""") { json(it) }
        Durable.write(store, """{"a":2}""") { json(it) }
        // gone right after the good copy became the backup and before the new file took its place
        store.renameTo(File(root, "lost"))
        val r = Durable.read(store) { json(it) }
        assertEquals("""{"a":1}""", r.text)
        assertTrue(r.fromBackup)
    }

    @Test fun aBrokenFileIsReadFromItsLastGoodCopy() {
        val b = book()
        b.edit(smw) { it.with(Pictures.HERO, png(File(art, Pictures.fileName(smw, Pictures.HERO, 1))).path) }
        b.edit(metroid) { it.with(Pictures.LOGO, png(File(art, Pictures.fileName(metroid, Pictures.LOGO, 1))).path) }
        store.writeText("{\"broken")
        val again = book()
        assertNotNull(again.get(smw).hero)
        assertFalse(again.damaged)
    }

    @Test fun aBrokenFileIsNeverTakenForAnEmptyLibrary() {
        store.writeText("not json at all")
        val b = book()
        assertNull(b.get(smw).hero)
        assertTrue(b.damaged)
        // the next save keeps the broken file beside it instead of writing over it unseen
        b.edit(smw) { it.copy(tried = true) }
        assertTrue(File(store.path + ".broken").readText().startsWith("not json"))
    }

    // ---- checking at every start ----

    @Test fun anEmptyPictureFileCountsAsGone() {
        val b = book()
        val empty = File(art, Pictures.fileName(smw, Pictures.HERO, 2)).apply { writeBytes(ByteArray(0)) }
        val zeros = File(art, Pictures.fileName(smw, Pictures.LOGO, 2)).apply { writeBytes(ByteArray(4096)) }
        b.edit(smw) { it.with(Pictures.HERO, empty.path).with(Pictures.LOGO, zeros.path) }
        assertFalse(Pictures.isPicture(empty))
        assertFalse(Pictures.isPicture(zeros))
        b.check(listOf(PictureGame(1, smw, "Super Mario World", null)))
        assertNull(b.get(smw).hero)
        assertNull(b.get(smw).logo)
        assertTrue(Pictures.HERO in b.wanted(smw))
    }

    @Test fun anErrorPageIsNoPicture() {
        val page = File(root, "page.html").apply { writeText("<html><body>Too many requests</body></html>") }
        assertFalse(Pictures.isPicture(page))
        val saved = Pictures.save(File(art, Pictures.fileName(smw, Pictures.HERO))) { f -> page.copyTo(f, overwrite = true) }
        assertNull(saved)
        assertTrue(art.listFiles().orEmpty().isEmpty())
    }

    @Test fun anEntryLostWhileTheFileIsThereIsLinkedAgain() {
        val file = png(File(art, Pictures.fileName(smw, Pictures.HERO, 5)))
        val cover = png(File(covers, Pictures.fileName(smw, Pictures.COVER, 5)))
        val fixes = book().check(listOf(PictureGame(7, smw, "Super Mario World", null)))
        val b = book()
        assertEquals(file.path, b.get(smw).hero)
        // the database lost the cover: it gets it back
        assertEquals(cover.path, fixes[7])
    }

    @Test fun theNewestOfTheGamesFilesIsLinked() {
        png(File(art, Pictures.fileName(smw, Pictures.HERO, 5)))
        val newer = png(File(art, Pictures.fileName(smw, Pictures.HERO, 9)))
        png(File(art, Pictures.fileName(metroid, Pictures.HERO, 12)))
        val b = book()
        b.check(listOf(PictureGame(7, smw, "Super Mario World", null)))
        assertEquals(newer.path, b.get(smw).hero)
    }

    @Test fun aFileThatIsGoneIsDroppedSoItCanBeFetched() {
        val b = book()
        b.edit(smw) { it.with(Pictures.WIDE, File(art, "gone.img").path) }
        b.check(listOf(PictureGame(1, smw, "Super Mario World", null)))
        assertNull(b.get(smw).wide)
        assertTrue(Pictures.WIDE in b.wanted(smw))
    }

    @Test fun anOldFileByTheGamesNumberIsKeptWhileItIsInUse() {
        // a cover from before this update, named by the game's number, that the database uses: it stays
        val old = png(File(covers, "7_123.img"))
        val fixes = book().check(listOf(PictureGame(7, smw, "Super Mario World", old.path)))
        assertTrue(fixes.isEmpty())
        assertTrue(old.exists())
        assertEquals(old.path, book().get(smw).cover)
    }

    @Test fun anOldFileByTheGamesNumberIsNotLinkedToAnotherGame() {
        // the number 7 may belong to another game now: that file is never taken for this one
        png(File(covers, "7_123.img"))
        val fixes = book().check(listOf(PictureGame(7, smw, "Super Mario World", null)))
        assertTrue(fixes.isEmpty())
    }

    // ---- searching ----

    @Test fun noInternetAtTheStartLeavesEverythingOpen() {
        val b = book()
        val n = b.found(smw, Pictures.ART_KINDS, emptyMap(), emptyMap(), anyAnswered = false, allAnswered = false) { _, _ -> error("nothing is downloaded") }
        assertEquals(0, n)
        assertFalse(b.get(smw).tried)
        assertTrue(b.get(smw).none.isEmpty())
        assertEquals(Pictures.ART_KINDS, b.wanted(smw))
    }

    @Test fun whenEverySourceAnsweredWithoutItItIsNotSearchedAgainByItself() {
        val b = book()
        b.found(smw, Pictures.ART_KINDS, emptyMap(), mapOf(Pictures.HERO to "https://example.com/hero.png"), anyAnswered = true, allAnswered = true) { _, f -> png(f) }
        assertNotNull(b.get(smw).hero)
        assertTrue(Pictures.LOGO in b.get(smw).none)
        assertTrue(b.wanted(smw).isEmpty())
        // by hand it is looked for again
        b.allowAgain(smw)
        assertEquals(listOf(Pictures.LOGO, Pictures.WIDE), b.wanted(smw))
    }

    @Test fun aSourceThatGaveNoAnswerLeavesItsKindsOpen() {
        val b = book()
        b.found(smw, Pictures.ART_KINDS, emptyMap(), mapOf(Pictures.HERO to "https://example.com/hero.png"), anyAnswered = true, allAnswered = false) { _, f -> png(f) }
        assertTrue(b.get(smw).none.isEmpty())
        assertEquals(listOf(Pictures.LOGO, Pictures.WIDE), b.wanted(smw))
    }

    @Test fun twoSearchesAtOnceForOneGameRunOneAtATime() =
        runBlocking {
            val b = book()
            val inside = CompletableDeferred<Unit>()
            val release = CompletableDeferred<Unit>()
            val first = async { b.oneSearch(smw, wait = false) { inside.complete(Unit); release.await(); "first" } }
            inside.await()
            // a search by itself gives way to the one running
            assertNull(b.oneSearch(smw, wait = false) { "second" })
            // another game is not held up
            assertEquals("other", b.oneSearch(metroid, wait = false) { "other" })
            // a search by hand waits for it
            val byHand = async { b.oneSearch(smw, wait = true) { "by hand" } }
            release.complete(Unit)
            assertEquals("first", first.await())
            assertEquals("by hand", byHand.await())
        }

    @Test fun thePlayersChoiceWhileASearchRunsCounts() {
        val b = book()
        val since = Pictures.ART_KINDS.associateWith { b.stamp(smw, it) }
        // the player picks a background while the search is still out
        val mine = b.replace(smw, Pictures.HERO, byPlayer = true, keepOld = false, why = "chosen") { f -> png(f) }
        b.found(smw, Pictures.ART_KINDS, since, mapOf(Pictures.HERO to "https://example.com/other.png"), anyAnswered = true, allAnswered = true) { _, f -> png(f) }
        assertEquals(mine!!.path, b.get(smw).hero)
    }

    @Test fun aRemovedPictureStaysRemoved() {
        val b = book()
        b.replace(smw, Pictures.LOGO, byPlayer = false, keepOld = false, why = "found") { f -> png(f) }
        b.remove(smw, Pictures.LOGO, keepFile = true)
        // its file is still there: the check doesn't bring it back, nor does a search by itself
        b.check(listOf(PictureGame(1, smw, "Super Mario World", null)))
        assertNull(b.get(smw).logo)
        assertFalse(Pictures.LOGO in b.wanted(smw))
        b.found(smw, listOf(Pictures.LOGO), emptyMap(), mapOf(Pictures.LOGO to "https://example.com/logo.png"), anyAnswered = true, allAnswered = true) { _, f -> png(f) }
        assertNull(b.get(smw).logo)
        // choosing one brings it back
        b.replace(smw, Pictures.LOGO, byPlayer = true, keepOld = false, why = "chosen") { f -> png(f) }
        assertNotNull(b.get(smw).logo)
        assertFalse(Pictures.LOGO in b.get(smw).removed)
    }

    @Test fun aReplacedPictureGoesOnlyOnceTheNewOneIsSaved() {
        val b = book()
        val first = b.replace(smw, Pictures.HERO, byPlayer = true, keepOld = false, why = "chosen") { f -> png(f) }!!
        // the new download is no picture: the old one stays
        val bad = b.replace(smw, Pictures.HERO, byPlayer = true, keepOld = false, why = "chosen") { f -> f.writeText("<html>") }
        assertNull(bad)
        assertTrue(first.exists())
        assertEquals(first.path, b.get(smw).hero)
    }

    @Test fun aGameThatWasMovedOrRenamedKeepsItsPictures() {
        val b = book()
        val hero = b.replace(smw, Pictures.HERO, byPlayer = true, keepOld = false, why = "chosen") { f -> png(f) }!!
        val cover = b.replace(smw, Pictures.COVER, byPlayer = true, keepOld = false, why = "chosen") { f -> png(f) }!!
        val moved = "content://roms/snes/SMW.sfc"
        b.moved(smw, moved)
        val again = book()
        assertEquals(hero.path, again.get(moved).hero)
        assertNull(again.get(smw).hero)
        // the database's new row has no cover yet: the check gives it the moved game's own
        val fixes = again.check(listOf(PictureGame(42, moved, "Super Mario World", null)))
        assertEquals(cover.path, fixes[42])
        assertTrue(again.wanted(moved).containsAll(listOf(Pictures.LOGO, Pictures.WIDE)))
        assertFalse(Pictures.HERO in again.wanted(moved))
    }

    @Test fun theLogHasNoWebAddresses() {
        PictureLog.add("Saved from https://user:secret@example.com/a.png")
        assertFalse(PictureLog.text().contains("secret"))
    }
}
