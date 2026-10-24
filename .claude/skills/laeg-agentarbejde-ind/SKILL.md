---
name: laeg-agentarbejde-ind
description: Argons faste vej fra en afleveret agents/<slug>-gren til main i IronLog — mål grenen (compile, berørte tests, mutation), frisk Opus-reviewer der selv retter småfejl, sekventiel fletning med compile, fuld port og oprydning. Brug HVER gang en subagent melder færdig, ved "land det", "flet agentgrenen" eller før git merge --no-ff agents/<slug>.
---

# Læg agentarbejde ind (IronLog, Argon)

En builders aflevering er en påstand. Reglerne (frisk reviewer, reviewer-fordeling efter diff, ingen samtidig Gradle, compile efter hver fletning, goldens) står i `AGENTS.md` §3 og gentages ikke her.

## 1. Mål grenen (Argon, én gren ad gangen)

1. **Aflevering:** sidste `"type":"text"` i `oc-<slug>.jsonl`. Mangler den (fx `ECONNRESET` efter commit), mål grenen alligevel: `git log main..`, `git status --short`.
2. **Ét Gradle-kald pr. gren (ejer 2026-10-24):** `./gradlew testDebugUnitTest --tests "<BerørtTest>" verifyRoborazziDebug --tests "<ScreenshotTest>" --continue -q` i worktreet (compile indgår); `verifyRoborazziDebug`-delen kun når grenen ændrer UI. Læs resultatet fra `app/build/test-results/testDebugUnitTest/TEST-*.xml` (tests/failures pr. klasse) og se `app/build/outputs/roborazzi/*_compare.png` (beskåret) før review — `testDebugUnitTest` alene sammenligner 0 pixler (runde 2: D3 viste kun én fane, fanget først i fuld port).
3. **Mutation (kun domæne- og ViewModel-regler; UI-tekst og layout dækkes af test + golden, ejer 2026-10-24):** vend reglen i produktionskoden (`sed` på én linje), kør samme tests, forvent ≥ 1 rød, `git checkout -- <fil>` — kun med ren `git status` først (commit egne rettelser før mutation; runde 2 slettede en ucommittet rettelse). En mutation, der ikke giver rødt, er et fund: enten er testen tom, eller også var mutationen for svag. Prøv en mutation, der genskaber den gamle fejl.
4. **Svækkede tests:** `git diff main..agents/<slug> -- '*Test.kt' | grep -nE '^-.*(assert|verify|expect)|^\+.*@(Ignore|Disabled)|^deleted file'`. Et hit uden begrundelse i afleveringen = afvis grenen.
5. Små testfejl (kompilering, en test der ikke sætter den tilstand, reglen læser) retter Argon selv som egen commit på grenen (`AGENTS.md` §3 *Roller*: én lille rettelse).

## 2. Frisk reviewer

Brief efter `docs/arkitektur/SKABELONER.md` §7 (skill `skriv-brief`), med målt status fra §1 og grenens konkrete risici. Svaret kommer efter §8. Er dommen selvmodsigende (fx "rettet" og "ikke rettet" om samme punkt), mål selv på grenen før fletning. `KRÆVER GRADLE` → kør de nævnte tests i worktreet.

## 3. Flet, port og hovedbøger

1. `git merge --no-ff -q agents/<slug>` → `./gradlew compileDebugKotlin -q` → næste gren.
2. Efter sidste fletning: `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` én gang, derefter skill `levering-og-efterproevning` §2 (hovedbøger, `baseline.md`, `START-HER.md`).
3. Ingen ændrede goldens, hvor ændring var ventet: find årsagen, før det kaldes grønt (fx `LocalBottomBarPadding` 0dp i tests).

## 3b. Flettekonflikter

`implementation_log.md` flettes automatisk (`.gitattributes` `merge=union`); tjek derefter for dubletter (`[ÅBEN]` + `[LUKKET]` om samme post). Øvrige konflikter: vis kun markørlinjer ±3 linjer, aldrig hele blokke.

## 4. Oprydning (kun efter grøn port)

```bash
git -C E:/Ironlog worktree remove --force E:/ironlog-<slug>   # afregistrerer; sletning fejler på stier > 260 tegn i build/
rm -rf /e/ironlog-<slug>; git -C E:/Ironlog worktree prune
git -C E:/Ironlog branch -D agents/<slug>                     # efter `git branch --merged <målgren>` viser grenen
```
`Remove-Item -LiteralPath "\\?\E:\..."` blokeres som systemsti (målt 2026-10-24).
