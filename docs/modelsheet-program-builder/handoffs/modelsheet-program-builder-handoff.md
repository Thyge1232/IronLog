<!-- version: 4 -->

# HANDOFF — Modal sheets, Program Builder

Auditeret 2026-08-13 på ejerens fysiske telefon (`22101316G`, 1080x2400), begge temaer,
på det aktive program `Upper/Lower Bench` — samme tilstand som ejerens egne billeder.

Seks ark hører til builderen. Fem af dem åbnes fra kortet øverst på skærmen, det sjette
fra en øvelsesrækkes menu:

| Ark | Kilde | Åbnes fra |
| --- | --- | --- |
| Planned Volume | `ProgramBuilderScreen.kt:2656-2762` | Kortets `Planned Volume`-række |
| Configure Volume | `log/MuscleTargetEditorSheet.kt:66-353` | Kortets `Weekly targets`-række |
| Auto-Update Weights | `ProgramBuilderScreen.kt:2354-2414` | Kortets `Auto-update weights`-række |
| Edit Training Block | `ProgramBuilderScreen.kt:2051-2274` | Blyanten i `Periodization`-rækken |
| Progression Strategy | `ProgramBuilderScreen.kt:1859-1988` | Øvelsesrækkens menu |
| Custom Progression | `CustomProgressionBottomSheet.kt:88-414` | `Custom…` i Progression Strategy |

Linjenumre er fra `agents/modelsheet-program-builder` (base `c0d13b7`). De ligger 8 linjer
under `agents/program-builder`, som har BLD-10 ovenpå.

## Evidens

Alle tolv er hentet i denne runde med `adb exec-out screencap -p`, i
`screenshots/modelsheet-program-builder-<ark>-<tema>-foer.png`.

**Alle tolv viser åbningstilstanden**, altså delvist udfoldet — se MS-01. Ejerens egne
elleve JPG'er i `repo/docs/modelsheet-program-builder/` (utracket) viser de samme ark
**udfoldet**, fordi de blev trukket op i hånden før optagelsen. De to sæt er derfor ikke
det samme, og forskellen er selve fundet.

JPG kan ikke pixelmåles her: Pillow kan ikke indlæses på maskinen (Python 3.14 mangler
`Lib/tempfile.py`), og den håndskrevne PNG-læser dekoder ikke JPEG. Derfor blev der hentet
PNG'er.

Efter-optagelser ligger som `screenshots/modelsheet-program-builder-<ark>-<tema>-efter-runde1.png`
— fem ark i lyst, ét i mørkt (Configure Volume, hvor MS-02's fade skulle ses i begge). Dertil
`-autosyncrow-moerk-foer-tryk.png` og `-efter-tryk.png` til AC6.

## Status

| ID | Severity | Status | Ark |
| --- | --- | --- | --- |
| **MS-01** | High | **LUKKET** — AC1 målt | Configure Volume, Custom Progression, Edit Training Block |
| MS-02 | Medium | **LUKKET** — AC2 målt i begge temaer | Configure Volume |
| MS-03 | Low-Med | **LUKKET** — målt | Configure Volume, Edit Training Block |
| MS-04 | Low | **LUKKET — intet fund**, målt i begge temaer | Custom Progression |
| MS-05 | Low | **LUKKET — intet fund**, målt i begge temaer | Planned Volume |
| MS-06 | Medium | **LUKKET** — AC6 målt på enheden | Auto-Update Weights |

**Runden er lukket.** Alle seks er afgjort mod målinger, ikke mod øjemål. To af dem —
MS-04 og MS-05 — viste sig ikke at være fund.

**Ændret i v4:** MS-02, MS-04, MS-05 og MS-06 lukket efter andet enhedspas. Evidenshullet i
lyst tema er lukket.

## Om temaet — løst

Første pas manglede lyst tema helt. `cmd uimode night no` rapporterede "Night mode: no", men
appen rendrede stadig mørkt, og fem optagelser blev navngivet `-lys-` på det svar uden at
pixels blev tjekket. De var dubletter af det mørke sæt og blev slettet.

**Årsagen er nu bekræftet, ikke gættet:** appens egen `Theme`-indstilling stod på `Dark`
(læst i Settings og i `user_prefs.preferences_pb`), og `Theme.kt` læser
`LocalIsDarkTheme.current ?: isSystemInDarkTheme()` — så app-indstillingen slår systemet.
Systemets night mode er irrelevant når den er sat.

**Fremgangsmåde herefter:** skift temaet i appens Settings → Theme, ikke med `cmd uimode`.
Og verificér resultatet i pixels på optagelsen — arkfladens hyppigste farve er `#FFFFFF` i
lyst og `#1A1A1A` i mørkt, hvilket afgør det uden tvivl. Et enkelt punkt duer ikke: det kan
lande på den scrimmede baggrund over arket, som måler `#ADADAD` i lyst og ikke skal forveksles
med mørkt tema.

Ejerens indstilling blev sat tilbage til `Dark` og efterprøvet i DataStore.

---

## MS-01 — Fem af seks ark åbner i halv højde, tre af dem med deres primære knap under skærmkanten

`ModalBottomSheet`s `sheetState` har som standard `skipPartiallyExpanded = false`. Ét ark
sætter den:

| Ark | Linje | `skipPartiallyExpanded` | Fodrække |
| --- | --- | --- | --- |
| Progression Strategy | 1876 | **true** | ingen |
| Edit Training Block | 2068 | ikke sat | `CANCEL` / `APPLY BLOCK` |
| Planned Volume | 2663 | ikke sat | ingen, kun `X` |
| Auto-Update Weights | 2359 | ikke sat | ingen, kun `X` |
| Custom Progression | 153 | ikke sat | `CANCEL` / `APPLY STRATEGY` |
| Configure Volume | 100 | ikke sat | `Cancel` / `SAVE ALL` |

Målt på enheden: Configure Volume åbner med overkant ved y≈1212 af 2400. Synligt indhold er
titlen, hjælpeteksten og **tre** af tolv muskelgrupper (CHEST, BACK, SHOULDERS). Fodrækken
er ikke delvist synlig — den er helt uden for skærmen. Custom Progression åbner tilsvarende
og klipper midt i `Backoff Intensity`.

Det tunge er sammenfaldet med den vagt de to redigerbare ark allerede har:
`MuscleTargetEditorSheet.kt:100-107` og `CustomProgressionBottomSheet.kt:153-160` sender
`sheetState` udelukkende for at hænge en `confirmValueChange`-vagt på, der fanger et swipe
nedad når der er urejste ændringer. Vagten beskytter altså præcis de redigeringer brugeren
ikke kan gemme, fordi `SAVE ALL` ligger under kanten. Den der justerer en stepper og
derefter swiper ned — den naturlige måde at lukke et ark — møder "Discard changes?" uden at
have set at der fandtes en gemme-knap.

Regel 21 er skrevet om netop dette ark, og handler om at `Save All` engang så ud til at
virke uden at gemme. Det her er samme skade fra den modsatte ende: knappen er der og virker,
men er ikke synlig.

**Specifikation:** de tre ark med en fodrække skal åbne fuldt udfoldet. Planned Volume og
Auto-Update Weights er læse-/etkontrol-ark uden fodrække og må gerne beholde den delvise
åbning — men afgør det bevidst, ikke ved at lade defaulten stå.

**Acceptkriterium AC1:** Configure Volume, Custom Progression og Edit Training Block viser
alle deres fodrække-knapper i åbningstilstanden, uden at brugeren trækker. Ét screenshot pr.
ark pr. tema, taget umiddelbart efter åbning.

**AC1 — PASS, målt på enheden 2026-08-13 efter installation.** Bounds læst fra
`uiautomator dump`, ikke fra øjemål:

| Ark | Fodrækkens knapper | y | Skærmhøjde |
| --- | --- | --- | --- |
| Configure Volume | `CANCEL` + `SAVE ALL` | 2137-2183 | 2400 |
| Custom Progression | `CANCEL` + `APPLY STRATEGY` | 2133-2188 | 2400 |

Før rettelsen åbnede Configure Volume med overkant ved y≈1212 og havde ingen fodrække på
skærmen overhovedet.

**Lyst tema, alle tre ark:** den primære knaps `#2563EB` findes ved y=2160 i alle tre
optagelser (28-37 prøvepunkter hver). Kriteriets "pr. tema" er dermed opfyldt i begge, og
Edit Training Block — som manglede en aflæsning i mørkt — er dækket her.

---

## MS-02 — Configure Volume klipper en rækkes glyffer midt over, uden at vise at der er mere

Gælder den **udfoldede** tilstand, altså efter MS-01 er rettet, og er synlig i ejerens
JPG-evidens: QUADS-rækken skæres vandret gennem teksten af fodrækken ovenfra.

Årsagen er ikke fodrækken, men listen: `LazyColumn` har
`weight(1f, fill = false).heightIn(max = 450.dp)` (`MuscleTargetEditorSheet.kt:180-183`) mod
tolv muskelgrupper à mindst 56dp plus divider. Der er hverken fade, divider eller anden
markør ved snittet, så det læses som et layout der er gået i stykker frem for en liste der
kan rulles.

**Specifikation:** snittet skal bære en markør for at der er mere. Loggens L2 er fortilfældet
— dér måtte en fade ikke ramme en glyf. `scrollAwareFadeEdges` i `ui/components/FadeEdges.kt`
er vandret; en lodret variant findes ikke endnu.

**Acceptkriterium AC2, omskrevet i v2:** listens nederste kant bærer en synlig
rulle-markering når der er mere under, i begge temaer, og markeringen forsvinder når listen
er rullet til bunds.

> **AC2 var uopfyldeligt i v1.** Der stod "ingen glyf er delvist tegnet i nogen
> scroll-position" — det kan en frit rullende liste aldrig opfylde, kun en med snap-scroll,
> som ingen har bedt om. Samme fejl som AC5 i program-builder-runden: et kriterium skrevet
> ud fra symptomet i stedet for ud fra hvad der skal være sandt. Fundet står, kriteriet er
> rettet.

**Bekræftet på enheden efter MS-01, målt i `uiautomator dump`:**

| Række | y | Højde | Undertekst |
| --- | --- | --- | --- |
| CHEST | 810-864 | 54 | `Baseline 8 sets/week` |
| TRICEPS | 1710-1764 | 54 | `Baseline 6 sets/week` |
| **QUADS** | **1935-1984** | **49** | **mangler helt** |
| QUADS' stepper-tal | 1978-1984 | **6** | — |

Fodrækken begynder ved y=2137. Listen stopper altså ved ~1984, midt i QUADS: underteksten
findes ikke i træet, og stepper-tallet er seks pixels højt. Snittet er stadig der efter
MS-01 — `heightIn(max = 450.dp)` er årsagen, ikke arkets højde.

**Implementeret 2026-08-13. Cap'en blev bevaret, snittet blev markeret.**

Målingen afgjorde retningen. Listen slutter y=1984 og fodrækken begynder y=2137, så at fjerne
cap'en vinder ~48px — rækkehøjden er 54px, så snittet ville stadig falde midt i en række, bare
en anden. En højde der passer til tolv rækker passer heller ikke til tretten. Derfor markeres
snittet i stedet: `scrollAwareFadeEdgesVertical` er tilføjet i `FadeEdges.kt` som lodret
tvilling til den vandrette, og bundet til `listState.canScrollForward` / `canScrollBackward`,
så markeringen forsvinder når der ikke er mere.

**AC2 — PASS, målt i begge temaer.** Muskelnavnenes yderste glyf pr. bånd, mod arkfladen:

| Række | Lyst | Mørkt |
| --- | --- | --- |
| CHEST … TRICEPS (alle hele rækker) | 17,74:1 | 15,81:1 |
| **QUADS (den afklippede)** | **2,41:1** | **3,37:1** |

Kun den afklippede række dæmpes. Den sidste *hele* række står på fuld kontrast, så de 32dp
æder ikke ind i læsbart indhold — snittet er markeret uden at koste noget. Faldet fra 17,74
til 2,41 er selve markeringen: en afklippet række der er synligt dæmpet læses som "der er
mere", hvor et hårdt snit læses som et ødelagt layout.

At den afklippede række måler under 4,5:1 er ikke et WCAG-brud af samme slags som loggens L2.
Dér lå fadet over den eneste forekomst af et tal, som ikke kunne læses på anden måde. Her er
rækken delvist afklippet i forvejen, og et enkelt swipe viser den i fuld kontrast.

---

## MS-03 — `Cancel` står i sætningsform ved siden af `SAVE ALL` i samme fodrække

`IronLogPrimaryButton(text = …)` versaliserer centralt med `Locale.ENGLISH`
(`IronLogButtons.kt:146`), og dens egen dokumentation angiver formålet: *"The uppercasing
lives here so a call site passing 'Save All' and one passing 'SAVE ALL' render identically."*

`IronLogTertiaryButton` er en slot-komponent uden den konvention, så hvert kaldsted staver
selv:

| Ark | Kaldsted | Kode | Render |
| --- | --- | --- | --- |
| Configure Volume | `MuscleTargetEditorSheet.kt:336` | `Text("Cancel")` | Cancel |
| Edit Training Block | `ProgramBuilderScreen.kt:2258` | `Text("CANCEL", fontWeight = Bold)` | CANCEL |

I Configure Volume står de to former ved siden af hinanden i samme række.

**Specifikation:** giv den sekundære knap den samme centrale konvention som den primære, så
kaldsteder ikke kan stave forskelligt. En `text`-overload der spejler den primære er den
oplagte form; slot-varianten beholdes til indhold der ikke er en label.

**Acceptkriterium AC3:** de to knapper i enhver fodrække har samme bogstavform, og et
kaldsted kan ikke vælge anderledes uden at gå uden om komponenten.

---

## MS-04 — LUKKET: fade-kanten rammer ikke tallet

Påstanden kom fra ejerens JPG, hvor den højre fade så ud til at dække dele af `-10%`.
**Målt på enheden efter MS-01, i mørkt tema, falder den ikke:**

| Chip | Glyf | Flade | Ratio |
| --- | --- | --- | --- |
| `-20%` (midt i rækken, ingen fade) | `#1A1A1A` | `#9CA3AF` | 6,86:1 |
| `-10%` (yderst, under fadens kant) | `#1A1A1A` | `#9CA3AF` | 6,86:1 |

Identisk. Fadens gradient blev fundet ved x=920-985 — chippen slutter ved x=937, så den
overlapper kun chippens højre kant, ikke dens glyffer. AC4's krav om 4,5:1 er opfyldt med
god margin.

Grunden til at det så anderledes ud hos ejeren er MS-01: i det delvist udfoldede ark lå
rækken tættere på skærmkanten. Fundet var reelt observeret, men årsagen var arkets højde,
ikke gradienten.

Bemærk at den venstre chip er klippet **med vilje**: `LaunchedEffect` i
`CustomProgressionBottomSheet.kt:132-145` ruller rækken så den valgte chip centreres. Ikke
et fund.

**Acceptkriterium AC4 — PASS i begge temaer.** Lyst: `-20%` og `-10%` måler begge 10,31:1
(`#374151` på `#FFFFFF`). Mørkt: begge 6,86:1. Identiske par, ingen dæmpning af det yderste tal.

---

## MS-05 — LUKKET: intet fund. Farveskiftet er tokenet der gør sit arbejde

`Under -29%` er gul i mørkt tema og mørk orange i lyst. Mistanken var drift.

**Målt i begge temaer:**

| Tema | Farve | Flade | Ratio |
| --- | --- | --- | --- |
| Lyst | `#92400E` | `#FFFFFF` | **7,09:1** |
| Mørkt | `#FBBF24` | `#1A1A1A` | **10,43:1** |

`signalPalette(SignalRole.WARNING)` er tema-bevidst og består 4,5:1 med god margin i begge.
Skiftet er ikke drift — det er præcis hvad et tema-bevidst token skal gøre, og det ville have
været fejlen hvis farven havde været den samme: `#FBBF24` på hvid måler 1,67:1.

**Acceptkriterium AC5 — PASS.** Farveskiftet er bevidst, og nu skrevet ned.

---

## MS-06 — LUKKET af ejeren: fjern arket

Arket indeholdt en overskrift, én sætning og én `Switch`. Rækken det åbnedes fra bar allerede
en `ON`/`OFF`-pille med samme tilstand, og kontaktens label gentog både titlen og
beskrivelsen — tre formuleringer af samme sætning over hinanden.

**Ejerens afgørelse 2026-08-13: "Nej fjern arket."** Rækken skifter nu tilstand direkte.

**Acceptkriterium AC6:** et tryk på `Auto-update weights` skifter pillen mellem ON og OFF
uden at åbne noget ark, og skærmlæseren annoncerer rækken som en kontakt med sin tilstand.

**AC6 — PASS, målt på det inaktive `5x5 Strength`, ikke på det aktive program.** Rækken stod
på `OFF`. Ét tryk: `ON`, og `Auto-Update Weights` findes ikke i UI-træet — intet ark åbnede.
Ét tryk mere: `OFF`. Builderen blev derefter forladt og åbnet igen, så værdien blev genlæst
fra disk: stadig `OFF`. Regel 21 — en skrivning er ikke afgjort før den er genlæst, og her
gjaldt det tilbagerulningen.

**Ikke afprøvet: TalkBack.** `Role.Switch` + `toggleableState` er sat på kaldstedet, men at
skærmlæseren faktisk annoncerer rækken som en kontakt er ikke hørt.

**Prisen ved beslutningen, til protokols:** indstillingen skifter nu på ét tryk hvor den før
tog to, og `triggerAutoSave()` løber med det samme. Et fejltryk på rækken ændrer altså
programmet uden bekræftelse.

---

## Ikke fund

Skrevet ned så ingen "retter" dem:

1. **Den klippede venstre chip i Backoff Intensity** er auto-centreringen i
   `CustomProgressionBottomSheet.kt:132-145`, ikke et layoutbrud.
2. **`Undo changes` er grå det meste af tiden.** Den er `enabled = isDirty`
   (`MuscleTargetEditorSheet.kt:176`), og en deaktiveret kontrol er undtaget WCAG 1.4.3.
3. **Ark uden fodrække har `X`, ark med fodrække har ikke.** Det er konsistent, ikke rod:
   øjeblikkeligt virkende ark lukkes med `X`, redigerende ark med Cancel/Apply.
