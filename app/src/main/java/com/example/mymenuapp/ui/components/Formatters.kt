package com.example.mymenuapp.ui.components

import com.example.mymenuapp.data.models.MuscleGroup
import java.util.Locale

internal fun fmtInc(v: Float): String =
    if (v % 1.0f == 0.0f) v.toInt().toString() else v.toString()
internal fun formatWeight(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
internal fun formatRpe(v: Float): String =
    if (v % 1.0f == 0.0f) v.toInt().toString() else "%.1f".format(Locale.US, v)

internal fun formatPeriodizationTag(displayName: String, weekInBlock: Int): String =
    "$displayName · Wk $weekInBlock"

/**
 * Recency uden præfiks: "today" / "12d ago" / "2w ago" / "3mo ago". Tærsklerne 7 og 30 bor
 * her alene, så programlistens "Last trained …" og bibliotekets "Last: …" ikke kan skride
 * fra hinanden. Kaldstedet ejer sin egen indledning; `days <= 0` er "today", fordi
 * programlistens hele sætning "Trained today" er dens egen og ikke et bucket.
 */
internal fun formatRecencyBucket(days: Long): String = when {
    days <= 0L -> "today"
    days < 7L -> "${days}d ago"
    days < 30L -> "${days / 7}w ago"
    else -> "${days / 30}mo ago"
}

internal fun formatSignedRpeDev(v: Float): String = when {
    kotlin.math.abs(v) < 0.001f -> "0.0"
    v > 0f -> "+${"%.1f".format(Locale.US, v)}"
    else -> "−${"%.1f".format(Locale.US, kotlin.math.abs(v))}"
}

/**
 * The kg sibling of [formatSignedRpeDev]. The session report wrote this out by hand three
 * times and the three did not agree: one derived the sign in a separate `when`, one used
 * `if (>= 0) "+" else "−"`, and one hardcoded `"+"` because its call site had already
 * filtered to positives. Written by hand, the minus is also the character most likely to
 * come out as ASCII `-` beside the true `−` its neighbours use.
 *
 * Zero gets no sign, matching the report's existing rule that a session which matched its
 * best reads "0.0 KG" rather than "+0.0 KG".
 */
internal fun formatSignedKg(v: Double): String {
    val magnitude = "%.1f".format(Locale.US, kotlin.math.abs(v))
    val sign = when {
        v > 0.0 -> "+"
        v < 0.0 -> "−"
        else -> ""
    }
    return "$sign$magnitude KG"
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