package com.mochaive.voteit.core.designsystem.theme

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.mochaive.voteit.R
import com.mochaive.voteit.core.model.Direction

/**
 * PRD 2.1: 방향마다 고정 색. 라이트·다크 테마에서 같은 색을 씁니다. 글자와 아이콘은 [onDirection]으로 그립니다.
 * 색을 바꿀 때는 흰 글자와의 명암비를 4.5:1 이상으로 유지합니다 (지금 4.8~5.1).
 */
object DirectionColors {
    fun of(direction: Direction): Color = when (direction) {
        Direction.LEFT -> Color(0xFF2F66E0)
        Direction.RIGHT -> Color(0xFFD3304A)
        Direction.UP -> Color(0xFF0E7F5B)
        Direction.DOWN -> Color(0xFFB35A00)
    }

    /** 칩·배지 바탕: 방향 색을 옅게 깐 색. 이 바탕 위의 글자와 아이콘은 방향 색 그대로 씁니다. */
    fun tint(direction: Direction): Color = of(direction).copy(alpha = TintAlpha)

    /** 방향 색 위에 놓는 글자·아이콘 색. */
    val onDirection = Color(0xFFFFFFFF)

    private const val TintAlpha = 0.12f
}

/** PRD 2.1: 방향마다 고정 화살표 아이콘. */
object DirectionIcons {
    @DrawableRes
    fun of(direction: Direction): Int = when (direction) {
        Direction.LEFT -> R.drawable.ic_direction_left
        Direction.RIGHT -> R.drawable.ic_direction_right
        Direction.UP -> R.drawable.ic_direction_up
        Direction.DOWN -> R.drawable.ic_direction_down
    }
}
