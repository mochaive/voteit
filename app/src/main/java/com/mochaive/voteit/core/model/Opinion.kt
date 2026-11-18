package com.mochaive.voteit.core.model

import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 의견. 익명 의견이면 [userId]와 [nickname]이 null입니다 (PRD 2.3). */
@Serializable
data class Opinion(
    val id: String,
    @SerialName("question_id") val questionId: String,
    @SerialName("option_id") val optionId: String? = null,
    val body: String,
    @SerialName("is_anonymous") val isAnonymous: Boolean,
    @SerialName("created_at") val createdAt: Instant,
    @SerialName("user_id") val userId: String? = null,
    val nickname: String? = null,
)

/** 의견 작성 입력. */
@Serializable
data class NewOpinion(
    @SerialName("question_id") val questionId: String,
    @SerialName("option_id") val optionId: String?,
    val body: String,
    @SerialName("is_anonymous") val isAnonymous: Boolean,
)
