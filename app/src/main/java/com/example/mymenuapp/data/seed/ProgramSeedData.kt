package com.example.mymenuapp.data.seed

import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate

object ProgramSeedData {

    // ----------- PPL/UL HYBRID -----------
    val allProgram = ProgramTemplate(name = "PPL/UL Hybrid", isDraft = false)

    val allDaysWithSlots = listOf(
        WorkoutDayTemplate(programId = 0L, name = "Push", orderIndex = 0) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.benchPress.id, orderIndex = 0, targetSets = 3, targetReps = 5, targetRpe = 9.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.inclinePress.id, orderIndex = 1, targetSets = 3, targetReps = 10, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.seatedFly.id, orderIndex = 2, targetSets = 3, targetReps = 12, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.lateralRaise.id, orderIndex = 3, targetSets = 3, targetReps = 12, targetRpe = 7.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.jmSmithPress.id, orderIndex = 4, targetSets = 3, targetReps = 8, targetRpe = 8.0f)
        ),
        WorkoutDayTemplate(programId = 0L, name = "Pull", orderIndex = 1) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.deadlift.id, orderIndex = 0, targetSets = 2, targetReps = 5, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.wideRow.id, orderIndex = 1, targetSets = 3, targetReps = 10, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.latPulldown.id, orderIndex = 2, targetSets = 3, targetReps = 10, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.rearDeltFly.id, orderIndex = 3, targetSets = 3, targetReps = 12, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.concentrationCurl.id, orderIndex = 4, targetSets = 3, targetReps = 10, targetRpe = 8.0f)
        ),
        WorkoutDayTemplate(programId = 0L, name = "Legs", orderIndex = 2) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.seatedLegCurl.id, orderIndex = 0, targetSets = 3, targetReps = 10, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.legPress.id, orderIndex = 1, targetSets = 2, targetReps = 8, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.calfRaise.id, orderIndex = 2, targetSets = 2, targetReps = 10, targetRpe = 7.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.hipAdductor.id, orderIndex = 3, targetSets = 3, targetReps = 10, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.legExtension.id, orderIndex = 4, targetSets = 2, targetReps = 10, targetRpe = 8.0f)
        ),
        WorkoutDayTemplate(programId = 0L, name = "Upper", orderIndex = 3) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.benchPress.id, orderIndex = 0, targetSets = 3, targetReps = 8, targetRpe = 7.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.wideRow.id, orderIndex = 1, targetSets = 3, targetReps = 10, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.inclinePress.id, orderIndex = 2, targetSets = 3, targetReps = 8, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.latPulldown.id, orderIndex = 3, targetSets = 3, targetReps = 10, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.lateralRaise.id, orderIndex = 4, targetSets = 3, targetReps = 12, targetRpe = 7.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.vBarPushDown.id, orderIndex = 5, targetSets = 3, targetReps = 10, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.inclineDumbbellCurl.id, orderIndex = 6, targetSets = 3, targetReps = 10, targetRpe = 8.0f)
        ),
        WorkoutDayTemplate(programId = 0L, name = "Lower", orderIndex = 4) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.seatedLegCurl.id, orderIndex = 0, targetSets = 2, targetReps = 10, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.hackSquat.id, orderIndex = 1, targetSets = 2, targetReps = 5, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.legExtension.id, orderIndex = 2, targetSets = 1, targetReps = 10, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.calfRaise.id, orderIndex = 3, targetSets = 2, targetReps = 10, targetRpe = 7.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.hipAbduction.id, orderIndex = 4, targetSets = 3, targetReps = 10, targetRpe = 8.0f)
        )
    )

    // ----------- 5x5 STRENGTH -----------
    val fiveByFiveProgram = ProgramTemplate(name = "5x5 Strength", isDraft = false)

    val fiveByFiveDaysWithSlots = listOf(
        WorkoutDayTemplate(programId = 0L, name = "Workout A", orderIndex = 0) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.barbellSquat.id, orderIndex = 0, targetSets = 5, targetReps = 5, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.benchPress.id, orderIndex = 1, targetSets = 5, targetReps = 5, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.bentOverRow.id, orderIndex = 2, targetSets = 5, targetReps = 5, targetRpe = 8.0f)
        ),
        WorkoutDayTemplate(programId = 0L, name = "Workout B", orderIndex = 1) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.barbellSquat.id, orderIndex = 0, targetSets = 5, targetReps = 5, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.dumbbellShoulderPress.id, orderIndex = 1, targetSets = 5, targetReps = 5, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.deadlift.id, orderIndex = 2, targetSets = 3, targetReps = 5, targetRpe = 8.0f)
        )
    )

    // ----------- ARNOLD SPLIT -----------
    val arnoldProgram = ProgramTemplate(name = "Arnold Split", isDraft = false)

    val arnoldDaysWithSlots = listOf(
        WorkoutDayTemplate(programId = 0L, name = "Chest/Back", orderIndex = 0) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.benchPress.id, orderIndex = 0, targetSets = 4, targetReps = 8, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.inclineDumbbellPress.id, orderIndex = 1, targetSets = 3, targetReps = 10, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.pullUp.id, orderIndex = 2, targetSets = 4, targetReps = 8, targetRpe = 8.0f)
        ),
        WorkoutDayTemplate(programId = 0L, name = "Shoulders/Arms", orderIndex = 1) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.dumbbellShoulderPress.id, orderIndex = 0, targetSets = 4, targetReps = 8, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.ezBarCurl.id, orderIndex = 1, targetSets = 3, targetReps = 10, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.skullCrusher.id, orderIndex = 2, targetSets = 3, targetReps = 10, targetRpe = 8.0f)
        ),
        WorkoutDayTemplate(programId = 0L, name = "Legs", orderIndex = 2) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.barbellSquat.id, orderIndex = 0, targetSets = 4, targetReps = 8, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.rdl.id, orderIndex = 1, targetSets = 3, targetReps = 10, targetRpe = 8.0f)
        )
    )

    // ----------- BRO SPLIT -----------
    val broSplitProgram = ProgramTemplate(name = "Bro Split", isDraft = false)

    val broSplitDaysWithSlots = listOf(
        WorkoutDayTemplate(programId = 0L, name = "Chest", orderIndex = 0) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.benchPress.id, orderIndex = 0, targetSets = 4, targetReps = 8, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.dips.id, orderIndex = 1, targetSets = 3, targetReps = 10, targetRpe = 8.0f)
        ),
        WorkoutDayTemplate(programId = 0L, name = "Back", orderIndex = 1) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.pullUp.id, orderIndex = 0, targetSets = 4, targetReps = 8, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.bentOverRow.id, orderIndex = 1, targetSets = 3, targetReps = 10, targetRpe = 8.0f)
        ),
        WorkoutDayTemplate(programId = 0L, name = "Legs", orderIndex = 2) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.barbellSquat.id, orderIndex = 0, targetSets = 4, targetReps = 8, targetRpe = 8.0f)
        )
    )

    // ----------- PPL CLASSIC -----------
    val pplClassicProgram = ProgramTemplate(name = "Push Pull Legs", isDraft = false)

    val pplClassicDaysWithSlots = listOf(
        WorkoutDayTemplate(programId = 0L, name = "Push", orderIndex = 0) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.benchPress.id, orderIndex = 0, targetSets = 4, targetReps = 8, targetRpe = 8.0f)
        ),
        WorkoutDayTemplate(programId = 0L, name = "Pull", orderIndex = 1) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.pullUp.id, orderIndex = 0, targetSets = 4, targetReps = 8, targetRpe = 8.0f)
        ),
        WorkoutDayTemplate(programId = 0L, name = "Legs", orderIndex = 2) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.barbellSquat.id, orderIndex = 0, targetSets = 4, targetReps = 8, targetRpe = 8.0f)
        )
    )

    // ----------- FULL BODY 3X -----------
    val fullBodyClassicProgram = ProgramTemplate(name = "Full Body 3x", isDraft = false)

    val fullBodyClassicDaysWithSlots = listOf(
        WorkoutDayTemplate(programId = 0L, name = "Day A", orderIndex = 0) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.barbellSquat.id, orderIndex = 0, targetSets = 3, targetReps = 5, targetRpe = 8.0f),
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.benchPress.id, orderIndex = 1, targetSets = 3, targetReps = 8, targetRpe = 8.0f)
        ),
        WorkoutDayTemplate(programId = 0L, name = "Day B", orderIndex = 1) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.deadlift.id, orderIndex = 0, targetSets = 3, targetReps = 5, targetRpe = 8.0f)
        ),
        WorkoutDayTemplate(programId = 0L, name = "Day C", orderIndex = 2) to listOf(
            ExerciseSlot(workoutDayId = 0L, exerciseId = ExerciseSeedData.legPress.id, orderIndex = 0, targetSets = 3, targetReps = 10, targetRpe = 8.0f)
        )
    )

    // ----------- DEN MAGISKE SAMLE-LISTE -----------
    val allPreMadePrograms = listOf(
        allProgram to allDaysWithSlots,
        fiveByFiveProgram to fiveByFiveDaysWithSlots,
        arnoldProgram to arnoldDaysWithSlots,
        broSplitProgram to broSplitDaysWithSlots,
        pplClassicProgram to pplClassicDaysWithSlots,
        fullBodyClassicProgram to fullBodyClassicDaysWithSlots
    )
}