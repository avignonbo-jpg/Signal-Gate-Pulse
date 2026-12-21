package com.signalgate.pulse.data.security

/**
 * Single strict canonicalizer for caller IDs and stored rule numbers.
 *
 * The input is treated as untrusted. Only ASCII digits, one optional leading
 * '+', and benign separators are accepted. Everything else is rejected instead
 * of being silently stripped, so malformed caller IDs cannot be reshaped into
 * a different number that matches or evades a rule.
 */
sealed interface CanonicalNumber {
    data class Valid(val e164: String) : CanonicalNumber
    data class Emergency(val code: String) : CanonicalNumber
    data class Invalid(val reason: String) : CanonicalNumber
}

object PhoneCanonicalizer {
    private val EMERGENCY_CODES = setOf("911", "112", "999", "110", "000", "111", "119")
    private const val MAX_DIGITS = 15

    fun canonicalize(raw: String?, region: String = "US"): CanonicalNumber {
        if (raw.isNullOrBlank()) return CanonicalNumber.Invalid("blank")

        val cleaned = raw.trim().filterNot { it.isWhitespace() || it in "-()." }
        if (cleaned.isEmpty()) return CanonicalNumber.Invalid("no digits")
        if (!cleaned.all { it in '0'..'9' || it == '+' }) {
            return CanonicalNumber.Invalid("unsupported characters")
        }
        if (cleaned.indexOf('+') > 0 || cleaned.count { it == '+' } > 1) {
            return CanonicalNumber.Invalid("misplaced plus")
        }

        val digits = cleaned.removePrefix("+")
        if (digits.length !in 1..MAX_DIGITS) return CanonicalNumber.Invalid("length")

        if (cleaned.startsWith("+")) {
            if (digits.startsWith("0")) return CanonicalNumber.Invalid("leading zero")
            // Emergency codes stay outside the rule namespace even when a caller
            // ID or formatter adds a leading '+', so no rule can store or block them.
            if (digits.length == 3 && digits in EMERGENCY_CODES) {
                return CanonicalNumber.Emergency(digits)
            }
            return CanonicalNumber.Valid("+$digits")
        }
        if (digits.length == 3 && digits in EMERGENCY_CODES) {
            return CanonicalNumber.Emergency(digits)
        }
        if (region.equals("US", ignoreCase = true)) {
            if (digits.length == 10) return CanonicalNumber.Valid("+1$digits")
            if (digits.length == 11 && digits.startsWith("1")) {
                return CanonicalNumber.Valid("+$digits")
            }
        }
        return CanonicalNumber.Invalid("needs country code")
    }

    /** Returns the canonical E.164 value, or null when the number is not valid for a rule or lookup. */
    fun canonicalE164OrNull(raw: String?, region: String = "US"): String? =
        (canonicalize(raw, region) as? CanonicalNumber.Valid)?.e164
}
