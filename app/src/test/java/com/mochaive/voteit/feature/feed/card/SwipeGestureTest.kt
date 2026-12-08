package com.mochaive.voteit.feature.feed.card

import com.mochaive.voteit.core.model.Direction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeGestureTest {
    @Test fun directionUsesDominantAxisWithHorizontalTies() {
        assertEquals(Direction.LEFT, dragDirection(-12f, 8f))
        assertEquals(Direction.RIGHT, dragDirection(12f, -8f))
        assertEquals(Direction.UP, dragDirection(8f, -12f))
        assertEquals(Direction.DOWN, dragDirection(-8f, 12f))
        assertEquals(Direction.RIGHT, dragDirection(12f, -12f))
        assertNull(dragDirection(0f, 0f))
    }

    @Test fun distanceIsAbsoluteDominantAxis() {
        assertEquals(12f, dragDistance(-12f, 8f), 0f)
        assertEquals(12f, dragDistance(8f, -12f), 0f)
    }

    @Test fun tiltIsLinearAndClampedInBothDirections() {
        assertEquals(0f, tiltDegrees(0f), 0f)
        assertEquals(7.5f, tiltDegrees(60f), 0f)
        assertEquals(15f, tiltDegrees(120f), 0f)
        assertEquals(15f, tiltDegrees(180f), 0f)
        assertEquals(-7.5f, tiltDegrees(-60f), 0f)
        assertEquals(-15f, tiltDegrees(-120f), 0f)
        assertEquals(-15f, tiltDegrees(-180f), 0f)
    }

    @Test fun verticalTiltLeansTopAwayWhenDraggingUpAndIsClamped() {
        assertEquals(0f, tiltXDegrees(0f), 0f)
        assertEquals(7.5f, tiltXDegrees(-60f), 0f)
        assertEquals(15f, tiltXDegrees(-180f), 0f)
        assertEquals(-7.5f, tiltXDegrees(60f), 0f)
        assertEquals(-15f, tiltXDegrees(180f), 0f)
    }

    @Test fun labelScaleJumpsAtHighlightAndCapsAtThreshold() {
        assertEquals(1f, labelScale(23.99f), 0f)
        assertEquals(1.04f, labelScale(24f), 0.00001f)
        assertEquals(1.1f, labelScale(60f), 0.00001f)
        assertEquals(1.2f, labelScale(120f), 0.00001f)
        assertEquals(1.2f, labelScale(180f), 0.00001f)
    }

    @Test fun thresholdCrossingOnlyCountsFromBelowToAtOrAbove() {
        assertFalse(crossedThreshold(100f, 119.99f))
        assertTrue(crossedThreshold(119.99f, 120f))
        assertTrue(crossedThreshold(119.99f, 121f))
        assertFalse(crossedThreshold(120f, 121f))
        assertFalse(crossedThreshold(120f, 119.99f))
    }

    @Test fun releaseRequiresUsedDirectionAndThreshold() {
        val used = listOf(Direction.LEFT, Direction.RIGHT, Direction.UP)
        assertNull(releaseDirection(0f, -119.99f, used))
        assertNull(releaseDirection(0f, 121f, used))
        assertEquals(Direction.UP, releaseDirection(0f, -120f, used))
        assertEquals(Direction.RIGHT, releaseDirection(121f, 80f, used))
    }

    @Test fun touchSlopUsesStrictEuclideanBoundary() {
        assertFalse(exceedsTouchSlop(-7.99f, 0f))
        assertFalse(exceedsTouchSlop(-8f, 0f))
        assertTrue(exceedsTouchSlop(-8.01f, 0f))
        assertTrue(exceedsTouchSlop(6f, 6f))
    }
}
