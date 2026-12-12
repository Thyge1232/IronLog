package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Star
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

internal const val RECENT_EXERCISE_DAYS = 30L

/** True when [lastPerformedAt] falls within the recent training window relative to [today]. */
internal fun isRecentExercise(lastPerformedAt: Long?, today: LocalDate): Boolean {
    if (lastPerformedAt == null) return false
    val performedOn = Instant.ofEpochMilli(lastPerformedAt).atZone(ZoneId.systemDefault()).toLocalDate()
    return ChronoUnit.DAYS.between(performedOn, today) <= RECENT_EXERCISE_DAYS
}

/** Shared compact filter bar: muscle & equipment dropdowns, optional Favorites, and Recent. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExerciseFilterBar(
    selectedMuscle: MuscleGroup?,
    onSelectMuscle: (MuscleGroup?) -> Unit,
    selectedEquipment: EquipmentType?,
    onSelectEquipment: (EquipmentType?) -> Unit,
    modifier: Modifier = Modifier,
    availableMuscles: List<MuscleGroup> = MuscleGroup.entries,
    availableEquipment: List<EquipmentType> = EquipmentType.entries,
    favoritesOnly: Boolean = false,
    onToggleFavoritesOnly: (() -> Unit)? = null,
    recentOnly: Boolean = false,
    onToggleRecentOnly: (() -> Unit)? = null,
    fadeColor: Color = MaterialTheme.colorScheme.background,
    contentPadding: PaddingValues = PaddingValues(horizontal = 4.dp)
) {
    val isLargeFont = LocalDensity.current.fontScale >= 1.3f
    if (isLargeFont) {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterDropdownChip(
                selected = selectedMuscle,
                options = availableMuscles,
                chipAllLabel = "Muscle",
                menuAllLabel = "All muscles",
                optionLabel = { it.displayName() },
                onSelect = onSelectMuscle
            )
            FilterDropdownChip(
                selected = selectedEquipment,
                options = availableEquipment,
                chipAllLabel = "Equipment",
                menuAllLabel = "All equipment",
                optionLabel = { it.displayName() },
                onSelect = onSelectEquipment
            )
            if (onToggleFavoritesOnly != null) {
                FavoritesFilterChip(
                    favoritesOnly = favoritesOnly,
                    onClick = onToggleFavoritesOnly
                )
            }
            if (onToggleRecentOnly != null) {
                RecentFilterChip(
                    recentOnly = recentOnly,
                    onClick = onToggleRecentOnly
                )
            }
        }
    } else {
        val listState = rememberLazyListState()
        LazyRow(
            state = listState,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = contentPadding,
            modifier = modifier
                .fillMaxWidth()
                .scrollAwareFadeEdges(
                    color = fadeColor,
                    canScrollLeft = { listState.canScrollBackward },
                    canScrollRight = { listState.canScrollForward },
                    fadeWidth = 24.dp
                )
        ) {
            filterItems(
                selectedMuscle = selectedMuscle,
                availableMuscles = availableMuscles,
                onSelectMuscle = onSelectMuscle,
                selectedEquipment = selectedEquipment,
                availableEquipment = availableEquipment,
                onSelectEquipment = onSelectEquipment,
                favoritesOnly = favoritesOnly,
                onToggleFavoritesOnly = onToggleFavoritesOnly,
                recentOnly = recentOnly,
                onToggleRecentOnly = onToggleRecentOnly
            )
        }
    }
}

private fun LazyListScope.filterItems(
    selectedMuscle: MuscleGroup?,
    availableMuscles: List<MuscleGroup>,
    onSelectMuscle: (MuscleGroup?) -> Unit,
    selectedEquipment: EquipmentType?,
    availableEquipment: List<EquipmentType>,
    onSelectEquipment: (EquipmentType?) -> Unit,
    favoritesOnly: Boolean,
    onToggleFavoritesOnly: (() -> Unit)?,
    recentOnly: Boolean,
    onToggleRecentOnly: (() -> Unit)?
) {
    item(key = "muscle_filter") {
        FilterDropdownChip(
            selected = selectedMuscle,
            options = availableMuscles,
            chipAllLabel = "Muscle",
            menuAllLabel = "All muscles",
            optionLabel = { it.displayName() },
            onSelect = onSelectMuscle
        )
    }
    item(key = "equipment_filter") {
        FilterDropdownChip(
            selected = selectedEquipment,
            options = availableEquipment,
            chipAllLabel = "Equipment",
            menuAllLabel = "All equipment",
            optionLabel = { it.displayName() },
            onSelect = onSelectEquipment
        )
    }
    if (onToggleFavoritesOnly != null) {
        item(key = "favorites_filter") {
            FavoritesFilterChip(
                favoritesOnly = favoritesOnly,
                onClick = onToggleFavoritesOnly
            )
        }
    }
    if (onToggleRecentOnly != null) {
        item(key = "recent_filter") {
            RecentFilterChip(
                recentOnly = recentOnly,
                onClick = onToggleRecentOnly
            )
        }
    }
}

@Composable
private fun <T> FilterDropdownChip(
    selected: T?,
    options: List<T>,
    chipAllLabel: String,
    menuAllLabel: String,
    optionLabel: (T) -> String,
    onSelect: (T?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val label = selected?.let(optionLabel) ?: chipAllLabel
    Box {
        IronLogFilterChip(
            modifier = Modifier.semantics { role = Role.DropdownList },
            selected = selected != null,
            onClick = { expanded = true },
            trailingIcon = {
                Icon(
                    imageVector = Lucide.ChevronDown,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            label = { Text(text = label, maxLines = 1, softWrap = false) }
        )
        IronLogOverflowMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            FilterOptionMenuItem(
                label = menuAllLabel,
                selected = selected == null,
                onClick = {
                    expanded = false
                    onSelect(null)
                }
            )
            options.forEach { option ->
                FilterOptionMenuItem(
                    label = optionLabel(option),
                    selected = selected == option,
                    onClick = {
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun FilterOptionMenuItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = { Text(label) },
        trailingIcon = if (selected) {
            {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else null,
        onClick = onClick
    )
}

@Composable
private fun FavoritesFilterChip(
    favoritesOnly: Boolean,
    onClick: () -> Unit
) {
    IronLogFilterChip(
        selected = favoritesOnly,
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = Lucide.Star,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        },
        label = { Text("Favorites", maxLines = 1, softWrap = false) }
    )
}

@Composable
private fun RecentFilterChip(
    recentOnly: Boolean,
    onClick: () -> Unit
) {
    IronLogFilterChip(
        selected = recentOnly,
        onClick = onClick,
        showSelectedCheck = false,
        label = { Text("Recent", maxLines = 1, softWrap = false) }
    )
}
