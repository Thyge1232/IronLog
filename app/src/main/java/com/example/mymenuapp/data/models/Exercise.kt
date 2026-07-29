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