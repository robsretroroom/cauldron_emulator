package app.hearth.cauldron

import com.swordfish.lemuroid.app.flint.Updates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.security.MessageDigest

/**
 * The updater as Hearth's, with Cauldron's clean-up: the downloaded update.apk is checked against the release's SHA-256
 * and kept only when it matches; at start it goes once it is installed or can't be read, and stays while it is newer.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class UpdatesTest {
    @get:Rule val tmp = TemporaryFolder()

    private val bytes = "a Cauldron APK".toByteArray()
    private val good = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    private val release = Updates.Release("0.3.0-rc3", "https://example.invalid/Cauldron.apk", "https://example.invalid/Cauldron.apk.sha256", "https://example.invalid/page", true)

    /** update.apk in a folder of its own, made once per test, as Cauldron's cache folder for it. */
    private fun apk() = File(File(tmp.root, "update").apply { mkdirs() }, Updates.APK_NAME)

    /** Writes the APK as the network would and returns the checksum of what it wrote. */
    private fun writes(content: ByteArray = bytes): (String, File, ((Long, Long) -> Unit)?) -> String =
        { _, f, p ->
            f.parentFile?.mkdirs()
            f.writeBytes(content)
            p?.invoke(content.size.toLong(), content.size.toLong())
            MessageDigest.getInstance("SHA-256").digest(content).joinToString("") { "%02x".format(it) }
        }

    @Test fun updateInstalled_fileGone() {
        val f = apk().apply { writeBytes(bytes) }
        // the same version as the running one: it was installed
        assertTrue(Updates.cleanUp(f, running = 9) { 9 })
        assertFalse(f.exists())
        // an older one is of no use either
        val g = apk().apply { writeBytes(bytes) }
        assertTrue(Updates.cleanUp(g, running = 9) { 8 })
        assertFalse(g.exists())
    }

    @Test fun updateCancelled_fileStays() {
        val f = apk().apply { writeBytes(bytes) }
        // newer than the running one: the installer was cancelled, the update is still to come
        assertFalse(Updates.cleanUp(f, running = 9) { 10 })
        assertTrue(f.exists())
    }

    @Test fun brokenFile_gone() {
        val f = apk().apply { writeBytes(byteArrayOf(1, 2, 3)) }
        assertTrue(Updates.cleanUp(f, running = 9) { null })
        assertFalse(f.exists())
        val g = apk().apply { writeBytes(byteArrayOf(1, 2, 3)) }
        assertTrue(Updates.cleanUp(g, running = 9) { throw IllegalStateException("can't read it") })
        assertFalse(g.exists())
    }

    @Test fun rc1sOldDownload_gone_onlyThatFile() {
        val f = apk().apply { writeBytes(bytes) }
        val old = File(f.parentFile, Updates.OLD_APK_NAME).apply { writeBytes(bytes) }
        val other = File(f.parentFile, "something-else.apk").apply { writeBytes(bytes) }
        assertTrue(Updates.cleanUpOld(f.parentFile))
        assertFalse(old.exists())
        assertTrue(f.exists())
        assertTrue(other.exists())
        assertFalse(Updates.cleanUpOld(f.parentFile))
    }

    @Test fun noFile_nothingHappens() {
        assertFalse(Updates.cleanUp(apk(), running = 9) { 1 })
    }

    @Test fun rightChecksum_kept() {
        val f = apk()
        var seen = 0L
        val got = Updates.download(release, f, { done, _ -> seen = done }, text = { "$good  Cauldron-0.3.0-rc3.apk" }, fetch = writes())
        assertEquals(f, got)
        assertTrue(f.exists())
        assertEquals(bytes.size.toLong(), seen)
    }

    @Test fun wrongChecksum_goneNotInstalled() {
        val f = apk()
        try {
            Updates.download(release, f, text = { "0".repeat(64) }, fetch = writes())
            fail("a file with another checksum must not be handed to the installer")
        } catch (e: Updates.NotChecked) {
            assertTrue(e.message!!.contains("deleted"))
        }
        assertFalse(f.exists())
    }

    @Test fun noChecksumFile_nothingDownloaded() {
        val f = apk()
        var fetched = false
        try {
            Updates.download(Updates.Release("0.3.0-rc3", "https://example.invalid/a.apk", null, "p", true), f, text = { good }, fetch = { _, _, _ -> fetched = true; good })
            fail("without a checksum file nothing may be installed")
        } catch (e: Updates.NotChecked) {
        }
        assertFalse(fetched)
        assertFalse(f.exists())
    }

    @Test fun brokenChecksumFile_nothingKept() {
        val f = apk()
        try {
            Updates.download(release, f, text = { "<html>not found</html>" }, fetch = writes())
            fail("a broken checksum file can't check anything")
        } catch (e: Updates.NotChecked) {
        }
        assertFalse(f.exists())
    }

    @Test fun noInternet_unfinishedFileGone() {
        val f = apk()
        try {
            Updates.download(release, f, text = { good }, fetch = { _, file, _ ->
                file.parentFile?.mkdirs()
                file.writeBytes(byteArrayOf(1, 2))
                throw java.net.UnknownHostException("github.com")
            })
            fail("a failed download must say so")
        } catch (e: Updates.DownloadFailed) {
            assertTrue(e.message!!.contains("no internet"))
        }
        assertFalse(f.exists())
        // no internet already for the checksum file
        try {
            Updates.download(release, f, text = { throw java.net.UnknownHostException("github.com") }, fetch = writes())
            fail("a failed download must say so")
        } catch (e: Updates.DownloadFailed) {
        }
        assertFalse(f.exists())
    }

    @Test fun anOldFileIsReplaced_neverTwo() {
        val f = apk().apply { writeBytes("an older download".toByteArray()) }
        Updates.download(release, f, text = { good }, fetch = writes())
        assertEquals(listOf(Updates.APK_NAME), f.parentFile!!.list()!!.toList())
        assertTrue(f.readBytes().contentEquals(bytes))
    }

    @Test fun newerStaysAsBefore() {
        assertTrue(Updates.isNewer("0.3.0-rc2", "0.3.0-rc1"))
        assertTrue(Updates.isNewer("0.3.0", "0.3.0-rc2"))
        assertFalse(Updates.isNewer("0.3.0-rc1", "0.3.0-rc1"))
    }
}
