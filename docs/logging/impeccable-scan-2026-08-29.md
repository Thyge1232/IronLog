# Impeccable Native Audit — LOG-skærmen (IronLog)

- **Skærm:** LOG (bundfane 2, `startDestination`) — `WorkoutCalendarScreen` + `WorkoutSessionScreen` + ark
- **Dato:** 2026-08-29
- **Metode:** Kode-niveau audit (read-only). Ingen enhed, ingen build, ingen ADB, ingen screenshots.
- **Reference:** `audit.native.md` + `android.md` (impeccable), `Theme.kt` som token-facit, `IronLogScaffold.kt` (chrome), `WorkoutTimerService.kt` (perf/adaptiv kontekst).

---

## Audit Health Score

| # | Dimension | Score | Key Finding |
|---|-----------|-------|-------------|
| 1 | Accessibility | **3** | 8sp `IronLogLabelMicro` i datostriben + ingen Reduce Motion-håndtering; ellers forbilledlige labels/roller/touch targets |
| 2 | Performance | **4** | Virtualiserede lister m/ stabile keys, injicerede dispatchers, page-cache m/ eviction; eneste fodnote: picker-søgning uden debounce |
| 3 | Appearance & Theming | **4** | Ingen rå hex i LOG-filer; komplet light/dark-schema m/ målte kontrastforhold; semantiske `SignalRole`/`signalPalette` |
| 4 | Platform Conformance | **3** | Klart native (Compose/M3 end-to-end); subtile afvigelser: ubetinget `BackHandler` på aktiv session, Dynamic Color slået fra |
| 5 | Adaptivity | **2** | Ingen size-class/tablet/landskab/foldable-håndtering — strakt telefon-layout; IME + font-scale til gengæld korrekt |
| **Total** | | **16/20** | **Good** |

---

## Platform Conformance Verdict

**Native — ikke en web-port.** LOG-skærmen er uforfalsket Jetpack Compose + Material 3 hele vejen: `NavigationBar`, `ModalBottomSheet`, `AlertDialog`/`DatePickerDialog`, `DropdownMenu`, `SwipeToDismissBox`, `PrimaryTabRow`, `LinearProgressIndicator`, `Scaffold`. Ikke ét iOS- eller web-formet kontrol, ikke ét håndbygget toggle/dialog ud over `SegmentedGridRow` (en `Role.RadioButton`-gruppe, som er M3-idiomatisk frem til M3's egen segmented button). Ikoner er konsekvent Material (`Icons.Default/Outlined/AutoMirrored`). En flydende Android-bruger ville stole på næsten hver skærm.

Tre subtile afvigelser holder dimensionen på 3 frem for 4:

1. **Ubetinget `BackHandler` på aktiv session** (`WorkoutSessionScreen.kt:91-93`) — system-Back hijackes til "jump to today" i stedet for at lade systemet exit'e; på *dagens* side uden ufuldstændige sæt gør Back ingenting (traps brugeren mildt). Forsvarligt som data-beskyttelse, men det er en afvigelse fra "System Back always works".
2. **Dynamic Color er implementeret men slået fra** (`Theme.kt:887` `dynamicColor = false`; `MainActivity.kt:48` sender det ikke) — en forståelig brand-beslutning (signal-paletten overlever ikke wallpaper-tinting), men en afvigelse fra M3's anbefaling uden dokumenteret beslutning.
3. **Notifikationen bruger platform-drawables** (`WorkoutTimerService.kt:251,254-255`: `ic_menu_today`, `ic_input_add`, `ic_media_next`) — off-screen, men et ikon-drift-brud mod den ellers konsekvente Material-symbolik.

---

## Executive Summary

- **Audit Health Score:** **16/20** (Good)
- **Issues:** P0 = 0 · P1 = 1 · P2 = 3 · P3 = 5
- **Top kritiske issues:**
  1. **[P1]** Ingen adaptivitet for tablet/landskab — strakt telefon-layout, ingen size-class (`IronLogScaffold.kt`, hele `log/`-pakken).
  2. **[P2]** Ubetinget `BackHandler` hijacker system-Back på aktiv session (`WorkoutSessionScreen.kt:91`).
  3. **[P2]** 8sp dag-type-label i datostriben (`Theme.kt:306` + `DateStrip.kt:290`).
  4. **[P2]** Picker-søgning re-henter hele øvelsesbiblioteket pr. tastetryk uden debounce (`QuickExercisePickerSheet.kt:154` + `WorkoutSessionViewModel.kt:2328`).
- **Næste skridt:** Kør `$impeccable adapt` (P1), dernæst `harden`/`typeset`/`optimize` (P2), og afslut med `$impeccable polish`.

**Ærlig konklusion:** Dette er en usædvanligt gennemauditeret skærm. Store dele af det, en audit normalt finder, er allerede rettet og — vigtigere — dokumenteret med målt belæg i kommentarerne (kontrastforhold, px/dp-målinger, ejerbeslutninger). De resterende fund er ægte, men små; det største er en hel dimension (Adaptivity), som skærmen simpelthen ikke forsøger at dække endnu.

---

## Detailed Findings by Severity

### P0 — Blocking

Ingen. Intet forhindrer færdiggørelse af logning.

### P1 — Major

**[P1] Tablet/landskab gengiver en strakt telefon-UI**
- **Location:** Hele LOG-pakken; chrome i `nav/IronLogScaffold.kt:443-528` (én `NavigationBar`), set-grid i `WorkoutSessionComponents.kt:538-555` (vægtede kolonner, men ingen bredde-brydning), datostribe `DateStrip.kt` (`BoxWithConstraints` bruges kun til centrering, `DateStrip.kt:122`).
- **Category:** Adaptivity
- **Impact:** På tablet eller landskab strækker bundbaren, set-gitteret og datostriben sig over hele bredden som en forstørret telefon — ingen navigation-rail/drawer, ingen to-panels-udnyttelse, ingen ændret informationsarkitektur. En bruger på en foldable/tablet får en layout der ikke matcher enhedens formfaktor.
- **Guideline:** `android.md` — "Navigation bar (bottom, 3–5 destinations) on compact width; navigation rail or drawer on expanded width. **Never ship a phone bottom-bar untouched on a tablet.**"
- **Recommendation:** Indfør `WindowWidthSizeClass` (compact/medium/expanded) i scaffoldet: navigation-rail ved `medium`/`expanded`; lad set-gitteret og datostriben køre i bredere spalter (eller to-panels) på `expanded`. Mindste levedygtige trin: navigation-rail på `medium`+.
- **Suggested command:** `$impeccable adapt`

### P2 — Minor

**[P2] Ubetinget `BackHandler` på aktiv session hijacker system-Back**
- **Location:** `WorkoutSessionScreen.kt:91-93` (`BackHandler(enabled = true) { if (hasIncompleteSets) showJumpConfirm = true else onGoToToday() }`)
- **Category:** Conformance
- **Impact:** Fra en aktiv (ikke-tom) dag fortolkes system-Back om til "jump to today" i stedet for at lade systemet navigere/exit. På *dagens* side uden ufuldstændige sæt gør Back ingenting — brugeren kan ikke forlade fanen via gestus. Mild trap, modsat `android.md`s "System Back always works / never trap the user."
- **Guideline:** `android.md` — System Back / predictive Back.
- **Recommendation:** Lad `BackHandler` kun være aktiv når der reelt er noget at beskytte (numpad åben / kort ekspanderet — allerede gjort i `WorkoutCalendarScreen.kt:243`), eller når der er ufuldstændige sæt. På en ren tom-i-dag-tilstand skal Back falde igennem til systemets default (exit).
- **Suggested command:** `$impeccable harden`

**[P2] 8sp dag-type-label i datostriben er under læsbarhedsgulvet**
- **Location:** `Theme.kt:306-313` (`IronLogLabelMicro` = `8.sp`); brug i `DateStrip.kt:290` (dag-type), `:299` ("TODAY"), `:307` ("—").
- **Category:** Accessibility
- **Impact:** 8sp er under Material-mindstemålet (~11sp for labels) og under appens egen regel — `Theme.kt:315-317` dokumenterer eksplicit at "12sp is the smallest size that survives distance + glare". Selv ved font_scale 1.3 bliver det kun ~10.4sp. "FULLBODY"-typen på dagen er den tekst, der siger *hvad* der trænes, og den er skærmens mindste.
- **Guideline:** Material type scale / WCAG (læsbarhed); appens eget K13-princip.
- **Recommendation:** Hæv dag-type-labelen til `labelSmall` (11sp) eller `labelMedium` (12sp) og lad cellen vokse (den skalerer allerede med fontScale, `DateStrip.kt:84-88`). Ejeren har dog markeret dette som "standing rule for this screen" — tag beslutningen som `[AUTO-BESLUTTET — kræver ejer-review]` hvis den ændres.
- **Suggested command:** `$impeccable typeset`

**[P2] Picker-søgning re-henter hele øvelsesbiblioteket pr. tastetryk**
- **Location:** `QuickExercisePickerSheet.kt:154-158` (`onValueChange` → `onSearchChange` hver tast); `WorkoutSessionViewModel.kt:2328-2349` (`filterExercisePicker` kalder `getAllExercisesWithPerformance()` forfra hver gang, ingen debounce).
- **Category:** Performance
- **Impact:** Hver tast i "Search exercises..." kører en fuld Room-forespørgsel + in-memory gruppering over alle øvelser. Med et stort bibliotek giver det latens på hovedkilden til hurtig øvelse-valg — præcis dér hvor produktet lover "zero latency".
- **Guideline:** `audit.native.md` — main-thread/scroll-path jank; produktprincip "Gym-Floor Speed".
- **Recommendation:** Debounce søgningen (`debounce(150-250ms)` på `onSearchChange`), og cache den ufiltrerede liste i VM frem for at hente den forfra — `loadExercisesForPicker` og `filterExercisePicker` deler allerede samme kilde og kunne dele én snapshot.
- **Suggested command:** `$impeccable optimize`

### P3 — Polish

**[P3] Reduce Motion respekteres ikke**
- **Location:** `WorkoutCalendarScreen.kt:448-449` (`expandVertically() + fadeIn(tween(150))`), `:724-725` (`slideInVertically`/`slideOutVertically` på numpad); ingen reference til `LocalMotionDurationScale`/`reduceMotion` nogen steder i `main/` (grep-verificeret).
- **Category:** Accessibility
- **Impact:** Brugere med "fjern animationer" slået til får stadig slide/tween-animationer; numpad-sliden er netop den "large slide" `android.md` kræver en crossfade/instant-fallback for.
- **Guideline:** `android.md` — "honor the system Remove animations setting with a crossfade or instant cut."
- **Recommendation:** Gate slide/expand på `LocalMotionDurationScale` (eller `context.settings` animation scale) og fald tilbage til crossfade/instant.
- **Suggested command:** `$impeccable animate`

**[P3] Dynamic Color er implementeret men aldrig aktiveret**
- **Location:** `Theme.kt:885-897` (branch findes), `dynamicColor: Boolean = false` (`Theme.kt:887`); `MainActivity.kt:48` sender kun `darkTheme`, ikke `dynamicColor`.
- **Category:** Theming / Conformance
- **Impact:** Ingen brugerpåvirkning i dag (statisk fallback findes), men M3's Dynamic Color-anbefaling ignoreres uden en skriftlig beslutning. Signal-paletten (`signalPalette`) og den præcise industrielle identitet ville sandsynligvis tage skade af wallpaper-tinting — hvilket er et argument, der bør *stå* et sted.
- **Guideline:** `android.md` — Dynamic Color "where it fits" (statisk fallback påkrævet — som findes).
- **Recommendation:** Dokumentér fravalget i `DESIGN.md`/`owner_decisions.md` (brand-identitet + signal-farver som begrundelse). Ingen kodeændring nødvendig.
- **Suggested command:** `$impeccable document`

**[P3] Stale kommentar: `SetActionPill` påstår 36dp, koden giver 48dp**
- **Location:** `WorkoutSessionComponents.kt:1313-1317` (kommentar "36dp, not the 48dp action height … still 36dp tall") vs. `:1339` (`defaultMinSize(minHeight = 48.dp)`).
- **Category:** Polish (dokumentationsdrift)
- **Impact:** Ingen brugerpåvirkning (koden er korrekt, 48dp). Kommentaren vildleder næste læser til at tro pillen er under touch-target-gulvet.
- **Guideline:** CLAUDE.md regel om at kommentarer bærer *hvorfor* — og skal være sande.
- **Recommendation:** Ret kommentaren til at matche `defaultMinSize(minHeight = 48.dp)`.
- **Suggested command:** `$impeccable polish`

**[P3] Notifikationen bruger platform-drawables, ikke Material-ikoner**
- **Location:** `WorkoutTimerService.kt:251` (`ic_menu_today`), `:254` (`ic_input_add`), `:255` (`ic_media_next`).
- **Category:** Conformance (ikon-drift, off-screen)
- **Impact:** Rest-timerens notifikation er det eneste sted i LOG-flowet, der falder uden for den konsekvente Material-symbolik. Kosmetisk, men et drift-brud mod `android.md`s "Material Symbols".
- **Guideline:** `android.md` — "Icon drift: mixed icon sets."
- **Recommendation:** Skift til egen Material-vektor (f.eks. `Icons.Default.Timer`/`Add`/`SkipNext`) eller et app-eget drawable.
- **Suggested command:** `$impeccable polish`

---

## Patterns & Systemic Issues

1. **Adaptivity er en helt fraværende bekymring — ikke et engangs-fix.** Der er ingen `WindowWidthSizeClass`/`LocalWindowInfo`-brug i hele appen (grep), kun `BoxWithConstraints` til breddemåling. Chrome (`IronLogScaffold`) og alle fire skærme deler samme kompakte antagelse. Det er en systemisk gæld, der gælder hele appen, ikke kun LOG.
2. **"Ejeren har besluttet" bruges som stopklods, men beslutningen lever kun i inline-kommentarer.** `8sp label` ("standing rule for this screen"), Dynamic Color-fravalget, `[AUTO-BESLUTTET — kræver ejer-review]`-wording på post-session (`WorkoutSessionComponents.kt:2175,2319`). Flere af dem mangler en hovedbogs-destination, så beslutningen kan genfindes uden at læse 3.000 linjers kilde.
3. **Kommentar-drift efter intens refaktorering.** Koden er blevet flyttet rundt og hærdet i mange runder, og enkelte kommentarer (SetActionPill 36dp vs. 48dp) hænger tilbage og beskriver en tidligere tilstand. Systematisk, men lav-risiko.
4. **Positivt mønster: hver bug-fix ledsages af en kommentar med *målt belæg*.** Kontrastforhold, px/dp-målinger og kaldsveje er dokumenteret ved fix-stedet (f.eks. `Theme.kt:79-105` DividerHairline, `:421-441` PlaceholderAlpha). Det gør auditten reproducerbar og hæver barren for fremtidige ændringer.

---

## Positive Findings

- **Injicerede dispatchers end-to-end** (`WorkoutSessionViewModel.kt:375-377`, `WorkoutPageLoader.kt:92-93`) — CLAUDE.md regel 1 overholdt; ingen `Dispatchers.IO/Default` i ViewModel/repository-laget.
- **Virtualisering med stabile keys overalt:** `LazyColumn` på sæt (`WorkoutSessionScreen.kt:225`, `key = clientId`), `LazyRow` på datostribe (`DateStrip.kt:176`, `key = toEpochDay`), `LazyColumn` i alle ark.
- **Page-cache med eviction + generation-tæller + præload-stagger** (`WorkoutSessionViewModel.kt:1556-1583`, `1652-1729`, `805-810`) — forhindrer out-of-order-load at overskrive den forkerte dag; `beyondViewportPageCount = 2` matcher ±1-præloadet (`WorkoutCalendarScreen.kt:484`).
- **Optimistiske opdateringer med rollback og overflade-feedback** (`WorkoutSessionViewModel.kt:703-733` — dbSyncError-kanal, der tidligere var skrevet men aldrig læst, nu vist som snackbar).
- **Data-tab-guards:** numpad Back committer pending input (`WorkoutCalendarScreen.kt:243-246`); sheets vetoer scrim-swipe ved dirty state (`WorkoutSessionComponents.kt:1033-1040`, `2714-2722`).
- **A11y-semantik i topklasse:** `Role.RadioButton` + `selectableGroup()` + `heading()` på survey-skalaer (`WorkoutSessionComponents.kt:2901,2915,3024-3028`); `stateDescription`/`contentDescription` på set-log-kontrollen (`:928-937`); beskrivende `contentDescription` på hver redigerbar celle (`:1432-1439`).
- **Ingen rå hex i LOG-filer** (grep `Color\(0x` = 0 hits) — kun `Color.Transparent` og semantiske tokens; farver løses gennem `MaterialTheme.colorScheme` og `signalPalette`.
- **Dark theme er førsteklasses:** komplet `DarkColorScheme` med målte kontrastforhold og tema-bevidste accessors (`TextBlue`, `SelectionBlueOnTint`, `signalPalette.onTint`).
- **Locale-disciplin:** `Locale.ENGLISH/US` overalt; `JumpToDateDialog` overstyrer endda `DatePickerDialog`s to-locale-problem eksplicit (`WorkoutCalendarScreen.kt:805-875`).
- **Testbarhed som princip:** ren logik ekstraheret til top-level `internal` funktioner (`WorkoutPageBuilders.kt`, `PageSupportCaches.kt`, `backupAge`/`capDayTypeLabel`/`groupSessionsByRecency`) med eksplicitte testgrænser.

---

## Recommended Actions

1. **[P1] `$impeccable adapt`** — Indfør `WindowWidthSizeClass` i `IronLogScaffold` (navigation-rail på `medium`/`expanded`) og tilpas set-gitter/datostribe til bredere formfaktorer.
2. **[P2] `$impeccable harden`** — Afgræns den ubetingede `BackHandler` på `WorkoutSessionScreen` til de beskyttelsesværdige tilstande.
3. **[P2] `$impeccable typeset`** — Hæv 8sp dag-type-labelen (eller flyt beslutningen til hovedbogen).
4. **[P2] `$impeccable optimize`** — Debounce + cache picker-søgningen.
5. **[P3] `$impeccable animate`** — Respektér Reduce Motion med crossfade/instant-fallback.
6. **[P3] `$impeccable document`** — Skriv Dynamic Color-fravalget ind i `DESIGN.md`/`owner_decisions.md`.
7. **[P3] `$impeccable polish`** — Ret stale kommentarer + notifikationsikon-drift. (Afsluttende polish-pas.)

---

> Du kan bede mig køre disse én ad gangen, alle på én gang eller i den rækkefølge du foretrækker.
>
> Kør `$impeccable audit` igen efter rettelserne for at se scoren stige.
