# WORKFLOW – UX-pipeline for træningsappen

## Roller

- reviewer (UX-auditor): ENESTE agent der må åbne docs/screenshots/.
  Diagnostiserer og specificerer – skriver ALDRIG kode.
  Skriver HANDOFF til docs/handoff.md OG evidenskravene til
  docs/review-evidence.md.
- builder (implementeringsagent): arbejder "blindt" ud fra docs/handoff.md
  og verbal feedback. Må IKKE læse docs/screenshots/. Må IKKE skrive
  docs/review-evidence.md. Skriver kode og bekræfter altid med
  "Gemt i: <filsti>".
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
- docs/review-evidence.md = hvilke screenshots der kræves efter
  implementering. **Reviewer ejer filen.** Builder må læse den, aldrig
  skrive den – en implementeringsagent der definerer sit eget acceptbevis
  er ikke et kontrolled.
- docs/baseline.md = antal unit-tests og andre tal agenter skal kunne slå
  op frem for at huske. Opdateres af den agent der ændrer tallet.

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

## Disk er den eneste hukommelse

Hver agent starter uden samtalens kontekst. Alt der kun er sagt, findes
ikke.

- **Intet parkeres mundtligt.** Et ID, en udsættelse, en afgørelse eller en
  ændret prioritet skrives til docs/handoff.md i samme tur den træffes.
  Et parkeret ID uden disk-spor eksisterer ikke for den næste agent.
- **Tal slås op, ikke huskes.** Test-baselines og lignende læses fra
  docs/baseline.md eller tælles i kilden. En agent der får et tal udleveret
  i sin prompt skal verificere det og sige til hvis det er forældet.

## Målinger

- En påstand om kontrast, afstand eller størrelse er kun gyldig hvis den er
  MÅLT – mod design-tokens i koden eller i pixels på et screenshot.
- Skrives et HANDOFF uden adgang til kode, markeres hver måleafhængig
  påstand `[UMÅLT]`. Builder må afvise et `[UMÅLT]` ID med sin egen måling,
  og reviewer skal da rette specen frem for at forsvare den.
- Squint-test måles som arealmiddel over elementets fodaftryk, aldrig som
  et enkelt punkt. Et punkt rammer let en tekst i det ene element og en
  flade i det andet.
- Kontrast-AC'er på skærme med både lyst og mørkt tema verificeres i
  BEGGE. Fejl der kun findes i ét tema er set flere gange.

## Evidens

- Reviewer angiver i docs/review-evidence.md de EKSAKTE filnavne der kræves,
  efter navnekonventionen ovenfor.
- Orchestrator tjekker at hver fil findes FØR qa køres. Mangler en, hentes
  den først – en runde der lukker med CANNOT VERIFY er ikke lukket.
- Et acceptkriterium der kræver flere ankre eller tilstande kræver ét
  screenshot per anker. Ét billede har gentagne gange skjult netop det
  symptom kriteriet var skrevet for at fange.
