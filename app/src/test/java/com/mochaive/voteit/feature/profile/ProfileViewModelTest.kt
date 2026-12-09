package com.mochaive.voteit.feature.profile

import com.mochaive.voteit.core.model.Direction
import com.mochaive.voteit.data.FakeData
import com.mochaive.voteit.data.FakeStore
import com.mochaive.voteit.data.auth.FakeAuthRepository
import com.mochaive.voteit.data.feed.FakeFeedRepository
import com.mochaive.voteit.data.profile.FakeProfileRepository
import com.mochaive.voteit.data.profile.ProfileRepository
import java.io.IOException
import java.time.ZoneId
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private suspend fun signedIn(store: FakeStore = FakeStore()): Pair<FakeAuthRepository, FakeProfileRepository> {
        val auth = FakeAuthRepository()
        auth.signIn(FakeData.DEMO_EMAIL, FakeData.DEMO_PASSWORD)
        return auth to FakeProfileRepository(auth, store)
    }

    @Test fun loadsProfileAndThreeTabs() = runTest {
        val store = FakeStore()
        val (auth, profiles) = signedIn(store)
        FakeFeedRepository(store).vote("q2", "q2-o3")
        val state = ProfileViewModel(profiles, auth).uiState.value
        assertFalse(state.isLoading)
        assertEquals("데모", state.profile?.nickname)
        assertEquals(ProfileTab.Votes, state.selectedTab)
        val vote = state.votes.single { it.questionId == "q2" }
        assertEquals(Direction.UP, vote.direction)
        assertEquals("소통 방법", vote.optionLabel)
        assertEquals(2, state.opinions.size)
        assertTrue(state.questions.any { it.id == "q12" })
        assertEquals(state.questions.sortedByDescending { it.createdAt }, state.questions)
        // PRD 7.2: 최신순
        assertEquals(state.votes.sortedByDescending { it.createdAt }, state.votes)
    }

    @Test fun loadFailureShowsError() = runTest {
        val (auth, profiles) = signedIn()
        val failing = object : ProfileRepository by profiles {
            override suspend fun listMyQuestions() = throw IOException()
        }
        val state = ProfileViewModel(failing, auth).uiState.value
        assertTrue(state.isError)
        assertFalse(state.isLoading)
    }

    @Test fun selectTab() = runTest {
        val (auth, profiles) = signedIn()
        val viewModel = ProfileViewModel(profiles, auth)
        viewModel.selectTab(ProfileTab.Questions)
        assertEquals(ProfileTab.Questions, viewModel.uiState.value.selectedTab)
    }

    @Test fun saveInterestsUpdatesProfile() = runTest {
        val (auth, profiles) = signedIn()
        val viewModel = ProfileViewModel(profiles, auth)
        var saved = false
        viewModel.saveInterests(listOf("게임", "여행"), onSaved = { saved = true }, onError = {})

        assertTrue(saved)
        assertEquals(listOf("게임", "여행"), viewModel.uiState.value.profile?.interests)
        assertEquals(listOf("게임", "여행"), profiles.getMyProfile()?.interests)
    }

    @Test fun saveInterestsFailureKeepsSheet() = runTest {
        val (auth, profiles) = signedIn()
        val failing = object : ProfileRepository by profiles {
            override suspend fun updateInterests(interests: List<String>) = throw IOException()
        }
        val viewModel = ProfileViewModel(failing, auth)
        var saved = false
        var errors = 0
        viewModel.saveInterests(listOf("게임"), onSaved = { saved = true }, onError = { errors++ })

        assertFalse(saved)
        assertEquals(1, errors)
        assertFalse(viewModel.uiState.value.isSavingInterests)
        assertEquals(listOf("학교생활", "기술"), viewModel.uiState.value.profile?.interests)
    }

    @Test fun signOutClearsSession() = runTest {
        val (auth, profiles) = signedIn()
        val viewModel = ProfileViewModel(profiles, auth)
        var loggedOut = false
        viewModel.signOut(onLoggedOut = { loggedOut = true }, onError = {})

        assertTrue(loggedOut)
        assertNull(auth.currentUserId())
    }

    @Test fun dateFormat() {
        val zone = ZoneId.of("Asia/Seoul")
        val now = Instant.parse("2026-11-30T05:00:00Z")
        assertEquals("13:30", formatActivityDate(Instant.parse("2026-11-30T04:30:00Z"), now, zone))
        assertEquals("11월 29일", formatActivityDate(Instant.parse("2026-11-29T10:00:00Z"), now, zone))
    }
}
