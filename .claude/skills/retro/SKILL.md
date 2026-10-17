---
name: retro
description: Evaluér en arbejdsdag eller en runde i et projekt — hvad i workflowet der skal rettes, om skills passede, hvor tokens gik tabt, og hvad der var overkompliceret. Kald den, når JPK spørger "hvad tænker du om dagens session", "er der noget i workflowet, der skal rettes eller optimeres", "skal der tilføjes noget", eller beder om en vurdering af skills, tokenforbrug eller arbejdsgangen — også uden ordet retro. Svaret gives i samtalen; en fil kun, når JPK beder om den.
---

# Retro — det, der kostede en runde

Kun fund med et tal eller en linjehenvisning. De dyreste er regler, der **fandtes** og alligevel
blev brudt. Hovedsessionens eget arbejde, aldrig en agents. Global skill (JPK 14-10-2026: den virker på
tværs af projekter); projektets regelfil (GEMINI.md, CLAUDE.md, AGENTS.md) giver de lokale regler.

## 1. Brudt trods regel
**Tjek mod reglerne, ikke hukommelsen:** læs de seneste retroers regler
(`git log --grep=Retro -i --since="14 days ago" -p -U0 | grep "^+[^+]"`) og trinlisten i hver skill, sessionen burde
have brugt; et sprunget trin er et fund. (invest1 13-10: kode-reviewet efter en agents værktøjsændring, indført af en
retro samme dag, blev sprunget over — og retroen så det ikke, fordi den byggede på hukommelsen.)
For hver: hvor stod reglen, hvem brød den (hovedsessionen tæller dobbelt), hvad kostede den
(runder, minutter, tokens). Var reglen ufuldstændig, så ret den; blev den sprunget over, så skriv hvorfor.
- **Brugerens beslutninger:** gennemgå hver beslutning, brugeren traf i sessionen — står den i beslutningsloggen? Ellers
  er den tabt, når sessionen lukker. (udstilling 15-10: 3 beslutninger stod kun i en overleveringsfil.)
- **Tal sagt til brugeren:** hvor mange var slået op, hvor mange skønnet? Et forkert tal er et fund. (udstilling 15-10:
  "Opus koster fem gange Sonnet" — prisen stod i hukommelsen og var det dobbelte.)

## 2. Skills
| Skill | Kaldt | Fangede noget? | Manglede noget? | Dom |
|---|---|---|---|---|

Kun rækker, hvis dom ikke er *behold*, og skills, der burde være kaldt og ikke blev (`ls .claude/skills/`, projektets
skill-mappe og `~/.claude/skills/`). Dom: **udvid** (hvad) **· skær** (hvad) **· fjern**. (invest1 13-10: 4 af 6 rækker
var et tomt "behold".)

## 3. Tokenøkonomi — de største poster, ikke alle
- **Agenter over ca. 150k** (eller projektets egen grænse): for meget pr. opgave, hele filer læst i stedet for `grep`, genkørsler.
- **Runder betalt to gange:** rettelse efter læsning, væltet testkørsel, genstart, en anden sessions dobbeltarbejde.
- **Hovedsessionens kontekst:** lange udskrifter og hele filer læst, hvor `tail`/`grep`/`wc` var nok;
  store dokumenter, der læses hver session (mål dem med `wc -c`).
- **Tal:** kun agenternes `<usage>`-blokke; hovedsessionens eget forbrug kan ikke aflæses — skriv ikke et skøn.

For hver post: den billigere vej, og om en regel eller skill skal ændres.

## 4. Overkomplicering (CLAUDE.md: Pragmatisk frem for omfattende)
For hvert script, trin, regel og dokument, der blev lavet eller fulgt: fandtes en kortere vej —
én kommando, én linje, en eksisterende mekanisme? Skills over ca. 100 linjer og regler, der ikke
er brugt i ugevis, er kandidater til at blive skåret. Skriv fundet med tal (linjer, gange brugt, tid).

## 5. Ret i samme tur
Kun tilføjelser, der ville have sparet en konkret runde — peg på runden. Skills, CLAUDE.md og
hukommelse rettes med det samme og committes med "Retro <dato>"; en retro, der kun beskriver, er
en journal. Større ændringer (en skill skåret kraftigt, en regel fjernet) forelægges JPK med
anbefaling først.
- **Hvert fund får en afgørelse:** *rettet* (commit) eller *ikke rettet* (grund). (invest1 13-10: 4 af 6 fund forsvandt uden grund.)
- **Kan rettelsen ikke committes nu** (en anden session ejer main, tests kører): skriv den præcise ændring i
  overleveringen, og sig det i svaret. En rettelse, der kun står i samtalen, sker ikke.
- **Kør kontrollen for det rettede før push:** en skill → projektets skill-kontrol, hvis den findes (invest1:
  `kontrol_skill_frontmatter.py --self-test` og `synk_claude_skills.py`); kode → dens selvtest. (invest1 13-10: to nye
  skills uden kontrollen holdt `main` rød til næste dag.)

## 6. Projektets regelfil — oprydning og opstramning (JPK 14-10-2026)
Regelfilen (GEMINI.md, CLAUDE.md, AGENTS.md) læses helt hver session, så hver overflødig linje betales hver gang
(`wc -lc`; invest1 14-10: GEMINI.md 235 linjer, 20.413 byte). Den rummer kun det projektspecifikke, der gælder på tværs
af skills: indgangen, rollerne, det overordnede flow, miljøet og henvisningerne til skills. Gennemgå:
- **Skill-specifikke regler** (trin og kommandoer, som kun én skill bruger) → flyt til skillen, efterlad højst én linje
  med henvisning, og efterprøv målet i samme runde. (invest1 14-10: GEMINI §3 *Bogen* gentager `motorkoersel`s trin.)
- **Redundans:** samme regel to steder i filen eller både her og i en skill → én bolig; afsnit om samme emne samles.
- **Døde regler:** regler for noget, der ikke kører, samles i én linje (invest1 14-10: 7 linjer om fasesessioner, der ikke kører).
- **Begrundelser og datoer** hører i projektets beslutningslog og arbejdslog, ikke i regelfilen: én linje pr. regel.
- **Hukommelsen** (`MEMORY.md` læses også hver session): et minde markeret ERSTATTET slettes med sin indekslinje (JPK
  14-10: 2 af 35 linjer i invest1's indeks).
Skriv `wc -lc` før og efter i commit'en. Flytninger og dubletter rettes i samme tur; en slettet regel eller et omskrevet
afsnit forelægges JPK med anbefaling først (§5). Har projektet en regel om, hvor regelfilen må rettes, følges den.

## Svaret
Svarform 1 i samtalen: egne fejl først, hvad der blev rettet, skill-tabellen, de største
tokenposter og overkompliceringer, regelfilen før → efter, og hvad der ikke blev målt.
