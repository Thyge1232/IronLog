<!-- version: 1 -->

# HANDOFF — postsessionsheet-metrics

**Screen name:** Post-session flow — Session Metrics (ark) og Session Report (skærm)
**Slug:** postsessionsheet-metrics
**Dato:** 2026-08-13
**Runde:** 1

Flowet er to komponenter, ikke én. `PostWorkoutSurveyDialog` (arket med SLEEP QUALITY / LIFE
STRESS / SESSION RPE / bodyweight) vises når `uiMeta.showSurvey`, og `PostSessionFlashScreen`
(WORKOUT COMPLETE) vises når `uiMeta.isSessionFinished`. De to udelukker hinanden i
`WorkoutCalendarScreen.kt:402-437`. Begge er auditeret her, fordi ejeren leverede billeder af
begge og fordi arket er porten til rapporten.

---

## 0. Input-status

| Felt | Værdi |
| --- | --- |
| Enheds-konfidens | **Middel.** Ingen ADB-session i denne runde. |
| ADB-status | Ikke kørt. Skærmen kan ikke frembringes på kommando — den kræver at en rigtig træning afsluttes — og ejeren leverede billederne i stedet. |
| Screenshot-status | 4 billeder fra ejeren, alle 1080x2400, alle indbyrdes forskellige (md5 verificeret). Format er **JPG**, ikke PNG. |
| UI-dump-status | **Findes ikke.** Ingen `bounds`, `content-desc`, `clickable` eller `selected` fra accessibility-træet. Alle mål i dp herunder er udledt af tokens i koden og bekræftet i pixels, ikke aflæst af et dump. |
| Skærmstørrelse | 1080x2400 (aflæst i billederne) |
| Density | 440 dpi → 2,75 px/dp (antaget fra tidligere runder, ikke verificeret med `wm density` i denne). Alle dp-tal er konsistente med den antagelse: hver segmenteret række måler 132px = præcis 48,0dp = `SecondaryActionHeight`. |
| Offline-test | Nej. Ikke relevant for denne skærm — den skriver kun til Room. |

### Usikkerheder

- **JPG, ikke PNG.** Fladefarver er pålidelige (hver eneste probe ramte sit token inden for ét
  niveau), men JPEG-ringning omkring glyffer gør pixel-målt tekstkontrast upålidelig. Derfor er
  **hver kontrastpåstand herunder målt på tokens** i `Theme.kt`, og billedet er kun brugt til at
  bevise at netop de tokens nåede skærmen. Se Measured findings.
- **Rapporten findes kun i lyst tema.** Mørkt tema er målt på tokens og mærket som sådan.
- **Arkets tre skalaer står besvarede i begge billeder** (sleep 4, stress 2, RPE 9.5). Den
  ubesvarede tilstand — som er startilstanden, hver gang — er ikke fotograferet.
- **TalkBack er aldrig kørt** på denne skærm.

---

## 1. Executive summary

**Score: 3 af 5.**

Rapportskærmen er den bedst gennemarbejdede af de to. Talhierarkiet er tæt på rigtigt, farver
bærer aldrig mening alene, og de tre-fire runder der ligger i kodekommentarerne har lukket
rigtige fund (P26-footeren, LX24-fodnoten, LX27-gentagelserne). Den har ét struktureltl hul
tilbage og ét glanceability-problem.

Arket er svagere, og svagheden ligger præcis dér hvor arket har sin eneste opgave.

**Værste blocker: PSM-01.** Det valgte tal i alle tre skalaer er den dårligst læsbare tekst på
hele arket — **4,24:1 i lys og 3,13:1 i mørk**. Mørk falder under WCAG AA's 4,5:1 for almindelig
tekst, og begge falder langt under domænets 7:1 for kritiske tal. Samtidig måler den *kritiske*
markering (rav) 6,46:1 og 8,44:1. Appen renderer altså det flagede svar tydeligt og det
almindelige svar utydeligt. Det er den ene pixel der fortæller løfteren hvad de lige har svaret.

---

## 2. Measured findings

### Metode

Kontrast er målt på tokens i `Theme.kt` med `ui-measure contrast`, i UI'ets egen stakorden:
alpha-lag er komposittet før måling (`outlineVariant` = `SlateGray` @0,65; signal-tints @0,12).
Derefter er hvert token bekræftet med `ui-measure probe` på ejerens billeder. Alle otte prober
ramte inden for ét niveau på hver kanal — tokens jeg læste, er dem der nåede skærmen:

| Flade | Token | Målt i pixel | Billede |
| --- | --- | --- | --- |
| Arkets flade, mørk | `#1A1A1A` | `#1A1A1A` | ark-moerk-foer |
| Arkets flade, lys | `#FFFFFF` | `#FFFFFF` | ark-lys-foer |
| Valgt celle, mørk | `#1E3A5F` | `#1E3A5F` | ark-moerk-foer |
| Valgt celle, lys | `#DBEAFE` | `#DBEAFF` | ark-lys-foer |
| Kritisk celle (9.5), mørk | `#342A18` | `#352A18` | ark-moerk-foer |
| Kritisk celle (9.5), lys | `#FEF3E2` | `#FEF3E1` | ark-lys-foer |
| Primærknap, mørk | `#3B82F6` | `#3B82F6` | ark-moerk-foer |
| Rapportens baggrund | `#E9ECF0` | `#E9ECF1` | rapport-lys-top |

### Kontrast — Session Metrics-arket

| Element | Lys | Mørk | Krav | Dom |
| --- | --- | --- | --- | --- |
| **Valgt tal, normal** (`primary` på `primaryContainer`, bodyLarge 16sp ExtraBold) | **4,24:1** | **3,13:1** | 4,5:1 | **FAIL / FAIL** |
| Valgt tal, kritisk (`SignalAmberOnTint` på ravtint) | 6,46:1 | 8,44:1 | 4,5:1 | PASS |
| Uvalgt tal (`onSurfaceVariant` på `surface`) | 10,31:1 | 6,86:1 | 4,5:1 | PASS |
| Skalaens endelabels "Poor"/"Great" (labelSmall 11sp) | 10,31:1 | 6,86:1 | 4,5:1 | PASS |
| Sektionslabel "SLEEP QUALITY" (`primary`, labelSmall 11sp Bold) | 5,17:1 | **4,73:1** | 4,5:1 | PASS, snævert |
| — samme label med `TextBlue`, som rapporten allerede bruger | 8,72:1 | 9,65:1 | — | referencemål |
| Arktitel "Session Metrics" (`onSurface`) | 17,74:1 | 15,81:1 | 4,5:1 | PASS |
| SAVE & FINISH-label (`onPrimary` på `primary`) | 5,17:1 | 4,82:1 | 4,5:1 | PASS |
| **Cellekant/skillelinje** (`outlineVariant` @0,65 komposit) | **2,53:1** | **2,26:1** | 3:1 | **FAIL / FAIL** |
| Valgt fyld mod flade (ikke-tekst) | 1,22:1 | 1,51:1 | 3:1 | FAIL, se PSM-04 |
| Kritisk fyld mod flade (ikke-tekst) | 1,10:1 | 1,24:1 | 3:1 | FAIL, se PSM-04 |

**16sp er ikke stor tekst.** Temaets `bodyLarge` er 16sp; WCAG's undtagelse begynder ved 18,66sp
i fed. Det valgte tal er 16sp ExtraBold og skal derfor rydde 4,5:1, ikke 3:1. Samme fælde findes
i en kommentar på rapporten — se Åbne issues, ADVANCE-noten.

### Kontrast — Session Report

Mørkt tema er **ikke fotograferet**; kolonnen er målt på tokens alene.

| Element | Lys | Mørk (umålt i pixel) | Krav | Dom |
| --- | --- | --- | --- | --- |
| Stort KPI-tal (`onSurface` på `surfaceVariant`) | 16,12:1 | 13,75:1 | 4,5:1 | PASS |
| Tal på det grønne PR-kort | 13,27:1 | 15,25:1 | 4,5:1 | PASS |
| Kortets caption (`onSurfaceVariant`) | 9,37:1 | 5,96:1 | 4,5:1 | PASS |
| Kicker "SESSION REPORT" (`TextBlue`) | 8,72:1 | 9,65:1 | 4,5:1 | PASS |
| kg-delta-chip, success | 5,70:1 | 7,45:1 | 4,5:1 | PASS |
| ADVANCE-knappens label (`primary` på `surface`) | 5,17:1 | 4,73:1 | 4,5:1 | PASS |
| EXPORT CSV | 10,31:1 | 6,86:1 | 4,5:1 | PASS |
| Kort mod baggrund (ikke-tekst) | 1,08:1 | 1,27:1 | 3:1 | stående valg, se Åbne issues |
| `CardHairline` mod baggrund | 2,14:1 | 2,54:1 | 3:1 | stående valg |

Rapporten har ingen tekstkontrast under grænsen i nogen af temaerne. Det er værd at skrive, fordi
det mørke tema aldrig er set af et menneske på denne skærm.

### Geometri — målt i pixels på ejerens billeder

Fra `ui-measure rhythm` på `ark-lys-foer.jpg`, boks x 70-1010, 2,75 px/dp:

| Bånd | Element | Mål |
| --- | --- | --- |
| y 609-740 | Sleep-rækken | **48,0dp** høj |
| y 905-1036 | Stress-rækken | **48,0dp** |
| y 1201-1332 | RPE, hele trin | **48,0dp** |
| y 1344-1475 | RPE, halve trin | **48,0dp**, **4,4dp** under rækken over |
| y 1632-1785 | Bodyweight-feltet | 55,6dp |
| y 1896-2049 | SAVE & FINISH | **56,0dp** |
| y 2072-2203 | CANCEL | 47,6dp, 8,4dp under SAVE |

Cellebredde: 1080px − 2×24dp `DialogPadding` = 344,7dp / 5 = **68,9dp** pr. celle i den primære
række, samme bredde i den indskudte. Hver celle er altså 68,9 × 48,0dp — over Fitts-minimum på
48dp i begge akser, under de 56-64dp skillen anbefaler for kritiske handlinger ved træthed.

Den indskudte række holder sin kontrakt: fire halvtrins-celler forskudt en halv celle, så 6.5
sidder centreret i mellemrummet mellem 6 og 7. Position afbilder værdi lineært på tværs af begge
bånd. Det er rigtigt gjort og skal ikke røres.

CANCELs underkant ligger 2203 af 2400 — **23,6dp fri** over navigationslinjen. Arket klipper
altså ikke i den fotograferede tilstand. Se Åbne issues for hvorfor det alligevel står opført.

Fra `rhythm` på `rapport-lys-top.jpg`, de to øverste KPI-fliser hver for sig:

| | Duration | Volume | Forskel |
| --- | --- | --- | --- |
| Flisens label | y 541-566 | y 543-566 | 0dp — flugter |
| **Flisens tal** | y 661-701 | y 614-663 | **13,8dp** ved underkant, 17,1dp ved overkant |

---

## 3. Ergonomi

**Fitts.** Alle interaktive mål på arket rydder 48dp: skalaceller 68,9 × 48,0dp, bodyweight-feltet
55,6dp, SAVE & FINISH 56,0dp, CANCEL 47,6dp. På rapporten er ADVANCE 56dp (`PrimaryActionHeight`,
bevidst valgt i kommentaren ved `WorkoutSessionComponents.kt:2004`), DONE og EXPORT CSV 48dp.
Ingen mål under grænsen nogen af stederne.

Afstanden mellem de to RPE-bånd er 4,4dp. Det er under de 8dp skillen sætter som minimum mellem
targets, og det er de to bånd hvor en fejl er dyrest: 9 værdier, halvtrin, efter et tungt sæt.

**Hoober.** SAVE & FINISH ligger 79-85 % nede — prime zone. CANCEL under den, hvilket er den
rigtige rækkefølge: den farligste knap er den sværeste at ramme. Sleep-rækken ligger 25-31 % nede,
i strækzonen, men det er den mindst kritiske input og arket kan ikke gøres kortere uden at fjerne
noget.

På rapporten ligger DONE og EXPORT CSV i en fast bundbar med `navigationBarsPadding()`
(`WorkoutSessionComponents.kt:1655`). ADVANCE ligger derimod i indholdet og kan scrolle ud af
syne — hvilket er rigtigt, fordi den ikke er den handling skærmen findes for.

---

## 4. Kognitiv belastning

**Hicks.** Arket stiller tre spørgsmål med 5 + 5 + 9 svarmuligheder. Ni for RPE er domænets eget
tal og kan ikke skæres. De tre spørgsmål er ikke for mange.

Rapporten viser fire KPI-fliser, ét performance-kort med op til seks løft, og ét statuskort. Det
er meget for en skærm der vises umiddelbart efter sidste sæt — men den er scrollbar og alt over
folden er de fire tal. Acceptabelt.

**Millers.** Rapporten chunker godt: "8.661 KG / all completed sets / +2.739 KG / vs last same
workout · +46 %" er fire adskilte niveauer af én oplysning, i fire forskellige typografiske
tiers (20sp Black mono → 12sp → chip → 12sp). Det virker.

**Visuelt hierarki, rapporten.** De to øverste tal — de eneste to der skal aflæses på under to
sekunder — står 13,8dp fra hinanden lodret. LX26-kommentaren ved `WorkoutSessionComponents.kt:2182`
fordeler flisens slæk jævnt omkring værdiblokken netop for at holde *labels* på linje, og det
lykkes (målt: 0dp forskel). Men labels er ikke det man læser. Se PSM-07.

**Glanceability, arket.** Det valgte tal er markeret på tre måder: fyld (1,22:1 / 1,51:1 mod
fladen — praktisk talt usynligt på afstand), skriftvægt (ExtraBold mod Medium) og farve (4,24:1 /
3,13:1). Ingen af de tre bærer alene på en armslængdes afstand i genskin, og den ene der burde,
er den svageste. Se PSM-01.

---

## 5. HCD-analyse

**User intent.** Arket er en afbrydelse mellem "jeg er færdig" og "vis mig resultatet". Linjen
"Feeds recovery trends and RPE suggestions." (`:2379`) forklarer hvorfor den findes, og det er
rigtigt gjort — den er sat ind af en tidligere runde med præcis den begrundelse.

**Error prevention.** Stærkt på vej ud: scrim- og back-vetoet ligger i `confirmValueChange`
(`:2337`), ikke kun i `onDismissRequest`, med en kommentar der navngiver den fejl konstruktionen
undgår. Bekræftelsen siger hvad der sker: "the workout will remain active".

Svagt på vej ind: **et tryk på en skala kan ikke fortrydes.** Kommentaren ved `:2304` findes
udelukkende for at holde urørte skalaer på `null`, så wellness-trends ikke forurenes af syntetiske
observationer — men et fejltryk konverterer `null` til en permanent falsk aflæsning, og arket har
intet clear. Se PSM-02.

**Feedback.** Haptik på hvert valg (`TextHandleMove`), haptik på ADVANCE (`LongPress`). Ingen
feedback på SAVE & FINISH ud over at arket lukker. Acceptabelt.

**Systemstatus.** `incompleteSets > 0` er arkets eneste advarsel, og den renderes som en
annotation: labelMedium 12sp fed i `onSurfaceVariant`, ingen ikon, ingen signalrolle, samme farve
som "Poor" og "Great". Se PSM-05.

**Accessibility.** Cellerne i `SegmentedGridRow` er rene `Modifier.clickable`-Bokse. Ingen
`Role.RadioButton`, ingen `selected`-tilstand, ingen gruppering, ingen `contentDescription`.
TalkBack annoncerer "4, dobbelttryk for at aktivere" uden at sige hvad der er valgt, hvilken skala
tallet hører til, eller at valgene udelukker hinanden. Se PSM-03.

---

## 6. Styrkeløft-evaluering

**Aflæselighed.** Rapportens tal er mono, `tnum`, 20sp Black, 16,12:1. De er gode. Arkets valgte
tal er 16sp ExtraBold ved 3,13:1 i mørk. En løfter der lige har afsluttet en session og vil
kontrollere at RPE 9,5 sidder rigtigt, skal kigge to gange.

**Sætlogning under træthed.** Ikke relevant her — arket logger ikke sæt. Men det afslutter dem:
SAVE & FINISH bag `incompleteSets`-linjen er det sted hvor ulogede sæt bliver endelige.

**Enhåndsbetjening.** Arket kan betjenes med tommelen for de to nederste skalaer og begge knapper.
Sleep-rækken kræver at man flytter hånden eller strækker. Uundgåeligt.

**Genskin.** Domænets 7:1 gælder de kritiske tal. På arket er det valgte tal det kritiske tal, og
det måler 4,24:1 / 3,13:1. På rapporten rydder alle tal 13:1.

**Plate math / tonnage.** Tonnage er formateret med tusindtalsseparator og afrundet, ikke
trunkeret (VOL-01/K2 ved `:2152`). Korrekt.

---

## 7. Prioriteret action-tabel

| ID | Severity | Screen/Component | Problem | Specification | Success metric |
| --- | --- | --- | --- | --- | --- |
| **PSM-01** | **BLOCKER** | Ark · `SegmentedGridRow` valgt celle | Valgt tal måler 4,24:1 lys / **3,13:1 mørk**. Mørk falder under AA. Den kritiske variant ved siden af måler 6,46:1 / 8,44:1 — det flagede svar er tydeligt, det almindelige er ikke | Giv den normale markering samme konstruktion som den kritiske: en rolle-egen on-tint-farve der rydder 7:1 på sit eget fyld i begge temaer. Findes allerede i temaet: blå-800 i lys, blå-200 i mørk | ≥7:1 i begge temaer, målt på tokens og bekræftet i pixels. Ingen ændring af fyldfarven |
| **PSM-02** | **HIGH** | Ark · alle tre skalaer | Et tryk kan ikke fortrydes. `null` betyder "ikke rapporteret" og beskyttes eksplicit i koden — men et fejltryk gør `null` til en permanent falsk aflæsning uden vej tilbage. 4,4dp mellem de to RPE-bånd gør fejltryk sandsynlige | Genklik på den valgte celle sætter skalaen tilbage til ubesvaret. Samme haptik | Tryk 4 → tryk 4 igen → ingen celle fyldt; submit sender `null` |
| **PSM-03** | **HIGH** | Ark · `SegmentedGridRow` | Ingen selection-semantik. Cellerne er nøgne `clickable`-Bokse: TalkBack siger hverken hvad der er valgt, hvilken skala det hører til, eller at valgene er gensidigt udelukkende | Hver celle får radioknap-rolle og valgt/ikke-valgt tilstand; rækken grupperes under sin egen label, så skalaens navn annonceres én gang og ikke pr. celle | TalkBack læser "Sleep Quality, 4 af 5, valgt" på den valgte og "ikke valgt" på de øvrige. Skal verificeres med TalkBack tændt, ikke fra kode |
| **PSM-04** | MEDIUM | Ark · cellekanter | Kant og skillelinjer måler 2,53:1 / 2,26:1 mod fladen, under 3:1 for ikke-tekst. Kanten er det eneste der siger "fem separate mål"; fyldet bidrager 1,22:1 / 1,51:1 | Kontrollens ydre kant og cellernes skillelinjer skal rydde 3:1 mod arkets flade i begge temaer. `ControlBorder` findes allerede til netop dette og er ikke brugt her | ≥3:1 i begge temaer. Kontrollen skal stadig læses som ét felt, ikke fem knapper |
| **PSM-05** | MEDIUM | Ark · `incompleteSets`-linjen | Arkets eneste advarsel er sat som annotation: 12sp fed i `onSurfaceVariant`, ingen ikon, ingen signalrolle, samme farve som "Poor"/"Great". Den dækker det eneste uigenkaldelige på arket | Linjen får WARNING-rollen og et ikon, så mening ikke bæres af tekst alene, og placeres så den ikke kan forveksles med skalaernes hjælpetekst | Advarslen er visuelt adskilt fra hjælpetekst i begge temaer, ≥4,5:1, og bærer ikon + tekst |
| **PSM-06** | MEDIUM | Rapport · performance-kortet | Kortet kan rendere som overskrift over ingenting. `:1852` har en tom then-gren for `totalCompletedSets == 0`, og else-if kræver både `heroName` og `heroDelta`. Begge veje efterlader "e1RM vs Intensification Best" + "Block best is the fair comparison here." over en tom kasse | Kortet får en tom tilstand der siger hvorfor der ikke er noget at sammenligne, eller udelades helt når der ikke er en sammenligning at vise | Ingen kodesti kan producere et kort med overskrift og tom krop |
| **PSM-07** | MEDIUM | Rapport · `KpiBlock` | De to tal der skal aflæses på under to sekunder står 13,8dp fra hinanden lodret. LX26 fordeler slæk omkring værdiblokken for at flugte *labels* — det lykkes (0dp) — men labels er ikke det man læser | Værdiblokken forankres, så søskendefliser deler grundlinje. Slæk lægges under værdiblokken i stedet for omkring den | Duration- og Volume-tallenes underkant inden for 2dp af hinanden, målt på et screenshot. Labels må gerne miste deres flugt |
| **PSM-08** | LOW | Ark · sektionslabels | Bruger `colorScheme.primary`: 5,17:1 / **4,73:1**. Rapporten udskiftede præcis denne farve med `TextBlue` (8,72:1 / 9,65:1) i H2-#4 og igen i P15. Arket beholdt den farve to runder har forkastet | Sektionslabels bruger `TextBlue` som resten af flowet | 8,72:1 lys, 9,65:1 mørk. Ingen anden farveændring på arket |
| **PSM-09** | LOW | Rapport · flisetitler | Fire fliser, to konventioner: `KpiBlock` skriver sin label ordret ("Duration", "Volume", "Block PRs"), `RpeStatusKpiBlock` har "RPE MATCH" hårdkodet. Samme style, samme vægt, samme letterSpacing — kun versaliseringen skiller | Én konvention på tværs af de fire fliser | Alle fire flisetitler har samme versalisering på ét screenshot |
| **PSM-10** | LOW | Ark · bodyweight-feltet | Ordet "Optional" står som placeholder. M3 viser kun placeholder når feltet har fokus, så i hviletilstand — dér hvor man beslutter om feltet skal springes over — findes ordet ikke på skærmen. Bekræftet i ejerens billede: feltet siger kun "Bodyweight today (kg)". Det samme gælder usagt for alle tre skalaer | Valgfriheden fremgår i hviletilstand, for feltet og for skalaerne under ét | "Optional" eller tilsvarende er læsbart uden at røre feltet, på et screenshot af åbningstilstanden |

---

## 8. State-gaps

### Session Metrics-arket

| Tilstand | Fotograferet | Status |
| --- | --- | --- |
| Alle tre skalaer ubesvarede (**startilstanden**) | **Nej** | Målt på tokens: tom kontrol, ingen fyld. Kan ikke nås igen efter første tryk — se PSM-02 |
| Kritisk markering (sleep 1-2, stress 4-5) | Nej | Målt på tokens: 6,46:1 / 8,44:1. Består |
| `incompleteSets > 0` | **Nej** | PSM-05. Ejerens to captures havde begge 0 |
| `programName == null` | Nej | Undertitlen udelades. Ingen layoutrisiko |
| Bodyweight-feltet med fokus | Nej | Eneste tilstand hvor "Optional" er synlig — PSM-10 |
| "Discard survey?"-dialogen | Nej | Læst i kode; teksten navngiver konsekvensen korrekt |
| Stor tekst / font scale | **Nej** | Kolonnen scroller, så SAVE/CANCEL forbliver nåbare. Men se Åbne issues om `navigationBarsPadding()` |
| TalkBack | **Nej** | PSM-03 |

### Session Report

| Tilstand | Fotograferet | Status |
| --- | --- | --- |
| **Mørkt tema** | **Nej** | Målt på tokens. Ingen tekst under grænsen. Bør fotograferes i næste runde |
| `totalCompletedSets == 0` | Nej | **PSM-06** — overskrift over tom kasse |
| `heroName`/`heroDelta` null | Nej | Samme udfald som ovenfor |
| `hasRpeData == false` | Nej | Viser "—" og "No RPE". Læst i kode, ser korrekt ud |
| `isToday == false` | Nej | "Past session"-kortet. Teksten er præcis om hvad et forbi-datum ikke kan |
| `activePeriodization == null` | Nej | "No active program" |
| `!isLastSessionInWeek` | Nej | Læsbar chip uden ripple i stedet for ADVANCE. Rigtigt valg |
| `isLastWeekInBlock` | Nej | Labelen bliver "START <BLOK>" i stedet for "ADVANCE TO WEEK N" |
| EXPORT CSV's udfald | Nej | `onExport` går til ViewModel'en; feedback ved succes/fejl er ikke undersøgt i denne runde |
| Offline | Ikke relevant | Skærmen skriver kun til Room |

---

## 9. Verification plan

1. **PSM-01, PSM-04, PSM-08** lukkes på tokens plus pixelbekræftelse, ikke på øjemål. Mål mod
   det faktiske fyld (`#DBEAFE` lys / `#1E3A5F` mørk), ikke mod fladen.
2. **PSM-02** kræver en interaktion og altså enheden: tryk, tryk igen, ét screenshot der viser
   kontrollen tom.
3. **PSM-03** kan ikke verificeres fra kode. TalkBack skal tændes.
4. **PSM-05** og **PSM-06** kan ikke fremkaldes i ejerens data uden at ødelægge en session. De
   lukkes på tokens plus kodelæsning, og mærkes som sådan.
5. **PSM-07** lukkes på `ui-measure rhythm` over de to fliser, samme boks som i denne runde.
6. **Rapporten i mørkt tema** skal fotograferes næste gang enheden er fri, uanset hvilke ID'er
   der er lukket.

---

## 10. Åbne issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
| PSM-01 | ÅBEN | BLOCKER | Valgt tal 4,24:1 / 3,13:1 — mørk under AA | Builder implementerer |
| PSM-02 | ÅBEN | HIGH | Et tryk på en skala kan ikke fortrydes | Builder implementerer |
| PSM-03 | ÅBEN | HIGH | Ingen selection-semantik for TalkBack | Builder implementerer; verificeres med TalkBack |
| PSM-04 | ÅBEN | MEDIUM | Cellekanter 2,53:1 / 2,26:1 | Builder implementerer |
| PSM-05 | ÅBEN | MEDIUM | Advarsel om ulogede sæt sat som annotation | Builder implementerer |
| PSM-06 | ÅBEN | MEDIUM | Performance-kort kan rendere som overskrift over tomhed | Builder implementerer |
| PSM-07 | ÅBEN | MEDIUM | KPI-tallene 13,8dp ude af flugt | **Ejerens valg** — bytter labels' flugt for tallenes |
| PSM-08 | ÅBEN | LOW | Sektionslabels bruger den farve to runder har forkastet | Builder implementerer |
| PSM-09 | ÅBEN | LOW | To versaliseringskonventioner på fire fliser | **Ejerens valg** — hvilken vej |
| PSM-10 | ÅBEN | LOW | "Optional" er usynlig i hviletilstand | **Ejerens valg** — ordlyd |
| PSM-N1 | NOTE | — | Arkets scrollende Column har ingen `navigationBarsPadding()`, i modsætning til `CustomProgressionBottomSheet.kt:386`. Målt 23,6dp fri i den fotograferede tilstand, så den klipper ikke nu. Samme konstruktion klippede i Planned Volume i sidste runde | Builder: tag den med når arket alligevel røres |
| PSM-N2 | NOTE | — | `SegmentedGridRow` har cellekroppen duplikeret i to blokke med en "keep the two blocks in sync"-kommentar. Fire af de ti fund herover skal rettes to steder | Builder: overvej at samle den, ellers ret begge |
| PSM-N3 | NOTE | — | Kommentaren ved `:2014` påberåber sig WCAG's store-tekst-tier for `titleMedium`. Temaets `titleMedium` er 16sp, ikke M3's 22 — den er ikke stor tekst. Målingen (5,17:1) rydder 4,5:1 alligevel, så der er intet fund, men begrundelsen er forkert | Builder: ret kommentaren når filen røres |
| PSM-N4 | STÅENDE | — | Kort mod baggrund 1,08:1 / 1,27:1, `CardHairline` 2,14:1 / 2,54:1 — under 3:1. Tokenets egen kommentar kalder det bevidst ("synlig, ikke hård") | Ikke genåbnet i denne runde |
