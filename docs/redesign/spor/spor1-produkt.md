# Spor 1 — produkt- og funktionsgennemgang (redesign, uvildig)

Kørsel: 2026-10-22, `main` @ `7e01771`. Skill: `training-product-review` (Redesign-tilstand, SKILL.md:18-25). Ingen enhed rørt, ingen kode, intet build.
Ikke læst før fund var skrevet: `docs/**/qa-report.md`, `docs/system-review/`, `docs/**/handoffs/`, `docs/product-review/` (tom).
Stier nedenfor er relative til `app/src/main/java/com/example/mymenuapp/` medmindre de starter med `docs/`.

---

## 1. Dom

**B — træningsværktøj med et beslutningsværktøjs motor, men motorens feedback-kæde er brudt tre steder.**
Fase 3: **4 STØTTET / 8 DELVIST / 0 UNÅELIG / 2 USTØTTET** (begge USTØTTET er ejerfravalg).
`domain/` er stærkt (ProgressionEngine, RotationCalculator, ReadinessAdvisor, volume-kæden), men det, motoren beregner, når ikke uforvansket tilbage til næste session (PR-01..PR-04), og planlægning på blok-/programniveau sker uden for appen (AI-eksport).

Undersøgt: `domain/` (25 filer + `ai/` 6 + `volume/` 8), `data/repository/LoggingRepository.kt`, `data/local/{ProgramDao,WorkoutDao}.kt` (udvalgte queries), `ui/screens/training/log/*` (VM-afsnit om start/afslut/swap/next-day), `ui/screens/analytics/{AnalyticsScreen,AnalyticsViewModel,AiExportViewModel}.kt`, `nav/*`, `ui/screens/settings/SettingsScreen.kt`, aktive + arkiverede `owner_decisions.md` (analytics-arkivet udvalgt).
Ikke undersøgt: `AiReportEngine`-promptens indhold linje for linje, backup-integritet, Program Builder-UI'ens enkelte ark, Library-redigering, Roborazzi.

---

## 2. Kerne-loop & datagrundlag

```
PLAN ──► TRAIN ──► MEASURE ──► UNDERSTAND ──► ADJUST ──► PROGRESS
  ▲ PR-04   │ PR-01        │ PR-12          │ PR-09/10    │ PR-02/03
  └─────────┴──────────────┴────────────────┴─────────────┘
```

| Led | Hvad sker | Evidens | Brud |
|---|---|---|---|
| PLAN → TRAIN | "Start" på tom dag opretter session fra `nextDayTemplateId` | `WorkoutCalendarScreen.kt:681-688`; `LoggingRepository.kt:326-460` | Næste dag bestemmes af to konkurrerende kilder; den ene skrives aldrig (PR-04) |
| TRAIN → MEASURE | Sæt prefyldes med vægt/reps/**target-RPE**; ✓ gemmer dem uændret | `LoggingRepository.kt:441,449`; `WorkoutSessionViewModel.kt:2459-2470` | Ubekræftet RPE kan ikke skelnes fra logget RPE (PR-01) |
| MEASURE → UNDERSTAND | Post-session-skærm (tonnage, PR, delta), Analytics pr. løft | `PostSessionFlashScreen.kt:364-614`; `AnalyticsScreen.kt:311-424` | Fire forskellige tidsvinduer på én skærm (PR-12); ingen blokdom (PR-09) |
| UNDERSTAND → ADJUST | Coach's Corner er ren info; deload = 6 trin manuelt; AI-patch som eneste "anvend"-knap | `docs/arkiv/2026-08-09/ledgers/analytics/owner_decisions.md:7-22`; `AiExportViewModel.kt:930-985` | Ingen handlingsbro (PR-10); AI-patch overskriver historik (PR-05) |
| ADJUST → PROGRESS | `ProgressionEngine` beregner næste target ved afslut | `WorkoutSessionViewModel.kt:3193-3230`; `LoggingRepository.kt:629-675` | Failure-streak nulstilles hver session (PR-02); slot-Kg overtrumfer target når auto-sync er fra (PR-03) |

### Datatilgængelighed

`analyze_backup.py`: **ingen backup-fil fundet** i repoet. Udfyldningsgrad for RPE, kropsvægt, noter og wellness er `[UMÅLT]`. Bemærk: RPE-udfyldning vil måle ~100 % uanset adfærd, fordi sæt prefyldes med target-RPE (PR-01) — feltets udfyldning er ikke evidens for at RPE logges.

### Decision mapping (14 standardbeslutninger)

| # | Beslutning | Horisont | Klass. | Rettidighed / placering | Evidens |
|---|---|---|---|---|---|
| 1 | Vægt på stangen | Nu | DELVIST | Prefyldt i sætrækken, men tre kilder (slot-Kg, næste-target, e1RM-placeholder) og slot-Kg vinder | `LoggingRepository.kt:408-411`; `WorkoutPageBuilders.kt:193-210`; `WorkoutSetRowComponents.kt:442` |
| 2 | Hvad løftede jeg sidst | Nu | STØTTET | "Last: …" på øvelseskortet | `ExerciseGridCard.kt:128,304` |
| 3 | For træt til sættet | Nu | USTØTTET (fravalg) | — | `.agents/skills/training-product-review/references/decision-matrix.md` række 3 |
| 4 | Pause | Nu | DELVIST | Én global værdi, ingen pr. øvelse | `data/repository/UserPreferencesRepository.kt:52`; `SettingsScreen.kt:108-119` |
| 5 | Kør som planlagt / skalér ned | I dag | USTØTTET (fravalg) | Søvn/stress spørges først efter passet | `PostWorkoutSurveySheet.kt:179-222` |
| 6 | Substitution | I dag | DELVIST | Swap lander på rigtig muskelfane, men plan nulstilles til 3×8@8, 0 kg | `QuickExercisePickerSheet.kt:108`; `LoggingRepository.kt:64-108` |
| 7 | På pace mod volumen | Uge | DELVIST | Muskelbar i Log på rotationsvindue; hard sets tælles på prefyldt RPE; target halveres i deload uden at planen gør | `WorkoutSessionViewModel.kt:825-915`; `HardSetConstants.kt` `isHardSet` |
| 8 | Vægt op/ned | 4–8 uger | DELVIST | Motor korrekt, kæden brudt | PR-01, PR-02, PR-03 |
| 9 | Deload nu | 4–8 uger | DELVIST | Dom pr. løft i Analytics; handling 6 trin, 3 skærme | `ReadinessAdvisor.kt:85-213`; arkiv-OD `:19-21` |
| 10 | Nok volumen i programmet | Mdr | STØTTET | Volume Cockpit i builderen | `ui/screens/training/volume/VolumeCockpitScreen.kt`; `domain/volume/PlannedVolumeCalculator.kt` |
| 11 | Virker blokken | Mdr | DELVIST | Kun dom pr. løft; ingen blokopsummering; AI-eksport er vejen | `domain/BlockOutcome.kt` (kun `NBSP`); `AnalyticsScreen.kt:1718-1745` |
| 12 | Skal en øvelse ud | Mdr | DELVIST | Løfter skal bladre løft for løft i øvelsesvælgeren | `AnalyticsScreen.kt:313-366` |
| 13 | Blevet stærkere | Langsigtet | STØTTET | Strength-, Relative Strength-, PR-kort; BW-udfyldning `[UMÅLT]` | `AnalyticsScreen.kt:325-356,413` |
| 14 | Gendan historik | Langsigtet | STØTTET (ikke dybdeverificeret) | Settings → Backup | `SettingsScreen.kt:165-191` |

---

## 3. Fund

| ID | Alvor | Titel | Evidens (`fil:linje`) | Beslutning / linse | Anbefaling til redesign | Handoff |
|---|---|---|---|---|---|---|
| **PR-01** | Høj | Prefyldt target-RPE gemmes som målt RPE | Skriver: `LoggingRepository.kt:441,449` (`rpe = slot.targetRpe` på hvert nyt sæt). ✓ ændrer ikke RPE: `WorkoutSessionViewModel.kt:2459-2470`. Læsere: `ProgressionEngine.evaluateSession` (null-RPE → HOLD bliver unåelig i praksis), `HardSetConstants.isHardSet`, `SetMetricsCalculator` (e1RM), RPE-on-target, Form Gap. Motorens egen KDoc forbyder netop dette: `ProgressionEngine.kt:5-9` | #1, #7, #8. Linse: Goodhart — RPE-adherence måler prefill, ikke indsats | RPE-feltet starter tomt med target som placeholder (samme mønster som vægt, `WorkoutSetRowComponents.kt:442`); ✓ uden RPE = gyldigt sæt, men HOLD i motoren. Alternativ: ét tryk "som planlagt" der eksplicit bekræfter | domain-builder + ui-builder |
| **PR-02** | Høj | Failure-streak bæres aldrig til næste session → vægtsænkning er unåelig | Ny `PlannedExercise` får default `consecutiveFailures = 0`: `LoggingRepository.kt:418-429`, `data/models/PlannedExercise.kt:43`. Læses fra den *aktuelle* sessions række: `WorkoutSessionViewModel.kt:3199`. Fald kræver `failureStreak >= 1`: `ProgressionEngine.kt:298-299`. grep `consecutiveFailures` i main: kun 3 skrivere, alle `= 0` eller samme række (`LoggingRepository.kt:89,261`, `WorkoutSessionViewModel.kt:2920,3316`) | #8. Linse: Feedback loops — negativ feedback mangler | Kopiér streak fra `matchedLastExercise` (`LoggingRepository.kt:378-384`) eller beregn den fra historikken ved afslut | domain-builder |
| **PR-03** | Høj | "Next: X kg" lover en vægt, næste session ikke bruger | `autoSyncTargets` default `false`: `data/models/ProgramDomain.kt:24`. Slot opdateres kun ved auto-sync: `WorkoutSessionViewModel.kt:3141-3143,3215-3227`. Ved oprettelse vinder slot-Kg over progression: `LoggingRepository.kt:385-411`. "Next:" vises på færdigt kort: `WorkoutPageBuilders.kt:94`, `ExerciseGridCard.kt:154` | #1, #8. Linse: Systems thinking — to sandheder om "næste vægt" | Én kilde til ordineret vægt: progression skriver altid slot-målet; builderens Kg-celle er kun startværdi/manuel overstyring med synlig markering. Fjern toggle "Auto-update weights" (`ProgramBuilderScreen.kt:656-669`) | domain-builder + ui-builder |
| **PR-04** | Høj | Næste programdag: to konkurrerende kilder, den ene skrives aldrig | `nextWorkoutIndex` skrives kun ved backup-import: `data/repository/UserPreferencesRepository.kt:184`. Alligevel observeres den og sætter `nextDayTemplateId = days[index]`: `WorkoutSessionViewModel.kt:1363-1373`, kaldt `:791`. Parallelt one-shot fra sidst gennemførte: `:774-777` → `LoggingRepository.kt:530-544`, som hverken sorterer (`ProgramDao.kt:187`, intet `ORDER BY`) eller springer hviledage over. AI-promptens "next session" bruger samme døde indeks: `AiExportViewModel.kt:308-311` | #1 (PLAN→TRAIN). Linse: OODA — orienteringen er forkert før handling | Én rotationspeger afledt af sidste gennemførte session (logik findes: `RotationCalculator`), sorteret på `orderIndex`, uden hviledage; brugt af Log og AI-eksport. Slet `nextWorkoutIndex`. `[UMÅLT]` hvilken af de to der vinder kapløbet på telefonen | domain-builder |
| **PR-05** | Høj | AI-patch "AdjustTarget" omskriver historik og alle programmer | `WorkoutDao.kt:685` `UPDATE planned_exercises … WHERE exerciseId = :exerciseId AND isDeleted = 0` (også gennemførte sessioner); `ProgramDao.kt:274,277` alle slots med øvelsen i alle programmer/dage. Kaldt uden transaktion og uden fortryd: `AiExportViewModel.kt:936-965`. `targetWeight` læses tilbage i historik-projektionen: `AnalyticsDao.kt:412,473` | #8, #14 (dataintegritet). Linse: Systems thinking | Begræns til aktivt programs slot(s) + åbne/fremtidige sessioner; `db.withTransaction`; vis diff + fortryd. Flyt skrivning fra ViewModel til repository | domain-builder |
| **PR-06** | Mellem | Periodiseringens volumen skalerer målet, ikke ordinationen | `volumeMultiplier` er parameter men ubrugt: `LoggingRepository.kt:331,399`. `isMainLift` = true for alle presets: `ProgressionEngine.kt:136-144`. Blokken bøjer kun `BLOCK_DEFAULT`: `WorkoutPageBuilders.kt:140-152`. Mål ganges med multiplier: `WorkoutSessionViewModel.kt:905-912`, `domain/volume/EffectiveWeeklyTarget.kt:31`. `[UDFORDRER LoggingRepository.kt:396-397]` ("Brugeren justerer selv ved deload/peak") | #7, #9. Deload-uge: mål 0,50×, straight-set-slots uændrede i sæt og kg → muskelbaren viser "over mål" i deload | Vælg én model: (a) multiplier anvendes på straight-set-antal (afrundet) og deload sænker vægt, eller (b) mål skaleres ikke. Ikke begge halvt | domain-builder |
| **PR-07** | Mellem | Kun én progressionsmodel: fast rep-tal + vægtspring | `ProgressionStrategy.kt:11` (eneste type `RpeAuto`), presets `:28-34`; PROGRESS = `base + smallestIncrementKg`: `ProgressionEngine.kt` `calculateTargetWeight` | #8. Accessories med 2 kg-spring på 10 kg håndvægte stagnerer | Tilføj dobbelt progression (rep-interval → vægt) som preset; erstat `HIT_STANDARD/STRAIGHT_SETS/NONE/CUSTOM` med færre, forståelige valg | domain-builder |
| **PR-08** | Mellem | Swap nulstiller ordination | `LoggingRepository.kt:64-108` (3×8@8, 0 kg, `progressionStrategyJson = null`); `WorkoutSessionViewModel.kt:2913-2925` (`suggestedWeight = null`) | #6 | Behold slottets sæt/reps/RPE; foreslå vægt fra den nye øvelses historik (`calculateLoadSuggestion`, `WorkoutPageBuilders.kt:193`) | domain-builder |
| **PR-09** | Mellem | Ingen blok-/programdom; kun pr. løft | `domain/BlockOutcome.kt` er reduceret til én `NBSP`-konstant; `ReadinessTone.ERROR` står uden producent og venter på aggregat: `ReadinessAdvisor.kt:6-13`. Overall = key-lift-PR + frekvens + RPE + varighed: `AnalyticsScreen.kt:1718-1745` | #11, #12. Linse: JTBD — "virker mit program?" kræver i dag AI-eksport eller 20 opslag | Blokgennemgang når blokken skiftes (knappen findes: `PostSessionFlashScreen.kt:589-601`): liste over løft progressing/flat/down + volumen vs plan, med genvej til builderen | domain-builder + ui-builder |
| **PR-10** | Mellem | Dom uden handling — og ordlyd der bryder egen regel | `[UDFORDRER docs/arkiv/2026-08-09/ledgers/analytics/owner_decisions.md:7-22]` "Coach corner er kun til info … Der skal ikke være noget trykbart" → deload = 6 trin, 3 skærme (`:19-21`). Samtidig foreskriver `ReadinessAdvisor.kt:136` "Deload next session." og `:195` "a deload should restore it." mod stående regel `docs/arkiv/…/analytics/owner_decisions.md:465` ("dommen konstaterer, den foreskriver ikke") | #9. Linse: OODA — Decide uden Act | Enten håndhæv reglen (ret de 2 strenge) eller giv dommen ét handlingsmål på løft-niveau ("hold vægt næste gang" / "−1 trin"), som er inden for ejerens skala-regel (`:29-45`) | ui-builder (+ domain-builder for strenge) |
| **PR-11** | Mellem | Tre volumenflader med overlap | Log-muskelbar (`WorkoutCalendarComponents.kt:114-160`, `WorkoutSessionViewModel.kt:825-915`), Analytics "Balance" (`AnalyticsViewModel.kt:965-1000`; kortet siger selv "not the selected period", `AnalyticsScreen.kt:1571`), Volume Cockpit (plan). Samme `computeEffectiveTarget` + rotationsvindue i de to første | #7, #10. Linse: Cognitive load | Log-baren = live pace (behold); Cockpit = plan (behold); Analytics-Balance fjernes eller bliver "sidste rotation vs forrige" i en ugeopsummering | ui-builder |
| **PR-12** | Mellem | Analytics blander fire tidsvinduer | Valgt periode (Coach's Corner, kurver), Form Gap 10/42 dage, wellness sidste 8 sessioner (`ReadinessAdvisor.kt:47-49`), rotation (Balance, `AnalyticsScreen.kt:1568-1573`) | #9, #11. Linse: Cognitive load | Organisér Analytics efter horisont (denne rotation / denne blok / al tid) i stedet for Exercise/Whole Body; ét vindue pr. sektion | ui-builder |
| **PR-13** | Mellem | Informationsarkitektur: 5 faner, 2 af dem lavfrekvente | Faner: `nav/BottomNavDestination.kt:72-78`. Settings-fanen har 3 kort/6 rækker: `SettingsScreen.kt:82-202`. Library er primært vælger/admin (valg returneres via `savedStateHandle`, PROJEKTKORT §2). AI-eksport har 2 indgange (`nav/TrainingProgramNavHost.kt:117,128`) og markerer Analytics-fanen (`nav/IronLogScaffold.kt:400`) | Alle horisonter. Linse: JTBD | 3 faner: **I dag** (Log), **Program** (liste, builder, cockpit, øvelsesbibliotek), **Fremgang** (analytics, blokgennemgang, AI-eksport). Settings/backup i overløbsmenu | ui-builder |
| **PR-14** | Lav | Dagsform spørges efter passet | Søvn/stress i post-survey: `PostWorkoutSurveySheet.kt:179-222`. `[UDFORDRER decision-matrix.md række 5]` (pre-checkin afvist i PR-02) | #5 | Søvn er kendt før passet: ét valgfrit tryk ved "Start" giver samme data uden ekstra trin og gør #5 mulig; ingen auto-skalering | ui-builder |
| **PR-15** | Lav | Manglende basisfunktioner og død motor | Ingen opvarmningssæt/skivetabel (grep `warm`, `plate` i `ui/`, `domain/`: 0 relevante træf); pause kun global (`UserPreferencesRepository.kt:52`); `WorkCapacityCalculator` har 0 kaldere i main (kun `WorkCapacityCalculatorTest`), mens densitet beregnes andetsteds (`PostSessionFlashScreen.kt:292`); forældreløs KDoc `ProgressionEngine.kt:78-90` | #1, #4 | Opvarmningsramp + skiveberegning fra target; pause pr. øvelse i slot; slet `WorkCapacityCalculator` | domain-builder |

---

## 4. Findes allerede, når aldrig frem

| Symbol | Evidens | Rækkevidde |
|---|---|---|
| REGRESS-vægtsænkning | `ProgressionEngine.kt:298-299` | Kræver streak ≥ 1; streak er altid 0 ved læsning (PR-02) |
| Null-RPE → HOLD | `ProgressionEngine.evaluateSession` | RPE er aldrig null ved oprettelse (PR-01) |
| `WorkCapacityCalculator` | `domain/WorkCapacityCalculator.kt` | grep i main: 0 kaldere |
| `LoggingRepository.createSessionFromTemplate(volumeMultiplier)` | `LoggingRepository.kt:331` | Sendes fra `WorkoutSessionViewModel.kt:632`, læses aldrig i funktionen |
| `nextWorkoutIndex` | `UserPreferencesRepository.kt:151,184` | Læses 2 steder, skrives kun ved import (PR-04) |
| `ReadinessTone.ERROR` | `ReadinessAdvisor.kt:13` | 0 producenter (dokumenteret i KDoc `:6-12`) |

---

## 5. Do Not Build — enig/udfordret

| Emne | Holdning | Begrundelse |
|---|---|---|
| Intra-session træthedsalarm | Enig | Kognitiv last under sæt; data (RPE) er alligevel ikke pålidelig før PR-01 |
| Programbred auto-deload fra ét løfts dom | Enig (arkiv-OD `:29-45`) | Skala-mismatch |
| Coach's Corner uden trykmål | Udfordret (PR-10) | Løft-niveau-handling respekterer skala-reglen |
| Pre-session check-in | Udfordret (PR-14) | Kun søvn, valgfrit, ingen skalering |
| Indbygget AI-API-kald | Enig | Eksport/indsæt-modellen holder data lokalt; men patch-anvendelse skal rettes (PR-05) |
| Flere analytics-kort | Enig | Problemet er struktur og vinduer (PR-12), ikke mangel på grafer |

---

## 6. Bevar / fjern

| Bevar | Evidens | Hvorfor |
|---|---|---|
| `ProgressionEngine`-reglerne (symmetrisk verdict, top-sæt vs straight-sets, ordinationsanker) | `ProgressionEngine.kt` `governingSets`, `evaluateSession`, `calculateTargetWeight` | Fagligt korrekte; fejlen er i ind-/uddata (PR-01..03) |
| Rotationsvindue i stedet for kalenderuge | `domain/RotationCalculator.kt:43-57` | Korrekt for ikke-7-dages-rotationer |
| Log-skærmens "Last:" og live muskelbar | `ExerciseGridCard.kt:304`; `WorkoutCalendarComponents.kt:114` | Støtter #2 og #7 i tide |
| Volume Cockpit som eneste planvolumen-flade | `ui/screens/training/volume/VolumeCockpitScreen.kt` | #10 STØTTET |
| Manuel uge-/blokfremrykning med bekræftelse | `PostSessionFlashScreen.kt:128-146,589-601`; `WorkoutSessionViewModel.kt:1570-1589` | Løfteren ejer periodiseringen; naturligt sted for blokgennemgang (PR-09) |
| Blok-best vs all-time i post-session | `PostSessionFlashScreen.kt:404-479` | Relevant sammenligning pr. blok |
| AI-eksport som tekst (ingen API) | `AiExportViewModel.kt:766-777` | Privatliv; ekstern dyb analyse |
| Backup | `SettingsScreen.kt:165-180` | Live træningsdatabase |

| Fjern / slå sammen | Evidens | Hvorfor |
|---|---|---|
| Toggle "Auto-update weights" | `ProgramBuilderScreen.kt:656-669`; `ProgramDomain.kt:24` | Skjult kontakt der afgør hvilken vægt der gælder (PR-03) |
| `nextWorkoutIndex` + `observeNextDayTemplate` | `WorkoutSessionViewModel.kt:1363-1373` | Død kilde (PR-04) |
| Analytics "Balance"-kort | `AnalyticsScreen.kt:399-410,1556` | Dublet af Log-baren (PR-11) |
| Settings som bundfane | `nav/BottomNavDestination.kt:77`; `SettingsScreen.kt` | 6 rækker; overløbsmenu (PR-13) |
| Library som bundfane | `nav/BottomNavDestination.kt:76` | Hører under Program (PR-13) |
| Dobbelt AI-eksport-indgang | `nav/TrainingProgramNavHost.kt:117,128` | Én indgang under Fremgang |
| AI-eksportens konfigurationsflade (granularitet, locale, metrikker, øvelsesvælger) reduceres | `domain/ai/ExportConfig.kt` (`Granularity`, `PromptLocale`, `MetricType`); `AiExportScreen.kt` 1.193 l. + VM 987 l. | Høj kompleksitet for en kopiér-knap; standardvalg dækker | 
| Presets `HIT_STANDARD`/`STRAIGHT_SETS`/`NONE`/`CUSTOM` → færre valg | `ProgressionStrategy.kt:28-34` | Kognitiv last i builderen (PR-07) |
| `WorkCapacityCalculator`, forældreløs KDoc i `ProgressionEngine` | `domain/WorkCapacityCalculator.kt`; `ProgressionEngine.kt:78-90` | Død kode |

---

## 7. Spørgsmål til ejeren

1. **PR-01:** Skal ✓ uden ændret RPE tælle som "RPE ikke logget" (motoren holder vægten), eller som "som planlagt" (kræver eksplicit bekræftelse)?
2. **PR-03:** Skal builderens Kg-celle være startværdi (progression overskriver) eller låst ordination (progression slået fra for slottet)?
3. **PR-06:** Skal deload/peak ændre antal sæt og vægt i sessionen, eller kun RPE — og skal volumenmålet så følge med?
4. **PR-13:** Accepteres 3 bundfaner (I dag / Program / Fremgang)?
5. **PR-10:** Ét løft-niveau-handlingsmål på Coach's Corner — ja/nej?

---

## [UMÅLT]

- Udfyldningsgrad for RPE (ændret fra prefill), kropsvægt, noter, wellness — ingen backup i repoet.
- Hvilken af de to next-day-kilder vinder på telefonen (PR-04).
- Hvor mange af ejerens slots har Kg-celle udfyldt og auto-sync fra (PR-03's faktiske rækkevidde).
- Backup-integritet (#14) ikke dybdeverificeret.
