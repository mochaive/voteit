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
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochaive.voteit.R

// 종이처럼 따뜻한 흰 바탕에 먹색 글자를 쓰고, 강조는 로고의 산호색을 어둡게 한 색 하나만 씁니다.
// - 산호(primary): 선택·강조·링크
// - 먹색(secondary): 주 버튼
// - 따뜻한 회색(secondaryContainer, surface*, outline*): 옅은 강조, 칸 배경과 테두리
// 글자색은 바탕과의 명암비 4.5:1 이상을 지킵니다.
private val LightColors = lightColorScheme(
    primary = Color(0xFFB5402F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF7E1DC),
    onPrimaryContainer = Color(0xFF5A1A10),
    inversePrimary = Color(0xFFF0907F),
    secondary = Color(0xFF1C1B19),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEDE9E1),
    onSecondaryContainer = Color(0xFF1C1B19),
    tertiary = Color(0xFF2E5A43),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDDEBE2),
    onTertiaryContainer = Color(0xFF0F2A1C),
    error = Color(0xFFC62F3F),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF5C0F18),
    background = Color(0xFFFAF9F6),
    onBackground = Color(0xFF1C1B19),
    surface = Color(0xFFFAF9F6),
    onSurface = Color(0xFF1C1B19),
    surfaceVariant = Color(0xFFEDE9E1),
    onSurfaceVariant = Color(0xFF6A665E),
    surfaceTint = Color(0xFFB5402F),
    inverseSurface = Color(0xFF1C1B19),
    inverseOnSurface = Color(0xFFF3F1EC),
    outline = Color(0xFFD6D1C7),
    outlineVariant = Color(0xFFE7E3DA),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFAF9F6),
    surfaceDim = Color(0xFFE2DED5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F4EF),
    surfaceContainer = Color(0xFFF2EFE9),
    surfaceContainerHigh = Color(0xFFEDEAE3),
    surfaceContainerHighest = Color(0xFFE8E4DC),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF0907F),
    onPrimary = Color(0xFF3A120B),
    primaryContainer = Color(0xFF7A2A1E),
    onPrimaryContainer = Color(0xFFF7E1DC),
    inversePrimary = Color(0xFFB5402F),
    secondary = Color(0xFFF1EEE8),
    onSecondary = Color(0xFF1C1B19),
    secondaryContainer = Color(0xFF34312C),
    onSecondaryContainer = Color(0xFFF1EEE8),
    tertiary = Color(0xFF9CC9AE),
    onTertiary = Color(0xFF0F2A1C),
    tertiaryContainer = Color(0xFF244A36),
    onTertiaryContainer = Color(0xFFDDEBE2),
    error = Color(0xFFFF8A94),
    onError = Color(0xFF5C0F18),
    errorContainer = Color(0xFF8C1D2B),
    onErrorContainer = Color(0xFFFFE4E6),
    background = Color(0xFF151412),
    onBackground = Color(0xFFF1EEE8),
    surface = Color(0xFF151412),
    onSurface = Color(0xFFF1EEE8),
    surfaceVariant = Color(0xFF2A2824),
    onSurfaceVariant = Color(0xFFA8A398),
    surfaceTint = Color(0xFFF0907F),
    inverseSurface = Color(0xFFF1EEE8),
    inverseOnSurface = Color(0xFF1C1B19),
    outline = Color(0xFF45423C),
    outlineVariant = Color(0xFF302E29),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF3A3732),
    surfaceDim = Color(0xFF151412),
    surfaceContainerLowest = Color(0xFF0F0E0C),
    surfaceContainerLow = Color(0xFF1C1B18),
    surfaceContainer = Color(0xFF211F1C),
    surfaceContainerHigh = Color(0xFF2A2824),
    surfaceContainerHighest = Color(0xFF34312C),
)

// Pretendard (SIL OFL 1.1, 라이선스: assets/licenses/Pretendard-OFL.txt).
// 화면의 글자는 모두 Pretendard로 씁니다. 피드 카드의 질문 제목만 [CardTitleFamily]를 씁니다.
private val Pretendard = FontFamily(
    Font(R.font.pretendard_regular, FontWeight.Normal),
    Font(R.font.pretendard_semibold, FontWeight.SemiBold),
    Font(R.font.pretendard_bold, FontWeight.Bold),
    Font(R.font.pretendard_extrabold, FontWeight.ExtraBold),
)

/**
 * 피드 카드 질문 제목 글꼴: 함렛 (SIL OFL 1.1, 라이선스: assets/licenses/Hahmlet-OFL.txt).
 * 질문을 신문 제목처럼 읽히게 하는 세리프입니다. 굵기를 바꿀 수 있는 글꼴 파일 하나에서 굵기별로 꺼내 씁니다.
 */
@OptIn(ExperimentalTextApi::class)
val CardTitleFamily = FontFamily(
    Font(R.font.hahmlet, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.hahmlet, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

// 한국어가 낱말 중간에서 줄바꿈되지 않게 어절(Phrase) 단위로 줄을 바꿉니다.
// 어절 단위 줄바꿈은 글자의 언어가 한국어일 때만 적용되므로, 기기 언어와 상관없이 글자 언어를 한국어로 둡니다.
// 제목은 줄 길이를 고르게 맞추는 Heading, 본문·라벨은 Paragraph 전략에 어절 단위를 더해 씁니다.
// Android 13 미만에서는 시스템이 이 설정을 무시하고 기본 줄바꿈을 씁니다.
private val KoreanText = LocaleList("ko-KR")

private val BodyLineBreak = LineBreak(
    strategy = LineBreak.Strategy.HighQuality,
    strictness = LineBreak.Strictness.Strict,
    wordBreak = LineBreak.WordBreak.Phrase,
)

private fun style(
    size: Int,
    lineHeight: Int,
    weight: FontWeight,
    letterSpacing: Double = 0.0,
    lineBreak: LineBreak = BodyLineBreak,
) = TextStyle(
    fontFamily = Pretendard,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
    lineBreak = lineBreak,
    localeList = KoreanText,
)

// 제목은 아주 굵고 자간을 좁게, 본문은 보통 굵기, 버튼·칩 라벨은 굵게 합니다.
private val VoteitTypography = Typography(
    displayLarge = style(57, 64, FontWeight.ExtraBold, -1.0, LineBreak.Heading),
    displayMedium = style(45, 52, FontWeight.ExtraBold, -0.8, LineBreak.Heading),
    displaySmall = style(36, 44, FontWeight.ExtraBold, -0.6, LineBreak.Heading),
    headlineLarge = style(32, 40, FontWeight.ExtraBold, -0.5, LineBreak.Heading),
    headlineMedium = style(28, 36, FontWeight.ExtraBold, -0.5, LineBreak.Heading),
    headlineSmall = style(24, 32, FontWeight.ExtraBold, -0.3, LineBreak.Heading),
    titleLarge = style(20, 28, FontWeight.Bold, -0.2, LineBreak.Heading),
    titleMedium = style(17, 24, FontWeight.Bold, lineBreak = LineBreak.Heading),
    titleSmall = style(15, 20, FontWeight.Bold, lineBreak = LineBreak.Heading),
    bodyLarge = style(16, 24, FontWeight.Normal),
    bodyMedium = style(15, 22, FontWeight.Normal),
    bodySmall = style(13, 18, FontWeight.Normal),
    labelLarge = style(15, 20, FontWeight.SemiBold),
    labelMedium = style(13, 16, FontWeight.SemiBold),
    labelSmall = style(11, 16, FontWeight.SemiBold),
)

// 모서리는 작게 둥글립니다. 알약 모양은 쓰지 않습니다.
// 칩·작은 표시는 small, 버튼·입력 칸은 medium, 시트는 large, 피드 카드는 extraLarge를 씁니다.
private val VoteitShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

/** 피드 드래그 중 투표와 상관없는 요소(로고, 앞뒤 카드, 하단 탭)를 흐리게 하는 정도. 1에서 이 값을 뺀 만큼만 보입니다 (PRD 5.4). */
const val FocusFadeAlpha = 0.6f

@Composable
fun VoteitTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = VoteitTypography,
        shapes = VoteitShapes,
        content = content,
    )
}
