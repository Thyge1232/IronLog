# Implementationslog: `modalsheets`

Kun de **2 nyeste runder** og åbne kandidatfund opbevares her (loft: **150 linjer**). Alle afsluttede runder fra 2026-08/09 er arkiveret i [docs/arkiv/2026-08-09/ledgers/modalsheets/implementation_log.md](file:///e:/Ironlog/docs/arkiv/2026-08-09/ledgers/modalsheets/implementation_log.md).

## Status (2026-10-17)

- Alle tidligere handoff-ID'er og 5D-poleringsbølger er implementeret, verificeret og landet på `main`.
- Ingen åbne blokkere eller afventende implementationer i denne skærmmappe.

## 2026-10-21 — SL fase A (fælles skal)
- SL-01..07 bygget på `agents/sl-shell`: tokens i `Theme.kt`, ny `IronLogBottomSheet` + `IronLogSheetSection`, løftet header/dialog/footer.
- Eksisterende kaldere er uændrede; nye parametre har defaults. Fravalg: Haze (eget vindue), app-brede `Shapes`.
- Kontrast [UMÅLT] — Argon måler med `ui-measure`. Kandidatfund: intet.

## 2026-10-21 — SL fase A2 (målbillede)
- SL-01b/03b/08/09 bygget på `agents/sl-shell`: flader, header-subtitle, `IronLogSelectableRow`, `IronLogSheetSearchField`, `IronLogSheetFilterChip`.
- `DialogContainer` tilføjet, så dialogens mørke flade er `surfaceContainerHigh`; `IronLogConfirmDialog` bruger den.
- Ny `IronLogSheetScreenshotTest` (+4 tests) dækker sheet + destructive dialog i lyst og mørkt. [UMÅLT] indtil Argon renderer.
- Kandidatfund: intet.
## 2026-10-21 — SL fase B (program)
- `ProgramBuilderSheets.kt`: strategy + periodization → `IronLogBottomSheet`/`IronLogSheetHeader`/`IronLogSheetSection`/`IronLogSheetFooter`; Lucide `TrendingUp`/`CalendarRange`; footer-pills "Apply block"/"Cancel".
- `CustomProgressionBottomSheet.kt`: header + øvelses-subtitle; sektioner Target RPE/Backoff intensity/Strategy preview; footer "Apply strategy"/"Cancel"; discard-guard (`confirmValueChange`) uændret.
- `ProgramBuilderDayHeader.kt` + `TrainingProgramListScreen.kt`: rename-dialoger → `DialogShape`/`PillShape`, SAVE/CANCEL → Save/Cancel.
- `ProgramBuilderScreen.kt`: SAVE PROGRAM/RETRY/UNDO/SAVING → sentence case; ikoner `Save`/`Trash2` på confirm-dialoger.
- Fravalg: SL-08/09 (valgrækker/søg/chips) kun token-rørt.
- QA-fix: `@OptIn(ExperimentalMaterial3Api)` genindsat på begge program-sheets; intro-linjen "Target RPE, back-off sets…" gendannet som muted tekst (målbillede); backoff-chips fade = `SheetSectionContainer`.
- Kontrast [UMÅLT] — Argon måler med `ui-measure`. Kandidatfund: ingen nye.
## 2026-10-21 — SL fase B (analytics)
- [LUKKET 2026-10-21 — analytics-sheets løftet] `FullPromptSheet.kt`, `CustomDateRangeSheet.kt`, `AiExportExercisePickerSheet.kt`, `MetricHelpSheet.kt`, `KeyLiftPickerSheet.kt`, `AnalyticsHeaderAndKpiComponents.kt:470`, `LogBodyweightSheet.kt` → `IronLogBottomSheet` + header/section/footer; titler i sentence case; mono kun på tal.
- Flyt først: `178ec57` (fem nye filer, 0 adfærd). Løft: denne commit.
- Fravalg: SL-08/09 (valgrækker, søg, chips) urørt jf. brief; M3 `DatePickerDialog` beholdt med `DialogShape`; `FullPromptSheet` uden footer (ingen footerhandlinger).
- Verifikation: `python tools/detect_antipatterns.py <9 filer>` → 0 fund. Gradle [UMÅLT] — Argon kører porten.
- QA-fix (frisk Argon): `@OptIn(ExperimentalMaterial3Api::class)` på alle 7 `IronLogBottomSheet`-kaldere (`SheetState` i signaturen); `FullPromptSheet` tager `onCopy` så snackbar-coroutinen bruger skærmens scope som før flytningen (`AiExportScreen.kt:219-227`); dobbelt gutter + ubrugt `ExperimentalLayoutApi` fjernet i `AiExportExercisePickerSheet.kt`.

## Kandidatfund (SL ux-review 2026-10-21, uden for scope)

- [LUKKET 2026-10-22 — dirty måles nu mod værdierne ved åbning, så urørt ark lukker uden dialog] `MuscleTargetEditorSheet.kt:121` "Discard volume changes?" vistes ved Cancel uden ændring (ejerens telefon, 2026-10-21) — dirty-flaget blev sat ved åbning.

## 2026-10-21 — SL fase B (sl-misc)
- Sheets: brand picker, brand-vælger, muskel-filter, weekly targets og supplier sets → `IronLogBottomSheet` + `IronLogSheetHeader` med Lucide-ikon; grupper i `IronLogSheetSection`; footers via `IronLogSheetFooter`.
- Dialogs: backup, edit/delete workout, delete exercise og volume-help på `DialogShape`/`SheetContainer`; `CLOSE`/`RETRY`/`UNDO`/`EDIT MUSCLES` → sentence case.
- Undertekst sendes i headerens title-slot, da SL-03b-parameteren ikke findes i fase A-grenen. Valgrækker er bevaret; kun container-tokens ændret (SL-08/09 afventer).
- [UMÅLT] Ingen Gradle-kørsel; `detect_antipatterns.py` 0 fund.
- Review-fix (frisk Argon): `Spacer(height.navigationBarsPadding)` → `navigationBarsPadding().height` (inset tabtes ellers; 3 sheets); brand-menu-highlight før valgt-fyld (base-præcedens); "Standard / custom"-undertekst fjernet (ny tekst); targets-undertekst tilbage til base-ordlyd; "Delete exercise?".
- [LUKKET 2026-10-22 — sentence case på `agents/sl2-library`] `ExerciseLibraryList.kt:210-241` overflow-menu "Add Favorite"/"Edit Exercise"/"Delete Exercise" i Title Case mod brand-pickerens sentence case (uden for sl-misc-fillisten).

## SL runde 2 — grundlag (captures `screenshots/r1-*-dark.png`, 2026-10-21 22:05–22:08, build `0ea4b43`)

- [LUKKET 2026-10-22 — SL-08 i alle 3 pickere (grep `IronLogSelectableRow`)] SL-08 udvalgsidiom ikke taget i brug: AI-filter (ramme-fliser), Analytics-picker (radio i flise), Key lifts (checkbox + ramme), Muskelfilter (radio-rækker), Brand-picker.
- [LUKKET 2026-10-22 — SL-09 i alle 3 pickere (grep `IronLogSheetSearchField`)] SL-09 søgefelt/chips ikke taget i brug: AI-filter, Analytics-picker, Key lifts (gammelt outlined søgefelt); "Select logged"/"Clear all" kantede knapper.
- [LUKKET 2026-10-24 — bortfalder med C1 (#26)] Mono på ord: Copy workout-datoer, Custom date range-datoer, Periodization "2 backoffs @ -15% (85% load)", Cockpit "Intensification · Week 1 of 3".
- [LUKKET 2026-10-22 — rettet i R2-analytics `0120807` (:85,:88)] Dobbelt 12dp under header i analytics-sheets (QA sl-analytics); footer-løse sheets uden nav-bar-inset (FullPrompt, AnalyticsExercisePicker, Strategy).
- [LUKKET 2026-10-22 — `subtitle =` i alle nævnte sheets (grep)] Subtitle i title-slot → `subtitle`-parameter (BrandPicker, MuscleTargetEditor, analytics-sheets).
- [LUKKET 2026-10-22 — sentence case i menuer/dialoger/chips/undertekster (`50b7631`, `a8d98ee`); skærm-/korttitler, knapper og contentDescription beholder Title Case (ejer 2026-10-22)] Title Case-rester i menuer, dialoger, chips og undertekster.
- [LUKKET 2026-10-21 — taget 22:24–22:25 under aktiv session, build `0ea4b43`] Notes, Swap, Targets: `r1-{menu,notes,swap,logmenu,targets,targets-discard}-dark.png`. Fund: Swap = radio-rækker + outlined søgefelt + muskel-faner (R2-LOG dækker); Targets-header: titel brydes i 2 linjer, undertekst 4 linjer, "Undo changes" + "Discard volume changes?" uden ændring (dirty-flag-fundet).
- Før-billeder 22:27–22:30 (build `0ea4b43`): `r1-{librarymenu,programmenu,daymenu,renameday,buildergrid,gridmenu,cockpit}-dark.png`.
- [LUKKET 2026-10-24 — bortfalder med C1 (#26)] Mono på ord i cockpit: "Block Status", "Baseline W1:", "-13 sets" (`VolumeCockpitScreen.kt:536-600`).
- [LUKKET 2026-10-22 — sentence case i Log-topmenu og bundknap (sl2-scaffold)] `nav/IronLogScaffold.kt:265,285,303,329` "Finish Workout"/"Edit Targets"/"Edit Sets"/"Done Editing"/"Delete Workout" → "Finish workout"/"Edit targets"/"Edit sets"/"Done editing"/"Delete workout"; `nav/ScaffoldBars.kt:62` "Finish workout".
- [LUKKET 2026-10-24 — bortfalder med C1 (#26); flyttet til køreplan K2] `IronLogBottomSheet.kt`: skjul `SheetState` (fx `skipPartiallyExpanded: Boolean`) så kaldere ikke behøver `@OptIn` — 4 compile-fejl i SL runde 1.

## SL runde 2 — plan (Argon, `planlaegning`, 2026-10-21, `main` @ `ec0f051`)

| Område | Status | fil:linje | Kilde |
|---|---|---|---|
| SL-08/09/03b-komponenter | findes | `ui/components/IronLogBottomSheet.kt:153,212,261` · `IronLogSheetHeader.kt:37` | grep |
| Kaldere uden SL-08/09 | gammelt idiom | `KeyLiftPickerSheet.kt:187` Checkbox · `AnalyticsHeaderAndKpiComponents.kt:603` border · `QuickExercisePickerSheet.kt:221-270,442,483` · `ExerciseLibraryScreen.kt:222-280,426` · `AiExportExercisePickerSheet.kt:100-170` · `BrandPickerBottomSheet.kt:82` | grep |
| Mono på ord | `DataFontFamily` på dato/ord | `CopyHistoryBottomSheet.kt:178,187` · `CustomDateRangeSheet.kt:298` · `ProgramBuilderSheets.kt:478` · `CycleStrip.kt:193` | grep |
| Dobbelt 12dp | skal (`IronLogBottomSheet.kt:81`) + kalder | `CustomDateRangeSheet.kt:128` · `FullPromptSheet.kt:78` · `MetricHelpSheet.kt:54` | grep |
| Nav-inset footer-løs | kun i footer-rækken | `IronLogBottomSheet.kt:99` | læst |
| Porte | 1059/106, 0 unit-fejl, 66/70 goldens røde | `docs/baseline.md` §1/§3 | `printTestCount` 2026-10-21 |

Ét spor pr. filgruppe (parallelt, ingen fælles kildefiler; hovedbogen union-løses):
- **R2-AN** `agents/sl2-analytics` — Artefakt: `IronLogBottomSheet.kt` (nav-inset når `footer == null`) + 7 analytics-sheets. Accept: 0 `Checkbox`/`border(` i `KeyLiftPickerSheet`/`AnalyticsHeaderAndKpiComponents`-picker, 0 `Spacer(height(12.dp))` direkte under header, `subtitle =` i stedet for Column i title-slot; `detect_antipatterns` 0. Risiko: ændret skal flytter alle footer-løse sheets (log/program) — tilsigtet.
- **R2-LIB** `agents/sl2-library` — Artefakt: `BrandPickerBottomSheet.kt`, `ExerciseLibraryScreen.kt` (muskelfilter), `ExerciseLibraryList.kt`, `EditExerciseScreen.kt`. Accept: valgrækker = `IronLogSelectableRow`, `subtitle =`, sentence case på menupunkter. Risiko: favorit-/slet-callbacks byttes.
- **R2-LOG** `agents/sl2-log` — Artefakt: `QuickExercisePickerSheet.kt`, `CopyHistoryBottomSheet.kt`, `ExerciseGridCard.kt`, `WorkoutCalendarComponents.kt`, `ExerciseNotesSheet.kt`, `PostWorkoutSurveySheet.kt`. Accept: søg/chips = SL-09, mono kun på tal, sentence case. Risiko: swap-filter-state mistes.
- **R2-PV** `agents/sl2-program-volume` — Artefakt: `ProgramBuilderSheets.kt`, `CustomProgressionBottomSheet.kt`, `ProgramBuilderDayHeader.kt`, `ProgramBuilderGridAndSheets.kt`, `MuscleTargetEditorSheet.kt`, `VolumeCockpitScreen.kt:763`, `CycleStrip.kt:193`. Accept: `StrategyRow` = `IronLogSelectableRow`, mono kun på tal, sentence case (koder `RPE`/`HIT` bevares). Risiko: discard-guard i `CustomProgressionBottomSheet`.
- **R2-SCAF** `agents/sl2-scaffold` (ejer 2026-10-21) — `nav/IronLogScaffold.kt:265,285,329`, `nav/ScaffoldBars.kt:62` → sentence case.
- **R2-PV2** (ejer 2026-10-21, efter R2-PV på samme gren) — `MuscleTargetEditorSheet.kt`: titel på 1 linje + kort `subtitle`; dirty-flag sat ved åbning → "Undo changes"/discard kun ved reel ændring. Accept: åbn + X uden ændring = ingen dialog (VM-/UI-test).
- Efter hver fletning: `./gradlew compileDebugKotlin`; slut: fuld port én gang, røde goldens ≤ 70.

Fravalg: `SheetState` skjules ikke (5 kaldere bruger den: `ExerciseNotesSheet.kt:119`, `PostWorkoutSurveySheet.kt:112`, `QuickExercisePickerSheet.kt:131`, `CustomProgressionBottomSheet.kt:181`, `MuscleTargetEditorSheet.kt:145`) · Targets "Discard"-fund (flyttet til R2-PV2 nedenfor) · `LocalDate.now()` · enum-`displayName` (bruges i `AiReportEngine.kt:280`) · re-record af goldens.

### SL runde 2 (sl2-analytics) — 2026-10-21
- Byggestige: trin 2 (`IronLogSelectableRow`/`SearchField`/`FilterChip`/`subtitle` findes). Ingen nye komponenter.
- `IronLogBottomSheet.kt`: indholdskolonne får `navigationBarsPadding()` + 16dp bund når `footer == null`.
- `KeyLiftPickerSheet`, `AnalyticsExercisePickerSheet`, `AiExportExercisePickerSheet`: Card/Checkbox/ramme/grid → `IronLogSelectableRow` i `LazyColumn` (Checkbox-rolle ved flervalg); søgefelt → `IronLogSheetSearchField` (uden clear-knap); "Select logged"/"Clear all" → `IronLogSheetFilterChip` (alpha 0.4 + guard når inaktiv).
- Picker-rækker: udstyr, brand og sessionsantal samlet i `supportingText` (`MetaBadges`/kalenderikon udgår i sheets); mono på tal i undertekst udgår (subtitle er String).
- Dobbelt 12dp fjernet: `CustomDateRangeSheet`, `FullPromptSheet`, `MetricHelpSheet`, `LogBodyweightSheet`, picker-kolonner. Dato uden `DataFontFamily`.
- `subtitle =` i 6 sheets (KeyLift, AnalyticsExercisePicker, AiExportExercisePicker, LogBodyweight; øvrige havde ingen undertekst).
- [LUKKET 2026-10-22 — fuld port 2026-10-22: 1061 tests, 0 unit-fejl] Ikke kompileret/renderet (ingen Gradle); Argon kører `compileDebugKotlin` + Roborazzi.
- Review-rettelser: `IronLogSheetSearchField` fik ryd-knap (Lucide `X`, 48dp) igen; udstyr vises som kode (`equipmentShortCode`, ikke `BARBELL`); "1 session" ental; dobbelt 16dp bund i `AnalyticsExercisePickerSheet` fjernet; ubrugte imports.
- Kandidatfund (R2-LIB): `BrandPickerBottomSheet.kt:243`, `EditExerciseScreen.kt:669`, `ExerciseLibraryScreen.kt:524` har egen `Spacer(navigationBarsPadding().height(8.dp))` i footer-løst sheet — inset forbruges af skallen, men 8dp lægges oven i skallens 16dp; fjernes i R2-LIB.
- Kandidatfund: "Select logged"/"Clear all" er handlinger i `IronLogSheetFilterChip` (Checkbox-rolle, selected=false, alpha 0.4 uden disabled-semantik).

### SL runde 2 (sl2-library) — 2026-10-21
- `BrandPickerBottomSheet.kt`: valgrækker = `IronLogSelectableRow` (leading = `SelectionIndicator`, overflow-menu som søskende-`Box`); `subtitle = group.name`.
- `ExerciseLibraryScreen.kt`: muskelfilter-rækker = `IronLogSelectableRow`; sheetet har ingen chips (`IronLogSheetFilterChip` ikke brugt); empty-state-tekst :369 "Add favorite".
- `EditExerciseScreen.kt`: brand-sheet-rækker = `IronLogSelectableRow`; "Create/Edit/Save exercise" sentence case; ingen undertekst i title-slot.
- `ExerciseLibraryList.kt`: menupunkter sentence case. Menu-highlight (`showBrandMenu`) bevaret på ydre `Row`.
- [UMÅLT] kompilering/rendering (ingen Gradle). `detect_antipatterns`: 0 fund.
- Review 2026-10-22: brand-række ét valgidiom (`SelectionIndicator` fjernet fra `leading`), overskydende `}` fjernet, 6 ubrugte imports fjernet.
- [LUKKET 2026-10-22 — "Keep editing" `50b7631`; contentDescription og skærmtitler beholder Title Case (ejer 2026-10-22)] Title Case-rester i samme pakke: `EditExerciseScreen.kt:152` "Keep Editing", `:543` "Choose Brand"; `ExerciseLibraryScreen.kt:169,299,311` "Exercise Library"/"Create Exercise".

### SL runde 2 (sl2-log)
- Quick picker: søg → `IronLogSheetSearchField`, chips → `IronLogSheetFilterChip` (label String; fed-/labelStyle falder), rækker → `IronLogSelectableRow` (Role Checkbox/RadioButton; brand/udstyr/sidst-udført som linjeskiftet supportingText). Filter-/søgestate uændret.
- `CopyHistoryBottomSheet`: `DataFontFamily` fjernet fra dato/år. Sentence case: `ExerciseGridCard` (4 menupunkter), `WorkoutCalendarComponents` "Rest day".
- `subtitle =` i stedet for Column i title-slot: Template picker, `ExerciseNotesSheet`, `PostWorkoutSurveySheet`.
- Fravalg: multiselect-firkant fjernet (valgt = flueben i række). Kommentarblokke >3 linjer: 0 tilbage. [UMÅLT] kompilering/render.
- Review 2026-10-22: rå linjeskift i `joinToString` (kompilerede ikke) → `"\n"`; `getValue`/`setValue` genindsat (`by`-delegater); dobbelt haptik ved rækketryk fjernet; swap-header `subtitle = "Replacing …"` (SL-03b). Ryd-søgning afhænger af `agents/sl2-analytics` (`IronLogSheetSearchField`-ryd-knap).

## SL runde 2 (sl2-scaffold)

- `nav/IronLogScaffold.kt:265,285,303,329`: Log-topmenu → "Finish workout", "Edit targets", "Edit sets"/"Done editing", "Delete workout"; kommentarer :162,298,324 fulgt med.
- `nav/ScaffoldBars.kt:62`: bundknap "Finish workout".
- Kommentar-sanering: 0 blokke > 3 linjer i begge filer (målt før commit).
- Tests: grep i `app/src/test` gav kun prosa-referencer (`PostSessionFlashScreenshotTest.kt:124`, `WorkoutSessionViewModelTest.kt:578-637`), ingen streng-assertion.
- [UMÅLT] Ingen Gradle; `detect_antipatterns.py` 0 fund.

## 2026-10-22 — R2-PV2 (targets-sheet, opfølgning)
- `MuscleTargetEditorSheet.kt:96-99`: `isDirty` = `targetsState.toMap() != openingTargets` (åbningsværdierne, ikke et flag ved init). "Undo changes" og discard-dialogen vises kun ved reel ændring.
- `MuscleTargetEditorSheet.kt:149-208`: titlen er én linje (`maxLines = 1`), `subtitle = "Block: …"` / "Weekly baseline"; →-forklaringen er flyttet ud af headeren til én `bodySmall`-linje over listen.
- `MuscleTargetEditorSheetTest`: +2 — urørt ark lukker uden "Undo changes"/dialog; ét step viser "Undo changes" og lukke-guarden.
- Verifikation: `python tools/detect_antipatterns.py <3 filer>` → 0 fund. Gradle [UMÅLT] — Argon kører porten.
