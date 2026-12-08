## Interaction state with MutableInteractionSource

When interaction state is the concern, read [the interaction-state procedure](references/interaction-state.md) before writing or reviewing the test. It requires direct, injected interaction state rather than fragile pointer simulation.

## Screenshot tests (Roborazzi i IronLog)

Use screenshots for visual contracts that semantics cannot prove (spacing/alignment, themed colors, typography, elevation, custom Canvas/shapes, overlays). Keep screenshot state deterministic (fixed state data, frozen `TimeSource`, synchronous rendering under `LocalInspectionMode`).

Golden-optagelse og verifikation følger `.agents/skills/golden-godkendelse/SKILL.md` (altid to separate Gradle-kald: `recordRoborazziDebug` efterfulgt af `assembleDebug verifyDesign printTestCount`, med visuel inspektion før commit).
