<!-- version: 1 -->

# HANDOFF — Create Exercise

- **Screen name:** Create Exercise (samme composable som Edit Exercise)
- **Slug:** `create-exercise`
- **Kode:** `ui/screens/training/exercises/library/EditExerciseScreen.kt` + `EditExerciseViewModel.kt`
- **Dato:** 2026-08-13
- **Runde:** 1/3

## 0. Input-status

| Felt | Værdi |
| --- | --- |
| Enheds-konfidens | **Middel** |
| ADB-status | **Ikke brugt.** Ejeren bad eksplicit om at telefonen ikke måtte røres denne runde. |
| Screenshot-status | 6 stk., leveret af ejeren fra telefonens galleri, 1080×2400 PNG. Alle seks md5-distinkte. |
| UI-dump-status | **Mangler helt.** Ingen `bounds`, `content-desc`, `clickable` eller `focused` at måle på. Al geometri i dette dokument er målt i pixels på billederne eller læst som tokens i koden. |
| Skærmstørrelse | 1080×2400 px |
| Density | 2,75 px/dp (verificeret: `PrimaryActionHeight` 56dp måler 150–154px i `create-exercise-top-lys-foer.png`) |
| Offline-test | Nej. Skærmen skriver kun til Room; ingen netværkskald i `ExerciseRepository`. |
| `dynamicColor` | **Off** (`IronLogTheme(dynamicColor: Boolean = false)`, ingen override). Alle hex-baserede tal nedenfor er derfor gyldige. |

### Usikkerheder

- Målingerne blev oprindeligt taget på en JPEG-udgave af de samme seks captures og er kørt om på PNG'erne. **Hvert eneste tal er identisk** — samme geometri, samme hex-værdier — så komprimering var aldrig en fejlkilde her, og der er intet ±-forbehold på tallene i §2.
- Felt-hairlinen måler `#9C9FA8`, hvor tokenet (`SlateGray` @0,65 over hvid) beregner `#9FA3AC`. På en tabsfri PNG er de tre enheders forskel reel og ikke støj: proben rammer en delvist dækket pixel i en 1dp antialiaseret streg. Begge værdier ligger under 3:1 (2,65:1 målt mod 2,53:1 beregnet), så P1's konklusion er den samme uanset hvilken af dem man regner på.
- Uden UI-dump kan **touch targets ikke aflæses direkte**. De er i stedet udledt af Compose Material3 1.4.0-kilden (`Surface(selected=…)` → `minimumInteractiveComponentSize()`), som er verificeret i `~/.gradle/caches/.../material3-android-1.4.0-sources.jar`. Det er en stærkere kilde end et dump, men det er en anden kilde — sig det, hvis en runde 2 modsiger den.
- Ét screenshot-par (`brandsheet-lys` / `brandsheet-moerk`) er taget FØR brandvalget, `advanced`-parret EFTER. De to viser derfor ikke samme datatilstand, og fluebenet ved den valgte brand i arket er **ikke fotograferet**.

## 1. Executive summary

**Score: 3/5.**

Formen er velbygget: felterne er rigtige, valideringen findes, `BackHandler` fanger utilsigtet exit med en discard-dialog, SAVE ligger i tommelzonen, og kontrasterne er gennemgående langt over gulvet i begge temaer. Det er ikke her problemet ligger.

Problemet er, at **skærmens layout flytter sig under fingeren mens man udfylder den**, og at **det eneste obligatoriske felt er skærmens visuelt svageste**.

**Værste blocker: C1 — chip-gitteret reflower ved hvert valg.** Det er dokumenteret direkte i evidensen: `top-lys-foer` og `top-moerk-foer` viser samme skærm med samme primærmuskel og præcis de samme ti sekundær-chips, men to forskellige rækkeopdelinger, alene fordi der er valgt en anden chip. Den valgte chip vokser med mindst 26dp (18dp flueben + 8dp `HorizontalElementsPadding` fra M3-kilden) plus Bold-vægten, og alt efter den skubbes til en anden række. Under træthed betyder det, at et fejltryk efterfulgt af et hurtigt korrigerende tryk rammer en anden muskelgruppe end den man sigtede på — og den slags fejl opdages først i analytics uger senere.

## 2. Measured findings

Alle tal er målt. Filnavnet efter hvert tal er den evidens det er målt på; er der ingen fil, er det målt på tokens i `Theme.kt` / M3-kilden.

### 2.1 Geometri

| Mål | Værdi | Kilde |
| --- | --- | --- |
| Chip synlig pille-højde | 105px = **38,2dp** | `top-lys-foer.png`, `fill #DBEAFE` |
| Chip layout-højde (touch target) | **48dp** | M3 1.4.0: `SelectableChip` → `Surface(selected=…)` → `minimumInteractiveComponentSize()` |
| Chip rækkeafstand (pitch) | 154px = **56dp** | `top-lys-foer.png`, `rhythm` |
| Synligt lodret mellemrum mellem chips | 50px = **18,2dp** | samme |
| Synligt vandret mellemrum mellem chips | 23px = **8,4dp** | `top-lys-foer.png`, roteret `rhythm` |
| Koden beder om | `Arrangement.spacedBy(8.dp)` **i begge akser** | `EditExerciseScreen.kt:272-273, 323-324, 358-359` |
| SAVE EXERCISE knap | 150px fill = **54,5dp** (token 56dp, resten er antialias) | `top-lys-foer.png` |
| Brand-arkets rækkehøjde | 132px pitch = **48dp** | `brandsheet-lys-foer.png`, `rhythm` |
| Brand-arkets listeloft | `heightIn(max = 280.dp)` | `EditExerciseScreen.kt:537` |
| Brand-listens reelle indhold | 10 rækker × 48dp = **480dp** | `brandPresets` (9) + "None" |

### 2.2 Kontrast — lyst tema

| Element | Måling | Gulv | Status |
| --- | --- | --- | --- |
| Uvalgt chip-label `onSurfaceVariant`/`surface` | 10,31:1 | 4,5 | OK |
| Chip-kant `SlateGray`/`surface` | 4,83:1 | 3,0 | OK |
| **Valgt chips fyld `primaryContainer`/`surface`** | **1,22:1** | — | Se C4 |
| Valgt chip-label `onPrimaryContainer`/`primaryContainer` | 5,49:1 | 4,5 | OK |
| **Name-feltets hvilekant `#9C9FA8`/`surface`** | **2,65:1** | 3,0 (1.4.11) | **FEJL** |
| Name-feltets fyld `surfaceVariant`/`surface` | 1,10:1 | — | bærer intet |
| Brand-feltets fokuskant `primary`/`surface` | 5,17:1 | 3,0 | OK |
| Accordion-summary `primary`/`surface` (11sp) | 5,17:1 | 4,5 | OK |
| SAVE-label `onPrimary`/`primary` | 5,17:1 | 4,5 | OK |
| Valideringsfejl `error`/`surface` (11sp) — **ikke fotograferet** | 4,83:1 | 4,5 | OK |

### 2.3 Kontrast — mørkt tema

| Element | Måling | Gulv | Status |
| --- | --- | --- | --- |
| Uvalgt chip-label `onSurfaceVariant`/`surface` | 6,86:1 | 4,5 | OK |
| Chip-kant `SlateGray`/`surface` | 3,60:1 | 3,0 | OK |
| **Valgt chips fyld `primaryContainer`/`surface`** | **1,51:1** | — | Se C4 |
| Valgt chip-label `onPrimaryContainer`/`primaryContainer` | 8,10:1 | 4,5 | OK |
| **Name-feltets hvilekant `#54575E`/`surface`** | **2,41:1** | 3,0 (1.4.11) | **FEJL** |
| Accordion-summary `primary`/`surface` (11sp) | 4,73:1 | 4,5 | OK (knebent) |
| SAVE-label `onPrimary`/`primary` | 4,82:1 | 4,5 | OK |
| **Arkets flade mod scrimmet side bagved** | **1,14:1** (`#1A1A1A` / `#0A0A0A`) | — | Se M2 |
| Valideringsfejl `error`/`surface` (11sp) — **ikke fotograferet** | 6,29:1 | 4,5 | OK |

## 3. Ergonomi

**Fitts.** Chippernes touch target er 48dp — den påstand, at pillen på 38,2dp er for lille at ramme, holder ikke, og en builder må afvise ethvert ID der bygger på den. Men rækkepitchen er 56dp: 48dp target + 8dp arrangement. Det er 8dp reel luft mellem to targets, og det er over M3's eget minimum. Ingen overlap.

**Til gengæld er de 18,2dp synlige luft ikke bestilt af nogen.** `minimumInteractiveComponentSize()` lægger 10dp usynlig layout-højde omkring hver 38dp-pille, og fordi `spacedBy(8.dp)` gælder layoutboksen og ikke pillen, bliver 8dp i koden til 18,2dp på skærmen — kun lodret. Vandret er der ingen effekt (chipsene er bredere end 48dp), så samme ene tal render som 8,4dp den ene vej og 18,2dp den anden. Gitteret ser løst og utilsigtet ud, og formen bliver ca. **80dp længere** end nogen har bedt om (4+3+3+2 chiprækker × 10dp).

**Thumb zone.** SAVE EXERCISE ligger i en fast bundbar, 990px bred, 56dp høj, med `navigationBarsPadding()` og `imePadding()`. Det er korrekt, og det er skærmens stærkeste enkeltbeslutning.

**Tilbage-knappen** er 48dp (`CompactIndustrialTopBar`), øverste venstre hjørne — uden for tommelrækkevidde, men det er en sekundær handling, og `BackHandler` dækker den primære rute.

## 4. Kognitiv belastning

**Hicks.** Skærmen præsenterer i alt op til **35 chips**: 11 primære muskler, 10 sekundære, 7 equipment, 7 increment. Ingen er grupperet efter noget (`MuscleGroup.entries` er enum-rækkefølge; `toCategory()` findes allerede i `Exercise.kt` og bruges ikke her). Det er acceptabelt for muskler og equipment, hvor listen er kendt udenad. Det er **ikke** acceptabelt for increment, hvor syv talværdier står side om side uden hierarki og hvor kun én af dem nogensinde er relevant for det valgte udstyr.

**Millers lov.** Sektionerne er chunked rigtigt: navn → primær → sekundær → udstyr → brand/increment. Rækkefølgen matcher den mentale model.

**Visuelt hierarki — inverteret.** Målt: det obligatoriske, tomme Name-felt har en 2,65:1-kant. Det valgfri, allerede udfyldte Brand-felt står i fuld `primary` på 5,17:1 med blå label. På `advanced-lys-foer.png` og `advanced-moerk-foer.png` er Brand-feltet det eneste blåindrammede element på skærmen. Det stærkeste signal på skærmen sidder på det felt der betyder mindst.

**Glanceability.** To accordions på samme skærm har to forskellige trailing-behandlinger: Secondary Muscles viser antallet i `titleMedium` (16sp Inter Bold, `primary`) med `RowChevron` (20dp, animeret rotation); Brand & Increment viser en tekstsummary i `labelSmall` (11sp JetBrains Mono Bold, `primary`) med en håndrullet `KeyboardArrowUp/Down` på 18dp uden animation. Direkte synligt ved at holde `top-lys-foer.png` (stort blåt "1") op mod `advanced-lys-foer.png` (lille mono "Gym80").

## 5. HCD-analyse

**User intent.** Flowet er rigtigt bygget til intentionen "jeg står ved en maskine og vil logge den".

**Error prevention — tre huller.**

1. Der er **ingen dublet-kontrol**. `Exercise` har intet unikt indeks på `name`, `ExerciseRepository.insertOrUpdateExercise` kalder rent `insertExercise`, og intet sted i kildetræet slår op på et eksisterende navn. To gange "Bench Press" giver to rækker med hver sin historik og ingen advarsel.
2. **Skjulte felter gemmes stadig.** Fravælger man udstyret igen (`setEquipment` toggler til `null` ved gentryk) eller vælger BODYWEIGHT, forsvinder hele Brand & Increment-kortet — men `uiState.brand` beholder sin værdi, og `saveExercise` skriver den. Brugeren gemmer en brand de ikke længere kan se og ikke længere kan fjerne uden at vælge udstyret igen. Det er ikke kosmetisk: `Exercise.displayName()` er `"$name · $brand"`, så øvelsen dukker op i biblioteket, i AI-eksporten og i CSV'en med en brand brugeren tror de har annulleret.
3. **En død chip.** `IncrementSelector` tegner en ekstra, `selected = true`-chip når værdien ikke matcher et preset — med `onClick = {}`. Den ser trykbar ud og gør intet. Nås af enhver eksisterende øvelse hvis `preferredIncrementKg` ikke er et af de syv presets.

**Feedback.** `errorMessage` nulstilles aldrig efter at snackbaren er vist. `LaunchedEffect(uiState.errorMessage)` genudløses kun når nøglen ændrer sig, så **to identiske gem-fejl i træk viser kun én snackbar** — anden gang sker der intet overhovedet, og brugeren har ingen grund til at tro andet end at det lykkedes.

**Systemstatus.** `isSaving` giver spinner i knappen. Korrekt.

**Accessibility.** Begge accordion-headere er en `Row` med `Modifier.clickable` og uden `Role.Button`, uden `contentDescription` og uden `stateDescription`. Chevronen bærer verbet alene, og `RowChevron` kaldes uden `targetName` — så TalkBack annoncerer to forskellige sektioner med præcis samme ord: "Expand". `IronLogFilterChip` sætter `Role.Checkbox` via M3, hvilket er rigtigt for de multi-select sekundærmuskler og forkert for de tre single-select grupper (primær, udstyr, increment), der semantisk er radioknapper.

## 6. Styrkeløft-evaluering

Skærmen er en opsætningsformular, ikke en sætlogger — 2-sekunders-kravet gælder den ikke, og næsten ingen af de sædvanlige mål er i spil. To ting fra domænet gælder alligevel:

**Increment er den ene rigtige domæne-beslutning på skærmen, og den er begravet.** Værdien styrer hvad `+`/`−` gør i loggeren hver eneste sæt. Den ligger tre betingelser nede: vælg udstyr → ikke bodyweight → fold accordion ud.

**Brand er den anden, og den er begravet dybere.** `displayName()` gør brand til en del af øvelsens identitet, netop fordi et Leg Press på en Matrix og et på en Gym80 ikke er samme løft. Feltet der afgør det, ligger bag samme tre betingelser plus et ark der skal åbnes — og i det ark er 4 af 9 brands under folden.

**Genskin.** Alle labels er over 4,5:1 i begge temaer. Ingen tal på skærmen falder under domænets 7:1-mål, fordi der ikke er nogen kritiske tal på skærmen; "2 kg" i summaryen er en indstilling, ikke en aflæsning.

## 7. Prioriteret action-tabel

| ID | Severity | Screen/Component | Problem | Specification | Success metric |
| --- | --- | --- | --- | --- | --- |
| **C1** | **Critical** | `EditExerciseScreen` — alle fire `FlowRow` | Valg af en chip gør den mindst 26dp bredere og omfordeler alle efterfølgende chips til andre rækker. Bevist: `top-lys-foer` og `top-moerk-foer` har samme 10 sekundær-chips i to forskellige rækkeopdelinger. | Reservér pladsen til fluebenet permanent, så bredden er uafhængig af `selected`: uvalgt chip skal have samme fodaftryk som valgt. Bold-vægten må også ikke ændre bredden. | To screenshots af samme kort med hhv. 0 og 1 valgt chip: hver chip har identisk x-position og identisk rækkenummer i begge. |
| **C2** | **Critical** | `EditExerciseViewModel.saveExercise` / `setEquipment` | Brand og increment gemmes selv når kortet er skjult (udstyr fravalgt eller BODYWEIGHT). Brand indgår i `displayName()`. | Ejerbeslutning påkrævet, se §9 O1. To rene muligheder: (a) nulstil `brand` når `equipment` bliver `null`/BODYWEIGHT, eller (b) hold kortet synligt altid. Vælg IKKE en tredje "ryd kun ved gem". | Vælg Barbell → vælg brand → fravælg Barbell → gem → åbn øvelsen i biblioteket: navnet står uden ` · <brand>`. |
| **P1** | **High** | `EditExerciseScreen` item `name` + `IronLogTextField` | Det obligatoriske tomme felt har 2,65:1 (lys) / 2,41:1 (mørk) hvilekant og er skærmens svageste element, mens det valgfri Brand-felt står i 5,17:1 primary. WCAG 1.4.11 kræver 3:1 for den kant der identificerer kontrollen, og feltets eget fyld bærer intet (1,10:1). | Giv `IronLogTextField` en hvilekant der måler **≥3:1 mod kortets `surface` i begge temaer**. Ret det på feltet, ikke på `outlineVariant`-tokenet — tokenet er korrekt tunet til rækkeadskillere, og fire andre kaldsteder afhænger af den tuning. | `ui-measure contrast` på en pixel-probe af Name-feltets kant i begge temaer: ≥3,0:1. Målt på kanten, ikke på tokenet. |
| **P2** | **High** | `EditExerciseScreen` alle `FlowRow` | `spacedBy(8.dp)` render som 8,4dp vandret og 18,2dp lodret, fordi M3 lægger 10dp usynlig layout-højde om hver 38dp-pille. Formen er ~80dp længere end bestilt og gitteret ser utilsigtet løst ud. | Sæt `verticalArrangement` så det **målte** synlige mellemrum bliver 8dp, dvs. kompensér for de 10dp. Rør ikke `ChipMinHeight` — den er delt med resten af appen — og rør ikke touch targetet. | `rhythm` på Primary Muscle-kortet: rækkepitch ≤ 46dp og synligt mellemrum 8±1dp. Chippens pille stadig 38,2dp. |
| **P3** | **High** | `BrandSelector` — ark-fallbacken | 10 rækker à 48dp = 480dp indhold i en `heightIn(max = 280.dp)`. 4 af 9 brands (Eleiko, Nautilus, Life Fitness, Precor) er under folden, og arkets underkant ligger uden for skærmen, så intet antyder at der er mere. Se `brandsheet-lys-foer.png`: Matrix er sidste synlige. | Lad arkets liste bruge den plads arket har, i stedet for de 280dp der er beregnet til den forankrede menu. `BrandMenuMaxHeight` skal fortsat kun styre `ExposedDropdownMenu`. | Screenshot af åbent brand-ark: enten alle 9 brands synlige, eller en synlig indikation af mere indhold (afskåret række eller scrollbar) ved arkets underkant. |
| **P4** | **High** | `EditExerciseScreen:387-393, 218` | Summaryen sammenligner mod hardkodet `2.5f` i stedet for udstyrets egen default. Dumbbell defaulter til 2,0 (`defaultIncrementKg()`), så et helt urørt dumbbell-kort viser "· 2 kg" og folder sig selv ud. Bevist: `advanced-lys-foer` (Cable, 2,5) viser kun "Gym80"; `advanced-moerk-foer` (Dumbbell, 2,0) viser "Gym80 · 2 kg". | Sammenlign mod `equipment.defaultIncrementKg()` begge steder — både i summary-buildern og i `advancedExpanded`-initialiseringen. | Vælg Dumbbell, rør ikke increment: headeren viser ingen "· 2 kg", og kortet folder sig ikke selv ud. Vælg 2,5 kg med Dumbbell: headeren viser "· 2.5 kg". |
| **P5** | **Medium** | `EditExerciseViewModel` | `errorMessage` nulstilles aldrig. To identiske gem-fejl i træk giver kun én snackbar; anden gang sker intet. | Ryd `errorMessage` når snackbaren er vist. | To fejlgem i træk giver to snackbars. |
| **P6** | **Medium** | `IncrementSelector:34-40` | Fallback-chippen for en ikke-preset værdi har `onClick = {}` — ser trykbar ud, gør intet. | Enten gør den fravælgelig/redigerbar, eller gør den til en ikke-klikbar visning. Ikke en `FilterChip` med tom lambda. | En øvelse med fx 1,5 kg increment: chippen enten reagerer på tryk eller har ingen ripple. |
| **P7** | **Medium** | Begge `IndustrialSectionCard`-accordions | Header-rækken har hverken `Role.Button` eller `stateDescription`; `RowChevron` kaldes uden `targetName`, så TalkBack siger "Expand" om to forskellige sektioner. | Giv header-rækken rolle og udfoldet/sammenfoldet-tilstand, og send sektionsnavnet med til chevronen. | TalkBack på begge headere: sektionsnavnet og tilstanden læses op, og de to headere lyder forskelligt. |
| **P8** | **Low** | De to accordion-headere | Ét kort viser sit trailing-tal i 16sp Inter Bold, det andet i 11sp mono. To behandlinger af samme rolle på samme skærm. | Vælg én. Ejerbeslutning, se §9 O2. | Begge headere bruger samme stil og samme chevron-størrelse. |
| **P9** | **Low** | `EditExerciseScreen:121, 88` | `brandExpanded` er død state; `PrimaryActionHeight` importeres uden at bruges. | Fjern begge. | `assembleDebug` uden nye advarsler. |

Dublet-kontrollen (`Exercise` uden unikt navneindeks) er **bevidst holdt ude af tabellen**. Det er en datamodel-beslutning, ikke en UX-rettelse, og den hører til i §9 O3.

## 8. State-gaps

Ingen af disse er fotograferet. Fire af dem er heller ikke nåelige i ejerens nuværende brug uden at ændre data, og det er noteret hvor.

| Tilstand | Nåelig? | Status |
| --- | --- | --- |
| **Validering: tomt navn** | Ja, ét tryk | **Ikke set.** Kontrast målt på tokens: 4,83:1 lys / 6,29:1 mørk. Fejlteksten er `labelSmall` = **11sp JetBrains Mono** — samme størrelse som "Preferred Increment (kg)". En fejlbesked i skærmens mindste skriftgrad. Skal ses. |
| **Validering: ingen primærmuskel** | Ja | Ikke set. Teksten står under 4 rækker chips, dvs. muligvis under folden efter `animateScrollToItem(0)`. |
| **Discard-dialog** | Ja | Ikke set. Koden ser rigtig ud (`emphasiseDismiss = true`). |
| **`isSaving`** | Ja, men flygtig | Ikke set. |
| **Snackbar ved gem-fejl** | Kun ved DB-fejl | Ikke set. Se P5. |
| **`isLoading` / `LoadingArea`** | Kun i EDIT-tilstand | Ikke set. |
| **EDIT EXERCISE-titlen** | Ja | Ikke set. Samme composable; kun titlen og `loadExercise`-grenen adskiller sig. |
| **BODYWEIGHT valgt** | Ja | Ikke set. Brand & Increment-kortet forsvinder. Direkte relateret til C2. |
| **Udstyr fravalgt igen** | Ja | Ikke set. Samme som ovenfor. |
| **Ikke-preset increment** | Kun med eksisterende data | Ikke set. Se P6. |
| **Forankret dropdown i stedet for ark** | Kræver at feltet ligger ≥280dp over skærmbunden | **Sandsynligvis uopnåelig på denne skærm.** Brand-feltet er sidste kort i en scrollende liste med fast bundbar; begge ark-screenshots viser fallbacken. `ExposedDropdownMenu`-grenen og dens `MenuScrimOverlay` kan i praksis være død kode her. **Verificér inden der bruges tid på den.** |
| **IME åben** | Ja | Ikke set. `imePadding()` er sat både på `Surface` og på knappen. |
| **Large text / font scale** | Ja | Ikke set. Høj risiko: chip-labels har ingen `maxLines`, og kort-titlerne har `maxLines = 1` + Ellipsis, så "Secondary Muscles (optional)" er en oplagt kandidat til at blive klippet ved 1,3×. |
| **TalkBack** | Ja | Ikke set. Se P7. |
| **First-run / tomt bibliotek** | N/A | Skærmen har ingen datafhængighed. |
| **Offline** | N/A | Kun Room. |

## 9. Åbne ejerbeslutninger

Disse må builderen **ikke** afgøre selv (CLAUDE.md regel 16).

- **O1 (blokerer C2).** Skal en brand ryddes når udstyret fravælges, eller skal Brand & Increment-kortet altid være synligt? Første mulighed kan slette noget brugeren har skrevet; anden gør en tom formular længere. Der er ikke et rigtigt svar uden ejeren.
- **O2 (blokerer P8).** Hvilken trailing-stil vinder på accordion-headere — det store tal eller den lille mono-summary?
- **O3.** Skal appen overhovedet forhindre to øvelser med samme navn+brand? I dag kan det lade sig gøre, og historikken deles ikke. Det er en datamodel-ændring, ikke en UX-rettelse.

## 10. Acceptkriterier

Ét kriterium pr. ID. Hvert kriterium skal kunne afgøres af QA uden at spørge.

- **AC-C1** — To screenshots af Primary Muscle-kortet, ét uden valg og ét med "Shoulders" valgt. Hver af de 11 chips har samme venstrekant (±2px) og samme rækkenummer i begge. Målt med `left-edge` eller `rhythm`, ikke ved at se på det.
- **AC-C2** — Efter ejerens valg i O1: den valgte adfærd er observeret end-to-end på en gemt øvelse, ikke kun i koden.
- **AC-P1** — Pixel-probe på Name-feltets hvilekant i begge temaer ≥ 3,0:1 mod kortets `surface`. Feltet i fejltilstand skal fortsat kunne skelnes fra hviletilstand.
- **AC-P2** — `rhythm` på Primary Muscle-kortet: pitch ≤ 46dp, synligt mellemrum 8±1dp, pille stadig 38,2dp ±1dp.
- **AC-P3** — Screenshot af åbent brand-ark hvor enten alle 9 brands er synlige, eller underkanten viser en afskåret række.
- **AC-P4** — Screenshot af Brand & Increment-headeren med Dumbbell valgt og increment urørt: ingen "· 2 kg", kortet foldet sammen. Plus ét med 2,5 kg valgt på Dumbbell: "· 2.5 kg" står der.
- **AC-P5** — To gem-fejl i træk giver to snackbars.
- **AC-P6** — Ikke-preset increment: chippen har enten en virkning eller ingen ripple.
- **AC-P7** — TalkBack-udskrift af begge accordion-headere, med sektionsnavn og tilstand, forskellige fra hinanden.
- **AC-P8** — Begge headere har samme trailing-stil og samme chevron-størrelse.
- **AC-P9** — `./gradlew assembleDebug` uden nye advarsler.

Kontrast-AC'er (**AC-P1**) verificeres i **begge** temaer.

## 11. Verification plan

1. Builder implementerer efter godkendt PLAN og logger hvert ID i `docs/create-exercise/implementation_log.md`, også de fravalgte.
2. Ejeren afgør O1–O3; svarene skrives ind i `docs/create-exercise/owner_decisions.md` **samme tur de gives**.
3. QA kører `./gradlew testDebugUnitTest` og `assembleDebug` og læser diff mod koden på disk.
4. Reviewer verificerer mod de filnavne der står i `docs/create-exercise/review-evidence.md`. Runden lukker ikke på en delmængde.

## 12. Review history

| Runde | Dato | Resultat |
| --- | --- | --- |
| 1 | 2026-08-13 | ANALYSÉR uden enhed, på seks ejer-leverede screenshots. 11 ID'er, 3 ejerbeslutninger. Ingen UI-dump. |
