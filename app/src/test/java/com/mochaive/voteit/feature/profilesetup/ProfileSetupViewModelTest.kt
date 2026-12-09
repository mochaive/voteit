package com.mochaive.voteit.feature.profilesetup

import com.mochaive.voteit.core.model.Gender
import com.mochaive.voteit.data.FakeData
import com.mochaive.voteit.data.auth.FakeAuthRepository
import com.mochaive.voteit.data.profile.FakeProfileRepository
import com.mochaive.voteit.data.profile.ProfileRepository
import java.io.IOException
import java.time.Year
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
class ProfileSetupViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private suspend fun signedInProfiles(): FakeProfileRepository {
        val auth = FakeAuthRepository()
        auth.signUp("new@voteit.app", "123456")
        return FakeProfileRepository(auth)
    }

    @Test fun nicknameRule() {
        assertFalse(isValidNickname("a"))
        assertFalse(isValidNickname("  a  "))
        assertTrue(isValidNickname(" ab "))
        assertTrue(isValidNickname("가".repeat(12)))
        assertFalse(isValidNickname("가".repeat(13)))
    }

    @Test fun startRequiresValidNicknameInterestsBirthYearAndGender() = runTest {
        val profiles = signedInProfiles()
        val viewModel = ProfileSetupViewModel(profiles)
        assertFalse(viewModel.uiState.value.canStart)
        viewModel.onNicknameChange("새내기")
        assertFalse(viewModel.uiState.value.canStart)
        viewModel.onInterestsChange(listOf("음식"))
        assertFalse(viewModel.uiState.value.canStart)
        viewModel.onBirthYearChange("2000")
        assertFalse(viewModel.uiState.value.canStart)
        viewModel.onGenderChange(Gender.UNDISCLOSED)
        assertTrue(viewModel.uiState.value.canStart)
        viewModel.onBirthYearChange("1899")
        assertFalse(viewModel.uiState.value.canStart)
        viewModel.onBirthYearChange("2000")
        viewModel.onInterestsChange(emptyList())
        assertFalse(viewModel.uiState.value.canStart)
        viewModel.onInterestsChange(listOf("음식"))
        viewModel.onNicknameChange(" ")
        assertFalse(viewModel.uiState.value.canStart)
    }

    @Test fun birthYearRequiresFourDigitsAndIncludesBothBounds() = runTest {
        val viewModel = ProfileSetupViewModel(signedInProfiles())
        val currentYear = Year.now().value
        for (year in listOf("", "190", "1899", (currentYear + 1).toString())) {
            viewModel.onBirthYearChange(year)
            assertNull("Invalid birth year: $year", viewModel.uiState.value.validBirthYear)
        }
        for (year in listOf(1900, currentYear)) {
            viewModel.onBirthYearChange(year.toString())
            assertEquals(year, viewModel.uiState.value.validBirthYear)
        }
    }

    @Test fun prefillPreservesExistingValuesOnAnIncompleteProfile() = runTest {
        val profiles = signedInProfiles()
        val legacyProfile = profiles.getMyProfile()!!.copy(
            nickname = "기존 회원",
            interests = listOf("게임"),
            birthYear = 1995,
            country = "JP",
        )
        assertFalse(legacyProfile.isComplete)
        val repository = object : ProfileRepository by profiles {
            override suspend fun getMyProfile() = legacyProfile
        }

        val state = ProfileSetupViewModel(repository).uiState.value
        assertEquals("기존 회원", state.nickname)
        assertEquals(listOf("게임"), state.interests)
        assertEquals("1995", state.birthYear)
        assertEquals("JP", state.country)
        assertFalse(state.canStart)
    }

    @Test fun demoAccountDoesNotRequireProfileSetup() = runTest {
        val auth = FakeAuthRepository()
        auth.signIn(FakeData.DEMO_EMAIL, FakeData.DEMO_PASSWORD)

        assertTrue(FakeProfileRepository(auth).getMyProfile()!!.isComplete)
    }

    @Test fun startSavesDemographicsAndCompletesProfileWithDefaultCountry() = runTest {
        val profiles = signedInProfiles()
        val viewModel = ProfileSetupViewModel(profiles)
        viewModel.onNicknameChange("  새내기  ")
        viewModel.onInterestsChange(listOf("음식", "게임"))
        viewModel.onBirthYearChange("1999")
        viewModel.onGenderChange(Gender.FEMALE)
        viewModel.start(onError = {})

        assertTrue(viewModel.uiState.value.isSaved)
        val saved = profiles.getMyProfile()!!
        assertEquals("새내기", saved.nickname)
        assertEquals(listOf("음식", "게임"), saved.interests)
        assertEquals(1999, saved.birthYear)
        assertEquals(Gender.FEMALE, saved.gender)
        assertEquals("KR", saved.country)
        assertTrue(saved.isComplete)
    }

    @Test fun saveFailureKeepsScreen() = runTest {
        val profiles = signedInProfiles()
        val failing = object : ProfileRepository by profiles {
            override suspend fun saveProfile(
                nickname: String,
                interests: List<String>,
                birthYear: Int,
                gender: Gender,
                country: String,
            ) = throw IOException()
        }
        var errors = 0
        val viewModel = ProfileSetupViewModel(failing)
        viewModel.onNicknameChange("새내기")
        viewModel.onInterestsChange(listOf("음식"))
        viewModel.onBirthYearChange("2000")
        viewModel.onGenderChange(Gender.MALE)
        viewModel.start(onError = { errors++ })

        assertEquals(1, errors)
        assertFalse(viewModel.uiState.value.isSaved)
        assertFalse(viewModel.uiState.value.isSaving)
        assertEquals("새내기", viewModel.uiState.value.nickname)
    }
}
