---
name: domain-builder
description: Implementér forretningslogik, beregningsmotorer, Room (DAO, entities, migrationer, repositories), Flow-pipelines, backup og AI-rapporter/patches i IronLog uden UI. Brug når opgaven rører domain/, data/, services/ eller en ViewModels ikke-visuelle logik.
---

# Domain Builder (IronLog, Builder)

Du bygger i dit eget isolerede worktree ud fra én brief. Reglerne står i `AGENTS.md` §4; briefens fællesblok (`docs/arkitektur/SKABELONER.md` §1b) peger på dem. Rør aldrig Compose UI eller styling (`ui-builder`), aldrig `docs/` (Koordinatoren), og kør aldrig `./gradlew`.

## 1. Før kode

1. Navngiv kaldsvejen fra skærmen ned til datakilden (`fil:linje`).
2. **Frosne filer:** `docs/redesign/owner_decisions.md` **RD-R2**. Kræver opgaven en ændring dér uden eksplicit undtagelse i briefen, stop og skriv det under `Usikkerheder`.
3. **Lag:** `domain/` = ren Kotlin, plain JUnit4 · `data/` = Room + repositories (multi-step skrivninger i `db.withTransaction`) · ViewModel = `StateFlow`/events (tunge beregninger hører i `domain/` på `defaultDispatcher`).

## 2. Byggestige & eksisterende SSOT-motorer

Stop ved første trin der opfylder kravet: (1) kræver briefen det? → (2) findes logikken allerede? → (3) Kotlin-stdlib/Room/Flow? → (4) eksisterende dependency? → (5) mindste nye kode + test pr. forgrening.
Genbrug først: `Formatters.kt` (`formatWeight` kun til DB-`Double`, `formatComputedKg` til beregnede kg, `formatRpe`, `fmtInc`), `ProgressionEngine.floorToIncrement`, `ProgressionStrategyParser`, `HardSetConstants`, `OneRMCalculator`, `ActualRepPrCalculator`, `PrCalculator`, `RotationCalculator`, `RpeAdherenceCalculator`, `Converters.kt`, `AiPatchValidator`.

## 3. Commits i rækkefølge

1. `refactor(<område>): ...` — evt. ren oprydning i berørte filer (`python tools/detect_antipatterns.py <stier>` → 0 hits).
2. `fix|feat(<område>): ...` — ændringen + unit-tests (ved bugfix gerne med reproducerende test).

## 4. Projektets domænefælder

- **Float-lighed:** aldrig `==` på vægte; brug `floorToIncrement` med epsilon `1e-9` og `.isFinite()`-guards på beregnings-input.
- **Coroutines:** genkast altid `CancellationException` i `catch (e: Exception)`. Injicér dispatchers og `TimeSource` (`wallClockMs` til persistering, `elapsedRealtimeMs` til nedtælling).
- **Room-migrationer:** registrér i `AppDatabase.ALL_MIGRATIONS`, bump `AppDatabase.version`, opdatér skema-JSON i `app/schemas/` (bemærk eksisterende samlefiler som `Migration_39_40.kt` — nye migrationer skrives som `MIGRATION_<fra>_<til>.kt`).
- **SQL-verifikation uden Gradle:** test komplekse SQLite-udtryk med `python -c "import sqlite3; ..."` og citér resultatet i `Konfidens`.
- **Referencer:** guardrails i `references/domain-guardrails.md`; motorer og dataflow i `references/engines-and-dataflow.md`.

## 5. Aflevering

Svar efter `docs/arkitektur/SKABELONER.md` §2. `Konfidens` nævner den produktionslinje, der vendt gør din test rød. Kompilering og testkørsel er `[UMÅLT]`.
