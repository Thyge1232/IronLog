# HANDOFF — Top-bar og sekundærknap (modernisering, runde 1)

Ejer-go 2026-10-20 (punkt 1+2 fra telefongennemgang; screenshots i sessionens scratchpad). Eksisterende designregler for top-bar/knapper tilsidesættes for denne runde. Roborazzi-goldens re-recordes samlet efter redesign-runderne (ejerbeslutning 2026-10-20) — røde goldens er forventede og blokerer ikke denne runde.

## TB-01 — `CompactIndustrialTopBar` (ui/components/CompactIndustrialTopBar.kt)

```
FØR                                           EFTER
┌──────────────────────────────────────┐      ┌──────────────────────────────────────┐
│ [IL] ▌ UPPER/LOWER BENCH          ⋮ │      │ Upper/Lower Bench                 ⋮ │
│      ▌ Intensification · Wk 1        │      │ Intensification · Wk 1 · Lower 2 …   │
│        LOWER 2 - HINGE               │      └──────────────────────────────────────┘
├──────────────────────────────────────┤        (ingen divider; titel titleLarge SemiBold)
```

| # | Ændring | Linjer |
|---|---|---|
| a | Fjern logo-feltet "IL" (`else`-grenen). Uden `onBack`: start-padding 16dp. `LogoTile`/`LogoGlyph`-tokens i `Theme.kt` bevares (bruges i `DesignSystemScreenshotTest.kt:244`) | 67-87 |
| b | Fjern den blå lodrette accent-streg + dens `Spacer` | 95-101 |
| c | Titel: ingen `uppercase`, ingen `letterSpacing`; `typography.titleLarge`, `FontWeight.SemiBold` | 103-111 |
| d | Undertitel: `typography.bodySmall`, `maxLines = 1`, default `subtitleColor = colorScheme.onSurfaceVariant` | 46, 113-123 |
| e | Fjern `HorizontalDivider` | 128-131 |
| f | Rækkens `heightIn(min = 56.dp)` | 55 |

Kaldsteder (titler til Title Case, da baren ikke længere uppercaser):
`BackupScreen.kt:97` "Backup & Restore" · `AiExportScreen.kt:410` "AI Coach Studio" · `AnalyticsScreen.kt:319` "Analytics" · `SettingsScreen.kt:95` "Settings" · `EditExerciseScreen.kt:181` "Create Exercise"/"Edit Exercise" · `ExerciseLibraryScreen.kt:168` "${n} selected", `:190` "Exercise Library" · `ProgramBuilderScreen.kt:463` "Program Builder" · `TrainingProgramListScreen.kt:242` "My Programs" · `VolumeCockpitScreen.kt:179` "Volume".

`IronLogScaffold.kt:225-233`: undertitel samles med `" · "` i stedet for `"\n"`; `subtitleColor = TextBlue`-overstyringen fjernes (default onSurfaceVariant).

## BT-01 — `IronLogSecondaryButton` (ui/components/IronLogButtons.kt:246-311)

```
FØR:  ╭─────────────────────╮  blå kant (primary 0,7α) + 35 % primaryContainer
      │  ⟳  Copy from History │
      ╰─────────────────────╯
EFTER: ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓  tonal: surfaceContainerHigh, ingen kant, tekst TextBlue
       ▓  ⟳  Copy from History ▓  (= SetActionPill, WorkoutSetRowComponents.kt:381-389)
```

| # | Ændring |
|---|---|
| a | `OutlinedButton` → `Button` med `containerColor = colorScheme.surfaceContainerHigh`, `contentColor = TextBlue`, ingen `border` |
| b | Parameteren `borderColor` fjernes; eneste kalder `TrainingProgramListScreen.kt:673` mister argumentet (+ kommentarblok 663-672) |
| c | `contentColor`-parameteren bevares (default `TextBlue`) |

Kontrast (TextBlue på surfaceContainerHigh, beregnet fra `Theme.kt:128/160/359-360`): light `#1E40AF` på `#ECEEF1`, dark `#93C5FD` på `#262626` — begge > 4,5:1 `[UMÅLT — verificeres af reviewer med ui-measure]`.

## Fravalg (ikke i runden)

`IronLogTertiaryButton` (outlined Cancel/Close forbliver laveste tier) · bundmenuens versaler · badges/chips · FAB'er · Activate-knappens placering · de øvrige `OutlinedButton`/`BorderStroke` i 21 filer. Nye fund → kandidatfund, ikke bygges.

## Accept

1. `python tools/detect_antipatterns.py <ændrede filer>` → 0 fund (kommentarblokke > 3 linjer i `IronLogButtons.kt` og `CompactIndustrialTopBar.kt` saneres i samme commit).
2. `./gradlew assembleDebug designRules` grøn; `testDebugUnitTest` grøn (Roborazzi-pixeldiff ekskluderet, se ovenfor).
3. Telefon: Log, Programs, Settings i begge temaer — én titellinje + én undertitellinje, ingen IL-felt, sekundærknapper uden kant.

## Kandidatfund (ikke bygget)

- [LUKKET 2026-10-24 — bortfalder med C1 (#26)] `IronLogScaffold.kt:219`: undertitlens dayType er stadig `.uppercase(Locale.ENGLISH)` + "TODAY"/"EDITING" i versaler (frisk Argon-review TB-01, 2026-10-20).
- [LUKKET 2026-10-24 — bortfalder med C1 (#26)] 51 kommentarblokke > 3 linjer i title-kaldstedsfilerne (TrainingProgramList 26, AiExport 9, Settings 9, ExerciseLibrary 8, Backup 1) — ikke saneret pga. parallel gren.
- [LUKKET 2026-10-20 — ejer valgte primaryContainer] BT-01 fyld `surfaceContainerHigh` var 1,02:1 mod light background; nu `primaryContainer` (fyld/bg 1,03 light · 1,67 dark; TextBlue/fyld 7,15 · 6,38).
