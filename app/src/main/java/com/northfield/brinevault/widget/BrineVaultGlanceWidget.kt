package com.northfield.brinevault.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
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
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.northfield.brinevault.MainActivity
import com.northfield.brinevault.R
import com.northfield.brinevault.data.local.BrineVaultDatabase
import com.northfield.brinevault.data.local.FermentJarEntity
import com.northfield.brinevault.data.repository.FermentRepository
import com.northfield.brinevault.domain.BurpScheduleEngine
import com.northfield.brinevault.notifications.BurpScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

private val JarIdKey = ActionParameters.Key<String>("jar_id")

class BrineVaultGlanceReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BrineVaultGlanceWidget()
}

class BrineVaultGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val jars = runCatching {
            BrineVaultDatabase.getInstance(context).fermentJarDao().getActiveJarsOnce()
        }.getOrDefault(emptyList())
        val nextJar = jars.firstOrNull()
        val nowMillis = System.currentTimeMillis()
        provideContent {
            GlanceTheme {
                WidgetCardContent(context = context, jar = nextJar, nowMillis = nowMillis)
            }
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    val manager = GlanceAppWidgetManager(context.applicationContext)
                    val ids = manager.getGlanceIds(BrineVaultGlanceWidget::class.java)
                    ids.forEach { glanceId ->
                        BrineVaultGlanceWidget().update(context.applicationContext, glanceId)
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetCardContent(
    context: Context,
    jar: FermentJarEntity?,
    nowMillis: Long,
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .padding(12.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = context.getString(R.string.app_name),
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        if (jar == null) {
            Text(
                text = context.getString(R.string.widget_empty),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = context.getString(R.string.widget_tap_open),
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
            )
        } else {
            val day = BurpScheduleEngine.dayNumber(jar.startedAtMillis, nowMillis)
            val hours = BurpScheduleEngine.hoursUntilDue(jar.nextBurpDueAtMillis, nowMillis)
            val phText = jar.currentPh?.let { String.format(Locale.US, "pH %.2f", it) } ?: "pH —"
            Text(
                text = jar.name,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = String.format(
                    Locale.US,
                    "Day %d · %.1f%% salt · %s",
                    day,
                    jar.targetSalinityPercent,
                    phText,
                ),
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.height(8.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (hours <= 0L) {
                        context.getString(R.string.jar_burp_due_now)
                    } else {
                        context.getString(R.string.jar_burp_in_hours, hours.toInt())
                    },
                    style = TextStyle(color = GlanceTheme.colors.secondary, fontSize = 12.sp),
                    modifier = GlanceModifier.defaultWeight(),
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                Button(
                    text = context.getString(R.string.notif_action_burp_done),
                    onClick = actionRunCallback<BurpDoneWidgetAction>(
                        actionParametersOf(JarIdKey to jar.id),
                    ),
                )
            }
        }
    }
}

class BurpDoneWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val jarId = parameters[JarIdKey] ?: return
        val appContext = context.applicationContext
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
        BrineVaultGlanceWidget().update(appContext, glanceId)
    }
}
