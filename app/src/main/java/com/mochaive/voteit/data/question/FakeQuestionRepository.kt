package com.mochaive.voteit.data.question

import com.mochaive.voteit.core.model.NewQuestion
import com.mochaive.voteit.core.model.Option
import com.mochaive.voteit.core.model.Question
import com.mochaive.voteit.core.model.directionsFor
import com.mochaive.voteit.data.FakeData
import com.mochaive.voteit.data.FakeStore
import java.util.UUID
import kotlin.time.Clock

class FakeQuestionRepository(private val store: FakeStore = FakeStore()) : QuestionRepository {
    override suspend fun createQuestion(question: NewQuestion): String {
        val id = UUID.randomUUID().toString()
        val directions = directionsFor(question.options.size)
        store.questions.add(
            Question(
                id = id,
                authorId = FakeData.DEMO_USER_ID,
                title = question.title,
                interests = question.interests,
                createdAt = Clock.System.now(),
                options = question.options.mapIndexed { index, label ->
                    Option("$id-o${index + 1}", id, index + 1, label, directions[index])
                },
            ),
        )
        return id
    }
}
