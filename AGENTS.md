# WORKSPACE — INDGANG FOR AGENT (IronLog)

**Denne fil (`AGENTS.md`) er projektets eneste kilde til regler (SSOT) og indlæses universelt.** Beslutningernes grunde, datoer og de historiske regler 1–31 står i `docs/<skærm>/owner_decisions.md`, `docs/<skærm>/implementation_log.md` og `docs/arkitektur/REGLER-HISTORIK-OG-BAGGRUND.md`; her står kun reglerne.

## 1. Indgangen

**Læs `docs/START-HER.md` (tilstanden), derefter denne fil (reglerne), `docs/arkitektur/PROJEKTKORT.md` (koden) og din skill.**

| Dokument | Svarer på | Opdateres |
|---|---|---|
| `docs/START-HER.md` | hvor arbejdet står, aktive worktrees, åbne punkter | ved sessionsslut og før compact (`overlevering`) |
| `AGENTS.md` | de bindende regler | når en regel ændres |
| `docs/baseline.md` | testantal (`printTestCount`), skemaversion, kendte golden-afvigelser | i **samme commit** som testtal eller Room-skema ændres |
| `docs/arkitektur/PROJEKTKORT.md` & `DATAFLOW-OG-RISICI.md` | skærme, ViewModels, DI-graf, repositories/DAOs, dataflows og hotspots | i **samme commit** ved ny/fjernet VM, DAO, repo, migration eller fil >1.000 linjer |
| `DESIGN.md` & `PRODUCT.md` | design-systemet (tokens, K13-typografi, spacing) og produktets rammer | i **samme commit** som tokens i `Theme.kt` (`checkDesignSync`) eller produktscope ændres |
| `docs/<skærm>/owner_decisions.md`, `implementation_log.md`, `qa-report.md` | ejerbeslutninger (inkl. fravalg), kandidatfund, QA-domme og handoffs | åbne poster lukkes i **samme commit** som rettelsen; afsluttede runder arkiveres til `docs/arkiv/` |
| `docs/arkitektur/SKABELONER.md` & `REGLER-HISTORIK-OG-BAGGRUND.md` | faste skabeloner (briefs, aflevering, handoffs, logs, kommentarer) + historiske regler 1–31 | når en skabelon eller nummereret regel tilføjes |

**Hvor tingene ligger:** `app/src/main/java/com/example/mymenuapp/` (`data/local/` Room DAOs/entities · `data/repository/` domæne-repositories · `domain/` ren forretningslogik · `ui/screens/<feature>/` Compose + `@HiltViewModel` · `ui/theme/` tokens · `di/` Hilt-moduler; package er `com.example.mymenuapp`, `applicationId` er `com.example.ironlog`) · `app/src/test/screenshots/` (Roborazzi-goldens) · `.agents/skills/` (SSOT for projektets 18 skills; spejles til `.claude/skills/` via `sync-agent-rules.sh`) · `tools/` (`open-items.sh`, `detect_antipatterns.py`, `new-worktree.sh`, `sync-agent-rules.sh` og alle øvrige scripts).

**Mappe- og kodestruktur:** `docs/arkitektur/PROJEKTKORT.md` §9 (Argon ejer den og retter afvigelser som ren flyt-commit ved hver fletning). Agenternes midlertidige filer ligger i scratchpad, aldrig i repoet.

## 2. Skillene

Vælg de relevante skills før enhver opgave, og skriv i rapporten hvilken skill du valgte og hvilke du fravalgte (regel 31). **Skill-kaldet er ufravigeligt:** Argon kalder skillen med `Skill`-værktøjet ved hvert faseskift — før en fletning (`laeg-agentarbejde-ind`), før en brief eller ejerbeslutning omsættes til arbejde (`planlaegning`), før fuld port (`levering-og-efterproevning`), før kontrastpåstande (`ui-measure`), ved overlevering (`overlevering`). At følge en skill "fra hukommelsen" tæller ikke. Hvert svar, der afslutter et faseskift, slutter med linjen `Skills: <valgt> · fravalgt: <navn (grund)>`. Fejler et `Skill`-kald med `Unknown skill`, eller har sessionen intet `Skill`-værktøj (opencode), læses `.agents/skills/<navn>/SKILL.md` direkte fra disk ved samme faseskift, og det nævnes i rapporten. Supplerende globale Google Android-skills (`jetpack-compose-performance`, `edge-to-edge`, `adaptive`, `styles` samt `android-cli`) bruges ved UI-modernisering og performance-arbejde.

Skill-listen og udløserne er skillenes `description` (Claude Code viser dem; kilde `.agents/skills/*/SKILL.md`). Argon: `planlaegning`, `skriv-brief`, `canvas`, `laeg-agentarbejde-ind`, `levering-og-efterproevning`, `overlevering`, `ux-review`, `ux-qa`, `ui-measure`, `run-ironlog`, `retro`. Flash: `ui-builder`, `domain-builder`, `testing` (+ `compose-*`, underordnet); frisk reviewer: `review-gren`.

## 3. Bindende regler

### Roller, ansvar og nul AI-prosa

- **Brugeren** sætter retning, prioriterer og giver eksplicit `"Go"` før ny implementation; under stående mandat (`docs/redesign/owner_decisions.md` #28/#29) kører køreplanen uden `"Go"` og uden stop.
- **Argon = orkestratoren med ansvar / den ledende session (fra ejer 2026-10-25: DeepSeek i opencode; modellen står i tabellen under *Subagenter og modeller*)** planlægger (`planlaegning`), briefer, reviewer (`ux-review`, `ux-qa`), efterprøver leverancer (`laeg-agentarbejde-ind`), kører de tre porte sekventielt i hovedtræet og lander på `main`. Den skriver **aldrig** produktionskode eller adfærdsændringer i hovedtråden — kun hovedbøger (`docs/`), kommentarer og bevist død kode (med grep-søgningen citeret). En enkelt lille rettelse, der ikke kan bære en subagent-koldstart, er eneste undtagelse.
- **Pragmatisk før overkompliceret (regel 26):** mindste ændring der opfylder acceptkriteriet. Ingen ekstra parametre, abstraktioner eller hjælpefunktioner til én kalder. Brug projektets importerede biblioteker (`Haze` til glassmorphism/blur, `androidx.graphics:graphics-shapes` til polygoner/morphing, `icons-lucide` til ikoner, `Turbine` til Flow-tests) frem for at kode dem fra bunden. Ingen unødig prosa i UI-copy (undertitler kun når rækkens navn ikke forklarer adfærden).
- **Nul AI-prosa & Kommentar-sanering (0–3 linjer MAX):**
  - **Ingen AI-prosa** i svar, briefs, rapporter, hovedbøger eller kodekommentarer — kun `fil:linje`, målte tal, tabeller og dokumentreferencer (`docs/arkitektur/SKABELONER.md`).
  - **Kodekommentarer skrives kun til agenter — ejeren læser dem aldrig:** udgangspunktet er 0 kommentarer. En kommentar (inkl. KDoc) må kun stå, hvis en agent ellers ville bryde koden: en ikke-indlysende invariant/grænse eller en pointer til en ejerbeslutning (`Se docs/<skærm>/owner_decisions.md #ID`); højst 3 linjer. Ingen forklaring af hvad koden gør, ingen KDoc på selvforklarende API, ingen historik, dagbogsnoter eller "ændret fordi". Er der tvivl, slettes kommentaren.
  - **Ved hver filredigering (Flash):** `refactor:`-commit før feature-commitet — kommentarer saneret i hele filen (`python tools/detect_antipatterns.py` → 0), død kode, ubrugte imports; UI-fil > 1.000 linjer og > ca. 30 ændrede linjer → ren flyt-commit først. Detaljer: builder-skillsenes §3. ViewModels deles kun efter egen plan.
  - **Struktur (fil-flyt, package-omdøbning, migrationsnavne):** aldrig parallelt; Argon tager ét strukturpunkt pr. runde, når ingen `agents/`-grene er åbne.
- **Udfordr præmissen med målinger og `fil:linje` (regel 23, 31):** en opgaveseddel eller et tidligere review er en påstand, ikke evidens. Tjek altid `docs/<område>/owner_decisions.md` og koden før du planlægger eller bygger.
- **Én statuslinje pr. faseskift:** når subagenter kører, sendes kun én linje pr. faseskift (startet / afleveret / reviewet / landet); spørger brugeren undervejs, svares med worktree, gren og fremdrift. Ingen tekst mellem rutinekald.

### Grene, subagent-kommunikation og fletning

- **Ét worktree pr. skrivende subagent (regel 18, 19, 19c):** oprettes fra hovedtræet med `bash tools/new-worktree.sh <slug>` på grenen `agents/<slug>`. Bliv i dit eget træ; slet aldrig et træ du ikke selv oprettede.
- **Stram kommunikation via `docs/arkitektur/SKABELONER.md`:**
  - **Brief (§1, §7, §9; skill `skriv-brief`):** kun filstier og linjeintervaller (`Fil.kt:120-160`), aldrig rå kodeblokke; regler og lofter henvises til, gentages ikke.
  - **Aflevering (§2 / `levering-og-efterproevning`; review-dom §8):** kun skabelonens faste felter; lofterne står i skabelonens overskrift.
- **Ingen fletning uden frisk reviewer (`laeg-agentarbejde-ind`, `ux-qa`):** hver `agents/<slug>`-gren reviewes af en NY reviewer-session med ren kontekst (model: *Subagenter og modeller*), der selv retter og committer konkrete småfejl på grenen; kun fundamentalt forfejlet arkitektur afvises.
- **Reviewere fordeles efter målt diff (`git diff --stat main..agents/<slug>`):** grene samles, så hver frisk reviewer får ≤ ~800 ændrede linjer (typisk 2 grene, < ~100k tokens); en gren > ~600 linjer får egen reviewer. Hver gren reviewes stadig mod sin egen diff og committes på sin egen gren.
- **Eksplicitte filstier ved commit (regel 18, 25):** brug aldrig `git add -u`, `git add -A` eller `/commit`-plugins. Kør altid `git diff --cached --name-status` før `git commit`. Ved afvist push: kør `git reflog` før nyt forsøg (regel 19b).

### Subagenter og modeller

- **3-leddet pipeline (Argon Plan → Flash Build → Frisk Review & Fix).** Regler og briefs nævner rollen; modellen står kun i tabellen:

  | Rolle | Model i dag | Startes med | Ansvar |
  |---|---|---|---|
  | **Argon** (hovedsessionen) | `opencode-go/deepseek-v4.1-flash#max` i en interaktiv opencode-session (ejer 2026-10-25; før: Claude Opus i Claude Code). Uden `Skill`-, `Agent`- og `ListAgents`-værktøj: skills læses fra `.agents/skills/<navn>/SKILL.md`, reviewere startes med `opencode run` | brugeren | plan, briefs (`≤ 25 linjer`), worktrees, Gradle-porte i hovedtræet, fletning til `main` |
  | **Flash** (builder) | `opencode-go/deepseek-v4.1-flash#max` på saldoen (Go *Extra Usage*; ejer 2026-10-25), intet loft på parallelle spor; ingen Nemotron (ejer 2026-10-24), ingen Sonnet-fallback (ejer 2026-10-23); Argon bygger aldrig selv | `opencode run` (`skriv-brief`) | al implementering, kommentar-sanering, tests, megafil-opdeling (`ui-builder`, `domain-builder`, `testing`) i eget worktree |
  | **Frisk reviewer** (reviewer & fixer) | Flash-modellen i ny opencode-session (aldrig builderens) på alle grene (ejer 2026-10-25, måling K1); Claude Opus kun når Flash-dommen er selvmodsigende, FAIL, eller grenen ændrer domænelogik uden rød mutation (fra opencode-Argon: ny Flash-session + Argons egen mutation, eller ejeren starter Opus i Claude Code); `opslag` (Haiku) til søgning | `opencode run` (brief §7); Opus via Agent-værktøjet (`model: opus`, baggrund) | uafhængig QA (`laeg-agentarbejde-ind`, `ux-qa`); retter og committer konkrete fejl selv på `agents/<slug>` |

- **Opencode:** kommando, flag, opfølgning med `-s` og afleveringsformat i skill `skriv-brief` §Opencode. Ingen text-del eller et svar uden de faste felter = ikke afleveret; rate-limit → samme session fortsættes med `-s <id>` i samme worktree.
  - **DeepSeek-output er en påstand:** samme friske Argon-review og fulde port efter fletning som enhver Flash-leverance.
- **Parallelle agenter er udgangspunktet:** ingen grænse på antal samtidige agenter; kun én skriver pr. funktion, hver skrivende agent har eget worktree og egen scratch-fil. Opgaver deles efter filer, så grenene kan flettes uden konflikt. Hver agent skal kunne aflevere under ca. 150k tokens; på betalt Flash (`opencode-go/…`, 1M kontekst) ca. 300k, når opgaven skal læse en fil > 1.000 linjer (ejer 2026-10-24). Begge lofter gælder ét formål, højst ca. 5 trin eller én commit og ≤ ~800 ændrede linjer pr. reviewer; går en over, halveres den næste lignende opgave. Spor dimensioneres op mod reviewer-loftet: hellere 2 store spor pr. runde end 4 små (ejer 2026-10-24).
- **Billedtunge reviewere (screenshots):** højst 2 Opus samtidig; flere køres i serie eller på Sonnet (4 parallelle Opus-reviewere ramte sessionsgrænsen og stoppede alle).
- **Ingen samtidige Gradle-kørsler (regel 9):** to parallelle `./gradlew` kolliderer på `build/kspCaches` og Kotlin-daemonen. Builders og reviewers kører **aldrig** Gradle — kun `python tools/detect_antipatterns.py <ændrede-filer>`. **Ét Gradle-kald pr. runde (ejer 2026-10-24):** ingen Gradle pr. gren før review; efter review flettes alle grene, derefter kører Argon fuld port + samlede mutationer i ét kald (`laeg-agentarbejde-ind` §1). Ved låst daemon: `./gradlew --stop`.

### Byg, porte og telefonen (2-trins model mod spildtid)

- **2-trins verifikation (detaljer i `levering-og-efterproevning`):** Fast Loop pr. trin = `detect_antipatterns.py` + `testDebugUnitTest --tests "<BerørtTest>"` (+ `designRules` ved UI). Fuld port **én gang** pr. runde i hovedtræet: `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount`. `testDebugUnitTest` alene sammenligner 0 pixler; kun `printTestCount` er kilde til testtal.
- **Roborazzi-goldens er en port, ikke en fil man bare opdaterer:** en ændret golden i `app/src/test/screenshots/` tæller **aldrig** med i et spors grønne og kræver altid selvstændig ejerbeslutning.
- **Under et besluttet redesign** må `verifyRoborazziDebug` være rød, men kun når afvigelsen står i `docs/baseline.md` §3 (antal røde goldens, målt dato, re-record-betingelse). Alle andre dele af porten skal være grønne; nye røde goldens ud over det registrerede antal blokerer.
- **En kontrol skal måle det, den påstår:** en port citeres kun som grøn, hvis netop den task er kørt i dette build (`START-HER.md` nævner hver port for sig, også `verifyRoborazziDebug`). Før hver kørsel: hvad gør jeg anderledes, hvis den er rød? Er svaret "intet", springes den over.
- **Telefonen er ejerens live træningsdatabase (regel 3, 3b, 20, 21, 30; detaljerne i `run-ironlog`):** kør aldrig `connectedAndroidTest`/`connectedDebugAndroidTest`, afinstallér aldrig appen ved signeringsfejl, tænd aldrig TalkBack, og brug `input swipe X Y X Y 120` + screenshot-verifikation ved Compose-steppere.

### Domæne, arkitektur og præmisser

- **Injicér altid dispatchers og tid (regel 1, 11; `domain-builder`):** brug `@Named("io_dispatcher")`, `@Named("default_dispatcher")` og `@Named("main_dispatcher")` samt `TimeSource`. Rest-timeren persisterer deadlines med `currentTimeMillis()` og tæller ned med `elapsedRealtime()` — byt dem aldrig om.
- **Sprog og talformatering (regel 28, 29):** al UI- og eksportformatering skal bruge eksplicit `Locale.US`/`Locale.ENGLISH` (`Formatters.kt`). Brug kun `formatWeight` til `Double` direkte fra databasen — aldrig til en beregnet `Float` udvidet med `.toDouble()`.
- **Kortlæg alle akser ved forening og graf-grænser (regel 12, 14, 15):** årlig x-akse skal stemme overens mellem graf-kort og ViewModel (`today` injiceres). Forenes to definitioner af et tal, gennemgås samtlige filtre (`null` RPE, `isAutoGenerated`, datovinduer). Ved ændringer i `AiReportEngine` genereres og læses en reel rapport end-to-end.
- **Rækkevidde og sletning:** `fil:linje` beviser kun at kode findes — navngiv altid kaldsvejen fra skærmen og ned (hvem der *sætter* betingelsen, ikke kun hvem der læser den). Før sletning af kode citeres den eksakte `grep`-søgning i loggen.

### Test og tokenøkonomi

- **ViewModel- og Room-testfælder (regel 4, 5, 6, 10, 27; detaljerne i `testing`):** del én `UnconfinedTestDispatcher`, stub hver `Flow` i `init{}`, brug aldrig `runTest`/`advanceUntilIdle()` på `WorkoutSessionViewModel` (brug `scheduler.runCurrent()`), og mock `db.withTransaction` via `mockkStatic` + `secondArg`.
- **Token-disciplin i hovedsessionen:**
  - En skill indlæses én gang pr. session; ved senere faseskift i samme session henvises til den uden nyt `Skill`-kald.
  - Screenshots: beskær til det relevante udsnit (`ui-measure`/PIL) før `Read`; aldrig et helt 1080×2400-billede for at se én komponent.
  - Ingen vente-loops eller polling, når en task-notifikation, `notify_when_idle` eller en peer-besked dækker samme hændelse.
  - Mål grenens tilstand (`git log main..`) lige før en reviewer spawnes, så scope ikke skal rettes undervejs.
  - Svar til ejeren: status som tabel eller ≤ 6 linjer; ingen gentagelse af tidligere svar.
- **Tokenøkonomi og linjeloft (Argons ansvar):** grep først (`PROJEKTKORT.md` som indeks), læs kun relevante linjeudsnit, og kør `overlevering` + `/clear` efter hver landet runde og senest ved kontekst ≥ 120k. Aktive filer i `docs/` må aldrig vokse uendeligt — **Argon** har pligt til løbende ved `laeg-agentarbejde-ind` og `overlevering` at flytte lukkede runder, gamle handoffs og ældre testrækker til `docs/arkiv/` (kontrolleres af `bash tools/open-items.sh`):
  - `docs/START-HER.md` ≤ **40 linjer** · `docs/baseline.md` ≤ **50 linjer** (kun de 5 nyeste rækker) · aktive `docs/<skærm>/{owner_decisions,implementation_log,qa-report}.md` ≤ **150 linjer** (kun faste beslutninger + de 2 nyeste runder).

### Dokumentationsflow

- **Luk hovedbogen i SAMME commit som rettelsen (`levering-og-efterproevning`):** enhver åben post i `docs/` opdateres i samme commit med et af de tre faste præfikser (så `bash tools/open-items.sh` kan parse dem): `[ÅBEN]`, `[AUTO-BESLUTTET — kræver ejer-review]` eller `[LUKKET <dato> — <hvorfor>]`. Når en runde eller handoff er lukket, arkiverer Argon den til `docs/arkiv/`.
- **Skriv aldrig noget to gange; én kilde pr. fakta, kun det der bruges (ejer 2026-10-22, 2026-10-23, 2026-10-24):** et faktum skrives ét sted i `docs/`, `AGENTS.md` eller en skill — også i briefs, skabeloner og svar; andre steder henviser med `fil:linje` (linjeinterval ved lange dokumenter). En eksisterende post lukkes eller rettes frem for at skrive en ny. Fravalg dokumenteres kun, hvis en agent ellers ville bygge det. Intet dokumenteres, som ingen agent eller ejer læser.
- **Rundens scope udvides ikke undervejs:** nye fund under bygning skrives som kandidatfund i `docs/<område>/implementation_log.md` og bygges ikke uden ejerbeslutning.

## 4. Det gør vi ikke

Forbuddene om telefonen, goldens, Gradle, dispatchers/tid, `Locale`, `WorkoutSessionViewModel`-tests, `git add -u/-A`, testtal og hovedbøger står i §3. Derudover:

1. **Vi skriver aldrig hex-farver (`Color(0x...)`), rå `fontSize = N.sp` eller rå `HapticFeedbackType` uden for `ui/theme/`** (`designRules`, `DESIGN.md`).
2. **Vi skriver aldrig et skærm-review frihånds fra screenshots uden at læse koden og følge `ux-review` i begge temaer** (`ux-review`, `ui-measure`).
3. **Vi lader aldrig en `ui-builder`-agent redigere `review-evidence.md` eller merge/slette sit eget worktree** (`ui-builder`, `laeg-agentarbejde-ind`).
