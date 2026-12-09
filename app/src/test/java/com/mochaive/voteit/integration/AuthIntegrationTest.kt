package com.mochaive.voteit.integration

import com.mochaive.voteit.data.auth.AuthException
import com.mochaive.voteit.data.auth.AuthFailure
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class AuthIntegrationTest {
    @Test fun signUpCreatesSession() = runBlocking {
        val account = TestAccount.signUp()
        assertNotNull(account.auth.currentUserId())
    }

    @Test fun signInWithCorrectPasswordReturnsSameUser() = runBlocking {
        val email = randomEmail()
        val signedUp = TestAccount.signUp(email)
        val other = TestAccount()
        other.auth.signIn(email, PASSWORD)
        assertEquals(signedUp.id(), other.auth.currentUserId())
    }

    @Test fun signInWithWrongPasswordIsInvalidCredentials() = runBlocking {
        val email = randomEmail()
        TestAccount.signUp(email)
        val other = TestAccount()
        assertFailure(AuthFailure.InvalidCredentials) { other.auth.signIn(email, "wrong-password") }
        assertNull(other.auth.currentUserId())
    }

    @Test fun signUpWithUsedEmailIsEmailAlreadyUsed() = runBlocking {
        val email = randomEmail()
        TestAccount.signUp(email)
        assertFailure(AuthFailure.EmailAlreadyUsed) { TestAccount().auth.signUp(email, PASSWORD) }
    }

    @Test fun signOutClearsSession() = runBlocking {
        val account = TestAccount.signUp()
        account.auth.signOut()
        assertNull(account.auth.currentUserId())
    }

    private suspend fun assertFailure(expected: AuthFailure, block: suspend () -> Unit) {
        try {
            block()
            fail("AuthException($expected)이 나와야 합니다")
        } catch (e: AuthException) {
            assertEquals(expected, e.failure)
        }
    }
}
