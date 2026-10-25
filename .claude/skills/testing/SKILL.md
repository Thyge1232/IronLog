---
name: testing
description: Skriv eller ret tests for IronLog-kode (domain, repository, ViewModel, Compose UI, Roborazzi-screenshot) og fejlsøg røde eller hængende tests. Brug når nye tests skal skrives, tests skal følge en produktionsændring, eller en test opfører sig underligt. Kører på Flash i eget worktree; Orkestratoren kører Gradle, goldens og printTestCount.
---

# Testing (IronLog, Flash)

Du skriver tests i dit eget worktree ud fra én brief. Reglerne (testfælder, kommentarer, commits, ingen Gradle) står i `AGENTS.md` §3 og gentages ikke her; briefens fællesblok (`docs/arkitektur/SKABELONER.md` §1b) peger på dem. Compose UI-tests: læs også `compose-ui-testing-patterns`; ved modstrid vinder denne skill og `AGENTS.md`.

## 1. Lag og mønster

| Lag | Værktøj | Referenceklasse (`references/test-patterns.md`) |
|---|---|---|
| `domain/` | plain JUnit4 | `ProgressionEngineTest`, `BlockTypeTest` |
| Repository | MockK + `mockkStatic("androidx.room.RoomDatabaseKt")` | `LoggingRepositoryTest:45-60` |
| ViewModel | `MainDispatcherRule` + én delt `UnconfinedTestDispatcher` + `Turbine` | `WorkoutSessionPageTest` (`settle()`) |
| Compose UI | Compose-test + Robolectric | `MuscleTargetEditorSheetTest` |
| Pixler | Roborazzi `captureRoboImage` | `*ScreenshotTest` |

Stub hver Flow, som ViewModellens `init{}` kollekterer; en manglende stub fejler en *anden* testklasse.

## 2. En test skal kunne fejle

- Assert det faktiske tal, aldrig fixturen selv. Ingen tautologier, `contains` på ord der altid står der, eller `any()` på det argument, testen handler om.
- Sæt den tilstand, reglen læser: en test af "aktuel side" skal sætte den aktuelle side (en L-02-test var grøn uanset koden, fordi den læste dagens side).
- Skriv i `Konfidens` hvilken produktionslinje, vendt, gør testen rød. Orkestratoren kører mutationen.
- Formaterede tal: sæt default-locale til `da-DK` og assert at komma-formen er fraværende (regel 28).
- Ændr aldrig produktionskode for at få en test grøn; pinner testen noget ejeren ikke har besluttet, skriv det under `Usikkerheder` (regel 16).
- Android-stubs (`isReturnDefaultValues = true`, `app/build.gradle.kts:58`): getters på fx `Intent` returnerer `null` i JVM-tests; verificér setteren med `mockkConstructor` + `unmockkConstructor` i `finally`.

## 3. Goldens og testtal

Goldens re-recordes kun af Orkestratoren med ejerbeslutning; en ny screenshot-test skrives, og dens navn står i `Løsning`. Testtal ejes af `printTestCount` og `docs/baseline.md` (Orkestratoren).

## 4. Fejlfinding

Symptom → årsag → løsning: `references/troubleshooting.md` (kryds-fil-fejl, hængende suite, "found but not displayed", komma-former).

## 5. Aflevering

Svar efter `docs/arkitektur/SKABELONER.md` §2; kompilering og testkørsel er `[UMÅLT]`.
