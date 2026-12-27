package com.kenzy.kenzy

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The swipe direction, pinned down.
 *
 * A leftward drag is the next chapter, a rightward drag is the previous one,
 * and the page itself leaves in the direction of the finger (see SwipePager:
 * pendingEnter is set to -dir, so the new page arrives from the opposite edge).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SwipeDirectionTest {

    private val pager = SwipePager(org.robolectric.RuntimeEnvironment.getApplication())
    private val w = 1080

    @Test
    fun dragLeftIsNext() {
        assertEquals(-1, pager.decide(-500f, w, 0f))
    }

    @Test
    fun dragRightIsPrevious() {
        assertEquals(1, pager.decide(500f, w, 0f))
    }

    @Test
    fun smallDragStaysPut() {
        assertEquals(0, pager.decide(80f, w, 0f))
        assertEquals(0, pager.decide(-80f, w, 0f))
    }

    @Test
    fun quickFlickCountsEvenWhenShort() {
        assertEquals(-1, pager.decide(-60f, w, -1800f))
        assertEquals(1, pager.decide(60f, w, 1800f))
    }

    @Test
    fun shortSlowDragDoesNothing() {
        assertEquals(0, pager.decide(-60f, w, -300f))
    }
}
