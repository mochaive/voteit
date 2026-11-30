package com.mochaive.voteit.data.profile

import com.mochaive.voteit.core.model.MyOpinion
import com.mochaive.voteit.core.model.MyQuestion
import com.mochaive.voteit.core.model.MyVote
import com.mochaive.voteit.core.model.Profile
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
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

    override suspend fun saveProfile(nickname: String, interests: List<String>) {
        val userId = checkNotNull(currentUserId()) { "로그인이 필요합니다" }
        client.postgrest.from(PROFILES).update(
            buildJsonObject {
                put("nickname", nickname)
                putJsonArray("interests") { interests.forEach { add(JsonPrimitive(it)) } }
            },
        ) {
            filter { eq("id", userId) }
        }
    }

    override suspend fun updateInterests(interests: List<String>) {
        throw NotImplementedError("#11에서 구현합니다")
    }

    override suspend fun listMyVotes(): List<MyVote> {
        throw NotImplementedError("#11에서 구현합니다")
    }

    override suspend fun listMyOpinions(): List<MyOpinion> {
        throw NotImplementedError("#11에서 구현합니다")
    }

    override suspend fun listMyQuestions(): List<MyQuestion> {
        throw NotImplementedError("#11에서 구현합니다")
    }

    /** supabase-kt가 기기에 저장한 세션을 불러올 때까지 기다린 뒤 사용자 ID를 돌려줍니다. */
    private suspend fun currentUserId(): String? {
        client.auth.awaitInitialization()
        return client.auth.currentUserOrNull()?.id
    }

    private companion object {
        const val PROFILES = "profiles"
    }
}
