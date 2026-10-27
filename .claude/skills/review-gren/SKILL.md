---
name: review-gren
description: Frisk review og rettelse af én eller to afleverede agents/<slug>-grene i IronLog — diff mod builderens commit, faste tjek for UI, logik, flytning og tests, småfejl rettes og committes selv, dom efter SKABELONER §8. Brug HVER gang du er startet som frisk Flash-reviewer (ny opencode-session) på en builders gren.
---

# Review af en agentgren (IronLog, frisk reviewer)

Du har ingen kontekst ud over briefen (`docs/arkitektur/SKABELONER.md` §7). Builderens aflevering er en påstand. Regler: `AGENTS.md` §4 (gentages ikke). Ingen Gradle.

## 1. Mål grenen
- Diff: `git diff <base>..<builder-hash>` fra briefen (ikke grenens HEAD, hvis andre har committet siden).
- Kun de tildelte filer; ingen ViewModel, data eller logik i et UI-spor; signaturer uændrede, medmindre briefen kræver andet.
- Svækkede tests: `git diff <base>..<builder-hash> -- '*Test.kt' | grep -nE '^-.*(assert|verify|expect)|^\+.*@(Ignore|Disabled)|^deleted file'` → hit uden begrundelse = FAIL.
- **Test-only-gren:** kontrollér at hver ny API findes i denne Compose-version (fx `DpRect.height` er en extension-property og kræver import; `import androidx.compose.ui.test.onNode`/`onAllNodes` findes ikke — de er medlemmer) — gaten kan ikke kompilere, og hverken builder eller reviewer må køre Gradle (målt 2026-10-26: to grene stoppede porten med hver sin import).

## 2. Faste tjek efter grentype
- **UI mod tavle:** læs kun de tavle-linjer (`docs/redesign/handoffs/maalbillede-v3/`), komponenten svarer til, i mørk og lys: farveroller, flader, radier, størrelser (touch 48/56dp), vægte (kun 500·650·800), ikoner fra `icons-lucide`, indication/ripple klippet til formen, faste højder. Afvigelse = ret eller fund med `tavle:linje`.
- **Tokens:** ingen `Color(0x…)`, rå `.sp`, dp uden for 4dp-gitteret eller rå `HapticFeedbackType` uden for `ui/theme/`; nyt token kun hvis intet eksisterende har samme værdi, og så med linje i `DESIGN.md` (`checkDesignSync`).
- **Compose:** `remember` om dyre objekter (`RoundedPolygon`, `Morph`, `Path`); animationsværdier læses i draw-fasen hvor muligt; motion fra `ui/theme/`.
- **Logik:** kaldsvej fra skærm ned til den, der *sætter* betingelsen; injicerede dispatchers og `TimeSource`; `Locale.US`; `formatWeight` kun på `Double` fra databasen; VM-testfælder (`AGENTS.md` §3).
- **Flytning (R-spor):** for hvert flyttet navn grep samme navn som parameter, lokal variabel eller overload i de berørte filer (skygning; 2 compile-fejl overset 2026-10-24).
- **Tests:** imports og konstruktører findes i kilden; testnavne uden punktum; screenshot-tests dækker de tilstande, briefen kræver, i begge temaer.
- **Død kode:** ubrugte parametre/imports, links uden klik (død affordance).
- `python tools/detect_antipatterns.py <absolutte stier>` → 0.

## 3. Ret selv
- Konkrete småfejl rettes på grenen i dens worktree: `git add <fil>`, `git diff --cached --name-status`, commit med `Co-Authored-By`. Ændret kode committes; skriv `KRÆVER GRADLE: <TestKlasse>`, hvis fixet skal måles før fletning — Orkestratoren kører målingen.
- Uden for briefens scope → `KANDIDAT` (alle fund, én linje hver), ikke rettet; kandidaten skrives i `docs/redesign/fundregister-*.md` af Orkestratoren.
- FAIL kun ved fundamentalt forfejlet arkitektur eller svækkede tests.

## 4. Aflevering
`SKABELONER.md` §8. Skriv alle fund ud med `fil:linje` (også rettede), så Orkestratoren kan sammenligne.
