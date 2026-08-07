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

P-08.

Gate: kontrast-AC opfyldt uden at forstyrre Continue-hierarkiet.

# REGRESSIONSTJEK PR. FASE

- Den aktive række beholder sin accent-bar i venstre kant.
- "Continue" forbliver skærmens eneste solide primary.
- Bottom nav er uændret og PROGRAMS forbliver markeret.
- Rækkeklik åbner stadig programmet.
- ⋮ forbliver ≥48dp.
- Ingen nye hues uden for paletten.
- Ingen række falder under 48dp højde efter P-07.

# ÅBNE ID'ER

1. P-01 — Menuen viser ikke hvilket program den tilhører (HØJ)
2. P-02 — Delete ligger umiddelbart under Activate (HØJ)
3. P-03 — Archive-rækker har ingen synlig handling (HØJ)
4. P-04 — "ARCHIVE" beskriver ikke sit indhold (MEDIUM)
5. P-05 — Blå bruges både til labels og til handlinger (MEDIUM)
6. P-06 — Status-linjen er skærmens svageste tekst (MEDIUM)
7. P-07 — "Not started yet" gentages fem gange (LAV)
8. P-08 — "Create Program" er svag for sin vigtighed (LAV)

Alle otte er åbne. Ingen implementeret.
