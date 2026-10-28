# Fundregister og handleplan 2026-10-28 — Review3/review4 mod koden

**Mål:** `redesign` @ `7b39cde1`. **Kilde:** `Review3.md` (34 fund) og `review4.md` (70 fund) i roden, opdelt i 226 delpåstande. **Domme pr. delpåstand:** `docs/arkiv/2026-10-28/review3-4-verifikation-2026-10-28.md` (7 DeepSeek-verifikatorer, læsning). **Ejerkonflikter:** afgjort i `owner_decisions.md` #76.

| Dom | Antal | Handling |
|---|---:|---|
| sandt nu | 163 | 17 byg-P1 · 82 byg-P2 · 57 byg-P3 · resten afvist med grund |
| falsk præmis | 27 | afvis (fx R3:LOGIC-001a "Add exercise sletter passet": 0 delete-kald) |
| ejerkonflikt | 25 | afgjort i #76 (8 ændres, 5 holder) |
| rettet i kode | 8 | afvis (commit i arkivet) |
| golden-artefakt / testdata / `[UMÅLT]` | 3 | R4:LOGIC-011b byg (fixture), R4:A11Y-002c afvis, R4:DS-009b telefon |

Runden omfatter **alle** `byg`-rækker (#69) og opslugte runden "oprydning før telefon-test" (`implementation_log.md` §Runde 2026-10-28; #73–#75), fordi de rører de samme filer.

## Fase 0 — strukturvindue (ingen andre skrivende grene)

| Spor | Rettelse | Artefakt | Accept | Risiko |
|---|---|---|---|---|
| `r1c-session-vm` [LUKKET 2026-10-28 — `5fd66331`; VM 2.752 → 1.653 l., 4 delegater 219–451 l.; reviewere PASS ×2; 135 session-tests grønne] | Del `WorkoutSessionViewModel.kt` (2.752 l.) ved ren flyt efter ansvar (finish/survey, input/numpad, swap/add) | `ui/screens/training/log/WorkoutSession*.kt` | hver fil < 800 l. (`wc -l`); berørte tests uændrede og grønne; 0 adfærd | `init{}`-rækkefølge og `Flow`-stubs i tests — flyt, omskriv ikke |

## Fase 1 — rettelser pr. filgruppe (parallelt, disjunkte filer, efter fase 0)

| Spor | Fund (ID) | Rettelse | Artefakt (eneste filer) | Accept (kommando → forventet) | Risiko |
|---|---|---|---|---|---|
| `t-logic` P1 | R4:LOGIC-001b, R3:LOGIC-002/R4:UX-022c, R4:LOGIC-002, #76 Next, R4:LOGIC-005, R3:LOGIC-005a (læs-siden), #76 RPE, R3:LOGIC-008a, R4:UX-003, R4:LOGIC-019, R3:LOGIC-012c | Finish kræver ≥ 1 logget sæt; auto-survey venter på back-offs; toggle committer aktivt felt; Next på RPE logger sættet; næste pas læser `nextSessionTarget*` inkl. RPE; swap bevarer strategi; muskelbar kun trænede muskler; død `isAutoSyncEnabled` slettes | delte `WorkoutSession*ViewModel*.kt`, `WorkoutSessionLogic.kt`, `LoggingRepository.kt`, `WorkoutPageLoader.kt` + tests | ny VM-test pr. regel, rød uden rettelsen; `ComputeToggleMutationTest.kt:407-423` vendes, ikke slettes | survey/timer-rækkefølge; `Float` gennem `formatWeight` |
| `t-rows` P1 | R3:UX-001a, R4:LOGIC-021, R3:UI-001c, R3:A11Y-002a, R4:UI-004, R4:A11Y-009, R4:A11Y-005, R4:DS-006, L55 (reduceret bevægelse), L73 | Numpad-reserve giver ≥ 1 hel sæt-række på 640dp; drag-cancel committer ikke; kun aktivt felt bliver stort; sæt-celle a11y-label med værdier; aktiv-status tegnes; numpad-værdi annonceres | `WorkoutSetRowComponents.kt`, `SetStatusShape.kt`, `CustomNumpad.kt`, `ExerciseGridCard.kt`, `CustomNumpadTest.kt` | `NumpadFitTest` 640: synlig række ≥ 56dp; mutation `onDragCancel` → commit giver rød test | goldens for alle sæt-rækker ændres |
| `t-shell` P1 | R4:LOGIC-001a, R3:UX-002a1/R4:UX-005, R4:A11Y-007, R3:UI-001a, #75 tidsknap, R4:LOGIC-023, R4:A11Y-008, R4:DS-001b, L35 | Finish-baren disabled uden logget sæt; ingen bundnav på Settings/Backup/AiExport; "−30" → tidsknap; fit-gaten tæller timer-bar + nav-inset; 2,0×-golden for 3 kerneflader | `nav/IronLogScaffold.kt`, `nav/ScaffoldBars.kt`, `NumpadFitTest.kt`, `ShellBarsScreenshotTest.kt` | `grep -n '"−30"' ScaffoldBars.kt` → 0; fit-gate rød, hvis timer-bar fjernes fra reserven | `TimerManager.addTime(-30)` slettes kun med grep-bevis |
| `t-calendar` P1 | R4:UX-002, R3:UX-004a, R3:LOGIC-001b, R4:UX-023a/b/c, R3:UI-002a/R4:UX-006, R4:A11Y-004, #76 dato-kant, R3:UI-003b, R4:LOGIC-020b, R4:UI-005, R3:UI-003a, L58 | Fremtidig tom dag: CTA bruger dagens skabelon; første kort udfoldet; dato med måned + 48dp; valgt dato `SelectedOutline`; ét talformat (U+2212, "1 h 05 min"); kopi-ark får `today` | `WorkoutCalendarScreen.kt`, `WorkoutCalendarComponents.kt`, `DateStrip.kt`, `WorkoutSessionScreen.kt`, `WorkoutSessionComponents.kt`, `CopyHistoryBottomSheet.kt`, `PostWorkoutSurveySheet.kt`, `PostSessionFlashScreen.kt`, `WorkoutPageBuilders.kt` | `grep -n '"-' WorkoutCalendarScreen.kt` → 0 ASCII-minus i tal; dato-test: 7 celler ≥ 48dp på 360dp | datostribe-goldens alle ændres |
| `p-builder` P1 | R4:UX-009, R3:LOGIC-003, R3:LOGIC-009d/R4:LOGIC-010, R3:LOGIC-011a, R3:LOGIC-017d/R4:LOGIC-014a, R4:LOGIC-013a/b/c, R4:LOGIC-014b, R4:UX-013b, R3:LOGIC-009a, R3:LOGIC-017c, #76 Saved-status | Nyt program nulstilles ikke ved retur fra biblioteket; strategiskift bevarer back-offs; drafts kan findes; undo på alle mutationer; RPE-ændring spørger før CUSTOM; FAB → "Saving… / Saved HH:MM" | `ProgramBuilderViewModel.kt`, `ProgramBuilderModel.kt`, `ProgramBuilderScreen.kt`, `ProgramBuilderHeader.kt`, `TrainingProgramNavHost.kt`, `ProgramRepository.kt`, `ProgramDao.kt`, `ProgressionUtils.kt` + tests | VM-test: `resetForNewProgram` kaldes ikke ved anden komposition; undo-test pr. mutation | `REPLACE`-gem må ikke slette dage (migration ikke tilladt) |
| `p-ui` | R3:UX-006a/R4:UX-023d/L62, R3:UX-006b, R4:A11Y-002a/b, R3:UI-002c, R4:UX-008, R3:UX-008a2, R4:UX-007, R4:UI-002, R4:DS-009a, R4:LOGIC-011a/b | "1 × 5 + N back-off"; synligt dag-overflow; dagnavne uden afkortning ved 1,3×; increment vises; Duplicate; Delete deaktiveret for aktivt program; ét uge-format; loading-tilstand ægte | `ProgramBuilderDayTabs.kt`, `ProgramBuilderExerciseCard.kt`, `ProgramBuilderSheets.kt`, `TrainingProgramListScreen.kt`, `TrainingProgramListViewModel.kt`, `ProgramListScreenshotTest.kt` | `grep -n '" B"' ProgramBuilderExerciseCard.kt` → 0; large-font-golden uden "…" i dagfane | `ProgramBuilderSheets.kt` 983 l. — over 1.000 → stop og meld |
| `v-calc` | #76 faktisk=valgt uge, #76 in-band, R3:LOGIC-010a1, R3:LOGIC-010c, R4:LOGIC-015a, R4:UX-013a | Plan skaleres med `volumeMultiplier`; tomme dage tælles ens i builder og cockpit; kun aktivt programs sæt | `PlannedVolumeCalculator.kt`, `VolumeCockpitViewModel.kt`, `ProgramBuilderVolumeSummary.kt` + tests | test: uge 3 valgt → faktisk = uge 3's sæt; 0-muskel tæller ikke i band | to definitioner af "planlagt" — gennemgå alle filtre (AGENTS §4 Domæne) |
| `v-ui` | #76 deload-tekst (R3:LOGIC-004/R4:LOGIC-003a/b), R4:UX-010, R4:UX-012, R4:DS-009c/d/e, R4:DS-008, R4:A11Y-006, R3:LOGIC-017a, R4:UX-011b, B7-17 (#73) | Deload-forklaring; "Weekly baselines"; switch buffer som stepperne; cyklus-format ens; warning-farve efter `DESIGN.md:295`; muted tekst ≥ 4,5:1 | `VolumeCockpitScreen.kt`, `VolumeCockpitPanels.kt`, `CycleStrip.kt`, `LedgerRowView.kt`, `MuscleTargetEditorSheet.kt` | `grep -n "Weekly set targets"` → 0; deload-golden viser forklaringen | deload kræver ny fixture (golden-artefakt R4:LOGIC-003) |
| `e-lib` P1 | R3:LOGIC-012a/b, R3:LOGIC-006/R4:LOGIC-008, R3:LOGIC-013a/b/c, R3:LOGIC-018a2, R4:LOGIC-024a2/b, R4:UX-014/015a/b/016, R3:UI-001b, L50 | Begge primære muskler gemmes og filtreres; long-press kun i selection; brands i Title Case; Edit virker i vælgeren; søgning på muskler; gemt-snackbar; FAVORITES/ALL BRANDS | `EditExerciseViewModel.kt`, `EditExerciseScreen.kt`, `ExerciseLibraryList.kt`, `ExerciseLibraryScreen.kt`, `ExerciseLibraryViewmodel.kt`, `ExerciseDao.kt`, `BrandPickerBottomSheet.kt`, `ExerciseSeedData.kt` | VM-test: øvelse med 2 primære gemmes uændret (rød i dag) | seed-ændring kan kræve DB-version — stop og meld |
| `a-progress` | R3:LOGIC-015b/R4:UX-018, R4:UX-017a/b/c, R4:UX-019, R4:UX-020a/b, R3:UX-003a/d, R4:LOGIC-006a2/b/c, R4:LOGIC-009, R4:LOGIC-018, R4:LOGIC-004b, R4:LOGIC-003c, R3:LOGIC-016a, R3:DS-001a, R3:A11Y-001f2, R4:DS-005a, L52, L56 | Pinned key lifts uden data vises; delta kræver ≥ 2 målinger; kropsvægt: ikke frem i tiden, advar ved overskrivning; kun gennemførte pas i statistik; e1RM med rep-loft; tilbagegang neutral | `AnalyticsViewModel.kt`, `ProgressScreen.kt`, `LogBodyweightSheet.kt`, `KeyLiftPickerSheet.kt`, `AnalyticsRepository.kt`, `AnalyticsDao.kt`, `WorkoutDao.kt`, `OneRMCalculator.kt`, `PrCalculator.kt`, `SetMetricsCalculator.kt` + tests | DAO-test: ufuldendt pas tæller ikke; `grep -n "DANGER" ProgressScreen.kt` → 0 | to PR-definitioner (#14) må ikke forenes |
| `a-ai` P1 | R3:LOGIC-014a/R4:UX-004a, R3:LOGIC-014c/R4:LOGIC-007, R3:LOGIC-005a (skrive-siden), R3:LOGIC-005b, R4:LOGIC-016/017, R3:LOGIC-014b/d, R4:UX-004b, R4:UX-021, R3:A11Y-001f1, R3:UI-002f, R3:LOGIC-016c, L44, L53 (#75) | Patch uden dag afvises; import-guard også i UI; patch skriver næste-pas-mål og åbne pas; én diff pr. dag; perioder 4W/12W/6M/1Y + egen | `AiExportScreen.kt`, `AiExportViewModel.kt`, `AiExportSections.kt`, `AiExportDataLoader.kt`, `AiExportUiState.kt`, `AiPatchValidator.kt`, `AiReportEngine.kt` + tests | validator-test: patch uden `day` → fejl; rapport læst end-to-end (AGENTS §4) | `AiReportEngine` ændres → læs en rigtig rapport |
| `a-backup` [LUKKET 2026-10-28 — `c9c7a871`; +3 tests, 1 vendt; PASS] | R4:LOGIC-020a/c | Backup-alder i samme enhed som banneret; præcis tekst | `BackupScreen.kt` | test: 23 t gammel = samme dag i begge | — |
| `d-system` P1 | R3:UX-005a, R3:A11Y-001d, #76 rød i mørkt, R4:UI-001 (DESIGN.md), R3:DS-001b1/c1/c2/d, R3:DS-002a/b, R4:DS-003a/b, R4:DS-005b/c, R4:DS-010a, R3:UI-003d1, R3:UX-005b1, #74, L51 | Stepper trigger ved release; mørk `DestructiveFill` #EF5350 + mørk tekst; døde tokens/komponenter slettes (grep-bevis); skeleton-kant begge temaer; chip 40dp | `ui/theme/Theme.kt`, `Motion.kt`, `ui/components/{IndustrialStepper,IronLogConfirmDialog,ChipColors,IronLogBottomSheet,MetaBadges,IronLogSnackbar,IronLogRows,Skeleton}.kt`, `DESIGN.md` | `uimeasure.py contrast EF5350 262B33` → 4,08; stepper-test: DOWN alene ændrer ikke værdien | `Theme.kt` røres kun her; mange goldens |
| `o-tooling` [LUKKET 2026-10-28 — `75558164`; ratchet + selvtest, tavle 11 → 0 hits; PASS] | L47, L48 | GRID-ratchet sænker baseline; designsystem-test på gitteret | `gradle/design-rules.gradle.kts`, `gradle/design-rules-grid-baseline.txt`, `DesignSystemScreenshotTest.kt` | mutation: fjern ét hit → baseline −1 | rør aldrig loftet opad |

## Fase 2 — tværgående sweeps (efter fase 1 er flettet; ét spor ad gangen)

| Spor | Fund | Rettelse | Accept |
|---|---|---|---|
| `s-weights` | R4:DS-002b, L61 | `Bold`/`ExtraBold` → 650, undtagen sætværdi/timer (`DESIGN.md:248`) | `grep -rn "FontWeight.Bold\|ExtraBold" app/src/main/java/.../ui` → kun tilladte steder |
| `s-type` | R4:DS-010b, R4:DS-002a | rå `letterSpacing` → typografi-tokens | 0 `letterSpacing` uden for `ui/theme/` |
| `s-selection` | R4:DS-004 | 7 valgt-opskrifter → én rolle (datostribe/sætcelle undtaget, #64/#25) | `detect_antipatterns.py` 0; goldens talt |

## Fase 3 — port og afslutning

Én fuld port i hovedtræet; goldens efter `golden-godkendelse`; telefon-test og fletning `redesign` → `main`, når ejeren siger til (#75). R4:DS-009b og B7-18 måles på telefonen.

**Fravalg:** R3:LOGIC-001a, R3:UX-002b og 25 andre falske præmisser; R4:A11Y-003/R3:A11Y-001c (ikon og kant består); #14/#31/#20/#66/#44 holder (#76); post-fletningsdata (#36).

- [ÅBEN] Næste: fase 1 kører (14 grene fra `5fd66331`); derefter 14 worktrees til fase 1 med briefs efter `SKABELONER.md` §1.

## Kandidater fra reviewere (bygges ikke uden ejerbeslutning)

- [ÅBEN] KANDIDAT (rv a-backup): restore-dialogen navngiver ikke fil/eksporttid (`BackupScreen.kt:322`).
- [ÅBEN] KANDIDAT (rv o-tooling): GRID scanner kun `src/main/java`, ikke screenshot-tests (`gradle/design-rules.gradle.kts:145`); `designRulesRatchetSelfTest` er ikke koblet på `verifyDesign` (`:101`, `app/build.gradle.kts:138`).
- [ÅBEN] KANDIDAT (rv r1c): `computeToggleMutation` er kun et test-seam i VM'en (`WorkoutSessionViewModel.kt:1386`); `pendingBackoffDeletes` typet `MutableSet` over en `ConcurrentHashMap`-instans (`WorkoutSessionSets.kt:37`).
