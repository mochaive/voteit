package com.mochaive.voteit.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.mochaive.voteit.R
import com.mochaive.voteit.core.designsystem.component.LocalShowSnackbar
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
                    NavigationBar {
                        tabs.forEach { (route, icon, label) ->
                            NavigationBarItem(
                                selected = currentRoute?.let { it::class == route::class } == true,
                                onClick = {
                                    val next = stackAfterTab(backStack, route)
                                    if (next !== backStack) replaceStack(next)
                                },
                                icon = {
                                    Icon(painter = painterResource(icon), contentDescription = null)
                                },
                                label = { Text(stringResource(label)) },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            NavDisplay(
                backStack = backStack,
                modifier = Modifier.padding(innerPadding),
                onBack = onBack,
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = entryProvider {
                    entry<Routes.Login> {
                        LoginScreen(onLoggedIn = { profileComplete ->
                            replaceStack(listOf(if (profileComplete) Routes.Feed() else Routes.ProfileSetup))
                        })
                    }
                    entry<Routes.ProfileSetup> {
                        ProfileSetupScreen(onSaved = { replaceStack(listOf(Routes.Feed())) })
                    }
                    entry<Routes.Feed> { route ->
                        FeedScreen(
                            focusQuestionId = route.focusQuestionId,
                            onOpenResult = { backStack.add(Routes.Result(it)) },
                            onCreateQuestion = { replaceStack(listOf(Routes.Question)) },
                        )
                    }
                    entry<Routes.Question> {
                        QuestionScreen(onPosted = {
                            replaceStack(listOf(Routes.Feed()))
                            showSnackbar(postedMessage)
                        })
                    }
                    entry<Routes.Profile> {
                        ProfileScreen(
                            onOpenResult = { backStack.add(Routes.Result(it)) },
                            onLoggedOut = { replaceStack(listOf(Routes.Login)) },
                        )
                    }
                    entry<Routes.Result> { route ->
                        ResultScreen(
                            questionId = route.questionId,
                            onBack = onBack,
                            onGoVote = { replaceStack(listOf(Routes.Feed(it))) },
                        )
                    }
                },
            )
        }
    }
}
