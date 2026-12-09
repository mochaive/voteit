package com.mochaive.voteit.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.component.FloatingTabBar
import com.mochaive.voteit.core.designsystem.component.LocalShowSnackbar
import com.mochaive.voteit.core.designsystem.component.TabItem
import com.mochaive.voteit.core.designsystem.theme.FocusFadeAlpha
import com.mochaive.voteit.feature.feed.FeedScreen
import com.mochaive.voteit.feature.login.LoginScreen
import com.mochaive.voteit.feature.profile.ProfileScreen
import com.mochaive.voteit.feature.profilesetup.ProfileSetupScreen
import com.mochaive.voteit.feature.question.QuestionScreen
import com.mochaive.voteit.feature.result.ResultScreen
import kotlinx.coroutines.launch

@Composable
fun VoteitNavHost(startRoute: NavKey) {
    val backStack = rememberNavBackStack(startRoute)
    val hostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showSnackbar: (String) -> Unit = remember(scope, hostState) {
        { message -> scope.launch { hostState.showSnackbar(message, duration = SnackbarDuration.Short) } }
    }
    val tabs = remember {
        listOf<Triple<NavKey, Int, Int>>(
            Triple(Routes.Feed(), R.drawable.ic_tab_feed, R.string.navigation_feed),
            Triple(Routes.Question, R.drawable.ic_tab_question, R.string.navigation_question),
            Triple(Routes.Profile, R.drawable.ic_tab_profile, R.string.navigation_profile),
        )
    }
    val currentRoute = backStack.lastOrNull()
    val showTabs = currentRoute is Routes.Feed || currentRoute == Routes.Question || currentRoute == Routes.Profile
    val postedMessage = stringResource(R.string.question_posted)
    // Feed 드래그 중 하단 탭도 함께 흐리게 합니다 (PRD 5.4). Feed가 아닌 화면에서는 늘 풉니다.
    var feedDim by remember { mutableStateOf(false) }
    val tabDim by animateFloatAsState(
        if (feedDim && currentRoute is Routes.Feed) FocusFadeAlpha else 0f,
        label = "하단 탭 흐리게",
    )

    fun replaceStack(routes: List<NavKey>) {
        backStack.clear()
        backStack.addAll(routes)
    }
    val onBack: () -> Unit = { stackAfterBack(backStack)?.let(::replaceStack) }

    BackHandler(enabled = stackAfterBack(backStack) != null, onBack = onBack)
    CompositionLocalProvider(LocalShowSnackbar provides showSnackbar) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState) },
            bottomBar = {
                if (showTabs) {
                    // 화면 아래에 떠 있는 알약 모양 하단 탭. Feed의 카드 목록이 탭 뒤로 이어집니다 (PRD 5.2, 10.1).
                    FloatingTabBar(
                        items = tabs.map { (route, icon, label) ->
                            TabItem(
                                icon = icon,
                                label = stringResource(label),
                                selected = currentRoute?.let { it::class == route::class } == true,
                                onClick = {
                                    val next = stackAfterTab(backStack, route)
                                    if (next !== backStack) replaceStack(next)
                                },
                            )
                        },
                        modifier = Modifier.graphicsLayer { alpha = 1f - tabDim },
                    )
                }
            },
        ) { innerPadding ->
            // Feed만 상태 표시줄과 하단 탭 뒤까지 그립니다. 다른 화면은 예전처럼 그 자리를 비웁니다.
            val padded = Modifier.padding(innerPadding)
            NavDisplay(
                backStack = backStack,
                onBack = onBack,
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = entryProvider {
                    entry<Routes.Login> {
                        Box(padded) {
                            LoginScreen(onLoggedIn = { profileComplete ->
                                replaceStack(listOf(if (profileComplete) Routes.Feed() else Routes.ProfileSetup))
                            })
                        }
                    }
                    entry<Routes.ProfileSetup> {
                        Box(padded) {
                            ProfileSetupScreen(onSaved = { replaceStack(listOf(Routes.Feed())) })
                        }
                    }
                    entry<Routes.Feed> { route ->
                        FeedScreen(
                            focusQuestionId = route.focusQuestionId,
                            postedQuestionId = route.postedQuestionId,
                            onOpenResult = { backStack.add(Routes.Result(it)) },
                            onCreateQuestion = { replaceStack(listOf(Routes.Question)) },
                            onDimChange = { feedDim = it },
                            contentPadding = innerPadding,
                        )
                    }
                    entry<Routes.Question> {
                        // 질문 만들기는 내용이 하단 탭 뒤까지 이어집니다. 탭 둘레는 투명하게 비쳐 보입니다 (PRD 6.2).
                        Box(Modifier.padding(top = innerPadding.calculateTopPadding())) {
                            QuestionScreen(
                                onPosted = { id ->
                                    replaceStack(listOf(Routes.Feed(postedQuestionId = id)))
                                    showSnackbar(postedMessage)
                                },
                                contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding()),
                            )
                        }
                    }
                    entry<Routes.Profile> {
                        Box(padded) {
                            ProfileScreen(
                                onOpenResult = { backStack.add(Routes.Result(it)) },
                                onLoggedOut = { replaceStack(listOf(Routes.Login)) },
                            )
                        }
                    }
                    entry<Routes.Result> { route ->
                        Box(padded) {
                            ResultScreen(
                                questionId = route.questionId,
                                onBack = onBack,
                                onGoVote = { replaceStack(listOf(Routes.Feed(it))) },
                            )
                        }
                    }
                },
            )
        }
    }
}
