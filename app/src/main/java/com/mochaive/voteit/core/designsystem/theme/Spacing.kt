package com.mochaive.voteit.core.designsystem.theme

import androidx.compose.ui.unit.dp

object Spacing {
    val extraSmall = 4.dp
    val small = 8.dp
    val medium = 16.dp
    val large = 24.dp
}

/** 아이콘, 진행 표시, 테두리, 주 버튼, 피드 카드 크기. */
object Sizes {
    val icon = 18.dp
    val progress = 20.dp
    val progressStroke = 2.dp
    val button = 52.dp
    val border = 1.dp

    /** 강조·투표 중 카드의 방향 색 테두리. */
    val borderActive = 2.dp

    /** 피드 카드 최대 폭. 높이는 폭에 비율을 곱해 정합니다 (글이 중심인 작은 카드). */
    val cardMaxWidth = 260.dp

    /** 피드 상단 로고 크기. */
    val logoMark = 32.dp

    /** 로그인 화면 로고 크기. */
    val logoMarkLarge = 72.dp

    /** 피드 카드를 끄는 동안 카드 대신 손가락을 따라가는 작은 사각형. 피드 로고([logoMark])보다 조금 큽니다. */
    val dragToken = 40.dp

    /** 떠 있는 하단 탭의 높이, 탭 하나의 폭, 그림자, 아이콘 크기. */
    val tabBarHeight = 64.dp
    val tabItemWidth = 88.dp
    val tabBarShadow = 8.dp
    val tabIcon = 24.dp

    /** 칩 높이(Material 3 칩 32dp). */
    val chip = 32.dp

    /** 카드 뒷면 결과 행의 고정 열 너비와 막대 두께. */
    val cardResultLabelWidth = 80.dp
    val cardResultPercentWidth = 40.dp
    val cardResultBarHeight = 8.dp
}
