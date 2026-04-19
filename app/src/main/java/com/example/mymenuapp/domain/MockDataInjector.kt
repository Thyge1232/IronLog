package com.example.mymenuapp.domain

import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.repository.MockDataRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlin.random.Random

object MockDataInjector {

    suspend fun inject6WeeksOfData(mockRepo: MockDataRepository) = injectExtendedData(mockRepo, weeks = 6)

    suspend fun inject6MonthsOfData(mockRepo: MockDataRepository) = injectExtendedData(mockRepo, weeks = 26)

    private suspend fun injectExtendedData(mockRepo: MockDataRepository, weeks: Int) = withContext(Dispatchers.IO) {
        // ═══════════════════════════════════════════════════════════
        // 1. OPRET ØVELSER (samme som før, men udvidet med flere)
        // ═══════════════════════════════════════════════════════════
        val squatId = 9001L
        val benchId = 9002L
        val deadliftId = 9003L
        val rowId = 9004L
        val ohpId = 9005L
        val legCurlId = 9006L
        val bicepCurlId = 9007L
        val tricepExtensionId = 9008L
        val pullUpId = 9009L
        val facePullId = 9010L

        // ... indsæt alle exercises som før, plus de nye ...

        val startDate = LocalDate.now().minusWeeks(weeks.toLong())
        val mockProgramId = 999L

        // Base vægte (1RM estimater) – bruges til at beregne træningsvægte
        val baseStrength = mutableMapOf(
            squatId to 140.0,
            benchId to 100.0,
            deadliftId to 180.0,
            rowId to 80.0,
            ohpId to 60.0
        )

        // Simuleret lineær progression med lejlighedsvise plateauer og deloads
        var weekIndex = 0
        while (weekIndex < weeks) {
            val weekOffset = weekIndex.toLong()
            val isDeload = (weekIndex > 0 && weekIndex % 4 == 3) // hver 4. uge er deload

            // Justér vægte baseret på uge (progressivt, men med variation)
            val progressionFactor = when {
                isDeload -> 0.7  // deload: 70% af normal vægt
                weekIndex % 5 == 4 -> 0.95 // let stagnation
                else -> 1.0 + (weekIndex * 0.005).coerceAtMost(0.08) // op til ~8% stigning over 6 mdr
            }

            val squatWeight = (baseStrength[squatId]!! * 0.75 * progressionFactor).roundToNearest(2.5)
            val benchWeight = (baseStrength[benchId]!! * 0.75 * progressionFactor).roundToNearest(2.5)
            val deadliftWeight = (baseStrength[deadliftId]!! * 0.80 * progressionFactor).roundToNearest(2.5)
            val rowWeight = (baseStrength[rowId]!! * 0.70 * progressionFactor).roundToNearest(2.5)
            val ohpWeight = (baseStrength[ohpId]!! * 0.70 * progressionFactor).roundToNearest(2.5)

            // Recovery data – varierer med cyklus
            val sleepBase = if (isDeload) 8 else 7
            val stressBase = if (isDeload) 3 else 5

            // ─── DAG 1: LEGS ─────────────────────────────────────────────
            val legDate = startDate.plusWeeks(weekOffset)
            val legWorkout = createWorkout(
                date = legDate,
                programId = mockProgramId,
                dayId = 1L,
                dayType = "Legs",
                sleep = (sleepBase + Random.nextInt(-1, 2)).coerceIn(4, 10),
                stress = (stressBase + Random.nextInt(-2, 3)).coerceIn(1, 10)
            )
            val legWorkoutId = mockRepo.insertWorkout(legWorkout)

            // Squat
            val plannedSquatId = mockRepo.insertPlannedExercise(
                PlannedExercise(
                    id = 0, workoutId = legWorkoutId, exerciseId = squatId,
                    targetSets = if (isDeload) 2 else 3,
                    targetReps = 5, targetRpe = if (isDeload) 7.0f else 8.0f,
                    targetWeight = squatWeight, order = 0
                )
            )
            insertSetsForExercise(
                mockRepo, plannedSquatId, squatWeight, reps = 5,
                sets = if (isDeload) 2 else 3, rpe = if (isDeload) 7.0f else 8.0f,
                includePain = weekIndex > 8 && weekIndex % 3 == 0, // lejlighedsvis knæsmerter
                painLocation = "right knee"
            )

            // Leg Curl
            val plannedLegCurlId = mockRepo.insertPlannedExercise(
                PlannedExercise(
                    id = 0, workoutId = legWorkoutId, exerciseId = legCurlId,
                    targetSets = 3, targetReps = 12, targetRpe = 7.0f,
                    targetWeight = 40.0 + weekIndex * 0.5, order = 1
                )
            )
            insertSetsForExercise(
                mockRepo, plannedLegCurlId, weight = 40.0 + weekIndex * 0.5,
                reps = 12, sets = 3, rpe = 7.0f
            )

            // ─── DAG 2: PUSH ─────────────────────────────────────────────
            val pushDate = startDate.plusWeeks(weekOffset).plusDays(2)
            val pushWorkout = createWorkout(
                date = pushDate, programId = mockProgramId, dayId = 2L, dayType = "Push",
                sleep = (sleepBase + Random.nextInt(-1, 1)).coerceIn(4, 10),
                stress = (stressBase + Random.nextInt(-1, 2)).coerceIn(1, 10)
            )
            val pushWorkoutId = mockRepo.insertWorkout(pushWorkout)

            // Bench
            val plannedBenchId = mockRepo.insertPlannedExercise(
                PlannedExercise(
                    id = 0, workoutId = pushWorkoutId, exerciseId = benchId,
                    targetSets = if (isDeload) 3 else 4,
                    targetReps = 8, targetRpe = if (isDeload) 7.0f else 9.0f,
                    targetWeight = benchWeight, order = 0
                )
            )
            insertSetsForExercise(
                mockRepo, plannedBenchId, benchWeight, reps = 8,
                sets = if (isDeload) 3 else 4, rpe = if (isDeload) 7.0f else 9.0f,
                includePain = weekIndex > 12 && weekIndex % 4 == 1,
                painLocation = "left shoulder"
            )

            // OHP
            val plannedOhpId = mockRepo.insertPlannedExercise(
                PlannedExercise(
                    id = 0, workoutId = pushWorkoutId, exerciseId = ohpId,
                    targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                    targetWeight = ohpWeight, order = 1
                )
            )
            insertSetsForExercise(mockRepo, plannedOhpId, ohpWeight, reps = 10, sets = 3, rpe = 8.0f)

            // Triceps
            val plannedTricepId = mockRepo.insertPlannedExercise(
                PlannedExercise(
                    id = 0, workoutId = pushWorkoutId, exerciseId = tricepExtensionId,
                    targetSets = 3, targetReps = 15, targetRpe = 8.0f,
                    targetWeight = 25.0 + weekIndex * 0.3, order = 2
                )
            )
            insertSetsForExercise(mockRepo, plannedTricepId, weight = 25.0 + weekIndex * 0.3, reps = 15, sets = 3, rpe = 8.0f)

            // ─── DAG 3: PULL ─────────────────────────────────────────────
            val pullDate = startDate.plusWeeks(weekOffset).plusDays(4)
            val pullWorkout = createWorkout(
                date = pullDate, programId = mockProgramId, dayId = 3L, dayType = "Pull",
                sleep = (sleepBase + Random.nextInt(-2, 1)).coerceIn(4, 10),
                stress = (stressBase + Random.nextInt(-1, 3)).coerceIn(1, 10)
            )
            val pullWorkoutId = mockRepo.insertWorkout(pullWorkout)

            // Deadlift
            val plannedDeadliftId = mockRepo.insertPlannedExercise(
                PlannedExercise(
                    id = 0, workoutId = pullWorkoutId, exerciseId = deadliftId,
                    targetSets = if (isDeload) 1 else 2,
                    targetReps = 5, targetRpe = if (isDeload) 7.0f else 9.0f,
                    targetWeight = deadliftWeight, order = 0
                )
            )
            insertSetsForExercise(
                mockRepo, plannedDeadliftId, deadliftWeight, reps = 5,
                sets = if (isDeload) 1 else 2, rpe = if (isDeload) 7.0f else 9.0f,
                includePain = weekIndex > 16 && weekIndex % 5 == 2,
                painLocation = "lower back"
            )

            // Barbell Row
            val plannedRowId = mockRepo.insertPlannedExercise(
                PlannedExercise(
                    id = 0, workoutId = pullWorkoutId, exerciseId = rowId,
                    targetSets = 4, targetReps = 10, targetRpe = 8.0f,
                    targetWeight = rowWeight, order = 1
                )
            )
            insertSetsForExercise(mockRepo, plannedRowId, rowWeight, reps = 10, sets = 4, rpe = 8.0f)

            // Bicep Curl
            val plannedBicepId = mockRepo.insertPlannedExercise(
                PlannedExercise(
                    id = 0, workoutId = pullWorkoutId, exerciseId = bicepCurlId,
                    targetSets = 3, targetReps = 12, targetRpe = 9.0f,
                    targetWeight = 15.0 + weekIndex * 0.4, order = 2
                )
            )
            insertSetsForExercise(mockRepo, plannedBicepId, weight = 15.0 + weekIndex * 0.4, reps = 12, sets = 3, rpe = 9.0f)

            weekIndex++
        }
    }

    private fun createWorkout(
        date: LocalDate, programId: Long, dayId: Long, dayType: String,
        sleep: Int, stress: Int
    ): PlannedWorkout {
        return PlannedWorkout(
            id = 0L,
            scheduledDate = date,
            programId = programId,
            dayId = dayId,
            dayType = dayType,
            isCompleted = true,
            sleepQuality = sleep,
            lifeStress = stress,
            sessionFatigueRating = (1..4).random(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
    }

    private suspend fun insertSetsForExercise(
        mockRepo: MockDataRepository,
        plannedExerciseId: Long,
        weight: Double,
        reps: Int,
        sets: Int,
        rpe: Float,
        includePain: Boolean = false,
        painLocation: String = ""
    ) {
        val setList = mutableListOf<SetInput>()
        val e1RM = weight * (36.0 / (37.0 - reps))

        for (i in 1..sets) {
            val setRpe = rpe + (i * 0.5f).coerceAtMost(1.0f) // sidste sæt er hårdere
            val painLevel = if (includePain && i == sets) Random.nextInt(2, 6) else null
            val note = when {
                includePain && i == sets -> "Slight discomfort in $painLocation"
                i == 1 -> "Warm-up felt good"
                i == sets && setRpe > 9.0f -> "Grinder"
                else -> ""
            }

            setList.add(
                SetInput(
                    id = 0L,
                    plannedExerciseId = plannedExerciseId,
                    setNumber = i,
                    weight = weight,
                    reps = reps,
                    rpe = setRpe,
                    isCompleted = true,
                    note = note,
                    volume = weight * reps,
                    estimated1RM = e1RM,
                    painLevel = painLevel,
                    painLocation = if (painLevel != null) painLocation else null
                )
            )
        }
        mockRepo.insertSets(setList)
    }

    private fun Double.roundToNearest(increment: Double): Double {
        return (this / increment).roundToInt() * increment
    }
}