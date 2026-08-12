package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.domain.ProgressionStrategy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Cache key for a personal record.
 *
 * The workout id is part of the key because the record is "best e1RM EXCLUDING this workout" —
 * the bar a set logged here has to clear. Keying on the exercise alone let whichever page loaded
 * first decide the value for every other page, and the value it stored was scoped to a different
 * session's exclusion.
 */
internal data class PrKey(val workoutId: Long, val exerciseId: Long)

/**
 * The five caches that make paging between days cheap.
 *
 * They were five private fields on `WorkoutSessionViewModel`, read and written from a dozen
 * places with no shared vocabulary — `_prCache.value[PrKey(a, b)] ?: 0.0` was written out by
 * hand at three call sites, each free to pick its own fallback. Here the key type never leaves
 * the class and there is one way to ask each question.
 *
 * Shared deliberately between the ViewModel and [WorkoutPageLoader] rather than duplicated: the
 * loader fills them, and the screen's own paths (adding an exercise, toggling a set, finishing a
 * workout) read them. Two copies would have the loader warming a cache nobody reads.
 *
 * No interface, and no faking in tests. This is an in-memory map holder with no dependencies —
 * the real one is already the cheapest possible test double.
 */
class PageSupportCaches {

    /**
     * `MutableStateFlow` rather than a plain map for the two that are replaced wholesale:
     * `update {}` is a compare-and-set loop, so a load finishing on IO and a prune running on
     * Default cannot interleave into a half-merged map.
     */
    private val templates = MutableStateFlow<Map<Long, Exercise?>>(emptyMap())
    private val personalRecords = MutableStateFlow<Map<PrKey, Double>>(emptyMap())

    private val parsedStrategies = ConcurrentHashMap<String, ProgressionStrategy>()
    private val fallbackStrategies = ConcurrentHashMap<Long, ProgressionStrategy>()
    private val clientIds = ConcurrentHashMap<Long, String>()

    // ── Exercise templates ──────────────────────────────────────────────────

    fun template(templateId: Long): Exercise? = templates.value[templateId]

    /** The whole map, for building a page against one consistent snapshot. */
    fun templateSnapshot(): Map<Long, Exercise?> = templates.value

    fun missingTemplateIds(templateIds: Collection<Long>): List<Long> =
        templateIds.filter { it !in templates.value }

    fun putTemplates(fetched: Map<Long, Exercise?>) {
        if (fetched.isNotEmpty()) templates.update { it + fetched }
    }

    fun putTemplate(templateId: Long, template: Exercise?) {
        templates.update { it + (templateId to template) }
    }

    // ── Personal records ────────────────────────────────────────────────────

    /**
     * Zero, not null, for an exercise with no record. Every caller wants "the bar to clear", and
     * an exercise never performed has a bar of zero — which is also what makes
     * `currentBest > historicalBest && historicalBest > 0.0` refuse to call a first attempt a PR.
     */
    fun personalRecord(workoutId: Long, exerciseId: Long): Double =
        personalRecords.value[PrKey(workoutId, exerciseId)] ?: 0.0

    fun missingPrIds(workoutId: Long, exerciseIds: Collection<Long>): List<Long> =
        exerciseIds.filter { PrKey(workoutId, it) !in personalRecords.value }

    fun putPersonalRecords(workoutId: Long, fetched: Map<Long, Double>) {
        if (fetched.isEmpty()) return
        personalRecords.update { cache ->
            cache + fetched.mapKeys { (exerciseId, _) -> PrKey(workoutId, exerciseId) }
        }
    }

    /**
     * The records belonging to one workout, flattened back to exercise ids.
     *
     * Safe to flatten only here: every exercise on a page belongs to that page's workout, so the
     * workout half of the key is constant across the result.
     */
    fun personalRecordsForWorkout(workoutId: Long): Map<Long, Double> =
        personalRecords.value.filterKeys { it.workoutId == workoutId }.mapKeys { it.key.exerciseId }

    // ── Parsed progression strategies ───────────────────────────────────────

    fun parsedStrategy(strategyJson: String): ProgressionStrategy? = parsedStrategies[strategyJson]

    fun putParsedStrategy(strategyJson: String, strategy: ProgressionStrategy) {
        parsedStrategies[strategyJson] = strategy
    }

    fun fallbackStrategy(templateId: Long): ProgressionStrategy? = fallbackStrategies[templateId]

    fun putFallbackStrategy(templateId: Long, strategy: ProgressionStrategy) {
        fallbackStrategies[templateId] = strategy
    }

    /** Watched by the ViewModel to decide when a prune is worth scheduling. */
    fun parsedStrategyCount(): Int = parsedStrategies.size

    // ── Compose keys ────────────────────────────────────────────────────────

    /**
     * A stable identity for a planned exercise, independent of its database id.
     *
     * An optimistically added exercise starts life with a negative temp id and gets a real one
     * when the insert returns. Keying Compose on the database id would tear the row down and
     * rebuild it at that moment, losing focus mid-entry; the client id survives the swap via
     * [releaseClientId] / [assignClientId].
     */
    fun clientIdFor(plannedExerciseId: Long): String =
        clientIds.getOrPut(plannedExerciseId) { UUID.randomUUID().toString() }

    fun assignClientId(plannedExerciseId: Long, clientId: String) {
        clientIds[plannedExerciseId] = clientId
    }

    fun releaseClientId(plannedExerciseId: Long): String? = clientIds.remove(plannedExerciseId)

    // ── Eviction ────────────────────────────────────────────────────────────

    /**
     * Drops everything no cached page still refers to.
     *
     * Caller-supplied sets rather than a look at the page cache: what counts as "still in use" is
     * the ViewModel's question, and it also has to evict its own load generations against the
     * same answer.
     */
    fun prune(
        activeTemplateIds: Set<Long>,
        activePlannedIds: Set<Long>,
        activeStrategyJson: Set<String>
    ) {
        templates.update { it.filterKeys { id -> id in activeTemplateIds } }
        personalRecords.update { it.filterKeys { key -> key.exerciseId in activeTemplateIds } }
        fallbackStrategies.keys.removeAll { it !in activeTemplateIds }
        clientIds.entries.removeIf { it.key !in activePlannedIds }
        parsedStrategies.keys.removeAll { it !in activeStrategyJson }
    }
}
