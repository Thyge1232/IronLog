# Volume Cockpit — Audit Runde 2: Svar

**Platform:** Android / Jetpack Compose (Material 3).
**Gren:** `volume-cockpit-audit-r2` (commits `4bc6e1b`..`a4516f3`).
**Runde 1-rapport:** fortsat ikke modtaget (auditorerens punkt 2 i "Til næste runde" — ukendt status).
**Screenshots:** `docs/screenshots/volume-cockpit-r2/` (Roborazzi-goldens, genoptaget 2026-08-24; dækker beboet lyst/mørkt, tom (lyst), fit lyst/mørkt × fontScale 1,3 — se QA-matrixen §6 i planen).
**Krydsreference:** hver ændring bærer kommentartagget `A2-<n>` i koden.

## Fund → fix → fil → tag → status

| # | Fund (audit) | Fix (implementeret) | Filer | Tag | Status |
|---|---|---|---|---|---|
| 1 | "OK"-badge bærer nul info (Major) | Labels i sæt: `ON TARGET` / `OK ±N` / `OVER +N` / `BEHIND −N`; `neutralStatus` slettet; ratio-tekst fik a11y-contentDescription ("12 of 16 sets"); statuslinje "muscles in band" | `LedgerRowView.kt`, `ProgramBuilderScreen.kt`, `VolumeCockpitScreen.kt` | `A2-1` | LUKKET 2026-08-24 — implementeret |
| 2 | "+26 %" kan ikke efterregnes (Major) | Procenten væk; delta i sæt mod Week 1 (`+26 sets vs Week 1`); reference-linjen permanent synlig (`Week 1 (×1.10): 100 sets`); hero-totalen beregnes AF rækkerne — divergens umulig per konstruktion | `VolumeCockpitViewModel.kt`, `VolumeCockpitScreen.kt` | `A2-2` | LUKKET 2026-08-24 — implementeret |
| 3 | Synlighedsreglen usynlig (Major→Minor) | ZERO VOLUME-gruppen fandtes allerede (afkræftet); fix = synlighedslinje `Showing N of 11 muscles · M hidden in Program Builder`, afledt (11 − rows.size), ingen ny state | `VolumeCockpitScreen.kt` | `A2-3` | LUKKET 2026-08-24 — implementeret |
| 4 | Jargon uden dekodning (Major) | Hero `Week X of Y` (autosize); fuldt bloknavn (`Accumulation`); `RPE N` på egen linje; multiplikator `1.40× baseline` (referenten stavet); ACC/INT-koder beholdt på stripen af breddehensyn (#VC-11) | `VolumeCockpitScreen.kt` | `A2-4` | LUKKET 2026-08-24 — implementeret |
| 5 | Tomtilstandens copy (Major) | `All muscles hidden` / `Unhide muscles in Program Builder to see volume` (rows tom UDELUKKENDE ved alle 11 skjulte — P-4); KPI-kortet viser `No volume targets until muscles are added` i stedet for "0 SETS / BASELINE ONLY"; BaselinesFold skjult uden synlige muskler; BACK TO BUILDER-knappen fandtes allerede (afkræftet) | `VolumeCockpitScreen.kt` | `A2-5` | LUKKET 2026-08-24 — implementeret |
| 6 | Reference tvetydig (Minor, med fund 2) | Se fund 2 — "ACC"/"W1" er begge væk; referencen er altid Week 1 i denne cyklus (skema-rum, jf. CyclePlan-dokumentationen) | `VolumeCockpitViewModel.kt`, `VolumeCockpitScreen.kt` | `A2-2` | LUKKET 2026-08-24 — implementeret |
| 7 | "Rest Days / Rotation" + Auto (Minor) | Label `Rest days per rotation`; Auto viser det resolvede tal: `Auto — follows your split (2 rest days)` (7 − trainingDays, RotationFactor-dokumentationen) | `VolumeCockpitScreen.kt`, `VolumeCockpitViewModel.kt` | `A2-6` | LUKKET 2026-08-24 — implementeret |
| 8 | Manglende primær handling + Sam/Riley-flags (Minor) | Stien fandtes (række → leverandør → SupplierSetEditorSheet) men var usynlig: chevron på rækkerne + dokumentationskommentar (bevidst afvigelse: ingen global primær-knap — handlingerne er rækkenære); a11y-label via contentDescription (målbart i UI-dump; TalkBack ikke tændt — regel 30) | `LedgerRowView.kt`, `VolumeCockpitScreen.kt` | `A2-8` | LUKKET 2026-08-24 — implementeret |

## Tests

- **Nye:** `VolumeStatusLabelTest` (+7: labels, negationsegenskab, U+2212-regel), `VolumeDeltaLineTest` (+3: heltalsdelta, tom liste, procentfælden dokumenteret), `VolumeCockpitUiStateTest` (+1: synlighedslinjen).
- **Opdateret:** `VolumeCockpitUiStateTest` (ny copy; pill-formerne ved 360/393dp med #VC-12-mekanismen), `VolumeCockpitViewModelTest` (ny delta-semantik: altid mod Week 1, referencen konstant).
- **Målt:** `tests=1033 failures=0 errors=0 skipped=0 suites=95` (`printTestCount`, `results just now`).

## Porte (2026-08-24)

- `testDebugUnitTest`: **grøn** (1033/0).
- `assembleDebug`: **grøn**.
- `verifyDesign` (designRules + verifyRoborazziDebug + checkAgentRulesSync): **grøn** — 8 goldens genoptaget (deliberate copy-ændring; loading-golden byte-identisk uændret).
- `tools/detect_antipatterns.py`: ingen nye fund (kun præeksisterende MISSING_TNUM-mønstre).

## Bevidste afvigelser fra auditens bogstavelige forslag (planens §8)

1. **Fund 1:** `COMPLETE/ON TRACK/BEHIND` (tids-progress) → `ON TARGET/OK ±N/OVER/BEHIND` (planned-volume): koden har intet "ugen er ikke slut endnu"; deltaer i SÆT, ikke procent.
2. **Fund 3:** "Vis alle"-knap afvist — ZERO VOLUME-gruppen og den uendelige liste fandtes allerede; fixet er skjulte-muskler-linjen.
3. **Fund 4:** `Volume Ledger`-titlen og strip-koderne (ACC/INT) beholdt — dekodningen bor i Block Status-kortet (og contentDescription).
4. **Fund 2:** Reference-linjen er permanent synlig (stærkere end auditens ét-tap-udvidelse).
5. **Fund 5:** Action-knappen fandtes allerede; copy skærpet, knap og struktur beholdt.
6. **DeltaPill:** NEUTRAL-farve, ikke fortegnsfarve — volumevækst er periodiseringens plan, ikke en dom.
7. **#VC-12/#VC-13 (ældre ejerbeslutninger):** pill-teksten bygges nu i View'et (planens DeltaPill-design) med sæt-reference; #VC-12's målemekanisme (BoxWithConstraints + measurer, tallet klippes ALDRIG, "vs W1"-faldback ved smal plads) er bevaret. Planen er ejerens nyere instruks.

## Commit-afvigelse

Planen bad om ét commit pr. WP. WP3–WP7 rører alle `VolumeCockpitScreen.kt` (én fil, fem WP'er) — derfor: `A2-3/A2-4/A2-5`-committen (b815e0e) bærer skærm-WP'erne samlet, `A2-6` (92ac814, VM-felt) og `A2-7` (349831e, chevron) er rene. Krydsreferencen er kommentar-taggene `A2-n` og denne fil.

## Ikke-omfang (ikke bygget, jf. planens §9)

- Domænematematikken i `domain/volume/` (urørt — kun UI/copy/state-plumbing).
- `volumeRampColor`, farve-tokens, kontrast-værdier (målt i tidligere runder — ikke genåbnet).
- CycleStripens layout/labels (#VC-11 står ved).
- Nye features: expand-all, ugestrends, tooltips på strip — logget som kandidater til fremtidige runder, ikke implementeret.
- Global CTA-knap på den beboede skærm (dokumenteret afvigelse, se WP7).

## Resterende risiko / ikke målt

- **Enheds-QA (planens §6-matrix):** afventer — se nedenfor. Roborazzi-goldens dækker matrixen (tema × tilstand × fontScale) som fuldskærms-renders.
- TalkBack-afspilning af `contentDescription` er `[UMÅLT]` (regel 30 — TalkBack tændes ikke på ejerens telefon; labeln er verificeret i kode + UI-dump-kapacitet).
- Delta-pillens eksakte form (fuld vs. "vs W1") ved 360dp/fontScale 1,3 afhænger af målemekanismen — tests assertér tallet + reference-invarianten, ikke den specifikke form.
