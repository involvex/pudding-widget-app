package com.example.widget.engine

import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey

object WidgetStateKeys {
    val WIDGET_PET_ID = stringPreferencesKey("pet_id")
    val WIDGET_TEMPLATE = stringPreferencesKey("template")
    val WIDGET_MODULES = stringSetPreferencesKey("modules")
    val WIDGET_THEME = stringPreferencesKey("theme")
    val PET_STATE = stringPreferencesKey("pet_state")
    val LAST_FED_AT = longPreferencesKey("last_fed_at")
    val LAST_INTERACTION_AT = longPreferencesKey("last_interaction_at")
}
