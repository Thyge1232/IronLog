# HANDOFF — "MY PROGRAMS"

## HEADER

**Kilde**

- Screenshot: `docs/screenshots/programs-menu-foer.png` (1080×2400, fysisk telefon).
- Dette er den ENESTE kilde til denne runde. Der er ikke læst kode. Alle
  placeringer er derfor beskrevet VISUELT — builder lokaliserer selv
  composables ud fra beskrivelsen.
- Forrige `handoff.md` (LOG-skærmen, #1–#10) er snapshottet til
  `docs/handoff-history/handoff-v1.md` og er ikke længere aktiv spec.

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

**Severity: LAV — PARKERET til Fase 4**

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

**Ønsket tilstand**
Menufladen må ikke efterlade delvist synlige, afklippede kontroller. Enten
dæmpes/dækkes det underliggende indhold entydigt (scrim), eller også
placeres/dimensioneres fladen så den ikke halverer en knap.

**Afhængighed**
Løses billigst SAMMEN med P-12: fjernes menuens redundante Activate, halveres
menufladens højde, og overlappet reduceres uden selvstændig layout-ændring.
Vurdér P-12 først.

**Acceptkriterier**

1. Screenshot med åben menu viser ingen delvist afklippet knap-etiket.
2. Ophavsrækken er stadig udækket (P-01.2 uændret).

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

**Severity: MEDIUM**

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

**Severity: MEDIUM**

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

**Severity: LAV**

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

**Severity: LAV**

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

**Severity: LAV**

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

**Ønsket tilstand**
Fjern Activate fra ⋮-menuen. Menuen bliver dermed enkeltformåls og rent
destruktiv: overskrift + Delete.

**Do not**
Fjern IKKE bekræftelsesdialogen — den er slip-beskyttelsen for begge veje og
skal blive på knappens vej.
Fjern IKKE menuens programnavn-overskrift (P-01.1).

**Skyggerisici**
P-02's 24dp-adskillelse mellem konstruktiv og destruktiv gruppe bliver
formålsløs når der kun er ét punkt tilbage — P-02's AC1 skal da vurderes som
"ikke længere anvendelig", ikke som fejlet. Delete bliver menuens eneste punkt
og må ikke derved blive lettere at ramme: menupunktets ≥48dp (P-02.2) og
papirkurv-ikonet (P-02.3) er uændrede krav.

**Acceptkriterier**

1. Screenshot med åben menu på en inaktiv række viser KUN overskrift + Delete.
2. Rækkens Activate-knap udløser stadig bekræftelsesdialogen med programnavn.
3. P-02.2 og P-02.3 er stadig opfyldt.

**Afhængigheder**
Løs FØR eller SAMMEN MED FIX-P02-A — en halveret menuflade reducerer overlappet
uden selvstændig layout-ændring.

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

## Fase 3 — Læsbarhed og støj

P-06, P-07, P-04.

Gate: kontrast-AC opfyldt; ingen tomme status-linjer; sektionsnavn dækker
indhold.

## Fase 4 — Polish

P-08, P-12, FIX-P02-A.

Gate: kontrast-AC opfyldt uden at forstyrre Continue-hierarkiet; menuen er
enkeltformåls; ingen afklippet knap-etiket under den åbne menuflade.

Rækkefølge internt: P-12 før FIX-P02-A (den halverede menuflade er en del af
FIX-P02-A's løsning).

## Fase 5 — Cross-screen komponentgæld [NY]

P-09, P-10.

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

# ÅBNE ID'ER

| ID | Status | Severity | Fase |
|----|--------|----------|------|
| P-01 | LØST (Fase 1) | HØJ | — |
| P-02 | LØST (Fase 1) | HØJ | — |
| FIX-P02-A | PARKERET | LAV | 4 |
| P-03 | LØST (Fase 2) | HØJ | — |
| P-05 | LØST (Fase 2) | MEDIUM | — |
| P-04 | ÅBEN | MEDIUM | 3 |
| P-06 | ÅBEN | MEDIUM | 3 |
| P-07 | ÅBEN | LAV | 3 |
| P-11 | ÅBEN [NY] | LAV | 3 (med P-07) |
| P-08 | ÅBEN | LAV | 4 |
| P-12 | ÅBEN [NY] | MEDIUM | 4 |
| P-09 | ÅBEN [NY] | MEDIUM | 5 |
| P-10 | ÅBEN [NY] | MEDIUM | 5 |

Fase 1 og Fase 2 er lukket. Fire ID'er er ubrugte i Fase 3–5, plus tre nye
allokeret ved REVIEW af Fase 2 (P-10, P-11, P-12) og ét formaliseret fra
builders forslag (P-09).
