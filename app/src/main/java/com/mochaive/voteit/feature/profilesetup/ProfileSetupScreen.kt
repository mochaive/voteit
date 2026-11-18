package com.mochaive.voteit.feature.profilesetup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.theme.Spacing

@Composable
fun ProfileSetupScreen(
    onSaved: () -> Unit,
    viewModel: ProfileSetupViewModel = viewModel(factory = ProfileSetupViewModel.Factory),
) {
    viewModel.uiState.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier.fillMaxSize().padding(Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        Text(stringResource(R.string.profilesetup_title), style = MaterialTheme.typography.headlineMedium)
        Button(onClick = onSaved) { Text(stringResource(R.string.profilesetup_start)) }
    }
}
