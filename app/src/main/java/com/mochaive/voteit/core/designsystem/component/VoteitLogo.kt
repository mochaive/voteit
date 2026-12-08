package com.mochaive.voteit.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.theme.Sizes

/** voteit 로고: 기울어진 카드 표시만 둡니다. 앱 이름 글자는 두지 않습니다. */
@Composable
fun VoteitLogo(modifier: Modifier = Modifier, size: Dp = Sizes.logoMark) {
    Image(
        painter = painterResource(R.drawable.ic_logo_mark),
        contentDescription = stringResource(R.string.app_name),
        modifier = modifier.size(size),
    )
}
