# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Orkestratoren = den ledende session (roller og modeller: `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-28 (3) (review-kode næsten grøn; næste: port-fix-ui → clean record → port)

- **Stand & Worktrees:** `redesign` @ `09fd5004` + overleveringscommit; `main` @ `258cda3a` urørt; `origin/redesign` er 100 commits bagud (ikke pushet). **Eneste ikke-flettede gren:** `E:/ironlog-port-fix-ui` (`agents/port-fix-ui`, review kører); øvrige `agents/*`-worktrees er flettede og ryddes efter grøn port. Ejerens opencode-session "Review beskrevet i reviewprompt.md" bevares.
- **Testtal & Porte:** `recordRoborazziDebug` målte **1846 tests / 23 fejl / 2 skipped** før `port-fix-ui`/`port-fix-cache`; de 20 UI- og 3 cache-fejl er rettet i grene (`port-fix-ui` review, `port-fix-cache` `74e207a0`), men **endelig port er ikke kørt** `[UMÅLT]`. Tidligere `assembleDebug` grøn; `verifyDesign` ikke kørt. Arbejdstræet har **26 nye + 22 ændrede PNG’er** fra record — ikke committet; de skal ses/optages efter sidste fletning.
- **Udført i sessionen:** 93/93 review-påstande verificeret (`docs/redesign/review-kode-verifikation-2026-10-28.md`); 26 spor landet, bl.a. `program-undo` `eff5003f`, `numpad-ghost` `7b172875`, `backup-guard` `2fefe4ff`, `timer-service` `e70ed01f`, `week-advance` `28a8aed0`, `builder-week` `a43c3f49`, `pr-fix` `faa199f3`, `layout-log` `2989a0d5`, `layout-builder` `19d840c1`, `port-fix` `e0420c1f`, `timer-polish` `0b512177`, `layout-20` `4d0ef708`; fem lukkede runder arkiveret i `docs/arkiv/2026-10-28/`; ejerinterview #83/#84.
- **Åbent / Næste handling i rækkefølge:**
  1. Flet `agents/port-fix-ui` (`efd8dda5`, review) efter PASS; løs konflikter i `WorkoutSetRowComponents.kt`/`ProgramBuilderHeader.kt`.
  2. `.\gradlew.bat --no-build-cache clean`, derefter `recordRoborazziDebug`, derefter `testDebugUnitTest assembleDebug verifyDesign printTestCount --continue`; se/optag alle nye 2,0-goldens + de ændrede 1,0-PNG’er; opdatér `baseline.md` §1/§3 og hovedbøger.
  3. `migration-28` P1 (#84): `Migration_28_29` `DROP COLUMN` → tabel-rebuild; 8/25-testen er `@Ignore [UMÅLT]` indtil da.
  4. Resten af P1/P2: `nextSessionTargetRpe`/NULL-preset (week-advance-kandidater), blok-PR/historik uden `isCompleted`, halv restore/orphan; derefter P2/P3.
  5. Telefon-test og fletning `redesign` → `main`, når porten er grøn (#75/#83).
- **Nye fælder:** Free-modellen ramte `429 FreeUsageLimitError` efter ~5,8 t → skift til `opencode-go/deepseek-v4.1-flash#max`; `bash tools/open-items.sh` kan ikke køre (WSL mangler), brug PowerShell-linjetælling; `record`/Gradle må ikke køre samtidig med merge (stale `SlotInput` gav falske `followsWeekConfig`-fejl); `capture`, `coAnswers`, `firstArg` er MockK-medlemmer, ikke top-level imports; `DpRect.height` kræver `import androidx.compose.ui.unit.height`; låst `classes.jar` kræver stop af Gradle- og Kotlin-daemon.

## Nye fælder (ældre)

- **PowerShell `Set-Content` skriver BOM** → brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- `onAllNodes` er en medlemsfunktion i denne Compose-version; `import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`.
- Front-matter i `DESIGN.md` kan kun mappe til `ColorScheme`-slots; egne tokens (`navigationBlue`) skal stå i prosa-tabellen, ellers fejler gaten.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File". Spor fra `redesign`: `git worktree add C:/IronLog/ironlog-<slug> -b agents/<slug> redesign` + kopiér `local.properties`.
- **Forgiftet Gradle build-cache giver `ClassNotFoundException` på telefonen** (2026-10-25): `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t`.
