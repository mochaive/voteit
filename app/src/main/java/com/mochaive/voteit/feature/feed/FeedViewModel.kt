package com.mochaive.voteit.feature.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mochaive.voteit.VoteitApp
import com.mochaive.voteit.core.model.Direction
import com.mochaive.voteit.core.model.Question
import com.mochaive.voteit.core.model.ResultAccess
import com.mochaive.voteit.core.model.VoteResult
import com.mochaive.voteit.data.feed.FeedRepository
import com.mochaive.voteit.data.result.ResultRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val PAGE_SIZE = 20
private const val PREFETCH_REMAINING = 3

/** 뒷면 결과 상태. */
sealed interface CardResult {
    data object Loading : CardResult
    data class Loaded(val result: VoteResult) : CardResult
    data object Failed : CardResult
    data object Unavailable : CardResult
}

/** 이번 피드에서 투표한 질문 기록. */
data class VotedCard(val question: Question, val direction: Direction, val result: CardResult)

enum class FeedSnackbar { ERROR, NOT_FOUND }

data class FeedUiState(
    val questions: List<Question> = emptyList(),
    val voted: List<VotedCard> = emptyList(),
    val position: Int? = null,
    val votingDirection: Direction? = null,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val isRefreshing: Boolean = false,
    val isError: Boolean = false,
    val snackbar: FeedSnackbar? = null,
) {
    val currentBack: VotedCard? get() = position?.let(voted::getOrNull)
    val currentFront: Question? get() = if (position == null) questions.firstOrNull() else null
    val canGoPrevious: Boolean get() = (position ?: 0) > 0
}

class FeedViewModel(
    private val feedRepository: FeedRepository,
    private val resultRepository: ResultRepository,
    private val focusQuestionId: String?,
) : ViewModel() {
    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    private var hasLoaded = false
    private var endReached = false
    private var prefetchFailed = false
    private val inFlightSkips = mutableSetOf<String>()

    init { loadFirstPage(focusQuestionId) }

    private fun loadFirstPage(focus: String?, refreshing: Boolean = false) {
        endReached = false
        prefetchFailed = false
        _uiState.update {
            it.copy(
                questions = emptyList(),
                position = null,
                isLoading = !refreshing,
                isRefreshing = refreshing,
                isError = false,
                snackbar = null,
            )
        }
        viewModelScope.launch {
            val questions = try {
                // 새로 고침 직전에 건너뛴 질문이 아직 저장 중이면 다시 들어오지 않게 뺍니다 (PRD 5.3).
                feedRepository.getFeed(PAGE_SIZE, inFlightSkips.toList(), focus)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, isRefreshing = false, isError = true) }
                return@launch
            }
            hasLoaded = true
            endReached = questions.isEmpty()
            _uiState.update {
                it.copy(
                    questions = questions,
                    isLoading = false,
                    isRefreshing = false,
                    snackbar = FeedSnackbar.NOT_FOUND.takeIf { focus != null && questions.firstOrNull()?.id != focus },
                )
            }
            loadMore()
        }
    }

    fun vote(direction: Direction) {
        val state = _uiState.value
        if (state.votingDirection != null) return
        val question = state.currentFront ?: return
        val option = question.options.firstOrNull { it.direction == direction } ?: return
        _uiState.update { it.copy(votingDirection = direction) }
        viewModelScope.launch {
            try {
                feedRepository.vote(question.id, option.id)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(votingDirection = null, snackbar = FeedSnackbar.ERROR) }
                return@launch
            }
            _uiState.update {
                it.copy(
                    questions = it.questions.drop(1),
                    voted = it.voted + VotedCard(question, direction, CardResult.Loading),
                    position = it.voted.size,
                    votingDirection = null,
                )
            }
            loadResult(question.id)
            loadMore()
        }
    }

    fun skip() {
        val state = _uiState.value
        if (state.votingDirection != null) return
        val question = state.currentFront ?: return
        inFlightSkips.add(question.id)
        _uiState.update { it.copy(questions = it.questions.drop(1)) }
        viewModelScope.launch {
            try {
                feedRepository.skip(question.id)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // PRD 5.8: 저장 실패를 알리지 않고 다음 질문을 보여 줍니다.
            } finally {
                inFlightSkips.remove(question.id)
            }
        }
        loadMore()
    }

    fun next() {
        val state = _uiState.value
        val position = state.position ?: return
        _uiState.update { it.copy(position = (position + 1).takeIf { index -> index < state.voted.size }) }
        loadMore()
    }

    fun previous() {
        val position = _uiState.value.position ?: return
        if (position > 0) _uiState.update { it.copy(position = position - 1) }
    }

    fun retryResult() {
        val card = _uiState.value.currentBack ?: return
        if (card.result != CardResult.Failed) return
        updateResult(card.question.id, CardResult.Loading)
        loadResult(card.question.id)
    }

    private fun loadResult(questionId: String) {
        viewModelScope.launch {
            val result = try {
                when (val access = resultRepository.getResult(questionId)) {
                    is ResultAccess.Visible -> CardResult.Loaded(access.result)
                    is ResultAccess.Locked, null -> CardResult.Unavailable
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                CardResult.Failed
            }
            updateResult(questionId, result)
        }
    }

    private fun updateResult(questionId: String, result: CardResult) {
        _uiState.update { state ->
            val index = state.voted.indexOfFirst { it.question.id == questionId }
            if (index < 0) state
            else state.copy(voted = state.voted.toMutableList().apply {
                this[index] = this[index].copy(result = result)
            })
        }
    }

    private fun loadMore(retrying: Boolean = false) {
        val state = _uiState.value
        if (endReached || state.isLoadingMore || state.questions.size > PREFETCH_REMAINING) return
        if (prefetchFailed && !retrying && state.position == null && state.questions.isEmpty()) {
            _uiState.update { it.copy(isError = true) }
            return
        }
        val exclude = buildList(state.questions.size + state.voted.size + inFlightSkips.size) {
            state.questions.mapTo(this) { it.id }
            state.voted.mapTo(this) { it.question.id }
            addAll(inFlightSkips)
        }
        _uiState.update { it.copy(isLoadingMore = true, isError = false) }
        viewModelScope.launch {
            val questions = try {
                feedRepository.getFeed(PAGE_SIZE, exclude, null)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                prefetchFailed = true
                _uiState.update {
                    it.copy(
                        isLoadingMore = false,
                        isError = it.position == null && it.questions.isEmpty(),
                        snackbar = FeedSnackbar.ERROR,
                    )
                }
                return@launch
            }
            endReached = questions.isEmpty()
            prefetchFailed = false
            _uiState.update {
                it.copy(questions = if (endReached) it.questions else it.questions + questions, isLoadingMore = false)
            }
        }
    }

    fun retry() {
        if (!_uiState.value.isError) return
        if (hasLoaded) loadMore(retrying = true) else loadFirstPage(focusQuestionId)
    }

    fun refresh() {
        val state = _uiState.value
        if (state.position != null || state.questions.isNotEmpty() ||
            state.isLoading || state.isLoadingMore || state.isRefreshing || state.isError
        ) return
        loadFirstPage(focus = null, refreshing = true)
    }

    fun snackbarShown() {
        _uiState.update { it.copy(snackbar = null) }
    }

    companion object {
        fun factory(focusQuestionId: String?) = viewModelFactory {
            initializer {
                val container = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as VoteitApp).container
                FeedViewModel(container.feedRepository, container.resultRepository, focusQuestionId)
            }
        }
    }
}
