package com.example.mymenuapp.data.seed

import android.util.Log
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.domain.ProgressionStrategy
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

object ProgramSeedData {

    private val jsonEncoder = Json {
        ignoreUnknownKeys = true // SSOT match
        isLenient = true        // SSOT match
        encodeDefaults = true
        serializersModule = SerializersModule {
            polymorphic(ProgressionStrategy::class) {
                subclass(ProgressionStrategy.RpeAuto::class, ProgressionStrategy.RpeAuto.serializer())
                subclass(
                    ProgressionStrategy.DoubleProgression::class,
                    ProgressionStrategy.DoubleProgression.serializer()
                )
            }
        }
    }
    // Gyldig RpeAuto-JSON; preferredIncrementKg når den findes, ellers default 2.5f.
    private fun createRpeAutoJson(
        targetRpe: Float,
        targetReps: Int,
        backoffPercentage: Float = 0.85f,
        backoffSetCount: Int = 2,
        smallestIncrementKg: Float = 2.5f
    ): String {
        val strategy = ProgressionStrategy.RpeAuto(
            targetRpe = targetRpe,
            targetReps = targetReps,
            backoffPercentage = backoffPercentage,
            backoffSetCount = backoffSetCount,
            smallestIncrementKg = smallestIncrementKg
        )
        val json = jsonEncoder.encodeToString<ProgressionStrategy>(strategy)
        return json
    }

    // ----------- PPL/UL HYBRID -----------
    val allProgram = ProgramTemplate(name = "PPL/UL Hybrid", isDraft = false)

    val allDaysWithSlots = listOf(
        WorkoutDayTemplate(programId = 0L, name = "Push", orderIndex = 0) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.benchPress.id, orderIndex = 0,
                targetSets = 3, targetReps = 5, targetRpe = 9.0f,
                progressionStrategyJson = createRpeAutoJson(9.0f, 5, smallestIncrementKg = ExerciseSeedData.benchPress.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.inclinePress.id, orderIndex = 1,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.inclinePress.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.seatedFly.id, orderIndex = 2,
                targetSets = 3, targetReps = 12, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 12, smallestIncrementKg = ExerciseSeedData.seatedFly.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.lateralRaise.id, orderIndex = 3,
                targetSets = 3, targetReps = 12, targetRpe = 7.0f,
                progressionStrategyJson = createRpeAutoJson(7.0f, 12, smallestIncrementKg = ExerciseSeedData.lateralRaise.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.jmSmithPress.id, orderIndex = 4,
                targetSets = 3, targetReps = 8, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 8, smallestIncrementKg = ExerciseSeedData.jmSmithPress.preferredIncrementKg)
            )
        ),
        WorkoutDayTemplate(programId = 0L, name = "Pull", orderIndex = 1) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.deadlift.id, orderIndex = 0,
                targetSets = 2, targetReps = 5, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 5, backoffSetCount = 1, smallestIncrementKg = ExerciseSeedData.deadlift.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.wideRow.id, orderIndex = 1,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.wideRow.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.latPulldown.id, orderIndex = 2,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.latPulldown.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.rearDeltFly.id, orderIndex = 3,
                targetSets = 3, targetReps = 12, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 12, smallestIncrementKg = ExerciseSeedData.rearDeltFly.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.concentrationCurl.id, orderIndex = 4,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.concentrationCurl.preferredIncrementKg)
            )
        ),
        WorkoutDayTemplate(programId = 0L, name = "Legs", orderIndex = 2) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.seatedLegCurl.id, orderIndex = 0,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.seatedLegCurl.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.legPress.id, orderIndex = 1,
                targetSets = 2, targetReps = 8, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 8, smallestIncrementKg = ExerciseSeedData.legPress.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.calfRaise.id, orderIndex = 2,
                targetSets = 2, targetReps = 10, targetRpe = 7.0f,
                progressionStrategyJson = createRpeAutoJson(7.0f, 10, smallestIncrementKg = ExerciseSeedData.calfRaise.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.hipAdductor.id, orderIndex = 3,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.hipAdductor.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.legExtension.id, orderIndex = 4,
                targetSets = 2, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.legExtension.preferredIncrementKg)
            )
        ),
        WorkoutDayTemplate(programId = 0L, name = "Upper", orderIndex = 3) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.benchPress.id, orderIndex = 0,
                targetSets = 3, targetReps = 8, targetRpe = 7.0f,
                progressionStrategyJson = createRpeAutoJson(7.0f, 8, smallestIncrementKg = ExerciseSeedData.benchPress.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.wideRow.id, orderIndex = 1,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.wideRow.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.inclinePress.id, orderIndex = 2,
                targetSets = 3, targetReps = 8, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 8, smallestIncrementKg = ExerciseSeedData.inclinePress.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.latPulldown.id, orderIndex = 3,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.latPulldown.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.lateralRaise.id, orderIndex = 4,
                targetSets = 3, targetReps = 12, targetRpe = 7.0f,
                progressionStrategyJson = createRpeAutoJson(7.0f, 12, smallestIncrementKg = ExerciseSeedData.lateralRaise.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.vBarPushDown.id, orderIndex = 5,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.vBarPushDown.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.inclineDumbbellCurl.id, orderIndex = 6,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.inclineDumbbellCurl.preferredIncrementKg)
            )
        ),
        WorkoutDayTemplate(programId = 0L, name = "Lower", orderIndex = 4) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.seatedLegCurl.id, orderIndex = 0,
                targetSets = 2, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.seatedLegCurl.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.hackSquat.id, orderIndex = 1,
                targetSets = 2, targetReps = 5, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 5, smallestIncrementKg = ExerciseSeedData.hackSquat.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.legExtension.id, orderIndex = 2,
                targetSets = 1, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.legExtension.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.calfRaise.id, orderIndex = 3,
                targetSets = 2, targetReps = 10, targetRpe = 7.0f,
                progressionStrategyJson = createRpeAutoJson(7.0f, 10, smallestIncrementKg = ExerciseSeedData.calfRaise.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.hipAbduction.id, orderIndex = 4,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.hipAbduction.preferredIncrementKg)
            )
        )
    )

    // ----------- 5x5 STRENGTH -----------
    val fiveByFiveProgram = ProgramTemplate(name = "5x5 Strength", isDraft = false)

    val fiveByFiveDaysWithSlots = listOf(
        WorkoutDayTemplate(programId = 0L, name = "Workout A", orderIndex = 0) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.barbellSquat.id, orderIndex = 0,
                targetSets = 5, targetReps = 5, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 5, smallestIncrementKg = ExerciseSeedData.barbellSquat.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.benchPress.id, orderIndex = 1,
                targetSets = 5, targetReps = 5, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 5, smallestIncrementKg = ExerciseSeedData.benchPress.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.bentOverRow.id, orderIndex = 2,
                targetSets = 5, targetReps = 5, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 5, smallestIncrementKg = ExerciseSeedData.bentOverRow.preferredIncrementKg)
            )
        ),
        WorkoutDayTemplate(programId = 0L, name = "Workout B", orderIndex = 1) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.barbellSquat.id, orderIndex = 0,
                targetSets = 5, targetReps = 5, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 5, smallestIncrementKg = ExerciseSeedData.barbellSquat.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.dumbbellShoulderPress.id, orderIndex = 1,
                targetSets = 5, targetReps = 5, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 5, smallestIncrementKg = ExerciseSeedData.dumbbellShoulderPress.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.deadlift.id, orderIndex = 2,
                targetSets = 3, targetReps = 5, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 5, backoffSetCount = 0, smallestIncrementKg = ExerciseSeedData.deadlift.preferredIncrementKg)
            )
        )
    )

    // ----------- ARNOLD SPLIT -----------
    val arnoldProgram = ProgramTemplate(name = "Arnold Split", isDraft = false)

    val arnoldDaysWithSlots = listOf(
        WorkoutDayTemplate(programId = 0L, name = "Chest/Back", orderIndex = 0) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.benchPress.id, orderIndex = 0,
                targetSets = 4, targetReps = 8, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 8, smallestIncrementKg = ExerciseSeedData.benchPress.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.inclineDumbbellPress.id, orderIndex = 1,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.inclineDumbbellPress.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.pullUp.id, orderIndex = 2,
                targetSets = 4, targetReps = 8, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 8, smallestIncrementKg = ExerciseSeedData.pullUp.preferredIncrementKg)
            )
        ),
        WorkoutDayTemplate(programId = 0L, name = "Shoulders/Arms", orderIndex = 1) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.dumbbellShoulderPress.id, orderIndex = 0,
                targetSets = 4, targetReps = 8, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 8, smallestIncrementKg = ExerciseSeedData.dumbbellShoulderPress.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.ezBarCurl.id, orderIndex = 1,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.ezBarCurl.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.skullCrusher.id, orderIndex = 2,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.skullCrusher.preferredIncrementKg)
            )
        ),
        WorkoutDayTemplate(programId = 0L, name = "Legs", orderIndex = 2) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.barbellSquat.id, orderIndex = 0,
                targetSets = 4, targetReps = 8, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 8, smallestIncrementKg = ExerciseSeedData.barbellSquat.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.rdl.id, orderIndex = 1,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.rdl.preferredIncrementKg)
            )
        )
    )

    // ----------- BRO SPLIT -----------
    val broSplitProgram = ProgramTemplate(name = "Bro Split", isDraft = false)

    val broSplitDaysWithSlots = listOf(
        WorkoutDayTemplate(programId = 0L, name = "Chest", orderIndex = 0) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.benchPress.id, orderIndex = 0,
                targetSets = 4, targetReps = 8, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 8, smallestIncrementKg = ExerciseSeedData.benchPress.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.dips.id, orderIndex = 1,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.dips.preferredIncrementKg)
            )
        ),
        WorkoutDayTemplate(programId = 0L, name = "Back", orderIndex = 1) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.pullUp.id, orderIndex = 0,
                targetSets = 4, targetReps = 8, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 8, smallestIncrementKg = ExerciseSeedData.pullUp.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.bentOverRow.id, orderIndex = 1,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.bentOverRow.preferredIncrementKg)
            )
        ),
        WorkoutDayTemplate(programId = 0L, name = "Legs", orderIndex = 2) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.barbellSquat.id, orderIndex = 0,
                targetSets = 4, targetReps = 8, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 8, smallestIncrementKg = ExerciseSeedData.barbellSquat.preferredIncrementKg)
            )
        )
    )

    // ----------- PPL CLASSIC -----------
    val pplClassicProgram = ProgramTemplate(name = "Push Pull Legs", isDraft = false)

    val pplClassicDaysWithSlots = listOf(
        WorkoutDayTemplate(programId = 0L, name = "Push", orderIndex = 0) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.benchPress.id, orderIndex = 0,
                targetSets = 4, targetReps = 8, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 8, smallestIncrementKg = ExerciseSeedData.benchPress.preferredIncrementKg)
            )
        ),
        WorkoutDayTemplate(programId = 0L, name = "Pull", orderIndex = 1) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.pullUp.id, orderIndex = 0,
                targetSets = 4, targetReps = 8, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 8, smallestIncrementKg = ExerciseSeedData.pullUp.preferredIncrementKg)
            )
        ),
        WorkoutDayTemplate(programId = 0L, name = "Legs", orderIndex = 2) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.barbellSquat.id, orderIndex = 0,
                targetSets = 4, targetReps = 8, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 8, smallestIncrementKg = ExerciseSeedData.barbellSquat.preferredIncrementKg)
            )
        )
    )

    // ----------- FULL BODY 3X -----------
    val fullBodyClassicProgram = ProgramTemplate(name = "Full Body 3x", isDraft = false)

    val fullBodyClassicDaysWithSlots = listOf(
        WorkoutDayTemplate(programId = 0L, name = "Day A", orderIndex = 0) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.barbellSquat.id, orderIndex = 0,
                targetSets = 3, targetReps = 5, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 5, smallestIncrementKg = ExerciseSeedData.barbellSquat.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.benchPress.id, orderIndex = 1,
                targetSets = 3, targetReps = 8, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 8, smallestIncrementKg = ExerciseSeedData.benchPress.preferredIncrementKg)
            )
        ),
        WorkoutDayTemplate(programId = 0L, name = "Day B", orderIndex = 1) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.deadlift.id, orderIndex = 0,
                targetSets = 3, targetReps = 5, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 5, backoffSetCount = 0, smallestIncrementKg = ExerciseSeedData.deadlift.preferredIncrementKg)
            )
        ),
        WorkoutDayTemplate(programId = 0L, name = "Day C", orderIndex = 2) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.legPress.id, orderIndex = 0,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.legPress.preferredIncrementKg)
            )
        )
    )

    // ----------- 5-DAGS UPPER/LOWER BÆNKPRES SPECIAL -----------
    val upperLowerBenchProgram = ProgramTemplate(name = "Upper/Lower Bench Special", isDraft = false)

    val upperLowerBenchDaysWithSlots = listOf(
        // ═══════════════════════════════════════════════════════
        // DAG 1: UPPER 1 (Bænkpres Styrke)
        // ═══════════════════════════════════════════════════════
        WorkoutDayTemplate(programId = 0L, name = "Upper 1 - Strength", orderIndex = 0) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.benchPress.id, orderIndex = 0,
                targetSets = 3, targetReps = 5, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(
                    targetRpe = 8.0f, targetReps = 5,
                    backoffSetCount = 2, // Top-sæt + 2 back-offs
                    smallestIncrementKg = ExerciseSeedData.benchPress.preferredIncrementKg
                )
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.wideRow.id, orderIndex = 1,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.wideRow.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.inclinePress.id, orderIndex = 2,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.inclinePress.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.latPulldown.id, orderIndex = 3,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.latPulldown.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.jmSmithPress.id, orderIndex = 4,
                targetSets = 3, targetReps = 8, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 8, smallestIncrementKg = ExerciseSeedData.jmSmithPress.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.lateralRaise.id, orderIndex = 5,
                targetSets = 3, targetReps = 12, targetRpe = 7.0f,
                progressionStrategyJson = createRpeAutoJson(7.0f, 12, smallestIncrementKg = ExerciseSeedData.lateralRaise.preferredIncrementKg)
            )
        ),

        // ═══════════════════════════════════════════════════════
        // DAG 2: LOWER 1 (Hack Squat & Quads Fokus)
        // ═══════════════════════════════════════════════════════
        WorkoutDayTemplate(programId = 0L, name = "Lower 1 - Quads", orderIndex = 1) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.seatedLegCurl.id, orderIndex = 0,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.seatedLegCurl.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.hackSquat.id, orderIndex = 1,
                targetSets = 3, targetReps = 5, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(
                    targetRpe = 8.0f, targetReps = 5,
                    backoffSetCount = 3, // Top-sæt + 3 back-offs
                    smallestIncrementKg = ExerciseSeedData.hackSquat.preferredIncrementKg
                )
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.legExtension.id, orderIndex = 2,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.legExtension.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.hipAdductor.id, orderIndex = 3,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.hipAdductor.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.calfRaise.id, orderIndex = 4,
                targetSets = 3, targetReps = 12, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 12, smallestIncrementKg = ExerciseSeedData.calfRaise.preferredIncrementKg)
            )
        ),

        // ═══════════════════════════════════════════════════════
        // DAG 3: UPPER 2 (Bænkpres Volumen & Hypertrofi)
        // ═══════════════════════════════════════════════════════
        WorkoutDayTemplate(programId = 0L, name = "Upper 2 - Volume", orderIndex = 2) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.benchPress.id, orderIndex = 0,
                targetSets = 4, targetReps = 8, targetRpe = 8.0f, // Volumen-dag, straight sets
                progressionStrategyJson = createRpeAutoJson(
                    targetRpe = 8.0f, targetReps = 8,
                    backoffSetCount = 0, // Ingen backoffs, 4 arbejds-sæt
                    smallestIncrementKg = ExerciseSeedData.benchPress.preferredIncrementKg
                )
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.latPulldown.id, orderIndex = 1,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.latPulldown.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.seatedFly.id, orderIndex = 2,
                targetSets = 3, targetReps = 12, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 12, smallestIncrementKg = ExerciseSeedData.seatedFly.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.rearDeltFly.id, orderIndex = 3,
                targetSets = 3, targetReps = 12, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 12, smallestIncrementKg = ExerciseSeedData.rearDeltFly.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.vBarPushDown.id, orderIndex = 4,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.vBarPushDown.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.inclineDumbbellCurl.id, orderIndex = 5,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.inclineDumbbellCurl.preferredIncrementKg)
            )
        ),

        // ═══════════════════════════════════════════════════════
        // DAG 4: LOWER 2 (Hinge & Leg Press Fokus)
        // ═══════════════════════════════════════════════════════
        WorkoutDayTemplate(programId = 0L, name = "Lower 2 - Hinge", orderIndex = 3) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.rdl.id, orderIndex = 0,
                targetSets = 3, targetReps = 8, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(
                    targetRpe = 8.0f, targetReps = 8,
                    backoffSetCount = 2, // Top-sæt + back-offs
                    smallestIncrementKg = ExerciseSeedData.rdl.preferredIncrementKg
                )
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.legPress.id, orderIndex = 1,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.legPress.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.seatedLegCurl.id, orderIndex = 2,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.seatedLegCurl.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.hipAbduction.id, orderIndex = 3,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.hipAbduction.preferredIncrementKg)
            )
            // Cable Crunches er udeladt – findes ikke i ExerciseSeedData endnu
        ),

        // ═══════════════════════════════════════════════════════
        // DAG 5: UPPER 3 (Bænkpres Teknik/Speed + Skuldre/Arme)
        // ═══════════════════════════════════════════════════════
        WorkoutDayTemplate(programId = 0L, name = "Upper 3 - Speed", orderIndex = 4) to listOf(
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.benchPress.id, orderIndex = 0,
                targetSets = 3, targetReps = 5, targetRpe = 7.0f, // Speed work – lavere RPE
                progressionStrategyJson = createRpeAutoJson(
                    targetRpe = 7.0f, targetReps = 5,
                    backoffSetCount = 0, // Speed work, ingen backoffs
                    smallestIncrementKg = ExerciseSeedData.benchPress.preferredIncrementKg
                )
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.wideRow.id, orderIndex = 1,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.wideRow.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.lateralRaise.id, orderIndex = 2,
                targetSets = 3, targetReps = 12, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 12, smallestIncrementKg = ExerciseSeedData.lateralRaise.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.concentrationCurl.id, orderIndex = 3,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.concentrationCurl.preferredIncrementKg)
            ),
            ExerciseSlot(
                workoutDayId = 0L, exerciseId = ExerciseSeedData.vBarPushDown.id, orderIndex = 4,
                targetSets = 3, targetReps = 10, targetRpe = 8.0f,
                progressionStrategyJson = createRpeAutoJson(8.0f, 10, smallestIncrementKg = ExerciseSeedData.vBarPushDown.preferredIncrementKg)
            )
        )
    )

    // ----------- DEN MAGISKE SAMLE-LISTE -----------
    val allPreMadePrograms = listOf(
        allProgram to allDaysWithSlots,
        fiveByFiveProgram to fiveByFiveDaysWithSlots,
        arnoldProgram to arnoldDaysWithSlots,
        broSplitProgram to broSplitDaysWithSlots,
        pplClassicProgram to pplClassicDaysWithSlots,
        fullBodyClassicProgram to fullBodyClassicDaysWithSlots,
        upperLowerBenchProgram to upperLowerBenchDaysWithSlots // ← NY TILFØJET
    )
}