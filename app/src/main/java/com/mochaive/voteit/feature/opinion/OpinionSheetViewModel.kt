package com.mochaive.voteit.feature.opinion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mochaive.voteit.VoteitApp
import com.mochaive.voteit.core.model.NewOpinion
import com.mochaive.voteit.data.opinion.OpinionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** PRD 8.1: 의견은 1~300자. */
const val OPINION_MAX_LENGTH = 300

data class OpinionSheetUiState(
    val body: String = "",
    /** 연결한 선택지. 하나만 고르거나 고르지 않을 수 있습니다 (PRD 8.1). */
    val selectedOptionId: String? = null,
    /** PRD 8.1 (D4): 익명 토글 기본값은 켜짐. */
    val isAnonymous: Boolean = true,
    val isPosting: Boolean = false,
) {
    /** PRD 8.1: 앞뒤 공백을 지운 뒤 1자 이상이어야 "남기기"가 활성화됩니다. */
    val canSubmit: Boolean get() = body.trim().length in 1..OPINION_MAX_LENGTH

    /** PRD 8.2: 입력이 있으면 닫기 전에 확인 대화상자를 띄웁니다. */
    val hasInput: Boolean get() = body.isNotBlank()
}

class OpinionSheetViewModel(
    private val opinionRepository: OpinionRepository,
    private val questionId: String,
) : ViewModel() {
    private val _uiState = MutableStateFlow(OpinionSheetUiState())
    val uiState = _uiState.asStateFlow()

    /** 시트를 열 때 부릅니다. 내가 투표한 선택지 [myOptionId]를 미리 고릅니다 (PRD 8.1). */
    fun open(myOptionId: String?) {
        _uiState.value = OpinionSheetUiState(selectedOptionId = myOptionId)
    }

    fun onBodyChange(body: String) = _uiState.update { it.copy(body = body.take(OPINION_MAX_LENGTH)) }

    /** 선택한 칩을 다시 누르면 해제됩니다 (PRD 8.1). */
    fun onOptionClick(optionId: String) = _uiState.update {
        it.copy(selectedOptionId = if (it.selectedOptionId == optionId) null else optionId)
    }

    fun onAnonymousChange(isAnonymous: Boolean) = _uiState.update { it.copy(isAnonymous = isAnonymous) }

    /** PRD 8.2 "남기기". 실패하면 시트와 입력을 유지하고 [onError]를 부릅니다. */
    fun submit(onSuccess: () -> Unit, onError: () -> Unit) {
        val state = _uiState.value
        if (!state.canSubmit || state.isPosting) return
        _uiState.update { it.copy(isPosting = true) }
        viewModelScope.launch {
            try {
                opinionRepository.addOpinion(
                    NewOpinion(
                        questionId = questionId,
                        optionId = state.selectedOptionId,
                        body = state.body.trim(),
                        isAnonymous = state.isAnonymous,
                    ),
                )
                _uiState.value = OpinionSheetUiState()
                OpinionEvents.notifyPosted(questionId)
                onSuccess()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(isPosting = false) }
                onError()
            }
        }
    }

    companion object {
        fun factory(questionId: String) = viewModelFactory {
            initializer {
                val container = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as VoteitApp).container
                OpinionSheetViewModel(container.opinionRepository, questionId)
            }
        }
    }
}
