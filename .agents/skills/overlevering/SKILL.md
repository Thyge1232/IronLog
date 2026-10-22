---
name: overlevering
description: Skriv en skarp session-overlevering i docs/START-HER.md §0 (og opdatér hovedbøger/arkitekturkort). Brug når brugeren skriver "overlevering", "/overlevering", "afslut sessionen", eller når konteksten nærmer sig grænsen. Slutter altid svaret med en copy-paste startlinje i en kodeblok til næste session.
---

# Overlevering (IronLog)

Sikrer at næste session kan koldstarte på <30 sekunder uden at genopdage dagens arbejde, åbne worktrees eller fælder. Overleveringen bor i `docs/START-HER.md` §0 (holdes under ~25 linjer; historiske detaljer bor i commit-loggen og skærmenes `implementation_log.md`).

## Gør dette

1. **Mål den faktiske stand (gæt aldrig):**
   ```bash
   git status --short
   git rev-parse --short HEAD
   git branch --show-current
   git worktree list
   ```
   - Har sessionen ændret produktionskode eller tests uden at køre portene endnu, enten kør `./gradlew testDebugUnitTest printTestCount` eller markér portstatus eksplicit som `[UMÅLT]`.

2. **Tjek at hovedbøger, kort og token-lofter er synkrone før du lukker:**
   - Kør `bash tools/open-items.sh` — kontrollér både åbne poster og at **0 aktive filer er over linjeloftet** (`START-HER.md` ≤ 40, `baseline.md` ≤ 50, `docs/<skærm>/*.md` ≤ 150). Er en fil over loftet, arkiverer **Argon** lukkede runder/handoffs til `docs/arkiv/` i samme tur.
   - **Samtalens forklaringer og beslutninger:** grep hver nøgleterm (regel, beslutning, forklaret logik) i `docs/`; mangler den, skrives den ned før svaret siger "alt er dokumenteret".
   - Er testtal eller skema ændret? → `docs/baseline.md` skal være opdateret (maks. 5 nyeste rækker).
   - Er ViewModels, DAOs, repositories, DI eller hotspots (>1.000 linjer) ændret? → `docs/arkitektur/PROJEKTKORT.md` og `DATAFLOW-OG-RISICI.md` skal være opdateret.
   - Er åbne poster løst? → Lukket med `[LUKKET <dato> — <hvorfor>]` i skærmens hovedbog.
   - Er `AGENTS.md` eller `.agents/skills/` ændret? → Kør `bash tools/sync-agent-rules.sh --check`.

3. **Opdatér `docs/START-HER.md` §0 (`## 0. Status ved sessionsskifte, <ÅÅÅÅ-MM-DD>`):**
   Hold afsnit 0 stramt (maks. ~25 linjer) med præcis disse fem punkter:
   - **Stand & Worktrees:** `main`-commit-hash, synk-status mod `origin/main` og output fra `git worktree list` (aktive agent-worktrees og hvad de mangler).
   - **Testtal & Porte:** seneste målte tal fra `./gradlew printTestCount` (`tests=X suites=Y`) + status på de 3 porte (`testDebugUnitTest`, `assembleDebug`, `verifyDesign`).
   - **Udført i sessionen:** 1 linje pr. landet leverance med commit-hash.
   - **Åbent / Næste handling i rækkefølge:** nummereret liste med eksakte filstier/ID'er, så en kold session kan starte direkte. Ubekræftede præmisser mærkes `[UMÅLT]`.
   - **Nye fælder (hvis nogen):** kun målte fælder opdaget i sessionen (ellers udelad).

4. **Commit med eksplicitte filstier (regel 18):**
   ```bash
   git add docs/START-HER.md <evt. øvrige opdaterede docs>
   git diff --cached --name-status
   git commit -m "Overlevering <ÅÅÅÅ-MM-DD>"
   ```

5. **Slutbesked til brugeren (≤ 6 linjer):**
   - Nævn `main`-hash, testtal og eventuelle åbne worktrees.
   - **Ufravigelig regel:** Slut ALTID beskeden med startlinjen alene i en kodeblok, klar til at kopiere ind i næste session:
     ```text
     Læs docs/START-HER.md §0 og AGENTS.md. Skriv til de andre sessioner i projektet (ListAgents → SendMessage) før du rører worktrees, main eller Gradle. Genoptag ved punkt 1 under Åbent / Næste handling.
     ```
   - Den nye session sender, før første skrivende handling, én besked til hver anden session i `ListAgents`: målt stand, plan (worktrees/gren/Gradle) og spørgsmålet "hvad rører du?" med `notify_when_idle: true`. Overlap → vent på svar.
