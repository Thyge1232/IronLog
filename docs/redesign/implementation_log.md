# Redesign — implementation_log

## Køreplan C1 (målbillede v3, fastlåst #26)

Én runde = 1–2 rækker; rækkerne køres under mandat #28/#29 uden ejer-"Go" og lukkes i samme commit som fletningen (`levering-og-efterproevning`). Facit = tavlerne i `handoffs/maalbillede-v3/`; afvigelse = kandidatfund. Ingen ny logik (RD-R1/R2); mutation pr. S-række: ingen logik ændret.

| ID | Trin | Facit (tavler) | Artefakt | Accept | Afh. | Status |
|---|---|---|---|---|---|---|
| T1a | M3-farveroller (2 × 36), warning*/activeCell*, hjørneradier | `Fundament.dc.html` | `ui/theme/Theme.kt`, `DESIGN.md`, `app/build.gradle.kts` (`checkDesignSync`) | `verifyDesign` grøn bortset fra goldens; røde goldens talt i `baseline.md` §3 | — | [LUKKET 2026-10-24 — `6ef82af` + reviewer-fix `3489592`; 75/75 goldens røde, baseline §3] |
| T1b | Roboto Flex variabel (`res/font`, GRAD −25 mørkt, vægte 500/650/800, `tnum`) + motion-tokens; **intet gammelt tilbage**: `DESIGN.md` omskrevet helt fra Fundament (ingen "Heavy Forge"-afsnit), Inter/JetBrains Mono slettet fra `res/font/` | `Fundament.dc.html` (typeskala, bevægelse, grundregler) | `Theme.kt`, `DESIGN.md`, `res/font/` | som T1a; `grep -rn "Inter\|JetBrains\|Heavy Forge\|DataFontFamily" app/src/main DESIGN.md` → 0 | T1a | [LUKKET 2026-10-25 — `337ad3b` + reviewer-fix `97b416e` (vægte 500/650/800 pr. bredde, labelLarge 14/20) + OptIn `8e3f772`; grep → 0; 75 goldens re-recordet `0ef1e94`] |
| T2 | 4dp-gitter som regel i `designRules` | `Fundament.dc.html` (4dp-gitter) | `gradle/design-rules.gradle.kts` | mutation: `10.dp` i en skærmfil → `designRules` rød | T1a | [LUKKET 2026-10-25 — `aa3ac2d`; ratchet 72 linjer/29 filer; mutation `10.dp` → `designRules` rød, `rounded.md` 13dp → `checkDesignSync` rød] |
| K1 | Træningskomponenter: sæt-celle (cirkel → firkant → cookie-9), ugestribe, timer-bar, muskelbar, Undo-snackbar | `C1-Today-v4`, `C1-Today-End`, `Fundament` (træningssemantik) | `ui/components/*.kt` + Roborazzi mørk/lys | nye goldens godkendt af ejer; `detect_antipatterns.py` 0 | T1b | [LUKKET 2026-10-25 — `9a6f5ee` + `7492ea8` + orkestratorrettelse `da76f34` (compile), `a1e68cf` (form uden for lærredet); 1094/109, 0 fejl; 16 goldens AUTO-BESLUTTET `6142a46` (#28); scope #32] |
| K2 | Skeletter: ark, dialog, valg-chips, tom/indlæser | `C1-Sheet-*`, `C1-Dialog-*`, `C1-Log-Empty-*`, `C1-Log-Loading` | `ui/components/*.kt` + Roborazzi | som K1 | T1b | [LUKKET 2026-10-25 — `fc51abc` + goldens `9d06d42`; chips/dialog/skelet/tom = tavlerne; 15 goldens AUTO-BESLUTTET (#28)] |
| R1 | Del `WorkoutSessionViewModel.kt` (3.280 l.; 15 afhængigheder) efter ansvar: timer, input/numpad, undo, survey (`DATAFLOW-OG-RISICI.md:126`) | — | `ui/screens/training/log/*.kt` | ren flyt; `WorkoutSessionViewModelTest`/`WorkoutSessionPageTest` uændrede og grønne; hver fil < 800 l. | — | [LUKKET 2026-10-24 (R1a) — `cadf5b9` + skygningsfix `5cacac6`; VM 3.280 → 2.862] |
| R2 | Del `ProgramBuilderViewModel.kt` (1.234 l.) | — | `ui/screens/training/program/create/*.kt` | som R1 | — | [LUKKET 2026-10-24 — `d2e5b27` + skygningsfix `5cacac6`; VM 1.234 → 995] |
| R3 | Del `AiExportScreen.kt` (1.205 l.) og `AiExportViewModel.kt` (1.074 l.) | — | `ui/screens/analytics/*.kt` | som R1 | — | [LUKKET 2026-10-24 — `8251b84`; Screen 1.205 → 456, VM 1.074 → 972] |
| R1b | Del `WorkoutSessionViewModel.kt` videre (2.862 l.) ved delegering: `persistSetUpdate`, `applyOptimisticSetUpdate`, `addPageToCacheLimited`, `uiMetaFlow` (R1a-afleveringen) | — | `ui/screens/training/log/*.kt` | tests uændrede og grønne; VM < 2.700 l. | R1 | [LUKKET 2026-10-25 — `9edc543`; VM 2.862 → 2.650; mutation `sessionSummary` → 1 rød i `WorkoutSessionPageTest`] |
| R3b | `AiExportViewModel.kt` (972 l.) under 800 ved delegering af `loadData` | — | `ui/screens/analytics/*.kt` | som R1b | R3 | [LUKKET 2026-10-25 — `4e713d9`; VM 972 → 670 (`AiExportDataLoader.kt`); mutation `presetExerciseIds` → 1 rød i `AiExportViewModelTest`] |
| S1 | Today/Log, sæt-editor, hvile + notifikation, efter træning | `C1-Today-*`, `C1-Log-*`, `C1-Set-*`, `C1-Rest-*`, `C1-Post-Session`, `C1-Sheet-Survey`, `C1-Copy-History` | `ui/screens/training/**` (Today/Log) | fuld port én gang; mutation: ingen logik ændret | K1, K2, R1 | [LUKKET 2026-10-25 — `4442019` (Today/Log) + `fd12c03` (sæt/numpad) + `8f61040` (efter træning, survey, kopiér, notifikation); reviewer-fix `b10760c`, `884821d`, `ab916ca`; orkestratorrettelse `height`-import + CopyHistory-test; 1108/110, 0 fejl; 36 goldens AUTO-BESLUTTET `8bda433` (#28); ingen logik ændret] |
| S2 | Program: liste, Builder, redigér øvelse, Cockpit, ark, muskelmål, nyt program, blokskifte | `C1-Programs`, `C1-Builder`, `C1-SlotEdit`, `C1-Cockpit`, `C1-Sheet-Progression`, `C1-Sheet-Periodization`, `C1-Custom-Progression`, `C1-Muscle-Targets`, `C1-Create-Program`, `C1-Dialog-Advance-Block` | `ui/screens/training/**` (program) | som S1 | K1, K2, R2 | [LUKKET 2026-10-25 — `bb4be33` (ark + blokskifte-dialog) + `27113be` (programliste, cockpit, muskelmål) + `d418193` (builder, slot-ark, nyt program); reviewer-fix `8dabd77`, `c487aaa`, `ddf3c13`; 1107/110, 0 fejl; 26 goldens AUTO-BESLUTTET `7c6af6e` (#28); ingen logik ændret; scope #34] |
| S3 | Exercises: bibliotek, opret, vælger, brand | `C1-Library`, `C1-Create-Exercise`, `C1-Picker`, `C1-Brand-Picker` | `ui/screens/training/**` (exercises) | som S1 | K2 | [LUKKET 2026-10-25 — `ac0b513` + `cf0e8ce` (Picker) + reviewer-fix `5d8edc0`; 1074/107, 0 fejl; 23 goldens AUTO-BESLUTTET `46039ee` (#28); ingen logik ændret] |
| S4 | Progress + AI export | `C1-Progress`, `C1-AI-Export`, `C1-AI-Export-Picker` | `ui/screens/analytics/**` | som S1 | K2, R3 | [LUKKET 2026-10-25 — `0bee03d` (Progress) + `ef33df3` (AI export) + reviewer-fix `2e89351`, `67ca79c`; 1084/107, 0 fejl; 15 goldens AUTO-BESLUTTET `79f2874` (#28); ingen logik ændret; "Last block" udgået (#31)] |
| S5 | Settings, Backup, gendannelse | `C1-Settings`, `C1-Backup`, `C1-Dialog-Restore` | `ui/screens/settings/**` | som S1 | K2 | [LUKKET 2026-10-25 — `cf0e8ce`; som S3] |

Reviewer-måling K1 (ejer 2026-10-25): ny Flash- og ny Opus-session reviewer `agents/k1-saetcelle` og `agents/k1-bars` uafhængigt; fanger Flash Opus' rettelser, udvides Flash-review (`AGENTS.md` *Subagenter og modeller*) til flere grentyper. Måling 1 (K1, 2026-10-25): Opus 171 s/104k tokens, 3 rettet + 6 fund; Flash 707 s/97 kald, 10 fund, heraf 6 som Opus ikke havde (bølge-fremdrift, 74dp, Lucide-flueben, ripple-klip, snackbar 12dp, knapflader) og alle Opus' urettede; Flash læste efter Opus' commits → Opus' 3 rettelser ikke sammenlignelige. Næste måling: begge reviewere på builderens hash, Opus committer først efter begge domme. [LUKKET 2026-10-25 — ejer: Flash reviewer på alle grene, `AGENTS.md` *Subagenter og modeller*]

Fravalg: opvarmningssæt (beslutning 9); uden for C1: statistik pr. øvelse i Progress, Import AI-fanen, første kørsel uden program, restore-fejl.

## Åbne kandidater (kode)

Tidligere runder: `docs/arkiv/2026-10-24/redesign-implementation_log-*.md`.

- [FLYTTET 2026-10-29 — telefon; beslutning 6 udgår (#75)] KANDIDAT 2026-10-24 (fra grundlaget §6, arkiveret): beslutning 5 (Save-FAB ved nyt/`isDirty`) og 6 (Cockpit som egen rute) → S2 (delvist lukket 2026-10-25: 5 bygget, "Save program" `ProgramBuilderScreen.kt:294`; 6 åben); LA-02/LA-03 (tommelzone, `nav/ScaffoldBars.kt:53,90`) og LA-11 (delta-chip, Wk N/M) → S1, måles på telefon efter S1. Afgjort af C1: beslutning 1 (#25), 8 (#20), LA-09 (hvile pr. øvelse, standard i Settings; canvas-note `e1`).
- [FLYTTET 2026-10-29 — telefon; kræver data] KANDIDAT 2026-10-24 (telefon, `com.example.ironlog.redesign` efter gendannelse): Progress 6M viser "No PRs recorded in period", mens Hip Thrust e1RM +186.7 kg i samme periode (`ProgressScreen.kt` `PersonalRecordsCard`, `PrCalculator.recent`) `[UMÅLT årsag]`.

## Runde 2026-10-26 — eksterne reviews (bølge 1–2)

  - 1a `p0-session-truth` (`49713b19`, `2c97cd05`, `a13ab208`): vist target-vægt logges, auto-back-offs ryddes ved topændring/undo (udførte bevares), biblioteksdato. +4 tests.
  - 1b `p0-progression` (`d4512459`, `2af062ab`): `nextSessionTargetReps` læses; 0.0 skrives som null. +3 tests.
  - 1c `p0-backup-guard` (`d1ffbca9`, `7a04a561`): tom/fremmed payload afvises før restore; pre-restore-liste/gendannelse. +6 tests.
  - 2b `p1-truth-in-ui` (`55cda6c9`, `8bfc474c`, `5003e486`, `96ef49d5`): Bodyweight altid, Edit, Next session, pre-restore-UI; 6 nye goldens.
  - 2c `p1-ai-safety` (`f4f18b30`, `45b530f3`): intervaller, eksakt brand/dag, alle fejl, uger, engelsk eksport.
  - 3a `p1-ssot-numbers` (`9707fc78`, `97dbb33a`, `0d114b89`, `f0133721`): PR 1–12 reps, kun trænede muskler, neutral KPI; tom target-uge siger "No counted sets".

## Runde 2026-10-28 — bølge 2 (designstyrke, 12 emner)

  - Fase 0: `d0-tokens` (`54046ad3`, `4de55191`), `d0-golden` (`ac0e335e`), `d0-footer` (`ae9e93fe`, `9d2efaa3`), `d0-blocksync` (`f1d79d92`, `63c2f386`).
  - Fase 1: `d1-date` (`b96b7247`), `d1-set-actions` (`0f719505`, `e2697d7e`), `d1-controls` (`6cb14795`, `e8d34eeb`), `d1-edit` (`4dab0f27`, `d682c1c3`), `d1-state` (`e0850cd1`, `593003ab`).
  - Fase 2: `d2-numpad` (`3c63b7ac`, `6d4562c0`), `d2-session` (`68a366d6`, `dd0c666d`), `d2-copydata` (`d908c94a`, `0e480e92`), `d2-copyui` (`cf3a8119`, `041af9e8`).
  - Fase 3: `d3-empty` (`22441036`, `c941217d`), `d3-tabs` (`c706d510`), `d3-card` (`3b23d8c8`), `d3-volume` (`4885b703`, `e43a6263`), `d3-sheets` (`b323f07b`, `ae388830`), `d3-musclebar` (`ea7d9115`), `d3-cockpit` (`74e607ec`, `5f6c7988`), `d3-program` (`6e4123e9`, `a317adbb`).
  - Fase 4: `d4-progress` (`79b7922e`, `9ec491ff`), `d4-ai` (`f9a8bb86`, `7d22ab1c`), `d4-backup` (`5f916a03`, `88ac21ca`), `d4-coverage` (`6af13d66`).
  - Fase 5: `d5-numpad` (`1762f7d4`, `be8d3b23`), `d5-survey` (`db431d9e`), `d5-skeleton` (`a049080b`, `cd4e798f`), `d5-datestrip` (`df9e3152`), `d5-gridcard` (`a0b30665`, `9cf8c353`), `d5-aipicker` (`71b6bae8`, `bac37cf9`), `d5-postsession` (`b4d496b7`, `b87a6e5d`).

## Runde 2026-10-28 — oprydning før telefon-test (#73–#75)

Formål: luk de rettelser, der er besluttet, før ejeren tester på telefonen. Kilde: dommene `dom 2026-10-28` ovenfor. 10 skrivende spor med disjunkte filgrupper; alle fra `redesign`. Hvert spor: `python tools/detect_antipatterns.py` 0 nye hits; hovedtræet kører én fuld port til sidst; ændrede goldens optages efter `golden-godkendelse` (#71).

| Spor | Rettelse | Artefakt (eneste filer) | Accept (kommando → forventet) | Risiko |
|---|---|---|---|---|
| `o-aiexport` | Perioder 4W/12W/6M/1Y + egen periode (#36, #75); `today` følger midnat (L44); slet ubrugt `lastExportDestination` (L52) | `AiExportSections.kt`, `AiExportViewModel.kt`, `AiExportUiState.kt` + test | `grep -n '"7 days"\|"YTD"' AiExportSections.kt` → 0; VM-test: dato skifter → periodens slutdato skifter (rød uden rettelsen) | eksisterende eksporter/præferencer gemt med "7 days"/"YTD" → fald tilbage til 4W |
| `o-analytics` | Slet `blockVerdict` uden flade (L52); PR-mærke `prShape`/success, caption som tavlen (L56) | `AnalyticsViewModel.kt`, `ProgressScreen.kt`, `AnalyticsViewModelTest.kt` | `grep -rn blockVerdict app/src/main` → 0 i `ui/`; testen `:230-253` vendes, ikke slettes | `BlockVerdictCalculator` kan have andre kaldere — grep før sletning |
| `o-timer` | "−30" → synlig tidsknap ("2:00 ▾"), der åbner de eksisterende presets 60–240 s (#75); +30 og Skip bliver | `nav/ScaffoldBars.kt`, `nav/IronLogScaffold.kt` (`onSub30` `:391` fjernes) | `grep -n '"−30"' ScaffoldBars.kt` → 0; golden `k1-resttimer-*` viser tidsknap; tryk → menu med 5 tider | `TimerManager.addTime(-30)` får 0 kaldere — slet kun med grep-bevis |
| `o-volume` | B7-17: titel "Weekly baselines", række "Baseline N · this block M" (#73); `FontWeight.Bold` → 650 (L61) | `MuscleTargetEditorSheet.kt`, `LedgerRowView.kt` | `grep -n "Weekly set targets" MuscleTargetEditorSheet.kt` → 0; stepperen ændrer stadig baseline (#25, test uændret grøn) | omdøbningen må ikke ændre `onSaveTargets`-semantikken |
| `o-program` | "1 + N B" → "1 × 5 + N back-off" som kortet (#35, L62); Bold → 650 (L61) | `ProgramBuilderExerciseCard.kt`, `TrainingProgramListScreen.kt` | `grep -n '" B"' ProgramBuilderExerciseCard.kt` → 0 | låst celle er smal — mål på 360dp-golden |
| `o-exercise` | Brand-række uden Tag-ikon/"Brand"-stil; FAVORITES/ALL BRANDS-sektioner (L50; `favoriteIds` findes `BrandPickerBottomSheet.kt:68`) | `EditExerciseScreen.kt`, `BrandPickerBottomSheet.kt` | `grep -n "Lucide.Tag" EditExerciseScreen.kt` → 0; golden viser 2 sektioner | ingen nye data; mangler et felt → stop og meld |
| `o-log` | Kopi-arket får `today` (L58); slet ubrugt `programName` (L58) | `WorkoutCalendarScreen.kt`, `CopyHistoryBottomSheet.kt`, `PostWorkoutSurveySheet.kt` | `grep -n "LocalDate.now()" CopyHistoryBottomSheet.kt` → 0 | kaldere af `PostWorkoutSurveySheet` sender `programName` — grep alle |
| `o-components` | Skeleton-kant i begge temaer (#74); chip 38 → 40dp (L51); `SetStatusShape` respekterer reduceret bevægelse (L55) | `ui/components/Skeleton.kt`, `ui/components/SetStatusShape.kt`, `ui/theme/Theme.kt` (kun `ChipMinHeight`) | mørk loading-golden viser `CardBorder`; `grep -n "ChipMinHeight = 40.dp" Theme.kt` → 1 | chip-højden ændrer mange goldens — tæl dem i `baseline.md` |
| `o-tests` | Golden med 80dp bundbar (L35); numpad-test fanger Clip (L73); off-grid dp i designsystem-testen (L48) | `CustomNumpadTest.kt`, `DesignSystemScreenshotTest.kt`, ny screenshot-test | mutation: Clip i numpad → testen rød; designsystem-testen 0 hits i `detect_antipatterns.py` | dp-rettelsen ændrer designsystem-goldens |
| `o-tooling` | GRID-ratchet sænker baseline automatisk, når en fil falder (L47) | `gradle/design-rules.gradle.kts`, `gradle/design-rules-grid-baseline.txt` | mutation: fjern ét hit → baselinefilen falder med 1 | rør aldrig loftet opad |

Afhængigheder: alle 10 spor er disjunkte og kan køre parallelt; `o-components` rører `Theme.kt`, så intet andet spor må røre den. Reviewere fordeles efter målt diff (≤ ~800 linjer).

Fravalg: `CompactIndustrialTopBar` (fælles skal, afvist); Cockpit som egen skærm (#75); post-fletningsdata (#36); telefon-fund L40/L41/L45 og B7-18 (telefon-test, ejeren siger til, #75).

- [FLYTTET 2026-10-29 — telefon; fase 0-3 kørt, fletning venter #75] Næste: handleplanen i `fundregister-2026-10-28.md` (fase 0 → 3). Telefon-test og fletning `redesign` → `main`, når ejeren siger til (#75).

## Runde 2026-10-28 — review-kode (review-kode-1/2)

- [ÅBEN — telefon-plan, #92d: ingen telefontest i R5+R6-runden] KANDIDAT 2026-10-29: Notifikationens intent-extras (Go-linjen) er utestede i JUnit; kg verificeres på telefonen (`WorkoutSessionViewModel.kt:362-387`) — telefon-plan.
- [LUKKET 2026-10-31 — 232f376b] EJER 2026-10-31: Datostriben skal kunne swipes sidevejs, så den ruller til forrige/næste uge (i dag er det en fast man–søn-`Row` for den valgte dags uge, `DateStrip.kt:61-72`; uge skiftes kun via pageren under den eller "Jump to date"). Bygges i bølge 3 spor U1 (ejer `DateStrip.kt`); accept: swipe på striben flytter ugen uden at skifte valgt dag, test + golden i begge temaer.
- [LUKKET 2026-10-31 — 0776ff0b] EJER 2026-10-31: Relativ styrke som toggle `kg | ×BW` på Key lifts-kortet — sparklines skifter mellem e1RM (kg) og e1RM ÷ kropsvægt (`1.42×`, delta `+0.08×`); egen skala + slutpunkt pr. løft (#68) bevares; detaljearket følger togglen; valget gemmes i præferencer. Uden vejninger i perioden: "Log bodyweight to see" → vejningsarket; huller > 21 dage brydes (`RelativeStrength.kt:12-32`, i dag kun beregnet for valgt øvelse, `AnalyticsViewModel.kt:205-236`, og ikke tegnet). Bølge 3 spor U5 efter A5 (R7:LOGIC-013); accept: VM-test pr. key lift, goldens begge temaer.
- [LUKKET 2026-10-31 — dec7c4eb] KANDIDAT 2026-10-31 (A1b-review): `WorkoutCalendarScreen.kt:467` sender ikke `completedWorkout` til Post-Session, så R7:LOGIC-007-prefill kun nås fra test → A1a.
- [LUKKET 2026-10-31 — ejer: #1] KANDIDAT 2026-10-31 (A1b-review): efter K3:DATA-05 er en udført back-off ikke auto; un-tick + re-tick af sæt 1 kan tilføje nye back-off-previews oveni den loggede (`WorkoutSessionLogic.kt:108,131-133`).
- [ÅBEN] KANDIDAT 2026-10-31 (A1b-review): åben session med alle øvelser soft-slettet læses som vejningsdag og overskrives uden konflikt (`LoggingRepository.kt:199-200,437-438`, `getExercisesForWorkoutDirect` filtrerer `isDeleted=0`).
- [ÅBEN] KANDIDAT 2026-10-31 (A6-review): collector-stien uden beep (2,5 s-duck) i `WorkoutTimerService.kt:105-110` har ingen test; kun beep-stien måler frigivelse af lydfokus.
- [LUKKET 2026-10-31 — 44df2ecd] KANDIDAT 2026-10-31 (A2-review): `CustomProgressionBottomSheet.kt:353` — `backoffPercentLine` uden `smallestIncrementKg`; procentlinjen gulver stadig 0,1 kg (rest af R7:LOGIC-009) → U3.
- [ÅBEN] KANDIDAT 2026-10-31 (A2-review): `VolumeCockpitScreen.kt:265` — `state?.week == null` dropper stepper-trykket lydløst (ikke nåeligt i dag).
- [ÅBEN] KANDIDAT 2026-10-31 (A2-review): back flusher to gange (`ProgramBuilderScreen.kt:166` leaveScreen + onDispose, `ProgramBuilderViewModel.kt:750`); idempotent, én ekstra skrivning.
- [LUKKET 2026-10-31 — dec7c4eb] KANDIDAT 2026-10-31 (A1c-review): +30 i appen hæver ikke `WorkoutTimerService`'s `restTotalSeconds` (`WorkoutTimerService.kt:224,241,323`), så notifikationens progress står på den gamle total — rest af R7:LOGIC-001 → A1a.
- [LUKKET 2026-10-31 — dec7c4eb] KANDIDAT 2026-10-31 (A1c-review): en øvelses egen hvile (fx 90 s) bliver `restTimerDuration` via toggle-vejen og persisteres som global standard ved næste automatiske hvile (`WorkoutSessionToggle.kt:146`, `WorkoutSessionViewModel.kt:380`) → A1a.
- [LUKKET 2026-10-31 — f6bea9ea] KANDIDAT 2026-10-31 (A1c-review): in-place swap sender ingen `swapUndoEvent`; `SwapUndoPayload` kan ikke udtrykke den (`WorkoutSessionExercises.kt:354-366`; ingen loggede sæt tabes) — rest af K3:DATA-08.
- [LUKKET 2026-10-31 — f6bea9ea] KANDIDAT 2026-10-31 (A5-review): R8:LOGIC-015's "Undo på ExerciseLibraryScreen" efter sletning i editoren er ikke leveret (`EditExerciseScreen.kt:117-122`).
- [ÅBEN] KANDIDAT 2026-10-31 (A5-review): "Update existing" arver formularens `originalIsCustom`, så en built-in kan blive custom (`EditExerciseViewModel.kt:288`; flaget har 0 læsere i dag).
- [LUKKET 2026-10-31 — dec7c4eb] KANDIDAT 2026-10-31 (A5-review): ON_RESUME-reload i `WorkoutCalendarScreen.kt:118-121` dobbelt-læser med `:356` → tjekkes sammen med K3:PERF-05 i A1a.
- [ÅBEN] KANDIDAT 2026-10-31 (A4-review): `latestPlannedByDay` laver 2 DB-kald pr. dag×øvelse ved hver parse (N+1) (`AiExportViewModel.kt:541-552`).
- [LUKKET 2026-10-31 — d675fbb7] KANDIDAT 2026-10-31 (A4-review): forlades Backup mens snackbaren vises, ryddes beskeden ikke og afspilles ved genindgang (`BackupScreen.kt:203-209`).
- [ÅBEN] KANDIDAT 2026-10-31 (A4-review): fejler fallback-rename efter `target.delete()`, er den gamle sikkerhedskopi væk (restore afbrudt, DB urørt) (`BackupRepository.kt:195-197`).
- [ÅBEN] KANDIDAT 2026-10-31 (A1a-review): WorkoutDao.kt:685,709 (getBlockPRsForExercises/getBlockPRForExercise filtrerer kun pw.blockType = :blockType på tværs af makrocyklusser; skemaet har ingen blok-instans-ID).
- [LUKKET 2026-10-31 — 5a09a0d1] KANDIDAT 2026-10-31 (D1-review): ProgramBuilderExerciseCard.kt:395 (setsLocked = backoffStrategy != null) låser kun ved aktive back-offs, mens AiPatchValidator.setsAreLocked og ProgramRepository.updatePeriodization låser alle BLOCK_DEFAULT.
- [LUKKET 2026-10-31 — 1760c1a3] KANDIDAT 2026-10-31 (D1-review): AiReportEngine.kt:110 (programmingNote) og AnalyticsViewModel.kt:371 (defaultKeyLiftIds) bruger ProgressionPreset.valueOf i stedet for ProgressionPreset.fromStored (#83) → D2.
- [LUKKET 2026-10-31 — ea9afb21] KANDIDAT 2026-10-31 (D1-review): FlowChipGroup.kt:20 .lowercase() uden Locale.ENGLISH (K3:HYG-02).
