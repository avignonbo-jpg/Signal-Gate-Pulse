package com.signalgate.pulse.data.security

import java.io.ByteArrayInputStream
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SizeCappedInputStreamTest {

    @Test
    fun readingPastCap_throwsAndCountStaysBounded() {
        val stream = SizeCappedInputStream(ByteArrayInputStream(ByteArray(20)), maxBytes = 10)
        val buffer = ByteArray(8)

        val failure = assertThrows(IOException::class.java) {
            while (true) {
                if (stream.read(buffer) < 0) break
            }
        }

        assertEquals("Source body exceeded 10 byte limit", failure.message)
        assertEquals(16L, stream.count)
    }

    @Test
    fun exactCap_isAllowed() {
        val stream = SizeCappedInputStream(ByteArrayInputStream(ByteArray(10)), maxBytes = 10)
        val buffer = ByteArray(4)
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read < 0) break
            total += read
        }
        assertEquals(10, total)
        assertEquals(10L, stream.count)
    }
}
