---
name: IronLog
description: High-precision strength training tracker with industrial ergonomics
colors:
  primary: "#2563EB"
  primary-light: "#3B82F6"
  primary-dark: "#1D4ED8"
  graphite: "#374151"
  graphite-light: "#4B5563"
  graphite-dark: "#1F2937"
  charcoal: "#111827"
  slate-gray: "#6B7280"
  signal-green: "#16A34A"
  signal-orange: "#F97316"
  signal-red: "#DC2626"
  signal-amber: "#F59E0B"
  signal-yellow: "#EAB308"
  bg-dark: "#0F0F0F"
  surface-dark: "#1A1A1A"
  surface-variant-dark: "#262626"
  bg-light: "#E9ECF0"
  surface-light: "#FFFFFF"
  surface-variant-light: "#F3F4F6"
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
  xs: "2dp"
  sm: "4dp"
  md: "8dp"
  lg: "12dp"
  xl: "16dp"
spacing:
  xs: "4dp"
  sm: "8dp"
  md: "16dp"
  lg: "24dp"
  xl: "32dp"
components:
  button-primary:
    backgroundColor: "{colors.primary}"
    textColor: "#FFFFFF"
    rounded: "{rounded.md}"
    height: "48dp"
  keypad-cell:
    backgroundColor: "{colors.surface-dark}"
    textColor: "#FFFFFF"
    rounded: "{rounded.sm}"
    height: "56dp"
  card-industrial:
    backgroundColor: "{colors.surface-dark}"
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
Paletten er forankret i stål, grafit og kulfarver med strengt reserverede semantiske statusfarver (`signalPalette`).
- **Primary / Brand:** `SteelBlue` (`#2563EB` / `#3B82F6` i dark mode) bruges til aktive tilstande, navigationsfokus og primære handlinger.
- **Surface Ramp:** Mørkt: tonal adskillelse fra `#0F0F0F` (baggrund) over `#1A1A1A` (overflade) til `#262626` (varianter/kort). Lyst: `#E9ECF0` (baggrund) → `#FFFFFF` (overflade) → `#F3F4F6` (kort); trinene er 1,08–1,16:1 og bæres derfor af `CardShadowElevation`, ikke af tonen alene.
- **Semantiske Signalfarver:** 
  - `SignalGreen` (`#16A34A`): Fuldførte sæt, PRs, optimal readiness.
  - `SignalAmber` / `SignalYellow` (`#F59E0B`): Moderate afvigelser, tæt på grænse.
  - `SignalRed` (`#DC2626`): Fejl, afbrudte flows, regression warnings.
  - `SignalOrange` (`#F97316`): Høj træthed/fatigue.
- **Blokfarver (periodisering):** `BlockAccumulation*`, `BlockIntensification*`, `BlockPeak*`, `BlockDeload*` (Light/Dark-par, `Theme.kt:494-501`); vælges kun via `blockAccent(block)` med tekst i `blockAccentContent()`.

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
- **Kortskygge (`CardShadowElevation`):** `IndustrialSectionCard` har `2.dp` skygge i lyst tema og `0.dp` i mørkt (skygger er usynlige på `#0F0F0F`). `GroupedCardItem` bruger samme token med skyggeomrids forlænget forbi indre kanter og klippet ved rækkegrænsen (ingen sømme mellem rækker).
- **Menuflade (`MenuBorder`):** ⋮-menuer (`IronLogOverflowMenu`) har 16dp hjørner (`SheetSectionShape`); mørkt: `surfaceContainerHighest` `#2E2E2E` uden kant (løftet flade + M3-skygge); lyst: `surfaceContainer` + `1dp SlateGray` (4,39:1) + skygge.
- **Sticky Bars, Aktiv Hviletimer & Floating Overlays (`Haze`):** Anvender `dev.chrisbanes.haze:haze` (`1.5.4`) med subtil surface-tint og `1dp` top/bund-hairline, så indhold der scroller ind under top-bar, hviletimer eller bund-bar skaber dybde uden at stjæle ekstra vertikal skærmplads.
- **Grafer (Data-først, ingen gitter-støj):** Fjern lodrette gitterlinjer; hold vandrette hjælpelinjer solide og afdæmpede (`alpha ≤ 0.14f`), så selve datakurven (`ChartBlue` + subtil vertikal gradient-fill) dominerer visuelt.

## Shapes, Badges & Ikoner (`graphics-shapes` & `icons-lucide`)
- **Knapper og Kort:** `RoundedCornerShape(8.dp)` eller `12.dp` for en robust industrifornemmelse.
- **Status Chips, PR-markører & Badges:** `RoundedCornerShape(4.dp)` (`MetaBadges`) eller geometriske polygon-badges via `androidx.graphics:graphics-shapes` (`1.0.1`) til PR/RPE-indikatorer.
- **Ikoner:** Skarpe, tekniske 2px stroke-ikoner fra `com.composables:icons-lucide` (`1.1.0`) suppleret af `material-icons-extended`.
- **Touch Targets:** Ydre hit-box minimum `48.dp` (`SetRowHeight = 56.dp`, `SecondaryActionHeight = 48.dp`), mens det visuelle indre felt (`CellHeight = 44.dp`, `ChipMinHeight = 38.dp`) holdes kompakt for at bevare skærmplads.

## Sheets & Dialoger
- **Former:** `SheetShape` = 28dp top; `DialogShape` = 28dp; `PillShape` = `CircleShape`; `SheetSectionShape` = 16dp. App-brede `Shapes` er urørt.
- **Rum:** `SheetGutter` = 20dp vandret. `IronLogBottomSheet`: 36×4dp drag-handle (8dp top / 8dp bund), header fast, sticky footer med 12dp mellemrum + `navigationBarsPadding()`, `imePadding()` på indholdet.
- **Flader:** `SheetContainer` = `surfaceContainerLowest` (lyst) / `surfaceContainer` `#1F1F1F` (mørkt). `IronLogSheetSection` = `surfaceContainer` + `CardShadowElevation` (lyst) / `surfaceContainerHigh` `#262626` (mørkt); 16dp mellem sektioner. `DialogContainer` = `surfaceContainerLowest` (lyst) / `surfaceContainerHigh` (mørkt). Sheetet har ingen egen skygge (scrim adskiller). `SheetScrim` = sort 0,40 (lyst) / 0,60 (mørkt).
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
  - Redesign-mål: `SetCellShape` (10dp hjørner på sæt-celler), `CollapsedExerciseCardHeight = 64dp` (sammenfoldet øvelseskort), `BottomNavBarHeight = 64dp` (`ShortNavigationBar`).

## Impeccable Ergonomics & Interaction Discipline

1. **Status-Badges & Versaler:** Status-badges med `signalPalette`-farver og `RoundedCornerShape(4.dp)`. Versaler KUN til korte koder og forkortelser (`PR`, `RPE`, `OK`, `BB`/`DB`, `ACC`/`INT`/`DEL`, muskelkoder `CHE 8/11`, ugedage `MON`). Statusord, navne, knapper og overskrifter skrives i Sentence case (`On target`, `New block PR`, `Zero volume`) eller som brugeren skrev navnet.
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
