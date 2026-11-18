package com.mochaive.voteit.data.opinion

import com.mochaive.voteit.core.model.NewOpinion
import com.mochaive.voteit.core.model.Opinion
import io.github.jan.supabase.SupabaseClient

class SupabaseOpinionRepository(private val client: SupabaseClient) : OpinionRepository {
    override suspend fun listOpinions(questionId: String): List<Opinion> {
        throw NotImplementedError("#10에서 구현합니다")
    }

    override suspend fun addOpinion(opinion: NewOpinion) {
        throw NotImplementedError("#10에서 구현합니다")
    }
}
