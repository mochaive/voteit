package com.mochaive.voteit.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** PRD 3~9장의 라우트. 데이터 모델 이름과 겹치지 않게 [Routes] 안에 둡니다. */
object Routes {
    @Serializable
    data object Login : NavKey

    @Serializable
    data object ProfileSetup : NavKey

    @Serializable
    data class Feed(val focusQuestionId: String? = null) : NavKey

    @Serializable
    data object Question : NavKey

    @Serializable
    data object Profile : NavKey

    @Serializable
    data class Result(val questionId: String) : NavKey
}
