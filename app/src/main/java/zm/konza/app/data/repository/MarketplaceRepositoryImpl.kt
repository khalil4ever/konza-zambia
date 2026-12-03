package zm.konza.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import zm.konza.app.core.util.PhoneValidator
import zm.konza.app.data.local.FirebaseConfigHelper
import zm.konza.app.data.local.KonzaDemoStore
import zm.konza.app.data.remote.FirebaseMappers.toKycFirestoreMap
import zm.konza.app.data.remote.FirebaseMappers.toPublicFirestoreMap
import zm.konza.app.data.remote.FirebaseMappers.toReview
import zm.konza.app.data.remote.FirebaseMappers.toWorkerProfile
import zm.konza.app.domain.model.*
import zm.konza.app.domain.repository.MarketplaceRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MarketplaceRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val configHelper: FirebaseConfigHelper,
    private val demoStore: KonzaDemoStore
) : MarketplaceRepository {

    override val areas: Flow<List<LusakaArea>> = demoStore.areas

    override val platformConfig: Flow<PlatformConfig> = if (configHelper.isLiveFirebaseConfigured) {
        callbackFlow {
            val registration = firestore.document("config/platform")
                .addSnapshotListener { snap, _ ->
                    val rate = snap?.getDouble("commissionRate") ?: 0.12
                    val threshold = (snap?.getLong("autoSuspendBadRatingCount") ?: 3L).toInt()
                    val wa = snap?.getString("supportWhatsAppNumber") ?: "+260971000200"
                    trySend(PlatformConfig(rate, threshold, wa))
                }
            awaitClose { registration.remove() }
        }
    } else {
        demoStore.config
    }

    override fun observeVerifiedWorkers(
        category: ServiceCategory?,
        areaId: String?,
        searchQuery: String
    ): Flow<List<WorkerProfile>> {
        val baseFlow: Flow<List<WorkerProfile>> = if (configHelper.isLiveFirebaseConfigured) {
            callbackFlow {
                val reg = firestore.collection("workers")
                    .whereEqualTo("verificationStatus", WorkerVerificationStatus.VERIFIED.name)
                    .orderBy("ratingAverage", Query.Direction.DESCENDING)
                    .addSnapshotListener { snapshot, _ ->
                        val items = snapshot?.documents?.mapNotNull { it.toWorkerProfile() }.orEmpty()
                        trySend(items)
                    }
                awaitClose { reg.remove() }
            }
        } else {
            demoStore.workers
        }

        val query = searchQuery.trim().lowercase()
        return baseFlow.map { workers ->
            workers.filter { worker ->
                // Core safety rule: ONLY VERIFIED workers are ever visible to customers!
                worker.verificationStatus == WorkerVerificationStatus.VERIFIED &&
                    (category == null || category in worker.trades) &&
                    (areaId.isNullOrBlank() || worker.workingAreaIds.isEmpty() || areaId in worker.workingAreaIds) &&
                    (query.isEmpty() ||
                        worker.name.lowercase().contains(query) ||
                        worker.bio.lowercase().contains(query) ||
                        worker.trades.any { it.displayName.lowercase().contains(query) })
            }.sortedWith(
                compareByDescending<WorkerProfile> { it.isAvailable }
                    .thenByDescending { it.ratingAverage }
                    .thenByDescending { it.jobsCompleted }
            )
        }
    }

    override fun observeWorkerById(workerId: String): Flow<WorkerProfile?> {
        return if (configHelper.isLiveFirebaseConfigured) {
            callbackFlow {
                val reg = firestore.collection("workers").document(workerId)
                    .addSnapshotListener { snap, _ ->
                        trySend(snap?.toWorkerProfile())
                    }
                awaitClose { reg.remove() }
            }
        } else {
            demoStore.workers.map { list -> list.firstOrNull { it.id == workerId } }
        }
    }

    override fun observeReviewsForWorker(workerId: String): Flow<List<Review>> {
        return if (configHelper.isLiveFirebaseConfigured) {
            callbackFlow {
                val reg = firestore.collection("reviews")
                    .whereEqualTo("workerId", workerId)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .addSnapshotListener { snap, _ ->
                        trySend(snap?.documents?.mapNotNull { it.toReview() }.orEmpty())
                    }
                awaitClose { reg.remove() }
            }
        } else {
            demoStore.reviews.map { list ->
                list.filter { it.workerId == workerId }.sortedByDescending { it.createdAt }
            }
        }
    }

    override suspend fun findNearestAvailableWorker(
        category: ServiceCategory,
        areaId: String
    ): WorkerProfile? {
        val candidates = observeVerifiedWorkers(category = category, areaId = areaId).first()
        return candidates.firstOrNull { it.isAvailable }
            ?: observeVerifiedWorkers(category = category, areaId = null).first().firstOrNull { it.isAvailable }
    }

    override suspend fun registerWorker(
        name: String,
        phone: String,
        photoUrl: String,
        nrcPhotoUrl: String,
        trades: List<ServiceCategory>,
        workingAreaIds: List<String>,
        pastJobPhotos: List<String>,
        startingPriceZmw: Int,
        bio: String,
        mobileMoneyProvider: PaymentMethod,
        mobileMoneyNumber: String
    ): Result<WorkerProfile> = runCatching {
        val cleanName = name.trim()
        require(cleanName.length >= 2) { "Enter your full name." }
        val normPhone = PhoneValidator.normalizeZambianPhone(phone)
            ?: error("Enter a valid Zambian phone number.")
        val normMoMo = PhoneValidator.normalizeZambianPhone(mobileMoneyNumber)
            ?: error("Enter a valid Airtel Money or MTN MoMo number for payouts.")
        require(trades.isNotEmpty()) { "Select at least one trade." }
        require(workingAreaIds.isNotEmpty()) { "Select at least one working area in Lusaka." }
        require(nrcPhotoUrl.isNotBlank()) { "Please upload a clear photo of your Zambian NRC." }
        require(startingPriceZmw >= 50) { "Starting price must be at least K 50." }

        val currentUser = demoStore.currentUser.value
            ?: error("Please sign in first.")

        val worker = WorkerProfile(
            id = currentUser.id,
            userId = currentUser.id,
            name = cleanName,
            phone = normPhone,
            photoUrl = photoUrl,
            nrcPhotoUrl = nrcPhotoUrl,
            trades = trades,
            workingAreaIds = workingAreaIds,
            pastJobPhotos = pastJobPhotos,
            startingPriceZmw = startingPriceZmw,
            bio = bio.trim().ifBlank { "Verified Lusaka ${trades.first().displayName.lowercase()} available on Konza." },
            verificationStatus = WorkerVerificationStatus.PENDING, // Always starts Pending until Admin approves!
            isAvailable = false,
            ratingAverage = 0.0,
            ratingCount = 0,
            jobsCompleted = 0,
            mobileMoneyProvider = mobileMoneyProvider,
            mobileMoneyNumber = normMoMo,
            createdAt = System.currentTimeMillis()
        )

        if (configHelper.isLiveFirebaseConfigured) {
            firestore.collection("workers").document(worker.id).set(worker.toPublicFirestoreMap()).await()
            firestore.collection("worker_kyc").document(worker.id).set(worker.toKycFirestoreMap()).await()
            firestore.collection("users").document(currentUser.id)
                .update(mapOf("name" to cleanName, "role" to UserRole.WORKER.name)).await()
        }

        demoStore.upsertWorker(worker)
        demoStore.setCurrentUser(currentUser.copy(name = cleanName, role = UserRole.WORKER))
        worker
    }

    override suspend fun setWorkerAvailability(workerId: String, isAvailable: Boolean): Result<Unit> = runCatching {
        if (configHelper.isLiveFirebaseConfigured) {
            firestore.collection("workers").document(workerId)
                .update("isAvailable", isAvailable).await()
        }
        demoStore.updateWorker(workerId) { it.copy(isAvailable = isAvailable) }
    }

    override suspend fun refresh() {
        delay(300)
    }
}
