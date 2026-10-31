# UVILDIGT UX/UI-, TILGÆNGELIGHEDS- OG LOGIK-REVIEW AF IRONLOG REDESIGN (ANDROID)

- **Startcommit:** `3af80136` (gren `redesign`, `applicationId = com.example.ironlog.redesign`)
- **Dato:** 2026-10-30
- **Primært visuelt tema:** Mørkt tema (`-dark.png`), suppleret med fuld kontrast- og token-revision af lyst tema (`-light.png`, `Theme.kt`, `DESIGN.md`) samt de goldens, der kun findes uden `-dark`-suffiks.
- **Kildeafgrænsning (100 % uvildigt grundlag):** Samtlige 319 Roborazzi-goldens i `app/src/test/screenshots/*.png` (heraf dybdelæsning af alle 92 udpegede tilstande samt alle øvrige skærmtilstande i Område A–E), screenshot-testenes fixtures i `app/src/test/`, produktionskildekoden i `app/src/main/java/com/example/mymenuapp/`, `docs/arkitektur/PROJEKTKORT.md`, `DESIGN.md` og `PRODUCT.md`. Alle kontrast- og pixelpåstande er målt med `python .agents/skills/ui-measure/uimeasure.py` (`440 dpi` = `2.75 px/dp`). Ingen tidligere reviews, handoffs eller beslutningslogge er læst.

---

## 1. Executive Summary

### Helhedsdom
IronLog Redesign fremstår som et seriøst, hurtigt og domænebevidst styrketræningsværktøj med en veldefineret industriel æstetik i mørkt tema (`#121418` → `#30363F`), konsekvent brug af tabulære tal (`tnum`), gennemtænkt 1-tryks sæt-logning (`56×56dp`), automatisk kort-stafet mellem øvelser og garanteret SQLite-persistens via `NonCancellable`-kanaler.

Når man gransker samspillet mellem **visuelt UI i goldens**, **skalerbarhed (`1.3x` / `2.0x`)**, **vertikalt og horisontalt pladsbudget** og **den bagvedliggende styrketrænings- og domænelogik**, afsløres der imidlertid en række dybe sprækker mellem appens intention og dens faktiske opførsel:
1. **Periodiserings- og progressionsmotoren modarbejder sig selv i nøglesituationer:** Deload-ugen foreskriver `baseRpe = 6.5` samtidig med at volumenmålet skaleres til `×0.50`, men hele appens volumen-gate (`HardSetConstants.RPE_THRESHOLD = 7.0f`) afviser ethvert sæt under RPE 7 — så en løfter, der følger Deload-planen, får talt **0 sæt** i Today, Volume Cockpit, Progress og AI-rapporten (`LOGIC-003`). Samtidig omdanner `BlockWeekSync` ved skift til Intensification Uge 3, Peak og Deload tidligere back-off-sæt til fuldvægts 100 %-topsæt (`LOGIC-004`).
2. **Stille datatab og manglende baggrunds-service i centrale brugerflows:** Øvelsesspecifik hviletimer (`startExerciseRestTimer`) starter aldrig `WorkoutTimerService` (`LOGIC-001`), dag-swipe i kalender-pageren rydder åbent numpad-input på linjen *før* auto-commit (`LOGIC-002`), og gem af Post-Workout Survey uden udfyldt kropsvægt overskriver dagens eksisterende kropsvægt med `NULL` (`LOGIC-007`).
3. **Horisontale og vertikale pladskollisioner — selv ved standard skrift (`1.0x`) og `1.3x`:** I AI Coach Studio klippes `"Custom"`-chippen til **`"Custoi"`** ved `1.0x` og **`"Cus"`** (mens `"12W"` bliver **`"12V"`**) ved `1.3x` (`UI-001`). På sæt-rækken klipper back-off-etiketten `%`-tegnet ved `1.0x` (`"set 2 · 85"`) og knækker ordet midt i stavelsen (`"Back-o"` / `"ff"`) ved `1.3x` og `2.0x` (`UI-002`). I `MuscleTargetEditorSheet` klippes samtlige rotationsmål (`"20 sets/week · ta..."`) ved `1.3x` og `1.5x` (`UI-004`).
4. **Flade- og kantkontraster i mørkt tema kollapser omkring `primaryContainer` og `outlineVariant`:** Sekundære knapper (`primaryContainer = #0E2A4A`) placeret på `RestTimerBar` eller dialoger (`surfaceContainerHigh = #262B33`) har en fladekontrast på **`1.02:1`** (`DS-001`, `DS-002`), og `IronLogTertiaryButton` bruger M3 `outlineVariant` (`#3A404A`) med kun **`1.57:1`–`1.67:1`** kontrast i stedet for `ControlBorderStroke` (`#808A99`, `4.68:1`) (`DS-003`).

### De 5 største styrker
1. **1-tryks sæt-logning med automatisk kort-stafet og optimistisk persistens** (`WorkoutSetRowComponents.kt:340-361`, `WorkoutCalendarScreen.kt:798-825`, `WorkoutSessionObservers.kt:109-162`): `56×56dp` hit-target, øjeblikkelig UI-opdatering, automatisk sammenklapning af færdig øvelse + åbning af næste, og `NonCancellable` DB-kanaler.
2. **Dobbeltkodet `SetStatusShape` og tabulær typografi (`tnum`)** (`SetStatusShape.kt:55-208`, `Theme.kt:173-259`): Tydelig geometrisk + farvemæssig adskillelse mellem `Planned` (cirkel), `Active` (afrundet kvadrat) og `Done` (8-takket scallop med flueben), kombineret med konsekvent `tnum` på alle tal.
3. **`CustomNumpad` med kontekst-echo, `±`-step-knapper og `2×`-sikkerhedsvagt** (`CustomNumpad.kt:148-262`, `WorkoutSessionInput.kt:41-55`): Viser altid øvelse + sætnummer over tasterne og fanger farlige tastefejl (`"Over 2× your best — check"`).
4. **Roligt, beslutningsorienteret `Progress`-overblik med `ExerciseDetailSheet`** (`ProgressScreen.kt:239-303`, `ExerciseDetailSheet.kt:42-147`): Per-øvelse normaliserede sparklines, neutral visning af tilbagegang (`DESIGN.md:205`) og hurtigt 3-korts dyk (`Last session`, `e1RM`, `Next target`).
5. **Sikker lokal data-suverænitet med `pre-restore-*.json` sikkerhedskopier** (`BackupRepository.kt:151-162`, `BackupScreen.kt:318-357`): Automatisk lokal sikkerhedskopi før enhver fil-gendannelse forhindrer uigenkaldeligt datatab.

### De 5 mest kritiske svagheder
1. **Knækket horisontal tekstplads på kernekomponenter ved `1.0x` og `1.3x` (`UI-001`, `UI-002`, `UI-003`, `UI-004`, `UI-005`):** `"Custom"` → `"Custoi"` i AI Coach Studio (`1.0x`), `"set 2 · 85 %"` → `"set 2 · 85"` på back-off-rækker (`1.0x`), `"150"` kun `1px` fra den blå fokusramme i aktiv vægtcelle, og dag-faner i Program Builder klemt ned til `10.5dp` fordi `+ Add day` ligger låst uden for scroll-rækken.
2. **Alvorlige domænebrister i periodisering, deload og back-off (`LOGIC-003`, `LOGIC-004`, `LOGIC-005`, `LOGIC-006`, `LOGIC-008`):** Deload @ RPE 6,5 giver `0` talte sæt i hele appen; `BlockWeekSync` forvandler back-off-sæt til 100 % topsæt i Peak/Intensification Uge 3; auto-genererede back-off-sæt ignoreres af `incompleteSets` og `firstUnfinishedClientId`; og `DoubleProgression` gemmer aldrig `targetReps` på `exercise_slots`.
3. **Stille tab af brugerdata og baggrunds-timer (`LOGIC-001`, `LOGIC-002`, `LOGIC-007`, `LOGIC-011`):** Øvelsesspecifik hviletimer starter aldrig `WorkoutTimerService`; dag-swipe sletter åbent numpad-input før commit; tom kropsvægt i Post-Workout Survey overskriver dagens eksisterende kropsvægt med `NULL`; og omdøbning af øvelsesnavn omskriver al historik uden advarsel.
4. **Vertikal pladskrise på `640dp`-skærme og ved `2.0x` skrift (`UX-001`, `UX-002`, `UI-006`, `UI-007`):** `CustomNumpad` + `RestTimerBar` + `TopBar` efterlader kun `125dp` (`1.3x`) / `53dp` (`2.0x`) på en `640dp`-skærm; `PromptExportBar` + `TopBar` på AI Coach Studio æder `403.7dp` (`63 %` af en `640dp`-skærm); og `PostSessionFlashScreen` klipper kort midt over uden scroll-fade.
5. **Kollapsede flade- og kantkontraster i designsystemets knap- og komponentlag (`DS-001`, `DS-002`, `DS-003`, `A11Y-001`):** `primaryContainer` (`#0E2A4A`) på `surfaceContainerHigh` (`#262B33`) måler **`1.02:1`** (usynlig knapflade på `RestTimerBar` og på `"Cancel"` i dialoger), `RestTimerProgress`-sporet måler **`1.02:1`**, og `VolumeBar`-ticks (`onSurface` over `fillColor`) måler **`1.38:1`–`1.57:1`**.

### De vigtigste strategiske anbefalinger
1. **Harmoniser domænemotoren (`BlockType`, `BlockWeekSync`, `HardSetConstants`, `ProgressionEngine`):** Sørg for at Deloads foreskrevne sæt tæller mod Deloads skalerede mål (og reducerer vægten), stop `BlockWeekSync` fra at konvertere back-off-sæt til topsæt, lad `incompleteSets`/`firstUnfinishedClientId` respektere auto-genererede back-offs, og gem `targetReps` tilbage på `exercise_slots` ved `DoubleProgression`.
2. **Luk alle utilsigtet destruktive tilstandsskift:** Rut øvelsesspecifik hviletimer gennem `WorkoutTimerService`, fjern `clearActiveInput()` før `setCurrentPageDate()`, brug `COALESCE(:bodyweightKg, bodyweightKg)` i `markWorkoutCompleteWithSurvey`, og udvid historik-advarslen i `EditExerciseViewModel` til også at fange navneændringer (`nameChanged`).
3. **Giv tekst og kernekontroller luft i bredden og højden:** Flyt `+ Add day` ind i `DayTabsRow`s horisontale scroll, flyt `"Custom"` ud af 5-chip-rækken i AI Export, gør `MuscleTargetRow` 2-linjet, flyt `presetLabel` (`"Block sync"`) ind i venstre kolonne på `ExerciseGridCard`, og skjul `RestTimerBar` i bunden mens `CustomNumpad` er åben.
4. **Stram knap- og kant-tokens i `ui/components/`:** Sæt `border = ControlBorderStroke` (`#808A99`, `4.68:1`) som default på `IronLogTertiaryButton`, rut `"Cancel"`/dismissals gennem `IronLogTertiaryButton` (som krævet af `IronLogButtons.kt:135`), og hæv kontrasten på `RestTimerBar`-knapper/progress-track samt `VolumeBar`-ticks.

---

## 2. Bevar / Fjern / Forenkl (Strategisk oprydning)

### 2.1 Bevar (Appens stærkeste kort — må ikke røres)
- **Tonal mørk overfladerampe (`Theme.kt:125-163`) og tabulær typografi (`Theme.kt:165-260`):** Skiferrampen (`#0D0F12` → `#121418` → `#171A1F` → `#1C2026` → `#262B33` → `#30363F`) med `GRAD -25` i mørkt tema og `tnum` på samtlige tekststilarter giver høj læsbarhed (`13.33:1`–`15.03:1` på `onSurface`, `5.20:1`–`7.88:1` på `onSurfaceVariant`).
- **Optimistisk sæt-logning, `SetStatusShape` og automatisk kort-stafet (`WorkoutSetRowComponents.kt:340-361`, `SetStatusShape.kt:55-208`, `WorkoutCalendarScreen.kt:798-825`):** Kombinationen af 56dp tjek-knap, øjeblikkelig UI-mutation, `NonCancellable` DB-kø og automatisk skift til næste øvelseskort ved sidste sæt er appens bedste UX-greb.
- **`CustomNumpad` med kontekst-echo, `±`-step og `2×`-advarsel (`CustomNumpad.kt:148-262`, `WorkoutSessionInput.kt:41-55`):** Sikrer at løfteren aldrig taster i blinde.
- **`VolumeRotationCard` i Program Builder + `CycleStrip` og `SupplierSetEditorSheet` i Volume Cockpit (`ProgramBuilderVolumeCard.kt:44-127`, `CycleStrip.kt:67-166`, `VolumeCockpitPanels.kt:238-311`):** Holder Program Builder ren (1-linjes opsummering) og gør 10-ugers volumen-simulering og direkte sæt-justering hurtig i Volume Cockpit.
- **VariantGroup-bundtning af maskinbrands i Øvelsesbiblioteket (`ExerciseLibraryViewmodel.kt:355-397`, `BrandPickerBottomSheet.kt:64-275`):** Forhindrer at 5 *Lat Pulldown*-maskiner støjer som 5 separate rækker i kataloget.
- **4-korts `ProgressScreen` + `ExerciseDetailSheet` + `pre-restore-*.json` sikkerhedskopier (`ProgressScreen.kt:239-303`, `ExerciseDetailSheet.kt:42-147`, `BackupRepository.kt:151-162`):** Høj signalværdi uden dekorativ støj og stærk beskyttelse mod datatab.

### 2.2 Fjern eller sammenlæg (Overflødige, dublerede eller støjende elementer)
1. **Fjern bekræftelsesdialogerne `Delete exercise?` og `Swap exercise?` under aktiv træning (`ExerciseGridCard.kt:195-215, 434, 469` — `UX-004`):** Begge handlinger har *allerede* 100 % tabsfri Undo-snackbar (`WorkoutSessionExercises.kt:398-483`). Dialogerne bryder `DESIGN.md:283` (*"Fortryd frem for bekræft: ingen dialog under træning"*).
2. **Fjern den separate læse/rediger-tilstand (`var editing`) og `"Change block or week…"`-knappen i `ProgramPeriodizationSheet` (`ProgramBuilderSheets.kt:530-898` — `UX-007`):** Arket tegner i dag 4 blok-chips i `PeriodizationBand` (`:704-752`), som ligner klikbare chips, men er døde indtil man trykker `"Change block or week…"`, der åbner et 2×2-grid med de selvsamme 4 blokke. Gør `PeriodizationBand` direkte klikbart og skær ~120 linjer duplikeret UI væk.
3. **Fjern den modale `"Remove sets"` / `"Done removing"`-tilstand (`isDeleteMode` i `ExerciseGridCard.kt:111, 442-450`):** Kræver 3–4 klik for at slette ét sæt. Erstat med `"Remove last set"` direkte i `⋮`-menuen (med Undo-snackbar).
4. **Fjern den låste `Sets`-celle i `ExerciseSlotEditSheet`, når `hasBackoff == true` (`ProgramBuilderExerciseCard.kt:434-455` — `LOGIC-009`):** Den låste celle viser `"1 × 8 + 2 back-off"`, som duplikerer `What the log will show`-kortet lige nedenunder og viser modstridende rep-tal (`8` vs. `6`).
5. **Fjern det redundante muskel-filter-bottomsheet (`showMuscleFilterSheet` i `ExerciseLibraryScreen.kt:476-494`) og død selektionskode (`ExerciseLibraryViewmodel.kt:183-189`, `ExerciseLibraryList.kt:104-106` — `UX-011`):** Duplikerer de horisontale muskel-chips og kan aldrig nås via `onLongClick`.
6. **Fjern døde PR- og 1RM-pipelines i `AnalyticsRepository`/`AnalyticsViewModel` (`AnalyticsRepository.kt:439-461`, `AnalyticsDao.kt:353-373`, `WorkoutDao.kt:709-729`, `AnalyticsViewModel.kt:178, 195-238` — `LOGIC-013`):** `getActualPR`, `getActualPRWithFallback` og `getBlockPRForExercise` har 0 kald i produktionskoden, og `_selectedExercise` i `AnalyticsViewModel` læses af 0 UI-komponenter, men blokerer kropsvægt-visningen!
7. **Fjern den forældede `SideEffect` i `Theme.kt:498-503` og ubrugte `IronLogAutoSizeFloor*`-konstanter:** `window.statusBarColor` er deprecated og modarbejder `enableEdgeToEdge` i `MainActivity.kt:35`, og `(view.context as Activity)` risikerer `ClassCastException` i dialoger.
8. **Sammenlæg de to Brand Pickers (`BrandPickerBottomSheet.kt` og `BrandSelector` i `EditExerciseScreen.kt:472-517` — `LOGIC-012`):** `EditExerciseScreen` har en hardcoded, ikke-scrollbar liste med 9 brands (hvor `"Cybex"` mangler!). Brug én fælles, scrollbar brand-vælger baseret på `EquipmentBrand.entries`.

---

## 3. Evaluering af Designsystemet (`Theme.kt` & `ui/components/`)

### 3.1 Farvepalette & Kontrast (Mørkt vs. Lyst tema)
Designsystemet i `Theme.kt` bygger på en velvalgt mørk skiferpalette (`surface = #121418`, `surfaceContainer = #1C2026`, `surfaceContainerHigh = #262B33`, `surfaceContainerHighest = #30363F`) og en kølig lys palette (`surface = #F9FAFB`, `surfaceContainerLowest = #FFFFFF`, `surfaceContainer = #E6E9EE`).

**Målt kontrasttabel (`uimeasure.py contrast` på eksakte hex-værdier i `Theme.kt`):**

| Rolle / Kombination | Mørkt tema (`Theme.kt:125-163`) | Målt (Mørk) | Lyst tema (`Theme.kt:85-123`) | Målt (Lys) | Status mod WCAG / `DESIGN.md` |
|---|---|---:|---|---:|---|
| `onSurface` på `surface` / `surfaceContainer` | `#E6E8EC` på `#121418` / `#1C2026` | **15.03:1** / **13.33:1** | `#14171C` på `#F9FAFB` / `#E6E9EE` | **17.07:1** / **14.37:1** | Bestået (AAA, ≥ 7:1 for kerneværdier) |
| `onSurfaceVariant` på `surface` / `Container` / `High` / `Highest` | `#A3AAB5` på `#121418`..`#30363F` | **7.88:1** → **5.20:1** | `#555D6B` på `#F9FAFB`..`#D5DBE3` | **6.40:1** → **4.61:1** | Bestået (≥ 4.5:1 på alle 4 trin) |
| `primary` på `surface` / `surfaceContainer` / `High` | `#4C9AFF` på `#121418` / `#1C2026` / `#262B33` | **6.47:1** / **5.74:1** / **5.00:1** | `#1560D0` på `#F9FAFB` / `#E6E9EE` / `#DEE3EA` | **5.56:1** / **4.68:1** / **4.32:1** | **Lys `primary` på `High` dumper 4.5:1 (4.32:1)** |
| `onPrimary` på `primary` (Primær CTA) | `#04203F` på `#4C9AFF` | **5.74:1** | `#FFFFFF` på `#1560D0` | **5.81:1** | Bestået (≥ 4.5:1) |
| `TextBlue` (`onPrimaryContainer`) på `primaryContainer` | `#BFDCFF` på `#0E2A4A` | **10.28:1** | `#0B3A80` på `#DCE9FF` | **8.89:1** | Bestået (AAA) |
| **`primaryContainer` som knapflade på `surfaceContainerHigh`** | `#0E2A4A` på `#262B33` | **1.02:1** | `#DCE9FF` på `#DEE3EA` | **1.04:1** | **FEJL (`DS-001`, `DS-002`): Knapflade & progress-track er usynlig!** |
| **`primaryContainer` som knapflade på `SheetContainer`** | `#0E2A4A` på `#1C2026` | **1.13:1** | `#DCE9FF` på `#FFFFFF` | **1.25:1** | **FEJL (`DS-002`): Sekundær knap i ark mangler fladeadskillelse** |
| **`outlineVariant` vs. `outline` på `surfaceContainer`** | `#3A404A` (**1.57:1**) vs. `#808A99` (**4.68:1**) | **1.57:1** / **4.68:1** | `#C3C8D0` (**1.44:1**) vs. `#6F7787` (**3.66:1**) | **1.44:1** / **3.66:1** | **FEJL (`DS-003`): `IronLogTertiaryButton` bruger `outlineVariant` (1.57:1)!** |
| `signalPalette(SUCCESS)` (`onTint` på 12 % `tint` over `Container`) | `#6EE7B7` på `#1E3533` | **8.79:1** | `#0B5A3D` på `#C9E5DF` | **6.12:1** | Bestået (AA/AAA) |
| `signalPalette(WARNING)` (`onTint` på 12 % `tint` over `Container`) | `#FFE08A` på `#363322` | **9.87:1** | `#2B1D00` på `#DAD8D2` | **11.12:1** | Bestået |
| **`VolumeBar` `bandTint` (35 % `fill` over `Highest`)** | `#316D5E` / `#75633E` / `#786265` vs. `#30363F` | **2.02:1–2.16:1** | `#8EB9B1` / `#BBAE94` / `#CC979D` vs. `#D5DBE3` | **1.55:1–1.78:1** | **FEJL (`A11Y-001`): Målbånd under 3:1 i begge temaer** |
| **`VolumeBar` `tickColor` (`onSurface`) over `fillColor`** | `#E6E8EC` på `#34D399` / `#F5B83D` / `#FFB4AB` | **1.38:1–1.57:1** | `#14171C` på `#0B7A53` / `#8A5A00` / `#BA1A1A` | **3.22:1–4.02:1** | **FEJL (`A11Y-001`): Ticks forsvinder i mørkt tema (1.38:1)!** |
| `IndustrialStepper` tryktilstand (`onSurface` på `pressedStateTone`) | `#E6E8EC` på (`#A3AAB5@0.50` over `#363C45` → `#6D737D`) | **3.78:1** | `#14171C` på (`#555D6B@0.50` over `#F9FAFB` → `#A7ABB3`) | **7.51:1** | **Svag i mørkt tema (`DS-005`): Voldsomt lys-flash (2.31:1 hop)** |

### 3.2 Typografisk skala & Læsbarhed (`Theme.kt:165-292`)
- **Styrke:** Én variabel font (`Roboto Flex`) med kun tre ægte vægte (`500`, `650`, `800`), dedikeret `wdth` pr. rolle (`130` timer, `120` headline, `118` aktiv celle, `115` headlineLarge, `100` brødtekst) og `GRAD -25` i mørkt tema mod halo-effekt.
- **Systemisk sårbarhed ved `TextAutoSize` (`DS-004`, `UI-001`):** `Theme.kt:275-278` definerer `IronLogAutoSizeFloorMeta = 11.sp` i `.sp`, mens `Theme.kt:287-292` har hjælperen `ironLogScaleIndependentFloor(floorDp, max)` med den eksplicitte kommentar: *"et sp-gulv vokser og stopper aldrig krympningen"*. Fordi `PeriodChips` (`ChipColors.kt:228`) stadig bruger `IronLogAutoSizeFloorMeta` (`11.sp`), vokser gulvet med `fontScale` (`14.3dp` ved `1.3x`, `22.0dp` ved `2.0x`), hvilket forårsager tekstklipning i AI Coach Studio (`"Custom"` → `"Custoi"` / `"Cus"`, `"12W"` → `"12V"` / `"12\""`).

### 3.3 Komponentbibliotek & Uoverensstemmelser mellem `DESIGN.md` og Koden
1. **`IronLogSecondaryButton` vs. `IronLogTertiaryButton` (`IronLogButtons.kt:59-64, 135-158, 209-219`, `IronLogConfirmDialog.kt:77` — `DS-001`, `DS-002`, `DS-003`):**
   - `IronLogButtons.kt:135` fastslår: *"Third tier for Cancel/Close; never route dismissals through the secondary tier."* Alligevel bruger både `IronLogConfirmDialog` (`dismissLabel = "Cancel"`) og `IronLogSheetFooter` (`secondaryText = "Cancel"`) `IronLogSecondaryButton` (`primaryContainer` `#0E2A4A` med `#BFDCFF` tekst). Når den placeres på en dialog (`#262B33`) eller `RestTimerBar` (`#262B33`), har `#0E2A4A` kun **`1.02:1`** kontrast mod baggrunden.
   - Samtidig glemmer `IronLogTertiaryButton` (`IronLogButtons.kt:153`) at bruge `ControlBorderStroke` (`1.dp outline` `#808A99` = `4.68:1`) og falder tilbage til M3 `ButtonDefaults.outlinedButtonBorder()`, som bruger `outlineVariant` (`#3A404A` = **`1.57:1`**).
2. **Modsigelser i `DESIGN.md` (`DS-010`):**
   - YAML-frontmatter i `DESIGN.md:178-188` angiver `button-primary: textColor: "#FFFFFF", rounded: "{rounded.md}" (12dp), height: "48dp"`, mens koden og brødteksten bruger `dark-on-primary: "#04203F"`, `PillShape (999dp)` og `PrimaryActionHeight = 56.dp`.
   - `DESIGN.md:279` forbyder `Haze` på andet end bundbjælken (*"Ingen ny Haze"*), mens `DESIGN.md:310` påbyder `Haze` på sticky top-/timer-bars.
   - `DESIGN.md:286` kræver `3dp primary`-accent og `primary` sætnummer på næste uafsluttede sæt uden åbent input, mens `WorkoutSetRowComponents.kt:80, 114` tegner en `6dp` prik, bruger neutral `onSurface` på sætnummeret og skjuler prikken helt, når `activeFocusTarget == null` (`DS-006`).
   - `DESIGN.md:277` kræver `null` kant på kort i mørkt tema (`CardDefaultBorder`), men `Skeleton.kt:51` og `IndustrialStepper.kt:82` tegner `1.dp CardHairline` i mørkt tema (`DS-009`).

---

## 4. Dybdegående Gennemgang pr. Område (UI + UX + Kildekode-logik)

### A. Global skal, Navigation & Vertikalt pladsbudget (`IronLogScaffold`, bars, sheets)

#### Eksakt vertikalt pladsbudget (`640dp` vs. `873dp` ved `1.0x`, `1.3x` og `2.0x`)
Målt i kildekoden (`IronLogScaffold.kt`, `ScaffoldBars.kt`, `CompactIndustrialTopBar.kt`, `DateStrip.kt`, `CustomNumpad.kt`, `AiExportScreen.kt`) og i goldens (`2.75 px/dp`):

| Skærm & Tilstand | Skala | Top-krom (`dp`) | Bund-krom (`dp`) | Samlet krom (`dp`) | Fri højde på `873dp` (`%`) | Fri højde på `640dp` (`%`) | Kritisk observation |
|---|---|---:|---:|---:|---:|---:|---|
| **Today — Idle (kort lukket, `DateStrip` + `RotationVolumeBar` + `BottomNav`)** | `1.0x` | `56 + 92 + 40 = 188dp` | `80dp` | `268dp` | `605dp` (69.3 %) | `372dp` (58.1 %) | God plads til 5–7 lukkede øvelseskort (`64dp`). |
| | `1.3x` | `60 + 97 + 44 = 201dp` | `80dp` | `281dp` | `592dp` (67.8 %) | `359dp` (56.1 %) | Acceptabelt. |
| | `2.0x` | `88 + 108 + 52 = 248dp` | `80dp` | `328dp` | `545dp` (62.4 %) | `312dp` (48.8 %) | Top-krom alene tager `248dp`. |
| **Today — Aktiv sæt-logning (kort åbent, `DateStrip` & `BottomNav` skjult, `RestTimer` + `FinishBar` synlig)** | `1.0x` | `56dp` | `56 + 68 = 124dp` | `180dp` | `693dp` (79.4 %) | `460dp` (71.9 %) | Meget effektivt at `DateStrip` og `BottomNav` viger automatisk (`IronLogScaffold.kt:415`). |
| | `1.3x` | `60dp` | `56 + 68 = 124dp` | `184dp` | `689dp` (78.9 %) | `456dp` (71.3 %) | God plads til sæt-tabellen. |
| | `2.0x` | `88dp` | `75 + 72 = 147dp` | `235dp` | `638dp` (73.1 %) | `405dp` (63.3 %) | Øvelseskortets header vokser til `~160dp` pga. `presetLabel` (`UI-006`). |
| **Today — `CustomNumpad` åben + `RestTimerBar` kører (+ evt. vægt-advarsel)** | `1.0x` | `56dp` | `344 + 56 = 400dp` | `456dp` | `417dp` (47.8 %) | `184dp` (28.8 %) | Kun ~3 sæt-rækker synlige på `640dp` (`numpad-fit-640-dark.png`). |
| | `1.3x` | `60dp` | `344 + 56 (+55) = 455dp` | `515dp` | `358dp` (41.0 %) | **`125dp` (19.5 %)** | Med vægt-advarsel (`numpad-fit-640-warning-dark.png`) klemmes indholdet hårdt (`UX-001`). |
| | `2.0x` | `88dp` | `344 + 75 (+80) = 499dp` | `587dp` | `286dp` (32.8 %) | **`53dp` (8.3 %)** | **Kritisk (`UX-001`):** Knap 1 sæt-række synlig på `640dp`, fordi `RestTimerBar` ikke skjules under numpad! |
| **AI Coach Studio (`TopBar` + `StudioTabs` + sticky `PromptExportBar` + evt. `RestTimer`)** | `1.0x` | `116dp` | `196dp` (`+56dp`) | `312dp` (`368dp`) | `561dp` (64.3 %) | `328dp` (51.3 %) | 3-rækkers sticky footer tager `196dp` permanent (`UX-002`). |
| | `2.0x` | `156.4dp` | `247.3dp` (`+75dp`) | `403.7dp` (`478.7dp`) | `469.3dp` (53.8 %) | **`236.3dp` (36.9 %)** | **Kritisk (`UX-002`):** I `shell-ai-export-2x-dark.png` tager fast krom `46.2 %` på `873dp` (`74.8 %` på `640dp` med timer!). |

#### Centrale fund i Område A (fulde detaljer i §6):
- **Global hviletimer & Service-synkronisering (`LOGIC-001`):** Tryk på `+30` i `RestTimerBar` (`IronLogScaffold.kt:117`) opdaterer kun `secondsRemaining`, ikke `selectedDuration` eller `WorkoutTimerService.restTotalSeconds` (så progressbaren fryser på `0 %`), og skift af preset uden for `Log`-fanen opdaterer ikke foreground-servicen.
- **Manglende `statusBarsPadding()` på top-barer (`UI-008`):** `MainActivity.kt:35` aktiverer `enableEdgeToEdge()`, og `IronLogScaffold.kt:319` sætter `contentWindowInsets = WindowInsets(0, 0, 0, 0)`, men hverken `CompactIndustrialTopBar.kt:38` eller `IronLogScreenHeader.kt:37` tilføjer `statusBarsPadding()`.
- **Gennemsigtig `BottomNavBar` uden `hazeEffect` i shell-goldens (`UI-007`, `TEST-001`):** I `shell-progress-2x-dark.png` tegnes `Hard sets`-kortet direkte oven i `BottomNavBar`-ikonerne, fordi `BottomNavBar` hårdkoder `containerColor = Color.Transparent`.

---

### B. Today — Kalender, Aktiv træning, Sæt-editor, Timer & Post-Session

#### Brugerflows, kliktælling og afbrudt træning
- **Logning af planlagt sæt (1 tryk):** `CompleteSetButton` (`56×56dp`) fungerer forbilledligt.
- **Indtastning via `CustomNumpad` (5–8 tryk):** `Next` rykker `KG → REPS → RPE`, men `Done` (`WorkoutSessionInput.kt:189`) committer kun tallet og lukker numpad'en uden at markere sættet færdigt — brugeren skal derefter trykke på `✓` på rækken. I den aktive vægtcelle (`SwipeAdjustCell`, `WorkoutSetRowComponents.kt:540`) er der `0.dp` horisontal padding og ingen `TextAutoSize`, så tallet `"150"` ligger **`1px` (`0.36dp`)** fra den 2dp blå fokusramme i `numpad-fit-640-dark.png`, og 5-tegns vægte (`"102.5"`) klipper (`UI-003`).
- **Afbrudt træning:** DB-skrivninger overlever via `NonCancellable`-kanaler, og global timer overlever via DataStore-deadline. Men:
  1. Øvelsesspecifik hviletimer (`startExerciseRestTimer` i `WorkoutSessionViewModel.kt:268-271`) starter **aldrig** `WorkoutTimerService` — låser brugeren skærmen efter et sæt med egen hviletid, kommer der ingen alarm (`LOGIC-001`).
  2. Dag-swipe i `WorkoutCalendarScreen.kt:269-270` kalder `viewModel.clearActiveInput()` på linjen *før* `viewModel.setCurrentPageDate(current)`, hvilket sletter åbent numpad-input i stedet for at auto-committe det (`LOGIC-002`).
  3. `expandedStates` (`WorkoutCalendarScreen.kt:242`) og `isDeleteMode` (`ExerciseGridCard.kt:111`) bruger `remember` i stedet for `rememberSaveable` og tabes ved skærmrotation (`LOGIC-016`).
- **Afslutning af pas & Post-Session (`WorkoutCalendarScreen.kt:484`, `PostSessionFlashScreen.kt`):**
  - `firstUnfinishedClientId` og `incompleteSets` filtrerer `!it.isAutoGenerated` fra, mens `allSetsLogged` inkluderer dem. Så snart Sæt 1 (topsættet) på en `BLOCK_DEFAULT`-øvelse logges, hopper aktiv-fokus væk fra de resterende back-off-sæt, og klik på `"Finish"` i topbaren lukker passet uden advarsel (`LOGIC-006`).
  - `PostSessionFlashScreen` mangler `.scrollAwareFadeEdgesVertical(scrollState)` og klipper `Periodization`- og `Records`-kortene brat over ved bundbaren (`y = 2014`) i `post-session-report-dark.png` og `post-session-next-direction-dark.png` (`UX-003`).
  - Gem af `PostWorkoutSurveySheet` med tomt kropsvægtsfelt overskriver dagens eksisterende `bodyweightKg` på `PlannedWorkout` med `NULL` (`LOGIC-007`).
  - Hvis løfteren har sprunget ét pas over i ugen (`effectiveDone < weekSessionsTotal`), viser `PostSessionFlashScreen` kun en død tekstboks `"Session 1 of 5 this week"` uden mulighed for at avancere blokken/ugen (`UX-005`).

#### Øvrige fund i Område B (detaljer i §6):
- Back-off-etiket klipper `%` ved `1.0x` og knækker `"Back-o" / "ff"` ved `1.3x`/`2.0x` (`UI-002`); `presetLabel` (`"Block sync"`) stjæler 45 % bredde ved `2.0x` og klipper `"140 kg × 5 @ 8"` til `"140 kg × 5 ..."` (`UI-006`); næste-sæt-markør mangler når `activeFocusTarget == null` (`DS-006`); `picker-only-replaced-dark.png` har `1px` (`0.36dp`) mellem tekst og knap (`UI-009`); `+ Create "<query>"` i `QuickExercisePickerSheet` glemmer at tilføje den nyoprettede øvelse til dagens pas (`LOGIC-010`); kolonneoverskrifter `KG / REPS / RPE` er venstrestillede over centrerede tal (`UI-012`); og 5 screenshot-goldens i B har defekte fixtures (`TEST-002`).

---

### C. Program — Programliste, Builder, Periodisering/Progression & Volume Cockpit

#### Brugerflows & Domænelogik i Område C
- **Programliste (`TrainingProgramListScreen.kt`):**
  - På det aktive programkort ligger `✓ Active`-pillen vertikalt centreret til højre for *hele* tekstkolonnen (`TrainingProgramListScreen.kt:458-503`), hvilket klemmer alle 4 tekstlinjer til venstre og klipper `"Upper/Lower Bench Specialization"` til `"Upper/Lower B..."` i `program-list-status-pills-large-font-dark.png` (`UI-010`).
  - 1-dags-programmer (`daysCount <= 1`) får skjult blok, uge og `"Last trained"` i `buildProgramCardStrings` (`TrainingProgramListScreen.kt:238-246`, `LOGIC-016`).
- **Program Builder (`ProgramBuilderScreen.kt`, `ProgramBuilderDayTabs.kt`, `ProgramBuilderExerciseCard.kt`):**
  - I `DayTabsRow` (`ProgramBuilderDayTabs.kt:115-197`) ligger `+ Add day` (`98.5dp`–`138.2dp`) fastlåst uden for den horisontale scroll-række, hvilket klemmer dag-fane 2 ned til `"Uppe"` ved `1.0x` (`program-builder-dark.png`) og til en **`10.5dp` tom flig** ved `1.3x` (`program-builder-day-tabs-large-font-dark.png`, `UI-005`).
  - Redigering af en øvelse kræver at man åbner `ExerciseSlotEditSheet`, hvor tap på `kg`-cellen **lukker** arket permanent uden `returnToEdit`, og tryk på `Next` i `CustomNumpad` fra `kg` på en `Block sync`-øvelse forsøger at redigere det låste `RPE`-felt — hvilket brat lukker numpad'en og smider en `"Use a custom RPE?"`-advarselsdialog i hovedet på brugeren (`UX-006`).
  - I `ExerciseSlotEditSheet` (`program-builder-slot-edit-next-reps-dark.png`) ignoreres `nextSessionReps` fuldstændigt for `DoubleProgression` (fordi koden caster til `as? ProgressionStrategy.RpeAuto`), mens den for `RpeAuto` viser modstridende reps i samme ark (`Sets`: `1 × 8 + 2 back-off`, `Reps`: `6`, `Top set`: `1 × 8`, `Back-offs`: `2 × 6`) (`LOGIC-009`).
  - `backoffPercentLine` (`ProgramBuilderExerciseCard.kt:608-613`) runder med hardcoded `0.1f` (`87.1`) i stedet for `smallestIncrementKg` (`2.5f` → `85 kg`) og udskriver den selvmodsigende tekst `"2 × 6 @7 · 85 kg"` / `"85% → 87.1, rounded down"` i 4 goldens (`LOGIC-009`).
- **Periodisering & Progression (`ProgramBuilderSheets.kt`, `CustomProgressionBottomSheet.kt`):**
  - `Double progression` findes ikke som egen valgmulighed i `ProgressionStrategySheet` — den er gemt inde under `"Custom…"`, og tap på `"Custom…"` åbner `CustomProgressionBottomSheet`, som kun kan gemme `RpeAuto` (`UX-008`). Samtidig klippes `"Week 2 of 4"` til **`"Week ..."`** i `progression-pair-360-dark.png` (`UI-011`).
  - I `CustomProgressionBottomSheet` ved `2.0x` (`program-builder-custom-progression-2x-dark.png`) bruges en horisontal `Row` med auto-scroll til `BACK-OFF INTENSITY`, som klipper `70%` og `75%` i venstre kant (`UI-011`).
- **Volume Cockpit (`VolumeCockpitScreen.kt`, `LedgerRowView.kt`, `MuscleTargetEditorSheet.kt`):**
  - I `MuscleTargetEditorSheet` (`muscle-target-20-large-font-dark.png`, `muscle-target-title-subtitle-1-3-dark.png`, `configure-volume-footer-dark.png`) presses `Switch` + titel/undertitel + `2×48dp` stepper ind på én linje, så tekstkolonnen kun får `96.7dp`: `"Shoulders"` knækker til `"Shoulder" / "s"`, og *samtlige* undertitler mister rotationsmålet (`"20 sets/week · ta..."`) (`UI-004`).
  - Ved DB-fejl (`volume-cockpit-load-error-dark.png`) viser `VolumeCockpit` fejl-kortet `"Failed to load volume targets — Check storage and retry"` **uden en `Retry`-knap**, samtidig med at `KpiDashboard` og `RestDaysCard` viser falske fallback-tal (`12 / 9 sets`, `11 of 11 muscles`) (`UX-009`).
  - I `VolumeBar` (`LedgerRowView.kt:340-388`) har `bandTint` kun `1.55:1`–`2.16:1` kontrast, og `onSurface`-ticks (`#E6E8EC`) tegnet oven på den lyse `fillColor` i mørkt tema har kun **`1.38:1`–`1.57:1`** kontrast (`A11Y-001`).

---

### D. Exercises — Bibliotek, Filtrering & Opret/Redigér (inkl. Første brug / Tom database)

#### Første brug (tom database) på tværs af appen (§4.2 pkt. 5)
- `DataSeeder.seedDatabaseIfEmpty()` (`DataSeeder.kt:18-29`) seeder ved frisk installation 97 øvelser og **7 komplette træningsprogrammer** (`ProgramSeedData.kt`), men sætter **`isActive = false` på alle 7 programmer**!
- Når en ny bruger åbner appen på startfanen **Today**, er `hasProgram == false`, og brugeren mødes af `workout-calendar-no-program-dark.png` med primærknappen **`"Create a program"`**, der sender brugeren ind i en **100 % tom Program Builder fra nul** (`Screen.ProgramOverview(-1L)`) i stedet for at lade brugeren vælge et af de 7 færdige programmer på Program-fanen! Samtidig vises `"Copy from history"` (som åbner et tomt sheet på Dag 1), mens `"Import template"` er skjult netop når `!hasProgram` (`UX-010`).

#### Bibliotek, Batch Selection & Opret/Redigér Øvelse
- **Permanente falske filter-brøker (`X / Y exercises`) i `MuscleGroupHeader` (`LOGIC-010`):** `libraryGroup(null)` placerer kun en øvelse i dens *første* primære muskel, mens `totalExerciseCountByMuscle` tæller den med i *alle* primære muskler (og tæller rå maskin-brands før `VariantGroup`-bundtning). Resultatet er, at sektioner viser `[X] / Y exercises` i blå accentfarve uden aktive filtre — og i `exercise-library-large-font-dark.png` viser testdata endda det matematisk umulige **`4 / 3 exercises`** (`TEST-003`).
- **Visuel kollision i Batch Selection (`exercise-library-batch-selection-dark.png` — `UI-008`):** `ExerciseLibraryList.kt:64-68, 172-180` pakker en `IronLogSelectableRow` (`RoundedCornerShape(16.dp)` med `1.dp SelectedOutline` og `4.dp` margin) **indeni** `GroupedCardItem` (som selv har `1.dp` kortramme og en lige `HorizontalDivider` tværs gennem mellemrummet mellem de runde bokse), og skifter samtidig font-vægt fra `650` til `500`.
- **Lydløs omskrivning af historik ved omdøbning (`EditExerciseViewModel.kt:252-257` — `LOGIC-011`):** Ændring af `brand` eller `equipment` på en øvelse med historik åbner en dialog (`Rename / Save as new`), men ændring af selve **øvelsesnavnet (`name`)** gemmes uden advarsel og omskriver al tidligere træningshistorik. Og selve `"Change brand/equipment?"`-dialogen (`EditExerciseScreen.kt:169-182`) binder `onDismiss` til `saveAsNew`, så brugeren slet ikke har en `"Cancel"`-knap!
- **2 primære muskler vs. `DESIGN.md` Grundregel 12 (`LOGIC-012`):** `DESIGN.md:294` dikterer *"1 sæt = 1 sæt"*, men `EditExerciseScreen` tillader op til 2 primære muskler, som i `AnalyticsRepository.getMuscleVolume` tæller 1 sæt fuldt ud på *begge* muskler (1 sæt = 2 sæt), mens biblioteket kun grupperer efter den første muskel (og UI'et viser dem som et uordnet `Set`).
- **Sticky `bottomBar` på `EditExerciseScreen` uden adskillelse (`DS-009`):** `EditExerciseScreen.kt:291` bruger `Surface(color = background, tonalElevation = 3.dp)` uden `.footerTopEdge()`. Da `surfaceTint = Color.Transparent`, er kontrasten **`1.00:1`**, og chipsene i `create-exercise-dark.png` skæres midt over i fri luft ved `y = 2189`.

---

### E. Progress, AI Coach, Settings & Backup

#### Progress (Analytics)
- **Høj visuel klarhed i hovedkortene (`progress-screen-dark.png`):** `Key lifts`, `New records` og `Training & bodyweight` er hurtige at aflæse.
- **Tre vigtige domæne- og datafejl i Progress:**
  1. **Logning af kropsvægt fra tom Progress-skærm opdaterer ikke skærmen (`LOGIC-013`):** På `progress-screen-empty-dark.png` tilbydes knappen `"Log bodyweight"`, men `hasProgressData` (`ProgressScreen.kt:154-158`) tjekker `relativeStrength.hasData`, som kræver styrkesæt på `_selectedExercise`. Og når `_selectedExercise == null`, læser `AnalyticsViewModel.kt:206` slet ikke `getBodyweightLogsFlow`, så kropsvægt-flisen viser `"— / Tap to log"` selv når der ligger vejninger i DB!
  2. **Valg af `"1Y"` ændrer aktuel kropsvægt til et månedsgennemsnit (`LOGIC-013`):** `WholeBodyStats` (`ProgressScreen.kt:707`) læser `relativeStrength.weighInY.lastOrNull()`, som ved `52` uger (`1Y`) er månedsaggregeret i `RelativeStrength.kt:60, 106-114`.
  3. **Forkert sætrækkefølge i `ExerciseDetailSheet` (`LOGIC-014`):** `Last session` i `progress-exercise-detail-dark.png` henter sæt via `getRawPrSetsForExercises` (`AnalyticsDao.kt:466`), der sorterer efter `ORDER BY s.reps ASC, s.weight DESC` i stedet for kronologisk `setNumber ASC`.
  4. **Submaximalt lav-rep-sæt vinder over reelle PR-sæt i `KeyLiftRow` (`LOGIC-014`):** `ActualRepPrCalculator.kt:23-24` vælger periodens viste `topSet` ved `minOf { it.reps }` (for alle sæt `>= 40 %` af max vægt), så en opvarmningstriple på `80 kg × 3` vises fremfor et topsæt på `120 kg × 5 @ RPE 9`, mens `PR`-badget ved siden af styres af e1RM!

#### AI Coach Studio (Export & Import)
- **Klipning af periode-chips (`UI-001`, P0):** I `ai-coach-studio-export-dark.png` (`1.0x`) klippes 5. chip `"Custom"` til **`"Custoi"`** (`29.8dp` tekstbredde), og i `ai-coach-studio-export-large-font-dark.png` (`1.3x`) klippes `"12W"` til **`"12V"`** og `"Custom"` til **`"Cus"`** (`23.3dp` tekstbredde).
- **Validerings- og applikationsfejl i AI Import (`LOGIC-015`):**
  1. `parseImportedText` (`AiExportViewModel.kt:549-557`) slår `"Before"`-mål op i eksport-fanens dato-filtrerede `_uiState.value.workouts` i stedet for databasens `getLastCompletedExercisesForDay`, så diff-kortet (`Before → After`) viser forkerte `"Before"`-værdier eller afviser gyldige patches.
  2. `applySelectedActions` (`AiExportViewModel.kt:699-701`) opdaterer ikke åbne `PlannedExercise`-rækker ved `AdjustSets` (modsat `AdjustTarget` og `SwapExercise`).
  3. `AiReportEngine.kt:139-141` skriver i prompten til AI-coachen, at Analytics-skærmen sammenligner perioden med den *forrige* periode — hvilket ikke længere passer med `AnalyticsViewModel.kt:73`.
  4. Ved første åbning af `AI Coach Studio` kører `dataLoader.load()` *før* `getPinnedKeyLiftIds()` (`AiExportViewModel.kt:238-248`), så ubrugte Key Lifts i perioden vises som `"Exercise 5 · no data"` i stedet for øvelsens navn.

#### Settings & Backup
- **Stale in-memory state efter Restore (`LOGIC-016`):** Efter `BackupRepository.restore()` viser `BackupViewModel.kt:112` blot `"Restore complete — restart recommended"` uden genstart-knap og uden at rydde `PageSupportCaches` eller `WorkoutSessionViewModel`. Går brugeren tilbage til `Today`, ligger den gamle session stadig i RAM og kan overskrive den gendannede database.

---

## 5. Træningsergonomi ("Træt hjerne") & Tilgængelighed (WCAG)

### 5.1 "Træt hjerne"-ergonomi på træningsgulvet (180 bpm puls, én hånd, kalk på fingrene)
- **Hvad der sidder lige i skabet:** Primære sæt-knapper (`56×56dp`), numpad-taster (`56dp` høje), `-2.5 / +2.5` hurtigknapper, automatisk kort-stafet og haptisk feedback via `TouchRole`.
- **Hvor løfteren møder unødig mental og motorisk friktion:**
  1. **Skjult vandret swipe på sæt-celler i konflikt med kalender-pageren:** `SwipeAdjustCell` (`WorkoutSetRowComponents.kt:500-531`) tillader `±2.5 kg` / `±1 rep` ved vandret swipe, men har ingen visuel affordance og ligger inde i `WorkoutCalendarScreen`s `HorizontalPager`, hvor et upræcist træk skifter træningsdag (og pga. `LOGIC-002` sletter åbent numpad-input!).
  2. **Unødige modale dialoger midt i træningen (`UX-004`, `UX-006`):** Slet og swap af øvelse i `ExerciseGridCard` tvinger løfteren gennem en modal `AlertDialog` på trods af, at appen *allerede* viser en Undo-snackbar bagefter. Og tryk på `Next` i numpad'en efter vægtindtastning i Program Builder udløser en modal `"Use a custom RPE?"`-dialog på `Block sync`-øvelser.
  3. **Magiske eller selvmodsigende tal mellem sæt og pas (`LOGIC-003`, `LOGIC-004`, `LOGIC-005`, `LOGIC-008`, `LOGIC-009`):** Når appen selv udfylder back-off RPE til `8.0` efter et tungt topsæt og bagefter dømmer sættet som `"over"` plan i Post-Session, eller viser `"Hold · Weight held"` når løfteren steg fra 9 til 10 reps i Double Progression, mister løfteren tilliden til appens coaching-logik.

### 5.2 Touch Targets (< 48dp)
Størstedelen af appens primære kontroller overholder `48×48dp` (`56dp` på sæt-rækker, steppere og primærknapper). Følgende interaktive mål måler under `48dp`:
1. **`PostWorkoutSurveySheet` lukkeknap (`X`) (`PostWorkoutSurveySheet.kt:120` — `A11Y-002`):** Custom `Box(Modifier.size(40.dp).clickable(...))` uden `minimumInteractiveComponentSize()` — målt i `post-session-survey-empty-dark.png` til `110×110px` = **`40.0×40.0dp`**.
2. **`BackupAgeLine` `"Back up"`-knap (`WorkoutSessionComponents.kt:178` — `A11Y-002`):** Rå `TextButton` uden `heightIn(min = 48.dp)` — målt i `post-session-report-dark.png` til `110px` = **`40.0dp`** højde.
3. **`ExerciseNotesSheet` faneblade (`ExerciseNotesSheet.kt:177, 182` — `A11Y-002`):** Rå M3 `TabRow` med `Modifier.height(40.dp)` (**`40.0dp`** højde) i stedet for `48.dp`.

### 5.3 Skalerbarhed (`large-font` `1.3x` / `1.5x` og `2.0x`)
`PRODUCT.md:45` garanterer *"Support for system font scaling (1.3f) without text clipping or layout breaks"*. Denne garanti brydes i dag på **6 flader** (heraf 3 allerede ved `1.0x`!):
1. **`PeriodChips` i AI Coach Studio (`UI-001`):** `"Custom"` → `"Custoi"` ved `1.0x`; `"12W"` → `"12V"` og `"Custom"` → `"Cus"` ved `1.3x` (`ai-coach-studio-export-large-font-dark.png`).
2. **Back-off-etiket i `UnifiedSetRow` (`UI-002`):** `"set 2 · 85 %"` → `"set 2 · 85"` ved `1.0x`; `"Back-off"` → `"Back-o"` / `"ff"` ved `1.3x` og `2.0x` (`workout-set-row-backoff-large-font-dark.png`).
3. **`MuscleTargetEditorSheet` (`UI-004`):** Samtlige 6 rækker klipper rotationsmålet ved `1.0x` (`"...per rotati..."`), `1.3x` (`"20 sets/week · target 24 ..."`) og `1.5x` (`"20 sets/week · ta..."` + `"Shoulder"` / `"s"`).
4. **`DayTabsRow` i Program Builder (`UI-005`):** Den valgte fane 2 (`Upper 1 — Bench`) klemmes ned til en `10.5dp` tom flig ved `1.3x` (`program-builder-day-tabs-large-font-dark.png`).
5. **`TrainingProgramListScreen` aktivt kort (`UI-010`):** Programnavnet klippes til `"Upper/Lower Bench..."` ved `1.3x` og `"Upper/Lower B..."` ved `2.0x` pga. den centrerede `✓ Active`-pille.
6. **`ExerciseGridCard` ved `2.0x` (`UI-006`):** `"140 kg × 5 @ 8"` klippes til `"140 kg × 5 ..."` og `"Barbell"` til `"B..."` i `shell-today-2x-dark.png`.

### 5.4 Skærmlæser og semantik (§4.4 — læst i kildekoden)
- **Styrker:** `IndustrialStepperButton` (`IndustrialStepper.kt:188-197`) sætter eksplicit `role = Role.Button`, `contentDescription`, `disabled()` og `onClick` i sin custom pointer-loop; `SetStatusShape` og `CompactIndustrialTopBar` bruger meningsfulde labels og `heading()`.
- **Påviste semantik-brister i koden (`A11Y-003`, `A11Y-004`, `A11Y-005`):**
  1. **`SwipeAdjustCell` i `UnifiedSetRow` (`WorkoutSetRowComponents.kt:515`):** Sætter `contentDescription = "Edit $label, currently $displayText"` (fx `"Edit weight, currently 140"`) uden sætnummer eller øvelsesnavn. På et kort med 4 sæt à 100 kg læser TalkBack `"Edit weight, currently 100"` op 4 gange uden at fortælle hvilket sæt (1–4) man står på.
  2. **`SegmentedGridCell` i `PostWorkoutSurveySheet` (`PostWorkoutSurveySheet.kt:325-333`):** Bruger `.clickable` + `contentDescription = "$value, $label"`, men sætter hverken `Role.RadioButton` eller `selected = selected`. Skærmlæseren kan ikke høre, hvilken værdi (1–5) der er valgt.
  3. **Duplikerede fokusmål i `CopyHistoryBottomSheet` (`CopyHistoryBottomSheet.kt:175, 209-213`) og `KeyLiftsCard` (`ProgressScreen.kt:419-443`):** I `CopyHistoryBottomSheet` har både rækken og chevron-ikonet klik-/expand-beskrivelse; i `KeyLiftsCard` har både venstre `SectionHeader` og højre `Edit`-knap `onClick = onEditKeyLifts` med `Role.Button`.
  4. **Manglende `semantics { heading() }` på `ProgressScreen.kt:380-388` og `BackupScreen.kt:364-371`:** Sektionsoverskrifterne mangler `heading()`-semantik (modsat `SettingsScreen` og `AiExportSections`, og i strid med `PRODUCT.md:44`).

---

## 6. Samlet Prioriteret Problemregister

### 6.1 Oversigtstabel (50 prioriterede fund på tværs af UX, UI, DS, A11Y, LOGIC og TEST)

| ID | Prio | Kategori | Goldens (`app/src/test/screenshots/`) | Fil:Linje | Problem | Konkret anbefaling | Omfang |
|---|---|---|---|---|---|---|---|
| **UI-001** | **P0** | `UI` / `A11Y` | `ai-coach-studio-export-dark.png`, `ai-coach-studio-export-large-font-dark.png`, `shell-ai-export-2x-dark.png` | `AiExportSections.kt:321`, `ChipColors.kt:228`, `Theme.kt:276` | `"Custom"`-chip i AI Export klippes til `"Custoi"` ved `1.0x` (`29.8dp` tekstbredde) og til `"Cus"` (mens `"12W"` bliver `"12V"` / `"12\""`) ved `1.3x`/`2.0x` pga. 5 chips på én række + `.sp`-gulv i `TextAutoSize`. | Brug `ironLogScaleIndependentFloor(10f, ...)` i `ChipColors.kt:228` og vis kun 4 presets (`4W`, `12W`, `6M`, `1Y`) i `PeriodChips`, mens dato-rækken under åbner `"Custom dates…"`. | Komponent + Skærm |
| **LOGIC-001** | **P0** | `LOGIC` / `UX` | `k1-resttimer-dark.png`, `log-rest-timer-presets-dark.png` | `WorkoutSessionViewModel.kt:268-271, 298-335`, `IronLogScaffold.kt:117-125`, `ScaffoldBars.kt:100-103` | (1) Øvelsesspecifik hviletimer (`startExerciseRestTimer`) starter aldrig `WorkoutTimerService` (ingen lockscreen/baggrundsalarm). (2) `+30` i `RestTimerBar` opdaterer ikke `selectedDuration` eller servicens `restTotalSeconds`, så progressbaren låser på `0 %`. | Rut `startExerciseRestTimer` gennem `startRestTimer(overrideSeconds = own)`, og gem `totalSeconds` i `TimerState` (`TimerManager.kt:19`), så både `RestTimerBar` og `WorkoutTimerService` synkroniseres ved `+30s` og preset-skift. | Domæne + Service + Skal |
| **LOGIC-002** | **P1** | `LOGIC` | `workout-calendar-dark.png`, `workout-session-editing-dark.png` | `WorkoutCalendarScreen.kt:269-270, 713`, `WorkoutSessionViewModel.kt:436-437` | `WorkoutCalendarScreen.kt:269` kalder `viewModel.clearActiveInput()` på linjen *før* `viewModel.setCurrentPageDate(current)`, hvilket gør auto-commit i `setCurrentPageDate` til død kode og sletter brugerens numpad-indtastning ved dag-swipe. | Fjern `viewModel.clearActiveInput()` før `setCurrentPageDate` i `WorkoutCalendarScreen.kt:269, 713`, så `setCurrentPageDate` committer og rydder `_activeInput`. | Skærm (Today) |
| **LOGIC-003** | **P1** | `LOGIC` | `volume-cockpit-deload-dark.png`, `log-post-session-advance-dark.png`, `post-session-report-dark.png` | `BlockType.kt:68-76`, `HardSetConstants.kt:8-24`, `PlannedVolumeCalculator.kt:124-138`, `WorkoutSessionObservers.kt:320-331` | Deload-ugen sætter `baseRpe = 6.5f` og skalerer volumenmål med `×0.50`, men `HardSetConstants.RPE_THRESHOLD = 7.0f` afviser alle sæt med RPE 6,5 — så Deload giver `0` talte sæt mod `50 %` mål i hele appen, og `targetWeight` reduceres ikke fra Peak-vægten. | Lad `isHardSet` og `Gate2Port.countedSets` tælle planlagte arbejdssæt ved `rpe >= BlockType.DELOAD.baseRpe` under `BlockType.DELOAD`, og skaler `targetWeight` ved overgang til Deload. | Tværgående Domæne |
| **LOGIC-004** | **P1** | `LOGIC` / `UX` | `log-post-session-advance-dark.png` | `BlockWeekSync.kt:15-45`, `ProgramRepository.kt:110-130`, `ProgramBuilderAdvanceDialog.kt:69-74` | Ved skift fra en uge med back-offs til en uge uden back-offs (Intensification Uge 3 @ RPE 9,0, Peak, Deload) sætter `BlockWeekSync.targetsFor` `slot.targetSets = generatedSetCount(previous)` (2–4 sæt), hvilket forvandler 85 % back-offs til 100 % topsæt @ RPE 9,0–9,5! | Bevar `slot.targetSets = 1` på `BLOCK_DEFAULT`-øvelser i `BlockWeekSync.kt:21-27`, og ret dialogteksten i `ProgramBuilderAdvanceDialog.kt:71` så den viser den reelle ændring i back-off-sæt. | Domæne + Dialog |
| **LOGIC-005** | **P1** | `LOGIC` | `post-session-report-dark.png`, `post-session-next-direction-dark.png` | `WorkoutSessionLogic.kt:134-138`, `WorkoutSetUpdates.kt:57-61`, `AnalyticsCalculator.kt:98-106`, `AiReportEngine.kt:78-82` | Når topsættet logges ved højere RPE end planlagt (fx `9.5` vs. `8.0`), præ-udfylder appen selv back-off-sættene med RPE `7.5`–`8.0`, men sammenligner dem bagefter mod planlagt back-off-RPE (`7.0`) og straffer løfteren som `"over"` plan i Post-Session og AI-rapport. | Send `strategy.targetRpe` til `calculatePreviewBackoffs` i `WorkoutSessionLogic.kt:136` og `WorkoutSetUpdates.kt:59`, så præ-udfyldt back-off-RPE matcher `targetRpeForSet`. | Domæne (Log + Analytics) |
| **LOGIC-006** | **P1** | `LOGIC` / `UX` | `post-session-finish-confirm-dark.png`, `workout-session-active-dark.png` | `WorkoutCalendarScreen.kt:484-490`, `WorkoutSessionComponents.kt:40-43`, `WorkoutSessionLogic.kt:177-180` | `allSetsLogged` kræver at `isAutoGenerated` back-off-sæt er logget, men `firstUnfinishedClientId` og `incompleteSets` ignorerer dem (`!it.isAutoGenerated`). Efter Sæt 1 hopper fokus væk fra øvelsens back-offs, og `"Finish"` i topbaren lukker passet uden advarsel. | Fjern `&& !it.isAutoGenerated` i `WorkoutSessionComponents.kt:42` og `WorkoutCalendarScreen.kt:488`. | Skærm (Today) |
| **LOGIC-007** | **P1** | `LOGIC` / `UX` | `post-session-survey-empty-dark.png`, `post-session-survey-selected-dark.png` | `PostSessionFlashScreen.kt:150-163`, `WorkoutSessionFinish.kt:510-523`, `WorkoutDao.kt:290-301` | `PostSessionFlashScreen` initialiserer `SurveyAnswers()` med tom kropsvægt uden at læse `PlannedWorkout.bodyweightKg`. Når survey gemmes uden genindtastet vægt, sætter `markWorkoutCompleteWithSurvey` `bodyweightKg = NULL` og sletter dagens kropsvægt! | Brug `COALESCE(:bodyweightKg, bodyweightKg)` i `WorkoutDao.kt:294` og initialisér `savedAnswers` med eksisterende værdier fra `PlannedWorkout`. | DAO + Post-Session |
| **LOGIC-008** | **P1** | `LOGIC` / `UX` | `post-session-next-direction-dark.png`, `post-session-next-dp-regress-dark.png` | `ProgressionEngine.kt:242-277`, `WorkoutSessionFinish.kt:266-289, 364-371`, `PostSessionFlashScreen.kt:692-706` | `DoubleProgression`: (1) `targetReps` skrives aldrig tilbage til `exercise_slots` (kun `targetWeight`), (2) rep-fremgang (`9 → 10 reps`) vises som `"= Hold · Weight held"`, (3) `+1 rep` gives selv ved RPE 10, og (4) `failureStreak` er altid `0`. | Opdatér `targetReps` på `exercise_slots` ved `DoubleProgression`, vis rep-stigning som `PROGRESS` (`"9 → 10 reps"`), og hold reps uændret når `rpe > targetRpe`. | Domæne + DAO + UI |
| **LOGIC-009** | **P1** | `LOGIC` / `UX` | `program-builder-slot-edit-next-reps-dark.png`, `program-builder-edit-sheet-dark.png`, `program-builder-custom-progression-dark.png` | `ProgramBuilderExerciseCard.kt:386-391, 439, 458, 514-516, 608-613` | (1) `ExerciseSlotEditSheet` caster til `as? RpeAuto`, så `nextSessionReps` ignoreres totalt for `DoubleProgression`, mens `RpeAuto` viser modstridende reps (`8` vs. `6`) i samme ark. (2) `backoffPercentLine` runder med `0.1f` (`87.1`) i stedet for `2.5f` (`85 kg`) og skriver `"2 × 6 @7 · 85 kg"` / `"85% → 87.1, rounded down"`. | Understøt `DoubleProgression` i `ExerciseSlotEditSheet`, vis kun sættal i `Sets`-cellen, og send `strategy.smallestIncrementKg` til `backoffPercentLine`. | Skærm (Program Builder) |
| **LOGIC-010** | **P1** | `LOGIC` / `UI` | `exercise-library-dark.png`, `exercise-library-large-font-dark.png`, `picker-dark.png` | `ExerciseLibraryViewmodel.kt:314, 335-343, 400-403`, `WorkoutCalendarScreen.kt:944-964` | (1) `totalExerciseCountByMuscle` tæller begge primære muskler + rå maskin-brands, mens `groupedExercises` kun bruger første muskel + `VariantGroup`, hvilket giver permanente falske filter-brøker (`2 / 3 exercises` uden filter). (2) `+ Create "<query>"` i `QuickExercisePickerSheet` nulstiller `exerciseTargetEpochDay = null`, så den nyoprettede øvelse ikke tilføjes til dagens pas. | Gruppér `totalExerciseCountByMuscle` med samme nøgle som `groupedExercises`, og bevar `sheetState`-målet ved `+ Create` fra `QuickExercisePickerSheet`. | ViewModel + Log |
| **LOGIC-011** | **P1** | `LOGIC` / `UX` | `edit-exercise-dark.png` | `EditExerciseViewModel.kt:252-257`, `EditExerciseScreen.kt:169-182` | (1) Omdøbning af `name` på en øvelse med historik udløser ingen advarsel og omskriver al historik og alle programmer lydløst. (2) `"Change brand/equipment?"`-dialogen binder `onDismiss` til `saveAsNew`, så brugeren ikke har en `"Cancel"`-knap! | Tilføj `nameChanged` til historik-tjekket i `EditExerciseViewModel.kt:254`, og giv dialogen en 3-vejs-handling (`Update existing`, `Save as new`, `Cancel`). | ViewModel + Dialog |
| **LOGIC-013** | **P1** | `LOGIC` / `UX` | `progress-screen-empty-dark.png`, `progress-bodyweight-empty-dark.png`, `progress-screen-dark.png` | `ProgressScreen.kt:154-158, 707`, `AnalyticsViewModel.kt:205-238`, `RelativeStrength.kt:60, 106-114, 168` | (1) Logning af kropsvægt på tom Progress-skærm opdaterer ikke skærmen (`relativeStrength.hasData` kræver styrkesæt, og `getBodyweightLogsFlow` læses slet ikke når `_selectedExercise == null`). (2) Valg af `"1Y"` ændrer aktuel kropsvægt i KPI-flisen til et månedsgennemsnit. | Læs kropsvægt uafhængigt af `_selectedExercise`, brug rå vejninger til seneste vægt/delta (uanset `1Y`-aggregering), og lad `weighIns.isNotEmpty()` tælle i `hasProgressData`. | ViewModel + Domæne |
| **LOGIC-014** | **P1** | `LOGIC` / `UX` | `progress-exercise-detail-dark.png`, `progress-key-lift-pr-dark.png` | `AnalyticsDao.kt:448-472`, `ExerciseDetail.kt:48-57`, `ActualRepPrCalculator.kt:8-39` | (1) `ExerciseDetailSheet` (`Last session`) sorterer sæt efter `reps ASC, weight DESC` i stedet for kronologisk `setNumber ASC`. (2) `ActualRepPrCalculator` på `KeyLiftRow` vælger sæt med *færrest reps* (`minOf { it.reps }`) over reelle e1RM-topsæt. | Tilføj `s.setNumber` til `RawPrSetTuple` og sortér `Last session` efter `setNumber ASC`; vælg `topSet` på `KeyLiftRow` efter højest `e1RM`. | DAO + Domæne |
| **LOGIC-015** | **P1** | `LOGIC` | `ai-coach-studio-import-diff-dark.png`, `full-prompt-dark.png`, `ai-coach-studio-export-dark.png` | `AiExportViewModel.kt:238-248, 549-557, 699-701`, `AiReportEngine.kt:139-141` | (1) AI Import validerer `"Before"` mod dato-filtrerede `_uiState.value.workouts` i stedet for DB's seneste pas. (2) `AdjustSets` opdaterer ikke åbne `PlannedExercise`-rækker. (3) `AiReportEngine` giver falsk forklaring om Analytics-skærmens delta. (4) Første åbning viser `"Exercise <id> · no data"` for ubrugte Key Lifts. | Hent `latestPlannedByDay` fra DB i `parseImportedText`, opdatér åbne rækker ved `AdjustSets`, ret prompt-noten i `AiReportEngine.kt:139`, og læs `pinnedKeyLiftIds` før `dataLoader.load()`. | AI Export / Import |
| **UI-002** | **P1** | `UI` / `A11Y` | `workout-set-row-backoff-dark.png`, `workout-set-row-backoff-large-font-dark.png`, `workout-set-row-backoff-2x-dark.png` | `WorkoutSetRowComponents.kt:76, 83, 202, 217-243` | Venstre sætkolonne (`72dp` minus `18dp` padding/dot = `54dp` tekstbredde) klipper `"%"` ved `1.0x` (`"set 2 · 85"`) og knækker `"Back-off"` midt i ordet (`"Back-o"` / `"ff"`) ved `1.3x` og `2.0x`. | Sæt `maxLines = 1, softWrap = false` + `TextAutoSize` med `ironLogScaleIndependentFloor` på `setRole.title` ved alle `fontScale`, og forkort undertitlen til `"#2 · 85%"`. | Komponent (Log) |
| **UI-003** | **P1** | `UI` | `numpad-fit-640-dark.png`, `numpad-fit-640-warning-dark.png`, `numpad-fit-873-dark.png` | `WorkoutSetRowComponents.kt:481-550` | Aktiv vægtcelle (`SwipeAdjustCell` med `displayMedium` `24sp wdth 118` og `2dp` ramme) har `0.dp` horisontal padding og ingen `TextAutoSize`; `"150"` ligger **`1px` (`0.36dp`)** fra den blå ramme og `"102.5"` klipper. | Tilføj `.padding(horizontal = 4.dp)` og `TextAutoSize.StepBased(minFontSize = ironLogScaleIndependentFloor(14f, ...))` i `SwipeAdjustCell`. | Komponent (Log) |
| **UI-004** | **P1** | `UI` / `A11Y` | `muscle-target-20-large-font-dark.png`, `muscle-target-title-subtitle-1-3-dark.png`, `configure-volume-footer-dark.png` | `MuscleTargetEditorSheet.kt:226-303` | `Switch` + tekst + `2×48dp` stepper på én række efterlader kun `96.7dp` til teksten: `"Shoulders"` knækker til `"Shoulder" / "s"`, og samtlige undertitler mister rotationsmålet ved `1.0x`, `1.3x` og `1.5x` (`"20 sets/week · ta..."`). | Del `MuscleTargetRow` i 2 linjer (eller giv undertitlen fuld kortbredde under `Switch` + titel + stepper), så rotationsmålet aldrig klippes. | Ark (Volume) |
| **UI-005** | **P1** | `UI` / `UX` | `program-builder-dark.png`, `program-builder-day-tabs-large-font-dark.png`, `program-builder-header-large-font-dark.png` | `ProgramBuilderDayTabs.kt:110-198` | `+ Add day` (`98.5dp`–`138.2dp`) ligger fastlåst uden for `horizontalScroll`-rækken i `DayTabsRow`, så fane 2 klippes til `"Uppe"` ved `1.0x` og reduceres til en **`10.5dp` tom flig** ved `1.3x` (selv når fane 2 er valgt!). | Flyt `AddDayTab` ind som sidste element i `Row(Modifier.horizontalScroll(scrollState))` og tilføj `LaunchedEffect(selectedDayId)` auto-scroll. | Skærm (Builder) |
| **UI-006** | **P1** | `UI` / `A11Y` | `shell-today-2x-dark.png` | `ExerciseGridCard.kt:241-383` | Uvægtet `presetLabel` (`"Block sync"`) i højre side af `ExerciseGridCard` stjæler ~45 % af kortets bredde i hele højden ved `2.0x`, så `"Barbell"` bliver `"B..."` og `"140 kg × 5 @ 8"` klippes til `"140 kg × 5 ..."` (RPE-målet mistes). | Flyt `presetLabel` ind i venstre `Column` og giv `rx` `maxLines = 2`. | Komponent (Log) |
| **UI-007** | **P1** | `UI` / `Test` | `shell-progress-2x-dark.png`, `shell-progress-inset80-dark.png`, `CompactIndustrialTopBar.kt:38`, `IronLogScreenHeader.kt:37` | `IronLogScaffold.kt:319, 557-569`, `MainActivity.kt:35` | (1) `BottomNavBar` har `containerColor = Color.Transparent` og tegnes direkte oven i `Hard sets`-kortet i `shell-progress-2x-dark.png`. (2) `CompactIndustrialTopBar` og `IronLogRootHeader` mangler `statusBarsPadding()` under `enableEdgeToEdge()`. | Giv `BottomNavBar` solid/translucent fallback-baggrund når `hazeEffect` ikke er aktiv, og tilføj `statusBarsPadding()` i `CompactIndustrialTopBar` og `IronLogRootHeader`. | Global skal |
| **UI-008** | **P1** | `UI` / `DS` | `exercise-library-batch-selection-dark.png` | `ExerciseLibraryList.kt:64-68, 172-180`, `GroupedCardItem.kt:67-83`, `IronLogRows.kt:318-360` | I `selectionMode` tegnes `IronLogSelectableRow` (`16.dp` runde hjørner + `4.dp` margin + `FontWeight(500)`) *indeni* `GroupedCardItem` med en lige `HorizontalDivider` skærende gennem mellemrummet og `18.1dp` hop i venstrekant. | Behold `IronLogRow` i `GroupedCardItem` under `selectionMode` (med `SelectedFill` på rækken uden indre `16.dp` boks og med fast `FontWeight(650)`). | Skærm (Exercises) |
| **UX-001** | **P1** | `UX` / `UI` | `numpad-fit-640-dark.png`, `numpad-fit-640-warning-dark.png`, `k1-resttimer-dark.png` | `IronLogScaffold.kt:169, 324-335, 432-434`, `WorkoutCalendarScreen.kt:568-649` | Når `CustomNumpad` (`344–424dp`) er åben, skjules `FinishWorkoutBar`, men `RestTimerBar` (`56–75dp`) bliver stående nedenunder — på en `640dp` skærm er kun `125dp` (`1.3x`) / `53dp` (`2.0x`) synlig til sæt-rækkerne. | Skjul `RestTimerBar` i bunden mens `isNumpadOpen == true` og vis nedtællingen kompakt i `CompactIndustrialTopBar` eller `NumpadEchoStrip`. | Global skal + Log |
| **UX-002** | **P1** | `UX` / `UI` | `shell-ai-export-2x-dark.png`, `ai-coach-studio-export-large-font-dark.png` | `AiExportScreen.kt:290-342, 523-618` | `PromptExportBar` (3 rækker: status/preview, `Copy prompt`, `CSV`/`Open in…`) + `TopBar`/`StudioTabs` optager `312dp` (`1.0x`) til `403.7dp` (`2.0x` = 63 % af en `640dp`-skærm; 75 % med hviletimer). | Slank den sticky `PromptExportBar` til 1 række (`Copy prompt` + kompakt `More/Share`) og flyt `View full prompt` / `CSV` ind i `LazyColumn`. | Skærm (AI Coach) |
| **UX-006** | **P1** | `UX` / `LOGIC` | `program-builder-edit-sheet-dark.png`, `program-builder-dark.png` | `ProgramBuilderExerciseCard.kt:226-229`, `ProgramBuilderNumpad.kt:157-184`, `ProgramBuilderScreen.kt:497-504` | Tap på `kg` i `ExerciseSlotEditSheet` lukker arket permanent uden `returnToEdit`, og tryk på `Next` i `CustomNumpad` fra `kg` på en `Block sync`-øvelse forsøger at åbne den låste `RPE`-celle, hvilket lukker numpad'en og åbner `"Use a custom RPE?"`-dialogen. | Spring `SlotField.RPE` over i `onNumpadNext()` når `progressionPreset == BLOCK_DEFAULT` (ligesom låste `SETS` springes over), og genåbn `ExerciseSlotEditSheet` ved `Done`. | Skærm (Builder) |
| **UX-010** | **P1** | `UX` / `LOGIC` | `workout-calendar-no-program-dark.png`, `program-list-empty-dark.png` | `DataSeeder.kt:24-26`, `ProgramSeedData.kt:49`, `WorkoutCalendarComponents.kt:95-136`, `TrainingProgramNavHost.kt:79-81` | `DataSeeder` seeder 7 programmer med `isActive = false`. Ved første app-start mødes brugeren på Today af `"No workout yet"` og `"Create a program"` (som åbner en tom Builder fra nul i stedet for Program-listen med de 7 programmer) + `"Copy from history"` (blindgyde når historik = 0). | Lad primær-CTA på `EmptyDayCard` åbne `Screen.ProgramList` (`"Choose a program"`), når der findes seedede programmer, og skjul `"Copy from history"` når antallet af afsluttede pas er 0. | Onboarding + Today |
| **DS-001** | **P1** | `DS` / `UI` | `k1-resttimer-dark.png`, `log-rest-timer-presets-dark.png` | `ScaffoldBars.kt:94, 129-135, 200-286`, `IronLogButtons.kt:59-64` | I `RestTimerBar` (`surfaceContainerHigh = #262B33`) bruger både de 3 knapper (`3:00 ▾`, `+30`, `Skip`) og `RestTimerProgress`-sporet `primaryContainer` (`#0E2A4A`), som har **`1.02:1`** kontrast mod `#262B33` (usynlig knapflade og usynligt progress-track) samt asymmetrisk yder-radius (`12dp` venstre vs. `32dp` højre). | Giv `RestTimerProgress` `trackColor = surfaceContainerHighest` (`#30363F`) eller `outlineVariant` (`#3A404A`), giv knapperne `surfaceContainerHighest` eller `1.dp ControlBorder`, og gør yder-radierne symmetriske (`PillShape`). | Komponent (Skal) |
| **DS-002** | **P1** | `DS` / `UI` | `sl-confirm-dialog-dark.png`, `edit-exercise-delete-dialog-dark.png`, `edit-exercise-discard-dialog-dark.png`, `sl-sheet-dark.png`, `exercise-notes-dark.png` | `IronLogConfirmDialog.kt:31, 77-99`, `IronLogButtons.kt:135, 209-219` | I direkte strid med `IronLogButtons.kt:135` (*"never route dismissals through the secondary tier"*) bruger både `IronLogConfirmDialog` og `IronLogSheetFooter` `IronLogSecondaryButton` (`#0E2A4A`) til `"Cancel"` / `"Keep editing"` (**`1.02:1`** mod dialog `#262B33`, **`1.13:1`** mod ark `#1C2026`), og slette-dialogen blander to røde fejlfarver (`#93000A` vs. `#EF5350`). | Rut `dismissButton` i `IronLogConfirmDialog` og `secondaryText` i `IronLogSheetFooter` gennem `IronLogTertiaryButton` (med `ControlBorderStroke`), og harmonisér `DialogIcon` ved `destructive = true` med `DestructiveFill`. | Designsystem |
| **DS-006** | **P1** | `DS` / `UI` | `workout-calendar-dark.png`, `workout-session-active-dark.png`, `workout-set-row-dark.png` | `ExerciseGridCard.kt:337-339`, `WorkoutSetRowComponents.kt:80, 113-125`, `DESIGN.md:286` | Næste-sæt-markøren (`NextSetMarkerDot`) mangler helt i standard-tilstanden når `activeFocusTarget == null` (`workout-session-active-dark.png`), og afviger fra `DESIGN.md:286` (`6dp` prik + neutral `onSurface` sætnummer i stedet for `3dp` + `primary`). | Lad `isNextSet` i `ExerciseGridCard.kt:337` falde tilbage til `firstUnfinishedSet?.id == set.id` når `activeFocusTarget == null`, og afstem prikstørrelse/sætnummer-farve med `DESIGN.md:286`. | Designsystem + Log |
| **UX-003** | **P2** | `UX` / `UI` | `post-session-report-dark.png`, `post-session-next-direction-dark.png`, `post-session-next-dark.png` | `PostSessionFlashScreen.kt:304-315` | Scroll-kolonnen på `PostSessionFlashScreen` mangler `.scrollAwareFadeEdgesVertical(scrollState)`: `Periodization`- og `Records`-kortene klippes brat over ved bundbaren (`y = 2014`), og i `post-session-next-dark.png` skjules både survey og uge-avancering 100 % under folden uden visuel indikation. | Tilføj `.scrollAwareFadeEdgesVertical(scrollState)` i `PostSessionFlashScreen.kt:306` og løft `SurveyReportRow` / uge-status så brugeren ser dem før tryk på `"Done"`. | Skærm (Post-Session) |
| **UX-004** | **P2** | `UX` / `DS` | `log-delete-exercise-dark.png` | `ExerciseGridCard.kt:195-215, 434, 469`, `WorkoutSessionExercises.kt:340-483` | Slet og swap af øvelse med ≥1 logget sæt åbner en modal `AlertDialog` midt i træningen, selvom `confirmSwapFromLibrary` og `deleteExercise` *allerede* har fuld Undo-snackbar — et direkte brud på `DESIGN.md:283`. | Fjern `showDeleteExerciseDialog` og `showSwapDialog` i `ExerciseGridCard.kt` og udfør handlingen direkte med den eksisterende Undo-snackbar. | Skærm (Today) |
| **UX-005** | **P2** | `UX` / `LOGIC` | `post-session-report-dark.png`, `log-post-session-advance-dark.png`, `progress-screen-empty-dark.png` | `PostSessionFlashScreen.kt:182-183, 545-583`, `ProgressScreen.kt:180-231, 298` | (1) Hvis en løfter springer 1 af ugens pas over (`effectiveDone < weekSessionsTotal`), skjules `"Advance to week X"` bag en ikke-klikbar tekstboks `"Session 1 of 5 this week"`. (2) På tom `ProgressScreen` skjules `"Ask the coach..."`-knappen helt, så brugeren ikke kan åbne AI Import fra fanen. | Tilføj en sekundær `"Advance week early"`-handling på `PostSessionFlashScreen`, og vis `CoachCta` på `ProgressScreen` selv når den valgte periode er tom. | Post-Session + Progress |
| **UX-007** | **P2** | `UX` | `program-builder-periodization-follows-block-dark.png`, `redesign-periodization-sheet-dark.png`, `program-builder-periodization-edit-dark.png` | `ProgramBuilderSheets.kt:530-898` | `PeriodizationBand` tegner de 4 blokke (`[✓ Accum.] [Intens.] [Peak] [Deload]`) som `40dp` chips med flueben og `outline`, men de kan ikke klikkes; brugeren skal trykke `"Change block or week…"` for at åbne en separat `BlockEditor` med de samme 4 blokke. | Fjern `editing`-tilstanden og gør blok-segmenterne og uge-vælgeren direkte interaktive i `ProgramPeriodizationSheet`. | Ark (Builder) |
| **UX-008** | **P2** | `UX` / `LOGIC` | `progression-pair-360-dark.png`, `redesign-progression-sheet-dark.png` | `ProgramBuilderSheets.kt:241-294, 392-444` | `Double progression` har ingen egen række i `ProgressionStrategySheet`, men skjules inde under `"Custom…"`, hvor et tap på `"Custom…"` åbner `CustomProgressionBottomSheet` (som kun gemmer `RpeAuto`!). | Giv `Double progression` sin egen `IronLogSelectableRow` i `ProgressionStrategySheet` adskilt fra `"Custom…"` (`RpeAuto`). | Ark (Builder) |
| **UX-009** | **P2** | `UX` / `LOGIC` | `volume-cockpit-load-error-dark.png` | `VolumeCockpitViewModel.kt:143-150, 183-212`, `VolumeCockpitScreen.kt:223-235, 472-479` | Ved DB-fejl i `VolumeCockpit` siger `ErrorCard` `"Check storage and retry"` uden en `Retry`-knap, mens `KpiDashboard` og `RestDaysCard` viser falske fallback-tal (`12 / 9 sets`, `11 of 11 muscles`). | Vis `"—"` i `KpiDashboard` når `state.hasError == true`, og tilføj en reel `onRetry`-knap på `ErrorCard`. | Skærm (Volume) |
| **UX-011** | **P3** | `UX` / `UI` | `exercise-library-batch-selection-dark.png`, `exercise-library-no-match-dark.png`, `progress-screen-empty-dark.png` | `ExerciseLibraryScreen.kt:227-238, 476-494, 535-545`, `ExerciseLibraryViewmodel.kt:183-189` | (1) `"Add (2)"` i `ExerciseLibraryScreen` (`selectionMode`) er en nøgen `TextButton` i topbaren i stedet for en bund-CTA i tommelfingerzonen. (2) `"No matching exercises"` viser kun `"Chest"` som undertitel. (3) Redundant `showMuscleFilterSheet` og død `startSelectionWithItem`-kode. | Brug sticky bund-CTA i `selectionMode` (som i `QuickExercisePickerSheet`), skriv `"Filtered by Chest"`, og slet det døde filter-sheet og `startSelectionWithItem`. | Skærm (Exercises) |
| **UI-009** | **P2** | `UI` | `picker-only-replaced-dark.png` | `QuickExercisePickerSheet.kt:348-385` | `Column` i tom-tilstanden i `QuickExercisePickerSheet` mangler `Arrangement.spacedBy(...)` / `Spacer`, så afstanden mellem teksten `"Squat is the only exercise in this group"` og knappen `"Show all muscles"` er målt til **`1px` (`0.36dp`)** (`y = 1266` vs. `y = 1268`). | Tilføj `verticalArrangement = Arrangement.spacedBy(12.dp)` på `Column` i `QuickExercisePickerSheet.kt:348`. | Ark (Today) |
| **UI-010** | **P2** | `UI` / `A11Y` | `program-list-populated-large-font-dark.png`, `program-list-status-pills-large-font-dark.png` | `TrainingProgramListScreen.kt:458-503` | `ProgramStatusPill` (`✓ Active`) centreres vertikalt til højre for hele tekstkolonnen og tvinger alle 4 linjer ned på `163.3dp` (`2.0x`) / `192.0dp` (`1.3x`), så titlen klippes til `"Upper/Lower B..."`. | Placér `✓ Active`-badgen over titlen (eller kun på øverste række sammen med `⋮`), så titlen får fuld bredde. | Skærm (Programliste) |
| **UI-011** | **P2** | `UI` / `A11Y` | `progression-pair-360-dark.png`, `program-builder-custom-progression-2x-dark.png` | `ProgramBuilderSheets.kt:317-334`, `CustomProgressionBottomSheet.kt:139-152, 285-310` | (1) I `BlockDefaultMetrics` (`progression-pair-360-dark.png`) klippes `"Week 2 of 4"` til **`"Week ..."`** (ugenummeret mistes!). (2) I `CustomProgressionBottomSheet` ved `2.0x` klipper horisontal auto-scroll `70%` og `75%` chips i venstre kant. | Skriv `"${preview.weekInBlock} of ${preview.blockType.maxWeeks}"` under `"This week"`, og brug `FlowChipGroup` til `BACK-OFF INTENSITY` i `CustomProgressionBottomSheet`. | Ark (Builder) |
| **UI-012** | **P3** | `UI` / `DS` | `workout-session-active-dark.png`, `workout-calendar-dark.png`, `log-finish-blocked-dark.png` | `WorkoutSetRowComponents.kt:163-189`, `ScaffoldBars.kt:139` | (1) Kolonneoverskrifterne `KG`, `REPS` og `RPE` i `SetTableHeader` er venstrestillede (`padding(start = 6.dp)`), mens celleværdierne nedenunder er centrerede (`TextAlign.Center`). (2) `FinishWorkoutBar` bruger `height = 52.dp` i stedet for `PrimaryActionHeight = 56.dp`. | Centrér `KG`, `REPS` og `RPE` i `SetTableHeader`, og afstem `FinishWorkoutBar`-højden (`56.dp` vs. `52.dp`) med `DESIGN.md`. | Komponent (Log) |
| **DS-003** | **P2** | `DS` / `A11Y` | `picker-only-replaced-dark.png`, `workout-session-active-dark.png`, `shell-progress-empty-2x-dark.png`, `log-post-session-advance-dark.png` | `IronLogButtons.kt:143, 153`, `PostSessionFlashScreen.kt:550`, `Theme.kt:361-368` | `IronLogTertiaryButton` falder tilbage til M3 `outlinedButtonBorder` (`outlineVariant` `#3A404A` = **`1.57:1`–`1.67:1`**) i stedet for `ControlBorderStroke` (`outline` `#808A99` = **`4.68:1`**), og `"Advance to week X"` bruger ad-hoc `primary.copy(alpha = 0.5f)` (**`2.44:1`** mørk / **`2.09:1`** lys). | Sæt `border: BorderStroke? = ControlBorderStroke` som default i `IronLogTertiaryButton`, og brug `SelectedOutline` / `ControlBorderStroke` i `PostSessionFlashScreen.kt:550`. | Designsystem |
| **DS-004** | **P2** | `DS` | `Theme.kt:275-292`, `ChipColors.kt:228` | `Theme.kt:275-278` | `IronLogAutoSizeFloorTitle` (`12.sp`), `IronLogAutoSizeFloorMeta` (`11.sp`), `IronLogAutoSizeFloorCaption` (`10.sp`) og `IronLogAutoSizeFloorValue` (`14.sp`) er defineret i `.sp`, som skalerer med `fontScale` og blokerer `TextAutoSize` ved stor skrift. | Erstat `.sp`-gulvene med kaldssteder til `ironLogScaleIndependentFloor(floorDp, max)`. | Designsystem |
| **DS-005** | **P2** | `DS` / `UI` | `stepper-press-dark.png`, `stepper-rest-dark.png` | `IndustrialStepper.kt:138-139, 250-254`, `Theme.kt:343` | `pressedStateTone()` lægger `onSurfaceVariant.copy(alpha = 0.50f)` oven på `surfaceBright` (`#363C45` → `#6D737D`), hvilket giver et voldsomt lys-flash (`2.31:1` hop) og sænker det hvide `-`-ikons kontrast fra `11.16:1` til **`3.78:1`**. | Sænk `PressedStateAlpha` til `0.16f`–`0.20f` på `onSurface` (giver `#51565F` med `6.50:1` ikonkontrast). | Komponent |
| **DS-007** | **P2** | `DS` / `UI` | `log-notes-history-dark.png`, `progress-exercise-detail-dark.png`, `ai-coach-studio-picker-dark.png` | `ExerciseNotesSheet.kt:272-277`, `ExerciseDetailSheet.kt:70, 94, 101-106, 121`, `AiExportExercisePickerSheet.kt:116` | Semantisk farve- og formateringsinkonsistens: (1) Passiv dato i `ExerciseNotesSheet` bruger `primary` (`#4C9AFF`) i stedet for `onSurfaceVariant`. (2) Positivt delta `+4.0 kg` i `ExerciseDetailSheet` bruger grå `onSurfaceVariant` i stedet for grøn `onTertiaryContainer` og mangler `\u00A0` før `kg`. (3) `"Clear all"` i AI Picker bruger `error` (`#FFB4AB`) til ufarlig filter-afmarkering. | Brug `onSurfaceVariant` til dato i `ExerciseNotesSheet`, `onTertiaryContainer` + `\u00A0kg` i `ExerciseDetailSheet`, og neutral/sekundær farve til `"Clear all"` i `AiExportExercisePickerSheet`. | Tværgående UI |
| **DS-008** | **P2** | `DS` / `UI` | `shell-progress-empty-2x-dark.png`, `sl-sheet-dark.png` | `EmptyStates.kt:104-118`, `IronLogRows.kt:387-406` | (1) `EmptyStateCompact` bruger rå M3 `Button` (`48.dp`, ingen `TextAutoSize`, ingen haptik) i stedet for `IronLogPrimaryButton`. (2) `RowProgressionTag` bruger `RoundedCornerShape(4.dp)` uden for radiusskalaen og `primaryContainer.copy(alpha = 0.45f)` (**`1.04:1`** mod kortet). | Brug `IronLogPrimaryButton` i `EmptyStateCompact`, og brug `IronLogCompactShape` (`6.dp`) + fuld `primaryContainer` i `RowProgressionTag`. | Designsystem |
| **DS-009** | **P2** | `DS` / `UI` | `create-exercise-dark.png`, `edit-exercise-dark.png`, `skeleton-program-list-dark.png`, `sl-skeleton-dark.png`, `tokens-dark.png` | `EditExerciseScreen.kt:290-303`, `Skeleton.kt:51`, `IndustrialStepper.kt:82`, `DESIGN.md:178-188, 256, 277, 279, 290, 310` | (1) `EditExerciseScreen` sticky `bottomBar` bruger `tonalElevation = 3.dp` med `surfaceTint = Transparent` (**`1.00:1`** kontrast, ingen `.footerTopEdge()`), så chips klippes i fri luft. (2) `Skeleton.kt` og `IndustrialStepperCard` tegner `1.dp` kant i mørkt tema mod `CardDefaultBorder`. (3) `DESIGN.md` og `PROJEKTKORT.md` har forældede angivelser. | Tilføj `.footerTopEdge()` på `EditExerciseScreen`s `bottomBar`, brug `CardDefaultBorder` i `Skeleton.kt`/`IndustrialStepperCard`, og synkronisér `DESIGN.md` + `PROJEKTKORT.md`. | Designsystem + Docs |
| **A11Y-001** | **P2** | `A11Y` / `DS` | `volume-cockpit-dark.png`, `volume-cockpit-fit-dark.png`, `volume-cockpit-fit-light-large-font.png` | `LedgerRowView.kt:336-389`, `CycleStrip.kt:211-225` | I `VolumeBar` har målbåndets `bandTint` (`fillColor @ 0.35` over `surfaceContainerHighest`) kun **`2.02:1`–`2.16:1`** kontrast i mørkt tema og **`1.55:1`–`1.78:1`** i lyst tema (< 3:1 WCAG 1.4.11), og `onSurface`-ticks (`#E6E8EC`) oven på `fillColor` i mørkt tema måler kun **`1.38:1`–`1.57:1`**! | Brug mørk kontrastfarve (`surfaceContainerLowest` `#0D0F12` = `10.6:1`–`11.8:1`) på ticks inden for den fyldte del (`x <= fillW`) i mørkt tema, og tydeliggør `bandLow`/`bandHigh`-grænserne. | Komponent (Volume) |
| **A11Y-002** | **P2** | `A11Y` | `post-session-survey-empty-dark.png`, `post-session-report-dark.png`, `exercise-notes-dark.png` | `PostWorkoutSurveySheet.kt:120`, `WorkoutSessionComponents.kt:178`, `ExerciseNotesSheet.kt:177, 182` | Tre interaktive kontroller er `40.0dp` høje (< `48.dp` kravet i `DESIGN.md:272` og `PRODUCT.md:43`): Survey-lukkeknap (`40×40dp`), `"Back up"` `TextButton` i `BackupAgeLine` (`40dp`), og `TabRow` i `ExerciseNotesSheet` (`40dp`). | Tilføj `.minimumInteractiveComponentSize()` / `48.dp` ydre hit-box på Survey-lukkeknappen, `heightIn(min = SecondaryActionHeight)` på `"Back up"`, og `height(48.dp)` på fanerne i `ExerciseNotesSheet`. | Tværgående A11Y |
| **A11Y-003** | **P2** | `A11Y` | `workout-session-active-dark.png`, `post-session-survey-selected-dark.png`, `copy-history-dark.png`, `progress-screen-dark.png`, `backup-dark.png` | `WorkoutSetRowComponents.kt:515`, `PostWorkoutSurveySheet.kt:325`, `CopyHistoryBottomSheet.kt:175, 211`, `ProgressScreen.kt:382, 419-423`, `BackupScreen.kt:366` | (1) `SwipeAdjustCell` mangler sætnummer i semantikken. (2) `SegmentedGridCell` i Survey mangler `Role.RadioButton` + `selected`. (3) Duplikerede fokusmål i `CopyHistoryBottomSheet` og `KeyLiftsCard`-header. (4) Manglende `heading()` på sektionsoverskrifter i `ProgressScreen` og `BackupScreen`. | Tilføj `stateDescription = "Set $setNumber"` på `SwipeAdjustCell`, brug `.selectable(selected, role = Role.RadioButton)` i `SegmentedGridCell`, fjern duplikeret klik/ikon-label, og tilføj `semantics { heading() }`. | Tværgående A11Y |
| **LOGIC-012** | **P2** | `LOGIC` / `UX` | `create-exercise-dark.png`, `edit-exercise-dark.png`, `brand-picker-dark.png` | `EditExerciseScreen.kt:87-91, 358-413, 472-517, 551-565`, `EditExerciseViewModel.kt:148-154`, `AnalyticsRepository.kt:287-303`, `OneRMCalculator.kt:10-15` | (1) 2 primære muskler tæller 1 sæt dobbelt i volumen (mod `DESIGN.md:294`), viser ikke i UI hvilken muskel der er #1 (biblioteksgruppe), og låser øvrige chips til `1.89:1` kontrast. (2) Skift af `Equipment` hænger fast på forrige udstyrs vægttrin som falsk `"Override"`. (3) `"Cybex"` mangler i `brandPresets`, og listen kan ikke scrolle. (4) `BODYWEIGHT` ved `0 kg` giver `0` volumen/e1RM, og `perSide`-toggle mangler på `Exercise`. | Gør `Primary muscle` entydig (eller vis `1st`/`2nd`), opdatér vægttrin ved udstyrsskift når ikke manuelt overridet, udled `brandPresets` fra `EquipmentBrand.entries` i en scrollbar liste, og tilføj unilateral/bodyweight-håndtering. | Exercises + Domæne |
| **LOGIC-016** | **P2** | `LOGIC` / `UX` | `backup-dark.png`, `restore-dialog-dark.png`, `backup-age-line-dark.png`, `post-session-report-dark.png`, `program-list-populated-dark.png` | `BackupViewModel.kt:99-123`, `WorkoutSessionComponents.kt:134`, `WorkoutDao.kt:669-693`, `TrainingProgramListScreen.kt:238-246`, `WorkoutCalendarScreen.kt:242` | (1) Efter `Restore` ryddes `PageSupportCaches`/ViewModels ikke, og snackbar mangler `"Restart"`-action. (2) `backupAgeMessage` returnerer `"Last backup today"` for 1–13 dage gamle backups. (3) `getBlockPRsForExercises` sammenligner mod *alle* historiske makrocyklusser af samme `BlockType`. (4) 1-dags-programmer får skjult blok/uge på programkortet. (5) `expandedStates` tabes ved skærmrotation. | Ryd caches og tilbyd `"Restart"` efter restore; ret `backupAgeMessage` for `days > 0`; afgræns `getBlockPRsForExercises` til aktuel blok; tillad `daysCount >= 1` i `buildProgramCardStrings`; brug `rememberSaveable` til `expandedStates`. | Tværgående Logik |
| **TEST-001** | **P2** | `Test` / `Testdata` | `shell-today-2x-dark.png`, `s15b-footer-font2-dark.png`, `k1-musclebar-360dp-light.png`, `nav-bottom-none-light.png`, `shell-progress-inset80-dark.png`, `post-session-report-backed-up.png` | `NumpadFitTest.kt:153-175, 511-523`, `IronLogSheetFooterFontScaleTest.kt:31-46`, `TrainingBarsScreenshotTest.kt:181`, `ShellBarsScreenshotTest.kt:297`, `PostSessionFlashScreenshotTest.kt:52-77` | (1) `shell-today-2x-dark.png` renderer slet ikke `TopBar`/`RestTimerBar`/`FinishWorkoutBar` (kun `56dp`/`124dp` sort padding, som er `55dp` for lavt ved `2.0x`). (2) `s15b-footer-font2-dark.png` har `768dp` kridhvid `#FAFAFA` baggrund. (3) 6 tilstande mangler `-dark.png`, og `shell-progress-inset80-*` er forældreløse. | Brug `renderWithMeasuredBars()` i `shell-today-2x`, tilføj `fillMaxSize()` i `s15b-footer-font2`, optag `-dark.png` for de 6 lys-only tests, og slet `shell-progress-inset80-*`. | Screenshot-tests (A & B2) |
| **TEST-002** | **P2** | `Test` / `Testdata` | `workout-session-per-side-dark.png`, `workout-calendar-expanded-dark.png`, `workout-calendar-next-up-dark.png`, `log-leave-session-dark.png`, `log-card-delete-menu-dark.png`, `post-session-next-dp-regress-dark.png` | `WorkoutSessionScreenshotTest.kt:264`, `WorkoutCalendarScreenshotTest.kt:67-73, 234`, `LogStatesScreenshotTest.kt:252, 275`, `PostSessionFlashScreenshotTest.kt:244-253` | (1) `workout-session-per-side` bruger Barbell Squat med `isPerSide = false` (viser `KG` i stedet for `KG / SIDE`). (2) `workout-calendar-expanded` har ingen åbne kort. (3) `log-leave-session` fanger *ingen* dialog. (4) `log-card-delete-menu` dækker skraldespandsikonet med dropdown-menuen. (5) `post-session-next-dp-regress` sætter `oldWeight = null` (viser `↓`-pil, som aldrig kan opstå i produktion). | Ret de 6 test-fixtures i `WorkoutSessionScreenshotTest`, `WorkoutCalendarScreenshotTest`, `LogStatesScreenshotTest` og `PostSessionFlashScreenshotTest`, så goldens afspejler reelle produktionstilstande. | Screenshot-tests (B1 & B2) |
| **TEST-003** | **P2** | `Testdata` | `exercise-library-large-font-dark.png`, `ai-coach-studio-import-diff-dark.png`, `ai-coach-studio-export-dark.png`, `ai-coach-studio-picker-dark.png`, `progress-exercise-detail-dark.png` | `ExerciseLibraryScreenshotTest.kt:104-114`, `AiCoachStudioScreenshotTest.kt:85-90, 144, 185-190`, `ProgressScreenScreenshotTest.kt:597-608` | (1) `exercise-library-large-font-dark.png` viser det umulige `4 / 3 exercises`. (2) `ai-coach-studio-import-diff-dark.png` viser `"actions":[]` i tekstfeltet over et diff-kort med 3 actions. (3) `ai-coach-studio-picker-dark.png` viser `"BARBELL"` i UPPERCASE mod produktionskodens `"Barbell"`. | Synkronisér `totalExerciseCountByMuscle` i `longNameState()`, brug reel patch-JSON i `AiCoachStudioScreenshotTest`, og ret `"BARBELL"` → `"Barbell"`. | Screenshot-tests (D & E) |
| **DS-010** | **P3** | `DS` | `progress-screen-dark.png`, `settings-dark.png` | `docs/arkitektur/PROJEKTKORT.md:105, 134, 154, 256, 270` | `PROJEKTKORT.md` beskriver stadig 5 bundfaner inkl. `SETTINGS`, refererer til slettede filer (`AnalyticsScreen.kt`, `MonoDigits`) og forældede filtal. | Opdatér `docs/arkitektur/PROJEKTKORT.md` så faner (4 stk.: `Today · Program · Exercises · Progress`) og filnavne matcher `3af80136`. | Dokumentation |

---

### 6.2 Fulde Fundkort (Detaljeret Evidens, Kaldsveje, Målinger & Løsningsforslag)

#### `UI-001` · Periode-chippen `"Custom"` klippes til `"Custoi"` ved `1.0x` og `"12W"` / `"Custom"` klippes til `"12V"` / `"Cus"` ved `1.3x` / `2.0x`
- **Prioritet:** `P0` · **Kategori:** `UI` / `A11Y` · **Sikkerhed:** `Påvist`
- **Goldens:** `ai-coach-studio-export-dark.png`, `ai-coach-studio-export-large-font-dark.png`, `ai-coach-studio-privacy-gate-dark.png`, `shell-ai-export-2x-dark.png`
- **Kode & kaldsvej:** `AiExportScreen.kt:159, 384` (`AiExportScreen` → `AiExportScreenContent`) → `AiExportSections.kt:316, 321` (`PeriodPresetsRow`) → `ChipColors.kt:204-235` (`PeriodChips` → `IronLogFilterChip`) → `Theme.kt:276` (`IronLogAutoSizeFloorMeta = 11.sp`).
- **Observation, Problem & Brugerkonsekvens (Målt med `uimeasure.py`):**
  1. `PeriodChips` er bygget til 4 korte chips (`4W`, `12W`, `6M`, `1Y`) på fuld skærmbredde (`ProgressScreen.kt:245`), men i `PeriodPresetsRow` (`AiExportSections.kt:316-321`) sendes **5** chips (`4W`, `12W`, `6M`, `1Y`, `Custom`) ind i en `ExportSection` (`IndustrialSectionCard`), der trækker `2 × 16dp` skærmmargin + `2 × 16dp` kortpadding + `4 × 4dp` chip-gaps (`80dp` i alt) fra bredden.
  2. På `ai-coach-studio-export-dark.png` (`w393dp`, `1.0x`) får hver chip bredden `172px = 62.5dp` (`x = 820..991` for 5. chip). Efter M3 `FilterChip`s faste `2 × 16.0dp` horisontale indre padding er der kun **`82px = 29.8dp`** tekstbredde (`x = 866..947`). Ved `11.sp` kræver `"Custom"` ~`36dp`, så m'et skæres midt over til **`"Custoi"`**.
  3. På `ai-coach-studio-export-large-font-dark.png` (`w360dp`, `fontScale = 1.3f`) er tekstbredden kun **`64px = 23.3dp`** (`x = 794..857`), og fordi `IronLogAutoSizeFloorMeta = 11.sp` skalerer med `fontScale` til `14.3dp` (`22.0dp` ved `2.0x`), klippes `"12W"` til **`"12V"`** (`"12\""` ved `2.0x`) og `"Custom"` til **`"Cus"`**.
- **Konkret løsningsforslag:**
  1. I `ChipColors.kt:227-230`: Erstat `minFontSize = IronLogAutoSizeFloorMeta` med `minFontSize = ironLogScaleIndependentFloor(9f, MaterialTheme.typography.labelLarge.fontSize)`.
  2. I `PeriodPresetsRow` (`AiExportSections.kt:316-340`): Vis kun de 4 standard-presets (`4W`, `12W`, `6M`, `1Y`) i `PeriodChips` og gør dato-rækken lige nedenunder (`3 Dec 2025 – 2 Mar 2026`) til en klikbar `"Custom dates…"`-række.

---

#### `LOGIC-001` · Øvelsesspecifik hviletimer starter aldrig `WorkoutTimerService`, og `+30s` / preset-skift afkobler `RestTimerBar`s progress-beregning
- **Prioritet:** `P0` · **Kategori:** `LOGIC` / `UX` · **Sikkerhed:** `Påvist`
- **Goldens:** `k1-resttimer-dark.png`, `log-rest-timer-presets-dark.png`
- **Kode & kaldsvej:**
  - Del A (Per-øvelse timer): `ExerciseGridCard.kt:452-462` → `WorkoutSessionToggle.kt:163-167` (`toggleSetCompleted`: `if (own != null && own > 0) startExerciseRestTimer(own) else startRestTimer(...)`) → `WorkoutSessionViewModel.kt:268-271` (`startExerciseRestTimer`) vs. `298-335` (`startRestTimer`).
  - Del B (`+30s` og faneskift): `IronLogScaffold.kt:117-125, 207-210, 324-335` → `ScaffoldBars.kt:51-57, 100-103` → `TimerManager.kt:19-24, 59-99` → `WorkoutTimerService.kt:47, 128-147`.
- **Observation, Problem & Brugerkonsekvens:**
  1. **Ingen baggrunds- eller lockscreen-alarm på øvelser med egen hviletid:** `startExerciseRestTimer(seconds)` i `WorkoutSessionViewModel.kt:268-271` kalder kun `timerManager.startTimer(seconds)` i RAM og sender **aldrig** `Intent(context, WorkoutTimerService::class.java).apply { action = "ACTION_START" }`. Når brugeren låser telefonen eller skifter til en musik-app efter et sæt Squat med egen hviletid, kører ingen foreground-service, ingen lockscreen-nedtælling og ingen `"Rest over"`-alarm.
  2. **`+30` i `RestTimerBar` låser progress-baren og synkroniserer ikke servicen:** `onTimerAdd30` i `IronLogScaffold.kt:117` kalder kun `timerManager.addTime(30)` uden at opdatere `selectedDuration` (`restTimerDuration`) eller `WorkoutTimerService.restTotalSeconds`. Når `secondsRemaining` stiger over `selectedDuration` (fx `170s > 150s`), bliver `elapsed = (selectedDuration - secondsRemaining) / selectedDuration` i `ScaffoldBars.kt:101` negativ og låser på `0f`. Tilsvarende opdaterer `onTimerPreset` uden for `Log`-fanen (`IronLogScaffold.kt:120-124`) hverken `WorkoutTimerService` eller `selectedDuration`.
- **Konkret løsningsforslag:**
  1. Slet den særskilte `startExerciseRestTimer` i `WorkoutSessionViewModel.kt:268-271` og giv `startRestTimer` en parameter `overrideSeconds: Int? = null`, så `WorkoutTimerService` altid startes med `ACTION_START` og `NextSetInfo`.
  2. Tilføj `val totalSeconds: Int = 0` til `TimerState` (`TimerManager.kt:19-24`), opdatér den i `startTimer` og `addTime`, brug `timerState.totalSeconds` til `elapsed` i `RestTimerBar`, og send `ACTION_ADD_30S` / `ACTION_START` / `ACTION_STOP` til `WorkoutTimerService` fra `IronLogScaffold`.

---

#### `LOGIC-002` · Dag-swipe i kalender-pageren kasserer åbent numpad-input i stedet for at gemme det
- **Prioritet:** `P1` · **Kategori:** `LOGIC` · **Sikkerhed:** `Påvist`
- **Goldens:** `workout-calendar-dark.png`, `workout-session-editing-dark.png`
- **Kode & kaldsvej:** `WorkoutCalendarScreen.kt:266-274, 712-719` (`LaunchedEffect(pagerState)` og `onDateSelected`) → `WorkoutSessionViewModel.kt:434-441` (`setCurrentPageDate`).
- **Observation, Problem & Brugerkonsekvens:**
  I `WorkoutSessionViewModel.kt:436-437` står der:
  `// Side-skift committer åbent numpad-input mod den side, brugeren forlader.`
  `if (_activeInput.value != null) input.commitActiveInput(_state.value.currentPageDate)`
  Men i `WorkoutCalendarScreen.kt:269-270` (og ved klik i `DateStrip` på linje `713-714`) kaldes `viewModel.clearActiveInput()` på linjen *umiddelbart før* `viewModel.setCurrentPageDate(current)`! Dermed er `_activeInput.value` altid `null`, når `setCurrentPageDate` kaldes, og den vægt/reps brugeren netop har tastet på numpad'en, slettes uden at blive gemt.
- **Konkret løsningsforslag:**
  Fjern `viewModel.clearActiveInput()` fra `WorkoutCalendarScreen.kt:269` og `713`, så `setCurrentPageDate` selv committer og rydder `_activeInput` mod den forladte dato.

---

#### `LOGIC-003` · Deload-ugen (`baseRpe = 6.5`) giver `0` talte sæt mod et skaleret volumenmål (`×0.50`) i hele appen og reducerer ikke vægten
- **Prioritet:** `P1` · **Kategori:** `LOGIC` · **Sikkerhed:** `Påvist`
- **Goldens:** `volume-cockpit-deload-dark.png`, `log-post-session-advance-dark.png`, `post-session-report-dark.png`
- **Kode & kaldsvej:** `BlockType.kt:68-76` (`BlockType.DELOAD`: `volumeMultiplier = 0.50f, baseRpe = 6.5f`) → `EffectiveWeeklyTarget.kt:19-37` (`scaleWeeklyTarget`) → `HardSetConstants.kt:8-24` (`RPE_THRESHOLD = 7f`, `isHardSet`) → `PlannedVolumeCalculator.kt:124-138` (`Gate2Port.countedSets`) → `WorkoutSessionObservers.kt:320-331` (`RotationVolumeBar`) → `AnalyticsRepository.kt:294-299` (`getMuscleVolume`).
- **Observation, Problem & Brugerkonsekvens:**
  Deload skalerer ugens muskelmål til `50 %` (fx `14 → 7` sæt) og sætter alle `BLOCK_DEFAULT`-øvelsers mål- og præ-udfyldte RPE til `6.5`. Da `HardSetConstants.RPE_THRESHOLD` er `7.0f`, afvises samtlige sæt ved RPE `6.5` som `0` sæt i Today (`RotationVolumeBar`), Volume Cockpit (`PlannedVolumeCalculator`), Progress (`hardSets`) og AI-rapporten (`AiReportEngine`) — så løfteren ser `0 / 7 sets` for at følge Deload-planen! Desuden lader `BlockWeekSync.targetsFor` (`BlockWeekSync.kt:28-44`) `slot.targetWeight` stå uændret på Peak-vægten, så Today foreskriver `"Deload 100 kg × 5 @ 6.5"` med sidste uges RPE 9,5-vægt.
- **Konkret løsningsforslag:**
  Lad `isHardSet` og `PlannedVolumeCalculator.Gate2Port.countedSets` acceptere blokkens `baseRpe` som tærskel under `BlockType.DELOAD` (`rpe >= 6.0f`), eller hæv `DELOAD.baseRpe` til `7.0f` kombineret med en eksplicit vægtreduktion (`×0.85`–`0.90`) ved overgang til Deload.

---

#### `LOGIC-004` · `BlockWeekSync` omdanner back-off-sæt til tunge 100 %-topsæt ved skift til Intensification Uge 3, Peak og Deload
- **Prioritet:** `P1` · **Kategori:** `LOGIC` / `UX` · **Sikkerhed:** `Påvist`
- **Goldens:** `log-post-session-advance-dark.png`
- **Kode & kaldsvej:** `ProgramRepository.kt:110-130` (`advanceProgramToWeek`) → `BlockWeekSync.kt:15-45` (`targetsFor`) → `ProgramBuilderAdvanceDialog.kt:69-74` (`AdvancePeriodizationDialog`).
- **Observation, Problem & Brugerkonsekvens:**
  Når brugeren avancerer fra en uge med back-offs (`producesBackoffs(previous) == true`, fx Intensification Uge 2: 1 topsæt @ RPE 8,5 + 1 back-off @ 85 %) til en uge uden back-offs (`producesBackoffs(next) == false`, fx Intensification Uge 3 @ RPE 9,0, Peak eller Deload), sætter `BlockWeekSync.targetsFor` (`BlockWeekSync.kt:22-26`) `slot.targetSets = ProgressionEngine.generatedSetCount(previous, currentSets)` (`2`–`4` sæt). Dermed tvinges løfteren i Intensification Uge 3 til at udføre **2 lige topsæt på 100 % vægt @ RPE 9,0** i stedet for 1 topsæt og 0 back-offs (i direkte modstrid med `BlockType.kt:51` og dialogteksten *"Your sets don't change"* i `log-post-session-advance-dark.png`).
- **Konkret løsningsforslag:**
  I `BlockWeekSync.kt:21-27` skal `slot.targetSets` på `BLOCK_DEFAULT`-øvelser forblive `1` (kun topsættet), mens antallet af back-offs alene styres af `block.backoffSetsForWeek(weekInBlock)`. Opdatér samtidig `ProgramBuilderAdvanceDialog.kt:69-74` til at vise den faktiske ændring i back-offs.

---

#### `LOGIC-005` · Præ-udfyldt RPE på back-off-sæt bruger logget topsæt-RPE, men straffes bagefter mod planlagt topsæt-RPE
- **Prioritet:** `P1` · **Kategori:** `LOGIC` · **Sikkerhed:** `Påvist`
- **Goldens:** `post-session-report-dark.png`, `post-session-next-direction-dark.png`
- **Kode & kaldsvej:** `WorkoutSessionLogic.kt:134-138` & `WorkoutSetUpdates.kt:57-61` (`calculatePreviewBackoffs(topRpe = set.rpe ?: strategy.targetRpe)`) vs. `AnalyticsCalculator.kt:98-106`, `AnalyticsRepository.kt:409-413` & `AiReportEngine.kt:78-82` (`ProgressionEngine.targetRpeForSet(strategy, topSetTargetRpe = exercise.targetRpe)`).
- **Observation, Problem & Brugerkonsekvens:**
  Hvis topsættets mål er RPE `8.0` (back-off-mål = `max(8.0 - 2.0, 7.0) = 7.0`), men løfteren logger topsættet til `RPE 9.5` eller `10.0`, præ-udfylder appen selv de auto-genererede back-off-sæt med `rpe = 7.5` eller `8.0`. Når passet afsluttes, måler `AnalyticsCalculator` og `AiReportEngine` disse back-off-sæt mod `targetRpeForSet(8.0) = 7.0` (tolerance `±0.5`) og dømmer dem som `"over"` plan i `PostSessionFlashScreen` (`"RPE vs plan"`), selvom løfteren blot beholdt den RPE, appen selv indsatte.
- **Konkret løsningsforslag:**
  Send `strategy.targetRpe` som `topRpe` til `ProgressionEngine.calculatePreviewBackoffs` i `WorkoutSessionLogic.kt:136` og `WorkoutSetUpdates.kt:59`.

---

#### `LOGIC-006` · Afslutning af pas (`incompleteSets`) og aktiv-øvelsesfokus (`firstUnfinishedClientId`) ignorerer auto-genererede back-off-sæt
- **Prioritet:** `P1` · **Kategori:** `LOGIC` / `UX` · **Sikkerhed:** `Påvist`
- **Goldens:** `post-session-finish-confirm-dark.png`, `workout-session-active-dark.png`
- **Kode & kaldsvej:** `WorkoutCalendarScreen.kt:482-504` (`incompleteSets = ...count { !it.isCompleted && !it.isAutoGenerated }`), `WorkoutSessionComponents.kt:40-43` (`firstUnfinishedClientId`) vs. `WorkoutSessionLogic.kt:177-180, 228-229` (`WorkoutPageState.allSetsLogged`).
- **Observation, Problem & Brugerkonsekvens:**
  `allSetsLogged` kræver, at alle sæt — inkl. `isAutoGenerated` back-offs — er logget. Men `firstUnfinishedClientId` og `incompleteSets` filtrerer `!it.isAutoGenerated` fra. Så snart løfteren logger Sæt 1 (topsættet) på en `BLOCK_DEFAULT`-øvelse, hopper aktiv-fokus videre til næste øvelse mens 2–3 back-off-sæt stadig mangler, og klik på `"Finish"` i topbaren efter sidste øvelses topsæt springer advarselsdialogen (`post-session-finish-confirm-dark.png`) over og lukker passet øjeblikkeligt.
- **Konkret løsningsforslag:**
  Fjern `&& !it.isAutoGenerated` i både `WorkoutSessionComponents.kt:42` og `WorkoutCalendarScreen.kt:488`.

---

#### `LOGIC-007` · Gem af Post-Workout Survey uden indtastet kropsvægt overskriver dagens eksisterende kropsvægt med `NULL`
- **Prioritet:** `P1` · **Kategori:** `LOGIC` / `UX` · **Sikkerhed:** `Påvist`
- **Goldens:** `post-session-survey-empty-dark.png`, `post-session-survey-selected-dark.png`
- **Kode & kaldsvej:** `PostSessionFlashScreen.kt:150-163, 219-227` (`savedAnswers = SurveyAnswers()`) → `WorkoutSessionFinish.kt:510-523` (`saveSurveyOnly`) → `WorkoutDao.kt:290-301` (`markWorkoutCompleteWithSurvey`).
- **Observation, Problem & Brugerkonsekvens:**
  Når et pas oprettes på en dag med eksisterende vejning, kopierer `LoggingRepository.createSessionFromTemplate:436` `bodyweightKg` ind på `PlannedWorkout`. Men `PostSessionFlashScreen` initialiserer `savedAnswers = SurveyAnswers()` (tom `bodyweight`) uden at læse `PlannedWorkout.bodyweightKg`. Når brugeren gemmer søvn/stress/RPE i survey-arket og lader det valgfrie kropsvægtsfelt stå tomt, kører `markWorkoutCompleteWithSurvey` `SET bodyweightKg = NULL` og **sletter dagens kropsvægtsmåling**.
- **Konkret løsningsforslag:**
  Brug `COALESCE(:bodyweightKg, bodyweightKg)` i `WorkoutDao.markWorkoutCompleteWithSurvey:294` og initialisér `savedAnswers` i `PostSessionFlashScreen` med eksisterende værdier fra `PlannedWorkout`.

---

#### `LOGIC-008` · `DoubleProgression` gemmer ikke `targetReps` på programmet, viser rep-stigning som `"Hold · Weight held"` og mangler RPE-gate
- **Prioritet:** `P1` · **Kategori:** `LOGIC` / `UX` · **Sikkerhed:** `Påvist`
- **Goldens:** `post-session-next-direction-dark.png`, `post-session-next-dp-regress-dark.png`
- **Kode & kaldsvej:** `ProgressionEngine.kt:242-277` (`calculateDoubleProgressionTarget`) → `WorkoutSessionFinish.kt:266-289, 339-371` (`evaluateExerciseProgression`, `updateSlotWeightsFromWorkout`) → `PostSessionFlashScreen.kt:692-706` (`NextSessionCard`).
- **Observation, Problem & Brugerkonsekvens:**
  1. `WorkoutSessionFinish.kt:364-371` skriver kun `targetWeight` tilbage til `exercise_slots`, aldrig `targetReps` — så rep-progression på `DoubleProgression` tabes, når programmet redigeres i Program Builder.
  2. `WorkoutSessionFinish.kt:280-286` sætter kun `SessionVerdict.PROGRESS` når `target.weight > anchor`, så en rep-stigning fra `9` til `10` reps ved uændret vægt vises som **`= Hold · Weight held`** i `NextSessionCard`.
  3. `calculateDoubleProgressionTarget` (`ProgressionEngine.kt:271`) øger reps med `+1` uden at tjekke RPE (selv ved RPE 10), og `failureStreak` er hardcoded til `0` (`WorkoutSessionFinish.kt:288`).
- **Konkret løsningsforslag:**
  Opdatér `targetReps` på `exercise_slots` ved `DoubleProgression`, tilføj `oldReps` på `ExerciseNextTarget` så rep-stigning vises som `PROGRESS` (`"9 → 10 reps"`), og hold reps uændret når `working.any { (it.rpe ?: strategy.targetRpe) > strategy.targetRpe }`.

---

#### `LOGIC-009` · `ExerciseSlotEditSheet` viser modstridende reps (`8` vs. `6`), ignorerer `DoubleProgression`, og `backoffPercentLine` viser forkert afrunding (`87.1` vs. `85 kg`)
- **Prioritet:** `P1` · **Kategori:** `LOGIC` / `UX` · **Sikkerhed:** `Påvist`
- **Goldens:** `program-builder-slot-edit-next-reps-dark.png`, `program-builder-edit-sheet-dark.png`, `program-builder-custom-progression-dark.png`, `program-builder-custom-progression-discard-dark.png`
- **Kode & kaldsvej:** `ProgramBuilderExerciseCard.kt:386-391, 439, 458, 514-516, 608-613` (`ExerciseSlotEditSheet`, `backoffPercentLine`), `CustomProgressionBottomSheet.kt:353`.
- **Observation, Problem & Brugerkonsekvens:**
  1. I `program-builder-slot-edit-next-reps-dark.png` viser `Sets`-cellen `1 × 8 + 2 back-off` og `Top set` viser `1 × 8 @8`, mens `Reps`-cellen lige under viser `6` og `Back-offs` viser `2 × 6 @7`! Og fordi linje `387` caster med `as? ProgressionStrategy.RpeAuto`, bliver `strategy = null` for `DoubleProgression` (den eneste strategi der faktisk ændrer `nextSessionReps`), så `nextSessionReps` og `What the log will show` skjules helt!
  2. `backoffPercentLine` (`ProgramBuilderExerciseCard.kt:608-613`) runder `102.5 * 0.85 = 87.125` ned med hardcoded `0.1f` (`87.1`) i stedet for `strategy.smallestIncrementKg` (`2.5f` → `85 kg`). I alle 4 goldens står der derfor `2 × 6 @7 · 85 kg` lige over den selvmodsigende forklaring `85% → 87.1, rounded down`.
- **Konkret løsningsforslag:**
  Lad `Sets`-cellen kun vise antal sæt, understøt `DoubleProgression` i `ExerciseSlotEditSheet`, og send `smallestIncrementKg` til `backoffPercentLine` (fx `"85% (87.1 kg) → 85 kg, rounded down"`).

---

#### `LOGIC-010` · Permanente falske filter-brøker (`X / Y exercises`) i `ExerciseLibraryScreen` + tabt tilføjelse ved `+ Create "<query>"` i `QuickExercisePickerSheet`
- **Prioritet:** `P1` · **Kategori:** `LOGIC` / `UI` · **Sikkerhed:** `Påvist`
- **Goldens:** `exercise-library-dark.png`, `exercise-library-large-font-dark.png`, `picker-dark.png`
- **Kode & kaldsvej:**
  - Del A: `ExerciseLibraryViewmodel.kt:314, 335-343, 400-403` → `ExerciseLibraryList.kt:283-295` (`MuscleGroupHeader`).
  - Del B: `WorkoutCalendarScreen.kt:944-964` (`onCreateExercise` i `QuickExercisePickerSheet`) → `WorkoutCalendarSheetState.kt:38-47`.
- **Observation, Problem & Brugerkonsekvens:**
  1. Når `filterMuscle == null`, grupperer `libraryGroup(null)` kun en øvelse under dens *første* primære muskel (og samler maskin-brands i 1 `VariantGroup`), mens `totalExerciseCountByMuscle` tæller øvelsen under *begge* primære muskler (og før `VariantGroup` i test-fixtures). Derfor viser sektionerne permanent `[X] / Y exercises` i blå accentfarve uden aktive filtre (`2 / 3 exercises · 2 brands` i `exercise-library-dark.png`).
  2. Når brugeren under et træningspas søger i `QuickExercisePickerSheet` og trykker `+ Create "<query>"`, nulstiller `WorkoutCalendarScreen.kt:944-946` `sheetState.exerciseTargetEpochDay = null` og `clearExerciseSheet()` før navigation til `EditExerciseScreen`. Når øvelsen gemmes, føjes den derfor **ikke** til dagens træning!
- **Konkret løsningsforslag:**
  Beregn `totalExerciseCountByMuscle` med samme grupperingsnøgle (`libraryGroup`) og `VariantGroup`-bundtning som `groupedExercises`, og bevar `exerciseTargetEpochDay` / `addingToWorkout` / `swappingPlannedExerciseId` ved `+ Create` fra `QuickExercisePickerSheet`.

---

#### `LOGIC-011` · Omdøbning af øvelsesnavn (`name`) på en øvelse med historik omskriver al historik uden advarsel — og Brand/Equipment-dialogen mangler Cancel
- **Prioritet:** `P1` · **Kategori:** `LOGIC` / `UX` · **Sikkerhed:** `Påvist`
- **Goldens:** `edit-exercise-dark.png`
- **Kode & kaldsvej:** `EditExerciseViewModel.kt:238-281` (`onSaveClick`, `confirmRename`, `saveAsNew`) → `EditExerciseScreen.kt:169-182` (`showBrandChangeDialog`).
- **Observation, Problem & Brugerkonsekvens:**
  1. `EditExerciseViewModel.kt:252-254` tjekker kun `brandChanged || equipmentChanged`, ikke `nameChanged`. Omdøber brugeren `"Bench Press"` (med 200 loggede sæt) til `"Dumbbell Fly"`, overskrives al tidligere træningshistorik og alle programmer lydløst uden tilbud om `"Save as new"`.
  2. Når `"Change brand/equipment?"`-dialogen (`EditExerciseScreen.kt:169-182`) vises, binder den `onDismiss` til `viewModel::saveAsNew` (`linje 179`). Begge knapper (`"Rename"` og `"Save as new"`) samt klik uden for dialogen gemmer i databasen og lukker skærmen — der findes ingen `"Cancel"`-handling!
- **Konkret løsningsforslag:**
  Tilføj `nameChanged` til historik-tjekket i `EditExerciseViewModel.kt:254`, og byg dialogen med 3 tydelige muligheder (`"Update existing"`, `"Save as new"` og `"Cancel"` / `dismissChangeDialog`).

---

#### `LOGIC-013` · Logning af kropsvægt på tom Progress-skærm opdaterer ikke skærmen, og valg af `"1Y"` ændrer aktuel kropsvægt til et månedsgennemsnit
- **Prioritet:** `P1` · **Kategori:** `LOGIC` / `UX` · **Sikkerhed:** `Påvist`
- **Goldens:** `progress-screen-empty-dark.png`, `progress-bodyweight-empty-dark.png`, `progress-screen-dark.png`
- **Kode & kaldsvej:** `ProgressScreen.kt:154-158, 180-231, 707` (`hasProgressData`, `WholeBodyStats`) → `AnalyticsViewModel.kt:195-238` → `RelativeStrength.kt:59-64, 106-114, 168-169`.
- **Observation, Problem & Brugerkonsekvens:**
  1. På tom Progress-skærm (`progress-screen-empty-dark.png`) vises `"Log bodyweight"`, men `hasProgressData` (`ProgressScreen.kt:154-158`) kræver `relativeStrength.hasData`, som i `RelativeStrength.kt:168` kræver `ratioSegments.isNotEmpty()` (styrkesæt på `_selectedExercise`). Desuden returnerer `AnalyticsViewModel.kt:206` en tom `RelativeStrengthTrend()` uden at læse `getBodyweightLogsFlow`, når `_selectedExercise == null`. Brugerens loggede kropsvægt vises derfor aldrig!
  2. Ved valg af `"1Y"` (`52` uger) aggregerer `RelativeStrength.kt:60, 106-114` vejninger til månedsgennemsnit i `weighInY`, som `WholeBodyStats` (`ProgressScreen.kt:707`) derefter viser som brugerens nuværende kropsvægt (`weighIns.lastOrNull()`).
- **Konkret løsningsforslag:**
  Udskil kropsvægt i et selvstændigt `BodyweightSummary` direkte fra `getBodyweightLogsFlow` (uafhængigt af `_selectedExercise` og uden månedsaggregering af seneste vægt), og lad `bodyweightSummary.hasData` indgå i `hasProgressData`.

---

#### `LOGIC-014` · `ExerciseDetailSheet` viser `"Last session"`-sæt i forkert rækkefølge (`reps ASC`), og `ActualRepPrCalculator` på `KeyLiftRow` vælger lav-rep-opvarmning over reelle PR-sæt
- **Prioritet:** `P1` · **Kategori:** `LOGIC` / `UX` · **Sikkerhed:** `Påvist`
- **Goldens:** `progress-exercise-detail-dark.png`, `progress-key-lift-pr-dark.png`
- **Kode & kaldsvej:**
  - Del A: `AnalyticsViewModel.kt:589-612` (`openExerciseDetail`) → `AnalyticsDao.kt:448-472` (`getRawPrSetsForExercises`: `ORDER BY s.reps ASC, s.weight DESC`) → `ExerciseDetail.kt:48-57` (`buildExerciseDetail`).
  - Del B: `AnalyticsViewModel.kt:305-350` (`setupKeyLiftsFlow`) → `ActualRepPrCalculator.kt:8-39` (`minOf { it.reps }`).
- **Observation, Problem & Brugerkonsekvens:**
  1. `Last session` i `ExerciseDetailSheet` henter sæt via `getRawPrSetsForExercises`, som sorterer efter `s.reps ASC, s.weight DESC` og slet ikke henter `s.setNumber`. Et pas med Sæt 1: `100×8`, Sæt 2: `100×8`, Sæt 3: `100×6` vises derfor bagvendt med Sæt 3 (`100×6`) øverst!
  2. På `KeyLiftRow` vælger `ActualRepPrCalculator.kt:23-24` det viste `topSet` ud fra **laveste rep-tal først (`minOf { it.reps }`)** blandt alle sæt `>= 40 %` af max vægt. Et let opvarmningssæt på `80 kg × 3 @ RPE 5` vinder derfor over et reelt topsæt på `120 kg × 5 @ RPE 9`, mens `PR`-badget og sparklinen på samme række styres af e1RM!
- **Konkret løsningsforslag:**
  Tilføj `s.setNumber` til `RawPrSetTuple` og sortér `Last session` efter `setNumber ASC`. Vælg `topSet` på `KeyLiftRow` ud fra det sæt i perioden, der har højest `e1RM`.

---

#### `LOGIC-015` · AI Import validerer `"Before"` mod dato-filtrerede eksport-workouts, ignorerer åbne pas ved `ADJUST_SETS`, og `AiReportEngine` indeholder forældet Analytics-forklaring
- **Prioritet:** `P1` · **Kategori:** `LOGIC` · **Sikkerhed:** `Påvist`
- **Goldens:** `ai-coach-studio-import-diff-dark.png`, `full-prompt-dark.png`, `ai-coach-studio-export-dark.png`
- **Kode & kaldsvej:** `AiExportViewModel.kt:238-248, 549-557, 699-701`, `AiExportDataLoader.kt:191-204`, `AiReportEngine.kt:139-141`.
- **Observation, Problem & Brugerkonsekvens:**
  1. `parseImportedText` (`AiExportViewModel.kt:549-557`) finder seneste pas pr. dag i `_uiState.value.workouts` (filtreret af eksport-fanens datovindue) i stedet for `loggingRepository.getLastCompletedExercisesForDay(day.id)`. Hvis en dag ligger uden for eksportvinduet, viser diff-kortet det oprindelige `slot.targetWeight` som `"Before"` i stedet for brugerens reelle `nextSessionTargetWeight`.
  2. `applySelectedActions` (`AiExportViewModel.kt:699-701`) opdaterer ikke åbne `PlannedExercise`-rækker ved `AdjustSets` (modsat `AdjustTarget` og `SwapExercise`).
  3. `AiReportEngine.kt:139-141` skriver i prompten, at Analytics-skærmen sammenligner perioden med den *forrige* periode — hvilket ikke længere passer med `AnalyticsViewModel.kt:73`.
  4. I `loadInitialData` (`AiExportViewModel.kt:238-248`) kaldes `dataLoader.load()` *før* `getPinnedKeyLiftIds()`, så ubrugte Key Lifts i perioden vises som `"Exercise 5 · no data"` ved første åbning.
- **Konkret løsningsforslag:**
  Brug `fetchLatestExercisesByDay` i `parseImportedText`, opdatér åbne `PlannedExercise.targetSets` ved `AdjustSets`, ret prompt-noten i `AiReportEngine.kt:139-141`, og læs `getPinnedKeyLiftIds()` inde i `AiExportDataLoader.load`.

---

#### `UI-002` · Back-off-etiket i `UnifiedSetRow` klipper `"%"` ved `1.0x` (`"set 2 · 85"`) og knækker `"Back-off"` midt i stavelsen (`"Back-o"` / `"ff"`) ved `1.3x` og `2.0x`
- **Prioritet:** `P1` · **Kategori:** `UI` / `A11Y` · **Sikkerhed:** `Påvist`
- **Goldens:** `workout-set-row-backoff-dark.png`, `workout-set-row-backoff-large-font-dark.png`, `workout-set-row-backoff-2x-dark.png`
- **Kode & kaldsvej:** `WorkoutSetRowComponents.kt:76, 83, 202, 217-243` (`SetLabelColumnWidth = 72.dp`, `SetGridGap = 8.dp`, `NextSetMarkerDot = 6.dp + 4.dp`).
- **Observation, Problem & Brugerkonsekvens:**
  Efter `8.dp` startpadding og `10.dp` prik-kolonne er der kun **`54.dp`** bredde tilbage i venstre kolonne:
  - Ved `1.0x` (`workout-set-row-backoff-dark.png`) er `wrapSetLabel == false` og `subtitleAutoSize == null`, så `"set 2 · 85 %"` klippes hårdt til **`"set 2 · 85"`** (`%`-tegnet mangler!).
  - Ved `1.3x` og `2.0x` sættes `maxLines = 2, softWrap = true` på `setRole.title`, hvilket får Compose til at ombryde `"Back-off"` midt i ordet som **`"Back-o"` / `"ff"`** fremfor at krympe teksten med `TextAutoSize`.
- **Konkret løsningsforslag:**
  Sæt `maxLines = 1, softWrap = false` på `setRole.title` og aktivér `TextAutoSize` med `ironLogScaleIndependentFloor(9f, ...)` ved **alle** `fontScale` (også `1.0f`), samt forkort undertitlen til `"#2 · 85%"`.

---

#### `UI-003` · Aktiv vægtcelle (`SwipeAdjustCell`) har `0dp` vandret padding og ingen `TextAutoSize` — `"150"` ligger `1px` (`0.36dp`) fra den blå fokusramme
- **Prioritet:** `P1` · **Kategori:** `UI` · **Sikkerhed:** `Påvist`
- **Goldens:** `numpad-fit-640-dark.png`, `numpad-fit-640-warning-dark.png`, `numpad-fit-873-dark.png`, `workout-session-editing-dark.png`
- **Kode & kaldsvej:** `WorkoutSetRowComponents.kt:252-265, 444-456, 540-548` (`SwipeAdjustCell` med `IronLogHeroValue` `24.sp`, `wght 800`, `wdth 118` og `2.dp` `primary`-kant).
- **Observation, Problem & Brugerkonsekvens (Målt med `uimeasure.py`):**
  I `numpad-fit-640-dark.png` (`w360dp`, `1.3x`, `y = 340..360`) ligger den 2dp blå ramme på `x = 308..313` og `x = 434..439`, mens de hvide pixels i `"150"` spænder over `x = 319..433` — kun **`1px` (`0.36dp`)** fra højre ramme! Enhver 5-tegns kommatalsvægt (`"102.5"`, `"142.5"`) kolliderer med og klipper gennem rammen.
- **Konkret løsningsforslag:**
  Tilføj `.padding(horizontal = 4.dp)` og `autoSize = TextAutoSize.StepBased(minFontSize = ironLogScaleIndependentFloor(14f, visual.style.fontSize), maxFontSize = visual.style.fontSize)` på `Text` i `SwipeAdjustCell` (`WorkoutSetRowComponents.kt:540`).

---

#### `UI-004` · `MuscleTargetEditorSheet` klipper samtlige undertitler ved `1.0x`, `1.3x` og `1.5x` og knækker `"Shoulders"` midt i ordet
- **Prioritet:** `P1` · **Kategori:** `UI` / `A11Y` · **Sikkerhed:** `Påvist`
- **Goldens:** `muscle-target-20-large-font-dark.png`, `muscle-target-title-subtitle-1-3-dark.png`, `configure-volume-footer-dark.png`
- **Kode & kaldsvej:** `VolumeCockpitScreen.kt:275` → `MuscleTargetEditorSheet.kt:92-193, 226-303` (`MuscleTargetRow`).
- **Observation, Problem & Brugerkonsekvens (Målt med `uimeasure.py`):**
  I `MuscleTargetRow` (`MuscleTargetEditorSheet.kt:233-302`) ligger `Switch` (`48dp` + `12dp` spacer) + tekstkolonne (`weight(1f)`) + `8dp` spacer + stepper (`48dp` + `32dp` + `48dp`) på én enkelt horisontal række. Ved `1.5x` (`muscle-target-20-large-font-dark.png`) får tekstkolonnen kun **`96.7dp` (`266px`, `x = 253..518`)**: `"Shoulders"` knækker til **`"Shoulder"` / `"s"`**, og samtlige undertitler mister rotationsmålet (`"20 sets/week · ta..."`). Selv ved `1.3x` (`muscle-target-title-subtitle-1-3-dark.png`) og `1.0x` (`configure-volume-footer-dark.png`) klippes alle undertitler (`"...per rotati..."`).
- **Konkret løsningsforslag:**
  Del `MuscleTargetRow` i en 2-linjers `Column`: øverste række med `Switch` + muskelnavn (`maxLines = 1`) + stepper; nederste linje med undertitlen (`"20 sets/week · target 24 per rotation"`) i fuld kortbredde.

---

#### `UI-005` · `DayTabsRow` fastlåser `+ Add day` uden for scroll-rækken og klemmer dag-faner ned til `10.5dp`
- **Prioritet:** `P1` · **Kategori:** `UI` / `UX` · **Sikkerhed:** `Påvist`
- **Goldens:** `program-builder-dark.png`, `program-builder-day-tabs-large-font-dark.png`, `program-builder-header-large-font-dark.png`
- **Kode & kaldsvej:** `ProgramBuilderScreen.kt:447` → `ProgramBuilderDayTabs.kt:110-198` (`DayTabsRow`).
- **Observation, Problem & Brugerkonsekvens (Målt med `uimeasure.py`):**
  `AddDayTab` (`98.5dp` ved `1.0x`, `138.2dp` ved `2.0x`) + `⋮` (`48.0dp`) ligger fastlåst til højre uden for `Row(Modifier.horizontalScroll(scrollState))`. I `program-builder-dark.png` (`1.0x`) klippes fane 2 efter `"Uppe"`, og i `program-builder-day-tabs-large-font-dark.png` (`1.3x`), hvor **fane 2 er den valgte fane**, ses fane 2 kun som en **`10.5dp` (`29px`, `x = 521..549`)** tom flig uden ét eneste synligt bogstav!
- **Konkret løsningsforslag:**
  Flyt `AddDayTab` (`ProgramBuilderDayTabs.kt:186`) ind som sidste element *inde* i den horisontalt scrollbare `Row`, og tilføj `LaunchedEffect(selectedDayId)` auto-scroll.

---

#### `UI-006` · `ExerciseGridCard` lader `presetLabel` (`"Block sync"`) stjæle ~45 % af kortbredden ved `2.0x`, så `"140 kg × 5 @ 8"` klippes til `"140 kg × 5 ..."`
- **Prioritet:** `P1` · **Kategori:** `UI` / `A11Y` · **Sikkerhed:** `Påvist`
- **Goldens:** `shell-today-2x-dark.png`, `shell-today-2x-light.png`
- **Kode & kaldsvej:** `WorkoutSessionScreen.kt:270` → `ExerciseGridCard.kt:241-383`.
- **Observation, Problem & Brugerkonsekvens:**
  I `ExerciseGridCard.kt:368-374` ligger `presetLabel` (`"Block sync"`) som et uvægtet tekst-barn i den ydre `Row` ved siden af `MoreVert` (`48dp`). Ved `2.0x` tager højre side `~205dp` i hele kortets højde, så venstre `Column(Modifier.weight(1f))` kun får `~155dp`: `"Barbell"` klippes til **`"B..."`**, og selve træningsmålet `"140 kg × 5 @ 8"` (`maxLines = 1`) klippes til **`"140 kg × 5 ..."`** (RPE `@ 8` forsvinder!).
- **Konkret løsningsforslag:**
  Flyt `presetLabel` ind i venstre `Column` og giv `rx` (`ExerciseGridCard.kt:306`) `maxLines = 2`.

---

#### `UI-007` · `BottomNavBar` har `containerColor = Color.Transparent` (kolliderer med indhold i `shell-progress-2x-dark.png`), og TopBars mangler `statusBarsPadding()`
- **Prioritet:** `P1` · **Kategori:** `UI` / `Test` · **Sikkerhed:** `Påvist`
- **Goldens:** `shell-progress-2x-dark.png`, `shell-progress-inset80-dark.png`, `nav-topbar-dark.png`
- **Kode & kaldsvej:** `IronLogScaffold.kt:319, 557-569`, `CompactIndustrialTopBar.kt:35-81`, `IronLogScreenHeader.kt:37-69`, `MainActivity.kt:35`, `ShellInsetScreenshotTest.kt:212-218`.
- **Observation, Problem & Brugerkonsekvens:**
  1. `BottomNavBar` (`IronLogScaffold.kt:567`) hårdkoder `containerColor = Color.Transparent`. I `shell-progress-2x-dark.png` (`y = 2180..2399`) tegnes `Hard sets`-kortet (`"412"`, `"RPE ≥ 7 or unrated"`) direkte oven i bundbarens ikoner og labels!
  2. `MainActivity.kt:35` aktiverer `enableEdgeToEdge()`, og `IronLogScaffold.kt:319` sætter `contentWindowInsets = WindowInsets(0, 0, 0, 0)`, men hverken `CompactIndustrialTopBar` eller `IronLogRootHeader` tilføjer `Modifier.statusBarsPadding()`.
- **Konkret løsningsforslag:**
  Giv `BottomNavBar` `MaterialTheme.colorScheme.surface` som default `containerColor` når `hazeEffect` ikke er aktiv, og tilføj `Modifier.statusBarsPadding()` i `CompactIndustrialTopBar.kt:38` og `IronLogScreenHeader.kt:37`.

---

#### `UI-008` · Batch Selection kolliderer `IronLogSelectableRow` (`16dp` radius) indeni `GroupedCardItem` med gennemgående `HorizontalDivider` og tekst-ryk
- **Prioritet:** `P1` · **Kategori:** `UI` / `DS` · **Sikkerhed:** `Påvist`
- **Goldens:** `exercise-library-batch-selection-dark.png`
- **Kode & kaldsvej:** `ExerciseLibraryList.kt:64-68, 172-180` → `GroupedCardItem.kt:67-83` → `IronLogRows.kt:318-360`.
- **Observation, Problem & Brugerkonsekvens (Målt med `uimeasure.py`):**
  I `selectionMode` pakkes `IronLogSelectableRow` (`RoundedCornerShape(16.dp)`, `SelectedOutline` `#4C9AFF` + `SelectedFill` `#111F33`, målt til `x = 55..1025`) indeni `GroupedCardItem` (`x = 44..1036`), som tegner en lige `HorizontalDivider` (`y = 792..794`) tværs gennem mellemrummet mellem de runde hjørner, skifter font-vægt fra `650` til `500` og flytter venstre tekstkant med `18.1dp`.
- **Konkret løsningsforslag:**
  Behold `IronLogRow` i `GroupedCardItem` under `selectionMode` (med `SelectedFill` på selve række-fladen uden indre `16.dp` afrundet boks og med uændret `RowTitle` `FontWeight(650)`).

---

#### `UX-001` · `CustomNumpad` + `RestTimerBar` er begge synlige samtidigt under aktiv logning og efterlader kun `125dp` (`1.3x`) / `53dp` (`2.0x`) på `640dp`-skærm
- **Prioritet:** `P1` · **Kategori:** `UX` / `UI` · **Sikkerhed:** `Påvist`
- **Goldens:** `numpad-fit-640-dark.png`, `numpad-fit-640-warning-dark.png`, `k1-resttimer-dark.png`
- **Kode & kaldsvej:** `IronLogScaffold.kt:169, 324-335, 432-434`, `WorkoutCalendarScreen.kt:568-649`, `WorkoutSessionScreen.kt:159-168`.
- **Observation, Problem & Brugerkonsekvens:**
  Når `CustomNumpad` (`344dp`, eller `399–424dp` med vægt-advarsel) åbnes mens hviletimeren kører, skjules `FinishWorkoutBar` (`IronLogScaffold.kt:433`), men `RestTimerBar` (`56–75dp`) forbliver synlig i bunden. På en `640dp` skærm efterlader det kun **`125dp` (19.5 %)** ved `1.3x` med advarsel og **`53dp` (8.3 %)** ved `2.0x` med advarsel.
- **Konkret løsningsforslag:**
  Sæt `timerBarVisible = timerState.isRunning && !isNumpadOpen` i `IronLogScaffold.kt` og vis en kompakt nedtællings-chip i `CompactIndustrialTopBar` eller `NumpadEchoStrip`, mens numpad'en er åben.

---

#### `UX-002` · Vertikal pladskrise på `AI Coach Studio` (`PromptExportBar` + `TopBar` optager 46 % af `873dp` og 63 % af `640dp` ved `2.0x`)
- **Prioritet:** `P1` · **Kategori:** `UX` / `UI` · **Sikkerhed:** `Påvist`
- **Goldens:** `shell-ai-export-2x-dark.png`, `ai-coach-studio-export-large-font-dark.png`
- **Kode & kaldsvej:** `AiExportScreen.kt:290-342, 523-618` (`PromptExportBar`).
- **Observation, Problem & Brugerkonsekvens (Målt med `uimeasure.py`):**
  I `shell-ai-export-2x-dark.png` optager `topBar` `430px = 156.4dp` (`y = 0..429`) og den 3-rækkers sticky `PromptExportBar` `680px = 247.3dp` (`y = 1720..2399`) — i alt **`403.7dp`** (`63.1 %` af en `640dp`-skærm; `74.8 %` hvis `RestTimerBar` kører!).
- **Konkret løsningsforslag:**
  Reducer `PromptExportBar` til én fast knaprække (`72–80dp`) og flyt `statusLabel`, `View full prompt` og `CSV`/`Open in…` ind i selve `LazyColumn`.

---

#### `UX-006` · Numpad-redigering fra `ExerciseSlotEditSheet` lukker arket permanent og sender `Next` i en `Block sync`-blindgyde
- **Prioritet:** `P1` · **Kategori:** `UX` / `LOGIC` · **Sikkerhed:** `Påvist`
- **Goldens:** `program-builder-edit-sheet-dark.png`, `program-builder-dark.png`
- **Kode & kaldsvej:** `ProgramBuilderExerciseCard.kt:226-229` → `ProgramBuilderScreen.kt:496-511, 661-681` → `ProgramBuilderNumpad.kt:157-184` (`onNumpadNext`).
- **Observation, Problem & Brugerkonsekvens:**
  1. Tap på `kg` i `ExerciseSlotEditSheet` lukker arket (`showEditSheet = false` uden `returnToEdit`), så brugeren taster på `CustomNumpad` uden at kunne se cellerne i arket, og `Done` genåbner ikke arket.
  2. Tryk på `Next` fra `kg`-feltet på en `Block sync`-øvelse forsøger at åbne `SlotField.RPE`, hvilket i `ProgramBuilderScreen.kt:497-504` lukker numpad'en og åbner `AlertDialog`: `"Use a custom RPE? The exercise stops following the block's RPE."`.
- **Konkret løsningsforslag:**
  Spring `SlotField.RPE` over i `onNumpadNext()` når `slot.progressionPreset == ProgressionPreset.BLOCK_DEFAULT` (præcis som låste `SETS` springes over på linje `161`), og genåbn `ExerciseSlotEditSheet` efter `Done`.

---

#### `UX-010` · Frisk installation seeder 7 programmer som `isActive = false` — brugeren lander på `"No workout yet"` og sendes i en tom Program Builder
- **Prioritet:** `P1` · **Kategori:** `UX` / `LOGIC` · **Sikkerhed:** `Påvist`
- **Goldens:** `workout-calendar-no-program-dark.png`, `program-list-empty-dark.png`
- **Kode & kaldsvej:** `DataSeeder.kt:18-29` → `ProgramSeedData.kt:49, 200, 240, 292, 329, 356, 388` (`isActive = false`) → `WorkoutCalendarComponents.kt:95-136` (`EmptyDayCard`) → `TrainingProgramNavHost.kt:79-81`.
- **Observation, Problem & Brugerkonsekvens:**
  Ved første opstart ligger der 7 komplette programmer i databasen, men fordi ingen er aktive, viser Today `"No workout yet"` med primær-CTA `"Create a program"` (der åbner en 100 % tom `ProgramOverview(-1L)` fra nul i stedet for Program-fanen med de 7 færdige programmer) samt `"Copy from history"` (som åbner et tomt sheet når historik = 0), mens `"Import template"` er skjult når `!hasProgram`.
- **Konkret løsningsforslag:**
  Lad primær-CTA på `EmptyDayCard` åbne `Screen.ProgramList` (`"Choose a program"`), når der findes programmer i DB, vis `"Import template"` uanset `hasProgram`, og skjul `"Copy from history"` når der er 0 afsluttede pas.

---

#### `DS-001` · `RestTimerBar` bruger `primaryContainer` (`#0E2A4A`) på `surfaceContainerHigh` (`#262B33`) med `1.02:1` fladekontrast og asymmetrisk radius
- **Prioritet:** `P1` · **Kategori:** `DS` / `UI` · **Sikkerhed:** `Påvist`
- **Goldens:** `k1-resttimer-dark.png`, `log-rest-timer-presets-dark.png`
- **Kode & kaldsvej:** `ScaffoldBars.kt:94, 129-135, 200-286`, `IronLogButtons.kt:59-64`.
- **Observation, Problem & Brugerkonsekvens (Målt med `uimeasure.py`):**
  1. Både de 3 knapper (`3:00 ▾`, `+30`, `Skip`) og det uudfyldte spor i `RestTimerProgress` bruger `primaryContainer` (`#0E2A4A`) direkte oven på `RestTimerBar` (`#262B33`), hvilket giver **`1.02:1`** kontrast i mørkt tema (`1.04:1` i lyst tema) — både knapflader og progress-track går i ét med bjælken!
  2. `timerActionShape` (`ScaffoldBars.kt:205-218`) giver venstre knap `12.dp` yder-radius (`ActionShape`) og højre knap `32.dp` yder-radius (`TimerBarShape`).
- **Konkret løsningsforslag:**
  Brug `surfaceContainerHighest` (`#30363F`) eller `1.dp ControlBorder` på knapperne og `outlineVariant` (`#3A404A`) som `trackColor` på `RestTimerProgress`, og giv knapgruppen symmetriske yder-radier (`PillShape`).

---

#### `DS-002` · `IronLogConfirmDialog` og `IronLogSheetFooter` ruter `"Cancel"` gennem `IronLogSecondaryButton` (`1.02:1`–`1.13:1`) og blander to røde fejlfarver
- **Prioritet:** `P1` · **Kategori:** `DS` / `UI` · **Sikkerhed:** `Påvist`
- **Goldens:** `sl-confirm-dialog-dark.png`, `edit-exercise-delete-dialog-dark.png`, `edit-exercise-discard-dialog-dark.png`, `sl-sheet-dark.png`, `exercise-notes-dark.png`
- **Kode & kaldsvej:** `IronLogConfirmDialog.kt:31, 77-99`, `IronLogButtons.kt:135, 209-219`.
- **Observation, Problem & Brugerkonsekvens (Målt med `uimeasure.py`):**
  1. `IronLogButtons.kt:135` dokumenterer: *"Third tier for Cancel/Close; never route dismissals through the secondary tier."* Alligevel bruger både `IronLogConfirmDialog` og `IronLogSheetFooter` `IronLogSecondaryButton` (`#0E2A4A`) til `"Cancel"`, hvilket giver **`1.02:1`** fladekontrast mod dialogen (`#262B33`) og **`1.13:1`** mod arket (`#1C2026`), samt blå tekst (`#BFDCFF`) på en afbrydelsesknap.
  2. I `edit-exercise-delete-dialog-dark.png` bruger `DialogIcon` `errorContainer` (`#93000A`, `1.52:1` mod `#262B33`) med pink ikon (`#FFDAD6`), mens `"Delete"`-knappen bruger koralrød `DestructiveFill` (`#EF5350`) med mørk tekst (`#1C2026`).
- **Konkret løsningsforslag:**
  Brug `IronLogTertiaryButton` (med `ControlBorderStroke`) til `dismissButton` i `IronLogConfirmDialog` og `secondaryText` i `IronLogSheetFooter`, og harmonisér `DialogIcon` ved `destructive = true` med `DestructiveFill`.

---

#### `DS-006` · Næste-sæt-markøren (`NextSetMarkerDot`) mangler i standard-tilstanden og afviger fra `DESIGN.md` §Grundregler #4
- **Prioritet:** `P1` · **Kategori:** `DS` / `UI` · **Sikkerhed:** `Påvist`
- **Goldens:** `workout-calendar-dark.png`, `workout-session-active-dark.png`, `workout-set-row-dark.png`, `numpad-fit-640-dark.png`
- **Kode & kaldsvej:** `ExerciseGridCard.kt:337-339`, `WorkoutSetRowComponents.kt:80, 113-125`, `DESIGN.md:286`.
- **Observation, Problem & Brugerkonsekvens:**
  1. `ExerciseGridCard.kt:337` sætter kun `isNextSet = true` når `activeFocusTarget != null`. Når intet felt er aktivt (`activeFocusTarget == null`), vises **ingen** næste-sæt-markør på Sæt 2 i `workout-session-active-dark.png` og `workout-calendar-dark.png`, i strid med `DESIGN.md:286` (*"markeringen består uden åbent input"*).
  2. Prikken måler `6.dp` (`17px`) med neutralt `onSurface` sætnummer i stedet for `3.dp` og `primary` sætnummer (`DESIGN.md:286`).
- **Konkret løsningsforslag:**
  Lad `isNextSet` i `ExerciseGridCard.kt:337` falde tilbage til `firstUnfinishedSet?.id == set.id` når `activeFocusTarget == null`, og synkronisér `WorkoutSetRowComponents.kt:80, 114` med `DESIGN.md:286`.

---

#### `UX-003` · Hård vertikal afklipning af kort ved bundbaren på `PostSessionFlashScreen` uden `scrollAwareFadeEdgesVertical`
- **Prioritet:** `P2` · **Kategori:** `UX` / `UI` · **Sikkerhed:** `Påvist`
- **Goldens:** `post-session-report-dark.png`, `post-session-next-direction-dark.png`, `post-session-next-dark.png`, `post-session-next-dp-regress-dark.png`, `post-session-next-regress-dark.png`
- **Kode & kaldsvej:** `PostSessionFlashScreen.kt:304-315`.
- **Observation, Problem & Brugerkonsekvens (Målt med `uimeasure.py`):**
  Scroll-kolonnen i `PostSessionFlashScreen.kt:304-315` mangler `.scrollAwareFadeEdgesVertical(scrollState)`. I `post-session-report-dark.png` klippes `Periodization`-kortet brat ved `y = 2014`, i `post-session-next-direction-dark.png` klippes `Records`-kortet midt over ved `y = 2014`, og i `post-session-next-dark.png` slutter `Records` `9.1dp` over bundbaren, så både `Session metrics` (survey) og `Periodization` ligger 100 % skjult under folden uden visuel indikation.
- **Konkret løsningsforslag:**
  Tilføj `.scrollAwareFadeEdgesVertical(scrollState)` i `PostSessionFlashScreen.kt:306` og løft `SurveyReportRow` / uge-status så brugeren ser dem over folden.

---

#### `UX-004` · Bekræftelsesdialoger ved slet/swap af øvelse under aktiv træning bryder `DESIGN.md` §Grundregler #1
- **Prioritet:** `P2` · **Kategori:** `UX` / `DS` · **Sikkerhed:** `Påvist`
- **Goldens:** `log-delete-exercise-dark.png`
- **Kode & kaldsvej:** `ExerciseGridCard.kt:195-215, 434, 469`, `WorkoutSessionExercises.kt:340-483`, `DESIGN.md:283`.
- **Observation, Problem & Brugerkonsekvens:**
  Både `confirmSwapFromLibrary` og `deleteExercise` i `WorkoutSessionExercises.kt` gemmer *allerede* fuld undo-state og viser en `"Undo"`-snackbar. Alligevel åbner `ExerciseGridCard.kt` en modal `AlertDialog` før slet/swap, i direkte modstrid med `DESIGN.md:283` (*"Fortryd frem for bekræft: ingen dialog under træning"*).
- **Konkret løsningsforslag:**
  Fjern `showDeleteExerciseDialog` og `showSwapDialog` i `ExerciseGridCard.kt` og kald `onDeleteExercise()` / `onSwap()` direkte.

---

#### `UX-005` · Låst uge-avancering ved oversprunget pas i `PostSessionFlashScreen` + skjult `CoachCta` på tom `ProgressScreen`
- **Prioritet:** `P2` · **Kategori:** `UX` / `LOGIC` · **Sikkerhed:** `Påvist`
- **Goldens:** `post-session-report-dark.png`, `progress-screen-empty-dark.png`
- **Kode & kaldsvej:** `PostSessionFlashScreen.kt:182-183, 545-583`, `ProgressScreen.kt:180-231, 298-303`.
- **Observation, Problem & Brugerkonsekvens:**
  1. Knappen `"Advance to <block> week <N>"` vises kun når `effectiveDone >= weekSessionsTotal`. Springer løfteren 1 af ugens pas over, vises kun den ikke-klikbare tekstboks `"Session 1 of 5 this week"`, så ugen ikke kan avanceres fra post-session-skærmen.
  2. På `ProgressScreen` skjules `"Ask the coach..."` (`CoachCta`) helt, når den valgte periode er tom (`hasProgressData == false`), hvilket blokerer indgangen til AI Import / andre eksportperioder fra fanen.
- **Konkret løsningsforslag:**
  Tilføj en sekundær `"Advance week early"`-handling i `PostSessionFlashScreen.kt:564-582`, og vis `CoachCta` på `ProgressScreen` selv når den valgte periode er tom.

---

#### `UX-007` · `ProgramPeriodizationSheet` tegner ikke-klikbare blok-chips i `PeriodizationBand` og kræver ekstra klik til dubleret `BlockEditor`
- **Prioritet:** `P2` · **Kategori:** `UX` · **Sikkerhed:** `Påvist`
- **Goldens:** `program-builder-periodization-follows-block-dark.png`, `redesign-periodization-sheet-dark.png`, `program-builder-periodization-edit-dark.png`
- **Kode & kaldsvej:** `ProgramBuilderSheets.kt:530-898` (`ProgramPeriodizationSheet`, `PeriodizationBand` `:704-752`, `BlockEditor` `:755-822`).
- **Observation, Problem & Brugerkonsekvens:**
  `PeriodizationBand` tegner de 4 blokke (`[✓ Accum.] [Intens.] [Peak] [Deload]`) som `40.dp` chips med `secondaryContainer` + flueben og `1.dp outline`, men uden `onClick`. Brugeren må trykke `"Change block or week…"` i bunden for at åbne `BlockEditor`, der tegner de selvsamme 4 blokke igen.
- **Konkret løsningsforslag:**
  Fjern `editing`-flaget og `"Change block or week…"`-knappen, og gør `PeriodizationBand` samt uge-chipsene direkte klikbare i ét samlet ark.

---

#### `UX-008` · `Double progression` skjules under `"Custom…"` uden navn i `ProgressionStrategySheet` og kan ikke vælges fra UI
- **Prioritet:** `P2` · **Kategori:** `UX` / `LOGIC` · **Sikkerhed:** `Påvist`
- **Goldens:** `progression-pair-360-dark.png`, `redesign-progression-sheet-dark.png`
- **Kode & kaldsvej:** `ProgramBuilderSheets.kt:241-294, 392-444`.
- **Observation, Problem & Brugerkonsekvens:**
  `ProgressionStrategySheet` viser kun `Block sync`, `Straight sets`, `No progression` og `Custom…`. Når en øvelse har `DOUBLE_PROGRESSION`, markeres `"Custom…"` som valgt, og et tap på `"Custom…"` åbner `CustomProgressionBottomSheet` (som kun gemmer `RpeAuto`!), så brugeren aldrig kan vælge `DOUBLE_PROGRESSION` i UI.
- **Konkret løsningsforslag:**
  Tilføj en eksplicit `IronLogSelectableRow` for `"Double progression"` i `ProgressionStrategySheet`.

---

#### `UX-009` · `VolumeCockpit` fejl-tilstand (`hasError`) mangler `Retry`-knap og viser samtidig falske fallback-KPI'er (`12 / 9 sets`, `11 of 11 muscles`)
- **Prioritet:** `P2` · **Kategori:** `UX` / `LOGIC` · **Sikkerhed:** `Påvist`
- **Goldens:** `volume-cockpit-load-error-dark.png`
- **Kode & kaldsvej:** `VolumeCockpitViewModel.kt:143-150, 183-212` → `VolumeCockpitScreen.kt:223-235, 472-479` (`ErrorCard`).
- **Observation, Problem & Brugerkonsekvens:**
  Når `getAllTargetsFlow()` fejler, viser `ErrorCard` `"Failed to load volume targets — Check storage and retry"` uden nogen `Retry`-knap, mens `KpiDashboard` og `RestDaysCard` bruger hardcodede defaults og viser `"Planned / target: 12 / 9 sets"`, `"vs target +3"` og `"Baselines: 11 of 11 muscles"`.
- **Konkret løsningsforslag:**
  Vis `"—"` i `KpiDashboard` når `state.hasError == true`, og tilføj en `onRetry`-knap på `ErrorCard`.

---

#### `UX-011` · Små UX/UI-brister i Område D & E: nøgen `TextButton("Add (2)")` i topbar, kryptisk `"Chest"` undertitel ved `no-match`, redundant filter-sheet og aktive `PeriodChips` på tom `ProgressScreen`
- **Prioritet:** `P3` · **Kategori:** `UX` / `UI` · **Sikkerhed:** `Påvist`
- **Goldens:** `exercise-library-batch-selection-dark.png`, `exercise-library-no-match-dark.png`, `progress-screen-empty-dark.png`
- **Kode & kaldsvej:** `ExerciseLibraryScreen.kt:227-238, 476-494, 535-545`, `ExerciseLibraryViewmodel.kt:183-189`, `ProgressScreen.kt:180-231`.
- **Observation, Problem & Brugerkonsekvens:**
  1. I `ExerciseLibraryScreen` (`selectionMode`) er primærhandlingen `"Add (2)"` en nøgen `TextButton` øverst til højre (`44.7dp × 13.1dp` tekst) i stedet for en bund-CTA i tommelfingerzonen (som i `QuickExercisePickerSheet.kt:200-217`).
  2. Ved 0 søgetræffere viser `exercise-library-no-match-dark.png` kun `"Chest"` som undertitel uden `"Filtered by "`.
  3. `showMuscleFilterSheet` (`ExerciseLibraryScreen.kt:476-494`) og `startSelectionWithItem` (`ExerciseLibraryViewmodel.kt:183-189`) er overflødig/død kode, og `PeriodChips` på `progress-screen-empty-dark.png` kan klikkes uden effekt når `hasHistory == false`.
- **Konkret løsningsforslag:**
  Flyt `"Add N exercises"` ned i en sticky bundbar i `selectionMode`, præfiks `activeFilterSummary` med `"Filtered by "`, slet den døde kode, og skjul/deaktiver `PeriodChips` når `!uiState.hasHistory`.

---

#### `UI-009` · `picker-only-replaced-dark.png`: `1px` (`0.36dp`) afstand mellem tom-tekst og `"Show all muscles"`-knap
- **Prioritet:** `P2` · **Kategori:** `UI` · **Sikkerhed:** `Påvist`
- **Goldens:** `picker-only-replaced-dark.png`
- **Kode & kaldsvej:** `QuickExercisePickerSheet.kt:348-385`.
- **Observation, Problem & Brugerkonsekvens (Målt med `uimeasure.py`):**
  `Column` i `QuickExercisePickerSheet.kt:348` har ingen `Arrangement.spacedBy(...)` eller `Spacer`. Underkanten af `"p"` i `"group"` slutter ved `y = 1266`, og overkanten af knappen `"Show all muscles"` starter ved `y = 1268` — et mellemrum på **`1px` (`0.36dp`)**!
- **Konkret løsningsforslag:**
  Tilføj `verticalArrangement = Arrangement.spacedBy(12.dp)` på `Column` i `QuickExercisePickerSheet.kt:348`.

---

#### `UI-010` · `TrainingProgramListScreen` centrerer `✓ Active`-pillen mod hele tekstkolonnen og klipper programnavnet til `"Upper/Lower B..."`
- **Prioritet:** `P2` · **Kategori:** `UI` / `A11Y` · **Sikkerhed:** `Påvist`
- **Goldens:** `program-list-populated-large-font-dark.png`, `program-list-status-pills-large-font-dark.png`
- **Kode & kaldsvej:** `TrainingProgramListScreen.kt:458-503` (`ProgramCardHeaderRow`).
- **Observation, Problem & Brugerkonsekvens (Målt med `uimeasure.py`):**
  Fordi `✓ Active`-pillen (`113.1dp` ved `2.0x`) + `⋮` (`48.0dp`) ligger i en ydre `Row(verticalAlignment = Alignment.CenterVertically)` ud for hele venstre `Column`, klemmes alle 4 tekstlinjer ned på **`163.3dp` (`449px`)** ved `2.0x` (`192.0dp` ved `1.3x`), så `"Upper/Lower Bench Specialization"` klippes til **`"Upper/Lower B..."`**.
- **Konkret løsningsforslag:**
  Placér `ProgramStatusPill` over titlen i venstre kolonne (eller på en øverste badge-række sammen med `⋮`), så programnavnet får fuld bredde.

---

#### `UI-011` · `ProgressionStrategySheet` afkorter `"Week 2 of 4"` til `"Week ..."` ved `360dp`, og `CustomProgressionBottomSheet` klipper `70%`/`75%` chips ved `2.0x`
- **Prioritet:** `P2` · **Kategori:** `UI` / `A11Y` · **Sikkerhed:** `Påvist`
- **Goldens:** `progression-pair-360-dark.png`, `program-builder-custom-progression-2x-dark.png`
- **Kode & kaldsvej:** `ProgramBuilderSheets.kt:317-334` (`BlockDefaultMetrics`), `CustomProgressionBottomSheet.kt:139-152, 285-310`.
- **Observation, Problem & Brugerkonsekvens:**
  1. I `progression-pair-360-dark.png` (`360dp`, `1.5x`) er de 3 kolonner i `BlockDefaultMetrics` kun `89.3dp` brede, så `"Week 2 of 4"` under overskriften `"This week"` klippes til **`"Week ..."`** (selve ugenummeret forsvinder!).
  2. I `program-builder-custom-progression-2x-dark.png` bruger `BACK-OFF INTENSITY` en horisontal `Row` med auto-scroll, som klipper `70%` og `75%` i venstre kant (modsat `TARGET RPE`, der bruger `FlowChipGroup` og ombryder rent på 2 rækker).
- **Konkret løsningsforslag:**
  Skriv `"${preview.weekInBlock} of ${preview.blockType.maxWeeks}"` under `"This week"` i `ProgramBuilderSheets.kt:321`, og udskift `Row(Modifier.horizontalScroll)` med `FlowChipGroup` i `CustomProgressionBottomSheet.kt:285-310`.

---

#### `UI-012` · Venstrestillede kolonneoverskrifter (`KG`, `REPS`, `RPE`) over centrerede celleværdier og `52dp` `FinishWorkoutBar`-højde
- **Prioritet:** `P3` · **Kategori:** `UI` / `DS` · **Sikkerhed:** `Påvist`
- **Goldens:** `workout-session-active-dark.png`, `workout-calendar-dark.png`, `log-finish-blocked-dark.png`
- **Kode & kaldsvej:** `WorkoutSetRowComponents.kt:163-189` (`SetTableHeader`), `ScaffoldBars.kt:139` (`FinishWorkoutBar`).
- **Observation, Problem & Brugerkonsekvens:**
  1. `SetTableHeader` placerer `"KG"`, `"REPS"` og `"RPE"` med `padding(start = 6.dp)` (venstrestillet), mens `SwipeAdjustCell` (`WorkoutSetRowComponents.kt:544`) centrerer tallene (`140`, `5`, `8`) i samme `weight(...)`-kolonne.
  2. `FinishWorkoutBar` sender `height = 52.dp` til `IronLogPrimaryButton` i stedet for `PrimaryActionHeight = 56.dp` (`DESIGN.md:160, 272`).
- **Konkret løsningsforslag:**
  Centrér `"KG"`, `"REPS"` og `"RPE"` i `SetTableHeader` (`horizontalAlignment = Alignment.CenterHorizontally`), og afstem `FinishWorkoutBar` med `PrimaryActionHeight`.

---

#### `DS-003` · `IronLogTertiaryButton` (`1.57:1`–`1.67:1`) og `"Advance to week X"` (`2.09:1`–`2.44:1`) dumper WCAG 1.4.11 `3:1`-kravet for knapkanter
- **Prioritet:** `P2` · **Kategori:** `DS` / `A11Y` · **Sikkerhed:** `Påvist`
- **Goldens:** `picker-only-replaced-dark.png`, `workout-session-active-dark.png`, `shell-progress-empty-2x-dark.png`, `log-post-session-advance-dark.png`
- **Kode & kaldsvej:** `IronLogButtons.kt:143, 153`, `PostSessionFlashScreen.kt:550`, `Theme.kt:361-368`.
- **Observation, Problem & Brugerkonsekvens (Målt med `uimeasure.py`):**
  1. `IronLogTertiaryButton` har `border: BorderStroke? = null` og falder på linje `153` tilbage til `ButtonDefaults.outlinedButtonBorder(enabled)`, som i M3 bruger `outlineVariant` (`#3A404A` i mørk = **`1.57:1`** på `#1C2026` og **`1.67:1`** på `#171A1F`; `#C3C8D0` i lys = **`1.44:1`** på `#E6E9EE`), i stedet for `ControlBorderStroke` (`outline` `#808A99` = **`4.68:1`**).
  2. I `PostSessionFlashScreen.kt:550` bruger `"Advance to <block> week <N>"` `primary.copy(alpha = 0.5f)` over `#1C2026` = `#345D92` (**`2.44:1`** i mørk, **`2.09:1`** i lys).
- **Konkret løsningsforslag:**
  Sæt `border: BorderStroke? = ControlBorderStroke` som default i `IronLogTertiaryButton` (`IronLogButtons.kt:143, 169`), og brug `SelectedOutline` / `ControlBorderStroke` i `PostSessionFlashScreen.kt:550`.

---

#### `DS-004` · `IronLogAutoSizeFloor*`-konstanter i `.sp` skalerer med `fontScale` og blokerer `TextAutoSize` ved stor skrift
- **Prioritet:** `P2` · **Kategori:** `DS` · **Sikkerhed:** `Påvist`
- **Goldens:** `ai-coach-studio-export-large-font-dark.png`, `shell-ai-export-2x-dark.png`
- **Kode & kaldsvej:** `Theme.kt:275-278` vs. `Theme.kt:287-292` (`ironLogScaleIndependentFloor`).
- **Observation, Problem & Brugerkonsekvens:**
  `IronLogAutoSizeFloorTitle` (`12.sp`), `IronLogAutoSizeFloorMeta` (`11.sp`), `IronLogAutoSizeFloorCaption` (`10.sp`) og `IronLogAutoSizeFloorValue` (`14.sp`) er defineret som faste `.sp`-værdier, der vokser proportionalt med `fontScale` og forhindrer `TextAutoSize.StepBased` i at krympe teksten ved `1.3x`–`2.0x`.
- **Konkret løsningsforslag:**
  Erstat `.sp`-gulvene med kaldssteder til `@Composable fun ironLogScaleIndependentFloor(floorDp, max)`.

---

#### `DS-005` · `pressedStateTone()` i `IndustrialStepper` giver et voldsomt lys-flash (`2.31:1` hop) og sænker ikonkontrasten i mørkt tema til `3.78:1`
- **Prioritet:** `P2` · **Kategori:** `DS` / `UI` · **Sikkerhed:** `Påvist`
- **Goldens:** `stepper-press-dark.png`, `stepper-rest-dark.png`
- **Kode & kaldsvej:** `IndustrialStepper.kt:138-139, 250-254`, `Theme.kt:343` (`PressedStateAlpha = 0.50f`).
- **Observation, Problem & Brugerkonsekvens (Målt med `uimeasure.py`):**
  Når `-`-knappen trykkes i `stepper-press-dark.png`, lægges `onSurfaceVariant.copy(alpha = 0.50f)` (`#A3AAB5 @ 0.50`) oven på `surfaceBright` (`#363C45`) → **`#6D737D`**. Det får knappen til at blitze lysegrå (`2.31:1` mod hvilefladen) og sænker kontrasten til det hvide `-`-ikon (`#E6E8EC`) fra `11.16:1` til **`3.78:1`**.
- **Konkret løsningsforslag:**
  Sænk `PressedStateAlpha` til `0.16f`–`0.20f` på `onSurface` (giver `#51565F` med `6.50:1` ikonkontrast).

---

#### `DS-007` · Semantiske farve- og enhedsbrud i `ExerciseNotesSheet` (`primary` på dato), `ExerciseDetailSheet` (gråt positivt delta + manglende `\u00A0`) og `AiExportExercisePickerSheet` (`error` på `"Clear all"`)
- **Prioritet:** `P2` · **Kategori:** `DS` / `UI` · **Sikkerhed:** `Påvist`
- **Goldens:** `log-notes-history-dark.png`, `progress-exercise-detail-dark.png`, `ai-coach-studio-picker-dark.png`
- **Kode & kaldsvej:** `ExerciseNotesSheet.kt:272-277`, `ExerciseDetailSheet.kt:70, 94, 101-106, 121`, `ProgressScreen.kt:514`, `AiExportExercisePickerSheet.kt:116`.
- **Observation, Problem & Brugerkonsekvens:**
  1. I `log-notes-history-dark.png` er den passive historikdato `"Fri, Aug 14, 2026"` farvet med `primary` (`#4C9AFF`) i stedet for `onSurfaceVariant` (`DESIGN.md:203, 289`).
  2. I `progress-exercise-detail-dark.png` vises positiv fremgang `+4.0 kg` med neutral grå `onSurfaceVariant` (`FontWeight.Medium`) i stedet for grøn `onTertiaryContainer` (`FontWeight(650)` som på `ProgressScreen.kt:525-532`), og `" kg"` mangler `\u00A0` (`DESIGN.md:205, 311`).
  3. I `ai-coach-studio-picker-dark.png` bruger `"Clear all"` fejlfarven `error` (`#FFB4AB`) til en ufarlig filter-nulstilling (`DESIGN.md:206`).
- **Konkret løsningsforslag:**
  Skift dato i `ExerciseNotesSheet.kt:276` til `onSurfaceVariant`, brug `deltaSignalRole` + `onTertiaryContainer` + `"\u00A0kg"` i `ExerciseDetailSheet.kt`, og brug `onSurfaceVariant` / `TextBlue` på `"Clear all"` i `AiExportExercisePickerSheet.kt:116`.

---

#### `DS-008` · `EmptyStateCompact` bruger rå M3 `Button`, og `RowProgressionTag` bruger `4.dp` radius uden for skalaen med `1.04:1` container-kontrast
- **Prioritet:** `P2` · **Kategori:** `DS` / `UI` · **Sikkerhed:** `Påvist`
- **Goldens:** `shell-progress-empty-2x-dark.png`, `sl-sheet-dark.png`
- **Kode & kaldsvej:** `EmptyStates.kt:104-118`, `IronLogRows.kt:387-406`.
- **Observation, Problem & Brugerkonsekvens:**
  1. `EmptyStateCompact` (`EmptyStates.kt:104-118`) bruger en rå M3 `Button` uden `IronLogPrimaryButton`, `TextAutoSize` eller `TouchRole`-haptik.
  2. `RowProgressionTag` (`IronLogRows.kt:387-406`) bruger `RoundedCornerShape(4.dp)` (uden for `DESIGN.md:164-170`s skala hvor `6.dp` er minimum) og `primaryContainer.copy(alpha = 0.45f)` over `#1C2026` = `#152436` (**`1.04:1`** kontrast — usynlig boks).
- **Konkret løsningsforslag:**
  Erstat rå `Button` i `EmptyStateCompact` med `IronLogPrimaryButton`, og brug `IronLogCompactShape` (`6.dp`) + fuld `primaryContainer` i `RowProgressionTag`.

---

#### `DS-009` · `EditExerciseScreen` sticky `bottomBar` har `1.00:1` kontrast mod baggrunden (`surfaceTint = Transparent`), `Skeleton`/`IndustrialStepperCard` tegner `1.dp` kant i mørkt tema, og `DESIGN.md` modsiger koden
- **Prioritet:** `P2` · **Kategori:** `DS` / `UI` · **Sikkerhed:** `Påvist`
- **Goldens:** `create-exercise-dark.png`, `edit-exercise-dark.png`, `skeleton-program-list-dark.png`, `sl-skeleton-dark.png`, `stepper-rest-dark.png`, `tokens-dark.png`
- **Kode & kaldsvej:** `EditExerciseScreen.kt:290-303`, `Skeleton.kt:51`, `IndustrialStepper.kt:82`, `DESIGN.md:178-188, 256, 277, 279, 290, 310`.
- **Observation, Problem & Brugerkonsekvens:**
  1. `EditExerciseScreen.kt:291` bruger `Surface(color = background, tonalElevation = 3.dp)` uden `.footerTopEdge()`. Da `surfaceTint = Color.Transparent` (`Theme.kt:150`), bliver både skærm og bundbar `#121418` (**`1.00:1`**), og chipsene i `create-exercise-dark.png` klippes i fri luft ved `y = 2189`.
  2. `Skeleton.kt:51` og `IndustrialStepper.kt:82` tegner `1.dp CardHairline` i mørkt tema, selvom `CardDefaultBorder` (`Theme.kt:391-392`) og `DESIGN.md:277` foreskriver `null` kant i mørkt tema.
  3. `DESIGN.md` har modstridende regler om `Haze` (linje `279` vs. `310`), `button-primary` / `keypad-cell` i YAML (linje `178-188`), reduceret bevægelse (linje `256` vs. `SetStatusShape.kt:108`) og `DateStrip` (linje `290` vs. `DateStrip.kt:136`).
- **Konkret løsningsforslag:**
  Tilføj `.footerTopEdge()` på `EditExerciseScreen`s `bottomBar`, brug `CardDefaultBorder` i `Skeleton.kt` og `IndustrialStepperCard`, og opdatér `DESIGN.md`.

---

#### `A11Y-001` · `VolumeBar` bånd-tint (`1.55:1`–`2.16:1`) og `onSurface` tick-streger over fyldt bjælke (`1.38:1`–`1.57:1`) dumper WCAG 1.4.11 (`≥ 3:1`)
- **Prioritet:** `P2` · **Kategori:** `A11Y` / `DS` · **Sikkerhed:** `Påvist`
- **Goldens:** `volume-cockpit-dark.png`, `volume-cockpit-fit-dark.png`, `volume-cockpit-fit-dark-large-font.png`, `volume-cockpit-fit-light-large-font.png`, `volume-cockpit-light-large-font.png`
- **Kode & kaldsvej:** `VolumeCockpitScreen.kt:381` → `LedgerRowView.kt:129, 336-389` (`VolumeBar`).
- **Observation, Problem & Brugerkonsekvens (Målt med `uimeasure.py`):**
  1. `bandTint = fillColor.copy(alpha = 0.35f)` over `surfaceContainerHighest` måler **`2.02:1`–`2.16:1`** i mørkt tema (`#30363F`) og **`1.55:1`–`1.78:1`** i lyst tema (`#D5DBE3`).
  2. `tickColor = onSurface` (`#E6E8EC`) tegnet oven på den lyse `fillColor` i mørkt tema måler **`1.57:1`** på grøn (`#34D399`), **`1.45:1`** på gul (`#F5B83D`) og **`1.38:1`** på rød (`#FFB4AB`) — målbåndets grænsestreger forsvinder næsten helt inde i den fyldte bjælke!
- **Konkret løsningsforslag:**
  Når tick-stregens x-position ligger inde i den fyldte del (`x <= fillW`), brug `surfaceContainerLowest` (`#0D0F12` i mørkt tema, kontrast **`10.6:1`–`11.8:1`** mod `#34D399`/`#F5B83D`/`#FFB4AB`), og brug `onSurface` uden for den fyldte del (`x > fillW`).

---

#### `A11Y-002` · Touch targets under `48 × 48 dp` på Survey-lukkeknap (`40 × 40 dp`), `"Back up"`-knap (`40 dp`) og `ExerciseNotesSheet`-faner (`40 dp`)
- **Prioritet:** `P2` · **Kategori:** `A11Y` · **Sikkerhed:** `Påvist`
- **Goldens:** `post-session-survey-empty-dark.png`, `post-session-report-dark.png`, `exercise-notes-dark.png`
- **Kode & kaldsvej:** `PostWorkoutSurveySheet.kt:118-132`, `WorkoutSessionComponents.kt:178-185`, `ExerciseNotesSheet.kt:166-184`.
- **Observation, Problem & Brugerkonsekvens (Målt med `uimeasure.py`):**
  - Survey-lukkeknappen (`PostWorkoutSurveySheet.kt:120`) bruger `Box(Modifier.size(40.dp).clickable(...))` uden `minimumInteractiveComponentSize()` (`110×110px` = **`40.0×40.0dp`**).
  - `"Back up"` i `BackupAgeLine` (`WorkoutSessionComponents.kt:178`) bruger rå `TextButton` (`110px` = **`40.0dp`** højde).
  - Fanebladene i `ExerciseNotesSheet.kt:177, 182` har `Modifier.height(40.dp)` (**`40.0dp`** højde).
- **Konkret løsningsforslag:**
  Tilføj `.minimumInteractiveComponentSize()` på Survey-lukkeknappen, `Modifier.heightIn(min = SecondaryActionHeight)` på `"Back up"`, og hæv tab-højden i `ExerciseNotesSheet` til `48.dp`.

---

#### `A11Y-003` · Skærmlæser- og semantik-mangler i `UnifiedSetRow`, `PostWorkoutSurveySheet`, `CopyHistoryBottomSheet`, `ProgressScreen` og `BackupScreen`
- **Prioritet:** `P2` · **Kategori:** `A11Y` · **Sikkerhed:** `Påvist`
- **Goldens:** `workout-session-active-dark.png`, `post-session-survey-selected-dark.png`, `copy-history-dark.png`, `progress-screen-dark.png`, `backup-dark.png`
- **Kode & kaldsvej:** `WorkoutSetRowComponents.kt:515`, `PostWorkoutSurveySheet.kt:325-333`, `CopyHistoryBottomSheet.kt:175, 209-213`, `ProgressScreen.kt:380-388, 419-443`, `BackupScreen.kt:364-371`.
- **Observation, Problem & Brugerkonsekvens:**
  1. `SwipeAdjustCell` (`WorkoutSetRowComponents.kt:515`) har `contentDescription = "Edit $label, currently $displayText"` uden sætnummer.
  2. `SegmentedGridCell` (`PostWorkoutSurveySheet.kt:325`) mangler `Role.RadioButton` og `selected = selected`.
  3. `CopyHistoryBottomSheet` har klikbar række + separat `contentDescription = "Expand"` på chevron-ikonet, og `KeyLiftsCard` har to `Role.Button` med `Edit key lifts` lige ved siden af hinanden.
  4. `SectionTitle` i `ProgressScreen.kt:380` og `SectionHeader` i `BackupScreen.kt:364` mangler `Modifier.semantics { heading() }`.
- **Konkret løsningsforslag:**
  Tilføj `stateDescription = "Set $setNumber"` på `SwipeAdjustCell`, brug `.selectable(selected = selected, role = Role.RadioButton)` i `SegmentedGridCell`, fjern det ekstra klik/ikon-label i `CopyHistoryBottomSheet` og `KeyLiftsCard`, og tilføj `semantics { heading() }`.

---

#### `LOGIC-012` · 2 primære muskler bryder `DESIGN.md` Grundregel 12, udstyrsskift låser vægttrin som falsk `"Override"`, `"Cybex"` mangler i `brandPresets`, og `BODYWEIGHT` ved `0 kg` giver `0` volumen/e1RM
- **Prioritet:** `P2` · **Kategori:** `LOGIC` / `UX` · **Sikkerhed:** `Påvist`
- **Goldens:** `create-exercise-dark.png`, `edit-exercise-dark.png`, `brand-picker-dark.png`
- **Kode & kaldsvej:** `EditExerciseScreen.kt:87-91, 358-413, 472-517, 551-565`, `EditExerciseViewModel.kt:148-154`, `AnalyticsRepository.kt:287-303`, `OneRMCalculator.kt:10-15`, `WorkoutDao.kt:626`.
- **Observation, Problem & Brugerkonsekvens:**
  1. 2 primære muskler tæller 1 sæt fuldt ud på *begge* muskler i `AnalyticsRepository.getMuscleVolume` (mod `DESIGN.md:294`: *"1 sæt = 1 sæt"*), viser dem som et uordnet `Set` i UI (så brugeren ikke kan se hvilken muskel der styrer biblioteksgruppen), og låser de 9 øvrige chips til `1.89:1` disabled-kontrast.
  2. I `EditExerciseViewModel.setEquipment` (`linje 148-154`) opdateres `preferredIncrementKg` kun hvis den var `<= 0f`. Vælger brugeren `Dumbbell` (`2.0 kg`) og skifter til `Barbell` (`2.5 kg`), hænger `2.0 kg` fast som falsk `"Barbell default 2.5 kg · Override 2 kg"`.
  3. `"Cybex"` (seedet i `ExerciseSeedData.kt:165`) mangler i `brandPresets` (`EditExerciseScreen.kt:87-91`), og listen i `BrandSelector` kan ikke scrolle.
  4. `EquipmentType.BODYWEIGHT` logget med `0 kg` ekstra vægt giver `0` volumen og `0` e1RM, og `Exercise` mangler et `isPerSide`-felt.
- **Konkret løsningsforslag:**
  Gør `Primary muscle` single-select (eller vis `1st`/`2nd` uden at deaktivere chips), opdatér vægttrin ved udstyrsskift når det matchede forrige udstyrs default, udled `brandPresets` fra `EquipmentBrand.entries` i en scrollbar liste, og tilføj `isPerSide` samt kropsvægt-fallback for `BODYWEIGHT`.

---

#### `LOGIC-016` · Stale caches efter Backup Restore, misvisende `"Last backup today"` for 1–13 dage, uafgrænset `getBlockPRsForExercises`, skjult uge på 1-dags-program og tabt `expandedStates` ved rotation
- **Prioritet:** `P2` · **Kategori:** `LOGIC` / `UX` · **Sikkerhed:** `Påvist`
- **Goldens:** `backup-dark.png`, `restore-dialog-dark.png`, `backup-age-line-dark.png`, `post-session-report-dark.png`, `program-list-populated-dark.png`
- **Kode & kaldsvej:** `BackupViewModel.kt:99-123`, `WorkoutSessionComponents.kt:131-140`, `WorkoutDao.kt:669-693`, `TrainingProgramListScreen.kt:238-246`, `WorkoutCalendarScreen.kt:242`.
- **Observation, Problem & Brugerkonsekvens:**
  1. Efter `BackupRepository.restore()` viser `BackupViewModel.kt:112` `"Restore complete — restart recommended"`, men rydder ikke `PageSupportCaches` eller aktive ViewModels i backstacken.
  2. `backupAgeMessage` (`WorkoutSessionComponents.kt:134`) returnerer `"Last backup today"` for alle `0..13` dage (`BackupAge.RECENT`).
  3. `WorkoutDao.getBlockPRsForExercises` (`linje 669-693`) filtrerer kun på `pw.blockType = :blockType` på tværs af *alle* historiske makrocyklusser i stedet for den aktuelle blok.
  4. `buildProgramCardStrings` (`TrainingProgramListScreen.kt:238-246`) skjuler blok, uge og `"Last trained"` når `daysCount <= 1`.
  5. `expandedStates` (`WorkoutCalendarScreen.kt:242`) og `isDeleteMode` (`ExerciseGridCard.kt:111`) bruger `remember` i stedet for `rememberSaveable`.
- **Konkret løsningsforslag:**
  Ryd caches / genstart aktiviteten efter restore; ret `backupAgeMessage` for `days > 0`; afgræns `getBlockPRsForExercises` til aktuel blok; tillad `daysCount >= 1` i `buildProgramCardStrings`; og brug `rememberSaveable` til `expandedStates` og `isDeleteMode`.

---

#### `TEST-001` · Hul i shell/footer-goldens og manglende `-dark.png` i Område A & B2
- **Prioritet:** `P2` · **Kategori:** `Test` / `Testdata` · **Sikkerhed:** `Påvist`
- **Goldens:** `shell-today-2x-dark.png`, `s15b-footer-font2-dark.png`, `k1-musclebar-360dp-light.png`, `nav-bottom-none-light.png`, `shell-progress-inset80-dark.png`, `post-session-next-large-font-light.png`, `post-session-report-backed-up.png`, `post-session-report-block-is-alltime.png`, `post-session-report-first-session.png`
- **Kode & kaldsvej:** `NumpadFitTest.kt:153-175, 511-523`, `IronLogSheetFooterFontScaleTest.kt:31-46`, `TrainingBarsScreenshotTest.kt:181`, `ShellBarsScreenshotTest.kt:297`, `PostSessionFlashScreenshotTest.kt:52-77, 152-160`.
- **Observation & Løsningsforslag:**
  1. `shell-today-2x-dark.png` bruger `render(openNumpad = false)` med hårdkodet `56.dp`/`124.dp` sort padding i stedet for `renderWithMeasuredBars()` (som måler `235dp` ved `2.0x` — `55dp` mere krom!).
  2. `s15b-footer-font2-dark.png` mangler `Modifier.fillMaxSize()` på `Surface`, så `768dp` af det mørke golden er kridhvidt `#FAFAFA`.
  3. 6 tilstande (`k1-musclebar-360dp`, `nav-bottom-none`, `post-session-next-large-font`, `post-session-report-backed-up`, `post-session-report-block-is-alltime`, `post-session-report-first-session`) mangler `-dark.png`, og `shell-progress-inset80-dark/light.png` er forældreløse filer på disk.

---

#### `TEST-002` · 6 misvisende test-fixtures i Today / Log / Post-Session goldens
- **Prioritet:** `P2` · **Kategori:** `Test` / `Testdata` · **Sikkerhed:** `Påvist`
- **Goldens:** `workout-session-per-side-dark.png`, `workout-calendar-expanded-dark.png`, `workout-calendar-next-up-dark.png`, `log-leave-session-dark.png`, `log-card-delete-menu-dark.png`, `post-session-next-dp-regress-dark.png`
- **Kode & kaldsvej:** `WorkoutSessionScreenshotTest.kt:264`, `WorkoutCalendarScreenshotTest.kt:57, 67-73, 234`, `LogStatesScreenshotTest.kt:252, 275`, `PostSessionFlashScreenshotTest.kt:244-253`.
- **Observation & Løsningsforslag:**
  1. `workout-session-per-side-dark.png` bruger Barbell Squat med `isPerSide = false` (viser `KG` i stedet for `KG / SIDE`).
  2. `workout-calendar-expanded-dark.png` har ingen åbne kort.
  3. `workout-calendar-next-up-dark.png` viser `Chest 2/8 · Triceps 4/4` over en hviledag.
  4. `log-leave-session-dark.png` renderer `WorkoutSessionScreen` direkte uden `WorkoutCalendarScreen` og klikker på en no-op callback — så billedet viser **ingen dialog**!
  5. `log-card-delete-menu-dark.png` åbner `⋮`-menuen direkte hen over skraldespands-ikonerne.
  6. `post-session-next-dp-regress-dark.png` sætter `oldWeight = null`, hvilket tegner en `↓`-pil som aldrig kan opstå i produktion (`WorkoutSessionFinish.kt:339-349` sætter altid `oldWeight`).

---

#### `TEST-003` · Urealistiske og modstridende testdata i Exercises, AI Coach og Progress goldens
- **Prioritet:** `P2` · **Kategori:** `Testdata` · **Sikkerhed:** `Påvist`
- **Goldens:** `exercise-library-large-font-dark.png`, `ai-coach-studio-import-diff-dark.png`, `ai-coach-studio-export-dark.png`, `ai-coach-studio-picker-dark.png`, `progress-exercise-detail-dark.png`
- **Kode & kaldsvej:** `ExerciseLibraryScreenshotTest.kt:104-114`, `AiCoachStudioScreenshotTest.kt:85-90, 144-145, 185-190`, `ProgressScreenScreenshotTest.kt:597-608`.
- **Observation & Løsningsforslag:**
  1. `exercise-library-large-font-dark.png` tilføjer en 4. øvelse under Chest uden at opdatere `totalExerciseCountByMuscle[CHEST] = 3`, så headeren viser **`4 / 3 exercises`**.
  2. `ai-coach-studio-import-diff-dark.png` viser `"actions":[]` i tekstfeltet lige over et diff-kort med 3 actions.
  3. `ai-coach-studio-picker-dark.png` hardcoder `"BARBELL"` / `"DUMBBELL"` i UPPERCASE, mens produktionskoden viser `"Barbell"` / `"Dumbbell"`.
  4. `progress-exercise-detail-dark.png` konstruerer `ExerciseDetailState` manuelt i stedet for at kalde `buildExerciseDetail(...)`.

---

#### `DS-010` · `docs/arkitektur/PROJEKTKORT.md` er ude af synk med den faktiske arkitektur på `3af80136`
- **Prioritet:** `P3` · **Kategori:** `DS` (Dokumentation) · **Sikkerhed:** `Påvist`
- **Goldens:** `progress-screen-dark.png`, `settings-dark.png`
- **Kode & kaldsvej:** `docs/arkitektur/PROJEKTKORT.md:105, 134, 154, 256, 270` vs. `BottomNavDestination.kt:45-50` og `ui/screens/analytics/ProgressScreen.kt`.
- **Observation & Løsningsforslag:**
  `PROJEKTKORT.md` beskriver stadig 5 bundfaner (`ANALYTICS · LOG · PROGRAMS · LIBRARY · SETTINGS`), henviser til slettede filer (`AnalyticsScreen.kt`, `MonoDigits`) og angiver 127 goldens / 23 komponentfiler (reelt 319 goldens og 28 komponentfiler). Opdatér `PROJEKTKORT.md`.

---

## 7. Kvalitetsscoring (1–5)

| # | Dimension | Score (1–5) | Skarp begrundelse | Største styrke | Største mangel |
|---|---|:---:|---|---|---|
| **1** | **Visuel kvalitet & æstetik** | **3.8 / 5** | Mørkt tema har et roligt, skarpt industrielt udtryk med velafstemte skifer-toner (`#121418` → `#30363F`) og nul dekorativ støj, men skæmmes af klippede chips (`"Custoi"`), runde bokse inde i kort med skillelinjer (`exercise-library-batch-selection-dark.png`) og kort klippet uden fade på `PostSessionFlashScreen`. | Den 5-trins tonale mørke overfladerampe og `SetStatusShape`-geometrien. | Visuel kollision i Batch Selection (`UI-008`) og afklippede chips/etiketter ved `1.0x` (`UI-001`, `UI-002`). |
| **2** | **Typografisk hierarki & læsbarhed** | **3.7 / 5** | `Roboto Flex` med 3 faste vægte (`500/650/800`), `GRAD -25` i mørkt tema og `tnum` på alle tal giver fremragende tal-aflæsning, men `.sp`-baserede `TextAutoSize`-gulve og fastlåste søskendeelementer skaber alvorlig tekst-afkortning ved `1.0x`, `1.3x` og `2.0x`. | Konsekvent `tnum` og `wdth`-differentiering mellem timer (`130`), aktiv celle (`118`) og brødtekst (`100`). | `.sp`-gulve i `Theme.kt:275-278` (`DS-004`) og tekstklipning i `MuscleTargetEditorSheet`, `DayTabsRow` og `UnifiedSetRow` (`UI-002`, `UI-004`, `UI-005`). |
| **3** | **Farvesystem (Mørk & Lys)** | **3.5 / 5** | Primær/sekundær tekst (`15.03:1` / `7.88:1`) og `signalPalette` står stærkt, men `primaryContainer` (`#0E2A4A`) brugt oven på `surfaceContainerHigh` (`#262B33`) kollapser til **`1.02:1`**, og `outlineVariant` (`#3A404A` = `1.57:1`) misbruges på fladeløse knapper. | Tredeling mellem `primary` (`#4C9AFF`), `navigationBlue` (`#9DBAD8`) og `TextBlue` (`#BFDCFF`) samt rolig håndtering af regression. | `1.02:1` fladekontrast på `RestTimerBar`-knapper/track og dialog-`"Cancel"` (`DS-001`, `DS-002`) samt `1.38:1` ticks i `VolumeBar` (`A11Y-001`). |
| **4** | **Komponent- & designsystem-konsistens** | **3.4 / 5** | Gode basis-primitiver (`IndustrialSectionCard`, `IronLogBottomSheet`, `TouchRole`), men systemets egne regler brydes i `IronLogConfirmDialog`/`IronLogSheetFooter` (blå sekundær `"Cancel"`), `IronLogTertiaryButton` (mangler `ControlBorderStroke`) og `EditExerciseScreen` (usynlig bundbar). | Centraliseret haptik (`TouchRole`) og maskinel design-gate (`verifyDesign`). | Brud på egen knap-kontrakt for `"Cancel"` (`DS-002`), manglende næste-sæt-markør uden åbent input (`DS-006`) og udokumenterede afvigelser i `DESIGN.md` (`DS-009`). |
| **5** | **Layout, alignment & pladsbudget** | **3.1 / 5** | Smart at `DateStrip` og `BottomNavBar` viger på `Today` ved åbent kort, men når `CustomNumpad` + `RestTimerBar` er åbne på `640dp` (eller på `AI Coach Studio` ved `2.0x`), kvæles indholdet ned til `8–37 %` fri skærmhøjde, og aktiv vægtcelle har kun `1px` til fokusrammen. | Automatisk udtynding af `DateStrip` og `BottomNavBar` under aktiv sæt-logning (`172dp` sparet). | Vertikal pladskrise med `CustomNumpad` + `RestTimerBar` (`UX-001`) og `PromptExportBar` (`UX-002`) samt manglende `statusBarsPadding()` (`UI-007`). |
| **6** | **Navigation & informationsarkitektur** | **3.6 / 5** | De 4 bundfaner (`Today · Program · Exercises · Progress`) med `Settings` i topbaren er rene og logiske, men første opstart (`hasProgram = false`) sender brugeren i en tom Program Builder forbi 7 seedede programmer, og der findes to uforenelige øvelsesvælgere. | Klar 4-faners hovedstruktur og hurtig adgang til `Volume Cockpit` og `ExerciseDetailSheet`. | Onboarding-blindgyde ved første brug (`UX-010`), skjult `Double progression` under `"Custom…"` (`UX-008`) og dubleret `BlockEditor` i periodiseringsarket (`UX-007`). |
| **7** | **Træningskontekst & "træt hjerne"-ergonomi** | **3.9 / 5** | Kerne-loopet på træningsgulvet (1-tryks sæt-logning, automatisk kort-stafet, kontekst-echo i numpad, `NonCancellable` DB-persistens) er bygget til tunge løft, men skämmes af tabt numpad-input ved dag-swipe, manglende service-start på per-øvelse hviletimer og overflødige slet/swap-dialoger. | 1-tryks `CompleteSetButton` (`56dp`) + automatisk luk/åbn-stafet mellem øvelseskort. | Manglende `WorkoutTimerService` ved øvelsesspecifik hviletimer (`LOGIC-001`), slettet numpad-input ved swipe (`LOGIC-002`) og `Next`-blindgyde på `Block sync` (`UX-006`). |
| **8** | **Forretningslogisk gennemskuelighed & sammenhæng** | **2.9 / 5** | Ambitionsniveauet i `ProgressionEngine` og `PlannedVolumeCalculator` er højt, men alvorlige logiske modsigelser (Deload = `0` talte sæt, `BlockWeekSync` gør Peak/Intensification Uge 3 til flere 100 %-topsæt, `DoubleProgression` gemmer ikke `targetReps`, `ActualRepPrCalculator` vælger lav-rep-opvarmning) skaber direkte misvisende træningsdata. | Velstruktureret 10-ugers periodiseringsmodel og rotationsskaleret volumen-motor (`EffectiveWeeklyTarget`). | Deload RPE 6,5 vs. RPE 7,0 volumen-gate (`LOGIC-003`), `BlockWeekSync`s konvertering af back-offs til topsæt (`LOGIC-004`), og ignorerede auto-back-offs ved pas-afslutning (`LOGIC-006`). |
| **9** | **Tilgængelighed (WCAG & targets)** | **3.4 / 5** | Høj tekstkontrast i mørkt tema og gennemført `48–56dp` target-størrelse på primære knapper/steppere, men flere interaktive kanter/flader ligger på `1.02:1`–`2.16:1`, 3 kontroller er `40dp` høje, `1.3x` skrift klipper på 5 skærme, og sæt-celler mangler sætnummer i TalkBack. | `SetStatusShape` (form + farve) og `IndustrialStepperButton`s håndbyggede TalkBack-semantik. | Tekstklipning ved `1.3x` (`UI-001`, `UI-002`, `UI-004`, `UI-005`), `1.38:1` ticks i `VolumeBar` (`A11Y-001`), `40dp` targets (`A11Y-002`) og manglende sætnummer/radio-rolle (`A11Y-003`). |
| **10** | **Produktets samlede modenhed** | **3.6 / 5** | Arkitekturen er ren, hurtig og offline-first med høj testdækning, men de påviste domæne- og interaktionsfejl i Deload, `BlockWeekSync`, hviletimer-servicen, Survey-kropsvægt og tekst-layout skal lukkes før produktet er 100 % pålideligt i daglig træning. | Solid lokal SQLite/DataStore-arkitektur med sikkerhedskopier og hurtig Compose-eksekvering. | De 29 `P0`/`P1`-fund i domænelogik, timer-synkronisering og pladsbudget. |

---

## 8. Prioriteret Handlingsplan

### Fase 1: Kritiske logik-, pladsbudget- og ergonomi-rettelser (`P0` / `P1`)
1. **Fix hviletimer-servicen og progress-synkronisering (`LOGIC-001`):**
   - Rut `startExerciseRestTimer` gennem `startRestTimer(overrideSeconds = own)` i `WorkoutSessionViewModel.kt:268-335`, så `WorkoutTimerService` altid startes.
   - Tilføj `totalSeconds` til `TimerState` (`TimerManager.kt:19-24`) og synkronisér `+30s` og preset-valg i `IronLogScaffold.kt:117-125` med både `RestTimerBar` og `WorkoutTimerService`.
2. **Stop tab af brugerdata i Today, Survey, EditExercise og Restore (`LOGIC-002`, `LOGIC-007`, `LOGIC-011`, `LOGIC-016`):**
   - Fjern `viewModel.clearActiveInput()` før `setCurrentPageDate` i `WorkoutCalendarScreen.kt:269, 713`.
   - Brug `COALESCE(:bodyweightKg, bodyweightKg)` i `WorkoutDao.markWorkoutCompleteWithSurvey:294` og initialisér `PostSessionFlashScreen` med eksisterende `PlannedWorkout`-værdier.
   - Tilføj `nameChanged` til historik-tjekket i `EditExerciseViewModel.kt:254` og giv dialogen en reel `"Cancel"`-knap (`EditExerciseScreen.kt:169-182`).
   - Ryd `PageSupportCaches` og tilbyd `"Restart"` efter `BackupRepository.restore()`.
3. **Ret periodiserings-, deload-, back-off- og PR-logikken (`LOGIC-003`, `LOGIC-004`, `LOGIC-005`, `LOGIC-006`, `LOGIC-008`, `LOGIC-009`, `LOGIC-013`, `LOGIC-014`, `LOGIC-015`):**
   - Tillad Deload-sæt ved `BlockType.DELOAD.baseRpe` at tælle mod Deloads skalerede mål i `HardSetConstants` og `PlannedVolumeCalculator`, og reducer `targetWeight` ved skift til Deload.
   - Bevar `slot.targetSets = 1` på `BLOCK_DEFAULT`-øvelser i `BlockWeekSync.targetsFor` (`BlockWeekSync.kt:21-27`).
   - Fjern `&& !it.isAutoGenerated` i `firstUnfinishedClientId` (`WorkoutSessionComponents.kt:42`) og `incompleteSets` (`WorkoutCalendarScreen.kt:488`), og send `strategy.targetRpe` til `calculatePreviewBackoffs`.
   - Opdatér `targetReps` på `exercise_slots` ved `DoubleProgression`, understøt `DoubleProgression` i `ExerciseSlotEditSheet`, og send `smallestIncrementKg` til `backoffPercentLine`.
   - Ret sætrækkefølgen i `ExerciseDetailSheet` (`setNumber ASC`), vælg `topSet` i `KeyLiftRow` efter højest `e1RM`, adskil kropsvægt fra `_selectedExercise`/`1Y`-månedsaggregering, og hent seneste pas fra DB i `AiExportViewModel.parseImportedText`.
4. **Løs de akutte tekst- og pladsbudget-kollisioner (`UI-001`–`UI-007`, `UX-001`, `UX-002`, `UX-006`, `UX-010`):**
   - Brug `ironLogScaleIndependentFloor` i `PeriodChips` (`ChipColors.kt:228`) og vis kun 4 chips i `PeriodPresetsRow` (`AiExportSections.kt:321`).
   - Ret back-off-etiketten i `WorkoutSetRowComponents.kt:217-243` (`maxLines = 1, softWrap = false` + `TextAutoSize` ved alle `fontScale`, `"#2 · 85%"`), og tilføj `4.dp` horisontal padding + `TextAutoSize` i `SwipeAdjustCell` (`WorkoutSetRowComponents.kt:540`).
   - Del `MuscleTargetRow` (`MuscleTargetEditorSheet.kt:233-302`) i 2 linjer, flyt `+ Add day` ind i `DayTabsRow`s horisontale scroll (`ProgramBuilderDayTabs.kt:186`), og flyt `presetLabel` ind i venstre kolonne i `ExerciseGridCard.kt:368`.
   - Skjul `RestTimerBar` i bunden mens `isNumpadOpen == true` (`IronLogScaffold.kt`), slank `PromptExportBar` på `AiExportScreen`, tilføj `statusBarsPadding()` på `CompactIndustrialTopBar`/`IronLogRootHeader`, spring `SlotField.RPE` over i `onNumpadNext()` på `Block sync`-øvelser, og lad første-brugs-CTA på Today åbne `Screen.ProgramList` (`"Choose a program"`).

### Fase 2: Designsystem- og komponentstramninger på tværs af skærme (`DS-001`–`DS-009`, `UI-008`–`UI-012`, `A11Y-001`–`A11Y-003`)
1. **Knap-, flade- og kant-tokens:**
   - Rut `dismissButton` i `IronLogConfirmDialog.kt:77` og `secondaryText` i `IronLogButtons.kt:212` (`IronLogSheetFooter`) gennem `IronLogTertiaryButton`.
   - Sæt `border: BorderStroke? = ControlBorderStroke` (`#808A99`, `4.68:1`) som default i `IronLogTertiaryButton` (`IronLogButtons.kt:143, 153`).
   - Giv `RestTimerBar`-knapperne og `RestTimerProgress`-sporet synlig kontrast mod `#262B33` og symmetriske `PillShape`-yderhjørner (`ScaffoldBars.kt`).
   - Brug mørk kontrastfarve (`#0D0F12`) på `VolumeBar`-ticks inden for den fyldte del i mørkt tema (`LedgerRowView.kt:341, 381`).
   - Tilføj `.footerTopEdge()` på `EditExerciseScreen`s `bottomBar` og `.scrollAwareFadeEdgesVertical(scrollState)` på `PostSessionFlashScreen`.
   - Ret Batch Selection i `ExerciseLibraryList.kt:172-180` så `GroupedCardItem` bruger `IronLogRow` med `SelectedFill` uden indre `16.dp` boks.
2. **Touch targets & Skærmlæser-semantik:**
   - Hæv Survey-lukkeknappen, `"Back up"` i `BackupAgeLine` og `TabRow` i `ExerciseNotesSheet` til `48.dp` (`A11Y-002`).
   - Tilføj sætnummer på `SwipeAdjustCell`, `Role.RadioButton` + `selected` på `SegmentedGridCell` i Survey, og `semantics { heading() }` på `ProgressScreen` og `BackupScreen` (`A11Y-003`).

### Fase 3: Forenklinger (fjernelse af støj/dubletter), Test-fixtures & Dokumentation (`UX-004`, `UX-007`, `UX-008`, `UX-011`, `TEST-001`–`TEST-003`, `DS-010`)
1. **Skær overflødige trin og død kode væk:**
   - Fjern slet/swap-`AlertDialog` under aktiv træning i `ExerciseGridCard.kt:195-215` (behold Undo-snackbar).
   - Slå læse- og redigeringsvisning sammen i `ProgramPeriodizationSheet` (`ProgramBuilderSheets.kt:530-898`) og giv `Double progression` sin egen række i `ProgressionStrategySheet`.
   - Fjern døde PR-funktioner (`getActualPR`, `getActualPRWithFallback`, `getBlockPRForExercise`), død `_selectedExercise`-pipeline i `AnalyticsViewModel`, og død `startSelectionWithItem` / `showMuscleFilterSheet` i `ExerciseLibrary`.
2. **Ret de 15 defekte screenshot-test-fixtures og synkronisér dokumentationen:**
   - Ret fixtures i `NumpadFitTest`, `IronLogSheetFooterFontScaleTest`, `WorkoutSessionScreenshotTest`, `WorkoutCalendarScreenshotTest`, `LogStatesScreenshotTest`, `PostSessionFlashScreenshotTest`, `ExerciseLibraryScreenshotTest` og `AiCoachStudioScreenshotTest` (`TEST-001`–`TEST-003`), og opdatér `DESIGN.md` samt `docs/arkitektur/PROJEKTKORT.md` (`DS-009`, `DS-010`).
