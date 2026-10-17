# HANDOFF — analytics · PR-04: en udfaldsdom for hele blokken

Skrevet 2026-08-15. Egen fil, ikke en ny version af `analytics-handoff.md`.

Worktree `agents/block-outcome`, cuttet fra `ux/fase-1` @ `517ac2c`. Baseline: **738** tests.

---

## Baggrund

Appen har en dom om **planen** program-bredt (`PlannedVolumeSummary`,
`ProgramBuilderScreen.kt:2489`) og en dom om **udfaldet** pr. øvelse
(`detectStagnation`, `AnalyticsRepository.kt:493`, kaldt ét sted:
`AnalyticsViewModel.kt:981`).

Den mangler en dom om udfaldet **program-bredt**. Beslutningen *"virker blokken — videre,
eller om?"* er klassificeret `DELVIST` i deltarapporten, fordi løfteren skal bladre gennem
hvert løft og integrere dommene i hovedet.

## Det du skal vide, før du designer noget selv

**Der findes allerede en program-bred `stagnationLevel`** — `comparePeriods`
(`AnalyticsRepository.kt:559-599`) beregner den på tværs af alle øvelser, og
`AnalyticsRepositoryTest` har **ti** assertions på den.

**Brug den ikke.** Dens 1RM-halvdel er `peak1RMInRange(..., exerciseId = null)` (`:576-577`):
den højeste e1RM på tværs af alle løft. Sammenlignet mellem to perioder svarer det til at
spørge *"flyttede mit tungeste løft sig"* — er dødløft det tungeste, svarer dødløft for hele
programmet. Volumenhalvdelen er ærlig; udfaldshalvdelen er det ikke.

Feltet har i dag **nul læsere** i produktionskoden (`grep -rn "stagnationLevel" app/src/`:
seksten hits — to definitioner, to tilskrivninger, én kommentar, ti tests).
**Rør det ikke i denne runde.** Hverken kobl det til eller slet det; skriv det i
`implementation_log.md` som en åben post, så det kan afgøres for sig.

## Ejerens beslutning, 2026-08-15

> **"Tæl løftene"**

Valgt frem for at koble `comparePeriods` til, frem for kun volumensiden, og frem for en
designrunde.

Formen er altså: **"4 af 6 løft i fremgang, 1 står stille, 1 tilbage."** Samme statistik som
i dag — `detectStagnation` — bare kørt over programmets løft frem for kun det valgte.

**Det er en konstatering, ikke en foreskrivning.** Ejerens stående regel fra 2026-08-14:
*dommen konstaterer stagnation på øvelsesniveau og anbefaler ikke deload.* En optælling
adlyder den reglen præcist — den siger hvad der er sket pr. løft og overlader slutningen til
løfteren. **Skriv ikke "deload anbefalet", "overvej en pause" eller nogen anden handling.**

---

## AC1 — hvilke løft der tælles

**Alle distinkte øvelser i det aktive programs slots.** Ikke kun det valgte, ikke kun
hovedløft.

- Det aktive program: `ProgramDao.getActiveProgram()` (`:247`) eller
  `getActiveProgramFlow()` (`:25`) — vælg efter hvad flowet omkring dig allerede har, og
  hent det **ikke** en gang til hvis `AnalyticsViewModel` har det.
- Derfra: workout days → exercise slots → distinkte `exerciseId`.
- **Filtrér ikke på `ProgressionEngine.isMainLift`** (`:144`). Det prædikat findes for
  progressionsmekanik — hvem der får back-off-sæt — ikke for hvad der udgør programmet. Et
  accessory der falder i tre uger er stadig et signal om blokken.

**Er der intet aktivt program, findes dommen ikke.** Ingen linje, ingen pladsholder. Samme
regel som `formatRecency` (`TrainingProgramListScreen.kt:98-101`) og PR-12's linje: fravær af
data får ikke sin egen tekst.

## AC2 — hvad der tælles

For hvert løft: `detectStagnation(exerciseId, weeks = period.weeks, expectVolumeDrop = inDeload)`.
**Samme to argumenter som det eksisterende kald** (`AnalyticsViewModel.kt:981-985`) — perioden
kommer fra skærmens vælger, og deload-flaget fra `_activeBlockType`. Bruger du andre, dømmer
den program-brede linje på et andet vindue end kortet ved siden af.

`StagnationReading.insufficient()` returneres når der er under to punkter i det seneste vindue
eller intet ældre baseline-vindue (`AnalyticsRepository.kt:521-522`). **Løft uden grundlag
tæller hverken i tælleren eller nævneren.**

Det gør nævneren til *"løft der kunne bedømmes"*, ikke *"løft i programmet"* — og de to tal
er forskellige, når et program lige er lagt om. **Linjen skal derfor bære nævneren**, så
"4 af 6" ikke læses som "4 af programmets 6 løft" når programmet har ni.

Kunne intet løft bedømmes: ingen linje.

## AC3 — teksten

En linje, en konstatering. Forslag:

> `Block: 4 of 6 lifts progressing, 1 flat, 1 down`

**Tegntallet skal måles, ikke skønnes.** `ReadinessAdvisor`s budgetter er 35 for headline og
115 for detail og er testhåndhævede, netop fordi to strenge allerede er truncated usete
(`verdictFor` KDoc `:43-54`). Find det budget der gælder dér hvor du placerer linjen, mål den
længste realistiske streng, og skriv målingen i loggen.

Kategorierne kommer fra `StagnationStatus`. **Læs enum'et og brug dets faktiske værdier** —
skriv ikke tre kategorier af hukommelsen. Er der flere end tre meningsfulde tilstande, så
afgør om de skal slås sammen i teksten, og skriv valget ned.

## AC4 — hvor den lander `[AUTO-BESLUTTET - Kræver ejer-review]`

**Coach's Corner** (`AnalyticsScreen.kt:1847`, kaldt `:421`), som en selvstændig linje under
den eksisterende dom.

Begrundelse: det er appens dom-flade, og en anden dom-flade ved siden af ville splitte
dem. **Risikoen er scope-forveksling** — kortets eksisterende dom taler om den *valgte
øvelse*, denne taler om *programmet*. De to må ikke kunne læses som samme udsagn.

Løs det i ordlyden, ikke med en overskrift: `"Block:"`-præfikset i AC3 findes præcis derfor.
Kan du ikke få det til at læse entydigt inden for tegnbudgettet, **så skriv det i loggen som
en indvending frem for at presse teksten** — placeringen er markeret som ejer-review netop for
at kunne rulles tilbage billigt.

`CoachCornerCard` er ikke rørt siden FGC-01 og bærer testhåndhævet ordlyd. **Rør ikke den
eksisterende doms tekst.**

## AC5 — prisen, som skal måles

`detectStagnation` kører tre forespørgsler pr. løft: `getCompletedSetsSince(...).first()` og
to `getVolumeForExerciseInRange`. Ved tyve løft er det tres forespørgsler, hver gang
`loadInsights` kører — og den kører ved hvert periodeskift.

**Mål det.** Log tiden for hele løkken på et realistisk antal løft, og skriv tallet i
`implementation_log.md`.

- Er det ubetydeligt: lad det stå, og skriv at det er målt.
- Er det mærkbart: **optimér ikke på fornemmelse.** Beskriv hvad der ville hjælpe (én batch-query
  frem for N × 3 er det oplagte) og lad det være en egen runde. En forkert optimering her ville
  ramme det tal `detectStagnation` allerede er omhyggeligt bygget til at holde konsistent med
  styrkekurven.
- Kør løkken på IO-dispatcheren, som `loadInsights` allerede gør (`AnalyticsViewModel.kt:948`),
  og overvej `coroutineScope { map { async { … } } }` — men kun hvis målingen kalder på det.

## AC6 — tests

Optællingen skal være en **ren funktion**, testbar uden ViewModel — samme form som
`WellnessSignal`, `ReadinessAdvisor` og `FormGapCalculator`. Tag en liste af readings ind og
giv tælleren ud; hentningen bliver i ViewModel'en.

- Alle løft i fremgang.
- Blandet, med mindst ét af hver kategori.
- Løft uden grundlag falder ud af **begge** tal.
- Intet løft kan bedømmes → ingen linje.
- Tom liste, og ét enkelt løft.
- Tegnbudgettet på den længste streng, som de øvrige domme har det.

## AC7 — grønt, hver for sig

`./gradlew testDebugUnitTest` og `./gradlew assembleDebug`, begge grønne. Tæl testene ved at
**parse XML-attributterne** i `app/build/test-results/` og skriv tallet i `docs/baseline.md`.

## Fælder

1. **Rør ikke telefonen.** Ingen adb, og **aldrig** `connectedAndroidTest` — den afinstallerer
   appen og slettede ejerens fulde træningshistorik 2026-08-12 (7.799 sæt tilbage til 2024).
   CLAUDE.md regel 3b. Fejler en installation, er det beskyttelse, ikke en forhindring.
2. **Ingen deload-anbefaling.** Stående ejerregel. Optællingen konstaterer.
3. **Ingen ny definition af stagnation.** `detectStagnation` og `evaluateStagnationStatus` er
   dem der findes. Regel 14.
4. **Ingen ny skærm, intet nyt databasefelt, ingen migration.**
5. **Efterprøv at noget når din kode.** Denne uges dyreste fejl (SWP-01) var en funktion bag et
   flag ingen satte — seks grønne tests over en gren der ikke kunne nås. Når linjen er bygget,
   så find kaldsvejen fra skærmen og ned og skriv den i loggen.

## Log

Valg og fravalg i `docs/analytics/owner_decisions.md` og `implementation_log.md`. Fravalgene
er: at koble `comparePeriods.stagnationLevel` til, at filtrere på hovedløft, og at lade løft
uden grundlag tælle med i nævneren.

**Commit ikke uden at blive bedt om det.**
