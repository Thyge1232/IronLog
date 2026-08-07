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
