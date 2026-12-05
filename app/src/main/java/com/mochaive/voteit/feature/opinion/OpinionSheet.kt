package com.mochaive.voteit.feature.opinion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import com.mochaive.voteit.core.designsystem.component.LocalShowSnackbar
import com.mochaive.voteit.core.designsystem.component.VoteitButton
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.designsystem.theme.VoteitTheme
import com.mochaive.voteit.core.model.Option
import com.mochaive.voteit.core.model.Question
import com.mochaive.voteit.data.FakeData
import kotlinx.coroutines.launch

/**
 * PRD 8장: 의견 바텀시트. Feed 카드 길게 누르기(5.9)와 Result의 "의견 쓰기"(9.2)에서 엽니다.
 *
 * @param myOptionId 내가 투표한 선택지. 있으면 그 칩을 미리 고릅니다 (PRD 8.1).
 * @param onPosted 의견을 남긴 뒤 부릅니다. Result는 여기서 결과(의견 수)를 다시 불러옵니다 (PRD 8.2).
 *   같은 질문의 [OpinionList]는 [OpinionEvents]로 스스로 다시 불러옵니다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpinionSheet(
    question: Question,
    onDismiss: () -> Unit,
    myOptionId: String? = null,
    onPosted: () -> Unit = {},
) {
    val viewModel: OpinionSheetViewModel = viewModel(
        key = "opinion-sheet-" + question.id,
        factory = OpinionSheetViewModel.factory(question.id),
    )
    // 시트를 열 때마다 처음 상태에서 시작합니다. 화면 회전 때는 입력을 유지합니다.
    rememberSaveable(question.id) {
        viewModel.open(myOptionId)
        true
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val showSnackbar = LocalShowSnackbar.current
    val postedMessage = stringResource(R.string.opinion_posted)
    val failedMessage = stringResource(R.string.opinion_post_failed)

    val scope = rememberCoroutineScope()
    var showDiscardDialog by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    val hasInput by rememberUpdatedState(state.hasInput)
    // PRD 8.2: 입력이 있으면 아래로 밀기·바깥 누르기·뒤로 가기로 바로 닫지 않고 확인 대화상자를 띄웁니다.
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { value ->
            if (value == SheetValue.Hidden && hasInput && !closing) {
                showDiscardDialog = true
                false
            } else {
                true
            }
        },
    )

    fun close() {
        closing = true
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (hasInput && !closing) showDiscardDialog = true else onDismiss()
        },
        sheetState = sheetState,
    ) {
        OpinionSheetContent(
            question = question,
            state = state,
            onBodyChange = viewModel::onBodyChange,
            onOptionClick = viewModel::onOptionClick,
            onAnonymousChange = viewModel::onAnonymousChange,
            onSubmit = {
                viewModel.submit(
                    onSuccess = {
                        showSnackbar(postedMessage)
                        onPosted()
                        close()
                    },
                    onError = { showSnackbar(failedMessage) },
                )
            },
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            text = { Text(stringResource(R.string.opinion_discard_title)) },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    close()
                }) { Text(stringResource(R.string.opinion_discard)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    if (!sheetState.isVisible) scope.launch { sheetState.show() }
                }) { Text(stringResource(R.string.opinion_keep_writing)) }
            },
        )
    }
}

@Composable
private fun OpinionSheetContent(
    question: Question,
    state: OpinionSheetUiState,
    onBodyChange: (String) -> Unit,
    onOptionClick: (String) -> Unit,
    onAnonymousChange: (Boolean) -> Unit,
    onSubmit: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = Spacing.medium)
            .padding(bottom = Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        Text(
            text = question.title,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        OutlinedTextField(
            value = state.body,
            onValueChange = onBodyChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isPosting,
            placeholder = { Text(stringResource(R.string.opinion_placeholder)) },
            supportingText = { Text(stringResource(R.string.opinion_length, state.body.length, OPINION_MAX_LENGTH)) },
            minLines = BODY_MIN_LINES,
            shape = MaterialTheme.shapes.large,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
            question.options.sortedBy { it.position }.forEach { option: Option ->
                DirectionChip(
                    direction = option.direction,
                    label = option.label,
                    selected = option.id == state.selectedOptionId,
                    onClick = { onOptionClick(option.id) },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.opinion_anonymous_toggle), style = MaterialTheme.typography.bodyLarge)
            Switch(checked = state.isAnonymous, onCheckedChange = onAnonymousChange, enabled = !state.isPosting)
        }
        VoteitButton(
            text = stringResource(R.string.opinion_submit),
            onClick = onSubmit,
            enabled = state.canSubmit,
            loading = state.isPosting,
        )
    }
}

private const val BODY_MIN_LINES = 4

@Preview(showBackground = true)
@Composable
private fun OpinionSheetPreview() {
    VoteitTheme {
        val question = FakeData.questions[2]
        OpinionSheetContent(
            question = question,
            state = OpinionSheetUiState(body = "떡볶이는 못 참죠", selectedOptionId = question.options[2].id),
            onBodyChange = {},
            onOptionClick = {},
            onAnonymousChange = {},
            onSubmit = {},
        )
    }
}
