---
name: retro
description: Evaluér en arbejdsdag eller en runde i IronLog — hvad i workflowet der skal rettes, om skills passede, hvor tid og tokens gik tabt, og hvad der var overkompliceret. Brug ved /retro eller når ejeren beder om evaluering af workflow, skills eller tokenforbrug.
---

# Retro — det, der kostede en runde

Kun fund med et tal eller en `fil:linje`-henvisning. De dyreste er regler, der **fandtes** og alligevel blev brudt. Hovedsessionens eget arbejde vejer tungest. Svaret gives i samtalen; en rapportfil skrives kun, når ejeren beder om den.

## 1. Brudt trods regel
- **Tjek mod reglerne på disk, ikke hukommelsen:** læs seneste retro-commits (`git log --grep=Retro -i -n 5 -p -U0`) samt trinlisten i hver skill, sessionen burde have brugt. Et sprunget trin er et fund.
- For hvert brud: hvor stod reglen (`fil:linje`), hvem brød den (hovedsessionen tæller dobbelt), og hvad kostede det (runder, minutter, spildte Gradle-kald). Var reglen ufuldstændig, ret den; blev den sprunget over, skriv hvorfor.
- **Brugerens beslutninger:** står hver beslutning fra sessionen i `docs/redesign/owner_decisions.md`? Ellers går den tabt.
- **Tal sagt til brugeren:** hvor mange var slået op vs. skønnet? Et skønnet eller forkert tal er et fund.

## 2. Skills
| Skill | Kaldt | Fangede noget? | Manglede noget? | Dom |
|---|---|---|---|---|

Medtag **kun** rækker hvor dom ≠ *behold*, samt skills der burde være kaldt og ikke blev (`.agents/skills/`). Dom: **udvid** (hvad) · **skær** (hvad) · **genopret/fjern**.

## 3. Token- og tidsøkonomi — de største poster
- **Runder betalt to gange:** omkørsel af 5-minutters Gradle-port, glemte kryds-suiter, glemte kontrakttests, fejlagtige CLI-/PS-kald eller dobbeltarbejde.
- **Kontekstøkonomi:** hele filer læst hvor `Select-String`/`grep` var nok; tunge dokumenter læst gentagne gange.
- **Tal:** opgiv kun målte tal (varighed, antal kald, linjer/bytes). Hovedsessionens og native `/swarm`-workers rå tokenforbrug skønnes aldrig — skriv `[UMÅLT]` hvor `<usage>` ikke foreligger.

## 4. Overkomplicering
For hvert trin, script, regel og dokument: fandtes en kortere vej? Skills over ~100 linjer, døde kode-rørledninger efter UI-fjernelser og ubenyttede regler er kandidater til beskæring (opgiv linjer, filer eller tid).

## 5. Ret i samme tur
Kun tilføjelser, der ville have sparet en konkret runde i sessionen — peg på runden.
- Ret SSOT i `.agents/skills/<navn>/SKILL.md` og `AGENTS.md` med det samme, og spejl til `.claude/skills/` med `"C:\Program Files\Git\bin\bash.exe" tools/sync-agent-rules.sh` + `--check` + `.\gradlew.bat checkAgentRulesSync checkDesignSync`.
- **Hvert fund får en afgørelse:** *rettet* (commit) eller *ikke rettet* (grund + evt. `[ÅBEN] KANDIDAT` i `docs/redesign/implementation_log.md`). Større regel-sletninger forelægges ejeren først.
- Commit med `"Retro <dato>: ..."` og eksplicitte filstier (`AGENTS.md` §4).

## 6. Regelfilen (`AGENTS.md`) — oprydning og opstramning
`AGENTS.md` er eneste regelfil (`CLAUDE.md` og `GEMINI.md` må ikke eksistere jf. `tools/sync-agent-rules.sh`) og læses i hver eneste tur. Flyt skill-specifikke detaljer til den relevante skill, fjern dubletter og forældede henvisninger, og rapportér linjer/bytes før → efter i både commit og svar.

## Svaret
Egne fejl først → hvad der blev rettet (og ikke rettet + grund) → skill-tabellen → største tids-/tokenposter & overkompliceringer → `AGENTS.md` før → efter → hvad der er `[UMÅLT]`.
