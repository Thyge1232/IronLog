# UX-audit: LOG-skærmen

Runde 1, 2026-08-11. Dækker **hovedskærmen** (`WorkoutCalendarScreen` →
`WorkoutSessionScreen` → `ExerciseGridCard`/`UnifiedSetRow`) i dens tre tilstande:
sammenfoldet liste, udfoldet kort, og numpad. Ark, tomme tilstande, post-session-flowet
og survey-dialogen er IKKE dækket — de er selvstændige skærme og hører til senere runder.

Alle tal er målt med `ui-measure` mod skærmbilleder taget på telefonen, eller læst som
tokens i koden. Intet her er `[UMÅLT]`.

## Kilder

| Fil | Tilstand |
|---|---|
| `log-01.png` | lyst tema, sammenfoldet |
| `log-02-expanded.png` | lyst tema, Deadlift udfoldet |
| `log-03-numpad.png` | lyst tema, numpad åben på KG |
| `log-04-afterback.png` | resultat af BACK med numpad åben |
| `log-05-dark.png` / `log-06-dark-expanded.png` | mørkt tema, begge tilstande |

(I scratchpad. `docs/screenshots/` tilhører reviewer-agenten.)

---

## Fund

### LX1 — "næste sæt"-markeringen findes ikke, før det første sæt er logget

`_activeFocusTarget` starter som `null` og skrives præcis to steder, begge nedstrøms for
en sæt-toggle: `toggleSetCompleted` (`WorkoutSessionViewModel.kt:2783`) og `onDeleteSet`
(`:2397`). Ingenting sætter den, når en side indlæses.

Konsekvensen er, at hele den mekanik der er dokumenteret i
`WorkoutSessionComponents.kt:881` — *"den NÆSTE handling er skærmens eneste solide
primary"* — er **fraværende i det ene øjeblik brugeren endnu ikke har gjort noget**.
Ingen udfyldt primary-check, ingen tonal container, ingen auto-scroll. Verificeret på
`log-02-expanded.png`: begge check-cirkler er tomme omrids.

Den optræder først, når brugeren selv har fundet og trykket det første check — altså når
den er mindst nødvendig.

**Retning:** frø målet til første ikke-fuldførte sæt, når en side bliver den aktuelle.

### LX2 — BACK forlader appen fra numpad og fra udfoldet kort

Der findes ingen `BackHandler` nogen steder i LOG-træet. Grep over hele `ui/` finder kun
to: `EditExerciseScreen.kt:135` og `ProgramBuilderScreen.kt:285`.

Verificeret empirisk: med numpad åben på Deadlift sæt 1 gav `KEYCODE_BACK` launcher-
skærmen (`log-04-afterback.png`).

Det er skarpere end det lyder, fordi begge tilstande **skjuler bundnavigationen**
(`anyExpandedOnSettled` → `setBottomNavVisible(false)`). De præsenterer sig som modale og
har ingen vej ud bagud. Numpadden har desuden hverken annuller-tast eller scrim — `DONE`
er dens eneste udgang.

### LX3 — i selve logge-tilstanden viser skærmen ingen dato

Når et kort er udfoldet, skjuler `AnimatedVisibility(!anyExpandedOnSettled)` både
`RotationVolumeBar` og `DateStrip` (`WorkoutCalendarScreen.kt:419-452`). Topbaren bærer
program, blok og uge — ikke dato.

Man kan altså logge ind i en forgangen dag uden at noget på skærmen siger hvilken.
Det eneste spor er knappen "Jump to Today", som ligger under samtlige øvelser i listen.

### LX4 — `0/2`-badgens omrids kan ikke ses

`RowProgressBadge` (`IronLogRows.kt:473`) tegner sin ramme med `outlineVariant`.

| Tema | Målt | Krav (1.4.11) |
|---|---|---|
| Lyst | **1,15:1** | 3:1 |
| Mørkt | **1,03:1** | 3:1 |

Det er samme token og samme fejltype som `ChipColors.kt:112` allerede har udskiftet med
`SlateGray` for `IronLogFilterChip` — dens egen kommentar citerer 1,12:1 / 1,19:1.

Badgen er ikke en kontrol, så 1.4.11 binder ikke strengt, og tallet `0/2` bærer
informationen alene. Men pillen bliver tegnet og kan ikke ses. Enten en rigtig ramme
eller ingen ramme.

### LX5 — gitterets kolonne-dividere tegnes usynlige

`outlineColorDim = outlineVariant.copy(alpha = 0.3f)` (`WorkoutSessionComponents.kt:630`).

| Tema | Målt |
|---|---|
| Lyst | **1,12:1** |
| Mørkt | **1,04:1** |

De er gitterets eneste strukturelle adskillelse. Til gengæld har gitteret ikke brug for
dem: se PASS-listen nedenfor — kolonnecentrene flugter inden for 0,36 dp. Så dette er
"tegn dem ordentligt eller slet dem", ikke "gitteret er i stykker".

### LX6 — `numpadHeight = 280.dp` er en håndkopi af numpaddens rigtige højde

`WorkoutSessionScreen.kt:124` reserverer 280 dp i bunden af listen. `CustomNumpad` måler
4 × `PrimaryActionHeight` + 3 × 8 + 2 × 8 = **264 dp** (målt på telefonen: 726 px ÷ 2,75 =
264,0 dp).

Der er altså 16 dp luft i dag, og intet overlapper. Men de to tal bor i hver sin fil uden
forbindelse, så en femte tastrække eller en ændret `PrimaryActionHeight` under-reserverer
lydløst. Samme form som CLAUDE.md regel 12.

### LX7 — død parameter og død state i `WorkoutSessionScreen`

- `restTimerDuration: Int` (`:62`) sendes fra `WorkoutCalendarScreen.kt:620` og læses aldrig.
- `rpePickerSetId` (`:86`) erklæres og læses aldrig — den levende ligger i `ExerciseGridCard:230`.

### LX8 — "Plan:" bruger samme blå som de trykbare elementer

| Element | Token | Farve |
|---|---|---|
| `Plan: 3 reps @ 8.5` | `TextBlue` (`RowInstruction`) | `#1E40AF` |
| `Add Exercise`-label | | `#1D4ED8` |
| `TODAY` i datostriben | `primary` | `#2563EB` |

Tre blå inden for få ΔE, hvoraf den ene er ikke-interaktiv data. Valget er bevidst
(kontrast-kommentar i `IronLogRows.kt:403`), så dette er noteret til protokollen, ikke
påstået forkert.

### LX9 — numpaddens kraftigste taster er dens mindst betydningsfulde

`+2.5` / `-2.5` er `secondaryContainer` = `GraphiteLight`, altså mørk fyldt. De vejer
visuelt tungere end de ni cifre og tungere end `NEXT` (`primaryContainer`, bleg blå) —
og `NEXT` er den tast der fører logge-flowet videre.

---

## Målt og i orden (ikke fund)

| Påstand | Målt |
|---|---|
| Kolonnerne flugter mellem header og værdirækker | spredning 0,18–0,36 dp over 5 kolonner × 3 bånd |
| `Last:`-linjens kontrast | 9,37:1 lyst / 5,96:1 mørkt |
| Gitter-headerens kontrast (`SET`/`KG`/…) | 6,86:1 mørkt |
| Tom check-cirkel som ikke-tekst-grænse | 3,30:1 mørkt / 3,34:1 lyst — over 3:1 |
| Muskelstribens fade i højre kant | rendes reelt: bjælken går `#B8D7A9` → `#F1F7EE` over de sidste ~40 px |
| Numpadden dækker ikke listen | 16 dp luft mellem sidste listeindhold (y=1500) og numpad-top (y=1544) |
| Listens rytme | 35,3–35,6 px-dp mellem kort, 5,1 dp inde i kortet — regelmæssig |

---

## Status: alle ni behandlet

Rettet samme dag, efter at brugeren havde triageret de fire designvalg (auto-åbn, datoens
placering, de to rammer, tastvægten). Verificeret på telefonen med `fix-01` … `fix-05`.

| ID | Afgørelse | Verificeret |
|---|---|---|
| LX1 | Frø markøren ved sideindlæsning, men **åbn ikke** kortet | `fix-01` lander sammenfoldet med stribe + nav; `fix-02` viser sæt 1 med fyldt blå check |
| LX2 | `BackHandler`: numpad → luk, udfoldet kort → fold sammen | `fix-02` og `fix-04` er byte-identiske (md5 `ec6c5a75`) → BACK lukkede numpadden uden at committe; andet BACK gav bundnavigation tilbage, ikke launcheren |
| LX3 | Datoen på egen linje i topbaren, altid | `fix-01`: "TODAY · Tue, Aug 11" |
| LX4 | `SlateGray` som chippen i `ChipColors.kt` | målt `#6B7280`: **4,39:1** lyst / **3,13:1** mørkt (var 1,15 / 1,03) |
| LX5 | Dividerne slettet, gutteren beholdt | `fix-02`: ingen streger, kolonnerne flugter stadig |
| LX6 | `NumpadHeight` eksporteres fra `CustomNumpad` | 264 dp udledt; de 16 dp hedder nu `numpadClearance` |
| LX7 | Slettet | `restTimerDuration` og `rpePickerSetId` er væk |
| LX8 | **Ingen ændring** — bevidst og målt (8,7:1) | — |
| LX9 | STEP og NEXT byttet — **senere korrigeret, se nedenfor** | `fix-03`: `+2.5`/`−2.5` blege, `NEXT` mørkfyldt, `DONE` blå |

LX1 kostede syv nye unit-tests (`ComputeToggleMutationTest`, 457 → 464). `firstIncompleteTarget`
er bevidst IKKE `findNextTarget`: den sidste svarer "hvad kommer efter det sæt der lige blev
trykket" og springer derfor alt før det over, så logger man sæt 2 først, ville sæt 1 aldrig
blive markeret igen. Begge veje er pinnet.

---

# Runde 2

Samme dag. Dækker de tilstande runde 1 ikke var i — den fuldførte session (read-only) og
datostriben under en anden valgt dag end i dag — plus et gennemsyn af hvad runde 1 selv
kan have skabt.

Nye kilder: `r2-01-completed.png` (mandag 10., fuldført session), `r2-02-reseed.png`.

### LX10 — markøren forsvandt permanent, hvis man af-tikkede et sæt · RETTET

`computeToggleMutation` returnerer et **null** focus target når et sæt af-tikkes — det er
hårdkodet i undo-grenen. Før LX1 betød det ingenting, fordi markøren alligevel kun fandtes
efter et tik.

LX1 gjorde det til en regression. Skærmen lover nu "markøren peger på næste sæt der skal
logges", og at af-tikke et sæt skaber præcis sådan et sæt — samtidig med at markøren
forsvinder. Og den kom ikke igen: `observeFocusSeed` fyrede kun mens targetet var null OG
sidens øvelsesantal ændrede sig, og et af-tik ændrer ingen af delene.

Samme hul ramte to andre veje: efter en **swap** eller en **fortrudt sletning** kunne
targetet pege på et række-id der ikke længere fandtes, uden at noget frøede om.

Rettet ved at frø på *gyldighed* frem for på null: peger targetet ikke længere på et
ulogget sæt, frøes der om. Det overtrumfer ikke `findNextTarget` — et target der stadig
peger på et åbent sæt bliver rørt, så tikker man sæt 2 først, bliver markøren stående på
sæt 3 i stedet for at snappe tilbage til sæt 1. Seks nye tests.

Tildelingen af `_activeFocusTarget` er samtidig flyttet til FØR `_state.update`, så der
ikke findes et vindue hvor siden er ny og targetet er det gamle. Vinduet var lukket i dag
(intet suspenderer mellem de to), men det ville blive åbnet af det første suspend-kald
nogen tilføjede, og det ville vise sig som at markøren hopper baglæns.

**Ikke verificeret på telefonen.** Af-tik-vejen kræver at skrive til brugerens levende
tirsdags-session — tik, af-tik, og en regenerering af back-off-sæt undervejs. Det er
rule 20-territorium og blev ikke gjort uspurgt. Dækket af tests; `r2-02-reseed.png`
bekræfter kun at LX1's frø stadig virker efter omskrivningen (`#2563EB` på sæt 1).

### LX11 — "valgt" og "i dag" skelnes kun af hvilken kant en 3dp-bjælke sidder på · RETTET

> Ejerens valg: M3's egen grammatik. Valgt = **fyldt** primary-pille bag tallet (hvidt tal),
> i dag = **omrids**; valgt+i dag = fyldt (fyldet vinder). Bjælkerne er væk, og
> dagstype-labels (UPPER/LOWER) er afblåede, så blå kun betyder valgt-eller-i-dag —
> TODAY beholder den, fordi den ER en i-dag-markør. Verificeret på skærmen i begge
> tilstande: MON-valgt/TUE-i-dag (`h2-strip`) og TUE-valgt+i-dag (`h10-strip`).

Målt på `r2-01-completed.png`, hvor mandag er valgt og tirsdag er i dag:

| | LØR (ingen af delene) | **MAN (valgt)** | TIR (i dag) |
|---|---|---|---|
| dagsnavn | `#374151` grå | `#2563EB` **blå** | `#374151` grå |
| dagsnummer | `#111827` | `#111827` | `#2563EB` **blå** |
| bundlabel | `#2563EB` ("LOWER") | `#2563EB` ("UPPER") | `#2563EB` ("TODAY") |
| 3dp-bjælke | ingen | **bunden** | **toppen** |

Blå betyder tre forskellige ting i samme 72dp-kolonne, og de to tilstande bruger den på
hver sin linje uden at nogen af dem er stærkere. Bundlabelen er blå på **alle** dage der
har en, også lørdag som hverken er valgt eller i dag.

Det eneste pålidelige skel er om bjælken sidder øverst eller nederst — 3 px, i en stribe
der selv har en over- og underkant.

Værst: den **valgte** dag er den hvis indhold fylder skærmen, og dens tal står i samme
`#111827` som en vilkårlig anden dag. Den er ikke den kraftigste af de to.

### LX12 — på en fuldført session står forudsigelsen over resultatet · RETTET

> Ejerens valg: byt rollerne. Resultatet (`✓ Top …`) har nu den fremhævede linje,
> `Next: …` er grå meta. Verificeret på mandagens session — alle seks kort (`h2-th`).
> Bivirkning fanget undervejs: fremhævelsen bruger TextBlue, så en probe der ledte efter
> "kun-i-dag-blå" blev ugyldig — skrevet ind i hændelseslisten nedenfor.

`ExerciseGridCard`s `isReadOnly`-gren giver `nextSessionDisplay` pladsen i `RowInstruction`
(blå, `labelMedium`, Medium) og sessionens eget resultat pladsen i `RowMeta` (grå,
`labelSmall`).

På `r2-01-completed.png` læser Bench Press:

```
Bench Press · Barbell
Next: 125×5 @8          ← blå, fremhævet   (hvad du SKAL næste gang)
✓ Top 125×5 @8.5        ← grå, lille       (hvad du GJORDE)
```

Kigger man på en forgangen session, er resultatet indholdet. Et bytte af de to roller er
en linjes ændring, men det ændrer hvad skærmen handler om — derfor ikke rettet uspurgt.

### Undersøgt og forkastet

`targetDisplay` har tre former på en fuldført session — `✓ 125×5 @8.5`, `✓ 2 × 100×8 @8`,
`✓ Top 125×5 @8.5`. Det lignede tre udformninger af samme felt. Læst i kilden
(`WorkoutSessionViewModel.kt:1742-1754`) er det ét sæt, identiske sæt, og blandede sæt —
tre forskellige data der fortjener tre forskellige sætninger. Ikke et fund.

### Meta

Ét af tre fund i denne runde var skabt af den forrige. I analytics-sessionen var det fire
af syv. Mønsteret holder: en runde der retter ni ting skal efterfølges af en runde der
kigger på de ni.

---

# Runde 3

Samme dag. Dækker de interaktive tilstande der kræver et tryk for at nås — delete-mode og
RPE-pickeren — plus endnu et gennemsyn af hvad de to foregående runder har skabt.

Nye kilder: `r3-01-deletemode.png`, `r3-02-rpepicker.png`, `r3-03-sat.png`,
`r3-04-rpe-numpad.png`, `r3-05-final.png`.

### LX13 — RPE-pickeren åbnede med sin egen valgte værdi klippet af · FJERNET

Rækken har ni chips (6 … 10) i en `horizontalScroll` og åbner altid på position 0. Med
8,5 valgt lå den valgte chip halvt uden for højre skærmkant, og 9 / 9,5 / 10 helt udenfor.
`DateStrip` gør det rigtige et par hundrede linjer væk — `animateScrollToItem` til den
valgte dag — så mønsteret fandtes allerede i filen.

**Fjernet helt** efter ejerens beslutning midt i runden: det var en anden måde at indtaste
ét af rækkens tre tal på, og numpadden stepper allerede RPE i halve. RPE-cellen router nu
til numpadden som vægt og reps, med `+0,5` / `−0,5`. Verificeret (`r3-04`). Fem imports
blev forældreløse og er fjernet.

### LX14 — delete-mode fjerner de numre man vælger efter, og lader den blå check blive · RETTET

> Ejerens valg: ⊖ flytter til ✓-kolonnen — rækkehandlingens kolonne i alle andre
> tilstande — sætnumrene bliver stående, fokus-markeringen undertrykkes mens tilstanden
> er aktiv, og headeren skifter ✓ → ⊖. Ripple og haptik følger med handlingen.
> Verificeret på skærmen (`h12-grid`): numre 1-2 synlige, røde ⊖ i højre kolonne, ingen
> blå zone, DONE rød.

To ting i samme tilstand (`r3-01-deletemode.png`):

1. SET-kolonnen erstatter sættets **nummer** med et rødt ⊖. Mens man beslutter *hvilket*
   sæt der skal slettes, er den eneste identifikator væk — man vælger på position. To
   rækker der begge siger `3` reps er ikke til at skelne på andet end rækkefølge.
2. Den fokuserede række beholder sin **fyldte blå check** samtidig med at den har fået et
   rødt ⊖. Én række tilbyder to modsatrettede handlinger på samme tid: "log det her" og
   "slet det her".

Der er fortryd på sletningen (`setDeletedEvent` → snackbar), så konsekvensen er ikke
permanent. Men det er stadig to tilstande tegnet oven i hinanden.

Ikke rettet: hvordan delete-mode skal se ud er et designvalg.

### LX15 — den frøede markør kunne love et tryk der ikke fandtes · RETTET

Tredje gang i træk at en runde finder noget den forrige skabte, og denne var latent.

`seedFocusTarget` spørger ikke om siden er fuldført, og `UnifiedSetRow`s `isFocused`-gren
havde ingen `isReadOnly`-vagt — mens check-kolonnen ved siden af er
`clickable(enabled = !isReadOnly)`. Før LX1 kunne de to ikke være uenige: markøren fandtes
kun som følge af en toggle, og en read-only side kan ikke toggles. Frøet fjernede den
tilfældighed.

Konsekvens: en **fuldført** session der stadig indeholder et ulogget sæt — survey-dialogen
lader én afslutte med et, og tæller dem endda — ville tegne den solide blå check på en
række der ikke gør noget.

**Jeg fandt ingen levende sag.** Både mandag den 10. og lørdag den 8. er fuldt loggede
(`r3-03`). Fundet står på kodens to linjer, ikke på et screenshot, og er markeret som
latent af den grund.

Rettet med `showFocus = isFocused && !isReadOnly` for alle fire visuelle udslag (tint,
container, ripple-farve, ikonet). `isReadOnly` er kaldstedets `setReadOnly`, som allerede
tager højde for Edit Sets, så en session man redigerer beholder sin markør. `r3-05`
bekræfter at den redigerbare sag er urørt.

### Undersøgt og fundet i orden

Program-builderens numpad deler `CustomNumpad` med logskærmen, så LX9's rollebytte ramte
den også. Dens `NumpadConfig` (`ProgramBuilderScreen.kt:1088`) er strukturelt identisk med
logskærmens — alle fire højrekolonne-taster, samme roller — så den tegnes ens. Afgjort ved
at læse konfigurationen frem for at køre brugerens rigtige program på telefonen.

### Meta

Runde 1: 9 fund. Runde 2: 3, hvoraf 1 var skabt af runde 1. Runde 3: 3, hvoraf 1 var skabt
af runde 1 og først blev synlig efter runde 2's omskrivning. Andelen falder, men den er
ikke nul endnu.

---

# Runde 4

Samme dag. To akser der aldrig var målt på denne skærm: **skriftskala** og **numpadden i
mørkt tema**. Ingen kodeændringer i denne runde — alle tre fund er præeksisterende, ikke
regressioner fra runde 1-3, og de to første koster layout-plads at rette.

Nye kilder: `r4-04-dark-numpad.png`, `r4-05-fs-collapsed.png`, `r4-06-fs-expanded.png`.
Efter-billeder: `r5-01` … `r5-06`.

> **Status: alle tre rettet** efter ejerens beslutning, umiddelbart efter runden.
> Se "Rettelserne" nederst i dette afsnit.

### LX16 — muskelstriben taber sine nævnere ved stor skrift

Ved `font_scale 1.30` læser striben `BCK 9…  QUA 4…  HAM 2…  GLU 0…  CAL 2…`.

Hele stribens indhold er *udført/mål*, og det er målet der forsvinder. `RotationVolumeBar`
regner med `minItemWidth = 64.dp` — en fast dp-værdi — og labelen er
`maxLines = 1, overflow = Ellipsis`, så teksten vokser mens kassen ikke gør.

Analytics-skærmen ramte præcis dette (AX21) og løste det med
`LocalDensity.current.fontScale` som multiplikator på bredderne. Præcedensen ligger i
repoet.

### LX17 — datostriben klipper sin dagstype midt i bogstaverne

`DateStripItem` er `.height(SecondaryActionHeight)` = 48 dp fast, med tre stablede `Text`
indeni. Målt ved 1,30×: båndet er **48,7 dp** — uændret — og der står **958 mørke pixels
inden for 10 px af båndets underkant**, altså glyffer der løber ind i grænsen. `UPPER`
under MON 10 er skåret vandret gennem bogstaverne.

Det er værre end en ellipse: en afkortet tekst ser tilsigtet ud, en halv bogstavrække ser
ud som en renderingsfejl.

### LX18 — numpaddens taster har ingen synlige kanter, i BEGGE temaer

Målt på skærmen, ikke udledt af tokens:

| | container | tast | kontrast |
|---|---|---|---|
| **Mørkt** | `#1D2531` | DIGIT `#1C212A` | **1,05:1** |
| | | NEXT `#1F2937` | **1,05:1** |
| | | STEP `#1E3A5F` | 1,34:1 |
| | | DONE `#3B82F6` | 4,19:1 |
| **Lyst** | `#E8EEFD` | DIGIT `#F0F4FE` | **1,06:1** |

Ni af seksten taster findes kun som deres label. Fladen mellem dem og fladen under dem er
den samme farve; det er tallenes placering der antyder hvor man trykker.

**Ikke skabt af LX9.** DIGIT blev aldrig byttet, og NEXT's 1,05:1 er samme tal som STEP
ville have haft før byttet. Grunden til at det aldrig er fanget: `docs/ui-audit-2.md:265`
målte `NEXT 5,49:1` — det er **labelen på tasten**, ikke tasten mod dens baggrund.
Kommentaren i `CustomNumpad.kt` der citerer den måling er sand og handler om noget andet.
Rammer også builderens numpad.

### Målt og i orden

**Sætgitteret holder ved 1,30×.** `212.5`, `180`, reps, RPE og check-zonen er hverken
klippet eller sammenfaldne, og kolonnerne flugter stadig (`r4-06`). Skaden fra skriftskala
er isoleret til de to striber med fast højde/bredde over listen.

### Lukket: et udskudt punkt fra ui-audit-2

`docs/ui-audit-2.md:206` efterlod åbent: *"numpad og `RestTimerBar` kan overlappe når
hvileuret kører samtidig med at numpad'en er åben. Ikke undersøgt."*

Svaret følger af layoutet. `RestTimerBar` ligger i Scaffoldens `bottomBar`; logskærmens
rod-`Box` ligger inde i `Modifier.padding(innerPadding)`, så dens underkant **er** uret
overkant. Numpadden er `align(Alignment.BottomCenter)` i den Box og stabler sig derfor
oven på uret i stedet for over det. De kan ikke overlappe.

**Ikke verificeret på telefonen:** hvileuret kan kun startes ved at logge et sæt i
brugerens levende session.

### En fejl jeg lavede undervejs

Jeg skiftede til mørkt tema og trykkede derefter på koordinater **uden først at tage et
skærmbillede og se hvor jeg var**. Temaskiftet havde sendt appen i baggrunden, skærmen var
gået i dvale, og `KEYCODE_WAKEUP` vækkede til låseskærmen. Mine to tryk landede i en
fotofremviser og åbnede et billede af brugerens hund.

Intet blev skrevet — en fotofremviser læser kun — og jeg lukkede den med BACK. Telefonen
stod bagefter på hjemmeskærmen, oplåst, med nattilstand tilbage på `no`.

`run-ironlog`-skillen siger begge dele i forvejen: koordinater bliver forældede i det
øjeblik noget ændrer sig, og `KEYCODE_WAKEUP` afviser ikke en låseskærm. Resten af runden
bekræftede placeringen med en pixelprøve på logo-flisen før hvert tryk.

### Rettelserne

**LX16.** `minItemWidth` er nu `72.dp * fontScale`. To ændringer i én: multiplikatoren
bærer den op ad typeskalaen (AX21's middel), og grundtallet gik fra 64 til 72, fordi
`BCK 9/14` måler 59,3 dp ved 1,0× — under 5 dp luft — og `BCK 12/14` er ét tegn bredere
(≈66,7 dp) og ville klippe **uden at nogen rørte skriften**. Det ventede altså på at
ryg-volumen ramte to cifre.

Prisen er én synlig muskel færre ad gangen. Striben scrollede allerede.

**LX17.** Bredde og højde skalerer nu begge med `fontScale`, med
`coerceAtLeast(SecondaryActionHeight)` så et *nedskaleret* tema ikke krymper trykmålet
under 48 dp. Undervejs viste det sig at `72.dp` stod **to** steder — i cellens modifier og
i `itemWidthPx`, som centrerer den valgte dag. To stavemåder af ét tal; kun den ene ville
være blevet rettet. Nu `DateStripItemWidth`, læst begge steder.

Målt efter: **0** mørke pixels inden for 10 px af båndets underkant, mod 958 før.
`UPPER` og `TODAY` står helt ved 1,30×.

**LX18.** Tasterne har fået en 1 dp `SlateGray`-kant. En fyldfarve kan ikke løse det —
en lys tast på en lys pad når ikke 3:1 uden at padden bliver et skakbræt — og WCAG 1.4.11
beder om en **grænse**, ikke om en kontrastfyldning. Målt efter: kanten rendes som præcis
`#6B7280` mod container `#E8EEFD` (lyst) og `#1D2531` (mørkt) = **4,16:1** og **3,19:1**.

`DONE` har bevidst ingen kant: dens fyld er allerede 4,19:1, og et omrids på en fyldt
primary-knap læses som deaktiveret.

Tredje gang repoet griber `SlateGray` til præcis denne fejl — efter chip-rammen og
progress-badgen. Rammer også builderens numpad, som deler komponenten.

**Ikke rørt:** sætgitteret, som allerede holdt ved 1,30×.

---

# LX9 korrigeret — byttet kunne aldrig have virket

Fundet af den anden agent (`645dedf`, `3160426`), som målte mit bytte i stedet for at tro
på commit-beskeden. To ting var galt, og jeg havde kun set den ene.

**Præmissen var forkert.** `primaryContainer` og `secondaryContainer` bytter selv indbyrdes
vægt mellem de to schemes. Målt mod ciffertasten de læses ved siden af:

| | lyst | mørkt |
|---|---|---|
| `primaryContainer` | 1,11:1 | 1,40:1 |
| `secondaryContainer` | 6,87:1 | 1,10:1 |

Uanset hvilken rolle der får hvilket token, bliver rangordenen rigtig ét sted og forkert
det andet. LX9 var ikke udført forkert — antagelsen om at parret havde en fast retning var
forkert. Endnu et bytte kunne ikke løse det.

**Og byttet løftede NEXT over DONE.** I lyst tema målte `NEXT` 6,87:1 mod `DONE`s 4,70:1.
Jeg satte den næstvigtigste tast over den vigtigste. Det havde ingen af os navngivet.

**Rettelsen: degradér STEP i stedet for at forfremme NEXT.** `STEP` flytter til
`surfaceVariant` sammen med `BACKSPACE` — begge redigerer det tal der skrives, ingen af dem
er et bestemmelsessted. `NEXT` går tilbage til `primaryContainer`, `DONE` beholder
`primary`.

| | DONE | NEXT | STEP |
|---|---|---|---|
| Lyst | **4,70** | 1,11 | 1,00 |
| Mørkt | **4,39** | 1,40 | 1,07 |

Det holder, fordi rangordenen nu hviler på **kulør** i stedet for lyshed: `primaryContainer`
er blåtonet i begge schemes og `surfaceVariant` neutral i begge, mens deres lyshedsforhold
vender. Rangér efter den kanal der ikke vender.

Synlighed er ikke længere containerens opgave — LX18's kant bærer tastens grænse, så
containeren skal kun bære vægt. De to rettelser hænger sammen: uden kanten ville de små
fyldkontraster ovenfor være ubrugelige.

Verificeret på telefonen i begge temaer. Målte fyldfarver:
lyst `DIGIT #F0F4FE · STEP #F3F4F6 · NEXT #DBEAFE · DONE #2563EB`,
mørkt `DIGIT #1C212A · STEP #262626 · NEXT #1E3A5F · DONE #3B82F6`.

---

# Runde 5 — arkene

Samme dag, efter merge til main. Første runde i den største ulæste flade: de fire ark —
`QuickExercisePickerSheet` (439 linjer), `CopyHistoryBottomSheet` (274),
`MuscleTargetEditorSheet` (304), `ExerciseNotesSheet` (~315). Ingen kodeændringer;
fundene er til triage.

Kilder: `s1`–`s11`, `t1`–`t5` i scratchpad. Verifikation på telefon skete med billede før
hvert tryk efter to koordinat-uheld tidligere på dagen (se hændelser nederst).

### LX19 — pickerens valgte række mister sin afkrydsningsboks · VERIFICERET

`ExercisePickerRow`: den valgte rækkes baggrund er `primaryContainer`
(`QuickExercisePickerSheet.kt:342`), og den "afkrydsede" boks' fyld er **også**
`primaryContainer` (`:412`). Samme token mod samme token = 1,00:1 pr. konstruktion — i
begge temaer, da fejlen er strukturel og ikke en farveværdi.

På skærmen (`s3-row.png`): uvalgt række har en kantet firkant; valgt række har **intet
kvadrat** — kun et svævende flueben. Selektionsindikatoren skifter altså form i stedet
for tilstand.

### LX20 — copy-arket er det eneste lavendel-farvede ark på skærmen · VERIFICERET

`CopyHistoryBottomSheet.kt:63` sætter ingen `containerColor`. Målt på skærmen: arket
renderer `#F7F2FA` — M3's egen baseline med lilla toning — hvor picker, template-picker,
notes-arket og muskelmål-editoren alle eksplicit sætter `surface` (`#FFFFFF`).

Samme rodårsag som den anden agents dialog-fund (`ui-audit-2.md`, ingen
`surfaceContainer*`-tokens sat i skemaet), men ark-instansen kan rettes lokalt med én
linje uden at røre `Theme.kt`.

### LX21 — "Reset to default" nulstiller ikke til default · RETTET i 2. lag

> Afgørelse: **adfærden var den rigtige, ordene var forkerte.** En ægte reset-til-defaults
> ville tilbyde at destruere bevidst tilpassede baselines (regel 20: Quads gemt 10 mod
> default 14). Knappen hedder nu "Undo changes", dialogen "Undo changes? / All targets
> return to their last saved values." Verificeret på skærmen (`y6`, `y7`) inklusive
> UNDO-vejen: Chest 8 → 9 → UNDO → 8, arket lukker rent bagefter.

`MuscleTargetEditorSheet.kt:91-93`: knappen skriver `currentBaselines[muscle] ?:
getDefaultTarget(muscle)` — altså brugerens **gemte** værdier, ikke appens defaults.
Med brugerens egne data (CLAUDE.md regel 20): Quads gemt = 10, default = 14. Knappen
"Reset to default" giver 10.

Det knappen faktisk gør, er "fortryd mine ugemte ændringer" (`enabled = isDirty` passer
også til dét). Enten skal etiketten sige det, eller også skal handlingen ramme
`getDefaultTarget`. Dialogteksten ("reset all custom volume targets to their baseline
values") er tvetydig på præcis samme akse.

### LX22 — muskelmål-editoren smider ugemte ændringer væk uden at spørge

`MuscleTargetEditorSheet.kt:100`: `onDismissRequest = onDismiss`, direkte. Et scrim-tryk
eller swipe-ned med ti ændrede steppere kasserer alt, tavst.

Kontrasten står i samme fil-familie: `ExerciseNotesSheet` på **samme skærm** har en fuld
guard (`requestDismiss` → "Discard note?"-dialog, `:928-947`). Og det er dette ark
regel 21 handler om — "Save All appeared to work and did not". Et ark med den historik
bør ikke også kunne miste ændringer på et fejltryk på scrimmen.

### LX23 — BACK lukker ikke NOGET ark · VERIFICERET, diagnosen indsnævret i 2. lag

Åbn Copy from History, tryk BACK: arket står der stadig. Testet to gange med billede før
og efter (`t2`/`t3`). Scrim og X virker.

**2. lags undersøgelse gjorde fundet større og udelukkede tre forklaringer:**

1. *Ikke* LX2's `BackHandler` — deaktiveret på en tom fremtidsside.
2. *Ikke* manglende `enableOnBackInvokedCallback` i manifestet. Hypotesen blev testet:
   linjen blev tilføjet, bygget, installeret — arket ignorerede stadig BACK. Linjen er
   **fjernet igen**; en adfærdsændring hvis begrundelse er fordampet, skal ikke blive
   liggende. (LX2 blev regressionstestet under opt-in'en og holdt: numpad-BACK og
   kort-BACK virkede begge.)
3. *Ikke* et artefakt af injiceret `KEYCODE_BACK`. Enheden har 3-knaps navigation, og
   **den fysiske navbar-knap, ramt præcist på glyffen (956, 2350), lukker heller ikke
   arket** (`y2`→`y4`, headline-ink uændret 7670).

Og det er ikke kun copy-arket: **picker-arket deler fejlen** (testet med navbar-knappen).
M3 1.4.0's kilde er læst fra Gradle-cachen: arket ER en `ComponentDialog` med egen
back-dispatcher hvis `handleOnBackPressed` kalder `onDismissRequest` — mekanismen findes,
men eventet når den aldrig på denne enhed (MIUI). Videre jagt kræver en anden enhed
eller en M3-version-bisektion; begge er uden for denne omgang.

Praktisk konsekvens indtil da: alle ark forlades kun via scrim, X eller deres knapper.
LX22's veto beskytter de redigerende ark ad de veje.

### Rettet efter runden ("1. lag", ejerens ord)

| ID | Rettelse | Verificeret |
|---|---|---|
| LX19 | Valgt boks: solid `primary` + `onPrimary`-flueben (4,24:1 lyst / 3,13:1 mørkt mod rækken) | `u2-row`: synligt blåt kvadrat |
| LX20 | `containerColor = surface` | målt `#FFFFFF`, var `#F7F2FA` |
| LX22 | Discard-guard på muskelmål-editoren | dialog over levende ark; KEEP EDITING beholder værdien; DISCARD lukker uden at gemme |

**LX22 krævede to forsøg, og det andet fund er større end det første.** Guard-mønstret
fra notes-arket — `onDismissRequest = requestDismiss` — virker IKKE mod scrim/swipe:
M3's ark gemmer sig selv *før* den kalder `onDismissRequest`, så dialogen stod oven på et
ark der allerede var væk, og KEEP EDITING havde intet at beholde (set på telefonen; appen
stod derefter med editoren "åben" og usynlig indtil genstart). Den rigtige mekanisme er et
**veto i `confirmValueChange`**: returnér false på `Hidden` mens der er ugemte ændringer.

Det betyder at notes-arkets egen guard — som runden ovenfor kaldte forbilledet — havde
præcis samme hul på scrim-vejen. Begge ark har nu vetoet. Forbillede-påstanden var
halvt rigtig: guarden fandtes, men den dækkede kun de eksplicitte udgange (Cancel, X).

### Læst og fundet i orden

- `ExerciseNotesSheet` er arkenes forbillede for *strukturen*: kontekstuel CLEAR-tilstand
  (aldrig en blå "Save" der sletter), `imePadding`, footer til stede på begge faner.
  (Dens scrim-guard havde hullet beskrevet ovenfor — nu lukket.)
- LX3 genverificeret på en ikke-i-dag-side: topbaren siger "Wed, Aug 12" uden TODAY.
- Pickerens række-som-mål (56 dp, ét toggle pr. tryk) holder som beskrevet i kommentaren.

### Hændelser

1. Kl. 13:13 skiftede skærmen mellem min probe og mit tryk — brugeren redigerede selv
   Push Pull Legs i builderen. Trykket landede i deres live session (formentlig på en
   dagsrække; ufarligt, men ikke mit at vide). Arbejdet blev standset og brugeren
   underrettet med det samme. Lektie: proben skal tages **umiddelbart** før trykket, og
   en anden bruger af enheden kan aldrig udelukkes.
2. Et "Jump to Today"-tryk beregnet på den tomme side landede inde i copy-arket, som BACK
   ikke havde lukket (= LX23 opdaget). Udfoldede en række; ingen skrivning. Proben der
   "bekræftede" knappen matchede kun blæk-farve, ikke skærmens identitet — samme
   fejlklasse som kl. 13:13.

## Ændret i denne runde

- **Logo-flisen i topbaren** (`CompactIndustrialTopBar.kt`): "IL" står nu hvidt på en
  afrundet blå firkant (28 dp, 8 dp radius) i stedet for grå tekst uden baggrund.
  Flisen holder ÉN blå i begge temaer frem for at følge `colorScheme.primary`: hvidt på
  lys primary `#2563EB` måler 5,17:1, men på mørk primary `#3B82F6` kun **3,68:1**, og
  labelen er 11 sp — under 4,5:1-gulvet. Samme ræsonnement som chip-rammen i
  `ChipColors.kt`: én værdi, ikke et par pr. tema. Verificeret på telefonen.

---

## Runde 6 — PostSessionFlashScreen (sessionrapporten), 2026-08-11

Grundlag: to screenshots leveret af brugeren efter en ÆGTE afsluttet session
(Intensification Wk 2, session 4 af 5, mørkt tema) — første gang skærmen er set
med rigtige data frem for kode-læsning. Koden læst fra disk samme dag
(`WorkoutSessionComponents.kt` 1466–2517: skærmen, `KpiBlock`, `RpeStatusKpiBlock`,
`KgDeltaChip`, survey-dialogen). Ingen rettelser foretaget — fundene afventer triage.

### Fund

**LX24 — Volume-tilens annotationer smelter sammen til én falsk sætning.**
`deltaCaption` ("vs last same workout · +37%") og `footnote` ("all completed sets")
renderes i SAMME stil (bodyMedium, onSurfaceVariant, centreret) direkte oven på
hinanden, og på skærmen læses de som ét udsagn: "vs last same workout · +37% all
completed sets". Footnoten kvalificerer HOVEDTALLET (14.985 kg tæller alle
gennemførte sæt) — ikke deltaet — men står sidst, under delta-forklaringen. På
screenshotet ombrydes "· +37%" oven i købet til sin egen forældreløse linje midt i
"sætningen". Rettelse: flyt footnoten op til værdien eller giv de to linjer
forskellig stil/afstand.

**LX25 — Annotationerne er større end tile-overskriften.** KpiBlock-labelen
("Duration", "Volume") er labelMedium 12 sp mono; caption/footnote er bodyMedium
14 sp Inter (målt fra tokens — 14 > 12). Undertitlerne dominerer kortets egen
titel i squint. bodyMedium var et bevidst H2-#3-løft (min. 12 sp), så vejen ned er
ikke at skrumpe under 12 — men bodySmall (12 sp Inter, siden H4) fandtes ikke da
valget blev truffet og er nu den oplagte kandidat. Designvalg.

**LX26 — Duration-tilen er ~40 % tom.** `IntrinsicSize.Max` strækker den til
Volume-tilens fem indholdslinjer; Duration har tre. Kendt i koden (kommentaren ved
`deltaText` beskriver "half a card of nothing" og delta-chippen som modtræk), men
på ægte data er hullet stadig synligt. Kosmetisk; evt. `Arrangement.SpaceBetween`
i kolonnen, eller acceptér.

**LX27 — Periodization-kortet gentager scaffoldens header ordret.** Topbaren viser
permanent "UPPER/LOWER BENCH / Intensification · Wk 2"; kortet gentager begge
linjer, og chippen "Wk 2 · session 4 of 5" siger "Wk 2" for tredje gang på ét
skærmbillede. På en IKKE-sidste session er kortets eneste nye information
"session 4 of 5" — tre linjer plus et kort for én oplysning. På ugens sidste
session bærer kortet ADVANCE-knappen og betaler for sig. Forslag: uden
advance-handling reduceres kortet til statuschippen alene (eller programnavn +
blok udelades). Designvalg.

**LX28 — "92% exact" står uforklaret ved siden af −0.1.** To mål for
RPE-efterlevelse der er forskellige pr. konstruktion (gennemsnitlig afvigelse vs.
andel sæt præcis på mål) — kodens egen kommentar (linje 2511) indrømmer at skærmen
ikke siger det. "On plan / −0.1" efterfulgt af "92% exact" læses som en
selvmodsigelse: næsten på planen, men 8 % … hvad? Forslag: caption "of sets on
target" e.l. Designvalg.

### Målt og fundet i orden

- **Footnote på det grøn-tintede PR-kort** — kombinationen opstår kun når der ER en
  PR og var aldrig målt: onSurfaceVariant på SignalGreen@0.12-over-background
  måler **6,61:1** (mørk, `#9CA3AF` på `#102116`) / **7,71:1** (lys, `#374151` på
  `#D0E3DC`); onTint-labelen 9,63:1 / 5,33:1. Alle over 4,5:1 i begge temaer.
- **Minustegn**: RPE-afvigelsen bruger ægte "−" (`Formatters.kt:19`) — konsistent
  med kg-deltaerne.
- **Tal-konsistens på tværs af kort**: Block PRs-tilen siger 4; performance-kortet
  viser hero (Leg Press) + tre "Also above"-lifts = 4. Stemmer.
- **`effectiveDone`-rettelsen virker på ægte data**: chippen siger "session 4 of 5"
  umiddelbart efter afslutning, ikke "3 of 5".
- **Neutral (ikke rød) chip på −82,9 KG all-time** under "Block best is the fair
  comparison here." — som designet; ingen selvmodsigelse på skærmen.
- **Den nye knapkonvention i marken**: DONE (caps, fyldt) over for EXPORT CSV
  (caps, outline) — footeren læses med korrekt hierarki.

### Rettet (samme dag, ejerens ord: "Det skal alle da")

| ID | Rettelse |
|---|---|
| LX24 | Footnote ("all completed sets") flyttet op under værdien, FØR delta-chippen — den kvalificerer hovedtallet, ikke deltaet |
| LX25 | Caption/footnote/contextNote og RPE-tilens procentlinje: bodyMedium → bodySmall (12 sp Inter) — annotationen dominerer ikke længere tilens 12 sp-titel |
| LX26 | `fillMaxHeight` + to vægtede spacers i KpiBlock fordeler rækkens tvungne slack symmetrisk om værdiblokken; labels forbliver toplinjeret på tværs af søskende-tiles; en tile uden slack er upåvirket |
| LX27 | Programnavn + blok-tag fjernet fra Periodization-kortet (scaffoldens topbar viser begge permanent på samme skærm); kortet bærer nu kun det unikke: ADVANCE-knappen eller session-chippen. Død import (`formatPeriodizationTag`) fjernet — scaffolden er nu formatterens eneste forbruger |
| LX28 | "92% exact" → "92% of sets on plan" — populationen navngivet, ekko af statuslabelen "On plan" ovenover; maxLines 2 |

Verifikation: 470 tests + assembleDebug grønne. **Skærmen kan ikke nås på enheden
uden at afslutte en session på ejerens rigtige data**, så den visuelle bekræftelse
afventer næste ægte session — screenshotpar fra i dag (før) findes hos ejeren og
kan sammenlignes direkte når den kommer.

---

## LX29–LX30 — sæt-kortets knapper og talstørrelse (ejer-rapporteret, 2026-08-12)

### LX29. "+ ADD SET" og "− REMOVE SETS" stod i hver sin ende af kortet

`Arrangement.SpaceBetween` satte ADD SET mod kortets venstre kant og REMOVE SETS mod dets
højre — cirka 250 dp tomt kort mellem to kontroller der virker på **samme** liste af sæt.
Layoutet påstod at de var ubeslægtede, og øjet skulle krydse hele kortet for at finde den
anden.

**Rettet** til `spacedBy(24.dp)`. Nok afstand til at en tommel på vej mod den hyppige,
konstruktive knap ikke fanger den sjældne tilstands-skifter — den slip-sikkerhed den brede
opdeling formentlig var til for — men stadig én gruppe handlinger der hører til tabellen over
dem. Samme konklusion som PB5b nåede for byggerens dagsrække, hvor beskyttelsen kun lå på den
ene side.

Emfase-forskellen er urørt og bevidst: ADD SET er `primary`, REMOVE SETS er
`onSurfaceVariant`. Den hyppige handling bærer handlingsfarven, tilstands-skifteren gør ikke.

### LX30. Tallene var større end navnet på rækken

Målt fra tokens: værdierne (`IronLogCellValue`) var **20 sp** fed, øvelsesnavnet (`RowTitle`
= `bodyLarge`) er **16 sp** fed. Tallene vejede altså 25 % mere end den titel der identificerer
rækken — tre gange pr. række.

De 20 sp var ikke tilfældige: audit #2 hævede dem fra 16 sp med begrundelsen "≥20 sp på
armslængde under træthed og genskin". Begge hensyn er ægte, så dette var et ejer-valg, ikke en
fejl at rette.

**Ejerens afgørelse: 18 sp.** Stadig markant over `bodyLarge`, så gym-argumentet overlever, og
ikke længere tungere end navnet det står under.

Ingen kontrast-regression: 18 sp er fortsat under WCAG's 24 sp-grænse for "stor tekst", så
kravet på 4,5:1 gælder uændret, og `PlaceholderAlpha` (P29) er målt mod netop det krav.

### LX29b. Og formen var det egentlige problem

Ejeren, da flytningen var lavet: *"Du skulle ikke bare flytte knapperne … men ændre dem så de
følger appens tema/følelse"* og *"deres form lige nu er off"*. Korrekt — flytningen var halvt
arbejde.

De var rå `TextButton`s: appens **eneste knap-idiom uden container**. Under en tabel med
hårfin kant og en fyldt blå toggle stod to kontroller der kun bestod af en label og en ripple,
mens alt andet på skærmen har flade, kant og 8 dp hjørner.

Mønstret fandtes allerede: **hver eneste ark-footer i appen er en Row med to lige brede
knapper, 12 dp fra hinanden, hvor den konstruktive ligger i den stærkere tier.** Det er
præcis hvad det her er, så nu ser det sådan ud:

| Knap | Tier | Hvorfor |
|---|---|---|
| **Add Set** | Sekundær — tonal flade, primary-kant | Hyppig og konstruktiv; samme behandling som "Copy from History" på tom-tilstanden |
| **Remove Sets** | Tertiær — ren outline, neutral | Sjældent tilstands-skifte der ikke må konkurrere |

`weight(1f)` på begge frem for wrap-content: to labels af forskellig længde der sætter sig i
forskellige bredder var netop grunden til at LX29 måtte håndjustere 24 dp mellemrum. Lige
halvdele skal ikke justeres.

Fejlfarven på DONE-labelen er **bevaret, ikke redesignet** — den fortæller hvilken tilstand
kortet er i, og rækkernes egne ⊖ er allerede enige. Den er blot udtrykt som appen udtrykker
det samme i "Clear Note": tertiær med error-kant og error-indhold.

### LX31. SET-tallet var det mindste i sin egen række

`bodyMedium` (14 sp) **og** dæmpet til `onSurfaceVariant` — stille på to kanaler samtidig —
mens det svarer på det spørgsmål en løfter faktisk stiller midt i en session: hvilket sæt er
jeg på.

**Rettet til `bodyLarge` (16 sp).** Ikke 18: værdierne er 18 sp efter LX30, og indekset skal
blive et trin under de tal det navngiver. Farven er urørt af samme grund — et indeks er ikke
data. Hvis det stadig læses for stille, er næste håndtag netop den farve, ikke yderligere 2 sp.

**Ingen af de fire kan jeg verificere.** Sæt-rækken findes kun i en aktiv, ufuldført session, og
den kan ikke fremkaldes uden at oprette træningsdata. Begge er ført på ejerens liste.

### LX29c–d. Formen skulle ned i vægt, ikke bare have en form

Ejeren efter første forsøg: *"Ved ikke om knapperne nu vejer for meget i hierarkiet?"* og
derefter *"Det ser ikke meget bedre nu."* Begge gange korrekt, og de peger på to forskellige
overkorrektioner.

**LX29c — skalaen.** Første version brugte ark-footerens opskrift: to `weight(1f)`-knapper,
lige brede. I en ark-footer ER de to knapper begivenheden; i et øvelseskort er de hjælpere
under en tabel. To halvbrede slabs fyldte lige så meget som alle sætrækkerne tilsammen og var
kortets eneste containere. Rigtig tier, forkert skala → bredden gav efter, højden blev (48 dp
er tommelgulvet).

**LX29d — og selv da var det for meget, fordi de var lige tunge.** Add Set trykkes flere
gange pr. session; Remove Sets sjældent og aldrig to gange i træk. At give dem hver sin
container sagde at de var jævnbyrdige. Nu bærer **kun den hyppige en flade** — tonal med
primary-kant — og den sjældne er tekst. Det er M3's egen fyldt-plus-tekst-parring, og det er
også forklaringen på hvorfor den ALLERførste version var forkert af en anden grund: dér havde
*ingen* af dem en flade, og de var samtidig slynget ud til hver sin kant.

Tre forsøg, og de to første var mine egne overkorrektioner. Værd at skrive ned: "giv det
husets form" og "giv det husets *vægt*" er to forskellige opgaver, og den første uden den
anden flytter bare problemet.

### LX29e. Fjerde forsøg — og pointen var at knapper var det forkerte ordforråd

Ejeren, efter tredje forsøg: *"Hvad er det du laver med de knapper?"* Berettiget. Tre forsøg,
tre forskellige fejl, og de var alle sammen mine:

1. **Nøgne `TextButton`s slynget ud til hver sin kortkant.** Ingen form, og `SpaceBetween`
   benægtede at de virker på samme liste.
2. **To halvbrede tier-knapper** — ark-footerens opskrift. Rigtig familie, forkert skala: i en
   footer ER de to knapper begivenheden; her fyldte de lige så meget som de sætrækker de
   betjener.
3. **Én med container, én uden**, for at kode at Add er hyppig og Remove sjælden. Forsvarligt
   på papir; på skærmen læses det som en knap der ikke fik tegnet sin baggrund færdig.

Fejlen bag alle tre var at række ud efter **knap**-ordforrådet. Appens stille container er
**pillen** — `0/3`-badgen, datostribens tal, timerens interval-chip. En pille siger "lille
ting du kan trykke på" uden at gøre krav på en footers vægt.

**Rettet: to ens piller**, 36 dp, tynd `outlineVariant`-kant, ingen fyld. Frekvensforskellen
bæres af **farven** (Add i `primary`, Remove i `onSurfaceVariant`) — en kanal der ikke ændrer
silhuetten. Formen siger "de her er samme slags ting"; farven siger hvilken man plejer at
ville have.

Lektien, skrevet ned fordi den kostede fire forsøg: **"giv det husets form" betyder ikke
"giv det en knap".** Et hus har flere containere, og den rigtige er den hvis vægt matcher
opgaven — ikke den der er lettest at nå.

### LX29f. Rigtig form, forkert geometri

Ejeren, da pillerne var på plads: *"nu vil jeg gerne at du får de knapper placeret korrekt og
symmetrisk under rækkerne"*. Målt på et screenshot af den installerede build (2,75 px/dp):

| | venstre kant | højre kant | bredde |
|---|---|---|---|
| Tabellen, SET → ✓ | 17 dp | 361 dp | 344 dp |
| Pille-parret | 17 dp | 245 dp | 228 dp |
| `Add Set` | | | 105 dp |
| `Remove Sets` | | | 142 dp |

To fejl, ikke én:

1. **Venstrestillet.** `fillMaxWidth()` med `spacedBy(8.dp)` og ingen justering lagde parret i
   venstre kant med ~115 dp tomt kort til højre. Parret betjener HELE tabellen over sig; at
   hænge det i den ene kant pegede på SET-kolonnen.
2. **Ulige bredder.** To piller der er ens i form, højde, kant og fyld og forskellige i bredde
   ligner en fejl, ikke et hierarki. Frekvensforskellen bæres allerede af farven (LX29e) — den
   behøver ikke også bæres af silhuetten, og silhuetten er den kanal der bærer den dårligst.

**Rettet:** `Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)` og
`widthIn(min = SetActionPillMinWidth)` = 144 dp på begge, med centreret indhold. Parret måler
300 dp midt i kortets 344 dp, altså ~22 dp luft i hver side — centreret par, ikke udstrakt bar.

`widthIn(min)` og ikke `width`: ved store fontScale-værdier vokser den længste label forbi 144
dp og pillen følger med i stedet for at klippe teksten. Ved fontScale 1,3 bliver de to ulige
igen (~178 + 144 + 12 = 334 dp, stadig indenfor 344). Symmetrien er det der ryger, ikke
læsbarheden — samme prioritering som PB6 traf for builderens kolonner.

Minimum-bredden løser en tredje ting der ikke var rapporteret: `Remove Sets` bliver til det
kortere `Done` i slette-tilstand, og med wrap-bredde hoppede pillen i bredden midt i et
tilstandsskifte. 144 dp rummer begge, så den ligger stille.

**Ikke verificeret på skærm.** Bygget, testet og installeret; `installDebug` lukker appen, og
telefonen driver jeg ikke.

### LX32. Hviletimeren fyldte to rækker for et valg man træffer sjældent

De fem interval-chips (1:00 / 1:30 / 2:00 / 3:00 / 4:00) havde en **permanent fuldbredde-række
for sig selv** — på den skærm hvor lodret plads er knappest, til et valg der træffes sjældent
og derefter ligger fast.

**Rettet:** foldet ind i en dropdown forankret på den nuværende værdi. Baren er nu én række,
og den chip der før var én ud af fem viser i stedet den gældende default og åbner de andre.
Den valgte markeres med et flueben i menuen — chip-rækken viste valget med fyld, og en menu
har ikke fyld at vise det med.

**Og første version brød baren.** `TimerPresetChip` har `fillMaxSize()` indeni. I den gamle
række ankom hver chip med `weight(1f)` og havde altså altid en bredde, så det var harmløst.
Som menu-anker har den ingen bredde — den åd hele baren, og `−30`, `+30` og `Skip` blev
skubbet ud af skærmen. Rettet til `fillMaxHeight()` plus vandret polstring. En komponent der
kun nogensinde er blevet kaldt MED en bredde har aldrig fået testet hvad den gør uden.
