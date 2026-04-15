package com.example.mymenuapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.mymenuapp.data.models.ExerciseEquivalence

@Dao
interface ExerciseEquivalenceDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEquivalence(equivalence: ExerciseEquivalence)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEquivalences(equivalences: List<ExerciseEquivalence>)

    // Slå ratio op ved Exercise Swap: "hvad svarer toExercise til ift. fromExercise?"
    @Query("SELECT * FROM exercise_equivalence WHERE fromExerciseId = :from AND toExerciseId = :to")
    suspend fun getEquivalence(from: Long, to: Long): ExerciseEquivalence?

    // Hent alle alternativer til en given øvelse (til Exercise Swap UI)
    @Query("SELECT * FROM exercise_equivalence WHERE fromExerciseId = :exerciseId")
    suspend fun getEquivalentsFor(exerciseId: Long): List<ExerciseEquivalence>

    // Brugeren justerer ratio manuelt
    @Update
    suspend fun updateEquivalence(equivalence: ExerciseEquivalence)

    @Query("DELETE FROM exercise_equivalence WHERE fromExerciseId = :from AND toExerciseId = :to")
    suspend fun deleteEquivalence(from: Long, to: Long)
}