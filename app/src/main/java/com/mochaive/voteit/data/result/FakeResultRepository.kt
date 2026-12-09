package com.mochaive.voteit.data.result

import com.mochaive.voteit.core.model.OptionCount
import com.mochaive.voteit.core.model.ResultAccess
import com.mochaive.voteit.core.model.VoteResult
import com.mochaive.voteit.core.model.VoterStats
import com.mochaive.voteit.core.model.VoterStatsDimension
import com.mochaive.voteit.core.model.VoterStatsGroup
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

    override suspend fun getVoterStats(questionId: String): VoterStats? = when (val access = getResult(questionId)) {
        null -> null
        is ResultAccess.Locked -> VoterStats(locked = true)
        is ResultAccess.Visible -> {
            val counts = access.result.counts
            val ageGroups = split(counts, "20s", "unknown") { index, count -> count - count / (if (index == 0) 2 else 4) }
            // 두 소수 집단에 각각 3명과 2명을 배정하고, 응답 수는 공개하지 않습니다.
            val genderCounts = counts.mapIndexed { index, option ->
                option.copy(count = option.count - when (index) {
                    0 -> 3
                    1 -> 2
                    else -> 0
                })
            }
            val genderGroups = split(genderCounts, "male", "female") { index, count -> count / (if (index == 0) 2 else 3) } +
                listOf(VoterStatsGroup("undisclosed", suppressed = true), VoterStatsGroup("unknown", suppressed = true))
            val country = if (questionId == "q3") {
                VoterStatsDimension("country", hidden = true, groups = emptyList())
            } else {
                VoterStatsDimension("country", hidden = false, groups = split(counts, "KR", "US") { index, count ->
                    count - count / (index + 3)
                })
            }
            VoterStats(
                locked = false,
                dimensions = listOf(
                    VoterStatsDimension("age", hidden = false, groups = ageGroups),
                    VoterStatsDimension("gender", hidden = false, groups = genderGroups),
                    country,
                ),
            )
        }
    }

    private fun split(
        counts: List<OptionCount>,
        first: String,
        second: String,
        share: (Int, Int) -> Int,
    ): List<VoterStatsGroup> {
        val firstCounts = counts.mapIndexed { index, option -> option.copy(count = share(index, option.count)) }
        val secondCounts = counts.mapIndexed { index, option -> option.copy(count = option.count - firstCounts[index].count) }
        return listOf(
            VoterStatsGroup(first, firstCounts.sumOf { it.count }, firstCounts),
            VoterStatsGroup(second, secondCounts.sumOf { it.count }, secondCounts),
        )
    }
}
