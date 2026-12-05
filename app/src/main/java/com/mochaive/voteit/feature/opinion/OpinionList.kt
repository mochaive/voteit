package com.mochaive.voteit.feature.opinion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.component.DirectionChip
import com.mochaive.voteit.core.designsystem.component.EmptyView
import com.mochaive.voteit.core.designsystem.component.ErrorView
import com.mochaive.voteit.core.designsystem.component.LoadingView
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.designsystem.theme.VoteitTheme
import com.mochaive.voteit.core.model.Opinion
import com.mochaive.voteit.core.model.Option
import com.mochaive.voteit.data.FakeData
import kotlin.time.Instant

/**
 * PRD 9.2: Result의 의견 목록. 최신순, 최대 100개.
 * 항목: 작성자 닉네임 또는 "익명", 연결한 선택지 칩(있을 때), 본문 전체, 날짜.
 */
@Composable
fun OpinionList(questionId: String, modifier: Modifier = Modifier) {
    val viewModel: OpinionListViewModel = viewModel(
        key = "opinion-list-" + questionId,
        factory = OpinionListViewModel.factory(questionId),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    when {
        state.isLoading && state.opinions.isEmpty() -> LoadingView(modifier)
        state.isError -> ErrorView(onRetry = viewModel::load, modifier = modifier)
        state.opinions.isEmpty() -> EmptyView(message = stringResource(R.string.opinion_empty), modifier = modifier)
        else -> OpinionItems(state.opinions, state.options, modifier)
    }
}

@Composable
private fun OpinionItems(opinions: List<Opinion>, options: Map<String, Option>, modifier: Modifier) {
    LazyColumn(modifier = modifier.fillMaxWidth()) {
        items(opinions, key = { it.id }) { opinion ->
            OpinionItem(opinion, opinion.optionId?.let(options::get))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun OpinionItem(opinion: Opinion, option: Option?) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                // PRD 2.3: 익명 의견은 "익명"으로 표시합니다.
                text = opinion.nickname?.takeUnless { opinion.isAnonymous }
                    ?: stringResource(R.string.opinion_anonymous),
                style = MaterialTheme.typography.titleSmall,
            )
            option?.let { DirectionChip(direction = it.direction, label = it.label) }
            Text(
                text = formatOpinionDate(opinion.createdAt),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
            )
        }
        Text(opinion.body, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview(showBackground = true)
@Composable
private fun OpinionListPreview() {
    VoteitTheme {
        val question = FakeData.questions[0]
        OpinionItems(
            opinions = listOf(
                Opinion("o1", question.id, question.options[0].id, "조용한 도서관에서 쉬는 게 좋아요.", false,
                    Instant.parse("2026-11-13T10:00:00Z"), "u1", "새내기"),
                Opinion("o2", question.id, null, "친구들과 이야기할 수 있는 카페가 좋아요.", true,
                    Instant.parse("2026-11-14T10:00:00Z")),
            ),
            options = question.options.associateBy { it.id },
            modifier = Modifier,
        )
    }
}
