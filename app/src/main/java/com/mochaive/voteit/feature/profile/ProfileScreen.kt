package com.mochaive.voteit.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.component.EmptyView
import com.mochaive.voteit.core.designsystem.component.ErrorView
import com.mochaive.voteit.core.designsystem.component.LoadingView
import com.mochaive.voteit.core.designsystem.component.LocalShowSnackbar
import com.mochaive.voteit.core.designsystem.theme.Spacing

@Composable
fun ProfileScreen(
    onOpenResult: (String) -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val showSnackbar = LocalShowSnackbar.current
    val errorMessage = stringResource(R.string.common_error)
    Column(
        modifier = Modifier.fillMaxSize().padding(Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineMedium)
            Button(
                onClick = { viewModel.signOut(onLoggedOut, onError = { showSnackbar(errorMessage) }) },
                enabled = !state.isSigningOut,
            ) {
                if (state.isSigningOut) CircularProgressIndicator()
                else Text(stringResource(R.string.profile_sign_out))
            }
        }
        when {
            state.isLoading -> LoadingView()
            state.isError -> ErrorView(onRetry = viewModel::load)
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                item { Text(stringResource(R.string.profile_votes), style = MaterialTheme.typography.titleLarge) }
                if (state.votes.isEmpty()) {
                    item { EmptyView(message = stringResource(R.string.profile_empty_votes)) }
                }
                items(state.votes, key = { "vote-" + it.questionId }) { vote ->
                    TextButton(onClick = { onOpenResult(vote.questionId) }, modifier = Modifier.fillMaxWidth()) {
                        Text(vote.questionTitle, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                item { Text(stringResource(R.string.profile_opinions), style = MaterialTheme.typography.titleLarge) }
                if (state.opinions.isEmpty()) {
                    item { EmptyView(message = stringResource(R.string.profile_empty_opinions)) }
                }
                items(state.opinions, key = { "opinion-" + it.id }) { opinion ->
                    TextButton(onClick = { onOpenResult(opinion.questionId) }, modifier = Modifier.fillMaxWidth()) {
                        Text(opinion.questionTitle, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
