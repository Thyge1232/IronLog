# HANDOFF — "MY PROGRAMS"

## HEADER

**Kilde**

- Screenshot: `docs/screenshots/programs-menu-foer.png` (1080×2400, fysisk telefon).
- Dette er den ENESTE kilde til denne runde. Der er ikke læst kode. Alle
  placeringer er derfor beskrevet VISUELT — builder lokaliserer selv
  composables ud fra beskrivelsen.
- Forrige `handoff.md` (LOG-skærmen, #1–#10) er snapshottet til
  `docs/handoff-history/handoff-v1.md` og er ikke længere aktiv spec.

**Kilder tilføjet ved REVIEW af Trin A**

Screenshots (alle 1080×2400, light mode, fysisk telefon):

- FØR: `programs-liste-efter-fase2.png`,
  `programs-liste-langt-navn-efter-fase2.png`,
  `programs-menu-langt-navn-efter-fase2.png`
- EFTER: `programs-liste-efter-fase3.png`,
  `programs-liste-langt-navn-efter-fase3.png`,
  `programs-menu-langt-navn-efter-fase3.png`
- EFTER, dark: `programs-liste-dark-efter-fase3.png` (leveret efter første
  REVIEW-svar; udløste FIX-P08-B og ophævede FIX-P08-A)
- Supplerende: `programs-delete-dialog-efter-fase1.png` (kun til P-14)

Kode læst fra disk som supplerende evidens, ikke som erstatning:
`Theme.kt`, `TrainingProgramListScreen.kt`, `IronLogRows.kt`, samt
`git diff` af de to ucommittede filer.

**Målemetode.** Denne runde er den første hvor tal er aflæst i PIXELS frem
for estimeret på øjemål. Skalaen er fastlagt på Continue-knappen, hvis
højde er `PrimaryActionHeight` = 56dp og måler 154 px, altså 2,75 px/dp.
Rækkehøjder er målt mellem divider-linjer i samme kolonne i før- og
efter-billedet. Kontrast er beregnet på WCAG-formlen ud fra tekstkernens
faktiske RGB, ikke ud fra tokennavne. Squint-test er kørt som gaussisk
sløring i tre radier med luminansdelta målt bagefter. Konsekvensen er, at
fire af Trin A's konklusioner går imod både builders og mine egne tidligere
estimater — se FIX-P06-A, FIX-P07-A, FIX-P11-A og FIX-P08-B.

**Squint-testens metode er korrigeret undervejs.** Første udgave målte ét
punkt pr. element og sammenlignede dermed tilfældigt en flade med en tekst.
Gældende metode er arealmiddel: elementets gennemsnitlige luminans over hele
sit fodaftryk minus en lokal baggrundsring, ved r=12/24/40 px. Alle
hierarki-udsagn i dette dokument er målt med den korrigerede metode.

**Process-note, ikke min at rette:** `docs/review-evidence.md` navngiver
screenshots `programs-list-…`, men filerne på disk hedder
`programs-liste-…`, og det krævede screenshot 12
(`programs-menu-efter-fase3.png`, menu på en normal inaktiv række) findes
ikke — kun varianten med langt navn. Regressionstjekket af FIX-P01-A er
derfor kørt på den, hvilket faktisk er den strengere test. Men konventionen
i `AGENTS.md` er brudt begge veje, og en agent der leder efter det
specificerede filnavn finder intet.

**Hvad screenshottet viser**

- Top bar: tilbage-pil, lodret blå accent, "MY PROGRAMS" i fed versal.
- Sektion "ACTIVE" (blå versal på tonal grå flade).
  - Én række: "Upper/Lower Bench" / "5 days · 29 exercises" /
    "Last trained 2d ago". Lodret blå accent-bar i venstre kant. Til højre en
    solid blå "▶ Continue" og en ⋮.
- Sektion "ARCHIVE" (blå versal).
  - Seks rækker: 5×5 Strength, Arnold Split, Bro Split, Full Body 3x,
    PPL/UL Hybrid, Push Pull Legs. Hver med struktur-linje og status-linje.
    Fem viser "Not started yet"; PPL/UL Hybrid viser "Last trained 1mo ago".
  - Hver række har KUN en ⋮ til højre. Ingen synlig primærhandling.
- Åben dropdown-menu i højre side med "▶ Activate" og "🗑 Delete" (rød).
  Menuen svæver hen over rækkerne, vertikalt spændende fra Full Body 3x ned
  over PPL/UL Hybrid.
- "+ Create Program" som lys blå tonal knap nederst til højre.
- Bottom nav: AI / ANALYTICS / LOG / PROGRAMS (valgt, blå pille) / LIBRARY.

**Persona**

Erfaren løfter, træt hjerne, enhåndsbetjening, genskin fra centerlys, ingen
onboarding. Kritisk info skal aflæses under 2 sekunder.

**Constraints**

- Spec-only. Builder skriver koden.
- Touch targets ≥48dp; 56–64dp for handlinger under træthed.
- Kontrast ≥4,5:1 for tekst; mål 7:1 for kritiske tal.
- Ingen nye hues uden for den eksisterende palet.
- Bevar row/sektion-paradigmet. Intet redesign.
- Hvert ID skal kunne shippes selvstændigt hvor intet andet er angivet.

---

# ID-SPECIFIK SPEC

## P-01 | Menuen viser ikke hvilket program den tilhører

**Severity: HØJ**

**Problem**
Den åbne dropdown svæver mellem to rækker uden nogen visuel binding til sin
ophavsrække. Ingen fremhævning, ingen anker-trekant, ingen dæmpning af de
øvrige rækker. På billedet er det ikke muligt at afgøre, om menuen hører til
Full Body 3x eller PPL/UL Hybrid — og menuen indeholder Delete.

**Placering**
Dropdown-menuen udløst af ⋮ i en program-række.

**Ønsket tilstand**

- Ophavsrækken skal være entydigt markeret, mens menuen er åben — fx tonal
  container på rækken, eller scrim over resten af listen.
- Menuen skal bære programnavnet som ikke-klikbar overskrift øverst,
  fx "Full Body 3x" i fed, adskilt af divider.
- Menuen må ikke dække sin egen ophavsrække.

**Do not**

- Løs det ikke kun med en anker-pil; navnet i menuen er det bærende signal.
- Introducér ikke ny farve til markeringen — brug eksisterende tonal flade.

**Acceptkriterier**

1. Screenshot med åben menu viser programnavnet i menuens top.
2. Ophavsrækken er visuelt markeret og ikke dækket.
3. Ingen ny hue introduceret.

---

## P-02 | Delete ligger umiddelbart under Activate

**Severity: HØJ**

**Problem**
Menuens to punkter er konstruktiv (Activate) og destruktiv (Delete), stablet
lodret med kun en tynd divider imellem og tilsyneladende ens rækkehøjde. Rødt
er eneste differentiering. Under træthed og med én hånd er det en slip væk fra
at slette et program.

**Placering**
Dropdown-menuen, de to menupunkter.

**Ønsket tilstand**

- Mindst 16dp visuel adskillelse mellem Activate og Delete, ud over divideren.
- Delete placeres sidst og adskilles i egen visuel gruppe.
- Menupunkternes højde skal være ≥48dp.
- Rødt må ikke være eneste signal: Delete beholder papirkurv-ikonet, så
  handlingen aflæses uden farvesyn.

**Do not**

- Fjern ikke Delete fra menuen.
- Gør ikke Delete til den visuelt tungeste post.

**Acceptkriterier**

1. Screenshot viser ≥16dp luft mellem de to grupper.
2. Menupunkthøjde målt ≥48dp.
3. Deuteranopi-simulering: Delete er stadig identificerbar via ikon.

### FIX-P02-A | Dropdown-fladen dækker rækkerne under sit anker

**Severity: MEDIUM (hævet fra LAV ved REVIEW af Trin A) — TRIN B**

**ESKALERET.** P-08 har ikke skabt dette problem, men har ganget dets
synlighed. Målt på `programs-menu-langt-navn-efter-fase3.png` (anker =
"Full Body 3xjjj…", femtesidste række): menufladen dækker **86,7 %** af
"+ Create Program" og efterlader en **11,3dp høj** stribe af knappens
48dp underkant stikkende ud under menuens nederste kant. Den stribe er nu
grafit #374151 på #E9ECF0 = **8,70:1**, mod #DBEAFE = **1,19:1** før Trin A.
Resten af den afklippede kontrol er altså gået fra praktisk usynlig til
skærmens mest kontrastrige fragment: en navnløs næsten-sort bjælke under en
lys menuflade, uden etiket og uden form der forklarer den. Gestalt closure
kan ikke lukke den — der er intet at lukke om.

Bemærk desuden at det symptom, ID'et oprindeligt beskrev (afklippede
"Acti…"-etiketter), IKKE optræder ved dette anker: PPL/UL Hybrids og Push
Pull Legs' Activate-knapper ligger helt inde under fladen. HVAD der klippes
afhænger stadig af ankeret — men den værste variant er nu FAB'en, ikke
knapperne.

Omskrevet efter REVIEW af Fase 2. Ordlyden fra Fase 1 ("menuen dækker
Create Program-FAB'en") var bundet til ét bestemt anker (Full Body 3x, næstsidste
række) og beskriver ikke længere fænomenet. Denne rewrite er samtidig ID'ets
FØRSTE nedskrivning: det blev parkeret verbalt i Fase 1 og har aldrig stået i
`handoff.md`. Det er selvstændigt en proces-brist — et parkeret ID uden
disk-spor findes ikke for nogen agent der læser fra disk.

**Problem (aktuel ordlyd)**
Dropdown-fladen tegnes oven på indholdet under sin ophavsrække. HVAD den dækker
afhænger af hvilken række der åbnes. Efter P-03 er det ikke længere tom
rækkeflade, men de følgende rækkers Activate-knapper: i
`programs-menu-efter-fase2.png` (anker = Bro Split) er Activate på Full Body 3x,
PPL/UL Hybrid og Push Pull Legs klippet til "Acti…", ca. 15–19dp
[ESTIMAT, MIDDEL] fra menuens eget Activate-punkt. Ved et anker længere nede i
listen dækkes i stedet "+ Create Program", som beskrevet i Fase 1.

**Analyse**
Ingen fejltap-risiko: dropdown'en konsumerer outside taps, så et tryk på en
klippet knap lukker kun menuen. Skaden er ren aflæsning — halve, afskårne
kontroller under en flade, mens den samme verbum-etiket står fuldt læselig
15dp derfra. Gestalt closure gør de klippede knapper til visuel støj snarere
end til information.

**Ønsket tilstand — PRÆCISERET ved REVIEW af Trin B-PLAN**
Menufladen må ikke efterlade fragmenter der stadig aflæses som selvstændige
kontroller. Kravet er PERCEPTUELT, ikke geometrisk: overlappet må gerne
bestå, hvis det overlappede indhold entydigt er trådt tilbage til grund.
Enten dæmpes det underliggende indhold (scrim), eller også
placeres/dimensioneres fladen så den ikke halverer en knap.

**Hvorfor perceptuelt og ikke geometrisk.** Skadesmodellen i "Analyse"
ovenfor er figur/grund, ikke overlap: en halv kontrol er støj, fordi øjet
forsøger at lukke den (Gestalt closure) og fejler. Et fragment der er trådt
tilbage til grund, forsøger øjet ikke at lukke. Et geometrisk krav ville
desuden være uopfyldeligt inden for `DropdownMenu`: Activate-knapperne fylder
x 578–889 px, og menuen hænger fra ⋮ i højre kant, så enhver brugbar
menubredde skærer knapkolonnen. Kun en menu smallere end 69dp ville undgå
det. Et geometrisk krav ville altså tvinge et komponentskifte for et
polish-ID — uproportionalt.

**Afhængighed — OMSKREVET ved REVIEW af Trin A**
Den tidligere ordlyd ("løses billigst SAMMEN med P-12: den halverede
menuflade reducerer overlappet uden selvstændig layout-ændring") er
**bortfaldet**. Den forudsatte at P-12 efterlod menuen med ét punkt. Med
P-13 (Rename) overtager Rename Activates plads, og menuen beholder to
punkter og dermed omtrent sin nuværende højde. Der kommer ingen gratis
halvering. FIX-P02-A skal derfor løses på egne præmisser — som et
placerings-/scrim-problem, ikke som et biprodukt af P-12.

**Acceptkriterier — OMSKREVET ved REVIEW af Trin B-PLAN**

Den tidligere AC1 ("viser ingen delvist afklippet knap-etiket") er ophævet.
Den var geometrisk formuleret, modsagde ID'ets egen "Ønsket tilstand", som
udtrykkeligt tilbød scrim, og modsagde den tidligere AC3, som udtrykkeligt
tilbød scrim. Tre steder i samme ID, to læsninger. Erstattet af:

1. **Figur/grund.** Intet delvist dækket element må efterlade et fragment
   der aflæses som en selvstændig kontrol. Operationaliseret: fragmentets
   kontrast mod sin UMIDDELBARE OMGIVELSE — rækkefladen for en knap,
   sidefladen for FAB'en — målt **<3:1 i BEGGE temaer**. Geometrisk overlap
   er tilladt. Figur-status er ikke.
2. **Intern læsbarhed er IKKE et kriterium.** At ordet "Acti" stadig kan
   læses inde i et nedtonet fragment er tilladt og forventet. At kræve
   fragmentets interne kontrast under 3:1 ville kræve alpha ≥0,55 og gøre
   skærmen næsten sort bag en rækkemenu — modal-vægt for en dropdown, og
   selvstændigt et Von Restorff-brud. Dette er den præcise grænse builders
   spørgsmål handlede om; den ligger her.
3. Ophavsrækken er stadig udækket OG **udæmpet** (P-01.2 uændret). Scrimmen
   må ikke røre den — det er dens markering.
4. Scrimmens egen kant må ikke falde midt i et element, og må ikke skabe
   synlig banding i tomme områder. Verificeres på screenshot, ikke i kode.
5. Verificeres på MINDST TO ankre: en række midt i listen og den nederste
   inaktive række. ID'et er ankerafhængigt, og ét screenshot har to gange nu
   skjult det aktuelle symptom.
6. Verificeres i BEGGE temaer, jf. den stående regel fra FIX-P08-B.

**Målte grænseværdier — brug disse, genberegn dem ikke**

Sort scrim, sRGB-blanding, målt på de leverede screenshots. Alle tal er
fragment mod umiddelbar omgivelse:

| alpha | Light kant/række | Light FAB/bg | Dark kant/række | Dark FAB/bg |
|---|---|---|---|---|
| 0,00 | 4,36 | 4,08 | 5,21 | 3,96 |
| 0,40 | **3,12 FEJLER** | 2,97 | 2,45 | 2,04 |
| 0,45 | 2,90 | 2,74 | 2,23 | 1,89 |
| 0,50 | 2,64 | 2,54 | 2,00 | 1,73 |

FAB-tallene forudsætter FIX-P08-B (#6B7280). Derfor skal FIX-P08-B ligge
FØR denne fix, som allerede specificeret i Trin B's rækkefølge.

---

## P-03 | Archive-rækker har ingen synlig handling

**Severity: HØJ**

**Problem**
De seks archive-rækker viser kun ⋮. Skærmens eneste synlige verber er
"Continue" på den aktive række og "Create Program". At skifte program — det
mest sandsynlige ærinde på en skærm der hedder MY PROGRAMS — er gemt bag et
ikon uden label.

**Placering**
Højre side af hver række i ARCHIVE-sektionen.

**Ønsket tilstand**

- Hver archive-række får en synlig sekundær handling til aktivering, fx en
  outlined eller tonal "Activate"-knap, højde ≥48dp.
- Den må ikke konkurrere visuelt med den aktive rækkes solide blå "Continue"
  — den forbliver skærmens eneste solide primary.
- ⋮ bevares til de øvrige handlinger.

**Do not**

- Gør ikke hele rækken til aktiverings-tap.
- Gør ikke archive-knappen solid blå.

**Acceptkriterier**

1. Screenshot viser en synlig aktiverings-handling på hver archive-række.
2. Kun ét solidt blåt element på skærmen (Continue).
3. Knaphøjde målt ≥48dp.

---

## P-04 | "ARCHIVE" beskriver ikke sit indhold

**Severity: MEDIUM — LØST (Trin A)**

**REVIEW Trin A:** LØST. `programs-liste-efter-fase3.png` viser "INACTIVE"
(AC1) og seks inaktive rækker, uændret antal (AC2). Overskriften bærer
`onSurface` som efter P-05, ikke primary — ingen regression.

Antallet: builders fravalg af komponentens `count`-parameter er korrekt —
`RowCountBadge` tegner primaryContainer/onPrimaryContainer, altså blå
ikke-interaktiv tekst, præcis det FIX-P05-A forbyder. Bemærk dog at
fravalget kun ramte *badge-vejen*; handoffets eksempel ("INACTIVE · 6") var
en TEKSTSTRENG i samme `onSurface`-label og havde ingen badge og ingen blå.
Den vej blev ikke vurderet. Da "overvej" aldrig var et acceptkriterium, og da
seks programmer tælles hurtigere end en badge aflæses (Miller: langt under 4
chunks), lukkes ID'et UDEN antal. Genåbn det ikke; hvis antallet nogensinde
ønskes, er strengvejen den FIX-P05-A-sikre.

**Problem**
Fem af de seks rækker under ARCHIVE viser "Not started yet". Det er ikke et
arkiv — det er brugerens bibliotek af programmer, der aldrig er kørt.
"Archive" signalerer kasseret/afsluttet og får ubrugte programmer til at ligne
affald.

**Placering**
Sektionsoverskriften under den aktive række.

**Ønsket tilstand**

- Omdøb til en betegnelse der dækker indholdet, fx "ALL PROGRAMS" eller
  "INACTIVE".
- Overvej at vise antal i overskriften, fx "INACTIVE · 6".

**Do not**

- Introducér ikke en tredje sektion.
- Ændr ikke sorteringen som del af dette ID.

**Acceptkriterier**

1. Screenshot viser en overskrift der ikke er "ARCHIVE".
2. Antal rækker er uændret.

---

## P-05 | Blå bruges både til labels og til handlinger

**Severity: MEDIUM**

**Problem**
Samme blå bærer: top-bar-accent, "ACTIVE"-label, "ARCHIVE"-label, den aktive
rækkes accent-bar, "Continue", "Create Program" og PROGRAMS i bottom nav.
Sektionsoverskrifter er statisk tekst uden handling, men bærer handlingsfarven.
Det udvander "blå = tryk her" på præcis den skærm hvor ét tryk starter
træningen og et andet sletter et program.

**Placering**
Sektionsoverskrifterne ACTIVE og ARCHIVE.

**Ønsket tilstand**

- Sektionsoverskrifter skifter til en neutral rolle — onSurfaceVariant eller
  onSurface — og beholder versal + fed som hierarkisignal.
- Blå reserveres til interaktive elementer og til den aktive rækkes accent-bar.

**Do not**

- Fjern ikke versalerne; hierarkiet må ikke svækkes.
- Rør ikke accent-baren på den aktive række.

**Acceptkriterier**

1. Screenshot viser ikke-blå sektionsoverskrifter.
2. Blå optræder kun på interaktive elementer plus accent-baren.
3. Sektionerne er stadig visuelt adskilt fra rækkerne.

---

## P-06 | Status-linjen er skærmens svageste tekst

**Severity: MEDIUM — LØST (Trin A, uden kodeændring)**

**REVIEW Trin A:** LØST. Builders måling er efterprøvet ved pixelaflæsning på
`programs-liste-efter-fase3.png`, ikke ved gentagelse af builders regnestykke:

- Rækkeflade: #E9ECF0.
- Struktur-linjen ("2 days · 6 exercises") og status-linjen
  ("Last trained 1mo ago") har begge tekstkerne #374151 = **8,70:1**.
- Rækketitlen er #111827 = 14,97:1. Hierarkiet mellem titel og de to
  understøttende linjer er altså intakt.
- Dark: `onSurfaceVariant` = MediumGray #9CA3AF mod background #0F0F0F =
  **7,55:1**. Aflæst fra `Theme.kt` på disk, ikke fra builders rapport.

AC1 (≥4,5:1, mål 7:1) og AC2 (layout/skriftstørrelse uændret) er opfyldt i
begge temaer. **AC3 (squint-test, tilføjet af FIX-P05-B) er opfyldt:** ved
gaussisk sløring r=8/16/24 px måler "INACTIVE"-labelens blækdelta mod sit
`surfaceVariant`-bånd 0,49/0,37/0,28, mod rækketitlens 0,30/0,21/0,19 mod
rækkefladen. Overskriften holder altså et HØJERE blækdelta end rækketitlen
hele vejen igennem sløringen, og båndet er selvstændigt lysere end
rækkefladen. Adskillelsen bæres af versaler, grad og bånd — ikke af hue.
FIX-P05-B's afgørelse holder.

**PROCES-NOTE — mit eget fejlgreb.** ID'ets Problem-afsnit påstod "lys grå på
nær-hvid". Det var forkert: teksten stod allerede på 8,70:1, det bedst
kontrasterede understøttende tekstniveau man kan få uden at gøre den lig
titlen. Jeg skrev det ud fra ét screenshot uden at læse kode — det var den
betingelse handoffet blev skrevet under, og det er præcis den fejltype
betingelsen producerer. Konsekvens fremad: kontrast-ID'er må ikke severity-
sættes på et screenshot alene; de skal enten måles i pixels eller markeres
[ESTIMAT, LAV] indtil de er det. P-06 var reelt aldrig et fund.

**Problem**
"5 days · 29 exercises" og "Last trained 2d ago" står i lys grå på nær-hvid.
Recency er det felt der fortæller hvilket program der reelt er i brug, og det
er samtidig den mest udvaskede tekst i billedet. Under genskin forsvinder den.

**Placering**
Linje to og tre i hver program-række, begge sektioner.

**Ønsket tilstand**

- Status-linjen ("Last trained …" / "Not started yet") op på mindst 4,5:1,
  mål 7:1.
- Struktur-linjen ("N days · M exercises") må forblive sekundær, men skal
  ramme mindst 4,5:1.
- Brug eksisterende farveroller. Layout og typografi uændret.

**Do not**

- Introducér ikke nye hues.
- Forøg ikke fontstørrelsen for at kompensere for kontrast.

**Acceptkriterier**

1. Farveaflæsning på nyt screenshot giver ≥4,5:1 for begge linjer.
2. Layout og skriftstørrelse er uændret.

---

## P-07 | "Not started yet" gentages fem gange

**Severity: LAV — LØST (Trin A), AC3 PENSIONERET**

**REVIEW Trin A:** AC1 og AC2 LØST, AC3 FEJLET og derefter pensioneret som
ikke-opnåelig. Målt på divider-positioner i pixels, samme kolonne i begge
screenshots:

| Måling | efter-fase2 | efter-fase3 |
|---|---|---|
| ACTIVE-række (3 linjer) | 176 px = 64,0dp | 176 px = 64,0dp |
| Hver inaktiv række | 177 px = 64,4dp | 177 px = 64,4dp |
| Sidste divider i listen | y = 1776 | y = 1776 |

Listen er **0 px kortere**. Ikke 20dp, ikke 4dp — nul.

Årsagen er, at builders præmis og MIN præmis begge var forkerte. En
tre-linjes række blev antaget til 68dp; den måler 64,0dp. Rækkerne lå altså
allerede PÅ `ProgramRowMinHeight`-gulvet før P-07, og der har aldrig været
højde at hente ved at fjerne en linje. Den frigjorte plads blev til luft
inden for gulvet — præcis det ID'ets "Do not" forbød — men det eneste
alternativ er at sænke 64dp-gulvet, som brugeren eksplicit har afvist, fordi
gulvet også er ⋮-ikonets touch-margen.

**AFGØRELSE:** AC3 ("listen er målbart kortere") er skrevet på en usand
antagelse om rækkegeometrien og kan ikke opfyldes inden for de accepterede
constraints. Den pensioneres som IKKE-ANVENDELIG, ikke som builder-fejl.
ID'ets reelle værdi — fem identiske døde linjer væk, en tredjedel mindre
blæk per række — er leveret og verificeret på screenshot 10. Ingen
builder-opgave.

**Bivirkning der gik den rigtige vej:** P-07 løste P-11. Se der.

**Restrisiko, ikke et åbent krav:** "aldrig kørt" signaleres nu ved FRAVÆR af
en linje, og fravær aflæses kun i sammenligning med en søskenderække der HAR
en. Er alle inaktive programmer aldrig-kørte, forsvinder kanalen helt. For
denne persona (erfaren løfter, eget bibliotek) er det acceptabelt, og
strukturlinjen bærer stadig rækkens identitet. Registreres her, så det ikke
genopdages som et nyt fund.

**Problem**
Fem identiske grå linjer under hinanden. De bærer ingen information ud over
fraværet af data og optager en tredjedel af hver rækkes højde.

**Placering**
Status-linjen i archive-rækker uden træningshistorik.

**Ønsket tilstand**

- Udelad linjen helt når programmet aldrig er kørt, så rækken bliver to
  linjer i stedet for tre.
- Rækker MED historik beholder deres recency-linje.
- Den frigjorte plads skal give kortere rækker, ikke ekstra luft.

**Do not**

- Erstat ikke med en anden pladsholder-tekst.
- Skjul ikke recency på rækker der faktisk har historik.

**Acceptkriterier**

1. Screenshot viser ingen "Not started yet"-linjer.
2. PPL/UL Hybrid viser stadig sin recency.
3. Listen er målbart kortere.

---

## P-08 | "Create Program" er svag for sin vigtighed

**Severity: LAV — AC1+AC2 LØST. AC3 FEJLET i BEGGE temaer. Se FIX-P08-B.**

**REVIEW Trin A:** AC1 og AC2 LØST, målt i pixels på
`programs-liste-efter-fase3.png` og krydstjekket mod tokenværdierne i
`Theme.kt` på disk:

- Knapflade #374151 mod background #E9ECF0 = **8,70:1** (AC1 ≥3:1). Før
  Trin A: #DBEAFE mod #E9ECF0 = 1,19:1.
- Label #FFFFFF mod #374151 = **10,31:1** (AC2 ≥4,5:1).
- Dark: #D1D5DB mod #0F0F0F = 13,01:1; #111827 mod #D1D5DB = 12,04:1.
- Ingen ny hue: begge værdier er eksisterende grå fra samme fil. Fravalget
  af `secondary`/`onSecondary` er korrekt begrundet — den er GraphiteLight i
  dark og måler 2,53:1, under AC1.

**AC3: FEJLET. Hårdt i dark, marginalt i light.**

`programs-liste-dark-efter-fase3.png` er nu leveret og målt.
Orchestratorens aflæsning er korrekt: FAB'en er skærmens tungeste element i
dark. Tallene bekræfter det, og de bekræfter mere end det.

**Metode-korrektion — min fejl, og den vender også light-dommen.** Min
første squint-test målte ÉT punkt i midten af hvert element. Det punkt
ramte Continues mættede blå flade, men FAB'ens HVIDE LABEL. Jeg
sammenlignede altså en flade med en tekst. Testen er kørt om som
arealmiddel: elementets gennemsnitlige luminans over hele sit fodaftryk,
minus den lokale baggrundsring, i samme tre sløringsradier. Det er den
korrekte aflæsning af "visuel vægt af et element".

Med den korrigerede metode, som leveret:

| Sløring | Light: Continue / FAB | Dark: Continue / FAB |
|---|---|---|
| r=12 | 0,581 / 0,634 → FAB (1,09×) | 0,168 / 0,468 → FAB (2,78×) |
| r=24 | 0,483 / 0,525 → FAB (1,09×) | 0,131 / 0,358 → FAB (2,73×) |
| r=40 | 0,365 / 0,390 → FAB (1,07×) | 0,092 / 0,242 → FAB (2,63×) |

FAB'en er altså tungest i BEGGE temaer og ved ALLE radier. I light er det en
kvalificeret uafgjort (1,07–1,09×, og Continue har den kanal metoden ikke
måler: skærmens eneste mættede kulør). I dark er 2,6–2,8× ikke uafgjort
under nogen aflæsning.

Understøttende, uændret: Continue 116 × 56dp ved 4,36:1 (light) / 5,21:1
(dark); Create Program 172 × 48dp ved 8,70:1 / 13,01:1. FAB'en har både
større areal og højere fladekontrast. Builders AC3-forsvar ("48dp mod
Continues 56dp") sammenligner kun højde og overser bredden.

**Diagnose:** AC1's gulv er overopfyldt i begge temaer — kravet var 3:1,
leveringen er 8,70:1 og 13,01:1. Det er 2,9× og 4,3× mere kontrast end
nødvendigt, og overskuddet er præcis det AC3 betaler. I dark forstærkes det
af polariteten: en lys masse på nær-sort bund vejer perceptuelt langt mere
end en mørk masse på lys bund af samme kontrasttal.

**Rettelse: se FIX-P08-B nedenfor.**

### FIX-P08-B | Dæmp handlingsfladen til AC1's faktiske bånd

**Severity: MEDIUM — TRIN B**

**Virkemiddel**
Flyt `NeutralActionContainer` fra sin nuværende værdi til **gray-500
#6B7280** — ét trin på den Tailwind-grå vals, paletten allerede bruger.
#6B7280 er den manglende sprosse mellem to tokens der findes i forvejen
(MediumGray #9CA3AF = gray-400 og GraphiteLight #4B5563 = gray-600). Ingen
ny hue; en manglende sprosse i en eksisterende vals.

**Konsekvens: det tema-bevidste par kan kollapse til ÉN værdi.** #6B7280
opfylder AC1 og AC2 i begge temaer på én gang:

| | Light (mod #E9ECF0) | Dark (mod #0F0F0F) |
|---|---|---|
| Flade mod baggrund (AC1 ≥3:1) | **4,08:1** | **3,97:1** |
| Hvid label mod flade (AC2 ≥4,5:1) | **4,83:1** | **4,83:1** |

`NeutralActionContainerLight`/`-Dark`-splittet og dens
`isSystemInDarkTheme()`-getter mister dermed sin begrundelse. Grunden til at
splittet fandtes — at `secondary` ikke kunne bære kravet i begge temaer — er
ikke længere i vejen.

**Simuleret resultat, målt på de leverede screenshots med FAB-fladen
ommappet til #6B7280 og samme arealmiddel-metode:**

| Sløring | Light | Dark |
|---|---|---|
| r=12 | 0,581 / 0,530 → **Continue** (1,10×) | 0,168 / 0,179 → FAB (1,07×) |
| r=24 | 0,483 / 0,439 → **Continue** (1,10×) | 0,131 / 0,150 → FAB (1,14×) |
| r=40 | 0,365 / 0,326 → **Continue** (1,12×) | 0,092 / 0,108 → FAB (1,17×) |

Light vipper fra FAB til Continue. Dark går fra 2,7× til 1,1× — altså fra
hård overtrædelse til samme kvalificerede uafgjort, som light har i dag,
hvor Continues kulørkanal gør resten. Det er den tilstand AC3 med rimelighed
kan kræve; en luminans-metode alene kan ikke give Continue en ren sejr i
dark, når blåt kun måler 5,21:1 mod nær-sort.

**Do not**

- Brug IKKE `OffWhite` (#F3F4F6) som label. Den måler **4,39:1** på #6B7280
  og FEJLER AC2. Labelen skal være `PureWhite`. Det er en reel fælde: i dark
  er `onSurface` netop OffWhite.
- Gå IKKE til gray-600 #4B5563 for at vinde AC3 tydeligere. Den måler
  **2,54:1** mod dark background og fejler AC1.
- Rør IKKE `primary`/Continue for at løse AC3 fra den anden side. Samme
  argument som FIX-P05-A: `primary` er global identitet, ikke et
  MY PROGRAMS-fund.
- Flyt IKKE knappen, og ændr ikke dens 48dp eller dens position i
  tommelzonen.

**Acceptkriterier**

1. Flade mod baggrund målt ≥3:1 i BEGGE temaer (P-08 AC1 uændret).
2. Label mod flade målt ≥4,5:1 i BEGGE temaer (P-08 AC2 uændret).
3. Squint-test som arealmiddel over elementets fodaftryk minus lokal
   baggrundsring, ved r=12/24/40 px: FAB'ens delta må **ikke overstige
   Continues med mere end 20 %** i noget tema ved nogen radius.
4. Evidens: ét light- OG ét dark-screenshot af MY PROGRAMS med lukket menu.
   Dark er fra nu af IKKE valgfrit på denne skærm.

**Interaktion med FIX-P02-A**
Dæmpningen reducerer også det afklippede fragments kontrast fra 8,70:1 til
4,08:1. Det gør FIX-P02-A mindre grelt, men **løser den ikke**: 4,08 er
stadig over FIX-P02-A's nye AC3-grænse på 3:1. Brug ikke FIX-P08-B som
argument for at lukke FIX-P02-A.

**Problem**
Knappen står i lys blå på lys baggrund nederst til højre. Den er skærmens
næstvigtigste handling, men har den laveste kontrast af alle knapper og
flyder sammen med baggrunden.

**Placering**
Nederste højre hjørne, over bottom nav.

**Ønsket tilstand**

- Hæv kontrasten mellem knapflade og baggrund til mindst 3:1.
- Labelfarve mod knapflade mindst 4,5:1.
- Den må stadig ikke overdøve "Continue".

**Do not**

- Gør den ikke solid blå.
- Flyt den ikke væk fra tommelzonen nederst til højre.

**Acceptkriterier**

1. Knapflade mod baggrund målt ≥3:1.
2. Label mod flade målt ≥4,5:1.
3. "Continue" er stadig det visuelt tungeste element.

---

## P-09 | Versale sektionsoverskrifter er 4,11:1 i dark mode [NY]

**Severity: MEDIUM**

Allokeret af reviewer efter Fase 2. Fundet af builder under P-05 og korrekt
holdt uden for P-05's acceptkriterier.

**Problem**
`IronLogGroupHeader` med `uppercaseLabel = true` tegner sin label i `primary` på
`surfaceVariant`. I dark mode giver kombinationen ca. 4,11:1 — under AA's 4,5:1
for normal tekst.

**Placering**
De tre resterende kaldsteder: `AnalyticsScreen` ×2, `ExerciseLibraryScreen` ×1.
De to kaldsteder på MY PROGRAMS er ude af problemet efter P-05.

**Ønsket tilstand**
Kontrast ≥4,5:1 i BEGGE temaer på alle kaldsteder, uden ny hue.

**Do not**
Ret det ikke ved at ændre `primary`-tokenet globalt.

**Acceptkriterier**

1. Dark-mode-screenshot af hver af de to skærme: overskrift målt ≥4,5:1.
2. Light mode uændret på de samme skærme.

**Afhængigheder**
Cross-screen. Rører to skærme der IKKE er auditeret i denne runde — kræver egen
runde, ikke en indskudt rettelse i MY PROGRAMS-loopet.

---

## P-10 | `IronLogSecondaryButton` sætter prosa i JetBrains Mono [NY]

**Severity: MEDIUM**

Allokeret af reviewer efter Fase 2 (QA's FIX-TYPO-A). PRÆEKSISTERENDE
komponentdefekt — ikke introduceret af P-03 — men P-03 gjorde symptomet synligt
på MY PROGRAMS.

**Problem**
Komponentens label er `labelMedium`, som i temaet er `DataFontFamily`
(JetBrains Mono, 12sp, letterSpacing 0.5sp). Det strider mod repoets eget SSOT,
K13 i `IronLogRows.kt:211-215`: prosa → Inter, aldrig mono. Mono er reserveret
til rene datastrenge (vægt×reps, tags).

**Observerbart symptom**
I `programs-menu-efter-fase2.png` står ordet "Activate" to gange med ca. 15dp's
afstand i hver sin skrift: rækkens knap i mono, menupunktet i Inter. "Continue"
og "Create Program" på samme skærm er Inter. Ordet ser ud til at være to
forskellige ting.

**Placering — 7 kaldsteder, 4 skærme**
`TrainingProgramListScreen` ×1 ("Activate"),
`WorkoutSessionComponents` ×3, `WorkoutSessionScreen` ×2,
`ProgramBuilderScreen` ×1 — alle med prosa-verber ("Add Exercise",
"Jump to Today", "Add Training Day").

**Ønsket tilstand**
Prosa-etiketter i komponenten sættes i Inter. `labelLarge` (Inter Medium 14sp)
er den eksisterende rolle der matcher; ingen ny typografi-token.

**Do not**
Ændr ikke `labelMedium`-tokenet i temaet — det bruges korrekt til data andre
steder. Ret komponenten, ikke tokenet.

**Skyggerisici**
Knapbredden ændrer sig ~5–10dp på alle 7 kaldsteder. Tre af de fire skærme er
ikke auditeret i denne runde.

**Acceptkriterier**

1. Screenshot af MY PROGRAMS: rækkens "Activate" og menuens "Activate" er samme
   skrift.
2. Før/efter-screenshot af de tre øvrige skærme: intet ombrud eller
   truncering opstået i de seks andre kaldsteder.

**Afhængigheder**
Cross-screen som P-09. Egen runde.

---

## P-11 | Inactive-rækkens titelbredde er faldet ~140dp [NY]

**Severity: LAV — LØST (Trin A), løst som bivirkning af P-07**

**REVIEW Trin A:** AC1 OPFYLDT. Builders beregning (70dp mod 68dp = fejler
med 2dp) er efterprøvet i pixels og holder ikke — den hviler på samme
forkerte 68dp-præmis som P-07's AC3.

| Række | efter-fase2 | efter-fase3 |
|---|---|---|
| To-linjet titel, inaktiv | 213 px = **77,5dp** | 177 px = **64,4dp** |
| ACTIVE-række (reference) | 176 px = 64,0dp | 176 px = 64,0dp |

Forskellen efter Trin A er 1 px ≈ 0,36dp, altså inden for afrundingen på en
0,5dp-divider. AC1 ("må ikke overstige den aktive rækkes højde") er opfyldt.

Bemærk retningen: FØR Trin A oversteg den to-linjede række den aktive med
13,5dp — P-11 fejlede reelt sit AC i Fase 2. P-07 fjernede den tredje linje,
og de to titel-linjer flyttede ind i den plads, den efterlod. P-07 gjorde
altså ikke P-11 værre; P-07 er grunden til at P-11 nu er opfyldt.

Ingen selvstændig rettelse. Titel-kolonnens bredde er stadig ~200dp og
ellipserer stadig ved lange navne — det er den kendte, accepterede tilstand,
og menuens overskrift (P-01.1) er stadig recovery-vejen. Lukket.

Allokeret af reviewer efter Fase 2. Ny bivirkning af P-03.

**Problem**
Activate-knappen er et nyt søskende-barn i rækkens `trailing`, og titel-kolonnen
er `weight(1f)`. Knappen måler ~110dp [ESTIMAT, HØJ] plus 8dp spacer, så
titel-kolonnen på inaktive rækker er faldet fra ~340dp til ~200dp — ca. 41 %.
`RowTitle` ellipserer efter sit maxLines, så truncering sætter ind ved et
markant kortere navn end før Fase 2. Demonstreret i
`programs-liste-langt-navn-efter-fase2.png`: navnet ombryder til to linjer OG
ellipseres, mens menuens overskrift viser flere tegn end rækken selv.

**Placering**
Titel-linjen i hver ARCHIVE-række.

**Analyse**
Ingen af de seks realistiske programnavne rammer grænsen, og menuens overskrift
er en fungerende recovery-vej. Derfor LAV. Men den skal stå på log, fordi P-07
(Fase 3) ændrer rækkens linjeantal og dermed hvad titelombruddet koster i højde.

**Ønsket tilstand**
Ingen selvstændig rettelse specificeret. Verificér sammen med P-07 på ét fælles
screenshot; specificér først hvis ombruddet da bliver dyrt.

**Acceptkriterier**

1. Efter P-07: screenshot med et to-linjet navn viser stadig en række der ikke
   overstiger den aktive rækkes højde.

**Afhængigheder**
Verificeres SAMMEN med P-07 i Fase 3. Bemærk: P-10 giver kun ~5–10dp bredde
tilbage — det er ikke en løsning på P-11.

---

## P-12 | "Activate" findes nu to gange på samme række [NY]

**Severity: MEDIUM**

Allokeret af reviewer efter Fase 2. Nyt problem introduceret af P-03.

**Problem**
Efter P-03 bærer hver inaktiv række en synlig Activate-knap, OG ⋮-menuen
beholder sit eget Activate-punkt. Verificeret fra kode: begge kalder samme
`onActivate` og ender i samme bekræftelsesdialog — de er funktionelt identiske,
ikke to grader af sikkerhed. I `programs-menu-efter-fase2.png` står de to
affordances ca. 15dp fra hinanden, samtidig synlige, i hver sin skrift (P-10).

**Placering**
⋮-menuens første punkt på inaktive rækker.

**Analyse**
Nielsen-konsistens og Sweller: to identiske affordances for én handling, side om
side, er ekstrinsisk belastning uden gevinst. Menuen nås kun ved først at trykke
⋮ — på det tidspunkt har løfteren allerede haft den synlige knap under fingeren.
Der findes ingen tilstand hvor menuens Activate er den eneste vej.

**Ønsket tilstand — REVIDERET ved REVIEW af Trin A**
Fjern stadig Activate fra ⋮-menuen. Menuen bliver IKKE enkeltformåls; den
bliver **overskrift + Rename (P-13) + 24dp-gruppeskel + Delete**.

**AFGØRELSE om P-13's indvirkning.** Brugerens Rename-ønske vælter det ENE af
P-12's to argumenter, ikke det andet:

- **Bortfaldet:** "menuen rummer kun redundans, derfor kan den blive rent
  destruktiv". Med Rename har menuen et selvstændigt, ikke-destruktivt
  formål, og det er nu det bærende argument for at menuen overhovedet
  findes.
- **Står uændret:** menuens Activate er funktionelt identisk med rækkens egen
  Activate-knap 15dp derfra, samme `onActivate`, samme bekræftelsesdialog,
  altid samtidig synlige. Der findes stadig ingen tilstand hvor menuens
  Activate er den eneste vej. Redundansen bliver ikke mindre af, at der
  kommer et ikke-redundant punkt ved siden af — den bliver mere iøjnefaldende,
  fordi menuen nu har ét punkt der giver mening og ét der ikke gør.

**Konklusion: P-12 fjerner stadig Activate.** Rename ændrer P-12's
BEGRUNDELSE og dens konsekvenser, ikke dens handling.

**Do not**
Fjern IKKE bekræftelsesdialogen — den er slip-beskyttelsen for begge veje og
skal blive på knappens vej.
Fjern IKKE menuens programnavn-overskrift (P-01.1).
Fjern IKKE ⋮-menuen selv. Efter P-13 er den ikke længere ren redundans.

**Skyggerisici — OMSKREVET**
Den tidligere ordlyd sagde at P-02's 24dp-adskillelse blev "formålsløs" og at
P-02 AC1 skulle vurderes som ikke længere anvendelig. **Det er trukket
tilbage.** Med Rename i menuen har gruppeskellet igen præcis den funktion
P-02 beskrev: konstruktiv gruppe over, destruktiv gruppe under. P-02 AC1
(≥16dp, implementeret som 24dp) er et LEVENDE krav og skal måles igen efter
Trin B. P-02.2 (≥48dp) og P-02.3 (papirkurv-ikon) er uændrede.

Sekundær skyggerisiko: menuen får en NY konstruktiv førsteplads. Ram ikke
muskelhukommelsen — den der i dag rammer menuens øverste punkt for at
aktivere, rammer efter Trin B Rename. Begge er ikke-destruktive og Rename
åbner en dialog med Cancel, så slippet er inddæmmet, men det er en reel
Jakob-afvigelse i én release.

**Acceptkriterier — REVIDERET**

1. Screenshot med åben menu på en inaktiv række viser overskrift + Rename +
   Delete, og INTET Activate-punkt.
2. Rækkens Activate-knap udløser stadig bekræftelsesdialogen med programnavn.
3. P-02.1, P-02.2 og P-02.3 er stadig opfyldt — inkl. de ≥16dp mellem den
   konstruktive og den destruktive gruppe, som nu igen adskiller noget.
4. Menu åben på den AKTIVE række viser overskrift + Rename + Delete
   (Activate har aldrig været vist der; Rename SKAL være det).

**Afhængigheder**
Implementeres SAMMEN MED P-13 i Trin B — de rører samme menu og må ikke
skydes i to omgange, da menuen mellem dem ville stå tom for konstruktive
punkter. Rækkefølge internt i Trin B: P-13 og P-12 sammen, derefter
FIX-P02-A, som nu er en selvstændig layout-opgave (se der).

---

## P-13 | Omdøbning kræver hele Program Builder [NY]

**Severity: MEDIUM**

Allokeret af reviewer efter Trin A, på brugerønske. Ikke et screenshot-fund —
det er en flow-mangel, verificeret i kode fra disk.

**Problem**
Der findes i dag én vej til at rette et programnavn: tryk på rækken.
Rækkens `onClick` er `onEdit`, som sender `OnEditProgram(id)` og navigerer
til `ProgramBuilderScreen` — en fuld editor med træningsdage, øvelser,
progression og volumen-tabeller. For at rette en stavefejl i et navn skal
løfteren altså åbne, orientere sig i og forlade appens tungeste skærm.
⋮-menuen, som er det sted en Android-bruger forventer rækkens
objekt-handlinger, tilbyder i dag kun Activate og Delete.

**Placering**
⋮-menuens punktliste, på BÅDE aktive og inaktive rækker.

**Princip**
Jakob: Strong, Hevy og Androids egne listemønstre lægger Rename i
overflow-menuen ved siden af Delete; her er den fraværende, og den vej der
findes, er ikke den forventede. Tesler/Sweller: en navneændring er en
ét-felts opgave, men koster i dag en fuld skærmnavigation, en scroll-orientering
og en tilbage-navigation. Hicks: ⋮-menuen har i dag to punkter, hvoraf det ene
er redundant (P-12) — den har kapacitet til et rigtigt punkt.

**Ønsket tilstand**

- ⋮-menuen får et **Rename**-punkt som første, konstruktive punkt, over
  P-02's gruppeskel. Delete forbliver sidst og alene i den destruktive gruppe.
- Punkthøjde ≥48dp, samme som de øvrige (P-02.2).
- Ikon + tekst, ikke tekst alene — samme dobbeltkodning som Delete. Blyant/
  edit-glyph, 18dp, tintet `onSurface` som Activate-punktets glyph er i dag.
  Aldrig `error`; Rename hører ikke til den destruktive gruppe.
- Punktet udløser en **lille dialog**, ikke en navigation: M3 AlertDialog med
  ét tekstfelt, forudfyldt med det nuværende navn og markeret, så et enkelt
  tastetryk overskriver. Bekræft/annullér. Dialogen skal kunne betjenes med
  én hånd og lukke tilbage til listen på samme scroll-position.
- Bekræft-knappen er deaktiveret ved tomt eller kun-whitespace navn.
  Constraint frem for fejlbesked (Norman).
- Ingen ny hue. Dialogen bruger samme roller som den eksisterende
  delete-bekræftelse.

**Do not**

- Naviger IKKE til `ProgramBuilderScreen` fra Rename. Gør man det, er ID'et
  ikke løst — det er kun flyttet et klik.
- Placér IKKE Rename under Delete eller inde i den destruktive gruppe.
- Fjern IKKE rækkeklik → åbn program. Rename er en TILFØJELSE; den tunge
  editor er stadig den rigtige vej til alt andet end navnet.
- Gør IKKE Rename til en inline-redigering direkte i rækken. Rækken er et
  tap-target for navigation; et redigerbart felt samme sted er en slip-fælde
  under træthed.
- Indfør IKKE en ny bekræftelsesdialog oven på Rename-dialogen. Én dialog,
  ét felt.

**Skyggerisici**

- Rækken har allerede en "edit"-betydning (rækkeklik → builder). Et
  Rename-punkt tæt på kan læses som "samme sted". Dialogens titel skal
  entydigt sige at kun navnet ændres.
- Et nyt navn ændrer rækkens titelbredde og kan udløse ombrud — se P-11 for
  den målte to-linje-adfærd. Efter P-07 er der plads, men det skal genmåles.
- Menuens overskrift (P-01.1) viser det GAMLE navn mens dialogen er åben;
  navnet skal opdateres i listen uden at menuen genåbnes med forældet tekst.
- Navnet optræder også i delete-dialogen (FIX-P01-B), i Activate-dialogen og
  i to `contentDescription`-strenge. Alle skal følge med.

**Acceptkriterier**

1. Screenshot med åben menu på en inaktiv række viser Rename som øverste
   punkt, med ikon, over gruppeskellet; Delete er stadig sidst og rød med
   papirkurv.
2. Screenshot med åben menu på den AKTIVE række viser også Rename.
3. Screenshot af Rename-dialogen: ét tekstfelt, forudfyldt med det nuværende
   navn, bekræft + annullér.
4. Før/efter-screenshot af listen: navnet er ændret i rækken, uden at
   `ProgramBuilderScreen` har været åbnet undervejs.
5. Rename-punktets højde målt ≥48dp; afstand til Delete-gruppen målt ≥16dp
   (P-02.1 genmålt).
6. Deuteranopi-simulering: Rename og Delete er stadig skelnelige på ikon
   alene, ikke kun på farve.

**Afhængigheder**
Implementeres SAMMEN MED P-12 i Trin B. Se afgørelsen i P-12 om hvorfor
Rename ikke redder menuens Activate.

---

## P-14 | Menu- og dialogflader bruger M3's lilla baseline-palet [NY]

**Severity: MEDIUM**

Allokeret af reviewer efter Trin A. Præeksisterende — ikke introduceret af
Trin A — men først målt nu. Fundet ved pixelaflæsning, ikke ved øjesyn; det
er grunden til at fire runders screenshots er gået forbi det.

**Problem**
`lightColorScheme(...)` og `darkColorScheme(...)` i `Theme.kt` sætter
`surface` og `surfaceVariant`, men INGEN af `surfaceContainer`-rollerne. M3's
komponenter falder derfor tilbage på bibliotekets egen baseline-palet, som er
lilla-tonet. Målt:

- ⋮-dropdown'ens flade: **#F3EDF7** — M3 baseline `surfaceContainer`.
  Til sammenligning er appens egne lyse flader neutralt grå: #FFFFFF,
  #F3F4F6, #E9ECF0.
- Delete-bekræftelsesdialogens flade: **#ECE6F0** — M3 baseline
  `surfaceContainerHigh`.

Begge er verificeret på tværs af faser: samme #F3EDF7 i
`programs-menu-langt-navn-efter-fase2.png` og
`-efter-fase3.png`. Det er altså stabilt, ikke en artefakt.

**Analyse**
Handoffets stående constraint er "ingen nye hues uden for den eksisterende
palet". Den er brudt af en fallback frem for af en beslutning, hvilket er
værre: ingen har valgt den, så ingen forsvarer den. Appens identitet er
neutralt grå plus én stålblå; en lilla-tonet flade introducerer en tredje
kulørfamilie præcis under menuen der indeholder Delete, og under selve
delete-dialogen. Effekten er lille pr. skærm og systematisk på tværs af dem —
Nielsen-konsistens.

**Placering**
`Theme.kt`, begge ColorSchemes. Rammer alle M3-komponenter der defaulter til
`surfaceContainer*`: DropdownMenu, AlertDialog, BottomSheet, NavigationBar,
Card, SearchBar. Altså langt ud over MY PROGRAMS.

**Ønsket tilstand**
`surfaceContainerLowest` til `surfaceContainerHighest` sættes eksplicit i
begge schemes, bygget af den eksisterende neutrale grå vals, så de danner en
monoton lysheds-trappe. Ingen ny farve opfindes.

**[TILFØJET ved REVIEW af Trin B-PLAN]** `scrim` er ligeledes usat og falder
tilbage på M3-baseline. Baseline er her ren sort og dermed harmløs, så det er
ikke en defekt på linje med ovenstående — men rollen skal sættes eksplicit i
samme omgang, så ingen fremtidig komponent bygger på en fallback ingen har
auditeret. FIX-P02-A's scrim skal indtil da bruge sort direkte, ikke rollen.

**Do not**

- Ret det IKKE ved at sætte `surfaceContainer` for sig og lade de øvrige
  falde tilbage — så bliver trappen usammenhængende i stedet for lilla.
- Ændr IKKE `surface` eller `surfaceVariant`. De er korrekte og bærer
  allerede verificerede kontrastkrav (P-05, P-06).

**Acceptkriterier**

1. Pixelaflæsning af ⋮-dropdown'ens flade: ingen kanal afviger mere end 4
   niveauer fra de øvrige, dvs. fladen er neutralt grå.
2. Samme aflæsning på delete-dialogen.
3. Tekstkontrast på begge flader målt ≥4,5:1 i BEGGE temaer efter ændringen.
4. Før/efter-screenshot af de øvrige berørte komponenttyper på mindst to
   andre skærme — bottom nav og mindst ét kort — uden utilsigtet skift.

**Afhængigheder**
Cross-screen som P-09 og P-10. Hører til Fase 5, ikke i Trin B. Men fladen
under ⋮-menuen er den mest eksponerede instans, så Trin B's
menu-screenshots skal ikke bruges som bevis for at P-14 er løst.

---

# IMPLEMENTERINGSRÆKKEFØLGE

## Fase 1 — Destruktiv sikkerhed

P-01, P-02.

Gate: menuen navngiver sit program, ophavsrækken er markeret, Delete er
adskilt og ≥48dp.

## Fase 2 — Handlingsklarhed

P-03, P-05.

Gate: archive-rækker har synlig aktivering; kun ét solidt blåt element;
sektionsoverskrifter er neutrale.

## Fase 3+4 slået sammen — kørt som TRIN A og TRIN B

### TRIN A — Læsbarhed, støj og kontrast [LUKKET]

P-04, P-06, P-07, P-11, P-08.

Gate: kontrast-AC opfyldt i light; ingen tomme status-linjer; sektionsnavn
dækker indhold; to-linjet række overstiger ikke den aktive.

**Gate-status: BESTÅET MED ÉN UNDTAGELSE.** Fire af fem ID'er er lukket
(P-04, P-06, P-07, P-11). P-08 er lukket på AC1 og AC2, men **AC3 er fejlet
i begge temaer** efter at dark-screenshottet blev leveret og squint-testen
kørt om som arealmiddel. Rettelsen er specificeret som **FIX-P08-B** og
flyttet til Trin B. To AC'er er justeret frem for opfyldt, begge efter
måling og begge dokumenteret: P-07 AC3 pensioneret som ikke-opnåelig inden
for det fastholdte 64dp-gulv, P-02 AC1 genåbnet fordi P-13 giver den noget
at adskille igen.

### TRIN B — Menuen og handlingsfladen

P-13, P-12, FIX-P08-B, derefter FIX-P02-A.

Gate: menuen har et selvstændigt ikke-destruktivt formål (Rename) og ingen
redundant Activate; P-02's gruppeskel adskiller igen noget reelt og er målt
≥16dp; "Continue" er skærmens tungeste element i BEGGE temaer målt som
arealmiddel; ingen afklippet kontrol og intet højkontrast-fragment under den
åbne menuflade, verificeret på mindst to ankre.

Rækkefølge internt: **P-13 og P-12 sammen** (samme menu; menuen må ikke stå
uden konstruktivt punkt mellem dem). **FIX-P08-B kan køre parallelt** — den
rører kun `Theme.kt` og ét kaldsted og deler ingen kode med menuen.
**FIX-P02-A til sidst**, fordi den skal måles på den dæmpede flade
FIX-P08-B efterlader. Bemærk at FIX-P02-A's tidligere "gratis" løsning via
en halveret menuflade er bortfaldet med P-13, og at FIX-P08-B reducerer men
ikke løser den — se begge ID'er.

Evidenskrav for Trin B: light OG dark af listen med lukket menu, plus menu
åben på mindst to forskellige ankre, plus Rename-dialogen.

## Fase 5 — Cross-screen komponentgæld [NY]

P-09, P-10, P-14.

Ligger UDEN FOR MY PROGRAMS-loopet. Begge rører `AnalyticsScreen`,
`ExerciseLibraryScreen`, `WorkoutSessionScreen`/`-Components` og
`ProgramBuilderScreen` — skærme der ikke er auditeret i denne runde. Må ikke
skydes ind som en fix i Fase 2–4; kræver egen ANALYSÉR af de berørte skærme,
med før/efter-screenshots pr. skærm.

Gate: kontrast ≥4,5:1 i begge temaer på alle `IronLogGroupHeader`-kaldsteder;
ingen prosa-etiket i mono; ingen af de seks øvrige knapper er brudt i ombrud.

# REGRESSIONSTJEK PR. FASE

- Den aktive række beholder sin accent-bar i venstre kant.
- "Continue" forbliver skærmens eneste solide primary.
- Bottom nav er uændret og PROGRAMS forbliver markeret.
- Rækkeklik åbner stadig programmet.
- ⋮ forbliver ≥48dp.
- Ingen nye hues uden for paletten.
- Ingen række falder under 48dp højde efter P-07.
- **[NY, efter P-13]** Rename ændrer navnet ét sted og alle steder: rækken,
  menuens overskrift, delete-dialogen, activate-dialogen og de to
  `contentDescription`-strenge.

## Regressionstjek — resultat efter TRIN A

Alle punkter målt på `programs-liste-efter-fase3.png`,
`programs-liste-langt-navn-efter-fase3.png` og
`programs-menu-langt-navn-efter-fase3.png`.

| Tjek | Resultat |
|---|---|
| Accent-bar på aktiv række | BESTÅET, uændret |
| Continue eneste solide primary | BESTÅET — FAB'en er neutral grafit, ikke blå |
| Bottom nav / PROGRAMS markeret | BESTÅET, uændret |
| ⋮ ≥48dp, lodret centreret | BESTÅET, se nedenfor |
| Ingen række under 48dp | BESTÅET — alle rækker 64,0–64,4dp |
| Nye hues | Ingen INTRODUCERET i Trin A. En præeksisterende off-palette flade er dog nu målt og allokeret som P-14 |
| Sektionsoverskrifter `onSurface` (P-05) | BESTÅET på begge headers |
| Menuen urørt i Trin A | BESTÅET |

**FIX-P01-A holder — dette var Trin A's største regressionsrisiko, og den
er efterprøvet direkte, ikke antaget.** P-07 fjerner et barn fra rækkens
content-`Column`, hvilket ændrer rækkens intrinsic minimumshøjde. Målt:

- ⋮-glyphens lodrette centrum mod rækkens centrum: afvigelse **0,00dp** i
  én-linjes inaktiv række, **0,00dp** i den aktive række, **0,18dp** i den
  to-linjede række. Ankeret følger altså stadig rækkens FAKTISKE højde, ikke
  et hardcodet gulv.
- Menuens overkant ligger 12 px ≈ **4,4dp UNDER** ophavsrækkens nederste
  divider. Menuen dækker ikke sin egen ophavsrække (P-01.2 uændret).
- Ophavsrækken bærer stadig sin tonale `Focused`-markering, synlig bag og
  omkring Activate-knappen.

Kæden `IntrinsicSize.Min` + `heightIn(min)` + `fillMaxHeight()` er altså
intakt efter at et barn forsvandt.

# REVIEW-AFGØRELSER — Fase 2

Bindende fortolkninger truffet af reviewer efter QA-runden på Fase 2. De ændrer
IKKE ordlyden i ID-specifikationerne ovenfor — builder implementerede mod dem
som skrevet. De afgør, hvordan et allerede skrevet AC skal læses ved
verifikation.

## FIX-P05-A — P-05 AC2 indsnævres

QA påpegede at top-bar-accenten (`CompactIndustrialTopBar.kt:86`) er `primary`,
ikke-interaktiv, og ikke den aktive rækkes accent-bar — og at AC2's ordlyd
("blå kun på interaktive elementer plus accent-baren") derfor formelt fejler.

AFGØRELSE: AC2 var skrevet bredere end sin egen "Placering"-sektion, som kun
nævner sektionsoverskrifterne. AC2 læses fremover som: **blå må ikke bære
ikke-interaktiv TEKST. Ikke-interaktive accent-barer er undtaget som
strukturmarkører.**

Begrundelse: P-05's skadesmodel er at blå TEKST læses som "tryk her". En 3dp ×
24dp lodret stribe er ikke tekst og har ingen tap-affordance. Den tilhører
desuden samme familie som den aktive rækkes accent-bar, som P-05 eksplicit
freder under "Do not". Accenten optræder på hver eneste skærm i appen; at ændre
den er en global identitetsændring, ikke et MY PROGRAMS-fund.

Intet nyt ID. Ingen builder-opgave. P-05 AC2 = PASS.

## FIX-P05-B — sektionsoverskrifter bliver på `onSurface`

QA påpegede at overskrifterne nu bærer `onSurface` (#111827), samme farve som
`RowTitle`, og at eneste tilbageværende adskillelse er `surfaceVariant`-båndet
(målt 1,08:1) plus versalerne. Foreslog `onSurfaceVariant`.

AFGØRELSE: **afvist. `onSurface` bevares.**

Begrundelse: `onSurfaceVariant` (#374151) er præcis farven på `RowSubtitle` og
`RowStatus` — skærmens svageste tekst, som P-06 i Fase 3 netop skal hæve. At
flytte overskriften derhen bytter én farvekollision ud med en anden, og med
den svagere af de to. Brugeren valgte allerede `onSurface` på det grundlag.
Adskillelsen skal desuden ikke bæres af hue: overskriften ejer allerede
versaler, mindre grad (labelLarge 14sp mod `RowTitle` bodyLarge 16sp),
12dp vertikal padding, sticky-position og common region. AC3 er opfyldt på de
kanaler.

Bemærk dog at AC3 er Fase 2's smalleste margin. Bindes som ekstra
acceptkriterium på P-06:

- **P-06 AC3 [tilføjet]:** efter kontrast-løftet af status-linjen skal
  sektionsoverskriften stadig kunne skelnes fra rækketitlen i en squint-test.
  Fejler den, rettes den via letterSpacing, grad eller båndkontrast — **ikke**
  via hue.

Intet nyt ID.

## FIX-TYPO-A — allokeret som P-10, egen fase

AFGØRELSE: selvstændigt ID **P-10** i den nye **Fase 5** (cross-screen
komponentgæld). Ikke en Fase 2-blocker.

Begrundelse: defekten er præeksisterende og sidder i komponenten, ikke i P-03.
De øvrige seks kaldsteder ligger på tre uauditerede skærme, og en rettelse
ændrer knapbredde alle syv steder. Den hører ikke hjemme i et gate hvis
kriterier handler om aktivering og farvebrug. P-03 hævede symptomets synlighed
fra latent til synligt — det er registreret i P-10, ikke i P-03.

## FIX-P02-A — omskrevet

Se den nye underoverskrift under P-02. Ordlyden er nu ankeruafhængig, og ID'et
står for første gang på disk.

## FIX-PROC-A — noteret, ikke min at rette

Builder skrev `docs/review-evidence.md`, som `AGENTS.md` lister under reviewers
artefakter. Rollebeskrivelserne modsiger hinanden. Noteret; orchestrator ejer
workflow-rettelsen. Indholdet af filen er i øvrigt korrekt og er brugt som
grundlag for denne review.

---

# REVIEW-AFGØRELSER — Trin A

Bindende fortolkninger truffet af reviewer efter Trin A. De ændrer ikke
ID'ernes oprindelige ordlyd — builder implementerede mod dem som skrevet — men
afgør hvordan et allerede skrevet AC skal læses ved verifikation.

## FIX-P07-A — P-07 AC3 pensioneres

AC3 ("listen er målbart kortere") hviler på en usand antagelse om, at en
tre-linjes række var højere end 64dp-gulvet. Måling: den var 64,0dp, altså
allerede på gulvet. Der var aldrig højde at hente. AC3 er IKKE-ANVENDELIG,
ikke fejlet. Ingen builder-opgave. Se P-07.

## FIX-P11-A — P-11 lukkes som løst af P-07

Builders 70-mod-68dp-beregning er efterprøvet i pixels og holder ikke:
64,4dp mod 64,0dp, altså 1 px. AC1 er opfyldt. P-11 fejlede reelt sit AC FØR
Trin A (77,5dp mod 64,0dp) og blev løst af P-07, ikke forværret af den.
Ingen selvstændig rettelse. Se P-11.

## FIX-P08-A — OPHÆVET af FIX-P08-B

**Denne afgørelse er trukket tilbage.** Den lød: "AC3 opfyldt i light,
uafgjort i dark; P-08 kan ikke lukkes uden et dark-screenshot." Screenshottet
er nu leveret, og den underliggende squint-test viste sig at være målt
forkert — ét punkt pr. element, som ramte Continues flade men FAB'ens hvide
label. Kørt om som arealmiddel fejler AC3 i BEGGE temaer. Se FIX-P08-B.

Bevaret her frem for slettet, fordi den var bindende i én runde og forklarer
hvorfor Trin A blev meldt kode-komplet med kun ét evidenspunkt udestående.

---

# REVIEW-AFGØRELSER — Trin B (PLAN)

Truffet på builders PLAN for Trin B, før implementering. De afgør
fortolkningsspørgsmål, ikke resultater.

## FIX-P02-B — scrim godkendt som løsningsvej; AC1 omskrevet

Builders fortolkning er **korrekt**, og ID'et bliver i Trin B. En scrim
opfylder AC1. Skadesmodellen er figur/grund, ikke geometri — se den
præciserede "Ønsket tilstand" og de omskrevne acceptkriterier under
FIX-P02-A.

Builders tre arkitektur-begrundelser for pr.-element-scrim frem for
fuldskærms-scrim er efterprøvet fra disk og holder alle tre: FAB'en ligger i
`floatingActionButton`-slotten (`TrainingProgramListScreen.kt:199`), altså
uden for content; bottom nav ejes af `IronLogScaffold.kt:357`, en ydre
scaffold; og en fuldskærms-scrim ville dæmpe ophavsrækken og dermed bryde
P-01.2. Pr.-element er den rigtige mekanik.

**Alpha 0,50 med gulv 0,45 er korrekt — men builder målte det forkerte
element.** Builder beregnede FAB-fragmentet. Det bindende element er
**Activate-knappens kant mod sin rækkeflade i LIGHT**, som er det dårligst
dæmpede fragment i hele opsætningen. Målt: 0,40 giver 3,12 og FEJLER; 0,45
giver 2,90 og passerer med 3 % margen; 0,50 giver 2,64. FAB'en er
tværtimod det BEDST dæmpede fragment (2,54 light / 1,73 dark). Gulvet på
0,45 er altså reelt et gulv, og strammere end builder vidste. Sænk det ikke.

**Scrim-farven skal sættes eksplicit til sort — læn den ikke på
`colorScheme.scrim`.** Builder har ret i at M3-baseline for `scrim` er ren
sort og dermed ufarlig, i modsætning til P-14's `surfaceContainer`. Men at
bygge på en rolle, der ikke er sat i skemaerne, er præcis det mønster P-14
dokumenterer som en fejlkilde. `scrim` er tilføjet P-14's liste over roller,
der skal sættes eksplicit.

**FAB-skjul under åben menu: AFVIST.** Se begrundelsen i FIX-P02-C.

## FIX-P02-C — FAB-skjul afvist

Builders supplerende forslag om at skjule "+ Create Program" mens menuen er
åben tages IKKE med. Fem grunde:

- Det er redundant. FAB-fragmentet er efter scrim det bedst dæmpede element
  på skærmen (2,54 light / 1,73 dark mod grænsen 3:1). Det er ikke problemet.
- Det løser ikke AC1. De afklippede Activate-knapper ved ankre midt i listen
  er uberørte — builder skriver det selv.
- To mekanismer for ét problem. Det er nøjagtig den redundans jeg afviste i
  P-12; afgørelsen skal være konsistent med sig selv.
- Motion uden årsag. Persona-reglen om reduced motion gælder: et element
  nederst til højre forsvinder, fordi løfteren åbnede en menu på række tre.
  Gulf of Evaluation — virkningen har ingen synlig forbindelse til
  handlingen.
- Ankerinkonsistens. Skal det være forudsigeligt, må det ske ubetinget, også
  ved ankre hvor menuen slet ikke er i nærheden af FAB'en.

Genåbnes kun hvis FAB-fragmentet mod forventning måler ≥3:1 efter scrim.

---

# REVIEW-AFGØRELSER — Trin A (fortsat)

## FIX-P08-B — AC3 fejler i begge temaer; fladen dæmpes

AC3 er fejlet: FAB'en er tungest ved alle tre sløringsradier i både light
(1,07–1,09×) og dark (2,63–2,78×). Årsagen er at AC1's gulv på 3:1 er
overopfyldt med 8,70:1 og 13,01:1. Virkemiddel: `NeutralActionContainer` →
gray-500 #6B7280, som opfylder AC1 (4,08:1 light / 3,97:1 dark) og AC2
(4,83:1 med PureWhite) i begge temaer med én værdi, og som i simulering
vipper light til Continue og bringer dark fra 2,7× til 1,1×.

**Placering: TRIN B**, parallelt med P-13/P-12 og FØR FIX-P02-A. Begrundelse
for ikke at give den en egen runde: den rører `Theme.kt` plus ét kaldsted,
begge filer Trin B åbner alligevel, og tokenparret blev først skabt i Trin A
og har kun dette ene kaldsted — blast radius er nul. Den må ikke ligge åben
som kendt kontrastdefekt mens en builder-runde kører i samme fil.

Ny stående regel: **squint-test måles som arealmiddel over elementets
fodaftryk minus lokal baggrundsring**, aldrig som enkeltpunkt. Et enkeltpunkt
sammenligner tilfældigt flade med tekst. Gælder alle fremtidige
hierarki-AC'er.

Ny stående regel: **denne skærms kontrast-AC'er verificeres i BEGGE temaer.**
Dark er ikke længere valgfrit her — to af rundens fund var usynlige i light.

## FIX-P04-A — antal i sektionsoverskriften fravælges endeligt

Builders afvisning af `count`-parameteren er korrekt (blå badge = FIX-P05-A-
brud), men ramte kun badge-vejen; strengvejen "INACTIVE · 6" blev ikke
vurderet. Da "overvej antal" aldrig var et AC, lukkes P-04 uden antal.
Genåbnes ikke.

## FIX-P06-A — kontrast-ID'er må ikke severity-sættes på screenshot alene

P-06 var aldrig et fund: teksten stod hele tiden på 8,70:1. Jeg skrev ID'et
ud fra ét screenshot uden at læse kode. Fremadrettet skal kontrast-ID'er
enten måles i pixels eller bære [ESTIMAT, LAV] indtil de er det. Gælder mig,
ikke builder.

## FIX-P02-A — eskaleret, og løsrevet fra P-12

Severity hævet LAV → MEDIUM: P-08 har gjort det afklippede fragment
7 gange mere kontrastrigt. Afhængigheden til P-12 er samtidig bortfaldet,
fordi P-13 fylder den plads Activate frigav. FIX-P02-A er nu en selvstændig
layout-opgave med to nye acceptkriterier. Se ID'et.

---

# ÅBNE ID'ER

| ID | Status | Severity | Fase |
|----|--------|----------|------|
| P-01 | LØST (Fase 1) | HØJ | — |
| P-02 | LØST (Fase 1) — AC1 genåbnes til måling i Trin B | HØJ | — |
| P-03 | LØST (Fase 2) | HØJ | — |
| P-05 | LØST (Fase 2) | MEDIUM | — |
| P-04 | LØST (Trin A) | MEDIUM | — |
| P-06 | LØST (Trin A, ingen kodeændring) | MEDIUM | — |
| P-07 | LØST (Trin A), AC3 pensioneret | LAV | — |
| P-11 | LØST (Trin A), løst af P-07 | LAV | — |
| P-08 | AC1+AC2 LØST; AC3 FEJLET i begge temaer | LAV | rettes via FIX-P08-B |
| P-13 | ÅBEN [NY] | MEDIUM | Trin B |
| P-12 | ÅBEN, revideret | MEDIUM | Trin B |
| FIX-P08-B | ÅBEN [NY] | MEDIUM | Trin B |
| FIX-P02-A | ÅBEN, eskaleret | MEDIUM | Trin B |
| P-09 | ÅBEN | MEDIUM | 5 |
| P-10 | ÅBEN | MEDIUM | 5 |
| P-14 | ÅBEN [NY] | MEDIUM | 5 |

Fase 1 og Fase 2 er lukket. Trin A er lukket på fire af fem ID'er; P-08's
AC3 fejlede da dark-evidensen kom, og bæres videre som FIX-P08-B. Trin B
rummer dermed fire poster. Fase 5 rummer tre cross-screen ID'er og ligger
uden for MY PROGRAMS-loopet.

Ingen udestående evidenskrav. Dark-screenshottet er leveret og målt.
