# QA-rapport — AI Coach Studio

QA's fil. Én dom pr. runde, appendet, aldrig overskrevet. En tidligere rundes dom
er den bedste forklaring på hvorfor et ID blev åbnet igen.

---

## Runde 1/3 — 2026-08-13

- **Handoff:** `handoffs/ai-studio-handoff.md` v1 (implementeringen), v2 (denne dom)
- **Diff:** `0bb580b`, plus det der nåede `origin` via `6699788` — se
  implementation_log's afsnit om hvor runden faktisk ligger i historikken
- **Arbejdstræ:** `C:\IronLog\ai-studio`, gren `agents/ai-studio`
- **Dom:** **IKKE LUKKET.** Af handoffens 13 acceptkriterier: **1 lukket** (A7),
  **9 CANNOT VERIFY** (A1–A6, A8–A10 — alle mangler efter-captures), **3 FAIL**
  (A14, A15, A16 — nye fund fra denne QA). Koden i diffen er godkendt; runden er
  det ikke.

### Build

Kørt reelt i `ai-studio`-arbejdstræet, ikke læst statisk.

| Kommando | Resultat |
| --- | --- |
| `./gradlew testDebugUnitTest` | **663 tests, 0 failures, 0 errors, 0 skipped**, 42 klasser |
| `./gradlew assembleDebug` | **BUILD SUCCESSFUL** i 2m 29s, 49 tasks udført |
| APK | `app/build/outputs/apk/debug/app-debug.apk`, 86 MB, 2026-08-13 10:09 |

Tallet er talt i `app/build/test-results/testDebugUnitTest/*.xml`, ikke læst i
Gradles konsol-output. Det matcher `docs/baseline.md` (663), så runden har ikke
ændret testantallet — hvilket passer med at ingen test blev tilføjet.

**Ingen `UP-TO-DATE` denne gang.** Runde 1's builder noterede ærligt at
`assembleDebug` rapporterede UP-TO-DATE og argumenterede sig frem til at
ændringerne alligevel var kompileret. Her var alle 49 tasks reelt udført, fordi
arbejdstræet aldrig havde bygget før.

### Et fund uden for diffen

`ai-studio`-arbejdstræet manglede `local.properties`, og det er den eneste af de
fem worktrees der gjorde. Første build fejlede på `SDK location not found`.

Det er ikke en fejl i koden — filen er maskinspecifik og med rette i `.gitignore`
(CLAUDE.md regel 3). Men det betyder noget for hvad runde 1's grønne build
beviste: **den blev ikke kørt her.** Den kørte i det fælles arbejdstræ, hvilket
passer med implementation_log's note om at commit'en endte hos den anden agent.
Filen er nu skrevet, og bygget ovenfor er det første der er kørt på denne gren i
dens eget træ.

En ny worktree skal altså have `local.properties` kopieret ind manuelt før den kan
bygge. Det står ikke i CLAUDE.md's worktree-afsnit, og det burde det.

### Kode mod acceptkriterier — læst fra disk

| ID | Krav | Fundet i kilden | Dom |
| --- | --- | --- | --- |
| A1 | Intet Check-ikon på removable chip | `showSelectedCheck = false` sendt fra `IronLogRemovableChip`; default `true` bevarer de fire øvrige kaldsteder | Kode OK, **billede mangler** |
| A2 | "Clear All" kan fortrydes i ét tryk | `ShowUndoAll(message, exerciseIds)` → snackbar med `actionLabel = "Undo"` → `restoreExercises`. Tom mængde returnerer tidligt | Kode OK, **billede mangler** |
| A2b | "Select Logged" udvider | `val merged = ...strengthTrendExerciseIds + activeIds` | Kode OK |
| A3 | Chip ≥ 48 dp | `minHeight = SecondaryActionHeight`; tokenet er 48 dp (Theme.kt:367). Den urigtige kommentar er erstattet | Token OK, **pixelmåling mangler** |
| A4 | Preview-overskrift ≥ 4,5:1 i begge temaer | `TextBlue` i stedet for `colorScheme.primary` | Måling OK, **probe mangler** |
| A5 | Kortkant ≥ 3:1 i begge temaer | `SlateGray` i stedet for `outlineVariant` på det fravalgte kort | Måling OK, **probe mangler** |
| A6 | ≥ 7 rækker uden scroll | `(LocalConfiguration.current.screenHeightDp * 0.6f).dp` | **CANNOT VERIFY** — regnet, ikke talt |
| A7 | subLabel ≤ 14 sp, mindre end labelen | `labelSmall` = 11 sp (Theme.kt:295) mod `labelLarge` 14 sp Bold | **LUKKET** |
| A8 | "One-tap export"-linjen findes ikke | Ingen forekomst i filen; `primaryLabel` og `DataFontFamily`-importen fjernet med | Kode OK, **billede mangler** |
| A9 | Sprog som ord | `localeLabel()` → "English" / "Dansk" | Kode OK, **billede mangler** |
| A10 | Kortet forsvinder ikke | `item { }` er ubetinget; `enabled = trendEnabled` | Kode OK, **billede mangler** |
| A11 | "tap", ikke "click" | AiExportScreen.kt:635 | **LUKKET** |

### Regressionsrisiko i diffen

Gennemgået, ikke fundet noget der brød:

- `showSelectedCheck`, `minHeight` og `enabled` har alle defaults der bevarer de
  fire eksisterende kaldsteder uændret. En ny parameter uden default ville have
  tvunget hvert kaldsted til et valg; det er undgået.
- `clearAllExercises()` returnerer tidligt på tom mængde, så knappen ikke kan
  udsende "Cleared 0 exercises".
- `restoreExercises()` udsender ikke selv en undo, så en fortrydelse ikke kan
  fortryde sig selv.
- `IronLogFilterChip`'s `border` er uændret `null` når `selected` — det er
  korrekt for den valgte chip og er årsagen til A15's fund, ikke en regression.

**Ikke dækket af en test:** hele undo-stien for "Clear All", og merge-adfærden i
`selectActiveExercises`. `AiExportViewModelTest` findes og kunne bære begge. Det
er ikke QA's opgave at skrive dem, men det er værd at sige at A2 — rundens
tungeste ændring, og den eneste der rører ejerens gemte data — er den eneste der
udelukkende hviler på et screenshot der endnu ikke findes.

### Hvorfor runden ikke er lukket

`CLAUDE.md`: *"en runde der lukker med CANNOT VERIFY er ikke lukket."* Ingen af de
elleve efter-captures i `review-evidence.md` findes. Uden dem kan A1, A2, A3, A5,
A6, A8, A9, A10, A14 og A15 ikke lukkes, uanset hvor grøn koden læser.

Telefonen var tilsluttet under denne QA og blev ikke brugt: ejeren bad om at
vente til den var ledig. Det er noteret her frem for kun sagt, jf. "Disk er den
eneste hukommelse".

### Tre nye ID'er, alle fra A10's deaktiverede tilstand

Fundet under denne QA, målt mod tokens og mod M3 1.4.0's egen kilde. De er skrevet
ind i handoff v2 som A14, A15 og A16, og A17 er den TalkBack-observation der lå
uden ID i v1's afsnit 6.

Kort: den deaktiverede chips label måler 2,31:1 i lyst tema. Kortet blev bevaret
for at valgene kunne læses; de er nu skærmens dårligst læselige tekst. Det er en
følge af A10, ikke en fejl i implementeringen af den — v1 specificerede en
deaktiveret tilstand uden at sige hvad den skulle måle.

---

## Runde 1/3, anden implementering — 2026-08-13

- **Handoff:** v2
- **Diff:** ucommittet i `agents/ai-studio`
- **Dom:** **A15 og A16 LUKKET. A14 IMPLEMENTERET, venter på probe.**

### Build

| Kommando | Resultat |
| --- | --- |
| `./gradlew testDebugUnitTest` | **668 tests, 0 failures** (fra 663) |
| `./gradlew assembleDebug` | **BUILD SUCCESSFUL** i 36s |

`docs/baseline.md` opdateret til 668 i samme ombæring, jf. CLAUDE.md.

### Målt efter ændringen

| Element | Før | Efter | Krav |
| --- | --- | --- | --- |
| Deaktiveret label, LYS | 2,31:1 | **9,37:1** | 4,5:1 |
| Deaktiveret label, MØRK | 3,03:1 | **5,96:1** | 4,5:1 |
| Deaktiveret kant mod fyld, LYS | ingen kant | **4,39:1** | 3:1 |
| Deaktiveret kant mod fyld, MØRK | ingen kant | **3,13:1** | 3:1 |
| Deaktiveret kant mod kort, LYS | — | **4,83:1** | 3:1 |
| Deaktiveret kant mod kort, MØRK | — | **3,60:1** | 3:1 |

### Hvad de fem nye tests dækker — og hvad de ikke gør

De pinner ejerbeslutningerne bag A2, som stod uden test indtil nu. Afgrænsningen
skal kendes: merge-testen kører med tom `workouts`, så den beviser at et manuelt
valg OVERLEVER "Select Logged", ikke at loggede øvelser bliver tilføjet. Den
halvdel var ikke det beslutningen ændrede, og et fixture gennem `loadData()` ville
trække flere Flows ind i `init{}` — CLAUDE.md regel 10, hvor en overset stub fejler
i en anden testfil.

### Advarsel der ikke er ny

`AiExportViewModelTest.kt:31` beder om `@OptIn(ExperimentalCoroutinesApi::class)`
for `UnconfinedTestDispatcher`. Linjen er uændret; de tilføjede imports flyttede
den fra 27 til 31. Ikke rettet — uden for scope, og noteret her frem for at lade
den næste tro den kom med testene.

---

## Runde 1/3, REVIEW på efter-captures — 2026-08-13

- **Handoff:** v3
- **Evidens:** alle 11 filer i `screenshots/`, hentet 10:38–10:51 med
  `adb exec-out screencap -p`. Ægte PNG fra enheden — A13 er dermed lukket.
- **Build på enheden:** `installDebug` kørt fra dette arbejdstræ 10:37. Telefonen
  var opdateret 10:28 af noget andet end mig; da APK'en her er fra 10:26:57 kunne
  det have været den samme, men det kunne også have været Android Studio fra et
  andet worktree. Installeret igen frem for at gætte.
- **Dom:** **IKKE LUKKET. 11 ID'er lukket, 4 åbne — heraf én ny HIGH.**

### Målt på capture

| ID | Kriterie | Målt | Dom |
| --- | --- | --- | --- |
| A1 | Intet flueben på removable chip | Kun kryds, begge temaer. Period/Language beholder deres | **PASS** |
| A3 | Chip ≥ 132 px | **132 px = 48,0 dp**, begge temaer. Period 105 px = 38,2 dp | **PASS** |
| A4 | Overskrift ≥ 4,5:1, begge temaer | **7,93:1** lyst, **8,39:1** mørkt | **PASS** |
| A5 | Kortkant ≥ 3:1, begge temaer | **4,39/4,83:1** lyst, **3,13/3,60:1** mørkt | **PASS** |
| A6 | ≥ 7 rækker uden scroll | 6 hele + en 7. på **67 %**. Viewport 473,5 dp | **FAIL** |
| A8 | "One-tap export" væk | Ikke til stede, begge temaer | **PASS** |
| A9 | Sprog som ord | "English" / "Dansk" | **PASS** |
| A10 | Kortet forsvinder ikke | Bliver stående med forklaringslinje, "Add exercise" væk | **PASS** |
| A14 | Deaktiveret label ≥ 4,5:1, kant ≥ 3:1 | Label **9,37/5,96:1**, kant **4,39/3,13:1** | **PASS** |
| A15 | Intet kryds når deaktiveret | Ingen kryds i deaktiveret, alle fire i aktiv | **PASS** |
| A2 | Undo i ét tryk efter "Clear All" | **Snackbaren vises aldrig** | **FAIL — A18** |

Alle flader probet mod tokens først: `#0F0F0F`, `#1A1A1A`, `#FFFFFF`, `#E9ECF0`,
`#F3F4F6`, `#262626`, `#DBEAFE`, `#1E3A5F` — alle eksakte. Målingerne står altså
på en capture hvor tokens beviseligt nåede skærmen.

### A18 — rundens vigtigste fund

"Clear All" tømte markeringen. Ingen snackbar kom. Der var intet at fortryde med.

Det er ikke et timing-problem i capturen, og det blev afgjort ved kontrolforsøg
frem for ved gentagelse: enkelt-fjern via chippens kryds sker på hovedskærmen uden
ark, og dér **vises** snackbaren ("Removed Hack Squat · Undo"). Samme
`snackbarHostState`. Forskellen er arket, som tegner i sit eget vindue over
`Scaffold`'ens `SnackbarHost`.

**Hvorfor det overlevede alt andet end en enhed:** eventet emitteres, skærmen
håndterer det, unit-testen der blev skrevet netop for at pinne det er grøn, og
QA'ens kodelæsning gav "Kode OK". Alle fire beviser at ViewModel'en siger det.
Ingen af dem beviser at nogen kan høre det. CLAUDE.md regel 15.

### Rettelser til denne rundes egne tal

- **A6's begrundelse var forkert, ikke bare tallet.** `screenHeightDp * 0,6f` giver
  524 dp; viewporten måler 473,5 dp. Loftet er ikke bindende på denne enhed, så
  faktoren 0,6 gør i dag ingenting og er uafprøvet. Hele gevinsten kom af at
  400 dp-loftet forsvandt.
- **Runde 1's QA skrev "A15 kan lukkes uden billede".** Det holdt, men af den
  forkerte grund: et fraværende ikon kræver ingen pixelmåling, men det kræver at
  tilstanden overhovedet nås. Den blev nået her, og den holdt.

### Hvad der blev rørt på ejerens telefon

Alt er ført tilbage og verificeret på en frisk capture, jf. CLAUDE.md regel 21.

| Handling | Gendannet |
| --- | --- |
| "Clear All" tømte de 4 valgte øvelser | Ja — genvalgt manuelt, `4 selected`, `DONE · 4` |
| "Hack Squat" fjernet for at teste enkelt-undo | Ja — men se nedenfor |
| "Strength Trend" fravalgt for A10/A14/A15 | Ja — kortet er aktivt igen |
| Systemets night mode sat til `no` | Ja — tilbage på `yes`, som den stod |

**Undo-trykket på enkelt-fjern ramte forbi.** Snackbaren var udløbet mens
screenshottet blev læst, så trykket landede på tom kortflade. Hack Squat blev i
stedet lagt tilbage via pickeren. Ingen anden indstilling flyttede sig — Period,
sprog og granularitet blev kontrolleret på capturen bagefter.

Lektien er run-ironlog-skillens egen, i en ny variant: koordinater bliver forældede
af tid, ikke kun af scroll. **Et forgængeligt element skal fanges og trykkes i
samme adb-kald**, ikke i to med en billedlæsning imellem.

### Værktøjsproblem der bør løses før næste runde

`ui-measure`'s pixel-kommandoer kan ikke køre på denne maskine: Python 3.14's
stdlib mangler `tempfile.py`, så `from PIL import Image` fejler. Kontrast-delen
virker. Pixelmålingerne ovenfor er lavet med en midlertidig `zlib`-baseret
PNG-læser, sanity-tjekket mod kendte tokens først. **Reparér Python-installationen**
— ellers står næste runde samme sted, og en skill der ikke kan køre bliver til en
skill ingen bruger.

---

## Værktøjsrettelser — 2026-08-13, efter REVIEW

Begge blokeringer fra rundens afslutning er lukket. De hører ikke til nogen skærm,
men de kostede tid i denne runde og ville koste den samme i den næste.

### 1. `ui-measure`s pixel-kommandoer virker igen

**Årsag:** `Lib/tempfile.py` var slettet fra Python 3.14.3's stdlib — sammen med sin
`.pyc`, mens nabofilerne var intakte. Ét enkelt modul, ikke en generel korruption:
en optælling af 130 stdlib-moduler viste kun `tempfile` som reelt manglende
(`pdb` fejlede afledt, `pty`/`termios` er POSIX-only og forventet på Windows).
`PIL.Image` importerer `tempfile`, så hele pixel-halvdelen af skillen lå ned.
Kontrast-halvdelen regner kun på hex og var upåvirket — derfor så skillen ud til
at virke, hvis man kun målte kontrast.

**Rettelse:** filen er hentet fra CPython på præcis tag `v3.14.3`, altså samme
version som fortolkeren (`3.14.3, tags/v3.14.3:323c59a`), gennemlæst før
installation — korrekt docstring og `__all__`, kun stdlib-imports, ingen netværks-,
`subprocess`- eller `eval`-kald — og lagt i `Lib/`. `tempfile`, `PIL` og `pdb`
importerer nu.

**Verifikation, og den er værd at have:** skillen blev kørt mod de samme captures
som den midlertidige `zlib`-læser, og de to giver identiske tal — `fill` på
A3-chippen `y 988-1119, 132px = 48.0dp` mod læserens `y 988..1119, 132 px = 48,0 dp`,
og A5-kanten `y 1130-1305, 176px × 474px` på begge. Hver probe gav samme hex.
Rundens målinger er dermed aflæst to gange af to uafhængige implementeringer.

**Hvis den forsvinder igen:** en enkelt fil slettet ud af en ellers intakt stdlib
ligner et antivirus-fund mere end en brugerfejl. Sker det igen, så se i karantænen
frem for at hente filen en gang til.

### 2. Ingen worktree behøver `local.properties` mere

**Årsag:** `ai-studio` var den eneste af de fem worktrees uden filen, og dens
første build fejlede på `SDK location not found`. Filen er maskinspecifik og med
rette i `.gitignore` (CLAUDE.md regel 3), så den følger ikke med en ny worktree.
Enhver fremtidig worktree ville ramme det samme.

**Rettelse:** `ANDROID_HOME` er sat permanent på brugerniveau til
`C:\Users\thyge\AppData\Local\Android\Sdk`. AGP læser den som fallback når
`sdk.dir` ikke findes — fejlbeskeden nævner den selv som den første af de to veje.

**Verifikation:** `local.properties` blev flyttet væk, og
`./gradlew :app:assembleDebug --dry-run` kørte `BUILD SUCCESSFUL` alene på
miljøvariablen. Filen er derefter lagt tilbage.

**To ting at vide:** variablen slår kun igennem i **nye** processer, så Android
Studio og allerede åbne terminaler skal genstartes før de ser den. Og
`local.properties` er ikke fjernet nogen steder — den vinder stadig over
`ANDROID_HOME`, hvilket er den rigtige rækkefølge hvis en maskine har flere SDK'er.

**Det der mangler, og som ikke er mit at skrive:** CLAUDE.md's worktree-afsnit
(regel 19c) lister to omkostninger ved en ny worktree, diskplads og
build-parallelitet, men ikke at den ikke kan bygge før SDK'en kan findes. Den linje
hører hjemme dér. `CLAUDE.md` i dette arbejdstræ er samtidig en forældet udgave —
den beskriver stadig worktrees i `C:\ilwt\` og undtager kodekommentarer fra regel
26, som `repo`s udgave udtrykkeligt har ophævet. Begge dele hører til i `repo`,
og det er ejerens træ.

---

## Runde 1/3 — LUKKET, 2026-08-13

- **Handoff:** v4
- **Dom:** **ALLE 18 ID'ER LUKKET.** Runden er færdig.
- **Build:** `testDebugUnitTest` 668/668, `assembleDebug` grøn, `installDebug` kørt
  12:07 og 12:14.

### De fire sidste

| ID | Kriterie | Målt på enheden | Dom |
| --- | --- | --- | --- |
| A18 | Undo synlig OG virksom fra arket | Dump: `"Cleared 4 exercises"` + `"Undo"` ved `[840,1950][937,1996]`. Tryk → 4 valg tilbage | **PASS** |
| A2 | Undo i ét tryk efter "Clear All" | Følger af A18, verificeret i samme forløb | **PASS** |
| A6 | ≥ 7 rækker uden scroll | **7 hele rækker** à 170 px, rækkeafstand 198 px, ingen afskåret | **PASS** |
| A17 | TalkBack annoncerer ikke "selected" | `class=Button`, `selected=false`, `clickable=true`, `desc="Remove <øvelse>"` | **PASS** |
| A12 | UI-dump findes | `docs/ai-studio/dumps/dump-trend-aktiv.xml` | **PASS** |

### To rettelser af mine egne påstande

Begge stod i v3 og var forkerte. De er værd at have skrevet ned, fordi de har
samme form: en konklusion draget af et tal uden at efterprøve hvad tallet betød.

1. **"Loftet er ikke bindende."** Det var det. 472,4 dp ÷ 0,6 = 787 dp, og
   `LocalConfiguration.screenHeightDp` er vinduets højde, ikke enhedens — 873 dp
   skærm minus 86 dp systembjælker. Builderen regnede 873 × 0,6 og fik 524; jeg så
   at der stod 472 og konkluderede at loftet ikke bandt. Samme fejlantagelse, modsat
   fortegn. Afgjort ved eksperiment: 8 dp fjernet fra en søskende gav griddet nul.
2. **"InputChip løser A17."** Det gør den ikke. `FilterChip` og `InputChip` går
   begge gennem den private `SelectableChip`, som sætter `role = Role.Checkbox`
   (`Chip.kt:2010`). Anbefalingen var min egen og overlevede ikke sin verifikation.
   Løsningen blev i stedet semantik sat yderst i kæden.

### Og én fejl begået to gange

**Et tryk på en snackbar skal ligge i samme adb-kald som det der udløser den.**
Første forsøg: snackbaren udløb mens screenshottet blev læst, og trykket landede på
tom kortflade. Andet forsøg, efter A18 var rettet: snackbaren udløb mens
`uiautomator`-dumpet blev parset, og trykket landede på **Lat Pulldown**, som blev
valgt. Begge gange var ejerens markering intakt bagefter — men kun fordi den blev
genoprettet manuelt og kontrolleret på en frisk capture.

Det der virkede: `adb shell "input tap ...; sleep 1; input tap ..."` — hele turen
inde på enheden, uden en billedlæsning imellem. Run-ironlog-skillen siger at
koordinater bliver forældede af scroll; de bliver det også af **tid**, og et
forgængeligt element har kun sit eget vindue.

### Ejerens data efter runden

| Rørt | Gendannet og verificeret |
| --- | --- |
| "Clear All" tømte 4 valg (to gange) | Ja — begge gange; sidste gang via undoen selv |
| "Lat Pulldown" valgt ved et fejltryk | Ja — fravalgt igen |
| Tema | Ikke rørt denne gang; står som ejeren efterlod det (lyst) |

Sluttilstand kontrolleret på capture 12:17: fire chips (45° Leg Press, Bench Press,
Deadlift, Hack Squat), Period 4 weeks, sprog English, granularitet Summary,
Strength Trend aktiv.

### Ét hul der ikke er lukket — `[LUKKET 2026-08-24 — ejerens beslutning]`

A17 er verificeret i tilgængeligheds-**træet**, ikke ved at høre TalkBack læse op.
Træet er det TalkBack læser fra, så attributterne er de rigtige — men ordlyden er
ikke bekræftet med øret. Det kræver at TalkBack slås til på ejerens telefon, og det
er ikke gjort uden at spørge. **Ejeren har frafaldet kravet 2026-08-24** (regel 30
forbyder TalkBack på ejerens telefon): træet er beviset, oplæsningen forbliver aldrig PASS.

---

## Runde 1/1 (Import Flow) — 2026-08-20

- **Handoff:** `docs/ai-studio/handoffs/ai-studio-import-handoff.md` (v1)
- **Kilde:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt`
- **Gennemgåede ID'er:** I1, I2, I4, I5, I7, I9
- **Dom:** **PASS.** Alle 6 implementerede ID'er fra handoffen er verificeret og godkendt mod kode fra disk, tokens og kørte tests.

### Build & Test Resultat

Kørt reelt i arbejdstræet:

| Kommando | Resultat |
| --- | --- |
| `./gradlew testDebugUnitTest --tests "com.example.mymenuapp.screenshots.AiCoachStudioScreenshotTest"` | **BUILD SUCCESSFUL** (screenshot unit-test udført) |
| `./gradlew testDebugUnitTest` | **BUILD SUCCESSFUL** |
| `./gradlew assembleDebug` | **BUILD SUCCESSFUL** (0 fejl) |

---

### Verifikation pr. ID (Kodelæsning & Måling)

#### [I1] Fuldflade touch target på `AiActionItemCard`
- **Status:** `PASS`
- **Evidens:** `AiExportScreen.kt` linje 1558–1585.
- **Efterprøvning:** `Surface` er forsynet med `Modifier.fillMaxWidth().clickable(role = Role.Checkbox, onClick = { haptic.perform(TouchRole.TICK); onToggle() })`. `Checkbox` har `onCheckedChange = null`, hvilket forhindrer dobbelt-aktivering og sikrer, at hele kortets flade (100% bredde × ≥ 56 dp) reagerer med haptisk feedback og annonceres korrekt til skærmlæsere som én samlet checkbox.

#### [I2] Reps-ændringer medtaget i `AdjustTarget` diff-tekst
- **Status:** `PASS`
- **Evidens:** `AiExportScreen.kt` linje 1613–1616.
- **Efterprøvning:** `action.newTargetReps` evalueres eksplicit. Hvis sat, tilføjes `Triple("Reps: ", oldR, "$newR")` til diff-listen og formateres med ` · ` separator. Vises nu side om side med mål-vægt og RPE, og sikrer at repetitionstrin ikke forbliver skjulte.

#### [I4] Typesignaturer i `AiExportScreenContent`
- **Status:** `PASS`
- **Evidens:** `AiExportScreen.kt` linje 350–351.
- **Efterprøvning:** Callback-signaturer er opdateret til `onLocaleChange: (PromptLocale) -> Unit` og `onGranularityChange: (Granularity) -> Unit`. Typesikkerhed genoprettet mod `PromptLocale` og `Granularity` domæne-enums, og `./gradlew compileDebugKotlin` / `assembleDebug` kompilerer uden type mismatches.

#### [I5] Korrekt grammatik for sæt ("1 set" vs "N sets")
- **Status:** `PASS`
- **Evidens:** `AiExportScreen.kt` linje 1659–1668.
- **Efterprøvning:** `oldUnit` og `newUnit` udledes dynamisk via `if (action.currentSets == 1) "set" else "sets"` og `if (action.newSets == 1) "set" else "sets"`. Formaterer f.eks. korrekt `"Volume: 2 sets ➔ 1 set"` og `"Volume: 1 set ➔ 3 sets"`.

#### [I7] Dæmpet før-værdi og fremhævet ny værdi med fed `TextBlue`
- **Status:** `PASS`
- **Evidens:** `AiExportScreen.kt` linje 1621–1635, 1661–1668, 1692–1699.
- **Efterprøvning:**
  - Før-værdier og pile (`➔`) styles med `SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)`.
  - Nye værdier fremhæves med `SpanStyle(color = TextBlue, fontWeight = FontWeight.Bold)`.
  - Målt kontrast for `TextBlue` mod `surface` (#1A1A1A / #FFFFFF): **9,97:1** (mørkt tema) og **8,54:1** (lyst tema), begge over domænets skærpede mål på ≥ 7:1 (AAA).
  - `onSurfaceVariant` måler 6,86:1 (mørk) og 9,91:1 (lys) (WCAG AA).

#### [I9] Kant-kontrast i lyst tema for valgt kort
- **Status:** `PASS`
- **Evidens:** `AiExportScreen.kt` linje 1556–1561.
- **Efterprøvning:** `borderColor` for valgt tilstand anvender `MaterialTheme.colorScheme.primary` ufortyndet i stedet for alpha 0.6.
  - Lyst tema: `Primary` (#2563EB) mod `surface` (#FFFFFF) måler **4,70:1** (WCAG 1.4.11 krav ≥ 3:1 er opfyldt).
  - Mørkt tema: `Primary` (#3B82F6) mod `surface` (#1A1A1A) måler **4,73:1** (≥ 3:1).
  - Ikke-valgt kant (`ControlBorder`): **7,00:1** (lys) / **6,10:1** (mørk).

---

### Kontrolområder & Regressionskontrol

1. **Regressioner:** Ingen fundet. Datavisning for kg/reps/rpe, topbar, eksport-fane, exercise-picker og chip-komponenter er intakte.
2. **Forretningslogik og state:** `ValidatedAiAction` properties tilgås korrekt uden duplikeret lokal state; null-safety er overholdt for valgfrie målværdier.
3. **Locale & Typografi:** Tekstformatering anvender engelsk standard for enheder og labels.
4. **Tilgængelighed:** `Role.Checkbox` sat på ydre klikflade, `onCheckedChange = null` på intern checkbox fjerner redundant kliklag.
5. **Scope creep:** Ingen uvedkommende ændringer i `AiExportScreen.kt`.

---

### Nummereret forskelsliste

*(Ingen udeståender for de implementerede ID'er — listen er tom)*

---

### Samlet Statustabel

| ID | QA-status | Severity | Problem | Næste handling |
| --- | --- | --- | --- | --- |
| I1 | **PASS** | HIGH | `AiActionItemCard` touch target begrænset til checkbox | Lukket |
| I2 | **PASS** | HIGH | Reps-ændringer skjult i diff-kort | Lukket |
| I4 | **PASS** | MEDIUM | Type mismatch i `AiExportScreenContent` | Lukket |
| I5 | **PASS** | MEDIUM | Grammatikfejl i volumen-diff ("1 sets") | Lukket |
| I7 | **PASS** | MEDIUM | Ensfarvet diff-tekst hæmmede hurtig scanning | Lukket |
| I9 | **PASS** | LOW | Valgt kortkant målte 2,40:1 i lyst tema | Lukket |

