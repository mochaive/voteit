package com.mochaive.voteit.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import com.mochaive.voteit.core.designsystem.theme.DirectionColors
import com.mochaive.voteit.core.designsystem.theme.DirectionIcons
import com.mochaive.voteit.core.designsystem.theme.Sizes
import com.mochaive.voteit.core.designsystem.theme.Spacing
import com.mochaive.voteit.core.designsystem.theme.VoteitTheme
import com.mochaive.voteit.core.model.Direction

/**
 * 관심사 칩. [onClick]이 없으면 누를 수 없는 태그로 표시합니다 (카드 앞면, 프로필).
 */
@Composable
fun InterestChip(
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    if (onClick != null) {
        FilterChip(
            selected = selected,
            onClick = onClick,
            label = { Text(label) },
            modifier = modifier,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Text(
                label,
                modifier = Modifier.padding(horizontal = Spacing.small, vertical = Spacing.extraSmall),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

/**
 * 선택지 칩: 방향 색, 화살표 아이콘, 선택지 텍스트를 함께 보여 줍니다 (PRD 2.1).
 * 카드 라벨·결과처럼 누를 수 없는 곳은 [onClick] 없이 쓰고, 의견 선택지 연결처럼 고르는 곳은 [selected]와 [onClick]을 넘깁니다.
 */
@Composable
fun DirectionChip(
    direction: Direction,
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val color = DirectionColors.of(direction)
    val icon = @Composable {
        Icon(
            painter = painterResource(DirectionIcons.of(direction)),
            contentDescription = null,
            modifier = Modifier.size(Sizes.icon),
        )
    }
    if (onClick != null) {
        FilterChip(
            selected = selected,
            onClick = onClick,
            label = { Text(label) },
            modifier = modifier,
            leadingIcon = icon,
            colors = FilterChipDefaults.filterChipColors(
                iconColor = color,
                selectedContainerColor = color,
                selectedLabelColor = DirectionColors.onDirection,
                selectedLeadingIconColor = DirectionColors.onDirection,
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selected,
                borderColor = color,
            ),
        )
    } else {
        DirectionTag(color = color, label = label, modifier = modifier, icon = icon)
    }
}

@Composable
private fun DirectionTag(color: Color, label: String, modifier: Modifier, icon: @Composable () -> Unit) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = color,
        contentColor = DirectionColors.onDirection,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.small, vertical = Spacing.extraSmall),
            horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun InterestChipPreview() {
    VoteitTheme {
        Row(Modifier.padding(Spacing.medium), horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
            InterestChip(label = "음식", selected = true, onClick = {})
            InterestChip(label = "게임", onClick = {})
            InterestChip(label = "여행")
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DirectionChipPreview() {
    VoteitTheme {
        Column(Modifier.padding(Spacing.medium), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                Direction.entries.forEach { DirectionChip(direction = it, label = it.name) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                Direction.entries.forEach {
                    DirectionChip(direction = it, label = it.name, selected = it == Direction.UP, onClick = {})
                }
            }
        }
    }
}
