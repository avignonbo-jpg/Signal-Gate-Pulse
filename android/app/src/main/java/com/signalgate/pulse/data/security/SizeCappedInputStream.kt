package com.signalgate.pulse.data.security

import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream

/**
 * Counts bytes read from a source stream and fails hard once [maxBytes] is
 * exceeded. Used on network bodies so a large or endless response cannot be
 * buffered or parsed past the snapshot limit.
 */
class SizeCappedInputStream(
    delegate: InputStream,
    private val maxBytes: Long
) : FilterInputStream(delegate) {

    var count: Long = 0L
        private set

    override fun read(): Int {
        val value = super.read()
        if (value >= 0) add(1)
        return value
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        val read = super.read(buffer, offset, length)
        if (read > 0) add(read.toLong())
        return read
    }

    private fun add(bytes: Long) {
        count += bytes
        if (count > maxBytes) throw IOException("Source body exceeded $maxBytes byte limit")
    }
}
