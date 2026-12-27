package dev.involvex.pudding

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import dev.rune.RuneActivity
import java.io.File
import org.json.JSONObject

class CompanionWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val snapshot = File(context.filesDir, "widget_snapshot.json")
        val json = runCatching { JSONObject(snapshot.readText()) }.getOrNull()
        val companion = json?.optString("companion", "pudding") ?: "pudding"
        val pose = json?.optString("pose", "idle") ?: "idle"
        val headline = json?.optString("headline", "Pudding is resting") ?: "Pudding is resting"
        val sleeping = json?.optBoolean("sleeping", false) ?: false
        val level = json?.optInt("level", 1) ?: 1
        val hunger = json?.optInt("hunger", 28) ?: 28
        val background = json?.optString("widget_background", "soft") ?: "soft"
        val showClock = json?.optBoolean("widget_clock", true) ?: true
        val drawable = drawableId(companion, pose)
        val bg = backgroundId(background)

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
            views.setTextViewText(R.id.widget_headline, headline)
            views.setTextViewText(R.id.widget_meta, "Level $level  ·  hunger $hunger")
            views.setInt(R.id.widget_pet, "setAlpha", if (sleeping) 190 else 255)
            val clockVisibility = if (showClock) View.VISIBLE else View.GONE
            views.setViewVisibility(R.id.widget_time, clockVisibility)
            views.setViewVisibility(R.id.widget_date, clockVisibility)
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            manager.updateAppWidget(id, views)
        }
    }

    private fun backgroundId(background: String): Int {
        return when (background) {
            "solid" -> R.drawable.widget_background
            "clear" -> R.drawable.widget_background_clear
            else -> R.drawable.widget_background_soft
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
            else -> "idle"
        }
        return when ("${kind}_$look") {
            "pudding_look" -> R.drawable.pudding_look
            "pudding_happy" -> R.drawable.pudding_happy
            "pudding_sleep" -> R.drawable.pudding_sleep
            "pudding_eat" -> R.drawable.pudding_eat
            "biscuit_idle" -> R.drawable.biscuit_idle
            "biscuit_look" -> R.drawable.biscuit_look
            "biscuit_happy" -> R.drawable.biscuit_happy
            "biscuit_sleep" -> R.drawable.biscuit_sleep
            "biscuit_eat" -> R.drawable.biscuit_eat
            "momo_idle" -> R.drawable.momo_idle
            "momo_look" -> R.drawable.momo_look
            "momo_happy" -> R.drawable.momo_happy
            "momo_sleep" -> R.drawable.momo_sleep
            "momo_eat" -> R.drawable.momo_eat
            "byte_idle" -> R.drawable.byte_idle
            "byte_look" -> R.drawable.byte_look
            "byte_happy" -> R.drawable.byte_happy
            "byte_sleep" -> R.drawable.byte_sleep
            "byte_eat" -> R.drawable.byte_eat
            else -> R.drawable.pudding_idle
        }
    }
}
