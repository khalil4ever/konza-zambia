package zm.konza.app.domain.payment

import zm.konza.app.domain.model.CommissionBreakdown
import zm.konza.app.domain.model.PaymentMethod

data class PaymentCollectionRequest(
    val jobId: String,
    val customerPhone: String,
    val payerMobileMoneyNumber: String,
    val workerMobileMoneyNumber: String,
    val method: PaymentMethod,
    val grossAmountZmw: Int,
    val commissionRate: Double,
    val manualTransactionRef: String? = null
)

sealed interface PaymentCollectionResult {
    data class Confirmed(
        val reference: String,
        val providerName: String,
        val breakdown: CommissionBreakdown,
        val payoutStatusMessage: String
    ) : PaymentCollectionResult

    data class PendingConfirmation(
        val reference: String,
        val instructions: String,
        val breakdown: CommissionBreakdown
    ) : PaymentCollectionResult

    data class Failed(
        val message: String
    ) : PaymentCollectionResult
}

data class PayoutResult(
    val success: Boolean,
    val payoutReference: String,
    val amountZmw: Int,
    val destinationNumber: String,
    val message: String
)

/**
 * Clean payment abstraction so Konza can run with MVP manual mobile money confirmation today
 * and swap in a real Zambian payment aggregator (Lipila, Flutterwave, DPO Pay) without touching UI/domain flows.
 */
interface PaymentProvider {
    val providerId: String
    val providerDisplayName: String
    val isManualConfirmationMode: Boolean
    val supportedMethods: List<PaymentMethod>

    /**
     * Collects payment from the customer AFTER the job is completed and confirmed.
     */
    suspend fun collectPayment(request: PaymentCollectionRequest): PaymentCollectionResult

    /**
     * Disburses the net worker payout (gross minus platform commission) to the worker's mobile money number.
     */
    suspend fun disburseWorkerPayout(
        jobId: String,
        workerMobileMoneyNumber: String,
        method: PaymentMethod,
        netAmountZmw: Int
    ): PayoutResult
}
