package com.mochaive.voteit

import com.mochaive.voteit.data.auth.AuthRepository
import com.mochaive.voteit.data.auth.FakeAuthRepository
import com.mochaive.voteit.data.auth.SupabaseAuthRepository
import com.mochaive.voteit.data.FakeStore
import com.mochaive.voteit.data.buildSupabaseClient
import com.mochaive.voteit.data.feed.FakeFeedRepository
import com.mochaive.voteit.data.feed.FeedRepository
import com.mochaive.voteit.data.feed.SupabaseFeedRepository
import com.mochaive.voteit.data.opinion.FakeOpinionRepository
import com.mochaive.voteit.data.opinion.OpinionRepository
import com.mochaive.voteit.data.opinion.SupabaseOpinionRepository
import com.mochaive.voteit.data.profile.FakeProfileRepository
import com.mochaive.voteit.data.profile.ProfileRepository
import com.mochaive.voteit.data.profile.SupabaseProfileRepository
import com.mochaive.voteit.data.question.FakeQuestionRepository
import com.mochaive.voteit.data.question.QuestionRepository
import com.mochaive.voteit.data.question.SupabaseQuestionRepository
import com.mochaive.voteit.data.result.FakeResultRepository
import com.mochaive.voteit.data.result.ResultRepository
import com.mochaive.voteit.data.result.SupabaseResultRepository

class AppContainer(private val real: Set<String>) {
    init {
        require(setOf("auth", "feed", "result", "question", "opinion", "profile").containsAll(real)) {
            "알 수 없는 Repository 이름: $real"
        }
        require(real.isEmpty() || "auth" in real) {
            "auth 외 실제 Repository에는 auth도 실제여야 함"
        }
    }

    private val supabase by lazy { buildSupabaseClient() }
    private val fakeStore by lazy { FakeStore() }

    val authRepository: AuthRepository by lazy {
        if ("auth" in real) SupabaseAuthRepository(supabase) else FakeAuthRepository()
    }
    val feedRepository: FeedRepository by lazy {
        if ("feed" in real) SupabaseFeedRepository(supabase) else FakeFeedRepository(fakeStore)
    }
    val resultRepository: ResultRepository by lazy {
        if ("result" in real) SupabaseResultRepository(supabase) else FakeResultRepository(fakeStore)
    }
    val questionRepository: QuestionRepository by lazy {
        if ("question" in real) SupabaseQuestionRepository(supabase) else FakeQuestionRepository(fakeStore)
    }
    val opinionRepository: OpinionRepository by lazy {
        if ("opinion" in real) SupabaseOpinionRepository(supabase) else FakeOpinionRepository(fakeStore)
    }
    val profileRepository: ProfileRepository by lazy {
        if ("profile" in real) SupabaseProfileRepository(supabase) else FakeProfileRepository(authRepository, fakeStore)
    }
}
