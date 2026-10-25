# Workflow og dokumentkort (IronLog)

Læses af Orkestratoren; skills og `AGENTS.md` henviser hertil.

## Dokumenter

| Dokument | Indhold | Opdateres |
|---|---|---|
| `docs/START-HER.md` | tilstand, worktrees, åbne punkter | ved sessionsslut |
| `AGENTS.md` | projektregler, skills, roller | når en regel ændres |
| `docs/baseline.md` | testtal, Room-skema, røde goldens | i samme commit som tal/skema ændres |
| `docs/arkitektur/PROJEKTKORT.md` | skærme, ViewModels, DI, dataflows | i samme commit ved ny/fjernet VM/DAO/repo/migration |
| `DESIGN.md`, `PRODUCT.md` | tokens, typografi, produktscope | i samme commit som `Theme.kt`-tokens |
| `docs/<skærm>/owner_decisions.md`, `implementation_log.md` | beslutninger, kandidatfund | åbne poster lukkes i samme commit som rettelsen |
| `docs/arkitektur/SKABELONER.md` | brief-, afleverings- og domsskabeloner | når en skabelon ændres |

## Stier

Kode: `app/src/main/java/com/example/mymenuapp/` (`data/local/`, `data/repository/`, `domain/`, `ui/screens/`, `ui/theme/`, `di/`; package `com.example.mymenuapp`, applicationId `com.example.ironlog`). Goldens: `app/src/test/screenshots/`. Scripts: `tools/`.

## Workflow

1. **Plan:** `planlaegning` — status målt i koden, faser, acceptkriterier, fravalg. Ejerbeslutning skrives i `docs/<område>/owner_decisions.md` med ID.
2. **Brief:** `skriv-brief` — ≤ 25 linjer, kun `fil:linje`; docs committet **før** worktrees oprettes; Flash startes med `opencode run` i `agents/<slug>`.
3. **Byg:** Flash committer `refactor:` før feature, kører `detect_antipatterns.py`, aldrig Gradle.
4. **Review:** frisk session med `review-gren`, dom pr. §8; den retter småfejl selv på grenen.
5. **Land:** `laeg-agentarbejde-ind` — mål diff, flet sekventielt på `redesign`, ryd worktrees (`tools/ryd-worktrees.ps1`).
6. **Port:** `levering-og-efterproevning` — ét Gradle-kald, triage lag for lag; røde goldens via `golden-godkendelse`; `baseline.md` og hovedbøger i samme commit.
7. **Afslut:** `overlevering` + `/clear`; `retro` når runden er landet.
