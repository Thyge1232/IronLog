# CLAUDE.md

Guidance for Claude Code when working in this repository — IronLog, an Android
strength-training logging app (Kotlin, Jetpack Compose, Material 3, Room, Hilt).

## Commands

- Build (debug): `./gradlew assembleDebug`
- Install to a connected/emulated device: `./gradlew installDebug`
- Run unit tests: `./gradlew testDebugUnitTest`
- Run a single test class: `./gradlew testDebugUnitTest --tests "com.example.mymenuapp.domain.ProgressionEngineTest"`
- Stop stuck Gradle/Kotlin daemons (see "Don't run concurrent builds" below): `./gradlew --stop`

**After any change to production code, run both** `testDebugUnitTest` **and** `assembleDebug`
**before considering the change done.** Unit tests only compile the `test` source set;
they do not prove the full app (resources, manifest, packaging) still builds.

## Architecture (brief)

- `data/local/` — Room DAOs and entities. DAOs are interfaces (mockable directly with MockK).
- `data/repository/` — one repository per domain area (`WorkoutRepository`,
  `LoggingRepository`, `AnalyticsRepository`, `ProgramRepository`, ...). These are NOT thin
  CRUD wrappers — several (`LoggingRepository.copyFullWorkout`,
  `AnalyticsRepository.getActualPR`) contain real, branching business logic worth testing
  in its own right, not just DAO pass-through.
- `domain/` — pure business logic (`ProgressionEngine`, `OneRMCalculator`,
  `AnalyticsCalculator`, `HardSetConstants`, ...). Fully unit-testable, no Android
  dependencies, except `TimerManager` (see below).
- `ui/screens/<feature>/` — one package per screen, each with a `ViewModel` + Composable
  screen file(s). ViewModels are Hilt-injected (`@HiltViewModel`).
- `di/` — Hilt modules (`DatabaseModule`, `DispatcherModule`, ...).
- Package name is `com.example.mymenuapp` (never renamed from the original template);
  `applicationId` is `com.example.ironlog`. This mismatch is real and harmless — don't
  "fix" it without understanding it changes the app's identity on installed devices.

## Critical rules (do not violate — each came from a real bug hit in this repo)

1. **Never hardcode `Dispatchers.IO`/`Default`/`Main`. Always inject them.** Every
   repository, `TimerManager`, and ViewModel takes `@Named("io_dispatcher")` /
   `@Named("default_dispatcher")` / `@Named("main_dispatcher")` `CoroutineDispatcher`
   params, provided by `di/DispatcherModule.kt`. A hardcoded `Dispatchers.IO` inside a
   class's `init{}` or a function body **cannot be substituted in tests** — it bypasses
   `Dispatchers.setMain(...)` entirely, since `setMain` only replaces `Dispatchers.Main`.
   This was found concretely in `ExerciseLibraryViewModel`: its entire search/filter/
   group/favorites pipeline was untestable until this was fixed. When adding a new
   repository or ViewModel, inject the dispatcher from day one.

2. **Never let two machines commit to `main` without pulling first.** A real incident:
   two machines diverged, and the eventual merge (done without care, default git
   template message left unedited) silently deleted an entire tooling directory
   (`.opencode/`, `AGENTS.md`, two test files) and shoved conflicting binaries
   (`gradle-wrapper.jar`, font files) into a stray `backup_files/` folder instead of
   resolving the conflict properly. Always `git pull` before starting work on a new
   machine/session, and inspect merge commits' diffs before trusting them.

3. **The debug keystore must be identical across every machine that installs this app
   on the same physical device.** Android refuses to install an update whose signing
   certificate doesn't match what's already on the device
   (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`), and the only "fix" Android itself offers is
   uninstall-then-reinstall — **which deletes all local app data** (a real lifter's
   logged training history). If you ever hit this: do NOT uninstall. Copy the correct
   `~/.android/debug.keystore` from whichever machine's build is already on the phone,
   verify its SHA-256 matches the installed APK's signer (`apksigner verify
   --print-certs`), and only then rebuild/install. `local.properties` and
   `debug.keystore` are both inherently machine-specific — never commit either
   (`local.properties` was previously wrongly force-added to git despite a `.gitignore`
   rule; it has since been untracked).

4. **`db.withTransaction { }` cannot be mocked by mocking the `AppDatabase`/`db` alone.**
   It's a Room *extension function*, not a virtual method — mocking `db` doesn't
   intercept it, and the real implementation dispatches through a transaction executor
   that hangs forever against a bare mock (`UncompletedCoroutinesError`). Fix: in the
   test, `mockkStatic("androidx.room.RoomDatabaseKt")` then
   `coEvery { db.withTransaction<Any?>(any()) } coAnswers { secondArg<suspend () -> Any?>().invoke() }`.
   Note it's `secondArg`, not `firstArg` — for an extension function, the receiver
   (`db`) is JVM argument 0, the lambda is argument 1.

5. **ViewModel tests need ONE shared `TestDispatcher`/scheduler across everything, not
   one each.** `MainDispatcherRule(testDispatcher)`, the constructor's injected io/
   default dispatchers, AND `runTest(testDispatcher) { }` must all share the exact same
   `UnconfinedTestDispatcher()` instance. If they don't, `advanceUntilIdle()` only
   advances its own scheduler's island, and any `.debounce(...)`/`combine(...)` pipeline
   waiting on a *different* dispatcher's virtual clock hangs — the test reads stale
   `StateFlow.value` and every assertion fails or throws `NoSuchElementException`, with
   no indication of why. See `MainDispatcherRule` in `app/src/test/.../testutil/` and
   `ExerciseLibraryViewModelTest` for the working pattern.

6. **MockK's `capture`, `coAnswers`, `firstArg`/`secondArg` are member functions on the
   DSL scope types (`MockKMatcherScope`, `MockKAnswerScope`), not top-level functions.**
   `import io.mockk.capture` (etc.) will fail with "Unresolved reference" — they're used
   bare inside `coEvery { ... capture(slot) }` / `coAnswers { firstArg<T>() }` blocks
   with no import needed. Only `mockk`, `coEvery`, `every`, `slot`, `mockkStatic`,
   `coVerify`, `just`/`Runs` etc. need real imports.

7. **`gradlew` requires `gradle-wrapper.jar` to be committed — check it's actually
   there after a fresh clone.** It was previously missing from this repo (present in
   `.gitignore` as a *negation* rule that should have kept it, but it had never
   actually been `git add`-ed), which broke `./gradlew` for anyone cloning fresh. If
   `./gradlew <anything>` fails with "Unable to access jarfile", this is almost
   certainly the cause — regenerate/copy the jar rather than assuming a deeper problem.

8. **Font resources referenced in `Theme.kt` must physically exist in `res/font/`.**
   The app previously failed to compile from a fresh clone because `Theme.kt` referenced
   `inter_medium`/`inter_semibold`/`inter_bold`/`jetbrains_mono_medium`/
   `jetbrains_mono_bold`, but only `inter_regular.ttf` actually existed in `res/font/`.
   If a fresh build fails with "Unresolved reference" pointing at `R.font.*`, check the
   actual files in `res/font/` before assuming a code bug.

9. **Don't run two `./gradlew` invocations concurrently** (including Android Studio's
   own background builds alongside a terminal/CLI one) — they collide on the Kotlin
   incremental-compilation cache (`app/build/kotlin/.../caches-jvm`) with cryptic
   "already registered" / "could not delete" errors that look like corruption but are
   really just a lock collision. Run `./gradlew --stop` and retry with only one build
   running at a time. If you're driving builds from the terminal, ask the user to close
   Android Studio (or at least not build) for the duration.

## Testing conventions

- Domain layer (`domain/`): plain JUnit4, no mocking needed for pure functions
  (`OneRMCalculator`, `ProgressionEngine`, `HardSetConstants`, `SetMetricsCalculator`,
  `BlockType`). `AnalyticsCalculator.calculateSessionSummary` needs `ExerciseWithSets`
  test fixtures (see `AnalyticsCalculatorTest` for the builder-function pattern).
- Repository/UseCase layer: MockK for dependencies (`mockk<T>()` works fine on final
  Kotlin classes and interfaces alike — no need for an interface just to make something
  mockable). `coEvery`/`coVerify` for suspend functions, plain `every` for non-suspend
  ones (e.g. a DAO method returning `Flow<T>` directly).
- ViewModel layer: `MainDispatcherRule` (in `testutil/`) + constructor-injected test
  dispatcher, see rule #5 above. `EditExerciseViewModelTest` is the simplest reference
  example; `ExerciseLibraryViewModelTest` is the reference for a `combine()`/`debounce()`
  `stateIn(WhileSubscribed)` pipeline (needs `backgroundScope.launch { viewModel.uiState.collect {} }`
  to actually start the upstream collection, plus `advanceUntilIdle()`).
- `PlateCalculator` was intentionally removed from the app (the object body is empty in
  `domain/PlateCalculator.kt` on purpose) — don't resurrect it or its tests without
  confirming with the user first.
- `TimerManager` and `WorkoutTimerService` are NOT unit-testable as-is:
  `SystemClock.elapsedRealtime()` is a real Android framework call with no plain-JVM
  substitute, and `WorkoutTimerService` additionally depends on
  `NotificationManager`/`AudioManager`. Fixing the dispatcher alone (already done for
  `TimerManager`) does not unblock this — it needs either Robolectric or an injected
  `Clock`/time-source abstraction, neither of which has been added yet.

## Current test coverage (as of the dispatcher-injection refactor)

Fully covered: all of `domain/` except `TimerManager`/`PlateCalculator` (removed).
Repositories: `LoggingRepository` (incl. `copyFullWorkout`'s branching logic),
`AnalyticsRepository` (stagnation classification, `getActualPR` fallback chain).
ViewModels: `EditExerciseViewModel`, `ExerciseLibraryViewModel`. Not yet covered:
`AiExportViewModel`, `AnalyticsViewModel`, `ProgramBuilderViewModel`,
`WorkoutSessionViewModel` (by far the largest and most central — the active-workout
screen), and the smaller repositories (`ExerciseRepository`, `ProgramRepository`,
`BackupRepository`, `TrainingProgramRepository`, `UserPreferencesRepository`).
