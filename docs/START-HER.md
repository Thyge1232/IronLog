# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter. Alle faste regler og stier står i `AGENTS.md`.

## Aktuel tilstand (2026-10-17)

- **`main` er på `316ef72`** (`git worktree list`: kun hovedtræet `E:/Ironlog`, clean).
- **Testtal (`docs/baseline.md`):** **1051 tests / 105 suites** (`./gradlew printTestCount`, `failures=0 errors=0 skipped=0`).
- **Porte:** `testDebugUnitTest` **GRØN** · `assembleDebug` **GRØN** · `designRules`, `checkAgentRulesSync`, `checkDesignSync` **GRØNNE** · `verifyRoborazziDebug`: **39 forældede goldens** (`[ÅBEN — afventer ejerens beslutning]`).
- **Seneste landinger på `main`:**
  - **2026-10-17 (`934e283`..`316ef72`):** Oprydning af `AGENTS.md` (1.415 → 110 linjer), sletning af 5 ubrugte skills (-6,85 MB), tilpasning af proces-skills (`planlaegning`, `overlevering`, `levering-og-efterproevning`, `laeg-agentarbejde-ind`, `retro`), skift til **Argon/Flash**, stramning af `ux-review`/`ui-builder`/`ux-qa`, samt import af `Haze 1.5.4`, `graphics-shapes 1.0.1`, `icons-lucide 1.1.0` og `Turbine 1.2.1` + globale Google Compose-skills (`jetpack-compose-performance`, `edge-to-edge`, `adaptive`, `styles`).
  - **2026-10-17 (`6dc79a2`..`78d3ce8`):** Harmonisering af effektive volumenmål (`computeEffectiveTarget`) på tværs af Volume Cockpit, Analytics, WorkoutSession og `AiReportEngine`.

## Åbne punkter

1. **39 forældede Roborazzi-goldens** i `verifyRoborazziDebug` efter UI-poleringsbølgerne (`5eaa1a3`..`1577d18`) — `[ÅBEN — afventer ejerens beslutning]`.
2. **SYS-02** (`ProgramBuilderViewModel.kt`, `VolumeCockpitScreen.kt`): 1500ms coalescing på steppere mangler persistent `SavedStateHandle`-sikring ved uventet process death før autosave.
3. **SYS-01 / PR-17** (`WorkoutDataModels.kt`): Sanering af udgåede Room-kolonner afventer næste planlagte Room-skemaændring.
4. **Kortlagt fravalg (rejs ikke igen):** `comparePeriods.stagnationLevel` bevares efter ejerbeslutning 2026-08-19 (`docs/product-review/2026-08-14-product-review-delta.md`).
