package com.mochaive.voteit.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.designsystem.theme.VoteitTheme

@Composable
fun LoadingView(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun EmptyView(
    message: String,
    modifier: Modifier = Modifier,
    subMessage: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        subMessage?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            VoteitOutlinedButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun ErrorView(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    EmptyView(
        message = stringResource(R.string.common_error),
        modifier = modifier,
        actionLabel = stringResource(R.string.common_retry),
        onAction = onRetry,
    )
}

@Preview(showBackground = true)
@Composable
private fun LoadingViewPreview() {
    VoteitTheme { LoadingView() }
}

@Preview(showBackground = true)
@Composable
private fun EmptyViewPreview() {
    VoteitTheme {
        EmptyView(
            message = "모든 질문에 답했어요",
            subMessage = "직접 질문을 만들어 보세요",
            actionLabel = "질문 만들기",
            onAction = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ErrorViewPreview() {
    VoteitTheme { ErrorView(onRetry = {}) }
}
