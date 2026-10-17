# Ejerbeslutninger: `settings`

Kun gældende, permanente beslutninger og åbne poster (loft: **150 linjer**). Fuld historik ligger i [docs/arkiv/2026-08-09/ledgers/settings/owner_decisions.md](file:///e:/Ironlog/docs/arkiv/2026-08-09/ledgers/settings/owner_decisions.md).

## Faste ejerbeslutninger og fravalg (genåbnes ikke uden ny præmis)

| ID / Emne | Beslutning |
|---|---|
| **S2 / S3 / S4 (`IronLogSettingRow`)** | Tema-ikon følger det valgte tema; Switch beholder egen trykflade; About-sektionen er en standard række i stedet for et separat kort. |
| **#BK-Q1..Q4 (Backup & Restore)** | Backup validerer JSON-integritet og nul-ID-normalisering (`withZeroIdsNormalized`) i en Room-transaktion, hvor foreign keys genskabes ved fejl. Eksisterende backup-filer på brugerens lager røres ikke. |
| **AC9 (Hviletimer & Lyd)** | Separat styring af `isTimerSoundEnabled` (audio ducking) og `isTimerBeepEnabled` (bip ved endt hvile). |

## Åbne poster

*Ingen åbne ejerbeslutninger.*
