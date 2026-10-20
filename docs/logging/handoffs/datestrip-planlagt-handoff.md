# HANDOFF — DateStrip: planlagte dage (DS-01)

Ejer-go 2026-10-20 ("tag den med" + "gør det pænere"). Fund: WED 21 har planlagt "Upper 3 - Speed" (top-baren viser den via `page.workout.dayType`, `WorkoutSessionViewModel.kt:~527`), men datostriben viser "—", fordi kilden er `getCompletedDayTypesInRange` (`WorkoutDao.kt:~225-239`, SQL `AND isCompleted = 1`) via `WorkoutSessionViewModel.kt:~1080-1087` → `completedDayTypes` → `WorkoutCalendarScreen.kt:468/625` → `DateStrip.kt:98/186`. Ingen ejerbeslutning imod (arkiv `logging/owner_decisions.md` #P2-8SP gælder kun størrelsen 8sp, som bevares).

## Krav

| # | Ændring |
|---|---|
| a | Data: hent dagtype for ALLE `planned_workouts` i vinduet (today ±45) med `isCompleted`-flag (én query; ny eller udvidet DAO-metode + repository). Behold `getCompletedDayTypesInRange`, hvis andre kaldere bruger den (grep). |
| b | VM: state får dagtype + status pr. dato (fx `Map<LocalDate, DayLabel>` med `dayType` og `isCompleted`). Opdateres samme sted som i dag. Injicér tid (`TimeSource`/injiceret `today`), ingen `LocalDate.now()` i ny kode. |
| c | DateStrip, gennemført dag: dagtype som i dag + lille prik (4dp, `SignalGreen`-token) over/ved dagtypen. |
| d | DateStrip, planlagt (ikke gennemført) dag: dagtype i `onSurfaceVariant` med `RestDayMarkerAlpha` (`Theme.kt:338`), ingen prik. |
| e | Hviledag uden planned workout: "—" uændret. 8sp-størrelse og `capDayTypeLabel` uændret. |
| f | Test: unit-test der viser at en fremtidig, ikke-gennemført planned workout giver en planlagt label, og en gennemført giver completed (repository- eller VM-niveau; følg `testing`-skillens VM-fælder, aldrig `runTest`/`advanceUntilIdle` på `WorkoutSessionViewModel`). |

Fravalg: top-barens undertitel (virker allerede), cellegeometri (`DateStrip.kt:84-88`), Room-skemaversion (ingen migration — kun query).
