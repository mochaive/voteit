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

/** 이번 피드에서 투표한 질문 기록. [direction]이 null이면 방금 게시한 내 질문입니다 (투표 없음). */
data class VotedCard(val question: Question, val direction: Direction?, val result: CardResult)

enum class FeedSnackbar { ERROR, NOT_FOUND }

/** 피드 목록의 한 장. [voted]가 있으면 뒷면(결과)을 보여 줍니다. */
data class FeedItem(val question: Question, val voted: VotedCard? = null)

data class FeedUiState(
    val items: List<FeedItem> = emptyList(),
    val index: Int = 0,
    val votingDirection: Direction? = null,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val isRefreshing: Boolean = false,
    val isError: Boolean = false,
    val snackbar: FeedSnackbar? = null,
) {
    val current: FeedItem? get() = items.getOrNull(index)
    val currentFront: Question? get() = current?.takeIf { it.voted == null }?.question
    val currentBack: VotedCard? get() = current?.voted
    /** 빈 피드(마지막 카드 다음)에서도 아래로 밀면 마지막 질문으로 돌아갑니다 (PRD 5.10). */
    val hasPrevious: Boolean get() = index > 0
    val hasNext: Boolean get() = current != null && index < items.lastIndex
}

class FeedViewModel(
    private val feedRepository: FeedRepository,
    private val resultRepository: ResultRepository,
    private val focusQuestionId: String?,
    private val postedQuestionId: String? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    private var hasLoaded = false
    private var endReached = false
    private var prefetchFailed = false
    private val skippedIds = mutableSetOf<String>()

    init { loadFirstPage() }

    private fun loadFirstPage() {
        _uiState.update { it.copy(isLoading = true, isError = false) }
        viewModelScope.launch {
            val questions = try {
                feedRepository.getFeed(PAGE_SIZE, emptyList(), focusQuestionId)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, isError = true) }
                return@launch
            }
            hasLoaded = true
            endReached = questions.isEmpty()
            val posted = postedQuestionId?.let { loadPosted(it) }
            _uiState.update {
                it.copy(
                    items = listOfNotNull(posted) + questions.map { question -> FeedItem(question) },
                    isLoading = false,
                    snackbar = FeedSnackbar.NOT_FOUND.takeIf {
                        focusQuestionId != null && questions.firstOrNull()?.id != focusQuestionId
                    },
                )
            }
            prefetch()
        }
    }

    /** 방금 게시한 내 질문을 뒷면으로 만듭니다. 결과를 못 불러오면 보여 주지 않습니다 (스낵바로 게시 성공은 이미 알림). */
    private suspend fun loadPosted(questionId: String): FeedItem? {
        val result = try {
            (resultRepository.getResult(questionId) as? ResultAccess.Visible)?.result
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        } ?: return null
        return FeedItem(result.question, VotedCard(result.question, null, CardResult.Loaded(result)))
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
                    items = it.items.toMutableList().apply {
                        this[state.index] = FeedItem(question, VotedCard(question, direction, CardResult.Loading))
                    },
                    votingDirection = null,
                )
            }
            loadResult(question.id)
            if (!prefetchFailed) prefetch()
        }
    }

    fun next() {
        val state = _uiState.value
        val current = state.current ?: return
        if (state.votingDirection != null) return
        val shouldSaveSkip = current.voted == null && skippedIds.add(current.question.id)
        val index = state.index + 1
        val endError = prefetchFailed && index == state.items.size
        _uiState.update { it.copy(index = index, isError = endError) }
        if (shouldSaveSkip) saveSkip(current.question.id)
        if (!endError) prefetch()
    }

    private fun saveSkip(questionId: String) {
        viewModelScope.launch {
            try {
                feedRepository.skip(questionId)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // PRD 5.8: 건너뛰기 저장 실패는 알리지 않습니다.
            }
        }
    }

    fun previous() {
        val state = _uiState.value
        if (state.votingDirection != null || !state.hasPrevious) return
        _uiState.update { it.copy(index = it.index - 1) }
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
            val index = state.items.indexOfFirst { it.question.id == questionId }
            val item = state.items.getOrNull(index)
            val voted = item?.voted
            if (item == null || voted == null) state
            else state.copy(items = state.items.toMutableList().apply {
                this[index] = item.copy(voted = voted.copy(result = result))
            })
        }
    }

    private fun prefetch() {
        val state = _uiState.value
        if (endReached || state.isLoadingMore || state.isRefreshing ||
            state.items.size - state.index > PREFETCH_REMAINING
        ) return
        loadMore()
    }

    private fun loadMore(refreshing: Boolean = false) {
        prefetchFailed = false
        val excludeIds = _uiState.value.items.map { it.question.id }
        _uiState.update { it.copy(isLoadingMore = !refreshing, isRefreshing = refreshing, isError = false) }
        viewModelScope.launch {
            val questions = try {
                feedRepository.getFeed(PAGE_SIZE, excludeIds, null)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                prefetchFailed = true
                _uiState.update {
                    it.copy(
                        isLoadingMore = false,
                        isRefreshing = false,
                        isError = it.current == null,
                        snackbar = FeedSnackbar.ERROR,
                    )
                }
                return@launch
            }
            endReached = questions.isEmpty()
            _uiState.update { state ->
                val items = if (endReached) state.items else buildList(state.items.size + questions.size) {
                    addAll(state.items)
                    questions.mapTo(this) { FeedItem(it) }
                }
                state.copy(items = items, isLoadingMore = false, isRefreshing = false)
            }
        }
    }

    fun retry() {
        if (!_uiState.value.isError) return
        if (hasLoaded) loadMore() else loadFirstPage()
    }

    fun refresh() {
        val state = _uiState.value
        if (!hasLoaded || state.current != null || state.isLoadingMore || state.isRefreshing) return
        endReached = false
        loadMore(refreshing = true)
    }

    fun snackbarShown() {
        _uiState.update { it.copy(snackbar = null) }
    }

    companion object {
        fun factory(focusQuestionId: String?, postedQuestionId: String?) = viewModelFactory {
            initializer {
                val container = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as VoteitApp).container
                FeedViewModel(container.feedRepository, container.resultRepository, focusQuestionId, postedQuestionId)
            }
        }
    }
}
