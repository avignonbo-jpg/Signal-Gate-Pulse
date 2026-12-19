package com.signalgate.pulse.logic

import com.signalgate.pulse.data.security.SnapshotSanityValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Candidate snapshot boundary coverage for the active federal source formats.
 *
 * Replaces the old DataSyncEngine XLSX limit tests after XLSX import was removed
 * and the fixed FTC/FCC ingestion path became the only remote source path.
 */
class SourceSnapshotLimitTest {

    private val now = 1_800_000_000_000L

    @Test
    fun snapshotRecordLimitExceeded_isRejected() {
        val validator = SnapshotSanityValidator(SnapshotSanityValidator.Limits(maxRecords = 2))

        val result = validator.validate(candidate(recordCount = 3, acceptedRecordCount = 3))

        assertRejected(result, "Snapshot record count outside allowed range")
    }

    @Test
    fun snapshotFieldLengthLimitExceeded_isRejected() {
        val validator = SnapshotSanityValidator(SnapshotSanityValidator.Limits(maxFieldLength = 6))

        val result = validator.validate(candidate(maxObservedFieldLength = 7))

        assertRejected(result, "Snapshot field length exceeds limit")
    }

    @Test
    fun snapshotByteLimitExceeded_isRejected() {
        val validator = SnapshotSanityValidator(SnapshotSanityValidator.Limits(maxBytes = 8))

        val result = validator.validate(candidate(byteCount = 9))

        assertRejected(result, "Snapshot byte limit exceeded or body empty")
    }

    @Test
    fun malformedRatioLimitExceeded_isRejected() {
        val validator = SnapshotSanityValidator(SnapshotSanityValidator.Limits(maximumMalformedRatio = 0.05))

        val result = validator.validate(
            candidate(recordCount = 10, acceptedRecordCount = 10, malformedRecordCount = 1)
        )

        assertRejected(result, "Malformed-record ratio exceeds limit")
    }

    @Test
    fun catastrophicCountDrop_isRejected() {
        val validator = SnapshotSanityValidator(SnapshotSanityValidator.Limits(minimumAcceptedCountRatio = 0.50))

        val result = validator.validate(
            candidate(
                recordCount = 49,
                acceptedRecordCount = 49,
                previousAcceptedRecordCount = 100
            )
        )

        assertRejected(result, "Catastrophic snapshot count change")
    }

    @Test
    fun xlsxContentType_isRejected() {
        val validator = SnapshotSanityValidator()

        val result = validator.validate(
            candidate(
                contentType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            )
        )

        assertRejected(result, "Unsupported or missing content type")
    }

    private fun candidate(
        byteCount: Long = 100,
        recordCount: Int = 10,
        acceptedRecordCount: Int = 10,
        duplicateRecordCount: Int = 0,
        maxObservedFieldLength: Int = 10,
        malformedRecordCount: Int = 0,
        contentType: String? = "text/csv",
        previousAcceptedRecordCount: Int? = null,
        now: Long = this.now
    ) = SnapshotSanityValidator.Candidate(
        contentType = contentType,
        charset = "UTF-8",
        byteCount = byteCount,
        recordCount = recordCount,
        acceptedRecordCount = acceptedRecordCount,
        duplicateRecordCount = duplicateRecordCount,
        maxObservedFieldLength = maxObservedFieldLength,
        malformedRecordCount = malformedRecordCount,
        fetchedAt = now,
        previousAcceptedRecordCount = previousAcceptedRecordCount,
        expectedContentTypes = setOf("text/csv", "application/json"),
        now = now
    )

    private fun assertRejected(result: SnapshotSanityValidator.Result, reason: String) {
        assertTrue("candidate must be rejected", result is SnapshotSanityValidator.Result.Rejected)
        assertEquals(reason, (result as SnapshotSanityValidator.Result.Rejected).reason)
    }
}
