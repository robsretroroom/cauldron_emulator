package app.hearth.cauldron

import com.swordfish.lemuroid.app.flint.Backup
import com.swordfish.lemuroid.app.flint.FlintPrefs
import com.swordfish.lemuroid.app.flint.HearthLink
import com.swordfish.lemuroid.app.flint.Keys
import com.swordfish.lemuroid.app.flint.Meta
import com.swordfish.lemuroid.app.flint.Scrapers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** "Accounts and keys": the parts of a key, and that nothing of a stored one is ever lost. No real key stands here. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class KeysTest {
    private val app get() = org.robolectric.RuntimeEnvironment.getApplication()
    private val igdb = Scrapers.Igdb
    private val ss = Scrapers.ScreenScraper

    private fun part(title: String) = Keys.parts.first { it.title == title }

    /** Old values of every form: whole, with parts missing, with too few and with too many signs. */
    private val old =
        listOf(
            Scrapers.SteamGridDb to listOf("", "abc", "a:b|c"),
            Scrapers.TheGamesDb to listOf("", "abc"),
            igdb to listOf("", "id", "id:", ":secret", "id:secret", "id:se:cr:et", ":"),
            ss to listOf("", "dev", "dev|pw", "dev|pw|", "dev|pw||", "dev|pw|user|pass", "dev|pw|user|pa|ss|", "||user|pass", "|||"),
        )

    @Test fun eightAsInHearth() =
        assertEquals(
            listOf(
                "SteamGridDB key", "TheGamesDB key", "IGDB client id", "IGDB client secret", "ScreenScraper developer id", "ScreenScraper developer password",
                "ScreenScraper user name", "ScreenScraper password",
            ),
            Keys.parts.map { it.title },
        )

    /** Each part changed alone: it has the new value, every other one keeps its own, in its own place. */
    @Test fun onePartChangesAlone() =
        old.forEach { (s, values) ->
            values.forEach { was ->
                val mine = Keys.parts.filter { it.source === s }
                mine.forEach { p ->
                    val now = Keys.with(p, was, "new")
                    mine.forEach { q -> assertEquals("\"$was\", ${p.title} changed: ${q.title}", if (q === p) "new" else Keys.get(q, was), Keys.get(q, now)) }
                }
            }
        }

    @Test fun nothingIsCut() {
        assertEquals(listOf("id", "se:cr:et"), Keys.split(igdb, "id:se:cr:et"))
        assertEquals(listOf("dev", "pw", "user", "pa|ss|"), Keys.split(ss, "dev|pw|user|pa|ss|"))
        assertEquals(listOf("dev", "pw", "", ""), Keys.split(ss, "dev|pw"))
        assertEquals("a part that goes keeps its place", "dev|pw||pass", Keys.with(part("ScreenScraper user name"), "dev|pw|user|pass", ""))
        assertEquals("id:", Keys.with(part("IGDB client secret"), "id:secret", ""))
        assertEquals("all empty is no key", "", Keys.with(part("IGDB client id"), "id:", ""))
    }

    /** The sign between the parts only breaks one that has another behind it. */
    @Test fun aSignThatWouldBreakIt() {
        assertEquals(':', Keys.breaks(part("IGDB client id"), "a:b"))
        assertEquals(null, Keys.breaks(part("IGDB client secret"), "a:b"))
        assertEquals('|', Keys.breaks(part("ScreenScraper user name"), "a|b"))
        assertEquals(null, Keys.breaks(part("ScreenScraper password"), "a|b"))
        assertEquals(null, Keys.breaks(part("ScreenScraper user name"), "a:b"))
        assertEquals(null, Keys.breaks(part("SteamGridDB key"), "a:b|c"))
    }

    /** Only asked, and only ready, with what it needs. */
    @Test fun ready() {
        fun check(
            s: com.swordfish.lemuroid.app.flint.Scraper,
            v: String,
            want: Boolean,
        ) {
            FlintPrefs.setKey(app, s.name, v)
            assertEquals("${s.name} with \"$v\"", want, Meta.usable(app, s))
            assertEquals(want && s !== Scrapers.SteamGridDb, s in Meta.detailSources(app))
            FlintPrefs.setKey(app, s.name, "")
        }
        check(igdb, "id:", false)
        check(igdb, ":secret", false)
        check(igdb, "id", false)
        check(igdb, "id:secret", true)
        check(ss, "dev||user|pass", false)
        check(ss, "||user|pass", false)
        check(ss, "dev|pw||", true)
        check(Scrapers.SteamGridDb, "a", true)
        check(Scrapers.TheGamesDb, "", false)
    }

    /** With and without keys, both ways; and what comes from Hearth goes in as it is. */
    @Test fun backupAndHearth() {
        val all = mapOf("IGDB" to "id:se:cret", "ScreenScraper" to "dev|pw||pa|ss", "SteamGridDB" to "grid")

        fun set(m: Map<String, String>) = Scrapers.all.forEach { FlintPrefs.setKey(app, it.name, m[it.name].orEmpty()) }
        fun now() = Scrapers.all.associate { it.name to FlintPrefs.key(app, it.name) }.filterValues { it.isNotEmpty() }
        set(all)
        FlintPrefs.setBackupKeys(app, true)
        val with = Backup.write(app, emptyList())
        FlintPrefs.setBackupKeys(app, false)
        val without = Backup.write(app, emptyList())
        assertFalse("se:cret" in without.toString())
        set(mapOf("IGDB" to "mine:own"))
        Backup.readSettings(app, without)
        assertEquals("a backup without keys leaves them", mapOf("IGDB" to "mine:own"), now())
        Backup.readSettings(app, with)
        assertEquals(all, now())
        set(emptyMap())
        assertEquals(3, HearthLink.importInto(app, all))
        assertEquals(all, now())
        set(emptyMap())
        FlintPrefs.setBackupKeys(app, false)
    }

    /** A refused key is known by a mark of it: another one isn't refused, and the mark is not the key and goes into no backup. */
    @Test fun refused() {
        FlintPrefs.setKey(app, "SteamGridDB", "wrongkey")
        assertFalse(FlintPrefs.keyRefused(app))
        FlintPrefs.setKeyRefused(app, "wrongkey")
        assertTrue(FlintPrefs.keyRefused(app))
        assertFalse("wrongkey" in FlintPrefs.p(app).getString("cauldron_key_refused", "").orEmpty())
        assertFalse("cauldron_key_refused" in Backup.write(app, emptyList()).toString())
        FlintPrefs.setKey(app, "SteamGridDB", "another")
        assertFalse("a new key clears it", FlintPrefs.keyRefused(app))
        FlintPrefs.setKey(app, "SteamGridDB", "")
        FlintPrefs.setKeyRefused(app, null)
    }
}
