package com.example.mymenuapp.data.seed

import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup

object ExerciseSeedData {

    // ===================== CHEST & PUSH =====================
    val benchPress = Exercise(
        id = 1L, name = "Flat Barbell Bench Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.BARBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val inclineBarbellBench = Exercise(
        id = 48L, name = "Incline Barbell Bench Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS),
        equipment = EquipmentType.BARBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val inclineDumbbellPress = Exercise(
        id = 35L, name = "Incline Dumbbell Bench Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val dumbbellBenchPress = Exercise(
        id = 49L, name = "Flat Dumbbell Bench Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val inclinePressTechnogym = Exercise(
        id = 2L, name = "Incline Chest Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        preferredIncrementKg = 2.5f

    )
    val inclinePress = inclinePressTechnogym


    val chestPressMatrix = Exercise(
        id = 50L, name = "Chest Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )
    val chestPressHammer = Exercise(
        id = 51L, name = "Iso-Lateral Chest Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        preferredIncrementKg = 1.25f
    )
    val chestPressCybex = Exercise(
        id = 52L, name = "Chest Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        preferredIncrementKg = 2.5f
    )
    val seatedFly = Exercise(
        id = 3L, name = "Seated Machine Fly",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )
    val cableCrossover = Exercise(
        id = 32L, name = "Cable Crossover",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
        equipment = EquipmentType.CABLE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val pecDeck = Exercise(
        id = 53L, name = "Pec Deck Fly",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = null,
        preferredIncrementKg = 2.5f
    )

    // ===================== BACK & PULL =====================
    val deadlift = Exercise(
        id = 6L, name = "Deadlift",
        primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.HAMSTRINGS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.QUADS),
        equipment = EquipmentType.BARBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val sumoDeadlift = Exercise(
        id = 54L, name = "Sumo Deadlift",
        primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.BARBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val rackPull = Exercise(
        id = 55L, name = "Rack Pull",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES),
        equipment = EquipmentType.BARBELL,
        brand = null,
        preferredIncrementKg = 5.0f
    )
    val wideRow = Exercise(
        id = 7L, name = "Wide Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )
    val seatedRowMatrix = Exercise(
        id = 56L, name = "Seated Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )
    val lowRowHammer = Exercise(
        id = 57L, name = "Iso-Lateral Low Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        preferredIncrementKg = 1.25f
    )
    val latPulldown = Exercise(
        id = 8L, name = "Lat Pulldown",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.CABLE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )
    val latPulldownCybex = Exercise(
        id = 58L, name = "Lat Pulldown",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "CYBEX",
        preferredIncrementKg = 2.5f
    )
    val seatedCableRow = Exercise(
        id = 21L, name = "Seated Cable Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.CABLE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val bentOverRow = Exercise(
        id = 26L, name = "Barbell Bent Over Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.BARBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val chestSupportedRow = Exercise(
        id = 59L, name = "Chest Supported Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val tBarRow = Exercise(
        id = 39L, name = "T-Bar Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        preferredIncrementKg = 2.5f
    )
    val assistedPullUp = Exercise(
        id = 25L, name = "Assisted Pull-up",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val pullUp = Exercise(
        id = 38L, name = "Pull-up",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        preferredIncrementKg = 0f
    )
    val rearDeltFly = Exercise(
        id = 9L, name = "Rear Delt Fly",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.BACK),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )
    val straightArmPulldown = Exercise(
        id = 60L, name = "Straight Arm Pulldown",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        preferredIncrementKg = 2.5f
    )

    // ===================== SHOULDERS =====================
    val lateralRaise = Exercise(
        id = 4L, name = "Cable Lateral Raise",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        preferredIncrementKg = 1.25f
    )
    val dumbbellLateralRaise = Exercise(
        id = 61L, name = "Dumbbell Lateral Raise",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val matrixmachineLateralRaise = Exercise(
        id = 62L, name = "Machine Lateral Raise",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )
    val hammerstengthmachineLateralRaise = Exercise(
        id = 129L, name = "Machine Lateral Raise",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        preferredIncrementKg = 2.5f
    )
    val machineShoulderPress = Exercise(
        id = 23L, name = "Seated Shoulder Press",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS),
        equipment = EquipmentType.MACHINE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val shoulderPressHammer = Exercise(
        id = 63L, name = "Shoulder Press",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 1.25f
    )
    val dumbbellShoulderPress = Exercise(
        id = 40L, name = "Dumbbell Shoulder Press",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val facePull = Exercise(
        id = 24L, name = "Cable Face Pull",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.BACK),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val uprightRow = Exercise(
        id = 41L, name = "Barbell Upright Row",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.BACK),
        equipment = EquipmentType.BARBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val cableYRaise = Exercise(
        id = 64L, name = "Cable Y-Raise",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        preferredIncrementKg = 1.25f
    )

    // ===================== TRICEPS =====================
    val jmSmithPress = Exercise(
        id = 5L, name = "JM Press Smith",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = listOf(MuscleGroup.CHEST),
        equipment = EquipmentType.MACHINE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val closeGripBench = Exercise(
        id = 65L, name = "Close Grip Bench Press",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = listOf(MuscleGroup.CHEST),
        equipment = EquipmentType.BARBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val vBarPushDown = Exercise(
        id = 18L, name = "V-Bar Pushdown Seated",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val straightBarPushdown = Exercise(
        id = 29L, name = "Straight Bar Pushdown",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val ropePushdown = Exercise(
        id = 66L, name = "Rope Pushdown",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val overheadExtension = Exercise(
        id = 67L, name = "Overhead Cable Extension",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val machineDip = Exercise(
        id = 27L, name = "Machine Chest Dip",
        primaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val dips = Exercise(
        id = 36L, name = "Bodyweight Dip",
        primaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        preferredIncrementKg = 0f
    )
    val skullCrusher = Exercise(
        id = 43L, name = "Skull Crusher",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BARBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val dumbbellKickback = Exercise(
        id = 68L, name = "Dumbbell Kickback",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )

    // ===================== BICEPS =====================
    val concentrationCurl = Exercise(
        id = 10L, name = "Concentration Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val inclineDumbbellCurl = Exercise(
        id = 19L, name = "Incline Dumbbell Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val hammerCurl = Exercise(
        id = 28L, name = "Hammer Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val ezBarCurl = Exercise(
        id = 42L, name = "EZ-Bar Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BARBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val cableCurl = Exercise(
        id = 69L, name = "Cable Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val preacherCurl = Exercise(
        id = 70L, name = "Preacher Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val dragCurl = Exercise(
        id = 71L, name = "Drag Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
        equipment = EquipmentType.BARBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )

    // ===================== LEGS (QUADS) =====================
    val barbellSquat = Exercise(
        id = 20L, name = "Barbell Back Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.BACK),
        equipment = EquipmentType.BARBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val frontSquat = Exercise(
        id = 72L, name = "Barbell Front Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.GLUTES),
        equipment = EquipmentType.BARBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val hackSquat = Exercise(
        id = 16L, name = "Hack Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )

    val watsonHackSquat = Exercise(
        id = 130L, name = "Hack Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = "WATSON",
        preferredIncrementKg = 2.5f
    )
    val hackSquatHammer = Exercise(
        id = 73L, name = "Hack Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        preferredIncrementKg = 2.5f
    )
    val smithSquat = Exercise(
        id = 33L, name = "Smith Machine Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val legPress = Exercise(
        id = 119L, name = "45° Leg Press",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 5.0f
    )
    val legPressMatrix = Exercise(
        id = 74L, name = "Leg Press",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 5.0f
    )
    val legExtension = Exercise(
        id = 15L, name = "Leg Extension",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val legExtensionTechnogym = Exercise(
        id = 75L, name = "Leg Extension",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        preferredIncrementKg = 2.5f
    )
    val bulgarianSplitSquat = Exercise(
        id = 31L, name = "Bulgarian Split Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val walkingLunge = Exercise(
        id = 44L, name = "Walking Lunge",
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val gobletSquat = Exercise(
        id = 76L, name = "Goblet Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.CORE),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val sissySquat = Exercise(
        id = 77L, name = "Sissy Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        preferredIncrementKg = 0f
    )

    // ===================== LEGS (HAMSTRINGS / GLUTES) =====================
    val seatedLegCurl = Exercise(
        id = 11L, name = "Seated Leg Curl",
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )
    val lyingLegCurl = Exercise(
        id = 34L, name = "Lying Leg Curl",
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val rdl = Exercise(
        id = 22L, name = "Romanian Deadlift",
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.BACK),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val barbellRdl = Exercise(
        id = 78L, name = "Barbell Romanian Deadlift",
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.BACK),
        equipment = EquipmentType.BARBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val hipThrust = Exercise(
        id = 45L, name = "Barbell Hip Thrust",
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.BARBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val hipThrustMachine = Exercise(
        id = 79L, name = "Hip Thrust Machine",
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val hipAdductor = Exercise(
        id = 14L, name = "Hip Adduction",
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.QUADS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )
    val hipAbduction = Exercise(
        id = 17L, name = "Hip Abduction",
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )
    val gluteKickback = Exercise(
        id = 80L, name = "Cable Glute Kickback",
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val reverseHyper = Exercise(
        id = 81L, name = "Reverse Hyperextension",
        primaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        secondaryMuscles = listOf(MuscleGroup.BACK),
        equipment = EquipmentType.MACHINE,
        brand = null,
        preferredIncrementKg = 2.5f
    )

    // ===================== CALVES =====================
    val calfRaise = Exercise(
        id = 13L, name = "Standing Calf Raise",
        primaryMuscles = listOf(MuscleGroup.CALVES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val seatedCalfRaise = Exercise(
        id = 46L, name = "Seated Calf Raise",
        primaryMuscles = listOf(MuscleGroup.CALVES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val donkeyCalfRaise = Exercise(
        id = 82L, name = "Donkey Calf Raise",
        primaryMuscles = listOf(MuscleGroup.CALVES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = null,
        preferredIncrementKg = 2.5f
    )


    // ===================== CORE =====================
    val hangingLegRaise = Exercise(
        id = 47L, name = "Hanging Leg Raise",
        primaryMuscles = listOf(MuscleGroup.CORE),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        preferredIncrementKg = 0f
    )
    val cableCrunch = Exercise(
        id = 84L, name = "Cable Crunch",
        primaryMuscles = listOf(MuscleGroup.CORE),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val abWheelRollout = Exercise(
        id = 85L, name = "Ab Wheel Rollout",
        primaryMuscles = listOf(MuscleGroup.CORE),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        preferredIncrementKg = 0f
    )
    val plank = Exercise(
        id = 86L, name = "Plank",
        primaryMuscles = listOf(MuscleGroup.CORE),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        preferredIncrementKg = 0f
    )
    val deadBug = Exercise(
        id = 87L, name = "Dead Bug",
        primaryMuscles = listOf(MuscleGroup.CORE),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        preferredIncrementKg = 0f
    )

    // ===================== PUSH-UP VARIANTS =====================
    val pushUp = Exercise(
        id = 37L, name = "Push-up",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        preferredIncrementKg = 0f
    )
    val diamondPushUp = Exercise(
        id = 88L, name = "Diamond Push-up",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = listOf(MuscleGroup.CHEST),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        preferredIncrementKg = 0f
    )
    val pikePushUp = Exercise(
        id = 89L, name = "Pike Push-up",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        preferredIncrementKg = 0f
    )

    // ===================== MISCELLANEOUS =====================
    val backExtension = Exercise(
        id = 30L, name = "Back Extension",
        primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val farmerWalk = Exercise(
        id = 90L, name = "Farmer's Walk",
        primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.CORE),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.FOREARMS),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val shrugs = Exercise(
        id = 91L, name = "Barbell Shrug",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.BACK),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BARBELL,
        brand = null,
        preferredIncrementKg = 5.0f
    )
    val dumbbellShrug = Exercise(
        id = 92L, name = "Dumbbell Shrug",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.BACK),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val wristCurl = Exercise(
        id = 93L, name = "Wrist Curl",
        primaryMuscles = listOf(MuscleGroup.FOREARMS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )
    val reverseWristCurl = Exercise(
        id = 94L, name = "Reverse Wrist Curl",
        primaryMuscles = listOf(MuscleGroup.FOREARMS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        preferredIncrementKg = 2.5f
    )

    // ===================== CHEST (MACHINES EXPANSION) =====================
    val chestPressTechnogym = Exercise(
        id = 100L, name = "Chest Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        preferredIncrementKg = 2.5f
    )
    val chestPressPrecor = Exercise(
        id = 101L, name = "Seated Chest Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        brand = "PRECOR",
        preferredIncrementKg = 2.5f
    )
    val pecFlyMatrix = Exercise(
        id = 102L, name = "Pec Fly",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )
    val inclinePressHammer = Exercise(
        id = 103L, name = "Iso-Lateral Incline Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        preferredIncrementKg = 1.25f
    )

    // ===================== BACK (MACHINES EXPANSION) =====================
    val latPulldownTechnogym = Exercise(
        id = 104L, name = "Lat Machine",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        preferredIncrementKg = 2.5f
    )
    val latPulldownPrecor = Exercise(
        id = 105L, name = "Diverging Lat Pulldown",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "PRECOR",
        preferredIncrementKg = 2.5f
    )
    val highRowHammer = Exercise(
        id = 106L, name = "Iso-Lateral High Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        preferredIncrementKg = 1.25f
    )
    val divergingRowMatrix = Exercise(
        id = 107L, name = "Diverging Seated Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )

    // ===================== SHOULDERS (MACHINES EXPANSION) =====================
    val shoulderPressTechnogym = Exercise(
        id = 108L, name = "Shoulder Press",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        preferredIncrementKg = 2.5f
    )
    val shoulderPressPrecor = Exercise(
        id = 109L, name = "Seated Shoulder Press",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "PRECOR",
        preferredIncrementKg = 2.5f
    )
    val lateralRaiseMatrix = Exercise(
        id = 110L, name = "Lateral Raise Machine",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )

    // ===================== ARMS: BICEPS & TRICEPS (MACHINES EXPANSION) =====================
    val armCurlTechnogym = Exercise(
        id = 111L, name = "Arm Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        preferredIncrementKg = 2.5f
    )
    val bicepsCurlMatrix = Exercise(
        id = 112L, name = "Biceps Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )
    val tricepsExtensionMatrix = Exercise(
        id = 113L, name = "Triceps Extension",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )
    val tricepsExtensionTechnogym = Exercise(
        id = 114L, name = "Triceps Machine",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        preferredIncrementKg = 2.5f
    )
    val seatedDipHammer = Exercise(
        id = 115L, name = "Seated Dip",
        primaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        preferredIncrementKg = 1.25f
    )
    val tricepsPressPrecor = Exercise(
        id = 116L, name = "Triceps Press",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "PRECOR",
        preferredIncrementKg = 2.5f
    )

    // ===================== LEGS & GLUTES (MACHINES EXPANSION) =====================
    val legExtensionMatrix = Exercise(
        id = 117L, name = "Leg Extension",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )
    val legExtensionPrecor = Exercise(
        id = 118L, name = "Leg Extension",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "PRECOR",
        preferredIncrementKg = 2.5f
    )
    val legPressPrecor = Exercise(
        id = 12L, name = "45° Leg Press",  // ✅ Eksplicit navngivning
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES),
        equipment = EquipmentType.MACHINE,
        brand = "PRECOR",
        preferredIncrementKg = 5.0f
    )
    val vSquatHammer = Exercise(
        id = 120L, name = "V-Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        preferredIncrementKg = 5.0f
    )
    val seatedLegCurlMatrix = Exercise(
        id = 121L, name = "Seated Leg Curl",
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )
    val seatedLegCurlPrecor = Exercise(
        id = 122L, name = "Seated Leg Curl",
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "PRECOR",
        preferredIncrementKg = 2.5f
    )
    val lyingLegCurlTechnogym = Exercise(
        id = 123L, name = "Prone Leg Curl",
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        preferredIncrementKg = 2.5f
    )
    val gluteTrainerMatrix = Exercise(
        id = 124L, name = "Glute Trainer",
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )

    // ===================== CALVES & CORE (MACHINES EXPANSION) =====================
    val seatedCalfHammer = Exercise(
        id = 125L, name = "Seated Calf Raise",
        primaryMuscles = listOf(MuscleGroup.CALVES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        preferredIncrementKg = 5.0f
    )
    val rotaryCalfPrecor = Exercise(
        id = 126L, name = "Rotary Calf",
        primaryMuscles = listOf(MuscleGroup.CALVES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "PRECOR",
        preferredIncrementKg = 2.5f
    )
    val abCrunchMatrix = Exercise(
        id = 127L, name = "Abdominal Crunch",
        primaryMuscles = listOf(MuscleGroup.CORE),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        preferredIncrementKg = 2.5f
    )
    val totalAbTechnogym = Exercise(
        id = 128L, name = "Total Abdominal",
        primaryMuscles = listOf(MuscleGroup.CORE),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        preferredIncrementKg = 2.5f
    )

    val allTemplates = listOf(
        // Chest
        benchPress,
        inclineBarbellBench,
        inclineDumbbellPress,
        dumbbellBenchPress,
        inclinePressTechnogym,
        chestPressMatrix,
        chestPressHammer,
        chestPressCybex,
        seatedFly,
        cableCrossover,
        pecDeck,
        chestPressTechnogym,
        chestPressPrecor,
        pecFlyMatrix,
        inclinePressHammer, // <--- NYE
        // Back
        deadlift,
        sumoDeadlift,
        rackPull,
        wideRow,
        seatedRowMatrix,
        lowRowHammer,
        latPulldown,
        latPulldownCybex,
        seatedCableRow,
        bentOverRow,
        chestSupportedRow,
        tBarRow,
        assistedPullUp,
        pullUp,
        rearDeltFly,
        straightArmPulldown,
        latPulldownTechnogym,
        latPulldownPrecor,
        highRowHammer,
        divergingRowMatrix, // <--- NYE
        // Shoulders
        lateralRaise,
        dumbbellLateralRaise,
        machineShoulderPress,
        shoulderPressHammer,
        dumbbellShoulderPress,
        facePull,
        uprightRow,
        cableYRaise,
        shoulderPressTechnogym,
        shoulderPressPrecor,
        lateralRaiseMatrix, // <--- NYE
        // Triceps
        jmSmithPress,
        closeGripBench,
        vBarPushDown,
        straightBarPushdown,
        ropePushdown,
        overheadExtension,
        machineDip,
        dips,
        skullCrusher,
        dumbbellKickback,
        tricepsExtensionMatrix,
        tricepsExtensionTechnogym,
        seatedDipHammer,
        tricepsPressPrecor, // <--- NYE
        // Biceps
        concentrationCurl,
        inclineDumbbellCurl,
        hammerCurl,
        ezBarCurl,
        cableCurl,
        preacherCurl,
        dragCurl,
        armCurlTechnogym,
        bicepsCurlMatrix, // <--- NYE
        // Legs - Quads
        barbellSquat,
        frontSquat,
        hackSquat,
        hackSquatHammer,
        smithSquat,
        legPress,
        legPressMatrix,
        legExtension,
        legExtensionTechnogym,
        bulgarianSplitSquat,
        walkingLunge,
        gobletSquat,
        sissySquat,
        legExtensionMatrix,
        legExtensionPrecor,
        legPressPrecor,
        vSquatHammer,
        // Legs - Hamstrings/Glutes
        seatedLegCurl,
        lyingLegCurl,
        rdl,
        barbellRdl,
        hipThrust,
        hipThrustMachine,
        hipAdductor,
        hipAbduction,
        gluteKickback,
        reverseHyper,
        seatedLegCurlMatrix,
        seatedLegCurlPrecor,
        lyingLegCurlTechnogym,
        gluteTrainerMatrix,
        watsonHackSquat,// <--- NYE
        // Calves
        calfRaise,
        seatedCalfRaise,
        donkeyCalfRaise,
        seatedCalfHammer,
        rotaryCalfPrecor, // <--- NYE
        // Core
        hangingLegRaise,
        cableCrunch,
        abWheelRollout,
        plank,
        deadBug,
        abCrunchMatrix,
        totalAbTechnogym, // <--- NYE
        // Push-ups
        pushUp,
        diamondPushUp,
        pikePushUp,
        // Misc
        backExtension,
        farmerWalk,
        shrugs,
        dumbbellShrug,
        wristCurl,
        reverseWristCurl,
        matrixmachineLateralRaise,
        hammerstengthmachineLateralRaise

    )
}