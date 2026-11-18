package com.mochaive.voteit.data

import com.mochaive.voteit.core.model.INTERESTS
import com.mochaive.voteit.core.model.Option
import com.mochaive.voteit.core.model.Question
import com.mochaive.voteit.core.model.directionsFor
import kotlin.time.Instant

internal object FakeData {
    const val DEMO_USER_ID = "demo-user"
    const val DEMO_EMAIL = "demo@voteit.app"
    const val DEMO_PASSWORD = "123456"
    const val LOCKED_QUESTION_ID = "q2"

    val questions: List<Question> = listOf(
        question(1, "공강 시간에는 어디에서 쉬는 게 좋을까요?", listOf(0), listOf("도서관", "카페")),
        question(2, "팀 과제에서 가장 먼저 정할 것은 무엇인가요?", listOf(0, 7), listOf("역할 분담", "마감 일정", "소통 방법")),
        question(3, "시험이 끝난 날 가장 먹고 싶은 메뉴는?", listOf(1), listOf("치킨", "피자", "떡볶이", "초밥")),
        question(4, "친구와 여행할 때 더 중요한 것은 무엇인가요?", listOf(5), listOf("알찬 일정", "여유로운 휴식")),
        question(5, "수업을 들을 때 어떤 필기 방법을 선호하나요?", listOf(0, 7), listOf("종이 노트", "태블릿", "노트북")),
        question(6, "동아리에서 함께 하고 싶은 운동은 무엇인가요?", listOf(0, 4), listOf("축구", "농구", "배드민턴", "러닝")),
        question(7, "연인과의 기념일에는 어떤 선물이 좋을까요?", listOf(2, 6), listOf("직접 만든 선물", "필요했던 물건")),
        question(8, "친구들과 밤새 즐기고 싶은 게임은 무엇인가요?", listOf(3), listOf("협동 게임", "경쟁 게임", "보드게임")),
        question(9, "학교 축제에 가장 기대하는 프로그램은?", listOf(0, 1), listOf("가수 공연", "푸드트럭", "동아리 부스", "체험 행사")),
        question(10, "다음 방학 여행은 어디로 떠나고 싶나요?", listOf(5), listOf("바다가 있는 곳", "산이 있는 곳")),
        question(11, "등교할 때 가장 자주 선택하는 옷차림은?", listOf(6), listOf("편안한 캐주얼", "깔끔한 셔츠", "운동복")),
        question(12, "새 학기에 가장 먼저 도전하고 싶은 일은?", listOf(0, 7), listOf("동아리 가입", "외국어 공부", "앱 만들기", "운동 시작")),
    )

    private fun question(
        number: Int,
        title: String,
        interestIndices: List<Int>,
        labels: List<String>,
    ): Question {
        val id = "q$number"
        val directions = directionsFor(labels.size)
        return Question(
            id = id,
            authorId = if (number == 12) DEMO_USER_ID else "student-${number % 3 + 1}",
            title = title,
            interests = interestIndices.map { INTERESTS[it] },
            createdAt = Instant.parse("2026-11-${number.toString().padStart(2, '0')}T12:00:00Z"),
            options = labels.mapIndexed { index, label ->
                Option(
                    id = "$id-o${index + 1}",
                    questionId = id,
                    position = index + 1,
                    label = label,
                    direction = directions[index],
                )
            },
        )
    }
}
