package com.mochaive.voteit.feature.feed

import com.mochaive.voteit.core.model.Direction
import com.mochaive.voteit.core.model.ResultAccess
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
        assertEquals(11, state.questions.size)
        assertEquals("q2", state.currentFront?.id)
        assertNull(state.snackbar)
    }

    @Test fun unknownFocusShowsOneShotSnackbar() {
        val model = viewModel(focus = "missing")

        assertEquals(11, model.uiState.value.questions.size)
        assertEquals(FeedSnackbar.NOT_FOUND, model.uiState.value.snackbar)
        model.snackbarShown()
        assertNull(model.uiState.value.snackbar)
    }

    @Test fun initialLoadFailureCanRetryWithSameFocus() {
        val calls = mutableListOf<FeedRequest>()
        val model = viewModel(recordingFeed(calls) { if (it == 1) throw IOException() }, focus = "q2")

        assertTrue(model.uiState.value.isError)
        assertFalse(model.uiState.value.isLoading)
        model.retry()
        assertFalse(model.uiState.value.isError)
        assertEquals("q2", model.uiState.value.currentFront?.id)
        assertEquals(List(2) { FeedRequest(20, emptyList(), "q2") }, calls)
    }

    @Test fun successfulVoteMovesFrontToHistoryWithLoadedResult() {
        val fake = FakeFeedRepository()
        var voteRequest: Pair<String, String>? = null
        val feed = object : FeedRepository by fake {
            override suspend fun vote(questionId: String, optionId: String) {
                voteRequest = questionId to optionId
                fake.vote(questionId, optionId)
            }
        }
        val model = viewModel(feed)
        val questions = model.uiState.value.questions
        val question = questions.first()

        model.vote(Direction.RIGHT)

        val state = model.uiState.value
        assertEquals(question.id to question.options.single { it.direction == Direction.RIGHT }.id, voteRequest)
        assertEquals(questions.drop(1), state.questions)
        assertEquals(state.voted.lastIndex, state.position)
        assertNull(state.currentFront)
        assertNull(state.votingDirection)
        val back = state.voted.single()
        assertEquals(back, state.currentBack)
        assertEquals(question, back.question)
        assertEquals(Direction.RIGHT, back.direction)
        assertEquals(question.id, (back.result as CardResult.Loaded).result.question.id)
    }

    @Test fun suspendedVoteBlocksSkipAndAnotherVote() {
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
        val front = model.uiState.value.currentFront
        model.vote(Direction.LEFT)
        try {
            assertEquals(Direction.LEFT, model.uiState.value.votingDirection)
            model.skip()
            model.vote(Direction.RIGHT)
            assertEquals(front, model.uiState.value.currentFront)
            assertEquals(Direction.LEFT, model.uiState.value.votingDirection)
            assertEquals(1, voteCalls)
            assertEquals(0, skipCalls)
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
        assertTrue(state.voted.isEmpty())
        assertNull(state.votingDirection)
        assertEquals(FeedSnackbar.ERROR, state.snackbar)
    }

    @Test fun alreadyVotedQuestionFlipsLikeSuccessfulVote() = runTest {
        val feed = FakeFeedRepository()
        val model = viewModel(feed)
        val question = requireNotNull(model.uiState.value.currentFront)
        feed.vote(question.id, question.options.first().id)

        model.vote(Direction.LEFT)

        val state = model.uiState.value
        assertEquals(0, state.position)
        assertEquals(question, state.voted.single().question)
        assertTrue(state.currentBack?.result is CardResult.Loaded)
        assertFalse(question in state.questions)
        assertNull(state.snackbar)
    }

    @Test fun lockedAndMissingResultsAreUnavailable() {
        val locked = viewModel(focus = "q2")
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
        val fake = FakeResultRepository()
        val finishRetry = CompletableDeferred<Unit>()
        var calls = 0
        val result = object : ResultRepository by fake {
            override suspend fun getResult(questionId: String): ResultAccess? {
                if (++calls == 1) throw IOException()
                finishRetry.await()
                return fake.getResult(questionId)
            }
        }
        val model = viewModel(result = result)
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

    @Test fun lateResultUpdatesItsOwnHistoryCard() {
        val fake = FakeResultRepository()
        val finishFirstResult = CompletableDeferred<Unit>()
        val result = object : ResultRepository by fake {
            override suspend fun getResult(questionId: String): ResultAccess? {
                if (questionId == "q11") finishFirstResult.await()
                return fake.getResult(questionId)
            }
        }
        val model = viewModel(result = result, focus = "q11")
        model.vote(Direction.LEFT)
        try {
            model.next()
            model.vote(Direction.LEFT)
            assertEquals(CardResult.Loading, model.uiState.value.voted.first().result)
            assertTrue(model.uiState.value.currentBack?.result is CardResult.Loaded)
        } finally {
            finishFirstResult.complete(Unit)
        }
        val state = model.uiState.value
        assertEquals(1, state.position)
        assertEquals("q11", (state.voted.first().result as CardResult.Loaded).result.question.id)
        assertEquals("q10", (state.currentBack?.result as CardResult.Loaded).result.question.id)
    }

    @Test fun unusedDirectionDoesNotSaveVote() {
        var voteCalls = 0
        val feed = object : FeedRepository by FakeFeedRepository() {
            override suspend fun vote(questionId: String, optionId: String) {
                voteCalls++
            }
        }
        val model = viewModel(feed, focus = "q1")
        val before = model.uiState.value

        model.vote(Direction.DOWN)

        assertEquals(before, model.uiState.value)
        assertEquals(0, voteCalls)
    }

    @Test fun historyMovesOneVotedCardAtATimeAndNeverIncludesSkips() {
        val model = viewModel()
        val (first, second, skipped, fresh) = model.uiState.value.questions
        model.vote(Direction.LEFT)
        model.next()
        assertEquals(second, model.uiState.value.currentFront)
        model.vote(Direction.LEFT)

        model.previous()
        assertEquals(0, model.uiState.value.position)
        assertEquals(first, model.uiState.value.currentBack?.question)
        assertFalse(model.uiState.value.canGoPrevious)
        model.previous()
        assertEquals(0, model.uiState.value.position)
        model.next()
        assertEquals(second, model.uiState.value.currentBack?.question)
        assertTrue(model.uiState.value.canGoPrevious)
        model.next()
        assertNull(model.uiState.value.position)
        assertEquals(skipped, model.uiState.value.currentFront)
        model.skip()
        assertEquals(fresh, model.uiState.value.currentFront)
        assertEquals(listOf(first, second), model.uiState.value.voted.map { it.question })
    }

    @Test fun backIgnoresVoteAndSkipAndFrontIgnoresHistoryNavigation() {
        val model = viewModel()
        model.vote(Direction.LEFT)
        val backState = model.uiState.value
        model.vote(Direction.LEFT)
        model.skip()
        assertEquals(backState, model.uiState.value)

        model.next()
        val frontState = model.uiState.value
        model.next()
        model.previous()
        assertEquals(frontState, model.uiState.value)
    }

    @Test fun prefetchAtThreeExcludesHeldIdsAndStopsAfterEmptyPage() {
        val calls = mutableListOf<FeedRequest>()
        val model = viewModel(recordingFeed(calls))
        assertEquals(11, model.uiState.value.questions.size)
        model.vote(Direction.LEFT)
        model.next()
        repeat(6) { model.skip() }
        assertEquals(4, model.uiState.value.questions.size)
        assertEquals(1, calls.size)

        model.skip()

        val state = model.uiState.value
        assertEquals(3, state.questions.size)
        assertEquals(2, calls.size)
        assertEquals(FeedRequest(20, state.questions.map { it.id } + state.voted.map { it.question.id }, null), calls[1])
        repeat(3) { model.skip() }
        assertEquals(2, calls.size)
        assertTrue(model.uiState.value.questions.isEmpty())
        assertFalse(model.uiState.value.isError)
    }

    @Test fun suspendedPrefetchAppendsAfterMoreCardsAdvance() {
        val fake = FakeFeedRepository()
        val finishPrefetch = CompletableDeferred<Unit>()
        var calls = 0
        val feed = object : FeedRepository by fake {
            override suspend fun getFeed(limit: Int, excludeIds: List<String>, focusQuestionId: String?) =
                if (++calls == 1) fake.getFeed(limit, excludeIds, focusQuestionId).take(4)
                else {
                    finishPrefetch.await()
                    fake.getFeed(limit, excludeIds, focusQuestionId)
                }
        }
        val model = viewModel(feed)
        val initial = model.uiState.value.questions
        model.skip()
        try {
            assertTrue(model.uiState.value.isLoadingMore)
            model.skip()
            assertEquals(2, calls)
        } finally {
            finishPrefetch.complete(Unit)
        }
        val state = model.uiState.value
        assertFalse(state.isLoadingMore)
        assertEquals(9, state.questions.size)
        assertEquals(initial.drop(2), state.questions.take(2))
        assertEquals(9, state.questions.map { it.id }.distinct().size)
    }

    @Test fun suspendedSkipRemovesCardImmediatelyAndFailureIsSilent() {
        val finishSkip = CompletableDeferred<Unit>()
        val feed = object : FeedRepository by FakeFeedRepository() {
            override suspend fun skip(questionId: String) {
                finishSkip.await()
                throw IOException()
            }
        }
        val model = viewModel(feed)
        val second = model.uiState.value.questions[1]

        model.skip()
        try {
            assertEquals(second, model.uiState.value.currentFront)
            assertTrue(model.uiState.value.voted.isEmpty())
        } finally {
            finishSkip.complete(Unit)
        }
        assertEquals(second, model.uiState.value.currentFront)
        assertNull(model.uiState.value.snackbar)
    }

    @Test fun prefetchExcludesSkipStillBeingSaved() {
        val fake = FakeFeedRepository()
        val calls = mutableListOf<FeedRequest>()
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
        val first = model.uiState.value.questions.first()

        try {
            repeat(8) { model.skip() }
            assertEquals(first.id, pendingSkip)
            assertEquals(2, calls.size)
            assertTrue(first.id in calls[1].excludeIds)
            assertEquals(3, model.uiState.value.questions.size)
        } finally {
            finishSkip.complete(Unit)
        }
    }

    @Test fun prefetchFailureRetriesOnAdvanceThenNeedsExplicitRetryWhenExhausted() {
        val calls = mutableListOf<FeedRequest>()
        val feed = recordingFeed(calls) { if (it in 2..4) throw IOException() }
        val model = viewModel(feed)
        val voted = model.uiState.value.questions.first()
        model.vote(Direction.LEFT)
        model.next()
        repeat(7) { model.skip() }
        assertEquals(2, calls.size)
        assertEquals(FeedSnackbar.ERROR, model.uiState.value.snackbar)
        assertFalse(model.uiState.value.isError)

        model.snackbarShown()
        model.skip()
        assertEquals(3, calls.size)
        assertEquals(FeedSnackbar.ERROR, model.uiState.value.snackbar)
        repeat(2) { model.skip() }
        assertTrue(model.uiState.value.questions.isEmpty())
        assertTrue(model.uiState.value.isError)
        assertEquals(4, calls.size)

        model.retry()
        assertEquals(5, calls.size)
        assertEquals(FeedRequest(20, listOf(voted.id), null), calls.last())
        assertFalse(model.uiState.value.isError)
        assertFalse(model.uiState.value.isLoadingMore)
    }

    @Test fun refreshKeepsHistoryAndReloadsWithoutFocusOrExclusions() {
        val calls = mutableListOf<FeedRequest>()
        val finishRefresh = CompletableDeferred<Unit>()
        val model = viewModel(recordingFeed(calls) { if (it == 3) finishRefresh.await() }, focus = "q4")
        model.vote(Direction.LEFT)
        val history = model.uiState.value.voted
        model.next()
        repeat(model.uiState.value.questions.size) { model.skip() }

        model.refresh()
        try {
            val state = model.uiState.value
            assertTrue(state.isRefreshing)
            assertFalse(state.isLoading)
            assertEquals(history, state.voted)
            assertNull(state.position)
            assertEquals(3, calls.size)
            assertEquals(FeedRequest(20, emptyList(), null), calls.last())
        } finally {
            finishRefresh.complete(Unit)
        }
        assertFalse(model.uiState.value.isRefreshing)
        assertEquals(history, model.uiState.value.voted)
    }

    @Test fun refreshExcludesSkipStillBeingSaved() {
        val fake = FakeFeedRepository()
        val calls = mutableListOf<FeedRequest>()
        val finishSkip = CompletableDeferred<Unit>()
        val feed = object : FeedRepository by recordingFeed(calls, fake) {
            override suspend fun skip(questionId: String) {
                if (model.uiState.value.questions.isEmpty()) finishSkip.await()
                fake.skip(questionId)
            }
            lateinit var model: FeedViewModel
        }
        val model = viewModel(feed).also { feed.model = it }
        val last = model.uiState.value.questions.last()

        try {
            repeat(model.uiState.value.questions.size) { model.skip() }
            assertTrue(model.uiState.value.questions.isEmpty())
            model.refresh()
            assertTrue(last.id in calls.last().excludeIds)
            assertTrue(model.uiState.value.questions.none { it.id == last.id })
        } finally {
            finishSkip.complete(Unit)
        }
    }

    private fun viewModel(
        feed: FeedRepository = FakeFeedRepository(),
        result: ResultRepository = FakeResultRepository(),
        focus: String? = null,
    ) = FeedViewModel(feed, result, focusQuestionId = focus)

    private data class FeedRequest(val limit: Int, val excludeIds: List<String>, val focus: String?)

    private fun recordingFeed(
        calls: MutableList<FeedRequest>,
        fake: FeedRepository = FakeFeedRepository(),
        beforeFetch: suspend (Int) -> Unit = {},
    ): FeedRepository = object : FeedRepository by fake {
        override suspend fun getFeed(limit: Int, excludeIds: List<String>, focusQuestionId: String?) =
            run {
                calls += FeedRequest(limit, excludeIds, focusQuestionId)
                beforeFetch(calls.size)
                fake.getFeed(limit, excludeIds, focusQuestionId)
            }
    }
}
