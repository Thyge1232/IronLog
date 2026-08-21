package com.example.mymenuapp.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.mymenuapp.data.backup.BackupPayload
import com.example.mymenuapp.data.backup.withZeroIdsNormalized
import com.example.mymenuapp.data.local.AppDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/**
 * BK-02: the export produced a file that could not be read back. Kept apart from every other
 * export failure because it is the one the user must not read as "saved".
 */
class BackupVerificationException(message: String) : Exception(message)

/**
 * BK-Q3: the file was written by a build whose schema this one does not know.
 *
 * Rejected in one direction only. Room migrates upward, so a file from an OLDER schema is a case
 * the app already handles; a file from a NEWER one can carry columns this build has no migration
 * for, and `restore` clears every table before it inserts. A half-understood import on a real
 * training history is not recoverable.
 */
class BackupTooNewException(val fileDbVersion: Int, val appDbVersion: Int) :
    Exception("backup schema $fileDbVersion is newer than this build's $appDbVersion")

@Singleton
class BackupRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val userPrefsRepository: UserPreferencesRepository,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
) {
    private val backupDao by lazy { db.backupDao() }
    private val json = Json { prettyPrint = true; encodeDefaults = true; ignoreUnknownKeys = true }

    /**
     * The schema version of the open database. One definition, read by both directions: the
     * export stamps it into the file, the import compares the file's against it.
     */
    private val currentDbVersion: Int get() = db.openHelper.readableDatabase.version

    suspend fun exportBackup(uri: Uri): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val payload = BackupPayload(
                exportedAtMillis = System.currentTimeMillis(),
                // BK-04: read from the open database rather than from a literal, which had said
                // 32 since v32. BK-Q3 gave the field its reader in importBackup.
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
            val text = json.encodeToString(BackupPayload.serializer(), payload)
            // BK-01: "wt" truncates, the implicit "w" does not — it overwrites in place and leaves
            // the tail of a longer previous export past the new end. That is what made the
            // 2026-08-13 file unrestorable. Not every DocumentsProvider honours the mode, so the
            // mode string is not the proof; verifyWritten is.
            context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                ?: error("Cannot open output stream")
            verifyWritten(uri, text)
        }
    }

    /**
     * BK-02: a backup counts as taken only once it has been read back and decoded. `write`
     * returning without throwing proves nothing — the file that could not be restored was written
     * exactly that way, and the app reported it as complete for four days.
     */
    private fun verifyWritten(uri: Uri, written: String) {
        val readBack = context.contentResolver.openInputStream(uri)
            ?.use { it.bufferedReader(Charsets.UTF_8).readText() }
            ?: throw BackupVerificationException("the file could not be reopened after writing")
        // Independent of the decode below, and the only check that names truncation directly: a
        // provider that ignored "wt" leaves a file longer than what was written.
        if (readBack.length != written.length) {
            throw BackupVerificationException(
                "the file holds ${readBack.length} characters, ${written.length} were written"
            )
        }
        // Same Json instance and same call as importBackup, so this fails wherever a restore would.
        runCatching { json.decodeFromString(BackupPayload.serializer(), readBack) }
            .onFailure { throw BackupVerificationException("the file could not be decoded: ${it.message}") }
    }

    suspend fun importBackup(uri: Uri): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { it.bufferedReader(Charsets.UTF_8).readText() }
                ?: error("Cannot open input stream")
            val payload = json.decodeFromString(BackupPayload.serializer(), text)
            // BK-Q3, owner's decision 2026-08-21: reject newer, allow older and equal. Before
            // restore(), so a rejected file leaves the database untouched — restore() clears
            // every table first, and there is no undo.
            if (payload.dbVersion > currentDbVersion) {
                throw BackupTooNewException(payload.dbVersion, currentDbVersion)
            }
            restore(payload)
        }
    }

    private suspend fun restore(payload: BackupPayload) {
        // AC8: a row stored with id 0 cannot survive a Room insert — see withZeroIdsNormalized
        // for the mechanism and for the two different wrong outcomes it produced from one file.
        // Runs before anything is cleared, so a failure here leaves the database untouched.
        val p = payload.withZeroIdsNormalized()

        // FK OFF under bulk-restore: indsæt med originale ID'er uden rækkefølge-tvang.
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
            // There was a resetSequences() call here, whose body was empty under a comment
            // claiming it guarded AUTOINCREMENT collisions. It did not, and it did not need
            // to: inserting an explicit rowid above the current sequence makes SQLite raise
            // sqlite_sequence itself, so after a restore every table's counter already sits
            // at its highest restored id. Verified against real SQLite, not assumed.
            //
            // Deleted rather than implemented, because an empty function under a confident
            // comment is worse than no function: it reads as a solved problem. The one thing
            // it was supposed to prevent — a later insert colliding with restored data — is
            // the AC8 bug, and that is now handled at the payload instead.
            userPrefsRepository.importSnapshot(p.preferences)
        } finally {
            db.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys = ON")
        }
    }
}