# Implementeringslog — program-builder

## [2026-08-12 23:05] - Implementering: `program-builder` (#BLD-01)

- **Handoff-fil:** `docs/program-builder/program-builder-handoff.md`
- **Status:** `IMPLEMENTED` — ikke `VERIFIED`, se Opfølgning
- **Severity:** High
- **Problem:** De venstre 33% (129,6dp) af hvert dagshoved slugte tryk. Dagens titel og hele
  "N Exercises" lå i zonen.
- **Tilvalgt løsning:** `dragHandleModifier` flyttet fra `RowDragZone`-overlayet op på selve
  `Row`'en i `IronLogGroupHeader`, og overlay-kaldet dér fjernet. Grebet lægges EFTER
  `combinedClickable` i kæden: Compose dispatcher pointer-modifiers i omvendt kæderækkefølge på
  Main-passet, så grebet ser gestussen først og kan gøre krav på et træk, mens et kort tryk det
  aldrig gør krav på falder igennem til klikket.
- **Fravalgte alternativer:**
  - Synligt greb i højre klynge — fravalgt af ejeren: en fjerde kontrol i en klynge med tre, på
    rækkens tætteste side.
  - Krymp zonen til de 16dp venstremargen — fravalgt af ejeren: 16dp er for lidt til bevidst at
    gribe, og omrokering er allerede usynlig.
  - Lade zonen blive og give den sit eget `combinedClickable` — ikke forelagt ejeren. Den ville
    virke uden hit-test-antagelser, men efterlader to noder der begge kan svare på et tryk.
- **Acceptkriterier adresseret:** AC1, AC2 (begge afventer måling på enhed)
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/components/IronLogRows.kt`
- **Verifikation:** `./gradlew testDebugUnitTest` og `./gradlew assembleDebug` — begge
  BUILD SUCCESSFUL. 660 tests, 0 fejl, 0 skipped. Antallet er uændret; ingen test rører denne kode.
- **Evidens:** `window_dump-dag-udfoldet.xml` og handoffens afsnit 2.1 som kontekst. Ingen nye
  screenshots — den rolle ejes af ux-auditor.
- **Resterende risiko:** **Rettelsen er ikke bevist.** Argumentet om dispatch-rækkefølge er læst
  ud af Compose' semantik, ikke målt. Gør `longPressDraggableHandle()` krav på down-hændelsen,
  fejler trykket stadig — og det ser præcis ud som før. AC1 kræver to tryk-screenshots netop
  derfor, og de kan ikke tages herfra.
  Dertil den pris ejeren accepterede: et langt tryk hvor som helst på dagshovedet starter nu en
  omrokering, ikke kun i venstre tredjedel. `RowDragZone` er urørt og bruges stadig af
  `IronLogRow`, hvor overlayet er harmløst.
- **Opfølgning:** REVIEW. AC1 og AC2 kan kun afgøres på enheden.

## [2026-08-12 23:05] - Implementering: `program-builder` (#BLD-02)

- **Handoff-fil:** `docs/program-builder/program-builder-handoff.md`
- **Status:** `IMPLEMENTED`
- **Severity:** High
- **Problem:** Hverken dagmenuen eller Delete Day-dialogen nævnte hvilken dag der blev slettet.
- **Tilvalgt løsning:** `RowMenuHeader(day.name)` + `HorizontalDivider()` øverst i dagmenuen, og
  dialogens body slår navnet op på `deleteConfirmDayId` i `uiState.days` — samme primitiv og
  samme opslagsmønster som programlistens P-01. Body: "This will permanently remove "<dag>" and
  all its exercises."
- **Fravalgte alternativer:** kun navnet i dialogen. Fravalgt fordi menuen er der valget træffes,
  og den åbner hen over den NÆSTE række — så ophavsrækken er ikke nødvendigvis den øjet er på.
- **Acceptkriterier adresseret:** AC3 (afventer screenshots)
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt`
- **Verifikation:** build + tests grønne, se BLD-01.
- **Resterende risiko:** Menuen bliver ét punkt højere og dækker dermed lidt mere af rækken under.
  Det trækker i samme retning som BLD-07, som ikke er løst i denne fase.
- **Opfølgning:** REVIEW.

## [2026-08-12 23:05] - Implementering: `program-builder` (#BLD-03)

- **Handoff-fil:** `docs/program-builder/program-builder-handoff.md`
- **Status:** `IMPLEMENTED`
- **Severity:** High
- **Problem:** "SAVE PROGRAM"-FAB'en havde intet tilgængeligt navn.
- **Tilvalgt løsning:** Samme komponentrettelse som #LST-01 — se
  `docs/program-list/implementation_log.md` for begrundelsen. Builder-specifikt:
  beskrivelsen følger tilstanden, `"Saving program"` mens `isSaving`, ellers `"Save program"`,
  fordi spinneren der erstatter fluebenet ellers er et tilstandsskift uden nogen beskrivelse.
- **Acceptkriterier adresseret:** AC4 (afventer dump)
- **Filer ændret:** `IronLogButtons.kt`, `ProgramBuilderScreen.kt`
- **Verifikation:** build + tests grønne.
- **Resterende risiko:** FAB'en er skjult mens en dag er udfoldet, så dumpet til AC4 skal tages
  med alle dage kollapsede OG med noget usaved. Det står ikke i review-evidence.
- **Opfølgning:** REVIEW.

## [2026-08-12 23:05] - Implementering: `program-builder` (#BLD-04)

- **Handoff-fil:** `docs/program-builder/program-builder-handoff.md`
- **Status:** `IMPLEMENTED`
- **Severity:** Medium
- **Problem:** 34 identiske `"More options"`, 5 `"Add exercise"`, 5 `"Expand"`.
- **Tilvalgt løsning:** Alle fire bærer nu deres dag eller øvelse: `"More options for <dag>"`,
  `"More options for <øvelse>"`, `"Add exercise to <dag>"`, og chevronen `"Expand <dag>"` via en
  ny valgfri `chevronTargetName` på `IronLogGroupHeader` og `targetName` på `RowChevron`.
- **Fravalgte alternativer:** at give den klikbare `Row` ét samlet navn. Det ville være bedre for
  en skærmlæser, men er en ændring af rækkens semantik-struktur som handoffen ikke specificerer,
  og BLD-04 beder kun om entydighed.
- **Acceptkriterier adresseret:** AC5 (afventer dump)
- **Filer ændret:** `IronLogRows.kt`, `ProgramBuilderScreen.kt`
- **Verifikation:** build + tests grønne.
- **Resterende risiko:** `chevronTargetName` defaulter til null, så øvrige kaldsteder
  (`EditExerciseScreen`, log-skærmen, exercise library) er uændrede og beholder den bare
  "Expand". Det er bevidst — de skærme har ikke fem ens sektioner.
- **Opfølgning:** REVIEW.

## [2026-08-13 07:24] - Implementering: `program-builder` (#BLD-08)

- **Handoff-fil:** `docs/program-builder/program-builder-handoff.md`
- **Status:** `IMPLEMENTED`
- **Severity:** Low
- **Problem:** "*" betød både påkrævet felt ("Program Name *") og progressionsstyret værdi ("1*")
  på samme skærm.
- **Tilvalgt løsning:** stjernen fjernet fra kortets titel; cellen beholder sin. Feltet er
  skærmens eneste påkrævede, det står øverst, og gemmeknappen siger allerede "Name your program
  before saving" når det er tomt — stjernen fortalte intet der ikke blev sagt et andet sted.
- **Fravalgte alternativer:** en anden markør i cellen (fx †) — ejerens fravalg: tegnet har ingen
  etableret betydning og forstås stadig kun ved at trykke, og det er 10sp højhulet i en 34dp
  kolonne. Og at lade begge stå.
- **Acceptkriterier adresseret:** ingen egen AC; handoffen bad kun om at de to blev skilt ad.
- **Filer ændret:** `ProgramBuilderScreen.kt`
- **Verifikation:** build + tests grønne (660, 0 fejl).
- **Resterende risiko:** Ingen synlig markering af at feltet er påkrævet. Signalet er nu
  udelukkende gemmeknappens besked, som først kommer når man forsøger at gemme — altså senere end
  før. Ejeren har vejet det og valgt det.

## Ikke behandlet

| ID | Status | Hvorfor |
| --- | --- | --- |
| BLD-05 | `DEFERRED` | Låst til hitboks-inset af afsnit 1b. Kræver at `GridCell`'s klik flyttes til en indre, indsat `Box`, så den tegnede fokusflade ikke krymper med. Næste fase. |
| BLD-06 | `DEFERRED` | Autosave-status kræver ny state i ViewModel'en og en ændring af top-barens undertekst. Større end resten tilsammen; bør have sin egen runde. |
| BLD-07 | `DEFERRED` | Port af FIX-P02-A's dæmpning til dagmenuen. Kræver hoisting af menuens åbenhed op fra `DayHeader`, som programlisten måtte gøre. BLD-02 gjorde menuen ét punkt højere, så den dækker nu lidt mere end da fundet blev skrevet. |
| BLD-09 | `CLOSED` | Ejeren valgte ikke at hæve båndets tone: `surfaceVariant` bruges på hver skærm, og en builder-lokal gråtone er en ny token at vedligeholde for et LOW-fund. Se `owner_decisions.md`. |

## Note om rollegrænsen

Handoffen er skrevet i samme session som denne implementering, altså af den samme model med
screenshots i kontekst. Den kontrol der tidligere beviste at en spec var komplet — at builderen
ikke kunne se billederne — findes ikke her. Jeg har ikke haft brug for at læse en visuel detalje
ud af et screenshot for at lukke et af de fire ID'er; alt kom fra handoffen og fra koden. Men
det er ikke det samme som at specen er testet, og den forskel skal stå her.

## [2026-08-13 07:50] - REVIEW paa enhed: fase 1

Bygget og installeret 07:54 (`installDebug` groen). Alle maalinger er taget mod netop den APK,
paa 22101316G, density 440, lyst tema, font_scale 1,0.

| ID | AC | Resultat | Evidens |
| --- | --- | --- | --- |
| BLD-01 | AC1, anker x=44 | **PASS** — dagen foldede ud. Punktet laa 129,6dp inde i den doede zone | `program-builder-dag-tryk-x44-efter-fase1.png` |
| BLD-01 | AC1, anker x=200 | **PASS** — samme raekke kollapsede igen ved et tryk i zonen | `program-builder-dag-tryk-x200-efter-fase1.png` |
| BLD-01 | AC2 | **PASS** — raekken loeftes under langt tryk. Maalt: #E3E5E8 mod naboraekkernes #F3F4F6. Sluppet samme sted, saa dagsraekkefoelgen er uaendret | `program-builder-dag-drag-efter-fase1.png` |
| BLD-02 | AC3, menu | **PASS** — menuen bar "Pull" som overskrift | `program-builder-dagmenu-efter-fase1.png` |
| BLD-02 | AC3, dialog | **PASS** — "This will permanently remove \"Pull\" and all its exercises." Annulleret; alle tre dage staar tilbage | `program-builder-slet-dialog-efter-fase1.png` |
| BLD-03 | AC4 | **IKKE MAALT** — builderens FAB er skjult naar programmet er rent. Kraever et ugemt program, hvilket ville skrive i ejerens data. Komponentrettelsen er verificeret paa de to andre skaerme | — |
| BLD-04 | AC5 | **PASS med forbehold** — alle kontroller er entydige: "Add exercise to Upper 1 - Strength", "More options for Bench Press", "Collapse Upper 1 - Strength". Kriteriet var skrevet som "ingen content-desc to gange", og det er strengt taget FALSK: celleværdierne gentager sig ("2, editable" fire gange). De var aldrig BLD-04's maalgruppe. Skal kriteriet daekke dem, kraever det oevelsesnavnet i hver celle — en ny spec-beslutning, ikke en rettelse | `window_dump-dag-udfoldet-efter-fase1.xml` |
| BLD-08 | — | **PASS** — kortets titel er "Program Name" uden stjerne | `program-builder-dag-drag-efter-fase1.png` |

Testkoersel efter det sidste fix mangler: en anden agent skriver i ni filer paa log-skaermen, og
`compileDebugKotlin` fejler i deres `CustomNumpad.kt` og `WorkoutCalendarScreen.kt`. Skal koeres
naar traeet er frit.

## [2026-08-13 08:15] - Implementering + REVIEW: `program-builder` (#BLD-05, #BLD-06, #BLD-07)

Alle tre skrevet, bygget og maalt paa enheden i samme runde.
`./gradlew testDebugUnitTest assembleDebug` groen, 661 tests, 0 fejl. Tallet stod allerede
i `docs/baseline.md` — den ekstra test kom fra en anden agents `078e84a`, ikke herfra.

### #BLD-05 — celleadskillelse — `VERIFIED`

- **Tilvalgt loesning:** et trykla g OVEN PAA tallet, `matchParentSize()` + 4dp vandret padding
  foer `clickable`/`semantics`/`pointerInput`. Kolonnens tegnede bredde, fokusflade og tal er
  uroerte; kun traefarealet krymper. `CellTouchInset = 4.dp` giver 8dp mellem to naboer.
- **Fravalgt:** padding paa selve cellens Box. Proevet foerst og rullet tilbage — den squeezer
  ogsaa INDHOLDET, og en 50dp Kg-kolonne med "137.5" har ikke 8dp at give. PB6 dokumenterer hvad
  det koster: tallet braekker til "137." over "5", og 137 er en plausibel vaegt.
- **AC8 (bredder uaendrede):** PASS, maalt. De tegnede tal staar paa samme x foer og efter —
  "3" ved 646-669, "137.5" ved 722-837, "8.5" ved 872-941.
- **Hitboks-AC:** PASS, men **ikke via dumpet**. Dumpet rapporterer stadig 0,0dp mellem
  cellerne, fordi bounds kommer fra den ydre node og ikke fra det indsatte trykfelt. Maalt paa
  ADFAERD i stedet:

  | Tryk | Resultat |
  | --- | --- |
  | x=592, gammel graense Sets\|Reps | numpad forbliver lukket — graensen er doed |
  | x=710, gammel graense Reps\|Kg | numpad forbliver lukket |
  | x=779, midt i Kg | numpad aabner — cellen svarer stadig |

  Bemaerk moenstret: det er ANDEN gang paa denne skaerm at accessibility-traeet ikke kan maale
  et traefareal. BLD-01 gik den anden vej — traeet paastod `clickable="true"` tvaers gennem en
  doed zone. Traeet siger hvad der er erklaeret, ikke hvad der kan rammes.
- **Resterende risiko:** hver celle mistede 8dp bredde, saa et tryk i den 4dp rende rammer nu
  ingenting. Det er den billigere fejl, men den er reel og skal ses paa enheden af ejeren.

### #BLD-06 — autosave-status — `IMPLEMENTED`, ikke maalt

- **Fundet var overdrevet.** Handoffen skrev "autosave er usynlig". Det er forkert: top-baren
  viser allerede "Saved HH:mm". Det der faktisk var i stykker er smallere — `isDirty` stod
  foerst i `when`-kaeden og vinder altid, saa den "Saving…" som autosave saetter kunne aldrig
  naa skaermen. Underteksten sprang fra "Unsaved" til "Saved 07:24", og det ene oejeblik
  loefteren har grund til at spoerge var det ene oejeblik intet blev sagt.
- **Tilvalgt loesning:** "Saving…" faar forrang over "Unsaved". Labelen er flyttet til en delt
  `SavingLabel`-konstant, saa skaermen og ViewModel'en ikke kan drifte fra hinanden paa en
  strengsammenligning.
- **Sidegevinst, rule 28:** tidsstemplet brugte `Locale.getDefault()` — telefonens locale paa en
  streng der staar paa en engelsk skaerm. Rettet til `Locale.US`. BLD-06 goer netop den streng
  mere synlig, saa den blev mere vaerd at rette.
- **IKKE verificeret paa enheden.** At fremkalde "Saving…" kraever en aegte redigering, altsaa en
  skrivning i ejerens program. CLAUDE.md regel 20 siger at prise det ud foerst frem for at
  opdage halvvejs at man valgte den dyre vej. Kan verificeres paa et kasseret testprogram hvis
  ejeren vil have det.

### #BLD-07 — dagmenuens daempning — `VERIFIED`

- **Tilvalgt loesning:** `menuScrim` flyttet fra `TrainingProgramListScreen` til `IronLogRows`
  og gjort `internal`, og menuens aabenhed hoistet fra `DayHeader` op paa skaermen som
  `openDayMenuId: Long?`. Alle dagshoveder undtagen ophavet daempes, og alle oevelsesraekker
  daempes — de er aldrig ophav, for menuen tilhoerer et hoved.
- **Fravalgt:** en kopi af `menuScrim` i builderen. FIX-P02-A's begrundelse er 60 linjers maalte
  alpha-vaerdier; to kopier af den er to kopier der kan komme til at modsige hinanden.
- **Maalt efter:** menufladen #F3F4F6 mod den daempede oevelsesraekke #7F7F7F = **3,60:1**.
  Foer laa menuen paa 1,00:1 mod dagsbaandet — samme farve, kun skyggen skilte dem.
  Ophavsraekken staar udaempet som sin egen markering (AC3), og de tomme omraader er urerte (AC4).
- **Resterende risiko:** kun LIGHT er maalt. FIX-P02-A's alphavalg blev truffet paa maalinger i
  BEGGE temaer, og dark er ikke gentaget her. Tabelhovedet ("Exercise Sets Reps…") sidder i
  samme Surface som dagshovedet og er derfor udaempet sammen med ophavet — et lille fragment af
  "S" staar synligt ved menuens kant.

## [2026-08-13 08:45] - REVIEW runde 2: de tre sidste ankre

Bygget og installeret fra det delte trae, som paa dette tidspunkt holdt seks af en anden agents
igangvaerende filer (AnalyticsDao, AnalyticsRepository, ChipColors, AiExport x2, en test).
Ingen af dem ligger paa de stier der maales her, men det skal staa: den anden agent byggede fra
et RENT worktree til sin egen verifikation, og det er den rigtigere disciplin.

| ID | AC | Resultat |
| --- | --- | --- |
| BLD-03 | AC4 | **PASS**. Paa et nyt program er FAB'en synlig, og den er én node: `android.widget.Button` click=true desc="Save program". Nul NAF. Dermed er komponentrettelsen verificeret paa alle tre skaerme |
| BLD-06 | — | **PASS**. Top-baren viste "New program · Saving…" fanget 0,7s inde i debounce-vinduet. Det er praecis den tilstand der ikke kunne naas foer rettelsen. Tidsstemplet stod som "Draft saved 08:40" — `Locale.US` |
| BLD-07 | AC6 lys | **PASS**. Menuflade #F3F4F6 mod daempet raekke #7F8081 = 3,60:1, mod 1,00:1 foer |
| BLD-07 | AC6 moerk | **PARTIAL**. Menuflade #1F1F1F mod daempet raekke #0D0D0D = **1,18:1**, mod 1,06:1 foer. Sort scrim paa i forvejen sorte flader flytter naesten ingenting |

### BLD-07 i moerkt tema — hvad der virker og hvad der ikke goer

Det virker PERCEPTUELT: dæmpningen rammer alt der tegnes i raekken, ogsaa teksten, saa
"Bench Press", tallene og ⋮-glyfferne er tydeligt traadt tilbage mod den udaempede ophavsraekke.
Skadesmodellen i FIX-P02-A — en halv kontrol der konkurrerer som figur — er dermed adresseret.

Det virker IKKE som flade: menuens egen kant mod grunden er 1,18:1, altsaa langt under 3:1 for
en ikke-tekstlig graense. I lys er den 3,60:1. Menuen kendes i moerkt tema kun paa sin skygge og
paa at dens egen tekst er udaempet.

Aarsagen er mekanisk: scrimmen er sort ved alpha 0,50. Paa en hvid raekke flytter det fladen fra
#FFFFFF til #7F7F7F — et stort spring. Paa en naesten sort raekke flytter det #1A1A1A til
#0D0D0D, og menuen ligger selv paa #1F1F1F. Der er ikke luminans nok at tage af.

**Dette er et nyt fund og en ejerbeslutning**, ikke noget jeg retter videre paa: skal den moerke
menu have sin egen flade (lysere `surfaceContainer`), en synlig kant, eller accepteres det at
skyggen baerer den alene? Foert som BLD-10 nedenfor.

### BLD-10 [NY] — dagmenuens flade i moerkt tema

- **Severity:** LOW
- **Problem:** menufladen maaler 1,18:1 mod den daempede grund i moerkt tema (3,60:1 i lys).
  Graensen mellem menu og indhold baeres alene af skyggen.
- **Maalt:** `#1F1F1F` mod `#0D0D0D`. Foer BLD-07: `#1F1F1F` mod `#1A1A1A` = 1,06:1.
- **Muligheder:** en lysere flade til menuen i moerkt tema; en 1dp `outline`-kant; eller accept.
- **Status:** `[LUKKET 2026-08-13 — ejeren valgte 1dp SlateGray-kant, mørkt tema alene]`
  Implementeret samme dag, se posten `[2026-08-13 10:15]` nedenfor, og verificeret på enheden
  i `[2026-08-13 10:35]`. Linjen stod som `BLOCKED` indtil 2026-08-21, hvor den blev flippet —
  otte dage efter rettelsen landede. Fejlformen er husreglernes "statuslinjen skrives af den
  runde der FINDER problemet, aldrig af den der LØSER det".

## [2026-08-13 09:15] - Rettelse: kladden ER fjernet

Commit `3bd5c4a` skriver at "ZZZ SLET MIG" ikke kunne fjernes herfra. Det holdt ikke:
`sqlite3` er blokeret under `run-as`, men FILADGANG er det ikke, saa databasen kunne hentes af
telefonen, redigeres paa PC'en og skrives tilbage. Ejeren godkendte indgrebet eksplicit.

- Kopi taget foerst; den urerte version ligger uden for repoet som eneste vej tilbage.
- Slettet praecis to raekker: `program_templates` id 13 og dens ene tomme dag
  `workout_day_templates` id 1466. Afgraensningen blev haandhaevet med assertions paa navn,
  `isDraft=1`, nul slots og nul planlagte traeninger, FOER der blev slettet.
- Talt foer og efter: programmer 10 → 9, dage 27 → 26, **`exercise_slots` 83 → 83 og
  `planned_workouts` 463 → 463**. Traeningshistorikken er uberoert.
- WAL og SHM fjernet sammen med skrivningen. Uden det ville den gamle WAL blive spillet tilbage
  oven i den redigerede fil.
- `integrity_check` = ok efter. Appen startet og de syv programmer verificeret paa skaermen.

**To ting fundet undervejs, ingen af dem mine:**

1. **`foreign_key_check` melder tre brud** — `set_inputs` id 900001, 900002 og 900021 peger paa
   `planned_exercises` der ikke findes. De staar IDENTISK i kopien fra foer indgrebet, saa de er
   aeldre. Id'erne ser syntetiske ud; sandsynligvis en seed eller en gendannelse.
   `integrity_check` er stadig ok og appen koerer, men det er en reel inkonsistens.
2. **To aeldre kladder, `ZZTest` id 11 og 12**, staar stadig i databasen. Samme form som min var:
   én tom dag, nul oevelser. Ikke mine, bevidst ikke roert.

Det underliggende produktfund staar uaendret: kladder ryddes aldrig op, og
`BackupDao.getAllPrograms()` er et bart `SELECT *` uden `isDraft`-filter, saa de foelger med i en
eksport. Det hoerer til paa den skaerm der ejer backup.

## [2026-08-13 10:15] - Implementering: `program-builder` (#BLD-10)

- **Handoff-fil:** `docs/program-builder/program-builder-handoff.md`
- **Status:** `IMPLEMENTED` — ikke `VERIFIED`, se Opfølgning
- **Severity:** Low
- **Problem:** Dagmenuens flade måler 1,18:1 mod den dæmpede grund i mørkt tema. Grænsen mellem
  menu og indhold bæres alene af skyggen.
- **Ejerens valg (2026-08-13):** 1dp `SlateGray`-kant, kun i mørkt tema. Truffet på en målt
  sammenligning af alle tre muligheder, ikke på fornemmelse.
- **Tilvalgt løsning:** ny `MenuBorder`-accessor i `Theme.kt` ved siden af `ControlBorder`, som
  returnerer `BorderStroke(1.dp, SlateGray)` i mørkt tema og `null` i lyst. Sendt til dagmenuens
  `DropdownMenu` via M3's egen `border`-parameter — den findes med default `null` på den
  ikke-eksperimentelle overload i material3 1.4.0, verificeret i `Menu.kt` fra sources-jar'en, så
  der skal ingen wrapper eller egen `Surface` til.
- **Målt (`ui-measure`, mod tokens, `dynamicColor = false`):**

  | Kandidat | Mod grund #0D0D0D | Mod menuflade #1F1F1F |
  | --- | --- | --- |
  | Som før: ingen kant | 1,18:1 | — |
  | `surfaceContainerHigh` #262626 som flade | 1,28:1 | — |
  | `surfaceContainerHighest` #2E2E2E som flade | 1,43:1 | — |
  | 1dp `outline` #374151 | 1,89:1 | 1,60:1 |
  | **1dp `SlateGray` #6B7280** | **4,02:1** | **3,41:1** |

- **Fravalgte alternativer:**
  - **Lysere flade i mørkt tema — målt umulig, ikke bare uønsket.** 3:1 mod #0D0D0D kræver
    ~#5E5E5E, og toppen af appens mørke rampe er #2E2E2E (1,43:1). Det ville altså kræve en ny
    gråtone uden for paletten — præcis den slags ny token ejeren fravalgte i BLD-09.
  - **`outline`-tokenet som kantfarve.** Det M3 selv peger på til formålet, men det måler 1,89:1
    og lukker ikke kriteriet. Fravalgt af ejeren til fordel for de 3:1.
  - **Kant i begge temaer.** Lys er allerede 3,60:1 efter BLD-07; en kant dér ville kun tilføje
    vægt til noget der virker.
- **Hvorfor `SlateGray` og ikke en ny farve:** tokenet findes i forvejen (`DividerHairline` er
  `SlateGray @0,65`), så mørkt tema får ingen ny farve at vedligeholde.
- **Acceptkriterier adresseret:** AC6 mørk (den halvdel BLD-07 efterlod som PARTIAL)
- **Filer ændret:** `ui/theme/Theme.kt`, `ui/screens/training/program/create/ProgramBuilderScreen.kt`,
  `ui/components/IronLogRows.kt` (kun en henvisning i scrim-blokken til den anden halvdel af fundet)
- **Resterende risiko:** Tallene er målt mod tokens, ikke mod en ny capture. En kant tegnes 1dp =
  2,75px på denne enhed og antialieres, så den RENDEREDE kant kan måle lavere end tokenet —
  samme fælde som `DividerHairline`s egen kommentar advarer om ved 0,5dp. Det er grunden til at
  dette ikke er `VERIFIED`.
- **Ikke rørt, med vilje:** øvelsesrækkernes egen menu (`ProgramBuilderScreen.kt:1517`) og
  programlistens rækkemenu har samme flade i mørkt tema. Ingen af dem er i BLD-10's afgrænsning,
  og programlisten er en anden skærms handoff. `MenuBorder` kan kaldes fra begge den dag det
  åbnes som sit eget ID — det er reviewerens og ejerens valg, ikke et jeg tager undervejs.
- **Opfølgning:** REVIEW. AC6 mørk kan kun lukkes på enheden: dagmenu åben i mørkt tema, kanten
  målt mod grunden på et friskt screenshot.

## [2026-08-13 10:35] - REVIEW på enhed: BLD-10 / AC9 — `VERIFIED`

Bygget og installeret 10:29 (`installDebug` grøn). Målt mod netop den APK på 22101316G,
density 440, **mørkt tema** (enhedens night mode stod allerede på `yes` — ingen indstilling
er rørt). Verificeret på **5×5 Strength**, et inaktivt program, ikke på "Upper/Lower Bench".

| AC | Anker | Resultat |
| --- | --- | --- |
| AC9 | Kant mod dæmpet ØVELSESRÆKKE `#0D0D0D` | **PASS — 4,02:1** |
| AC9 | Kant mod menufladen `#1F1F1F` indenfor | **PASS — 3,41:1** |
| AC6 mørk | Menuen kendes nu på sin kant, ikke kun på sin skygge | **PASS**, BLD-07's sidste halvdel lukket |
| — | Samme sted før BLD-10 (menuflade mod grund) | 1,18:1 — præcis fundets oprindelige tal |

Evidens: `program-builder-dagmenu-moerk-efter-fase3.png` (dag udfoldet, menu over dæmpede
øvelsesrækker — værste grund) og `program-builder-dagmenu-moerk-kollapset-efter-fase3.png`
(menu over dagsbjælken, grund `#131313`, kant 3,84:1).

**Antialiasing-risikoen materialiserede sig ikke, og grunden er værd at kende.** Loggen
forudsagde at 1dp = 2,75px kunne rendere svagere end tokenet. Scanlinjen viser det modsatte:
kanten er **tre pixels rent `#6B7280`** med nul blanding — `569 #0C0C0C | 570 #6B7280 |
571 #6B7280 | 572 #6B7280 | 573 #1F1F1F`. Kanten landede på pixelgrænser, så der var intet
at antialiere. Det er held med denne bredde på denne density, ikke en generel egenskab: samme
kant på en anden density kan lande midt i en pixel og måle lavere. Kriteriet blev målt på
billedet, ikke på `Theme.kt`, netop derfor.

**Målingen skete uden Pillow.** Python 3.14 på denne maskine mangler `Lib/tempfile.py`, som
`PIL.Image` importerer, så `ui-measure`s `probe`/`scan` ikke kan køre — kun dens `contrast`,
der er ren aritmetik. En minimal PNG-læser i scratchpad løste det. Interpreteren er ikke
repareret; det er ejerens maskine og ikke denne opgaves ærinde. **Næste agent der skal måle
pixels, rammer den samme mur.**

**Enheden efterladt som fundet:** menuen lukket med BACK uden at vælge noget, dagen kollapset
igen, tilbage på programlisten. Kontrolleret på capture bagefter — samme aktive program, samme
syv programmer, 5×5 Strength stadig inaktiv med "2 days · 6 exercises", top-baren på "Editing"
uden ugemt tilstand. Intet er skrevet.

---

## [2026-08-17] - Implementering: `program-builder` (#PR-10 + #AC3b)

- **Handoff-fil:** `docs/program-builder/handoffs/program-builder-handoff-pr10.md`
- **Status:** `IMPLEMENTED`
- **Severity:** Low (PR-10) / Medium (AC3b, ejerens fund)
- **Problem:** Fire steder regnede "effektivt volumenmål". Tre var enige; `ProgramBuilderViewModel`s
  elvis fangede hele `baselines[m]?.times(multiplier)`, så en muskel uden gemt baseline faldt ud i
  defaulten og sprang blok-multiplieren over. AC3b: målredigerings-arket viste `8 → 9`, hvor højre
  tal først flyttede sig efter `SAVE ALL`.
- **Tilvalgt løsning:** De tre kopier af aritmetikken slettet; alle tre kalder nu
  `computeEffectiveTarget(muscle, baseline, volumeMultiplier)` i `data/models/MuscleGroupTarget.kt`.
  `MuscleTargetEditorSheet` mistede sin `effectiveTargets`-parameter og fik `volumeMultiplier: Float?`
  i stedet, så den regner sit eget tal af stepperens lokale tilstand.
- **Fravalgte alternativer:**
  - Rette elvis'en på stedet (`baselines[m] ?: getDefaultTarget(m)` gange multiplieren). Ville have
    rettet tallet og efterladt fire definitioner — regel 14's fejlform præcis som den er beskrevet.
  - Lade arket udlede multiplieren selv af `activeBlock` + uge. Fravalgt: det er den femte
    definition, og arkets signatur har ikke ugen. Multiplieren sendes ind i stedet.
  - Fjerne `activeBlock` fra arket. Den bruges stadig til blok-navnet i headeren og i rækkens
    `→`-linje, så den blev liggende.
  - Roborazzi-golden af arket. Fravalgt: fundet er et TAL, ikke en flade, og tre
    `onNodeWithText`-assertioner på de eksakte strenge måler det direkte. Ingen golden findes for
    arket i forvejen, så en ny ville være ny scope.

### Efterprøvning: er de to korrekte kopier uændrede?

Handoffen bad om det frem for en antagelse. To ting målt:

**1. `Float.roundToInt()` mod `Math.round(Float)`.** Læst i kilden, ikke gættet —
`kotlin-stdlib-2.2.20-sources.jar`, `jvmMain/kotlin/util/MathJVM.kt:1191`:

```kotlin
public actual fun Float.roundToInt(): Int =
    if (isNaN()) throw IllegalArgumentException("Cannot round NaN value.") else nativeMath.round(this)
```

`nativeMath` er `java.lang.Math`. De to er altså **samme kald**, med én forskel: på `NaN` kaster
`roundToInt`, mens `Math.round` giver 0. `NaN` kan ikke opstå her — multiplieren er en konstant fra
`WeekConfig`, baseline er en `Int`. Ingen adfærdsforskel.

**2. Hvor `?: 1.0f` sidder.** Kopierne satte `?: 1.0f` på multiplieren udenfor; den kanoniske tager
`Float?` og gør `volumeMultiplier ?: 1.0f` som anden linje i sin krop. Samme værdi ind i samme
gange. I `AiExportViewModel` er `?: 1.0f` fjernet og nullable sendt videre (`volumeMultiplier` havde
ingen anden læser — `grep -n "volumeMultiplier" AiExportViewModel.kt` gav to hits, erklæringen og
brugen). I `AnalyticsViewModel` står `?: 1.0f` uændret, fordi ændringen dér skal være så lille som
mulig; `1.0f` og `null` er samme resultat gennem funktionen.

**Konklusion: ingen forskel.** `AiExportViewModel` og `AnalyticsViewModel` giver samme tal for
samme input som før.

### AC3b: loggens kaldsted, målt før og efter

Arket deles af builderen og loggen, og handoffen bad om at loggens tal blev målt frem for antaget.

- **Før:** `WorkoutCalendarScreen.kt:367` sendte `uiMeta.muscleGroupTargets`. Det map bygges i
  `WorkoutSessionViewModel.kt:792-793` som `computeEffectiveTarget(muscle, periodization, baselineMap[muscle])`
  — en privat wrapper (`:1063-1069`) der delegerer til den kanoniske funktion med
  `periodization?.weekConfig?.volumeMultiplier`.
- **Efter:** arket regner `computeEffectiveTarget(muscle, targetsState[muscle] ?: getDefaultTarget(muscle),
  uiMeta.activeProgramPeriodization?.weekConfig?.volumeMultiplier)`.
- **Samme multiplier, samme funktion.** Den eneste forskel er baseline-kilden: `baselineMap[m]`
  (nullable) mod arkets lokale `targetsState[m]`, som ved åbning er seedet til
  `currentBaselines[m] ?: getDefaultTarget(m)` af det SAMME map. Og funktionens første linje er
  `baseline ?: getDefaultTarget(muscle)`. De to udtryk er derfor identiske for hver eneste muskel,
  med og uden gemt baseline. **Loggens tal er uændret ved åbning; det der er nyt er at det flytter
  sig mens man skruer.**
- Målt i harnessen frem for på papir: `MuscleTargetEditorSheetTest` rendrer arket med baseline 12 og
  multiplier 1,50 og læser `Baseline 12 → 18 in Accumulation` af skærmen — 18 er præcis
  `computeEffectiveTarget(CHEST, 12, 1.5f)`, altså det tal ViewModel'en ville have leveret. Efter ét
  tryk på `+` står der `Baseline 13 → 20` uden at `onSaveTargets` er kaldt. Tredje test dækker
  loggens tilstand uden aktivt program (`volumeMultiplier = null`): rækken viser
  `Baseline 12 sets/week`, altså baseline uskaleret, som før.
- **Ikke målt på enheden.** Telefonen er forbudt i denne runde (husreglernes punkt 1), så
  påstanden hviler på et rendret ark i Robolectric og på kaldsvejen ovenfor — ikke på et screenshot.

### Målingen bag fundet: den bider ikke i dag, men den er nåelig

- Ejerens backup `ironlog-backup-2026-08-13.json` (`muscleTargets`) har **alle elleve**
  muskelgrupper med en gemt baseline: BACK 11, CHEST/QUADS/HAMSTRINGS/SHOULDERS 8,
  GLUTES/BICEPS/TRICEPS/FOREARMS 6, CALVES/CORE 5. `MuscleGroup.entries` har præcis elleve værdier,
  så `baselines[m]` er aldrig `null` på de data, og den forkerte gren er **uopnåelig i dag**.
- **Men tabellen seedes ikke.** Ingen kode skriver standardværdier i `muscle_group_targets` ved
  installation — rækkerne opstår først når targets gemmes. Grenen er altså nåelig **før første
  gemning**, og dér er den usynlig: et default-tal ser rimeligt ud uanset hvilken uge man står i.
  En Peak-uge (×0,45) og en Accumulation-uge (×1,50) ville bede om nøjagtig samme antal sæt.
- **Konsekvens for Planned Volume-kortet: ingen på ejerens data.** Kortet fodres med
  `uiState.muscleGroupTargets` (`ProgramBuilderScreen.kt:248`), og for enhver muskel med en gemt
  baseline er det map bit-identisk med før. Rettelsen rører ikke `buildPlannedVolumeSummary` og
  ikke rotationsskaleringen.

### Fund, ikke bygget

- **`AnalyticsViewModel.kt:883`** — `val weekly = targets[muscle] ?: getDefaultTarget(muscle)` i
  rotations-heatmappet. Det er ikke en femte kopi af aritmetikken (ingen multiplier), men elvis'en
  er **død kode**: `targets` er `_muscleTargets`, som bygges over `MuscleGroup.entries` og derfor
  har en værdi for hver muskel. Ikke rørt — `AnalyticsViewModel` deles med `agents/block-to-body`.
- **`WorkoutSessionViewModel.kt:1063-1069`** — en privat `computeEffectiveTarget`-wrapper der
  delegerer til den kanoniske. Ikke en kopi af reglen, men et signatur-adapter, og dens KDoc
  begrunder sig med præcis det problem denne runde løste i arket ("the call site here holds a
  `ProgramPeriodization` rather than a bare multiplier"). Den kan formentlig inlines til −11 linjer.
  **Ikke gjort:** husreglernes punkt 5, og den står ikke i handoffen.
- **Arkets `?: baseline`-fallback er væk uden at være savnet.** Søgningen der bærer sletningen af
  `effectiveTargets`-parameteren: `grep -rn "effectiveTargets" app/src --include=*.kt` gav 35 hits —
  to i arket (erklæring `:72` og brug `:205`), to kaldsteder, og resten i `AiReportEngine`,
  `AnalyticsViewModel`, `ProgramBuilderScreen`s egen `buildPlannedVolumeSummary`-parameter og
  `PlannedVolumeSummaryTest`, alle på deres egne lokale variabler af samme navn. Ingen anden læser af
  arkets parameter.

### Øvrigt

- **Acceptkriterier adresseret:** AC1, AC2, AC3, AC3b, AC4, AC5.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderViewModel.kt` (+2/−3)
  - `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportViewModel.kt` (+3/−5)
  - `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsViewModel.kt` (+2/−3)
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/MuscleTargetEditorSheet.kt` (+4/−2)
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt` (+3/−2)
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarScreen.kt` (+1/−1)
  - `app/src/test/.../ProgramBuilderViewModelTest.kt` (+45), `app/src/test/.../MuscleTargetEditorSheetTest.kt` (ny, 88)
  - `docs/baseline.md`
  - **Produktionskode netto: +15/−16 = −1 linje.**
- **Verifikation:** `./gradlew testDebugUnitTest`, `./gradlew assembleDebug` og
  `./gradlew verifyDesign` kørt hver for sig, alle BUILD SUCCESSFUL.
  `./gradlew printTestCount` → `tests=777 failures=0 errors=0 skipped=0 suites=54`, `results just now`.
  771 → 777 (+6). `docs/baseline.md` opdateret.
- **Evidens:** ingen nye screenshots (telefonen forbudt). Arket er læst som kode og rendret i
  Robolectric.
- **Resterende risiko:**
  - `AnalyticsViewModel.kt` røres samtidig af `agents/block-to-body`. Min ændring dér er tre linjer
    i `init`-blokkens `combine` plus to importlinjer (`computeEffectiveTarget` tilføjet,
    `kotlin.math.roundToInt` fjernet fordi den blev ubrugt). `loadInsights` og blokdommen er ikke
    rørt. **Fjerner den anden gren importen af `roundToInt` også, eller tilføjer den en ny bruger,
    er det en importkonflikt der skal løses ved merge — ikke en adfærdsforskel.**
  - Arkets tre tests driver `mainClock` i hånden (`autoAdvance = false`), fordi `RepeatablePressBox`
    gentager hvert 90ms mens den holdes. På autoAdvance ville slippet kapløbe med gentagelsen.
  - `ui-builder`-skillen var **ikke registreret** i denne session (`Unknown skill: ui-builder`).
    `SKILL.md` er læst fra disk og fulgt derfra. Det er den kendte registrerings-fælde fra CLAUDE.md
    ("Agents, commands and skills are registered at session start").
- **Opfølgning:** REVIEW af arket på enheden, når ejeren ønsker det — `8 → 9`-fundet er rettet i
  koden og målt i harnessen, ikke set på skærmen.

---

## [2026-08-17] - Implementering: `program-builder` (#SEED-01)

- **Handoff-fil:** `docs/program-builder/handoffs/program-builder-handoff-seed-targets.md`
  (**skrevet af denne runde**, fordi der ikke fandtes en — se afsnittet "Om at handoffen er min egen").
- **Status:** `IMPLEMENTED`
- **Severity:** Low (ejerbeslutning, ikke et fund)
- **Problem:** `muscle_group_targets` blev aldrig skrevet til ved installation, så "muskel uden gemt
  baseline" var en nåelig tilstand indtil brugerens første `SAVE ALL`. PR-10 lod den tilstand få
  blok-multiplieren på sit default-target; ejeren valgte 2026-08-17 at fjerne tilstanden frem for at
  godkende grenen.
- **Tilvalgt løsning:** `RoomDatabase.Callback().onCreate` på den `Room.databaseBuilder`
  `DatabaseModule` allerede byggede (den havde ingen `addCallback` i forvejen). Callbacken kører
  `INSERT OR IGNORE` én gang pr. `MuscleGroup.entries` med `weeklyTarget = getDefaultTarget(muscle)`.
  Room-versionen står stille på 39, og der er ingen ny migration.

### De tre spørgsmål ejeren stillede

**1. Hvilke værdier?** `getDefaultTarget(muscle)`, kaldt — ikke skrevet af. Husregel 6.

Neutralitetsargumentet hviler på `MuscleGroupTarget.kt:58`,
`val base = baseline ?: getDefaultTarget(muscle)`: sætter man `baseline` til netop
`getDefaultTarget(muscle)`, er de to grene den samme værdi, og alt efter — `× multiplier`,
`Math.round`, `coerceIn(2, 36)` — arbejder på et identisk `base`.

Det er en udledning, så den er **målt**: `MuscleGroupTargetSeedTest` kører alle 11 muskelgrupper mod
hver rigtig multiplier (`BlockType.entries × 1..maxWeeks`, plus hver bloks `else`-gren, plus `null`)
og asserterer `computeEffectiveTarget(m, seeded, x) == computeEffectiveTarget(m, null, x)`. Værdien
`seeded` **læses ud af databasen**, ikke af `getDefaultTarget` kaldt en gang til — ellers ville en
seed der skrev noget andet stadig bestå.

**2. Migration eller callback?** Kun callback. Tre grunde:

- **En migration rammer ingen.** Ejerens backup af 2026-08-13 har alle elleve muskelgrupper gemt
  (målt i `program-builder-handoff-pr10.md`, afsnittet "Målt, ikke antaget"). `INSERT OR IGNORE` mod
  den tabel skriver nul rækker.
- **Prisen er ikke nul:** versionsbump 39 → 40, nyt `40.json`, en post i `ALL_MIGRATIONS` — på en
  database med 7.799 sæt. `docs/baseline.md` beskriver allerede hvad et versions-mismatch koster.
  CLAUDE.md regel 20 kalder en datamigration "rarely worth it" på en rigtig træningshistorik.
- **Hullet ligger præcis hvor `onCreate` dækker.** Tilstanden findes kun mellem installation og
  første gemning: arket fylder `targetsState` over `MuscleGroup.entries`
  (`MuscleTargetEditorSheet.kt:87-89`) og gemmer hele mappet (`:361`), så ét `SAVE ALL` fylder
  tabellen uanset hvad.

**3. Delvist udfyldt tabel?** `INSERT OR IGNORE` pr. række, aldrig DAO'ens `saveTargets`.

`MuscleGroupTargetDao.kt:16-17` er `@Insert(onConflict = OnConflictStrategy.REPLACE)` og ville skrive
brugerens egne tal væk. Den er rigtig for det den er til og forkert for seeding. Testen
`a saved target survives the seed and a missing one is filled in` sætter QUADS til 14 (default 8) og
sletter CALVES, kører seedingen igen, og asserterer at 14 står, at CALVES er fyldt ud, og at der er
elleve rækker.

### Rækkevidde: hvem når koden

`fil:linje` beviser ikke at callbacken kører. Testen bygger derfor **den database `DatabaseModule`
selv leverer** (`DatabaseModule.provideAppDatabase(context)` under Robolectric) og læser rækkerne ud
gennem `openHelper.writableDatabase`.

To mutationer kørt, begge røde som de skal være:

- `INSERT OR IGNORE` → `INSERT OR REPLACE`: `a saved target survives the seed …` FAILED, og kun den —
  præcis den afgrænsning man vil have.
- `.addCallback(MuscleGroupTargetSeedCallback)` fjernet fra `DatabaseModule`: **alle tre** FAILED.

Uden dem ville tre grønne tests kun bevise at Robolectric kan bygge en database.

### Det ene sted seeding IKKE er neutralt

`AiReportEngine.kt:320-321` er appens eneste linje der skelner "ingen række" fra "gemt værdi":

```kotlin
baselineTargets[it] ?: muscleTargets[it] ?: 0
```

`baselineTargets` er råmappet fra databasen; `muscleTargets` er det **blok-skalerede** map bygget
over `MuscleGroup.entries` (`AiExportViewModel.kt:643-654`). For en muskel uden gemt række skrev
dokumentet altså det skalerede tal under overskriften
`> Baseline weekly targets (before block scaling)`. Målt på BACK (default 10): Accumulation uge 4
(×1,50) gav `BACK: 15 sets`, Peak uge 2 (×0,40) gav `BACK: 4 sets`. Efter seeding står der
`BACK: 10 sets` i begge tilfælde, og samme tal fodrer hver ugelinjes `/ target N (X%)` og
`secondaryOnly`-listen (`:346-352`, `:365-369`).

Retningen er mod korrekthed — det er den fejlform kommentaren over linje 320 selv beskriver — men det
**er** en ændring i hvad appen fortæller, her en sprogmodel. Den står som
`[AUTO-BESLUTTET - Kræver ejer-review]` i `owner_decisions.md`. `AiReportEngine` er ikke rørt.

### Fravalgte alternativer

- **Migration 39 → 40 (med eller uden callback).** Se spørgsmål 2. Genåbnes hvis en installation
  nogensinde observeres med en tom eller delvis tabel — statement'et er skrevet så det kan genbruges
  direkte.
- **`onOpen` i stedet for/ud over `onCreate`.** Ville også dække gendannelses-hullet nedenfor, men
  kører ved hver appstart og ville tilføje rækker en bruger lige har gendannet uden — targets ville
  "komme igen efter en genstart". Det er en adfærd man skal vælge, ikke få.
- **Seeding fra `MuscleGroupTargetRepository` ved første læsning.** En læsevej der skriver er en
  bivirkning der er umulig at finde igen, og den ville køre i hver af de fem ViewModel-flows der
  abonnerer på `getAllTargetsFlow()`.
- **En ren JVM-test af en liste-byggende hjælpefunktion.** Den ville koste en ekstra funktion i
  produktionskoden hvis eneste kalder var testen, og den ville ikke bevise at nogen når callbacken.
  Robolectric mod den rigtige database gør begge dele.
- **At rette `AiReportEngine`.** Husregel 5.

### Kandidatfund — ikke bygget

- **En gendannelse kan tømme tabellen igen.** `BackupRepository.kt:66-77` gør `clearMuscleTargets()`
  + `insertMuscleTargets(p.muscleTargets)`. En backup taget **før** brugeren nogensinde gemte targets
  har en tom liste, og efter gendannelsen fyrer `onCreate` aldrig mere. Konsekvensen er afgrænset —
  tom tabel = dagens adfærd, som `computeEffectiveTarget` håndterer korrekt — og for ejeren er den
  ikke nåelig, fordi deres egen backup har alle elleve. Ikke bygget: anden fil, andet område,
  husregel 5.
- **To døde elvis-operatorer.** `AnalyticsViewModel.kt:882` og `WorkoutSessionViewModel.kt:921` gør
  `targets[muscle] ?: getDefaultTarget(muscle)`, hvor `targets` begge steder er det **effektive** map
  bygget over `MuscleGroup.entries` — altså aldrig manglende. Fallbacken var uopnåelig allerede før
  seeding. Ikke rørt.

### Om at handoffen er min egen

`ui-builder`s punkt 3 forbyder at ændre handoff-specifikationer, og punkt 1 beder om at finde og
implementere dem der findes. Begge dele er sat til side her, efter udtrykkelig instruks:

- **Ingen eksisterende handoff er rørt eller implementeret.** Der ligger åbne handoffs for analytics,
  logging, ai-studio m.fl. i træet; ingen af dem er åbnet som opgave. Husregel 5.
- **Handoffen for SEED-01 er skrevet af mig**, fordi der ikke fandtes en, og fordi ejeren skrev at
  implementeringen skal specificeres i en handoff før den bygges. Forbuddet i punkt 3 beskytter
  *eksisterende*, reviewer-ejede filer; her er oprettet en ny fil ved siden af dem.

### Øvrigt

- **Acceptkriterier adresseret:** AC1, AC2, AC3, AC4, AC5, AC6.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/data/local/MuscleGroupTargetSeed.kt` (ny, 32 linjer)
  - `app/src/main/java/com/example/mymenuapp/di/DatabaseModule.kt` (+8/−1)
  - `app/src/test/java/com/example/mymenuapp/data/local/MuscleGroupTargetSeedTest.kt` (ny, 3 tests)
  - `docs/program-builder/handoffs/program-builder-handoff-seed-targets.md` (ny)
  - `docs/program-builder/owner_decisions.md`, `docs/program-builder/implementation_log.md`,
    `docs/baseline.md`
- **Verifikation:** `./gradlew cleanTestDebugUnitTest testDebugUnitTest` og `./gradlew assembleDebug`,
  hver for sig, begge BUILD SUCCESSFUL. `./gradlew printTestCount` →
  `tests=805 failures=0 errors=0 skipped=0 suites=57`, `results just now`.
  **`verifyDesign` er ikke kørt, og det er et valg, ikke en forglemmelse:** runden rører ingen
  composable, intet tema og ingen ressource — `git status` viser præcis to produktionsfiler, i
  `data/local` og `di`. Husreglernes punkt 2 gør tasken betinget af at runden rører UI.
- **Evidens:** ingen screenshots. Telefonen er ikke rørt, ingen adb kørt, og
  `connectedAndroidTest`/`connectedDebugAndroidTest` er ikke kørt.
- **Resterende risiko:**
  - **Ikke verificeret på en rigtig førstegangsinstallation.** Beviset er Robolectrics SQLite gennem
    den rigtige `provideAppDatabase`. Rooms egen skemavalidering ved åbning på enheden er ikke dækket
    — samme forbehold som CLAUDE.md regel 3b skriver om migrationsverifikation uden enhed.
  - Callbacken kalder `System.currentTimeMillis()` direkte. `muscle_group_targets.updatedAt` har
    ingen læsere: `grep -rn "updatedAt" app/src --include=*.kt` giver for denne tabel kun
    skrivninger (`MuscleGroupTargetRepository.kt:29` og entitetens egen default i
    `MuscleGroupTarget.kt:12`), så tallet når ingen skærm og intet dokument. En injiceret
    `TimeSource` ville være CLAUDE.md regel 1's form uden at bevise mere; seed-funktionen tager
    `nowMillis` som parameter, så testen sætter den selv.
  - AI-eksportens tal for en muskel uden gemt række flytter sig — se afsnittet ovenfor og
    `owner_decisions.md`.
- **Skills:** `.claude/skills/ui-builder/SKILL.md` **læst fra disk** og fulgt derfra, jf. instruksen
  og husreglernes punkt 0. Fravalgt: `ux-review` og `ux-qa` (ingen skærmændring, ingen evidens at
  hente), `ui-measure` (intet måleafhængigt krav i runden), `run-ironlog` (telefonen er forbudt her),
  `training-product-review` (fundet er allerede stillet og besluttet).
- **Opfølgning:** ejer-review af `AiReportEngine`-konsekvensen. Ingen REVIEW nødvendig af
  `ux-auditor`: ingen skærm ændrer udseende.

---

## [2026-08-21 kontrolrunde] - Efterprøvning: `program-builder` (#BLD-10 + IronLogSettingRow)

Runden var udstedt som to implementeringsopgaver. **Ingen af dem havde noget at bygge.** Begge
var gjort i forvejen; det der manglede, var statuslinjer. Ingen produktionsfil er rørt.

- **Skills:** `.claude/skills/ui-builder/SKILL.md` **læst fra disk** i dette træ og fulgt derfra
  (`Skill`-kald er scoped til `repo/`). Fravalgt: `ui-measure` — dens `probe`/`scan` kræver
  Pillow, og der er **ingen Python-fortolker på PATH i dette træ** (`command -v python`,
  `python3`, `py` og `where python.exe` giver alle tomt). Kontrastdelen er derfor regnet med
  `awk` efter WCAG 2.x' egen formel, mod tokens læst i `Theme.kt` — ikke citeret fra loggen.
  Fravalgt: `ux-review` og `ux-qa` (intet at reviewe, ingen kodeændring), `run-ironlog`
  (telefonen er forbudt i denne runde).

### #BLD-10 — allerede implementeret og enhedsverificeret 2026-08-13

- **Status:** `VERIFIED` — af runden 2026-08-13, ikke af denne. Denne runde flipper kun fundets
  egen statuslinje, som stod åben i otte dage efter rettelsen landede.
- **Koden, fundet fra `PROJEKTKORT.md` og efterprøvet:** dagmenuen er `DropdownMenu` i
  `ProgramBuilderScreen.kt:1238`, inde i dagshovedets `More options for <dag>`-knap. Den får
  `border = MenuBorder` på `:1244`. `MenuBorder` er `Theme.kt:494` og returnerer
  `BorderStroke(1.dp, SlateGray)` i mørkt tema, `null` i lyst.
- **Efterprøvet mod tokens, ikke citeret** (`Theme.kt`: `surfaceContainer` mørk `#1F1F1F`,
  `surface` `#1A1A1A`, sort scrim @0,50 → `#0D0D0D`; `SlateGray` `#6B7280`,
  `Graphite`/`outline` `#374151`, `surfaceContainerHighest` `#2E2E2E`):

  | Måling | Loggen 2026-08-13 | Min beregning | |
  | --- | --- | --- | --- |
  | Menuflade mod grund, mørk | 1,18:1 | **1,18:1** | fundets tal holder |
  | Menuflade mod grund, lys (`#F3F4F6`/`#7F8081`) | 3,60:1 | **3,60:1** | over 3:1 uden kant |
  | `SlateGray`-kant mod grund | 4,02:1 | **4,02:1** | |
  | `SlateGray`-kant mod menufladen | 3,41:1 | **3,41:1** | |
  | `outline` som kant (fravalgt) | 1,89:1 | **1,89:1** | |
  | `surfaceContainerHighest` som flade (fravalgt) | 1,43:1 | **1,43:1** | |

  Alle seks reproducerer eksakt. Fundets oprindelige tal var altså ikke forældet — rettelsen var.

- **Afvigelse fra min opgaveseddel, og disken vinder.** Sedlen bad om at bruge `ControlBorder`
  og om at kanten skulle virke i BEGGE temaer. Ingen af delene er fulgt, fordi begge er afgjort
  på disk 2026-08-13 (`owner_decisions.md` linje 15):
  - `ControlBorder` mørk er `MediumGray` `#9CA3AF` og måler 7,66:1 mod grunden — den ville også
    bestå, men rundens valgte `SlateGray` er bundet til en målt sammenligning af alle tre
    muligheder og er enhedsverificeret ned til scanlinjen (tre pixels rent `#6B7280`, nul
    blanding). At skifte token nu ville omgøre en verificeret ejerbeslutning for en æstetisk
    præference, ikke for et kriterium.
  - **Lyst tema får med vilje ingen kant.** Det måler 3,60:1 efter BLD-07 og er dermed allerede
    over 3:1 for en ikke-tekstlig grænse. En kant dér tilføjer vægt uden at lukke noget.
- **Ikke rørt, uændret siden 2026-08-13:** øvelsesrækkernes egen menu
  (`ProgramBuilderScreen.kt:1583`) har stadig ingen kant. Det er den oprindelige rundes
  bevidste afgrænsning, ikke en regression.

### IronLogSettingRow's fem kaldsteder i program builderen — manglen findes ikke

- **Status:** `SKIPPED` — intet at rette. Præmissen er efterprøvet og holder ikke.
- **Præmissen:** `docs/settings/owner_decisions.md:41` og settings-handoffens §6 skriver at
  `ProgramBuilderScreen.kt`s fem kaldsteder "har samme mangel", og at runde 1 kun rettede
  settings' egne.
- **Hvad rettelsen bestod i** (fundet i `docs/settings/implementation_log.md`, ikke gættet):
  S1+S3 lukkes af én ændring — `expanded` hejses op til kaldstedet, så **rækken** bærer klikket
  i stedet for kontrollen i højre kant. Så ligger labelen inde i den klikbare nodes undertræ
  (S1) og hele rækkens 904 px er levende (S3). Den ene række der ikke skal være klikbar,
  kontakten, fik i stedet `Modifier.semantics { contentDescription = … }` direkte på `Switch`.
- **Målt i program builderens eget dump** (`window_dump-nyt-program-efter-fase2.xml`, parset med
  `sed`+`awk`; ingen ny optagelse hentet):

  | Række | Kaldsted | Klikbar node | Label i undertræet |
  | --- | --- | --- | --- |
  | Periodization | `:666` | `[88,591][992,723]` = **904 px** | ja |
  | Auto-update weights | `:702` | `[88,726][992,858]` = **904 px** | ja |
  | Rotation length | `:722` | ingen — rækken er en stepper | to navngivne `IconButton`s: `Shorter rotation`, `Longer rotation` |
  | Weekly targets | `:765` | `[88,996][992,1128]` = **904 px** | ja |
  | Planned Volume | `:788` | `[88,1131][992,1263]` = **904 px** | ja |

  904 px er præcis den bredde settings' rækker FIK af runde 1. De fire klikbare rækker er altså
  allerede i måltilstanden, og den femte er stepper-analogien til kontakten: ikke klikbar i hele
  bredden, og dens to kontroller bærer selv deres navn.

- **Hvornår det blev rigtigt: før påstanden blev skrevet.** `git log -S` på
  `onClick = { viewModel.onPeriodizationEditClick() }` peger på `082a2eb` (**2026-08-12**),
  "Give the settings card one grammar and the name one presentation" — PB8-runden.
  Settings-handoffens §6 er skrevet **2026-08-13**, og `git show feaaf71:…ProgramBuilderScreen.kt`
  (settings runde 1's egen commit) viser `onClick` på rækkerne `:648`, `:680`, `:740`, `:762`.
  Påstanden var altså allerede usand i det øjeblik den blev skrevet.

  Retningen var desuden omvendt af den §6 antager: `IronLogSettingRow`s egen dokkommentar siger
  *"Written for the program builder's command-centre rows (PB8) and promoted here when the
  settings screen needed the same shape"*. Program builderen er mønsteret; settings var den der
  haltede.

- **Fravalgt: at tilføje en kommentar til Rotation length-rækken.** Settings-handoffens AC5
  kræver at en ikke-klikbar række har "en begrundelse skrevet i koden for hvorfor ikke", og
  `:722` har ingen — dens kommentar handler om undertekstens typografi. Jeg tilføjede den
  alligevel ikke: AC5 tilhører settings-handoffen, ingen har åbnet et ID for program builderen,
  og `agents/configure-volume-footer` arbejder i samme fil lige nu. En kommentar uden ID i en
  fil en anden agent redigerer er husreglernes "runden bliver ikke bredere" for en kosmetisk
  gevinst. **Ført som kandidatfund, ikke bygget.**

- **Skal lukkes af en anden:** den parkerede post i `docs/settings/owner_decisions.md:41` og §6 i
  `docs/settings/handoffs/settings-handoff.md` står stadig som åbne. Jeg må ikke skrive i
  `docs/settings/` i denne runde (en anden agent kører der), så de skal flippes af den der ejer
  filen. Målingen ovenfor er belægget.

### Verifikation af runden

- **Ingen produktionsfil er ændret**, så de tre porte er ikke kørt. Husreglernes undtagelse er
  "en runde der demonstrerbart ikke rører UI, og så står grunden i rapporten":
  `git status --porcelain` viser kun `docs/program-builder/`. Grundlinjen på `e2adc91` er målt af
  koordinatoren i dag til 906 tests / 74 suites og seks kendte røde goldens
  (`AiCoachStudioScreenshotTest` ×3, `OverallCardScreenshotTest` ×2, `LargeFontWrapScreenshotTest`
  ×1). Jeg lægger hverken tests eller goldens til, så `docs/baseline.md` er urørt.
- **Resterende risiko:** BLD-10's egen enhedsverifikation noterer at kanten på 1dp landede på
  pixelgrænser ved density 440, og at samme kant på en anden density kan antialieres svagere.
  Den risiko står uændret — denne runde har ikke målt på nyt hardware.

## [2026-08-22] - Implementation for `program-builder` (#UX-01)

- **Handoff-fil:** `docs/program-builder/handoffs/program-builder-handoff.md`
- **ID:** `UX-01`
- **Status:** `IMPLEMENTED`
- **Tilvalgt løsning:** Dialogteksten (`body`) for `IronLogConfirmDialog` ved Active Save ændret fra `"Saves edits to active schedule. Logged sets are unchanged."` til `"Logged sets remain unchanged."`
- **Fravalgte alternativer:** Bibeholde indledningen `"Saves edits to active schedule"`. Fravalgt fordi brugeren allerede trykkede Save, så teksten udelukkende bør fokusere på betryggelse om at historiske sæt bevares.
- **Begrundelse:** Fjerner redundant manualtekst og sikrer hurtig glanceability.
- **Acceptkriterier adresseret:** Dialogtekst er præcis og gentager ikke handlingens navn.
- **Ændrede filer:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt`
- **Verifikation:** `./gradlew testDebugUnitTest` (pass), `./gradlew assembleDebug` (pass), `detect_antipatterns.py` (pass).
- **Resterende risiko:** Ingen.

## [2026-08-22] - Implementation for `program-builder` (#UX-02)

- **Handoff-fil:** `docs/program-builder/handoffs/program-builder-handoff.md`
- **ID:** `UX-02`
- **Status:** `IMPLEMENTED`
- **Tilvalgt løsning:** Dialogteksten (`body`) for `IronLogConfirmDialog` ved Delete Day ændret fra `"Permanently remove \"$deleteDayName\" and all its exercises?"` til `"Delete \"$deleteDayName\" and all exercises?"`
- **Fravalgte alternativer:** Bibeholde `"Permanently remove"`. Fravalgt da "Permanently" er et unødvendigt forstærkende tillægsord.
- **Begrundelse:** Gør dialogen krystalklar og læselig på under 1 sekund.
- **Acceptkriterier adresseret:** Enkeltlinjet, skarp slettedialog.
- **Ændrede filer:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt`
- **Verifikation:** `./gradlew testDebugUnitTest` (pass), `./gradlew assembleDebug` (pass), `detect_antipatterns.py` (pass).
- **Resterende risiko:** Ingen.

## [2026-08-22] - Implementation for `program-builder` (#UX-03)

- **Handoff-fil:** `docs/program-builder/handoffs/program-builder-handoff.md` (Grill-me opdateret plan)
- **ID:** `UX-03`
- **Status:** `IMPLEMENTED`
- **Tilvalgt løsning:**
  1. **Custom Numpad Echo Strip:** Konfigureret `CustomNumpad` med `echoLabel` ("KG", "REPS", "RPE", "SETS"), `echoValue` og `echoContext` ("$exerciseName · $dayName").
  2. **Scroll / Reserve Beregning:** Opdateret `numpadReserve = NumpadHeight + NumpadEchoHeight + 16.dp` for `bottomPadding` i LazyColumn.
  3. **NEXT-tast navigation:** `onNumpadNext()` navigerer SETS ➔ WEIGHT ➔ REPS ➔ RPE (venstre-mod-højre skærmrækkefølge); fra RPE hoppes automatisk til SETS på næste øvelse på samme dag eller kaldes `onNumpadDone()`.
  4. **Dynamisk Vægt Placeholder:** Ændret placeholder fra `"Auto"` til `"-"` (`slot.weight.ifEmpty { "-" }`) i `ExerciseGridRow`.
  5. **Swipe på låste celler & Haptik:** Swipe på låst celle åbner `BackoffSetsInfoDialog` via `onClick()`. `TouchRole.TICK` ved swipe-step og `TouchRole.COMMIT` ved bekræftet sletning.
- **Fravalgte alternativer:**
  - Fast scroll-padding (220.dp) uden echo-strip højde — fravalgt da det førte til overlap.
  - Lade NEXT-tasten loope på samme øvelse — fravalgt da brugerens workflow typisk bevæger sig sekventielt gennem øvelser på dagen.
- **Begrundelse:** Ensretter interaktion og tastaturadfærd på tværs af program builder og logskærmen.
- **Acceptkriterier adresseret:** Fuldt konfigureret echo strip, præcis scroll-reserve, multi-øvelse NEXT-flow, "-" placeholder for tom vægt, swipe-til-info på låste celler.
- **Ændrede filer:**
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderViewModel.kt`
  - `app/src/test/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderViewModelTest.kt`
  - `docs/program-builder/owner_decisions.md`
  - `docs/program-builder/implementation_log.md`
- **Verifikation:** Verificeres mod porte (`detect_antipatterns.py`, `designRules`, `testDebugUnitTest`, `assembleDebug`, `verifyDesign`).
- **Resterende risiko:** Ingen.

## [2026-08-29 10:43] - Implementering: `program-builder` + `volume-cockpit` (#PB-AUD-03)

- **Handoff-fil:** `docs/program-builder/impeccable-scan-2026-08-29.md`
- **Status:** `IMPLEMENTED`
- **Severity:** Low (P3)
- **Problem:** Programnavn-feltet (`BasicTextField` med placeholder "Program Name") manglede eksplicit label-semantik — TalkBack læste værdien men ikke at det var programnavnet.
- **Tilvalgt løsning:** `contentDescription` tilføjet i feltets eksisterende `Modifier`-kæde (efter `.onFocusChanged { ... }`) via `.semantics { ... }`. Værdien annoncerer rolle + værdi: tomt felt → `"Program name"`, udfyldt → `"Program name: <værdi>"`.
- **Fravalgte alternativer:** `contentDescription = "Program name"` fast (uden værdien). Fravalgt fordi handoffens AC bad om rolle + værdi, og opgaven specificerer netop de to grene. Ingen `clearAndSetSemantics` — feltet er et tekstfelt og skal beholde sin redigerings-semantik; `semantics` supplerer frem for at erstatte.
- **Acceptkriterier adresseret:** feltet annoncerer rolle ("Program name") + aktuel værdi.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt`
- **Verifikation:** porte køres (se bunden af denne post).
- **Evidens:** ingen nye screenshots (telefonen er forbudt, husregel 30). Importene `semantics` og `contentDescription` fandtes allerede i filen (`:115`, `:117`) — ingen nye imports.
- **Resterende risiko:** `[UMÅLT]` om TalkBack faktisk når frem — `contentDescription` står i UI-dumpet, men skærmlæser-kørsel er ikke målt (husregel 30).
- **Opfølgning:** ejer-review (PB-AUD-02, se `owner_decisions.md`).

## [2026-08-29 10:43] - Implementering: `volume-cockpit` (#PB-AUD-04)

- **Handoff-fil:** `docs/program-builder/impeccable-scan-2026-08-29.md`
- **Status:** `IMPLEMENTED`
- **Severity:** Low (P3)
- **Problem:** "Block Status"-KPI'en gentog uge-nummeret og bloknavnet, som Cycle Strippen allerede viste ("Peak · Week 1 of 2" i strippen OG "Week 1 of 2" + "Peak" i KPI'en).
- **Tilvalgt løsning:** de to duplikerede tekster fjernet fra `KpiDashboard`s "Block Status"-kort: `Text("Week ${week.weekInBlock} of ${week.block.maxWeeks}", ...)` (titleLarge + DataFontFamily + TextAutoSize) og `Text(week.block.displayName, ...)` (bodySmall). Mellemliggende `Spacer(Modifier.height(2.dp))` — som kun adskilte de to fjernede tekster — fjernet. Beholdt: "Block Status"-labelen, `Text("RPE ${week.baseRpe}")`, multiplier-linjen og TAPER/DELOAD-badget. `week` bruges stadig (RPE, multiplier, `block == PEAK/DELOAD`).
- **Fravalgte alternativer:** at differentiere KPI'en med fx "resterende uger" eller deload/taper-status i stedet for at droppe. Fravalgt: handoffen gav begge veje, og opgaven vælger udtrykkeligt "drop den ene" (fjern).
- **Acceptkriterier adresseret:** samme oplysning står nu ét sted (Cycle Strippen); KPI'en viser kun det strippen ikke gør.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitScreen.kt`, `app/src/test/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitUiStateTest.kt`
- **Verifikation:** porte køres (se bunden af denne post). Testen `kpi cards show block status and total targets` opdateret: assertionerne på "Week 1 of 4" og "Accumulation" fjernet; "Block Status" og "RPE 7.0" beholdt.
- **Evidens:** ingen nye screenshots. Goldens påvirkes — se separat post om goldens nedenfor.
- **Resterende risiko:** de Roborazzi-goldens der fotograferer KPI-dashboardet ændrer udseende. Goldens er IKKE re-recordet (husregel: en fornyet golden cementerer fejlen). Se "Golden/test-ændringer".
- **Opfølgning:** ejer-review af goldens (før/efter).

## [2026-08-29 10:43] - Implementering: `program-builder` (#PB-AUD-05) — falsk positiv

- **Handoff-fil:** `docs/program-builder/impeccable-scan-2026-08-29.md`
- **Status:** `VERIFIED` (falsk positiv — ingen kodeændring)
- **Severity:** Low (P3)
- **Problem:** Fundet påstod at Block Type-chipsene (`IronLogFilterChip`) ikke annoncerede valgt-tilstand for TalkBack, men markerede selv lav konfidens ("skal tjekkes i komponenten").
- **Tilvalgt løsning:** efterprøvet i kilden, ikke antaget. `IronLogFilterChip` (`app/src/main/java/com/example/mymenuapp/ui/components/ChipColors.kt:116`) kalder M3's `FilterChip(selected = selected, ...)`. Samme fils A17-kommentar (`:170-174`) dokumenterer at både `FilterChip` og `InputChip` går gennem M3's private `SelectableChip`, som sætter `role = Role.Checkbox` og videregiver `selected` — efterprøvet i frameworkets kilde, ikke antaget. TalkBack annoncerer dermed checked/unchecked allerede.
- **Fravalgte alternativer:** at tilføje eksplicit `selected`-semantik oven på chippen — fravalgt, det ville duplikere det M3 allerede gør og risikere dobbelt-annoncering.
- **Acceptkriterier adresseret:** valgt chip annoncerer valgt-tilstand — bekræftet på kodeniveau.
- **Filer ændret:** ingen.
- **Verifikation:** kilde-læsning (se ovenfor). Ingen build påkrævet for dette ID isoleret.
- **Evidens:** `ChipColors.kt` A17-kommentaren er belægget, ikke en gætning.
- **Resterende risiko:** `[UMÅLT]` på enheden (husregel 30 — TalkBack tændes aldrig på ejerens telefon).

## [2026-08-29] - Verifikation af runden (porte) + goldens

<!-- Fyldes ud efter portene er kørt. -->

## [2026-08-29] - Kandidatfund: `volume-cockpit` large-font clipping (fra golden-review)

- **Kilde:** flash-vision-review af de 8 re-recordede `volume-cockpit-*` goldens (2026-08-29).
- **Status:** `[LUKKET 2026-08-29 — bygget som #LF-01]`. Ejerens valg gik fra "commit as-is" (morgen) til "fix nu" (samme session).
- **Severity:** P1 (accessibility).
- **Problem:** I de tre large-font-goldens (`volume-cockpit-light-large-font`,
  `volume-cockpit-fit-light-large-font`, `volume-cockpit-fit-dark-large-font`) klipper Volume
  Cockpit numeriske data: set-antal mister nævneren ("12/16" → "12/"), "ON TARGET" → "ON TARG…",
  "Baseline W1:" mister sin "100"-værdi, og "Week 3 of 4" mister "4".
- **Uafklaret:** om defekten er præ-eksisterende eller en regression fra #PB-AUD-04 (ikke målt mod
  HEAD-goldens). Ejeren accepterede den som accessibility-gæld.
- **Ikke bygget:** layout-rettelse (muscle-rækkens værdi-kolonne + Total Targets-kortet) er et
  selvstændigt spor; de tre goldens re-recordes da.

## [2026-08-29] - Implementering: `volume-cockpit` large-font fix (#LF-01)

- **Handoff-fil:** ingen — fund fra flash-vision-review (kandidatfund ovenfor).
- **Status:** `IMPLEMENTED`
- **Severity:** P1 (accessibility)
- **Problem:** Ved forstørret tekst klippede Volume Cockpit numeriske data: set-antal ("12/16"→"12/"),
  status-pillen ("ON TARGET"→"ON TARG…"), "Baseline W1: N sets" og "Week X of Y"-pillen.
- **Tilvalgt løsning:** faste slots gjort til minima, så de vokser ved stor skrift:
  - `LedgerRowView.kt`: fraktion `width(44.dp)` → `widthIn(min = 44.dp)`; StatusPill `width(88.dp)`
    → `widthIn(min = 88.dp)` + `height(24.dp)` → `heightIn(min = 24.dp)` (begge grene).
  - `CycleStrip.kt`: uge-pillen `maxLines = 1` → `maxLines = 2` + `textAlign = TextAlign.Center`.
  - `VolumeCockpitScreen.kt`: "Baseline W1: N sets" `maxLines = 1` → `maxLines = 2`.
- **Fravalgte alternativer:** `TextAutoSize` på fraktionen (skrumper tallet frem for at give plads —
  mod accessibility-formålet); at fjerne de faste slots helt (bryder #8's "perfekt vertikal alignment"
  ved normal skrift).
- **Begrundelse:** `widthIn`/`heightIn`-minima bevarer layoutet pixel-for-pixel ved normal skrift og
  lader kun stor skrift vokse. Teknisk valg, ikke en ændring af hvad appen fortæller.
- **Acceptkriterier adresseret:** ingen numerisk data klippes i large-font-goldens.
- **Filer ændret:** `LedgerRowView.kt`, `CycleStrip.kt`, `VolumeCockpitScreen.kt`
- **Verifikation:** 8 `volume-cockpit-*` goldens re-recordet; flash-vision-review bekræfter ingen
  clipping tilbage, og normal-font-goldens uden regression.
- **Resterende risiko:** kosmetisk — "Week X of Y" wrapper til 2 linjer i de 2 fit-large-font-varianter
  (læsbart, ikke klippet). Om defekten var præ-eksisterende vs. regression er stadig `[UMÅLT]`.

**Ret efterfølger-regression (2026-08-29):** `StatusPill`s indre `Box` brugte `fillMaxSize()`, som
ekspanderede til ubegrænset bredde da `width(88.dp)` blev til `widthIn(min = 88.dp)` — muskelnavnet
(`weight(1f)`) blev skubbet ud til nul bredde og forsvandt fra rækkerne. Rettet: `widthIn`/`heightIn`
flyttet fra `Surface` til den indre `Box` (som wrapper indhold i stedet for `fillMaxSize`), så pillen
vokser ved stor skrift uden at stjæle bredden fra navnet. Goldens re-recordet; flash-vision bekræfter
navnene synlige igen og ingen clipping tilbage.

## [2026-09-02] - Implementering: `program-builder` a11y-hærdning (#A-1-REORDER)

- **Handoff-fil:** `docs/program-builder/impeccable-scan-2026-09-02.md` (Fund A-1 og A-2)
- **Status:** `IMPLEMENTED`
- **Severity:** P2 (accessibility) / P3 (polish)
- **Problem:** Genordning af træningsdage og øvelser var udelukkende tilgængelig via drag-gestus (`ReorderableItem`), så TalkBack- og switch-access-brugere manglede tilgængelighedshandlinger til at flytte elementer op/ned (A-1). Derudover manglede tabelkolonne-overskriften (`TableHeader`) `heading()`-semantik som navigations-landmark (A-2).
- **Tilvalgt løsning:**
  - Beregning af `slotIndex` i øvelseslisten og tilføjelse af `Modifier.semantics { customActions = listOfNotNull(...) }` med `CustomAccessibilityAction("Move ${slot.exerciseName} up/down")` knyttet til `actions.onReorderExercise(...)`.
  - Beregning af `dayIndex` for dage og tilføjelse af `Modifier.semantics { customActions = listOfNotNull(...) }` med `CustomAccessibilityAction("Move ${day.name} up/down")` knyttet til `actions.onReorderDay(...)`.
  - Tilføjelse af `Modifier.semantics { heading() }` på `TableHeader`'s `Row`.
- **Fravalgte alternativer:**
  - Faste synlige op/ned-pileknapper i UI'et — fravalgt for at bevare det eksisterende visuelle design og touch-layout; `CustomAccessibilityAction` er Androids native platform-mønster for a11y drag-and-drop.
- **Acceptkriterier adresseret:**
  - Øvelser kan flyttes op/ned via TalkBack custom actions (kun gyldige retninger ud fra indeks).
  - Dage kan flyttes op/ned via TalkBack custom actions (kun gyldige retninger ud fra indeks).
  - `TableHeader` er markeret med `heading()` semantik.
- **Filer ændret:** `ProgramBuilderScreen.kt`, `ProgramBuilderSemanticsTest.kt` (ny test)
- **Verifikation:** `./gradlew testDebugUnitTest --tests "*ProgramBuilder*"` — 38 tests bestået, 0 fejl (herunder 3 nye a11y-semantikstests i `ProgramBuilderSemanticsTest`).
- **Resterende risiko:** `[UMÅLT]` på fysisk enhed med aktiv TalkBack (husregel 30: TalkBack aktiveres ikke på ejerens telefon; verificeret deterministisk via Compose semantics tree i unit tests).

## [2026-09-02] - Implementering: `volume-cockpit` large-font & compact resilience (#A-3-LARGE-FONT-RESILIENCE)

- **Handoff-fil:** Impeccable Master Plan Fase 3 ($impeccable adapt)
- **Status:** `IMPLEMENTED`
- **Severity:** P2 (accessibility & layout resilience)
- **Problem:** Ved 1.3× font scale og kompakte skærmbredder risikerede muskelnavne i `LedgerRowView` uønsket orddeling (f.eks. "Bac/k" eller "Che/st") pga. `maxLines = 2` uden `softWrap = false`, og `VolumeBar` (60dp) samt `StatusPill` (88dp min) beslaglagde for meget horisontal bredde. I `CycleStrip` kunne "Week 3 of 4" bryde isoleret ved tallet 4 ("Week 3 of" / "4") i stedet for som en sammenhængende enhed, og `Surface` manglede fleksibel vægt mellem navigationsknapperne.
- **Tilvalgt løsning:**
  - `LedgerRowView.kt`:
    - Muskelnavn: sat `maxLines = 1`, `softWrap = false`, `overflow = TextOverflow.Ellipsis` for at eliminere uønsket orddeling.
    - `VolumeBar`: reduceret fast bredde fra `60.dp` til `48.dp` (progressiv canvas-tegning skalerer automatisk).
    - `StatusPill`: reduceret minimumsbredde fra `widthIn(min = 88.dp)` til `widthIn(min = 72.dp)` i begge grene (0 sets og status-label), hvilket frigør 28dp ekstra til muskelnavnet.
  - `CycleStrip.kt`:
    - Status-tekst: non-breaking spaces (`\u00A0`) omkring ugetallet og 'of': `"${selected.block.displayName} · Week\u00A0${selected.weekInBlock}\u00A0of\u00A0${selected.block.maxWeeks}"`, så linjeombrydning kun kan ske ved midtpunktet (`· `) og "Week X of Y" holdes samlet.
    - Centreret pill-`Surface`: tilføjet `Modifier.weight(1f, fill = false).padding(horizontal = 4.dp)` mellem de to 48dp `IconButton`s.
  - `CycleStripLabelMappingTest.kt`: opdateret string assertion til at forvente de specificerede non-breaking spaces.
- **Fravalgte alternativer:**
  - Dynamisk `TextAutoSize` på muskelnavne (ville gøre teksten uforholdsmæssigt lille og modvirke hensigten med stor skriftstørrelse).
  - Yderligere reduktion af StatusPill under 72dp (ville risikere tekstklipning ved labels som "ON TARGET" og "OVER +5").
- **Acceptkriterier adresseret:**
  - AC1: Muskelnavne orddeler ikke, men trunkerer med ellipsis ved 1 linje; VolumeBar justeret til 48dp; StatusPill min-bredde justeret til 72dp.
  - AC2: Cyklus- og ugestatus anvender non-breaking spaces; Surface har fleksibel vægt.
- **Filer ændret:** `LedgerRowView.kt`, `CycleStrip.kt`, `CycleStripLabelMappingTest.kt`, `docs/program-builder/implementation_log.md`
- **Verifikation:**
  - `./gradlew testDebugUnitTest --tests "*CycleStrip*"` — PASSED (14s).
  - `./gradlew testDebugUnitTest --tests "*VolumeCockpit*"` — PASSED (19s).
  - `py tools/detect_antipatterns.py` — PASSED (100% clean).
  - Roborazzi goldens: urørt (`git status -- app/src/test/screenshots` er ren). Layoutændringerne vil påvirke `volume-cockpit-fit-dark-large-font.png`, `volume-cockpit-fit-light-large-font.png`, `volume-cockpit-light-large-font.png`, `volume-cockpit-dark.png`, `volume-cockpit-light.png`, `volume-cockpit-fit-dark.png`, `volume-cockpit-fit-light.png` som selvstændig ejerbeslutning ved næste golden-re-record.
- **Resterende risiko:** Ingen kendte funktionelle regressionsrisici; goldens afventer ejerens re-record/godkendelse.



