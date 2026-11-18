package com.mochaive.voteit.data.question

import com.mochaive.voteit.core.model.NewQuestion

class FakeQuestionRepository : QuestionRepository {
    private val questions = mutableListOf<NewQuestion>()

    override suspend fun createQuestion(question: NewQuestion) {
        questions.add(question)
    }
}
