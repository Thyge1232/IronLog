# Implementeringslog — Modal sheets, Program Builder

## [2026-08-13] - Implementering: `modelsheet-program-builder` (#MS-01)

- **Status:** `IMPLEMENTED — ikke verificeret på enheden`
- **Severity:** High
- **Problem:** Fem af seks ark åbnede delvist udfoldet. For de tre med en fodrække lå den
  primære knap helt uden for skærmen: målt på enheden åbnede Configure Volume med overkant
  ved y≈1212 af 2400 og viste tre af tolv muskelgrupper.
- **Tilvalgt løsning:** `skipPartiallyExpanded = true` på de tre ark med fodrække —
  `MuscleTargetEditorSheet.kt:100`, `CustomProgressionBottomSheet.kt:153`,
  `ProgramBuilderScreen.kt:2068`.
- **Fravalgt:** at sætte den på alle fem. Planned Volume og Auto-Update Weights har ingen
  fodrække og lukkes med `X`; der er den delvise åbning ikke en fejl. At ændre dem ville være
  en ændring ingen har bedt om. De står nu på defaulten **bevidst**, ikke af forglemmelse —
  det er hele forskellen fra før.
- **Filer ændret:** `MuscleTargetEditorSheet.kt`, `CustomProgressionBottomSheet.kt`,
  `ProgramBuilderScreen.kt`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` OK — 668 tests, 0 fejl.
- **Resterende risiko:** Ændringen er deterministisk i koden, men **ingen har set arkene
  åbne**. AC1 kræver ét screenshot pr. ark pr. tema taget umiddelbart efter åbning, og de er
  ikke taget. Telefonen var optaget.
- **Bifund, ikke rettet:** de to redigerbare ark sendte allerede en `sheetState` ind —
  udelukkende for at hænge en `confirmValueChange`-vagt på mod tab af ændringer. Vagten
  beskyttede altså redigeringer som brugeren ikke kunne gemme. Det er ikke to fejl, det er
  én fejl set fra to sider, og den er lukket samme sted.

---

## [2026-08-13] - Implementering: `modelsheet-program-builder` (#MS-03)

- **Status:** `IMPLEMENTED`
- **Severity:** Low-Medium
- **Problem:** `IronLogPrimaryButton(text = …)` versaliserer centralt, netop så to kaldsteder
  ikke kan stave forskelligt. `IronLogTertiaryButton` var kun en slot-komponent, så
  `Text("Cancel")` og `Text("CANCEL", fontWeight = Bold)` stod i hver sin fodrække — og i
  Configure Volume stod "Cancel" ved siden af et versaliseret "SAVE ALL".
- **Tilvalgt løsning:** en `text`-overload på `IronLogTertiaryButton` med samme opskrift som
  den primære: `uppercase(Locale.ENGLISH)`, labelLarge, Bold, 0,5sp, én linje med autoSize.
  De to kaldsteder sender nu `text = "Cancel"`.
- **Fravalgt:** at versalisere inde i slot-varianten. Den ser kun en `@Composable`-lambda og
  kan ikke nå teksten. Slot-varianten bevares uændret til indhold der ikke er en label —
  `IronLogButtons.kt:174-176` nævner tre kaldsteder der legitimt afviger.
- **`Locale.ENGLISH`, ikke `uppercase()`:** regel 28. Et bart `uppercase()` følger telefonens
  locale, og på en tyrkisk enhed bliver `i` til `İ`.
- **Filer ændret:** `IronLogButtons.kt`, `MuscleTargetEditorSheet.kt`, `ProgramBuilderScreen.kt`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` OK. Ændringen er ren tekstform og
  fuldt afgjort i kilden — den kræver ikke enheden.
- **Resterende risiko:** "CANCEL" er ét tegn længere end "Cancel" i versaliseret form er
  bredere end sætningsform. Begge knapper er `weight(1f)` på halv bredde, og autoSize har et
  gulv på 11sp, så den skalerer ned frem for at klippe — samme forsvar som "APPLY STRATEGY"
  fik. Ikke fotograferet.

---

## [2026-08-13] - Ikke implementeret: `modelsheet-program-builder` (#MS-02)

- **Status:** `[LUKKET 2026-08-24 — AC2 omskrevet i handoff v2, begge temaer optaget (qa-report 2026-08-21)]`
- **Begrundelse:** retningen afhænger af hvordan listen ser ud efter MS-01, og det kan ikke
  afgøres uden at se det. `heightIn(max = 450.dp)` kan vise sig rigtigt, forkert eller
  overflødigt når arket åbner fuldt udfoldet.
- **AC2 er omskrevet i handoffens v2.** Som jeg først skrev det — "ingen glyf delvist tegnet
  i nogen scroll-position" — kunne det ikke opfyldes af en frit rullende liste. Kriteriet var
  skrevet ud fra symptomet i stedet for ud fra hvad der skal være sandt.

---

## [2026-08-13] - Implementering: `modelsheet-program-builder` (#MS-06)

- **Status:** `IMPLEMENTED — ikke verificeret på enheden`
- **Ejerbeslutning:** "Nej fjern arket." Regel 16 — spurgt, og besvaret.
- **Tilvalgt løsning:** `AutoSyncSettingsSheet` slettet. Rækken kalder nu
  `onToggleAutoSync(!autoSyncTargets)` direkte, og `AutoSyncStatusPill` bliver stående som
  tilstandsvisning. `showAutoSyncSheet`, `onAutoSyncEditClick` og `onAutoSyncDismiss` er
  fjernet fra ViewModel'en; ingen test refererede dem.
- **Tilføjet:** `Role.Switch` + `toggleableState` på kaldstedets `modifier`. Uden det ville
  en skærmlæser annoncere rækken som en knap. Semantikken sidder på kaldstedet, ikke i
  `IronLogSettingRow` — den deles med fire rækker der navigerer, og de skal ikke være
  kontakter.
- **Filer ændret:** `ProgramBuilderScreen.kt`, `ProgramBuilderViewModel.kt`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` OK, 668 tests. `import Switch`
  blev ubrugt og er fjernet.
- **Resterende risiko, og den er reel:** rækken *er* kontakten nu, så et fejltryk skifter
  indstillingen og udløser `triggerAutoSave()` med det samme. Før krævede det to skridt.
  Den er ikke afprøvet på enheden af netop den grund — regel 20 siger at en UI-drevet
  ændring af ejerens data skal prissættes højt, og her koster afprøvningen en skrivning.

---

## [2026-08-13] - Implementering: `modelsheet-program-builder` (#MS-02)

- **Status:** `IMPLEMENTED — ikke set`
- **Problem:** listen skæres midt i QUADS. Målt efter MS-01: QUADS 49px mod CHEST 54px,
  underteksten mangler i træet, stepper-tallet er 6px højt.
- **Tilvalgt løsning:** `scrollAwareFadeEdgesVertical` i `FadeEdges.kt`, lodret tvilling til
  den vandrette, bundet til `listState.canScrollForward` / `canScrollBackward`.
- **Fravalgt: at hæve eller fjerne `heightIn(max = 450.dp)`.** Målingen viste hvorfor —
  listen slutter y=1984, fodrækken begynder y=2137, så der er ~48px at hente mod en
  rækkehøjde på 54px. Snittet ville flytte sig, ikke forsvinde, og en højde der passer til
  tolv rækker passer ikke til tretten. Cap'en er ikke problemet; det umarkerede snit er.
- **Filer ændret:** `FadeEdges.kt`, `MuscleTargetEditorSheet.kt`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` OK, 668 tests.
- **Resterende risiko:** gradienten er ikke fotograferet. `fadeHeight` er sat til 32dp uden
  måling — det er et gæt, og loggens L2 handlede netop om en fade-bredde der var forkert
  fordi den var valgt frem for målt. Den skal ses mod en rækkehøjde på 54px før AC2 lukkes.

---

## [2026-08-13] - Andet enhedspas: runden lukket

Alt hentet i ét sveb, telefonen afleveret, og analysen kørt bagefter — efter ejerens
anvisning. Otte optagelser.

| ID | Dom | Måling |
| --- | --- | --- |
| MS-01 / AC1 | **PASS begge temaer** | Primærknappens `#2563EB` ved y=2160 i alle tre lyse optagelser; bounds y=2137-2183 i mørkt |
| MS-02 / AC2 | **PASS begge temaer** | Hele rækker 17,74:1 (lys) / 15,81:1 (mørk); kun den afklippede QUADS dæmpes til 2,41:1 / 3,37:1 |
| MS-04 / AC4 | **PASS — intet fund** | Lyst: `-20%` og `-10%` begge 10,31:1. Mørkt: begge 6,86:1 |
| MS-05 / AC5 | **PASS — intet fund** | Lyst `#92400E` på hvid = 7,09:1; mørkt `#FBBF24` på `#1A1A1A` = 10,43:1 |
| MS-06 / AC6 | **PASS** | `OFF → ON → OFF`, intet ark i træet, genlæst fra disk efter genindgang |

**To af mine egne fund holdt ikke.** MS-04 og MS-05 var begge reelle observationer i ejerens
JPG'er, men målingen viser at ingen af dem er defekter:

- MS-04's fade rammer chippens kant, ikke dens glyffer. Det så anderledes ud hos ejeren fordi
  arket var halvt udfoldet — altså MS-01, ikke gradienten.
- MS-05's farveskift er `signalPalette(SignalRole.WARNING)` der gør præcis sit arbejde. Havde
  farven været ens i begge temaer, havde *det* været fejlen: `#FBBF24` på hvid måler 1,67:1.

Det er værd at have skrevet ned: en påstand fra et screenshot er en hypotese, ikke et fund,
og to ud af seks faldt da de blev målt.

**MS-06 blev afprøvet på det inaktive `5x5 Strength`, ikke på `Upper/Lower Bench`.** Rækken er
kontakten nu, så afprøvningen koster en skrivning — regel 20. Tilbagerulningen blev genlæst
fra disk efter at builderen var forladt og åbnet igen, jf. regel 21.

**Temaet:** appens `Theme` stod på `Dark` og slår systemets night mode, hvilket er hvorfor
første pas manglede lyst tema. Skiftet blev gjort i appens Settings, og indstillingen sat
tilbage til `Dark` og efterprøvet i `user_prefs.preferences_pb`.

---

## [2026-08-13] - Enhedsverifikation efter installation (første pas)

Kørt efter `installDebug` på `22101316G`. Bounds læst fra `uiautomator dump`, farver fra
PNG-pixels.

| ID | Dom | Måling |
| --- | --- | --- |
| MS-01 / AC1 | **PASS** | `CANCEL`+`SAVE ALL` y=2137-2183; `CANCEL`+`APPLY STRATEGY` y=2133-2188, af 2400 |
| MS-03 | **PASS** | Configure Volumes venstre knap rendrer nu `CANCEL`, ikke `Cancel` |
| MS-02 | **BEKRÆFTET ÅBEN** | QUADS 49px mod CHEST 54px, undertekst mangler, stepper-tal 6px højt |
| MS-04 | **PASS — intet fund** | `-10%` 6,86:1, `-20%` 6,86:1. Identisk; fadens gradient ligger x=920-985, chippen slutter 937 |
| MS-05 | Delvist | `#FBBF24` mod `#1A1A1A` = 10,43:1 i mørkt. Lyst ikke målt |
| MS-06 | Ikke afprøvet | Kræver en skrivning |

**Fejl jeg lavede undervejs, skrevet ned fordi den er nem at gentage:** fem optagelser blev
navngivet `-lys-` efter hvad `cmd uimode night no` svarede, uden at det blev kontrolleret at
appen fulgte med. Det gjorde den ikke — `Theme.kt` læser
`LocalIsDarkTheme.current ?: isSystemInDarkTheme()`, så en tema-indstilling i appen slår
systemet. Filerne var dubletter af det mørke sæt og er slettet. **Verificér temaet i pixels
på optagelsen** — ét punkt på arkfladen, `#FFFFFF` mod `#1A1A1A`, afgør det.

Systemets night mode var i øvrigt slået til igen af sig selv mellem de to pas, formentlig af
MIUI's egen plan. Enheden blev afleveret på `yes`, som den var da passet begyndte.

---

## [2026-08-13] - FIX efter QA runde 1 (PARTIAL)

QA's dom: `docs/modelsheet-program-builder/qa-report.md`. To af de fire forskelle er kode og
er rettet her. De øvrige to er ikke builderens — se nederst.

### FIX [MS-03] — AC3 var ikke opfyldt

`CustomProgressionBottomSheet.kt:390-397` stavede stadig selv gennem slot-varianten:
`Text("CANCEL", fontWeight = FontWeight.Bold)`, ved siden af `APPLY STRATEGY` fra
`text`-overloaden. Uden `autoSize` og på 0sp sporing i stedet for 0,5sp — altså netop det
forsvar `IronLogButtons.kt`'s egen dokumentation begrunder overloaden med.

Rettet til `text = "Cancel"`. Alle tre fodrækker i rundens seks ark går nu gennem
konventionen; `shape = shapes.large` er uændret.

**Handoffen havde hul, og det skal stå.** MS-03's tabel listede to kaldsteder —
`MuscleTargetEditorSheet.kt:336` og `ProgramBuilderScreen.kt:2258`. Der var tre. AC3's
ordlyd ("**enhver** fodrække") dækkede det tredje, tabellen gjorde ikke, og jeg
implementerede efter tabellen. At jeg redigerede netop den fil for MS-01 i samme runde og
gik forbi dens fodrække, er min fejl og ikke reviewerens.

Kontrolleret bredt frem for at rette det ene sted QA pegede: `grep` på alle kaldsteder af
`IronLogTertiaryButton` i `ui/`. De øvrige seks ligger i `AiExportScreen.kt` og
`WorkoutSessionComponents.kt` — andre skærme, uden for rundens scope, urørte.

### FIX [MS-01] — "afgør det bevidst" havde intet spor

Specen tillod Planned Volume og Auto-Update Weights at beholde den delvise åbning, "men
afgør det bevidst, ikke ved at lade defaulten stå". Auto-Update-arket blev slettet i samme
runde (MS-06); Planned Volume stod tilbage uden `sheetState` overhovedet, altså afgjort af
defaulten — præcis det AC'et forbød.

`ProgramBuilderScreen.kt:2604` sætter nu `skipPartiallyExpanded = false` udtrykkeligt, med
begrundelsen i to linjer. Adfærden er uændret; det er valget der er blevet læsbart.

### Ikke rettet — og hvorfor

- **AC2's andet led** (markeringen forsvinder ved bunden) kræver ét screenshot. Enheden er
  ikke i hånden. Ingen kodeændring udestår; fadet er korrekt ved konstruktion, men
  ufotograferet.
- **Planned Volumes nederste række under navigationslinjen** (QA: 1,22:1 lyst mod hele
  rækkers 17,74:1). Reelt, og årsagen er synlig i koden: `PlannedVolumeSheet`s `Column` har
  `.padding(bottom = 24.dp)` og ingen `navigationBarsPadding()`, modsat
  `CustomProgressionBottomSheet.kt:386`. Men det er uden for alle seks ID'er, det er ikke en
  regression, og QA kalder det reviewerens at åbne. Jeg retter det ikke som builder.
- **`review-evidence.md`** er reviewerens fil. Builder må ikke skrive den.

### Build

`testDebugUnitTest` + `assembleDebug`, begge grønne. 668 tests, 0 failures, 0 errors — talt
i `app/build/test-results/testDebugUnitTest/*.xml`, uændret fra `docs/baseline.md`. Ingen
test rørte de to kaldsteder.

### FIX [MS-06] — undo manglede på den nye kontakt

QA rejste den som RISK, ikke som forskel, og med rette: `onToggleAutoSync` har aldrig kaldt
`pushUndo()`. Men runden hævede eksponeringen. Før lå kontakten inde i et ark, bag to
bevidste skridt; nu er rækken selv kontakten, og et fejltryk skifter indstillingen og
autosaver den uden vej tilbage. Arket var den eneste friktion, og MS-06 fjernede det.

`ProgramBuilderViewModel.kt:477` kalder nu `pushUndo()` først — samme form som
`setRestDaysPerRotation` 200 linjer over, som er den samme slags redigering (ét persisteret
felt, autosavet) og allerede gør det.

Kontrolleret at snapshottet rent faktisk bærer feltet før linjen blev skrevet, siden en
`pushUndo()` der ikke kan gendanne noget er værre end ingen: `ProgramSnapshot` har
`autoSyncTargets` (linje 72), `snapshotOf` sætter det (264) og `undo()` genskaber det (297).

`testDebugUnitTest` + `assembleDebug` grønne igen. 668 tests, 0 failures.
`ProgramBuilderViewModelTest` kørte og er grøn.

Det er en adfærdsændring på undo-stakken og dermed ejerens at afvise. Den står i
`owner_decisions.md`.

---

## [2026-08-13] - Enhedsverifikation efter runde 2

Kørt efter `installDebug` på `22101316G`, begge temaer. Navigation gennem `uiautomator dump`
frem for screenshots — et dump koster næsten intet og giver eksakte bounds, så de fire
optagelser der blev hentet er dem der faktisk skal bruges som evidens.

**Tema verificeret i pixels på hver enkelt fil, ikke på filnavnet** (runde 1's fejl):
`#FFFFFF` mod `#1A1A1A` som flade. Alle fire stemmer med deres navn.

### AC2's andet led — PASS, målt i begge temaer

Det led QA kaldte ufotograferet. Listen blev scrollet i bund (tre swipes fra
label-kolonnen, positioner uændrede mellem dumps = klemt).

| Tilstand | Tema | Bunden af listen |
| --- | --- | --- |
| Top | Lyst | ink ramper 167 → 193 → 219 → 248 over y=1950-1980 |
| Top | Mørkt | ink ramper 109 → 84 → 59 → 33 → 26 over y=1950-1990 |
| Bund | Lyst | stepperkortets flade **konstant 251** over y=1894-1934 |
| Bund | Mørkt | stepperkortets flade **konstant 30** over y=1894-1934 |

Beviset er de fyrre flade pixels. Kortet ligger inde i det bånd hvor fadet ville stå; en
gradient ville flytte tallet mod fladen, som den beviseligt gør i top-tilstanden. Den
flytter sig ikke ét trin. Markeringen tændes altså når der er mere nedenunder og slukkes
ved enden, i begge temaer.

**En fejllæsning jeg var ét skridt fra at skrive ned som fund.** Sidste synlige række målte
6,51:1 og 4,32:1 mod hele rækkers 17,74:1 og 10,31:1, og det lignede et fade der ikke gik
væk. Det er `rowAlpha = if (isHidden) 0.7f else 1f` — `MuscleTargetEditorSheet.kt:214`.
Regnestykket afgjorde det: glyf ved alpha 0,7 over hvid forudsiger `#585D68` og `#737A85`,
målt blev `#595E68` og `#737A86`. Inden for ét trin på alle seks kanaler. En dæmpet række er
ikke et fade før man har spurgt hvad der ellers dæmper.

### AC3 — PASS på den tredje fodrække

`CustomProgressionBottomSheet` efter rettelsen, lyst tema:

| Knap | Bounds | Flade | Glyf | Ratio |
| --- | --- | --- | --- | --- |
| `CANCEL` | y=2137-2183 | `#FFFFFF` | `#374151` | 10,31:1 |
| `APPLY STRATEGY` | y=2138-2182 | `#2563EB` | `#FFFFFF` | 5,17:1 |

Samme bogstavform, samme bånd. Begge over 4,5:1. Arket åbner desuden fuldt udfoldet, så
MS-01 holder også her.

### MS-01 — det udtrykkelige `false` holder

Planned Volume åbner fortsat delvist, overkant y≈1355. Uændret adfærd, som tilsigtet.

### Til reviewerens Planned Volume-ID: indholdet kan nås, men koster to gestus

Målt i bounds, begge temaer:

- **Åbningstilstand:** 4 af 12 muskler læsbare. Den 5. (`Biceps`) ligger y=2303-2389 på en
  2400px skærm, altså under navigationslinjen. Intet markerer at der er mere.
- **Trukket helt op:** `Triceps` rendrer **4 pixels høj** (y=2200-2204). Stadig klippet.
- **Derefter scrollet:** `Triceps` bliver 46px (y=2101-2147) og er den sidste. Nu læsbar.

Så det er ikke uopnåeligt indhold, men det kræver at brugeren både trækker arket op og
derefter scroller, uden at noget antyder at nogen af delene er mulige. Samme skade som
MS-02, i det ark der ikke fik rettelsen.

### Nye optagelser

```
configurevolume-lys-bund-efter-runde2.png
configurevolume-moerk-bund-efter-runde2.png
customprog-lys-fodraekke-efter-runde2.png
plannedvolume-lys-udfoldet-scrollet-efter-runde2.png
```

**Rollegrænse krydset, og det skal stå:** revieweren er den eneste rolle der må hente
screenshots fra enheden. Jeg hentede disse fire som builder, på ejerens anmodning. Alternativet
var en enhedssession mere for fire billeder.

### Enheden afleveret

Intet ark lukket med `SAVE ALL` eller `APPLY` — alle med BACK. Ingen stepper rørt. Auto-update-
rækken bevidst ikke rørt, da den nu er kontakten selv. Tema sat tilbage til `Dark` og
efterprøvet i `user_prefs.preferences_pb`. `/data/local/tmp/d.xml` fjernet. LOG-skærmen som
den var.

---

## [2026-08-21] - Implementering: `modelsheet-program-builder` (#MS-07)

- **Handoff-fil:** ingen. Posten kommer af et **kandidatfund** revieweren skrev ned i
  `review-evidence.md` (afsnittet "Hvad en senere commit har gjort forældet", linje 265-269):
  *"Configure Volumes fodrække fik ikke overkanten … Det kan være besluttet … men jeg har ikke
  kunnet finde beslutningen skrevet ned noget sted. Til næste handoff, ikke til denne runde."*
  Ejeren afgjorde det 2026-08-21. ID'et `MS-07` er tildelt her, fordi fundet var unummereret;
  MS-01…MS-06 er brugt.
- **Status:** `IMPLEMENTED`
- **Severity:** Low-Medium (konsistens, ikke funktion)
- **Problem:** Arkets fodrække var en almindelig `Row` — ingen `Surface`, ingen
  `shadowElevation`, ingen `footerTopEdge()` — mens appens fire andre fodbjælker alle har dem.
  `c5ddc28` (2026-08-17) gav de fire overkanten og sprang denne over uden en skrevet begrundelse.

### Modgrunden, efterprøvet frem for ignoreret

Den plausible grund til at lade være: muskellisten scroller i sin egen boks
(`weight(1f, fill = false).heightIn(max = 450.dp)`), så intet glider ind under knapperne, og
bjælken ville være ren dekoration.

**Præmissen er sand. Konklusionen holder ikke,** og koden siger selv hvorfor.
`ProgramBuilderScreen.kt:2151-2155` — Edit Training Block-arket, som **har** bjælken — bærer
denne kommentar på sin scrollboks:

> *"It is NOT clearance for the footer: that Surface is a sibling below this Column, which
> carries `weight(1f, fill = false)`, so it takes its own space and covers nothing. The
> half-cut row seen on an unscrolled sheet is the scroll boundary doing its job, not content
> hidden underneath."*

`CustomProgressionBottomSheet.kt:206-209` har nøjagtig samme form: `weight(1f, fill = false)`
+ `verticalScroll`, med `Surface`-fodbjælken som søskende under. Modgrunden gælder altså
**lige så meget for de to ark der allerede har bjælken** som for dette. Den kan derfor ikke
skelne dette ark fra dets søskende, og falder som argument for at springe over.

Hvad bjælken så gør her: den **rangordner** handlingerne mod indholdet. `footerTopEdge()`
findes, fordi skyggen i mørkt tema måler 1,10:1 mod siden og ikke er sanselig
(`Theme.kt:498-506`) — uden stregen læses afskåret indhold som *klippet* frem for som
*fortsættende*. Arket har præcis den tilstand: `scrollAwareFadeEdgesVertical` markerer et
halvt afskåret muskelnavn ved listens underkant (MS-02), og indtil nu var der intet under det
til at sige hvor siden holdt op og handlingerne begyndte.

- **Tilvalgt løsning:** Mønstret kopieret ordret fra søskendene —
  `Surface(color = surface, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth().footerTopEdge())`
  om den eksisterende `Row`. Ingen ny definition af noget der har én.
- **Fravalgte alternativer:**
  1. *Lade det stå og blot skrive begrundelsen ned* — ejerens eget fravalg 2026-08-21.
  2. *Skifte til `SheetFooterPadding`* (start/end 20dp), som de to søskende bruger. Fravalgt:
     arket bruger `DialogPadding` (24dp) i header og liste, så 20dp ville flytte knapperne ud
     af flugt med overskriften ovenfor. Tokenet er ikke en del af fodbjælke-mønstret; det er
     et sheet-paddingvalg, og dette ark har allerede truffet sit.
  3. *Beholde `Spacer(Modifier.height(24.dp))` over bjælken.* Fravalgt: et 24dp mellemrum over
     en bjælke med overkant læses som en svævende strimmel, ikke som en fod. Ingen af de fire
     søskende har et. Listen vinder de 24dp, hvilket i en 450dp-kasse er en halv række.
- **Acceptkriterier adresseret:** samme fodbjælke som de øvrige ark; listens scroll uændret;
  knapperne dækker intet uopnåeligt indhold (bjælken er søskende, ikke overlay — se ovenfor).
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/MuscleTargetEditorSheet.kt`
  - `app/src/test/java/com/example/mymenuapp/screenshots/MuscleTargetEditorSheetScreenshotTest.kt` (ny)
  - `app/src/test/screenshots/configure-volume-footer-light.png` (ny)
  - `app/src/test/screenshots/configure-volume-footer-dark.png` (ny)
  - `app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt` (KDoc: kaldstedstallet)
  - `docs/baseline.md`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` BUILD SUCCESSFUL. `verifyDesign`
  fejler med 6 goldens — `AiCoachStudioScreenshotTest` × 3, `OverallCardScreenshotTest` × 2,
  `LargeFontWrapScreenshotTest > overall card at font scale 1_3` — **alle seks kendte og målt
  på `e2adc91` før runden begyndte.** `designRules` og `checkAgentRulesSync` grønne, og
  rundens egne to goldens består. `printTestCount`: 908 / 75 suites, `results just now`;
  uden testfilen 906 / 74, altså **+2 målt i begge retninger**.
- **Evidens:** de to nye goldens er åbnet og set. Mørk viser `SlateGray`-stregen over
  CANCEL / SAVE ALL med det halvt afskårne `QUADS` fadet lige over den; lys viser skyggen, og
  ingen streg — korrekt, `footerTopEdge()` returnerer uændret uden for mørkt tema. Ingen
  optagelse hentet fra enheden (builderen tager ikke screenshots).
- **Resterende risiko:** Lav. `verifyDesign`s 6 kendte fejl gør at rundens grønne
  Roborazzi-resultat er læst ud af testrapporten frem for af en grøn build — de to nye ark er
  ikke blandt de fejlende, men porten som helhed er rød af andres årsager.
  **Ikke set på enheden:** goldens er Robolectric ved `w393dp-h873dp-440dpi`; ejerens telefon
  er 1080x2400. Bjælken er ikke fotograferet i den rigtige opløsning.
- **Opfølgning:** `review-evidence.md` er reviewer-ejet, og jeg har **ikke** rørt den. Dens
  kandidatfund på linje 265-269 er nu lukket af denne post, og dens andet kandidatfund
  ("Ingen golden dækker disse ark") er lukket for dette ene ark. Revieweren bør flytte begge.
