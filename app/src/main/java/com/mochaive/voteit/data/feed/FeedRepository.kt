package com.mochaive.voteit.data.feed

import com.mochaive.voteit.core.model.Question

interface FeedRepository {
    /** `get_feed` (PRD 5.3, 11.3). [focusQuestionId]는 [excludeIds]가 비어 있을 때만 맨 앞에 둡니다. */
    suspend fun getFeed(limit: Int, excludeIds: List<String>, focusQuestionId: String?): List<Question>

    /** 이미 투표한 질문이면 성공으로 처리합니다 (PRD 5.5 3-b). */
    suspend fun vote(questionId: String, optionId: String)

    suspend fun skip(questionId: String)
}
