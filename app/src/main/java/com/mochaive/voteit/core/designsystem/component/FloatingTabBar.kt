package com.mochaive.voteit.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.mochaive.voteit.core.designsystem.theme.Sizes
import com.mochaive.voteit.core.designsystem.theme.Spacing

/** 하단 탭 하나. */
data class TabItem(@DrawableRes val icon: Int, val label: String, val selected: Boolean, val onClick: () -> Unit)

/**
 * 화면 아래에 떠 있는 알약 모양 하단 탭 (Reddit·Meetup iOS 탭처럼).
 * 화면 너비를 채우지 않고 가운데에 놓으며, 반투명 바탕이라 뒤의 내용이 비쳐 보입니다.
 * 고른 탭은 아이콘과 글자를 진하고 굵게 하고, 아주 옅은 회색 알약으로만 감쌉니다 (첨부한 Reddit 탭처럼 눈에 띄지 않게).
 */
@Composable
fun FloatingTabBar(items: List<TabItem>, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = Spacing.small),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = TabBarAlpha),
            border = BorderStroke(Sizes.border, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = Sizes.tabBarShadow,
        ) {
            // 탭은 바의 안쪽 높이를 다 채우고, 바 가장자리와 탭 사이·탭끼리 모두 Spacing.extraSmall 간격을 둡니다.
            // 그래서 고른 탭의 회색 알약이 위·아래·왼쪽·오른쪽에서 같은 여백을 가집니다.
            // 알약은 탭마다 따로 그리지 않고 하나만 두어, 다른 탭을 누르면 그 자리로 미끄러져 갑니다.
            // 누른 자리의 물결(ripple)은 끕니다. 물결과 미끄러지는 알약이 함께 보이면 잔상처럼 보이기 때문입니다.
            val selectedIndex = items.indexOfFirst { it.selected }
            val indicatorX by animateDpAsState(
                targetValue = (Sizes.tabItemWidth + Spacing.extraSmall) * selectedIndex.coerceAtLeast(0),
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                label = "하단 탭 선택 알약",
            )
            Box(Modifier.height(Sizes.tabBarHeight).padding(Spacing.extraSmall)) {
                if (selectedIndex >= 0) {
                    Box(
                        Modifier.offset(x = indicatorX)
                            .width(Sizes.tabItemWidth)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = SelectedAlpha), CircleShape),
                    )
                }
                Row(
                    modifier = Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
                ) {
                    items.forEach { item -> Tab(item, Modifier.fillMaxHeight()) }
                }
            }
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
        modifier = modifier
            .width(Sizes.tabItemWidth)
            .clip(CircleShape)
            .selectable(
                selected = item.selected,
                interactionSource = null,
                indication = null,
                role = Role.Tab,
                onClick = item.onClick,
            ),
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

/** 하단 탭 바탕의 불투명도. 뒤의 카드가 살짝 비쳐 보이게 합니다. */
private const val TabBarAlpha = 0.85f

/** 고른 탭 뒤 알약의 진하기(`onSurface` 투명도). */
private const val SelectedAlpha = 0.06f
