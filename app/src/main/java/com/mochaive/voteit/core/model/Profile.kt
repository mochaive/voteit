package com.mochaive.voteit.core.model

import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    val id: String,
    val nickname: String? = null,
    val interests: List<String> = emptyList(),
    @SerialName("birth_year") val birthYear: Int? = null,
    val gender: Gender? = null,
    val country: String? = null,
) {
    val isComplete: Boolean
        get() = !nickname.isNullOrBlank() && birthYear != null && gender != null && country != null
}

@Serializable
enum class Gender {
    @SerialName("male") MALE,
    @SerialName("female") FEMALE,
    @SerialName("undisclosed") UNDISCLOSED,
}

/** Profile "투표" 탭 항목. */
@Serializable
data class MyVote(
    @SerialName("question_id") val questionId: String,
    @SerialName("question_title") val questionTitle: String,
    @SerialName("option_label") val optionLabel: String,
    val direction: Direction,
    @SerialName("created_at") val createdAt: Instant,
)

/** Profile "의견" 탭 항목. */
@Serializable
data class MyOpinion(
    val id: String,
    @SerialName("question_id") val questionId: String,
    @SerialName("question_title") val questionTitle: String,
    val body: String,
    @SerialName("is_anonymous") val isAnonymous: Boolean,
    @SerialName("created_at") val createdAt: Instant,
)

/** Profile "내 질문" 탭 항목 (`list_my_questions`). */
@Serializable
data class MyQuestion(
    val id: String,
    val title: String,
    @SerialName("participant_count") val participantCount: Int,
    @SerialName("created_at") val createdAt: Instant,
)
