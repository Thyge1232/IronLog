package com.example.mymenuapp.ui.components

import java.util.Locale

/** De fem hviletider, som både øvelseskortets menu og timerbaren tilbyder. */
internal val RestTimePresets: List<Int> = listOf(60, 90, 120, 180, 240)

/** "2:00": ét tidsformat for hviletid i menu og timerbar. */
internal fun formatRestTime(seconds: Int): String =
    String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)
