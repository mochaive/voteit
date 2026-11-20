package com.mochaive.voteit.feature.login

import com.mochaive.voteit.data.FakeData
import com.mochaive.voteit.data.auth.AuthException
import com.mochaive.voteit.data.auth.AuthFailure
import com.mochaive.voteit.data.auth.FakeAuthRepository
import com.mochaive.voteit.data.profile.FakeProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val auth = FakeAuthRepository()
    private val viewModel = LoginViewModel(auth, FakeProfileRepository(auth))
    private val state get() = viewModel.uiState.value

    private fun fill(email: String, password: String) {
        viewModel.onEmailChange(email)
        viewModel.onPasswordChange(password)
    }

    @Test fun startsInSignInMode() {
        assertFalse(state.isSignUpMode)
        assertFalse(state.canSubmit)
    }

    @Test fun emailValidation() {
        assertTrue(isValidEmail("me@example.com"))
        assertFalse(isValidEmail("me@example"))
        assertFalse(isValidEmail("me example.com"))
        assertFalse(isValidEmail(""))
    }

    @Test fun submitDisabledUntilBothValid() {
        fill("me@example.com", "12345")
        assertFalse(state.canSubmit)
        fill("me@example", "123456")
        assertFalse(state.canSubmit)
        fill("me@example.com", "123456")
        assertTrue(state.canSubmit)
    }

    @Test fun passwordHintOnlyInSignUpMode() {
        fill("me@example.com", "123")
        assertFalse(state.showPasswordTooShort)
        viewModel.toggleMode()
        assertTrue(state.showPasswordTooShort)
        viewModel.onPasswordChange("123456")
        assertFalse(state.showPasswordTooShort)
    }

    @Test fun toggleKeepsInputAndClearsError() {
        fill(FakeData.DEMO_EMAIL, "wrong-password")
        viewModel.submit()
        assertEquals(AuthFailure.InvalidCredentials, state.failure)

        viewModel.toggleMode()
        assertTrue(state.isSignUpMode)
        assertEquals(FakeData.DEMO_EMAIL, state.email)
        assertEquals("wrong-password", state.password)
        assertNull(state.failure)
    }

    @Test fun signInWithCompleteProfileGoesToFeed() {
        fill(FakeData.DEMO_EMAIL, FakeData.DEMO_PASSWORD)
        viewModel.submit()
        assertEquals(true, state.loggedInProfileComplete)
        assertFalse(state.isSubmitting)
    }

    @Test fun signInWithIncompleteProfileGoesToProfileSetup() {
        fill("new@example.com", "123456")
        viewModel.toggleMode()
        viewModel.submit()
        val freshViewModel = LoginViewModel(auth, FakeProfileRepository(auth))
        freshViewModel.onEmailChange("new@example.com")
        freshViewModel.onPasswordChange("123456")
        freshViewModel.submit()
        assertEquals(false, freshViewModel.uiState.value.loggedInProfileComplete)
    }

    @Test fun signUpGoesToProfileSetup() {
        fill("new@example.com", "123456")
        viewModel.toggleMode()
        viewModel.submit()
        assertEquals(false, state.loggedInProfileComplete)
    }

    @Test fun wrongPasswordShowsInvalidCredentials() {
        fill(FakeData.DEMO_EMAIL, "wrong-password")
        viewModel.submit()
        assertEquals(AuthFailure.InvalidCredentials, state.failure)
        assertNull(state.loggedInProfileComplete)
    }

    @Test fun signUpWithUsedEmailShowsEmailAlreadyUsed() {
        fill(FakeData.DEMO_EMAIL, "123456")
        viewModel.toggleMode()
        viewModel.submit()
        assertEquals(AuthFailure.EmailAlreadyUsed, state.failure)
    }

    @Test fun networkFailureIsShown() {
        val failingAuth = object : com.mochaive.voteit.data.auth.AuthRepository by auth {
            override suspend fun signIn(email: String, password: String) =
                throw AuthException(AuthFailure.Network)
        }
        val vm = LoginViewModel(failingAuth, FakeProfileRepository(failingAuth))
        vm.onEmailChange(FakeData.DEMO_EMAIL)
        vm.onPasswordChange(FakeData.DEMO_PASSWORD)
        vm.submit()
        assertEquals(AuthFailure.Network, vm.uiState.value.failure)
        assertFalse(vm.uiState.value.isSubmitting)
    }

    @Test fun unexpectedExceptionIsUnknown() {
        val failingAuth = object : com.mochaive.voteit.data.auth.AuthRepository by auth {
            override suspend fun signIn(email: String, password: String) = throw IllegalStateException()
        }
        val vm = LoginViewModel(failingAuth, FakeProfileRepository(failingAuth))
        vm.onEmailChange(FakeData.DEMO_EMAIL)
        vm.onPasswordChange(FakeData.DEMO_PASSWORD)
        vm.submit()
        assertEquals(AuthFailure.Unknown, vm.uiState.value.failure)
    }
}
