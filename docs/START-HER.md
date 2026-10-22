# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via opencode v1 `--attach` (`AGENTS.md`). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-22 (nat)

- **Stand & Worktrees:** `main` @ `34bdfc1` (+ denne commit), 48 commits foran `origin/main` (ikke pushet). 5 aktive SL runde 2-worktrees, ingen flettet:
  - `E:/ironlog-sl2-analytics` `26fdd29` — afleveret; frisk Opus-review A kørte ved overlevering (ucommittede rettelser i træet).
  - `E:/ironlog-sl2-library` `274deae` + `E:/ironlog-sl2-log` `5d59bae` — afleveret; frisk Opus-review B kørte (ucommittede rettelser i library).
  - `E:/ironlog-sl2-program-volume` `0721d5f` — hovedopgave committet; R2-PV2 (Targets-header + dirty-flag + test) kørte på DeepSeek (`oc-sl2-pv2.jsonl`), ucommittet.
  - `E:/ironlog-sl2-scaffold` `235ba64` — afleveret (DeepSeek); afventer review C.
  - Rester at slette manuelt: `E:/ironlog-sl-shell`, `E:/ironlog-datestrip`, `E:/sl-misc-review-tmp.txt`.
- **Testtal & Porte:** fuld port 2026-10-21 på `ec0f051`: **1059 tests / 106 suites**, 0 unit-fejl, `assembleDebug` + `designRules` grønne, **66 / 70 goldens røde** (`docs/baseline.md` §3). Runde 2-grene: Gradle **[UMÅLT]**.
- **Udført:** fuld port + baseline (`ec0f051`) · runde 2-plan (`4ef21bf`, udvidet `435490c`) · briefs med linjeintervaller (`e4dec67`) · reviewere fordeles efter diff (`01fd13d`) · Flash via `opencode --attach :4096` (`34bdfc1`) · r1-før-billeder Notes/Swap/Targets + 7 øvrige (`94fd38a`, `3ffe0eb`) · `.claude/settings.local.json` slukker ubrugte connectors/skills (ejer).

## Åbent / Næste handling

1. Hent resultat fra review A (analytics), review B (library+log) og R2-PV2: `git -C E:/ironlog-sl2-<x> status --short` + `log main..HEAD`. Ucommittede rettelser uden aflevering → ny frisk reviewer på samme gren.
2. Review C (frisk Opus): `sl2-program-volume` + `sl2-scaffold` (diff målt med `git diff --shortstat main...agents/<slug>`, ≤ ~800 linjer).
3. Flet én gren ad gangen → `./gradlew compileDebugKotlin` efter hver; union-løs `docs/modalsheets/implementation_log.md`.
4. Fuld port én gang; opdatér `docs/baseline.md` (testtal, røde goldens ≤ 70 + nye fra runde 2).
5. Efter-billeder `r2-*-dark` + lyst tema på telefonen (`run-ironlog`) mod `docs/modalsheets/screenshots/r1-*` → `ux-qa` kontrol 9 → re-record goldens (ejer).
6. Kandidatfund (`implementation_log.md` [ÅBEN]): Title Case uden for R2 ("Delete Day", "Progression Strategy…", grid-chips, "6 Exercises"), mono på ord i cockpit (`VolumeCockpitScreen.kt:536-600`), `SheetState` i signatur, `WorkoutSessionViewModel.kt:433` `LocalDate.now()`, Haze-kontrast 4,41:1.
7. **På hylden (ejer):** kode-refaktorering (mappe≠package, migrationsnavne, AiReportEngine → domain).

## Nye fælder

- `opencode2 --standalone` gik i stå hos gratisniveauet (5/5, 22:18); `opencode2 --server` → `UnexpectedStatus`. Brug `opencode run --attach http://127.0.0.1:4096 --dir <worktree>` (kræver ejerens server).
- Claude-sessionsgrænse ramte Sonnet-fallback (429, nulstilles kl. 01) → fortsæt med SendMessage eller DeepSeek.
- `IronLogBottomSheet` har `SheetState` i signaturen → hver kalder skal have `@OptIn(ExperimentalMaterial3Api::class)`.
- Telefon: luk sheets med X; Targets-X uden ændring giver discard-dialog (vælg Discard — skriver intet).
