package com.mochaive.voteit.feature.feed

import com.mochaive.voteit.core.model.NewOpinion
import com.mochaive.voteit.core.model.NewQuestion
import com.mochaive.voteit.data.FakeData
import com.mochaive.voteit.data.FakeStore
import com.mochaive.voteit.data.feed.FakeFeedRepository
import com.mochaive.voteit.data.profile.FakeProfileRepository
import com.mochaive.voteit.data.auth.FakeAuthRepository
import com.mochaive.voteit.data.opinion.FakeOpinionRepository
import com.mochaive.voteit.data.question.FakeQuestionRepository
import com.mochaive.voteit.core.model.ResultAccess
import com.mochaive.voteit.data.result.FakeResultRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** PRD 5.3, 6.4: 게시 직후 Feed 맨 앞에 내 질문을 뒷면으로 한 번 보여 줍니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class PostedQuestionFeedTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val store = FakeStore()
    private val feed = FakeFeedRepository(store)
    private val result = FakeResultRepository(store)

    private suspend fun post() =
        FakeQuestionRepository(store).createQuestion(NewQuestion("점심 메뉴 골라 주세요", listOf("음식"), listOf("밥", "면", "빵")))

    @Test fun postedQuestionIsFirstCardOnItsBack() = runTest {
        val id = post()
        val state = FeedViewModel(feed, result, focusQuestionId = null, postedQuestionId = id).uiState.value

        val first = state.items.first()
        assertEquals(id, first.question.id)
        val back = state.currentBack!!
        assertNull(back.direction)
        val loaded = back.result as CardResult.Loaded
        assertEquals(0, loaded.result.participantCount)
        assertNull(loaded.result.myOptionId)
        assertEquals(1, state.items.count { it.question.id == id })
        assertTrue(state.items.drop(1).all { it.voted == null && it.question.authorId != FakeData.DEMO_USER_ID })
    }

    @Test fun reenteringFeedHidesPostedQuestion() = runTest {
        val id = post()
        val state = FeedViewModel(feed, result, focusQuestionId = null).uiState.value

        assertTrue(state.items.isNotEmpty())
        assertTrue(state.items.none { it.question.id == id })
    }

    @Test fun postedQuestionAppearsInMyQuestions() = runTest {
        val auth = FakeAuthRepository().apply { signIn(FakeData.DEMO_EMAIL, FakeData.DEMO_PASSWORD) }
        val id = post()

        assertEquals(id, FakeProfileRepository(auth, store).listMyQuestions().first().id)
    }

    @Test fun votedOptionIsMyChoice() = runTest {
        val question = feed.getFeed(20, emptyList(), null).first { it.options.size >= 3 }
        val option = question.options.last()
        feed.vote(question.id, option.id)

        assertEquals(option.id, (result.getResult(question.id) as ResultAccess.Visible).result.myOptionId)
    }

    @Test fun opinionCountMatchesOpinionList() = runTest {
        val opinions = FakeOpinionRepository(store)
        store.questions.forEach { question ->
            val visible = result.getResult(question.id) as? ResultAccess.Visible ?: return@forEach
            assertEquals(question.id, visible.result.opinionCount, opinions.listOpinions(question.id).size)
        }
        val id = store.votes.keys.first()
        opinions.addOpinion(NewOpinion(id, null, "새로 남긴 의견이에요", isAnonymous = true))
        assertEquals(opinions.listOpinions(id).size, (result.getResult(id) as ResultAccess.Visible).result.opinionCount)
    }
}
