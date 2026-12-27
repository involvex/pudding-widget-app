package com.involvex.pet.domain

import com.involvex.widget.engine.PetEvent

object PetStateMachine {

    fun isHourInSleepRange(hour: Int, startHour: Int, endHour: Int): Boolean {
        return if (startHour <= endHour) {
            hour in startHour until endHour
        } else {
            hour >= startHour || hour < endHour
        }
    }

    fun nextState(current: PetState, trigger: PetTrigger? = null, hoursIdle: Int = 0): PetState {
        // Sleep cycle holds strong
        if (current == PetState.SLEEPING && trigger != PetTrigger.WAKE_UP) {
            return PetState.SLEEPING
        }

        if (trigger != null) {
            return when (trigger) {
                PetTrigger.FEED -> PetState.HAPPY
                PetTrigger.PET -> PetState.HAPPY
                PetTrigger.GO_TO_SLEEP -> PetState.SLEEPING
                PetTrigger.WAKE_UP -> PetState.IDLE
                PetTrigger.BATTERY_LOW -> PetState.WORRIED
                PetTrigger.WEATHER_STORM -> PetState.WORRIED
                PetTrigger.WEATHER_SUNNY -> if (current == PetState.SICK) PetState.SICK else PetState.HAPPY
            }
        }

        // Time-based decay
        return when {
            hoursIdle >= 48 -> PetState.SICK
            hoursIdle >= 12 -> PetState.SICK
            hoursIdle >= 6 -> PetState.BORED
            hoursIdle >= 2 -> PetState.HUNGRY
            else -> current // Return to IDLE via trigger or UI timeout later, but for now steady state
        }
    }

    /**
     * Apply a random event to the current state.
     * Returns the new state, applying the event's `stateOverride` when present,
     * while respecting the SLEEPING lock.
     */
    fun applyRandomEvent(current: PetState, event: PetEvent): PetState {
        val override = event.stateOverride ?: return current
        if (current == PetState.SLEEPING && event.kind.name != "SLEEP_TICKLE") {
            return current
        }
        return override
    }
}
