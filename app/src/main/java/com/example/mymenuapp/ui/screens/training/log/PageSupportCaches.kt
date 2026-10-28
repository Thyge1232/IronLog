package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.domain.ProgressionStrategy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Keyed on workout: a record is "best e1RM excluding this workout", not a per-exercise number. */
internal data class PrKey(val workoutId: Long, val exerciseId: Long)

/** The five caches that make paging between days cheap, shared by the ViewModel and its loader. */
class PageSupportCaches {

    /** Replaced wholesale via `update {}`, so a load on IO and a prune on Default cannot interleave. */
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

    /** Zero, not null: the bar to clear, and why a first attempt is never called a PR. */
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

    /** One workout's records flattened to exercise ids; that workout half of the key is constant. */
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

    /** Stable Compose identity that survives the temp-id to real-id swap, so focus is not lost. */
    fun clientIdFor(plannedExerciseId: Long): String =
        clientIds.getOrPut(plannedExerciseId) { UUID.randomUUID().toString() }

    fun assignClientId(plannedExerciseId: Long, clientId: String) {
        clientIds[plannedExerciseId] = clientId
    }

    fun releaseClientId(plannedExerciseId: Long): String? = clientIds.remove(plannedExerciseId)

    // ── Eviction ────────────────────────────────────────────────────────────

    /** Library edits, AI patches and restores write outside the page path; drop the names. */
    fun clearTemplates() {
        templates.value = emptyMap()
    }

    /** A new set anywhere changes what every other page must beat. */
    fun clearPersonalRecords() {
        personalRecords.value = emptyMap()
    }

    /** Drops everything no cached page still refers to; the caller owns what counts as in use. */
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
