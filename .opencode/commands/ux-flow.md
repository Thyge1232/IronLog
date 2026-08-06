---
description: Reviewer → Builder → QA-loop med selvverifikation. Brug: /ux-flow [opgave]
---

Kør dette workflow for opgaven: $ARGUMENTS

Roller:

- "reviewer": eneste agent der må åbne docs/screenshots/. Skriver HANDOFF til docs/handoff.md.
- "builder": arbejder ud fra docs/handoff.md + verbal feedback. Må ikke læse docs/screenshots/.
- "qa": læser diff + kode + før/efter-screenshots. Skriver aldrig kode.

Selvverifikations-regler (gælder HELE workflowet):

1. Efter hvert IMPLEMENT skal builder bekræfte med "Gemt i: <filsti>".
   Mangler bekræftelsen, kræver orchestratoren den, FØR næste trin køres.
2. Reviewer og qa læser altid koden FRA DISK – aldrig fra chat-historik.
3. Reviewer afslutter hver runde med en NUMMERERET liste af resterende
   forskelle (genbrug ID-loggen). Tom liste = færdig.
4. Orchestrator rapporterer mellem runder: "Runde X/3 – N forskelle tilbage".

Trin 1 – ANALYSE: Bed brugeren angive sti(er) på før-screenshot(s) i
docs/screenshots/, hvis ikke allerede angivet. Task "reviewer": ANALYSÉR
de angivne screenshots, skriv HANDOFF til docs/handoff.md.
Trin 2 – PLAN: Task "builder": læs handoff + kodebase, returnér PLAN. STOP og vent på "Godkendt".
Trin 3 – IMPLEMENT: Task "builder": implementér med "Gemt i:"-bekræftelse.
Trin 4 – QA: Task "qa": QA på diff + før/efter-screenshots.
Trin 5 – LOOP (maks. 3 runder): Bed brugeren tage og gemme efter-
screenshot(s) i docs/screenshots/ iht. navnekonventionen
(<skærm>-<state>-efter-<fase>.png), FØR reviewer kører REVIEW.
Task "reviewer": REVIEW på nyt efter-screenshot → nummereret
forskelsliste. Ikke-tom liste: Task "builder": FIX → tilbage til trin 4.

Afslut med opsummering: ændrede filer, åbne ID'er, næste handling.
