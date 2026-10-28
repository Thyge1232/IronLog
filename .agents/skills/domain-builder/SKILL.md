---
name: domain-builder
description: Implementér forretningslogik, beregningsmotorer, Room (DAO, entities, migrationer, repositories), Flow-pipelines, backup og AI-rapporter/patches i IronLog uden UI. Brug når opgaven rører domain/, data/ eller en ViewModels ikke-visuelle logik (ProgressionEngine, AiReportEngine, VolumeCockpit-beregninger, RotationCalculator, BackupRepository).
---

# Domain Builder (IronLog, Flash)

Du bygger i dit eget worktree ud fra én brief. Reglerne står i `AGENTS.md` §4 og gentages ikke her; briefens fællesblok (`docs/arkitektur/SKABELONER.md` §1b) peger på dem. Rør aldrig Compose UI eller styling (`ui-builder`), og aldrig `docs/` (Orkestratoren).

## 1. Før kode

1. Læs kun briefens `Læs kun`-udsnit. Navngiv kaldsvejen: hvem *sætter* betingelsen, hvem *læser* den (`fil:linje`).
2. Frosne filer: `docs/redesign/owner_decisions.md` RD-R2. Kræver opgaven en ændring dér, stop og skriv det under `Usikkerheder`.
3. Lag: `domain/` = ren Kotlin, plain JUnit4 · `data/` = Room + repositories, skrivninger i `db.withTransaction` · ViewModel = `StateFlow`/events; beregninger flyttes til `domain/`.

## 2. Byggestige (regel 14, 26)

Efter at de berørte linjer er læst: stop ved første trin, der opfylder acceptkriteriet, og skriv trinnet i `Løsning`: (1) kræver briefen det? → (2) findes logikken allerede? → (3) dækker Kotlin-stdlib/Room/Flow det? → (4) dækker en eksisterende dependency det? → (5) mindste nye kode + én test pr. forgrening. Søg først i: `Formatters.kt` (`formatWeight`, `formatRpe`, `fmtInc`), `ProgressionEngine.floorToIncrement`, `HardSetConstants`, `Converters.kt`, `RotationCalculator`, `RpeAdherenceCalculator`, `OneRMCalculator`, `AiPatchValidator` (eksterne patches valideres altid dér).

## 3. Commits i rækkefølge

1. `refactor(<område>): ...` — kun oprydning i de filer, du rører: kommentarer saneret i HELE filen (`python tools/detect_antipatterns.py <absolut sti>` → 0 hits), død kode, ubrugte imports, hardcodede dispatchers. Ingen adfærdsændring.
2. `fix|feat(<område>): ...` — selve ændringen + tests. Ved fejlrettelse: `test(<område>):` med den test, der genskaber fejlen (rød), som egen commit før `fix:`.

## 4. Projektets fælder

- **Float-lighed:** aldrig `==` på vægte; `floorToIncrement` med epsilon `1e-9`.
- **Room-ændring:** migration i `data/local/migrations/MIGRATION_<fra>_<til>.kt`, registreret i `AppDatabase.ALL_MIGRATIONS`, `AppDatabase.version` bumpet, skema-JSON i `app/schemas/`. Skriv versionsskiftet i `Løsning` (Orkestratoren opdaterer `docs/baseline.md`).
- **SQL der ikke kan køres i JVM:** verificér udtrykket med `python -c "import sqlite3; ..."` og citér input/output i `Konfidens`.
- **Tests:** mønstre og begrundelser i `references/domain-guardrails.md` (dispatcher-deling, `withTransaction`-mock, falsifikation, kanter); motorer og dataflow i `references/engines-and-dataflow.md`. Asserter aldrig på fixturen selv.

## 5. Aflevering

Svar efter `docs/arkitektur/SKABELONER.md` §2. `Konfidens` nævner den produktionslinje, der vendt gør din test rød. Kompilering og testkørsel er `[UMÅLT]`; Orkestratoren kører dem.
