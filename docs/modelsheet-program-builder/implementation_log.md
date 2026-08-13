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

- **Status:** `ÅBEN — kræver enheden`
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
