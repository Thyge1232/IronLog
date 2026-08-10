package com.example.mymenuapp.data.models

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Immutable
@Entity(tableName = "exercises")
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val primaryMuscles: List<MuscleGroup> = emptyList(),
    val secondaryMuscles: List<MuscleGroup> = emptyList(),
    val isCustom: Boolean = false,
    val parentId: String? = null,
    val equipment: EquipmentType? = null,
    val notes: String? = null,
    val defaultCues: List<String> = emptyList(),
    val isDeleted: Boolean = false,
    val movementPattern: String? = null,
    val brand: String? = null,
    val preferredIncrementKg: Float = 2.5f,
    val sledWeightKg: Double = 0.0
)
/**
 * Name plus brand, for anywhere two machines share a movement name.
 *
 * A Leg Press on a Matrix and a Leg Press on a Gym80 are separate exercises with separate history,
 * and the loads are not comparable — different leverage, different stack. The app's own screens say
 * so ("Lat Pulldown · Matrix"), but the AI export and the CSV both wrote the bare name, so two rows
 * called "Leg Press" carried different weights with nothing to explain the difference. A model
 * reading that has to treat it either as one exercise that jumps around, or as an error.
 *
 * Kept here rather than at each call site because the export and the CSV derived their names
 * independently and would drift the moment one of them was fixed alone.
 */
fun Exercise.displayName(): String =
    brand?.takeIf { it.isNotBlank() }?.let { "$name · $it" } ?: name

@Serializable
enum class MuscleGroup {
    CHEST, BACK, SHOULDERS, BICEPS, TRICEPS,
    QUADS, HAMSTRINGS, GLUTES, CALVES, CORE,
    FOREARMS
}
@Serializable
enum class MuscleCategory { UPPER, LEGS, CORE }

fun MuscleGroup.toCategory(): MuscleCategory = when(this) {
    MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS,
    MuscleGroup.GLUTES, MuscleGroup.CALVES -> MuscleCategory.LEGS
    MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.SHOULDERS,
    MuscleGroup.BICEPS, MuscleGroup.TRICEPS, MuscleGroup.FOREARMS -> MuscleCategory.UPPER
    MuscleGroup.CORE -> MuscleCategory.CORE
}
@Serializable
enum class EquipmentType {
    BARBELL, DUMBBELL, CABLE, MACHINE, BODYWEIGHT, KETTLEBELL, BAND
}

fun EquipmentType.defaultIncrementKg(): Float = when (this) {
    EquipmentType.DUMBBELL   -> 2.0f
    EquipmentType.BODYWEIGHT -> 0.0f
    else                     -> 2.5f
}