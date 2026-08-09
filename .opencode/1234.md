# WORKFLOW – UX-pipeline for træningsappen

## Roller

- reviewer (UX-auditor): ENESTE agent der må åbne docs/screenshots/.
  Diagnostiserer og specificerer – skriver ALDRIG kode.
  Skriver HANDOFF til docs/handoff.md.
- builder (implementeringsagent): arbejder "blindt" ud fra docs/handoff.md
  og verbal feedback. Må IKKE læse docs/screenshots/. Skriver kode og
  bekræfter altid med "Gemt i: <filsti>".
- qa (regressions-agent): læser diff + kode + før/efter-screenshots, og
  kører et reelt build mod koden hvor det er muligt (ikke kun statisk
  læsning). Skriver ALDRIG kode. Rapporterer kun; builder retter via
  FIX [id].

## Fil-konventioner

- docs/screenshots/<skærm>-<state>-foer.png og -efter-<fase>.png
- docs/handoff.md = autoritativ UX-spec, ALTID den nuværende/levende
  version (reviewer skriver, builder og qa læser)
- docs/handoff-history/handoff-v<n>.md = snapshot af tidligere
  handoff.md-versioner, taget af reviewer lige før hver overskrivning
  (n = løbenummer). Kun til audit/historik – ingen agent læser herfra
  som aktiv spec.
- docs/review-evidence.md = hvilke screenshots der kræves efter implementering

## Loop (maks. 3 runder)

1. reviewer: ANALYSÉR screenshot -> HANDOFF gemmes i docs/handoff.md
2. builder: PLAN -> BRUGEREN GODKENDER -> IMPLEMENT ("Gemt i:"-bekræftelse)
3. qa: QA på diff + før/efter-screenshots
4. reviewer: REVIEW på nyt efter-screenshot -> nummereret forskelsliste
5. Ikke-tom liste: builder FIX -> gentag fra trin 3. Tom liste = færdig.

## Selvverifikation (gælder altid)

- reviewer og qa læser kode FRA DISK – aldrig fra chat-historik.
- Ingen kode før brugerens eksplicitte godkendelse af PLAN.
- Orchestrator rapporterer mellem runder: "Runde X/3 – N forskelle tilbage".
