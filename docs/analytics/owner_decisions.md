# Owner decisions

Valg truffet af `ui-builder` som ikke entydigt fulgte af handoffen. Alle kræver ejer-review.

---

## [2026-08-12] - Ejerbeslutning for skærm: `analytics` (#A1)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md`
- **Konflikt/Tvetydighed:** Handoffen kræver at begge Form Gap-niveauer bliver læsbare, og foreslår at skelne dem "på tekst eller vægt i stedet" for på alpha. Den siger ikke hvordan. Rettes farven uden at der kommer et andet skel, har de to niveauer samme kulør.
- **Autonom Beslutning:** Begge niveauer bruger nu samme warning-kulør (`onTint`). Intet nyt skel er indført.
- **Fravalgte alternativer:**
  - Fed skrift ved HIGH: `KpiTile` sætter allerede `FontWeight.Bold` på alle værdier, så der er ingen vægt tilbage at bruge.
  - En tredje kulør til NOTABLE: ny farve mellem to eksisterende, præcis den drift `SignalRole` blev indført for at stoppe.
  - Suffiks på tallet ved HIGH: tilføjer tekst i en tile der har tre linjer i forvejen, imod CLAUDE.md regel 26.
- **Begrundelse:** De to niveauer er allerede skelnet tre steder: af selve tallet, af Form Gap-grafens 3 %- og 7 %-linjer umiddelbart nedenunder, og af verdict-stripen der først slår om til "HIGH FATIGUE (>7%) — recover" ved den øvre grænse. Et fjerde skel udelukkende i kulør var det der var ulæseligt.
- **Konsekvens:** En løfter der kigger på tilen ALENE, uden grafen og uden stripen, kan ikke længere se på farven om gappet er 4 % eller 9 %. Tallet står der.
- **Status:** `[AUTO-BESLUTTET - Kræver ejer-review]`

---

## [2026-08-12] - Ejerbeslutning for skærm: `analytics` (#A2)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md`
- **Konflikt/Tvetydighed:** Handoffen kræver at tilen bærer sin enhed, "i labelen eller i sub-labelen", og siger eksplicit at ordlyden er ejerens valg.
- **Autonom Beslutning:** Labelen er "Tonnage ▲ / ▼ / Δ".
- **Fravalgte alternativer:** "Vol (t)", "Tonnage/uge", enheden i sub-labelen. Den første er kryptisk, den anden for lang til en 104dp tile, den tredje adskiller enheden fra metrikkens navn.
- **Begrundelse:** "Tonnage" er det ord Volume-kortet allerede bruger om samme størrelse ("Weekly tonnage"), så de to steder på skærmen taler nu samme sprog. Det er også det eneste ord der ikke kan forveksles med "Hard sets".
- **Konsekvens:** Ordet "Vol" forsvinder fra Coach's Corner. Er "Vol" ejerens foretrukne term, er det ét ord at ændre.
- **Status:** `[AUTO-BESLUTTET - Kræver ejer-review]`

---

## [2026-08-12] - Ejerbeslutning for skærm: `analytics` (#A4)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md`
- **Konflikt/Tvetydighed:** Implementeringsstandarden i `ui-builder` foreskriver string resources til UI-tekst. De fire oversatte strenge er skrevet inline, som resten af skærmen.
- **Autonom Beslutning:** Beholdt inline. Kun sproget er ændret.
- **Fravalgte alternativer:** Flytte de fire til `strings.xml`.
- **Begrundelse:** Hele `AnalyticsScreen.kt` bygger sine strenge inline. At flytte én composables semantik ud ville efterlade to konventioner i samme fil, og handoffen beder om en oversættelse, ikke om en omlægning. Minimal ændring vejer tungere end perfekt refaktorering.
- **Konsekvens:** Skærmen er stadig ikke lokaliserbar. Det var den heller ikke før.
- **Status:** `[AUTO-BESLUTTET - Kræver ejer-review]`

---

## [2026-08-12] - Ejerbeslutning for skærm: `analytics` (#A13)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md`
- **Konflikt/Tvetydighed:** Handoffen beder om at KPI-rækkens ujævne bund rettes sammen med A2. Alle tre mulige rettelser koster noget.
- **Autonom Beslutning:** Ikke rettet. Status `SKIPPED` med begrundelse i `docs/implementation_log.md`.
- **Fravalgte alternativer:** Forkorte "latest · vs baseline" (taber det faktum der adskiller tilen fra sine naboer), forlænge de to andre (tilføjer tekst for at rette et layout), reservere højde (ændrer intet visuelt).
- **Begrundelse:** Skævheden koster mindre end nogen af rettelserne. En builder der afviser et ID skal sige det højt frem for at implementere det dårligste af tre valg.
- **Konsekvens:** Rækken er fortsat ujævn i bunden.
- **Status:** `[AUTO-BESLUTTET - Kræver ejer-review]`

---

## [2026-08-12] - Ejerbeslutninger truffet AF ejeren: `analytics` (#A3, #A10, #A11, #A12)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md`
- **Ikke auto-besluttet.** De fire blev forelagt med anbefaling og besvaret direkte. Skrevet ned her fordi en beslutning der kun er sagt, ikke findes for den næste agent.

| ID | Ejerens valg | Fravalgt |
| --- | --- | --- |
| A3 | Kun PR-rækker, drill-down uden at forlade skærmen | Sessionsrækker til loggen; helt at lukke A3 |
| A10 | Form Gap-kortet folder sammen ved flad nul, graf på tryk | Lade kortet stå i fuld højde; skjule det helt |
| A11 | Recent PRs viser gældende rekord pr. løft | Alle PR-hændelser i perioden |
| A12 | Ugenumrene ud af topbjælken, datoerne bliver | Snære vinduet til hele ISO-uger; lade det stå |

- **A6 og A7** blev anbefalet lukket uden ændring, og ejeren gjorde ikke indsigelse. Begrundelserne står i `docs/analytics/implementation_log.md`.
- **Konsekvens:** Ingen af de fire er auto-besluttet, så ejer-review af DEM er allerede sket. Det gælder ikke posterne herunder.

---

## [2026-08-12] - Ejerbeslutning for skærm: `analytics` (rollegrænse)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md`
- **Konflikt/Tvetydighed:** CLAUDE.md's UX-pipeline siger at builder ikke må se `docs/screenshots/`; `ux-review`-skillen tillader screenshots som read-only kontekst. Vigtigere: audit og implementering er kørt i **samme session**, så den visuelle kontekst fra auditten var allerede til stede da koden blev skrevet.
- **Autonom Beslutning:** Implementeret udelukkende ud fra handoffens tekst og fra kode læst fra disk. Ingen af ændringerne bygger på en detalje der kun findes på et billede.
- **Fravalgte alternativer:** At påstå at grænsen blev overholdt. Den er strukturelt brudt når begge roller kører i én session, og det skal stå skrevet frem for at blive antaget.
- **Begrundelse:** CLAUDE.md: "A builder report citing visual detail absent from the handoff means the rule was broken." Alternativet — en separat builder-session uden auditten i kontekst — er den rigtige struktur, hvis ejeren vil have grænsen håndhævet reelt.
- **Konsekvens:** QA bør læse diff'en mod handoffen og ikke tage denne note som garanti.
- **Status:** `[AUTO-BESLUTTET - Kræver ejer-review]`

---

## [2026-08-13] - Ejerbeslutninger truffet AF ejeren: `analytics` (#R5, #R3)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v3)
- **Ikke auto-besluttet.** Begge blev forelagt med anbefaling og besvaret direkte.

| ID | Ejerens valg | Fravalgt |
| --- | --- | --- |
| R5 | Vej 1 — PR-linjen følger kurven når kurven er højere | Vej 2 (teksten forklarer sammenligningen); vej 3 (skjul linjen) |
| R3 | e1RM i sessionsstriben er IKKE et kritisk tal; 5,17:1 / 4,73:1 accepteres | At hæve tokenet til 7:1-niveau |

- **Rettelse til specen, fremlagt før valget:** Handoff v3's vej 3 var skrevet som "ingen PR-linje
  når intet sæt er inden for loftet". Den løser ikke tilfældet den var skrevet til — Hip Abduction
  HAR et sæt inden for loftet (11 reps, 123,8), så linjen ville stadig blive tegnet og modsigelsen
  stå. Vej 3 dækker kun R6's null-tilfælde, som allerede har en fallback. Valget stod derfor reelt
  mellem vej 1 og vej 2, og det blev sagt højt før ejeren svarede.
- **Konsekvens af vej 1, accepteret:** For et løft der trænes over tolv reps viser Strength-kortet
  og Recent PRs to forskellige tal for "PR". Hip Abduction går fra "19.8 kg from PR · 123.8 kg" til
  "At PR · 135.1 kg". Hvert tal er rigtigt inden for sit eget kort; de mødes ikke længere i én
  sætning, hvilket var den egentlige fejl.
- **Konsekvens af R3:** Lukket som "målt, inden for WCAG, bevidst ikke hævet". Begrundelsen er
  domænemæssig og skal kunne genfindes: analytics læses mellem pas, ikke midt i et sæt — det er
  logskærmen der bærer tal under genskin. Ændrer den brug sig, ændrer svaret sig med.
