package com.involvex.widget.engine

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import com.involvex.pet.domain.PetState
import com.involvex.pet.domain.PetStateMachine
import com.involvex.pet.domain.PetTrigger
import com.involvex.widget.templates.PetCompanionWidget
import androidx.glance.appwidget.action.actionRunCallback

class PetActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val actionType = parameters[ActionKeys.ACTION_TYPE_KEY] ?: return
        
        updateAppWidgetState(context, glanceId) { prefs ->
            val currentStateStr = prefs[WidgetStateKeys.PET_STATE] ?: PetState.IDLE.name
            val currentState = try { PetState.valueOf(currentStateStr) } catch (e: Exception) { PetState.IDLE }
            
            val trigger = when (actionType) {
                "feed" -> PetTrigger.FEED
                "pet" -> PetTrigger.PET
                else -> null
            }
            
            val newState = PetStateMachine.nextState(currentState, trigger, 0)
            val currentTime = System.currentTimeMillis()
            
            prefs[WidgetStateKeys.PET_STATE] = newState.name
            prefs[WidgetStateKeys.LAST_INTERACTION_AT] = currentTime
            prefs[WidgetStateKeys.LAST_ACTION_TYPE] = actionType
            prefs[WidgetStateKeys.LAST_ACTION_TIME] = currentTime
            
            // Increment/Decrement live stats so the widget is fully active and persistent!
            var level = prefs[WidgetStateKeys.PET_LEVEL] ?: 3
            var xp = prefs[WidgetStateKeys.PET_XP] ?: 210
            var hunger = prefs[WidgetStateKeys.PET_HUNGER] ?: 32
            
            if (actionType == "feed") {
                prefs[WidgetStateKeys.LAST_FED_AT] = currentTime
                hunger = (hunger - 8).coerceAtLeast(0)
                xp += 10
            } else if (actionType == "pet") {
                xp += 5
            }
            
            // Level up checks!
            while (xp >= level * 100) {
                xp -= level * 100
                level += 1
            }
            
            prefs[WidgetStateKeys.PET_LEVEL] = level
            prefs[WidgetStateKeys.PET_XP] = xp
            prefs[WidgetStateKeys.PET_HUNGER] = hunger
        }
        
        PetCompanionWidget().update(context, glanceId)
    }
}

object ActionKeys {
    val ACTION_TYPE_KEY = ActionParameters.Key<String>("action_type")
}
