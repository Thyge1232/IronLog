package com.example.mymenuapp.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.DayInput
import com.example.mymenuapp.domain.volume.PlannedVolumeCalculator
import com.example.mymenuapp.domain.volume.ProgramVolumeInputs
import com.example.mymenuapp.domain.volume.SlotInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ProgramWeekAdvanceTest {

    private lateinit var db: AppDatabase
    private lateinit var programDao: ProgramDao
    private lateinit var workoutDao: WorkoutDao
    private lateinit var repository: ProgramRepository
    private lateinit var analyticsRepository: AnalyticsRepository

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val benchId = 1L
    private val squatId = 2L
    private val pushDay = "Push"
    private val openDate = LocalDate.of(2026, 10, 26)
    private val oldDate = LocalDate.of(2026, 10, 19)

    private var programId = 0L
    private var dayId = 0L
    private var benchSlotId = 0L
    private var squatSlotId = 0L
    private var openWorkoutId = 0L
    private var openBenchId = 0L
    private var openSquatId = 0L
    private var laterWorkoutId = 0L
    private var oldWorkoutId = 0L
    private var oldBenchId = 0L

    private val accWeek1 = BlockType.ACCUMULATION.weekConfig(1)
    private val blockStrategy = ProgressionStrategy.RpeAuto(
        targetRpe = accWeek1.baseRpe,
        targetReps = 8,
        backoffPercentage = accWeek1.backoffPercent,
        backoffSetCount = accWeek1.backoffSets,
        smallestIncrementKg = 2.5f
    )
    private val blockJson =
        json.encodeToString(ProgressionStrategy.serializer(), blockStrategy)
    private val straightJson = json.encodeToString(
        ProgressionStrategy.serializer(),
        ProgressionStrategy.RpeAuto(
            targetRpe = 8.0f,
            targetReps = 10,
            backoffPercentage = 0f,
            backoffSetCount = 0,
            smallestIncrementKg = 2.5f
        )
    )

    @Before
    fun setUp() {
        seed()
    }

    private fun seed() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        programDao = db.programDao()
        workoutDao = db.workoutDao()
        val dispatcher = UnconfinedTestDispatcher()
        repository = ProgramRepository(programDao, workoutDao, db, json, dispatcher)
        analyticsRepository = AnalyticsRepository(
            db.analyticsDao(), workoutDao, db, dispatcher,
            object : com.example.mymenuapp.domain.TimeSource {
                override fun elapsedRealtimeMs(): Long = 0L
                override fun wallClockMs(): Long = System.currentTimeMillis()
            }
        )

        programId = programDao.insertProgram(
            ProgramTemplate(
                name = "PPL",
                isActive = true,
                isDraft = false,
                blockType = BlockType.ACCUMULATION.name,
                weekInBlock = 1,
                currentWeek = 1
            )
        )
        dayId = programDao.insertDay(
            WorkoutDayTemplate(programId = programId, name = pushDay, orderIndex = 0)
        )
        benchSlotId = programDao.insertSlot(
            ExerciseSlot(
                workoutDayId = dayId,
                exerciseId = benchId,
                orderIndex = 0,
                targetSets = 1,
                targetReps = 8,
                targetRpe = accWeek1.baseRpe,
                progressionStrategyJson = blockJson,
                progressionPreset = ProgressionPreset.BLOCK_DEFAULT.name
            )
        )
        squatSlotId = programDao.insertSlot(
            ExerciseSlot(
                workoutDayId = dayId,
                exerciseId = squatId,
                orderIndex = 1,
                targetSets = 4,
                targetReps = 10,
                targetRpe = 8.0f,
                progressionStrategyJson = straightJson,
                progressionPreset = ProgressionPreset.STRAIGHT_SETS.name
            )
        )

        openWorkoutId = workoutDao.insertPlannedWorkout(
            PlannedWorkout(
                scheduledDate = openDate,
                programId = programId,
                dayId = dayId,
                dayType = pushDay
            )
        )
        openBenchId = workoutDao.insertExercise(
            planned(
                workoutId = openWorkoutId,
                exerciseId = benchId,
                order = 0,
                sets = 1,
                reps = 8,
                rpe = accWeek1.baseRpe,
                strategyJson = blockJson,
                preset = ProgressionPreset.BLOCK_DEFAULT.name,
                nextWeight = 102.5,
                nextReps = 6,
                nextRpe = 7.5f
            )
        )
        openSquatId = workoutDao.insertExercise(
            planned(
                workoutId = openWorkoutId,
                exerciseId = squatId,
                order = 1,
                sets = 4,
                reps = 10,
                rpe = 8.0f,
                strategyJson = straightJson,
                preset = ProgressionPreset.STRAIGHT_SETS.name,
                nextWeight = 140.0,
                nextReps = 10,
                nextRpe = 8.5f
            )
        )

        laterWorkoutId = workoutDao.insertPlannedWorkout(
            PlannedWorkout(
                scheduledDate = openDate.plusDays(2),
                programId = programId,
                dayId = dayId,
                dayType = pushDay
            )
        )
        workoutDao.insertExercise(
            planned(
                workoutId = laterWorkoutId,
                exerciseId = benchId,
                order = 0,
                sets = 1,
                reps = 8,
                rpe = accWeek1.baseRpe,
                strategyJson = blockJson,
                preset = ProgressionPreset.BLOCK_DEFAULT.name
            )
        )

        oldWorkoutId = workoutDao.insertPlannedWorkout(
            PlannedWorkout(
                scheduledDate = oldDate,
                programId = programId,
                dayId = dayId,
                dayType = pushDay,
                isCompleted = true,
                blockType = BlockType.ACCUMULATION.name,
                weekInBlock = 1
            )
        )
        oldBenchId = workoutDao.insertExercise(
            planned(
                workoutId = oldWorkoutId,
                exerciseId = benchId,
                order = 0,
                sets = 1,
                reps = 8,
                rpe = accWeek1.baseRpe,
                strategyJson = blockJson,
                preset = ProgressionPreset.BLOCK_DEFAULT.name
            )
        )
        workoutDao.insertSetRaw(
            SetInput(
                plannedExerciseId = oldBenchId,
                setNumber = 1,
                reps = 8,
                rpe = 7.0f,
                weight = 100.0,
                isCompleted = true,
                volume = 800.0,
                estimated1RM = 0.0
            )
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `advancing from Accumulation week 1 to Intensification week 3 rewrites slots, plans and reports`() =
        runTest {
            assertEquals(
                "the old week counts 1 top set + 2 back-offs",
                3,
                cockpitPlanned(MuscleGroup.CHEST, BlockType.ACCUMULATION, 1)
            )
            assertEquals(4, cockpitPlanned(MuscleGroup.QUADS, BlockType.ACCUMULATION, 1))

            repository.advanceProgramToWeek(
                program = requireNotNull(programDao.getProgramById(programId)),
                blockType = BlockType.INTENSIFICATION,
                weekInBlock = 3,
                currentWeek = 2
            )

            val advanced = requireNotNull(programDao.getProgramById(programId))
            assertEquals(BlockType.INTENSIFICATION.name, advanced.blockType)
            assertEquals(3, advanced.weekInBlock)
            assertEquals(2, advanced.currentWeek)

            val benchSlot = requireNotNull(programDao.getSlotById(benchSlotId))
            assertEquals("the back-off sets must survive as straight sets", 3, benchSlot.targetSets)
            assertEquals(9.0f, benchSlot.targetRpe!!, 0f)
            val benchStrategy = parse(benchSlot.progressionStrategyJson)
            assertEquals(9.0f, benchStrategy.targetRpe, 0f)
            assertEquals(0, benchStrategy.backoffSetCount)
            assertEquals(0f, benchStrategy.backoffPercentage, 0f)
            assertEquals(8, benchStrategy.targetReps)

            val squatSlot = requireNotNull(programDao.getSlotById(squatSlotId))
            assertEquals(4, squatSlot.targetSets)
            assertEquals(8.0f, squatSlot.targetRpe!!, 0f)
            assertEquals(straightJson, squatSlot.progressionStrategyJson)

            val openRows = workoutDao.getExercisesForWorkoutDirect(openWorkoutId)
                .associateBy { it.id }
            val openBench = requireNotNull(openRows[openBenchId])
            assertEquals(3, openBench.targetSets)
            assertEquals(9.0f, openBench.targetRpe!!, 0f)
            assertEquals("a decided next RPE follows the new week", 9.0f, openBench.nextSessionTargetRpe!!, 0f)
            assertEquals("weight progression is not the week's business", 102.5, openBench.nextSessionTargetWeight!!, 0.0)
            assertEquals(6, openBench.nextSessionTargetReps)
            val openBenchStrategy = parse(openBench.progressionStrategyJson)
            assertEquals(9.0f, openBenchStrategy.targetRpe, 0f)
            assertEquals(0, openBenchStrategy.backoffSetCount)

            val openSquat = requireNotNull(openRows[openSquatId])
            assertEquals(4, openSquat.targetSets)
            assertEquals(8.0f, openSquat.targetRpe!!, 0f)
            assertEquals(8.5f, openSquat.nextSessionTargetRpe!!, 0f)
            assertEquals(straightJson, openSquat.progressionStrategyJson)

            val undecided = workoutDao.getExercisesForWorkoutDirect(laterWorkoutId).single()
            assertEquals(3, undecided.targetSets)
            assertEquals(9.0f, undecided.targetRpe!!, 0f)
            assertNull(
                "an undecided next RPE must stay null so the slot's strategy leads",
                undecided.nextSessionTargetRpe
            )

            val oldBench = workoutDao.getExercisesForWorkoutDirect(oldWorkoutId).single()
            assertEquals("history keeps the week it was trained in", 1, oldBench.targetSets)
            assertEquals(accWeek1.baseRpe, oldBench.targetRpe!!, 0f)
            assertEquals(blockJson, oldBench.progressionStrategyJson)

            val cockpitBlock = BlockType.fromString(advanced.blockType)
            assertEquals(
                "the cockpit must select the program's new week",
                CyclePlan.currentWeekIndex(BlockType.INTENSIFICATION, 3),
                CyclePlan.currentWeekIndex(cockpitBlock, advanced.weekInBlock)
            )
            assertEquals(
                "the cockpit must see the new week without double-scaling",
                3,
                cockpitPlanned(MuscleGroup.CHEST, cockpitBlock, advanced.weekInBlock)
            )
            assertEquals(4, cockpitPlanned(MuscleGroup.QUADS, cockpitBlock, advanced.weekInBlock))

            workoutDao.markWorkoutCompleteWithSurvey(
                workoutId = openWorkoutId,
                sleep = null,
                stress = null,
                fatigueRating = null,
                bodyweightKg = null,
                durationMinutes = null,
                blockType = null,
                weekInBlock = null,
                sessionStartedAt = null
            )
            workoutDao.insertSetRaw(
                SetInput(
                    plannedExerciseId = openBenchId,
                    setNumber = 1,
                    reps = 8,
                    rpe = 8.5f,
                    weight = 105.0,
                    isCompleted = true,
                    volume = 840.0,
                    estimated1RM = 0.0
                )
            )

            val samples = analyticsRepository.getRpeSamples(oldDate, openDate).first()
            assertEquals(2, samples.size)
            assertEquals(
                "the old session is judged against its own week",
                7.0f,
                samples.single { it.date == oldDate }.targetRpe,
                0f
            )
            assertEquals(
                "the new session is judged against Intensification week 3",
                9.0f,
                samples.single { it.date == openDate }.targetRpe,
                0f
            )
            assertTrue(samples.all { it.actualRpe != null })
        }

    @Test
    fun `advancing block week updates open manual set inputs for BLOCK_DEFAULT without touching completed or custom sets`() =
        runTest {
            val openBenchSetId = workoutDao.insertSetRaw(
                SetInput(
                    plannedExerciseId = openBenchId,
                    setNumber = 1,
                    reps = 8,
                    rpe = 7.0f,
                    weight = 100.0,
                    isCompleted = false,
                    isAutoGenerated = false,
                    volume = 800.0,
                    estimated1RM = 0.0
                )
            )
            val openSquatSetId = workoutDao.insertSetRaw(
                SetInput(
                    plannedExerciseId = openSquatId,
                    setNumber = 1,
                    reps = 10,
                    rpe = 8.0f,
                    weight = 120.0,
                    isCompleted = false,
                    isAutoGenerated = false,
                    volume = 1200.0,
                    estimated1RM = 0.0
                )
            )

            repository.advanceProgramToWeek(
                program = requireNotNull(programDao.getProgramById(programId)),
                blockType = BlockType.INTENSIFICATION,
                weekInBlock = 3,
                currentWeek = 2
            )

            val updatedBenchSet = workoutDao.getSetsForExerciseDirect(openBenchId).single { it.id == openBenchSetId }
            assertEquals(9.0f, updatedBenchSet.rpe!!, 0.001f)

            val untouchedSquatSet = workoutDao.getSetsForExerciseDirect(openSquatId).single { it.id == openSquatSetId }
            assertEquals(8.0f, untouchedSquatSet.rpe!!, 0.001f)

            val completedOldSet = workoutDao.getSetsForExerciseDirect(oldBenchId).single()
            assertEquals(7.0f, completedOldSet.rpe!!, 0.001f)
        }

    @Test
    fun `advanceProgramToWeekWithReset drops only STRAIGHT_SETS once after Peak and restores weights on undo`() =
        runTest {
            programDao.advanceProgramToWeek(
                id = programId,
                blockType = BlockType.PEAK.name,
                weekInBlock = 2,
                currentWeek = 9
            )
            programDao.updateSlotWeightDirect(benchSlotId, 120.0) // BLOCK_DEFAULT
            programDao.updateSlotWeightDirect(squatSlotId, 102.5) // STRAIGHT_SETS
            val hitSlotId = programDao.insertSlot(
                ExerciseSlot(
                    workoutDayId = dayId,
                    exerciseId = 3L,
                    orderIndex = 2,
                    targetSets = 2,
                    targetReps = 8,
                    targetWeight = 80.0,
                    progressionPreset = ProgressionPreset.HIT_STANDARD.name
                )
            )
            val emptyStraightSlotId = programDao.insertSlot(
                ExerciseSlot(
                    workoutDayId = dayId,
                    exerciseId = 4L,
                    orderIndex = 3,
                    targetSets = 3,
                    targetReps = 12,
                    targetWeight = null,
                    progressionPreset = ProgressionPreset.STRAIGHT_SETS.name
                )
            )

            // Peak -> Deload drops STRAIGHT_SETS from 102.5 -> 90.0 (10% floored to 2.5 kg).
            val adjustments = repository.advanceProgramToWeekWithReset(
                program = requireNotNull(programDao.getProgramById(programId)),
                blockType = BlockType.DELOAD,
                weekInBlock = 1,
                currentWeek = 10,
                dropPct = 10
            )
            assertEquals(1, adjustments.size)
            assertEquals(squatSlotId, adjustments.single().slotId)
            assertEquals(102.5, adjustments.single().oldWeight, 1e-9)
            assertEquals(90.0, adjustments.single().newWeight, 1e-9)

            val slotsAfterDeload = programDao.getSlotsForDaySync(dayId).associateBy { it.id }
            assertEquals(120.0, slotsAfterDeload.getValue(benchSlotId).targetWeight!!, 1e-9)
            assertEquals(90.0, slotsAfterDeload.getValue(squatSlotId).targetWeight!!, 1e-9)
            assertEquals(80.0, slotsAfterDeload.getValue(hitSlotId).targetWeight!!, 1e-9)
            assertNull(slotsAfterDeload.getValue(emptyStraightSlotId).targetWeight)

            // Deload -> Accumulation must NOT drop again.
            val secondAdjustments = repository.advanceProgramToWeekWithReset(
                program = requireNotNull(programDao.getProgramById(programId)),
                blockType = BlockType.ACCUMULATION,
                weekInBlock = 1,
                currentWeek = 11,
                dropPct = 10
            )
            assertTrue(secondAdjustments.isEmpty())
            assertEquals(90.0, programDao.getSlotsForDaySync(dayId).single { it.id == squatSlotId }.targetWeight!!, 1e-9)

            // Undo from Deload restores Peak and 102.5 kg atomically.
            repository.advanceProgramToWeekWithReset(
                program = requireNotNull(programDao.getProgramById(programId)),
                blockType = BlockType.PEAK,
                weekInBlock = 2,
                currentWeek = 9,
                restoreSlotWeights = adjustments
            )
            assertEquals(BlockType.PEAK.name, programDao.getProgramById(programId)!!.blockType)
            assertEquals(102.5, programDao.getSlotsForDaySync(dayId).single { it.id == squatSlotId }.targetWeight!!, 1e-9)
        }

    private fun parse(raw: String?): ProgressionStrategy.RpeAuto =
        json.decodeFromString<ProgressionStrategy>(requireNotNull(raw))
            as ProgressionStrategy.RpeAuto

    private fun planned(
        workoutId: Long,
        exerciseId: Long,
        order: Int,
        sets: Int,
        reps: Int,
        rpe: Float,
        strategyJson: String,
        preset: String,
        nextWeight: Double? = null,
        nextReps: Int? = null,
        nextRpe: Float? = null
    ) = PlannedExercise(
        workoutId = workoutId,
        exerciseId = exerciseId,
        order = order,
        targetSets = sets,
        targetReps = reps,
        targetRpe = rpe,
        progressionStrategyJson = strategyJson,
        progressionPreset = preset,
        nextSessionTargetWeight = nextWeight,
        nextSessionTargetReps = nextReps,
        nextSessionTargetRpe = nextRpe
    )

    private suspend fun cockpitPlanned(
        muscle: MuscleGroup,
        block: BlockType,
        week: Int
    ): Int {
        val slots = programDao.getSlotsForDaySync(dayId)
        val inputs = ProgramVolumeInputs(
            days = listOf(DayInput(dayId, pushDay, 0, isRestDay = false)),
            slots = slots.map { slot ->
                SlotInput(
                    slotId = slot.id,
                    exerciseId = slot.exerciseId,
                    exerciseName = if (slot.exerciseId == benchId) "Bench" else "Squat",
                    primaryMuscles = listOf(
                        if (slot.exerciseId == benchId) MuscleGroup.CHEST else MuscleGroup.QUADS
                    ),
                    strategyJson = slot.progressionStrategyJson,
                    rpe = slot.targetRpe?.toString() ?: "",
                    declaredSets = slot.targetSets,
                    dayId = dayId
                )
            },
            restDaysPerRotation = -1,
            blockType = block,
            weekInBlock = week,
            hiddenMuscles = emptySet()
        )
        val cycleWeek = CyclePlan.cycle.single {
            it.block == block && it.weekInBlock == week
        }
        return PlannedVolumeCalculator.computeLedger(inputs, emptyMap(), cycleWeek)
            .single { it.muscle == muscle }
            .planned
    }
}
