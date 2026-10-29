# Fase 3 — telefon, verifikation og landing (2026-10-28)

Kilder: `docs/redesign/fundregister-2026-10-28.md:63-66,108`, `docs/baseline.md:24-34`, skills `run-ironlog` og `golden-godkendelse`. Telefonreglerne står i `AGENTS.md` §4 og gentages ikke. Fase 3 er **enhedsarbejde**: intet kodespor, ingen worktree, ingen parallelle spor (der er én telefon).

## Målt status

| Område | Status | fil:linje | Kilde |
|---|---|---|---|
| Build på telefon | `com.example.ironlog.redesign`, 21:34:03 — indeholder **ikke** næste record | `baseline.md:28` | Orkestratorens måling 2026-10-28 |
| Ejer-godkendt | **37** unikke tavler (26 nye + 11 ændrede) på netop den build | `baseline.md:28` | `golden-manifest-2026-10-28-p1-fase2.json` |
| Næste record | ca. **40** tavler ved fase 2-landing | denne brief | — |
| Ældre batcher | 58 nye (2b), 50 ændrede (s-type/s-selection), 167 ændrede (s-weights) | `baseline.md:29-31` | tre manifests |
| Port | 0 røde goldens, 0 testfejl i hver af de fire runder | `baseline.md:28-31` | `baseline.md` |
| Rigtig AI-rapport | `[ÅBEN]` — kræver telefonen med data | `fundregister-2026-10-28.md:108` | — |
| Dobbelt bund-inset | `[ÅBEN]`; umulig på goldens (`showNavBar = false` → 0dp) | `fundregister:86,103` | — |
| Timer-knap, stor skrift | `[ÅBEN]`; tidsknappen gør rækken ~25dp bredere | `fundregister:86` | — |
| `R4:DS-009b`, `B7-18` | kun afgørlige på enheden | `fundregister:65` | — |
| `redesign` → `main` | udskudt til ejerens Go (#75) | `fundregister:65` | — |

`[UMÅLT]`: om de tre ældre batcher (58/50/167) har en registreret ejer-dom; kun de 37 står i `baseline.md:28`. Ejeren afgør, om de skal med i gennemgangen.

## Trin

### 1. Land fase 2 og optag den sidste record
- **Artefakt:** `docs/redesign/golden-manifest-2026-10-28-fase2-landing.json`, ny §3-række i `docs/baseline.md`, `redesign` med alle fase 2-grene.
- **Accept:** `./gradlew recordRoborazziDebug`, derefter **separat** `./gradlew assembleDebug verifyDesign printTestCount` → `failures=0`, 0 røde goldens, manifestets antal nye = differencen i PNG-antal før/efter, 0 PNG uden testreference. Kontrafaktisk: optages en tavle uden registreret beslutning, har manifestposten ingen `fil:linje` i `owner_decisions.md`.
- **Afhængigheder:** fase 2-grenene flettet efter `laeg-agentarbejde-ind`; blokerer trin 2–6. Ingen anden Gradle-kørsel samtidig.
- **Risiko:** record og verify i samme build gør porten tautologisk; en fejl optages som tavle, hvis de ~40 ikke læses først (`golden-godkendelse`).

### 2. Byg og installér runden på telefonen
- **Artefakt:** `docs/redesign/telefon-2026-10-28.md` (ny) med `adb devices`-linje, APK-tid og `lastUpdateTime`.
- **Accept:** `adb devices` viser præcis én enhed; `./gradlew installDebug` → `BUILD SUCCESSFUL`; `adb shell dumpsys package com.example.ironlog.redesign | findstr lastUpdateTime` er nyere end 21:34:03; appen starter via `adb shell monkey -p com.example.ironlog.redesign -c android.intent.category.LAUNCHER 1`. Kontrafaktisk: rammer installen den gamle APK, står `lastUpdateTime` stadig på 21:34:03.
- **Afhængigheder:** trin 1; intet andet Gradle-kald må køre.
- **Risiko:** signeringsfejl fristes man til at afinstallere — forbudt (`AGENTS.md` §4); ingen enhed → stop, ikke installér mod ingenting (`run-ironlog`).

### 3. Ejerens gennemgang af de ~40 tavler
- **Artefakt:** verdict-tabel pr. PNG i `docs/redesign/telefon-2026-10-28.md`; skærmbilleder i scratchpad.
- **Accept:** hver PNG i det nye manifest har `ja`/`nej` med dato; 0 uden verdict; hvert `nej` har en `[ÅBEN]`-post med `fil:linje`. Kontrafaktisk: mangler en tavle i tabellen, er gennemgangen ikke færdig.
- **Afhængigheder:** trin 2; ejeren driver telefonen, Orkestratoren fører protokol.
- **Risiko:** dom "fra hukommelsen" uden golden og enhedsskærm side om side; forkert tema (mørk/lys) gør sammenligningen ugyldig.

### 4. Rigtig AI-rapport end-to-end med data
- **Artefakt:** afsnit i `docs/redesign/telefon-2026-10-28.md` med rapportens DATA QUALITY, NEXT SESSION og TRAINING LOG mod skærmens tal.
- **Accept:** for ét rigtigt pas er DATA QUALITYs sætantal = antallet logskærmen viser for samme vindue; NEXT SESSION-rækken peger på det åbne pas; teksten har ingen "@7"-fejl; tallene står ind med skærmbillede og rapporttekst side om side. Kontrafaktisk: tæller rapporten kasserede eller opvarmningssæt med, afviger tallet fra skærmen.
- **Afhængigheder:** trin 2. Rapporten **læses** — data eksporteres, ændres ikke (`run-ironlog`).
- **Risiko:** rapporten bruger eksportvinduet, loggen et andet (`fundregister:83`); notér vinduet, og lad posten blive `[ÅBEN]`, hvis tallene ikke kan forenes — forklar dem ikke væk.

### 5. Fire målinger, der kun findes på enheden
- **Artefakt:** måletabel (dp/px + skærmbillede pr. punkt) i `docs/redesign/telefon-2026-10-28.md`.
- **Accept (alle fire):**
  1. **Dobbelt bund-inset** på AiExport og Backup: afstanden fra sidste indhold til navbar-top = `LocalBottomBarPadding` én gang (`uiautomator dump` + `ui-measure`), ikke ~48dp ekstra.
  2. **Timer-knap ved stor skrift:** `adb shell settings get system font_scale` noteres, sættes til `2.0`; Skip-knappens bounds er ≥ dens tekstbredde (ikke klippet); `font_scale` føres tilbage til den noterede værdi.
  3. **`R4:DS-009b`:** posten læses op med `grep -n` i `docs/redesign/owner_decisions.md` først; dens egen målbare tilstand afgøres på det navngivne skærmbillede → ja/nej med målt tal.
  4. **`B7-18`:** samme fremgangsmåde som 3.
  Kontrafaktisk: står `font_scale` på 2.0 bagefter, er trinnet fejlet uanset målingen.
- **Afhængigheder:** trin 2; de fire kører i rækkefølge (én enhed). `ui-measure` bruges til pixelmål.
- **Risiko:** glemt `font_scale` ændrer ejerens telefon; en post uden målbar tilstand meldes `[UMÅLT]` og afgøres af ejeren — den opfindes ikke.

### 6. `redesign` → `main`, når ejeren siger Go
- **Artefakt:** merge-commit på `main`, lukket §3-række i `docs/baseline.md`, `#75` lukket i `owner_decisions.md`, opdateret `docs/START-HER.md`.
- **Accept:** `git log --oneline main..redesign` er tom; på `main`: `./gradlew testDebugUnitTest verifyRoborazziDebug verifyDesign printTestCount` → `failures=0`, 0 ændrede goldens; `python tools/detect_antipatterns.py` → 0. Kontrafaktisk: er en golden kun grøn på `redesign`-basen, fejler `verifyRoborazziDebug` her.
- **Afhængigheder:** trin 2–5 har verdict; ejerens eksplicitte Go (#75).
- **Risiko:** fletning "mens vi venter" gør telefonen og `main` uenige; goldens optaget på `redesign` er ikke bevis på `main`.

## Fravalg
- **TalkBack** og **`connectedAndroidTest`**: forbudt på ejerens telefon (`AGENTS.md` §4).
- **Main-fletning før Go** (#75) og før alle verdicts; `redesign` bliver på `redesign`.
- **Nye goldens/UI-tests** i denne fase: ingen pixelrunde, kun måling.
- **Ændring af ejerens data**: rapporten læses og eksporteres; ingen migration, ingen redigering (`run-ironlog`).
- **R3:LOGIC-001a, R3:UX-002b m.fl.** falske præmisser og post-fletningsdata (#36) — `fundregister:67`.
- **Nye fund undervejs** bliver `[ÅBEN]`-kandidater, ikke scope.

## Næste handling
Fase 3 har intet kodespor → ingen worktree og ingen subagent-brief. Næste skridt er trin 1 i hovedtræet: flet fase 2-grenene, kør `recordRoborazziDebug`, derefter det separate verify-kald. Derefter `adb devices`; trin 2 starter først, når den enhed er set.
## Nye enhedsposter fra kodefasen (2026-10-29)

- [UMÅLT] **FileProvider-deling**: Robolectric kan ikke opløse nogen rod (selv path="." fejler), så CSV-delingens content://-URI kan kun bekræftes på telefonen. Tjek: del CSV fra AI-skærmen, og at prompt-cachen ikke kan deles.
- [UMÅLT] **8.-dags-afvisning**: snackbar-teksten og at dag 8 ikke oprettes, ses på enheden.
- [UMÅLT] **samtykke-genkørsel**: blokeret eksport-handling køres præcis én gang efter accept.
