# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Orkestratoren = den ledende session (roller og modeller: `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-29 (2) (port grøn; telefon-test og UI-review afventer ejeren)

- **Stand & Worktrees:** `redesign` @ denne commit = `origin/redesign` = `redesign/redesign` (pushet); `main` @ `258cda3a` urørt (= `origin/main`). Kun hovedtræet; alle agent-træer ryddet; gren `agents/t9-restdays` bevaret (droppet #85, ikke flettet). Nye træer i `E:/workingtree/` (#91a).
- **Testtal & Porte:** `tests=2021 suites=199 failures=0 skipped=1`; `assembleDebug` + `verifyDesign` grøn; **0 / 295** røde goldens efter record + separat verify (`docs/baseline.md`). Build installeret på telefonen 2026-10-29.
- **Udført i sessionen:** OOM i porten = én test (`41ec0372`); 13 grene flettet efter frisk DeepSeek-review: picker/footer/flueben (`6bcaff4e` `85f61610`), timer Skip ved stor skrift + ingen "Rest" (#89, `046dcd97`), PR inline (`e11d3ecd`), notifikation Go/Open set (`f8989080`), backup udelader forældreløse rækker (#88, `e1adc8a2`), post-session Next time + Finish uden metrics-ark (`c291365d`), SlotEdit-preview (`30469a83` `65cfdadc`), e1RM i biblioteket (`8ee218e6`), p5-rettelser (#90, `9450fa37` `de30a452`); 61 goldens (`fc80eabe`, manifest `golden-manifest-2026-10-29-p4p5.json`); `reviewprompt.md` peger på E:/ og inddeler goldens A–E (`0cc267d9`).
- **Åbent / Næste handling i rækkefølge:**
  1. Ejer: telefon-test af Finish-flow, hvile-notifikation og restore (renset backup: `E:/Download/Ny mappe/…-renset.json`); `plan-fase3-telefon-2026-10-28.md`.
  2. Ejer: UI-review med `reviewprompt.md` → `review5.md`; derefter `verificer-paastand` på rapporten.
  3. Ejer-review af `[AUTO-BESLUTTET]` #86, #88, #90 og de 105 goldens i de to 2026-10-29-manifester.
  4. Kandidater 2026-10-29 i `docs/redesign/implementation_log.md` (bunden): SlotEdit-RPE fra `nextSessionTargetRpe`, e1RM med 1 decimal, Next time-status uden `maxLines`, "(the block)"-fallback, NumpadFit 1,3-fixture; L60 "Updated by workout" kræver migration.
  5. `redesign` → `main` kræver dit "Go" (#75).
- **Nye fælder:** `verifyRoborazziDebug --tests X` uden `--rerun-tasks` kan være UP-TO-DATE (2 s) og beviser intet; `git … redesign` er tvetydig (remote hedder også `redesign`) — brug `refs/heads/redesign`; ripple efter `performClick` giver ustabile goldens — `LocalRippleConfiguration provides null` i testen; opencode startet med `&` giver ingen færdig-besked — brug `run_in_background`; `DpRect.height/width` kræver `import androidx.compose.ui.unit.height/width` (knækkede porten igen).

## Nye fælder (ældre)

- **PowerShell `Set-Content` skriver BOM** → brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- `onAllNodes` er en medlemsfunktion i denne Compose-version; `import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`.
- Front-matter i `DESIGN.md` kan kun mappe til `ColorScheme`-slots; egne tokens (`navigationBlue`) skal stå i prosa-tabellen, ellers fejler gaten.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File".
- **Forgiftet Gradle build-cache giver `ClassNotFoundException` på telefonen**: `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t`.
