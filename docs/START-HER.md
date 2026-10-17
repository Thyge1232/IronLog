# Start her — læs før du rører noget

Statusfilen: **forgængelig med vilje** — grene, hvad der er åbent, hvad der kører. Regler
ejes af `AGENTS.md` (byte-identiske kopier: `CLAUDE.md`, `GEMINI.md`), opslag af
`docs/arkitektur/PROJEKTKORT.md`, hovedbøger af skærmenes egne mapper. Denne fil svarer
kun på: *hvor står vi nu?*

Læserækkefølge: `AGENTS.md` → denne fil → `PROJEKTKORT.md` → `DESIGN.md`/`PRODUCT.md` (ved
UI-/feature-arbejde) → din skill.

---

## 0. Status ved sessionsskifte, 2026-10-17

**Læs dette afsnit først. Det er hvor processen står, ikke hvad den handler om.**

- **`main` er på `78d3ce8` og synkroniseret med `origin/main`.** **`git worktree list` er facit:**
  i dag ét træ, `E:/Ironlog`, på `main` (`working tree clean`).
- **Testtal:** **1051 tests / 105 suites** (`./gradlew printTestCount`, `results just now`,
  `failures=0 errors=0 skipped=0` — tallet ejes af `docs/baseline.md`).
- **Portenes faktiske tilstand (målt 2026-10-17):**
  - `testDebugUnitTest`: **GRØN** (1051 tests / 105 suites, 0 fejl).
  - `assembleDebug`: **GRØN**.
  - `checkAgentRulesSync`, `checkDesignSync` og `designRules`: **GRØNNE** (3 regler, 0 brud).
  - `verifyRoborazziDebug` (del af `verifyDesign`): **RØD med 39 forældede goldens**
    (`[ÅBEN — afventer ejerens beslutning]`). UI-poleringsbølgerne (`5eaa1a3`..`1577d18`) ændrede
    spacing, 48dp touch targets, fade edges og uppercase dialogknapper uden at genoptage goldens.
    Jf. `AGENTS.md` genoptages goldens kun på ejerbeslutning.
- **Seneste runder, færdige og merget på `main`:**
  - *Harmonisering af effektive volumenmål & pensionering af `RotationCalculator.scaleWeeklyTarget`*
    (`6dc79a2`..`78d3ce8`) — Volume Cockpit, Analytics, WorkoutSession og `AiReportEngine` deler
    nu `computeEffectiveTarget`.
  - *5D Master-Audits & Impeccable-standardisering af alle 20 Modal Bottom Sheets (Wave 1–5) og
    21 Dialoger (Wave 1–3)* (`a2a4c3e`..`1577d18`) — hovedbøger i `docs/modalsheets/` og `docs/dialogs/`.
  - *Oprydning af død `BlockOutcome`-kæde* (`f8dfec5`) og *Log Bodyweight fra Relative Strength-kortet* (`ef1a39c`).
  - *Holistic System Review & Training Product Review* (`docs/system-review/2026-09-03-holistic-review.md`,
    `docs/product-review/2026-09-03-product-review.md`). *Pas på:* system-reviewet fra 2026-09-03 blev
    skrevet uden kørt build og påstod "1391 tests / 0 screenshot-afvigelser"; det målte facit er
    1051 tests og 39 udestående golden-diffs.
- **Åbent, dokumenteret:**
  - **39 forældede Roborazzi-goldens** i `verifyRoborazziDebug` efter UI-poleringsrunderne (`[ÅBEN — afventer ejerens beslutning]`).
  - **SYS-02** (`ProgramBuilderViewModel.kt`, `VolumeCockpitScreen.kt`): 1500ms coalescing på
    steppers mangler persistent `SavedStateHandle`-sikring ved uventet process death før autosave.
  - **SYS-01 / PR-17** (`WorkoutDataModels.kt`): Sanering af udgåede Room-kolonner afventer næste
    planlagte Room-skemaændring.
  - Supplier-arkets skrivevej (`updateSlotSets`) og mørkt tema på post-session-rapporten forbliver
    `[UMÅLT]` i JVM-tests.

## 1. Fælder der koster mest at genlære

Korte; hver har sin peger, hvis du skal i dybden.

- **`bash tools/open-items.sh` er et udgangspunkt, ikke et facit.** Et hit er en kandidat —
  statuslinjer forældes, og værktøjet kan ikke skelne. Åbn kildefilen før du citerer den.
  Lærebogseksemplet: `modelsheet-loggings/qa-report.md:312-319` flager historiske domme, som
  med rette står uændret (append-only hovedbog SKAL beholde sin gamle dom).
- **Efterprøv hvem der SÆTTER et flag, ikke kun hvem der læser det** (SWP-01/PR-12: en gate
  ingen skrev, seks grønne tests, merget). `reach_sweep.py` i repoets rod er samme slags
  kandidatliste, ikke evidens.
- **Rejs ikke `comparePeriods.stagnationLevel` som fund igen.** Ejerens valg 2026-08-19:
  feltet bliver, evidens og begrundelse i `docs/product-review/2026-08-14-product-review-delta.md`.
- **Captures konverteret fra JPG er ikke måle-evidence.** Skal du måle pixels: hent nye med
  `adb exec-out screencap -p` — og spørg ejeren først.
- **Produktreview-deltaet er en dagbog.** `docs/product-review/` er dateret og opdateres ikke
  bagud; dens statusfelter er overhalet af konstruktion. Læs den som historie, ikke som tilstand.

## 2. Skærme og mapper

- Alle skærmmapper hedder `docs/<skærmnavn>/` i lowercase kebab-case. `docs/screens/` findes
  ikke mere — peger noget på den, er det forældet.
- Én hovedbog pr. skærm: `owner_decisions.md`, `implementation_log.md`, `qa-report.md`,
  `review-evidence.md`, `handoffs/`. Append-only.
- Hvad der er åbent i en skærm, står i **dens** mapper — ikke her.
