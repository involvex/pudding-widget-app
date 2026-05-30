package com.example.widget.engine

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import com.example.pet.domain.PetState
import com.example.pet.domain.PetStateMachine
import com.example.pet.domain.PetTrigger
import com.example.widget.templates.PetCompanionWidget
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
            
            if (actionType == "feed") {
                prefs[WidgetStateKeys.LAST_FED_AT] = currentTime
            }
        }
        
        PetCompanionWidget().update(context, glanceId)
    }
}

object ActionKeys {
    val ACTION_TYPE_KEY = ActionParameters.Key<String>("action_type")
}
