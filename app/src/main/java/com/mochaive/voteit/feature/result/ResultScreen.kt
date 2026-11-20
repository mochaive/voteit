package com.mochaive.voteit.feature.result

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.component.DirectionChip
import com.mochaive.voteit.core.designsystem.component.EmptyView
import com.mochaive.voteit.core.designsystem.component.ErrorView
import com.mochaive.voteit.core.designsystem.component.InterestChip
import com.mochaive.voteit.core.designsystem.component.LoadingView
import com.mochaive.voteit.core.designsystem.component.VoteitButton
import com.mochaive.voteit.core.designsystem.theme.DirectionColors
import com.mochaive.voteit.core.designsystem.theme.Sizes
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.designsystem.theme.VoteitTheme
import com.mochaive.voteit.core.model.Option
import com.mochaive.voteit.core.model.OptionCount
import com.mochaive.voteit.core.model.Question
import com.mochaive.voteit.core.model.ResultAccess
import com.mochaive.voteit.core.model.VoteResult
import com.mochaive.voteit.data.FakeData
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
    ResultContent(
        state = state,
        onBack = onBack,
        onRetry = viewModel::load,
        onGoVote = { onGoVote(questionId) },
        onWriteOpinion = { showOpinion = true },
        opinionList = { modifier -> OpinionList(questionId = questionId, modifier = modifier) },
    )
    val question = (state.access as? ResultAccess.Visible)?.result?.question
    if (showOpinion && question != null) {
        OpinionSheet(question = question, onDismiss = { showOpinion = false })
    }
}

@Composable
private fun ResultContent(
    state: ResultUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onGoVote: () -> Unit,
    onWriteOpinion: () -> Unit,
    opinionList: @Composable (Modifier) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.extraSmall, vertical = Spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.result_back),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(stringResource(R.string.result_title), style = MaterialTheme.typography.titleLarge)
        }
        Box(modifier = Modifier.weight(1f)) {
            when {
                state.isLoading -> LoadingView()
                state.isError -> ErrorView(onRetry = onRetry)
                else -> when (val access = state.access) {
                    is ResultAccess.Visible -> VisibleResult(access.result, opinionList)
                    is ResultAccess.Locked -> LockedResult(access.question, onGoVote)
                    // PRD 9.4: 질문을 찾을 수 없으면 오류 대신 안내와 "돌아가기"
                    null -> EmptyView(
                        message = stringResource(R.string.result_not_found),
                        actionLabel = stringResource(R.string.result_back),
                        onAction = onBack,
                    )
                }
            }
        }
        if (!state.isLoading && !state.isError && state.access is ResultAccess.Visible) {
            VoteitButton(
                text = stringResource(R.string.result_write_opinion),
                onClick = onWriteOpinion,
                modifier = Modifier.padding(Spacing.medium),
            )
        }
    }
}

/** PRD 9.2: 권한이 있을 때. */
@Composable
private fun VisibleResult(result: VoteResult, opinionList: @Composable (Modifier) -> Unit) {
    val counts = result.counts.associate { it.optionId to it.count }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        QuestionHeader(result.question)
        if (result.participantCount == 0) {
            Text(
                stringResource(R.string.result_no_votes),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            result.question.options.sortedBy { it.position }.forEach { option ->
                val count = counts[option.id] ?: 0
                ResultRow(
                    option = option,
                    count = count,
                    percent = percentOf(count, result.participantCount),
                    isMine = option.id == result.myOptionId,
                )
            }
        }
        Text(
            stringResource(R.string.result_participants, result.participantCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            stringResource(R.string.result_opinion_count, result.opinionCount),
            style = MaterialTheme.typography.titleMedium,
        )
        if (result.opinionCount == 0) {
            Text(
                stringResource(R.string.result_no_opinions),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            opinionList(Modifier.weight(1f))
        }
    }
}

/** PRD 9.3: 권한이 없을 때. 비율·표 수·의견은 보여 주지 않습니다. */
@Composable
private fun LockedResult(question: Question, onGoVote: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        QuestionHeader(question)
        question.options.sortedBy { it.position }.forEach { option ->
            DirectionChip(direction = option.direction, label = option.label)
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.large),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_lock),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.result_locked),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        VoteitButton(text = stringResource(R.string.result_go_vote), onClick = onGoVote)
    }
}

@Composable
private fun QuestionHeader(question: Question) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
            question.interests.forEach { InterestChip(label = it) }
        }
        Text(question.title, style = MaterialTheme.typography.headlineSmall)
    }
}

/** 선택지 행: 방향 칩, "내 선택", "NN%", "N표", 방향 색 비율 막대. 내 선택은 방향 색 테두리로 표시합니다. */
@Composable
private fun ResultRow(option: Option, count: Int, percent: Int, isMine: Boolean) {
    val color = DirectionColors.of(option.direction)
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isMine) Modifier.border(Sizes.border, color, shape) else Modifier)
            .padding(Spacing.small),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
            DirectionChip(direction = option.direction, label = option.label)
            if (isMine) {
                Text(stringResource(R.string.result_my_choice), style = MaterialTheme.typography.labelLarge, color = color)
            }
            Box(Modifier.weight(1f))
            Text(stringResource(R.string.result_percent, percent), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.result_votes, count),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        RatioBar(fraction = percent / 100f, color = color)
    }
}

@Composable
private fun RatioBar(fraction: Float, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(Spacing.small)
            .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(color, CircleShape),
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun ResultVisiblePreview() {
    val question = FakeData.questions.first { it.options.size == 4 }
    VoteitTheme {
        ResultContent(
            state = ResultUiState(
                access = ResultAccess.Visible(
                    VoteResult(
                        question = question,
                        counts = question.options.mapIndexed { i, o -> OptionCount(o.id, 10 - i * 3) },
                        participantCount = 22,
                        myOptionId = question.options.first().id,
                        opinionCount = 0,
                    ),
                ),
                isLoading = false,
            ),
            onBack = {},
            onRetry = {},
            onGoVote = {},
            onWriteOpinion = {},
            opinionList = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun ResultLockedPreview() {
    VoteitTheme {
        ResultContent(
            state = ResultUiState(access = ResultAccess.Locked(FakeData.questions[1]), isLoading = false),
            onBack = {},
            onRetry = {},
            onGoVote = {},
            onWriteOpinion = {},
            opinionList = {},
        )
    }
}
