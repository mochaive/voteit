package com.mochaive.voteit.navigation

import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class BackStackTest {
    @Test fun startWithoutSession() {
        assertEquals(Routes.Login, startRoute(hasSession = false, profileComplete = true))
    }

    @Test fun startWithIncompleteProfile() {
        assertEquals(Routes.ProfileSetup, startRoute(hasSession = true, profileComplete = false))
    }

    @Test fun startWithCompleteProfile() {
        assertEquals(Routes.Feed(), startRoute(hasSession = true, profileComplete = true))
    }

    @Test fun tabReplacesStack() {
        assertEquals(listOf(Routes.Profile), stackAfterTab(listOf(Routes.Feed(), Routes.Result("q1")), Routes.Profile))
    }

    @Test fun sameTabKeepsStack() {
        val stack: List<NavKey> = listOf(Routes.Question)
        assertSame(stack, stackAfterTab(stack, Routes.Question))
    }

    @Test fun focusedFeedIsSameTab() {
        val stack: List<NavKey> = listOf(Routes.Feed("q1"))
        assertSame(stack, stackAfterTab(stack, Routes.Feed()))
    }

    @Test fun resultReturnsToFeed() {
        assertEquals(listOf(Routes.Feed()), stackAfterBack(listOf(Routes.Feed(), Routes.Result("q1"))))
    }

    @Test fun resultReturnsToProfile() {
        assertEquals(listOf(Routes.Profile), stackAfterBack(listOf(Routes.Profile, Routes.Result("q1"))))
    }

    @Test fun questionAndProfileReturnToFeed() {
        assertEquals(listOf(Routes.Feed()), stackAfterBack(listOf(Routes.Question)))
        assertEquals(listOf(Routes.Feed()), stackAfterBack(listOf(Routes.Profile)))
    }

    @Test fun rootScreensExit() {
        assertNull(stackAfterBack(listOf(Routes.Login)))
        assertNull(stackAfterBack(listOf(Routes.ProfileSetup)))
        assertNull(stackAfterBack(listOf(Routes.Feed())))
    }
}
