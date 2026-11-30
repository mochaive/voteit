package com.mochaive.voteit.feature.opinion

import com.mochaive.voteit.core.model.NewOpinion
import com.mochaive.voteit.data.opinion.FakeOpinionRepository
import com.mochaive.voteit.data.opinion.OpinionRepository
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OpinionSheetViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun defaultsAreAnonymousAndEmpty() {
        val state = OpinionSheetViewModel(FakeOpinionRepository(), "q1").uiState.value
        assertTrue(state.isAnonymous)
        assertNull(state.selectedOptionId)
        assertFalse(state.canSubmit)
        assertFalse(state.hasInput)
    }

    @Test fun openPreselectsMyChoice() {
        val viewModel = OpinionSheetViewModel(FakeOpinionRepository(), "q1")
        viewModel.onBodyChange("이전 입력")
        viewModel.open(myOptionId = "q1-o2")
        assertEquals("q1-o2", viewModel.uiState.value.selectedOptionId)
        assertEquals("", viewModel.uiState.value.body)
    }

    @Test fun optionChipToggles() {
        val viewModel = OpinionSheetViewModel(FakeOpinionRepository(), "q1")
        viewModel.onOptionClick("q1-o1")
        assertEquals("q1-o1", viewModel.uiState.value.selectedOptionId)
        viewModel.onOptionClick("q1-o2")
        assertEquals("q1-o2", viewModel.uiState.value.selectedOptionId)
        viewModel.onOptionClick("q1-o2")
        assertNull(viewModel.uiState.value.selectedOptionId)
    }

    @Test fun bodyRules() {
        val viewModel = OpinionSheetViewModel(FakeOpinionRepository(), "q1")
        viewModel.onBodyChange("   ")
        assertFalse(viewModel.uiState.value.canSubmit)
        assertFalse(viewModel.uiState.value.hasInput)
        viewModel.onBodyChange(" 좋아요 ")
        assertTrue(viewModel.uiState.value.canSubmit)
        assertTrue(viewModel.uiState.value.hasInput)
        viewModel.onBodyChange("가".repeat(301))
        assertEquals(300, viewModel.uiState.value.body.length)
    }

    @Test fun submitSavesTrimmedOpinionAndResets() = runTest {
        val repository = FakeOpinionRepository()
        val viewModel = OpinionSheetViewModel(repository, "q3")
        viewModel.onBodyChange("  떡볶이요  ")
        viewModel.onOptionClick("q3-o3")
        viewModel.onAnonymousChange(false)
        var succeeded = false
        viewModel.submit(onSuccess = { succeeded = true }, onError = {})

        assertTrue(succeeded)
        val saved = repository.listOpinions("q3").single()
        assertEquals("떡볶이요", saved.body)
        assertEquals("q3-o3", saved.optionId)
        assertFalse(saved.isAnonymous)
        assertEquals(OpinionSheetUiState(), viewModel.uiState.value)
    }

    @Test fun submitFailureKeepsInput() {
        val failing = object : OpinionRepository by FakeOpinionRepository() {
            override suspend fun addOpinion(opinion: NewOpinion) = throw IOException()
        }
        val viewModel = OpinionSheetViewModel(failing, "q1")
        viewModel.onBodyChange("남길 의견")
        var errors = 0
        viewModel.submit(onSuccess = {}, onError = { errors++ })

        assertEquals(1, errors)
        assertEquals("남길 의견", viewModel.uiState.value.body)
        assertFalse(viewModel.uiState.value.isPosting)
    }
}
