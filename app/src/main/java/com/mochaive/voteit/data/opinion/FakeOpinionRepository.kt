package com.mochaive.voteit.data.opinion

import com.mochaive.voteit.core.model.NewOpinion
import com.mochaive.voteit.core.model.Opinion
import com.mochaive.voteit.data.FakeData
import com.mochaive.voteit.data.FakeStore
import java.util.UUID
import kotlin.time.Clock

class FakeOpinionRepository(private val store: FakeStore = FakeStore()) : OpinionRepository {
    private val opinions = FakeData.opinions.groupByTo(mutableMapOf(), Opinion::questionId)

    override suspend fun listOpinions(questionId: String): List<Opinion> {
        if (questionId !in store.votes && store.questions.none { it.id == questionId && it.authorId == FakeData.DEMO_USER_ID }) {
            return emptyList()
        }
        return opinions[questionId].orEmpty().sortedByDescending { it.createdAt }.take(100)
    }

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
