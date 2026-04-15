// data/local/MuscleGroupTargetDao.kt
package com.example.mymenuapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.mymenuapp.data.models.MuscleGroupTarget
import kotlinx.coroutines.flow.Flow

@Dao
interface MuscleGroupTargetDao {
    @Query("SELECT * FROM muscle_group_targets")
    fun getAllTargetsFlow(): Flow<List<MuscleGroupTarget>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTargets(targets: List<MuscleGroupTarget>)

    @Query("SELECT weeklyTarget FROM muscle_group_targets WHERE muscleGroup = :muscleGroup")
    suspend fun getTargetForGroup(muscleGroup: String): Int?
}