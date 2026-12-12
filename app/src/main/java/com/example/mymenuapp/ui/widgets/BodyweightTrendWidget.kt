package com.example.mymenuapp.ui.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.example.mymenuapp.MainActivity
import com.example.mymenuapp.R
import com.example.mymenuapp.ShortcutTarget
import com.example.mymenuapp.domain.today
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.cancellation.CancellationException

/** Offline AppWidget showing latest bodyweight, 7-day delta, and quick '+' log action. */
class BodyweightTrendWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        if (appWidgetIds.isEmpty()) return
        val entryPoint = runCatching {
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                IronLogWidgetEntryPoint::class.java,
            )
        }.getOrNull()
        if (entryPoint == null) {
            val emptyState = buildBodyweightTrendWidgetState(emptyList(), java.time.LocalDate.now())
            updateBodyweightTrendWidgets(context, appWidgetManager, appWidgetIds, emptyState)
            return
        }
        val pendingResult = runCatching { goAsync() }.getOrNull()
        CoroutineScope(entryPoint.ioDispatcher() + SupervisorJob()).launch {
            try {
                withTimeout(WIDGET_LOAD_TIMEOUT_MS) {
                    val today = entryPoint.timeSource().today()
                    val readings = entryPoint.analyticsRepository()
                        .getBodyweightInRange(today.minusDays(30), today)
                        .first()
                    val state = buildBodyweightTrendWidgetState(readings, today)
                    updateBodyweightTrendWidgets(context, appWidgetManager, appWidgetIds, state)
                }
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                Log.w(TAG, "BodyweightTrendWidget update timed out", e)
            } catch (e: Exception) {
                Log.e(TAG, "BodyweightTrendWidget update failed", e)
            } finally {
                pendingResult?.finish()
            }
        }
    }

    companion object {
        private const val TAG = "BodyweightTrendWidget"
        private const val WIDGET_LOAD_TIMEOUT_MS = 8_000L

        fun requestUpdate(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val component = ComponentName(context, BodyweightTrendWidget::class.java)
                val ids = manager.getAppWidgetIds(component) ?: return
                if (ids.isEmpty()) return
                val intent = Intent(context, BodyweightTrendWidget::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}

internal fun updateBodyweightTrendWidgets(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
    state: BodyweightTrendWidgetState,
) {
    val views = buildBodyweightTrendRemoteViews(context, state)
    appWidgetIds.forEach { appWidgetId ->
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}

internal fun buildBodyweightTrendRemoteViews(
    context: Context,
    state: BodyweightTrendWidgetState,
): RemoteViews = RemoteViews(context.packageName, R.layout.widget_bodyweight_trend).apply {
    setTextViewText(R.id.widget_bw_title, "Bodyweight")
    setTextViewText(R.id.widget_bw_value, formatLatestBodyweight(state.latestKg))
    setTextViewText(R.id.widget_bw_trend, state.trendLabel)
    val logPendingIntent = createLogBodyweightPendingIntent(context)
    setOnClickPendingIntent(R.id.widget_bw_add_button, logPendingIntent)
    setOnClickPendingIntent(R.id.widget_bw_root, logPendingIntent)
}

internal fun createLogBodyweightPendingIntent(context: Context): PendingIntent =
    PendingIntent.getActivity(
        context,
        102,
        Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_SHORTCUT_TARGET, ShortcutTarget.LOG_BODYWEIGHT.extraValue)
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
