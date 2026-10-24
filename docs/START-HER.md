# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via `opencode run` (skill `skriv-brief` §Opencode). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-24 (sen)

- **Stand & Worktrees:** `main` @ denne commit (efter `8354b00`), 14 foran `origin/main`. `redesign` @ `383e7fb` (`E:/ironlog-redesign`), ikke pushet. Agent-worktrees `E:/ironlog-rd2-{a,b,c,d}` (flettet; ryddes efter grøn port, `laeg-agentarbejde-ind` §4).
- **Testtal & Porte:** `redesign` @ `383e7fb`: `tests=1135 suites=111`, `failures=1` (Room-læk i `ProgramBuilderSemanticsTest`), 0 røde goldens efter re-record af 11 (beslutning 15); `assembleDebug`, `designRules`, `checkDesignSync`, `checkAgentRulesSync` grønne. `main` uændret (1101 / 106).
- **Udført 2026-10-24:** runde 2 spor A–D flettet på `redesign` (`cdc17c6`, `712272a`, `7607164`, `458fee0`): 2b auto-sync altid til (beslutning 13), næste dag efter Finish, toggle væk, Advance → `currentWeek`, ark-tekster, Key lifts = periodens bedste (beslutning 14, `c741d30`), `formatSignedKg`, titler, død kode; D3 bundbar 64dp rullet tilbage (`f41b913`). `AGENTS.md:66` læseloft 300k på betalt Flash (`24df9bb`). Retro (`8354b00`).

## Åbent / Næste handling

1. **Room-læk:** `ProgramBuilderSemanticsTest` får `SQLITE_CANTOPEN`/`UncaughtExceptionsBeforeTest` fra en anden testklasse (grøn isoleret, grøn port på `48565df`) → find klassen med ægte Room uden `close()`; mistanke A2 (`WorkoutSessionViewModel.kt` `observeNextDayTemplate`). Kandidat i `docs/redesign/implementation_log.md` (sidste poster). Derefter fuld port → ryd `rd2-*`.
2. **Ejer:** runde 3's scope — kandidaterne i `bash tools/open-items.sh` på `redesign` (ny VM-state fra målbilledet, D3 64dp kræver telefonmåling, `autoSyncTargets` ulæst, PR-05 `slotId`).
3. **Telefonen:** intet installeres uden ejerens ord (RD-R5); backup → gendan i den nye app `[UMÅLT]`.
4. Ikke tegnet i målbilledet: Exercises-fanen, redigeringsark for øvelse, "Change block or week…". Udskudt: struktur (`AnalyticsScreen.kt` uden kaldere), `LocalDate.now()` → injiceret tid.

## Nye fælder

- `testDebugUnitTest` alene sammenligner 0 pixler — også med `--tests "*ScreenshotTest*"`; compare-PNG'er i `app/build/outputs/roborazzi/` kan være fra en ældre kørsel. Brug `verifyRoborazziDebug --tests` (`laeg-agentarbejde-ind` §1.2).
- `ShortNavigationBar` (M3) renderede kun den valgte fane i Robolectric-golden; årsag umålt.
- Gratiskvoten var brugt ved start (429, `retryAfterMs` ≈ 14,5 t) → `-s <id> -m opencode-go/deepseek-v4.1-flash#max`; runde 2's 4 spor kostede ca. $0,25.
- Mutation + `git checkout -- <fil>` sletter ucommittede rettelser i samme fil → commit først.
- Robolectric-tests starter `MyMenuApp` → `SQLITE_CANTOPEN`; UI-tests med mocket VM bruger `@Config(application = Application::class)` (`dd32ee1`).
- `verifyRoborazziDebug` i samme kald som `testDebugUnitTest` får screenshot-tests til at sammenligne → isolerede genkørsler overskriver port-XML'erne; gem fejllisten først.
- Reviewer-rettelser kan bryde compile → compile efter reviewerens commit, før fletning.
- Brief-filer skrives med `Write`, ikke heredoc i Bash.
- `recordRoborazziDebug` kan crashe test-JVM efter PNG'erne er skrevet → `verifyRoborazziDebug printTestCount` bagefter.
- `merge=union` kan efterlade `[ÅBEN]` + `[LUKKET]` om samme post → grep efter dubletter.
