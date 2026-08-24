# Svar: Fusion Program Builder ↔ Volume Cockpit

**Gren:** `fusion-volume-cockpit` (cuttet fra `volume-cockpit-audit-r2` @ `b0cf76a`, da fusionsplanen
forudsætter runde-2-UI'et). **Rundens baseline:** 1033 tests / 95 suites (`docs/baseline.md`).
**Status:** under udførelse — ét FUS-commit pr. WP, alle tre porte grønne efter hvert WP.

## WP0 — Pre-flight (P-1…P-13) — udført i hovedtråden (subagenter gik i stå, afbrudt)

| # | Svar | Konsekvens |
|---|---|---|
| P-1 | VM (`ProgramBuilderViewModel.kt`): `showVolumeCockpit` (130), `openVolumeCockpit` (268), `closeVolumeCockpit` (269), `openTargetEditor`-override (251), `openPlannedVolumeSheet` (265), `closePlannedVolumeSheet` (266), `setRestDaysPerRotation`-override (278), `onPeriodizationEditClick` (733), `onPeriodizationDismiss` (737), `volumeCockpitEnabled: Flow<Boolean>` (1192, fra `userPrefsRepository`), `updateSlotSets`-override (1213). **Eksisterende sættere for blok/uge: `updatePeriodization(blockType, progressionScheme, weekInBlock)` (741)** — coerce, opdaterer BLOCK_DEFAULT-slots, autosave. Stop-gate passerer. | WP5: kald `updatePeriodization(blockType, uiState.progressionScheme, weekInBlock)` |
| P-2 | `program_config`-item (689): 5 rækker — 1) **Periodization** (Timeline; subtitle `displayName · Wk n`; onClick `onPeriodizationEditClick`; trailing RPE+Volume+Edit-ikon), 2) **Auto-update weights** (Sync; toggle; `AutoSyncStatusPill`), 3) **Rotation length** (CalendarMonth; subtitle `X training + Y rest`; stepper −/+ på `rotationDays` via `setRestDaysPerRotation`), 4) **Weekly targets** (Tune; subtitle `All programs · saved immediately`; onClick `openTargetEditor`; chevron), 5) **Planned Volume** (BarChart; onClick `{ if (cockpitEnabled) openVolumeCockpit() else openPlannedVolumeSheet() }`; trailing statusikon + `volumeSummary.teaser` + chevron). `cockpitEnabled` (253, initialValue=true) **ikke død** — styrer række 5's valg. `volumeWeek` (265) + `volumeSummary` (269–284) via `buildPlannedVolumeSummary`. Scroll-LaunchedEffect lukker periodization + planned-volume-ark (297–302). `showVolumeCockpit`-gren → tidligt return (255–262). | WP6/7/8/9a |
| P-3 | `ProgramPeriodization` defineret i `WorkoutSessionViewModel.kt:343` (log-pakken); brugt af log (CalendarScreen, PageLoader, SessionComponents, SessionVM, Scaffold) **og** builderen (import 184, konstruktion 1083). **Delt infrastruktur** → bliver i log; krydsimporten noteres, ikke legacy. | WP9a/9c: note |
| P-4 | `MuscleTargetEditorSheet` (log-pakken, :74): `(currentBaselines: Map<MuscleGroup,Int>, hiddenMuscles: Set<MuscleGroup>, activeBlock: BlockType?, volumeMultiplier: Float?, onDismiss, onSaveTargets: (Map<MuscleGroup,Int>)->Unit, onToggleVisibility: (MuscleGroup)->Unit)`. Redigerer **både** baselines (alle `MuscleGroup.entries`, 2..36) **og** visibility (øje-knap pr. række). Apply+discard-guard (Save All → `onSaveTargets`; scrim/Cancel → discard via `confirmValueChange`; "Undo changes" → reset-dialog). **Bruger IKKE** `setBaseline`/`undoBaseline`/`EditSurface`/`foldOpen` — selvstændig via lambdas. Ingen log-pakke-afhængigheder. **Stop-gate passerer.** Builder-kald (1101–1109) er skabelonen: parametre fra `uiState` (`muscleGroupTargetBaselines`, `hiddenMuscleGroups`, `blockType`, `weekConfig().volumeMultiplier`), `onDismiss = closeTargetEditor`, `onSaveTargets = saveMuscleGroupTargets`, `onToggleVisibility = toggleMuscleVisibility`. | WP1 + WP3 |
| P-5 | `muscle_group_targets` = `(muscleGroup, weeklyTarget, updatedAt)` — **ingen programId → globale baselines** (bekræftet af kommentar 801–806). WP3 trin 6 passerer; "All programs"-copy er sand. | WP3 trin 6: OK |
| P-6 | `CockpitState` har **allerede** `trainingDaysPerRotation` (151) + `restDaysPerRotation` (150) + `isAuto` (184) + `currentIndex` (147, fra `CyclePlan.currentWeekIndex(inp.blockType, inp.weekInBlock)` ved 179). State = `combine(inputs, rawBaselines, selectedWeekIndex, viewMode, frozenOrder)` (156). **`selectedWeekIndex` initialiseres til 0, IKKE currentIndex** (KEY_WEEK default 0, coerced 48–51) → WP6 retter initialiseringen i `bind()` med program-position-match (bevar scrub). EditSurface/BASELINES-mekanik: `baselinesOpen` KEY_FOLD (74), `editSurface` KEY_SURFACE (75–78), `enterBaselinesEditing` (85), `exitBaselinesEditing` (91), `setBaseline` (113), `undoBaseline` (122), `_baselineUndo` (107). `VolumeCockpitEditorHost` (egen fil): `setRestDaysPerRotation`, `requestFocusDay`, `openTargetEditor {}`, `updateSlotSets {}` — **mangler data-getters + save/visibility-actions til WP3** → udvides med no-op-defaults. | WP2/WP6/WP9b |
| P-7 | `IronLogSettingRow(icon, label, modifier, subtitle = null, onClick = null, trailing)` — **ingen `enabled`-parameter** → `onClick = null` = rækken ikke klikbar (no-op). | WP2/WP6 |
| P-8 | `RotationChips` kun i `VolumeCockpitScreen.kt` (kald 350, def 673, privat) → **cockpittet eneste kaldsted** → WP2 sletter komponenten. | WP2 |
| P-9 | `PlannedVolumeSheet` (2624) + `PlannedVolumeSummary` (2559) + `buildPlannedVolumeSummary` (2570) i `ProgramBuilderScreen.kt`; flag/state i VM (125/265/266); host 1112–1120 (`summary`, `isAuto`, `onRestDaysChange = setRestDaysPerRotation`, `onAutoReset = -1`, `onDismiss = closePlannedVolumeSheet`); række 5 vælger cockpit/ark via flag. | WP9a |
| P-10 | 9 hits `planned volume|weekly targets|rotation length|rest days / rotation` — **alle kommentarer** (analytics m.fl.), 0 UI-strenge. UI-strenge der skiftes: `Rotation & Baselines` (Zone 4-titel), `Rest days per rotation`, `Edit rotation in Program Builder` (cockpit), `Rotation length`, `Weekly targets`, `Planned Volume` (builder). | WP2/WP7/WP11 |
| P-11 | `ExerciseNotesSheet`-import (183) **brugt** (1732) → ikke død; intet at gøre (WP9c-3). | WP9c: note |
| P-12 | Tests der rammes: `PlannedVolumeSummaryTest` (17 kald `buildPlannedVolumeSummary`), `VolumeLedgerGoldennessTest` (4), `ProgramBuilderViewModelTest:54` (stubber `volumeCockpitEnabled`), `VolumeCockpitUiStateTest:198` ("BACK TO BUILDER"-klik), `VolumeCockpitViewModelTest:148–168` (`EditSurface.BASELINES`-asserts), `MuscleTargetEditorSheetTest` + `MuscleTargetEditorSheetScreenshotTest` (import fra log-pakken), `VolumeCockpitSupplierSheetTest:66` + `VolumeCockpitUiStateTest:68` (`RecordingEditorHost : VolumeCockpitEditorHost` — kompilerer uændret med no-op-defaults). | alle WP'er |
| P-13 | **2 kaldsteder:** `WorkoutCalendarScreen.kt:364` (log) og `ProgramBuilderScreen.kt:1101`. Øvrige hits er kommentarer. | WP1 |

## Fortolkninger (B1–B6)

| # | Beslutning | Status |
|---|---|---|
| B1 | Periodization-sheetet er **aktivt** (rækken åbner det via `onPeriodizationEditClick`; `showPeriodizationSheet` i uiState) → række + sheet + `onPeriodizationDismiss()` beholdes; afvigelse noteres i WP9a-commit-beskeden | afgjort af P-2/P-3 ✓ |
| B2 | `MuscleTargetEditorSheet` flyttes til `ui/screens/training/volume/` | WP1 |
| B3 | Target-editoren hostes lokalt i `VolumeCockpitScreen` med lokal state (`showTargetEditor`) | WP3 |
| B4 | `BaselinesFold` erstattes, ikke videreføres; VM-mekanik ryddes i WP9b | WP3 + WP9b |
| B5 | "Set as current week" — `updatePeriodization` er den eksisterende sætter (P-1 ✓); `editorHost.setProgramWeekIndex(cycleIndex)` overskrives i builder-VM | WP5 |
| B6 | Zone 4-titel: `"Rest Days & Baselines"` | WP2 |

## WP-status

| WP | Tag | Commit | Status |
|---|---|---|---|
| WP0 | — | `d6f99d0` | ✅ pre-flight (P-1…P-13) — alle stop-gates passerer |
| WP1 | FUS-1 | `e533d31` | ✅ ren flytning (R099) — porte: test 1033 + assemble grøn; verifyDesign sprunget (ingen UI-ændring) |
| WP2 | FUS-2 | `4d4bf6d` | ✅ Rest days-række + RestDaysSheet — porte grønne, baseline 1038 |
| WP3 | FUS-3 | `2264d52` | ✅ Baselines-række + hostet editor — porte grønne |
| WP4 | FUS-4 | `85a82df` | ✅ Empty state → EDIT MUSCLES lokalt — porte grønne |
| WP5 | FUS-5 | `8f045e2` | ✅ SET WEEK n AS CURRENT — porte grønne (fase 1 færdig) |
| WP6 | FUS-6 | — | _(i gang)_ |
| WP7 | FUS-7 | — | _(venter)_ |
| WP8 | FUS-8 | — | _(venter)_ |
| WP9 | FUS-9 | — | _(venter)_ |
| WP10 | FUS-10 | — | _(venter)_ |
| WP11 | FUS-11 | — | _(venter)_ |

## Afvigelser undervejs (ud over B1–B6)

- **WP2 — chip-vægte:** planens uniforme `weight(1f)` erstattet af den MÅLTE fordeling `1.6f/1f` fra #VC-10 (uniform weight brød "Auto"-labelen ved 360dp/fontScale 1,3). Står i `RestDaysSheet.kt:115–117` + commit-besked.
- **WP3 — Baselines-række i tomtilstanden:** A2-5-guarden (`rows.isNotEmpty()`) fulgte med folden ud — rækken viser "0 muscles" når alle muskler er skjulte. Bevidst: editoren dækker alle muskler, og tomtilstandens EDIT MUSCLES åbner den. "N muscles" tæller synlige rækker (samme tælling som ledgeren).
- **WP3 — kommentar-sprog:** FUS-3-kommentaren i `ProgramBuilderViewModel.kt` er dansk, selvom filen ligger i `program/create` (reglen siger engelsk). Matcher filens faktiske blandede praksis — noteret, ikke rettet.
- **WP1 — FUS-tag:** ingen FUS-1-kommentar i koden (mekanisk flytning) — kun commit-besked. VerifyDesign-skip-grunden står kun i commit-beskeden.
- **Restancer ført:** `BaselinesFold.kt` er død kode indtil WP9b (0 kaldsteder, planens rækkefølge: slet i WP9b). EDIT MUSCLES-knap-varianten er kun funktionelt dækket (ikke golden — screenshot-fixtures kører editorHost=null).

## Reviewer-fund (pro-model, FUS-0…FUS-4)

F-1 (træ ikke rent ved review — FUS-5 ucommitted) → løst ved commit `8f045e2`. F-2 (svardokument forældet) → denne opdatering. F-3 (død BaselinesFold + stale A2-8-kommentar i skærmen) → kommentar rettet i WP6; filen slettes i WP9b. F-4 (discard-guard/Apply utestet) → tests tilføjet i WP6-committen. F-5 (Baselines-række i tomtilstand) → logget ovenfor. F-6 (port-status i commits) → ført i tabellen. F-7 (golden-dækning) → ført ovenfor. F-8/F-9 (tags/sprog) → ført ovenfor.

## QA-matrix (§5)

_(udfyldes efter WP9 — enheds-verifikation via UI-dump, screenshots kun hvis brugeren genåbner optagelse.)_

## Definition of Done

- [ ] Fase 1 (WP2–5): accept opfyldt
- [ ] Fase 2 (WP6–8): accept opfyldt
- [ ] Fase 3 (WP9): grep-bevis = 0 hits
- [ ] Fase 4 (WP10–11): grep-bevis = 0 hits
- [ ] Alle tre porte grønne efter hvert WP; baseline opdateret i samme commit
- [ ] QA-matrix gennemført
- [ ] FUS-tags på alle ændringer; B1–B6 dokumenteret
- [ ] Merge til `main` — kun efter ejerens "Go"
