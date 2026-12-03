package zm.konza.app.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import zm.konza.app.domain.model.*
import zm.konza.app.domain.repository.AdminRepository
import zm.konza.app.domain.repository.AuthRepository
import zm.konza.app.domain.repository.MarketplaceRepository
import javax.inject.Inject

data class AdminDashboardUiState(
    val user: UserProfile? = null,
    val isAuthorizedAdmin: Boolean = false,
    val stats: AdminStats = AdminStats(),
    val workers: List<WorkerProfile> = emptyList(),
    val jobs: List<Job> = emptyList(),
    val disputes: List<Dispute> = emptyList(),
    val reports: List<SafetyReport> = emptyList(),
    val platformConfig: PlatformConfig = PlatformConfig(),
    val isDemoMode: Boolean = true,
    val isRefreshing: Boolean = false,
    val feedbackMessage: String? = null
)

@HiltViewModel
class AdminViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val adminRepository: AdminRepository,
    private val marketplaceRepository: MarketplaceRepository
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    private val feedbackMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AdminDashboardUiState> = combine(
        authRepository.currentUser,
        adminRepository.adminStats,
        adminRepository.allWorkers,
        adminRepository.allJobs,
        adminRepository.allDisputes,
        adminRepository.allReports,
        marketplaceRepository.platformConfig,
        isRefreshing,
        feedbackMessage
    ) { values ->
        val user = values[0] as UserProfile?
        val stats = values[1] as AdminStats
        @Suppress("UNCHECKED_CAST")
        val workers = values[2] as List<WorkerProfile>
        @Suppress("UNCHECKED_CAST")
        val jobs = values[3] as List<Job>
        @Suppress("UNCHECKED_CAST")
        val disputes = values[4] as List<Dispute>
        @Suppress("UNCHECKED_CAST")
        val reports = values[5] as List<SafetyReport>
        val config = values[6] as PlatformConfig
        val refreshing = values[7] as Boolean
        val msg = values[8] as String?

        AdminDashboardUiState(
            user = user,
            isAuthorizedAdmin = user?.role == UserRole.ADMIN,
            stats = stats,
            workers = workers,
            jobs = jobs,
            disputes = disputes,
            reports = reports,
            platformConfig = config,
            isDemoMode = !authRepository.isLiveFirebaseMode,
            isRefreshing = refreshing,
            feedbackMessage = msg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AdminDashboardUiState())

    fun updateWorkerStatus(workerId: String, workerName: String, status: WorkerVerificationStatus) {
        if (!uiState.value.isAuthorizedAdmin) return
        viewModelScope.launch {
            adminRepository.updateWorkerStatus(workerId, status)
                .onSuccess {
                    feedbackMessage.value = "$workerName marked as ${status.name}."
                }
                .onFailure { err ->
                    feedbackMessage.value = err.message ?: "Could not update worker."
                }
        }
    }

    fun updateCommissionRate(percent: Int) {
        if (!uiState.value.isAuthorizedAdmin) return
        viewModelScope.launch {
            val rate = (percent.coerceIn(0, 30)) / 100.0
            adminRepository.updateCommissionRate(rate)
                .onSuccess {
                    feedbackMessage.value = "Platform commission updated to ${it.commissionPercent}%."
                }
                .onFailure { err ->
                    feedbackMessage.value = err.message ?: "Failed to update commission."
                }
        }
    }

    fun resolveDispute(disputeId: String, resolutionNote: String) {
        if (!uiState.value.isAuthorizedAdmin) return
        viewModelScope.launch {
            adminRepository.resolveDispute(disputeId, resolutionNote)
                .onSuccess {
                    feedbackMessage.value = "Dispute marked Resolved."
                }
                .onFailure { err ->
                    feedbackMessage.value = err.message ?: "Could not resolve dispute."
                }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            isRefreshing.value = true
            adminRepository.refresh()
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
