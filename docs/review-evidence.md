# Review evidence needed — Fase 1 (P-01, P-02)

Opdateret efter QA-runden: FIX-P01-A og FIX-P01-B er implementeret og tilføjer
screenshot 5 og 6 nedenfor. Screenshot 1–4 er uændrede krav.

Skærm: MY PROGRAMS (`TrainingProgramListScreen`).
Alle screenshots tages i **light mode**. Dark mode er stikprøvet i koden
(`RowEmphasis.Focused` = `primary` @ `HighlightAlpha` 0.15 — samme token i begge
temaer, ingen ny hue) og kræver ikke egne screenshots i denne runde.

## Påkrævede screenshots

1. `programs-menu-efter-fase1.png`
   Menu åben på en INAKTIV række (fx "Full Body 3x").
   Skal vise: programnavnet som overskrift i menuens top, divider under
   overskriften, "Activate", 24dp-adskillelsen, "Delete" med papirkurv.
   Ophavsrækken skal være synligt tonal-markeret og ikke dækket af menuen.

2. `programs-menu-active-efter-fase1.png`
   Menu åben på den AKTIVE række ("Upper/Lower Bench").
   Her findes kun "Delete" (Activate vises ikke for et aktivt program), så
   24dp-divideren er fraværende by design. Skal vise, at overskriften stadig
   navngiver programmet, og at rækkens accent-bar + "Continue" er uændrede.

3. `programs-list-closed-efter-fase1.png`
   Listen med LUKKET menu.
   Regressionstjek: ingen tonal markering hænger tilbage på nogen række, ⋮
   sidder lodret centreret i rækken som før, rækkehøjder uændrede.

4. `programs-menu-deuteranopi-efter-fase1.png`
   Deuteranopi-simulering af screenshot 1.
   AC P-02.3: Delete skal stadig kunne identificeres på papirkurv-ikonet alene.

5. `programs-menu-langt-navn-efter-fase1.png` (NY — FIX-P01-A)
   Menu åben på en række hvis programnavn ombryder til TO linjer.
   Ingen af de seedede programmer ombryder, så navnet skal først oprettes:
   "+ Create Program" → navngiv fx
   `Upper/Lower Bench Specialization Block A` → gem → åbn ⋮ på den række.
   Skal vise: rækken er ~86dp høj, og menuen åbner stadig UNDER rækkens
   underkant. Dette var fundet: ankeret var låst til rækkens 64dp-minimum, så
   menuen dækkede sin egen ophavsrække.

6. `programs-delete-dialog-efter-fase1.png` (NY — FIX-P01-B)
   Delete-bekræftelsesdialogen, åbnet fra ⋮ → Delete på en navngiven række.
   Skal vise programnavnet i brødteksten:
   `This will permanently remove "<navn>" and all associated training days.`

## Målinger reviewer skal foretage

- P-01.1: programnavnet er læsbart i menuens top.
- P-01.2: ophavsrækken er markeret OG ikke overlappet af menufladen.
- P-01.3 / P-02: ingen ny hue — markeringen er den eksisterende primary-tint.
- P-02.1: luft mellem Activate og Delete målt ≥16dp (implementeret som 24dp).
- P-02.2: begge menupunkters højde målt ≥48dp, og indbyrdes ens.
- FIX-P01-A: på screenshot 5 må menuens overkant IKKE ligge over rækkens
  underkant. Sammenlign med screenshot 1 (én-linjes navn) — ⋮-glyphen skal
  sidde lodret centreret i begge, dvs. ankeret er vokset, ikke ikonet flyttet.
- FIX-P01-B: dialogen på screenshot 6 navngiver programmet. Samme mønster som
  Activate-dialogen; sammenlign ordlyden.

## Ikke i scope for Fase 1

P-03 til P-08 var urørte i Fase 1. P-03 og P-05 er siden implementeret, se
Fase 2 nedenfor. P-04 og P-06 til P-08 er stadig urørte: "Not started yet"
gentages stadig, sektionen hedder stadig "ARCHIVE", status-linjerne har
stadig deres nuværende kontrast, og "Create Program" er uændret.

---

# Review evidence needed — Fase 2 (P-03, P-05)

Skærm: MY PROGRAMS (`TrainingProgramListScreen`).
Alle screenshots tages i **light mode**. Dark mode er bevidst ude af scope for
denne runde — se "Nyt fund" nederst; det skal specificeres af reviewer, ikke
afgøres på et Fase 2-screenshot.

Fase 1 er urørt af denne runde: menu-overskrift, 24dp-adskillelsen,
Delete-ikonet, det højde-følgende ⋮-anker og delete-dialogens programnavn skal
alle stadig opføre sig som beskrevet i Fase 1-afsnittet ovenfor.

## Påkrævede screenshots

7. `programs-list-efter-fase2.png`
   Hele listen, LUKKET menu, light mode.
   Skal vise: hver inaktiv række har nu en synlig outlined "Activate"-knap til
   venstre for sin ⋮; den aktive række har uændret "Continue" + accent-bar;
   sektionsoverskrifterne "ACTIVE" og "ARCHIVE" er neutralt grå/sorte, ikke
   blå. Dette er hoved-evidensen for både P-03 og P-05.

8. `programs-list-langt-navn-efter-fase2.png`
   Listen med det to-linjede program fra Fase 1's screenshot 5
   (`Upper/Lower Bench Specialization Block A`) synligt.
   Regressionstjek af FIX-P01-A: den nye 48dp-knap er et nyt søskende-barn i
   samme `Row` som ⋮-ankeret. Rækken skal stadig vokse til ~86dp, ⋮ skal stadig
   sidde lodret centreret, og Activate-knappen skal stå centreret i den høje
   række — ikke strække sig, og ikke klippe rækken ned til 48dp.

9. `programs-menu-efter-fase2.png`
   Menu åben på en inaktiv række, light mode.
   Regressionstjek: "Activate" findes STADIG i menuen ud over den nye knap
   (bevidst redundans), ophavsrækkens tonale markering er stadig synlig
   BAG/under den nye knap, og knappen bliver ikke ulæselig på den tonale flade.

## Målinger reviewer skal foretage

- P-03.1: en synlig aktiverings-handling på hver archive-række.
- P-03.2: kun ÉT solidt blåt element på skærmen — den aktive rækkes
  "Continue". Activate-knappen skal aflæses som outlined/tonal, ikke solid.
- P-03.3: Activate-knappens højde målt ≥48dp (implementeret som
  `SecondaryActionHeight` = 48dp).
- P-03: mindst 8dp mellem Activate-knappens højre kant og ⋮-ikonets hit-rect
  (implementeret som `Spacer(8.dp)` + `RowTrailingIconButton`s egne 8dp
  start-padding).
- P-05.1: sektionsoverskrifterne er ikke-blå.
- P-05.2: blå optræder kun på interaktive elementer plus den aktive rækkes
  accent-bar.
- P-05.3: sektionerne er stadig visuelt adskilt fra rækkerne — den tonale
  `surfaceVariant`-flade bag overskriften er urørt, kun tekstfarven er ændret.
- Regression: rækkeklik åbner stadig programmet (tap på rækkens tekstområde,
  ikke på knappen).
- TalkBack-stikprøve: hver Activate-knap oplæses med sit programnavn
  ("Activate Full Body 3x"), ikke som seks identiske "Activate".

## Nyt fund til reviewer — ikke rettet i Fase 2

**P-09 (foreslået ID) | Versale sektionsoverskrifter er 4,11:1 i dark mode**

Fundet under implementeringen af P-05, uden for dens acceptkriterier og derfor
bevidst IKKE rettet her. `IronLogGroupHeader` med `uppercaseLabel = true` tegner
sin label i `primary` på `surfaceVariant`. I dark mode giver den kombination
ca. 4,11:1 — under AA's 4,5:1 for normal tekst — på ALLE fem kaldsteder
(`TrainingProgramListScreen` ×2, `AnalyticsScreen` ×2,
`ExerciseLibraryScreen` ×1). De to kaldsteder på MY PROGRAMS er nu ude af
problemet, fordi P-05 flyttede dem til `onSurface`; de tre øvrige er uændrede
og står stadig på 4,11:1.

Dette er et cross-screen farvetoken-problem, ikke et MY PROGRAMS-problem, og
en rettelse rører to skærme der ikke er auditeret i denne runde. Reviewer bør
specificere det som selvstændigt ID med sin egen fase.

---

# Review evidence needed — Fase 3+4, TRIN A (P-04, P-06, P-07, P-11, P-08)

Skærm: MY PROGRAMS (`TrainingProgramListScreen`).
Alle screenshots tages i **light mode**. Dark mode er ude af scope for denne
runde; P-08's dark-værdier er beregnet i koden (se `Theme.kt`) og kræver ikke
eget screenshot her.

Trin A er den sammenslåede Fase 3+4 MINUS P-12 og FIX-P02-A, som ligger i
TRIN B i en senere runde. **Menuen er derfor uændret i denne runde** — den
har stadig sit Activate-punkt, og menufladen overlapper stadig som beskrevet i
FIX-P02-A. Det er bevidst, ikke en regression.

To af de fem ID'er ændrer INGEN kode:

- **P-06** er et rent verifikations-ID. `RowStatus` og `RowSubtitle` står
  begge allerede på `onSurfaceVariant` (#374151 i light) mod background
  (#E9ECF0) = **8,70:1** light / **7,55:1** dark. AC1 (≥4,5:1, mål 7:1) og
  AC2 (layout og skriftstørrelse uændret) er opfyldt uden ændring. Reviewer
  måler efter på screenshot 10.
- **P-11** er en MÅLING sammen med P-07, ikke en rettelse.
  `IronLogSecondaryButton`s `contentPadding` er urørt.

## Påkrævede screenshots

10. `programs-list-efter-fase3.png`
    Hele listen, LUKKET menu, light mode. Hoved-evidensen for Trin A.
    Skal vise: sektionsoverskriften hedder nu **"INACTIVE"** (ikke "ARCHIVE",
    og uden tal-badge); ingen "Not started yet"-linjer nogen steder;
    PPL/UL Hybrid viser stadig sin "Last trained 1mo ago"; "+ Create Program"
    står nu på en mørk grafit-flade med hvid label.

11. `programs-list-langt-navn-efter-fase3.png`
    Listen med det to-linjede program (`Upper/Lower Bench Specialization
    Block A`) synligt, LUKKET menu.
    Dette er P-11's eneste evidens — se målingerne nedenfor.

12. `programs-menu-efter-fase3.png`
    Menu åben på en inaktiv række, light mode.
    Regressionstjek af Fase 1 efter at P-07 har fjernet et barn fra rækkens
    content-`Column`: ophavsrækken er stadig tonal-markeret, menuen åbner
    stadig UNDER rækkens underkant, og ⋮ sidder stadig lodret centreret.

## Målinger reviewer skal foretage

- **P-04.1**: overskriften er ikke "ARCHIVE". (Implementeret som "INACTIVE".)
- **P-04.2**: antal rækker er uændret — seks inaktive.
- **P-04 (note)**: der er BEVIDST intet antal i overskriften.
  `IronLogGroupHeader`s `count`-parameter renderer et `RowCountBadge` i
  primaryContainer/onPrimaryContainer, dvs. blå ikke-interaktiv tekst i
  overskriften — præcis det FIX-P05-A forbyder. Handoffets "overvej at vise
  antal" er derfor fravalgt, ikke overset. Kodekommentaren ved kaldstedet
  siger hvorfor.
- **P-06.1**: status- og struktur-linje målt ≥4,5:1. Forventet 8,70:1 (light).
- **P-06.2**: layout og skriftstørrelse uændret (12sp Inter, som før).
- **P-06 AC3** (tilføjet af FIX-P05-B): squint-test — kan "INACTIVE" stadig
  skelnes fra rækketitlen? Begge bærer `onSurface`; adskillelsen ligger i
  versaler, grad (labelLarge 14sp mod bodyLarge 16sp), 12dp vertikal padding
  og `surfaceVariant`-båndet. Fejler den, rettes den via letterSpacing, grad
  eller båndkontrast — ikke via hue.
- **P-07.1**: ingen "Not started yet" nogen steder på screenshot 10.
- **P-07.2**: PPL/UL Hybrid viser stadig sin recency-linje.
- **P-07.3**: listen er målbart kortere. Forventet **4dp pr. række**, altså
  ~20dp over de fem historikløse rækker. Regnestykket: en tre-linjes række
  måler 24 + 2 + 20 + 2 + 20 = 68dp; en to-linjes måler 24 + 2 + 20 = 46dp og
  rammer dermed gulvet `ProgramRowMinHeight` = 64dp. **Gulvet er efter
  brugerbeslutning IKKE sænket** — de resterende ~18dp er bevidst efterladt
  som touch-margen. Reviewer afgør om AC3 tæller som indfriet på 4dp.
- **P-11.1**: på screenshot 11 må den to-linjede række ikke overstige den
  aktive rækkes højde. **Builder-beregning: 70dp mod 68dp — ID'et fejler sit
  AC med 2dp.** En to-linjes titel måler 2×24 + 2 + 20 = 70dp (over gulvet på
  64dp); den aktive række er uændret tre-linjet = 68dp. Reviewer skal afgøre
  om 2dp er en reel forskel eller støj, og om P-11 dermed skal specificeres
  som selvstændig rettelse. Ingen af de seks seedede programnavne ombryder,
  så screenshot 11 kræver det manuelt oprettede lange navn.
- **P-08.1**: "+ Create Program"-fladen mod background målt ≥3:1.
  Forventet **8,70:1** (Graphite #374151 mod background #E9ECF0). Før: 1,19:1.
- **P-08.2**: label mod flade målt ≥4,5:1. Forventet **10,31:1**
  (PureWhite på Graphite).
- **P-08.3**: "Continue" er stadig skærmens visuelt tungeste element.
  Knappen er NEUTRAL grå, ikke solid blå, og er 48dp mod Continues 56dp —
  P-03.2 ("kun ét solidt blåt element") er dermed også uændret.
- **P-08 (note)**: `secondary`/`onSecondary`-rollen kunne ikke bruges. Den er
  Graphite i light, men GraphiteLight (#4B5563) i dark, hvor den kun måler
  2,53:1 mod dark background — under AC1. Derfor et tema-bevidst par
  (`NeutralActionContainer`/`NeutralActionContent` i `Theme.kt`), bygget af
  eksisterende grå vals. Ingen ny hue.

## Regressionstjek — beskyttede ID'er fra lukkede faser

- **FIX-P01-A**: kæden `Modifier.height(IntrinsicSize.Min)` +
  `heightIn(min = ProgramRowMinHeight)` + `fillMaxHeight()` på ⋮-ankeret er
  urørt. P-07 fjerner et barn fra content-`Column`'en, hvilket kun ændrer
  rækkens *intrinsic* minimumshøjde (68 → 64dp via gulvet). `maxHeight` er
  stadig bundet af `IntrinsicSize.Min`, så ankerets `fillMaxHeight()` måler
  stadig rækkens faktiske højde. Verificeres på screenshot 12 (menu åbner
  under rækken) og 11 (to-linjet navn: ⋮ stadig lodret centreret).
- **P-03**: rækkens Activate-knap er urørt — samme 48dp, samme
  outlined/tonal udseende, samme `contentDescription` med programnavn.
- **P-05**: `labelColor = onSurface` er bevaret på BEGGE headers. Kun
  ARCHIVE-headerens *tekst* er ændret, ikke dens farve.
- **P-01/P-02**: menuen er slet ikke rørt i Trin A.
- Den aktive rækkes accent-bar, bottom nav, og rækkeklik→åbn program:
  uændrede.

## Ude af scope — ret det ikke

- **TRIN B (P-12 + FIX-P02-A)**: menuens redundante Activate og den
  overlappende menuflade. Senere runde.
- **FASE 5 (P-09, P-10)**: `IronLogSecondaryButton`s label står stadig i
  JetBrains Mono, og "Activate" står derfor stadig i to skrifter på
  screenshot 12. Det er en KENDT, allokeret defekt (P-10), ikke en
  forglemmelse i Trin A.

---

# Review evidence needed — TRIN B (P-13, P-12, FIX-P08-B)

Skærm: MY PROGRAMS (`TrainingProgramListScreen`).

**FIX-P02-A er IKKE med i denne runde.** Den afventer en fortolkningsafgørelse
fra reviewer og skal måles på den flade FIX-P08-B efterlader, altså efter denne
runde. Menufladen overlapper derfor stadig indholdet under sit anker præcis som
beskrevet i FIX-P02-A — det er bevidst, ikke en regression. Menuen har dog
ændret højde (Activate ud, Rename ind → uændret punktantal), så HVAD den dækker
kan have flyttet sig marginalt.

**Filnavns-konvention.** Reviewer noterede i handoffet at tidligere afsnit her
skrev `programs-list-…` mens filerne på disk hedder `programs-liste-…`, og at
det krævede `programs-menu-efter-fase3.png` derfor aldrig blev fundet. Dette
afsnit bruger **`programs-liste-…`**, altså den konvention der faktisk er på
disk. Retter man den anden vej, skal screenshot 7–12 omdøbes med.

**Dark er ikke valgfrit.** Stående regel efter FIX-P08-B: denne skærms
kontrast-AC'er verificeres i BEGGE temaer.

## Påkrævede screenshots

13. `programs-liste-efter-trinb.png`
    Hele listen, LUKKET menu, **light mode**. Hoved-evidens for FIX-P08-B.
    Skal vise: "+ Create Program" står nu på en MIDDEL grå flade (#6B7280),
    ikke den mørke grafit fra Trin A. Alt andet på listen er uændret.

14. `programs-liste-dark-efter-trinb.png`
    Samme billede i **dark mode**. FIX-P08-B AC4 kræver begge temaer, og det
    var dark der afslørede fejlen: FAB'en var 2,63–2,78× tungere end
    "Continue". Bemærk at FAB'en i dark ikke længere er LYS på mørk bund —
    polaritetsvendingen var en del af årsagen.

15. `programs-menu-inaktiv-efter-trinb.png`
    Menu åben på en INAKTIV række **midt i listen** (fx "Bro Split"), light.
    Hoved-evidens for P-12 og P-13. Skal vise, i denne rækkefølge:
    programnavn som overskrift → divider → **Rename** med blyant-ikon →
    24dp-gruppeskel → **Delete** rød med papirkurv. Der må **intet
    Activate-punkt** være.

16. `programs-menu-aktiv-efter-trinb.png`
    Menu åben på den AKTIVE række ("Upper/Lower Bench"), light.
    P-12 AC4 + P-13 AC2: menuen skal være IDENTISK opbygget med screenshot 15
    — overskrift, divider, Rename, gruppeskel, Delete. Før Trin B manglede den
    aktive rækkes menu både Activate og gruppeskellet; nu er de to rækketypers
    menuer ens. Sammenlign de to screenshots direkte.

17. `programs-rename-dialog-efter-trinb.png`
    Rename-dialogen, åbnet fra ⋮ → Rename på en navngiven række.
    Skal vise: titel "Rename Program" (konstaterende, ikke spørgende), ÉT
    OutlinedTextField forudfyldt med det nuværende navn, navnet **markeret**
    (så ét tastetryk overskriver), tastaturet fremme, og knapperne
    CANCEL + RENAME. RENAME er `primary`, ikke rød.

18. `programs-rename-dialog-tom-efter-trinb.png`
    Samme dialog efter at feltet er ryddet (eller kun indeholder mellemrum).
    Skal vise at RENAME-knappen er **deaktiveret** — constraint frem for
    fejlbesked. Der må ikke vises en fejltekst.

19. `programs-liste-omdoebt-efter-trinb.png`
    Listen umiddelbart efter en gennemført omdøbning, LUKKET menu.
    P-13 AC4: navnet er ændret i rækken, og `ProgramBuilderScreen` har ikke
    været åbnet undervejs. Scroll-positionen skal være den samme som før
    dialogen. Tag den helst på en række midt i listen, så scroll kan aflæses.

20. `programs-menu-deuteranopi-efter-trinb.png`
    Deuteranopi-simulering af screenshot 15.
    P-13 AC6 + P-02.3: Rename og Delete skal stadig kunne skelnes på ikonet
    alene (blyant mod papirkurv), ikke kun på farve.

## Målinger reviewer skal foretage

### FIX-P08-B

- **AC1**: FAB-fladen mod background målt ≥3:1 i BEGGE temaer.
  Forventet **4,08:1** light (#6B7280 mod #E9ECF0) og **3,97:1** dark
  (#6B7280 mod #0F0F0F). Før: 8,70:1 / 13,01:1.
- **AC2**: label mod flade målt ≥4,5:1 i begge temaer. Forventet **4,83:1**
  (PureWhite på #6B7280). Bemærk fælden: `OffWhite` #F3F4F6 måler kun 4,39:1
  på denne flade og ville fejle — labelen er eksplicit `PureWhite`, også i
  dark, hvor `onSurface` netop er OffWhite.
- **AC3**: squint-test som **arealmiddel** over elementets fodaftryk minus
  lokal baggrundsring, ved r=12/24/40 px. FAB'ens delta må ikke overstige
  Continues med mere end 20 % i noget tema ved nogen radius. Handoffets
  simulering forudsagde: light vipper til Continue (1,10–1,12× i Continues
  favør), dark falder fra 2,7× til 1,07–1,17×. Måles på screenshot 13 og 14.
- **Ingen ny hue**: `SlateGray` #6B7280 er gray-500, den manglende sprosse
  mellem `MediumGray` #9CA3AF (gray-400) og `GraphiteLight` #4B5563
  (gray-600) på den vals paletten allerede bruger.
- **Note om kollapset**: `NeutralActionContainerLight`/`-Dark` og den
  `isSystemInDarkTheme()`-baserede getter er **slettet**. Begge tokens er nu
  plain `val`s med én værdi i begge temaer, fordi #6B7280 bærer AC1 og AC2 i
  begge på én gang. Blast radius er ét kaldsted (FAB'en); ingen anden fil
  refererer tokenparret.

### P-12

- **AC1**: screenshot 15 viser overskrift + Rename + Delete og **intet**
  Activate-punkt.
- **AC2**: rækkens egen Activate-knap udløser stadig bekræftelsesdialogen med
  programnavn. Verificeres ved et faktisk tryk, ikke på screenshot —
  `onActivate` er bevaret på `ProgramRow`, og dialogen er urørt.
- **AC3**: P-02.1 (≥16dp mellem den konstruktive og den destruktive gruppe,
  implementeret som 12dp+12dp = 24dp), P-02.2 (punkthøjde ≥48dp) og P-02.3
  (papirkurv-ikon) genmåles på screenshot 15. Gruppeskellet adskiller nu
  Rename fra Delete i stedet for Activate fra Delete — det er igen et reelt
  skel mellem konstruktiv og destruktiv.
- **AC4**: screenshot 16 — den aktive rækkes menu viser også Rename.
- **Implementationsnote**: `HorizontalDivider(padding vertical = 12.dp)` er
  FLYTTET UD af den fjernede `if (!isActive)`-blok. Den var før betinget og
  fandtes derfor kun på inaktive rækker; nu står den altid mellem Rename og
  Delete. Det er derfor de to menuer er blevet identiske.

### P-13

- **AC1**: Rename er menuens ØVERSTE punkt, med ikon, over gruppeskellet;
  Delete er stadig sidst, rød, med papirkurv. Screenshot 15.
- **AC2**: samme på den aktive række. Screenshot 16.
- **AC3**: dialogen har ét tekstfelt, forudfyldt, med bekræft + annullér.
  Screenshot 17.
- **AC4**: navnet er ændret i listen uden at `ProgramBuilderScreen` har været
  åbnet. Screenshot 19. Rækkeklik → åbn program er UÆNDRET; Rename er en
  tilføjelse, ikke en erstatning.
- **AC5**: Rename-punktets højde målt ≥48dp (implementeret som
  `heightIn(min = 48.dp)`, samme gulv som Delete), og afstanden til
  Delete-gruppen målt ≥16dp.
- **AC6**: deuteranopi — blyant mod papirkurv. Screenshot 20. Rename-ikonet
  er tintet `onSurface`, aldrig `error`; det er den samme dobbeltkodning og
  samme 18dp-glyph som det fjernede Activate-punkt havde.
- **Skyggerisiko fra handoffet, skal tjekkes**: et nyt navn ændrer rækkens
  titelbredde og kan udløse ombrud. Omdøb i screenshot 19 til et navn der er
  langt nok til to linjer, og genmål mod P-11's AC1 (rækken må ikke overstige
  den aktive rækkes højde).
- **Navnet ét sted og alle steder** (regressionstjek-punktet tilføjet efter
  P-13): efter en omdøbning skal det nye navn stå i rækken, i menuens
  overskrift, i delete-dialogen, i activate-dialogen og i begge
  `contentDescription`-strenge. Alle fem læser samme `summary.program.name`
  fra state, som opdateres af Room-flow'et — men det skal ses, ikke antages.

## Regressionstjek — beskyttede ID'er

- **FIX-P01-A**: kæden `height(IntrinsicSize.Min)` + `heightIn(min)` +
  `fillMaxHeight()` på ⋮-ankeret er **urørt**. Menuen ligger stadig inde i den
  samme `Box`. Verificér på screenshot 15 og 16: menuen åbner stadig UNDER
  ophavsrækkens underkant, og ⋮ sidder stadig lodret centreret.
- **P-01**: menuens programnavn-overskrift og ophavsrækkens tonale
  `Focused`-markering er urørte. `menuExpanded` er stadig lokal state i
  `ProgramRow` — den er bevidst IKKE hoistet i denne runde; det hører til
  FIX-P02-A.
- **P-03**: rækkens Activate-knap, dens 48dp og dens `contentDescription` er
  urørte.
- **P-05**: `labelColor = onSurface` på begge sektionsoverskrifter.
- **P-04**: overskriften hedder stadig "INACTIVE", stadig uden antal.
- **P-07**: `formatRecency` returnerer stadig `String?`, og ingen
  "Not started yet"-linjer må dukke op igen.
- **P-02 AC2/AC3**: begge menupunkter ≥48dp og Delete med papirkurv.
- Den aktive rækkes accent-bar, bottom nav, og rækkeklik → åbn program:
  uændrede.

## Verifikation kørt af builder

`./gradlew testDebugUnitTest assembleDebug` i én invokation: **BUILD
SUCCESSFUL**, 316 tests, 0 failures, 0 errors, 0 skipped. Heraf 5 nye i
`TrainingProgramListViewModelTest` (dialog-triaden, trim+persist, den
defensive blank-guard, og uændret-navn-springer-skrivningen over).

## Ude af scope — ret det ikke

- **FIX-P02-A**: menufladen dækker stadig indholdet under sit anker, og
  "+ Create Program" kan stadig blive delvist afklippet. Fragmentets kontrast
  er dog faldet fra 8,70:1 til 4,08:1 som bivirkning af FIX-P08-B — det er
  stadig over ID'ets 3:1-grænse, så det **løser den ikke**. Egen opgave.
- **FASE 5 (P-09, P-10, P-14)**: menufladen er stadig M3's lilla
  baseline-`surfaceContainer` (#F3EDF7) på screenshot 15/16, og
  delete-dialogen stadig #ECE6F0. Det er P-14, kendt og allokeret. Brug
  IKKE denne rundes menu-screenshots som bevis for eller imod P-14.
  `IronLogSecondaryButton`s mono-label (P-10) er ligeledes urørt.

---

# Review evidence needed — TRIN B, sidste ID (FIX-P02-A)

Skærm: MY PROGRAMS (`TrainingProgramListScreen`).

Dette er Trin B's afsluttende ID. P-13, P-12 og FIX-P08-B er implementeret og
committet (`61a828d`) forud for det; FAB-tallene i FIX-P02-A's grænseværdi-tabel
forudsætter FIX-P08-B's `SlateGray` #6B7280 og kan ikke måles uden den.

**Filnavns-konvention:** `programs-…-efter-fix-p02a.png`, altså `programs-liste-`
(dansk) som i Trin B-afsnittet ovenfor, ikke `programs-list-`.

**Dark er ikke valgfrit.** Stående regel fra FIX-P08-B, og FIX-P02-A's AC1 og AC6
kræver det udtrykkeligt: kontrasten skal måles i BEGGE temaer.

**ID'et er ankerafhængigt.** AC5 kræver mindst TO ankre. HVAD menufladen klipper
afhænger af hvilken række der åbnes: et anker midt i listen klipper de følgende
rækkers Activate-knapper, et anker nederst klipper "+ Create Program". Ét
screenshot har to gange skjult det aktuelle symptom — derfor begge, i begge
temaer.

## Hvad der er implementeret (så målingerne kan tolkes)

- Menuens åbenhed er **hoistet** fra `ProgramRow`s lokale `menuExpanded` til
  `openMenuForId: Long?` på skærmniveau (`remember`, ikke ViewModel — transient
  view-state). `ProgramRow` tager nu `isMenuOpen` + `isDimmed` +
  `onMenuOpen`/`onMenuDismiss`, og `RowEmphasis.Focused` er afledt af
  `isMenuOpen` i stedet for af lokal state.
- Dæmpningen er en **pr.-element-scrim**, ikke et fuldskærms-overlay. Den lægges
  på: alle rækker UNDTAGEN ophavsrækken, begge sticky headers, sektions-divideren
  og FAB'en. Tomrum mellem elementer er UDÆMPEDE — det er derfor AC4 kan holde.
- Scrimmen er en **ren draw-modifier** (`Modifier.drawWithContent` +
  `drawOutline`), aldrig en wrapper-composable eller en padding. Ingen ny
  layout-node, derfor ingen mulighed for at flytte FIX-P01-A's intrinsiske kæde.
- Farven er **eksplicit `Color.Black`**, ikke `colorScheme.scrim`. Den rolle er
  usat i denne app (P-14) og ville falde tilbage på M3's baseline.
- Alpha er **0,50** med 0,45 som reelt gulv.

## Påkrævede screenshots

21. `programs-menu-inaktiv-midt-efter-fix-p02a.png`
    Menu åben på en INAKTIV række **midt i listen** (fx "Bro Split"),
    **light mode**. Dette er ankeret der klipper de følgende rækkers
    Activate-knapper. Skal vise: ophavsrækken udæmpet og tonal-markeret, alt
    andet trådt tilbage til grund.

22. `programs-menu-inaktiv-nederst-efter-fix-p02a.png`
    Menu åben på den **NEDERSTE inaktive række** (fx "Push Pull Legs"),
    **light mode**. Dette er ankeret der klipper "+ Create Program" — 86,7 % af
    FAB'en dækket, en 11,3dp stribe tilbage. Det er hovedevidensen for
    FAB-fragmentets måling.

23. `programs-menu-inaktiv-midt-dark-efter-fix-p02a.png`
    Samme som 21, **dark mode**.

24. `programs-menu-inaktiv-nederst-dark-efter-fix-p02a.png`
    Samme som 22, **dark mode**.

25. `programs-menu-aktiv-efter-fix-p02a.png`
    Menu åben på den AKTIVE række ("Upper/Lower Bench"), light.
    Regressionsevidens: den aktive række er nu ophavsrækken og skal derfor være
    UDÆMPET inkl. sin accent-bar og sin "Continue"; de inaktive rækker under den
    er dæmpede. Menuens opbygning skal være uændret fra screenshot 16.

26. `programs-liste-lukket-efter-fix-p02a.png`
    Hele listen med LUKKET menu, light. Regressionstjek: **ingen dæmpning må
    hænge tilbage** på nogen række, header, divider eller på FAB'en, og
    FIX-P08-B's #6B7280 skal måle sine 4,08:1 uændret. Sammenlign direkte med
    screenshot 13.

## Målinger reviewer skal foretage

### FIX-P02-A AC1 — figur/grund, fragment mod UMIDDELBAR OMGIVELSE, <3:1

Målepunkterne er de to fragmenttyper ID'et beskriver. Omgivelsen er den
UMIDDELBARE: rækkefladen for en knap, sidefladen for FAB'en — ikke skærmen som
helhed. Forventede værdier ved alpha 0,50, fra handoffets tabel:

| Målepunkt | Screenshot | Tema | Forventet | Grænse |
|---|---|---|---|---|
| Activate-knappens kant mod sin rækkeflade | 21 | light | **2,64:1** | <3:1 |
| Activate-knappens kant mod sin rækkeflade | 23 | dark | **2,00:1** | <3:1 |
| FAB-fladen mod background | 22 | light | **2,54:1** | <3:1 |
| FAB-fladen mod background | 24 | dark | **1,73:1** | <3:1 |

Til reference, udæmpet (alpha 0,00): 4,36 / 5,21 for kant/række og 4,08 / 3,96
for FAB/bg. Det er de tal der fejlede.

**Det bindende element er Activate-knappens kant mod sin rækkeflade i light** —
det dårligst dæmpede fragment i hele opsætningen, ikke FAB'en. FAB'en er
tværtimod det BEDST dæmpede. Fejler noget, fejler light kant/række først; mål
den først.

**Alpha-gulvet er reelt: 0,45.** Ved 0,40 måler light kant/række 3,12 og FEJLER.
Foreslå ikke en sænkning uden at genmåle præcis det punkt.

### FIX-P02-A AC2 — intern læsbarhed er IKKE et kriterium

Ordet "Acti" er stadig læseligt inde i fragmentet: **3,01 light / 3,69 dark**.
Det er TILLADT og forventet. Fejl ikke ID'et på det. At kræve fragmentets
interne kontrast under 3:1 ville kræve alpha ≥0,55–0,60 og gøre skærmen næsten
sort bag en rækkemenu — modal vægt for en dropdown, og selvstændigt et Von
Restorff-brud.

### FIX-P02-A AC3 — ophavsrækken udækket OG udæmpet

På screenshot 21, 22 og 25: ophavsrækken må hverken være overlappet af
menufladen eller bære dæmpningen. Mål dens `RowEmphasis.Focused`-flade
(primary @ `HighlightAlpha` 0.15) og dens titel mod nabo-rækkernes tilsvarende —
ophavsrækkens skal stå på sine udæmpede værdier, naboernes på de dæmpede.
Det er P-01.2 uændret; scrimmen må ikke røre den, for den ER dens markering.

### FIX-P02-A AC4 — scrimmens kant

- Scrimmens kant må ikke falde midt i et element. Dæmpningen er lagt pr. element,
  så hver kant falder på en elementgrænse; verificér det på screenshot, ikke i
  kode.
- Ingen synlig banding i tomme områder. Tomrummet mellem elementer og under
  listen er bevidst UDÆMPET, og sektions-dividerens dæmpning ligger efter dens
  8dp padding, altså på selve 1dp-linjen og ikke på tomrummet omkring den.
- Bemærk med vilje: `IronLogRow`s egen 0,5dp bunddivider tegnes uden for den
  modifier rækken modtager og er derfor UDÆMPET. Det er en hårlinje i
  `outlineVariant`, ikke et fragment af en kontrol, og ligger uden for AC1's
  målepunkter. Registreret her, så det ikke genopdages som et fund.

### FIX-P02-A AC5 og AC6

- **AC5**: begge ankre er dækket af screenshot 21/23 (midt i listen) og 22/24
  (nederste inaktive række).
- **AC6**: begge temaer er dækket af 21+23 og 22+24.

## Regressionstjek — beskyttede ID'er

- **FIX-P01-A**: kæden `Modifier.height(IntrinsicSize.Min)` +
  `heightIn(min = ProgramRowMinHeight)` + `fillMaxHeight()` på ⋮-ankeret er
  **urørt**. Scrimmen er tilføjet som `drawWithContent` EFTER
  `height(IntrinsicSize.Min)` i samme kæde; en draw-modifier har ingen
  layout-node og kan ikke ændre en intrinsisk måling. Reviewer har verificeret
  kæden til 0,00–0,18dp afvigelse — genmål den på screenshot 21 og 25: menuen
  skal stadig åbne UNDER ophavsrækkens underkant, og ⋮ skal stadig sidde lodret
  centreret. Tag gerne et supplerende skud på det to-linjede navn
  (`Upper/Lower Bench Specialization Block A`), som er den strengere test.
- **P-01.2**: ophavsrækken udækket OG udæmpet — se AC3 ovenfor.
- **P-01.1**: menuens programnavn-overskrift er urørt.
- **P-03**: rækkens Activate-knap er urørt — samme 48dp, samme outlined/tonale
  udseende, samme `contentDescription` med programnavn. Den er dæmpet på de
  IKKE-valgte rækker og udæmpet på ophavsrækken; dens egne farveroller er ikke
  ændret.
- **P-05**: `labelColor = onSurface` på begge sektionsoverskrifter er urørt.
  Kun headerens tegning dæmpes, ikke dens token.
- **P-02 AC1/AC2/AC3**: 24dp mellem den konstruktive og den destruktive gruppe,
  punkthøjde ≥48dp, papirkurv-ikon. Menuens indhold er slet ikke rørt af dette
  ID — genmål på screenshot 21.
- **P-13**: Rename-punktet og Rename-dialogen er urørte. Verificér at Rename
  stadig lukker menuen: menupunktets `onClick` kalder nu `onMenuDismiss()` i
  stedet for at sætte lokal state, hvilket er den samme handling ét niveau oppe.
- **P-12**: intet Activate-punkt i menuen, og menuen er stadig identisk på
  aktive og inaktive rækker (screenshot 21 mod 25).
- **FIX-P08-B**: `SlateGray` #6B7280 på FAB'en er urørt. Dæmpningen tegnes OVEN
  PÅ knappen mens menuen er åben og forsvinder helt når den lukkes — mål
  4,08:1 igen på screenshot 26.
- **Interaktion**: ⋮ på række A mens menuen står åben på række B. Dropdown'en
  konsumerer outside taps, så det første tryk lukker menuen (`onMenuDismiss` →
  `openMenuForId = null`) og dæmpningen forsvinder i samme frame. Der må ikke
  kunne stå to menuer åbne, og der må ikke blive en dæmpning hængende uden en
  åben menu.
- Den aktive rækkes accent-bar, bottom nav, og rækkeklik → åbn program:
  uændrede.

## Verifikation kørt af builder

`./gradlew testDebugUnitTest assembleDebug` i én invokation: **BUILD SUCCESSFUL
in 23s**, 49 actionable tasks. `testDebugUnitTest`: **316 tests, 0 failures,
0 errors, 0 skipped** — uændret mod Trin B's baseline. FIX-P02-A tilføjer ingen
tests: ændringen er ren Compose-tegning og state-hoisting uden testbar
ViewModel-overflade, og `ProgramRow` er en Composable uden instrumenterings-setup
i dette repo.

## Ude af scope — ret det ikke

- **FASE 5 (P-09, P-10, P-14)**: menufladen er STADIG M3's lilla
  baseline-`surfaceContainer` (#F3EDF7), og delete-dialogen #ECE6F0 — også på
  denne rundes screenshots, hvor menuen nu er det eneste udæmpede element ved
  siden af ophavsrækken og derfor mere iøjnefaldende end før. Det er P-14,
  kendt og allokeret, og reviewer har netop tilføjet `scrim` til P-14's liste
  over usatte roller. Brug IKKE disse screenshots som bevis for eller imod P-14.
  `IronLogSecondaryButton`s mono-label (P-10) er ligeledes urørt, så "Activate"
  står stadig i to skrifter.
- **Analytics**: `ui/screens/analytics/*`, `AnalyticsDao.kt`,
  `AnalyticsRepository.kt`, `domain/ReadinessTrend.kt` og
  `docs/analytics-audit.md` er ikke rørt.
