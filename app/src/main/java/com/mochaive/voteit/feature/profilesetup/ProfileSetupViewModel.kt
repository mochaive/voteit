package com.mochaive.voteit.feature.profilesetup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mochaive.voteit.VoteitApp
import com.mochaive.voteit.core.model.Gender
import com.mochaive.voteit.data.profile.ProfileRepository
import java.time.Year
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** PRD 4.2: 닉네임은 앞뒤 공백을 지운 뒤 2~12자. */
const val NICKNAME_MIN_LENGTH = 2
const val NICKNAME_MAX_LENGTH = 12

private const val DEFAULT_COUNTRY = "KR"

/** PRD 4.2 닉네임 조건. */
fun isValidNickname(nickname: String): Boolean = nickname.trim().length in NICKNAME_MIN_LENGTH..NICKNAME_MAX_LENGTH

data class ProfileSetupUiState(
    val nickname: String = "",
    val interests: List<String> = emptyList(),
    val birthYear: String = "",
    val gender: Gender? = null,
    val country: String = DEFAULT_COUNTRY,
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val isSaving: Boolean = false,
    /** 저장에 성공하면 true. 화면은 이 값을 보고 Feed로 이동합니다 (PRD 4.3). */
    val isSaved: Boolean = false,
) {
    val validBirthYear: Int?
        get() = birthYear.takeIf { it.length == 4 }?.toIntOrNull()?.takeIf { it in 1900..Year.now().value }

    val canStart: Boolean
        get() = isValidNickname(nickname) && interests.isNotEmpty() && validBirthYear != null && gender != null
}

class ProfileSetupViewModel(private val profileRepository: ProfileRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileSetupUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        _uiState.update { it.copy(isLoading = true, isError = false) }
        viewModelScope.launch {
            try {
                val profile = profileRepository.getMyProfile()
                _uiState.value = ProfileSetupUiState(
                    nickname = profile?.nickname.orEmpty(),
                    interests = profile?.interests.orEmpty(),
                    birthYear = profile?.birthYear?.toString().orEmpty(),
                    gender = profile?.gender,
                    country = profile?.country ?: DEFAULT_COUNTRY,
                    isLoading = false,
                )
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, isError = true) }
            }
        }
    }

    fun onNicknameChange(nickname: String) = _uiState.update { it.copy(nickname = nickname) }

    fun onInterestsChange(interests: List<String>) = _uiState.update { it.copy(interests = interests) }

    fun onBirthYearChange(birthYear: String) {
        if (birthYear.length <= 4 && birthYear.all { it in '0'..'9' }) {
            _uiState.update { it.copy(birthYear = birthYear) }
        }
    }

    fun onGenderChange(gender: Gender) = _uiState.update { it.copy(gender = gender) }

    fun onCountryChange(country: String) = _uiState.update { it.copy(country = country) }

    /** PRD 4.3 "시작하기". 실패하면 [onError]를 부르고 화면을 그대로 둡니다. */
    fun start(onError: () -> Unit) {
        val state = _uiState.value
        if (!state.canStart || state.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                profileRepository.saveProfile(
                    nickname = state.nickname.trim(),
                    interests = state.interests,
                    birthYear = state.birthYear.toInt(),
                    gender = checkNotNull(state.gender),
                    country = state.country,
                )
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
