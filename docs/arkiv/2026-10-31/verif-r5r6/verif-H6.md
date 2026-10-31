# verif-H6 (HEAD a6323ccb) — åbne kandidater i implementation_log + fundregister

Forkortelser: M = `app/src/main/java/com/example/mymenuapp/`, T = `app/src/test/java/com/example/mymenuapp/`.

| ID | dom | fil:linje / måling | handling | fase | filgruppe |
|---|---|---|---|---|---|
| IL-60 | delvist | Bygget: "What the log will show" `M ui/screens/training/program/create/ProgramBuilderExerciseCard.kt:478`; Custom-undertitel med dag `CustomProgressionBottomSheet.kt:97,189-191`; `lastSavedText` er levende `ProgramBuilderHeader.kt:98`. Droppet: Rest days (#85). Åben: "Updated by workout · was N" findes ikke (grep: 0 hits), kræver kolonne på `exercise_slots`. `blockAccent`/`blockAccentContent` har kun deklaration `ui/theme/Theme.kt:406,414` (0 kaldere, grep på app/src) | byg: migration + kolonne for "was N" i migrationsvinduet; slet `blockAccent*` | 2 | `data/local/` (entity + Migration), ProgramBuilderExerciseCard.kt, Theme.kt |
| IL-126 | sandt nu | Sheet-footer-Row har ingen `footerTopEdge()`: `M ui/components/IronLogBottomSheet.kt:109-118`; modifieren findes `ui/theme/Theme.kt:381` og bruges andre steder (`AiExportScreen.kt:572`) | byg: `.footerTopEdge()` på footer-Row (rører goldens, så golden-godkendelse) | 3 | IronLogBottomSheet.kt |
| IL-127 | delvist | Koden beholder 36dp-ikonet: `M ui/screens/analytics/AiExportExercisePickerSheet.kt:73` (`Lucide.ListFilter`). Kravet er en tavlerettelse; tavlen er ikke læst | kun tekst (skill `canvas`) | 3 | canvas |
| IL-128 | delvist | Kodesiden holder: `SheetSectionShape = GroupShape` 16dp `Theme.kt:292`; `formatPercent` giver "85%" uden mellemrum (`Formatters.kt`). Resten (Backup-statistik, Rest days, 48dp, picker-ikon på tavlen) er tavlerettelser, ikke læst/målt | kun tekst (skill `canvas`) | 3 | canvas |
| IL-129 | lukket | Ripple slået fra i fixturen: `T screenshots/coverage/DataStatesScreenshotTest.kt:323-326` (`LocalRippleConfiguration provides null`). Determinisme ikke genmålt (kræver Gradle) | afvis (rettet); luk efter næste golden-kørsel | 3 | – |
| IL-130 | telefon | Intent bygges `M ui/screens/training/log/WorkoutSessionViewModel.kt:373-387`; service-siden testes `T services/WorkoutTimerServiceNotificationTest.kt:101`, men VM-siden (hvilken kg der sendes) har ingen JUnit. kg på telefonen er ejerens test (#92d) | kun test (VM-test på intent-extras) kan tages uden telefon; kg-visning venter | 3 | WorkoutSessionViewModel-test |
| IL-131 | ejerkonflikt #88 | `M data/repository/BackupRepository.kt:186` `writePreRestoreCopy` bruger `buildPayload()` (:65-78), som udelader forældreløse; accepteret i #88 | afvis (accepteret) | – | – |
| IL-132 | sandt nu | `showMetrics = false` før `onSaveMetrics(...)`: `M ui/screens/training/log/PostSessionFlashScreen.kt:122-126`; fejl giver kun snackbar | byg: luk først ved succes, eller behold svarene i state ved fejl | 1 | PostSessionFlashScreen.kt, WorkoutSessionViewModel (onSaveMetrics) |
| IL-133 | sandt nu | Nav sætter `saved_exercise_name` på forrige entry `M nav/TrainingProgramNavHost.kt:213-216`, men kun `ExerciseLibrary` læser den (:166-176); kalenderen (:64-66) har ingen læser | byg: kalender-entry læser nøglen og vælger øvelsen i pickeren | 1 | TrainingProgramNavHost.kt, WorkoutCalendarScreen.kt, ViewModel |
| IL-134 | sandt nu | "Updated by workout · was N": ingen forekomst i M (grep) | dublet af IL-60 | 2 | – |
| IL-135 | sandt nu | Bibliotek `formatComputedKg` 1 decimal (`Formatters.kt:25`, `ExerciseLibraryList.kt:295`); Progress hele tal `formatE1rm = "%.0f"` `M ui/screens/analytics/ProgressScreen.kt:874` | byg: biblioteksmærket til hele tal | 2 | ExerciseLibraryList.kt |
| IL-136 | sandt nu | `IN(:exerciseIds)` `M data/local/AnalyticsDao.kt:459,468`; ingen chunking `data/repository/AnalyticsRepository.kt:452-456`; biblioteket sender alle øvelser `ui/screens/training/exercises/library/ExerciseLibraryViewmodel.kt:129` | byg: `exerciseIds.chunked(900)` i repository | 1 | AnalyticsRepository.kt (+test) |
| IL-138 | sandt nu | SlotEdit "Top set" bruger `slot.rpe` (`ProgramBuilderExerciseCard.kt:560-565`, kaldt :486-490 med `nextSessionReps` men ikke RPE); loggen: `nextSessionTargetRpe` først, så slot `M data/repository/LoggingRepository.kt:421-425` | byg: send næste-sessions RPE ind i `logTopSetLine` | 1 | ProgramBuilderExerciseCard.kt, ProgramBuilderModel/ViewModel |
| IL-139 | sandt nu | `VerdictLine`-Text uden `maxLines`/`softWrap` `PostSessionFlashScreen.kt:757-761`; navnet er `weight(1f)` (:635-643) og får kun resten efter verdict og 64dp-vægt. Pixeltal ved 360dp/2,0 ikke målt | byg: `maxLines=1`/`softWrap=false` på verdict + Roborazzi-fixture ved 2,0 (#93-4) | 2 | PostSessionFlashScreen.kt + ny test |
| IL-140 | sandt nu | `backoffPercentLine` `ProgramBuilderExerciseCard.kt:574-575`: `formatComputedKg(...)` giver "85.0"; `logBackoffLine` trimmer samme sted (:570) | byg: `.trimEnd('0').trimEnd('.')` også her | 3 | ProgramBuilderExerciseCard.kt (+golden) |
| IL-141 | sandt nu | `T screenshots/NumpadFitTest.kt:80-82` faste 56/56/68dp; brugt i `assertNumpadClearsThirdSet` :365-375 | kun test: mål bjælkerne som ved 1,5/2,0 | 3 | NumpadFitTest.kt |
| IL-142 | sandt nu | `FontWeight.SemiBold` `M ui/screens/analytics/ProgressScreen.kt:399,537,641` (399 ikke nævnt i posten) | byg: `FontWeight(650)` (pixel-identisk ifølge posten) | 3 | ProgressScreen.kt |
| IL-143 | sandt nu | `T data/repository/BackupRoundTripTest.kt` har én test (:146, sæt til planned exercise); de tre andre FK-filtre kun i `BackupDaoTest.kt:46,62,82,95` | kun test | 3 | BackupRoundTripTest.kt |
| FR-58a | lukket | Advarslen vises kun `if (!s.hasError)` `M ui/screens/training/volume/VolumeCockpitScreen.kt:456`; fejlflade :472 | afvis | – | – |
| FR-58b | lukket | Ikon-cirklen har fyld + 1dp kant (`outline` i mørkt) `M ui/components/EmptyStates.kt` (`cardBorder(dark)`, `surfaceContainerHigh`). Synlighed ikke genmålt mod golden `log-copy-history-empty-dark` | afvis; mål evt. med ui-measure ved næste golden | – | – |
| FR-59a | sandt nu | Ingen golden `log-notes-discard` (kun `log-notes-history-*`, `T screenshots/coverage/LogStatesScreenshotTest.kt:333,341`); dialogen "Discard note?" findes `M ui/screens/training/log/ExerciseNotesSheet.kt:76,88,109-111` | kun test: ny fixture | 3 | LogStatesScreenshotTest.kt |
| FR-59b | sandt nu | `periodizationSheet()` kaldes uden `followsBlock` `T screenshots/coverage/ProgramStatesScreenshotTest.kt:159-164`; parameteren findes `M …/program/create/ProgramBuilderSheets.kt:540`. Delen "fixtures kopieret" er for vag til at afgøre | kun test: send `BlockSyncSummary` | 3 | ProgramStatesScreenshotTest.kt |
| FR-79a | lukket | `activeCellFill()` + `isActiveRow`: `M ui/screens/training/log/WorkoutSetRowComponents.kt:425-426,554-582` | afvis | – | – |
| FR-79b | sandt nu | Reduceret bevægelse kun som prædikat `statusAnimationEnabled(scale) = scale > 0f` `M ui/components/SetStatusShape.kt:109-110`; ingen test sætter animator-skala 0 (grep `reduceMotion` i T: 0) | kun test: Robolectric med animator-skala 0 | 3 | SetStatusShape-test |
| FR-79c | lukket | Fit-modellen har nav-inset: `T ui/components/CustomNumpadTest.kt:66-71,263-277` | afvis | – | – |
| FR-86a | lukket | AiExport: `navigationBarsPadding` kun når `appBarPadding == 0` `M ui/screens/analytics/AiExportScreen.kt:564-577`; Backup bruger kun `LocalBottomBarPadding` `M data/backup/BackupScreen.kt:238,258` | afvis | – | – |
| FR-86b | lukket | Skip-test ved fontScale 2,0 `T nav/RestTimerBarLayoutTest.kt:77-79` (#90 K4); ikke genkørt | afvis | – | – |
| FR-86c | lukket | KDoc rettet: `M ui/components/LocalBottomBarPadding.kt:7` ("Leveres i IronLogScaffold.kt:345"); linjehenvisningen ikke efterprøvet | afvis | – | – |
| FR-91a | lukket | `enum class RowEmphasis { Normal, MenuOpen }` `M ui/components/IronLogRows.kt:60` | afvis | – | – |
| FR-91b | lukket | `grep SelectionBlueOnTint` i app/src/main: 0 hits | afvis | – | – |
| FR-91c | lukket | `grep wired DESIGN.md`: 0 hits | afvis | – | – |
| FR-108 | telefon | Kræver rigtig rapport fra telefonens data (#92d forbyder telefon-test i runden) | udsat til efter runden | – | – |
| FR-115 | sandt nu | Kun `dayId = 7L` `T data/repository/WorkoutRepositoryTest.kt:33`; filteret `WHERE pw.dayId = :dayId` `M data/local/WorkoutDao.kt:76`; ingen anden test af funktionen (grep) | kun test: fixture med anden dag, assert den ikke tælles | 3 | WorkoutRepositoryTest.kt |
| FR-116 | sandt nu | `app/src/main/res/xml/data_extraction_rules.xml:7-9` (cloud-backup kun `exclude`); samme i `backup_rules.xml:6-8`. Persistens er database + datastore + pre-restore, alle ekskluderet; risikoen er kun fremtidige filer | kun tekst: acceptér, eller whitelist (`<include>`) hvis ejeren vil | 3 | res/xml/*.xml |

Antal: sandt nu 17 · delvist 3 · lukket 11 · telefon 2 · ejerkonflikt 1 (34 rækker: IL 18, FR 16).

## Nye kandidater
- Ingen nye. (`blockAccent*` som død kode er allerede med i IL-60.)

## Kunne ikke afgøres
- IL-127/IL-128: tavlens indhold (canvas) er ikke læst; kun kodesiden er afgjort.
- FR-58b, IL-129: visuel synlighed/determinisme kræver golden-måling eller Gradle.
- IL-139: pixeltal ved 360dp/2,0 ikke målt (kræver Roborazzi-kørsel).
