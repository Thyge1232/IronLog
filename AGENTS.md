# WORKSPACE — PROJEKTREGLER (IronLog)

Kun projektregler, der gælder på tværs af skills. Alt skill-specifikt står i `.agents/skills/<navn>/SKILL.md` (SSOT; spejles til `.claude/skills/`). Grunde, datoer og historik står i `docs/<skærm>/owner_decisions.md` og `docs/arkitektur/REGLER-HISTORIK-OG-BAGGRUND.md`.

## 1. Indgang

**Læs `docs/START-HER.md` (tilstanden), denne fil (reglerne), `docs/arkitektur/PROJEKTKORT.md` (koden) og din skill.**

| Dokument | Indhold | Opdateres |
|---|---|---|
| `docs/START-HER.md` | tilstand, worktrees, åbne punkter | ved sessionsslut |
| `docs/baseline.md` | testtal, Room-skema, røde goldens | i samme commit som tal/skema ændres |
| `docs/arkitektur/PROJEKTKORT.md` | skærme, ViewModels, DI, dataflows | i samme commit ved ny/fjernet VM/DAO/repo/migration |
| `DESIGN.md`, `PRODUCT.md` | tokens, typografi, produktscope | i samme commit som `Theme.kt`-tokens |
| `docs/<skærm>/owner_decisions.md`, `implementation_log.md` | beslutninger, kandidatfund | åbne poster lukkes i samme commit som rettelsen |
| `docs/arkitektur/SKABELONER.md` | brief-, afleverings- og domsskabeloner | når en skabelon ændres |

Kode: `app/src/main/java/com/example/mymenuapp/` (`data/local/`, `data/repository/`, `domain/`, `ui/screens/`, `ui/theme/`, `di/`; package `com.example.mymenuapp`, applicationId `com.example.ironlog`). Goldens: `app/src/test/screenshots/`. Scripts: `tools/`.

## 2. Workflow

1. **Plan:** `planlaegning` — status målt i koden, faser, acceptkriterier, fravalg. Ejerbeslutning skrives i `docs/<område>/owner_decisions.md` med ID.
2. **Brief:** `skriv-brief` — ≤ 25 linjer, kun `fil:linje`; docs committet **før** worktrees oprettes; Flash startes med `opencode run` i `agents/<slug>`.
3. **Byg:** Flash committer `refactor:` før feature, kører `detect_antipatterns.py`, aldrig Gradle.
4. **Review:** frisk session med `review-gren`, dom pr. §8; den retter småfejl selv på grenen.
5. **Land:** `laeg-agentarbejde-ind` — mål diff, flet sekventielt på `redesign`, ryd worktrees.
6. **Port:** `levering-og-efterproevning` — ét Gradle-kald, triage lag for lag; røde goldens via `golden-godkendelse`; `baseline.md` og hovedbøger i samme commit.

7. **Afslut:** `overlevering` + `/clear`; `retro` når runden er landet.
## 3. Skills

Vælg skills før opgaven; skriv valgte og fravalgte i svaret. Skill-kaldet er ufravigeligt ved hvert faseskift — at følge en skill "fra hukommelsen" tæller ikke. Mangler sessionen `Skill`-værktøjet, læses `.agents/skills/<navn>/SKILL.md` fra disk. Hvert svar, der afslutter et faseskift, slutter med `Skills: <valgt> · fravalgt: <navn (grund)>`.

| Skill | Rolle | Udløser (kort) |
|---|---|---|
| `planlaegning` | Orkestrator | plan eller ejerbeslutning omsættes til arbejde |
| `skriv-brief` | Orkestrator | enhver subagent startes |
| `laeg-agentarbejde-ind` | Orkestrator | en gren skal måles, reviewes eller flettes |
| `levering-og-efterproevning` | Orkestrator | en runde meldes færdig |
| `overlevering` | Orkestrator | sessionsslut eller compact |
| `golden-godkendelse` | Orkestrator | røde goldens, re-record, ejerens ja |
| `verificer-paastand` | Orkestrator | eksternt review/analyse skal efterprøves |
| `ux-review`, `ux-qa` | Orkestrator | skærm-audit og QA-dom |
| `ui-measure` | Orkestrator | kontrast-, pixel- eller størrelsespåstand |
| `run-ironlog` | Orkestrator | appen skal bygges, installeres eller ses på telefonen |
| `canvas` | Orkestrator | målbillede-canvasset skal rettes |
| `retro` | Orkestrator | workflow, skills eller tokenforbrug evalueres |
| `ui-builder` | Flash | UI, komponent eller skærm bygges |
| `domain-builder` | Flash | domain, data, Room, Flow, beregninger |
| `testing` | Flash | tests skrives eller fejlsøges |
| `review-gren` | Frisk reviewer | en `agents/<slug>`-gren reviewes |
| `compose-component-design`, `compose-state-and-effects`, `compose-ui-testing-patterns` | Flash | underordnede Compose-skills |
| `jetpack-compose-performance`, `edge-to-edge`, `adaptive`, `styles` | Flash/Orkestrator | globale Android-skills ved modernisering |

## 4. Roller

- **Brugeren** sætter retning og giver `"Go"` før ny implementation; under stående mandat (`docs/redesign/owner_decisions.md` #28/#29) kører køreplanen uden stop.
- **Orkestratoren** planlægger, briefer, reviewer, efterprøver, kører porte og lander på `main`. Den skriver aldrig produktionskode i hovedtråden — kun docs, kommentarer og bevist død kode. En enkelt lille rettelse er undtagelsen.
- **Flash** bygger al implementering i eget worktree. **Frisk reviewer** er en ny session, der selv retter og committer på grenen.

| Rolle | Model i dag | Startes med |
|---|---|---|
| Orkestratoren | `opencode-go/deepseek-v4.1-flash#max` (interaktiv) | brugeren |
| Flash | `opencode-go/deepseek-v4.1-flash#max` (Go-saldo) | `opencode run` |
| Frisk reviewer | samme, altid ny session | `opencode run` |

Kun DeepSeek-modeller; ingen Claude-model i nogen rolle. Roller omtales aldrig med modelnavn.

## 5. Regler

- **Grene:** ét worktree pr. skrivende agent på `agents/<slug>`; bliv i eget træ, slet kun træer du selv oprettede. Strukturændringer (filflyt, omdøbning, migrationer) tages alene, når ingen grene er åbne.
- **Commits:** eksplicitte filstier; aldrig `git add -u`, `git add -A` eller commit-plugins; `git diff --cached --name-status` før commit; ved afvist push køres `git reflog` før nyt forsøg.
- **Review:** ingen fletning uden frisk reviewer. Reviewere fordeles efter målt diff: ≤ ~800 linjer pr. reviewer (typisk 2 grene), egen reviewer over ~600 linjer. Hver gren committes på sin egen gren.
- **Gradle:** aldrig samtidige kørsler. Builders og reviewere kører aldrig Gradle — kun `python tools/detect_antipatterns.py`. Ét Gradle-kald pr. runde i hovedtræet; rød port triageres lag for lag (compile → unit → goldens → gates).
- **Goldens:** en ændret golden tæller aldrig som grøn og kræver ejerens beslutning; detaljer i `golden-godkendelse`.
- **Telefonen** er ejerens live database: aldrig `connectedAndroidTest`, aldrig afinstallere ved signeringsfejl, aldrig TalkBack. Proceduren står i `run-ironlog`.
- **Domæne:** injicér dispatchers og `TimeSource`; `currentTimeMillis()` persisterer deadlines, `elapsedRealtime()` tæller ned. Al formatering bruger `Locale.US`/`Locale.ENGLISH`; `formatWeight` kun til DB-`Double`. Forenes to definitioner af et tal, gennemgås alle filtre; ændres `AiReportEngine`, læses en reel rapport end-to-end.
- **Rækkevidde:** `fil:linje` beviser kun at koden findes — navngiv kaldsvejen fra skærmen og ned. Før sletning citeres `grep`-søgningen.
- **Præmisser:** en opgaveseddel eller et review er en påstand; tjek `owner_decisions.md` og koden, mål før du bygger. Nye fund undervejs er kandidater, ikke scope.
- **Docs:** åbne poster bruger `[ÅBEN]`, `[AUTO-BESLUTTET — kræver ejer-review]` eller `[LUKKET <dato> — <hvorfor>]` og lukkes i samme commit som rettelsen; lukkede runder arkiveres i `docs/arkiv/`. Ét faktum ét sted; andre steder henviser med `fil:linje`.
- **Svar:** nul AI-prosa; status som tabel eller ≤ 6 linjer; én statuslinje pr. faseskift.
- **Lofter:** `START-HER.md` ≤ 40 linjer · `baseline.md` ≤ 50 (5 nyeste rækker) · aktive `docs/<skærm>/*.md` ≤ 150. Grep før du læser; `overlevering` + `/clear` efter hver landet runde og senest ved kontekst ≥ 120k.

## 6. Det gør vi ikke

1. Hex-farver, rå `fontSize = N.sp` eller rå `HapticFeedbackType` uden for `ui/theme/`.
2. Skærm-review frihånds fra screenshots uden at læse koden og følge `ux-review` i begge temaer.
3. Lade en `ui-builder`-agent redigere `review-evidence.md` eller merge/slette sit eget worktree.
