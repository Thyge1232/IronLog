package com.example.mymenuapp.ui.components

import com.example.mymenuapp.data.models.MuscleGroup
import java.util.Locale

internal fun fmtInc(v: Float): String =
    if (v % 1.0f == 0.0f) v.toInt().toString() else v.toString()
internal fun formatWeight(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
internal fun formatRpe(v: Float): String =
    if (v % 1.0f == 0.0f) v.toInt().toString() else "%.1f".format(Locale.US, v)

// SSOT periodization tag string so topbar (IronLogScaffold) and the post-session
// Periodization card can never diverge on "Wk" vs "Week" again (audit #5).
internal fun formatPeriodizationTag(displayName: String, weekInBlock: Int): String =
    "$displayName · Wk $weekInBlock"

// Signed RPE deviation vs plan. Sign formatting follows K21 (U+2212 for negative,
// explicit + for positive, no sign at zero) but the CALLER renders it in a NEUTRAL
// color — RPE deviation is information, not progress/regress, so K21's green/red
// color rule does NOT apply here (would violate K12).
internal fun formatSignedRpeDev(v: Float): String = when {
    kotlin.math.abs(v) < 0.001f -> "0.0"
    v > 0f -> "+${"%.1f".format(Locale.US, v)}"
    else -> "−${"%.1f".format(Locale.US, kotlin.math.abs(v))}"
}

// Bevidst 3-tegn display-kode pr. muskel (erstatter blind name.take(3), R2).
// Exhaustive when: ny MuscleGroup-value = compile-error → tvinger kurateret kode.
// Konstanter (ingen runtime-alloc i composable-scope). BACK = "BCK" (konsonant-stamme;
// "BAC" læses som et andet ord). Øvrige = first-3 for at bevare eksisterende output
// (ingen regression for CHE/SHO/BIC/TRI/QUA/HAM/GLU/CAL/COR/FOR brugeren kender).
internal fun muscleShortCode(muscle: MuscleGroup): String = when (muscle) {
    MuscleGroup.CHEST -> "CHE"
    MuscleGroup.BACK -> "BCK"
    MuscleGroup.SHOULDERS -> "SHO"
    MuscleGroup.BICEPS -> "BIC"
    MuscleGroup.TRICEPS -> "TRI"
    MuscleGroup.QUADS -> "QUA"
    MuscleGroup.HAMSTRINGS -> "HAM"
    MuscleGroup.GLUTES -> "GLU"
    MuscleGroup.CALVES -> "CAL"
    MuscleGroup.CORE -> "COR"
    MuscleGroup.FOREARMS -> "FOR"
}