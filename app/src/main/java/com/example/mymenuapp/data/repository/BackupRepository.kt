package com.example.mymenuapp.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.mymenuapp.data.backup.BackupPayload
import com.example.mymenuapp.data.local.AppDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val userPrefsRepository: UserPreferencesRepository
) {
    private val backupDao by lazy { db.backupDao() }
    private val json = Json { prettyPrint = true; encodeDefaults = true; ignoreUnknownKeys = true }

    suspend fun exportBackup(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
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

    suspend fun importBackup(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { it.bufferedReader(Charsets.UTF_8).readText() }
                ?: error("Cannot open input stream")
            val payload = json.decodeFromString(BackupPayload.serializer(), text)
            restore(payload)
        }
    }

    private suspend fun restore(p: BackupPayload) {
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
            resetSequences()
            userPrefsRepository.importSnapshot(p.preferences)
        } finally {
            db.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys = ON")
        }
    }

    // AUTOINCREMENT-kollision-guard: fremtidige id=0 inserts starter efter højeste restaurerede id.
    private fun resetSequences() {
        val tables = listOf(
            "exercises", "program_templates", "workout_day_templates", "exercise_slots",
            "planned_workouts", "planned_exercises", "set_inputs", "deload_suggestions"
        )
        val sqlite = db.openHelper.writableDatabase
        tables.forEach { t ->
            sqlite.execSQL("UPDATE sqlite_sequence SET seq = (SELECT COALESCE(MAX(id),0) FROM $t) WHERE name = '$t'")
        }
    }
}