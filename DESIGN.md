---
name: IronLog
description: High-precision strength training tracker with industrial ergonomics
colors:
  dark-primary: "#4C9AFF"
  dark-on-primary: "#04203F"
  dark-primary-container: "#0E2A4A"
  dark-on-primary-container: "#BFDCFF"
  dark-secondary: "#B7C3D6"
  dark-on-secondary: "#213041"
  dark-secondary-container: "#2E3542"
  dark-on-secondary-container: "#DCE4F0"
  dark-tertiary: "#34D399"
  dark-on-tertiary: "#032A1C"
  dark-tertiary-container: "#0F3B2C"
  dark-on-tertiary-container: "#6EE7B7"
  dark-error: "#FFB4AB"
  dark-on-error: "#690005"
  dark-error-container: "#93000A"
  dark-on-error-container: "#FFDAD6"
  dark-surface-container-lowest: "#0D0F12"
  dark-surface: "#121418"
  dark-surface-container-low: "#171A1F"
  dark-surface-container: "#1C2026"
  dark-surface-container-high: "#262B33"
  dark-surface-container-highest: "#30363F"
  dark-on-surface: "#E6E8EC"
  dark-on-surface-variant: "#A3AAB5"
  dark-outline: "#808A99"
  dark-outline-variant: "#3A404A"
  dark-inverse-surface: "#E6E8EC"
  dark-inverse-primary: "#1560D0"
  dark-warning: "#F5B83D"
  dark-on-warning: "#3D2A00"
  dark-warning-container: "#4A3800"
  dark-on-warning-container: "#FFE08A"
  dark-inverse-on-surface: "#2A2F36"
  dark-surface-dim: "#121418"
  dark-surface-bright: "#363C45"
  dark-scrim: "#000000"
  light-primary: "#1560D0"
  light-on-primary: "#FFFFFF"
  light-primary-container: "#DCE9FF"
  light-on-primary-container: "#0B3A80"
  light-secondary: "#4F5B6E"
  light-on-secondary: "#FFFFFF"
  light-secondary-container: "#D3DEEE"
  light-on-secondary-container: "#1A2433"
  light-tertiary: "#0B7A53"
  light-on-tertiary: "#FFFFFF"
  light-tertiary-container: "#C9F2E0"
  light-on-tertiary-container: "#0B5A3D"
  light-error: "#BA1A1A"
  light-on-error: "#FFFFFF"
  light-error-container: "#FFDAD6"
  light-on-error-container: "#410002"
  light-surface-container-lowest: "#FFFFFF"
  light-surface: "#F9FAFB"
  light-surface-container-low: "#F3F5F8"
  light-surface-container: "#E6E9EE"
  light-surface-container-high: "#DEE3EA"
  light-surface-container-highest: "#D5DBE3"
  light-on-surface: "#14171C"
  light-on-surface-variant: "#555D6B"
  light-outline: "#6F7787"
  light-outline-variant: "#C3C8D0"
  light-inverse-surface: "#2A2F36"
  light-inverse-primary: "#4C9AFF"
  light-warning: "#8A5A00"
  light-on-warning: "#FFFFFF"
  light-warning-container: "#FFE08A"
  light-on-warning-container: "#2B1D00"
  light-inverse-on-surface: "#EEF1F5"
  light-surface-dim: "#D9DEE5"
  light-surface-bright: "#F9FAFB"
  light-scrim: "#000000"
typography:
  hero-value:
    fontFamily: "JetBrains Mono, monospace"
    fontSize: "24sp"
    fontWeight: 700
    lineHeight: "26sp"
  headline:
    fontFamily: "Inter, sans-serif"
    fontSize: "20sp"
    fontWeight: 600
    lineHeight: "28sp"
  title:
    fontFamily: "Inter, sans-serif"
    fontSize: "18sp"
    fontWeight: 600
    lineHeight: "26sp"
  cell-value:
    fontFamily: "JetBrains Mono, monospace"
    fontSize: "18sp"
    fontWeight: 700
    lineHeight: "24sp"
    fontFeature: "tnum"
  body:
    fontFamily: "Inter, sans-serif"
    fontSize: "14sp"
    fontWeight: 400
    lineHeight: "20sp"
  label:
    fontFamily: "JetBrains Mono, monospace"
    fontSize: "12sp"
    fontWeight: 500
    lineHeight: "16sp"
    fontFeature: "tnum"
rounded:
  xs: "6dp"
  sm: "8dp"
  md: "12dp"
  lg: "16dp"
  xl: "20dp"
  xxl: "28dp"
  pill: "999dp"
spacing:
  xs: "4dp"
  sm: "8dp"
  md: "16dp"
  lg: "24dp"
  xl: "32dp"
components:
  button-primary:
    backgroundColor: "{colors.dark-primary}"
    textColor: "#FFFFFF"
    rounded: "{rounded.md}"
    height: "48dp"
  keypad-cell:
    backgroundColor: "{colors.dark-surface}"
    textColor: "#FFFFFF"
    rounded: "{rounded.sm}"
    height: "56dp"
  card-industrial:
    backgroundColor: "{colors.dark-surface}"
    rounded: "{rounded.md}"
    padding: "{spacing.md}"
---

# Design System: IronLog

## Overview
**Creative North Star: "The Heavy Forge Precision Console"**

IronLog er et kompromisløst industrielt præcisionsværktøj bygget til at blive betjent under maksimal fysisk anstrengelse. Designet afviser trendy bløde pastelfarver, bevægelse der får brugeren til at vente, og unødvendig pynt. Hvert element har en klar mekanisk funktion, krystalklar kontrast og øjeblikkelig taktil respons — med **høj informationstæthed uden pladsspild**.

**Nøglekarakteristika:**
- **Høj Kontrast & Læsbarhed:** Sort/grafit baggrunde med knivskarpe hvide og stål-blå accenter, der kan aflæses i kraftigt sollys eller med sved i øjnene.
- **Dual-Font System:** Inter til naturlig, venlig tekst og JetBrains Mono med `tnum` (tabulære tal) til samtlige vægte, reps, RPE og tidsmålinger (`IronLogCellValue = 18sp`, `IronLogHeroValue = 24sp`).
- **Taktil Ergonomi uden pladsspild:** `SetRowHeight = 56dp` som ydre touch-zone med kompakte `CellHeight = 44dp` datbokse indeni, så sæt-rækker både rammes sikkert med tommelfingeren og holder flere sæt synlige på skærmen samtidig.

## Colors
Alle farver er C1-rollerne fra `docs/redesign/handoffs/maalbillede-v3/Fundament.dc.html`; `Theme.kt` hardcoder dem i `lightColorScheme()`/`darkColorScheme()` — ingen generering, ingen rå hex uden for `ui/theme/`.
- **Én accent:** `primary` = fokus og interaktion (aktivt sæt, timer, primær handling). Valg (fane, filter, periode) bruger `secondaryContainer`.
- **Grøn = fremgang:** `tertiary` = færdigt sæt, PR og positivt delta; tilbagegang vises neutralt, aldrig rødt.
- **Advarsel og fejl:** `warning`/`warningContainer` (udvidet rolle) kun ved reel risiko; `error`/`errorContainer` til fejl og slet.
- **Flader:** `background` = `surface`; kort er `surfaceContainer`, sæt-celler `surfaceContainerHighest`, timer-bar `surfaceContainerHigh`; `surfaceTint = Color.Transparent`, så dybde kommer fra `surfaceContainer`-trinnene alene.
- **Kanter:** `outline` til ringe, ikoner og kanter (≥ 3:1 mod fladen); `outlineVariant` kun til hairline-adskillelse.
- **`activeCell`:** `primary` med 16 % alfa i mørkt tema og 10 % i lyst.
- **Blokke:** `primaryContainer` (Accumulation), `warningContainer` (Intensification), `errorContainer` (Peak), `tertiaryContainer` (Deload).

## Typography (Ingen "DOS-terminal" på almindelig tekst)
Typografien følger projektets kompakte `K13`-standard i `Theme.kt` (så store tal aldrig sprænger rækkebredden på telefonen):
- **`InterFontFamily` til ALLE ord, labels, undertitler og knapper:**
  - Overskrifter (`titleLarge = 18sp`, `titleMedium = 16sp`), brødtekst (`bodyMedium = 14sp`, `bodySmall = 12sp`), sheet-undertitler (`IronLogSheetSubtitle = 13sp`) samt almindelige UI-labels/undertitler (`vs prev 4w`, `Form Gap`, filter-dropdowns). `Inter` er ~18 % smallere end monospace og fjerner "DOS-terminal"-udseendet på tekst.
- **`DataFontFamily` (`JetBrains Mono`, `tnum`) KUN til reelle tal, tabeller, koder og timere:**
  - `IronLogHeroValue` (`24sp`, `lineHeight = 26sp`): Kun til **1 primært fokustal** i en top-bar/KPI (fx aktiv hviletimer eller Total Targets).
  - `IronLogCellValue` (`18sp`, `lineHeight = 24sp`): Sæt-cellernes tal (`KG`, `REPS`, `RPE`) — større end `bodyLarge` (`16sp`), men kompakt nok til aldrig at klemme øvelsesnavnet.
  - `IronLogAxisLabel` (`12sp`) / `labelSmall` (`11sp` til tal-badges som `1/2`, `0/3`, `e1RM 159.0`): Kompakte numeriske tags og graf-akser.
- **Optisk Typografisk Adskillelse:** Numre med måleenheder formateres så *tallet* bærer primær vægt (`DataFontFamily`, fed, fuld kontrast), mens *enheden* (`kg`, `reps`, `min`, `@RPE`) er dæmpet med `onSurfaceVariant` og sat ned i størrelse.

## Layout & Pladsøkonomi
- **Skærmpadding:** Konsekvent `16.dp` horisontal padding på alle primære skærme (`ScreenPadding`).
- **Sektionsafstande:** `16.dp`–`24.dp` lodret luft mellem sektionskort; undgå spildplads i toppen af skærme så primære data starter over folden.
- **Bund-frigang:** Minimum `32.dp` bund-padding over fodbjælker og floating knapper for at sikre fuld scrolle-adgang.

## Elevation, Tonale Flader & Moderne Overlays (Slut med "Wireframe-rammer")
IronLog undgår "CAD-wireframe"-udseendet (hvor hvert kort, hver tast og hver knap har en hård `1dp` grå streg-ramme):
- **Tonale flader frem for `1dp`-kasserammer:** Kort, taster (`NumericKeypad`) og inputfelter adskilles i mørkt tema via tonen, i lyst tema via tonen + `CardShadowElevation`: `surfaceContainerLow` → `surfaceContainer` → `surfaceContainerHigh`. Brug kun en synlig kant (`primary` / `ControlBorder`) på det **aktive/fokuserede** felt eller hvor to identiske flader mødes.
- **Kortskygge (`CardShadowElevation`):** `IndustrialSectionCard` har `2.dp` skygge i lyst tema og `0.dp` i mørkt (skygger er usynlige på `surface`). `GroupedCardItem` bruger samme token med skyggeomrids forlænget forbi indre kanter og klippet ved rækkegrænsen (ingen sømme mellem rækker).
- **Menuflade (`MenuBorder`):** ⋮-menuer (`IronLogOverflowMenu`) har 16dp hjørner (`SheetSectionShape`); mørkt: `surfaceContainerHighest` uden kant (løftet flade + M3-skygge); lyst: `surfaceContainer` + `1dp outline` + skygge.
- **Sticky Bars, Aktiv Hviletimer & Floating Overlays (`Haze`):** Anvender `dev.chrisbanes.haze:haze` (`1.5.4`) med subtil surface-tint og `1dp` top/bund-hairline, så indhold der scroller ind under top-bar, hviletimer eller bund-bar skaber dybde uden at stjæle ekstra vertikal skærmplads.
- **Grafer (Data-først, ingen gitter-støj):** Fjern lodrette gitterlinjer; hold vandrette hjælpelinjer solide og afdæmpede (`alpha ≤ 0.14f`), så selve datakurven (`primary` + subtil vertikal gradient-fill) dominerer visuelt.

## Shapes, Badges & Ikoner (`graphics-shapes` & `icons-lucide`)
Hjørneradier er fastlåst til syv trin: `6` (indre led i knapgrupper og kompakte tags, `IronLogCompactShape`), `8` (chips og mærker, `MaterialTheme.shapes.small`), `12` (sæt-celler, `SetCellShape`), `16` (knapper/FAB og sektioner, `MaterialTheme.shapes.medium` og `SheetSectionShape`), `20` (listeender), `28` (kort, `MaterialTheme.shapes.large`, samt `SheetShape`/`DialogShape`) og `pill` (`PillShape` til periode-/dagvælger-ender).
- **Status Chips, PR-markører & Badges:** 8dp eller geometriske polygon-badges via `androidx.graphics:graphics-shapes` (`1.0.1`) til PR/RPE-indikatorer.
- **Ikoner:** Skarpe, tekniske 2px stroke-ikoner fra `com.composables:icons-lucide` (`1.1.0`) suppleret af `material-icons-extended`.
- **Touch Targets:** Ydre hit-box minimum `48.dp` (`SetRowHeight = 56.dp`, `SecondaryActionHeight = 48.dp`), mens det visuelle indre felt (`CellHeight = 44.dp`, `ChipMinHeight = 38.dp`) holdes kompakt for at bevare skærmplads.

## Sheets & Dialoger
- **Former:** `SheetShape` = 28dp top; `DialogShape` = 28dp; `PillShape` = pill (`999dp`); `SheetSectionShape` = 16dp. `IronLogShapes` = 8/16/28dp.
- **Rum:** `SheetGutter` = 20dp vandret. `IronLogBottomSheet`: 36×4dp drag-handle (8dp top / 8dp bund), header fast, sticky footer med 12dp mellemrum + `navigationBarsPadding()`, `imePadding()` på indholdet.
- **Flader:** `SheetContainer` = `surfaceContainerLowest` (lyst) / `surfaceContainer` (mørkt). `IronLogSheetSection` = `surfaceContainer` + `CardShadowElevation` (lyst) / `surfaceContainerHigh` (mørkt); 16dp mellem sektioner. `DialogContainer` = `surfaceContainerLowest` (lyst) / `surfaceContainerHigh` (mørkt). Sheetet har ingen egen skygge (scrim adskiller). `SheetScrim` = `scrim` 0,40 (lyst) / 0,60 (mørkt).
- **`IronLogSheetHeader`:** `titleLarge` SemiBold `onSurface` (ikke `primary`), sentence case; valgfri `subtitle` i 13sp `onSurfaceVariant`; valgfrit Lucide-ikon i 36dp `primaryContainer`-cirkel med `primary`-tint; luk = Lucide `X` 20dp i 40dp `surfaceContainerHigh`-cirkel (48dp touch).
- **`IronLogSelectableRow`:** 16dp-hjørner, min. 56dp; valgt = `primaryContainer` + `SelectionBlueOnTint`-tekst + Lucide `Check` 20dp; ikke valgt = transparent; slots `title`, `supportingText` og `leading`; `role` vælger RadioButton/Checkbox.
- **`IronLogSheetSearchField` / `IronLogSheetFilterChip`:** søgefelt 48dp pill på sektionsfyld med Lucide `Search`; chips 36dp pill, valgt = `primaryContainer`/`SelectionBlueOnTint` + check, ellers sektionsfyld, ingen kant.
- **`IronLogSheetFooter`:** primær = fyldt `PillShape`; sekundær/annullér = `IronLogTertiaryButton` i `PillShape`, uden kant, med `surfaceContainerHigh`-fyld.
- **`IronLogConfirmDialog`:** `DialogShape` + `DialogContainer`; valgfrit ikon i 40dp cirkel (`errorContainer`/`onErrorContainer` ved `destructive`, ellers `primaryContainer`/`onPrimaryContainer`); confirm = fyldt pill (`error`/`primary`); dismiss = tonal pill (`surfaceContainerHighest`/`onSurface`).

## Components & Normalisering
- **Komponent-Normalisering:** Gentages et UI-mønster 2+ steder, *skal* det anvende vores standardkomponenter i stedet for ad-hoc implementation:
  - `IndustrialSectionCard`: Rektangulært kort med tonal fladeadskillelse, semantisk heading-titel og intern 16dp polstring.
  - `KpiTile`: Standard 3-kolonne/2-kolonne KPI-flise med `DataFontFamily`-primærværdi og `Inter`-sublabel.
  - `IronLogSheetHeader`: Standardiseret bundskuffe-header med `titleLarge` SemiBold `onSurface`-titel, valgfrit ikon og 40dp lukkecirkel i 48dp touch-target.
  - `NumericKeypad`: Integreret bund-tastatur med tonale talfelter (`56dp`) uden støjende kasserammer, auto-advance, direkte RPE-trin og decimalbeskyttelse.
  - `UnifiedSetRow`: `SetRowHeight = 56dp` touch-række med kompakte, taktile input-celler (`SET`, `KG`, `REPS`, `RPE`, checkbox), subtil grøn/tonal række-tint på fuldførte sæt (frem for løse streger under hvert tal) og en lav-profil bundrække til `+ Add Set` / `Remove`.
  - `MetaBadge`: Kompakte statusmærkater (f.eks. "PR", "WARMUP", "DROP", "BODYWEIGHT").
  - Redesign-mål: `SetCellShape` (12dp hjørner på sæt-celler), `CollapsedExerciseCardHeight = 64dp` (sammenfoldet øvelseskort).

## Impeccable Ergonomics & Interaction Discipline

1. **Status-Badges & Versaler:** Status-badges med `signalPalette`-farver og `RoundedCornerShape(8.dp)`. Versaler KUN til korte koder og forkortelser (`PR`, `RPE`, `OK`, `BB`/`DB`, `ACC`/`INT`/`DEL`, muskelkoder `CHE 8/11`, ugedage `MON`). Statusord, navne, knapper og overskrifter skrives i Sentence case (`On target`, `New block PR`, `Zero volume`) eller som brugeren skrev navnet.
2. **Taktil Haptisk Respons:** Hver eneste afsluttede handling (sæt-afkrydsning, stepper-klik, keypad-tast, bottom sheet valg) SKAL afgive en præcis haptisk puls (`TouchRole.TICK`).
3. **Zero Layout-Jank Invarianter:** Containere og rækker med dynamisk indhold skal have eksplicitte minimumshøjder og `DataFontFamily` med `tnum`, så kort, tabeller og grafer aldrig hopper under opdatering.
4. **Anti-Nesting (Ingen Cards-Inside-Cards):** Maksimalt ét ydre kort-lag (`IndustrialSectionCard` / `AnalyticsCard`). Indvendig opdeling udføres med sektionsluft (8–16dp) eller `1dp` `DividerHairline`.
5. **Mekanisk Motion & Zero Latency:** Bevægelse er tilladt, når den forklarer en tilstandsændring (udfoldning `animateContentSize`, listeændring `animateItem`), og forbudt, når brugeren skal vente på den. Kun alpha-fades eller `spring(stiffness = StiffnessMediumLow)`, ≤ 200ms, aldrig blokerende input; ingen animation i rækker under aktiv sætlogning.

## Do's and Don'ts
- **DO:** Brug `DataFontFamily` (`tnum`) til **tal, vægte, RPE og timere** — og `InterFontFamily` til **ord, undertitler og forklarende labels**.
- **DO:** Brug tonale overflader (`surfaceContainer*`) frem for hårde `1dp`-rammer om alle kort og taster.
- **DO:** Brug `Haze` på sticky top-/timer-bars, så de føles lette og ikke stjæler skærmplads.
- **DO:** Brug `haptic.perform(TouchRole.TICK)` ved alle interaktive bekræftelser og non-breaking space `\u00A0` mellem tal og enheder (`100\u00A0kg`).
- **DON'T:** Tegn aldrig stiplede gitterlinjer på begge akser i grafer, så gitteret larmer mere end datalinjen.
- **DON'T:** Byg aldrig kort inde i kort (Cards-inside-Cards), og brug aldrig rå hex-farveliteraler (`Color(0xFF...)`) eller rå `fontSize = N.sp` udenfor `ui/theme/Theme.kt` (`designRules`).
