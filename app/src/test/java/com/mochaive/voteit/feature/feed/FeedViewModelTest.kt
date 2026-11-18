package com.mochaive.voteit.feature.feed

import com.mochaive.voteit.data.feed.FakeFeedRepository
import com.mochaive.voteit.data.feed.FeedRepository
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
class FeedViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun focusedQuestionComesFirst() {
        val state = FeedViewModel(FakeFeedRepository(), focusQuestionId = "q2").uiState.value
        assertFalse(state.isLoading)
        assertEquals("q2", state.questions.first().id)
    }

    @Test fun loadFailureShowsError() {
        val failing = object : FeedRepository by FakeFeedRepository() {
            override suspend fun getFeed(limit: Int, excludeIds: List<String>, focusQuestionId: String?) =
                throw IOException()
        }
        val state = FeedViewModel(failing, focusQuestionId = null).uiState.value
        assertTrue(state.isError)
        assertFalse(state.isLoading)
    }

    @Test fun skipFailureStillMovesToNextQuestion() {
        val failing = object : FeedRepository by FakeFeedRepository() {
            override suspend fun skip(questionId: String) = throw IOException()
        }
        val viewModel = FeedViewModel(failing, focusQuestionId = null)
        val second = viewModel.uiState.value.questions[1]
        viewModel.skip()
        assertEquals(second, viewModel.uiState.value.questions.first())
        assertFalse(viewModel.uiState.value.isSkipping)
    }
}
