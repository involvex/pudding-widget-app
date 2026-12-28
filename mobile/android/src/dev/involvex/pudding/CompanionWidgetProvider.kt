package dev.involvex.pudding

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import dev.rune.RuneActivity
import java.io.File
import org.json.JSONObject

class CompanionWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val glance = glance(context)
        val drawable = drawableId(glance.companion, glance.pose)
        val bg = backgroundId(glance.background)
        val (timeColor, mutedColor) = textColors(glance.background)

        val openIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("pudding://studio"),
            context,
            RuneActivity::class.java,
        )
        val pending = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_companion)
            views.setInt(R.id.widget_root, "setBackgroundResource", bg)
            views.setImageViewResource(R.id.widget_pet, drawable)
            views.setTextViewText(R.id.widget_headline, glance.headline)
            views.setTextViewText(
                R.id.widget_meta,
                "Level ${glance.level}  ·  hunger ${glance.hunger}",
            )
            views.setTextColor(R.id.widget_time, timeColor)
            views.setTextColor(R.id.widget_date, mutedColor)
            views.setTextColor(R.id.widget_headline, timeColor)
            views.setTextColor(R.id.widget_meta, mutedColor)
            views.setInt(R.id.widget_pet, "setAlpha", if (glance.sleeping) 190 else 255)
            val clockVisibility = if (glance.showClock) View.VISIBLE else View.GONE
            views.setViewVisibility(R.id.widget_time, clockVisibility)
            views.setViewVisibility(R.id.widget_date, clockVisibility)
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            manager.updateAppWidget(id, views)
        }
    }

    private fun glance(context: Context): WidgetGlance.Glance {
        val save = File(context.filesDir, "companion.json")
        val saveJson = runCatching { JSONObject(save.readText()) }.getOrNull()
        if (saveJson != null) {
            return WidgetGlance.fromSave(
                saveJson,
                System.currentTimeMillis() / 1000L,
                WidgetGlance.localHour(),
            )
        }
        val snapshot = File(context.filesDir, "widget_snapshot.json")
        val json = runCatching { JSONObject(snapshot.readText()) }.getOrNull()
        return WidgetGlance.fromSnapshot(json)
    }

    private fun backgroundId(background: String): Int {
        return when (background) {
            "solid" -> R.drawable.widget_background
            "clear" -> R.drawable.widget_background_clear
            else -> R.drawable.widget_background_soft
        }
    }

    private fun textColors(background: String): Pair<Int, Int> {
        return if (background == "clear") {
            Color.parseColor("#FFF8EE") to Color.parseColor("#F0E2CC")
        } else {
            Color.parseColor("#3A2A24") to Color.parseColor("#6B5348")
        }
    }

    private fun drawableId(companion: String, pose: String): Int {
        val kind = when (companion) {
            "biscuit" -> "biscuit"
            "momo" -> "momo"
            "byte" -> "byte"
            else -> "pudding"
        }
        val look = when (pose) {
            "look" -> "look"
            "happy" -> "happy"
            "sleep" -> "sleep"
            "eat" -> "eat"
            "hungry" -> "hungry"
            else -> "idle"
        }
        return when ("${kind}_$look") {
            "pudding_look" -> R.drawable.pudding_look
            "pudding_happy" -> R.drawable.pudding_happy
            "pudding_sleep" -> R.drawable.pudding_sleep
            "pudding_eat" -> R.drawable.pudding_eat
            "pudding_hungry" -> R.drawable.pudding_hungry
            "biscuit_idle" -> R.drawable.biscuit_idle
            "biscuit_look" -> R.drawable.biscuit_look
            "biscuit_happy" -> R.drawable.biscuit_happy
            "biscuit_sleep" -> R.drawable.biscuit_sleep
            "biscuit_eat" -> R.drawable.biscuit_eat
            "biscuit_hungry" -> R.drawable.biscuit_hungry
            "momo_idle" -> R.drawable.momo_idle
            "momo_look" -> R.drawable.momo_look
            "momo_happy" -> R.drawable.momo_happy
            "momo_sleep" -> R.drawable.momo_sleep
            "momo_eat" -> R.drawable.momo_eat
            "momo_hungry" -> R.drawable.momo_hungry
            "byte_idle" -> R.drawable.byte_idle
            "byte_look" -> R.drawable.byte_look
            "byte_happy" -> R.drawable.byte_happy
            "byte_sleep" -> R.drawable.byte_sleep
            "byte_eat" -> R.drawable.byte_eat
            "byte_hungry" -> R.drawable.byte_hungry
            else -> R.drawable.pudding_idle
        }
    }
}
