package com.mochaive.voteit.feature.result

import com.mochaive.voteit.core.model.ResultAccess
import com.mochaive.voteit.data.result.FakeResultRepository
import com.mochaive.voteit.data.result.ResultRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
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

    @Test fun refreshShowsNewOpinionCountWithoutLoading() {
        val repository = CountingRepository()
        val viewModel = ResultViewModel(repository, "q1")
        repository.extraOpinions = 1
        viewModel.refresh()
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(repository.baseCount + 1, (state.access as ResultAccess.Visible).result.opinionCount)
    }

    @Test fun failedRefreshKeepsVisibleResult() {
        val repository = CountingRepository()
        val viewModel = ResultViewModel(repository, "q1")
        repository.fail = true
        viewModel.refresh()
        val state = viewModel.uiState.value
        assertFalse(state.isError)
        assertTrue(state.access is ResultAccess.Visible)
    }

    private class CountingRepository : ResultRepository {
        private val fake = FakeResultRepository()
        var extraOpinions = 0
        var fail = false
        var baseCount = 0

        override suspend fun getResult(questionId: String): ResultAccess? {
            check(!fail)
            val visible = fake.getResult(questionId) as ResultAccess.Visible
            baseCount = visible.result.opinionCount
            return ResultAccess.Visible(visible.result.copy(opinionCount = baseCount + extraOpinions))
        }
    }
}
