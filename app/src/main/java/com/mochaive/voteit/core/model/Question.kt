package com.mochaive.voteit.core.model

import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `questions` 행과 중첩 조회한 `options(*)`. */
@Serializable
data class Question(
    val id: String,
    @SerialName("author_id") val authorId: String,
    val title: String,
    val interests: List<String>,
    @SerialName("created_at") val createdAt: Instant,
    val options: List<Option>,
)

@Serializable
data class Option(
    val id: String,
    @SerialName("question_id") val questionId: String,
    val position: Int,
    val label: String,
    val direction: Direction,
)

/** 질문 작성 입력. [options]는 입력 순서의 선택지 텍스트이며, 방향은 [directionsFor]로 정합니다. */
@Serializable
data class NewQuestion(
    val title: String,
    val interests: List<String>,
    val options: List<String>,
)
