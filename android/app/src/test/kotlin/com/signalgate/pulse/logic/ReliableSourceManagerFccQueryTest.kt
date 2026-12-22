package com.signalgate.pulse.logic

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReliableSourceManagerFccQueryTest {

    @Test
    fun fccQueryUrl_usesGrouped730DayWindowAndBounds() {
        // 2026-12-22T12:34:56Z; the 730-day cutoff is 2024-12-22T00:00:00Z.
        val nowMs = 1_797_942_896_000L
        val url = ReliableSourceManager.fccQueryUrl(nowMs).toHttpUrl()

        assertEquals("https", url.scheme)
        assertEquals("opendata.fcc.gov", url.host)
        assertEquals("/resource/vakf-fz8e.csv", url.encodedPath)
        assertEquals("caller_id_number", url.queryParameter("\$select"))
        assertEquals("caller_id_number", url.queryParameter("\$group"))
        assertEquals("count(*) >= 3", url.queryParameter("\$having"))
        assertEquals("50000", url.queryParameter("\$limit"))
        assertEquals(
            "caller_id_number != 'None' AND caller_id_number != '' " +
                "AND issue_date >= '2024-12-22T00:00:00'",
            url.queryParameter("\$where")
        )
        assertEquals(
            setOf("\$select", "\$where", "\$group", "\$having", "\$limit"),
            url.queryParameterNames
        )
        assertNull(url.queryParameter("accessType"))
    }
}
