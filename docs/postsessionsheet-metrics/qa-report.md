# qa-report — postsessionsheet-metrics

QA-dommen pr. runde. **Append-only** — overskriv ikke en tidligere runde. En tidligere rundes dom
er den bedste forklaring på hvorfor et ID overhovedet blev åbnet.

---

## Runde 2 — 2026-08-21

**Kørt af:** ux-qa, læst fra disk i `repo/` (hovedtræet). Ingen agent-worktree: `git worktree list`
gav ét træ, runde 2's gren `agents/postsession-runde2` er merget (`5989e0f`), og der er ingen
anden agent at kollidere med. Arbejdet ligger i `e19711c` på `ux/fase-1` @ `e2adc91`.

**Denne fil fandtes ikke før nu.** `git log --all -- docs/postsessionsheet-metrics/qa-report.md`
er tom: skærmen har aldrig haft en QA-runde, hverken efter runde 1 eller runde 2. Builderen var
færdig og hovedbogen stod med syv `IMPLEMENTED`, men loopets trin 3 var sprunget over.
Commit-beskeden siger det selv: *"KOORDINATORNOTE: jeg har ikke efterprøvet runden."*

### Konklusion

**PARTIAL.** Alle sytten acceptkriterier er opfyldt på koden og på evidensen. **Nul fund i
implementeringen.** De fem forskelle herunder er alle i **specen og i grenens tilstand**, ikke i
det builderen byggede — tre af dem er selvmodsigelser i `review-evidence.md` og handoffen, som
builderen fandt selv, arbejdede korrekt uden om, og skrev ned.

**Bygget:**

| Port | Resultat |
| --- | --- |
| `testDebugUnitTest` | Kørt reelt inde i `verifyDesign`: **906 tests, 6 failures**. Ingen af de seks er denne skærms |
| `assembleDebug` | **BUILD SUCCESSFUL**, men **40 af 40 tasks UP-TO-DATE**. Det beviser at APK'en svarer til nuværende input, ikke en frisk pakning |
| `verifyDesign` | **BUILD FAILED** — 6 Roborazzi-goldens. Alle uden for skærmen, se forskel 4 |

`printTestCount`: `tests=906 failures=0 errors=0 skipped=0 suites=74`, som `docs/baseline.md`
allerede bærer. Tallet er uændret af denne QA-runde, der ikke rører kode.

### Evidensporten — kørt først

Alle 12 navngivne goldens findes i `app/src/test/screenshots/`, og alle fem navngivne tests
findes. Porten er **grøn på filer og navne**:

| Krævet | Fundet |
| --- | --- |
| `post-session-report-{light,dark,first-session,backed-up}` | Alle fire |
| `post-session-report-block-is-alltime`, `-no-sets` | Begge, nye |
| `post-session-survey-{empty,selected,incomplete}-{light,dark}` | Alle seks, nye |
| `PostSessionFlashScreenshotTest`, `…when block best is all time best` | `:226` |
| `PostSessionFlashScreenshotTest`, `post session report light` | `:186` |
| `SegmentedGridRowTest`, `re-tapping the selected cell reports null` | `:55` |
| `SegmentedGridRowTest`, `each cell carries the radio role and its selected state` | `:90` |
| `WorkoutSessionViewModelTest`, `finishing a session does not leave the edit path open` | `:558` |

**To af dem bærer et krav der ikke kunne holdes** — se forskel 1 og 2.

### Måleværktøj

`ui-measure` **kunne ikke køres.** Skillen er en Python-fil, og `python`, `python3`, `py`, `node`,
`magick` og `convert` mangler alle seks i `repo/` — ikke kun i runde 2's worktree, som
`implementation_log.md`s kandidatfund 3 rapporterede. Målingerne herunder er derfor taget med:

- **Kontrast:** WCAG 2.x relativ luminans regnet direkte på tokenværdier læst fra `Theme.kt`, med
  alfa-komposition i UI'ets egen stakorden. Metoden er efterprøvet mod revieweren: den gengiver
  `outlineVariant`-kompositten til `#9BA0A9` lys / `#535761` mørk, hvilket ligger inden for et par
  niveauer af de pixelprober `review-evidence.md` tog på enheden (`#9C9FA6`, `#54575C`), og den
  reproducerer rundens før-tal 2,39:1 og 2,09:1 eksakt.
- **Geometri:** `javax.imageio` via Android Studios medfølgende JBR, som scanner farveskift ned ad
  en kolonne og finder blækbånd inden for en boks. Samme princip som `rhythm`.
- **Densitet:** ikke antaget. DONE-knappens fyld måler y 2081-2234 i
  `post-session-report-light` = **154px = 56,0dp**, hvilket forankrer 2,75 px/dp i goldenen.

### Dom pr. acceptkriterium

| AC | Status | Evidens |
| --- | --- | --- |
| AC-11 | **PASS** | `blockBestIsAllTimeBest` sammenligner de to `formatSignedKg`-**strenge**, ikke tallene (`WorkoutSessionComponents.kt:2035`). Testen tæller: `onAllNodesWithText("+27.1 KG").assertCountEquals(1)`. Goldenen `post-session-report-block-is-alltime` findes og består `verifyDesign` |
| AC-11b | **PASS** | Ved forskellige deltaer er kortet uændret: testen asserterer `assertCountEquals(1)` på `−7.9 KG` og at `"Block best, not all-time."` findes. Koden lader `else`-grenen stå ordret som før |
| AC-11c | **RISK** | Opfyldt i den kollapsede tilstand, **ikke** i den gamle. Se forskel 3 — AC'et kan ikke opfyldes samtidig med AC-11b som begge er skrevet. Builderens valg er det rigtige af de to og er logget `[AUTO-BESLUTTET]` |
| AC-12 | **PASS** | `canEditSets = isCurrentPageCompleted && !isSessionFinished` og `canDeleteWorkout = (hasActiveWorkout \|\| isEditingCompletedSession) && !isSessionFinished` på `ScaffoldUiState`; `IronLogScaffold.kt:331` og `:377` gater på dem. Testen asserterer **begge** falske efter `finishWorkout` **og** at `setEditCompletedSession(true)` ikke åbner den lange vej |
| AC-13 | **PASS** | **Målt: 6,87:1 lys, 5,96:1 mørk** mod 3:1. Blast-radius efterprøvet uafhængigt: `palette.border` læses ét sted i hele `app/src/main`, `WorkoutSessionComponents.kt:2468` i `KgDeltaChip`, som er `private` og kun i den fil |
| AC-13b | **PASS** | Den forkerte påstand er rettet på `:2603-2605` og navngivet som forkert; den rigtige står på `:2454-2458` og er opdateret til `ControlBorder` |
| AC-14a | **PASS** | Seks goldens, tre tilstande × to temaer. `selected`-tilstanden bærer **én normal og én kritisk markering i samme billede** (sleep 5 + RPE 10), som kravet lyder |
| AC-14b | **PASS** | Testen findes, og **rød-først-fejlen er citeret ordret** i `implementation_log.md:434`: `expected:<[3, null]> but was:<[3, 3]>` |
| AC-14c | **PASS** | `assertIsSelected()` / `assertIsNotSelected()`, `Role.RadioButton` på begge celler, og `Heading` på skalalabelen |
| AC-14d | **PASS** | **Målt: 6,46:1 lys, 8,44:1 mørk** mod 4,5:1. Ikon **og** tekst begge til stede |
| AC-15 | **PASS** | Chippen læser `"session $effectiveDone of $weekSessionsTotal"`. Asserteret: `"session 1 of 5"` findes, `"Wk 3 · session 1 of 5"` har `assertCountEquals(0)` |
| AC-16 | **PASS** | **Målt på `post-session-report-no-sets`** (se forskel 1). Kortets indre top y957, labelens glyffer y992, chippens flade y1058-1157, indre bund y1185. Bund **28px = 10,2dp**; top **35px = 12,7dp** rå glyfmål, ~9,5dp korrigeret for tekstens ascent-leading. Forskel **0,7-2,5dp** afhængigt af aflæsning. Før runden var bunden 50px = **18,2dp** — skævheden er gået fra ~7dp til ~1dp |
| AC-17 | **PASS** | `else`-grenen renderer Info-ikon + `"No sets completed — nothing was recorded."`. Kæden if / else-if / else er udtømmende — ingen kodesti hvor zonen er tavs |
| AC-R1 | **PASS** | **Målt 0,0dp i begge rækker.** Talbåndene starter y323 i begge øverste fliser og y845 i begge nederste. (Underkanterne afviger 8px i række 1, men det er kommaets descender i `8,002`, ikke grundlinjen) |
| AC-R2 | **PASS** | DONE måler **154px = 56,0dp** i fuld bredde; Export CSV-labelen er `onSurfaceVariant`, ikke `primary` |
| AC-R3 | **PASS** | **Målt**, laveste af de relevante par: `onSurfaceVariant` på `surfaceVariant` mørk = **5,96:1**. De øvrige 6,86:1 / 9,37:1 / 10,31:1 |
| `[UMÅLT]` TalkBack | **korrekt åben** | PSM-03's hørbare halvdel er ikke markeret PASS noget sted. Testens egen doc siger det udtrykkeligt |

### Kontrolområderne

| Område | Resultat |
| --- | --- |
| 1. Regressioner | Ingen fundet. Ingen nye hues; `ControlBorder` er et eksisterende token. Monospace-datasproget urørt |
| 2. Forretningslogik og state | Ingen duplikeret UI-state — `canEditSets`/`canDeleteWorkout` er **udledte** properties, ikke et femte felt. Ingen ny hårdkodet dispatcher. `isSessionFinished` rider med på `isEditingCompletedSession`s stream som en `Pair`, så `combine`-kildetallet er uændret. **Locale:** de nye strenge indeholder ingen formaterede decimaltal; `"session N of M"` interpolerer `Int`, som er locale-uafhængig; kg-deltaerne går fortsat gennem `formatSignedKg` |
| 3. Handoff-compliance | Sytten AC'er, alle adresseret. To `SKIPPED`-blokke (PSM-Q1, PSM-N5/N6/N7) med begrundelser der holder |
| 4. Build og test | Se porte ovenfor. **`docs/baseline.md` er opdateret i SAMME commit** (`git show --stat e19711c -- docs/baseline.md` = 1 insertion) |
| 5. Tilgængelighed | `Role.RadioButton` + valgt-tilstand + `heading` asserteret. Advarslen bærer ikon **og** tekst, ikke farve alene. Ingen dansk semantik i den engelske app |
| 6. Scope creep | **Ingen.** Fire produktionsfiler rørt, alle navngivet i AC'erne. `Theme.kt`-ændringen er ét felt på én rolle med én verificeret forbruger. Ingen død kode efterladt |
| 7. Logærlighed | **Høj.** Loggen påstår intet diff'en ikke bærer. Den skriver selv sine to metodesvagheder ned — at `ui-measure` ikke kunne køres, og at *"QA bør gentage målingen"*. Den navngiver desuden hver af de seks rørte goldens med hvilket ID der rørte den |
| 8. Commit-hygiejne | Committen indeholder kun rundens egne filer. Beskeden undskylder ikke for arbejdet — den **afgrænser** det, hvilket er noget andet: koordinatornoten siger at runden ikke er efterprøvet, og det var sandt indtil denne rapport |

### Forskelsliste

**Fem forskelle. Ingen af dem er i implementeringen.**

1. **`review-evidence.md` navngiver et instrument der ikke kan bære AC-15 og AC-16.**
   `post-session-report-light` er udpeget for begge. **Målt:** i den golden begynder
   periodiseringskortet ved y1837, og indholdskolonnen er afskåret ved y1903 af den forankrede
   footer — kortet kræver ~212px og har 67px. Hverken chippens tekst eller kortets underkant er i
   billedet. Builderen fandt det selv, målte AC-16 på `post-session-report-no-sets` i stedet, og
   lukkede AC-15 med en assertion — og skrev grunden i testens egen doc. **Revieweren skal rette
   `review-evidence.md`**, så tabellen peger på de instrumenter der faktisk bærer målingen.
   Severity: Minor.

2. **`review-evidence.md` forbyder en ændring den også påbyder.**
   `post-session-report-first-session` og `-backed-up` står som *"må ikke ændre sig af denne
   runde"*, og begge ændrede sig (`159439→157990` og `95478→93988` bytes). **Årsagen er ikke en
   overtrædelse:** alle fire rapport-goldens deler samme `render(...)`, som altid sender
   `activePeriodization = periodization`, `weekSessionsDone = 1`, `weekSessionsTotal = 5`
   (`PostSessionFlashScreenshotTest.kt:161-180`). PSM-15 og PSM-16 rammer derfor nødvendigvis alle
   fire. Kravet var skrevet på en forkert præmis om fixturet. **Revieweren retter linjen**;
   builderen har navngivet hver ændring i loggen, som verifikationsplanens punkt 2 kræver.
   Severity: Minor.

3. **AC-11c kan ikke opfyldes samtidig med AC-11b.** AC-11c kræver at
   `"Block best, not all-time."` og all-time-blokken ikke længere optræder sammen; AC-11b kræver at
   renderingen ved **forskellige** deltaer er uændret — og dér optræder de netop sammen i dag.
   Builderen valgte AC-11b, som er den målbare af de to og har en bindende golden bag sig, og
   markerede afvigelsen `[AUTO-BESLUTTET - Kræver ejer-review]`
   (`owner_decisions.md:251`). **Det er det rigtige valg.** AC-11c har desuden selv en udtrykkelig
   undtagelse; AC-11b har ingen. **Revieweren skal omskrive AC-11c** så den kun gælder den
   kollapsede tilstand — eller ejeren skal vælge at linjen helt udgår. Severity: Minor.

4. **`verifyDesign` er rød på grenen, af årsager uden for denne skærm.** Seks Roborazzi-fejl,
   målt i dag på `e2adc91`: `AiCoachStudioScreenshotTest` × 3 (`import tab empty dark`,
   `with diff card light`, `with diff card dark`), `OverallCardScreenshotTest` × 2, og
   `LargeFontWrapScreenshotTest > overall card at font scale 1_3`. **Nul post-session-goldens
   fejler** — rundens egne 8 nye og 6 opdaterede består alle. `docs/baseline.md:127` bærer allerede
   diagnosen (`0791f0a`, AiCoachStudio manglede sine goldens helt, Overall-kortet voksede
   802→898 px), og den er nu efterprøvet frem for citeret. **Runden kan ikke rapporteres med tre
   grønne porte, så længe grenen er rød.** Det er ikke denne skærms arbejde at rette. Severity:
   Major — mod grenen, ikke mod skærmen.

5. **Handoffens §17 "Åbne issues" står med `ÅBEN` på alle syv ID'er der er `IMPLEMENTED`.**
   `handoffs/postsessionsheet-metrics-handoff.md:678-684`. Det er husreglens egen fejlform:
   statuslinjen skrives af den runde der FINDER problemet, aldrig af den der LØSER det. Filen er
   reviewer-ejet, så builderen skulle ikke selv have flippet den — men den skal flippes, ellers
   tager den næste læser tabellen frem for koden, fordi den er billigere at læse. Severity: Minor.

### Ikke et fund

- **Fem `[AUTO-BESLUTTET - Kræver ejer-review]`** i `owner_decisions.md` (linje 230, 251, 268,
  283, 295): PSM-11's ordlyd, PSM-11's AC-11c-undtagelse, PSM-17's ordlyd,
  `signalPalette(NEUTRAL).border`, og `canEditSets`/`canDeleteWorkout`. Alle fem er korrekt
  markeret og korrekt begrundet. De venter på ejeren, ikke på en rettelse.
- **Indrykningen af `if (deltaText != null)` i `KpiBlock` står i kolonne 0.** Det ser ud som en
  regression fra denne runde og er det ikke: `git show e19711c~1` har den samme blok i kolonne 0
  på linje 2527. Præeksisterende, ikke rundens, og ikke rejst som et ID her.

### Runde 2/3 — 0 forskelle i implementeringen, 5 i specen og grenen

Ingen `FIX [id]` til builderen. Alle fem forskelle er reviewerens eller ejerens.

### Tabel

| ID | QA-status | Severity | Problem | Næste handling |
| --- | --- | --- | --- | --- |
| 1 | FAIL | Minor | `review-evidence.md` udpeger `post-session-report-light` til AC-15 og AC-16; kortet er afskåret ved y1903 i den golden | Reviewer: ret tabellen til `-no-sets` / assertion |
| 2 | FAIL | Minor | `review-evidence.md` forbyder ændring af to goldens som rundens egne ID'er nødvendigvis ændrer | Reviewer: ret præmissen om fixturet |
| 3 | RISK | Minor | AC-11c og AC-11b er indbyrdes uopfyldelige som skrevet | Reviewer omskriver AC-11c, eller ejeren vælger at linjen udgår |
| 4 | FAIL | Major | `verifyDesign` rød med 6 goldens uden for skærmen | Egen runde på AiCoachStudio + Overall-kortet. Ikke denne skærms |
| 5 | FAIL | Minor | Handoffens §17 påstår syv ID'er åbne som er `IMPLEMENTED` | Reviewer: flip statuslinjerne |
| PSM-11…17 | **PASS** | — | Alle sytten AC'er opfyldt, målt hvor de er målbare | Ingen |
| PSM-02, -05 | **PASS** | — | Lukket af PSM-14's goldens og tests, som runde 1 fejlagtigt troede krævede enheden | Ingen |
| PSM-03 | **`[LUKKET 2026-08-23 — ejerens beslutning]`** | — | Semantik-halvdelen lukket og asserteret; den hørbare halvdel `[UMÅLT]` | **Lukket af ejeren.** Ingen har hørt oplæsningen — ejeren frafaldt kravet; den hørbare halvdel forbliver `[UMÅLT]`, aldrig PASS |

---

## Ejerens dispositioner, 2026-08-21

Appendet samme dag som dommen ovenfor, efter at ejeren blev interviewet om hver åben post.
**Dommene ovenfor står uændret** — kun deres afgørelse er ny.

| Post | Ejerens valg | Fravalgt |
| --- | --- | --- |
| PSM-11 ordlyd | `"Block best is also the all-time best."` **beholdes** | Form (B), at udelade blokken helt; en anden ordlyd |
| Forskel 3 — AC-11c | **Builderens valg beholdes.** Linjen fjernes kun i den kollapsede tilstand, og AC-11c omskrives til kun at gælde dér | At fjerne linjen hver gang all-time-blokken findes (bryder AC-11b); at fjerne linjen helt fra skærmen |
| PSM-17 ordlyd | `"No sets completed — nothing was recorded."` **beholdes** | Anden ordlyd; at rulle PSM-17 tilbage |
| `signalPalette(NEUTRAL).border` | **Bekræftet.** Blast-radius efterprøvet: én forbruger i hele appen | — |
| `canEditSets` / `canDeleteWorkout` | **Bekræftet** som udledte properties | — |

Alle fem `[AUTO-BESLUTTET - Kræver ejer-review]` er dermed afgjort. Statuslinjerne flippes af
`agents/hovedboeger-runde3`, som også retter forskel 1, 2, 3 og 5.

**Forskel 4 — de seks røde goldens — er uændret og har stadig ingen runde.**
`AiCoachStudioScreenshotTest` × 3, `OverallCardScreenshotTest` × 2,
`LargeFontWrapScreenshotTest > overall card at font scale 1_3`. Indtil den runde køres, kan
ingen agent på denne gren rapportere tre grønne porte, og det gælder også en fremtidig
postsession-runde.

### En rettelse til denne rapports egen metode

Rapporten ovenfor skriver at hver kandidat fra `bash tools/open-items.sh` blev efterprøvet i
kilden. **For to poster uden for denne skærm var det ikke sandt**, og det er værd at kende, fordi
det er præcis den fejlform rapporten selv rejser som forskel 5:

- `BLD-10` blev lagt frem som åben. Den var implementeret 2026-08-13 — `MenuBorder` i
  `Theme.kt:494`, brugt på `ProgramBuilderScreen.kt:1244`. Kun statuslinjen var forældet.
- `IronLogSettingRow`-manglen i program builderen blev lagt frem som åben. Den findes ikke:
  rækkerne bærer allerede `onClick`, og komponenten blev skrevet **til** program builderen og
  siden forfremmet til settings. Settings-handoffens §6 antog den omvendte retning og var
  forkert allerede da den blev skrevet.

I begge tilfælde var **hovedbogen** læst og koden ikke. At et kaldsted eksisterer er ikke det
samme som at manglen er der. Ejeren fangede selv den tredje af slagsen — analytics `A18` — med ét
spørgsmål.

### To rettelser til dommen ovenfor, fundet af hovedbogsrunden samme dag

Begge er efterprøvet i kilden af QA før de skrives her.

1. **`review-evidence.md` havde en fjerde defekt, som denne rapport overså.** Testrækken for
   AC-11b udpegede `post session report light` (`PostSessionFlashScreenshotTest.kt:186`). Den test
   er `= capture("post-session-report-light", dark = false)` og asserterer **ingenting**.
   Assertionerne for AC-11b — og for AC-15 — ligger i
   `post session report keeps both deltas when they differ` (`:244`, assertions `:247-256`).
   Dommen `AC-11b PASS` står uændret, fordi den blev afgjort på de assertions der faktisk findes;
   men rapporten burde have fanget at evidensfilen pegede et andet sted hen. Rækken er rettet.
2. **`.border` har én forbruger; rollen har to.** Denne rapport skrev korrekt at `palette.border`
   læses ét sted (`WorkoutSessionComponents.kt:2468`, i `KgDeltaChip`). Men
   `signalPalette(SignalRole.NEUTRAL)` kaldes også fra `AnalyticsScreen.kt:2492`, som læser
   `.base`. Skelnen er hele grunden til at PSM-13's ændring var sikker, og den skal stå eksplicit:
   det var kanten der havde én forbruger, ikke rollen. PSM-13's egen post citerede desuden
   `:2391`, hvilket er forældet — linjen er `:2468`.

**Handoffen er bumpet til v3** som følge af AC-11c's omskrivning, med v2 snapshottet til
`handoffs/history/`. AC-11c var defineret i handoffen (`:545`), ikke i `review-evidence.md` som
forskel 3 antog.
