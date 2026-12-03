package zm.konza.app.core.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object CurrencyFormatter {
    private val numberFormat: NumberFormat
        get() = NumberFormat.getNumberInstance(Locale.US).apply {
            maximumFractionDigits = 0
        }

    fun formatZmw(amount: Int): String = "K ${numberFormat.format(amount)}"

    fun formatDateShort(timestampMillis: Long): String {
        val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.US)
        return fmt.format(Date(timestampMillis))
    }

    fun formatRelativeTime(timestampMillis: Long): String {
        val diff = abs(System.currentTimeMillis() - timestampMillis)
        val minutes = diff / 60_000
        val hours = minutes / 60
        val days = hours / 24
        return when {
            minutes < 2 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days < 7 -> "${days}d ago"
            else -> formatDateShort(timestampMillis)
        }
    }
}
