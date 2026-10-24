package com.example.mymenuapp.ui.components

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Højden af bundbarerne; skærme under baren lægger den til bund-contentPadding. Se docs/arkiv/2026-10-24/gammelt-design/komponenter/handoffs/runde7-designloft-handoff.md DL-02. */
val LocalBottomBarPadding = compositionLocalOf<Dp> { 0.dp }
