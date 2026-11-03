# WORKSPACE — PROJEKTREGLER (IronLog)

Kun projektregler, der gælder på tværs af skills. Alt skill-specifikt står i `.agents/skills/<navn>/SKILL.md` (SSOT; spejles til `.claude/skills/`). Grunde, datoer og historik står i `docs/<skærm>/owner_decisions.md` og `docs/arkitektur/REGLER-HISTORIK-OG-BAGGRUND.md`.

## 1. Indgang

**Læs `docs/START-HER.md` (tilstanden), denne fil (reglerne), `docs/arkitektur/WORKFLOW.md` (workflow og dokumenttabel), `docs/arkitektur/PROJEKTKORT.md` (koden) og din skill.**

## 2. Skills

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
| `retro` (global: `~/.claude/skills/retro/SKILL.md`) | Orkestrator | workflow, skills eller tokenforbrug evalueres |
| `ui-builder` | Flash | UI, komponent eller skærm bygges |
| `domain-builder` | Flash | domain, data, Room, Flow, beregninger |
| `testing` | Flash | tests skrives eller fejlsøges |
| `review-gren` | Frisk reviewer | en `agents/<slug>`-gren reviewes |
| `compose-component-design`, `compose-state-and-effects`, `compose-ui-testing-patterns` | Flash | underordnede Compose-skills |
| `skill-audit` | Orkestrator | ejeren spørger om skills er passende |

## 3. Roller

- **Brugeren** sætter retning. Stående mandat (`docs/redesign/owner_decisions.md` #28/#29/#71) gælder som standard i designrunden: Orkestratoren vælger, logger `[AUTO-BESLUTTET — kræver ejer-review]` og fortsætter uden at spørge. Uden for mandatet kræves `"Go"`.
- **Orkestratoren** planlægger, briefer, reviewer, efterprøver, kører porte og lander på `main`. Den skriver aldrig produktionskode i hovedtråden — kun docs, kommentarer og bevist død kode. En enkelt lille rettelse er undtagelsen.
- **Flash** bygger al implementering i eget worktree. **Frisk reviewer** er en ny session, der selv retter og committer på grenen.
- **Subagenter** overvejes altid ved større opgaver og ved eksterne reviews/analyser. Mindst én bruges til uafhængig verifikation, når opgaven kan deles uden dobbeltarbejde.

| Rolle | Model i dag | Startes med |
|---|---|---|
| Orkestratoren | Claude Opus (interaktiv) | brugeren |
| Flash | DeepSeek via opencode | `opencode run --auto` i eget worktree (`skriv-brief` §Opencode) |
| Frisk reviewer | DeepSeek via opencode, altid ny session | `opencode run` i grenens worktree (`review-gren`) |

Modelvalget følger `owner_decisions.md` #122 (ophæver modeldelen af #103/#117); højst 20 samtidige spor (#105). Roller omtales aldrig med modelnavn.

## 4. Regler

- **Grene:** ét worktree pr. skrivende agent på `agents/<slug>`; bliv i eget træ, slet kun træer du selv oprettede. Strukturændringer (filflyt, omdøbning, migrationer) tages i et vindue mellem bølger, hvor ingen skrivende grene er åbne.
- **Parallelisme:** brug så mange parallelle spor og subagenter som opgaven kan bære. Skrivende spor skal have **disjunkte filgrupper**; rører to spor samme fil/ViewModel, kører de i rækkefølge. Antallet er ikke loftet — overlappende filer er.
- **Commits:** eksplicitte filstier; aldrig `git add -u`, `git add -A` eller commit-plugins; `git diff --cached --name-status` før commit; ved afvist push køres `git reflog` før nyt forsøg.
- **Review:** ingen fletning uden frisk reviewer. Reviewere fordeles efter målt diff: ≤ ~800 linjer pr. reviewer (typisk 2 grene), egen reviewer over ~600 linjer. Hver gren committes på sin egen gren.
- **Gradle:** aldrig samtidige kørsler. Builders og reviewere kører aldrig Gradle — kun `python tools/detect_antipatterns.py`. Ét Gradle-kald pr. runde i hovedtræet; rød port triageres lag for lag (compile → unit → goldens → gates).
- **Goldens:** en ændret golden tæller aldrig som grøn; optagelse kræver en registreret beslutning. I designrunden er `[AUTO-BESLUTTET — kræver ejer-review]` nok (#28/#71), og posten registreres i `baseline.md` §3; detaljer i `golden-godkendelse`.
- **Telefonen** er ejerens live database: aldrig `connectedAndroidTest`, aldrig afinstallere `com.example.ironlog` — den eneste app; alle installationer rammer den rigtige database (#134), aldrig TalkBack. Proceduren står i `run-ironlog`.
- **Domæne:** injicér dispatchers og `TimeSource`; `currentTimeMillis()` persisterer deadlines, `elapsedRealtime()` tæller ned. Al formatering bruger `Locale.US`/`Locale.ENGLISH`; `formatWeight` kun til DB-`Double`. Forenes to definitioner af et tal, gennemgås alle filtre; ændres `AiReportEngine`, læses en reel rapport end-to-end.
- **Rækkevidde:** `fil:linje` beviser kun at koden findes — navngiv kaldsvejen fra skærmen og ned. Før sletning citeres `grep`-søgningen.
- **Præmisser:** en opgaveseddel eller et review er en påstand; tjek `owner_decisions.md` og koden, mål før du bygger. Nye fund undervejs er kandidater, ikke scope.
- **Docs:** åbne poster bruger `[ÅBEN]`, `[AUTO-BESLUTTET — kræver ejer-review]` eller `[LUKKET <dato> — <hvorfor>]` og lukkes i samme commit som rettelsen; lukkede runder arkiveres i `docs/arkiv/`. Ét faktum ét sted; andre steder henviser med `fil:linje`.
- **Svar:** nul AI-prosa, konklusionen først. Kort besked som standard: **op til 3 linjer + tabel** ved 3+ målbare ting. Længere er tilladt, når ejeren beder om uddybning, ved interview/valgmuligheder og i en overlevering. Ingen status, når intet er ændret.
- **Lofter:** `START-HER.md` ≤ 40 linjer · `baseline.md` ≤ 50 (5 nyeste rækker) · aktive `docs/<skærm>/*.md` ≤ 150. Grep før du læser; `overlevering` skrives kun, når ejeren kalder `/overlevering`, og `/clear` køres senest ved kontekst ≥ 120k.

## 5. Det gør vi ikke

1. Hex-farver, rå `fontSize = N.sp` eller rå `HapticFeedbackType` uden for `ui/theme/`.
2. Skærm-review frihånds fra screenshots uden at læse koden og følge `ux-review` i begge temaer.
3. Lade en `ui-builder`-agent redigere `review-evidence.md` eller merge/slette sit eget worktree.
