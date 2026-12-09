package com.mochaive.voteit.integration

import com.mochaive.voteit.core.model.NewQuestion
import com.mochaive.voteit.data.auth.SupabaseAuthRepository
import com.mochaive.voteit.data.feed.SupabaseFeedRepository
import com.mochaive.voteit.data.opinion.SupabaseOpinionRepository
import com.mochaive.voteit.data.profile.SupabaseProfileRepository
import com.mochaive.voteit.data.question.SupabaseQuestionRepository
import com.mochaive.voteit.data.result.SupabaseResultRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import java.util.UUID

const val PASSWORD = "voteit-it-password"

fun randomEmail(): String = "it-${UUID.randomUUID()}@voteit.test"

fun uniqueTitle(): String = "IT 질문 ${UUID.randomUUID().toString().take(8)}"

/**
 * 로컬 Supabase에 붙는 클라이언트. 세션은 메모리에만 둡니다.
 * JVM에는 Android 생명주기가 없으므로 생명주기 콜백을 끕니다. 켜 두면 Auth 초기화가 끝나지 않습니다.
 */
@OptIn(SupabaseInternal::class)
fun newClient(): SupabaseClient = createSupabaseClient(
    requiredProperty("voteit.supabase.url", "SUPABASE_TEST_URL"),
    requiredProperty("voteit.supabase.anonKey", "SUPABASE_TEST_ANON_KEY"),
) {
    install(Auth) {
        sessionManager = MemorySessionManager()
        codeVerifierCache = MemoryCodeVerifierCache()
        alwaysAutoRefresh = false
        autoLoadFromStorage = false
        autoSaveToStorage = false
        enableLifecycleCallbacks = false
    }
    install(Postgrest)
}

private fun requiredProperty(name: String, env: String): String =
    System.getProperty(name)?.takeIf { it.isNotBlank() }
        ?: error("환경 변수 $env 가 없습니다. 예: $env=... ./gradlew testDebugUnitTest -Pvoteit.integration")

/** 계정 하나와 그 계정의 세션으로 동작하는 실제 Repository들. */
class TestAccount(val client: SupabaseClient = newClient()) {
    val auth = SupabaseAuthRepository(client)
    val feed = SupabaseFeedRepository(client)
    val result = SupabaseResultRepository(client)
    val question = SupabaseQuestionRepository(client)
    val opinion = SupabaseOpinionRepository(client)
    val profile = SupabaseProfileRepository(client)

    suspend fun id(): String = checkNotNull(auth.currentUserId())

    /** 질문을 만들고 [listMyQuestions][SupabaseProfileRepository.listMyQuestions]에서 찾은 id를 돌려줍니다. */
    suspend fun createQuestion(
        title: String = uniqueTitle(),
        options: List<String> = listOf("하나", "둘", "셋"),
        interests: List<String> = listOf("음식"),
    ): String {
        question.createQuestion(NewQuestion(title, interests, options))
        return profile.listMyQuestions().single { it.title == title }.id
    }

    companion object {
        suspend fun signUp(email: String = randomEmail()): TestAccount =
            TestAccount().also { it.auth.signUp(email, PASSWORD) }
    }
}
