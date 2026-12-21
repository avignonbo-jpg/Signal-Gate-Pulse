package com.signalgate.pulse.logic

import android.os.SystemClock
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Bounded, in-memory behavioral/velocity layer for the screening hot path.
 *
 * Detects two patterns among calls that reach the gray-zone decision:
 *  - burst: [BURST_THRESHOLD] calls from the same canonical number within
 *    [BURST_WINDOW_MS]
 *  - neighbor sweep: [SWEEP_THRESHOLD] distinct numbers sharing a prefix within
 *    [SWEEP_WINDOW_MS]
 *
 * Counters are keyed by a per-process HMAC-SHA-256 digest of the number or
 * prefix, so raw caller numbers are never retained in memory. Windows use
 * [SystemClock.elapsedRealtime], which is monotonic across wall-clock changes.
 *
 * A crossed threshold is advisory: the engine maps it to a SCREEN review card,
 * never a hard block. A missing, restarted, or rewound clock state clears the
 * cache and skips the layer; it never causes a block.
 */
class CallVelocityTracker(
    private val nowMs: () -> Long = { monotonicNowMs() },
    private val maxEntries: Int = MAX_ENTRIES,
    private val burstWindowMs: Long = BURST_WINDOW_MS,
    private val burstThreshold: Int = BURST_THRESHOLD,
    private val sweepWindowMs: Long = SWEEP_WINDOW_MS,
    private val sweepThreshold: Int = SWEEP_THRESHOLD
) {
    companion object {
        const val MAX_ENTRIES = 10_000
        const val BURST_WINDOW_MS = 60_000L
        const val BURST_THRESHOLD = 3
        const val SWEEP_WINDOW_MS = 10 * 60_000L
        const val SWEEP_THRESHOLD = 5
        const val PREFIX_CALL_THRESHOLD = 5
        const val VELOCITY_CONFIDENCE = 60
        private const val SWEEP_PREFIX_DIGITS = 7
        private const val MAX_SWEEP_NUMBERS_PER_PREFIX = 32
        private const val MAX_PREFIX_CALLS = 64
        private const val HEX = "0123456789abcdef"

        private fun monotonicNowMs(): Long = try {
            SystemClock.elapsedRealtime()
        } catch (e: RuntimeException) {
            // Local JVM tests use the unmocked Android stub; keep the layer
            // deterministic and monotonic without failing the screening path.
            System.nanoTime() / 1_000_000
        }
    }

    data class Result(
        val triggered: Boolean,
        val reason: String? = null,
        val confidence: Int = 0
    )

    private class BurstWindow(val timestamps: ArrayDeque<Long> = ArrayDeque())
    private class SweepWindow(
        val lastSeenByNumber: LinkedHashMap<String, Long> = LinkedHashMap(),
        val recentCalls: ArrayDeque<Long> = ArrayDeque()
    )

    private val lock = Any()
    private val randomKey = ByteArray(32).also { SecureRandom().nextBytes(it) }
    private val mac = Mac.getInstance("HmacSHA256").apply {
        init(SecretKeySpec(randomKey, "HmacSHA256"))
    }

    private val lru = object : LinkedHashMap<String, Any>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Any>?): Boolean =
            size > maxEntries.coerceAtLeast(1)
    }
    private var lastNow: Long? = null

    fun record(canonicalNumber: String): Result {
        if (!canonicalNumber.startsWith("+") || canonicalNumber.length < 2) {
            return Result(false)
        }
        synchronized(lock) {
            val now = nowMs()
            val previous = lastNow
            if (previous != null && now < previous) {
                lru.clear()
                lastNow = now
                return Result(false)
            }
            lastNow = now

            val numberHash = keyedHash(canonicalNumber)
            val burst = (lru["n:$numberHash"] as? BurstWindow)
                ?: BurstWindow().also { lru["n:$numberHash"] = it }
            pruneBurst(burst, now)
            burst.timestamps.addLast(now)
            val burstTriggered = burst.timestamps.size >= burstThreshold

            var distinctTriggered = false
            var rotatingBurstTriggered = false
            val digits = canonicalNumber.substring(1)
            if (digits.length >= SWEEP_PREFIX_DIGITS) {
                val prefix = "+" + digits.take(SWEEP_PREFIX_DIGITS)
                val prefixHash = keyedHash(prefix)
                val sweep = (lru["p:$prefixHash"] as? SweepWindow)
                    ?: SweepWindow().also { lru["p:$prefixHash"] = it }
                pruneSweep(sweep, now)
                sweep.lastSeenByNumber.remove(numberHash)
                sweep.lastSeenByNumber[numberHash] = now
                while (sweep.lastSeenByNumber.size > MAX_SWEEP_NUMBERS_PER_PREFIX) {
                    val first = sweep.lastSeenByNumber.keys.first()
                    sweep.lastSeenByNumber.remove(first)
                }
                sweep.recentCalls.addLast(now)
                while (sweep.recentCalls.size > MAX_PREFIX_CALLS) {
                    sweep.recentCalls.removeFirst()
                }
                distinctTriggered = sweep.lastSeenByNumber.size >= sweepThreshold
                // A spoofed burst can rotate across two or three numbers on the
                // same prefix, keeping each number below the burst threshold.
                // Count total prefix calls too, but only when at least two
                // distinct numbers are involved so one slow redialer is not hit.
                rotatingBurstTriggered = !distinctTriggered &&
                    sweep.lastSeenByNumber.size >= 2 &&
                    sweep.recentCalls.size >= PREFIX_CALL_THRESHOLD
            }

            val windowMinutes = sweepWindowMs / 60_000
            return when {
                distinctTriggered -> Result(
                    triggered = true,
                    reason = "Velocity: $sweepThreshold distinct nearby numbers in $windowMinutes min",
                    confidence = VELOCITY_CONFIDENCE
                )
                rotatingBurstTriggered -> Result(
                    triggered = true,
                    reason = "Velocity: $PREFIX_CALL_THRESHOLD calls from nearby numbers in $windowMinutes min",
                    confidence = VELOCITY_CONFIDENCE
                )
                burstTriggered -> Result(
                    triggered = true,
                    reason = "Velocity: $burstThreshold calls from same number in ${burstWindowMs / 1_000}s",
                    confidence = VELOCITY_CONFIDENCE
                )
                else -> Result(false)
            }
        }
    }

    internal fun trackedEntries(): Int = synchronized(lock) { lru.size }

    internal fun clear() = synchronized(lock) {
        lru.clear()
        lastNow = null
    }

    private fun pruneBurst(window: BurstWindow, now: Long) {
        val cutoff = now - burstWindowMs
        while (window.timestamps.isNotEmpty() && window.timestamps.first() <= cutoff) {
            window.timestamps.removeFirst()
        }
    }

    private fun pruneSweep(window: SweepWindow, now: Long) {
        val cutoff = now - sweepWindowMs
        val iterator = window.lastSeenByNumber.entries.iterator()
        while (iterator.hasNext()) {
            if (iterator.next().value <= cutoff) iterator.remove()
        }
        while (window.recentCalls.isNotEmpty() && window.recentCalls.first() <= cutoff) {
            window.recentCalls.removeFirst()
        }
    }

    private fun keyedHash(value: String): String {
        val digest = mac.doFinal(value.toByteArray(Charsets.UTF_8))
        val builder = StringBuilder(32)
        for (byte in digest) {
            if (builder.length >= 32) break
            val valueByte = byte.toInt() and 0xFF
            builder.append(HEX[valueByte ushr 4])
            builder.append(HEX[valueByte and 0x0F])
        }
        return builder.toString()
    }
}
