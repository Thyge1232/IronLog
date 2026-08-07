## HEADER

**App-kontekst**

- Skærm: aktiv træningslog ("LOG"-fane), program "UPPER/LOWER BENCH",
  "Intensification · Wk 1".
- Designsprog: light theme, nær-hvide surfaces, blå primary, monospace
  typografi gennemgående, tynde dividers, minimal elevation.
- Eksisterende mønstre:
  - Ekspanderbare exercise-cards med navn, udstyr, Plan-linje, Last-linje,
    status-tæller, overflow og chevron.
  - Sættabel med SET/KG/REPS/RPE/✓.
  - ADD SET / REMOVE SETS som text buttons.
  - Rest-timer-bar med timer, −30/+30 tonal buttons og Skip som mørk filled.
  - Add Exercise som outlined button.
  - Ugestrip MON–FRI.
  - Muscle-volume-strip CHE/BCK/… med mini-bars.
  - Bottom nav: AI/ANALYTICS/LOG/PROGRAMS/LIBRARY.
- To states:
  - State A = aktiv workout, timer synlig, bottom nav skjult.
  - State B = oversigt.

**Persona-nøglekrav**

- Erfaren løfter.
- "Træt hjerne": fysisk/mental udmattelse, sved/kridt, rysten, høj musik.
- Situationel motorisk og kognitiv nedsættelse.
- Enhåndsbetjening er standard.
- Genskin fra centerlys.
- Kritiske data – aktuelt sæt, vægt, RPE – skal aflæses på under 2 sekunder.
- Ingen onboarding.
- Ingen gamification.

**Overordnede constraints**

- HANDOFF er spec-only; implementerings-AI'en skriver kode.
- Touch targets: ≥48dp standard; 56–64dp for handlinger umiddelbart efter et
  tungt sæt.
- Kontrast: ≥4,5:1 for tekst; mål ≥7:1 for kritiske tal.
- Feedback: 100–400ms; haptik på kritiske handlinger.
- Jakobs lov: bevar række/sæt-paradigmet og monospace-datasproget.
- Ingen redesign af konventionen.
- M3-vokabular som reference: FilterChip, AssistChip, FilledTonalButton,
  ModalBottomSheet, Snackbar, surfaceContainerHigh.
- Hvert ID skal kunne shippes selvstændigt, undtagen hvor afhængigheder er
  angivet.
- Verificering sker efterfølgende med REVIEW på nye screenshots af State A og
  State B.

# ID-SPECIFIK IMPLEMENTERINGS-SPEC

## #1 | Set-log-target for lille

**Problem**
Check/ring-kontroller i sættabellen er omkring 30dp – under alle standarder,
og det er primærhandlingen efter et tungt sæt.

**Placering**
✓-kolonnen i ekspanderet sættabel, State A.

**Princip**
Fitts' lov, WCAG 2.2 target size, motorisk degradering.

**Severity**
Critical.

**Implementation intent**

- Hit-target for log-kontrollen skal være mindst 56×56dp pr. sætrække.
- Visuelt ikon må forblive 24–28dp, hvis nødvendigt, men padding/hit rect skal
  nå 56dp.
- Sikr mindst 8dp luft til naboelementer, hvor det er muligt.
- Rækkehøjde må vokse til ca. 64–72dp, hvis det kræves for target size.
- Tilføj haptisk feedback ved successful log.
- Bevar grøn check + hvidt ikon som farve+ikon-mønster.
- Tilføj accessibility semantics for log/toggle-handlingen.

**Do not**

- Gør ikke hele rækken klikbar, hvis det introducerer fejlklik.
- Fjern ikke den visuelle check-status.
- Ændr ikke monospace-tallene.
- Introducer ikke ny farvepalette.

**Acceptkriterier**

1. Hit-target målt via semantics/inspector er ≥56dp i begge retninger.
2. Screenshot viser ingen overlap mellem tap-zoner og synlig luft ≥8dp.
3. Grøn check + hvidt ikon bevares.
4. Manuel test bekræfter haptik ved log.

---

## #2 | Svag redigerings-affordance på KG/REPS/RPE

**Problem**
Kort underline er eneste signifier; "hvordan ændrer jeg vægt?" er ikke
aflæselig.

**Placering**
KG/REPS/RPE-celler i sættabellen.

**Princip**
Norman signifiers, Gulf of Execution.

**Severity**
Major.

**Implementation intent**

- Hver KG/REPS/RPE-celle skal have en tap-zone på mindst 48dp.
- Underline skal være 2dp og spænde over cellens bredde.
- Tap skal åbne stepper eller ModalBottomSheet.
- Keyboard må aldrig være default editor.
- Tal forbliver ≥20sp monospace og høj kontrast, mål 7:1.
- Editor skal kunne betjenes enhåndigt.

**Do not**

- Åbn ikke keyboard som første handling.
- Ændr ikke typografi eller datapræsentation.
- Introducer ikke fri tekstinput som primær inputmetode.

**Acceptkriterier**

1. Screenshot viser underline over cellens bredde.
2. Screenshot af åbnet editor viser stepper/sheet uden tastatur.
3. Talstørrelse og farve er uændret.

---

## #3 | Ambigu statuscirkel "0/3"/"1/2"

**Problem**
Cirklen ligner checkbox/radio uden at være det.

**Placering**
Exercise-header, højre side før overflow.

**Princip**
Norman misleading affordance.

**Severity**
Major.

**Implementation intent**

- Erstat cirklen med en non-interactive AssistChip/outlined chip.
- Chip skal vise tal som "1/2".
- Ingen ripple.
- Ingen tap-funktion.
- Ingen clickable semantics.
- Accessibility label skal formidle status, fx "1 af 2 sæt gennemført".
- Mini progress-ring er tilladt, hvis tal altid forbliver synligt.

**Do not**

- Gør ikke chippen til en knap.
- Brug ikke kun farve eller ring til at vise status.
- Fjern ikke statusinformation fra headeren.

**Acceptkriterier**

1. Screenshot viser ingen radio-lignende cirkel, men chip med tal.
2. Manuel test viser ingen ripple/state-change ved tap.
3. Deuteranopi-simulering viser, at status aflæses via tal.

---

## #4 | Kontrast på Last-/Plan-linjer

**Problem**
Lys grå "Last:" og mellemblå "Plan:" falder under genskin.

**Placering**
Exercise-headerens to sekundære linjer.

**Princip**
WCAG AA 4,5:1, mål 7:1 under situationel nedsættelse.

**Severity**
Major.

**Implementation intent**

- Last-tekst skal op på mindst 4,5:1, gerne tættere på 7:1 for kritiske tal.
- Plan-blå skal op på mindst 4,5:1.
- RPE-tallet efter "@" skal have høj kontrast, mål 7:1.
- Brug eksisterende farveroller, hvis muligt.
- Bevar layout og typografi.

**Do not**

- Introducer ikke nye hues.
- Ændr ikke font weight kraftigt, medmindre kontrast kræver det.
- Ændr ikke informationens rækkefølge.

**Acceptkriterier**

1. Farveaflæsning på nyt screenshot giver ≥4,5:1 for begge linjer.
2. Layout/typografi er uændret.
3. Information er ikke farveafhængig, men ren læsbarhed.

---

## #5 | RPE som frit tal-input

**Problem**
Præcist taste-input af 0.5-steps under træthed er slip-følsomt.

**Placering**
RPE-celle i sættabellen, ekspanderet view.

**Princip**
Hicks lov, domænekonvention, motorisk træthed.

**Severity**
Major.

**Implementation intent**

- RPE-editor skal være en horisontal FilterChip-række fra 6.0 til 10.0 i
  0.5-steps.
- Chip-højde skal være mindst 48dp.
- Plan-RPE skal være pre-selected.
- Selected chip skal være filled primary med onPrimary-tekst ≥4,5:1.
- Unselected chips skal have ≥4,5:1 kontrast.
- Horisontal scroll tillades ved pladsmangel.
- Chips skal have accessibility semantics for selected state.

**Do not**

- Brug ikke numeric keyboard som default.
- Fjern ikke 0.5-steps.
- Gør ikke chip-højde lavere end 48dp.
- Vælg ikke en dropdown som primær løsning.

**Acceptkriterier**

1. Screenshot viser chip-række med 0.5-labels og korrekt default.
2. Chip-højde målt ≥48dp.
3. Unselected chips har ≥4,5:1 kontrast.

**Afhængighed**
Bygger på #2, fordi RPE-cellen først skal have redigerings-affordance.

---

## #6 | Aktivt sæt er ikke visuelt isoleret

**Problem**
Squint-test peger på Skip og grøn check – ikke på næste handling.

**Placering**
Aktiv, ikke-logget sætrække, State A, samt Skip i timer-bar.

**Princip**
Von Restorff, Nielsen #1.

**Severity**
Major.

**Implementation intent**

- Aktiv sætrække skal have en tonal container, fx surfaceContainerHigh.
- Aktiv log-kontrol skal være filled primary, 56dp, med hvidt check-ikon.
- Skip skal nedgraderes til FilledTonalButton.
- Primærfarven skal entydigt ligge hos set-log, ikke timer-Skip.
- Kontrast på aktiv række skal stadig opfylde tekstkrav.

**Do not**

- Gør ikke Skip til mørkeste eller mest mættede element.
- Fremhæv ikke timeren på bekostning af sætlogning.
- Ændr ikke inaktive rækker unødigt.

**Acceptkriterier**

1. Sløret screenshot: første fixation er aktiv rækkes log-knap.
2. Skip er ikke længere det mørkeste/mest dominerende element.
3. Øvrige rækker er visuelt uændrede.

**Afhængighed**
Bygger på #1, fordi target size skal være på plads før visuel prominens.

---

## #7 | Plate math ligger hos brugeren

**Problem**
"33.75"/"67.5" uden skivevisning flytter kompleksitet til løfteren.

**Placering**
KG-celle → ny ModalBottomSheet.

**Princip**
Teslers lov.

**Severity**
Major.

**Implementation intent**

- Tap på KG åbner ModalBottomSheet.
- Sheet skal vise plate-kombination for aktuel vægt.
- Eksempelformat: "67.5 = 2×20 + 2×10 + 2×2.5".
- Bar-/collar-antagelse skal være eksplicit i sheet.
- Stepper ±2.5 skal have targets ≥56dp.
- Forslag til næste hop baseret på Plan/Last kan vises.
- Sheet skal kunne lukkes enhåndigt fra bund-zone.
- Aritmetik skal være korrekt i forhold til KG-værdien.

**Do not**

- Kræv ikke brugeren regner plader i hovedet.
- Placer ikke primære sheet-handlinger i topzone.
- Luk ikke sheet med små targets.
- Hardcode ikke forkert bar/collar uden flag.

**Acceptkriterier**

1. Screenshot af sheet viser kombinationstekst, der matcher KG-værdien
   aritmetisk.
2. Stepper-targets målt ≥56dp.
3. Sheet kan lukkes enhåndigt.

**Afhængighed**
Bygger på #2, fordi KG-cellen skal have tap-affordance.

---

## #8 | REMOVE SETS uden undo

**Problem**
Destruktiv handling uden sikkerhedsnet, placeret ved siden af ADD SET.

**Placering**
"REMOVE SETS"-knappen under sættabellen.

**Princip**
Nielsen #5 fejlforebyggelse, slips under træthed.

**Severity**
Minor.

**Implementation intent**

- Remove udføres straks.
- Vis Snackbar i 4–5 sekunder med action "Fortryd".
- Undo skal genskabe præcis samme sæt.
- Snackbar skal placeres over timer-bar og må ikke dække sættabellen.
- Ingen modal confirm.
- Del Snackbar-infrastruktur med #9, hvor muligt.

**Do not**

- Brug ikke modal confirm som primært sikkerhedsnet.
- Slet ikke sæt uden undo-buffer.
- Dæk ikke aktiv sætlogning med Snackbar.

**Acceptkriterier**

1. Screenshot efter tap viser Snackbar med "Fortryd".
2. Manuel test viser, at undo genskaber sæt.
3. Snackbar ligger over timer-bar og dækker ikke sættabellen.

---

## #9 | Fejllogget sæt kan ikke fortrydes hurtigt

**Problem**
Når et sæt logges forkert (forkert vægt, reps eller RPE tastet under et
hårdt sæt), findes der ingen hurtig fortrydelsesvej fra den aktive skærm –
løfteren skal enten redigere cellerne manuelt eller navigere væk.

**Placering**
Logget sætrække i sættabellen, State A, umiddelbart efter tap på
log-kontrollen (#1).

**Princip**
Nielsen #5 fejlforebyggelse, slips under træthed, Norman undo/recovery.

**Severity**
Minor.

**Implementation intent**

- Efter log af et sæt vises en Snackbar med action "Fortryd" i 4–5
  sekunder, samme mønster og infrastruktur som #8.
- Fortryd genskaber sættet til ulogget tilstand med præcis samme
  vægt/reps/RPE-værdier som før tap.
- Snackbar må ikke dække sættabellen og skal placeres over timer-bar.
- Kun ét aktivt Snackbar ad gangen – et nyt log-tap eller REMOVE SETS
  erstatter en verserende Snackbar i stedet for at stable dem.
- Ingen modal confirm ved log – fortrydelsen skal være reaktiv (efter
  handlingen), ikke forebyggende, for ikke at bremse primærflowet.

**Do not**

- Tilføj ikke en bekræftelsesdialog før log – det ville modarbejde #1's
  hurtighedskrav.
- Byg ikke en separat Snackbar-komponent – genbrug #8's infrastruktur.
- Lad ikke Snackbar dække aktiv sætlogning eller timer.

**Acceptkriterier**

1. Screenshot efter log-tap viser Snackbar med "Fortryd".
2. Manuel test viser at fortryd genskaber præcis samme sætdata.
3. Kun én Snackbar er synlig ad gangen ved hurtigt på hinanden følgende
   handlinger.

**Afhængighed**
Bygger på #1 og deler infrastruktur med #8.

**[GENSKABT]** — denne ID var refereret i den oprindelige seed (i #8's
"Del Snackbar-infrastruktur med #9" og i Fase 4) men var aldrig selv
defineret. Ovenstående er rekonstrueret ud fra de referencer og appens
hårde krav om fortrydelse af fejloggede sæt. Behandles som [GENSKABT]
indtil reviewer har bekræftet den ved næste ANALYSÉR/REVIEW.

---

## #10 | Muscle-strip støjer midt i passet

**Problem**
Afskåret "QU", meget små bars og små labels har lav handlingsværdi under
sættet.

**Placering**
Øverste strip under header, State A og B.

**Princip**
Progressive disclosure, Nielsen #8 minimalisme.

**Severity**
Minor.

**Implementation intent**

- I State A: fold strippen til én chip-række ≤40dp eller skjul den.
- Ingen trunkerede labels som "QU".
- Fuld volume-data skal stadig findes i State B eller efter pas.
- Frigiv mindst 56dp vertikal plads til sættabellen, hvor muligt.
- Bevar analytics-funktionaliteten globalt.

**Do not**

- Fjern ikke feature permanent.
- Skjul ikke data uden adgang til det i State B/efter pas.
- Introducer ikke nye analytics-komponenter.

**Acceptkriterier**

1. State A-screenshot viser ingen trunkeret "QU".
2. Sætområdet har målbart større vertikal plads.
3. State B viser stadig fuld volume-data.

# IMPLEMENTERINGSRÆKKEFØLGE OG AFHÆNGIGHEDER

## Fase 1 – Critical + quick wins

Implementér:

- #1
- #4

Gate:

- #1 target size verificeret.
- #4 kontrast verificeret.
- Monospace-datasprog intakt.
- Ingen nye farver uden for paletten.

## Fase 2 – Primærflow-prominens + statusklarhed

Implementér:

- #6, afhænger af #1
- #3

Gate:

- Aktiv række er første visuelle fixation.
- Skip er nedgraderet.
- Statuscirkel er erstattet af non-interactive chip.
- Ingen utilsigtede clickable status-elementer.

## Fase 3 – Inputmønstre og systemansvar

Implementér:

- #2 først
- Derefter #7, afhænger af #2
- #5 kan parallelliseres med #7, men afhænger også af #2

Gate:

- KG/REPS/RPE har tydelig editor-affordance.
- Keyboard er ikke default.
- RPE-chips fungerer i 0.5-steps.
- Plate math vises korrekt.

## Fase 4 – Sikkerhedsnet og fælles Snackbar

Implementér:

- #8 og #9 samlet

Gate:

- Undo fungerer for både remove og log.
- Snackbar-position er korrekt.
- Ingen modal confirm.
- Haptik verificeret manuelt.

## Fase 5 – Polish

Implementér:

- #10

Gate:

- State A er mere fokuseret.
- State B bevarer data.
- Ingen trunkering.
- Sættabellen har mere plads.

# REGRESSIONSTJEK PR. FASE

For hver fase skal du verificere eller beskrive test af:

- Monospace-datasprog intakt.
- Ingen nye hues uden for paletten.
- Ingen Snackbar/timer-bar-kollision.
- Sættabellen ikke skubbet under fold eller bag navigation.
- Bottom nav forbliver skjult i State A, hvis A5 stadig gælder.
- Eksisterende exercise-card expand/collapse ikke brudt.
- ADD SET fungerer stadig.
- REMOVE SETS ikke utilsigtet ændret uden for #8.
- Rest-timer stadig aflæselig.
- Strong/Hevy-konventioner bevaret efter Jakobs lov.
- Ingen nye network dependencies i kritisk logning.
