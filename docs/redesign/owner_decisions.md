# Redesign — ejerbeslutninger

Grundlag: `docs/redesign/redesign-grundlag.md` (§5 = Argon-review). Delrapporter: `docs/redesign/spor/`. Skærmoptagelser (41 MB, ikke i repo): `E:/ironlog-redesign-evidence/screens/index.md`.

## Faste rammer (ejer 2026-10-22)

| ID | Beslutning |
|---|---|
| RD-R1 | Al træningsdata og alle programmer bevares. Ingen migration eller fjernet flade må slette data; fjernelse af en flade er kun UI. |
| RD-R2 | Progression og periodisering bevares (ejer bruger dem aktivt). Frosset under redesign: `domain/ProgressionEngine.kt`, `domain/BlockType.kt`, `domain/ProgressionStrategy.kt`, `adjustStrategyForBlock` (`WorkoutPageBuilders.kt:140`), `WorkoutSessionViewModel.finishWorkout` (`:3062`), `LoggingRepository.completeWorkoutAndProgressTargets`. Ændring kræver egen ejerbeslutning. |
| RD-R3 | Logik-inventar (`docs/redesign/logik-inventar.md`) skrives før alt andet; regler uden test får karakteriseringstest i Fase 0. |
| RD-R5 | Redesignet bygges som separat app på den langlivede gren `redesign` (worktree `E:/ironlog-redesign`) med `applicationId` `com.example.ironlog.redesign` og navnet "IronLog Redesign" — egen database; data kopieres ind via backup fra den gamle app → gendan i den nye. Den gamle app (`com.example.ironlog`, `main`) bevares urørt; der installeres intet over den uden ejerens ord (ejer bruger den 2026-10-23). `applicationId`-ændringen rulles tilbage, når redesignet en dag erstatter den gamle. |
| RD-R6 | Fase 0-fejlrettelser lander på `main` (den gamle app) og hentes ind på `redesign`. Installation på telefonen kun når ejeren beder om det. |
| RD-R4 | Husregler (`DESIGN.md`, `PRODUCT.md`, tidligere `owner_decisions`) må udfordres i redesignet; telefon-/datasikkerhed gælder fuldt. |

## Beslutninger 1–10 (ejer 2026-10-22)

| # | Beslutning |
|---|---|
| 1 | 4 bundfaner: Today · Program · Exercises · Progress. Exercises = bibliotek + øvelseshistorik/PR. Settings + Backup bag tandhjul i topbar. AI under Progress. |
| 2a | RPE-prefill beholdes (blokkens `baseRpe` for synkede slots, ellers 8); ejeren justerer hvert sæt. Ingen ændring af logning. PR-01 = Lav. |
| 2b | Auto-sync altid til; toggle fjernes (nye programmer har i dag `false`, `ProgramDomain.kt:24`). |
| 3 | Assistance-øvelser følger ikke deload (sætantal skaleres ikke, som i dag). |
| 4 | Log: header, DateStrip og bundnav bliver ved kort-udfoldning; fremtidig dag = preview (ingen Finish/✓); swipe-for-log på sæt-rækker fjernes. **Swipe-justering på celler (kg/reps/RPE) bevares.** Numpad bruges sjældent — ingen LOG SET-knap. |
| 5 | Program Builder: kort pr. øvelse (`3 × 8 @ 8 · 100 kg` + preset-tag), tryk åbner redigeringsark; auto-save, ingen Save-knap. |
| 6 | Volume Cockpit bliver egen skærm og viser pr. muskel mål · plan · faktisk sidste rotation. Analytics' Balance udgår. 7-dages-fejlen (S3-03) rettes. |
| 7 | Progress: ét tidsvindue pr. skærm; én PR-definition; dublet-tal i Coach's Corner fjernes, kropsvægt til Whole Body; AI arver periode og key lifts. |
| 8 | Inter (ligebrede tal) til tekst; monospace kun på sæt-celler, timer, numpad. |
| 9 | Nye funktioner i scope: skiveberegner, dobbelt progression (ny strategi ved siden af RpeAuto), blokdom. Ikke: opvarmningssæt. |
| 10 | Brand kun på Machine/Cable (vægtstænger og håndvægte har ikke brand). Nuværende adfærd (`EditExerciseViewModel.kt:156`) beholdes; S3-12 lukket. |
| 10b | Udstyr (Barbell, Dumbbell, Machine, Cable …) vises på hvert øvelseskort i Log og Builder, med brand for Machine/Cable (fx "Machine · Hammer Strength"); samme øvelsesnavn kan findes med flere udstyr (ejer 2026-10-23, målbillede v1). |
| 11 | Målbillede v1 godkendt (ejer 2026-10-23: "Ser godt ud"): Today, Builder, Progress, Progression-ark (fra preset-mærket) og Periodisering-ark (fra blok-chippen), begge temaer. Kilde: `docs/redesign/handoffs/maalbillede-v1/` (artefakt https://claude.ai/artifact/LnhuoowSFybf9VSzSdmzk7). Tallene er eksempeldata; Exercises-fanen og "Change block or week…" er ikke tegnet. Implementering starter på gren `redesign`. |
| 12 | Runde 1 godkendt (ejer 2026-10-24: "Vi kører med dine anbefalinger"): de 30 røde goldens i `docs/baseline.md` §3 re-recordes på `redesign`. |
| 13 | Runde 2 (ejer 2026-10-24): 2b må ændre frosne `finishWorkout` (`WorkoutSessionViewModel.kt:3009-3010`, RD-R2-undtagelse kun for denne betingelse); scope uddelegeret til Argon → plan i `implementation_log.md` §Runde 2. |
| 14 | Key lifts viser det bedste faktiske løft **inden for** den valgte periode (`ActualRepPrCalculator` på periodens sæt); Personal records forbliver e1RM-hændelser (`PrCalculator`). To metrikker med hver sit formål, ikke to PR-definitioner (ejer 2026-10-24). |
| 15 | Runde 2's 11 ændrede goldens (programliste ×4, øvelsesbibliotek ×2, builder ×5) re-recordes (ejer 2026-10-24: "Ja"). |
| 16 | Runde 3's 12 røde goldens (program-builder ×2, edit-sheet ×2, session-active ×2, session-collapsed ×2, calendar ×2, progress-screen ×2) re-recordes; Argon vælger og starter runde 4 selv (ejer 2026-10-24: "Ja lav dem og start selv næste runde"). |
| 17 | Runde 5 (ejer 2026-10-24): dobbelt progression med RD-R2-undtagelse (kun additivt i `ProgressionStrategy.kt`/`ProgressionEngine.kt` + typegren i `finishWorkout`; RpeAuto uændret), blokdom nu, `AnalyticsScreen.kt` slettes med tests/goldens for slettede composables. Arbejdsgang: ingen Gradle pr. gren; flet alle grene, derefter ét Gradle-kald (fuld port + samlede mutationer) ("vi bruger alt for meget tid på compile, test"). |
| 18 | Runde 6 (Argon 2026-10-24 under ejerens mandat "Vi følger dine anbefalinger … du skal selv starte de næste runder"): død Progress-state og -UI slettes; key-lift-valg og kropsvægt-logning genindføres på Progress; runde 5's 4 goldens re-recordet (`08359e9`). Plan: `implementation_log.md` §Runde 6. Godkendt af ejer 2026-10-24 inkl. goldens `08359e9`, `b38502d`. |
| 19 | B1: `DoubleProgression` får samme `underPrescribed`-spærre som RpeAuto (`ProgressionEngine.kt:247-251`): løftet under foreskrevet vægt → intet spring (ejer 2026-10-24). |
| 20 | Målbillede v3 = C1 "Slate & Blue" (ejer 2026-10-24: "Glem design.md", "C1 … min favorit", "Go"): `DESIGN.md`-tokens binder ikke redesignet (omskrives i samme commit som `Theme.kt`); M3-farveroller fra blå seed `#4C9AFF` på neutral slate uden farvestik; grøn `tertiary` kun på færdige sæt og PR; færdige sæt dæmpes, aktivt sæt blå; Roboto Flex med `tnum` (erstatter beslutning 8); M3 Expressive-former (cirkel → blød firkant → cookie) og springs; mørkt + lyst. Erstatter v1's farver/typografi (11); v1's skærmindhold gælder. Kilde: `docs/redesign/handoffs/maalbillede-v3/` (artefakt https://claude.ai/artifact/MEPY3onBaJd174TcqnNWqP). Rollerne hårdkodes som `darkColorScheme()`/`lightColorScheme()` (Fundament-tavlen; ingen generering) og er målt med Raven (AA, ikke-tekst ≥ 3:1). |
| 21 | Målbillede v3-plan (ejer 2026-10-24, plan `implementation_log.md` §Målbillede v3): Exercises tegnes som fuld hub (bibliotek + historik/PR pr. øvelse, beslutning 1 genoptaget); grafer bygges med Vico (ny afhængighed); Finish ligger i bundværktøjslinjen sammen med timer, +30s og Skip (vises når ≥ 1 sæt er logget). |
| 22 | [AUTO-BESLUTTET — kræver ejer-review] Review af målbillede v3 (2026-10-24): Finish ligger i ⋮ og som tonal knap i bunden af øvelseslisten, ikke i timer-baren ved siden af Skip (ændrer 21, Finish-delen); valgt periode/dag/fane = `secondaryContainer` + flueben, ikke-valgte transparente med outline-kant; fasechip neutral, blokstigen kun i Builderens blokoversigt; plan-afvigelse vises neutralt, advarsel kun ved reel risiko; opvarmningssæt tegnes ikke (9), backoff = B. `[ÅBEN]` "Start now" på en fremtidig dag (v3 Log fremtidig) ændrer beslutning 4 (preview) og kræver afklaring af næste programdag (`getNextScheduledDayId`); ikke bygget uden ejerbeslutning. |
| 23 | [LUKKET 2026-10-24 — ejer: back-off-vægten genberegnes automatisk ud fra topsættet, intet forslag/knap] Sæt-editor og hviletimer tegnet (`handoffs/maalbillede-v3/C1-Set-*`, `C1-Rest-*`): editoren viser Plan og Last time. Findes allerede: `WorkoutSessionViewModel.kt:2339-2362` genberegner uafsluttede back-offs fra topsættets vægt og RPE ved afsluttet topsæt og ved undo (`:2413-2420`), kun hvis intet back-off er afsluttet. [ÅBEN] Ikke verificeret: ændres vægten på et allerede afsluttet topsæt, mens et back-off er afsluttet, eller på et uafsluttet topsæt før afslutning? Måles før S-runden. Hvile-notifikation genbruger `WorkoutTimerService.kt:248-255`; "Rest over"/"Open set" er ny. Række 56 dp overalt. |
