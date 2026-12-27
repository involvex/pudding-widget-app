package com.involvex.widget.templates

import android.content.Context
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.involvex.pet.domain.PetState
import com.involvex.pet.domain.PetStateMachine
import com.involvex.widget.engine.ActionKeys
import com.involvex.widget.engine.PetActionCallback
import com.involvex.widget.engine.PetAnimator
import com.involvex.widget.engine.PetAnimator.ReactionKind
import com.involvex.widget.engine.WidgetStateKeys
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Calendar

class PetCompanionWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val petTypeStr = prefs[WidgetStateKeys.PET_TYPE] ?: "PUDDING"
            val stateStr = prefs[WidgetStateKeys.PET_STATE] ?: PetState.IDLE.name
            val petState = try {
                PetState.valueOf(stateStr)
            } catch (e: Exception) {
                PetState.IDLE
            }
            val themeStr = prefs[WidgetStateKeys.WIDGET_THEME] ?: "DARK"

            val sleepModeCustomEnabled = prefs[WidgetStateKeys.SLEEP_MODE_CUSTOM_ENABLED] ?: true
            val sleepStartHour = prefs[WidgetStateKeys.SLEEP_START_HOUR] ?: 23
            val sleepEndHour = prefs[WidgetStateKeys.SLEEP_END_HOUR] ?: 6

            val calendar = Calendar.getInstance()
            val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
            val isSleepingMode = sleepModeCustomEnabled &&
                PetStateMachine.isHourInSleepRange(currentHour, sleepStartHour, sleepEndHour)

            val bgColor = when (themeStr) {
                "AMOLED" -> Color(0xFF000000)
                "FROSTED" -> Color(0xE6232338)
                "LIGHT" -> Color(0xFFFFFFFF)
                else -> Color(0xFF161626)
            }
            val finalBgColor = if (isSleepingMode) Color(0xFF06060B) else bgColor
            val textColor = when (themeStr) {
                "LIGHT" -> Color(0xFF1F2937)
                else -> Color(0xFFE2E8F0)
            }
            val primaryAccent = when (themeStr) {
                "AMOLED" -> Color(0xFFA855F7)
                "LIGHT" -> Color(0xFF4F46E5)
                "FROSTED" -> Color(0xFFD8B4FE)
                else -> Color(0xFF6C63FF)
            }
            val secondaryAccent = when (themeStr) {
                "AMOLED" -> Color(0xFF00E5FF)
                "LIGHT" -> Color(0xFF0EA5E9)
                "FROSTED" -> Color(0xFF818CF8)
                else -> Color(0xFF00B4D8)
            }

            val lastActionType = prefs[WidgetStateKeys.LAST_ACTION_TYPE] ?: ""
            val lastActionTime = prefs[WidgetStateKeys.LAST_ACTION_TIME] ?: 0L
            val isRecentlyInteracted = (System.currentTimeMillis() - lastActionTime) < 15_000L
            val currentLevel = prefs[WidgetStateKeys.PET_LEVEL] ?: 3

            val reactionKind = ReactionKind.fromKey(prefs[WidgetStateKeys.REACTION_KIND])
            val reactionStartTime = prefs[WidgetStateKeys.REACTION_START_TIME] ?: 0L

            val eventKind = prefs[WidgetStateKeys.EVENT_KIND]
            val eventActiveUntil = prefs[WidgetStateKeys.EVENT_ACTIVE_UNTIL] ?: 0L
            val eventPayload = prefs[WidgetStateKeys.EVENT_PAYLOAD]

            val now = System.currentTimeMillis()

            // Animation ticker — forces recomposition of the sprite at the
            // appropriate cadence (faster during reactions, slower while idle).
            val tickerMs = when {
                reactionKind != null && (now - reactionStartTime) in 0..PetAnimator.ACTION_DURATION_MS ->
                    PetAnimator.ACTION_FRAME_MS
                isSleepingMode -> PetAnimator.SLEEP_Z_FRAME_MS
                else -> PetAnimator.IDLE_FRAME_MS
            }
            var tick by remember { mutableStateOf(0) }
            LaunchedEffect(Unit) {
                while (true) {
                    delay(tickerMs)
                    tick += 1
                }
            }

            val displayNow = remember(tick) { System.currentTimeMillis() }
            val displaySprite = PetAnimator.currentSprite(
                petType = petTypeStr,
                state = petState,
                reactionKind = reactionKind,
                reactionStartTime = reactionStartTime,
                now = displayNow,
            )

            val showEventBanner = eventKind != null &&
                eventKind.isNotEmpty() &&
                eventKind != "NOTHING" &&
                eventActiveUntil > 0L &&
                displayNow <= eventActiveUntil + PetAnimator.EVENT_BANNER_GUARD_MS
            val bannerMessage = if (showEventBanner) {
                PetAnimator.bannerMessage(eventKind, eventPayload)
            } else ""

            // Cooldown remaining (seconds) per action. 0 = ready.
            fun cdSeconds(key: Preferences.Key<Long>): Int {
                val until = prefs[key] ?: 0L
                val diff = (until - displayNow) / 1000L
                return if (diff > 0) diff.toInt() else 0
            }
            val feedCd = cdSeconds(WidgetStateKeys.COOLDOWN_UNTIL_FEED)
            val petCd = cdSeconds(WidgetStateKeys.COOLDOWN_UNTIL_PET)
            val trickCd = cdSeconds(WidgetStateKeys.COOLDOWN_UNTIL_TRICK)
            val cleanCd = cdSeconds(WidgetStateKeys.COOLDOWN_UNTIL_CLEAN)

            val petEmoji = if (isRecentlyInteracted) {
                if (lastActionType == "feed") "\uD83D\uDE0B" else "\uD83D\uDE0D"
            } else {
                when (petState) {
                    PetState.IDLE -> "\uD83D\uDE0A"
                    PetState.HAPPY -> "\uD83D\uDE0A"
                    PetState.HUNGRY -> "\uD83C\uDF55"
                    PetState.SLEEPING -> "\uD83D\uDCA4"
                    PetState.BORED -> "\uD83E\uDD2A"
                    PetState.SICK -> "\uD83E\uDD12"
                    PetState.WORRIED -> "\uD83D\uDE1F"
                }
            }

            val baseEmoji = when (petTypeStr) {
                "PUDDING" -> "\uD83D\uDC7B"
                "COCO" -> "\uD83D\uDC36"
                "MIMI" -> "\uD83D\uDC31"
                "BYTE" -> "\uD83E\uDD16"
                else -> "\uD83D\uDC7B"
            }

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(finalBgColor)
                    .padding(8.dp)
                    .clickable(
                        actionRunCallback<PetActionCallback>(
                            actionParametersOf(ActionKeys.ACTION_TYPE_KEY to "click")
                        )
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isSleepingMode) {
                    val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
                    val currentTimeStr = timeFormat.format(calendar.time)
                    val dateFormat = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
                    val currentDateStr = dateFormat.format(calendar.time)
                    val zFrame = PetAnimator.sleepZFrame(displayNow)

                    Spacer(modifier = GlanceModifier.height(2.dp))
                    Text(
                        text = "\uD83D\uDCA4 QUIET SLEEP MODE",
                        style = TextStyle(
                            color = ColorProvider(textColor.copy(alpha = 0.5f)),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        ),
                    )
                    Spacer(modifier = GlanceModifier.height(6.dp))
                    Text(
                        text = currentTimeStr,
                        style = TextStyle(
                            color = ColorProvider(primaryAccent),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        ),
                    )
                    Text(
                        text = currentDateStr,
                        style = TextStyle(
                            color = ColorProvider(textColor.copy(alpha = 0.6f)),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                        ),
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = baseEmoji,
                            style = TextStyle(fontSize = 22.sp),
                        )
                        Spacer(modifier = GlanceModifier.width(4.dp))
                        Text(
                            text = zFrame.text,
                            style = TextStyle(
                                color = ColorProvider(secondaryAccent),
                                fontSize = zFrame.fontSp.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                } else {
                    // Top row: pet emoji + level (or event banner)
                    if (showEventBanner) {
                        Text(
                            text = bannerMessage,
                            style = TextStyle(
                                color = ColorProvider(primaryAccent),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            ),
                            modifier = GlanceModifier.fillMaxWidth(),
                        )
                    } else {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.End,
                        ) {
                            Text(
                                text = "$petEmoji Lvl $currentLevel",
                                style = TextStyle(
                                    color = ColorProvider(textColor.copy(alpha = 0.7f)),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }

                    Spacer(modifier = GlanceModifier.height(4.dp))

                    // Animated pet sprite — swaps the emoji string on each tick
                    Text(
                        text = displaySprite,
                        style = TextStyle(
                            fontSize = 44.sp,
                            textAlign = TextAlign.Center,
                        ),
                    )

                    Spacer(modifier = GlanceModifier.height(2.dp))

                    val statusLine = when {
                        showEventBanner -> bannerMessage
                        isRecentlyInteracted -> when (lastActionType) {
                            "feed" -> "Yum! Fed (+10 XP)"
                            "pet" -> "Loved! Pet (+5 XP)"
                            "trick" -> "Trick! (+25 XP)"
                            "clean" -> "All clean! (+3 XP)"
                            "wake" -> "Good morning!"
                            else -> petTypeStr
                        }
                        else -> petTypeStr
                    }
                    Text(
                        text = statusLine,
                        style = TextStyle(
                            color = ColorProvider(
                                if (isRecentlyInteracted || showEventBanner) primaryAccent else textColor
                            ),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )

                    Spacer(modifier = GlanceModifier.height(8.dp))

                    // Action row 1: Feed / Pet
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Button(
                            text = if (feedCd > 0) "Feed (${feedCd}s)" else "Feed",
                            onClick = actionRunCallback<PetActionCallback>(
                                actionParametersOf(ActionKeys.ACTION_TYPE_KEY to "feed")
                            ),
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = ColorProvider(primaryAccent),
                                contentColor = ColorProvider(Color.White),
                            ),
                        )
                        Spacer(modifier = GlanceModifier.size(8.dp))
                        Button(
                            text = if (petCd > 0) "Pet (${petCd}s)" else "Pet",
                            onClick = actionRunCallback<PetActionCallback>(
                                actionParametersOf(ActionKeys.ACTION_TYPE_KEY to "pet")
                            ),
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = ColorProvider(secondaryAccent),
                                contentColor = ColorProvider(Color.White),
                            ),
                        )
                    }

                    Spacer(modifier = GlanceModifier.height(4.dp))

                    // Action row 2: Trick always; Clean (SICK) / Wake (SLEEPING) when relevant
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Button(
                            text = if (trickCd > 0) "Trick (${trickCd}s)" else "Trick",
                            onClick = actionRunCallback<PetActionCallback>(
                                actionParametersOf(ActionKeys.ACTION_TYPE_KEY to "trick")
                            ),
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = ColorProvider(Color(0xFFFFD166)),
                                contentColor = ColorProvider(Color(0xFF1F2937)),
                            ),
                        )
                        if (petState == PetState.SICK) {
                            Spacer(modifier = GlanceModifier.size(8.dp))
                            Button(
                                text = if (cleanCd > 0) "Clean (${cleanCd}s)" else "Clean",
                                onClick = actionRunCallback<PetActionCallback>(
                                    actionParametersOf(ActionKeys.ACTION_TYPE_KEY to "clean")
                                ),
                                colors = ButtonDefaults.buttonColors(
                                    backgroundColor = ColorProvider(Color(0xFF06D6A0)),
                                    contentColor = ColorProvider(Color.White),
                                ),
                            )
                        }
                        if (petState == PetState.SLEEPING) {
                            Spacer(modifier = GlanceModifier.size(8.dp))
                            Button(
                                text = "Wake",
                                onClick = actionRunCallback<PetActionCallback>(
                                    actionParametersOf(ActionKeys.ACTION_TYPE_KEY to "wake")
                                ),
                                colors = ButtonDefaults.buttonColors(
                                    backgroundColor = ColorProvider(Color(0xFFFFB4A2)),
                                    contentColor = ColorProvider(Color(0xFF1F2937)),
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}
