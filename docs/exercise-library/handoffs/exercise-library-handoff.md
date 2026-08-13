<!-- version: 1 -->

# HANDOFF — Exercise Library

- **Screen name:** Exercise Library
- **Slug:** `exercise-library`
- **Kilde:** `ui/screens/training/exercises/library/ExerciseLibraryScreen.kt` + `ExerciseLibraryViewModel.kt`
- **Dato:** 2026-08-13 (screenshots taget 08:16–08:17 samme dag)
- **Runde:** 1 af 3

---

## 0. Input-status

| Punkt | Status |
| --- | --- |
| Enheds-konfidens | **Middel.** Screenshots er ægte enheds-captures, men leveret som filer — ikke hentet af denne runde. |
| ADB-status | **Ikke brugt.** Ejeren bad udtrykkeligt om at telefonen ikke røres. Ingen `adb devices`, ingen `wm size/density`. |
| Screenshot-status | 8 filer, alle 1080×2400 px, PNG. Se inventaret nedenfor. |
| UI-dump-status | **Ingen.** Der findes ingen `dump-*.xml` for denne skærm. Alle påstande om `bounds`, `content-desc`, `clickable` og `enabled` er læst i KILDEN, ikke i accessibility-træet. |
| Skærmstørrelse | 1080×2400 px = **392,7 × 872,7 dp** |
| Density | **2,750 px/dp** — udledt, ikke antaget: muskel-sheetets rækker måler 154 px mod token `PrimaryActionHeight` = 56dp (2,750), og listerækkerne måler 157 px mod `SetRowHeight` 56dp + 1dp divider (2,754). To uafhængige tokens er enige. |
| Offline-test | **Nej.** Kræver enheden. |
| dynamicColor | **Slået fra** (`IronLogTheme(dynamicColor = false)`, ingen override). Hex-baserede kontrastpåstande er derfor gyldige. Bekræftet i pixels: baggrund måler `#0F0F0F` / `#E9ECF1` og gruppeheader `#262626` / `#F3F4F6` — præcis skemaernes `background` og `surfaceVariant`. |

### Usikkerheder og huller

- Filerne er PNG, men pixlerne har været igennem en JPEG: telefonens galleri leverede dem som JPEG, og de er senere konverteret. Komprimeringens artefakter er altså stadig i billedet — de er bare gemt tabsfrit nu. På flader er afvigelsen målt til ≤1 pr. kanal (FAB'ens fyld måler `#6B7380` mod token `#6B7280`); på tynde streger og antialiaseret tekst er den større, og hvor det betyder noget, står både den målte og den token-forudsagte værdi. Alle mål i dette dokument er taget på JPEG-udgaven og genbekræftet efter konverteringen: PNG'erne er pixel-identiske med de filer der blev målt (maks. kanalafvigelse 0), så intet tal herunder er flyttet.
- **Muskel-sheetet findes kun i lyst tema.** Brand-sheetet findes i begge, men på to FORSKELLIGE øvelser (mørk = 45° Leg Press, 3 brands; lys = Leg Extension, 4 brands) — de er ikke et parret før/efter-sæt.
- **Otte tilstande er slet ikke fotograferet** og er analyseret på tokens alene: loading-skeleton, `loadFailed`, de tre tomme tilstande, selection mode, swap mode og batch-add. Se afsnit 7.
- Ingen TalkBack-kørsel, ingen large-text-kørsel, ingen first-run.

### Screenshot-inventar

| Fil | Tilstand |
| --- | --- |
| `screenshots/exercise-library-liste-top-moerk-foer.png` | Liste, top, mørkt tema, ingen filtre |
| `screenshots/exercise-library-liste-top-lys-foer.png` | Samme, lyst tema |
| `screenshots/exercise-library-brandsheet-moerk-foer.png` | Brand-picker, 45° Leg Press (3 brands), mørkt |
| `screenshots/exercise-library-brandsheet-lys-foer.png` | Brand-picker, Leg Extension (4 brands), lyst |
| `screenshots/exercise-library-raekkemenu-moerk-foer.png` | Rækkens ⋮-menu (Add Favorite / Edit / Delete), mørkt |
| `screenshots/exercise-library-raekkemenu-lys-foer.png` | Samme, lyst |
| `screenshots/exercise-library-muskelsheet-lys-foer.png` | Muskelfilter-sheet, lyst |
| `screenshots/exercise-library-filter-barbell-lys-foer.png` | Barbell-filter aktivt, tre grupper med split-tællere |

Filerne lå oprindeligt i `docs/Exercise-library/` med kameraets tidsstempel-navne. De er flyttet til
`docs/exercise-library/screenshots/` og navngivet efter tilstand, jf. fil-konventionen i CLAUDE.md.
De blev leveret som `.jpg` og konverteret til `.png` 2026-08-13, så hele mappen — før som efter —
har ét format.

---

## 1. Executive summary

**Score: 3,5 af 5.**

Skærmen er solidt bygget der hvor nogen har set på den: rækkerne har rigtige tokens, tælleren skelner
filtreret fra total, tre forskellige tomme tilstande er skrevet og begrundet i koden, og både
`loadFailed` og skeleton-tilstanden findes — hvilket er mere end de fleste lister i denne app har.
Kontrasten på alt der er tekst i selve listen er høj i begge temaer (17,42:1 og 14,97:1 på titlerne).

De alvorlige fund ligger alle sammen ét sted: **på skærmens filtre — de tre kontroller der findes
for at gøre et bibliotek på 100+ øvelser brugbart, og som alle tre skjuler noget de burde vise.**
Muskel-sheetet skjuler halvdelen af sine valg bag en usynlig kant, chip-rækken renderer sit fjerde
filter med 1,30:1, og udstyrsfiltrene dækker tre af syv `EquipmentType`-værdier.

**Værste blocker: EL1.** Muskelfilterets sheet viser seks af tolv muskelgrupper og ser afsluttet ud.
Alle seks skjulte er underkrop, core og underarme — inklusive QUADS, som står på skærmen bagved.

---

## 2. Ergonomi (Fitts, Hoober)

Alle mål er px omregnet ved 2,750 px/dp og målt på `exercise-library-liste-top-lys-foer.png`
medmindre andet står.

| Element | Målt | Krav | Vurdering |
| --- | --- | --- | --- |
| Listerække, pitch | 157 px = **57,1dp** (56dp række + 1dp divider) | ≥48dp | OK |
| Søgefelt | `heightIn(min = PrimaryActionHeight)` = **56dp** | ≥48dp | OK, korrekt prioriteret som skærmens anker |
| Filter-chip | `ChipMinHeight` = **38dp** | ≥48dp M3 | Under gulvet i højden. M3's `minimumInteractiveComponentSize` løfter hit-rect til 48dp; **[UMÅLT]** uden dump |
| ⋮ pr. række | Tegnet state layer **40dp**, glyf 20dp, centrum x=982 px = **357dp** | 48dp | Se EL9 |
| FAB | **172,4 × 48,0dp**, x 204,4–376,7dp, y 681,5–729,1dp | ≥48dp | OK i sig selv |
| FAB → navigationsbar | 45 px = **16,4dp** | ≥8dp | OK |
| Sheet-række (muskel/brand) | **56,0dp**, 8,4dp mellemrum | ≥48dp | OK |

**Thumb zone.** Skærmens tyngdepunkt er rigtigt: FAB og navigationsbar ligger i nederste tredjedel,
listen scroller under tommelfingeren. Men de tre kontroller der styrer hvad listen overhovedet viser
— søgefelt og chips — ligger 165–195dp fra bunden, altså i den zone der kræver at telefonen flyttes
i hånden. Det er en bevidst og almindelig afvejning for en søge-liste, og den bliver ikke foreslået
ændret; den er nævnt fordi den forklarer hvorfor EL2's skjulte chips koster mere end deres størrelse
antyder.

**Occlusion.** FAB'ens fodaftryk (x 204,4–376,7dp) overlapper ⋮-kolonnen (337–377dp) fuldstændigt.
Målt på det lyse liste-screenshot ligger række 8's ⋮-centrum i (357dp, 687,5dp) — inde i FAB'ens
rektangel. Se EL3.

---

## 3. Kognitiv belastning

**Hicks lov.** Filterrækken tilbyder fem chips, hvoraf tre er samme dimension (udstyr) udtrykt som
tre uafhængige boolske kontroller der i praksis er gensidigt udelukkende (koden nulstiller den
forrige). Det er tre valg hvor der er ét, og de fylder den plads der får de sidste to til at ligge
uden for skærmen. Til sammenligning er `EquipmentType` en enum med **syv** værdier — CABLE,
BODYWEIGHT, KETTLEBELL og BAND har ingen chip overhovedet, og listen viser øvelser med Bodyweight
(Sissy Squat) som derfor ikke kan filtreres frem.

**Millers lov.** Rækkerne er korrekt chunked: navn på linje 1, "Machine · 3 brands" på linje 2 —
kategori og antal i samme åndedrag. Gruppeheaderen "QUADS 16 exercises" og dens filtrerede form
"2 / 16 exercises" er en af de bedre detaljer på skærmen: den svarer på "filtrerede jeg noget væk"
uden at man skal huske hvad der stod før.

**Visuelt hierarki.** Titel (bodyLarge Bold, `onSurface`) over undertekst (12sp Medium,
`onSurfaceVariant`) over en 1dp divider — rent og roligt. Gruppeheaderen bryder rytmen med
`surfaceVariant` og primær-farvet label, hvilket er nok til at læse som en sektion.

**Glanceability — hvor det svigter.** To rækker der ser fuldstændig ens ud gør to forskellige ting:
"45° Leg Press / Machine · 3 brands" åbner et ark, "Leg Press / Machine · Matrix" navigerer til
øvelsen. Forskellen står i underteksten, i 12sp, som det sidste ord på linjen. Se EL6.

---

## 4. HCD-analyse

**User intent.** Skærmen tjener tre forskellige intentioner med ét layout: browse (find en øvelse og
åbn den), pick (vælg øvelser til et program — `isBatchAddMode`), og swap (erstat én øvelse —
`isSwapMode`). De to sidste er kun fotograferet gennem koden. Skiftet er velbygget: topbaren skifter
titel, rækkerne får indikatorer, og brand-arket toggler i stedet for at navigere.

**Error prevention.** Sletning er beskyttet af `IronLogConfirmDialog` med en tekst der siger hvad
der forsvinder ("This exercise and all associated history will be removed"). Det er rigtigt gjort.

**Feedback — skærmens største strukturelle hul.** `SnackbarHost` er monteret i Scaffoldet med en
`SnackbarHostState` som **intet i filen nogensinde poster til**. Samtidig leverer NavHosten
`savedExerciseName` (læst af `EditExercise`-skærmens `savedStateHandle`) og `onConsumeSavedExercise`
til composablen — og **ingen af de to parametre bliver læst i funktionens krop.** Konsekvensen: man
opretter en øvelse, lander tilbage i biblioteket, og der sker synligt ingenting; den nye øvelse er
sorteret ind alfabetisk under en muskelheader man måske ikke kigger på. Samme tavshed ved sletning
(som er en `softDelete` — altså teknisk fortrydelig, men uden nogen vej tilbage i UI'et) og ved
favorit-toggle. Se EL4.

**Systemstatus.** Loading har et rigtigt skeleton, og kommentaren i koden viser at det er tænkt
igennem (debounce(300) garanterer strukturelt at ventetiden findes). `loadFailed` har sin egen
tilstand der siger "Your library is still saved" i stedet for at invitere til at genskabe et intakt
bibliotek. Begge er stærke — og ingen af dem er nogensinde blevet set på en skærm.

**Accessibility.** Blandet, og blandingen ser ud til at være historisk: stjernen på en enkelt-række
har `contentDescription = "Favourite"` med en kommentar om hvorfor (LB2), mens den identiske stjerne
på en variantgruppe-række 165 linjer længere nede har `null`. ⋮ hedder "More options" på den ene
rækketype og "Options" på den anden. Se EL7.

---

## 5. Styrkeløft-evaluering

Skærmen bærer ingen løftetal — ingen vægt, reps, RPE eller 1RM — så genskin-kravet på ≥7:1 for
kritiske tal gælder kun tælleren i gruppeheaderen (badge: 5,49:1 lyst / 8,10:1 mørkt) og den er ikke
et tal man handler på under et sæt.

Den relevante domænekontekst er en anden: **det her er skærmen man står i mellem to sæt** når
programmet skal have en ekstra øvelse eller en maskine er optaget og skal swappes. Det er den
kontekst der gør EL1 og EL2 dyre — filtre er præcis det man rækker ud efter, når man ikke gider
scrolle 100 øvelser med én hånd og en pumpet underarm — og det er også den kontekst der gør EL4 dyr:
efter et swap eller et batch-add får man ingen kvittering på at det skete.

Enhåndsbetjening: listen og FAB'en er inden for rækkevidde, chips og søgefelt er ikke. Se afsnit 2.

---

## 6. Prioriteret action-tabel

| ID | Severity | Screen/Component | Problem | Specification | Success metric |
| --- | --- | --- | --- | --- | --- |
| EL1 | HIGH | Muskelfilter-sheet | 6 af 12 valg usynlige bag en 380dp-cap der lander 4,4dp efter sidste hele række; ingen delvis række, ingen scroll-indikator, 75,6dp tom sheet nedenunder | Fjern eller flyt caps så mindst 16dp af næste række er synlig ved åbning | På et nyt capture er en 7. rækkes overkant synlig; alle 12 valg kan nås |
| EL2 | HIGH | Filter-chip-række | 4. chips label måler **1,30:1** (mørk, målt) fordi 50,5dp fade dækker hele det synlige udsnit; 2 af 5 chips uden for skærmen; 4 af 7 `EquipmentType` har slet ingen chip | Ejerbeslutning mellem A (sæt `fadeWidth`) og B (saml udstyr i én dropdown-chip som "Muscle: All") | Ingen chip-label under 4,5:1 i nogen af temaerne; alle udstyrstyper i data kan filtreres |
| EL3 | MEDIUM | FAB vs liste | Udvidet FAB (172,4dp bred) dækker ⋮-kolonnen permanent — den re-ekspanderer i samme øjeblik fingeren slipper | Kollaps ved scroll væk fra toppen og BLIV kollapset (M3-mønster). Delt helper — se skyggerisici | Ved liste scrollet ned er FAB'ens fodaftryk ≤56dp bred på nyt capture |
| EL4 | MEDIUM | Hele skærmen | `SnackbarHost` monteret men aldrig postet til; `savedExerciseName` + `onConsumeSavedExercise` leveret af NavHost og aldrig læst; sletning uden fortryd | Kvitter for gem, sletning og favorit. Sletning er `softDelete` → giv "Undo" | Tre snackbars observeret; sletning kan fortrydes |
| EL5 | MEDIUM | Muskel-sheetets rækker | Rækkefladen mod arket måler **1,10:1** lyst / **1,15:1** mørkt — tap-targetet har ingen synlig kant. Brand-arket på samme skærm har 1dp `outlineVariant` | Giv muskel-rækkerne samme kant som brand-kortene | Kant ≥3:1 mod arkets flade i begge temaer |
| EL6 | MEDIUM | Række vs variantgruppe | Ét glyf, to adfærd: ⋮ åbner menu på enkelt-række og brand-ark på gruppe-række. Rækkerne er visuelt identiske | Giv gruppe-rækken et eget trailing-affordance | To rækketyper kan skelnes uden at læse underteksten |
| EL7 | LOW | `FlatVariantGroupRow` | Favorit-stjernen har `contentDescription = null`; identisk stjerne på enkelt-række har "Favourite". ⋮ hedder "Options" hhv. "More options" | Ensret begge til enkelt-rækkens formulering | TalkBack læser samme sætning for samme tilstand |
| EL8 | LOW | Favorit-toggle | Rækken sorteres til toppen af sin gruppe under fingeren, uden varsel | Dækkes af EL4's snackbar; ingen selvstændig ændring | Handlingen kan forklares uden at genfinde rækken |
| EL9 | LOW | `RowTrailingIconButton` | `size(48.dp).padding(start = 8.dp)` giver et **tegnet** 40dp state layer i en 48dp kasse; kommentaren lover 48dp target + 8dp luft | **[UMÅLT]** — mål hit-rect på enheden før noget ændres | Dump viser ⋮-node ≥48×48dp, ellers rettes rækkefølgen |
| EL10 | LOW | ⋮-menu, lyst tema | "Delete Exercise" måler **4,39:1** (`#DC2626` på `#F3F4F6`, målt i pixels) — under 4,5:1, klarer kun barren via 14sp-bold-undtagelsen | Ejerbeslutning: lad stå eller flyt til `SignalRedOnTintLight` | Hvis ændret: ≥4,5:1 uden undtagelse |

---

## 7. Detaljerede specifikationer

### EL1 — Muskelfilter-sheetet har en falsk bund

**Hvad/hvor.** `ExerciseLibraryScreen.kt`, muskelfilter-`ModalBottomSheet`, den indre `LazyColumn`
med `heightIn(max = 380.dp)`.

**Målt evidens** (`exercise-library-muskelsheet-lys-foer.png`):

| Måling | Værdi |
| --- | --- |
| Rækkehøjde | 154 px = **56,0dp** (= `PrimaryActionHeight`) |
| Mellemrum | 23 px = **8,4dp** |
| Pitch | 177 px = **64,4dp** |
| Synlige rækker | **6** — All Muscle Groups, Chest, Back, Shoulders, Biceps, Triceps |
| Listens synlige udstrækning | y 1159–2192 px = **375,6dp** |
| Cap | **380dp** → 4,4dp ubrugt |
| 7. række | Begynder 23 px under viewportens kant. **0 px synlig.** |
| Tom sheet under sidste række | y 2192–2400 px = **75,6dp**, målt hvid (`#FFFFFF`) hele vejen |

**Problemet.** 380dp rummer præcis 6 rækker af 64,4dp med 4,4dp til overs. Der er derfor ingen halv
række der stikker frem, ingen scrollbar, og 75,6dp blank sheet under den sidste række. Listen ser
færdig ud ved Triceps. `MuscleGroup` har 11 værdier, så de skjulte er **QUADS, HAMSTRINGS, GLUTES,
CALVES, CORE, FOREARMS** — hele underkroppen. På det screenshot der findes, står QUADS på skærmen
bagved arket.

**Måltilstand.** Ved åbning skal det være synligt at listen fortsætter, uden at brugeren skal
gætte-swipe. Mindst 16dp af den 7. række skal være synlig.

**Acceptkriterier.**

- AC1: På et nyt capture af arket er der pixels fra en 7. række under Triceps' underkant.
- AC2: Ingen ny scroll-gestus er nødvendig for at OPDAGE at der er mere — kravet lukkes på ét
  screenshot af arket i sin åbningstilstand, ikke på et scrollet.
- AC3: Alle 11 muskelgrupper + "All Muscle Groups" kan nås.
- AC4: Arket vokser ikke ud over skærmen; captures i BEGGE temaer.

**Skyggerisici.** Fjernes cap'en helt, bliver arket næsten fuldskærm (12 × 64,4dp = 773dp mod 873dp
skærm) og dækker den liste man filtrerer — acceptabelt for et modalt ark, men det skal ses, ikke
antages. Et to-kolonne-grid ville løse pladsen men bryder med brand-arkets én-kolonne-rækker
20dp derfra.

### EL2 — Fjerde filter-chip renderes ulæselig, og fire udstyrstyper mangler

**Hvad/hvor.** Chip-`LazyRow` i topbar-kolonnen, med `scrollAwareFadeEdges(background, …)`.

**Målt evidens** (`exercise-library-liste-top-moerk-foer.png`):

| Måling | Værdi |
| --- | --- |
| Chip-rækkens bredde | 393 − 2×16dp = **361dp** = 993 px |
| `fadeFraction` | 0,14 (default) → fade = **50,5dp** = 139 px |
| Synligt af 4. chip ("Du…") | ca. 30dp — **100% inde i fade-gradienten** |
| Label ved x=1012 px, målt | `#27282A` mod `#0F0F0F` = **1,30:1** |
| Samme label forudsagt af tokens | `#9CA3AF` @ 18% over `#0F0F0F` = `#282A2C` = **1,33:1** |
| Samme label uden for fade (x≈770 px) | `#9EA2AB` = **7,49:1** |
| Lyst tema, forudsagt | `#374151` @ 18% over `#E9ECF0` = **1,35:1** (probes på stedet gav ren baggrund) |

Forudsigelsen fra tokens og den målte pixel er enige inden for ét trin. Det er ikke JPEG-støj —
det er fade-gradienten der spiser hele den synlige del af chippen.

`FadeEdges.kt` beskriver præcis denne fejl (LX20, log-skærmens muskelstribe) og har allerede en
`fadeWidth`-parameter til den. Dette kaldsted bruger den ikke.

**Dertil:** `EquipmentType` har 7 værdier (BARBELL, DUMBBELL, CABLE, MACHINE, BODYWEIGHT,
KETTLEBELL, BAND). Tre har en chip. Listen viser Bodyweight-øvelser der ikke kan filtreres frem.

**Måltilstand — ejerbeslutning mellem to veje.**

- **A (minimal):** send `fadeWidth = 16.dp` på dette kaldsted. Fader kanten uden at æde labelen.
  Løser IKKE de manglende udstyrstyper, og de to sidste chips ligger stadig uden for skærmen.
- **B (anbefalet, strukturel):** erstat de tre udstyrs-chips med ÉN dropdown-chip efter samme mønster
  som "Muscle: All" — `Equipment: All ▾` der åbner et ark med alle syv typer. Chip-rækken går fra
  fem til tre kontroller, Hicks-belastningen falder, alle udstyrstyper bliver tilgængelige, og
  spørgsmålet om fade forsvinder hvis de tre chips kan være der uden scroll.
  Målt: de tre nuværende venstre chips fylder ca. 302dp + 16dp mellemrum af 361dp; en
  `Equipment: All ▾` er bredere end `Barbell`, så **builder skal måle om tre chips faktisk går
  fri af kanten** — gør de ikke, skal A anvendes oveni.

**Acceptkriterier.**

- AC1: Ingen chip-label på skærmen måler under 4,5:1 mod baggrunden, i BEGGE temaer, målt på
  screenshot.
- AC2: (kun ved B) Hver `EquipmentType` der findes i brugerens data kan vælges som filter.
- AC3: Er der stadig chips uden for skærmen, er kanten stadig markeret — fade må ikke fjernes helt.

**Skyggerisici.** En smal fade er et svagere "der er mere"-signal. Det er den rigtige afvejning her:
et signal der koster indholdet det peger på, er ikke et signal.

### EL3 — FAB'en dækker rækkens ⋮ og folder sig ud igen med det samme

**Målt evidens** (`exercise-library-liste-top-lys-foer.png`, identisk geometri i mørk):

- FAB: **172,4 × 48,0dp**, x 204,4–376,7dp, y 681,5–729,1dp.
- ⋮-kolonne: tegnet 40dp state layer, centrum x = 357dp → x 337–377dp.
- Række 8 ("Sissy Squat"): y-bånd 659–716dp, ⋮-centrum (357dp, 687,5dp) → **inde i FAB'en**.
- Navigationsbarens overkant: y = 2050 px = 745,5dp. FAB'ens underkant har 16,4dp luft.

**Mekanismen.** `rememberCollapsingFabExpandedState` returnerer
`!listState.isScrollInProgress || firstVisibleItemIndex == 0`. FAB'en er altså kun kollapset MENS
en scroll er i gang og ekspanderer i samme øjeblik fingeren slipper — altså netop når brugeren
rækker ud efter en række. Det er hviletilstanden, ikke en overgang.

**Måltilstand.** M3's mønster: udvidet ved toppen, kollapset når listen er scrollet væk fra toppen,
uafhængigt af om en scroll er i gang.

**Acceptkriterier.**

- AC1: Screenshot af listen scrollet ned viser en FAB hvis fodaftryk er ≤56dp bred.
- AC2: Screenshot af listen ved toppen viser den stadig udvidet med sin label.
- AC3: Listens sidste række kan nås med sin ⋮ fri af FAB'en (`contentPadding` 108dp dækker det i dag
  — verificér at det stadig gælder).

**Skyggerisici — læs denne før du retter.** `rememberCollapsingFabExpandedState` har **tre**
kaldsteder: denne skærm, `ProgramBuilderScreen` og `TrainingProgramListScreen`. De to sidste er
dokumenteret under `docs/program-builder/` og `docs/program-list/` — en anden agents
skærme. At ændre helperen ændrer tre skærme på én gang. Enten tages det som en bevidst
tværgående beslutning (ejerens), eller også får helperen en parameter så kun denne skærm flytter
sig. Vælg ikke selv.

### EL4 — Skærmen kvitterer ikke for noget

**Målt evidens** (kildelæsning, `ExerciseLibraryScreen.kt`):

- Linje 124: `SnackbarHostState` oprettes. Linje 143: den monteres i `SnackbarHost`. Ingen anden
  linje i filen nævner den. **Der postes aldrig en snackbar.**
- Linje 113–114: `savedExerciseName` og `onConsumeSavedExercise` er parametre. Ingen anden linje i
  filen nævner dem. NavHosten (`TrainingProgramNavHost.kt` linje 150–165) henter navnet fra
  `EditExercise`-skærmens `savedStateHandle` og sender det med. **Det bliver aldrig læst.**
- `confirmDelete()` kalder `softDeleteExercise` — rækken kan altså gendannes i data-laget, men der
  er ingen vej tilbage fra UI'et.

**Måltilstand.** Tre handlinger kvitteres: en øvelse er gemt (navnet med), en øvelse er slettet
(med Undo), en favorit er slået til/fra. `onConsumeSavedExercise` kaldes når kvitteringen er vist,
så den ikke gentages ved rotation.

**Acceptkriterier.**

- AC1: Screenshot af biblioteket umiddelbart efter at en øvelse er gemt viser en snackbar der nævner
  øvelsens navn.
- AC2: Screenshot efter en sletning viser en snackbar med en Undo-handling, og øvelsen er tilbage i
  listen efter at den er trykket.
- AC3: Snackbaren dækker ikke FAB'en eller navigationsbaren (`SnackbarHost` har allerede 16dp +
  `navigationBars`-inset — verificér på billedet).

**Skyggerisici.** En snackbar per favorit-toggle kan blive støjende, hvis man stjernemarkerer flere
i træk. Hvis det viser sig sådan, er favorit-delen den der skal falde — ikke sletningen.

### EL5 — Muskel-sheetets rækker har ingen kant

**Målt evidens.** Pixelprobe i `exercise-library-muskelsheet-lys-foer.png`: arkets flade måler
`#FFFFFF` (500, 1330), rækken `#F3F4F6` (500, 1400).

| Tema | Række mod ark | Krav (WCAG 1.4.11) |
| --- | --- | --- |
| Lys | `#F3F4F6` mod `#FFFFFF` = **1,10:1** | 3:1 |
| Mørk | `#262626` mod `#1A1A1A` = **1,15:1** (token, ikke fotograferet) | 3:1 |

Brand-arket 20dp derfra tegner sine kort med `BorderStroke(1.dp, outlineVariant)` — samme app, samme
skærm, samme slags valgliste, to forskellige svar på hvordan et tap-target markerer sig. Bemærk at
`outlineVariant` selv kun måler 2,53:1 / 2,26:1 (dokumenteret i `Theme.kt`, bevidst under 3:1 for
række-dividers) — så en ren kopi af brand-arkets kant løfter muskel-arket fra 1,10 til 2,53, ikke
til 3. Det er en forbedring, ikke en opfyldelse, og forskellen skal siges højt frem for at blive
rapporteret som PASS.

**Acceptkriterier.**

- AC1: Muskel-arkets rækker har en kant der måler ≥3:1 mod arkets flade i BEGGE temaer, målt.
- AC2: Den valgte række er stadig entydigt skelnelig fra de ikke-valgte (fylden er `primaryContainer`
  i dag — kanten må ikke gøre de to sværere at skelne).
- AC3: Brand-arket og muskel-arket bruger samme recept efter ændringen.

### EL6 — To rækketyper, ét udseende, to adfærd

**Evidens** (kilde + `exercise-library-liste-top-*-foer.png`). `ExerciseListItem.Single` og
`ExerciseListItem.VariantGroup` tegnes af hver sin composable, men med samme `IronLogRow`, samme
titeltypografi og samme trailing `⋮`. Forskellene er:

| | Enkelt-række | Gruppe-række |
| --- | --- | --- |
| Undertekst | "Machine · Matrix" | "Machine · 3 brands" |
| Tryk på rækken | Navigerer til øvelsen | Åbner brand-ark |
| Tryk på ⋮ | DropdownMenu: Favorite / Edit / Delete | **Åbner brand-ark** (samme som rækken) |
| ⋮ content-desc | "More options" | "Options" |

Der findes ingen vej til Favorite/Edit/Delete fra gruppe-rækken selv; man skal ind i arket og bruge
det enkelte brands ⋮. Det er en rimelig model — men den er ikke aflæselig, og ⋮-glyffen lover en
menu den ikke leverer.

**Måltilstand.** Man kan se på en række om den åbner en øvelse eller en liste, uden at læse
underteksten til ende.

**Acceptkriterier.**

- AC1: Gruppe-rækkens trailing-affordance er ikke identisk med enkelt-rækkens (chevron, tælle-badge
  eller andet der betyder "der er flere herinde" — builderens valg, men det skal være ét valg brugt
  konsekvent).
- AC2: Et screenshot med både en gruppe-række og en enkelt-række i samme billede viser forskellen.
- AC3: Content-description på begge rækketypers trailing-kontrol beskriver hvad den GØR.

### EL7 / EL9 / EL10 — små, præcise

- **EL7:** `FlatVariantGroupRow`'s stjerne har `contentDescription = null`. Enkelt-rækkens har
  "Favourite" med en kommentar om hvorfor det ikke må være null. Samme tilstand, samme betydning.
  AC: begge læses ens af TalkBack; verificeres på dump, ikke på billede.
- **EL9 [UMÅLT]:** `Modifier.size(48.dp).padding(start = 8.dp)` på `RowTrailingIconButton` giver et
  tegnet state layer på 40dp inden i en 48dp kasse — bekræftet på skærmen (glyf-centrum 357dp =
  16dp margin + 48dp kasse − 8dp padding − 20dp halv). Om Compose' minimum-touch-target udvider
  hit-rect til 48dp kan ikke afgøres uden et dump. **Builder må afvise dette ID med en måling.**
- **EL10:** "Delete Exercise" måler `#DC2625` (målt) på menufladen `#F3F4F6` (målt) = **4,39:1**.
  Under 4,5:1-gulvet for normal tekst; klarer 3:1-grænsen for 14sp bold. Mørkt tema: 5,96:1 mod
  `#1F1F1F`. Ejerbeslutning om det skal flyttes til `SignalRedOnTintLight` (`#991B1B`).

---

## 8. State-gaps

Tilstande markeret **ikke fotograferet** er analyseret på tokens og kilde alene. Det er hensigten,
ikke en undskyldning: de findes ikke i brugerens data lige nu, og det er ofte dér de værste fund
ligger.

| Tilstand | Findes? | Status |
| --- | --- | --- |
| Loading | Ja — `ExerciseListSkeleton` | **Ikke fotograferet.** Skeletonet tegner 3 grupper × 4 rækker uden trailing-element og uden divider; den rigtige række er 57dp høj, skeleton-rækken har ingen fast højde. Risiko for et hop når data lander — [UMÅLT], kræver capture |
| Error | Ja — `loadFailed` → "Could not load exercises" med Try again | **Ikke fotograferet.** Kan kun fremkaldes ved at få repository til at kaste |
| Empty (bibliotek tomt) | Ja — "No exercises yet" | **Ikke fotograferet.** Kan ikke nås i ejerens data uden at slette alt |
| Empty (filter tomt) | Ja — "No matching exercises" + Clear filters | **Ikke fotograferet.** Kan nås: skriv volapyk i søgefeltet |
| Empty (favoritter ustartet) | Ja — LB1-grenen | **Ikke fotograferet.** Kræver nul favoritter |
| Ikon i tomme tilstande | — | Målt: `onSurfaceVariant` @0,5 = **2,73:1** mørk / **2,51:1** lys. Under 3:1, men ikonet er dekorativt (`contentDescription = null`) og titlen bærer betydningen → ikke et fund |
| Offline | Ikke relevant | Skærmen læser kun lokal Room-data |
| Extreme values | Delvist | Lange øvelsesnavne er `maxLines = 1` + ellipsis på både titel og undertekst. Ikke set med et rigtigt langt navn |
| Dark mode | Ja | Fotograferet for liste, brand-ark og rækkemenu. **Muskel-ark mangler i mørkt** |
| Large text | Ukendt | Ikke testet. Rækken er `heightIn(min=56dp)` og vokser, men chippen er `heightIn(min=38dp)` med en label der ikke kan wrappe |
| TalkBack | Ukendt | Ingen dump. Kendte huller er EL7 |
| Selection mode | Ja | **Ikke fotograferet.** Målt på tokens: deaktiveret "ADD (0)" = 2,41:1 lyst / 3,36:1 mørkt — læser som deaktiveret i begge, intet fund. Aktiveret label = 5,17:1 / 4,73:1 |
| Swap mode | Ja | **Ikke fotograferet.** Titel "SELECT TO SWAP", enkeltvalg med radio-indikator |
| First-run | Nej | Ingen onboarding; nyt bibliotek er præ-seeded, så "No exercises yet" ses formentlig aldrig |

---

## 9. Verifikationsplan

1. Builder implementerer efter denne spec og logger hvert ID i
   `docs/exercise-library/implementation_log.md` — også dem der fravælges.
2. Ejeren (eller den agent der får lov at røre telefonen) henter de captures der står i
   `docs/exercise-library/review-evidence.md`. **Hver fil skal findes før QA køres.**
3. QA kører mod diff + kode fra disk + før/efter-billeder og bygger reelt
   (`testDebugUnitTest` + `assembleDebug`).
4. Reviewer måler igen på efter-billederne og skriver en nummereret forskelsliste.
5. EL1, EL2, EL5 og EL10 lukkes på MÅLINGER, ikke på et blik. EL7 og EL9 kan kun lukkes på et
   UI-dump.

---

## 10. Åbne issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
| EL1 | ÅBEN | HIGH | Muskel-sheet skjuler 6 af 12 valg bag en falsk bund | Builder implementerer; luk på capture af arket |
| EL2 | ÅBEN | HIGH | 4. chip-label 1,30:1; 4 af 7 udstyrstyper mangler filter | **Ejerbeslutning A eller B** før implementering |
| EL3 | ÅBEN | MEDIUM | FAB dækker ⋮ og re-ekspanderer ved fingerslip | **Ejerbeslutning:** delt helper rammer 3 skærme |
| EL4 | ÅBEN | MEDIUM | Ingen kvittering; snackbar-host og saved-name er død kode | Builder implementerer |
| EL5 | ÅBEN | MEDIUM | Muskel-sheetets rækker har 1,10:1 kant | Builder implementerer; luk på måling i begge temaer |
| EL6 | ÅBEN | MEDIUM | Gruppe- og enkelt-række ser ens ud, opfører sig forskelligt | Builder vælger affordance |
| EL7 | ÅBEN | LOW | Favorit-stjerne uden content-description på gruppe-række | Builder implementerer; luk på dump |
| EL8 | ÅBEN | LOW | Favorit-toggle flytter rækken uden varsel | Dækkes af EL4 |
| EL9 | ÅBEN | LOW | ⋮ tegnet 40dp i 48dp kasse — hit-rect [UMÅLT] | Mål på dump før ændring |
| EL10 | ÅBEN | LOW | "Delete Exercise" 4,39:1 i lyst tema | **Ejerbeslutning** |
| EL-N1 | NOTE | 0 | Kommentaren over `FlatVariantGroupRow` kalder den "Pre-existing død kode … ingen call-site" — den kaldes fra linje 456 | Ret kommentaren i samme runde som EL6 |
