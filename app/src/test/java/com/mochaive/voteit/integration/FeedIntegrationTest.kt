package com.mochaive.voteit.integration

import com.mochaive.voteit.core.model.Direction
import com.mochaive.voteit.core.model.ResultAccess
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedIntegrationTest {
    @Test fun othersQuestionAppearsWithOrderedOptionsButNotInAuthorFeed() = runBlocking {
        val author = TestAccount.signUp()
        val reader = TestAccount.signUp()
        val title = uniqueTitle()
        val id = author.createQuestion(title, options = listOf("짜장", "짬뽕", "볶음밥"))

        val card = reader.feed.getFeed(ALL, emptyList(), null).single { it.id == id }
        assertEquals(title, card.title)
        assertEquals(author.id(), card.authorId)
        assertEquals(listOf("음식"), card.interests)
        assertEquals(listOf("짜장", "짬뽕", "볶음밥"), card.options.map { it.label })
        assertEquals(listOf(Direction.LEFT, Direction.RIGHT, Direction.UP), card.options.map { it.direction })

        assertFalse(author.feed.getFeed(ALL, emptyList(), null).any { it.id == id })
    }

    @Test fun excludeIdsRemovesQuestion() = runBlocking {
        val author = TestAccount.signUp()
        val reader = TestAccount.signUp()
        val id = author.createQuestion()

        assertTrue(reader.feed.getFeed(ALL, emptyList(), null).any { it.id == id })
        assertFalse(reader.feed.getFeed(ALL, listOf(id), null).any { it.id == id })
    }

    @Test fun focusQuestionComesFirstOnlyInFirstBatch() = runBlocking {
        val author = TestAccount.signUp()
        val reader = TestAccount.signUp()
        val focus = author.createQuestion()
        val newer = author.createQuestion()

        assertEquals(focus, reader.feed.getFeed(1, emptyList(), focus).single().id)
        val later = reader.feed.getFeed(ALL, listOf(newer), focus).map { it.id }
        assertTrue(focus in later)
        assertFalse(newer in later)
    }

    @Test fun voteRemovesQuestionAndRepeatedVoteSucceeds() = runBlocking {
        val author = TestAccount.signUp()
        val reader = TestAccount.signUp()
        val id = author.createQuestion()
        val card = reader.feed.getFeed(1, emptyList(), id).single()

        reader.feed.vote(id, card.options[1].id)
        reader.feed.vote(id, card.options[1].id)

        assertFalse(reader.feed.getFeed(ALL, emptyList(), null).any { it.id == id })
        val result = (reader.result.getResult(id) as ResultAccess.Visible).result
        assertEquals(card.options[1].id, result.myOptionId)
        assertEquals(1, result.participantCount)
    }

    @Test fun skipRemovesQuestionAndRepeatedSkipSucceeds() = runBlocking {
        val author = TestAccount.signUp()
        val reader = TestAccount.signUp()
        val id = author.createQuestion()

        reader.feed.skip(id)
        reader.feed.skip(id)

        assertFalse(reader.feed.getFeed(ALL, emptyList(), null).any { it.id == id })
        assertEquals(emptyList<Any>(), reader.profile.listMyVotes())
    }

    private companion object {
        const val ALL = 1000
    }
}
