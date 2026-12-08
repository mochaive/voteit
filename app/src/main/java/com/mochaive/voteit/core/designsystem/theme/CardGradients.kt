package com.mochaive.voteit.core.designsystem.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * PRD 5.2: 피드 카드 앞면 바탕. 같은 질문은 늘 같은 색이 되도록 질문 ID로 고릅니다.
 * 모든 색은 흰 글자([content])와의 명암비를 4.5:1 이상으로 유지합니다. 색을 바꿀 때도 이 기준을 지킵니다.
 */
object CardGradients {
    private val pairs = listOf(
        Color(0xFF4338CA) to Color(0xFF7C3AED), // 남색 → 보라
        Color(0xFFBE123C) to Color(0xFFC2410C), // 장미 → 주황
        Color(0xFF0F766E) to Color(0xFF0E7490), // 청록 → 하늘
        Color(0xFFA21CAF) to Color(0xFF6D28D9), // 자홍 → 보라
        Color(0xFF1E293B) to Color(0xFF3730A3), // 먹색 → 남색
        Color(0xFF047857) to Color(0xFF0F766E), // 초록 → 청록
        Color(0xFFBE185D) to Color(0xFF9F1239), // 분홍 → 장미
        Color(0xFF1D4ED8) to Color(0xFF4338CA), // 파랑 → 남색
    )

    /** 카드 위 글자·진행 표시 색. */
    val content = Color(0xFFFFFFFF)

    /** 보조 글자(관심사 태그) 투명도. */
    const val secondaryAlpha = 0.8f

    fun of(questionId: String): Brush {
        val (start, end) = pairs[Math.floorMod(questionId.hashCode(), pairs.size)]
        return Brush.linearGradient(listOf(start, end))
    }
}
