package com.mochaive.voteit.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mochaive.voteit.VoteitApp
import com.mochaive.voteit.core.model.MyOpinion
import com.mochaive.voteit.core.model.MyVote
import com.mochaive.voteit.data.auth.AuthRepository
import com.mochaive.voteit.data.profile.ProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val votes: List<MyVote> = emptyList(),
    val opinions: List<MyOpinion> = emptyList(),
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val isSigningOut: Boolean = false,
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
                val votes = profileRepository.listMyVotes()
                val opinions = profileRepository.listMyOpinions()
                _uiState.update { it.copy(votes = votes, opinions = opinions, isLoading = false) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, isError = true) }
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
