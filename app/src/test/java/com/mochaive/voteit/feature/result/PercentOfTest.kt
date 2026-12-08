package com.mochaive.voteit.feature.result

import org.junit.Assert.assertEquals
import org.junit.Test

class PercentOfTest {
    @Test fun roundsToNearestInteger() {
        assertEquals(33, percentOf(1, 3))
        assertEquals(67, percentOf(2, 3))
        assertEquals(50, percentOf(1, 2))
    }

    @Test fun halfRoundsUp() {
        assertEquals(13, percentOf(1, 8)) // 12.5
    }

    @Test fun doesNotCorrectSumTo100() {
        // PRD 9.2, 5.7: 합계를 100으로 보정하지 않습니다. 33 + 33 + 33 = 99
        assertEquals(99, List(3) { percentOf(1, 3) }.sum())
    }

    @Test fun zeroParticipantsIsZero() {
        assertEquals(0, percentOf(0, 0))
    }
}
