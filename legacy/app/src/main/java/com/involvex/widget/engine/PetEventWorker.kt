package com.involvex.widget.engine

import android.content.Context
import android.os.BatteryManager
import androidx.datastore.preferences.core.edit
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.involvex.pet.domain.PetState
import com.involvex.pet.domain.PetStateMachine
import com.involvex.widget.templates.PetCompanionWidget
import kotlin.random.Random

class PetEventWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val manager = GlanceAppWidgetManager(context)
        val glanceIds = manager.getGlanceIds(PetCompanionWidget::class.java)
        if (glanceIds.isEmpty()) return Result.success()

        val batteryLevel = readBatteryLevel(context)
        val isSleeping = false // best-effort: widget itself enforces sleep visuals

        for (glanceId in glanceIds) {
            updateAppWidgetState(context, glanceId) { prefs ->
                val now = System.currentTimeMillis()
                val lastEventAt = prefs[WidgetStateKeys.LAST_ANIMATION_TIME] ?: 0L
                val currentStateStr = prefs[WidgetStateKeys.PET_STATE] ?: PetState.IDLE.name
                val currentState = try {
                    PetState.valueOf(currentStateStr)
                } catch (e: Exception) {
                    PetState.IDLE
                }

                val rand = Random(now)
                val event = PetRandomEvents.next(
                    rand = rand,
                    lastEventAt = lastEventAt,
                    isSleeping = isSleeping || currentState == PetState.SLEEPING,
                    now = now,
                )

                if (event == null) {
                    prefs[WidgetStateKeys.LAST_ANIMATION_TIME] = now
                    return@updateAppWidgetState
                }

                val newState = PetStateMachine.applyRandomEvent(currentState, event)
                prefs[WidgetStateKeys.PET_STATE] = newState.name
                prefs[WidgetStateKeys.EVENT_KIND] = event.kind.name
                prefs[WidgetStateKeys.EVENT_ACTIVE_UNTIL] = event.activeUntil
                prefs[WidgetStateKeys.EVENT_PAYLOAD] = event.payload ?: ""

                if (event.xpDelta != 0) {
                    val level = prefs[WidgetStateKeys.PET_LEVEL] ?: 3
                    var xp = (prefs[WidgetStateKeys.PET_XP] ?: 0) + event.xpDelta
                    var lvl = level
                    while (xp >= lvl * 100) {
                        xp -= lvl * 100
                        lvl += 1
                    }
                    prefs[WidgetStateKeys.PET_LEVEL] = lvl
                    prefs[WidgetStateKeys.PET_XP] = xp
                }

                prefs[WidgetStateKeys.LAST_ANIMATION_TIME] = now
            }
        }

        PetCompanionWidget().updateAll(context)
        return Result.success()
    }

    private fun readBatteryLevel(context: Context): Int {
        return try {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 100
        } catch (e: Exception) {
            100
        }
    }
}
