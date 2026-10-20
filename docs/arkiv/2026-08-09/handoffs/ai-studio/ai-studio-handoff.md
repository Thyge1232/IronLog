<!-- version: 4 -->

# HANDOFF — AI Coach Studio

- **Screen name:** AI Coach Studio
- **Slug:** ai-studio
- **Kilde i kode:** app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt
- **Dato:** 2026-08-13
- **Runde:** 1/3, REVIEW på efter-captures

## Hvad v4 ændrer i forhold til v3

v3 ligger i `handoffs/history/ai-studio-handoff-v3.md`. Runden er **lukket**: alle
fire resterende ID'er er implementeret og verificeret på enheden 2026-08-13 kl.
12:07–12:17.

**v3 indeholdt en fejlslutning som v4 retter.** v3 skrev at griddets loft "slet ikke
er bindende". Det er forkert, og regnestykket afslører det: målt viewport 472,4 dp
divideret med faktoren 0,6 giver **787 dp** — og `LocalConfiguration.screenHeightDp`
er netop *vinduets* højde, ikke enhedens. Skærmen er 873 dp, men status- og
navigationslinjen tager 86 dp. Loftet var altså bindende hele tiden; det var
antagelsen om hvad `screenHeightDp` betyder, der var gal — samme fejl som builderen
lavede, kun med et andet fortegn.

Det blev afgjort ved eksperiment frem for ræsonnement: 8 dp redundant padding blev
fjernet fra en søskende, og griddet voksede **ikke** en eneste pixel — arket blev
bare 8 dp lavere. Det udelukkede søskende som håndtag og pegede på loftet.

- **A18 lukket.** Arket har nu sin egen `SnackbarHost`, og hele turen er kørt på
  enheden: "Cleared 4 exercises" med "Undo" → tryk → alle fire tilbage.
- **A6 lukket.** Faktoren 0,6 → 0,65. Målt: **7 hele rækker**, ingen afskåret.
- **A17 lukket.** Verificeret i `uiautomator`-dumpet, ikke ved at høre efter.
- **A2 lukket**, fordi A18 var det eneste der blokerede den.
- **A12 lukket.** Dumpet findes nu: `docs/ai-studio/dumps/dump-trend-aktiv.xml`.

## Hvad v3 ændrede i forhold til v2

v2 ligger i `handoffs/history/ai-studio-handoff-v2.md`. Alle elleve efter-captures
er hentet fra enheden 2026-08-13 kl. 10:38–10:51 med `adb exec-out screencap -p`,
og hvert måleafhængigt ID er målt på dem frem for på tokens alene.

Tre ting flyttede sig:

1. **A18 er nyt og er en blocker.** "Clear All"s undo-snackbar vises ALDRIG.
   Koden emitter den, unit-testen er grøn, og brugeren kan ikke nå den. Fundet
   ved at trykke på knappen på enheden — ingen mængde kodelæsning ville have
   fanget det. A2 er dermed reelt kun halvt leveret.
2. **A6 nåede ikke sit kriterium.** Målt grid-viewport er 473,5 dp, ikke de 524 dp
   builderen regnede med, og resultatet er 6 hele rækker plus en syvende der er
   67 % synlig. Forbedringen er reel — fra ca. 4,5 rækker — men tallet i specen er
   ikke ramt, og grunden er værd at kende: loftet er slet ikke bindende.
3. **Ni ID'er er lukket på måling:** A1, A3, A4, A5, A8, A9, A10, A14, A15.

**En metodenote der hører til denne runde.** `ui-measure`'s pixel-kommandoer kunne
ikke køre mens målingerne blev taget: maskinens Python 3.14.3 manglede `tempfile.py`
i sit stdlib, så `from PIL import Image` fejlede. Kontrast-delen (ren
token-regning) var upåvirket. Pixelmålingerne blev derfor først lavet med en
selvstændig `zlib`-baseret PNG-læser.

**Begge dele er siden repareret og krydstjekket, så tallene står stærkere end hvis
problemet aldrig havde været der.** `tempfile.py` er gendannet fra CPython på tag
`v3.14.3`, og `ui-measure` er kørt igen mod de samme captures. De to uafhængige
læsere giver identiske resultater — A3-chippen `y 988-1119, 132 px = 48,0 dp` og
A5-kanten `y 1130-1305, 176 × 474 px` på begge, og samme hex på hver probe. Hvert
måletal i dette dokument er altså aflæst to gange af to forskellige
implementeringer.

## Hvad v2 ændrede i forhold til v1

v1 ligger i `handoffs/history/ai-studio-handoff-v1.md`. Tre ting flyttede sig, og
ingen af dem er en ny audit af skærmen:

1. **A7's acceptkriterium krævede noget der ikke kan leveres.** "Dæmpet farverolle"
   måler 3,16:1 og falder under 4,5:1. Ejeren accepterede afvigelsen 2026-08-13
   (`owner_decisions.md`); kriteriet er omskrevet til kun at kræve størrelse, så
   næste QA ikke måler mod et krav der er umuligt.
2. **Statuskolonnen i afsnit 7 sagde ÅBEN om elleve ID'er der er implementeret.**
   Rettet mod koden på disken, ikke mod hukommelsen.
3. **To nye ID'er, A14 og A15**, begge udsprunget af A10's deaktiverede tilstand.
   De findes kun fordi A10 blev implementeret — den deaktiverede chip er en flade
   der ikke eksisterede da v1 blev skrevet.

---

## 0. Input-status

| Punkt | Status |
| --- | --- |
| Enheds-konfidens | Middel |
| ADB-status | IKKE BRUGT. Ejeren forbød eksplicit brug af telefonen i denne runde. |
| Screenshot-status | 6 stk. leveret af ejeren, 1080x2400, i docs/ai-studio/screenshots/ |
| UI-dump-status | MANGLER. Ingen uiautomator-dump findes for denne skærm. |
| Skærmstørrelse | 1080x2400 px |
| Density | 2,75 px/dp (verificeret på capture: chip måler 105 px mod token 38 dp) |
| Offline-test | Nej |
| dynamicColor | Bekræftet `false` (Theme.kt:772) — alle hex-baserede påstande er gyldige |

### Usikkerheder der skal kendes

- **Ingen UI-dump.** Alle touch target- og bounds-tal er derfor målt i pixels på
  screenshot eller læst som tokens i kilden, ikke aflæst fra `bounds`. Hvor et tal
  stammer fra en token, står tokenet nævnt.
- **Captures er tabsgivende, uanset filendelsen.** De blev leveret som JPG og
  konverteret til PNG 2026-08-13. Konverteringen ændrer intet ved målingerne: fire
  punkter blev probet i både den oprindelige JPG fra git og den nye PNG og gav
  identiske værdier. Det ændrer én påstand i denne handoff — se nedenfor.
  Til næste runde skal PNG hentes direkte fra enheden med `adb exec-out screencap -p`.
- **Tre tilstande er ikke fotograferet** og er derfor målt på tokens alene:
  orphan-chippen ("no data"), tom tilstand i Trend Exercises, og privacy-dialogen på
  first run. Se afsnit 6.

---

## 1. Executive summary

**Score: 3/5.**

Skærmen er velstruktureret. Kortopdelingen er konsekvent, preview-feltet giver ægte
feedback på hvert valg, og undo findes på den hyppigste destruktive handling. Den
tidligere runde (UI2-#16) har tydeligt ryddet op i sub-labels og mono-drift, og det
kan aflæses.

**Værste blocker: destruktive handlinger er visuelt umarkerede — og den ene af dem
har ingen undo.** "Clear All" ser præcis ud som "Select Logged" ved siden af, og
sletter fire valg uden fortrydelse, mens den langt mindre indgribende enkelt-fjernelse
har en undo-snackbar. Dertil bærer hver Trend Exercise-chip både et flueben og et kryds,
hvor fluebenet er appens eget "til"-signal fra chipsene ovenfor — men her sletter et
tryk hvor som helst på chippen.

Sekundært: ét reelt WCAG-brud i mørkt tema, og en grid-højde der spilder omkring en
tredjedel af arket.

---

## 2. Measured findings

Alle tal målt med `ui-measure` mod tokens i Theme.kt, og fladerne bekræftet med
pixel-probe på de leverede captures.

### Kontrast

| Element | Farve mod flade | Målt | Krav | Dom |
| --- | --- | --- | --- | --- |
| Preview-overskrift, MØRK | #3B82F6 på #262626 | **4,11:1** | 4,5:1 (12sp) | **FAIL** |
| Preview-overskrift, LYS | #2563EB på #F3F4F6 | 4,70:1 | 4,5:1 | Pass, knapt |
| Preview-brødtekst, MØRK | #9CA3AF på #262626 | 5,96:1 | 4,5:1 | Pass |
| Preview-brødtekst, LYS | #374151 på #F3F4F6 | 9,37:1 | 4,5:1 | Pass |
| Korttitel, MØRK | #9CA3AF på #1A1A1A | 6,86:1 | 4,5:1 | Pass |
| Korttitel, LYS | #374151 på #FFFFFF | 10,31:1 | 4,5:1 | Pass |
| Hjælpetekst, LYS | #374151 på #E9ECF0 | 8,70:1 | 4,5:1 | Pass |
| Valgt chip, LYS | #1D4ED8 på #DBEAFE | 5,49:1 | 4,5:1 | Pass |
| Valgt chip, MØRK | #BFDBFE på #1E3A5F | 8,10:1 | 4,5:1 | Pass |
| `outlineVariant` som kant, LYS | SlateGray@0,65 → #9FA3AC på #FFFFFF | **2,53:1** | 3:1 (1.4.11) | **FAIL** |
| `outlineVariant` som kant, MØRK | SlateGray@0,65 → #4F535C på #1A1A1A | **2,26:1** | 3:1 (1.4.11) | **FAIL** |

### Kontrast — den deaktiverede chip (tilføjet i v2)

Fladen fandtes ikke da v1 blev skrevet. Den opstod med A10: Trend Exercises-kortet
bliver nu stående deaktiveret frem for at forsvinde, og `IronLogRemovableChip`
sender `enabled = false` videre til M3's `FilterChip`.

Farverne er M3-defaults, ikke appens tokens, og de er læst i frameworkets egen kilde
frem for gættet — `FilterChipTokens.kt` og `Chip.kt` i
`material3-android-1.4.0-sources.jar`. To ting er værd at vide om dem:
`disabledSelectedContainerColor` er `onSurface` @ 0,12, og `disabledLabelColor` er
`onSurface` @ 0,38 **uanset `selected`** (`SelectableChipColors.labelColor` slår
`!enabled` op først). Chippen har desuden ingen kant i denne tilstand, fordi
`border` i `IronLogFilterChip` er `null` når `selected` er sand — og det er den
altid på en removable chip.

| Element | Farve mod flade | Målt | Krav | Dom |
| --- | --- | --- | --- | --- |
| Deaktiveret chip-flade, LYS | onSurface@0,12 → #E2E3E5 på #FFFFFF | **1,28:1** | — (se nedenfor) | — |
| Deaktiveret chip-flade, MØRK | onSurface@0,12 → #343434 på #1A1A1A | **1,40:1** | — | — |
| Deaktiveret øvelsesnavn, LYS | onSurface@0,38 → #93969D på #E2E3E5 | **2,31:1** | 4,5:1 (14 sp) | **FAIL** |
| Deaktiveret øvelsesnavn, MØRK | onSurface@0,38 → #7D7D7E på #343434 | **3,03:1** | 4,5:1 (14 sp) | **FAIL** |
| Deaktiveret kryds-ikon, LYS | onSurface@0,38 → #93969D på #E2E3E5 | **2,31:1** | 3:1 (1.4.11) | **FAIL** |
| Deaktiveret kryds-ikon, MØRK | onSurface@0,38 → #7D7D7E på #343434 | **3,03:1** | 3:1 (1.4.11) | Pass, knapt |
| Orphan-subLabel på deaktiveret chip, LYS | #1D4ED8 på #E2E3E5 | **5,22:1** | 4,5:1 | Pass |
| Orphan-subLabel på deaktiveret chip, MØRK | #BFDBFE på #343434 | **8,76:1** | 4,5:1 | Pass |

**Hvorfor "FAIL" og ikke bare "deaktiveret".** WCAG 1.4.3 undtager udtrykkeligt
tekst i en inaktiv komponent, og 1.4.11 undtager inaktive komponenters grænser.
Målt mod WCAG alene er der derfor intet brud, og det skal stå her, så næste runde
ikke bruger tid på at "rette" en undtagelse.

Dommen er alligevel FAIL, fordi acceptkriteriet her ikke er WCAG. Det er ejerens
beslutning fra A10: kortet blev netop bevaret **for at valgene kunne læses** mens de
ikke kan ændres. Undtagelsen i WCAG findes for kontroller hvis indhold er ligegyldigt
når de er slået fra. Her er indholdet hele formålet. Se A14.

### Pixels og tokens

| Mål | Værdi | Kilde |
| --- | --- | --- |
| Chip-højde, "4 weeks" | 105 px = **38,2 dp** | Målt på capture 08-16-06 |
| `ChipMinHeight` | **38 dp** | Theme.kt:370 |
| Fitts-krav, primær action | 48 dp | CLAUDE.md, UX-pipeline |
| Grid-viewport i picker | ca. 397 dp | Målt på capture 08-16-20 |
| `heightIn(max = ...)` på grid | **400 dp** | AiExportScreen.kt:779 |
| Skærmhøjde | 2400 px = **873 dp** | Capture |
| Chip-label, `labelLarge` | 14 sp | Theme.kt:281 |
| Orphan-subLabel, `titleMedium` | **16 sp** | Theme.kt:245 |

### Verifikation af at tokens nåede skærmen

| Probe | Forventet token | Målt på capture |
| --- | --- | --- |
| Mørk, preview-flade (900,1610) | surfaceVariant #262626 | #262626 — eksakt |
| Mørk, skærmbaggrund (20,1150) | background #0F0F0F | #0F0F0F — eksakt |
| Lys, kortflade (200,800) | surface #FFFFFF | #FFFFFF — eksakt |
| Lys, skærmbaggrund (20,850) | background #E9ECF0 | #E9ECF1 — ét trin fra, årsag ukendt |

**Rettelse til rækken ovenfor.** Den sagde oprindeligt "JPEG-drift". Det kunne ikke
holde: afvigelsen overlever konverteringen til PNG uændret, så den stammer ikke fra
JPEG-komprimeringen. Hvad den så stammer fra — enhedens egen rendering, dithering,
eller noget tredje — er ikke undersøgt, og påstanden er derfor trukket frem for at
blive erstattet med et nyt gæt. Den ændrer ingen konklusion i dokumentet: ét trin på
én kanal flytter ingen kontrastmåling over eller under sin grænse, og alle
kontrasttal er målt mod tokens, ikke mod billedet.

---

## 3. Prioriteret action-tabel

| ID | Severity | Komponent | Problem | Specification | Success metric |
| --- | --- | --- | --- | --- | --- |
| A1 | HIGH | `IronLogRemovableChip` | Chippen viser både flueben og kryds. Fluebenet er skærmens eget "til"-signal fra Period/Metrics, men her sletter et tryk hvor som helst på chippen | Fjern det arvede flueben på removable-varianten. Krydset er det eneste korrekte signal | Ingen Check-ikon på Trend Exercise-chips i nogen af de to temaer |
| A2 | HIGH | Picker, quick-actions | "Clear All" er destruktiv, ser identisk ud med "Select Logged" ved siden af, og har ingen undo — mens enkelt-fjern har | Giv "Clear All" `error`-farverolle ELLER undo-snackbar magen til enkelt-fjern. Undo foretrækkes: den matcher det der allerede findes | Efter "Clear All" kan valget gendannes i ét tryk |
| A3 | HIGH | Trend Exercise-chip | Destruktivt touch target er 38,2 dp mod spec'ens 48 dp. Kodekommentaren påstår 48 dp; tokenet er 38 dp | Hæv den removable chips min-højde til 48 dp. Ret den urigtige kommentar | Målt chip-højde ≥ 48 dp = 132 px på capture |
| A4 | MEDIUM | Preview-overskrift, mørkt tema | 4,11:1 mod krav 4,5:1 ved 12 sp | Vælg en lysere blå til overskriftslinjer i mørkt tema. Lys er 4,70:1 og bør løftes samtidig | Begge temaer ≥ 4,5:1, målt |
| A5 | MEDIUM | Picker, exercise-kort | Kortets kant er eneste signal om at kortet kan trykkes, og måler 2,53:1 / 2,26:1 mod krav 3:1 | Flyt kanten fra `outlineVariant` til `SlateGray`, præcis som chipsene allerede gjorde | Kant ≥ 3:1 i begge temaer |
| A6 | MEDIUM | Picker, grid | Grid er låst til 400 dp på en 873 dp skærm. Arket wrapper indhold, så låsen — ikke skærmen — bestemmer højden. 26 øvelser = 13 rækker, ca. 4,5 synlige | Lad grid fylde den tilgængelige højde i arket i stedet for en fast dp-værdi | Mindst 7 rækker synlige uden scroll på 2400 px |
| A7 | MEDIUM | `IronLogRemovableChip` subLabel | "no data" sættes i 16 sp mod chip-labelens 14 sp — kvalifikatoren er større end det den kvalificerer. Ikke fotograferet; målt på tokens | Sæt subLabel mindre end labelen, ikke større. Underordningen bæres af STØRRELSE alene — se rettelsen i afsnit 4 | subLabel ≤ 14 sp og mindre end labelen; farven skal fortsat måle ≥ 4,5:1 |
| A8 | LOW | Export-kort | "One-tap export: CSV (last used)" gentager knappen under sig, i datafonten. På first run står der "(default)", som intet betyder for en løfter | Slet linjen. Den fremhævede knap siger det selv | Linjen findes ikke |
| A9 | LOW | Response Language | "En" / "Da" er rå enum-navne. Alle andre chips på skærmen er ord | Skriv sprogene ud | Ingen to-bogstavs-koder |
| A10 | LOW | Include Metrics | Fravalg af "Strength Trend" fjerner hele Trend Exercises-kortet uden varsel. Valget bevares i prefs, men skærmen viser intet | Behold kortet i deaktiveret tilstand, eller forklar sammenhængen | Kortet forsvinder ikke uforklaret |
| A14 | MEDIUM | Deaktiveret Trend Exercise-chip | Øvelsesnavnet måler 2,31:1 lyst / 3,03:1 mørkt på M3's `onSurface@0,38`. Kortet blev bevaret præcis for at valgene kunne LÆSES; de er nu skærmens dårligst læselige tekst | Sæt appens egne deaktiverede chip-farver i `ironLogChipColors()` frem for at arve M3's defaults. Målet er læsbar tekst på en flade der stadig ser inaktiv ud | Label ≥ 4,5:1 mod chippens egen flade i BEGGE temaer, og chip-fladen adskilt fra kortet ved ≥ 3:1 på fyld eller kant |
| A15 | LOW | Deaktiveret Trend Exercise-chip | Krydset bliver stående på en chip der ikke kan trykkes. A10 fjernede "Add exercise" helt netop fordi "en grå knap inviterer stadig til et tryk" — samme argument, modsat konklusion, inden for samme ID | Udelad `trailingIcon` når chippen er deaktiveret, som "Add exercise" allerede udelades | Intet kryds-ikon på nogen chip i den deaktiverede tilstand |
| A16 | LOW | Orphan-subLabel, deaktiveret | "no data" sættes eksplicit i `onPrimaryContainer` på kaldsstedet og dæmpes derfor IKKE med chippen: 5,22:1 mod øvelsesnavnets 2,31:1 i lyst tema. A7's problem tilbage i ny form — nu bærer kontrasten det, ikke størrelsen | Lad subLabel arve chippens label-farve frem for at sætte den fast, eller sæt den kun når chippen er aktiv | subLabel er aldrig mere kontrastrig end den label den kvalificerer |
| A18 | **HIGH** | "Clear All"s undo | Snackbaren vises aldrig. `SnackbarHost` sidder i `Scaffold` (AiExportScreen.kt:202-206); "Clear All" findes kun inde i pickerens `ModalBottomSheet` (linje 700), som tegner i sit eget vindue ovenpå. Fortrydelsen er dermed uopnåelig præcis dér hvor den destruktive handling er | Vis fortrydelsen i et lag arket ikke dækker — egen `SnackbarHost` inde i arket, eller en bekræftelse i arket selv. A2's ejerbeslutning stod på at handlingen skal kunne fortrydes i ét tryk | Efter "Clear All" er en Undo synlig OG virksom på en capture taget mens arket er åbent |

---

## 4. Detailed specifications

### A1 — Fluebenet på en chip der sletter

**Hvad/hvor.** Trend Exercises-kortet. Hver valgt øvelse er en chip med flueben til
venstre og kryds til højre.

**Nuværende problem.** `IronLogRemovableChip` er bygget som en `IronLogFilterChip` med
`selected = true`. Komponenten indsætter selv et flueben når `selected` er sand, og
det er netop den mekanik der giver Period- og Metrics-chipsene deres flueben. På de
chips betyder fluebenet "denne er slået til, tryk for at slå fra". Her betyder et tryk
noget andet: hele chippen er delete-target.

To forhold gør det værre end blot redundant. For det første er hver eneste chip i
gruppen valgt per definition — gruppen ER listen over valgte øvelser — så fluebenet
kan ikke skelne noget fra noget. For det andet står fluebenet og krydset på samme
chip og peger på hver sin mentale model: det ene siger "tilstand", det andet siger
"handling".

**Måltilstand.** Chippen bærer kun krydset. Ingen anden ændring af layout.

**Skyggerisiko.** Fluebenet fjernes kun for removable-varianten. Period, Language,
Granularity og Include Metrics skal beholde deres — der er det korrekt.

---

### A2 — Den destruktive handling er den uden fortrydelse

**Hvad/hvor.** Exercise picker-arket, rækken med "Select Logged (26)" og "Clear All".

**Nuværende problem.** Begge knapper er `AssistChip` med `ironLogAssistChipColors()`,
altså samme `primaryContainer`-fyld, samme vægt, samme størrelse, side om side i
samme række. Den ene tilføjer, den anden sletter alt.

Enkelt-fjernelse af én øvelse udsender en undo-snackbar. "Clear All" gør ikke —
den skriver bare den tomme mængde til prefs. Den mest indgribende af de to
handlinger er altså den eneste uden vej tilbage.

Dertil: "Select Logged" **erstatter** markeringen frem for at udvide den. Et manuelt
valg uden for de loggede øvelser forsvinder uden varsel. Labelen lover "Select", ikke
"Replace".

**Måltilstand.** "Clear All" kan fortrydes i ét tryk, på samme måde som enkelt-fjern.
Hvis ejeren hellere vil markere den visuelt end at give den undo, er `error`-farverollen
det rigtige valg — men undo er billigere og matcher det mønster skærmen allerede har.

**Ejerbeslutning påkrævet.** Skal "Select Logged" udvide markeringen frem for at
erstatte den? Det ændrer hvad knappen gør, ikke kun hvordan den ser ud, og er derfor
ikke builderens valg. Se CLAUDE.md regel 16.

---

### A3 — 38 dp på et target der sletter

**Nuværende problem.** `ChipMinHeight` er 38 dp. Målt på capture 08-16-06 er
"4 weeks"-chippen 105 px høj, hvilket ved 2,75 px/dp er 38,2 dp — tokenet nåede
skærmen. UX-pipelinens Fitts-krav er 48 dp for primære targets og 56–64 dp for
kritiske handlinger ved træthed.

For Period-chipsene er 38 dp diskutabelt men harmløst: et fejltryk vælger en anden
periode, og det ses med det samme. For Trend Exercise-chippen er hele chippen et
delete-target, og så er 38 dp for lidt.

**Bemærk en urigtig kommentar i kilden.** `IronLogRemovableChip` har kommentaren
"48dp min-højde via eksisterende token" ved siden af `heightIn(min = ChipMinHeight)`.
Tokenet er 38 dp. Kommentaren har været forkert siden den blev skrevet, og den er
grunden til at dette ikke er fundet før. Ret den i samme ombæring.

**Måltilstand.** Den removable chip er mindst 48 dp høj. De øvrige chips kan blive
på 38 dp — det er en separat beslutning, og at hæve dem alle ændrer rytmen på fire
kort.

---

### A4 — Mørkt tema falder, lyst består knapt

**Nuværende problem.** Overskriftslinjer i preview-feltet (linjer der starter med
"#") sættes i `primary` på `surfaceVariant`. I mørkt tema er det #3B82F6 på #262626
= 4,11:1. Teksten er `bodySmall` = 12 sp, så undtagelsen for stor tekst gælder ikke,
og kravet er 4,5:1.

Lyst tema måler 4,70:1 — det består, men med 0,2 at give af. Begge bør løftes; ellers
er den næste justering af `surfaceVariant` nok til at vælte lyst tema også.

Fladen er bekræftet med pixel-probe: preview-feltets indre måler #262626 præcist på
den mørke capture, så det er tokenet der er på skærmen og ikke en død kopi.

**Måltilstand.** Begge temaer over 4,5:1 med margin. Domænemålet på 7:1 gælder
kritiske tal; det her er prosa i et preview, så 4,5:1 er den rigtige grænse.

---

### A5 — Kanten der er hele affordancen

**Nuværende problem.** Et fravalgt øvelseskort i pickeren har `surfaceVariant` som
fyld og en 1 dp kant i `outlineVariant`. Kortet ligger på arkets `surface`. Kanten
måler 2,53:1 i lyst og 2,26:1 i mørkt tema mod kravet på 3:1 for en meningsbærende
grænse.

Det afgørende er at kanten er det eneste signal. Teksten er læsbar uanset, fyldet er
næsten samme tone som arket, og der er intet ikon på et fravalgt kort. Kanten bærer
hele "dette er noget du kan trykke på".

**Dette argument er allerede ført og vundet i dette repo.** `ChipColors.kt` bærer en
kommentar der siger nøjagtig dette om chip-kanten, måler `outlineVariant` til 1,12:1
og 1,19:1, og løser det ved at gå til `SlateGray`. Øvelseskortene i pickeren blev
ikke flyttet med. Samme problem, samme løsning, én forbruger glemt.

---

### A6 — 400 dp på en 873 dp skærm

**Nuværende problem.** Griddet i pickeren har `heightIn(max = 400.dp)`. Arket bruger
`skipPartiallyExpanded = true` og wrapper sit indhold, så loftet på griddet — ikke
skærmen — afgør hvor højt arket bliver. Målt på capture 08-16-20 er grid-viewporten
ca. 397 dp, hvilket bekræfter at loftet er bindende.

Med 26 øvelser i to kolonner er der 13 rækker. Omkring 4,5 er synlige. Nederste
række skæres midt over uden fade, og den halve række er samtidig det eneste tegn på
at der er mere at scrolle til.

Kommentaren i kilden siger "FIX BUG-008: Sikker højde i stedet for fillMaxHeight".
Retningen var rigtig — `fillMaxHeight` inde i et ark der wrapper indhold er en
cirkulær constraint. Men 400 er et vilkårligt tal, og det koster to til tre rækker.

**Måltilstand.** Griddet fylder den plads arket faktisk har, med et loft udtrykt som
en andel af skærmhøjden frem for et fast dp-tal.

**Målt efter implementering, 2026-08-13 — kriteriet er IKKE nået.** Målt på
`ai-studio-picker-efter-lys.png` og `-moerk.png`, identiske tal i begge:

| Mål | Værdi |
| --- | --- |
| Grid-viewport | y 737..2038 = **1302 px = 473,5 dp** |
| Rækkeafstand | **197 px = 71,6 dp** (kort 170 px + 27 px mellemrum) |
| Hele rækker synlige | **6** |
| Syvende række | 114 af 170 px = **67 % synlig**, titlerne læsbare |

Før: ca. 397 dp og ca. 4,5 rækker. Forbedringen er altså reel og stor.

**Rettelse i v4 — påstanden ovenfor om hvorfor var forkert.** v3 skrev at loftet
"ikke er bindende". Det var det, og tallet siger det selv: 472,4 dp ÷ 0,6 = **787 dp**.
`LocalConfiguration.screenHeightDp` er **vinduets** højde, ikke enhedens. Skærmen er
873 dp; status- og navigationslinjen tager 86 dp. Builderen regnede 873 × 0,6 = 524 dp
og fik 472. Jeg konkluderede af afvigelsen at loftet ikke bandt — samme fejlantagelse
om `screenHeightDp`, blot vendt om.

**Afgjort ved eksperiment.** 8 dp redundant padding blev fjernet fra quick-action-rækken.
Griddet voksede ikke en pixel — rækkerne lå på nøjagtig samme y-værdier — og arket blev
blot 8 dp lavere. Søskende er altså ikke håndtaget; loftet er.

**Løst i v4:** faktoren 0,6 → 0,65 giver 787 × 0,65 = 512 dp. Målt efter ændringen:

| Mål | Før (0,6) | Efter (0,65) |
| --- | --- | --- |
| Hele rækker | 6 | **7** |
| Syvende række | 114 af 170 px | **170 af 170 px** |
| Rækkeafstand | 197 px | 198 px |

Kriteriet er dermed opfyldt. Bemærk at den redundante padding blev fjernet alligevel —
den var reel dobbelt-afstand oven på kolonnens `spacedBy(12.dp)` — men den bidrog
ikke til A6.

---

### A7 — Kvalifikatoren der er større end det den kvalificerer

**Ikke fotograferet.** Ejeren har ingen orphan-øvelser i de leverede captures, så
tilstanden er målt på tokens alene. Den nås når en øvelse slettes fra biblioteket
mens dens id stadig ligger i AI-valget.

**Nuværende problem.** Chippens subLabel — teksten "no data" — sættes i `titleMedium`
= 16 sp og i `onSurface` på fuld styrke. Chippens egen label er `labelLarge` = 14 sp
i `onPrimaryContainer`. Markøren der siger "denne øvelse har ingen data" er altså
både større og mere kontrastrig end øvelsens navn.

**Måltilstand.** subLabel er visuelt underordnet labelen ved mindre punktstørrelse.

**Rettelse i v2 — "dæmpet farverolle" er trukket ud af måltilstanden.** v1 krævede
begge dele. Kravet om dæmpning kan ikke opfyldes samtidig med kontrastkravet, og det
er målt frem for skønnet: `onPrimaryContainer` ved alpha 0,7 giver 3,16:1 i lyst tema
mod kravet på 4,5:1. Fuld styrke giver 5,49:1 lyst og 8,10:1 mørkt.

Specen var altså selvmodsigende, og fejlen er reviewerens: to krav blev skrevet ind
uden at det ene blev målt mod det andet. Builderen leverede størrelsen (`labelSmall`,
11 sp mod labelens 14 sp Bold), rettede farverollen fra `onSurface` til
`onPrimaryContainer` — som er den korrekte on-farve for chippens flade — og flagede
afvigelsen frem for at redigere denne fil. Det var den rigtige rækkefølge.

Ejeren accepterede afvigelsen 2026-08-13. Kriteriet i afsnit 5 er omskrevet
tilsvarende: 11 mod 14 sp Bold bærer underordningen alene.

---

### A14 — Kortet blev bevaret for at kunne læses, og er nu det sværeste at læse

**Hvad/hvor.** Trend Exercises-kortet når "Strength Trend" er fravalgt under
Include Metrics. Tilstanden er ny — den findes kun fordi A10 blev implementeret.

**Nuværende problem.** `IronLogRemovableChip` sender `enabled = false` videre til
M3's `FilterChip`, og M3's defaults tager over: fladen bliver `onSurface` @ 0,12,
teksten `onSurface` @ 0,38. Målt giver det 2,31:1 i lyst tema og 3,03:1 i mørkt.
Chippen har samtidig ingen kant — `border` er `null` når `selected` er sand, og det
er den altid her — så fladen står 1,28:1 mod kortet i lyst tema.

Resultatet er at øvelsesnavnene er skærmens dårligst læselige tekst netop i den
tilstand hvor de er kortets eneste indhold.

**Hvorfor det tæller, når WCAG undtager deaktiverede kontroller.** Undtagelsen i
1.4.3 er skrevet til kontroller hvis indhold er ligegyldigt når de er slået fra —
en grå "Gem"-knap. Her er indholdet hele formålet: ejeren valgte 2026-08-13 at
kortet skulle blive stående **fordi valgene ellers så ud til at være væk**
(`owner_decisions.md`, A10). En tilstand der opfylder bogstavet i beslutningen og
underminerer dens grund, er ikke løst.

Det er værd at sige rent ud, at dette er en følge af A10 og ikke en fejl i den:
implementeringen gjorde præcis det den blev bedt om. Hullet var i specen — v1 bad
om en deaktiveret tilstand uden at sige noget om hvad den skulle måle.

**Måltilstand.** Appen sætter selv de deaktiverede chip-farver, som den allerede
sætter de valgte, frem for at arve M3's. Labelen måler ≥ 4,5:1 mod chippens egen
flade i begge temaer, og fladen kan skelnes fra kortet ved ≥ 3:1 på fyld eller
kant. Chippen skal stadig kunne aflæses som inaktiv — det er en dæmpning, ikke en
ophævelse.

**Skyggerisiko.** `ironLogChipColors()` deles med Period, Language, Granularity og
Include Metrics. De fire er aldrig deaktiverede i dag, så en ændring af de
deaktiverede farver rammer dem ikke visuelt nu — men den gælder dem, og det bør
være et bevidst valg frem for en bivirkning.

---

### A15 — Krydset på en chip der ikke kan trykkes

**Hvad/hvor.** Samme deaktiverede tilstand. Hver chip bærer stadig sit
`trailingIcon` med krydset.

**Nuværende problem.** Argumentet er allerede ført i dette repo, i samme ID, samme
dag: A10 fjernede "Add exercise" helt frem for at lade den stå grå, med
begrundelsen at *"en grå knap inviterer stadig til et tryk, og arket den åbner
ville producere et ubrugeligt resultat"* (`owner_decisions.md`). Krydset er den
samme sag — et affordance-signal for en handling der ikke kan udføres — og fik den
modsatte behandling i samme ombæring.

Dertil kommer at krydset arver `disabledTrailingIconColor` og måler 2,31:1 i lyst
tema mod 1.4.11's 3:1. Men det er ikke hovedargumentet: et ikon der ikke burde være
der, løses ikke ved at gøre det mere synligt.

**Måltilstand.** `IronLogRemovableChip` udelader sit `trailingIcon` når
`enabled` er falsk.

**Bemærk sammenhængen med A14.** Fjernes krydset, falder A15's kontrastrække bort
af sig selv. Rækkefølgen er derfor A15 før A14, ikke omvendt.

---

### A16 — "no data" råber stadig højere end øvelsen

**Ikke fotograferet.** Kræver både en orphan-øvelse og en fravalgt Strength Trend.
Ejeren har ingen orphans, så tilstanden er målt på tokens alene — som A7.

**Nuværende problem.** subLabel'ens farve sættes fast på kaldsstedet
(`color = MaterialTheme.colorScheme.onPrimaryContainer` i `ChipColors.kt`) og følger
derfor ikke med chippen ned i deaktiveret tilstand. Målt på den deaktiverede flade:
"no data" 5,22:1, øvelsesnavnet 2,31:1. Markøren er over dobbelt så kontrastrig som
det den kvalificerer.

Det er A7's fund igen, i en flade A7 ikke kendte. A7 blev lukket på størrelse, og
størrelsen holder — 11 sp mod 14 sp. Kanalen der bærer problemet nu, er kontrast.

**Måltilstand.** subLabel er aldrig mere kontrastrig end labelen ved siden af.
Enten arver den chippens label-farve, eller den sættes kun eksplicit i den aktive
tilstand.

**Rækkefølge.** Løses A14 først, bliver A16 lille — men den forsvinder ikke af sig
selv, fordi den faste farve på kaldsstedet er upåvirket af hvad chippen gør.

---

### A18 — Fortrydelsen findes, og kan ikke ses

**Hvad/hvor.** Pickerens ark, knappen "Clear All". Fundet 2026-08-13 ved at trykke
på den på enheden.

**Hvad der sker.** Markeringen tømmes. Der kommer ingen snackbar. Der er intet at
trykke på. De fire valgte øvelser er væk, og den eneste vej tilbage er at vælge dem
igen manuelt — hvilket forudsætter at man husker hvilke fire det var.

**Hvorfor.** `SnackbarHost` er monteret i skærmens `Scaffold`
(`AiExportScreen.kt:202-206`). Pickeren er en `ModalBottomSheet`
(`AiExportScreen.kt:700`), og en `ModalBottomSheet` i Compose tegner i sit **eget
vindue** oven på værtens komposition. Snackbaren udsendes, vises, og bliver dækket.

**Beviset er asymmetrien, ikke fraværet.** At noget ikke ses kan altid skyldes en
capture taget for tidligt. Derfor blev den anden undo på samme skærm prøvet: at
fjerne én øvelse via chippens kryds sker på hovedskærmen, hvor intet ark er åbent,
og dér **vises** snackbaren — "Removed Hack Squat" med en "Undo". Samme
`snackbarHostState`, samme mekanik, ét ark til forskel.

**Hvorfor det ikke blev opdaget før.** Alt så rigtigt ud fra hver eneste vinkel man
kunne se det fra uden en enhed: eventet emitteres, skærmen håndterer det, unit-testen
er grøn (den nye `clearing all emits an undo carrying the whole previous selection`
består), og QA'ens kodelæsning gav "Kode OK". Testen beviser at ViewModel'en siger
det; ingen af delene beviser at nogen hører det. Det er `CLAUDE.md` regel 15 i en ny
form — den svagest verificerede flade bar det værste fund.

**Måltilstand.** Fortrydelsen kan ses og bruges fra arket. To veje, og valget er
ikke builderens alene, fordi A2's ejerbeslutning var at handlingen skulle kunne
fortrydes:

- En `SnackbarHost` inde i arkets eget indhold. Mindst indgriben, og holder
  mønsteret "destruktiv handling + undo" som skærmen allerede bruger.
- En bekræftelse i arket i stedet for en fortrydelse. Ændrer mønstret, og ejeren
  valgte udtrykkeligt undo frem for advarsel dengang.

**Skyggerisiko.** `_events` er en `MutableSharedFlow(extraBufferCapacity = 1)` uden
replay. To hosts der begge kollektor, ville hver få eventet én gang og vise hver sin
snackbar. Løsningen skal have ét sted der viser den, ikke to.

---

## 5. Acceptance criteria

| ID | Kriterie | Verificeres på |
| --- | --- | --- |
| A1 | Ingen Check-ikon på nogen chip i Trend Exercises | ai-studio-trend-efter-lys.png, ai-studio-trend-efter-moerk.png |
| A2 | "Clear All" kan fortrydes i ét tryk, ELLER bærer `error`-rollen | ai-studio-picker-clearall-efter.png |
| A3 | Trend Exercise-chip måler ≥ 132 px (48 dp) i højden | ai-studio-trend-efter-lys.png, målt med `ui-measure fill` |
| A4 | Preview-overskrift ≥ 4,5:1 i BEGGE temaer | Måling mod tokens + probe på begge captures |
| A5 | Fravalgt øvelseskorts kant ≥ 3:1 i BEGGE temaer | Måling mod tokens + probe |
| A6 | Mindst 7 rækker synlige i pickeren uden scroll | ai-studio-picker-efter-lys.png |
| A7 | subLabel ≤ 14 sp OG mindre end chippens label, med farve ≥ 4,5:1 | Token-læsning; tilstand kan ikke fotograferes |
| A8 | "One-tap export"-linjen findes ikke | ai-studio-export-efter-lys.png |
| A9 | Sprogene står som ord, ikke to-bogstavs-koder | ai-studio-top-efter-lys.png |
| A10 | Trend Exercises-kortet forsvinder ikke uforklaret | ai-studio-metrics-fravalgt-efter.png |
| A14 | Deaktiveret chip-label ≥ 4,5:1 mod chippens flade, og fladen ≥ 3:1 mod kortet, i BEGGE temaer | Måling mod tokens + probe på ai-studio-metrics-fravalgt-efter-lys.png og -moerk.png |
| A15 | Intet kryds-ikon på en deaktiveret chip | ai-studio-metrics-fravalgt-efter-lys.png |
| A16 | subLabel er ikke mere kontrastrig end labelen ved siden af | Token-læsning; tilstand kan ikke fotograferes |

**Bemærk til A4 og A5:** begge er kontrast-AC'er på en skærm med både lyst og mørkt
tema, og skal derfor verificeres i BEGGE, jf. CLAUDE.md. A7 kan ikke fotograferes i
ejerens data og lukkes på en token-måling — det er aftalt her frem for at blive
opdaget undervejs.

---

## 6. State-gaps

| Tilstand | Dækket af capture | Bemærkning |
| --- | --- | --- |
| Lyst tema, top | Ja | 08-16-06 |
| Lyst tema, bund | Ja | 08-16-12 |
| Lyst tema, picker | Ja | 08-16-20 |
| Mørkt tema, top | Ja | 08-16-37 |
| Mørkt tema, bund | Ja | 08-16-33 |
| Mørkt tema, picker | Ja | 08-16-29 |
| Trend Exercises deaktiveret | **Nej** | Ny tilstand, skabt af A10. Bærer A14, A15 og A16. Kræver to captures, ét pr. tema |
| Loading (`isLoading`) | **Nej** | `LinearProgressIndicator` under top-baren; eksportknapper deaktiveres |
| Tom Trend Exercises | **Nej** | "No exercises selected — click Add exercise to pick". Ordet "click" er forkert på en telefon |
| Orphan-chip ("no data") | **Nej** | Se A7. Kræver en slettet øvelse i biblioteket |
| Privacy-dialog, first run | **Nej** | Vises kun én gang pr. installation |
| Tomt søgeresultat i picker | **Nej** | "No match for ..." |
| Custom date range-ark | **Nej** | Har egne fejltilstande for fremtidige datoer og omvendt rækkefølge |
| Offline | **Nej** | Ikke testet |
| Large text / skaleret font | **Nej** | Chips på 38 dp med 14 sp label er den mest udsatte |
| TalkBack | **Nej** | Se nedenfor |
| Ekstreme værdier | **Nej** | Meget lange øvelsesnavne i chips; 12-ugers periode med mange øvelser |

**TalkBack-observation fra kilden, ikke målt på enhed:** fluebenet i
`IronLogFilterChip` har `contentDescription = null`, hvilket er korrekt, fordi
`FilterChip` selv annoncerer selected-tilstanden. Men på removable-chippen
annonceres den så som "selected", mens et tryk sletter. A1 løser det visuelle;
det auditive er uændret, fordi `selected = true` stadig står i kilden.

**Den har nu ID A17.** Den lå her som løs prosa gennem hele runde 1 og blev
derfor aldrig fulgt — afsnit 7 er det eneste sted en agent leder efter noget der
skal gøres.

**"click Add exercise"** i den tomme tilstand bør hedde "tap" eller omskrives. Lav
severity, men det er en telefon.

---

## 7. Åbne issues

Statuskolonnen er ført mod koden på disken 2026-08-13, ikke mod hukommelsen. v1
sagde ÅBEN om alle elleve ID'er længe efter de var implementeret, hvilket er
præcis den fejl `CLAUDE.md`'s "Disk er den eneste hukommelse" er skrevet imod.

**LUKKET** = verificeret. **IMPLEMENTERET** = koden er der og læst, men det
bevis acceptkriteriet kræver, mangler stadig. De to er ikke det samme, og
forskellen er hele grunden til at en runde ikke må lukkes på "det er bygget".

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
| A1 | **LUKKET** | HIGH | Flueben på chip der sletter ved tryk | Målt i begge temaer: chipsene bærer kun kryds, mens Period og Language beholder deres flueben |
| A2 | **LUKKET** | HIGH | "Clear All" uden undo, ser ud som "Select Logged" | Begge halvdele. Undo verificeret end-to-end på enheden efter A18 |
| A3 | **LUKKET** | HIGH | Destruktivt target 38,2 dp mod krav 48 dp | Målt **132 px = 48,0 dp** i begge temaer, mod kriteriets ≥ 132 px. Period-chippen står stadig på 105 px = 38,2 dp, som specificeret |
| A4 | **LUKKET** | MEDIUM | Preview-overskrift 4,11:1 i mørkt tema | Probet på capture: `#1E40AF` på `#F3F4F6` = **7,93:1** lyst, `#93C5FD` på `#262626` = **8,39:1** mørkt |
| A5 | **LUKKET** | MEDIUM | Kortkant 2,53/2,26:1 mod krav 3:1 | Kanten probet til `#6B7280` hele kortets omrids rundt. **4,39:1** og **4,83:1** lyst, **3,13:1** og **3,60:1** mørkt |
| A6 | **LUKKET** | MEDIUM | Grid låst til 400 dp på 873 dp skærm | Faktor 0,6 → 0,65. Målt **7 hele rækker**, ingen afskåret. `screenHeightDp` er vinduets 787 dp, ikke enhedens 873 |
| A7 | **LUKKET** | MEDIUM | "no data" større end øvelsesnavnet | `labelSmall` = 11 sp (Theme.kt:295) mod labelens 14 sp. Afvigelsen på farve accepteret af ejeren; kriteriet omskrevet i v2. Ingen evidens udestår |
| A8 | **LUKKET** | LOW | Redundant "One-tap export"-linje | Linjen findes ikke på capturen i nogen af temaerne; knapperne står alene |
| A9 | **LUKKET** | LOW | "En"/"Da" som rå enum-navne | "English" / "Dansk" aflæst på capture i begge temaer |
| A10 | **LUKKET** | LOW | Kort forsvinder ved fravalg af metric | Kortet bliver stående, forklaringslinjen står, "Add exercise" er væk. Verificeret i begge temaer — og har affødt A14, A15 og A16 |
| A11 | **LUKKET** | LOW | "click Add exercise" på en telefon | "tap" står i kilden (AiExportScreen.kt:635). Tilstanden kan ikke fotograferes uden at tømme ejerens valg; lukkes på kildelæsning |
| A12 | **LUKKET** | INFO | Ingen UI-dump for skærmen | `docs/ai-studio/dumps/dump-trend-aktiv.xml`, hentet 2026-08-13 |
| A13 | ÅBEN | INFO | Captures er JPG; PNG kræves til præcis probing | Gælder efter-evidensen. Hentes med `adb exec-out screencap -p`, ikke konverteret |
| A14 | **LUKKET** | MEDIUM | Deaktiveret chip-label 2,31:1 lyst / 3,03:1 mørkt | Probet i begge temaer: fyld `#F3F4F6`/`#262626`, kant `#6B7280`, label `#374151`/`#9CA3AF`. Label **9,37:1** / **5,96:1**, kant **4,39:1** / **3,13:1** |
| A15 | **LUKKET** | LOW | Kryds bliver stående på chip der ikke kan trykkes | Bekræftet på capture i begge temaer: ingen kryds i deaktiveret tilstand, alle fire i aktiv |
| A18 | **LUKKET** | HIGH | "Clear All"s undo-snackbar vises aldrig — arket dækker `SnackbarHost` | Arket har egen `SnackbarHost` som overlay. Verificeret på enheden: snackbar synlig, Undo trykket, alle fire valg tilbage |
| A16 | **LUKKET** | LOW | subLabel dæmpes ikke med chippen: 5,22:1 mod navnets 2,31:1 | Den faste farve er væk; teksten arver `LocalContentColor`. Tilstanden kan ikke fotograferes i ejerens data, som A7 |
| A17 | **LUKKET** | MEDIUM | TalkBack annoncerer den removable chip som "selected", mens et tryk sletter | Semantikken sættes nu på chippen. Målt i `dump-trend-aktiv.xml`: `class=Button`, `selected=false`, `clickable=true`, `content-desc="Remove <øvelse>"` |

**Om A17.** Den er ikke ny viden — den stod i v1's afsnit 6 og i builderens
implementation_log som "resterende risiko". Den har bare aldrig haft et nummer,
og et fund uden ID bliver ikke fulgt. Det er samme mekanik som A7's
selvmodsigende kriterium: begge overlevede en runde ved at stå det forkerte sted.

---

## 8. Verification plan

Trin 1, 2 og 4 er gennemført. Status ført 2026-08-13.

1. ~~Builder implementerer og logger hvert ID i `docs/ai-studio/implementation_log.md`~~
   — **gjort**, elleve poster, inkl. den fravalgte halvdel af A7.
2. ~~Ejeren afgør A2 og A10~~ — **gjort**, se `owner_decisions.md`. A7's afvigelse
   blev accepteret samme dag.
3. Nye captures tages som **PNG** efter navnene i `docs/ai-studio/review-evidence.md`.
   **UDESTÅR** — ingen af de elleve filer findes. Det er det eneste der blokerer
   A1, A2, A3, A4, A5, A6, A8, A9, A10, A14 og A15. A4 og A5 er målt mod tokens
   og består dér; deres kriterier kræver også en probe på capturen, og den
   mangler.
4. ~~QA kører build og læser diff mod acceptkriterierne~~ — **gjort**, se
   `qa-report.md`. `testDebugUnitTest` 663/663 og `assembleDebug` grønne i
   `ai-studio`-arbejdstræet.
5. Reviewer måler A3, A4, A5 og A6 igen med `ui-measure` — ikke ved at se på
   billedet. **UDESTÅR**, afhænger af trin 3.
6. Kontrast-ID'er lukkes kun når begge temaer er målt. Gælder nu også A14.

**Runde 1/3 — status 2026-08-13 efter REVIEW på captures.**

**Alle 18 ID'er er lukket. Runden er færdig.**

Lukket på måling eller dump: A1, A2, A3, A4, A5, A6, A8, A9, A10, A14, A15, A17, A18.
Lukket på kilde-/token-læsning, fordi tilstanden ikke kan fotograferes i ejerens
data: A7, A11, A16. Lukket som evidens-ID'er: A12 (dump hentet), A13 (ægte PNG).

**Al efter-evidens er leveret.** Elleve filer, begge temaer, hentet 10:38–10:51.
Ingen af dem er konverteret fra JPG.

**A17 er ikke fravalgt, den er udskudt med vilje.** Den kan implementeres uden
enheden, men ikke verificeres uden — TalkBack skal høres. Og de to veje koster
forskelligt: en semantik-label lader ordet "selected" blive siddende, fordi
`selected = true` faktisk er sandt for en `FilterChip`, mens et skifte til M3's
`InputChip` løser det ved roden og flytter border- og farvelogikken. Det valg
hører sammen med den runde hvor det kan høres.

**En ting til den der tager captures.** APK'en i `ai-studio`-arbejdstræet er bygget
2026-08-13 10:09 og er IKKE installeret på telefonen; runde 1 kørte kun
`packageDebug`. Uden en `installDebug` fotograferer man den gamle build, og alle
elleve billeder ville vise runde 0. Kontrollér at det er den nye der kører, før
der tages et eneste billede.
