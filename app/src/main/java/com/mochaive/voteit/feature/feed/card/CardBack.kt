package com.mochaive.voteit.feature.feed.card

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.component.ErrorView
import com.mochaive.voteit.core.designsystem.component.VoteitOutlinedButton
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

    Column(
        modifier = Modifier.fillMaxSize().padding(Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.feed_result),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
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
        if (result != null) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
            ) {
                Text(
                    stringResource(R.string.feed_participants, result.participantCount),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    stringResource(R.string.feed_opinions, result.opinionCount),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        VoteitOutlinedButton(
            text = stringResource(R.string.feed_details),
            onClick = onOpenResult,
            enabled = interactive,
        )
    }
}

@Composable
private fun ResultRow(option: Option, myChoice: Boolean, percent: Int?, fraction: () -> Float) {
    val color = DirectionColors.of(option.direction)
    val track = MaterialTheme.colorScheme.surfaceVariant
    val border = if (myChoice) Modifier.border(Sizes.border, color, MaterialTheme.shapes.small) else Modifier
    Column(
        modifier = Modifier.fillMaxWidth().then(border).padding(Spacing.extraSmall),
        verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(DirectionIcons.of(option.direction)),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(Sizes.icon),
            )
            Column(Modifier.weight(1f)) {
                Text(option.label, style = MaterialTheme.typography.bodyMedium)
                if (myChoice) {
                    Text(stringResource(R.string.feed_my_choice), style = MaterialTheme.typography.labelSmall)
                }
            }
            if (percent != null) {
                Text(stringResource(R.string.feed_percentage, percent), style = MaterialTheme.typography.labelLarge)
            }
        }
        Canvas(Modifier.fillMaxWidth().height(Spacing.small)) {
            val radius = CornerRadius(size.height / 2f)
            drawRoundRect(track, cornerRadius = radius)
            val width = size.width * fraction().coerceIn(0f, 1f)
            if (width > 0f) drawRoundRect(color, size = Size(width, size.height), cornerRadius = radius)
        }
    }
}
