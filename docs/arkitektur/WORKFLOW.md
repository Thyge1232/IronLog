# Workflow og dokumentkort (IronLog)

Læses af Koordinatoren; skills og `AGENTS.md` henviser hertil.

## Dokumenter

| Dokument | Indhold | Opdateres |
|---|---|---|
| `docs/START-HER.md` | tilstand, worktrees, åbne punkter | ved `/overlevering` |
| `AGENTS.md` | projektregler, skills, roller | når en regel ændres |
| `docs/baseline.md` | testtal, Room-skema, røde goldens | i samme commit som tal/skema ændres |
| `docs/arkitektur/PROJEKTKORT.md` | skærme, ViewModels, DI, dataflows | i samme commit ved ny/fjernet VM/DAO/repo/migration |
| `DESIGN.md`, `PRODUCT.md` | tokens, typografi, produktscope | i samme commit som `Theme.kt`-tokens |
| `docs/redesign/owner_decisions.md`, `implementation_log.md` | beslutninger, kandidatfund | åbne poster lukkes i samme commit som rettelsen |
| `docs/arkitektur/SKABELONER.md` | brief-, afleverings- og domsskabeloner | når en skabelon ændres |

## Stier

Kode: `app/src/main/java/com/example/mymenuapp/` (`data/local/`, `data/repository/`, `data/backup/`, `data/health/`, `domain/`, `nav/`, `services/`, `ui/screens/`, `ui/components/`, `ui/common/`, `ui/theme/`, `ui/widgets/`, `di/`; package `com.example.mymenuapp`, applicationId `com.example.ironlog` på `main`, #134). Goldens: `app/src/test/screenshots/` (378 PNG; se `docs/baseline.md` §3). Scripts: `tools/` (køres med Git Bash på Windows).

## Workflow

1. **Plan:** `planlaegning` — status målt i koden, disjunkte filgrupper, acceptkriterier, fravalg. Ejerbeslutning skrives i `docs/redesign/owner_decisions.md` med ID.
2. **Brief:** `skriv-brief` — kort, kun `fil:linje` og disjunkte ejerskaber; docs committet før worktrees oprettes; builders kører i isolerede worktrees (`/swarm` `workspace: "share"` eller `tools/new-worktree.sh` fra `main`).
3. **Byg:** Builder committer `refactor:` før feature, kører `python tools/detect_antipatterns.py`, aldrig Gradle.
4. **Review:** Frisk reviewer i ny session (`review-gren`), dom pr. `SKABELONER.md` §8; verificerer diff, kontrakter og RD-R2.
5. **Land:** `laeg-agentarbejde-ind` — flet alle reviewede grene på `main` (`--no-ff`), ryd worktrees (`git worktree remove` + `git worktree prune` + `git branch -d`).
6. **Port:** `levering-og-efterproevning` — ét samlet Gradle-kald (`testDebugUnitTest assembleDebug verifyDesign printTestCount --continue`), triage lag for lag; røde goldens via `golden-godkendelse`; `baseline.md` og hovedbøger i samme commit.
7. **Afslut:** `overlevering` kun ved `/overlevering` eller eksplicit opdatering.
