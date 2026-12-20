package com.example.ironlog.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ironlog.data.models.MuscleGroup
import com.example.ironlog.data.models.computeEffectiveTarget
import com.example.ironlog.data.models.getDefaultTarget
import com.example.ironlog.di.DatabaseModule
import com.example.ironlog.domain.BlockType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// Built through the production DatabaseModule provider, proving the seed reaches the real install path rather than an in-memory stand-in.
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class MuscleGroupTargetSeedTest {

    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // onCreate fires once per file; deleting first makes the run independent of whether the harness gave a fresh data directory.
        context.deleteDatabase(DatabaseModule.DATABASE_NAME)
        db = DatabaseModule.provideAppDatabase(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    // Reads through the support database, not the DAO: Room's own query path asserts off-main.
    private fun savedTargets(): Map<String, Int> =
        db.openHelper.writableDatabase
            .query("SELECT muscleGroup, weeklyTarget FROM muscle_group_targets")
            .use { cursor ->
                buildMap { while (cursor.moveToNext()) put(cursor.getString(0), cursor.getInt(1)) }
            }

    private fun sqlite(): SupportSQLiteDatabase = db.openHelper.writableDatabase

    // Every real multiplier the app can apply, plus the "no active block" case.
    private val everyMultiplier: List<Float?> = buildList {
        add(null)
        BlockType.entries.forEach { block ->
            (1..block.maxWeeks).forEach { week -> add(block.weekConfig(week).volumeMultiplier) }
        }
    }

    @Test
    fun `the database the module builds arrives with one row per muscle group`() {
        val rows = savedTargets()

        assertEquals(MuscleGroup.entries.map { it.name }.toSet(), rows.keys)
        MuscleGroup.entries.forEach { muscle ->
            assertEquals("$muscle", getDefaultTarget(muscle), rows.getValue(muscle.name))
        }
    }

    // The seed must never use the DAO's saveTargets (REPLACE); QUADS is 14 against a default of 8 and CALVES is removed, so a REPLACE would show.
    @Test
    fun `a saved target survives the seed and a missing one is filled in`() {
        sqlite().execSQL("UPDATE muscle_group_targets SET weeklyTarget = 14 WHERE muscleGroup = 'QUADS'")
        sqlite().execSQL("DELETE FROM muscle_group_targets WHERE muscleGroup = 'CALVES'")

        seedMuscleGroupTargets(sqlite(), nowMillis = 1L)

        val rows = savedTargets()
        assertEquals(14, rows.getValue("QUADS"))
        assertEquals(getDefaultTarget(MuscleGroup.CALVES), rows.getValue("CALVES"))
        assertEquals(MuscleGroup.entries.size, rows.size)
    }

    // Seeding must leave every reader's figure unchanged for these exact values, asserted against the rows actually written.
    @Test
    fun `a seeded baseline asks for the same number as a missing one, in every block week`() {
        val rows = savedTargets()

        MuscleGroup.entries.forEach { muscle ->
            val seeded = rows.getValue(muscle.name)
            everyMultiplier.forEach { multiplier ->
                assertEquals(
                    "$muscle at x$multiplier",
                    computeEffectiveTarget(muscle, baseline = null, volumeMultiplier = multiplier),
                    computeEffectiveTarget(muscle, baseline = seeded, volumeMultiplier = multiplier)
                )
            }
        }
    }
}
