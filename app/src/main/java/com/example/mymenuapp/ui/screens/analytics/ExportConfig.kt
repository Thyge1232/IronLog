package com.example.mymenuapp.ui.screens.analytics

import java.time.LocalDate



enum class PromptLocale { EN, DA }
enum class Granularity { INSIGHT, SUMMARY, RAW }
enum class MetricType { VOLUME, STRENGTH_TREND, RECOVERY, PROGRAM_CTX }

data class ExportConfig(
    val strengthTrendExerciseIds: Set<Long> = emptySet(),
    val locale: PromptLocale = PromptLocale.EN,
    val granularity: Granularity = Granularity.RAW, // ✅ Standard er nu RAW
    val includedMetrics: Set<MetricType> = MetricType.entries.toSet(), // ✅ Alle metrics som standard
    val dateRange: Pair<LocalDate, LocalDate>? = null
)
