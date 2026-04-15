package com.example.mymenuapp.domain

import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.repository.MockDataRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

object MockDataInjector {

    suspend fun inject6WeeksOfData(mockRepo: MockDataRepository) = withContext(Dispatchers.IO) {

        // ═══════════════════════════════════════════════════════════
        // 1. OPRET ØVELSER (Med korrekte Big Three navne)
        // ═══════════════════════════════════════════════════════════

        val squatId = 9001L
        val benchId = 9002L
        val deadliftId = 9003L
        val rowId = 9004L
        val ohpId = 9005L
        val legCurlId = 9006L
        val bicepCurlId = 9007L
        val tricepExtensionId = 9008L

        // Big Three - skal matche navne i AnalyticsViewModel
        mockRepo.insertExercise(
            Exercise(
                id = squatId,
                name = "Barbell Back Squat",
                primaryMuscles = listOf(MuscleGroup.QUADS),
                secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
                isCustom = false,
                equipment = com.example.mymenuapp.data.models.EquipmentType.BARBELL
            )
        )

        mockRepo.insertExercise(
            Exercise(
                id = benchId,
                name = "Flat Barbell Bench Press",
                primaryMuscles = listOf(MuscleGroup.CHEST),
                secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
                isCustom = false,
                equipment = com.example.mymenuapp.data.models.EquipmentType.BARBELL
            )
        )

        mockRepo.insertExercise(
            Exercise(
                id = deadliftId,
                name = "Deadlift",
                primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.HAMSTRINGS),
                secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.CORE),
                isCustom = false,
                equipment = com.example.mymenuapp.data.models.EquipmentType.BARBELL
            )
        )

        // Assistance øvelser for muscle heatmap variation
        mockRepo.insertExercise(
            Exercise(
                id = rowId,
                name = "Barbell Row",
                primaryMuscles = listOf(MuscleGroup.BACK),
                secondaryMuscles = listOf(MuscleGroup.BICEPS),
                isCustom = false,
                equipment = com.example.mymenuapp.data.models.EquipmentType.BARBELL
            )
        )

        mockRepo.insertExercise(
            Exercise(
                id = ohpId,
                name = "Overhead Press",
                primaryMuscles = listOf(MuscleGroup.SHOULDERS),
                secondaryMuscles = listOf(MuscleGroup.TRICEPS),
                isCustom = false,
                equipment = com.example.mymenuapp.data.models.EquipmentType.BARBELL
            )
        )

        mockRepo.insertExercise(
            Exercise(
                id = legCurlId,
                name = "Leg Curl",
                primaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
                secondaryMuscles = emptyList(),
                isCustom = false,
                equipment = com.example.mymenuapp.data.models.EquipmentType.MACHINE
            )
        )

        mockRepo.insertExercise(
            Exercise(
                id = bicepCurlId,
                name = "Bicep Curl",
                primaryMuscles = listOf(MuscleGroup.BICEPS),
                secondaryMuscles = emptyList(),
                isCustom = false,
                equipment = com.example.mymenuapp.data.models.EquipmentType.DUMBBELL
            )
        )

        mockRepo.insertExercise(
            Exercise(
                id = tricepExtensionId,
                name = "Tricep Extension",
                primaryMuscles = listOf(MuscleGroup.TRICEPS),
                secondaryMuscles = emptyList(),
                isCustom = false,
                equipment = com.example.mymenuapp.data.models.EquipmentType.CABLE
            )
        )

        val startDate = LocalDate.now().minusWeeks(6)
        val mockProgramId = 999L

        // ═══════════════════════════════════════════════════════════
        // 2. GENERER 6 UKER (Push/Pull/Legs split)
        // ═══════════════════════════════════════════════════════════

        for (week in 0 until 6) {
            val weekOffset = week.toLong()

            // Beregn vægte med progression
            val squatWeight = 100.0 + (week * 2.5)
            val benchWeight = 80.0 + (week * 2.5)
            val deadliftWeight = 140.0 + (week * 5.0)
            val rowWeight = 60.0 + (week * 2.5)
            val ohpWeight = 50.0 + (week * 1.25)

            // ─────────────────────────────────────────────────────────────
            // DAG 1: LEGS (Squat + Leg Curl)
            // ─────────────────────────────────────────────────────────────
            val legDate = startDate.plusWeeks(weekOffset)
            val legWorkout = createWorkout(
                date = legDate,
                programId = mockProgramId,
                dayId = 1L,
                dayType = "Legs",
                sleep = listOf(7, 8).random(),
                stress = listOf(3, 4, 5).random()
            )
            val legWorkoutId = mockRepo.insertWorkout(legWorkout)

            // Squat - 3 sæt af 5 (RPE 8)
            val plannedSquatId = mockRepo.insertPlannedExercise(
                PlannedExercise(
                    id = 0,
                    workoutId = legWorkoutId,
                    exerciseId = squatId,
                    targetSets = 3,
                    targetReps = 5,
                    targetRpe = 8.0f,
                    targetWeight = squatWeight,
                    order = 0
                )
            )
            insertSetsForExercise(mockRepo, plannedSquatId, squatWeight, reps = 5, sets = 3, rpe = 8.0f)

            // Leg Curl - 3 sæt af 12 (RPE 7)
            val plannedLegCurlId = mockRepo.insertPlannedExercise(
                PlannedExercise(
                    id = 0,
                    workoutId = legWorkoutId,
                    exerciseId = legCurlId,
                    targetSets = 3,
                    targetReps = 12,
                    targetRpe = 7.0f,
                    targetWeight = 40.0 + week,
                    order = 1
                )
            )
            insertSetsForExercise(mockRepo, plannedLegCurlId, weight = 40.0 + week, reps = 12, sets = 3, rpe = 7.0f)

            // ─────────────────────────────────────────────────────────────
            // DAG 2: PUSH (Bench + OHP + Triceps)
            // ─────────────────────────────────────────────────────────────
            val pushDate = startDate.plusWeeks(weekOffset).plusDays(2)
            val pushWorkout = createWorkout(
                date = pushDate,
                programId = mockProgramId,
                dayId = 2L,
                dayType = "Push",
                sleep = listOf(6, 7, 8).random(),
                stress = listOf(4, 5, 6).random()
            )
            val pushWorkoutId = mockRepo.insertWorkout(pushWorkout)

            // Bench Press - 4 sæt af 8 (RPE 9)
            val plannedBenchId = mockRepo.insertPlannedExercise(
                PlannedExercise(
                    id = 0,
                    workoutId = pushWorkoutId,
                    exerciseId = benchId,
                    targetSets = 4,
                    targetReps = 8,
                    targetRpe = 9.0f,
                    targetWeight = benchWeight,
                    order = 0
                )
            )
            insertSetsForExercise(mockRepo, plannedBenchId, benchWeight, reps = 8, sets = 4, rpe = 9.0f)

            // Overhead Press - 3 sæt af 10 (RPE 8)
            val plannedOhpId = mockRepo.insertPlannedExercise(
                PlannedExercise(
                    id = 0,
                    workoutId = pushWorkoutId,
                    exerciseId = ohpId,
                    targetSets = 3,
                    targetReps = 10,
                    targetRpe = 8.0f,
                    targetWeight = ohpWeight,
                    order = 1
                )
            )
            insertSetsForExercise(mockRepo, plannedOhpId, ohpWeight, reps = 10, sets = 3, rpe = 8.0f)

            // Tricep Extension - 3 sæt af 15 (RPE 8)
            val plannedTricepId = mockRepo.insertPlannedExercise(
                PlannedExercise(
                    id = 0,
                    workoutId = pushWorkoutId,
                    exerciseId = tricepExtensionId,
                    targetSets = 3,
                    targetReps = 15,
                    targetRpe = 8.0f,
                    targetWeight = 25.0 + week,
                    order = 2
                )
            )
            insertSetsForExercise(mockRepo, plannedTricepId, weight = 25.0 + week, reps = 15, sets = 3, rpe = 8.0f)

            // ─────────────────────────────────────────────────────────────
            // DAG 3: PULL (Deadlift + Row + Biceps)
            // ─────────────────────────────────────────────────────────────
            val pullDate = startDate.plusWeeks(weekOffset).plusDays(4)
            val pullWorkout = createWorkout(
                date = pullDate,
                programId = mockProgramId,
                dayId = 3L,
                dayType = "Pull",
                sleep = listOf(5, 6, 7).random(),
                stress = listOf(3, 5, 7).random()
            )
            val pullWorkoutId = mockRepo.insertWorkout(pullWorkout)

            // Deadlift - 2 sæt af 5 (RPE 9)
            val plannedDeadliftId = mockRepo.insertPlannedExercise(
                PlannedExercise(
                    id = 0,
                    workoutId = pullWorkoutId,
                    exerciseId = deadliftId,
                    targetSets = 2,
                    targetReps = 5,
                    targetRpe = 9.0f,
                    targetWeight = deadliftWeight,
                    order = 0
                )
            )
            insertSetsForExercise(mockRepo, plannedDeadliftId, deadliftWeight, reps = 5, sets = 2, rpe = 9.0f)

            // Barbell Row - 4 sæt af 10 (RPE 8)
            val plannedRowId = mockRepo.insertPlannedExercise(
                PlannedExercise(
                    id = 0,
                    workoutId = pullWorkoutId,
                    exerciseId = rowId,
                    targetSets = 4,
                    targetReps = 10,
                    targetRpe = 8.0f,
                    targetWeight = rowWeight,
                    order = 1
                )
            )
            insertSetsForExercise(mockRepo, plannedRowId, rowWeight, reps = 10, sets = 4, rpe = 8.0f)

            // Bicep Curl - 3 sæt af 12 (RPE 9)
            val plannedBicepId = mockRepo.insertPlannedExercise(
                PlannedExercise(
                    id = 0,
                    workoutId = pullWorkoutId,
                    exerciseId = bicepCurlId,
                    targetSets = 3,
                    targetReps = 12,
                    targetRpe = 9.0f,
                    targetWeight = 15.0 + (week * 0.5),
                    order = 2
                )
            )
            insertSetsForExercise(mockRepo, plannedBicepId, weight = 15.0 + (week * 0.5), reps = 12, sets = 3, rpe = 9.0f)
        }
    }

    private fun createWorkout(
        date: LocalDate,
        programId: Long,
        dayId: Long,
        dayType: String,
        sleep: Int,
        stress: Int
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
        rpe: Float   // ✅ ændret til Float
    ) {
        val setList = mutableListOf<SetInput>()

        // Brzycki formel: 1RM = weight * (36 / (37 - reps))
        val e1RM = weight * (36.0 / (37.0 - reps))

        for (i in 1..sets) {
            setList.add(
                SetInput(
                    id = 0L,
                    plannedExerciseId = plannedExerciseId,
                    setNumber = i,
                    weight = weight,
                    reps = reps,
                    rpe = rpe,
                    isCompleted = true,
                    volume = weight * reps,
                    estimated1RM = e1RM
                )
            )
        }
        mockRepo.insertSets(setList)
    }
}