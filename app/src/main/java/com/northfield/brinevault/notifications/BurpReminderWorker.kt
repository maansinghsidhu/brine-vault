package com.northfield.brinevault.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.northfield.brinevault.MainActivity
import com.northfield.brinevault.R
import com.northfield.brinevault.data.local.BrineVaultDatabase
import com.northfield.brinevault.data.local.FermentJarEntity
import com.northfield.brinevault.domain.BurpScheduleEngine

class BurpReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val jarId = inputData.getString(KEY_JAR_ID) ?: return Result.failure()
        val db = BrineVaultDatabase.getInstance(applicationContext)
        val jar = db.fermentJarDao().getJarById(jarId)
        if (jar != null && !jar.isArchived && hasNotificationPermission()) {
            ensureChannel(applicationContext)
            postBurpNotification(jar)
        }
        return Result.success()
    }

    private fun hasNotificationPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    private fun postBurpNotification(jar: FermentJarEntity) {
        val day = BurpScheduleEngine.dayNumber(jar.startedAtMillis, System.currentTimeMillis())
        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_JAR_ID, jar.id)
        }
        val openPending = PendingIntent.getActivity(
            applicationContext,
            jar.id.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val burpDoneIntent = Intent(applicationContext, BurpNotificationActionReceiver::class.java).apply {
            action = ACTION_BURP_DONE
            putExtra(KEY_JAR_ID, jar.id)
        }
        val burpDonePending = PendingIntent.getBroadcast(
            applicationContext,
            jar.id.hashCode() + 1,
            burpDoneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_brine_jar_shortcut)
            .setContentTitle(applicationContext.getString(R.string.notif_burp_title, jar.name))
            .setContentText(
                applicationContext.getString(R.string.notif_burp_body, day, jar.targetSalinityPercent),
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .addAction(
                R.drawable.ic_brine_jar_shortcut,
                applicationContext.getString(R.string.notif_action_burp_done),
                burpDonePending,
            )
            .build()

        if (!hasNotificationPermission()) return
        try {
            NotificationManagerCompat.from(applicationContext).notify(jar.id.hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission may have been revoked between check and dispatch.
        }
    }

    companion object {
        const val CHANNEL_ID = "burp_reminders"
        const val KEY_JAR_ID = "jar_id"
        const val EXTRA_OPEN_JAR_ID = "open_jar_id"
        const val ACTION_BURP_DONE = "com.northfield.brinevault.ACTION_BURP_DONE"

        fun ensureChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notif_channel_burp),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = context.getString(R.string.notif_channel_burp_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}
