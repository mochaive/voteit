package com.mochaive.voteit.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.designsystem.theme.VoteitTheme

/**
 * 입력 칸: 테두리 없이 옅은 회색 바탕을 채웁니다. [label]은 칸 위에 따로 두지 않고, 빈 칸 안에 안내 문구로 보여 줍니다.
 * [placeholder]를 주면 [label] 대신 그 문구를 안에 보여 줍니다.
 * [errorText]가 있으면 칸을 오류 색 테두리로 감싸고 칸 아래에 오류 색으로 표시합니다 (PRD 3.3, 6.3).
 * [supportingText]는 오류가 없을 때 칸 아래에 표시합니다 (예: 글자 수 "N/300").
 */
@Composable
fun VoteitTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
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
        // 안내 문구는 입력하면 사라지므로, 화면 읽기 프로그램이 읽을 칸 이름은 따로 남깁니다.
        modifier = modifier.fillMaxWidth().semantics { contentDescription = label },
        placeholder = { Text(placeholder ?: label) },
        supportingText = bottomText?.let { { Text(it) } },
        isError = errorText != null,
        singleLine = singleLine,
        enabled = enabled,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        trailingIcon = trailingIcon,
        shape = MaterialTheme.shapes.medium,
        colors = voteitTextFieldColors(),
    )
}

/** 모든 입력 칸이 함께 쓰는 색: 옅은 회색 바탕, 평소에는 테두리 없음, 오류일 때만 오류 색 테두리. */
@Composable
fun voteitTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    errorContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    focusedBorderColor = Color.Transparent,
    unfocusedBorderColor = Color.Transparent,
    disabledBorderColor = Color.Transparent,
    unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Preview(showBackground = true)
@Composable
private fun VoteitTextFieldPreview() {
    VoteitTheme {
        Column(
            Modifier.padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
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
                label = "의견",
                placeholder = "생각을 자유롭게 남겨 주세요",
                supportingText = "0/300",
                singleLine = false,
            )
        }
    }
}
