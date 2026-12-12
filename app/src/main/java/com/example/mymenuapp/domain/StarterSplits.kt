package com.example.mymenuapp.domain

import java.util.Locale

enum class StarterSplitId {
    FULL_BODY_3D,
    UPPER_LOWER_4D,
    PPL_6D
}

enum class StarterProgressionStyle {
    DOUBLE_PROGRESSION,
    BLOCK_SYNC
}

data class StarterSlotSpec(
    val exerciseName: String,
    val targetReps: Int,
    val targetSets: Int = 3
)

data class StarterDaySpec(
    val name: String,
    val slots: List<StarterSlotSpec>
)

data class StarterSplitSpec(
    val id: StarterSplitId,
    val title: String,
    val chipLabel: String,
    val programName: String,
    val subtitle: String,
    val daysPerWeek: Int,
    val days: List<StarterDaySpec>
)

data class ResolvedStarterSlot<T>(
    val exercise: T,
    val targetReps: Int,
    val targetSets: Int,
    val strategy: ProgressionStrategy.RpeAuto,
    val resolvedTargetSets: Int
)

data class ResolvedStarterDay<T>(
    val name: String,
    val slots: List<ResolvedStarterSlot<T>>
)

/** Ready-made starter splits matched by name against the user's exercise library. */
object StarterSplits {

    val fullBody3d = StarterSplitSpec(
        id = StarterSplitId.FULL_BODY_3D,
        title = "Full Body (3d)",
        chipLabel = "Full Body 3d",
        programName = "Full Body 3d",
        subtitle = "3 days · Squat, bench, hinge & pulls",
        daysPerWeek = 3,
        days = listOf(
            StarterDaySpec(
                name = "Full Body A",
                slots = listOf(
                    StarterSlotSpec("Barbell Back Squat", targetReps = 6),
                    StarterSlotSpec("Flat Barbell Bench Press", targetReps = 8),
                    StarterSlotSpec("Seated Cable Row", targetReps = 10),
                    StarterSlotSpec("Dumbbell Lateral Raise", targetReps = 12),
                    StarterSlotSpec("EZ-Bar Curl", targetReps = 10)
                )
            ),
            StarterDaySpec(
                name = "Full Body B",
                slots = listOf(
                    StarterSlotSpec("Barbell Romanian Deadlift", targetReps = 8),
                    StarterSlotSpec("Dumbbell Shoulder Press", targetReps = 8),
                    StarterSlotSpec("Lat Pulldown", targetReps = 10),
                    StarterSlotSpec("Leg Extension", targetReps = 12),
                    StarterSlotSpec("Rope Pushdown", targetReps = 12)
                )
            ),
            StarterDaySpec(
                name = "Full Body C",
                slots = listOf(
                    StarterSlotSpec("45° Leg Press", targetReps = 10),
                    StarterSlotSpec("Incline Dumbbell Bench Press", targetReps = 10),
                    StarterSlotSpec("Barbell Bent Over Row", targetReps = 8),
                    StarterSlotSpec("Lying Leg Curl", targetReps = 10),
                    StarterSlotSpec("Standing Calf Raise", targetReps = 12)
                )
            )
        )
    )

    val upperLower4d = StarterSplitSpec(
        id = StarterSplitId.UPPER_LOWER_4D,
        title = "Upper / Lower (4d)",
        chipLabel = "Upper/Lower 4d",
        programName = "Upper / Lower 4d",
        subtitle = "4 days · Strength & hypertrophy balance",
        daysPerWeek = 4,
        days = listOf(
            StarterDaySpec(
                name = "Upper A",
                slots = listOf(
                    StarterSlotSpec("Flat Barbell Bench Press", targetReps = 6),
                    StarterSlotSpec("Barbell Bent Over Row", targetReps = 8),
                    StarterSlotSpec("Dumbbell Shoulder Press", targetReps = 8),
                    StarterSlotSpec("Lat Pulldown", targetReps = 10),
                    StarterSlotSpec("Rope Pushdown", targetReps = 12),
                    StarterSlotSpec("EZ-Bar Curl", targetReps = 10)
                )
            ),
            StarterDaySpec(
                name = "Lower A",
                slots = listOf(
                    StarterSlotSpec("Barbell Back Squat", targetReps = 6),
                    StarterSlotSpec("Barbell Romanian Deadlift", targetReps = 8),
                    StarterSlotSpec("Leg Extension", targetReps = 12),
                    StarterSlotSpec("Seated Leg Curl", targetReps = 12),
                    StarterSlotSpec("Standing Calf Raise", targetReps = 12)
                )
            ),
            StarterDaySpec(
                name = "Upper B",
                slots = listOf(
                    StarterSlotSpec("Incline Dumbbell Bench Press", targetReps = 10),
                    StarterSlotSpec("Seated Cable Row", targetReps = 10),
                    StarterSlotSpec("Cable Lateral Raise", targetReps = 12),
                    StarterSlotSpec("Pull-up", targetReps = 8),
                    StarterSlotSpec("Overhead Cable Extension", targetReps = 12),
                    StarterSlotSpec("Hammer Curl", targetReps = 10)
                )
            ),
            StarterDaySpec(
                name = "Lower B",
                slots = listOf(
                    StarterSlotSpec("45° Leg Press", targetReps = 10),
                    StarterSlotSpec("Lying Leg Curl", targetReps = 10),
                    StarterSlotSpec("Bulgarian Split Squat", targetReps = 10),
                    StarterSlotSpec("Seated Calf Raise", targetReps = 12),
                    StarterSlotSpec("Cable Crunch", targetReps = 12)
                )
            )
        )
    )

    val ppl6d = StarterSplitSpec(
        id = StarterSplitId.PPL_6D,
        title = "Push / Pull / Legs (6d)",
        chipLabel = "PPL 6d",
        programName = "Push / Pull / Legs 6d",
        subtitle = "6 days · High-frequency hypertrophy",
        daysPerWeek = 6,
        days = listOf(
            StarterDaySpec(
                name = "Push A",
                slots = listOf(
                    StarterSlotSpec("Flat Barbell Bench Press", targetReps = 6),
                    StarterSlotSpec("Dumbbell Shoulder Press", targetReps = 8),
                    StarterSlotSpec("Incline Dumbbell Bench Press", targetReps = 10),
                    StarterSlotSpec("Cable Lateral Raise", targetReps = 12),
                    StarterSlotSpec("Rope Pushdown", targetReps = 12)
                )
            ),
            StarterDaySpec(
                name = "Pull A",
                slots = listOf(
                    StarterSlotSpec("Deadlift", targetReps = 5),
                    StarterSlotSpec("Lat Pulldown", targetReps = 10),
                    StarterSlotSpec("Seated Cable Row", targetReps = 10),
                    StarterSlotSpec("Cable Face Pull", targetReps = 15),
                    StarterSlotSpec("EZ-Bar Curl", targetReps = 10)
                )
            ),
            StarterDaySpec(
                name = "Legs A",
                slots = listOf(
                    StarterSlotSpec("Barbell Back Squat", targetReps = 6),
                    StarterSlotSpec("Romanian Deadlift", targetReps = 10),
                    StarterSlotSpec("Leg Extension", targetReps = 12),
                    StarterSlotSpec("Seated Leg Curl", targetReps = 12),
                    StarterSlotSpec("Standing Calf Raise", targetReps = 12)
                )
            ),
            StarterDaySpec(
                name = "Push B",
                slots = listOf(
                    StarterSlotSpec("Incline Barbell Bench Press", targetReps = 8),
                    StarterSlotSpec("Seated Shoulder Press", targetReps = 10),
                    StarterSlotSpec("Cable Crossover", targetReps = 12),
                    StarterSlotSpec("Dumbbell Lateral Raise", targetReps = 12),
                    StarterSlotSpec("Overhead Cable Extension", targetReps = 12)
                )
            ),
            StarterDaySpec(
                name = "Pull B",
                slots = listOf(
                    StarterSlotSpec("Barbell Bent Over Row", targetReps = 8),
                    StarterSlotSpec("Pull-up", targetReps = 8),
                    StarterSlotSpec("Chest Supported Row", targetReps = 10),
                    StarterSlotSpec("Rear Delt Fly", targetReps = 12),
                    StarterSlotSpec("Incline Dumbbell Curl", targetReps = 10)
                )
            ),
            StarterDaySpec(
                name = "Legs B",
                slots = listOf(
                    StarterSlotSpec("45° Leg Press", targetReps = 10),
                    StarterSlotSpec("Barbell Romanian Deadlift", targetReps = 8),
                    StarterSlotSpec("Bulgarian Split Squat", targetReps = 10),
                    StarterSlotSpec("Lying Leg Curl", targetReps = 12),
                    StarterSlotSpec("Seated Calf Raise", targetReps = 12)
                )
            )
        )
    )

    val all: List<StarterSplitSpec> = listOf(fullBody3d, upperLower4d, ppl6d)

    fun byId(id: StarterSplitId): StarterSplitSpec = when (id) {
        StarterSplitId.FULL_BODY_3D -> fullBody3d
        StarterSplitId.UPPER_LOWER_4D -> upperLower4d
        StarterSplitId.PPL_6D -> ppl6d
    }

    fun normalizeExerciseName(name: String): String = name.trim().lowercase(Locale.US)

    fun doubleProgressionStrategy(
        targetReps: Int,
        incrementKg: Float = 2.5f
    ): ProgressionStrategy.DoubleProgression {
        val minReps = targetReps.coerceIn(1, 30)
        return ProgressionStrategy.DoubleProgression(
            minReps = minReps,
            maxReps = (minReps + 4).coerceAtMost(30),
            targetRpe = 8.0f,
            smallestIncrementKg = incrementKg.takeIf { it.isFinite() && it > 0f } ?: 2.5f
        )
    }

    /** Matches each template exercise by name and skips any missing/deleted ones without failing. */
    fun <T : Any> resolveSplitDays(
        spec: StarterSplitSpec,
        exercises: List<T>,
        nameOf: (T) -> String,
        incrementOf: (T) -> Float,
        isUnbranded: (T) -> Boolean,
        idOf: (T) -> Long,
        blockType: BlockType = BlockType.ACCUMULATION,
        weekInBlock: Int = 1
    ): List<ResolvedStarterDay<T>> {
        val lookup = exercises
            .sortedWith(compareBy<T>({ !isUnbranded(it) }, { idOf(it) }))
            .distinctBy { normalizeExerciseName(nameOf(it)) }
            .associateBy { normalizeExerciseName(nameOf(it)) }
        val config = blockType.weekConfig(weekInBlock)

        return spec.days.map { daySpec ->
            val resolvedSlots = daySpec.slots.mapNotNull { slotSpec ->
                val exercise = lookup[normalizeExerciseName(slotSpec.exerciseName)]
                    ?: return@mapNotNull null
                val strategy = ProgressionStrategy.RpeAuto(
                    targetReps = slotSpec.targetReps,
                    targetRpe = config.baseRpe,
                    backoffPercentage = config.backoffPercent,
                    backoffSetCount = config.backoffSets,
                    smallestIncrementKg = incrementOf(exercise)
                )
                ResolvedStarterSlot(
                    exercise = exercise,
                    targetReps = slotSpec.targetReps,
                    targetSets = slotSpec.targetSets,
                    strategy = strategy,
                    resolvedTargetSets = ProgressionEngine.topSetCount(strategy, slotSpec.targetSets)
                )
            }
            ResolvedStarterDay(name = daySpec.name, slots = resolvedSlots)
        }
    }
}
