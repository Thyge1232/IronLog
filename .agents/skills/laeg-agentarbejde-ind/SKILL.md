---
name: laeg-agentarbejde-ind
description: Orkestatorens faste vej fra en afleveret agents/<slug>-gren til main i IronLog — mål grenen (berørte tests, mutation), frisk Flash-reviewer der selv retter småfejl, flet alle grene, ét fuldt port-kald, hovedbøger og oprydning. Brug HVER gang en subagent melder færdig, ved "land det", "flet agentgrenen" eller før git merge --no-ff agents/<slug>.
---

# Læg agentarbejde ind (IronLog, Orkestratoren)

En builders aflevering er en påstand. Reglerne (frisk reviewer, reviewer-fordeling efter diff, ingen samtidig Gradle, compile efter hver fletning, goldens) står i `AGENTS.md` §4 og gentages ikke her.

## 1. Mål runden (Orkestratoren, ét Gradle-kald efter fletning; ejer 2026-10-24)

1. **Aflevering:** sidste `"type":"text"` i `oc-<slug>.jsonl`. Mangler den (fx `ECONNRESET` efter commit), mål grenen alligevel: `git log <base>..`, `git status --short`.
2. **Ingen Gradle pr. gren:** reviewer spawnes direkte på afleveringen (§2); kompileringsfejl fanges af porten i §3.
3. **Svækkede tests:** reviewerens tjek (skill `review-gren` §1).
4. **Mutation (kun domæne- og ViewModel-regler) samlet efter fletning:** vend én linje pr. regel i alle berørte filer på én gang (ren `git status` først), kør `testDebugUnitTest --tests` for de vogtende testklasser i ét kald, forvent mindst én rød pr. regel i `TEST-*.xml`, derefter `git checkout -- <filer>`. En regel uden rød test er et fund.
5. **Fælde:** `verifyRoborazziDebug --tests X` i samme kald som `testDebugUnitTest --tests Y` kører kun X (målt runde 4); brug den fulde port uden filter.

## 2. Frisk reviewer

Brief efter `docs/arkitektur/SKABELONER.md` §7 (skill `skriv-brief`), med målt status fra §1 og grenens konkrete risici. Svaret kommer efter §8. Revieweren følger skill `review-gren`; briefen giver base, builder-hash og grenens egne risici. Er dommen selvmodsigende (fx "rettet" og "ikke rettet" om samme punkt), mål selv på grenen før fletning. `KRÆVER GRADLE` → Orkestratoren kører de nævnte tests i worktreet efter reviewerens commit; revieweren committer fixet først.

## 3. Flet, port og hovedbøger

1. `git merge --no-ff -q agents/<slug>` for alle reviewede grene. **Luk sporets poster løbende, så snart det lander** (ejer 2026-10-28): sporets række i `docs/redesign/fundregister-*.md` → `[LUKKET <dato> — <merge-hash>; <tal>]`, de `L<n>`-kandidater i `implementation_log.md` og `[ÅBEN]`-dele i `owner_decisions.md`, sporet byggede — i samme commit som fletningen eller lige efter, ikke samlet ved rundens slut.
2. Først `./gradlew designRules testDebugUnitTest --tests <hver klasse fra reviewernes `KRÆVER GRADLE`> --continue` (få min; compile- og gitterfejl fra alle grene plus de tests, reviewerne bad om — verif-r9 bølge 2: 6 compilefejl, 3 gitterbrud og 8 røde tests i 6 klasser, alle fra netop de lister fandtes først i den fulde port). Røde screenshot-sammenligninger her er ventede goldens, ikke fejl. Derefter ét kald: `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` (`verifyDesign` indeholder `verifyRoborazziDebug`; kør den ikke dobbelt); rød compile/test → Orkestratoren retter på målgrenen og kører igen; derefter mutationer (§1.4), derefter skill `levering-og-efterproevning` §2 (hovedbøger og `baseline.md`; `START-HER.md` skrives kun ved `/overlevering`).
3. Nye og ændrede goldens beskæres og ses før optagelse (`ui-measure`/PIL): K1 havde sæt-cellen tegnet uden for lærredet, PASS fra to reviewere, kun fanget visuelt.
4. Ingen ændrede goldens, hvor ændring var ventet: find årsagen, før det kaldes grønt (fx `LocalBottomBarPadding` 0dp i tests).

## 3a. Bølge og bisect

Ved flere grene i samme bølge: flet alle reviewed grene, kør porten én gang. Er porten rød, flet halvdelen i et frisk worktree eller revert enkelte grene, indtil den skyldige er fundet. Hver gren attribueres i merge-committet, og ingen gren slettes før porten er grøn. En rød port må ikke føre til, at alle grene flettes om igen uden måling.

## 3b. Flettekonflikter

`implementation_log.md` flettes automatisk (`.gitattributes` `merge=union`); tjek derefter for dubletter (`[ÅBEN]` + `[LUKKET]` om samme post). Øvrige konflikter: vis kun markørlinjer ±3 linjer, aldrig hele blokke.

## 4. Oprydning — Orkestratorens ansvar (ejer 2026-10-28)

Alt, som runden skaber, og som ellers vokser uden loft, ryddes af Orkestratoren — løbende efter hver fletning og ved sessionsslut, uden at måle eller spørge først. Andre projekters filer og ejerens egne sessioner røres aldrig.

| Vokser | Hvornår | Hvordan |
|---|---|---|
| Worktrees `E:/workingtree/ironlog-<slug>` (inkl. deres `build/`) | når grenen er flettet og porten grøn; `git status --short` tom | `git worktree remove --force` → `rm -rf` → `git worktree prune` |
| Grene `agents/<slug>` | samme tidspunkt, når `git branch --merged redesign` viser den | `git branch -D agents/<slug>` |
| Opencode-sessioner | når afleveringen er læst og gemt; kørende røres ikke | `opencode session list` → `opencode session delete <id>` |
| Rundens kladde (`oc-*.jsonl`, briefs, logs i scratchpad) | når sporet er lukket | slettes med den gamle Claude-sessions mappe (næste række) |
| `Temp\claude\c--IronLog-IronLog-REDESIGN\<andre sessioner>` | løbende | se kommando |
| `Temp\opencode` (agenternes kladdefiler) | alt, når ingen af rundens sessioner kører; ellers filer > 30 min | se kommando |
| Test-rester i `Temp` (mockk, sqlite, conscrypt, kotlin-daemon-log) | efter hver Gradle-kørsel | se kommando |

```bash
R=C:/IronLog/IronLog_REDESIGN; T=/c/Users/thyge/AppData/Local/Temp
git -C $R worktree remove --force E:/workingtree/ironlog-<slug>; rm -rf /e/workingtree/ironlog-<slug>; git -C $R worktree prune
git -C $R branch -D agents/<slug>
rm -f $T/mockk_boot*.jar $T/sqlite-*-sqlitejdbc.dll* $T/conscrypt_openjdk_jni-*.dll $T/kotlin-daemon.*.log
find $T/claude/c--IronLog-IronLog-REDESIGN -mindepth 1 -maxdepth 1 -not -name "<denne sessions id>" -exec rm -rf {} +
find $T/opencode -mindepth 1 -mmin +30 -exec rm -rf {} +
```
`~/.gradle` (delt med andre projekter) rydder Gradle selv; den røres ikke. `docs/arkiv/` vokser med vilje.
