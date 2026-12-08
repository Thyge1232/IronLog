---
name: review-gren
description: Frisk review af en eller flere afleverede builder-grene i IronLog — diff mod builderens commit, faste tjek for UI, logik, RD-R2, flytning og tests, dom efter SKABELONER §8. Brug HVER gang du er startet som frisk reviewer (ny session uden builder-kontekst).
---

# Review af en agentgren (IronLog, frisk reviewer)

Du har ingen kontekst ud over briefen (`docs/arkitektur/SKABELONER.md` §7). Builderens aflevering er en påstand. Grundregler: `AGENTS.md` §4. Kør aldrig `./gradlew`.

## 1. Mål grenen

- **Diff:** `git diff <base>..<builder-hash>` (eller grenens commits mod `main`).
- **Filscope & RD-R2:** kun tildelte filer er rørt; ingen ændring i RD-R2-frosne filer (`owner_decisions.md:10`) uden eksplicit undtagelse i briefen.
- **Svækkede tests:** tjek diff i `*Test.kt` for fjernede assertions/verifications, nye `@Ignore`/`@Disabled` eller slettede testfiler → hit uden begrundelse = FAIL.
- **Test-only-grene:** bekræft at nye Compose-test-API'er findes i projektets version (`onAllNodes` er medlemsfunktion, `DpRect.height` kræver import).

## 2. Faste tjek efter grentype

- **UI (hvis opgaven har tavle/handoff):** tjek mod handoff + `DESIGN.md` + `owner_decisions.md` (senere ejerbeslutninger overtrumfer arkiveret `maalbillede-v3/`): farveroller, flader, radier, touch-targets (48/56 dp), ikoner fra `icons-lucide`, ripple klippet til formen.
- **Tokens (`AGENTS.md` §5):** ingen `Color(0x...)`, rå `fontSize = N.sp`, off-grid dp eller rå `HapticFeedbackType` uden for `ui/theme/`.
- **Compose performance:** tunge objekter (`RoundedPolygon`, `Morph`, `Path`, `Brush`, `DateTimeFormatter`) caches via `remember`/`drawWithCache`/top-level; animationer og scroll-læsninger deferres til Draw/Layout-fasen; brug `FadeEdges` lambda-overloads.
- **Logik & concurrency:** kaldsvej fra skærm ned til kilden; injicerede dispatchers + `TimeSource`; `Locale.US`/`Locale.ENGLISH`; `formatWeight` kun til DB-`Double`; altid rethrow af `CancellationException`; ingen deadlocks (`toggleMutex`/`toggleDbChannel`/`saveMutex`).
- **VM-testfælder:** delt `UnconfinedTestDispatcher` mellem `MainDispatcherRule` og injicerede dispatchers; aldrig `runTest`/`advanceUntilIdle()` på `WorkoutSessionViewModel` (uendeligt midnats-loop); `unmockkStatic("androidx.room.RoomDatabaseKt")` i `@After`.
- **Flytning (refactor):** for hvert flyttet navn grep skygning (lokal variabel, parameter eller overload) i de berørte filer.
- **Død kode & hygge:** ubrugte imports/parametre, døde klik/affordances, `python tools/detect_antipatterns.py <ændrede-filer>` → 0 hits.

## 3. Håndtering af fund

- **I `/swarm` (read-only verifier):** send blokkere med eksakt `fil:linje` direkte retur til `@<builder>` så kun én agent skriver i filen; verificér rettelses-committet før PASS.
- **I enkelt-worktree-review (når briefen tillader rettelse):** konkrete småfejl kan rettes og committes med eksplicitte filstier; angiv `KRÆVER GRADLE: <TestKlasse>` hvis fixet skal måles i porten.
- Fund uden for briefens scope rapporteres som `KANDIDAT` (til `docs/redesign/implementation_log.md`), ikke som rettelse.
- **FAIL** ved brudt kontrakt/deadlock/compile-fejl eller svækkede tests.

## 4. Aflevering

Efter `SKABELONER.md` §8 (eller `@coordinator [done] VERIFIED <worker>: <commit> PASS` i `/swarm`). Alle fund angives med `fil:linje`.
