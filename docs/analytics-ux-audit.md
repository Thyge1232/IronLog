# UX-audit — ANALYTICS-skærmen (2026-08-11)

ID-præfiks `AX` for ikke at kollidere med `A1–E4` i `docs/analytics-audit.md`
(2026-08-07, som var en tal-/beregningsaudit) eller `R1–R10` / `P1–P10`.

## Kilder

Screenshots, fysisk telefon, 1080×2400, light theme, portrait. Ligger i
scratchpad (ikke i `docs/screenshots/` — den mappe ejes af reviewer-agenten):

- `a-top.png` — 4 uger, top (ScopeCard → Strength-kortets legend)
- `analytics-02.png` — 4 uger, midt (Strength-bund, Form Gap, Volume)
- `a-bottom.png` — 4 uger, bund (Readiness, Whole-Body Balance)
- `p-3m-top.png` — 3 måneder, top
- `p-1y-top.png` — 1 år, top
- `p-1y-mid.png` — 1 år, bund

Kode læst fra disk som supplerende evidens: `AnalyticsScreen.kt`,
`AnalyticsViewModel.kt`, `ReadinessAdvisor.kt`, `AnalyticsRepository.kt`,
`AxisScale.kt`, `Theme.kt`, `IndustrialSectionCard.kt`.

Alle kontrast- og størrelsestal er MÅLT med `ui-measure`-skillen. Ingen er
estimeret. Densitet 2,75 px/dp.

**Ikke dækket:** dark theme er ikke fotograferet (kontrasttallene nedenfor er
beregnet på tokens for begge temaer, men layoutet er kun set i light).

## 0. Input-status

- Theme: light · Orientering: portrait · Tilstand: default, med reelle data
- Evidenskonfidens: HØJ for alt med et ID nedenfor
- Blockers: ingen

## 1. Executive summary

**Egnethedsscore: 3/5** — fungerer, men bremser løfteren mærkbart.

Diagrammerne er den stærke del: akserne er gennemtænkte, tomtilstandene er
specifikke og ærlige, heatmappen har tre uafhængige kanaler (længde, farve,
tal), og hver eneste kontrast jeg målte består AA med god margin — den
dårligste er 6,24:1 mod et krav på 4,5:1.

Den svage del er den ene ting skærmen findes for: dommen øverst. Den er
selvmodsigende i to ud af tre perioder. Score 3 og ikke 4 skyldes AX1 alene;
resten af skærmen er 4-niveau.

**De tre vigtigste:**

1. **AX1** — verdict-overskriften og tallet i sætningen under den kommer fra to
   forskellige statistikker og modsiger hinanden på 4 uger og 3 måneder.
2. **AX2** — farven og ordet er uenige på 1 år: "PROGRESSING" i advarselsamber
   over tre grønne KPI'er.
3. **AX4** — første graf-pixel ligger 92% nede i første skærmbillede. Skærmen
   åbner på navigation og en dom, ikke på data.

**Hurtige gevinster:** AX7 (legend-symboler i Form Gap), AX6 (fjern den
duplikerede sætning), AX9 (topbjælkens undertekst).

## 2. Fund

### AX1 — Dommen og tallet under den er to forskellige beregninger · CRITICAL

**Observation.** Samme øvelse (Bench Press), tre perioder, aflæst direkte:

| Periode | Vol Δ | 1RM Δ | Overskrift | Tone |
|---|---|---|---|---|
| 4 uger | −9,2% | **−8,1 kg** | **PROGRESSING** — block is working | grøn |
| 3 mdr | −23,2% | **+6,2 kg** | **REGRESSING** — peak down, form intact | amber |
| 1 år | +31,5% | +20,9 kg | PROGRESSING — hold the line | amber |

Prosaboksen på 4 uger lyder ordret: "1RM -8.1kg over 4w (-9% volume). Block is
working." På 3 måneder: "1RM +6.2kg over 12w, but Form Gap is only 1.1% — your
working form is holding."

De to øverste rækker er hinandens spejlbillede. 1RM falder → PROGRESSING.
1RM stiger → REGRESSING.

**Årsag (læst fra koden, ikke gættet).** Ordet og tallet har to kilder:

- Ordet kommer fra `StagnationStatus`, som `AnalyticsRepository.detectStagnation`
  udleder af **gennemsnittet** af daglige top-sæt-e1RM i det seneste vindue mod
  det foregående, udtrykt i **procent**
  (`AnalyticsRepository.kt:386-390`).
- Kilotallet i samme sætning kommer fra
  `comparePeriodsForExercise().oneRMChange`, som er forskellen mellem de to
  vinduers **peak**-e1RM, i **kg** (`AnalyticsViewModel.kt:740`).

Middelværdi mod spidsværdi. De divergerer præcis når fordelingens form ændrer
sig — hvilket er hele pointen med en blok: arbejdssættene bliver tungere
(middel op) mens man holder op med at tage tunge singler (peak ned).
Det er ikke en sjælden kant, det er en akkumuleringsblok.

`ReadinessAdvisor.verdictFor` får begge tal og sætter dem i én sætning uden at
kontrollere at de peger samme vej (`ReadinessAdvisor.kt:52, 59-69`).

**Anbefaling.** Vælg én statistik til begge halvdele af sætningen. Peak er
den rigtige for en styrkeløfter, men det er et fagligt valg — spørg brugeren.
Og indsæt en gate: hvis ordet og fortegnet på kilotallet er uenige, må
overskriften ikke være PROGRESSING. `INSUFFICIENT_DATA`-branchen findes
allerede som model for "sig hellere ingenting".

**Acceptkriterium.** For hver af de tre perioder, på ét screenshot hver:
overskriftens ord og fortegnet på 1RM-tallet i prosaboksen peger samme vej.

### AX2 — Tonen modsiger sit eget ord · MAJOR

**Observation.** 1 år: overskriften siger PROGRESSING; strip og prosaboks er
ambergule (advarsel); ikonet er et speedometer; alle tre KPI-tal er grønne
(+31,5%, +20,9 kg, 0,8%). Fire kanaler, to modsatte budskaber.

**Årsag.** `ReadinessAdvisor.kt:61-64`: `PROGRESSING` + `volumeChange > 10`
giver `ReadinessTone.WARN`. Intentionen er "du fremgår, men på meget volumen" —
den nuance findes bare ikke i farven, som kun kan sige "advarsel".

**Anbefaling.** Advarslen hører til på volumen-KPI'en, ikke på statusstrimlen.
Lad strimlen følge ordet (PROGRESSING → GOOD), og lad "høj volumen" være en
separat markør på Vol-tile'en. Alternativt en fjerde tone.

**Acceptkriterium.** Ingen tilstand hvor strimlens ord er PROGRESSING og
strimlens farverolle er WARNING eller DANGER.

### AX3 — KPI-farven læser dommen, ikke tallet · MAJOR

**Observation.** På 4 uger står "−9.2%" og "−8.1kg" i almindelig sort. På 3
måneder står "−23.2%" i orange. Begge er negative; kun den ene advarer.

**Årsag.** `kpiDeltaColor` (`AnalyticsScreen.kt:1263-1277`) vælger rolle ud fra
`verdict.tone`. Med tone GOOD falder et negativt delta i `else`-grenen og
bliver NEUTRAL — altså fuld `onSurface`. Tallets eget fortegn har ingen stemme
når dommen er positiv.

Det er den samme fejlklasse som AX1: farven er afledt af dommen i stedet for af
det tal den farver. Bemærk at pilene i labelen (`Vol ▼`, `1RM ▼`) derimod
kommer fra tallet — så label og farve på samme tile er uenige.

**Anbefaling.** Farv tallet efter dets eget fortegn og retning
(`signalRoleForDelta` findes allerede i `Theme.kt` og har præcis den
`higherIsBetter`-parameter det kræver). Lad dommen farve strimlen, ikke tallene.

**Acceptkriterium.** Screenshot af 4 uger hvor `−8.1kg` ikke er sort.

### AX4 — Første skærmbillede indeholder ingen data · MAJOR

**Observation, målt på `a-top.png`.** Indholdsviewporten mellem topbjælke og
bundnavigation er 1808 px = 657 dp.

| Element | Slut-y | Andel af viewport |
|---|---|---|
| ScopeCard | 660 px | 24% |
| Gruppeoverskrift | 828 px | 33% |
| Coach's Corner | ~1590 px | **40% alene** |
| Første grafkorts overkant | 1603 px | 76% nede |
| Første graf-pixel | 1882 px | **92% nede** |

Plotarealet i det første diagram ligger helt under folden. Coach's Corner fylder
263 dp for én dom og tre tal.

**Analyse.** Progressive disclosure siger det modsatte af det der sker her:
navigationen (vælg øvelse, vælg periode) er permanent og fylder toppen, mens
indholdet er skubbet ud af syne. Kombineret med AX1 betyder det at det eneste
man kan se uden at scrolle, er den del der ikke kan stoles på.

**Anbefaling.** ScopeCard hører i topbjælken eller i en sticky, kollapset form
— den er allerede repræsenteret dér som tekst (se AX9). Coach's Corners to
bokse bør være én (se AX6). Mål: første grafs plotareal begynder inden 60% af
viewporten.

### AX5 — Nederste tredjedel reagerer ikke på periodevalget · MAJOR

**Observation.** Whole-Body Balance er byte for byte identisk på 4 uger og 1 år
(Back 9/14 ▼2, Quads 4/9 ▼3, Chest 8/9 –, … Glutes 0/7 ▼4). Det er by design:
kortet følger rotationen, ikke perioden. Gruppeoverskriften
"WHOLE BODY · ROTATION DAY x/y" siger det — men den ligger ~4 skærmbilleder
over kortet når man læser det.

**Analyse.** Gulf of Evaluation. Løfteren trykker "1 år", scroller ned, og ser
tal der ikke ændrede sig. Den eneste forklaring blev scrollet forbi for længe
siden. Systemstatus skal stå hvor konsekvensen ses.

**Anbefaling.** Flyt vinduesangivelsen ind i kortets egen undertekst — den
findes næsten allerede der ("Hard sets so far this rotation, vs your weekly
target over 8 days"), den mangler bare at sige *at perioden ikke gælder her*.
Én sætning: "Rotationen, ikke den valgte periode."

**Acceptkriterium.** Ét screenshot af Whole-Body Balance hvor kortet selv siger
hvilket vindue det dækker, uden at gruppeoverskriften er synlig.

### AX6 — To bokse, samme farve, samme ikon, samme sætning · MAJOR

**Observation.** Strimlen siger "PROGRESSING — block is working". Prosaboksen
lige under siger "… (-9% volume). **Block is working.**" Samme tint, samme
↗-ikon i to størrelser (20 dp og 28 dp), samme ord.

**Målt:** tinten er `SignalGreen @ 0.12` over `surface` = **1,14:1** mod kortets
egen flade i light, 1,16:1 i dark. Amber: 1,10:1 light, 1,24:1 dark. WCAG 1.4.11
kræver 3:1 for en ikke-tekstlig grænse der bærer betydning. De to bokse er
altså knap adskilt fra kortet *og* ikke adskilt fra hinanden.

**Analyse.** Squint-testen samler dem til én grøn blok med to ikoner. Von
Restorff: gentagelse fjerner fremhævelse. Det ord løfteren skal fange på under
to sekunder står to gange og bliver derfor ikke fanget hurtigere.

**Anbefaling.** Én boks. Overskriften som `labelLarge` bold, prosaen som
`bodyMedium` under den, ét ikon på 28 dp. Slut prosaen uden at gentage
overskriftens sidste sætning — `ReadinessAdvisor` bygger begge strenge samme
sted, så det er ét sted at rette.

### AX7 — Form Gaps legend viser prikker for streger · MAJOR

**Observation.** Form Gap-kortets tre legend-symboler er alle runde prikker.
Diagrammet under tegner én massiv 3 dp linje og to stiplede (1,5 dp og 1,0 dp).
Ingen af de tre symboler matcher det de navngiver.

**Årsag.** `AnalyticsScreen.kt:697-699` udelader `style`-argumentet, og
`LegendItem` defaulter til `LegendStyle.Dot` (`AnalyticsScreen.kt:1711`).
Strength-kortet (`515-527`) og Readiness-kortet (`975-981`) sender alle tre
eksplicit. Form Gap er det eneste kort hvor legenden lyver.

**Analyse.** Farveblindhedssikkerhed. De to tærskler er `FatigueThreshold3` og
`FatigueThreshold7` — to brune/ravfarvede nuancer få grader fra hinanden. I
diagrammet skiller de sig ad på stiplingens tykkelse; i legenden er den kanal
kastet væk, og der er kun farve tilbage til at skelne "1 rep nede" fra "2 reps
nede".

**Anbefaling.** `SolidLine` til Form Gap, `DashedLine` til begge tærskler.
Ren tilføjelse af tre argumenter.

**Acceptkriterium.** Screenshot af Form Gap-kortet hvor hvert legend-symbol har
samme form som sin serie.

### AX8 — Øvelseslisten skifter størrelse med perioden · MAJOR

**Observation.** Samme række, tre perioder: "26 exercises" · "43 exercises" ·
"62 exercises".

**Årsag.** `AnalyticsViewModel.kt:577` filtrerer listen til øvelser trænet i
den valgte periode (`sessionCount > 0`, plus den valgte).

**Analyse.** To problemer i ét. Kosmetisk læses tallet som en egenskab ved
biblioteket og ændrer sig uforklarligt. Funktionelt er det en fælde: en øvelse
du lavede for seks uger siden kan ikke vælges på 4-ugers-visningen, og intet på
skærmen siger hvorfor. Løfteren tror øvelsen mangler.

**Anbefaling.** Enten mærk tallet ("26 trænet i perioden") eller vis hele
biblioteket med et tomt-tilstands-hint på dem uden data i perioden. Det andet
er bedre — det fjerner fælden i stedet for at forklare den.

### AX9 — Topbjælkens undertekst er fire chunks og brækker · MINOR

**Observation.** "Bench Press · 4 weeks · W29–W33 · Jul 13–Aug 11" ombrydes til
to linjer med "11" alene på anden linje. På 1 år: "'26" alene.

**Analyse.** Millers ~4 chunks er ramt af *chrome*, ikke af data. Og alt
sammen står allerede andre steder i første viewport:

| Fakta | Antal forekomster i første skærmbillede |
|---|---|
| "Bench Press" | **4** (undertekst, ScopeCard, gruppeoverskrift, Coach's eyebrow) |
| Perioden | **3** (undertekst, valgt chip, Coach's trailing) |

**Anbefaling.** Underteksten reduceres til datovinduet alene — det ene fakta
der ikke står andre steder. Øvelse og periode er allerede synlige som
kontroller 100 dp længere nede.

### AX10 — Målstregen i heatmappen er uforklaret · MINOR

**Observation.** Hver bjælke har en 2 dp mørk lodret streg nær højre kant.
Kortets undertekst forklarer `▲▼`, men ikke stregen.

**Analyse.** Koden (`AnalyticsScreen.kt:1839-1848`) er gennemtænkt: stregen er
målet, og sporet skaleres til `max(target, hardSets)` så en overopfyldt muskel
viser sit overskud i stedet for at klippe. Det er en ægte formkanal for
farveblinde. Den virker bare kun hvis man ved hvad den er — og med alle ti
muskler under målet står stregen i samme x på hver række og ligner en
sporafslutning.

**Anbefaling.** Tilføj "· streg = mål" til undertekstens legende-halvdel.

## 3. Målt og fundet i orden

Skrevet ned så det ikke bliver "auditeret" igen:

| Måling | Light | Dark | Krav |
|---|---|---|---|
| Statusstrimmel, amber tekst | 6,46:1 | 8,44:1 | 4,5:1 |
| Statusstrimmel, grøn tekst | 6,24:1 | 8,63:1 | 4,5:1 |
| Prosaboksens brødtekst | 16,16:1 | 12,80:1 | 4,5:1 |
| Kortenes undertekst | 10,31:1 | 6,86:1 | 4,5:1 |

Desuden: heatmappen har tre uafhængige kanaler; delta-pilene er bevidst ikke
farvekodede med en holdbar begrundelse i koden; tomtilstandene navngiver den
konkrete årsag ("Form Gap needs about 8 weeks") frem for at sige "ingen data";
`isLoading` bliver faktisk vist. Akserne på alle tre diagrammer er ensartede.

## 4. Prioriteret action-tabel

| ID | Problem | Princip | Severity | Måltilstand |
|---|---|---|---|---|
| AX1 | Ord og kg-tal fra to statistikker | Gulf of Evaluation | Critical | Én kilde; gate mod modstrid |
| AX2 | PROGRESSING i advarselsfarve | Nielsen: konsistens | Major | Ord og rolle enige |
| AX3 | KPI-farve læser dommen | Feedback | Major | Farve fra tallets fortegn |
| AX4 | Ingen data i første skærm | Progressive disclosure | Major | Plot inden 60% |
| AX5 | Bund reagerer ikke på periode | Systemstatus | Major | Kortet siger sit vindue |
| AX6 | To bokse, samme sætning | Von Restorff | Major | Én boks, ét ikon |
| AX7 | Legend viser prikker for streger | Farveblindhed | Major | Form matcher serie |
| AX8 | Liste skifter med periode | Fejlforebyggelse | Major | Hele biblioteket |
| AX9 | Undertekst brækker, 4 chunks | Miller | Minor | Kun datovindue |
| AX10 | Målstreg uforklaret | Signifier | Minor | Nævnt i legenden |

## 5. Trufne beslutninger (2026-08-11, af brugeren)

Skrevet ned fordi næste agent ikke har samtalen.

- **AX1 → middelværdi.** Verdict-ordet OG kg-tallet skal begge følge
  gennemsnittet af daglige top-sæt-e1RM (samme grundlag som EMA-trendlinjen og
  Form Gap). Peak-varianten blev fravalgt. Følge: KPI-tile'en kan ikke længere
  hedde "1RM", for tallet er ikke længere din bedste.
- **AX2 → behold amber.** "Fremgang på høj volumen" bliver ved med at være en
  advarsel på statusstrimlen. I stedet ændres ORDET, så det ikke længere er
  rent positivt.
- **AX3** — ingen åben beslutning; farven skal følge tallets eget fortegn.

### Fund tilføjet under planlægningen

- **AX11 (MINOR).** Statusstrimlens tekstbudget er målt til ~35 tegn før
  ellipsis (`maxLines = 1`). To eksisterende strenge overskrider det allerede:
  "REGRESSING — transient, deload to restore" (41) og
  "HIGH FATIGUE (>7%) — monitor recovery" (37). Ingen af de to tilstande er
  fotograferet, så afkortningen er udledt, ikke set.
- **AX12 (MAJOR).** Volumen-tallet har samme problem som AX1: de −9,2% på
  skærmen kommer fra `getPeriodSummaryForExercise`, mens den volumen dommen
  faktisk brugte er `detectStagnation`s ugenormaliserede vinduer. Begge
  input til dommen afviger altså fra begge viste tal. Konsekvens for planen:
  rettelsen er ikke "vælg middel frem for peak", men "beregn dommen af de tal
  kortet viser".

## 6. Verifikation af AX1–AX3 + AX11 (2026-08-11, på enheden)

Bench Press, alle tre perioder, ét screenshot hver (`v-4w.png`, `v-3m.png`,
`v-1y.png` i scratchpad). 455 unit-tests, 0 fejl.

| Periode | Overskrift | Vol | Trend | Farver |
|---|---|---|---|---|
| 4 uger | MORE VOLUME — trend flat | +5,0% ▲ grøn | −2,0 kg ▼ **rød** | amber |
| 3 mdr | VOLUME DOWN — strength holding | −23,2% ▼ **rød** | +1,4 kg ▲ **grøn** | amber |
| 1 år | PROGRESSING ON HIGH VOLUME | +31,5% ▲ grøn | +23,9 kg ▲ grøn | amber |

Acceptkriteriet er opfyldt i alle tre: overskriftens ord peger samme vej som
fortegnet på tallet under den, og hver tiles farve peger samme vej som dens
egen pil. AX3 er synlig som den røde −2,0 kg, der før stod i almindelig sort.

### Tallene der flyttede sig, og hvorfor

| Periode | Vol før → efter | 1RM/Trend før → efter |
|---|---|---|
| 4 uger | −9,2% → **+5,0%** | −8,1 kg → −2,0 kg |
| 3 mdr | −23,2% → −23,2% | +6,2 kg → +1,4 kg |
| 1 år | +31,5% → +31,5% | +20,9 kg → +23,9 kg |

Kg-tallene ændrer sig overalt, som ventet: de er trend-deltaer nu, ikke
peak-deltaer.

Volumen ændrer sig kun på 4 uger. De to volumenberegninger giver identiske tal
på 12 og 52 uger, hvilket udelukker at de måler forskellige ting. Forskellen er
vinduerne: `comparePeriodsForExercise` sætter `previousEnd = currentStart`, så
grænsedagen tælles i BEGGE vinduer, mens `detectStagnation` eksplicit
sætter `olderEnd = recentStart.minusDays(1)`. Præcis den overlapsfejl er
tidligere rettet i `detectStagnation` og aldrig i `comparePeriods` — se
kommentaren ved `AnalyticsRepository.kt:364-367`. Ved 4 uger er en enkelt
bænkdag på grænsen stor nok til at vende fortegnet; ved 12 og 52 uger drukner
den. **Det viste tal er nu det rettede.**

`comparePeriodsForExercise` bærer stadig overlappet for `intensityChange`,
som Coach's Corner ikke viser. Åbent punkt, ikke rettet her.

## 7. Verifikation af AX4–AX10 (2026-08-11, på enheden)

Screenshots i scratchpad: `x-4w-top.png`, `x-picker.png`, `x-fg3.png`,
`x-formgap.png`. 455 unit-tests, 0 fejl (uændret — AX4–AX10 er layout og
tekst, ingen ny logik).

### Beslutninger truffet af brugeren

- **AX4 → slank chip-række.** Øvelsesrækken flyttet op i den pinnede header;
  periode-chipsene står som en nøgen række uden kort.
- **AX8 → hele biblioteket.** Listen filtreres ikke længere af perioden.

### AX4 — målt før og efter

Målt med `ui-measure rhythm` på `a-top.png` (før) og `x-4w-top.png` (efter).
Viewport = mellem pinnet header og bundnavigation.

| | Før | Efter |
|---|---|---|
| Viewport | 1808 px (657 dp) | 1689 px (614 dp) |
| Første grafkorts overkant | 76% | **56%** |
| Første graf-pixel | 92% | **73%** |
| Grafens plotareal synligt uden scroll | nej, intet af det | **hele det, inkl. x-akse** |

Den pinnede række koster 43 dp viewport permanent og vinder mere end det
tilbage fra kortet den erstatter.

**Acceptkriteriet på 60% for plotarealet er IKKE nået** — 73%. Det kriterium
var sat for højt for indholdet: Coach's Corner fylder stadig 252 dp, og
Strength-kortets egen header (titel, PR-linje, legend) er 100 dp før første
plot-pixel. Det brugervendte mål er til gengæld nået fuldt ud: hele det første
diagram med akse er synligt uden at scrolle, hvor intet af det var før.

AX6 sparede mindre end anslået — 11 dp, ikke 45. Boksene blev slået sammen,
men verdict-teksten er samtidig blevet længere (tre linjer mod to), så
sammenligningen er ikke ren. Gevinsten kom fra ScopeCard (100 dp) og den
fjernede gruppeoverskrift (51 dp).

### De øvrige

| ID | Verificeret på skærmen |
|---|---|
| AX5 | Whole-Body Balance siger nu "· not the selected period" i sin egen undertekst |
| AX6 | Én boks, ét 28 dp-ikon, overskrift og prosa i samme flade |
| AX7 | Form Gap-legenden: massiv linje til serien, stiplet til begge tærskler |
| AX8 | "26/68 with data" i arkets header; hele biblioteket i gitteret; utrænede markeres "no data" |
| AX9 | Underteksten er "W29–W33 · Jul 13–Aug 11" på ÉN linje — ingen forældreløs "11" |
| AX10 | "· line = target" står i heatmappens undertekst |

## 8. Runde 2 — nye fund på den ændrede skærm (2026-08-11)

Kilder: `d-top.png`, `d-3m-v2.png` (dark theme, fotograferet for første gang),
`x-picker.png`, `x-fg3.png`. ID'erne fortsætter fra AX11/AX12.

### Lukket i samme runde

**AX13 (MAJOR) — verdict-prosaen havde ingen længdegrænse.** Brugeren så det
på 3-måneders-visningen: fem linjer. Målt over alle tretten grene, renderet:
fire lå på 114, 132, 160 og 172 tegn mens de øvrige ni lå mellem 46 og 105.
To af de fire var mine egne fra AX1. Boksen bad altså om to linjers
opmærksomhed i én tilstand og fem i en anden, uden nogen regel for hvilken.

Rettet: budget på 115 tegn renderet (inkl. fatigue-frasen, som er det længste
en gren nogensinde bliver), håndhævet af to tests — ét loft og én spredning.
Længste gren 172 → **99**, spredning 126 → **42**. `fatiguePhrase` forkortet
fra " with high fatigue (Form Gap 7.4%)" til " with high fatigue (7.4%)".

### Åbne

**AX14 (MAJOR) — y-akse-labels er ikke runde tal ved 5 kg-step.**
3-måneders-strengthkortet viser 142 · 147 · 152 · 157 · 162. Afstanden er 5,
men ingen af værdierne er et multiplum af 5. 4-ugers-kortet viser 144…156 ved
step 2 og ser korrekt ud — men kun fordi rækkeviddens bund tilfældigvis var
lige.

`AxisScale.snapRange` er IKKE årsagen: `(floor(min/step) - 1) * step` giver et
multiplum for enhver input (efterprøvet for min = 142,1 / 145,0 / 147,3 /
149,9 → 135 / 140 / 140 / 140). Årsagen er dermed Vicos
`VerticalAxis.ItemPlacer.step`, som placerer fra et andet udgangspunkt end
range-providerens minimum. Det er samme fejlklasse som den `AxisScale`-kommentar
allerede beskriver for Form Gap-aksen, bare på det andet led.

**AX15 (MAJOR) — filter-chippens kant er under 3:1 i begge temaer.**
Målt mod fladen bagved: 1,24:1 i light, 1,86:1 i dark (WCAG 1.4.11 kræver 3:1
for en ikke-tekstlig grænse). Labelen selv er fin (8,70:1 / 7,55:1), så chippen
kan læses — det er afgrænsningen der siger "dette er en kontrol", der mangler.

Fejlen er IKKE ny, men AX4 flyttede den: før stod chipsene på `surface` inde i
ScopeCard (1,47:1 light / 1,69:1 dark), nu står de på `background`. Light blev
altså marginalt værre, dark marginalt bedre. Begge var under kravet før og er
det stadig.

**AX16 (MINOR) — øvelsesvælgeren bruger ikke `IronLogSheetHeader`.**
Komponenten har tre forbrugere (`AiExportScreen`, `EditExerciseScreen`,
`ExerciseLibraryScreen`) og blev lavet netop for at give hvert ark en synlig
vej ud. `AnalyticsExercisePickerSheet` har kun en titelrække uden luk-knap,
selvom den er samme slags ark som `ExerciseLibraryScreen:1042`.

**AX17 (MINOR) — gitteret er stadig låst til 400 dp.** Med AX8 gik listen fra
26 til 68 elementer i samme `heightIn(max = 400.dp)`. Loftet var rimeligt for
26; for 68 er det et lille vindue. Konsekvens af en rettelse, ikke en gammel
fejl.

**AX18 (MINOR) — Coach's Corners eyebrow gentager nu den pinnede række.**
"Bench Press" står i den pinnede header og igen ~250 px nede som eyebrow,
begge synlige samtidig. Det samme gælder perioden: den valgte chip og kortets
trailing-label. AX9 fjernede to af fire forekomster; disse to er tilbage og er
først blevet redundante af AX4.

**AX19 (MINOR) — heatmappens undertekst er nu fire linjer.** AX5 og AX10 blev
begge løst ved at forlænge den samme sætning, som nu er skærmens tætteste
tekstblok. Rettelserne var rigtige; leveringsformen bør nok være en legende
frem for prosa.

## 9. Verifikation af AX14–AX19 (2026-08-11, på enheden)

Screenshots i scratchpad: `y-ax14.png`, `y-picker.png`, `y-heatmap.png`.
457 unit-tests, 0 fejl (uændret — de seks er layout, farve og komponentbrug).

| ID | Verificeret |
|---|---|
| AX14 | Aksen viser 140 · 145 · 150 · 155 · 160 · 165 · 170 **umiddelbart efter periodeskiftet**, uden at navigere væk |
| AX15 | Uvalgte chips har en synlig kant i begge temaer |
| AX16 | ✕ i arkets header |
| AX17 | Gitteret fylder arket — 16 kort synlige mod ~12 før |
| AX18 | Coach's Corner har hverken eyebrow eller periode-label |
| AX19 | Underteksten er 2 linjer sætning + 1 linje nøgle, nøglen visuelt adskilt |

### AX14 — diagnosen, målt

Ikke gættet. Instrumenteret med en `Log.d` på `yStep`, installeret, aflæst i
logcat, log fjernet igen:

```
range=(146.7058, 152.56926) yStep=2.0     <- 4 uger
range=(145.18002, 163.71971) yStep=5.0    <- 3 måneder
```

Vicos `DefaultVerticalAxisItemPlacer` linje 158 sætter labels på
`minY + k · step` og ganger kun det ønskede step op med et heltal. Alle labels
er derfor runde, så længe `minY` er et multiplum af steppet — hvilket
`AxisScale.snapRange` garanterer. Det holdt bare kun inden for én komposition:
ved skiftet beholdt hosten rækkevidden snappet til det GAMLE step (multiplum
af 2 = 142) mens aksen allerede brugte det nye (5). Derfor 142 · 147 · 152 ·
157 · 162 — rund afstand, intet rundt tal.

Rettet med `key(yStep)` om `CartesianChartHost`, så hele hosten bygges forfra
når steppet skifter. Hverken `snapRange` eller placeren var forkerte.

### AX15 — blast radius

Rettelsen ligger i `ChipColors.kt` og rammer **hver FilterChip i appen**, ikke
kun analytics. Det er med vilje: fejlen var i den delte komponent. Målt kant
før → efter, mod begge flader chippen kan stå på:

| | Før (`outlineVariant`) | Efter (`SlateGray`) |
|---|---|---|
| Light, på background | 1,12:1 | **4,08:1** |
| Light, på surface | 1,21:1 | **4,83:1** |
| Dark, på background | 1,31:1 | **3,96:1** |
| Dark, på surface | 1,19:1 | **3,60:1** |

`SlateGray` fandtes allerede (tilføjet af FIX-P08-B); ingen ny token.

### AX4 igen

AX18 gjorde Coach's Corner mindre, så tallene flyttede sig endnu en gang:

| | Oprindeligt | Efter AX4 | Efter AX18 |
|---|---|---|---|
| Første grafkorts overkant | 76% | 56% | **53%** |
| Første graf-pixel | 92% | 73% | **69%** |

Det NÆSTE korts titel er nu også synlig i første viewport. 60%-kriteriet for
plotarealet er stadig ikke nået, men afstanden er halveret to gange.

## 10. Runde 3 — de to lukkede state-gaps (2026-08-11)

Kilder: `f13-top.png`, `f13-heatmap.png` (font scale 1.30), `prompt-2.png`
(rigtig AI-prompt, genereret og læst i appen). Enheden er sat tilbage:
font_scale 1.0, night mode no.

**AX23 (MAJOR) — skærmen og AI-exporten er uenige om styrketendensen.**
Samme løft, samme 4-ugers vindue, samme dag:

| Overflade | Tal | Dom |
|---|---|---|
| Analytics-skærmen | −2,0 kg | MORE VOLUME — trend flat |
| AI-prompten | −2,6 kg | PLATEAU (within ±2.5% noise) |

Årsagen er vinduerne, ikke statistikken: skærmen tager middel af ALLE daglige
top-sæt i det seneste vindue mod det foregående; exporten tager middel af de
første 3 sessioner mod de sidste 3 og kasserer alt midtimellem
(`AiReportEngine.kt:664-670`). Begge hedder "strength trend".

Bemærk: AX1 gjorde dem **tættere**, ikke fjernere. Før viste skærmen
peak-deltaet −8,1 kg mod exportens −2,6; nu er det −2,0 mod −2,6. Afstanden
gik fra 5,5 kg til 0,6 kg. Men de er stadig to tal og to domme.

Dertil en ren etiketfejl: sektionens overskrift er
`### STRENGTH TRENDS (Max e1RM)` mens dens egen metodenote to linjer nede
siger `[mean of first 3 vs last 3 of 8 sessions]`. Overskriften er forkert,
ikke tallet.

**AX20 (MAJOR) — KPI-underetiketterne kolliderer ved font scale 1.30.**
De tre `sublabel`-tekster i `KpiTile` står i en `SpaceEvenly`-række uden
breddebegrænsning og løber sammen uden mellemrum:
`vs prev 4wvs prev 4wlatest · vs` — og "baseline" er skåret helt væk. Det
læses som én ulæselig streng.

**AX21 (MAJOR) — heatmappens muskelnavn brækker ved 1.30.**
`MuscleHeatmapRow` sætter `Modifier.width(90.dp)` på labelen. Ved 1.30
ombrydes "Hamstrings" til "Hamstring / s", rækken bliver dobbelt så høj, og
bjælken står ikke længere ud for sit eget navn.

**AX22 (MINOR, app-dækkende) — bundnavigationens labels brækker ved 1.30.**
"ANALYTIC S" og "PROGRAM S" med et forældreløst S på anden linje. Ikke
analytics-specifikt; ligger i bundnavigationen.

## 11. Verifikation af AX20–AX25 (2026-08-11, på enheden)

Screenshots: `marker2.png`, `w13-heat.png`, `prompt-after2.png`.
457 tests, 0 fejl. Enheden sat tilbage: font_scale 1.0, lyst tema.

| ID | Verificeret |
|---|---|
| AX20 | Tre adskilte captions ved 1,30; "baseline" ombrudt til egen linje |
| AX21 | "Hamstrings" på én linje, bjælken ud for sit eget navn |
| AX22 | Fem nav-labels på én linje ved 1,30 |
| AX23 | Se nedenfor |
| AX24 | Boblen viser begge linjer: `W30 · Est. 1RM 146.7 kg` / `EMA Trend 149.8 kg` |
| AX25 | Alle syv akse-labels, fuld plothøjde |

### AX23 — før og efter i en rigtig prompt

```
FØR:   - Bench Press: 151.6 → 149.0kg → PLATEAU (-2.6kg, -1.7%)
         [mean of first 3 vs last 3 of 8 sessions]

EFTER: - Bench Press: 150.6 → 149.3kg → PLATEAU (-1.3kg, -0.9%)
         [mean of first 4 vs last 4 of 8 sessions]
```

Alle otte sessioner tælles nu. Skærmen siger −2,0 kg (mod forrige periode),
exporten −1,3 kg (start mod slut af dette vindue) — samme estimator, to
vinduer, og begge overflader siger hvilket.

### AX25 — en regression jeg selv lavede

AX24's `lineCount = 4` udløste den. `DefaultCartesianMarker.updateLayerMargins`
reserverer `label.getHeight()` i toppen af plottet ved den default
`LabelPosition.Top`, og `getHeight` polstrer op til `lineCount` blanke linjer —
altså fire linjers margin permanent, markør eller ej, inde i en fast 160dp.
Ejeren så det på enheden inden for få minutter.

`LabelPosition.AroundPoint` bidrager ikke med margin (`-> Unit`) og vender selv
boblen under punktet når der ikke er plads. Læren: en rettelse i et diagram
skal trykkes på, ikke kun bygges.

## 12. State-gaps

1. **Dark theme er ikke fotograferet.** Kontrasten er beregnet på tokens, men
   layoutet er ikke set. Heat-rampen har separate dark-stops.
2. **1-års Strength-aksen** viste kun to labels (165 kg, 145 kg) i det
   beskårne udsnit. Kan ikke afgøres om der er en tredje under folden.
3. **Font scale > 1.0** er ikke testet. AX9 brækker allerede ved 1.0.
4. **Ingen tom/fejl-tilstand set.** `errorMessage` → snackbar findes i koden,
   men er ikke udløst.
5. **Marker/tooltip** på diagrammerne er ikke afprøvet.
