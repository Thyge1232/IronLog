# Skill-audit 2026-10-27

**Mål:** `redesign` @ `12d1d8cb`. **Metode:** tre læse-subagenter (workflow, build/test, audit/måling) + `skill-creator` som ramme. Kun projektets egne skills; globale skills er ikke auditeret. Intet produktionskode ændret.

## 1. Dom

| Skill | Dom | Ændret nu | Mangler / udskudt |
|---|---|---|---|
| `planlaegning` | delvist | `Go`-gate fjernet; fundregister som input; maksimal parallelisme står; §3→§4-reference rettet | Barrier-trin ved filflyt |
| `skriv-brief` | passer | `Filer (ejet)`-felt i `SKABELONER.md` §1; Gradle flyttet til Orkestratoren | Timeout/abort for hængende `opencode run` |
| `laeg-agentarbejde-ind` | fejler → rettet | §3→§4; Gradle-modstrid fjernet; dobbelt Roborazzi fjernet; bølge/bisect; oprydningsguard | Gradle-lock (værktøj) |
| `levering-og-efterproevning` | delvist | no-stop står; `[AUTO-BESLUTTET]`-lukning præciseret | Automatisk lukning ved telefon-test |
| `review-gren` | delvist | `KANDIDAT`-loft fjernet; Gradle-fix præciseret | Felt for reviewerens egne auto-beslutninger |
| `overlevering` | fejler → rettet | Spørg-ikke-ejeren fjernet; overlap vælger filgruppe i stedet for at vente | Lock mod to Gradle-kørsler |
| `golden-godkendelse` | fejler → rettet | Batch-optagelse; record/verify adskilt; manifest; auto under #71 | Manifest-generator og PNG→gren-attribuering |
| `verificer-paastand` | fejler → rettet | `golden-artefakt`, `testdata`, `ejerkonflikt`; registerrække; maksimal parallelisme | Reproduktion på enhed før `byg` |
| `ux-review` | delvist | Register som ledger; #64–#71 bindende; kandidater i register | 80-linjers handoff mod ~125 ID’er |
| `ux-qa` | delvist | Register i læserækkefølgen; `AFVIST`/`IKKE BYGGET` | 40-linjers loft; forkert `afvis` efterprøves ikke |
| `testing` | delvist | — | Forældede linjenumre; `@Ignore`/`skip`-regel |
| `ui-builder` | delvist | — | Golden-manifest; 1.000-linjers flytning i bølgevindue |
| `domain-builder` | fejler ved parallelle migrationer | — | Migrationskø: én migration pr. bølge |
| Compose-skills | delvist | — | Døde links til `compose-animations`, `compose-performance`, `compose-focus-navigation` |
| `ui-measure`, `run-ironlog` | delvist | — | Capture-proveniens (commit, tema, fontScale, datakilde) |
| `skill-audit` | **ny** | Oprettet som tynd IronLog-wrapper om `skill-creator` | Eval-loop for de tre vigtigste skills |

## 2. Blokerende fund (rettet)

1. **`Go`-gaten** i `AGENTS.md` og `planlaegning` modsagde det autonome mandat. Rettet til #28/#29/#71 som standard.
2. **3-spors-loftet** i `owner_decisions` #39 og `verificer-paastand` modsagde maksimal parallelisme. #71 ophæver det; `planlaegning` og `verificer-paastand` er rettet.
3. **Builder-Gradle** i `SKABELONER.md` §1 modsagde `AGENTS.md` §4. Rettet til `detect_antipatterns.py` + `KRÆVER GRADLE` til Orkestratoren.
4. **Golden per fil** i `golden-godkendelse` gjorde fuld autonomi umulig og kostede ~84 Gradle-kald. Rettet til batch, manifest og `[AUTO-BESLUTTET]`.
5. **`KANDIDAT`-loftet på 3** i `review-gren` ville tabe bekræftede fund. Rettet til alle fund, én linje hver.
6. **`laeg`-modstriden** “ingen Gradle pr. gren” vs. “KRÆVER GRADLE” er rettet; bølge/bisect og oprydningsguard tilføjet.
7. **Registeret manglede** i `ux-review`, `ux-qa` og `verificer-paastand`. Alle tre peger nu på `docs/redesign/fundregister-*.md`.

## 3. Stadig åbent (ikke blokerende)

- **Gradle-lock:** intet værktøj håndhæver “én Gradle-kørsel”. Løsning: en filbaseret lock i `tools/` eller en `opencode`-regel; kræver egen lille runde.
- **Bølge-attribuering:** `golden-manifest-<dato>.json` er specificeret, men generatoren findes ikke. Uden den kan 161 auto-godkendte pixels ikke henføres til en gren.
- **`tools/sync-agent-rules.sh` kræver bash**, som ikke findes i denne Windows-session. Mirror blev derfor kopieret manuelt; en PowerShell-variant bør tilføjes, så `checkAgentRulesSync` kan køres uden WSL.
- **Compose-skills:** tre døde links og en dansk rest i `compose-ui-testing-patterns`; rettes i en lille docs-runde.
- **`baseline.md`:** 7 rækker mod eget loft på 5; oprydning i næste levering.

## 4. Næste handling

Skill-ændringerne spejles til `.claude/skills` og committes sammen med denne audit. Derefter går implementeringen videre med `d0-golden`, `d0-tokens` og `d0-footer`; `skill-audit` bruges, når næste skill-ændring opstår.
