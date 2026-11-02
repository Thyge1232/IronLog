package com.example.mymenuapp.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Clocks for tests: [elapsedRealtimeMs] for in-flight timer, [wallClockMs] for calendar/persistence. */
interface TimeSource {
    fun elapsedRealtimeMs(): Long
    fun wallClockMs(): Long
}

fun TimeSource.today(zone: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(wallClockMs()).atZone(zone).toLocalDate()
