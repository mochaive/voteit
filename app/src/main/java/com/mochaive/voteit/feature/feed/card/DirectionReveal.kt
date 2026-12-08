package com.mochaive.voteit.feature.feed.card

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import com.mochaive.voteit.core.designsystem.theme.DirectionColors
import com.mochaive.voteit.core.designsystem.theme.DirectionIcons
import com.mochaive.voteit.core.designsystem.theme.Sizes
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.model.Direction
import com.mochaive.voteit.core.model.Option

private const val SideLabelFraction = 0.4f

/**
 * PRD 5.4: 드래그하는 동안 질문이 쓰는 방향마다 그 방향 쪽 가장자리에 화살표와 선택지 텍스트를 둡니다.
 * 화살표는 방향 색, 글자는 먹색입니다. 선택지는 끄는 사각형보다 앞에 그립니다. 강조된 방향은 글자도 방향 색이 되고 [scale]배로 커집니다.
 * [progress]는 0(안 보임)~1(다 보임)입니다.
 */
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
            val emphasized = option.direction == emphasis
            val (edge, origin) = when (option.direction) {
                Direction.LEFT -> AbsoluteAlignment.CenterLeft to TransformOrigin(0f, 0.5f)
                Direction.RIGHT -> AbsoluteAlignment.CenterRight to TransformOrigin(1f, 0.5f)
                Direction.UP -> Alignment.TopCenter to TransformOrigin(0.5f, 0f)
                Direction.DOWN -> Alignment.BottomCenter to TransformOrigin(0.5f, 1f)
            }
            val textColor by animateColorAsState(
                if (emphasized) DirectionColors.of(option.direction) else MaterialTheme.colorScheme.onBackground,
                label = "선택지 글자 색",
            )
            Row(
                modifier = Modifier.align(edge)
                    .widthIn(max = if (horizontal) sideWidth else maxWidth)
                    .graphicsLayer {
                        val labelScale = if (emphasized) scale else 1f
                        scaleX = labelScale
                        scaleY = labelScale
                        transformOrigin = origin
                        alpha = progress
                    }
                    // 화면 바탕색을 깔아, 끄는 사각형이 선택지에 닿으면 글자 밑으로 지나가게 합니다.
                    .background(MaterialTheme.colorScheme.background, MaterialTheme.shapes.small)
                    .padding(horizontal = Spacing.small, vertical = Spacing.extraSmall),
                horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val arrow = @Composable {
                    Icon(
                        painter = painterResource(DirectionIcons.of(option.direction)),
                        contentDescription = null,
                        tint = DirectionColors.of(option.direction),
                        modifier = Modifier.size(Sizes.icon),
                    )
                }
                // 오른쪽 선택지는 화살표를 글자 뒤에 두어 화살표가 늘 가장자리 쪽을 가리키게 합니다.
                if (option.direction != Direction.RIGHT) arrow()
                Text(
                    text = option.label,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor,
                    textAlign = if (option.direction == Direction.RIGHT) TextAlign.End else TextAlign.Start,
                )
                if (option.direction == Direction.RIGHT) arrow()
            }
        }
    }
}
