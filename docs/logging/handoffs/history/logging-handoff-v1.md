<!-- version: 1 -->

# HANDOFF — Logging (Workout Session)

- **Screen name:** Log / Workout Session
- **Slug:** `logging`
- **Dato/tid:** 2026-08-12, 21:56–22:10 (enhedens ur)
- **Enhed:** `mba6skkfrwgi4tqw`, 1080x2400 px, density 440 → **2,75 px/dp** (393 x 873 dp)
- **`dynamicColor`:** slået fra (`IronLogTheme(dynamicColor: Boolean = false)`, ingen override) — hex-baserede påstande herunder er derfor gyldige.

## Device evidence

Screenshots i `docs/logging/screenshots/`, dumps i `docs/logging/dumps/`.

| Fil | Tilstand |
| --- | --- |
| `logging-list-top-foer.png` + `dumps/dump-list-top.xml` | Planlagt dag (13. aug), alle øvelser kollapsede, scrollet til top. Lyst tema. |
| `logging-list-bund-foer.png` + `dumps/dump-list-bund.xml` | Samme dag, scrollet til bund (Add Exercise / Jump to Today). |
| `logging-oevelse-udvidet-foer.png` + `dumps/dump-oevelse-udvidet.xml` | Bench Press udvidet, sætbord med 3 uloggede sæt. Bundnavigationen er skjult i denne tilstand. |
| `logging-numpad-vaegt-foer.png` + `dumps/dump-numpad-vaegt.xml` | Numpad åben på vægt-cellen. |
| `logging-numpad-rpe-foer.png` + `dumps/dump-numpad-rpe.xml` | Numpad åben på RPE-cellen. |
| `logging-oevelse-menu-foer.png` + `dumps/dump-oevelse-menu.xml` | Øvelsens overflow: Add Notes / Swap Exercise / Delete Exercise. |
| `logging-topbar-menu-foer.png` + `dumps/dump-topbar-menu.xml` | Top-bar overflow: Finish Workout / Edit Targets / Delete Workout / Backup & Restore. |
| `logging-dag-gennemfoert-foer.png` + `dumps/dump-dag-gennemfoert.xml` | Gennemført dag (11. aug), grønne 2/2- og 3/3-chips, "Top …" + "Next: …". |
| `logging-hviledag-tom-foer.png` + `dumps/dump-hviledag-tom.xml` | Tidligere dag uden session: "No session planned" + Plan Workout. |
| `logging-idag-tom-moerk-foer.png` + `dumps/dump-idag.xml` | I DAG uden session: "No workout planned" + Start Next Workout. Mørkt tema. |
| `logging-list-top-moerk-foer.png` + `dumps/dump-list-top-moerk.xml` | Som `list-top`, mørkt tema. |
| `logging-oevelse-udvidet-moerk-foer.png` | Som `oevelse-udvidet`, mørkt tema. |
| `logging-numpad-vaegt-moerk-foer.png` + `dumps/dump-numpad-vaegt-moerk.xml` | Som `numpad-vaegt`, mørkt tema. |
| `logging-hviledag-tom-moerk-foer.png` | Hviledag uden session, mørkt tema. |

Alle screenshots er md5-verificeret som indbyrdes forskellige. Mørkt tema blev fremkaldt med `cmd uimode night yes` og sat tilbage til `no`; skærmen blev afleveret i præcis den tilstand den blev fundet i (13. aug, kollapset, top, lyst), verificeret med et diff mod det første screenshot.

## 0. Input-status

- **Enheds-konfidens:** høj for alt der er fotograferet og dumpet. Middel for ID **L6** (se dér).
- **ADB-status:** OK. `devices`, `wm size`, `wm density`, `screencap`, `uiautomator dump` alle uden fejl.
- **Offline-test:** **nej.** Ikke udført.
- **Ikke fotograferet:** rest-timer-baren, en session med delvist loggede sæt, fejl-/loading-tilstande, large text, TalkBack, landscape.
- **Kendt hul i dumpene:** listen er en LazyColumn — det der aldrig var på skærmen står heller ikke i dumpet.
- **Afbrydelse:** telefonen gik i Sengetid kl. 22:04 midt i den mørke serie; de berørte optagelser blev kasseret og taget om. Enheden blev efterfølgende overtaget af en anden (den stod på Analytics kl. 22:10), så tre verifikationstryk til L6 landede uden for skærmen og indgår ikke som evidens.

## 1. Executive summary

**Score: 4 / 5.**

Skærmen er stærk dér hvor det tæller mest. Sætbordet er reelt godt: alle fire celler i en sætrække er 48dp høje, numpad-tasterne er 87x56dp og 92x56dp, hver celle bærer en meningsfuld `content-desc` ("Edit weight, currently 115", "Log set"), tallene er chunked som "Top 215×3 @8.5" frem for rå kolonner, og bundnavigationen skjuler sig automatisk når en øvelse foldes ud, så logge-tilstanden får hele skærmen. Al korttekst måler mellem 6,86:1 og 17,74:1 i begge temaer.

**Værste blocker: L1.** `Finish Workout` — handlingen der afslutter sessionen og udløser progression — findes udelukkende som et punkt i top-bar-overflowet (`IronLogScaffold.kt:260-268`, eneste forekomst i hele kildetræet). Den ligger på x 341–389dp, y 34–82dp: skærmens fjerneste hjørne fra en tommelfinger, på en 873dp høj skærm, som afslutning på en træning hvor brugeren er træt og typisk holder telefonen med én hånd. To rækker under den i samme menu står `Delete Workout` i rødt.

Næstværst er **L2**: den sidst synlige muskel-chip får sit tal ædt af rulle-gradienten. Målt falder "4/7" fra 3,00:1 til 1,47:1 i lyst tema hen over 30px. Det er ikke dekoration der fader — det er data.

## 2. Målte fund

### Ergonomi (Fitts, Hoober)

Alle mål er `bounds` fra dumpene divideret med 2,75.

| Element | Bounds | Størrelse | Vurdering |
| --- | --- | --- | --- |
| Numpad-ciffertast | `[22,1566][260,1720]` | 86,5 x 56,0 dp | Over 48dp-kravet, og over 56dp-anbefalingen ved træthed. |
| Numpad `+2.5` / `NEXT` / `DONE` | `[804,1566][1058,1720]` | 92,4 x 56,0 dp | Som ovenfor. |
| Sætcelle (vægt) | `[162,546][451,678]` | 105,1 x 48,0 dp | OK. |
| `Log set` | `[882,546][1036,678]` | 56,0 x 48,0 dp | OK i størrelse. Se L3 om afstanden. |
| Øvelsens `More options` | `[838,498][970,630]` | 48,0 x 48,0 dp | Præcis på grænsen. |
| Datocelle (hel) | `[33,324][231,456]` | 72,0 x 48,0 dp | OK. |
| Datocelle (delvist synlig, venstre) | `[0,324][27,456]` | **9,8 x 48,0 dp** | L7. |
| Datocelle (delvist synlig, højre) | `[1053,324][1080,456]` | **9,8 x 48,0 dp** | L7. |
| Top-bar overflow | `[937,94][1069,226]` | 48,0 x 48,0 dp | Størrelsen er fin; placeringen er L1. |
| Bundnav-punkt | `[0,2050][199,2270]` | 72,4 x 80,0 dp | OK. |

Mellemrum mellem de fire targets i en sætrække: 451→454, 669→672, 879→882 = **3px = 1,1dp** hvert sted. Retningslinjen er ≥8dp.

Numpad-fodaftryk: y 1250–2270 = 1020px = **371dp af 873dp = 42,5% af skærmen**. Cellen der redigeres har centrum i y=612px; numpad-kanten ligger 638px = **232dp** længere nede.

### Kontrast (målt på tokens, bekræftet med pixel-probe, begge temaer)

| Element | Lyst | Mørkt | Krav | Status |
| --- | --- | --- | --- | --- |
| Øvelsesnavn (`onSurface`) | 17,74:1 | 15,81:1 | 4,5:1 | OK |
| "Plan: 5 reps @ 6.5" (`TextBlue`) | 8,72:1 | 9,65:1 | 4,5:1 | OK |
| "Last: 3 × 112.5×5", udstyrs-tag, `0/3`-chip (`onSurfaceVariant`) | 10,31:1 | 6,86:1 | 4,5:1 | OK |
| Muskel-chip label og tal, ikke i fade | 17,74:1 | 15,81:1 | 4,5:1 | OK |
| **Muskel-chip tal i fade, x=1040** | **3,00:1** | 4,28:1 | 4,5:1 | **L2** |
| **Muskel-chip tal i fade, x=1064** | **1,47:1** | **1,71:1** | 4,5:1 | **L2** |
| Muskel-bar fyld (målt på fire rigtige stops) | 4,94–5,70:1 | 8,08–8,44:1 | 3:1 | OK |
| Muskel-bar tom bane | 1,10:1 | 1,15:1 | — | Se note |
| Placeholder-tal i sætcelle (`onSurface` @0,60) | 4,68:1 | 6,41:1 | 4,5:1 / domænets 7:1 | Delvis, se L8-note |
| Ring om uloggede sæt | 3,34:1 | 3,30:1 | 3:1 | OK |
| **Hviledags-markør "—" (8sp, `onSurfaceVariant` @0,45)** | **2,30:1** | **2,33:1** | 4,5:1 | **L4** |
| Dagnavn og dagtype-label i datostrimlen | 9,37:1 | 5,96:1 | 4,5:1 | OK |

Note om den tomme muskel-bane: 1,10:1 lyder som et fund, men banen er en beholder, ikke en grænse man skal kunne se for at betjene noget — fyldet bærer betydningen og måler 4,94:1 og opefter. Ingen anbefaling.

### Anden gennemgang: sætbord og numpad, begge temaer

Alt herunder er målt som mørkeste/stærkeste glyf i elementets kasse mod dets EGEN flade, ikke mod
skærmens baggrund — numpad-tasterne har deres egen tastflade.

| Element | Flade (lys / mørk) | Lys | Mørk | Krav | Status |
| --- | --- | --- | --- | --- | --- |
| Sætnummer-kolonnen "1 2 3" | `#FFFFFF` / `#1A1A1A` | 10,31:1 | 6,86:1 | 4,5:1 | OK |
| Sætværdi "115" (indtastet) | samme | 17,74:1 | 15,81:1 | 4,5:1 | OK |
| `Add Set` label | samme | 5,17:1 | 4,73:1 | 4,5:1 | OK |
| `Remove Sets` label | samme | 10,31:1 | 6,86:1 | 4,5:1 | OK |
| Numpad ciffer og punktum | `#F0F4FE` / `#1C212A` | 16,11:1 | 14,67:1 | 4,5:1 | OK |
| Numpad `+2.5` / `-2.5` / backspace | `#F3F4F6` / `#262626` | 9,37:1 | 5,96:1 | 4,5:1 | OK |
| Numpad `NEXT` | `#DBEAFE` / `#1E3A5F` | 5,49:1 | 8,10:1 | 4,5:1 | OK |
| Numpad `DONE` | `#2563EB` / `#3B82F6` | 5,17:1 | 4,82:1 | 4,5:1 | OK |

`+2.5`, `-2.5` og backspace SER svagere ud i mørkt tema end cifrene. Det er tastfladen der er
lysere (`#262626` mod `#1C212A`), ikke labelen der er svagere — 5,96:1 mod et gulv på 4,5:1.
Ingen anbefaling.

### Kontrolleret og IKKE et fund: RPE-numpadden

RPE-cellen åbner samme numpad som vægt, blot med `+0.5`/`-0.5` i stedet for `+2.5`/`-2.5`. Den
tilbyder 16 taster inkl. decimalpunktum til en skala med ni lovlige værdier, hvilket ved første
øjekast er et Hicks-fund.

Det er det ikke, af to grunde, begge læst i kilden: værdien er klampet
(`effectiveMax = if (adjustType == AdjustType.RPE) 10.0`, `WorkoutSessionComponents.kt:1375`), og
den inline chip-række som ville være mit forslag **har eksisteret og er fjernet med vilje** —
kommentaren står på kaldstedet (`:844-846`): "RPE used to open an inline chip row instead —
removed: it was a second way to enter one of the three numbers, and the numpad already steps RPE
in halves."

Skrevet ned så det ikke bliver foreslået igen.

### Kontrolleret og IKKE et fund: markeringen af det aktive sæt

Fladen bag det aktive sæt måler **1,34:1** (lyst) og **1,37:1** (mørkt) mod fladen ved siden af. Det tal alene ligner et brud på 3:1-gulvet, og det er værd at skrive ned at det ikke er det, så en senere audit ikke "retter" det:

Squint-testen, målt som arealmiddel over rækkens fodaftryk (ikke som et enkelt punkt), giver **26,1% forskel i lyst og 38,2% i mørkt** mellem aktiv og inaktiv række, og **81,3% / 92,2%** på selve `Log set`-knappen, der skifter fra ring til fyldt primary. Tilstanden bæres af knappen og understøttes af fladen. Den er identificerbar. Lad den være.

### Typografi-budget i datostrimlen

Datocellen er 132px høj. Indholdet er 40px (dagnavn) + 54px (tal) + 29px (label) = 123px. **Der er 9px = 3,3dp luft tilbage i hele cellen.** Ingen anbefaling i dette dokument hæver en skriftstørrelse; L4 løses på alpha netop fordi denne plads ikke findes.

## 3. Kognitiv belastning

- **Hicks i det kritiske flow:** at logge ét sæt kræver 0 valg hvis planen holder (tryk `Log set`), og ellers 1 (tryk cellen, ret, DONE). Det er så lavt som det bliver. Numpadden har 16 taster, men 10 af dem er cifre, som ikke koster et valg.
- **Millers lov:** overholdt. "Top 215×3 @8.5" og "Last: 3 × 112.5×5" er chunks, ikke talrækker.
- **Visuelt hierarki, én uoverensstemmelse:** skærmens største tekst er `UPPER/LOWER BENCH` — programmets navn, som er det samme hver dag og derfor bærer nul information om dagen. Dagens type (`LOWER` / `UPPER`) står i 8sp under et datotal. Det er ikke i action-tabellen, fordi rettelsen er et designvalg og ikke en fejl: se **Åbne spørgsmål, Q1**.
- **Glanceability under 2 sekunder:** opfyldt for vægt/reps/RPE i sætbordet. Ikke opfyldt for "hvilken dag er jeg på og hvad er dagens type", som kræver at man læser to forskellige tekststørrelser to steder.

## 4. HCD

- **Error prevention:** `Delete Exercise` og `Delete Workout` ligger begge som sidste punkt i hver sin overflow, i rødt, med divider over. Det er rigtigt gjort. `Finish Workout` i samme menu som `Delete Workout` er ikke (L1).
- **Systemstatus:** stærkt. `0/3` → `2/2` med grønt flueben, `Top …` når noget er logget, `Next: …` som fremadrettet signal.
- **Accessibility:** sætbordets `content-desc`'er er blandt de bedste i appen. To huller: den valgte `LOG`-fane har ingen clickable node i semantik-træet (L10), og `Expand`-noden er en beskrivelse uden handling ved siden af den node der faktisk reagerer (L6).
- **TalkBack:** `[UMÅLT]`. Semantik-træet kan læses, men hvad der faktisk oplæses kan kun afgøres med TalkBack tændt. Sæt det ikke i en accept uden at have hørt det.

## 5. Prioriteret action-tabel

Ti rækker. **L6 står ikke i den** — det er en åben verifikation, ikke en handling, og det er
beskrevet i afsnit 6.

| ID | Severity | Komponent | Problem | Specifikation | Success metric |
| --- | --- | --- | --- | --- | --- |
| L1 | High | `IronLogScaffold.kt` top-bar overflow | `Finish Workout` findes kun på x 341–389dp / y 34–82dp, og deler menu med `Delete Workout` | Giv sessionen en vedvarende afslutte-handling i nederste tredjedel, synlig når `hasActiveWorkout` er sand. Den skal ikke være en tredje solid primary-flade på skærmen. Punktet i overflowet må gerne blive, men må ikke være den eneste vej | `Finish Workout` kan nås uden at åbne en menu, og dens touch target ligger med centrum under y = 580dp |
| L2 | High | Muskel-chip-rækken | Rulle-gradienten falder hen over den sidste chips TAL, ikke kun over dens kant. Målt 3,00:1 → 1,47:1 (lys) og 4,28:1 → 1,71:1 (mørk) hen over 30px | Fade må ikke kunne ramme et tal. Enten snap-scroll så en chip altid er hel, eller reservér gradienten til et område uden glyffer, eller drop gradienten til fordel for en anden "der er mere"-markør | Ingen glyf i chip-rækken måler under 4,5:1 mod sin flade, i nogen scroll-position, i begge temaer |
| L3 | Medium | Sætrækken | De fire targets støder op med 1,1dp mellemrum; det fjerde (`Log set`) skriver til databasen | Indfør mindst 8dp mellem `RPE`-cellen og `Log set`. Tages pladsen fra cellerne, skal de blive ≥48dp høje og ≥48dp brede | Målt mellemrum ≥8dp i dumpet; ingen celle under 48dp i nogen dimension |
| L4 | Medium | `DateStrip.kt:246-251` | Hviledags-markøren "—" er 8sp ved `onSurfaceVariant` @0,45 = 2,30:1 / 2,33:1 | Hæv alphaen: 0,75 i lyst måler 4,68:1, 0,85 i mørkt måler 4,71:1. **Hæv ikke `IronLogLabelMicro`** — cellen har 3,3dp luft i alt | Markøren måler ≥4,5:1 i begge temaer; cellehøjde uændret på 48dp |
| L5 | Medium | `DateStrip.kt:230` | `dayTypeLabel.take(5)` afkorter hårdt, og `overflow = Ellipsis` kan aldrig udløses fordi `take(5)` allerede har klippet. "FULLBODY" bliver "FULLB" uden tegn på det | Lad `maxLines = 1` + `Ellipsis` gøre arbejdet og fjern `take(5)`, eller behold en grænse og lad ellipsen være synlig | En dagtype på 8+ tegn viser enten hele navnet eller et synligt afkortningstegn |
| L11 | Low | Sætcellerne | Vægt-, reps- og RPE-cellerne er `long-clickable=true` (9 noder målt i dumpet), men `onLongPress` sendes ikke fra noget kaldsted i appen. Et langt tryk giver haptisk kvittering og gør intet | Enten giv gestussen en handling, eller fjern den så cellen ikke længere registrerer long-click | 0 `long-clickable=true` i `dump-oevelse-udvidet-efter.xml`, ELLER et langt tryk har en synlig virkning |
| L7 | Medium | Datostrimlen | Delvist synlige datoceller er 9,8dp brede og klikbare; et fejltryk skifter hele skærmens dato | Klip strimlen så en celle enten er hel eller ikke kan trykkes, eller snap-scroll til hele celler | Ingen klikbar datocelle måler under 48dp i bredden |
| L8 | Low-Med | Numpad | Numpadden fylder 371dp (42,5%), og cellen man skriver i står 232dp over den, uden gentagelse tæt på tasterne | Vis den aktuelle indtastning i eller lige over numpadden, med øvelse og sætnummer | Værdien under indtastning kan aflæses uden at flytte blikket over numpaddens overkant |
| L9 | Low | Top-bar overflow | `Backup & Restore` er en app-handling i en menu der ellers handler om denne session | Flyt den til Settings | Overflowet indeholder kun session-handlinger |
| L10 | Low | Bundnavigation | Den valgte `LOG`-fane har ingen clickable node; de fire andre har | Giv den valgte fane samme semantik som de øvrige | Fem clickable nav-noder i dumpet |

## 6. Detaljerede specifikationer

### L1 — Finish Workout

**Nuværende:** `IronLogScaffold.kt:260-268`. `DropdownMenuItem` inde i top-bar-overflowet, betinget af `scaffoldState.hasActiveWorkout`. Ingen anden forekomst af strengen i `app/src/main/`. Overflow-knappen måler `[937,94][1069,226]` = 48x48dp, med centrum i **(389dp, 58dp)**.

**Hvorfor det er værst her:** Hoobers tommelfingerzoner sætter øverste modsatte hjørne som den dyreste position på skærmen — og på en 873dp høj enhed kræver den enten et greb-skift eller den anden hånd. Handlingen udføres på det tidspunkt hvor brugeren er mest træt, og den er ikke valgfri: uden den progredierer targets ikke. Dertil deler den menu med `Delete Workout` (rød, samme menu, to rækker under), så den dyreste handling og den farligste ligger inden for samme 132px.

**Måltilstand:** afslutning er ét tryk fra logge-tilstanden, i nederste tredjedel.

**Skyggerisici:** skærmen har allerede én solid primary-flade i sætrækkens `Log set`. En ny solid blå flade nederst ville give to, hvilket kolliderer med appens egen regel om ét solidt primary pr. skærm. Overvej en neutral eller outline-flade — `NeutralActionContainer` er allerede indført til præcis det problem på en anden skærm.

**Verifikation:** screenshot af en session med mindst ét logget sæt, hvor handlingen er synlig uden at en menu er åben. UI-dump der viser dens `bounds`.

### L2 — Fade over chip-værdien

**Målt profil, lyst tema, y-bånd 253–283:**

| x | Mørkeste glyf | Kontrast mod #FFFFFF |
| --- | --- | --- |
| 1016 | #505560 | 7,47:1 |
| 1024 | #666A74 | 5,41:1 |
| 1040 | #92959C | 3,00:1 |
| 1048 | #A8ABB0 | 2,30:1 |
| 1056 | #BEC0C4 | 1,82:1 |
| 1064 | #D4D5D8 | 1,47:1 |

Mørkt tema samme sted: 8,98:1 → 1,71:1. Chippen der rammes er `TRI 4/7` i det fotograferede tilfælde, men det er en funktion af scroll-position, ikke af hvilken muskel det er — det gælder altid den sidste synlige chip.

**Måltilstand:** en værdi er enten læsbar eller ikke på skærmen. Ingen halvvejs-tilstand.

**Skyggerisiko:** fjernes gradienten helt uden erstatning, forsvinder signalet om at rækken kan scrolles. Rækken har ingen anden affordance — den er `HorizontalScrollView` i dumpet, men ingen af chippene er klikbare, så der er intet andet der antyder bevægelse.

### L3 — Mellemrum i sætrækken

Bounds fra `dumps/dump-oevelse-udvidet.xml`, sæt 1:

- Vægt `[162,546][451,678]`
- Reps `[454,546][669,678]`
- RPE `[672,546][879,678]`
- `Log set` `[882,546][1036,678]`

3px mellem hver. Under træthed, med kridt eller sved på fingeren, er forskellen mellem "jeg ville rette RPE" og "jeg loggede sættet" 1,1dp. Fejlen er ikke katastrofal — et logget sæt kan afmarkeres — men den koster opmærksomhed i det ene øjeblik hvor brugeren har mindst af den.

**Skyggerisiko:** rækken er 393dp bred i alt, og cellerne bruger 385dp af den. 8dp mellem RPE og Log set skal tages fra en celle. Vægt-cellen er den bredeste (105dp) og den mest sandsynlige donor.

### L4 — Hviledags-markøren

`DateStrip.kt:246-251`. `IronLogLabelMicro` er 8sp; ved den størrelse gælder ingen large-text-undtagelse, heller ikke med fed skrift, så gulvet er 4,5:1.

Målte alternativer, uden at røre skriftstørrelsen:

- Lyst: `#374151` @0,75 over `#F3F4F6` → `#666E7A` = **4,68:1**
- Mørkt: `#9CA3AF` @0,85 over `#262626` → `#8A909A` = **4,71:1**

Bemærk at markøren skal blive svagere end dagtype-labelen ved siden af (9,37:1 / 5,96:1) for stadig at læses som "ingenting her". 4,7:1 mod 9,4:1 holder den rangordning i lyst tema. I mørkt tema bliver den næsten lige så stærk som labelen — det er en afvejning, ikke en fejl, og hører til i ejerens hænder hvis det generer.

### L6 — Rækketrykket (nedgraderet efter kildelæsning — ret ikke noget her endnu)

**Sådan blev det observeret:** to tryk inde i den clickable node `[0,462][1080,666]` — først
`input tap 300 560`, derefter `input swipe 300 560 300 560 120` (holdt tryk, fordi appens
steppere er kendt for at ignorere et øjebliks-tap) — begge efterfulgt af et UI-dump der stadig
sagde `Expand`. Umiddelbart efter foldede `input tap 1008 564` på chevronen ud, bekræftet ved at
dumpet skiftede til `Collapse`.

**Kilden siger det modsatte, og kilden er entydig.** `IronLogGroupHeader` lægger
`combinedClickable` på en `Row` med `.fillMaxWidth()` (`IronLogRows.kt:265-279`), og kaldstedet
sender `onClick = { onToggleExpand(!isExpanded) }` (`WorkoutSessionComponents.kt:363`). Hele
headeren skal folde ud. Der er ingen særskilt handler på chevronen.

Den sandsynligste forklaring er derfor ikke en fejl i appen, men at mine to `input`-hændelser
blev slugt — samme klasse af problem som CLAUDE.md's regel 21 beskriver for stepperne. Det ene
tryk på chevronen der virkede, beviser ikke det modsatte; det beviser at ét tryk ud af tre
landede.

Jeg retter derfor min egen spec frem for at forsvare den: **L6 er ikke længere et fund, det er en
åben verifikation.** Reproducér med to dumps før og efter ét tryk midt i rækken. Virker det, luk
ID'et. Virker det ikke, er det en High — for så er den affordance brugeren sigter efter (hele
rækken) død, mens den der virker er 20dp bred.

## 7. Acceptkriterier

| ID | Kriterie | Verificeres med |
| --- | --- | --- |
| AC-L1a | `Finish Workout` er synlig uden at åbne en menu, når en session er aktiv | `logging-session-aktiv-efter-1.png` |
| AC-L1b | Dens touch target har centrum under y = 580dp (1595px) | `dumps/dump-session-aktiv-efter.xml` |
| AC-L1c | Skærmen har fortsat kun én solid primary-flade | Arealmiddel-sammenligning på samme screenshot |
| AC-L2a | Ingen glyf i muskel-chip-rækken måler under 4,5:1 mod sin flade, i venstre og højre scroll-yderposition | `logging-chips-venstre-efter-1.png`, `logging-chips-hoejre-efter-1.png` + samme to i mørkt |
| AC-L2b | Rækken har fortsat en synlig markør for at der er mere indhold | Samme screenshots |
| AC-L3a | Mellemrum mellem RPE-cellen og `Log set` ≥8dp | `dumps/dump-oevelse-udvidet-efter.xml` |
| AC-L3b | Ingen sætcelle under 48dp i nogen dimension | Samme dump |
| AC-L4a | "—" måler ≥4,5:1 i begge temaer | Token-måling + pixel-probe på `logging-list-top-efter-1.png` og `-moerk-efter-1.png` |
| AC-L4b | Datocellen er stadig 48dp høj og labelen står på én linje | Samme dump |
| AC-L5a | En dagtype på mindst 8 tegn viser hele navnet eller et synligt afkortningstegn | `logging-datostrimmel-lang-label-efter-1.png` |
| AC-L6a | Et tryk midt i rækken folder øvelsen ud — eller det gør det ikke, og så er L6 en High i næste runde | `dumps/dump-raekke-foer-tryk.xml`, `dumps/dump-raekke-efter-tryk.xml` |
| AC-L11a | Ingen `long-clickable=true` i sætbordet, ELLER et langt tryk på en celle har en synlig virkning | `dumps/dump-oevelse-udvidet-efter.xml` |
| AC-L7a | Ingen klikbar datocelle under 48dp bred | `dumps/dump-list-top-efter.xml` |
| AC-L8a | Den værdi der redigeres kan aflæses uden at flytte blikket over numpaddens overkant | `logging-numpad-vaegt-efter-1.png` |
| AC-L9a | Top-bar-overflowet indeholder kun session-handlinger | `logging-topbar-menu-efter-1.png` |
| AC-L10a | Fem clickable nav-noder i dumpet | `dumps/dump-list-top-efter.xml` |

**Stående constraint for alle ovenstående:** ingen accept må lukkes med en løsning der hæver en skriftstørrelse. Ejeren har sat det som en generel regel — skærmen bliver hurtigt klemt. Datostrimlen er det målte eksempel: 3,3dp luft i en 48dp celle. Løs på alpha, vægt, farve, plads eller rækkefølge.

## 8. State-gaps

| Tilstand | Status | Note |
| --- | --- | --- |
| Loading | Ikke set | Sider skiftede hurtigere end en capture. |
| Error | Ikke set | Ingen fejl fremkaldt. Der findes en fejlsti i `finishWorkout`'s `catch`. |
| Empty | **Dækket, to varianter** | I dag: "No workout planned" + Start Next Workout. Tidligere dag: "No session planned" + Plan Workout. To forskellige overskrifter for samme situation — bevidst eller drift, se Q2. |
| Offline | **Ikke testet** | Sætlogning skal virke uden net. Ikke eftervist i denne runde. |
| Ekstreme værdier | Delvist | 392,5 kg og 33,75 kg optræder i ejerens egne data og bryder ikke layoutet. Firecifret vægt og trecifrede reps ikke set. |
| Dark mode | **Dækket** | Fire tilstande fotograferet. |
| Large text | **Ikke testet** | Højest prioriterede manglende tilstand, givet 8sp-labels og 3,3dp luft. |
| TalkBack | **Ikke testet** | Semantik-træet er læst; oplæsningen er ikke hørt. |
| First-run | Ikke set | Ejerens database har 463 sessioner. |
| Rest-timer aktiv | **Ikke fotograferet** | `RestTimerBar` sidder i `bottomBar` over navigationen. Kræver at et rigtigt sæt logges. |
| Delvist logget session | **Ikke fotograferet** | Samme årsag. Den hyppigste rigtige tilstand på skærmen er dermed den eneste ufotograferede. |

## 9. Åbne spørgsmål til ejeren

- **Q1:** Skærmens største tekst er programnavnet (`UPPER/LOWER BENCH`), som er konstant. Dagens type (`LOWER`/`UPPER`) står i 8sp. Skal de bytte vægt? Det ændrer hvad skærmen handler om, så det er ikke mit valg.
- **Q2:** "No workout planned / Start a session or import a plan" (i dag) mod "No session planned / Upper/Lower Bench · Sun, Aug 9" (tidligere dag). To overskrifter og to knapper for samme tilstand. Bevidst skelnen mellem "i dag" og "fortid", eller drift?
- **Q3:** L4's mørke rettelse gør hviledags-markøren næsten lige så stærk som dagtype-labelen ved siden af. Acceptabelt, eller skal rangordningen bevares på bekostning af de 4,5:1?

## 10. Verifikationsplan

1. Builder implementerer efter godkendt PLAN og bekræfter med `Gemt i: <filsti>`.
2. Evidensfilerne i `docs/logging/review-evidence.md` hentes FØR qa køres. Mangler en, hentes den først.
3. L2 kræver fire screenshots (to scroll-yderpositioner x to temaer). Ét billede kan ikke lukke det kriterie — det er netop den ene position der skjuler symptomet.
4. L1 og L8 kan kun verificeres på en session med mindst ét logget sæt. Det skal ejeren gøre på sin egen enhed; instrumenterede tests må ikke køres mod den.
5. Kontrast-AC'er måles med `ui-measure` mod tokens OG med pixel-probe på et rigtigt screenshot, i begge temaer.

## 11. Åbne issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
| L1 | OPEN | High | `Finish Workout` kun i top-højre overflow, ved siden af `Delete Workout` | Builder: PLAN |
| L2 | OPEN | High | Chip-værdi ædt af fade, 1,47:1 målt | Builder: PLAN |
| L3 | OPEN | Medium | 1,1dp mellem RPE-celle og `Log set` | Builder: PLAN |
| L4 | OPEN | Medium | Hviledags-"—" 2,30:1 / 2,33:1 ved 8sp | Builder: PLAN |
| L5 | OPEN | Medium | `take(5)` afkorter dagtype uden tegn | Builder: PLAN |
| L6 | OPEN | Low | Rækketryk virkede ikke i ét forsøg; kilden siger det skal | Reproducér FØR der rettes noget |
| L11 | OPEN | Low | Fantom long-press på 9 sætceller, ingen handler i appen | Builder: PLAN |
| L7 | OPEN | Medium | 9,8dp klikbare datoceller skifter dato | Builder: PLAN |
| L8 | OPEN | Low-Med | Numpad 42,5%, indtastning 232dp væk | Builder: PLAN |
| L9 | OPEN | Low | `Backup & Restore` i session-menu | Builder: PLAN |
| L10 | OPEN | Low | Valgt `LOG`-fane mangler clickable node | Builder: PLAN |
| Q1 | OPEN | — | Programnavn vs. dagtype i hierarkiet | Ejeren svarer |
| Q2 | OPEN | — | To tomme-tilstande med hver sin ordlyd | Ejeren svarer |
| Q3 | OPEN | — | Rangordning vs. 4,5:1 i mørkt tema | Ejeren svarer |
| S1 | OPEN | — | Offline, large text, TalkBack, rest-timer og delvist logget session er ikke dækket | Ny capture-runde |
