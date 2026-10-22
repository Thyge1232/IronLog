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

**Hvor tingene ligger:** `app/src/main/java/com/example/mymenuapp/` (`data/local/` Room DAOs/entities · `data/repository/` domæne-repositories · `domain/` ren forretningslogik · `ui/screens/<feature>/` Compose + `@HiltViewModel` · `ui/theme/` tokens · `di/` Hilt-moduler; package er `com.example.mymenuapp`, `applicationId` er `com.example.ironlog`) · `app/src/test/screenshots/` (Roborazzi-goldens) · `.agents/skills/` (SSOT for projektets 17 skills; spejles til `.claude/skills/` via `sync-agent-rules.sh`) · `tools/` (`open-items.sh`, `detect_antipatterns.py`, `new-worktree.sh`, `sync-agent-rules.sh` og alle øvrige scripts).

**Mappestruktur (Argon ejer den og retter afvigelser i samme runde):** repo-roden har kun build-filer og `AGENTS.md`/`DESIGN.md`/`PRODUCT.md`; scripts ligger i `tools/`. `docs/<skærm>/` har kun hovedbøgerne (`owner_decisions`, `implementation_log`, `qa-report`, `review-evidence`) + undermapperne `handoffs/`, `screenshots/`, `dumps/` — ingen løse billeder eller XML. Tværgående komponent-handoffs: `docs/komponenter/handoffs/`. Én mappe pr. skærm (genbrug eksisterende navn). Udtrukne Compose-filer ligger i skærmens egen pakke; fælles komponenter i `ui/components/`. **Kodestruktur:** mappe = `package` (ingen afvigelser); filnavn = `PascalCase.kt` uden mellemrum; `data/` har ingen Compose/ViewModels, `domain/` ingen Android-/Compose-imports (motorer som `AiReportEngine` hører i `domain/`), `ui/screens/<skærm>/` har skærmen, dens ViewModel og udtrukne sektioner, `ui/components/` kun komponenter brugt af ≥ 2 skærme. Argon tjekker strukturen ved hver fletning og retter afvigelser som ren flyt-commit. Agenternes midlertidige filer ligger i scratchpad, aldrig i repoet.

## 2. Skillene

Vælg de relevante skills før enhver opgave, og skriv i rapporten hvilken skill du valgte og hvilke du fravalgte (regel 31). **Skill-kaldet er ufravigeligt:** Argon kalder skillen med `Skill`-værktøjet ved hvert faseskift — før en fletning (`laeg-agentarbejde-ind`), før en brief eller ejerbeslutning omsættes til arbejde (`planlaegning`), før fuld port (`levering-og-efterproevning`), før kontrastpåstande (`ui-measure`), ved overlevering (`overlevering`). At følge en skill "fra hukommelsen" tæller ikke. Hvert svar, der afslutter et faseskift, slutter med linjen `Skills: <valgt> · fravalgt: <navn (grund)>`. Fejler et `Skill`-kald med `Unknown skill`, læses `.agents/skills/<navn>/SKILL.md` direkte fra disk, og det nævnes i rapporten. Supplerende globale Google Android-skills (`jetpack-compose-performance`, `edge-to-edge`, `adaptive`, `styles` samt `android-cli`) bruges ved UI-modernisering og performance-arbejde.

| Skill | Udløses når |
|---|---|
| `planlaegning` | en **plan eller arbejdsordre** skal skrives, opdeles i faser eller opdateres (Argon) |
| `levering-og-efterproevning` | en opgave skal **afleveres eller efterprøves** (leveringskontrakten, de 3 porte, flade-grep i `docs/`) |
| `laeg-agentarbejde-ind` | en **subagent har afleveret**, eller `agents/<slug>`-grene skal efterprøves, muteres og flettes ind på `main` (Argon) |
| `overlevering` | sessionen skal **overleveres** i `docs/START-HER.md` §0 (også ved kontekst ≥ 150k) |
| `ux-review` | en **skærm skal reviewes** (UI, UX og ordlyd i én leverance; aldrig frihånds; Argon) |
| `ui-builder` | en **handoff-specifikation** i `docs/<skærm>/handoffs/` skal implementeres i Compose (`Haze`, `graphics-shapes`, `icons-lucide`; Flash) |
| `ux-qa` | en **implementeret UX-runde** skal verificeres mod diff, kode, `review-evidence.md` og porte (Argon) |
| `domain-builder` | **domænelogik, beregningsmotorer, Room, Flows eller AI-rapporter** skal bygges eller ændres (rører aldrig UI; Flash) |
| `testing` | **unit-, ViewModel- (`Turbine`), UI- eller Roborazzi-tests** skal skrives, rettes, fejlsøges eller optælles (Flash) |
| `ui-measure` | en **påstand om kontrast (WCAG), pixels, padding eller alignment** skal måles frem for skønnes |
| `run-ironlog` | appen skal **bygges, installeres og køres på den fysiske telefon** via ADB med screenshots og UI-dump |
| `holistic-app-review` | **hele softwaresystemet** skal vurderes på tværs af 5 søjler (`docs/system-review/`; Argon) |
| `training-product-review` | appen skal analyseres som **samlet træningssystem** (SFRA, periodisering, decision mapping; `docs/product-review/`; Argon) |
| `compose-component-design` · `compose-state-and-effects` · `compose-ui-testing-patterns` | en **fælles Compose-komponent** designes (slots/modifier), **state/effects** flyttes, eller **små UI-tests** skrives; upstream `chrisbanes/skills@0bd44a0` (Apache-2.0, se `UPSTREAM.md`); underordnet `ui-builder`/`testing` og AGENTS.md |
| `retro` | **sessionen, workflowet, skills, tokenforbrug eller `AGENTS.md`** skal evalueres og rettes i samme tur (Argon) |

## 3. Bindende regler

### Roller, ansvar og nul AI-prosa

- **Brugeren** sætter retning, prioriterer og giver eksplicit `"Go"` før ny implementation.
- **Argon = Claude Opus (orkestrator med ansvar / den ledende session; hovedsessionen i Claude Code er altid Argon)** planlægger (`planlaegning`), briefer, reviewer (`ux-review`, `ux-qa`, `holistic-app-review`, `training-product-review`), efterprøver leverancer (`laeg-agentarbejde-ind`), kører de tre porte sekventielt i hovedtræet og lander på `main`. Den skriver **aldrig** produktionskode eller adfærdsændringer i hovedtråden — kun hovedbøger (`docs/`), kommentarer og bevist død kode (med grep-søgningen citeret). En enkelt lille rettelse, der ikke kan bære en subagent-koldstart, er eneste undtagelse.
- **Pragmatisk før overkompliceret (regel 26):** mindste ændring der opfylder acceptkriteriet. Ingen ekstra parametre, abstraktioner eller hjælpefunktioner til én kalder. Brug projektets importerede biblioteker (`Haze` til glassmorphism/blur, `androidx.graphics:graphics-shapes` til polygoner/morphing, `icons-lucide` til ikoner, `Turbine` til Flow-tests) frem for at kode dem fra bunden. Ingen unødig prosa i UI-copy (undertitler kun når rækkens navn ikke forklarer adfærden).
- **Nul AI-prosa & Kommentar-sanering (0–3 linjer MAX):**
  - **Ingen AI-prosa** i svar, briefs, rapporter, hovedbøger eller kodekommentarer — kun `fil:linje`, målte tal, tabeller og dokumentreferencer (`docs/arkitektur/SKABELONER.md`).
  - **Kodekommentarer skrives kun til agenter — ejeren læser dem aldrig:** udgangspunktet er 0 kommentarer. En kommentar (inkl. KDoc) må kun stå, hvis en agent ellers ville bryde koden: en ikke-indlysende invariant/grænse eller en pointer til en ejerbeslutning (`Se docs/<skærm>/owner_decisions.md #ID`); højst 3 linjer. Ingen forklaring af hvad koden gør, ingen KDoc på selvforklarende API, ingen historik, dagbogsnoter eller "ændret fordi". Er der tvivl, slettes kommentaren.
  - **Løbende kommentar-oprydning og megafil-slankning ved filredigering:** Hver gang en subagent (`Flash`) redigerer en fil, **skal** den i samme commit slette alle kommentarer i den berørte fil, der ikke opfylder reglen ovenfor, og skære resten ned til 0–3 linjer (verificeres med `python tools/detect_antipatterns.py <ændrede-filer>`). Ændrer en UI-builder **> ca. 30 linjer** i en UI-fil `> 1.000 linjer`, udtrækker den i samme gren den ombyggede sektion/komponent (og dens private hjælpere) til en selvstændig fil i samme pakke: **først en ren flyt-commit uden adfærdsændring, derefter UI-ændringen i en egen commit**; `PROJEKTKORT.md` opdateres. Mindre ændringer (tekststrenge, tokens) udløser ingen udtrækning. ViewModels deles kun efter egen plan.
- **Udfordr præmissen med målinger og `fil:linje` (regel 23, 31):** en opgaveseddel eller et tidligere review er en påstand, ikke evidens. Tjek altid `docs/<område>/owner_decisions.md` og koden før du planlægger eller bygger.
- **Én statuslinje pr. faseskift:** når subagenter kører, sendes kun én linje pr. faseskift (startet / afleveret / reviewet / landet); spørger brugeren undervejs, svares med worktree, gren og fremdrift. Ingen tekst mellem rutinekald.

### Grene, subagent-kommunikation og fletning

- **Ét worktree pr. skrivende subagent (regel 18, 19, 19c):** oprettes fra hovedtræet med `bash tools/new-worktree.sh <slug>` på grenen `agents/<slug>`. Bliv i dit eget træ; slet aldrig et træ du ikke selv oprettede.
- **Stram kommunikation via `docs/arkitektur/SKABELONER.md`:**
  - **Brief (`Argon → Flash`, §1):** Maks. **25 linjer**. Giv kun eksakte filstier og linjeintervaller (`Fil.kt:120-160`), aldrig rå kodeblokke eller lange forklaringer i prompten.
  - **Aflevering (`Flash → Argon`, §2 / `levering-og-efterproevning`):** Maks. **30 linjer**. Kun de 4 faste felter (`Løsning` inkl. kommentar-sanering og fravalg, `Konfidens` med kommando og kontrafaktisk linje, `Usikkerheder` / `[UMÅLT]`, `Mandat`).
- **Efterprøvning og review kræver ALTID en NY, FRISK Argon-subagent, der SELV retter småfejl (`laeg-agentarbejde-ind`, `ux-qa`):** Hovedsessionen må **aldrig** flette en `Flash`-leverance (`agents/<slug>`) ind på `main` uden først at spawne en **ny, frisk Argon-reviewer-subagent** (Agent-værktøjet, se *Hvem gør hvad*) med helt ren kontekst i worktreet. Den friske Argon-reviewer inspicerer hele `git diff`, kildefilerne, WCAG-kontrast (`ui-measure`), plads/tekstbredde og `0–3 linjer` kommentar-loft. **Finder den friske Argon-reviewer konkrete fejl (imports, kontrast-tokens, padding/touch-targets, død kode eller kommentarblokke > 3 linjer), retter, verificerer og committer den dem SELV direkte på `agents/<slug>` i samme tur** (frem for at spilde tid og tokens på ping-pong tilbage til `Flash`). Kun ved fundamentalt forfejlet arkitektur afvises grenen.
- **Reviewere fordeles efter målt diff (`git diff --stat main..agents/<slug>`):** grene samles, så hver frisk reviewer får ≤ ~800 ændrede linjer (typisk 2 grene, < ~100k tokens); en gren > ~600 linjer får egen reviewer. Hver gren reviewes stadig mod sin egen diff og committes på sin egen gren.
- **Eksplicitte filstier ved commit (regel 18, 25):** brug aldrig `git add -u`, `git add -A` eller `/commit`-plugins. Kør altid `git diff --cached --name-status` før `git commit`. Ved afvist push: kør `git reflog` før nyt forsøg (regel 19b).

### Subagenter og modeller

- **3-leddet pipeline (Argon Plan → Flash Build → Frisk Argon Review & Fix).** Regler og briefs nævner rollen; modellen står kun i tabellen:

  | Rolle | Model i dag | Startes med | Ansvar |
  |---|---|---|---|
  | **Argon** (hovedsessionen) | Claude Opus (Claude Code) | brugeren | plan, briefs (`≤ 25 linjer`), worktrees, Gradle-porte i hovedtræet, fletning til `main` |
  | **Flash** (builder) | `opencode/deepseek-v4.1-flash-free` (`--variant max`) via opencode v1 mod ejerens server (ejer 2026-10-22). Rammes gratisgrænsen, eller svarer endpointet ikke, går opgaven til Claude Sonnet via Agent-værktøjet (`model: sonnet`, baggrund) — Argon bygger aldrig selv | opencode v1 `--attach` (kommando nedenfor); fallback Agent-værktøjet | al implementering, kommentar-sanering, tests, megafil-opdeling (`ui-builder`, `domain-builder`, `testing`) i eget worktree |
  | **Frisk Argon** (reviewer & fixer) | Claude Opus | Agent-værktøjet (`model: opus`, baggrund) | uafhængig QA (`laeg-agentarbejde-ind`, `ux-qa`); retter og committer konkrete fejl selv på `agents/<slug>` |

- **Opencode-kommandoen (Git Bash):** `opencode run --attach http://127.0.0.1:4096 --dir "E:/ironlog-<slug>" --auto -m <model i dag> --variant max --title <slug> --format json "$(cat <besked.md>)" > <scratch>/oc-<slug>.jsonl` med `run_in_background`. Kræver at ejerens opencode-server kører på `:4096` (`curl -s http://127.0.0.1:4096/doc`); svarer den ikke, spørges ejeren.
  - **Beskeden** (`<scratch>/besked-<slug>.md`) er skillens `SKILL.md` uden frontmatter + briefet (opencode ser ikke samtalen eller `.claude/skills/`).
  - **Ikke `opencode2`:** `--standalone` gik i stå hos gratisniveauet (2026-10-21 22:18, 5 af 5 kørsler), og `--server` mod ejerens server fejler med `UnexpectedStatus` (v2-beta-klient ≠ serverens API).
  - **Følg live:** `python tools/oc-watch.py <scratch>/oc-<slug>.jsonl` (værktøjskald + tekst; Ctrl+C stopper).
  - **`--auto` kun til en skrivende Flash i eget worktree**; aldrig i hovedtræet. Opfølgning med `-s <sessionID>` kun når sessionen har < 100k input-tokens (`opencode export <id>`); ellers ny session med briefet + `git show --stat <commit>` som overlevering (en `-s` på 133k stod stille).
  - **Afleveringen** er den sidste `"type":"text"`-del i jsonl'en. Ingen text-del, eller et svar uden de 4 felter = ikke afleveret; et rate-limit-/kvotesvar udløser Sonnet-fallback med samme brief i samme worktree.
  - **DeepSeek-output er en påstand:** samme friske Argon-review og `compileDebugKotlin` efter fletning som enhver Flash-leverance.
- **Parallelle agenter er udgangspunktet:** ingen grænse på antal samtidige agenter; kun én skriver pr. funktion, hver skrivende agent har eget worktree og egen scratch-fil. Opgaver deles efter filer, så grenene kan flettes uden konflikt. Hver agent skal kunne aflevere under ca. 150k tokens (ét formål, højst ca. 5 trin eller én commit); går en over, halveres den næste lignende opgave.
- **Ingen samtidige Gradle-kørsler (regel 9):** to parallelle `./gradlew` kolliderer på `build/kspCaches` og Kotlin-daemonen. Parallelle builders og reviewers kører **aldrig** Gradle — kun `python tools/detect_antipatterns.py <ændrede-filer>`; Argon kører porten én gang på det flettede resultat. **Efter HVER fletning til `main` kører Argon `./gradlew compileDebugKotlin` før næste fletning** — en gren reviewet uden Gradle er ikke kompileret (2026-10-20: to ukompilerbare fletninger, `42f206d` og CH-01). Ved låst daemon: `./gradlew --stop`.

### Byg, porte og telefonen (2-trins model mod spildtid)

- **2-trins verifikation (`levering-og-efterproevning`, `laeg-agentarbejde-ind`, `testing`):**
  - **Trin 1 — Fast Loop (~5–12 sek., køres ved hvert subagent-trin og del-fletning):**
    1. `python tools/detect_antipatterns.py <ændrede-filer>` (0 antipatterns, 0 kommentarblokke `> 3 linjer`).
    2. `./gradlew testDebugUnitTest --tests "com.example.mymenuapp.<BerørtTest>"` (kun de berørte testklasser; aldrig hele suiten på 105 klasser midt i en runde).
    3. *(Ved UI-ændring på én skærm)*: `./gradlew designRules` + evt. `./gradlew verifyRoborazziDebug --tests "<BerørtScreenshotTest>"`.
  - **Trin 2 — Fuld Port (køres KUN ÉN GANG i hovedtræet ved afslutning af en samlet runde/fase, i ét samlet Gradle-kald):**
    ```bash
    ./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount
    ```
    - `testDebugUnitTest` alene sammenligner 0 pixler (`captureRoboImage` er en no-op uden `verifyRoborazziDebug`).
    - `printTestCount` er eneste gyldige kilde til totalt testtal (`tests`, `suites` ≥ 100, `just now`). En `--tests`-filtreret kørsel må aldrig citeres som total i `docs/baseline.md`.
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
  - Flettekonflikter: `implementation_log.md` flettes automatisk (`.gitattributes` `merge=union`); tjek derefter for dubletter (`[ÅBEN]` + `[LUKKET]` om samme post). Øvrige konflikter: vis kun markørlinjer ±3 linjer, aldrig hele blokke.
  - Ingen vente-loops eller polling, når en task-notifikation, `notify_when_idle` eller en peer-besked dækker samme hændelse.
  - Mål grenens tilstand (`git log main..`) lige før en reviewer spawnes, så scope ikke skal rettes undervejs.
  - Svar til ejeren: status som tabel eller ≤ 6 linjer; ingen gentagelse af tidligere svar.
- **Tokenøkonomi og linjeloft (Argons ansvar):** grep først (`PROJEKTKORT.md` som indeks), læs kun relevante linjeudsnit, og kør `overlevering` ved kontekst ≥ 150k. Aktive filer i `docs/` må aldrig vokse uendeligt — **Argon** har pligt til løbende ved `laeg-agentarbejde-ind` og `overlevering` at flytte lukkede runder, gamle handoffs og ældre testrækker til `docs/arkiv/` (kontrolleres af `bash tools/open-items.sh`):
  - `docs/START-HER.md` ≤ **40 linjer** · `docs/baseline.md` ≤ **50 linjer** (kun de 5 nyeste rækker) · aktive `docs/<skærm>/{owner_decisions,implementation_log,qa-report}.md` ≤ **150 linjer** (kun faste beslutninger + de 2 nyeste runder).

### Dokumentationsflow

- **Luk hovedbogen i SAMME commit som rettelsen (`levering-og-efterproevning`):** enhver åben post i `docs/` opdateres i samme commit med et af de tre faste præfikser (så `bash tools/open-items.sh` kan parse dem): `[ÅBEN]`, `[AUTO-BESLUTTET — kræver ejer-review]` eller `[LUKKET <dato> — <hvorfor>]`. Når en runde eller handoff er lukket, arkiverer Argon den til `docs/arkiv/`.
- **Rundens scope udvides ikke undervejs:** nye fund under bygning skrives som kandidatfund i `docs/<område>/implementation_log.md` og bygges ikke uden ejerbeslutning.

## 4. Det gør vi ikke

Hver linje er en beslutning; detaljerne står i `docs/arkitektur/REGLER-HISTORIK-OG-BAGGRUND.md` og den nævnte skill.

1. **Vi kører aldrig `connectedAndroidTest` / `connectedDebugAndroidTest` mod brugerens telefon** — det afinstallerer appen og sletter træningsdatabasen (regel 3b, `testing`).
2. **Vi afinstallerer aldrig appen fra telefonen for at løse en signeringsfejl** — vi bruger den matchende `debug.keystore` (regel 3, `run-ironlog`).
3. **Vi tænder aldrig TalkBack eller `touch_exploration_enabled` på brugerens telefon** (regel 30, `ux-review`).
4. **Vi overskriver aldrig Roborazzi-goldens for at få `verifyDesign` grøn** — ændrede goldens kræver separat ejerbeslutning (`testing`, `levering-og-efterproevning`).
5. **Vi kalder aldrig UI-arbejde færdigt på `testDebugUnitTest` alene** — den sammenligner 0 pixler; `assembleDebug` og `verifyDesign` skal være grønne, undtagen registrerede redesign-afvigelser i `docs/baseline.md` §3 (`levering-og-efterproevning`).
6. **Vi kører aldrig to fulde `./gradlew`-builds samtidig på samme maskine** (regel 9).
7. **Vi hardcoder aldrig `Dispatchers.IO`/`Default`/`Main` eller `System.currentTimeMillis()`** — de injiceres altid (regel 1, 11, `domain-builder`).
8. **Vi formaterer aldrig tal eller datoer uden eksplicit `Locale.US`/`Locale.ENGLISH`** — og sender aldrig en beregnet `Float` gennem `formatWeight` (regel 28, 29).
9. **Vi bruger aldrig `runTest` eller `advanceUntilIdle()` på `WorkoutSessionViewModel`** (regel 27, `testing`).
10. **Vi committer aldrig med `git add -u`, `git add -A` eller `/commit`-plugins** — kun eksplicitte filstier efter `git diff --cached --name-status` (regel 18, 25).
11. **Vi skriver aldrig hex-farver (`Color(0x...)`), rå `fontSize = N.sp` eller rå `HapticFeedbackType` uden for `ui/theme/`** (`designRules`, `DESIGN.md`).
12. **Vi skriver aldrig et skærm-review frihånds fra screenshots uden at læse koden og følge `ux-review` i begge temaer** (`ux-review`, `ui-measure`).
13. **Vi lader aldrig en `ui-builder`-agent redigere `review-evidence.md` eller merge/slette sit eget worktree** (`ui-builder`, `laeg-agentarbejde-ind`).
14. **Vi citerer aldrig et testtal fra konsoloutput, hukommelse eller en ældre rapport** — kun friskt `./gradlew printTestCount` (`results just now`) og `docs/baseline.md` (`testing`).
15. **Vi påstår aldrig grønne porte eller testtal i en rapport, hvor intet build er kørt** — uverificerede flader mærkes `[UMÅLT]` (`holistic-app-review`).
16. **Vi lukker aldrig et spørgsmål eller et QA-ID i koden uden at opdatere hovedbogen (`[LUKKET ...]`) og arkitekturkortet i samme commit** (`levering-og-efterproevning`).
