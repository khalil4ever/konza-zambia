package zm.konza.app.ui.customer

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import zm.konza.app.core.util.PhoneValidator
import zm.konza.app.data.local.PreferencesManager
import zm.konza.app.data.local.ThemePreference
import zm.konza.app.domain.model.*
import zm.konza.app.domain.repository.*
import java.util.UUID
import javax.inject.Inject

data class CustomerHomeUiState(
    val user: UserProfile? = null,
    val areas: List<LusakaArea> = emptyList(),
    val selectedArea: LusakaArea = LusakaArea("kabulonga", "Kabulonga"),
    val searchQuery: String = "",
    val featuredWorkers: List<WorkerProfile> = emptyList(),
    val activeJob: Job? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CustomerHomeViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val marketplaceRepository: MarketplaceRepository,
    private val jobRepository: JobRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val isRefreshing = MutableStateFlow(false)
    private val initialLoaded = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            delay(280)
            initialLoaded.value = true
        }
    }

    private val activeJobFlow: Flow<Job?> = authRepository.currentUser.flatMapLatest { user ->
        if (user == null) flowOf(null)
        else jobRepository.observeCustomerJobs(user.id).map { jobs ->
            jobs.firstOrNull { it.status.isActive }
        }
    }

    private val workersFlow: Flow<List<WorkerProfile>> = combine(
        preferencesManager.selectedAreaId,
        searchQuery
    ) { areaId, query -> areaId to query }.flatMapLatest { (areaId, query) ->
        marketplaceRepository.observeVerifiedWorkers(
            category = null,
            areaId = if (query.isBlank()) areaId else null,
            searchQuery = query
        )
    }

    val uiState: StateFlow<CustomerHomeUiState> = combine(
        authRepository.currentUser,
        marketplaceRepository.areas,
        preferencesManager.selectedAreaId,
        searchQuery,
        workersFlow,
        activeJobFlow,
        isRefreshing,
        initialLoaded
    ) { values ->
        val user = values[0] as UserProfile?
        @Suppress("UNCHECKED_CAST")
        val areas = values[1] as List<LusakaArea>
        val selectedAreaId = values[2] as String
        val query = values[3] as String
        @Suppress("UNCHECKED_CAST")
        val workers = values[4] as List<WorkerProfile>
        val activeJob = values[5] as Job?
        val refreshing = values[6] as Boolean
        val loaded = values[7] as Boolean

        val selectedArea = areas.firstOrNull { it.id == selectedAreaId }
            ?: areas.firstOrNull()
            ?: LusakaArea("kabulonga", "Kabulonga")

        CustomerHomeUiState(
            user = user,
            areas = areas,
            selectedArea = selectedArea,
            searchQuery = query,
            featuredWorkers = workers.take(6),
            activeJob = activeJob,
            isLoading = !loaded,
            isRefreshing = refreshing
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CustomerHomeUiState())

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun selectArea(areaId: String) {
        viewModelScope.launch {
            preferencesManager.setSelectedAreaId(areaId)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            isRefreshing.value = true
            marketplaceRepository.refresh()
            isRefreshing.value = false
        }
    }
}

enum class WorkerSortMode(val label: String) {
    TOP_RATED("Top rated"),
    LOWEST_PRICE("Lowest price"),
    MOST_JOBS("Most jobs")
}

data class WorkerDirectoryUiState(
    val selectedCategory: ServiceCategory? = null,
    val selectedAreaId: String? = null,
    val areas: List<LusakaArea> = emptyList(),
    val searchQuery: String = "",
    val sortMode: WorkerSortMode = WorkerSortMode.TOP_RATED,
    val workers: List<WorkerProfile> = emptyList(),
    val isRefreshing: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WorkerDirectoryViewModel @Inject constructor(
    private val marketplaceRepository: MarketplaceRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val selectedCategory = MutableStateFlow<ServiceCategory?>(null)
    private val selectedAreaId = MutableStateFlow<String?>(null)
    private val searchQuery = MutableStateFlow("")
    private val sortMode = MutableStateFlow(WorkerSortMode.TOP_RATED)
    private val isRefreshing = MutableStateFlow(false)

    private data class FilterParams(
        val category: ServiceCategory?,
        val areaId: String?,
        val query: String,
        val sort: WorkerSortMode
    )

    private val filterFlow = combine(
        selectedCategory,
        selectedAreaId,
        searchQuery,
        sortMode
    ) { cat, area, q, sort -> FilterParams(cat, area, q, sort) }

    private val workersFlow = filterFlow.flatMapLatest { f ->
        marketplaceRepository.observeVerifiedWorkers(
            category = f.category,
            areaId = f.areaId,
            searchQuery = f.query
        ).map { list ->
            when (f.sort) {
                WorkerSortMode.TOP_RATED -> list.sortedByDescending { it.ratingAverage }
                WorkerSortMode.LOWEST_PRICE -> list.sortedBy { it.startingPriceZmw }
                WorkerSortMode.MOST_JOBS -> list.sortedByDescending { it.jobsCompleted }
            }
        }
    }

    val uiState: StateFlow<WorkerDirectoryUiState> = combine(
        filterFlow,
        marketplaceRepository.areas,
        workersFlow,
        isRefreshing
    ) { filter, areas, workers, refreshing ->
        WorkerDirectoryUiState(
            selectedCategory = filter.category,
            selectedAreaId = filter.areaId,
            areas = areas,
            searchQuery = filter.query,
            sortMode = filter.sort,
            workers = workers,
            isRefreshing = refreshing
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkerDirectoryUiState())

    fun initializeFilters(categoryName: String?, initialQuery: String?) {
        val cat = categoryName?.let { runCatching { ServiceCategory.valueOf(it) }.getOrNull() }
        selectedCategory.value = cat
        if (!initialQuery.isNullOrBlank()) {
            searchQuery.value = initialQuery
        }
    }

    fun selectCategory(category: ServiceCategory?) {
        selectedCategory.value = category
    }

    fun selectArea(areaId: String?) {
        selectedAreaId.value = areaId
        if (areaId != null) {
            viewModelScope.launch { preferencesManager.setSelectedAreaId(areaId) }
        }
    }

    fun onSearchChanged(query: String) {
        searchQuery.value = query
    }

    fun selectSort(mode: WorkerSortMode) {
        sortMode.value = mode
    }

    fun refresh() {
        viewModelScope.launch {
            isRefreshing.value = true
            marketplaceRepository.refresh()
            isRefreshing.value = false
        }
    }
}

data class WorkerDetailUiState(
    val worker: WorkerProfile? = null,
    val reviews: List<Review> = emptyList(),
    val areas: List<LusakaArea> = emptyList(),
    val reportMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WorkerDetailViewModel @Inject constructor(
    private val marketplaceRepository: MarketplaceRepository,
    private val jobRepository: JobRepository
) : ViewModel() {

    private val workerIdFlow = MutableStateFlow("")
    private val reportMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<WorkerDetailUiState> = combine(
        workerIdFlow.flatMapLatest { id ->
            if (id.isBlank()) flowOf(null) else marketplaceRepository.observeWorkerById(id)
        },
        workerIdFlow.flatMapLatest { id ->
            if (id.isBlank()) flowOf(emptyList()) else marketplaceRepository.observeReviewsForWorker(id)
        },
        marketplaceRepository.areas,
        reportMessage
    ) { worker, reviews, areas, msg ->
        WorkerDetailUiState(worker = worker, reviews = reviews, areas = areas, reportMessage = msg)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkerDetailUiState())

    fun loadWorker(workerId: String) {
        workerIdFlow.value = workerId
    }

    fun reportWorker(worker: WorkerProfile, reason: String, details: String) {
        viewModelScope.launch {
            jobRepository.submitSafetyReport(
                jobId = null,
                reportedUserId = worker.id,
                reportedUserName = worker.name,
                reportedRole = UserRole.WORKER,
                reason = reason,
                details = details
            ).onSuccess {
                reportMessage.value = "Report received. Konza Trust & Safety will review ${worker.name}."
            }.onFailure { err ->
                reportMessage.value = err.message ?: "Could not send report."
            }
        }
    }

    fun clearMessage() {
        reportMessage.value = null
    }
}

data class JobRequestUiState(
    val user: UserProfile? = null,
    val selectedCategory: ServiceCategory = ServiceCategory.PLUMBER,
    val selectedWorker: WorkerProfile? = null,
    val isNearestDispatch: Boolean = true,
    val areas: List<LusakaArea> = emptyList(),
    val selectedAreaId: String = "kabulonga",
    val customerName: String = "",
    val customerAddress: String = "",
    val needsFirstTimeDetails: Boolean = true,
    val description: String = "",
    val estimatedBudgetInput: String = "250",
    val attachedPhotoUrls: List<String> = emptyList(),
    val isUploadingPhoto: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val createdJobId: String? = null
)

@HiltViewModel
class JobRequestViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val marketplaceRepository: MarketplaceRepository,
    private val jobRepository: JobRepository,
    private val storageRepository: StorageRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(JobRequestUiState())
    val uiState: StateFlow<JobRequestUiState> = _uiState.asStateFlow()

    private var initialized = false

    init {
        viewModelScope.launch {
            combine(
                authRepository.currentUser,
                marketplaceRepository.areas,
                preferencesManager.selectedAreaId
            ) { user, areas, areaId -> Triple(user, areas, areaId) }.collect { (user, areas, areaId) ->
                _uiState.update { current ->
                    val shouldPrefillName = current.customerName.isBlank() && !user?.name.isNullOrBlank()
                    val shouldPrefillAddr = current.customerAddress.isBlank() && !user?.address.isNullOrBlank()
                    current.copy(
                        user = user,
                        areas = areas,
                        selectedAreaId = if (current.areas.isEmpty()) areaId else current.selectedAreaId,
                        customerName = if (shouldPrefillName) user!!.name else current.customerName,
                        customerAddress = if (shouldPrefillAddr) user!!.address else current.customerAddress,
                        needsFirstTimeDetails = user?.hasCompletedCustomerDetails != true
                    )
                }
            }
        }
    }

    fun configureRequest(categoryName: String?, workerId: String?, nearest: Boolean) {
        if (initialized) return
        initialized = true

        val parsedCategory = categoryName?.let { runCatching { ServiceCategory.valueOf(it) }.getOrNull() }
        if (parsedCategory != null) {
            _uiState.update {
                it.copy(
                    selectedCategory = parsedCategory,
                    estimatedBudgetInput = parsedCategory.typicalStartZmw.toString(),
                    isNearestDispatch = nearest
                )
            }
        } else {
            _uiState.update { it.copy(isNearestDispatch = nearest) }
        }

        if (!workerId.isNullOrBlank()) {
            viewModelScope.launch {
                val worker = marketplaceRepository.observeWorkerById(workerId).first()
                if (worker != null) {
                    _uiState.update {
                        it.copy(
                            selectedWorker = worker,
                            isNearestDispatch = false,
                            selectedCategory = worker.trades.firstOrNull() ?: it.selectedCategory,
                            estimatedBudgetInput = worker.startingPriceZmw.toString()
                        )
                    }
                }
            }
        }
    }

    fun onCategorySelected(category: ServiceCategory) {
        _uiState.update {
            it.copy(
                selectedCategory = category,
                estimatedBudgetInput = it.selectedWorker?.startingPriceZmw?.toString()
                    ?: category.typicalStartZmw.toString(),
                errorMessage = null
            )
        }
    }

    fun onAreaSelected(areaId: String) {
        _uiState.update { it.copy(selectedAreaId = areaId, errorMessage = null) }
        viewModelScope.launch { preferencesManager.setSelectedAreaId(areaId) }
    }

    fun onCustomerNameChanged(value: String) {
        _uiState.update { it.copy(customerName = value, errorMessage = null) }
    }

    fun onCustomerAddressChanged(value: String) {
        _uiState.update { it.copy(customerAddress = value, errorMessage = null) }
    }

    fun onDescriptionChanged(value: String) {
        _uiState.update { it.copy(description = value, errorMessage = null) }
    }

    fun onBudgetChanged(value: String) {
        val digits = value.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(estimatedBudgetInput = digits, errorMessage = null) }
    }

    fun clearSelectedWorkerForNearest() {
        _uiState.update { it.copy(selectedWorker = null, isNearestDispatch = true) }
    }

    fun attachPhoto(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingPhoto = true, errorMessage = null) }
            val path = "jobs/draft_${UUID.randomUUID().toString().take(8)}/${System.currentTimeMillis()}.jpg"
            storageRepository.uploadCompressedImage(uri, path)
                .onSuccess { url ->
                    _uiState.update {
                        it.copy(
                            isUploadingPhoto = false,
                            attachedPhotoUrls = (it.attachedPhotoUrls + url).take(3)
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isUploadingPhoto = false, errorMessage = err.message ?: "Could not attach photo.")
                    }
                }
        }
    }

    fun removePhoto(url: String) {
        _uiState.update { it.copy(attachedPhotoUrls = it.attachedPhotoUrls - url) }
    }

    fun submitJobRequest() {
        val state = _uiState.value
        val currentUser = state.user ?: run {
            _uiState.update { it.copy(errorMessage = "Please sign in to request a worker.") }
            return
        }

        if (state.customerName.trim().length < 2) {
            _uiState.update { it.copy(errorMessage = "Please enter your name so the worker knows who to ask for.") }
            return
        }
        if (state.customerAddress.trim().length < 4) {
            _uiState.update { it.copy(errorMessage = "Enter your house/plot number or gate landmark.") }
            return
        }
        if (state.description.trim().length < 8) {
            _uiState.update { it.copy(errorMessage = "Describe what needs fixing (e.g. kitchen sink leaking under counter).") }
            return
        }

        val budget = state.estimatedBudgetInput.toIntOrNull() ?: state.selectedCategory.typicalStartZmw
        val area = state.areas.firstOrNull { it.id == state.selectedAreaId }
            ?: LusakaArea("kabulonga", "Kabulonga")

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }

            // Save name & address on first request (or whenever edited)
            val updatedUserResult = authRepository.updateCustomerProfile(
                name = state.customerName.trim(),
                address = state.customerAddress.trim(),
                defaultAreaId = area.id
            )
            val effectiveUser = updatedUserResult.getOrElse { err ->
                _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                return@launch
            }

            // If "Send me the nearest" is used, try matching nearest verified worker or broadcast open request
            val matchedWorker = if (state.selectedWorker != null) {
                state.selectedWorker
            } else if (state.isNearestDispatch) {
                marketplaceRepository.findNearestAvailableWorker(state.selectedCategory, area.id)
            } else {
                null
            }

            jobRepository.createJobRequest(
                customer = effectiveUser,
                category = state.selectedCategory,
                area = area,
                description = state.description,
                photoUrls = state.attachedPhotoUrls,
                estimatedPriceZmw = budget,
                specificWorker = matchedWorker,
                isNearestDispatch = state.isNearestDispatch
            ).onSuccess { job ->
                _uiState.update { it.copy(isSubmitting = false, createdJobId = job.id) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = err.message ?: "Could not create request.")
                }
            }
        }
    }
}

data class LiveJobUiState(
    val job: Job? = null,
    val platformConfig: PlatformConfig = PlatformConfig(),
    val isDemoMode: Boolean = true,
    val selectedPaymentMethod: PaymentMethod = PaymentMethod.AIRTEL_MONEY,
    val payerPhoneInput: String = "",
    val manualRefInput: String = "",
    val confirmWorkFixed: Boolean = false,
    val ratingInput: Int = 5,
    val reviewCommentInput: String = "",
    val isProcessing: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LiveJobViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val marketplaceRepository: MarketplaceRepository,
    private val jobRepository: JobRepository
) : ViewModel() {

    private val jobIdFlow = MutableStateFlow("")
    private val localState = MutableStateFlow(
        LiveJobUiState(isDemoMode = !authRepository.isLiveFirebaseMode)
    )

    val uiState: StateFlow<LiveJobUiState> = combine(
        jobIdFlow.flatMapLatest { id ->
            if (id.isBlank()) flowOf(null) else jobRepository.observeJobById(id)
        },
        marketplaceRepository.platformConfig,
        localState
    ) { job, config, local ->
        val prefilledPhone = if (local.payerPhoneInput.isBlank() && !job?.customerPhone.isNullOrBlank()) {
            job!!.customerPhone
        } else {
            local.payerPhoneInput
        }
        val autoMethod = PhoneValidator.detectMobileMoneyProvider(prefilledPhone) ?: local.selectedPaymentMethod
        local.copy(
            job = job,
            platformConfig = config,
            payerPhoneInput = prefilledPhone,
            selectedPaymentMethod = if (local.payerPhoneInput.isBlank()) autoMethod else local.selectedPaymentMethod
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LiveJobUiState())

    fun loadJob(jobId: String) {
        jobIdFlow.value = jobId
    }

    fun selectPaymentMethod(method: PaymentMethod) {
        localState.update { it.copy(selectedPaymentMethod = method, errorMessage = null) }
    }

    fun onPayerPhoneChanged(value: String) {
        val detected = PhoneValidator.detectMobileMoneyProvider(value)
        localState.update {
            it.copy(
                payerPhoneInput = value.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(16),
                selectedPaymentMethod = detected ?: it.selectedPaymentMethod,
                errorMessage = null
            )
        }
    }

    fun onManualRefChanged(value: String) {
        localState.update { it.copy(manualRefInput = value.take(24), errorMessage = null) }
    }

    fun onConfirmWorkFixedChanged(checked: Boolean) {
        localState.update { it.copy(confirmWorkFixed = checked, errorMessage = null) }
    }

    fun onRatingSelected(stars: Int) {
        localState.update { it.copy(ratingInput = stars.coerceIn(1, 5)) }
    }

    fun onReviewCommentChanged(comment: String) {
        localState.update { it.copy(reviewCommentInput = comment.take(300)) }
    }

    fun confirmAndPay(onSuccess: () -> Unit = {}) {
        val state = uiState.value
        val job = state.job ?: return
        if (!state.confirmWorkFixed) {
            localState.update {
                it.copy(errorMessage = "Please tick the box to confirm the work is fixed before paying.")
            }
            return
        }
        if (!PhoneValidator.isValidZambianPhone(state.payerPhoneInput)) {
            localState.update {
                it.copy(errorMessage = "Enter a valid Airtel Money or MTN MoMo number.")
            }
            return
        }

        viewModelScope.launch {
            localState.update { it.copy(isProcessing = true, errorMessage = null) }
            jobRepository.confirmAndPayJob(
                jobId = job.id,
                method = state.selectedPaymentMethod,
                payerMobileMoneyNumber = state.payerPhoneInput,
                manualTransactionRef = state.manualRefInput.takeIf { it.isNotBlank() }
            ).onSuccess { paid ->
                localState.update {
                    it.copy(
                        isProcessing = false,
                        feedbackMessage = "Payment confirmed (${paid.paymentReference}). Worker payout K ${paid.workerPayoutZmw} scheduled!"
                    )
                }
                onSuccess()
            }.onFailure { err ->
                localState.update {
                    it.copy(isProcessing = false, errorMessage = err.message ?: "Payment failed.")
                }
            }
        }
    }

    fun submitReview() {
        val state = uiState.value
        val job = state.job ?: return
        viewModelScope.launch {
            localState.update { it.copy(isProcessing = true, errorMessage = null) }
            jobRepository.submitReview(
                jobId = job.id,
                rating = state.ratingInput,
                comment = state.reviewCommentInput
            ).onSuccess {
                localState.update {
                    it.copy(isProcessing = false, feedbackMessage = "Thank you! Your ${state.ratingInput}-star review was posted.")
                }
            }.onFailure { err ->
                localState.update {
                    it.copy(isProcessing = false, errorMessage = err.message ?: "Could not submit review.")
                }
            }
        }
    }

    fun openDispute(reason: String, details: String) {
        val job = uiState.value.job ?: return
        viewModelScope.launch {
            localState.update { it.copy(isProcessing = true, errorMessage = null) }
            jobRepository.openDispute(job.id, reason, details)
                .onSuccess {
                    localState.update {
                        it.copy(
                            isProcessing = false,
                            feedbackMessage = "Dispute opened. Payment is held safely while Konza support resolves this."
                        )
                    }
                }
                .onFailure { err ->
                    localState.update {
                        it.copy(isProcessing = false, errorMessage = err.message ?: "Could not open dispute.")
                    }
                }
        }
    }

    fun reportWorker(reason: String, details: String) {
        val job = uiState.value.job ?: return
        val wid = job.workerId ?: return
        viewModelScope.launch {
            jobRepository.submitSafetyReport(
                jobId = job.id,
                reportedUserId = wid,
                reportedUserName = job.workerName ?: "Worker",
                reportedRole = UserRole.WORKER,
                reason = reason,
                details = details
            ).onSuccess {
                localState.update {
                    it.copy(feedbackMessage = "Safety report submitted to Konza Trust & Safety.")
                }
            }.onFailure { err ->
                localState.update { it.copy(errorMessage = err.message) }
            }
        }
    }

    /**
     * In demo mode, allows testing the full live worker progression right from the customer tracking view.
     */
    fun advanceDemoWorkerStep() {
        val job = uiState.value.job ?: return
        if (!uiState.value.isDemoMode) return
        val next = when (job.status) {
            JobStatus.REQUESTED -> JobStatus.ACCEPTED
            JobStatus.ACCEPTED -> JobStatus.ON_THE_WAY
            JobStatus.ON_THE_WAY -> JobStatus.IN_PROGRESS
            JobStatus.IN_PROGRESS -> JobStatus.DONE
            else -> return
        }
        viewModelScope.launch {
            if (next == JobStatus.ACCEPTED && job.workerId == null) {
                val candidate = marketplaceRepository.findNearestAvailableWorker(job.category, job.areaId)
                if (candidate != null) {
                    jobRepository.acceptJob(job.id, candidate)
                    return@launch
                }
            }
            jobRepository.updateJobStatus(job.id, next, job.payableAmountZmw)
        }
    }

    fun clearFeedback() {
        localState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }
}

data class CustomerHistoryUiState(
    val jobs: List<Job> = emptyList(),
    val isRefreshing: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CustomerHistoryViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val jobRepository: JobRepository,
    private val marketplaceRepository: MarketplaceRepository
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)

    val uiState: StateFlow<CustomerHistoryUiState> = combine(
        authRepository.currentUser.flatMapLatest { user ->
            if (user == null) flowOf(emptyList()) else jobRepository.observeCustomerJobs(user.id)
        },
        isRefreshing
    ) { jobs, refreshing ->
        CustomerHistoryUiState(jobs = jobs, isRefreshing = refreshing)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CustomerHistoryUiState())

    fun refresh() {
        viewModelScope.launch {
            isRefreshing.value = true
            marketplaceRepository.refresh()
            isRefreshing.value = false
        }
    }
}

data class CustomerProfileUiState(
    val user: UserProfile? = null,
    val areas: List<LusakaArea> = emptyList(),
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val isDemoMode: Boolean = true,
    val message: String? = null
)

@HiltViewModel
class CustomerProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val marketplaceRepository: MarketplaceRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<CustomerProfileUiState> = combine(
        authRepository.currentUser,
        marketplaceRepository.areas,
        preferencesManager.themePreference,
        message
    ) { user, areas, theme, msg ->
        CustomerProfileUiState(
            user = user,
            areas = areas,
            themePreference = theme,
            isDemoMode = !authRepository.isLiveFirebaseMode,
            message = msg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CustomerProfileUiState())

    fun updateProfile(name: String, address: String, areaId: String) {
        viewModelScope.launch {
            authRepository.updateCustomerProfile(name, address, areaId)
                .onSuccess { message.value = "Profile saved." }
                .onFailure { message.value = it.message ?: "Could not save profile." }
        }
    }

    fun setTheme(theme: ThemePreference) {
        viewModelScope.launch { preferencesManager.setThemePreference(theme) }
    }

    fun switchDemoRole(role: UserRole) {
        viewModelScope.launch { authRepository.quickDemoLogin(role) }
    }

    fun signOut() {
        viewModelScope.launch { authRepository.signOut() }
    }

    fun clearMessage() {
        message.value = null
    }
}
