package com.mochaive.voteit.feature.result

import com.mochaive.voteit.R
import com.mochaive.voteit.core.model.OptionCount
import org.junit.Assert.assertEquals
import org.junit.Test

class ResultStatsTest {
    @Test fun groupKeysMapToLabels() {
        val labels = mapOf(
            R.string.result_stats_teens_or_under to "10대 이하",
            R.string.result_stats_20s to "20대",
            R.string.result_stats_30s to "30대",
            R.string.result_stats_40s_plus to "40대 이상",
            R.string.result_stats_male to "남성",
            R.string.result_stats_female to "여성",
            R.string.result_stats_undisclosed to "밝히지 않음",
            R.string.result_stats_other to "기타",
            R.string.result_stats_unknown to "미입력",
        )
        val keys = listOf("teens_or_under", "20s", "30s", "40s_plus", "male", "female", "undisclosed", "other", "unknown", "KR", "US")
        assertEquals(
            listOf("10대 이하", "20대", "30대", "40대 이상", "남성", "여성", "밝히지 않음", "기타", "미입력", "대한민국", "미국"),
            keys.map { voterStatsGroupLabel(it, labels::getValue) },
        )
    }

    @Test fun optionRatiosMatchVotesByIdWithoutRounding() {
        val counts = listOf(OptionCount("third", 0), OptionCount("second", 4), OptionCount("first", 3))
        assertEquals(3f / 7f, voterStatsRatio(counts, "first", 7), 0.0001f)
        assertEquals(4f / 7f, voterStatsRatio(counts, "second", 7), 0.0001f)
        assertEquals(0f, voterStatsRatio(counts, "third", 7), 0f)
        assertEquals(0f, voterStatsRatio(emptyList(), "first", 0), 0f)
    }
}
