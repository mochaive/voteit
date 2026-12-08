package com.mochaive.voteit.feature.feed.card

import com.mochaive.voteit.core.model.Direction
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

// PRD 5.4, 5.9: 제스처 수치. 기획자의 승인 없이 바꾸지 않습니다 (AGENTS.md 5.5).
// 거리는 모두 dp 단위입니다. 화면 좌표계를 따르므로 dy가 음수이면 위쪽입니다.

/** 이 거리부터 라벨과 테두리를 강조합니다. */
const val HIGHLIGHT_START_DP = 24f

/** 임계 거리. 손을 뗐을 때 이 거리 이상이면 투표로 인정합니다. */
const val THRESHOLD_DP = 120f

/** 카드가 기울어지는 최대 각도. */
const val MAX_TILT_DEGREES = 15f

/** 라벨의 최대 크기 배율. */
const val MAX_LABEL_SCALE = 1.2f

/** 길게 누르기로 판정하는 시간. */
const val LONG_PRESS_MILLIS = 500L

/** 길게 누르기 판정 중 이 거리를 넘게 움직이면 드래그로 판정합니다. */
const val TOUCH_SLOP_DP = 8f

/** 가로·세로 이동 거리 중 큰 쪽의 부호로 방향을 정합니다. 같으면 가로를 씁니다. 움직이지 않았으면 null. */
fun dragDirection(dx: Float, dy: Float): Direction? = when {
    dx == 0f && dy == 0f -> null
    abs(dx) >= abs(dy) -> if (dx < 0f) Direction.LEFT else Direction.RIGHT
    else -> if (dy < 0f) Direction.UP else Direction.DOWN
}

/** 판정된 방향 축의 이동 거리 절댓값. */
fun dragDistance(dx: Float, dy: Float): Float = max(abs(dx), abs(dy))

/** 가로 이동 0~[THRESHOLD_DP]에 비례해 0~[MAX_TILT_DEGREES]°. 그 이상은 최대 각도로 고정합니다. 부호는 dx를 따릅니다. */
fun tiltDegrees(dx: Float): Float = (dx / THRESHOLD_DP).coerceIn(-1f, 1f) * MAX_TILT_DEGREES

/**
 * 세로 이동 0~[THRESHOLD_DP]에 비례해 카드를 앞뒤로 0~[MAX_TILT_DEGREES]° 눕힙니다(X축). 그 이상은 최대 각도로 고정합니다.
 * 위로 끌면(dy < 0) 카드 윗변이 화면 안쪽으로 들어가도록 양수 각도를 돌려줍니다.
 */
fun tiltXDegrees(dy: Float): Float = (-dy / THRESHOLD_DP).coerceIn(-1f, 1f) * MAX_TILT_DEGREES

/** [HIGHLIGHT_START_DP] 이상이면 강조합니다. */
fun isHighlighted(distance: Float): Boolean = distance >= HIGHLIGHT_START_DP

/** 라벨 배율: 강조 전에는 1.0, 강조 중에는 1.0 + 0.2 × min(거리, 임계 거리) / 임계 거리. */
fun labelScale(distance: Float): Float =
    if (!isHighlighted(distance)) 1f
    else 1f + (MAX_LABEL_SCALE - 1f) * min(distance, THRESHOLD_DP) / THRESHOLD_DP

/** 임계 거리 이상인지. */
fun isPastThreshold(distance: Float): Boolean = distance >= THRESHOLD_DP

/** 한 드래그 안에서 임계 거리를 위쪽으로 넘어간 순간인지. 햅틱을 줄 때 씁니다. */
fun crossedThreshold(previousDistance: Float, distance: Float): Boolean =
    !isPastThreshold(previousDistance) && isPastThreshold(distance)

/** 손을 뗐을 때의 결과. 쓰는 방향([used])으로 임계 거리 이상이면 그 방향, 아니면 null(가운데로 복귀). */
fun releaseDirection(dx: Float, dy: Float, used: Collection<Direction>): Direction? {
    val direction = dragDirection(dx, dy) ?: return null
    return direction.takeIf { it in used && isPastThreshold(dragDistance(dx, dy)) }
}

/** 길게 누르기 판정 중 [TOUCH_SLOP_DP]를 넘게 움직였는지. */
fun exceedsTouchSlop(dx: Float, dy: Float): Boolean = hypot(dx, dy) > TOUCH_SLOP_DP
