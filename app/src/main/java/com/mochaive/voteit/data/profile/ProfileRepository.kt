package com.mochaive.voteit.data.profile

import com.mochaive.voteit.core.model.Gender
import com.mochaive.voteit.core.model.MyOpinion
import com.mochaive.voteit.core.model.MyQuestion
import com.mochaive.voteit.core.model.MyVote
import com.mochaive.voteit.core.model.Profile

interface ProfileRepository {
    /** 로그인한 사용자의 프로필. 로그인하지 않았으면 null. */
    suspend fun getMyProfile(): Profile?

    /** ProfileSetup "시작하기" (PRD 4.3). */
    suspend fun saveProfile(nickname: String, interests: List<String>, birthYear: Int, gender: Gender, country: String)

    /** Profile 관심사 "편집" 저장 (PRD 7.3). */
    suspend fun updateInterests(interests: List<String>)

    /** 아래 세 목록은 최신순입니다 (PRD 7.2). */
    suspend fun listMyVotes(): List<MyVote>

    suspend fun listMyOpinions(): List<MyOpinion>

    suspend fun listMyQuestions(): List<MyQuestion>
}
