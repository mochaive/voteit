package com.mochaive.voteit.core.designsystem.theme

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.mochaive.voteit.R
import com.mochaive.voteit.core.model.Direction

/** PRD 2.1: 방향마다 고정 색. 라이트·다크 테마에서 같은 색을 씁니다. 글자와 아이콘은 [onDirection]으로 그립니다. */
object DirectionColors {
    fun of(direction: Direction): Color = when (direction) {
        Direction.LEFT -> Color(0xFF2F6FDB)
        Direction.RIGHT -> Color(0xFFD9344F)
        Direction.UP -> Color(0xFF1B8A5A)
        Direction.DOWN -> Color(0xFFB86E00)
    }

    /** 방향 색 위에 놓는 글자·아이콘 색. */
    val onDirection = Color(0xFFFFFFFF)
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
