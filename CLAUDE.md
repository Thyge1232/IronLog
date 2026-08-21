# CLAUDE.md

Guidance for Claude Code when working in this repository — IronLog, an Android
strength-training logging app (Kotlin, Jetpack Compose, Material 3, Room, Hilt).

## Commands

- Build (debug): `./gradlew assembleDebug`
- Install to a connected/emulated device: `./gradlew installDebug`
- Run unit tests: `./gradlew testDebugUnitTest`
- Run a single test class: `./gradlew testDebugUnitTest --tests "com.example.mymenuapp.domain.ProgressionEngineTest"`
- Stop stuck Gradle/Kotlin daemons (see "Don't run concurrent builds" below): `./gradlew --stop`

**After any change to production code, run all three of** `testDebugUnitTest`,
`assembleDebug` **and** `verifyDesign` **before considering the change done.** Unit tests only
compile the `test` source set; they do not prove the full app (resources, manifest, packaging)
still builds. And `testDebugUnitTest` *runs* the screenshot tests while comparing **no pixels** —
without a Roborazzi task in the graph `captureRoboImage` is a no-op, so a stale golden passes.

`verifyDesign` was conditional in both `docs/handoff-husregler.md` and `docs/agent-preamble.md`
and absent here, which meant an agent reading only this file never ran it. Resolved 2026-08-19 in
favour of the strictest reading: that day it caught three goldens the other two gates called
green. Skipping it is allowed only when the round demonstrably touches no UI, and then the reason
goes in the report. Both other files now point here rather than answering it themselves.

## Multi-Agent Swarm Workflow

All automated agent interactions must follow the workflow defined in [docs/workflows/agent_workflow.md](docs/workflows/agent_workflow.md):
0. **MANDATORY EXPLICIT USER APPROVAL:** Never begin implementation of any new task, feature or refactoring without explicit, verbal approval from the user ("Go" / "Proceed").
1. **PARALLEL SUBAGENT CONCURRENCY (MAXIMUM EFFICIENCY):** Always prioritize executing work concurrently in parallel. Whenever multiple tasks, domains, screens, audits, or QA evaluations can run simultaneously, spawn them together via `invoke_subagent` to maximize speed and efficiency.
2. **AUTOMATIC PIPELINED CHAINING & SELF-HEALING FIX LOOP:** Once a feature plan is approved by the user, the entire execution pipeline (Coder ➔ UX-QA ➔ Roborazzi Doc ➔ Deploy) flows automatically and continuously per stream. As soon as a coder agent finishes, the orchestrator triggers the QA agent. If QA reports any `FAILED` issues, the orchestrator immediately and automatically respawns the coder agent with `FIX [id]` tasks until QA is 100% green.
3. **Parent Orchestrator:** Spars with the user, designs plans, coordinates execution, writes no heavy code in parent thread.
4. **Subagent Delegation:** Code implementation (`ui-builder`), review (`ux-review` + `ui-measure`), QA (`ux-qa`), Roborazzi screenshots (`roborazzi-doc`), and builds (`build-runner`) are always delegated to specialized subagents.
5. **Language Invariant:** All UI strings, labels, and error messages MUST be 100% English.
6. **Visual Evidence:** All UI changes must be documented with Roborazzi screenshot goldens.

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

**Full map:** [docs/arkitektur/PROJEKTKORT.md](docs/arkitektur/PROJEKTKORT.md) is the navigation
index — every screen with its ViewModel, dependencies, file paths and tests; the complete DI
graph; the repository/DAO table; and the pitfalls that cost time (package ≠ directory in three
places, `MIGRATION_40_41` has no file of its own). Read it before grepping the repo.
[docs/arkitektur/DATAFLOW-OG-RISICI.md](docs/arkitektur/DATAFLOW-OG-RISICI.md) has the five main
data flows, the hotspots, and the observed architecture risks. Both were mapped 2026-08-21; when
they disagree with the code, the code wins — fix the map in the same commit.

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

3b. **NEVER run `./gradlew connectedAndroidTest` / `connectedDebugAndroidTest` against the
   user's phone. It UNINSTALLS the app when it finishes, and that deletes their entire
   training history.** This is AGP's normal behaviour, not a malfunction: the task installs
   the app APK and the instrumentation APK, runs the tests, and removes both. Nothing warns
   you, the Gradle output says the tests passed, and the app is simply gone.

   It happened on 2026-08-12. `MigrationTest` — the tests that exist precisely to protect
   that history — were run to verify `MIGRATION_36_37`, and the run destroyed the database
   they were guarding. The user had taken a manual backup nine minutes earlier
   (`ironlog-backup-2026-08-12.json`: 7,799 sets, 463 sessions back to 2024-07-30), which is
   the only reason this was recoverable. That backup was their initiative, not a safety net
   anyone had designed.

   Note the first attempt *failed* to install the instrumentation APK
   (`INSTALL_FAILED_USER_RESTRICTED`, MIUI blocking it) and that failure was treated as an
   obstacle to work around rather than as the protection it was. Retrying past a device
   refusing an install is exactly the wrong instinct on a phone holding irreplaceable data.

   Verify migrations without the device instead. The SQL can be executed against real SQLite
   from Python, with the statements read out of the Kotlin source so it is the shipping ones
   that run — that covers row survival, column lists, indices and the AUTOINCREMENT sequence.
   It does not cover Room's schema validation on open; say so rather than implying full
   coverage. If instrumented tests genuinely must run, they need a second device or an
   emulator, never this one.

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
- `TimerManager` is now testable via the injected `TimeSource` (see rule #10). Its
  companion `WorkoutTimerService` is still NOT unit-testable — it is an Android
  `Service` bound to `NotificationManager`/`AudioManager`, which a dispatcher or
  time-source injection does not help with; it would need Robolectric.
- `UserPreferencesRepository` takes an injected `DataStore<Preferences>` rather than a
  `Context`, so its tests use a real in-memory `DataStore` (see the `FakeDataStore` in
  `UserPreferencesRepositoryTest`) and exercise the true read/write round-trip instead
  of asserting against mocks.

10. **Stub EVERY `Flow` a ViewModel's `init{}` touches — a missed one fails a
    *different* test file.** `mockk(relaxed = true)` returns a *mock Flow* for an
    unstubbed Flow-returning function, and calling `.first()`/`.collect {}` on that
    throws. Inside `viewModelScope.launch` there is no handler, so the exception escapes
    the test class entirely and `runTest` reports it against whichever coroutine-based
    test runs *next*, as `UncaughtExceptionsBeforeTest: There were uncaught exceptions
    before the test started`. This happened for real: a missing
    `every { userPrefsRepository.getAiSelectedExercises() } returns flowOf(emptySet())`
    in `AiExportViewModelTest` made `ExerciseLibraryViewModelTest` fail, while
    `AiExportViewModelTest` itself passed. Diagnose it by running the *failing* test in
    isolation — if it passes alone, the culprit is an earlier file, not the reported one.

11. **The rest timer has two clocks and they are not interchangeable.** Deadlines are
    *persisted* as wall-clock (`System.currentTimeMillis()`) because that survives a
    reboot; the running countdown uses `elapsedRealtime()` because that is immune to the
    user or NTP moving the system clock mid-rest. Persisting elapsed-realtime is a real
    bug that shipped once already (commit `2caff73` reverted the correct version): it
    counts from boot and resets to zero on restart, so a stored deadline read back after
    a reboot looks hours in the future — reopening the app mid-rest showed a timer
    counting down from ~120 hours. Both clocks come from the injected `TimeSource`;
    `TimerManagerTest` guards the reboot case in both directions.

12. **The yearly x-axis is computed twice — in the chart card and in the ViewModel — and
    the two must agree.** Each of the three analytics charts derives its own right edge:
    `MONTHS.between(startDate, now.withDayOfMonth(1))`. If a card's `getMaxX` and the
    series it plots disagree, points silently fall outside the range and never render —
    no crash, no warning, just a missing dot. That shipped once as a `coerceAtMost(11)`
    in `VolumeCard` against a ViewModel emitting 13 columns, which hid the current
    month's bar on the 1-year view entirely. `OneRmTrendCalculator` and
    `FormGapCalculator` take `today` as a parameter so this edge can be asserted in a
    test instead of being inferred from a screenshot.

## Current test coverage

The **count** lives in `docs/baseline.md`, not here — that file exists precisely so the
number is looked up rather than remembered, and keeping it in two places defeats it. It
was carried in this heading for a while and went stale in `docs/baseline.md` as a direct
result. Update `docs/baseline.md` in the same commit that changes the number.

- **`domain/`** — fully covered except `PlateCalculator` (deliberately removed from the
  app). Includes `TimerManager`, and the three analytics chart engines
  (`OneRmTrendCalculator`, `FormGapCalculator`, `ReadinessTrendCalculator`) extracted
  from `AnalyticsViewModel` — EMA warm-up seeding, the light-day RPE filter, trailing
  RPE compliance, the sleep-orientation flip, and the yearly month-index aggregation
  are all pinned there.
- **Repositories** — `LoggingRepository` (incl. `copyFullWorkout`'s branching),
  `AnalyticsRepository` (stagnation classification, `getActualPR` fallback chain),
  `BackupRepository` (stream failures, foreign-key restoration on a failed restore),
  `ProgramRepository` (replace-vs-append on save), `UserPreferencesRepository`.
- **ViewModels** — `EditExerciseViewModel`, `ExerciseLibraryViewModel`,
  `ProgramBuilderViewModel`, and `WorkoutSessionViewModel` (numpad/active-input path,
  exercise picker, undo safety net, plus page loading / set logging / finish-workout via
  `FakeWorkoutPageLoader` — see rule 27).
- **The log screen's page pipeline** — `WorkoutPageBuilders` (the four pure functions),
  `PageSupportCaches` (incl. the per-workout PR key and the client-id swap),
  `DefaultWorkoutPageLoader` (both phases, against mocked repositories), and
  `WorkoutSessionPageTest` against a fake `WorkoutPageLoader`.
- **Deliberately untested** — `TrainingProgramRepository` and `ExerciseRepository` are
  pure DAO delegation with no logic; tests would only assert that MockK works.
- **Not yet covered** — `AnalyticsViewModel` (its public surface is only `onEvent`; the
  substantial logic now lives in `ReadinessAdvisor`, `OneRmTrendCalculator` and
  `FormGapCalculator`, all covered there).

26. **No unnecessary prose — in the app's copy, in the code, and in what you write back.**

    **Restated by the owner 2026-08-14, in capitals, because it was still being broken — in
    replies AND in code.** Shortest version that carries the fact. Three sentences, not five.
    A hard constraint, not a preference. If you are explaining your reasoning rather than
    stating the result, delete it.

    The settings
    screen shipped its first draft with a subtitle under every row: "What the timer starts at
    after a logged set" under **Default rest**, "Briefly lowers other audio instead of playing
    an alarm" under **Duck music when rest ends**, "System follows the phone's own light and
    dark schedule" under **Theme**. Each restated its own label at greater length, turning
    one-line rows into three-line ones and making a short screen look heavy. The owner asked
    for this to be a standing rule, not a note about one screen.

    A label plus its value is usually enough. Write a subtitle only when the row does something
    that cannot be inferred from its name, and then write it short. In doubt, leave it out — a
    missing explanation gets noticed within a day, a redundant one never does.

    The same applies to replies: no restating what just happened, no summary of a table
    directly above it, no preamble before the point.

    **Be concise in everything you write. Comments, code, and replies. Every screen, every
    file, every answer, always.** This is the general rule, not a note about one screen — it
    is repeated here because it kept being applied narrowly.

    - **Comments.** One or two lines. Name the reason and the rejected alternative; do not
      restage the argument. Until 2026-08-13 this rule exempted comments outright — "those
      should stay full" — and the exemption was read as licence for twelve-line comments on
      one-line changes, re-deriving measurements already written down in `docs/`. The
      exemption is gone. What it protected is not: **a comment still carries the *why*,
      including what was rejected.** Length changed, substance did not. Detail belongs in the
      handoff, and there is always a handoff.
    - **Code.** The smallest change that meets the acceptance criterion. No parameter added
      "while we are here", no abstraction for a second caller that does not exist, no helper
      wrapping a one-line call.
    - **Replies.** No restating what just happened, no summary of a table directly above,
      no preamble before the point.

    The test in all three cases is the same: would this line survive being deleted? If the
    answer is yes, delete it.

27. **Never use `runTest` or `advanceUntilIdle()` on `WorkoutSessionViewModel`.** Its `init`
    starts a date-rollover guard — `while (isActive) { delay(until midnight); refreshToday() }`
    — which is correct in production and fatal under a virtual clock: it never completes and
    reschedules itself forever. `advanceUntilIdle()` walks into it, and `runTest` walks into it
    on its own when it drains the scheduler after the body ends, so removing the explicit call
    is not enough.

    The failure has no diagnostic value whatsoever: the run hangs with no assertion, no output
    and no stack trace, and the Gradle worker eventually dies with "daemon disappeared". It is
    indistinguishable from a deadlock in the code under test, and that is where the time goes.

    Write these tests the way `WorkoutSessionViewModelTest` and `WorkoutSessionPageTest` do:
    plain non-suspend `@Test` bodies, `UnconfinedTestDispatcher` installed as Main **and** as
    all three injected dispatchers so everything runs eagerly on the test thread, a plain
    `CoroutineScope(testDispatcher)` for `WhileSubscribed` collectors (cancelled in `@After`),
    and `testDispatcher.scheduler.runCurrent()` where something needs draining. `runCurrent`
    runs what is queued at the current instant without moving the clock, so the midnight loop
    stays parked.

    Also: the ViewModel preloads `LocalDate.now()` from its own `init`. Pick a fixed date that
    is deliberately not today, or the test passes or fails on the calendar.

28. **Every number and date formatted for the screen or the export needs an explicit
    `Locale.US`/`Locale.ENGLISH`.** The app's UI is English; `Locale.getDefault()` is the
    *phone's*. On a Danish device that difference turns "116.4" into "116,4", and the two then
    sit in the same view or the same document with nothing to say which is which.

    Three times now, all found late and none by a test:
    - `DateTimeFormatter.ofPattern("d MMM")` printed "11 aug." on a PR card.
    - `"%.2f".format(...)` printed "0,71x BW" beside "152.5".
    - `"%.1f".format(bodyweightKg)` put "Bodyweight: 122,1 kg" into the AI export, two lines
      from "97.5kg×10" — eighteen times in one real report, and that report is read by a
      language model as fact.

    The bare `String.format(...)`/`.format(...)` extension and `DateTimeFormatter.ofPattern(...)`
    are the whole hazard: both take a locale and both silently default. Prefer the shared
    helpers in `ui/components/Formatters.kt`, or a class-local `fmt()` like `AiReportEngine`'s.

    **A test that only asserts `contains("116.4")` does not guard this** — it is green on an
    English CI machine whether or not the bug exists, because the failure *is* the default being
    something else. Wrap the assertion in `Locale.setDefault(Locale.forLanguageTag("da-DK"))`
    with a `finally` that restores it, and assert the comma form is absent. See
    `AiReportEngineTest`.

29. **`formatWeight` is for a weight that came out of the database, not for one you computed.**
    It ends in `v.toString()`, which is exact and correct for a `Double` read from a column —
    112.5 prints "112.5". Hand it anything that has been through a `Float` and it prints the
    float's binary expansion instead: `147.56227f.toDouble()` is `147.56227111816406`, and every
    digit of that reached the screen. It shipped in the analytics session list as
    "147.5622711181 6406", wrapping over three lines in a 60dp column so each row was three rows
    tall — which is how it was noticed at all.

    The hazard is structural, not a slip: chart and domain types here carry `Float`
    (`Session1RMPoint.raw1RM`, `topWeight`, everything Vico plots) while the DB and the log carry
    `Double`, so the widening happens at exactly the boundary where a number goes to the screen.
    Round to the precision the thing actually has before formatting — two decimals for a loaded
    bar, one for an estimate — or use a formatter that specifies its own. `formatWeight` was left
    alone on purpose: its contract is right for its other callers.

30. **Tænd aldrig TalkBack på ejerens telefon.** Forbudt af ejeren 2026-08-14, efter ét forsøg.

    Det blev tændt over adb for at måle om `contentDescription` på Analytics-graferne faktisk blev
    læst op. Det virkede ikke og var dyrt: TalkBack overtager alle gestus, åbnede sin egen
    introduktion oven i appen, opslugte swipene, og navigationen endte på launcheren i stedet for
    på grafen. Enheden blev koblet fra USB midt i oprydningen, så det kunne ikke engang bekræftes
    at den var slået fra igen — ejeren måtte tjekke sin egen telefon.

    Det målbare kan måles uden den: `contentDescription` står i UI-dumpet, og at den er der er hele
    det verificerbare krav. Om skærmlæseren når frem er en påstand man skriver `[UMÅLT]` på.

    Gælder også `touch_exploration_enabled` og alt andet der ændrer hvordan telefonen reagerer på
    berøring. Ejeren bruger ikke skærmlæser, og deres telefon er ikke et testmiljø.

## Working practices

Each of these cost real rework in the 2026-08-07 analytics session (see
`docs/analytics-audit.md`). They are about how to approach the work, not about the code.

13. **Audit an unfamiliar area BEFORE fixing anything in it.** That session fixed symptoms
    one at a time as they were spotted on screenshots, then ran a systematic pass that
    found nineteen more — two of which were half-finished versions of the earlier fixes.
    The same five files were reopened four or five times. An hour of reading first would
    have turned that into a handful of coherent batches. Write the findings down and let
    the user triage; do not start fixing while still discovering.

14. **When unifying two definitions of the same number, enumerate every axis they differ
    on — not just the one that prompted the work.** `highIntensitySets` and
    `HardSetConstants.isHardSet` disagreed about BOTH null RPE and `isAutoGenerated`; only
    the RPE half got fixed, and the commit message claimed they now counted the same
    population. Same shape of miss in `detectStagnation`: the e1RM windows were made
    disjoint and the volume windows in the next line were left overlapping.

15. **Verify the output nobody looks at, not just the one on screen.** Screen changes got
    installed and screenshotted; `AiReportEngine` — 485 lines that hand numbers to a
    language model as fact — got unit tests and was never once run end-to-end. The
    weakest-verified surface turned out to hold the worst findings. If a change affects
    the AI export, generate a real prompt and read it.

16. **A broad "fix it all" is not approval for the design decisions inside it.** Deciding
    how a DELOAD block should affect the verdict changes what the app tells the lifter to
    do with their training. Ask, even mid-batch; "just pick one" is a cheap answer for the
    user to give and an expensive thing to get wrong silently.

17. **Put the screen in front of the USER, not only in front of Claude.** The most valuable
    findings that session came from the user reading a screenshot — a muscle showing `0/8`,
    a `PROGRESSING` headline above a negative 1RM, a chart whose meaning was unclear.
    Claude found the causes; the user found the symptoms. Report screenshots, do not just
    consume them.

18. **With two agents in one working tree, commit with explicit file paths — never `-u` or
    `-A`, not even scoped to a directory.** `git add -u app/src/main/.../data/local/` swept
    the other agent's in-flight `ProgramDao.kt` into the staging area. It was caught by
    reading `git diff --cached --name-status` before committing; make that read a habit.
    Worktrees remove the hazard structurally — see the `.gitignore` note on
    `.claude/worktrees/`.

19. **On a shared branch, EITHER agent's push publishes BOTH agents' commits — so every
    commit must be fit to be public the moment it is made.** Neither agent has to do
    anything for this: `git push ux/fase-1` carries every commit on the branch. On
    2026-08-07 all eleven analytics commits reached `origin` without Claude ever running
    `push`, because the other agent pushed the branch they share. One of them
    (`c20bc0d`) carried "NOT yet verified on device" in its own message.

    The practical rule is therefore about committing, not pushing: **do not commit work
    whose message has to apologise for it.** Verify first, or leave it uncommitted. "I'll
    check it before I push" is not available here — the decision about when work becomes
    public is not yours to make on a branch you share.

    This is not the same hazard as rule 18. That one is about sweeping up the other
    agent's files; this one is about your own files leaving before you meant them to.

19b. **The other agent's branch operations can remove YOUR commit. Read the reflog before
    you retry a rejected push.** On 2026-08-13 a commit was made, the push was rejected as
    non-fast-forward, and by the time it was inspected the commit was gone from the branch
    entirely. The reflog showed why, and it was not ambiguous:

    ```
    HEAD@{2}  reset: moving to HEAD~1     <- branch rolled back
    HEAD@{1}  commit: <my commit>         <- mine landed on top of that
    HEAD@{0}  reset: moving to 43bab4f    <- branch moved again, mine dropped
    ```

    Two resets by the other agent, seconds apart, presumably to clean up their own history.
    Mine happened to be sitting between them.

    Nothing was lost, and the two reasons are worth knowing: the reset was `--mixed`, so the
    content stayed in the working tree as unstaged changes, and the commit object itself was
    still reachable through the reflog. Recovery was to verify the working tree was still
    bit-identical to the lost commit (`git diff <sha> -- <paths>`, empty) and commit the same
    paths again.

    The dangerous part is how ordinary it looks. A rejected push normally means "someone
    pushed first, rebase and retry" — and a retry would have silently produced a commit
    missing nothing, because the content was still in the tree. But if the content had been
    staged rather than modified, or if someone had run a `--hard` reset, the retry would have
    committed nothing at all and the loss would have gone unnoticed. **When a push is
    rejected on this branch, run `git reflog` before anything else**, and check your own
    commit is still where you left it.

19c. **One worktree per agent. Rules 18, 19 and 19b are all the same root cause, and this is
    the only thing that actually removes it.** Explicit pathspecs, reading
    `git diff --cached --name-status`, guarding the index — all of it is timing discipline
    against a race, and on 2026-08-13 every one of those was followed correctly and the
    collision happened anyway, in both directions within the same hour. One working tree has
    **one index and one branch**; nothing an agent does inside it can change that.

    The layout, decided with the owner on 2026-08-13:

    ```
    C:\IronLog\
        repo\                       <- main tree, branch ux/fase-1. Integration + owner.
        analytics\                  <- branch agents/analytics
        program-builder\            <- branch agents/program-builder
        ai-studio\                  <- branch agents/ai-studio
        projekt-visibility-check\   <- branch agents/projekt-visibility-check
    ```

    - **Everything sits under one parent, `C:\IronLog\`.** The main tree is the `repo\`
      sibling, not the parent — a worktree nested *inside* the main tree would show up as
      untracked content in the main repo.
    - **The project moved here on 2026-08-13** from
      `C:\Users\thyge\OneDrive\Skrivebord\123\IronLog`, and both reasons were measured. The
      root path went from 46 characters to 15, which is not cosmetic: the longest artefact
      Gradle writes is a **275-character relative path**, so the old root put real build
      output at **321 characters** against a `MAX_PATH` of 260. It worked only because the
      JDK uses extended-length paths internally — neither `core.longpaths` nor Windows'
      `LongPathsEnabled` is set on this machine, so that was luck rather than configuration.
      Second, it is out of a folder named OneDrive; a worktree sitting in there had been
      syncing **306 MB of `build/`** to the cloud, because a sync client copies what is on
      disk and has never heard of `.gitignore`.
    - One branch per worktree, named `agents/<task-slug>`. This is not a convention you can
      forget: git refuses to check the same branch out twice. It also happens to close
      rule 19 — an agent on its own branch publishes only its own commits when it pushes.
    - **After moving any worktree, run `git worktree repair` from the main tree.** Both sides
      store absolute paths, and both break silently. Moving the main tree breaks all four at
      once.
    - A directory cannot be moved while any process has it as its working directory, and on
      Windows that includes the agent's own shell — `mv` fails with "Device or resource busy"
      or "Permission denied" and names no culprit. Move the *contents* instead; the empty
      shell can be removed later from outside.
    - **Deleting one needs two workarounds, neither obvious** (measured 2026-08-14).
      `git worktree remove` fails with `Filename too long` — git cannot delete Gradle's
      275-character paths under `build/`, the same `MAX_PATH` limit that moved the project here.
      Use an extended-length path instead:
      `Remove-Item -LiteralPath "\\?\C:\IronLog\<name>" -Recurse -Force`, then
      `git worktree prune` and `git branch -D`. That still fails on `classes.jar` while a daemon
      holds it, and **`./gradlew --stop` does not release it** — the holder is the *Kotlin compile
      daemon*, a separate process `--stop` knows nothing about. Find it with
      `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` and kill it. Both daemons respawn
      on the next build, so this costs a cold compile and nothing else.

    **How a new agent learns this: it does not have to be told.** `CLAUDE.md` is a tracked
    file, so it is present in every worktree the moment the worktree is created. Write the
    convention here once and it arrives everywhere. That is also why it must be written
    *here* rather than announced in a session — see "Disk er den eneste hukommelse".

    Two costs to know before creating one:

    - A fresh worktree is ~22 MB of source, but its first `./gradlew assembleDebug` builds a
      **~350 MB `build/`** from cold. Three worktrees is roughly 1.2 GB. Check `df -h /c`
      first; the disk has been at 92-95 % full.
    - Rule 9 still applies *per machine*, not per worktree. Separate build directories remove
      the Kotlin incremental-cache collision, but three concurrent Gradle builds on twelve
      cores still thrash. Three agents is the measured ceiling here, not six.

    Do not move an agent that has uncommitted work into a worktree mid-task. Let it commit
    first — a worktree is for the next task, not a rescue for the current one.

20. **Editing the user's own data through the app's UI is a last resort — price it out
    loud before starting.** On 2026-08-08 lowering ten muscle baselines meant 34 stepper
    presses driven over adb, on a live training database, and it had to be done twice
    because the first save never landed. The user could have done it in ten seconds. The
    code change (`getDefaultTarget`) was the right *durable* fix but was inert for them,
    because saved rows in `muscle_group_targets` override the defaults — which was
    already known from Quads reading 10 against a default of 14.

    So: say which of the three routes applies before touching anything — code default
    (only affects rows that do not exist), a data migration (heavier, and on a real
    training history rarely worth it), or the UI (theirs to do, usually). Do not discover
    halfway through that you picked the expensive one.

21. **`adb shell input tap` does not press Compose steppers, and a write is not saved
    until you have seen it saved.** The `+`/`−` buttons in `MuscleTargetEditorSheet`
    ignore an instant tap entirely; they need a held press
    (`input swipe X Y X Y 120`). Twelve taps that changed nothing looked exactly like
    twelve taps landing on the wrong coordinates, which sent the diagnosis in the wrong
    direction. Worse, `Save All` appeared to work and did not: the values were still the
    old ones when the sheet was reopened much later. **Re-read the value from a fresh
    screenshot after saving**, and never report a device-side change as done on the
    strength of having pressed the button. See [[adb-screenshots]].

22. **A number that moved and cannot be explained is a question for the user, not a
    theory to construct.** Planned Volume went 64 → 63 between two screenshots. Several
    turns went into deriving why, ending in the speculation that a scrolling swipe had
    stepped a cell and altered the user's program. It had not — the user had edited it
    themselves, and said so twice, the second time in capitals. Constructing an
    "I may have damaged your data" theory in public is expensive and alarming, and one
    question would have closed it immediately. Ask early; park it in writing if the
    answer does not come.

23. **A review that quotes your own comments back is not corroboration.** Two AI reviews
    of `BlockType.kt` and `MuscleGroupTarget.kt` praised the reasoning, cited Mujika and
    the 40-60% taper band, and called the cycle mean "genialt designet" — all of which
    had been written into those files' comments an hour earlier. Both then missed the
    thing that mattered, that the multiplier moved the target and not the plan, because
    two files do not show it. Weigh external feedback by what it checked, not by how
    much of it agrees.

24. **Ask why a correct-looking result is correct, not just whether it is.** The
    main-lift exemption originally keyed off "does this slot produce back-offs", which is
    false for every exercise during Intensification week 3, both Peak weeks and Deload.
    It still behaved correctly — but only because a main lift's stored set count is one
    and `scaleAccessorySets` floors at one. Correct by coincidence, and it would have
    broken the first time a main lift carried two programmed sets. The durable signal was
    `progression_preset`, which block changes never rewrite.

25. **Do not use the `commit-commands` plugin's `/commit` or `/commit-push-pr` in this
    repo.** `/commit` loads `git diff HEAD` — everything dirty, staged or not — and asks
    for "a single git commit" with no notion of scoping to particular files. That is
    rule 18's incident as a command. It also ends with "Do not send any other text or
    messages besides these tool calls", which writes the `git diff --cached --name-status`
    check out of the loop entirely.

    `/commit-push-pr` is the same hazard with rule 19's blast radius: a push on a shared
    branch publishes the other agent's commits too.

    Commit by hand here, with explicit paths.

26. **Before you plan a round, look for a skill and read what has already been decided.**
    Two lookups, both cheap, both skipped on the same day:

    - `ls .claude/skills/` — and write down which one you chose **and which you passed
      over**. There are six. On 2026-08-17 four rounds were planned in a row using the two
      skills that happened to be remembered; `ux-review` was never opened, and it is the one
      that would have caught BTB-01's finding — a programme-wide line placed on the
      per-exercise tab — before it was built instead of after.
    - `docs/<område>/owner_decisions.md` for every area the round touches, and **quote the
      entries it bears on**. PR-10's handoff asked for exactly the consolidation a standing
      entry forbade in the words *"Spørg. Ret ikke."* The builder found it; the handoff should
      have.

    Both failures are the same shape as rule 16's, one level up: starting to write before
    reading what exists. The reachability rule in `training-product-review` covers code —
    who *sets* the flag, not only who reads it. This covers decisions.

    **A skill may not be callable even when it is present.** Skills register at session
    start, so an agent in a session that began before a skill changed gets
    `Unknown skill: <name>`. Both agents hit that on 2026-08-17. Read the `SKILL.md` from
    disk and follow it — and say in the report that you did, so a silent fallback is not
    mistaken for the skill having run.

## UX pipeline

Screens are iterated by three roles, each a skill. This section is the authoritative
specification of that workflow; the skills implement it.

| Rolle | Skill |
| --- | --- |
| reviewer | `.claude/skills/ux-review/` |
| builder | `.claude/skills/ui-builder/` |
| qa | `.claude/skills/ux-qa/` |

`/ux-flow` in `.claude/commands/` drives the loop. It runs each role as a generic subagent whose
first action is to invoke that role's skill — the subagent is what gives the cold start the
pipeline depends on.

`.claude/agents/reviewer.md`, `builder.md` and `qa.md` were deleted 2026-08-12. They were a
second copy of these three prompts, and they had drifted: old root paths, the blind-builder rule
that no longer applies, and a header naming a runtime this repo does not use. Same reason
`.opencode/` went — a prompt that exists twice is a prompt that disagrees with itself, and the
copy that gets edited is never the one that is loaded. They are in git history if a role prompt
ever needs recovering.

It is in Danish on purpose. The role prompts are Danish, and the protocol contains literal
tokens an agent has to emit or match verbatim — `Gemt i: <filsti>`, `FIX [id]`, `[UMÅLT]`,
`CANNOT VERIFY`, `Runde X/3`. Translating them would quietly break the handshake.

### Roller

- reviewer (UX-auditor): ENESTE agent der henter screenshots fra enheden.
  Diagnostiserer og specificerer – skriver ALDRIG kode.
  Skriver HANDOFF til docs/<skærmnavn>/handoffs/ OG evidenskravene til
  docs/<skærmnavn>/review-evidence.md.
- builder (implementeringsagent): implementerer ud fra handoff-filen. Må
  LÆSE screenshots og UI-dumps som sekundær kontekst, men aldrig hente nye
  og aldrig ændre dem. Må IKKE skrive review-evidence.md. Skriver kode og
  bekræfter altid med "Gemt i: <filsti>".

  Builderen arbejdede tidligere "blindt", og kontrollen var at en
  builder-rapport med visuelle detaljer der ikke stod i handoffen beviste
  at reglen var brudt. Den kontrol blev opgivet 2026-08-12, fordi den ikke
  eksisterede i praksis: under Claude Code kører begge roller i SAMME
  session, så revieweren har allerede billederne i kontekst når builderen
  begynder. En regel der kun kan overholdes ved at modellen glemmer noget
  den lige har set, er ikke en regel. Prisen er reel og skal kendes:
  handoffen er ikke længere tvunget til at være komplet uden billeder, så
  en spec med huller kan nu se ud til at virke. Revieweren skal skrive som
  om læseren er blind, selv om læseren ikke er det.
- qa (regressions-agent): læser diff + kode + før/efter-screenshots, og
  kører et reelt build mod koden hvor det er muligt (ikke kun statisk
  læsning). Skriver ALDRIG kode. Rapporterer kun; builder retter via
  FIX [id].

### Fil-konventioner

**Stien udledes af SKÆRMEN, aldrig af agenten.** Alt om én skærm – handoff,
evidens, dumps, screenshots, logs – ligger i `docs/<skærmnavn>/`, hvor
`<skærmnavn>` er lowercase kebab-case: `analytics`, `logging`,
`program-builder`, `program-list`. En agent der lægger sit arbejde i en mappe
opkaldt efter sig selv, splitter én skærms historik over lige så mange mapper
som der er roller, og den næste agent finder kun sin egen tredjedel.

Under `docs/<skærmnavn>/`:

- `handoffs/<skærmnavn>-handoff.md` = autoritativ UX-spec, ALTID den
  nuværende/levende version (reviewer skriver, builder og qa læser). Øverst
  står `<!-- version: N -->`.
- `handoffs/history/<skærmnavn>-handoff-v<n>.md` = snapshot af tidligere
  versioner, taget af reviewer lige før hver overskrivning. Kun til
  audit/historik – ingen agent læser herfra som aktiv spec.
- `screenshots/<skærm>-<tilstand>-foer.png` og `-efter-<fase>.png` = ét
  billede pr. tilstand, navngivet. Ikke ét `live_device.png` der overskrives:
  en skærm med faner og scroll er flere tilstande, og en handoff der skal
  kunne læses igen om en måned har brug for dem alle ved navn.
- `dump-<tilstand>.xml` = UI-hierarki, ét pr. tilstand, samme navngivning.
- `review-evidence.md` = hvilke screenshots der kræves efter implementering.
  **Reviewer ejer filen.** Builder må læse den, aldrig skrive den – en
  implementeringsagent der definerer sit eget acceptbevis er ikke en kontrol.
- `implementation_log.md` og `owner_decisions.md` = builderens. Én post pr.
  behandlet ID, også for dem der fravælges.
- `qa-report.md` = qa's dom pr. runde, appendet, aldrig overskrevet. En tidligere
  rundes dom er den bedste forklaring på hvorfor et ID blev åbnet.

Uden for skærmmapperne:

- docs/baseline.md = antal unit-tests og andre tal agenter skal kunne slå
  op frem for at huske. Opdateres af den agent der ændrer tallet.

**Alle skærmmapper følger nu formen.** To af dem — `program-builder` og
`program-list` — lå indtil 2026-08-13 under `docs/screens/`. De blev liggende et
døgn af én grund: de er den anden agents, og at flytte en anden agents committede
filer er regel 18's hazard i en anden forklædning. De blev flyttet på ejerens
udtrykkelige anmodning, ikke på eget initiativ. Det er stadig den rigtige rækkefølge
— spørg først.

Flytningen kostede desuden en lektie værd at kende, hvis en mappe skal omdøbes igen:
`core.ignorecase` er `true` på denne maskine, så en omdøbning der kun ændrer
STORE/små bogstaver (`docs/AI-studio` → `docs/ai-studio`) hverken fejler eller
virker — den bliver stille ignoreret. Den skal gennem et mellemnavn i to trin, og
`git commit --only -- <sti>` kan ikke bruges til den slags, fordi de to
stavemåder opløser til hinanden og commit'en så kun tager indholdsændringerne med.
Commit index'et direkte, med en vagt der tjekker at det ikke indeholder fremmede
filer.

### Loop (maks. 3 runder)

1. reviewer: hent AL evidens i én runde -> ANALYSÉR -> HANDOFF gemmes i
   docs/<skærmnavn>/handoffs/
2. builder: PLAN -> BRUGEREN GODKENDER -> IMPLEMENT ("Gemt i:"-bekræftelse)
3. qa: evidensporten mod review-evidence.md FØRST, derefter QA på diff + kode + før/efter
4. reviewer: REVIEW på ny efter-evidens (screenshot eller golden) -> nummereret forskelsliste
5. Ikke-tom liste: builder FIX -> gentag fra trin 3. Tom liste = færdig.

### Selvverifikation (gælder altid)

- reviewer og qa læser kode FRA DISK – aldrig fra chat-historik.
- Ingen kode før brugerens eksplicitte godkendelse af PLAN.
- Orchestrator rapporterer mellem runder: "Runde X/3 – N forskelle tilbage".

### Disk er den eneste hukommelse

Hver agent starter uden samtalens kontekst. Alt der kun er sagt, findes
ikke.

- **Intet parkeres mundtligt.** Et ID, en udsættelse, en afgørelse eller en
  ændret prioritet skrives til skærmens handoff-fil i samme tur den træffes.
  Et parkeret ID uden disk-spor eksisterer ikke for den næste agent.
- **Tal slås op, ikke huskes.** Test-baselines og lignende læses fra
  docs/baseline.md eller tælles i kilden. En agent der får et tal udleveret
  i sin prompt skal verificere det og sige til hvis det er forældet.

### Målinger

- En påstand om kontrast, afstand eller størrelse er kun gyldig hvis den er
  MÅLT – mod design-tokens i koden eller i pixels på et screenshot.
  Værktøjet er `ui-measure`-skillen; brug den frem for at skrive et
  engangs-script per runde.
- Skrives et HANDOFF uden adgang til kode, markeres hver måleafhængig
  påstand `[UMÅLT]`. Builder må afvise et `[UMÅLT]` ID med sin egen måling,
  og reviewer skal da rette specen frem for at forsvare den.
- Squint-test måles som arealmiddel over elementets fodaftryk, aldrig som
  et enkelt punkt. Et punkt rammer let en tekst i det ene element og en
  flade i det andet.
- Kontrast-AC'er på skærme med både lyst og mørkt tema verificeres i
  BEGGE. Fejl der kun findes i ét tema er set flere gange.

### Evidens

- Reviewer angiver i docs/<skærmnavn>/review-evidence.md de EKSAKTE filnavne der kræves,
  efter navnekonventionen ovenfor.
- **qa tjekker selv at hver fil findes, i sit eget træ, som første handling.** Mangler
  en, kan dens ID ikke lukkes – en runde der lukker med CANNOT VERIFY er ikke lukket.
  Ejerens afgørelse 2026-08-19. Indtil da lå porten hos orkestratoren, og det var forkert
  af to grunde: qa læser i forvejen den samme fil og den samme kode fra disk i det træ
  arbejdet ligger i, så porten var en ekstra læsning af samme liste; og orkestratoren står
  uden for worktreet og ville gate på et træ, den ikke ejer.
- **Efter-evidensen behøver ikke være et screenshot.** Kan runden ikke hente nye
  optagelser – enheden er ejerens og ikke altid fri – navngiver review-evidence.md
  Roborazzi-goldens og testnavne i stedet. En golden er deterministisk og bliver stående
  som regressionsværn; et screenshot forsvinder med sessionen.
- Et acceptkriterium der kræver flere ankre eller tilstande kræver ét
  screenshot per anker. Ét billede har gentagne gange skjult netop det
  symptom kriteriet var skrevet for at fange.

### Running it under Claude Code

**Nothing enforces the role boundaries.** `tools:` frontmatter controls which *tools* a role
has, not which paths it may touch. Every boundary in this section is an instruction in a
prompt and nothing more.

The blind-builder rule was the one that depended on enforcement, and it is gone (see
"Roller"). What survives without it is the part that never needed a harness: **the reviewer
does not write code, and the builder does not write `review-evidence.md`.** Those hold
because they are about who produces which artefact, not about who avoids reading which
file — and an artefact in the wrong hand is visible in the diff.

The remaining exposure is worth naming: with both roles in one session, the builder can
silently paper over a gap in the spec using something only the screenshot said. It happened
on 2026-08-12 and is written up in `docs/analytics/owner_decisions.md`. The mitigation is
the log — a builder that records "the handoff did not say X, I read it off the capture"
leaves the spec's hole visible instead of closing it invisibly.

Agents, commands and skills are registered at **session start**. Adding, deleting or
restoring these files mid-session may not re-register them; assume a restart is needed.
Keep `.claude/` tracked on `main` so a branch switch cannot delete it out from under a
running session — which has already happened once.

**Two files were removed on 2026-08-10, both duplicates of what you are reading:**

- `.opencode/` held a second copy of the three agent prompts and the `/ux-flow` command.
  The prompt bodies were verified identical to `.claude/agents/*` (one diff hunk each,
  covering only frontmatter), and `.claude/commands/ux-flow.md` covered every control point
  of the OpenCode command and more. Two copies of one prompt is a standing invitation to
  edit the one that is not loaded.
- `AGENTS.md` held this specification, pulled in by an at-sign import on its own line. The
  split existed so OpenCode and Claude Code could run from one description instead of two
  that drift; with one tool left, it was one file too many. If a tool that reads that
  filename natively is ever added, recreate it as a pointer to this section rather than as
  a second copy — a spec that exists twice is a spec that disagrees with itself.

Both are in git history.
