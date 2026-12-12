package com.example.mymenuapp.ui.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.example.mymenuapp.MainActivity
import com.example.mymenuapp.R
import com.example.mymenuapp.ShortcutTarget
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.today
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import javax.inject.Named
import kotlin.coroutines.cancellation.CancellationException

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface IronLogWidgetEntryPoint {
    fun programDao(): ProgramDao
    fun workoutDao(): WorkoutDao
    fun loggingRepository(): LoggingRepository
    fun analyticsRepository(): AnalyticsRepository
    fun timeSource(): TimeSource

    @Named("io_dispatcher")
    fun ioDispatcher(): CoroutineDispatcher
}

/** Offline AppWidget showing the active program's next/today workout and set progress. */
class NextWorkoutWidget : AppWidgetProvider() {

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
            val emptyState = buildNextWorkoutWidgetState(
                program = null,
                dayName = null,
                workout = null,
                sets = emptyList(),
            )
            updateNextWorkoutWidgets(context, appWidgetManager, appWidgetIds, emptyState)
            return
        }
        val pendingResult = runCatching { goAsync() }.getOrNull()
        CoroutineScope(entryPoint.ioDispatcher() + SupervisorJob()).launch {
            try {
                withTimeout(WIDGET_LOAD_TIMEOUT_MS) {
                    val state = loadNextWorkoutWidgetState(entryPoint)
                    updateNextWorkoutWidgets(context, appWidgetManager, appWidgetIds, state)
                }
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                Log.w(TAG, "NextWorkoutWidget update timed out", e)
            } catch (e: Exception) {
                Log.e(TAG, "NextWorkoutWidget update failed", e)
            } finally {
                pendingResult?.finish()
            }
        }
    }

    companion object {
        private const val TAG = "NextWorkoutWidget"
        private const val WIDGET_LOAD_TIMEOUT_MS = 8_000L

        fun requestUpdate(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val component = ComponentName(context, NextWorkoutWidget::class.java)
                val ids = manager.getAppWidgetIds(component) ?: return
                if (ids.isEmpty()) return
                val intent = Intent(context, NextWorkoutWidget::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}

private suspend fun loadNextWorkoutWidgetState(
    entryPoint: IronLogWidgetEntryPoint,
): NextWorkoutWidgetState {
    val program = entryPoint.programDao().getActiveProgram()
    val today = entryPoint.timeSource().today()
    val todayWorkout = entryPoint.workoutDao().getWorkoutByDate(today)
    if (todayWorkout != null) {
        val sets = entryPoint.workoutDao()
            .getExercisesWithSetsDirect(todayWorkout.id)
            .flatMap { it.sets }
        val dayName = if (todayWorkout.dayId > 0L) {
            entryPoint.programDao().getWorkoutDayById(todayWorkout.dayId)?.name
        } else {
            null
        }
        return buildNextWorkoutWidgetState(
            program = program,
            dayName = dayName,
            workout = todayWorkout,
            sets = sets,
        )
    }
    val nextDayName = if (program != null) {
        entryPoint.loggingRepository().getNextScheduledDayId()
            ?.let { entryPoint.programDao().getWorkoutDayById(it)?.name }
    } else {
        null
    }
    return buildNextWorkoutWidgetState(
        program = program,
        dayName = nextDayName,
        workout = null,
        sets = emptyList(),
    )
}

internal fun updateNextWorkoutWidgets(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
    state: NextWorkoutWidgetState,
) {
    val views = buildNextWorkoutRemoteViews(context, state)
    appWidgetIds.forEach { appWidgetId ->
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}

internal fun buildNextWorkoutRemoteViews(
    context: Context,
    state: NextWorkoutWidgetState,
): RemoteViews = RemoteViews(context.packageName, R.layout.widget_next_workout).apply {
    setTextViewText(R.id.widget_next_program, state.programName)
    setTextViewText(R.id.widget_next_day, state.dayTitle)
    setTextViewText(R.id.widget_next_summary, state.nextWorkoutSummary)
    setProgressBar(
        R.id.widget_next_progress,
        100,
        nextWorkoutProgressPercent(state),
        false,
    )
    setViewVisibility(
        R.id.widget_next_progress,
        if (state.hasProgram && state.totalSets > 0) View.VISIBLE else View.GONE,
    )
    setOnClickPendingIntent(R.id.widget_next_workout_root, createOpenTodayPendingIntent(context))
}

internal fun createOpenTodayPendingIntent(context: Context): PendingIntent =
    PendingIntent.getActivity(
        context,
        101,
        Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_SHORTCUT_TARGET, ShortcutTarget.TODAY.extraValue)
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
