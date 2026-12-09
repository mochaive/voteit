package com.mochaive.voteit.data.question

import com.mochaive.voteit.core.model.NewQuestion
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

class SupabaseQuestionRepository(private val client: SupabaseClient) : QuestionRepository {
    /**
     * create_question RPC가 질문과 선택지를 한 트랜잭션으로 저장합니다 (PRD 6.4).
     * 선택지 방향은 서버가 입력 순서대로 정합니다 (PRD 2.1, 마이그레이션 create_question.sql).
     */
    override suspend fun createQuestion(question: NewQuestion): String =
        client.postgrest.rpc(
            "create_question",
            buildJsonObject {
                put("title", question.title)
                putJsonArray("interests") { question.interests.forEach { add(JsonPrimitive(it)) } }
                putJsonArray("options") { question.options.forEach { add(JsonPrimitive(it)) } }
            },
        ).decodeAs<String>()
}
