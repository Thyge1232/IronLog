# Redesign — implementation_log (Samlede åbne punkter)

Alle lukkede runder, planer, reviews og lukkede kandidater er arkiveret i `docs/arkiv/2026-10-31/` (se `docs/arkiv/2026-10-31/README.md`). Dette dokument samler **alle åbne punkter og kandidater** ét sted.

## 1. Åbne punkter — Telefon & Ejer-godkendelse

- [ÅBEN — afventer ejerens telefon-godkendelse] **Golden-sweep og `[AUTO-BESLUTTET]`-poster fra R7+R8+K3 + dagens telefontilpasninger (#28/#71/#106/#107):** 327 goldens (165 tilstande) i `app/src/test/screenshots/` (manifest `docs/redesign/golden-manifest-2026-10-31-r78.json`) samt beslutninger i `docs/redesign/owner_decisions.md`.
- [ÅBEN — telefon-verifikation, #92d] **Hviletimer-notifikationens intent-extras (`Go:`-linjen):** `WorkoutSessionViewModel.kt:313-333` sender øvelse, sætnummer, vægt, reps og RPE til `WorkoutTimerService`; verificeres visuelt på fysisk telefon ved udløb af hviletimer.
- [LUKKET 2026-10-31 — falsk præmis: kortet talte kun all-time rekorder; nu "Best this period" med PR-mærke kun på rekorder, #112] **Progress 6M `PersonalRecordsCard` vs. e1RM-delta:** 6M viste `"No PRs recorded in period"` mens en øvelse havde positiv e1RM-delta (`PrCalculator.periodBests`).
- [ÅBEN — afventer ejerens ord (#36/#75/#83)] **Endelig fletning `redesign` → `main`:** udføres først når ejeren godkender telefon-testen og beder om fletning til `main`.

## 2. Åbne kode-kandidater (lav prioritet / fremtidige forbedringer)

- [LUKKET 2026-11-01 — `e3366391` (IMPL-01/CACHE-01: `firstResume` gemmes i `rememberSaveable` i `WorkoutCalendarScreen.kt:118`, så tilbage-navigation fra Edit exercise kalder `onResume()` → `clearTemplates()`)] **EJER-FUND 2026-11-01 (Log / maskine-startvægt):** Sættes en startvægt på en maskine med "Update existing", vises den nye værdi først efter genstart af appen. Kaldsvej bekræftet i kode (ikke reproduceret på telefon): plade-linjen (`ExerciseGridCard.kt:178-181`) læser `template.startingWeightKg` fra `PageSupportCaches.templates` (`WorkoutPageLoader.kt:121,185`); gem skriver kun til DB (`EditExerciseViewModel.kt:307`), og loggen har ingen observer på `exercises`. Eneste invalidering er `onResume` → `clearTemplates()` (`WorkoutSessionViewModel.kt:597`), men `WorkoutCalendarScreen.kt:118-125` sluger første `ON_RESUME` efter hver ny komposition (`firstResume = true` i `DisposableEffect`), og Log → Edit exercise → tilbage komponerer skærmen på ny, mens VM'en (back-stack-scopet, `IronLogScaffold.kt:114`) og cachen overlever. Kun app-baggrund→forgrund eller genstart rydder den.
- [LUKKET 2026-11-01 — `PeriodizationPanel.kt` slettet i `5372048a` (#116)] **KANDIDAT (Volume Cockpit / `PeriodizationPanel.kt:77`, peri-cockpit-review):** Panelet bygger en `ProgramPeriodization` med `programId = 0` og tomme strenge kun for at kunne kalde `advanceLabel`. Det er en omvej.
- [LUKKET 2026-11-01 — `8761daa7` (IMPL-02: `blockSyncSummary` og `hiddenMuscles` udledes reaktivt fra `editorProgram` / `editorPeriodization` i `VolumeCockpitScreen.kt`)] **KANDIDAT (Volume Cockpit / `VolumeCockpitScreen.kt:387`, peri-cockpit-review):** `editorHost.blockSyncSummary()` kaldes under komposition og opdaterer sig ikke af sig selv (samme mønster som `hiddenMuscles()`).

- [LUKKET 2026-11-01 — `0f8bf4df` (IMPL-03: `existing.dayType == "REST"` påkrævet i `LoggingRepository.kt:199,435` + test i `LoggingRepositoryTest`)] **KANDIDAT (Log / `LoggingRepository.kt:199-200,437-438`):** En åben session hvor alle øvelser er soft-slettet (`isDeleted = 1`) har 0 aktive øvelser i `getExercisesForWorkoutDirect` og behandles derfor som tom vejningsdag ved skabelon-import/kopi (overskrives uden konflikt-dialog).
- [LUKKET 2026-11-01 — `427856c3` (IMPL-04/TEST-06: testet i `WorkoutTimerServiceLifecycleTest.collectorPath_withoutBeep_maintainsAudioDuckingFor2500ms_andAbandonsFocus`)] **KANDIDAT (Timer-test / `WorkoutTimerService.kt:105-110`):** Collector-stien uden beep (2,5 s audio-ducking) har ingen dedikeret JUnit-test; kun beep-stien måler frigivelse af lydfokus.
- [LUKKET 2026-11-01 — `8761daa7` (IMPL-05: supplier-sheet i `VolumeCockpitScreen.kt` åbnes kun når `state?.week != null`)] **KANDIDAT (Volume Cockpit / `VolumeCockpitScreen.kt:265`):** `state?.week == null` dropper stepper-tryk lydløst (defensiv gren; ikke nåelig i nuværende UI).
- [LUKKET 2026-11-01 — `8761daa7` (IMPL-06/DATA-01: `savingVersion`-guard i `ProgramBuilderViewModel.flushPendingSave` + test i `ProgramBuilderViewModelTest`)] **KANDIDAT (Program Builder / `ProgramBuilderScreen.kt:166`, `ProgramBuilderViewModel.kt:750`):** Tilbage-navigation kalder flush i både `leaveScreen` og `onDispose` (idempotent, men giver én ekstra DB-skrivning).
- [LUKKET 2026-11-01 — `cef214ed` (DATA-08/IMPL-07: `isCustom` bevares i `ExerciseRepository.insertOrUpdateExercise` og `EditExerciseViewModel.updateExistingDuplicate`)] **KANDIDAT (Exercise Editor / `EditExerciseViewModel.kt:288`):** `"Update existing"` ved dublet-navn arver formularens `originalIsCustom`, så en built-in øvelse kan få `isCustom = true` (flaget har 0 læsere i produktionskoden i dag).
- [ÅBEN] **KANDIDAT (AI Coach / `AiExportViewModel.kt:541-552`):** `latestPlannedByDay` laver 2 DB-opslag pr. dag × øvelse ved hver JSON-parse (N+1; kun mærkbart ved meget store programmer).
- [ÅBEN] **KANDIDAT (Backup / `BackupRepository.kt:195-197`):** Fejler fallback-rename efter `target.delete()` under pre-restore-oprydning, slettes den ældste pre-restore-fil (selve restore og DB er urørt).
- [LUKKET 2026-10-31 — ejeren: rekord pr. bloktype på tværs af makrocyklusser er den ønskede betydning, #113] **KANDIDAT (Block PR / `WorkoutDao.kt:685,709`):** `getBlockPRsForExercises` / `getBlockPRForExercise` filtrerer på `pw.blockType = :blockType` på tværs af makrocyklusser.

## 3. Afsluttede runder (arkiveret i `docs/arkiv/`)

| Runde | Dato | Slut-commit / Port | Arkivsti |
|---|---|---|---|
| **Køreplan C1 (T1a–S5) + C2** | 2026-10-24..25 | `cf0e8ce` / `51e3649` · 1112 tests | `docs/arkiv/2026-10-24/`, `docs/arkiv/2026-10-31/implementation_log-historik-2026-10-31.md` |
| **Eksterne reviews bølge 1–7 + Review3/4 + review-kode-1/2** | 2026-10-26..28 | `1550a708` · 1446 → 2148 tests | `docs/arkiv/2026-10-28/`, `docs/arkiv/2026-10-31/fundregister-2026-10-28.md` |
| **R5 + R6 (bølge 1–5 + telefontest)** | 2026-10-29 | `339c9bed` · 2283 tests / 224 suiter, 319 goldens | `docs/arkiv/2026-10-31/verif-r5r6/`, `docs/arkiv/2026-10-31/review5.md`, `review6.md` |
| **R7 + R8 + K3 (bølge 0–4 + state01 + kandidat #1/#11)** | 2026-10-31 | `ad4e0174` · 2492 tests / 242 suiter, Room 41→43, 327 goldens | `docs/arkiv/2026-10-31/verif-r7r8k3/`, `docs/arkiv/2026-10-31/review7.md`, `review8.md`, `review-kode-3.md` |
| **Telefontilpasninger efter R7+R8+K3 (#107)** | 2026-10-31 | `4e88b76a` · 2492 tests / 242 suiter, Room 44, 327 goldens | `docs/redesign/owner_decisions.md` #107 |
