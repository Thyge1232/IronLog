---
name: overlevering
description: Skriv en skarp session-overlevering i docs/START-HER.md §0 (og opdatér hovedbøger/arkitekturkort). Brug når brugeren skriver "overlevering", "/overlevering", "afslut sessionen", eller når konteksten nærmer sig grænsen. Slutter altid svaret med en copy-paste startlinje i en kodeblok til næste session.
---

# Overlevering (IronLog)

Sikrer at næste session kan koldstarte på < 30 sekunder uden at genopdage dagens arbejde, åbne worktrees eller fælder. Overleveringen bor i `docs/START-HER.md` §0 (loft: ≤ 40 linjer, `AGENTS.md` §4 *Lofter*).

**Kun på kald:** `START-HER.md` skrives kun når ejeren kalder `/overlevering` eller beder om opdatering — løbende tilstand holdes i `owner_decisions.md`, `baseline.md` og `implementation_log.md`.

## Gør dette

1. **Mål den faktiske stand (gæt aldrig):**
   ```powershell
   git status --short; git rev-parse --short HEAD; git branch --show-current; git worktree list
   ```
   - Er produktionskode eller tests ændret uden portkørsel, kør `.\gradlew.bat testDebugUnitTest printTestCount` eller markér portstatus eksplicit som `[UMÅLT]`.

2. **Tjek synk på hovedbøger og kort:**
   - Grep nøgletermer for dagens beslutninger i `docs/` så intet kun lever i chatten.
   - Ændrede testtal/skema → `docs/baseline.md` (maks. 5 rækker, ≤ 50 linjer).
   - Ændrede VM'er, DAO'er, repos, services eller filer > 1.000 l. → `docs/arkitektur/PROJEKTKORT.md` og `DATAFLOW-OG-RISICI.md`.
   - Løste poster → `[LUKKET <dato> — <hvorfor>]` i `docs/redesign/implementation_log.md` / `owner_decisions.md`.
   - Ændrede skills eller `AGENTS.md` → `"C:\Program Files\Git\bin\bash.exe" tools/sync-agent-rules.sh --check`.

3. **Opdatér `docs/START-HER.md` §0** (`## 0. Status, <ÅÅÅÅ-MM-DD>`) med præcis fem punkter:
   - **Stand & Worktrees:** `main`-hash, status mod `origin/main` og `git worktree list`.
   - **Testtal & Porte:** seneste målte `printTestCount` (`tests=X failures=Y suites=Z`) + portstatus.
   - **Udført i sessionen:** 1 linje pr. landet leverance med commit-hash.
   - **Åbent / Næste handling i rækkefølge:** nummereret liste med eksakte filstier/ID'er (`[UMÅLT]` hvor relevant).
   - **Nye fælder (hvis nogen):** kun målte fælder fra sessionen (ellers udelad).

4. **Tjek linjelofter EFTER opdatering:**
   Kør `"C:\Program Files\Git\bin\bash.exe" tools/open-items.sh` og bekræft at `docs/START-HER.md` ≤ 40 linjer og alle aktive dokumenter holder deres loft.

5. **Commit med eksplicitte filstier (`AGENTS.md` §4 *Commits*):**
   ```powershell
   git add docs/START-HER.md <evt. opdaterede docs>; git diff --cached --name-status; git commit -m "docs: overlevering <ÅÅÅÅ-MM-DD>"
   ```

6. **Slutbesked til brugeren (≤ 6 linjer):**
   - Nævn `main`-hash, testtal og evt. åbne worktrees.
   - Slut ALTID med én ren copy-paste startlinje i en kodeblok til næste session:
     ```text
     Læs docs/START-HER.md, AGENTS.md og docs/arkitektur/PROJEKTKORT.md. Genoptag ved punkt 1 under Åbent / Næste i START-HER.md.
     ```
