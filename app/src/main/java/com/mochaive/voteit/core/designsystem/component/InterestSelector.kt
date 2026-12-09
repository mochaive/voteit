package com.mochaive.voteit.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.designsystem.theme.VoteitTheme
import com.mochaive.voteit.core.model.INTERESTS

/**
 * PRD 2.4: [interest] 칩을 눌렀을 때의 새 선택 목록.
 * 이미 [max]개를 골랐는데 새 칩을 누르면 `null`을 돌려줍니다. 이때 선택은 바뀌지 않습니다.
 */
fun toggleInterest(selected: List<String>, interest: String, max: Int): List<String>? = when {
    interest in selected -> selected - interest
    selected.size >= max -> null
    else -> selected + interest
}

/**
 * PRD 2.4: 관심사 선택. 칩을 누르면 선택과 해제가 바뀝니다.
 * 최대 개수를 넘겨 고르면 선택하지 않고 "최대 N개까지 고를 수 있어요" 스낵바를 띄웁니다. [max]를 주지 않으면 개수 제한이 없습니다.
 */
@Composable
fun InterestSelector(
    selected: List<String>,
    max: Int = INTERESTS.size,
    onSelectedChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val showSnackbar = LocalShowSnackbar.current
    val maxMessage = stringResource(R.string.designsystem_interest_max, max)
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        INTERESTS.forEach { interest ->
            InterestChip(
                label = interest,
                selected = interest in selected,
                onClick = {
                    val next = toggleInterest(selected, interest, max)
                    if (next == null) showSnackbar(maxMessage) else onSelectedChange(next)
                },
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun InterestSelectorPreview() {
    VoteitTheme {
        var selected by remember { mutableStateOf(listOf("음식", "게임", "여행")) }
        InterestSelector(
            selected = selected,
            max = 3,
            onSelectedChange = { selected = it },
            modifier = Modifier.padding(Spacing.medium),
        )
    }
}
