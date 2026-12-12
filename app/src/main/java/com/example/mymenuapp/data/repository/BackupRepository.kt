package com.example.mymenuapp.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.mymenuapp.data.backup.BackupPayload
import com.example.mymenuapp.data.backup.SafAutoBackupHelper
import com.example.mymenuapp.data.backup.SafAutoBackupResult
import com.example.mymenuapp.data.backup.withZeroIdsNormalized
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.TimerManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

// BK-02: kept apart because it is the export failure the user must not read as "saved".
class BackupVerificationException(message: String) : Exception(message)

/** Largest file the importer will read; anything bigger is not an IronLog backup. */
internal const val MAX_BACKUP_BYTES = 25 * 1024 * 1024

/** `runCatching` also catches coroutine cancellation; an import must not swallow it. */
private inline fun <T> runCatchingCancellable(block: () -> T): Result<T> =
    runCatching(block).onFailure { if (it is CancellationException) throw it }

// BK-Q3: a newer schema is refused because restore() clears every table and has no undo.
class BackupTooNewException(val fileDbVersion: Int, val appDbVersion: Int) :
    Exception("backup schema $fileDbVersion is newer than this build's $appDbVersion")

/** A safety copy kept from before a restore; [fileName] is what [BackupRepository.importPreRestoreCopy] accepts. */
data class PreRestoreCopy(val fileName: String, val exportedAtMillis: Long)

data class BackupCounts(
    val workouts: Int,
    val programs: Int,
    val latestWorkoutDate: LocalDate? = null
)

data class RestorePreviewCounts(
    val backup: BackupCounts,
    val onPhone: BackupCounts,
    val backupExportedAtMillis: Long? = null
)

@Singleton
class BackupRepository internal constructor(
    private val context: Context,
    private val db: AppDatabase,
    private val userPrefsRepository: UserPreferencesRepository,
    private val timeSource: TimeSource,
    private val ioDispatcher: CoroutineDispatcher,
    private val json: Json = Json { prettyPrint = true; encodeDefaults = true; ignoreUnknownKeys = true },
) {
    private var timerManager: TimerManager? = null

    @Inject
    constructor(
        @ApplicationContext context: Context,
        db: AppDatabase,
        userPrefsRepository: UserPreferencesRepository,
        timeSource: TimeSource,
        @Named("io_dispatcher") ioDispatcher: CoroutineDispatcher,
        @Named("ironlog_json") json: Json = Json { prettyPrint = true; encodeDefaults = true; ignoreUnknownKeys = true },
        timerManager: TimerManager,
    ) : this(context, db, userPrefsRepository, timeSource, ioDispatcher, json) {
        this.timerManager = timerManager
    }
    private val backupDao by lazy { db.backupDao() }
    private val ioMutex = Mutex()
    private val _onDatabaseRestored = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val onDatabaseRestored: SharedFlow<Unit> = _onDatabaseRestored.asSharedFlow()

    private val currentDbVersion: Int get() = db.openHelper.readableDatabase.version

    /** Passively checkpoints WAL off Main so D2D transfers and exports see committed pages. */
    suspend fun checkpointWal() = withContext(ioDispatcher) {
        checkpointWalInternal()
    }

    private fun checkpointWalInternal() {
        runCatchingCancellable {
            db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(PASSIVE)").use { cursor ->
                cursor.moveToFirst()
            }
        }
    }

    suspend fun exportBackup(uri: Uri): Result<Unit> = withContext(ioDispatcher) {
        ioMutex.withLock {
            runCatchingCancellable {
                checkpointWalInternal()
                val text = json.encodeToString(BackupPayload.serializer(), buildPayload())
                // BK-01: "wt" truncates; "w" leaves the tail of a longer previous export.
                context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                    ?: error("Cannot open output stream")
                verifyWritten(uri, text)
            }
        }
    }

    suspend fun exportBackupToFolder(
        folderUri: Uri,
        safAutoBackupHelper: SafAutoBackupHelper
    ): Result<SafAutoBackupResult> =
        safAutoBackupHelper.writeBackupToFolder(folderUri) { docUri ->
            exportBackup(docUri)
        }

    // One transaction so the file holds a single point in time, not eight table reads.
    private suspend fun buildPayload(): BackupPayload = db.withTransaction {
        BackupPayload(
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
    }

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

    suspend fun previewRestoreCounts(uri: Uri): RestorePreviewCounts? = withContext(ioDispatcher) {
        runCatchingCancellable {
            val text = context.contentResolver.openInputStream(uri)?.use { readBounded(it) }
                ?: return@runCatchingCancellable null
            val payload = json.decodeFromString(BackupPayload.serializer(), text)
            if (payload.hasNoContent()) return@runCatchingCancellable null
            val onPhone = db.withTransaction {
                val workouts = backupDao.getAllWorkouts()
                BackupCounts(
                    workouts = workouts.size,
                    programs = backupDao.getAllPrograms().size,
                    latestWorkoutDate = workouts.maxOfOrNull { it.scheduledDate }
                )
            }
            RestorePreviewCounts(
                backup = BackupCounts(
                    workouts = payload.workouts.size,
                    programs = payload.programs.size,
                    latestWorkoutDate = payload.workouts.maxOfOrNull { it.scheduledDate }
                ),
                onPhone = onPhone,
                backupExportedAtMillis = payload.exportedAtMillis.takeIf { it > 0L }
            )
        }.getOrNull()
    }

    suspend fun importBackup(uri: Uri): Result<Unit> = withContext(ioDispatcher) {
        ioMutex.withLock {
            runCatchingCancellable {
                val text = context.contentResolver.openInputStream(uri)?.use { readBounded(it) }
                    ?: error("Cannot open input stream")
                importDecoded(json.decodeFromString(BackupPayload.serializer(), text))
            }
        }
    }

    private fun readBounded(input: InputStream): String {
        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > MAX_BACKUP_BYTES) throw BackupVerificationException(TOO_LARGE_MESSAGE)
            bytes.write(buffer, 0, read)
        }
        return bytes.toString(Charsets.UTF_8.name())
    }

    suspend fun listPreRestoreCopies(): List<PreRestoreCopy> = withContext(ioDispatcher) {
        preRestoreDir().listFiles { f -> f.isFile && isPreRestoreName(f.name) }
            .orEmpty()
            .map { PreRestoreCopy(it.name, it.name.exportedAtMillis()) }
            .sortedByDescending { it.exportedAtMillis }
    }

    suspend fun importPreRestoreCopy(fileName: String): Result<Unit> = withContext(ioDispatcher) {
        ioMutex.withLock {
            runCatchingCancellable {
                val file = preRestoreFile(fileName)
                if (!file.isFile) throw BackupVerificationException("the pre-restore copy $fileName is missing")
                file.inputStream().use { input ->
                    importDecoded(json.decodeFromString(BackupPayload.serializer(), readBounded(input)))
                }
            }
        }
    }

    // Both import paths share this: validate, keep a safety copy, then restore.
    private suspend fun importDecoded(payload: BackupPayload) {
        if (payload.dbVersion > currentDbVersion) {
            throw BackupTooNewException(payload.dbVersion, currentDbVersion)
        }
        // An empty object decodes to an all-default payload, so this is also the foreign-file guard.
        if (payload.hasNoContent()) throw BackupVerificationException(NO_DATA_MESSAGE)
        payload.preferences.startDate?.let {
            if (runCatching { LocalDate.parse(it) }.isFailure) {
                throw BackupVerificationException(BAD_START_DATE_MESSAGE)
            }
        }
        val normalized = payload.withZeroIdsNormalized()
        normalized.requireValidIdsAndReferences()
        writePreRestoreCopy()
        restore(normalized)
    }

    // Fails before the safety copy is written, so a damaged file leaves the database untouched.
    private fun BackupPayload.requireValidIdsAndReferences() {
        val hasNegativeId = exercises.any { it.id < 0 } || programs.any { it.id < 0 } ||
            days.any { it.id < 0 } || slots.any { it.id < 0 } || workouts.any { it.id < 0 } ||
            plannedExercises.any { it.id < 0 } || sets.any { it.id < 0 }
        if (hasNegativeId) throw BackupVerificationException(NEGATIVE_ID_MESSAGE)

        // REPLACE would silently keep one of two rows with the same key, which is data loss.
        val hasDuplicateKey = listOf(
            exercises.map { it.id }, programs.map { it.id }, days.map { it.id },
            slots.map { it.id }, workouts.map { it.id }, plannedExercises.map { it.id },
            sets.map { it.id }, muscleTargets.map { it.muscleGroup }
        ).any { keys -> keys.size != keys.toSet().size }
        if (hasDuplicateKey) throw BackupVerificationException(DUPLICATE_KEY_MESSAGE)

        val programIds = programs.map { it.id }.toSet()
        val dayIds = days.map { it.id }.toSet()
        val workoutIds = workouts.map { it.id }.toSet()
        val plannedExerciseIds = plannedExercises.map { it.id }.toSet()

        // The four declared foreign keys; undeclared exercise refs are historical and tolerated.
        val hasDanglingReference =
            days.any { it.programId !in programIds } ||
                slots.any { it.workoutDayId !in dayIds } ||
                plannedExercises.any { it.workoutId !in workoutIds } ||
                sets.any { it.plannedExerciseId !in plannedExerciseIds }
        if (hasDanglingReference) throw BackupVerificationException(DANGLING_REFERENCE_MESSAGE)
    }

    private fun BackupPayload.hasNoContent(): Boolean =
        exercises.isEmpty() && programs.isEmpty() && days.isEmpty() && slots.isEmpty() &&
            workouts.isEmpty() && plannedExercises.isEmpty() && sets.isEmpty() && muscleTargets.isEmpty()

    // SYS-07: written after validation and before restore(); a failed write aborts the import.
    // The copy lands under its final name only after the whole file is on disk.
    private suspend fun writePreRestoreCopy() {
        val payload = buildPayload()
        val text = json.encodeToString(BackupPayload.serializer(), payload)
        val dir = preRestoreDir()
        if (!dir.isDirectory && !dir.mkdirs()) error("Cannot create ${dir.path}")
        val target = File(dir, "$PRE_RESTORE_PREFIX${payload.exportedAtMillis}.json")
        val temp = File(dir, "${target.name}.tmp")
        try {
            temp.writeText(text, Charsets.UTF_8)
            val moved = temp.renameTo(target) || (target.delete() && temp.renameTo(target)) || runCatching {
                temp.copyTo(target, overwrite = true)
                true
            }.getOrDefault(false)
            if (!moved) {
                error("Cannot move the pre-restore copy into place")
            }
        } finally {
            if (temp.exists()) runCatching { temp.delete() }
        }
        prunePreRestoreCopies(dir)
    }

    private fun prunePreRestoreCopies(dir: File) {
        dir.listFiles { f -> f.isFile && isPreRestoreName(f.name) }
            ?.sortedByDescending { it.name.exportedAtMillis() }
            ?.drop(PRE_RESTORE_KEEP)
            ?.forEach { runCatching { it.delete() } }
    }

    private fun preRestoreDir(): File = File(context.filesDir, PRE_RESTORE_DIR)

    private fun isPreRestoreName(name: String): Boolean = PRE_RESTORE_NAME.matches(name)

    private fun preRestoreFile(fileName: String): File {
        require(isPreRestoreName(fileName)) { "not a pre-restore file name: $fileName" }
        return File(preRestoreDir(), fileName)
    }

    private fun String.exportedAtMillis(): Long =
        removePrefix(PRE_RESTORE_PREFIX).removeSuffix(".json").toLongOrNull() ?: 0L

    private suspend fun restore(payload: BackupPayload) = withContext(NonCancellable) {
        timerManager?.stopTimer()
        val p = payload

        db.withTransaction {
            // Checks are postponed to the explicit foreign_key_check below, before commit.
            db.openHelper.writableDatabase.execSQL("PRAGMA defer_foreign_keys = ON")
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

            db.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { violations ->
                if (violations.moveToFirst()) throw BackupVerificationException(FOREIGN_KEY_MESSAGE)
            }
            // The only write outside the database; last inside the transaction so a failed
            // settings write rolls the tables back instead of leaving a half restore (R1-DATA-03).
            userPrefsRepository.importSnapshot(p.preferences)
        }
        checkpointWalInternal()
        _onDatabaseRestored.tryEmit(Unit)
    }

    private companion object {
        const val PRE_RESTORE_DIR = "pre-restore"
        const val PRE_RESTORE_PREFIX = "pre-restore-"
        const val PRE_RESTORE_KEEP = 3
        // BK-Q1 shape: what happened, what it means, what to do. The ViewModel shows the message verbatim.
        const val NO_DATA_MESSAGE =
            "This file holds no IronLog data — restoring it would erase everything on this phone. " +
                "Choose a file made in IronLog."
        const val TOO_LARGE_MESSAGE =
            "This file is larger than 25 MB, so it is not an IronLog backup. Nothing on this phone was changed."
        const val BAD_START_DATE_MESSAGE =
            "This backup carries a program start date that cannot be read. Nothing on this phone was changed."
        const val NEGATIVE_ID_MESSAGE =
            "This backup carries a negative row id, which IronLog never writes. Nothing on this phone was changed."
        const val DANGLING_REFERENCE_MESSAGE =
            "This backup refers to rows it does not contain, so it was not restored. " +
                "Nothing on this phone was changed."
        const val DUPLICATE_KEY_MESSAGE =
            "This backup holds the same row twice, so restoring it would silently drop one copy. " +
                "Nothing on this phone was changed."
        const val FOREIGN_KEY_MESSAGE =
            "This backup breaks its own references, so it was not restored. Nothing on this phone was changed."
        val PRE_RESTORE_NAME = Regex("""$PRE_RESTORE_PREFIX[^/\\]+\.json""")
    }
}
