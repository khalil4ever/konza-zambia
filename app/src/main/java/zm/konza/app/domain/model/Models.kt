package zm.konza.app.domain.model

enum class UserRole {
    CUSTOMER,
    WORKER,
    ADMIN
}

enum class ServiceCategory(
    val displayName: String,
    val shortTitle: String,
    val tagline: String,
    val typicalStartZmw: Int
) {
    PLUMBER(
        displayName = "Plumber",
        shortTitle = "Plumbing",
        tagline = "Leaks, geysers, taps & blocked drains",
        typicalStartZmw = 180
    ),
    ELECTRICIAN(
        displayName = "Electrician",
        shortTitle = "Electrical",
        tagline = "DB boards, sockets, solar & wiring",
        typicalStartZmw = 200
    ),
    MECHANIC(
        displayName = "Mechanic",
        shortTitle = "Auto & Home",
        tagline = "Car breakdowns, batteries & generators",
        typicalStartZmw = 250
    ),
    WELDER(
        displayName = "Welder",
        shortTitle = "Welding",
        tagline = "Gates, burglar bars, roofs & steel repairs",
        typicalStartZmw = 300
    ),
    CLEANER(
        displayName = "Cleaner",
        shortTitle = "Cleaning",
        tagline = "Deep home cleaning, sofas & move-outs",
        typicalStartZmw = 150
    )
}

enum class WorkerVerificationStatus {
    PENDING,
    VERIFIED,
    REJECTED,
    SUSPENDED,
    BANNED
}

enum class JobStatus(val stepIndex: Int, val label: String, val customerSubtitle: String) {
    REQUESTED(0, "Requested", "Waiting for a verified Konza pro to accept"),
    ACCEPTED(1, "Accepted", "Worker accepted and is getting ready"),
    ON_THE_WAY(2, "On the way", "Your worker is heading to your home"),
    IN_PROGRESS(3, "In progress", "Work is underway — inspect when finished"),
    DONE(4, "Done", "Worker marked done. Check the fix, then pay"),
    PAID(5, "Paid", "Completed & paid. Thank you for using Konza!"),
    CANCELLED(-1, "Cancelled", "This job request was cancelled"),
    DISPUTED(-2, "Disputed", "Konza support is reviewing this job");

    val isTerminal: Boolean
        get() = this == PAID || this == CANCELLED

    val isActive: Boolean
        get() = this in listOf(REQUESTED, ACCEPTED, ON_THE_WAY, IN_PROGRESS, DONE, DISPUTED)

    companion object {
        val timelineSteps: List<JobStatus> = listOf(
            REQUESTED, ACCEPTED, ON_THE_WAY, IN_PROGRESS, DONE, PAID
        )
    }
}

enum class PaymentMethod(
    val displayName: String,
    val dialCodeHint: String,
    val prefixes: List<String>
) {
    AIRTEL_MONEY(
        displayName = "Airtel Money",
        dialCodeHint = "Dial *115# or confirm in Airtel Money app",
        prefixes = listOf("97", "77")
    ),
    MTN_MOMO(
        displayName = "MTN MoMo",
        dialCodeHint = "Dial *115# or confirm in MTN MoMo app",
        prefixes = listOf("96", "76")
    )
}

enum class PaymentStatus {
    UNPAID,
    PENDING_CONFIRMATION,
    PAID,
    DISPUTED
}

enum class PayoutStatus {
    PENDING,
    PAID_OUT,
    HELD
}

enum class DisputeStatus {
    OPEN,
    RESOLVED
}

data class LusakaArea(
    val id: String,
    val name: String,
    val city: String = "Lusaka",
    val zone: String = "Central"
)

data class UserProfile(
    val id: String = "",
    val phone: String = "",
    val name: String = "",
    val address: String = "",
    val defaultAreaId: String = "kabulonga",
    val role: UserRole = UserRole.CUSTOMER,
    val photoUrl: String = "",
    val fcmToken: String = "",
    val suspended: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val hasCompletedCustomerDetails: Boolean
        get() = name.isNotBlank() && address.isNotBlank()
}

data class WorkerProfile(
    val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val photoUrl: String = "",
    val nrcPhotoUrl: String = "",
    val trades: List<ServiceCategory> = emptyList(),
    val workingAreaIds: List<String> = emptyList(),
    val pastJobPhotos: List<String> = emptyList(),
    val startingPriceZmw: Int = 180,
    val bio: String = "",
    val verificationStatus: WorkerVerificationStatus = WorkerVerificationStatus.PENDING,
    val isAvailable: Boolean = true,
    val ratingAverage: Double = 0.0,
    val ratingCount: Int = 0,
    val lowRatingCount: Int = 0,
    val jobsCompleted: Int = 0,
    val mobileMoneyProvider: PaymentMethod = PaymentMethod.AIRTEL_MONEY,
    val mobileMoneyNumber: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val isVerified: Boolean
        get() = verificationStatus == WorkerVerificationStatus.VERIFIED
}

data class Job(
    val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val workerId: String? = null,
    val workerName: String? = null,
    val workerPhone: String? = null,
    val workerPhotoUrl: String? = null,
    val category: ServiceCategory = ServiceCategory.PLUMBER,
    val areaId: String = "kabulonga",
    val areaName: String = "Kabulonga",
    val description: String = "",
    val photoUrls: List<String> = emptyList(),
    val isNearestDispatch: Boolean = false,
    val status: JobStatus = JobStatus.REQUESTED,
    val estimatedPriceZmw: Int = 0,
    val finalPriceZmw: Int = 0,
    val commissionRate: Double = 0.12,
    val commissionAmountZmw: Int = 0,
    val workerPayoutZmw: Int = 0,
    val paymentMethod: PaymentMethod? = null,
    val paymentReference: String? = null,
    val paymentStatus: PaymentStatus = PaymentStatus.UNPAID,
    val payoutStatus: PayoutStatus = PayoutStatus.PENDING,
    val customerRating: Int? = null,
    val customerReview: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val paidAt: Long? = null
) {
    val payableAmountZmw: Int
        get() = if (finalPriceZmw > 0) finalPriceZmw else estimatedPriceZmw
}

data class Review(
    val id: String = "",
    val jobId: String = "",
    val workerId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class Dispute(
    val id: String = "",
    val jobId: String = "",
    val jobSummary: String = "",
    val raisedByUserId: String = "",
    val raisedByName: String = "",
    val raisedByRole: UserRole = UserRole.CUSTOMER,
    val againstUserId: String = "",
    val againstName: String = "",
    val reason: String = "",
    val details: String = "",
    val status: DisputeStatus = DisputeStatus.OPEN,
    val resolutionNote: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null
)

data class SafetyReport(
    val id: String = "",
    val jobId: String? = null,
    val reporterId: String = "",
    val reporterRole: UserRole = UserRole.CUSTOMER,
    val reportedUserId: String = "",
    val reportedUserName: String = "",
    val reportedRole: UserRole = UserRole.WORKER,
    val reason: String = "",
    val details: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class PlatformConfig(
    val commissionRate: Double = 0.12,
    val autoSuspendBadRatingCount: Int = 3,
    val supportWhatsAppNumber: String = "+260971000200",
    val updatedAt: Long = System.currentTimeMillis()
) {
    val commissionPercent: Int
        get() = (commissionRate * 100).toInt()
}

data class AdminStats(
    val totalJobs: Int = 0,
    val completedPaidJobs: Int = 0,
    val activeJobs: Int = 0,
    val grossRevenueZmw: Int = 0,
    val commissionEarnedZmw: Int = 0,
    val workerPayoutsZmw: Int = 0,
    val verifiedWorkers: Int = 0,
    val pendingWorkers: Int = 0,
    val openDisputes: Int = 0
)

data class CommissionBreakdown(
    val grossAmountZmw: Int,
    val commissionRate: Double,
    val commissionAmountZmw: Int,
    val workerPayoutZmw: Int
)
