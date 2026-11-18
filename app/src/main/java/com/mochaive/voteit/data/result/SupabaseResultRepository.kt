package com.mochaive.voteit.data.result

import com.mochaive.voteit.core.model.ResultAccess
import io.github.jan.supabase.SupabaseClient

class SupabaseResultRepository(private val client: SupabaseClient) : ResultRepository {
    override suspend fun getResult(questionId: String): ResultAccess? {
        throw NotImplementedError("#7에서 구현합니다")
    }
}
