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

@Singleton
class BackupRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val userPrefsRepository: UserPreferencesRepository,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
) {
    private val backupDao by lazy { db.backupDao() }
    private val json = Json { prettyPrint = true; encodeDefaults = true; ignoreUnknownKeys = true }

    suspend fun exportBackup(uri: Uri): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val payload = BackupPayload(
                exportedAtMillis = System.currentTimeMillis(),
                exercises = backupDao.getAllExercises(),
                programs = backupDao.getAllPrograms(),
                days = backupDao.getAllDays(),
                slots = backupDao.getAllSlots(),
                workouts = backupDao.getAllWorkouts(),
                plannedExercises = backupDao.getAllPlannedExercises(),
                sets = backupDao.getAllSets(),
                muscleTargets = backupDao.getAllMuscleTargets(),
                rpeTrends = backupDao.getAllRpeTrends(),
                deloadSuggestions = backupDao.getAllDeloadSuggestions(),
                deloadModifiers = backupDao.getAllDeloadModifiers(),
                preferences = userPrefsRepository.exportSnapshot()
            )
            val text = json.encodeToString(BackupPayload.serializer(), payload)
            context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                ?: error("Cannot open output stream")
        }
    }

    suspend fun importBackup(uri: Uri): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { it.bufferedReader(Charsets.UTF_8).readText() }
                ?: error("Cannot open input stream")
            val payload = json.decodeFromString(BackupPayload.serializer(), text)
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
                backupDao.clearMuscleTargets(); backupDao.clearRpeTrends()
                backupDao.clearDeloadSuggestions(); backupDao.clearDeloadModifiers()

                backupDao.insertExercises(p.exercises)
                backupDao.insertPrograms(p.programs)
                backupDao.insertDays(p.days)
                backupDao.insertSlots(p.slots)
                backupDao.insertWorkouts(p.workouts)
                backupDao.insertPlannedExercises(p.plannedExercises)
                backupDao.insertSets(p.sets)
                backupDao.insertMuscleTargets(p.muscleTargets)
                backupDao.insertRpeTrends(p.rpeTrends)
                backupDao.insertDeloadSuggestions(p.deloadSuggestions)
                backupDao.insertDeloadModifiers(p.deloadModifiers)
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