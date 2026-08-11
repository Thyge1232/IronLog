# UI-audit runde 2

Dato: 2026-08-10. To eksterne udkast behandlet: **sætgitteret** (#1, #4, #5, #6,
#7) og **farver & signalsystem** (#10, #12, #13, #14, #15). Begge holdt op mod
kode læst fra disk, mod pixels på screenshots fra den fysiske telefon, og mod
WCAG-tal regnet på de faktiske token-værdier.

Del 1 er sætgitteret; del 2 begynder ved "Farver & signalsystem" nedenfor.

Planen gav modtageren eksplicit afvisningsret mod begrundelse. Dette dokument er
den begrundelse. Acceptkriterierne er kontrakten; mekanismerne er valgt her.

## ID-numrene kolliderer med en tidligere runde

`#2`, `#4`, `#5` og `#6` er allerede brugt i kodekommentarer af en ældre
audit-runde, og de betyder noget andet dér: den gamle `#2` er den der
*oprettede* `IronLogCellValue`, den gamle `#4` er ripple på `IronLogRows`, den
gamle `#5` er RPE-chip-rækken, den gamle `#6` er fokus-isoleringen.

Denne rundes ID'er skrives derfor `UI2-#n` i koden. En bar `// #4` i
`WorkoutSessionComponents.kt` er tvetydig og skal læses som den gamle runde.

## Afgørelser

| ID | Afgørelse | Kort |
|---|---|---|
| #1 | **Implementeret** | Token'et havde nul forbrugere. Cellen kører nu 20sp. |
| #5 | **Implementeret, spec udvidet** | Vægtene var kun den halve fejl — se nedenfor. |
| #4 | **Implementeret** | Tre `indication = null` erstattet af ripple. |
| #7 | **Udskudt** | Verificeret som reel, men rammer DateStrip, ikke sætrækken. |
| #6 | **Afvist** | Compose gør det allerede. Erstattet af en verifikation. |

---

## #1 — celleværdien kører 20sp

`IronLogCellValue` stod i `Theme.kt` med en kommentar om at den erstattede
`bodyLarge` i sætcellen, og havde **nul forbrugere** i hele `app/src`.
`SwipeAdjustCell` renderede stadig `bodyLarge` (16sp) med `DataFontFamily`
klistret på som override — altså præcis den K13-overtrædelse token'et blev
skrevet for at undgå.

Målt på `docs/screenshots`-ækvivalent screenshot (enhedens egen 1080-bredde,
2,75 px/dp), med to uafhængige referencer i samme billede:

| Glyf | Cap-højde | Kendt størrelse | px/sp |
|---|---|---|---|
| `KG` (labelSmall) | 22 px | 11sp | 2,00 |
| `1` (bodyMedium) | 28 px | 14sp | 2,00 |
| **`100` (celleværdi)** | **41 px** | — | **→ 20,5sp** |

Begge referencer giver samme svar. AC1 opfyldt.

**AC2 (ingen regression i 56dp-rækken).** Kolonnen er linjeboks 24sp (66 px) +
2dp spacer (5,5 px) + understregning (målt 3 px) = 74,5 px = 27,1 dp, i en
indholdsboks på 56dp − 8dp lodret padding = 48 dp. 21 dp til overs.
Understregningen er intakt og teksten stadig lodret centreret.

**AC3 (placeholder skelnelig) — kun kode-verificeret.** Begge grene er
uændrede: `showPlaceholder` giver stadig `onSurface.copy(alpha = 0.3f)` og
`FontWeight.Normal`, mod fuld alfa og Bold for en rigtig værdi. Det eneste der
ændrede sig er størrelsen, som gælder begge tilstande.

Tilstanden kunne **ikke fremkaldes på telefonen**: `showPlaceholder` kræver
`currentValue == 0.0`, og appen forudfylder hvert planlagt sæt fra programmet —
alle fire Bench Press-sæt stod på 125/5/8 før noget var logget. Der er ikke
taget screenshot af den, og den er ikke verificeret visuelt.

## #5 — header og rækker deler nu én kolonne-spec

Planens diagnose (vægtene 0.12/0.30/0.22/0.22/0.14 mod 0.14/0.35/0.26/0.25) er
rigtig, men **det er kun den ene halvdel af fejlen**. Den anden er strukturel:

```
header:  [0.12][0.30][0.22][0.22][0.14]              <- normaliseret over FULD bredde
række:   [ Row(weight 1f): 0.14 |1dp| 0.35 |1dp| 0.26 |1dp| 0.25 ] |1dp| [56dp]
                           ^ normaliseret over (fuld - 56dp - 4x1dp)
```

Rækkens fire vægte ligger i en indre `Row(weight(1f))`; check-kolonnen og de
tre lodrette dividere ligger uden for den. Havde man bare kopieret tallene fra
rækken op i headeren, ville kolonnerne **stadig** ikke flugte. Headeren spejler
derfor nu strukturen linje for linje.

Vægte, divider-bredde og check-bredde er flyttet ud i `COL_WEIGHT_*`,
`ColumnDividerWidth` og `CheckColumnWidth` øverst i filen, så de to steder ikke
kan drive fra hinanden igen.

**AC1 + AC2 målt** på screenshot af Narrow Row CS (2 sæt), enhedens 1080-bredde:

| Kolonne | Header | Række 1 | Række 2 | Afvigelse |
|---|---|---|---|---|
| SET | 101,0 | 101,0 | 100,5 | 0,18 dp |
| KG | 306,0 | 306,0 | 306,0 | 0,00 dp |
| REPS | 562,0 | 561,0 | 561,0 | 0,36 dp |
| RPE | 774,5 | 775,0 | 775,0 | 0,18 dp |
| ✓ | 959,0 | 958,5 | 958,5 | 0,18 dp |

Kravet var ±1dp. Alle fem kolonner ligger under 0,4 dp, og check-kolonnen har nu
samme effektive bredde begge steder.

**AC3 (ingen clipping)** målt på en rigtig værdi fra loggen:

| Værdi | Glyf-bredde | KG-cellens bredde | Luft |
|---|---|---|---|
| `135` | 90 px | 290 px (105 dp) | 99 / 101 px |
| `112.5` | 156 px | 290 px | 66 / 68 px |

`112.5` er den bredeste værdi i brugerens log. Ved 31 px/tegn er der plads til
9 tegn i cellen. Ingen clipping.

## #4 — pressed-state på celler, toggle og delete

Tre steder havde `indication = null`: værdicellen, check-toggle'en og
delete-boksen. `IronLogRows.kt` gør det modsatte og har en kommentar om at en
tidligere audit netop observerede fraværet — inkonsistensen var altså allerede
dokumenteret i koden.

Mekanisme: `ripple(bounded = true)`.

- **Værdicelle:** ripplen ligger efter `.background(...)` i modifier-kæden, så
  den tegner *oven på* `isActive`-tinten i stedet for at konkurrere med den.
- **Check-toggle:** farven skifter med tilstanden. Den fokuserede toggle er
  skærmens eneste solide primary-flade, og en primary-ripple forsvinder i den —
  dér bruges `onPrimary`. AC4's krav om ikke at kollidere med den fyldte
  tilstand er løst i farven, ikke ved at undlade feedbacken.
- **Delete:** kun klikbar i delete-mode, så ripplen optræder kun der. Error-farvet.

Haptikken er urørt: `TextHandleMove` på toggle, `LongPress` på delete og
drag-start (AC3).

**Verificeret på enheden** med `input motionevent DOWN` → `screencap` →
`CANCEL`. CANCEL og ikke UP, så et tryk på check-toggle'en ikke kunne logge et
sæt i brugerens rigtige data. Trykket skal holdes ~200 ms før optagelsen: uden
pause fanger `screencap` framebufferet fra før ripplens første frame, hvilket
første forsøg gjorde og lignede at feedbacken manglede helt.

| Mål | Trykt | Utrykt | Delta |
|---|---|---|---|
| Værdicelle (KG) | #EAEAEC | #FFFFFF | 1,20:1 |
| Check-toggle | #E9EFFD | #FFFFFF | 1,15:1 |

Begge state-layers dækker hele deres target — cellen sin fulde kolonnebredde,
toggle'en sine 56 dp — så trykket viser også HVOR stort feltet er. AC1 opfyldt.
AC2's tre check-tilstande er ikke fotograferet hver for sig; kun idle er set.

## #7 — reel, men rammer et andet sted end planen antog

Ikke implementeret. Verificeret som et ægte problem, med den rettelse at
sætrækken — som planen bekymrede sig om — **ikke** er den udsatte:

| Komponent | Indhold ved 1,0× | Boks | 1,3× | 1,5× |
|---|---|---|---|---|
| `DateStripItem` | 16+16+10 = 42 dp | 48 dp | 54,6 ✗ | 63,0 ✗ |
| Sætrække efter #1 | 24+2+2 = 28 dp | 48 dp | 36,4 ✓ | 40,0 ✓ |
| `NumpadButton` | 28 dp, én linje | 56 dp | 36,4 ✓ | 42,0 ✓ |

`DateStripItem` presser tre tekstlinjer ned i en fast 48dp-boks med 6 dp luft.
Den klipper ved 1,3×. Sætrækken overlever 20sp ved 1,5× med 8 dp til overs, så
#1 gjorde den ikke farligere. Numpad'en er sikker lodret; risikoen dér er
**vandret** — `DONE`, `NEXT` og trin-labelen står i en 0.25f-bred kolonne uden
`maxLines` eller autosize.

## #6 — afvist: frameworket gør det allerede

Præmissen var "ingen håndtering af reduced-motion / animator-scale = 0". Det er
forkert. Fra afhængighedernes egne kilder (Compose 1.10.1, læst i Gradle-cachen):

- `ui-android/WindowRecomposer.android.kt:97-136` registrerer en `ContentObserver`
  på `Settings.Global.ANIMATOR_DURATION_SCALE` og eksponerer den som et
  `StateFlow`.
- Samme fil `:338-346` lægger den som en levende `MotionDurationScale` i
  recomposerens coroutine-kontekst.
- `animation-core/SuspendAnimation.kt:309,334` og `Transition.kt:347,1022` læser
  `coroutineContext.durationScale` og springer direkte til slutværdien når den
  er 0.

Det dækker `animateFloatAsState`, `AnimatedVisibility`, `AnimatedContent`,
`updateTransition` og `animateScrollToItem`. Alle appens animationer startes fra
`LaunchedEffect` eller `rememberCoroutineScope` — verificeret ved at søge efter
animationer i `viewModelScope` eller egne `CoroutineScope(...)`; der er ingen.
Begge arver recomposerens kontekst.

Android's "Fjern animationer" i tilgængelighedsindstillingerne skriver til samme
globale flag som udviklerindstillingernes animator-skala.

At bygge en CompositionLocal oven på det ville duplikere frameworket og
genindføre nøjagtig den risiko AC3 advarer om — at gate *synligheden* i stedet
for animationen.

**Verifikationen er kørt.** Med `animator_duration_scale`,
`transition_animation_scale` og `window_animation_scale` alle sat til 0 blev
numpad'en åbnet på log-skærmen: den kom frem øjeblikkeligt og fuldt tegnet —
`AnimatedVisibility` + `slideInVertically` sprang direkte til slutværdien.
Intet indhold var skjult eller låst (AC1 og AC3), og celletinten sad hvor den
skulle (AC2). Ingen kodeændring var nødvendig. Skalaerne er sat tilbage til 1.

## Hvad der stadig mangler

1. **#4 AC2** — kun check-toggle'ens idle-tilstand er fotograferet. Completed
   (grøn CheckCircle) og focused (fyldt primary) mangler; de kræver et logget
   sæt, altså en skrivning i brugerens rigtige data.
2. **#1 AC3** — placeholder-tilstanden er ikke set. Den kræver et sæt med
   vægt 0 og et target, hvilket appen ikke producerer af sig selv.
3. **#7** — udskudt, ikke afvist. DateStrip og numpad-kolonnens tekstbredde.
4. Planens §5.1: numpad og `RestTimerBar` kan overlappe når hvileuret kører
   samtidig med at numpad'en er åben. Ikke undersøgt, uden for de fem ID'er.

Sætgitteret er desuden målt i **mørkt tema** efter del 2's ændringer, som
CLAUDE.md kræver: SET 0,36 dp · KG 0,00 dp · REPS 0,18 dp · RPE 0,18 dp.
Kolonnerne flugter i begge temaer.

---

# Farver & signalsystem

Andet udkast, ID #10/#12/#13/#14/#15. Ingen kollision med del 1's numre.

## Den præmis der skulle tjekkes først

Udkastet regner gennemgående på hardkodede hex-værdier fra `DarkColorScheme` og
`LightColorScheme` (`#1E3A5F`, `#262626`, …). Det holder kun hvis dynamiske
farver er slået fra — ellers kommer rollerne fra brugerens tapet.

`IronLogTheme` har `dynamicColor: Boolean = false`, parameteren sættes ingen
steder, og `MainActivity` kalder `IronLogTheme { }` bart. Verificeret, ikke
antaget. **Alle tal nedenfor er derfor gyldige for det der faktisk sendes.**

## Afgørelser

| ID | Afgørelse | Kort |
|---|---|---|
| #13 | **Implementeret** | Fejlen var levende, ikke hypotetisk. |
| #15 | **Implementeret, omskaleret** | Begge temaer fejlede, ikke kun mørkt. |
| #14 | **Implementeret uden AC4** | Mørk rampe var under gulvet; klampen blev. |
| #12 | **Målt; kode-fix et andet sted** | Antagelsen var forkert, effekten uden betydning. |
| #10 | **Afvist** | Beskrevet som ad-hoc; er en dokumenteret API. |

---

## #13 — numpad-tasten kender sin rolle, ikke sin farve

Udkastet kalder `when (bgColor) { … }` en "identity-check på Color-objekter".
Det er en værdi-sammenligning — `Color` er en value class over en `ULong` — så
mekanismen er beskrevet forkert. Risikoen er til gengæld rigtig, og den var
allerede udløst:

`NumpadConfig.primaryColor` havde defaulten `Color.Unspecified`.
`WorkoutCalendarScreen` satte den til `colorScheme.primary`;
**`ProgramBuilderScreen` satte den aldrig.** Builderens DONE-tast blev derfor
tegnet som `Surface(color = Color.Unspecified)` og faldt igennem til
`else -> onSurface`. To skærme, samme komponent, ikke samme tast.

Erstattet af `NumpadKeyRole { DIGIT, BACKSPACE, STEP, NEXT, DONE }`, hvor
container og indhold altid hentes parvis. En rolle kan ikke næsten-matche.
`primaryColor` er fjernet fra `NumpadConfig`, så feltet ikke kan glemmes igen.

Målt tekstkontrast pr. rolle:

| Rolle | Light | Dark |
|---|---|---|
| DIGIT (`onSurface`/`surface`) | 17,74:1 | 15,81:1 |
| BACKSPACE (`onSurfaceVariant`/`surfaceVariant`) | 9,37:1 | 5,96:1 |
| STEP (`onSecondaryContainer`/`secondaryContainer`) | 7,56:1 | 14,68:1 |
| NEXT (`onPrimaryContainer`/`primaryContainer`) | 5,49:1 | 8,10:1 |
| DONE (`onPrimary`/`primary`) | 5,17:1 | 4,82:1 |

Alle fire *navngivne* par var i orden hele tiden — kontrastbekymringen i
udkastet var teoretisk. Det var den femte, unavngivne sag der fejlede.

## #15 — sekundærknappen fejlede i BEGGE temaer

Udkastet stiller det op som et dark-mode-problem og skriver som acceptkriterium
at "light mode forbliver visuelt uændret". Målt:

| | kant vs surface | label vs container |
|---|---|---|
| LIGHT | 1,63:1 | 4,84:1 |
| DARK | 1,70:1 | 4,21:1 |

Kravet er 3:1 for kanten (WCAG 1.4.11, non-text) og 4,5:1 for labelen.
**Light var den værste af de to på kanten.** CLAUDE.md kræver at kontrast-AC'er
verificeres i begge temaer netop af denne grund.

Labelen er `labelMedium` = 12sp med `FontWeight.Bold`. WCAG's lempelse for stor
tekst begynder ved 14pt fed, så 12sp fed får den ikke — 4,5:1 gælder, og darks
4,21:1 falder igennem.

`primary` kan ikke løses ved at ændre containeren: at hæve dens alfa gør
kontrasten *dårligere*, og #3B82F6 topper på 4,55:1 mod ren sort. Labelen skal
bruge `onPrimaryContainer` — det token fladen allerede er tonet med.

Efter (container-alfa uændret 0,35):

| | kant vs surface | label vs container |
|---|---|---|
| LIGHT | 3,10:1 | 6,27:1 |
| DARK | 3,11:1 | 10,89:1 |

Emfase-varianten overlever: fuld primary-kant giver 5,17:1 / 4,73:1 mod
defaultens 3,10:1 / 3,11:1, så "Activate" skiller sig stadig ud.

**Verificeret på enheden i mørkt tema**, målt på pixels i "Add Exercise":

| | målt |
|---|---|
| kant #2F64BA vs baggrund #0F0F0F | **3,33:1** |
| label #BFDBFE vs container #141E2B | **11,82:1** |

Kanten ligger over de beregnede 3,11:1 fordi knappen står på `background`
(#0F0F0F), ikke på `surface` (#1A1A1A) — beregningen var altså konservativ.
De øvrige kaldsteder er ikke enkeltvis fotograferet.

## #14 — heatmap-rampen var kun målt mod hvid

`heatColor()` lå privat nederst i `AnalyticsScreen.kt` med tre hardkodede
700-farver — altså præcis den dublet `volumeRampColor` blev flyttet til
`Theme.kt` for at fjerne, bare i et tredje eksemplar.

Kommentaren ved siden af farverne røbede fejlen: `~5,7:1 mod hvid`. Mod hvid.
Målt mod den mørke `surfaceVariant` (#262626) som fladerne faktisk ligger på:

| | rød ende | midt | grøn ende | dårligste stop |
|---|---|---|---|---|
| LIGHT | 5,88:1 | 4,47:1 | 4,56:1 | 4,47:1 |
| DARK (før) | **2,34:1** | 3,07:1 | 3,02:1 | **2,34:1** |
| DARK (efter) | 5,47:1 | 7,89:1 | 6,64:1 | **5,47:1** |

Den værste tilstand var den røde ende — altså "du har trænet næsten ingenting",
den besked der skal råbe højest. Dark bruger nu 400/500-niveau: `SignalRedDark`
og `SignalYellow` er eksisterende tokens; kun det grønne 500-trin (#22C55E) er
nyt. Light er uændret.

Nu `heatRampColor(intensity, emptyColor)` i `Theme.kt`, tema-bevidst.

**Verificeret på enheden i mørkt tema**, målt på bjælkernes fyld mod deres egen
ubrugte bane (#262626) i "Whole-Body Balance":

| Række | Fyld | Målt |
|---|---|---|
| Quads 4/9 | #ECAD29 | 7,62:1 |
| Back 4/14 | #F1994D | 6,78:1 |
| Hamstrings 2/9 | #F39157 | 6,48:1 |
| Glutes 0/7 | #262626 | 1,00:1 — tom, ved design |

Legendens swatches måler 6,80:1 og 8,16:1 mod kortfladen. Hele rampen ligger nu
over 3:1-gulvet; før lå den under det i den røde ende.

**AC4 afvist.** Udkastet vil have ">100 % håndteret konsistent" mellem barer og
heatmap. `MuscleHeatmapRow` klamper sin input med `coerceIn(0f, 1.0f)`, så
heatmappet *kan ikke* udtrykke over-target; `volumeRampColor` har
`> 1.3f -> SignalOrange`. At forene dem tilføjer en tilstand skærmen aldrig har
haft — en adfærdsændring, ikke en oprydning. Ejeren valgte at beholde klampen
2026-08-10. Begrundelsen står nu i `Theme.kt`, så de to ramper ikke bliver
"forenet" ved et uheld senere.

## #12 — antagelsen er forkert, men det er ligegyldigt

Udkastet beder om at verificere at Skips `tertiaryContainer` ikke er mere
fremtrædende end ±30's `primaryContainer`. Målt mod barens egen `surfaceVariant`:

| | primaryContainer (±30) | tertiaryContainer (Skip) |
|---|---|---|
| LIGHT | 1,11:1 | 1,13:1 |
| DARK | 1,32:1 | 1,47:1 |

Skip **er** marginalt den kraftigste — modsat hensigten i kommentaren. Men
1,47 mod 1,32 kan ikke ses. Farven lades stå, og tallene er skrevet ind i koden
så næste læser ikke måler det igen.

**Det udkastet ikke så:** `WorkoutCalendarScreen.kt` indeholdt en anden,
funktionelt identisk `CompactTimerButton` — privat, uden nogen kalder, og med
den *fyldigere* begrundelse i sin kommentar. Den er slettet og forklaringen
flyttet over i den levende i `IronLogScaffold.kt`. Det var den rigtige
SSOT-rettelse her; farven var det ikke.

## #10 — afvist

Udkastet kalder `contentColor`/`borderColor` på "Activate" en "ad-hoc
farve-override uden for SSOT" og vil erstatte dem med `emphasized: Boolean`.

De er ikke ad-hoc. `IronLogSecondaryButton` har haft dem som navngivne
parametre med defaults siden runde P-03, med begrundelsen i en kommentar over
signaturen, og kaldstedet har sin egen begrundelse skrevet ved siden af sig. En
boolean ville bevare adfærden og smide *hvorfor* væk — og AC1 ("ingen ad-hoc
override i det leverede materiale") ville være opfyldt ved en omdøbning, ikke
ved en forbedring.

Bivirkning af #15: kaldstedets `contentColor`-overstyring er nu identisk med
defaulten og derfor fjernet. Kun kanten er tilbage som emfase — hvilket gør
netop den skelnen skarpere end en boolean ville.

## Hvad der stadig mangler i del 2

1. **Builderens DONE-tast er ikke fotograferet.** Log-skærmens numpad er set med
   alle fem roller korrekt. Efter ændringen henter begge skærme farven fra
   `numpadKeyColors(DONE)`, som ikke har noget input pr. skærm — så ét billede
   beviser begge. Men builderens numpad blev ikke åbnet, fordi den har autosave,
   og et fejltryk dér ville ændre brugerens program.
2. **De øvrige ~9 `IronLogSecondaryButton`-kaldsteder** er ikke enkeltvis set i
   mørkt tema; kun "Add Exercise".

## Hændelse under verifikationen

Et tap tiltænkt Bench Press' chevron ramte sæt 1's check-toggle og loggede
sættet i brugerens rigtige log for i dag. Årsagen var at chevronens y-position
flytter sig med om DateStrip er scrollet ind: den lå på device-y 336, ikke 562
som i en tidligere skærmtilstand.

Fortrudt straks ved at trykke samme toggle igen. Verificeret på et nyt
screenshot: 0/4, alle fire cirkler tomme, hviletimeren væk, og headeren stadig
`Plan: 5 reps @ 8 / Last: 135×3 · 112.5×4` — altså blev der ikke skrevet nogen
progression. Tilstanden er identisk med før fejltrykket.

Læren er den samme som CLAUDE.md regel 21: koordinater aflæst i én skærmtilstand
gælder ikke i en anden. Læs positionen af det du sigter efter i det NYESTE
screenshot, ikke i det forrige.

---

# AI Coach Studio (og de komponenter Create Exercise deler med den)

ID #16. Ikke et eksternt udkast — brugeren bad om en vurdering af skærmen, så
fundene er mine egne, læst på telefonen og i koden 2026-08-10.

## Hovedfundet: to måder at udtrykke hierarki i den samme komponent

Begge skærme bruger `IndustrialSectionCard`. De brugte den modsat:

| | Create Exercise | AI Coach Studio (før) |
|---|---|---|
| Struktur | Ét kort pr. felt | Tre sektioner inde i ét kort |
| Sektionsnavn | Kortets titel | Blå `labelSmall` mono inde i kortet |
| Stil | `titleMedium` fed, `onSurfaceVariant` | 11sp mono, **`primary`** |

`Period` og `Trend Exercises` var korttitler. `Response Language`,
`Data Granularity` og `Include Metrics` var nøjagtig samme slags ting — et
navngivet felt med chips under — men så ud som en anden klasse indhold.

Og farven vendte hierarkiet om. Blå er skærmens handlingsfarve: 20 chips,
`Add exercise`, info-ikonet, Gemini-knappen. De blå labels var de eneste blå
ting man ikke kunne trykke på, og de var det mindst vigtige niveau i den mest
fremtrædende farve, mens korttitlen var grå.

**Det var ikke et kontrastproblem.** `primary` på hvid måler 5,17:1. Noteret
her, så det ikke senere "rettes" af tilgængelighedsgrunde.

Rettet ved at gøre de tre sektioner til egne kort, som på Create Exercise.
Målt efter: alle seks korttitler starter på x=91 px. Det ekstra
`padding(horizontal = 4.dp)` inde i `AdvancedOptionsContent`, som rykkede hele
kortets indhold 4dp længere ind end alle andre kort — inklusive dets egen
titel — er væk med den.

**Prisen: harmonikaen forsvandt.** `Advanced Options` var sammenklappelig og
lukket som default (`showAdvanced = false`), med en opsummering i headeren
(`EN | 5/5 metrics`) når den var lukket. Tre altid-synlige kort er længere at
scrolle igennem. Det er den bevidste pris for at have ét hierarki i stedet for
to; Create Exercise har heller ingen harmonika.

## Chippen ejer nu sin valgte tilstand

`IronLogFilterChip` havde en default på 18dp-fluebenet, men kaldstederne kunne
sende deres eget. Tre af fire på samme skærm gjorde det, uenigt:

| Kaldsted | Valgt label | Check-ikon |
|---|---|---|
| Period | Normal vægt | 18 dp (defaulten) |
| Response Language | **Fed** | 16 dp |
| Data Granularity | **Fed** | 16 dp |

`4 weeks` stod tynd ved siden af et fedt `Summary`. Vægten sættes nu via
`LocalTextStyle` inde i komponenten, så et kaldsted ikke skal huske den. Bold
vandt: den valgte chip skal kunne aflæses på afstand, og vægt er den ene kanal
der virker uafhængigt af farve (S10).

Rammer også Create Exercise — verificeret på enheden: `Chest` og `Barbell`
renderer valgt med fed og 18dp-flueben, som på AI-skærmen. Ingen regression.

## Hjælpetekst: én skriftfamilie

Period-hjælpeteksten var `bodyMedium` + `DataFontFamily`; granularity-teksten er
`bodyMedium` proportional. Samme rolle, samme placering under en chip-række,
~2 cm fra hinanden, ingen tabeldata i nogen af dem. Period er nu proportional.

## Den lodrette rytme

Info-knappen (`size(48.dp)`) stod før ved siden af en 11sp-label midt i
indholdet og tvang netop den ene af tre ens sektioner op i højden. Den sidder nu
i kortets `trailing`-slot, samme mønster som ⤢ på `Prompt Preview & Export`.

Målt afstand fra korttitel til første indhold:

| Kort | Før | Efter |
|---|---|---|
| Response Language | 27,3 dp | 28,0 dp |
| Data Granularity | 26,9 dp | 28,0 dp |
| Include Metrics | ~48 dp | 43,6 dp |
| Prompt Preview & Export | — | 39,3 dp |

Rytmen er **ikke** blevet ensartet, og det er værd at være præcis om: kort MED
en handling i headeren har ~40 dp luft, kort UDEN har 28 dp. Forskellen skyldes
at en 48dp `IconButton` gør header-rækken 48dp høj. Men den korrelerer nu med
noget synligt, i stedet for at ramme én af tre ellers identiske sektioner.

## "per ISO week" var forældet

`trends aggregated per ISO week` lovede noget andet end exporten laver —
opdelingen blev lagt om til rotationer tidligere samme dag. Teksten udledes nu
af state frem for at være en fast streng: `WeeklyVolumeData.label` er kun sat
når rotations-opdelingen faktisk blev brugt, så

```kotlin
uiState.weeklyVolumeSummary.values.any { it.label != null }
```

vælger mellem "per rotation" og "per calendar week". En fast streng ville
uundgåeligt være forkert i den ene af de to tilstande — exporten falder tilbage
til kalenderuger når en rotation ikke kan forankres. Verificeret på enheden:
skærmen skriver nu `per rotation`.

## Fund jeg IKKE rettede

**Trend-chipsene lyver om deres affordance.** `IronLogRemovableChip` viser både
et flueben (fordi `selected = true`) og et ✕, men hele chippens `onClick` er
`onRemove`. Fluebenet lover en tilstand der ikke findes, og ✕ lover et
trykfelt der er større end det ser ud. Ikke valgt til denne omgang.

**Chip-pitchen er 46 dp mod et 48 dp trykfelt.** `ChipMinHeight` er 38 dp,
mellemrummet 8 dp, og M3's `FilterChip` lægger selv
`minimumInteractiveComponentSize()` på. Lodret nabo-chips' trykfelter overlapper
altså 2 dp. Ikke i stykker — men det synlige og det trykbare er 10 dp uenige på
en skærm der næsten kun er chips. Hænger sammen med det åbne #2 (38dp-chips).

## LX9-byttet holder i lyst tema og vender om i mørkt

> **FORÆLDET — se "Gældende tal" nedenfor.** Alt i dette afsnit beskriver
> tilstanden mellem `bf1419f` og `445c79f`, hvor STEP og NEXT delte
> `primaryContainer`/`secondaryContainer` mellem sig. `445c79f` flyttede STEP
> til `surfaceVariant`, og `secondaryContainer` bruges ikke længere af
> numpad'en overhovedet. Afsnittet står tilbage fordi det er begrundelsen for
> hvorfor byttet ikke kunne virke — ikke fordi tallene stadig gælder.

Målt mod ciffertasten (`surface`), som er den flade de andre taster læses op
imod. LX9 byttede `STEP` og `NEXT`s containere for at gøre `+2.5`/`−2.5`
mindre dominerende end den tast der fører flowet videre.

| Tast | Token | Lyst | Mørkt |
|---|---|---|---|
| STEP **efter** | primaryContainer | **1,22:1** | **1,51:1** |
| STEP **før** | secondaryContainer | 7,56:1 | 1,19:1 |
| NEXT **efter** | secondaryContainer | **7,56:1** | **1,19:1** |
| NEXT **før** | primaryContainer | 1,22:1 | 1,51:1 |
| DONE | primary | 5,17:1 | 4,73:1 |
| BACKSPACE | surfaceVariant | 1,10:1 | 1,15:1 |

I lyst tema gør byttet præcis hvad commit-beskeden lover: STEP falder fra
7,56:1 til 1,22:1, NEXT overtager vægten. `secondaryContainer` er
`GraphiteLight` #4B5563 med **hvid** tekst, altså en mørk plade — den er
tungere end den blegblå `primaryContainer` #DBEAFE, modsat M3's normale
forhold mellem de to.

I mørkt tema vender det. STEP går fra 1,19:1 til **1,51:1** — altså *op* — og
NEXT ned til 1,19:1. Byttet bevarer tekst-på-container-kontrasten per rolle,
som commit-beskeden siger, men det bevarer ikke rangordenen mellem tasterne:
prominens følger containeren og byttes med den. Retningen er derfor
temaafhængig.

### Rettelse: min konklusion var forældet inden blækket tørrede

Afsnittet her sagde oprindeligt at omvendingen betød lidt i praksis, fordi
`NumpadButton` ingen kant tegnede og hverken STEP eller NEXT derfor var synlige
i mørkt tema. Den præmis var sand da den blev målt og var det ikke en time
senere: `2342a3f` (LX18) gav tasterne en 1dp `SlateGray` #6B7280-kant, målt til
4,16:1 lyst og 3,19:1 mørkt. Den anden agent fangede det; jeg havde ikke set
efter.

Kanten er den **samme** på DIGIT, BACKSPACE, STEP og NEXT — kun DONE har ingen,
fordi en kontur på et fyldt primary-felt læses som deaktiveret. Den gør hver
tast perceptibel som kontrol, hvilket er hvad 1.4.11 beder om. Men fire ens
kanter kan per konstruktion ikke sige hvilken tast der vejer mest. Rangordenen
bæres stadig af fyldet alene.

Omvendingen betyder derfor **mere** end jeg skrev, ikke mindre. Argumentet var
"man kan alligevel ikke se dem"; nu kan man se alle fire, og det eneste der
skiller STEP fra NEXT i mørkt tema er et fyld der peger den forkerte vej —
STEP 1,51:1 mod NEXT 1,19:1, altså STEP tungest, hvilket er nøjagtig det LX9
satte sig for at fjerne.

**Hvorfor et bytte aldrig kunne løse det.** De to tokens skifter indbyrdes vægt
mellem de to schemes. I lyst er `secondaryContainer` #4B5563 den tunge (7,56:1)
og `primaryContainer` #DBEAFE den lette (1,22:1); i mørkt er `primaryContainer`
#1E3A5F den tunge (1,51:1) og `secondaryContainer` #1F2937 den lette (1,19:1).
Uanset hvilken rolle der får hvilket token, bliver rangordenen rigtig i det ene
tema og forkert i det andet. Det skal løses ved at vælge et andet token til den
ene rolle, eller ved at sætte rangordenen per tema — ikke ved at bytte om på et
par der selv bytter om.

Selve numpad'en er den anden agents; jeg retter kun min egen påstand her.

### Gældende tal (efter 445c79f)

`445c79f` flyttede STEP til `surfaceVariant` — samme token som BACKSPACE — og
lod NEXT beholde `primaryContainer`. Verificeret på disken: `numpadKeyColors`
uddeler nu `surface`/`surfaceVariant`/`surfaceVariant`/`primaryContainer`/
`primary` til DIGIT/BACKSPACE/STEP/NEXT/DONE. Det løser problemet ovenfor ved
ikke længere at bruge et par der bytter retning mellem temaerne.

Målt af den anden agent **på telefonen i begge temaer**, altså på de pixels der
faktisk rammer øjet:

| Tast | Lyst | Mørkt |
|---|---|---|
| DONE | 4,70:1 | 4,39:1 |
| NEXT | 1,11:1 | 1,40:1 |
| STEP | 1,00:1 | 1,07:1 |

Rangordenen er nu den samme vej i begge temaer — DONE tungest, så NEXT, så
STEP — hvilket er det LX9 forsøgte at opnå og ikke kunne med det gamle par.

**Bemærk at disse tal er lavere end mine token-beregnede.** Jeg fik DONE til
5,17:1 lyst mod deres 4,70:1, og BACKSPACE/`surfaceVariant` til 1,10:1 mod
deres 1,00:1 for samme token. Forskellen går konsekvent samme vej, og den
sandsynlige årsag er `tonalElevation = 2.dp` på hver `NumpadButton`: M3 toner
en `Surface` hvis farve er `colorScheme.surface`, hvilket ciffertasten er.
Referencefladen jeg målte alt op imod er altså ikke #FFFFFF, men en let
primary-tonet udgave af den — tættere på de andre taster, og derfor et lavere
forhold hele vejen rundt. **Antaget, ikke verificeret** — mekanismen er ikke
bekræftet mod M3's kilde.

Konsekvensen er værd at holde fast i uanset årsag: **målt på tokens er ikke
målt.** Hvor et token går gennem `tonalElevation`, alpha eller et lag mere, er
pixelmålingen den rigtige, og token-tallet er systematisk optimistisk. STEP mod
ciffertasten er 1,00:1 — de to fyld er i praksis identiske, og det eneste der
skiller dem er `SlateGray`-kanten, som de begge har. STEP har altså ingen
fyld-båret vægt overhovedet. Om det er det rigtige for `+2.5`/`−2.5` er den
anden agents kald; tallet er her, så det er et valg og ikke et tilfælde.

Værd at bemærke i lyst tema: NEXT (7,56:1) er nu tungere end DONE (5,17:1).
Det er måske det rigtige på logskærmen, hvor NEXT bærer flowet — i builderen,
hvor DONE lukker numpad'en og NEXT blot flytter felt, er det mindre oplagt.
Ikke rettet: det er et designvalg på tværs af to skærme.

## Alle dialoger i appen er lavendel

Hverken `LightColorScheme` eller `DarkColorScheme` sætter nogen
`surfaceContainer*`-token, og ingen af de 8 `AlertDialog`-kaldsteder sætter
`containerColor`. M3 falder derfor tilbage på sin egen baseline-neutral, som
er lilla-tonet — synligt i `docs/screenshots/` på `BackoffSetsInfoDialog` mod
en app der ellers er blå og grafit. `ModalBottomSheet`-kaldene undgår det
netop ved at sætte `containerColor = colorScheme.surface` eksplicit.

Rammer `IronLogConfirmDialog`, `AiExportScreen`, `WorkoutSessionComponents`,
`ProgramBuilderScreen` og `TrainingProgramListScreen` på én gang. Fix er én
token i `Theme.kt`, men den rører også menuer og andre M3-flader, så den bør
tages som sin egen ændring med begge agenter enige — ikke midt i en anden.
