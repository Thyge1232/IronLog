<!-- version: 6 -->

# HANDOFF — Analytics (begge faner)

- **Screen:** Analytics
- **Slug:** `analytics`
- **Dato:** 2026-08-14, 12:37–13:02
- **Build:** `agents/relative-strength`, PR-07 installeret på enheden
- **Enhed:** 1080×2400, density 440 (2,75 px/dp), lyst tema

Forrige version arkiveret som `docs/analytics/handoffs/history/analytics-handoff-v5.md`.

---

## 0. Input-status

| | |
| --- | --- |
| Enheds-konfidens | **Høj** for Exercise-fanen, **middel** for Whole Body |
| ADB | OK. `wm size` 1080×2400, `wm density` 440 |
| Screenshots | 32 filer, alle navngivet efter tilstand |
| UI-dumps | Ét pr. tilstand, samme navngivning |
| Offline-test | **Nej.** Ikke relevant — skærmen er ren læsning af lokal Room-data |
| Mørkt tema | **Ikke fotograferet på enheden.** Målt på tokens, se afsnit 2 |

**Fire huller, skrevet som huller og ikke som noget der var i orden:**

1. **Første serie (12:37–12:50) blev taget på en build der crashede.** Se #A1. Billederne er
   gyldige — fejlen ligger i en Vico-transaktion, ikke i hvad der tegnes — men `ex-1y-*`,
   `ex-4w-*` og `body-4w-*` er fra før rettelsen. `ex-rich-*` og `ex-sparse-*` er efter.
2. **Whole Body er kun set på 4 uger.** Kortene dér følger perioden, så 3 måneder og 1 år er
   uset. Readiness-grafen og RPE Adherence kan se anderledes ud på et længere vindue.
3. **Skærmen blev ikke stillet tilbage.** Enheden blev koblet fra USB midt i gendannelsen
   (`adb: no devices/emulators found`). Telefonen står på launcheren med appen lukket normalt —
   ikke crashet. Den var fundet på Analytics → Exercise → 1 år → 45° Leg Press.
4. **Mange navigationsforsøg ramte forbi.** Et tryk på periodemenuen landede på launcheren, og
   `KEYCODE_BACK` forlader appen fra Analytics uden bekræftelse. Derfor er hver navigation i
   anden halvdel verificeret mod et UI-dump før capture. Serier taget uden den verifikation er
   slettet frem for at blive brugt.

---

## 1. Executive summary

**Score: 3 af 5.**

Skærmen er informationstæt, konsekvent i sit kortsprog og ergonomisk i orden — hvert eneste
touch target måler 48dp eller mere, og de tre linjegrafer deler x-rum og tick-kadence, hvilket er
sjældent og værd at bevare. Den falder på tre ting: **den crashede**, den viser akser og
legender for serier der ikke er tegnet, og den oplyser den samme størrelse — RPE-dækning — med
tre forskellige tal på én skærm uden at sige at de tæller noget forskelligt.

**Værste blocker: #A1, crashet.** Rettet under auditten og verificeret, men den skal med i
handoff'en, fordi tre af de fire fejlsteder er præeksisterende og har ligget latent i den
kode andre agenter arbejder videre i.

---

## 2. Målte fund

### Ergonomi — ingen fund

Målt på `dump-ex-rich-01-top.xml`, omregnet ved 2,75 px/dp:

| Element | Størrelse | Krav | Dom |
| --- | --- | --- | --- |
| Fane (Exercise / Whole Body) | 196,4 × 48,0 dp | ≥48dp | PASS |
| Periode-chip | 101,1 × 48,0 dp | ≥48dp | PASS |
| Øvelses-chip | 263,6 × 48,0 dp | ≥48dp | PASS |
| Tilbage + AI-export | 48,0 × 48,0 dp | ≥48dp | PASS |
| Bundnavigation | 72,0 × 80,0 dp | ≥48dp | PASS |

Fitts' lov og Hoobers tommelfingerzoner giver ingen anmærkninger: de to kontroller der styrer
hvad man ser, sidder pinnet øverst, og alt andet på skærmen er læsning.

### Kontrast — målt på tokens, bekræftet med pixel-probe

Målt med `ui-measure` mod `Theme.kt`, og prøvet på det renderede golden-billede for at bevise at
de læste tokens også nåede skærmen (`#0F766E`, `#2563EB` samplet direkte).

| Serie | Lys | Mørk | Krav (ikke-tekst) |
| --- | --- | --- | --- |
| Teal (kropsvægt) mod kortflade | 5,47:1 | 9,35:1 | ≥3:1 PASS |
| Blå (ratio) mod kortflade | 5,17:1 | 3,37:1 | ≥3:1 PASS |
| **Teal mod blå — serie mod serie** | **1,06:1** | 2,78:1 | — se #A5 |

Domænets skarpere mål (≥7:1 for kritiske tal ved genskin) er ikke opfyldt af den blå ratio-linje
i mørkt tema (3,37:1). Det er samme `ChartLine` som Strength-kortet allerede bruger, så det er
ikke en regression — men det er umålt før nu og hører i issue-loggen.

### Serie-udstrækning på 1-årsvisningen — målt i pixels

Målt på `analytics-ex-1y-02-foer.png`, plotboks x 190–1010:

| Serie | x-udstrækning | |
| --- | --- | --- |
| Kropsvægt (teal) | 207 → **889** | hele vinduet |
| Ratio (blå) | 211 → **717** | **172 px kortere** |

Plotbredden er 682 px for 12 måneder = 56,8 px/måned. **Ratio-kurven stopper 3,0 måneder før
kropsvægten**, selv om Sessions-kortet umiddelbart ovenfor viser sessioner 26. juli, 3. og
11. august. Se #A3.

---

## 3. Prioriteret action-tabel

| ID | Severity | Screen/Component | Problem | Specification | Success metric |
| --- | --- | --- | --- | --- | --- |
| **A1** | **Critical** | `AnalyticsViewModel`, fire flows | En tom `lineSeries {}` sendt til Vico kaster `IllegalArgumentException: At least one series should be added` fra producerens egen coroutine. Uhåndteret → appen dør. To FATAL på enheden 12:38:46 og 12:48:50 | Ingen transaktion må publiceres når et lag ikke har mindst én serie. Ét flag pr. graf afgør både om kortet tegner en host og om transaktionen køres | 0 FATAL i `logcat -b crash` efter: skift periode ×3, skift til løft uden data, skift til løft med én session. **Verificeret RETTET 2026-08-14** |
| **A2** | **High** | Relative Strength | Ét datapunkt tegner ingen linje, men kortet beholder højreakse (1,25×–1,40×), legende-post og overskriftstal. Brugeren ser en akse for en serie der ikke findes | Under to ratio-punkter: tegn ikke ratio-laget, skjul højreaksen og dens legende-post, og lad kortet være et rent kropsvægtskort. Overskriften må gerne blive | `analytics-ex-sparse-02-efter.png` viser ingen højreakse og ingen "e1RM / BW" i legenden |
| **A3** | **High** | Relative Strength, 1 år | Ratio-serien slutter 3,0 måneder før kropsvægtsserien, målt 172 px af 682 | Begge serier skal slutte i samme måned. Sessioner i vinduets sidste måneder har en målt vægt samme dag, så de har et ratio-punkt | Målt x-udstrækning for de to serier er ens ±1 måned på `analytics-ex-1y-02-efter.png` |
| **A4** | **High** | Body/RPE Adherence + Exercise/Form Gap | Tre RPE-dækningstal på én skærm: **86%** ("238 of 276 rated"), **37%** ("of recent sessions have RPE"), og databasens egne **11,7% af sæt**. Intet siger at de tæller forskellige populationer | Hvert tal skal bære sin population i sin egen sub-label: sæt, sessioner eller vurderede sæt. Tallene skal ikke forenes — de måler forskellige ting — men de skal kunne skelnes uden at læse koden | En læser kan sige hvad hvert af de to viste tal tæller, uden at åbne en anden skærm |
| **A5** | **Medium** | Relative Strength | Dobbeltaksen har ingen aksetilknytning. Legenden siger "Bodyweight" og "e1RM / BW", men aldrig hvilken akse hver serie læses på. Serie mod serie måler 1,06:1 i lyst tema — kun adskilt af kulør | Legendens to poster skal bære deres enhed: "Bodyweight (kg, venstre)" og "e1RM / BW (×, højre)", eller aksernes labels skal farves efter deres serie | Et screenshot alene rækker til at sige hvilken akse en kurve hører til |
| **A6** | **Medium** | Relative Strength, 1 år | Kropsvægtslinjen er stiplet, hvilket kortets undertekst definerer som "udfyldt". På årsvisningen forbinder stiplingen månedsmiddelværdier af MÅLTE tal, og et månedsspring (~30 dage) overskrider kortets eget 21-dages loft | Enten: årsvisningen tegner ubrudt linje, fordi intet er udfyldt. Eller: underteksten skal sige noget andet på årsvisningen. Ordlyden er ejerens | Undertekst og stipling siger det samme på alle tre perioder |
| **A7** | **Medium** | Body/Reported Readiness | "Higher = worse" gælder søvn og livsstress, men **ikke** session-RPE: RPE 8 er på plan, ikke "værre". Grafen viser en næsten flad blå linje på 8 under en overskrift der kalder det dårligt | Session-RPE skal enten ud af den akse, eller underteksten skal skelne: to kanaler hvor lavere er bedre, én hvor afstanden til målet er pointen. **Ejerbeslutning — det ændrer hvad appen fortæller brugeren** | Underteksten kan læses uden at modsige den blå kurve |
| **A8** | **Medium** | Volume vs. de tre linjegrafer | Volume-kortets x-akse slutter W31; Strength, Relative Strength og Form Gap slutter W33 — samme periode, samme skærm, to højrekanter (`ex-sparse-03` mod `ex-sparse-02`) | Alle fire grafer skal have samme højre kant i samme vindue. CLAUDE.md regel 12 er skrevet om præcis denne fejl | De fire kort viser samme sidste uge-label på alle tre perioder |
| **A9** | **Low** | Form Gap, tom tilstand | Det tomme kort fylder ~214dp for en tekstblok på 329 × 37 dp. Et halvt skærmbillede for to linjer | Tomt kort skal have højde efter sit indhold, ikke efter grafen det erstatter | Målt korthøjde ≤96dp i tom tilstand |
| **A10** | **Low** | Alle grafer | Ingen graf findes i accessibility-træet. Kun 9 klikbare noder på hele Exercise-fanen, og ingen af dem er et kort. Markør-boblen er den eneste vej til en eksakt værdi, og den er ren touch | Hver graf skal bære en `content-desc` der siger hvad den viser og dens seneste værdi | TalkBack kan læse hver grafs overskrift og nyeste tal |

---

## 4. Detaljerede specifikationer

### #A1 — crashet (RETTET, dokumenteret for eftertiden)

Fire steder i `AnalyticsViewModel` publicerede en tom partial:

| Flow | Tilstand der udløste den |
| --- | --- |
| `setupOneRMChartFlow` | løft uden data i perioden |
| `setupFatigueChartFlow` | samme |
| `setupReadinessFlow` | periode uden besvaret post-session-survey |
| `setupRelativeStrengthFlow` (PR-07) | ubetinget, også ved app-start uden valgt øvelse |

Tre af dem er præeksisterende. Fejlen er usynlig indtil en graf-host allerede er tilknyttet
produceren og data så skifter til tom — altså præcis når man skifter fra et løft med data til et
uden. Undtagelsen kastes i Vicos egen coroutine og har ingen handler.

**Hvorfor en tom transaktion aldrig var nødvendig:** kortet tegner `EmptyChartPlaceholder` i den
gren og komponerer derfor ingen host. Der er intet tilmeldt som en transaktion kunne betjene.

Verifikation kørt på enheden efter rettelsen: periodeskift ×3, valg af løft med 1 session, valg
af andet løft, åbning/lukning af øvelsesvælgeren. `logcat -b crash` viser **0 FATAL**.

### #A2 — ét punkt er ikke en kurve

`analytics-ex-sparse-02-foer.png`, Back Squat, 1 session, 3 måneder.

Kortet viser: overskrift "1.30× bodyweight · 123.9 kg", legende med "e1RM / BW" som blå linje,
højreakse fra 1,25× til 1,40× i seks trin — og **intet blåt i plottet**. Et enkelt punkt tegnet
som streg uden punktmarkør har ingen udstrækning.

Aksen er endda udledt af det usynlige punkt: 1,30× ± padding. Skærmen har altså bygget en hel
akseskala for ét tal ingen kan se.

Måltilstand: under to ratio-punkter er dette et kropsvægtskort. Ingen højreakse, ingen
ratio-legende. Overskriftstallet er stadig sandt og må blive.

### #A4 — tre tal for RPE

- Whole Body → RPE Adherence: **"86% On target · 238 of 276 rated"**
- Exercise → Form Gap: **"⚠ Form Gap unreliable — 37% of recent sessions have RPE"**
- Databasen: **11,7% af gennemførte sæt bærer RPE** (målt 2026-08-14, se
  `docs/product-review/2026-08-14-product-review.md`)

Alle tre er formodentlig rigtige om hver sin population. En løfter der ser 86% på den ene fane og
37% på den anden har ingen måde at vide det på, og 86% læses som "jeg logger RPE næsten altid",
hvilket er det stik modsatte af hvad Form Gap-kortet advarer om fire cm længere nede.

Dette er CLAUDE.md regel 14: to definitioner af samme størrelse skal enumereres på hver akse de
er forskellige på — ikke forenes i blinde.

### #A7 — "Higher = worse" er kun sandt for to af tre kanaler

`analytics-body-4w-01-top-foer.png`. Session-RPE ligger stabilt på 8 hele vinduet; søvn og stress
svinger 2–6. Under overskriften "Higher = worse" læses den flade 8'er som den værste kurve på
grafen. Den er den bedste: RPE 8 er programmets mål.

**Ejerbeslutning.** At omdefinere hvad readiness-grafen påstår er ikke et teknisk valg.

---

## 5. Acceptkriterier

Skrevet så de kan afgøres på et screenshot eller et UI-dump.

| ID | Kriterie | Verificeres med |
| --- | --- | --- |
| A1 | 0 FATAL i `logcat -b crash` efter sekvensen i #A1 | logcat |
| A2 | Ingen højreakse og ingen "e1RM / BW"-legende ved <2 ratio-punkter | `analytics-ex-sparse-02-efter.png` |
| A3 | De to seriers x-udstrækning ens ±1 måned | pixelmåling på `analytics-ex-1y-02-efter.png` |
| A4 | Begge viste RPE-tal bærer sin population i sub-label | `analytics-body-4w-01-top-efter.png` + `analytics-ex-rich-03-efter.png` |
| A5 | Legenden navngiver enhed og side for begge serier | `analytics-ex-rich-02-efter.png` |
| A6 | Undertekst og stipling er enige på 4 uger, 3 måneder og 1 år | tre efter-billeder |
| A7 | Underteksten modsiger ikke den blå kurve | `analytics-body-4w-01-top-efter.png` |
| A8 | Samme sidste uge-label på alle fire grafer | `analytics-ex-sparse-02/03-efter.png` |
| A9 | Tomt Form Gap-kort ≤96dp højt | dump-måling |
| A10 | Hver graf har en `content-desc` med overskrift og nyeste værdi | UI-dump |

---

## 6. State-gaps

| Tilstand | Set? | Note |
| --- | --- | --- |
| Loading | **Nej** | `LinearProgressIndicator` under filterbaren. Data er lokal Room, så vinduet er for kort til at fange |
| Error | **Nej** | Snackbar fra `uiState.errorMessage`. Ingen kendt vej til at udløse den |
| Empty (løft uden data) | **Delvist** | Set med 1 session (`ex-sparse-*`). Løft med NUL sessioner er ikke set — og det er den gren #A1 crashede i |
| Empty (Balance-heatmap) | **Nej** | "No completed sets recorded yet this rotation" |
| Offline | N/A | Skærmen rører ikke netværket |
| Dark mode | **Ikke på enheden** | Målt på tokens. Blå ratio-linje 3,37:1 er den svageste |
| Large text | **Nej** | `KpiTile` har allerede en kendt kollision ved font scale 1,3 — se kommentaren i koden |
| TalkBack | **Nej** | Se #A10. Målt indirekte: 9 klikbare noder, ingen grafer |
| First-run | **Nej** | Ingen valgt øvelse. Dette er PR-07's ubetingede crash-gren |
| Whole Body på 3 mdr / 1 år | **Nej** | Hul, se Input-status |

---

## 7. Data-observation, ikke et UX-fund

Kropsvægtsserien ser ikke ud som vejninger. På `ex-rich-02` og `ex-sparse-02` står den
**præcis 124,0 kg fladt fra W21 til ca. W28** og falder derefter fuldstændig glat og monotont til
116 kg uden en eneste opadgående dag.

Målt i databasen: 116 skift i træk samme vej, middelændring 0,19 kg, største enkeltændring
0,70 kg, 60 uændrede aflæsninger. Ejeren har bekræftet at dataene er ægte, og dette er **ikke**
et fund mod skærmen — men kortet gengiver nu serien som en selvsikker kurve, og den flade
124,0-strækning læses som "vægten holdt perfekt stabil i syv uger". Hvis feltet i virkeligheden
bærer sin forrige værdi videre når det ikke røres, er det logskærmens sag, ikke denne.

Beslægtet måling, som ændrer forudsætningen for PR-07: **interpolationen fyrer ikke på ét eneste
nuværende datapunkt.** Største hul mellem to vejninger er 5 dage, og der er nul huller over 21
dage. Detaljer i `docs/analytics/owner_decisions.md`.

---

## 8. Verifikationsplan

1. Builder retter A2, A3, A5, A6, A8, A9 — de seks der ikke kræver en ejerbeslutning.
2. A4 og A7 forelægges ejeren først: begge ændrer hvad appen fortæller brugeren.
3. A10 kræver en beslutning om hvor meget en `content-desc` skal sige. Foreslå ordlyd, spørg.
4. Reviewer henter efter-billederne i `review-evidence.md` i ÉN runde og afgør hvert
   acceptkriterie som PASS/FAIL/PARTIAL.
5. Whole Body på 3 måneder og 1 år hentes i samme runde — hullet lukkes der, ikke senere.

---

## 9. Åbne issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | ------ | -------- | ------------ | -------------- |
| A1 | RETTET | Critical | Tom Vico-serie dræbte appen, fire steder | Regressionstest findes; ingen |
| A2 | ÅBEN | High | Akse og legende for en usynlig serie | Builder: FIX A2 |
| A3 | ÅBEN | High | Ratio-serie 3 mdr. kortere end kropsvægt på 1 år | Builder: FIX A3 |
| A4 | ÅBEN | High | Tre RPE-dækningstal på én skærm | **Ejer** afgør ordlyd |
| A5 | ÅBEN | Medium | Dobbeltakse uden aksetilknytning | Builder: FIX A5 |
| A6 | ÅBEN | Medium | Stiplet linje modsiger sin egen undertekst på årsvisningen | **Ejer** afgør ordlyd |
| A7 | ÅBEN | Medium | "Higher = worse" gælder ikke session-RPE | **Ejer** afgør |
| A8 | ÅBEN | Medium | Volume har anden højrekant end de tre linjegrafer | Builder: FIX A8 |
| A9 | ÅBEN | Low | Tomt Form Gap-kort 214dp højt | Builder: FIX A9 |
| A10 | ÅBEN | Low | Ingen graf i accessibility-træet | **Ejer** afgør omfang |
| A11 | ÅBEN | Info | Whole Body kun set på 4 uger; mørkt tema ikke fotograferet | Reviewer: næste runde |
