package com.example.ironlog.ui.components

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Height of the bottom bars; screens below the bar add it to bottom contentPadding (nav/IronLogScaffold.kt).
val LocalBottomBarPadding = compositionLocalOf<Dp> { 0.dp }
