package com.involvex.widget.templates

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.involvex.pet.domain.PetState
import com.involvex.pet.domain.PetStateMachine
import com.involvex.widget.engine.ActionKeys
import com.involvex.widget.engine.PetActionCallback
import com.involvex.widget.engine.WidgetStateKeys
import java.text.SimpleDateFormat
import java.util.*

class PetCompanionWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val petTypeStr = prefs[WidgetStateKeys.PET_TYPE] ?: "PUDDING"
            val stateStr = prefs[WidgetStateKeys.PET_STATE] ?: PetState.IDLE.name
            val petState = try { PetState.valueOf(stateStr) } catch (e: Exception) { PetState.IDLE }
            val themeStr = prefs[WidgetStateKeys.WIDGET_THEME] ?: "DARK"

            // Sleep Mode Settings
            val sleepModeCustomEnabled = prefs[WidgetStateKeys.SLEEP_MODE_CUSTOM_ENABLED] ?: true
            val sleepStartHour = prefs[WidgetStateKeys.SLEEP_START_HOUR] ?: 23
            val sleepEndHour = prefs[WidgetStateKeys.SLEEP_END_HOUR] ?: 6

            val calendar = Calendar.getInstance()
            val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
            val isSleepingMode = sleepModeCustomEnabled && PetStateMachine.isHourInSleepRange(currentHour, sleepStartHour, sleepEndHour)

            // Dynamic Widget Theme Colors
            val bgColor = when (themeStr) {
                "AMOLED" -> Color(0xFF000000)
                "FROSTED" -> Color(0xE6232338) // Translucent deep frosted purple
                "LIGHT" -> Color(0xFFFFFFFF)
                else -> Color(0xFF161626) // Default DARK
            }

            val finalBgColor = if (isSleepingMode) Color(0xFF06060B) else bgColor

            val textColor = when (themeStr) {
                "LIGHT" -> Color(0xFF1F2937)
                else -> Color(0xFFE2E8F0)
            }

            val primaryAccent = when (themeStr) {
                "AMOLED" -> Color(0xFFA855F7) // Bright neon purple
                "LIGHT" -> Color(0xFF4F46E5) // Indigo
                "FROSTED" -> Color(0xFFD8B4FE) // Orchid frost
                else -> Color(0xFF6C63FF) // Classic purple
            }

            val secondaryAccent = when (themeStr) {
                "AMOLED" -> Color(0xFF00E5FF) // Neon Cyan
                "LIGHT" -> Color(0xFF0EA5E9) // Sky Blue
                "FROSTED" -> Color(0xFF818CF8) // Warm iris
                else -> Color(0xFF00B4D8) // Ocean blue
            }

            val lastActionType = prefs[WidgetStateKeys.LAST_ACTION_TYPE] ?: ""
            val lastActionTime = prefs[WidgetStateKeys.LAST_ACTION_TIME] ?: 0L
            val isRecentlyInteracted = (System.currentTimeMillis() - lastActionTime) < 15000L
            val currentLevel = prefs[WidgetStateKeys.PET_LEVEL] ?: 3

            val petEmoji = if (isRecentlyInteracted) {
                if (lastActionType == "feed") "😋" else "💖"
            } else {
                when (petState) {
                    PetState.IDLE -> "😌"
                    PetState.HAPPY -> "🎉"
                    PetState.HUNGRY -> "🍕"
                    PetState.SLEEPING -> "💤"
                    PetState.BORED -> "😑"
                    PetState.SICK -> "😷"
                    PetState.WORRIED -> "😰"
                }
            }

            val spriteEmoji = if (isRecentlyInteracted) {
                when (petTypeStr) {
                    "PUDDING" -> if (lastActionType == "feed") "👻🥞😋" else "✨👻💖"
                    "COCO" -> if (lastActionType == "feed") "🐶🍖🐾" else "🐾🐶💖"
                    "MIMI" -> if (lastActionType == "feed") "🐱🐟😸" else "😻🐾✨"
                    "BYTE" -> if (lastActionType == "feed") "🤖🔌⚡" else "✨🤖💖"
                    else -> "👻"
                }
            } else {
                when (petTypeStr) {
                    "PUDDING" -> when (petState) {
                        PetState.SLEEPING -> "🪨"
                        PetState.SICK -> "🤢"
                        else -> "👻"
                    }
                    "COCO" -> when (petState) {
                        PetState.SLEEPING -> "💤"
                        PetState.SICK -> "🤕"
                        else -> "🐶"
                    }
                    "MIMI" -> when (petState) {
                        PetState.SLEEPING -> "🐾"
                        PetState.SICK -> "😿"
                        else -> "🐱"
                    }
                    "BYTE" -> when (petState) {
                        PetState.SLEEPING -> "🔌"
                        PetState.SICK -> "⚠️"
                        else -> "🤖"
                    }
                    else -> "👻"
                }
            }

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(finalBgColor)
                    .padding(8.dp)
                    .clickable(actionRunCallback<PetActionCallback>(actionParametersOf(ActionKeys.ACTION_TYPE_KEY to "pet"))),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSleepingMode) {
                    // dim view, static layouts, only clock is essential
                    val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
                    val currentTimeStr = timeFormat.format(calendar.time)
                    val dateFormat = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
                    val currentDateStr = dateFormat.format(calendar.time)

                    Spacer(modifier = GlanceModifier.height(2.dp))
                    Text(
                        text = "💤 QUIET SLEEP MODE",
                        style = TextStyle(
                            color = ColorProvider(textColor.copy(alpha = 0.5f)),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    )
                    Spacer(modifier = GlanceModifier.height(6.dp))
                    Text(
                        text = currentTimeStr,
                        style = TextStyle(
                            color = ColorProvider(primaryAccent),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    )
                    Text(
                        text = currentDateStr,
                        style = TextStyle(
                            color = ColorProvider(textColor.copy(alpha = 0.6f)),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = spriteEmoji,
                            style = TextStyle(fontSize = 22.sp)
                        )
                        Spacer(modifier = GlanceModifier.width(4.dp))
                        Text(
                            text = "zzz",
                            style = TextStyle(
                                color = ColorProvider(secondaryAccent),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                } else {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "$petEmoji Lvl $currentLevel",
                            style = TextStyle(
                                color = ColorProvider(textColor.copy(alpha = 0.7f)),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Spacer(modifier = GlanceModifier.height(4.dp))

                    Text(
                        text = spriteEmoji,
                        style = TextStyle(
                            fontSize = 44.sp,
                            textAlign = TextAlign.Center
                        )
                    )

                    Spacer(modifier = GlanceModifier.height(2.dp))

                    Text(
                        text = if (isRecentlyInteracted) {
                            if (lastActionType == "feed") "Yum! Fed (+10 XP)" else "Loved! Pet (+5 XP)"
                        } else {
                            petTypeStr
                        },
                        style = TextStyle(
                            color = ColorProvider(if (isRecentlyInteracted) primaryAccent else textColor),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )

                    Spacer(modifier = GlanceModifier.height(8.dp))

                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Button(
                            text = "Feed",
                            onClick = actionRunCallback<PetActionCallback>(actionParametersOf(ActionKeys.ACTION_TYPE_KEY to "feed")),
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = ColorProvider(primaryAccent),
                                contentColor = ColorProvider(Color.White)
                            )
                        )
                        Spacer(modifier = GlanceModifier.size(8.dp))
                        Button(
                            text = "Play",
                            onClick = actionRunCallback<PetActionCallback>(actionParametersOf(ActionKeys.ACTION_TYPE_KEY to "pet")),
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = ColorProvider(secondaryAccent),
                                contentColor = ColorProvider(Color.White)
                            )
                        )
                    }
                }
            }
        }
    }
}
