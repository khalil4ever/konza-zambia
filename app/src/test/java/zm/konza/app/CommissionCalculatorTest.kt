package zm.konza.app

import org.junit.Assert.assertEquals
import org.junit.Test
import zm.konza.app.core.util.CommissionCalculator

class CommissionCalculatorTest {

    @Test
    fun `calculates default 12 percent commission and worker payout accurately`() {
        val result = CommissionCalculator.calculate(grossAmountZmw = 500, commissionRate = 0.12)
        assertEquals(500, result.grossAmountZmw)
        assertEquals(60, result.commissionAmountZmw)
        assertEquals(440, result.workerPayoutZmw)
    }

    @Test
    fun `handles configurable commission rates cleanly`() {
        val result = CommissionCalculator.calculate(grossAmountZmw = 350, commissionRate = 0.10)
        assertEquals(35, result.commissionAmountZmw)
        assertEquals(315, result.workerPayoutZmw)
    }

    @Test
    fun `clamps out of range commission rates and negative gross amounts`() {
        val overMax = CommissionCalculator.calculate(grossAmountZmw = 1000, commissionRate = 0.85)
        assertEquals(0.30, overMax.commissionRate, 0.0001)
        assertEquals(300, overMax.commissionAmountZmw)
        assertEquals(700, overMax.workerPayoutZmw)

        val negative = CommissionCalculator.calculate(grossAmountZmw = -200, commissionRate = -0.1)
        assertEquals(0, negative.grossAmountZmw)
        assertEquals(0, negative.commissionAmountZmw)
        assertEquals(0, negative.workerPayoutZmw)
    }
}
