package com.mochaive.voteit.data.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.exceptions.HttpRequestException
import java.io.IOException
import kotlinx.coroutines.CancellationException

class SupabaseAuthRepository(private val client: SupabaseClient) : AuthRepository {
    override suspend fun currentUserId(): String? {
        // supabase-kt가 기기에 저장한 세션을 불러올 때까지 기다립니다 (PRD 2.7, 10.3).
        client.auth.awaitInitialization()
        return client.auth.currentUserOrNull()?.id
    }

    override suspend fun signIn(email: String, password: String) = mapFailure {
        client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    override suspend fun signUp(email: String, password: String) = mapFailure {
        // 이메일 확인 절차를 끈 프로젝트이므로 가입이 성공하면 바로 세션이 생깁니다 (PRD 3.4).
        client.auth.signUpWith(Email) {
            this.email = email
            this.password = password
        }
    }

    override suspend fun signOut() {
        client.auth.signOut()
    }

    /** supabase-kt 예외를 PRD 3.5 오류 문구 기준인 [AuthFailure]로 바꿉니다. */
    private suspend fun mapFailure(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: AuthRestException) {
            throw AuthException(e.toFailure(), e)
        } catch (e: HttpRequestException) {
            throw AuthException(AuthFailure.Network, e)
        } catch (e: IOException) {
            throw AuthException(AuthFailure.Network, e)
        } catch (e: Exception) {
            throw AuthException(AuthFailure.Unknown, e)
        }
    }

    private fun AuthRestException.toFailure(): AuthFailure = when (errorCode) {
        AuthErrorCode.InvalidCredentials -> AuthFailure.InvalidCredentials
        AuthErrorCode.UserAlreadyExists, AuthErrorCode.EmailExists -> AuthFailure.EmailAlreadyUsed
        else -> AuthFailure.Unknown
    }
}
