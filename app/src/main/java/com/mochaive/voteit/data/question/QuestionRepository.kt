package com.mochaive.voteit.data.question

import com.mochaive.voteit.core.model.NewQuestion

interface QuestionRepository {
    /** `create_question`: 질문과 선택지를 한 트랜잭션으로 저장합니다 (PRD 6.4). */
    suspend fun createQuestion(question: NewQuestion)
}
