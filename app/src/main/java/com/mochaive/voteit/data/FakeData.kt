package com.mochaive.voteit.data

import com.mochaive.voteit.core.model.INTERESTS
import com.mochaive.voteit.core.model.Opinion
import com.mochaive.voteit.core.model.Option
import com.mochaive.voteit.core.model.OptionCount
import com.mochaive.voteit.core.model.Question
import com.mochaive.voteit.core.model.directionsFor
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

internal object FakeData {
    const val DEMO_USER_ID = "demo-user"
    const val DEMO_EMAIL = "demo@voteit.app"
    const val DEMO_PASSWORD = "123456"
    const val LOCKED_QUESTION_ID = "q2"

    const val PRIVATE_COUNTRY_QUESTION_ID = "q3"
    private const val DEMO_ANONYMOUS_OPINION_ID = "opinion-3"
    private val firstQuestionAt = Instant.parse("2026-11-01T12:00:00Z")
    private val opinionEpoch = Instant.parse("2026-11-12T10:00:00Z")

    val demoVotes: Map<String, String> = mapOf(
        "q1" to "q1-o2",
        "q3" to "q3-o4",
        "q4" to "q4-o1",
        "q5" to "q5-o1",
        "q7" to "q7-o2",
        "q14" to "q14-o3",
    )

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
        question(13, "수업 사이에 급히 점심을 먹는다면 뭐가 좋을까요?", listOf(1), listOf("김밥", "샌드위치")),
        question(14, "시험 기간에 연인과 어떻게 연락하는 게 좋을까요?", listOf(2), listOf("평소처럼 연락", "잠들기 전 통화", "시험 끝날 때까지 각자 공부")),
        question(15, "친구들과 게임할 때 어떤 기기로 같이 하고 싶나요?", listOf(3, 7), listOf("PC", "콘솔", "휴대폰", "태블릿")),
        question(16, "아침 수업 전에 운동할 시간이 있다면 뭘 할까요?", listOf(4), listOf("가볍게 뛰기", "헬스장에서 운동")),
        question(17, "기차로 당일치기 여행을 간다면 뭐부터 먹을까요?", listOf(5, 1), listOf("시장 간식", "지역 맛집 메뉴", "역 근처 빵집 빵")),
        question(18, "과 단체 사진을 찍는 날 어떤 색으로 맞추면 좋을까요?", listOf(6), listOf("흰색", "검은색", "하늘색", "청바지에 자유롭게")),
        question(19, "강의 자료는 어디에 정리하는 게 더 편한가요?", listOf(7), listOf("기기 안 폴더", "클라우드 폴더")),
        question(20, "운동 끝나고 동아리원들과 먹기 좋은 메뉴는?", listOf(1, 4), listOf("김치찌개", "쌀국수", "비빔밥")),
        question(21, "연인과 첫 여행을 간다면 어떤 코스가 좋을까요?", listOf(2, 5), listOf("바닷가 산책", "한옥 마을 구경", "온천에서 쉬기", "도시 맛집 탐방")),
        question(22, "공강에 친구와 게임 한 판 한다면 어디로 갈까요?", listOf(3), listOf("PC방", "보드게임 카페")),
        question(23, "체육대회 단체복으로 뭘 맞추면 좋을까요?", listOf(4, 6), listOf("반팔 티셔츠", "유니폼 조끼", "색만 통일")),
        question(24, "방학에 친구들과 여행할 때 어떤 숙소가 좋을까요?", listOf(5), listOf("게스트하우스", "독채 펜션", "호텔", "캠핑장")),
        question(25, "연인과 커플 아이템을 하나 맞춘다면 뭐가 좋을까요?", listOf(6, 2), listOf("운동화", "모자")),
        question(26, "게임도 하고 과제도 할 기기를 산다면 뭘 고를까요?", listOf(7, 3), listOf("데스크톱", "게이밍 노트북", "태블릿")),
        question(27, "수업 끝나고 짧게 데이트한다면 어디에 갈까요?", listOf(2), listOf("학교 앞 카페", "근처 공원", "작은 전시회", "사진관")),
        question(28, "시험이 끝나면 친구와 어떤 게임을 먼저 해 볼까요?", listOf(3), listOf("새로 나온 게임", "예전에 같이 하던 게임")),
        question(29, "학교 체육관에서 새로 수업을 열면 뭐가 좋을까요?", listOf(4), listOf("클라이밍", "요가", "탁구")),
        question(30, "야식으로 배달을 하나만 시킨다면 뭐가 좋을까요?", listOf(1), listOf("닭강정", "김치볶음밥", "마라탕", "토스트")),
    )

    // 다른 참가자의 시드 투표 수. 각 목록은 질문의 선택지 순서와 같습니다.
    private val seededTallies = mapOf(
        "q1" to listOf(46, 31), "q2" to listOf(38, 26, 14), "q3" to listOf(49, 32, 57, 18),
        "q4" to listOf(18, 34), "q5" to listOf(36, 79, 15), "q6" to listOf(19, 22, 31, 14),
        "q7" to listOf(27, 46), "q8" to listOf(44, 17, 25), "q9" to listOf(94, 31, 20, 18),
        "q10" to listOf(42, 16), "q11" to listOf(64, 17, 28), "q12" to listOf(52, 38, 19, 41),
        "q13" to listOf(24, 16), "q14" to listOf(26, 51, 11), "q15" to listOf(43, 11, 29, 8),
        "q16" to listOf(12, 17), "q17" to listOf(32, 41, 12), "q18" to listOf(17, 23, 8, 16),
        "q19" to listOf(24, 39), "q20" to listOf(27, 15, 23), "q21" to listOf(33, 17, 21, 29),
        "q22" to listOf(28, 37), "q23" to listOf(19, 9, 27), "q24" to listOf(8, 28, 16, 10),
        "q25" to listOf(15, 22), "q26" to listOf(25, 31, 6), "q27" to listOf(21, 18, 7, 13),
        "q28" to listOf(12, 21), "q29" to listOf(11, 7, 9), "q30" to listOf(25, 16, 23, 12),
    )

    val opinions: List<Opinion> = listOf(
        opinion(1, "q1", "조용한 도서관에서 잠깐 쉬는 게 좋아요.", optionId = "q1-o1", student = 1, nickname = "새내기"),
        opinion(2, "q1", "친구들과 이야기할 수 있는 카페를 골랐어요.", optionId = "q1-o2"),
        opinion(3, LOCKED_QUESTION_ID, "서로 가능한 시간을 먼저 맞추고 싶어요."),
        opinion(4, "q5", "종이에 직접 쓰면 더 오래 기억에 남아요.", optionId = "q5-o1", nickname = "데모"),
        opinion(5, "q3", "시험 끝나면 기숙사 친구들이랑 늘 치킨을 시켜 먹어요.", optionId = "q3-o1", student = 2, nickname = "기숙사생"),
        opinion(6, "q3", "학교 앞 떡볶이집에서 튀김까지 시키면 딱 좋아요.", optionId = "q3-o3"),
        opinion(7, "q3", "메뉴보다 다 같이 시간이 맞는 게 더 어렵더라고요."),
        opinion(8, "q5", "강의 자료에 바로 표시할 수 있어서 태블릿이 편해요.", optionId = "q5-o2", student = 3, nickname = "초록연필"),
        opinion(9, "q5", "수식이 많은 수업은 종이, 타자가 빠른 수업은 노트북으로 적어요."),
        opinion(10, "q14", "낮에는 공부하고 자기 전에 짧게 통화하는 게 좋아요.", optionId = "q14-o2"),
        opinion(11, "q14", "시험 일정이 다르니까 바쁜 날만 미리 알려 줘도 충분해요.", student = 1, nickname = "새내기"),
        opinion(12, "q14", "시험 끝나고 같이 먹을 메뉴를 정해 두면 기다리는 맛이 있어요."),
        opinion(13, "q19", "팀 과제 자료는 공유 링크로 바로 열 수 있어야 편해요.", optionId = "q19-o2"),
        opinion(14, "q19", "강의실 와이파이가 자주 끊겨서 수업 자료는 내려받아 둬요.", optionId = "q19-o1", student = 3, nickname = "초록연필"),
        opinion(15, "q19", "원본은 기기에 두고, 학기 끝날 때 클라우드에 백업해요."),
        opinion(16, "q9", "작년에 동아리 공연을 모르고 놓쳐서 올해는 시간표부터 챙기려고요.", optionId = "q9-o3", student = 2, nickname = "기숙사생"),
        opinion(17, "q9", "강의 끝나고 친구들과 푸드트럭부터 들를 거예요.", optionId = "q9-o2"),
        opinion(18, "q9", "마지막 공연이 너무 늦지 않았으면 좋겠어요."),
        opinion(19, "q12", "동아리에서 다른 과 친구를 사귀고 싶어요.", optionId = "q12-o1"),
        opinion(20, "q12", "지난 학기에는 미뤘던 교환학생 준비를 이번에 시작하려고요.", optionId = "q12-o2", student = 1, nickname = "새내기"),
        opinion(21, "q12", "거창하게 계획을 세우기보다 수업 끝나고 한 가지씩 해 보려고요."),
    )

    val demoOpinions = opinions.filter { it.userId == DEMO_USER_ID || it.id == DEMO_ANONYMOUS_OPINION_ID }

    fun tallies(question: Question, myOptionId: String?): List<OptionCount> {
        val seed = seededTallies[question.id]
        return question.options.mapIndexed { index, option ->
            OptionCount(option.id, (seed?.get(index) ?: 0) + if (option.id == myOptionId) 1 else 0)
        }
    }

    private fun opinion(
        number: Int,
        questionId: String,
        body: String,
        optionId: String? = null,
        student: Int? = null,
        nickname: String? = null,
    ) = Opinion(
        id = "opinion-$number",
        questionId = questionId,
        optionId = optionId,
        body = body,
        isAnonymous = nickname == null,
        createdAt = opinionEpoch + number.days,
        userId = if (nickname == null) null else student?.let { "student-$it" } ?: DEMO_USER_ID,
        nickname = nickname,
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
            authorId = when (number) {
                12, 19, 23 -> DEMO_USER_ID
                else -> "student-${number % 3 + 1}"
            },
            title = title,
            interests = interestIndices.map { INTERESTS[it] },
            createdAt = firstQuestionAt + (number - 1).days,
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
