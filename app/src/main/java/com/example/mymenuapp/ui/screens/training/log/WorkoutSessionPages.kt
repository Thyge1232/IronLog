package com.example.mymenuapp.ui.screens.training.log

import kotlinx.coroutines.CoroutineScope
import android.util.Log
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.repository.AnalyticsRepository
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.coroutineContext

private const val TAG = "IronLog"

@OptIn(ExperimentalCoroutinesApi::class)
internal class WorkoutSessionPages(
    private val state: MutableStateFlow<WorkoutSessionState>,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val defaultDispatcher: CoroutineDispatcher,
    private val pageLoader: WorkoutPageLoader,
    private val analyticsRepository: AnalyticsRepository,
    private val reactiveToday: MutableStateFlow<LocalDate>,
    private val today: () -> LocalDate,
    private val resolvedBackoffIds: ConcurrentHashMap<BackoffKey, CompletableDeferred<Long>>,
    private val pendingBackoffDeletes: MutableSet<BackoffKey>,
    private val toggleDbChannel: Channel<suspend () -> Unit>? = null,
) {
    private val loadGenerations = ConcurrentHashMap<LocalDate, AtomicLong>()
    private val pageJobs = ConcurrentHashMap<LocalDate, Job>()
    private val caches: PageSupportCaches get() = pageLoader.caches

    private fun enqueueBackoffCleanup(date: LocalDate) {
        val staleResolved = resolvedBackoffIds.entries
            .filter { it.key.date == date }
            .map { it.key to it.value }
        val stalePending = pendingBackoffDeletes.filter { it.date == date }.toSet()
        if (staleResolved.isEmpty() && stalePending.isEmpty()) return
        val cleanup: suspend () -> Unit = {
            staleResolved.forEach { (key, deferred) -> resolvedBackoffIds.remove(key, deferred) }
            stalePending.forEach { key -> pendingBackoffDeletes.remove(key) }
        }
        val queued = toggleDbChannel?.trySend(cleanup)?.isSuccess == true
        if (!queued) {
            staleResolved.forEach { (key, deferred) -> resolvedBackoffIds.remove(key, deferred) }
            stalePending.forEach { key -> pendingBackoffDeletes.remove(key) }
        }
    }

    fun preloadCompletedDayTypes() {
        scope.launch(ioDispatcher) {
            val today = reactiveToday.value
            val start = today.minusDays(45)
            val end = today.plusDays(45)
            val newLabels = analyticsRepository.getDayLabelsInRange(start, end)
            state.update { current ->
                val outsideWindow = current.dayLabels.filterKeys { it.isBefore(start) || it.isAfter(end) }
                current.copy(dayLabels = (outsideWindow + newLabels).toPersistentMap())
            }
        }
    }

    fun refreshCalendarDates() = preloadCompletedDayTypes()

    fun preloadDates(visibleDates: Set<LocalDate>) {
        val today = reactiveToday.value
        val current = state.value.currentPageDate
        val protectedDates = visibleDates + setOf(
            today, today.minusDays(1), today.plusDays(1),
            current, current.minusDays(1), current.plusDays(1)
        )
        scope.launch(ioDispatcher) {
            val rangeStart = visibleDates.minOrNull() ?: return@launch
            val rangeEnd = visibleDates.maxOrNull() ?: return@launch
            // The date strip shows whole weeks, so the labels must cover them, not just the pager.
            val labelStart = rangeStart.with(DayOfWeek.MONDAY)
            val labelEnd = rangeEnd.with(DayOfWeek.SUNDAY)
            val delta = analyticsRepository.getDayLabelsInRange(labelStart, labelEnd)
            if (delta.isNotEmpty()) {
                state.update { current ->
                    val persistentLabels =
                        current.dayLabels as PersistentMap<LocalDate, DayLabel>
                    current.copy(dayLabels = persistentLabels.putAll(delta))
                }
            }
        }
        visibleDates.forEach { date ->
            val existingJob = pageJobs[date]
            val existingPage = state.value.pageCache[date]
            val isJobActive = existingJob?.isActive == true
            val needsLoad = existingPage == null || existingPage.isLoading
            if (!isJobActive && needsLoad) loadPageForDate(date, visibleDates)
        }
        pageJobs.keys.filter { it !in protectedDates }.forEach { date ->
            pageJobs[date]?.cancel()
            pageJobs.remove(date)
        }
    }

    /** Generation counter per date: monotonic so a stale load can never match a reset counter. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun loadPageForDate(date: LocalDate, visibleDates: Set<LocalDate> = emptySet()) {
        val thisLoadId = loadGenerations.computeIfAbsent(date) { AtomicLong(0L) }.incrementAndGet()
        pageJobs[date]?.cancel()
        pageJobs[date] = scope.launch {
            val currentJob = coroutineContext[Job]
            var shouldPrune = false
            try {
                val existingPage = state.value.pageCache[date]
                if (existingPage == null) {
                    var evictedKeys: List<LocalDate> = emptyList()
                    state.update { s ->
                        val (newCache, evicted) = addPageToCacheLimited(
                            s.pageCache, date, WorkoutPageState.loading(date),
                            visibleDates, today()
                        )
                        evictedKeys = evicted
                        s.copy(pageCache = newCache)
                    }
                    evictedKeys.forEach { evictedDate ->
                        enqueueBackoffCleanup(evictedDate)
                        pageJobs[evictedDate]?.cancel(); pageJobs.remove(evictedDate)
                    }
                }
                val pageState = pageLoader.load(date, state.value.activeProgramPeriodization)

                if (loadGenerations[date]?.get() == thisLoadId) {
                    var evictedKeys: List<LocalDate> = emptyList()
                    state.update { s ->
                        val (newCache, evicted) = addPageToCacheLimited(
                            s.pageCache, date, pageState, visibleDates, today()
                        )
                        evictedKeys = evicted
                        s.copy(pageCache = newCache).withLabelFrom(date, pageState.workout)
                    }
                    evictedKeys.forEach { evictedDate ->
                        enqueueBackoffCleanup(evictedDate)
                        pageJobs[evictedDate]?.cancel(); pageJobs.remove(evictedDate)
                    }
                    shouldPrune = state.value.pageCache.size > 25 || caches.parsedStrategyCount() > 100
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "LOAD_CATCH: $date | ${e::class.simpleName}: ${e.message}")
                if (loadGenerations[date]?.get() == thisLoadId) {
                    var evictedKeys: List<LocalDate> = emptyList()
                    state.update { s ->
                        val existing = s.pageCache[date]
                        val persistentCache = s.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                        if (existing == null) {
                            val (newCache, evicted) = addPageToCacheLimited(
                                s.pageCache, date, WorkoutPageState.empty(date),
                                visibleDates, today()
                            )
                            evictedKeys = evicted; s.copy(pageCache = newCache)
                        } else {
                            s.copy(pageCache = persistentCache.put(date, existing.copy(isLoading = false)))
                        }
                    }
                    evictedKeys.forEach { evictedDate ->
                        enqueueBackoffCleanup(evictedDate)
                        pageJobs[evictedDate]?.cancel(); pageJobs.remove(evictedDate)
                    }
                    shouldPrune = state.value.pageCache.size > 25 || caches.parsedStrategyCount() > 100
                }
            } finally {
                if (currentJob != null) pageJobs.remove(date, currentJob)
                if (shouldPrune) {
                    scope.launch(defaultDispatcher) { pruneSupportCaches() }
                }
            }
        }
    }

    /** Clears cached PRs and drops every cached page outside [keepDate]. Call outside `state.update`. */
    fun evictOtherPagesAndResetPrCache(keepDate: LocalDate) {
        caches.clearPersonalRecords()
        dropPagesOutside(setOf(keepDate))
    }

    /** The screen cannot reach a page outside one swipe; the loader rebuilds it on the next preload. */
    fun dropPagesOutside(visibleDates: Set<LocalDate>) {
        val dropped = (pageJobs.keys + state.value.pageCache.keys)
            .filter { it !in visibleDates }
        if (dropped.isEmpty()) return
        state.update { current ->
            var pageCache = current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
            dropped.forEach { date -> pageCache = pageCache.remove(date) }
            current.copy(pageCache = pageCache)
        }
        dropped.forEach { date ->
            pageJobs[date]?.cancel(); pageJobs.remove(date)
            enqueueBackoffCleanup(date)
        }
    }

    fun pruneSupportCaches() {
        if (pageJobs.values.any { it.isActive }) return
        val pageExercises = state.value.pageCache.values.flatMap { it.exercises }
        val activeTemplateIds = pageExercises.map { it.exercise.exerciseId }.toSet()
        val activePlannedIds = pageExercises.map { it.exercise.id }.toSet()
        if (activeTemplateIds.isEmpty()) return
        caches.prune(
            activeTemplateIds = activeTemplateIds,
            activePlannedIds = activePlannedIds,
            activeStrategyJson = pageExercises.mapNotNull {
                it.exercise.progressionStrategyJson
            }.toSet()
        )
    }

    /** The page can add or refresh a label; an empty page has no day type, so it must not erase one. */
    fun WorkoutSessionState.withLabelFrom(
        date: LocalDate, workout: PlannedWorkout?
    ): WorkoutSessionState {
        val dayType = workout?.dayType ?: return this
        val labels = dayLabels as PersistentMap<LocalDate, DayLabel>
        val updated = labels.put(date, DayLabel(dayType, workout.isCompleted, labels[date]?.hasLoggedSets == true))
        return if (updated == labels) this else copy(dayLabels = updated)
    }

    fun invalidateCache(
        date: LocalDate, visibleDates: Set<LocalDate> = getCurrentVisibleDates()
    ) {
        pageJobs[date]?.cancel()
        enqueueBackoffCleanup(date)
        state.update { current ->
            val existing = current.pageCache[date]
            val persistentCache = current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
            if (existing != null) current.copy(
                pageCache = persistentCache.put(
                    date, existing.copy(isLoading = true)
                )
            )
            else current.copy(pageCache = persistentCache.remove(date))
        }
        loadPageForDate(date, visibleDates)
    }

    fun getCurrentVisibleDates(): Set<LocalDate> {
        val current = state.value.currentPageDate
        return setOf(current.minusDays(1), current, current.plusDays(1))
    }
}
