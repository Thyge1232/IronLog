package com.example.mymenuapp.ui.components

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Højden af bundbarerne; skærme under baren lægger den til bund-contentPadding. Leveres i `nav/IronLogScaffold.kt:345`. */
val LocalBottomBarPadding = compositionLocalOf<Dp> { 0.dp }
