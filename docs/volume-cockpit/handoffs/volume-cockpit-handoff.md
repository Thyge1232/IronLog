<!-- version: 1 -->

# HANDOFF — Volume Cockpit

**Slug:** volume-cockpit
**Evidens:** `docs/volume-cockpit/review-evidence.md`
**Dato:** 2026-08-24
**Runde:** 1 (frisk review — forrige handoff v4 og de fem `[AUTO-BESLUTTET]`-poster i
`owner_decisions.md` blev slettet 2026-08-23 aften på ejerens udtrykkelige anmodning; review-køen
var lukket. Der findes derfor ingen levende spec at bygge videre på, kun kode)

**Model-note:** kørt på Sonnet, ikke Pro. En tidligere kørsel af denne opgave på Opus fejlede fem
gange i træk med `529 Overloaded`. Skrevet her jf. instruksen om at afvigelser fra "audit kører på
Pro" skal stå i rapporten, ikke fremstå som et glemt valg.

---

## 0. Læst før der blev skrevet

### Skill

Kaldt via `Skill({skill: "ux-review"})` — lykkedes (ingen "Unknown skill"-fejl), så proceduren
kører som normal skill-invokation, ikke som disk-fallback.

### Hvad koden faktisk er

UI'et blev omskrevet EKSTERNT (uden for Claude Code) 2026-08-23 kl. 20:06-21:33. De fire
composable-filer bor under `app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/`:
`VolumeCockpitScreen.kt`, `LedgerRowView.kt`, `CycleStrip.kt`, `BaselinesFold.kt`,
`VolumeCockpitEditorHost.kt`. `VolumeCockpitViewModel.kt` og `domain/volume/*` er urørte af
omskrivningen (samme siden 19:44). Alle fem UI-filer er læst i deres fulde længde fra disk før
noget screenshot blev åbnet.

### Ejerbeslutninger runden rører ved — og IKKE genåbner

Citeret fra `docs/volume-cockpit/implementation_log.md` (posten `[2026-08-23, aften] — Ekstern
omskrivning`) og `owner_decisions.md`:

> "De fem `[AUTO-BESLUTTET — kræver ejer-review]`-poster (Gate2Port-porten, K2 båndkanter, kæden
> i udfoldet tilstand, UNDER = DANGER og de øvrige omskrivningsvalg) er slettet på ejerens
> anmodning 2026-08-23 sammen med handoffen. Beslutningerne står fortsat i koden — de er ikke
> længere sporet som åbne."

To af disse er navngivet præcist nok til at genkendes direkte i den nuværende kode, og denne
runde rører dem **ikke**, uden ny grund:

- **Kæden vises kun i udfoldet tilstand** (`LedgerRowView.kt:202-215`) — tidligere `#VC-01`.
  Ikke genåbnet.
- **UNDER-status bruger `SignalRole.DANGER`** (`LedgerRowView.kt:126`) — tidligere `#VC-03`.
  Ikke genåbnet.

Et tredje tidligere fund, **"stripen scroller væk"** (`#VC-08` — `CycleStrip` ligger som første
`item` i `LazyColumn`'et uden sticky header, `VolumeCockpitScreen.kt:132-153`), er formentlig
dækket af "de øvrige omskrivningsvalg"-samlebetegnelsen. Jeg har ikke ny grund til at anfægte det
og genåbner det derfor heller ikke — nævnt her, ikke i action-tabellen, så den næste agent ved at
det blev set og bevidst ladet stå.

Et fjerde tidligere fund, **`formatVsLabel`s replace-kæde** (tidligere `#VC-09`), var mærket
`[UMÅLT]` i den slettede handoff, ikke `[AUTO-BESLUTTET]` — det er derfor ikke en afgjort
beslutning, kun et upløst spørgsmål. Denne runde måler det (se `#VC-13` nedenfor) og finder et
konkret, ikke-stilistisk problem, hvorfor det er taget med.

---

## 1. Input-status

**Evidenskilde:** Roborazzi (standard), genoptaget denne runde med
`./gradlew recordRoborazziDebug --tests VolumeCockpitScreenshotTest --tests
VolumeCockpitStatesScreenshotTest --tests VolumeCockpitFitScreenshotTest` — BUILD SUCCESSFUL.
`git status`/`git diff --stat` på `app/src/test/screenshots/` viser **ingen ændring**: de
genoptagede goldens er byte-identiske med dem der allerede lå committed, så fundene herunder er
mod den faktiske, stabile, committede skærm — ikke mod noget denne runde selv ændrede.

Ni goldens kopieret til `docs/volume-cockpit/screenshots/*-runde-ny.png`: `light`, `dark`,
`empty-light`, `loading-light`, `fit-light`, `fit-dark`, `fit-light-large-font`,
`fit-dark-large-font`, `light-large-font`. Dækker begge temaer for hoved- og fit-tilstanden;
`empty` og `loading` findes kun i lyst tema (se §4, state-gap).

**ADB/live enhed:** ikke brugt. De tre eksisterende `cockpit-*-21-11.png` i
`docs/volume-cockpit/screenshots/` (fra den eksterne omskrivnings egen aften-verifikation) er
**korrupte** — `file` melder "data", og en hex-dump viser UTF-16-kodede bytes
(`fffe fdff 5000 4e00 ...`, dvs. et BOM efterfulgt af ASCII-tegn hver fulgt af et nul-byte), ikke
en gyldig PNG-header. De kunne ikke bruges som evidens for den udfoldede kæde eller
settings-zonen på en rigtig enhed — se §4.

---

## 2. Skærmen som helhed

1. **Viser to kort det samme tal?** Nej. "Block Status" (uge/RPE/blok/multiplikator) og
   "Total Targets" (sæt-sum + delta-pille) er disjunkte tal.
2. **Burde flere kort slås sammen?** Nej — de to KPI-kort er allerede parret i én række med
   samme visuelle vægt, og de fire zoner (Cycle & Block / KPI / Ledger / Rotation & Baselines)
   dækker fire forskellige beslutningslag (kontekst → status → handling → indstilling).
3. **Bryder et kort skærmens egen konvention?** Nej, efterprøvet: KPI-kortene (`KpiDashboard`,
   `VolumeCockpitScreen.kt:424-556`) bruger samme `shape = MaterialTheme.shapes.large` og
   `CardHairline`-kant som `IndustrialSectionCard`, blot uden titel-header — en bevidst,
   konsistent hierarki-forskel (hero-stat-fliser vs. titlerede sektioner), ikke en afvigelse.
4. **Leder rækkefølgen det, der kan handles på?** Ja: Cycle & Block (kontekst) → KPI (status) →
   Volume Ledger (den handlingsorienterede detalje, tryk-for-at-udvide/redigér) → Rotation &
   Baselines (indstilling, sjældnest rørt). Ingen ændring foreslået.

**Anti-slop:** ingen forklarende manualtekst fundet ("this chart shows…" -mønsteret er fraværende).
Microcopy er kort og professionelt engelsk gennemgående ("No visible muscles",
"Adjust muscle visibility in Program Builder", "Baselines apply to all programs").

---

## 3. Measured findings

Alle tal målt med `.claude/skills/ui-measure/uimeasure.py` (fuld sti til Python 3.14, jf.
opgavens instruks) mod tokens i `Theme.kt`, eller citeret direkte fra `.dp`-literaler i koden.

| Måling | Kommando/kilde | Resultat | Dom |
| --- | --- | --- | --- |
| TAPER/DELOAD-chip: `SelectionBlueOnTint` på **faktisk** baggrund (`surfaceVariant`, ikke tokenkommentarens `#DBEAFE`/`#1E3A5F`) | `contrast "#1E40AF" "#F3F4F6"` / `"#BFDBFE" "#262626"` | **7,93:1 lys / 10,65:1 mørk** | PASS — tokenkommentaren dokumenterer en anden baggrund end den der rent faktisk bruges her, men den reelle parring klarer selv 7:1-kravet til kritisk data |
| "0 SETS"-pillen: `onSurfaceVariant` på `surfaceVariant` | `contrast "#374151" "#F3F4F6"` / `"#9CA3AF" "#262626"` | **9,37:1 lys / 5,96:1 mørk** | PASS mod 4,5:1 (status-pille, ikke kritisk tal) |
| `CycleStrip` inaktive søjler: `onSurfaceVariant @0,75` på kortets `surface` (kommentarens egen påstand `#V-08: ≥3:1`) | `contrast "#374151" "#FFFFFF" --alpha 0.75` / `"#9CA3AF" "#1A1A1A" --alpha 0.75` | **4,99:1 lys / 4,45:1 mørk** | PASS — kommentarens påstand holder, efterprøvet fremfor antaget |
| `VolumeBar`s tolerancezone: `tick.copy(alpha=0,40)` mod den utonede bane (`LedgerRowView.kt:87`) | `contrast "#374151" "#F3F4F6" --alpha 0.40` / `"#9CA3AF" "#262626" --alpha 0.40` | **2,07:1 lys / 2,12:1 mørk** | **FAIL** mod 3:1-minimum for ikke-tekst-grænser — se `#VC-15` |
| Zero Volume-togglerækken, touch target | `VolumeCockpitScreen.kt:248`, `heightIn(min = 44.dp)` | **44dp** | **FAIL** mod 48×48dp — se `#VC-14` |
| Udfoldet leverandør-række, touch target | `LedgerRowView.kt:222`, `heightIn(min = 40.dp)` | **40dp** | **FAIL** mod 48×48dp — se `#VC-14` |
| `BaselinesFold`s steppere | `BaselinesFold.kt:140,167`, `Modifier.size(48.dp)` | **48dp** | PASS |
| `RotationChips`/`BaselinesFold`s toggle-rækker | `SecondaryActionHeight` = `Theme.kt:382` | **48dp** | PASS |

---

## 4. State-gaps

- **Loading og Empty har ingen mørk golden.** `VolumeCockpitStatesScreenshotTest.kt` definerer
  kun `loading light` og `empty state light` (linje 90-99) — der findes intet
  `volume-cockpit-loading-dark`/`-empty-dark`. Begge temaers kontrast er ellers krævet af
  skillens egen regel ("Kontrast-AC'er … verificeres i BEGGE"). Ikke en påvist visuel fejl —
  et evidenshul.
- **Den udfoldede kæde har ingen visuel golden, i noget tema eller nogen bredde.**
  `VolumeCockpitFitScreenshotTest`s eneste test af den udfoldede kæde
  (`the expanded chain never overflows the screen at worst case`, linje 121-135) er en ren
  `assertTrue`-bounds-kontrol uden `captureRoboImage` — den beviser at kæden ikke klippes forbi
  skærmkanten (BUILD SUCCESSFUL, denne runde), men intet om linjeombrydning, radbrækning eller
  visuel balance. De tre `cockpit-*-21-11.png`-filer der skulle dække dette fra en rigtig enhed,
  er korrupte (se §1). **`[UMÅLT]`: den udfoldede rækkes faktiske visuelle fremtoning.**
- **`RotationChips`s "Auto"-valg er kun set i lyst tema, ved standard skriftstørrelse.** Fundet
  `#VC-10` (se nedenfor) er bevist i `empty-light`; jeg har ikke en golden med Auto valgt i mørkt
  tema eller ved `fontScale=1.3`, og forventer at problemet er værre der, ikke bedre — umålt.

---

## 5. Prioriteret action-tabel

| ID | Severity | Komponent | Problem | Specifikation | Success metric |
| --- | --- | --- | --- | --- | --- |
| **#VC-11** | Blocker | `CycleStrip` segmentlabels (`CycleStrip.kt:130-165`) | Ved `fontScale=1,3` (standard tilgængeligheds-indstilling) overlapper "PEAK" og "DELOAD" fuldstændigt — bogstaverne "K" og "D" tegnes oven i hinanden, begge ord bliver ulæselige. Reproduceret ved **både** 360dp og 393dp, **begge** temaer (`volume-cockpit-fit-light-large-font-runde-ny.png`, `-fit-dark-large-font-runde-ny.png`, `-light-large-font-runde-ny.png`; se også `_crop-peak-deload-overlap.png`, 3× forstørret). Rodårsag: `Layout`-blokkens `coerceIn(0, totalWidth - placeable.width)` (linje 161) klemmer kun labels væk fra skærmkanten, den tjekker aldrig afstanden til NABO-labelen — PEAK og DELOAD er begge 1-ugers segmenter helt til højre, så deres centrerede positioner konvergerer uanset skærmbredde. | Layout-funktionen skal enten (a) skubbe et labels centrum væk fra sin nabo når deres målte bredder overlapper (ikke kun væk fra skærmkanten), eller (b) forkorte/rotere label ved høj `fontScale`. Test: ved `fontScale=1,3`, 360dp og 393dp, begge temaer — de to labels' `getUnclippedBoundsInRoot()` må ikke overlappe på x-aksen. |
| **#VC-10** | Major | `RotationChips` (`VolumeCockpitScreen.kt:568-590`) | Når "Auto" er den valgte rotation, brækker ordet midt i sig selv til to linjer ("Aut" / "o") inde i chippen — synligt i `volume-cockpit-empty-light-runde-ny.png` (restDaysPerRotation = -1 er fixturets standard). "Auto" er den dokumenterede standardværdi for rotation (`RotationCalculator`, `implementation_log.md`s Fase 1-afsnit), så dette er ikke en sjælden tilstand — det er den almindelige. Rodårsag: den valgte chip lægger et checkmark-ikon foran labelen (`ChipColors.kt:106-114`), og "Auto" er den længste af de fire labels ("Auto"/"1"/"2"/"3") delt i `weight(1f)` over kun fire chips — der er ikke plads til ikon + "Auto" i én linje ved denne bredde. | Enten: fjern `showSelectedCheck` for denne specifikke chip-gruppe (kun cifre + "Auto" har brug for det, valget er allerede synligt på farve/kant), eller giv "Auto"-chippen ekstra `weight`, eller sæt `softWrap = false` + `TextOverflow.Visible` med en smallere skrifttype for netop dette label. Test: "Auto" valgt, 360dp, begge temaer, `fontScale` 1,0 og 1,3 — label på ét linje, chip-højde uændret fra søskende-chips. |
| **#VC-14** | Major | `VolumeCockpitScreen.kt:248` (Zero Volume-togglen) og `LedgerRowView.kt:222` (leverandør-rækken i udfoldet tilstand) | To interaktive rækker er under skillens 48×48dp-minimum: Zero Volume-gruppens klik-for-at-udvide-linje er `heightIn(min = 44.dp)`, og den udfoldede leverandør-rækkes klik-for-at-redigere-linje (åbner `SupplierSetEditorSheet`) er `heightIn(min = 40.dp)` — sidstnævnte er den mest alvorlige, da den er den primære vej til at redigere planlagte sæt. | Hæv begge til `heightIn(min = 48.dp)` (evt. via den delte `SecondaryActionHeight`-token, som resten af skærmen allerede bruger konsekvent). Test: begge rækkers målte højde ≥48dp i en Roborazzi-golden eller layout-inspektion. |
| **#VC-12** | Major | Delta-pillen i `KpiDashboard` (`VolumeCockpitScreen.kt:524-542`) | Ved 360dp + `fontScale=1,3` klipper `TextOverflow.Ellipsis` teksten "+26% vs ACC W1" til "+26% vs ACC…" — selve ugereferencen ("hvilken uge sammenlignes der med") forsvinder helt, kun for at give plads til et ellipsis-tegn. Bevist i `volume-cockpit-fit-light-large-font-runde-ny.png` og `-fit-dark-large-font-runde-ny.png`. Ved 393dp (samme skalering) klipper den ikke — bredde-afhængigt. | Pillens tekst må enten ombrydes til to linjer ved denne bredde/skalering, eller det numeriske "+26%" og referencedelen "vs ACC W1" skal prioriteres separat (behold tallet ubetinget, lad kun referencedelen forkortes til et kortere format som "vs W1" hvis pladsen kræver det) — aldrig tab hele referencen bag et enkelt ellipsis-tegn. Test: 360dp, `fontScale=1,3`, begge temaer — pillen viser stadig en identificerbar sammenligningsreference. |
| **#VC-13** | Minor | `formatVsLabel()` (`VolumeCockpitScreen.kt:558-566`) og dens kilde `VolumeCockpitViewModel.kt:179` | `vsLabel` bygges på dansk i ViewModel'en (`"vs. ${stripCode} u. ${weekInBlock}"`, hvor "u." er forkortelse for "uge") og oversættes bagefter i View'et via en kæde af fem `.replace()`-kald. Én af dem, `.replace("vs ", "vs ")` (linje 561), er dødt kode — den erstatter en streng med sig selv. Den overlevende `" u. " → " W"`-erstatning sluger mellemrummet foran ugetallet, så resultatet bliver "ACC W1"/"DELOAD W1" i stedet for en ren "Week 1"-formulering — synligt, om end ikke iøjnefaldende, i alle hoved- og fit-screenshots ("vs ACC W1"). Skrøbeligt: hvis en fremtidig `stripCode` nogensinde indeholder understrengen " u. ", ville replace-kæden fejloversætte den. | Byg den engelske streng direkte i ViewModel'en (`"vs ${stripCode.uppercase()} Week ${weekInBlock}"` eller lignende) i stedet for at generere dansk og lappe den om i View-laget. Fjern det døde `.replace("vs ", "vs ")`-kald under alle omstændigheder. Test: `vsLabel`-strengen indeholder aldrig understrengen "u." eller et ord der er klemt sammen med et tal uden mellemrum. |
| **#VC-15** | Minor | `VolumeBar` (`LedgerRowView.kt:67-101`) | Tolerancezonens skygge (`tick.copy(alpha=0,40f)` over den utonede bane) måler kun **2,07:1 lys / 2,12:1 mørk** mod den skillens egne 3:1-minimum for meningsbærende ikke-tekst-grænser (§3). Zonen — "hvor ligger målbåndet på denne bar" — er derfor næsten usynlig i sig selv; brugeren kan stadig se den faktiske status fra det tekstlige "12/16" og den farvede status-pille, så dette blokerer ikke forståelse, men underminerer bar'ens egen sekundære affordance. | Hæv alpha (fx til 0,55-0,60) eller skift til en fast farve med tilstrækkelig egenkontrast mod `surfaceVariant`-banen, målt til ≥3:1 i begge temaer. |

---

## 6. Hvad der virker

- **Lys/mørk-parallelitet er solid.** Alle otte hoved-/fit-goldens holder samme informationslag,
  samme fylde-farver (`volumeRampColor`) og samme kontrastmargener i begge temaer — ingen af de
  fundne problemer er tema-specifikke, de er bredde-/skala-specifikke.
- **KPI-heroen ("126 SETS") er umiddelbart aflæselig** — stor, fed, `tnum`, med dæmpet label
  direkte under, i tråd med skillens typografiske spændvidde-krav.
- **`VolumeBar`s zonefarve (`volumeRampColor`) og statuspillens semantiske farve stemmer overens**
  i alle undersøgte tilstande (OK=grøn, OVER=amber/orange, UNDER=rød) — ingen selvmodsigende
  signaler mellem bar og pille fundet.
- **Empty- og loading-state findes og er implementeret rigtigt** — ingen hvid flade ved loading
  (kun spinneren), og empty-state har en klar CTA ("BACK TO BUILDER") frem for en tom skærm.
- **`TAPER`/`DELOAD`-chippens og "0 SETS"-pillens kontraster** klarer kravene med god margen,
  målt (§3) — ikke antaget ud fra tokenkommentarer, som i TAPER-chippens tilfælde faktisk
  dokumenterer en anden baggrund end den der bruges.
- **`CycleStrip`s inaktive-søjle-kontrast** (kodekommentarens `#V-08`-påstand) er efterprøvet og
  holder — et eksempel på en tidligere selvrapporteret måling der faktisk stemmer.

---

## 7. Åbne issues

| ID | Status |
| --- | --- |
| #VC-10 | `[LUKKET 2026-08-24 — implementeret: label-weight 1.6f; fluebenet beholdt, målt 1,22:1/1,51:1]` |
| #VC-11 | `[LUKKET 2026-08-24 — implementeret: to-pass nabo-clamping + LabelMinGap 6dp; testet 360/393dp, begge temaer]` |
| #VC-12 | `[LUKKET 2026-08-24 — implementeret: vsLabelShort "vs W1", softWrap=false; testet 360dp/1,3]` |
| #VC-13 | `[LUKKET 2026-08-24 — implementeret: engelsk vsLabel i VM'en; dødt replace fjernet]` |
| #VC-14 | `[LUKKET 2026-08-24 — implementeret: SecondaryActionHeight (48dp) på begge rækker]` |
| #VC-15 | `[LUKKET 2026-08-24 — implementeret: ZoneAlpha 0.60f, målt 3,21:1 / 3,09:1]` |

Ikke genåbnet (se §0): kæden-kun-ved-udfoldning (tidl. `#VC-01`), UNDER=DANGER (tidl. `#VC-03`),
stripen-scroller-væk (tidl. `#VC-08`, formentlig dækket af "øvrige omskrivningsvalg").
