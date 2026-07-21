package com.example.mymenuapp.ui.screens.analytics

import java.time.LocalDate



enum class PromptLocale { EN, DA }
enum class Granularity { INSIGHT, SUMMARY, RAW }
enum class MetricType { VOLUME, STRENGTH_TREND, RECOVERY, PAIN_NOTES, PROGRAM_CTX }

data class ExportConfig(
    val strengthTrendExerciseIds: Set<Long> = emptySet(),
    val locale: PromptLocale = PromptLocale.EN,
    val granularity: Granularity = Granularity.SUMMARY,
    val focus: AiCoachingFocus = AiCoachingFocus.STRENGTH,
    val includedMetrics: Set<MetricType> = setOf(
        MetricType.VOLUME, MetricType.STRENGTH_TREND, MetricType.PROGRAM_CTX
    ),
    val dateRange: Pair<LocalDate, LocalDate>? = null
)