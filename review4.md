# Review af IronLog Redesign — 161 goldens (2026-10-27)

**Metode:** `reviewprompt.md` §2–4: ren visuel vurdering af `E:/ironlog-redesign/app/src/test/screenshots/*.png`, 13 læse-agenter (B1–B13), alle 161 billeder dækket, ingen kode/docs/lister læst, intet skrevet i repoet. Statiske Roborazzi-billeder, så interaktion er hypotese (markeret **H**).

**Dom:** ca. 230 fund. **4 P0**, ca. 75 P1, resten P2/P3. De fem systematiske problemer: (1) destruktive handlinger står ved siden af de primære med samme vægt; (2) faste bundzoner klipper indhold uden scrim; (3) valgt-/status-tilstande er utydelige og skifter mellem temaer; (4) skeletter og tom-tilstande lover et andet layout eller en blindgyde; (5) tal og metadata mangler enhed eller forklaring.

---

## 1. P0 — skal rettes før ejer-godkendelse

| ID | Skærm/golden | Observation | Anbefaling |
|---|---|---|---|
| B9-17 | `k1-musclebar-*` | Fjerde muskelcelle er klippet af kortets kant: "Qua…" og "10/1…" er skåret midt i ordene i begge temaer; intet fade/scroll-signal. | Fast 3-kolonne-grid (eller 2×2) med lige brede celler; forkort navne bevidst. |
| B6-10 | `program-builder-*` | Dagfane 2 klippes midt i navnet ("Upper 1 — Be"), og dens højre kant forsvinder under "+ Add day". | Scrollbar fanerække med "Add day" uden for fanerne; ellipsis i stedet for hård klipning. |
| B9-13 | `k1-datestrip-*` | "Today" står over 23, men fyldt cirkel + badge sidder på 24, og prikken i statussporet på 23: tre "i dag"-signaler peger på to kolonner. Kan være mock-data, men modstriden er reel. | Én markering: "Today" på samme kolonne som markeringen; cirkel = valgt/logført dag. |
| B5-12 | `copy-history-expanded-*` | Udvidet tilstand er **byte-identisk** med sammenklappet (samme SHA256 i begge temaer): ingen øvelsesliste, intet fremhævet kort, chevron uændret. Goldentesten bekræfter ikke tilstanden. | Render udvidet indhold inline, markér valgt række, vend chevron; verificér at tap faktisk ekspanderer. |

## 2. P1 — kerneoplevelse og ergonomi

### 2.1 Aktiv træning (Today/Log, sæt, numpad, timer)

| ID | Observation | Anbefaling |
|---|---|---|
| B2-01 | Afsluttet og aktivt sæt har samme talstørrelse, vægt og baggrund; kun hakket yderst til højre adskiller. | Dæmp afsluttede rækker + svag tint, eller flyt status ind ved sætnummeret. |
| B2-02 | Mål-linjen viser kun "Target"; ingen "sidst" reference midt i sættet. | Dæmpet "Sidst 140×5" under Target. |
| B2-05 | Aktivt øvelseskort markeres kun af en lille amber-pille yderst til højre; titelvægten er identisk med urørte kort. | Accent ved navnet/venstrekant, så "hvor er jeg" ses med ét blik. |
| B2-09 | "Remove sets" står som sidestillet nabo til "Add set" med samme vægt under det aktive sæt. | Flyt til overflow med fare-tone/bekræftelse. |
| B2-12 | Tom dag: fire knapper i samme størrelse/vægt ("Add Exercise", "Copy from History", "Import Template", "Jump to Today"). | Én primær; øvrige i kompakt sekundær række; "Jump to Today" op ved datoen. |
| B2-14 | "Per side 25 · 15" står som dæmpet brødtekst uden label; prikken læses som separator mellem størrelser. | Skive-chips ("pr. side: 25 + 15") + stangvægt. |
| B2-15 | Afventende statusringe er tynde grå konturer og rækkens svageste element, selv om de er den primære handling. | Tintet fyld + hak-ikon, eller gør hele rækken til "Sæt udført". |
| B2-17 | Undo er accentblå løbetekst uden ramme og svagere end beskeden ved siden af. | Afgrænset knap eller fed tekst + afstand. |
| B3-01 | I lyst tema er Next og ±2.5 tintet lyseblå som "handling"; i mørkt er de neutrale. Fire knapper ligner primære. | Next/±2.5 neutrale i begge temaer; kun Done bærer accent. |
| B3-05 | Numpad-arket dækker sæt 2–3, så man ikke kan se den række man redigerer; Target står lige over det indtastede tal. | Behold aktiv række synlig (lavere ark/kortere header). |
| B3-06 | Cancel står fed og grå lige over backspace i samme tommelfingerakse; findes ikke i fritstående numpad. | Flyt Cancel væk fra taltastaturet, tydeligt sekundær. |
| B3-09 | "Add exercise" skæres midt over af arkets overkant og ligner en renderfejl. | Skjul bag scrim eller rul fri af kanten. |
| B3-10 | Arket dækker ca. to tredjedele og skubber "Add set"/"Remove sets" op i en smal strimmel. | Komprimér header/taltast-højde før indhold skjules. |
| B3-13 | Grøn Done-badge ligger tæt på baggrunden i mørkt tema; kun fluebenet bærer staten. | Løft badge-fladen eller tilføj grøn ring i dark. |
| B3-16 | Stepperens −/+ er nøgne glyffer uden flade i hvile; intet viser trykfladen. | Synlig dæmpet container i hvile, samme form som trykket. |
| B3-19 | Skip er fyldt blå og størst, klos op ad +30: at afbryde resten er den mest fremhævede handling. | Skip neutral/outline; +30 som fyldt. |
| B3-20 | Resttimerens streg viser ingen synlig fyldning ved 1:42 og kan ikke aflæses som nedtælling. | Tydelig brugt/rest-opdeling på stregen. |

### 2.2 Efter træning, survey og kopiér historik

| ID | Observation | Anbefaling |
|---|---|---|
| B4-01 | Rapporten viser varighed, volumen, RPE-afvigelse og antal sæt — men ingen sætdata (vægt × reps @ RPE pr. øvelse). | Kompakt "Dagens løft"-liste før e1RM-kortet. |
| B4-02 | Tre sammenligningsgrundlag blandes i e1RM-kortet; PR +3.9 og nedtur −7.9 har samme pill-vægt; "same lift" tvinger baglæns læsning. | Én grøn PR-linje; all-time som dæmpet tekst uden pill. |
| B4-10 | "No change — RPE missing" modsiger de synlige "@ 7" på begge løft i samme kort. | Fjern modsigelsen: vis den manglende RPE, eller forklar justeringen uden at påstå manglende RPE. |
| B4-11 | e1RM-kortet skæres midt i "JM Press Smith"/"+1.7 kg" af den faste bundzone uden scroll-indikator. | Scrim + bundpadding, så klipningen læses som scroll. |
| B5-01 | Bodyweight-feltet har blå accentring i hvile og gråfyldt flade i lys; "—" læses som 0. | Neutral ramme i hvile; accent kun ved fokus; "Optional"/"kg". |
| B5-02 | "Session effort" går 6–10, de to andre 1–5, i samme rytme; venstre anker "Light" får 6 til at ligne 1. | Mærk rækken "Effort (6–10)" eller vis manglende trin. |
| B5-04 | Tre linjers advarselsbanner er den stærkeste farveblok og konkurrerer med Save. | Én linje med stort tal, eller note lige over Save. |
| B5-06 | Valgt flise får navy fyld tæt på arkets flade og mister contour; valget bæres næsten kun af fluebenet i mørkt. | Tydeligere fyld/accentring i begge temaer. |
| B5-07 | "Max effort" dukker kun op ved 10, under "Maximal", og arket vokser opad, så felter flytter sig. | Fjern linjen eller vis fast beskrivelse i fast højde. |
| B5-09 | Kopiér-historikkens rækker viser kun dato + programnavn; to "Push A"-dage kan ikke skelnes. | Metadata pr. række: øvelser · varighed · volumen. |
| B5-10 | Kun accordions med chevron: ingen valgt række, ingen "Copy"-knap, ingen footer. | Vælgbar række + fast footer (Copy/Cancel). |
| B5-12 | Se P0. | |

### 2.3 Program, builder og cockpit

| ID | Observation | Anbefaling |
|---|---|---|
| B6-01 | "Create program"-FAB dækker tredje korts kebab og kortets nederste hjørne; ingen bundinset. | Bundpadding = FAB, eller fast bundbjælke. |
| B6-02 | "Continue", to "Activate" og "Create program" er fire lige stærke blå primære. | Activate tonal/outline; én fyldt primær pr. skærm. |
| B6-03 | Aktive dags-chips fylder tre rækker og markerer ikke næste dag; ligner klikbare faner. | "4 dage · næste: Upper Heavy" + "+3". |
| B6-11 | Volumenpanelet fylder over halvdelen og skubber slots under folden; "3/8 · −5" uden kolonneoverskrift; 0-rækker vejer som dækkede. | Kollaps til ét resumé + "Åbn cockpit"; mærk nu/mål; dæmp 0-rækker. |
| B6-12 | Øvelsesslottet viser kun én linje; top-set/back-offs kan ikke ses; tre forskellige tag-begreber i samme chip. | Sæt-ladder/" +2 back-offs"; normalisér tag-vokabular. |
| B6-17 | Tom builder (lys): kun en lille stiplet "Add day" og et tomt lærred. | Genbrug panel-mønstret: "Ingen dage endnu" + primær "Tilføj dag". |
| B6-20 | Brødkrummen under "Bench Press" siger "Lower 1 — Squat": dag og indhold modsiger hinanden. | "Lower 1 · øvelse 2 af 3"; ret fixture-data. |
| B6-21 | Øvelsesarket har kun flad Sets/Reps/kg/RPE; back-offs kan ikke ses/sættes; vægten står både i kg-boks og i −2,5/100/+2,5-rækken. | Indfør sæt-ladder; fjern den ene vægtkontrol. |
| B7-01 | Chest 16/16 har to blå toner med utydelig grænse, og grå bane fortsætter forbi måltricket; betydningen forklares ikke. 16/16 ser ikke færdig ud. | Én fyldning = udført, tick = mål; fjern/navngiv zonen efter tick. |
| B7-02 | "2 muscles in band" står over en liste, hvor kun Chest er "On target" og Quads er "−4 sets". | Fordeling ("2 i bånd · 1 under · 0 over") eller eksplicit båndstatus pr. række. |
| B7-05 | Tom cockpit: "Unhide muscles to see your volume ledger" er en dead end uden knap/link. | Tekstknap "Unhide muscles" i tom-blokken. |
| B7-10 | Over-mål er mættet gul i dark, men mudret brun/oliven i light og smelter sammen med grå bane/tick. | Én semantisk token med målt kontrast + ikon/ord, så farven ikke står alene. |
| B7-11 | Back 21/16 tegner blåt et stykke før tick, derefter grå bane og først derefter amber: baren modsiger 21 > 16. | Sammenhængende fyldning til 21, tick ved 16, kun overskud i accent. |
| B7-12 | "2 muscles in band" med grønt hak står direkte over to rækker uden for bånd; "+5 above target" er dæmpet grå; "+1 sets". | Symmetrisk statusbehandling; ret ental. |
| B7-13 | Ved stor tekst fylder cyklus + KPI-par hele første skærm; kun én muskelrække synlig. | Fold cyklus-kortet til én linje ved stor tekst. |
| B7-15 | Loading er næsten hvid med en lille spinner; ligner en brudt/tom skærm. | Skeleton af kendt ramme + "Loading volume…". |
| B7-17 | Hver række siger "Baseline 12 → 14 sets", men stepperen viser 12 (baseline), ikke målet 14. | Lad stepperen styre målet med baseline som caption. |
| B7-18 | Hamstrings-rækken klippes midt i teksten af footeren uden scrim/skygge. | Fast footer med divider/gradient + bundpadding. |

### 2.4 Øvelser, vælgere og komponenter

| ID | Observation | Anbefaling |
|---|---|---|
| B8-01 | Filterchips klippes midt i fjerde chip uden scroll-signal; i lyst står en afklippet hvid pill tilbage. | Smal fade + bevidst "peek". |
| B8-02 | Øvelseskortet har ingen åbn-affordance (intet chevron, ingen rækkemarkering); kun kebab. | Diskret "åbn"-signal. |
| B8-05 | "No exercises yet" dækker både tomt katalog og nul søgeresultater; ingen "Ryd filtre". | Differentiér copy og handling. |
| B8-10 | "Save exercise" er fuldt mættet blå med tomt navn og intet muskelvalg. | Tydelig disabled-tilstand eller markér manglende felter. |
| B8-11 | Primær/sekundær-reglen findes kun som sætning; intet felt viser hvad der er primary. | Fast resumé "Primary: – · Secondary: –" over chips. |
| B8-14 | Flydende label skærer et hak i feltrammen med sidefladens farve (tydeligst i mørkt). | Labelbaggrund = feltets fill, eller label over feltet. |
| B8-15 | "Target muscles" ligger halvt skjult under den faste bundbjælke uden fade; det påkrævede valg er usynligt. | Bundpadding + fade. |
| B8-16 | "Delete exercise" står permanent lige under Save, samme bredde, i tommelfingerzonen. | Overflow eller "danger zone" bag scroll. |
| B8-18 | "Cancel" er stærkeste knap, mens "Save note" er grå-på-grå i begge temaer. | Save primær, Cancel tekstknap. |
| B9-01 | Muskelrækken har kun "Chest" valgt og ingen "All"/ryd, mens udstyr har "All". | "All" som første chip i muskelrækken. |
| B9-02 | I mørkt tema er uvalgte øvelsesnavne samme grå som metadata og ser deaktiverede ud; i lyst er hierarkiet klart. | Løft primærtekst i mørkt; kun checkbox/fyld markerer selection. |
| B9-05 | "Bench Press is the only exercise in this group" står midt i tomt felt, langt fra chips og uden handling. | Besked under filterrækken + "Vis alle muskler". |
| B9-09 | "2.5 kg"/"1.25 kg" — skærmens vigtigste tal — står som mindste grå metadata efter "Machine ·". | Højrejusteret tal/badge i fast kolonne. |
| B9-10 | Flueben og ⋮ har samme vægt side om side; valgt række har tre ikoner; ⋮ er meget svag i mørkt. | Én trailing affordance. |
| B9-14 | Fire statusglyffer uden forklaring; cirkel-med-skråstreg læses som "forbudt", ikke hviledag. | 2–3 entydige tilstande + kort legende. |
| B9-18 | Segmenterne svarer ikke til nævneren: Chest 2/8 viser ca. fire takter, Back 6/12 ca. fire. | Kontinuert bjælke med præcis andel, eller takter = nævneren. |

### 2.5 Progress og AI Coach

| ID | Observation | Anbefaling |
|---|---|---|
| B10-01 | Key-lift-sparklines er næsten vandrette streger uden start-/slutpunkt eller akse; trenden kan kun læses af "+4.0 kg". | Markér slutpunkt og hældning, eller brug delta-bar. |
| B10-08 | Kropsvægt-flisen er interaktiv, men ser identisk ud med de statiske tiles; kun "Tap to log" afslører det. | Vægt-ikon + chevron/plus. |
| B10-10 | "Latest: 82.4 kg" og det store 82.4 er samme værdi; uklart om dagen er logget (redigering) eller arvet. | "Ikke logget i dag · senest 82.4 kg", eller mærk tallet "I dag". |
| B10-15 | Ved stor tekst klippes "12W" til "12", fordi fluebenet spiser bredden. | Skjul flueben ved stor tekst, eller lad chips wrappe. |
| B10-16 | "Key lifts" og "e1RM · change over" støder sammen; undertitlen klippes. | Undertitel på egen linje. |
| B10-17 | Ved stor tekst klippes datoer til "18"/"16", mens tredje række viser "9 Oct". | Relativ dato eller dato under navnet. |
| B10-18 | Metrisk hjælp forklarer Volume, Strength Trend, Recovery, Program Context, Notes — ingen af dem findes på Progress; e1RM, Hard sets, New records, Bodyweight mangler. | Omdøb til "Sådan læses Progress" og før de synlige metrics op. |
| B11-01 | "Dec 8 – Mar 2 · 3 sessions" uden årstal og uden advarsel om tynd data til en 12-ugers prompt. | "3 sessioner · tynd data" + årstal. |
| B11-02 | Footerens hairline skærer "Data granularity" midt i "Raw / All logged sets"; sidste valg er halvt skjult. | Afslut kortet over footeren med fade. |
| B11-04 | Diff viser "125 kg → 122.5 kg" uden Før/Efter-labels; gammel værdi i samme grå som hjælpetekst. | Mærk Før/Ny og vis delta. |
| B11-05 | "Apply Selected (3)" er samme fyldte primærblå som Copy/Analyze og ligger nederst i langt scroll; intet opsummerer ændringerne. | Egen bekræftelsesstil + "3 ændringer: 1 vægt · 1 volumen · 1 swap". |
| B11-08 | Tom import: kun kort + grå "Paste"; intet om forventet format, intet eksempel, Analyze væk. | 1–2 linjer format + "Vis eksempel" + deaktiveret Analyze med forklaring. |
| B11-10 | "Select logged (6)" (blå) og "Clear all" (grå, ser deaktiveret ud) er modpoler i samme række; Clear all er destruktiv uden bekræftelse. | Clear all til overflow/bekræftelse. |
| B11-13 | "Athlete", "Data window", "What I need" har samme størrelse/vægt som brødteksten; prompten læses som én blok. | Fed/kapitaliseret sektionsstil med luft. |
| B11-14 | Kopiér er ikon-only clipboard ved siden af luk — arkets hovedhandling uden label. | Bred "Kopiér prompt" i bunden. |
| B11-18 | Token-skala: navn og prøvetekst har samme stil/størrelse; linjer overlapper og målingen klippes. | Label over prøve, cap prøvestørrelsen. |
| B11-19 | "SURFACES & LINES": syv næsten usynlige, ulabelede felter; kobling kun via position. | Synlig ramme + navn i feltet. |

### 2.6 Settings, backup og ark/dialoger

| ID | Observation | Anbefaling |
|---|---|---|
| B12-01 | "Last backup 23 Oct 2026" er samme grå som hjælpetekst og uden alder; frisk og tre uger gammel backup ser identisk ud. | Relativ alder + statusikon; absolut dato sekundær. |
| B12-04 | Restore-kortet har samme flade/størrelse/knapvægt som Back up; faren signaleres kun af en lille grå linje. | Advarselsmarkering (ikon + label/outline). |
| B12-05 | Backup-skærmen viser ikke hvornår der sidst blev taget backup, hvor stor den er, eller hvad den dækker. | Statuslinje: "Sidste: 3 dage · 42 workouts · 1,2 MB". |
| B12-07 | To knapper i samme kort hedder "Restore": fra fil (outline) og fra kopi (pill). | Omdøb kopi-handlingen til "Brug denne kopi". |
| B12-09 | Alvor bæres alene af tekstfarve (grå→amber→rød); intet ikon/ord. | Ikon + kort tilstandsord; farve som bekræftelse. |
| B12-12 | Restore-dialogen inverterer alvor mellem temaer: light = mættet rød knap, dark = lyserød knap med Cancel næsten skjult. | Fast mapping: mættet rød bekræftelse i begge temaer. |
| B13-02 | "Next"-kortets tal har samme vægt som "Now"; ×1.40 kan læses som ugens tal. | Klap Next sammen til én dæmpet linje. |
| B13-04 | "This week"-kortet har samme flade/radius som valgkortene og ligger mellem grupperne: kan læses som tredje valg. | Gør det til en ikke-klikbar summary-stribe. |
| B13-08 | "Remove sets" står som almindelig tekstknap ved siden af "+ Add set" med samme vægt/farve. | Egen række/overflow med destruktiv tone. |
| B13-09 | SET/KG/REPS/RPE har kolonneheaders, men den afsluttende ring har ingen header/label. | Header (✓) eller flyt til ledende kolonne. |
| B13-15 | I mørkt tema er "Delete" en lyserød pille med mørkerød tekst og svagere end "Cancel" (solid grå, hvid fed). | Delete = fyldt klar rød med hvid label; Cancel nedtones. |
| B13-16 | "Delete workout?" navngiver ikke workouten. | "Delete 'Push A · 14 Oct'?". |
| B13-19 | Tom tilstand: "Log it now" udelader plannavnet ("Legs A"), som brødteksten netop introducerer. | "Log Legs A". |
| B13-21 | Replace-listen forvælger kilden ("Bench Press"), så "Replace" kan trykkes uden reel ændring. | Udelad kilden eller vis den som deaktiveret "Current". |

## 3. P2/P3 — de vigtigste pr. område

- **B1 kalender:** muskelration "2/8" uden enhed (P2); to slutmarkører (prik vs. flueben) uden forklaring (P2); syv identiske streger under datoerne læses som skeleton (P2); "Block default"/"0/1" er jargon på eneste indholdskort (B1-03, P1).
- **B2 session:** "Block default" som knap-look; RPE-feltets fede "−" læses som stepper; fokus tegnes modsat i de to temaer; to samtidige fokussignaler (gutter + ring); dagsnavn afkortes for udstyr; "Set deleted" uden øvelse/sætnr.
- **B3 numpad/komponenter:** WEIGHT vs KG; ±2.5 uden enhed; prik-tasten næsten usynlig; Target klippes i smal bredde; fire blå signaler i aktiv række; tre forskellige former for planned/active/done; resttimerens "~" og tre radier.
- **B4/B5 rapport:** backup-advarsel skifter fra salmon til mættet rød; flade kort i mørkt vs. skygger i lyst; "Backed up" bekræftes ikke; "Block best, not all-time" fjernes uden erstatning; 0 kg/0 sæt vises som data; advarselstekst sort på creme i lyst.
- **B6/B7 program/cockpit:** "Active"-badge grå i mørkt, lyseblå i lyst; skeleton viser cirkel der ligner avatar; lysskeletons har kanter; ugecyklus kun som lille chip; cockpit-ugechip wrapper til to linjer ved stor tekst; 10-søjlers stribe uden akse/legende; footerens forklaring konkurrerer med CTA; syv mættede toggles overdøver Save.
- **B8 øvelser:** stjerne inline forskubber navnekolonne; "2 brands" læses som brandnavn; søgefelt/chips aktive i first-run; placeholder-label i create vs. flydende i edit; valgt udstyrschip ændrer bredde og reflow'er grid; X og Cancel lukker begge note-arket.
- **B9 vælgere:** valgt række har container, uvalgte står uden; badge-cirkel ligner "ulæst"-notifikation; muskelbjælkens løse prik; "2/8" uden enhed.
- **B10 progress:** "−0.8" uden enhed/periode; identisk PR-chip på alle rækker; tom-tekst lover volumen; periodevælger væk i tom tilstand; refresh-indikator næsten usynlig; "-1.0" vs "−0.8" (bindestreg vs. minus).
- **B11 AI/nav:** "Prompt · long" uforklaret; blå ramme på alle diff-kort; "Done · 2" tvetydig; "BB/DB" forkortelser; ISO-dato vs. menneskelig dato i samme flow; tokens-skærmens debug-tal "120.5 x 8 @ 7.5"; bundnav uden hairline; topbar gentager "Today".
- **B12/B13 settings/ark:** "23 Oct 2026" vs "Oct 26, 2026 14:32"; "Included"-fodnote løsrevet; "90 days ago" og "No backup taken" samme røde behandling; arkheadere med tre forskellige mønstre; to X-knapper i samme ark; chip-valg neutralt i mørkt men blåt i lyst.

## 4. Golden-huller (testdækning, ikke UI)

1. **`copy-history-expanded-*` er byte-identisk med collapsed** (B5-12): udvidet tilstand er ikke bevist.
2. **Large-font findes kun for en håndfuld skærme** (cockpit, keylifts) — de klippede tal i B10-15/16/17 viser, at det er der, fejlene opstår.
3. **Tema-asymmetri:** flere tilstande findes kun i ét tema (`workout-session-empty`, `volume-cockpit-empty`, `program-builder-empty`, `ai-coach-studio-import-empty`, `nav-bottom-none`), så mørk/lys-konsistens kan ikke bevises for dem.
4. **`tokens-*` er en debug-skærm** med måle-tal på hver række; hvis den er brugerrettet, skal den reviewes som sådan, ellers bør den ikke indgå i godkendelsen.

## 5. Spørgsmål / hypoteser til ejer eller næste runde

1. Er "Session effort 6–10" bevidst RPE, og skal 1–5-skalaerne mærkes tilsvarende?
2. Skal "Remove sets" være en tilstand (markeringsmode) eller en direkte sletning?
3. Må kilden vælges i Replace-listen, eller skal den være deaktiveret "Current"?
4. Er `k1-datestrip`-modstriden (Today vs. markering) mock-data eller en reel fejl?
5. Skal backup-alder vises relativt ("3 dage") eller absolut — og ét format begge steder?
6. Er tokens-skærmen en testartefakt eller en brugerrettet skærm?

---

*Ingen filer i repoet er ændret. Fuld per-batch-ordlyd findes i sessionens 13 agentbeskeder; denne fil er konsolideringen.*
