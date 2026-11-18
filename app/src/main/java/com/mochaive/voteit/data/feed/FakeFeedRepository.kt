package com.mochaive.voteit.data.feed

import com.mochaive.voteit.core.model.Question
import com.mochaive.voteit.data.FakeData

class FakeFeedRepository : FeedRepository {
    private val votedIds = mutableSetOf<String>()
    private val skippedIds = mutableSetOf<String>()

    override suspend fun getFeed(
        limit: Int,
        excludeIds: List<String>,
        focusQuestionId: String?,
    ): List<Question> {
        val excluded = excludeIds.toSet()
        val remaining = FakeData.questions.filter {
            it.authorId != FakeData.DEMO_USER_ID &&
                it.id !in votedIds && it.id !in skippedIds && it.id !in excluded
        }.sortedByDescending { it.createdAt }
        val focused = if (excludeIds.isEmpty()) remaining.find { it.id == focusQuestionId } else null
        return if (focused == null) {
            remaining.take(limit)
        } else {
            (listOf(focused) + remaining.filterNot { it.id == focused.id }).take(limit)
        }
    }

    override suspend fun vote(questionId: String, optionId: String) {
        votedIds.add(questionId)
    }

    override suspend fun skip(questionId: String) {
        skippedIds.add(questionId)
    }
}
