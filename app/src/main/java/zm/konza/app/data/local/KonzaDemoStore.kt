package zm.konza.app.data.local

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import zm.konza.app.core.util.CommissionCalculator
import zm.konza.app.data.seed.KonzaSeedData
import zm.konza.app.domain.model.*
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reactive local-first datastore seeded with authentic Lusaka data.
 * Powers instant offline-friendly previews and full end-to-end testing out of the box,
 * and mirrors Firestore/Cloud Functions invariants (e.g., auto-suspend after repeated low ratings,
 * configurable commission, verified-only customer visibility).
 */
@Singleton
class KonzaDemoStore @Inject constructor() {

    private val _currentUser = MutableStateFlow<UserProfile?>(null)
    val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    private val _users = MutableStateFlow(
        listOf(
            KonzaSeedData.demoCustomer,
            KonzaSeedData.demoWorkerUser,
            KonzaSeedData.demoAdminUser
        ).associateBy { it.id }
    )

    private val _areas = MutableStateFlow(KonzaSeedData.lusakaAreas)
    val areas: StateFlow<List<LusakaArea>> = _areas.asStateFlow()

    private val _workers = MutableStateFlow(KonzaSeedData.seedWorkers)
    val workers: StateFlow<List<WorkerProfile>> = _workers.asStateFlow()

    private val _jobs = MutableStateFlow(KonzaSeedData.seedJobs)
    val jobs: StateFlow<List<Job>> = _jobs.asStateFlow()

    private val _reviews = MutableStateFlow(KonzaSeedData.seedReviews)
    val reviews: StateFlow<List<Review>> = _reviews.asStateFlow()

    private val _disputes = MutableStateFlow(KonzaSeedData.seedDisputes)
    val disputes: StateFlow<List<Dispute>> = _disputes.asStateFlow()

    private val _reports = MutableStateFlow<List<SafetyReport>>(emptyList())
    val reports: StateFlow<List<SafetyReport>> = _reports.asStateFlow()

    private val _config = MutableStateFlow(PlatformConfig())
    val config: StateFlow<PlatformConfig> = _config.asStateFlow()

    private val _declinedJobsByWorker = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val declinedJobsByWorker: StateFlow<Map<String, Set<String>>> = _declinedJobsByWorker.asStateFlow()

    fun setCurrentUser(user: UserProfile?) {
        _currentUser.value = user
        if (user != null) {
            _users.update { it + (user.id to user) }
        }
    }

    fun findOrCreateUserByPhone(phone: String, role: UserRole): UserProfile {
        val existing = _users.value.values.firstOrNull { it.phone == phone }
        if (existing != null) {
            val updated = if (existing.role != role && existing.role != UserRole.ADMIN) {
                existing.copy(role = role)
            } else {
                existing
            }
            setCurrentUser(updated)
            return updated
        }

        val matchingWorker = _workers.value.firstOrNull { it.phone == phone }
        val newUser = UserProfile(
            id = matchingWorker?.id ?: "user_${phone.takeLast(9)}",
            phone = phone,
            name = matchingWorker?.name ?: "",
            address = "",
            defaultAreaId = "kabulonga",
            role = if (matchingWorker != null) UserRole.WORKER else role
        )
        setCurrentUser(newUser)
        return newUser
    }

    fun updateCurrentUserProfile(name: String, address: String, defaultAreaId: String): UserProfile {
        val current = _currentUser.value ?: error("Not signed in")
        val updated = current.copy(name = name, address = address, defaultAreaId = defaultAreaId)
        setCurrentUser(updated)
        return updated
    }

    fun upsertWorker(worker: WorkerProfile) {
        _workers.update { list ->
            val filtered = list.filterNot { it.id == worker.id }
            listOf(worker) + filtered
        }
    }

    fun updateWorker(workerId: String, transform: (WorkerProfile) -> WorkerProfile) {
        _workers.update { list ->
            list.map { if (it.id == workerId) transform(it) else it }
        }
    }

    fun addJob(job: Job) {
        _jobs.update { listOf(job) + it }
    }

    fun updateJob(jobId: String, transform: (Job) -> Job): Job? {
        var result: Job? = null
        _jobs.update { list ->
            list.map {
                if (it.id == jobId) {
                    val updated = transform(it)
                    result = updated
                    updated
                } else {
                    it
                }
            }
        }
        return result
    }

    fun declineJob(workerId: String, jobId: String) {
        _declinedJobsByWorker.update { map ->
            val current = map[workerId].orEmpty()
            map + (workerId to (current + jobId))
        }
    }

    fun addReviewAndRecalculateWorker(review: Review) {
        _reviews.update { listOf(review) + it }
        val threshold = _config.value.autoSuspendBadRatingCount
        updateWorker(review.workerId) { worker ->
            val newCount = worker.ratingCount + 1
            val newAvg = (((worker.ratingAverage * worker.ratingCount) + review.rating) / newCount)
            val roundedAvg = kotlin.math.round(newAvg * 100.0) / 100.0
            val newLowCount = if (review.rating <= 2) worker.lowRatingCount + 1 else worker.lowRatingCount
            val shouldAutoSuspend = newLowCount >= threshold && worker.verificationStatus == WorkerVerificationStatus.VERIFIED
            worker.copy(
                ratingCount = newCount,
                ratingAverage = roundedAvg,
                lowRatingCount = newLowCount,
                verificationStatus = if (shouldAutoSuspend) WorkerVerificationStatus.SUSPENDED else worker.verificationStatus,
                isAvailable = if (shouldAutoSuspend) false else worker.isAvailable
            )
        }
    }

    fun addDispute(dispute: Dispute) {
        _disputes.update { listOf(dispute) + it }
    }

    fun resolveDispute(disputeId: String, note: String) {
        _disputes.update { list ->
            list.map {
                if (it.id == disputeId) {
                    it.copy(
                        status = DisputeStatus.RESOLVED,
                        resolutionNote = note,
                        resolvedAt = System.currentTimeMillis()
                    )
                } else {
                    it
                }
            }
        }
    }

    fun addReport(report: SafetyReport) {
        _reports.update { listOf(report) + it }
    }

    fun updateCommissionRate(newRate: Double): PlatformConfig {
        val clamped = newRate.coerceIn(
            CommissionCalculator.MIN_COMMISSION_RATE,
            CommissionCalculator.MAX_COMMISSION_RATE
        )
        val updated = _config.value.copy(
            commissionRate = clamped,
            updatedAt = System.currentTimeMillis()
        )
        _config.value = updated
        return updated
    }
}
