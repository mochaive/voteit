package com.mochaive.voteit.feature.result

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.component.EmptyView
import com.mochaive.voteit.core.designsystem.component.ErrorView
import com.mochaive.voteit.core.designsystem.component.InterestChip
import com.mochaive.voteit.core.designsystem.component.LoadingView
import com.mochaive.voteit.core.designsystem.component.RatioBar
import com.mochaive.voteit.core.designsystem.component.VoteitButton
import com.mochaive.voteit.core.designsystem.component.VoteitTopBar
import com.mochaive.voteit.core.designsystem.theme.DirectionColors
import com.mochaive.voteit.core.designsystem.theme.DirectionIcons
import com.mochaive.voteit.core.designsystem.theme.Sizes
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.designsystem.theme.VoteitTheme
import com.mochaive.voteit.core.model.Option
import com.mochaive.voteit.core.model.OptionCount
import com.mochaive.voteit.core.model.Question
import com.mochaive.voteit.core.model.ResultAccess
import com.mochaive.voteit.core.model.VoteResult
import com.mochaive.voteit.core.model.VoterStatsDimension
import com.mochaive.voteit.core.model.VoterStatsGroup
import com.mochaive.voteit.data.FakeData
import com.mochaive.voteit.feature.opinion.OpinionList
import com.mochaive.voteit.feature.opinion.OpinionSheet
import kotlin.math.roundToInt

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
        onRetryVoterStats = viewModel::retryVoterStats,
        onGoVote = { onGoVote(questionId) },
        onWriteOpinion = { showOpinion = true },
        opinionList = { modifier -> OpinionList(questionId = questionId, modifier = modifier) },
    )
    val visible = (state.access as? ResultAccess.Visible)?.result
    if (showOpinion && visible != null) {
        OpinionSheet(
            question = visible.question,
            onDismiss = { showOpinion = false },
            myOptionId = visible.myOptionId,
            onPosted = viewModel::refresh,
        )
    }
}

/**
 * 간격 규칙: 한 묶음 안은 [Spacing.small], 묶음(질문 / 결과 / 의견) 사이는 [Spacing.large].
 * 결과와 인구 통계는 함께 스크롤하고, 의견 목록은 화면 높이 안에서 자체 스크롤을 유지합니다.
 * 화면 좌우 여백은 [Spacing.medium]이고, 하단 주 버튼도 같은 여백에 맞춥니다.
 */
@Composable
private fun ResultContent(
    state: ResultUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onRetryVoterStats: () -> Unit,
    onGoVote: () -> Unit,
    onWriteOpinion: () -> Unit,
    opinionList: @Composable (Modifier) -> Unit,
) {
    val access = state.access.takeUnless { state.isLoading || state.isError }
    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(onBack)
        Box(modifier = Modifier.weight(1f)) {
            when {
                state.isLoading -> LoadingView()
                state.isError -> ErrorView(onRetry = onRetry)
                else -> when (access) {
                    is ResultAccess.Visible -> VisibleResult(access.result, state.voterStats, onRetryVoterStats, opinionList)
                    is ResultAccess.Locked -> LockedResult(access.question)
                    // PRD 9.4: 질문을 찾을 수 없으면 오류 대신 안내와 "돌아가기"
                    null -> EmptyView(
                        message = stringResource(R.string.result_not_found),
                        actionLabel = stringResource(R.string.result_back),
                        onAction = onBack,
                    )
                }
            }
        }
        when (access) {
            is ResultAccess.Visible -> BottomButton(stringResource(R.string.result_write_opinion), onWriteOpinion)
            is ResultAccess.Locked -> BottomButton(stringResource(R.string.result_go_vote), onGoVote)
            null -> Unit
        }
    }
}

@Composable
private fun TopBar(onBack: () -> Unit) {
    VoteitTopBar(
        title = stringResource(R.string.result_title),
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.result_back),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
    )
}

@Composable
private fun BottomButton(text: String, onClick: () -> Unit) {
    VoteitButton(
        text = text,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = Spacing.medium, vertical = Spacing.small),
    )
}

/** PRD 9.2: 권한이 있을 때. */
@Composable
private fun VisibleResult(
    result: VoteResult,
    voterStats: VoterStatsUiState?,
    onRetryVoterStats: () -> Unit,
    opinionList: @Composable (Modifier) -> Unit,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val counts = result.counts.associate { it.optionId to it.count }
    val options = result.question.options.sortedBy { it.position }
    val maxOpinionHeight = maxHeight
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
    ) {
        QuestionHeader(result.question, modifier = Modifier.padding(top = Spacing.small))

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
            if (result.participantCount == 0) {
                SecondaryText(stringResource(R.string.result_no_votes))
            } else {
                options.forEach { option ->
                    val count = counts[option.id] ?: 0
                    OptionRow(
                        option = option,
                        myChoice = option.id == result.myOptionId,
                        stats = { RowStats(count = count, percent = percentOf(count, result.participantCount)) },
                        bar = {
                            RatioBar(
                                color = DirectionColors.of(option.direction),
                                fraction = { count.toFloat() / result.participantCount },
                                trackColor = MaterialTheme.colorScheme.surface,
                            )
                        },
                    )
                }
            }
            SecondaryText(
                stringResource(R.string.result_participants, result.participantCount),
                modifier = Modifier.padding(top = Spacing.extraSmall),
            )
        }

        if (voterStats != null) {
            VoterStatsSection(result.question.id, options, voterStats, onRetryVoterStats)
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
            Text(
                stringResource(R.string.result_opinion_count, result.opinionCount),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            if (result.opinionCount == 0) {
                SecondaryText(stringResource(R.string.result_no_opinions))
            } else {
                opinionList(Modifier.heightIn(max = maxOpinionHeight))
            }
        }
    }
}

private enum class StatsTab(val key: String, val label: Int) {
    AGE("age", R.string.result_stats_age),
    GENDER("gender", R.string.result_stats_gender),
    COUNTRY("country", R.string.result_stats_country),
}

@Composable
private fun VoterStatsSection(
    questionId: String,
    options: List<Option>,
    state: VoterStatsUiState,
    onRetry: () -> Unit,
) {
    var selected by rememberSaveable(questionId) { mutableStateOf(StatsTab.AGE) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        PrimaryTabRow(selectedTabIndex = selected.ordinal) {
            StatsTab.entries.forEach { tab ->
                Tab(
                    selected = tab == selected,
                    onClick = { selected = tab },
                    text = { Text(stringResource(tab.label)) },
                )
            }
        }
        when (state) {
            VoterStatsUiState.Loading -> LoadingView(modifier = Modifier.padding(vertical = Spacing.medium))
            VoterStatsUiState.Error -> ErrorView(onRetry = onRetry)
            is VoterStatsUiState.Ready -> {
                val dimension = state.dimensions.firstOrNull { it.dimension == selected.key }
                when {
                    dimension?.hidden == true -> SecondaryText(stringResource(R.string.result_stats_hidden))
                    dimension == null || dimension.groups.isEmpty() -> SecondaryText(stringResource(R.string.result_stats_empty))
                    else -> dimension.groups.forEach { VoterStatsRow(it, options) }
                }
            }
        }
    }
}

@Composable
private fun VoterStatsRow(group: VoterStatsGroup, options: List<Option>) {
    val resources = LocalResources.current
    val participantCount = group.participantCount
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
            Text(
                voterStatsGroupLabel(group.key, resources::getString),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (group.suppressed) {
                SecondaryText(stringResource(R.string.result_stats_suppressed))
            } else if (participantCount != null) {
                SecondaryText(stringResource(R.string.result_stats_count, participantCount))
            }
        }
        if (!group.suppressed && participantCount != null) {
            Row(Modifier.fillMaxWidth().height(Spacing.small).clip(MaterialTheme.shapes.small)) {
                options.forEach { option ->
                    val fraction = voterStatsRatio(group.counts, option.id, participantCount)
                    if (fraction > 0f) {
                        Box(
                            Modifier.weight(fraction).fillMaxSize().background(DirectionColors.of(option.direction))
                                .semantics {
                                    val percent = resources.getString(R.string.result_percent, (fraction * 100).roundToInt())
                                    contentDescription = "${option.label} $percent"
                                },
                        )
                    }
                }
            }
        }
    }
}

/** PRD 9.3: 권한이 없을 때. 선택지는 아이콘과 텍스트만 보여 주고, 비율·표 수·의견은 없습니다. */
@Composable
private fun LockedResult(question: Question) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
    ) {
        QuestionHeader(question, modifier = Modifier.padding(top = Spacing.small))
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
            question.options.sortedBy { it.position }.forEach { option ->
                OptionRow(option = option, myChoice = false)
            }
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
            SecondaryText(stringResource(R.string.result_locked))
        }
    }
}

@Composable
private fun QuestionHeader(question: Question, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            question.interests.forEach { InterestChip(label = it) }
        }
        Text(keepWordsTogether(question.title), style = MaterialTheme.typography.headlineSmall)
    }
}

/**
 * 선택지 행. 행은 테두리 없이 옅은 회색 바탕을 채우고, 내 선택만 방향 색을 옅게 깐 바탕으로 바뀝니다.
 * 머리줄은 Feed 카드 뒷면과 같이 방향 색 아이콘, 선택지 텍스트, 그 아래 "내 선택"입니다.
 */
@Composable
private fun OptionRow(
    option: Option,
    myChoice: Boolean,
    stats: (@Composable RowScope.() -> Unit)? = null,
    bar: (@Composable () -> Unit)? = null,
) {
    val color = DirectionColors.of(option.direction)
    val fill = if (myChoice) DirectionColors.tint(option.direction) else MaterialTheme.colorScheme.surfaceVariant
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(fill, MaterialTheme.shapes.small)
            .padding(horizontal = Spacing.medium, vertical = Spacing.small),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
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
                modifier = Modifier.weight(1f).alignByBaseline(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            ) {
                Text(
                    option.label,
                    modifier = Modifier.weight(1f, fill = false).alignByBaseline(),
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (myChoice) {
                    Text(
                        stringResource(R.string.result_my_choice),
                        modifier = Modifier.alignByBaseline(),
                        style = MaterialTheme.typography.labelMedium,
                        color = color,
                    )
                }
            }
            stats?.invoke(this)
        }
        bar?.invoke()
    }
}

/** "N표"와 "NN%". 숫자는 오른쪽 끝에 맞춥니다. */
@Composable
private fun RowScope.RowStats(count: Int, percent: Int) {
    Text(
        stringResource(R.string.result_votes, count),
        modifier = Modifier.alignByBaseline(),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        stringResource(R.string.result_percent, percent),
        modifier = Modifier.alignByBaseline(),
        style = MaterialTheme.typography.titleMedium,
    )
}

/**
 * 한국어 제목이 어절 중간("무엇인가 / 요?")에서 줄바꿈되지 않도록, 어절 안의 글자 사이에
 * 보이지 않는 WORD JOINER(U+2060)를 넣습니다. 줄은 띄어쓰기에서만 바뀝니다.
 */
internal fun keepWordsTogether(text: String): String =
    text.split(' ').joinToString(" ") { word -> word.toList().joinToString(WORD_JOINER) }

private const val WORD_JOINER = "\u2060"

@Composable
private fun SecondaryText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun ResultVisiblePreview() {
    val question = FakeData.questions.first { it.options.size == 3 }
    VoteitTheme {
        ResultContent(
            state = ResultUiState(
                access = ResultAccess.Visible(
                    VoteResult(
                        question = question,
                        counts = question.options.mapIndexed { i, o -> OptionCount(o.id, 10 - i * 3) },
                        participantCount = 21,
                        myOptionId = question.options.first().id,
                        opinionCount = 0,
                    ),
                ),
                isLoading = false,
                voterStats = VoterStatsUiState.Ready(
                    listOf(
                        VoterStatsDimension(
                            dimension = "age",
                            hidden = false,
                            groups = listOf(
                                VoterStatsGroup("20s", 16, question.options.zip(listOf(8, 6, 2)) { option, count ->
                                    OptionCount(option.id, count)
                                }),
                                VoterStatsGroup("30s", suppressed = true),
                                VoterStatsGroup("40s_plus", suppressed = true),
                            ),
                        ),
                    ),
                ),
            ),
            onBack = {},
            onRetry = {},
            onRetryVoterStats = {},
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
            onRetryVoterStats = {},
            onGoVote = {},
            onWriteOpinion = {},
            opinionList = {},
        )
    }
}
