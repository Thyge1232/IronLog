package com.example.ironlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.ironlog.data.models.MuscleGroupTarget
import kotlinx.coroutines.flow.Flow

@Dao
interface MuscleGroupTargetDao {
    @Query("SELECT * FROM muscle_group_targets")
    fun getAllTargetsFlow(): Flow<List<MuscleGroupTarget>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTargets(targets: List<MuscleGroupTarget>)
}