package com.mochaive.voteit.feature.feed.card

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import com.mochaive.voteit.core.designsystem.theme.DirectionColors
import com.mochaive.voteit.core.designsystem.theme.DirectionIcons
import com.mochaive.voteit.core.designsystem.theme.ScrimAlpha
import com.mochaive.voteit.core.designsystem.theme.Sizes
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.model.Direction
import com.mochaive.voteit.core.model.Option

private const val GlowAlpha = 0.5f
private const val GlowEmphasisAlpha = 0.9f
private const val GlowRadiusFraction = 0.55f
private const val GlowEmphasisRadius = 1.2f
private const val SideLabelFraction = 0.4f

/**
 * PRD 5.4: 드래그하는 동안 화면을 어둡게 하고, 질문이 쓰는 방향마다 가장자리에 방향 색 빛을 번지게 합니다.
 * 강조된 방향은 빛이 더 진하고 넓습니다. [progress]는 0(안 보임)~1(다 보임)입니다.
 */
@Composable
internal fun DirectionGlow(options: List<Option>, emphasis: Direction?, progress: Float, modifier: Modifier = Modifier) {
    val scrim = MaterialTheme.colorScheme.scrim
    Canvas(modifier) {
        drawRect(scrim.copy(alpha = ScrimAlpha * progress))
        options.forEach { option ->
            val center = when (option.direction) {
                Direction.LEFT -> Offset(0f, size.height / 2f)
                Direction.RIGHT -> Offset(size.width, size.height / 2f)
                Direction.UP -> Offset(size.width / 2f, 0f)
                Direction.DOWN -> Offset(size.width / 2f, size.height)
            }
            val emphasized = option.direction == emphasis
            val radius = size.minDimension * GlowRadiusFraction * if (emphasized) GlowEmphasisRadius else 1f
            val color = DirectionColors.of(option.direction)
            val alpha = (if (emphasized) GlowEmphasisAlpha else GlowAlpha) * progress
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
        }
    }
}

/** 빛 위에 놓는 화살표와 선택지 텍스트. 강조된 방향만 [scale]배로 키웁니다 (PRD 5.4). */
@Composable
internal fun DirectionLabels(
    options: List<Option>,
    emphasis: Direction?,
    scale: Float,
    progress: Float,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.padding(Spacing.medium)) {
        val sideWidth = maxWidth * SideLabelFraction
        options.forEach { option ->
            val horizontal = option.direction == Direction.LEFT || option.direction == Direction.RIGHT
            val (edge, origin) = when (option.direction) {
                Direction.LEFT -> AbsoluteAlignment.CenterLeft to TransformOrigin(0f, 0.5f)
                Direction.RIGHT -> AbsoluteAlignment.CenterRight to TransformOrigin(1f, 0.5f)
                Direction.UP -> Alignment.TopCenter to TransformOrigin(0.5f, 0f)
                Direction.DOWN -> Alignment.BottomCenter to TransformOrigin(0.5f, 1f)
            }
            Row(
                modifier = Modifier.align(edge)
                    .widthIn(max = if (horizontal) sideWidth else maxWidth)
                    .graphicsLayer {
                        val labelScale = if (option.direction == emphasis) scale else 1f
                        scaleX = labelScale
                        scaleY = labelScale
                        transformOrigin = origin
                        alpha = progress
                    }
                    // 방향 색 바탕을 깔아 카드 위에 겹쳐도 선택지가 카드 앞에 보이게 합니다.
                    .background(DirectionColors.of(option.direction), CircleShape)
                    .padding(horizontal = Spacing.small, vertical = Spacing.extraSmall),
                horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val arrow = @Composable {
                    Icon(
                        painter = painterResource(DirectionIcons.of(option.direction)),
                        contentDescription = null,
                        tint = DirectionColors.onDirection,
                        modifier = Modifier.size(Sizes.icon),
                    )
                }
                // 오른쪽 선택지는 화살표를 글자 뒤에 두어 화살표가 늘 가장자리 쪽을 가리키게 합니다.
                if (option.direction != Direction.RIGHT) arrow()
                Text(
                    text = option.label,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.titleMedium,
                    color = DirectionColors.onDirection,
                    textAlign = if (option.direction == Direction.RIGHT) TextAlign.End else TextAlign.Start,
                )
                if (option.direction == Direction.RIGHT) arrow()
            }
        }
    }
}
