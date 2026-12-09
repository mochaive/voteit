package com.mochaive.voteit.data.profile

import com.mochaive.voteit.core.model.Gender
import com.mochaive.voteit.core.model.INTERESTS
import com.mochaive.voteit.core.model.MyOpinion
import com.mochaive.voteit.core.model.MyQuestion
import com.mochaive.voteit.core.model.MyVote
import com.mochaive.voteit.core.model.Profile
import com.mochaive.voteit.data.FakeData
import com.mochaive.voteit.data.FakeStore
import com.mochaive.voteit.data.auth.AuthRepository

class FakeProfileRepository(
    private val auth: AuthRepository,
    private val store: FakeStore = FakeStore(),
) : ProfileRepository {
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

    override suspend fun listMyVotes(): List<MyVote> = store.questions
        .mapNotNull { question ->
            val optionId = store.votes[question.id] ?: return@mapNotNull null
            val option = question.options.first { it.id == optionId }
            MyVote(question.id, question.title, option.label, option.direction, question.createdAt)
        }
        .sortedByDescending { it.createdAt }

    override suspend fun listMyOpinions(): List<MyOpinion> = FakeData.demoOpinions
        .map { opinion ->
            val question = store.questions.first { it.id == opinion.questionId }
            MyOpinion(opinion.id, question.id, question.title, opinion.body, opinion.isAnonymous, opinion.createdAt)
        }
        .sortedByDescending { it.createdAt }

    override suspend fun listMyQuestions(): List<MyQuestion> = store.questions
        .filter { it.authorId == FakeData.DEMO_USER_ID }
        .map { question ->
            val participants = FakeData.tallies(question, store.votes[question.id]).sumOf { it.count }
            MyQuestion(question.id, question.title, participants, question.createdAt)
        }
        .sortedByDescending { it.createdAt }
}
