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

## [2026-08-27] — Grill-me Ejerbeslutning: PR-18 (Visuel udformning af volumenafvigelser)

- **Konflikt/Tvetydighed:** Forslag om skarpere advarselsfarver (gul/orange) på rækker med volumenafvigelser (> 2 sæt fra target).
- **Beslutning:** **Mulighed C (Do Not Build — godkendt af ejer jf. Grill-me):** Forslaget afvises. Det nuværende design med `VolumeTolerance.band` (±20%), rolige piller (`ON TARGET`, `OK ±N`, `OVER +N`, `BEHIND −N`) og `ZERO VOLUME`-folden bevares uændret.
- **Begrundelse:** Forhindrer domænekollision med `VolumeTolerance`, fjerner risiko for alarm fatigue og "juletræ-effekt" under programlægning, og respekterer atleters bevidste periodiseringsvalg uden formynderiske advarsler.
- **Status:** `[LUKKET 2026-08-27 — ejerens valg: Mulighed C]`

