package com.mochaive.voteit.feature.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mochaive.voteit.VoteitApp
import com.mochaive.voteit.core.model.ResultAccess
import com.mochaive.voteit.core.model.VoterStatsDimension
import com.mochaive.voteit.data.result.ResultRepository
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** PRD 9.2, 5.7: 비율은 정수로 반올림하고 합계를 100으로 보정하지 않습니다. */
fun percentOf(count: Int, total: Int): Int = if (total <= 0) 0 else (count * 100.0 / total).roundToInt()

data class ResultUiState(
    val access: ResultAccess? = null,
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val voterStats: VoterStatsUiState? = null,
)

sealed interface VoterStatsUiState {
    data object Loading : VoterStatsUiState
    data object Error : VoterStatsUiState
    data class Ready(val dimensions: List<VoterStatsDimension>) : VoterStatsUiState
}

class ResultViewModel(
    private val resultRepository: ResultRepository,
    private val questionId: String,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ResultUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isError = false) }
            val access = try {
                resultRepository.getResult(questionId)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, isError = true) }
                return@launch
            }
            _uiState.value = ResultUiState(
                access = access,
                isLoading = false,
                voterStats = if (access is ResultAccess.Visible) VoterStatsUiState.Loading else null,
            )
            if (access is ResultAccess.Visible) loadVoterStats()
        }
    }

    /** 의견을 남긴 뒤 의견 수를 다시 받습니다. 화면은 로딩으로 바꾸지 않고, 실패하면 지금 화면을 그대로 둡니다. */
    fun refresh() {
        viewModelScope.launch {
            try {
                val access = resultRepository.getResult(questionId)
                val becameVisible = access is ResultAccess.Visible && _uiState.value.access !is ResultAccess.Visible
                _uiState.update { it.copy(access = access, voterStats = it.voterStats.takeIf { access is ResultAccess.Visible }) }
                if (becameVisible) loadVoterStats()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
            }
        }
    }

    fun retryVoterStats() {
        viewModelScope.launch {
            if (_uiState.value.voterStats == VoterStatsUiState.Error) loadVoterStats()
        }
    }

    private suspend fun loadVoterStats() {
        if (_uiState.value.access !is ResultAccess.Visible) return
        _uiState.update { it.copy(voterStats = VoterStatsUiState.Loading) }
        val stats = try {
            resultRepository.getVoterStats(questionId)?.takeUnless { it.locked }?.let { VoterStatsUiState.Ready(it.dimensions) }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            VoterStatsUiState.Error
        }
        _uiState.update { if (it.access is ResultAccess.Visible) it.copy(voterStats = stats) else it }
    }

    companion object {
        fun factory(questionId: String) = viewModelFactory {
            initializer {
                val container = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as VoteitApp).container
                ResultViewModel(container.resultRepository, questionId)
            }
        }
    }
}
