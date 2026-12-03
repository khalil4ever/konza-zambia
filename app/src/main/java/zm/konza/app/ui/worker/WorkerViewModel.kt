package zm.konza.app.ui.worker

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import zm.konza.app.domain.model.*
import zm.konza.app.domain.repository.*
import java.util.UUID
import javax.inject.Inject

data class WorkerDashboardUiState(
    val user: UserProfile? = null,
    val worker: WorkerProfile? = null,
    val inboxRequests: List<Job> = emptyList(),
    val activeJobs: List<Job> = emptyList(),
    val paidJobs: List<Job> = emptyList(),
    val reviews: List<Review> = emptyList(),
    val areas: List<LusakaArea> = emptyList(),
    val platformConfig: PlatformConfig = PlatformConfig(),
    val isDemoMode: Boolean = true,
    val isRefreshing: Boolean = false,
    val feedbackMessage: String? = null
) {
    val totalGrossZmw: Int get() = paidJobs.sumOf { it.payableAmountZmw }
    val totalCommissionZmw: Int get() = paidJobs.sumOf { it.commissionAmountZmw }
    val totalNetPayoutZmw: Int get() = paidJobs.sumOf { it.workerPayoutZmw }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WorkerViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val marketplaceRepository: MarketplaceRepository,
    private val jobRepository: JobRepository,
    private val storageRepository: StorageRepository
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    private val feedbackMessage = MutableStateFlow<String?>(null)

    private val workerProfileFlow: Flow<WorkerProfile?> = authRepository.currentUser.flatMapLatest { user ->
        if (user == null) flowOf(null) else marketplaceRepository.observeWorkerById(user.id)
    }

    private val inboxFlow: Flow<List<Job>> = workerProfileFlow.flatMapLatest { worker ->
        if (worker == null) flowOf(emptyList()) else jobRepository.observeOpenJobRequestsForWorker(worker)
    }

    private val workerJobsFlow: Flow<List<Job>> = authRepository.currentUser.flatMapLatest { user ->
        if (user == null) flowOf(emptyList()) else jobRepository.observeWorkerJobs(user.id)
    }

    private val reviewsFlow: Flow<List<Review>> = authRepository.currentUser.flatMapLatest { user ->
        if (user == null) flowOf(emptyList()) else marketplaceRepository.observeReviewsForWorker(user.id)
    }

    val uiState: StateFlow<WorkerDashboardUiState> = combine(
        authRepository.currentUser,
        workerProfileFlow,
        inboxFlow,
        workerJobsFlow,
        reviewsFlow,
        marketplaceRepository.areas,
        marketplaceRepository.platformConfig,
        isRefreshing,
        feedbackMessage
    ) { values ->
        val user = values[0] as UserProfile?
        val worker = values[1] as WorkerProfile?
        @Suppress("UNCHECKED_CAST")
        val inbox = values[2] as List<Job>
        @Suppress("UNCHECKED_CAST")
        val allWorkerJobs = values[3] as List<Job>
        @Suppress("UNCHECKED_CAST")
        val reviews = values[4] as List<Review>
        @Suppress("UNCHECKED_CAST")
        val areas = values[5] as List<LusakaArea>
        val config = values[6] as PlatformConfig
        val refreshing = values[7] as Boolean
        val msg = values[8] as String?

        WorkerDashboardUiState(
            user = user,
            worker = worker,
            inboxRequests = inbox,
            activeJobs = allWorkerJobs.filter { it.status in listOf(JobStatus.ACCEPTED, JobStatus.ON_THE_WAY, JobStatus.IN_PROGRESS, JobStatus.DONE, JobStatus.DISPUTED) },
            paidJobs = allWorkerJobs.filter { it.status == JobStatus.PAID },
            reviews = reviews,
            areas = areas,
            platformConfig = config,
            isDemoMode = !authRepository.isLiveFirebaseMode,
            isRefreshing = refreshing,
            feedbackMessage = msg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkerDashboardUiState())

    fun toggleAvailability(available: Boolean) {
        val worker = uiState.value.worker ?: return
        viewModelScope.launch {
            marketplaceRepository.setWorkerAvailability(worker.id, available)
                .onSuccess {
                    feedbackMessage.value = if (available) "You are now Online for Lusaka jobs." else "You are Offline."
                }
                .onFailure { err -> feedbackMessage.value = err.message }
        }
    }

    fun acceptJob(jobId: String) {
        val worker = uiState.value.worker ?: return
        viewModelScope.launch {
            jobRepository.acceptJob(jobId, worker)
                .onSuccess { feedbackMessage.value = "Job accepted! Head over and tap 'On the way'." }
                .onFailure { err -> feedbackMessage.value = err.message ?: "Could not accept job." }
        }
    }

    fun declineJob(jobId: String) {
        val worker = uiState.value.worker ?: return
        viewModelScope.launch {
            jobRepository.declineJob(jobId, worker.id)
                .onSuccess { feedbackMessage.value = "Request declined and returned to nearby pros." }
        }
    }

    fun advanceJobStatus(jobId: String, nextStatus: JobStatus, finalPriceZmw: Int? = null) {
        viewModelScope.launch {
            jobRepository.updateJobStatus(jobId, nextStatus, finalPriceZmw)
                .onSuccess {
                    feedbackMessage.value = when (nextStatus) {
                        JobStatus.ON_THE_WAY -> "Customer notified that you're on the way."
                        JobStatus.IN_PROGRESS -> "Job marked In Progress."
                        JobStatus.DONE -> "Marked Done! Waiting for customer to confirm and pay via mobile money."
                        else -> "Status updated."
                    }
                }
                .onFailure { err -> feedbackMessage.value = err.message }
        }
    }

    fun reportCustomer(job: Job, reason: String, details: String) {
        viewModelScope.launch {
            jobRepository.submitSafetyReport(
                jobId = job.id,
                reportedUserId = job.customerId,
                reportedUserName = job.customerName,
                reportedRole = UserRole.CUSTOMER,
                reason = reason,
                details = details
            ).onSuccess {
                feedbackMessage.value = "Customer report sent to Konza Trust & Safety."
            }.onFailure { err -> feedbackMessage.value = err.message }
        }
    }

    fun uploadImage(uri: Uri, folder: String, onUploaded: (String) -> Unit) {
        val uid = uiState.value.user?.id ?: "anon"
        viewModelScope.launch {
            val path = "workers/$uid/$folder/${UUID.randomUUID().toString().take(8)}.jpg"
            storageRepository.uploadCompressedImage(uri, path)
                .onSuccess(onUploaded)
                .onFailure { err -> feedbackMessage.value = err.message ?: "Upload failed." }
        }
    }

    fun registerWorker(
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
        mobileMoneyNumber: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            marketplaceRepository.registerWorker(
                name = name,
                phone = phone,
                photoUrl = photoUrl,
                nrcPhotoUrl = nrcPhotoUrl,
                trades = trades,
                workingAreaIds = workingAreaIds,
                pastJobPhotos = pastJobPhotos,
                startingPriceZmw = startingPriceZmw,
                bio = bio,
                mobileMoneyProvider = mobileMoneyProvider,
                mobileMoneyNumber = mobileMoneyNumber
            ).onSuccess {
                feedbackMessage.value = "Application submitted! Status is Pending until Konza Admin approves your NRC."
                onSuccess()
            }.onFailure { err ->
                feedbackMessage.value = err.message ?: "Could not complete registration."
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            isRefreshing.value = true
            marketplaceRepository.refresh()
            isRefreshing.value = false
        }
    }

    fun switchDemoRole(role: UserRole) {
        viewModelScope.launch { authRepository.quickDemoLogin(role) }
    }

    fun signOut() {
        viewModelScope.launch { authRepository.signOut() }
    }

    fun clearFeedback() {
        feedbackMessage.value = null
    }
}
