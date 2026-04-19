package com.example.mymenuapp.data.seed

import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup

object ExerciseSeedData {

    // --- CHEST & PUSH ---
    val benchPress = Exercise(
        id = 1L, name = "Flat Barbell Bench Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.BARBELL,
        defaultCues = listOf("Bulldog grip", "Skulderbladene i baglommen"),
        preferredIncrementKg = 2.5f
    )
    val inclinePress = Exercise(
        id = 2L, name = "Technogym Incline Chest Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Pres brystet frem", "Albuer lidt ind"),
        preferredIncrementKg = 2.5f
    )
    val seatedFly = Exercise(
        id = 3L, name = "Seated Machine Fly",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Fokus på kontraktion"),
        preferredIncrementKg = 2.5f
    )
    val inclineDumbbellPress = Exercise(
        id = 35L, name = "Incline Dumbbell Bench Press",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS),
        equipment = EquipmentType.DUMBBELL,
        defaultCues = listOf("30-45 graders hældning", "Pres diagonalt op"),
        preferredIncrementKg = 2.5f
    )
    val cableCrossover = Exercise(
        id = 32L, name = "Cable Crossover",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
        equipment = EquipmentType.CABLE,
        defaultCues = listOf("Kryds hænderne let", "Fokus på sammentrækning"),
        preferredIncrementKg = 2.5f
    )

    // --- BACK & PULL ---
    val deadlift = Exercise(
        id = 6L, name = "Deadlift",
        primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.HAMSTRINGS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.QUADS),
        equipment = EquipmentType.BARBELL,
        defaultCues = listOf("Skub gulvet væk"),
        preferredIncrementKg = 2.5f
    )
    val wideRow = Exercise(
        id = 7L, name = "Wide Row (Technogym)",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Træk med albuerne"),
        preferredIncrementKg = 2.5f
    )
    val latPulldown = Exercise(
        id = 8L, name = "Lat Pulldown",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.CABLE,
        defaultCues = listOf("Træk med albuerne"),
        preferredIncrementKg = 2.5f
    )
    val rearDeltFly = Exercise(
        id = 9L, name = "Rear Delt Machine Fly",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.BACK),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Bagskulder"),
        preferredIncrementKg = 2.5f
    )
    val seatedCableRow = Exercise(
        id = 21L, name = "Seated Cable Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.CABLE,
        defaultCues = listOf("Træk navlen mod stangen", "Saml skulderblade"),
        preferredIncrementKg = 2.5f
    )
    val bentOverRow = Exercise(
        id = 26L, name = "Barbell Bent Over Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.BARBELL,
        defaultCues = listOf("Ret ryg", "Træk mod navlen"),
        preferredIncrementKg = 2.5f
    )
    val assistedPullUp = Exercise(
        id = 25L, name = "Assisted Pull-up Machine",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Træk brystet op mod stang", "Kontrolleret ned"),
        preferredIncrementKg = 2.5f
    )

    // --- SHOULDERS ---
    val lateralRaise = Exercise(
        id = 4L, name = "Cuff Lateral Raise",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        defaultCues = listOf("Løft med albuerne"),
        preferredIncrementKg = 1.25f
    )
    val machineShoulderPress = Exercise(
        id = 23L, name = "Seated Shoulder Press Machine",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Pres opad", "Hold core stramt"),
        preferredIncrementKg = 2.5f
    )
    val facePull = Exercise(
        id = 24L, name = "Cable Face Pull",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.BACK),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        defaultCues = listOf("Træk mod panden", "Rotér udad"),
        preferredIncrementKg = 2.5f
    )

    // --- TRICEPS ---
    val jmSmithPress = Exercise(
        id = 5L, name = "JM Smith Press",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = listOf(MuscleGroup.CHEST),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Triceps"),
        preferredIncrementKg = 2.5f
    )
    val vBarPushDown = Exercise(
        id = 18L, name = "Seated V-Bar Push Down",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        defaultCues = listOf("Triceps"),
        preferredIncrementKg = 2.5f
    )
    val straightBarPushdown = Exercise(
        id = 29L, name = "Straight Bar Cable Pushdown",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.CABLE,
        defaultCues = listOf("Hold albuerne fast", "Stræk helt ud"),
        preferredIncrementKg = 2.5f
    )
    val machineDip = Exercise(
        id = 27L, name = "Machine Chest Dip",
        primaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Læn dig let frem", "Pres op"),
        preferredIncrementKg = 2.5f
    )

    // --- BICEPS ---
    val concentrationCurl = Exercise(
        id = 10L, name = "Dumbbell Concentration Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        defaultCues = listOf("Neutralt håndled"),
        preferredIncrementKg = 2.5f
    )
    val inclineDumbbellCurl = Exercise(
        id = 19L, name = "Seated Incline Dumbbell Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        defaultCues = listOf("Biceps"),
        preferredIncrementKg = 2.5f
    )
    val hammerCurl = Exercise(
        id = 28L, name = "Dumbbell Hammer Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.DUMBBELL,
        defaultCues = listOf("Neutralt greb", "Ingen sving"),
        preferredIncrementKg = 2.5f
    )

    // --- LEGS (QUADS / GLUTES / HAMSTRINGS) ---
    val seatedLegCurl = Exercise(
        id = 11L, name = "Seated Leg Curl",
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Hamstrings"),
        preferredIncrementKg = 2.5f
    )
    val legPress = Exercise(
        id = 12L, name = "Matrix 45° Leg Press",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Pres gennem hele foden"),
        preferredIncrementKg = 5.0f
    )
    val hipAdductor = Exercise(
        id = 14L, name = "Hip Adductor",
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.QUADS),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Pres knæene SAMMEN"),
        preferredIncrementKg = 2.5f
    )
    val legExtension = Exercise(
        id = 15L, name = "Leg Extension",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Forlår"),
        preferredIncrementKg = 2.5f
    )
    val hackSquat = Exercise(
        id = 16L, name = "Hack Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS),
        secondaryMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Hovedløft"),
        preferredIncrementKg = 2.5f
    )
    val hipAbduction = Exercise(
        id = 17L, name = "Hip Abduction",
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        defaultCues = emptyList(),
        preferredIncrementKg = 2.5f
    )
    val barbellSquat = Exercise(
        id = 20L, name = "Barbell Back Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.BACK),
        equipment = EquipmentType.BARBELL,
        defaultCues = listOf("Brystet op", "Kør ned til parallel"),
        preferredIncrementKg = 2.5f
    )
    val rdl = Exercise(
        id = 22L, name = "Dumbbell Romanian Deadlift",
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.BACK),
        equipment = EquipmentType.DUMBBELL,
        defaultCues = listOf("Hofteled", "Let bøj i knæene"),
        preferredIncrementKg = 2.5f
    )
    val bulgarianSplitSquat = Exercise(
        id = 31L, name = "Dumbbell Bulgarian Split Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.DUMBBELL,
        defaultCues = listOf("Lidt fremadlæn", "Kør ned til bagbenet næsten rører"),
        preferredIncrementKg = 2.5f
    )
    val smithSquat = Exercise(
        id = 33L, name = "Smith Machine Squat",
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Fødder lidt frem", "Kontrolleret tempo"),
        preferredIncrementKg = 2.5f
    )
    val lyingLegCurl = Exercise(
        id = 34L, name = "Lying Leg Curl",
        primaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Pres hæle mod balle", "Ingen hofteløft"),
        preferredIncrementKg = 2.5f
    )

    // --- CALVES & LOWER BACK ---
    val calfRaise = Exercise(
        id = 13L, name = "Standing Calf Raise",
        primaryMuscles = listOf(MuscleGroup.CALVES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Lyt til læggen"),
        preferredIncrementKg = 2.5f
    )
    val backExtension = Exercise(
        id = 30L, name = "Machine Back Extension",
        primaryMuscles = listOf(MuscleGroup.BACK, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Langsom og kontrolleret", "Undgå overstræk"),
        preferredIncrementKg = 2.5f
    )

    // CHEST (bodyweight)
    val dips = Exercise(
        id = 36L, name = "Bodyweight Dips",
        primaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS),
        secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
        equipment = EquipmentType.BODYWEIGHT,
        defaultCues = listOf("Læn dig frem", "Kontrolleret bund"),
        preferredIncrementKg = 0f  // bodyweight har ingen increment
    )
    val pushUp = Exercise(
        id = 37L, name = "Push-up",
        primaryMuscles = listOf(MuscleGroup.CHEST),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.SHOULDERS),
        equipment = EquipmentType.BODYWEIGHT,
        defaultCues = listOf("Ret krop", "Fuldt spænd"),
        preferredIncrementKg = 0f
    )

    // BACK (bodyweight)
    val pullUp = Exercise(
        id = 38L, name = "Pull-up",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.BODYWEIGHT,
        defaultCues = listOf("Bryst op", "Stræk helt ud"),
        preferredIncrementKg = 0f
    )
    val tBarRow = Exercise(
        id = 39L, name = "T-Bar Row",
        primaryMuscles = listOf(MuscleGroup.BACK),
        secondaryMuscles = listOf(MuscleGroup.BICEPS),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Træk mod bryst"),
        preferredIncrementKg = 2.5f
    )

    // SHOULDERS
    val dumbbellShoulderPress = Exercise(
        id = 40L, name = "Dumbbell Shoulder Press",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.TRICEPS),
        equipment = EquipmentType.DUMBBELL,
        defaultCues = listOf("Pres op", "Stabil core"),
        preferredIncrementKg = 2.5f
    )
    val uprightRow = Exercise(
        id = 41L, name = "Barbell Upright Row",
        primaryMuscles = listOf(MuscleGroup.SHOULDERS),
        secondaryMuscles = listOf(MuscleGroup.BACK),
        equipment = EquipmentType.BARBELL,
        defaultCues = listOf("Træk albuer op"),
        preferredIncrementKg = 2.5f
    )

    // ARMS
    val ezBarCurl = Exercise(
        id = 42L, name = "EZ-Bar Curl",
        primaryMuscles = listOf(MuscleGroup.BICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BARBELL,
        defaultCues = listOf("Kontrolleret tempo"),
        preferredIncrementKg = 2.5f
    )
    val skullCrusher = Exercise(
        id = 43L, name = "Skull Crusher",
        primaryMuscles = listOf(MuscleGroup.TRICEPS),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BARBELL,
        defaultCues = listOf("Albuer stille"),
        preferredIncrementKg = 2.5f
    )

    // LEGS
    val walkingLunge = Exercise(
        id = 44L, name = "Walking Lunges",
        primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.DUMBBELL,
        defaultCues = listOf("Lang skridt", "Stabil overkrop"),
        preferredIncrementKg = 2.5f
    )
    val hipThrust = Exercise(
        id = 45L, name = "Barbell Hip Thrust",
        primaryMuscles = listOf(MuscleGroup.GLUTES),
        secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS),
        equipment = EquipmentType.BARBELL,
        defaultCues = listOf("Pres hoften op", "Pause i top"),
        preferredIncrementKg = 2.5f
    )

    // CALVES / CORE
    val seatedCalfRaise = Exercise(
        id = 46L, name = "Seated Calf Raise",
        primaryMuscles = listOf(MuscleGroup.CALVES),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.MACHINE,
        defaultCues = listOf("Fuldt stræk"),
        preferredIncrementKg = 2.5f
    )
    val hangingLegRaise = Exercise(
        id = 47L, name = "Hanging Leg Raise",
        primaryMuscles = listOf(MuscleGroup.CORE),
        secondaryMuscles = emptyList(),
        equipment = EquipmentType.BODYWEIGHT,
        defaultCues = listOf("Kontrolleret løft"),
        preferredIncrementKg = 0f
    )

    val allTemplates = listOf(
        benchPress, inclinePress, seatedFly, lateralRaise, jmSmithPress,
        deadlift, wideRow, latPulldown, rearDeltFly, concentrationCurl,
        seatedLegCurl, legPress, calfRaise, hipAdductor, legExtension,
        hackSquat, hipAbduction, vBarPushDown, inclineDumbbellCurl,
        barbellSquat, seatedCableRow, rdl, machineShoulderPress, facePull,
        assistedPullUp, bentOverRow, machineDip, hammerCurl, straightBarPushdown,
        backExtension, bulgarianSplitSquat, cableCrossover, smithSquat,
        lyingLegCurl, inclineDumbbellPress,
        dips, pushUp, pullUp, tBarRow, dumbbellShoulderPress, uprightRow,
        ezBarCurl, skullCrusher, walkingLunge, hipThrust, seatedCalfRaise,
        hangingLegRaise
    )
}