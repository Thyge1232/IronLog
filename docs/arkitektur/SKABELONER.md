# Skabeloner for Subagent-Kommunikation, Handoffs og Logs (IronLog)

**Nul AI-prosa.** Kommunikér udelukkende med `fil:linje`, målte værdier, tabeller og referencer til dokumenter. Ingen indledende høflighed, ingen opsummering af samtalen, ingen essays.

---

## 1. Subagent-Brief (`Argon → Flash` via opencode eller Agent-værktøjet, maks. 25 linjer)

Giv **stier og linjenumre**, aldrig kodeuddrag eller lange forklaringer i prompten:

```markdown
- **Rolle & Skill:** Flash, `<ui-builder|domain-builder|testing>` (skill-teksten står over briefen; afleveringsformat §2, kommentarstandard §6).
- **Arbejdstræ & Startcommit:** `<sti-til-worktree>` på grenen `agents/<slug>` (udgår fra `main` @ `<hash>`).
- **Mål (1 sætning):** <Hvad der skal ændres og hvorfor>.
- **Læs kun disse filer/linjer** (altid `fil:start-slut`, også for `docs/` — aldrig hele hovedbøger/handoffs; ~4k tokens pr. agent, målt 2026-10-21):
  - `<sti/Fil.kt:start-slut>` (<hvad der ligger her>)
  - `docs/<skærm>/owner_decisions.md:<a-b>` & `docs/<skærm>/handoffs/<skærm>-handoff.md:<a-b>` (#<ID>)
- **Krav (præcis specifikation):**
  1. <Konkret ændring 1 med token/metode/type>
  2. <Konkret ændring 2>
  3. **Kommentar-sanering:** Slet/forkort alle eksisterende kommentarblokke > 3 linjer i de berørte funktioner/filer til 0–3 linjer (`python tools/detect_antipatterns.py <ændrede-filer>`).
- **Fravalg (rør IKKE):** <Filer/logik uden for scope>.
- **Verifikation:** Kør `<eksakt kommando, fx ./gradlew testDebugUnitTest --tests "..." og python tools/detect_antipatterns.py <fil>>`.
- **Aflevering:** Commit med eksplicitte filstier og svar præcis i 4-felts skabelonen (`SKABELONER.md` §2, ≤ 30 linjer).
```

Samling og token-standarder: skill `skriv-brief`. Briefens første linje henviser til skill-filen og §1b; de kopieres ikke ind.

### 1b. Fællesblok (ordret ens for alle parallelle agenter i en runde; kun henvisninger, udfyld `<hash>`)

```markdown
- **Startcommit:** står i briefens første linje. Arbejd kun i dette worktree; `docs/` røres ikke.
- **Regler (`AGENTS.md` §3 er indlæst; gentages ikke her):** *Nul AI-prosa & Kommentar-sanering*, *Eksplicitte filstier ved commit*, *Ingen samtidige Gradle-kørsler* (kun `python tools/detect_antipatterns.py <absolutte stier>`), *ViewModel- og Room-testfælder*; frosne filer: `docs/redesign/owner_decisions.md` RD-R2.
- **Aflevering:** `docs/arkitektur/SKABELONER.md` §2.
```

---

## 2. Subagent-Aflevering (`Flash → Argon`, maks. 20 linjer; én linje pr. punkt)

Ingen indledning eller afslutning uden for disse 4 punkter:

```markdown
- **Løsning:**
  - `<fil:linje>`: <1 linje om ændringen>. Gemt i: `<filsti>`. Commit: `<hash>`.
  - *Kommentar-sanering:* Fjernet `<N>` linjer gammel kommentar-prosa i `<fil>`.
  - *Fravalg:* <1 linje + reference til `docs/<skærm>/owner_decisions.md` hvis relevant>.
- **Konfidens:** `HØJ | MIDDEL | LAV`
  - Kommando: `<eksakt kørt kommando>` → `<resultat>`.
  - Kontrafaktisk: `<fil:linje>` — hvis `<betingelse>` vendes, fejler `<TestKlasse.metode>`.
- **Usikkerheder:** `<Ingen | [UMÅLT]: konkret flade der ikke kunne køres>`.
- **Mandat:** Valgt skill: `<navn>`; fravalgt: `<navn (årsag)>`. Kun tildelte filer rørt (`git show --stat <hash>`).
```

---

## 3. Handoff-Specifikation (`docs/<skærm>/handoffs/<skærm>-handoff.md`, maks. 80 linjer)

Kun tabeller og målte tal (`ui-measure`). Ingen kodeblokke, ingen essays:

```markdown
# Handoff: `<skærm>` (<ÅÅÅÅ-MM-DD>)
- **Kilder & Evidens:** `<ComposeFil.kt>`, `docs/<skærm>/owner_decisions.md`, `docs/<skærm>/review-evidence.md`.
- **Score:** `<X.X / 5.0>` · **Bevar (rør ikke):** 1) `<styrke 1>`, 2) `<styrke 2>`.

## Action-tabel
| ID | Sev | Fil:Linje / Komponent | Målt Problem (Mørk / Lys) | Måltilstand (Tokens / dp / Copy) | Acceptkriterium (Målbart) |
|---|---|---|---|---|---|
| `#ID-1` | High | `Fil.kt:120` | Kontrast 2,8:1 (lys), target 36dp | `onSurfaceVariant`, `minHeight = 48.dp` | ≥ 4,5:1 i begge temaer (`uimeasure.py`), bounds ≥ 48dp |
```

---

## 4. Hovedbogsposter (`implementation_log.md` & `owner_decisions.md`, maks. 8 linjer pr. post)

### `docs/<skærm>/implementation_log.md`
```markdown
### [<ÅÅÅÅ-MM-DD>] #<ID> — `IMPLEMENTED | SKIPPED | BLOCKED | SUPERSEDED BY #<ID>` (`<commit>`)
- **Ændring:** `<fil:linje>` — <1–2 linjer om løsning + fravalg>.
- **Verifikation:** `<kommando / testnavn>`. **Nye fælder:** `<ingen | 1 linje>`.
```

### `docs/<skærm>/owner_decisions.md`
```markdown
### [<ÅÅÅÅ-MM-DD>] #<ID> — <Kort titel>
- **Beslutning:** <1–2 linjer: hvad gælder og hvilket alternativ blev fravalgt>. (`<fil:linje>`).
- **Status:** `[ÅBEN] | [AUTO-BESLUTTET — kræver ejer-review] | [LUKKET <dato> — <hvorfor>]`
```

---

## 5. QA-Rapport (`docs/<skærm>/qa-report.md`, maks. 40 linjer pr. runde)

```markdown
## [<ÅÅÅÅ-MM-DD>] Runde <X>/3 — `<PASS | FAIL | PARTIAL>` (`<N>` forskelle tilbage)
- **Porte:** `testDebugUnitTest` (`<tests>/<suites>`), `assembleDebug` (`<status>`), `verifyDesign` (`<status>`).

| ID | Dom | Sev | Evidens (`fil:linje` + målt værdi) | Handling (`FIX [id]`) |
|---|---|---|---|---|
| `#ID-1` | `PASS` | — | `Fil.kt:122`, målt 7,4:1 mørk / 6,8:1 lys, 48dp | Ingen |

### Nummereret forskelsliste (til `ui-builder`)
1. *(Tom hvis alle er PASS)*
```

---

## 6. Kodekommentar-standard (0–3 linjer MAX)

- **Regel:** En kommentar i kode (inkl. KDoc) må være **0–3 linjer**. Kun ikke-indlysende *hvorfor* (invariant/grænse) + evt. pointer til hovedbog (`Se docs/<skærm>/owner_decisions.md #ID`).
- **Forbudt:** Historiske anekdoter (*"Det gik galt 2026-08-12 fordi..."*), gentagelse af koden eller lange udredninger.
- **Eksempel:**
  ```kotlin
  // FORBUDT (25 linjers AI-prosa om historik og overvejelser)
  // TILLADT (1–2 linjer):
  // Pinner dato så uge-labels på x-aksen er deterministiske i Roborazzi-goldens (regel 12).
  ```

---

## 7. Reviewer-Brief (`Argon → frisk Argon` via Agent-værktøjet `model: opus`, eller ny `opencode run`-session ved test-/docs-/flyttegrene (`AGENTS.md` *Subagenter og modeller*), maks. 20 linjer)

```markdown
Rolle: frisk Argon-reviewer & fixer (`AGENTS.md` er indlæst; læs den ikke igen). Læs kun diffen og de linjer, tjekkene nævner.
Grene (<kun test | UI | domæne>; formål: <1 sætning + ID'er>):
- `<worktree>` / `agents/<slug>`: `<filer>` (<+N tests / ændring>).
Målt af Argon (gentag ikke): compile grøn; `<TestKlasse>` <N> grønne; mutation af <regel> gav <N> røde; detect_antipatterns <OK | hits>.
Tjek pr. gren (`git diff main...agents/<slug>`):
1. Kun tildelte filer (sammenlign med Mandat).
2. <Specifik risiko 1, fx test asserter reglen og ikke `any()`>.
3. <Specifik risiko 2, fx kontrast i begge temaer med `uimeasure.py`>.
4. `python tools/detect_antipatterns.py <absolutte stier>` → 0 hits; kendte hits: `<fil:linje>`.
Ret konkrete fejl SELV på grenen (`git add <fil>`, commit med `Co-Authored-By`). Ændret kode → skriv `KRÆVER GRADLE: <TestKlasse>`.
Aflevering: §8.
```

---

## 8. Review-Dom (`frisk Argon → Argon`, maks. 15 linjer)

```markdown
| Gren | Dom | Rettelse (commit) | KRÆVER GRADLE |
|---|---|---|---|
| `agents/<slug>` | `PASS | FAIL` | `<hash>: <1 linje> | ingen` | `<TestKlasse> | nej` |

Tjek OK: <numre>. Kun afvigelser skrives ud: `Tjek <n>: <fil:linje> — <fund, 1 linje>`.
KANDIDAT: <fund uden for scope, fil:linje> (højst 3).
detect_antipatterns: `OK 0` | `<fil>: <N> hits`.
FAIL-grund (kun ved FAIL): <fundamental fejl + fil:linje>.
Skills: <valgt> · fravalgt: <navn (grund)>
```

---

## 9. Stikprøve-/Verifikations-Brief (læse-opgave, maks. 15 linjer)

```markdown
Rolle: uafhængig reviewer. Worktree `<sti>` @ `<hash>`. FORBUDT: redigere, committe, ./gradlew, adb.
Opgave: stikprøv <N> <regler/påstande> i `<dokument>` mod koden.
Udvælgelse: <dækningskrav, fx ≥ 1 pr. sektion, ≥ 4 markeret [UTESTET]>.
Pr. punkt: (a) kode på angivet `fil:linje` ±3, (b) beskrivelse korrekt, (c) testkolonne korrekt.
Aflevering ≤ 30 linjer: tabel `# | Punkt | Kode OK | Beskrivelse OK | Test OK | evidens` · `Resultat: N/<N>` · `række → ny tekst` pr. fejl · `Overset:` højst 3.
```

---

## 10. Status til ejeren (Argon → ejer; ≤ 6 linjer eller én tabel)

```markdown
| Spor/gren | Status | Målt |
|---|---|---|
| `<slug>` | startet · afleveret · reviewet · landet | `<tests>/<suites>`, `<commit>` |

Næste: <én handling>. Kræver ejer: <spørgsmål | intet>.
Ikke tjekket / risiko: <hvad der ikke blev målt eller kørt, og den risiko ejeren skal kende | intet>.
Skills: <valgt> · fravalgt: <navn (grund)>
```

---

## 11. Peer-besked (session → session via SendMessage, 1–3 linjer)

```markdown
<session-navn> (<rolle>) <handling> på <gren/worktree/main/Gradle> nu. Rører du <samme ressource>? Svar med gren/worktree, ellers antager jeg fri bane.
```

---

## 12. Commit-besked

```text
<type>(<område>): <hvad, ≤ 72 tegn> — <målt resultat, fx 1078/106 0 fejl>

Co-Authored-By: <model> <noreply@anthropic.com>
```
`type` ∈ `feat | fix | test | refactor | docs | chore`. Ren flyt-commit: `refactor(<område>): flyt <X> til <fil> (ingen adfærdsændring)`.

---

## 13. Enkeltlinjer (hovedbøger)

- **Kandidatfund** (`docs/<område>/implementation_log.md`): `- [ÅBEN] <ID|KANDIDAT> <ÅÅÅÅ-MM-DD>: <fund> (`<fil:linje>`) — fundet under <runde>; bygges ikke uden ejerbeslutning.`
- **Trin lukket:** `Trin <n> [LUKKET <ÅÅÅÅ-MM-DD> — <målt resultat>; <commits>; tilbage: <rest | intet>]`
- **Baseline-række:** kolonnerne i `docs/baseline.md` §1.
- **Overlevering:** `docs/START-HER.md` §0 efter skill `overlevering`.
