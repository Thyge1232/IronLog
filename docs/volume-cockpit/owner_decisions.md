# Volume Cockpit — ejerbeslutninger

## [2026-08-23] — Fase 1

### Delegationen er byte-identisk under auto — bevidst

- **Status:** `[LUKKET 2026-08-23 — T8-gittertesten beviser det]`
- `computeEffectiveTarget` → `EffectiveWeeklyTarget.effective(..., RotationFactor.AUTO)`. Auto = 1.00f eksakt (IEEE), clamp og Math.round-semantik identiske; gittertest over alle muskler × 8 baselines × 6 multiplikatorer.

## [2026-08-23, aften] — Oprydning

De fem `[AUTO-BESLUTTET — kræver ejer-review]`-poster (Gate2Port-porten, K2 båndkanter, kæden i
udfoldet tilstand, UNDER = DANGER og de øvrige omskrivningsvalg) er **slettet på ejerens anmodning
2026-08-23** sammen med handoffen. Beslutningerne står fortsat i koden — de er ikke længere
sporet som åbne.
