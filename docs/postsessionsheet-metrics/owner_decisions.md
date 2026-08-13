# owner_decisions — postsessionsheet-metrics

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
