package com.example.mymenuapp.data.repository

import android.content.ClipboardManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.local.WorkoutExerciseSetJoin
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.ai.AiReportEngine
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AiExportRepositoryTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val analyticsRepository = mockk<AnalyticsRepository>(relaxed = true)
    private val exerciseRepository = mockk<ExerciseRepository>(relaxed = true)
    private val userPrefsRepository = mockk<UserPreferencesRepository>(relaxed = true)
    private val promptEngine = mockk<AiReportEngine>(relaxed = true)
    private val trainingProgramRepository = mockk<TrainingProgramRepository>(relaxed = true)
    private val loggingRepository = mockk<LoggingRepository>(relaxed = true)
    private val targetRepository = mockk<MuscleGroupTargetRepository>(relaxed = true)
    private val programDao = mockk<ProgramDao>(relaxed = true)
    private val workoutDao = mockk<WorkoutDao>(relaxed = true)
    private val db = mockk<AppDatabase>(relaxed = true)

    private val today = LocalDate.of(2026, 3, 2)
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long =
            today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun createRepository(): AiExportRepository = AiExportRepository(
        analyticsRepository = analyticsRepository,
        exerciseRepository = exerciseRepository,
        userPrefsRepository = userPrefsRepository,
        promptEngine = promptEngine,
        trainingProgramRepository = trainingProgramRepository,
        loggingRepository = loggingRepository,
        targetRepository = targetRepository,
        programDao = programDao,
        workoutDao = workoutDao,
        db = db,
        context = context,
        ioDispatcher = testDispatcher,
        defaultDispatcher = testDispatcher,
        timeSource = timeSource
    )

    @Test
    fun `AiExportViewModel has zero Context or Room DAO imports`() {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val vmFile = generateSequence(dir) { it.parentFile }
            .map { File(it, "app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportViewModel.kt") }
            .firstOrNull { it.isFile }
            ?: error("Could not locate AiExportViewModel.kt")

        val imports = vmFile.readLines().filter { it.trimStart().startsWith("import ") }
        assertFalse(imports.any { "android.content.Context" in it })
        assertFalse(imports.any { "AppDatabase" in it })
        assertFalse(imports.any { "ProgramDao" in it })
        assertFalse(imports.any { "WorkoutDao" in it })
    }

    @Test
    fun `cleanupExpiredExportFiles deletes files older than 24h in exports and shares`() {
        val repository = createRepository()
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val sharesDir = File(context.cacheDir, "shares").apply { mkdirs() }
        val staleExport = File(exportsDir, "stale.csv").apply {
            writeText("old")
            setLastModified(timeSource.wallClockMs() - 25L * 60 * 60 * 1000L)
        }
        val staleShare = File(sharesDir, "stale_share.txt").apply {
            writeText("old")
            setLastModified(timeSource.wallClockMs() - 25L * 60 * 60 * 1000L)
        }
        val freshExport = File(exportsDir, "fresh.csv").apply {
            writeText("new")
            setLastModified(timeSource.wallClockMs() - 60_000L)
        }

        repository.cleanupExpiredExportFiles(nowMs = timeSource.wallClockMs())

        assertFalse(staleExport.exists())
        assertFalse(staleShare.exists())
        assertTrue(freshExport.exists())
    }

    @Test
    fun `writePromptToCache writes and deletePromptCacheAsync removes prompt cache`() = runTest(testDispatcher) {
        val repository = createRepository()
        val cacheFile = File(context.cacheDir, AiExportRepository.PROMPT_CACHE_FILE_NAME)

        repository.writePromptToCache("Squat 100 kg x 5")
        assertTrue(cacheFile.exists())
        assertEquals("Squat 100 kg x 5", cacheFile.readText())

        repository.deletePromptCacheAsync()
        assertFalse(cacheFile.exists())
    }

    @Test
    fun `copyPromptToClipboard writes prompt text to system clipboard`() {
        val repository = createRepository()
        repository.copyPromptToClipboard("Bench 80 kg x 8")

        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("Bench 80 kg x 8", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
    }

    @Test
    fun `generateCsvToFile writes valid CSV and skips empty LEFT JOIN rows`() = runTest(testDispatcher) {
        val repository = createRepository()
        val loggedSet = WorkoutExerciseSetJoin(
            workoutId = 1L,
            scheduledDate = today,
            programId = 1L,
            dayId = 1L,
            dayType = null,
            workoutCompleted = true,
            sleepQuality = null,
            lifeStress = null,
            sessionFatigueRating = null,
            bodyweightKg = null,
            durationMinutes = null,
            blockType = null,
            weekInBlock = null,
            sessionStartedAt = null,
            exerciseId = 7L,
            baseExerciseId = 7L,
            workoutIdRef = 1L,
            order = 0,
            targetSets = 3,
            targetReps = 5,
            targetWeight = 100.0,
            targetRpe = 7.0f,
            exerciseNotes = null,
            progressionStrategyJson = null,
            nextSessionTargetWeight = null,
            nextSessionTargetReps = null,
            nextSessionTargetRpe = null,
            consecutiveFailures = null,
            setId = 1L,
            setNumber = 1,
            reps = 5,
            rpe = 7.0f,
            weight = 100.0,
            setCompleted = true,
            isAutoGenerated = false,
            volume = 500.0,
            estimated1RM = 0.0
        )
        val emptyRow = loggedSet.copy(workoutId = 2L, setId = null, setNumber = null, weight = null, reps = null, setCompleted = null)
        every { analyticsRepository.exportWorkoutDataFlow(any(), any(), any()) } returns flowOf(listOf(emptyRow, loggedSet))
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns emptyList()

        val csv = repository.generateCsvToFile(today.minusWeeks(4), today)
        val lines = csv.readLines()

        assertTrue(csv.exists())
        assertEquals(2, lines.size)
        assertTrue(lines[0].startsWith("date,exercise,setNumber,"))
        assertTrue(lines[1].startsWith("2026-03-02,Ex7,1,"))
    }
}
