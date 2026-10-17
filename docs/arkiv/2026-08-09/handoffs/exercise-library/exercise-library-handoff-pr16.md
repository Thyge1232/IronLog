# HANDOFF — exercise-library · PR-16: tre felter slettes fra øvelsesmodellen

Skrevet 2026-08-19. Egen fil, ikke en ny version af `exercise-library-handoff.md`.

Worktree `agents/pr16-slet-doede-felter`, cuttet fra `ux/fase-1` @ `a194de3`.

**Ingen skill dækker datalag og migrationer** — `docs/arbejdsgang.md` afsnit 4. Fravalgt:
`ux-review` og `ux-qa` (ingen skærm ændrer sig, intet at screenshotte), `ui-builder` (den bygger
en navngiven skærmhandoff), `ui-measure` (ingen påstand om kontrast eller px), `run-ironlog` og
`training-product-review` (telefonen røres ikke; produktreviewet er orkestratorens og har allerede
truffet beslutningen). Handoffen er skrevet alligevel, jf. samme afsnits punkt 2.

---

## Beslutningen

`docs/product-review/2026-08-19-ejersvar.md` — **"Svar: slet alle tre." `[LUKKET 2026-08-19 —
ejerens valg]`**. Ejeren er oplyst om at `defaultCues` bærer rigtig tekst på 62 af 152 øvelser, og
har valgt sletning alligevel. Spørgsmålet rejses ikke igen.

Ingen post i `docs/exercise-library/owner_decisions.md` rører de tre felter (søgt: `cues`,
`movement`, `sled` — nul hits i nogen `owner_decisions.md`).

## Rækkevidde — søgningen, ikke konklusionen

```
grep -rn "defaultCues|movementPattern|sledWeightKg|default_cues|movement_pattern|sled_weight_kg" app/src
```

| Felt | Hits uden for `ExerciseSeedData.kt` | Hvor |
| --- | --- | --- |
| `defaultCues` | 2 | `Exercise.kt:20`, `Migration_24_25.kt:20` |
| `movementPattern` | 2 | `Exercise.kt:22`, `Migration_24_25.kt:22` |
| `sledWeightKg` | 6 | `Exercise.kt:25`, `Migration_24_25.kt:25`, `MIgration 19 20.kt:19,20,49,50` |

Nul i `ui/`, nul i `data/repository/`, nul i `app/src/test/`, nul i `app/src/androidTest/`. Bredere
søgning på `cues`, `sled` og `pattern` (case-insensitiv) tilføjer kun `planned_exercises.cues` —
en anden kolonne, droppet af `MIGRATION_34_35`. `movementPattern` og `sledWeightKg` optræder ikke
i seed-data overhovedet; `defaultCues` gør, på 124 linjer.

## Acceptkriterier

- **AC1** De tre felter er væk fra `Exercise` og fra `ExerciseSeedData`.
- **AC2** `MIGRATION_39_40` dropper de tre kolonner fra `exercises` og bevarer hver række, hver
  tilbageværende værdi og AUTOINCREMENT-tælleren. Skemaversion 40, `40.json` eksporteret.
- **AC3** Ældre backup-filer, der bærer de tre nøgler, kan stadig importeres, og præcedensen står
  som kommentar i `BackupPayload.kt` frem for at skulle måles igen.
- **AC4** Migrationen er verificeret mod rigtig SQLite **uden enheden** (CLAUDE.md regel 3b), med
  sætningerne læst ud af Kotlin-kilden.
- **AC5** Alle tre porte grønne: `testDebugUnitTest`, `assembleDebug`, `verifyDesign`.

## Fravalg

- **Ingen guard-clause i migrationen.** `MIGRATION_34_35` og `_36_37` springer deres rebuild over,
  når kolonnen ikke findes; her ville den være død kode. Enhver database på v39 har kolonnerne —
  ellers havde Room nægtet at åbne den på v39.
- **`Converters.fromStringList`/`toStringList` er ikke rørt.** De var kun i brug af `defaultCues` og
  er nu ubrugte. Logget som kandidatfund, ikke bygget — runden bliver ikke bredere.
- **Cues genopstår ikke et andet sted.** Teksten ligger i backup-eksporterne og i
  `ExerciseSeedData.kt`s git-historik.
