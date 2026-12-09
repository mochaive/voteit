package com.mochaive.voteit.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.mochaive.voteit.core.designsystem.theme.Spacing

/** 선택지 비율 막대: 둥근 회색 트랙 위에 방향 색으로 [fraction]만큼 채웁니다. 애니메이션 값은 람다로 넘깁니다. */
@Composable
fun RatioBar(
    color: Color,
    fraction: () -> Float,
    modifier: Modifier = Modifier,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    val track = trackColor
    Canvas(modifier.fillMaxWidth().height(Spacing.small)) {
        val radius = CornerRadius(size.height / 2f)
        drawRoundRect(track, cornerRadius = radius)
        val width = size.width * fraction().coerceIn(0f, 1f)
        if (width > 0f) drawRoundRect(color, size = Size(width, size.height), cornerRadius = radius)
    }
}
