package com.mochaive.voteit.feature.feed.card

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.component.ErrorView
import com.mochaive.voteit.core.designsystem.component.VoteitTonalButton
import com.mochaive.voteit.core.designsystem.theme.DirectionColors
import com.mochaive.voteit.core.designsystem.theme.DirectionIcons
import com.mochaive.voteit.core.designsystem.theme.Sizes
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.model.Option
import com.mochaive.voteit.core.model.VoteResult
import com.mochaive.voteit.feature.feed.CardResult
import com.mochaive.voteit.feature.feed.VotedCard
import kotlin.math.PI
import kotlin.math.sin

private const val WaveMillis = 1000
private const val RevealMillis = 450

@Composable
internal fun CardBack(
    card: VotedCard,
    animateOnAppear: Boolean,
    interactive: Boolean,
    onRetry: () -> Unit,
    onOpenResult: () -> Unit,
) {
    when (val result = card.result) {
        CardResult.Loading, is CardResult.Loaded -> ResultSummary(
            options = card.question.options,
            result = (result as? CardResult.Loaded)?.result,
            animateOnAppear = animateOnAppear,
            interactive = interactive,
            onOpenResult = onOpenResult,
        )
        CardResult.Failed -> ErrorView(onRetry = { if (interactive) onRetry() })
        CardResult.Unavailable -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.common_error), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun ResultSummary(
    options: List<Option>,
    result: VoteResult?,
    animateOnAppear: Boolean,
    interactive: Boolean,
    onOpenResult: () -> Unit,
) {
    var wavePhase by remember { mutableFloatStateOf(0f) }
    val hadWave = remember { result == null }
    val reveal = remember { Animatable(if (hadWave || animateOnAppear) 0f else 1f) }
    val counts = remember(result) { result?.counts?.associate { it.optionId to it.count }.orEmpty() }
    LaunchedEffect(result) {
        if (result == null) {
            reveal.snapTo(0f)
            animate(0f, 1f, animationSpec = infiniteRepeatable(tween(WaveMillis, easing = LinearEasing))) { phase, _ ->
                wavePhase = phase
            }
        } else if (reveal.value < 1f) {
            // 파도의 마지막 위상은 유지하고, 막대 너비와 숫자를 같은 시간에 확정합니다.
            reveal.animateTo(1f, tween(RevealMillis))
        }
    }

    // PRD 5.7: 앞면과 같은 크기라서 선택지별 비율과 "자세히 보기"만 둡니다. 참여 수·의견 수는 Result에서 봅니다.
    // 버튼과 8dp 간격을 제외한 영역에 한 줄짜리 결과 행을 16dp 간격으로 가운데 배치합니다.
    // 선택지 열은 가장 긴 선택지(굵은 글씨 기준) 폭에 맞추되 줄 폭의 절반까지만 쓰고, 막대는 남은 폭을 씁니다.
    val labelStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val longestLabel = remember(options, labelStyle) {
        with(density) { options.maxOf { measurer.measure(it.label, labelStyle, maxLines = 1).size.width }.toDp() }
    }
    Column(Modifier.fillMaxSize().padding(Spacing.medium)) {
        BoxWithConstraints(Modifier.weight(1f).clipToBounds()) {
        val labelWidth = minOf(longestLabel, maxWidth / 2)
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterVertically),
        ) {
            val participants = result?.participantCount ?: 0
            options.forEachIndexed { index, option ->
                val count = counts[option.id] ?: 0
                val ratio = if (participants > 0) count.toDouble() / participants else 0.0
                val percent = if (participants > 0) Math.round(count * 100.0 / participants).toInt() else 0
                val phaseOffset = index.toDouble() / options.size
                ResultRow(
                    labelWidth = labelWidth,
                    option = option,
                    myChoice = result?.myOptionId == option.id,
                    percent = result?.let { Math.round(percent.toDouble() * reveal.value).toInt() },
                    fraction = {
                        val progress = reveal.value
                        if (progress >= 1f) {
                            ratio.toFloat()
                        } else {
                            val wave = if (hadWave) {
                                0.48f + 0.3f * sin((wavePhase - phaseOffset) * (2.0 * PI)).toFloat()
                            } else 0f
                            wave + (ratio.toFloat() - wave) * progress
                        }
                    },
                )
            }
        }
        }
        Spacer(Modifier.height(Spacing.small))
        // 버튼은 카드 안쪽 여백만 남기고 가로를 채웁니다.
        VoteitTonalButton(
            text = stringResource(R.string.feed_details),
            onClick = onOpenResult,
            modifier = Modifier.fillMaxWidth(),
            enabled = interactive,
        )
    }
}

@Composable
private fun ResultRow(labelWidth: Dp, option: Option, myChoice: Boolean, percent: Int?, fraction: () -> Float) {
    val color = DirectionColors.of(option.direction)
    val textColor = if (myChoice) color else MaterialTheme.colorScheme.onSurface
    val labelStyle = MaterialTheme.typography.labelLarge
    val choiceDescription = if (myChoice) stringResource(R.string.feed_my_choice) else null
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            if (choiceDescription != null) stateDescription = choiceDescription
        },
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(DirectionIcons.of(option.direction)),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(Sizes.icon),
        )
        Text(
            option.label,
            modifier = Modifier.width(labelWidth),
            color = textColor,
            style = labelStyle,
            fontWeight = if (myChoice) FontWeight.Bold else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        CardResultBar(color, fraction, Modifier.weight(1f))
        if (percent == null) {
            Spacer(Modifier.width(Sizes.cardResultPercentWidth))
        } else {
            Text(
                stringResource(R.string.feed_percentage, percent),
                modifier = Modifier.width(Sizes.cardResultPercentWidth),
                color = textColor,
                style = labelStyle,
                fontWeight = if (myChoice) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.End,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CardResultBar(color: Color, fraction: () -> Float, modifier: Modifier) {
    Canvas(modifier.height(Sizes.cardResultBarHeight)) {
        val progress = fraction().coerceIn(0f, 1f)
        if (progress > 0f) {
            val width = (size.width * progress).coerceAtLeast(size.height).coerceAtMost(size.width)
            drawRoundRect(
                color = color,
                topLeft = Offset(if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width, 0f),
                size = Size(width, size.height),
                cornerRadius = CornerRadius(size.height / 2f),
            )
        }
    }
}
