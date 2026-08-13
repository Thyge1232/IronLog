# implementation_log — postsessionsheet-metrics

## Runde 1 — syv af ti ID'er plus tre noter

Bygget mod `handoffs/postsessionsheet-metrics-handoff.md` v1.

**Build:** `./gradlew assembleDebug` PASS. `./gradlew testDebugUnitTest` PASS — **684 tests, 0
fejl**, talt i `app/build/test-results/testDebugUnitTest/*.xml`. Det er præcis
`docs/baseline.md`'s seneste linje (684, sammenfletningen 2026-08-13). Ingen tests tilføjet,
ingen brudt.

### Verificeret på enheden 21:29-21:30 — se `review-evidence.md`

Ejeren startede en session, afsluttede den og fotograferede alle otte tilstande. Syv af ti
ID'er er nu målt i pixels på den kørende app, ikke kun på tokens:

**PSM-01 lys 4,24 → 7,18:1. PSM-01 mørk 3,13 → 8,15:1.** PSM-04 2,53 → 7,54:1 og 2,26 →
6,80:1. PSM-08 5,17 → 8,98:1 og 4,73 → 9,56:1. PSM-07's øverste række 17,1dp → **0dp**.
PSM-09 og PSM-10 bekræftet ved øjet. Rapporten i mørkt tema er set for første gang og har
ingen tekst under 4,5:1.

**PSM-02, PSM-03 og PSM-05 er stadig ubeviste.** PSM-02 kan ikke enhedstestes — logikken er én
linje inde i en composable, og en Compose-UI-test ville kræve `connectedAndroidTest`, som ikke
må køres mod ejerens telefon (CLAUDE.md regel 3b) — og det tomme ark der findes, er
åbningstilstanden, ikke en ryddet tilstand. Den koster ét billede at lukke.

**Første forsøg blev afbrudt fordi den kørende app ikke var denne build.** Noget skrev oven i
installationen to minutter efter den; se `review-evidence.md` for beviset. Linjen
`All optional — a blank scale is saved as no reading.` fungerer som build-signatur på arket.

---

### PSM-01 — det valgte tal (BLOCKER)

Målt før: `primary` på `primaryContainer` = **4,24:1 lys, 3,13:1 mørk**. Mørk falder under AA.

`Theme.kt` manglede ét par i den blok der ellers findes netop til dette. Kommentaren ved
`SignalGreenOnTintLight` beskriver problemet ordret: rå signalfarve på sin egen tint fejler,
fordi forgrund og baggrund deler kulør. Fire signalroller fik deres on-tint-par dengang; den
blå markering fik aldrig sit. Tilføjet `SelectionBlueOnTint`:

| | Farve | Målt på fyldet |
| --- | --- | --- |
| Lys | blue-800 `#1E40AF` | **7,15:1** på `#DBEAFE` |
| Mørk | blue-200 `#BFDBFE` | **8,10:1** på `#1E3A5F` |

Begge rydder domænets 7:1, ikke bare WCAG's 4,5:1.

**Mørk følger ikke 400-reglen fra de fire andre.** De gælder 12 %-tints; `primaryContainer` i
mørkt tema er en massiv marineblå flade, ikke en tint, og blue-400 lander omkring 4:1 på den.
Det står i kommentaren ved tokenet.

**Hvad jeg ikke gjorde:** rettede `onPrimaryContainer` i det lyse skema. Det ville have været
den mest korrekte M3-rettelse — rollen findes præcis til dette, og den måler 5,49:1, altså
under 7:1. Men den bruges omkring 30 steder: nav-scaffold, chips, ProgramBuilder,
ExerciseLibrary, IronLogRows. Det er en egen runde med sine egne målinger, ikke et sidegevinst
i denne. Tilføjet i stedet et symbol med præcis ét kaldsted.

### PSM-02 — et tryk kunne ikke fortrydes (HIGH)

`onValueChange` er nu `(T?) -> Unit`, og en celle der allerede er valgt, sender `null` tilbage.
De tre kaldsteder tager imod uden ændring: `sleep`, `stress` og `rpe` er allerede `Int?`,
`Int?` og `Float?`, fordi #1-kommentaren fra en tidligere runde gjorde dem nullable netop for
at holde urørte skalaer ude af wellness-trenden. Den beskyttelse var uopnåelig efter første
tryk. **Ejerens at forkaste — se `owner_decisions.md`.**

### PSM-03 — ingen selection-semantik (HIGH)

`Modifier.clickable` → `Modifier.selectable(selected, role = Role.RadioButton)`, og hele
skalaen — begge bånd — pakket i `selectableGroup()`. Sektionslabelen markeret som `heading()`.

Gruppen spænder bevidst over begge bånd: halvtrinnene er flere værdier på samme skala, ikke en
anden kontrol, og en skærmlæser har ingen anden måde at få at vide at 8 og 8.5 udelukker
hinanden.

**Acceptkriteriet er ikke leveret ordret.** Handoffen skrev "Sleep Quality, 4 af 5, valgt". Jeg
har ikke lagt skalaens navn i hver celles `contentDescription` — det ville få TalkBack til at
sige "Sleep Quality" fjorten gange pr. ark. `heading()` løser samme problem billigere: man
navigerer på overskrift til skalaen og swiper så ind i dens muligheder. **Kan ikke lukkes uden
TalkBack tændt.**

### PSM-04 — cellekanter under grænsen (MEDIUM)

`outlineVariant` (2,53:1 / 2,26:1) → `ControlBorder` (**7,56:1 lys, 6,86:1 mørk**). Det er
tokenet hvis egen kommentar siger det findes til kontrolkanter, og `AiExportScreen` bruger det
allerede to steder.

Kraftigere end de 3:1 kravet lyder på. Det er med vilje: kanten er det eneste der siger at der
er fem separate mål, fordi det valgte fyld bidrager 1,22:1.

**Bemærk:** bodyweight-feltet ved siden af bruger stadig `outlineVariant`, så kontrollen og
feltet har nu forskellig kantvægt på samme ark. Feltet er ét mål med en label, ikke fem —
uden for denne runde, men det er en synlig forskel og skal nævnes frem for at opdages.

### PSM-05 — advarslen var sat som annotation (MEDIUM)

"N sets still incomplete" gik fra `labelMedium` i `onSurfaceVariant` — samme farve som "Poor"
og "Great", svagere end sektionslabelen over — til en WARNING-tonet Surface med
advarselsikon og `SignalAmberOnTint`: **6,46:1 lys, 8,44:1 mørk**, samme parring som den
kritiske skalacelle. Ikonet bærer meningen ved siden af ordene, så den aldrig hviler på farve
alene (S10).

**Ikke fotograferet, og kan ikke blive det** uden at efterlade ulogede sæt i ejerens data.

### PSM-06 — kort som overskrift over ingenting (MEDIUM)

`if (summary.totalCompletedSets == 0) { }` — en tom then-gren — lå *efter* at kortet havde
skrevet sin overskrift. `else if`-grenen krævede dertil både `heroName` og `heroDelta`, hvilket
er en anden vej til samme hovedløse kort: en allerførste session har ingen tidligere bedste at
blive målt mod.

Kortet afgøres nu før det åbnes. `isNonTestingPhase`, `heroName` og `heroDelta` er hejst ud, og
`IndustrialSectionCard` renderes kun når der er en sammenligning.

To ting det trak med sig:

- `primaryTitle` læste `activePeriodization.blockType` uden `?.` og hvilede på et smart cast fra
  `isNonTestingPhase`. Da `isNonTestingPhase` forlod lambdaen, forlod castet den også. Nu
  udledes `blockName` med `?.` og indgår i betingelsen — samme streng, ingen cast.
- `hero` og `delta` er non-null kopier taget i vagten. Et smart cast overlever ikke krydset ind
  i `IndustrialSectionCard`s lambda, som ikke er inline.

### PSM-08 — sektionslabelens farve (LOW)

`colorScheme.primary` (5,17:1 / 4,73:1) → `TextBlue` (**8,72:1 / 9,65:1**). Rapportskærmen
udskiftede præcis denne farve to gange, i H2-#4 og igen i P15; arket beholdt den begge gange.

### PSM-N1 — `navigationBarsPadding()` på arkets scrollende Column

Målt 23,6dp fri under CANCEL i ejerens billede, så intet klipper i dag. Tilføjet alligevel:
`PlannedVolumeSheet` klippede under navigationslinjen fra præcis denne konstruktion i sidste
runde, og `CustomProgressionBottomSheet.kt:386` har den.

### PSM-N2 — cellekroppen var duplikeret

De to bånd havde hver sin kopi under kommentaren "keep the two blocks in sync on any styling
change". Fire af denne rundes rettelser lander inde i den kopi. Udtrukket til
`SegmentedGridCell`, så der er ét sted at ændre.

`ControlBorder` læses i én lokal `val` før `drawBehind`, fordi det er en `@Composable` getter og
draw-lambdaen ikke er et composable scope.

### PSM-N3 — en begrundelse der var forkert

Kommentaren ved ADVANCE-knappen påberåbte sig WCAG's store-tekst-tier og et 3:1-gulv for
`titleMedium`. Temaets `titleMedium` er 16sp, ikke M3's 22, og undtagelsen begynder ved 18,66sp
i fed. Labelen skal rydde 4,5:1 og måler 5,17:1 / 4,73:1 — den består på det strenge gulv, så
der er intet fund. Men den gamle begrundelse ville have givet lov til 3:1 næste gang nogen
læste den. Kun kommentaren er ændret.

---

---

## De tre sidste — spurgt og besvaret 2026-08-13

Ejeren svarede på alle tre. Bygget bagefter; build og tests igen grønne, **684 tests, 0 fejl**.

### PSM-07 — tallene fik flugten (ejerens valg: "Tallene skal flugte")

LX26's `Spacer(weight(1f))` **over** værdiblokken er fjernet. Slækket falder nu udelukkende
under den, så begge fliser lægger label + 8dp + tal, og tallene deler grundlinje. Labels
beholder deres flugt — de var i forvejen pinnet til toppen, så LX26 mister kun den halvdel af
sin begrundelse der handlede om at fordele slæk jævnt.

**Den nederste række kommer ikke med, og det målte jeg før jeg rettede noget.** Isoleret på
ejerens billede: `4` står y 1127-1166, `-0.1` står y 1160-1201 — **12,7dp fra hinanden, i
modsat retning af den øverste række.** Retningen er hele pointen: i øverste række har den høje
flise (Volume) sit ekstra indhold *under* tallet, i nederste har den høje flise (RPE) en
statusrække *over* det. Samme regel flytter derfor det korte tals position op i begge rækker —
hvilket lukker den øverste og åbner den nederste.

Afledt dengang, **målt nu**: nederste række gik fra 12,0dp til **24,4dp** (`±0.0` y 1211-1252
mod `3` y 1144-1184 på `…-rapport-lys-top-efter-runde1.jpg`). Mit skøn på ~20dp var for
optimistisk — prisen er en fordobling, ikke halvanden gang. Øverste række gik til 0dp.

At lukke den nederste kræver at "On plan" flytter ned under tallet, og det vender en bevidst
læserækkefølge — dom først, så evidens. **Ikke min at vende. Det er et nyt spørgsmål til dig,
ikke en del af PSM-07.**

### PSM-09 — "RPE Match" (ejerens valg: flertallet)

`RpeStatusKpiBlock`s hårdkodede "RPE MATCH" → "RPE Match". Samme style, vægt og letterSpacing
som før; kun versalerne. De tre andre fliser er urørte.

### PSM-10 — sagt én gang for hele arket (ejerens valg)

Ny linje under "Feeds recovery trends and RPE suggestions.":

> All optional — a blank scale is saved as no reading.

`bodySmall` i `onSurfaceVariant`, altså ét trin under beskrivelsen over den, så den læses som
fodnote og ikke som en fjerde overskrift. Ordlyden låner #1-kommentarens eget sprog: et blankt
felt er en aflæsning der ikke blev taget, ikke et nul.

Bodyweight-feltets `placeholder = "Optional"` er urørt. Den er nu redundant i den tilstand hvor
feltet har fokus, men den skader ikke, og at fjerne den ville ikke ændre noget i hviletilstand
— som var hele fundet.
