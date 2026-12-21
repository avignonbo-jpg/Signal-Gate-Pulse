package com.signalgate.pulse.diagnostics

/**
 * Masks phone-number-like strings before diagnostic text is stored or mirrored
 * to Logcat. Defense in depth: callers must still avoid logging caller numbers.
 */
object LogPrivacy {
    private val E164 = Regex("""\+[0-9]{1,3}[ .-]?[0-9()][0-9 .()-]{4,}[0-9]""")
    private val NANP = Regex("""\(?[0-9]{3}\)?[ .-][0-9]{3}[ .-][0-9]{4}""")
    private val LOCAL = Regex("""\(?[0-9]{3}\)?[ .-][0-9]{4}(?![0-9])""")
    private val LONG_DIGITS = Regex("""[0-9]{7,}""")

    fun sanitize(message: String): String {
        var redacted = E164.replace(message, REDACTED)
        redacted = NANP.replace(redacted, REDACTED)
        redacted = LOCAL.replace(redacted, REDACTED)
        return LONG_DIGITS.replace(redacted, REDACTED)
    }

    private const val REDACTED = "[REDACTED-NUMBER]"
}
