package com.involvex.pet.domain

import com.involvex.widget.engine.PetEvent
import com.involvex.widget.engine.PetEventKind
import org.junit.Assert.assertEquals
import org.junit.Test

class PetStateMachineTest {

    @Test
    fun applyRandomEvent_returnsCurrentWhenOverrideIsNull() {
        val event = PetEvent(PetEventKind.TREAT_FOUND, 5000L, xpDelta = 5, stateOverride = null, message = "")
        assertEquals(PetState.IDLE, PetStateMachine.applyRandomEvent(PetState.IDLE, event))
    }

    @Test
    fun applyRandomEvent_appliesStateOverride() {
        val event = PetEvent(PetEventKind.SUNNY_BREAK, 5000L, xpDelta = 0, stateOverride = PetState.HAPPY, message = "")
        assertEquals(PetState.HAPPY, PetStateMachine.applyRandomEvent(PetState.IDLE, event))
    }

    @Test
    fun applyRandomEvent_keepsSleepingForNonSleepEvents() {
        val event = PetEvent(PetEventKind.RAIN_STORM, 5000L, xpDelta = 0, stateOverride = PetState.WORRIED, message = "")
        assertEquals(PetState.SLEEPING, PetStateMachine.applyRandomEvent(PetState.SLEEPING, event))
    }

    @Test
    fun applyRandomEvent_allowsSleepTickle() {
        val event = PetEvent(PetEventKind.SLEEP_TICKLE, 4000L, xpDelta = 0, stateOverride = null, message = "")
        // null override => no state change
        assertEquals(PetState.SLEEPING, PetStateMachine.applyRandomEvent(PetState.SLEEPING, event))
    }

    @Test
    fun nextState_feedOrPetTransitionsToHappy() {
        assertEquals(PetState.HAPPY, PetStateMachine.nextState(PetState.IDLE, PetTrigger.FEED, 0))
        assertEquals(PetState.HAPPY, PetStateMachine.nextState(PetState.IDLE, PetTrigger.PET, 0))
    }

    @Test
    fun nextState_decayReturnsSickAfterLongIdle() {
        assertEquals(PetState.SICK, PetStateMachine.nextState(PetState.IDLE, null, 72))
        assertEquals(PetState.SICK, PetStateMachine.nextState(PetState.IDLE, null, 12))
        assertEquals(PetState.BORED, PetStateMachine.nextState(PetState.IDLE, null, 6))
        assertEquals(PetState.HUNGRY, PetStateMachine.nextState(PetState.IDLE, null, 2))
    }
}
