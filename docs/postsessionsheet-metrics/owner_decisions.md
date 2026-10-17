# Ejerbeslutninger: `postsessionsheet-metrics`

Kun gældende, permanente beslutninger og åbne poster (loft: **150 linjer**). Fuld historik ligger i [docs/arkiv/2026-08-09/ledgers/postsessionsheet-metrics/owner_decisions.md](file:///e:/Ironlog/docs/arkiv/2026-08-09/ledgers/postsessionsheet-metrics/owner_decisions.md).

## Faste ejerbeslutninger og fravalg (genåbnes ikke uden ny præmis)

| ID / Emne | Beslutning |
|---|---|
| **PR-06 (Backup-alderslinje)** | Vises i post-session med fire faste alderstrin og semantisk signalrolle (`BackupAgeTest`). |
| **#PSM-02 (Post-Workout Survey)** | Valg på wellness-skalaerne (Søvn, Energi, Ømhed) kan fortrydes ved fornyet tryk på samme chip (toggle til `null`). |
| **#PSM-11 / #PSM-19 (Top Lift sammenligning)** | Sammenligner mod blokkens bedste (`"Block best"`), og falder tilbage til `"e1RM vs All-Time Best"`, når `topBlockLiftName == null`. |
| **#PSM-12 / #PSM-13 / #PSM-18** | `canEditSets`/`canDeleteWorkout` styres via `ScaffoldUiState`; neutral kortkant bruger `signalPalette(NEUTRAL).border`; kompakt højdebudget (≤ 60dp på sekundære rækker). |

## Åbne poster

*Ingen åbne ejerbeslutninger.*
