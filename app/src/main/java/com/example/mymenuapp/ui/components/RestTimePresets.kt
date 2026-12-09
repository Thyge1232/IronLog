package com.example.mymenuapp.ui.components

import java.util.Locale

/** De syv hviletider, som øvelseskortets menu, timerbaren og Settings tilbyder. */
internal val RestTimePresets: List<Int> = listOf(60, 90, 120, 150, 180, 240, 300)

/** "2:00": ét tidsformat for hviletid i menu og timerbar. */
internal fun formatRestTime(seconds: Int): String =
    String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)
