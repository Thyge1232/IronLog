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

## [2026-08-13] - Ikke behandlet: `#MS-04`, `#MS-05`, `#MS-06`

- **MS-04, MS-05:** `[UMÅLT]`. Begge er pixelpåstande, og de tolv PNG'er fra denne runde
  viser arkene i åbningstilstanden — som er delvist udfoldet, netop fordi det er MS-01. De
  tilstande kriterierne handler om er derfor ikke fotograferet endnu.
- **MS-06:** ejerbeslutning, regel 16. Om Auto-Update Weights-arket skal findes frem for at
  rækken selv skifter tilstand, ændrer hvordan indstillingen betjenes. Lukkes ikke af en agent.
