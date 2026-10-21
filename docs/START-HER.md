# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via opencode. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-21 (aften)

- **Stand & Worktrees:** `main` @ `9ba6435` (+ denne commit), 37 commits foran `origin/main` (ikke pushet). Ingen aktive worktrees. Rester at slette manuelt: `E:/ironlog-sl-shell` (Filename too long), `E:/ironlog-datestrip`, `E:/sl-misc-review-tmp.txt`.
- **Testtal & Porte:** `compileDebugKotlin` **GRØN** efter hver fletning; målrettede log-/misc-tests grønne; build installeret på telefon. `printTestCount` · `testDebugUnitTest` (fuld) · `assembleDebug` · `verifyDesign` **[UMÅLT]** — +4 tests (`IronLogSheetScreenshotTest`) ikke i `docs/baseline.md`. Mange goldens forventes røde (SL-løft; ejer har besluttet re-record ved slut).
- **Udført 2026-10-21:** opencode/DeepSeek-regler (`01bc798`) · `tools/oc-watch.py` (`d1d24b7`) · ⋮-menuer + Haze-bundbar ejer-verificeret (`3b193a0`) · skills ux-review/ui-builder/ux-qa/ui-measure: målbillede, opgavegennemgang, builder ser sit render, QA "blev det bedre?" (`84660d3`, `a54b8ed`) · SL ux-review 22 captures + målbillede ejergodkendt (`c11ce39`, https://claude.ai/artifact/BXJLoS5e1JsHyqaSp4QTHx) · SL fase A+A2 fælles sheet-/dialogskal (`88e7b76`) · fase B log (`b923e30`), misc (`d62adf9`), program (`e9ed16e`), analytics (`0ea4b43`) · runde 2-grundlag 11 captures (`9ba6435`). Flyttet træning (21.→22.) og cockpit 79/92 = ejerens egne ændringer.

## Åbent / Næste handling

1. Fuld port i ét kald: `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount`; ret røde unit-tests; opdatér `docs/baseline.md` (testtal + antal røde goldens §3).
2. **SL runde 2** (`docs/modalsheets/implementation_log.md` "SL runde 2 — grundlag"): SL-08 `IronLogSelectableRow`, SL-09 søgefelt/chips, `subtitle`-param, mono på ord, dobbelt 12dp + nav-inset på footer-løse sheets, Title Case-rester. Én worktree pr. filgruppe som runde 1; kaldere skal have `@OptIn(ExperimentalMaterial3Api::class)`.
3. Slut-QA på telefon begge temaer (Argon tager efter-billeder; Notes/Swap/Targets kræver en dag med session) → `ux-qa` kontrol 9 → re-record goldens.
4. Kandidatfund: Targets-sheet Cancel uden ændring viser "Discard volume changes?" (`MuscleTargetEditorSheet.kt`); `WorkoutSessionViewModel.kt:433` `LocalDate.now()`; Haze-kontrast fane-label 4,41/4,38:1 (ejer).
5. **På hylden (ejer):** kode-refaktorering (mappe≠package, migrationsnavne, AiReportEngine → domain).

## Nye fælder

- **DeepSeek free-tier giver `403 provider.auth`** midt i kørsler (3 af 5 i dag) → Sonnet-fallback via Agent-værktøjet i samme worktree; genoptag aldrig en opencode-session > ~130k (gik i stå i 5 min).
- `IronLogBottomSheet` har `SheetState` i signaturen → hver kalder skal have `@OptIn(ExperimentalMaterial3Api::class)`; fejlede compile på 4 af 5 grene.
- Opus-subagenter rammer ugegrænsen (nulstilles kl. 22) → genoptag med SendMessage, start ikke nye.
- Parallelle fase B-grene skriver alle i `docs/modalsheets/*.md` → union-løs konflikterne ved fletning.
- Telefon: luk sheets med X, aldrig tilbage-tasten. TalkBack/semantics er ikke et krav (ejer).
