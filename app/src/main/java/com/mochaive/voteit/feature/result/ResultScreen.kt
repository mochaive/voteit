package com.mochaive.voteit.feature.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.component.EmptyView
import com.mochaive.voteit.core.designsystem.component.ErrorView
import com.mochaive.voteit.core.designsystem.component.LoadingView
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.model.ResultAccess
import com.mochaive.voteit.feature.opinion.OpinionList
import com.mochaive.voteit.feature.opinion.OpinionSheet

@Composable
fun ResultScreen(
    questionId: String,
    onBack: () -> Unit,
    onGoVote: (questionId: String) -> Unit,
    viewModel: ResultViewModel = viewModel(factory = ResultViewModel.factory(questionId)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showOpinion by remember(questionId) { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize().padding(Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.result_back),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(stringResource(R.string.result_title), style = MaterialTheme.typography.headlineMedium)
        }
        when {
            state.isLoading -> LoadingView()
            state.isError -> ErrorView(onRetry = viewModel::load)
            else -> when (val access = state.access) {
                is ResultAccess.Visible -> {
                    Text(access.result.question.title, style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.result_participants, access.result.participantCount), style = MaterialTheme.typography.bodyLarge)
                    OpinionList(questionId = questionId, modifier = Modifier.weight(1f))
                    Button(onClick = { showOpinion = true }) { Text(stringResource(R.string.result_write_opinion)) }
                }
                is ResultAccess.Locked -> {
                    Text(access.question.title, style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.result_locked), style = MaterialTheme.typography.bodyLarge)
                    Button(onClick = { onGoVote(questionId) }) { Text(stringResource(R.string.result_go_vote)) }
                }
                null -> EmptyView(
                    message = stringResource(R.string.result_not_found),
                    actionLabel = stringResource(R.string.result_back),
                    onAction = onBack,
                )
            }
        }
    }
    val question = (state.access as? ResultAccess.Visible)?.result?.question
    if (showOpinion && question != null) {
        OpinionSheet(question = question, onDismiss = { showOpinion = false })
    }
}
