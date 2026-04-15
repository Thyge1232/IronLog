package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.runtime.Composable

@Composable
fun FutureEmptySessionScreen(
    date: String,
    programName: String? = null,
    onImportFromProgram: () -> Unit,
    onCopyFromHistory: () -> Unit,
    onBuildFromScratch: () -> Unit
) {
    val title = "No session planned"
    val subtitle = if (programName != null) "Rest day for $programName" else date

    EmptyStateLayout(
        title = title,
        subtitle = subtitle,
        primaryButtonText = "Plan Workout",
        onPrimaryClick = onBuildFromScratch,
        secondaryButton1Text = "Copy from History",
        onSecondary1Click = onCopyFromHistory,
        secondaryButton2Text = "Import from Templates",
        onSecondary2Click = onImportFromProgram
    )
}