package com.mochaive.voteit.feature.opinion

import com.mochaive.voteit.core.model.NewOpinion
import com.mochaive.voteit.data.opinion.FakeOpinionRepository
import com.mochaive.voteit.data.opinion.OpinionRepository
import com.mochaive.voteit.data.result.FakeResultRepository
import java.io.IOException
import java.time.ZoneId
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OpinionListViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun loadsNewestFirstWithOptions() {
        val state = OpinionListViewModel(FakeOpinionRepository(), FakeResultRepository(), "q1").uiState.value
        assertFalse(state.isLoading)
        assertEquals(listOf("opinion-2", "opinion-1"), state.opinions.map { it.id })
        assertTrue("q1-o1" in state.options)
    }

    @Test fun loadFailureShowsError() {
        val failing = object : OpinionRepository by FakeOpinionRepository() {
            override suspend fun listOpinions(questionId: String) = throw IOException()
        }
        val state = OpinionListViewModel(failing, FakeResultRepository(), "q1").uiState.value
        assertTrue(state.isError)
        assertFalse(state.isLoading)
    }

    @Test fun reloadsAfterOpinionPosted() = runTest {
        val repository = FakeOpinionRepository()
        val list = OpinionListViewModel(repository, FakeResultRepository(), "q1")
        val sheet = OpinionSheetViewModel(repository, "q1")
        sheet.onBodyChange("새 의견")
        sheet.submit(onSuccess = {}, onError = {})

        assertEquals(3, list.uiState.value.opinions.size)
        assertEquals("새 의견", list.uiState.value.opinions.first().body)
    }

    @Test fun otherQuestionPostDoesNotChangeList() = runTest {
        val repository = FakeOpinionRepository()
        val list = OpinionListViewModel(repository, FakeResultRepository(), "q1")
        repository.addOpinion(NewOpinion("q1", null, "다른 경로로 추가", true))
        OpinionEvents.notifyPosted("q5")
        assertEquals(2, list.uiState.value.opinions.size)
    }

    @Test fun dateFormat() {
        val zone = ZoneId.of("Asia/Seoul")
        val now = Instant.parse("2026-11-30T05:00:00Z") // 서울 14:00
        assertEquals("09:05", formatOpinionDate(Instant.parse("2026-11-30T00:05:00Z"), now, zone))
        assertEquals("11월 29일", formatOpinionDate(Instant.parse("2026-11-29T14:59:00Z"), now, zone))
        assertEquals("1월 3일", formatOpinionDate(Instant.parse("2026-01-03T03:00:00Z"), now, zone))
    }
}
