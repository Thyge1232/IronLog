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
| `[UMÅLT]` TalkBack | `[LUKKET 2026-08-24 — ejerens beslutning: frafaldt endeligt]` | PSM-03's hørbare halvdel er aldrig markeret PASS og bliver det ikke — ejeren frafaldt kravet 2026-08-24 (regel 30 forbyder TalkBack på ejerens telefon) |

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
| PSM-03 | **`[LUKKET 2026-08-24 — ejerens beslutning, begge halvdele]`** | — | Semantik-halvdelen lukket og asserteret 2026-08-21; den hørbare halvdel frafaldet endeligt 2026-08-24 | **Lukket af ejeren.** Ingen har hørt oplæsningen — ejeren frafaldt kravet (regel 30 forbyder TalkBack på ejerens telefon); den hørbare halvdel er aldrig PASS |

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

---

## Runde 3 — 2026-08-24

**Status:** `PARTIAL`
**Build & test:** `tests=1015 failures=0 errors=0 skipped=0 suites=93`, `results just now`
**Skill-vej:** `Skill({skill: "ux-qa"})` lykkedes — ingen fallback til disk.
**Dømte ID'er:** PSM-18, PSM-19. Handoff v4, §10-12.

Træet indeholder samtidig ukommitteret arbejde fra den kørende Volume Cockpit-runde
(`ui/screens/training/volume/*`, `docs/volume-cockpit/`). **Det er ikke dømt her og ikke rørt.**
Filerne flyttede sig under kørslen — `CycleStrip.kt` har mtime 09:52:15, midt i denne QA — hvilket
er årsag til to af observationerne under "Porte".

---

### 1. Evidensport

`review-evidence.md` § "Runde 3" binder tre goldens. **Alle tre findes** i
`app/src/test/screenshots/`: `post-session-report-no-sets.png`, `-first-session.png`, `-light.png`.
`verifyRoborazziDebug` er kørt grøn mod dem, hvilket er beviset for at de billeder jeg har målt på,
ER hvad den nuværende kode renderer — ikke et efterladt artefakt.

**Én ting mangler, og den er ikke kosmetisk.** Evidenskravet siger: *"Kopier dem til
`docs/postsessionsheet-metrics/screenshots/` med `-efter-runde3` i navnet."* De filer findes ikke.
Der ligger i stedet `postsession-report-{nosets,firstsession,light}-runde3.png` (uden `efter`),
og md5 afslører hvad de faktisk er:

| Fil i `docs/.../screenshots/` | md5 | Er identisk med |
| --- | --- | --- |
| `postsession-report-nosets-runde3.png` | `30615021…` | **HEAD-goldenen, dvs. FØR rettelsen** |
| `postsession-report-firstsession-runde3.png` | `d4997f71…` | **HEAD-goldenen, dvs. FØR rettelsen** |
| `postsession-report-light-runde3.png` | `3382ecb4…` | HEAD **og** arbejdstræet (uændret golden) |

De to første er før-evidens arkiveret under et navn en senere læser vil tage for efter-evidens.
Det er præcis den fejlform skillens evidensport er skrevet imod (*"viser den en anden tilstand end
navnet lover, tæller den ikke"*). **Det blokerer ikke dommen** — evidenskravet binder selv målingen
til goldens i `app/src/test/screenshots/`, og de er korrekte — men posten skal rettes, ellers er
runde 4's før/efter-sammenligning forgiftet fra start.

---

### 2. Mine egne målinger

Alle med `ui-measure rhythm --box 0:1080:0:2400 --px-per-dp 2.75`. "Før" er `git show HEAD:<sti>`
udpakket til en temp-fil, ikke builderens tal.

| Golden | Bund-gab før | Bund-gab efter | Top-gab før | Top-gab efter |
| --- | --- | --- | --- | --- |
| `post-session-report-no-sets` | **292,0dp** | **48,4dp** | 28,4dp (`y78`) | **272,0dp** (`y748`) |
| `post-session-report-first-session` | **285,5dp** | **48,4dp** | 28,4dp (`y78`) | **265,5dp** (`y730`) |
| `post-session-report-light` | **32,4dp** | **32,4dp** | 28,4dp | 28,4dp |

**Builderens tre tal er bekræftet eksakt.** 292,0 / 285,5 / 48,4 / 32,4 er alle genmålt og
stemmer. `-light` er desuden **md5-identisk** med HEAD (`3382ecb4f09cabd92040c3a54c61182c`) — AC-18b
er dermed bevist på byte-niveau, ikke på en måling med tolerance.

**Og så det tal loggen ikke indeholder.** Rummet er bevaret til pixlen:

- `no-sets`: bunden mistede 670px, toppen fik 670px. **±243,6dp.**
- `first-session`: bunden mistede 652px, toppen fik 652px. **±237,1dp.**

Skærmen er ikke blevet mindre tom. Tomheden er flyttet fra under indholdet til over overskriften.
"WORKOUT COMPLETE" begynder nu 272,0dp nede i et 872,7dp-viewport — under den lodrette midte.

---

### 3. Vurdering per ID

#### #PSM-18 — `RISK` (Major)

- **Evidens:** målingerne i §2; `WorkoutSessionComponents.kt:1690-1721` (`PostSessionGapCap`,
  `centeredWithGapCap`), `:1858` (`heroCardPresent`), `:1874` (betinget bundpadding), `:1878`
  (betinget arrangement), `:2484` (betinget trailing `Spacer`).
- **AC-18 (≤60dp i begge gated tilstande):** opfyldt efter bogstavet — 48,4dp i begge, lyst tema
  målt direkte.
- **AC-18b (normaltilstanden uændret):** **PASS, konklusivt.** Goldenen er byte-identisk.
- **Kriterium opfyldt:** ja for AC-18/AC-18b som skrevet. **Nej for det ID'et findes for.**

**Fejlbeskrivelse.** PSM-18's problem er *"det tomme rum hvor hero-kortet ikke er"*. Rummet er ikke
fjernet — det er flyttet, og differencen er 0,0dp. Implementeringen centrerer ikke; den
bundstiller. §11 foreskrev *"indholdet **centreres lodret** i det rum footeren levner"*.

**Og det er specens fejl, ikke builderens.** Regnestykket, målt: restrummet er
L = 692px = 251,6dp (udledt af at indholdet forskydes 670px ned ved et loft på 8dp = 22px).
Ægte centrering giver L/2 = **125,8dp** under sidste kort. Ethvert loft under 125,8dp kollapser
"center" til "bundstil". AC-18 sætter loftet til 60dp. **§11's "centreres lodret" og AC-18's
≤60dp kan derfor ikke opfyldes samtidig.** Selv ved det maksimalt tilladte loft på 60dp står
indholdet stadig bundstillet, med 191,6dp luft foroven.

Det er samme figur som AC-11c mod AC-11b i runde 2 — et kriteriepar der udelukker hinanden — og
handoffens egen §12 dokumenterer den som en reviewerfejl. Den er gentaget her.

**Log-ærlighed.** `implementation_log.md`s post er usædvanligt grundig og stemmer med diffen på
hvert punkt jeg har kontrolleret. Men den fører kun det halve regnskab: 292,0 → 48,4 står der,
243,6dp den anden vej gør ikke. Kodekommentaren `:1706-1708` siger godt nok *"shows up as extra
space above 'WORKOUT COMPLETE'"* — så builderen vidste det — men det er hverken målt eller ført
under **Resterende risiko**, hvor ejeren ville se det.

**Næste handling:** ikke `FIX` uden ejeren. Kriterieparret skal afgøres først.

#### #PSM-19 — `PASS` (kode) / `RISK` (dækning)

- **Evidens:** `WorkoutSessionComponents.kt:2050` `"e1RM vs $blockName Best"`, `:2055`
  `"e1RM vs All-Time Best"`. `grep -n 'vs\.'` over filen giver **nul hits**. Begge grene er
  byte-identiske efter `"e1RM vs"` bortset fra navnet. AC-19 opfyldt.
- **Fejlbeskrivelse:** ingen på strengen. Men **AC-19 er ikke vogtet af noget.**

`PostSessionFlashScreenshotTest` har én `periodization`-fixtur, `blockType = INTENSIFICATION`
(`:61-67`), så `isNonTestingPhase` er **sand i alle syv tests**. De to fixturer der overhovedet
renderer kortet (`summary`, `blockBestIsAllTime`) har begge `topBlockLiftName != null`.
`else`-grenen med `"e1RM vs All-Time Best"` **eksekveres derfor aldrig** — ikke i en test, ikke i
en golden. Sætter nogen punktummet tilbage i morgen, forbliver alle 1015 tests grønne og alle
goldens byte-identiske.

Prisen for at lukke det er én fixtur (`summary.copy(topBlockLiftName = null, topBlockLiftDelta =
null)`) og én `onNodeWithText("e1RM vs All-Time Best").assertExists()`.

---

### 4. Mørkt tema — `[UMÅLT]`, og hvorfor det ikke er `CANNOT VERIFY`

Der findes ingen `-no-sets-dark` / `-first-session-dark`-goldens. Builderen argumenterer at
rettelsen er tema-agnostisk "by construction". **Argumentet er efterprøvet og det holder** — men
jeg har målt frem for at læse det:

`post-session-report-light` mod `-dark` (samme tilstand, mørk inverteret så blæk-tærsklen
virker). Hvert sammenligneligt anker er identisk inden for 1px: DONE `y2081-2234` i begge,
Export CSV `y2287-2322` i begge, `BackupAgeLine` `y1992`/`1993`-2019, footerens overkant
`y1904`/`1905`, båndet `y998-1053` i begge. **Skærmens lodrette layout er tema-invariant, målt.**

Dertil kodelæsningen: ét `MaterialTheme(`-kald med én `IronLogTypography` for begge temaer
(`Theme.kt:910-912`), og ændringen læser ingen farve- eller tema-værdi — `heroCardPresent` hænger
alene på `summary.totalCompletedSets`, `heroName`, `heroDelta`, og arrangement og paddings er rene
dp.

**Dommen:** `[UMÅLT]` er den rigtige markering, ikke `CANNOT VERIFY`. `review-evidence.md`s
Runde 3-liste — som er den bindende port — krævede aldrig mørke goldens, så der mangler ingen
krævet evidens. Men transitiv evidens er ikke en direkte måling, og de to linjer
`capture(..., dark = true)` koster næsten intet. Anbefalet, ikke blokerende.

---

### 5. Porte

| Port | Resultat |
| --- | --- |
| `testDebugUnitTest` | **RØD på første kørsel** — `1014 tests, 1 failed` |
| `assembleDebug` | `BUILD SUCCESSFUL` |
| `verifyDesign` | `BUILD SUCCESSFUL` (2. forsøg) — `designRules` + `verifyRoborazziDebug` |
| `printTestCount` | `tests=1015 failures=0 errors=0 skipped=0 suites=93`, `results just now` |
| `detect_antipatterns.py` | kun præeksisterende `MISSING_TNUM` |

**Den røde test er ikke denne rundes.**
`VolumeCockpitViewModelTest :: selecting another week shows a target delta against the previous
one`, `java.lang.AssertionError` — Volume Cockpit-runden. Denne rundes suiter er alle grønne:
`PostSessionFlashScreenshotTest` 7/7, `SegmentedGridRowTest` 2/2, `WorkoutSessionViewModelTest`
39/39, `WorkoutSessionPageTest` 30/30. Ved `verifyDesign`s genkørsel var den grøn — den anden agent
rettede den imens, og testtallet gik 1014 → 1015. Builderens "1014, alle tre porte grønne" var
derfor sandt da det blev skrevet; det er delt-træ-tilstand, ikke en urigtig rapport.

`verifyDesign` fejlede først med `Unable to delete directory …\testDebugUnitTest\binary` — den
kendte låsekollision, ikke korruption. Grøn efter 20s og ét gentag.

`docs/baseline.md` (sidste post 1014, 2026-08-23) er **ikke** denne rundes at opdatere: PSM-18/19
tilføjer nul tests, og +1 kom fra Volume Cockpit.

**Anti-patterns:** ingen af hittene ligger i rundens tilføjede linjer.
`WorkoutSessionComponents.kt:153/2519/2617` er præeksisterende, `volume/*` er den anden runde.

---

### 6. Scope creep og efterladenskaber — rent

Hoistningen af `isNonTestingPhase` / `heroName` / `heroDelta` ud af `Column`en er **påkrævet** af
PSM-18 (arrangementet skal kende `heroCardPresent` før `Column`en konstrueres) og fjerner samtidig
en reel dobbeltberegning — `isNonTestingPhase` stod to gange med identisk krop.

`heroCardPresent` (`:1858`) er byte-identisk med det gamle `if` (`:2041`). Ingen `!!` indført;
`hero`/`delta` (`:2042-2043`) forbliver non-null via K2's smart cast gennem den stabile lokale
`val` — bekræftet ved at `assembleDebug` og alle syv screenshot-tests kompilerer og renderer.
Ingen nye farver, ingen hex, ingen død kode. **Ingen scope creep fundet.**

---

### 7. Nummereret forskelsliste (til builder / ejer)

1. **[PSM-18] Rummet er flyttet, ikke fjernet — 243,6dp / 237,1dp, målt, bevaret til pixlen.**
   Top-gabet går 28,4dp → **272,0dp** (`no-sets`) og 28,4dp → **265,5dp** (`first-session`).
   "WORKOUT COMPLETE" står nu under viewportets lodrette midte. **Kræver ejerbeslutning før fix.**
2. **[PSM-18] §11 og AC-18 udelukker hinanden — specfejl, ikke builderfejl.** Ægte centrering
   giver L/2 = 125,8dp under sidste kort; AC-18 tillader 60dp. Ethvert loft under 125,8dp gør
   "center" til "bundstil". Revieweren skal omskrive parret, som AC-11c blev det 2026-08-21.
3. **[PSM-18] `implementation_log.md` fører kun det halve regnskab.** 292,0 → 48,4 er ført;
   +243,6dp foroven er ikke, heller ikke under "Resterende risiko". Kodekommentaren `:1706-1708`
   viser at det var kendt. Posten skal have tallet.
4. **[PSM-19] AC-19 er ikke vogtet af nogen assertion eller golden.** `else`-grenen med
   `"e1RM vs All-Time Best"` eksekveres i nul af syv tests, fordi den eneste `periodization`-fixtur
   er `INTENSIFICATION`. Punktummet kan sættes tilbage uden at noget bliver rødt. Luk med én
   fixtur + én `assertExists()`.
5. **[PSM-18] AC-18 er heller ikke vogtet af en assertion** — kun af to golden-billeder i lyst
   tema. En regenindspilning fjerner værnet lydløst. Overvej en positions-assertion frem for kun
   pixels.
6. **[Evidens] Efter-evidensen i `docs/…/screenshots/` er før-evidens under et efter-navn.**
   `postsession-report-{nosets,firstsession}-runde3.png` er md5-identiske med HEAD-goldens.
   Omdøb til `-foer-runde3` og læg de rigtige `-efter-runde3`-kopier ved siden af.
7. **[PSM-18, ikke-blokerende] Mørkt tema er `[UMÅLT]`.** Argumentet holder og er målt transitivt
   (§4), men to `capture(..., dark = true)` ville lukke det direkte.

---

### 8. Opsummeringstabel

| ID | QA-status | Severity | Problem | Næste handling |
| :--- | :--- | :--- | :--- | :--- |
| **#PSM-18** | `RISK` | **Major** | AC-18 opfyldt efter bogstavet (48,4dp), men 243,6dp tomrum er flyttet til toppen; §11 og AC-18 er indbyrdes uopfyldelige | **Ejerbeslutning**, derefter reviewer omskriver AC — ikke `FIX` endnu |
| **AC-18b** | `PASS` | — | Normaltilstanden byte-identisk (md5 uændret) | Godkendt |
| **#PSM-19** | `PASS` | Minor | Strengen er rettet; begge grene ens tegnsætning | Godkendt |
| **#PSM-19** (dækning) | `RISK` | Minor | Grenen eksekveres i nul tests | `FIX [PSM-19]` — fixtur + assertion |
| **AC-R1 / AC-R2** | `PASS` | — | `-light` byte-identisk; øvrige goldens urørte | Godkendt |
| **AC-R3** | `PASS` | — | Ingen farve- eller tokenændring i diffen | Godkendt |
| **Mørkt tema** | `[UMÅLT]` | Minor | Ingen gated dark-goldens; tema-invarians målt transitivt | Anbefalet, ikke blokerende |
| **Evidensfiler** | `RISK` | Minor | Før-evidens arkiveret under efter-navn | Omdøb + tilføj rigtige kopier |

---

### Runde 3 — afslutning, 2026-08-24 (efter rapporten; ejerbeslutning + lukninger)

- **PSM-18:** ejeren accepterede form (A) — **loftet er det bærende krav** (AC-18 vinder; §11's egen skyggerisiko-note kræver loftet), "centreres" præciseret til *"centreres op til loftet; overskydende rum lægges over indholdet"*. Handoff §11 + AC-18 omskrevet med beslutningen. PSM-18 **`[LUKKET 2026-08-24 — ejerens beslutning; målt 48,4dp ≤ 60dp]`**. Forskelle 1-2-3-5 lukket på den læsning (+243,6dp / +237,1dp ført som dokumenteret resterende risiko i `implementation_log.md`).
- **PSM-19 (dækning):** `PostSessionFlashScreenshotTest` +1 test (`topBlockLiftName = null` → else-grenen + blok-grenen pindet samme sted). Forskelle 4 lukket.
- **Evidens (forskel 6):** `-runde3.png` → `-foer-runde3.png` for de to md5-identiske; ægte `-efter-runde3.png`-kopier lagt ved siden af fra arbejdstræets goldens; `-light` omdøbt til `-efter-runde3.png` (byte-identisk før/efter).
- **Mørkt tema (forskel 7, ikke-blokerende):** forbliver `[UMÅLT]` — kandidatfund i `implementation_log.md`, ikke bygget.