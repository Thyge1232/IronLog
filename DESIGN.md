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

IronLog er et kompromisløst industrielt præcisionsværktøj bygget til at blive betjent under maksimal fysisk anstrengelse. Designet afviser trendy bløde pastelfarver, flydende animationer der forsinker brugeren, og unødvendig pynt. Hvert element har en klar mekanisk funktion, krystalklar kontrast og øjeblikkelig taktil respons — med **høj informationstæthed uden pladsspild**.

**Nøglekarakteristika:**
- **Høj Kontrast & Læsbarhed:** Sort/grafit baggrunde med knivskarpe hvide og stål-blå accenter, der kan aflæses i kraftigt sollys eller med sved i øjnene.
- **Dual-Font System:** Inter til naturlig, venlig tekst og JetBrains Mono med `tnum` (tabulære tal) til samtlige vægte, reps, RPE og tidsmålinger (`IronLogCellValue = 18sp`, `IronLogHeroValue = 24sp`).
- **Taktil Ergonomi uden pladsspild:** `SetRowHeight = 56dp` som ydre touch-zone med kompakte `CellHeight = 44dp` datbokse indeni, så sæt-rækker både rammes sikkert med tommelfingeren og holder flere sæt synlige på skærmen samtidig.

## Colors
Paletten er forankret i stål, grafit og kulfarver med strengt reserverede semantiske statusfarver (`signalPalette`).
- **Primary / Brand:** `SteelBlue` (`#2563EB` / `#3B82F6` i dark mode) bruges til aktive tilstande, navigationsfokus og primære handlinger.
- **Surface Ramp:** Tonal adskillelse fra `#0F0F0F` (baggrund) over `#1A1A1A` (overflade) til `#262626` (varianter/kort).
- **Semantiske Signalfarver:** 
  - `SignalGreen` (`#16A34A`): Fuldførte sæt, PRs, optimal readiness.
  - `SignalAmber` / `SignalYellow` (`#F59E0B`): Moderate afvigelser, tæt på grænse.
  - `SignalRed` (`#DC2626`): Fejl, afbrudte flows, regression warnings.
  - `SignalOrange` (`#F97316`): Høj træthed/fatigue.

## Typography
Typografien følger projektets kompakte `K13`-standard i `Theme.kt` (så store tal aldrig sprænger rækkebredden på telefonen):
- **InterFontFamily:** Anvendes til overskrifter (`titleLarge = 18sp`, `titleMedium = 16sp`), brødtekst (`bodyMedium = 14sp`, `bodySmall = 12sp`) og knapper.
- **DataFontFamily (JetBrains Mono, `tnum`):** Anvendes konsekvent til numeriske værdier:
  - `IronLogHeroValue` (`24sp`, `lineHeight = 26sp`): Kun til **1 primært fokustal** i en top-bar/KPI (fx aktiv hviletimer eller Total Targets).
  - `IronLogCellValue` (`18sp`, `lineHeight = 24sp`): Sæt-cellernes tal (`KG`, `REPS`, `RPE`) — større end `bodyLarge` (`16sp`), men kompakt nok til aldrig at klemme øvelsesnavnet.
  - `labelMedium` (`12sp`) / `IronLogAxisLabel` (`12sp`) / `labelSmall` (`11sp`): Kompakt metadata, chips og graf-akser.
- **Optisk Typografisk Adskillelse:** Numre med måleenheder formateres så *tallet* bærer primær vægt (`DataFontFamily`, fed, fuld kontrast), mens *enheden* (`kg`, `reps`, `min`, `@RPE`) er dæmpet med `onSurfaceVariant` og sat ned i størrelse.

## Layout & Pladsøkonomi
- **Skærmpadding:** Konsekvent `16.dp` horisontal padding på alle primære skærme (`ScreenPadding`).
- **Sektionsafstande:** `16.dp`–`24.dp` lodret luft mellem sektionskort; undgå spildplads i toppen af skærme så primære data starter over folden.
- **Bund-frigang:** Minimum `32.dp` bund-padding over fodbjælker og floating knapper for at sikre fuld scrolle-adgang.

## Elevation, Depth & Moderne Overlays (`Haze`)
IronLog kombinerer flade, høj-kontrast datakort på lærredet med moderne **translucent blur (`dev.chrisbanes.haze:haze`)** på overliggende kontrolflader:
- **Kort på lærredet:** Flad, tonal lagdeling (`surface` `#1A1A1A` mod `background` `#0F0F0F`) og `1dp` `DividerHairline` (`SlateGray.copy(alpha = 0.65f)`).
- **Sticky Bars, Aktiv Hviletimer & Floating Overlays (`Haze`):** Anvender `haze` / `hazeChild` med subtil surface-tint og `1dp` top/bund-hairline, så indhold der scroller ind under top-bar, hviletimer eller bund-bar skaber dybde uden at stjæle ekstra vertikal skærmplads.
- **Modale Ark (`ModalBottomSheet`):** Tonal elevation (`surfaceContainerHigh`) med skarp `IronLogSheetHeader`.

## Shapes, Badges & Ikoner (`graphics-shapes` & `icons-lucide`)
- **Knapper og Kort:** `RoundedCornerShape(8.dp)` eller `12.dp` for en robust industrifornemmelse.
- **Status Chips, PR-markører & Badges:** `RoundedCornerShape(4.dp)` (`MetaBadges`) eller geometriske polygon-badges via `androidx.graphics:graphics-shapes` (`1.0.1`) til PR/RPE-indikatorer.
- **Ikoner:** Skarpe, tekniske 2px stroke-ikoner fra `com.composables:icons-lucide` (`1.1.0`) suppleret af `material-icons-extended`.
- **Touch Targets:** Ydre hit-box minimum `48.dp` (`SetRowHeight = 56.dp`, `SecondaryActionHeight = 48.dp`), mens det visuelle indre felt (`CellHeight = 44.dp`, `ChipMinHeight = 38.dp`) holdes kompakt for at bevare skærmplads.

## Components & Normalisering
- **Komponent-Normalisering:** Gentages et UI-mønster 2+ steder, *skal* det anvende vores standardkomponenter i stedet for ad-hoc implementation:
  - `IndustrialSectionCard`: Rektangulært kort med semantisk heading-titel, `DividerHairline` og intern 16dp polstring.
  - `KpiTile`: Standard 3-kolonne/2-kolonne KPI-flise med label, primærværdi og sublabel.
  - `IronLogSheetHeader`: Standardiseret bundskuffe-header med stor fed `primary` titel og 48dp lukkeknap.
  - `NumericKeypad`: Integreret bund-tastatur med store talfelter (`56dp`), auto-advance, direkte RPE-trin og decimalbeskyttelse.
  - `UnifiedSetRow`: `SetRowHeight = 56dp` touch-række med `CellHeight = 44dp` indre felter (`SET`, `KG`, `REPS`, `RPE`, checkbox) og tydelig visuel forskel på *aktivt sæt* vs. *fuldført sæt*.
  - `MetaBadge`: Kompakte statusmærkater (f.eks. "PR", "WARMUP", "DROP", "BODYWEIGHT").

## Impeccable Ergonomics & Interaction Discipline

### 1. Karakter & Markante Status-Badges (Make It Bolder)
- Undgå sterile "corporate gray" templates. Brug rå, kompromisløse status-badges (`PR`, `OVERLOADED`, `FATIGUE DROP`, `WARMUP`) med `signalPalette` farver, `RoundedCornerShape(4.dp)` og fed uppercase `labelSmall` typografi.

### 2. Taktil Haptisk Respons (Haptic Feedback)
- Hver eneste afsluttede handling (sæt-afkrydsning, stepper-klik, keypad-tast, bottom sheet valg) SKAL afgive en præcis haptisk puls (`TouchRole.TICK`). Brugeren skal kunne mærke, at appen registrerede handlingen uden at behøve at stirre på skærmen.

### 3. Zero Layout-Jank Invarianter
- Containere og rækker med dynamisk indhold skal have eksplicitte minimumshøjder (`defaultMinSize(minHeight = 44.dp)` el. lign.) og `DataFontFamily` med `tnum`, så kort, tabeller og grafer aldrig hopper eller vibrerer under opdatering.

### 4. Anti-Nesting (Ingen Cards-Inside-Cards)
- Maksimalt ét ydre kort-lag (`IndustrialSectionCard` / `AnalyticsCard`). Indvendig opdeling udføres med kontrolleret sektionsluft (8–16dp) og 1dp `DividerHairline` — aldrig med indlejrede under-kort.

### 5. Mekanisk Motion & Zero Latency
- Ingen svømmende, langsomme overgange. Animationer skal være lynhurtige alpha-fades eller mekaniske fjedre (`spring(stiffness = StiffnessMediumLow)`), der aldrig forsinker brugeren under træning.

## Do's and Don'ts
- **DO:** Brug altid `DataFontFamily` med `tnum` til tal og måleenheder.
- **DO:** Dæmp måleenheder (`kg`, `reps`, `min`) for at fremhæve selve tallet optisk.
- **DO:** Genbrug standardkomponenter (`IndustrialSectionCard`, `KpiTile`, `IronLogSheetHeader`).
- **DO:** Brug `haptic.perform(TouchRole.TICK)` ved alle interaktive bekræftelser.
- **DO:** Brug `DividerHairline` med 1dp tykkelse mellem rækker.
- **DO:** Brug non-breaking space `\u00A0` mellem tal og enheder (`100\u00A0kg`).
- **DON'T:** Byg aldrig kort inde i kort (Cards-inside-Cards syndrom).
- **DON'T:** Brug aldrig rå hex-farveliteraler (`Color(0xFF...)`) udenfor `ui/theme/Theme.kt` (håndhæves af `designRules`).
- **DON'T:** Brug aldrig flydende font-størrelser eller afvigende skrifttyper udenfor `K13`-standarden.
- **DON'T:** Smid aldrig brugerens igangværende indtastning væk ved Android Back-bevægelse.
