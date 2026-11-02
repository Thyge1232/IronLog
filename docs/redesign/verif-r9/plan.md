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

## Bølge 2+ (planlægges efter landing af bølge 1)

P2/P3 grupperet efter filgruppe-kolonnen i registrene; UX-001's påmindelse på Today og A1 (deload-forklaring på Today) rører `log/WorkoutCalendar*` og venter på `p1-log-input`. #125 (datofarver, fortryd overalt, top set-etiket) får hvert sit spor.

## Fravalg

- UX-029 (#35.1), LOGIC-005's skalering (#77), UX-020's femte række (#97), UX-023's LazyRow (#111): bygges ikke (#124).
- UI-007 og dialoger kant til kant: telefonmåling først.
