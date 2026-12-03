package zm.konza.app.core.util

import zm.konza.app.domain.model.CommissionBreakdown
import kotlin.math.roundToInt

object CommissionCalculator {
    const val DEFAULT_COMMISSION_RATE = 0.12
    const val MIN_COMMISSION_RATE = 0.0
    const val MAX_COMMISSION_RATE = 0.30

    fun calculate(grossAmountZmw: Int, commissionRate: Double): CommissionBreakdown {
        val safeGross = grossAmountZmw.coerceAtLeast(0)
        val clampedRate = commissionRate.coerceIn(MIN_COMMISSION_RATE, MAX_COMMISSION_RATE)
        val commission = (safeGross * clampedRate).roundToInt()
        val workerPayout = (safeGross - commission).coerceAtLeast(0)
        return CommissionBreakdown(
            grossAmountZmw = safeGross,
            commissionRate = clampedRate,
            commissionAmountZmw = commission,
            workerPayoutZmw = workerPayout
        )
    }
}
