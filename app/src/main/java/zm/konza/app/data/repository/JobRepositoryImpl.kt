package zm.konza.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import zm.konza.app.core.util.CommissionCalculator
import zm.konza.app.data.local.FirebaseConfigHelper
import zm.konza.app.data.local.KonzaDemoStore
import zm.konza.app.data.remote.FirebaseMappers.toFirestoreMap
import zm.konza.app.data.remote.FirebaseMappers.toJob
import zm.konza.app.domain.model.*
import zm.konza.app.domain.payment.PaymentCollectionRequest
import zm.konza.app.domain.payment.PaymentCollectionResult
import zm.konza.app.domain.payment.PaymentProvider
import zm.konza.app.domain.repository.JobRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JobRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val configHelper: FirebaseConfigHelper,
    private val demoStore: KonzaDemoStore,
    private val paymentProvider: PaymentProvider
) : JobRepository {

    override fun observeCustomerJobs(customerId: String): Flow<List<Job>> {
        return if (configHelper.isLiveFirebaseConfigured) {
            callbackFlow {
                val reg = firestore.collection("jobs")
                    .whereEqualTo("customerId", customerId)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .addSnapshotListener { snap, _ ->
                        trySend(snap?.documents?.mapNotNull { it.toJob() }.orEmpty())
                    }
                awaitClose { reg.remove() }
            }
        } else {
            demoStore.jobs.map { list ->
                list.filter { it.customerId == customerId }.sortedByDescending { it.createdAt }
            }
        }
    }

    override fun observeWorkerJobs(workerId: String): Flow<List<Job>> {
        return if (configHelper.isLiveFirebaseConfigured) {
            callbackFlow {
                val reg = firestore.collection("jobs")
                    .whereEqualTo("workerId", workerId)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .addSnapshotListener { snap, _ ->
                        trySend(snap?.documents?.mapNotNull { it.toJob() }.orEmpty())
                    }
                awaitClose { reg.remove() }
            }
        } else {
            demoStore.jobs.map { list ->
                list.filter { it.workerId == workerId }.sortedByDescending { it.createdAt }
            }
        }
    }

    override fun observeOpenJobRequestsForWorker(worker: WorkerProfile): Flow<List<Job>> {
        if (!worker.isVerified) {
            return demoStore.jobs.map { emptyList() }
        }
        val sourceFlow: Flow<List<Job>> = if (configHelper.isLiveFirebaseConfigured) {
            val broadcastFlow = callbackFlow {
                val reg = firestore.collection("jobs")
                    .whereEqualTo("status", JobStatus.REQUESTED.name)
                    .whereEqualTo("workerId", null)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .addSnapshotListener { snap, _ ->
                        trySend(snap?.documents?.mapNotNull { it.toJob() }.orEmpty())
                    }
                awaitClose { reg.remove() }
            }
            val directFlow = observeWorkerJobs(worker.id).map { list ->
                list.filter { it.status == JobStatus.REQUESTED }
            }
            combine(broadcastFlow, directFlow) { broadcast, direct ->
                (direct + broadcast).distinctBy { it.id }
            }
        } else {
            demoStore.jobs
        }

        return combine(sourceFlow, demoStore.declinedJobsByWorker) { jobs, declinedMap ->
            val declined = declinedMap[worker.id].orEmpty()
            jobs.filter { job ->
                job.status == JobStatus.REQUESTED &&
                    job.id !in declined &&
                    (job.workerId == worker.id ||
                        (job.workerId == null &&
                            job.category in worker.trades &&
                            (worker.workingAreaIds.isEmpty() || job.areaId in worker.workingAreaIds)))
            }.sortedByDescending { it.createdAt }
        }
    }

    override fun observeJobById(jobId: String): Flow<Job?> {
        return if (configHelper.isLiveFirebaseConfigured) {
            callbackFlow {
                val reg = firestore.collection("jobs").document(jobId)
                    .addSnapshotListener { snap, _ -> trySend(snap?.toJob()) }
                awaitClose { reg.remove() }
            }
        } else {
            demoStore.jobs.map { list -> list.firstOrNull { it.id == jobId } }
        }
    }

    override suspend fun createJobRequest(
        customer: UserProfile,
        category: ServiceCategory,
        area: LusakaArea,
        description: String,
        photoUrls: List<String>,
        estimatedPriceZmw: Int,
        specificWorker: WorkerProfile?,
        isNearestDispatch: Boolean
    ): Result<Job> = runCatching {
        require(customer.name.isNotBlank()) { "Please add your name before submitting your request." }
        require(customer.address.isNotBlank()) { "Please add your house/plot address." }
        require(description.trim().length >= 8) { "Please describe what needs fixing (at least 8 characters)." }
        if (specificWorker != null) {
            require(specificWorker.isVerified) { "Only verified workers can be booked on Konza." }
        }

        val config = demoStore.config.first()
        val price = estimatedPriceZmw.coerceAtLeast(specificWorker?.startingPriceZmw ?: category.typicalStartZmw)
        val breakdown = CommissionCalculator.calculate(price, config.commissionRate)
        val now = System.currentTimeMillis()
        val jobId = "job_${UUID.randomUUID().toString().take(10)}"

        val job = Job(
            id = jobId,
            customerId = customer.id,
            customerName = customer.name,
            customerPhone = customer.phone,
            customerAddress = customer.address,
            workerId = specificWorker?.id,
            workerName = specificWorker?.name,
            workerPhone = specificWorker?.phone,
            workerPhotoUrl = specificWorker?.photoUrl,
            category = category,
            areaId = area.id,
            areaName = area.name,
            description = description.trim(),
            photoUrls = photoUrls,
            isNearestDispatch = isNearestDispatch,
            status = JobStatus.REQUESTED,
            estimatedPriceZmw = price,
            finalPriceZmw = price,
            commissionRate = breakdown.commissionRate,
            commissionAmountZmw = breakdown.commissionAmountZmw,
            workerPayoutZmw = breakdown.workerPayoutZmw,
            paymentStatus = PaymentStatus.UNPAID,
            payoutStatus = PayoutStatus.PENDING,
            createdAt = now,
            updatedAt = now
        )

        if (configHelper.isLiveFirebaseConfigured) {
            firestore.collection("jobs").document(jobId).set(job.toFirestoreMap()).await()
        }
        demoStore.addJob(job)
        job
    }

    override suspend fun acceptJob(jobId: String, worker: WorkerProfile): Result<Job> = runCatching {
        require(worker.isVerified) { "Your account must be Verified before accepting jobs." }
        val now = System.currentTimeMillis()

        if (configHelper.isLiveFirebaseConfigured) {
            firestore.collection("jobs").document(jobId).update(
                mapOf(
                    "workerId" to worker.id,
                    "workerName" to worker.name,
                    "workerPhone" to worker.phone,
                    "workerPhotoUrl" to worker.photoUrl,
                    "status" to JobStatus.ACCEPTED.name,
                    "updatedAt" to now
                )
            ).await()
        }

        demoStore.updateJob(jobId) { current ->
            current.copy(
                workerId = worker.id,
                workerName = worker.name,
                workerPhone = worker.phone,
                workerPhotoUrl = worker.photoUrl,
                status = JobStatus.ACCEPTED,
                updatedAt = now
            )
        } ?: error("Job not found")
    }

    override suspend fun declineJob(jobId: String, workerId: String): Result<Unit> = runCatching {
        demoStore.declineJob(workerId, jobId)
        val current = demoStore.jobs.value.firstOrNull { it.id == jobId }
        if (current != null && current.workerId == workerId && current.status == JobStatus.REQUESTED) {
            // Release back to open broadcast pool so another verified worker can accept
            if (configHelper.isLiveFirebaseConfigured) {
                firestore.collection("jobs").document(jobId).update(
                    mapOf("workerId" to null, "workerName" to null, "workerPhone" to null, "workerPhotoUrl" to null)
                ).await()
            }
            demoStore.updateJob(jobId) {
                it.copy(workerId = null, workerName = null, workerPhone = null, workerPhotoUrl = null, isNearestDispatch = true)
            }
        }
    }

    override suspend fun updateJobStatus(
        jobId: String,
        newStatus: JobStatus,
        finalPriceZmw: Int?
    ): Result<Job> = runCatching {
        val current = observeJobById(jobId).first() ?: error("Job not found")
        val now = System.currentTimeMillis()
        val rate = demoStore.config.first().commissionRate
        val price = (finalPriceZmw ?: current.payableAmountZmw).coerceAtLeast(50)
        val breakdown = CommissionCalculator.calculate(price, rate)

        if (configHelper.isLiveFirebaseConfigured) {
            val updates = mutableMapOf<String, Any?>(
                "status" to newStatus.name,
                "updatedAt" to now
            )
            if (newStatus == JobStatus.DONE) {
                updates["finalPriceZmw"] = price
                updates["commissionRate"] = breakdown.commissionRate
                updates["commissionAmountZmw"] = breakdown.commissionAmountZmw
                updates["workerPayoutZmw"] = breakdown.workerPayoutZmw
                updates["completedAt"] = now
            }
            firestore.collection("jobs").document(jobId).update(updates).await()
        }

        demoStore.updateJob(jobId) { job ->
            job.copy(
                status = newStatus,
                finalPriceZmw = if (newStatus == JobStatus.DONE) price else job.finalPriceZmw,
                commissionRate = breakdown.commissionRate,
                commissionAmountZmw = breakdown.commissionAmountZmw,
                workerPayoutZmw = breakdown.workerPayoutZmw,
                completedAt = if (newStatus == JobStatus.DONE) now else job.completedAt,
                updatedAt = now
            )
        } ?: error("Job not found")
    }

    override suspend fun confirmAndPayJob(
        jobId: String,
        method: PaymentMethod,
        payerMobileMoneyNumber: String,
        manualTransactionRef: String?
    ): Result<Job> = runCatching {
        val job = observeJobById(jobId).first() ?: error("Job not found.")
        // CORE BUSINESS INVARIANT: Customer NEVER pays before the worker marks the job Done.
        require(job.status == JobStatus.DONE) {
            "You can only pay after the worker finishes and marks the job Done. Not fixed? You don't pay."
        }

        val worker = job.workerId?.let { wid ->
            demoStore.workers.value.firstOrNull { it.id == wid }
        }
        val commissionRate = demoStore.config.first().commissionRate
        val paymentResult = paymentProvider.collectPayment(
            PaymentCollectionRequest(
                jobId = job.id,
                customerPhone = job.customerPhone,
                payerMobileMoneyNumber = payerMobileMoneyNumber,
                workerMobileMoneyNumber = worker?.mobileMoneyNumber ?: job.workerPhone.orEmpty(),
                method = method,
                grossAmountZmw = job.payableAmountZmw,
                commissionRate = commissionRate,
                manualTransactionRef = manualTransactionRef
            )
        )

        when (paymentResult) {
            is PaymentCollectionResult.Failed -> error(paymentResult.message)
            is PaymentCollectionResult.PendingConfirmation -> error(paymentResult.instructions)
            is PaymentCollectionResult.Confirmed -> {
                val now = System.currentTimeMillis()
                val breakdown = paymentResult.breakdown

                if (configHelper.isLiveFirebaseConfigured) {
                    firestore.collection("jobs").document(jobId).update(
                        mapOf(
                            "status" to JobStatus.PAID.name,
                            "finalPriceZmw" to breakdown.grossAmountZmw,
                            "commissionRate" to breakdown.commissionRate,
                            "commissionAmountZmw" to breakdown.commissionAmountZmw,
                            "workerPayoutZmw" to breakdown.workerPayoutZmw,
                            "paymentMethod" to method.name,
                            "paymentReference" to paymentResult.reference,
                            "paymentStatus" to PaymentStatus.PAID.name,
                            "payoutStatus" to PayoutStatus.PAID_OUT.name,
                            "paidAt" to now,
                            "updatedAt" to now
                        )
                    ).await()
                }

                val updatedJob = demoStore.updateJob(jobId) { current ->
                    current.copy(
                        status = JobStatus.PAID,
                        finalPriceZmw = breakdown.grossAmountZmw,
                        commissionRate = breakdown.commissionRate,
                        commissionAmountZmw = breakdown.commissionAmountZmw,
                        workerPayoutZmw = breakdown.workerPayoutZmw,
                        paymentMethod = method,
                        paymentReference = paymentResult.reference,
                        paymentStatus = PaymentStatus.PAID,
                        payoutStatus = PayoutStatus.PAID_OUT,
                        paidAt = now,
                        updatedAt = now
                    )
                } ?: error("Job not found")

                job.workerId?.let { wid ->
                    demoStore.updateWorker(wid) { it.copy(jobsCompleted = it.jobsCompleted + 1) }
                }

                updatedJob
            }
        }
    }

    override suspend fun submitReview(jobId: String, rating: Int, comment: String): Result<Review> = runCatching {
        require(rating in 1..5) { "Rating must be between 1 and 5 stars." }
        val job = observeJobById(jobId).first() ?: error("Job not found.")
        require(job.status == JobStatus.PAID) { "Complete payment before rating the worker." }
        val workerId = job.workerId ?: error("No worker assigned to this job.")

        val review = Review(
            id = "rev_${UUID.randomUUID().toString().take(8)}",
            jobId = jobId,
            workerId = workerId,
            customerId = job.customerId,
            customerName = job.customerName.ifBlank { "Konza Customer" },
            rating = rating,
            comment = comment.trim(),
            createdAt = System.currentTimeMillis()
        )

        if (configHelper.isLiveFirebaseConfigured) {
            firestore.collection("reviews").document(review.id).set(review.toFirestoreMap()).await()
            firestore.collection("jobs").document(jobId).update(
                mapOf("customerRating" to rating, "customerReview" to review.comment)
            ).await()
        }

        demoStore.updateJob(jobId) { it.copy(customerRating = rating, customerReview = review.comment) }
        demoStore.addReviewAndRecalculateWorker(review)
        review
    }

    override suspend fun openDispute(jobId: String, reason: String, details: String): Result<Dispute> = runCatching {
        require(reason.isNotBlank()) { "Please select a reason for the dispute." }
        require(details.trim().length >= 8) { "Please provide brief details so Konza support can help." }

        val user = demoStore.currentUser.value ?: error("Not signed in.")
        val job = observeJobById(jobId).first() ?: error("Job not found.")

        val isCustomer = user.id == job.customerId
        val dispute = Dispute(
            id = "disp_${UUID.randomUUID().toString().take(8)}",
            jobId = jobId,
            jobSummary = "${job.category.displayName} • ${job.areaName} (K ${job.payableAmountZmw})",
            raisedByUserId = user.id,
            raisedByName = user.name.ifBlank { user.phone },
            raisedByRole = user.role,
            againstUserId = if (isCustomer) job.workerId.orEmpty() else job.customerId,
            againstName = if (isCustomer) job.workerName.orEmpty() else job.customerName,
            reason = reason.trim(),
            details = details.trim(),
            status = DisputeStatus.OPEN,
            createdAt = System.currentTimeMillis()
        )

        if (configHelper.isLiveFirebaseConfigured) {
            firestore.collection("disputes").document(dispute.id).set(dispute.toFirestoreMap()).await()
            firestore.collection("jobs").document(jobId).update(
                mapOf(
                    "status" to JobStatus.DISPUTED.name,
                    "paymentStatus" to PaymentStatus.DISPUTED.name,
                    "payoutStatus" to PayoutStatus.HELD.name,
                    "updatedAt" to System.currentTimeMillis()
                )
            ).await()
        }

        demoStore.updateJob(jobId) {
            it.copy(
                status = JobStatus.DISPUTED,
                paymentStatus = PaymentStatus.DISPUTED,
                payoutStatus = PayoutStatus.HELD,
                updatedAt = System.currentTimeMillis()
            )
        }
        demoStore.addDispute(dispute)
        dispute
    }

    override suspend fun submitSafetyReport(
        jobId: String?,
        reportedUserId: String,
        reportedUserName: String,
        reportedRole: UserRole,
        reason: String,
        details: String
    ): Result<SafetyReport> = runCatching {
        require(reason.isNotBlank()) { "Choose a reason for your report." }
        val reporter = demoStore.currentUser.value ?: error("Not signed in.")
        val report = SafetyReport(
            id = "rep_${UUID.randomUUID().toString().take(8)}",
            jobId = jobId,
            reporterId = reporter.id,
            reporterRole = reporter.role,
            reportedUserId = reportedUserId,
            reportedUserName = reportedUserName,
            reportedRole = reportedRole,
            reason = reason,
            details = details.trim(),
            createdAt = System.currentTimeMillis()
        )
        if (configHelper.isLiveFirebaseConfigured) {
            firestore.collection("reports").document(report.id).set(report.toFirestoreMap()).await()
        }
        demoStore.addReport(report)
        report
    }
}
