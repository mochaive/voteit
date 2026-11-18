package com.mochaive.voteit.data.auth

interface AuthRepository {
    /** 저장된 세션을 불러올 때까지 기다린 뒤 로그인한 사용자 ID를 돌려줍니다. 세션이 없으면 null. */
    suspend fun currentUserId(): String?

    /** 실패하면 [AuthException]을 던집니다. */
    suspend fun signIn(email: String, password: String)

    /** 성공하면 바로 세션이 생깁니다 (PRD 3.4). 실패하면 [AuthException]을 던집니다. */
    suspend fun signUp(email: String, password: String)

    suspend fun signOut()
}

/** PRD 3.5의 오류 문구를 고르는 기준. */
enum class AuthFailure { InvalidCredentials, EmailAlreadyUsed, Network, Unknown }

class AuthException(val failure: AuthFailure, cause: Throwable? = null) : Exception(failure.name, cause)
