# HANDOFF — analytics · BTB-01: blokdommen flytter til Whole Body, og wellness-gaten sænkes

Skrevet 2026-08-17. Worktree `agents/block-to-body`, cuttet fra `ux/fase-1` @ `87c028b`.
Baseline: **771** tests.

**Husreglerne gælder:** [`docs/handoff-husregler.md`](../../handoff-husregler.md). Læs dem først.
De gentages ikke her — inklusive at `verifyDesign` nu er grøn og rækkefølge-uafhængig, hvilket
denne runde er den første der skal bruge.

---

## Baggrund — ejeren omgjorde en `[AUTO-BESLUTTET]`

PR-04 byggede linjen `Block: 4 of 6 lifts progressing, 1 flat, 1 down` ind i **Coach's Corner**,
markeret `[AUTO-BESLUTTET - Kræver ejer-review]`, fordi placeringen ændrer hvad appen siger.

Gennemsynet 2026-08-17 fandt fejlen, og ejerens spørgsmål var hele svaret:

> *"Hører denne linje ikke til Whole Body-fanen?"*

Jo. Skærmen har to faner, og de er delt efter præcis dette skel (`AnalyticsScreen.kt:234-237`):

| Fane | Indhold |
| --- | --- |
| `Exercise` | Alt scoped til den **valgte øvelse**. Coach's Corner bor her |
| `Body` ("Whole Body") | RPE adherence, frekvens, readiness, muskelbalance, seneste PR'er — alt **programbredt** |

Linjen er programbred og stod på øvelsesfanen. `Block:`-præfikset blev skrevet for at kompensere
for det, og **præfikset var symptomet**: scope-forvekslingen var bygget ind og lappet med et ord.

Bemærk at PR-04's builder allerede arbejdede uden om problemet — `AnalyticsScreen.kt:1976-1977`
placerer linjen uden for den tonede boks *"on purpose"*, for at den ikke skulle bære det valgte
løfts dom-kulør. Den kommentar bliver overflødig med denne runde.

---

## AC1 — linjen flytter til Whole Body

**Øverst på fanen, som sit eget kort**, før `RpeAdherenceCard` (`AnalyticsScreen.kt:487`).

Ejerens begrundelse: det er den bredeste dom på skærmen — den besvarer *"virker blokken"*, hvor
resten er enkelttal. Samme argument som at Coach's Corner åbner Exercise-fanen.

Fjern **helt** fra Coach's Corner: `blockOutcome`-parameteren (`:1868`), kaldet (`:424`),
render-blokken (`:1978-1981`) og kommentaren om den tonede boks. `CoachCornerCard` skal ikke længere
kende til blokdommen.

`uiState.blockOutcome` og hele beregningskæden i `AnalyticsViewModel` bliver — det er kun
visningsstedet der flytter. **Efterprøv at `loadInsights` stadig kører den**, uanset hvilken fane
der vises; fanerne er sider i én pager på ét `uiState`.

## AC2 — `Block:`-præfikset udgår

Teksten bliver `4 of 6 lifts progressing, 1 flat, 1 down`.

Kodebasen har taget beslutningen før, i samme fane (`AnalyticsScreen.kt:513-515`):

> *"Whole-Body Balance" var den tredje formulering af scope på én skærm. Kortets eget job er
> balancen mellem muskler; **fanen siger hvis krop**.*

Samme argument. På Whole Body er scope allerede sagt af fanen, og et `Block:` foran ville være
tredje gang.

Ændringen sker i `BlockOutcome.line()` (`domain/BlockOutcome.kt`), ikke på kaldstedet. Præfikset er
del af strengen, og `BlockOutcomeTest` asserterer den — **ret assertions, slet dem ikke.**

**De syv tegn præfikset frigiver, skal ikke bruges på ny tekst.** Budgettet får luft; det er
gevinsten.

## AC3 — budgettet skal måles på ny

`BlockOutcomeLineTest` måler i dag `LINE_BUDGET = 60` mod **Coach's Corners** bredde
(327dp = 393 − 2×16 ScreenPadding − 2×16 kortpadding − 2×1 ramme).

Det nye kort har sin egen bredde og sin egen padding. **Mål den frem for at antage at 327 holder**,
og opdatér `LINE_BUDGET` hvis den ændrer sig. Skriv den nye måling og hvordan du kom frem til den.

Den længste realistiske streng er formatterens værste tilfælde — tre tocifrede tal — ikke ejerens
eksempel.

## AC4 — kortet får en golden

**Det er første runde hvor det kan lade sig gøre.** GO-01 gjorde `verifyDesign` grøn og
rækkefølge-uafhængig 2026-08-17; tre runder før den endte med `[UMÅLT]` på spørgsmål et billede
ville have besvaret.

- Golden i begge temaer, som `RelativeStrengthCardScreenshotTest` gør det.
- **`LocalInspectionMode` er ikke nødvendig her** — den findes for Vico-diagrammer, og dette kort
  har intet diagram. Brug den ikke som vane; skriv i loggen at du tjekkede.
- Pin alt der ellers flytter sig. Kortet viser tal, ikke datoer, så det bør være stabilt — men
  efterprøv ved at køre testen to gange.
- **Åbn billedet og kig på det.** Det er hele pointen. Står linjen som en dom eller som en
  overskrift? Læses den som noget andet end kortene under? Skriv hvad du så, ikke at du kørte.

## AC5 — wellness-gaten sænkes fra fire til tre

**Ejerens valg 2026-08-17.** `WellnessSignal.MIN_ANSWERED_SESSIONS` (`domain/WellnessSignal.kt:49`)
går fra `4` til `3`. 50 %-betingelsen er uændret.

- `WellnessSignalTest:112` asserterer tallet direkte og skal følge med. `:33` bygger sit fixture ud
  fra konstanten og bør derfor ikke røres — **efterprøv det.**
- Tests der beviser at *3 besvarede sessioner er for få* måler nu det modsatte. **Ret dem til at
  måle den nye grænse fra begge sider — 2 er for få, 3 er nok — frem for at slette dem.**
- KDoc'en ved konstanten forklarer hvorfor fire; den skal forklare hvorfor tre. Skriv det som
  ejerens valg og ikke som et fund: tærsklen er ikke målt mod data, hverken før eller nu.

## AC6 — luk beslutningerne i loggen

Tre poster i `docs/analytics/owner_decisions.md` afgøres af denne runde. **Skriv ejerens svar ind
og luk dem**, med samme form som oprydningsnoten af 2026-08-17:

| Post | Ejerens svar 2026-08-17 |
| --- | --- |
| `#A1` | **Lad det stå.** Tallet er nok; verdict-stripen fanger stadig 7 %-enden. NOTABLE-grænsen vises ikke længere nogen steder, og det er accepteret |
| `#PR-04` kategorier | **Behold tre ord.** SLOWING tælles fortsat som "down" |
| `#PR-04` ordlyd og placering | **Omgjort.** Linjen flytter til Whole Body, præfikset udgår. Skriv at markeringen virkede efter hensigten — det er første gang køen fangede noget |

## AC7 — grønt

`./gradlew testDebugUnitTest`, `./gradlew assembleDebug` og `./gradlew verifyDesign`, hver for sig.
Tæl med `./gradlew printTestCount` og skriv tallet i `docs/baseline.md`.

**`verifyDesign` skal være grøn.** Er den ikke, er det denne runde — den var grøn ved cut.

---

## Fælder

1. **Flyt linjen, byg den ikke om.** `BlockOutcome.tally` og optællingsreglerne er uændrede.
   Kun præfikset og visningsstedet.
2. **Ingen deload-anbefaling.** Stående ejerregel: dommen konstaterer.
3. **Rør ikke Coach's Corners egen dom.** Dens ordlyd er testhåndhævet på 35/115 tegn.
4. **Runden bliver ikke bredere.** Whole Body-fanen har fem kort i forvejen; ret ikke på dem
   fordi du er der.
