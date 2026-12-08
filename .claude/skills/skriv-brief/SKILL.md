---
name: skriv-brief
description: Skriv en skarp, fil-disjunkt brief til en subagent, swarm-worker eller frisk reviewer i IronLog — kun fil:linje, ejede filer, én klar opgave, stopbetingelse og fast afleveringsformat. Brug HVER gang en subagent eller swarm-worker startes.
---

# Skriv brief (IronLog)

En brief er den eneste kontekst en frisk agent får. Hold den kort, tjekbar og værktøjsagnostisk (virker ens for native `/swarm`, subagenter og ekstern CLI). Skabelonerne står i `docs/arkitektur/SKABELONER.md`: §1 builder, §7 reviewer, §9 stikprøve; svarformater §2 og §8.

## Gør dette

1. **Mål ankrene før du briefer.** Verificér hvert `fil:linje` på startcommit (`grep` / `read_file`) — arvede linjenumre fra rapporter er påstande (`AGENTS.md` §4 *Præmisser*).
2. **Henvis til skill og fællesblok, kopiér dem ikke ind.** Første linje peger på `.agents/skills/<skill>/SKILL.md` og `docs/arkitektur/SKABELONER.md §1b` (samt startcommit).
3. **Én opgave, ét worktree, disjunkte filer.** List eksplicit hvilke filer sporet **ejer** og hvilke det **ikke må røre**. Ingen to skrivende spor må røre samme fil; del i separate worktrees ved uafhængige filgrupper.
4. **Kun stier og kontrakter — ingen kodeuddrag.** Peg på `fil:start-slut` (og evt. cross-track signaturer hvis flere spor kører parallelt). Undgå at sende hele dokumenter eller unødige kontekst-dumps.
5. **Krav som tjekbare udsagn.** Hvert krav er en konkret tilstand, adfærd eller test. Undgå vage verber (*forbedr, undersøg, sikr, optimér*). Scope er en konsistens-enhed (hel fil/ark), ikke kun 3 løsrevne linjer.
6. **Angiv nævner og API-bevis ved måle-/test-briefs:** Ved layout-mål opgives det præcise indholdsareal; ved test-only-briefs bekræftes at brugte Compose-API'er findes i projektets version (fx `onAllNodes` er medlemsfunktion, ikke top-level import).
7. **Stop- og svarformat:**
   - Skrivende spor: *"Kør `python tools/detect_antipatterns.py`, ALDRIG `./gradlew`, commit med eksplicitte filstier på egen gren, aflevér efter `SKABELONER.md` §2 (eller `[done]` på swarm-boardet)."*
   - Læse-/verifikationsspor: *"`FORBUDT: redigere, committe, ./gradlew, adb`."*
   - Reviewer: henvis til `review-gren` og `SKABELONER.md` §8 (≤ ~800 diff-linjer pr. reviewer).

## Må ikke

- Indsætte samtaleresuméer, historik eller hardcodede modelnavne/CLI-stier i briefen.
- Henvise til et `docs/`-commit nyere end worktreens startcommit (commit docs **før** worktrees oprettes).
- Bede en builder køre `./gradlew` eller måle kontrast med `ui-measure` (kontrast måles af koordinatoren og citeres i briefen).
- Bede en subagent genlæse `AGENTS.md` (den indlæses automatisk i workspace).
- Bede en reviewer genkøre målinger som allerede er dokumenteret i briefen.
