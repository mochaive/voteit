package com.mochaive.voteit.feature.question

import com.mochaive.voteit.core.model.NewQuestion
import com.mochaive.voteit.data.question.FakeQuestionRepository
import com.mochaive.voteit.data.question.QuestionRepository
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuestionViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun validState() = QuestionUiState(
        title = "점심 메뉴 골라 주세요",
        options = listOf("밥", "면"),
        interests = listOf("음식"),
    )

    @Test fun startsWithTwoOptionsAndNoErrors() {
        val state = QuestionViewModel(FakeQuestionRepository()).uiState.value
        assertEquals(2, state.options.size)
        assertFalse(state.showTitleError)
        assertTrue(state.visibleEmptyOptionIndices.isEmpty())
        assertFalse(state.canPost)
        assertFalse(state.canRemoveOption)
        assertTrue(state.canAddOption)
    }

    @Test fun addAndRemoveOptionsBetweenTwoAndFour() {
        val viewModel = QuestionViewModel(FakeQuestionRepository())
        viewModel.addOption()
        viewModel.addOption()
        viewModel.addOption()
        assertEquals(4, viewModel.uiState.value.options.size)
        assertFalse(viewModel.uiState.value.canAddOption)

        viewModel.onOptionChange(0, "가")
        viewModel.onOptionChange(1, "나")
        viewModel.onOptionChange(2, "다")
        viewModel.onOptionChange(3, "라")
        viewModel.removeOption(1)
        // PRD 6.2: 아래 선택지가 한 칸씩 올라갑니다.
        assertEquals(listOf("가", "다", "라"), viewModel.uiState.value.options)

        viewModel.removeOption(0)
        viewModel.removeOption(0)
        assertEquals(2, viewModel.uiState.value.options.size)
    }

    @Test fun postConditions() {
        assertTrue(validState().canPost)
        assertFalse(validState().copy(options = listOf("밥", " 밥 ")).canPost)
        assertFalse(validState().copy(title = " 짧음  ").canPost)
        assertTrue(validState().copy(title = "가".repeat(80)).canPost)
        assertFalse(validState().copy(title = "가".repeat(81)).canPost)
        assertFalse(validState().copy(options = listOf("밥", " ")).canPost)
        assertFalse(validState().copy(options = listOf("밥", "가".repeat(21))).canPost)
        assertFalse(validState().copy(interests = emptyList()).canPost)
        assertFalse(validState().copy(interests = listOf("음식", "게임", "여행")).canPost)
    }

    @Test fun duplicateOptionsAreMarkedImmediatelyButEmptyOptionsAreNotDuplicates() {
        val state = QuestionUiState(options = listOf("밥", " 밥 ", "", " "))
        assertEquals(setOf(0, 1), state.duplicateOptionIndices)
    }

    @Test fun titleErrorAppearsAfterBlurAndClearsWhenValid() {
        val viewModel = QuestionViewModel(FakeQuestionRepository())
        viewModel.onTitleChange("  1234  ")
        assertFalse(viewModel.uiState.value.showTitleError)

        viewModel.onTitleBlur()
        assertTrue(viewModel.uiState.value.showTitleError)

        viewModel.onTitleChange("12345")
        assertFalse(viewModel.uiState.value.showTitleError)
    }

    @Test fun onlyTheEmptyOptionThatLostFocusShowsAnError() {
        val viewModel = QuestionViewModel(FakeQuestionRepository())
        viewModel.onOptionChange(1, " ")
        viewModel.onOptionBlur(1)
        assertEquals(setOf(1), viewModel.uiState.value.visibleEmptyOptionIndices)

        viewModel.onOptionChange(1, "밥")
        assertTrue(viewModel.uiState.value.visibleEmptyOptionIndices.isEmpty())
    }

    @Test fun addedOptionStartsUntouched() {
        val viewModel = QuestionViewModel(FakeQuestionRepository())
        viewModel.onOptionBlur(1)
        viewModel.addOption()
        assertEquals(setOf(1), viewModel.uiState.value.visibleEmptyOptionIndices)
    }

    @Test fun removingOptionShiftsTouchedStateWithRemainingOptions() {
        val viewModel = QuestionViewModel(FakeQuestionRepository())
        viewModel.addOption()
        viewModel.onOptionBlur(0)
        viewModel.onOptionBlur(2)

        viewModel.removeOption(0)
        assertEquals(setOf(1), viewModel.uiState.value.visibleEmptyOptionIndices)
    }

    @Test fun blurringFieldsDoesNotChangeWhetherTheyCanBePosted() {
        val viewModel = QuestionViewModel(FakeQuestionRepository())
        viewModel.onTitleBlur()
        viewModel.onOptionBlur(0)
        viewModel.onOptionBlur(1)
        assertFalse(viewModel.uiState.value.canPost)

        viewModel.onTitleChange("점심 메뉴 골라 주세요")
        viewModel.onOptionChange(0, "밥")
        viewModel.onOptionChange(1, "면")
        viewModel.onInterestsChange(listOf("음식"))
        assertTrue(viewModel.uiState.value.canPost)
    }

    @Test fun postSendsTrimmedInputAndClears() {
        val sent = mutableListOf<NewQuestion>()
        val recording = object : QuestionRepository {
            override suspend fun createQuestion(question: NewQuestion): String {
                sent.add(question)
                return "new-id"
            }
        }
        val viewModel = QuestionViewModel(recording)
        viewModel.onTitleChange("  점심 메뉴 골라 주세요 ")
        viewModel.onOptionChange(0, " 밥")
        viewModel.onOptionChange(1, "면 ")
        viewModel.onInterestsChange(listOf("음식"))
        viewModel.onTitleBlur()
        viewModel.onOptionBlur(0)
        viewModel.post(onError = {})

        assertEquals(listOf(NewQuestion("점심 메뉴 골라 주세요", listOf("음식"), listOf("밥", "면"))), sent)
        val state = viewModel.uiState.value
        assertEquals("new-id", state.postedQuestionId)
        assertEquals("", state.title)
        assertEquals(listOf("", ""), state.options)
        assertFalse(state.showTitleError)
        assertTrue(state.visibleEmptyOptionIndices.isEmpty())
    }

    @Test fun postFailureKeepsInput() {
        val failing = object : QuestionRepository {
            override suspend fun createQuestion(question: NewQuestion) = throw IOException()
        }
        var errors = 0
        val viewModel = QuestionViewModel(failing)
        viewModel.onTitleChange("점심 메뉴 골라 주세요")
        viewModel.onOptionChange(0, "밥")
        viewModel.onOptionChange(1, "면")
        viewModel.onInterestsChange(listOf("음식"))
        viewModel.post(onError = { errors++ })

        assertEquals(1, errors)
        val state = viewModel.uiState.value
        assertFalse(state.isPosted)
        assertFalse(state.isPosting)
        assertEquals("점심 메뉴 골라 주세요", state.title)
        assertEquals(listOf("밥", "면"), state.options)
    }
}
