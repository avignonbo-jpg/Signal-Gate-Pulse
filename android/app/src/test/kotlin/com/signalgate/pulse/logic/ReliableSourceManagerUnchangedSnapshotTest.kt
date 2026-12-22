package com.signalgate.pulse.logic

import com.signalgate.pulse.data.security.ArtifactAuthenticityVerifier
import com.signalgate.pulse.data.security.SecureCsvParser
import com.signalgate.pulse.data.security.SnapshotSanityValidator
import com.signalgate.pulse.database.entities.SourceEntity
import com.signalgate.pulse.database.entities.SyncHistoryEntry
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import java.security.MessageDigest

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ReliableSourceManagerUnchangedSnapshotTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun unchangedSignedFtcSnapshot_isSuccessfulNoOpWithoutFallback() = runTest(mainDispatcherRule.dispatcher) {
        val payload =
            """{"generated_at":"2026-12-20T00:00:00Z","phone_numbers":["+15551234567","+15557654321"]}"""
        val signedAt = "2026-12-20T00:00:00Z"
        val payloadHash = MessageDigest.getInstance("SHA-256")
            .digest(payload.toByteArray())
            .joinToString("") { byte -> "%02x".format(byte) }
        val manifest =
            """{"algorithm":"SHA256withECDSA","sha256Hex":"$payloadHash","signatureB64":"c2ln","signedAt":"$signedAt"}"""

        val requests = mutableListOf<Request>()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            requests += request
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

        val storedSource = SourceEntity(
            id = 11,
            name = "FTC Do Not Call Registry",
            type = "FTC",
            pathOrUrl = "test-ftc",
            priority = 90,
            lastAcceptedSnapshot = 1_000L,
            entriesCount = 2,
            acceptedRecordCount = 2,
            snapshotHash = payloadHash
        )
        val dataSourceRepository = mock<DataSourceRepository>()
        val securityRuleRepository = mock<SecurityRuleRepository>()
        val syncHistoryRepository = mock<SyncHistoryRepository>()
        val snapshotSanityValidator = mock<SnapshotSanityValidator>()
        whenever(dataSourceRepository.getSourceById(storedSource.id)).thenReturn(storedSource)
        whenever(securityRuleRepository.beginSourceSync(storedSource.id)).thenReturn(7L)
        whenever(securityRuleRepository.getLastAcceptedSignedAt(storedSource.id)).thenReturn(signedAt)

        val manager = ReliableSourceManager(
            dataSourceRepository = dataSourceRepository,
            securityRuleRepository = securityRuleRepository,
            syncHistoryRepository = syncHistoryRepository,
            secureCsvParser = SecureCsvParser(),
            snapshotSanityValidator = snapshotSanityValidator,
            httpClient = client,
            verifySignedManifest = { _, _, minimumSignedAt ->
                if (minimumSignedAt == null) {
                    ArtifactAuthenticityVerifier.Result.Verified
                } else {
                    ArtifactAuthenticityVerifier.Result.Failed("Manifest replay detected")
                }
            }
        )

        val result = manager.syncSource(storedSource.id)

        assertTrue("sync failed: ${result.errorMessage}", result.success)
        assertEquals(0, result.entriesAdded)
        assertEquals(
            listOf(
                "https://raw.githubusercontent.com/avignonbo-jpg/signalgate-dnc-mirror/dnc-mirror-pulse/dnc-numbers.json",
                "https://raw.githubusercontent.com/avignonbo-jpg/signalgate-dnc-mirror/dnc-mirror-pulse/dnc-numbers.json.manifest.json"
            ),
            requests.map { it.url.toString() }
        )
        assertTrue(
            ReliableSourceManager.SOURCES
                .single { it.sourceType == "FTC" }
                .fallbackUrls
                .isEmpty()
        )
        verify(securityRuleRepository).recordSourceUnchanged(storedSource.id)
        verify(securityRuleRepository, never()).replaceSourceSnapshot(any(), any(), any(), any())
        verify(securityRuleRepository, never()).recordAcceptedSignedAt(any(), any())
        verifyNoInteractions(snapshotSanityValidator)
        val historyCaptor = argumentCaptor<SyncHistoryEntry>()
        verify(syncHistoryRepository).insertSyncHistory(historyCaptor.capture())
        assertEquals("SUCCESS", historyCaptor.firstValue.status)
        assertEquals(0, historyCaptor.firstValue.entriesAdded)
        assertEquals(0, historyCaptor.firstValue.entriesRemoved)
        assertEquals(null, historyCaptor.firstValue.errorMessage)
    }
}
