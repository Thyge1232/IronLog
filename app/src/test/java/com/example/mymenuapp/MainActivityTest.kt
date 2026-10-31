package com.example.mymenuapp

import com.example.mymenuapp.data.local.AppDatabase
import org.junit.Assert.assertTrue
import org.junit.Test

class MainActivityTest {

    // K3:PERF-05
    @Test
    fun `MainActivity does not hold the database`() {
        assertTrue(
            "an injected AppDatabase here is unused and forces a second graph at startup",
            MainActivity::class.java.declaredFields.none { field ->
                AppDatabase::class.java.isAssignableFrom(field.type)
            }
        )
    }
}
