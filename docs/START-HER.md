# Start her — læs før du rører noget

Statusfilen: **forgængelig med vilje** — grene, hvad der er åbent, hvad der kører. Regler
ejes af `AGENTS.md` (byte-identiske kopier: `CLAUDE.md`, `GEMINI.md`), opslag af
`docs/arkitektur/PROJEKTKORT.md`, hovedbøger af skærmenes egne mapper. Denne fil svarer
kun på: *hvor står vi nu?*

Læserækkefølge: `AGENTS.md` → denne fil → `PROJEKTKORT.md` → `DESIGN.md`/`PRODUCT.md` (ved
UI-/feature-arbejde) → din skill.

---

## 0. Status ved sessionsskifte, 2026-08-24

**Læs dette afsnit først. Det er hvor processen står, ikke hvad den handler om.**

- **`main` er på `55e0574` og pushet til origin.** Både `volume-cockpit-audit-r2` og
  `fusion-volume-cockpit` er merget (fast-forward, 2026-08-24, ejerens "Go"). Grenene findes
  stadig lokalt og på origin — enheds-QA afventer. **`git worktree list` er facit:** i dag
  ét træ, `C:/IronLog/repo`, på `main`.
- Testtal: **1037 tests / 97 suites** (`./gradlew printTestCount`, `results just now`,
  failures=0 — tallet ejes af `docs/baseline.md`).
- **Alle tre porte grønne:** `testDebugUnitTest`, `assembleDebug`, `verifyDesign` (inkl.
  `verifyRoborazziDebug`).
- **Seneste runder, begge færdige og merget:**
  - *Fusion Program Builder ↔ Volume Cockpit* — `docs/volume-fusion-response.md` (P-1…P-13,
    WP1–WP11, ét FUS-commit pr. WP, afvigelser dokumenteret).
  - *Volume Cockpit — Audit Runde 2* — `docs/volume-cockpit-audit-r2-response.md`.
- **Åbent, dokumenteret:**
  - Supplier-arkets skrivevej (`updateSlotSets`) er `[UMÅLT]`-dækket i JVM-tests — afventer
    manuel enhedsverifikation.
  - Mørkt tema på post-session-rapporten forbliver `[UMÅLT]` (transitivt målt, ikke direkte).
  - Fusionens enheds-live-tjek `[AFVENTER — ejerens valg 2026-08-24]` (telefonen var PIN-låst;
    appen er installeret).
  - 13 gamle `docs/program-builder/screenshots/*.png` er slettet i arbejdstræet (ekstern
    oprydning, **ikke committet** — rør dem ikke).
- **Beslutningskøen er tom.** Alle `[AUTO-BESLUTTET]`, `[ÅBEN]` og `[BLOCKED]`-statuslinjer er
  lukket pr. 2026-08-24 (ejerens lukkerunde). Siger `tools/open-items.sh` noget andet, er det
  en kandidat — åbn kilden, se nedenfor.

Forrige udgave (2026-08-21) blev ryddet op 2026-08-24: §§1–6's historik (gamle worktree-lister,
afsluttede runder, produktreview-forløb) er væk; det vedvarende bor i `AGENTS.md` og i
skærmenes egne hovedbøger. Historikken ligger i git.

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
