package com.mochaive.voteit.feature.question

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.component.DirectionChip
import com.mochaive.voteit.core.designsystem.component.InterestSelector
import com.mochaive.voteit.core.designsystem.component.LocalShowSnackbar
import com.mochaive.voteit.core.designsystem.component.VoteitButton
import com.mochaive.voteit.core.designsystem.component.VoteitTonalButton
import com.mochaive.voteit.core.designsystem.component.VoteitTopBar
import com.mochaive.voteit.core.designsystem.component.VoteitTextField
import com.mochaive.voteit.core.designsystem.component.voteitTextFieldColors
import com.mochaive.voteit.core.designsystem.theme.DirectionColors
import com.mochaive.voteit.core.designsystem.theme.DirectionIcons
import com.mochaive.voteit.core.designsystem.theme.Sizes
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.designsystem.theme.VoteitTheme
import com.mochaive.voteit.core.model.Direction
import com.mochaive.voteit.core.model.directionsFor

@Composable
fun QuestionScreen(
    onPosted: (questionId: String) -> Unit,
    /** 하단 탭의 자리. 내용은 하단 탭 뒤까지 이어지고, 스크롤 맨 아래에 이만큼 여백을 둡니다. */
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: QuestionViewModel = viewModel(factory = QuestionViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val showSnackbar = LocalShowSnackbar.current
    val postFailed = stringResource(R.string.question_post_failed)
    state.postedQuestionId?.let { id ->
        LaunchedEffect(id) { onPosted(id) }
    }
    QuestionContent(
        state = state,
        onTitleChange = viewModel::onTitleChange,
        onTitleBlur = viewModel::onTitleBlur,
        onOptionChange = viewModel::onOptionChange,
        onOptionBlur = viewModel::onOptionBlur,
        onAddOption = viewModel::addOption,
        onRemoveOption = viewModel::removeOption,
        onInterestsChange = viewModel::onInterestsChange,
        onPost = { viewModel.post(onError = { showSnackbar(postFailed) }) },
        contentPadding = contentPadding,
    )
}

@Composable
private fun QuestionContent(
    state: QuestionUiState,
    onTitleChange: (String) -> Unit,
    onTitleBlur: () -> Unit,
    onOptionChange: (Int, String) -> Unit,
    onOptionBlur: (Int) -> Unit,
    onAddOption: () -> Unit,
    onRemoveOption: (Int) -> Unit,
    onInterestsChange: (List<String>) -> Unit,
    onPost: () -> Unit,
    contentPadding: PaddingValues,
) {
    val directions = directionsFor(state.options.size)
    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        VoteitTopBar(
            title = stringResource(R.string.question_title),
            modifier = Modifier.padding(bottom = Spacing.medium),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.medium)
                // 맨 아래까지 스크롤하면 마지막 요소가 하단 탭 위에 오도록 탭 높이만큼 여백을 둡니다.
                .padding(bottom = contentPadding.calculateBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(Spacing.large),
        ) {
            VoteitTextField(
                value = state.title,
                onValueChange = onTitleChange,
                label = stringResource(R.string.question_input_title),
                modifier = Modifier.onBlur(onTitleBlur),
                enabled = !state.isPosting,
                singleLine = false,
                errorText = if (state.showTitleError) stringResource(R.string.question_title_too_short) else null,
            )
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                Text(stringResource(R.string.question_options), style = MaterialTheme.typography.titleSmall)
                val emptyOptionIndices = state.visibleEmptyOptionIndices
                val duplicateOptionIndices = state.duplicateOptionIndices
                state.options.forEachIndexed { index, text ->
                    OptionField(
                        direction = directions[index],
                        text = text,
                        onTextChange = { onOptionChange(index, it) },
                        onBlur = { onOptionBlur(index) },
                        isErrorAfterBlur = index in emptyOptionIndices,
                        isDuplicate = index in duplicateOptionIndices,
                        onRemove = if (state.canRemoveOption) ({ onRemoveOption(index) }) else null,
                        enabled = !state.isPosting,
                    )
                }
                if (state.canAddOption) {
                    VoteitTonalButton(
                        text = stringResource(R.string.question_add_option),
                        onClick = onAddOption,
                        enabled = !state.isPosting,
                    )
                }
            }
            DirectionPreview(title = state.title.trim(), options = state.options.map { it.trim() })
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                Text(stringResource(R.string.question_interests), style = MaterialTheme.typography.titleSmall)
                InterestSelector(
                    selected = state.interests,
                    max = QUESTION_INTERESTS_MAX,
                    onSelectedChange = onInterestsChange,
                )
            }
            // 모든 항목을 입력해야 게시할 수 있으므로, 버튼을 화면 아래에 고정하지 않고 입력 항목 맨 아래에 둡니다 (PRD 6.2).
            VoteitButton(
                text = stringResource(R.string.question_post),
                onClick = onPost,
                modifier = Modifier.padding(bottom = Spacing.medium),
                enabled = state.canPost,
                loading = state.isPosting,
            )
        }
    }
}

@Composable
private fun Modifier.onBlur(onBlur: () -> Unit): Modifier {
    var wasFocused by remember { mutableStateOf(false) }
    return onFocusChanged { state ->
        val lostFocus = wasFocused && !state.isFocused
        wasFocused = state.isFocused
        if (lostFocus) onBlur()
    }
}

/** 선택지 입력 칸: 앞에 방향 아이콘과 색, 선택지가 3개 이상이면 오른쪽에 삭제 버튼 (PRD 6.2). */
@Composable
private fun OptionField(
    direction: Direction,
    text: String,
    onTextChange: (String) -> Unit,
    onBlur: () -> Unit,
    isErrorAfterBlur: Boolean,
    isDuplicate: Boolean,
    onRemove: (() -> Unit)?,
    enabled: Boolean,
) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        DirectionBadge(direction, modifier = Modifier.padding(top = Spacing.medium))
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            modifier = Modifier.weight(1f).onBlur(onBlur),
            singleLine = true,
            enabled = enabled,
            // PRD 6.3: 빈 칸은 칸을 떠난 뒤 테두리만 빨간색, 겹치는 칸은 즉시 안내.
            isError = isErrorAfterBlur || isDuplicate,
            supportingText = if (isDuplicate) {
                { Text(stringResource(R.string.question_option_duplicate)) }
            } else {
                null
            },
            shape = MaterialTheme.shapes.medium,
            colors = voteitTextFieldColors(),
        )
        if (onRemove != null) {
            IconButton(onClick = onRemove, enabled = enabled, modifier = Modifier.padding(top = Spacing.extraSmall)) {
                Icon(
                    painter = painterResource(R.drawable.ic_chip_remove),
                    contentDescription = stringResource(R.string.question_remove_option),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** 방향 색 원 안의 화살표 아이콘. */
@Composable
private fun DirectionBadge(direction: Direction, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(DirectionColors.of(direction), CircleShape)
            .padding(Spacing.extraSmall),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(DirectionIcons.of(direction)),
            contentDescription = null,
            tint = DirectionColors.onDirection,
            modifier = Modifier.size(Sizes.icon),
        )
    }
}

/** PRD 6.2 방향 미리보기: 작은 카드 주변에 현재 선택지를 방향대로 배치합니다. 입력할 때마다 바로 바뀝니다. */
@Composable
private fun DirectionPreview(title: String, options: List<String>) {
    val directions = directionsFor(options.size)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(PREVIEW_ASPECT_RATIO)
            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.large)
            .padding(Spacing.small),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(PREVIEW_CARD_WIDTH_FRACTION)
                .aspectRatio(PREVIEW_CARD_ASPECT_RATIO)
                .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
                .border(Sizes.border, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                .padding(Spacing.small),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        options.forEachIndexed { index, label ->
            val direction = directions[index]
            DirectionChip(
                direction = direction,
                label = label,
                modifier = Modifier.align(direction.previewAlignment()),
            )
        }
    }
}

private fun Direction.previewAlignment(): Alignment = when (this) {
    Direction.LEFT -> Alignment.CenterStart
    Direction.RIGHT -> Alignment.CenterEnd
    Direction.UP -> Alignment.TopCenter
    Direction.DOWN -> Alignment.BottomCenter
}

private const val PREVIEW_ASPECT_RATIO = 1.4f
private const val PREVIEW_CARD_WIDTH_FRACTION = 0.4f
private const val PREVIEW_CARD_ASPECT_RATIO = 1.3f

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun QuestionPreview() {
    VoteitTheme {
        QuestionContent(
            state = QuestionUiState(
                title = "시험이 끝난 날 가장 먹고 싶은 메뉴는?",
                options = listOf("치킨", "피자", "치킨"),
                interests = listOf("음식"),
            ),
            onTitleChange = {},
            onTitleBlur = {},
            onOptionChange = { _, _ -> },
            onOptionBlur = {},
            onAddOption = {},
            onRemoveOption = {},
            onInterestsChange = {},
            onPost = {},
            contentPadding = PaddingValues(),
        )
    }
}
