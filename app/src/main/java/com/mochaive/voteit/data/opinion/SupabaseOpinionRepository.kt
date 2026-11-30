package com.mochaive.voteit.data.opinion

import com.mochaive.voteit.core.model.NewOpinion
import com.mochaive.voteit.core.model.Opinion
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupabaseOpinionRepository(private val client: SupabaseClient) : OpinionRepository {
    /**
     * list_opinions RPC (definer). 권한이 없으면 빈 목록입니다.
     * 익명 의견에는 user_id·nickname 키가 없어 [Opinion.userId]·[Opinion.nickname]이 null입니다 (PRD 2.3).
     */
    override suspend fun listOpinions(questionId: String): List<Opinion> =
        client.postgrest.rpc("list_opinions", buildJsonObject { put("question_id", questionId) })
            .decodeList<Opinion>()

    /** user_id는 DB 기본값 auth.uid()가 채웁니다. RLS는 본인 이름으로만 추가를 허용합니다. */
    override suspend fun addOpinion(opinion: NewOpinion) {
        client.postgrest.from("opinions").insert(opinion)
    }
}
