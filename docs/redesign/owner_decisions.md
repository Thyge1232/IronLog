# Redesign — ejerbeslutninger

Historiske rundebeslutninger (#11–#100) er arkiveret i `docs/arkiv/2026-10-31/owner_decisions-historik-2026-10-31.md`. Grundlag fra 2026-10-24: `docs/arkiv/2026-10-24/redesign-grundlag.md`.

## 1. Faste rammer (ejer 2026-10-22)

| ID | Beslutning |
|---|---|
| RD-R1 | Al træningsdata og alle programmer bevares. Ingen migration eller fjernet flade må slette data; fjernelse af en flade er kun UI. |
| RD-R2 | Progression og periodisering bevares. Frosset under redesign: `domain/ProgressionEngine.kt`, `domain/BlockType.kt`, `domain/ProgressionStrategy.kt`, `adjustStrategyForBlock` (`WorkoutPageBuilders.kt`), `WorkoutSessionFinish.finishWorkout`, `LoggingRepository.completeWorkoutAndProgressTargets`. Ændring kræver egen ejerbeslutning. |
| RD-R3 | Logik-inventar (`docs/redesign/logik-inventar.md`) vedligeholdes; regler uden test får karakteriseringstest. |
| RD-R4 | Husregler (`DESIGN.md`, `PRODUCT.md`, tidligere `owner_decisions`) må udfordres i redesignet; telefon-/datasikkerhed gælder fuldt. |
| RD-R5 | Redesignet bygges som separat app på grenen `redesign` (`applicationId = com.example.ironlog.redesign`, "IronLog Redesign") med egen database. Den gamle app (`com.example.ironlog`, `main`) bevares urørt. |
| RD-R6 | Installation på telefonen kun når ejeren beder om det. |

## 2. Gældende produkt- og designbeslutninger (uddrag af #1–#100)

| # | Beslutning |
|---|---|
| 1 | 4 bundfaner: **Today · Program · Exercises · Progress**. Settings + Backup bag tandhjul/menu i topbar. AI Coach under Progress. |
| 2a/76 | RPE-prefill beholdes; eksplicit næste-pas-RPE bruges når sat, ellers blokkens `baseRpe`. Next på RPE-feltet i numpad logger også sættet. |
| 4/35 | Log: ved udfoldet øvelseskort skjules bundnav, `DateStrip` og `RotationVolumeBar` så sæt-gitteret får maksimal plads; fremtidig dag har ingen Finish-bar; swipe-justering på celler (kg/reps/RPE) bevares. |
| 5/76 | Program Builder: kort pr. øvelse, tryk åbner redigeringsark; auto-save med `"Saving… / Saved HH:MM"` i headeren. |
| 6/75/76 | Volume Cockpit åbnes fra Builderen; viser pr. muskel mål · plan · faktisk for valgt uge (fremtidig uge `"—"`). Deload tæller 0 hårde sæt med forklaringen `"sets under RPE 7 are not counted"`. |
| 10/10b | Brand kun på Machine/Cable; udstyr og brand vises på øvelseskort i Log og Builder. |
| 14/47 | Key lifts viser bedste faktiske løft inden for perioden (`ActualRepPrCalculator` 1–12 reps); Personal records viser e1RM-hændelser (`PrCalculator`). |
| 20/26/27 | **C1 "Slate & Blue"** (`docs/redesign/handoffs/maalbillede-v3/`, `DESIGN.md`, `Theme.kt`): blå `#4C9AFF` på neutral slate, grøn `tertiary` kun på færdige sæt og PR, Roboto Flex med `tnum`, M3 Expressive-former (cirkel → firkant → 9-sidet cookie). |
| 25/77 | Kun primær muskel tæller mod volumenmål; mål = baseline × blok-faktor × rotationsfaktor rundet til hele sæt (`EffectiveWeeklyTarget`); planlagte sæt skaleres ikke med blokkens `volumeMultiplier`. |
| 28/29/71 | **Stående autonomt mandat:** Orkestratoren træffer tekniske og designmæssige valg undervejs, markerer dem `[AUTO-BESLUTTET — kræver ejer-review]` og fortsætter til grøn port; goldens optages med manifest i `docs/baseline.md` §3 og godkendes ved ejerens telefon-test. |
| 55 | Numpad: fire tasterækker à 56dp (288dp tastefelt + echo-stribe). |
| 57 | Enheder: kun `kg` (ingen lb-toggle), altid formateret med `Locale.US`/`Locale.ENGLISH`. |
| 58 | `all`-semantik i `ProgressionEngine.evaluateSession`: PROGRESS kræver at alle styrende sæt klarer reps og RPE, REGRESS at alle misser reps og ligger over target-RPE (`governingSets` vælger topsættet ved back-off-strategier). |
| 64/66/68 | Datostribe: ✓ kun på gennemførte pas, 1dp `SelectedOutline` på valgt dag. Farehandlinger (`Delete sets`, `Delete exercise`) i overflow + bekræftelse. Key-lift-sparklines har egen skala pr. løft + slutpunkt. |
| 88 | Backup-eksport udelader orphan-rækker hvis erklærede forælder mangler; restore forbliver streng (`requireValidIdsAndReferences`). |
| 91 | Agent-worktrees i `E:/workingtree/ironlog-<slug>`; den rigtige træningsdata ligger i `com.example.ironlog`, mens `com.example.ironlog.redesign` må geninstalleres på telefonen. |
| 92/93 | Sidste sæt afslutter ikke passet automatisk (bunden viser `"All sets logged · Finish workout"`). Hviletimer-baren vises på alle faner under aktiv hvile. |
| 96/97 | Øvelsesbibliotekets rækker viser ikke e1RM. Progression-arkets forside viser Block sync, Straight sets, Manual og Custom (Double progression og HIT ligger som Custom-genveje). |

## 3. Aktuelle beslutninger — R7+R8+K3 & Telefontilpasninger (2026-10-31)

| # | Beslutning | Henvisning |
|---|---|---|
| 101 | [AUTO-BESLUTTET — kræver ejer-review] Orkestratoren 2026-10-31: `#100` `"+ Add day"` står fast uden for dag-fanernes scroll-række. | `ProgramBuilderDayTabs.kt:149` |
| 103 | Ejer 2026-10-31: når DeepSeek Go-grænsen nås, overtager en Opus-session i Antigravity Orkestrator-, builder- og reviewer-arbejdet (reviewer altid i ny subagent-session). | `AGENTS.md` §3 |
| 104 | [AUTO-BESLUTTET — kræver ejer-review] Orkestratoren 2026-10-31 (D1): `parseOrNull` samlet i `domain/ProgressionStrategyParser.kt`. | `ProgressionStrategyParser.kt` |
| 105 | Ejer 2026-10-31: op til 20 parallelle agenter ad gangen (kun overlappende filer begrænser); RD-R2-undtagelse godkendt for D1/D2 (`WorkoutSessionFinish.kt` og `ProgressionEngine.kt`). | `AGENTS.md` §3 |
| 106 | Ejer 2026-10-31 (interview): (1) R8/ProGuard slås til i release (`isMinifyEnabled = true` + keep-regler i `app/proguard-rules.pro`; lukker `K3:HYG-03`); (2) `"+ Add day"` bevares som fuld chip fast til højre også ved `1.3×`; (3) relativ styrke-toggle (`kg \| ×BW`) holdes som ViewModel-state i `AnalyticsViewModel` (nulstilles til `kg` ved app-genstart); (4) runden afsluttes ved grøn port med auto-optagne goldens + manifest (#28/#71). | `app/build.gradle.kts:45`, `AnalyticsViewModel.kt` |
| 107 | Ejer 2026-10-31 (telefontilpasninger): (a) på udfoldet øvelseskort fjernes `"Target"`-etiketten, og målplan + preset vises på én linje (`140 kg × 5 @ 8 · Block sync`, `ExerciseGridCard.kt`); (b) `DateStrip` er en glidende `LazyRow` (`DateStrip.kt`); (c) på Progress står undertitlen (`e1RM · change over 12 weeks` / `relative strength · change over 12 weeks`) under `"Key lifts"` (`ProgressScreen.kt`); (d) maskinøvelser har valgfri `startingWeightKg` (`Room version = 44`, `MIGRATION_43_44`), `PlateCalculator` bruger kun skiver ≤ 20 kg (`20, 15, 10, 5, 2.5, 1.25`) og viser kun ekstra kg pr. side på `MACHINE`, når `startingWeightKg > 0` (`PlateCalculator.kt`, `EditExerciseScreen.kt`, `ExerciseGridCard.kt`); (e) øvelsesnavnet øverst i kortets `MoreVert`-menu (`RowMenuHeader` med blyantsikon til venstre) er en genvej til `EditExerciseScreen` (`IronLogRows.kt`, `ExerciseGridCard.kt`, `TrainingProgramNavHost.kt`); (f) `MuscleGroup.FOREARMS` (samt seed-øvelserne `Wrist Curl` og `Reverse Wrist Curl`) er fjernet helt som legacy (`Exercise.kt`, `MuscleGroupTarget.kt`, `ExerciseSeedData.kt`); (g) alle planlagte/uafsluttede pas (`hasUncompletedWorkout`) kan slettes fra topbarens `⋮`-menu og fra tom-tilstanden (`WorkoutSessionState.kt`, `WorkoutSessionViewModel.kt`, `WorkoutSessionScreen.kt`). | `9a0ad3cb`, `4e88b76a` |
| 108 | Ejer 2026-10-31 (interview): alle trend-grafer i appen (i dag kun `E1rmSparkline`: Progress key lifts i kg og ×BW samt `ExerciseDetailSheet`) får aktie-stil: stiplet vandret startlinje ved periodens første værdi, linje + lodret gradient-fyld mellem linjen og startlinjen; `tertiary` ved fremgang (sidste ≥ første), `onSurfaceVariant` ved tilbagegang, aldrig rødt (DESIGN.md:205 består; :289 har undtagelsen). | `ProgressScreen.kt:721` |
| 109 | Ejer 2026-10-31: periodiserings-arkets to tilstande (oversigt og `"Change block or week…"`-editor) samles i én visning: blokstriben er valgbar, ugen rettes i Now-kortet (`‹ n › of max`), og tallene viser valget live; hovedknappen er `advanceLabel(current)` uden ændring og `"Apply <blok>, week <n>"` med ændring (`"Cancel changes"` nulstiller); editor-tilstanden, `"Change block or week…"` og `"Apply block"` fjernes. | `ProgramBuilderSheets.kt:530` |
| 110 | Ejer 2026-10-31 (telefon, sparkline krydser startlinjen): præciserer #108 — linje og gradient-fyld farves pr. side af den stiplede startlinje: over = `tertiary`, under = `onSurfaceVariant`, skift præcis ved krydsningen; fyldet falmer mod startlinjen fra begge sider. Slutpunktet følger `sparklineIsGain`. Før: én farve for hele linjen og fyld kun på den ene side, så en serie der startede højt fik intet fyld. | `ProgressScreen.kt:787` |
| 111 | Ejer 2026-10-31 (telefon, "for få dag-knapper synlige"): Program Builders dagvælger ombrydes til flere linjer (`FlowRow`) i stedet for vandret scroll; alle dage og "+" er altid synlige. Med dage er "+" en rund 48dp-knap uden tekst (contentDescription "Add day"); i tom tilstand bevares "+ Add day". ⋮ står fast til højre. [AUTO-BESLUTTET — kræver ejer-review] Segment-kanterne (6dp indre led) erstattes af 24dp pill-chips, fordi segmenter ikke kan læses på tværs af linjer; ophæver #100's placering af "+ Add day" uden for scroll. | `ProgramBuilderDayTabs.kt:106` |
| 112 | Ejer 2026-10-31 (forslag 2): Progress-kortet "New records" bliver "Best this period": periodens bedste sæt (e1RM) pr. øvelse, PR-mærket kun hvor sættet også er all-time rekord efter `PrCalculator.findPrs`; rekorder først, derefter nyeste; loft `PR_CARD_LIMIT`. Tom tekst "No sets logged in period". | `PrCalculator.kt` `periodBests` |
| 113 | Ejer 2026-10-31 (forslag 3): Block PR forbliver rekord pr. bloktype på tværs af makrocyklusser ("perfekt som nu"); intet blok-instans-ID. Fletning `redesign` → `main` venter fortsat (forslag 1). | `WorkoutDao.kt:685,709` |
| 114 | Ejer 2026-10-31: motion-runde med alle 7 forslag, bygget af Sonnet-subagenter: (1) sæt fuldført: status-morph + flueben tegnes ind; (2) ægte PR i Log: burst folder ud + PR-haptik; (3) timer-ring glider kontinuerligt, sidste 3 s pulserer svagt; (4) Progress: sparkline tegnes ind, tal tæller op én gang; (5) `animateItem` i Log- og Builder-lister; (6) færdigt pas: cookie morpher ind i datostriben; (7) alt respekterer `motionEnabled()` (`ui/theme/Motion.kt`). Ingen bevægelse forsinker logning (DESIGN.md §Grundregler 5). [AUTO-BESLUTTET — kræver ejer-review] varigheder/fjedre. | `Motion.kt` |
| 115 | Ejer 2026-10-31: app-logo = canvas-tavle "Logo" retning A: opret IL, I'et er en håndvægt (navy plader 12 brede top/bund, navy skaft 5, 1 enheds stribe i baggrundsfarve mellem plade og skaft; L-fod 11, mellemrum 3, radius 1,5); launcher-ikon på mørkt temas `primary` med `onPrimary`-glyf, monokrom variant til temaikoner. Erstatter det gamle indigo IL-ikon (rasterbilleder slettet; minSdk 28 bruger kun adaptivt ikon). | `res/drawable/ic_launcher_foreground.xml` |
