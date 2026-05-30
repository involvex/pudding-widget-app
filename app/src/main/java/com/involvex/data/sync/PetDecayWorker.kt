package com.involvex.data.sync

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.involvex.pet.domain.PetState
import com.involvex.pet.domain.PetStateMachine
import com.involvex.widget.engine.WidgetStateKeys
import com.involvex.widget.templates.PetCompanionWidget
import java.util.concurrent.TimeUnit

class PetDecayWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val manager = GlanceAppWidgetManager(context)
        val glanceIds = manager.getGlanceIds(PetCompanionWidget::class.java)
        
        for (glanceId in glanceIds) {
            updateAppWidgetState(context, glanceId) { prefs ->
                val currentStateStr = prefs[WidgetStateKeys.PET_STATE] ?: PetState.IDLE.name
                val currentState = try { PetState.valueOf(currentStateStr) } catch (e: Exception) { PetState.IDLE }
                
                val lastInteractionAt = prefs[WidgetStateKeys.LAST_INTERACTION_AT] ?: System.currentTimeMillis()
                val hoursIdle = TimeUnit.MILLISECONDS.toHours(System.currentTimeMillis() - lastInteractionAt).toInt()
                
                val newState = PetStateMachine.nextState(currentState, null, hoursIdle)
                prefs[WidgetStateKeys.PET_STATE] = newState.name
            }
        }
        
        PetCompanionWidget().updateAll(context)
        
        return Result.success()
    }
}
