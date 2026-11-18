package com.mochaive.voteit.data.opinion

import com.mochaive.voteit.core.model.NewOpinion
import com.mochaive.voteit.core.model.Opinion

interface OpinionRepository {
    /** `list_opinions`: 최신순, 최대 100개 (PRD 9.2). 익명 의견에는 작성자 정보가 없습니다. */
    suspend fun listOpinions(questionId: String): List<Opinion>

    suspend fun addOpinion(opinion: NewOpinion)
}
