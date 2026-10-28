# Designstyrke 2026-10-27 — review3/review4 og handleplan

**Mål:** `redesign` @ `f559d10f` (1304 tests/135 suites, 161 goldens, 0 røde; `docs/baseline.md` §1/§3). **Kilder:** `review3.md`, `review4.md` og `reviewprompt.md` i worktreens rod (untracked, ikke ændret). **Metode:** review3/review4 er rene screenshot-review uden kodekendskab. Tre subagenter har målt dem mod koden; Orkestratoren har afgjort uenighederne og eftermålt farverne med `ui-measure`.

## 1. Hoveddom

- **Review3:** 46 ID, 1 P0 (numpad ved 640dp), 9 P1. Efter måling er 2 P0 reelle på tværs af begge reviews (numpad 640, muskelbar); 8 punkter er ejerkonflikter; resten er falske præmisser, allerede løst eller P2/P3.
- **Review4:** 4 P0, ca. 75 P1. Efter måling: 1 ægte P0 (muskelbar), 1 P1 (builder-dagfaner), 2 falske P0 som formuleret (datestrip: fixture; copy-history: animation). Af de fem systematiske temaer holder #3 smalt; #1/#2/#4/#5 er delvist sande som formuleret.
- **230 fund bliver ikke 230 opgaver.** Efter dedupe er der 12 arbejdsemner: 5 systematiske og 7 skærmspecifikke.
- **Tre reelle systemfejl:** (1) kontrolflader måler 1,30–1,77:1; (2) tilstandssproget blander selected/completed/in-band/danger; (3) fast bund og FAB lægger sig oven på indhold.

## 2. Farver: flere roller, ikke flere farver

Ejerens diagnose er rigtig: tekstrollerne er stærke, kontrolrollerne er underdefinerede. Alle tekstpar er eftermålt mod `Theme.kt` og holder ≥4,74:1. De svage par er:

| Token-par | Lyst | Mørkt | Dom |
|---|---:|---:|---|
| `outline` / `surface` | 4,31 | 5,28 | OK til interaktive kanter |
| `outline` / feltets `surfaceContainerHigh` | 3,49 | 4,07 | Består 3:1 — brug denne til felter |
| `outlineVariant` / `surface` | 1,61 | 1,77 | Usynlig som kontrolkant |
| `outlineVariant` / feltets `surfaceContainerHigh` | **1,30** | **1,36** | Reelt problem i felter |
| `surfaceContainer` / `surface` | 1,16 | 1,13 | Næsten ingen kortadskillelse |
| `surfaceContainerLow` / `surface` | 1,05 | 1,06 | Endnu svagere |
| `secondaryContainer` / `surface` | 1,30 | 1,50 | Svag valgt-tilstand |
| `warningContainer` / `surface` | 1,23 | 1,63 | Uduelig som bjælke/fyld |
| `error` / `onError` (fyld) | 6,46 | 7,72 | Læsbart, men blegt i mørkt |

**Præciseringer:** (1) 1,05 og 1,13 er to forskellige tokens; brug token-navnet, ikke et blandet tal. (2) `outline` 4,31/5,28 er allerede rigtig på chips (`ChipColors.kt:109-114`); det er felterne, der bruger `outlineVariant` (`IronLogTextField.kt:26-27`). (3) En statisk kortkant kræver ikke 3:1 (#51); hairline i begge temaer er en perceptuel rettelse, ikke en WCAG-fejl.

**Beslutning:** Behold paletten. Tilføj roller i `Theme.kt`:

| Ny rolle | Værdi | Måling |
|---|---|---|
| `ControlOutline` | `outline` | 4,31 / 5,28 mod surface |
| `SelectedOutline` | `primary` | 4,27 / 4,33 mod valgt container (#51) |
| `CardBorder` | `outlineVariant` | 1,61 / 1,77; bruges i **begge** temaer |
| `DestructiveFill` | `#C62828` | 5,70:1 med hvid; 3,28:1 mod mørk surface |
| `WarningIndicator` | `warning`, ikke `warningContainer` | 5,67 / 10,37 |

`DestructiveFill` bruges kun til fyldte fareknapper; `errorContainer` forbliver tint. `WarningIndicator` skal altid have ikon eller ord. Primærtekst bliver `onSurface`; `onSurfaceVariant` forbliver metadata. Ingen tekstfarve ændres.

## 3. Samlet register (12 emner)

| # | Emne | Review-ID | Dom | Rettelse |
|---|---|---|---|---|
| 1 | Kontrolgrænser | UI-23, UI-36, UI-43, B8-10, B8-14, B9-02 | sand | `ControlOutline`, tomt valgfelt, disabled Save, label-notch [LUKKET 2026-10-28] |
| 2 | Dato- og statussprog | UI-09, B9-13 | sand visuel konflikt | ✓ kun gennemført; valgt = flade [LUKKET 2026-10-28] |
| 3 | Muskelbar | UI-10, B9-17 | sand | 2×2-grid som C1 [LUKKET 2026-10-28] |
| 4 | Numpad ved 640dp | UI-05, B3-05/09/10 | sand | auto-scroll aktiv række + assert [LUKKET 2026-10-28] |
| 5 | Fast bund/FAB | UI-12/21/26/34/35, B4-11, B7-18, B11-02 | delvist sand | fælles footer-kant + list-inset [LUKKET 2026-10-28] |
| 6 | Hierarki/primære handlinger | B6-02, B6-11, B13-02/04 | sand | én fyldt primær pr. skærm [LUKKET 2026-10-28] |
| 7 | Stor tekst | UI-38, B10-15/16/17, B7-13 | sand | chips, header, datokolonne, cockpit [LUKKET 2026-10-28] |
| 8 | Sparkline | UI-39, B10-01 | sand regression | egen skala + slutpunkt [LUKKET 2026-10-28] |
| 9 | Farehandlinger | B2-09, B13-08/15, B8-16, B12-12 | delvist sand | `DestructiveFill`, overflow/væk fra tommelfingerzone [LUKKET 2026-10-28] |
| 10 | Tom/loading | UI-32, B7-05/15, B8-05, B6-17 | delvist sand | skeleton + levende handling [LUKKET 2026-10-28] |
| 11 | Dataærlighed | B4-10, B5-09, B11-01, B13-16/19, B12-01/05 | delvist sand | RPE-mangel, årstal, backup-alder [LUKKET 2026-10-28] |
| 12 | Golden-bevis | B5-12, UI-45, UI-09 | testhuller | clock/assert, korrekt tema/fixture [LUKKET 2026-10-28] |

## 4. Handleplan

Hver fase slutter med ét port-kald i hovedtræet. Byggere kører aldrig Gradle.

### Parallelisme

Tabellerne er **minimumsgrupper, ikke et loft**. Hver fase opdeles i så mange disjunkte filgrupper som muligt; følgende kan køre samtidigt:

| Fase | Parallelle spor | Sekventielt (samme fil) |
|---|---|---|
| 0 | `d0-golden`, `d0-tokens` | `d0-footer` efter `d0-tokens` |
| 1 | `d1-fields`, `d1-pickers`, `d1-create`, `d1-set-actions`, `d1-date`, `d1-set-state` | `d1-edit-delete` efter `d1-create`; `d1-volume-state` efter `d1-date` |
| 2 | `d2-copy`, `d2-numpad` (efter `d1-set-actions`), `d2-session-row` (efter `d1-set-state`) | `d2-empty` efter `d2-session-row` |
| 3 | `d3-program-list`, `d3-library`, `d3-builder-tabs`, `d3-builder-card`, `d3-builder-copy`, `d3-cockpit` | `d3-musclebar` efter `d1-volume-state` |
| 4 | `d4-progress`, `d4-bodyweight`, `d4-ai-export`, `d4-ai-help`, `d4-backup`, `d4-settings` | `d4-coverage` efter alle |
| 5 | `d5-polish-a/b/c` | resterende efter register |

Seks eller flere samtidige spor er normen, når filerne er disjunkte. Kun Gradle-kørsler og filoverlap begrænser antallet.

### Fase 0 — Bevis og kontrolsprog

| Spor | Artefakt | Accept | Afhængigheder | Risiko |
|---|---|---|---|---|
| `d0-golden` | `CopyHistoryScreenshotTest.kt:77-85`, `SettingsScreenshotTest.kt:45`, `TrainingBarsScreenshotTest.kt:45,122` | `copy-history-expanded` har anden SHA end collapsed og asserterer Copy-knap efter clock-advance; settings-light viser Light; datestrip vælger en entydig dag; `NumpadFitTest.kt:233-245` får 640-assert | ingen | Roborazzi fanger frame 0; animation skal advances |
| `d0-tokens` | `Theme.kt:363-367`, `IronLogTextField.kt:26-27`, `IronLogConfirmDialog.kt:71-74` | `ui-measure`: feltkant ≥3,0:1 mod feltflade; `DestructiveFill` ≥4,5:1 med hvid og ≥3,0:1 mod surface; `verifyDesign` grøn | ingen | Mange goldens ændres; re-record først efter fase 1 |
| `d0-footer` | `PostSessionFlashScreen.kt:121-165`, `AiExportScreen.kt:553-561`, `EditExerciseScreen.kt:184-196`, `VolumeCockpitScreen.kt:195-207`, `TrainingProgramListScreen.kt:299` | fast footer har synlig topkant; indhold har bundpadding; intet element ligger under FAB ved scroll-top; 640dp/1,3-test | `d0-tokens` | dobbeltpadding; overlay vs inset |

### Fase 1 — Kontrolsprog og tilstande

| Spor | Artefakt | Accept | Afhængigheder | Risiko |
|---|---|---|---|---|
| `d1-controls` | `IronLogTextField.kt`, `QuickExercisePickerSheet.kt:380-411`, `ExerciseLibraryList.kt`, `BrandPickerBottomSheet.kt:147-182`, `EditExerciseScreen.kt:205` | alle interaktive felter/rows har ≥3:1 kant eller fyld+flueben; uvalgt række har tomt valgfelt; Save er disabled ved tomt navn/muskel; begge temaer | `d0-tokens` | for mange filer; del hvis >800 linjer |
| `d1-destructive` | `ExerciseGridCard.kt:477-492`, `EditExerciseScreen.kt:230-254`, `AiExportScreen.kt:133-142`, `IronLogScaffold.kt:185-196`, `BackupScreen.kt:183-199` | ingen destruktiv handling deler række med primær; alle har confirm eller undo; Delete-titel navngiver workouten; `DestructiveFill` | `d0-tokens` | #4 forbyder swipe-for-log, ikke swipe-to-delete; vælg overflow |
| `d1-state` | `DateStrip.kt:128-143`, `WorkoutSetRowComponents.kt:504-520`, `WorkoutCalendarComponents.kt:180-205`, `VolumeCockpitPanels.kt` | ✓ kun gennemført; valgt = flade; aktiv/færdig/næste sæt har form+farve+ikon; in-band har ord; begge temaer | `d0-tokens` | #22/#25 kræver ejerbeslutning |

### Fase 2 — Aktiv træning

| Spor | Artefakt | Accept | Afhængigheder | Risiko |
|---|---|---|---|---|
| `d2-numpad` | `WorkoutCalendarScreen.kt:536,717`, `NumpadFitTest.kt:233-245`, `ExerciseGridCard.kt:261-274` | 640dp: aktiv sæt-række bund ≤ numpad-top; Add exercise er synlig/scrollbar; Target ikke klippet ved 360dp; #55-layout uændret | `d1-state` | scroll/IME; rør ikke 4×56dp |
| `d2-session` | `WorkoutSetRowComponents.kt:504-520`, `ScaffoldBars.kt:183-190`, `WorkoutSessionComponents.kt`, `WorkoutSessionScreen.kt` | færdigt sæt er dæmpet men redigerbart; næste sæt tydeligt; Skip neutral/+30 tonal; Undo har flade; tests | `d1-state` | #20/#25 låst |
| `d2-copy-empty` | `CopyHistoryBottomSheet.kt:159-218`, `WorkoutSessionComponents.kt:88-124`, `WorkoutCalendarComponents.kt:107-121` | udvidet række viser metadata/øvelser + Copy; ingen byte-identisk golden; tom tilstand = én CTA + tekstlinks | `d0-golden`, `d1-state` | #33 bevarer tekstlinks |

### Fase 3 — Program, builder og cockpit

| Spor | Artefakt | Accept | Afhængigheder | Risiko |
|---|---|---|---|---|
| `d3-program` | `TrainingProgramListScreen.kt:108-124,299`, `ExerciseLibraryScreen.kt:369` | FAB dækker intet kort ved scroll-top; én fyldt primær; ingen hængende separator; dagchips opsummeres | `d1-state` | #59 (Activate) kræver ejerbeslutning |
| `d3-builder` | `ProgramBuilderDayTabs.kt:111-143,227-233`, `ProgramBuilderExerciseCard.kt:386-419`, `ProgramBuilderSheets.kt:286`, `ProgressionUtils.kt:117` | dag 2 ikke klippet; valgt parameterflise har primary-kant; back-off-ladder; 0 hits “Block default” | `d0-tokens` | mange filer; #23/#26 |
| `d3-cockpit` | `WorkoutCalendarComponents.kt:180-205`, `VolumeCockpitScreen.kt:195-207,439-447`, `VolumeCockpitPanels.kt` | 4 muskler læsbare ved 360dp/1,3; loading skeleton; in-band-copy entydig; over-mål kontinuert til faktisk med tick ved mål; footer-kant | `d1-state` | #25/#56 |

### Fase 4 — Progress, AI, settings og dækning

| Spor | Artefakt | Accept | Afhængigheder | Risiko |
|---|---|---|---|---|
| `d4-progress` | `ProgressScreen.kt:279-290,316-335,345-346,554-561,617-623`, `LogBodyweightSheet.kt:157-164` | +4,0 kg ses som hældning; 12W klippes ikke ved 1,3; datoer har måned; Bodyweight har +/chevron; fremad-pil disabled ved Today | `d1-state` | #52 (fælles skala) kræver ejerbeslutning |
| `d4-ai-settings` | `AiExportSections.kt:286-288,362-406`, `MetricHelpSheet.kt:69`, `BackupScreen.kt:149-177`, `BackupAgeLine` | årstal ved årsskifte; Analyze synlig/deaktiveret; diff har Før/Ny; backupalder relativ+absolut; to Restore-navne adskilt | `d0-tokens` | #30/#36 udskyder backupstatistik |
| `d4-coverage` | `app/src/test/java/.../screenshots/` | fontScale 1,3 for alle hovedskærme; mørk+lys for alle tilstande; ingen utilsigtet byte-identisk golden; fuld port + re-record | alle | re-record kræver ejerens telefon-test |

### Fase 5 — Resterende bekræftede P2/P3

| Spor | Artefakt | Accept | Afhængigheder | Risiko |
|---|---|---|---|---|
| `d5-polish-a` | Today/Log/Calendar: resterende P2/P3 fra `fundregister-2026-10-27.md` | hvert ID har dom `byg` og en synlig før/efter-golden; ingen falsk præmis genåbnet | fase 2 | spredte smårettelser; hold per skærm |
| `d5-polish-b` | Program/Builder/Cockpit/Library: resterende P2/P3 | samme | fase 3 | kan overskride 800 linjer; del efter skærm |
| `d5-polish-c` | Progress/AI/Settings/Sheets: resterende P2/P3 | samme | fase 4 | testboards og fixtures holdes ude |

## 5. Fravalg

- **Ikke alle 230 blindt.** Alle fund, der er **reelt bekræftet** mod koden, medtages — også P2/P3. Falske præmisser, komponent-crops, mock-data, testboards og debugskærme udgår.
- **Ingen ny palette.** Kun roller og `DestructiveFill`; tekstfarver og de målte tekstpar ændres ikke.
- **Ingen genåbning af låste C1-valg uden ejerens svar:** #22/#51 (dato), #25 (baseline→target), #52 (sparkline), #55 (numpad 4×56dp), #59 (Activate), #33 (tom-dagslinks), #26 (tavlerne) er nu erstattet eller præciseret af #64–#70.
- **Ingen “Open cockpit” i Log** (#60); kun Builderens levende indgang.
- **Ingen swipe-to-delete**; #4 fjernede swipe-for-log, og sletning skal være en bekræftet handling.
- **Ingen `connectedAndroidTest`.** Telefonen er ejerens live database; sluttest følger `run-ironlog`.

## 6. Ejerbeslutninger 2026-10-27

| # | Beslutning | Konsekvens |
|---|---|---|
| A | Valgt dato = flade uden ✓ | #64; ✓ kun gennemført |
| B | Muskelbar = 2×2 | #65 |
| C | Farehandlinger = overflow + bekræftelse | #66 |
| D | Activate = tonal; én fyldt primær | #67; erstatter #59 |
| E | Sparkline = egen skala + slutpunkt | #68; erstatter #52 |
| F | Alle reelt bekræftede fund medtages | #69; P2/P3 med i fase 5 |
| G | Farveroller, ikke ny palette | #70; `ControlOutline`, `SelectedOutline`, `CardBorder`, `DestructiveFill`, `WarningIndicator` |

**Status 2026-10-28:** Alle faser 0–5 er bygget og flettet i 33 grene; porten er grøn (1446 tests/152 suites, 0 røde goldens af 190). Se `implementation_log.md` og `owner_decisions.md` #64–#72. Næste: ejerens telefon-test og fletning til `main` (#36).
