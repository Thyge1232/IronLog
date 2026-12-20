package com.example.ironlog.data.repository

import com.example.ironlog.data.local.MuscleGroupTargetDao
import com.example.ironlog.data.models.MuscleGroup
import com.example.ironlog.data.models.MuscleGroupTarget
import com.example.ironlog.domain.TimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MuscleGroupTargetRepository @Inject constructor(
    private val dao: MuscleGroupTargetDao,
    private val timeSource: TimeSource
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
        val now = timeSource.wallClockMs()
        val entities = targets.map { (muscle, target) ->
            MuscleGroupTarget(
                muscleGroup = muscle.name,
                weeklyTarget = target,
                updatedAt = now
            )
        }
        dao.saveTargets(entities)
    }

}
