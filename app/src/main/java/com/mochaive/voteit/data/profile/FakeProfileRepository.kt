package com.mochaive.voteit.data.profile

import com.mochaive.voteit.core.model.Gender
import com.mochaive.voteit.core.model.INTERESTS
import com.mochaive.voteit.core.model.MyOpinion
import com.mochaive.voteit.core.model.MyQuestion
import com.mochaive.voteit.core.model.MyVote
import com.mochaive.voteit.core.model.Profile
import com.mochaive.voteit.data.FakeData
import com.mochaive.voteit.data.auth.AuthRepository
import kotlin.time.Instant

class FakeProfileRepository(private val auth: AuthRepository) : ProfileRepository {
    private val profiles = mutableMapOf(
        FakeData.DEMO_USER_ID to Profile(
            id = FakeData.DEMO_USER_ID,
            nickname = "데모",
            interests = listOf(INTERESTS[0], INTERESTS[7]),
            birthYear = 2003,
            gender = Gender.UNDISCLOSED,
            country = "KR",
        ),
    )

    override suspend fun getMyProfile(): Profile? {
        val id = auth.currentUserId() ?: return null
        return profiles[id] ?: Profile(id)
    }

    override suspend fun saveProfile(
        nickname: String,
        interests: List<String>,
        birthYear: Int,
        gender: Gender,
        country: String,
    ) {
        val profile = checkNotNull(getMyProfile())
        profiles[profile.id] = profile.copy(
            nickname = nickname,
            interests = interests.toList(),
            birthYear = birthYear,
            gender = gender,
            country = country,
        )
    }

    override suspend fun updateInterests(interests: List<String>) {
        val profile = checkNotNull(getMyProfile())
        profiles[profile.id] = profile.copy(interests = interests.toList())
    }

    override suspend fun listMyVotes(): List<MyVote> = FakeData.questions
        .filter { it.id == "q1" || it.id == "q4" || it.id == "q7" }
        .map { question ->
            val option = question.options.first()
            MyVote(question.id, question.title, option.label, option.direction, question.createdAt)
        }
        .sortedByDescending { it.createdAt }

    override suspend fun listMyOpinions(): List<MyOpinion> = FakeData.questions
        .filter { it.id == FakeData.LOCKED_QUESTION_ID || it.id == "q5" }
        .map { question ->
            val locked = question.id == FakeData.LOCKED_QUESTION_ID
            MyOpinion(
                id = if (locked) "opinion-3" else "opinion-4",
                questionId = question.id,
                questionTitle = question.title,
                body = if (locked) "서로 가능한 시간을 먼저 맞추고 싶어요." else "종이에 직접 쓰면 더 오래 기억에 남아요.",
                isAnonymous = locked,
                createdAt = Instant.parse(if (locked) "2026-11-15T10:00:00Z" else "2026-11-16T10:00:00Z"),
            )
        }
        .sortedByDescending { it.createdAt }

    override suspend fun listMyQuestions(): List<MyQuestion> = FakeData.questions
        .filter { it.authorId == FakeData.DEMO_USER_ID }
        .map { MyQuestion(it.id, it.title, participantCount = 150, createdAt = it.createdAt) }
        .sortedByDescending { it.createdAt }
}
