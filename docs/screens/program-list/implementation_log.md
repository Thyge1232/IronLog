# Implementeringslog — program-list

## [2026-08-12 23:05] - Implementering: `program-list` (#LST-01)

- **Handoff-fil:** `docs/screens/program-list/program-list-handoff.md`
- **Status:** `IMPLEMENTED`
- **Severity:** High
- **Problem:** `IronLogNeutralExtendedFab` nåede accessibility-træet uden navn. uiautomator
  flagede den `NAF="true"` — det eneste sådanne element på programlisten — og en søgning på
  strengen "Create Program" i hele dumpet gav nul træffere. Ikonet er dekorativt med vilje
  (`contentDescription = null`), så knappen havde intet navn overhovedet.
- **Tilvalgt løsning:** `contentDescription: String` som **påkrævet** parameter på komponenten,
  sat med `Modifier.semantics(mergeDescendants = true)`. Alle tre kaldsteder opdateret:
  "Create Program", "Create Exercise", og "Save program"/"Saving program".
- **Fravalgte alternativer:**
  - Valgfri parameter med default. Fravalgt: et kaldsted der glemmer den ER fejlen her, og
    compileren er det eneste der husker pålideligt.
  - `clearAndSetSemantics`. Fravalgt: den ville fjerne klik-handlingen sammen med teksten.
  - Bar `semantics {}` uden merge. Fravalgt: uden merge kan label-slottet begynde at tale
    selvstændigt, hvis en fremtidig M3-version merger det — så ville navnet blive læst to gange.
    Med merge vinder `contentDescription` over efterkommernes tekst, og fixet er idempotent.
    Det er handoffens krav om netop dét.
- **Acceptkriterier adresseret:** AC1, AC2 (begge afventer dumps), AC4 (kontrast urørt — der er
  ikke ændret en farve)
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/ui/components/IronLogButtons.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/TrainingProgramListScreen.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryScreen.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt`
- **Verifikation:** `./gradlew testDebugUnitTest` + `./gradlew assembleDebug`, begge
  BUILD SUCCESSFUL. 660 tests, 0 fejl. Testantallet er uændret, så `docs/baseline.md` er ikke rørt.
- **Evidens:** `docs/screens/program-list/window_dump.xml` (NAF-flaget) som kontekst.
- **Resterende risiko:** Rettelsen er verificeret som *kompilérbar*, ikke som *annonceret*. AC1
  kræver et nyt dump uden `NAF="true"`, og det kan kun tages af ux-auditor. TalkBack er stadig
  ikke kørt af nogen — hverken før eller efter.
- **Opfølgning:** REVIEW på alle tre skærme. Exercise library er ikke en del af nogen handoff og
  fik rettelsen fordi den deler komponenten; den bør med i evidenskravet.

## [2026-08-13 07:24] - Implementering: `program-list` (#LST-03)

- **Handoff-fil:** `docs/screens/program-list/program-list-handoff.md`
- **Status:** `IMPLEMENTED`
- **Severity:** Medium
- **Problem:** Rækkens eget klik åbner builderen, men har ingen synlig affordance og intet navn.
  Menuen tilbød Rename og Delete — alt undtagen den handling rækken faktisk udfører.
- **Tilvalgt løsning:** "Edit" som menuens øverste punkt, over Rename, i den konstruktive gruppe.
  Kalder samme `onEdit` som rækkeklikket, så der er én vej i koden og to i UI'et.
- **Fravalgte alternativer:** chevron på rækken — fravalgt af ejeren: en fjerde glyf i en række
  med tre kontroller, og chevronen er ikke selv et trykmål, hvilket allerede er BLD-01's
  naboproblem på builderen.
- **Ikonvalg (teknisk, ikke ejerens):** `Icons.Default.Tune`, ikke `Edit`. Blyanten er Rename i
  punktet nedenunder, og to blyanter i én menu adskiller ikke "skift navnet" fra "lav programmet
  om". Tune er appens eget ikon for at justere planen. Alternativet — at give Rename et nyt ikon
  (`DriveFileRenameOutline`) og lade Edit beholde blyanten — er mere korrekt ikonografisk, men
  ændrer et punkt LST-03 ikke handler om, og P-13 valgte Renames ikon bevidst.
- **Acceptkriterier adresseret:** AC3 (afventer dump)
- **Filer ændret:** `TrainingProgramListScreen.kt`
- **Verifikation:** `./gradlew testDebugUnitTest assembleDebug` — BUILD SUCCESSFUL, 660 tests,
  0 fejl. Testresultaterne er fra denne kørsel (07:24), ikke en cachet.
- **Resterende risiko:** Menuen har nu fire punkter plus overskrift. P-02's 24dp-skel mellem den
  konstruktive og den destruktive gruppe er urørt, men den konstruktive gruppe er vokset fra ét
  punkt til to — menuen dækker mere af rækken under sig, hvilket trækker samme vej som BLD-07 gør
  på builderen.
- **Opfølgning:** REVIEW.

## [2026-08-13 07:24] - Implementering: `program-list` (#LST-05)

- **Handoff-fil:** `docs/screens/program-list/program-list-handoff.md`
- **Status:** `IMPLEMENTED`
- **Severity:** Low
- **Problem:** INACTIVE sorteredes alfabetisk, mens hver række viste sin recency uden at den
  betød noget for rækkefølgen.
- **Tilvalgt løsning:** `compareBy { lastTrainedDate == null }` → `thenByDescending { dato }` →
  `thenBy { navn }`. Trænede først, nyeste øverst; aldrig-kørte derefter, alfabetisk indbyrdes.
  Pakket i `remember(unsortedInactive)`, fordi listen ellers ville sortere om ved hver
  recomposition — og skærmen rekomponerer hver gang en menu åbnes (`openMenuForId`).
- **Fravalgte alternativer:** alfabetisk (ejerens fravalg), og to-gruppe-modellen med
  aldrig-trænede nederst uden dato-sortering ovenover.
- **Ejerbeslutning:** rækkefølgen inden for gruppen uden historik var ikke ejerens valg — den er
  builderens og står i `owner_decisions.md` under LST-05.
- **Acceptkriterier adresseret:** ingen. Handoffen stillede LST-05 som spørgsmål, ikke som
  kriterium; REVIEW skal derfor sammenligne mod ejerbeslutningen, ikke mod en AC.
- **Filer ændret:** `TrainingProgramListScreen.kt`
- **Verifikation:** build + tests grønne. **Ingen test dækker sorteringen** — den lever i
  composable'en, ikke i ViewModel'en, og er derfor uden for det testede lag.
- **Resterende risiko:** Rækkefølgen kan nu ændre sig mellem to besøg, hvilket koster den stabile
  position en træt bruger kunne lære. Det er prisen ejeren valgte. På ejerens egne data flytter
  kun PPL/UL Hybrid (1mo) sig — de fem øvrige har ingen historik og står alfabetisk som før.

## Ikke behandlet

| ID | Status | Hvorfor |
| --- | --- | --- |
| LST-02 | `CLOSED` | Ejeren accepterede placeringen som en konsekvens af listeformen; LOG-fanen er indgangen til dagens træning. Se `owner_decisions.md`. Lukket, ikke parkeret. |
| LST-04 | `SKIPPED` | Tilbagepil på nav-rod er app-bredt og noteret mod gentagelse, ikke et fund på denne skærm. |
