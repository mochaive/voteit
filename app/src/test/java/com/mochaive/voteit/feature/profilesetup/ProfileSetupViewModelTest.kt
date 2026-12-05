package com.mochaive.voteit.feature.profilesetup

import com.mochaive.voteit.data.auth.FakeAuthRepository
import com.mochaive.voteit.data.profile.FakeProfileRepository
import com.mochaive.voteit.data.profile.ProfileRepository
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileSetupViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private suspend fun signedInProfiles(): Pair<FakeAuthRepository, FakeProfileRepository> {
        val auth = FakeAuthRepository()
        auth.signUp("new@voteit.app", "123456")
        return auth to FakeProfileRepository(auth)
    }

    @Test fun nicknameRule() {
        assertFalse(isValidNickname("a"))
        assertFalse(isValidNickname("  a  "))
        assertTrue(isValidNickname(" ab "))
        assertTrue(isValidNickname("가".repeat(12)))
        assertFalse(isValidNickname("가".repeat(13)))
    }

    @Test fun startDisabledUntilNicknameAndInterest() = runTest {
        val (_, profiles) = signedInProfiles()
        val viewModel = ProfileSetupViewModel(profiles)
        assertFalse(viewModel.uiState.value.canStart)
        viewModel.onNicknameChange("새내기")
        assertFalse(viewModel.uiState.value.canStart)
        viewModel.onInterestsChange(listOf("음식"))
        assertTrue(viewModel.uiState.value.canStart)
        viewModel.onNicknameChange(" ")
        assertFalse(viewModel.uiState.value.canStart)
    }

    @Test fun startSavesTrimmedNicknameAndCompletesProfile() = runTest {
        val (_, profiles) = signedInProfiles()
        val viewModel = ProfileSetupViewModel(profiles)
        viewModel.onNicknameChange("  새내기  ")
        viewModel.onInterestsChange(listOf("음식", "게임"))
        viewModel.start(onError = {})

        assertTrue(viewModel.uiState.value.isSaved)
        val saved = profiles.getMyProfile()!!
        assertEquals("새내기", saved.nickname)
        assertEquals(listOf("음식", "게임"), saved.interests)
        assertTrue(saved.isComplete)
    }

    @Test fun saveFailureKeepsScreen() = runTest {
        val (_, profiles) = signedInProfiles()
        val failing = object : ProfileRepository by profiles {
            override suspend fun saveProfile(nickname: String, interests: List<String>) = throw IOException()
        }
        var errors = 0
        val viewModel = ProfileSetupViewModel(failing)
        viewModel.onNicknameChange("새내기")
        viewModel.onInterestsChange(listOf("음식"))
        viewModel.start(onError = { errors++ })

        assertEquals(1, errors)
        assertFalse(viewModel.uiState.value.isSaved)
        assertFalse(viewModel.uiState.value.isSaving)
        assertEquals("새내기", viewModel.uiState.value.nickname)
    }
}
