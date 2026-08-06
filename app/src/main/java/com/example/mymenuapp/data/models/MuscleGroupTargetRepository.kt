package com.example.mymenuapp.data.repository

import com.example.mymenuapp.data.local.MuscleGroupTargetDao
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.MuscleGroupTarget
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
            list.mapNotNull { target ->
                runCatching { MuscleGroup.valueOf(target.muscleGroup) }
                    .getOrNull()
                    ?.let { it to target.weeklyTarget }
            }.toMap()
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

}