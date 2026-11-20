package com.mochaive.voteit.feature.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mochaive.voteit.VoteitApp
import com.mochaive.voteit.data.auth.AuthException
import com.mochaive.voteit.data.auth.AuthFailure
import com.mochaive.voteit.data.auth.AuthRepository
import com.mochaive.voteit.data.profile.ProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isSignUpMode: Boolean = false,
    val isSubmitting: Boolean = false,
    /** 주 버튼 위에 보일 오류 (PRD 3.5). */
    val failure: AuthFailure? = null,
    /** 로그인·가입이 끝나면 프로필 완성 여부가 들어갑니다 (PRD 3.4). 화면은 이 값을 보고 이동합니다. */
    val loggedInProfileComplete: Boolean? = null,
) {
    val isEmailValid: Boolean get() = isValidEmail(email)
    val isPasswordValid: Boolean get() = password.length >= MIN_PASSWORD_LENGTH

    /** PRD 3.3: 가입 모드에서 비밀번호가 6자 미만이면 칸 아래에 안내를 표시합니다. */
    val showPasswordTooShort: Boolean get() = isSignUpMode && !isPasswordValid

    val canSubmit: Boolean get() = isEmailValid && isPasswordValid && !isSubmitting
}

const val MIN_PASSWORD_LENGTH = 6

private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

/** PRD 3.3 입력 검사: 이메일 형식. */
fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(email)

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState = _uiState.asStateFlow()

    fun onEmailChange(email: String) = _uiState.update { it.copy(email = email) }

    fun onPasswordChange(password: String) = _uiState.update { it.copy(password = password) }

    /** PRD 3.2: 모드를 바꾸면 입력값은 유지하고 오류 문구는 지웁니다. */
    fun toggleMode() = _uiState.update { it.copy(isSignUpMode = !it.isSignUpMode, failure = null) }

    fun submit() {
        val state = _uiState.value
        if (!state.canSubmit) return
        _uiState.update { it.copy(isSubmitting = true, failure = null) }
        viewModelScope.launch {
            try {
                val profileComplete = if (state.isSignUpMode) {
                    authRepository.signUp(state.email, state.password)
                    false
                } else {
                    authRepository.signIn(state.email, state.password)
                    profileRepository.getMyProfile()?.isComplete == true
                }
                _uiState.update { it.copy(isSubmitting = false, loggedInProfileComplete = profileComplete) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: AuthException) {
                _uiState.update { it.copy(isSubmitting = false, failure = e.failure) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSubmitting = false, failure = AuthFailure.Unknown) }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as VoteitApp).container
                LoginViewModel(container.authRepository, container.profileRepository)
            }
        }
    }
}
