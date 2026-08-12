package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Drops `rpe_trend`, `deload_suggestions` and `deload_modifiers` (AC2, owner's call).
 *
 * All three were carried since the schema's early days with **no readers at all**. Nothing in
 * the app ever queried them; the only code that touched them was `BackupDao`, which dutifully
 * exported, cleared and reinserted three permanently empty tables on every backup and every
 * restore, and every migration since had to keep them intact for that.
 *
 * `deload_modifiers` reached further than the other two without doing more: it had a field in
 * `WorkoutSessionState` that was propagated through the whole `UiMetaSnapshot` pipeline — and
 * compared on every emission by `distinctUntilChanged()` — while never being populated with
 * anything but `persistentListOf()` and never being read by a composable. That field is gone
 * too.
 *
 * A plain `DROP TABLE` each, with no data to preserve: verified empty in the owner's own
 * backup (`rpeTrends: 0`, `deloadSuggestions: 0`, `deloadModifiers: 0`) and unreachable by any
 * write path in the codebase, so there was nothing that could have filled them.
 *
 * No cascade risk: nothing declares a foreign key pointing at any of the three, and none of
 * them declares one either. Unlike MIGRATION_34_35's parent-table rebuild, a `DROP TABLE` here
 * takes nothing with it.
 *
 * `IF EXISTS` because a database restored from an older backup, or one that skipped a version
 * range, may not carry all three. Dropping what is not there must not be an error.
 */
val MIGRATION_37_38 = object : Migration(37, 38) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `rpe_trend`")
        db.execSQL("DROP TABLE IF EXISTS `deload_suggestions`")
        db.execSQL("DROP TABLE IF EXISTS `deload_modifiers`")
    }
}
