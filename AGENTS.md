# WORKSPACE — PROJEKTREGLER (IronLog)

Kun projektregler, der gælder på tværs af skills. Alt skill-specifikt står i `.agents/skills/<navn>/SKILL.md` (SSOT; spejles til `.claude/skills/`). Grunde, datoer og historik står i `docs/redesign/owner_decisions.md` og `docs/arkitektur/REGLER-HISTORIK-OG-BAGGRUND.md`.

## 1. Indgang

**Læs `docs/START-HER.md` (tilstanden), denne fil (reglerne), `docs/arkitektur/WORKFLOW.md` (workflow og dokumenttabel), `docs/arkitektur/PROJEKTKORT.md` (koden) og din skill.**

## 2. Skills

Vælg skills før opgaven; skriv valgte og fravalgte i svaret. Skill-kaldet er ufravigeligt ved hvert faseskift — at følge en skill "fra hukommelsen" tæller ikke. Mangler sessionen `Skill`-værktøjet, læses `.agents/skills/<navn>/SKILL.md` fra disk. Hvert svar, der afslutter et faseskift, slutter med `Skills: <valgt> · fravalgt: <navn (grund)>`.

| Skill | Rolle | Udløser (kort) |
|---|---|---|
| `planlaegning` | Koordinator | plan eller ejerbeslutning omsættes til arbejde |
| `skriv-brief` | Koordinator | enhver subagent eller swarm-worker startes |
| `laeg-agentarbejde-ind` | Koordinator | en gren skal måles, reviewes eller flettes |
| `levering-og-efterproevning` | Koordinator | en runde meldes færdig |
| `overlevering` | Koordinator | sessionsslut eller compact |
| `golden-godkendelse` | Koordinator | røde goldens, re-record, ejerens ja |
| `verificer-paastand` | Koordinator | eksternt review/analyse skal efterprøves |
| `ux-review`, `ux-qa` | Koordinator | skærm-audit og read-only visuel/UX QA |
| `ui-measure` | Koordinator | kontrast-, pixel- eller størrelsespåstand |
| `run-ironlog` | Koordinator | appen skal bygges, installeres eller ses på telefonen |
| `skill-audit` | Koordinator | ejeren spørger om skills/regler skal ændres |
| `retro` | Koordinator | workflow, skills eller tids-/tokenforbrug evalueres (`/retro`) |
| `canvas` `[arkiv]` | Koordinator | kun ved eksplicit redigering af v56-canvasset |
| `ui-builder` | Builder | UI, komponent eller skærm bygges |
| `domain-builder` | Builder | domain, data, Room, Flow, beregninger |
| `testing` | Builder | tests skrives eller fejlsøges |
| `review-gren` | Frisk reviewer | en afleveret gren reviewes før fletning |
| `compose-component-design`, `compose-state-and-effects`, `compose-ui-testing-patterns` | Builder | underordnede Compose-skills |

## 3. Roller

- **Brugeren** sætter retning. Stående mandat (`docs/redesign/owner_decisions.md` #28/#29/#71) gælder som standard: Koordinatoren vælger, logger `[AUTO-BESLUTTET — kræver ejer-review]` og fortsætter uden at spørge. Uden for mandatet (fx RD-R2-frosne filer) kræves `"Go"`.
- **Koordinatoren** (Orkestratoren) planlægger, briefer, efterprøver, kører porte og lander på `main`. Den skriver ikke produktionskode i hovedtråden — kun docs, kommentarer, død kode og en enkelt lille rettelse ved behov.
- **Builder** bygger al implementering i eget isoleret worktree (`/swarm` `workspace: "share"`, subagent eller `tools/new-worktree.sh`).
- **Frisk reviewer** kører altid i en ny session uden builder-kontekst og godkender eller sender retur før fletning.
- **Parallelisme & verifikation:** Brug parallelle spor og mindst én uafhængig verifier ved større opgaver og eksterne analyser. Roller omtales aldrig med modelnavn — model og runtime følger brugerens aktuelle session (native `/swarm`, subagenter eller ekstern CLI).

## 4. Regler

- **Grene:** ét worktree pr. skrivende agent på `main` (#134); bliv i eget træ, slet kun træer du selv oprettede. Strukturændringer (filflyt, omdøbning, migrationer) tages i et vindue mellem bølger, hvor ingen skrivende grene er åbne.
- **Parallelisme:** brug så mange parallelle spor som opgaven kan bære (loft 20, #105). Skrivende spor skal have **disjunkte filgrupper**; rører to spor samme fil/ViewModel, kører de i rækkefølge.
- **Commits:** eksplicitte filstier; aldrig `git add -u`, `git add -A` eller commit-plugins; `git diff --cached --name-status` før commit; ved afvist push køres `git reflog` før nyt forsøg.
- **Review:** ingen fletning uden frisk reviewer. Fordel reviewere efter målt diff (≤ ~800 linjer pr. reviewer). Hver gren committes på sin egen gren.
- **Gradle:** aldrig samtidige kørsler. Builders og reviewere kører aldrig Gradle — kun `python tools/detect_antipatterns.py`. Ét samlet Gradle-kald i hovedtræet efter fletning; rød port triageres lag for lag (compile → unit → goldens → gates).
- **Goldens:** en ændret golden tæller aldrig som grøn; optagelse kræver en registreret beslutning (`[AUTO-BESLUTTET — kræver ejer-review]` i `baseline.md` §3 under #28/#71; detaljer i `golden-godkendelse`).
- **Telefonen** er ejerens live database (`com.example.ironlog`, #134): aldrig `connectedAndroidTest`, aldrig afinstallere appen, aldrig TalkBack (`touch_exploration_enabled`), aldrig `adb shell svc`. Proceduren står i `run-ironlog`.
- **Domæne:** injicér dispatchers og `TimeSource`; `wallClockMs()` (`currentTimeMillis`) persisterer deadlines, `elapsedRealtimeMs()` tæller ned. Al formatering bruger `Locale.US`/`Locale.ENGLISH`; `formatWeight` kun til DB-`Double` (beregnede kg bruger `formatComputedKg`). Genkast altid `CancellationException`. Forenes to definitioner af et tal, gennemgås alle filtre; ændres `AiReportEngine`, læses en reel rapport end-to-end.
- **Rækkevidde:** `fil:linje` beviser kun at koden findes — navngiv kaldsvejen fra skærmen og ned. Før sletning citeres `grep`-søgningen.
- **Præmisser:** en opgaveseddel eller et review er en påstand; tjek `owner_decisions.md` og koden, mål før du bygger. Nye fund undervejs er kandidater, ikke scope.
- **Docs & scripts:** åbne poster bruger `[ÅBEN]`, `[AUTO-BESLUTTET — kræver ejer-review]` eller `[LUKKET <dato> — <hvorfor>]` og lukkes i samme commit som rettelsen; lukkede runder arkiveres i `docs/arkiv/`. Ét faktum ét sted; andre steder henviser med `fil:linje`. På Windows køres `tools/*.sh` med Git Bash (`"C:\Program Files\Git\bin\bash.exe"`).
- **Svar:** nul AI-prosa, konklusionen først. Kort besked som standard: **op til 3 linjer + tabel** ved 3+ målbare ting. Længere er tilladt ved uddybning, interview/valgmuligheder og overlevering. Ingen status når intet er ændret.
- **Lofter:** `START-HER.md` ≤ 40 linjer · `baseline.md` ≤ 50 (5 nyeste rækker) · aktive `docs/<område>/*.md` ≤ 150. Grep før du læser; `START-HER.md` skrives kun ved `/overlevering` eller eksplicit opdatering.

## 5. Det gør vi ikke

1. Hex-farver, rå `fontSize = N.sp` eller rå `HapticFeedbackType` uden for `ui/theme/`.
2. Skærm-review frihånds fra screenshots uden at læse koden og følge `ux-review` i begge temaer.
3. Lade en `ui-builder`-agent redigere `review-evidence.md` eller merge/slette sit eget worktree.
