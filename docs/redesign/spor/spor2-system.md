# Holistic System Review — IronLog (redesign-tilstand, spor 2)

Kørsel: 2026-10-22 · `main` @ `1a26148` · Baseline: ingen (redesign-tilstand, ingen DELTA)
**Ingen enhed rørt. Ingen kode skrevet. Intet build kørt.** Skill: `.agents/skills/holistic-app-review/SKILL.md` §Redesign-tilstand.
Ikke læst før egne fund: `docs/system-review/`, `docs/product-review/`, `docs/**/qa-report.md`, `docs/**/handoffs/`. Sektion "Afviger fra tidligere review" er ikke skrevet (tidligere rapporter ikke læst i denne runde).
Alle stier relative til `app/src/main/java/com/example/mymenuapp/` medmindre andet står. Adfærd er udledt af kode; intet er set på telefon → enhedsadfærd `[UMÅLT]`.

---

## 1. Dom

**C+** — Domænelag, transaktioner, haptik og sheet/dialog-komponenter er solide. Navigationsmodellen er det svage led: system-back på Log er kapret, et fuldskærms-overlay (Volume Cockpit) mangler back-håndtering, hviletimeren forsvinder uden for Log, og tab-markering lyver for skærme med to indgange. Design-systemet er stramt på farve/typografi (håndhævet maskinelt) men har ingen spacing-skala, tre top-bar-mønstre, tre tab-mønstre og fem øvelsesvælgere.

Optælling: **0 Kritisk / 7 Høj / 13 Mellem / 6 Lav**.

## 2. Søjler

| Søjle | Status | Kerne |
|---|---|---|
| 1 Brugerrejse | RISIKABEL | SYS-01..05, 08, 09, 12 |
| 2 Domæne | GOD | Rene `object`-motorer; to lagbrud (SYS-22) |
| 3 Data/offline | GOD med huller | 14 `withTransaction`; Log-cache ikke reaktiv (SYS-06); restore uden sikkerhedskopi (SYS-07) |
| 4 Design-system | RISIKABEL | Farve/sp håndhævet; spacing, mønstre og DESIGN.md-drift ikke (SYS-10, 11, 13–17) |
| 5 Test (kun som redesign-begrænsning) | BEGRÆNSENDE | 68/70 goldens røde, 130 tekst-selektorer, 0 testTags (SYS-19, 20) |

---

## 3. Fund

| ID | Alvor | Søjle | Titel | Evidens | Konsekvens | Anbefaling |
|---|---|---|---|---|---|---|
| SYS-01 | Høj | 1 | System-back kapret på Log | `ui/screens/training/log/WorkoutSessionScreen.kt:94-96` `BackHandler(enabled = true)`; `onGoToToday` = `requestScrollToToday()` (`WorkoutCalendarScreen.kt:498`); pager `beyondViewportPageCount = 2` (`WorkoutCalendarScreen.kt:625`) | På dagens side kan back aldrig forlade appen (Log er `startDestination`, `nav/TrainingProgramNavHost.kt:38`). Med ulogførte sæt viser back "Leave this session? Jump to today" — også når man står på i dag. Op til 5 komponerede sider registrerer hver sin handler; den sidst komponerede vinder, ikke nødvendigvis den synlige `[UMÅLT]` | Én BackHandler på skærmniveau, aktiv kun når `currentPage != today`; ingen bekræftelse ved spring (intet går tabt, jf. dialogens egen tekst `:193`) |
| SYS-02 | Høj | 1 | Volume Cockpit uden back | Overlay via early-return `ProgramBuilderScreen.kt:181-188`; 0 `BackHandler` i `ui/screens/training/volume/` (grep `BackHandler(` → kun Log/EditExercise/Builder) | System-back i cockpittet popper hele Builder-ruten til Program-listen i stedet for at lukke cockpittet; builderens `isDirty`-flush (`:196`) er ikke registreret under overlay → debounced ændring kan gå tabt `[UMÅLT]` | Gør cockpittet til egen rute (`Screen.VolumeCockpit(programId)`) eller BackHandler → `closeVolumeCockpit()` |
| SYS-03 | Høj | 1 | Hviletimer kun synlig på Log | `nav/IronLogScaffold.kt:100-103` (`logViewModel` = null uden for Log-grafen), `:156` `timerBarVisible = logViewModel != null && …` | Atleten der tjekker Analytics/Program under pause mister nedtællingen i appen (kun notifikation fra `WorkoutTimerService`) | Timerbar global (læs `TimerManager` direkte, den er `@Singleton`, `domain/TimerManager.kt:29`) |
| SYS-04 | Høj | 1 | Tab-markering lyver ved dobbelte indgange | `nav/IronLogScaffold.kt:390-403`: `AiExport` lyser Analytics, `Backup` lyser Settings; indgange: AI fra Analytics `TrainingProgramNavHost.kt:117` + Settings `:128`; Backup fra Settings `:127` + Log `:58` (`PostSessionFlashScreen`, `BackupAgeLine`); `onClick` gør intet når `isSelected` (`:411`) | Fra Settings→AI Coach lyser Analytics; tryk på Analytics gør intet. Fra Log→Backup lyser Settings. Tryk på aktiv fane popper ikke til roden (Builder→Programs-fanen = no-op) | Én indgang pr. destination; marker fanen efter back-stakkens rod, ikke destinationstype; reselect = pop til rod |
| SYS-05 | Høj | 1 | Fem øvelsesvælgere | `QuickExercisePickerSheet.kt:73` (Log), `AnalyticsHeaderAndKpiComponents.kt:458`, `AiExportExercisePickerSheet.kt:40`, `KeyLiftPickerSheet.kt:40`, Library-rute i selection mode fra Builder (`ProgramBuilderScreen.kt:273`) | Samme opgave, fem interaktioner (sheet vs. fuldskærm, enkelt- vs. flervalg, forskellig søgning/filtre). Builder bruger fuldskærms-Library, Log bruger sheet | Én `ExercisePicker` (sheet) med `single/multi` + "Create exercise"; Library-tabben kun til katalogpleje |
| SYS-06 | Høj | 3 | Log-sidecache reagerer ikke på ændringer fra andre skærme | Cache = engangsindlæsning (`WorkoutPageLoader.kt`), invalidering kun ved egne handlinger + periodiseringsskift (`WorkoutSessionViewModel.kt:950-960`); 0 træf `InvalidationTracker`; ON_RESUME kalder kun `refreshToday()` (`WorkoutCalendarScreen.kt:146`, `WorkoutSessionViewModel.kt:2282-2287`); VM overlever fanebytte (`saveState = true`, `IronLogScaffold.kt:414-417`) | Omdøbt øvelse/ændret increment i Library, AI-patch eller backup-restore vises ikke på allerede indlæste Log-sider før de evictes (30 sider, `:367`) `[UMÅLT]` | Observer `planned_*`/`exercises` via Room-Flow eller invalider hele cachen ved retur til fanen |
| SYS-07 | Høj | 3 | Restore uden sikkerhedskopi | `data/repository/BackupRepository.kt:114-129` clear-all + insert; dialog `data/backup/BackupScreen.kt:81-91` "Current data replaced" | Ét fejltryk på forkert fil erstatter hele den live træningsdatabase uden vej tilbage; DataStore-præferencer følger ikke med | Automatisk eksport til app-privat fil før `restore()`, og "Undo restore" i snackbar |
| SYS-08 | Mellem | 1 | Opret øvelse findes ikke i Log-flowet | `QuickExercisePickerSheet` har ingen create-handling (grep `Create\|onCreate` → 0); Log-lytter på `selected_exercises` (`TrainingProgramNavHost.kt:46-53`) har ingen afsender (eneste `set` er Library→`previousBackStackEntry`, kun nået fra Builder `:165`) | Mangler øvelsen midt i passet: forlad Log → Library-fanen → Edit → tilbage → genåbn picker | "Create exercise" i pickerens tomme søgning; slet død lytter |
| SYS-09 | Mellem | 1 | Tom dag: 4 knapper, uklar betydning | `WorkoutCalendarComponents.kt:77-107`: titel "Rest day" også for fortid uden log; "Plan Workout" (fortid) anvender næste programdag (`WorkoutCalendarScreen.kt:676-683`), men "Plan Workout" (fremtid) bygger tom session (`:690`) | Samme label, to handlinger; "Start" vs. "Import Template" overlapper | Én primær ("Start <dagnavn>"), én sekundær ("Andet…" → sheet med tom/kopi/skabelon) |
| SYS-10 | Mellem | 4 | Ingen spacing-skala | DESIGN.md:63-68 definerer xs–xl; `Theme.kt` har kun `ScreenPadding`, `SheetGutter` m.fl. (`:374-381`); ~900 rå `N.dp` i `ui/`+`nav/` (8.dp ×199, 4.dp ×139, 16.dp ×93, 12.dp ×85; off-grid 3/5/6/10/14/18/1.5) | Afstand kan ikke ændres centralt; redesign skal røre hver fil. `designRules` fanger farve og sp, ikke dp | `Spacing`-objekt i theme + designRule for rå dp i padding/spacedBy |
| SYS-11 | Mellem | 4 | Tre top-bar-mønstre | Global bar kun for Log (`IronLogScaffold.kt:207-336`), egen `CompactIndustrialTopBar` i 7 skærme, Analytics egen `AnalyticsHeader` (`AnalyticsScreen.kt:264`) | Forskellig højde/handlingsplacering pr. fane; Log-handlinger (Edit targets, Delete) bor i scaffold, ikke på skærmen | Hver skærm ejer sin top-bar via én komponent; scaffold kun nav + globale bars |
| SYS-12 | Mellem | 1 | Bundbarens synlighed følger 4 forskellige regler | `IronLogScaffold.kt:137-141`: skjult på EditExercise, på Builder når en dag er udvidet, på Log under rapport (`WorkoutSessionViewModel.kt:422-425`), ellers vist (også på AiExport/Backup/Builder) | Uforudsigelig chrome; fuldskærmsredigering har nav synlig nogle steder og ikke andre | Regel: push-skærme (detalje/editor) skjuler nav; rødder viser den |
| SYS-13 | Mellem | 4 | Fire rå `AlertDialog` uden for dialogsystemet | `ProgramBuilderDayHeader.kt:178`, `ProgramBuilderGridAndSheets.kt:458`, `TrainingProgramListScreen.kt:396`, `VolumeCockpitScreen.kt:663` — alle `containerColor = SheetContainer`, mens DESIGN.md:146 og owner-beslutning SL-A2 siger `DialogContainer` | Mørk dialogflade afviger fra `IronLogConfirmDialog`; `TextButton`-dismiss mod tonal pill | `IronLogDialog` (input/info) ved siden af confirm; migrer de fire |
| SYS-14 | Mellem | 4 | Tre tab/segment-mønstre, to chip-komponenter | `AiExportScreen.kt:314` `TabRow`; `ExerciseNotesSheet.kt` `PrimaryTabRow`; `AnalyticsHeaderAndKpiComponents.kt` `SegmentedButton`; `IronLogFilterChip` vs `IronLogSheetFilterChip` (`ui/components/ChipColors.kt`, `IronLogBottomSheet.kt`) | Samme valg ser forskelligt ud pr. skærm | Én segmentkomponent (2–3 valg) + én tabkomponent (>3); én chip |
| SYS-15 | Mellem | 4 | Info/hjælp i to former | `MetricHelpSheet` (sheet) vs `TargetCalculationInfoDialog` (`VolumeCockpitScreen.kt:661`) og `BackoffSetsInfoDialog` (`ProgramBuilderGridAndSheets.kt:458`) | Forklaringer åbner som sheet ét sted, dialog et andet | Hjælp = sheet overalt |
| SYS-16 | Mellem | 1 | Navne på samme ting skifter | "AI Coach Studio" (`AiExportScreen.kt:311`) vs "AI export" (`SettingsScreen.kt:191`, `AnalyticsScreen.kt:288`); "session" og "workout" blandet i UI-strenge (fx "Edit finished session?" `IronLogScaffold.kt:179`, "Delete workout" `:329`, "Leave this session?" `WorkoutSessionScreen.kt:192`) trods LX27-kommentar `WorkoutCalendarComponents.kt:87` | Usikker mental model | Ordliste: ét navn pr. begreb, håndhævet ved review |
| SYS-17 | Mellem | 4 | Rå exception-tekst i UI | `"Swap failed: ${e.localizedMessage}"` (`WorkoutSessionViewModel.kt:2941`), "Failed to save workout: ${e.localizedMessage}", "Failed to create session: …" (grep) | Teknisk tekst til atleten | Faste fejltekster + retry-handling |
| SYS-18 | Mellem | 4 | Timer-tick recomposer skærmrødder hvert sekund | `WorkoutCalendarScreen.kt:123` `timerState` læst i rodscope (nøgler i `:129`); `IronLogScaffold.kt:153-155` læst i scaffoldens rod | Under hvile recomposes Log-roden og hele scaffolden 1×/s mens atleten logger `[UMÅLT — ingen Layout Inspector-måling]` | Læs `secondsRemaining` kun i `RestTimerBar`; 10-s-advarsel som `snapshotFlow` i en effekt |
| SYS-19 | Mellem | 5 | Golden-porten er i praksis slukket | `docs/baseline.md` §3: 68/70 røde; `[UDFORDRER docs/modalsheets/owner_decisions.md:8]` "re-record af goldens for runde 2 droppes helt" | Ingen visuel regressionsbeskyttelse ind i et redesign; hver ny rød golden er usynlig blandt 68 | Re-record alle goldens som rundens første commit, før redesign starter |
| SYS-20 | Mellem | 5 | UI-tests bundet til copy | 130 `onNodeWithText/hasText`-selektorer, 0 `testTag` i `app/src/test` (grep) | Enhver ordlyds- eller sprogændring bryder tests uden adfærdsændring | Semantiske tags på kontroller før copy-redesign |
| SYS-21 | Mellem | 3 | Megafiler i redesign-stien | `WorkoutSessionViewModel.kt` 3.402 l. (62 metoder, 16 StateFlows/stateIn), `AnalyticsScreen.kt` 2.372, `AnalyticsViewModel.kt` 1.242, `AiExportScreen.kt` 1.193, `ProgramBuilderViewModel.kt` 1.169, `ProgramBuilderScreen.kt` 1.067 (`wc -l`) | Redesign af Log/Analytics kræver indgreb i én VM, som scaffold også holder (`IronLogScaffold.kt:102`) | Udskil timer-, survey- og picker-tilstand fra WSVM før UI-redesign af Log |
| SYS-22 | Lav | 2 | `domain/` importerer UI | `domain/AnalyticsCalculator.kt:3` (`ExerciseWithSets` fra `WorkoutSessionViewModel.kt:115`), `domain/ai/AiReportEngine.kt:12` (`ui.components.formatSignedRpeDev`) | UI-model kan ikke ændres uden at røre domæne | Flyt `ExerciseWithSets` og formatter til `domain/` |
| SYS-23 | Lav | 1 | Død navigationsparameter | `selected_program_id` sættes (`TrainingProgramNavHost.kt:72`), 0 læsere (grep); `AiExport.programId` altid `-1L` (`:117,:128`) og ikke læst i `AiExportViewModel` | Vildledende kontrakt | Slet |
| SYS-24 | Lav | 4 | DESIGN.md beskriver komponenter der ikke findes | `NumericKeypad` (DESIGN.md:125,152; 0 træf, hedder `CustomNumpad`), polygon-badges via graphics-shapes (DESIGN.md:131-133; 0 imports, men dependency `app/build.gradle.kts:98`); frontmatter `label` = Mono (DESIGN.md:51) mod `labelSmall` = Inter (`Theme.kt:249-250`) | Spec og kode divergerer; redesign-agenter bygger efter forkert kilde | Generér komponentafsnit fra kode eller slet; fjern ubrugt dependency |
| SYS-25 | Lav | 4 | To ikonfamilier | Material 167 træf / Lucide 66 (grep); nav-ikoner Material (`nav/BottomNavDestination.kt:3-12`), indhold blandet | Ujævn stregvægt | Vælg én familie |
| SYS-26 | Lav | 4 | Selvmodsigende/forældede kommentarer på redesign-flader | `AnalyticsScreen.kt:312` "Pinned in AnalyticsHeader" (kortet er et LazyColumn-item); `IronLogScaffold.kt:401` "Analytics-tandhjulet" (ikonet er `Memory`, `AnalyticsScreen.kt:287`); PROJEKTKORT `Theme.kt` 917 l. (faktisk 631) | Agenter handler på forkerte præmisser | Slet ved næste redigering |

### Udfordringer af husregler
| Markering | Begrundelse |
|---|---|
| `[UDFORDRER DESIGN.md:94]` "Høj kontrast" + "Heavy Forge"-æstetik som facit | Brugerens opgave på gulvet er hurtig sætlogning; målbar kvalitet er antal tryk pr. sæt, back-forudsigelighed og timer-synlighed (SYS-01/03), ikke æstetik. Behold kontrastkrav, drop navnet som designmål |
| `[UDFORDRER DESIGN.md:159]` TICK på "hver eneste afsluttede handling" | 176 `perform`-kald mod 161 `onClick = {`: haptik er allerede tættere end klik. Etableret praksis: haptik på tilstandsskift og fejl, ikke på navigation/menuvalg |
| `[UDFORDRER DESIGN.md:162]` ≤ 200 ms | `AnimatedContent` uden spec (`WorkoutCalendarScreen.kt:666-668`, default fade) og `slideInVertically` default-spring på numpad (`:743`) overholder det ikke i dag; reglen bør enten håndhæves maskinelt eller slettes |
| `[UDFORDRER nav/BottomNavDestination.kt:79-85]` Settings som egen fane | Settings-skærmen har 6 rækker i 3 kort (`SettingsScreen.kt:82,108,165`); en fane til sjældne valg koster en af fem pladser. Library er ligeledes katalogpleje |
| `[UDFORDRER nav/IronLogScaffold.kt:162]` (LX22) Finish i både bundbar og top-menu | Dobbelt indgang til samme irreversible flow; bundbaren er nok |

---

## 4. Synergier & døde vinkler
- **Uudnyttet:** `TimerManager` er `@Singleton` (`domain/TimerManager.kt:29`) men bindes til Log-VM i scaffold (`IronLogScaffold.kt:104-120`) — global timer kræver ingen ny logik.
- **Tværgående modstrid:** muskelmål redigeres fra Log-menu "Edit targets" (`IronLogScaffold.kt:285`, `WorkoutCalendarScreen.kt:365`) og fra Volume Cockpit (`VolumeCockpitScreen.kt:644`) — samme sheet, to kontekster, to back-adfærd.
- **Readiness på to faner:** `CoachCornerCard` (helkrops-readiness) ligger på Exercise-fanen (`AnalyticsScreen.kt:316`), `ReadinessCard` på Whole Body (`:390`).

## 5. Bevar / fjern

| Bevar | Evidens |
|---|---|
| Optimistisk sæt-toggle med serialiseret DB-kø og NonCancellable drain | `WorkoutSessionViewModel.kt:427,681-710` |
| Atomisk afslutning med snapshot-felter | `data/repository/LoggingRepository.kt:629-643` |
| Timer-deadline i DataStore (overlever procesdød) | `domain/TimerManager.kt` + `UserPreferencesRepository` |
| Sheet-skal + confirm-dialog som fælles komponenter (19 / 16 filer) | `ui/components/IronLogBottomSheet.kt`, `IronLogConfirmDialog.kt` |
| Maskinelt håndhævede farve/sp-tokens og TouchRole-semantik | `gradle/design-rules.gradle.kts`, `ui/theme/Haptics.kt:55` |
| Rene domænemotorer (`ProgressionEngine`, `domain/volume/`) | `domain/` |
| Backup-version-afvisning før clear | `BackupRepository.kt:104-110` |
| Numpad med kolonne-echo og Next/Done | `WorkoutCalendarScreen.kt:739-800` |

| Fjern / erstat | Evidens |
|---|---|
| Volume Cockpit som overlay → rute | `ProgramBuilderScreen.kt:181-188` |
| Pager-lokal BackHandler | `WorkoutSessionScreen.kt:94` |
| 4 af 5 øvelsesvælgere | SYS-05 |
| Dobbelte indgange: AI (Settings), Backup (Log), Finish (top-menu) | `TrainingProgramNavHost.kt:58,128`; `IronLogScaffold.kt:251-272` |
| Settings-fanen (flyt til overflow/profil) | `nav/BottomNavDestination.kt:26-33` |
| "Continue" på programrækken (dublerer Log-fanen) | `TrainingProgramListScreen.kt:488-497` |
| Død kode: Log-`selected_exercises`-lytter, `selected_program_id`, `AiExport.programId`, graphics-shapes-dependency | `TrainingProgramNavHost.kt:46-53,72`; `nav/Screen.kt:39`; `app/build.gradle.kts:98` |
| Rå `AlertDialog` ×4, `TabRow`/`PrimaryTabRow`-varianter, `IronLogSheetFilterChip`-dublet | SYS-13, SYS-14 |
| CSV-eksport fra session-rapport (tredje eksportvej ved siden af backup og AI) | `WorkoutSessionViewModel.kt:3354-3379` |

## 6. Prioriteret plan
1. **Før redesign:** SYS-19 (re-record goldens), SYS-20 (testTags), SYS-07 (sikkerhedskopi før restore).
2. **Navigation:** SYS-01, 02, 03, 04, 12, 23.
3. **Mønstre:** SYS-05, 08, 11, 13, 14, 15, 10.
4. **Copy/ordliste:** SYS-09, 16, 17.
5. **Struktur under redesign:** SYS-21, 18, 06, 22, 24–26.

## [UMÅLT]
- Al enhedsadfærd (SYS-01 back-handler-vinder, SYS-02 tab af debounced ændring, SYS-06 forældet visning, SYS-18 recomposition-frekvens) er udledt af kode, ikke set på telefon eller i Layout Inspector.
- Porte, testtal og goldens ikke kørt; 68/70 citeret fra `docs/baseline.md` §3.
- Kontrast ikke målt.

Gemt i: C:/Users/vvvvv/AppData/Local/Temp/claude/e--Ironlog/36b1113a-c61d-42b8-92a4-e021d08222ee/scratchpad/redesign/spor2-system.md
