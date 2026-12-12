package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.SetMetricsCalculator
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatWeightInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate

private const val MAX_RPE = 10f
private const val MAX_WEIGHT_KG = 500.0

/** RPE is 1-10 in steps of 0.5; "65" reads as 6.5, anything else off the grid keeps the old value. */
internal fun parseRpeInput(raw: String, current: Float?): Float? {
    val typed = raw.toFloatOrNull() ?: return current
    val value = if (!raw.contains('.') && raw.length == 2 && typed > MAX_RPE) typed / 10f else typed
    val onGrid = value in 1f..MAX_RPE && (value * 2f) % 1f == 0f
    return if (onGrid) value else current
}

/** Above 500 kg is refused (old value kept); a jump over 2x history is accepted, see [weightNeedsEcho]. */
internal fun parseWeightInput(raw: String, current: Double): Double {
    val typed = raw.toDoubleOrNull() ?: return current
    return if (typed < 0.0 || typed > MAX_WEIGHT_KG) current else typed
}

/** True when the typed weight is more than twice [referenceMax]; no history (0) switches the check off. */
internal fun weightNeedsEcho(raw: String, referenceMax: Double): Boolean {
    val typed = raw.toDoubleOrNull() ?: return false
    return referenceMax > 0.0 && typed > 2 * referenceMax
}

/** AP-13: Row 3 col 4 beholder "Next →"; på RPE logger den stadig uloggede aktuelle sæt (#2a/76). */
internal fun numpadNextLabel(@Suppress("UNUSED_PARAMETER") type: AdjustType): String = "Next →"

/** Heaviest weight this exercise has history for; 0 when none, which switches the 2x check off. */
private fun referenceWeightMax(page: WorkoutPageState, plannedExerciseId: Long): Double =
    page.exercises.firstOrNull { it.exercise.id == plannedExerciseId }
        ?.history?.maxOfOrNull { it.weight } ?: 0.0

/** The number the row shows in the cell: the set's own value, else the suggestion, else the plan. */
internal fun displayedNumber(
    exercise: ExerciseWithSets?,
    set: SetInput?,
    type: AdjustType
): Double? = when (type) {
    AdjustType.WEIGHT -> set?.weight?.takeIf { it > 0.0 } ?: exercise?.suggestedWeight
        ?: exercise?.exercise?.targetWeight

    AdjustType.REPS -> set?.reps?.toDouble()?.takeIf { it > 0.0 }
        ?: exercise?.exercise?.targetReps?.toDouble()

    AdjustType.RPE -> set?.rpe?.toDouble()?.takeIf { it > 0.0 }
        ?: exercise?.exercise?.targetRpe?.toDouble()
}

/** The same number as editable text; "" when nothing is known, so an empty field keeps the row's value. */
internal fun displayedText(number: Double?, type: AdjustType): String = when {
    number == null -> ""
    type == AdjustType.WEIGHT -> formatWeightInput(number)
    type == AdjustType.REPS -> number.toInt().toString()
    else -> formatRpe(number.toFloat())
}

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
        val newWeight: Double
        val newReps: Int
        val newRpe: Float?
        when (input.type) {
            AdjustType.WEIGHT -> {
                newWeight = parseWeightInput(input.currentValue, currentSet.weight)
                newReps = currentSet.reps
                newRpe = currentSet.rpe
            }

            AdjustType.REPS -> {
                newWeight = currentSet.weight
                newReps = input.currentValue.toIntOrNull() ?: currentSet.reps
                newRpe = currentSet.rpe
            }

            AdjustType.RPE -> {
                newWeight = currentSet.weight
                newReps = currentSet.reps
                newRpe = parseRpeInput(input.currentValue, currentSet.rpe)
            }
        }
        if (newWeight == currentSet.weight && newReps == currentSet.reps && newRpe == currentSet.rpe) {
            return
        }
        sets.updateSetAtomically(input.setId, newWeight, newReps, newRpe, date)
    }

    fun onNumpadKeyPress(key: String) {
        val current = activeInput.value ?: return
        if (key == "." && current.currentValue.contains(".")) return
        val newValue = if (current.isFirstKeystroke) key else current.currentValue + key
        activeInput.value = withEcho(current.copy(currentValue = newValue, isFirstKeystroke = false))
    }

    /** Sets [ActiveInputTarget.weightEcho] so the numpad can show the typed weight is far above history. */
    private fun withEcho(input: ActiveInputTarget): ActiveInputTarget {
        if (input.type != AdjustType.WEIGHT) return input.copy(weightEcho = false)
        val page = state.value.pageCache[state.value.currentPageDate]
        val ref = page?.let { referenceWeightMax(it, input.exerciseId) } ?: 0.0
        return input.copy(weightEcho = weightNeedsEcho(input.currentValue, ref))
    }

    fun onNumpadBackspace() {
        val current = activeInput.value ?: return
        if (current.currentValue.isNotEmpty()) {
            val newValue = current.currentValue.dropLast(1)
            activeInput.value =
                withEcho(current.copy(currentValue = newValue, isFirstKeystroke = newValue.isEmpty()))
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
                weight = parseWeightInput(current.currentValue, currentSet.weight); reps =
                    currentSet.reps; rpe = currentSet.rpe
            }

            AdjustType.REPS -> {
                weight = currentSet.weight; reps =
                    current.currentValue.toIntOrNull() ?: currentSet.reps; rpe = currentSet.rpe
            }

            AdjustType.RPE -> {
                weight = currentSet.weight; reps = currentSet.reps; rpe =
                    parseRpeInput(current.currentValue, currentSet.rpe)
            }
        }
        val unchanged =
            weight == currentSet.weight && reps == currentSet.reps && rpe == currentSet.rpe
        if (!unchanged) {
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
        }
        var nextInput: ActiveInputTarget? = null
        val currentExercise =
            pageState.exercises.firstOrNull { it.exercise.id == current.exerciseId }
        when (current.type) {
            // UX-008: the next field starts on the value the row shows, so the pad's echo
            // never reads "—" next to a row with a number in it. First keystroke still replaces it.
            AdjustType.WEIGHT -> nextInput = current.copy(
                type = AdjustType.REPS,
                currentValue = displayedText(
                    displayedNumber(currentExercise, currentSet, AdjustType.REPS),
                    AdjustType.REPS
                ),
                isFirstKeystroke = true,
                weightEcho = false
            )

            AdjustType.REPS -> nextInput = current.copy(
                type = AdjustType.RPE,
                currentValue = displayedText(
                    displayedNumber(currentExercise, currentSet, AdjustType.RPE),
                    AdjustType.RPE
                ),
                isFirstKeystroke = true,
                weightEcho = false
            )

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
                                    currentValue = displayedText(
                                        displayedNumber(ex, s, AdjustType.WEIGHT),
                                        AdjustType.WEIGHT
                                    ),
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
        if (!unchanged) sets.persistSetUpdate(current.setId, weight, reps, rpe, date)
        return current.setId.takeIf { current.type == AdjustType.RPE }
    }

    fun clearActiveInput() {
        activeInput.value = null
    }

    fun setActiveInput(exerciseId: Long, setId: Long, type: AdjustType, initialValue: String) {
        // LOGIC-001: a tapped cell leaves the previous one, so its typed value must land first.
        // A re-tap on the open cell changes nothing: the digits already typed stay.
        val previous = activeInput.value
        if (previous != null) {
            if (previous.setId == setId && previous.type == type) return
            commitActiveInput(state.value.currentPageDate)
        }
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
                displayedNumber(exWithSets, set, input.type) ?: 0.0
            } else input.currentValue.toDoubleOrNull() ?: return@update input
            val newValue = when (input.type) {
                AdjustType.WEIGHT -> (baseValue + step).coerceIn(0.0, MAX_WEIGHT_KG)
                AdjustType.REPS -> (baseValue + step).coerceAtLeast(1.0)
                AdjustType.RPE -> (baseValue + step).coerceIn(1.0, MAX_RPE.toDouble())
            }
            withEcho(
                input.copy(
                    currentValue = displayedText(newValue, input.type),
                    isFirstKeystroke = false
                )
            )
        }
    }
}
