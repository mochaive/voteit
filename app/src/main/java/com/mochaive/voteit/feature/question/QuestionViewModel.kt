package com.mochaive.voteit.feature.question

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mochaive.voteit.VoteitApp
import com.mochaive.voteit.core.model.NewQuestion
import com.mochaive.voteit.data.question.QuestionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** PRD 6.2, 6.3 입력 조건. */
const val QUESTION_TITLE_MIN = 5
const val QUESTION_TITLE_MAX = 80
const val QUESTION_OPTION_MAX_LENGTH = 20
const val QUESTION_OPTIONS_MIN = 2
const val QUESTION_OPTIONS_MAX = 4

/** PRD 2.4: 질문 관심사 태그는 1~2개. */
const val QUESTION_INTERESTS_MAX = 2

data class QuestionUiState(
    val title: String = "",
    val options: List<String> = List(QUESTION_OPTIONS_MIN) { "" },
    val interests: List<String> = emptyList(),
    val isPosting: Boolean = false,
    /** 게시에 성공한 질문 ID. 화면은 이 값을 보고 Feed 탭으로 전환합니다 (PRD 6.4). */
    val postedQuestionId: String? = null,
    val titleTouched: Boolean = false,
    val optionTouched: List<Boolean> = List(options.size) { false },
) {
    val isPosted: Boolean get() = postedQuestionId != null

    private val trimmedOptions: List<String> get() = options.map { it.trim() }

    /** PRD 6.3: 칸에 들어갔다 나온 뒤, 질문이 5자 미만이면 입력 칸 아래 안내. */
    val showTitleError: Boolean get() = titleTouched && title.trim().length < QUESTION_TITLE_MIN

    /** PRD 6.3: 칸에 들어갔다 나온 뒤, 빈 선택지 칸의 테두리만 빨간색. */
    val visibleEmptyOptionIndices: Set<Int>
        get() = options.indices.filterTo(mutableSetOf()) { optionTouched[it] && options[it].isBlank() }

    /** PRD 6.3: 겹치는 선택지 칸은 포커스를 떠나기 전에도 안내 ("같은 선택지가 있어요"). */
    val duplicateOptionIndices: Set<Int>
        get() = trimmedOptions.indices.filter { index ->
            val text = trimmedOptions[index]
            text.isNotEmpty() && trimmedOptions.count { it == text } > 1
        }.toSet()

    val canAddOption: Boolean get() = options.size < QUESTION_OPTIONS_MAX
    val canRemoveOption: Boolean get() = options.size > QUESTION_OPTIONS_MIN

    /** PRD 6.3 게시 조건을 모두 만족하면 true. */
    val canPost: Boolean
        get() = title.trim().length in QUESTION_TITLE_MIN..QUESTION_TITLE_MAX &&
            trimmedOptions.all { it.length in 1..QUESTION_OPTION_MAX_LENGTH } &&
            duplicateOptionIndices.isEmpty() &&
            interests.size in 1..QUESTION_INTERESTS_MAX
}

class QuestionViewModel(private val questionRepository: QuestionRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(QuestionUiState())
    val uiState = _uiState.asStateFlow()

    fun onTitleChange(title: String) = _uiState.update { it.copy(title = title.take(QUESTION_TITLE_MAX)) }

    fun onTitleBlur() = _uiState.update { state ->
        if (state.isPosted || state.titleTouched) state else state.copy(titleTouched = true)
    }

    fun onOptionChange(index: Int, text: String) = _uiState.update { state ->
        if (index !in state.options.indices) return@update state
        state.copy(options = state.options.toMutableList().also { it[index] = text.take(QUESTION_OPTION_MAX_LENGTH) })
    }

    fun onOptionBlur(index: Int) = _uiState.update { state ->
        if (state.isPosted || index !in state.options.indices || state.optionTouched[index]) return@update state
        state.copy(optionTouched = state.optionTouched.toMutableList().also { it[index] = true })
    }

    /** "선택지 추가": 4개 미만일 때만 (PRD 6.2). */
    fun addOption() = _uiState.update { state ->
        if (!state.canAddOption) state
        else state.copy(options = state.options + "", optionTouched = state.optionTouched + false)
    }

    /** 선택지 삭제: 3개 이상일 때만. 아래 선택지가 한 칸씩 올라가고 방향은 다시 정해집니다 (PRD 6.2). */
    fun removeOption(index: Int) = _uiState.update { state ->
        if (!state.canRemoveOption || index !in state.options.indices) state
        else state.copy(
            options = state.options.filterIndexed { i, _ -> i != index },
            optionTouched = state.optionTouched.filterIndexed { i, _ -> i != index },
        )
    }

    fun onInterestsChange(interests: List<String>) = _uiState.update { it.copy(interests = interests) }

    /** PRD 6.4 "게시하기". 성공하면 입력을 비우고, 실패하면 입력을 유지한 채 [onError]를 부릅니다. */
    fun post(onError: () -> Unit) {
        val state = _uiState.value
        if (!state.canPost || state.isPosting) return
        _uiState.update { it.copy(isPosting = true) }
        viewModelScope.launch {
            try {
                val id = questionRepository.createQuestion(
                    NewQuestion(
                        title = state.title.trim(),
                        interests = state.interests,
                        options = state.options.map { it.trim() },
                    ),
                )
                _uiState.value = QuestionUiState(postedQuestionId = id)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(isPosting = false) }
                onError()
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as VoteitApp).container
                QuestionViewModel(container.questionRepository)
            }
        }
    }
}
