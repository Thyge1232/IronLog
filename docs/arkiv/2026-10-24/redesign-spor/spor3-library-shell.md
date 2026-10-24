# Spor 3 — Redesign UX/UI-Review: Øvelsesbibliotek, Redigér Øvelse, Settings, Backup & Appens Skal

**Tilstand:** Redesign-tilstand (`ux-review/SKILL.md:24-35`) · **Evidens:** Live screenshots (Light + Dark, 1080×2400px, density 2.75x) & uiautomator-dumps i `$SCR/{library,edit-exercise,settings,backup}/`, målt med `uimeasure.py` og holdt op mod kildekoden i `app/src/main/java/com/example/mymenuapp/`.

---

## 1. Helhedsvurdering: Appens Skal & Design-Systemet

### 1.1 Er de 5 bund-tabs de rigtige? (`BottomNavDestination.kt:23-78`, `TrainingProgramNavHost.kt:38`)
- **Nuværende struktur:** `Analytics · Log · Programs · Library · Settings` (5 destinationer i `IronLogScaffold.kt:382-432`, højde `80.dp` / `220px`, `bounds="[0,2050][1080,2270]"`).
- **Brugsfrekvens vs. pladsallokering:**
  - `Log` (`startDestination`, tab #2): bruges ved **hvert eneste træningspas** (3–6 gange/uge, 45–90 min ad gangen).
  - `Programs` (tab #3) og `Analytics` (tab #1): bruges **ugentligt / pr. mesocyklus**.
  - `Library` (tab #4) og `Settings` (tab #5): bruges **sjældent** (initial opsætning eller månedlig vedligeholdelse). I sin nuværende form viser `Library` endda 0 historiske træningsdata og fungerer udelukkende som en rå stamdata-liste til `EditExerciseScreen`.
- **Konsekvens:** To lavfrekvente administrationsflader optager **40 % (432px af 1080px)** af appens primære bundnavigation, skubber kernefladen `Log` væk fra både venstre anker (#1) og midten (#3), og tvinger bundbaren til 5 smalle celler (`216px` / `78.5dp` pr. tab).
- **Retning (`[KRÆVER EJERBESLUTNING]`):**
  - **Model A (3 bund-tabs — anbefalet hvis Library forbliver stamdata):** `Log · Programs · Analytics`. Flyt `Settings` til top-bar tandhjuls-ikon på rod-tabs, og indlejr `Exercise Library` under `Programs` (sekundær top-handling/segment) samt i `Add Exercises`-flowet.
  - **Model B (4 bund-tabs — anbefalet hvis Library gøres til et reelt opslagsværk):** `Log · Programs · Exercises · Analytics`, hvor `Settings` flyttes til top-bar handling på rod-tabs, og `Exercises` omdannes fra stamdata-formular til **Øvelses-hub** (seneste vægt×reps, e1RM-kurve, PR-historik pr. brand + sekundær `"Edit"`-handling).

### 1.2 Er der én visuel identitet på tværs af appen?
Nej. Kodebasen og screenshots afslører **tre konkurrerende formsprog**, der støder sammen inden for samme brugerrejse:

| Lag / Epoke | Kendetegn i koden (`fil:linje`) | Hvor det ses | Konflikt |
|---|---|---|---|
| **1. "Old Heavy Forge"** | Skarpe `4.dp`/`8.dp` hjørner (`RoundedCornerShape(8.dp)`), `1.dp` rammer, `DataFontFamily` (`JetBrains Mono`) på knapper og værdier | `ScaffoldBars.kt:241-257` (`RestTimerBar`), `IncrementSelector.kt:34-48`, `SettingsScreen.kt:230-235` | Kontrasterer hårdt mod fuldt afrundede `CircleShape`-knapper og `28.dp` sheets på samme skærm |
| **2. "Rå M3 Standard"** | `12.dp` kort (`IndustrialSectionCard.kt:48`), `50%` pill `FilterChip`, ustylede M3 `DropdownMenu` (`4.dp` hjørner, `surfaceContainer`), standard M3 `Switch` | `SettingsScreen.kt:247, 307`, `EditExerciseScreen.kt:330-425`, `ExerciseLibraryScreen.kt:249-286` | `DropdownMenu` i Dark mode bruger `#1F1F1F` på `#1F1F1F` kort = **1.00:1 kontrast** (usynlig menugrænse) |
| **3. "SL Sheet Løft"** | `28.dp` top-radius (`IronLogBottomSheet.kt:129`), `16.dp` `SheetSectionShape`, `36.dp` pastel-ikoncirkler (`IronLogSheetHeader.kt:64-85`), `CircleShape` pill-knapper (`IronLogSheetFooter`) | `BrandPickerBottomSheet.kt`, `ExerciseLibraryScreen.kt:336-469`, `IronLogConfirmDialog.kt:60` | Blød consumer-æstetik (`28.dp` + cirkelikoner + pill-knapper) bryder med `"The Heavy Forge Precision Console"` (`DESIGN.md:89`) |

### 1.3 Hvad giver `"The Heavy Forge Precision Console"` (`DESIGN.md:89`) faktisk brugeren?
- **Reelt værdiskabende (bevar og styrk):**
  1. **Høj læsbarhed under træning:** Tydeligt overfladehierarki i Light (`#E9ECF0` baggrund → `#FFFFFF` kort) og kontrolleret luminans i Dark (`#0F0F0F` → `#1F1F1F`), store primære tal og nul blokerende animationer.
  2. **Semantisk haptik (`Haptics.kt:37-115`):** `TouchRole` (`SetComplete`, `PrimaryCommit`, `StepperTick`, `SelectionChange`, `DestructiveArm`) giver fysisk kvittering under svedige fingre uden at skulle kigge på skærmen.
  3. **Tabulære cifre (`tnum`) i sæt-tabeller og timere:** Forhindrer horisontal jitter under nedtælling og sæt-redigering.
- **Kunstig staffage / selvpåført friktion (`[UDFORDRER DESIGN.md:25-56, 89-96]`):**
  1. **Tvungen `JetBrains Mono` (`DataFontFamily`) uden for live sæt/timer:** I `SettingsScreen.kt:230` står `"3:00"` og `"2.5 kg"` i `JetBrains Mono` (`14.sp`), mens `"System"` (`ThemePicker`) og `"18 Oct 2026"` (`Backup`) i samme liste står i `Inter` (`14.sp`). I `IncrementSelector.kt:44` står `"0.25 kg"` i `Mono`, mens `"Hammer Strength"` lige ovenfor står i `Inter`. `InterFontFamily` i `Theme.kt:215-256` har **allerede** `fontFeatureSettings = "tnum"` slået til på alle vægte! At blande to skrifttyper i almindelige formularer og indstillinger skaber visuel uro uden funktionel gevinst.
  2. **`Haze`-blur på bundbaren (`IronLogScaffold.kt:378-472`) giver systemiske layoutfejl:** Fordi `IronLogScaffold` fjerner bund-`innerPadding` fra `NavHost` (`IronLogScaffold.kt:464`) og sender `LocalBottomBarPadding` (`80.dp`) ned i træet for at opnå gennemsigtig blur under bundbaren, skal hver eneste skærm huske at kompensere manuelt — hvilket direkte har smadret FAB'en på både `Library` og `Programs` til `0px` højde (se `S3-01`) og givet manglende bund-padding i `BackupScreen`.

---

## 2. Opgave-Walkthroughs (Klik-tal, Øjets Landing & Friktion)

### Walkthrough 1: Find eller opret en øvelse med brand + increment
1. **Fra Library-tabben (`library-1-light.png`):**
   - **Øjet lander på:** Søgefeltet + 4 filter-chips (`All muscles`, `Barbell`, `Machine`, og en afklippet `"Du..."`-chip) + grupperede sektioner i ulogisk rækkefølge (`Quads`, `Core`, `Back`).
   - **Kritisk blokering ved oprettelse:** Brugeren vil oprette en ny øvelse, men **`+ Create Exercise`-FAB'en er `0px` høj og eksisterer ikke på skærmen** (`S3-01`). Brugeren kan **slet ikke** oprette en ny øvelse fra Library-tabben!
2. **Redigering af eksisterende øvelse med brand (`Back Squat` → `EditExerciseScreen`, `edit-back-squat-1-light.png`):**
   - **Klik 1:** Tap på `Back Squat` i Library. Åbner `EditExerciseScreen`.
   - **Øjet lander på:** De mørkegrå sekundære muskel-chips (`Back`, `Hamstrings` i `#4B5563`, kontrast `7.56:1` mod kortet), som visuelt overdøver den blege primære muskel (`Quads` i `#DBEAFE`, kontrast `1.22:1` mod kortet) (`S3-06`).
   - **Klik 2 + Scroll:** `Target Muscles`-kortet fylder `1007px` (`366dp`) i højden (`bounds="[44,654][1036,1661]"`), så `Brand & Increment (optional)` ligger sammenklappet i bunden (`bounds="[44,2093][1036,2226]"`). Brugeren skal klikke på accordions-rækken og scrolle ned.
   - **Klik 3:** Tap på `Brand`-tekstfeltet (`brand-increment-expanded-light.png`) åbner `Select Brand`-bottom-sheet.
   - **Klik 4–5:** Vælges et custom brand i tekstfeltet `"Custom brand name..."`, er der **ingen `"Done"`/`"Save"`-knap i sheetet** (`EditExerciseScreen.kt:560` har `footer = null`) og ingen `ImeAction.Done` (`S3-08`). Brugeren skal manuelt lukke tastaturet og swipe sheetet væk.
   - **Datatabs-fælde:** Skifter brugeren bagefter `Equipment` fra f.eks. `Machine` til `Barbell` (f.eks. for en `"Eleiko"`-stang, som ellers findes i `brandPresets`!), sletter `EditExerciseViewModel.kt:156` (`val newBrand = if (isMachineOrCable) current.brand else ""`) i stilhed brand-navnet (`S3-05`)!

### Walkthrough 2: Ændr en indstilling (f.eks. Tema eller Default Rest Timer)
1. **Fra Settings-tabben (`settings_settings_0.png`):**
   - **Øjet lander på:** 3 rene sektionskort (`Appearance`, `Workout & Rest Timer`, `Data`).
   - **Friktion 1 (Switch-rækker):** Brugeren trykker på teksten `"Beep when rest ends"` eller `"Duck music when rest ends"`. Intet sker — kun selve switch-tommelfingeren til højre reagerer (`SettingsScreen.kt:129-141`, jf. `S3-13`). Desuden er `"Duck music when rest ends"` kodesat til `isTimerSoundEnabled` (`SettingsScreen.kt:133`), hvilket gør ordlyden tvetydig over for `"Beep when rest ends"` (`S3-12`).
   - **Friktion 2 (Dropdown i Dark mode, `settings_theme-menu_0.png` & `settings_default-rest_0.png`):** Klik på `"System"` eller `"3:00"` åbner en rå M3 `DropdownMenu` (`#1F1F1F`) direkte oven på `IndustrialSectionCard` (`#1F1F1F`) = **1.00:1 kontrast** (`S3-11`). Menuen flyder i ét med kortet uden kant eller adskillelse.

### Walkthrough 3: Tag eller gendan en backup
1. **Fra Settings-tabben (`settings_settings_0.png`):**
   - Under `Data` ser brugeren `Backup & Restore` med undertitlen `"Last backup: Never"` og et **nedadpegende accordion-ikon (`⌄`)** med semantikken `"Expand"` (`S3-10`).
2. **Klik 1 → `BackupScreen` (`backup_backup_0.png`):**
   - I stedet for at folde ud in-place skubber rækken en helt ny skærm ind, der er **75 % tom flade** (`y=828..2050` er blank baggrund) med kun 2 knapper (`Backup Data` og `Restore from File`).
   - På selve `BackupScreen` er oplysningen `"Last backup: ..."` væk (`S3-14`)!
   - Knappen `"Restore from File"` bruger `IronLogTertiaryButton` (`BackupScreen.kt:118`), hvis kant har **1.24:1 kontrast i Light** (`#D1D5DB` på `#E9ECF0`) og **1.86:1 i Dark** (`#374151` på `#0F0F0F`) (`S3-15`).

---

## 3. Flade-gennemgang & Målt Fund-tabel

### 3.1 Appens Skal & Design-System (`IronLogScaffold.kt`, `ScaffoldBars.kt`, `Theme.kt`, `ui/components/`)

**Designintention (3–5 linjer):**
Skallen skal give øjeblikkelig orientering mellem kerneopgaverne uden at stjæle vertikal plads eller introducere layout-bivirkninger i skærmene. Top-baren skal entydigt skelne mellem rod-tabs (ingen tilbagepil) og pushed underskærme (tilbagepil). Design-systemets komponenter (kort, menuer, knapper, typografi) skal opføre sig ens uanset hvilken skærm brugeren står på.

| ID | Sev | Fil:Linje | Målt problem | Retning |
|---|---|---|---|---|
| **S3-01** | **HIGH** | `IronLogButtons.kt:281-288`, `ExerciseLibraryScreen.kt:312`, `TrainingProgramListScreen.kt:239`, `IronLogScaffold.kt:464-467` | **`+ Create Exercise`-FAB (og `+ New Program`-FAB) har `0px` højde og er helt usynlig/utilgængelig.** `IronLogExtendedFab` sætter `.height(48.dp)` *før* `.then(modifier)`. Når `ExerciseLibraryScreen:312` sender `Modifier.padding(bottom = LocalBottomBarPadding.current)` (`80.dp` / `220px`), trækkes `80.dp` padding fra *inden i* den faste `48.dp` boks → højde `0.dp` (fraværende i både screenshot `library-1-light.png` og uiautomator-dump). | Anvend `modifier` *før* `.height(SecondaryActionHeight)` i `IronLogExtendedFab` (`modifier.height(SecondaryActionHeight)...`), eller løft bund-padding ud til `Scaffold`-slot/container frem for ind i knap-komponenten. |
| **S3-02** | **MED** | `BottomNavDestination.kt:72-78`, `IronLogScaffold.kt:382-432` | **5 bund-tabs presser lavfrekvente skærme (`Library`, `Settings`) ind i primær navigation.** Hver tab får kun `216px` (`78.5dp`) bredde, og `Log` (startskærmen) skubbes ind som tab #2. | `[KRÆVER EJERBESLUTNING]` Saml bundnavigationen til 3 (`Log · Programs · Analytics`) eller 4 tabs (hvis `Exercises` bliver historik/PR-hub), og flyt `Settings` til top-bar handling på rod-skærme. |
| **S3-03** | **MED** | `Theme.kt:215-296`, `IncrementSelector.kt:43-44`, `SettingsScreen.kt:230-235`, `DESIGN.md:25-56` | **Typografisk splittelse mellem `JetBrains Mono` og `Inter` i statiske UI-rækker.** `InterFontFamily` (`Theme.kt:215`) har allerede `fontFeatureSettings = "tnum"`, men statiske chips/værdier bruger `DataFontFamily` (`Mono`) side om side med `Inter`-værdier (`"System"`, `"18 Oct 2026"`). | `[UDFORDRER DESIGN.md:25-56]` Brug `Inter` (`tnum`) til alle formularer, chips og indstillingsværdier; reserver `JetBrains Mono` til live sæt-rækker, aktiv rest-timer og numpad. |
| **S3-04** | **MED** | `IronLogRows.kt:400-415`, `SettingsScreen.kt:187, 196` | **`RowChevron` findes kun som accordion-pil (`KeyboardArrowDown`, `0°`/`180°`, `contentDescription = "Expand"`).** Når den bruges på navigationsrækker (`Backup & Restore`, `AI export`), peger pilen nedad (`⌄`) og annoncerer `"Expand"` til skærmlæsere, selvom klikket navigerer til en ny skærm. | Tilføj en dedikeret `RowNavChevron` (`Icons.AutoMirrored.Filled.KeyboardArrowRight`, `contentDescription = null`) til push-navigation, og reserver `RowChevron` til accordions. |

---

### 3.2 Øvelsesbibliotek (`ExerciseLibraryScreen.kt`, `ExerciseLibraryList.kt`, `BrandPickerBottomSheet.kt`, `ExerciseLibraryViewmodel.kt`)

**Designintention (3–5 linjer):**
Når brugeren åbner Øvelsesbiblioteket (eller vælger øvelser til et program), er målet at finde eller oprette den præcise øvelsesvariant på få sekunder. Øjet skal lande på søgefelt + et komplet, ubeskåret filterbånd, efterfulgt af logisk sorterede muskelgrupper hvor grupperede maskin-/kabelvarianter tydeligt skelnes fra enkeltøvelser. I browse-tilstand bør rækken vise brugerens seneste præstation frem for kun udstyrstype.

| ID | Sev | Fil:Linje | Målt problem | Retning |
|---|---|---|---|---|
| **S3-05** | **HIGH** | `ExerciseLibraryScreen.kt:168-171`, `TrainingProgramNavHost.kt:156` | **Tab-rod viser tilbagepil i TopBar.** I `library-1-light.png` har `Exercises`-tabben en tilbagepil øverst til venstre (`bounds="[11,105][143,237]"`), fordi `ExerciseLibraryScreen` altid sender `onBack = onBack` til `CompactIndustrialTopBar` — i modstrid med `SettingsScreen.kt:72` (`onBack = null` på tab-rod). | Sæt `onBack = if (isBatchAddMode) onBack else null` i `ExerciseLibraryScreen.kt:170` (eller når skærmen åbnes som bund-tab). |
| **S3-06** | **MED** | `ExerciseLibraryScreen.kt:250-286`, `FadeEdges.kt:25-39` | **4 af 7 `EquipmentType`-værdier mangler helt i filterbåndet, og 4. chip klippes.** Kun `Barbell`, `Dumbbell` og `Machine` kan filtreres (`ExerciseLibraryScreen.kt:267-285`); `Cable`, `Bodyweight`, `Kettlebell` og `Band` kan slet ikke vælges! Desuden klipper `horizontalFadeEdges(fadeFraction = 0.14f)` (`151px` fade) den 4. chip (`Dumbbell`, `bounds="[945,447][1080,579]"`) midt i ordet `"Du"`. | Eksponér alle aktive `EquipmentType`-filtre (enten i filterbåndet med mindre `fadeFraction = 0.06f` eller som samlet `Muscle & Equipment` filter-sheet). |
| **S3-07** | **MED** | `ExerciseLibraryViewmodel.kt:207` | **Tilfældig rækkefølge af muskelgruppe-sektioner.** `filtered.groupBy { it.exercise.primaryMuscles.firstOrNull() ?: MuscleGroup.CORE }` grupperer i den rækkefølge SQLite returnerer øvelser alfabetisk (`45° Leg Press` gør `Quads` til sektion #1, `Abdominal Crunch` gør `Core` til #2, `Back Extension` gør `Back` til #3 i `library_library-2_0.png`). | Sortér grupperne eksplicit efter `MuscleGroup.entries` (anatomisk standardorden, som allerede bruges i filter-sheetet på `ExerciseLibraryScreen.kt:455`) eller alfabetisk på `displayName()`. |
| **S3-08** | **MED** | `ExerciseLibraryList.kt:409-415` | **Variant-grupperække (`FlatVariantGroupRow`) bruger `⋮` (`MoreVert`, `"Options"`) i stedet for gruppe-indikator.** En grupperække (`"45° Leg Press · Machine · 3 brands"`) viser nøjagtig samme `⋮`-ikon som en enkeltøvelse, men klik på `⋮` åbner ikke en overflow-menu (Favorite/Edit/Delete) — det kalder `viewModel.openBrandPicker(item)`, nøjagtig samme handling som klik på selve rækken! | Erstat `MoreVert` på `FlatVariantGroupRow` med en fremadpegende chevron/sheet-indikator (`RowNavChevron` eller antal-badge), så gruppe-drilldown kan skelnes fra enkeltøvelsers `⋮`-menu. |
| **S3-09** | **MED** | `BrandPickerBottomSheet.kt:118-123` | **Forkert tilgængeligheds-semantik (`Role.Checkbox`) i browse-tilstand.** Når `BrandPickerBottomSheet` åbnes fra Library-tabben (`isSelecting = false`), sættes `role = Role.Checkbox` og `selected = false` på alle rækker, selvom et klik blot navigerer direkte til `EditExerciseScreen`. Skærmlæsere annoncerer `"not checked, checkbox"` på rene navigationsrækker. | Sæt kun `Role.Checkbox`/`Role.RadioButton` når `isSelecting == true`; brug `Role.Button` når `isSelecting == false`. |
| **S3-10** | **MED** | `ExerciseLibraryList.kt:162-172`, `ExerciseLibraryViewmodel.kt:103` | **Træningshistorik hentes fra DB men skjules helt i Library.** `getAllExercisesWithPerformance()` henter `lastWeight`, `lastReps` og `lastPerformedAt`, men `ExerciseLibraryRow` viser kun `"Barbell"`/`"Machine"`. | `[UDFORDRER docs/arkiv/2026-08-09/ledgers/exercise-library/owner_decisions.md:17-18]` Vis `lastPerformanceLabel` i undertitlen (f.eks. `"Barbell · Last: 100 kg × 5"`), når øvelsen har historik. |
| **S3-11** | **LOW** | `ExerciseLibraryViewmodel.kt:89-91, 134-140`, `ExerciseLibraryScreen.kt:97-98`, `TrainingProgramNavHost.kt:141-155` | **Død kode og tabt gem-kvittering.** `savedExerciseName` og `onConsumeSavedExercise` sendes ind i `ExerciseLibraryScreen`, men parametre bruges aldrig i composable-kroppen (ingen snackbar efter gemt øvelse). I ViewModel er `activeOptionsExercise`, `openExerciseOptions` og `closeExerciseOptions` ubrugte. | Forbind `savedExerciseName` til `SnackbarHostState` (eller fjern dead plumbing) og slet `activeOptionsExercise` fra `ExerciseLibraryViewModel`. |

---

### 3.3 Redigér / Opret Øvelse (`EditExerciseScreen.kt`, `EditExerciseViewModel.kt`, `ChipColors.kt`)

**Designintention (3–5 linjer):**
Skærmen er en hurtig stamdata-formular med 4 felter (`Name`, `Target Muscles`, `Equipment`, `Brand & Increment`). Brugeren skal med ét blik kunne se forskel på **Primary** (dominerende visuel vægt) og **Secondary** muskelgrupper i både Light og Dark mode, og kunne indtaste brand + increment på 1–2 tryk uden at scrolle forbi unødige accordions eller miste indtastet data ved skift af udstyrstype.

| ID | Sev | Fil:Linje | Målt problem | Retning |
|---|---|---|---|---|
| **S3-12** | **HIGH** | `EditExerciseViewModel.kt:155-161` vs `EditExerciseScreen.kt:430, 505-514` | **Stille datatab af `brand` ved skift af `EquipmentType`.** UI'et viser `Brand & Increment` for alle udstyrstyper undtagen `BODYWEIGHT` (`EditExerciseScreen.kt:430`), og `brandPresets` indeholder bl.a. `"Eleiko"` og `"Rogue"` (typisk `BARBELL`/`DUMBBELL`). Men `EditExerciseViewModel.kt:156` nulstiller `brand` til `""` hvis `newType` ikke er `MACHINE` eller `CABLE`! | Bevar `current.brand` for alle udstyrstyper hvor `Brand & Increment`-sektionen er aktiv (`newType != EquipmentType.BODYWEIGHT`), ikke kun `MACHINE`/`CABLE`. |
| **S3-13** | **HIGH** | `ChipColors.kt:60-71`, `EditExerciseScreen.kt:352-387`, `Theme.kt:108-109, 141-142` | **Omvendt visuelt hierarki i Light mode og usynlig sekundær chip/badge i Dark mode.** Målt med `uimeasure.py` på `edit-back-squat-1`: I **Light** har `Secondary`-chippen (`#4B5563` på `#FFFFFF` kort) **7.56:1** kontrast med hvid tekst, mens `Primary`-chippen (`#DBEAFE` på `#FFFFFF`) kun har **1.22:1** — sekundære muskler fremstår 6× tungere end den primære! I **Dark** har `Secondary`-chippen (`#1F2937` på `#1F1F1F` kort) kun **1.12:1** kontrast (og `0.dp` border!), og den indre `"Secondary"`-badge (`#262626` på `#1F2937`) har **1.03:1** kontrast (helt usynlig boks). | `[UDFORDRER docs/arkiv/2026-08-09/ledgers/create-exercise/owner_decisions.md:25-35]` Giv **Primary** den stærkeste udfyldning (`BrandBlue` / høj-kontrast accent) og **Secondary** en afdæmpet tonal flade med synlig `1.dp` border (`≥ 3:1` eller tydelig tonal adskillelse i Dark mode) uden indlejret boks-i-boks badge med `1.03:1` kontrast. |
| **S3-14** | **MED** | `EditExerciseScreen.kt:520-596` | **Custom brand-indtastning i `BrandSelector` mangler `"Done"`-handling og har duplikerede klik-noder.** 1) `IronLogBottomSheet` på linje 560 har `footer = null`, og tekstfeltet `"Custom brand name..."` har ingen `KeyboardOptions(imeAction = ImeAction.Done)` — brugeren kan ikke bekræfte et custom brand med ét tryk. 2) På linje 520-549 ligger en klikbar `IconButton` *inde i* et tekstfelt dækket af en klikbar `Box(Modifier.matchParentSize())`, hvilket udløser `NAF="true"` tilgængelighedsadvarsel i `brand-increment-expanded-light.xml` (`bounds="[88,1211][992,1387]"`). | Tilføj `ImeAction.Done` (der lukker sheetet) + en primær `"Done"`-knap eller rydelig luk-handling i `BrandSelector`, og fjern den indlejrede `IconButton` (brug et rent `Icon`), så kun yder-`Box`en er klikbar. |
| **S3-15** | **MED** | `EditExerciseScreen.kt:254-502` | **4 separate kort + sammenklappet accordion presser `Brand & Increment` under folden.** `Target Muscles` alene fylder `1007px` (`366dp`, `bounds="[44,654][1036,1661]"`), og `Brand & Increment` skjules bag et ekstra klik (`brandAndIncrementExpanded`), så det kræver scroll + 4 klik at vælge brand. | Vis `Brand & Increment` åbent (eller kompakt på én linje: Brand-vælger + Increment-chips) når `equipment != BODYWEIGHT`, og reducer vertikal spildplads i `Target Muscles`-chips (`verticalArrangement = 8.dp` frem for `10.dp` + mindre kort-overhead). |
| **S3-16** | **LOW** | `EditExerciseScreen.kt:158, 225`, `EditExerciseViewModel.kt:223-237` vs `ExerciseLibraryList.kt:238` | **Inkonsistent sletning mellem Library og Edit Exercise.** Fra Library (`⋮ → Delete exercise`) kan *alle* øvelser slettes via `softDeleteExercise` (`"Historical logs will be preserved."`). På `EditExerciseScreen` vises slette-ikonet kun hvis `originalIsCustom == true`, med teksten `"This cannot be undone."`. | Ensret slette-reglen og dialogteksten mellem `ExerciseLibraryScreen` og `EditExerciseScreen` (`softDeleteExercise` med bevarelse af historiske logs). |

---

### 3.4 Settings & Backup (`SettingsScreen.kt`, `BackupScreen.kt`)

**Designintention (3–5 linjer):**
Settings er et hurtigt kontrolpanel til app-præferencer og data-eksport/backup. Brugeren skal kunne aflæse nuværende tilstand ved første øjekast, skifte switches ved at trykke hvor som helst på rækken, åbne menuer der visuelt træder frem fra kortet i begge temaer, og tage/gendanne en backup direkte uden at navigere ind på en næsten tom mellem-skærm.

| ID | Sev | Fil:Linje | Målt problem | Retning |
|---|---|---|---|---|
| **S3-17** | **MED** | `SettingsScreen.kt:247, 307` vs `IronLogOverflowMenu.kt:19-45` | **Rå M3 `DropdownMenu` i Settings har `1.00:1` kontrast mod kortet i Dark mode.** Målt med `uimeasure.py` på `settings_theme-menu_0.png` og `settings_default-rest_0.png`: `DropdownMenu` bruger `surfaceContainer` (`#1F1F1F`) direkte oven på `IndustrialSectionCard` (`#1F1F1F`) = **1.00:1** kontrast og `4.dp` hjørner, i strid med `DESIGN.md:127` (`IronLogOverflowMenu` bruger `#2E2E2E` + `16.dp` `SheetSectionShape` + border). | Erstat rå `DropdownMenu` / `DropdownMenuItem` i `ValuePicker` (`SettingsScreen.kt:247`) og `ThemePicker` (`:307`) med `IronLogOverflowMenu` / `IronLogMenuItem`. |
| **S3-18** | **MED** | `SettingsScreen.kt:132-141`, `SettingsViewModel.kt:54-60` | **Tvetydig label `"Duck music when rest ends"` kodesat til `isTimerSoundEnabled`, og ikke-klikbare switch-rækker.** Brugeren præsenteres for to rækker lige under hinanden: `"Beep when rest ends"` (`isTimerBeepEnabled`) og `"Duck music when rest ends"` (`isTimerSoundEnabled`) uden forklaring af forskellen. Samtidig ignorerer hele venstre 80 % af rækken tryk, fordi kun selve `Switch`-komponenten er klikbar. | `[UDFORDRER docs/arkiv/2026-08-09/ledgers/settings/owner_decisions.md:7-20]` Gør hele `IronLogSettingRow` klikbar med `Role.Switch` (`toggleable`) på Settings-skærmen, og præcisér ordlyden/sammenhængen mellem lyd- og audio-ducking-indstillingen. |
| **S3-19** | **MED** | `BackupScreen.kt:100-127`, `SettingsScreen.kt:165-188` | **`BackupScreen` er en 75 % tom underskærm (`y=828..2050` blank), der skjuler `lastBackupAt` og mangler `LocalBottomBarPadding`.** `SettingsScreen:176` viser `"Last backup: <dato>"`, men når man klikker ind på `BackupScreen`, vises datoen slet ikke! | `[KRÆVER EJERBESLUTNING]` **Enten** indlejr `Backup Data` og `Restore from File` direkte i `Data`-kortet på `SettingsScreen` (sparer en hel skærm og et klik), **eller** vis seneste backup-status/tidsstempel tydeligt på `BackupScreen`. |
| **S3-20** | **MED** | `BackupScreen.kt:118-123`, `IronLogButtons.kt:119-145` | **`"Restore from File"` bruger `IronLogTertiaryButton` med `1.24:1` (Light) / `1.86:1` (Dark) kant-kontrast.** `IronLogTertiaryButton` er dokumenteret som *"Third tier for Cancel/Close"* (`IronLogButtons.kt:119`) og bruger `MaterialTheme.colorScheme.outline` (`#D1D5DB` på `#E9ECF0` = **1.24:1** i Light; `#374151` på `#0F0F0F` = **1.86:1** i Dark — begge dumper WCAG 1.4.11 `3:1`). | Brug `IronLogSecondaryButton` (tonal `#ECEEF1`/`#262626` med `outlineVariant`-kant) til `"Restore from File"`, og reserver `IronLogTertiaryButton` til `Cancel`/`Close`. |

---

## 4. Udfordringer af Husregler (`[UDFORDRER fil:linje]`)

1. **`[UDFORDRER DESIGN.md:25-56, 89-96]` — `JetBrains Mono` (`DataFontFamily`) på statiske indstillings- og formularværdier:**
   - **Husregel:** Alle numeriske værdier på tværs af appen skal bruge `DataFontFamily` (`JetBrains Mono`).
   - **Målt evidens:** I `SettingsScreen` (`settings_settings_0.png`) og `EditExerciseScreen` (`brand-increment-expanded-light.png`) optræder `JetBrains Mono` på `"3:00"` og `"0.25 kg"` lige ved siden af `Inter` på `"System"`, `"18 Oct 2026"` og `"Hammer Strength"`. Da `InterFontFamily` (`Theme.kt:215-256`) *allerede* har `fontFeatureSettings = "tnum"` aktiveret på samtlige vægte, giver `JetBrains Mono` i almindelige indstillingsrækker og filter-chips ingen tabulær fordel — kun et uroligt skriftbillede.
2. **`[UDFORDRER docs/arkiv/2026-08-09/ledgers/create-exercise/owner_decisions.md:25-35]` — Sekundære muskel-chips bruger `secondaryContainer` (`#4B5563` / `#1F2937`) + indlejret `"Secondary"`-badge:**
   - **Husregel:** Sekundære muskel-chips skulle bruge `secondaryContainer` med indlejret `"Secondary"`-badge i `surfaceVariant`.
   - **Målt evidens (`uimeasure.py`):** I Light mode har `secondaryContainer` (`#4B5563` på `#FFFFFF`) **7.56:1** kontrast mod kortet, mens `primaryContainer` (`#DBEAFE` på `#FFFFFF`) kun har **1.22:1** — de sekundære muskler stjæler al visuel opmærksomhed fra den primære muskel. I Dark mode har `secondaryContainer` (`#1F2937` på `#1F1F1F`) kun **1.12:1** kontrast og den indre `"Secondary"`-badge (`#262626` på `#1F2937`) har **1.03:1** kontrast (usynlig).
3. **`[UDFORDRER docs/arkiv/2026-08-09/ledgers/exercise-library/owner_decisions.md:17-18]` — Skjul `lastPerformanceLabel` i Øvelsesbiblioteket:**
   - **Husregel:** Undertitlen i Library skulle kun vise udstyrstype (`"Barbell"`), ikke seneste præstation.
   - **Målt evidens:** `ExerciseLibraryViewModel.kt:103` kører allerede SQL-forespørgslen `getAllExercisesWithPerformance()`, men UI'et smider resultatet væk. Resultatet er, at en hel top-level bund-tab (`Library`) har nul informationsværdi om brugerens træning.
4. **`[UDFORDRER docs/arkiv/2026-08-09/ledgers/settings/owner_decisions.md:7-20]` — Kun selve `Switch`-tommelfingeren må være klikbar i Settings:**
   - **Husregel:** Hele rækken må ikke være klikbar af frygt for fejltryk under træning.
   - **Målt evidens:** `SettingsScreen` er en kold konfigurationsskærm (bruges aldrig midt i et tungt sæt), og standard Android M3-ergonomi (`Modifier.toggleable(role = Role.Switch)`) gør hele rækken til touch-target og samler tilgængelighedstræet i én semantisk node.

---

## 5. Bevar / Fjern-liste (`fil:linje`)

### Bevar (fungerer stærkt i kode og på skærm)
- **Semantisk `TouchRole`-haptik (`ui/theme/Haptics.kt:37-115`):** Veldefineret taktil adskillelse mellem `SetComplete`, `PrimaryCommit`, `StepperTick`, `SelectionChange` og `DestructiveArm`.
- **Gruppering af maskin-/kabelvarianter under base-øvelse (`ExerciseLibraryViewmodel.kt:211-244`, `BrandPickerBottomSheet.kt:52-206`):** Samler `45° Leg Press (3 brands)` til én overskuelig række i biblioteket frem for 3 dublerede rækker, med hurtig sheet-udvælgelse.
- **Sektionskort-hierarki i Light mode (`Theme.kt:298-356`, `IndustrialSectionCard.kt:36-78`):** Kontrasten mellem `#E9ECF0` (`LightBackground`) og `#FFFFFF` (`LightSurfaceContainer`) giver klar gruppering uden tunge linjer.
- **Atomisk backup/restore med bekræftelsesdialog (`BackupScreen.kt:46-96`, `IronLogConfirmDialog.kt:35-103`):** Tydelig advarsel før destruktiv database-overskrivning.

### Fjern / Forenkl
- **Fjern `activeOptionsExercise` i `ExerciseLibraryViewmodel.kt:89-91, 134-140`:** Død state uden UI-forbrugere.
- **Fjern den indlejrede `IconButton` i `BrandSelector` (`EditExerciseScreen.kt:536-542`):** Skaber duplikeret klik-node (`NAF="true"`) inde i en allerede klikbar `Box`.
- **Fjern accordions-gemmeleg på `Brand & Increment` (`EditExerciseScreen.kt:259, 439-473`):** Vis sektionen åbent eller kompakt når `equipment != BODYWEIGHT`.
- **`[KRÆVER EJERBESLUTNING]` Fjern `BackupScreen.kt` som selvstændig skærm:** Flyt de 2 knapper (`Backup Data` og `Restore from File`) direkte ind i `Data`-kortet på `SettingsScreen.kt:165-199`, hvor `lastBackupAt` allerede vises.
- **`[KRÆVER EJERBESLUTNING]` Fjern `Settings` (og evt. `Library`) fra bundnavigationen (`BottomNavDestination.kt:53-70`):** Reducér fra 5 til 3–4 bund-tabs, og placér `Settings` som top-bar handling på rod-tabs.

---

## 6. `[UMÅLT]` — Ikke-verificerede tilstande i eksisterende captures
- **`ExerciseLibraryScreen` i `isBatchAddMode = true` (program-byggertilstand med bund-handlingsbar `"Add X Exercises"` og multi-select checkboxes):** Kun rod-tab-tilstanden (`isBatchAddMode = false`) findes i `$SCR/library/`.
- **`ExerciseLibraryScreen` tom-tilstand (`EmptyStates.kt`) ved søgning uden match eller 0 favoritter:** Ikke fanget i `$SCR/library/`.
- **`EditExerciseScreen` opret-ny-tilstand (`exerciseId == null`) og slette-dialog (`showDeleteConfirmDialog == true`):** Kun redigering af seeded øvelse (`Back Squat`, hvor `originalIsCustom == false`) findes i `$SCR/edit-exercise/`.
- **`BackupScreen` restore-bekræftelsesdialog (`pendingRestoreUri != null`) og snackbar-fejl/succes:** Ikke fanget i `$SCR/backup/`.
