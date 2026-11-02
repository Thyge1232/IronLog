package com.example.mymenuapp.ui.components

import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

internal fun fmtInc(v: Float): String =
    if (v % 1.0f == 0.0f) v.toInt().toString() else v.toString()

// Talregel for UI og eksport (Locale.US): vægt uden efterfølgende nul og med komma som tusindtal,
// % uden mellemrum, RPE som @8 / @8.5. Alle flader læser disse funktioner.
internal fun formatWeight(v: Double): String =
    String.format(Locale.US, "%,.3f", v).trimEnd('0').trimEnd('.')

/** Redigerbart vægtfelt: samme decimaler som [formatWeight], men uden tusindseparator, så teksten kan parses tilbage. */
internal fun formatWeightInput(v: Double): String =
    String.format(Locale.US, "%.3f", v).trimEnd('0').trimEnd('.')

/** "97.5 kg × 6": den ene stavemåde for et vægt/reps-par (UI-005); mål tilføjer RPE via `formatSetTarget`. */
internal fun formatSetSummary(weight: Double?, reps: String): String =
    weight?.takeIf { it > 0.0 }?.let { "${formatWeight(it)} kg × $reps" } ?: "$reps reps"

/** Beregnet kg (e1RM, trend): én decimal — regel 29 forbyder [formatWeight] på beregnede tal. */
internal fun formatComputedKg(v: Double): String = String.format(Locale.US, "%.1f", v)
internal fun formatCount(v: Int): String = String.format(Locale.US, "%,d", v)
internal fun formatMultiplier(v: Float): String = String.format(Locale.US, "%.2f", v)
internal fun formatPercent(v: Int): String = "$v%"
internal fun formatPercent(v: Float): String = formatPercent(v.toDouble())
internal fun formatPercent(v: Double): String =
    String.format(Locale.US, "%.1f", v).trimEnd('0').trimEnd('.') + "%"
internal fun formatRpe(v: Float): String =
    if (v % 1.0f == 0.0f) v.toInt().toString() else "%.1f".format(Locale.US, v)
internal fun formatRpeTarget(v: Float): String = "@${formatRpe(v)}"

/** Lagret RPE-tekst ("9.0"/"8.5") → "@9"/"@8.5"; ikke-numerisk tekst vises uændret. */
internal fun formatRpeText(raw: String): String =
    raw.trim().toFloatOrNull()?.let(::formatRpeTarget) ?: raw

internal fun formatPeriodizationTag(displayName: String, weekInBlock: Int): String =
    "$displayName · Wk $weekInBlock"

/** Recency-bucket "today"/"12d ago"/"2w ago"/"3mo ago"; tærsklerne 7/30 er SSOT for liste og bibliotek. */
internal fun formatRecencyBucket(days: Long): String = when {
    days <= 0L -> "today"
    days < 7L -> "${days}d ago"
    days < 30L -> "${days / 7}w ago"
    else -> "${days / 30}mo ago"
}

/**
 * "Last: 100 kg × 5 · 12d ago" — ét sæt (seneste `set_input`), ikke en session. Null = ingen linje.
 */
internal fun lastPerformanceLabel(
    meta: ExerciseDao.ExerciseWithMeta,
    today: LocalDate
): String? {
    if (!meta.hasLastPerformance) return null
    val set = formatSetSummary(meta.lastWeight, meta.lastReps!!.toString())
    val performedAt = meta.lastPerformedAt ?: return "Last: $set"
    val performedOn = Instant.ofEpochMilli(performedAt).atZone(ZoneId.systemDefault()).toLocalDate()
    return "Last: $set · ${formatRecencyBucket(ChronoUnit.DAYS.between(performedOn, today))}"
}

internal fun formatSignedRpeDev(v: Float): String = when {
    kotlin.math.abs(v) < 0.001f -> "0.0"
    v > 0f -> "+${"%.1f".format(Locale.US, v)}"
    else -> "−${"%.1f".format(Locale.US, kotlin.math.abs(v))}"
}

/** Fortegn med ægte minus (U+2212), fælles for stepper og delta: "+1.0", "−0.1", "0.0". */
internal fun formatSignedDecimal(v: Double): String {
    val magnitude = formatComputedKg(kotlin.math.abs(v))
    return when {
        magnitude == "0.0" -> magnitude
        v > 0.0 -> "+$magnitude"
        else -> "−$magnitude"
    }
}

/** Kg-søster til [formatSignedRpeDev]: ægte `−`, fortegn efter afrunding ("0.0 kg" ved nul). */
internal fun formatSignedKg(v: Double): String = "${formatSignedDecimal(v)} kg"

/** "CHEST" → "Chest" — display-label. Regel 28: eksplicit Locale. */
internal fun MuscleGroup.displayName(): String =
    name.lowercase(Locale.ENGLISH).replaceFirstChar { it.uppercase(Locale.ENGLISH) }

/** "MACHINE" → "Machine" — display-label. Regel 28: eksplicit Locale. */
internal fun EquipmentType.displayName(): String =
    name.lowercase(Locale.ENGLISH).replaceFirstChar { it.uppercase(Locale.ENGLISH) }