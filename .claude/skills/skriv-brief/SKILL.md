---
name: skriv-brief
description: Skriv en token-økonomisk brief til en subagent i IronLog (Flash via opencode, Sonnet-fallback eller frisk Argon-reviewer via Agent-værktøjet) — fast præfiks først, kun fil:linje, læsebudget, én opgave, stopbetingelse og fast afleveringsformat. Brug HVER gang en subagent skal startes, også ved stikprøver, reviews og genstart efter fejl.
---

# Skriv brief (IronLog)

En brief er den eneste kontekst subagenten får. Hvert token i den betales igen i hvert af agentens kald, og hver uklarhed betales med ekstra læsning, ping-pong eller en ny kørsel. Skabelonerne står i `docs/arkitektur/SKABELONER.md`: §1 builder, §7 reviewer, §9 stikprøve; svarformater §2 og §8.

## Gør dette

1. **Mål før du skriver.** Grep ankrene selv i denne session (`grep -n`, `sed -n a,bp`), så hvert `fil:linje` i briefen er verificeret på startcommit. Arvede linjenumre fra rapporter er påstande (regel 23).
2. **Fast præfiks først, variabel del sidst (prompt-cache).** Rækkefølge: skillens `SKILL.md` uden frontmatter → briefens variable del → den faste fællesblok (§1b). Fællesblokken skrives ét sted og genbruges ordret af alle parallelle agenter i runden; den omformuleres aldrig pr. agent.
3. **Én opgave, ét worktree, ét svar.** Ét mål i én sætning uden "og". Mere end ca. 5 trin eller to uafhængige filgrupper → del i to briefs (to worktrees, parallelt).
4. **Læsebudget i stedet for kontekst.** `Læs kun:` med `fil:start-slut` + grep-anker for det, der kan have flyttet sig (`grep fun X`). Aldrig hele hovedbøger, handoffs eller filer > 300 linjer. Ingen kodeuddrag i briefen — kun stier.
5. **Krav som tjekbare udsagn.** Hvert krav er en tilstand, en testcase eller et grep-resultat. Forbudte verber: forbedr, undersøg, sikr, optimér, gennemgå.
6. **Henvis, gentag aldrig.** Regler, lofter og beslutninger står ét sted (`AGENTS.md`, `SKABELONER.md`, `owner_decisions.md`); briefen peger på `fil:linje` (fællesblokken §1b gør det for de faste regler). Kun opgavens egne grænser skrives i briefen.
7. **Stop- og svarformat.** Briefen slutter med en henvisning til svarformatet (§2 eller §8). Ved læse-opgaver: `FORBUDT: redigere, committe`.
8. **Saml og kør (opencode):**
   ```bash
   awk 'NR==1&&/^---$/{f=1;next} f&&/^---$/{f=0;next} !f' .agents/skills/<skill>/SKILL.md > <scratch>/<skill>-skill.md
   cat <scratch>/<skill>-skill.md <scratch>/briefs/<slug>.md <scratch>/briefs/common.md > <scratch>/besked-<slug>.md
   ```
   Skriv brief-filerne med `Write`, ikke med heredoc i Bash (citationstegn i markdown knækker heredoc i Git Bash-værktøjet, målt 2026-10-23). Kørselskommandoen: §Opencode nedenfor.

## Opencode

- **Kommando (Git Bash, opencode v2.1.3 = `opencode`, målt 2026-10-22):** `cd E:/ironlog-<slug> && opencode run --auto -m "<model i dag>#max" --title <slug> --format json "$(cat <besked.md>)" > <scratch>/oc-<slug>.jsonl` med `run_in_background` (standard-baggrundsservice; cwd = worktree; `--attach`/`--dir`/`--variant` findes ikke længere).
  - **Beskeden** (`<scratch>/besked-<slug>.md`) er skillens `SKILL.md` uden frontmatter + briefet (opencode ser ikke samtalen eller `.claude/skills/`).
  - **Baggrundsservicen** (standard uden `--server`) har web-UI på `http://127.0.0.1:28894` (målt 2026-10-23); kørslerne står dér med `--title <slug>`. `--server <url>` kræver `OPENCODE_PASSWORD`.
  - **Ikke `--standalone` eller `--server`:** `--standalone` gik i stå hos gratisniveauet (2026-10-21, 5 af 5 kørsler); `--server` mod ejerens `:4096` fejlede med `UnexpectedStatus`.
  - **Følg live:** `python tools/oc-watch.py <scratch>/oc-<slug>.jsonl` (værktøjskald + tekst; Ctrl+C stopper).
  - **`--auto` kun til en skrivende Flash i eget worktree**; aldrig i hovedtræet. Opfølgning med `-s <sessionID>` kun når sessionen har < 100k input-tokens (`opencode export <id>`); ellers ny session med briefet + `git show --stat <commit>` som overlevering (en `-s` på 133k stod stille).
  - **Afleveringen** er den sidste `"type":"text"`-del i jsonl'en (gyldighed: `AGENTS.md` §3 *Opencode*).

## Token-standarder

- **Linjelofter** for brief og svar: overskrifterne i `SKABELONER.md` §1, §2, §7–§9. **Læsebudget:** §1 (`Læs kun`); højst 6 poster.
- **Agentens samlede forbrug:** `AGENTS.md` §3 *Parallelle agenter er udgangspunktet*; opfølgning med `-s`: §Opencode.
- **Genbrug:** samme skill-tekst og fællesblok (§1b) for alle agenter i runden.

## Må ikke

- Indsætte samtaleresuméer, begrundelser eller historik — kun det agenten skal handle på.
- Bede om "rapport over hvad du gjorde" uden henvisning til et svarformat.
- Sende screenshots eller hele billeder; beskær først (`ui-measure`).
- Bede en subagent læse `AGENTS.md`: Claude-subagenter og opencode indlæser den selv. Henvis til et afsnit ved navn, når et krav skal pege på en regel.
- Bede revieweren genkøre målinger, briefen allerede citerer (`Målt af Argon`).
- Starte en reviewer uden først at have kompileret grenen (`laeg-agentarbejde-ind` §1).
