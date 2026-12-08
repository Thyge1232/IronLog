# Domæne- og Backend-guardrails — IronLog

Korte, uomgængelige regler for `domain/`, `data/`, `services/` og ViewModel-logik. Test-mønstre er samlet i `testing/references/test-patterns.md`.

## 1. Coroutines, Dispatchers, `TimeSource` & Cancellation

- **Dispatcher Injection:** Hardcode aldrig `Dispatchers.IO`/`Default`/`Main` — injicér `@Named("io_dispatcher")`, `@Named("default_dispatcher")` eller `@Named("main_dispatcher")` fra `di/DispatcherModule.kt`.
- **Two-clock `TimeSource` (`di/TimeSourceModule.kt`):**
  - `wallClockMs()` (`currentTimeMillis`) bruges til at persistere deadlines/tidsstempler (overlever genstart).
  - `elapsedRealtimeMs()` bruges til nedtælling og varigheder (immun mod NTP/tidszone-skift). Byt dem aldrig om.
- **Struktureret cancellation:** Genkast **altid** `CancellationException` i `catch (e: Exception)` (`if (e is CancellationException) throw e`), især i channel-consumers og `viewModelScope`-jobs.
- **DataStore & Room Flows:** Tilføj `.distinctUntilChanged()` på afledte DataStore- og Room-Flows før `.map`-aggregation, så timer-ticks eller nabotabel-skrivninger ikke udløser overflødige SQL-kørsler.
- **Midnats-loop (`WorkoutSessionObservers.kt:483-493`):** Kald aldrig `runTest` eller `advanceUntilIdle()` på `WorkoutSessionViewModel` — brug ikke-suspend `@Test` + `UnconfinedTestDispatcher` + `scheduler.runCurrent()`.

## 2. Room Database & Migrationer

- **Live-database-beskyttelse (`com.example.ironlog`, #134):** Kør aldrig `connectedAndroidTest` mod telefonen (AGP afinstallerer appen og sletter `/data/data/com.example.ironlog/databases/`). Verificér SQLite-migrationer med Python (`sqlite3`) eller isoleret emulator.
- **Ingen `fallbackToDestructiveMigration()`:** Enhver `@Entity`-ændring kræver:
  1. `MIGRATION_X_Y` i `data/local/migrations/`.
  2. Registrering i `AppDatabase.ALL_MIGRATIONS` og bump af `AppDatabase.version` (pt. v45).
  3. Opdateret skema-JSON i `app/schemas/` + `docs/baseline.md` §2.
- **SQL-konsistens (`IMPORT_CUTOFF = 2026-04-23`):** Filtrér konsekvent `pe.isDeleted = 0` og `si.isCompleted = 1` (i `LEFT JOIN ... ON`, ikke i `WHERE` når `LEFT JOIN`-semantik skal bevares).
- **MockK af `db.withTransaction`:** Brug `mockkStatic("androidx.room.RoomDatabaseKt")` med `secondArg` — og ryd op med `unmockkStatic("androidx.room.RoomDatabaseKt")` i `@After` (se `LoggingRepositoryTest.kt:52-67`).

## 3. Deterministisk formatering & kantsikring

- **Locale:** Alle tal og datoer bruger eksplicit `Locale.US` / `Locale.ENGLISH` via `Formatters.kt` (dansk telefon-locale bruger komma `,` og bryder JSON/AI-prompts/regex).
- **`formatWeight` vs `formatComputedKg`:** `formatWeight` er kun til `Double` fra DB; beregnede kg (e1RM/trend) bruger `formatComputedKg`.
- **Kanter & falsifikation:** Guard beregninger med `.isFinite()`, test 0/negative/nullable input (`rpe == null`), clamp-grænser (`EffectiveWeeklyTarget` 2..36), og bekræft at en flippet betingelse gør testen rød.
