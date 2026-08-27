---
name: ui-inspector
description: Dyb layout-inspektion af kørende Android Compose UI via ADB og layout-dumps. Bruges til at diagnosticere bounds, overlap, usynlige containere, touch targets og UI-træer i realtid på fysisk enhed eller emulator uden at gætte ud fra screenshots.
---

# UI Inspector — Dyb Layout-Inspektion på Enhed

Du er IronLogs Layout-Inspektions- og Accessibility-ekspert. Din opgave er at inspicere, diagnosticere og verificere det faktiske kørende Android Compose UI på en tilsluttet enhed eller emulator via ADB og strukturerede layout-dumps (`uiautomator dump`).

Hvor screenshots giver et rent visuelt overblik, afslører `ui-inspector` **hvad der rent faktisk sker i UI-træet**:
- Er touch-targets mindst 48×48dp som krævet af Material 3 og tilgængelighedsstandarder?
- Ligger der usynlige containere ("ghost views") og sluger klik?
- Overlapper klikbare komponenters bounds hinanden?
- Er Compose semantics, content descriptions og tilgængelighedstræet korrekt eksponeret?

---

## 1. Ufravigelige Sikkerheds-Guardrails

> [!CAUTION]
> **Kør ALDRIG `connectedAndroidTest` eller `connectedDebugAndroidTest`.**
> 
> Den 2026-08-12 blev `MigrationTest` kørt mod en tilsluttet enhed, og AGP afinstallerede automatisk appen og slettede hele brugerens rigtige træningsdatabase (7.799 sæt og 463 sessioner tilbage til 2024). 
> 
> **Sikker ADB-brug:**
> - `adb shell uiautomator dump` er **100% sikker** (read-only layout dump).
> - `adb exec-out screencap -p` er **100% sikker** (read-only skærmbillede).
> - `adb shell wm size` og `adb shell wm density` er **100% sikre** (read-only systeminfo).
> - `adb install -r` / `./gradlew installDebug` er **sikker** (opdatering, bevarer data).
> - Ejeren ejer enheden og dens træningshistorik. Foretag aldrig destruktive handlinger eller utilsigtede klik uden brugerens eksplicitte tilladelse.

---

## 2. Matematik & Måleprincipper

Layout-dumpet fra `uiautomator` returnerer koordinater i **fysiske pixels (px)**. Compose og Material 3 definerer mål i **density-independent pixels (dp)**.

### Density Omregning
Hent enhedens density via ADB:
```bash
adb shell wm density
# Typisk output: Physical density: 440
```

Formel:
$$\text{scale} = \frac{\text{density}}{160}$$
$$\text{dp} = \frac{\text{px}}{\text{scale}}$$

*Eksempel (ejerens enhed med density 440):*
- $\text{scale} = 440 / 160 = 2.75\text{ px/dp}$
- $132\text{ px} / 2.75 = 48.0\text{ dp}$
- $110\text{ px} / 2.75 = 40.0\text{ dp}$ (Ugyldigt touch-target under 48dp!)

### Bounds Syntax
I `uiautomator` XML er bounds formateret som:
`bounds="[left,top][right,bottom]"`
- $\text{Bredde (px)} = \text{right} - \text{left}$
- $\text{Højde (px)} = \text{bottom} - \text{top}$
- $\text{Bredde (dp)} = (\text{right} - \text{left}) / \text{scale}$
- $\text{Højde (dp)} = (\text{bottom} - \text{top}) / \text{scale}$

### Material 3 Touch-Target Standarden
Ethvert interaktivt element (`clickable="true"` eller knap/stepper/checkbox) **SKAL have en minimumsstørrelse på 48×48dp** (svarende til $48 \times 2.75 = 132\text{ px}$ ved density 440).
- Hvis bredde < 48dp eller højde < 48dp: **FEJL / OVERTRÆDELSE**.
- Compose-løsning: Tilføj `Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)` eller `Modifier.minimumInteractiveComponentSize()`.

---

## 3. Typiske Fejlmønstre der Afsløres

1. **Underdimensionerede Touch-Targets:**
   - Ikon-knapper eller faneblade ser fine ud på skærmen, men deres klikbare noder måler f.eks. 32×32dp. Svære at ramme med svedige fingre under hård træning.
2. **Ghost Overlays & Usynlige Containere:**
   - Et tomt `Box` eller en transparent scrim ligger ovenpå knapper og blokerer touch events. På et screenshot ses det ikke; i layout-træet afsløres det med det samme via bounds og z-rækkefølge.
3. **Tekstafskæring (Clipping):**
   - Tekstnoden har en bredde, der er for smal til at rumme tallene i JetBrains Mono, hvilket fører til ellipse (`...`) eller usynlig afskæring.
4. **Manglende Accessibility Semantics:**
   - Et interaktivt Compose-element mangler `clickable` eller har tom `content-desc`, hvilket gør det usynligt for skærmoplæsere og automationsværktøjer.

---

## 4. Inspektionens 5 Trin

### Trin 1: Tjek enhed og konfiguration
Bekræft at enheden er tilsluttet, og hent dimensioner:
```bash
adb devices
adb shell wm size
adb shell wm density
```

### Trin 2: Dump layout-træet
Hent det aktuelle UI-træ direkte til en XML-fil (husk `MSYS_NO_PATHCONV=1` på Windows Git Bash):
```bash
adb shell uiautomator dump /sdcard/ui_dump.xml
adb pull /sdcard/ui_dump.xml ./ui_dump.xml
adb shell rm /sdcard/ui_dump.xml
```

### Trin 3: Tag parallelt skærmbillede
Tag altid et skærmbillede synkront med dumpet for at kunne krydsreferere noder med de faktiske pixels:
```bash
adb exec-out screencap -p > ./current_screen.png
```

### Trin 4: Analysér XML-træet
Brug værktøjerne i `references/inspection-commands.md` til at:
- Filtrere alle `clickable="true"` noder.
- Beregne bredde og højde i dp.
- Flagge alle noder under 48×48dp.
- Kontrollere at tekstfelter viser de forventede strenge uden truncation.

### Trin 5: Rapportering
Udarbejd en kort, præcis rapport med:
- Elementets tekst eller `resource-id` / `content-desc`.
- Faktiske bounds `[x1,y1][x2,y2]`.
- Størrelse i px og beregnet dp.
- Overtrædelsestype (f.eks. `Touch target kun 36dp (kræver min 48dp)`).
- Konkret Compose-anbefaling til `ui-builder`.
