package com.example.mymenuapp.domain.ai

import java.time.LocalDate

enum class Granularity { Insight, Summary, Raw }
enum class MetricType { Volume, Strength_Trend, Recovery, Program_CTX, Notes }

data class ExportConfig(
    val strengthTrendExerciseIds: Set<Long> = emptySet(),
    val granularity: Granularity = Granularity.Summary,
    val includedMetrics: Set<MetricType> = MetricType.entries.toSet(),
    val dateRange: Pair<LocalDate, LocalDate>? = null
)
