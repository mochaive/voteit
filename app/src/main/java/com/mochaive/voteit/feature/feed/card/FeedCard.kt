package com.mochaive.voteit.feature.feed.card

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.mochaive.voteit.core.designsystem.component.DirectionChip
import com.mochaive.voteit.core.designsystem.component.InterestChip
import com.mochaive.voteit.core.designsystem.theme.DirectionColors
import com.mochaive.voteit.core.designsystem.theme.Sizes
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.model.Direction
import com.mochaive.voteit.core.model.Question
import com.mochaive.voteit.feature.feed.CardResult
import com.mochaive.voteit.feature.feed.VotedCard
import com.mochaive.voteit.feature.opinion.OpinionSheet
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private object CardDimens {
    const val cameraDistanceFactor = 3f
    const val sideLabelFraction = 0.25f
    const val heightFraction = 0.8f
}

private const val FlipMillis = 400
private const val ExitMillis = 220
private const val BackAngle = 180f
private const val SideAngle = 90f
private const val PeekAngle = 120f

@Composable
internal fun FeedCard(
    question: Question,
    back: VotedCard?,
    votingDirection: Direction?,
    canGoPrevious: Boolean,
    guide: DirectionGuide,
    skipping: Boolean,
    onSkipFinished: () -> Unit,
    onVote: (Direction) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onRetry: () -> Unit,
    onOpenResult: () -> Unit,
) {
    val usedDirections = remember(question.options) { question.options.map { it.direction } }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var showOpinion by remember(question.id) { mutableStateOf(false) }
    var drag by remember { mutableStateOf<Offset?>(null) }
    var settling by remember { mutableStateOf<Job?>(null) }
    var exiting by remember { mutableStateOf(false) }
    var animateFirstResult by remember { mutableStateOf(back == null) }
    val motion = remember { Animatable(Offset.Zero, Offset.VectorConverter) }

    val targetAngle = if (back == null) 0f else BackAngle
    val flip by animateFloatAsState(targetAngle, tween(FlipMillis), label = "투표 카드 뒤집기")
    val interactive = votingDirection == null && !skipping && !exiting && flip == targetAngle
    val offset = drag ?: motion.value
    val direction = dragDirection(offset.x, offset.y)
    val distance = dragDistance(offset.x, offset.y)
    val emphasis = direction?.takeIf { drag != null && back == null && !skipping && it in usedDirections && isHighlighted(distance) }
    val borderDirection = votingDirection ?: emphasis
    val peeking = back != null && flip == BackAngle && !exiting && direction.isHorizontal()
    val angle = flip - if (peeking) (offset.x / THRESHOLD_DP).coerceIn(-1f, 1f) * PeekAngle else 0f
    val backVisible = back != null && abs(if (angle > BackAngle) angle - 2f * BackAngle else angle) >= SideAngle

    fun settle() {
        val from = drag ?: motion.value
        settling?.cancel()
        settling = scope.launch {
            motion.snapTo(from)
            drag = null
            motion.animateTo(Offset.Zero, spring(stiffness = Spring.StiffnessMediumLow))
        }
    }

    fun openOpinion() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        showOpinion = true
    }

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val exitDistance = maxHeight.value
        val sideLabelWidth = minOf(maxWidth * CardDimens.sideLabelFraction, Sizes.sideLabelMaxWidth)
        val frontWidth = minOf(maxWidth - sideLabelWidth * 2, Sizes.cardMaxWidth)
        val backWidth = minOf(maxWidth - minOf(Spacing.medium * 2, sideLabelWidth), Sizes.cardMaxWidth)
        val cardWidth = if (flip >= SideAngle) backWidth else frontWidth
        val cardHeight = minOf(maxHeight * CardDimens.heightFraction, Sizes.cardMaxHeight)

        LaunchedEffect(skipping) {
            if (skipping) {
                settling?.cancel()
                motion.snapTo(drag ?: motion.value)
                drag = null
                motion.animateTo(Offset(0f, exitDistance), tween(ExitMillis))
                motion.snapTo(Offset.Zero)
                onSkipFinished()
            }
        }

        if (back == null && !skipping) {
            question.options.forEach { option ->
                val edge = when (option.direction) {
                    Direction.LEFT -> AbsoluteAlignment.CenterLeft
                    Direction.RIGHT -> AbsoluteAlignment.CenterRight
                    Direction.UP -> Alignment.TopCenter
                    Direction.DOWN -> Alignment.BottomCenter
                }
                DirectionChip(
                    direction = option.direction,
                    label = option.label,
                    modifier = Modifier.align(edge)
                        .zIndex(1f)
                        .widthIn(max = if (option.direction.isHorizontal()) sideLabelWidth else frontWidth)
                        .padding(Spacing.extraSmall)
                        .graphicsLayer {
                            val scale = if (option.direction == emphasis && votingDirection == null) labelScale(distance) else 1f
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = when (option.direction) {
                                Direction.LEFT -> TransformOrigin(0f, 0.5f)
                                Direction.RIGHT -> TransformOrigin(1f, 0.5f)
                                Direction.UP -> TransformOrigin(0.5f, 0f)
                                Direction.DOWN -> TransformOrigin(0.5f, 1f)
                            }
                        },
                )
            }
        }

        // 입력 영역은 고정하고 표면만 움직여, 이동량을 화면 좌표에서 읽습니다.
        Box(
            modifier = Modifier.size(cardWidth, cardHeight).cardGestures(
                enabled = interactive,
                onDrag = { previous, current ->
                    settling?.cancel()
                    drag = current
                    val currentDirection = dragDirection(current.x, current.y)
                    if (back == null && currentDirection != null && currentDirection in usedDirections &&
                        crossedThreshold(dragDistance(previous.x, previous.y), dragDistance(current.x, current.y))
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                },
                onRelease = { released ->
                    if (back == null) {
                        settle()
                        releaseDirection(released.x, released.y, usedDirections)?.let(onVote)
                    } else {
                        val releasedDirection = dragDirection(released.x, released.y)
                        val pastThreshold = isPastThreshold(dragDistance(released.x, released.y))
                        if (pastThreshold && (releasedDirection == Direction.UP ||
                                releasedDirection == Direction.DOWN && canGoPrevious)
                        ) {
                            val upwards = releasedDirection == Direction.UP
                            exiting = true
                            settling = scope.launch {
                                motion.snapTo(released)
                                drag = null
                                motion.animateTo(Offset(0f, if (upwards) -exitDistance else exitDistance), tween(ExitMillis))
                                if (upwards) onNext() else onPrevious()
                            }
                        } else {
                            settle()
                        }
                    }
                },
                onCancel = ::settle,
                onLongPress = ::openOpinion,
            ).then(if (interactive) Modifier.semantics {
                onLongClick {
                    openOpinion()
                    true
                }
            } else Modifier),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    val nudge = guide.offset
                    val movingSideways = back != null && !exiting && direction.isHorizontal()
                    translationX = ((if (back == null || exiting) offset.x else 0f) + nudge.x).dp.toPx()
                    translationY = ((if (movingSideways) 0f else offset.y) + nudge.y).dp.toPx()
                    rotationZ = if (back == null) tiltDegrees(offset.x) else 0f
                    rotationY = angle
                    cameraDistance = maxOf(cardWidth, Sizes.button).toPx() * CardDimens.cameraDistanceFactor
                },
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = if (borderDirection == null) BorderStroke(Sizes.border, MaterialTheme.colorScheme.outline)
                else BorderStroke(Sizes.borderActive, DirectionColors.of(borderDirection)),
            ) {
                if (backVisible && back != null) {
                    if (animateFirstResult && back.result is CardResult.Loaded) {
                        SideEffect { animateFirstResult = false }
                    }
                    Box(Modifier.fillMaxSize().graphicsLayer { rotationY = BackAngle }) {
                        CardBack(
                            card = back,
                            animateOnAppear = animateFirstResult,
                            interactive = interactive,
                            onRetry = onRetry,
                            onOpenResult = onOpenResult,
                        )
                    }
                } else {
                    CardFront(question, votingDirection)
                }
            }
        }
    }

    if (showOpinion) {
        OpinionSheet(
            question = question,
            onDismiss = { showOpinion = false },
            myOptionId = back?.let { card -> question.options.firstOrNull { it.direction == card.direction }?.id },
        )
    }
}

@Composable
private fun CardFront(question: Question, votingDirection: Direction?) {
    Box(Modifier.fillMaxSize().padding(Spacing.medium)) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
            ) {
                question.interests.forEach { InterestChip(label = it) }
            }
            Text(question.title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        }
        if (votingDirection != null) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.BottomCenter).size(Sizes.progress),
                color = DirectionColors.of(votingDirection),
                strokeWidth = Sizes.progressStroke,
            )
        }
    }
}

private fun Direction?.isHorizontal(): Boolean = this == Direction.LEFT || this == Direction.RIGHT
