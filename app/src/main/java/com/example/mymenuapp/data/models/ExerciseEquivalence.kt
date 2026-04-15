package com.example.mymenuapp.data.models

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

// FASE 1.4: ExerciseEquivalence
// Understøtter Load Suggestion ved Exercise Swap.
// Eksempel: DB Press er typisk 85% af Bench Press → ratio = 0.85f
//
// Relationen er IKKE symmetrisk — ratio fra A→B er ikke nødvendigvis 1/ratio B→A.
// Hvis brugeren swapper Bench → DB Press, slås fromExerciseId=bench, toExerciseId=db op.
// Suggested load = historisk e1RM for bench * ratio.
//
// Populeres initialt med fornuftige defaults og kan redigeres af brugeren.

@Entity(
    tableName = "exercise_equivalence",
    primaryKeys = ["fromExerciseId", "toExerciseId"],
    indices = [Index("toExerciseId")],
    foreignKeys = [
        ForeignKey(
            entity = Exercise::class,
            parentColumns = ["id"],
            childColumns = ["fromExerciseId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Exercise::class,
            parentColumns = ["id"],
            childColumns = ["toExerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ExerciseEquivalence(
    val fromExerciseId: Long,
    val toExerciseId: Long,

    // Brøkdel af fromExercise e1RM der bruges som startforslag til toExercise.
    // Gyldigt interval: 0.5f–1.5f. Værdier udenfor ignoreres i UI.
    val ratio: Float,

    // Brugerdefineret override — true hvis brugeren selv har justeret ratio
    val isUserDefined: Boolean = false,

    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)