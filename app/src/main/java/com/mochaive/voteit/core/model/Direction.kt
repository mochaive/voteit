package com.mochaive.voteit.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class Direction { LEFT, RIGHT, UP, DOWN }

/** PRD 2.1: 선택지 [count]개(2~4)가 순서대로 쓰는 방향. */
fun directionsFor(count: Int): List<Direction> {
    require(count in 2..4) { "선택지는 2~4개여야 합니다: $count" }
    return Direction.entries.take(count)
}
