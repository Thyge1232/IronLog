package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Runs the orphan repair again, for databases that reached v35 before it existed.
 *
 * MIGRATION_34_35 calls [recreateMissingParentWorkouts] before its rebuild, which covers
 * every database still at v34 or below. It does not cover the ones already at v35: Room
 * runs a migration once, so a database that took the earlier, unrepaired 34 to 35 step
 * would keep its orphans forever. The real database this was written for is exactly that
 * case — it migrated to v35 from a build made an hour before the repair was written.
 *
 * Carries no schema change. That is unusual for a Room version bump and deliberate: the
 * version number is the only mechanism Room offers for "run this once on existing
 * installs", and a data repair needs that just as much as a column change does.
 *
 * Safe to run against an already-repaired database, since the repair matches on orphans
 * and a repaired database has none.
 */
val MIGRATION_35_36 = object : Migration(35, 36) {
    override fun migrate(db: SupportSQLiteDatabase) {
        recreateMissingParentWorkouts(db)
    }
}
