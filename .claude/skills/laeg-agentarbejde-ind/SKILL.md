---
name: laeg-agentarbejde-ind
description: Koordinatorens faste vej fra afleverede builder-grene til main i IronLog — frisk reviewer pr. diff, sekventiel fletning på main, ét samlet Gradle-kald, mutation, hovedbøger og oprydning. Brug HVER gang en subagent eller swarm-worker melder færdig, ved "land det" eller før git merge --no-ff.
---

# Læg agentarbejde ind (IronLog, Koordinator)

En builders aflevering er en påstand. Alle grundregler (frisk reviewer, disjunkte filer, aldrig samtidig Gradle, eksplicitte commits, goldens) står i `AGENTS.md` §4.

## 1. Frisk reviewer (før fletning)

1. **Ingen Gradle pr. gren:** send afleveringen direkte til en frisk reviewer (ny session uden builder-kontekst, `review-gren`, brief efter `SKABELONER.md` §7). Fordel ≤ ~800 diff-linjer pr. reviewer.
2. **Håndtér modstrid:** er en review-dom selvmodsigende, eller afvises en vigtig rettelse, afgør koordinatoren ved at læse koden selv.
3. **Ret før merge:** blokkere rettes og committes på builderens egen gren, hvorefter revieweren godkender.

## 2. Flet, cross-track wire-ups & ét samlet Gradle-kald

1. Flet alle godkendte grene på `main` med `git merge --no-ff -q <gren>`. Anvend evt. aftalte cross-track wire-ups i ét rent opfølgningscommit.
2. Luk tilhørende poster i `docs/redesign/implementation_log.md` og `owner_decisions.md` (`[LUKKET <dato> — <hash>; <tal>]`).
3. **Kør compile + design-gate først** (hurtig fejlfangst):
   `.\gradlew.bat compileDebugUnitTestKotlin designRules`
   (inkl. evt. målrettede `--tests <Klasse>` fra reviewernes `KRÆVER GRADLE` samt hurtige kontrakttests som `--tests "*.ScreenHeaderAdoptionTest" --tests "*.LucideIconAdoptionTest"` når headers/ikoner røres).
4. **Kør derefter den fulde port i ét kald:**
   `.\gradlew.bat testDebugUnitTest assembleDebug verifyDesign printTestCount --continue`
   (`verifyDesign` indeholder `verifyRoborazziDebug`, `designRules`, `checkAgentRulesSync` og `checkDesignSync` — kør den aldrig dobbelt).
5. **Triage lag for lag:** compile → unit-tests → goldens (`golden-godkendelse`, beskær/inspicér altid før optagelse) → gates. Ved uklar regression i en stor bølge: bisect ved at flette halvdelen i et midlertidigt worktree eller revert én gren ad gangen.
6. **Mutation (domæne- og ViewModel-regler):** vend én linje pr. ny/rettet regel på rent træ, kør målrettet `.\gradlew.bat testDebugUnitTest --tests ...`, forvent ≥ 1 rød test pr. regel i `TEST-*.xml`, og kør `git checkout -- <filer>`.
7. Afslut efter `levering-og-efterproevning` §2 (`baseline.md`, `PROJEKTKORT.md`, `owner_decisions.md`).

## 3. Oprydning

Ryd midlertidige worktrees og merged grene løbende efter grøn port (slet kun træer denne runde oprettede):
- **Native `/swarm`:** `kill` færdige `share`-workers efter fletning (sletter automatisk deres worktrees) + `git worktree prune` + slet evt. tilbageblevne merged `swarm-*`-grene (`git branch -d`).
- **Manuelle worktrees (`tools/new-worktree.sh`):**
  ```powershell
  git worktree remove --force <sti>; git worktree prune; git branch -d agents/<slug>
  ```
- **Test-rester i `$env:TEMP` (hvis nødvendigt):** `mockk_boot*.jar`, `sqlite-*-sqlitejdbc.dll*`, `conscrypt_openjdk_jni-*.dll`, `kotlin-daemon.*.log`. Rør aldrig `~/.gradle` eller ejerens egne filer.
