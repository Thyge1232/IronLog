package com.example.mymenuapp.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.mymenuapp.data.backup.BackupPayload
import com.example.mymenuapp.data.backup.withZeroIdsNormalized
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.domain.TimeSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

// BK-02: kept apart because it is the export failure the user must not read as "saved".
class BackupVerificationException(message: String) : Exception(message)

// BK-Q3: a newer schema is refused because restore() clears every table and has no undo.
class BackupTooNewException(val fileDbVersion: Int, val appDbVersion: Int) :
    Exception("backup schema $fileDbVersion is newer than this build's $appDbVersion")

@Singleton
class BackupRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val userPrefsRepository: UserPreferencesRepository,
    private val timeSource: TimeSource,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
) {
    private val backupDao by lazy { db.backupDao() }
    private val json = Json { prettyPrint = true; encodeDefaults = true; ignoreUnknownKeys = true }

    private val currentDbVersion: Int get() = db.openHelper.readableDatabase.version

    suspend fun exportBackup(uri: Uri): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val text = json.encodeToString(BackupPayload.serializer(), buildPayload())
            // BK-01: "wt" truncates; "w" leaves the tail of a longer previous export.
            context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                ?: error("Cannot open output stream")
            verifyWritten(uri, text)
        }
    }

    private suspend fun buildPayload(): BackupPayload = BackupPayload(
        exportedAtMillis = timeSource.wallClockMs(),
        dbVersion = currentDbVersion,
        exercises = backupDao.getAllExercises(),
        programs = backupDao.getAllPrograms(),
        days = backupDao.getAllDays(),
        slots = backupDao.getAllSlots(),
        workouts = backupDao.getAllWorkouts(),
        plannedExercises = backupDao.getAllPlannedExercises(),
        sets = backupDao.getAllSets(),
        muscleTargets = backupDao.getAllMuscleTargets(),
        preferences = userPrefsRepository.exportSnapshot()
    )

    // BK-02: a backup counts as taken only once read back and decoded.
    private fun verifyWritten(uri: Uri, written: String) {
        val readBack = context.contentResolver.openInputStream(uri)
            ?.use { it.bufferedReader(Charsets.UTF_8).readText() }
            ?: throw BackupVerificationException("the file could not be reopened after writing")
        if (readBack.length != written.length) {
            throw BackupVerificationException(
                "the file holds ${readBack.length} characters, ${written.length} were written"
            )
        }
        runCatching { json.decodeFromString(BackupPayload.serializer(), readBack) }
            .onFailure { throw BackupVerificationException("the file could not be decoded: ${it.message}") }
    }

    suspend fun importBackup(uri: Uri): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { it.bufferedReader(Charsets.UTF_8).readText() }
                ?: error("Cannot open input stream")
            val payload = json.decodeFromString(BackupPayload.serializer(), text)
            if (payload.dbVersion > currentDbVersion) {
                throw BackupTooNewException(payload.dbVersion, currentDbVersion)
            }
            writePreRestoreCopy()
            restore(payload)
        }
    }

    // SYS-07: written after validation and before restore(); a failed write aborts the import.
    private suspend fun writePreRestoreCopy() {
        val payload = buildPayload()
        val text = json.encodeToString(BackupPayload.serializer(), payload)
        val dir = File(context.filesDir, PRE_RESTORE_DIR)
        if (!dir.isDirectory && !dir.mkdirs()) error("Cannot create ${dir.path}")
        File(dir, "$PRE_RESTORE_PREFIX${payload.exportedAtMillis}.json").writeText(text, Charsets.UTF_8)
        prunePreRestoreCopies(dir)
    }

    private fun prunePreRestoreCopies(dir: File) {
        dir.listFiles { f -> f.isFile && f.name.startsWith(PRE_RESTORE_PREFIX) && f.name.endsWith(".json") }
            ?.sortedByDescending { it.name.removePrefix(PRE_RESTORE_PREFIX).removeSuffix(".json").toLongOrNull() ?: 0L }
            ?.drop(PRE_RESTORE_KEEP)
            ?.forEach { runCatching { it.delete() } }
    }

    private suspend fun restore(payload: BackupPayload) {
        // AC8: a row with id 0 cannot survive a Room insert; normalized before anything is cleared.
        val p = payload.withZeroIdsNormalized()

        // FK OFF under bulk-restore: insert with original IDs, no order constraints.
        db.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys = OFF")
        try {
            db.withTransaction {
                backupDao.clearSets(); backupDao.clearPlannedExercises(); backupDao.clearWorkouts()
                backupDao.clearSlots(); backupDao.clearDays(); backupDao.clearPrograms(); backupDao.clearExercises()
                backupDao.clearMuscleTargets()

                backupDao.insertExercises(p.exercises)
                backupDao.insertPrograms(p.programs)
                backupDao.insertDays(p.days)
                backupDao.insertSlots(p.slots)
                backupDao.insertWorkouts(p.workouts)
                backupDao.insertPlannedExercises(p.plannedExercises)
                backupDao.insertSets(p.sets)
                backupDao.insertMuscleTargets(p.muscleTargets)
            }
            userPrefsRepository.importSnapshot(p.preferences)
        } finally {
            db.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys = ON")
        }
    }

    private companion object {
        const val PRE_RESTORE_DIR = "pre-restore"
        const val PRE_RESTORE_PREFIX = "pre-restore-"
        const val PRE_RESTORE_KEEP = 3
    }
}
