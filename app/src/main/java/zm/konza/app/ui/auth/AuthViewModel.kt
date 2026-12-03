package zm.konza.app.ui.auth

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zm.konza.app.core.util.PhoneValidator
import zm.konza.app.domain.model.UserRole
import zm.konza.app.domain.repository.AuthRepository
import zm.konza.app.domain.repository.OtpStartResult
import javax.inject.Inject

data class AuthUiState(
    val phoneInput: String = "",
    val otpInput: String = "",
    val selectedRole: UserRole = UserRole.CUSTOMER,
    val verificationId: String? = null,
    val isOtpSent: Boolean = false,
    val isDemoMode: Boolean = true,
    val demoCodeHint: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(isDemoMode = !authRepository.isLiveFirebaseMode)
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onPhoneChanged(value: String) {
        val filtered = value.filter { it.isDigit() || it == '+' || it == ' ' }.take(16)
        _uiState.update { it.copy(phoneInput = filtered, errorMessage = null) }
    }

    fun onOtpChanged(value: String) {
        val digits = value.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(otpInput = digits, errorMessage = null) }
    }

    fun onRoleSelected(role: UserRole) {
        _uiState.update { it.copy(selectedRole = role, errorMessage = null) }
    }

    fun sendOtp(activity: Activity?) {
        val phone = _uiState.value.phoneInput
        if (!PhoneValidator.isValidZambianPhone(phone)) {
            _uiState.update {
                it.copy(errorMessage = "Enter a valid Zambian number, e.g. 0971 234 567 or 0966 123 456.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            when (val result = authRepository.startPhoneVerification(phone, _uiState.value.selectedRole, activity)) {
                is OtpStartResult.CodeSent -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isOtpSent = true,
                            verificationId = result.verificationId,
                            isDemoMode = result.isDemoMode,
                            demoCodeHint = result.hintCode,
                            infoMessage = if (result.isDemoMode) {
                                "Demo SMS sent! Enter code ${result.hintCode ?: "123456"} to sign in."
                            } else {
                                "We sent a 6-digit SMS code to ${PhoneValidator.formatDisplay(phone)}."
                            }
                        )
                    }
                }
                is OtpStartResult.AutoVerified -> {
                    _uiState.update { it.copy(isLoading = false) }
                }
                is OtpStartResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun verifyOtp() {
        val state = _uiState.value
        val vid = state.verificationId ?: return
        if (state.otpInput.length != 6) {
            _uiState.update { it.copy(errorMessage = "Enter the full 6-digit SMS code.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.verifyOtpCode(
                verificationId = vid,
                smsCode = state.otpInput,
                phoneNumber = state.phoneInput,
                intendedRole = state.selectedRole
            ).onFailure { err ->
                _uiState.update { it.copy(isLoading = false, errorMessage = err.message ?: "Verification failed.") }
            }.onSuccess {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun editPhoneNumber() {
        _uiState.update {
            it.copy(isOtpSent = false, otpInput = "", verificationId = null, errorMessage = null, infoMessage = null)
        }
    }

    fun quickDemoSignIn(role: UserRole) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.quickDemoLogin(role).onFailure { err ->
                _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
            }.onSuccess {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
}
