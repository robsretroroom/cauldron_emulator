package com.swordfish.lemuroid.common.kotlin

import java.io.FilterInputStream
import java.io.InputStream

/**
 * A download that tells how far it is: [onProgress] gets 0 to 1 at every new whole percent. When the server gave no size
 * ([total] 0 or less), it is never called.
 */
class ProgressInputStream(
    stream: InputStream,
    private val total: Long,
    private val onProgress: (Float) -> Unit,
) : FilterInputStream(stream) {
    private var done = 0L
    private var told = -1

    override fun read(): Int = super.read().also { if (it >= 0) count(1) }

    override fun read(
        b: ByteArray,
        off: Int,
        len: Int,
    ): Int = super.read(b, off, len).also { if (it > 0) count(it.toLong()) }

    override fun skip(n: Long): Long = super.skip(n).also { count(it) }

    private fun count(n: Long) {
        if (total <= 0) return
        done += n
        val percent = (done * 100 / total).toInt().coerceIn(0, 100)
        if (percent != told) {
            told = percent
            onProgress(percent / 100f)
        }
    }
}
