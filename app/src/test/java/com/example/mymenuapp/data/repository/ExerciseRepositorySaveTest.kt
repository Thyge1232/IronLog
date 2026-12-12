package com.example.mymenuapp.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.models.Exercise
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ExerciseRepositorySaveTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: ExerciseRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = ExerciseRepository(db.exerciseDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun editorSaveKeepsNotesAndDeletedFlag() = runTest {
        val id = db.exerciseDao().insertExercise(
            Exercise(name = "Row", isCustom = true, notes = "Elbows tucked", isDeleted = true)
        )
        // Editoren bygger en Exercise uden noter (notes = null, isDeleted = false).
        repo.insertOrUpdateExercise(Exercise(id = id, name = "Row v2", isCustom = true))

        val saved = repo.getExerciseById(id)!!
        assertEquals("Row v2", saved.name)
        assertEquals("Elbows tucked", saved.notes)
        assertTrue(saved.isDeleted)
    }

    @Test
    fun saveAsNewKeepsNewRowWithoutNotes() = runTest {
        val newId = repo.insertOrUpdateExercise(Exercise(id = 0L, name = "Fresh", isCustom = true))
        assertEquals(null, repo.getExerciseById(newId)!!.notes)
    }

    @Test
    fun editorSaveWithDatabaseRunsInTransaction() = runTest {
        val repoWithDb = ExerciseRepository(db.exerciseDao(), db)
        val id = db.exerciseDao().insertExercise(
            Exercise(name = "Squat", isCustom = true, notes = "Deep", isDeleted = false)
        )
        repoWithDb.insertOrUpdateExercise(Exercise(id = id, name = "Squat v2", isCustom = true))
        val saved = repoWithDb.getExerciseById(id)!!
        assertEquals("Squat v2", saved.name)
        assertEquals("Deep", saved.notes)
    }

    @Test
    fun observeDistinctBrandsExposesDaoBrands() = runTest {
        db.exerciseDao().insertExercise(Exercise(name = "Chest Press", brand = "Panatta"))
        db.exerciseDao().insertExercise(Exercise(name = "Fly", brand = "Cybex"))

        val brands = repo.observeDistinctBrands().first()

        assertEquals(listOf("Cybex", "Panatta"), brands)
    }
}
