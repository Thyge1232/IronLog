# Komplet UI/UX-review & Endelig Handlingsplan — IronLog (v2, efterprøvet)

**Status:** `[IMPLEMENTERET 2026-12-09]` — alle 4 faser (**Fase A–D**) implementeret under ejerbeslutning `#144`; goldens re-recordet og inspiceret (`docs/redesign/golden-manifest-2026-12-09-ux-v2.json`, `[AUTO-BESLUTTET — kræver ejer-review]`).  
**Dato:** 2026-12-09  
**Metode:**
1. **Fase 1 (frit golden-review):** 9 helt uafhængige UI/UX-reviewere gennemgik alle **347 / 347** Roborazzi-goldens (`app/src/test/screenshots/`) uden adgang til `DESIGN.md`, `owner_decisions.md` eller projektbegrænsninger.
2. **Fase 2 (konsolidering):** Samlet til 30 rangordnede forslag (`v1`).
3. **Fase 3 (3 friske plan-reviewere):** Efterprøvet mod (A) UX-kohærens & gym-ergonomi, (B) den faktiske Kotlin/Compose-kode (`fil:linje`), og (C) eksisterende ejerbeslutninger (`owner_decisions.md`) + `DESIGN.md`.
4. **Fase 4 (denne v2):** Alle 13 falske præmisser/golden-artefakter er fjernet, 5 indbyrdes UX-konflikter er løst, faserne er omrokeret så systemfundamentet kommer først, og alle punkter er tydeligt mærket `🟢 [Fri bane]` vs. `🟡/🟠 [Udfordrer #XX]`. **0 Room-migrationer kræves** i hele Fase A–D!

---

## 1. Styrker der skal bevares (IronLogs DNA)

1. **Form-kodet sætstatus & klar sæt-rytme:** Tinted emerald bølgebadge på færdige sæt så loggede sæt falder visuelt tilbage, mens næste sæt træder skarpt frem (`workout-session-active-*`, `set-status-*`).
2. **Træningsfaglig tyngde:** Live skiveberegning i øvelseskortet (`60 kg/side: 3 x 20`), gennemsigtig autoregulering med begrundelser i *Next time*, maskin-brand + startvægt-model, 10-ugers cyklusgraf i Volume Cockpit og granulær AI-patch-import (med 24t DataStore-Undo).
3. **Rolig 4-fanes struktur & editorial topbar:** `Today · Program · Exercises · Progress` med kompakt blok-kontekst.
4. **Tillids- og sikkerhedsnet:** Automatisk pre-restore snapshot, beroligende fejlbeskeder (*"Your training is still saved"*), frivillig survey og hurtig kropsvægt-stepper (`±1.0 / ±0.1`).

---

## 2. Ændringslog fra v1 → v2 (efter 3 friske plan-reviews)

### A. 13 falske præmisser / golden-artefakter fjernet (Reviewer B)
- **Mørk modal-scrim (`UX-01`):** `Theme.kt:156,330-331` er allerede `#000000 @ 60%`. Den grå scrim i goldens skyldes kun manglende mørk `Surface`-wrapper i `IronLogSheetScreenshotTest.kt:48-51` & `PostWorkoutSurveyScreenshotTest.kt:35-43` → flyttet til lille test-fix.
- **`Paste & Analyze` (`UX-08`):** `AiExportSections.kt:480-492` kalder allerede `onParseClick()` ved `Paste` → kun knapteksten skal ændres fra `"Paste"` til `"Paste & Analyze"`.
- **Dynamisk dialogtitel & 0dp-margin (`UX-10`):** `"Change brand?"`/`"Change equipment?"` findes allerede (`EditExerciseScreen.kt:213-220`), og `IronLogConfirmDialog.kt:46` har allerede standard M3-marginer → i stedet tilføjet **konsolidering af 6 skærme der omgår `IronLogSnackbarHost`** + 3 dialoger med afvigende `20.dp` hjørneradius.
- **FAB bund-padding (`UX-13`):** `96dp`/`108dp` bund-padding findes allerede (`TrainingProgramListScreen.kt:315`, `ExerciseLibraryScreen.kt:464`) og løser ikke overlap før scroll → eneste reelle løsning er at **flytte `+` til TopBar** (rykket op i P0!).
- **Inline gemte metrics & blå BW-border (`UX-18`):** `SessionMetricsRow` viser allerede gemte værdier inline (`PostSessionFlashComponents.kt:509-514`), og `IronLogTextField.kt:26-28` har allerede neutral `unfocusedBorderColor` → fiks blot initial-fokus i `PostWorkoutSurveyDialog`.
- **`sl-sheet` venstre `⇄`-ikon (`UX-21`):** Findes kun i testen `IronLogSheetScreenshotTest.kt:162-168`, ikke i produktion.
- **Skjul JSON-format, permanent privacy-accept & 4-trins alderslogik (`UX-22`):** JSON er allerede skjult bag `"Show format"` (`AiExportSections.kt:448-473`), privacy-accept gemmes allerede permanent (`HAS_SEEN_AI_DISCLAIMER_KEY`), og 4-trins alders-logikken findes allerede (`WorkoutSessionComponents.kt:49-67`).
- **Skjul Finish-bar under hvile & 0dp `s15b`-footer (`UX-23`):** `Finish`-bar skjules allerede under aktiv hviletimer (`IronLogScaffold.kt:578-583`), og `IronLogBottomSheet.kt:136` har allerede `20dp` gutter (`s15b-footer-font2` er kun et test-artefakt).
- **Full Prompt top-fade ved scroll=0 & `Last`-præfiks (`UX-24`):** `FullPromptSheet.kt:99-104` er allerede scroll-aware, og `Last`-præfiks findes allerede (`ExerciseGridCard.kt:690`).
- **Bundbar med 0 aktive faner (`UX-25`):** Findes ikke i produktion (`IronLogScaffold.kt:501-523`), kun i `ShellBarsScreenshotTest.kt:308-315`.
- **e1RM ved 1 session (`UX-27`):** Vises allerede (`ProgressScreenComponents.kt:518-524`) — kun `delta` kræver ≥2 pas.
- **`Undo last AI patch` (`UX-29`):** Allerede fuldt implementeret med 24t DataStore-persistering (`AiExportPatchHandler.kt:307-384`, `#95`).

### B. 5 indbyrdes UX-konflikter & gym-fælder løst (Reviewer A + B + C)
1. **Systemfundament først:** `UX-16` (knaphøjder, segmented controls, steppers, typografi) og `UX-13a` (FAB-overlap) rykket op i **Fase A** før skærm-runderne.
2. **Ingen swipe-to-delete i `UX-12`:** Horisontal swipe kolliderer direkte med `HorizontalPager` (dato-swipe), `#4` (celle-swipe) og `#66/#125.3` → erstattet af **tap på sætnummer → kompakt slet-popover + Undo**.
3. **Ingen `−15` i live Rest-bar (`UX-04`) og ingen 2-linjers numpad-header (`UX-03`):** Holder live rest-bar på max 3 touch-venlige handlinger (tap på tiden åbner presets) og forværrer ikke 640dp-viewporten i numpad.
4. **Live pas-status i TopBar/session-header (`UX-26`):** Flyttet væk fra `Finish`-baren (som allerede skjules under hviletimer i 75% af passet), og *"Pin to exercise"* genbruger eksisterende `Exercise.notes` (`Exercise.kt:18`) uden DB-migration.
5. **Slanket scope & samlede skærme:** Hele Post-Session (`UX-07`+`UX-17`+`UX-18`) samlet i Fase B; hele AI Coach (`UX-08` ned fra P0→P1 + `UX-22`) samlet i Fase C; `Vibrate when rest ends` + `Keep screen awake` udskilt fra `UX-29` og rykket op i **P1 (Fase B)**; `Duplicate`/`Replace`/`Default rest timer` (genbruger `UserPreferencesRepository.setExerciseRestSeconds`) rykket op i **P2 (Fase C)**; `UX-30` nedlagt (kun *konkret bruger-eksempel* reddet ind i `UX-19`; *session-note* parkeret til næste Room-migration v46 sammen med `O-M2-D`; `kg/lb` droppet jf. `#57`; `0.5×` sekundære droppet jf. `#25/#77`).

---

## 3. Endelig rangordnet anbefalingsliste (`v2` — 29 aktive punkter, P0 → P3)

**Mærkning:**  
- 🟢 **`[Fri bane]`** = kan bygges straks uden at omgøre tidligere beslutninger.  
- 🟡 **`[Delvis fri bane]`** = fri-bane-kerne kan bygges straks; 1–2 delforslag kræver ejer-nik.  
- 🟠 **`[Ejer-valg]`** = hovedgrebet genåbner bevidst en tidligere ejer-/telefonbeslutning.

| ID | Prio | Beslutning | Område | Anbefaling (tilpasset v2) | Impact | Effort | Fase |
|---|---|---|---|---|---|---|---|
| **UX-13a** | **P0** | 🟡 Udfordrer `DESIGN.md:326` | Program List & Exercises | Fjern overlappende Extended FABs (`Plank` / `5/3/1 BBB`) ved at flytte `+` til TopBar | Høj | S | **A** |
| **UX-10** | **P0** | 🟡 Dialoger = 🟢 · Snackbar = `DESIGN.md` | System · Snackbar & Dialoger | Stak 3-knaps `BrandChangeDialog` vertikalt + vis antal sæt; ensret 3 dialog-radier; saml 6 skærme på `IronLogSnackbarHost`; hæv dark snackbar + light `Undo`-kontrast | Høj | S–M | **A** |
| **UX-09** | **P0** | 🟢 Fri bane | Program Builder · Edit Sheet | Flyt destruktiv `Remove from day` til top-ikon/overflow (med Undo) og bevar rent auto-save; flyt blok-forklaring op til `Sets` + adskil `Reps/kg/RPE`-felter | Høj | S | **A** |
| **UX-05** | **P0** | 🟠 Udfordrer `#68/#108/#110/#128` | Progress · Sparklines | Fix misvisende stejl grøn kurve ved `~ flat` (procentbaseret min y-spænd + neutral streg ved flad trend + ensartet taldelta; bevar neutral nedgang jf. `#108` medmindre ejer vælger amber) | Høj | S | **A** |
| **UX-02** | **P0** | 🟠 Udfordrer `#20/#25` | Today / Log · Sæt-status | Erstat tomt blåt squircle ved aktiv redigering med cirkel + dæmpet flueben (bevar IronLogs tinted emerald bølgebadge på færdige sæt!) | Høj | S | **A** |
| **UX-01** | **P0** | 🟠 Udfordrer `#20/#70/#74` | System · Overflader & Borders | Definér én border-kontrakt (tonal separation som standard, færre hairlines); valgfri Light Mode-omvending (hvide kort på kølig grå canvas uden tunge shadows) + test-wrapper-fix for mørk scrim | Høj | L | **A** |
| **UX-16** | **P0** | 🟡 Stepper = 🟢 · Rest = `#20/#76` | System · Komponenter | Byg én samlet Segmented Control (`1M/3M/1Y`, `4W/12W`, `kg|×BW`, `Export|Import`); fix stepper-label-kollision + press-feedback; ejer-valg på fælles knaphøjde/dark-CTA-hvid/chip-form/`IronLogCellValue` | Høj | M–L | **A** |
| **UX-06** | **P0** | 🟠 Udfordrer `#6/#22/#47/#76` | Volume Cockpit | Semantisk farvekodning af overvolumen-bars (`21/16`, `12/5` forbi målstregen i amber/rød + farvet statuslabel); ejer-valg om at skjule tom `Actual —` | Høj | S–M | **B** |
| **UX-03** | **P0** | 🟡 640dp/KG/fliser = 🟢 · `1-2-3` = `#55` | Log · Numpad | Mobil cifferorden (`1-2-3`, uden toggle), `+` over `−`, ramme-frie ciffer- vs. aktionsfliser, kompakt 1-linjes header (~44dp), ensret CTA/`−`, 640dp scroll-clearance & bredere `KG` | Høj | M | **B** |
| **UX-04** | **P0** | 🟡 `Skip`/fill = 🟢 · Grøn/presets = `#20/#75/#89` | Log · Hviletimer | Adskil/nedton `Skip` fra `+30` (drop `−15`, lad tap på tiden åbne presets), fuld-højde blødt progress-fill, løft preset-menu 8dp, tilføj `2:30`+`Custom` og tydeligt overtidsskift | Høj | M | **B** |
| **UX-29a** | **P1** | 🟢 Fri bane | Settings · Gym-essentials | Tilføj **`Vibrate when rest ends`** og **`Keep screen awake during workout`** (daglig gym-værdi, kun DataStore) | Høj | S | **B** |
| **UX-07** | **P1** | 🟢 Fri bane | Post-Session · Bundbar | Slank 3-etagers bundbar (~25%) til én primær `Done` + kompakt `Share/Export`-ikon i top/scroll; skjul `Last backup today` når opdateret | Høj | S | **B** |
| **UX-17** | **P1** | 🟡 Records/rækkefølge = 🟢 · Guld/override = `#20/#86e` | Post-Session · PR & Next time | Flyt **Records over Next time**, vis selve rekordsættet (`90 kg × 6 · 108 kg e1RM`), fjern `Also a block PR` og negativ `−7.9 kg`-støj; stram Next time-rytme + 1-linjes Hold (evt. bevidst override-sheet med Undo) | Høj | M–L | **B** |
| **UX-18** | **P1** | 🟡 Fokus/`↑`/BW-chip = 🟢 · `≤6` = `#24` | Post-Session · Survey | Fjern initial-fokus-border på tomt Bodyweight-felt, fjern `↑`-pile, foreslå sidste kropsvægt som chip, omdøb `6` → `≤6` (ingen 6. knap) | Høj | S | **B** |
| **UX-12** | **P1** | 🟡 Topbar/Finish = 🟢 · Slet-flow = `#66/#125.3` | Log · Edit-mode & Slet | Synlig `Done`-knap i topbar ved `Editing`, direkte `Finish`-knap + luft på `Unfinished · 1/1 sets`; hurtig sletning via **tap på sætnummer → kompakt slet-popover + Undo** (IKKE swipe-to-delete!) | Høj | M | **B** |
| **UX-14** | **P1** | 🟡 Next up/Delete = 🟢 · Links = `#138` | Today · Next up & Empty | Rigt "Next up"-pas-preview (øvelsesliste, sæt, muskler — uden gættet varighed), skub `Delete workout` helt nederst bag divider; ejer-valg på solid CTA/venstrejusterede links | Høj | M | **B** |
| **UX-15** | **P1** | 🟡 Banner/Today = 🟢 · Farver/scroll = `#65/#135` | Today · MuscleBar & DateStrip | Gør 1-linjes MuscleBar horisontalt scrollende med blød fade-kant (fix `Quads 1...` på 360dp, ingen tykke chips); løft `Week complete`-banner + kort `Today`-label ved large font; ejer-valg på DateStrip-farver (`#135`) | Høj | S–M | **B** |
| **UX-19** | **P1** | 🟡 Live-bar/eksempel = 🟢 · Deload-tekst = `#76/#124` | Volume Cockpit · Edit & Deload | Live muskel-bar i leverandør-sæteditor + stepper-luft; konkret bruger-eksempel i `Volume target calculation`; `Show muscles`-knap i tom tilstand + trykbar Builder-genvej; bevidst Deload-banner (ejer-valg mod `#76`) | Høj | M | **B** |
| **UX-26** | **P1** | 🟡 Status/Pin/Hviledag = 🟢 · Copy = `#132` | Log · Live Status & Pin-noter | Vis live sessionsstatus (`42 min · 9/14 sets`) i **TopBar/session-header**; tilføj **"Pin to exercise"**-toggle på Exercise Notes (genbruger eksisterende `Exercise.notes`, 0 migration!); `"Next up"`-genvej på hviledage; ejer-valg på Copy History-tællere (`#132`) | Høj | M | **B** |
| **UX-08** | **P1** | 🟡 Layout/pil = 🟢 · Amber = `#92c` | AI Coach · Import Diff | Klap rå JSON til 1-linjes status efter analyse, ændr `"Paste"`-label til `"Paste & Analyze"`, fastgør `Apply Selected` i sticky bundbar, ret opadpil (`↗` → `↘`) ved deload & stram diff-rækker | Høj | M | **C** |
| **UX-22** | **P1** | 🟡 Restore/Privacy = 🟢 · Farve/antal = `#30/#85` | AI Coach & Backup · Tillid | Rolig 1-linjes AI-forklaring i Import empty state; skjold + 3 punkter + `"Copy prompt"` på Privacy-gate; neutralt Restore-ikon på hvileskærm, `"Automatic safety snapshots"`, fil-vs.-telefon-antal i Restore-dialog & 3-trins backup-farve (OK/Due/Overdue) | Høj | M | **C** |
| **UX-11** | **P1** | 🟠 Udfordrer `#111` | Program Builder · Dag-tabs | Gør dags- vs. program-`⋮` utvetydig; behold `FlowRow` ved normal skrift (`#111`) og skift automatisk til enkelt-linjet scroll ved `fontScale ≥ 1.3` (eller rent scroll ved ejer-valg) | Høj | M | **C** |
| **UX-13b** | **P1** | 🟡 Hierarki/split = 🟢 · `⋮`-plads = `#129.3` | Program List · Kort | Tydeligt visuelt hierarki på aktivt programkort (accent + uge-fremdrift + split-preview af dagnavne), titel `Programs`; ejer-valg om `⋮` op i top-højre (`#129.3`) | Mellem | M | **C** |
| **UX-20** | **P1** | 🟡 Margin/filter/Batch = 🟢 · `✓` = `#131` | Exercises · Library, Batch & Editor | Fyldte cirkler (`●✓`/nummererede) + sticky bund-`Add N` i Batch; fast venstremargen (`★` væk fra venstrekant); én fælles filterlinje (`All muscles ▾`, `All equipment ▾`, `Favorites`, `Recent`); stop hoppende `✓`-chips på single-select + fold kun `Secondary muscles` (behold `Starting weight` synlig for Machine/Barbell) | Høj | M | **C** |
| **UX-21** | **P1** | 🟡 Filter/Brand = 🟢 · `Clear all` = `#72` | Pickers (Log, Brand, AI) | Del filterlinje-komponent fra `UX-20` i Log Picker + flyt `+ New` til header; fuldbredde rækker + `+ Add brand` i Brand Picker; omdøb AI Picker til `Trend exercises` + tomme multiselect-markører (ejer-valg på neutral `Clear all`) | Høj | M | **C** |
| **UX-23** | **P2** | 🟢 Fri bane | Tværgående 1.3×/2× & 360dp | 2-linjers *Best this period* (`Bench Pr...`), fast `weight(1f)` på periode-pills, højere bottom-nav opacitet ved 2×; udstyr på meta-linje ved >1.15× (`Ba.../Ha...`); balancerede 2× rest-bar-knapper; kortere AI-tabs uden `✓` + ens bundknap-skrift; vertikal Backup 2×; kollaps fravalgt `Block sync`-preview i Progression 360dp + `v`/`^`-ikon; 1-linjes `Weekly baselines` + luft om `20` | Høj | M | **C** |
| **UX-24** | **P2** | 🟡 `82.4 kg`/copy = 🟢 · Termer = `#36/#62/#107a/#133` | Tværgående Copy & Mikro-UX | **Fri bane:** `82.4 kg` + `+`-ikon i hjørnet, skjul `Ask the coach` ved 0 pas, ret danglish (`thin basis`, `no own rest`, `uncommitted`, `Discard note?`), flyt `PLANNED_SETS_NOTE` til `(i)`-dialog, bevar sætnummer på back-offs (`2 · B/O 85%`). **Ejer-valg:** `Block sync`-navn (`#36`), `Target`-præfiks (`#107a`), `e1RM (no RPE = 8)` (`#133`), ord-/tokental (`#62`), grøn/amber prik på Builder volumenkort (`#47`) | Mellem | S–M | **C** |
| **UX-25** | **P2** | 🟡 Nav/skeleton-form = 🟢 · Kant = `#74` | Navigation & Skeletons | Hæv kontrast på mørk aktiv bottom-tab (fyldt aktivt ikon + 0.5dp top-hairline), ryd `⋮`+`⚙` i TopBar; naturtro skeleton-geometri (åbent+kollapsede kort i Today; fjern 3 falske chips i Program List); ejer-valg på kantløse mørke skeletons (`#74`) | Mellem | S | **C** |
| **UX-28** | **P2/P3** | 🟢 Fri bane | Program · Livscyklus | **P2 (Fase C):** `Duplicate program`, `Duplicate day`, `Replace exercise` + `Default rest timer` i Builder-sheet (genbruger `UserPreferencesRepository.setExerciseRestSeconds`, 0 migration!) + tappbar vægt-increment-chip (`+1.25/+2.5/+5 kg`). **P3 (Fase D):** Hurtige split-skabeloner i tomme tilstande | Høj | M–L | **C/D** |
| **UX-27** | **P3** | 🟢 Fri bane | Progress · Analyse & Bodyweight | Fuld interaktiv Exercise Detail (akser, scrub, metric-skift, Rep-PR-tabel, fuld historik); Bodyweight-graf med 7d glidende trendlinje + vejningshistorik; `All`-tidsperiode; tap-chevrons & dæmpet `×BW`-preview ved manglende vægt | Høj | L | **D** |
| **UX-29b** | **P3** | 🟢 Fri bane *(ekskl. `kg/lb` `#57`)* | Backup · Automation | Valgfri lokal backup-påmindelse og/eller automatisk SAF-mappe-backup (persistable URI + WorkManager) | Mellem | L | **D** |

*(**Parkeret til næste Room-migration v46** sammen med `O-M2-D`: `Session-note` på `PlannedWorkout`, da ingen andre punkter kræver Room-migration. **Fravalgt efter review:** `kg/lb` (`#57`), `0.5×` sekundære muskler (`#25/#77`), swipe-to-delete (`#4/#66`), `−15` i live rest-bar (`#75`), delbare social-media PR-kort, udstyrsikoner pr. biblioteksrække.)*

---

## 4. Revideret faseopdelt eksekveringsplan (`v2`)

### Fase A — Systemfundament & P0 Quick Wins *(bygges FØRST så alt bagefter står på ens komponenter)*
- **Kan startes straks (`🟢 Fri bane`):** `UX-13a` (flyt `+` til TopBar), `UX-10` (dialog-fixes + `IronLogSnackbarHost` på 6 skærme), `UX-09` (Exercise Edit Sheet), `UX-16` (stepper-luft/press-feedback + samlet Segmented Control), + 5 golden-test-wrapper fixes (`IronLogSheetScreenshotTest`, `PostWorkoutSurveyScreenshotTest`, `IronLogSheetFooterFontScaleTest`, `nav-bottom-none`).
- **Ejer-afklaring før Fase A låses:** `UX-01` (Light Mode-omvending + border-kontrakt), `UX-02` (aktiv sæt-cirkel m. dæmpet flueben), `UX-05` (sparkline min y-spænd + neutral `~ flat`), `UX-10`/`UX-16` (mørk snackbar + knap-/chip-ensretning).

### Fase B — Live Gym-flow, Post-Session & Volume Cockpit *(samlet pr. skærm — ingen dobbeltarbejde)*
- **Live Log:** `UX-03` (Numpad), `UX-04` (Hviletimer), `UX-12` (top-`Done`, uafsluttet `Finish`, tap-på-sætnummer slet), `UX-14` (Next up-preview + `Delete workout` nederst), `UX-15` (scrollende 1-linjes MuscleBar + `Week complete`), `UX-26` (live pas-status i TopBar + `Pin to exercise` via `Exercise.notes`), `UX-29a` (`Vibrate when rest ends` + `Keep screen awake`).
- **Samlet Post-Session-runde:** `UX-07` + `UX-17` + `UX-18` (slank bundbar, Records over Next time m. rekordsæt, survey fokus/chip/`≤6`).
- **Samlet Volume Cockpit-runde:** `UX-06` + `UX-19` (overvolumen-semantik, live muskel-bar i sæteditor, konkret target-eksempel, Deload-banner).

### Fase C — Program, Library, Pickers, AI Coach, Backup & 2×/360dp-hærdning
- **Program & Pickers:** `UX-11` (dag-tabs adaptiv scroll ved ≥1.3× + klar `⋮`), `UX-13b` (aktivt programkort + split-preview), `UX-20` + `UX-21` (fælles filterlinje, Batch Selection, fast venstremargen, `+ Add brand`, hop-fri Editor), `UX-28` (P2-del: `Duplicate program/day`, `Replace exercise`, `Default rest timer`, tappbar increment).
- **AI Coach & Backup:** `UX-08` + `UX-22` (kollapset JSON, sticky `Apply Selected`, retningskorrekt deload-pil, stramme diffs, forbedret Privacy-gate & Restore-dialog m. antal).
- **Tværgående finish:** `UX-23` (alle 1.3×/2×/360dp-fixes), `UX-24` (copy/danglish + `82.4 kg`), `UX-25` (mørk bottom-nav-kontrast + naturtro skeletons).

### Fase D — Større produkt- og funktionsløft *(0 DB-migrationer)*
- `UX-27` (fuld interaktiv Exercise Detail + Bodyweight-graf med 7d trend + `All`-periode).
- `UX-28` (P3-del: hurtige split-skabeloner i tomme tilstande).
- `UX-29b` (valgfri lokal backup-påmindelse / SAF auto-backup).

---

## 5. Låste ejerbeslutninger (`#144`, 2026-12-09)

Alle 12 åbne retningsvalg er afgjort i ejerinterviewet og registreret i `docs/redesign/owner_decisions.md` (`#144`). Handlingsplanen er klar til eksekvering uden yderligere åbne beslutninger:

1. **Udseende & Light Mode (`UX-01`, `UX-25`):** Hvide kort på kølig grå baggrund i Light Mode + færre rammer på kort/steppere; behold diskret kant på mørke skeletons (`#74` står).
2. **Snackbar, FAB & komponenter (`UX-10`, `UX-13a`, `UX-16`):** Mørk snackbar i dark mode, flyt `+` op i TopBar (fjern overlappende FAB), samlet Segmented Control & ens knaphøjder; behold nuværende primærfarver og `IronLogCellValue`-vægt.
3. **Aktivt sæt & sæt-sletning (`UX-02`, `UX-12`):** Cirkel m. svagt flueben på aktivt sæt (behold grøn bølgebadge på færdige sæt) + hurtig slet ved tap på sætnummeret m. Fortryd (ingen swipe-to-delete).
4. **Numpad (`UX-03`):** Telefon-orden (`1-2-3` øverst), `+2.5` over `−2.5`, adskilte tal-/aktionsfliser (behold 56dp `#55` og `Next` logger sættet `#2a`).
5. **Hviletimer (`UX-04`):** Grønt "klar til løft"-skift ved overtid (`+0:12`), nedtonet `Skip`, tilføj `2:30` + `Custom` i hurtiglisten (ingen `−15`).
6. **Datostribe & MuscleBar (`UX-15`):** Behold enkelt gråt flueben i DateStrip (`#135` står); scrollende 1-linjes MuscleBar (ingen klipning af `Quads 1...`) med grøn markering ved opfyldt mål.
7. **Progress Sparklines (`UX-05`):** Procentbaseret min y-spænd + neutral grå streg ved flad trend + eksakt taldelta (`+4 kg` / `0 kg`); behold neutral grå ved tilbagegang (`#108` står).
8. **Volume Cockpit (`UX-06`, `UX-19`):** Overvolumen-del af bjælken i varm amber/orange + farvet `Above band` + roligt Deload-restitutionsbanner (behold `sets under RPE 7`-reglen & `Actual —` fra `#76`).
9. **Program Builder & Program List (`UX-11`, `UX-13b`):** Behold `FlowRow` ved normal skrift (`#111`), skift til 1-linjes horisontal scroll ved `≥1.3×`, adskil dags- og program-`⋮`, flyt `⋮` til øverste højre hjørne på programkort.
10. **Post-Session (`UX-17`, `UX-18`):** Flyt **Records øverst**, vis rekordsættet + varm guld/amber på All-time PR (grøn på Block PR), fjern `−7.9 kg`-støj, omdøb `6` → `≤6` på Effort; hold *Next time* read-only.
11. **Øvelses-editor & Pickers (`UX-20`, `UX-21`):** Drop `✓` på single-select chips i editoren (smalle chips `#131` + nul linje-hop), neutral AI `Clear all`, fyldte blå cirkler i Batch Selection.
12. **Sprog, Copy History & Backup (`UX-08`, `UX-14`, `UX-22`, `UX-24`, `UX-26`):** Skånsom oprydning — behold `Block sync` (`#36`), ren Copy History (`#132`), grå `Add exercise` (`#138`), intet råt tokental (`#62`), men ret danglish, vis antal pas i Restore-dialogen, grøn/amber Backup-status og statusprik på Builder-volumenkortet.
