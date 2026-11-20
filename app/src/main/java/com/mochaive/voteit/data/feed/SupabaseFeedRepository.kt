package com.mochaive.voteit.data.feed

import com.mochaive.voteit.core.model.Question
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

class SupabaseFeedRepository(private val client: SupabaseClient) : FeedRepository {
    override suspend fun getFeed(
        limit: Int,
        excludeIds: List<String>,
        focusQuestionId: String?,
    ): List<Question> {
        val params = buildJsonObject {
            put("limit", limit)
            putJsonArray("exclude_ids") { excludeIds.forEach { add(JsonPrimitive(it)) } }
            put("focus_question_id", focusQuestionId?.let(::JsonPrimitive) ?: JsonNull)
        }
        return client.postgrest.rpc("get_feed", params) {
            select(Columns.raw("*, options(*)"))
            order("position", Order.ASCENDING, referencedTable = "options")
        }.decodeList<Question>()
    }

    override suspend fun vote(questionId: String, optionId: String) = insertIgnoringDuplicate(
        "votes",
        buildJsonObject {
            put("question_id", questionId)
            put("option_id", optionId)
        },
    )

    override suspend fun skip(questionId: String) =
        insertIgnoringDuplicate("skips", buildJsonObject { put("question_id", questionId) })

    /**
     * `user_id`는 DB 기본값 `auth.uid()`가 채웁니다.
     * `(user_id, question_id)`가 이미 있으면(다른 기기에서 이미 투표·건너뛰기) 성공으로 처리합니다 (PRD 5.5 3-b).
     */
    private suspend fun insertIgnoringDuplicate(table: String, row: JsonObject) {
        try {
            client.postgrest.from(table).insert(row)
        } catch (e: PostgrestRestException) {
            if (e.code != UNIQUE_VIOLATION) throw e
        }
    }

    private companion object {
        const val UNIQUE_VIOLATION = "23505"
    }
}
