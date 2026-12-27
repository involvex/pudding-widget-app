package com.involvex.widget.engine

import com.involvex.pet.domain.PetState
import com.involvex.widget.engine.PetEvent

/**
 * Pure frame-scheduling functions used by the Glance widget.
 *
 * Glance 1.1.1 cannot apply Compose `offset` / `rotate` / `scale` modifiers,
 * so all "animations" are achieved by recomposing the displayed text/emoji
 * string and font size on a periodic tick. This keeps the work cheap and
 * deterministic — a unit test can assert the exact sprite for any
 * (petType, state, actionKind, elapsedMs) tuple.
 */
object PetAnimator {

    const val IDLE_FRAME_MS: Long = 120
    const val ACTION_FRAME_MS: Long = 80
    const val ACTION_DURATION_MS: Long = 500
    const val SLEEP_Z_FRAME_MS: Long = 400
    const val EVENT_BANNER_GUARD_MS: Long = 50

    enum class ReactionKind(val key: String) {
        FEED("feed"),
        PET("pet"),
        TRICK("trick"),
        CLEAN("clean"),
        WAKE("wake");

        companion object {
            fun fromKey(key: String?): ReactionKind? =
                values().firstOrNull { it.key == key }
        }
    }

    // ---------------------------------------------------------------------
    // Per-pet idle sprite sequences
    // ---------------------------------------------------------------------
    private val idlePudding = listOf("\uD83D\uDC7B", "\uD83D\uDE36")
    private val idleCoco = listOf("\uD83D\uDC36", "\uD83D\uDE1B")
    private val idleMimi = listOf("\uD83D\uDC31", "\uD83D\uDE3A")
    private val idleByte = listOf("\uD83E\uDD16", "\uD83D\uDE10")

    fun idleSequence(petType: String): List<String> = when (petType) {
        "PUDDING" -> idlePudding
        "COCO" -> idleCoco
        "MIMI" -> idleMimi
        "BYTE" -> idleByte
        else -> idlePudding
    }

    /**
     * Resolve a base sprite for the current pet state. This is the
     * "static" emoji chosen by PetState (e.g. SLEEPING -> zzz blob).
     */
    fun stateSprite(petType: String, state: PetState): String = when (state) {
        PetState.HUNGRY -> "\uD83C\uDF55" // pizza
        PetState.SLEEPING -> "\uD83D\uDCA4" // zzz
        PetState.SICK -> "\uD83E\uDD12" // sick face
        PetState.BORED -> "\uD83D\uDE2A" // sleepy face
        PetState.WORRIED -> "\uD83D\uDE1F" // worried
        PetState.HAPPY -> "\uD83D\uDE0A" // smile
        PetState.IDLE -> idleSequence(petType).first()
    }

    /**
     * Choose the sprite displayed at the given time.
     * - If a reaction is active and within [ACTION_DURATION_MS], cycle
     *   through the reaction sequence at [ACTION_FRAME_MS] cadence.
     * - Otherwise return the pet's idle loop frame.
     */
    fun currentSprite(
        petType: String,
        state: PetState,
        reactionKind: ReactionKind?,
        reactionStartTime: Long,
        now: Long,
    ): String {
        if (reactionKind != null && reactionStartTime > 0) {
            val elapsed = now - reactionStartTime
            if (elapsed in 0..ACTION_DURATION_MS) {
                val frames = reactionSequence(petType, reactionKind)
                val idx = ((elapsed / ACTION_FRAME_MS).toInt()).coerceIn(0, frames.lastIndex)
                return frames[idx]
            }
        }
        val idle = idleSequence(petType)
        val idleElapsed = now % (idle.size * IDLE_FRAME_MS)
        val idleIdx = (idleElapsed / IDLE_FRAME_MS).toInt().coerceIn(0, idle.lastIndex)
        // For special states we still want the state emoji to dominate
        // unless the reaction is in progress.
        return if (state == PetState.IDLE || state == PetState.HAPPY) idle[idleIdx] else stateSprite(petType, state)
    }

    // ---------------------------------------------------------------------
    // Reaction sequences (5-frame loops, ~500 ms total)
    // ---------------------------------------------------------------------
    private val reactionFeedPudding = listOf("\uD83D\uDC7B", "\uD83D\uDE0B", "\uD83D\uDE0D", "\uD83D\uDE0B", "\uD83D\uDC7B")
    private val reactionFeedGeneric = listOf("\uD83C\uDF55", "\uD83D\uDE0B", "\uD83D\uDE0D", "\uD83D\uDE0B", "\uD83C\uDF55")
    private val reactionPet = listOf("\uD83D\uDC7B", "\uD83E\uDD17", "\uD83D\uDE3B", "\uD83E\uDD17", "\uD83D\uDC7B")
    private val reactionTrick = listOf("\uD83D\uDC7B", "\uD83D\uDE43", "\uD83E\uDD2D", "\uD83D\uDE43", "\uD83D\uDC7B")
    private val reactionClean = listOf("\uD83D\uDC7B", "\u2728", "\uD83D\uDEC1", "\u2728", "\uD83D\uDC7B")
    private val reactionWake = listOf("\uD83D\uDCA4", "\uD83E\uDD71", "\uD83D\uDE34", "\uD83C\uDF05", "\uD83D\uDC7B")

    fun reactionSequence(petType: String, kind: ReactionKind): List<String> = when (kind) {
        ReactionKind.FEED -> if (petType == "PUDDING") reactionFeedPudding else reactionFeedGeneric
        ReactionKind.PET -> reactionPet
        ReactionKind.TRICK -> reactionTrick
        ReactionKind.CLEAN -> reactionClean
        ReactionKind.WAKE -> reactionWake
    }

    // ---------------------------------------------------------------------
    // Sleep z animation
    // ---------------------------------------------------------------------
    data class ZFrame(val text: String, val fontSp: Int)

    fun sleepZFrame(now: Long): ZFrame {
        val phase = (now / SLEEP_Z_FRAME_MS) % 3L
        return when (phase.toInt()) {
            0 -> ZFrame("z", 10)
            1 -> ZFrame("zz", 12)
            else -> ZFrame("zzz", 14)
        }
    }

    // ---------------------------------------------------------------------
    // Event banner
    // ---------------------------------------------------------------------
    /**
     * Returns the banner message to display, or null when no banner should show.
     * The banner only renders for events that are still active.
     */
    fun eventBannerText(
        eventKind: String?,
        eventActiveUntil: Long,
        now: Long,
    ): String? {
        if (eventKind.isNullOrEmpty()) return null
        if (eventKind == "NOTHING") return null
        if (eventActiveUntil <= 0L) return null
        if (now > eventActiveUntil + EVENT_BANNER_GUARD_MS) return null
        // The actual readable message is stored in EVENT_PAYLOAD when needed
        return eventKind // placeholder; real message resolved in widget from eventKind
    }

    fun bannerMessage(kind: String?, payload: String?): String = when (kind) {
        "TREAT_FOUND" -> "\uD83C\uDF6A Found a treat!"
        "SUNNY_BREAK" -> "\u2600\uFE0F Sunshine mood!"
        "RAIN_STORM" -> "\uD83C\uDF27\uFE0F Raining\u2026"
        "LOW_BATTERY" -> "\uD83D\uDD0B Low battery"
        "BIRTHDAY_PARTY" -> "\uD83C\uDF89 It's a party!"
        "PET_FRIEND_VISIT" -> "\uD83D\uDC3E ${payload ?: "Friend"} stopped by"
        "SLEEP_TICKLE" -> "\uD83E\uDEB6 Sleepy zzz\u2026"
        else -> ""
    }

    /**
     * Cycle through guest pet emojis (for PET_FRIEND_VISIT) once per second.
     */
    fun friendVisitSprite(now: Long, payload: String?): String {
        val guests = listOf("\uD83D\uDC36", "\uD83D\uDC31", "\uD83E\uDD16")
        val idx = ((now / 1000L) % guests.size).toInt()
        // Hint payload by varying emoji order: only useful as visual variety
        return guests[idx]
    }
}
