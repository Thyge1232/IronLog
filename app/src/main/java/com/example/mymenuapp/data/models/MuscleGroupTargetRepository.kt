// data/repository/MuscleGroupTargetRepository.kt
package com.example.mymenuapp.data.repository

import com.example.mymenuapp.data.local.MuscleGroupTargetDao
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.MuscleGroupTarget
import com.example.mymenuapp.data.models.getDefaultTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MuscleGroupTargetRepository @Inject constructor(
    private val dao: MuscleGroupTargetDao
) {
    fun getAllTargetsFlow(): Flow<Map<MuscleGroup, Int>> =
        dao.getAllTargetsFlow().map { list ->
            list.associate { target ->
                MuscleGroup.valueOf(target.muscleGroup) to target.weeklyTarget
            }
        }

    suspend fun saveTargets(targets: Map<MuscleGroup, Int>) {
        val entities = targets.map { (muscle, target) ->
            MuscleGroupTarget(
                muscleGroup = muscle.name,
                weeklyTarget = target,
                updatedAt = System.currentTimeMillis()
            )
        }
        dao.saveTargets(entities)
    }

    suspend fun getTarget(muscleGroup: MuscleGroup): Int {
        return dao.getTargetForGroup(muscleGroup.name) ?: getDefaultTarget(muscleGroup)
    }
}