# Delrapport A — Global skal, navigation, timer-bar og designsystem

Startcommit: `b6c8c9c8` (gren `redesign`). Kilder: 26 goldens i område A (52 PNG, begge temaer), `nav/`, `ui/theme/`, `ui/components/`, `DESIGN.md`, `PRODUCT.md`, samt én tværgående golden fra hvert af område B–E (`workout-calendar`, `log-editing-topbar-menu`, `program-list-populated`, `exercise-library`, `settings`, `shell-progress-*`). Stier i `fil:linje` er relative til `app/src/main/java/com/example/mymenuapp/`, medmindre andet står. Skala på goldens: 440 dpi = 2,75 px/dp.

Skills: `ui-measure` (kontrast og pixelmåling, `uimeasure.py contrast/probe` + egne pixelscan med Pillow) · fravalgt: `ux-review` (kræver telefon/ADB og skriver handoff — her er kun læsning af goldens tilladt), `canvas`/`golden-godkendelse` (ikke relevant).

---

## 1. Områdeafsnit

### 1.1 Skallen og det lodrette pladsbudget (§4.2)

`IronLogScaffold` stabler op til seks faste lag på Today. Tallene nedenfor er taget fra koden og kontrolleret mod goldens:

| Lag | Højde | Kilde | Synlig når |
|---|---|---|---|
| Topbar (`CompactIndustrialTopBar`) | 56 dp (+ statusbar) | `ui/components/CompactIndustrialTopBar.kt:42` | altid på Today |
| `DateStrip` | 82 dp (74 dp celle + 8 dp) | `DateStrip.kt:115,209` | intet kort foldet ud |
| `RotationVolumeBar` | 24 dp (16 dp linje + 8 dp) | `WorkoutCalendarComponents.kt:198-210` | intet kort foldet ud og side = i dag |
| `RestTimerBar` | 80 dp (72 dp pille + 8 dp) — målt 198 px + 22 px i `k1-resttimer` | `nav/ScaffoldBars.kt:152,232-234` | timer kører og numpad lukket |
| `FinishWorkoutBar` | 68 dp (52 + 2×8) | `nav/ScaffoldBars.kt:88-91` | ≥ 1 logget sæt og numpad lukket |
| Bundnavigation | 80 dp — målt 220 px i `nav-bottom` | `nav/IronLogScaffold.kt:351` | intet kort foldet ud |

- **Oversigt (kort foldet sammen, timer kører, ≥ 1 sæt):** 56 + 82 + 24 + 80 + 68 + 80 = **390 dp** fast krom. På 873 dp-referencen minus ca. 48 dp systembarer `[SKØN]` er der ~435 dp tilbage (50 %); på en 640 dp-telefon ~200 dp, dvs. knap tre sammenklappede kort à 64 dp (`CollapsedExerciseCardHeight`, `ui/theme/Theme.kt:342`). → **UX-A01**.
- **Logning (kort foldet ud):** dato, muskellinje og bundnav skjules (`WorkoutCalendarScreen.kt:212-220`, `IronLogScaffold.kt:409-420`), så det faste er 56 + 80 + 68 = **204 dp**. Det er rimeligt; men to af de tre lag (timer og afslut) står og skifter højde under tommelen → **UX-A02**.
- **2,0× skrift (`shell-today-2x`):** målt topbar 0–178 px (65 dp), timer-pille 1831–2191 px (131 dp) + 8 dp, afslut-knap 2235–2378 px (52 dp) → 207 dp bundkrom; indholdet får 601 dp. Timeren stabler korrekt (`ScaffoldBars.kt:155`), og intet klipper.
- **Numpad åben:** timer- og afslut-bar skjules (`IronLogScaffold.kt:171`, `:436-437`), og tiden flytter op som pille i topbaren (`IronLogScaffold.kt:310,461-477`). Godt greb — men testene, der skal bevise at numpaden passer, regner med en stak der aldrig findes → **UX-A07**.

Hviletimeren er funktionelt solid (frame-baseret fremdrift fra deadline, `ScaffoldBars.kt:361-382`; puls kun de sidste 3 s og kun med bevægelse slået til, `:204-208`), men den kommunikerer dårligt sine to vigtigste ting: hvad preset-knappen faktisk ændrer (**LOGIC-A01**) og at hvilen er slut (**UX-A03**). Handlingsknapperne er appens mest brugte kontroller under et pas og har den laveste tekstkontrast i skallen (**A11Y-A01**).

Topbaren viser det aktive programs *nuværende* blok/uge på enhver dato, og mister datoen, når et kort foldes ud på en anden dag end i dag (**LOGIC-A02**). Today har desuden et helt andet hoved end de tre andre faner (**UX-A04**), og fane-markeringen følger ikke reglen "fremhæv fanen man kom fra" i builderens øvelsesvalg (**UX-A05**). `Finish workout` er fra første sæt den visuelt tungeste flade på skærmen (**UX-A06**).

### 1.2 Evaluering af designsystemet (§3 / §4.1)

**Farver.** Paletten er stram og velbegrundet: én blå hue i to mætninger, `tertiary` til fremgang, `surfaceTint = Transparent` og tonale trin. De målte par holder generelt (nav 5,28/6,13:1, snackbar-handling 4,73:1, muskellinje 6,35/7,88:1, chip-kant 4,31/5,28:1). Mørkt og lyst tema er ligeværdige; lyst tema er afhængigt af skygge + hairline, fordi kort mod baggrund kun måler 1,16:1 (mørkt 1,13:1) — det er bevidst og virker i goldens. Svaghederne er brugen, ikke paletten: blå bruges også til ikke-handlinger (timeraflæsning i `primary`, `TextBlue`-kickers på steppere, "Today"-label i `primary` i stedet for `navigationBlue`), og "færdig" er blå i datostriben men grøn i sæt-rækken (**DS-A07**). Signal-tints for WARNING/DANGER i lyst tema (12 % alfa) er tæt på neutral grå i `tokens-light` — teksten bærer betydningen, så det er acceptabelt.

**Typografi.** Én variabel font med tre vægte og `tnum` overalt er en stærk, konsekvent base. Skalaen er tungt besat i toppen (36/32/28/24/22/20/18) og sammenpresset i bunden (16/14/13/12), plus to ekstra 12 sp-stilarter uden for skalaen (**DS-A09**). `tokens`-golden dokumenterer ikke `displayLarge`, `displaySmall`, `headlineMedium/Small` eller nogen farveroller ud over signaler (indgår i **UX-A07**).

**Komponentbibliotek.** `ui/components/` er reelt brugt og veldokumenteret i kommentarer (stepper med repeat-hold og semantik, `IronLogConfirmDialog`, `IronLogBottomSheet` med sticky footer, `IronLogSelectableRow`, `SetStatusShape`). Men biblioteket har ikke fået lov at være eneste vej: to skærmhoveder og to tilbage-pile (**DS-A01**), to ikonbiblioteker (**DS-A02**), elleve hjørneradier (**DS-A03**), tre modstridende chip-regler (**DS-A04**), fem knapvarianter mod tre beskrevne (**DS-A05**) og ni snackbar-værter med hver sin afstand (**DS-A06**).

**`DESIGN.md` som dokument.** Den er detaljeret, men flere steder forældet eller selvmodsigende i forhold til koden (**DS-A08**). Det er det alvorligste systemproblem: en builder, der følger `DESIGN.md` bogstaveligt, bygger forkert.

**Bevægelse.** `Motion.kt` har to fjedre og `motionEnabled()`. Alle `AnimatedVisibility`-barer i skallen bruger Compose-standarder (ikke tokens), men følger systemets animationsskala via Compose' egen `MotionDurationScale`, så "fjern animationer" virker også dér. Ingen animation blokerer input. Problemet er, at barerne animerer *højde* omkring det sted, man logger (**UX-A02**), og at `DESIGN.md` påstår, at reduceret bevægelse ikke er implementeret (**DS-A08**). Selve oplevelsen er `[UMÅLT]`.

**Konsistens på tværs (én golden pr. område).** Today (`workout-calendar`, `log-editing-topbar-menu`): 18 sp topbar-titel, ingen sektionsoverskrifter. Program (`program-list-populated`) og Exercises (`exercise-library`): 32 sp rodhoved, kort med skygge + kant i lyst tema, FAB i 12 dp ved siden af pill-knapper. Settings (`settings`): 22 sp hoved med Lucide-chevron, versal-overlines (`APPEARANCE`). Progress (`shell-progress-*`): 32 sp hoved, tre forskellige knapstile på én tom skærm. Sektionsoverskrifter findes altså i tre former (versal overline, `titleMedium` fed, ingen). Farveroller og typografiske tokens er de samme overalt — inkonsistensen sidder i komponentvalget.

### 1.3 Semantik i skallen (§4.4)

Bundnavigationen bruger M3's `NavigationBarItem` (rolle og valgt-tilstand følger med; ikoner har `contentDescription = null`, fordi labelen bærer navnet, `IronLogScaffold.kt:610-614`). Timerens tal har `contentDescription "Rest time remaining …"` uden live-region (`ScaffoldBars.kt:227`) — rigtigt valg, så TalkBack ikke læser hvert sekund. Timerknapperne har egne beskrivelser (`:261,301,308`). Topbarens titel er `heading()` (`CompactIndustrialTopBar.kt:67`). Overflow-menuens punkter har ikoner med `null`-beskrivelse og tekst — fint. Stepperens repeat-gren sætter selv `Role.Button`, `disabled()` og `onClick` (`IndustrialStepper.kt:189-196`). Intet P1-fund i semantikken; TalkBack-oplevelsen er `[UMÅLT]`.

---

## 2. Fundregister

### UX-A01 · P1 · Pladsbudget: 390 dp fast krom på Today-oversigten
- **Goldens:** `k1-datestrip-*`, `k1-musclebar-*`, `k1-resttimer-*`, `nav-bottom-*`, `workout-calendar-*`, `shell-today-2x-*`.
- **Kode:** `nav/IronLogScaffold.kt:326-372` (bundkolonnen timer → afslut → nav), `:270-323` (topbar); `ui/screens/training/log/WorkoutCalendarContent.kt:115-135` (dato, partial-banner, muskellinje); højder: `ScaffoldBars.kt:88-91,152,232-234`, `DateStrip.kt:115`.
- **Sikkerhed:** Påvist (kode + målte barhøjder); restplads på 640 dp er `[SKØN]` (systembarer antaget 48 dp).
- **Observation/problem/konsekvens:** Når intet kort er foldet ud, timeren kører og ét sæt er logget, er 56 + 82 + 24 + 80 + 68 + 80 = 390 dp låst. På en 640 dp-telefon er der ~200 dp til øvelseslisten. Løfteren, der mellem sæt vil se "hvad er det næste", ser to-tre kort og fire barer. `PartialDayBanner` kan lægge yderligere oven i.
- **Løsning:** (1) Slå `RestTimerBar` og `FinishWorkoutBar` sammen til ét 72 dp-slot: mens timeren kører `[tid][+30][Skip]`; ellers `Finish workout` (sparer 68 dp, og afslut findes allerede i topbarens menu, `IronLogScaffold.kt:494-516`). (2) Flyt muskellinjen ind i `DateStrip`'s nederste 8 dp eller i topbarens undertitel på i dag (sparer 24 dp). Samlet ~92 dp, dvs. +45 % liste på 640 dp `[SKØN]`.
- **Omfang:** M.

### UX-A02 · P2 · Bundkrom skifter højde under tommelen
- **Goldens:** `k1-resttimer-*`, `log-finish-blocked-*`, `shell-today-2x-*` (barer, ikke overgangen).
- **Kode:** `nav/IronLogScaffold.kt:171` (`timerBarVisible = isRunning && !isNumpadOpen`), `:200-201` + `:436-437` (afslut-bar), `:328,343,351` (`AnimatedVisibility` med standard expand/shrink); på Today får indholdet `innerPadding` inkl. barerne (`:375-376`).
- **Sikkerhed:** Påvist (kode); følelsen `[UMÅLT]`.
- **Observation/problem/konsekvens:** Første logget sæt starter timeren (+80 dp) og viser afslut-baren (+68 dp) samtidig; hvert tryk på en celle åbner numpaden og fjerner begge (−148 dp); når timeren slutter, forsvinder 80 dp igen. Listens viewport skrumper og vokser altså 148 dp flere gange pr. sæt. Rækken man lige trykkede på flytter sig, og et tryk midt i overgangen kan lande på den forkerte række.
- **Løsning:** Reservér ét fast bundslot under et aktivt pas (følger af UX-A01's sammenlægning) og skift indholdet med crossfade i samme højde i stedet for `expandVertically`. Numpaden kan lægge sig *over* slottet i stedet for at få barerne til at forsvinde.
- **Omfang:** M.

### UX-A03 · P2 · Hvilens afslutning er usynlig på skærmen
- **Goldens:** `k1-resttimer-*` (kun løbende tilstand; ingen golden for 0:00/overtid).
- **Kode:** `nav/IronLogScaffold.kt:171` (baren er bundet til `isRunning`), `:192-196` (kun haptik `ALERT` ved slut); `ScaffoldBars.kt:352` (puls kun 1–3 s).
- **Sikkerhed:** Påvist (kode).
- **Observation/problem/konsekvens:** Ved 0 forsvinder baren. En løfter, der kigger på telefonen 20 s efter hvilen sluttede, ser ingen spor af den: ikke "hvile slut", ikke hvor længe siden. Haptik og notifikation går tabt i et larmende center eller med telefonen i lommen.
- **Løsning:** Behold baren efter 0 og tæl op i `onSurfaceVariant` ("+0:23"), med `Skip` omdøbt til `Done`; skjul den først ved næste loggede sæt eller efter fx 3 min.
- **Omfang:** S.

### LOGIC-A01 · P2 · Timerens preset skriver den globale standard og genstarter hvilen
- **Goldens:** `k1-resttimer-*`, `log-rest-timer-presets-*` (B), `settings-*` (E: "Default rest — Used when an exercise has no own rest").
- **Kode/kaldsvej:** `ScaffoldBars.kt:257-263` (knappen "`2:30 ▾`" viser `formatRestTime(totalDuration)`, dvs. denne hviles samlede længde inkl. +30) → `:288-291` `onPresetSelected` → `nav/IronLogScaffold.kt:122-127` → på Today `WorkoutSessionViewModel.kt:293-299` `startRestTimer(seconds, persistAsDefault = true)` → `userPrefsRepository.setRestTimerSeconds(seconds)` + `timerManager.startTimer(seconds)`; på andre faner `nav/ScaffoldTimerViewModel.kt:38-42` gør det samme.
- **Sikkerhed:** Påvist (kode).
- **Observation/problem/konsekvens:** Knappen ligner "denne hviles længde", men et valg (a) genstarter nedtællingen fra det fulde preset (1:42 tilbage → vælg 2:00 → 2:00 igen) og (b) ændrer stille Settings' standardhvile — også når den aktuelle øvelse har sin egen hviletid og derfor ikke bruger standarden. Effekten viser sig først på en anden øvelse eller en anden dag.
- **Løsning:** Lad menuen kun ændre denne hvile ("Rest 2:00 from now"); flyt "gør til standard" til et eksplicit menupunkt eller kun til Settings. Overskriv menuen med "This rest", så valget er forståeligt.
- **Omfang:** S.

### LOGIC-A02 · P2 · Topbaren viser nuværende blok/uge på gamle datoer og taber datoen
- **Goldens:** `nav-topbar-*`, `log-editing-topbar-menu-*` (B).
- **Kode/kaldsvej:** `ui/screens/training/log/WorkoutSessionObservers.kt:350-369` (`getActiveProgramFlow()` → `activeProgramPeriodization`, uafhængig af side-dato) → `nav/IronLogScaffold.kt:272-303` (titel = programnavn, undertitel = blok · uge; `dateLine` indeholder kun "Today" når siden er i dag *og* kortet er foldet ud, ellers kun dagtype).
- **Sikkerhed:** Påvist (kode).
- **Observation/problem/konsekvens:** Åbner man et pas fra tre uger siden (Accumulation uge 1), står der fx "Intensification · Wk 3 · Push A" og det nuværende programs navn — også hvis passet blev lavet i et andet program. Når kortet er foldet ud, er `DateStrip` skjult (`WorkoutCalendarContent.kt:115`), og på andre dage end i dag står datoen ingen steder. Man kan redigere et gammelt pas uden at kunne se hvilken dag det er.
- **Løsning:** Når `currentPageDate != today`: undertitel = "Tue 21 Oct · Push A" (dato altid med, når striben er skjult) og blok/uge udelades, medmindre passet selv bærer et snapshot af blok/uge.
- **Omfang:** S.

### UX-A04 · P2 · Today har et andet hoved og et andet navn end de øvrige faner
- **Goldens:** `nav-topbar-*`, `workout-calendar-*` vs. `program-list-populated-*`, `exercise-library-*`, `shell-progress-inset80-*`.
- **Kode:** `nav/IronLogScaffold.kt:274-279,456-459` (`CompactIndustrialTopBar`, `titleLarge` 18 sp, titel = programnavn eller "Workout") vs. `ui/components/IronLogScreenHeader.kt:72` (`IronLogRootHeader`, `displaySmall` 32 sp, brugt af `TrainingProgramListScreen.kt:233`, `ExerciseLibraryScreen.kt:272`, `ProgressScreen.kt:161`); fanelabel "Today" i `nav/BottomNavDestination.kt:20`.
- **Sikkerhed:** Påvist.
- **Observation/problem/konsekvens:** Fanen hedder "Today", hovedet hedder "Upper Lower" eller "Workout", i 18 sp; de tre andre faner viser fanens navn i 32 sp. Settings-tandhjulet sidder samme sted, men Today har desuden et Material-`MoreVert`. Brugeren får to visuelle sprog for "rodskærm".
- **Løsning:** Ét rodhoved for alle fire faner: kompakt 56 dp-variant (Today har brug for pladsen, og de andre faner vinder 8–24 dp), titel = fanens kontekst ("Today" / "Tue 21 Oct"), undertitel = program · blok. Slår sammen med DS-A01.
- **Omfang:** M.

### UX-A05 · P2 · Bundnavigationen markerer "Exercises" i builderens øvelsesvalg
- **Goldens:** ingen (tilstanden har ingen golden — `Test`).
- **Kode/kaldsvej:** `ui/screens/training/program/create/ProgramBuilderScreen.kt:230` `navigate(Screen.ExerciseLibrary(isSelectionMode = true))` → `nav/IronLogScaffold.kt:256-258` (`selectedTab = Library`, fordi destinationen er `ExerciseLibrary`) og `:409-420` (baren er synlig, da ruten hverken er standalone eller builder). `DESIGN.md:292` regel 10: "fremhæver fanen man kom fra".
- **Sikkerhed:** Påvist (kode). Søgning: `isSelectionMode = true` findes kun i `ProgramBuilderScreen.kt:230`.
- **Observation/problem/konsekvens:** Man står i Program, trykker "tilføj øvelse", og fanen springer visuelt til Exercises. Trykker man så på "Program" for at komme tilbage, popper navigationen hele stakken til start (`IronLogScaffold.kt:359-365`) — valget og evt. ugemte builder-ændringer forlades `[UMÅLT]` for det sidste.
- **Løsning:** Skjul bundnav i `isSelectionMode` (det er et fokusflow med egen "Add"-handling), eller lad `selectedTab` se på `previousBackStackEntry`, når `isSelectionMode == true`.
- **Omfang:** S.

### UX-A06 · P2 · `Finish workout` er den tungeste flade under hele passet
- **Goldens:** `shell-today-2x-*`, `log-finish-blocked-*` (B).
- **Kode:** `nav/ScaffoldBars.kt:84-92` (fuld bredde, `primary`-fyld, 52 dp) synlig fra første sæt (`IronLogScaffold.kt:436-437`); samme handling i topbarens menu (`IronLogScaffold.kt:494-516`).
- **Sikkerhed:** Påvist (golden + kode); adfærdskonsekvens `[SKØN]`.
- **Observation/problem/konsekvens:** Fra sæt 1 af 20 er den største blå flade på skærmen en knap, man først skal bruge til sidst; den ligger 16 dp under `Skip`. Øjet trækkes væk fra sæt-rækken. (Trykket åbner survey-arket, så fejltryk er ikke destruktive.)
- **Løsning:** Tonal/outline-stil (`IronLogSecondaryButton`) indtil `allSetsLogged`, derefter fuld `primary` med teksten "All sets logged · Finish workout" (`ScaffoldBars.kt:98`), som allerede findes. Kombinér med UX-A01's fælles slot.
- **Omfang:** S.

### UX-A07 · P2 · (Test/Testdata) Ingen golden viser den rigtige skal; fit-testen måler en umulig stak
- **Goldens:** `nav-bottom-*`, `nav-topbar-*`, `shell-today-2x-*`, `numpad-fit-*` (B), `tokens-*`.
- **Kode:** `grep -rn "IronLogScaffold(\|hazeState\|HazeState" app/src/test` → 0 træffere: hverken skallen samlet eller Haze-bundbaren (`IronLogScaffold.kt:589-601`) er nogensinde renderet; `nav-bottom` bruger den ikke-Haze-gren (`surfaceContainer` 0,85). `app/src/test/.../screenshots/NumpadFitTest.kt:280-336` stabler numpad + `RestTimerBar` + `FinishWorkoutBar`, som i appen aldrig er synlige samtidig (`IronLogScaffold.kt:171,437`); konstanten `timerBarHeight = 56.dp` (`NumpadFitTest.kt:83`) er 24 dp under den målte 80 dp. `nav-topbar`-fixturen viser "Hypertrophy · W3 · Today" — appen kan ikke producere "Hypertrophy" (`domain/BlockType.kt:24-` har Accumulation/Intensification/…) eller "W3" (`ui/components/Formatters.kt:40-41` giver "Wk 3"). `tokens` mangler fire typografislots og alle M3-farveroller.
- **Sikkerhed:** Påvist.
- **Konsekvens:** Pladsbudgettet (UX-A01) og Haze-barens læsbarhed over indhold er aldrig set i en test; den grønne fit-port beviser en tilstand, brugeren ikke møder.
- **Løsning:** Én skal-golden pr. tilstand (oversigt, logning, numpad) med `IronLogScaffold` og en fake `NavHost`; ret `NumpadFitTest` til at måle den stak, der faktisk vises med numpad åben (kun topbar); brug `formatPeriodizationTag` i fixturen.
- **Omfang:** M.

### A11Y-A01 · P1 · Timerknappernes tekst under 4,5:1 i begge temaer
- **Goldens:** `k1-resttimer-*`, `shell-today-2x-*`, `log-rest-timer-presets-*`.
- **Kode:** `nav/ScaffoldBars.kt:322-334` (`containerColor = surfaceContainerHighest`, `contentColor = primary`, tekst `labelLarge` 14 sp/650, `IronLogButtons.kt:186`).
- **Sikkerhed:** Påvist (token + pixelprobe: knapfyld `#D5DBE3`/`#30363F`, glyf `#1560D0`/`#4C9AFF` i `k1-resttimer`).
- **Observation/problem/konsekvens:** "+30", "Skip" og "2:30 ▾" måler **4,17:1** (lys) og **4,27:1** (mørk). 14 sp/650 er ikke "stor tekst" (kræver ≥ 18,66 px fed), så kravet er 4,5:1. Det er de kontroller, der trykkes oftest mellem tunge sæt, ofte i skarpt lys. Fyldet skiller sig samtidig kun 1,08:1 / 1,17:1 fra pillen, så kanten (3,49 / 4,07:1) bærer hele knapformen.
- **Løsning:** Tekst i `onSurface` (eller `onPrimaryContainer` på `primaryContainer`-fyld, 8,88/10,28:1) og drop den egen kant — det er også, hvad `DESIGN.md:276` beskriver ("`IronLogSecondaryButton` uden egen kant"). Alternativt fyld = `surfaceContainerHigh` (pillens egen) og `primary`-tekst: 4,50/5,00:1.
- **Omfang:** S.

### A11Y-A02 · P2 · Muskellinjen afkortes ved 1,3× på 360 dp — testen er grøn alligevel
- **Goldens:** `k1-musclebar-360dp-*` (viser "Chest 2/8 · Triceps 4/4 · Back 6/12 · Quads 1...").
- **Kode:** `ui/screens/training/log/WorkoutCalendarComponents.kt:198-210` (`maxLines = 1`, `TextOverflow.Ellipsis`); testen `app/src/test/.../ui/components/TrainingBarsScreenshotTest.kt` "muscle bar is one line within the screen at 360dp" finder noden på dens fulde tekst og tjekker kun højre kant ≤ 360 dp.
- **Sikkerhed:** Påvist (golden).
- **Konsekvens:** Den sidste muskel — og med 6–9 muskler flere — forsvinder uden spor for brugere med større skrift eller smal telefon; testen kan ikke opdage det, fordi den måler noden, ikke den viste tekst.
- **Løsning:** `FlowRow` med én chip/tekst pr. muskel, eller vis kun muskler under mål ("Chest 2/8 · Back 6/12 +2 met"); vend testen om til at kræve `!hasVisualOverflow` (fx via `onTextLayout`).
- **Omfang:** S.

### DS-A01 · P2 · To skærmhoveder og to tilbage-pile
- **Goldens:** `nav-topbar-*`, `settings-*`, `backup-*`, `shell-ai-export-2x-*`.
- **Kode:** `ui/components/CompactIndustrialTopBar.kt:49` (`Icons.AutoMirrored.Filled.ArrowBack`, 20 dp; brugt af Today, `BackupScreen.kt:246`, `AiExportScreen.kt:287`, `ExerciseLibraryScreen.kt:250`) vs. `ui/components/IronLogScreenHeader.kt:50` (`Lucide.ChevronLeft`, 22 dp; Settings `SettingsScreen.kt:85`, `VolumeCockpitScreen.kt:166`).
- **Sikkerhed:** Påvist.
- **Konsekvens:** Settings → Backup skifter tilbage-glyf, størrelse og venstre-indryk (4 dp vs. 8 dp start, `CompactIndustrialTopBar.kt:43` / `IronLogScreenHeader.kt:41`). Små forskelle, men de gør appen "samlet af dele".
- **Løsning:** Én header-komponent med to størrelser (rod/under-skærm), Lucide-chevron overalt. Følger UX-A04.
- **Omfang:** M.

### DS-A02 · P2 · To ikonbiblioteker side om side
- **Goldens:** `nav-topbar-*` (fyldt `MoreVert` ved siden af Lucide-tandhjul), `sl-chips-*` (Material-flueben), `stepper-*` (Material `Remove/Add`).
- **Kode:** 33 filer importerer `androidx.compose.material.icons`, 40 importerer Lucide (`grep -rln`). Fx `IronLogScaffold.kt:484` (`Icons.Default.MoreVert`), `ChipColors.kt:81,175` (`Icons.Default.Check/Close`), `IndustrialStepper.kt:109,127`; mest brugte Material-ikoner: `Add` 14, `Check` 11, `MoreVert` 8.
- **Sikkerhed:** Påvist.
- **Konsekvens:** Fyldte Material-glyffer og 2 px-streg-Lucide har forskellig vægt; i topbaren ses det direkte.
- **Løsning:** Migrér til Lucide (`EllipsisVertical`, `Plus`, `Minus`, `Check`, `X`, `ChevronRight`, `Star`) og tilføj en `designRules`-regel mod `material.icons`-import uden for `ui/theme/`.
- **Omfang:** M (mekanisk).

### DS-A03 · P2 · Elleve hjørneradier mod "tre trin + korttrin"
- **Goldens:** `skeleton-program-list-*` vs. `program-list-populated-*`, `k1-resttimer-*`, `sl-sheet-*`.
- **Kode:** `grep -rhoE "RoundedCornerShape\([^)]*\)"` giver 6, 8, 10, 12, 14, 16, 20, 24, 28, 32 dp og 50 %/999. Konkret: `ui/theme/Theme.kt:300` `IronLogTextFieldShape = 10.dp` (brugt `IronLogTextField.kt:72,115`) mens `DESIGN.md:267` siger 8 dp og peger på `IronLogTextField.kt:71,114`; `GroupedCardItem.kt:28` og `Skeleton.kt:38` 14 dp mod `GroupShape` 16; fem rå `RoundedCornerShape(20.dp)` i skærmfiler i stedet for `CardShape` (`Theme.kt:319`); `ProgramBuilderDayTabs.kt:300` 24 dp; timer-pillen 32 dp med 12 dp-knapper 8 dp inde (`ScaffoldBars.kt:149,337-346`) — ikke koncentrisk (24 dp ville være).
- **Sikkerhed:** Påvist.
- **Konsekvens:** Skelettet har andre hjørner end kortene, det står for (brud på `DESIGN.md:291` regel 9); grupperede lister (14) og sektionskort (16) står på samme skærm.
- **Løsning:** Fem trin: 8 (input/celle/chip), 12 (handling/FAB), 16 (kort/gruppe, også `GroupedCardItem` og skelet), 28 (overlay), pill. Slet 10, 14, 20, 24, 32 og lad timer-pillen blive `GroupShape`/24 med koncentriske knapper.
- **Omfang:** M.

### DS-A04 · P2 · Chip-formen har tre modstridende regler
- **Goldens:** `sl-chips-*`, `exercise-library-*`, `shell-progress-inset80-*`.
- **Kode:** `ui/components/ChipColors.kt:109` (alle `IronLogFilterChip` = `RoundedCornerShape(50)`, også flervalg med flueben). `DESIGN.md:267` (chips = `InputShape` 8 dp), `DESIGN.md:290` regel 8 ("enkeltvalg = pill (20dp), flervalg = 12dp med flueben"), `DESIGN.md:270` (pill til "enkeltvalgschips"). `IronLogSelectableRow` bruger 16 dp til både radio og checkbox (`IronLogBottomSheet.kt:209-213`), mens kommentaren på `:190` henviser til regel 8.
- **Sikkerhed:** Påvist.
- **Konsekvens:** Formen kan ikke bære "én eller flere"-betydningen, som reglen lover; flervalgsfiltre i Exercises ser ud som periodevalget i Progress.
- **Løsning:** Beslut én regel (anbefaling: pill = enkeltvalg, 8 dp + flueben = flervalg), ret `DESIGN.md` ét sted og giv `IronLogFilterChip` en `multiSelect`-parameter, der vælger formen.
- **Omfang:** S.

### DS-A05 · P2 · Fem knapvarianter mod tre beskrevne
- **Goldens:** `k1-resttimer-*`, `shell-progress-empty-*`, `sl-empty-*`, `program-list-populated-*`.
- **Kode:** primær (`IronLogButtons.kt:70-134`), sekundær `primaryContainer`/`TextBlue` (`:252-294`), tertiær outline (`:138-196`), plus (4) timerknapper = tertiær med `surfaceContainerHighest`-fyld, `primary`-tekst og 12/6 dp-segmenter (`ScaffoldBars.kt:315-347`), (5) `CoachCta` = primær omfarvet til `secondaryContainer` (`ProgressScreenComponents.kt:345-363`), og FAB i 12 dp (`IronLogButtons.kt:314`). `DESIGN.md:270` "PillShape … er alle knapper"; `DESIGN.md:276` "timerhandlingerne er `IronLogSecondaryButton` uden egen kant".
- **Sikkerhed:** Påvist.
- **Konsekvens:** På den tomme Progress-skærm står tre forskellige sekundære knapper under hinanden ("Log a workout", "Ask the coach…", "Log bodyweight"); brugeren kan ikke læse rangordenen. Kommentaren `IronLogButtons.kt:281` ("the timer cluster also routes through here") er forkert.
- **Løsning:** Tre trin, ingen omfarvning ved kaldet: `CoachCta` → `IronLogSecondaryButton`; timerknapper → sekundær uden kant (A11Y-A01); FAB dokumenteres som eneste undtagelse.
- **Omfang:** S.

### DS-A06 · P2 · Snackbar: ni værter, seks afstande, 4 s i stedet for 5 s
- **Goldens:** `undo-snackbar-*`.
- **Kode:** `IronLogSnackbarHost` bruges kun i `WorkoutCalendarScreen.kt:648`, `ProgressScreen.kt:159`, `PostSessionFlashScreen.kt:203`; ni andre steder bruger rå `SnackbarHost` med bundafstand 0 (`BackupScreen.kt:240`), 16 + bar (`ExerciseLibraryScreen.kt:240`, `ProgramBuilderScreen.kt:370`), 80 + bar (`TrainingProgramListScreen.kt:219`, `VolumeCockpitScreen.kt:152`) og 16/16 + bar (`AiExportScreen.kt:278`); `IronLogSnackbar` selv har 12 dp (`IronLogSnackbar.kt:26`). Undo bruger `SnackbarDuration.Short` (`WorkoutCalendarScreen.kt:170,194,205`) = 4 000 ms i M3, mens `DESIGN.md:283` lover 5 s.
- **Sikkerhed:** Påvist (kode; varigheden er M3's konstant).
- **Konsekvens:** Fortryd-vinduet er 1 s kortere end reglen, og snackbaren hopper rundt i højden fra skærm til skærm.
- **Løsning:** Alle værter → `IronLogSnackbarHost(bottomPadding = LocalBottomBarPadding.current + 16.dp)`; undo med eksplicit 5 s (egen `delay` + `dismiss`) eller ret reglen til 4 s.
- **Omfang:** S.

### DS-A07 · P2 · "Færdig" og "valgt" har forskellig farve og form pr. flade; blå bruges til ikke-handlinger
- **Goldens:** `k1-datestrip-*`, `set-status-*`, `stepper-*`, `k1-resttimer-*`, `sl-sheet-*`.
- **Kode:** færdigt pas i datostriben = `primaryContainer`-cookie (`DateStrip.kt:330`) mens færdigt sæt = `tertiary` scallop (`SetStatusShape.kt:197-203`); valgt dag = `secondaryContainer` + 1 dp (`DateStrip.kt:233,237`) mod `DESIGN.md:290` "2dp `SelectedOutline` og `primaryContainer`"; "Today"-label i `primary` (`DateStrip.kt:217`) mod `DESIGN.md:203` (aktiv/valgt = `navigationBlue`); timeraflæsning i `primary` (`ScaffoldBars.kt:226`); stepper-label i `TextBlue` (`IndustrialStepper.kt:97`); arkhovedets ikon i `primary` (`IronLogSheetHeader.kt:56`).
- **Sikkerhed:** Påvist.
- **Konsekvens:** Grøn betyder "færdig" i sæt-rækken, blå betyder det i datostriben fem centimeter over. Når blå også er tal, labels og dekoration, mister den sin "tryk her"-betydning.
- **Løsning:** Færdigt pas = `tertiaryContainer` + `onTertiaryContainer`-flueben; "Today" i `navigationBlue`; stepper-labels i `onSurfaceVariant`; timeraflæsning i `onSurface` (36 sp/800 bærer hierarkiet alene). Ret `DESIGN.md` regel 8 til koden eller omvendt.
- **Omfang:** S.

### DS-A08 · P2 · `DESIGN.md` er forældet og selvmodsigende
- **Goldens:** —
- **Kode/dokument:** `DESIGN.md:256` "Reduceret bevægelse … er ikke implementeret endnu" mod `ui/theme/Motion.kt:20-25` `motionEnabled()` (9 forbrugere); `CelebrationSpring` (`Motion.kt:13`) mangler i motion-tabellen (`DESIGN.md:252-254`); front-matter `keypad-cell textColor "#FFFFFF"` og `backgroundColor dark-surface` (`DESIGN.md:183-187`) er en rå hex og kun mørkt tema; `DESIGN.md:199` "én blå hue i to mætninger" mod `:203` "Tre blå roller"; front-matter `rounded:` har 7 trin (`:163-170`) mod "tre funktionelle trin" (`:260`); `DESIGN.md:272` "56.dp på … steppere" mod 48 dp (`IndustrialStepper.kt:185,216`); "enkeltvalg = pill (20dp)" (`:290`) er en umulig værdi; `navigationBlue` og `DestructiveFill` mangler i front-matter; `LocalBottomBarPadding.kt:7` peger på `IronLogScaffold.kt:345` (leveres på `:383`).
- **Sikkerhed:** Påvist.
- **Konsekvens:** Dokumentet er SSOT for builders (`AGENTS.md` §5); hver forkert linje bliver til ny kode i forkert retning.
- **Løsning:** Generér front-matter-farver og radier fra `Theme.kt` (ét faktum ét sted), slet linjereferencer i løbende tekst, og ret de fire faktuelle fejl.
- **Omfang:** S.

### DS-A09 · P3 · Typografisk bund er for tæt, og to stilarter ligger uden for skalaen
- **Goldens:** `tokens-*`.
- **Kode:** `ui/theme/Theme.kt:164-259` (12/13/14/16 sp i bunden; `bodyMedium == bodySmall`, `titleMedium == bodyLarge`); `Theme.kt:284-288` `IronLogRowStatusStyle`/`IronLogRowSubtitleStyle` = 12 sp med `FontWeight.Normal`/`Medium`, som begge matcher 500 (fonten har kun 500/650/800, `Theme.kt:43`) — dvs. identiske; brugt i `IronLogRows.kt:167,328`.
- **Sikkerhed:** Påvist.
- **Konsekvens:** 12 vs. 13 sp med samme vægt kan ikke skelnes på 1 s; to navne for samme stil inviterer til drift.
- **Løsning:** Fjern 13 sp-trinnet (body-S → 14/20, label 12/16) eller fjern de to 12 sp-stilarter og brug `labelMedium`/`bodySmall`.
- **Omfang:** S.

### DS-A10 · P3 · Død kode, der modsiger reglerne — én af dem med golden
- **Goldens:** `log-finish-blocked-*` (B).
- **Kode:** `ui/theme/Theme.kt:470-474` `signalRoleForDelta` giver `DANGER` (rød) ved tilbagegang — modsat `DESIGN.md:205` "aldrig rødt"; `grep -rn "signalRoleForDelta" app/src/main` → kun definitionen. `nav/ScaffoldBars.kt:77,85-87,97` "Log a set first"/`enabled = false`: `FinishWorkoutBar` kaldes kun fra `IronLogScaffold.kt:344`, og kun når `loggedSetCount > 0` (`:436-437`), så grenen kan ikke nås; alligevel har den golden (`LogStatesScreenshotTest.kt:224-228`) og to tests (`ShellBarsScreenshotTest`, `FinishBarTextTest.kt:9`).
- **Sikkerhed:** Påvist (søgning citeret).
- **Løsning:** Slet `signalRoleForDelta`; fjern `canFinish`-grenen fra `FinishWorkoutBar` og vend testene til at bevise, at baren ikke vises ved 0 sæt (det gør `finishBarVisible`-testen allerede), og slet `log-finish-blocked`-goldens.
- **Omfang:** S.

### UI-A01 · P3 · Periodechips: labels venstrestillet i lige brede chips
- **Goldens:** `shell-progress-inset80-*`, `shell-progress-empty-inset80-*`, `progress-screen-*` (E).
- **Kode:** `ui/components/ChipColors.kt:186-247` (`Modifier.weight(1f)` på `:231`; label-`Box(contentAlignment = Center)` på `:95` fylder ikke chippens bredde).
- **Sikkerhed:** Påvist (pixelscan: "4W"-glyffer x = 89–142 px; chippen er (393 − 32 − 12)/4 = 87 dp = 240 px bred fra x = 44 px, centrum 164 px; tekstens centrum 115 px → ~18 dp skævt).
- **Løsning:** `Box(Modifier.fillMaxWidth(), contentAlignment = Center)` eller `textAlign = Center` + `fillMaxWidth()` på `Text`.
- **Omfang:** S.

### UI-A02 · P3 · Fanelabels får hver sin størrelse ved 2,0×
- **Goldens:** `shell-progress-2x-*`, `shell-progress-empty-2x-*`.
- **Kode:** `nav/IronLogScaffold.kt:617-632` (`TextAutoSize.StepBased` pr. label).
- **Sikkerhed:** Påvist (golden: "Today"/"Progress" større end "Exercises").
- **Løsning:** Beregn én fælles størrelse (den mindste, der passer "Exercises") og giv den til alle fire labels.
- **Omfang:** S.

### UI-A03 · P3 · Sekundær knap er næsten usynlig som flade i mørkt tema
- **Goldens:** `sl-empty-dark`, `shell-progress-empty-*-dark`.
- **Kode:** `ui/components/IronLogButtons.kt:61-65` (`primaryContainer` `#0E2A4A`).
- **Sikkerhed:** Påvist (fyld 1,27:1 mod `surface`, 1,13:1 mod `surfaceContainer`; tekst 10,28:1).
- **Konsekvens:** Teksten bærer knappen (WCAG kræver ikke kanten), men i mørkt ligner "Log it now" en blå tekstlabel snarere end en knap — og det er tom-tilstandens eneste handling.
- **Løsning:** Mørkt `primaryContainer` løftes til ~`#16375F` `[SKØN]` (mål efter ≥ 1,5:1 mod `surfaceContainer`), eller giv den sekundære knap en 1 dp `outline`-kant i mørkt.
- **Omfang:** S.

---

## 3. Målinger

Værktøj: `C:/Users/thyge/AppData/Local/Programs/Python/Python314/python.exe .agents/skills/ui-measure/uimeasure.py contrast <fg> <bg> [--alpha a]`; pixelværdier med `probe`-tilsvarende Pillow-scan af goldens (2,75 px/dp).

| Golden / token | Region | Kommando / metode | Resultat |
|---|---|---|---|
| `k1-resttimer-light` | knaptekst "+30" | `contrast "#1560D0" "#D5DBE3"` (pixelprobe bekræfter begge farver) | **4,17:1** |
| `k1-resttimer-dark` | knaptekst "+30" | `contrast "#4C9AFF" "#30363F"` (probe bekræftet) | **4,27:1** |
| `k1-resttimer-*` | knapfyld mod pille | `contrast "#D5DBE3" "#DEE3EA"` / `"#30363F" "#262B33"` | 1,08:1 / 1,17:1 |
| `k1-resttimer-*` | knapkant (`outline`) mod pille | `"#6F7787" "#DEE3EA"` / `"#808A99" "#262B33"` | 3,49:1 / 4,07:1 |
| `k1-resttimer-*` | aflæsning 36 sp `primary` | `"#1560D0" "#DEE3EA"` / `"#4C9AFF" "#262B33"` | 4,50:1 / 5,00:1 (stor tekst, ≥ 3:1) |
| `k1-resttimer-*` | fremdrift, brugt del | samme som aflæsning | 4,50:1 / 5,00:1 |
| `k1-resttimer-*` | fremdrift, rest (`outline` @0,3) | `--alpha 0.3` over `surfaceContainerHigh` | 1,37:1 / 1,54:1 (dekorativ) |
| `k1-resttimer-*` | pille mod baggrund | `"#DEE3EA" "#F9FAFB"` / `"#262B33" "#121418"` | 1,23:1 / 1,30:1 |
| `nav-bottom-*` | valgt label på indikator | `"#2F5A86" "#D3DEEE"` / `"#9DBAD8" "#2E3542"` | 5,28:1 / 6,13:1 |
| `nav-topbar-light` | timer-pille (numpad åben) | `"#0B3A80" "#DCE9FF"` | 8,88:1 |
| `undo-snackbar-*` | "Undo" | `"#4C9AFF" "#2A2F36"` / `"#1560D0" "#E6E8EC"` | 4,73:1 / 4,73:1 |
| `undo-snackbar-*` | brødtekst | `"#EEF1F5" "#2A2F36"` / `"#2A2F36" "#E6E8EC"` | 11,89:1 / 10,99:1 |
| `sl-empty-*` | sekundær knapfyld | `"#DCE9FF" "#F9FAFB"` / `"#0E2A4A" "#121418"`; mørk mod `sC` `"#0E2A4A" "#1C2026"` | 1,17:1 / 1,27:1 / 1,13:1 |
| `sl-empty-*` | sekundær knaptekst | `"#0B3A80" "#DCE9FF"` / `"#BFDCFF" "#0E2A4A"` | 8,88:1 / 10,28:1 |
| `stepper-rest-*` | deaktiveret ikon (`onSurface` @0,5 på `surfaceVariant`) | `--alpha 0.5` | 3,26:1 / 4,36:1 |
| alle kort | `surfaceContainer` mod `surface` | `"#E6E9EE" "#F9FAFB"` / `"#1C2026" "#121418"` | 1,16:1 / 1,13:1 |
| `k1-datestrip-light` | "Today" `primary` 12 sp | `"#1560D0" "#F9FAFB"` | 5,56:1 |
| `sl-chips-*` | ikke-valgt chip-kant | `"#6F7787" "#F9FAFB"` / `"#808A99" "#121418"` | 4,31:1 / 5,28:1 |
| `sl-chips-*` | valgt chip-fyld mod baggrund | `"#D3DEEE" "#F9FAFB"` / `"#2E3542" "#121418"` | 1,30:1 / 1,50:1 (kant + flueben bærer) |
| `sl-confirm-dialog-dark` | destruktiv knaptekst / fyld mod dialog | `"#1C2026" "#EF5350"` / `"#EF5350" "#262B33"` | 4,69:1 / 4,08:1 |
| `k1-musclebar-*` | muskellinje `onSurfaceVariant` | `"#555D6B" "#F9FAFB"` / `"#A3AAB5" "#121418"` | 6,35:1 / 7,88:1 |
| `sl-sheet-*` | drag handle @0,7 | `--alpha 0.7` på ark | 3,30:1 / 4,15:1 |
| hairline | `outlineVariant` mod `surface` | `"#C3C8D0" "#F9FAFB"` / `"#3A404A" "#121418"` | 1,61:1 / 1,77:1 (kun adskillelse) |
| `k1-resttimer-*` | barhøjde | lodret pixelscan | pille 2180–2378 px = 72,0 dp + 8 dp |
| `nav-bottom-*` | barhøjde | lodret pixelscan | 2180–2400 px = 80,0 dp |
| `shell-today-2x-*` | stak ved 2,0× | lodret scan x = 300 | topbar 178 px (65 dp); pille 1831–2191 (131 dp); afslut-knap 2235–2378 (52 dp) |
| `shell-progress-inset80-light` | periodechip-label | vandret scan y 235–300 | glyffer x 89–142 px; chip-centrum 164 px (udledt af kode) → ~18 dp skævt |

---

## 4. Input til samleren

**Tre største styrker (område A)**
1. Fundamentet: én variabel font med tre vægte og `tnum` overalt, M3-roller uden rå hex uden for `ui/theme/` (søgning: 0 træffere på `Color(0x` og rå `.sp` uden for `ui/theme/`), og målte kontraster der næsten alle holder i begge temaer.
2. Skallens kontekstfølsomhed: bundnav, dato og muskellinje forsvinder, når et kort foldes ud; afslut-baren venter på første sæt; tiden flytter op i topbaren, når numpaden er åben (`IronLogScaffold.kt:171,310,409-420,436-437`).
3. Interaktionsvokabularet: `TouchRole` (haptik efter betydning), `signalPalette`, `SetStatusShape` (status bæres af form + farve), stepper med hold-repeat og fuld semantik, skaleringsuafhængige autosize-gulve.

**Tre mest kritiske svagheder**
1. Pladsbudget og bundkrom: 390 dp fast krom på oversigten og 148 dp barer, der kommer og går under tommelen (UX-A01, UX-A02).
2. Timerens kontroller: under 4,5:1, uklar preset-semantik og ingen synlig afslutning (A11Y-A01, LOGIC-A01, UX-A03).
3. Systemet har ikke ét svar: to hoveder, to ikonbiblioteker, elleve radier, fem knapvarianter, ni snackbar-værter, og et `DESIGN.md` der modsiger koden (DS-A01…A08).

**Bevar:** `TouchRole`/`Haptics.kt`; `signalPalette` og "status aldrig kun farve"; `SetStatusShape`; `IronLogConfirmDialog` med navngivet pas; `IronLogBottomSheet` med sticky footer; timer-pillen i topbaren ved åben numpad; `ironLogScaleIndependentFloor`.

**Fjern / sammenlæg:** `FinishWorkoutBar` ind i timer-slottet (UX-A01); `CompactIndustrialTopBar` + `IronLogScreenHeader` → én header (DS-A01); Material-ikoner (DS-A02); radier 10/14/20/24/32 (DS-A03); `CoachCta`-omfarvningen og timer-knapvarianten (DS-A05); `signalRoleForDelta`, "Log a set first"-grenen og `log-finish-blocked`-goldens (DS-A10); `IronLogRowStatusStyle`/`IronLogRowSubtitleStyle` (DS-A09).

**Score 1–5 set fra område A**

| # | Dimension | Score | Begrundelse |
|---|---|---|---|
| 1 | Visuel kvalitet & æstetik | 4 | Rolig, tonal, utilitaristisk flade i begge temaer; timer-klyngen (kantede bokse i en pille) er det svageste element. |
| 2 | Typografisk hierarki & læsbarhed | 4 | Én font, tre vægte og `tnum` giver stærke tal; bunden 12/13/14 sp er for tæt, og Today-hovedet er 18 sp mod 32 sp på de andre faner. |
| 3 | Farvesystem (mørk & lys) | 4 | Velmålt palet med ligeværdige temaer; trækkes ned af blå på ikke-handlinger og "færdig" i to farver. |
| 4 | Komponent- & designsystem-konsistens | 2 | Biblioteket findes og er godt, men to hoveder, to ikonsæt, elleve radier, fem knaptyper og et `DESIGN.md` der modsiger koden. |
| 5 | Layout, alignment & pladsbudget | 2 | 390 dp fast krom på oversigten og barer der skifter højde; periodechips skævt centreret. |
| 6 | Navigation & informationsarkitektur | 3 | Fire klare faner og korrekt skjul i fokusflows; Today-navngivning og fanemarkering i builderens valg bryder egne regler. |
| 7 | Træningskontekst & "træt hjerne" | 3 | Kontekstskjul og timer-pille er gode greb; timerens knapper, preset-semantik og usynlige afslutning rammer netop mellem sæt. |
| 8 | Forretningslogisk gennemskuelighed | 3 | Preset der stille ændrer standarden og topbar der viser nuværende blok på gamle datoer. |
| 9 | Tilgængelighed (WCAG & targets) | 3 | 48/56 dp-targets og god semantik; timerknapperne under 4,5:1 og stille tekstafkortning ved 1,3×. |
| 10 | Produktets samlede modenhed | 3 | Solidt håndværk i detaljen, men systemet mangler en sidste konsolidering, og skallen er aldrig testet samlet. |

---

## 5. Til samleren (uden for område A)

- B: Forskrift-linjen på øvelseskortet ("140 kg × 5 @ 8 · Block…") står i `primary`-blå og afkortes allerede ved 2,0× (`shell-today-2x`); tjek om den er trykbar — ellers er blå her forkert rolle.
- B: `NumpadFitTest` beviser numpad-plads med timer- og afslut-bar synlige, hvilket appen aldrig viser (se UX-A07) — påvirker dommen over `numpad-fit-*`.
- B: Flere hurtige sletninger giver køede undo-snackbars, fordi hver `LaunchedEffect` suspenderer på `showSnackbar` (`WorkoutCalendarScreen.kt:165-210`) `[UMÅLT]`.
- C/D: FAB "Create program"/"Create exercise" (12 dp) står ved pill-knapper "Continue"/"Activate" på samme skærm; i `exercise-library` ligger FAB'en over sidste række "Plank" (fixturen har ingen bundpadding — tjek om `LocalBottomBarPadding` + FAB-højde lægges til).
- E: `shell-ai-export-2x`: fanevælgeren brydes til to linjer pr. fane, og footeren "No session... View full prompt ›" afkortes.
- E: Tom Progress-skærm tilbyder "Ask the coach about the last 12 weeks" uden data at spørge om (`shell-progress-empty-*`).
- Tværgående: sektionsoverskrifter findes i tre former (versal overline i Settings, `titleMedium` fed i Exercises, ingen i Program/Today).
