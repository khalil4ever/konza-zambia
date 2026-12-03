package zm.konza.app.domain.repository

import android.app.Activity
import android.net.Uri
import kotlinx.coroutines.flow.Flow
import zm.konza.app.domain.model.*

sealed interface OtpStartResult {
    data class CodeSent(val verificationId: String, val isDemoMode: Boolean, val hintCode: String? = null) : OtpStartResult
    data class AutoVerified(val user: UserProfile) : OtpStartResult
    data class Error(val message: String) : OtpStartResult
}

interface AuthRepository {
    val currentUser: Flow<UserProfile?>
    val isLiveFirebaseMode: Boolean

    suspend fun startPhoneVerification(
        phoneNumber: String,
        intendedRole: UserRole,
        activity: Activity?
    ): OtpStartResult

    suspend fun verifyOtpCode(
        verificationId: String,
        smsCode: String,
        phoneNumber: String,
        intendedRole: UserRole
    ): Result<UserProfile>

    suspend fun quickDemoLogin(role: UserRole): Result<UserProfile>
    suspend fun updateCustomerProfile(name: String, address: String, defaultAreaId: String): Result<UserProfile>
    suspend fun updateFcmToken(token: String)
    suspend fun signOut()
}

interface MarketplaceRepository {
    val areas: Flow<List<LusakaArea>>
    val platformConfig: Flow<PlatformConfig>

    fun observeVerifiedWorkers(
        category: ServiceCategory? = null,
        areaId: String? = null,
        searchQuery: String = ""
    ): Flow<List<WorkerProfile>>

    fun observeWorkerById(workerId: String): Flow<WorkerProfile?>
    fun observeReviewsForWorker(workerId: String): Flow<List<Review>>
    suspend fun findNearestAvailableWorker(category: ServiceCategory, areaId: String): WorkerProfile?

    suspend fun registerWorker(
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
    ): Result<WorkerProfile>

    suspend fun setWorkerAvailability(workerId: String, isAvailable: Boolean): Result<Unit>
    suspend fun refresh()
}

interface JobRepository {
    fun observeCustomerJobs(customerId: String): Flow<List<Job>>
    fun observeWorkerJobs(workerId: String): Flow<List<Job>>
    fun observeOpenJobRequestsForWorker(worker: WorkerProfile): Flow<List<Job>>
    fun observeJobById(jobId: String): Flow<Job?>

    suspend fun createJobRequest(
        customer: UserProfile,
        category: ServiceCategory,
        area: LusakaArea,
        description: String,
        photoUrls: List<String>,
        estimatedPriceZmw: Int,
        specificWorker: WorkerProfile? = null,
        isNearestDispatch: Boolean = false
    ): Result<Job>

    suspend fun acceptJob(jobId: String, worker: WorkerProfile): Result<Job>
    suspend fun declineJob(jobId: String, workerId: String): Result<Unit>
    suspend fun updateJobStatus(jobId: String, newStatus: JobStatus, finalPriceZmw: Int? = null): Result<Job>

    suspend fun confirmAndPayJob(
        jobId: String,
        method: PaymentMethod,
        payerMobileMoneyNumber: String,
        manualTransactionRef: String? = null
    ): Result<Job>

    suspend fun submitReview(jobId: String, rating: Int, comment: String): Result<Review>
    suspend fun openDispute(jobId: String, reason: String, details: String): Result<Dispute>
    suspend fun submitSafetyReport(
        jobId: String?,
        reportedUserId: String,
        reportedUserName: String,
        reportedRole: UserRole,
        reason: String,
        details: String
    ): Result<SafetyReport>
}

interface AdminRepository {
    val allWorkers: Flow<List<WorkerProfile>>
    val allJobs: Flow<List<Job>>
    val allDisputes: Flow<List<Dispute>>
    val allReports: Flow<List<SafetyReport>>
    val adminStats: Flow<AdminStats>

    suspend fun updateWorkerStatus(workerId: String, status: WorkerVerificationStatus): Result<Unit>
    suspend fun updateCommissionRate(newRate: Double): Result<PlatformConfig>
    suspend fun resolveDispute(disputeId: String, resolutionNote: String): Result<Unit>
    suspend fun refresh()
}

interface StorageRepository {
    suspend fun uploadCompressedImage(uri: Uri, storagePath: String): Result<String>
}
