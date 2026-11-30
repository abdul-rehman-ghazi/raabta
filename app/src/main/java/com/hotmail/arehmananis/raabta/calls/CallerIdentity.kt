package com.hotmail.arehmananis.raabta.calls

@JvmInline
value class CallerKey(val value: String)

/** Everything we know that identifies a caller; two callers are the same person if any key is shared. */
data class CallerIdentity(val keys: Set<CallerKey>) {

    fun matches(other: CallerIdentity): Boolean = keys.any { it in other.keys }

    companion object {
        val UNKNOWN = CallerIdentity(emptySet())
    }
}

object CallerKeys {

    private const val MIN_DIGITS = 7

    // Comparing the last 10 digits makes "+92 300…" and "0300…" the same number without a country database.
    private const val SIGNIFICANT_DIGITS = 10

    private val phoneLikeTitle = Regex("^[+\\-()\\s\\d]+$")
    private val whitespaceRun = Regex("\\s+")

    fun fromNumber(rawNumber: String): CallerKey {
        val digits = rawNumber.filter(Char::isDigit)
        require(digits.length >= MIN_DIGITS) { "Not a phone number: $rawNumber" }
        return CallerKey("num:" + digits.takeLast(SIGNIFICANT_DIGITS))
    }

    fun fromName(displayName: String): CallerKey =
        CallerKey("name:" + displayName.trim().lowercase().replace(whitespaceRun, " "))

    fun fromWhatsAppTitle(title: String): CallerIdentity {
        if (looksLikeNumber(title)) return CallerIdentity(setOf(fromNumber(title)))
        return CallerIdentity(setOf(fromName(title)))
    }

    fun networkCaller(rawNumber: String, contactNames: List<String>): CallerIdentity {
        if (!hasEnoughDigits(rawNumber)) return CallerIdentity.UNKNOWN
        val nameKeys = contactNames.map(::fromName)
        return CallerIdentity(setOf(fromNumber(rawNumber)) + nameKeys)
    }

    fun isPhoneNumber(rawNumber: String): Boolean = hasEnoughDigits(rawNumber)

    private fun looksLikeNumber(text: String): Boolean =
        phoneLikeTitle.matches(text) && hasEnoughDigits(text)

    private fun hasEnoughDigits(text: String): Boolean = text.count(Char::isDigit) >= MIN_DIGITS
}
