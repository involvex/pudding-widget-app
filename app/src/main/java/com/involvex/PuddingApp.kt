package com.involvex

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.involvex.widget.engine.PetEventWorker
import java.util.concurrent.TimeUnit

class PuddingApp : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            val eventWork = PeriodicWorkRequestBuilder<PetEventWorker>(30, TimeUnit.MINUTES).build()
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "PetEventWork",
                ExistingPeriodicWorkPolicy.KEEP,
                eventWork,
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
