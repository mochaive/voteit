package com.mochaive.voteit.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.mochaive.voteit.core.designsystem.theme.Sizes

/** 하단 탭 하나. */
data class TabItem(@DrawableRes val icon: Int, val label: String, val selected: Boolean, val onClick: () -> Unit)

/**
 * 화면 아래를 가로로 채우는 하단 탭 (PRD 10.1). 바탕은 화면 바탕과 같고, 위쪽에 가는 선 하나로 내용과 나눕니다.
 * 고른 탭은 아이콘과 글자를 먹색으로 굵게, 나머지는 회색으로 둡니다. 선택 표시용 바탕은 두지 않습니다.
 */
@Composable
fun VoteitTabBar(items: List<TabItem>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).navigationBarsPadding()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth().height(Sizes.tabBarHeight).selectableGroup()) {
            items.forEach { item -> Tab(item, Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

@Composable
private fun Tab(item: TabItem, modifier: Modifier = Modifier) {
    val color by animateColorAsState(
        if (item.selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "하단 탭 색",
    )
    Column(
        modifier = modifier.selectable(selected = item.selected, role = Role.Tab, onClick = item.onClick),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(item.icon),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(Sizes.tabIcon),
        )
        Text(
            item.label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = if (item.selected) FontWeight.Bold else null,
        )
    }
}
