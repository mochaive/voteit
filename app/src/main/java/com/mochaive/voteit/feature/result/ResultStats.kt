package com.mochaive.voteit.feature.result

import com.mochaive.voteit.R
import com.mochaive.voteit.core.model.OptionCount
import java.util.Locale

internal fun voterStatsGroupLabel(key: String, string: (Int) -> String): String =
    when (key) {
        "teens_or_under" -> string(R.string.result_stats_teens_or_under)
        "20s" -> string(R.string.result_stats_20s)
        "30s" -> string(R.string.result_stats_30s)
        "40s_plus" -> string(R.string.result_stats_40s_plus)
        "male" -> string(R.string.result_stats_male)
        "female" -> string(R.string.result_stats_female)
        "undisclosed" -> string(R.string.result_stats_undisclosed)
        "other" -> string(R.string.result_stats_other)
        "unknown" -> string(R.string.result_stats_unknown)
        else -> Locale.forLanguageTag("und-$key").getDisplayCountry(Locale.KOREAN)
    }

internal fun voterStatsRatio(counts: List<OptionCount>, optionId: String, participants: Int): Float =
    if (participants == 0) 0f else (counts.firstOrNull { it.optionId == optionId }?.count ?: 0).toFloat() / participants
