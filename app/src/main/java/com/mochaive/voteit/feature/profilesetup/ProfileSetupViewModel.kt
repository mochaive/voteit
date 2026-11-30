package com.mochaive.voteit.feature.profilesetup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mochaive.voteit.VoteitApp
import com.mochaive.voteit.data.profile.ProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** PRD 4.2: 닉네임은 앞뒤 공백을 지운 뒤 2~12자. */
const val NICKNAME_MIN_LENGTH = 2
const val NICKNAME_MAX_LENGTH = 12

/** PRD 2.4: 사용자 관심사는 1~3개. */
const val PROFILE_INTERESTS_MAX = 3

/** PRD 4.2 닉네임 조건. */
fun isValidNickname(nickname: String): Boolean = nickname.trim().length in NICKNAME_MIN_LENGTH..NICKNAME_MAX_LENGTH

data class ProfileSetupUiState(
    val nickname: String = "",
    val interests: List<String> = emptyList(),
    val isSaving: Boolean = false,
    /** 저장에 성공하면 true. 화면은 이 값을 보고 Feed로 이동합니다 (PRD 4.3). */
    val isSaved: Boolean = false,
) {
    /** PRD 4.2: 닉네임 조건과 관심사 1개 이상을 모두 만족해야 "시작하기"가 활성화됩니다. */
    val canStart: Boolean get() = isValidNickname(nickname) && interests.isNotEmpty()
}

class ProfileSetupViewModel(private val profileRepository: ProfileRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileSetupUiState())
    val uiState = _uiState.asStateFlow()

    fun onNicknameChange(nickname: String) = _uiState.update { it.copy(nickname = nickname) }

    fun onInterestsChange(interests: List<String>) = _uiState.update { it.copy(interests = interests) }

    /** PRD 4.3 "시작하기". 실패하면 [onError]를 부르고 화면을 그대로 둡니다. */
    fun start(onError: () -> Unit) {
        val state = _uiState.value
        if (!state.canStart || state.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                profileRepository.saveProfile(state.nickname.trim(), state.interests)
                _uiState.update { it.copy(isSaving = false, isSaved = true) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false) }
                onError()
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as VoteitApp).container
                ProfileSetupViewModel(container.profileRepository)
            }
        }
    }
}
