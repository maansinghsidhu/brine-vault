package com.northfield.brinevault.notifications

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import kotlin.math.max

object BurpScheduler {
    private const val MIN_DELAY_MILLIS = 15_000L

    fun scheduleJarBurp(
        context: Context,
        jarId: String,
        nextDueMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val delayMillis = max(MIN_DELAY_MILLIS, nextDueMillis - nowMillis)
        val input = Data.Builder()
            .putString(BurpReminderWorker.KEY_JAR_ID, jarId)
            .build()
        val request = OneTimeWorkRequestBuilder<BurpReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(input)
            .addTag("burp_reminder")
            .build()
        runCatching {
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                uniqueWorkName(jarId),
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }

    fun cancelJarBurp(context: Context, jarId: String) {
        runCatching {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(uniqueWorkName(jarId))
        }
    }

    private fun uniqueWorkName(jarId: String): String = "burp_jar_$jarId"
}
