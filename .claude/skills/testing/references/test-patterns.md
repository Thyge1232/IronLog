# Testmønstre per lag — IronLog

Konkrete mønstre med referenceklasser. Kopiér formen fra referencen i stedet for at gætte.

## Domain — plain JUnit4 (`org.junit.Assert.*`)
- Rene funktioner, ingen mocking: `OneRMCalculatorTest`, `ProgressionEngineTest`, `domain/volume/*Test`.
- **Fixture-builder-mønster** for sammensatte typer: `AnalyticsCalculatorTest`.
- **Test kanten:** clamp-grænser (`EffectiveWeeklyTarget` 2..36), bånd-ender (`VolumeTolerance` 80–120%), `0`/negative/`NaN`/`Infinity` og `rpe == null`.

## Repository — MockK
- `mockk<T>()` virker på finale klasser og interfaces — ingen interface kun for mockbarhed.
- `coEvery`/`coVerify` for `suspend`; `every` for `Flow<T>`.
- **`db.withTransaction { }`** er en extension-funktion (`secondArg` = lambda, receiver = arg 0):
  `mockkStatic("androidx.room.RoomDatabaseKt")` + `coEvery { db.withTransaction<Any?>(any()) } coAnswers { secondArg<suspend () -> Any?>().invoke() }` — og **altid** `unmockkStatic("androidx.room.RoomDatabaseKt")` i `@After` (`LoggingRepositoryTest.kt:52-67`).
- `UserPreferencesRepository` testes mod in-memory `FakeDataStore` (`UserPreferencesRepositoryTest`).

## ViewModel — `MainDispatcherRule`
- **Én delt `UnconfinedTestDispatcher`** i `MainDispatcherRule`, konstruktørens injicerede dispatchers OG `runTest`.
- `stateIn(WhileSubscribed)` kræver `backgroundScope.launch { uiState.collect {} }` + `advanceUntilIdle()` før assert.
- **Stub alle Flows `init{}` rører** — manglende stub kaster i en anden testklasse (`UncaughtExceptionsBeforeTest`).
- MockK DSL: `capture`, `firstArg`, `secondArg`, `coAnswers` er medlemmer på DSL-scopet (importér ikke separat).
- **`WorkoutSessionViewModel`:** brug `FakeWorkoutPageLoader` som testseam (`WorkoutSessionPageTest`); **aldrig** `runTest`/`advanceUntilIdle()` (uendeligt midnats-loop i `WorkoutSessionObservers.kt:483-493`) — brug ikke-suspend `@Test`, `CoroutineScope(testDispatcher)` (cancelled i `@After`), `scheduler.runCurrent()` og injiceret `TimeSource` (`today()`).

## UI — Compose-test + Robolectric
- **`ModalBottomSheet` renderer i eget vindue** → brug `assertExists()`, ikke `assertIsDisplayed()`, og stabilisér med `compose.mainClock.advanceTimeBy(1_000)`.
- **`LazyColumn`:** elementer uden for viewporten er ikke komponeret → `performScrollTo()`, og assert før du scroller videre.
- Delt tekst over flere noder: `onAllNodesWithText("UNDER", substring = true, useUnmergedTree = true).onFirst().assertExists()`.
- UI-sproget er engelsk; formater med `Locale.US` og test med default-locale `da-DK` i `try/finally`.

## Screenshots — Roborazzi (Koordinatoren kører)
- `captureRoboImage` er no-op under ren `testDebugUnitTest`; sammenligning kører under `verifyRoborazziDebug` / `verifyDesign`.
- Async grafik (fx Vico over `Dispatchers.Default`) renderes synkront under `LocalInspectionMode`.
- Rød golden: ret fejl i koden; tilsigtet ændring re-recordes kun efter `golden-godkendelse` med registreret beslutning.
