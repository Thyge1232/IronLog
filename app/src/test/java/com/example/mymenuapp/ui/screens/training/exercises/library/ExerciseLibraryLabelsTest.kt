package com.example.mymenuapp.ui.screens.training.exercises.library

import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rene etiketter uden Compose, så teksten kan låses uden en golden. */
class ExerciseLibraryLabelsTest {

    // R9:UX-022 — browsing åbner historikken, ikke editoren.
    @Test
    fun `browsing brand picker says a tap opens the history`() {
        assertEquals(
            "tap a brand to see its history",
            brandPickerModeHint(isSingleSelect = false, isSelecting = false)
        )
    }

    @Test
    fun `picking brand picker asks for a choice`() {
        assertEquals(
            "tap a brand to choose it",
            brandPickerModeHint(isSingleSelect = true, isSelecting = false)
        )
        assertEquals(
            "tap one or more brands",
            brandPickerModeHint(isSingleSelect = false, isSelecting = true)
        )
    }

    // R9:UI-010 — udstyr før brandtal, som enkeltøvelsens "Barbell · Eleiko".
    @Test
    fun `a brand group subtitle names equipment before the brand count`() {
        assertEquals(
            "Machine · 2\u00A0brands",
            variantGroupSubtitle(EquipmentType.MACHINE, brandCount = 2, selectedCount = 0)
        )
        assertEquals(
            "Machine · 2\u00A0brands · 1\u00A0selected",
            variantGroupSubtitle(EquipmentType.MACHINE, brandCount = 2, selectedCount = 1)
        )
        assertEquals(
            "2\u00A0brands",
            variantGroupSubtitle(equipment = null, brandCount = 2, selectedCount = 0)
        )
    }

    // R9:UI-010 — "/N" hører kun til et filtreret resultat.
    @Test
    fun `the group header splits the count only when a filter is active`() {
        // Tallet står i RowCountBadge; statuslinjen bærer kun enheden og "/N".
        assertEquals("exercises", muscleGroupCountStatus(rows = 3, totalRows = null, brandCount = 0))
        assertEquals("/ 5\u00A0exercises", muscleGroupCountStatus(rows = 2, totalRows = 5, brandCount = 0))
        assertEquals("exercise", muscleGroupCountStatus(rows = 1, totalRows = null, brandCount = 0))
        assertEquals(
            "exercise · 1\u00A0brand",
            muscleGroupCountStatus(rows = 1, totalRows = null, brandCount = 1)
        )
    }

    @Test
    fun `a search or a filter makes the header split its count`() {
        assertFalse(ExerciseLibraryUiState(isLoading = false).hasActiveFilter())
        assertTrue(ExerciseLibraryUiState(isLoading = false, searchQuery = "row").hasActiveFilter())
        assertTrue(
            ExerciseLibraryUiState(isLoading = false, filterMuscle = MuscleGroup.CHEST).hasActiveFilter()
        )
        assertTrue(
            ExerciseLibraryUiState(
                isLoading = false,
                filterEquipmentType = EquipmentType.MACHINE
            ).hasActiveFilter()
        )
        assertTrue(
            ExerciseLibraryUiState(isLoading = false, filterFavoritesOnly = true).hasActiveFilter()
        )
        assertTrue(
            ExerciseLibraryUiState(isLoading = false, filterRecentOnly = true).hasActiveFilter()
        )
    }
}
