# HANDOFF — Runde 2: versaler (VS-01) og Log-kort + badges (LK-01)

Ejer-go 2026-10-20 ("start halvdelen": A + B/C fra forslaget; D FAB og E Activate venter). Goldens re-recordes samlet efter redesign (`docs/baseline.md` §3).

## VS-01 — Versaler → Title Case (gren `agents/ui-versaler`)

| # | Ændring | Sted |
|---|---|---|
| a | Bundmenu-labels: "Analytics", "Log", "Programs", "Library", "Settings" | `nav/BottomNavDestination.kt` (alle `label =`) |
| b | Primær- og tertiærknap uppercaser ikke længere; `letterSpacing = 0.5.sp` fjernes | `ui/components/IronLogButtons.kt:102`, `:166` (+ KDoc `:142`) |
| c | Alle kaldsteder af `IronLogPrimaryButton(text = …)` / `IronLogTertiaryButton(text = …)` med versal-literal → Title Case ("START WORKOUT" → "Start Workout", "SAVE ALL" → "Save All"). Find med grep (40 kaldsteder) | hele `app/src/main` |
| d | Log-undertitel: dayType uden `.uppercase`, "TODAY" → "Today", "EDITING" → "Editing" | `nav/IronLogScaffold.kt:203`, `:216`, `:219` |
| e | DateStrip-markøren "TODAY" → "Today" | `ui/screens/training/log/DateStrip.kt:307` |
| f | Sektionsoverskrifter "ACTIVE"/"INACTIVE" → "Active"/"Inactive"; `uppercaseLabel`-parameteren og dens gren fjernes (kun 2 kaldere) | `TrainingProgramListScreen.kt:292-293`, `:344-345`; `ui/components/IronLogRows.kt:326`, `:410-415` |
| g | Tests i `app/src/test/` der asserter de gamle versal-strenge opdateres (grep), ikke goldens | `app/src/test/` |

Fravalg: data-tags i JetBrains Mono (muskel-chips "CHE 8/11", DateStrip-dagtyper "UPPER 2…", SET/KG/REPS/RPE-kolonner) forbliver versaler — de er data, ikke handlinger. `"START ${…}"` i `WorkoutSessionComponents.kt:1547` hører til LK-01-filen og ændres der.

## LK-01 — Log-øvelseskort og tællerbadge (gren `agents/ui-logkort`)

```
FØR                                         EFTER
████████████████████████████████████████    ╭────────────────────────────────────╮
 Deadlift · Barbell          [✓ 3/3] ⋮ ⌄     │ Deadlift · Barbell      ✓ 3/3  ⋮ ⌄ │  shapes.large, surfaceContainer
 ✓ Top 215×4 @8                              │ ✓ Top 215×4 @8                     │
████████ (tyk sort streg) ███████████       ╰────────────────────────────────────╯
                                               8dp luft, 16dp sidemargin
```

| # | Ændring | Sted |
|---|---|---|
| a | **Megafil-regel:** `ExerciseGridCard` (`WorkoutSessionComponents.kt:197-534`, fil 2218 linjer) udtrækkes til `ui/screens/training/log/ExerciseGridCard.kt` i samme commit; `PROJEKTKORT.md` opdateres | ny fil |
| b | Kortet: afrundet `shapes.large`, fyld `surfaceContainer`, ingen kant-til-kant-flade, ingen tykke separatorer mellem kort | `ExerciseGridCard.kt` |
| c | Listen: `horizontal = ScreenPadding`, `Arrangement.spacedBy(8.dp)` mellem kort (eller tilsvarende padding pr. item) | `WorkoutSessionScreen.kt:228` |
| d | Tællerbadge ("3/3", "1/2", "0/3"): tonal fyld uden kant. Færdig: grøn tint + `SignalGreenOnTint`; i gang: amber tint + `SignalAmberOnTint`; ikke startet: `surfaceContainerHigh` + `onSurfaceVariant`. Brug eksisterende tint-tokens i `Theme.kt` (ingen nye hex) | badge-komponenten i `ExerciseGridCard` |
| e | `"START ${…uppercase}"` → `"Start ${displayName}"` | `WorkoutSessionComponents.kt:1547` |

Fravalg: sæt-rækkerne (`WorkoutSetRowComponents.kt`, fase 2), DateStrip, muskelbaren, PostSession-sektionen.

## Accept (begge)

1. `python tools/detect_antipatterns.py <ændrede filer>` → 0 fund (berørte filer saneres; kommentarblokke > 3 linjer i redigerede funktioner).
2. Ingen `Color(0x…)`/rå `fontSize` uden for `ui/theme/`.
3. Argon: `./gradlew testDebugUnitTest assembleDebug designRules printTestCount` grøn efter fletning; telefon begge temaer.

## Kandidatfund (efter QA 2026-10-20)

- [LUKKET 2026-10-24 — bortfalder med C1 (#26)] Dialog-knapper i versaler via `IronLogConfirmDialog.kt:84` (TextButton): "DELETE", "DISCARD", "REPLACE", "CONTINUE", "KEEP EDITING", "STAY", "KEEP" — `EditExerciseScreen.kt:151/157/166`, `WorkoutSessionScreen.kt:195`, `WorkoutCalendarScreen.kt:386-402`.
- [LUKKET 2026-10-20 — main kompilerede ikke efter 42f206d (forkert `rememberSaveable`-import); rettet i 3b9c977 via VS-01-merge ce926f7] Argon flettede LK-01 uden ny kompilering efter reviewerens rettelse.
- Info: Active/Inactive-overskrifter er 16sp bodyLarge (default gendannet for ExerciseLibrary-kalderen, `IronLogRows.kt:388-390`).
