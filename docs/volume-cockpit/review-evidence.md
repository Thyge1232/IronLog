# review-evidence — volume-cockpit

Evidensen bag `handoffs/volume-cockpit-handoff.md` (version 1), og listen over hvad en senere
REVIEW eller QA skal hente for at kunne lukke hvert ID.

## Runde 1 — hvad denne runde faktisk så på

### Kilde

**Roborazzi, ikke ADB.** Kørt `./gradlew recordRoborazziDebug --tests
"com.example.mymenuapp.screenshots.VolumeCockpitScreenshotTest" --tests
"com.example.mymenuapp.screenshots.VolumeCockpitStatesScreenshotTest" --tests
"com.example.mymenuapp.screenshots.VolumeCockpitFitScreenshotTest"` — BUILD SUCCESSFUL.
`git status --porcelain` / `git diff --stat` på `app/src/test/screenshots/` viser **ingen
ændring** efter kørslen: de ni goldens er byte-identiske med dem der allerede lå committed i
`e0c7060`. Fundene i handoffen er derfor mod den faktisk shippede skærm, ikke mod noget denne
runde ændrede.

De tre `cockpit-*-21-11.png`-filer der allerede lå i `screenshots/` (fra den eksterne
omskrivnings egen live-verifikation) er **ikke brugt som evidens** — de er korrupte
(UTF-16-kodede bytes, ikke en gyldig PNG-header; `file` melder "data"). Ingen påstand i handoffen
hviler på dem.

### Filer

Alle ni kopieret fra `app/src/test/screenshots/` til `docs/volume-cockpit/screenshots/` med
suffikset `-runde-ny`, uændrede pixels (samme fil, nyt navn):

| Fil | Test / tilstand | Bredde | Tema | fontScale |
| --- | --- | --- | --- | --- |
| `volume-cockpit-light-runde-ny.png` | `VolumeCockpitScreenshotTest.volume cockpit light` | 393dp | Lys | 1,0 |
| `volume-cockpit-dark-runde-ny.png` | samme test, `volume cockpit dark` | 393dp | Mørk | 1,0 |
| `volume-cockpit-light-large-font-runde-ny.png` | samme test, `volume cockpit light large font` | 393dp | Lys | 1,3 |
| `volume-cockpit-empty-light-runde-ny.png` | `VolumeCockpitStatesScreenshotTest.empty state light` | 393dp | Lys | 1,0 |
| `volume-cockpit-loading-light-runde-ny.png` | samme test, `loading light` | 393dp | Lys | 1,0 |
| `volume-cockpit-fit-light-runde-ny.png` | `VolumeCockpitFitScreenshotTest.fit light` | 360dp | Lys | 1,0 |
| `volume-cockpit-fit-dark-runde-ny.png` | samme test, `fit dark` | 360dp | Mørk | 1,0 |
| `volume-cockpit-fit-light-large-font-runde-ny.png` | samme test, `fit light large font` | 360dp | Lys | 1,3 |
| `volume-cockpit-fit-dark-large-font-runde-ny.png` | samme test, `fit dark large font` | 360dp | Mørk | 1,3 |

Plus to beskårne/forstørrede udsnit til dokumentation af #VC-11:
`_crop-peak-deload-overlap.png` (3× forstørret udsnit af label-kollisionen, fra
`fit-light-large-font`) og `_crop-quads-bar.png` (4× forstørret udsnit af `VolumeBar`s
zoneskygge, fra `light`).

**Ingen golden dækker mørkt tema for empty/loading**, og **ingen golden viser en udfoldet
ledger-række visuelt** (kun en programmatisk bounds-assertion findes for den, se
`VolumeCockpitFitScreenshotTest.kt:121-135`) — se handoffens §4.

### Tokens/kontraster målt (ikke antaget)

Ti prober/beregninger, alle med `.claude/skills/ui-measure/uimeasure.py` (fuld sti til
`/c/Users/thyge/AppData/Local/Programs/Python/Python314/python.exe`, jf. opgavens rettelse af den
tidligere PATH-antagelse):

| Måling | Resultat | Bruges i |
| --- | --- | --- |
| TAPER/DELOAD-chip på faktisk `surfaceVariant`-baggrund | 7,93:1 lys / 10,65:1 mørk | §6 (PASS, ikke et fund) |
| "0 SETS"-pillen | 9,37:1 lys / 5,96:1 mørk | §6 (PASS) |
| `CycleStrip` inaktive søjler (`#V-08`s egen påstand) | 4,99:1 lys / 4,45:1 mørk | §6 (PASS, efterprøvet) |
| `VolumeBar`s tolerancezone (`alpha=0,40`) | 2,07:1 lys / 2,12:1 mørk | `#VC-15` (FAIL mod 3:1) |

Geometriske mål er citeret direkte fra `.dp`-literaler i koden (`VolumeCockpitScreen.kt:248`,
`LedgerRowView.kt:222`, `BaselinesFold.kt:140,167`, `Theme.kt:382`) — ikke pixel-målt, fordi
kilden allerede er eksplicit og entydig.

---

## Hvad en REVIEW/QA skal hente for at lukke runde 1

**Navnene er bindende.** Mangler en golden eller en test, kan det ID ikke lukkes med PASS.

### Goldens der skal findes bagefter

Stien Roborazzi skriver til er `app/src/test/screenshots/<navn>.png`.

| Navn | Fixtur / tilstand | Lukker |
| --- | --- | --- |
| `volume-cockpit-fit-light-large-font` og `-fit-dark-large-font` | **eksisterende, skal ændre sig** — "PEAK"/"DELOAD" må ikke længere overlappe | `#VC-11` |
| `volume-cockpit-light-large-font` | **eksisterende, skal ændre sig** — samme kontrol ved 393dp | `#VC-11` (regression ved anden bredde) |
| Ny golden: `RotationChips` med "Auto" valgt, 360dp, `fontScale=1,3`, begge temaer | Findes ikke i dag — ingen eksisterende test sætter `restDaysPerRotation=-1` OG kører ved `fontScale=1,3`. Skal enten tilføjes til `VolumeCockpitStatesScreenshotTest` eller en ny fixtur | `#VC-10` |
| `volume-cockpit-empty-light` | **eksisterende, skal ændre sig** — "Auto" på én linje | `#VC-10` |
| Ny golden: `RotationChips` med "Auto" valgt, mørkt tema | Findes ikke i dag — `empty state`-testen er kun lys | `#VC-10` (temadækning, §4-hul) |
| `volume-cockpit-fit-light-large-font` og `-fit-dark-large-font` | **eksisterende, skal ændre sig** — delta-pillen skal beholde en identificerbar ugereference | `#VC-12` |
| Ny golden ELLER eksisterende test udvidet: `RotationChips`/leverandør-række med markeret bounds ≥48dp | Layout-inspektion kan erstatte en ny golden her — se testtabellen | `#VC-14` |
| `volume-cockpit-light`, `-dark`, `-fit-light`, `-fit-dark` | **eksisterende, ændres let** — `vsLabel` bør ikke længere indeholde "u." eller en tal-klemt streng | `#VC-13` (regression, forklares hvis andre pixels også flytter sig) |
| Ny golden: mørkt tema for loading og empty state | Findes ikke i dag | §4-hul, ikke et krav for at lukke `#VC-10`…`#VC-15`, men navngivet så det ikke glemmes |

**Kravet er ét billede pr. anker.** "Auto valgt" og "3 valgt" er to tilstande — genbrug ikke
`volume-cockpit-light`s golden (som har "3" valgt) som bevis for `#VC-10`.

### Tests der skal findes bagefter

| Testnavn (klasse, metode — forslag) | Beviser | Lukker |
| --- | --- | --- |
| `CycleStripLabelMappingTest`, ny metode ved `fontScale=1,3` | To nabo-segmentlabels' `getUnclippedBoundsInRoot()` overlapper ikke på x-aksen | `#VC-11` |
| `VolumeCockpitFitScreenshotTest` eller ny fil, `"Auto" chip renders on one line` | `onNodeWithText("Auto")`s bounds-højde matcher søskende-chippenes (ingen ekstra linje) | `#VC-10` |
| Layout-assertion (kan ligge i `VolumeCockpitScreenshotTest` eller en ny fil) | `onNodeWithText`/`onNodeWithContentDescription` for Zero Volume-toggle og leverandør-rækken har `getUnclippedBoundsInRoot()`-højde ≥48dp | `#VC-14` |
| Enhedstest af `vsLabel` (ViewModel eller en ren funktion hvis udtrukket) | Strengen matcher IKKE regex `u\.` og matcher IKKE et bogstav-klemt-mod-tal-mønster (`\wW\d`) | `#VC-13` |
| Fit-test-udvidelse for delta-pillen ved 360dp+1,3x | Den synlige tekst indeholder stadig et ugetal, ikke kun "…" | `#VC-12` |

### Målinger der skal gentages i QA

| Måling | Kommando | Krav |
| --- | --- | --- |
| `VolumeBar`s tolerancezone, begge temaer | `uimeasure.py contrast "<tick-hex>" "<track-hex>" --alpha 0.40` (eller ny alpha efter fix) | ≥3:1 |
| `RotationChips` "Auto"-label, chip-højde vs. søskende | `uimeasure.py rhythm` eller manuel bounding-box på den nye golden | Samme højde ± 1dp |

---

## Hvad der IKKE kan lukkes i denne runde

Skrives som `[UMÅLT]` og må ikke markeres PASS uden ny evidens:

- **`[UMÅLT]` — den udfoldede ledger-rækkes visuelle fremtoning** (linjeombrydning,
  radbrækning, balance). Kun en programmatisk overflow-bounds-test findes
  (`VolumeCockpitFitScreenshotTest.kt:121-135`, PASSERER), ingen `captureRoboImage`. De tre
  device-screenshots der skulle dække dette er korrupte (se ovenfor).
- **`[UMÅLT]` — "Auto" valgt i mørkt tema, og "Auto" valgt ved `fontScale=1,3`.** Kun lyst tema
  ved standard skalering er fotograferet. Forventning (ikke bevis): begge er mindst lige så
  slemme som den bekræftede lys/1,0x-tilstand.
- **`[UMÅLT]` — TalkBack/skærmlæser-oplæsning af nogen af skærmens elementer.** Ikke undersøgt
  denne runde, og skal ikke undersøges ved at tænde TalkBack på ejerens telefon (CLAUDE.md
  regel 30).

---

## Runde 1 — efter-tilstand (implementeret 2026-08-24)

De ni `-efter-runde1.png` i `screenshots/` er kopier af de NUVÆRENDE goldens
(`app/src/test/screenshots/volume-cockpit-*.png`, md5-identiske) — den shipping-tilstand efter
VC-10…VC-15. `-runde-ny.png` ovenfor er før-tilstanden (review-evidence). `verifyRoborazziDebug`
er grøn mod efter-tilstanden (1022 tests, `results just now`); `volume-cockpit-loading-light` er
byte-identisk før/efter, som den skal være.