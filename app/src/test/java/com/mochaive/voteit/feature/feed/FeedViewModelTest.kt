package com.mochaive.voteit.feature.feed

import com.mochaive.voteit.core.model.Direction
import com.mochaive.voteit.core.model.Question
import com.mochaive.voteit.core.model.ResultAccess
import com.mochaive.voteit.data.FakeStore
import com.mochaive.voteit.data.feed.FakeFeedRepository
import com.mochaive.voteit.data.feed.FeedRepository
import com.mochaive.voteit.data.result.FakeResultRepository
import com.mochaive.voteit.data.result.ResultRepository
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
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
class FeedViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun focusedQuestionComesFirst() {
        val calls = mutableListOf<FeedRequest>()
        val state = viewModel(recordingFeed(calls), focus = "q2").uiState.value

        assertEquals(listOf(FeedRequest(20, emptyList(), "q2")), calls)
        assertFalse(state.isLoading)
        assertEquals(0, state.index)
        assertEquals(20, state.items.size)
        assertEquals("q2", state.currentFront?.id)
        assertNull(state.snackbar)
    }

    @Test fun unknownFocusShowsOneShotSnackbar() {
        val model = viewModel(focus = "missing")

        assertTrue(model.uiState.value.items.isNotEmpty())
        assertEquals(FeedSnackbar.NOT_FOUND, model.uiState.value.snackbar)
        model.snackbarShown()
        assertNull(model.uiState.value.snackbar)
    }

    @Test fun initialLoadFailureCanRetryWithSameFocus() {
        val calls = mutableListOf<FeedRequest>()
        val model = viewModel(recordingFeed(calls) { request, questions ->
            if (request == 1) throw IOException()
            questions
        }, focus = "q2")

        assertTrue(model.uiState.value.isError)
        assertFalse(model.uiState.value.isLoading)
        model.retry()
        assertFalse(model.uiState.value.isError)
        assertEquals("q2", model.uiState.value.currentFront?.id)
        assertEquals(List(2) { FeedRequest(20, emptyList(), "q2") }, calls)
    }

    @Test fun successfulVoteFlipsInPlaceWithLoadedResult() {
        val store = FakeStore()
        val fake = FakeFeedRepository(store)
        var voteRequest: Pair<String, String>? = null
        val feed = object : FeedRepository by fake {
            override suspend fun vote(questionId: String, optionId: String) {
                voteRequest = questionId to optionId
                fake.vote(questionId, optionId)
            }
        }
        val model = viewModel(feed, store = store)
        model.next()
        val before = model.uiState.value
        val question = requireNotNull(before.currentFront)

        model.vote(Direction.RIGHT)

        val state = model.uiState.value
        val option = question.options.single { it.direction == Direction.RIGHT }
        assertEquals(question.id to option.id, voteRequest)
        assertEquals(before.items.map { it.question }, state.items.map { it.question })
        assertEquals(1, state.index)
        assertNull(state.currentFront)
        assertNull(state.votingDirection)
        val back = requireNotNull(state.currentBack)
        assertEquals(FeedItem(question, back), state.items[1])
        assertEquals(question, back.question)
        assertEquals(Direction.RIGHT, back.direction)
        val result = (back.result as CardResult.Loaded).result
        assertEquals(question.id, result.question.id)
        assertEquals(option.id, result.myOptionId)
    }

    @Test fun suspendedVoteBlocksBothPagingDirectionsAndAnotherVote() {
        val fake = FakeFeedRepository()
        val finishVote = CompletableDeferred<Unit>()
        var voteCalls = 0
        var skipCalls = 0
        val feed = object : FeedRepository by fake {
            override suspend fun vote(questionId: String, optionId: String) {
                voteCalls++
                finishVote.await()
                fake.vote(questionId, optionId)
            }

            override suspend fun skip(questionId: String) {
                skipCalls++
                fake.skip(questionId)
            }
        }
        val model = viewModel(feed)
        model.next()
        val front = model.uiState.value.currentFront
        model.vote(Direction.LEFT)
        try {
            assertEquals(Direction.LEFT, model.uiState.value.votingDirection)
            model.next()
            model.previous()
            model.vote(Direction.RIGHT)
            assertEquals(front, model.uiState.value.currentFront)
            assertEquals(Direction.LEFT, model.uiState.value.votingDirection)
            assertEquals(1, voteCalls)
            assertEquals(1, model.uiState.value.index)
            assertEquals(1, skipCalls)
        } finally {
            finishVote.complete(Unit)
        }
        assertEquals(front, model.uiState.value.currentBack?.question)
    }

    @Test fun failedVoteKeepsFrontAndShowsSnackbar() {
        val feed = object : FeedRepository by FakeFeedRepository() {
            override suspend fun vote(questionId: String, optionId: String) = throw IOException()
        }
        val model = viewModel(feed)
        val front = model.uiState.value.currentFront

        model.vote(Direction.LEFT)

        val state = model.uiState.value
        assertEquals(front, state.currentFront)
        assertNull(state.currentBack)
        assertNull(state.votingDirection)
        assertEquals(FeedSnackbar.ERROR, state.snackbar)
    }

    @Test fun alreadyVotedQuestionFlipsLikeSuccessfulVote() = runTest {
        val store = FakeStore()
        val feed = FakeFeedRepository(store)
        val model = viewModel(feed, focus = "q2", store = store)
        val question = requireNotNull(model.uiState.value.currentFront)
        feed.vote(question.id, question.options.first().id)

        model.vote(Direction.LEFT)

        val state = model.uiState.value
        assertEquals(0, state.index)
        assertEquals(question, state.currentBack?.question)
        assertTrue(state.currentBack?.result is CardResult.Loaded)
        assertNull(state.currentFront)
        assertNull(state.snackbar)
    }

    @Test fun votedBackDoesNotSaveAnotherVote() {
        val fake = FakeFeedRepository()
        var calls = 0
        val feed = object : FeedRepository by fake {
            override suspend fun vote(questionId: String, optionId: String) {
                calls++
                fake.vote(questionId, optionId)
            }
        }
        val model = viewModel(feed)
        model.vote(Direction.LEFT)
        val backState = model.uiState.value

        model.vote(Direction.RIGHT)

        assertEquals(backState, model.uiState.value)
        assertEquals(1, calls)
    }

    @Test fun lockedAndMissingResultsAreUnavailable() {
        val locked = viewModel(result = FakeResultRepository(), focus = "q2")
        locked.vote(Direction.LEFT)
        assertEquals("q2", locked.uiState.value.currentBack?.question?.id)
        assertEquals(CardResult.Unavailable, locked.uiState.value.currentBack?.result)

        var calls = 0
        val missing = object : ResultRepository by FakeResultRepository() {
            override suspend fun getResult(questionId: String): ResultAccess? {
                calls++
                return null
            }
        }
        val model = viewModel(result = missing)
        model.vote(Direction.LEFT)
        assertEquals(CardResult.Unavailable, model.uiState.value.currentBack?.result)
        model.retryResult()
        assertEquals(1, calls)
    }

    @Test fun failedResultCanRetryAndLoad() {
        val store = FakeStore()
        val fake = FakeResultRepository(store)
        val finishRetry = CompletableDeferred<Unit>()
        var calls = 0
        val result = object : ResultRepository by fake {
            override suspend fun getResult(questionId: String): ResultAccess? {
                if (++calls == 1) throw IOException()
                finishRetry.await()
                return fake.getResult(questionId)
            }
        }
        val model = viewModel(result = result, store = store)
        model.vote(Direction.LEFT)
        assertEquals(CardResult.Failed, model.uiState.value.currentBack?.result)

        try {
            model.retryResult()
            assertEquals(CardResult.Loading, model.uiState.value.currentBack?.result)
            model.retryResult()
            assertEquals(2, calls)
        } finally {
            finishRetry.complete(Unit)
        }
        assertTrue(model.uiState.value.currentBack?.result is CardResult.Loaded)
    }

    @Test fun lateResultUpdatesItsOwnItem() {
        val store = FakeStore()
        val fake = FakeResultRepository(store)
        val finishFirstResult = CompletableDeferred<Unit>()
        val result = object : ResultRepository by fake {
            override suspend fun getResult(questionId: String): ResultAccess? {
                if (questionId == "q11") finishFirstResult.await()
                return fake.getResult(questionId)
            }
        }
        val model = viewModel(result = result, focus = "q11", store = store)
        val nextQuestionId = model.uiState.value.items[1].question.id
        model.vote(Direction.LEFT)
        try {
            model.next()
            model.vote(Direction.LEFT)
            assertEquals(CardResult.Loading, model.uiState.value.items.first().voted?.result)
            assertTrue(model.uiState.value.currentBack?.result is CardResult.Loaded)
        } finally {
            finishFirstResult.complete(Unit)
        }
        val state = model.uiState.value
        assertEquals(1, state.index)
        assertEquals("q11", (state.items.first().voted?.result as CardResult.Loaded).result.question.id)
        assertEquals(nextQuestionId, (state.currentBack?.result as CardResult.Loaded).result.question.id)
    }

    @Test fun unusedDirectionDoesNotSaveVote() {
        var voteCalls = 0
        val feed = object : FeedRepository by FakeFeedRepository() {
            override suspend fun vote(questionId: String, optionId: String) {
                voteCalls++
            }
        }
        val model = viewModel(feed, focus = "q13")
        val before = model.uiState.value

        model.vote(Direction.DOWN)

        assertEquals(before, model.uiState.value)
        assertEquals(0, voteCalls)
    }

    @Test fun pagingRetainsPassedFrontsAndBacksInOrder() {
        val model = viewModel()
        val (first, second, third) = model.uiState.value.items.map { it.question }
        model.previous()
        assertEquals(0, model.uiState.value.index)
        assertFalse(model.uiState.value.hasPrevious)
        assertTrue(model.uiState.value.hasNext)

        model.next()
        assertEquals(second, model.uiState.value.currentFront)
        assertTrue(model.uiState.value.hasPrevious)
        model.vote(Direction.LEFT)
        val secondBack = requireNotNull(model.uiState.value.currentBack)
        model.next()
        assertEquals(third, model.uiState.value.currentFront)

        model.previous()
        assertEquals(1, model.uiState.value.index)
        assertEquals(secondBack, model.uiState.value.currentBack)
        model.previous()
        assertEquals(0, model.uiState.value.index)
        assertEquals(first, model.uiState.value.currentFront)
        assertNull(model.uiState.value.currentBack)
    }

    @Test fun advancingPastVotedCardDoesNotSkipIt() {
        val skips = mutableListOf<String>()
        val feed = object : FeedRepository by FakeFeedRepository() {
            override suspend fun skip(questionId: String) {
                skips += questionId
            }
        }
        val model = viewModel(feed)
        val second = model.uiState.value.items[1].question
        model.vote(Direction.LEFT)
        model.next()
        model.next()

        assertEquals(listOf(second.id), skips)
    }

    @Test fun suspendedSkipDoesNotBlockAndFailureIsSilentAndNotRetried() {
        val finishSkip = CompletableDeferred<Unit>()
        val skips = mutableListOf<String>()
        val feed = object : FeedRepository by FakeFeedRepository() {
            override suspend fun skip(questionId: String) {
                skips += questionId
                finishSkip.await()
                throw IOException()
            }
        }
        val model = viewModel(feed)
        val (first, second) = model.uiState.value.items.map { it.question }

        try {
            model.next()
            assertEquals(second, model.uiState.value.currentFront)
            assertEquals(listOf(first.id), skips)
            model.previous()
            assertEquals(first, model.uiState.value.currentFront)
            model.next()
            assertEquals(listOf(first.id), skips)
        } finally {
            finishSkip.complete(Unit)
        }

        assertNull(model.uiState.value.snackbar)
        model.previous()
        model.next()
        assertEquals(listOf(first.id), skips)
        assertEquals(second, model.uiState.value.currentFront)
        assertFalse(model.uiState.value.isError)
    }

    @Test fun prefetchAtThreeExcludesAllHeldIdsIncludingAnInFlightSkip() {
        val calls = mutableListOf<FeedRequest>()
        val fake = FakeFeedRepository()
        val finishSkip = CompletableDeferred<Unit>()
        var pendingSkip: String? = null
        val feed = object : FeedRepository by recordingFeed(calls, fake) {
            override suspend fun skip(questionId: String) {
                if (pendingSkip == null) {
                    pendingSkip = questionId
                    finishSkip.await()
                }
                fake.skip(questionId)
            }
        }
        val model = viewModel(feed)
        val heldIds = model.uiState.value.items.map { it.question.id }
        model.vote(Direction.LEFT)

        try {
            repeat(heldIds.size - 4) { model.next() }
            assertEquals(4, model.uiState.value.items.size - model.uiState.value.index)
            assertEquals(1, calls.size)
            assertEquals(heldIds[1], pendingSkip)

            model.next()

            assertEquals(heldIds.size - 3, model.uiState.value.index)
            assertTrue(model.uiState.value.items.size > heldIds.size)
            assertEquals(2, calls.size)
            assertEquals(FeedRequest(20, heldIds, null), calls.last())
        } finally {
            finishSkip.complete(Unit)
        }
    }

    @Test fun emptyPrefetchStopsRequestsAndAdvancingReachesStableEndPage() {
        val calls = mutableListOf<FeedRequest>()
        val model = viewModel(recordingFeed(calls) { request, questions ->
            if (request == 1) questions else emptyList()
        })
        val held = model.uiState.value.items
        repeat(held.lastIndex) { model.next() }

        assertEquals(held.last(), model.uiState.value.current)
        assertTrue(model.uiState.value.hasPrevious)
        assertFalse(model.uiState.value.hasNext)
        model.next()

        val end = model.uiState.value
        assertEquals(held.size, end.index)
        assertEquals(held, end.items)
        assertNull(end.current)
        assertTrue(end.hasPrevious)
        assertFalse(end.hasNext)
        assertFalse(end.isLoadingMore)
        assertFalse(end.isError)
        model.next()
        assertEquals(end, model.uiState.value)
        model.previous()
        assertEquals(held.last(), model.uiState.value.current)
        assertEquals(2, calls.size)
    }

    @Test fun suspendedPrefetchAppendsAtEndAndRevealsTheFirstNewCard() {
        val calls = mutableListOf<FeedRequest>()
        val finishPrefetch = CompletableDeferred<Unit>()
        val feed = recordingFeed(calls) { request, questions ->
            if (request == 1) questions.take(4)
            else {
                finishPrefetch.await()
                questions
            }
        }
        val model = viewModel(feed)
        val initial = model.uiState.value.items

        try {
            repeat(initial.size) { model.next() }
            val state = model.uiState.value
            assertEquals(initial.size, state.index)
            assertNull(state.current)
            assertTrue(state.isLoadingMore)
            assertFalse(state.isError)
            assertEquals(2, calls.size)
        } finally {
            finishPrefetch.complete(Unit)
        }
        val state = model.uiState.value
        assertFalse(state.isLoadingMore)
        assertEquals(initial, state.items.take(initial.size))
        assertEquals(initial.size, state.index)
        assertEquals(state.items[initial.size].question, state.currentFront)
    }

    @Test fun prefetchFailureRetriesOnAdvanceThenNeedsExplicitRetryWhenExhausted() {
        val calls = mutableListOf<FeedRequest>()
        val feed = recordingFeed(calls) { request, questions ->
            if (request in 2..4) throw IOException()
            questions
        }
        val model = viewModel(feed)
        val heldIds = model.uiState.value.items.map { it.question.id }
        repeat(heldIds.size - 3) { model.next() }
        assertEquals(2, calls.size)
        assertEquals(FeedSnackbar.ERROR, model.uiState.value.snackbar)
        assertFalse(model.uiState.value.isError)

        model.snackbarShown()
        model.vote(Direction.LEFT)
        assertEquals(2, calls.size)
        model.next()
        assertEquals(3, calls.size)
        assertEquals(FeedSnackbar.ERROR, model.uiState.value.snackbar)
        repeat(2) { model.next() }
        assertEquals(heldIds.size, model.uiState.value.index)
        assertNull(model.uiState.value.current)
        assertTrue(model.uiState.value.isError)
        assertEquals(4, calls.size)

        model.retry()
        assertEquals(5, calls.size)
        assertEquals(FeedRequest(20, heldIds, null), calls.last())
        assertFalse(model.uiState.value.isError)
        assertFalse(model.uiState.value.isLoadingMore)
    }

    @Test fun smallInitialPagePrefetchesAndLateFailureShowsEndPageError() {
        val calls = mutableListOf<FeedRequest>()
        val finishPrefetch = CompletableDeferred<Unit>()
        val feed = recordingFeed(calls) { request, questions ->
            if (request == 1) questions.take(3)
            else {
                finishPrefetch.await()
                throw IOException()
            }
        }
        val model = viewModel(feed)

        try {
            assertEquals(2, calls.size)
            repeat(3) { model.next() }
            assertEquals(3, model.uiState.value.index)
            assertTrue(model.uiState.value.isLoadingMore)
            assertFalse(model.uiState.value.isError)
        } finally {
            finishPrefetch.complete(Unit)
        }
        assertFalse(model.uiState.value.isLoadingMore)
        assertTrue(model.uiState.value.isError)
        assertEquals(FeedSnackbar.ERROR, model.uiState.value.snackbar)
    }

    @Test fun endPageRefreshAppendsWithHeldIdsWithoutReusingFocus() {
        val calls = mutableListOf<FeedRequest>()
        val finishRefresh = CompletableDeferred<Unit>()
        val feed = recordingFeed(calls) { request, questions ->
            when (request) {
                1 -> questions.take(4)
                2 -> emptyList()
                else -> {
                    finishRefresh.await()
                    questions
                }
            }
        }
        val model = viewModel(feed, focus = "q10")
        model.refresh()
        assertEquals(1, calls.size)
        model.vote(Direction.LEFT)
        val held = model.uiState.value.items
        repeat(held.size) { model.next() }

        try {
            model.refresh()
            model.refresh()
            val state = model.uiState.value
            assertTrue(state.isRefreshing)
            assertFalse(state.isLoading)
            assertFalse(state.isLoadingMore)
            assertEquals(held, state.items)
            assertEquals(held.size, state.index)
            assertEquals(3, calls.size)
            assertEquals(FeedRequest(20, held.map { it.question.id }, null), calls.last())
        } finally {
            finishRefresh.complete(Unit)
        }
        val state = model.uiState.value
        assertFalse(state.isRefreshing)
        assertEquals(held, state.items.take(held.size))
        assertEquals(held.size, state.index)
        assertEquals(state.items[held.size].question, state.currentFront)
    }

    private fun viewModel(
        feed: FeedRepository? = null,
        result: ResultRepository? = null,
        focus: String? = null,
        store: FakeStore = FakeStore(),
    ) = FeedViewModel(feed ?: FakeFeedRepository(store), result ?: FakeResultRepository(store), focusQuestionId = focus)

    private data class FeedRequest(val limit: Int, val excludeIds: List<String>, val focus: String?)

    private fun recordingFeed(
        calls: MutableList<FeedRequest>,
        fake: FeedRepository = FakeFeedRepository(),
        page: suspend (Int, List<Question>) -> List<Question> = { _, questions -> questions },
    ): FeedRepository = object : FeedRepository by fake {
        override suspend fun getFeed(limit: Int, excludeIds: List<String>, focusQuestionId: String?): List<Question> {
            calls += FeedRequest(limit, excludeIds, focusQuestionId)
            return page(calls.size, fake.getFeed(limit, excludeIds, focusQuestionId))
        }
    }
}
