package com.mochaive.voteit.data.result

import com.mochaive.voteit.core.model.Direction
import com.mochaive.voteit.core.model.ResultAccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** `get_result` 응답 모양 (supabase/migrations/…_get_result.sql 머리 주석)을 [ResultAccess]로 바꾸는지 확인합니다. */
class ParseResultTest {
    private val question = """
        {"id": "q1", "author_id": "w", "title": "점심 메뉴는?", "interests": ["음식"],
         "created_at": "2026-11-20T05:00:00.123456+00:00",
         "options": [
           {"id": "o1", "question_id": "q1", "position": 1, "label": "밥", "direction": "LEFT"},
           {"id": "o2", "question_id": "q1", "position": 2, "label": "면", "direction": "RIGHT"}
         ]}
    """.trimIndent()

    @Test fun nullIsNotFound() {
        assertNull(parseResult("null"))
    }

    @Test fun locked() {
        val access = parseResult("""{"locked": true, "question": $question}""")
        assertTrue(access is ResultAccess.Locked)
        access as ResultAccess.Locked
        assertEquals("점심 메뉴는?", access.question.title)
        assertEquals(listOf(Direction.LEFT, Direction.RIGHT), access.question.options.map { it.direction })
    }

    @Test fun visible() {
        val access = parseResult(
            """
            {"locked": false, "question": $question,
             "counts": [{"option_id": "o1", "count": 3}, {"option_id": "o2", "count": 1}],
             "participant_count": 4, "my_option_id": "o1", "opinion_count": 2}
            """.trimIndent(),
        )
        assertTrue(access is ResultAccess.Visible)
        val result = (access as ResultAccess.Visible).result
        assertEquals(listOf(3, 1), result.counts.map { it.count })
        assertEquals(4, result.participantCount)
        assertEquals("o1", result.myOptionId)
        assertEquals(2, result.opinionCount)
    }

    @Test fun authorWithoutVoteHasNullMyOption() {
        val access = parseResult(
            """
            {"locked": false, "question": $question, "counts": [], "participant_count": 0,
             "my_option_id": null, "opinion_count": 0}
            """.trimIndent(),
        ) as ResultAccess.Visible
        assertNull(access.result.myOptionId)
    }
}
