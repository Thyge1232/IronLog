# owner_decisions — postsessionsheet-metrics

## [2026-08-14] PR-06 — backup-alderslinjen: hvad ejeren valgte, og hvad jeg valgte

**Ejerens, besvaret før der blev skrevet kode:**

| Spørgsmål | Svar |
| --- | --- |
| Tærskel | Dage siden sidste backup |
| Trin eller ét niveau | Trin, med farveskala |
| Placering | På post-session-arket, ved knapperne |
| Handling | **Kun tekst.** Valgfri, kræver intet, må ignoreres |
| Navn | Skal tydeligt adskilles fra `EXPORT CSV` |

**Mine, inden for ejerens:**

- **Grænserne 14 / 30 / 90 dage.** Ikke udledt af noget — valgt som rimelige. Ejeren sagde "trin",
  ikke hvilke. Tre konstanter i `WorkoutSessionComponents.kt` hvis de skal flyttes.
- **Skjult under 14 dage.** Ejeren bad ikke om at skjule den. Regel 26: "Last backup 2 days ago"
  efter hver eneste session er en linje der ville overleve at blive slettet. **Vil du hellere se
  den altid, er det ét `if` der udgår.**
- **Over knapperne, ikke ved siden af.** Ejeren sagde "beside the button". Der er ikke plads —
  begge knapper har `weight(1f)`. Forelagt i PLANen og ikke afvist, men det er ikke det der blev
  bedt om, og det skal stå her frem for at blive antaget.
- **`SignalRole.WARNING`/`DANGER` frem for nye tokens.** Samme fravalg som BLD-09: en ny farve for
  én linje er en ny token at vedligeholde.

**Konsekvens:** bundbjælken bliver højere fra dag 14. Ikke målt på enheden.

**Status:** `[LUKKET 2026-08-17 — ratificeret ved brug]` for de fire nederste. De fem i tabellen er
ejerens egne. PR-06 blev skibet 2026-08-14 og har kørt uimodsagt siden; se oprydningsnoten
nederst. Det ene forbehold der IKKE er ratificeret, er målingen: *"bundbjælken bliver højere fra
dag 14. Ikke målt på enheden."* Den står stadig umålt.

### [2026-08-14, senere samme dag] Ejeren omgjorde "kun tekst" — der kom en knap

**Hvad der skete:** linjen blev installeret på telefonen med et sat tidsstempel på 20 dage, og
ejerens første reaktion på at se den var *"burde der ikke være en knap??"*. Det er CLAUDE.md
regel 17 i ren form — ejeren fandt symptomet på et skærmbillede, ikke i en spec.

**Ejerens valg: C.** Tekst til venstre, kompakt `BACK UP` til højre, på linjens egen række.
Fravalgt: (A) at gøre selve tekstlinjen trykbar — et trykmål uden affordance og uden navn, hvilket
er præcis det `program-list` LST-03 blev åbnet som et *fund*; (B) en tredje knap i knapperækken,
som ville gøre bundbjælken til tre ligeværdige valg og tage vægt fra `DONE`.

**Hvorfor jeg burde have foreslået den fra start:** produktreviewets eget PR-05 siger at "en dom
uden en handling er halv støtte". Jeg skrev den sætning og byggede så en linje der siger at noget
er forældet uden at tilbyde vejen. At ejeren måtte se den på en skærm for at fange det, er
omkostningen ved at have taget "kun tekst" som en færdig spec frem for som en hypotese.

**Andet argument, som først blev tydeligt på skærmen:** `EXPORT CSV` står 12dp under og ligner en
backup uden at være det. En navngiven `BACK UP` gør forskellen frem for at overlade den til
ordvalget.

**Teknisk:** `TextButton`, ikke en af `IronLogButtons`-varianterne — handlingen skal være
underordnet begge knapper nedenunder. Labelen er `TextBlue`, ikke `primary`: 11sp får ingen
large-text-undtagelse, og `primary` måler ~4,4:1 på disse grunde. Målt: **8,72:1 lyst / 9,65:1
mørkt**. Navigationen var billigere end frygtet — `Screen.Backup` er en søskende-destination i
samme NavHost, så det er én parameter gennem `WorkoutCalendarScreen` og én linje i NavHost'en.

**Konsekvens:** knappen findes kun når linjen gør, altså fra dag 14. Under 14 dage er footeren
uændret.

Beslutninger truffet af builderen som ejeren ikke har sagt ja til. Alt herunder kan rulles
tilbage, og prisen står ved hver enkelt.

---

## Spurgt og besvaret 2026-08-13 — ikke mine

Til protokols, så en senere runde ikke tror de var mine at tage:

| ID | Spurgt | Ejerens svar |
| --- | --- | --- |
| PSM-07 | Skal KPI-tallene have flugten i stedet for labels? | **Tallene skal flugte.** LX26's jævne slækfordeling amenderet |
| PSM-09 | "RPE Match" efter flertallet, alle fire i versaler, eller lad stå? | **"RPE Match"** — den ene retter sig efter de tre |
| PSM-10 | Sig valgfriheden én gang for arket, kun på feltet, eller lad stå? | **Én gang for hele arket** |

**Åbent efter PSM-07:** den nederste fliserække kommer ikke i flugt af rettelsen — den går
målt fra 12,7dp til afledt ~20dp, fordi RPE-flisen har en statusrække over sit tal som
Block PRs ikke har. At lukke den kræver at "On plan" flytter ned under tallet, hvilket vender
dom-før-evidens. Spørgsmålet er ikke stillet, og rettelsen ikke lavet.

---

## PSM-02 — et tryk på en skala kan nu fortrydes

**Truffet af:** builder, runde 1. **Ikke spurgt.**

Et genklik på den valgte celle sætter skalaen tilbage til ubesvaret. Før kunne `null` — "ikke
rapporteret" — forlades, men aldrig nås igen.

**Hvorfor jeg tog den selv:** koden bar allerede beslutningen. Kommentaren ved
`WorkoutSessionComponents.kt:2304` findes udelukkende for at holde urørte skalaer på `null`, så
wellness-trends ikke forurenes af syntetiske observationer, og hele persist-kæden er
`Int?/Int?/Float?` hele vejen til DB-kolonnerne. Den beskyttelse var uopnåelig efter det første
tryk. Jeg gjorde den nåelig; jeg indførte den ikke.

**Prisen, sagt højt:** en løfter der trykker to gange på det samme tal — af vane, eller for at
bekræfte — rydder nu sit svar i stedet for at bekræfte det. Det er den reelle risiko ved
ændringen, og den er ikke hypotetisk med kridt på fingrene. Der er ingen visuel forskel mellem
"jeg har ikke svaret endnu" og "jeg kom til at rydde mit svar".

**Alternativet jeg fravalgte:** en separat ryd-knap pr. skala. Tre knapper mere på et ark der
skal læses på under to sekunder, for en handling der bruges sjældent.

**At forkaste:** ét argument fra `(T?) -> Unit` tilbage til `(T) -> Unit` og
`onValueChange(if (selectedValue == option) null else option)` tilbage til
`onValueChange(option)`. Ingen andre kaldsteder end de tre på dette ark.

---

## PSM-01 — et nyt token i designsystemet

**Truffet af:** builder, runde 1.

`SelectionBlueOnTint` (blue-800 lys / blue-200 mørk) tilføjet i `Theme.kt` ved siden af de fire
`Signal*OnTint`-par, og brugt ét sted.

**Hvorfor det ikke bare var en farverettelse:** den korrekte M3-rettelse er `onPrimaryContainer`,
som er rollen for indhold på `primaryContainer`. Den måler 5,49:1 i lys — over WCAG's 4,5:1,
under domænets 7:1. At hæve den til blue-800 ville have løst det på rollen frem for med et nyt
symbol, men `onPrimaryContainer` bruges omkring 30 steder: nav-scaffold, chips, ProgramBuilder,
ExerciseLibrary, IronLogRows, QuickExercisePicker. Alle ville blive mørkere i lyst tema, og
ingen af dem er målt i denne runde.

**Prisen:** designsystemet har ét token mere, og der er nu to blå "on"-farver hvis forskel man
skal kende. Hvis du hellere vil rette `onPrimaryContainer` i det lyse skema og lade det slå
igennem overalt, er det en egen runde med egne målinger — og så kan dette token slettes igen.

---

## PSM-04 — kraftigere kant end kravet lyder på

**Truffet af:** builder, runde 1.

Kravet er 3:1 for ikke-tekst. `ControlBorder` giver 7,56:1 lys og 6,86:1 mørk — mere end dobbelt
op.

**Hvorfor:** kanten er det eneste der siger at der er fem separate mål i kontrollen. Det valgte
fyld bidrager 1,22:1 og kan ikke bære det.

**Prisen:** kontrollen ser hårdere ud end før, og bodyweight-feltet lige under bruger stadig
`outlineVariant`. De to har nu synligt forskellig kantvægt på samme ark. Enten skal feltet følge
med, eller også skal kontrollen dæmpes til noget mellem 3:1 og 7:1 — begge dele er dine.

---

## [2026-08-17] - Oprydning i `[AUTO-BESLUTTET]`-køen

**Konflikt/Tvetydighed:** Konventionen var "byggeren beslutter, ejeren kan omgøre billigt".
Første halvdel virkede. Anden halvdel skete aldrig: **22 poster** stod som
`Kræver ejer-review` på tværs af fire filer, den ældste fem dage gammel. En markering der aldrig
behandles, er reelt en beslutning uden gennemsyn — og køen gjorde det umuligt at se, hvilke af
dem der stadig betød noget.

**Ejerens valg (2026-08-17):** luk de trivielle samlet, så kun de poster der stadig ændrer
noget, kommer til gennemsyn. 15 lukket, 6 tilbage.

**De to lukkegrunde, og forskellen mellem dem:**

- **`ratificeret ved brug`** — kosmetiske valg der er skibet og har kørt uimodsagt i tre til fem
  dage på ejerens egen telefon. Alpha-værdier, labelbredder, `"Vol"` → `"Tonnage"`, at ordet
  "session" forsvandt fra én overskrift, en ujævn tilerække. Ejeren har set skærmene dagligt.
  **Det er en ratifikation, ikke en forældelse:** vises et af dem at være forkert, genåbnes
  posten frem for at der skrives en ny.
- **`teknisk, ingen UX-konsekvens`** — poster hvis egen konsekvenslinje siger "ingen på UX".
  De havde aldrig noget at gennemse; markeringen var for forsigtig fra starten.

**Hvad der IKKE blev lukket, og hvorfor det er de rigtige seks:** hver af dem ændrer stadig hvad
appen fortæller løfteren — `#A1`, `#PR-07`, `#PR-03`s gate, og `#PR-04`s kategorier, ordlyd og
placering. Dertil `#L-SWP-01` om hvor `lastPerformanceLabel` endte.

**Ét fund kom ud af selve triagen, og det er grunden til at den var værd at lave.**
`#A1` begrundede 2026-08-12, at Form Gaps to niveauer må dele kulør, med at de allerede er
skelnet **tre** steder — heraf "Form Gap-grafens 3 %- og 7 %-linjer umiddelbart nedenunder".
**FGC-01 fjernede den graf 2026-08-14.** Benet findes ikke længere, og ingen bemærkede det, heller
ikke i FGC-01's egen handoff, som ellers gennemgik hvad der falder med grafen. A1's egen
konsekvenslinje forudså tilfældet præcist — *"en løfter der kigger på tilen ALENE, uden grafen og
uden stripen"* — og det er nu standardtilfældet frem for undtagelsen.

Det er SWP-01's fejlform flyttet fra kode til begrundelser: **en beslutning truffet på en præmis,
der siden holdt op med at være sand.** Værd at kigge efter, næste gang noget fjernes: hvilke
beslutninger hvilede på det?

**Konsekvens:** Køen kan bruges igen. Bliver den lang næste gang, er det signalet om at
gennemsynet er sakket bagud — ikke om at der er truffet for mange beslutninger.
