package com.signalgate.pulse.logic

import com.signalgate.pulse.data.security.ArtifactAuthenticityVerifier
import com.signalgate.pulse.data.security.SecureCsvParser
import com.signalgate.pulse.data.security.SnapshotSanityValidator
import com.signalgate.pulse.database.entities.SourceEntity
import com.signalgate.pulse.database.entities.UnifiedEntryEntity
import com.signalgate.pulse.database.repositories.DataSourceRepository
import com.signalgate.pulse.database.repositories.SyncHistoryRepository
import com.signalgate.pulse.ui.screens.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ReliableSourceManagerFeedConfidenceTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun signedFtcSnapshot_getsConfidence85AndRecordsSignedAt() = runTest(mainDispatcherRule.dispatcher) {
        val payload = """{"generated_at":"2026-12-20T00:00:00Z","phone_numbers":["+15551234567","+15557654321"]}"""
        val manifest = """{"algorithm":"SHA256withECDSA","sha256Hex":"${"0".repeat(64)}","signatureB64":"c2ln","signedAt":"2026-12-20T00:00:00Z"}"""
        val fixture = newFixture(
            signed = true,
            client = OkHttpClient.Builder().addInterceptor { chain ->
                val request = chain.request()
                val body = if (request.url.encodedPath.endsWith(".manifest.json")) manifest else payload
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            }.build()
        )
        whenever(fixture.dataSourceRepository.getSourceById(FTC_SOURCE.id)).thenReturn(FTC_SOURCE)
        whenever(fixture.dataSourceRepository.getEntryCountBySourceId(FTC_SOURCE.id)).thenReturn(0)
        whenever(fixture.securityRuleRepository.getLastAcceptedSignedAt(FTC_SOURCE.id)).thenReturn(null)
        whenever(fixture.securityRuleRepository.replaceSourceSnapshot(any(), any(), any(), any()))
            .thenReturn(SnapshotActivationResult.Accepted)
        whenever(fixture.snapshotSanityValidator.validate(any()))
            .thenReturn(SnapshotSanityValidator.Result.Accepted)

        val result = fixture.manager.syncSource(FTC_SOURCE.id)

        assertTrue("sync failed: ${result.errorMessage}", result.success)
        val entriesCaptor = argumentCaptor<List<UnifiedEntryEntity>>()
        verify(fixture.securityRuleRepository).replaceSourceSnapshot(
            eq(FTC_SOURCE.id),
            entriesCaptor.capture(),
            any(),
            any()
        )
        assertEquals(2, entriesCaptor.firstValue.size)
        entriesCaptor.firstValue.forEach { entry ->
            assertEquals("Signed FTC rules must stay at confidence 85", 85, entry.confidence)
        }
        verify(fixture.securityRuleRepository)
            .recordAcceptedSignedAt(FTC_SOURCE.id, "2026-12-20T00:00:00Z")
    }

    @Test
    fun unsignedFccSnapshot_getsConfidence50AndDoesNotRecordSignedAt() = runTest(mainDispatcherRule.dispatcher) {
        val csv = "caller_id_number\n+15551234567\n+15557654321\n"
        val fixture = newFixture(
            signed = false,
            client = OkHttpClient.Builder().addInterceptor { chain ->
                val request = chain.request()
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .header("Content-Type", "text/csv; charset=UTF-8")
                    .body(csv.toResponseBody("text/csv".toMediaType()))
                    .build()
            }.build()
        )
        whenever(fixture.dataSourceRepository.getSourceById(FCC_SOURCE.id)).thenReturn(FCC_SOURCE)
        whenever(fixture.dataSourceRepository.getEntryCountBySourceId(FCC_SOURCE.id)).thenReturn(0)
        whenever(fixture.securityRuleRepository.getLastAcceptedSignedAt(FCC_SOURCE.id)).thenReturn(null)
        whenever(fixture.securityRuleRepository.replaceSourceSnapshot(any(), any(), any(), any()))
            .thenReturn(SnapshotActivationResult.Accepted)
        whenever(fixture.snapshotSanityValidator.validate(any()))
            .thenReturn(SnapshotSanityValidator.Result.Accepted)

        val result = fixture.manager.syncSource(FCC_SOURCE.id)

        assertTrue("sync failed: ${result.errorMessage}", result.success)
        val entriesCaptor = argumentCaptor<List<UnifiedEntryEntity>>()
        verify(fixture.securityRuleRepository).replaceSourceSnapshot(
            eq(FCC_SOURCE.id),
            entriesCaptor.capture(),
            any(),
            any()
        )
        assertEquals(2, entriesCaptor.firstValue.size)
        entriesCaptor.firstValue.forEach { entry ->
            assertEquals("Unsigned feed rules must use confidence 50", 50, entry.confidence)
        }
        verify(fixture.securityRuleRepository, never()).recordAcceptedSignedAt(any(), any())
        assertEquals(85, ReliableSourceManager.ruleConfidenceFor(true))
        assertEquals(50, ReliableSourceManager.ruleConfidenceFor(false))
    }

    private suspend fun newFixture(signed: Boolean, client: OkHttpClient): Fixture {
        val dataSourceRepository = mock<DataSourceRepository>()
        val securityRuleRepository = mock<SecurityRuleRepository>()
        val syncHistoryRepository = mock<SyncHistoryRepository>()
        val snapshotSanityValidator = mock<SnapshotSanityValidator>()
        whenever(securityRuleRepository.beginSourceSync(any())).thenReturn(1L)
        val manager = ReliableSourceManager(
            dataSourceRepository = dataSourceRepository,
            securityRuleRepository = securityRuleRepository,
            syncHistoryRepository = syncHistoryRepository,
            secureCsvParser = SecureCsvParser(),
            snapshotSanityValidator = snapshotSanityValidator,
            httpClient = client,
            verifySignedManifest = { _, _, _ ->
                if (signed) ArtifactAuthenticityVerifier.Result.Verified
                else ArtifactAuthenticityVerifier.Result.Failed("test verifier: unsigned")
            }
        )
        return Fixture(
            manager,
            dataSourceRepository,
            securityRuleRepository,
            snapshotSanityValidator
        )
    }

    private data class Fixture(
        val manager: ReliableSourceManager,
        val dataSourceRepository: DataSourceRepository,
        val securityRuleRepository: SecurityRuleRepository,
        val snapshotSanityValidator: SnapshotSanityValidator
    )

    private companion object {
        val FTC_SOURCE = SourceEntity(
            id = 11,
            name = "FTC Do Not Call Registry",
            type = "FTC",
            pathOrUrl = "test-ftc",
            priority = 90
        )
        val FCC_SOURCE = SourceEntity(
            id = 12,
            name = "FCC Consumer Complaints",
            type = "FCC",
            pathOrUrl = "test-fcc",
            priority = 85
        )
    }
}
