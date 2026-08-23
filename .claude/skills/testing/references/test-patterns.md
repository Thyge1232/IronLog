# Testmønstre per lag — IronLog

Konkrete mønstre med referenceklasser. Når et mønster gentages, kopier formen fra referencen — ikke fra hukommelsen.

## Domain — plain JUnit4

- Rene funktioner, ingen mocking: `OneRMCalculatorTest`, `ProgressionEngineTest`, `domain/volume/*`-testene.
- **Fixture-builder-mønster** for sammensatte typer: `AnalyticsCalculatorTest`.
- **Test kanten, ikke kun midten:** clamp-grænser (fx `EffectiveWeeklyTarget` 2..36), bånd-ender (fx `VolumeTolerance` `(target*4/5)..((target*6+4)/5)`) og 0-input hver for sig.

## Repository / UseCase — MockK

- `mockk<T>()` virker på finale klasser og interfaces — ingen interface "kun for mockbarhed".
- `coEvery`/`coVerify` for suspend; `every` for ikke-suspend (fx en DAO der returnerer `Flow<T>` direkte).
- **`db.withTransaction { }` kan ikke mockes ved at mocke `db` alene** — det er en extension-funktion. Brug:
  `mockkStatic("androidx.room.RoomDatabaseKt")` + `coEvery { db.withTransaction<Any?>(any()) } coAnswers { secondArg<suspend () -> Any?>().invoke() }`.
  Bemærk `secondArg`: for en extension er receiveren JVM-argument 0, lambdaen argument 1 (regel 4).
- `UserPreferencesRepository` testes mod en rigtig in-memory DataStore, ikke mocks — se `FakeDataStore` i `UserPreferencesRepositoryTest`.

## ViewModel — MainDispatcherRule

- **ÉN `UnconfinedTestDispatcher`** delt af `MainDispatcherRule`, konstruktørens injicerede dispatchers OG `runTest` (regel 5). Se `MainDispatcherRule` i `app/src/test/.../testutil/`.
- `stateIn(WhileSubscribed)`-pipeliner kræver `backgroundScope.launch { uiState.collect {} }` + `advanceUntilIdle()` før assert — ellers er upstream aldrig startet og state er tom.
- Referencer: `EditExerciseViewModelTest` (enkel), `ExerciseLibraryViewModelTest` (`combine`/`debounce`).
- **Stub ALLE Flows `init{}` rører** (regel 10). Symptom på en manglende stub: `UncaughtExceptionsBeforeTest` i en HELT anden testklasse.
- MockK DSL: `capture`, `firstArg`, `coAnswers` er medlemmer på DSL-scopen — de importeres IKKE. Kun `mockk`, `coEvery`, `every`, `slot`, `mockkStatic`, `coVerify`, `just`/`Runs` m.fl. importeres (regel 6).
- `WorkoutSessionViewModel`: aldrig `runTest`/`advanceUntilIdle` (regel 27). Ikke-suspend `@Test`, `CoroutineScope(testDispatcher)` for collectors (cancelled i `@After`), `scheduler.runCurrent()` til drain. Vælg en fast dato der bevidst ikke er i dag — VM'en præloader `LocalDate.now()`.

## UI — Compose-test + Robolectric

- **`ModalBottomSheet` renderer i sit eget vindue** → `assertExists()`, ikke `assertIsDisplayed()`; stabilisér med `compose.mainClock.advanceTimeBy(1_000)` når indholdet skal være på plads.
- **LazyColumn: elementer uden for viewporten er IKKE komponeret.** Brug `performScrollTo()` — og assert det du vil bevare, FØR du scroller videre (disposed items forsvinder fra træet).
- "Findes men vises ikke" på en høj skærm = komponeret men uden for viewport → scroll først, assert bagefter.
- Tekst delt over flere noder (fx en status-pill med ikon): `onAllNodesWithText("UNDER", substring = true, useUnmergedTree = true).onFirst().assertExists()`.
- UI-sproget er engelsk: assert på engelske strenge, og formater altid med eksplicit `Locale.US` (regel 28).

## Screenshots — Roborazzi

- `captureRoboImage` er en no-op uden en Roborazzi-task i graffen — `testDebugUnitTest` alene sammenligner intet.
- **Re-record:** `./gradlew recordRoborazziDebug` — kører testene, så røde contract-tests blokerer record.
- Kører koden på en rigtig tråd (fx Vico over `Dispatchers.Default`), render under `LocalInspectionMode` så leverancen er synkron (GO-01, 2026-08-17).
- Golden-rød: undersøg diffen først. Tilsigtet designændring → re-record bevidst. Uventet → fejl i koden, ret den.
