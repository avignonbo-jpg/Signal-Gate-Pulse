package com.signalgate.pulse.data.security

import java.util.Base64
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.time.Instant
import java.time.temporal.ChronoUnit
import org.json.JSONObject

/**
 * Verifies a detached ECDSA P-256 signature over externally sourced security
 * data, per Architecture Contract §3.3. HTTPS is transport security only;
 * this establishes artifact authenticity for the first-party FTC mirror.
 *
 * The signed message is domain-separated and binds the algorithm, the
 * `signedAt` timestamp and the payload bytes:
 * `signalgate-pulse-manifest-v1\n<algorithm>\n<signedAt>\n` followed by the
 * payload. This stops an attacker from replaying an older validly signed
 * payload with an edited `signedAt` to pass the freshness window. Producers
 * of the FTC mirror manifest must sign the same construction.
 *
 * FCC remains deliberately HTTPS-transport-only because it is third-party
 * infrastructure outside the project's signing pipeline.
 */
object ArtifactAuthenticityVerifier {
    private const val ALGORITHM = "SHA256withECDSA"
    private const val SIGNATURE_DOMAIN = "signalgate-pulse-manifest-v1"
    private const val MAX_MANIFEST_AGE_DAYS = 7L
    private const val MAX_FUTURE_SKEW_SECONDS = 300L
    private val HASH_PATTERN = Regex("[0-9a-f]{64}")

    data class Manifest(
        val algorithm: String,
        val sha256Hex: String,
        val signatureB64: String,
        val signedAt: String
    )

    sealed interface Result {
        data object Verified : Result
        data class Failed(val reason: String) : Result
    }

    fun parseManifest(manifestText: String): ResultOrManifest {
        return try {
            val json = JSONObject(manifestText)
            ResultOrManifest.ManifestValue(
                Manifest(
                    algorithm = json.getString("algorithm"),
                    sha256Hex = json.getString("sha256Hex").lowercase(),
                    signatureB64 = json.getString("signatureB64"),
                    signedAt = json.getString("signedAt")
                )
            )
        } catch (_: Exception) {
            ResultOrManifest.Failure("Malformed authenticity manifest")
        }
    }

    fun verify(
        payloadBytes: ByteArray,
        manifest: Manifest,
        now: Instant = Instant.now(),
        minimumSignedAt: Instant? = null
    ): Result = verifyInternal(
        payloadBytes = payloadBytes,
        manifest = manifest,
        now = now,
        publicKeyDerBase64 = SourceAuthenticityTrustAnchor.FTC_DNC_PUBLIC_KEY_DER_BASE64,
        minimumSignedAt = minimumSignedAt
    )

    internal fun verifyForTest(
        payloadBytes: ByteArray,
        manifest: Manifest,
        publicKeyDerBase64: String,
        now: Instant = Instant.now(),
        minimumSignedAt: Instant? = null
    ): Result = verifyInternal(payloadBytes, manifest, now, publicKeyDerBase64, minimumSignedAt)

    private fun verifyInternal(
        payloadBytes: ByteArray,
        manifest: Manifest,
        now: Instant,
        publicKeyDerBase64: String,
        minimumSignedAt: Instant? = null
    ): Result {
        if (manifest.algorithm != ALGORITHM) {
            return Result.Failed("Unsupported signature algorithm: ${manifest.algorithm}")
        }
        if (!manifest.sha256Hex.matches(HASH_PATTERN)) {
            return Result.Failed("Malformed payload hash")
        }

        val signedAt = try {
            Instant.parse(manifest.signedAt)
        } catch (_: Exception) {
            return Result.Failed("Malformed signedAt timestamp")
        }
        if (signedAt.isAfter(now.plusSeconds(MAX_FUTURE_SKEW_SECONDS))) {
            return Result.Failed("Manifest is dated in the future")
        }
        if (signedAt.isBefore(now.minus(MAX_MANIFEST_AGE_DAYS, ChronoUnit.DAYS))) {
            return Result.Failed("Manifest is stale")
        }
        if (minimumSignedAt != null && !signedAt.isAfter(minimumSignedAt)) {
            return Result.Failed("Manifest replay detected")
        }

        val actualHash = MessageDigest.getInstance("SHA-256")
            .digest(payloadBytes)
            .joinToString("") { byte -> "%02x".format(byte) }
        if (actualHash != manifest.sha256Hex) {
            return Result.Failed("Payload hash mismatch")
        }

        return try {
            val publicKeyBytes = Base64.getDecoder().decode(publicKeyDerBase64)
            val publicKey = KeyFactory.getInstance("EC")
                .generatePublic(X509EncodedKeySpec(publicKeyBytes))
            val signatureBytes = Base64.getDecoder().decode(manifest.signatureB64)
            if (signatureBytes.isEmpty()) {
                return Result.Failed("Missing detached signature")
            }
            val verifier = Signature.getInstance(ALGORITHM)
            verifier.initVerify(publicKey)
            verifier.update(signatureInput(payloadBytes, manifest.algorithm, manifest.signedAt))
            if (verifier.verify(signatureBytes)) {
                Result.Verified
            } else {
                Result.Failed("Signature verification failed")
            }
        } catch (_: Exception) {
            Result.Failed("Detached signature verification failed")
        }
    }

    private fun signatureInput(payloadBytes: ByteArray, algorithm: String, signedAt: String): ByteArray {
        val prefix = "$SIGNATURE_DOMAIN\n$algorithm\n$signedAt\n".toByteArray(Charsets.UTF_8)
        return prefix + payloadBytes
    }

    sealed interface ResultOrManifest {
        data class ManifestValue(val manifest: Manifest) : ResultOrManifest
        data class Failure(val reason: String) : ResultOrManifest
    }
}
