package com.mochaive.voteit.data.result

import com.mochaive.voteit.core.model.Question
import com.mochaive.voteit.core.model.ResultAccess
import com.mochaive.voteit.core.model.VoteResult
import com.mochaive.voteit.core.model.VoterStats
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class SupabaseResultRepository(private val client: SupabaseClient) : ResultRepository {
    override suspend fun getResult(questionId: String): ResultAccess? {
        val result = client.postgrest.rpc("get_result", buildJsonObject { put("question_id", questionId) })
        return parseResult(result.data)
    }

    override suspend fun getVoterStats(questionId: String): VoterStats? {
        val result = client.postgrest.rpc("get_voter_stats", buildJsonObject { put("p_question_id", questionId) })
        return json.decodeFromString<VoterStats?>(result.data)
    }
}

private val json = Json { ignoreUnknownKeys = true }

/**
 * `get_result`의 응답을 [ResultAccess]로 바꿉니다. 응답 모양은 마이그레이션 `get_result.sql` 머리 주석에 있습니다.
 * 질문이 없으면 null (PRD 9.4).
 */
internal fun parseResult(body: String): ResultAccess? {
    val element = json.parseToJsonElement(body)
    if (element is JsonNull) return null
    val obj = element.jsonObject
    return if (obj.getValue("locked").jsonPrimitive.boolean) {
        ResultAccess.Locked(json.decodeFromJsonElement(Question.serializer(), obj.getValue("question")))
    } else {
        ResultAccess.Visible(json.decodeFromJsonElement(VoteResult.serializer(), JsonObject(obj - "locked")))
    }
}
