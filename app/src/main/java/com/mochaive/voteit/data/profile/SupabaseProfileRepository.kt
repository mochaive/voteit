package com.mochaive.voteit.data.profile

import com.mochaive.voteit.core.model.MyOpinion
import com.mochaive.voteit.core.model.MyQuestion
import com.mochaive.voteit.core.model.MyVote
import com.mochaive.voteit.core.model.Profile
import io.github.jan.supabase.SupabaseClient

class SupabaseProfileRepository(private val client: SupabaseClient) : ProfileRepository {
    override suspend fun getMyProfile(): Profile? {
        throw NotImplementedError("#8에서 구현합니다")
    }

    override suspend fun saveProfile(nickname: String, interests: List<String>) {
        throw NotImplementedError("#8에서 구현합니다")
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
}
