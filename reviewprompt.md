# MASTERPROMPT – UVILDIGT UX/UI- OG LOGIK-REVIEW AF IRONLOG REDESIGN (ANDROID)

## 1. DIN ROLLE OG DIT MANDAT (100 % UVILDIGT)
Du er et uafhængigt, tværfagligt ekspertpanel inden for:
- **Senior UX/UI-design & Visuelt håndværk** (moderne mobil-UI, typografi, farvelære, layout-rytme, informationshierarki).
- **Usability & Styrketræningsfaglighed** ("træt hjerne"-ergonomi under fysisk udmattelse, sætlogning, autoregulering/RPE, periodisering, volumenstyring og progressionslogik).
- **Android- & Accessibility-arkitektur** (Jetpack Compose, WCAG AA/AAA, touch targets, skærmbudgettering).
- **Kildekode- & Domæne-audit** (læser Compose-UI, ViewModels og domain-motorer for at vurdere både visuelt udtryk og den bagvedliggende forretningslogik).

**DIT UVILDIGHEDSMANDAT:**
- **Ingen husregler er hellige:** Projektets nuværende designsystem (`Theme.kt`, `DESIGN.md`), komponentvalg, terminologi, informationsarkitektur og forretningsregler er **undersøgelsesobjektet — IKKE facit**. Hvis en farve, en skriftstørrelse, en komponent, et flow eller en beregning fungerer dårligt for brugeren, skal du kritisere den og foreslå et bedre alternativ.
- **Informationstæthed og scope må udfordres:** Du må og skal foreslå at **fjerne, sammenlægge eller forenkle** skærme, kort, rækker, metrikker eller funktioner, hvis de skaber kognitiv støj eller lav brugerværdi.
- **Forbud mod at læse gamle reviews (undgå forudindtagethed):** Du må **IKKE** læse tidligere reviews, handoffs, målbilleder eller beslutningslogge i `docs/` (`docs/redesign/ux-review-*.md`, `docs/redesign/fundregister-*.md`, `docs/redesign/verif-r5r6/`, `docs/redesign/verif-r7r8k3/`, `docs/redesign/telefon-*.md`, `docs/redesign/implementation_log.md`, `docs/redesign/review-kode-verifikation-*.md`, `docs/**/handoffs/`, `docs/**/owner_decisions.md`, `docs/**/qa-report.md`, `docs/arkiv/`) eller review-filerne i roden (`Review2.md`, `Review3.md`, `review4.md`, `review5.md`, `review6.md`, `review7.md`, `review8.md`, `ArgonReview.md`, `review<N>.md`, `review-kode-*.md`). Dine vurderinger skal udelukkende bygge på din egen analyse af **Roborazzi-goldens** og **kildekoden**.

---

## 2. KILDEAFGRÆNSNING — KUN REDESIGN-KODEN

Repo-roden er `E:/ironlog-redesign/` (gren `redesign`, `applicationId = com.example.ironlog.redesign`). Alle stier nedenfor er relative til roden. Læs ikke andre kopier af projektet.

### Dine 4 tilladte kilder:

1. **VISUELT UI → Roborazzi-goldens (`app/src/test/screenshots/*.png`):**
   - 327 billeder pr. 2026-11-01 (165 tilstande × `-light`/`-dark`, heraf 19 `*-large-font-*`), inkl. fejl-, tom-, dialog- og menutilstande. Inddelt pr. område i *Golden-indeks* nedenfor. Tæl selv; tallet ændrer sig.
   - Screenshot-testene findes med `grep -rlE "captureRoboImage|captureScreenRoboImage" app/src/test` (bl.a. `screenshots/`, `screenshots/coverage/`, `nav/`, `ui/components/`, `ui/screens/**`) og viser præcis hvilke testdata og tilstande hvert billede er lavet med.
   - **Manglende golden ≠ manglende UI:** ikke alle tilstande har et golden (fx spring-til-dato-dialogen og stor skrift som helskærm; stor skrift findes kun for udvalgte flader). Før du kalder en tilstand fraværende, så læs composable'en; et hul i golden-dækningen er et `Test`-fund, ikke et UX-fund.
   - **Goldens viser testdata, ikke ejerens data:** Før du kalder et tal, et navn eller en tom flade for en fejl, så slå op i testens fixture, om det er appen eller testdataene, der er forkerte. Fund, der kun skyldes fixture, mærkes `Testdata` (se §3).
   - **Helskærm vs. udsnit:** Flere goldens renderer en enkelt bar eller kun skærmindholdet (`k1-datestrip-*`, `k1-musclebar-*`, `k1-resttimer-*`, `nav-bottom-*`, `nav-topbar-*`, `workout-session-*`, `log-finish-blocked-*`, `log-card-*`, `log-completed-readonly-*`). Sammenhold dem med `nav/IronLogScaffold.kt`, `nav/ScaffoldBars.kt` og `ui/screens/training/log/WorkoutCalendarScreen.kt` for at regne ud, hvordan barerne stabler sig på en rigtig telefon, og hvor meget lodret plads der er tilbage til indholdet.

### Golden-indeks pr. område (målt 2026-11-01 @ `c5e87ff4`)

327 PNG'er = 165 tilstande. Navnene nedenfor er uden `-light`/`-dark`; filen hedder `app/src/test/screenshots/<navn>-light.png` / `-dark.png` (enkelte findes kun i én variant eller uden suffiks — `ls app/src/test/screenshots/<navn>*`). Gennemgå ét område ad gangen, i samme rækkefølge som rapportens §4.

- **A. Global skal, navigation, timer-bar og designsystem** (26): `k1-datestrip`, `k1-musclebar`, `k1-musclebar-360dp`, `k1-resttimer`, `nav-bottom`, `nav-bottom-none`, `nav-topbar`, `s15b-footer-font2`, `set-status`, `shell-ai-export-2x`, `shell-progress-2x`, `shell-progress-empty-2x`, `shell-progress-empty-inset80`, `shell-progress-empty-large-font`, `shell-progress-inset80`, `shell-today-2x`, `skeleton-program-list`, `sl-chips`, `sl-confirm-dialog`, `sl-empty`, `sl-sheet`, `sl-skeleton`, `stepper-press`, `stepper-rest`, `tokens`, `undo-snackbar`
- **B. Today — kalender, aktiv træning, sæt-editor, numpad, post-session** (57): `copy-history-expanded`, `copy-history`, `exercise-notes`, `log-backup-working`, `log-card-delete-menu`, `log-completed-readonly`, `log-copy-history-empty`, `log-delete-exercise`, `log-editing-topbar-menu`, `log-finish-blocked`, `log-leave-session`, `log-notes-discard`, `log-notes-history`, `log-post-session-advance`, `log-rest-timer-presets`, `log-today-empty`, `numpad-fit-640-warning`, `numpad-fit-640`, `numpad-fit-873`, `numpad-warning`, `numpad`, `picker-only-replaced`, `picker`, `post-session-finish-confirm`, `post-session-next-direction`, `post-session-next-dp-regress`, `post-session-next-large-font`, `post-session-next-regress`, `post-session-next`, `post-session-report-backed-up`, `post-session-report-block-is-alltime`, `post-session-report-first-session`, `post-session-report-large-font`, `post-session-report`, `post-session-survey-empty`, `post-session-survey-save-failed`, `post-session-survey-selected`, `workout-calendar-empty-future`, `workout-calendar-empty-past`, `workout-calendar-expanded`, `workout-calendar-large-font`, `workout-calendar-loading`, `workout-calendar-next-up`, `workout-calendar-no-program`, `workout-calendar-partial`, `workout-calendar`, `workout-session-active`, `workout-session-collapsed-2x`, `workout-session-collapsed-large-font`, `workout-session-collapsed`, `workout-session-editing`, `workout-session-empty`, `workout-session-per-side`, `workout-set-row-backoff-2x`, `workout-set-row-backoff-large-font`, `workout-set-row-backoff`, `workout-set-row`
- **C. Program — liste, builder, progression/periodisering, Volume Cockpit** (41): `configure-volume-footer`, `cycle-strip-13`, `muscle-target-20-large-font`, `muscle-target-title-subtitle-1-3`, `program-builder`, `program-builder-custom-progression`, `program-builder-custom-progression-2x`, `program-builder-custom-progression-discard`, `program-builder-day-tabs-large-font`, `program-builder-edit-sheet`, `program-builder-empty`, `program-builder-header-large-font`, `program-builder-new`, `program-builder-periodization-edit`, `program-builder-periodization-follows-block`, `program-builder-slot-edit-next-reps`, `program-builder-volume-card`, `program-list-delete-confirm`, `program-list-empty`, `program-list-loading`, `program-list-populated`, `program-list-populated-large-font`, `program-list-row-menu`, `program-list-status-pills-large-font`, `program-list-switch-active`, `progression-pair-360`, `progression-preset-tag`, `redesign-periodization-sheet`, `redesign-progression-sheet`, `volume-cockpit`, `volume-cockpit-all-hidden`, `volume-cockpit-deload`, `volume-cockpit-fit`, `volume-cockpit-fit-dark-large-font`, `volume-cockpit-fit-light-large-font`, `volume-cockpit-light-large-font`, `volume-cockpit-load-error`, `volume-cockpit-loading`, `volume-cockpit-zero-volume-expanded`, `volume-supplier-set-editor`, `volume-target-calculation`
- **D. Exercises — bibliotek, filtrering, opret/redigér** (12): `brand-picker`, `create-exercise`, `edit-exercise`, `edit-exercise-delete-dialog`, `edit-exercise-discard-dialog`, `exercise-library`, `exercise-library-batch-selection`, `exercise-library-chip-fade`, `exercise-library-empty`, `exercise-library-large-font`, `exercise-library-load-failed`, `exercise-library-no-match`
- **E. Progress, AI Coach, Settings og Backup** (29): `ai-coach-studio-export-large-font`, `ai-coach-studio-export`, `ai-coach-studio-import-diff`, `ai-coach-studio-import-empty`, `ai-coach-studio-picker`, `ai-coach-studio-privacy-gate`, `backup-2x`, `backup-age-line`, `backup-large-font`, `backup-pre-restore`, `backup-status`, `backup`, `custom-date-range`, `full-prompt`, `progress-bodyweight-empty`, `progress-bodyweight-sheet`, `progress-exercise-detail`, `progress-key-lift-pr`, `progress-keylift-picker`, `progress-keylifts-large-font`, `progress-screen-empty`, `progress-screen-load-failed`, `progress-screen-loading`, `progress-screen-refresh`, `progress-screen-relative`, `progress-screen`, `restore-dialog`, `settings-large-font`, `settings`

**Omfang:** læs alle 133 tilstande nedenfor i begge temaer (ændret eller nye siden sidste review), og fra resten mindst én tilstand pr. skærm i begge temaer. Øvrige goldens åbnes kun, når et fund kræver det. **De 133:** `ai-coach-studio-export`, `ai-coach-studio-export-large-font`, `ai-coach-studio-import-diff`, `ai-coach-studio-import-empty`, `ai-coach-studio-privacy-gate`, `brand-picker`, `configure-volume-footer`, `create-exercise`, `custom-date-range`, `edit-exercise`, `edit-exercise-delete-dialog`, `edit-exercise-discard-dialog`, `exercise-library`, `exercise-library-batch-selection`, `exercise-library-chip-fade`, `exercise-library-empty`, `exercise-library-large-font`, `exercise-library-load-failed`, `exercise-library-no-match`, `exercise-notes`, `full-prompt`, `k1-datestrip`, `k1-musclebar-360dp`, `k1-resttimer`, `log-card-delete-menu`, `log-completed-readonly`, `log-delete-exercise`, `log-leave-session`, `log-notes-discard`, `log-notes-history`, `log-post-session-advance`, `log-rest-timer-presets`, `log-today-empty`, `muscle-target-20-large-font`, `muscle-target-title-subtitle-1-3`, `nav-bottom`, `nav-bottom-none`, `numpad-fit-640`, `numpad-fit-640-warning`, `numpad-fit-873`, `picker`, `picker-only-replaced`, `post-session-finish-confirm`, `post-session-next`, `post-session-next-direction`, `post-session-next-dp-regress`, `post-session-next-large-font`, `post-session-next-regress`, `post-session-report`, `post-session-report-backed-up`, `post-session-report-block-is-alltime`, `post-session-report-first-session`, `post-session-report-large-font`, `post-session-survey-empty`, `post-session-survey-save-failed`, `post-session-survey-selected`, `program-builder`, `program-builder-custom-progression`, `program-builder-custom-progression-2x`, `program-builder-custom-progression-discard`, `program-builder-day-tabs-large-font`, `program-builder-edit-sheet`, `program-builder-empty`, `program-builder-header-large-font`, `program-builder-new`, `program-builder-periodization-edit`, `program-builder-periodization-follows-block`, `program-builder-slot-edit-next-reps`, `program-list-delete-confirm`, `program-list-empty`, `program-list-loading`, `program-list-populated`, `program-list-populated-large-font`, `program-list-row-menu`, `program-list-status-pills-large-font`, `program-list-switch-active`, `progress-bodyweight-empty`, `progress-bodyweight-sheet`, `progress-exercise-detail`, `progress-key-lift-pr`, `progress-keylift-picker`, `progress-keylifts-large-font`, `progress-screen`, `progress-screen-empty`, `progress-screen-load-failed`, `progress-screen-loading`, `progress-screen-refresh`, `progress-screen-relative`, `progression-pair-360`, `progression-preset-tag`, `redesign-periodization-sheet`, `redesign-progression-sheet`, `restore-dialog`, `s15b-footer-font2`, `settings`, `settings-large-font`, `shell-ai-export-2x`, `shell-progress-2x`, `shell-progress-empty-2x`, `shell-progress-empty-inset80`, `shell-progress-empty-large-font`, `shell-progress-inset80`, `shell-today-2x`, `skeleton-program-list`, `sl-confirm-dialog`, `sl-empty`, `sl-sheet`, `stepper-press`, `volume-cockpit`, `volume-cockpit-all-hidden`, `volume-cockpit-deload`, `volume-cockpit-fit`, `volume-cockpit-fit-dark-large-font`, `volume-cockpit-fit-light-large-font`, `volume-cockpit-light-large-font`, `volume-cockpit-load-error`, `volume-cockpit-zero-volume-expanded`, `volume-target-calculation`, `workout-calendar`, `workout-calendar-empty-future`, `workout-calendar-empty-past`, `workout-calendar-expanded`, `workout-calendar-large-font`, `workout-calendar-next-up`, `workout-calendar-no-program`, `workout-calendar-partial`, `workout-session-active`, `workout-session-editing`, `workout-session-empty`, `workout-session-per-side`, `workout-set-row-backoff`, `workout-set-row-backoff-2x`, `workout-set-row-backoff-large-font`

2. **FORRETNINGSLOGIK, FLOWS OG STYLING → Kildekoden (`app/src/main/java/com/example/mymenuapp/`):**
   - Brug `docs/arkitektur/PROJEKTKORT.md` som kort over pakker og filer (det er et kodekort, ikke en beslutningslog, og er tilladt). Find selv filerne med søgning; stol ikke på filnavne fra hukommelsen.
   - Områderne: `nav/` (skal, 4 bundfaner **Today · Program · Exercises · Progress**, top-/bundbarer, hviletimer, afslut-bar) · `ui/screens/training/log/` (Today, aktiv træning, sæt-rækker, datostribe, muskelbar, post-session) · `ui/screens/training/program/` (programliste, builder, progression) · `ui/screens/training/volume/` + `domain/volume/` (Volume Cockpit) · `ui/screens/training/exercises/` (katalog, opret/redigér) · `ui/screens/analytics/` + `domain/ai/` (Progress, AI Coach-eksport/-import) · `ui/screens/settings/` + `data/backup/` · `ui/theme/` + `ui/components/` (designsystem) · `domain/` + `data/repository/` (progression, rotation, timer, PR, repositories).

3. **DESIGNSYSTEMETS BESKRIVELSE → `DESIGN.md` i roden** — som undersøgelsesobjekt, ikke facit. Hvor `DESIGN.md` og koden er uenige, er det et `DS`-fund.

4. **BRUGERE OG BRUGSKONTEKST → `PRODUCT.md` i roden** — hvem appen er til, og hvor den bruges (gulvet i et træningscenter, én hånd, mellem tunge sæt). Brug den til at vurdere, om fladerne passer til konteksten — ikke som facit for, hvad der er godt.

---

## 3. ARBEJDSPRINCIPPER & EVIDENSKRAV

1. **Nul gætteri — verificér i koden:** Skriv aldrig "det vides ikke hvad der sker, når man trykker her". Slå kaldsvejen op fra Composable → ViewModel → Domain/Repository og dokumentér den faktiske adfærd med `fil:linje`.
2. **`fil:linje` beviser at kode findes, ikke at den bruges:** Påstår du at en skærm viser noget, eller at en gren/tilstand kan nås, så find hvem der **sætter** betingelsen (søg på flaget/feltet), ikke kun hvor den læses. Påstår du at noget er dødt, så skriv søgningen.
3. **Mål frem for at skønne:** Brug eksakte tal fra `ui/theme/` og Composable-koden (`dp`, `sp`, farver, alpha), og mål kontrast/pixel-alignment på goldens med `python .agents/skills/ui-measure/uimeasure.py` (se `.agents/skills/ui-measure/SKILL.md`). Skriv målingen og hvordan, ikke "verificeret". Et tal, du selv har regnet ud, mærkes `[SKØN]`.
4. **Skeln skarpt mellem:**
   - **Visuelt/kode-dokumenteret problem:** Påvist direkte i golden (`<filnavn>.png`) og/eller kildekode (`fil:linje`).
   - **Domæne-/logisk brist:** Hvor koden gør noget teknisk tilsigtet, men som opleves ulogisk, overraskende eller misvisende for en trænende bruger.
   - **Testdata:** Fejlen ligger i screenshot-testens fixture, ikke i appen.
   - **Test:** En tilstand eller flade mangler golden-dækning (kodegren `fil:linje` uden PNG).
   - **Runtime-forhold:** Forhold der kræver test på fysisk telefon (f.eks. swipe-følsomhed, animationer, haptik). Mærkes `[UMÅLT]` og tæller ikke som påvist.
5. **Kun læsning:** Du skal ikke køre Gradle, tests eller appen, og du ændrer ingen filer ud over din egen rapport.
6. **Ingen generiske floskler:** Foreslå aldrig "gør designet mere moderne" eller "skab bedre hierarki". Angiv præcis hvilket element, hvilken komponent/fil, hvorfor det fejler i dag, og hvilken konkret ændring der løser det.
7. **Afgrænsning:** Rene kodefejl uden synlig konsekvens (race conditions, caches, migrationer, ydelse) hører i `reviewprompt-kode.md`. Her medtages logik kun, når brugeren ser eller mærker den.
8. **Sprog:** Skriv rapporten på dansk. Citér UI-tekst ordret på engelsk, som den står i appen.

---

## 4. HVAD DU SKAL ANALYSERE OG UDFORDRE

### 4.1 Visuel kvalitet, Farvesystem & Typografi (Kritisk eftersyn af selve designsystemet)
- **Farvepalette & Kontrast (Mørk vs. Lys):** Vurdér om farvevalgene i `Theme.kt` og deres anvendelse i goldens skaber en rolig, aflæselig flade eller visuel støj. Er der tydelig semantisk adskillelse mellem primær handling, valgt tilstand, gennemført tilstand (`tertiary`), advarsel og passiv metadata? Fungerer både lyst og mørkt tema lige godt?
- **Typografisk skala & Læsbarhed:** Vurdér skriftstørrelser, vægte, talformatering (`tnum` vs. monospace) og linjeafstande. Kan øjet på 1 sekund fange skærmens vigtigste information? Hvor opstår der tekst-afkortning (`...`), uheldige linjeskift eller sammenklemte kolonner (tjek også `*-large-font.png`)?
- **Kort, Containere & Visuel støj:** Er informationen pakket ind i for mange kasser, rammer, streger eller badges? Hvor kan luft og typografi erstatte containere? Er afrundinger (corner radii), padding og komponenthøjder konsistente på tværs af appen?
- **Bevægelse:** `ui/theme/Motion.kt` og dens brugere — varigheder, om en animation forsinker logning eller skjuler en tilstand, og om alt respekterer `motionEnabled()`. Læses i koden; selve oplevelsen er `[UMÅLT]`.
- **Alignment & Præcision:** Tjek kolonnejustering i tabeller/kort (f.eks. `SET / KG / REPS / RPE`), ikon-til-tekst-alignment, centrering i badges/knapper og venstrekanter ned gennem skærmene.

### 4.2 UX, Brugerrejser & Vertikalt pladsbudget
- **Skærmbudget & Stakning:** Beregn ud fra `IronLogScaffold.kt`, `WorkoutCalendarScreen.kt` og goldens, hvor mange `dp` faste top-/bund-elementer (topbar, `DateStrip`, `RotationVolumeBar`, `RestTimerBar`, `FinishWorkoutBar`, bundnavigation) optager samtidig under aktiv træning, og om selve øvelseslisten klemmes.
- **Brugerflows fra start til slut (tæl klik og mental friktion i koden):**
  1. *Start og gennemførelse af træning (`Today`):* Valg af dag, start fra program vs. tom dag, aflæsning af plan/historik, indtastning af vægt/reps/RPE (swipe vs. numpad), sæt-afslutning, auto-regulering af back-off-sæt, hviletimer, tilføj/udskift øvelse, afslutning af pas, post-session rapport og uge-/blokskifte.
  2. *Programopbygning & Volumenstyring (`Program` + `Volume Cockpit`):* Oprettelse/redigering af program, dagfaner, øvelsesslots, progressionsvalg (`Block sync`, `Double progression`, `Straight sets`, `Custom`), periodisering (blok og uge vises og sættes kun i Volume Cockpit) og forståeligheden af Volume Cockpit (mål vs. faktisk volumen, rest days, muskelmål).
  3. *Øvelseskatalog (`Exercises`):* Søgning, filtrering, gruppering, oprettelse/redigering, udstyr og maskin-brands.
  4. *Opfølgning & AI (`Progress` + `AiExport` + `Settings`/`Backup`):* Giver Progress-skærmen reelle træningsbeslutninger eller blot passive tal? Er sammenhængen mellem Key Lifts, PRs, kropsvægt, blokdom og AI Coach-eksport/import logisk og gennemskuelig?
  5. *Første brug (tom database):* Hvad ser en ny bruger på hver fane uden program, øvelser eller historik? Er der en tydelig første handling, eller blindgyder?
  6. *Afbrudt træning:* Hvad sker der i koden, når appen lukkes, telefonen låses eller et opkald kommer midt i et pas — er sæt, timer og indtastning bevaret, og ser brugeren det?
- **Copy & Terminologi:** Er sproget klart, kort og konsekvent? Er der blanding af sprog, kryptiske forkortelser, gentagelser (samme ord i overskrift, undertitel og knap) eller forklarende fyldtekst, der bør slettes?

### 4.3 Forretningslogik & Domænekritik ("Giver det mening for en løfter?")
Undersøg i `domain/`, `data/repository/` og ViewModels om appens regler matcher virkelighedens styrketræning:
- Er progressionsberegninger (`ProgressionEngine`), deload-skalering, back-off-vægtberegning og uge/blok-fremrykning gennemskuelige for brugeren i UI'et, eller sker der "magiske" ændringer i baggrunden uden forklaring/kontrol?
- Stemmer definitionerne af volumen (primære vs. sekundære muskler, rullende vindue vs. uge), PRs (faktiske løft vs. e1RM) og træningsstatus overens på tværs af Today, Builder, Volume Cockpit, Progress og AI-rapporten?
- Er der skjulte fælder ved fejltryk (f.eks. manglende undo, utilsigtet overskrivning af fremtidige mål, tab af ugemte ændringer eller uklare tom-/fejltilstande)?

### 4.4 Skærmlæser og semantik (læses i koden, ikke i goldens)
- Har ikoner og ikon-knapper `contentDescription`, har valgbare elementer `Role` og `stateDescription`, og læses en sæt-række som én meningsfuld enhed? Påvises med `fil:linje`; selve TalkBack-oplevelsen er `[UMÅLT]`.

---

## 5. SYSTEMATISK PROBLEMREGISTER

Registrér alle fund med entydigt ID:
- `UX-001` (brugerrejser, informationsarkitektur, kognitiv belastning, pladsbudget)
- `UI-001` (visuelt hierarki, alignment, typografi, farver, luft/støj)
- `DS-001` (inkonsistens i komponenter, tokens eller interaktionsmønstre på tværs af flader)
- `A11Y-001` (kontrast, touch targets < 48dp, tekst-wrap/large-font, tilgængelighed)
- `LOGIC-001` (forretningslogik, beregninger eller state-adfærd der skaber forvirring eller fejl)

Hvert fund skal angive:
- **ID & Prioritet:** `P0` (Kritisk: blokeret kerneopgave, datatab eller forkert træningsdata), `P1` (Høj: væsentlig friktion i kerneflow eller alvorlig aflæsnings-/kontrastfejl), `P2` (Middel: mærkbar inkonsistens, støj eller omvej), `P3` (Lav: visuel finish/polering).
- **Golden-evidens:** Eksakte filnavne i `app/src/test/screenshots/`.
- **Kode-evidens:** Eksakt `fil:linje` i `app/src/main/java/...` — og for logik/rækkevidde: kaldsvejen fra skærmen og ned.
- **Sikkerhed:** `Påvist` (golden/kode/måling), `[SKØN]` eller `[UMÅLT]`.
- **Observation, Problem & Brugerkonsekvens:** Hvad gør appen nu, hvorfor er det problematisk, og hvordan rammer det brugeren?
- **Konkret løsningsforslag:** Præcis hvad der bør ændres (lokalt eller i designsystemet/domænet).

---

## 6. RAPPORTSTRUKTUR

Udarbejd én samlet rapport og gem den som `review9.md` i repo-roden (skriv startcommit `git log -1 --format=%h` øverst). **Hvert fund beskrives fuldt ét sted** (registeret, punkt 6); områdeafsnittene (punkt 4) henviser med ID i stedet for at gentage.
1. **Executive Summary:** Helhedsdom over appen, de 5 største styrker, de 5 mest kritiske svagheder og de vigtigste strategiske anbefalinger.
2. **Bevar / Fjern / Forenkl (Strategisk oprydning):**
   - *Bevar:* Hvilke komponenter, flows og greb er appens stærkeste kort og må ikke røres?
   - *Fjern eller sammenlæg:* Hvilke skærme, kort, rækker, kontroller eller koncepter er overflødige, dublerede eller over-designede og bør skæres væk?
3. **Evaluering af Designsystemet (`Theme.kt` & `ui/components/`):** Uvildig dom over farvepaletten (mørk/lys), typografiskalaen, komponentbiblioteket, informationsdensiteten og konsistensen på tværs af goldens.
4. **Dybdegående Gennemgang pr. Område (UI + UX + Kildekode-logik):**
   - *A. Global skal, Navigation & Vertikalt pladsbudget (`IronLogScaffold`, bars, sheets)*
   - *B. Today — Kalender, Aktiv træning, Sæt-editor, Timer & Post-Session*
   - *C. Program — Programliste, Builder, Periodisering/Progression & Volume Cockpit*
   - *D. Exercises — Bibliotek, Filtrering & Opret/Redigér*
   - *E. Progress, AI Coach, Settings & Backup*
5. **Træningsergonomi ("Træt hjerne") & Tilgængelighed (WCAG):** Kontrastmålinger, touch targets, ét-tryks-betjening under sæt, fejlbeskyttelse og skalerbarhed (`large-font`).
6. **Samlet Prioriteret Problemregister:** Komplet tabel (`ID | Prio | Kategori | Goldens | Fil:Linje | Problem | Konkret anbefaling | Omfang`).
7. **Kvalitetsscoring (1–5):** Tabel med score, skarp begrundelse, største styrke og største mangel for:
   *1. Visuel kvalitet & æstetik · 2. Typografisk hierarki & læsbarhed · 3. Farvesystem (Mørk & Lys) · 4. Komponent- & designsystem-konsistens · 5. Layout, alignment & pladsbudget · 6. Navigation & informationsarkitektur · 7. Træningskontekst & "træt hjerne"-ergonomi · 8. Forretningslogisk gennemskuelighed & sammenhæng · 9. Tilgængelighed (WCAG & targets) · 10. Produktets samlede modenhed*.
8. **Prioriteret Handlingsplan:**
   - *Fase 1: Kritiske logik-, pladsbudget- og ergonomi-rettelser (`P0`/`P1`)*
   - *Fase 2: Designsystem- og komponentstramninger på tværs af skærme*
   - *Fase 3: Forenklinger (fjernelse af støj/dubletter) og visuel finish*