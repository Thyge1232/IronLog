---
name: skriv-brief
description: Skriv en token-økonomisk brief til en subagent i IronLog (Flash-builder eller frisk Flash-reviewer, begge via opencode) — fast præfiks først, kun fil:linje, læsebudget, én opgave, stopbetingelse og fast afleveringsformat. Brug HVER gang en subagent skal startes, også ved stikprøver, reviews og genstart efter fejl.
---

# Skriv brief (IronLog)

En brief er den eneste kontekst subagenten får. Hvert token i den betales igen i hvert af agentens kald, og hver uklarhed betales med ekstra læsning, ping-pong eller en ny kørsel. Skabelonerne står i `docs/arkitektur/SKABELONER.md`: §1 builder, §7 reviewer, §9 stikprøve; svarformater §2 og §8.

## Gør dette

1. **Mål før du skriver.** Grep ankrene selv i denne session (`grep -n`, `sed -n a,bp`), så hvert `fil:linje` i briefen er verificeret på startcommit. Arvede linjenumre fra rapporter er påstande (regel 23).
2. **Henvis til skill og fællesblok, kopiér dem ikke ind.** Briefens første linje: `Læs først .agents/skills/<skill>/SKILL.md og docs/arkitektur/SKABELONER.md §1b (startcommit <hash>).` Agenten læser filerne selv; kun briefens variable del skrives (ejer 2026-10-24).
3. **Én opgave, ét worktree, ét svar.** Ét mål i én sætning uden "og". Mere end ca. 5 trin eller to uafhængige filgrupper → del i to briefs (to worktrees, parallelt).
4. **Læsebudget i stedet for kontekst.** `Læs kun:` med `fil:start-slut` + grep-anker for det, der kan have flyttet sig (`grep fun X`). Aldrig hele hovedbøger, handoffs eller filer > 300 linjer. Ingen kodeuddrag i briefen — kun stier.
5. **Krav som tjekbare udsagn.** Hvert krav er en tilstand, en testcase eller et grep-resultat. Forbudte verber: forbedr, undersøg, sikr, optimér, gennemgå. **Scope er en konsistens-enhed** (fil, ark, skærm), ikke en linjeliste: skriv "hele arket skal have samme casing" i stedet for "disse fire linjer" — linjelisten efterlader den halvt konverterede nabo til revieweren (målt 2026-10-26: `ProgramBuilderSheets.kt:163`).
6. **Måle-opgaver angiver nævneren.** Briefen skriver hvilket areal eller domæne tallet måles i, ikke kun vinduet (fx "indholdsareal mellem topbar og finish-bar = 749dp", ikke "873dp-skærmen") — ellers måler agenten det forkerte grundlag og gaten kan grøntkende et overlap (målt 2026-10-26: `NumpadFitTest`).
7. **Test-only-briefs kræver API-bevis.** Den nye test må kun bruge symboler, briefen har `grep`-bevis for findes i denne Compose-version (fx kræver `DpRect.height` importet `androidx.compose.ui.unit.height`). Uden det findes fejlen først i porten, som builderen ikke må køre (målt 2026-10-26: `Unresolved reference 'height'` stoppede hele porten).
8. **Henvis, gentag aldrig.** Regler, lofter og beslutninger står ét sted (`AGENTS.md`, `SKABELONER.md`, `owner_decisions.md`); briefen peger på `fil:linje` (fællesblokken §1b gør det for de faste regler). Kun opgavens egne grænser skrives i briefen.
9. **Stop- og svarformat.** Briefen slutter med en henvisning til svarformatet (§2 eller §8). Ved læse-opgaver: `FORBUDT: redigere, committe`.
10. **Kør (opencode):** briefen er hele beskeden (`<scratch>/briefs/<slug>.md`). Skriv brief-filerne med `Write`, ikke med heredoc i Bash (citationstegn i markdown knækker heredoc i Git Bash-værktøjet, målt 2026-10-23). Kørselskommandoen: §Opencode nedenfor.

## Opencode

- **Kommando (Git Bash, opencode v2.1.3 = `opencode`, målt 2026-10-22):** `cd E:/ironlog-<slug> && opencode run --auto -m "<model i dag>#max" --title <slug> --format json "$(cat <besked.md>)" > <scratch>/oc-<slug>.jsonl` med `run_in_background` — ét Bash-kald pr. spor, aldrig `nohup … &` (så kommer der ingen færdig-notifikation, og en ventesløjfe på procesnavn matcher sig selv; runde 2) (standard-baggrundsservice; cwd = worktree; `--attach`/`--dir`/`--variant` findes ikke længere).
  - **v2.2.0 (målt 2026-10-28):** npm-shimmen `opencode` (et `#!/bin/sh`-script) sætter `PWD=/c/...`, og servicen fejler med `Failed to change directory to /c/...`. Kald exe'en direkte uden `PWD`: `cd C:/IronLog/ironlog-<slug> && env -u PWD "$APPDATA/npm/node_modules/@opencode/cli/bin/opencode.exe" run …` (`$APPDATA` = `C:/Users/<bruger>/AppData/Roaming`). Læse-agenter uden `--auto` kan køre i hovedtræet.
  - **Beskeden** er briefen alene; opencode ser ikke samtalen, men læser skill og §1b fra disk via første linje (punkt 2).
  - **Baggrundsservicen** (standard uden `--server`) har web-UI på `http://127.0.0.1:28894` (målt 2026-10-23); kørslerne står dér med `--title <slug>`. `--server <url>` kræver `OPENCODE_PASSWORD`.
  - **Ikke `--standalone` eller `--server`:** `--standalone` gik i stå (2026-10-21, 5 af 5 kørsler); `--server` mod ejerens `:4096` fejlede med `UnexpectedStatus`.
  - **Følg live:** `python tools/oc-watch.py <scratch>/oc-<slug>.jsonl` (værktøjskald + tekst; Ctrl+C stopper).
  - **`--auto` kun til en skrivende Flash i eget worktree**; aldrig i hovedtræet. Opfølgning med `-s <sessionID>` kun når sessionen har < 100k input-tokens (`opencode export <id>`); ellers ny session med briefet + `git show --stat <commit>` som overlevering (en `-s` på 133k stod stille).
  - **Afleveringen** er den sidste `"type":"text"`-del i jsonl'en (gyldighed: `AGENTS.md` §3 *Opencode*).

## Token-standarder

- **Linjelofter** for brief og svar: overskrifterne i `SKABELONER.md` §1, §2, §7–§9. **Læsebudget:** §1 (`Læs kun`); højst 6 poster.
- **Agentens samlede forbrug:** `AGENTS.md` §3 *Parallelle agenter er udgangspunktet*; opfølgning med `-s`: §Opencode.
- **Genbrug:** samme skill-fil og §1b for alle agenter i runden, via henvisning.

## Må ikke

- Indsætte samtaleresuméer, begrundelser eller historik — kun det agenten skal handle på.
- Bede om "rapport over hvad du gjorde" uden henvisning til et svarformat.
- Henvise til et `docs/`-commit, der er nyere end worktreens startcommit. Register, plan og beslutninger skal være committet **før** worktrees oprettes, ellers kan agenten ikke læse filen (målt 2026-10-25: to reviewere måtte hente `ux-review-sprints.md` fra `redesign`).
- Bede en builder måle kontrast: `ui-measure` er Orkestratorens. Briefen citerer de målte tal, og builderen må ikke påstå nye.
- Sende screenshots eller hele billeder; beskær først (`ui-measure`).
- Bede en subagent læse `AGENTS.md`: Claude-subagenter og opencode indlæser den selv. Henvis til et afsnit ved navn, når et krav skal pege på en regel.
- Bede revieweren genkøre målinger, briefen allerede citerer (`Målt af Orkestratoren`).
- Give én reviewer mere end ca. 800 linjer eller flere grene uden at hver gren har sit eget worktree og en samlet målt diff.
