---
name: laeg-agentarbejde-ind
description: Argons faste vej fra en afleveret agents/<slug>-gren til main i IronLog — mål grenen (compile, berørte tests, mutation), frisk Opus-reviewer der selv retter småfejl, sekventiel fletning med compile, fuld port og oprydning. Brug HVER gang en subagent melder færdig, ved "land det", "flet agentgrenen" eller før git merge --no-ff agents/<slug>.
---

# Læg agentarbejde ind (IronLog, Argon)

En builders aflevering er en påstand. Reglerne (frisk reviewer, reviewer-fordeling efter diff, ingen samtidig Gradle, compile efter hver fletning, goldens) står i `AGENTS.md` §3 og gentages ikke her.

## 1. Mål runden (Argon, ét Gradle-kald efter fletning; ejer 2026-10-24)

1. **Aflevering:** sidste `"type":"text"` i `oc-<slug>.jsonl`. Mangler den (fx `ECONNRESET` efter commit), mål grenen alligevel: `git log <base>..`, `git status --short`.
2. **Ingen Gradle pr. gren:** reviewer spawnes direkte på afleveringen (§2); kompileringsfejl fanges af porten i §3.
3. **Svækkede tests:** `git diff <base>..agents/<slug> -- '*Test.kt' | grep -nE '^-.*(assert|verify|expect)|^\+.*@(Ignore|Disabled)|^deleted file'`. Et hit uden begrundelse i afleveringen = afvis grenen.
4. **Mutation (kun domæne- og ViewModel-regler) samlet efter fletning:** vend én linje pr. regel i alle berørte filer på én gang (ren `git status` først), kør `testDebugUnitTest --tests` for de vogtende testklasser i ét kald, forvent mindst én rød pr. regel i `TEST-*.xml`, derefter `git checkout -- <filer>`. En regel uden rød test er et fund.
5. **Fælde:** `verifyRoborazziDebug --tests X` i samme kald som `testDebugUnitTest --tests Y` kører kun X (målt runde 4); brug den fulde port uden filter.

## 2. Frisk reviewer

Brief efter `docs/arkitektur/SKABELONER.md` §7 (skill `skriv-brief`), med målt status fra §1 og grenens konkrete risici. Svaret kommer efter §8. R-spor (ren flytning): tjeklisten har skygning som eget punkt — for hvert flyttet navn grep efter samme navn som parameter, lokal variabel eller overload i de berørte filer (2 compile-fejl overset i runde T1a/R1–R3, 2026-10-24). Er dommen selvmodsigende (fx "rettet" og "ikke rettet" om samme punkt), mål selv på grenen før fletning. `KRÆVER GRADLE` → kør de nævnte tests i worktreet.

## 3. Flet, port og hovedbøger

1. `git merge --no-ff -q agents/<slug>` for alle reviewede grene.
2. Derefter ét kald: `./gradlew testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount --continue`; rød compile/test → Argon retter på målgrenen og kører igen; derefter mutationer (§1.4), derefter skill `levering-og-efterproevning` §2 (hovedbøger, `baseline.md`, `START-HER.md`).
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
