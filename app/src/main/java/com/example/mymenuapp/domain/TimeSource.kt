package com.example.mymenuapp.domain

/**
 * The two clocks the rest timer needs, behind an interface so they can be faked in tests.
 *
 * They are NOT interchangeable:
 *  - [elapsedRealtimeMs] counts from boot and is immune to the user changing the system
 *    clock or timezone, so it is what an in-flight countdown must run on.
 *  - [wallClockMs] is calendar time, so it is what a deadline must be *persisted* as —
 *    elapsed-realtime resets to zero on reboot, which would make a stored deadline read
 *    as absurdly far in the future after a restart.
 */
interface TimeSource {
    fun elapsedRealtimeMs(): Long
    fun wallClockMs(): Long
}
