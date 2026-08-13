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

## [2026-08-13 07:55] - FIX efter REVIEW: `program-list` (#LST-01) — tredje forsøg

- **Status:** `VERIFIED` på enheden
- **Hvad reviewet fandt:** den første implementering var FAIL, ikke PASS. `uiautomator`-dumpet
  viste tre noder på FAB'ens bounds:
  - `View clickable="true" focusable="true" content-desc=""` ← den TalkBack lander på
  - `View clickable="false" focusable="false" content-desc="Create Program"` ← navnet
  - `Button clickable="false" content-desc=""`

  Navnet lå altså på en node en skærmlæser aldrig stopper på. `NAF="true"` var forsvundet, fordi
  heuristikken nøjes med en efterkommer — så acceptkriteriet bestod på en navnløs knap.
- **Forsøg 2 (forkastet):** beskrivelsen på en wrapper inde i `icon`-slottet. Den forsvandt
  fuldstændig fra træet. M3's `ExtendedFloatingActionButton` rydder semantikken på sit eget
  indhold — hvilket samtidig forklarer hvorfor label-teksten aldrig nåede træet til at begynde
  med, og dermed hele det oprindelige fund. NAF var stadig 0 i denne version, på en knap uden
  navn overhovedet.
- **Tilvalgt løsning (forsøg 3):** `Modifier.clearAndSetSemantics` på komponentens egen modifier,
  med `contentDescription`, `Role.Button` og `onClick` genskrevet. Det giver ÉN node. Touch er
  uberørt — `clearAndSetSemantics` ændrer kun hvad accessibility ser, ikke pointer input.
- **Målt efter (alle tre skærme):**

  | Skærm | Node |
  | --- | --- |
  | Programlisten | `android.widget.Button` click=true desc="Create Program" |
  | Biblioteket | `android.widget.Button` click=true desc="Create Exercise" |
  | Builderen | ikke målt — FAB'en er skjult når programmet er rent |

- **Filer ændret:** `IronLogButtons.kt`
- **Verifikation:** `./gradlew installDebug` grøn 07:54, og målingerne er taget mod netop den APK.
  **Testkørslen mangler:** en anden agent skriver i ni filer på log-skærmen, og `compileDebugKotlin`
  fejler i deres `CustomNumpad.kt` og `WorkoutCalendarScreen.kt`. Skal køres om når træet er frit.
- **Resterende risiko:** TalkBack er stadig ikke kørt af nogen. Noden har nu navn, rolle og
  klik-handling, hvilket er den rigtige form — men at høre den oplæst er en anden sag end at læse
  den i et dump. Builderens FAB er uverificeret af samme grund som altid: den kræver et ugemt
  program.
- **Lære:** acceptkriteriet var forkert formuleret og er rettet i handoffen. "Ingen NAF" bestod
  på to versioner, hvoraf den ene ikke havde noget navn i træet overhovedet.
