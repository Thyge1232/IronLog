package com.example.mymenuapp.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// INC-DB (owner decision, option b): existing dumbbell exercises still on the 2.5 kg
// default are moved to the 2 kg dumbbell standard. The `= 2.5` guard spares rows with
// a deliberate custom increment. Kettlebells intentionally untouched. `equipment` is
// stored as the enum NAME string (see Converters.fromEquipmentType); 2.5 and 2.0 are
// exactly representable in IEEE-754, so the equality guard is safe.
val MIGRATION_31_32 = object : Migration(31, 32) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "UPDATE exercises SET preferredIncrementKg = 2.0 " +
                    "WHERE equipment = 'DUMBBELL' AND preferredIncrementKg = 2.5"
        )
    }
}