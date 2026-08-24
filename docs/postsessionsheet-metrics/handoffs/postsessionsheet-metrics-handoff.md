<!-- version: 4 -->

# HANDOFF — postsessionsheet-metrics

> **v4 (2026-08-24, Runde 3 — frisk review, ingen forudgående FIX-anmodning):** alle sytten
> AC'er fra runde 2 stod PASS, og review-køen var lukket. Denne runde læste koden på ny fordi tre
> commits siden v3 (`0a90c5f`, `481622b`, `2af01b1`) rørte `PostSessionFlashScreen` og
> `PostWorkoutSurveyDialog` uden at nogen af dem har et spor i denne mappe — samme fejlform som
> `PSM-L2` beskriver, gentaget. To fund:
>
> 1. **PSM-18 (HIGH), ny.** Kandidatfund 1 fra 2026-08-19 (`implementation_log.md:619`) er
>    formaliseret og målt præcist: gabet mellem periodiseringskortet og footeren i tilstandene
>    "nul fuldførte sæt" og "første session" er **292,0dp / 285,5dp** — ikke det dengang eyeballede
>    "~500dp", men stadig **ni gange** normaltilstandens 32,4dp. Roden er arkitektonisk, ikke en
>    afstandsfejl: gabet svarer næsten præcist til højden af det hero-sammenligningskort der IKKE
>    renderes i disse to grene (241,1dp + omkringliggende spacere), og ingen kompenserende
>    `Arrangement` fylder det tomrum ud.
> 2. **PSM-19 (LOW), ny.** `WorkoutSessionComponents.kt:1996-1999`: overskriften er `"e1RM vs
>    $blockName Best"` uden punktum efter "vs", men `"e1RM vs. All-Time Best"` MED punktum i
>    testing-fase-grenen. Samme label, to tegnsætninger.
>
> **Rettelse af en stående påstand:** `implementation_log.md`s kandidatfund 3 (2026-08-19) sagde
> at `ui-measure`s Python-script ikke kan køres på denne maskine. **Det er forkert i dag** —
> Python 3.14 findes på `/c/Users/thyge/AppData/Local/Programs/Python/Python314/python.exe`,
> blot ikke på PATH i Git Bash. Alle målinger i denne version er taget med det rigtige værktøj,
> ikke en håndrullet erstatning. Denne fil ejer ikke `implementation_log.md` og retter derfor ikke
> posten der — skrevet her, så en builder ikke arver en forældet begrænsning.
>
> Ingen af runde 2's sytten AC'er er rørt eller genåbnet. PSM-03's `[UMÅLT]`-halvdel står som den
> stod.
>
> **Ejeren interviewet 2026-08-24, samme dag:** PSM-18 er besluttet til form **(A)** —
> `Arrangement.Center` med loft, samme behandling i begge gated grene, form (B) fravalgt. PSM-19
> er bekræftet: punktummet fjernes. Begge specs i §10-11 er opdateret til den besluttede form
> frem for "ejerens valg mellem to former". **Klar til builder.**
>
> Tidligere versioner: `handoffs/history/` — v1, v2 og v3.

**Screen name:** Post-session flow — Session Metrics (ark) og Session Report (skærm)
**Slug:** postsessionsheet-metrics
**Dato:** 2026-08-19, spec-rettet 2026-08-21, Runde 3 tilføjet 2026-08-24
**Runde:** 3 (frisk review; runde 2's AC'er alle PASS og urørte)
**Forrige versioner:** `handoffs/history/postsessionsheet-metrics-handoff-v1.md`,
`-v2.md` og `-v3.md` (v3 = denne fil som den lå før Runde 3)

Flowet er to komponenter. `PostWorkoutSurveyDialog` (arket: SLEEP QUALITY / LIFE STRESS /
SESSION RPE / bodyweight) vises når `uiMeta.showSurvey`; `PostSessionFlashScreen`
(WORKOUT COMPLETE) vises når `uiMeta.isSessionFinished`. De udelukker hinanden i
`WorkoutCalendarScreen.kt:406` og `:428`.

**Rækkevidde, begge veje, med hvem der SÆTTER betingelsen:** `showSurvey = true` skrives i
`WorkoutSessionViewModel.kt:3049` (`openSurvey`) og i `:2652` (`mutation.shouldTriggerSurvey`).
`isSessionFinished = true` skrives ét sted, `:3352`, inde i `finishWorkout`. Ingen af de to
grene er døde.

---

## 0. Læst før der blev skrevet (husregler afsnit 0)

### Skills

`ls .claude/skills/` gav seks: `run-ironlog`, `training-product-review`, `ui-builder`,
`ui-measure`, `ux-qa`, `ux-review`.

- **Brugt: `ux-review`** (frontmatter-navn `ux-auditor`). **Læst fra disk**
  (`.claude/skills/ux-review/SKILL.md`), ikke kaldt som skill — skills er scoped til `repo/` og
  et kald fra et worktree fejler typisk med `Unknown skill`. Proceduren er fulgt som skrevet,
  med den ene afvigelse at ADB-trinnene ikke er kørt; se Input-status.
- **Brugt: `ui-measure`**, også læst fra disk. Hver kontrast- og geometripåstand herunder er
  kørt gennem `uimeasure.py`.
- **Fravalgt: `run-ironlog`** — runden må ikke røre telefonen. Det er ikke en forglemmelse:
  al efter-verifikation i denne runde sker med Roborazzi.
- **Fravalgt: `ui-builder`** og **`ux-qa`** — andre roller.
- **Fravalgt: `training-product-review`** — den ser på appen som ét system; her er det én skærm.

### Ejerbeslutninger runden rører ved

Citeret fra `docs/postsessionsheet-metrics/owner_decisions.md`:

- **PSM-07, ejerens svar 2026-08-13:** *"Skal KPI-tallene have flugten i stedet for labels?
  → **Tallene skal flugte.** LX26's jævne slækfordeling amenderet."* — Denne runde rører ikke
  ved den regel. Den er efterprøvet og holder, se Measured findings.
- **PSM-09:** *"→ **'RPE Match'** — den ene retter sig efter de tre."* Rørt ikke.
- **PSM-10:** *"→ **Én gang for hele arket**."* Rørt ikke.
- **PSM-01:** *"designsystemet har ét token mere … Hvis du hellere vil rette
  `onPrimaryContainer` i det lyse skema og lade det slå igennem overalt, er det en egen runde."*
  Denne runde foreslår **ikke** den omlægning.
- **PSM-04:** *"Prisen: kontrollen ser hårdere ud end før, og bodyweight-feltet lige under
  bruger stadig `outlineVariant`. De to har nu synligt forskellig kantvægt på samme ark."*
  **PSM-13 herunder er den samme afvejning en tredje gang**, på rapportens delta-chips, og
  posten er derfor citeret frem for ignoreret: ejeren har allerede accepteret ét sted at
  `ControlBorder` er kraftigere end 3:1-kravet lyder på.
- **PSM-02:** *"en løfter der trykker to gange på det samme tal … rydder nu sit svar i stedet
  for at bekræfte det … Det er den reelle risiko."* Uændret; PSM-14 handler kun om at bevise
  adfærden, ikke om at ændre den.

**Der findes ingen beslutning imod noget denne runde foreslår.** To poster er derimod
**forældede**, og de står som PSM-L1 og PSM-L2 i afsnit 17.

---

## 1. Input-status

| Felt | Værdi |
| --- | --- |
| Enheds-konfidens | **Middel** for rapporten, **lav-middel** for arket. |
| ADB-status | **Ikke kørt, og må ikke køres.** Runden har ingen adgang til telefonen. |
| Screenshot-status | **Fire nye optagelser fra ejeren, 2026-08-19 kl. 13:49**, alle 1080x2400, fire forskellige md5, format **JPG**. Alle fire viser **Session Report** — to i mørkt tema, to i lyst, hver i top- og scrollet tilstand. **Ingen af dem viser arket.** |
| UI-dump-status | **Findes ikke**, hverken fra denne eller tidligere runder. Ingen påstand herunder hviler på `bounds`, `content-desc`, `selected` eller `Role` fra accessibility-træet. |
| Skærmstørrelse | 1080x2400, aflæst i billederne |
| Density | 2,75 px/dp. **Verificeret i denne runde, ikke antaget:** DONE-knappen måler 154px = 56,0dp = `PrimaryActionHeight` på `…-rapport-lys-top-foer-runde2.jpg`. |
| Offline-test | Nej. Ikke relevant — skærmen skriver kun til Room og starter én `ACTION_SEND`-intent. |
| Efter-verifikation | **Roborazzi**, kørt af builder og QA via `./gradlew verifyDesign`. Ingen enhedsscreenshots. |

### Runde 3 — ny evidens (2026-08-24)

Kilde: **Roborazzi**, ikke ejerens telefon (samme begrænsning som runde 2 — ADB må ikke køres i
denne runde). Testene `PostSessionFlashScreenshotTest` og `PostWorkoutSurveyScreenshotTest` blev
kørt på ny med `./gradlew recordRoborazziDebug`, som genererer alle tolv eksisterende goldens
friskt mod HEAD (`e0c7060`). Seks kopieret ind under `screenshots/*-runde3.png`:
`postsession-report-light`, `-dark`, `-nosets`, `-firstsession`, `-blockisalltime`, `-backedup`,
plus alle seks ark-tilstande (`postsession-survey-{empty,incomplete,selected}-{light,dark}`).

**Densitet:** `@Config(qualifiers = "w393dp-h873dp-440dpi")` i begge testfiler → 440/160 =
**2,75 px/dp**, samme skala som ejerens POCO F5. Billederne er PNG, 1080×2400, ingen JPEG-ringing.

**Målt med `ui-measure rhythm --px-per-dp 2.75`** (se v4-noten øverst for hvorfor scriptet nu kan
køres):

| Golden | Gab periodiseringskort → footer |
| --- | --- |
| `post-session-report-light` (fuld tilstand, hero-kort til stede) | 89px = **32,4dp** |
| `post-session-report-no-sets` | 803px = **292,0dp** |
| `post-session-report-first-session` | 785px = **285,5dp** |

Ingen af de to gab-tilstande er fotograferet i mørkt tema i denne runde — arkitekturen (samme
`if`/`else if`/`else`-kæde, samme `Column`) er tema-uafhængig, men det eksakte pixeltal i mørk er
`[UMÅLT]`.

### Filnavne, og hvorfor de hedder `-foer-runde2`

De fire nye ligger under konventionen del-tema-tilstand-fase, som de tolv fra runde 1 allerede
bruger:

| Fil | Tilstand | Tema, målt i pixel | md5 |
| --- | --- | --- | --- |
| `screenshots/postsessionsheet-metrics-rapport-moerk-top-foer-runde2.jpg` | Rapport, toppen | Mørk — baggrund `#0F0F0F`, kort `#1A1A1A` | 6f757ba1… |
| `screenshots/postsessionsheet-metrics-rapport-moerk-scrollet-foer-runde2.jpg` | Rapport, scrollet til bunden | Mørk | 0e380b95… |
| `screenshots/postsessionsheet-metrics-rapport-lys-scrollet-foer-runde2.jpg` | Rapport, scrollet til bunden | Lys — baggrund `#E9ECF1` | 77208d0f… |
| `screenshots/postsessionsheet-metrics-rapport-lys-top-foer-runde2.jpg` | Rapport, toppen | Lys — baggrund `#E9ECF1`, kort `#FFFFFF` | 4a87b5ed… |

`-foer` alene var optaget: runde 1's fire før-billeder hedder allerede
`…-rapport-lys-top-foer.jpg` og så videre. `-foer-runde2` kolliderer ikke og læser i tråd med
`-efter-runde1`. Tema er afgjort på en pixelprobe i hver fil, ikke på filnavnet.

**JPG, ikke PNG, og det er efterprøvet at det ikke koster noget her.** Hver flade-probe herunder
landede inden for to niveauer pr. kanal af det token koden angiver, de fleste eksakt.
Glyf-kontrast er derfor målt på tokens og kun bekræftet på flader.

### Usikkerheder — skrevet ned frem for udfyldt

- **Arket er ikke fotograferet i denne runde.** Det er efterprøvet at det ikke er nødvendigt for
  at bedømme dets *udseende*: `PostWorkoutSurveyDialog` har siden runde 1's efter-billeder
  (2026-08-13 21:29) kun ændret sig i haptik-kaldet
  (`haptic.performHapticFeedback(TextHandleMove)` → `haptic.perform(TouchRole.TICK)`), målt ved
  at diffe funktionen fra `8798311` mod HEAD. Runde 1's seks ark-billeder er derfor stadig
  gyldig evidens for arkets nuværende tilstand.
- **De tre åbne ID'er fra runde 1 — PSM-02, PSM-03, PSM-05 — er stadig ubeviste**, og de kan
  ikke lukkes på et billede ejeren tager. De kan lukkes uden telefonen; se PSM-14.
- **TalkBack er aldrig kørt** på nogen af de to komponenter, og må ikke tændes (CLAUDE.md
  regel 30). Den hørbare halvdel af PSM-03 forbliver `[UMÅLT]`.
- **`incompleteSets > 0` og `totalCompletedSets == 0`** kan ikke fremkaldes i ejerens data uden
  at ødelægge en session. Begge kan pinnes med Roborazzi; se PSM-14 og PSM-17.
- **`dynamicColor` er efterprøvet slået fra** — `Theme.kt:867`, default `false`, ingen call site
  overskriver den. Uden det var hver hex-baseret påstand i dette dokument ugyldig.

---

## 2. Executive summary

> **Runde 3-opdatering:** teksten herunder er runde 2's og er historisk korrekt for dengang.
> **PSM-11 og PSM-12 er begge `[LUKKET]` i dag** (se §17) — de beskrives stadig her fordi
> forbedringen fra runde 1 er den kontekst der forklarer hvorfor skærmen scorer, som den gør.
> Det nye, ubyggede fund er **PSM-18** (§10-11): 292,0dp / 285,5dp tomt rum i to gated tilstande,
> ni gange normaltilstandens gab.

**Score: 4 af 5.** Op fra 3 i runde 1. **Uændret i runde 3** — PSM-18 rammer kun to gated grene,
ikke skærmens hyppigste tilstand, men holder scoren fra en 5'er.

Rapporten er blevet mærkbart bedre siden runde 1, og det er værd at vide *hvorfor* før noget
røres: DONE er nu en 56dp knap i fuld bredde i tommelzonen frem for halvdelen af en 1:1-række,
Export CSV er demoteret til neutral, "SESSION REPORT"-eyebrow'en er væk, og de fire KPI-fliser
læses ens. **De fire tal deler nu grundlinje i BEGGE rækker** — målt 0,4dp i øverste og 0,0dp i
nederste, mod runde 1's 17,1dp og 12,7dp. Ingen tekst i nogen af de to temaer ligger under
WCAG AA.

**Værste blocker: PSM-11.** Sammenligningskortet trykker **det samme tal to gange** — `+27.1 KG`
under overskriften "NEW BLOCK PR" og `+27.1 KG` igen fire linjer nede under "All-time — same
lift". Det er ikke en tilfældighed i ejerens data: blok-deltaet er
`sessionMaxE1RM − blockBest` og all-time-deltaet er `sessionMaxE1RM − historicalBest1RM`
(`AnalyticsCalculator.kt:156` og `:141`), og de er identiske hver eneste gang løfterens
all-time-bedste blev sat inde i den igangværende blok — hvilket er normaltilfældet for en løfter
der gør fremskridt. Kortet bruger en divider, en sektionslabel, en række og en chip på at gentage
et tal det lige har vist, under to labels der inviterer til at sammenligne to tal som ikke kan
være forskellige. **Screenshot-testens fixtur gør dem forskellige** (−7,9 mod +3,9), hvilket er
præcis derfor ingen golden nogensinde har vist tilstanden.

**Næstværst: PSM-12.** Appens eneste uigenkaldelige handling — Delete Workout — er nåelig fra
rapporten, to tryk fra en skærm der ikke kan vise hvad den ville slette.

---

## 3. Measured findings

### Metode

Kontrast er målt på tokens i `Theme.kt` med `ui-measure contrast`, komposit i UI'ets egen
stakorden (signal-tints @ `SIGNAL_TINT_ALPHA` = 0,12; `outlineVariant` = `SlateGray` @0,65).
Hver flade er derefter bekræftet med `ui-measure probe` på de nye optagelser.

| Flade | Token i koden | Målt i pixel | Billede |
| --- | --- | --- | --- |
| Rapportens baggrund, lys | `#E9ECF0` | `#E9ECF1` | rapport-lys-top-foer-runde2 |
| Rapportens baggrund, mørk | `#0F0F0F` | `#0F0F0F` | rapport-moerk-top-foer-runde2 |
| Kortflade (`surface`), lys | `#FFFFFF` | `#FFFFFF` | rapport-lys-top-foer-runde2 |
| Kortflade (`surface`), mørk | `#1A1A1A` | `#1A1A1A` | rapport-moerk-top-foer-runde2 |
| Neutral KPI-flise (`surfaceVariant`), lys | `#F3F4F6` | `#F3F4F6` | rapport-lys-top-foer-runde2 |
| Neutral KPI-flise, mørk | `#262626` | `#262626` | rapport-moerk-top-foer-runde2 |
| Block PRs-flisens fyld, lys | `#D0E3DC` (grøn @0,12 over baggrund) | `#D0E3DD` | rapport-lys-top-foer-runde2 |
| Block PRs-flisens fyld, mørk | `#102116` | `#102216` | rapport-moerk-top-foer-runde2 |
| Success-chippens fyld, lys | `#E3F4E9` (grøn @0,12 over `surface`) | `#E3F5E9` | rapport-lys-top-foer-runde2 |
| Success-chippens fyld, mørk | `#1A2A20` | `#1A2C20` | rapport-moerk-top-foer-runde2 |

Ti prober, alle inden for to niveauer pr. kanal, de fleste eksakte. De tokens der er målt på, er
dem der nåede skærmen.

### Kontrast — Session Report

Kravet er 4,5:1 for almindelig tekst, 3:1 for ikke-tekst, og domænets skarpere **7:1 for
kritiske tal**. Temaets `headlineMedium` bærer KPI-tallene; `labelMedium` er 12sp og `labelSmall`
11sp, så ingen af labels'ne køber store-tekst-undtagelsen.

| Element | Lys | Mørk | Krav | Dom |
| --- | --- | --- | --- | --- |
| WORKOUT COMPLETE (`onBackground`) | 14,97:1 | 17,42:1 | 4,5:1 | PASS |
| KPI-tal på neutral flise (`onSurface`) | 16,12:1 | 13,75:1 | 7:1 | PASS |
| KPI-label/enhed/caption (`onSurfaceVariant`) | 9,37:1 | 5,96:1 | 4,5:1 | PASS |
| KPI-tal på Block PRs-flisen (`onSurface` på grøn tint) | 13,27:1 | 15,25:1 | 7:1 | PASS |
| Block PRs-label + pokal (`SignalGreenOnTint` på grøn tint) | **5,33:1** | 9,63:1 | 4,5:1 tekst / 3:1 ikon | PASS, snævrest i **lyst** |
| "in Intensification" (`onSurfaceVariant` på grøn tint) | 7,71:1 | 6,61:1 | 4,5:1 | PASS |
| Info-rækken "Lower volume expected…" (`onSurfaceVariant` på baggrund) | 8,70:1 | 7,55:1 | 4,5:1 | PASS |
| Kortkicker "e1RM vs …" (`TextBlue` på `surface`) | 8,72:1 | 9,65:1 | 4,5:1 | PASS |
| "NEW BLOCK PR" (`SignalGreenOnTint` på `surface`) | 7,13:1 | 9,99:1 | 4,5:1 | PASS |
| Løftenavn (`onSurface` på `surface`) | 17,74:1 | 15,81:1 | 4,5:1 | PASS |
| Kortets brødtekst (`onSurfaceVariant` på `surface`) | 10,31:1 | 6,86:1 | 4,5:1 | PASS |
| Success-chippens tekst (`SignalGreenOnTint` på grøn tint) | 6,24:1 | 8,63:1 | 4,5:1 | PASS |
| DONE-label (`onPrimary` på `primary`) | 5,17:1 | **4,82:1** | 4,5:1 | PASS, skærmens tyndeste margin |
| Export CSV (`onSurfaceVariant` på `surface`) | 10,31:1 | 6,86:1 | 4,5:1 | PASS |
| **Neutral delta-chip: fyld mod flisen** | **1,00:1** | **1,00:1** | 3:1 | **FAIL** — se PSM-13 |
| **Neutral delta-chip: kant mod flisen** | **2,39:1** | **2,09:1** | 3:1 | **FAIL** — se PSM-13 |
| Success-chippens fyld mod kortet (ikke-tekst) | 1,11:1 | 1,17:1 | 3:1 | teksten bærer, se PSM-13 |
| Periodization-chippen (`surfaceVariant` på `surface`) | 1,10:1 | 1,15:1 | 3:1 | ikke-interaktiv, se PSM-13 |
| `CardHairline` mod baggrund | 2,14:1 | 2,54:1 | 3:1 | **stående valg**, ikke genåbnet |

**Ingen tekst i nogen af de to temaer ligger under 4,5:1.** Det er første gang det kan skrives om
rapporten på grundlag af optagelser i begge temaer.

**Den lyse er den snævreste to steder** — Block PRs-labelen 5,33:1 mod mørks 9,63:1, og DONE
5,17:1 mod 4,82:1 den anden vej. Ingen af dem er et fund; de står her fordi "mørk er nok det
værste" er den antagelse `ui-measure`-skillen advarer imod, og den holder ikke her.

### Neutral delta-chip — målt i pixels, ikke kun i tokens

Fra `probe` tværs over chippens venstre kant på `…-rapport-lys-top-foer-runde2.jpg`, y=660:

- x 186-188: `#F3F4F6` — flisens flade
- x 189-191: `#9C9FA6` / `#9B9FA8` — kantens kerne
- x 192-194: `#F3F4F6` — chippens indre

Chippens **indre er bit-identisk med flisen udenom**. Det samme i mørk: `#262626` udenfor,
`#53585E` i kanten, `#262626` indenfor. Kanten er 3px bred ved 2,75 px/dp, altså en rigtig 1dp
streg og ikke et antialiasing-artefakt — samme kontrol som den der aflivede runde 1's falske
2,07:1-fund.

### Geometri — flugten holder, målt på de nye optagelser

`ui-measure rhythm` på `…-rapport-lys-top-foer-runde2.jpg`, 2,75 px/dp:

| Række | Venstre flise | Højre flise | Forskel |
| --- | --- | --- | --- |
| **Øverste:** Duration `64` mod Volume `8,002` | y 553-593 | y 552-601 | **1px = 0,4dp** ved overkant |
| **Nederste:** RPE `+0.2` mod Block PRs `2` | y 1074-1115 | y 1074-1114 | **0px = 0,0dp** |

De 8px forskel ved Volume-tallets *underkant* er kommaets underlængde i `8,002`, ikke en
forskydning: overkanterne er 552 og 553.

Til sammenligning målte runde 1 **17,1dp** i øverste række og **12,7dp** i nederste, og
`owner_decisions.md` beskriver stadig den nederste som åben og uløst. **Begge er lukket.**
Øverste af PSM-07, nederste af `UX-10` (commit `44d720e`).

Øvrige mål på samme billede:

- DONE: **154px = 56,0dp** høj, **990px = 360,0dp** bred, y 1951-2104 — 81-88 % nede, prime
  thumb zone.
- Export CSV: label y 2157-2192, trykmål `heightIn(min = SecondaryActionHeight)` = 48dp.
- Periodization-kortet, quiet-grenen, på `…-rapport-lys-scrollet-foer-runde2.jpg`: kortkant
  y 1570, label y 1610-1633 → **12,0dp** over labelen; chippens underkant til kortkanten
  **19,3dp**. Se PSM-16.

---

## 4. Ergonomi

**Fitts.** DONE måler 56,0 × 360,0dp — over de 56-64dp skillen anbefaler for kritiske handlinger
ved træthed i den ene akse, og hele skærmbredden i den anden. Export CSV har 48dp minimum.
ADVANCE (ikke i disse optagelser; quiet-grenen er fremme) er `PrimaryActionHeight` = 56dp,
bevidst valgt. Ingen mål under grænsen.

Arket er uændret siden runde 1's måling: skalaceller 68,9 × 48,0dp, bodyweight-feltet 55,6dp,
SAVE & FINISH 56,0dp, CANCEL 47,6dp. **De 4,4dp mellem RPE's to bånd står stadig**, under de 8dp
skillen sætter som minimum mellem targets, på netop den kontrol hvor et fejltryk er dyrest.
PSM-02 er den afbødning der blev valgt frem for at flytte båndene; den er stadig ubevist
(PSM-14).

**Hoober.** Rapportens eneste altid-tilgængelige handling ligger i bundbjælken i prime zone.
ADVANCE ligger i indholdet og kan scrolle ud af syne. Det er et **stående valg** fra runde 1
(*"hvilket er rigtigt, fordi den ikke er den handling skærmen findes for"*) og genåbnes ikke.

**Én ting er blevet bedre og må ikke ødelægges:** `UX-01` fjernede 1:1-vægtningen mellem DONE og
EXPORT CSV. En senere runde der "genindfører symmetri" i bundbjælken ruller den tilbage.

---

## 5. Kognitiv belastning

**Hicks.** Rapporten har ingen handlinger over folden og to i bunden (DONE, Export CSV), plus
ADVANCE i indholdet når ugen er færdig. Det er inden for grænsen. **Men den har tre usynlige
til:** top-barens overflow-menu bærer Edit Targets, Edit Sets og — efter ét klik — Delete
Workout. Se PSM-12.

**Millers.** Fliserne chunker rigtigt: "8,002 KG / all completed sets / −800 KG / vs same
workout · −9 %" er fire typografiske niveauer af én oplysning. Sammenligningskortet gør det
modsatte, se PSM-11.

**Visuelt hierarki.** Rækkefølgen er WORKOUT COMPLETE → fire fliser → info-række →
sammenligningskort → periodiseringskort → footer. Det der kan handles på (ADVANCE, DONE) ligger
sidst og nederst, hvilket er besluttet. Det der skal aflæses på under to sekunder ligger øverst.
Korrekt.

**Glanceability.** De fire tal måler 13,3-16,1:1 og er `headlineMedium` Black i mono med `tnum`.
De er skærmens stærkeste element, og det er de rigtige fire.

---

## 6. HCD-analyse

**User intent.** Skærmen svarer på "hvad blev det til". Den gør det på fire tal og ét kort.

**Error prevention.** Svag på præcis ét sted, og det er det farligste: PSM-12. Alt andet er
stramt — advance-knappen har en bekræftelsesdialog der navngiver konsekvensen,
`isBottomNavVisible` er allerede afledt så tab-baren ikke konkurrerer med DONE
(`WorkoutSessionViewModel.kt:418`), og arkets scrim-veto ligger i `confirmValueChange` og ikke
kun i `onDismissRequest`.

**Feedback.** `exportSessionData` (`:3368`) starter en `ACTION_SEND`-chooser og skriver
`errorMessage` hvis ingen app kan tage imod. `SnackbarHost` ligger i den ydre `Box`
(`WorkoutCalendarScreen.kt:704`), **søskende til if/else'en**, så beskeden når rapporten. Det er
efterprøvet og er ikke et fund. To tavse udgange findes dog: `pageCache[date] ?: return@launch`
og `pageState.workout ?: return@launch` giver intet svar overhovedet. Ikke nåelig fra rapporten,
hvor begge nødvendigvis findes; noteret som PSM-N7, ikke rejst.

**Systemstatus.** Rapporten siger ikke fra når sessionen ikke indeholdt noget. Se PSM-17.

**Accessibility.** Rapporten har ingen `contentDescription` og ingen semantisk gruppering: hver
flise annonceres som fem løsrevne tekstknuder ("Duration", "64", "MIN", "+29 MIN", "vs same
workout"). Det står i State-gaps frem for som et ID: PSM-03 fra runde 1 er stadig åben på arket,
TalkBack må ikke tændes, og at lægge mere uverificerbart arbejde oven på et uverificerbart ID
gør ingen af delene færdig.

---

## 7. Styrkeløft-evaluering

**Aflæselighed.** Alle fire tal rydder domænets 7:1 med god margin. Tonnage er afrundet og
tusindtalssepareret med `Locale.US` (`formatTonnage`, `:2395`). kg-deltaer går gennem
`formatSignedKg`, som er `Locale.US` og én decimal (`Formatters.kt:73`). **Regel 28 er overholdt
overalt på denne skærm** — efterprøvet i kilden, ikke antaget. Ingen af tallene går gennem
`formatWeight` (regel 29).

**Genskin.** Det svageste element under genskin er DONE-labelen ved 4,82:1 i mørkt tema. Det er
en knap, ikke et tal, og den bærer ikke mening alene.

**Sætlogning under træthed.** Ikke relevant på rapporten. På arket er det stadig SAVE & FINISH
bag `incompleteSets`-linjen der gør ulogede sæt endelige — og den linje er stadig ikke set
rendret i nogen tilstand.

---

## 8. Skærmen som helhed

Fire spørgsmål, hver besvaret.

**1. Viser to kort det samme tal — er ét udledt af det andet?**

**Ja, og regnestykket er:** blokdelta = `sessionMaxE1RM − blockBest`
(`AnalyticsCalculator.kt:156`), all-time-delta = `sessionMaxE1RM − historicalBest1RM` (`:141`).
Differencen mellem dem er `historicalBest1RM − blockBest`, som er **nul hver gang løfterens
bedste nogensinde for det løft blev sat inde i den igangværende blok**. På ejerens optagelse står
`+27.1 KG` to gange, og de fire linjer imellem dem påstår at det er to sammenligninger.
**PSM-11.**

Det andet par er derimod i orden og skal ikke røres: KPI-flisen "Block PRs 2" og kortets to
navngivne PR'er er en optælling og dens medlemmer, ikke to udgaver af samme tal. `UX-08` byggede
netop den forbindelse med vilje.

**2. Burde flere kort være ét?**

Nej for de fire fliser: hver understøtter en navngivelig beslutning — volumen mod samme workout
("gjorde jeg arbejdet"), RPE Match ("lå indsatsen hvor den skulle"), Block PRs ("flyttede noget
sig"). **Duration er den svageste**, og det er appen selv der siger det: `deltaPositive = false`
er sat *med vilje* så chippen bliver NEUTRAL, fordi "a longer session is neither good nor bad".
En flise hvis eget mærke siger at tallet hverken er godt eller skidt, understøtter svært en
beslutning. **Det er et spørgsmål til ejeren, ikke en spec** — PSM-Q1.

**3. Bryder ét kort skærmens konvention?**

`RpeStatusKpiBlock` (`:2958`) er ikke et `KpiBlock`-kald men en håndbygget tvilling med sin egen
`Surface`, sin egen `Column` og sin egen padding. `UX-10` fik de fire fliser til at læses ens ved
at **redigere begge komponenter**. Det er PSM-N2's fejlform et niveau op: to ting der skal holdes
i sync i hånden. Afvigelsen er reel, men arvet og ikke besluttet — noteret som **PSM-N5**, ikke
som et ID, fordi at samle dem er en refaktorering og ikke et UX-fund.

**4. Leder det der kan handles på?**

Nej — og det er besluttet. Se Ergonomi.

---

## 9. Ordlyd

Hvert forslag er **`[FORSLAG — ejerens ordlyd]`**. Ordlyd afgøres i `owner_decisions.md`.

- **Kortet modsiger sig selv over fire linjer.** "Block best, not all-time." står som anden linje
  i kortet; fire linjer nede står "All-time — same lift" med et all-time-tal. Sætningen blev
  skrevet af `UX-09` for at navngive hvilket grundlag der **ikke** bruges til overskriften — men
  den læses som at all-time ikke er på kortet, og det er den. Behandles sammen med PSM-11, som
  alligevel omskriver blokken.
- **"All-time — same lift" og "vs all-time best" siger det samme to linjer i træk.** Kommentaren
  ved `:2118` fjernede allerede løftenavnet fra den nederste af netop den grund; den anden
  halvdel af gentagelsen står tilbage. Fold ind i PSM-11.
- **"vs same workout" står to gange side om side** i øverste fliserække, én gang under hver chip.
  Hver caption scoper sin egen chip, så de er ikke redundante i streng forstand — men linjen
  læses to gange på samme vandrette bånd. Lav prioritet; en flytning til én linje under rækken
  koster layout og er ikke oplagt bedre.
- **"Wk 3" står to gange på skærmen.** Top-barens undertitel bygges af `formatPeriodizationTag`
  (`IronLogScaffold.kt:224`) og periodiseringschippen af "Wk N · session M of K"
  (`WorkoutSessionComponents.kt:2303`). LX27 fjernede programnavn og bloktag fra kortet af præcis
  den grund og lod ugen stå. **PSM-15.**
- **Går appen i god for sit eget valg?** Ikke længere. `UX-09` fjernede "Block best is the fair
  comparison here". Ingen nye tilfælde fundet.
- **Modsiger en overskrift sit eget tal?** Nej, ingen fundet i denne runde.

---

## 10. Prioriteret action-tabel

| ID | Severity | Screen/Component | Problem | Specification | Success metric |
| --- | --- | --- | --- | --- | --- |
| **PSM-11** | **BLOCKER** | Rapport · sammenligningskortet | Det samme tal trykkes to gange, `+27.1 KG` under "NEW BLOCK PR" og `+27.1 KG` under "All-time — same lift". De to deltaer er identiske hver gang all-time-bedste blev sat i den igangværende blok. Fire linjer og en divider bruges på at gentage et tal, under labels der påstår to sammenligninger. Dertil siger "Block best, not all-time." lige over en all-time-blok | Når de to deltaer er lig hinanden ved den trykte præcision (0,1 kg, `formatSignedKg`), må all-time-blokken **ikke gentage tallet**. Enten konstateres det i én linje at blok-bedste ER all-time-bedste, eller blokken udelades. Ordlyden er ejerens. Når de er forskellige, står blokken uændret | På en golden med en fixtur hvor `topLiftDelta == topBlockLiftDelta`: den streng `formatSignedKg` giver for det delta optræder **præcis én gang** i kortet. Assertion, ikke øjemål |
| **PSM-12** | **HIGH** | Rapport · top-barens overflow-menu | "Edit Sets" er live mens rapporten dækker siden, og bag den bliver "Delete Workout" synlig. Rækkevidde bevist: `WorkoutSessionViewModel.kt:3343` sætter `isCompleted = true` og `:3352` sætter `isSessionFinished = true` i samme `finishWorkout`; menuen gater på `isCurrentPageCompleted` henholdsvis `isEditingCompletedSession`; `setEditCompletedSession` (`:650`) rydder ikke `isSessionFinished`, så rapporten bliver stående og de sæt man lige har låst op, er usynlige | **Ejerens valg mellem to former.** (A) De to punkter tilbydes ikke mens `isSessionFinished` er sandt. (B) "Edit Sets" lukker rapporten ved bekræftelse, så de oplåste sæt er på skærmen. Ikke begge, og ikke en tredje | En test der driver `finishWorkout` og asserterer på de to tilstandsflag: efter den valgte form kan `isEditingCompletedSession` ikke være sand samtidig med `isSessionFinished`, eller menupunkterne er ikke tilbudt. Ingen enhed |
| **PSM-13** | MEDIUM | Rapport · `KgDeltaChip`, NEUTRAL-rollen | Chippens fyld er `surfaceVariant`, altså **bit-identisk med KPI-flisen den ligger på** — målt 1,00:1 i tokens og i pixels i begge temaer. Dens eneste afgrænsning er `outlineVariant`, målt **2,39:1 lys / 2,09:1 mørk** mod 3:1-gulvet. To kommentarer i samme fil er desuden uenige: `:2372` siger "neutral = surfaceVariant filled … hairline for at holde chippen separabel", `:2530` siger "Neutral = surface-fill på surfaceVariant-kortet (kontrast)" | Neutral-chippens afgrænsning skal rydde 3:1 mod den flade den ligger på, i begge temaer. `ControlBorder` findes til det og måler 6,87:1 / 5,96:1 — samme substitution som PSM-04 lavede på skalacellerne, og ejeren har allerede accepteret prisen dér. Ret den kommentar der er forkert; behold den der er rigtig | ≥3:1 i begge temaer, målt på tokens. Chippen skal stadig læses som underordnet success-chippen, ikke som en knap. Pinnes på `post-session-report-light` og `-dark` |
| **PSM-14** | MEDIUM | Ark · hele komponenten | **`PostWorkoutSurveyDialog` har nul Roborazzi-goldens.** Derfor står runde 1's PSM-02, PSM-03 og PSM-05 stadig åbne — og runde 1's log begrunder det med at PSM-02 *"kan ikke enhedstestes … en Compose-UI-test ville kræve `connectedAndroidTest`"*. **Det er efterprøvet forkert:** repoet kører allerede Compose-interaktionstests på JVM under Robolectric, fx `performClick` i `BlockLiftsLargeFontScreenshotTest.kt:110` og i `OverallCardTest.kt` | Arket får goldens i begge temaer i mindst tilstandene: alle skalaer ubesvarede, én normal + én kritisk markering, og `incompleteSets > 0`. Dertil to JVM-tests: genklik på den valgte celle giver `null` tilbage (PSM-02), og cellerne bærer `Role.RadioButton` + valgt/ikke-valgt med skalalabelen som `heading` (PSM-03, den målbare halvdel) | PSM-02 og PSM-05 lukkes helt. PSM-03 lukkes for semantik-træet; **den hørbare halvdel forbliver `[UMÅLT]`** og skal skrives sådan, ikke lukkes |
| **PSM-15** | LOW | Rapport · periodiseringschippen | "Wk 3" står to gange på skærmen — i top-barens undertitel (`IronLogScaffold.kt:224`) og i chippen (`WorkoutSessionComponents.kt:2303`). LX27 fjernede programnavn og bloktag fra kortet af netop den grund og lod ugen blive | Chippen dropper `Wk N` -præfikset og siger kun det der er dens eget: sessionens position i ugen | Chippens tekst er "session 3 of 5". Pinnes på `post-session-report-light`, som allerede rammer denne gren (`weekSessionsDone = 1` af `5`) |
| **PSM-16** | LOW | Rapport · periodiseringskortet, quiet-grenen | Kortet er bundtungt: målt **12,0dp over labelen mod 19,3dp under chippen**. Årsagen er en `Spacer(8.dp)` efter chippen med intet under sig, oven i kortets egne 12dp bundpadding | Den afsluttende `Spacer` i `else`-grenen udgår. Advance-grenens `Spacer` mellem knap og statuschip er en anden og skal blive | Over- og underkant inden for 2dp af hinanden, målt med `ui-measure rhythm` på `post-session-report-light` |
| **PSM-17** | LOW | Rapport · nul fuldførte sæt | Med `totalCompletedSets == 0` renderer **hverken** sammenligningskortet **eller** `UX-11`s "Nothing to compare against yet"-linje — begge er gated på `> 0`. Skærmen viser da `0 KG / all completed sets`, `0` PR'er og `—` RPE uden ét ord om at sessionen ikke registrerede noget. Nåelig: `finishWorkout` (`:3067`) har ingen sætoptællings-vagt, og "Finish Workout" gater kun på `hasActiveWorkout` | Tilstanden får én linje der siger hvad der skete, i samme form som `UX-11`s. `UX-11`s egen begrundelse holder stadig — man må ikke love et grundlag næste gang — så linjen skal **konstatere** og ikke **love**. Ordlyden er ejerens | En golden med `totalCompletedSets = 0` viser en linje. Ingen kodesti hvor sammenligningszonen er helt tavs |
| **PSM-18** | **HIGH** | Rapport · hele skærmens layout, to grene | Når `totalCompletedSets == 0` eller sammenligningskortet er gated fra (ingen forrige session), er der **292,0dp / 285,5dp** tomt mellem periodiseringskortet og footeren — mod 32,4dp i normaltilstanden, altså **~9×**. Roden: `Column`en stabler kortene uden `Arrangement.SpaceBetween`/`weight`, så når hero-kortet (241,1dp) udebliver, arver footeren ikke dets plads — den forbliver bundet til `bottomBar` og resten af skærmen bliver luft. Nåeligt: `finishWorkout` har ingen sætoptællings-vagt (PSM-17's egen begrundelse), og "første session" rammes hver gang et program-day køres første gang | **Ejerens valg (interview 2026-08-24): form (A).** `Arrangement.Center` på den scrollende `Column`, betinget af at hero-kortet er fraværende, med et loft på det resulterende gab (se AC-18). Samme behandling i begge gated grene. Form (B) — vægtet `Spacer` — blev tilbudt og fravalgt; se §11 | Målt med `ui-measure rhythm` på `post-session-report-no-sets` og `-first-session`: gab mellem sidste indholdskort og footer ≤ 60dp (dobbelt normaltilstandens 32,4dp, med margin), begge tilstande, begge temaer |
| **PSM-19** | LOW | Rapport · sammenligningskortets header | `"e1RM vs $blockName Best"` (`:1997`, ingen periode) og `"e1RM vs. All-Time Best"` (`:1999`, periode efter "vs") er samme label i to grene af samme `if`, med forskellig tegnsætning. Ikke fotograferet i denne runde — testing-fase-grenen (`isNonTestingPhase == false`) har ingen golden | **Ejerens valg (interview 2026-08-24): bekræftet.** Fjern punktummet i All-Time-varianten, så begge læser "vs" uden punktum — konsistent med den gren der allerede er fotograferet og godkendt | Begge strenge i kildekoden er byte-identiske efter "e1RM vs" bortset fra selve navnet. Ny golden for testing-fase (Peak/Deload) valgfri, men anbefales — grenen har nul goldens i dag |

Ni rækker. Runde 1 lukkede syv af sine egne, resten af skærmen måler rent, og Runde 3 lægger to
nye til — den ene (PSM-18) formaliserer et kandidatfund der har stået ubygget siden 2026-08-19.

---

## 11. Detailed specifications

### PSM-11 — sammenligningskortet må ikke trykke ét tal to gange

**Hvad/hvor.** `PostSessionFlashScreen`, blokken "All-time — same lift" (`:2100-2141`), som
renderes når `isNonTestingPhase && allTimeForHero != null`.

**Nuværende problem, målt på `…-rapport-lys-top-foer-runde2.jpg` og
`…-rapport-moerk-top-foer-runde2.jpg`:** kortet trykker `+27.1 KG` i hero-rækken og `+27.1 KG`
igen i all-time-rækken, med en divider og en sektionslabel imellem. Begge chips er
`SignalRole.SUCCESS`, altså samme farve og samme form.

**Hvorfor det ikke er ejerens data der er specielle.** `heroDelta` er `topBlockLiftDelta`, altså
`sessionMaxE1RM − blockBest`. `allTimeForHero.deltaKg` er `sessionMaxE1RM − historicalBest1RM`.
Differencen er `historicalBest1RM − blockBest`, som er **nul hver gang all-time-bedste blev sat i
den igangværende blok**. For en løfter der slår sine egne rekorder inde i blokken, er det
normaltilfældet — ikke kanten.

**Hvorfor det slap igennem.** `PostSessionFlashScreenshotTest`s fixtur har
`topLiftDelta = -7.9` og `topBlockLiftDelta = 3.9`. Goldenen fotograferer altså netop det
tilfælde hvor de to tal er forskellige. En golden er kun så god som sin fixtur.

**Ønsket ændring.** Når `formatSignedKg(heroDelta)` er lig `formatSignedKg(allTimeForHero.deltaKg)`,
må all-time-blokken ikke gentage chippen. To former er acceptable, og valget er ejerens:

- **(A)** blokken erstattes af én linje der konstaterer at blok-bedste også er all-time-bedste,
  uden et tal.
- **(B)** blokken udelades helt, og hero-rækkens mærke bærer oplysningen.

Når de to tal er forskellige, står blokken **uændret**.

**Skyggerisici.** (B) fjerner en oplysning i det tilfælde hvor den intet tilføjer, men gør
kortets højde afhængig af en talsammenligning — to sessioner i træk kan give kort af forskellig
højde uden synlig grund. (A) koster en linje der altid er sand og aldrig er et tal.

**Ordlyd er ejerens.** Skriv den ikke fra builderen uden `[AUTO-BESLUTTET — kræver ejer-review]`.

### PSM-12 — hvad overflow-menuen må tilbyde på rapporten

**Rækkevidde, hele kæden, med hvem der sætter hvad:**

1. `finishWorkout` skriver `workout = w.copy(isCompleted = true)` i sidecachen
   (`WorkoutSessionViewModel.kt:3343`) og `isSessionFinished = true` (`:3352`) i samme funktion.
2. `scaffoldUiState` udleder `isCurrentPageCompleted = page?.workout?.isCompleted == true`
   (`:492`).
3. `IronLogScaffold` viser "Edit Sets" når `isCurrentPageCompleted`, og "Delete Workout" når
   `hasActiveWorkout || isEditingCompletedSession`.
4. `WorkoutCalendarScreen.kt:406` erstatter hele sidens indhold med `PostSessionFlashScreen` når
   `isSessionFinished`.
5. Bekræftelse af "Edit finished session?" kalder `setEditCompletedSession(true)` (`:650-652`),
   som **kun** flipper det ene flag.

Resultatet: fra rapporten er det to tryk og en bekræftelse til at "Delete Workout" er synlig, og
handlingen sletter den session hvis rapport står på skærmen — som ikke kan vise et eneste af de
sæt der forsvinder. Dialogens egen tekst er korrekt ("cannot be undone"), men den er den eneste
beskyttelse tilbage.

Bemærk at samme runde (`6088278`) allerede fjernede tab-baren fra denne skærm med begrundelsen
*"DONE er skærmens vej ud, og med tab-baren under var den én af seks"*. Top-barens menu er den
samme betragtning én komponent længere oppe, og den blev ikke gjort.

**Måltilstand.** Fra rapporten er der én vej videre (DONE) og ingen destruktiv handling nåelig
uden først at forlade skærmen.

**Acceptkriterium uden enhed.** En JVM-test på `WorkoutSessionViewModel` der kører
`finishWorkout` og asserterer den valgte invariant. Formen afhænger af ejerens valg mellem A og B
og står derfor i `review-evidence.md` som to alternative assertions.

### PSM-13 — hvad en neutral chip skal kunne

Kravet er WCAG 1.4.11's 3:1 for en grænse man har brug for for at identificere komponenten. Målt
i dag: fyldet 1,00:1, kanten 2,39:1 lys og 2,09:1 mørk.

`solve-alpha` siger at `SlateGray` skulle op på **alpha 0,80** i lys og **1,00** i mørk for at nå
3,07:1 henholdsvis 3,13:1 — altså at hæve `outlineVariant` globalt, hvilket rammer hver
række-divider i appen. Det er ikke det denne spec beder om. `ControlBorder` findes til
kontrolkanter, måler 6,87:1 og 5,96:1 mod flisen, og er allerede den løsning PSM-04 valgte til
skalacellerne. **Prisen skal siges højt**, som PSM-04's post gør: chippen bliver hårdere end
3:1-kravet lyder på, og den kommer til at bære en kraftigere kant end kortet omkring den
(`CardHairline`, 2,14:1 / 2,54:1 — et stående valg).

Success-chippens fyld (1,11:1 / 1,17:1) er **ikke** en del af dette ID: den bærer sin mening i
teksten, som måler 6,24:1 / 8,63:1, og dens kulør adskiller den. Det samme gælder
periodiseringschippen, som ikke er interaktiv.

### PSM-14 — hvad der skal pinnes, og hvad der stadig ikke kan

Arket har **nul goldens**. Rapporten har fire (`post-session-report-light`, `-dark`,
`-first-session`, `-backed-up`). Den asymmetri er hele grunden til at tre af runde 1's ti ID'er
stadig er åbne.

**Det der kan lukkes uden enheden — og som runde 1 fejlagtigt troede krævede den:**

- **PSM-02.** `SegmentedGridRow` sender `null` tilbage ved genklik
  (`onValueChange(if (selectedValue == option) null else option)`, `:2820` og `:2854`). En
  JVM-test kan trykke to gange og assertere at callbacken fik `null`. Beviset for at det kan lade
  sig gøre er `BlockLiftsLargeFontScreenshotTest.kt:110`, som allerede kalder `performClick()`
  under Robolectric i dette repo. **Kør testen rød først** ved at sætte argumentet tilbage til
  `onValueChange(option)`.
- **PSM-05.** `incompleteSets > 0` er en ren parameter på `PostWorkoutSurveyDialog`. En golden
  med `incompleteSets = 3` i begge temaer koster ingen data og fremkalder tilstanden præcist.
- **PSM-03's målbare halvdel.** `Modifier.selectable(selected, role = Role.RadioButton)` og
  `semantics { heading() }` kan asserteres direkte i semantik-træet.

**Det der ikke kan lukkes:** om TalkBack faktisk **læser** det op. Den påstand skrives `[UMÅLT]`,
og PSM-03 forbliver delvist åben. Den må ikke markeres PASS på en semantik-assertion alene — det
er netop den forveksling `A17` i `docs/ai-studio/` også står åben på.

### PSM-15, PSM-16, PSM-17

Specificeret i action-tabellen; de er små nok til ikke at have brug for mere.

For **PSM-17** gælder én ekstra begrænsning: `UX-11`s kommentar begrunder eksplicit hvorfor den
linje **ikke** vises ved nul sæt — *"with no completed sets there is nothing to compare AND
nothing being recorded, so promising a baseline for next time would be false"*. Den begrundelse
er rigtig og skal ikke omgøres. Den nye linje må derfor **konstatere** (der blev ikke logget
noget) og ikke **love** (næste gang bliver grundlaget).

### PSM-18 — det tomme rum hvor hero-kortet ikke er

**Hvad/hvor.** `PostSessionFlashScreen`, den scrollende `Column` (`:1809-1814`) der stabler: KPI-
grid → info-banner (betinget) → hero-sammenligningskort (betinget, `:1988-2281`) →
periodiseringskort (`:2282-2422`). `Scaffold`ens `bottomBar` (`:1750-1807`) er IKKE en del af
denne `Column` — den er forankret til skærmens bund uafhængigt af indholdets højde.

**Målt, ikke skønnet.** `ui-measure rhythm --box 0:1080:0:2400 --px-per-dp 2.75`:

| Tilstand | Gab periodiseringskort → footer | Multipel af normaltilstanden |
| --- | --- | --- |
| `post-session-report-light` (hero-kort til stede) | 32,4dp | 1× |
| `post-session-report-no-sets` (`totalCompletedSets == 0`) | 292,0dp | 9,0× |
| `post-session-report-first-session` (intet at sammenligne) | 285,5dp | 8,8× |

**Hvorfor tallet er præcis det tal.** Hero-kortets egen højde i normaltilstanden, målt på samme
golden: **241,1dp** (band 5 i `rhythm`-outputtet). Læg 24dp `Spacer` før og 16dp efter til: 281dp.
Det er inden for få dp af den ekstra luft de to gab-tilstande bærer i forhold til
normaltilstanden (292,0 − 32,4 = 259,6dp; 285,5 − 32,4 = 253,1dp). **Gabet ER kortets fravær** —
ikke en selvstændig afstandsfejl, men det direkte, uafbødede aftryk af at én gren af et `if`
renderer markant mindre indhold end en anden, i en `Column` der ikke fordeler restrummet.

**Hvorfor det er nåeligt, ikke et kantscenarie.** To uafhængige veje:
- `totalCompletedSets == 0`: `finishWorkout` (`:3067` i `WorkoutSessionViewModel.kt`, citeret i
  PSM-17) har ingen sætoptællings-vagt.
- Første session: enhver ny lifter der starter et program, eller enhver eksisterende lifter der
  starter et nyt program-day. Ikke en fejltilstand — en almindelig, gentagen begivenhed for en
  betydelig andel af brugerne (alle i deres første uge på en ny plan).

**Kandidatfund, ikke nyt.** `implementation_log.md:619-621` (2026-08-19, samme runde som PSM-17)
skrev det allerede ned: *"`post-session-report-no-sets` har ~500dp tomt under
periodiseringskortet … PSM-17 giver nu en linje, men den ligger i sammenligningszonen og hullet
er nedenunder. Set på goldenen."* Det blev bevidst ikke bygget (*"Ikke bygget"*,
`docs/agent-preamble.md` afsnit 7 om at runden ikke bliver bredere). Fem dage senere,
`owner_decisions.md:282-283` (UX-11's lukning), gentog observationen: *"Den er stadig meget tom
under periodiseringskortet i netop denne tilstand."* To separate runder har set det samme
problem og begge ladet det stå ubygget. Denne runde formaliserer det som et ID, så en tredje
runde ikke gentager observationen en tredje gang uden at bygge den.

**Måltilstand — ejerens valg, interview 2026-08-24: form (A).** `Arrangement.Center` (eller
tilsvarende) på den scrollende `Column`, betinget af at hero-kortet er fraværende — indholdet
centreres lodret i det rum footeren levner, i stedet for at flyde til toppen og efterlade luften
i bunden. **Samme behandling i begge gated grene** (`totalCompletedSets == 0` og "intet at
sammenligne") — ejeren bekræftede eksplicit at de ikke skal behandles forskelligt. RESTEN af
skærmen (KPI-grid, info-banner) må ikke flytte sig i normaltilstanden — kun de to gated grene
ændrer sig, og kun når hero-kortet er fraværende.

**Præciseret 2026-08-24 — ejerens beslutning (QA runde 3, forskel 1-2).** "Centreres lodret"
og AC-18's ≤60dp udelukker hinanden: ægte centrering kræver L/2 = 125,8dp under sidste kort
(målt i QA runde 3), så ethvert loft under 125,8dp gør "center" til "bundstil". Ejerbeslutningen
falder med spec'en, ikke imod den: **loftet er det bærende krav** (AC-18 vinder — det er §11's
egen skyggerisiko-note nedenfor, der kræver loftet), og "centreres" betyder herefter *"centreres
op til loftet; overskydende rum lægges over indholdet"*. Implementeret sådan (gab 48,4dp ≤ 60dp,
målt i QA runde 3 §2); PSM-18 er lukket på den læsning.

**Fravalgt alternativ (B):** fordel restrummet mellem periodiseringskortet og footeren eksplicit
(fx en `weight`-båret `Spacer` med et loft), så gabet skalerer med skærmens højde i stedet for at
være hele differencen. Ejeren valgte (A) i stedet — mindre indgribende for øjet, men flytter mere
ved layoutets grundstruktur end (B) ville have gjort.

**Skyggerisici, gælder stadig for den valgte form (A).** En centreret kolonne på en høj skærm (fx
en tablet eller en 120Hz-flagskib med mere højde end 873dp) kan sprede indholdet unaturligt langt
fra hinanden, hvis centreringen ikke har et loft. **Sæt derfor et maksimalt gab i implementeringen
(matcher AC-18's ≤60dp), ikke kun en ren `Arrangement.Center`** — ellers vandrer den samme
uafbødede-luft-fejl bare fra bunden af skærmen ud til begge ender på en høj enhed.

### PSM-19 — "vs" og "vs." er samme label

**Hvad/hvor.** `WorkoutSessionComponents.kt:1996-1999`:

```
val primaryTitle = if (isNonTestingPhase && blockName != null && summary.topBlockLiftName != null) {
    "e1RM vs $blockName Best"
} else {
    "e1RM vs. All-Time Best"
}
```

Begge grene renderer i `TextBlue`, `labelSmall`, som kortets kicker-label. Kun blok-varianten er
fotograferet i denne runde (alle seks report-goldens har `blockType = INTENSIFICATION`, som er
`isNonTestingPhase == true`) — All-Time-varianten er kode-verificeret, ikke set på en golden.

**Måltilstand — ejerens valg, interview 2026-08-24: bekræftet.** Fjern punktummet:
`"e1RM vs All-Time Best"`. Den fotograferede gren ("e1RM vs Intensification Best") vinder
tegnsætningen, fordi den allerede er den ejeren har set og godkendt gennem tre runder uden
anmærkning. Det fravalgte alternativ — beholde "." og tilføje det til blok-grenen i stedet — blev
tilbudt ejeren eksplicit og afvist.

---

## 12. Acceptkriterier

**Hvert AC herunder afgøres på (a) en Roborazzi-rendering, (b) en måling mod tokens i koden,
eller (c) en test.** Ingen af dem kræver et nyt enhedsscreenshot. De eksakte golden- og testnavne
står i `review-evidence.md`, som er bindende.

| ID | Acceptkriterium | Afgøres på |
| --- | --- | --- |
| AC-11 | I en fixtur hvor blok-delta og all-time-delta er lig hinanden, optræder den streng `formatSignedKg` giver for det delta **præcis én gang** i sammenligningskortet | (c) test + (a) ny golden |
| AC-11b | I en fixtur hvor de to deltaer er **forskellige**, er kortet uændret mod i dag — begge chips til stede, samme rækkefølge | (a) de eksisterende goldens må ikke ændre sig |
| AC-11c | **Omskrevet 2026-08-21 — ejerens valg, se noten under tabellen.** Linjen "Block best, not all-time." optræder ikke i den rendering hvor all-time-blokken er **kollapset til én linje** (de to deltaer er lig hinanden). Er deltaerne **forskellige**, står både linjen og blokken uændret — det er AC-11b's krav, og AC-11b vinder | (a) golden `post-session-report-block-is-alltime` |
| AC-12 | Efter `finishWorkout` kan den valgte invariant ikke brydes: enten er `isEditingCompletedSession` og `isSessionFinished` ikke sande samtidig, eller de to menupunkter er ikke tilbudt mens `isSessionFinished` | (c) ViewModel-test |
| AC-13 | Neutral-chippens afgrænsning måler **≥3:1** mod `surfaceVariant` i begge temaer | (b) tokens + (a) golden |
| AC-13b | Den forkerte af de to modstridende kommentarer om NEUTRAL-fyldet er rettet; den anden står | (c) kodelæsning i QA |
| AC-14a | `PostWorkoutSurveyDialog` har goldens i **begge** temaer for: alle skalaer ubesvarede, normal markering, kritisk markering, og `incompleteSets > 0` | (a) nye goldens |
| AC-14b | Genklik på den valgte celle giver `null` til `onValueChange`. **Testen skal være kørt rød først** med `onValueChange(option)` og fejlen citeret i loggen | (c) test |
| AC-14c | Hver celle bærer `Role.RadioButton` og korrekt valgt/ikke-valgt; skalalabelen er `heading` | (c) semantik-assertion |
| AC-14d | Advarslen ved `incompleteSets > 0` måler ≥4,5:1 i begge temaer og bærer ikon **og** tekst | (b) tokens + (a) golden |
| AC-15 | Periodiseringschippen læser "session N of M" uden uge-præfiks | (a) `post-session-report-light` |
| AC-16 | Periodiseringskortets over- og underkant er inden for **2dp** af hinanden i quiet-grenen | (b) `ui-measure rhythm` på goldenen |
| AC-17 | En rendering med `totalCompletedSets = 0` indeholder en linje om at sessionen ikke registrerede noget | (a) ny golden |
| AC-R1 | **Regression, må ikke brydes:** de fire KPI-tal deler grundlinje i begge rækker, inden for 2dp | (b) `ui-measure rhythm` på `post-session-report-light` |
| AC-R2 | **Regression:** DONE er 56dp høj i fuld bredde; Export CSV er neutral og underordnet | (a) goldens |
| AC-R3 | **Regression:** ingen tekst på nogen af de to komponenter under 4,5:1 i noget tema | (b) tokens |
| AC-18 | I begge gated tilstande (`totalCompletedSets == 0`, ingen forrige session) er gabet mellem sidste indholdskort og footeren **≤60dp** — overskydende rum lægges **over** indholdet (præciseret 2026-08-24, ejerbeslutning; se §11) | (b) `ui-measure rhythm` på `post-session-report-no-sets` og `-first-session` |
| AC-18b | **Regression:** normaltilstandens gab (32,4dp) ændrer sig ikke som følge af AC-18's rettelse | (b) `ui-measure rhythm` på `post-session-report-light` |
| AC-19 | Sammenligningskortets header bruger samme tegnsætning ("vs" uden punktum) i begge grene af `primaryTitle` | (c) kodelæsning; (a) valgfri ny golden for testing-fase |

**AC-11c er omskrevet 2026-08-21.** Som oprindeligt formuleret kunne den **ikke opfyldes samtidig
med AC-11b**, og QA runde 2 rejste det som forskel 3. Den gamle ordlyd krævede at linjen og
all-time-blokken *"ikke længere begge to optræder i samme rendering"*; AC-11b kræver at
renderingen ved **forskellige** deltaer er uændret — og dér optræder de netop begge to i dag.
At opfylde AC-11c bogstaveligt ville have brudt AC-11b.

Builderen valgte AC-11b, som er den målbare af de to og har en bindende golden bag sig, og
markerede afvigelsen `[AUTO-BESLUTTET]`. **Ejeren bekræftede det valg 2026-08-21**
(`owner_decisions.md:251`), så AC'et er nu bragt i overensstemmelse med afgørelsen frem for at
blive stående som et kriterium der ikke kan opfyldes. Den gamle ordlyd er ikke slettet af
historikken — den står i `qa-report.md` forskel 3 og i owner-posten.

**Vil ejeren senere have linjen helt væk fra skærmen**, er det ét `if` og en ny optagelse af to
goldens. Det er en ny beslutning, ikke en genåbning af denne.

`[LUKKET 2026-08-24 — ejerens beslutning]` — **om TalkBack læser skalaernes valgtilstand op.** Kunne ikke afgøres i runden og måtte ikke markeres PASS. Ejeren frafaldt kravet endeligt 2026-08-24 (regel 30 forbyder TalkBack på ejerens telefon); aldrig PASS.

---

## 13. State-gaps

Først dækning, derefter **kvalitet**.

### Session Report

| Tilstand | Pinnet af en golden | Kvalitet |
| --- | --- | --- |
| Lyst / mørkt, fyldt session | Ja — `post-session-report-light` / `-dark` | God. Alle tal ≥13:1 |
| Ingen backup taget (`NEVER`) | Ja — begge ovenstående bruger `backupAt = null` | God. Linje + navngivet handling |
| Nylig backup (`RECENT`) | Ja — `post-session-report-backed-up` | God. Linjen tegner intet, som den skal |
| `DUE` / `OVERDUE` / `CRITICAL` | Kun komponentvis — `backup-age-line-light` / `-dark` | Ikke set i rapportens egen footer. Bundbjælken bliver ~19dp højere; **stadig umålt**, jf. PR-06's post |
| Første session, intet at sammenligne | Ja — `post-session-report-first-session` | `UX-11`s linje guider, men **PSM-18 (ny, Runde 3): 285,5dp tomt under periodiseringskortet** |
| **Hero-delta lig all-time-delta** | **Nej** | **PSM-11.** Fixturen gør dem forskellige |
| `totalCompletedSets == 0` | Ja — `post-session-report-no-sets` | PSM-17 lukket (linjen findes), men **PSM-18 (ny, Runde 3): 292,0dp tomt under periodiseringskortet** — golden fandtes allerede, ingen ny optagelse nødvendig for at se det |
| **`isLastSessionInWeek` — ADVANCE-grenen** | **Nej** | Testens doc siger valget er bevidst. **Men det efterlader skærmens eneste 56dp-sekundærknap upinnet** |
| **`isLastWeekInBlock` — "START <BLOK>"** | **Nej** | Labelen er `maxLines = 1` med `Ellipsis`; "START ACCUMULATION" i versaler er den længste og er aldrig set rendret |
| **Testing-fase (PEAK / DELOAD)** | **Nej** | Skifter overskrift til "e1RM vs. All-Time Best" og flisen til "PRs". To grene, nul goldens. **PSM-19 (ny, Runde 3): punktummet efter "vs" findes kun i denne gren** |
| **`isToday == false` — "Past session"** | **Nej** | Læst i kode; teksten er præcis om hvad et forbi-datum ikke kan |
| **`activePeriodization == null`** | **Nej** | "No active program" |
| **`hasRpeData == false`** | **Nej** | `UX-05` byggede netop denne gren og pinnede den ikke |
| Stor tekst / font scale | Nej | Skærmen scroller; footeren er forankret. Ikke undersøgt i denne runde |
| TalkBack | Nej | Fliserne er løsrevne tekstknuder. Ikke rejst som ID, se HCD |

### Session Metrics-arket

| Tilstand | Fotograferet | Pinnet af en golden | Kvalitet |
| --- | --- | --- | --- |
| Alle skalaer ubesvarede | Ja, runde 1 | **Nej** | God |
| Normal markering | Ja, runde 1 | **Nej** | God efter PSM-01 — 7,18:1 / 8,15:1 |
| Kritisk markering | Ja, runde 1 | **Nej** | God — 6,46:1 / 8,44:1 |
| **Ryddet ved genklik** | **Nej** | **Nej** | **PSM-02, stadig ubevist** |
| **`incompleteSets > 0`** | **Nej** | **Nej** | **PSM-05, stadig ubevist.** Det er arkets eneste advarsel, og den dækker det eneste uigenkaldelige |
| `programName == null` | Nej | Nej | Undertitlen udelades. Ingen layoutrisiko |
| Bodyweight med fokus | Nej | Nej | Eneste tilstand hvor "Optional" er synlig. Efter PSM-10 er den redundant og skadesløs |
| "Discard survey?" | Nej | Nej | Læst i kode; navngiver konsekvensen |
| **TalkBack** | — | — | **PSM-03: halvdelen kan pinnes, halvdelen ikke** |

**Én linje bærer hele arkets state-gap:** ark-goldens findes ikke. Alt herover med "Nej" i
golden-kolonnen har samme årsag og samme rettelse, PSM-14.

---

## 14. Hvad der virker — og ikke må ødelægges

Tre ting, med hvorfor.

1. **De fire KPI-tal deler grundlinje i begge rækker.** Målt 0,4dp og 0,0dp, mod runde 1's 17,1dp
   og 12,7dp. Det er to beslutninger der arbejder sammen — PSM-07's "slækket falder under
   værdiblokken" og `UX-10`s "statusrækken flytter ned under tallet". **En runde der flytter en
   markør tilbage over et tal, ruller begge tilbage.** AC-R1 findes for at fange det.
2. **Bundbjælkens vægtning.** DONE er 56dp i fuld bredde, Export CSV er neutral og underordnet,
   og BACK UP-linjen ligger over dem begge i en tredje emphasis-tier. Der er præcis én blå pr.
   tier, hvilket `UX-03` skriver ned som sin begrundelse. Det er sjældent at få rigtigt og let at
   ødelægge ved at "gøre knapperne symmetriske".
3. **Ingen af tallene går gennem `formatWeight` eller en bar `String.format`.** Tonnage bruger
   `Locale.US` i `formatTonnage`, kg-deltaer går gennem `formatSignedKg`, RPE gennem
   `formatSignedRpeDev`. Regel 28 og regel 29 er begge overholdt her, efterprøvet i kilden.

---

## 15. Verifikationsplan

1. **Alle tre porte, hver gang:** `testDebugUnitTest`, `assembleDebug`, `verifyDesign`. Runden
   rører UI, så den sidste er ikke valgfri.
2. **Rør ingen eksisterende golden for at få noget grønt.** Ændrer PSM-13
   `post-session-report-*`, skal ændringen være **synlig og forklaret** i loggen — en fornyet
   golden cementerer ellers bare hvad der var.
3. Nye goldens optages med `recordRoborazziDebug` og verificeres derefter med `verifyDesign` i en
   ren kørsel.
4. PSM-14's to interaktionstests **køres røde først**, og fejlteksten citeres ordret i
   `implementation_log.md`. Uden det er en grøn test kun en påstand om at koden findes.
5. `docs/baseline.md` opdateres i **samme commit** som testtallet ændrer sig, med **+N** og et
   tomt absolut felt. Basen på denne gren er **876 tests / 69 suites** (`ux/fase-1`, 2026-08-19).
   Mål din egen delta ved at flytte de nye testfiler ud og køre igen — ikke ved at trække fra.
6. **Ingen ADB. Ingen telefon.** Fejler noget kun på enheden, skrives det `[UMÅLT]`.

---

## 16. Review history og rettede opgørelser

**Runde 1 (2026-08-13)** lukkede syv af ti ID'er, målt på enheden: PSM-01, PSM-04, PSM-06,
PSM-07, PSM-08, PSM-09, PSM-10 plus noterne N1-N3. PSM-02, PSM-03 og PSM-05 forblev åbne.

**En udokumenteret runde ligger imellem, og den skal skrives ind.** Tre commits på 2026-08-17 —
`6088278`, `1e004ba`, `44d720e` — ændrede `PostSessionFlashScreen` under ID'erne `UX-01` til
`UX-11` og tilføjede `PostSessionFlashScreenshotTest` med fire goldens. **Ingen af dem har
efterladt et spor i `docs/postsessionsheet-metrics/`** — hverken i `implementation_log.md`, i
`owner_decisions.md` eller i handoffen. De findes kun i commit-beskeder og i kodekommentarer. Det
er den fejlform `docs/agent-preamble.md` afsnit 9b beskriver, blot i den anden retning: her er det
**rettelsen** der ikke nåede opgørelsen.

Det har allerede kostet noget målbart:

- **`owner_decisions.md`, "Åbent efter PSM-07":** *"den nederste fliserække kommer ikke i flugt af
  rettelsen … Spørgsmålet er ikke stillet, og rettelsen ikke lavet."* — **Forkert siden
  2026-08-17.** `UX-10` stillede spørgsmålet, ejeren svarede (*"ejeren har nu bedt om at de fire
  læser ens"*), og rettelsen blev lavet. Målt i dag på `…-rapport-lys-top-foer-runde2.jpg`:
  **0,0dp**, mod postens 12,7dp. Posten bør lukkes som `[LUKKET 2026-08-19 — UX-10, ejerens valg;
  målt 0,0dp]`. **Denne runde retter ikke selve posten**, fordi `owner_decisions.md` er builderens
  fil; det står som PSM-L1.
- **Handoff v1's tabel "Åbne issues":** syv af ti rækker stod som ÅBEN og var lukket. Denne
  version bærer den korrekte status.

**Runde 2** blev skrevet uden adgang til telefonen, på fire optagelser af rapporten og på
kildekoden. Arkets tilstand var overtaget fra runde 1 efter en diff der viste at kun haptik-kaldet
havde ændret sig. QA lukkede alle sytten AC'er `PASS` 2026-08-21; se `qa-report.md`.

**Runde 3 (2026-08-24, denne)** blev udløst af tre commits siden v3 (`0a90c5f` 2026-08-21,
`481622b` 2026-08-21, `2af01b1` 2026-08-23) der rørte begge komponenter uden et spor i denne
mappe — igen `PSM-L2`s fejlform. Ingen af de sytten lukkede AC'er er genåbnet; koden er
efterprøvet uændret på de punkter de dækker (kun copy og ét inline info-banners placering flyttet
et par linjer, ingen af delene rører en AC). To nye fund, PSM-18 og PSM-19, se §10-11. Evidens:
Roborazzi genoptaget for begge komponenter, `ui-measure` kørt (se rettelsen af kandidatfund 3
øverst i filen). Ingen ADB.

---

## 17. Åbne issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
| PSM-18 | `[LUKKET 2026-08-24 — ejerens beslutning: form (A), loftet bærende; AC-18/§11 præciseret; målt 48,4dp ≤ 60dp, begge grene]` | HIGH | 292,0dp / 285,5dp tomt mellem periodiseringskort og footer i to gated grene — ~9× normaltilstanden | Implementeret som form (A) med loft. Overskydende rum lægges over indholdet (+243,6dp / +237,1dp, målt — dokumenteret resterende risiko i `implementation_log.md`). Se §11's præcisering 2026-08-24 |
| PSM-19 | `[LUKKET 2026-08-24 — implementeret + dækningstest (else-grenen eksekveres nu)]` | LOW | "e1RM vs $blockName Best" vs. "e1RM vs. All-Time Best" — punktum kun i den ene gren | Punktummet fjernet (ejerens valg 2026-08-24); dækket af `post session report all time best title when no block lift` |
| PSM-11 | `[LUKKET 2026-08-21 — implementeret, QA PASS på AC-11 og AC-11b]` | BLOCKER | Samme tal trykkes to gange på sammenligningskortet | Ingen. Ordlyden bekræftet af ejeren 2026-08-21 |
| PSM-12 | `[LUKKET 2026-08-21 — implementeret, QA PASS på AC-12]` | HIGH | Delete Workout nåelig fra rapporten, to tryk fra en skærm der ikke kan vise hvad den sletter | Ingen. Ejeren valgte, og gaten er asserteret på ViewModel'en |
| PSM-13 | `[LUKKET 2026-08-21 — implementeret, QA PASS: målt 6,87:1 lys / 5,96:1 mørk]` | MEDIUM | Neutral delta-chip: fyld 1,00:1, kant 2,39:1 / 2,09:1 | Ingen |
| PSM-14 | `[LUKKET 2026-08-21 — implementeret, QA PASS på AC-14a…AC-14d]` | MEDIUM | Arket har nul goldens; tre af runde 1's ID'er er åbne af den grund alene | Ingen. Otte nye goldens; de tre ID'er er lukket herunder |
| PSM-15 | `[LUKKET 2026-08-21 — implementeret, QA PASS på AC-15]` | LOW | "Wk 3" står to gange på skærmen | Ingen |
| PSM-16 | `[LUKKET 2026-08-21 — implementeret, QA PASS på AC-16: skævhed ~7dp → ~1dp]` | LOW | Periodiseringskortet er 7,3dp bundtungt | Ingen |
| PSM-17 | `[LUKKET 2026-08-21 — implementeret, QA PASS på AC-17]` | LOW | Nul fuldførte sæt giver en rapport uden ét ord om det | Ingen. Ordlyden bekræftet af ejeren 2026-08-21 |
| PSM-02 | `[LUKKET 2026-08-21 — QA PASS; lukket af PSM-14's goldens og tests]` | HIGH | Genklik rydder skalaen — adfærden er bygget, aldrig bevist | Ingen. `SegmentedGridRowTest > re-tapping the selected cell reports null` (`:55`) beviser den. Runde 1 troede fejlagtigt den krævede enheden |
| PSM-03 | `[LUKKET 2026-08-24 — ejerens beslutning, begge halvdele]` — semantik-halvdelen lukket 2026-08-21, den hørbare halvdel frafaldet endeligt 2026-08-24 | HIGH | Selection-semantik | **Lukket af ejeren.** `Role.RadioButton` + valgt-tilstand er asserteret (`SegmentedGridRowTest:90`, AC-14c PASS). Om skærmlæseren faktisk læser det op er aldrig hørt — ejeren frafaldt kravet endeligt 2026-08-24 (regel 30 forbyder TalkBack på ejerens telefon); aldrig PASS |
| PSM-05 | `[LUKKET 2026-08-21 — QA PASS; lukket af PSM-14's goldens]` | MEDIUM | Advarslen om ulogede sæt er aldrig set rendret | Ingen. AC-14d PASS: målt 6,46:1 lys / 8,44:1 mørk, ikon **og** tekst til stede |
| PSM-L1 | `[LUKKET 2026-08-21 — implementeret; statuslinjen flippet i samme commit som rundens kode]` | — | `owner_decisions.md`s "Åbent efter PSM-07" påstår noget åbent som `UX-10` lukkede 2026-08-17. Målt 0,0dp i dag | Ingen. Se `implementation_log.md:566-572` |
| PSM-L2 | `[LUKKET 2026-08-21 — implementeret; posten skrevet ud fra de tre commits]` | — | Hele `UX-01`…`UX-11`-runden mangler en post i `implementation_log.md`. Den findes kun i tre commit-beskeder | Ingen. Posten står på `implementation_log.md:576` |
| PSM-Q1 | SPØRGSMÅL | — | **Hvilken beslutning understøtter Duration-flisen?** Dens delta er med vilje NEUTRAL, fordi "a longer session is neither good nor bad" — appen siger altså selv at tallet hverken er godt eller skidt | Ejeren. **Ikke et fund og ikke en spec** |
| PSM-N5 | NOTE | — | `RpeStatusKpiBlock` er en håndbygget tvilling til `KpiBlock` med sin egen `Surface` og padding. `UX-10` skulle redigere begge for at få dem til at læses ens. Samme hazard som PSM-N2, ét niveau op | Builder: overvej at samle dem hvis filen alligevel røres. Ikke i denne runde |
| PSM-N6 | NOTE | — | `KpiBlock`s parameter `emphasis` (`:2423`, læst `:2433`) har **nul call sites**. Søgningen er beviset: `grep -rn "emphasis =" app/src/ --include=*.kt` giver to hits, begge `RowEmphasis` i program builderen, et andet symbol. 2dp-grenen er unåelig | Builder: slet parameteren når filen røres |
| PSM-N7 | NOTE | — | `exportSessionData` (`:3368`) har to tavse `return@launch` — manglende side eller manglende workout giver intet svar. Ikke nåelig fra rapporten, hvor begge findes | Ikke rejst |
| PSM-N4 | STÅENDE | — | Kort mod baggrund 1,08:1 / 1,27:1, `CardHairline` 2,14:1 / 2,54:1 — under 3:1. Tokenets egen kommentar kalder det bevidst | Ikke genåbnet |
| PSM-N8 | NOTE | — | Volume-flisens fortegnsstreng bygges inline (`val sign = if (d >= 0.0) "+" else "−"`, `:1840`) frem for gennem `formatSignedKg`, som findes til netop det. Korrekt i dag (`Locale.US`, ægte minus), men en kopi af en regel der har ét sted. Genfundet fra `implementation_log.md`s kandidatfund 2 (2026-08-19), stadig ubygget | Builder: fold ind i `formatSignedKg` når filen alligevel røres (fx sammen med PSM-18). Ikke i denne runde |
| PSM-N9 | RETTELSE | — | `implementation_log.md`s kandidatfund 3 (2026-08-19) påstår `ui-measure` ikke kan køres på denne maskine. **Forkert i dag:** Python 3.14 findes på `/c/Users/thyge/AppData/Local/Programs/Python/Python314/python.exe`, blot ikke på PATH i Git Bash. Denne fil ejer ikke `implementation_log.md` og retter ikke posten der | Builder/QA: brug den fulde sti til `python.exe` fremfor en håndrullet erstatning |

**Statuslinjerne flippet 2026-08-21** efter QA runde 2 (`qa-report.md`, forskel 5). Tabellen
påstod tolv ID'er åbne som alle var lukket. Severity- og problemteksten er **ikke** rørt — de
beskriver korrekt hvad fundet var dengang; kun dommen er vendt.

Søgningen, ikke konklusionen. `grep -n "IMPLEMENTED\|^## " docs/postsessionsheet-metrics/implementation_log.md`:

| ID | Post | Status i loggen |
| --- | --- | --- |
| PSM-11 | `:313` | `IMPLEMENTED` (`:315`) |
| PSM-12 | `:348` | `IMPLEMENTED` (`:350`) |
| PSM-13 | `:385` | `IMPLEMENTED` (`:387`) |
| PSM-14 | `:413` | `IMPLEMENTED` (`:415`) |
| PSM-15 | `:465` | `IMPLEMENTED` (`:467`) |
| PSM-16 | `:487` | `IMPLEMENTED` (`:489`) |
| PSM-17 | `:520` | `IMPLEMENTED` (`:522`) |
| PSM-L1, PSM-L2 | `:566` | `IMPLEMENTED` (`:568`) |

QA bekræftede desuden **alle sytten acceptkriterier som PASS** og fandt **nul fund i
implementeringen**; PSM-02 og PSM-05 er lukket af PSM-14's goldens og tests, som runde 1
fejlagtigt troede krævede enheden.

**PSM-03 er den eneste der ikke lukkes,** og det er med vilje. Semantik-halvdelen er asserteret;
den hørbare halvdel er `[UMÅLT]` og kan ikke måles på ejerens telefon (regel 30). Et `[UMÅLT]`
lukkes ikke ved at blive gammelt.

**Værd at bemærke for den næste reviewer:** afsnittet ovenfor (`:666`) noterer at handoff v1's
egen "Åbne issues"-tabel havde *"syv af ti rækker … som ÅBEN og var lukket"*, og erklærer at
**denne** version bærer den korrekte status. Den gjorde det så ikke — v2 reproducerede præcis
samme fejlform, med tolv rækker i stedet for syv. Det er CLAUDE.md § "Luk hovedbogen i SAMME
commit"s pointe demonstreret to gange i samme fil: at *vide* at statuslinjer forældes er ikke nok,
fordi den runde der finder problemet aldrig er den der lukker det. Kun reglen om samme commit
virker, og den virker kun fordi den ikke kan glemmes.
