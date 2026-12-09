package com.mochaive.voteit.integration

import com.mochaive.voteit.core.model.Direction
import com.mochaive.voteit.core.model.Gender
import com.mochaive.voteit.core.model.NewOpinion
import com.mochaive.voteit.core.model.ResultAccess
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileIntegrationTest {
    @Test fun newAccountProfileIsIncomplete() = runBlocking {
        val account = TestAccount.signUp()
        val profile = account.profile.getMyProfile()!!
        assertEquals(account.id(), profile.id)
        assertFalse(profile.isComplete)
        assertEquals(emptyList<String>(), profile.interests)
    }

    @Test fun saveProfileCompletesItAndUpdateInterestsKeepsNickname() = runBlocking {
        val account = TestAccount.signUp()
        account.profile.saveProfile("테스트닉", listOf("음식", "게임"), 2000, Gender.UNDISCLOSED, "KR")

        val saved = account.profile.getMyProfile()!!
        assertTrue(saved.isComplete)
        assertEquals("테스트닉", saved.nickname)
        assertEquals(listOf("음식", "게임"), saved.interests)
        assertEquals(2000, saved.birthYear)
        assertEquals(Gender.UNDISCLOSED, saved.gender)
        assertEquals("KR", saved.country)

        account.profile.updateInterests(listOf("여행"))
        val updated = account.profile.getMyProfile()!!
        assertEquals("테스트닉", updated.nickname)
        assertEquals(listOf("여행"), updated.interests)
    }

    @Test fun myListsHoldOnlyOwnRowsNewestFirst() = runBlocking {
        val author = TestAccount.signUp()
        val voter = TestAccount.signUp()
        val other = TestAccount.signUp()
        val first = author.createQuestion()
        val second = author.createQuestion()
        val firstOptions = options(voter, first)
        val secondOptions = options(voter, second)

        voter.feed.vote(first, firstOptions[0].id)
        voter.feed.vote(second, secondOptions[1].id)
        other.feed.vote(first, firstOptions[2].id)
        voter.opinion.addOpinion(NewOpinion(first, null, "첫 의견", isAnonymous = true))
        voter.opinion.addOpinion(NewOpinion(second, null, "둘째 의견", isAnonymous = false))
        other.opinion.addOpinion(NewOpinion(first, null, "남의 의견", isAnonymous = false))

        val votes = voter.profile.listMyVotes()
        assertEquals(listOf(second, first), votes.map { it.questionId })
        assertEquals(listOf("둘", "하나"), votes.map { it.optionLabel })
        assertEquals(listOf(Direction.RIGHT, Direction.LEFT), votes.map { it.direction })
        assertEquals(titles(author, second, first), votes.map { it.questionTitle })

        val opinions = voter.profile.listMyOpinions()
        assertEquals(listOf("둘째 의견", "첫 의견"), opinions.map { it.body })
        assertEquals(listOf(false, true), opinions.map { it.isAnonymous })
        assertEquals(listOf(second, first), opinions.map { it.questionId })
        assertEquals(titles(author, second, first), opinions.map { it.questionTitle })

        val questions = author.profile.listMyQuestions()
        assertEquals(listOf(second, first), questions.map { it.id })
        assertEquals(listOf(1, 2), questions.map { it.participantCount })
        assertEquals(emptyList<Any>(), voter.profile.listMyQuestions())
    }

    private suspend fun options(account: TestAccount, questionId: String) =
        (account.result.getResult(questionId) as ResultAccess.Locked).question.options

    private suspend fun titles(author: TestAccount, vararg ids: String): List<String> {
        val byId = author.profile.listMyQuestions().associate { it.id to it.title }
        return ids.map { byId.getValue(it) }
    }
}
