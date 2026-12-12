# UI-rettelser 2026-11-03 (#132 — `[LUKKET 2026-12-09 — ejer godkendt]`)

Ejer 2026-11-03: (1) datostribens flueben ser mærkeligt ud, (2) kopier-arket på logskærmen er rodet, (3) unødvendig prosa i hele appen. Tekstvalgene er `[LUKKET 2026-12-09 — ejer godkendt, owner_decisions.md #132]`. Fejlbeskeder, bekræftelsesdialoger ved sletning/erstatning og forklaringer låst af #6/75/76 (`DELOAD_NOT_COUNTED`), #124/A2 (`PLANNED_SETS_NOTE`) og cockpittets formelpanel røres ikke.

## A1 — flueben og kopier-ark (`[LUKKET 2026-12-09]`)

| ID | Før | Nu |
|---|---|---|
| F-1 | Flueben tegnet i fuld 14 dp-boks; øverste spids rører cirkelkanten | Cirklen står (14 dp, `tertiary`); fluebenet tegnes i en centreret 10 dp-boks, streg 1,5 dp |
| K-1 | Titel "Copy workout" + undertekst "Pick a completed session to copy into Sat, Oct 24" | Titel "Copy to Sat, Oct 24" (uden måldato: "Copy workout"); ingen undertekst |
| K-2 | Linje 1 "Fri, Oct 16 · Push A" | Venstre: dagtype (titleMedium 650). Højre: dato "Fri, Oct 16" (bodyMedium, `onSurfaceVariant`), år tilføjes kun når det ikke er i år ("Fri, Oct 16, 2025"); egen års-linje fjernes. Uden dagtype står datoen som titel |
| K-3 | Linje 2 "øvelser · varighed · kg", ombrydes til 2 linjer | Kun øvelsesnavne (højst 3, "+N"), `maxLines = 1`, ellipsis; varighed og volumen fjernes fra rækken |
| K-4 | Kopi-ikon i hver række | Fjernet; hele rækken er trykfladen |
| K-5 | Tom: "Finish a session first, then it can be copied here." | Kun titlen "No completed workouts" |

## A2 — prosa på logskærmen og efter træning (`[LUKKET 2026-12-09]`)

| ID | Før | Nu |
|---|---|---|
| P-1 | "$plannedDayType was planned for this day. No sets were recorded." | "$plannedDayType planned · no sets logged" |
| P-2 | "No sets were recorded on $formattedDate." | "No sets logged" |
| P-3 | "Next in your $rotationDays-day rotation." | "$rotationDays-day rotation" |
| P-4 | "This is a rest day in your $rotationDays-day rotation." | "Rest day · $rotationDays-day rotation" |
| P-5 | "Pick a program to plan your days, or log a workout by hand." | Ingen undertekst |
| P-6 | "Never finished · $loggedSets of $totalSets sets logged" | "Unfinished · $loggedSets/$totalSets sets" |
| P-7 | "Create a program with training days to import them here." | Ingen undertekst (rettet i review: "No program days yet" gentog titlen) |
| P-8 | "Nothing to compare against yet — this session sets the baseline" | "First session — nothing to compare yet" |
| P-9 | "Program marker only advances for today." | "Program does not advance" |
| P-10 | Survey-undertekst "Optional recovery and exertion metrics." | Ingen undertekst |

## B — Progress, AI-eksport, indstillinger (`[LUKKET 2026-12-09]`)

| ID | Før | Nu |
|---|---|---|
| P-11 | "Pick a longer period to see earlier training." | Ingen undertekst |
| P-12 | "Log a workout and your key lifts and records show up here." | Ingen undertekst |
| P-13 | "Ask the coach about the last 4 weeks" (osv.) | "Ask the coach · 4 weeks" / "· 12 weeks" / "· 6 months" / "· 1 year" |
| P-14 | "Copies to the clipboard: … . Nothing leaves the app before you paste it." | Kun første sætning |
| P-15 | "Exports every logged set to a CSV file: weight, … and the program block." | "Every logged set with session context, as CSV" |
| P-16 | "Paste the whole reply from the AI. IronLog finds the changes." | "Paste the AI's full reply" |
| P-17 | "Turn on Strength Trend to edit — these stay saved" | "Turn on Strength Trend to edit" |
| P-18 | "No exercises selected — tap Add exercise to pick" | "No exercises selected" |
| P-19 | Øvelsesvælger-undertekst "Shown in the Strength Trend section" | Ingen undertekst |
| P-20 | "The selected exercises are removed from the export. You can select them again at any time." | Kun første sætning |
| P-21 | Indstillinger "Builds a prompt from your training data to paste into an AI chat" | "Prompt for an AI chat" |

## C — Builder, cockpit, øvelseseditor (`[LUKKET 2026-12-09]`)

| ID | Før | Nu |
|---|---|---|
| P-22 | "Add exercises, then set progression per exercise." | Fjernet |
| P-23 | "Changes save as you pick." | Fjernet |
| P-24 | "RPE and back-offs change with the week. Weight goes up when the top set hits reps and RPE. With 1 set you get only the top set, no back-offs." | "RPE and back-offs follow the block week. Weight goes up when the top set hits reps and RPE." |
| P-25 | "Total volume: 1 top set + N back-offs (N+1 sets total)." | "N+1 sets: 1 top + N back-offs" (ental "back-off" ved 1) |
| P-26 | "Add a training day to start building this program." | Ingen undertekst |
| P-27 | "You have modified baselines or visibility. Discarding reverts to the saved values." | "Changes to baselines and visibility are lost." |
| P-28 | "This restores baselines and visibility to the values they had when you opened this sheet." | "Baselines and visibility return to when you opened this sheet." |
| P-29 | "Volume cockpit compares against these. Only primary muscles count." | "Only primary muscles count." |
| P-30 | "Inspecting X · Wk n (program is at Y · Wk m)" | "Viewing X · Wk n · program at Y · Wk m" |
| P-31 | "Showing a of b muscles · c hidden from the volume bar" | "c muscles hidden" |
| P-32 | "You have unsaved changes. Are you sure you want to leave?" | "Unsaved changes are lost." |

## D — udstyr og mærke (ejer 2026-11-03, `[LUKKET 2026-12-09]`)

| ID | Før | Nu |
|---|---|---|
| E-1 | Program Builder-kortet: "Machine · Hammer Strength" | "Hammer Strength"; samme regel som logskærmen (MB-01): mærket erstatter "Machine", andet udstyr beholder begge ("Cable · Life Fitness") |
| E-2 | Nøgleløft-vælgeren på Progress: "BARBELL · HAMMER_STRENGTH" | Fuldt udstyrnavn og pænt mærke efter samme regel ("Barbell", "Hammer Strength") |

## E — fund fra golden-review (ejer "fix det" 2026-11-03, `[LUKKET 2026-12-09]`)

| ID | Før | Nu |
|---|---|---|
| R-1 | Session metrics: "Sleep, stress, effort, bodyweight · optional" (ombrydes, "optional" alene) | "Optional" |
| R-2 | AI-eksport: "No sessions in this period" klippes til "No session…" ved 2× skrift | Status må fylde 2 linjer |
| R-3 | Key lifts: "relative strength (no RPE = 8) · change over 12 weeks" (3 linjer) | "×BW · 12 weeks" / "e1RM · 12 weeks"; RPE 8-forklaringen står kun i øvelsesarket (ejer 2026-11-03, ophæver kortdelen af LOGIC-028) |
