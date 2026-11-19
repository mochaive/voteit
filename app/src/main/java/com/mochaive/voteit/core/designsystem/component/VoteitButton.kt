package com.mochaive.voteit.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.mochaive.voteit.core.designsystem.theme.Sizes
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.designsystem.theme.VoteitTheme

/**
 * 화면의 주 버튼. [loading]이면 버튼을 비활성화하고 진행 표시를 보여 줍니다 (PRD 2.5).
 */
@Composable
fun VoteitButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled && !loading,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(Sizes.progress),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = Sizes.progressStroke,
            )
        } else {
            Text(text)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun VoteitButtonPreview() {
    VoteitTheme {
        Column(Modifier.padding(Spacing.medium)) {
            VoteitButton(text = "로그인", onClick = {})
            VoteitButton(text = "로그인", onClick = {}, enabled = false)
            VoteitButton(text = "로그인", onClick = {}, loading = true)
        }
    }
}
