package com.mochaive.voteit.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InterestSelectorTest {
    @Test
    fun selectsUnselectedInterestBelowMax() {
        assertEquals(listOf("음식", "게임"), toggleInterest(listOf("음식"), "게임", max = 3))
    }

    @Test
    fun selectsLastAllowedInterest() {
        assertEquals(listOf("음식", "게임"), toggleInterest(listOf("음식"), "게임", max = 2))
    }

    @Test
    fun rejectsNewInterestAtMax() {
        assertNull(toggleInterest(listOf("음식", "게임", "여행"), "기술", max = 3))
    }

    @Test
    fun deselectsSelectedInterestAtMax() {
        assertEquals(listOf("음식", "여행"), toggleInterest(listOf("음식", "게임", "여행"), "게임", max = 3))
    }
}
