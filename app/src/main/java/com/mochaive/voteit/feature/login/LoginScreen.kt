package com.mochaive.voteit.feature.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.component.VoteitButton
import com.mochaive.voteit.core.designsystem.component.VoteitTextField
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.designsystem.theme.VoteitTheme
import com.mochaive.voteit.data.auth.AuthFailure

@Composable
fun LoginScreen(
    onLoggedIn: (profileComplete: Boolean) -> Unit,
    viewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    state.loggedInProfileComplete?.let { profileComplete ->
        LaunchedEffect(profileComplete) { onLoggedIn(profileComplete) }
    }
    LoginContent(
        state = state,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSubmit = viewModel::submit,
        onToggleMode = viewModel::toggleMode,
    )
}

@Composable
private fun LoginContent(
    state: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onToggleMode: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.medium, vertical = Spacing.large),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterVertically),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.large),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            Text(
                stringResource(R.string.login_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                stringResource(R.string.login_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        VoteitTextField(
            value = state.email,
            onValueChange = onEmailChange,
            label = stringResource(R.string.login_email),
            enabled = !state.isSubmitting,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
        VoteitTextField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.login_password),
            enabled = !state.isSubmitting,
            errorText = if (state.showPasswordTooShort) stringResource(R.string.login_password_too_short) else null,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        )
        state.failure?.let { failure ->
            Text(
                stringResource(failure.messageRes()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        VoteitButton(
            text = stringResource(if (state.isSignUpMode) R.string.login_sign_up else R.string.login_sign_in),
            onClick = onSubmit,
            enabled = state.isEmailValid && state.isPasswordValid,
            loading = state.isSubmitting,
        )
        TextButton(
            onClick = onToggleMode,
            enabled = !state.isSubmitting,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Text(
                stringResource(
                    if (state.isSignUpMode) R.string.login_switch_to_sign_in else R.string.login_switch_to_sign_up,
                ),
            )
        }
    }
}

private fun AuthFailure.messageRes(): Int = when (this) {
    AuthFailure.InvalidCredentials -> R.string.login_error_invalid_credentials
    AuthFailure.EmailAlreadyUsed -> R.string.login_error_email_used
    AuthFailure.Network -> R.string.login_error_network
    AuthFailure.Unknown -> R.string.login_error_unknown
}

@Preview(showBackground = true)
@Composable
private fun LoginSignInPreview() {
    VoteitTheme {
        LoginContent(
            state = LoginUiState(email = "me@example.com", password = "wrong-pw", failure = AuthFailure.InvalidCredentials),
            onEmailChange = {},
            onPasswordChange = {},
            onSubmit = {},
            onToggleMode = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginSignUpPreview() {
    VoteitTheme {
        LoginContent(
            state = LoginUiState(email = "new@example.com", password = "123", isSignUpMode = true),
            onEmailChange = {},
            onPasswordChange = {},
            onSubmit = {},
            onToggleMode = {},
        )
    }
}
