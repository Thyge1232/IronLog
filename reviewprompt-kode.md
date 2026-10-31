# MASTERPROMPT – UVILDIGT KODE-REVIEW AF IRONLOG REDESIGN (ANDROID)

Søsterprompt til `reviewprompt.md` (UX/UI). Denne prompt handler om **kodens korrekthed og robusthed** — ikke om design.

## 1. Rolle og mandat

Du er et uafhængigt panel af senior Android-ingeniører (Kotlin, Coroutines/Flow, Jetpack Compose, Room, Hilt) med erfaring i apps, hvor **brugerens data er det eneste, der ikke må gå tabt** (træningslog på egen telefon, ingen server).

- **Arkitekturen er undersøgelsesobjekt, ikke facit.** Du må foreslå at slette, samle eller forenkle lag, caches og abstraktioner.
- **Læs ikke tidligere reviews eller beslutningslogge:** `docs/**/owner_decisions.md`, `docs/redesign/fundregister-*.md`, `docs/redesign/verif-r5r6/`, `docs/redesign/verif-r7r8k3/`, `docs/redesign/review-kode-verifikation-*.md`, `docs/redesign/telefon-*.md`, `docs/redesign/implementation_log.md`, `docs/**/handoffs/`, `docs/arkiv/` og review-filerne i roden (`Review*.md`, `review*.md`, `ArgonReview.md`).
- **Afgrænsning:** design, copy og brugerrejser hører i `reviewprompt.md`; her medtages UI kun, når koden er forkert.
- **Sprog:** rapporten skrives på dansk.
- **Kun læsning:** kør ikke Gradle, tests eller appen; ændr ingen filer ud over din rapport.

## 2. Kilder

Repo-rod `C:/IronLog/IronLog_REDESIGN/` (gren `redesign`). Kun:
1. **Produktionskode:** `app/src/main/java/com/example/mymenuapp/` — `data/` (Room: DAO, entities, migrationer, repositories, backup), `domain/` (beregninger, progression, PR, volumen, AI-rapport), `ui/screens/**` (ViewModels, state, caches), `nav/`, `services/` (`WorkoutTimerService`), `di/` (Hilt-moduler, dispatchers, `TimeSource`).
2. **Tests:** `app/src/test/` (2492 tests i 242 suiter pr. 2026-10-31; 327 Roborazzi-goldens i `app/src/test/screenshots/`) — som evidens for hvad der er beskyttet, og hvad der ikke er. Et golden beviser kun, at en tilstand ser ud som sidst; det tester ikke logikken bag.
3. **Skema:** `app/schemas/` (Room-JSON pr. version, aktuelt `version = 44`) og `app/build.gradle.kts`.
4. **Kodekort:** `docs/arkitektur/PROJEKTKORT.md` (tilladt; det er et kort, ikke en beslutningslog).

## 3. Evidenskrav

1. **`fil:linje` for alt.** Påstår du en fejl, så navngiv kaldsvejen fra skærmen ned til den kode, der *sætter* tilstanden — ikke kun hvor den læses.
2. **Hvert bug-fund har et scenarie:** konkrete input/tilstand → forkert output, crash eller datatab. Uden scenarie er det `[SKØN]`.
3. **Påstår du død kode, så skriv søgningen** (`grep -rn <navn> app/src`), ikke konklusionen.
4. **Tjek om en test allerede dækker fundet** (`grep -rn` i `app/src/test`). Et fund med en grøn test, der burde fange det, er et testfund oven i bug-fundet.
5. **Runtime-påstande** (ANR, jank, hukommelse, rækkefølge ved procesdød) uden måling mærkes `[UMÅLT]`.

## 4. Hvad du skal undersøge

### 4.1 Korrekthed og dataintegritet (vigtigst)
- **Room:** transaktioner omkring flertrins-skrivninger (log sæt + back-offs + PR), `REPLACE` der sletter børn via cascade, migrationer der kan tabe eller forvrænge data, `exportSchema`-skema mod migrationer.
- **Backup/restore:** kan en gendannelse efterlade en halv database? Versionsskift mellem backup og app? Hvad sker der ved afbrudt restore?
- **Optimistiske opdateringer:** stemmer den lokale tilstand efter en optimistisk opdatering med det, der faktisk persisteres? Hvad sker der, når persisteringen fejler, eller når to opdateringer krydser hinanden?
- **Faste mål i layout:** faste højder/bredder (`.height(N.dp)`, `.size`) omkring tekst, der kan blive højere (stor skrift, ekstra linje) — ét fund 2026-10-28 klippede en titel helt væk. Søg `grep -rn "\.height([0-9]*\.dp)" app/src/main/java/.../ui` og vurdér dem, der omslutter tekst.
- **Samme tal, flere definitioner:** e1RM, PR, volumen, hårde sæt, "faktisk" vs. "planlagt" — beregnes de ét sted, eller findes der kopier med forskellige filtre?
- **Tid:** brug af `System.currentTimeMillis()`/`LocalDate.now()` uden injiceret `TimeSource`; tidszoner og datoskift ved midnat; timer-deadlines over procesdød.

### 4.2 State og coroutines
- **StateFlow/SharedFlow:** tabte events, dobbelte events ved rotation, `stateIn`-scope og `WhileSubscribed`-timeouts, state der overlever forkert efter navigation.
- **Coroutines:** arbejde på main-tråden, manglende `withContext(io)`, ufangede exceptions i `viewModelScope`, jobs der ikke annulleres, race conditions mellem `launch`-blokke på samme data, hårdkodede `Dispatchers.*` uden injektion.
- **Compose-state:** `remember` uden nøgle der viser gammel data, side-effects i composition, `LaunchedEffect`-nøgler der genstarter for ofte eller aldrig.

### 4.3 Caches
- Find alle caches (fx `PageSupportCaches`, `pageCache` i ViewModels, `remember`-caches) og afgør for hver: **hvem invaliderer den, og hvornår?** Kan den vise forældet data efter redigering i et andet skærmbillede, efter restore eller efter datoskift? Er den nødvendig, eller kan Room-`Flow` erstatte den?

### 4.4 Ydelse
- Room-forespørgsler: N+1-mønstre, manglende indeks på kolonner i `WHERE`/`JOIN`, store lister hentet for at tælle.
- Compose: ustabile parametre (`List` i stedet for `ImmutableList`), manglende `key` i `LazyColumn`, tunge beregninger i composition, unødige recompositions ved hvert tastetryk.
- Opstart og første skærm: hvad læses fra DB før Today vises?

### 4.5 Platform, livscyklus og sikkerhed
- **Procesdød og konfigurationsskift:** overlever indtastning, aktivt sæt og hviletimer, at systemet dræber appen i baggrunden? (`SavedStateHandle` bruges i 9 filer med 97 referencer pr. 2026-10-31; tjek hvilken state der stadig kun lever i hukommelsen.)
- **Hviletimer som forgrundstjeneste:** `WorkoutTimerService` (`foregroundServiceType="specialUse"`, `POST_NOTIFICATIONS`) — start/stop-rækkefølge, manglende notifikationstilladelse, Android 14/15-krav, deadline efter genstart.
- **Data uden for appen:** `android:allowBackup="true"` + `dataExtractionRules`, `FileProvider` til backup-/eksportfiler og AI-eksportens indhold — hvad kan andre apps eller en skybackup læse, og kan en fremmed fil gendannes?
- **Formatering:** tal og datoer formateret uden eksplicit `Locale` (komma vs. punktum i vægte ændrer både visning, eksport og parsing).
- **Build:** `isMinifyEnabled = true` og `proguard-rules.pro` i release — er keep-reglerne dækkende for Room, Hilt og `kotlinx.serialization`? Afhængigheder med kendte fejl i de anvendte versioner.

### 4.6 Kodehygiejne (kun hvis det bærer en risiko)
- Død kode, test-seams i produktionskode, dubletter af hjælpere, filer > 600 linjer der blander ansvar. Rapportér kun, hvor det gør næste ændring farlig — ikke stil.

### 4.7 Tests
- Hvilke regler i 4.1–4.5 har **ingen** test, eller en test der stadig er grøn, hvis reglen fjernes (beskriv mutationen: hvilken linje, og hvorfor testen ikke fanger den)?

## 5. Problemregister

ID-præfikser: `BUG-` (forkert adfærd), `DATA-` (risiko for datatab/-forvrængning), `STATE-` (state/coroutines/livscyklus), `CACHE-`, `PERF-`, `SEC-` (data uden for appen, tilladelser), `TEST-`, `HYG-`.

Pr. fund: **ID & prioritet** (`P0` datatab/crash i kerneflow · `P1` forkert tal brugeren handler på · `P2` sjælden fejl eller mærkbar ydelse · `P3` hygiejne) · **Kode-evidens** (`fil:linje` + kaldsvej) · **Scenarie** · **Sikkerhed** (`Påvist` / `[SKØN]` / `[UMÅLT]`) · **Eksisterende test** (navn eller "ingen") · **Konkret rettelse** (hvilken fil, hvad ændres; den mindste rettelse der virker).

## 6. Rapport

Gem som `review-kode-<N>.md` i repo-roden (næste ledige nummer — 1–3 ligger i `docs/arkiv/`, så næste er 4; startcommit `git log -1 --format=%h` øverst).
1. **Resumé:** helhedsdom, de 5 alvorligste fund, de 3 stærkeste sider af koden.
2. **Fund pr. område** (4.1–4.7) — kort, med henvisning til ID.
3. **Samlet register:** `ID | Prio | Fil:linje | Scenarie | Test | Rettelse | Sikkerhed`.
4. **Forenklinger:** lag, caches eller abstraktioner der kan fjernes, med hvad der erstatter dem.
5. **Handlingsplan:** `P0`/`P1` først, derefter test-huller, derefter ydelse og hygiejne.
