package com.mochaive.voteit.feature.result

import org.junit.Assert.assertEquals
import org.junit.Test

class KeepWordsTogetherTest {
    private val joiner = '⁠'

    @Test fun visibleTextIsUnchanged() {
        val title = "팀 과제에서 가장 먼저 정할 것은 무엇인가요?"
        assertEquals(title, keepWordsTogether(title).filterNot { it == joiner })
    }

    @Test fun joinsLettersInsideWordsOnly() {
        assertEquals("가${joiner}나 다", keepWordsTogether("가나 다"))
    }

    @Test fun keepsSpacesAsBreakPoints() {
        assertEquals(2, keepWordsTogether("하나 둘 셋").count { it == ' ' })
    }
}
