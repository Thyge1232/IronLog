---
name: overlevering
description: Skriv en skarp session-overlevering i docs/START-HER.md §0 (og opdatér hovedbøger/arkitekturkort). Brug når brugeren skriver "overlevering", "/overlevering", "afslut sessionen", eller når konteksten nærmer sig grænsen. Slutter altid svaret med en copy-paste startlinje i en kodeblok til næste session.
---

# Overlevering (IronLog)

Sikrer at næste session kan koldstarte på <30 sekunder uden at genopdage dagens arbejde, åbne worktrees eller fælder. Overleveringen bor i `docs/START-HER.md` §0 (loft: `AGENTS.md` §3 *Tokenøkonomi og linjeloft*; historik bor i commit-loggen og `implementation_log.md`).

**Kun på kald:** `START-HER.md` skrives udelukkende, når ejeren kalder `/overlevering` (eller beder om den) — aldrig løbende under en runde. Kørende tilstand holdes i `owner_decisions.md`, `baseline.md` og registret; en runde, der er landet uden overlevering, efterlader `START-HER.md` bevidst på den sidste overlevering (ejer 2026-10-26).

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
   - Kør `bash tools/open-items.sh` — åbne poster og **0 aktive filer over linjeloftet**; over loftet → arkivér lukkede runder/handoffs til `docs/arkiv/` i samme tur.
   - **Samtalens forklaringer og beslutninger:** grep hver nøgleterm (regel, beslutning, forklaret logik) i `docs/`; mangler den, skrives den ned før svaret siger "alt er dokumenteret".
   - Er testtal eller skema ændret? → `docs/baseline.md` skal være opdateret (maks. 5 nyeste rækker).
   - Er ViewModels, DAOs, repositories, DI eller hotspots (>1.000 linjer) ændret? → `docs/arkitektur/PROJEKTKORT.md` og `DATAFLOW-OG-RISICI.md` skal være opdateret.
   - Er åbne poster løst? → Lukket med `[LUKKET <dato> — <hvorfor>]` i skærmens hovedbog.
   - Er `AGENTS.md` eller `.agents/skills/` ændret? → Kør `bash tools/sync-agent-rules.sh --check`.

3. **Opdatér `docs/START-HER.md` §0 (`## 0. Status ved sessionsskifte, <ÅÅÅÅ-MM-DD>`):**
   Præcis disse fem punkter:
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
     Læs docs/START-HER.md §0 og AGENTS.md. Skriv til de andre sessioner i projektet (ListAgents → SendMessage; i opencode: `opencode session list`, og hvis værktøjet ikke findes, antag ingen andre sessioner) før du rører worktrees, main eller Gradle. Genoptag ved punkt 1 under Åbent / Næste handling.
     ```
   - Den nye session sender, før første skrivende handling, én besked til hver anden session i `ListAgents`, der står som `busy` (aldrig til `idle`-sessioner — en besked vækker dem): målt stand, plan (worktrees/gren/Gradle) og spørgsmålet "hvad rører du?" med `notify_when_idle: true`. Overlap → vælg en anden filgruppe eller kør sekventielt; vent ikke på svar.
6. **Overleveringskæde (mandat `docs/redesign/owner_decisions.md` #28):** er næste `[ÅBEN]`-række dækket af #28, og findes en ledig session i `ListAgents`, sendes startlinjen med `SendMessage` til præcis én af dem; derefter stopper sessionen (ingen flere værktøjskald). Modtageren handler på #28, ikke på beskeden, og tjekker `ListAgents` for en aktiv session før første skrivende handling. Der er ingen stopgrunde (#28); kun når ingen ledig session findes, går startlinjen til brugeren.
