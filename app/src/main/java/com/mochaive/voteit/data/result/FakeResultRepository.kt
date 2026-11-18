package com.mochaive.voteit.data.result

import com.mochaive.voteit.core.model.OptionCount
import com.mochaive.voteit.core.model.ResultAccess
import com.mochaive.voteit.core.model.VoteResult
import com.mochaive.voteit.data.FakeData

class FakeResultRepository : ResultRepository {
    override suspend fun getResult(questionId: String): ResultAccess? {
        val question = FakeData.questions.find { it.id == questionId } ?: return null
        if (questionId == FakeData.LOCKED_QUESTION_ID) return ResultAccess.Locked(question)
        val number = question.id.removePrefix("q").toInt()
        val counts = question.options.map { OptionCount(it.id, number * 3 + it.position * 7) }
        return ResultAccess.Visible(
            VoteResult(
                question = question,
                counts = counts,
                participantCount = counts.sumOf { it.count },
                myOptionId = if (question.authorId == FakeData.DEMO_USER_ID) null else question.options.first().id,
                opinionCount = 3,
            ),
        )
    }
}
