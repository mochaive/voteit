package com.mochaive.voteit.data

import com.mochaive.voteit.core.model.Opinion
import com.mochaive.voteit.core.model.Question

/** Fake Repository들이 함께 쓰는 메모리 상태. AppContainer가 하나를 만들어 나눠 줍니다. */
class FakeStore {
    /** 시드 질문 + 이번 실행에서 게시한 질문. */
    val questions: MutableList<Question> = FakeData.questions.toMutableList()

    /** 데모 계정의 투표: 질문 ID → 선택지 ID. */
    val votes: MutableMap<String, String> = FakeData.demoVotes.toMutableMap()

    /** 시드 의견 + 이번 실행에서 남긴 의견. */
    val opinions: MutableList<Opinion> = FakeData.opinions.toMutableList()
}
