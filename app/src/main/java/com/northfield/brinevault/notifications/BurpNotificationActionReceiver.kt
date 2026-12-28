package com.northfield.brinevault.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.northfield.brinevault.data.local.BrineVaultDatabase
import com.northfield.brinevault.data.repository.FermentRepository
import com.northfield.brinevault.widget.BrineVaultGlanceWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BurpNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != BurpReminderWorker.ACTION_BURP_DONE) return
        val jarId = intent.getStringExtra(BurpReminderWorker.KEY_JAR_ID) ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = FermentRepository(
                    context = appContext,
                    database = BrineVaultDatabase.getInstance(appContext),
                    onScheduleBurp = { id, nextDue ->
                        BurpScheduler.scheduleJarBurp(appContext, id, nextDue)
                    },
                    onCancelBurp = { id ->
                        BurpScheduler.cancelJarBurp(appContext, id)
                    },
                )
                repo.recordBurp(jarId)
                NotificationManagerCompat.from(appContext).cancel(jarId.hashCode())
                BrineVaultGlanceWidget.refreshAll(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
