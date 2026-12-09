package com.mochaive.voteit.feature.result

import com.mochaive.voteit.core.model.ResultAccess
import com.mochaive.voteit.core.model.VoterStats
import com.mochaive.voteit.data.result.FakeResultRepository
import com.mochaive.voteit.data.result.ResultRepository
import kotlinx.coroutines.CompletableDeferred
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
        val repository = CountingRepository()
        val state = ResultViewModel(repository, "q2").uiState.value
        assertTrue(state.access is ResultAccess.Locked)
        assertNull(state.voterStats)
        assertEquals(0, repository.statsCalls)
    }

    @Test fun visibleQuestionLoadsGroupedStats() {
        val state = stateFor("q1")
        val result = (state.access as ResultAccess.Visible).result
        val stats = (state.voterStats as VoterStatsUiState.Ready).dimensions
        val ages = stats.single { it.dimension == "age" }.groups
        assertTrue(ages.single { it.key == "unknown" }.participantCount!! >= 5)
        assertEquals(result.participantCount, ages.sumOf { it.participantCount!! })
        val suppressed = stats.single { it.dimension == "gender" }.groups.filter { it.suppressed }
        assertTrue(suppressed.isNotEmpty())
        assertTrue(suppressed.all { it.participantCount == null && it.counts.isEmpty() })
    }

    @Test fun hiddenDimensionDoesNotExposeGroups() {
        val stats = stateFor("q3").voterStats as VoterStatsUiState.Ready
        val country = stats.dimensions.single { it.dimension == "country" }
        assertTrue(country.hidden)
        assertTrue(country.groups.isEmpty())
    }

    @Test fun resultRemainsVisibleWhileStatsAreLoading() {
        val response = CompletableDeferred<VoterStats?>()
        val repository = CountingRepository().apply { statsResponse = { response.await() } }
        val viewModel = ResultViewModel(repository, "q1")
        val state = viewModel.uiState.value
        assertTrue(state.access is ResultAccess.Visible)
        assertFalse(state.isLoading)
        assertEquals(VoterStatsUiState.Loading, state.voterStats)
        response.complete(VoterStats(locked = false))
        assertTrue(viewModel.uiState.value.voterStats is VoterStatsUiState.Ready)
    }

    @Test fun statsFailureKeepsResultVisibleAndCanBeRetried() {
        val repository = CountingRepository()
        val response = repository.statsResponse
        repository.statsResponse = { error("Stats unavailable") }
        val viewModel = ResultViewModel(repository, "q1")
        val failed = viewModel.uiState.value
        assertTrue(failed.access is ResultAccess.Visible)
        assertFalse(failed.isError)
        assertEquals(VoterStatsUiState.Error, failed.voterStats)
        repository.statsResponse = response
        viewModel.retryVoterStats()
        assertTrue(viewModel.uiState.value.voterStats is VoterStatsUiState.Ready)
    }

    @Test fun lockedStatsResponseIsNotShown() {
        val repository = CountingRepository().apply { statsResponse = { VoterStats(locked = true) } }
        val state = ResultViewModel(repository, "q1").uiState.value
        assertTrue(state.access is ResultAccess.Visible)
        assertNull(state.voterStats)
    }

    @Test fun unknownQuestionIsNotFoundNotError() {
        val repository = CountingRepository()
        val state = ResultViewModel(repository, "missing").uiState.value
        assertNull(state.access)
        assertFalse(state.isError)
        assertFalse(state.isLoading)
        assertEquals(0, repository.statsCalls)
    }

    @Test fun refreshShowsNewOpinionCountWithoutLoading() {
        val repository = CountingRepository()
        val viewModel = ResultViewModel(repository, "q1")
        repository.extraOpinions = 1
        viewModel.refresh()
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(repository.baseCount + 1, (state.access as ResultAccess.Visible).result.opinionCount)
        assertEquals(1, repository.statsCalls)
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
        var statsCalls = 0
        var statsResponse: suspend (String) -> VoterStats? = fake::getVoterStats

        override suspend fun getResult(questionId: String): ResultAccess? {
            check(!fail)
            val visible = fake.getResult(questionId)
            if (visible !is ResultAccess.Visible) return visible
            baseCount = visible.result.opinionCount
            return ResultAccess.Visible(visible.result.copy(opinionCount = baseCount + extraOpinions))
        }

        override suspend fun getVoterStats(questionId: String): VoterStats? {
            statsCalls++
            return statsResponse(questionId)
        }
    }
}
