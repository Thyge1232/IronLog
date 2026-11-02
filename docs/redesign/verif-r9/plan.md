# verif-r9 — plan (skill `planlaegning`, 2026-11-02)

Grundlag: domme i `A.md`…`DE.md`, afgørelser `README.md`, `owner_decisions.md` #123–#125. Model: builder/reviewer `#high` (#123). Ingen fil > 1.000 linjer uden for seed-data (`find app/src/main -name '*.kt' | xargs wc -l`, 2026-11-02), så ingen opdelingsspor først.

## Status

| Område | Status | fil:linje | Kilde |
|---|---|---|---|
| Testtal | 2545 tests, 0 fejl, goldens 327/327 | `docs/START-HER.md` §0 | port 2026-11-02 på `main`-træet |
| Kode siden review9 | uændret | `git diff --stat b6c8c9c8 HEAD -- app/` = tom | målt 2026-11-02 |
| Back-tests | ingen | `grep -rln "pressBack\|BackHandler" app/src/test` = 0 | målt 2026-11-02 |

## Bølge 1 — P1 (fire spor, disjunkte filer) [LUKKET 2026-11-02 — merges `2eeebbec` `bd59ff42` `603c93a8` `86632f5f`; 2553 tests 0 fejl; 8 goldens optaget (`golden-manifest-2026-11-02-r9b1.json`); UX-001-påmindelsen på Today står åben til bølge 2]

| Spor | Fund | Skill | Filer (ejet) | Accept |
|---|---|---|---|---|
| `p1-log-input` | LOGIC-001, LOGIC-002 | `ui-builder` | `log/WorkoutSessionInput.kt`, `log/WorkoutCalendarScreen.kt`, `log/WorkoutSessionScreen.kt`, `WorkoutSessionViewModelTest.kt`, ny back-test | VM-test "cellskift committer tastet værdi" rød uden rettelsen; Robolectric-test: Back på i dag med nabodag i cachen lukker numpad, derefter udvidet kort, og når ingen er åbne, er handleren slået fra |
| `p1-closest` | LOGIC-003 | `domain-builder` | `domain/AnalyticsCalculator.kt`, `AnalyticsCalculatorTest.kt` | test −2/−10 → −2 for både pas- og blokdelta; rød med `POSITIVE_INFINITY`/`<` |
| `p1-advance` | UX-001 (kun kortets placering) | `ui-builder` | `log/PostSessionFlashScreen.kt` | ved `isLastSessionInWeek` står Periodization-kortet før `NextSessionCard`; øvrige grene uændrede; ændrede goldens kun `log-post-session-advance-*` |
| `p1-timer-contrast` | A11Y-001 | `ui-builder` | `nav/ScaffoldBars.kt` | timerknapper `primaryContainer`/`onPrimaryContainer` uden egen kant (målt 8,88/10,28:1); ændrede goldens kun timer-tilstande |

Risiko: `p1-log-input` — en ekstra commit ved cellskift må ikke skrive, når værdien er uændret (persist kaldes ellers ved hvert tryk); Back-rækkefølgen er kun udledt, derfor testen. `p1-advance` og `p1-closest` ændrer samme goldens-familie (`post-session-*`); filerne er disjunkte.

[AUTO-BESLUTTET — kræver ejer-review] LOGIC-003: etiketten "Closest to best" beholdes; efter rettelsen er den sand (mindste fald).

## Bølge 2 — P2/P3 pr. filgruppe (17 spor, disjunkte filer; briefs genereret ens, filliste = ejerskab) [LUKKET 2026-11-02 — merges `ccaee1dc`…`a2dedd9a`; 2735 tests 0 fejl; 280 goldens (#126, `golden-manifest-2026-11-02-r9b2.json`); 66 ID lukket, 47 DELVIS → bølge 3; mutation 3/5 røde (2 regler uden test → bølge 3); Orkestratoren rettede 6 compilefejl, 3 gitterbrud, 8 røde tests, 2 klippede tekster og genskabte Discard (rul af `90b7d24b`)]

| Spor | Fund | Skill | Ejer |
|---|---|---|---|
| `w2-progress` | LOGIC-006 LOGIC-020 LOGIC-021 LOGIC-022 LOGIC-028 UX-027 A11Y-007 UI-012 UI-013 | ui-builder | 4 filer |
| `w2-ai-export` | LOGIC-023 LOGIC-032 UX-028 UX-044 DS-019 | domain-builder | 4 filer |
| `w2-library` | UX-026 UX-042 UX-043 A11Y-013 UI-010 UI-011 | ui-builder | 6 filer |
| `w2-postsession` | LOGIC-012 UX-012 UX-013 UX-014 UX-016 UX-033 UX-037 A11Y-004 LOGIC-029 | ui-builder | 3 filer |
| `w2-builder` | UX-019 UX-020 UX-023 UX-024 UX-039 LOGIC-017 A11Y-006 A11Y-011 UI-009 | ui-builder | 6 filer |
| `w2-program-list` | LOGIC-016 LOGIC-018 A11Y-005 UX-040 | ui-builder | 4 filer |
| `w2-cockpit` | LOGIC-005 LOGIC-015 UX-015 UX-021 UX-038 UX-041 A11Y-012 DS-018 K-B2-2 | ui-builder | 6 filer |
| `w2-today-calendar` | LOGIC-004 LOGIC-008 LOGIC-009 UX-009 UX-010 UX-025 UX-031 DS-009 K-A-1 UX-001 | ui-builder | 6 filer |
| `w2-today-input` | UX-008 LOGIC-007 LOGIC-014 LOGIC-025 UI-006 K-DE-1 | domain-builder | 6 filer |
| `w2-exercise-card` | LOGIC-010 LOGIC-027 UX-030 UX-032 A11Y-003 A11Y-008 A11Y-010 DS-016 | ui-builder | 2 filer |
| `w2-shell` | UX-003 UX-004 UX-005 UX-006 UX-011 UX-017 UI-002 | ui-builder | 2 filer |
| `w2-design-system` | DS-001 DS-002 DS-003 DS-004 DS-005 DS-006 DS-008 DS-010 DS-011 DS-013 DS-017 UI-001 UI-003 UI-004 LOGIC-030 | ui-builder | 9 filer |
| `w2-date-colors` | DS-007 DS-015 | ui-builder | 2 filer |
| `w2-domain` | LOGIC-011 LOGIC-013 LOGIC-024 LOGIC-031 UI-005 | domain-builder | 5 filer |
| `w2-sheets` | UX-034 UX-035 UX-036 UI-008 | ui-builder | 4 filer |
| `w2-settings` | UX-045 K-B2-1 | ui-builder | 3 filer |
| `w2-tests` | UX-007 UX-018 DS-014 K-A-3 | testing | 3 filer |

Accept pr. spor: hvert ID rettet eller meldt `KANDIDAT` med manglende fil; hver ændret regel har en test, der er rød uden rettelsen (mutation efter fletning); `detect_antipatterns` 0; goldens ændres kun på spor-skærmene. Reviewere fordeles efter målt diff (≤ ~800 linjer).

Bølge 3 (fil-overlap eller tværgående): DS-012 fortryd overalt (#125.3), A11Y-009, LOGIC-019, UX-002, UX-022, LOGIC-026, UX-046, samt de 47 `[DELVIS]`-rækker fra bølge 2 (KANDIDAT i `w2-briefs/out-rev-*.md`). Nye kandidater fra landingen: Discard i topmenuen for ufærdig dag (UX-010-rest, #126.2); mørke goldens godtages med op til 15 % ændrede pixels (sammenligningens tolerance); `copy-history-expanded-*` uden test (forældreløs siden `0c90ce07`); nav-labels ved 2,0× og datostribens prikker telefonmåles. Mutation efter landing (5 regler): 3 røde; uden vogtende test: LOGIC-032 nyeste pas i vinduet (`AiReportEngine.kt` `frozenVolumeMultiplier`) og UX-008 Next starter på rækkens tal (`WorkoutSessionInput.kt` WEIGHT→REPS). UI-007 og dialoger kant til kant: telefonmåling.

## Bølge 2+ (oprindelig note)

P2/P3 grupperet efter filgruppe-kolonnen i registrene; UX-001's påmindelse på Today og A1 (deload-forklaring på Today) rører `log/WorkoutCalendar*` og venter på `p1-log-input`. #125 (datofarver, fortryd overalt, top set-etiket) får hvert sit spor.

## Fravalg

- UX-029 (#35.1), LOGIC-005's skalering (#77), UX-020's femte række (#97), UX-023's LazyRow (#111): bygges ikke (#124).
- UI-007 og dialoger kant til kant: telefonmåling først.
