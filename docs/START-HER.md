# Start her — læs før du rører noget

Skrevet 2026-08-13. Denne fil findes fordi projektet flyttede samme dag, og fordi
enhver agent starter uden samtalens kontekst. Alt der kun blev sagt, findes ikke.

---
---

## 0. Status ved sessionsskifte, 2026-08-19

**Læs dette afsnit først. Det er hvor processen står, ikke hvad den handler om.**

### Grenene

`ux/fase-1` er integrationsgrenen og er merget til `main`. Begge er synkrone med origin. Der er
**ingen agent-worktrees og ingen agent-grene** — 43 lokale blev slettet 2026-08-19, hver med nul
commits der ikke allerede lå på `main`. Elleve fjerngrene under `origin/agents/` står tilbage;
også de er merget, og de kan slettes uden tab.

Opret et nyt træ med `bash tools/new-worktree.sh <slug>`. Gør det ikke i hånden — se afsnit 7 i
`AGENTS.md` → "Rundens gang" → Værktøj frem for hukommelse for hvorfor.

### Beslutningskøen er tom

Alle `[AUTO-BESLUTTET]`-poster er lukket på tværs af alle skærme. Det gælder også BK-Q1 og BK-Q2 i
`docs/settings/`, som var overset i en hel dag. Kør `bash tools/open-items.sh` frem for at læse én
mappe og konkludere.

**Tre ting venter stadig på ejeren eller på telefonen**, og ingen af dem kan lukkes fra kode:

| Punkt | Hvor | Hvorfor den er åben |
| --- | --- | --- |
| Analytics `Q4`, `Q5` | `docs/analytics/qa-report.md` | To efter-billeder mangler; striben er kun set ved 8 fliser i lyst tema |
| `A17`s TalkBack-ordlyd | `docs/ai-studio/qa-report.md` | Verificeret i accessibility-træet, aldrig hørt |
| `BK-Q3`, `BK-Q4` | `docs/settings/owner_decisions.md` | Bevidst udskudt, ikke glemt |

### Hvad der ændrede sig i arbejdsgangen samme dag

Læs `AGENTS.md` før du planlægger — de fire afsnit hedder nu "Hvor tingene bor", "Agent-modellen", "Luk hovedbogen i SAMME commit" og "Værktøj frem for hukommelse". Kort:

- **Alle tre porte, hver gang** — `testDebugUnitTest`, `assembleDebug` OG `verifyDesign`. Den
  sidste er den eneste der sammenligner goldens, og de tre styrende filer var uenige om den
  indtil nu.
- **Luk hovedbogen i samme commit som rettelsen.** Det er dagens dyreste lektie, målt fem gange.
- **`bash tools/open-items.sh`** svarer på "hvad er åbent" på tværs af alle skærme.
- **Rangorden ved konflikt** mellem de fire regelfiler står nu skrevet.

### Det næste stykke arbejde

**Efterprøvet i kilden 2026-08-19.** De to skærmes forskelslister stod som ni åbne punkter;
**otte af dem var lukket** uden at statuslinjen fulgte med. Verifikationen med hver enkelt søgning
står appendet nederst i de to `qa-report.md`. Det der er tilbage:

1. **`modelsheet-loggings` er helt lukket.** Alle fem forskelle. `S5`/`AC5` — den sidste, som denne
   fil selv kaldte åben — blev skrevet om i **handoff v3 den 13. august**, med det uopfyldte
   restpunkt navngivet i klartekst. Ingen skal bygge en midnats-rekomposition, og ingen skal skrive
   AC'et om; begge dele er gjort.
2. **`modelsheet-program-builder`** — én forskel plus ét evidenskrav, begge på enheden: AC2's
   optagelse af Configure Volumes liste rullet til bunds, og
   `dump-autosyncrow-efter-tryk-runde3.xml` til AC6. Skærmen har fortsat nul dumps.
3. **`postsessionsheet-metrics` er i Runde 2** i worktreet `agents/postsession-runde2`, på fire
   optagelser ejeren hentede 2026-08-19. Runden lukkes på **Roborazzi-goldens**, ikke på nye
   device-billeder — skærmen har allerede fire: `post-session-report-{light,dark,backed-up,
   first-session}.png`.

Kandidatfundet om **Configure Volume og `footerTopEdge()`** er ikke det denne fil hidtil sagde.
Arket mangler ikke en modifier: `MuscleTargetEditorSheet.kt:344` har slet ingen fodbjælke —
knapperne er en almindelig `Row` i indholdsstrømmen uden `Surface` og uden `shadowElevation`,
mens de tre andre ark er `Surface(shadowElevation = 8.dp).footerTopEdge()`. Der findes en
plausibel grund (muskellisten scroller i sin egen 450dp-boks, så intet glider ind under rækken),
men den står ingen steder. **Ejerens beslutning, ikke en byggeopgave.**

## 1. Hvor du er

Projektet ligger nu på `C:\IronLog\`. Det lå indtil 2026-08-13 under
`C:\Users\thyge\OneDrive\Skrivebord\123\IronLog`. **Den gamle sti findes ikke mere.**
Har du en instruks, et script eller en note der peger derhen, er den forældet — ret den
frem for at genskabe mappen.

```
C:\IronLog\
    repo\                         <- hovedtræet. Gren: ux/fase-1. Integration + ejeren.
    training-product-review\      <- gren: agents/training-product-review
    readiness-tone\               <- gren: agents/readiness-tone
```

Alle tre er rigtige git-worktrees af samme repo. **`git worktree list` er facit, ikke denne
liste** — den er nu blevet forældet to gange, og en agent der stoler på den frem for på
kommandoen, leder efter en mappe der ikke findes.

**Opdateret 2026-08-14.** De seks agenttræer der stod her — `analytics`, `program-builder`,
`ai-studio`, `modelsheet-loggings`, `modelsheet-program-builder` og `settings` — er slettet fra
disk. **Deres grene lever stadig**, både lokalt og på origin, så intet arbejde er tabt: et slettet
worktree er en fjernet arbejdsmappe, ikke en fjernet gren. Skal du tilbage i en af dem, er det
`git worktree add C:\IronLog\<navn> agents/<navn>` og derefter `local.properties` kopieret ind fra
`repo\`, som er gitignoreret og maskinspecifik.

Et nyt træ **cuttes fra `ux/fase-1`**, ikke fra `origin/main` eller fra en søstergren. Det er
integrationsgrenen, og en forældet base er præcis det der efterlod `projekt-visibility-check` 193
commits bagud — se afsnittet nedenfor.

`projekt-visibility-check\` stod her indtil 2026-08-13 og findes ikke mere. Dens brugbare
halvdel — fire skærme der lukker åbne paneler ved scroll — blev skrevet af på toppen som
`8d51f5c` frem for merget, fordi grenen var 193 commits bagud og kaldte en viewmodel-metode
der siden var slettet. Grenen er væk fra origin; commit'en er bevaret som tagget
`arkiv/projekt-visibility-check`.

## 2. Arbejd i DIN worktree, ikke i `repo\`

Det er hele pointen med opsætningen, og den er ikke kosmetisk.

Indtil 2026-08-13 kørte alle agenter i ét arbejdstræ. Det gik galt to gange på én time,
i hver sin retning: en agents `git commit` tog en andens filer med, fordi et arbejdstræ
har **ét index** — og et `git push` publicerede en andens commits, fordi det har **én
gren**. Begge agenter fulgte reglerne i CLAUDE.md korrekt. Reglerne var ikke nok, fordi
problemet ikke var disciplin men delt tilstand.

Din worktree har sit eget index og sin egen gren. Så længe du bliver i den, kan du ikke
komme til at committe eller publicere en andens arbejde.

**Find din:** `git worktree list`, og gå til den der matcher din opgave. Er der ingen,
så spørg ejeren frem for at arbejde i `repo\`.

## 3. Regler du ikke kan gætte dig til

**Hvem gør hvad, og med hvilken skill, står i `AGENTS.md` under "Agent-modellen".** Læs den før du
planlægger — den er den eneste fil der ejer rollerne og rækkefølgen, og uden den udleder
hver session dem forfra. Rækkefølgen er: `AGENTS.md` → denne fil
→ `docs/arkitektur/PROJEKTKORT.md` → din skill.

`CLAUDE.md` i roden af din worktree er autoritativ og skal læses. Den følger med
checkouten, så den er der allerede. Fire ting derfra er værd at fremhæve, fordi de hver
især har kostet noget rigtigt:

- **Kør ALDRIG `connectedAndroidTest`.** Den afinstallerer appen bagefter og slettede
  ejerens fulde træningshistorik 2026-08-12 — 7.799 sæt tilbage til 2024. Regel 3b.
- **Rør ikke telefonen uden at spørge.** Den er ejerens fysiske enhed med rigtige data.
  Capture er læsning og er ok; tryk, scroll og navigation er ikke.
- **Kør både `testDebugUnitTest` og `assembleDebug`** efter enhver ændring i
  produktionskode. Unit-tests kompilerer kun `test`-kildesættet og beviser intet om
  ressourcer, manifest eller pakning.
- **Kør ikke to `./gradlew` samtidig på maskinen.** Separate worktrees fjerner
  cache-kollisionen, men ikke at tolv kerner skal deles. Tre samtidige builds er loftet
  her.

## 4. Efter et træk fra en anden agent

Grenene divergerer med vilje. Det er en fordel lige indtil de skal samles igen.

Merges tilbage til `ux/fase-1` sker i `repo\`, og **inspicér diffen før du stoler på
den** — CLAUDE.md regel 2 findes fordi en skødesløs merge her engang slettede en hel
værktøjsmappe uden at nogen opdagede det før længe efter.

## 5. Hvad der er i gang lige nu

| Skærm | Status |
| --- | --- |
| `ai-studio` | Runde 1 implementeret, alle 11 ID'er lukket. Mangler måling på efter-screenshots af A3 og A6, og kontrastmåling af den nye deaktiverede chip. Se `docs/ai-studio/`. |
| `analytics` | Se `docs/analytics/`. |
| `program-builder` | Se `docs/program-builder/` — flyttet fra `docs/screens/` 2026-08-13. |
| `create-exercise`, `exercise-library`, `logging` | Handoffs findes, se de respektive mapper. |

**Alle skærmmapper hedder nu det samme:** `docs/<skærmnavn>/` i lowercase kebab-case.
`docs/screens/` findes ikke mere. Peger noget på den, er det forældet.

### Produktreviewet, 2026-08-14

Ved siden af skærmrunderne kører en analyse af appen som ét system:
`docs/product-review/`. Den er ikke en UX-runde og skriver aldrig kode — den spørger om
featurene hænger sammen, og hvor feedback-loopet knækker.

Nyeste er `2026-08-14-product-review-delta.md`. **Læs den før du kalder noget manglende** —
men læs den som den dagbog den er: rapporten er en dateret opgørelse og opdateres ikke
bagud, så dens statusfelter er allerede overhalet. Sådan står det ved dagens slutning:

| Lukket siden deltaet blev skrevet | Hvordan |
| --- | --- |
| `PR-09` | `ReadinessTone.ERROR` → `WARN`, ingen ordlyd rørt |
| `FGC-01` | Form Gap-**grafen** fjernet, tallet beholdt. A10 markeret SUPERSEDED |
| `PR-03` | `WellnessSignal` bygget; wellness kan nu blokere `fatigueContradicted` |
| `PR-12` | Sidste præstation når swap-mode — i **loggens** `QuickExercisePickerSheet`, ikke i biblioteket. Se `SWP-01` nedenfor |
| `PR-11` | `weeklySets` og `estimatedTonnage` slettet fra `ProgramDao` |
| `SWP-01` | Bibliotekets swap-mode begravet, PR-12's linje flyttet til loggens picker |
| `MB-01` | På en maskine erstatter mærket ordet "Machine" i swap-arket |
| `PR-04` | Blokkens udfald som optælling af løftene, i Coach's Corner |

**`SWP-01` er værd at læse, også hvis du aldrig rører de skærme.** PR-12 blev bygget, testet med
seks grønne tests og merget — bag en gate der aldrig kunne være sand. `ExerciseLibraryScreen`s
`isSwapMode` afhang af nøglen `swapping_planned_id`, som ingen skriver. Fejlen var at koden blev
efterprøvet i kilden og ikke i sin kørselsvej. **Efterprøv derfor ikke bare at en gren findes,
men at noget når den** — `grep` efter hvem der *sætter* flaget, ikke kun hvem der læser det.
`docs/exercise-library/handoffs/exercise-library-handoff-swap-path.md` bærer hele forløbet.

**`PR-10` er lukket** af `a1d1423` — `ProgramBuilderViewModel.kt:223` kalder nu
`computeEffectiveTarget`, som lægger default'en ind *før* multiplieren. Alle ni kaldsteder
går gennem den ene definition.

Fundets forudsætning blev afgjort i koden, ikke mod data, og svaret var ikke det man gik ud
fra. Spørgsmålet var om nogen muskel overhovedet kan mangle en baseline. Det kan de, og på
ejerens telefon gjaldt det formentlig dem alle: `seedMuscleGroupTargets` skriver én række pr.
muskel, men **kun i `onCreate`**, og `MIGRATION_12_13` oprettede tabellen tom for databaser
der allerede fandtes. Ejerens base går tilbage til 2024, så den fik ingen rækker — de opstår
først når man selv gemmer i target-editoren. Antagelsen om at fundet ikke bed i praksis holdt
altså ikke; det bed på hver muskel der aldrig var redigeret i hånden.

**`comparePeriods.stagnationLevel` er afgjort 2026-08-19: den bliver liggende, som den er.**
Ejerens valg, og evidensen bag det er værd at have, så den ikke bliver genrejst hver runde.
Feltet SÆTTES to steder (`AnalyticsRepository.kt:348` og `:582`) og LÆSES ingen steder i
produktionskode — den sidste læser forsvandt da Exercise-fanen fik ét reading til at fodre
både ordet, prosaen og de to delta-fliser, og kommentaren på `AnalyticsViewModel.kt:1030`
forklarer hvorfor: fallbacken skiftede statistik præcis i den tilstand hvor data er tyndest.
En sletning ville være sikker — `evaluateStagnationStatus` bruges uafhængigt af
`detectStagnation` på `:543`, så intet ville blive forældreløst — men ti tests i
`AnalyticsRepositoryTest` beskriver feltets adfærd, og ejeren har valgt at beholde begge dele.
**Rejs den ikke som et fund igen.**

**PR-04's placering er OK 2026-08-19 — og var allerede lukket.** Denne linje sagde indtil nu at
den stod `[AUTO-BESLUTTET]` og manglede et efter-screenshot. Begge dele var forældet: placeringen
i Coach's Corner blev **omgjort 2026-08-17 af `#BTB-01`**, hvor dommen flyttede til Whole Body som
sit eget kort og `Block:`-præfikset udgik. Tilbagerulningen kostede præcis den ene `if`-blok og
den ene parameter posten havde forudsagt — første gang `[AUTO-BESLUTTET]`-køen faktisk fangede
noget. Ejeren har nu bekræftet den nuværende placering. **Analytics har ingen åbne
ejerbeslutninger tilbage.**

**`settings` havde to, og de blev overset indtil 2026-08-19** — BK-Q1 (ordlyden når en backup
ikke kan verificeres) og BK-Q2 (fuld typet afkodning, allerede afgjort på en måling). Begge er
nu godkendt af ejeren. **Hele `[AUTO-BESLUTTET]`-køen er dermed tom på tværs af alle skærme.**

To punkter i `docs/settings/owner_decisions.md` står stadig under "Ikke besluttet", og de er
udskudt med vilje, ikke glemt: **BK-Q3** — hvad en import skal gøre ved en ældre `dbVersion`;
feltet skriver det rigtige tal og har fortsat ingen læser. **BK-Q4** — ejerens fil af 2026-08-13
findes kun i repareret form ved siden af originalen.

**Læs køen på tværs af ALLE skærme, ikke én mappe.** Netop den fejl gjorde at settings-posterne
blev rapporteret som "ingenting tilbage" en hel dag: `grep -rn "AUTO-BESLUTTET - Kræver"
docs/*/owner_decisions.md` er søgningen, og et hit i prosa er ikke det samme som et i en
Status-linje.

`2026-08-14-ejersvar.md` bærer ejerens svar på de spørgsmål rapporten stillede; en beslutning
der kun er sagt, findes ikke for dig.

`reach_sweep.py` i repoets rod finder logik der beregnes og aldrig når UI. Den er en
**kandidatliste, ikke evidens** — efterprøv hvert hit i kilden. Rapporten forklarer hvorfor
den regel står der: et fund blev engang skrevet, testet og committet på en udledning ingen
havde efterprøvet, og måtte rulles helt tilbage.

## 6. Én ting der ikke er løst

Captures i `docs/*/screenshots/` er PNG, men flere af dem er **konverteret fra JPG**, og
en konvertering gendanner ikke det JPEG smed væk. Det er efterprøvet: fire punkter probet
i både den gamle JPG og den nye PNG gav identiske værdier.

Skal du måle pixels, så hent nye med `adb exec-out screencap -p` direkte fra enheden — og
spørg ejeren først, jf. punkt 3. En konverteret fil ser ud som om kravet er opfyldt uden
at være det.
