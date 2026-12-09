package com.mochaive.voteit.feature.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.component.DirectionChip
import com.mochaive.voteit.core.designsystem.component.EmptyView
import com.mochaive.voteit.core.designsystem.component.ErrorView
import com.mochaive.voteit.core.designsystem.component.InterestChip
import com.mochaive.voteit.core.designsystem.component.InterestSelector
import com.mochaive.voteit.core.designsystem.component.LoadingView
import com.mochaive.voteit.core.designsystem.component.LocalShowSnackbar
import com.mochaive.voteit.core.designsystem.component.VoteitButton
import com.mochaive.voteit.core.designsystem.component.VoteitTopBar
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.designsystem.theme.VoteitTheme
import com.mochaive.voteit.core.model.Direction
import com.mochaive.voteit.core.model.MyOpinion
import com.mochaive.voteit.core.model.MyQuestion
import com.mochaive.voteit.core.model.MyVote
import com.mochaive.voteit.core.model.Profile
import kotlin.time.Instant
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    onOpenResult: (String) -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val showSnackbar = LocalShowSnackbar.current
    val errorMessage = stringResource(R.string.common_error)
    val saveFailed = stringResource(R.string.profile_save_failed)
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var editingInterests by rememberSaveable { mutableStateOf(false) }

    ProfileContent(
        state = state,
        onRetry = viewModel::load,
        onSelectTab = viewModel::selectTab,
        onOpenResult = onOpenResult,
        onEditInterests = { editingInterests = true },
        onSignOut = { showLogoutDialog = true },
    )

    if (editingInterests) {
        InterestEditSheet(
            initial = state.profile?.interests.orEmpty(),
            isSaving = state.isSavingInterests,
            onSave = { interests, close ->
                viewModel.saveInterests(interests, onSaved = close, onError = { showSnackbar(saveFailed) })
            },
            onDismiss = { editingInterests = false },
        )
    }

    // PRD 7.3: "로그아웃할까요?" [취소] [로그아웃]
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            text = { Text(stringResource(R.string.profile_sign_out_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.signOut(onLoggedOut, onError = { showSnackbar(errorMessage) })
                    },
                ) { Text(stringResource(R.string.profile_sign_out)) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text(stringResource(R.string.profile_cancel)) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileContent(
    state: ProfileUiState,
    onRetry: () -> Unit,
    onSelectTab: (ProfileTab) -> Unit,
    onOpenResult: (String) -> Unit,
    onEditInterests: () -> Unit,
    onSignOut: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        VoteitTopBar(
            title = stringResource(R.string.profile_title),
            action = {
                TextButton(onClick = onSignOut, enabled = !state.isSigningOut) {
                    Text(stringResource(R.string.profile_sign_out))
                }
            },
        )
        when {
            state.isLoading -> LoadingView()
            state.isError -> ErrorView(onRetry = onRetry)
            else -> {
                ProfileHeader(state.profile, onEditInterests)
                PrimaryTabRow(selectedTabIndex = state.selectedTab.ordinal) {
                    ProfileTab.entries.forEach { tab ->
                        Tab(
                            selected = tab == state.selectedTab,
                            onClick = { onSelectTab(tab) },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            text = { Text(stringResource(tab.labelRes())) },
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    when (state.selectedTab) {
                        ProfileTab.Votes -> ActivityList(
                            items = state.votes,
                            key = { "vote-" + it.questionId },
                            emptyMessage = stringResource(R.string.profile_empty_votes),
                        ) { VoteItem(it, onClick = { onOpenResult(it.questionId) }) }
                        ProfileTab.Opinions -> ActivityList(
                            items = state.opinions,
                            key = { "opinion-" + it.id },
                            emptyMessage = stringResource(R.string.profile_empty_opinions),
                        ) { OpinionItem(it, onClick = { onOpenResult(it.questionId) }) }
                        ProfileTab.Questions -> ActivityList(
                            items = state.questions,
                            key = { "question-" + it.id },
                            emptyMessage = stringResource(R.string.profile_empty_questions),
                        ) { QuestionItem(it, onClick = { onOpenResult(it.id) }) }
                    }
                }
            }
        }
    }
}

private fun ProfileTab.labelRes(): Int = when (this) {
    ProfileTab.Votes -> R.string.profile_votes
    ProfileTab.Opinions -> R.string.profile_opinions
    ProfileTab.Questions -> R.string.profile_questions
}

/** PRD 7.2: 닉네임(큰 글씨), 관심사 칩과 "편집" 버튼. */
@Composable
private fun ProfileHeader(profile: Profile?, onEditInterests: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth()
            .padding(start = Spacing.medium, end = Spacing.medium, top = Spacing.large, bottom = Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        Text(profile?.nickname.orEmpty(), style = MaterialTheme.typography.headlineMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(Spacing.small),
                verticalArrangement = Arrangement.spacedBy(Spacing.small),
            ) {
                profile?.interests.orEmpty().forEach { InterestChip(label = it) }
            }
            TextButton(onClick = onEditInterests) { Text(stringResource(R.string.profile_edit)) }
        }
    }
}

@Composable
private fun <T> ActivityList(
    items: List<T>,
    key: (T) -> Any,
    emptyMessage: String,
    itemContent: @Composable (T) -> Unit,
) {
    if (items.isEmpty()) {
        EmptyView(message = emptyMessage)
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(items, key = key) { item ->
            itemContent(item)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** "투표" 탭: 질문 제목, 내 선택(방향 아이콘 + 텍스트), 날짜. */
@Composable
private fun VoteItem(vote: MyVote, onClick: () -> Unit) {
    ActivityRow(onClick = onClick, date = vote.createdAt) {
        // 질문 제목은 왼쪽, 내 선택은 오른쪽. 길면 한 줄로 줄이고 "…"를 붙입니다. 전체는 Result에서 봅니다.
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small), verticalAlignment = Alignment.CenterVertically) {
            Text(
                vote.questionTitle,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            DirectionChip(direction = vote.direction, label = vote.optionLabel, modifier = Modifier.weight(1f, fill = false))
        }
    }
}

/** "의견" 탭: 의견 본문 두 줄까지, 질문 제목, 익명이면 "익명", 날짜. */
@Composable
private fun OpinionItem(opinion: MyOpinion, onClick: () -> Unit) {
    ActivityRow(onClick = onClick, date = opinion.createdAt) {
        Text(
            opinion.body,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small), verticalAlignment = Alignment.CenterVertically) {
            if (opinion.isAnonymous) InterestChip(label = stringResource(R.string.profile_anonymous))
            Text(
                opinion.questionTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** "내 질문" 탭: 질문 제목, "N명 참여", 날짜. */
@Composable
private fun QuestionItem(question: MyQuestion, onClick: () -> Unit) {
    ActivityRow(onClick = onClick, date = question.createdAt) {
        Text(question.title, style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.profile_participants, question.participantCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ActivityRow(onClick: () -> Unit, date: Instant, content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.medium, vertical = Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
            content()
        }
        Text(
            formatActivityDate(date),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * PRD 7.3: 관심사 편집 바텀시트. 현재 관심사가 선택된 상태로 시작합니다.
 * "저장"에 성공하면 닫히고, 실패하면 열린 채로 남습니다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InterestEditSheet(
    initial: List<String>,
    isSaving: Boolean,
    onSave: (interests: List<String>, close: () -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf(initial) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = remember(sheetState, scope) {
        { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.medium)
                .padding(bottom = Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            InterestSelector(selected = selected, onSelectedChange = { selected = it })
            VoteitButton(
                text = stringResource(R.string.profile_save),
                onClick = { onSave(selected, close) },
                enabled = selected.isNotEmpty(),
                loading = isSaving,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfilePreview() {
    VoteitTheme {
        val now = Instant.parse("2026-11-30T05:00:00Z")
        ProfileContent(
            state = ProfileUiState(
                profile = Profile("me", "데모", listOf("학교생활", "기술")),
                votes = listOf(
                    MyVote("q1", "공강 시간에는 어디에서 쉬는 게 좋을까요?", "카페", Direction.RIGHT, now),
                    MyVote("q4", "친구와 여행할 때 더 중요한 것은 무엇인가요?", "알찬 일정", Direction.LEFT, now),
                ),
                isLoading = false,
            ),
            onRetry = {},
            onSelectTab = {},
            onOpenResult = {},
            onEditInterests = {},
            onSignOut = {},
        )
    }
}
