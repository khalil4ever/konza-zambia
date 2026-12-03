package zm.konza.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await
import zm.konza.app.core.util.CommissionCalculator
import zm.konza.app.data.local.FirebaseConfigHelper
import zm.konza.app.data.local.KonzaDemoStore
import zm.konza.app.data.remote.FirebaseMappers.toDispute
import zm.konza.app.data.remote.FirebaseMappers.toJob
import zm.konza.app.data.remote.FirebaseMappers.toWorkerProfile
import zm.konza.app.domain.model.*
import zm.konza.app.domain.repository.AdminRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AdminRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val configHelper: FirebaseConfigHelper,
    private val demoStore: KonzaDemoStore
) : AdminRepository {

    override val allWorkers: Flow<List<WorkerProfile>> = if (configHelper.isLiveFirebaseConfigured) {
        callbackFlow {
            val reg = firestore.collection("workers")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snap, _ ->
                    trySend(snap?.documents?.mapNotNull { it.toWorkerProfile() }.orEmpty())
                }
            awaitClose { reg.remove() }
        }
    } else {
        demoStore.workers
    }

    override val allJobs: Flow<List<Job>> = if (configHelper.isLiveFirebaseConfigured) {
        callbackFlow {
            val reg = firestore.collection("jobs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snap, _ ->
                    trySend(snap?.documents?.mapNotNull { it.toJob() }.orEmpty())
                }
            awaitClose { reg.remove() }
        }
    } else {
        demoStore.jobs
    }

    override val allDisputes: Flow<List<Dispute>> = if (configHelper.isLiveFirebaseConfigured) {
        callbackFlow {
            val reg = firestore.collection("disputes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snap, _ ->
                    trySend(snap?.documents?.mapNotNull { it.toDispute() }.orEmpty())
                }
            awaitClose { reg.remove() }
        }
    } else {
        demoStore.disputes
    }

    override val allReports: Flow<List<SafetyReport>> = demoStore.reports

    override val adminStats: Flow<AdminStats> = combine(allWorkers, allJobs, allDisputes) { workers, jobs, disputes ->
        val paidJobs = jobs.filter { it.status == JobStatus.PAID }
        AdminStats(
            totalJobs = jobs.size,
            completedPaidJobs = paidJobs.size,
            activeJobs = jobs.count { it.status.isActive },
            grossRevenueZmw = paidJobs.sumOf { it.payableAmountZmw },
            commissionEarnedZmw = paidJobs.sumOf { it.commissionAmountZmw },
            workerPayoutsZmw = paidJobs.sumOf { it.workerPayoutZmw },
            verifiedWorkers = workers.count { it.verificationStatus == WorkerVerificationStatus.VERIFIED },
            pendingWorkers = workers.count { it.verificationStatus == WorkerVerificationStatus.PENDING },
            openDisputes = disputes.count { it.status == DisputeStatus.OPEN }
        )
    }

    override suspend fun updateWorkerStatus(workerId: String, status: WorkerVerificationStatus): Result<Unit> = runCatching {
        val isAvailable = status == WorkerVerificationStatus.VERIFIED
        if (configHelper.isLiveFirebaseConfigured) {
            firestore.collection("workers").document(workerId).update(
                mapOf("verificationStatus" to status.name, "isAvailable" to isAvailable)
            ).await()
        }
        demoStore.updateWorker(workerId) {
            it.copy(
                verificationStatus = status,
                isAvailable = if (status == WorkerVerificationStatus.VERIFIED) true else false
            )
        }
    }

    override suspend fun updateCommissionRate(newRate: Double): Result<PlatformConfig> = runCatching {
        require(newRate in CommissionCalculator.MIN_COMMISSION_RATE..CommissionCalculator.MAX_COMMISSION_RATE) {
            "Commission rate must be between 0% and 30%."
        }
        if (configHelper.isLiveFirebaseConfigured) {
            firestore.document("config/platform").set(
                mapOf(
                    "commissionRate" to newRate,
                    "updatedAt" to System.currentTimeMillis()
                ),
                com.google.firebase.firestore.SetOptions.merge()
            ).await()
        }
        demoStore.updateCommissionRate(newRate)
    }

    override suspend fun resolveDispute(disputeId: String, resolutionNote: String): Result<Unit> = runCatching {
        val note = resolutionNote.trim().ifBlank { "Reviewed and resolved by Konza Ops." }
        val now = System.currentTimeMillis()
        if (configHelper.isLiveFirebaseConfigured) {
            firestore.collection("disputes").document(disputeId).update(
                mapOf(
                    "status" to DisputeStatus.RESOLVED.name,
                    "resolutionNote" to note,
                    "resolvedAt" to now
                )
            ).await()
        }
        demoStore.resolveDispute(disputeId, note)
    }

    override suspend fun refresh() {
        delay(300)
    }
}
