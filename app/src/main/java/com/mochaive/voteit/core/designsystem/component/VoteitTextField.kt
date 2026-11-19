package com.mochaive.voteit.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.designsystem.theme.VoteitTheme

/**
 * 입력 칸. [errorText]가 있으면 칸 아래에 오류 색으로 표시합니다 (PRD 3.3, 6.3).
 * [supportingText]는 오류가 없을 때 칸 아래에 표시합니다 (예: 글자 수 "N/300").
 */
@Composable
fun VoteitTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    errorText: String? = null,
    supportingText: String? = null,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    val bottomText = errorText ?: supportingText
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        supportingText = bottomText?.let { { Text(it) } },
        isError = errorText != null,
        singleLine = singleLine,
        enabled = enabled,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        trailingIcon = trailingIcon,
    )
}

@Preview(showBackground = true)
@Composable
private fun VoteitTextFieldPreview() {
    VoteitTheme {
        Column(
            Modifier.padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            VoteitTextField(
                value = "me@example.com",
                onValueChange = {},
                label = "이메일",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )
            VoteitTextField(
                value = "123",
                onValueChange = {},
                label = "비밀번호",
                errorText = "6자 이상 입력해 주세요",
                visualTransformation = PasswordVisualTransformation(),
            )
            VoteitTextField(
                value = "",
                onValueChange = {},
                label = "생각을 자유롭게 남겨 주세요",
                supportingText = "0/300",
                singleLine = false,
            )
        }
    }
}
