package com.mochaive.voteit.data.auth

import io.github.jan.supabase.SupabaseClient

class SupabaseAuthRepository(private val client: SupabaseClient) : AuthRepository {
    override suspend fun currentUserId(): String? {
        throw NotImplementedError("#5에서 구현합니다")
    }

    override suspend fun signIn(email: String, password: String) {
        throw NotImplementedError("#5에서 구현합니다")
    }

    override suspend fun signUp(email: String, password: String) {
        throw NotImplementedError("#5에서 구현합니다")
    }

    override suspend fun signOut() {
        throw NotImplementedError("#5에서 구현합니다")
    }
}
