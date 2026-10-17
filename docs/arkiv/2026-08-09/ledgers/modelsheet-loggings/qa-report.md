# QA-rapport — logskærmens modal sheets

## [2026-08-13] — Runde 1, QA ALL mod handoff v2 + `owner_decisions.md` (base `c0d13b7` → `81b3532`)

**Samlet: PARTIAL.** Otte af ni ID'er er opfyldt, og alle tre ejerønsker er verificeret mod deres
egne acceptkriterier. Ét acceptkriterium (S5) kan ikke opfyldes som skrevet, og der er ét nyt fund
i rundens egen kode som ingen har set: en nøgle i `stickyHeader` der kan krascher arket.

**Build: PASS, reelt kørt.** `./gradlew testDebugUnitTest --rerun-tasks` og `assembleDebug` begge
`BUILD SUCCESSFUL`, exit 0. Talt i `app/build/test-results/testDebugUnitTest/*.xml`: 44 filer,
**678 tests, 0 failures, 0 skipped**. `docs/baseline.md` står på 678 og er opdateret i samme
commits som ændringen. Loggens egen rettelse fra 673 til 678 er korrekt.

---

### Evidensporten

`review-evidence.md` findes, og den er den grundigste i repoet: den skelner mellem hvad JPG'erne kan
og ikke kan bære, den navngiver de to tilstande der aldrig blev hentet, og den skriver eksplicit at
ingen dom hviler på dem. Porten er kørt og bestået.

**To krævede filer mangler, begge med gyldig begrundelse.** `sheets-history-tom-efter-<fase>.png` og
`sheets-swap-efter-<fase>.png` kan ikke fremkaldes uden at ændre ejerens data. De er state-gaps, ikke
ID'er, og intet er lukket på dem. Det er en gyldig undtagelse, ikke et hul.

**Temaet er kontrolleret i pixels på hver enkelt fil**, ikke på filnavnet: alle fjorten optagelser
har `#FFFFFF`/`#F3F4F6` eller `#1A1A1A`/`#262626` som dominerende farve, i overensstemmelse med deres
navn. Førstepassets navnefejl fra program-builder-runden er ikke gentaget her.

**Uafhængigheden findes ikke i denne runde, og filen siger det selv.** Handoff, implementering og
evidensfil er skrevet af samme agent. Denne rapport er derfor det første udenforstående blik, og
den kontrol `review-evidence.md`s egen indledning beskriver ("ejet af reviewer, builder må aldrig
skrive den") har ikke været i kraft. Det ændrer ikke dommene herunder — de er alle målt forfra —
men det er grunden til at de er målt forfra.

---

### Pr. ID

#### S1 — PASS i mørkt, evidenshul i lyst

Koden: titel og destinationsdato ligger uden for `LazyColumn`, programnavnet er `stickyHeader`
(`WorkoutCalendarComponents.kt:280-299`). `verticalScroll` er væk fra den ydre `Column`.

`sheets-templates-scrollet-moerk-efter-fase1.png`: scrollet til det sidste program (`5X5 STRENGTH`),
med "Import from Templates", "Adds the selected day to Fri, Aug 14" og den pinnede `FULL BODY` med
en række glidende ind under den — alt sammen samtidig. **AC1, AC2 og AC3 opfyldt.**

`sheets-templates-scrollet-lys-efter-fase2.png` viser AC1-AC3 opfyldt, men er scrollet **midt i
listen** (PPL/UL HYBRID → FULL BODY → BRO SPLIT), ikke til bunden. AC4 beder om "scrollet til bunden
af listen, i begge temaer". Substansen — at headeren klæber i lyst tema — er vist; kriteriets
yderpunkt er ikke.

**Bivirkning, positiv:** listen er nu lazy. Handoffens note om at `Column` + `verticalScroll`
komponerede alle rækker på én gang er dermed lukket uden at være et ID.

#### S2 — PASS, begge temaer

`heightIn(max = 400.dp)` er væk fra `CopyHistoryBottomSheet.kt:130`. Bevidst uden `weight(1f)`, og
begrundelsen holder: listen vokser med sit indhold i stedet for at åbne et halvtomt ark. Kontrolleret
at den ydre `Column` ikke er `verticalScroll` — en `LazyColumn` i en scrollende forælder ville
crashe på uendelig højdebegrænsning; den gør det ikke.

`sheets-history-fuldhoej-moerk-efter-fase2.png` og `sheets-history-kollapset-lys-efter-fase2.png`
viser begge det fuldhøje ark med `This Week`, `Last Week` **og `Older`** synlige. Sektionen der stod
som "aldrig set" i handoffens state-gaps er dermed set, i begge temaer.

**Handoffens statustabel er forældet.** Den siger stadig `S2 — IMPLEMENTERET, IKKE SET — Ét billede
når telefonen er fri`. Både `review-evidence.md`s fase 2 og loggen siger det modsatte, og
billederne findes. Dokumentation, ikke kode.

#### S3 — PASS, begge temaer

Linjen er væk. Afstanden er afgjort i kilden frem for på et billede, hvilket er skarpere:
den slettede `Text` bar `padding(top = 4.dp, bottom = 16.dp)` **plus sin egen bodyMedium-linjeboks**,
og erstatningen er en bar `Spacer(20.dp)` = præcis de to paddings. Afstanden er altså mindre med én
linjeboks. AC'ets "uændret eller mindre" er opfyldt.

Kodekommentaren på `:102` skriver "The spacing it carried is kept, so nothing else moves". Det er
sandt om paddingen og ikke om totalen. Ubetydeligt, men det er ikke det billederne viser.

#### S4 — PASS, begge temaer, målt

Rundens eneste `[UMÅLT]`-påstand, og den bærer nu tal. Scannet på chippens midterhøjde (y=1780) i
begge optagelser:

| | Bånd, x=0-21 | Valgt chip | Token |
| --- | --- | --- | --- |
| Mørkt | `#262626` ensfarvet | `#1E3A5F` fra x=23 til x=249 | uvasket |
| Lyst | `#F3F4F6` ensfarvet | `#DBEAFE` fra x=22 | uvasket |

Båndet over chippen (y=1712) er ligeledes ensfarvet over hele bredden i begge temaer. **Begge de to
fejl er lukket:** venstre kant fader ikke ved scrollposition 0, og faden blander nu mod rækkens egen
`surfaceVariant` i stedet for mod `surface`.

Builderens fravalg om ikke at røre udstyrsrækken er kontrolleret og korrekt — den ligger virkelig på
`surface`, og dens fade er derfor rigtig som den er. En spec der siger "de to er forskellige, ensret
dem" peger ikke af sig selv på hvilken der er rigtig, og her var det den der lignede undtagelsen.

#### S5 — FAIL som skrevet. Kriteriet er reviewerens, ikke builderens

Udtrækket til `groupSessionsByRecency(sessions, today)` er rigtigt og godt testet — fem tests på
mandagsgrænsen fra begge sider, på at samme session flytter sektion når `today` gør, og på
rækkefølgen.

**Men AC'et lyder: "Et ark åbnet før midnat viser rigtig inddeling efter midnat."** Det gør det ikke.
`LocalDate.now()` læses under komposition og bruges som `remember`-nøgle; intet udløser en
rekomposition ved midnat. Et ark der ligger urørt hen over døgnskiftet viser stadig gårsdagens
inddeling. Testen beviser funktionen, ikke kriteriet.

**Loggen siger dette selv, uopfordret** ("Det tvinger ikke en rekomposition ved midnat … Sagt højt
frem for at lade 'fixed' dække over det"), og handoffen henviser til forbeholdet. Der er altså ingen
skjult påstand her. Det der mangler, er at kriteriet rettes til det der faktisk er sandt — samme
manøvre som AC2 fik i v2 og som handoffen selv beskriver som den rigtige. Fundet står, kriteriet
skal skrives om.

#### S6 — PASS, målt

Tre fjernelser, alle på `Surface`-elementer med eksplicit ikke-`surface`-farve: sektionsheaderen og
dagtype-chippen i `CopyHistoryBottomSheet` (`tagBg` er `primaryContainer`/`surfaceVariant`), og
muskelrækkens `Surface` i `QuickExercisePickerSheet`.

Kriteriet er omvendt — tallet skal IKKE ændre sig — og det er efterprøvet efter fjernelsen:
sektionsbåndet måler `#F3F4F6` i lyst, hvilket er `SurfaceVariantLight` i `Theme.kt:67` uændret, og
`#262626` i mørkt. Muskelrækkens bånd måler det samme. Overlayet var inaktivt, og fjernelsen flyttede
intet.

#### S8 — korrekt trukket tilbage

Præmissen er kontrolleret fra disk: udstyrsfilteret anvendes lokalt pr. side på
`QuickExercisePickerSheet.kt:293-296`, ikke opstrøms, og der findes en navngivet tomtilstand på
`:297-323`. Tilbagetrækningen er rigtig, og den er skrevet op frem for slettet. Det er den rigtige
håndtering af et fund der ikke holdt.

#### O1 — PASS, målt

Case-sensitiv søgning i `dump-addex-udstyr-case-efter-fase3.xml`: **nul** knuder med et
udstyrsnavn i versaler. Til stede i title case: chips ved y=1924-1968 (`Barbell`, `Bodyweight`,
`Cable`) og rækkeunderetiketter ved x=44 (`Machine`, `Barbell`). **AC1 og AC2 opfyldt** — `Barbell`
optræder begge steder i samme kasse.

En bemærkning til den næste der efterprøver dette: en søgning uden `-CaseSensitive` rapporterer fem
"overtrædelser" som alle er title case. Det er søgningen, ikke appen.

`displayLabel()` bruger bart `lowercase()`, som er Kotlins locale-invariante overload — ikke Javas
`toLowerCase()` — og `replaceFirstChar { it.uppercase(Locale.ENGLISH) }` er eksplicit. Regel 28 er
ikke i spil.

#### O2 — PASS, målt

`dump-strimmel-syv-tegn-efter-fase3.xml`: `LOWER 1…`, `LOWER 2…`, `UPPER 2…`, hver på præcis otte
tegn = syv indhold plus mærket. **AC1 opfyldt.** AC2's første halvdel er set på alle tre; den anden
halvdel (en etiket på syv eller derunder bærer intet mærke) er lukket på `DayTypeLabelTest`, fordi
ingen kort etiket var på skærmen. Fem tests, alle grønne.

Læsningen "syv tegn indhold plus mærket" er et reelt valg med et reelt alternativ, og den er pinnet
i `the cap counts content, not the mark`. Det er den rigtige måde at gøre et undervalg synligt.

#### O3 — PASS, begge tilstande

Topbarens knude læst direkte af dumpene:

| Dump | Knude ved [184,151] |
| --- | --- |
| I dag | `Intensification · Wk 2` + `TODAY · UPPER 3 - SPEED` |
| 11. august | `Intensification · Wk 2` + `LOWER 2 - HINGE` |

Nul datostrenge i nogen af dem, også med en case-insensitiv søgning. **AC1 og AC2 opfyldt.** De to
`TODAY`-forekomster i ikke-i-dag-dumpet er datostrimlens eget mærke ved [912,426] og knappen
"Jump to Today" — andre komponenter, begge legitime.

Den accepterede risiko er noteret tre steder: i `owner_decisions.md`, i loggen og i koden på
gerningsstedet. Sidstnævnte er det der betyder noget om et halvt år.

---

### Nyt fund i rundens egen kode — Major

**`stickyHeader(key = program.name)` kan krasche Import from Templates.**
`WorkoutCalendarComponents.kt:283`.

`ProgramTemplate.name` er en bar `val name: String` (`ProgramDomain.kt:15`) uden unikt indeks —
der findes ingen `@Index(unique = true)` i `data/local` overhovedet — og intet sted i
program-builderen validerer navnet mod eksisterende programmer. `availableTemplatesByProgram` bygges
med `allPrograms.associateWith { … }` og er nøglet på hele `ProgramTemplate`, altså på `id`. To
programmer med samme navn giver derfor to poster i mappet og to sticky headers med **samme nøgle**.

Composes `SaveableStateHolder` kaster `Key "…" was already used` når to elementer med samme nøgle er
komponeret samtidig, og det er præcis hvad der sker når den ene header scroller ind under den anden.

Nøglen kom med denne runde — før fandtes der ingen `LazyColumn` her. Ejeren har seks programmer i
dag, alle med forskellige navne, så tilstanden findes formentlig ikke på telefonen lige nu. Den
opstår første gang et program duplikeres eller genbruges et navn.

---

### Observation til næste handoff — ikke en regression

**Højre fade vasker den yderste chips etiket under 4,5:1 i begge temaer.** Målt på chippens
midterhøjde i `sheets-addex-chips-venstre-*`:

| Tema | Ufadet glyf | Mest fadede glyf |
| --- | --- | --- |
| Mørkt | `#9CA3AF` = 5,96:1 | `#64676E` = **2,67:1** |
| Lyst | `#374151` = 9,37:1 | `#90959F` = **2,73:1** |

Faden er stadig brøkbaseret: 0,08 af 1080 px ≈ 86 px. Det er nøjagtigt den fejlform LX20 er skrevet
om — kommentaren står i `FadeEdges.kt:14-23` og tilføjede `fadeWidth` netop for at kunne angive
kanten absolut, og den parameter bruges ikke her.

**Det er ikke en regression.** Før runden gjaldt samme 0,08 på begge kanter, og faden blandede
oveni mod den forkerte farve. Runden har gjort det bedre, ikke værre. Og chippen under faden er
delvist udrullet indhold som ét swipe henter frem. Det hører i næste handoff som eget ID, ikke i
denne rundes forskelsliste.

---

### Regressioner og efterladenskaber

Ingen regressioner fundet.

- **Én død import:** `import java.time.format.DateTimeFormatter` står stadig i
  `IronLogScaffold.kt:80`, men dens eneste bruger `TOP_BAR_DATE` blev slettet i samme ændring.
  Kotlin fejler ikke på det, så det bliver stående til nogen læser filen.
- Ingen nye hardkodede hex, ingen nye hues. Ingen nye `Dispatchers.*`.
- Ingen nye formaterede tal eller datoer — O3 **fjerner** en formatter. `capDayTypeLabel` anvendes
  på `dayTypeLabel.uppercase(Locale.ENGLISH)`, altså cap efter versalisering, i den rigtige
  rækkefølge.
- Monospace-datasproget, sættabellen, hviletimeren og undo er urørte af diff'en.
- `stickyHeader(key = header)` i `CopyHistoryBottomSheet` er derimod sikker: nøglerne er
  `groupBy`-nøgler og dermed unikke pr. konstruktion.

---

### Test og baseline

To nye testfiler, ti tests, begge på ren logik uden Compose eller enhed:

- `CopyHistoryGroupingTest` (5) — mandagsgrænsen fra begge sider, Last Week/Older-grænsen, samme
  session der flytter sektion når `today` gør, rækkefølgen, tom liste.
- `DayTypeLabelTest` (5) — ved grænsen, over grænsen, LX18's "FULLBODY", kort etiket, og at cap'en
  tæller indhold og ikke mærket.

`docs/baseline.md` er opdateret i samme commits, og tallet er talt på disk. Kosmetisk: to blanke
linjer inde i tabellen splitter den i tre tabeller når filen renderes.

---

### Commit-hygiejne

Tre commits på `agents/modelsheet-loggings` i eget arbejdstræ, kun rundens egne filer. Ingen fremmede
filer, ingen undskyldende commit-beskeder.

**Men rundens spec og evidens er ikke committet.** `git status` viser:

- **utracket:** `owner_decisions.md`, `dump-addex-udstyr-case-efter-fase3.xml`,
  `dump-strimmel-syv-tegn-efter-fase3.xml`, `dump-topbar-idag-efter-fase3.xml`,
  `dump-topbar-ikke-idag-efter-fase3.xml`, `handoffs/history/`
- **ændret, ikke staget:** handoff v2, `implementation_log.md`, `review-evidence.md`

`owner_decisions.md` er det autoritative acceptgrundlag for O1-O3 — handoffen henviser udtrykkeligt
derhen — og de fire dumps er den eneste evidens for at de tre ændringer virker. Tre ændringer der
allerede er committet i koden har altså hverken spec eller bevis i git. Det er "disk er den eneste
hukommelse" der svigter på sidste skridt: den næste agent klonner grenen og finder tre uforklarede
ændringer i diff'en.

---

### Logærlighed

Loggen holder mod diff'en, og den er usædvanlig ærlig på de tre steder hvor det koster noget:

- S5's post skriver selv hvad rettelsen **ikke** gør.
- S4's post skriver at fundet var to fejl frem for én, og at den anden først kom frem under målingen.
- S8 er trukket tilbage med præmissen udskrevet frem for at blive slettet.
- Test-tallets drift fra 673 til 678 er rettet ved at tælle på disk og skrevet ned som drift.

Intet er markeret `VERIFIED` uden en evidensfil. Det loggen ikke nævner, er de to ting i
forskelslisten nedenfor: nøglen i `stickyHeader` og den efterladte import.

---

### Forskelsliste — Runde 1/3, 5 forskelle tilbage

1. **`stickyHeader(key = program.name)` skal nøgles på programmets id**
   (`WorkoutCalendarComponents.kt:283`). To programmer med samme navn krascher arket, og intet
   forhindrer to programmer i at hedde det samme. Builderens.
2. **Fjern `import java.time.format.DateTimeFormatter`** fra `IronLogScaffold.kt:80` — dens sidste
   bruger blev slettet i samme ændring. Builderens.
3. **Commit `owner_decisions.md`, de fire `dump-*.xml`, `handoffs/history/` og de tre ændrede
   dokumentfiler.** O1-O3's acceptkriterier og hele deres bevis findes kun i arbejdstræet, mens
   koden er committet. Builderens.
4. **AC5 skal skrives om til det der er sandt.** "Et ark åbnet før midnat viser rigtig inddeling
   efter midnat" kan ikke opfyldes uden en rekomposition ved midnat, som ingen har bedt om. Det
   opnåede — inddelingen er rigtig efter enhver rekomposition, og logikken er testbar — er værd at
   skrive ned som kriteriet. Reviewerens.
5. **Én lys optagelse af Templates scrollet til BUNDEN** af listen, til AC4. Den nuværende viser
   midten. Reviewerens.

Uden for listen, til reviewerens næste handoff: højre fades brøkbaserede kant, der vasker den
yderste chips etiket til 2,67:1 (mørkt) og 2,73:1 (lyst); og handoffens forældede statusrække for S2.

### Tabel

| ID | QA-status | Severity | Problem | Næste handling |
| --- | --- | --- | --- | --- |
| S1 | PASS | — | Titel, dato og pinnet programnavn samtidig, målt i mørkt til bunden | Forskel 5 (kun evidens i lyst) |
| S1 (ny) | FAIL | Major | `stickyHeader`-nøglen er programnavnet; dubletnavne krascher arket | Forskel 1 |
| S2 | PASS | — | Fuldhøjt ark i begge temaer, `Older` synlig | Handoffens statusrække er forældet |
| S3 | PASS | — | Linjen væk; afstanden mindre med én linjeboks, afgjort i kilden | Ingen |
| S4 | PASS | — | Venstre kant ufadet ved scroll 0, chip på sit eget token i begge temaer | Ingen |
| S5 | FAIL | Minor | AC'et kræver en rekomposition ved midnat som intet udløser | Forskel 4 |
| S6 | PASS | — | Båndet måler `#F3F4F6` / `#262626` — uændret, som kriteriet kræver | Ingen |
| S8 | PASS | — | Korrekt trukket tilbage; præmissen efterprøvet i kilden | Ingen |
| O1 | PASS | — | Nul versal-knuder (case-sensitivt), samme kasse begge steder | Ingen |
| O2 | PASS | — | Tre etiketter på 7 tegn + mærke i dumpet; fem tests | Ingen |
| O3 | PASS | — | Ingen datostreng i nogen af de to topbar-tilstande | Ingen |
| Efterladenskab | FAIL | Minor | Død `DateTimeFormatter`-import | Forskel 2 |
| Commit-hygiejne | FAIL | Major | Spec og evidens for O1-O3 er ikke committet | Forskel 3 |
| Build | PASS | — | 678 tests, 0 failures, `assembleDebug` OK | Ingen |
| Nyt (uden for scope) | — | Minor-Med | Højre fade vasker yderste chip til 2,67:1 / 2,73:1 | Nyt ID i næste handoff |

---

## [2026-08-19] — Efterprøvning af Runde 1's forskelsliste

Ikke en ny QA-runde. Forskellene ovenfor blev læst som åbne af en senere session; fire af fem var
lukket i koden uden at statuslinjen fulgte med. **Dommene ovenfor står uændret** — de forklarer
hvorfor hvert ID blev åbnet. Det nye er kun status.

| Forskel | Status | Søgningen, ikke konklusionen |
| --- | --- | --- |
| 1 — `stickyHeader` nøglet på programnavnet | `[LUKKET 2026-08-19 — nøglet på id]` | `grep -n "stickyHeader(key" WorkoutCalendarComponents.kt` → ét hit, `:288`, `key = "program-${program.id}"`. To programmer med samme navn kan ikke længere kollidere |
| 2 — død `DateTimeFormatter`-import i `IronLogScaffold.kt:80` | `[LUKKET 2026-08-19 — importen er væk]` | `grep -n "DateTimeFormatter" nav/IronLogScaffold.kt` → nul forekomster i hele filen |
| 3 — O1-O3's spec og evidens ikke committet | `[LUKKET 2026-08-19 — alt er tracked]` | `git ls-files docs/modelsheet-loggings/` viser `owner_decisions.md`, fem `dump-*.xml` og `handoffs/history/`; `git status --porcelain` er tom for mappen |
| 4 — AC5 skal skrives om | `[LUKKET 2026-08-19 — omskrevet i handoff v3]` | **Denne række sagde `[ÅBEN]` da afsnittet blev skrevet tidligere i dag. Det var forkert, og fejlen er værd at kende:** påstanden blev arvet fra `docs/START-HER.md` uden at handoffen blev åbnet. Den ER omskrevet, og det skete 2026-08-13 — samme fejlform som de fire ovenfor, én omgang mere. `handoffs/modelsheet-loggings-handoff.md:9-10` bærer v3-noten, `:160-170` det nye AC (*"inddelingen er en ren funktion af `(sessions, today)`"*) SAMT det uopfyldte restpunkt navngivet i klartekst frem for pakket væk, og `:226` sætter S5 til `LUKKET PÅ TESTS` |

**Nul forskelle tilbage på denne skærm.** Alle fem er lukket.

