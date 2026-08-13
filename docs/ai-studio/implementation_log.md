# Implementation log — AI Coach Studio

Builderens fil. Én post pr. behandlet ID, også de fravalgte.

---

## 2026-08-13 — Implementering: `ai-studio` (#A1)

- **Handoff-fil:** `docs/ai-studio/handoffs/ai-studio-handoff.md` (v1)
- **Status:** `IMPLEMENTED`
- **Severity:** HIGH
- **Problem:** Trend Exercise-chips bar både flueben og kryds. Fluebenet er skærmens eget "til"-signal fra Period/Metrics, men her sletter et tryk hvor som helst på chippen.
- **Tilvalgt løsning:** Ny parameter `showSelectedCheck: Boolean = true` på `IronLogFilterChip`. `IronLogRemovableChip` sender `false`. Default bevarer de fire øvrige kaldssteder uændret.
- **Fravalgte alternativer:** (a) Lade `IronLogRemovableChip` bygge sin egen `FilterChip` frem for at genbruge `IronLogFilterChip` — ville duplikere border-, farve- og vægtlogikken, altså den kode ChipColors.kt findes for at samle. (b) Udlede det af at `trailingIcon != null` — implicit kobling mellem to urelaterede parametre, som næste kaldssted ikke kan gennemskue.
- **Acceptkriterier adresseret:** A1
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/components/ChipColors.kt`
- **Verifikation:** `testDebugUnitTest` og `assembleDebug` grønne.
- **Resterende risiko:** TalkBack annoncerer stadig chippen som "selected", fordi `FilterChip` udleder det af `selected = true`, som stadig er sandt. Det visuelle er løst, det auditive ikke — se opfølgning.
- **Opfølgning:** REVIEW bør kontrollere TalkBack på den removable chip.

---

## 2026-08-13 — Implementering: `ai-studio` (#A2, delvist)

- **Handoff-fil:** `docs/ai-studio/handoffs/ai-studio-handoff.md` (v1)
- **Status:** `IMPLEMENTED` (var `PARTIAL` indtil ejerbeslutning samme dag)
- **Severity:** HIGH
- **Problem:** "Clear All" er destruktiv, ser identisk ud med "Select Logged" ved siden af, og har ingen undo — mens enkelt-fjern har.
- **Tilvalgt løsning:** Ny event `ExportEvent.ShowUndoAll(message, exerciseIds)` og `restoreExercises(ids)` på ViewModel. `clearAllExercises()` fanger den tidligere mængde og udsender undo-snackbaren; skærmen håndterer den præcis som den enkelte. `clearAllExercises()` returnerer nu tidligt hvis mængden allerede er tom, så knappen ikke udsender en meningsløs "Cleared 0 exercises".
- **Fravalgte alternativer:** (a) `error`-farverolle på knappen — handoffen tillod det, men en rød knap advarer kun; den redder ikke det tryk der allerede er sket, og undo-mønsteret findes i forvejen på skærmen. (b) Genbruge `ShowUndo` med et enkelt id — kan ikke bære en mængde, og det er netop derfor "Clear All" endte uden fortrydelse.
- **Anden halvdel, efter ejerbeslutning:** "Select Logged" UDVIDER nu markeringen (`nuværende + activeIds`) frem for at erstatte den, så et tryk aldrig kan koste et manuelt valg. Ejeren valgte udvidelse frem for erstatning-med-undo, fordi en handling der ikke kan miste noget slår en der kan fortrydes.
- **Bivirkning værd at kende:** knappen kan dermed ikke længere bruges som en nulstilling. Den funktion ligger nu udelukkende hos "Clear All", som til gengæld har fået undo. De to knapper har altså byttet karakter: den venstre kan kun tilføje, den højre kan kun fjerne, og kun den højre kan fortrydes.
- **Acceptkriterier adresseret:** A2, begge halvdele
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportViewModel.kt`, `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt`
- **Verifikation:** `testDebugUnitTest` og `assembleDebug` grønne. Ingen test dækker `clearAllExercises` — se resterende risiko.
- **Resterende risiko:** Undo-stien er ikke dækket af en unit-test. `AiExportViewModelTest` findes og ville kunne bære den; det er ikke gjort i denne runde, fordi handoffen ikke krævede det og testtilføjelser ændrer `docs/baseline.md`.
- **Opfølgning:** Ejerbeslutning på "Select Logged".

---

## 2026-08-13 — Implementering: `ai-studio` (#A3)

- **Handoff-fil:** `docs/ai-studio/handoffs/ai-studio-handoff.md` (v1)
- **Status:** `IMPLEMENTED`
- **Severity:** HIGH
- **Problem:** Destruktivt touch target målt til 38,2 dp mod spec'ens 48 dp. Kodekommentaren påstod 48 dp; tokenet er 38 dp.
- **Tilvalgt løsning:** Ny parameter `minHeight: Dp = ChipMinHeight` på `IronLogFilterChip`. `IronLogRemovableChip` sender `SecondaryActionHeight` (48 dp). Den urigtige kommentar er erstattet med det målte tal og en note om hvorfor fejlen overlevede.
- **Fravalgte alternativer:** (a) Hæve `ChipMinHeight` fra 38 til 48 dp globalt — ville ændre rytmen på fire kort på denne skærm og på hver anden skærm der bruger chips, langt ud over dette ID's scope. (b) Lade kaldsstedet sende `Modifier.heightIn(min = 48.dp)` — virker, fordi den ydre constraint vinder, men det er en implicit mekanisme der er let at fjerne ved et uheld.
- **Acceptkriterier adresseret:** A3
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/components/ChipColors.kt`
- **Verifikation:** `testDebugUnitTest` og `assembleDebug` grønne. Højden er IKKE målt på et efter-screenshot — se opfølgning.
- **Resterende risiko:** De øvrige chips står stadig på 38 dp. Det er bevidst og inden for scope, men Fitts-kravet på 48 dp er dermed kun opfyldt for det destruktive target.
- **Opfølgning:** REVIEW skal måle ≥ 132 px på `ai-studio-trend-efter-lys.png`.

---

## 2026-08-13 — Implementering: `ai-studio` (#A4)

- **Handoff-fil:** `docs/ai-studio/handoffs/ai-studio-handoff.md` (v1)
- **Status:** `IMPLEMENTED`
- **Severity:** MEDIUM
- **Problem:** Preview-overskrift målte 4,11:1 i mørkt tema mod krav 4,5:1 ved 12 sp. Lyst målte 4,70:1.
- **Tilvalgt løsning:** `colorScheme.primary` erstattet med det eksisterende `TextBlue`-token, som er defineret netop til tekst-på-flade og allerede bruges på samme skærm i `DateFieldRow`. Målt på `surfaceVariant`: 7,93:1 lyst, 8,39:1 mørkt.
- **Fravalgte alternativer:** (a) Ny farve opfundet til formålet — der findes allerede et token til rollen, og et ekstra ville være den drift `TextBlue` blev lavet for at stoppe. (b) Kun rette mørkt tema — lyst lå 0,2 fra grænsen, så næste justering af `surfaceVariant` ville vælte det.
- **Acceptkriterier adresseret:** A4
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt`
- **Verifikation:** `testDebugUnitTest` og `assembleDebug` grønne. Kontrast målt mod tokens med `ui-measure`.
- **Resterende risiko:** Ingen kendt. Begge temaer er over 7:1, altså også over domænets skarpere mål.
- **Opfølgning:** REVIEW bekræfter med probe på PNG i begge temaer.

---

## 2026-08-13 — Implementering: `ai-studio` (#A5)

- **Handoff-fil:** `docs/ai-studio/handoffs/ai-studio-handoff.md` (v1)
- **Status:** `IMPLEMENTED`
- **Severity:** MEDIUM
- **Problem:** Det fravalgte øvelseskorts kant er eneste signal om at kortet kan trykkes, og målte 2,53:1 lyst / 2,26:1 mørkt mod krav 3:1.
- **Tilvalgt løsning:** `colorScheme.outlineVariant` erstattet med `SlateGray` på den fravalgte kant. Samme svar som chipsene allerede fik i `ChipColors.kt` af samme grund. Målt: 4,39:1 mod kortfyldet og 4,83:1 mod arket i lyst; 3,13:1 og 3,60:1 i mørkt.
- **Fravalgte alternativer:** (a) Hæve alfaen på `DividerHairline` — den bruges også som `outlineVariant` til rene dekorative skillelinjer, hvor 3:1 ikke er et krav, og ville gøre hele appen hårdere. (b) Give det fravalgte kort et ikon i stedet for at rette kanten — større ændring, og handoffen specificerede kanten.
- **Acceptkriterier adresseret:** A5
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt`
- **Verifikation:** `testDebugUnitTest` og `assembleDebug` grønne. Kontrast målt mod tokens.
- **Resterende risiko:** `outlineVariant` bruges stadig på preview-feltets kant og på `HorizontalDivider` i samme fil (2,53/2,26:1). Begge er dekorative — preview-feltet er desuden `Surface(onClick=...)` med eget fyld, så kanten ikke er hele affordancen dér. Ikke rettet, fordi handoffen kun udpegede kortet.
- **Opfølgning:** REVIEW bekræfter i begge temaer.

---

## 2026-08-13 — Implementering: `ai-studio` (#A6)

- **Handoff-fil:** `docs/ai-studio/handoffs/ai-studio-handoff.md` (v1)
- **Status:** `IMPLEMENTED`
- **Severity:** MEDIUM
- **Problem:** Picker-grid låst til fast 400 dp på en 873 dp skærm; ca. 4,5 af 13 rækker synlige.
- **Tilvalgt løsning:** Loftet udtrykkes nu som `LocalConfiguration.current.screenHeightDp * 0.6f`. På denne enhed 524 dp = 7 hele rækker à 64 dp plus 8 dp mellemrum.
- **Fravalgte alternativer:** (a) `fillMaxHeight()` — det var BUG-008: cirkulær constraint inde i et ark der wrapper sit indhold. Kommentaren i kilden er bevaret som forklaring på hvorfor loftet stadig findes. (b) Et større fast dp-tal — flytter bare det vilkårlige tal og går i stykker på en anden skærmstørrelse.
- **Acceptkriterier adresseret:** A6
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt`
- **Verifikation:** `testDebugUnitTest` og `assembleDebug` grønne. Rækketallet er REGNET, ikke målt på skærm.
- **Resterende risiko:** 0,6 er valgt ud fra denne enheds 873 dp. På en markant lavere skærm kan arket blive for højt til at "Done"-knappen er i tommelfingerzonen; på en meget høj bliver griddet højere end nødvendigt. Kriteriet "mindst 7 rækker" er kun verificeret ved beregning i denne runde.
- **Opfølgning:** REVIEW skal tælle rækker på `ai-studio-picker-efter-lys.png`.

---

## 2026-08-13 — Implementering: `ai-studio` (#A7)

- **Handoff-fil:** `docs/ai-studio/handoffs/ai-studio-handoff.md` (v1)
- **Status:** `IMPLEMENTED`
- **Severity:** MEDIUM
- **Problem:** Orphan-chippens "no data" sattes i `titleMedium` (16 sp) i `onSurface` — større og mere kontrastrig end øvelsesnavnet (`labelLarge`, 14 sp).
- **Tilvalgt løsning:** `labelSmall` (11 sp) og farverollen rettet fra `onSurface` til `onPrimaryContainer`, som er den korrekte on-farve for chippens `primaryContainer`-flade.
- **Fravalgte alternativer:** Handoffen bad om "≤ 14 sp OG dæmpet farverolle". Dæmpning via alpha er fravalgt på en måling: `onPrimaryContainer` ved alpha 0,7 giver 3,16:1 i lyst tema og falder dermed under 4,5:1. Fuld styrke måler 5,49:1 lyst og 8,10:1 mørkt. Underordningen sker derfor via størrelse alene — 11 sp mod labelens 14 sp Bold. **Afvigelse fra specen, med måling.**
- **Acceptkriterier adresseret:** A7 (størrelsesdelen fuldt; farvedelen bevidst afveget)
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/components/ChipColors.kt`
- **Verifikation:** `testDebugUnitTest` og `assembleDebug` grønne. Tilstanden kan ikke fotograferes i ejerens data.
- **Resterende risiko:** Ændringen er aldrig set på skærm, fordi ejeren ingen orphan-øvelser har. Den er verificeret ved token-læsning og måling alene.
- **Ejerbeslutning 2026-08-13:** Afvigelsen er ACCEPTERET. Størrelse alene bærer underordningen.
- **Opfølgning:** Acceptkriteriet A7 i handoffen kræver stadig "dæmpet farverolle" og kan ikke opfyldes. Det skal omskrives af **revieweren** — builderen må ikke redigere handoffens måltilstand. Indtil da vil en QA-kørsel mod den skrevne spec fejle A7 med rette.

---

## 2026-08-13 — Implementering: `ai-studio` (#A8)

- **Handoff-fil:** `docs/ai-studio/handoffs/ai-studio-handoff.md` (v1)
- **Status:** `IMPLEMENTED`
- **Severity:** LOW
- **Problem:** "One-tap export: CSV (last used)" gentog knappen under sig, i datafonten; på first run stod der "(default)".
- **Tilvalgt løsning:** Linjen er fjernet. Den nu ubrugte lokale `primaryLabel` og den nu ubrugte `DataFontFamily`-import er fjernet med. `primaryKey` er bevaret — den styrer stadig hvilken knap der er primær.
- **Fravalgte alternativer:** Omskrive linjen kortere — den ville stadig sige det knappen siger med fyld og vægt. CLAUDE.md regel 26: i tvivl, lad den være ude.
- **Acceptkriterier adresseret:** A8
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt`
- **Verifikation:** `testDebugUnitTest` og `assembleDebug` grønne.
- **Resterende risiko:** Hvilken knap der er "sidst brugt" formidles nu kun visuelt, gennem fyldt vs. outlined knap. Det er samme kanal som resten af appen bruger til primær handling.
- **Opfølgning:** Ingen.

---

## 2026-08-13 — Implementering: `ai-studio` (#A9)

- **Handoff-fil:** `docs/ai-studio/handoffs/ai-studio-handoff.md` (v1)
- **Status:** `IMPLEMENTED`
- **Severity:** LOW
- **Problem:** "En" / "Da" var rå enum-navne, hvor alle andre chips på skærmen er ord.
- **Tilvalgt løsning:** `localeLabel()` efter samme mønster som den eksisterende `metricLabel()` i filen. "English" og "Dansk" — hvert sprog skrevet på sig selv, som det er konventionen i sprogvælgere.
- **Fravalgte alternativer:** (a) Omdøbe selve enum-konstanterne — de persisteres i prefs, så et navneskifte ville kræve en migrering af en gemt værdi for en rent kosmetisk gevinst. (b) String resources — resten af skærmens tekster er hardcodede, og at flytte netop disse to ville sprede én skærms copy over to steder.
- **Acceptkriterier adresseret:** A9
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt`
- **Verifikation:** `testDebugUnitTest` og `assembleDebug` grønne.
- **Resterende risiko:** "English" er bredere end "En" og kan i teorien presse chip-rækken; der er kun to chips på rækken, så der er rigelig plads.
- **Opfølgning:** Ingen.

---

## 2026-08-13 — Implementering: `ai-studio` (#A10)

- **Handoff-fil:** `docs/ai-studio/handoffs/ai-studio-handoff.md` (v1)
- **Status:** `IMPLEMENTED` (var `BLOCKED` indtil ejerbeslutning samme dag)
- **Severity:** LOW
- **Problem:** Fravalg af "Strength Trend" fjerner hele Trend Exercises-kortet uden varsel.
- **Ejerbeslutning:** Kortet bliver stående, deaktiveret. Se `owner_decisions.md`.
- **Tilvalgt løsning:** `enabled: Boolean` tilføjet til `IronLogFilterChip` (videresendt til M3's `FilterChip`) og til `IronLogRemovableChip`. `TrendExerciseSection` tager samme parameter; kortet renderes nu altid, og `enabled` udledes af om metricen er valgt. "Add exercise" udgår helt når sektionen er deaktiveret, og en forklaringslinje tilføjes: "Turn on Strength Trend to edit — these stay saved".
- **Fravalgte alternativer:** (a) Lade "Add exercise" stå grå — en grå knap inviterer stadig til et tryk, og arket den åbner ville producere et ubrugeligt resultat. (b) Skjule chipsene og kun vise forklaringen — så løser man ikke det oprindelige problem, som var at valgene så ud til at være væk.
- **Bevidst regelbrud:** Forklaringslinjen er en undtagelse fra CLAUDE.md regel 26. Begrundelsen står i koden og i `owner_decisions.md`: årsagen til at kortet er inaktivt ligger på et andet kort længere nede, og kan ikke udledes af hverken titel eller indhold.
- **Acceptkriterier adresseret:** A10
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/components/ChipColors.kt`, `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt`
- **Verifikation:** `testDebugUnitTest` og `assembleDebug` grønne; `packageDebug` kørte reelt, og APK'en (09:10:30) er nyere end begge kildeændringer (09:07:07, 09:07:43).
- **Resterende risiko:** Den deaktiverede tilstand er ikke fotograferet. M3's disabled-farver for `FilterChip` er ikke kontrastmålt i denne runde — de er framework-defaults, ikke appens egne tokens, og bør måles i REVIEW.
- **Opfølgning:** REVIEW skal måle den deaktiverede chips label-kontrast i begge temaer.

---

## 2026-08-13 — Implementering: `ai-studio` (#A11)

- **Handoff-fil:** `docs/ai-studio/handoffs/ai-studio-handoff.md` (v1)
- **Status:** `IMPLEMENTED`
- **Severity:** LOW
- **Problem:** Den tomme tilstand sagde "click Add exercise to pick" på en telefon.
- **Tilvalgt løsning:** "click" → "tap".
- **Fravalgte alternativer:** Ingen.
- **Acceptkriterier adresseret:** A11
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt`
- **Verifikation:** `testDebugUnitTest` og `assembleDebug` grønne. Tilstanden er ikke fotograferet.
- **Resterende risiko:** Ingen.
- **Opfølgning:** Ingen.

---

## Noter til revieweren om denne runde

- **Ingen efter-screenshots findes.** Builderen henter ikke evidens. A3 og A6 er begge lukket på beregning frem for måling, og de er de to hvor beregning lettest er forkert: A3 afhænger af at `heightIn` faktisk slår igennem på `FilterChip`, A6 af hvor meget arkets øvrige indhold fylder. Behandl dem som uverificerede.
- **`assembleDebug` rapporterede UP-TO-DATE.** APK'en på disk (08:39:15) er nyere end alle kildeændringer (08:35:58–08:38:04), og compileren navngav de redigerede filer i sine advarsler under `testDebugUnitTest`, så ændringerne ER kompileret. Noteret her frem for at lade en "UP-TO-DATE" stå som om den var et bevis.
- **Intet er læst af screenshots som ikke stod i handoffen.** Handoffen var skrevet i samme session som denne implementering, og var komplet nok til at arbejde ud fra uden billeder.

---

## Hvor denne runde faktisk ligger i historikken

**Hele denne rundes kode og dokumenter blev committet af den ANDEN agent, i
`6699788` "Audit Create Exercise off six screenshots, and find the grid moving
under the finger".** Den commit-besked nævner intet om AI Coach Studio, men
indeholder `ChipColors.kt`, `AiExportScreen.kt`, `AiExportViewModel.kt` og hele
`docs/ai-studio/`.

Sådan skete det: filerne blev staged med eksplicitte stier efter regel 18, og
`git diff --cached --name-status` blev læst inden commit — netop den kontrol
reglen foreskriver. Kontrollen virkede og fangede at `docs/create-exercise/`
var dukket op i mit index uden at jeg havde tilføjet den. Men i vinduet mellem
den læsning og selve commit'en kørte den anden agent sin egen commit, og den
tog alt hvad der lå i det fælles index med — inklusive mit.

Det er regel 18's hændelse spejlvendt. Reglen er skrevet som "pas på ikke at
feje den andens filer med"; her blev MINE filer fejet med af den anden. Den
eksplicitte staging beskytter ikke mod det, fordi index'et er fælles for begge
agenter i samme arbejdstræ. Kun et separat worktree gør det.

`6699788` var pushet til `origin/ux/fase-1` før det blev opdaget, og der er
committet ovenpå (`43bab4f`). Historikken kan altså ikke skrives om, og skal
ikke: en delt gren hvor to agenter arbejder er præcis det sted hvor en rebase
koster mest. Noten her er rettelsen — den ligger i den fil hvis eneste formål
er at forklare hvorfor koden ser ud som den gør, og den er derfor det sted den
næste agent leder.

Konsekvensen at kende: `git log` for denne skærm er ikke søgbar på
skærmnavnet. Leder man efter hvornår AI Coach Studio blev ændret, skal man
søge på filstien, ikke på beskeden.
