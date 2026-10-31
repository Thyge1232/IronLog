package com.example.mymenuapp.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.TimeSource
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** A NULL preset is the column's BLOCK_DEFAULT; the week must therefore reach the next session. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ProgressionPresetAdvanceTest {

    private lateinit var db: AppDatabase
    private lateinit var programDao: ProgramDao
    private lateinit var workoutDao: WorkoutDao
    private lateinit var programRepository: ProgramRepository
    private lateinit var loggingRepository: LoggingRepository

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val ioDispatcher = UnconfinedTestDispatcher()

    private val benchId = 1L
    private val squatId = 2L
    private val oldDate = LocalDate.of(2026, 10, 19)
    private val openDate = LocalDate.of(2026, 10, 26)
    private val nextDate = LocalDate.of(2026, 11, 2)

    private var programId = 0L
    private var dayId = 0L
    private var benchSlotId = 0L
    private var squatSlotId = 0L
    private var openWorkoutId = 0L
    private var openBenchId = 0L

    private val accWeek1 = BlockType.ACCUMULATION.weekConfig(1)
    private val accJson = json.encodeToString(
        ProgressionStrategy.serializer(),
        ProgressionStrategy.RpeAuto(
            targetReps = 8,
            targetRpe = accWeek1.baseRpe,
            backoffPercentage = accWeek1.backoffPercent,
            backoffSetCount = accWeek1.backoffSets,
            smallestIncrementKg = 2.5f,
        ),
    )
    private val customJson = json.encodeToString(
        ProgressionStrategy.serializer(),
        ProgressionStrategy.RpeAuto(
            targetReps = 8,
            targetRpe = 8.0f,
            backoffPercentage = 0f,
            backoffSetCount = 0,
            smallestIncrementKg = 2.5f,
        ),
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
        programRepository = ProgramRepository(programDao, workoutDao, db, json, ioDispatcher)
        loggingRepository = LoggingRepository(
            workoutDao, programDao, db.exerciseDao(), db, json, ioDispatcher,
            object : TimeSource {
                override fun elapsedRealtimeMs() = 0L
                override fun wallClockMs() = 0L
            }
        )

        programId = programDao.insertProgram(
            ProgramTemplate(
                name = "PPL",
                isActive = true,
                isDraft = false,
                blockType = BlockType.ACCUMULATION.name,
                weekInBlock = 1,
                currentWeek = 1,
            )
        )
        dayId = programDao.insertDay(
            WorkoutDayTemplate(programId = programId, name = "Push", orderIndex = 0)
        )
        benchSlotId = programDao.insertSlot(
            ExerciseSlot(
                workoutDayId = dayId,
                exerciseId = benchId,
                orderIndex = 0,
                targetSets = 1,
                targetReps = 8,
                targetRpe = accWeek1.baseRpe,
                progressionStrategyJson = accJson,
                progressionPreset = null,
            )
        )
        squatSlotId = programDao.insertSlot(
            ExerciseSlot(
                workoutDayId = dayId,
                exerciseId = squatId,
                orderIndex = 1,
                targetSets = 4,
                targetReps = 8,
                targetRpe = 8.0f,
                progressionStrategyJson = customJson,
                progressionPreset = ProgressionPreset.CUSTOM.name,
            )
        )

        openWorkoutId = workoutDao.insertPlannedWorkout(
            PlannedWorkout(
                scheduledDate = openDate,
                programId = programId,
                dayId = dayId,
                dayType = "Push",
            )
        )
        openBenchId = workoutDao.insertExercise(
            planned(openWorkoutId, benchId, preset = null, nextRpe = accWeek1.baseRpe)
        )
        workoutDao.insertExercise(
            planned(
                openWorkoutId,
                squatId,
                preset = ProgressionPreset.CUSTOM.name,
                nextRpe = 8.0f,
            )
        )

        val oldWorkoutId = workoutDao.insertPlannedWorkout(
            PlannedWorkout(
                scheduledDate = oldDate,
                programId = programId,
                dayId = dayId,
                dayType = "Push",
                isCompleted = true,
            )
        )
        workoutDao.insertExercise(
            planned(oldWorkoutId, benchId, preset = null, nextRpe = null)
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun planned(
        workoutId: Long,
        exerciseId: Long,
        preset: String?,
        nextRpe: Float?,
    ) = PlannedExercise(
        exerciseId = exerciseId,
        workoutId = workoutId,
        order = 0,
        targetSets = 1,
        targetReps = 8,
        targetRpe = accWeek1.baseRpe,
        progressionStrategyJson = accJson,
        progressionPreset = preset,
        nextSessionTargetWeight = 102.5,
        nextSessionTargetReps = 8,
        nextSessionTargetRpe = nextRpe,
    )

    private suspend fun advanceToIntensificationWeek3() {
        programRepository.advanceProgramToWeek(
            program = requireNotNull(programDao.getProgramById(programId)),
            blockType = BlockType.INTENSIFICATION,
            weekInBlock = 3,
            currentWeek = 2,
        )
    }

    private fun parse(raw: String?): ProgressionStrategy.RpeAuto =
        json.decodeFromString<ProgressionStrategy>(requireNotNull(raw))
            as ProgressionStrategy.RpeAuto

    @Test
    fun `a null preset slot and its open row follow the new week`() = runTest {
        advanceToIntensificationWeek3()

        val slot = requireNotNull(programDao.getSlotById(benchSlotId))
        assertEquals(9.0f, slot.targetRpe!!, 0f)
        val slotStrategy = parse(slot.progressionStrategyJson)
        assertEquals(9.0f, slotStrategy.targetRpe, 0f)
        assertEquals(0, slotStrategy.backoffSetCount)
        assertEquals("the back-off sets are carried, not dropped", 3, slot.targetSets)

        val openBench = workoutDao.getExercisesForWorkoutDirect(openWorkoutId)
            .single { it.id == openBenchId }
        assertEquals(9.0f, openBench.targetRpe!!, 0f)
        assertEquals(
            "a decided next RPE follows the new week",
            9.0f,
            openBench.nextSessionTargetRpe!!,
            0f,
        )
        assertEquals(
            "weight progression is not the week's business",
            102.5,
            openBench.nextSessionTargetWeight!!,
            0.0,
        )
        assertEquals(8, openBench.nextSessionTargetReps)

        val customSlot = requireNotNull(programDao.getSlotById(squatSlotId))
        assertEquals("a named preset keeps its own RPE", 8.0f, customSlot.targetRpe!!, 0f)
        assertEquals(customJson, customSlot.progressionStrategyJson)
    }

    @Test
    fun `the next session reads the new week's RPE from the slot when none is decided`() = runTest {
        advanceToIntensificationWeek3()

        val result = loggingRepository.createSessionFromTemplate(dayId, nextDate)
        val workoutId = (result as LoggingRepository.CreateSessionResult.Success).workoutId

        val bench = workoutDao.getExercisesForWorkoutDirect(workoutId).single { it.exerciseId == benchId }
        assertEquals(9.0f, bench.targetRpe!!, 0f)
        assertEquals(
            "the resolved preset is written back, not left NULL",
            ProgressionPreset.BLOCK_DEFAULT.name,
            bench.progressionPreset,
        )

        val sets = workoutDao.getSetsForExerciseDirect(bench.id)
        assertTrue("the session must generate its sets", sets.isNotEmpty())
        assertTrue(
            "the stale 7.0 on the slot's strategy must not reach the new week",
            sets.all { it.rpe == 9.0f },
        )
    }
}
