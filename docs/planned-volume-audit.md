# Planned Volume-arket — UX-audit

Grundlag: screenshot fra brugerens telefon 2026-08-11 kl. 12:45 (lyst tema) plus
kildelæsning af `PlannedVolumeSheet`, `PlannedVolumeRowView`, `VolumeBar` og
`volumeRampColor`. Billedet er taget FØR `9ae1f86`, så prosalinjen "Targets
scaled onto your rotation…" ser anderledes ud nu.

Mørkt tema er ikke set. Alt farveafhængigt herunder er regnet fra tokens i lyst.

## PV1. Farverampen koder ingenting man kan se

`VolumeBar` farves af `volumeRampColor(planned / target)`, som over 0,5
interpolerer `SignalYellow #EAB308` → `SignalGreen #16A34A`. Regnet for de ni
rækker på skærmen:

| Muskel | planned/target | bjælkefarve | status |
|---|---|---|---|
| Glutes | 5/7 = 0,714 | `#8FAC24` | **UNDER −29%** |
| Shoulders | 7/9 = 0,778 | `#74AA2D` | **UNDER −22%** |
| Calves | 5/6 = 0,833 | `#5DA834` | on target −17% |
| Core | 5/6 = 0,833 | `#5DA834` | on target −17% |
| Biceps | 6/7 = 0,857 | `#53A837` | on target −14% |
| Chest | 8/9 = 0,889 | `#45A73B` | on target −11% |
| Quads | 8/9 = 0,889 | `#45A73B` | on target −11% |
| Hamstrings | 8/9 = 0,889 | `#45A73B` | on target −11% |
| Back | 14/14 = 1,000 | `#16A34A` | on target ±0% |

Målt:

- **Hele rampens spænd**, fra den værste række til den perfekte:
  `#8FAC24` mod `#16A34A` = **1,27:1**.
- **De to rækker der straddler tolerancegrænsen** — Shoulders får et orange
  advarselsikon, Calves får et flueben: `#74AA2D` mod `#5DA834` = **1,06:1**.
- Tre af rækkerne (Chest, Quads, Hamstrings) er bitidentiske, og Calves/Core er
  det også.

Gul→grøn ved disse mætninger er en ramp med næsten konstant luminans. Den ene
skelnen skærmen findes for at vise — er denne muskel over eller under sin
tolerance — er den rampen er dårligst til. Ved deuteranopi er hele skalaen én
farve, og selv med normalt farvesyn er 1,06:1 ikke en forskel.

## PV2. Bjælken kan ikke aflæses mod sin egen bane

Fyldet mod banen (`surfaceVariant #F3F4F6`) måler **2,36:1**, under WCAG
1.4.11's 3:1 for ikke-tekst. Bjælkens *udstrækning* — det den er til for — er
altså svær at se uanset farve.

Målmarkøren klarer sig derimod: `onSurfaceVariant #374151` på den lyseste
bjælke er **3,97:1**. Den er 1,5dp bred på en 4dp høj bjælke, hvilket er lidt,
men den er der.

## PV3. Hver række siger sit forhold tre gange

`5 / 7` i billedteksten, `5` som stort tal til højre, og bjælken. Det store tal
er tælleren fra billedteksten sat i fed — ren gentagelse. Og billedteksten siger
selv forholdet to gange: "Under −29% · 5 / 7", hvor 5/7 *er* −29%.

Tre gentagelser, hvoraf de to (tallet og bjælken) fylder den højre tredjedel af
rækken.

## PV4. Skærmen bruger sin højde på det der ikke fejler noget

Sorteringen er `sortByDescending { abs(deltaPercent) }`, så de to afvigelser står
øverst — rigtigt. Derefter følger syv rækker der alle siger "On target", sorteret
efter et tal der ikke er skrevet nogen steder. For en læser ser rækkefølgen
Calves, Core, Biceps, Chest, Quads, Hamstrings tilfældig ud.

De to rækker der kræver handling udgør omkring en femtedel af listen.

## PV5. To scroll-flader i hinanden

Listen er en `LazyColumn` med `heightIn(max = 420.dp)` inde i et
`ModalBottomSheet`, som selv kan trækkes. Hvad en swipe rammer — arket eller
listen — afhænger af hvor fingeren er og hvor langt listen er scrollet. Det er
den slags der føles klodset uden at kunne peges ud.

## PV6. Mindre

- Underteksten brækker med "sets" alene på linje to: "Per program round · 5
  training days · 73" / "sets". ✕-knappen tager bredden. Tredje gang i dag samme
  forældreløse ord opstår af samme årsag.
- Muskelnavnet er `bodyLarge` halvfed — den største tekst i rækken, og den mindst
  informative del af den.
- Overskriften bruger to skrifter: "Per program round · …" i mono (`labelSmall`),
  sætningen under i proportional. Efter `9ae1f86` er den anden Inter; før var den
  M3's default-familie, altså en tredje skrift der ikke bruges andre steder.
- Arket gentager ikke forsidens "2 off". Man skal selv tælle advarslerne.

## Implementeringsplan

### Det der afgør rækkefølgen

`volumeRampColor` har **to** forbrugere, ikke én: min `VolumeBar` her, og
logskærmens `RotationVolumeBar` i `WorkoutCalendarComponents.kt:170` — den anden
agents fil, og den bjælke løfteren ser midt i en træning. En ændring af rampen
er derfor ikke lokal.

Men de to bjælker svarer ikke på samme spørgsmål:

- Logskærmens er **fremdrift mod et mål** — "BCK 9/14", du er på vej op. Et
  kontinuum er den rigtige kodning dér, og rampen gør sit arbejde.
- Denne er en **dom** — under, på, eller over tolerancen på ±20%. Det er tre
  diskrete tilstande, og et kontinuum kan per konstruktion ikke vise en grænse.

Så rampen skal ikke laves om; den skal bare ikke bruges her. Sømmen findes
allerede: `private fun volumeBarColor(progress: Float)` i
`ProgramBuilderScreen.kt:2540` er i dag en ren gennemstikning til
`volumeRampColor`. At give den en krop er en ændring i min egen fil med nul
rækkevidde udenfor.

Det er samme argument som kommentaren ved `Theme.kt:491` allerede fører for at
holde `heatColor` og `volumeRampColor` adskilt: to visninger med forskellige
krav skal ikke dele funktion, bare fordi tallet ligner.

**PV2 gælder derimod begge bjælker.** 2,36:1 mellem fyld og bane er under 3:1
uanset hvilken skærm bjælken står på. Den del skal videre til den anden agent,
også hvis jeg retter min egen.

### Pulje 1 — rækken

PV1, PV2 og PV3 rører alle `PlannedVolumeRowView` og `VolumeBar`. Samlet, ellers
åbnes samme funktion tre gange.

1. **PV1** — `volumeBarColor` får en krop: tre tilstande efter `VolumeRowStatus`,
   med samme farver som statuslinjen i rækken allerede bruger. Dermed holder de
   to kodninger op med at være uenige. `volumeRampColor` røres ikke.
2. **PV2** — bjælken hæves fra 4dp, eller banen får en kant. Skal måles efter,
   ikke skønnes: kravet er 3:1 mod `surfaceVariant`.
3. **PV3** — det store tal fjernes. Det er tælleren fra billedteksten sat i fed.
   Den frigivne bredde går til bjælken og lader billedteksten holde én linje.

*Lukkes af:* ét screenshot af arket, hvor mindst én UNDER-række og én
on target-række er synlige samtidig — de to skal nu kunne skelnes.

### Pulje 2 — listen

4. **PV4** — "on target"-rækkerne foldes til én linje med et antal, der kan
   foldes ud. **Designvalg**, ikke en rettelse: det skjuler information brugeren
   i dag kan se uden at trykke.
5. **PV5** — den indre `LazyColumn` med `heightIn(max = 420.dp)` erstattes, så
   arket kun har én scroll-flade.
6. **PV6** — "sets" der brækker, muskelnavnets vægt, og arket der ikke gentager
   forsidens "2 off".

### Pulje 3 — det fælles

7. **PV2 på logskærmen.** Samme 2,36:1. Deres fil, deres rettelse — jeg sender
   målingen.
8. Om logskærmens bjælke skal beholde rampen. Min konklusion er ja, af grunden
   ovenfor, men det er deres skærm at afgøre.

## Hvad jeg ville foreslå

1. **Lad bjælken kode tolerancen, ikke forholdet.** Tre tilstande — under, on
   target, over — med samme farver som statuslinjen allerede bruger. Så holder de
   to kodninger op med at være uenige, og forskellen bliver synlig i stedet for
   1,06:1.
2. **Drop det store tal.** Det er tælleren fra billedteksten. Den frigivne bredde
   lader billedteksten holde én linje og bjælken blive højere.
3. **Fold "on target" sammen** til én linje med et antal, der kan foldes ud.
   Skærmen handler om afvigelser.
4. Hæv bjælken fra 4dp, så udstrækningen kan ses, eller giv banen en kant —
   2,36:1 er under kravet uanset hvilken farve fyldet har.

Punkt 1 og 3 er designvalg, ikke rettelser. Punkt 2 og 4 følger af målingerne.

## Pulje 1 — resultat

Verificeret på brugerens screenshots kl. 14:07, lyst tema. Brun mod blå er ikke
til at tage fejl af; det store tal er væk; bjælkerne kan aflæses.

Målt efter, mod banen (`surfaceVariant`), krav 3:1:

| Tilstand | Lyst | Mørkt |
|---|---|---|
| On target (`primary`) | 4,70:1 | 4,11:1 |
| Under/Over (`WARNING.onTint`) | 6,44:1 | 9,07:1 |
| Not trained (`onSurfaceVariant`) | 9,37:1 | 5,96:1 |

Alle seks over kravet, mod 2,36:1 før. Det er **farverne** der løftede det — de
8dp er så målmarkøren har noget at sidde i. Højde ændrer ikke et kontrastforhold.

De to tilstande mod hinanden måler 1,37:1 lyst og 2,20:1 mørkt mod 1,06:1 før.
Tallet underdriver ændringen: kontrastforhold måler kun luminans, og før stod
gulgrøn mod gulgrøn — samme kulør. Nu står blå mod ravgul, som er det par der
overlever alle almindelige former for farveblindhed, hvor grøn mod gul netop
ikke gør. Bjælken er desuden ikke enekodning: rækken har advarselstrekant mod
flueben og teksten ved siden af.

## PV4 er bortfaldet

Forudsigelsen holdt. Med to farver frem for en ramp står de syv on target-rækker
som én visuel gruppe og de to afvigelser som en anden, uden at noget er skjult.
Sammenfoldningen ville have kostet information for at løse et problem farven
allerede løste. **Ikke implementeret, og skal ikke være det.**

## PV5 var forkert diagnosticeret — men der ER noget

Påstanden var "to scroll-flader i hinanden". Den ydre `Column` scroller ikke,
så det holdt ikke.

Det screenshottet faktisk viser, er at den indre `LazyColumn`s overkant klipper
"Shoulders" vandret midt i bogstaverne, under en statisk "Rotation length"-blok
uden nogen adskillelse imellem. Samme form som sticky-header-problemet på
builderens liste: indholdet glider under noget, men kanten læses ikke som en
kant. En skygge eller en linje under hovedblokken løser det; ingen omlægning af
scroll-strukturen er nødvendig.

Åben. Tredje gang i dag at jeg har haft ret i symptomet og forkert i mekanismen.

---

# Åbent fund: kommandocentrets skillelinjer er usynlige

Hører ikke til Planned Volume-arket — noteret her fordi det blev fundet under
samme gennemgang, på builderens forside i **mørkt tema** (brugerens screenshot
2026-08-11 kl. 14:14, det første kig på det kort i mørkt).

De fem `HorizontalDivider(thickness = 0.5.dp, color = outlineVariant)` der
adskiller rækkerne i `IndustrialSectionCard` på builderens forside måler mod
kortets flade:

| Tema | Farve | Mod flade | Kontrast |
|---|---|---|---|
| Mørkt | `GraphiteDark #1F2937` | `surface #1A1A1A` | **1,19:1** |
| Lyst | `LightGray #D1D5DB @0,5` → `#E8EAED` | `#FFFFFF` | **1,21:1** |

Under enhver tærskel i **begge** temaer. Det er forklaringen på at kortet læses
som én flade frem for fem adskilte rækker — periodisering, auto-sync, rotation,
weekly targets og planned volume.

**Tredje forekomst af samme fejl i denne kodebase**, og svaret er allerede fundet
og målt af den anden agent i `bf1419f` (LX4/LX5): badge-omridset målte 1,15:1
lyst / 1,03:1 mørkt, gridets kolonnelinjer 1,12:1 / 1,04:1, og begge blev løst
med `SlateGray #6B7280`, som måler **4,39:1 lyst og 3,13:1 mørkt** mod de samme
flader. LX18 greb til den samme farve en fjerde gang for numpad-tasternes kant.

Rettelsen skal altså ikke opfindes, kun anvendes. Værd at overveje samtidig: når
fire steder i træk har brug for den samme farve til den samme slags kant, er det
et argument for at `outlineVariant` er sat forkert i temaet frem for at et fjerde
kaldsted skal huske at omgå den.

## Rettet 2026-08-11 — i tokenet, ikke på kaldstederne

`outlineVariant` er nu `DividerHairline` = `SlateGray @0,65` i **begge** schemes.

| | Før | Efter |
|---|---|---|
| Lyst mod `surface #FFFFFF` | 1,21:1 | **2,53:1** (`#9FA3AC`) |
| Mørkt mod `surface #1A1A1A` | 1,19:1 | **2,26:1** (`#4F535C`) |

Fuld `SlateGray` blev målt og valgt fra: 4,83:1 lyst / 3,60:1 mørkt læses som en
*streg*, ikke en adskiller. Det er rigtigt for en tastekant man skal kunne se for
at betjene kontrollen — for øde rækker i et kort er baren "synlig som
adskillelse". Bevidst under 3:1: 1.4.11 handler om grænser man har brug for for
at *identificere* en kontrol, og disse rækker identificerer sig selv med ikon,
etiket og chevron.

**Fundet var to fejl, ikke én.** Tykkelsen var `0.5.dp`, som ved 2,75 px/dp er
1,4 px — altså sub-pixel, antialiaset til en blanding af streg og baggrund, og
derfor svagere renderet end nogen token-beregning viser. Præcis samme fælde som
numpad'ens `tonalElevation`. De fire linjer i kommandocentret og PV5's nye linje
tegnes nu ved 1dp.

### Verificeret renderet, begge temaer

Målt på brugerens screenshots kl. 14:55, på de fire linjer i kommandocentret.
Fundet ved at søge rækker med standardafvigelse < 1,5 hen over kortets bredde —
en skillelinje er ensfarvet på tværs, tekst er det ikke:

| Tema | Før (målt) | Efter (målt) | Beregnet |
|---|---|---|---|
| Lyst | `#E9EAEC` 1,20:1 | `#A0A3A8` **2,53:1** | 2,53:1 |
| Mørkt | `#242831` 1,18:1 | `#505358` **2,25:1** | 2,26:1 |

Renderet og beregnet er enige på to decimaler. Det er værd at notere ved siden af
numpad-fundet, hvor de var uenige hele vejen rundt: dér lå der en
`tonalElevation` mellem token og pixel, her ligger der intet. Token-tallet er
ikke systematisk optimistisk — det er optimistisk **når der er et lag mere**.

Linjernes y-værdier flyttede sig samtidig fra 557/690/823/956 til
557/692/827/962. Afstanden gik fra 133 til 135 px, hvilket er de fire halve dp
der blev til hele. Det er den uafhængige bekræftelse på at tykkelsen også landede
— farven alene kunne ikke have flyttet en række.

**Halvt gjort, med vilje:** ni andre `0.5.dp`-skillelinjer står tilbage i seks
filer (`AnalyticsScreen` ×2, `AiExportScreen` ×2, `IronLogRows` ×2,
`ExerciseLibraryScreen`, `CompactIndustrialTopBar`, `WorkoutCalendarComponents`).
Token-ændringen fordobler dem alle; kun tykkelsen mangler. De blev ikke rørt
fordi jeg ikke kan verificere seks skærme jeg ikke har billeder af, og fordi den
sidste er den anden agents fil.

## PV5 og PV6 — rettet

- **PV5** — én `HorizontalDivider` mellem den statiske blok og listen. Den
  oprindelige diagnose ("to scroll-flader i hinanden") var forkert; den ydre
  `Column` scroller ikke. Symptomet — muskelnavnet skåret vandret over af en kant
  der ikke læses som en kant — var ægte, og én linje er hele rettelsen.
- **PV6a** — undertitlen er flyttet **under** titelrækken i stedet for ved siden
  af ✕. Den delte før bredde med en 48dp-knap og brækkede med "sets" alene på
  linje to.

  **Første forsøg virkede ikke, og det stod på brugerens screenshot.** Samme
  redigering flyttede linjen ned *og* tilføjede `· 2 off` til den. Den ekstra
  tekst kostede mere bredde end flytningen vandt, så den brækkede stadig — nu med
  "off" alene på linje to i stedet for "sets". To ændringer i ét trin, hvor den
  anden ophævede den første. Nøjagtig det mønster der står under pulje 3's "to
  fejl jeg selv indførte".

  Det der kom ud, var `5 training days`: det står ordret to rækker længere nede
  som "8 days (5 training + 3 rest)", så linjen brugte sin knappeste ressource på
  at gentage sin egen nabo. Nu `"Per program round · 73 sets · 2 off"`, verificeret
  på én linje kl. 14:55.

## Lavendel-dialogerne — rettet i samme ombæring

Hører sammen med skillelinjerne: begge var tokens `Theme.kt` aldrig satte, og
begge blev derfor M3's egen baseline. `DialogTokens.ContainerColor` er
`ColorSchemeKeyTokens.SurfaceContainerHigh` — læst i M3 1.4.0's kilde i
Gradle-cachen, ikke antaget. Ingen af de otte `AlertDialog`-kaldsteder sætter
`containerColor`, så alle arvede den lilla tone på én gang.

Alle fem `surfaceContainer*` er nu sat i begge schemes. Målt på "Back-off
sets"-dialogen kl. 14:55:

| Tema | Målt | Sat til | M3's baseline |
|---|---|---|---|
| Lyst | `#EDEEF2` | `#ECEEF1` | `#ECE6F0` |
| Mørkt | `#262626` | `#262626` | `#2B2930` |

Her er **kulør og ikke lysstyrke** beviset: de to lyse værdier ligger inden for
en hårsbredde i luminans, så et kontrastforhold ville ikke kunne skelne dem. I
den målte er G(238) > R(237) — kølig grå. Lavendel har R > G og et magenta-stik.
I den mørke er R = G = B præcis, mod baselinens blå-violette `#2B2930`.

Værd at holde fast i: en fejl der udelukkende sidder i kulør kan ikke fanges af
det værktøj resten af denne audit er skrevet med.
- **PV6b** — muskelnavnet fra `bodyLarge` til `bodyMedium`. Det var rækkens
  største tekst og dens mindst informative del.
- **PV6c** — arket viser nu `summary.teaser`, altså **nøjagtig den streng
  forsiden viser** ("63 sets · 2 off"), frem for et andet tal regnet her. To
  uafhængige optællinger af én ting er hvordan de ender uenige.

## Pulje 3 — lukket af den anden agent

`28dd70a` gav rampen 700-niveau-stop i lyst tema. Værste punkt på hele
kontinuummet er nu 4,47:1 mod 1,74:1 før, målt hen over interpolationen frem for
ved stoppene. De forkastede min foreslåede bane-rettelse med en måling: 3:1 mod
gul-500 kræver en bane mindst så mørk som `#4B5563`, altså en næsten-grafit
stribe hen over en lys skærm, betalt på hver eneste bjælke.
