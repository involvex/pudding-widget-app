package com.involvex.widget.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PetRandomEventsTest {

    @Test
    fun next_returnsNullWhenInsideMinimumGap() {
        val rand = Random(42)
        val now = 1_000_000L
        val last = now - 60_000L // 1 min ago < 5 min gap
        assertNull(PetRandomEvents.next(rand, lastEventAt = last, isSleeping = false, now = now))
    }

    @Test
    fun next_canReturnEventAfterMinimumGap() {
        val rand = Random(1)
        val now = 1_000_000L
        val last = 0L // first run
        val event = PetRandomEvents.next(rand, lastEventAt = last, isSleeping = false, now = now)
        assertNotNull(event)
    }

    @Test
    fun next_filtersSleepOnlyEventsWhenNotSleeping() {
        val rand = Random(7)
        // Force many rolls to land on the weighted pool
        var sleepTickleSeen = false
        for (i in 0..1000) {
            val r = Random(i.toLong() + 99)
            val ev = PetRandomEvents.next(r, lastEventAt = 0L, isSleeping = false, now = 1_000_000L)
            if (ev?.kind == PetEventKind.SLEEP_TICKLE) sleepTickleSeen = true
        }
        assertTrue("SLEEP_TICKLE should never fire when not sleeping", !sleepTickleSeen)
    }

    @Test
    fun next_allowsSleepTickleWhenSleeping() {
        var sleepTickleSeen = false
        for (i in 0..500) {
            val r = Random(i.toLong() + 17)
            val ev = PetRandomEvents.next(r, lastEventAt = 0L, isSleeping = true, now = 2_000_000L)
            if (ev?.kind == PetEventKind.SLEEP_TICKLE) sleepTickleSeen = true
        }
        assertTrue("SLEEP_TICKLE should be eligible when sleeping", sleepTickleSeen)
    }

    @Test
    fun next_picksFriendNameFromCatalogue() {
        for (i in 0..50) {
            val r = Random(i.toLong())
            val ev = PetRandomEvents.next(r, lastEventAt = 0L, isSleeping = false, now = 5_000_000L)
            if (ev?.kind == PetEventKind.PET_FRIEND_VISIT) {
                assertNotNull(ev.payload)
                assertTrue(
                    "Unexpected friend payload: ${ev.payload}",
                    ev.payload in listOf("Biscuit", "Momo", "Byte"),
                )
            }
        }
    }
}
