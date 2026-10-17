# Review-evidens — logskærmens modal sheets

Ejet af reviewer. Builder må læse den, aldrig skrive den.

Gælder `docs/modelsheet-loggings/handoffs/modelsheet-loggings-handoff.md` v1.

Orchestrator tjekker at hver fil herunder findes **før** qa køres. Mangler en, hentes den først.
En runde der lukker med CANNOT VERIFY er ikke lukket.

## Før — hvad der findes, og hvad det ikke kan bruges til

Ejeren tog otte JPG'er 2026-08-13 12:29–12:30. De ligger i denne mappe under deres oprindelige
navne, uændrede, fordi de er kildematerialet for hele runde 1.

| Fil (kort) | Tilstand |
| --- | --- |
| `..._12-29-56_...jpg` | Copy from History, kollapset, **mørkt** |
| `..._12-30-00_...jpg` | Import from Templates, top, **mørkt** |
| `..._12-30-03_...jpg` | Import from Templates, scrollet til bunden, **mørkt** — S1's bevis |
| `..._12-30-22_...jpg` | Add Exercises, grundtilstand, **mørkt** |
| `..._12-30-31_...jpg` | **Dublet** af 12-30-22. 0 afvigende samplepunkter over et 7 px-gitter |
| `..._12-30-39_...jpg` | Add Exercises, grundtilstand, **lyst** |
| `..._12-30-46_...jpg` | Import from Templates, top, **lyst** (destination Wed, Aug 12) |
| `..._12-30-53_...jpg` | Copy from History, række udfoldet, **lyst** |

**Hvad de kan bruges til:** farveprober på flade felter og fyldte chips. Efterprøvet i
`START-HER.md` punkt 6, hvor fire punkter gav identiske værdier i JPG og PNG.

**Hvad de IKKE kan bruges til:** fades, 1 px-kanter, glyf-tynde streger og alt hvad der afhænger af
en gradient. S4 kan ikke lukkes på disse filer uanset hvor grundigt man kigger.

**To captures er ikke samme tilstand:** Templates mørk står på Thu, Aug 13, Templates lys på
Wed, Aug 12. Før/efter-sammenligning mellem de to er derfor ikke gyldig for noget der afhænger af
destinationsdatoen — hvilket S1's AC2 gør.

## Efter — krævede filer

`<fase>` er rundens navn, fx `fase1`. **Alle skal være PNG hentet med
`adb exec-out screencap -p`**, ikke konverterede JPG'er.

| Fil | Skal fange | Lukker |
| --- | --- | --- |
| `sheets-templates-scrollet-lys-efter-<fase>.png` | Templates scrollet til bunden: arkets titel, destinationsdatoen og det aktuelle programnavn synlige samtidig med rækkerne | S1 AC1–AC3 |
| `sheets-templates-scrollet-moerk-efter-<fase>.png` | Samme i mørkt tema | S1 AC4 |
| `sheets-history-kollapset-efter-<fase>.png` | Copy from History uden "Copy from"-linjen, med afstanden fra titel til første sektionsheader synlig | S3 |
| `sheets-addex-chips-venstre-efter-<fase>.png` | Add Exercises ved **scrollposition 0** i muskelrækken, beskåret så venstre kant af den første chip fylder billedet | S4 |
| `sheets-history-tom-efter-<fase>.png` | `EmptyStateCompact` i Copy from History | State-gap |
| `sheets-swap-efter-<fase>.png` | Samme ark med titlen "Swap Exercise" | State-gap, aldrig set |

## Fase 1 — hentet 2026-08-13, 12:56–12:59, MØRKT TEMA KUN

Bygget og installeret fra `C:\IronLog\modelsheet-loggings`. Ingen skrivninger til ejerens data:
arkene blev åbnet og scrollet, aldrig bekræftet.

| Fil | Lukker | Målt |
| --- | --- | --- |
| `sheets-templates-scrollet-moerk-efter-fase1.png` | **S1** | Scrollet til femte program: "Import from Templates", "Adds the selected day to Fri, Aug 14" og pinnet "FULL BODY" synlige samtidig, med en række glidende ind under kickeren |
| `sheets-history-kollapset-moerk-efter-fase1.png` | **S3** | Titel direkte til "This Week"-header; ingen "Copy from"-linje |
| `sheets-addex-chips-venstre-moerk-efter-fase1.png` | **S4** | Muskelrækkens bånd `#262626` ved x=2, 10, 25, 50, 90 og 540 — ensfarvet. Valgt chip `#1E3A5F` ved både x=50 og x=90. Højre kant fader stadig: `#959CA7` → `#8A909A` → `#757A81` → `#64676E` ind mod x=1079 |

**Filen blev omdøbt fra `-lys-` til `-moerk-` efter capture.** Systemets night mode stod på `no`,
men appens `theme_mode` er `DARK` i dens egen datastore, så den følger ikke længere systemet.
Probet `#1A1A1A` på arkfladen frem for at stole på etiketten.

### Dumpet er ikke bevis for fravær her

`uiautomator dump` viste ikke "This Week", selv om headeren står tydeligt på billedet. Pinnede
sticky headers dukker ikke pålideligt op som tekstnoder. Læs dem på billedet.

## Fase 2 — hentet 2026-08-13, 13:15–13:24, BEGGE TEMAER

Ejeren gav lov til at ændre temavalget. Sat til Light, tre billeder taget, sat tilbage til Dark —
bekræftet i datastoren (`theme_mode*DARK`) og ikke kun i UI'et.

**Alle captures blev taget i én sweep og analyseret bagefter**, efter ejerens anvisning. Tidligere
runder skiftede mellem capture og analyse og holdt telefonen optaget imens.

| Fil | Lukker | Målt |
| --- | --- | --- |
| `sheets-history-fuldhoej-moerk-efter-fase2.png` | **S2** | Arkets titel y=1005 → **y=249**. Alle seks sessioner synlige uden scroll, hvor 400 dp-ruden viste seks og skjulte resten |
| `sheets-history-fuldhoej-lys-efter-fase2.png` | **S2, lyst** | Samme ark scrollet: **"Older"-sektionen synlig for første gang** |
| `sheets-templates-scrollet-lys-efter-fase2.png` | **S1, lyst** | Titel + "Adds the selected day to Fri, Aug 14" + pinnet "PPL/UL HYBRID" med sine egne rækker |
| `sheets-history-kollapset-lys-efter-fase2.png` | **S3, lyst** | Ingen "Copy from"-linje |
| `sheets-addex-chips-venstre-lys-efter-fase2.png` | **S4, lyst** | Båndet `#F3F4F6` ved x=2, 10, 25, 50, 90 og 540 — ensfarvet mod `#FDFDFD` i kanten før. Valgt chip `#DBEAFE` = token'et præcis |
| `sheets-history-udfoldet-moerk-efter-fase2.png` | State-gap | Udfoldet række med "COPY TO FRI, AUG 14" i mørkt tema. Knappen blev ikke trykket |
| `sheets-addex-soegning-moerk-efter-fase2.png` | State-gap | Søgning aktiv, chip-rækkerne til stede |
| `sheets-addex-ingen-traef-moerk-efter-fase2.png` | State-gap | "No exercises match", og begge chip-rækker forsvundet. Rejste S8, som blev trukket tilbage — se handoffen |

### S2 lukkede et state-gap som bivirkning

"Older"-sektionen stod som "aldrig set" i v1's state-gap-tabel. Den fandtes i koden på
`CopyHistoryBottomSheet.kt:130` og havde gjort det hele tiden — 400 dp-ruden viste bare aldrig
langt nok ned. En højdegrænse skjulte en hel sektion, ikke bare nogle rækker.

### Sticky-header-grænsen: to kickers på én gang

Første forsøg på S1's lyse billede fangede "PUSH PULL LEGS" og "PPL/UL HYBRID" stablet oven på
hinanden, med rækker der hørte til den nederste. Ét hak videre scroll opløste det til én pinnet
header med sine egne rækker. Det er `stickyHeader`'s normale afløsning fanget på grænsen, ikke en
fejl — men det er værd at vide, hvis nogen ser det igen og tror det er en.

### Stadig krævet efter fase 2

**De fire filer der stod her, blev leveret i selve fase 2** — S2's fuldhøje ark og de tre lyse. De
står i tabellen ovenfor med deres målinger. Punktet er lukket, ikke glemt.

Tilbage af den oprindelige kravliste står to tilstande, og de er begge state-gaps frem for ID'er:

| Fil | Skal fange | Til |
| --- | --- | --- |
| `sheets-history-tom-efter-<fase>.png` | `EmptyStateCompact` i Copy from History | State-gap, aldrig set |
| `sheets-swap-efter-<fase>.png` | Samme ark med titlen "Swap Exercise" | State-gap, aldrig set |

Ingen af dem kan fremkaldes uden at ændre ejerens data: den tomme historik kræver en konto uden
sessioner, og Swap Exercise kræver at en øvelse i dagens session byttes. **De er derfor ikke hentet,
og ingen dom i denne runde hviler på dem.** Et ID der havde brug for dem, ville være `CANNOT VERIFY`.

## Fase 3 — hentet 2026-08-13, 13:52–13:53, MØRKT TEMA

Tre direkte ejerønsker, ikke fund fra auditten. De har ingen `S`-ID i handoff v1 fordi de kom efter
den; acceptkriterierne står i `owner_decisions.md`, og handoff v2 peger derhen.

Alle captures og dumps blev taget i én sweep og analyseret bagefter, efter ejerens anvisning.

| Fil | Lukker | Målt |
| --- | --- | --- |
| `dump-addex-udstyr-case-efter-fase3.xml` | **O1** | Chip-rækken y=1924–1968: `Barbell`, `Bodyweight`, `Cable`. Rækkernes underetiket x=44, y=2124 og y=2299: `Machine`, `Barbell`. **Nul knuder med `MACHINE`/`BARBELL`/`CABLE`/`DUMBBELL`/`BODYWEIGHT`** i hele dumpet |
| `sheets-addex-udstyr-case-efter-fase3.png` | **O1** | Samme ark som billede |
| `dump-strimmel-syv-tegn-efter-fase3.xml` | **O2** | `LOWER 1…`, `LOWER 2…`, `UPPER 2…` — tre etiketter på én skærm, alle otte glyffer: syv tegn plus mærket |
| `dump-topbar-idag-efter-fase3.xml` | **O3** | Topbaren: `Intensification · Wk 2\nTODAY · UPPER 3 - SPEED`. Ingen dato. Samme dump bærer `LOWER 2…` og er derfor også O2's |
| `logging-topbar-strimmel-idag-efter-fase3.png` | **O2, O3** | Samme tilstand som billede |
| `dump-topbar-ikke-idag-efter-fase3.xml` | **O3** | 11. august: `Intensification · Wk 2\nLOWER 2 - HINGE`. Hverken dato eller `TODAY` |
| `logging-topbar-ikke-idag-efter-fase3.png` | **O3** | Samme tilstand som billede |

### Hvorfor O1 og O3 lukkes på dumps frem for pixels

Begge påstande er om **tekst**: hvilke tegn der står der, ikke hvordan de ser ud. Et dump afgør det
eksakt og kan søges for det der IKKE er der — nul versaler, ingen datostreng. Et screenshot kan kun
bekræfte det man husker at kigge efter. Billederne ligger ved siden af som kontrol af at dumpet og
skærmen viser samme tilstand.

Modsat fase 1, hvor dumpet **ikke** var bevis for fravær: pinnede sticky headers dukker ikke
pålideligt op som tekstknuder. Forskellen er at O1/O3 handler om almindelige `Text`-knuder i den
normale hierarkiflade.

### O2's tal kan ikke måles på skærmen

Syv tegn er en påstand om `capDayTypeLabel()`, ikke om bredde. Den lukkes på `DayTypeLabelTest`'s
fem tests plus dumpet, der viser at funktionens resultat faktisk når skærmen. Et screenshot ville
kun vise at teksten er kortere end før.

## Fase 4 — hentet 2026-08-13, 14:43–14:45, LYST TEMA. Lukker QA's forskel 5

QA's runde 1 fandt at det lyse Templates-billede fra fase 2 stopper ved PPL/UL HYBRID i midten,
mens **AC4 beder om bunden**. Ejeren gav lov til at skifte tema igen.

| Fil | Lukker | Målt |
| --- | --- | --- |
| `sheets-templates-bund-lys-efter-fase4.png` | **S1 AC1–AC4** | Alle fire ankre i ét billede, se nedenfor |
| `dump-templates-bund-lys-efter-fase4.xml` | **S1 AC1–AC3** | Bounds for hver af dem |

**Målt på dumpet:**

| Anker | Bounds | AC |
| --- | --- | --- |
| "Import from Templates" | `[55,249][893,337]` | AC1 |
| "Adds the selected day to Fri, Aug 14" | `[55,370][686,416]` | AC2 |
| "FULL BODY", fastgjort | `[66,482][1014,522]` | AC3 |
| "Day A", første række under kickeren | `[99,544][926,587]` | AC3 |
| "Legs" under ARNOLD SPLIT, sidste række | `[99,2035][926,2081]` | bunden er nået |

ARNOLD SPLIT er sidste program, og efter dens sidste række står kun arkfladen. **Det er bunden af
listen, ikke midten** — det var netop forskellen QA rejste.

**Målt på billedet — kickeren er reelt uigennemsigtig:** båndet ved x=700 måler `#FFFFFF` på y=486,
495, 505, 515 og 521, altså `SurfaceLight` uden indblanding. Første rækkekort begynder på y=545 med
`#F3F4F6` (`SurfaceVariantLight`). Der er en ren grænse mellem de to, så rækken der glider ind under
kickeren, skinner ikke igennem. Det er hele pointen med `Surface(color = surface)` omkring
`stickyHeader`, og her er den målt frem for beskrevet.

### Denne gang dukkede den fastgjorte header OP i dumpet

Fase 1 noterede det modsatte: "This Week" stod tydeligt på billedet og manglede i dumpet, og
konklusionen var at pinnede headers ikke kan læses der. Her står "FULL BODY" i dumpet — som den
**sidste** tekstknude, altså tegnet øverst.

Begge iagttagelser er rigtige, og forskellen er ikke forklaret. **Reglen står derfor uændret: læs en
fastgjort header på billedet.** Et dump der viser den, er en bonus; et dump der ikke gør, beviser
ingenting.

### Enheden efterladt som fundet

Tema sat til Light 14:43, tilbage til Dark 14:45, bekræftet i `user_prefs.preferences_pb`
(`theme_mode` → `DARK`) og ikke kun i UI'et. Appen står på LOG, THU 13, alle sæt 0/3 som før.
Arket blev scrollet og lukket på sit X; ingen dagrække blev trykket, og Fri, Aug 14 står stadig på
"No workout planned".

## Én agent, tre roller

Hele denne runde — handoff, implementering og denne evidensfil — er skrevet af samme agent. Filens
egen regel øverst ("ejet af reviewer, builder må aldrig skrive den") er altså ikke håndhævet af
adskilte agenter her, og den uafhængighed pipelinen antager, findes ikke i runde 1. Det er værd at
vide for den der kører `ux-qa`: den er stadig den første udenforstående der ser sagen.

## Krav til S4's billede

S4 er den eneste påstand i denne runde der står `[UMÅLT]`, og den kan ikke lukkes på et billede der
"ser rigtigt ud". Kravet er et **tal**: probe farven i venstre kant af den første chip og i dens
midte, i samme række, på en PNG. Er de ens, fader kanten ikke.

En 8 %-fade over en chipkant er få niveauers forskel. Måles den på en JPG, måler man
komprimeringen.

## Hvad et efter-billede ikke kan lukke

- **S5** — ugeinddelingen. Tilstanden kræver at klokken passerer midnat med arket åbent. Lukkes på
  kildelæsning plus en test der injicerer datoen, ikke på et screenshot.
- **S6** — `tonalElevation`. Allerede afgjort: sektionsbåndet måler `#F3F4F6`, altså tokenet
  uændret. Efter fjernelsen skal tallet være **det samme** — det er hele pointen. Et billede der
  ser anderledes ud, betyder at noget andet blev ændret.
- **S2** — er en ejerbeslutning før det er en implementering. Et screenshot kan vise hvad der blev
  valgt, ikke om valget var rigtigt.

## Enheden

Telefonen var i brug under hele runde 1, og der er derfor ikke hentet ét screenshot af reviewer.
Den holder ejerens rigtige træningshistorik. Kør aldrig `connectedAndroidTest` mod den, og spørg
før den bruges.
