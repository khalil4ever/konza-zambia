package zm.konza.app

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import zm.konza.app.data.local.KonzaDemoStore
import zm.konza.app.domain.model.PaymentMethod
import zm.konza.app.domain.model.Review
import zm.konza.app.domain.model.WorkerVerificationStatus
import zm.konza.app.domain.payment.ManualConfirmationPaymentProvider
import zm.konza.app.domain.payment.PaymentCollectionRequest
import zm.konza.app.domain.payment.PaymentCollectionResult

class ManualPaymentAndTrustRulesTest {

    private val provider = ManualConfirmationPaymentProvider()

    @Test
    fun `manual confirmation provider confirms Airtel Money payment and calculates 12 percent split`() = runTest {
        val result = provider.collectPayment(
            PaymentCollectionRequest(
                jobId = "job_100",
                customerPhone = "+260971445566",
                payerMobileMoneyNumber = "0971445566",
                workerMobileMoneyNumber = "+260977234511",
                method = PaymentMethod.AIRTEL_MONEY,
                grossAmountZmw = 400,
                commissionRate = 0.12,
                manualTransactionRef = "AIR-998877"
            )
        )

        assertTrue(result is PaymentCollectionResult.Confirmed)
        val confirmed = result as PaymentCollectionResult.Confirmed
        assertEquals("AIR-998877", confirmed.reference)
        assertEquals(48, confirmed.breakdown.commissionAmountZmw)
        assertEquals(352, confirmed.breakdown.workerPayoutZmw)
    }

    @Test
    fun `manual confirmation provider rejects invalid Zambian mobile money number`() = runTest {
        val result = provider.collectPayment(
            PaymentCollectionRequest(
                jobId = "job_101",
                customerPhone = "+260971445566",
                payerMobileMoneyNumber = "12345",
                workerMobileMoneyNumber = "+260977234511",
                method = PaymentMethod.MTN_MOMO,
                grossAmountZmw = 250,
                commissionRate = 0.12
            )
        )
        assertTrue(result is PaymentCollectionResult.Failed)
    }

    @Test
    fun `worker is automatically suspended after 3 bad ratings of 2 stars or less`() {
        val store = KonzaDemoStore()
        val workerId = "worker_06"

        repeat(3) { idx ->
            store.addReviewAndRecalculateWorker(
                Review(
                    id = "bad_$idx",
                    jobId = "job_$idx",
                    workerId = workerId,
                    customerId = "cust_$idx",
                    customerName = "Customer $idx",
                    rating = 2,
                    comment = "Not fixed properly"
                )
            )
        }

        val updated = store.workers.value.first { it.id == workerId }
        assertEquals(WorkerVerificationStatus.SUSPENDED, updated.verificationStatus)
        assertEquals(false, updated.isAvailable)
    }
}
