package com.mochaive.voteit.feature.feed.card

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.util.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.mochaive.voteit.core.designsystem.theme.CardColors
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
    /** 높이 ÷ 폭. 1보다 작아 가로로 긴 카드입니다. 글만 들어가므로 정사각형일 필요가 없습니다. */
    const val aspectRatio = 0.88f
    const val heightFraction = 0.55f
    const val peekScale = 0.85f
    /** 끄는 사각형의 모서리 둥글기(%)와 쉴 때 기울기. 로고의 기울어진 카드 표시와 같게 맞춥니다. */
    const val tokenCornerPercent = 28
    const val tokenRestAngle = -8f
    /** 끄는 사각형이 나타나기 시작할 때의 크기 배율. */
    const val tokenStartScale = 0.6f
}

private const val FlipMillis = 400
private const val RevealMillis = 150
private const val BackAngle = 180f
private const val SideAngle = 90f
private const val PeekAngle = 120f

/** 피드 카드의 크기와 자리. 카드와 이웃 회색 카드, 세로 넘기기 판정이 같은 값을 씁니다. */
internal data class CardLayout(
    val width: Dp,
    val height: Dp,
    /** 화면 가운데에서 카드 가운데까지 세로 거리. 로고 아래와 하단 탭 위 사이의 가운데에 둡니다. */
    val centerShift: Dp,
    /** 지금 카드 가운데에서 바로 옆 회색 카드 가운데까지 거리. 둘 사이가 Spacing.large가 됩니다. */
    val peekShift: Dp,
    /** 회색 카드끼리의 가운데 거리. 회색 카드 사이도 Spacing.large입니다. */
    val peekStep: Dp,
)

internal fun cardLayout(maxWidth: Dp, maxHeight: Dp, padding: PaddingValues): CardLayout {
    val top = padding.calculateTopPadding()
    val bottom = padding.calculateBottomPadding()
    val pageHeight = maxHeight - top - bottom
    val width = minOf(maxWidth - Spacing.large * 2, Sizes.cardMaxWidth, pageHeight * CardDimens.heightFraction / CardDimens.aspectRatio)
    val height = width * CardDimens.aspectRatio
    return CardLayout(
        width = width,
        height = height,
        centerShift = (top - bottom) / 2,
        peekShift = height * (1f + CardDimens.peekScale) / 2f + Spacing.large,
        peekStep = height * CardDimens.peekScale + Spacing.large,
    )
}

@Composable
internal fun FeedCard(
    question: Question,
    back: VotedCard?,
    votingDirection: Direction?,
    hasPrevious: Boolean,
    layout: CardLayout,
    guide: DirectionGuide,
    contentPadding: PaddingValues,
    onRevealChange: (Boolean) -> Unit,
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
    var leaving by remember { mutableStateOf(false) }
    var animateFirstResult by remember { mutableStateOf(back == null) }
    val motion = remember { Animatable(Offset.Zero, Offset.VectorConverter) }

    val targetAngle = if (back == null) 0f else BackAngle
    val flip by animateFloatAsState(targetAngle, tween(FlipMillis), label = "투표 카드 뒤집기")
    val interactive = votingDirection == null && !leaving && flip == targetAngle
    val offset = drag ?: motion.value
    val direction = dragDirection(offset.x, offset.y)
    val distance = dragDistance(offset.x, offset.y)
    val emphasis = direction?.takeIf { drag != null && back == null && it in usedDirections && isHighlighted(distance) }
    val borderDirection = votingDirection ?: emphasis
    val peeking = back != null && flip == BackAngle && !leaving && direction.isHorizontal()
    val angle = flip - if (peeking) (offset.x / THRESHOLD_DP).coerceIn(-1f, 1f) * PeekAngle else 0f
    val backVisible = back != null && abs(if (angle > BackAngle) angle - 2f * BackAngle else angle) >= SideAngle

    // PRD 5.4: 앞면을 끄는 동안(손을 뗀 뒤 돌아오는 동안 포함) 카드를 작은 사각형으로 줄입니다.
    val collapsed = back == null && (drag != null || motion.value != Offset.Zero)
    val collapse by animateFloatAsState(if (collapsed) 1f else 0f, tween(RevealMillis), label = "카드 줄이기")
    val tokenColor by animateColorAsState(
        emphasis?.let(DirectionColors::of) ?: CardColors.of(question.id),
        label = "끄는 사각형 색",
    )

    // PRD 5.4, 5.6: 앞면을 끄는 동안과 첫 실행 안내 동안에만 주변을 흐리게 하고 선택지를 보여 줍니다.
    val revealing = back == null && (drag != null || guide.playing)
    val reveal by animateFloatAsState(if (revealing) 1f else 0f, tween(RevealMillis), label = "선택지 보이기")
    val revealChange by rememberUpdatedState(onRevealChange)
    LaunchedEffect(revealing) { revealChange(revealing) }
    // 끄는 도중 카드가 바뀌거나 사라져도 어둡기가 남지 않게 합니다.
    DisposableEffect(Unit) { onDispose { revealChange(false) } }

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

    Box(Modifier.fillMaxSize()) {
        // 입력 영역은 고정하고 표면만 움직여, 이동량을 화면 좌표에서 읽습니다.
        Box(
            modifier = Modifier.align(Alignment.Center).offset(y = layout.centerShift)
                .size(layout.width, layout.height)
                .cardGestures(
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
                            // 앞면: 네 방향 모두 투표 (PRD 5.4). 질문 전환은 카드 밖에서 위아래로 밉니다.
                            settle()
                            releaseDirection(released.x, released.y, usedDirections)?.let(onVote)
                        } else {
                            // 뒷면: 위아래는 질문 전환, 좌우는 엿보기 (PRD 5.7).
                            val releasedDirection = dragDirection(released.x, released.y)
                            val pastThreshold = isPastThreshold(dragDistance(released.x, released.y))
                            when {
                                pastThreshold && releasedDirection == Direction.UP -> {
                                    leaving = true
                                    onNext()
                                }
                                pastThreshold && releasedDirection == Direction.DOWN && hasPrevious -> {
                                    leaving = true
                                    onPrevious()
                                }
                                else -> settle()
                            }
                        }
                    },
                    onCancel = ::settle,
                    onLongPress = ::openOpinion,
                )
                .then(if (interactive) Modifier.semantics {
                    onLongClick {
                        openOpinion()
                        true
                    }
                } else Modifier),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    val nudge = guide.offset
                    val movingSideways = back != null && direction.isHorizontal()
                    // 앞면은 제자리에서 끄는 사각형 크기로 줄어들며 사라집니다. 뒷면만 위아래로 따라 움직입니다 (PRD 5.4, 5.7).
                    translationX = nudge.x.dp.toPx()
                    translationY = ((if (back == null || movingSideways) 0f else offset.y) + nudge.y).dp.toPx()
                    val shrink = lerp(1f, Sizes.dragToken / layout.width, collapse)
                    scaleX = shrink
                    scaleY = shrink
                    alpha = 1f - collapse
                    rotationY = angle
                    cameraDistance = maxOf(layout.width, Sizes.button).toPx() * CardDimens.cameraDistanceFactor
                },
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                // 강조·투표 중에는 방향 색 테두리 (PRD 5.4, 5.5). 흰 뒷면은 옅은 선으로 바탕과 나눕니다.
                border = when {
                    borderDirection != null -> BorderStroke(Sizes.borderActive, DirectionColors.of(borderDirection))
                    backVisible -> BorderStroke(Sizes.border, MaterialTheme.colorScheme.outlineVariant)
                    else -> null
                },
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

        if (reveal > 0f) {
            DirectionLabels(
                options = question.options,
                emphasis = emphasis,
                scale = if (votingDirection == null) labelScale(distance) else 1f,
                progress = reveal,
                modifier = Modifier.fillMaxSize().padding(contentPadding).zIndex(1f),
            )
        }

        // 카드 대신 손가락을 따라가는 작은 사각형. 글자 없이 카드 색만 보이고, 강조된 방향에서는 방향 색이 됩니다 (PRD 5.4).
        // 선택지보다 앞에 그려, 선택지 위를 지나가도 가려지지 않습니다.
        if (collapse > 0f) {
            Box(
                Modifier.align(Alignment.Center).offset(y = layout.centerShift)
                    .zIndex(2f)
                    .size(Sizes.dragToken)
                    .graphicsLayer {
                        translationX = offset.x.dp.toPx()
                        translationY = offset.y.dp.toPx()
                        rotationZ = CardDimens.tokenRestAngle + tiltDegrees(offset.x)
                        val grow = lerp(CardDimens.tokenStartScale, 1f, collapse)
                        scaleX = grow
                        scaleY = grow
                        alpha = collapse
                    }
                    .background(tokenColor, RoundedCornerShape(percent = CardDimens.tokenCornerPercent)),
            )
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

/** 앞면: 그라데이션 바탕에 관심사 태그와 질문 제목을 글자로만 둡니다. 제목이 카드의 중심입니다. */
@Composable
private fun CardFront(question: Question, votingDirection: Direction?) {
    Box(
        Modifier.fillMaxSize()
            .background(CardColors.of(question.id))
            .padding(horizontal = Spacing.large, vertical = Spacing.medium),
    ) {
        Column(
            modifier = Modifier.align(Alignment.CenterStart).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            Text(
                text = question.interests.joinToString("  |  "),
                style = MaterialTheme.typography.labelLarge,
                color = CardColors.content.copy(alpha = CardColors.secondaryAlpha),
            )
            Text(
                text = question.title,
                style = titleStyleFor(question.title),
                color = CardColors.content,
            )
        }
        if (votingDirection != null) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.TopEnd).size(Sizes.progress),
                color = CardColors.content,
                strokeWidth = Sizes.progressStroke,
            )
        }
    }
}

/** 낮은 카드에 80자 제목까지 들어가도록, 짧은 제목은 크게 긴 제목은 작게 씁니다. 글꼴은 앱 기본 글꼴(Pretendard) 굵은체입니다. */
@Composable
private fun titleStyleFor(title: String): TextStyle = when {
    title.length <= 14 -> MaterialTheme.typography.headlineMedium
    title.length <= 28 -> MaterialTheme.typography.headlineSmall
    title.length <= 45 -> MaterialTheme.typography.titleLarge
    else -> MaterialTheme.typography.titleMedium
}.copy(fontWeight = FontWeight.Bold)

/**
 * 지금 카드 위(이전)나 아래(다음)에 일직선으로 늘어놓는 작은 자리 표시 카드. 테두리 없이 옅은 회색 바탕만 채웁니다 (PRD 5.2).
 * [position]은 지금 카드 자리에서 몇 칸 떨어졌는지입니다. 음수는 위(이전), 양수는 아래(다음)입니다.
 * 질문을 바꾸는 동안에는 소수가 되어, 회색 카드가 지금 카드와 함께 한 칸씩 미끄러집니다. 0에 가까울수록 지금 카드 크기에 가까워집니다.
 */
@Composable
internal fun PeekCard(layout: CardLayout, position: () -> Float, modifier: Modifier = Modifier) {
    Box(
        modifier.offset(y = layout.centerShift)
            .size(layout.width, layout.height)
            .graphicsLayer {
                val slot = position()
                val near = abs(slot).coerceAtMost(1f)
                val distance = layout.peekShift * near + layout.peekStep * (abs(slot) - 1f).coerceAtLeast(0f)
                translationY = (if (slot > 0f) distance else -distance).toPx()
                val scale = lerp(1f, CardDimens.peekScale, near)
                scaleX = scale
                scaleY = scale
            }
            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.extraLarge),
    )
}

/** 화면에 늘어놓는 회색 카드 수(위아래 각각). 이보다 먼 카드는 화면 밖이라 그리지 않습니다. */
internal const val PeekRange = 3

private fun Direction?.isHorizontal(): Boolean = this == Direction.LEFT || this == Direction.RIGHT
