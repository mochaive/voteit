package com.mochaive.voteit.data.feed

import com.mochaive.voteit.core.model.Question
import io.github.jan.supabase.SupabaseClient

class SupabaseFeedRepository(private val client: SupabaseClient) : FeedRepository {
    override suspend fun getFeed(
        limit: Int,
        excludeIds: List<String>,
        focusQuestionId: String?,
    ): List<Question> {
        throw NotImplementedError("#6에서 구현합니다")
    }

    override suspend fun vote(questionId: String, optionId: String) {
        throw NotImplementedError("#6에서 구현합니다")
    }

    override suspend fun skip(questionId: String) {
        throw NotImplementedError("#6에서 구현합니다")
    }
}
