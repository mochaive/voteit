package com.mochaive.voteit.data.result

import com.mochaive.voteit.core.model.OptionCount
import com.mochaive.voteit.core.model.ResultAccess
import com.mochaive.voteit.core.model.VoteResult
import com.mochaive.voteit.core.model.VoterStats
import com.mochaive.voteit.core.model.VoterStatsDimension
import com.mochaive.voteit.core.model.VoterStatsGroup
import com.mochaive.voteit.data.FakeData
import com.mochaive.voteit.data.FakeStore

class FakeResultRepository(private val store: FakeStore = FakeStore()) : ResultRepository {
    override suspend fun getResult(questionId: String): ResultAccess? {
        val question = store.questions.find { it.id == questionId } ?: return null
        val myOptionId = store.votes[questionId]
        if (myOptionId == null && question.authorId != FakeData.DEMO_USER_ID) return ResultAccess.Locked(question)
        val counts = FakeData.tallies(question, myOptionId)
        return ResultAccess.Visible(
            VoteResult(
                question = question,
                counts = counts,
                participantCount = counts.sumOf { it.count },
                myOptionId = myOptionId,
                // ponytail: 새 의견은 목록에만 반영하고 결과의 의견 수는 시드로 집계합니다.
                opinionCount = FakeData.opinions.count { it.questionId == questionId },
            ),
        )
    }

    override suspend fun getVoterStats(questionId: String): VoterStats? = when (val access = getResult(questionId)) {
        null -> null
        is ResultAccess.Locked -> VoterStats(locked = true)
        is ResultAccess.Visible -> {
            val counts = access.result.counts
            val age = dimension("age", counts, listOf("20s", "unknown")) { index, count ->
                val unknown = count / if (index == 0) 2 else 4
                intArrayOf(count - unknown, unknown)
            }
            val gender = dimension("gender", counts, listOf("male", "female", "undisclosed", "unknown")) { index, count ->
                val undisclosed = if (index == 0) minOf(3, count / 10) else 0
                val unknown = if (index == 1) minOf(2, count / 10) else 0
                val remaining = count - undisclosed - unknown
                val male = remaining / if (index == 0) 2 else 3
                intArrayOf(male, remaining - male, undisclosed, unknown)
            }
            val country = dimension("country", counts, listOf("KR", "US")) { index, count ->
                val us = if (questionId == FakeData.PRIVATE_COUNTRY_QUESTION_ID) {
                    if (index == 0) minOf(3, count) else 0
                } else {
                    count / (index + 3)
                }
                intArrayOf(count - us, us)
            }
            VoterStats(
                locked = false,
                dimensions = listOf(age, gender, country),
            )
        }
    }

    private fun dimension(
        name: String,
        counts: List<OptionCount>,
        keys: List<String>,
        allocate: (index: Int, count: Int) -> IntArray,
    ): VoterStatsDimension {
        val allocations = counts.mapIndexed { index, option -> allocate(index, option.count) }
        var suppressedTotal = 0
        val groups = keys.mapIndexedNotNull { group, key ->
            val participants = allocations.sumOf { it[group] }
            when {
                participants == 0 -> null
                participants < 5 -> {
                    suppressedTotal += participants
                    VoterStatsGroup(key, suppressed = true)
                }
                else -> VoterStatsGroup(key, participants, counts.mapIndexed { index, option ->
                    option.copy(count = allocations[index][group])
                })
            }
        }
        return if (suppressedTotal in 1..4) VoterStatsDimension(name, hidden = true, groups = emptyList())
        else VoterStatsDimension(name, hidden = false, groups = groups)
    }
}
