package com.mochaive.voteit.feature.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.component.EmptyView
import com.mochaive.voteit.core.designsystem.component.ErrorView
import com.mochaive.voteit.core.designsystem.component.LoadingView
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.feature.opinion.OpinionSheet

@Composable
fun FeedScreen(
    focusQuestionId: String?,
    onOpenResult: (String) -> Unit,
    onCreateQuestion: () -> Unit,
    viewModel: FeedViewModel = viewModel(factory = FeedViewModel.factory(focusQuestionId)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val question = state.questions.firstOrNull()
    var showOpinion by remember(question?.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        Text(stringResource(R.string.feed_title), style = MaterialTheme.typography.headlineMedium)
        when {
            state.isLoading -> LoadingView()
            state.isError -> ErrorView(onRetry = viewModel::load)
            question == null -> EmptyView(
                message = stringResource(R.string.feed_empty),
                subMessage = stringResource(R.string.feed_empty_hint),
                actionLabel = stringResource(R.string.feed_create_question),
                onAction = onCreateQuestion,
            )
            else -> {
                Text(question.interests.joinToString(), style = MaterialTheme.typography.labelLarge)
                Text(question.title, style = MaterialTheme.typography.titleLarge)
                Button(onClick = viewModel::skip, enabled = !state.isSkipping) {
                    if (state.isSkipping) androidx.compose.material3.CircularProgressIndicator()
                    else Text(stringResource(R.string.feed_skip))
                }
                Button(onClick = { onOpenResult(question.id) }) { Text(stringResource(R.string.feed_details)) }
                Button(onClick = { showOpinion = true }) { Text(stringResource(R.string.feed_write_opinion)) }
            }
        }
    }
    if (showOpinion && question != null) {
        OpinionSheet(question = question, onDismiss = { showOpinion = false })
    }
}
