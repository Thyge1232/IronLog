# Multi-Agent Workflow & Swarm Architecture for IronLog

Dette dokument definerer det faste samarbejds- og udviklingsflow for Antigravity, subagenter og udvikleren i IronLog-codebase.

> **Kerne-Dogme for Udvikling i IronLog:**
> 1. **Maksimal Subagent-Udnyttelse:** Hovedagenten koder aldrig tungt i hovedtråden. Alt arbejde delegeres 100 % til specialiserede subagenter.
> 2. **Parallel-Først Eksekvering:** Flere opgaver, skærme og moduler køres altid i parallelle, samtidige subagenter for maksimal hastighed og effektivitet.
> 3. **Autonome, Selv-Rettende Loops:** Når brugeren godkender en plan med "Go", flyder pipelinen uafbrudt igennem `coder` ➔ `ux-review` ➔ `ux-qa` ➔ `auto-fix` ➔ `roborazzi` ➔ `deploy`.

---

## 1. Rollefordeling

```
┌─────────────────────────────────────────────────────────────────┐
│                       BRUGER & LEAD                             │
│       Strategisk sparring, vision, scoping & godkendelse        │
└────────────────────────────────┬────────────────────────────────┘
                                 │
                                 ▼
┌─────────────────────────────────────────────────────────────────┐
│               HOVEDAGENT (Lead Architect & Dirigent)            │
│  - Sparrer med brugeren og udfordrer ideer                      │
│  - Skriver præcise planer, arkitektur og acceptkriterier        │
│  - Skriver IKKE tung kode direkte i hovedtråden                 │
│  - Delegerer 100 % af eksekveringen til specialiserede agenter  │
│  - Holder overblikket og rapporterer rent og roligt tilbage     │
└────────────────────────────────┬────────────────────────────────┘
                                 │
                                 ▼
┌─────────────────────────────────────────────────────────────────┐
│                    SUBAGENT SWARM (EKSEKVERING)                 │
├───────────────────┬─────────────────────────────────────────────┤
│ 🔍 research       │ Undersøger kodebase, domæne & dataflow      │
│ 🔨 ui-builder     │ Implementerer domæne, repositories & M3 UI  │
│ 🧐 ux-review      │ Auditerer UI, WCAG-kontrast & "træt hjerne" │
│ 🧪 ux-qa          │ Uafhængig verificering af acceptkriterier   │
│ 📸 roborazzi-doc  │ Kører screenshot-tests & gemmer billeder    │
│ 🚀 build-runner   │ Kører gradlew tests, assemble & ADB deploy  │
└───────────────────┴─────────────────────────────────────────────┘
```

---

## 2. Det Faste Udviklings- og Kvalitetsloop

Hver gang en ny funktion, forbedring eller refaktorering påbegyndes:

### Trin 1: Sparring & Planlægning (Hovedagent + Bruger)
* Brugeren og hovedagenten afklarer vision, scope og arkitektur.
* Hovedagenten udarbejder en `implementation_plan.md` med klare acceptkriterier.
* **Stopklods:** Hovedagenten afventer brugerens eksplicitte "Go" / "Proceed".

### Trin 2: Parallel Implementation (Subagent `ui-builder` / `coder`)
* Subagenter implementerer domænelogik, repositories, DAOs og UI i parallelle grene.
* **Ufravigelig regel:** Al UI-tekst, knapper, diff-beskrivelser og labels skal altid være **100 % engelsk**.
* Subagenten bruger udelukkende appens eksisterende komponenter (`IndustrialSectionCard`, `signalPalette`, `DataFontFamily`, `IronLogPrimaryButton`).

### Trin 3: UX Audit & Måling (Subagent `ux-review` + `ui-measure`)
* Subagenten auditerer den implementerede skærm mod "træt hjerne", touch-targets (min 48/56dp) og WCAG 2.1 AA kontrast.
* Udarbejder en HANDOFF / review-rapport i `docs/<feature>/handoffs/`.

### Trin 4: Uafhængig QA (Subagent `ux-qa`)
* QA-agenten læser diff og kode direkte fra disk, tjekker screenshots og kører reelle builds.
* Afgør pr. ID om kriteriet er `PASSED` eller `FAILED`. Skriver rapport i `docs/<feature>/qa-report.md`.

### Trin 5: Auto-Fix Loop (Hovedagent + `ui-builder` + `ux-qa`)
* Hvis QA finder fejl (`FAILED`), genstartes `ui-builder` automatisk med `FIX [id]` opgaver.
* QA kører igen efter fixet. Loopet gentages automatisk, indtil QA melder **100 % PASSED**.

### Trin 6: Roborazzi Dokumentation & Deploy (Subagenter `roborazzi-doc` + `build-runner`)
* **Roborazzi-tests:** Genererer pixel-perfekte goldens for alle skærmtilstande (dark/light, tom/data).
* **Billed-evidens:** Billeder kopieres til `docs/` og artifact-mappen, så brugeren direkte kan inspicere dem.
* **Deploy:** APK bygges og installeres fejlfrit på brugerens telefon (`mba6skkfrwgi4tqw`).

---

## 3. Ufravigelige Principper (Invarianter)

0. **EKSPLICIT BRUGERGODKENDELSE (UFRAVIGELIG):** Der må ALDRIG startes på en ny implementation, før brugeren udtrykkeligt har sagt "Go" / "Proceed".
1. **PARALLEL SUBAGENT EKSEKVERING (MAKSIMAL EFFEKTIVITET):** Arbejdet skal ALTID prioriteres til at køre parallelt. Når der er flere opgaver, skærme, domænemoduler eller QA-kontroller, skal de affyres samtidigt i parallelle subagenter via `invoke_subagent` for maksimal hastighed og effektivitet.
2. **AUTOMATISK PIPELINED KÆDNING & SELV-RETTENDE LOOP:** Når en opgave er godkendt af brugeren, flyder hele eksekverings-pipelinen (`coder` ➔ `ux-qa` ➔ `roborazzi-doc` ➔ `deploy`) automatisk og kontinuerligt. Så snart koderen er færdig med gren A, affyres QA-agenten øjeblikkeligt. Hvis QA finder fejl (`FAILED`), genstartes koder-agenten automatisk med `FIX [id]` instrukser for at udbedre fejlen med det samme, indtil QA er 100 % grøn.
3. **Ingen kode i hovedtråden:** Hovedagenten dirigerer, koordinerer og sparrer — subagenterne koder, tester og bygger.
4. **100 % Engelsk UI:** Appen er internationaliseret til engelsk. Ingen danske tekster i UI eller snackbars.
5. **Roborazzi er kilden til visuel sandhed:** Vi baserer ikke UI-godkendelse på tilfældige antagelser, men på Roborazzi screenshot-tests og målinger.
6. **ADB-sikkerhed (`CLAUDE.md` regel 3 & 3b):** Ingen destruktive kommandoer (`uninstall`, sletning af data) mod tilsluttede enheder.
