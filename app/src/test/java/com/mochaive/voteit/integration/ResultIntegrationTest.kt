package com.mochaive.voteit.integration

import com.mochaive.voteit.core.model.OptionCount
import com.mochaive.voteit.core.model.ResultAccess
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ResultIntegrationTest {
    @Test fun resultIsLockedUntilVoteThenVisible() = runBlocking {
        val author = TestAccount.signUp()
        val voter = TestAccount.signUp()
        val title = uniqueTitle()
        val id = author.createQuestion(title)

        val locked = voter.result.getResult(id) as ResultAccess.Locked
        assertEquals(title, locked.question.title)
        val options = locked.question.options
        assertEquals(listOf("하나", "둘", "셋"), options.map { it.label })

        voter.feed.vote(id, options[2].id)
        val visible = (voter.result.getResult(id) as ResultAccess.Visible).result
        assertEquals(id, visible.question.id)
        assertEquals(1, visible.participantCount)
        assertEquals(options[2].id, visible.myOptionId)
        assertEquals(0, visible.opinionCount)
        assertEquals(
            listOf(OptionCount(options[0].id, 0), OptionCount(options[1].id, 0), OptionCount(options[2].id, 1)),
            visible.counts,
        )
    }

    @Test fun authorSeesResultWithoutVoting() = runBlocking {
        val author = TestAccount.signUp()
        val voter = TestAccount.signUp()
        val id = author.createQuestion()
        val firstOption = (voter.result.getResult(id) as ResultAccess.Locked).question.options[0].id
        voter.feed.vote(id, firstOption)

        val visible = (author.result.getResult(id) as ResultAccess.Visible).result
        assertNull(visible.myOptionId)
        assertEquals(1, visible.participantCount)
        assertEquals(listOf(1, 0, 0), visible.counts.map { it.count })
    }

    @Test fun unknownQuestionIsNull() = runBlocking {
        val account = TestAccount.signUp()
        assertNull(account.result.getResult(UUID.randomUUID().toString()))
    }
}
