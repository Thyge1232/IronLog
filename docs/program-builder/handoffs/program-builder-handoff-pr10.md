# HANDOFF — program-builder · PR-10: det fjerde sted der regner effektivt target

Skrevet 2026-08-17. Worktree `agents/builder-target`, cuttet fra `ux/fase-1` @ `87c028b`.
Baseline: **771** tests.

**Husreglerne gælder:** [`docs/handoff-husregler.md`](../../handoff-husregler.md). Læs dem først.

---

## Baggrund

`ProgramBuilderViewModel.kt:222-224` regner ugens effektive volumenmål:

```kotlin
val effective = MuscleGroup.entries.associateWith { m ->
    (baselines[m]?.times(multiplier) ?: getDefaultTarget(m).toFloat())
        .roundToInt().coerceIn(2, 36)
}
```

**Elvis'en fanger hele `?.times()`-udtrykket, ikke kun opslaget.** Mangler en muskel sin baseline,
falder man ud i defaulten — og springer blok-multiplieren over. En Peak-uge med multiplier 0,45 og
en Accumulation-uge med 1,50 ville bede om nøjagtig samme antal sæt for den muskel, og begge tal
ser rimelige ud.

## Det er ikke ét sted mod nul. Det er ét mod tre

Fire steder regner samme størrelse:

| Sted | Rækkefølge | Rigtig? |
| --- | --- | --- |
| `data/models/MuscleGroupTarget.kt:57` `computeEffectiveTarget` | `baseline ?: default`, **derefter** × multiplier | **Kanonisk.** 9 tests |
| `AiExportViewModel.kt:644-647` | samme | ja — men egen kopi |
| `AnalyticsViewModel.kt:397-400` | samme | ja — men egen kopi |
| `ProgramBuilderViewModel.kt:222-224` | multiplier **kun** når baseline findes | **nej** |

Den kanoniske funktions egen KDoc siger reglen ordret:

> *"A null `baseline` means the lifter has never saved a target for this muscle, which is not the
> same as a target of zero; `getDefaultTarget` answers for them."*

**Rettelsen er derfor ikke ny aritmetik. Den er at slette tre kopier og kalde den funktion, der
allerede har reglen og testene.** Runden skal have færre linjer bagefter end før.

## Målt, ikke antaget: den bider ikke i dag

Ejerens backup af 2026-08-13 (`ironlog-backup-2026-08-13.json`, `muscleTargets`) har **alle elleve**
muskelgrupper med en gemt baseline — BACK 11, CHEST/QUADS/HAMSTRINGS/SHOULDERS 8,
GLUTES/BICEPS/TRICEPS/FOREARMS 6, CALVES/CORE 5. `MuscleGroup.entries` har præcis elleve værdier,
så `baselines[m]` er aldrig null på disse data, og grenen er uopnåelig.

**Men tabellen seedes ikke.** Der findes ingen kode der skriver standardværdier i
`muscle_group_targets` ved installation; rækkerne opstår kun når targets gemmes. Grenen er altså
nåelig før første gemning — og dér er den usynlig, fordi et default-tal ser rimeligt ud uanset
hvilken uge man er i.

Det er grunden til at fundet er `Low` og ikke lukkes: prisen for at rette det er negativ
linjeantal, og alternativet er at lade fire definitioner af ét tal stå.

---

## AC1 — program-builderen kalder den fælles funktion

`ProgramBuilderViewModel.kt:222-224` erstattes af et kald til
`computeEffectiveTarget(muscle, baseline, multiplier)`.

Bemærk signaturen: `(muscle: MuscleGroup, baseline: Int?, volumeMultiplier: Float?)`. `baselines`
er `Map<MuscleGroup, Int>`, så `baselines[m]` er allerede `Int?` — der skal ikke laves om på typen.

Clamp'en `2..36` og afrundingen ligger inde i funktionen. **Lad dem ikke stå dobbelt.**

## AC2 — de to andre kopier med

`AiExportViewModel.kt:644-647` og `AnalyticsViewModel.kt:397-400` gør det rigtige i dag, men gør
det selv. De skal kalde samme funktion.

**Efterprøv at adfærden er uændret for netop dem, frem for at gå ud fra det.** To detaljer at
kigge på:

- Kopierne bruger `Float.roundToInt()`; den kanoniske bruger `Math.round(Float)`. For positive tal
  runder begge halve opad, men **efterprøv det** — skriv i loggen at du gjorde, og hvad du fandt.
- Kopierne har `?: 1.0f` på multiplieren udenfor; den kanoniske tager `Float?` og gør det selv.
  Resultatet skal være det samme, ikke bare ligne det.

Er der den mindste forskel, så **stop og skriv det** frem for at ændre to skærmes tal i en runde
der handler om en tredje.

**`AnalyticsViewModel.kt` røres samtidig af en anden runde** (`agents/block-to-body`, BTB-01).
Konflikten er forudset og løses ved merge — men hold din ændring dér så lille som muligt, og rør
ikke `loadInsights` eller noget omkring blokdommen.

## AC3 — testen der mangler, og hvorfor den ikke kunne skrives før

`PlannedVolumeSummaryTest` (18 tests) dækker allerede multiplier 0,40 og 1,50 — men **ingen test
bruger en manglende baseline**, og den kan ikke: `buildPlannedVolumeSummary` tager
`effectiveTargets` ind som **parameter**. Fejlen sidder i den kode der *bygger* det map, ikke i
den der bruger det.

Testen hører derfor hjemme dér hvor map'et bygges. Mindst:

- En muskel uden baseline, med multiplier ≠ 1,0 → defaulten **skal** være skaleret.
- Samme muskel med baseline → uændret opførsel.
- Begge retninger af multiplieren (en Peak-uge under 1,0 og en Accumulation-uge over), fordi
  fejlen er usynlig ved præcis 1,0.

`MuscleGroupTargetTest` har allerede 9 tests på den kanoniske funktion. **Gentag dem ikke.** Din
test skal bevise at builderen *kalder* den, ikke at den regner rigtigt.

## AC3b — editorens effektive tal skal opdatere mens man skruer

**Ejerens fund, 2026-08-17:** i `MuscleTargetEditorSheet` viser rækken baseline → effektivt
(f.eks. `8 → 9`). Venstre tal følger stepperen med det samme. **Højre tal står stille indtil
`SAVE ALL`.**

Årsagen står på to linjer, `MuscleTargetEditorSheet.kt:204-205`:

```kotlin
val baseline  = targetsState[muscle] ?: getDefaultTarget(muscle)   // LIVE lokal editortilstand
val effective = effectiveTargets[muscle] ?: baseline               // PERSISTERET, via ViewModel-flow
```

`effectiveTargets` er udledt af de **gemte** baselines gennem `targetRepository.getAllTargetsFlow()`.
Først når gemningen har skrevet til databasen, emitterer flowet, og først da flytter tallet sig.

**Det er samme fejlform som PR-10** — et sted der viser et effektivt target uden at udlede det af
det der står på skærmen — og derfor hører det til i denne runde: efter AC1/AC2 er
`computeEffectiveTarget` den ene indgang, og så kan arket regne sit eget tal.

**Rettelsen:** udled `effective` af den lokale `baseline` frem for af det indkomne map:

```
computeEffectiveTarget(muscle, baseline, volumeMultiplier)
```

`effectiveTargets`-parameteren bliver dermed overflødig. **Efterprøv det med en søgning før du
fjerner den**, og skriv søgningen i loggen.

**Multiplieren skal ind i arket.** Signaturen har `activeBlock: BlockType?` men ingen uge, og
`weekConfig(week).volumeMultiplier` kræver begge. Send **multiplieren selv** som `Float?` frem for
at give arket ansvaret for at udlede den — det er præcis den udledning der ellers ville blive
definition nummer fem. `ProgramBuilderViewModel:221` regner den allerede.

**To kaldsteder, begge skal med:**

- `ProgramBuilderScreen.kt:1054`
- `WorkoutCalendarScreen.kt:365`

Arket er delt mellem loggen og builderen. **Efterprøv at loggens kaldsted har en multiplier at
sende** — har den ikke, så send `null`, hvilket `computeEffectiveTarget` allerede håndterer som
"ingen aktiv blok, baseline står uskaleret". Det er en adfærdsændring for loggen hvis den i dag
viser noget andet; **mål hvad den viser før og efter, og skriv det i loggen** frem for at antage at
den var ens.

Er `activeBlock` derefter ubrugt i arket, så lad den ligge og notér det. Runden fjerner ét
duplikat-mønster, ikke alt hvad der ligner.

**Test:** en ændring i stepperen skal flytte det effektive tal uden en gemning. Det er den
adfærd fundet handler om, og den kan testes uden ViewModel — arket har sin egen lokale tilstand.

## AC4 — grønt

`./gradlew testDebugUnitTest`, `./gradlew assembleDebug` og `./gradlew verifyDesign`, hver for sig.
Tæl med `./gradlew printTestCount` og skriv tallet i `docs/baseline.md`.

`verifyDesign` var grøn ved cut. Er den rød, er det din.

## AC5 — log

`docs/program-builder/owner_decisions.md` og `implementation_log.md`.

Skriv **målingen** med: at ejerens data har alle elleve baselines, at grenen derfor er uopnåelig i
dag, og at den er nåelig før første gemning fordi tabellen ikke seedes. Uden det ser en senere
læser en rettelse uden en fejl.

---

## Fælder

1. **Ingen ny aritmetik.** Findes der uenighed mellem de fire steder ud over den ene elvis, er det
   et fund — ikke noget du afgør.
2. **Seed ikke tabellen.** Det ville være en anden rettelse på et andet niveau, og den er ejerens.
3. **Runden bliver ikke bredere.** `getDefaultTarget`s værdier er ikke til debat her.
4. **Rør ALDRIG telefonen.** Se husreglernes punkt 1.
