package dev.involvex.pudding

import org.json.JSONObject
import java.util.Calendar

/**
 * Cold widget glance. Mirrors companion-core hunger/mood rules so
 * APPWIDGET_UPDATE never loads the Rust `.so`.
 */
object WidgetGlance {
    const val HUNGER_PER_HOUR = 4f
    const val HUNGRY_AT = 70
    const val BORED_AFTER_HOURS = 8
    const val HAPPY_HOLD_SECS = 12L

    data class Glance(
        val companion: String,
        val displayName: String,
        val mood: String,
        val pose: String,
        val headline: String,
        val sleeping: Boolean,
        val level: Int,
        val hunger: Int,
        val background: String,
        val showClock: Boolean,
    )

    fun fromSave(json: JSONObject, nowUnix: Long, hour: Int): Glance {
        val companion = json.optJSONObject("companion") ?: JSONObject()
        val settings = json.optJSONObject("settings") ?: JSONObject()
        val kind = companion.optString("kind", settings.optString("companion", "pudding"))
        val displayName = displayName(kind)
        var hunger = companion.optInt("hunger", 28).coerceIn(0, 100)
        val lastTick = companion.optLong("last_tick_unix", 0L)
        val lastCare = companion.optLong("last_care_unix", 0L)
        hunger = advanceHunger(hunger, lastTick, nowUnix)
        val sleepEnabled = settings.optBoolean("sleep_enabled", true)
        val sleepStart = settings.optInt("sleep_start", 23)
        val sleepEnd = settings.optInt("sleep_end", 6)
        val awakeOverride = companion.optBoolean("awake_override", false)
        val mood = mood(
            hunger = hunger,
            lastCare = lastCare,
            nowUnix = nowUnix,
            hour = hour,
            sleepEnabled = sleepEnabled,
            sleepStart = sleepStart,
            sleepEnd = sleepEnd,
            awakeOverride = awakeOverride,
        )
        val sleeping = mood == "sleeping"
        return Glance(
            companion = kindId(kind),
            displayName = displayName,
            mood = mood,
            pose = pose(mood),
            headline = headline(displayName, mood),
            sleeping = sleeping,
            level = companion.optInt("level", 1).coerceAtLeast(1),
            hunger = hunger,
            background = settings.optString("widget_background", "soft"),
            showClock = settings.optBoolean("widget_clock", true),
        )
    }

    fun fromSnapshot(json: JSONObject?): Glance {
        return Glance(
            companion = json?.optString("companion", "pudding") ?: "pudding",
            displayName = json?.optString("display_name", "Pudding") ?: "Pudding",
            mood = json?.optString("mood", "idle") ?: "idle",
            pose = json?.optString("pose", "idle") ?: "idle",
            headline = json?.optString("headline", "Pudding is resting") ?: "Pudding is resting",
            sleeping = json?.optBoolean("sleeping", false) ?: false,
            level = json?.optInt("level", 1) ?: 1,
            hunger = json?.optInt("hunger", 28) ?: 28,
            background = json?.optString("widget_background", "soft") ?: "soft",
            showClock = json?.optBoolean("widget_clock", true) ?: true,
        )
    }

    fun localHour(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)

    fun advanceHunger(hunger: Int, lastTick: Long, now: Long): Int {
        val hunger = hunger.coerceIn(0, 100)
        if (lastTick <= 0L || now <= lastTick || hunger >= 100) {
            return hunger
        }
        // last_tick_unix is the hunger anchor. Live app ticks leave it in place
        // until a hunger point is applied, so the glance uses the same window.
        val elapsed = (now - lastTick).toFloat()
        if (elapsed < 1f) {
            return hunger
        }
        val gain = (elapsed / 3600f) * HUNGER_PER_HOUR
        val next = if (gain >= 1f) {
            (hunger + gain).toInt()
        } else if (elapsed >= 900f) {
            hunger + 1
        } else {
            hunger
        }
        return next.coerceIn(0, 100)
    }

    fun hourInSleep(enabled: Boolean, start: Int, end: Int, hour: Int): Boolean {
        if (!enabled) {
            return false
        }
        val startHour = start.mod(24)
        val endHour = end.mod(24)
        if (startHour == endHour) {
            return false
        }
        return if (startHour < endHour) {
            hour >= startHour && hour < endHour
        } else {
            hour >= startHour || hour < endHour
        }
    }

    private fun mood(
        hunger: Int,
        lastCare: Long,
        nowUnix: Long,
        hour: Int,
        sleepEnabled: Boolean,
        sleepStart: Int,
        sleepEnd: Int,
        awakeOverride: Boolean,
    ): String {
        val inSleep = hourInSleep(sleepEnabled, sleepStart, sleepEnd, hour)
        val sleeping = inSleep && !awakeOverride
        if (sleeping) {
            return "sleeping"
        }
        if (nowUnix - lastCare <= HAPPY_HOLD_SECS) {
            return "happy"
        }
        if (hunger >= HUNGRY_AT) {
            return "hungry"
        }
        val idleHours = (nowUnix - lastCare).coerceAtLeast(0L) / 3600L
        if (idleHours >= BORED_AFTER_HOURS) {
            return "bored"
        }
        return "idle"
    }

    private fun pose(mood: String): String {
        return when (mood) {
            "sleeping" -> "sleep"
            "happy" -> "happy"
            "hungry" -> "hungry"
            else -> "idle"
        }
    }

    private fun headline(name: String, mood: String): String {
        return when (mood) {
            "sleeping" -> "$name is sleeping"
            "hungry" -> "$name would like a snack"
            "happy" -> "$name is happy"
            "bored" -> "$name is looking around"
            else -> "$name is resting"
        }
    }

    private fun kindId(kind: String): String {
        return when (kind) {
            "biscuit", "coco" -> "biscuit"
            "momo", "mimi" -> "momo"
            "byte" -> "byte"
            else -> "pudding"
        }
    }

    private fun displayName(kind: String): String {
        return when (kindId(kind)) {
            "biscuit" -> "Biscuit"
            "momo" -> "Momo"
            "byte" -> "Byte"
            else -> "Pudding"
        }
    }
}
