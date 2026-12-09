package com.mochaive.voteit.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.mochaive.voteit.core.designsystem.theme.Sizes
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.designsystem.theme.VoteitTheme

/**
 * 모든 화면의 상단 바: 주 버튼 높이, 굵은 큰 제목, 오른쪽 글자 버튼 하나.
 * [navigationIcon]이 있으면 제목 앞에 둡니다 (Result의 뒤로 버튼).
 */
@Composable
fun VoteitTopBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(Sizes.button)
            .padding(start = if (navigationIcon == null) Spacing.medium else Spacing.extraSmall, end = Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        navigationIcon?.invoke()
        Text(
            title,
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        action?.invoke()
    }
}

@Preview(showBackground = true)
@Composable
private fun VoteitTopBarPreview() {
    VoteitTheme {
        VoteitTopBar(title = "voteit", action = { TextButton(onClick = {}) { Text("건너뛰기") } })
    }
}
