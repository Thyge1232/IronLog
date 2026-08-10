# IronLog

Android-app (Kotlin/Compose/Material 3) til styrketræningslogning for
erfarne løftere.

## UX-workflow (reviewer → builder → qa)

Skærme itereres via tre agenter i stedet for manuel kopiering mellem chats.
Fuld regeldetalje står i `CLAUDE.md` og `.claude/agents/*.md` — denne fil er
kun den praktiske "sådan kommer du i gang"-guide.

### Opsætning

1. Kør Claude Code fra **roden af dette repo** (ikke en undermappe) — alle
   stier i agenterne regner med det.
2. Klar til brug — `docs/handoff.md`, `docs/screenshots/`,
   `docs/handoff-history/` og `docs/review-evidence.md` findes allerede.

Projektet kørte tidligere de samme tre agenter under OpenCode fra en
parallel `.opencode/`-mappe. Den er fjernet 2026-08-10; to kopier af de
samme prompter var kun en invitation til at rette den forkerte. Se
`CLAUDE.md` under "UX pipeline".

### Roller

| Agent | Gør | Må ikke |
|---|---|---|
| **reviewer** | Analyserer screenshots, skriver spec til `docs/handoff.md` | Skrive kode |
| **builder** | Implementerer ud fra `docs/handoff.md` | Åbne `docs/screenshots/` |
| **qa** | Læser diff + kode + kører et rigtigt build, rapporterer regressioner | Skrive kode eller rette selv |

### Sådan bruges det

**Automatisk (anbefalet):** gem et før-screenshot, kør derefter
`/ux-flow <opgave>`. Den kører hele loopet selv: ANALYSÉR → PLAN (venter på
din godkendelse) → IMPLEMENT → QA → REVIEW → evt. FIX, maks. 3 runder.

**Manuelt, trin for trin:**

1. Gem screenshot som `docs/screenshots/<skærm>-<state>-foer.png`.
2. Tal med `reviewer`: `ANALYSÉR`, derefter `HANDOFF` (skriver
   `docs/handoff.md`).
3. Tal med `builder`: `PLAN [id]` → godkend → `IMPLEMENT [id]` (bekræfter
   altid med "Gemt i: ...").
4. Tal med `qa`: `QA [id]` (kører build + regressionstjek).
5. Gem nyt screenshot som `...-efter-<fase>.png`, bed `reviewer` om
   `REVIEW`. Åbne punkter → `builder`: `FIX [id]` → tilbage til 4.

### Filer at kende

- `docs/handoff.md` — den **aktuelle** spec. Overskrives af reviewer ved
  hver HANDOFF.
- `docs/handoff-history/handoff-v<n>.md` — automatisk snapshot af forrige
  version, taget lige før overskrivning. Kun til audit, ingen agent læser
  det som aktiv spec.
- `docs/screenshots/` — kun reviewer og qa har adgang.
- `docs/review-evidence.md` — hvilke screenshots builder beder om efter en
  implementering.

### Git

`builder` opretter/bruger en branch `ux/<fase-id>` før den rører kode —
intet fra loopet rammer `main` direkte. Commits sker kun lokalt, indtil
du selv (eller jeg, hvis du beder om det) pusher dem.
