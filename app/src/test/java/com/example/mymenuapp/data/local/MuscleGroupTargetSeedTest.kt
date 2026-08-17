package com.example.mymenuapp.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.data.models.getDefaultTarget
import com.example.mymenuapp.di.DatabaseModule
import com.example.mymenuapp.domain.BlockType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * SEED-01. `muscle_group_targets` was never written to at install time, so "this muscle has no
 * saved baseline" was a reachable state until the lifter's first SAVE ALL — and every reader had
 * to answer for it.
 *
 * The database here is the one `DatabaseModule` builds, not a hand-rolled in-memory one. That is
 * the point: `fil:linje` proves the callback exists, and only building through the production
 * provider proves anything reaches it.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class MuscleGroupTargetSeedTest {

    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // onCreate fires once per file. Deleting first makes the run deterministic rather than
        // dependent on whether the harness handed us a fresh data directory.
        context.deleteDatabase(DatabaseModule.DATABASE_NAME)
        db = DatabaseModule.provideAppDatabase(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    /** Reads through the support database, not the DAO: Room's own query path asserts off-main. */
    private fun savedTargets(): Map<String, Int> =
        db.openHelper.writableDatabase
            .query("SELECT muscleGroup, weeklyTarget FROM muscle_group_targets")
            .use { cursor ->
                buildMap { while (cursor.moveToNext()) put(cursor.getString(0), cursor.getInt(1)) }
            }

    private fun sqlite(): SupportSQLiteDatabase = db.openHelper.writableDatabase

    /** Every real multiplier the app can apply, plus the "no active block" case. */
    private val everyMultiplier: List<Float?> = buildList {
        add(null)
        BlockType.entries.forEach { block ->
            (1..block.maxWeeks).forEach { week -> add(block.weekConfig(week).volumeMultiplier) }
            add(block.weekConfig(block.maxWeeks + 1).volumeMultiplier) // the `else` branch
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

    /**
     * The seed must never be the DAO's `saveTargets`, which is `OnConflictStrategy.REPLACE`. QUADS
     * is set to 14 against a default of 8, so a REPLACE would be visible; CALVES is removed so the
     * partially filled table has both halves in it.
     */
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

    /**
     * The whole safety argument for seeding, as an assertion rather than a derivation: with these
     * exact values written down, `baseline ?: getDefaultTarget(muscle)` picks the same number
     * whichever branch it takes, so no reader's figure moves.
     *
     * Asserted against the rows that actually landed in the database, not against `getDefaultTarget`
     * called a second time — otherwise a seed that wrote something else would still pass.
     */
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
