package com.mochaive.voteit.data.opinion

import com.mochaive.voteit.core.model.NewOpinion
import com.mochaive.voteit.core.model.Opinion
import com.mochaive.voteit.data.FakeData
import java.util.UUID
import kotlin.time.Clock
import kotlin.time.Instant

class FakeOpinionRepository : OpinionRepository {
    private val opinions = mutableMapOf(
        "q1" to mutableListOf(
            Opinion(
                id = "opinion-1",
                questionId = "q1",
                optionId = "q1-o1",
                body = "조용한 도서관에서 잠깐 쉬는 게 좋아요.",
                isAnonymous = false,
                createdAt = Instant.parse("2026-11-13T10:00:00Z"),
                userId = "student-1",
                nickname = "새내기",
            ),
            Opinion(
                id = "opinion-2",
                questionId = "q1",
                optionId = "q1-o2",
                body = "친구들과 이야기할 수 있는 카페를 골랐어요.",
                isAnonymous = true,
                createdAt = Instant.parse("2026-11-14T10:00:00Z"),
            ),
        ),
        FakeData.LOCKED_QUESTION_ID to mutableListOf(
            Opinion(
                id = "opinion-3",
                questionId = FakeData.LOCKED_QUESTION_ID,
                body = "서로 가능한 시간을 먼저 맞추고 싶어요.",
                isAnonymous = true,
                createdAt = Instant.parse("2026-11-15T10:00:00Z"),
            ),
        ),
        "q5" to mutableListOf(
            Opinion(
                id = "opinion-4",
                questionId = "q5",
                optionId = "q5-o1",
                body = "종이에 직접 쓰면 더 오래 기억에 남아요.",
                isAnonymous = false,
                createdAt = Instant.parse("2026-11-16T10:00:00Z"),
                userId = FakeData.DEMO_USER_ID,
                nickname = "데모",
            ),
        ),
    )

    override suspend fun listOpinions(questionId: String): List<Opinion> =
        opinions[questionId].orEmpty().sortedByDescending { it.createdAt }.take(100)

    override suspend fun addOpinion(opinion: NewOpinion) {
        opinions.getOrPut(opinion.questionId) { mutableListOf() }.add(
            Opinion(
                id = UUID.randomUUID().toString(),
                questionId = opinion.questionId,
                optionId = opinion.optionId,
                body = opinion.body,
                isAnonymous = opinion.isAnonymous,
                createdAt = Clock.System.now(),
                userId = if (opinion.isAnonymous) null else FakeData.DEMO_USER_ID,
                nickname = if (opinion.isAnonymous) null else "데모",
            ),
        )
    }
}
