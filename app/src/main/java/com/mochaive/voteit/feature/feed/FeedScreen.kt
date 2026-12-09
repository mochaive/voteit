package com.mochaive.voteit.feature.feed

import com.mochaive.voteit.core.designsystem.theme.FocusFadeAlpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import kotlin.math.abs
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.component.EmptyView
import com.mochaive.voteit.core.designsystem.component.ErrorView
import com.mochaive.voteit.core.designsystem.component.LoadingView
import com.mochaive.voteit.core.designsystem.component.LocalShowSnackbar
import com.mochaive.voteit.core.designsystem.component.VoteitLogo
import com.mochaive.voteit.core.designsystem.theme.Sizes
import com.mochaive.voteit.feature.feed.card.CardLayout
import com.mochaive.voteit.feature.feed.card.FeedCard
import com.mochaive.voteit.feature.feed.card.PeekCard
import com.mochaive.voteit.feature.feed.card.PeekRange
import com.mochaive.voteit.feature.feed.card.cardLayout
import com.mochaive.voteit.feature.feed.card.isPastThreshold
import com.mochaive.voteit.feature.feed.card.rememberDirectionGuide

@Composable
fun FeedScreen(
    focusQuestionId: String?,
    onOpenResult: (String) -> Unit,
    onCreateQuestion: () -> Unit,
    /** 드래그 중 화면을 어둡게 하는지 알립니다. `VoteitNavHost`가 하단 탭도 함께 흐리게 합니다. */
    onDimChange: (Boolean) -> Unit,
    /** 상태 표시줄과 하단 탭의 자리. 카드는 이 자리 뒤까지 그려지고, 로고와 안내 화면은 이 자리를 피합니다. */
    contentPadding: PaddingValues,
    viewModel: FeedViewModel = viewModel(factory = FeedViewModel.factory(focusQuestionId)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val guide = rememberDirectionGuide(state.currentFront)
    val dimChange by rememberUpdatedState(onDimChange)
    // Feed를 떠나면(Result, 다른 탭) 하단 탭 어둡기를 반드시 풉니다.
    DisposableEffect(Unit) { onDispose { dimChange(false) } }
    // 카드를 끄는 동안 로고와 앞뒤 카드를 흐리게 해 끄는 사각형과 선택지만 눈에 띄게 합니다 (PRD 5.4).
    var focused by remember { mutableStateOf(false) }
    val fade by animateFloatAsState(if (focused) FocusFadeAlpha else 0f, label = "주변 흐리게")
    val revealChange: (Boolean) -> Unit = {
        focused = it
        dimChange(it)
    }

    val showSnackbar = LocalShowSnackbar.current
    val snackbarText = when (state.snackbar) {
        FeedSnackbar.ERROR -> stringResource(R.string.feed_snackbar_error)
        FeedSnackbar.NOT_FOUND -> stringResource(R.string.feed_snackbar_not_found)
        null -> null
    }
    LaunchedEffect(state.snackbar) {
        if (snackbarText != null) {
            showSnackbar(snackbarText)
            viewModel.snackbarShown()
        }
    }

    // 질문을 바꾸면 회색 카드도 지금 카드와 같은 거리·같은 스프링으로 한 칸 미끄러집니다 (PRD 5.2).
    // index가 바뀐 프레임부터 [pageOffset]이 0으로 돌아갈 때까지 회색 카드는 이전 자리에서 출발합니다.
    val pageOffset = remember { Animatable(0f) }
    var settledIndex by remember { mutableIntStateOf(state.index) }
    LaunchedEffect(state.index) {
        val delta = state.index - settledIndex
        if (delta == 0) return@LaunchedEffect
        pageOffset.snapTo(pageOffset.value + delta)
        settledIndex = state.index
        pageOffset.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
    }

    // 상단에는 배경 없이 로고만 둡니다. 카드 목록이 로고와 하단 탭 뒤로 이어집니다 (PRD 5.2).
    val pagePadding = PaddingValues(
        top = contentPadding.calculateTopPadding() + Sizes.button,
        bottom = contentPadding.calculateBottomPadding(),
    )
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds().then(guide.touchModifier())) {
        val layout = cardLayout(maxWidth, maxHeight, pagePadding)
        val slidePx = with(LocalDensity.current) { layout.peekShift.roundToPx() }
        val pageSwipe = Modifier.pageSwipe(
            enabled = state.current != null && state.votingDirection == null,
            layout = layout,
            onNext = viewModel::next,
            onPrevious = { if (state.hasPrevious) viewModel.previous() },
        )
        when {
            state.isLoading -> LoadingView(Modifier.padding(pagePadding))
            state.isError && state.current == null ->
                ErrorView(onRetry = viewModel::retry, modifier = Modifier.padding(pagePadding))
            else -> Box(Modifier.fillMaxSize().then(pageSwipe)) {
                // 앞뒤 카드를 작은 회색 카드로 일직선으로 늘어놓아 하나의 세로 캐러셀처럼 보이게 합니다 (PRD 5.2).
                // 전환 중에는 가운데(step 0) 회색 카드도 그립니다. 들어오는 카드가 투명하게 시작해도 그 자리가 비지 않습니다.
                // 전환이 아닐 때는 그리지 않습니다. 끄는 동안 카드가 작은 사각형으로 줄면 그 뒤가 비어 보여야 하기 때문입니다.
                val shownIndex = state.index
                val moving = pageOffset.isRunning || shownIndex != settledIndex
                for (step in -PeekRange..PeekRange) {
                    if ((step != 0 || moving) && shownIndex + step in state.items.indices) {
                        PeekCard(
                            layout = layout,
                            position = { step + pageOffset.value + (shownIndex - settledIndex) },
                            modifier = Modifier.align(Alignment.Center).graphicsLayer { alpha = 1f - fade },
                        )
                    }
                }
                // 위로 넘기면 새 카드가 바로 아래 회색 카드 자리에서, 아래로 넘기면 바로 위 자리에서 들어옵니다.
                // 이동 거리는 회색 카드 한 칸이고, 회색 카드와 같은 스프링(기본 MediumLow)으로 움직입니다.
                AnimatedContent(
                    targetState = state.index,
                    transitionSpec = {
                        if (targetState > initialState) {
                            (slideInVertically { slidePx } + fadeIn()) togetherWith (slideOutVertically { -slidePx } + fadeOut())
                        } else {
                            (slideInVertically { -slidePx } + fadeIn()) togetherWith (slideOutVertically { slidePx } + fadeOut())
                        }
                    },
                    label = "질문 전환",
                ) { index ->
                    val item = state.items.getOrNull(index)
                    when {
                        item != null -> key(item.question.id) {
                            FeedCard(
                                question = item.question,
                                back = item.voted,
                                votingDirection = state.votingDirection.takeIf { index == state.index },
                                hasPrevious = index > 0,
                                layout = layout,
                                guide = guide,
                                contentPadding = pagePadding,
                                onRevealChange = revealChange,
                                onVote = viewModel::vote,
                                onNext = viewModel::next,
                                onPrevious = viewModel::previous,
                                onRetry = viewModel::retryResult,
                                onOpenResult = { onOpenResult(item.question.id) },
                            )
                        }
                        state.isLoadingMore -> LoadingView(Modifier.padding(pagePadding))
                        state.isError -> ErrorView(onRetry = viewModel::retry, modifier = Modifier.padding(pagePadding))
                        else -> EmptyFeed(state.isRefreshing, viewModel::refresh, onCreateQuestion, Modifier.padding(pagePadding))
                    }
                }
            }
        }
        VoteitLogo(
            Modifier.align(Alignment.TopCenter)
                .graphicsLayer { alpha = 1f - fade }
                .padding(top = contentPadding.calculateTopPadding())
                .height(Sizes.button)
                .wrapContentSize(),
        )
    }
}

/**
 * 카드 밖에서 위아래로 밀면 질문을 바꿉니다 (PRD 5.2). 카드 위에서 시작한 드래그는 카드가 처리하므로(투표, 엿보기) 여기서 받지 않습니다.
 * 임계 거리는 카드와 같은 [isPastThreshold]를 씁니다.
 */
@Composable
private fun Modifier.pageSwipe(
    enabled: Boolean,
    layout: CardLayout,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
): Modifier {
    val next by rememberUpdatedState(onNext)
    val previous by rememberUpdatedState(onPrevious)
    val currentLayout by rememberUpdatedState(layout)
    if (!enabled) return this
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val card = currentLayout
            val cardWidth = card.width.toPx()
            val cardHeight = card.height.toPx()
            val cardRect = Rect(
                offset = Offset(
                    (size.width - cardWidth) / 2f,
                    (size.height - cardHeight) / 2f + card.centerShift.toPx(),
                ),
                size = Size(cardWidth, cardHeight),
            )
            if (cardRect.contains(down.position)) return@awaitEachGesture
            var last = down
            do {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                last = change
            } while (change.pressed)
            val dy = (last.position.y - down.position.y) / density
            if (isPastThreshold(abs(dy))) {
                if (dy < 0f) next() else previous()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmptyFeed(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onCreateQuestion: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val pageHeight = maxHeight
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            EmptyView(
                message = stringResource(R.string.feed_empty),
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = pageHeight),
                subMessage = stringResource(R.string.feed_empty_hint),
                actionLabel = stringResource(R.string.feed_create_question),
                onAction = onCreateQuestion,
            )
        }
    }
}
