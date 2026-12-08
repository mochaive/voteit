package com.mochaive.voteit.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mochaive.voteit.VoteitApp
import com.mochaive.voteit.core.model.MyOpinion
import com.mochaive.voteit.core.model.MyQuestion
import com.mochaive.voteit.core.model.MyVote
import com.mochaive.voteit.core.model.Profile
import com.mochaive.voteit.data.auth.AuthRepository
import com.mochaive.voteit.data.profile.ProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** PRD 7.2: 목록 탭. 처음에는 "투표". */
enum class ProfileTab { Votes, Opinions, Questions }

/** PRD 2.4: 사용자 관심사는 1~3개. */
const val PROFILE_INTEREST_MAX = 3

data class ProfileUiState(
    val profile: Profile? = null,
    val votes: List<MyVote> = emptyList(),
    val opinions: List<MyOpinion> = emptyList(),
    val questions: List<MyQuestion> = emptyList(),
    val selectedTab: ProfileTab = ProfileTab.Votes,
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val isSigningOut: Boolean = false,
    val isSavingInterests: Boolean = false,
)

class ProfileViewModel(
    private val profileRepository: ProfileRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isError = false) }
            try {
                val profile = profileRepository.getMyProfile()
                val votes = profileRepository.listMyVotes()
                val opinions = profileRepository.listMyOpinions()
                val questions = profileRepository.listMyQuestions()
                _uiState.update {
                    it.copy(
                        profile = profile,
                        votes = votes,
                        opinions = opinions,
                        questions = questions,
                        isLoading = false,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, isError = true) }
            }
        }
    }

    fun selectTab(tab: ProfileTab) = _uiState.update { it.copy(selectedTab = tab) }

    /**
     * PRD 7.3 관심사 "저장". 성공하면 [onSaved]로 바텀시트를 닫고, 실패하면 바텀시트를 유지한 채 [onError]를 부릅니다.
     * 새 관심사는 다음에 피드를 불러올 때부터 순서에 반영됩니다.
     */
    fun saveInterests(interests: List<String>, onSaved: () -> Unit, onError: () -> Unit) {
        if (_uiState.value.isSavingInterests || interests.size !in 1..PROFILE_INTEREST_MAX) return
        _uiState.update { it.copy(isSavingInterests = true) }
        viewModelScope.launch {
            try {
                profileRepository.updateInterests(interests)
                _uiState.update {
                    it.copy(profile = it.profile?.copy(interests = interests), isSavingInterests = false)
                }
                onSaved()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(isSavingInterests = false) }
                onError()
            }
        }
    }

    fun signOut(onLoggedOut: () -> Unit, onError: () -> Unit) {
        if (_uiState.value.isSigningOut) return
        _uiState.update { it.copy(isSigningOut = true) }
        viewModelScope.launch {
            try {
                authRepository.signOut()
                onLoggedOut()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                onError()
            } finally {
                _uiState.update { it.copy(isSigningOut = false) }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as VoteitApp).container
                ProfileViewModel(container.profileRepository, container.authRepository)
            }
        }
    }
}
