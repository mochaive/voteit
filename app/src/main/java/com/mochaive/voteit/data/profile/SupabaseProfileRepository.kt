package com.mochaive.voteit.data.profile

import com.mochaive.voteit.core.model.Gender
import com.mochaive.voteit.core.model.MyOpinion
import com.mochaive.voteit.core.model.MyQuestion
import com.mochaive.voteit.core.model.MyVote
import com.mochaive.voteit.core.model.Profile
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

class SupabaseProfileRepository(private val client: SupabaseClient) : ProfileRepository {
    override suspend fun getMyProfile(): Profile? {
        val userId = currentUserId() ?: return null
        // RLS(profiles_select_own)로 본인 행만 보입니다. 가입 트리거가 행을 만들므로 보통 null이 아닙니다.
        return client.postgrest.from(PROFILES).select {
            filter { eq("id", userId) }
        }.decodeSingleOrNull<Profile>() ?: Profile(userId)
    }

    override suspend fun saveProfile(
        nickname: String,
        interests: List<String>,
        birthYear: Int,
        gender: Gender,
        country: String,
    ) {
        val userId = checkNotNull(currentUserId()) { "로그인이 필요합니다" }
        // 가입 트리거가 생성한 행에 본인 UPDATE만 허용됩니다.
        client.postgrest.from(PROFILES).update(
            buildJsonObject {
                put("nickname", nickname)
                putJsonArray("interests") { interests.forEach { add(JsonPrimitive(it)) } }
                put("birth_year", birthYear)
                put("gender", Json.encodeToJsonElement(gender))
                put("country", country)
            },
        ) {
            filter { eq("id", userId) }
        }
    }

    override suspend fun updateInterests(interests: List<String>) {
        val userId = checkNotNull(currentUserId()) { "로그인이 필요합니다" }
        client.postgrest.from(PROFILES).update(
            buildJsonObject {
                putJsonArray("interests") { interests.forEach { add(JsonPrimitive(it)) } }
            },
        ) {
            filter { eq("id", userId) }
        }
    }

    /** RLS(votes_select_own)로 본인 투표만 보입니다. 질문 제목과 선택지는 한 번에 펼쳐서 받습니다. */
    override suspend fun listMyVotes(): List<MyVote> {
        val userId = currentUserId() ?: return emptyList()
        return client.postgrest.from("votes").select(
            Columns.raw("question_id, created_at, ...questions(question_title:title), ...options(option_label:label, direction)"),
        ) {
            filter { eq("user_id", userId) }
            order("created_at", Order.DESCENDING)
        }.decodeList<MyVote>()
    }

    /** RLS(opinions_select_own)로 본인 의견만 보입니다. 익명 의견도 본인에게는 보입니다 (PRD 2.3). */
    override suspend fun listMyOpinions(): List<MyOpinion> {
        val userId = currentUserId() ?: return emptyList()
        return client.postgrest.from("opinions").select(
            Columns.raw("id, question_id, body, is_anonymous, created_at, ...questions(question_title:title)"),
        ) {
            filter { eq("user_id", userId) }
            order("created_at", Order.DESCENDING)
        }.decodeList<MyOpinion>()
    }

    /** list_my_questions RPC (definer): 내가 만든 질문과 질문별 참여 수, 최신순. */
    override suspend fun listMyQuestions(): List<MyQuestion> =
        client.postgrest.rpc("list_my_questions").decodeList<MyQuestion>()

    /** supabase-kt가 기기에 저장한 세션을 불러올 때까지 기다린 뒤 사용자 ID를 돌려줍니다. */
    private suspend fun currentUserId(): String? {
        client.auth.awaitInitialization()
        return client.auth.currentUserOrNull()?.id
    }

    private companion object {
        const val PROFILES = "profiles"
    }
}
