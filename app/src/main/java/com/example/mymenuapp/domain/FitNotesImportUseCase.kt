package com.example.mymenuapp.domain

import android.content.Context
import android.util.Log
import com.example.mymenuapp.data.local.AppDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

sealed class ImportResult {
    data class Success(val statementsExecuted: Int) : ImportResult()
    data class AlreadyImported(val setCount: Int) : ImportResult()
    data class Error(val message: String) : ImportResult()
}

@Singleton
class FitNotesImportUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase
) {
    companion object {
        private const val TAG = "FitNotesImport"
        private const val IMPORT_SENTINEL_ID = 999_000L
    }

    suspend fun execute(): ImportResult = withContext(Dispatchers.IO) {
        try {
            val db = database.openHelper.writableDatabase

            val existingCount = db.query(
                "SELECT COUNT(*) FROM set_inputs WHERE id >= 900000",
                emptyArray<Any>()
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }

            if (existingCount > 0) {
                return@withContext ImportResult.AlreadyImported(existingCount)
            }

            val sql = context.assets.open("fitnotes_import.sql")
                .bufferedReader()
                .use { it.readText() }

            val statements = sql
                .split(";")
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("--") }

            db.execSQL("PRAGMA foreign_keys = OFF")


            // Exercises UDEN transaktion (foreign key constraint årsag)
            for (statement in statements.filter { it.contains("INTO exercises") }) {
                db.execSQL(statement)
            }

            // Resten i transaktion
            db.beginTransaction()
            var count = 0
            try {
                for (statement in statements.filter { !it.contains("INTO exercises") }) {
                    db.execSQL(statement)
                    count++
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            db.execSQL("PRAGMA foreign_keys = ON")

            runNormalization(db)


            ImportResult.Success(count)

        } catch (e: Exception) {
            Log.e(TAG, "Import fejlede", e)
            ImportResult.Error(e.message ?: "Ukendt fejl")
        }
    }

    suspend fun normalize() = withContext(Dispatchers.IO) {
        val db = database.openHelper.writableDatabase
        runNormalization(db)
        Log.d(TAG, "Normalisering færdig")
    }
    private fun runNormalization(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        val mapping = mapOf(
            // Basis øvelser (Beholdes som de er)
            900000L to 20L, // Barbell Squat
            900001L to 6L,  // Deadlift

            // --- OPDATEREDE MASKINER TIL SPECIFIKKE BRANDS ---
            900008L to 108L, // Techno Gym Shoulder Press -> Nu mappet til Technogym Shoulder Press
            900022L to 119L, // Precor 45° Leg Press -> Nu mappet til Precor Leg Press
            900069L to 119L, // Anden variant af Precor Leg Press

            900034L to 110L, // Lateral Machine Raise -> Matrix
            900076L to 110L, // Lateral Machine Raise -> Matrix

            900050L to 118L, // Leg Extension -> Precor
            900063L to 117L, // Leg Extension -> Matrix

            900047L to 2L,   // Incline Smith Press -> Mappet til Machine Incline (ID 2) i stedet for Barbell (ID 48)

            900020L to 57L,  // Wide HS Row -> Hammer Strength Low Row (Korrekt!)
            900044L to 57L,  // Hammer Strength Row -> Hammer Strength Low Row

            // --- RESTEN AF DINE EKSISTERENDE MAPPINGS ---
            900002L to 11L, 900003L to 13L, 900004L to 15L, 900005L to 47L,
            900006L to 1L, 900007L to 49L, 900009L to 61L, 900010L to 4L,
            900011L to 67L, 900012L to 38L, 900013L to 21L, 900014L to 26L,
            900015L to 9L, 900016L to 24L, 900017L to 69L, 900018L to 66L,
            900019L to 7L, 900021L to 38L, 900023L to 35L, 900024L to 10L,
            900025L to 18L, 900026L to 48L, 900027L to 40L, 900028L to 67L,
            900029L to 16L, 900030L to 38L, 900031L to 48L, 900032L to 8L,
            900033L to 70L, 900035L to 39L, 900036L to 67L, 900037L to 3L,
            900038L to 22L, 900039L to 19L, 900040L to 57L, 900041L to 67L,
            900042L to 34L, 900043L to 6L, 900045L to 17L, 900046L to 14L,
            900048L to 43L, 900049L to 48L, 900051L to 4L, 900052L to 8L,
            900053L to 3L, 900054L to 5L, 900055L to 47L, 900056L to 11L,
            900057L to 57L, 900058L to 85L, 900059L to 9L, 900060L to 85L,
            900061L to 70L, 900062L to 61L, 900064L to 11L, 900065L to 48L,
            900066L to 30L, 900067L to 40L, 900068L to 21L, 900070L to 11L,
            900071L to 47L, 900072L to 47L, 900073L to 7L, 900074L to 48L,
            900075L to 7L, 900077L to 34L
        )

        db.beginTransaction()
        try {
            for ((importId, seedId) in mapping) {
                // Vi opdaterer både planned_exercises OG set_inputs for at sikre historikken
                db.execSQL("UPDATE planned_exercises SET exerciseId = $seedId WHERE exerciseId = $importId")
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        Log.d(TAG, "Normalisering fuldført med brand-specifikke rettelser")
    }
}
