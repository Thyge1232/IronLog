<!-- version: 1 -->
# HANDOFF — program-builder · SEED-01: `muscle_group_targets` seedes

Skrevet 2026-08-17. Worktree `agents/seed-targets`, cuttet fra `ux/fase-1` @ `44d720e`.

**Husreglerne gælder:** [`docs/handoff-husregler.md`](../../handoff-husregler.md). Læs dem først.

**Denne handoff er skrevet af byggeren, ikke af `ux-review`.** Der findes ingen reviewer-handoff for
denne opgave, fordi opgaven ikke er et skærmfund — den er en datalags-beslutning ejeren traf
2026-08-17, og ejeren skrev udtrykkeligt at implementeringen skal specificeres i en handoff før den
bygges. Ingen eksisterende handoff er rørt.

**Skill:** `ui-builder` (læst fra disk, `.claude/skills/ui-builder/SKILL.md`).
**Fravalgt:** `ux-review` og `ux-qa` (ingen skærmændring, ingen evidens at hente),
`ui-measure` (intet kontrast-, afstands- eller størrelseskrav i runden),
`run-ironlog` (telefonen røres ikke — se husreglernes punkt 1),
`training-product-review` (fundet er allerede stillet og besluttet; runden bygger, den analyserer ikke).

---

## Ejerens beslutning, ordret

`docs/program-builder/owner_decisions.md`, posten `[2026-08-17]` `muscle_group_targets` seedes
(skrevet i worktree'et `delta-2`; læst derfra read-only, og gengivet her fordi den ikke findes i
dette træ endnu):

> **Ejerens beslutning:** **seed tabellen.** Grenen skal ikke kunne nås af nogen.

> Efter seeding findes tilstanden "muskel uden gemt baseline" ikke, og både grenen og dens
> testgæld bortfalder.

> **Status:** `[EJER-BESLUTTET]` for at det skal ske. **Implementeringen er IKKE udført** — den er
> en selvstændig opgave med mindst tre åbne spørgsmål, som ikke er ejerens at gætte: hvilke værdier
> der seedes, om eksisterende installationer får dem via en migration eller kun friske databaser via
> en Room-callback, og hvad der sker for en bruger med en delvist udfyldt tabel.

Den ældre post `[2026-08-17]` "PR-10 tilsidesætter 2026-08-14-noten" skrev `**Fravalgt:** at seede
tabellen. Det er en anden rettelse på et andet niveau, og handoffen kalder den ejerens.` Den er
**ikke** en beslutning imod: den udskyder til ejeren, og ejeren har svaret. `program-builder-handoff-pr10.md`
fælde 2 (`Seed ikke tabellen`) gælder tilsvarende kun PR-10's egen runde.

Beslutningen mod at røre `getDefaultTarget`s **værdier** står stadig (`pr10`-handoffens fælde 3) og
respekteres: runden læser dem, den definerer dem ikke.

---

## Q1 — Hvilke værdier?

**`getDefaultTarget(muscle)`, kaldt. Ikke kopieret, ikke gentaget som tal.**
`data/models/MuscleGroupTarget.kt:28-34`: BACK 10, CHEST/QUADS/HAMSTRINGS/SHOULDERS 8,
GLUTES/BICEPS/TRICEPS 6, CALVES/CORE 5, FOREARMS 4. Husregel 6.

### Beviset for at det er numerisk neutralt

Det hviler på én linje, `MuscleGroupTarget.kt:58`:

```kotlin
val base = baseline ?: getDefaultTarget(muscle)
```

Sæt `baseline = getDefaultTarget(muscle)`, og de to grene er den **samme værdi**. Alt hvad
`computeEffectiveTarget` gør derefter — `× multiplier`, `Math.round`, `coerceIn(2, 36)` — arbejder
på et identisk `base`. Der er ingen anden vej gennem funktionen.

Det er en udledning, ikke en måling, så den skal måles: AC2 kræver en test der kører alle 11
muskelgrupper mod **hver eneste** rigtige multiplier i `BlockType` (ACCUMULATION 1-4, INTENSIFICATION
1-3, PEAK 1-2, DELOAD, plus `null` og `else`-grenene) og asserterer
`computeEffectiveTarget(m, getDefaultTarget(m), x) == computeEffectiveTarget(m, null, x)`.

### Hvert læsested, efterprøvet enkeltvis

Søgningen er `grep -rn "computeEffectiveTarget\|getDefaultTarget\|getAllTargetsFlow" app/src --include=*.kt`.

| Sted | Hvad den læser | Efter seeding |
| --- | --- | --- |
| `AnalyticsViewModel.kt:397-399` | `computeEffectiveTarget(muscle, baselineMap[muscle], multiplier)` | uændret — `base` er samme tal |
| `WorkoutSessionViewModel.kt:808-810` | samme form | uændret |
| `AiExportViewModel.kt:643-645` | samme form | uændret |
| `ProgramBuilderViewModel.kt:222-224` | samme form | uændret |
| `MuscleTargetEditorSheet.kt:206-207` | `targetsState[muscle] ?: getDefaultTarget(muscle)`, derefter `computeEffectiveTarget` | uændret |
| `MuscleTargetEditorSheet.kt:88` | initial stepperværdi, `currentBaselines[muscle] ?: getDefaultTarget(muscle)` | uændret |
| `MuscleTargetEditorSheet.kt:93` | `isDirty`, samme udtryk på begge sider | uændret |
| `MuscleTargetEditorSheet.kt:146` | "Undo changes", samme udtryk | uændret |
| `AnalyticsViewModel.kt:882` | `targets[muscle] ?: getDefaultTarget(muscle)` hvor `targets` er `_muscleTargets` | uændret — og elvis'en er i forvejen uopnåelig, fordi `_muscleTargets` bygges over `MuscleGroup.entries` |
| `WorkoutSessionViewModel.kt:921` | samme form over `state.muscleGroupTargets` | uændret, samme grund |
| **`AiReportEngine.kt:320-321`** | `baselineTargets[it] ?: muscleTargets[it] ?: 0` | **ÆNDRES.** Se nedenfor |

### Det ene sted seeding IKKE er neutralt

`AiReportEngine.kt:320-321` er den eneste linje i appen der **skelner** mellem "ingen række" og
"gemt værdi", og den gør det med vilje:

```kotlin
val effectiveTargets = (baselineTargets.keys + muscleTargets.keys).associateWith {
    baselineTargets[it] ?: muscleTargets[it] ?: 0
}
```

`baselineTargets` er råmappet fra databasen (`AiExportViewModel.kt:654`, kun gemte rækker).
`muscleTargets` er det **blok-skalerede** map bygget over `MuscleGroup.entries`
(`AiExportViewModel.kt:643-645`), så det har altid alle 11 nøgler og elvis'ens `?: 0` er død.

Konsekvensen i dag, for en muskel **uden** gemt række: dokumentet skriver det blok-skalerede tal
under overskriften `> Baseline weekly targets (before block scaling)`. Målt på BACK (default 10):

| Uge | Multiplier | I dag, uden gemt række | Efter seeding |
| --- | --- | --- | --- |
| Accumulation uge 4 | ×1,50 | `BACK: 15 sets` | `BACK: 10 sets` |
| Peak uge 2 | ×0,40 | `BACK: 4 sets` | `BACK: 10 sets` |
| enhver uge ×1,0 | ×1,00 | `BACK: 10 sets` | `BACK: 10 sets` |

Samme tal fodrer også hver ugelinjes `/ target N (X%)` og `secondaryOnly`-listen
(`AiReportEngine.kt:346-352, 365-369`), så procenterne flytter sig med.

**Retningen er mod korrekthed:** kommentaren over linje 320 beskriver præcis denne fejlform ("the
document said BACK: 12 sets above a table that measured against 11"), og efter seeding matcher
værdien den overskrift der allerede står der. **Men det er en ændring i hvad appen fortæller — her
en sprogmodel, som fabrikat — og den skal derfor stå som `[AUTO-BESLUTTET - Kræver ejer-review]` i
`owner_decisions.md`, ikke ties ihjel som "neutral".**

`AiReportEngine` **rettes ikke** i denne runde. Husregel 5.

---

## Q2 — Migration, Room-callback, eller begge?

**Kun Room-callback (`onCreate`). Ingen migration. Room-versionen bliver stående på 39.**

Tre grunde, i vægtrækkefølge:

1. **En migration rammer ingen.** Målt, ikke antaget: ejerens backup af 2026-08-13
   (`ironlog-backup-2026-08-13.json`, `muscleTargets`) har alle elleve muskelgrupper gemt — citeret i
   `program-builder-handoff-pr10.md` afsnittet "Målt, ikke antaget". `INSERT OR IGNORE` mod den
   tabel ville skrive nul rækker. Der findes én installation, og dens tabel er fuld.
2. **Prisen er ikke nul.** En migration er versionsbump 39 → 40, et nyt `40.json`, en post i
   `ALL_MIGRATIONS` — på en database med 7.799 sæt tilbage til 2024. `docs/baseline.md` beskriver
   allerede hvad et versions-mismatch koster: Room nægter at åbne databasen og appen starter ikke.
   CLAUDE.md regel 20 siger det direkte: en datamigration er "heavier, and on a real training history
   rarely worth it".
3. **Hullet ligger præcis hvor `onCreate` dækker.** Tilstanden opstår kun mellem installation og
   første `SAVE ALL`: arket sender altid alle 11 rækker afsted
   (`MuscleTargetEditorSheet.kt:87-89` fylder `targetsState` over `MuscleGroup.entries`, og
   `:361` gemmer `targetsState.toMap()`), så efter én gemning er tabellen fuld uanset hvad.

**Fravalgt: `onOpen` i stedet for/ud over `onCreate`.** Den ville også genseede efter en gendannelse
(se Q3), men den kører ved hver appstart, og den ville tilføje rækker en bruger lige har gendannet
uden dem — targets ville "komme igen efter en genstart". Det er en adfærd man skal vælge, ikke få.

**Fravalgt: at seede fra `MuscleGroupTargetRepository` ved første læsning.** En læsevej der skriver
er den slags bivirkning der er umulig at finde igen, og den ville køre i hver af de fem
ViewModel-flows der abonnerer på `getAllTargetsFlow()`.

---

## Q3 — Hvad sker der ved en DELVIST udfyldt tabel?

**Seedingen må aldrig kunne overskrive en gemt værdi. Derfor `INSERT OR IGNORE` pr. række — og
IKKE DAO'ens `saveTargets`.**

`MuscleGroupTargetDao.kt:16-17` er `@Insert(onConflict = OnConflictStrategy.REPLACE)`. Kaldt med
alle 11 defaults ville den skrive brugerens egne tal væk. Den er rigtig for det den er til (arket
gemmer altid hele mappet), og forkert for seeding. `INSERT OR IGNORE` er konfliktbeslutningen truffet
pr. primærnøgle: eksisterende `muscleGroup` bliver stående, manglende bliver skrevet.

Under `onCreate` er tabellen tom, så `OR IGNORE` er i praksis overflødig dér. Den står der alligevel,
af to grunde: den gør statement'et rigtigt hvis det senere genbruges (fx af den migration Q2 fravalgte),
og den er den eneste af de tre spørgsmåls svar der kan **testes** — se AC3.

**Sådan kan en delvist udfyldt tabel opstå efter `onCreate`, og hvad runden gør ved det:**

`BackupRepository.kt:66-77` gendanner ved at `clearMuscleTargets()` og derefter
`insertMuscleTargets(p.muscleTargets)`. En backup taget **før** brugeren nogensinde gemte targets
har en tom `muscleTargets`-liste, og efter gendannelsen er tabellen tom igen — `onCreate` fyrer
aldrig mere.

**Runden lukker det ikke.** Det er en anden fil, et andet område og en anden runde (husregel 5), og
konsekvensen er afgrænset: en tom tabel efter gendannelse betyder præcis dagens adfærd, som
`computeEffectiveTarget` allerede håndterer korrekt. For ejeren er den desuden ikke nåelig — deres
egen backup indeholder alle elleve. Det skrives som kandidatfund i `implementation_log.md`.

---

## Acceptkriterier

### AC1 — Seedingen findes, og den henter sine værdier fra `getDefaultTarget`

Én ny fil i `data/local/` med en funktion der skriver én række pr. `MuscleGroup.entries` med
`weeklyTarget = getDefaultTarget(muscle)`, via `INSERT OR IGNORE`. Ingen tal skrevet af i kilden.

`di/DatabaseModule.kt` kalder den fra en `RoomDatabase.Callback().onCreate(db)` på den `Room.databaseBuilder`
der i dag ikke har nogen `addCallback`.

### AC2 — Neutraliteten er målt, ikke påstået

En test der for **hver** `MuscleGroup` og **hver** multiplier i `BlockType.entries × 1..maxWeeks`
(plus `null`) asserterer
`computeEffectiveTarget(m, getDefaultTarget(m), x) == computeEffectiveTarget(m, null, x)`.

Den skal fejle hvis nogen ændrer den ene gren af `baseline ?: getDefaultTarget(muscle)`.

`MuscleGroupTargetTest`s 9 eksisterende tests dækker funktionen selv. **Gentag dem ikke** — denne
test beviser en relation mellem to kald, ikke at ét af dem regner rigtigt.

### AC3 — En eksisterende værdi overlever seedingen

En test der kører seedingen mod en tabel hvor mindst én række allerede har en værdi der er
**forskellig fra** defaulten, og asserterer at rækken er uændret bagefter, mens de manglende er
kommet til. Det er Q3's svar som assertion.

### AC4 — Nogen når koden

`fil:linje` beviser ikke at seedingen kører. Runden skal derfor bygge **den database
`DatabaseModule` selv leverer** og læse rækkerne ud af den — ikke kalde seed-funktionen direkte og
kalde det bevist. Gør `provideAppDatabase` det ikke muligt fra `test`-kildesættet, skrives det som
`[UMÅLT]` med søgningen der viser hvorfor, frem for en påstand.

**Absolut forbudt:** `connectedAndroidTest` / `connectedDebugAndroidTest`. Se husreglernes punkt 1
og CLAUDE.md regel 3b — kørslen slettede 7.799 sæt 2026-08-12.

### AC5 — Grønt

`./gradlew testDebugUnitTest` og `./gradlew assembleDebug`, hver for sig. `./gradlew verifyDesign`
**kun hvis runden rører UI** — det gør denne ikke, og at den ikke gør det skrives i loggen frem for
at blive antaget.

`./gradlew printTestCount`, og `docs/baseline.md` opdateret med en linje der siger hvad der kom til.

### AC6 — Log

`docs/program-builder/implementation_log.md` med valg **og** fravalg, og
`docs/program-builder/owner_decisions.md` med `AiReportEngine`-ændringen markeret
`[AUTO-BESLUTTET - Kræver ejer-review]`.

---

## Fælder

1. **Rør ikke `getDefaultTarget`s værdier.** De er ikke til debat her — `pr10`-handoffens fælde 3.
2. **Rør ikke `AiReportEngine`.** Ændringen dér er en konsekvens der skal beskrives, ikke en runde
   der skal udvides.
3. **Rør ikke `AiExportViewModel`s to felter (`muscleTargets`, `baselineTargets`).** Det er dem der
   gør linje 320-321's skelnen mulig, og at slå dem sammen er en anden beslutning.
4. **Ingen `saveTargets`/`REPLACE` i seedingen.** Q3.
5. **Ingen versionsbump.** Q2.
6. **Rør ALDRIG telefonen.** Ingen adb i denne runde overhovedet.
