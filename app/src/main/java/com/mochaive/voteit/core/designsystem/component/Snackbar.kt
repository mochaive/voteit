package com.mochaive.voteit.core.designsystem.component

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 앱 전체 Scaffold의 스낵바를 띄웁니다 (PRD 2.6).
 * `VoteitNavHost`가 앱 범위 코루틴으로 띄우므로, 탭을 바꿔도 스낵바가 사라지지 않습니다.
 */
val LocalShowSnackbar = staticCompositionLocalOf<(String) -> Unit> { {} }
