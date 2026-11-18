package com.mochaive.voteit

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Test

class AppContainerTest {
    @Test
    fun fakeRepositoriesNeedNoSupabaseConfiguration() {
        assertNotNull(AppContainer(emptySet()))
    }

    @Test
    fun realAuthAndFeedDoNotCreateSupabaseAtConstruction() {
        assertNotNull(AppContainer(setOf("auth", "feed")))
    }

    @Test
    fun realFeedRequiresRealAuth() {
        assertThrows(IllegalArgumentException::class.java) { AppContainer(setOf("feed")) }
    }

    @Test
    fun unknownRepositoryIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { AppContainer(setOf("auth", "typo")) }
    }
}
