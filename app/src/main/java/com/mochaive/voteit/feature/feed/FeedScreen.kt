package com.mochaive.voteit.feature.feed

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.component.EmptyView
import com.mochaive.voteit.core.designsystem.component.ErrorView
import com.mochaive.voteit.core.designsystem.component.LoadingView
import com.mochaive.voteit.core.designsystem.component.LocalShowSnackbar
import com.mochaive.voteit.core.designsystem.theme.Sizes
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.model.Question
import com.mochaive.voteit.feature.feed.card.FeedCard
import com.mochaive.voteit.feature.feed.card.rememberDirectionGuide

@Composable
fun FeedScreen(
    focusQuestionId: String?,
    onOpenResult: (String) -> Unit,
    onCreateQuestion: () -> Unit,
    viewModel: FeedViewModel = viewModel(factory = FeedViewModel.factory(focusQuestionId)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var skipping by remember { mutableStateOf<Question?>(null) }
    val front = skipping ?: state.currentFront
    val back = if (skipping == null) state.currentBack else null
    val question = front ?: back?.question
    val guide = rememberDirectionGuide(state.currentFront?.takeIf { skipping == null })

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

    Column(Modifier.fillMaxSize().then(guide.touchModifier())) {
        Box(
            modifier = Modifier.fillMaxWidth().height(Sizes.button).padding(horizontal = Spacing.medium),
        ) {
            Text(
                stringResource(R.string.feed_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.align(Alignment.CenterStart),
            )
            if (front != null) {
                TextButton(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    enabled = skipping == null && state.votingDirection == null,
                    onClick = {
                        val latest = viewModel.uiState.value
                        if (skipping == null && latest.votingDirection == null && latest.currentFront?.id == front.id) {
                            guide.stop()
                            skipping = front
                            viewModel.skip()
                        }
                    },
                ) { Text(stringResource(R.string.feed_skip)) }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
            when {
                skipping == null && state.isLoading -> LoadingView()
                skipping == null && state.isError -> ErrorView(onRetry = viewModel::retry)
                question != null -> key(question.id) {
                    FeedCard(
                        question = question,
                        back = back,
                        votingDirection = state.votingDirection,
                        canGoPrevious = state.canGoPrevious,
                        guide = guide,
                        skipping = skipping != null,
                        onSkipFinished = { skipping = null },
                        onVote = { if (skipping == null) viewModel.vote(it) },
                        onNext = viewModel::next,
                        onPrevious = viewModel::previous,
                        onRetry = viewModel::retryResult,
                        onOpenResult = { onOpenResult(question.id) },
                    )
                }
                state.isLoadingMore -> LoadingView()
                else -> EmptyFeed(state.isRefreshing, viewModel::refresh, onCreateQuestion)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmptyFeed(isRefreshing: Boolean, onRefresh: () -> Unit, onCreateQuestion: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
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
