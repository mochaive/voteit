package com.mochaive.voteit.data.auth

import com.mochaive.voteit.data.FakeData
import java.util.UUID

class FakeAuthRepository : AuthRepository {
    private data class Account(val id: String, val password: String)

    private val accounts = mutableMapOf(
        FakeData.DEMO_EMAIL to Account(FakeData.DEMO_USER_ID, FakeData.DEMO_PASSWORD),
    )
    private var userId: String? = null

    override suspend fun currentUserId(): String? = userId

    override suspend fun signIn(email: String, password: String) {
        val account = accounts[email]
        if (account == null || account.password != password) {
            throw AuthException(AuthFailure.InvalidCredentials)
        }
        userId = account.id
    }

    override suspend fun signUp(email: String, password: String) {
        if (email in accounts) throw AuthException(AuthFailure.EmailAlreadyUsed)
        val id = UUID.randomUUID().toString()
        accounts[email] = Account(id, password)
        userId = id
    }

    override suspend fun signOut() {
        userId = null
    }
}
