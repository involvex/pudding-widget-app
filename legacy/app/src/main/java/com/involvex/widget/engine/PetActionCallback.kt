package com.involvex.widget.engine

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import com.involvex.pet.domain.PetState
import com.involvex.pet.domain.PetStateMachine
import com.involvex.pet.domain.PetTrigger
import com.involvex.widget.engine.PetAnimator.ReactionKind
import com.involvex.widget.templates.PetCompanionWidget

class PetActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val actionType = parameters[ActionKeys.ACTION_TYPE_KEY] ?: return
        val now = System.currentTimeMillis()

        updateAppWidgetState(context, glanceId) { prefs ->
            val currentStateStr = prefs[WidgetStateKeys.PET_STATE] ?: PetState.IDLE.name
            val currentState = try {
                PetState.valueOf(currentStateStr)
            } catch (e: Exception) {
                PetState.IDLE
            }

            var level = prefs[WidgetStateKeys.PET_LEVEL] ?: 3
            var xp = prefs[WidgetStateKeys.PET_XP] ?: 210
            var hunger = prefs[WidgetStateKeys.PET_HUNGER] ?: 32

            val resolvedAction: String = when (actionType) {
                "feed", "pet", "trick", "clean", "wake" -> actionType
                "click" -> resolveClick(prefs, now)
                else -> ""
            }

            if (resolvedAction.isEmpty()) {
                prefs[WidgetStateKeys.LAST_INTERACTION_AT] = now
                prefs[WidgetStateKeys.LAST_ACTION_TYPE] = actionType
                prefs[WidgetStateKeys.LAST_ACTION_TIME] = now
                return@updateAppWidgetState
            }

            val cdKey = cooldownKeyFor(resolvedAction)
            if (cdKey != null) {
                val cdUntil = prefs[cdKey] ?: 0L
                if (now < cdUntil) {
                    prefs[WidgetStateKeys.LAST_INTERACTION_AT] = now
                    prefs[WidgetStateKeys.LAST_ACTION_TYPE] = actionType
                    prefs[WidgetStateKeys.LAST_ACTION_TIME] = now
                    return@updateAppWidgetState
                }
            }

            val trigger: PetTrigger? = when (resolvedAction) {
                "feed" -> PetTrigger.FEED
                "pet" -> PetTrigger.PET
                "wake" -> PetTrigger.WAKE_UP
                else -> null
            }
            val newState = PetStateMachine.nextState(currentState, trigger, 0)
            prefs[WidgetStateKeys.PET_STATE] = newState.name
            prefs[WidgetStateKeys.LAST_INTERACTION_AT] = now
            prefs[WidgetStateKeys.LAST_ACTION_TYPE] = resolvedAction
            prefs[WidgetStateKeys.LAST_ACTION_TIME] = now
            prefs[WidgetStateKeys.LAST_ANIMATION_TIME] = now

            val reaction = ReactionKind.fromKey(resolvedAction)
            if (reaction != null) {
                prefs[WidgetStateKeys.REACTION_KIND] = reaction.key
                prefs[WidgetStateKeys.REACTION_START_TIME] = now
            }

            when (resolvedAction) {
                "feed" -> {
                    prefs[WidgetStateKeys.LAST_FED_AT] = now
                    hunger = (hunger - 8).coerceAtLeast(0)
                    xp += 10
                    prefs[WidgetStateKeys.COOLDOWN_UNTIL_FEED] = now + FEED_COOLDOWN_MS
                    prefs[WidgetStateKeys.FEED_ANIMATION_ACTIVE] = true
                    prefs[WidgetStateKeys.FEED_ANIMATION_START_TIME] = now
                }
                "pet" -> {
                    xp += 5
                    prefs[WidgetStateKeys.COOLDOWN_UNTIL_PET] = now + PET_COOLDOWN_MS
                    prefs[WidgetStateKeys.PET_ANIMATION_ACTIVE] = true
                    prefs[WidgetStateKeys.PET_ANIMATION_START_TIME] = now
                }
                "trick" -> {
                    xp += 25
                    prefs[WidgetStateKeys.COOLDOWN_UNTIL_TRICK] = now + TRICK_COOLDOWN_MS
                }
                "clean" -> {
                    xp += 3
                    if (newState == PetState.SICK) {
                        prefs[WidgetStateKeys.PET_STATE] = PetState.IDLE.name
                    }
                    prefs[WidgetStateKeys.COOLDOWN_UNTIL_CLEAN] = now + CLEAN_COOLDOWN_MS
                }
                "wake" -> {
                    xp += 1
                    if (currentState == PetState.SLEEPING) {
                        prefs[WidgetStateKeys.PET_STATE] = PetState.IDLE.name
                    }
                }
            }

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

    private fun resolveClick(prefs: MutablePreferences, now: Long): String {
        val lastClickAt = prefs[WidgetStateKeys.LAST_CLICK_AT] ?: 0L
        val count = prefs[WidgetStateKeys.CLICK_COUNT] ?: 0
        val within = now - lastClickAt <= CLICK_WINDOW_MS
        val nextCount = if (within) count + 1 else 1
        prefs[WidgetStateKeys.LAST_CLICK_AT] = now
        prefs[WidgetStateKeys.CLICK_COUNT] = nextCount
        return if (nextCount >= 3) {
            prefs[WidgetStateKeys.CLICK_COUNT] = 0
            "trick"
        } else {
            "pet"
        }
    }

    private fun cooldownKeyFor(action: String): Preferences.Key<Long>? = when (action) {
        "feed" -> WidgetStateKeys.COOLDOWN_UNTIL_FEED
        "pet" -> WidgetStateKeys.COOLDOWN_UNTIL_PET
        "trick" -> WidgetStateKeys.COOLDOWN_UNTIL_TRICK
        "clean" -> WidgetStateKeys.COOLDOWN_UNTIL_CLEAN
        else -> null
    }

    companion object {
        const val FEED_COOLDOWN_MS: Long = 30_000L
        const val PET_COOLDOWN_MS: Long = 5_000L
        const val TRICK_COOLDOWN_MS: Long = 5 * 60_000L
        const val CLEAN_COOLDOWN_MS: Long = 60 * 60_000L
        const val CLICK_WINDOW_MS: Long = 2_000L
    }
}

object ActionKeys {
    val ACTION_TYPE_KEY = ActionParameters.Key<String>("action_type")
}

