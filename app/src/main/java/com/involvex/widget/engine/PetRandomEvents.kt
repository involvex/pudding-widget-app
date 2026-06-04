package com.involvex.widget.engine

import com.involvex.pet.domain.PetState
import kotlin.random.Random

enum class PetEventKind {
    NOTHING,
    TREAT_FOUND,
    SUNNY_BREAK,
    RAIN_STORM,
    LOW_BATTERY,
    BIRTHDAY_PARTY,
    PET_FRIEND_VISIT,
    SLEEP_TICKLE,
}

data class PetEvent(
    val kind: PetEventKind,
    val durationMs: Long,
    val xpDelta: Int,
    val stateOverride: PetState?,
    val message: String,
    val payload: String? = null,
) {
    val activeUntil: Long
        get() = now() + durationMs

    companion object {
        fun now(): Long = System.currentTimeMillis()
    }
}

internal data class WeightedEvent(
    val event: PetEvent,
    val weight: Int,
    val requiresSleeping: Boolean = false,
)

object PetRandomEvents {

    val MIN_GAP_MS: Long = 5 * 60 * 1000L

    private val catalogue: List<WeightedEvent> = listOf(
        WeightedEvent(
            PetEvent(PetEventKind.TREAT_FOUND, 5_000, xpDelta = 5, stateOverride = null, message = "\uD83C\uDF6A Found a treat!"),
            weight = 30,
        ),
        WeightedEvent(
            PetEvent(PetEventKind.SUNNY_BREAK, 5_000, xpDelta = 2, stateOverride = PetState.HAPPY, message = "\u2600\uFE0F Sunshine mood!"),
            weight = 20,
        ),
        WeightedEvent(
            PetEvent(PetEventKind.RAIN_STORM, 5_000, xpDelta = 0, stateOverride = PetState.WORRIED, message = "\uD83C\uDF27\uFE0F\u200D\uD83D\uDE00 Raining\u2026"),
            weight = 12,
        ),
        WeightedEvent(
            PetEvent(
                PetEventKind.LOW_BATTERY,
                5_000,
                xpDelta = 0,
                stateOverride = PetState.WORRIED,
                message = "\uD83D\uDD0B Low battery",
            ),
            weight = 8,
        ),
        WeightedEvent(
            PetEvent(
                PetEventKind.BIRTHDAY_PARTY,
                5_000,
                xpDelta = 15,
                stateOverride = PetState.HAPPY,
                message = "\uD83C\uDF89 It's a party!",
            ),
            weight = 5,
        ),
        WeightedEvent(
            PetEvent(PetEventKind.PET_FRIEND_VISIT, 5_000, xpDelta = 0, stateOverride = null, message = "\uD83D\uDC3E A friend stopped by", payload = "Biscuit"),
            weight = 10,
        ),
        WeightedEvent(
            PetEvent(PetEventKind.SLEEP_TICKLE, 4_000, xpDelta = 0, stateOverride = null, message = "\uD83E\uDEB6 Sleepy zzz\u2026"),
            weight = 15,
            requiresSleeping = true,
        ),
    )

    private val friendPets = listOf("Biscuit", "Momo", "Byte")

    fun pickFriendName(rand: Random): String = friendPets[rand.nextInt(friendPets.size)]

    /**
     * Pick a random event respecting sleep window and minimum gap.
     * Returns null when no event should fire (either too soon or weighted to NOTHING).
     */
    fun next(
        rand: Random,
        lastEventAt: Long,
        isSleeping: Boolean,
        now: Long = PetEvent.now(),
    ): PetEvent? {
        if (lastEventAt > 0 && (now - lastEventAt) < MIN_GAP_MS) return null

        val eligible = catalogue.filter { !it.requiresSleeping || isSleeping }
        val nothing = WeightedEvent(
            PetEvent(PetEventKind.NOTHING, 0, xpDelta = 0, stateOverride = null, message = ""),
            weight = 30,
        )
        val pool = eligible + nothing
        val total = pool.sumOf { it.weight }
        val roll = rand.nextInt(total)
        var cursor = 0
        for (entry in pool) {
            cursor += entry.weight
            if (roll < cursor) {
                val ev = entry.event
                if (ev.kind == PetEventKind.NOTHING) return null
                if (ev.kind == PetEventKind.PET_FRIEND_VISIT) {
                    return ev.copy(payload = pickFriendName(rand))
                }
                return ev
            }
        }
        return null
    }
}
