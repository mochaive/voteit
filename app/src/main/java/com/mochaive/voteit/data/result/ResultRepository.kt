package com.mochaive.voteit.data.result

import com.mochaive.voteit.core.model.ResultAccess
import com.mochaive.voteit.core.model.VoterStats

interface ResultRepository {
    /** `get_result` (PRD 11.3). 질문을 찾을 수 없으면 null (PRD 9.4). */
    suspend fun getResult(questionId: String): ResultAccess?

    suspend fun getVoterStats(questionId: String): VoterStats?
}
