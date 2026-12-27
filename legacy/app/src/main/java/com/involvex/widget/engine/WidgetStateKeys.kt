package com.involvex.widget.engine

import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey

object WidgetStateKeys {
    val WIDGET_PET_ID = stringPreferencesKey("pet_id")
    val WIDGET_TEMPLATE = stringPreferencesKey("template")
    val WIDGET_MODULES = stringSetPreferencesKey("modules")
    val WIDGET_THEME = stringPreferencesKey("theme")
    val PET_STATE = stringPreferencesKey("pet_state")
    val LAST_FED_AT = longPreferencesKey("last_fed_at")
    val LAST_INTERACTION_AT = longPreferencesKey("last_interaction_at")
    val PET_TYPE = stringPreferencesKey("pet_type")
    val SLEEP_MODE_CUSTOM_ENABLED = booleanPreferencesKey("sleep_mode_custom_enabled")
    val SLEEP_START_HOUR = intPreferencesKey("sleep_start_hour")
    val SLEEP_END_HOUR = intPreferencesKey("sleep_end_hour")
    val PET_LEVEL = intPreferencesKey("pet_level")
    val PET_XP = intPreferencesKey("pet_xp")
    val PET_HUNGER = intPreferencesKey("pet_hunger")
    val PET_ACCESSORY = stringPreferencesKey("pet_accessory")
    val LAST_ACTION_TYPE = stringPreferencesKey("last_action_type")
    val LAST_ACTION_TIME = longPreferencesKey("last_action_time")
    
    // Animation timing keys
    val LAST_ANIMATION_TIME = longPreferencesKey("last_animation_time")
    val FEED_ANIMATION_ACTIVE = booleanPreferencesKey("feed_animation_active")
    val FEED_ANIMATION_START_TIME = longPreferencesKey("feed_animation_start_time")
    val PET_ANIMATION_ACTIVE = booleanPreferencesKey("pet_animation_active")
    val PET_ANIMATION_START_TIME = longPreferencesKey("pet_animation_start_time")

    // Per-action reaction start times (one-shot burst of frames)
    val REACTION_START_TIME = longPreferencesKey("reaction_start_time")
    val REACTION_KIND = stringPreferencesKey("reaction_kind")

    // Random event banner
    val EVENT_KIND = stringPreferencesKey("event_kind")
    val EVENT_ACTIVE_UNTIL = longPreferencesKey("event_active_until")
    val EVENT_PAYLOAD = stringPreferencesKey("event_payload")

    // Per-action cooldowns (epoch ms; 0 = ready)
    val COOLDOWN_UNTIL_FEED = longPreferencesKey("cooldown_until_feed")
    val COOLDOWN_UNTIL_PET = longPreferencesKey("cooldown_until_pet")
    val COOLDOWN_UNTIL_TRICK = longPreferencesKey("cooldown_until_trick")
    val COOLDOWN_UNTIL_CLEAN = longPreferencesKey("cooldown_until_clean")

    // Triple-tap detector on the whole widget
    val CLICK_COUNT = intPreferencesKey("click_count")
    val LAST_CLICK_AT = longPreferencesKey("last_click_at")

    // Frame tick key (forces recomposition of the animator)
    val ANIM_FRAME_INDEX = intPreferencesKey("anim_frame_index")
}
