package com.example.mymenuapp.data.repository

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.FileProvider
import com.example.mymenuapp.BuildConfig
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.displayName
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.ai.AiReportEngine
import com.example.mymenuapp.domain.ai.ExportConfig
import com.example.mymenuapp.domain.ai.WeeklyVolumeData
import com.example.mymenuapp.domain.ai.WorkoutWithExercisesAndSetsManual
import com.example.mymenuapp.ui.screens.analytics.AiExportDataLoader
import com.example.mymenuapp.ui.screens.analytics.AiExportLoadResult
import com.example.mymenuapp.ui.screens.analytics.AiExportPatchHandler
import com.example.mymenuapp.ui.screens.analytics.buildCsvLine
import com.example.mymenuapp.ui.screens.analytics.copyPromptToClipboard as copyPromptToSystemClipboard
import com.example.mymenuapp.ui.screens.analytics.defaultIronLogJson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

@Singleton
class AiExportRepository @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    private val exerciseRepository: ExerciseRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val promptEngine: AiReportEngine,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val loggingRepository: LoggingRepository,
    private val targetRepository: MuscleGroupTargetRepository,
    private val programDao: ProgramDao,
    private val workoutDao: WorkoutDao,
    private val db: AppDatabase,
    @ApplicationContext private val context: Context,
    @Named("io_dispatcher") internal val ioDispatcher: CoroutineDispatcher,
    @Named("default_dispatcher") internal val defaultDispatcher: CoroutineDispatcher,
    internal val timeSource: TimeSource,
    @Named("ironlog_json") private val json: Json = defaultIronLogJson,
) {

    internal val patchHandler = AiExportPatchHandler(
        programDao = programDao,
        workoutDao = workoutDao,
        db = db,
        trainingProgramRepository = trainingProgramRepository,
        exerciseRepository = exerciseRepository,
        loggingRepository = loggingRepository,
        userPrefsRepository = userPrefsRepository,
        timeSource = timeSource,
        ioDispatcher = ioDispatcher,
        defaultDispatcher = defaultDispatcher,
        json = json,
    )

    private val dataLoader = AiExportDataLoader(
        analyticsRepository = analyticsRepository,
        exerciseRepository = exerciseRepository,
        userPrefsRepository = userPrefsRepository,
        trainingProgramRepository = trainingProgramRepository,
        loggingRepository = loggingRepository,
        targetRepository = targetRepository,
        ioDispatcher = ioDispatcher,
        defaultDispatcher = defaultDispatcher,
        json = json,
    )

    fun userPreferencesFlow(): Flow<UserPreferences> = userPrefsRepository.userPreferencesFlow

    suspend fun saveAiSelectedExercises(ids: Set<Long>) =
        userPrefsRepository.saveAiSelectedExercises(ids)

    fun getPinnedKeyLiftIds(): Flow<Set<Long>?> = userPrefsRepository.getPinnedKeyLiftIds()

    suspend fun setHasSeenAiDisclaimer(seen: Boolean) =
        userPrefsRepository.setHasSeenAiDisclaimer(seen)

    internal suspend fun loadExportData(
        range: Pair<LocalDate, LocalDate>,
        currentDateProvider: () -> LocalDate,
        presetExerciseIds: () -> Set<Long>?,
    ): AiExportLoadResult = dataLoader.load(
        range = range,
        currentDateProvider = currentDateProvider,
        presetExerciseIds = presetExerciseIds,
    )

    fun generatePrompt(
        workouts: List<WorkoutWithExercisesAndSetsManual>,
        config: ExportConfig,
        activeProgram: AiReportEngine.ActiveProgramContext?,
        weeklyVolume: Map<Int, WeeklyVolumeData>,
        extendedTrendData: Map<Long, List<Pair<LocalDate, Double>>>?,
        muscleTargets: Map<MuscleGroup, Int>,
        baselineTargets: Map<MuscleGroup, Int>,
        today: LocalDate,
    ): Pair<String, Int> = promptEngine.generatePrompt(
        workouts = workouts,
        config = config,
        activeProgram = activeProgram,
        weeklyVolume = weeklyVolume,
        muscleTargets = muscleTargets,
        baselineTargets = baselineTargets,
        extendedTrendData = extendedTrendData,
        today = today,
    )

    suspend fun writePromptToCache(prompt: String) {
        if (!BuildConfig.DEBUG || prompt.isBlank()) return
        runCatching {
            withContext(ioDispatcher) {
                File(context.cacheDir, PROMPT_CACHE_FILE_NAME).writeText(prompt)
            }
        }.onFailure { Log.e("AiExport", "Could not write prompt copy", it) }
    }

    fun deletePromptCacheAsync() {
        val cacheDir = context.cacheDir
        CoroutineScope(SupervisorJob() + ioDispatcher).launch {
            runCatching {
                File(cacheDir, PROMPT_CACHE_FILE_NAME).delete()
            }
        }
    }

    internal fun cleanupExpiredExportFiles(nowMs: Long = timeSource.wallClockMs()) {
        val cutoffMs = nowMs - EXPORT_CACHE_TTL_MS
        listOf("exports", "shares").forEach { folder ->
            val dir = File(context.cacheDir, folder)
            if (!dir.exists() || !dir.isDirectory) return@forEach
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.lastModified() < cutoffMs) {
                    runCatching { file.delete() }
                }
            }
        }
    }

    fun copyPromptToClipboard(prompt: String) {
        copyPromptToSystemClipboard(context, prompt)
    }

    suspend fun shareLargePrompt(bytes: ByteArray): Result<Unit> = try {
        val promptFile = withContext(ioDispatcher) {
            cleanupExpiredExportFiles()
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            File(exportDir, "ironlog_prompt_share.txt").apply { writeBytes(bytes) }
        }
        shareExportFile(
            file = promptFile,
            mimeType = "text/plain",
            subject = "IronLog AI Prompt",
            chooserTitle = "Share prompt",
            noAppMessage = "No app available to share prompt.",
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun shareCsv(start: LocalDate, end: LocalDate): Result<Unit> = try {
        val csvFile = generateCsvToFile(start, end)
        shareExportFile(
            file = csvFile,
            mimeType = "text/csv",
            subject = "Workout log CSV",
            chooserTitle = "Export CSV",
            noAppMessage = "No app available to export CSV file.",
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    internal suspend fun generateCsvToFile(start: LocalDate, end: LocalDate): File =
        withContext(ioDispatcher) {
            // A completed workout with no planned exercise or no logged set arrives as a LEFT JOIN
            // row with null ids; skip both so phantom/empty rows are never written to CSV.
            val allRows = analyticsRepository.exportWorkoutDataFlow(start, end).first()
                .filter { it.exerciseId != null && it.setId != null }
            val allBaseIds = allRows.mapNotNull { it.baseExerciseId }.toSet()
            val nameMap = exerciseRepository.getExercisesByIds(allBaseIds)
                .associate { it.id to it.displayName() }

            val exMaxBySessionExercise: Map<Pair<Long, Long>, Double> = allRows
                .filter { it.setCompleted == true }
                .mapNotNull { row ->
                    val baseId = row.baseExerciseId ?: row.exerciseId ?: return@mapNotNull null
                    (row.workoutId to baseId) to (row.weight ?: 0.0)
                }
                .groupBy({ it.first }, { it.second })
                .mapValues { (_, weights) -> weights.max() }

            val adherenceByWorkout: Map<Long, Int?> = allRows
                .groupBy { it.workoutId }
                .mapValues { (_, rows) ->
                    // Same warm-up rule as the prompt's adherence figure; back-offs are scored
                    // against the back-off RPE, so this map must match `rpeAdherence`.
                    val samples = rows
                        .filter { row ->
                            val baseId = row.baseExerciseId ?: row.exerciseId
                            row.setId != null && promptEngine.isLoggedSet(
                                isCompleted = row.setCompleted == true,
                                weight = row.weight ?: 0.0,
                                exMax = baseId?.let { exMaxBySessionExercise[row.workoutId to it] }
                                    ?: 0.0
                            )
                        }
                        .map { row ->
                            row.rpe to promptEngine.resolveSetTargetRpe(
                                row.progressionStrategyJson,
                                row.targetRpe,
                                row.setNumber ?: 1
                            )
                        }
                    promptEngine.computeRpeAdherence(samples)?.percent
                }

            cleanupExpiredExportFiles()
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val csvFile = File(exportDir, "ironlog_export_latest.csv")
            csvFile.bufferedWriter().use { writer ->
                // No trailing `note` column: no screen could write set_inputs.note, so it was always empty.
                writer.write("date,exercise,setNumber,weight,reps,rpe,estimated1RM,volume,sleep,stress,sessionRPE,rpeAdherence,durationMinutes,blockType,weekInBlock\n")

                allRows.forEach { row ->
                    buildCsvLine(row, nameMap, adherenceByWorkout)?.let { writer.write(it) }
                }
            }
            csvFile
        }

    private fun shareExportFile(
        file: File,
        mimeType: String,
        subject: String,
        chooserTitle: String,
        noAppMessage: String,
    ): Result<Unit> {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, subject, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooserIntent = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(chooserIntent)
        }.fold(
            onSuccess = { Result.success(Unit) },
            onFailure = { Result.failure(IllegalStateException(noAppMessage, it)) }
        )
    }

    companion object {
        internal const val PROMPT_CACHE_FILE_NAME = "ironlog_prompt_latest.txt"
        internal const val EXPORT_CACHE_TTL_MS = 24L * 60 * 60 * 1000L
    }
}
