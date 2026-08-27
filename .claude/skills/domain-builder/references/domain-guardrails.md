# Domæne- og Backend-guardrails — IronLog

Dette dokument samler de uomgængelige regler, anti-patterns og erfaringer for backend-, domæne-
og datalagsarbejde i IronLog.

---

## 1. Coroutines, Dispatchers og Flow-pipelines

### Dispatcher Injection
- **Regel:** Hardcode ALDRIG `Dispatchers.IO` eller `Dispatchers.Default` i repositories eller ViewModels.
- **Hvorfor:** Hvis en dispatcher er hardcoded, kan en test ikke kontrollere den virtuelle tid eller serialisere execution.
- **Mønster:** Injektér dispatchers via Hilt:
  ```kotlin
  @Inject constructor(
      @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
      @Named("default_dispatcher") private val defaultDispatcher: CoroutineDispatcher
  )
  ```
- **I tests:** Del præcis ÉN instans af `UnconfinedTestDispatcher` på tværs af `MainDispatcherRule`, de injicerede dispatchers og `runTest` (regel 5). Forskellige instanser resulterer i stale StateFlow værdier og tests der hænger.

### StateFlow & WhileSubscribed
- ViewModels der eksponerer `stateIn(SharingStarted.WhileSubscribed(5000), ...)` starter ikke upstream flows før der er en aktiv subscriber.
- **I tests:** Start en lytter i testens baggrundsscope før assertion:
  ```kotlin
  backgroundScope.launch { viewModel.uiState.collect {} }
  ```

### Midnats-løkken i `WorkoutSessionViewModel` (Regel 27)
- `WorkoutSessionViewModel` indeholder en uendelig midnats-overvågningsløkke for automatisk datoskift.
- **Forbud:** Kald ALDRIG `runTest` eller `advanceUntilIdle()` på `WorkoutSessionViewModel`.
- **Konsekvens:** Test-scheduleren forsøger at køre uendelig virtuel tid frem og hænger JVM'en ("daemon disappeared" uden stack trace).
- **Løsning:** Skriv tests for denne VM som almindelige ikke-suspend `@Test`-funktioner, og brug `testDispatcher.scheduler.runCurrent()` til at afvikle udestående arbejde.

---

## 2. Room Database og Migrationer

### Katastrofen 2026-08-12 og forbuddet mod instrumenterede tests
- **Hård regel:** Kør ALDRIG `connectedAndroidTest` eller `connectedDebugAndroidTest` (regel 3b).
- **Årsag:** Android Gradle Plugin (AGP) installerer app-APK og instrumenterings-APK, kører testene, og **afinstallerer begge igen**. Afinstallationen sletter hele appens private datamappe (`/data/data/com.example.mymenuapp/databases/`). Den 2026-08-12 blev 7.799 sæt og 463 sessioner tilbage til 2024-07-30 udslettet under en test af `MIGRATION_36_37`. Data blev kun reddet pga. en manuel backup taget ni minutter forinden.
- **Sikker migration:** Hvis en migration skal verificeres, gøres det mod en rå SQLite-fil via Python-scripting eller i en isoleret emulator uden brugerdata.

### Ingen Destructive Migration
- `AppDatabase` har bevidst **IKKE** `fallbackToDestructiveMigration()`.
- En fejl i en migration eller et manglende migrationsled fører til et SQLite/Room crash ved opstart, frem for at slette brugerens livsværk.
- Enhver ændring af `@Entity` kræver:
  1. Oprettelse af `MIGRATION_X_Y` i `app/src/main/java/com/example/mymenuapp/data/local/migrations/`.
  2. Registrering i `AppDatabase.ALL_MIGRATIONS`.
  3. Opdatering af `AppDatabase.version = Y`.
  4. Validering af genereret Room-skema i `app/schemas/`.

### MockK af `db.withTransaction`
- `RoomDatabase.withTransaction` er en Kotlin extension-funktion, ikke en medlemsmetode.
- **Mønster:**
  ```kotlin
  mockkStatic("androidx.room.RoomDatabaseKt")
  coEvery { db.withTransaction<Any?>(any()) } coAnswers {
      // Receiveren er JVM argument 0; lambda-blokken er argument 1
      secondArg<suspend () -> Any?>().invoke()
  }
  ```

---

## 3. Test-falsifikation og Test-disciplin

### En test der ikke kan fejle, er værdiløs
- Skriv altid tests med specifikke numeriske forventninger frem for vage assertions.
- **Undgå tautologier:** Assert ALDRIG på fixturen selv (f.eks. `assertEquals(input.weight, output.weight)` hvor output bare er et uændret ekko af input uden logisk transformation).
- **Falsificér aktivt:** Når du har skrevet en ny test for en beregningsmotor:
  - Flip en operator midlertidigt i tankerne (eller i koden) fra `<` til `>=` eller ændr en konstant.
  - Verificér at testen faktisk ville fange fejlen og blive rød.

### Test kanterne (Boundary Testing)
- Test altid grænseværdier:
  - 0-input (0 kg, 0 reps, 0 sæt).
  - Negative værdier (håndteres defensivt eller med guard).
  - Clamp-grænser (f.eks. `EffectiveWeeklyTarget` ved 2 og 36).
  - Bånd-ender (f.eks. `VolumeTolerance` 80% og 120%).
  - Nullable felter (`rpe == null` skal overleve som "umålt", ikke antages som 0.0 eller target).

---

## 4. Deterministisk output & Formatering

### Locale.US på alle tal og datoer (Regel 28)
- Android-enheder i Danmark kører med dansk locale (`da-DK`), hvor decimalseparator er komma (`,`).
- Hvis tal formateres uden eksplicit `Locale.US`:
  - `String.format("%.1f", 116.4)` giver `"116,4"`.
  - Dette ødelægger JSON-serialisering, AI-prompts, regex-matching og test-assertions.
- **Regel:** Brug altid de fælles formateringsfunktioner i `Formatters.kt` (`formatWeight`, `formatRpe`, `fmtInc`) eller angiv eksplicit `Locale.US` i `String.format(...)`.
