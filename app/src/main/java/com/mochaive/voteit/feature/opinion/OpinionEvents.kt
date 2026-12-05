package com.mochaive.voteit.feature.opinion

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * PRD 8.2: Result에서 의견을 남기면 의견 목록을 다시 불러옵니다.
 * [OpinionSheet]가 의견을 남기면 질문 ID를 보내고, 같은 질문의 [OpinionList]가 받아서 다시 불러옵니다.
 */
object OpinionEvents {
    private val _posted = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val posted: SharedFlow<String> = _posted.asSharedFlow()

    fun notifyPosted(questionId: String) {
        _posted.tryEmit(questionId)
    }
}
