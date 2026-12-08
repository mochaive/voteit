package com.mochaive.voteit.feature.profilesetup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.component.InterestSelector
import com.mochaive.voteit.core.designsystem.component.LocalShowSnackbar
import com.mochaive.voteit.core.designsystem.component.VoteitButton
import com.mochaive.voteit.core.designsystem.component.VoteitTopBar
import com.mochaive.voteit.core.designsystem.component.VoteitTextField
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.designsystem.theme.VoteitTheme

@Composable
fun ProfileSetupScreen(
    onSaved: () -> Unit,
    viewModel: ProfileSetupViewModel = viewModel(factory = ProfileSetupViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val showSnackbar = LocalShowSnackbar.current
    val saveFailed = stringResource(R.string.profilesetup_save_failed)
    if (state.isSaved) {
        LaunchedEffect(Unit) { onSaved() }
    }
    ProfileSetupContent(
        state = state,
        onNicknameChange = viewModel::onNicknameChange,
        onInterestsChange = viewModel::onInterestsChange,
        onStart = { viewModel.start(onError = { showSnackbar(saveFailed) }) },
    )
}

@Composable
private fun ProfileSetupContent(
    state: ProfileSetupUiState,
    onNicknameChange: (String) -> Unit,
    onInterestsChange: (List<String>) -> Unit,
    onStart: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
    ) {
        VoteitTopBar(title = stringResource(R.string.profilesetup_title))
        VoteitTextField(
            value = state.nickname,
            onValueChange = onNicknameChange,
            label = stringResource(R.string.profilesetup_nickname),
            modifier = Modifier.padding(horizontal = Spacing.medium),
            enabled = !state.isSaving,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        )
        Column(
            modifier = Modifier.padding(horizontal = Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            Text(stringResource(R.string.profilesetup_interests), style = MaterialTheme.typography.titleSmall)
            InterestSelector(
                selected = state.interests,
                max = PROFILE_INTERESTS_MAX,
                onSelectedChange = onInterestsChange,
            )
        }
        VoteitButton(
            text = stringResource(R.string.profilesetup_start),
            onClick = onStart,
            modifier = Modifier.padding(horizontal = Spacing.medium),
            enabled = state.canStart,
            loading = state.isSaving,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileSetupPreview() {
    VoteitTheme {
        ProfileSetupContent(
            state = ProfileSetupUiState(nickname = "새내기", interests = listOf("음식", "게임")),
            onNicknameChange = {},
            onInterestsChange = {},
            onStart = {},
        )
    }
}
