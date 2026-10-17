---
description: Koldstart en session — mål hvor projektet står, og læs kun den dokumentation opgaven kræver. Brug /start [opgave eller skærmnavn]
argument-hint: [opgave eller skærmnavn]
---

Orientér dig før du planlægger noget. Opgaven er: $ARGUMENTS

## Læs ikke reglerne igen

`AGENTS.md` er SSOT og indlæses automatisk som `CLAUDE.md` / `GEMINI.md` (131 linjer). **Reglerne er
allerede i din kontekst.** Læs dem ikke ind én gang til.

Denne kommando henter det, der **ikke** er auto-indlæst: hvor projektet står lige nu, hvad der er
åbent, og hvor koden ligger.

## 1. Mål hvor du står — kør, læs ikke

```
git rev-parse --show-toplevel     # hvilken worktree
git branch --show-current         # hvilken gren
git status --short                # ukommitteret arbejde
git worktree list                 # hvem andre arbejder hvor
git log --oneline -5              # hvad der lige er sket
```

**`git worktree list` er facit, ikke `docs/START-HER.md`.** Den liste er blevet forældet to
gange, og en agent der stoler på filen frem for kommandoen, leder efter en mappe der ikke findes.

Står du i hovedtræet (`main`), er du den ledende session. Står du i et agenttræ (`agents/<slug>`), er du subagent — og bliver der.

## 2. Læs status, men tro den ikke

Læs **kun afsnit 0** af `docs/START-HER.md`. Det er hvor processen står. Resten er historik du
kan slå op, hvis noget peger dig derhen.

Statusafsnit går forud for koden. Det er målt: fem gange på én dag påstod et dokument noget åbent,
som koden for længst havde lukket. **Alt herfra er kandidater, ikke fakta.**

## 3. Mål hvad der faktisk er åbent

```
bash tools/open-items.sh
```

Ét opslag på tværs af alle skærme. Den printer **kandidater** — den kan ikke skelne en gyldig
statuslinje fra en forældet. Rører din opgave en af posterne, så efterprøv den i kilden med en
søgning, før du behandler den som åben.

## 4. Find koden — slå op, skan ikke

`docs/arkitektur/PROJEKTKORT.md` er navigationsindekset: skærm → ViewModel → repositories → DAO →
tests, med stier. Slå din opgaves område op der frem for at søge repoet igennem.

`docs/arkitektur/DATAFLOW-OG-RISICI.md` har de fem dataflows og hotspots — læs den, hvis opgaven
rører logning, sideindlæsning, sessionsafslutning, AI-eksport eller backup.

**Koden vinder ved uenighed.** Nævner kortet en fil, en funktion eller et flag, så efterprøv at
det stadig findes, før du bygger på det.

## 5. Kun hvis opgaven navngiver en skærm

Læs `docs/<skærmnavn>/` — og kun den mappe:

- `owner_decisions.md` — **citér de poster din opgave rører.** Findes der en beslutning imod det,
  du er ved at gøre, så skriv den frem sammen med hvad der har ændret sig — eller lad være.
- `qa-report.md` — hvad der står åbent på skærmen
- `handoffs/<skærmnavn>-handoff.md` — den levende spec, hvis der er en runde i gang

Den dyreste fejl er ikke at bygge noget forkert. Det er at bygge noget, der allerede er sagt nej
til, fordi ingen læste efter.

## 6. Vælg skill — og skriv fravalget

`ls .agents/skills/` og vælg. **Skriv hvilken du valgte, og hvilke du gik forbi.** En skill der
findes og ikke bruges, er værre end ingen skill, fordi den næste antager at den blev brugt.

Passer ingen, så sig det — det er et gyldigt svar, og det står i `AGENTS.md` §2 Skillene.

## 7. Tallet, hvis runden rører tests

```
./gradlew printTestCount
```

Udskriver resultaternes alder. Er de over en time gamle, eller er suite-antallet langt under 70,
så var sidste kørsel filtreret — kør igen frem for at citere tallet. Hent aldrig testtallet fra en
rapport; `docs/baseline.md` ejer det.

## Rapportér orienteringen kort

Fem linjer, ikke fem afsnit:

1. **Hvor:** worktree, gren, ukommitteret arbejde
2. **Status:** hvad `START-HER.md §0` påstår — og hvad du målte i stedet, hvis de er uenige
3. **Åbent:** de poster fra `open-items.sh` der rører opgaven, efterprøvet i kilden
4. **Kode:** de filer kortet peger på, med sti
5. **Skill:** hvilken du valgte, og hvilke du fravalgte

Og sig **hvad du ikke tjekkede**. En orientering der kun indeholder det, du nåede, kan ikke bruges
til at beslutte noget.

**Byg ikke noget endnu.** Denne kommando orienterer. Implementation kræver ejerens "Go".
