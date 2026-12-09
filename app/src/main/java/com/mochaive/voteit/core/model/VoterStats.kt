package com.mochaive.voteit.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VoterStatsGroup(
    val key: String,
    @SerialName("participant_count") val participantCount: Int? = null,
    val counts: List<OptionCount> = emptyList(),
    val suppressed: Boolean = false,
)

@Serializable
data class VoterStatsDimension(
    val dimension: String,
    val hidden: Boolean,
    val groups: List<VoterStatsGroup>,
)

@Serializable
data class VoterStats(val locked: Boolean, val dimensions: List<VoterStatsDimension> = emptyList())
