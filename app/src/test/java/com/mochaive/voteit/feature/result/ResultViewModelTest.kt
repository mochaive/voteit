package com.mochaive.voteit.feature.result

import com.mochaive.voteit.core.model.ResultAccess
import com.mochaive.voteit.data.result.FakeResultRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ResultViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun stateFor(questionId: String) = ResultViewModel(FakeResultRepository(), questionId).uiState.value

    @Test fun lockedQuestion() {
        assertTrue(stateFor("q2").access is ResultAccess.Locked)
    }

    @Test fun visibleQuestion() {
        assertTrue(stateFor("q1").access is ResultAccess.Visible)
    }

    @Test fun unknownQuestionIsNotFoundNotError() {
        val state = stateFor("missing")
        assertNull(state.access)
        assertFalse(state.isError)
        assertFalse(state.isLoading)
    }
}
