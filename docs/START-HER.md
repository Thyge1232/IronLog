# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via `opencode run` (skill `skriv-brief` §Opencode). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-24 (aften)

- **Stand & Worktrees:** `main` @ denne commit (efter `34f1f8a`), 15 foran `origin/main`. `redesign` @ `dd69ff7` (`E:/ironlog-redesign`), ikke pushet. Ingen agent-worktrees (`rd2-*`, `rd3-*` ryddet).
- **Testtal & Porte:** `redesign` @ `cb381d1`: `tests=1156 suites=113`, `failures=12` = kun goldens (A 10, C 2; `docs/baseline.md` §3); `assembleDebug`, `verifyDesign` kørt i samme port. `main` uændret (1101 / 106).
- **Udført 2026-10-24 (aften):** Room-læk rettet — global `app/src/test/resources/robolectric.properties` (`3e09373`); runde 3 spor A–D flettet på `redesign` (`fefcb33` PR-05 day-scoped AI-patch, `c9307ec` Top set/Back-off + "Block default"/"HIT", `151789c` volumestrip under DateStrip + "Rotation N days", `cb381d1` e1RM-sparkline/delta + Hard sets); plan og fravalg `docs/redesign/implementation_log.md:87-98`. Ejerbeslutning: større spor, ét Gradle-kald pr. gren, mutation kun domæne/VM (`AGENTS.md:66`, `laeg-agentarbejde-ind` §1.2-1.3).

## Åbent / Næste handling

1. **Ejer:** re-record af de 12 røde goldens (runde 3, `docs/baseline.md` §3) — kræver ejerens ord; derefter `recordRoborazziDebug` + `verifyRoborazziDebug printTestCount`.
2. **Ejer:** runde 4's scope (2 store spor) — kandidater i `bash tools/open-items.sh` på `redesign` (fravalg runde 3 `implementation_log.md:98`; nye kandidater A/B/D sidst i filen; AI arver periode/key lifts, beslutning 7).
3. **Telefonen:** intet installeres uden ejerens ord (RD-R5); backup → gendan i den nye app `[UMÅLT]`.
4. Ikke tegnet i målbilledet: Exercises-fanen, redigeringsark for øvelse, "Change block or week…". Udskudt: struktur (`AnalyticsScreen.kt` uden kaldere), `LocalDate.now()` → injiceret tid.

## Nye fælder

- `testDebugUnitTest` alene sammenligner 0 pixler — også med `--tests "*ScreenshotTest*"`; compare-PNG'er i `app/build/outputs/roborazzi/` kan være fra en ældre kørsel. Brug `verifyRoborazziDebug --tests` (`laeg-agentarbejde-ind` §1.2).
- `ShortNavigationBar` (M3) renderede kun den valgte fane i Robolectric-golden; årsag umålt.
- Gratiskvoten var brugt ved start (429, `retryAfterMs` ≈ 14,5 t) → `-s <id> -m opencode-go/deepseek-v4.1-flash#max`; runde 2's 4 spor kostede ca. $0,25.
- Mutation + `git checkout -- <fil>` sletter ucommittede rettelser i samme fil → commit først.
- Robolectric bruger nu `android.app.Application` globalt (`robolectric.properties`); en test, der skal bruge `MyMenuApp`/Hilt, skal sætte det eksplicit.
- `tools/new-worktree.sh` skærer altid fra `main`; spor fra `redesign`: `git worktree add E:/ironlog-<slug> -b agents/<slug> redesign` + kopiér `local.properties`.
- `verifyRoborazziDebug` i samme kald som `testDebugUnitTest` får screenshot-tests til at sammenligne → isolerede genkørsler overskriver port-XML'erne; gem fejllisten først.
- Reviewer-rettelser kan bryde compile → compile efter reviewerens commit, før fletning.
- Brief-filer skrives med `Write`, ikke heredoc i Bash.
- `recordRoborazziDebug` kan crashe test-JVM efter PNG'erne er skrevet → `verifyRoborazziDebug printTestCount` bagefter.
- `merge=union` kan efterlade `[ÅBEN]` + `[LUKKET]` om samme post → grep efter dubletter.
