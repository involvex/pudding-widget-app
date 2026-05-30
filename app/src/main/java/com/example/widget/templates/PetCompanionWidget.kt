package com.example.widget.templates

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.text.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.Preferences
import androidx.glance.currentState
import androidx.glance.text.TextAlign
import androidx.glance.unit.ColorProvider
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.action.actionParametersOf
import com.example.pet.domain.PetState
import com.example.widget.engine.ActionKeys
import com.example.widget.engine.PetActionCallback
import com.example.widget.engine.WidgetStateKeys

class PetCompanionWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val stateStr = prefs[WidgetStateKeys.PET_STATE] ?: PetState.IDLE.name
            val petState = PetState.valueOf(stateStr)

            val petEmoji = when (petState) {
                PetState.IDLE -> "😌"
                PetState.HAPPY -> "🎉"
                PetState.HUNGRY -> "🍕"
                PetState.SLEEPING -> "💤"
                PetState.BORED -> "😑"
                PetState.SICK -> "😷"
                PetState.WORRIED -> "😰"
            }
            
            val spriteEmoji = when (petState) {
                PetState.SLEEPING -> "🪨" // Ghost-cat blob sleeping
                else -> "👻" // Ghost-cat blob
            }

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(Color(0xFF1A1A2E))
                    .padding(8.dp)
                    .clickable(actionRunCallback<PetActionCallback>(actionParametersOf(ActionKeys.ACTION_TYPE_KEY to "pet"))),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = petEmoji,
                        style = TextStyle(fontSize = androidx.compose.ui.unit.TextUnit(16f, androidx.compose.ui.unit.TextUnitType.Sp))
                    )
                }
                
                Spacer(modifier = GlanceModifier.height(8.dp))
                
                Text(
                    text = spriteEmoji,
                    style = TextStyle(
                        fontSize = androidx.compose.ui.unit.TextUnit(48f, androidx.compose.ui.unit.TextUnitType.Sp),
                        textAlign = TextAlign.Center
                    )
                )

                Spacer(modifier = GlanceModifier.height(16.dp))

                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        text = "Feed",
                        onClick = actionRunCallback<PetActionCallback>(actionParametersOf(ActionKeys.ACTION_TYPE_KEY to "feed")),
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = ColorProvider(Color(0xFF6C63FF)),
                            contentColor = ColorProvider(Color.White)
                        )
                    )
                    Spacer(modifier = GlanceModifier.size(8.dp))
                    Button(
                        text = "Play",
                        onClick = actionRunCallback<PetActionCallback>(actionParametersOf(ActionKeys.ACTION_TYPE_KEY to "pet")),
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = ColorProvider(Color(0xFF00B4D8)),
                            contentColor = ColorProvider(Color.White)
                        )
                    )
                }
            }
        }
    }
}
