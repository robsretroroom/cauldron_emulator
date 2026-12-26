package app.hearth.cauldron

import com.swordfish.lemuroid.common.kotlin.ProgressInputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** The percentage of a core that downloads. */
class ProgressTest {
    private val core = ByteArray(300_000) { (it * 31 % 251).toByte() }

    @Test fun countsInWholePercents() {
        val told = mutableListOf<Float>()
        val got = ProgressInputStream(ByteArrayInputStream(core), core.size.toLong()) { told += it }.use { it.readBytes() }
        assertArrayEquals(core, got)
        assertEquals(1f, told.last(), 0f)
        assertEquals(told.distinct().sorted(), told)
    }

    @Test fun silentWithoutASize() {
        val told = mutableListOf<Float>()
        val got = ProgressInputStream(ByteArrayInputStream(core), -1) { told += it }.use { it.readBytes() }
        assertArrayEquals(core, got)
        assertTrue(told.isEmpty())
    }

    /** As a core from the buildbot: a zip, counted by what comes over the net, the file inside whole. */
    @Test fun insideAZip() {
        val zip = ByteArrayOutputStream().also { o -> ZipOutputStream(o).use { it.putNextEntry(ZipEntry("core.so")); it.write(core); it.closeEntry() } }.toByteArray()
        val told = mutableListOf<Float>()
        val got =
            ZipInputStream(ProgressInputStream(ByteArrayInputStream(zip), zip.size.toLong()) { told += it }).use {
                it.nextEntry
                it.readBytes()
            }
        assertArrayEquals(core, got)
        assertTrue(told.isNotEmpty() && told.all { it in 0f..1f })
        assertEquals(told.distinct().sorted(), told)
    }
}
