package com.mochaive.voteit.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OptionCount(
    @SerialName("option_id") val optionId: String,
    val count: Int,
)

/** `get_result`가 권한이 있을 때 돌려주는 값 (PRD 11.3). */
@Serializable
data class VoteResult(
    val question: Question,
    val counts: List<OptionCount>,
    @SerialName("participant_count") val participantCount: Int,
    @SerialName("my_option_id") val myOptionId: String? = null,
    @SerialName("opinion_count") val opinionCount: Int,
)

/** 결과 열람 권한에 따른 결과 (PRD 2.2). */
sealed interface ResultAccess {
    data class Visible(val result: VoteResult) : ResultAccess
    data class Locked(val question: Question) : ResultAccess
}
