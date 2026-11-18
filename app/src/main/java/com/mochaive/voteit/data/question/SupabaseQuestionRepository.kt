package com.mochaive.voteit.data.question

import com.mochaive.voteit.core.model.NewQuestion
import io.github.jan.supabase.SupabaseClient

class SupabaseQuestionRepository(private val client: SupabaseClient) : QuestionRepository {
    override suspend fun createQuestion(question: NewQuestion) {
        throw NotImplementedError("#9에서 구현합니다")
    }
}
