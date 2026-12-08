package com.mochaive.voteit.feature.opinion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mochaive.voteit.VoteitApp
import com.mochaive.voteit.core.model.Opinion
import com.mochaive.voteit.core.model.Option
import com.mochaive.voteit.core.model.ResultAccess
import com.mochaive.voteit.data.opinion.OpinionRepository
import com.mochaive.voteit.data.result.ResultRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OpinionListUiState(
    val opinions: List<Opinion> = emptyList(),
    /** 의견에 연결한 선택지 칩을 그리기 위한 질문의 선택지 (id → 선택지). */
    val options: Map<String, Option> = emptyMap(),
    val isLoading: Boolean = true,
    val isError: Boolean = false,
)

class OpinionListViewModel(
    private val opinionRepository: OpinionRepository,
    private val resultRepository: ResultRepository,
    private val questionId: String,
) : ViewModel() {
    private val _uiState = MutableStateFlow(OpinionListUiState())
    val uiState = _uiState.asStateFlow()

    init {
        load()
        // PRD 8.2: 이 질문에 의견을 남기면 목록을 다시 불러옵니다.
        viewModelScope.launch {
            OpinionEvents.posted.filter { it == questionId }.collect { load() }
        }
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isError = false) }
            try {
                val opinions = opinionRepository.listOpinions(questionId)
                val options = if (_uiState.value.options.isEmpty()) loadOptions() else _uiState.value.options
                _uiState.value = OpinionListUiState(opinions = opinions, options = options, isLoading = false)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, isError = true) }
            }
        }
    }

    /** 선택지 칩 표시용. 불러오지 못해도 의견 목록은 보여 줍니다 (칩만 빠짐). */
    private suspend fun loadOptions(): Map<String, Option> = try {
        val question = when (val access = resultRepository.getResult(questionId)) {
            is ResultAccess.Visible -> access.result.question
            is ResultAccess.Locked -> access.question
            null -> null
        }
        question?.options.orEmpty().associateBy { it.id }
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        emptyMap()
    }

    companion object {
        fun factory(questionId: String) = viewModelFactory {
            initializer {
                val container = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as VoteitApp).container
                OpinionListViewModel(container.opinionRepository, container.resultRepository, questionId)
            }
        }
    }
}
