# Implementeringslog — program-builder

## [2026-08-12 23:05] - Implementering: `program-builder` (#BLD-01)

- **Handoff-fil:** `docs/screens/program-builder/program-builder-handoff.md`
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

- **Handoff-fil:** `docs/screens/program-builder/program-builder-handoff.md`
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

- **Handoff-fil:** `docs/screens/program-builder/program-builder-handoff.md`
- **Status:** `IMPLEMENTED`
- **Severity:** High
- **Problem:** "SAVE PROGRAM"-FAB'en havde intet tilgængeligt navn.
- **Tilvalgt løsning:** Samme komponentrettelse som #LST-01 — se
  `docs/screens/program-list/implementation_log.md` for begrundelsen. Builder-specifikt:
  beskrivelsen følger tilstanden, `"Saving program"` mens `isSaving`, ellers `"Save program"`,
  fordi spinneren der erstatter fluebenet ellers er et tilstandsskift uden nogen beskrivelse.
- **Acceptkriterier adresseret:** AC4 (afventer dump)
- **Filer ændret:** `IronLogButtons.kt`, `ProgramBuilderScreen.kt`
- **Verifikation:** build + tests grønne.
- **Resterende risiko:** FAB'en er skjult mens en dag er udfoldet, så dumpet til AC4 skal tages
  med alle dage kollapsede OG med noget usaved. Det står ikke i review-evidence.
- **Opfølgning:** REVIEW.

## [2026-08-12 23:05] - Implementering: `program-builder` (#BLD-04)

- **Handoff-fil:** `docs/screens/program-builder/program-builder-handoff.md`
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

- **Handoff-fil:** `docs/screens/program-builder/program-builder-handoff.md`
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
