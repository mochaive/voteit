package com.mochaive.voteit.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import com.mochaive.voteit.core.model.Direction

// #3에서 확정
object DirectionColors {
    fun of(direction: Direction): Color = when (direction) {
        Direction.LEFT -> Color(0xFF6750A4)
        Direction.RIGHT -> Color(0xFF006A6A)
        Direction.UP -> Color(0xFF9A4521)
        Direction.DOWN -> Color(0xFF3B5BA9)
    }
}
