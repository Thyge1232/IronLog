---
name: testing
description: Skriv eller ret tests for IronLog-kode (domain, repository, ViewModel, Compose UI, Roborazzi-screenshot) og fejlsøg røde eller hængende tests. Brug når nye tests skal skrives, tests skal følge en produktionsændring, eller en test opfører sig underligt.
---

# Testing (IronLog, Builder)

Du skriver tests i dit eget worktree ud fra én brief. Grundregler (kommentarer, commits, ingen Gradle i builders) står i `AGENTS.md` §4; fællesblok i `docs/arkitektur/SKABELONER.md` §1b. Compose UI-tests: læs også `compose-ui-testing-patterns`; ved modstrid vinder denne skill og `AGENTS.md`.

## 1. Lag og mønster

| Lag | Værktøj | Referenceklasse (`references/test-patterns.md`) |
|---|---|---|
| `domain/` | plain JUnit4 (`org.junit.Assert.*`) | `ProgressionEngineTest`, `BlockTypeTest` |
| Repository | MockK + `mockkStatic("androidx.room.RoomDatabaseKt")` + `@After unmockkStatic` | `LoggingRepositoryTest:52-67` |
| ViewModel | `MainDispatcherRule` + én delt `UnconfinedTestDispatcher` + `Turbine` | `WorkoutSessionPageTest` (`FakeWorkoutPageLoader`, `settle()`) |
| Compose UI | Compose-test + Robolectric | `MuscleTargetEditorSheetTest` |
| Pixler | Roborazzi `captureRoboImage` | `*ScreenshotTest` |

Stub hver `Flow`, som ViewModellens `init{}` kollekterer — en manglende stub fejler en *anden* testklasse (`UncaughtExceptionsBeforeTest`).

## 2. En test skal kunne fejle

- Assert den faktiske værdi, aldrig fixturen selv. Ingen tautologier eller `any()` på det argument, testen handler om.
- Sæt den tilstand, reglen læser (fx `currentPageDate` for en test af aktuel side).
- Skriv i `Konfidens` hvilken produktionslinje, vendt, gør testen rød.
- Formaterede tal: sæt default-locale til `da-DK` i `try/finally` og assert at komma-formen ikke optræder (`AGENTS.md` §4).
- Ændr aldrig produktionskode blot for at få en test grøn; afslører testen en uafklaret produktbeslutning, skriv det under `Usikkerheder`.
- Android-stubs (`isReturnDefaultValues = true`, `app/build.gradle.kts:74`): getters på fx `Intent` returnerer `null` i JVM-tests; verificér setteren med `mockkConstructor` + `unmockkConstructor` i `finally`.
- Multi-pane (`>= 720.dp`) & sealed state: i 2-pane optræder samme øvelsesnavn ofte i begge panes (fx `ProgramBuilder` + indlejret `VolumeCockpit`), så `onNodeWithText` fejler ved >1 match — scope under pane-`testTag` eller brug `onAllNodesWithText(...).onFirst()`. Deklarér `mutableStateOf<SealedParent>(SubObject)` med eksplicit supertypetype, når variablen reassignes til andre subtyper.

## 3. Goldens og testtal

Goldens re-recordes kun af koordinatoren efter `golden-godkendelse`; en ny screenshot-test skrives på grenen og nævnes i `Løsning`. Testtal ejes af `printTestCount` og `docs/baseline.md`.

## 4. Fejlfinding

Symptom → årsag → løsning: `references/troubleshooting.md` (kryds-fil-fejl, hængende suite, "found but not displayed", komma-former).

## 5. Aflevering

Svar efter `docs/arkitektur/SKABELONER.md` §2; kompilering og testkørsel er `[UMÅLT]`.
