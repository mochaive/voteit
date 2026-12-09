package com.mochaive.voteit.integration

import com.mochaive.voteit.core.model.Gender
import com.mochaive.voteit.core.model.NewOpinion
import com.mochaive.voteit.core.model.ResultAccess
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpinionIntegrationTest {
    @Test fun anonymousOpinionHidesAuthorAndLockedReaderSeesNothing() = runBlocking {
        val author = TestAccount.signUp()
        val voter = TestAccount.signUp()
        val stranger = TestAccount.signUp()
        voter.profile.saveProfile("의견쓴이", listOf("음식"), 2000, Gender.UNDISCLOSED, "KR")
        val id = author.createQuestion()
        val options = (voter.result.getResult(id) as ResultAccess.Locked).question.options
        voter.feed.vote(id, options[0].id)

        voter.opinion.addOpinion(NewOpinion(id, options[0].id, "익명 의견", isAnonymous = true))
        voter.opinion.addOpinion(NewOpinion(id, null, "이름 의견", isAnonymous = false))

        val opinions = author.opinion.listOpinions(id)
        assertEquals(listOf("이름 의견", "익명 의견"), opinions.map { it.body })
        val (named, anonymous) = opinions
        assertFalse(named.isAnonymous)
        assertEquals(voter.id(), named.userId)
        assertEquals("의견쓴이", named.nickname)
        assertNull(named.optionId)
        assertTrue(anonymous.isAnonymous)
        assertNull(anonymous.userId)
        assertNull(anonymous.nickname)
        assertEquals(options[0].id, anonymous.optionId)

        assertEquals(opinions.map { it.id }, voter.opinion.listOpinions(id).map { it.id })
        assertEquals(emptyList<Any>(), stranger.opinion.listOpinions(id))
    }

    @Test fun listOpinionsResponseHasNoAuthorKeysForAnonymous() = runBlocking {
        val author = TestAccount.signUp()
        val voter = TestAccount.signUp()
        voter.profile.saveProfile("숨을이", listOf("음식"), 2000, Gender.UNDISCLOSED, "KR")
        val id = author.createQuestion()
        voter.opinion.addOpinion(NewOpinion(id, null, "익명 의견", isAnonymous = true))

        val raw = author.client.postgrest
            .rpc("list_opinions", buildJsonObject { put("question_id", id) })
            .decodeAs<JsonArray>()
        val row = raw.single().jsonObject
        assertTrue(row.getValue("is_anonymous").jsonPrimitive.boolean)
        assertFalse("user_id" in row)
        assertFalse("nickname" in row)
        assertFalse(raw.toString().contains(voter.id()))
        assertFalse(raw.toString().contains("숨을이"))
    }
}
