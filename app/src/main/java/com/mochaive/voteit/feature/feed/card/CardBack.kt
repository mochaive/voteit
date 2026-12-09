package com.mochaive.voteit.feature.feed.card

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.style.TextOverflow
import com.mochaive.voteit.R
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.text.font.FontWeight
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
    // 버튼을 먼저 배치하고 남은 높이를 결과 영역에 줍니다. 선택지 4개여도 버튼은 잘리지 않습니다.
    // 안쪽 여백은 카드 규격대로 상하좌우 16dp입니다. 선택지 줄 사이는 8dp, 마지막 줄과 버튼 사이도 8dp 이상입니다.
    Column(Modifier.fillMaxSize().padding(Spacing.medium)) {
        Column(
            modifier = Modifier.weight(1f).clipToBounds(),
            verticalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.CenterVertically),
        ) {
            val participants = result?.participantCount ?: 0
            options.forEachIndexed { index, option ->
                val count = counts[option.id] ?: 0
                val ratio = if (participants > 0) count.toDouble() / participants else 0.0
                val percent = if (participants > 0) Math.round(count * 100.0 / participants).toInt() else 0
                val phaseOffset = index.toDouble() / options.size
                ResultRow(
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
private fun ResultRow(option: Option, myChoice: Boolean, percent: Int?, fraction: () -> Float) {
    val color = DirectionColors.of(option.direction)
    val track = MaterialTheme.colorScheme.surfaceVariant
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(DirectionIcons.of(option.direction)),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(Sizes.icon),
            )
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(Spacing.small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 뒷면은 요약입니다. 긴 선택지는 한 줄로 줄이고, 전체 글자는 "자세히 보기"(Result)에서 봅니다.
                Text(
                    option.label,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (myChoice) {
                    Surface(shape = MaterialTheme.shapes.extraSmall, color = DirectionColors.tint(option.direction), contentColor = color) {
                        // 작은 배지: 높이 20dp, 좌우 8dp, 글자는 가운데.
                        Box(Modifier.height(Sizes.badge).padding(horizontal = Spacing.small), contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.feed_my_choice), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (percent != null) {
                Text(
                    stringResource(R.string.feed_percentage, percent),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Canvas(Modifier.fillMaxWidth().height(Sizes.ratioBar)) {
            val radius = CornerRadius(size.height / 2f)
            drawRoundRect(track, cornerRadius = radius)
            val width = size.width * fraction().coerceIn(0f, 1f)
            if (width > 0f) drawRoundRect(color, size = Size(width, size.height), cornerRadius = radius)
        }
    }
}
