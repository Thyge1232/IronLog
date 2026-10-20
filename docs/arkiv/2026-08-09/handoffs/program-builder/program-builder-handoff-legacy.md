<!-- version: 2 -->
<!-- v2: BLD-10's afgørelse + AC9; AC5 rettet fordi den var uopfyldelig som skrevet; BLD-11
     foreslået. Ingen v1-snapshot i handoffs/history/: denne skærmmappe er flad og har ingen
     handoffs/-struktur at lægge den i (se rapporten). -->


# HANDOFF — Program Builder

- **Screen name:** Program Builder
- **Slug:** program-builder
- **Evidens:**
  - `docs/program-builder/screenshots/program-builder-top-foer.png` + `window_dump-top.xml`
  - `docs/program-builder/screenshots/program-builder-bund-foer.png` + `window_dump-bund.xml`
  - `docs/program-builder/screenshots/program-builder-dag-udfoldet-foer.png` + `window_dump-dag-udfoldet.xml`
  - `docs/program-builder/screenshots/program-builder-dagmenu-foer.png`
- **Dato:** 2026-08-12, 21:40–21:45
- **Enhed:** 22101316G (ruby_eea), Android 14, 1080x2400, density 440 → 2,75 px/dp,
  font_scale 1,0, night mode: nej (light)
- **Program under audit:** "Upper/Lower Bench" (aktivt, 5 dage, 29 øvelser)

---

## 0. Input-status

| Felt | Værdi |
| --- | --- |
| Enheds-konfidens | Høj |
| ADB | OK |
| Screenshots | OK — tre tilstande: top, bund, dag udfoldet, plus dagmenuen |
| UI-dump | OK — tre dumps (43.668 / 41.253 / 68.724 bytes) |
| Offline-test | Nej — skærmen skriver kun til den lokale Room-database |
| Dark mode på enhed | Ikke fanget. Kontrast for dark er beregnet mod tokens |
| Numpad-tilstanden | **Ikke fanget.** Numpad'en åbnes ved at trykke en celle, og den lukkes med Done, som committer værdien. Et screenshot ville koste en skrivning i brugerens aktive program. Se State-gaps |
| Usikkerheder | TalkBack ikke kørt; a11y-påstande hviler på AccessibilityNodeInfo-træet. Skærmen blev efterladt som fundet (dag kollapset, tilbage til Analytics) |

---

## 1. Executive summary

**Score: 3 / 5.**

Kontrasten er ikke problemet her — alle målte par ligger over kravet med margin (tal 17,7:1,
kolonneoverskrifter 9,4:1 light / 6,0:1 dark, advarselsteksten 7,1:1 / 10,4:1). Problemet er
**hitbokse og navngivning**, og det ene fund er hårdt:

**BLD-01: de venstre 33% (129,6dp) af hver dagsrække er en usynlig drag-zone, der sluger
tryk — og dagens navn og "N Exercises" ligger inde i den.** Målt eksperiment på samme række,
samme y: tryk ved x=200px gør ingenting, tryk ved x=450px folder dagen ud. Årsagen er
`RowDragZone` (`IronLogRows.kt:89`), som tegnes oven på den klikbare Row. Det samme overlay
er harmløst på øvelsesrækkerne, fordi de ikke har et rækkeklik — men dagsrækken har.

Dernæst: **Delete Day navngiver aldrig sin dag** — hverken i menuen eller i
bekræftelsesdialogen — mens programlisten netop har løst det samme problem (P-01). To
6-øvelsers dage ser identiske ud i den dialog.

**Værste blocker:** BLD-01.

---

## 1b. Bindende constraint — kolonnebredder og skriftstørrelser er EJERENS

Fastsat af ejeren 2026-08-12, gælder hele denne skærm og alle runder på den:

> "Pas på med at rette kolonner og fontstørrelse, for det bliver hurtigt klemt.
> Dette er et owner decision."

**Ingen agent må ændre `SetsColWidthBase`, `RepsColWidthBase`, `KgColWidthBase`,
`RpeColWidthBase`, `TrailingMenuWidthBase`, `gridColumnWidths()`, øvelsesnavnets
vægtning i rækken, eller nogen type-token der bruges i gridet — uden et eksplicit ja
fra ejeren i `docs/program-builder/owner_decisions.md`.**

Marginen er reelt væk: rækken er 393dp, og navn (174dp) + fire celler + menu (212dp)
bruger 386dp af dem. Enhver dp taget ét sted kommer fra et andet sted i samme række.
PB6 dokumenterer allerede hvad det koster når det klemmer: ved font_scale 1,30 kunne
50dp Kg-kolonnen ikke holde "137.5", så tallet brød til "137." over "5" — og 137 er en
plausibel vægt. Et forkert tal er værre end et afkortet.

Det binder direkte **BLD-05**, og enhver anden rettelse må ikke løse sit problem ved at
tage bredde eller punktstørrelse. Hvis et fix kun kan lade sig gøre ved at flytte en
kolonne, så stop og spørg — lever resten af runden uden det.

---

## 2. Measured findings

### 2.1 Dagsrækkens døde zone (BLD-01)

| Målepunkt | Værdi |
| --- | --- |
| Rækkens klikbare bounds | [0,1606][1080,1804] = 393 × 72dp |
| `DragZoneFraction` | 0,33 → 356,4px = **129,6dp fra venstre kant** |
| Dagens titel "Upper 1 - Strength" | [44,1359][452,1413] → 76% af titlens bredde ligger i zonen |
| Undertitel "6 Exercises" | [44,1413][222,1453] → **100% i zonen** |
| Tryk ved x=200px (73dp), y=1706 | Ingen udfoldning (verificeret i dump: `Collapse`-markør uændret på Upper 1) |
| Tryk ved x=450px (164dp), same y | Udfolder "Lower 1 - Quads" (verificeret i dump) |

Samme tryk-metode i begge tilfælde, så forskellen er reel og ikke et adb-artefakt. Til
sammenligning virker et tryk på programlistens rækketitel ved x=256px — den række sender
ingen `dragHandleModifier` og har derfor ingen zone.

Diagnostisk detalje: dumpet siger `clickable="true"` på hele rækken, fordi semantics ikke
modellerer overlay'et. En TalkBack-bruger kan altså aktivere rækken hvor en seende bruger
ikke kan. Brug ikke dumpet til at afvise dette fund.

### 2.2 Hitbokse i gridet (BLD-05)

Målt på "Bench Press"-rækken, `window_dump-dag-udfoldet.xml`:

| Kolonne | Bounds | Bredde | Mellemrum til næste |
| --- | --- | --- | --- |
| Sets | [498,775][592,907] | 34dp | 0dp |
| Reps | [592,775][710,907] | 43dp | 0dp |
| Kg | [710,775][840,907] | 47dp | 0dp |
| RPE | [840,775][952,907] | 41dp | 0dp |
| ⋮ | [952,775][1080,907] | 47dp | — |

Alle fem er 48dp høje (OK) og alle fem er under 48dp brede med nul afstand imellem. Summen
er 212dp; øvelsesnavnet fylder 174dp; i alt 386 af rækkens 393dp. Fem 48dp-mål kræver 240dp
og kan ikke være der uden at flytte noget andet — se specifikationen.

### 2.3 Dagmenuen (BLD-02, BLD-07)

Målt på `program-builder-dagmenu-foer.png`:

| Målepunkt | Værdi |
| --- | --- |
| Menuens flade | x 560–971px = 149dp bred |
| Menuens fyldfarve | #F3F4F6 — **identisk med dagsbåndet nedenunder (1,00:1)** |
| Dækning | Dækker skillelinjen ved y=684 og hele "Lower 1 - Quads"-rækkens `+` og `⋮` |
| Punkternes afstand | Rename Day → Delete Day: 48dp anslag, ingen divider, ingen ekstra luft |
| Navngivning | Menuen har ingen overskrift med dagens navn |
| Bekræftelse | Dialogen findes ("Delete Day?" / "All exercises in this day will be removed.") men **nævner ikke dagen** |

Programlisten løste præcis dette sæt i P-01 (menuoverskrift + navn i dialogen), P-02 (24dp
mellem konstruktiv og destruktiv gruppe) og FIX-P02-A (dæmpning af det overlappede indhold).
Builderen har ingen af delene.

### 2.4 Dublerede kontrolnavne (BLD-04)

| `content-desc` | Antal på skærmen | Antal i programmet |
| --- | --- | --- |
| "More options" (dagshoved) | 5 | 5 |
| "More options" (øvelsesrække) | 6 pr. udfoldet dag | 29 |
| "Add exercise" | 5 | 5 |
| "Expand" / "Collapse" | 5 | 5 |

Ingen af dem bærer dagens eller øvelsens navn. Programlisten gør det modsatte:
"More options for Upper/Lower Bench", "Activate 5x5 Strength".

### 2.5 Kontrast (målt, `dynamicColor = false`)

| Par | Light | Dark | Krav | Status |
| --- | --- | --- | --- | --- |
| Gridtal Charcoal / surface | 17,74:1 | 15,81:1 | 4,5:1 (mål 7:1 ved genskin) | OK |
| Kolonneoverskrifter onSurfaceVariant / surfaceVariant | 9,37:1 | 5,96:1 | 4,5:1 | OK |
| "73 sets · 2 off" amber-800 / kort | 7,09:1 | 10,43:1 | 4,5:1 | OK |
| Dagsbånd surfaceVariant / øvelsesrække surface | 1,10:1 | 1,15:1 | — | Se BLD-09 |
| Divider DividerHairline / surface | 2,53:1 | 2,26:1 | 3:1 non-text | Bærer hele adskillelsen i BLD-09 |

**Ingen kontrast-action på denne skærm.** Tallene står her, så næste runde ikke måler dem igen.

### 2.6 Øvrige målte tal

| Element | Bounds | Størrelse |
| --- | --- | --- |
| `+` (tilføj øvelse) | [673,1340][805,1472] | 48 × 48dp hitboks, 32dp flade, 18dp glyph |
| `⋮` (dag) | [838,1340][970,1472] | 48 × 48dp |
| Chevron | [981,1379][1036,1434] | 20 × 20dp, **ikke selvstændigt klikbar** — den er indikator, rækken er målet |
| Rotation −/+ | [640,861][772,993] og [860,861][992,993] | 48 × 48dp, 32dp fra hinanden med værdien imellem |
| Program-navnefelt | [88,349][992,503] | 329 × 56dp |

---

## 3. Prioriteret action-tabel

| ID | Severity | Komponent | Problem | Specifikation | Success metric |
| --- | --- | --- | --- | --- | --- |
| BLD-01 | HIGH | `RowDragZone` / `IronLogGroupHeader` / `DayHeader` | Venstre 129,6dp af dagsrækken sluger tryk; titel og undertitel ligger i zonen | Drag-grebet må ikke dække rækkens eget klikmål. Enten et smalt, **synligt** greb, eller et greb der ikke overlapper etiketten | Tryk ved x=44px og x=200px folder dagen ud; langt tryk samme sted starter stadig omrokering |
| BLD-02 | HIGH | Dagmenu + Delete Day-dialog | Hverken menuen eller dialogen nævner hvilken dag der slettes | Menuen får en ikke-klikbar overskrift med dagens navn (som `RowMenuHeader` på listen); dialogens body bærer navnet | Dialogens tekst indeholder dagens navn; screenshot af begge |
| BLD-03 | HIGH | `IronLogNeutralExtendedFab` | "SAVE PROGRAM" har intet tilgængeligt navn — samme rod som LST-01 | Løses ét sted i komponenten, se `program-list-handoff.md` LST-01 | Dump af builderen med FAB synlig: ingen NAF, navn til stede |
| BLD-04 | MEDIUM | `DayHeader`, `ExerciseGridRow` | 34 identiske "More options", 5 "Add exercise", 5 "Expand" | Tilføj dagens/øvelsens navn til hver `contentDescription` | Ingen `content-desc` optræder to gange i samme dump |
| BLD-05 | MEDIUM | Grid-celler | Fire redigerbare celler à 34–47dp med 0dp imellem; en fejlramt celle redigerer et andet felt i brugerens program | **Låst af 1b.** (a) og (b) rører kolonnebredder og er ejerens alene. Kun (c) er åben: behold ALLE bredder og punktstørrelser præcis som de er, og skab adskillelsen ved at krympe hitboksene indefra | ≥8dp mellem celle-hitbokse, målt i dump, med uændrede kolonnebredder og uændret tekststørrelse |
| BLD-06 | MEDIUM | Autosave-status | Hver redigering autosaves, men intet siger det. "Program saved"-snackbaren kommer kun fra det eksplicitte gem, og FAB'en er skjult netop mens en dag er udfoldet | Vedvarende, diskret status hvor top-baren allerede skriver "Editing Active Program" — "Saving…" → "Saved" | Efter en celleredigering ses en status inden for 1s, som forsvinder igen |
| BLD-07 | LOW | Dagmenu | Menufladen er samme farve som båndet under (1,00:1) og dækker næste rækkes to knapper; ingen dæmpning som FIX-P02-A | Samme behandling som listen fik: dæmp det overlappede indhold; giv menuen en flade der adskiller sig fra `surfaceVariant` | Fragment af en nabo-knap er entydigt trådt tilbage til grund; screenshot |
| BLD-08 | LOW | "*"-glyffen | "*" betyder påkrævet felt ("Program Name *") og progressionsstyret værdi ("1*") på samme skærm | Vælg to forskellige tegn/markører | Ingen skærm bruger "*" i to betydninger |
| BLD-09 | LOW | Dagsbånd | Bånd mod øvelsesrække måler 1,10:1 / 1,15:1; hele adskillelsen bæres af en 1dp linje på 2,53:1 / 2,26:1 | Overvej at hæve båndets tone ét trin i begge temaer | Bånd/række ≥1,3:1 uden at båndet begynder at konkurrere med kortene ovenfor |

---

## 4. Detailed specifications

### BLD-01 — Den døde zone på dagshovedet

**Hvad/hvor:** `RowDragZone` i `ui/components/IronLogRows.kt:89-99` tegner en gennemsigtig
`Box` med `fillMaxWidth(0.33f)` + `align(CenterStart)` **inde i den `Box` der også indeholder
den klikbare `Row`** — altså oven på den. Hittest rammer det øverste element, så rækkens
`combinedClickable` ser aldrig et tryk i de venstre 33%. `DayHeader` sender altid
`dragHandleModifier = Modifier.longPressDraggableHandle()`, så zonen findes på hver dag.

**Hvorfor det er værre end det lyder:** zonen er usynlig. Der tegnes intet greb, ingen
prikker, ingen ændret flade. Brugeren ser en 393dp bred række med en titel til venstre og
trykker på titlen. En træt bruger, der trykker to gange og intet får, konkluderer at appen
hænger — ikke at der findes et usynligt bånd.

**Ønsket tilstand:** dagens navn er et gyldigt trykmål for udfold/kollaps i hele sin bredde.
Omrokering af dage bevares, og dens greb er enten synligt eller placeret hvor der ikke er et
konkurrerende klikmål.

**Skyggerisici:** øvelsesrækkerne bruger det samme overlay (`IronLogRows.kt:206`) og har
INTET rækkeklik — der er zonen et ufarligt gribeområde. En ændring i `RowDragZone` rammer
begge. Ændr adfærden dér kun hvis begge kaldsteder er verificeret bagefter; ellers ændr
kaldet i `IronLogGroupHeader`.

**Verifikation:** to screenshots efter fix — tryk ved x=44px (titlens venstrekant) og ved
x=200px — begge skal vise dagen udfoldet. Og ét langt tryk der stadig løfter rækken til
omrokering.

### BLD-02 — Delete Day navngiver ingen dag

**Nuværende kæde:** `⋮` → menu uden overskrift → "Delete Day" → dialog: "Delete Day?" /
"All exercises in this day will be removed." → dagen er væk. Ingen af de tre trin nævner
"Upper 1 - Strength". Programmet her har fem dage, hvoraf tre hedder noget med "Upper".

**Ønsket tilstand:** dagens navn står i menuen (samme rolle som `RowMenuHeader` på
programlisten) og i dialogens body. Dialogen er det sidste checkpoint før datatab og er
stedet navnet skal stå, hvis det kun må stå ét sted.

**Begrundelse:** samme fejl blev fundet og lukket på programlisten (P-01) med samme
argument. Builderen bruger de samme primitiver og fik ikke rettelsen.

### BLD-05 — Cellernes hitbokse

**Målt konflikt:** rækken har 393dp. Øvelsesnavn 174dp + fire celler + menu = 386dp brugt.
Fem mål à 48dp kræver 240dp mod de nuværende 212dp, og med ≥8dp mellemrum 272dp. Det kan
ikke lade sig gøre uden at fjerne eller flytte noget.

**Derfor er dette et ejervalg, ikke en implementeringsdetalje** (CLAUDE.md regel 16): at
flytte RPE ud af gridet ændrer hvordan et program skrives. Bemærk til beslutningen at Undo
findes i top-baren, så en fejlredigering er reversibel — det er argumentet for (c) og for at
rangere fundet MEDIUM og ikke HIGH.

**Efter ejerens afgørelse 2026-08-12 (afsnit 1b) er (a) og (b) lukkede.** Tilbage står én
implementerbar vej:

> **(c), og kun (c):** kolonnebredder, øvelsesnavnets bredde og alle punktstørrelser er
> uændrede. Adskillelsen skabes ved at gøre hver celles TRYKFELT smallere end sin kolonne —
> fx 4dp inset i hver side, så der opstår 8dp mellem to nabofelter — uden at flytte en eneste
> pixel af det tegnede.

Konsekvensen skal med i vurderingen: cellerne bliver 26–39dp brede trykmål i stedet for
34–47dp. Det bytter "rammer forkert felt" for "rammer intet felt", hvilket er den billigere
fejl (et tryk der intet gør, koster et tryk mere; et tryk i nabofeltet skriver i programmet),
men det er stadig et bytte. Er (c) ikke god nok for ejeren, er fundet ikke løst — så bliver
det stående ÅBEN og lukkes ikke med en bredde-ændring i stedet.

Måles efter fix som differencen mellem to nabocellers `bounds` i dumpet, sammen med en
kontrol af at kolonnernes tegnede bredder er uændrede fra dette handoffs afsnit 2.2.

### BLD-06 — Autosave uden status

**Nuværende:** hver redigering går gennem `triggerAutoSave`; BACK flusher debounce-vinduet;
"Program saved"-snackbaren udløses kun af `saveProgramFinal`. FAB'en skjules når
`activeInput != null` **eller** `expandedDayId != null` — altså præcis mens man redigerer.
Skærmen har dermed ingen synlig systemstatus i det eneste øjeblik hvor brugeren har grund
til at spørge.

**Ønsket tilstand:** en diskret, forbigående status hvor top-baren allerede skriver
"Editing Active Program". Ikke en knap — koden har allerede afvist en gem-knap på en
autosavende skærm, og den afvisning er stadig rigtig. Det her er status, ikke handling.

---

## 5. Acceptance criteria

- **AC1 (BLD-01):** screenshot der viser dagen udfoldet efter et tryk ved x=44px, og et til
  efter et tryk ved x=200px. Begge kræves — ét billede kan ikke skelne de to tilfælde.
- **AC2 (BLD-01):** et langt tryk i grebet løfter stadig rækken (drag-elevation synlig).
- **AC3 (BLD-02):** screenshot af dagmenuen med dagens navn, og af Delete Day-dialogen med
  dagens navn i teksten.
- **AC4 (BLD-03) — RETTET 2026-08-13.** "Ingen `NAF="true"`" bestod på en knap uden navn
  overhovedet; se den udførlige rettelse i `program-list-handoff.md` AC1. Gyldigt kriterium:
  **den node der bærer `clickable="true"` skal selv have et ikke-tomt `content-desc`.**
  Bemærk desuden at builderens FAB kun er synlig når dagene er kollapsede OG der er noget
  ugemt — et dump uden begge dele viser ingen FAB og beviser derfor ingenting.
- **AC5 (BLD-04) — RETTET 2026-08-13.** Stod som "ingen `content-desc` optræder mere end én
  gang". Det kriterium kan ikke opfyldes af BLD-04 og kunne det aldrig: BLD-04 handlede om
  skærmens KONTROLLER, og de gentagne værdier er gridcellernes tal. Målt i
  `window_dump-dag-udfoldet-efter-fase1.xml`: 23 unikke `content-desc`, hvoraf fire er dubletter
  (`"2, editable"` ×4, `"8.0, editable"` ×4, `"8, editable"` ×3, `"115, editable"` ×2) — alle
  celler, ingen kontroller. Gyldigt kriterium: **ingen `content-desc` på en KONTROL optræder mere
  end én gang.** Sådan læst er AC5 en ren PASS — alle ti kontroller er entydige
  (`"More options for Bench Press"`, `"Add exercise to Upper 1 - Strength"`,
  `"Collapse Upper 1 - Strength"`, …).

  Cellernes navngivning er ikke hermed afvist, den er flyttet: se BLD-11. Et kriterium der er
  falsk uanset hvad builderen gør, skjuler det fund det ved et uheld pegede på.
- **AC6 (BLD-07):** screenshot af åben dagmenu i **begge** temaer. Fejl der kun findes i ét
  tema er set flere gange i dette repo.
- **AC7:** kontrasttallene i 2.5 er uændrede efter alle ovenstående ændringer.
- **AC8 (gælder ALLE ID'er, jf. 1b):** kolonnernes tegnede bredder og alle punktstørrelser i
  gridet er uændrede fra afsnit 2.2. Verificeres på tekstnodernes `bounds` i dumpet, ikke på
  hitboksene — det er dem der viser hvad der faktisk er tegnet.
- **AC9 (BLD-10) — tilføjet 2026-08-13.** Dagmenu åben i MØRKT tema på et friskt screenshot fra
  enheden. Kantens **rendererede** pixels måler ≥3:1 mod den dæmpede grund lige uden for menuen.
  Tokenet giver 4,02:1, men det tal må ikke bruges til at lukke kriteriet: kanten er 1dp = 2,75px
  her og antialieres, og `DividerHairline`s egen kommentar dokumenterer allerede at en tegnet
  linje måler svagere end sin token. Mål på billedet, ikke i `Theme.kt`.

---

## 6. State-gaps

| State | Status |
| --- | --- |
| Numpad / aktiv celleredigering | **Ikke fanget.** Numpad'en lukkes med Done, som skriver værdien. Et screenshot ville koste en skrivning i brugerens aktive program (CLAUDE.md regel 20). Skal fanges på en emulator eller på et testprogram, ikke her |
| Ny, tom builder (Create Program) | Ikke verificeret. Kun edit-stien er set. Validering ("Name your program before saving") ligger på den sti |
| Dark mode | Ikke fanget på enhed. Tokens målt |
| Large text | Ikke verificeret. font_scale var 1,0. PB6 skalerer kolonnerne — det er netop den sti der ikke er set |
| Landskab | Kan ikke fremtvinges på denne enhed (MIUI nulstiller `user_rotation`). Kun brugeren kan teste den |
| Loading / error / gem-fejl | Kun læst i kode |
| Reorder (dag og øvelse) | Ikke udført — det ville omarrangere brugerens aktive program |
| Bundnavigation skjult ved udfoldet dag | Verificeret og bevidst (`IronLogScaffold.kt:150-154`). Konsekvens: listen løber til y=2270, og den nederste dagsrække står 19dp høj med to 48×7dp mål ved skærmkanten mens der scrolles. Ingen action |

---

## 7. Verification plan

1. BLD-01 verificeres kun med to tryk-screenshots, aldrig med ét. Et dump kan ikke bruges:
   det har hele tiden sagt `clickable="true"` på den døde zone.
2. BLD-02/BLD-07 kræver ét screenshot pr. tilstand: menu åben (light), menu åben (dark),
   dialog. Tre filer.
3. BLD-04 verificeres med en tælling i dumpet, ikke ved at læse koden.
4. Alt der rører brugerens aktive program (reorder, numpad, Delete Day) verificeres på et
   andet program eller en emulator. "Upper/Lower Bench" er aktivt og bruges til træning.

---

## 8. Åbne issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
Opdateret 2026-08-13. **Alle ti ID'er er lukket og maalt paa enheden.** BLD-04 blev lukket mod et
kriterium der kan opfyldes (se AC5), og BLD-10 mod AC9 i moerkt tema. Kun BLD-11 staar tilbage,
og det er FORESLAAET og ikke en aaben fejl — ejeren har udsat det til TalkBack er koert.
Detaljerne staar i `implementation_log.md`; denne tabel er kun status.

| BLD-01 | LUKKET | HIGH | Venstre 129,6dp af dagsrækken slugte tryk | Verificeret: tryk ved x=44 folder ud, x=200 kollapser, langt tryk løfter stadig rækken |
| BLD-02 | LUKKET | HIGH | Delete Day nævnte ikke dagen | Verificeret: menuoverskrift og dialogtekst bærer navnet |
| BLD-03 | LUKKET | HIGH | SAVE PROGRAM-FAB uden tilgængeligt navn | Verificeret paa et nyt program: én node, `desc="Save program"` |
| BLD-04 | LUKKET | MEDIUM | 34 identiske kontrolnavne | Verificeret: alle bærer dag eller øvelse |
| BLD-05 | LUKKET | MEDIUM | Celler 34–47dp med 0dp imellem | Hitboksene indsat 4dp pr. side. Maalt paa ADFAERD, ikke paa dumpet — se loggen |
| BLD-06 | LUKKET | MEDIUM | "Saving…" kunne aldrig naa skaermen | Verificeret: "New program · Saving…" fanget i debounce-vinduet. Fundet var overdrevet — statussen fandtes, raekkefoelgen var forkert |
| BLD-07 | LUKKET | LOW | Dagmenu uden flade- og dæmpningsadskillelse | Lys: 1,00:1 → 3,60:1. Moerk: resten laa i BLD-10, som er maalt og lukket 2026-08-13 |
| BLD-08 | LUKKET | LOW | "*" havde to betydninger | Stjernen fjernet fra "Program Name"; cellen beholder sin |
| BLD-09 | LUKKET | LOW | Bånd/række 1,10:1 | Ejeren valgte ikke at hæve tonen |
| BLD-10 | LUKKET | LOW | Dagmenuens flade måler 1,18:1 mod den dæmpede grund i MØRKT tema (3,60:1 i lys). En sort scrim på i forvejen sorte flader har ikke luminans at tage af | Verificeret paa enheden 2026-08-13: 1dp `SlateGray`-kant maaler **4,02:1** mod den daempede oevelsesraekke og **3,41:1** mod menufladen. AC9 PASS |
| BLD-11 | FORESLÅET | — | Gridcellerne annoncerer bart tal: `"2, editable"`, `"8, editable"`. Hverken øvelse eller kolonne. En udfoldet 6-øvelsers dag har 24 af dem | Ejeren udsatte det 2026-08-13: TalkBack skal køres på skærmen først, så valget træffes på annonceringen og ikke på træet. Ikke et fravalg — de tre veje står nedenfor |

### BLD-10 [NY, fundet under review runde 2, 2026-08-13]

BLD-07's dæmpning blev verificeret i begge temaer, som AC6 kræver, og de to svar er forskellige.

| Tema | Menuflade mod dæmpet række | Før BLD-07 |
| --- | --- | --- |
| Lys | #F3F4F6 mod #7F8081 = **3,60:1** | 1,00:1 |
| Mørk | #1F1F1F mod #0D0D0D = **1,18:1** | 1,06:1 |

Dæmpningen virker perceptuelt i begge: den rammer alt der tegnes i rækken, også teksten, så
øvelsesnavne, tal og ⋮-glyffer træder tydeligt tilbage mod den udæmpede ophavsrække. FIX-P02-A's
skadesmodel — en halv kontrol der konkurrerer som figur — er dermed adresseret i begge temaer.

Det der ikke virker i mørkt tema er menuens egen KANT mod grunden. Årsagen er mekanisk: scrimmen
er sort ved alpha 0,50. På en hvid række flytter det fladen #FFFFFF → #7F7F7F, et stort spring.
På en næsten sort række flytter det #1A1A1A → #0D0D0D, og menuen ligger selv på #1F1F1F. Der er
ikke luminans nok at tage af. At hæve alphaen hjælper ikke — den trækker mod sort, som er der
hvor grunden allerede er.

Derfor er dette ikke en justering af BLD-07's tal, men et selvstændigt valg om den mørke menus
flade. Det er ejerens.

**Afgjort 2026-08-13: 1dp `SlateGray`-kant i mørkt tema alene.** De tre muligheder blev målt op
mod hinanden før valget, og målingen lukkede den ene af dem helt:

| Mulighed | Mod grund #0D0D0D | Mod menuflade #1F1F1F |
| --- | --- | --- |
| Som før: ingen kant | 1,18:1 | — |
| Lysere flade, `surfaceContainerHigh` #262626 | 1,28:1 | — |
| Lysere flade, `surfaceContainerHighest` #2E2E2E | 1,43:1 | — |
| 1dp `outline` #374151 | 1,89:1 | 1,60:1 |
| **1dp `SlateGray` #6B7280** | **4,02:1** | **3,41:1** |

**Den lysere flade er ikke fravalgt, den er umulig inden for paletten.** 3:1 mod #0D0D0D kræver
~#5E5E5E, og toppen af appens mørke rampe er #2E2E2E. Vejen dertil ville være en ny gråtone uden
for rampen — samme pris som BLD-09 blev fravalgt for. `outline` er det token M3 selv peger på til
formålet og måler alligevel kun 1,89:1; det er værd at vide for næste kant på en mørk flade.

Lyst tema får ingen kant: det er 3,60:1 efter BLD-07, og en kant dér tilføjer kun vægt.

Implementeringen står i `implementation_log.md` #BLD-10. **Kriteriet er AC9, ikke tallene her** —
tokenmålingen er lavet i `Theme.kt` og siger intet om hvad 2,75px antialieret kant faktisk bliver
til på skærmen.

**Målt på enheden 2026-08-13, AC9 PASS.** Den rendererede kant måler **4,02:1** mod den dæmpede
øvelsesrække og **3,41:1** mod menufladen — identisk med tokenmålingen, fordi kanten landede på
pixelgrænser og blev tre pixels rent `#6B7280` uden blanding. Bemærk at det er held med denne
bredde på denne density og ikke en generel egenskab; kriteriet blev målt på billedet af netop
den grund. Evidens: `program-builder-dagmenu-moerk-efter-fase3.png`.

Grunden har i øvrigt to værdier alt efter hvad menuen dækker, og begge er nu målt: en dæmpet
**øvelsesrække** er `#0D0D0D` (kant 4,02:1) og en dæmpet **dagsbjælke** er `#131313`
(kant 3,84:1). Den første er den værste og den der står i tabellen ovenfor.

### BLD-11 [FORESLÅET, 2026-08-13] — gridcellerne siger kun deres tal

Kom frem under efterprøvningen af AC5, ikke af en ny capture.

En celle bærer `content-desc="2, editable"`. Ikke hvilken øvelse, ikke hvilken kolonne. En
udfoldet dag med seks øvelser har 24 af dem, og alle fire dubletsæt i dumpet er netop det —
`"2, editable"` ×4, `"8.0, editable"` ×4, `"8, editable"` ×3, `"115, editable"` ×2.
Skærmens ti kontroller er derimod alle entydige efter BLD-04.

**Hvorfor det ikke bare er AC5's ordlyd:** en seende bruger læser kolonneoverskriften og
øvelsesnavnet i samme blik som tallet. Den kontekst er hele grunden til at cellen kan nøjes med
"2". Tages rækken sekventielt i stedet, findes den kontekst ikke, og et program redigeres på
felter der ikke siger hvad de er.

**Hvorfor det ikke er lukket her:** det er ikke gratis. Hver celle ville skulle bære øvelse og
kolonne, altså `"Bench Press, Sets, 2, editable"` ×24 på en udfoldet dag — mere præcist og
markant mere langtrukkent at bevæge sig igennem. Det er en afvejning om hvordan skærmen betjenes,
ikke en fejl med ét rigtigt svar, og handoffet specificerer den ikke. CLAUDE.md regel 16.

`[UMÅLT]` på ét punkt: TalkBack er ikke kørt på denne skærm, så det er
`AccessibilityNodeInfo`-træet der er læst, ikke annonceringen. BLD-01 og BLD-05 viste begge at
træet og adfærden kan sige forskellige ting.

**Ejerens afgørelse 2026-08-13: udsat, ikke fravalgt.** Netop `[UMÅLT]`-punktet er grunden — kør
TalkBack på skærmen først, og træf så valget mellem de tre veje på hvad der faktisk annonceres:

1. **Fuld navngivning** — `"Bench Press, Sets, 2, editable"`. Entydig, 24 lange annonceringer pr.
   udfoldet dag.
2. **Kun kolonnen** — `"Sets, 2, editable"`. Øvelsesnavnet står allerede først i rækken og læses
   lige inden cellerne, så det gentages ikke fire gange.
3. **Luk det** — cellerne beholder deres bare tal.
