package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.domain.SetMetricsCalculator
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatWeightInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate

private const val MAX_RPE = 10f

/** DATA-08: et tastet RPE over 10 clampes før rækken; et tomt felt beholder rækkens værdi. */
private fun clampedRpe(raw: String, current: Float?): Float? =
    (raw.toFloatOrNull() ?: current)?.coerceAtMost(MAX_RPE)

/** RPE er sidste felt: Next logger sættet, så knappen siger det (R5:UX-011). */
internal fun numpadNextLabel(type: AdjustType): String = if (type == AdjustType.RPE) "Log set" else "Next"

internal class WorkoutSessionInput(
    private val state: MutableStateFlow<WorkoutSessionState>,
    private val activeInput: MutableStateFlow<ActiveInputTarget?>,
    private val pageLoader: WorkoutPageLoader,
    private val sets: WorkoutSessionSets,
) {

    private val caches: PageSupportCaches get() = pageLoader.caches

    fun onContextAdd() {
        val step = when (activeInput.value?.type) {
            AdjustType.WEIGHT -> activeInput.value?.weightIncrement ?: 2.5
            AdjustType.REPS -> 1.0
            AdjustType.RPE -> 0.5
            else -> 0.0
        }
        if (step > 0) adjustActiveValueByStep(step)
    }

    fun onContextSub() {
        val step = when (activeInput.value?.type) {
            AdjustType.WEIGHT -> -(activeInput.value?.weightIncrement ?: 2.5)
            AdjustType.REPS -> -1.0
            AdjustType.RPE -> -0.5
            null -> 0.0
        }
        if (step != 0.0) adjustActiveValueByStep(step)
    }

    fun onNumpadNext(date: LocalDate): Long? = onNextInputRequested(date)
    fun onNumpadKey(key: String) = onNumpadKeyPress(key)

    fun commitActiveInput(date: LocalDate) {
        val input = activeInput.value ?: return
        activeInput.value = null
        val pageState = state.value.pageCache[date] ?: return
        val currentSet =
            pageState.exercises.flatMap { it.sets }.find { it.id == input.setId } ?: return
        when (input.type) {
            AdjustType.WEIGHT -> sets.updateSetAtomically(
                input.setId,
                input.currentValue.toDoubleOrNull() ?: currentSet.weight,
                currentSet.reps,
                currentSet.rpe,
                date
            )

            AdjustType.REPS -> sets.updateSetAtomically(
                input.setId,
                currentSet.weight,
                input.currentValue.toIntOrNull() ?: currentSet.reps,
                currentSet.rpe,
                date
            )

            AdjustType.RPE -> sets.updateSetAtomically(
                input.setId,
                currentSet.weight,
                currentSet.reps,
                clampedRpe(input.currentValue, currentSet.rpe),
                date
            )
        }
    }

    fun onNumpadKeyPress(key: String) {
        val current = activeInput.value ?: return
        if (key == "." && current.currentValue.contains(".")) return
        val newValue = if (current.isFirstKeystroke) key else current.currentValue + key
        activeInput.value = current.copy(currentValue = newValue, isFirstKeystroke = false)
    }

    fun onNumpadBackspace() {
        val current = activeInput.value ?: return
        if (current.currentValue.isNotEmpty()) {
            val newValue = current.currentValue.dropLast(1)
            activeInput.value =
                current.copy(currentValue = newValue, isFirstKeystroke = newValue.isEmpty())
        }
    }

    /** Returns the set to log when Next leaves the RPE field; null while the row is still being edited. */
    fun onNextInputRequested(date: LocalDate): Long? {
        val current = activeInput.value ?: return null
        val pageState = state.value.pageCache[date] ?: return null
        val currentSet =
            pageState.exercises.flatMap { it.sets }.find { it.id == current.setId } ?: return null
        val weight: Double
        val reps: Int
        val rpe: Float?
        when (current.type) {
            AdjustType.WEIGHT -> {
                weight = current.currentValue.toDoubleOrNull() ?: currentSet.weight; reps =
                    currentSet.reps; rpe = currentSet.rpe
            }

            AdjustType.REPS -> {
                weight = currentSet.weight; reps =
                    current.currentValue.toIntOrNull() ?: currentSet.reps; rpe = currentSet.rpe
            }

            AdjustType.RPE -> {
                weight = currentSet.weight; reps = currentSet.reps; rpe =
                    clampedRpe(current.currentValue, currentSet.rpe)
            }
        }
        val metrics = SetMetricsCalculator.calculate(weight, reps, rpe)
        sets.applyOptimisticSetUpdate(current.setId, date) { set ->
            set.copy(
                weight = weight,
                reps = reps,
                rpe = rpe,
                volume = metrics.volume,
                estimated1RM = metrics.estimated1RM,
                isAutoGenerated = false  // the lifter took the row over; it is no longer a preview
            )
        }
        var nextInput: ActiveInputTarget? = null
        when (current.type) {
            AdjustType.WEIGHT -> nextInput =
                current.copy(type = AdjustType.REPS, currentValue = "", isFirstKeystroke = true)

            AdjustType.REPS -> nextInput =
                current.copy(type = AdjustType.RPE, currentValue = "", isFirstKeystroke = true)

            AdjustType.RPE -> {
                val freshExercises = state.value.pageCache[date]?.exercises ?: run {
                    activeInput.value = null; return null
                }
                val freshExIndex =
                    freshExercises.indexOfFirst { it.exercise.id == current.exerciseId }
                if (freshExIndex != -1) {
                    val freshEx = freshExercises[freshExIndex]
                    val freshSetIndex = freshEx.sets.indexOfFirst { it.id == current.setId }
                    val fromSet = if (freshSetIndex != -1) freshSetIndex + 1 else 0
                    outer@ for (i in freshExIndex until freshExercises.size) {
                        val ex = freshExercises[i]
                        val start = if (i == freshExIndex) fromSet else 0
                        for (j in start until ex.sets.size) {
                            val s = ex.sets[j]
                            if (!s.isCompleted) {
                                val templateId = ex.exercise.exerciseId
                                val increment =
                                    caches.template(templateId)?.preferredIncrementKg?.toDouble()
                                        ?: 2.5
                                nextInput = ActiveInputTarget(
                                    exerciseId = ex.exercise.id,
                                    setId = s.id,
                                    type = AdjustType.WEIGHT,
                                    currentValue = "",
                                    isFirstKeystroke = true,
                                    weightIncrement = increment
                                )
                                break@outer
                            }
                        }
                    }
                }
            }
        }
        activeInput.value = nextInput
        sets.persistSetUpdate(current.setId, weight, reps, rpe, date)
        return current.setId.takeIf { current.type == AdjustType.RPE }
    }

    fun clearActiveInput() {
        activeInput.value = null
    }

    fun setActiveInput(exerciseId: Long, setId: Long, type: AdjustType, initialValue: String) {
        val page = state.value.pageCache[state.value.currentPageDate]
        val templateId =
            page?.exercises?.find { it.exercise.id == exerciseId }?.exercise?.exerciseId
        val increment =
            templateId?.let { caches.template(it)?.preferredIncrementKg?.toDouble() } ?: 2.5
        activeInput.value = ActiveInputTarget(
            exerciseId = exerciseId,
            setId = setId,
            type = type,
            currentValue = initialValue,
            weightIncrement = increment
        )
    }

    fun adjustActiveValueByStep(step: Double) {
        activeInput.update { input ->
            input ?: return@update null
            val page = state.value.pageCache[state.value.currentPageDate]
            val exWithSets = page?.exercises?.find { it.exercise.id == input.exerciseId }
            val set = exWithSets?.sets?.find { it.id == input.setId }
            val baseValue = if (input.currentValue.isEmpty()) {
                when (input.type) {
                    // Same chain as the row placeholder (ExerciseGridCard) and the logged weight.
                    AdjustType.WEIGHT -> set?.weight?.takeIf { it > 0.0 }
                        ?: exWithSets?.suggestedWeight
                        ?: exWithSets?.exercise?.targetWeight ?: 0.0

                    AdjustType.REPS -> set?.reps?.toDouble()?.takeIf { it > 0.0 }
                        ?: exWithSets?.exercise?.targetReps?.toDouble() ?: 0.0

                    AdjustType.RPE -> set?.rpe?.toDouble()?.takeIf { it > 0.0 }
                        ?: exWithSets?.exercise?.targetRpe?.toDouble() ?: 0.0
                }
            } else input.currentValue.toDoubleOrNull() ?: return@update input
            val newValue = (baseValue + step).coerceAtLeast(0.0)
            val formatted = when (input.type) {
                AdjustType.WEIGHT -> formatWeightInput(newValue)
                AdjustType.REPS -> newValue.toInt().toString()
                AdjustType.RPE -> formatRpe(newValue.toFloat())
            }
            input.copy(currentValue = formatted, isFirstKeystroke = false)
        }
    }
}
