package com.mochaive.voteit.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * PRD 5.2: 피드 카드 앞면 바탕. 그라데이션 없이 한 가지 색으로 칠합니다. 같은 질문은 늘 같은 색이 되도록 질문 ID로 고릅니다.
 * 채도를 낮춘 색만 씁니다. 모든 색은 흰 글자([content])와의 명암비를 6.5:1 이상으로 유지합니다. 색을 바꿀 때도 4.5:1 이상을 지킵니다.
 */
object CardColors {
    private val colors = listOf(
        Color(0xFF26241F), // 먹색
        Color(0xFFA33B2C), // 벽돌
        Color(0xFF2E5A43), // 숲
        Color(0xFF2B4A8C), // 코발트
        Color(0xFF5E3557), // 자두
        Color(0xFF7A5418), // 황토
        Color(0xFF1F5A5E), // 청록
        Color(0xFF44505C), // 석판
    )

    /** 카드 위 글자·진행 표시 색. */
    val content = Color(0xFFFFFFFF)

    /** 보조 글자(관심사 태그) 투명도. */
    const val secondaryAlpha = 0.75f

    fun of(questionId: String): Color = colors[Math.floorMod(questionId.hashCode(), colors.size)]
}
