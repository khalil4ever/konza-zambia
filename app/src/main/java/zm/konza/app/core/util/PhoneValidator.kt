package zm.konza.app.core.util

import zm.konza.app.domain.model.PaymentMethod

object PhoneValidator {
    private val validPrefixes = setOf("97", "96", "95", "77", "76", "75")

    /**
     * Normalizes Zambian mobile phone input to E.164 format (+260XXXXXXXXX).
     * Accepts: "+260971234567", "260971234567", "0971234567", "971234567", with spaces/dashes.
     * Returns null if invalid.
     */
    fun normalizeZambianPhone(input: String): String? {
        val cleaned = input.replace(Regex("[\\s\\-()]+"), "")
        val subscriberDigits = when {
            cleaned.startsWith("+260") -> cleaned.removePrefix("+260")
            cleaned.startsWith("260") -> cleaned.removePrefix("260")
            cleaned.startsWith("0") -> cleaned.removePrefix("0")
            else -> cleaned
        }

        if (subscriberDigits.length != 9 || !subscriberDigits.all { it.isDigit() }) {
            return null
        }

        val prefix = subscriberDigits.take(2)
        if (prefix !in validPrefixes) {
            return null
        }

        return "+260$subscriberDigits"
    }

    fun isValidZambianPhone(input: String): Boolean = normalizeZambianPhone(input) != null

    fun formatDisplay(e164: String): String {
        val normalized = normalizeZambianPhone(e164) ?: return e164
        val local = normalized.removePrefix("+260")
        return "+260 ${local.substring(0, 2)} ${local.substring(2, 5)} ${local.substring(5)}"
    }

    fun detectMobileMoneyProvider(input: String): PaymentMethod? {
        val normalized = normalizeZambianPhone(input) ?: return null
        val prefix = normalized.removePrefix("+260").take(2)
        return when (prefix) {
            "97", "77" -> PaymentMethod.AIRTEL_MONEY
            "96", "76" -> PaymentMethod.MTN_MOMO
            else -> null
        }
    }
}
