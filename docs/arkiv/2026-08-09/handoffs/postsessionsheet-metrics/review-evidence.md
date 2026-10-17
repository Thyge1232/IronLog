# review-evidence — postsessionsheet-metrics

Evidensen bag `handoffs/postsessionsheet-metrics-handoff.md` (version 1), og listen over hvad en
senere REVIEW skal hente for at kunne lukke hvert ID.

## Runde 1 — før implementering

### Kilde

Ejeren leverede billederne 2026-08-13. **Ingen ADB-session i denne runde**: skærmen kan ikke
frembringes på kommando, den kræver at en rigtig træning afsluttes. Der findes derfor **intet
UI-dump** for denne skærm, og ingen påstand herunder hviler på `bounds`, `content-desc` eller
`selected` fra accessibility-træet.

Billederne er **JPG**. Fladefarver er pålidelige; glyf-pixels er det ikke, fordi JPEG ringer
omkring tekstkanter. Derfor er hver kontrastpåstand målt på tokens i `Theme.kt` og kun *bekræftet*
i pixels på en flade.

### Filer

| Fil | Tilstand | Tema, verificeret i pixel | md5 |
| --- | --- | --- | --- |
| `screenshots/postsessionsheet-metrics-ark-lys-foer.jpg` | Session Metrics, alle tre skalaer besvaret (4 / 2 / 9.5), bodyweight tom | Lys — flade målt `#FFFFFF` | 2b69dc7e… |
| `screenshots/postsessionsheet-metrics-ark-moerk-foer.jpg` | Samme tilstand | Mørk — flade målt `#1A1A1A` | 5d9e041e… |
| `screenshots/postsessionsheet-metrics-rapport-lys-top-foer.jpg` | Session Report, toppen | Lys — baggrund målt `#E9ECF1` | facdf85f… |
| `screenshots/postsessionsheet-metrics-rapport-lys-scrollet-foer.jpg` | Session Report, scrollet til Periodization | Lys | 7499be0a… |

Fire forskellige md5 — fire tilstande, ikke det samme billede fire gange.

Tema er afgjort på en pixelprobe i hvert billede, ikke på filnavnet.

### Tokens bekræftet på skærmen

Otte prober, alle inden for ét niveau pr. kanal af det token koden angiver. Det er beviset for at
de tokens jeg målte på, er dem der nåede skærmen:

| Flade | Token i koden | Målt i billedet |
| --- | --- | --- |
| Arkets flade, mørk | `#1A1A1A` | `#1A1A1A` |
| Arkets flade, lys | `#FFFFFF` | `#FFFFFF` |
| Valgt celle, mørk | `#1E3A5F` | `#1E3A5F` |
| Valgt celle, lys | `#DBEAFE` | `#DBEAFF` |
| Kritisk celle, mørk | `#342A18` (amber @0,12 over `#1A1A1A`) | `#352A18` |
| Kritisk celle, lys | `#FEF3E2` (amber @0,12 over `#FFFFFF`) | `#FEF3E1` |
| Primærknappens fyld, mørk | `#3B82F6` | `#3B82F6` |
| Rapportens baggrund | `#E9ECF0` | `#E9ECF1` |

### Geometri

`ui-measure rhythm`, boks x 70-1010, `--px-per-dp 2.75`, på `ark-lys-foer.jpg`:
segmenterede rækker 132px = 48,0dp hver; 12px = 4,4dp mellem RPE's to bånd; SAVE & FINISH 154px =
56,0dp; CANCEL 131px = 47,6dp; CANCELs underkant y=2203 af 2400.

Samme kommando på `rapport-lys-top.jpg`, to bokse: Duration-tallet y 661-701, Volume-tallet
y 614-663 — 38px = 13,8dp forskel ved underkanten. Flisernes labels y 541-566 mod y 543-566.

---

## Hvad en REVIEW skal hente

Filnavne er bindende. En REVIEW der henter færre, kan ikke lukke tabellen.

| ID | Kræver | Filnavn |
| --- | --- | --- |
| PSM-01 | Ark med en normal (ikke-kritisk) markering, begge temaer | `…-ark-lys-valgt-efter-runde1.png`, `…-ark-moerk-valgt-efter-runde1.png` |
| PSM-02 | Ark efter genklik på den valgte celle — kontrollen tom | `…-ark-lys-ryddet-efter-runde1.png` |
| PSM-03 | **TalkBack tændt.** Kan ikke lukkes på et screenshot | Noter fra manuel test + `dump-ark.xml` med `selected`/`Role` |
| PSM-04 | Samme to billeder som PSM-01 — kanten måles i dem | genbrug PSM-01's filer |
| PSM-05 | Kan ikke fremkaldes uden at efterlade ulogede sæt. Lukkes på tokens + kodelæsning | mærkes `[UMÅLT]` |
| PSM-06 | Samme. Kræver en session med nul fuldførte sæt | mærkes `[UMÅLT]` |
| PSM-07 | Rapportens top, lys | `…-rapport-lys-top-efter-runde1.png` |
| PSM-08 | Samme to billeder som PSM-01 | genbrug PSM-01's filer |
| PSM-09 | Rapportens top, lys | genbrug PSM-07's fil |
| PSM-10 | Ark i hviletilstand, bodyweight urørt | genbrug PSM-01's lyse fil |
| — | **Rapporten i mørkt tema**, som aldrig er set | `…-rapport-moerk-top-efter-runde1.png` |

Alle efter-billeder skal være **PNG**, ikke JPG, så glyf-kontrast kan måles direkte i stedet for
kun på tokens.

Tema skal verificeres med en pixelprobe i hver fil, ikke antages ud fra filnavnet.

---

## Runde 1 — efter implementering (2026-08-13, 21:29-21:30)

Otte billeder fra ejeren, alle taget efter geninstallationen 21:24:50. Fire indbyrdes
forskellige tilstande × to temaer, alle md5-forskellige, alle 1080x2400.

**Formatet er stadig JPG**, ikke PNG som listen ovenfor krævede. Det viste sig ikke at koste
noget: målemetoden er ændret i stedet. I stedet for at tage den *mørkeste* pixel i en glyf —
som er JPEG's overshoot og derfor smigrer kontrasten — tages **modus blandt de pixels der
afviger fra fladen**, altså stregens indre. Hver eneste måling herunder landede inden for ét
niveau pr. kanal af det token koden angiver, hvilket er beviset for at metoden virker.

### Filer og tilstande

| Fil | Tilstand | Tema målt i pixel |
| --- | --- | --- |
| `…-ark-moerk-tomt-efter-runde1.jpg` | Ark, alle tre skalaer ubesvarede | Mørk, flade `#1A1A1A` |
| `…-ark-moerk-valgt-efter-runde1.jpg` | Ark, sleep 5 + stress 1 normal, RPE 10 kritisk | Mørk |
| `…-ark-lys-valgt-efter-runde1.jpg` | Ark, sleep 5 + stress 1 normal, RPE 10 kritisk | Lys, flade `#FFFFFF` |
| `…-ark-lys-kritisk-efter-runde1.jpg` | Ark, sleep 1 + stress 5 + RPE 10 alle kritiske | Lys |
| `…-rapport-lys-top-efter-runde1.jpg` | Rapport, toppen | Lys, baggrund `#E9ECF1` |
| `…-rapport-lys-scrollet-efter-runde1.jpg` | Rapport, scrollet | Lys |
| `…-rapport-moerk-top-efter-runde1.jpg` | Rapport, toppen | **Mørk, `#0F0F0F` — aldrig fotograferet før** |
| `…-rapport-moerk-scrollet-efter-runde1.jpg` | Rapport, scrollet | Mørk |

Ejeren valgte tilstandene bedre end listen bad om: ét ark med **normal** markering og ét med
**kritisk**, hvilket er præcis den sammenligning PSM-01 handlede om.

### Build-identitet — kontrolleret først

Første forsøg blev afbrudt fordi den kørende app **ikke var denne builds**. `lastUpdateTime`
flyttede sig fra 21:17:01 til 21:19:03 uden at nogen her installerede; noget andet skrev oven
i. Bevist ved at min APK's dex indeholder `All optional` (×2) og `RPE Match` og ikke
`RPE MATCH`, mens UI-dumpet fra den kørende app havde ingen af delene. Efter geninstallation
21:24:50 står linjen `All optional — a blank scale is saved as no reading.` i alle fire
ark-billeder. **Den linje er build-signaturen** — mangler den, er billedet ikke af denne build.

### Målte resultater

| ID | Før | Efter, målt i pixel | Dom |
| --- | --- | --- | --- |
| PSM-01 lys | 4,24:1 | **7,18:1** — glyf `#1E40AE` på `#DBEAFF` | PASS, over domænets 7:1 |
| PSM-01 mørk | 3,13:1 (under AA) | **8,15:1** — glyf `#BFDCFE` på `#1E3A5F` | PASS |
| PSM-04 lys | 2,53:1 | **7,54:1** — kerne `#4D5560` | PASS |
| PSM-04 mørk | 2,26:1 | **6,80:1** — kerne `#9EA2AB` | PASS |
| PSM-08 lys | 5,17:1 | **8,98:1** | PASS |
| PSM-08 mørk | 4,73:1 | **9,56:1** | PASS |
| PSM-07 øverste række | 17,1dp | **0dp** — begge tal starter y=614 | PASS |
| PSM-09 | "RPE MATCH" | **"RPE Match"** | PASS |
| PSM-10 | usynlig i hvile | **linjen står i hviletilstand** | PASS |
| PSM-06 | — | positiv gren renderer med indhold | DELVIS — tom gren ikke fremkaldelig |
| PSM-02 | — | **ikke fotograferet** | ÅBEN |
| PSM-03 | — | **kræver TalkBack** | ÅBEN |
| PSM-05 | — | sessionen havde nul ulogede sæt | ÅBEN, `[UMÅLT]` |

Uændret som tilsigtet: kritisk markering 6,46:1 lys og 8,41:1 mørk, uvalgte tal 10,26:1 og
6,79:1.

### PSM-07's pris, nu målt frem for afledt

Loggen anslog at den nederste fliserække ville gå fra 12,7dp til ~20dp. Målt på de nye
billeder: `±0.0` står y 1211-1252, `3` står y 1144-1184 — **24,4dp**, mod 12,0dp før. Altså
dobbelt så galt, ikke halvanden gang. Øverste række gik til gengæld til 0dp fra 17,1dp.

### Et fund der ikke overlevede sin egen måling

De lodrette skillelinjer i det mørke ark målte først **2,07:1** og så ud til at være et hul
PSM-04 ikke havde lukket. En pixelscanning tværs over kanten aflivede det: linjen er 4px bred
med en **2px kerne i fuld styrke** (`#9EA2AB`) flankeret af to antialiasing-pixels
(`#4A4E51`). Kerne og kant havde lige mange pixels i den smalle stribe jeg samplede, og modus
faldt på kanten. Metoden er robust mod JPEG-ringning, men ikke mod en 2px-streg samplet i en
15px-stribe. Skrevet ned fordi det var ét skridt fra at blive rapporteret som en defekt.

### Rapporten i mørkt tema — lukket

Første gang skærmen er set i mørkt tema. **Ingen tekst under 4,5:1.**

| Element | Målt |
| --- | --- |
| WORKOUT COMPLETE | 17,42:1 |
| Stort KPI-tal på kort | 13,75:1 |
| Tal på det grønne PR-kort | 15,12:1 |
| Kicker SESSION REPORT | 10,52:1 |
| Block PRs-label, grøn | 9,34:1 |
| Success-chip +14.9 KG | 8,27:1 |
| EXPORT CSV | 6,79:1 |
| Caption "all completed sets" | 5,93:1 |
| RPE Match-label | 5,90:1 |
| **DONE-label** | **4,82:1** — skærmens tyndeste margin |

DONE er en 14sp fed knaplabel og skal rydde 4,5:1. Den gør det med 0,32. Værd at kende, ikke
et fund.

### Hvad der stadig mangler

- **PSM-02** kræver ét billede: tryk et tal, tryk det samme igen, fotografér den tomme
  kontrol. Det tomme ark der findes (`…-ark-moerk-tomt-…`) er taget 21:29:53, altså **før**
  det udfyldte 21:30:04 — det er åbningstilstanden, ikke en ryddet tilstand, og beviser derfor
  ingenting om genklik.
- **PSM-03** kan ikke lukkes på et billede. TalkBack skal tændes.
- **PSM-05** og **PSM-06**'s tomme gren kan ikke fremkaldes uden at ødelægge en session.


---

# Runde 2 — evidens, og hvad der kræves for at lukke den

**Skrevet 2026-08-19 af revieweren.** Hører til `handoffs/postsessionsheet-metrics-handoff.md`
version 2.

## Den afgørende forskel fra runde 1

**Der kommer ingen nye optagelser fra enheden i denne runde, og der forventes ingen.** Runde 1's
liste navngav `.png`-filer fra telefonen; den kunne ikke lukkes som skrevet, og tre ID'er står
åbne den dag i dag af netop den grund.

**Runde 2 lukkes på Roborazzi-goldens, tokenmålinger og JVM-tests.** Listen herunder navngiver
derfor **golden-navne og testnavne**, ikke filnavne på screenshots. Et acceptkriterium der kun
kunne lukkes med et nyt device-screenshot, er ikke skrevet — og hvor det ikke kunne undgås, står
det som `[UMÅLT]` og må ikke markeres PASS.

---

## Før-evidens: hvad runden faktisk så på

### Fire nye optagelser fra ejeren, 2026-08-19 kl. 13:49

Leveret under deres rå navne og omdøbt efter skærmmappens konvention. **Bevaret som JPG.** De er
ikke konverteret til PNG: en konvertering gendanner ikke hvad JPEG smed væk og får kun kravet til
at *se* opfyldt ud (`docs/START-HER.md` afsnit 6).

| Fil | Tilstand | Tema, målt med `probe` | md5 |
| --- | --- | --- | --- |
| `screenshots/postsessionsheet-metrics-rapport-moerk-top-foer-runde2.jpg` | Session Report, toppen | Mørk — `#0F0F0F` baggrund, `#1A1A1A` kort | 6f757ba12cc733e45f3e662e10130453 |
| `screenshots/postsessionsheet-metrics-rapport-moerk-scrollet-foer-runde2.jpg` | Session Report, scrollet til bunden | Mørk | 0e380b957cd3dcf00f843cc3ed5db2d9 |
| `screenshots/postsessionsheet-metrics-rapport-lys-scrollet-foer-runde2.jpg` | Session Report, scrollet til bunden | Lys — `#E9ECF1` | 77208d0fe37d6e6efae4b01cb312d74f |
| `screenshots/postsessionsheet-metrics-rapport-lys-top-foer-runde2.jpg` | Session Report, toppen | Lys — `#E9ECF1` baggrund, `#FFFFFF` kort | 4a87b5ed74996fc7af9882b8d808ed91 |

Fire forskellige md5 — fire tilstande, ikke ét billede fire gange. Alle 1080x2400. **Tema er
afgjort på en pixelprobe i hver fil, ikke på filnavnet.**

`-foer-runde2` og ikke `-foer`: de fire navne uden suffiks var allerede optaget af runde 1's
før-billeder.

**Ingen af de fire viser arket.** Arkets nuværende udseende er i stedet fastslået ved at diffe
`PostWorkoutSurveyDialog` fra commit `8798311` (runde 1's efter-billeder) mod HEAD: den eneste
ændring er haptik-kaldet (`performHapticFeedback(TextHandleMove)` bliver `perform(TouchRole.TICK)`).
Runde 1's seks ark-billeder er derfor stadig gyldige som før-evidens.

### Tokens bekræftet på skærmen

Ti prober, alle inden for to niveauer pr. kanal af det token koden angiver, de fleste eksakte.
Det er beviset for at de tokens der er målt på, er dem der nåede skærmen.

| Flade | Token | Målt |
| --- | --- | --- |
| Baggrund, lys / mørk | `#E9ECF0` / `#0F0F0F` | `#E9ECF1` / `#0F0F0F` |
| `surface` (kort), lys / mørk | `#FFFFFF` / `#1A1A1A` | `#FFFFFF` / `#1A1A1A` |
| `surfaceVariant` (KPI-flise), lys / mørk | `#F3F4F6` / `#262626` | `#F3F4F6` / `#262626` |
| Block PRs-fyld (grøn @0,12), lys / mørk | `#D0E3DC` / `#102116` | `#D0E3DD` / `#102216` |
| Success-chip-fyld (grøn @0,12 på `surface`), lys / mørk | `#E3F4E9` / `#1A2A20` | `#E3F5E9` / `#1A2C20` |

`dynamicColor` er efterprøvet slået fra (`Theme.kt:867`, default `false`, ingen overskrivning).
Uden det var ingen af tallene gyldige.

### Geometri

`ui-measure rhythm`, `--px-per-dp 2.75`, på `…-rapport-lys-top-foer-runde2.jpg`:

- Øverste fliserække: Duration `64` y 553-593, Volume `8,002` y 552-601 — **0,4dp** ved overkant.
- Nederste fliserække: RPE `+0.2` y 1074-1115, Block PRs `2` y 1074-1114 — **0,0dp**.
- DONE: `fill --color "#2563EB"` giver y 1953-2102, og rhythm-båndet 1951-2104 = **154px = 56,0dp**
  høj, **990px = 360,0dp** bred. Det er også ankeret for at density er 2,75 px/dp.
- Export CSV-label: y 2157-2192.

Samme kommando på `…-rapport-lys-scrollet-foer-runde2.jpg`, boks 70:1010:1530:1830 —
periodiseringskortet: kortkant y 1570, label y 1610-1633 (**12,0dp** over), chipteksten y 1708-1743
og kortets underkant 1823 (**19,3dp** under chippens flade).

`probe`-scanning tværs over den neutrale delta-chips venstre kant, y=660:

- Lys: `#F3F4F6` (flise), `#9C9FA6` / `#9B9FA8` (kant, 3px), `#F3F4F6` (chippens indre)
- Mørk: `#262626`, `#54575C` / `#53585E` / `#54575E`, `#262626`

Chippens indre er bit-identisk med flisen udenom. Det er PSM-13's fund målt i pixels, ikke kun i
tokens.

---

## Hvad en REVIEW skal have for at lukke runde 2

**Navnene er bindende.** Mangler en golden eller en test, kan det ID ikke lukkes, og runden lukkes
med CANNOT VERIFY.

### Goldens der skal findes bagefter

Filnavne er stien Roborazzi skriver til, altså `app/src/test/screenshots/<navn>.png`.

| Navn | Fixtur / tilstand | Lukker |
| --- | --- | --- |
| `post-session-report-light` | **eksisterende** — må ændre sig af PSM-13, PSM-15 og PSM-16, og ændringen skal forklares. **Bærer IKKE AC-15 og AC-16** — periodiseringskortet er under folden i denne golden, se noten under tabellen | AC-13, AC-R1, AC-R2 |
| `post-session-report-dark` | **eksisterende** — samme | AC-13, AC-R2 |
| `post-session-report-first-session` | **eksisterende** — **ændrer sig nødvendigvis af PSM-15 og PSM-16**, se noten under tabellen. Hver ændring skal forklares | regression |
| `post-session-report-backed-up` | **eksisterende** — **ændrer sig nødvendigvis af PSM-15 og PSM-16**, se noten under tabellen. Hver ændring skal forklares | regression |
| `post-session-report-block-is-alltime` | **ny.** `topLiftDelta` lig `topBlockLiftDelta`, begge positive, samme løftenavn. Det er tilstanden ejerens telefon viste, og som ingen fixtur har haft | AC-11, AC-11c |
| `post-session-report-no-sets` | **ny.** `totalCompletedSets = 0` | AC-17, **AC-16** |
| `post-session-survey-empty-light` og `-dark` | **ny.** Alle tre skalaer `null`, bodyweight tom, `incompleteSets = 0` | AC-14a |
| `post-session-survey-selected-light` og `-dark` | **ny.** Én normal markering (fx sleep 5) og én kritisk (fx RPE 10) i samme billede | AC-14a |
| `post-session-survey-incomplete-light` og `-dark` | **ny.** `incompleteSets = 3` | AC-14a, AC-14d |

**Rettet 2026-08-21 efter QA runde 2 (forskel 1 og 2).** Tabellen modsagde sig selv to steder.
Begge defekter var reviewerens, ikke builderens — builderen fandt dem selv, arbejdede korrekt
uden om, og skrev det ned.

**1. `post-session-report-light` kan ikke bære AC-15 og AC-16.** Målt: i den golden begynder
periodiseringskortet ved y1837, og indholdskolonnen er afskåret ved y1903 af den forankrede
footer — kortet kræver ~212px og har **67px**. Hverken chippens tekst eller kortets underkant er
i billedet, så ingen af de to AC'er kunne aflæses dér. AC-16 måles i stedet på
`post-session-report-no-sets`, hvor kortet er over folden; AC-15 lukkes af en assertion, ikke af
pixels. Testens egen doc siger det (`PostSessionFlashScreenshotTest.kt:251-253`): *"on the light
capture the periodization card sits below the fold, so the pixels cannot show it"*.

**2. `-first-session` og `-backed-up` kunne ikke fredes.** De stod som *"må ikke ændre sig af
denne runde"*, og begge ændrede sig (`159439→157990` og `95478→93988` bytes). Det er ikke en
overtrædelse — **præmissen om fixturet var forkert.** Søgningen er beviset: alle fire
rapport-goldens går gennem samme `render(...)`
(`PostSessionFlashScreenshotTest.kt:161-180`), som **altid** sender `activePeriodization =
periodization`, `weekSessionsDone = 1` og `weekSessionsTotal = 5`. Der er ingen parameter at
variere dem på — kun `dark`, `state` og `backupAt`. PSM-15 og PSM-16 rammer derfor nødvendigvis
alle fire goldens. Kravet er nu, at hver ændring skal **forklares**, ikke undgås.

**3. Testrækken for AC-11b pegede på et rent capture.** Den navngav `post session report light`
(`:186`), som er `capture("post-session-report-light", dark = false)` og ikke asserterer noget.
Assertionerne ligger i `post session report keeps both deltas when they differ` (`:244`), som
også bærer AC-15. Rækken i testtabellen er rettet til det rigtige navn.

**Kravet er ét billede pr. anker.** "Alle skalaer ubesvarede" og "markering sat" er to tilstande
og kan ikke deles om ét billede — det er præcis den sammenblanding der gjorde runde 1's
`…-ark-moerk-tomt-…` ubrugelig som bevis for PSM-02: billedet var åbningstilstanden, ikke en
ryddet tilstand.

### Tests der skal findes bagefter

| Testnavn (klasse, metode) | Beviser | Lukker |
| --- | --- | --- |
| `PostSessionFlashScreenshotTest`, `post session report when block best is all time best` | Strengen `formatSignedKg` giver for deltaet optræder **præcis én gang** i kortet — `onAllNodesWithText(...).assertCountEquals(1)`, ikke øjemål | AC-11 |
| `PostSessionFlashScreenshotTest`, `post session report keeps both deltas when they differ` (`:244`) | Uændret ved forskellige deltaer: `assertCountEquals(1)` på både `+3.9 KG` og `−7.9 KG`, og `"Block best, not all-time."` findes (`:247-249`). **Samme test bærer AC-15** — `"session 1 of 5"` findes (`:254`) og `"Wk 3 · session 1 of 5"` har `assertCountEquals(0)` (`:255-256`) | AC-11b, AC-15 |
| `SegmentedGridRowTest`, `re-tapping the selected cell reports null` | To `performClick()` på samme celle; callbacken modtager `null`. **Skal køres rød først** med argumentet sat tilbage til `onValueChange(option)`, og fejlteksten citeres ordret i `implementation_log.md` | AC-14b |
| `SegmentedGridRowTest`, `each cell carries the radio role and its selected state` | `assertIsSelected()` / `assertIsNotSelected()` og `Role.RadioButton` på cellerne; skalalabelen `heading` | AC-14c |
| `WorkoutSessionViewModelTest`, `finishing a session does not leave the edit path open` | Efter `finishWorkout` kan `isEditingCompletedSession` og `isSessionFinished` ikke være sande samtidig **(form A)**, eller `isSessionFinished` er falsk efter `setEditCompletedSession(true)` **(form B)**. Ejeren vælger formen; skriv kun den valgte | AC-12 |

**Regel 27 gælder:** `WorkoutSessionViewModelTest` må ikke bruge `runTest` eller
`advanceUntilIdle()`. Følg den eksisterende fils mønster — plain `@Test`,
`UnconfinedTestDispatcher` overalt, `runCurrent()` hvor noget skal drænes.

### Målinger der skal gentages i QA

| Måling | Kommando | Krav |
| --- | --- | --- |
| Neutral chips afgrænsning | `ui-measure contrast` på det valgte token mod `surfaceVariant`, begge temaer | ≥3:1. `ControlBorder` giver 6,87:1 / 5,96:1 |
| Advarslen i arket | `ui-measure contrast`, `SignalAmberOnTint` på WARNING-tint, begge temaer | ≥4,5:1. Forventet 6,46:1 / 8,44:1 |
| KPI-grundlinjer | `ui-measure rhythm` på `post-session-report-light`, én boks pr. flise | ≤2dp i begge rækker |
| Periodiseringskortets balance | samme, boks om kortet | over- og underkant inden for 2dp |

**Målingerne køres på goldenen, ikke på et device-screenshot.** En golden renderes ved
393x873dp / 440dpi (`@Config(qualifiers = "w393dp-h873dp-440dpi")`), altså samme 2,75 px/dp som
telefonen — `--px-per-dp 2.75` gælder også der. Verificér det på et kendt mål (DONE = 56dp) før
tallene bruges, i stedet for at antage det.

---

## Hvad der IKKE kan lukkes i denne runde

Skrives som `[UMÅLT]` og må ikke markeres PASS.

- **`[UMÅLT]` — om TalkBack faktisk læser skalaernes valgtilstand op.** Semantik-træet kan
  asserteres (AC-14c); oplæsningen kan ikke. TalkBack må ikke tændes på ejerens telefon
  (CLAUDE.md regel 30). PSM-03 forbliver **delvist** åben, og det skal stå sådan — det er den
  samme forveksling `A17` i `docs/ai-studio/qa-report.md` stadig står åben på.
- **`[UMÅLT]` — bundbjælkens højde når backup-linjen vises på en rigtig telefon.** PR-06's post
  har båret *"bundbjælken bliver højere fra dag 14. Ikke målt på enheden"* siden 2026-08-14. En
  golden kan måle den i dp; den kan ikke måle om noget klipper på ejerens skærm. Ikke et krav i
  denne runde.
- **`[UMÅLT]` — rapporten ved forhøjet fontskala.** Ikke undersøgt. Skal den med, er mønsteret
  `@Config(fontScale = 1.3f)` som i `LargeFontWrapScreenshotTest`; det er en egen runde.

## Grene der stadig ikke er pinnet efter denne runde

Skrevet ned så den næste runde ikke skal finde dem forfra. **Ingen af dem er et krav her.**

`isLastSessionInWeek` (ADVANCE-knappen), `isLastWeekInBlock` ("START <BLOK>", `maxLines = 1` med
`Ellipsis` — den længste streng er aldrig set rendret), testing-fase (PEAK og DELOAD, som skifter
overskriften til "e1RM vs. All-Time Best" og flisen til "PRs"), `isToday == false`
("Past session"), `activePeriodization == null` ("No active program"), og `hasRpeData == false` —
den sidste bygget af `UX-05` og aldrig fotograferet.

---

## Runde 3 (2026-08-24) — hvad der skal hentes for at lukke PSM-18 og PSM-19

**Rettelse først:** `ui-measure`s Python-script kan køres på denne maskine. `python`/`python3`/
`py` er ikke på PATH i Git Bash, men et rigtigt Python 3.14 findes på
`/c/Users/thyge/AppData/Local/Programs/Python/Python314/python.exe`. Kald scriptet med den fulde
sti. `implementation_log.md`s kandidatfund 3 (2026-08-19) er forældet på dette punkt.

### PSM-18 — målingen der skal gentages

| Måling | Kommando | Krav |
| --- | --- | --- |
| Gab periodiseringskort → footer, `post-session-report-no-sets` | `ui-measure rhythm --box 0:1080:0:2400 --px-per-dp 2.75` | ≤60dp (var 292,0dp) |
| Samme, `post-session-report-first-session` | samme | ≤60dp (var 285,5dp) |
| Regression, `post-session-report-light` | samme | 32,4dp ± 2dp — må ikke ændre sig |

De tre goldens findes allerede (`app/src/test/screenshots/post-session-report-{no-sets,
first-session,light}.png`) — ingen ny optagelse er nødvendig for at MÅLE fundet, kun for at
verificere rettelsen bagefter. Kopier dem til `docs/postsessionsheet-metrics/screenshots/` med
`-efter-runde3` i navnet, som konventionen kræver.

### PSM-19 — hvad der (valgfrit) skal fotograferes

Testing-fase-grenen (`isNonTestingPhase == false`, dvs. `blockType` er `PEAK` eller `DELOAD`) har
**ingen golden i dag** i nogen runde. At lukke PSM-19 med kode alene kræver ingen ny golden — det
er en kodelæsning af `WorkoutSessionComponents.kt:1996-1999`. En ny golden for denne gren ville
samtidig lukke den rad i §13's state-gap-tabel der har stået tom siden runde 1, men er ikke et
krav for PSM-19 selv.
