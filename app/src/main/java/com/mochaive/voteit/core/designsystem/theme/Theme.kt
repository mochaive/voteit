package com.mochaive.voteit.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochaive.voteit.R

// 디자인 참고: Meetup iOS 앱.
// - 보라(primary): 선택·강조·링크
// - 거의 검은색(secondary): 주 버튼
// - 연보라(secondaryContainer): 하단 탭 선택 표시 등 옅은 강조
// - 흰 바탕과 중립 회색(surface*, outline*): 칸 배경과 테두리
// 글자색은 바탕과의 명암비 4.5:1 이상을 지킵니다.
private val LightColors = lightColorScheme(
    primary = Color(0xFF6A55D3),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFECE8FC),
    onPrimaryContainer = Color(0xFF2A1D7A),
    inversePrimary = Color(0xFFB7A9FF),
    secondary = Color(0xFF1F1F23),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFECE8FC),
    onSecondaryContainer = Color(0xFF4B3BB0),
    tertiary = Color(0xFFC8264E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE3E8),
    onTertiaryContainer = Color(0xFF5E0A20),
    error = Color(0xFFC62F3F),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF5C0F18),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1F1F23),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1F1F23),
    surfaceVariant = Color(0xFFF3F3F5),
    onSurfaceVariant = Color(0xFF6B6B73),
    surfaceTint = Color(0xFF6A55D3),
    inverseSurface = Color(0xFF1F1F23),
    inverseOnSurface = Color(0xFFF2F2F4),
    outline = Color(0xFFDADADF),
    outlineVariant = Color(0xFFECECEF),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE2E2E6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFB),
    surfaceContainer = Color(0xFFF6F6F8),
    surfaceContainerHigh = Color(0xFFF1F1F4),
    surfaceContainerHighest = Color(0xFFEBEBEF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB7A9FF),
    onPrimary = Color(0xFF23146B),
    primaryContainer = Color(0xFF3B2C93),
    onPrimaryContainer = Color(0xFFE9E4FF),
    inversePrimary = Color(0xFF6A55D3),
    secondary = Color(0xFFF2F2F4),
    onSecondary = Color(0xFF1F1F23),
    secondaryContainer = Color(0xFF3B2C93),
    onSecondaryContainer = Color(0xFFE9E4FF),
    tertiary = Color(0xFFFF8FA6),
    onTertiary = Color(0xFF5E0A20),
    tertiaryContainer = Color(0xFF8A1A36),
    onTertiaryContainer = Color(0xFFFFE3E8),
    error = Color(0xFFFF8A94),
    onError = Color(0xFF5C0F18),
    errorContainer = Color(0xFF8C1D2B),
    onErrorContainer = Color(0xFFFFE4E6),
    background = Color(0xFF121214),
    onBackground = Color(0xFFF2F2F4),
    surface = Color(0xFF121214),
    onSurface = Color(0xFFF2F2F4),
    surfaceVariant = Color(0xFF26262B),
    onSurfaceVariant = Color(0xFFA9A9B2),
    surfaceTint = Color(0xFFB7A9FF),
    inverseSurface = Color(0xFFF2F2F4),
    inverseOnSurface = Color(0xFF1F1F23),
    outline = Color(0xFF3C3C43),
    outlineVariant = Color(0xFF2C2C31),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF38383E),
    surfaceDim = Color(0xFF121214),
    surfaceContainerLowest = Color(0xFF0C0C0E),
    surfaceContainerLow = Color(0xFF1A1A1D),
    surfaceContainer = Color(0xFF1E1E22),
    surfaceContainerHigh = Color(0xFF28282C),
    surfaceContainerHighest = Color(0xFF333338),
)

// Pretendard (SIL OFL 1.1, 라이선스: assets/licenses/Pretendard-OFL.txt).
// 한글과 라틴 글자를 같은 기하학적 산세리프로 그려 Meetup 글꼴과 느낌을 맞춥니다.
private val Pretendard = FontFamily(
    Font(R.font.pretendard_regular, FontWeight.Normal),
    Font(R.font.pretendard_semibold, FontWeight.SemiBold),
    Font(R.font.pretendard_bold, FontWeight.Bold),
    Font(R.font.pretendard_extrabold, FontWeight.ExtraBold),
)

private fun style(size: Int, lineHeight: Int, weight: FontWeight, letterSpacing: Double = 0.0) = TextStyle(
    fontFamily = Pretendard,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
)

// 제목은 아주 굵고 자간을 좁게, 본문은 보통 굵기, 버튼·칩 라벨은 굵게 합니다.
private val VoteitTypography = Typography(
    displayLarge = style(57, 64, FontWeight.ExtraBold, -1.0),
    displayMedium = style(45, 52, FontWeight.ExtraBold, -0.8),
    displaySmall = style(36, 44, FontWeight.ExtraBold, -0.6),
    headlineLarge = style(32, 40, FontWeight.ExtraBold, -0.5),
    headlineMedium = style(28, 36, FontWeight.ExtraBold, -0.5),
    headlineSmall = style(24, 32, FontWeight.ExtraBold, -0.3),
    titleLarge = style(20, 28, FontWeight.Bold, -0.2),
    titleMedium = style(17, 24, FontWeight.Bold),
    titleSmall = style(15, 20, FontWeight.Bold),
    bodyLarge = style(16, 24, FontWeight.Normal),
    bodyMedium = style(15, 22, FontWeight.Normal),
    bodySmall = style(13, 18, FontWeight.Normal),
    labelLarge = style(15, 20, FontWeight.SemiBold),
    labelMedium = style(13, 16, FontWeight.SemiBold),
    labelSmall = style(11, 16, FontWeight.SemiBold),
)

// 카드·시트·대화상자는 크게 둥글게 합니다. 버튼·칩·한 줄 입력 칸은 컴포넌트에서 알약 모양(CircleShape)을 씁니다.
private val VoteitShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VoteitTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = VoteitTypography,
        shapes = VoteitShapes,
        content = content,
    )
}
