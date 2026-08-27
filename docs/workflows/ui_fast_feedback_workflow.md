# UI Fast-Feedback & Layout Verification Workflow

Dette dokument definerer IronLogs officielle 4-trins workflow for design, hurtig prototyping, implementering og dyb layout-verifikation.

Workflowet eliminerer den historiske flaskehals, hvor enhver UI-idé eller layout-diskussion krævede direkte Kotlin/Compose-kodning og tunge Gradle-kompileringer (1–2 minutter pr. build). Samtidig sikrer det, at appens ergonomiske standarder (herunder 48×48dp touch-targets og nul layout-jank) verificeres direkte i enhedens UI-træ før udgivelse.

---

## 1. Flow Diagram (Mermaid)

```mermaid
flowchart TD
    subgraph S1 [Trin 1: Hurtig Visuel Prototyping]
        A[Idé / Brugerønske / Handoff] --> B[ui-prototyper]
        B --> C[Interaktiv HTML / Tailwind Widget]
        C --> D{Brugerfeedback i Chatten}
        D -- "Justeringer nødvendige" --> B
        D -- "Eksplicit 'Go'" --> E[Godkendt Visuel Specifikation]
    end

    subgraph S2 [Trin 2: Implementering]
        E --> F[ui-builder: Compose UI & M3]
        E --> G[domain-builder: Forretningslogik & Data]
    end

    subgraph S3 [Trin 3: Pixel- & Regressionskontrol]
        F & G --> H[testing / Roborazzi]
        H --> I[testDebugUnitTest & verifyDesign]
    end

    subgraph S4 [Trin 4: Enhedsinspektion & Runtime QA]
        I --> J[Installér på enhed via installDebug]
        J --> K[ui-inspector: adb uiautomator dump]
        K --> L{Bounds & Touch-Target Check}
        L -- "Under 48dp el. overlap" --> M[FIX via ui-builder]
        M --> F
        L -- "Bestået" --> N[ux-qa: Endelig Godkendelse]
        N --> O[Merge & Dokumentation]
    end

    style S1 fill:#1A2332,stroke:#4682B4,stroke-width:2px
    style S2 fill:#1F2937,stroke:#6B7280,stroke-width:1px
    style S3 fill:#1E2D24,stroke:#32CD32,stroke-width:1px
    style S4 fill:#2E1F27,stroke:#FFBF00,stroke-width:2px
```

---

## 2. De 4 Trin i Detaljer

### Trin 1: Koncept & Visuel Prototyping (`ui-prototyper`)
- **Formål:** Hurtig afklaring af informationshierarki, visuelle tokens, datapræsentation og interaktionsflow direkte i chatten på under 30 sekunder — **helt uden ventetid på Gradle-builds**.
- **Værktøj:** Skill `ui-prototyper`.
- **Artefakt:** En selvstændig, klikbar HTML-fil styret af Tailwind CSS og IronLogs design tokens fra `DESIGN.md` (Dark Background `#121212`, Surface `#1E1E1E`, Elevated `#2A2A2A`, SteelBlue `#4682B4`, PR Gold `#FFD700`, JetBrains Mono tabulære tal).
- **Præsentation:**
  - Kompakte widgets (< 500px højde) vises inline i samtalen med `<agent-embed>`.
  - Større dashboards eller hele skærme linkes som fulde artefakter.
- **Stopklods:** Ingen Compose-kode påbegyndes, før brugeren har afprøvet prototypen og givet sit eksplicitte **"Go"**.

---

### Trin 2: Robust Implementering (`ui-builder` / `domain-builder`)
- **Formål:** Omsætte den godkendte prototype til ren, type-sikker og testbar Kotlin-kode.
- **Værktøjer & Ansvarsfordeling:**
  - **`ui-builder` (Compose UI):**
    - Implementerer skærmens Composables, state-hoisting, temaer og M3-komponenter.
    - Genbruger eksisterende byggeklodser: `IndustrialSectionCard`, `KpiTile`, `UnifiedSetRow`, `MetaBadge`.
    - Sikrer at layouts ikke har unødig indlejring (Anti-Nesting: ingen Cards-inside-Cards) og overholder `16dp` skærmpadding.
  - **`domain-builder` (Backend & Forretningslogik):**
    - Implementerer beregninger (`ProgressionEngine`, `OneRMCalculator`, `VolumeCockpit`).
    - Håndterer Room repositories, DAO'er og transaktioner (`db.withTransaction`).
    - Sikrer deterministisk formatering (`Locale.US`) og coroutine-sikkerhed via Hilt dispatchers.

---

### Trin 3: Pixel- & Regressionskontrol (`testing` / Roborazzi)
- **Formål:** Verificere logisk korrekthed og beskytte mod utilsigtede visuelle regressioner via lokale tests.
- **Værktøjer:** Skill `testing` og Gradle tasks.
- **Verifikation:**
  1. `testDebugUnitTest`: Unit-tests for domænelogik, ViewModels og repository-adfærd.
  2. `assembleDebug`: Kompileringskontrol af fuld app-ressourcer og packaging.
  3. `verifyDesign`: Roborazzi screenshot-sammenligning mod etablerede goldens.
  4. `printTestCount`: Opdatering af det samlede testtal i `docs/baseline.md`.

---

### Trin 4: Enhedsinspektion & Runtime QA (`ui-inspector` + `ux-qa`)
- **Formål:** Dyb inspektion af det faktiske, kørende UI på en fysisk enhed eller emulator uden at gætte ud fra flade screenshots.
- **Værktøjer:** Skills `ui-inspector` og `ux-qa`.
- **Sikkerhedsregel:** **Kør ALDRIG `connectedAndroidTest`** (sletter brugerens database!). Brug udelukkende sikre ADB-kommandoer (`installDebug`, `uiautomator dump`, `screencap`).
- **Inspektionspunkter via `ui-inspector`:**
  - **Bounds & Touch Targets:** Udtrækker XML-træet via `adb shell uiautomator dump` og beregner fysiske mål til dp ($dp = px / (density / 160)$).
  - **M3 Ergonomi-tjek:** Verificerer at alle klikbare elementer har et minimum touch-target på **48×48dp**.
  - **Ghost Overlays & Overlap:** Tjekker for utilsigtede klikbare containere, usynlige bokse eller overlappende z-lag.
  - **Tekst-clipping:** Sikrer at tal og enheder i `JetBrains Mono` ikke afskæres i snævre kolonner.
- **Afslutning:** `ux-qa` verificerer samtlige acceptkriterier og godkender handoffen til endelig merge.

---

## 3. Fordele ved 4-Trins Modellen

| Parameter | Før (Direkte Compose) | Nu (4-Trins Feedback Workflow) |
|---|---|---|
| **Feedback-cyklus i idéfasen** | 2–5 minutter (Gradle-build + app start) | **< 30 sekunder** (Direkte interaktiv HTML) |
| **Brugerens indflydelse** | Vurderer først sent efter fuld kodning | **Godkender klikbar prototype før kodning** |
| **Touch-target kontrol** | Visuelt skøn ud fra screenshots | **Matematisk verificeret via XML dump (min 48dp)** |
| **Database- og regressionssikkerhed** | Risiko for utilsigtede test-sletninger | **Strikte guardrails mod `connectedAndroidTest`** |
| **Kodekvalitet & Ansvar** | Blandet UI/logik i store ViewModels | **Klar adskillelse mellem `ui-builder` og `domain-builder`** |
