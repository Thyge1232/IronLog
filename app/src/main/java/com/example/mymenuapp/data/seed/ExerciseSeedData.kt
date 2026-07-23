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
        defaultCues = listOf("Bulldog grip", "Retract scapulae"),
        preferredIncrementKg = 2.5f
    )
    val inclineBarbellBench = Exercise(
        id = 48L, name = "Incline Barbell Bench Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS),
        equipment = EquipmentType.BARBELL,
        brand = null,
        defaultCues = listOf("30-45 degree angle", "Press up and back"),
        preferredIncrementKg = 2.5f
    )
    val inclineDumbbellPress = Exercise(
        id = 35L, name = "Incline Dumbbell Bench Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        defaultCues = listOf("30-45 degree angle", "Press diagonally up"),
        preferredIncrementKg = 2.5f
    )
    val dumbbellBenchPress = Exercise(
        id = 49L, name = "Flat Dumbbell Bench Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        defaultCues = listOf("Neutral grip option", "Control descent"),
        preferredIncrementKg = 2.5f
    )
    val inclinePressTechnogym = Exercise(
        id = 2L, name = "Incline Chest Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        defaultCues = listOf("Drive chest forward", "Tuck elbows slightly"),
        preferredIncrementKg = 2.5f

    )
    val inclinePress = inclinePressTechnogym


    val chestPressMatrix = Exercise(
        id = 50L, name = "Chest Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Adjust seat to mid-chest", "Follow converging arc"),
        preferredIncrementKg = 2.5f
    )
    val chestPressHammer = Exercise(
        id = 51L, name = "Iso-Lateral Chest Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        defaultCues = listOf("Independent arm movement", "Drive through palms"),
        preferredIncrementKg = 1.25f
    )
    val chestPressCybex = Exercise(
        id = 52L, name = "Chest Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        defaultCues = listOf("Fixed path control", "Full range without lockout"),
        preferredIncrementKg = 2.5f
    )
    val seatedFly = Exercise(
        id = 3L, name = "Seated Machine Fly",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Focus on contraction"),
        preferredIncrementKg = 2.5f
    )
    val cableCrossover = Exercise(
        id = 32L, name = "Cable Crossover",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
        equipment = EquipmentType.CABLE,
        brand = null,
        defaultCues = listOf("Cross hands lightly", "Focus on squeeze"),
        preferredIncrementKg = 2.5f
    )
    val pecDeck = Exercise(
        id = 53L, name = "Pec Deck Fly",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = null,
        defaultCues = listOf("Elbows at 90 degrees", "Squeeze at peak"),
        preferredIncrementKg = 2.5f
    )

    // ===================== BACK & PULL =====================
    val deadlift = Exercise(
        id = 6L, name = "Deadlift",
        primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.HAMSTRINGS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.QUADS),
        equipment = EquipmentType.BARBELL,
        brand = null,
        defaultCues = listOf("Push floor away", "Hips through at lockout"),
        preferredIncrementKg = 2.5f
    )
    val sumoDeadlift = Exercise(
        id = 54L, name = "Sumo Deadlift",
        primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.BARBELL,
        brand = null,
        defaultCues = listOf("Wide stance", "Drive knees out"),
        preferredIncrementKg = 2.5f
    )
    val rackPull = Exercise(
        id = 55L, name = "Rack Pull",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES),
        equipment = EquipmentType.BARBELL,
        brand = null,
        defaultCues = listOf("Set pins at mid-shin", "Overload top range"),
        preferredIncrementKg = 5.0f
    )
    val wideRow = Exercise(
        id = 7L, name = "Wide Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Pull with elbows"),
        preferredIncrementKg = 2.5f
    )
    val seatedRowMatrix = Exercise(
        id = 56L, name = "Seated Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Chest against pad", "Squeeze shoulder blades"),
        preferredIncrementKg = 2.5f
    )
    val lowRowHammer = Exercise(
        id = 57L, name = "Iso-Lateral Low Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        defaultCues = listOf("Independent handles", "Drive elbow back"),
        preferredIncrementKg = 1.25f
    )
    val latPulldown = Exercise(
        id = 8L, name = "Lat Pulldown",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.CABLE,
        brand = "MATRIX",
        defaultCues = listOf("Pull with elbows"),
        preferredIncrementKg = 2.5f
    )
    val latPulldownCybex = Exercise(
        id = 58L, name = "Lat Pulldown",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "CYBEX",
        defaultCues = listOf("Thigh pads tight", "Control negative"),
        preferredIncrementKg = 2.5f
    )
    val seatedCableRow = Exercise(
        id = 21L, name = "Seated Cable Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.CABLE,
        brand = null,
        defaultCues = listOf("Pull navel to bar", "Retract scapulae"),
        preferredIncrementKg = 2.5f
    )
    val bentOverRow = Exercise(
        id = 26L, name = "Barbell Bent Over Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.BARBELL,
        brand = null,
        defaultCues = listOf("Flat back", "Pull to navel"),
        preferredIncrementKg = 2.5f
    )
    val chestSupportedRow = Exercise(
        id = 59L, name = "Chest Supported Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = null,
        defaultCues = listOf("Eliminate momentum", "Squeeze at contraction"),
        preferredIncrementKg = 2.5f
    )
    val tBarRow = Exercise(
        id = 39L, name = "T-Bar Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        defaultCues = listOf("Pull to chest"),
        preferredIncrementKg = 2.5f
    )
    val assistedPullUp = Exercise(
        id = 25L, name = "Assisted Pull-up",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = null,
        defaultCues = listOf("Drive chest to bar", "Controlled negative"),
        preferredIncrementKg = 2.5f
    )
    val pullUp = Exercise(
        id = 38L, name = "Pull-up",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        defaultCues = listOf("Chest up", "Full extension at bottom"),
        preferredIncrementKg = 0f
    )
    val rearDeltFly = Exercise(
        id = 9L, name = "Rear Delt Fly",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.BACK),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Rear delt focus"),
        preferredIncrementKg = 2.5f
    )
    val straightArmPulldown = Exercise(
        id = 60L, name = "Straight Arm Pulldown",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        defaultCues = listOf("Keep arms straight", "Drive lats down"),
        preferredIncrementKg = 2.5f
    )

    // ===================== SHOULDERS =====================
    val lateralRaise = Exercise(
        id = 4L, name = "Cable Lateral Raise",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        defaultCues = listOf("Lead with elbows"),
        preferredIncrementKg = 1.25f
    )
    val dumbbellLateralRaise = Exercise(
        id = 61L, name = "Dumbbell Lateral Raise",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        defaultCues = listOf("Lead with elbows", "Control negative"),
        preferredIncrementKg = 2.5f
    )
    val matrixmachineLateralRaise = Exercise(
        id = 62L, name = "Machine Lateral Raise",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Fixed path", "No momentum"),
        preferredIncrementKg = 2.5f
    )
    val hammerstengthmachineLateralRaise = Exercise(
        id = 129L, name = "Machine Lateral Raise",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        defaultCues = listOf("Fixed path", "No momentum"),
        preferredIncrementKg = 2.5f
    )
    val machineShoulderPress = Exercise(
        id = 23L, name = "Seated Shoulder Press",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS),
        equipment = EquipmentType.MACHINE,
        brand = null,
        defaultCues = listOf("Press overhead", "Brace core"),
        preferredIncrementKg = 2.5f
    )
    val shoulderPressHammer = Exercise(
        id = 63L, name = "Shoulder Press",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Independent arms", "Press through full range"),
        preferredIncrementKg = 1.25f
    )
    val dumbbellShoulderPress = Exercise(
        id = 40L, name = "Dumbbell Shoulder Press",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        defaultCues = listOf("Press overhead", "Stabilize core"),
        preferredIncrementKg = 2.5f
    )
    val facePull = Exercise(
        id = 24L, name = "Cable Face Pull",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.BACK),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        defaultCues = listOf("Pull to forehead", "Rotate outward"),
        preferredIncrementKg = 2.5f
    )
    val uprightRow = Exercise(
        id = 41L, name = "Barbell Upright Row",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.BACK),
        equipment = EquipmentType.BARBELL,
        brand = null,
        defaultCues = listOf("Drive elbows up"),
        preferredIncrementKg = 2.5f
    )
    val cableYRaise = Exercise(
        id = 64L, name = "Cable Y-Raise",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        defaultCues = listOf("Arms at 30 degrees", "Control tempo"),
        preferredIncrementKg = 1.25f
    )

    // ===================== TRICEPS =====================
    val jmSmithPress = Exercise(
        id = 5L, name = "JM Press Smith",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = listOf(MuscleGroup.CHEST),
        equipment = EquipmentType.MACHINE,
        brand = null,
        defaultCues = listOf("Elbows forward", "Lower to neck"),
        preferredIncrementKg = 2.5f
    )
    val closeGripBench = Exercise(
        id = 65L, name = "Close Grip Bench Press",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = listOf(MuscleGroup.CHEST),
        equipment = EquipmentType.BARBELL,
        brand = null,
        defaultCues = listOf("Narrow grip", "Elbows tucked"),
        preferredIncrementKg = 2.5f
    )
    val vBarPushDown = Exercise(
        id = 18L, name = "V-Bar Pushdown Seated",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        defaultCues = listOf("Lock elbows at sides"),
        preferredIncrementKg = 2.5f
    )
    val straightBarPushdown = Exercise(
        id = 29L, name = "Straight Bar Pushdown",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        defaultCues = listOf("Keep elbows fixed", "Full extension"),
        preferredIncrementKg = 2.5f
    )
    val ropePushdown = Exercise(
        id = 66L, name = "Rope Pushdown",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        defaultCues = listOf("Spread rope at bottom", "Peak contraction"),
        preferredIncrementKg = 2.5f
    )
    val overheadExtension = Exercise(
        id = 67L, name = "Overhead Cable Extension",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        defaultCues = listOf("Elbows stationary", "Stretch at bottom"),
        preferredIncrementKg = 2.5f
    )
    val machineDip = Exercise(
        id = 27L, name = "Machine Chest Dip",
        primaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        brand = null,
        defaultCues = listOf("Lean slightly forward", "Press up"),
        preferredIncrementKg = 2.5f
    )
    val dips = Exercise(
        id = 36L, name = "Bodyweight Dip",
        primaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        defaultCues = listOf("Lean forward", "Controlled bottom"),
        preferredIncrementKg = 0f
    )
    val skullCrusher = Exercise(
        id = 43L, name = "Skull Crusher",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BARBELL,
        brand = null,
        defaultCues = listOf("Elbows still", "Lower to forehead"),
        preferredIncrementKg = 2.5f
    )
    val dumbbellKickback = Exercise(
        id = 68L, name = "Dumbbell Kickback",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        defaultCues = listOf("Elbow fixed at side", "Extend fully"),
        preferredIncrementKg = 2.5f
    )

    // ===================== BICEPS =====================
    val concentrationCurl = Exercise(
        id = 10L, name = "Concentration Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        defaultCues = listOf("Neutral wrist"),
        preferredIncrementKg = 2.5f
    )
    val inclineDumbbellCurl = Exercise(
        id = 19L, name = "Incline Dumbbell Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        defaultCues = listOf("Stretch at bottom"),
        preferredIncrementKg = 2.5f
    )
    val hammerCurl = Exercise(
        id = 28L, name = "Hammer Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        defaultCues = listOf("Neutral grip", "No swing"),
        preferredIncrementKg = 2.5f
    )
    val ezBarCurl = Exercise(
        id = 42L, name = "EZ-Bar Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BARBELL,
        brand = null,
        defaultCues = listOf("Controlled tempo"),
        preferredIncrementKg = 2.5f
    )
    val cableCurl = Exercise(
        id = 69L, name = "Cable Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        defaultCues = listOf("Constant tension", "No momentum"),
        preferredIncrementKg = 2.5f
    )
    val preacherCurl = Exercise(
        id = 70L, name = "Preacher Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = null,
        defaultCues = listOf("Pad under armpits", "No swing at bottom"),
        preferredIncrementKg = 2.5f
    )
    val dragCurl = Exercise(
        id = 71L, name = "Drag Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
        equipment = EquipmentType.BARBELL,
        brand = null,
        defaultCues = listOf("Pull elbows back", "Bar stays close to body"),
        preferredIncrementKg = 2.5f
    )

    // ===================== LEGS (QUADS) =====================
    val barbellSquat = Exercise(
        id = 20L, name = "Barbell Back Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.BACK),
        equipment = EquipmentType.BARBELL,
        brand = null,
        defaultCues = listOf("Chest up", "Depth to parallel"),
        preferredIncrementKg = 2.5f
    )
    val frontSquat = Exercise(
        id = 72L, name = "Barbell Front Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.GLUTES),
        equipment = EquipmentType.BARBELL,
        brand = null,
        defaultCues = listOf("Elbows high", "Upright torso"),
        preferredIncrementKg = 2.5f
    )
    val hackSquat = Exercise(
        id = 16L, name = "Hack Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Feet low on plate", "Controlled descent"),
        preferredIncrementKg = 2.5f
    )

    val watsonHackSquat = Exercise(
        id = 130L, name = "Hack Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = "WATSON",
        defaultCues = listOf("Feet low on plate", "Controlled descent"),
        preferredIncrementKg = 2.5f
    )
    val hackSquatHammer = Exercise(
        id = 73L, name = "Hack Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        defaultCues = listOf("Load plates evenly", "Full range without bounce"),
        preferredIncrementKg = 2.5f
    )
    val smithSquat = Exercise(
        id = 33L, name = "Smith Machine Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = null,
        defaultCues = listOf("Feet slightly forward", "Controlled tempo"),
        preferredIncrementKg = 2.5f
    )
    val legPress = Exercise(
        id = 119L, name = "45° Leg Press",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Press through whole foot"),
        preferredIncrementKg = 5.0f
    )
    val legPressMatrix = Exercise(
        id = 74L, name = "Leg Press",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Adjust seat depth", "No knee lockout"),
        preferredIncrementKg = 5.0f
    )
    val legExtension = Exercise(
        id = 15L, name = "Leg Extension",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = null,
        defaultCues = listOf("Quad isolation"),
        preferredIncrementKg = 2.5f
    )
    val legExtensionTechnogym = Exercise(
        id = 75L, name = "Leg Extension",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        defaultCues = listOf("Adjust back pad", "Single leg option available"),
        preferredIncrementKg = 2.5f
    )
    val bulgarianSplitSquat = Exercise(
        id = 31L, name = "Bulgarian Split Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        defaultCues = listOf("Slight forward lean", "Rear knee near floor"),
        preferredIncrementKg = 2.5f
    )
    val walkingLunge = Exercise(
        id = 44L, name = "Walking Lunge",
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        defaultCues = listOf("Long stride", "Stable torso"),
        preferredIncrementKg = 2.5f
    )
    val gobletSquat = Exercise(
        id = 76L, name = "Goblet Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.CORE),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        defaultCues = listOf("Hold at chest", "Upright torso"),
        preferredIncrementKg = 2.5f
    )
    val sissySquat = Exercise(
        id = 77L, name = "Sissy Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        defaultCues = listOf("Lean back", "Knees forward over toes"),
        preferredIncrementKg = 0f
    )

    // ===================== LEGS (HAMSTRINGS / GLUTES) =====================
    val seatedLegCurl = Exercise(
        id = 11L, name = "Seated Leg Curl",
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Hamstring focus"),
        preferredIncrementKg = 2.5f
    )
    val lyingLegCurl = Exercise(
        id = 34L, name = "Lying Leg Curl",
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = null,
        defaultCues = listOf("Drive heels to glutes", "No hip lift"),
        preferredIncrementKg = 2.5f
    )
    val rdl = Exercise(
        id = 22L, name = "Romanian Deadlift",
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.BACK),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        defaultCues = listOf("Hip hinge", "Soft knee bend"),
        preferredIncrementKg = 2.5f
    )
    val barbellRdl = Exercise(
        id = 78L, name = "Barbell Romanian Deadlift",
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.BACK),
        equipment = EquipmentType.BARBELL,
        brand = null,
        defaultCues = listOf("Bar close to shins", "Hinge at hips only"),
        preferredIncrementKg = 2.5f
    )
    val hipThrust = Exercise(
        id = 45L, name = "Barbell Hip Thrust",
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.BARBELL,
        brand = null,
        defaultCues = listOf("Drive hips up", "Pause at top"),
        preferredIncrementKg = 2.5f
    )
    val hipThrustMachine = Exercise(
        id = 79L, name = "Hip Thrust Machine",
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = null,
        defaultCues = listOf("Pad across hips", "Full extension"),
        preferredIncrementKg = 2.5f
    )
    val hipAdductor = Exercise(
        id = 14L, name = "Hip Adduction",
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.QUADS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Press knees together"),
        preferredIncrementKg = 2.5f
    )
    val hipAbduction = Exercise(
        id = 17L, name = "Hip Abduction",
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = emptyList(),
        preferredIncrementKg = 2.5f
    )
    val gluteKickback = Exercise(
        id = 80L, name = "Cable Glute Kickback",
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        defaultCues = listOf("Drive heel back", "Squeeze at peak"),
        preferredIncrementKg = 2.5f
    )
    val reverseHyper = Exercise(
        id = 81L, name = "Reverse Hyperextension",
        primaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        secondaryMuscles = listOf(MuscleGroup.BACK),
        equipment = EquipmentType.MACHINE,
        brand = null,
        defaultCues = listOf("Swing from hips", "Control negative"),
        preferredIncrementKg = 2.5f
    )

    // ===================== CALVES =====================
    val calfRaise = Exercise(
        id = 13L, name = "Standing Calf Raise",
        primaryMuscles = listOf(MuscleGroup.CALVES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = null,
        defaultCues = listOf("Listen to the calf"),
        preferredIncrementKg = 2.5f
    )
    val seatedCalfRaise = Exercise(
        id = 46L, name = "Seated Calf Raise",
        primaryMuscles = listOf(MuscleGroup.CALVES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = null,
        defaultCues = listOf("Full stretch"),
        preferredIncrementKg = 2.5f
    )
    val donkeyCalfRaise = Exercise(
        id = 82L, name = "Donkey Calf Raise",
        primaryMuscles = listOf(MuscleGroup.CALVES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = null,
        defaultCues = listOf("Hinge forward", "Deep stretch at bottom"),
        preferredIncrementKg = 2.5f
    )


    // ===================== CORE =====================
    val hangingLegRaise = Exercise(
        id = 47L, name = "Hanging Leg Raise",
        primaryMuscles = listOf(MuscleGroup.CORE),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        defaultCues = listOf("Controlled lift"),
        preferredIncrementKg = 0f
    )
    val cableCrunch = Exercise(
        id = 84L, name = "Cable Crunch",
        primaryMuscles = listOf(MuscleGroup.CORE),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        brand = null,
        defaultCues = listOf("Round spine", "Drive elbows to knees"),
        preferredIncrementKg = 2.5f
    )
    val abWheelRollout = Exercise(
        id = 85L, name = "Ab Wheel Rollout",
        primaryMuscles = listOf(MuscleGroup.CORE),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        defaultCues = listOf("Hollow body position", "Control extension"),
        preferredIncrementKg = 0f
    )
    val plank = Exercise(
        id = 86L, name = "Plank",
        primaryMuscles = listOf(MuscleGroup.CORE),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        defaultCues = listOf("Brace everything", "Neutral spine"),
        preferredIncrementKg = 0f
    )
    val deadBug = Exercise(
        id = 87L, name = "Dead Bug",
        primaryMuscles = listOf(MuscleGroup.CORE),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        defaultCues = listOf("Lower back pressed to floor", "Opposite arm/leg"),
        preferredIncrementKg = 0f
    )

    // ===================== PUSH-UP VARIANTS =====================
    val pushUp = Exercise(
        id = 37L, name = "Push-up",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        defaultCues = listOf("Straight body", "Full tension"),
        preferredIncrementKg = 0f
    )
    val diamondPushUp = Exercise(
        id = 88L, name = "Diamond Push-up",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = listOf(MuscleGroup.CHEST),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        defaultCues = listOf("Hands close together", "Elbows tucked"),
        preferredIncrementKg = 0f
    )
    val pikePushUp = Exercise(
        id = 89L, name = "Pike Push-up",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS),
        equipment = EquipmentType.BODYWEIGHT,
        brand = null,
        defaultCues = listOf("Hips high", "Head between hands"),
        preferredIncrementKg = 0f
    )

    // ===================== MISCELLANEOUS =====================
    val backExtension = Exercise(
        id = 30L, name = "Back Extension",
        primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = null,
        defaultCues = listOf("Slow and controlled", "Avoid hyperextension"),
        preferredIncrementKg = 2.5f
    )
    val farmerWalk = Exercise(
        id = 90L, name = "Farmer's Walk",
        primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.CORE),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.FOREARMS),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        defaultCues = listOf("Brace core", "Walk tall"),
        preferredIncrementKg = 2.5f
    )
    val shrugs = Exercise(
        id = 91L, name = "Barbell Shrug",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.BACK),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BARBELL,
        brand = null,
        defaultCues = listOf("Lift shoulders to ears", "Hold at peak"),
        preferredIncrementKg = 5.0f
    )
    val dumbbellShrug = Exercise(
        id = 92L, name = "Dumbbell Shrug",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.BACK),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        defaultCues = listOf("Arms straight", "Elevate scapulae"),
        preferredIncrementKg = 2.5f
    )
    val wristCurl = Exercise(
        id = 93L, name = "Wrist Curl",
        primaryMuscles = listOf(MuscleGroup.FOREARMS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        defaultCues = listOf("Forearms on bench", "Full range"),
        preferredIncrementKg = 2.5f
    )
    val reverseWristCurl = Exercise(
        id = 94L, name = "Reverse Wrist Curl",
        primaryMuscles = listOf(MuscleGroup.FOREARMS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        brand = null,
        defaultCues = listOf("Extensor focus", "Control negative"),
        preferredIncrementKg = 2.5f
    )

    // ===================== CHEST (MACHINES EXPANSION) =====================
    val chestPressTechnogym = Exercise(
        id = 100L, name = "Chest Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        defaultCues = listOf("Hold ryggen mod puden", "Fuld bevægelse uden at låse albuer"),
        preferredIncrementKg = 2.5f
    )
    val chestPressPrecor = Exercise(
        id = 101L, name = "Seated Chest Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        brand = "PRECOR",
        defaultCues = listOf(
            "Fokus på brystspænding",
            "Juster sædet så håndtagene er ved midt-bryst"
        ),
        preferredIncrementKg = 2.5f
    )
    val pecFlyMatrix = Exercise(
        id = 102L, name = "Pec Fly",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Let bøjning i albuerne", "Squeeze i midten"),
        preferredIncrementKg = 2.5f
    )
    val inclinePressHammer = Exercise(
        id = 103L, name = "Iso-Lateral Incline Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        defaultCues = listOf("Uafhængige arme", "Styr spændingen på vej ned"),
        preferredIncrementKg = 1.25f
    )

    // ===================== BACK (MACHINES EXPANSION) =====================
    val latPulldownTechnogym = Exercise(
        id = 104L, name = "Lat Machine",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        defaultCues = listOf("Træk ned mod øvre bryst", "Læn let tilbage"),
        preferredIncrementKg = 2.5f
    )
    val latPulldownPrecor = Exercise(
        id = 105L, name = "Diverging Lat Pulldown",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "PRECOR",
        defaultCues = listOf("Træk albuerne ned og tilbage"),
        preferredIncrementKg = 2.5f
    )
    val highRowHammer = Exercise(
        id = 106L, name = "Iso-Lateral High Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        defaultCues = listOf("Træk i en bue nedad", "Squeeze skulderbladene sammen"),
        preferredIncrementKg = 1.25f
    )
    val divergingRowMatrix = Exercise(
        id = 107L, name = "Diverging Seated Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Brystet fast mod puden", "Fuld stræk i ryggen"),
        preferredIncrementKg = 2.5f
    )

    // ===================== SHOULDERS (MACHINES EXPANSION) =====================
    val shoulderPressTechnogym = Exercise(
        id = 108L, name = "Shoulder Press",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        defaultCues = listOf("Hold albuerne let foran kroppen", "Pres opad uden at overstrække"),
        preferredIncrementKg = 2.5f
    )
    val shoulderPressPrecor = Exercise(
        id = 109L, name = "Seated Shoulder Press",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS),
        equipment = EquipmentType.MACHINE,
        brand = "PRECOR",
        defaultCues = listOf("Plant fødderne solidt i gulvet"),
        preferredIncrementKg = 2.5f
    )
    val lateralRaiseMatrix = Exercise(
        id = 110L, name = "Lateral Raise Machine",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Løft med albuerne", "Kontroller bevægelsen nedad"),
        preferredIncrementKg = 2.5f
    )

    // ===================== ARMS: BICEPS & TRICEPS (MACHINES EXPANSION) =====================
    val armCurlTechnogym = Exercise(
        id = 111L, name = "Arm Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        defaultCues = listOf("Hold albuerne stabile på puden"),
        preferredIncrementKg = 2.5f
    )
    val bicepsCurlMatrix = Exercise(
        id = 112L, name = "Biceps Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Juster sædet så albuer stemmer med omdrejningspunktet"),
        preferredIncrementKg = 2.5f
    )
    val tricepsExtensionMatrix = Exercise(
        id = 113L, name = "Triceps Extension",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Hold albuer ind til siden", "Stræk armene helt ud"),
        preferredIncrementKg = 2.5f
    )
    val tricepsExtensionTechnogym = Exercise(
        id = 114L, name = "Triceps Machine",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        defaultCues = listOf("Pres jævnt ned", "Hold skuldrene nede"),
        preferredIncrementKg = 2.5f
    )
    val seatedDipHammer = Exercise(
        id = 115L, name = "Seated Dip",
        primaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        defaultCues = listOf("Brug sikkerhedssele hvis nødvendigt", "Pres kraftfuldt ned"),
        preferredIncrementKg = 1.25f
    )
    val tricepsPressPrecor = Exercise(
        id = 116L, name = "Triceps Press",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "PRECOR",
        defaultCues = listOf("Fokus på hestesko-musklen (triceps)"),
        preferredIncrementKg = 2.5f
    )

    // ===================== LEGS & GLUTES (MACHINES EXPANSION) =====================
    val legExtensionMatrix = Exercise(
        id = 117L, name = "Leg Extension",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Stolens ryg fast mod lænden", "Squeeze i toppen"),
        preferredIncrementKg = 2.5f
    )
    val legExtensionPrecor = Exercise(
        id = 118L, name = "Leg Extension",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "PRECOR",
        defaultCues = listOf("Undgå at kaste vægten op"),
        preferredIncrementKg = 2.5f
    )
    val legPressPrecor = Exercise(
        id = 12L, name = "45° Leg Press",  // ✅ Eksplicit navngivning
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES),
        equipment = EquipmentType.MACHINE,
        brand = "PRECOR",
        defaultCues = listOf("Pres gennem hælen og midtfoden", "Ingen lockout af knæ"),
        preferredIncrementKg = 5.0f
    )
    val vSquatHammer = Exercise(
        id = 120L, name = "V-Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        defaultCues = listOf("Ryggen fladt mod puden", "Gå dybt for maksimal glute aktivering"),
        preferredIncrementKg = 5.0f
    )
    val seatedLegCurlMatrix = Exercise(
        id = 121L, name = "Seated Leg Curl",
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Fastgør lårene godt", "Træk hælene godt ind under dig"),
        preferredIncrementKg = 2.5f
    )
    val seatedLegCurlPrecor = Exercise(
        id = 122L, name = "Seated Leg Curl",
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "PRECOR",
        defaultCues = listOf("Kontrolleret excentrisk fase (på vej tilbage)"),
        preferredIncrementKg = 2.5f
    )
    val lyingLegCurlTechnogym = Exercise(
        id = 123L, name = "Prone Leg Curl",
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        defaultCues = listOf("Hofterne presses ned i puden"),
        preferredIncrementKg = 2.5f
    )
    val gluteTrainerMatrix = Exercise(
        id = 124L, name = "Glute Trainer",
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Spænd i balderne i toppen af bevægelsen", "Brug hoften, ikke lænden"),
        preferredIncrementKg = 2.5f
    )

    // ===================== CALVES & CORE (MACHINES EXPANSION) =====================
    val seatedCalfHammer = Exercise(
        id = 125L, name = "Seated Calf Raise",
        primaryMuscles = listOf(MuscleGroup.CALVES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "HAMMER_STRENGTH",
        defaultCues = listOf("Fokus på Soleus musklen", "Stræk langsomt i bunden"),
        preferredIncrementKg = 5.0f
    )
    val rotaryCalfPrecor = Exercise(
        id = 126L, name = "Rotary Calf",
        primaryMuscles = listOf(MuscleGroup.CALVES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "PRECOR",
        defaultCues = listOf("Hold benene strakte (næsten låste)", "Pres gennem tæerne"),
        preferredIncrementKg = 2.5f
    )
    val abCrunchMatrix = Exercise(
        id = 127L, name = "Abdominal Crunch",
        primaryMuscles = listOf(MuscleGroup.CORE),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "MATRIX",
        defaultCues = listOf("Brug mavemusklerne, træk ikke med armene"),
        preferredIncrementKg = 2.5f
    )
    val totalAbTechnogym = Exercise(
        id = 128L, name = "Total Abdominal",
        primaryMuscles = listOf(MuscleGroup.CORE),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        brand = "TECHNOGYM",
        defaultCues = listOf("Hold ryggen mod puden", "Fuld bøjning af overkroppen"),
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