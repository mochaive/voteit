package com.mochaive.voteit.feature.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mochaive.voteit.VoteitApp
import com.mochaive.voteit.core.model.Question
import com.mochaive.voteit.data.feed.FeedRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FeedUiState(
    val questions: List<Question> = emptyList(),
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val isSkipping: Boolean = false,
)

class FeedViewModel(
    private val feedRepository: FeedRepository,
    private val focusQuestionId: String?,
) : ViewModel() {
    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isError = false) }
            try {
                val questions = feedRepository.getFeed(20, emptyList(), focusQuestionId)
                _uiState.value = FeedUiState(questions = questions, isLoading = false)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, isError = true) }
            }
        }
    }

    fun skip() {
        if (_uiState.value.isSkipping) return
        val question = _uiState.value.questions.firstOrNull() ?: return
        _uiState.update { it.copy(isSkipping = true) }
        viewModelScope.launch {
            try {
                feedRepository.skip(question.id)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // PRD 5.8: 저장 실패를 알리지 않고 다음 질문을 보여 줍니다.
            }
            _uiState.update { it.copy(questions = it.questions.drop(1), isSkipping = false) }
        }
    }

    companion object {
        fun factory(focusQuestionId: String?) = viewModelFactory {
            initializer {
                val container = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as VoteitApp).container
                FeedViewModel(container.feedRepository, focusQuestionId)
            }
        }
    }
}
