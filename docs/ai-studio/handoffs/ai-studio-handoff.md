<!-- version: 1 -->

# HANDOFF — AI Coach Studio

- **Screen name:** AI Coach Studio
- **Slug:** ai-studio
- **Kilde i kode:** app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt
- **Dato:** 2026-08-13
- **Runde:** 1/3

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
| A7 | MEDIUM | `IronLogRemovableChip` subLabel | "no data" sættes i 16 sp mod chip-labelens 14 sp — kvalifikatoren er større end det den kvalificerer. Ikke fotograferet; målt på tokens | Sæt subLabel mindre end labelen, ikke større | subLabel ≤ 14 sp, og visuelt underordnet |
| A8 | LOW | Export-kort | "One-tap export: CSV (last used)" gentager knappen under sig, i datafonten. På first run står der "(default)", som intet betyder for en løfter | Slet linjen. Den fremhævede knap siger det selv | Linjen findes ikke |
| A9 | LOW | Response Language | "En" / "Da" er rå enum-navne. Alle andre chips på skærmen er ord | Skriv sprogene ud | Ingen to-bogstavs-koder |
| A10 | LOW | Include Metrics | Fravalg af "Strength Trend" fjerner hele Trend Exercises-kortet uden varsel. Valget bevares i prefs, men skærmen viser intet | Behold kortet i deaktiveret tilstand, eller forklar sammenhængen | Kortet forsvinder ikke uforklaret |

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

---

### A7 — Kvalifikatoren der er større end det den kvalificerer

**Ikke fotograferet.** Ejeren har ingen orphan-øvelser i de leverede captures, så
tilstanden er målt på tokens alene. Den nås når en øvelse slettes fra biblioteket
mens dens id stadig ligger i AI-valget.

**Nuværende problem.** Chippens subLabel — teksten "no data" — sættes i `titleMedium`
= 16 sp og i `onSurface` på fuld styrke. Chippens egen label er `labelLarge` = 14 sp
i `onPrimaryContainer`. Markøren der siger "denne øvelse har ingen data" er altså
både større og mere kontrastrig end øvelsens navn.

**Måltilstand.** subLabel er visuelt underordnet labelen: mindre punktstørrelse, og
en dæmpet farverolle.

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
| A7 | subLabel ≤ 14 sp og dæmpet farverolle | Token-læsning; tilstand kan ikke fotograferes |
| A8 | "One-tap export"-linjen findes ikke | ai-studio-export-efter-lys.png |
| A9 | Sprogene står som ord, ikke to-bogstavs-koder | ai-studio-top-efter-lys.png |
| A10 | Trend Exercises-kortet forsvinder ikke uforklaret | ai-studio-metrics-fravalgt-efter.png |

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
det auditive bør kontrolleres i samme runde.

**"click Add exercise"** i den tomme tilstand bør hedde "tap" eller omskrives. Lav
severity, men det er en telefon.

---

## 7. Åbne issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
| A1 | ÅBEN | HIGH | Flueben på chip der sletter ved tryk | Builder implementerer |
| A2 | ÅBEN | HIGH | "Clear All" uden undo, ser ud som "Select Logged" | **Ejerbeslutning**: undo eller error-rolle; og skal "Select Logged" udvide frem for at erstatte? |
| A3 | ÅBEN | HIGH | Destruktivt target 38,2 dp mod krav 48 dp | Builder implementerer; ret også den urigtige kommentar |
| A4 | ÅBEN | MEDIUM | Preview-overskrift 4,11:1 i mørkt tema | Builder vælger farve, reviewer måler |
| A5 | ÅBEN | MEDIUM | Kortkant 2,53/2,26:1 mod krav 3:1 | Builder implementerer |
| A6 | ÅBEN | MEDIUM | Grid låst til 400 dp på 873 dp skærm | Builder implementerer |
| A7 | ÅBEN | MEDIUM | "no data" større end øvelsesnavnet | Builder implementerer |
| A8 | ÅBEN | LOW | Redundant "One-tap export"-linje | Builder implementerer |
| A9 | ÅBEN | LOW | "En"/"Da" som rå enum-navne | Builder implementerer |
| A10 | ÅBEN | LOW | Kort forsvinder ved fravalg af metric | **Ejerbeslutning**: skjul eller deaktivér |
| A11 | ÅBEN | LOW | "click Add exercise" på en telefon | Builder implementerer |
| A12 | ÅBEN | INFO | Ingen UI-dump for skærmen | Hentes næste gang enheden er i brug |
| A13 | ÅBEN | INFO | Captures er JPG; PNG kræves til præcis probing | Gælder næste runde |

---

## 8. Verification plan

1. Builder implementerer og logger hvert ID i `docs/ai-studio/implementation_log.md`,
   også fravalgte.
2. Ejeren afgør A2 og A10 før implementering af netop de to.
3. Nye captures tages som **PNG** efter navnene i `docs/ai-studio/review-evidence.md`.
4. QA kører build og læser diff mod acceptkriterierne.
5. Reviewer måler A3, A4, A5 og A6 igen med `ui-measure` — ikke ved at se på billedet.
6. Kontrast-ID'er lukkes kun når begge temaer er målt.
