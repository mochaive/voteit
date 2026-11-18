package com.mochaive.voteit.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class DirectionsForTest {
    @Test
    fun twoOptionsUseLeftAndRight() {
        assertEquals(listOf(Direction.LEFT, Direction.RIGHT), directionsFor(2))
    }

    @Test
    fun threeOptionsAddUp() {
        assertEquals(listOf(Direction.LEFT, Direction.RIGHT, Direction.UP), directionsFor(3))
    }

    @Test
    fun fourOptionsAddDown() {
        assertEquals(
            listOf(Direction.LEFT, Direction.RIGHT, Direction.UP, Direction.DOWN),
            directionsFor(4),
        )
    }

    @Test
    fun oneOptionIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { directionsFor(1) }
    }

    @Test
    fun fiveOptionsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { directionsFor(5) }
    }
}
