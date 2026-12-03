package zm.konza.app.data.remote

import com.google.firebase.firestore.DocumentSnapshot
import zm.konza.app.domain.model.*

object FirebaseMappers {

    fun UserProfile.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "phone" to phone,
        "name" to name,
        "address" to address,
        "defaultAreaId" to defaultAreaId,
        "role" to role.name,
        "photoUrl" to photoUrl,
        "fcmToken" to fcmToken,
        "suspended" to suspended,
        "createdAt" to createdAt
    )

    fun DocumentSnapshot.toUserProfile(): UserProfile? {
        if (!exists()) return null
        return UserProfile(
            id = getString("id") ?: id,
            phone = getString("phone").orEmpty(),
            name = getString("name").orEmpty(),
            address = getString("address").orEmpty(),
            defaultAreaId = getString("defaultAreaId") ?: "kabulonga",
            role = runCatching { UserRole.valueOf(getString("role") ?: "CUSTOMER") }.getOrDefault(UserRole.CUSTOMER),
            photoUrl = getString("photoUrl").orEmpty(),
            fcmToken = getString("fcmToken").orEmpty(),
            suspended = getBoolean("suspended") ?: false,
            createdAt = getLong("createdAt") ?: System.currentTimeMillis()
        )
    }

    fun WorkerProfile.toPublicFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "userId" to userId,
        "name" to name,
        "phone" to phone,
        "photoUrl" to photoUrl,
        "trades" to trades.map { it.name },
        "workingAreaIds" to workingAreaIds,
        "pastJobPhotos" to pastJobPhotos,
        "startingPriceZmw" to startingPriceZmw,
        "bio" to bio,
        "verificationStatus" to verificationStatus.name,
        "isAvailable" to isAvailable,
        "ratingAverage" to ratingAverage,
        "ratingCount" to ratingCount,
        "lowRatingCount" to lowRatingCount,
        "jobsCompleted" to jobsCompleted,
        "mobileMoneyProvider" to mobileMoneyProvider.name,
        "createdAt" to createdAt
    )

    fun WorkerProfile.toKycFirestoreMap(): Map<String, Any?> = mapOf(
        "workerId" to id,
        "nrcPhotoUrl" to nrcPhotoUrl,
        "mobileMoneyProvider" to mobileMoneyProvider.name,
        "mobileMoneyNumber" to mobileMoneyNumber,
        "submittedAt" to createdAt
    )

    @Suppress("UNCHECKED_CAST")
    fun DocumentSnapshot.toWorkerProfile(
        nrcPhotoUrl: String = "",
        mobileMoneyNumber: String = ""
    ): WorkerProfile? {
        if (!exists()) return null
        val tradeStrings = (get("trades") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val trades = tradeStrings.mapNotNull { runCatching { ServiceCategory.valueOf(it) }.getOrNull() }
        val areas = (get("workingAreaIds") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val pastPhotos = (get("pastJobPhotos") as? List<*>)?.mapNotNull { it as? String }.orEmpty()

        return WorkerProfile(
            id = getString("id") ?: id,
            userId = getString("userId") ?: id,
            name = getString("name").orEmpty(),
            phone = getString("phone").orEmpty(),
            photoUrl = getString("photoUrl").orEmpty(),
            nrcPhotoUrl = nrcPhotoUrl.ifBlank { getString("nrcPhotoUrl").orEmpty() },
            trades = trades,
            workingAreaIds = areas,
            pastJobPhotos = pastPhotos,
            startingPriceZmw = (getLong("startingPriceZmw") ?: 180L).toInt(),
            bio = getString("bio").orEmpty(),
            verificationStatus = runCatching {
                WorkerVerificationStatus.valueOf(getString("verificationStatus") ?: "PENDING")
            }.getOrDefault(WorkerVerificationStatus.PENDING),
            isAvailable = getBoolean("isAvailable") ?: true,
            ratingAverage = getDouble("ratingAverage") ?: 0.0,
            ratingCount = (getLong("ratingCount") ?: 0L).toInt(),
            lowRatingCount = (getLong("lowRatingCount") ?: 0L).toInt(),
            jobsCompleted = (getLong("jobsCompleted") ?: 0L).toInt(),
            mobileMoneyProvider = runCatching {
                PaymentMethod.valueOf(getString("mobileMoneyProvider") ?: "AIRTEL_MONEY")
            }.getOrDefault(PaymentMethod.AIRTEL_MONEY),
            mobileMoneyNumber = mobileMoneyNumber.ifBlank { getString("mobileMoneyNumber").orEmpty() },
            createdAt = getLong("createdAt") ?: System.currentTimeMillis()
        )
    }

    fun Job.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "customerId" to customerId,
        "customerName" to customerName,
        "customerPhone" to customerPhone,
        "customerAddress" to customerAddress,
        "workerId" to workerId,
        "workerName" to workerName,
        "workerPhone" to workerPhone,
        "workerPhotoUrl" to workerPhotoUrl,
        "category" to category.name,
        "areaId" to areaId,
        "areaName" to areaName,
        "description" to description,
        "photoUrls" to photoUrls,
        "isNearestDispatch" to isNearestDispatch,
        "status" to status.name,
        "estimatedPriceZmw" to estimatedPriceZmw,
        "finalPriceZmw" to finalPriceZmw,
        "commissionRate" to commissionRate,
        "commissionAmountZmw" to commissionAmountZmw,
        "workerPayoutZmw" to workerPayoutZmw,
        "paymentMethod" to paymentMethod?.name,
        "paymentReference" to paymentReference,
        "paymentStatus" to paymentStatus.name,
        "payoutStatus" to payoutStatus.name,
        "customerRating" to customerRating,
        "customerReview" to customerReview,
        "createdAt" to createdAt,
        "updatedAt" to updatedAt,
        "completedAt" to completedAt,
        "paidAt" to paidAt
    )

    fun DocumentSnapshot.toJob(): Job? {
        if (!exists()) return null
        val photos = (get("photoUrls") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        return Job(
            id = getString("id") ?: id,
            customerId = getString("customerId").orEmpty(),
            customerName = getString("customerName").orEmpty(),
            customerPhone = getString("customerPhone").orEmpty(),
            customerAddress = getString("customerAddress").orEmpty(),
            workerId = getString("workerId"),
            workerName = getString("workerName"),
            workerPhone = getString("workerPhone"),
            workerPhotoUrl = getString("workerPhotoUrl"),
            category = runCatching { ServiceCategory.valueOf(getString("category") ?: "PLUMBER") }
                .getOrDefault(ServiceCategory.PLUMBER),
            areaId = getString("areaId") ?: "kabulonga",
            areaName = getString("areaName") ?: "Lusaka",
            description = getString("description").orEmpty(),
            photoUrls = photos,
            isNearestDispatch = getBoolean("isNearestDispatch") ?: false,
            status = runCatching { JobStatus.valueOf(getString("status") ?: "REQUESTED") }
                .getOrDefault(JobStatus.REQUESTED),
            estimatedPriceZmw = (getLong("estimatedPriceZmw") ?: 0L).toInt(),
            finalPriceZmw = (getLong("finalPriceZmw") ?: 0L).toInt(),
            commissionRate = getDouble("commissionRate") ?: 0.12,
            commissionAmountZmw = (getLong("commissionAmountZmw") ?: 0L).toInt(),
            workerPayoutZmw = (getLong("workerPayoutZmw") ?: 0L).toInt(),
            paymentMethod = getString("paymentMethod")?.let { runCatching { PaymentMethod.valueOf(it) }.getOrNull() },
            paymentReference = getString("paymentReference"),
            paymentStatus = runCatching { PaymentStatus.valueOf(getString("paymentStatus") ?: "UNPAID") }
                .getOrDefault(PaymentStatus.UNPAID),
            payoutStatus = runCatching { PayoutStatus.valueOf(getString("payoutStatus") ?: "PENDING") }
                .getOrDefault(PayoutStatus.PENDING),
            customerRating = getLong("customerRating")?.toInt(),
            customerReview = getString("customerReview"),
            createdAt = getLong("createdAt") ?: System.currentTimeMillis(),
            updatedAt = getLong("updatedAt") ?: System.currentTimeMillis(),
            completedAt = getLong("completedAt"),
            paidAt = getLong("paidAt")
        )
    }

    fun Review.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "jobId" to jobId,
        "workerId" to workerId,
        "customerId" to customerId,
        "customerName" to customerName,
        "rating" to rating,
        "comment" to comment,
        "createdAt" to createdAt
    )

    fun DocumentSnapshot.toReview(): Review? {
        if (!exists()) return null
        return Review(
            id = getString("id") ?: id,
            jobId = getString("jobId").orEmpty(),
            workerId = getString("workerId").orEmpty(),
            customerId = getString("customerId").orEmpty(),
            customerName = getString("customerName").orEmpty(),
            rating = (getLong("rating") ?: 5L).toInt(),
            comment = getString("comment").orEmpty(),
            createdAt = getLong("createdAt") ?: System.currentTimeMillis()
        )
    }

    fun Dispute.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "jobId" to jobId,
        "jobSummary" to jobSummary,
        "raisedByUserId" to raisedByUserId,
        "raisedByName" to raisedByName,
        "raisedByRole" to raisedByRole.name,
        "againstUserId" to againstUserId,
        "againstName" to againstName,
        "reason" to reason,
        "details" to details,
        "status" to status.name,
        "resolutionNote" to resolutionNote,
        "createdAt" to createdAt,
        "resolvedAt" to resolvedAt
    )

    fun DocumentSnapshot.toDispute(): Dispute? {
        if (!exists()) return null
        return Dispute(
            id = getString("id") ?: id,
            jobId = getString("jobId").orEmpty(),
            jobSummary = getString("jobSummary").orEmpty(),
            raisedByUserId = getString("raisedByUserId").orEmpty(),
            raisedByName = getString("raisedByName").orEmpty(),
            raisedByRole = runCatching { UserRole.valueOf(getString("raisedByRole") ?: "CUSTOMER") }
                .getOrDefault(UserRole.CUSTOMER),
            againstUserId = getString("againstUserId").orEmpty(),
            againstName = getString("againstName").orEmpty(),
            reason = getString("reason").orEmpty(),
            details = getString("details").orEmpty(),
            status = runCatching { DisputeStatus.valueOf(getString("status") ?: "OPEN") }
                .getOrDefault(DisputeStatus.OPEN),
            resolutionNote = getString("resolutionNote").orEmpty(),
            createdAt = getLong("createdAt") ?: System.currentTimeMillis(),
            resolvedAt = getLong("resolvedAt")
        )
    }

    fun SafetyReport.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "jobId" to jobId,
        "reporterId" to reporterId,
        "reporterRole" to reporterRole.name,
        "reportedUserId" to reportedUserId,
        "reportedUserName" to reportedUserName,
        "reportedRole" to reportedRole.name,
        "reason" to reason,
        "details" to details,
        "createdAt" to createdAt
    )
}
