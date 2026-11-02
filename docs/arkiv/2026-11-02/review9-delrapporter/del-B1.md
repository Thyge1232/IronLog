# Delrapport B1 — Today: kalender, aktiv træning, sæt-rækker, numpad, øvelsesvælger

Startcommit: `b6c8c9c8` (gren `redesign`). Kun læsning; ingen Gradle, ingen kodeændringer.
Skill: `ui-measure` (målinger via `uimeasure.py`); fravalgt `ux-review` (kræver telefon/ADB og skriver handoff — uden for briefen), `run-ironlog` (telefonen må ikke bruges).

Stier i `fil:linje` er relative til `app/src/main/java/com/example/mymenuapp/`, medmindre andet står.

---

## 1. Områdeafsnit

### 1.1 Visuelt udtryk
Kalenderen og den aktive træning er appens roligste flader: ét kort pr. øvelse, ét gitter (`SET / KG / REPS / RPE / ✓`), tal i `tnum`, og kun én accentfarve pr. tilstand. Sæt-rækken er stærk: færdige rækker mister flade og vægt (gråt, regular), åbne rækker har flade og fed tekst, den redigerede celle får 24sp + 2dp primærkant. Kolonnerne flugter i alle goldens (SET/KG/REPS/RPE-overskrifterne står centreret over cellerne i `workout-session-active-*`, `numpad-fit-*`).

Svaghederne sidder i statusfarverne og i de mange små tekstformater: dagsmarkørerne bruger farverne omvendt af resten af appen (DS-B101), færdigt sæt og PR deler samme grønne bølgeform (DS-B106), og "sidste gang"/mål/plader skrives i tre forskellige formater (UI-B101). Tomtilstandene findes i to visuelle systemer på samme fane (DS-B102). I mørkt tema er øvelsesvælgerens titel dæmpet til metadatafarve (DS-B103).

### 1.2 Brugerflow 1 frem til afslutning (klik talt i koden)
- **Valg af dag:** DateStrip (7 celler à 49–56dp) + vandret pager. Tryk på allerede valgt dag åbner "Jump to date"-dialog (`DateStrip.kt:190-194`). Nemt og tydeligt.
- **Start:** I dag uden pas viser "Next up: <dag>" → **1 tryk** "Start <dag>" (`WorkoutCalendarComponents.kt:106-113`, `WorkoutCalendarScreen.kt:550-552`). Teksten under siger dog altid "rest day" (LOGIC-B103). Uden program: "Create a program" + "Start empty workout".
- **Aflæsning af plan/historik:** Kortets mållinje `140 kg × 5 @ 8 · Block sync`, pladelinje `20 + 20 kg/side` og "Last 97.5×6". "Last" er det sidste sæt fra forrige pas — typisk et back-off-sæt (LOGIC-B105). Der vises ingen forrige-pas-værdi pr. sæt-række; ingen golden viser "Last"-linjen (testhul, se UI-B103).
- **Indtastning:** Planlagt sæt logges med **1 tryk** på ✓ (målvægt bruges som pladsholder, `WorkoutSessionLogic.kt:101-102`). RPE tilføjes med 3–4 tryk (RPE-celle → ciffer/cifre → "Log set"). Fuldt manuelt sæt: KG-celle → 3 cifre → Next → 1 ciffer → Next → 1–2 cifre → Log set ≈ 9–10 tryk; Next-kæden springer selv til næste uloggede sæt, også over øvelser (`WorkoutSessionInput.kt:174-207`). Swipe er "langt tryk + træk", 35dp pr. trin (`WorkoutSetRowComponents.kt:460,527-561`) — uden synlig affordance [UMÅLT]. Fælder: tryk på en anden celle med åben numpad kasserer den tastede værdi (LOGIC-B101); numpadens fem udgange gemmer/kasserer forskelligt (UX-B101); echo viser "—" efter Next (UX-B102).
- **Sæt-afslutning:** ✓ logger, starter hviletimer (øvelsens egen længde vinder, `WorkoutSessionToggle.kt:332-336`), afviser 0 kg på udstyr (`WorkoutSessionLogic.kt:106-111`), og PR-mærke animeres. Godt.
- **Back-off-autoregulering:** Back-offs genereres, når sæt 1 logges, som `topvægt × procent` afrundet ned (`ProgressionEngine.kt:190`). Top-sættets faktiske RPE indgår ikke (LOGIC-B104).
- **Hviletimer:** Bar med tid + preset/+30/Skip; skjules når numpaden åbner og vises i stedet som pille i topbaren (`IronLogScaffold.kt:171,310`). Godt greb. Men timer + afslut-bar koster 148dp konstant (UX-B104).
- **Tilføj/udskift øvelse:** "Add exercise" → vælg (multivalg) → "Add N exercises" = 3 tryk. Udskift: ⋮ → Swap exercise → (bekræft kun hvis sæt er logget) → vælg → "Swap exercise" = 4–5 tryk; kræver at kortet er udvidet, fordi ⋮ kun findes i udvidet header (`ExerciseGridCard.kt:416-419`). Fortryd-snackbar på slet sæt, slet øvelse og swap (`WorkoutCalendarScreen.kt:165-209`). Vælgeren viser brand i stedet for "Machine", kortet viser begge (UI-B101).
- **Forladt dag (partial):** "Never finished · Discard · Finish"-banner plus afslut-baren nederst — to Finish-veje med forskellige regler (UX-B103).

### 1.3 Flow 6 — afbrudt træning
Kaldsvejene:
- **Sæt:** hver ✓ skrives optimistisk i state og derefter sekventielt via `toggleDbChannel` (`WorkoutSessionToggle.kt:173-331`); fejl giver snackbar "Set not saved — try again" og genindlæsning (`:326-330`). `onResume` dræner kanalen (`WorkoutSessionViewModel.kt:585-593`). Bevaret.
- **Hviletimer:** deadline gemmes som vægur i DataStore og genskabes ved opstart (`domain/TimerManager.kt:73-89,107-109`). Bevaret, også efter genstart.
- **Pas-start:** gemmes ved første loggede sæt (`WorkoutSessionToggle.kt:137-149`).
- **Vist dag og udvidede kort:** `SavedStateHandle` (`WorkoutSessionViewModel.kt:94,443`) og `rememberSaveable` (`WorkoutCalendarScreen.kt:664-675`).
- **Tastet, ikke-gemt numpad-værdi:** ligger kun i `MutableStateFlow` i ViewModel'en; ingen commit ved `ON_STOP` (`WorkoutCalendarScreen.kt:122-133`). Overlever skærmlås og opkald (VM lever), men tabes ved procesdød (LOGIC-B108).
- **Træning over midnat:** passet bliver en fortidig dag; afslut-baren vises stadig (`WorkoutSessionViewModel.kt:198-200` udelukker kun fremtid), men "Never finished"-banneret kommer også frem (UX-B103), og Back hopper til den nye "i dag" (LOGIC-B102).

### 1.4 Skærmbudget under aktiv træning (393×873dp; 360×640dp)
Faste elementer, målt i kode (golden-tjek hvor muligt):

| Element | Højde | Kilde |
|---|---|---|
| Statusbar + navigationsinset | ca. 24 + 24dp `[SKØN]` | system |
| Topbar `WorkoutLogTopBar` | 56dp (titel 24sp + undertitel 18sp < 56) | `ui/components/CompactIndustrialTopBar.kt:42` |
| DateStrip | 86dp (16 label + 4 + 40 cirkel + 4 + 14 markør + 8 bund) | `DateStrip.kt:115,209-257` |
| RotationVolumeBar | 24dp (16 linje + 8 bund) | `WorkoutCalendarComponents.kt:201-210` |
| → strip + bar målt i golden | **112dp** (kortets overkant y=308px ÷ 2,75) | `workout-calendar-light.png` |
| RestTimerBar | 80dp (56 knap + 2×8 inde i pille + 8 bund) | `nav/ScaffoldBars.kt:152,232-234` |
| FinishWorkoutBar | 68dp (52 + 2×8) | `nav/ScaffoldBars.kt:88-91` |
| BottomNavBar | 80dp (M3 `NavigationBar`-standard, ikke sat i koden) | `nav/IronLogScaffold.kt:588-602` |
| Numpad (når åben) | 344dp synlig; listen reserverer 360dp (+ ~34dp ved advarsel) | `ui/components/CustomNumpad.kt:57-63,104-107`; `WorkoutSessionScreen.kt:165-173` |

Tre tilstande:
- **Oversigt (alle kort lukket, timer kører, ≥1 sæt logget):** 56+86+24+80+68+80 = 394dp + insets 48 = 442dp. Tilbage til listen: **431dp (49 %)** på 873dp, **198dp (31 %)** på 640dp ≈ 3 lukkede kort à 64+8dp `[SKØN for insets]`.
- **Udvidet kort (standard — første uafsluttede kort åbnes ved indgang):** strip, muskelbar og bundnav skjules (`WorkoutCalendarContent.kt:115,126,133`; `IronLogScaffold.kt:409-420`): 56+80+68+48 = 252dp → **621dp (71 %)** / **388dp** på 640. Et kort med 1 sæt måler 214,5dp, hvert ekstra sæt +64dp; 4 sæt ≈ 407dp passer på 873, men ikke på 640.
- **Numpad åben:** timer- og afslut-bar skjules (`IronLogScaffold.kt:171,436-437`): 873 − 48 − 56 − 360 = **409dp** listevindue (3 sæt-rækker + header); 640: **176dp** (2 rækker, jf. `numpad-fit-640-*`).

Konklusion: øvelseslisten klemmes ikke, når man logger (udvidet/numpad), men oversigten — hvor man vælger næste øvelse — klemmes hårdt på små telefoner, og 148dp går konstant til timer + en afslut-knap, der bruges én gang pr. pas (UX-B104). Prisen for den gode udvidet-tilstand er, at navigation og dato forsvinder som standard (UX-B105).

### 1.5 Skærmlæser (kode)
Godt: log-knappen læses som "Log set 2, 140 kg, 5 reps, RPE 8" med `stateDescription` (`WorkoutSetRowComponents.kt:102-112,350-359`); hver celle "Set 2, Edit weight, currently 140" (`:516-524`); DateStrip har `contentDescription`, `stateDescription` (completed/partial/missed) og `selected` (`DateStrip.kt:177-204`); reorder har custom actions (`WorkoutSessionScreen.kt:282-302`). Mangler: kortheaderen siger "Expand/Collapse" som klik-label men har ingen udvidet/lukket-tilstand (A11Y-B103). TalkBack-oplevelsen er `[UMÅLT]`.

---

## 2. Fundregister

### LOGIC-B101 · P1 · Tryk på en anden celle med åben numpad kasserer den tastede værdi
- **Goldens:** `workout-session-editing-light/dark.png`, `numpad-fit-873-light/dark.png` (viser at cellerne over pad'en er synlige og trykbare).
- **Kode/kaldsvej:** `SwipeAdjustCell.onTap` (`ui/screens/training/log/WorkoutSetRowComponents.kt:275,297,319`) → `UnifiedSetRow.onCellTap` → `ExerciseGridCard.onCellTapMemo` (`ExerciseGridCard.kt:139-148`) → `WorkoutCalendarScreen.onCellTap` (`WorkoutCalendarScreen.kt:579-581`) → `WorkoutSessionViewModel.setActiveInput` (`WorkoutSessionViewModel.kt:529-530`) → `WorkoutSessionInput.setActiveInput` (`WorkoutSessionInput.kt:218-231`), som overskriver `activeInput.value` uden commit. Til sammenligning committer dagskift (`WorkoutSessionViewModel.kt:440`) og ✓ på samme sæt (`:634`). Ingen test dækker skiftet (søgt `setActiveInput` i `app/src/test`: kun enkeltkald).
- **Sikkerhed:** Påvist (kode).
- **Observation/problem/konsekvens:** Løfteren taster 102.5 i KG og trykker direkte på REPS i stedet for "Next". 102.5 forsvinder uden besked, cellen viser igen den gamle vægt, og sættet logges med forkert vægt, hvis det ikke opdages. Forkerte træningsdata, netop i det tempo, hvor man ikke kontrollerer.
- **Løsning:** I `WorkoutSessionInput.setActiveInput`: hvis `activeInput.value` er ikke-null og `setId/type` afviger, kald `commitActiveInput(currentPageDate)` først. Tilføj VM-test "switching cell commits the typed value".
- **Omfang:** S.

### LOGIC-B102 · P1 · Back kapres af nabosidernes BackHandler i pageren
- **Goldens:** ingen (adfærd); relevant tilstand `workout-calendar-partial-*` (fortidig dag med pas).
- **Kode/kaldsvej:** Hver side i `ACTIVE`-tilstand registrerer `BackHandler(enabled = !isToday) { onGoToToday() }` (`WorkoutSessionScreen.kt:108`). Pageren komponerer ±2 sider (`WorkoutCalendarContent.kt:136-140`, `PAGER_BEYOND_VIEWPORT_COUNT = 2` `:59`), og en side med pas bliver `ACTIVE` (`:145-150,222`). Skærmens egen handler til numpad/udvidet kort (`WorkoutCalendarScreen.kt:231-233`) tilføjes ved første komposition, sidernes senere (subkomposition under layout). `activity-compose 1.9.3` (`gradle/libs.versions.toml:26`) kalder den senest tilføjede aktive callback.
- **Sikkerhed:** Påvist i kode; rækkefølgen af callbacks ud fra androidx-mekanikken — selve oplevelsen `[UMÅLT]` (ingen back-test: `grep pressBack app/src/test` = 0).
- **Observation/problem/konsekvens:** Har løfteren trænet i går eller i forgårs (eller har et pas planlagt i morgen), er nabosiden `ACTIVE` og ikke i dag. Back på Today kalder så `onGoToToday` (scroll til den side man allerede står på): numpaden lukker ikke, det udvidede kort lukker ikke, og appen kan ikke forlades med Back. På en fortidig dag med åben numpad hopper Back til i dag og *gemmer* værdien (dagskift committer), selvom Back ellers betyder "kassér". Det er det modsatte af PRODUCT.md's "back-gesture safety".
- **Løsning:** Flyt "Back → i dag" op i `WorkoutCalendarScreen` som én handler med `enabled = !numpadOpen && !anyExpandedOnSettled && settledDate != today`, og fjern handleren i `WorkoutSessionScreen`. Robolectric-test: tryk Back med nabodag i cachen og numpad åben → `activeInput == null`.
- **Omfang:** S.

### LOGIC-B103 · P2 · "This is a rest day …" og "Next up" uden grundlag i datoen
- **Goldens:** `workout-calendar-next-up-light/dark.png`, `workout-calendar-empty-future-light/dark.png`.
- **Kode/kaldsvej:** `NoWorkoutContent` falder altid tilbage til `"This is a rest day in your $rotationDays-day rotation."` for i dag og fremtid (`WorkoutCalendarComponents.kt:84-90`); "Next up" bruger samme undertekst og et måne-ikon (`:106-113`). Fremtidige dage får altid `plannedDayType = null` (`WorkoutCalendarContent.kt:205-210`). "Next up" er sekvensbaseret, ikke datobaseret: næste ikke-hviledag efter sidst afsluttede (`data/repository/LoggingRepository.kt:678-695`), og dagsetiketter findes kun for oprettede pas (`data/repository/AnalyticsRepository.kt:77-85`).
- **Sikkerhed:** Påvist.
- **Observation/problem/konsekvens:** Skærmen siger "Next up: Pull A" og lige under "This is a rest day", med et måne-ikon og en knap "Start Pull A". Alle fremtidige tomme dage kaldes hviledage, også når rotationen netop placerer et træningspas dér. Løfteren kan ikke stole på teksten, og en træt hjerne kan læse det som "i dag er hviledag".
- **Løsning:** I dag med `nextUp`: undertekst "Day X of your N-day rotation" eller "Last: <dag>, <n> days ago", ikon `Dumbbell`. Fremtid: drop "rest day"-påstanden ("Nothing logged yet"), medmindre en datoberegning af rotationen findes.
- **Omfang:** S.

### LOGIC-B104 · P2 · Back-off "autoregulering" ignorerer top-sættets faktiske RPE
- **Goldens:** `workout-set-row-backoff-light/dark.png` ("Back-off · set 2 · 85 %").
- **Kode/kaldsvej:** ✓ på sæt 1 → `computeToggleMutationFor` (`WorkoutSessionLogic.kt:100,130-155`) → `ProgressionEngine.calculatePreviewBackoffs(loggedWeight, strategy.targetRpe, strategy)` (`:138-142`); motoren regner `topWeight × backoffPercentage` afrundet ned og `backoffRpe(topRpe)` (`domain/ProgressionEngine.kt:177-195`). Den loggede RPE (`set.rpe`) indgår ikke. Etiketten: `setRoleLabel` (`WorkoutPageBuilders.kt:100-111`).
- **Sikkerhed:** Påvist.
- **Observation/problem/konsekvens:** Strategien hedder `RpeAuto`, men et top-sæt ved RPE 10 i stedet for målet 8 giver præcis samme back-off-vægt. Back-off følger kun vægten. Etiketten "85 %" siger ikke "af top-sættet" og ikke vægten (85 % af 100 kg står kun i cellen). Løfteren tror, appen har reguleret efter dagsformen.
- **Løsning:** Enten (a) brug `set.rpe ?: targetRpe` som `topRpe` og juster procenten pr. RPE-afvigelse (fx −2,5 % pr. 0,5 RPE over mål), eller (b) kald det ærligt "Back-off · 85 % of top set". Vælg (b) som minimum; undertitlen bliver "85 % of 100 kg".
- **Omfang:** S (b) / M (a).

### LOGIC-B105 · P2 · "Last"-linjen viser forrige pas' *sidste* sæt, ikke top-sættet
- **Goldens:** ingen (testhul: ingen session-golden har `history`; se UI-B103).
- **Kode/kaldsvej:** `lastLine = item.history.lastOrNull()` (`ExerciseGridCard.kt:194-197`, vist `:381`); `history` = alle færdige sæt fra seneste tidligere dato, `ORDER BY s.setNumber ASC` (`data/local/WorkoutDao.kt:401-424`, hentet i `WorkoutPageLoader.kt:89-93`).
- **Sikkerhed:** Påvist.
- **Observation/problem/konsekvens:** Med top-sæt 100×6 og to back-offs 85×6 viser kortet "Last 85×6". Løfteren læser det som sidste uges præstation og vælger for lav vægt, eller tror progressionen er gået baglæns.
- **Løsning:** Vis top-sættet (laveste `setNumber` uden `isAutoGenerated`, eller tungeste vægt) og evt. antal: "Last 100×6 (+2 back-offs)". Bedre: vis forrige pas' værdi pr. sæt-række som svag hjælpetekst under cellen.
- **Omfang:** S.

### UX-B101 · P2 · Numpadens fem udgange gemmer og kasserer forskelligt; "Close" gemmer
- **Goldens:** `numpad-fit-873-*`, `numpad-fit-640-*` (viser "Done" — appen viser "Close", se DS-B104).
- **Kode:** `doneLabel = "Close"` → `commitActiveInput` (`WorkoutCalendarContent.kt:279-283,309,317`); "Cancel" → `clearActiveInput` (`:318`, `WorkoutSessionInput.kt:214-216`); Back → `clearActiveInput` (`WorkoutCalendarScreen.kt:231-233`); dagskift → commit (`WorkoutSessionViewModel.kt:440`); tryk på anden celle → kassér (LOGIC-B101).
- **Sikkerhed:** Påvist.
- **Observation/problem/konsekvens:** "Close" og "Cancel" lyder ens, men den ene gemmer. Back kasserer, swipe til næste dag gemmer. Under udmattelse er det gætværk, hvilken handling der beholder tallet.
- **Løsning:** Én regel: alt der forlader feltet *gemmer*, undtagen "Cancel". Omdøb "Close" til "Save" (eller ✓-ikon med label "Save"), lad Back gemme som "Close" (eller gør Back til kassér og vis kort snackbar "Change discarded · Undo"). Ret LOGIC-B101 i samme omgang.
- **Omfang:** S.

### UX-B102 · P2 · Echo-feltet viser "—" efter Next, mens cellen viser værdien
- **Goldens:** ingen (testhul).
- **Kode:** Next sætter `currentValue = ""` for REPS og RPE (`WorkoutSessionInput.kt:167-172`); echo viser `"—"` for tom streng (`ui/components/CustomNumpad.kt:129-131`); cellen viser i mellemtiden `fallbackText` (5 reps) (`WorkoutSetRowComponents.kt:485`).
- **Sikkerhed:** Påvist.
- **Observation/problem/konsekvens:** Pad'ens store tal (36sp) — det løfteren kigger på — siger "REPS —", selvom 5 står i rækken og bliver gemt ved Next. Det ligner et tomt felt, og løfteren taster værdien igen eller tror, den er slettet.
- **Løsning:** Ved Next: sæt `currentValue` til den eksisterende værdi (`currentSet.reps.toString()` / `formatRpe`) med `isFirstKeystroke = true`, så første tast stadig overskriver.
- **Omfang:** S.

### UX-B103 · P2 · Forladt dag: to Finish-veje, banneret springer bekræftelsen over
- **Goldens:** `workout-calendar-partial-light/dark.png`.
- **Kode/kaldsvej:** `PartialDayBanner` "Finish" → `onFinishPartial` → `viewModel.finishWorkout(...)` direkte (`WorkoutCalendarComponents.kt:144-170`; `WorkoutCalendarContent.kt:126-132`; `WorkoutCalendarScreen.kt:554-557`). Afslut-baren går via `showSurvey` og dialogen "N sets not logged" (`WorkoutCalendarScreen.kt:510-530`). Baren er også synlig på fortidige dage (`WorkoutSessionViewModel.kt:198-200`; `IronLogScaffold.kt:200-201,343-350`).
- **Sikkerhed:** Påvist (kode); begge synlige samtidig følger af koden, ikke af én golden (baren er scaffold-niveau).
- **Observation/problem/konsekvens:** På en ufærdig fortidig dag står "Finish" øverst og "Finish workout" nederst. Den øverste afslutter straks uden at nævne uloggede sæt og kører progression på et halvt pas. "Discard" (rød) står tæt op ad "Finish" (bekræftes, men dobbeltheden er støj). Varigheden i opsummeringen bygger på `sessionStartTime` i hukommelsen, som ikke hører til den gamle dag `[SKØN]`.
- **Løsning:** Behold banneret som ren status ("Never finished · 3 of 8 sets logged") og lad afslut-baren være den eneste Finish, med samme dialog. Discard flyttes til topbarens menu, hvor "Delete workout" allerede bor.
- **Omfang:** S.

### UX-B104 · P2 · Oversigtstilstanden klemmes; timer + afslut-bar tager 148dp konstant
- **Goldens:** `workout-calendar-light.png` (strip + muskelbar = 112dp målt), `numpad-fit-640-*`.
- **Kode:** se tabel §1.4 (`ScaffoldBars.kt:88-91,152,232-234`; `DateStrip.kt:115,209`; `IronLogScaffold.kt:326-371`).
- **Sikkerhed:** Påvist for komponenthøjder; insets og M3-navbar `[SKØN]`.
- **Observation/problem/konsekvens:** Med lukkede kort (når man vælger næste øvelse) er der 431dp på 873dp og ca. 198dp på 640dp til listen — ca. 3 kort på en lille telefon. Afslut-knappen (68dp) bruges én gang pr. pas, men står fra første loggede sæt, og findes også i topmenuen (`IronLogScaffold.kt:494-516`). Timer-pillen er 72dp høj for én tid og tre knapper.
- **Løsning:** (1) Saml timer og Finish i én 72dp-bar: når timeren kører, viser baren tid + knapper; når den ikke kører, viser samme plads "Finish workout". (2) Skjul `RotationVolumeBar` under aktiv træning eller læg den i strippens markørlinje. Gevinst ≈ 68–92dp.
- **Omfang:** M.

### UX-B105 · P2 · Auto-udvidelse skjuler dato, muskelbar og bundnav som standard
- **Goldens:** `workout-calendar-expanded-light/dark.png` (ingen strip), `workout-calendar-light.png` (med strip).
- **Kode/kaldsvej:** Første uafsluttede kort åbnes ved indgang (`WorkoutSessionScreen.kt:117-132`) → `anyExpandedOnSettled` (`WorkoutCalendarScreen.kt:211-221`) → `hideDateChrome` (`:546`; `WorkoutCalendarContent.kt:115,126,133`) og `setExerciseCardExpanded` → `bottomNavVisible = !isExerciseCardExpanded` (`IronLogScaffold.kt:156-162,409-420`, kommentar "Owner #35"). Topbaren tilføjer "Today · <dag>" (`:290-300`).
- **Sikkerhed:** Påvist. (Kommentaren peger på en ejerbeslutning; jeg har ikke måttet læse den. Fundet vurderer prisen, ikke beslutningen.)
- **Observation/problem/konsekvens:** Den, der åbner Today midt i et pas, ser hverken bundnav eller dato. For at skifte fane eller dag skal man først vide, at et tryk på kortheaderen eller Back (som kan være kapret, LOGIC-B102) får dem tilbage. Ingen synlig vej.
- **Løsning:** Behold udvidelsen, men lad bundnavet blive (56dp kompakt variant) — eller vis en lille "Collapse"/"All exercises"-chip i topbaren, så vejen tilbage er synlig.
- **Omfang:** S–M.

### DS-B101 · P2 · Dagstatus bruger farverne omvendt; færdig dag er næsten usynlig
- **Goldens:** `k1-datestrip-light.png` (færdig dag = bleg blå bølge; missede dage = mørkt X), `workout-calendar-partial-light/dark.png` (ufærdig dag = grøn ring), `workout-calendar-empty-past-*`.
- **Kode:** færdig dag = `primaryContainer`-fyld + 10dp check (`DateStrip.kt:261-267,324-350`, fyld `:330`); partial = `tertiary` ring/prik (`:268-279`); misset = `Lucide.X` i `onSurfaceVariant` (`:280-285`). DESIGN.md:205: "Grøn = fremgang: `tertiary` = færdigt sæt, PR …".
- **Sikkerhed:** Påvist + målt (se §3): fyld mod baggrund 1,17:1 lyst / 1,27:1 mørkt.
- **Observation/problem/konsekvens:** Fremgangsfarven (grøn) sidder på den *ufærdige* dag, mens den færdige dag er blå og næsten forsvinder. Det mest synlige mærke i ugen er de missede dages X. Løfteren ser fiaskoer tydeligere end gennemførte pas — modsat produktets "non-alarming"-stemme.
- **Løsning:** Færdig dag = `tertiary`-bølge (samme som færdigt sæt) med `onTertiary`-check; partial = `outline`-halvcirkel eller `warning`-prik; misset = 6dp `outlineVariant`-prik i stedet for X.
- **Omfang:** S.

### DS-B102 · P2 · To tomtilstands-systemer på samme fane
- **Goldens:** `workout-session-empty-light/dark.png` mod `workout-calendar-empty-past-*`, `-empty-future-*`, `-next-up-*`, `-no-program-*`.
- **Kode:** `EmptyStateLayout` — Material `FitnessCenter`-ikon 64dp @ 0,5 alfa, fuld-bredde fyldt primærknap, links i `TextBlue`, også "Delete workout" (`WorkoutSessionScreen.kt:364-383`; `WorkoutSessionComponents.kt:62-115`). `EmptyStateCompact` — Lucide-ikon i 72dp cirkel, tonal pille-knap, grå tekstknapper (`ui/components/EmptyStates.kt:60-110`; `WorkoutCalendarComponents.kt:94-139,172-193`).
- **Sikkerhed:** Påvist.
- **Observation/problem/konsekvens:** Et tomt pas og en tom dag ligner to forskellige apps. "Delete workout" står som almindeligt blåt link mellem "Import template" og "Jump to today". Desuden centreres indholdet lodret, så CTA'en flytter sig mellem dage (ikonets top ligger ca. 24dp lavere i `no-program` end i `empty-past` `[SKØN, aflæst]`).
- **Løsning:** Slå `EmptyStateLayout` sammen med `EmptyStateCompact`; destruktive links i `error`-farve eller flyttet til topmenu; top-forankr indholdet (fast top-offset), så CTA'en står samme sted.
- **Omfang:** S.

### DS-B103 · P2 · Sheet-titlen er dæmpet i mørkt tema (token-kollision)
- **Goldens:** `picker-dark.png`, `picker-only-replaced-dark.png` mod `-light`.
- **Kode:** Titlen gives `style = headlineMedium` uden farve (`QuickExercisePickerSheet.kt:143-146`), som overskriver header'ens `ProvideTextStyle(... color = onSurface)` (`ui/components/IronLogSheetHeader.kt:61-67`). Farven falder så til `LocalContentColor` = `contentColorFor(sheetContainer)`. I mørkt tema er `surfaceVariant` og `surfaceContainer` begge `#1C2026` (`ui/theme/Theme.kt:147,159`), og M3 matcher `surfaceVariant` først → `onSurfaceVariant` `[SKØN om M3's rækkefølge; effekten er målt]`.
- **Sikkerhed:** Målt: titel `#A3AAB5` i mørkt, `#14171C` i lyst (§3).
- **Observation/problem/konsekvens:** Titlen har samme farve som metadata ("Muscle", "Replacing …"), så hierarkiet flader ud kun i mørkt tema. Samme kollision rammer enhver `Surface(color = surfaceContainer)` uden eksplicit tekstfarve i begge temaer (lyst: begge `#E6E9EE`, `Theme.kt:107,119`).
- **Løsning:** Giv `surfaceVariant` sin egen værdi (fx lyst `#E1E5EB`, mørkt `#22262D`), eller brug `MaterialTheme.typography.headlineMedium.copy(color = onSurface)` i alle sheet-titler. Grep efter `style = MaterialTheme.typography.headline` i `IronLogSheetHeader`-slots.
- **Omfang:** S.

### DS-B104 · P2 · (Test/Testdata) Numpad-goldens viser ikke appens numpad
- **Goldens:** `numpad-fit-873-*`, `numpad-fit-640-*`, `numpad-fit-640-warning-*`, `numpad-*`.
- **Kode:** Testen bygger sin egen `NumpadConfig` (`app/src/test/.../screenshots/NumpadFitTest.kt:145-161`) med "Done" og ASCII "-2.5"; appen bruger `doneLabel = "Close"`, `nextLabel = numpadNextLabel(...)` ("Log set" på RPE) og "−" (U+2212) (`WorkoutCalendarContent.kt:296-310`). Testen reserverer 56 + 68dp til timer/afslut-bar under pad'en (`NumpadFitTest.kt:84-87,106-112`), men appen skjuler begge mens numpaden er åben (`IronLogScaffold.kt:171,436-437`); målt tomt bånd under pad'en: 342px = 124dp.
- **Sikkerhed:** Påvist + målt.
- **Observation/problem/konsekvens:** De goldens, der skal bevise numpadens udseende, viser en anden knaptekst og et layout, brugeren aldrig ser. En ændring af "Close"-teksten eller pladsen fanges ikke.
- **Løsning:** Lad `NumpadFitTest` rendere den rigtige `NumpadOverlay` (gør den test-tilgængelig med en fake VM eller udtræk config-byggeren `numpadConfigFor(input, exercises)`), og fjern reserverede bar-højder fra 1,3×-fixturen.
- **Omfang:** S.

### A11Y-B101 · P2 · Ved 1,3× knækker "Back-off" midt i ordet
- **Goldens:** `workout-set-row-backoff-large-font-light/dark.png` ("Back-o / ff", "set 2 · / 85 %"), `workout-set-row-backoff-2x-*` ("Back / -off").
- **Kode:** 72dp-kolonne minus 8dp start = 64dp; `maxLines = 2` over 1,0× (`WorkoutSetRowComponents.kt:79,86,204,219-248`). Testen `assertBackoffFits` tjekker kun, at tekst ikke klippes (`app/src/test/.../WorkoutSetRowScreenshotTest.kt` `assertWrappedWithoutClipping`).
- **Sikkerhed:** Påvist (golden).
- **Observation/problem/konsekvens:** 1,3× er den mest brugte forstørrelse; rollen bliver ulæselig ("ff" alene på en linje), og rækken vokser til 4 tekstlinjer.
- **Løsning:** Tekst "Back-off" med `softWrap` kun ved bindestreg (brug `Hyphens.None` + `LineBreak.Heading`), eller kort label "B/O" over 1,0× med fuld tekst i semantik; undertitlen kun "85 %" (sætnummeret står allerede i positionen). Udvid testen med "ingen linje starter med et bogstav midt i et ord" (`layout.getLineStart` mod ordgrænser).
- **Omfang:** S.

### LOGIC-B106 · P3 · "Over 2× your best" sammenligner kun med sidste pas
- **Goldens:** `numpad-fit-640-warning-*`, `numpad-warning-*`.
- **Kode:** `referenceWeightMax = history.maxOf { weight }` (`WorkoutSessionInput.kt:36-39`); `history` = seneste pas (`WorkoutDao.kt:401-424`); tekst `WorkoutCalendarMessages.kt:8`.
- **Sikkerhed:** Påvist.
- **Observation/problem/konsekvens:** Efter et deload-pas (60 kg) advarer appen ved normale 125 kg om "2× your best". Falske alarmer vænner løfteren til at ignorere advarslen.
- **Løsning:** Brug `historicalBest1RM`/største vægt nogensinde som reference, eller omformulér: "Over 2× last session — check".
- **Omfang:** S.

### LOGIC-B107 · P3 · Pladelinjen følger målet, ikke rækken; notationen er tvetydig
- **Goldens:** `workout-session-per-side-light/dark.png` ("20 + 20 kg/side").
- **Kode:** `plateLine` beregnes fra `targetWeightKg` (`ExerciseGridCard.kt:165-193`), ikke fra det aktive sæts vægt.
- **Sikkerhed:** Påvist.
- **Observation/problem/konsekvens:** Ændrer løfteren sæt 2 til 105 kg, står der stadig plader for 100 kg. "20 + 20 kg/side" kan læses som 20 kg pr. side.
- **Løsning:** Beregn fra det næste/aktive sæts vægt; skriv "40 kg/side: 20 + 20".
- **Omfang:** S.

### LOGIC-B108 · P3 · Afbrudt træning: tastet numpad-værdi overlever ikke procesdød
- **Goldens:** ingen.
- **Kode:** Kun sidedato i `SavedStateHandle` (`WorkoutSessionViewModel.kt:94,443`); `activeInput` er en almindelig `MutableStateFlow`; `ON_STOP` committer ikke (`WorkoutCalendarScreen.kt:122-133`).
- **Sikkerhed:** Påvist i kode; procesdød i praksis `[UMÅLT]`.
- **Observation/problem/konsekvens:** Et langt opkald + systemets oprydning, og den tastede værdi er væk uden spor. Alt andet (sæt, timer, pas-start) er bevaret — se §1.3.
- **Løsning:** Commit `activeInput` ved `Lifecycle.Event.ON_STOP`.
- **Omfang:** S.

### UI-B101 · P3 · Tre formater for samme slags tal; brand vises forskelligt
- **Goldens:** `picker-light/dark.png` ("Last: 97.5×6", "Hammer Strength"), `workout-session-active-*` ("140 kg × 5 @ 8", "Machine · Hammer Stren…").
- **Kode:** `Formatters.kt:59-62` ("Last: …×…"), `ExerciseGridCard.kt:196` ("Last …×…"), mållinje med enhed og mellemrum; brand-regel `QuickExercisePickerSheet.kt:428-436` (erstatter "Machine") mod `ExerciseGridCard.kt:675-683` (viser begge).
- **Sikkerhed:** Påvist.
- **Observation/problem/konsekvens:** Små forskelle løfteren skal afkode igen på hver flade; brand afkortes i kortheaderen allerede ved 1,0×.
- **Løsning:** Én formatter `formatSetSummary(weight, reps, rpe?)` → "97.5 kg × 6"; samme brand-regel begge steder (brand alene for maskiner).
- **Omfang:** S.

### UI-B102 · P3 · Numpad: ±-trin splittet diagonalt, "Next" ved siden af 0
- **Goldens:** `numpad-fit-873-*`, `numpad-light.png`.
- **Kode:** `NumpadKeyGrid` — "−" i række 3 kolonne 4 (over Done), "+" i række 4 kolonne 3, Next i række 4 kolonne 1 (`ui/components/CustomNumpad.kt:189-246`).
- **Sikkerhed:** Påvist (layout); fejltryk `[UMÅLT]`.
- **Observation/problem/konsekvens:** Ét par handlinger står på tværs af hinanden; "+" står mellem 0 og Done, så et skævt tommeltryk på Done kan blive +2.5.
- **Løsning:** Læg "−" og "+" i samme kolonne (kolonne 4, række 2–3), "." i række 4 kolonne 3, og Next/Done i en separat bundrække eller kolonne.
- **Omfang:** S.

### UI-B103 · P3 · (Test) RpeAuto-kortets mållinje afkortes sandsynligvis; ingen golden
- **Goldens:** ingen (ingen fixture med `RpeAuto` + `history` på et udvidet kort).
- **Kode:** mål + `backoffSuffix` ("· then 2 back-offs at 85 %") + preset i én `Row(maxLines = 1)`, kun preset har `weight` (`ExerciseGridCard.kt:332-368`, suffiks `WorkoutPageBuilders.kt:113-118`).
- **Sikkerhed:** `[SKØN]`: ca. 95 + 165 + 75dp ≈ 335dp mod ≈ 285dp ledig bredde på 393dp.
- **Observation/problem/konsekvens:** Progressionsnavnet eller suffikset afkortes netop på de øvelser, hvor back-off-reglen er vigtigst; regressionen kan ikke ses i goldens.
- **Løsning:** Flyt back-off-suffikset til egen linje; tilføj golden `workout-session-rpeauto-history`.
- **Omfang:** S.

### UX-B106 · P3 · Progressionsjargon på hvert kort; mållinjens farve skifter
- **Goldens:** `workout-session-active-*`, `workout-session-collapsed-*` ("HIT", "Block sync", "Straight sets").
- **Kode:** `presetLabel = progressionPreset.tagLabel()` på både lukket og udvidet kort (`ExerciseGridCard.kt:159,317-326,358-367,402-411`); mål i `primary` udvidet (`:337`), `onSurfaceVariant` lukket (`:390`).
- **Sikkerhed:** Påvist.
- **Observation/problem/konsekvens:** Under et sæt er progressionsmodellen irrelevant; "HIT" er kryptisk. Målet skifter farve, når kortet lukkes, uden at betydningen ændres.
- **Løsning:** Fjern preset-tag fra lukkede kort (behold i udvidet header eller ⋮-menuen); én farve til mållinjen.
- **Omfang:** S.

### UX-B107 · P3 · "Jump to today" tre steder i tre stile
- **Goldens:** `workout-calendar-partial-*` (blåt ikon-link), `workout-calendar-empty-past-*` (grå tekstknap), `workout-session-empty-*` (blåt link).
- **Kode:** `WorkoutSessionScreen.kt:349-357`; `WorkoutCalendarComponents.kt:138`; `WorkoutSessionComponents.kt` via `EmptyStateLink`; plus Back (`WorkoutSessionScreen.kt:108`) og "Today" i strippen.
- **Sikkerhed:** Påvist.
- **Løsning:** Én stil (tekstknap med `Today`-ikon), kun ét sted pr. skærm.
- **Omfang:** S.

### DS-B105 · P3 · DESIGN.md og DateStrip er uenige om valgt dag
- **Goldens:** alle `workout-calendar-*` (tynd kant).
- **Kode:** 1dp kant og `secondaryContainer`-fyld (`DateStrip.kt:233,237`); DESIGN.md:290 siger "2dp SelectedOutline-kant (og primaryContainer-fill)".
- **Sikkerhed:** Påvist.
- **Løsning:** Opdatér DESIGN.md til koden (koden ser rigtig ud), eller omvendt — ét sted.
- **Omfang:** S.

### DS-B106 · P3 · Færdigt sæt og PR-mærke deler grøn bølgeform
- **Goldens:** `workout-session-active-*`, `workout-set-row-*` (færdigt sæt = grøn 9-lappet bølge).
- **Kode:** `DonePolygon = petalPolygon(lobes = 9, …)` i `tertiary` (`ui/components/SetStatusShape.kt:66,192-203`); `PrBadgeShape` 12 lapper i `tertiary` (`ExerciseGridCard.kt:750-765,785-796`). Færdig dag = 9-lappet "cookie" i blå (`DateStrip.kt:304-320`).
- **Sikkerhed:** Påvist.
- **Observation/problem/konsekvens:** Tre betydninger (sæt færdigt, PR, dag færdig) i samme form; PR mister sit særpræg.
- **Løsning:** PR = egen form (fx stjerne/trofæ-ikon) eller `warning`-fyld; sæt og dag deler bølgen og farven (jf. DS-B101).
- **Omfang:** S.

### A11Y-B102 · P3 · Lukket kort ved 2×: 1,5dp til kanten og afkortet mållinje
- **Goldens:** `workout-session-collapsed-2x-light/dark.png`.
- **Kode:** lodret padding 0 når kortet er lukket (`ExerciseGridCard.kt:268-273`); mål og preset `maxLines = 1` (`:385-412`).
- **Sikkerhed:** Målt: kort y 0–203px (74,2dp), sidste tekstlinje slutter y=199 → 1,5dp luft; tekst "140 kg × 5 @ 8 · Bloc…", "St…".
- **Løsning:** `padding(vertical = 8.dp)` også i lukket tilstand; ved fontScale ≥ 1,5 lad mållinjen ombryde og drop preset.
- **Omfang:** S.

### A11Y-B103 · P3 · Kortheaderen mangler udvidet/lukket-tilstand for skærmlæser
- **Kode:** `clickable(onClickLabel = "Collapse"/"Expand", role = Button)` uden `stateDescription` (`ExerciseGridCard.kt:260-266`); chevron er `clearAndSetSemantics` (`:566-568`).
- **Sikkerhed:** Påvist i kode; TalkBack `[UMÅLT]`.
- **Løsning:** `semantics { stateDescription = if (isExpanded) "Expanded" else "Collapsed" }` på headeren.
- **Omfang:** S.

### A11Y-B104 · P3 · Input-celler og taster skiller sig knap ud fra fladen
- **Goldens:** `workout-calendar-*`, `numpad-fit-*`.
- **Kode:** celle `surfaceContainerHighest` på kort `surfaceContainer` (`WorkoutSetRowComponents.kt:617-621`); tast `surfaceContainerHighest` på pad `surfaceContainerHigh` (`CustomNumpad.kt:313-314,101`).
- **Sikkerhed:** Målt: celle/kort 1,14:1 lyst, 1,34:1 mørkt; tast/pad 1,08:1 lyst, 1,17:1 mørkt (§3).
- **Observation/problem/konsekvens:** I genskin på gulvet er det svært at se, hvilke tal der er redigerbare; teksten bærer alene forskellen (fed vs. regular).
- **Løsning:** Hæv cellefladen ét trin (lyst `#C9D1DB`) eller tilføj 1dp `outlineVariant`-kant på åbne celler.
- **Omfang:** S.

---

## 3. Målinger

Alle med `C:/Users/thyge/AppData/Local/Programs/Python/Python314/python.exe .agents/skills/ui-measure/uimeasure.py`; tokenværdier fra `ui/theme/Theme.kt:84-162`; 2,75 px/dp (1080px / 393dp). Udtræk af ekstremfarve i et område med eget Pillow-script `scratchpad/review9/ext.py` (lyseste/mørkeste pixel).

| Golden / token | Region | Kommando | Resultat |
|---|---|---|---|
| færdige sæt-værdier | `onSurfaceVariant` på `surfaceContainer` | `contrast "#555D6B" "#E6E9EE"` / `"#A3AAB5" "#1C2026"` | 5,45:1 L / 6,99:1 D |
| pladsholder-værdi | `onSurface`@0,65 på `surfaceContainerHighest` | `contrast "#14171C" "#D5DBE3" --alpha 0.65` / `"#E6E8EC" "#30363F" --alpha 0.65` | 4,83:1 L / 5,21:1 D |
| tom RPE "—" | `onSurfaceVariant` på `surfaceContainerHighest` | `contrast "#555D6B" "#D5DBE3"` / `"#A3AAB5" "#30363F"` | 4,76:1 L / 5,20:1 D |
| "Discard" i partial-banner | `error` på `background` | `contrast "#BA1A1A" "#F9FAFB"` / `"#FFB4AB" "#121418"` | 6,18:1 L / 10,86:1 D |
| numpad-advarsel | `warning` på `surfaceContainerHigh` | `contrast "#8A5A00" "#DEE3EA"` / `"#F5B83D" "#262B33"` | 4,60:1 L / 8,00:1 D |
| tomtilstands-tekstknapper | `onSurfaceVariant` på `background` | `contrast "#555D6B" "#F9FAFB"` / `"#A3AAB5" "#121418"` | 6,35:1 L / 7,88:1 D |
| planlagt ✓-ring (ikke-tekst) | `outline` på `surfaceContainer` | `contrast "#6F7787" "#E6E9EE"` / `"#808A99" "#1C2026"` | 3,70:1 L / 4,68:1 D |
| numpad trin/Next-kant | `outline` på `surfaceContainerHigh` | `contrast "#6F7787" "#DEE3EA"` / `"#808A99" "#262B33"` | 3,49:1 L / 4,07:1 D |
| partial-dagsmarkør | `tertiary` på `background` | `contrast "#0B7A53" "#F9FAFB"` / `"#34D399" "#121418"` | 5,12:1 L / 9,59:1 D |
| færdig-dag-bølge (DS-B101) | `primaryContainer` på `background` | `contrast "#DCE9FF" "#F9FAFB"` / `"#0E2A4A" "#121418"` | **1,17:1 L / 1,27:1 D** |
| færdig-dag-check | `onPrimaryContainer` på `primaryContainer` | `contrast "#0B3A80" "#DCE9FF"` / `"#BFDCFF" "#0E2A4A"` | 8,88:1 L / 10,28:1 D |
| input-celle mod kort (A11Y-B104) | `surfaceContainerHighest` på `surfaceContainer` | `contrast "#D5DBE3" "#E6E9EE"` / `"#30363F" "#1C2026"` | 1,14:1 L / 1,34:1 D |
| tal-tast mod pad (A11Y-B104) | `surfaceContainerHighest` på `surfaceContainerHigh` | `contrast "#D5DBE3" "#DEE3EA"` / `"#30363F" "#262B33"` | 1,08:1 L / 1,17:1 D |
| `picker-dark.png` titel (DS-B103) | x 60–414, y 90–150 px | `ext.py … max` | `#A3AAB5` (= `onSurfaceVariant`) |
| `picker-light.png` titel | samme | `ext.py … min` | `#14171C` (= `onSurface`) |
| `picker-only-replaced-dark.png` titel | x 60–460, y 70–125 | `ext.py … max` | `#A3AAB5` |
| `workout-calendar-light.png` chrome over listen | kortflade ved x=60 | `fill --color "#E6E9EE" --box 60:61:0:2400` | kort starter y=308px = **112dp** |
| `workout-calendar-light.png` kort, 1 sæt | samme | samme | 590px = 214,5dp højt |
| `numpad-fit-873-light.png` pad | x 5–20 | `fill --color "#DEE3EA" --box 5:20:0:2400` | pad slutter y=2058 → **124dp** tomt bånd under (= 56 + 68 reserveret) |
| `workout-session-collapsed-light.png` | x=960 | `fill --color "#E6E9EE" --box 960:961:0:300` | lukket kort 64,7dp |
| `workout-session-collapsed-2x-light.png` | x=960 + tekstbånd x 90–600 | `fill …` + `rhythm --box 90:600:0:700` | kort 0–203px (74,2dp); tekst slutter y=199 → **1,5dp** til kant |

Åbnede goldens: 47 billeder (alle 20 tilstande fra "De 133" i mit område i begge temaer; øvrige: `workout-calendar-loading-light`, `workout-session-collapsed-light`, `-collapsed-large-font-dark`, `-collapsed-2x-light`, `workout-set-row-light`, `numpad-light`, samt `k1-datestrip-light` som bevis for DS-B101).

---

## 4. Input til samleren

**3 største styrker**
1. Logning med ét tryk: planlagte værdier står som pladsholder og logges direkte; Next-kæden KG → REPS → RPE → "Log set" → næste uloggede sæt, også på tværs af øvelser (`WorkoutSessionInput.kt:131-212`).
2. Robust mod afbrydelser: sæt skrives sekventielt med fejlbesked, timerens deadline overlever genstart, pas-start og vist dag gemmes (§1.3); fortryd på slet/swap.
3. Rent sæt-gitter med tydelig tilstandstrappe (planlagt → aktiv → færdig) og målbart gode kontraster på alle tekster (≥ 4,6:1); numpadens pladsbudget er testet ved 1,3–2,0× (`NumpadFitTest`).

**3 mest kritiske svagheder**
1. Indtastning kan tabes eller gemmes uforudsigeligt: tryk på anden celle kasserer (LOGIC-B101), fem udgange med forskellige regler (UX-B101), echo viser "—" (UX-B102).
2. Back er upålidelig på Today, så snart en nabodag har et pas (LOGIC-B102).
3. Tekst og tal, der lover mere end koden gør: "rest day" (LOGIC-B103), RPE-"autoregulering" uden RPE (LOGIC-B104), "Last" = sidste back-off (LOGIC-B105), "2× your best" = sidste pas (LOGIC-B106).

**Bevar:** sæt-gitteret og tilstandstrappen · ét-tryks-log med pladsholder · Next-kæden · timer-som-pille i topbaren mens numpaden er åben · fortryd-snackbars · bekræft kun swap, når sæt er logget · nul-kg-afvisning.
**Fjern / sammenlæg:** partial-bannerets "Finish"/"Discard" (UX-B103) · afslut-baren som selvstændig bar → del plads med timeren (UX-B104) · preset-tag på lukkede kort (UX-B106) · `EmptyStateLayout` → `EmptyStateCompact` (DS-B102) · dubletter af "Jump to today" (UX-B107) · `RotationVolumeBar` under aktiv træning.

**Score 1–5 set fra B1**
| # | Dimension | Score | Begrundelse |
|---|---|---|---|
| 1 | Visuel kvalitet & æstetik | 4 | Rolige kort og et stramt gitter; trækkes ned af statusmarkører og to tomtilstands-stilarter. |
| 2 | Typografisk hierarki & læsbarhed | 4 | Klart talhierarki (36/24/18sp, `tnum`), men 1,3× knækker ord og 2× afkorter mållinjen. |
| 3 | Farvesystem (mørk & lys) | 3 | Gode tekstkontraster, men grøn/blå bruges omvendt på dagsstatus, og token-kollision dæmper titler i mørkt. |
| 4 | Komponent- & DS-konsistens | 3 | To tomtilstande, tre "Jump to today", tre talformater, delt form for færdig/PR. |
| 5 | Layout, alignment & pladsbudget | 3 | Logning har god plads (409–621dp), oversigten kun 198dp på 640dp; 148dp til timer + Finish. |
| 6 | Navigation & IA | 3 | DateStrip + pager er intuitive; navigation forsvinder som standard, og Back kan kapres. |
| 7 | Træningskontekst / "træt hjerne" | 3 | Ét-tryks-log er fremragende; numpadens udgange og tabte værdier er farlige ved udmattelse. |
| 8 | Forretningslogisk gennemskuelighed | 2 | Flere tekster lover noget koden ikke gør (rest day, RPE-auto, Last, 2× best). |
| 9 | Tilgængelighed (WCAG & targets) | 4 | Targets ≥ 48dp, gode labels på log-knap og celler; svage fladegrænser og ordknæk. |
| 10 | Samlet modenhed | 3 | Teknisk robust og testet, men to P1-fejl i kerneflowet og flere vildledende tekster. |

---

## 5. Til samleren (uden for B1)
- Token-kollisionen `surfaceVariant == surfaceContainer` (begge temaer, `Theme.kt:107,119,147,159`) påvirker sandsynligvis andre sheets/kort med `Surface(color = surfaceContainer)` uden eksplicit tekstfarve — tjek C/D/E.
- `FinishWorkoutBar`'s tekst "Log a set first" kan ikke vises, fordi baren kun er synlig ved ≥ 1 logget sæt (`IronLogScaffold.kt:436-437` mod `ScaffoldBars.kt:97`) — død copy (område A).
- `NavigationBar`-højden (80dp) er M3-standard og ikke sat i koden; skærmbudgetter i område A bør bruge den målte værdi.
- Rest-timeren starter også efter pasets sidste sæt (`WorkoutSessionToggle.kt:152-155,332-336`), så timer og "All sets logged · Finish workout" stables, mens løfteren vil afslutte (område A/B2).
- `CopyHistoryBottomSheet`, `ExerciseNotesSheet` og post-session er ikke gennemgået her (B2).
