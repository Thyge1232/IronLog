package com.example.ironlog.ui.components

import com.example.ironlog.data.local.ExerciseDao
import com.example.ironlog.data.models.EquipmentType
import com.example.ironlog.data.models.MuscleGroup
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

internal fun fmtInc(v: Float): String =
    if (v % 1.0f == 0.0f) v.toInt().toString() else v.toString()

// Number rule for UI and export (Locale.US): weight without trailing zero and with comma thousands separator, % without space, RPE as @8 / @8.5. All surfaces read these functions.
internal fun formatWeight(v: Double): String =
    String.format(Locale.US, "%,.3f", v).trimEnd('0').trimEnd('.')

// Editable weight field: the decimals of [formatWeight] but without thousands separator, so the text can be parsed back.
internal fun formatWeightInput(v: Double): String =
    String.format(Locale.US, "%.3f", v).trimEnd('0').trimEnd('.')

// "97.5 kg × 6": the one spelling for a weight/reps pair; targets add RPE via `formatSetTarget`.
internal fun formatSetSummary(weight: Double?, reps: String): String =
    weight?.takeIf { it > 0.0 }?.let { "${formatWeight(it)} kg × $reps" } ?: "$reps reps"

// Computed kg (e1RM, trend): one decimal — rule 29 forbids [formatWeight] on computed numbers.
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

// Stored RPE text ("9.0"/"8.5") → "@9"/"@8.5"; non-numeric text is shown unchanged.
internal fun formatRpeText(raw: String): String =
    raw.trim().toFloatOrNull()?.let(::formatRpeTarget) ?: raw

internal fun formatPeriodizationTag(displayName: String, weekInBlock: Int): String =
    "$displayName · Wk $weekInBlock"

// Recency bucket "today"/"12d ago"/"2w ago"/"3mo ago"; thresholds 7/30 are SSOT for list and library.
internal fun formatRecencyBucket(days: Long): String = when {
    days <= 0L -> "today"
    days < 7L -> "${days}d ago"
    days < 30L -> "${days / 7}w ago"
    else -> "${days / 30}mo ago"
}

// "Last: 100 kg × 5 · 12d ago" — one set (latest `set_input`), not a session. Null = no line.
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

// Sign with a real minus (U+2212), shared by stepper and delta: "+1.0", "−0.1", "0.0".
internal fun formatSignedDecimal(v: Double): String {
    val magnitude = formatComputedKg(kotlin.math.abs(v))
    return when {
        magnitude == "0.0" -> magnitude
        v > 0.0 -> "+$magnitude"
        else -> "−$magnitude"
    }
}

// Kg sibling of [formatSignedRpeDev]: real `−`, sign after rounding ("0.0 kg" at zero).
internal fun formatSignedKg(v: Double): String = "${formatSignedDecimal(v)} kg"

// "CHEST" → "Chest" — display label. Rule 28: explicit Locale.
internal fun MuscleGroup.displayName(): String =
    name.lowercase(Locale.ENGLISH).replaceFirstChar { it.uppercase(Locale.ENGLISH) }

// "MACHINE" → "Machine" — display label. Rule 28: explicit Locale.
internal fun EquipmentType.displayName(): String =
    name.lowercase(Locale.ENGLISH).replaceFirstChar { it.uppercase(Locale.ENGLISH) }