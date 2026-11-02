# Handleplan R7 + R8 + K3 (2026-10-31)

Kilder: `review7.md` (R7, mørkt tema, 57 fund), `review8.md` (R8, lyst tema, 72), `review-kode-3.md` (K3, kode, 57) = **186 fund**. Alle verificeret mod `3af80136` (= HEAD) af 7 Flash-verifikatorer; domme pr. ID i `verif-T1.md`–`verif-T7.md`. Stikprøver af Orkestratoren: K3:DATA-01, K3:BUG-01 (bekræftet), R7:A11Y-002 (falsk præmis bekræftet), #100 læst.

## 1. Status (målt)

| Dom | Antal | Handling |
|---|---|---|
| sandt nu | 144 | løses |
| delvist sandt | 20 | kun den sande del løses (står i registret) |
| ejerkonflikt / DESIGN.md-modstrid | 13 | udgår; DESIGN.md-tekst rettes hvor den er forældet |
| falsk præmis | 7 | udgår |
| golden-artefakt | 1 | udgår (R8:LOGIC-012) |
| `[UMÅLT]` | 1 | måles først (R7:A11Y-001) |
| heraf dubletter | 43 | løses én gang under første ID |

Netto ≈ **120 unikke rettelser**. Testtal: 2283 / 224 suites, 0 røde goldens (`docs/baseline.md`, 2026-10-29). Ingen Gradle kørt i denne session.

**Regressioner:** følgende var meldt løst i R5/R6 men er stadig sande: R5:UX-012-a (K3:BUG-01), R5:UX-027 (K3:BUG-02), R5:UX-026 (K3:STATE-04), R5:UX-022 (R7:LOGIC-013), R5:LOGIC-028 (R7:LOGIC-011). Hvert af dem skal have en test, der fejler på den nuværende kode.

**Udgår (ejer/falsk):** R7:LOGIC-003, R7:LOGIC-004 (#76/#92b-c) · R7:UX-008, R8:LOGIC-006 (#97) · R8:LOGIC-002 (#14/#47/#76) · R8:LOGIC-004 (#98) · R8:LOGIC-019 (#86g) · R7:UX-004, R8:DS-006 (#66/#76) · R7:UI-005, R8:UX-002 (#100) · R7:UX-007, K3:STATE-08, R7:A11Y-002, R7:DS-006, R8:DS-007, R8:DS-002, R8:A11Y-008 (falsk) · R7:UI-012 (centreret + #92e).

**Megafil > 1.000 linjer:** `WorkoutCalendarScreen.kt` 1062 (rørt af A1a, A5, U2) → deles først.

## 2. Bølger og spor

Regel: skrivende spor i samme bølge har disjunkte filer; én port pr. bølge i hovedtræet; frisk reviewer pr. ≤ 800 diff-linjer.

### Bølge 0 — strukturvindue (ren flyt, ingen adfærd)
| Spor | Artefakt | Accept |
|---|---|---|
| S0 [LUKKET 2026-10-31 — 1fca5b0a; 633/391/58 l., port 2283/0 fejl, 0 goldens] | `WorkoutCalendarScreen.kt` → hver ny fil < 800 l. | 0 ændrede goldens; berørte tests uændrede og grønne; `python tools/detect_antipatterns.py` 0 hits |

### Bølge 1 — datatab og state (P0/P1)
| Spor | Fund | Filer (eksklusive) |
|---|---|---|
| A1a Log-skærm | K3:DATA-01, K3:BUG-01=R7:LOGIC-002, K3:STATE-02, K3:CACHE-03, R7:LOGIC-006, K3:PERF-05, R7:LOGIC-016 (backupAge, expandedStates) | `WorkoutSessionScreen.kt`, `WorkoutCalendarScreen*.kt`, `WorkoutSessionComponents.kt`, `MainActivity.kt` |
| A1b Log-repo/DAO | K3:DATA-05, -06, -13, -14, -18, -21 (DB-del), K3:PERF-01, R7:LOGIC-007, K3:STATE-05 (repo), K3:DATA-15 | `LoggingRepository.kt`, `WorkoutDao.kt`, `WorkoutSessionToggle.kt`, `DataSeeder.kt`, `PostSessionFlashScreen.kt:150` (kun survey-init) |
| A1c Log-VM + timer | K3:BUG-02=R7:LOGIC-001, K3:DATA-07, -08, K3:STATE-04, R7:LOGIC-005, K3:CACHE-01, -02, -04, K3:PERF-04, K3:TEST-01 | `WorkoutSessionViewModel.kt`, `WorkoutSessionSets.kt`, `WorkoutSessionExercises.kt`, `WorkoutSetUpdates.kt`, `WorkoutSessionLogic.kt`, `PageSupportCaches.kt`, `WorkoutSessionObservers.kt`, `WorkoutSessionPages.kt`, `TimerManager.kt`, `ScaffoldBars.kt` (kun +30-callback) |
| A2 Builder-VM | K3:DATA-02, -03, -04, K3:BUG-04, -05, K3:STATE-06, R7:UX-006, R7:LOGIC-009=R8:LOGIC-007 | `ProgramBuilderViewModel.kt`, `ProgramBuilderNumpad.kt`, `ProgramBuilderExerciseCard.kt`, `ProgramBuilderScreen.kt` |
| A4 AI-import + backup | K3:DATA-09 (VM-del), K3:DATA-16=R8:LOGIC-009, K3:DATA-17, K3:BUG-03, -06, K3:CACHE-05, R7:LOGIC-015=R8:LOGIC-011, R8:LOGIC-010, -018, -023, K3:STATE-07 (kun backup), K3:SEC-02 | `AiExportViewModel.kt`, `AiPatchParser.kt`, `AiExportScreen.kt`, `AiExportUiState.kt`, `UserPreferencesRepository.kt`, `BackupRepository.kt`, `ZeroIdNormalizer.kt`, `BackupScreen.kt`, `BackupViewModel.kt`, `AndroidManifest.xml` |
| A5 Exercises + Progress | K3:BUG-10, R8:LOGIC-015, R7:LOGIC-010=R8:LOGIC-008, R7:LOGIC-011, R8:LOGIC-014, R7:LOGIC-012 (del 2-3), R7:LOGIC-013 ⊃ R8:LOGIC-001/-005, R7:LOGIC-014=R8:LOGIC-003, R8:LOGIC-020, R7:UX-010, K3:STATE-07 (EditExercise-fejl) | `ExerciseLibraryViewmodel.kt`, `EditExerciseViewModel.kt`, `EditExerciseScreen.kt` (logik), `AnalyticsViewModel.kt`, `ProgressScreen.kt:154-158`, `RelativeStrength.kt`, `AnalyticsDao.kt`, `ExerciseDetail.kt`, `WorkoutCalendarComponents.kt` (EmptyDayCard) |
| A6 Timer-service | K3:SEC-01, R8:LOGIC-017, K3:STATE-01 (timer-genstart) | `WorkoutTimerService.kt` |

Accept for alle spor i bølge 1: hvert fund har en ny eller ændret test, der er **rød på `3af80136` og grøn efter rettelsen** (kontrafaktisk kontrol: revertér rettelsen → præcis den test fejler). Kommando (hovedtræ, én gang): `./gradlew testDebugUnitTest verifyRoborazziDebug printTestCount`. Forventet: `failures=0`, testtal > 2283, 0 ændrede goldens uden manifest.
Risiko: A1b/A1c deler kaldsvejen `WorkoutSessionToggle` → `LoggingRepository`; A1c må ikke røre `WorkoutSessionToggle.kt`. `Flow`-stubs i `init{}` i VM-tests (A1c, A5).

### Bølge 2 — domænekonsistens (én fortolkning af strategi, warmup og rotation)
| Spor | Fund | Filer |
|---|---|---|
| D1 Strategi-afkodning | K3:DATA-10 ⊃ R8:LOGIC-016, K3:DATA-11, K3:DATA-09 (`setsAreLocked`), R8:LOGIC-021, K3:HYG-02 | `ProgressionStrategy*.kt` (ny `parseOrNull`), `PlannedVolumeCalculator.kt`, `AnalyticsRepository.kt`, `AiPatchValidator.kt`, `ProgramBuilderModel.kt`, `AnalyticsCalculator.kt`, `WorkoutPageBuilders.kt`, `AiExportDataLoader.kt` |
| D2 Progression + rapport | R7:LOGIC-008, K3:DATA-12 (del 1-2), K3:DATA-19, R8:LOGIC-022, K3:BUG-07 | `ProgressionEngine.kt`, `WorkoutSessionFinish.kt`, `HardSetConstants.kt`, `AiReportEngine.kt`, `RotationCalculator.kt` |

D1 → D2 i rækkefølge, hvis D2 skal bruge `parseOrNull` (`AiReportEngine.kt:67`). Accept: `grep -rn "decodeFromString<ProgressionStrategy>" app/src/main` = 1 hit (inde i `parseOrNull`); test med legacy-JSON uden `"type"` i alle 6 kaldsveje. Risiko: AI-rapport ændres → **læs en genereret rapport end-to-end** (AGENTS §4 *Domæne*); warmup-filter ændrer volumental → alle akser opstilles før build (`null`-RPE, `isAutoGenerated`, datovindue).

### Bølge 3 — UI, designsystem og a11y
Først: Orkestratoren måler alle fund markeret `måling = j` (≈ 25) med `ui-measure` i begge temaer og ved 1,0/1,3/2,0×. Tal fra reviewene bruges ikke.
| Spor | Fund (hovedgrupper) | Filer |
|---|---|---|
| U0 DS-kerne (først) | R7:DS-004=R8:A11Y-001, K3:BUG-08, R7:DS-003, R7:DS-002, R7:DS-005, R7:DS-008, R8:DS-003 (radier), R8:UI-018 | `ui/theme/Theme.kt`, `IronLogButtons.kt`, `IronLogConfirmDialog.kt`, `IndustrialStepper.kt`, `EmptyStates.kt`, `IronLogRows.kt`, `IronLogTextField.kt` |
| U1 Skal + log-rækker | R7:UI-007=R8:UI-007, R7:UX-001=R8:UX-001, R8:UI-010, R7:DS-001, R7:UI-002=R8:UI-003, R7:UI-003, R7:UI-006, R8:UI-011, R7:A11Y-003 (række), K3:BUG-09 (DateStrip, CustomNumpad) | `IronLogScaffold.kt`, `ScaffoldBars.kt`, `WorkoutSessionScreen.kt`, `WorkoutSetRowComponents.kt`, `ExerciseGridCard.kt`, `DateStrip.kt`, `CustomNumpad.kt` |
| U2 Post-Session | R8:UI-001, R7:UX-003, R8:UI-012, R8:A11Y-005, R7:UX-005 (advance early), R8:UX-006 | `PostSessionFlashScreen.kt`, `PostWorkoutSurveySheet.kt`, `WorkoutCalendarComponents.kt` (PartialDayBanner) |
| U3 Program | R8:UI-004, R7:UI-011, R7:UI-004=R8:UI-013, R7:UI-010 ⊃ R8:UI-014, R8:UI-015, R8:DS-004, R8:UX-003, R7:UX-009 ⊃ R8:LOGIC-013, R8:UX-004 (del), R8:UX-005, K3:STATE-07 (periodiserings-remember) | `ProgramBuilderSheets.kt`, `CustomProgressionBottomSheet.kt`, `MuscleTargetEditorSheet.kt`, `TrainingProgramListScreen.kt`, `Skeleton.kt`, `ProgramBuilderDayTabs.kt` (kun dialog), `ProgramBuilderGridAndSheets.kt`, `VolumeCockpit*.kt`, `LedgerRowView.kt`, `ProgramBuilderAdvanceDialog.kt` |
| U4 Exercises | R7:UI-008=R8:UI-009, R8:UI-006, R8:UI-008, R8:UI-016, R8:DS-010, R8:DS-012, R8:UX-008, R8:A11Y-002, R7:UX-011 + R8:UX-010, R7:UI-009, K3:PERF-06 (bibliotek) | `ExerciseLibrary*.kt`, `GroupedCardItem.kt`, `EditExerciseScreen.kt` (UI), `BrandPickerBottomSheet.kt`, `QuickExercisePickerSheet.kt` |
| U5 Progress | R8:A11Y-007, R8:A11Y-003, R8:DS-009, R8:DS-011 + R7:DS-007, R8:DS-013, R8:UX-009, R8:UI-019, R7:UX-005 (CoachCta) | `ProgressScreen.kt`, `ExerciseDetailSheet.kt`, `KeyLiftPickerSheet.kt`, `LogBodyweightSheet.kt`, `CustomDateRangeSheet.kt`, `ExerciseNotesSheet.kt` |
| U6 AI + Settings | R7:UI-001=R8:UI-002, R7:UX-002, R8:UI-005, R8:UI-020, R8:A11Y-004, R8:A11Y-006, R8:UI-017, R8:DS-014 | `AiExportSections.kt`, `ChipColors.kt`, `AiExportScreen.kt` (layout), `FullPromptSheet.kt`, `AiExportExercisePickerSheet.kt`, `SettingsScreen.kt` |

U0 lander før U1–U6 (de bruger tokens). Accept: hver målt påstand genmålt efter rettelsen med samme kommando; goldens re-optages under #28/#71 med manifest og post i `baseline.md` §3; `verifyDesign` grøn.

### Bølge 4 — tests, docs, hygiejne, skema
| Spor | Fund | Accept |
|---|---|---|
| T1 Fixtures | R7:TEST-001 (del), R7:TEST-002 (5 fixtures), R7:TEST-003 | goldens viser produktionstilstande; manifest |
| T2 Testhuller | K3:TEST-02 (StrengthTrend, DataSeeder, `setsAreLocked`, `+0.25f`-grænse) | mutation i `ProgressionEngine.kt` `+0.25f→+0.50f` giver ≥ 1 rød test |
| T3 Død kode | K3:HYG-01, K3:HYG-03 (flyt backup-filer, `TimeSource.today()`) | grep-citat pr. slettet symbol; 0 hits i `app/src/main` |
| T4 Skema (strukturvindue) | K3:PERF-03 (3 indeks + migration), K3:PERF-02, K3:DATA-20 (`restoreSequence`), K3:DATA-18 (`REPLACE`→`ABORT`) | ny migrationstest grøn; `baseline.md` §2 opdateret |
| T5 Docs | R7:DS-010 (PROJEKTKORT), R8:DS-005, DESIGN.md:283/286/290, R7:DS-009 | `verifyDesign` grøn |

K3:STATE-01 (procesdød i ProgramBuilder/AI/Library) kører efter bølge 1 og 2 som selvstændigt spor, da den rører de samme VM'er som A2/A4/A5.

## 3. Fravalg
- **R8 i release (`isMinifyEnabled = true`, K3:HYG-03 del 1):** kræver proguard-regler for kotlinx-serialization/Room og test af release-build; separat runde efter ejer-ja.
- **Ejerkonflikterne ovenfor** genåbnes ikke; kun forældet DESIGN.md-tekst rettes.
- **R8:DS-001 (1dp kant på sekundære knapper):** modsiger `DESIGN.md:276,309`; måles i bølge 3 og løses kun ved < 3:1 med fladefarve, ikke kant.
- Nye fund undervejs er kandidater i `implementation_log.md`, ikke scope.

## 4. Åbne valg (`[AUTO-BESLUTTET — kræver ejer-review]`, logges i `owner_decisions.md` før bølge 1)
1. **#100 "+ Add day" fast uden for scroll** står ved magt, selvom R7 og R8 begge melder fane 2 klemt til en tom stump ved 1,3×. Orkestratoren måler stumpen i bølge 3 (U3); er fanen < 48dp bred og uden tekst, ændres knappen til en `+`-ikonknap på 48dp (stadig fast, stadig nåelig).
2. **Builders/reviewere:** #92 siger midlertidigt Claude i stedet for DeepSeek; AGENTS.md §3 siger DeepSeek. Planen følger #92 (nyeste ejerbeslutning), indtil ejeren siger andet.

## 5. Næste handling
Commit registret + planen; log punkt 4.1–4.2 som #101–#102; opret worktree `agents/r78-s0` og start S0 (split af `WorkoutCalendarScreen.kt`).
