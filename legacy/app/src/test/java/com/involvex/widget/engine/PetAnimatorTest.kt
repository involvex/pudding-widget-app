package com.involvex.widget.engine

import com.involvex.pet.domain.PetState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PetAnimatorTest {

    @Test
    fun idleSequence_containsBaseEmojiForEachPet() {
        for (pet in listOf("PUDDING", "COCO", "MIMI", "BYTE")) {
            val seq = PetAnimator.idleSequence(pet)
            assertTrue("$pet should have >= 2 idle frames", seq.size >= 2)
        }
    }

    @Test
    fun currentSprite_returnsIdleFrameWhenNoReaction() {
        val sprite = PetAnimator.currentSprite(
            petType = "PUDDING",
            state = PetState.IDLE,
            reactionKind = null,
            reactionStartTime = 0L,
            now = 0L,
        )
        assertEquals(PetAnimator.idleSequence("PUDDING")[0], sprite)
    }

    @Test
    fun currentSprite_cyclesReactionFramesInsideBurst() {
        val start = 1000L
        val frames = PetAnimator.reactionSequence("PUDDING", PetAnimator.ReactionKind.FEED)
        val a = PetAnimator.currentSprite("PUDDING", PetState.IDLE, PetAnimator.ReactionKind.FEED, start, start + 0)
        val b = PetAnimator.currentSprite("PUDDING", PetState.IDLE, PetAnimator.ReactionKind.FEED, start, start + 100)
        val c = PetAnimator.currentSprite("PUDDING", PetState.IDLE, PetAnimator.ReactionKind.FEED, start, start + 250)
        assertEquals(frames[0], a)
        assertEquals(frames[1], b)
        // Within 250 ms the sprite should be one of the burst frames, not the idle frame
        assertTrue("Expected reaction frame, got $c", frames.contains(c))
    }

    @Test
    fun currentSprite_fallsBackToIdleAfterBurstEnds() {
        val start = 0L
        val sprite = PetAnimator.currentSprite(
            petType = "COCO",
            state = PetState.IDLE,
            reactionKind = PetAnimator.ReactionKind.PET,
            reactionStartTime = start,
            now = start + PetAnimator.ACTION_DURATION_MS + 50,
        )
        assertTrue("Expected idle sprite, got $sprite", PetAnimator.idleSequence("COCO").contains(sprite))
    }

    @Test
    fun currentSprite_dominatesSpecialStateOutsideReaction() {
        val sprite = PetAnimator.currentSprite(
            petType = "PUDDING",
            state = PetState.SLEEPING,
            reactionKind = null,
            reactionStartTime = 0L,
            now = 0L,
        )
        assertEquals(PetAnimator.stateSprite("PUDDING", PetState.SLEEPING), sprite)
    }

    @Test
    fun sleepZFrame_cyclesThroughThreePhases() {
        val seen = mutableSetOf<String>()
        for (i in 0L..PetAnimator.SLEEP_Z_FRAME_MS * 6L step PetAnimator.SLEEP_Z_FRAME_MS) {
            seen += PetAnimator.sleepZFrame(i).text
        }
        assertTrue("Expected to see z, zz, zzz", seen.containsAll(setOf("z", "zz", "zzz")))
    }

    @Test
    fun eventBannerText_returnsNullWhenInactive() {
        assertNull(PetAnimator.eventBannerText(null, 0L, 0L))
        assertNull(PetAnimator.eventBannerText("", 0L, 0L))
        assertNull(PetAnimator.eventBannerText("NOTHING", 0L, 0L))
        assertNull(PetAnimator.eventBannerText("TREAT_FOUND", 0L, 1000L))
        assertNull(PetAnimator.eventBannerText("TREAT_FOUND", -1L, 0L))
        assertNull(PetAnimator.eventBannerText("TREAT_FOUND", 500L, 1000L))
    }

    @Test
    fun eventBannerText_returnsKindWhenActive() {
        assertEquals("TREAT_FOUND", PetAnimator.eventBannerText("TREAT_FOUND", 1000L, 0L))
    }

    @Test
    fun bannerMessage_resolvesKindAndPayload() {
        assertEquals("\uD83C\uDF6A Found a treat!", PetAnimator.bannerMessage("TREAT_FOUND", null))
        assertEquals(
            "\uD83D\uDC3E Biscuit stopped by",
            PetAnimator.bannerMessage("PET_FRIEND_VISIT", "Biscuit"),
        )
        assertEquals("", PetAnimator.bannerMessage("UNKNOWN", null))
    }
}
