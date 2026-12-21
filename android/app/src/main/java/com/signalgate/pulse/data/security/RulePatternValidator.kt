package com.signalgate.pulse.data.security

/**
 * Strict validator for stored block-pattern prefixes.
 *
 * A pattern is a canonical E.164 prefix: one leading '+', then ASCII digits
 * only. Wildcards, regex characters, separators, and whitespace are rejected
 * instead of being interpreted by SQL or Kotlin. The digit bounds prevent
 * country-wide rules such as "+1" from silently blocking an entire numbering
 * plan; NPA-NXX and larger prefixes (4-15 digits) are accepted.
 */
object RulePatternValidator {
    const val MIN_DIGITS = 4
    const val MAX_DIGITS = 15

    fun canonicalPrefixOrNull(raw: String?): String? {
        if (raw.isNullOrEmpty()) return null
        if (raw.any { it.isWhitespace() }) return null
        if (!raw.startsWith("+")) return null
        val digits = raw.substring(1)
        if (digits.length !in MIN_DIGITS..MAX_DIGITS) return null
        if (digits.any { it !in '0'..'9' }) return null
        if (digits.startsWith("0")) return null
        return "+$digits"
    }
}
