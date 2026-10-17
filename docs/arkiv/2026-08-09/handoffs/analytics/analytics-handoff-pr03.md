# HANDOFF — analytics · PR-03: målt recovery bliver et input til dommen

Skrevet 2026-08-14. Egen fil, ikke en ny version af `analytics-handoff.md`.

**LÆS FØRST:** denne runde må ikke bygges før `agents/formgap-card` (FGC-01) er merget i
`ux/fase-1`. Begge rører `AnalyticsViewModel.kt`, og FGC-01 fjerner state-felter i samme fil.
Cut et **frisk** worktree fra `ux/fase-1` efter den merge. Dette træ
(`agents/readiness-corroboration`) bærer kun designet og denne handoff.

---

## Baggrund

De tre målte wellness-kanaler — søvn, livsstress, session-RPE — gemmes
(`PlannedWorkout.kt:24-26`), beregnes (`AnalyticsViewModel.kt:593` `setupReadinessFlow`) og
tegnes. **De når aldrig en dom.** `ReadinessAdvisor.verdictFor` får kun `fatiguePercent` fra
Form Gap (`AnalyticsViewModel.kt:1036-1037`).

Det er ikke en manglende beregning. Det er en manglende ledning: `setupReadinessFlow` er et
selvstændigt flow, hvis eneste aftager er grafens model producer.

**Præmissen er ændret siden designet blev skrevet.** Ejeren har 2026-08-14 besluttet at fjerne
Form Gap-grafen (FGC-01) efter at have konstateret at kurven aldrig krydser 3 %. Form Gap er
dermed et **internt sikkerhedsnet**, ikke appens fatigue-signal: dens rolle er at holde
`fatigueContradicted` sand, hvilket forhindrer et forkert deload-råd. Se
`docs/product-review/2026-08-14-form-gap-audit.md`.

Konsekvensen for denne runde: **wellness bliver den eneste kanal, der reelt kan sige "jeg har det
skidt".** `ReadinessTrend.kt:33-41` argumenterer selv for hvorfor det er den rigtige kanal til
det — Form Gap er *udledt* af e1RM og kvantiseret i ~3 %-trin; de tre kanaler er *målte*, og
deres svaghed er subjektivitet, ikke aritmetik.

## Ejerens fire beslutninger, 2026-08-14

| # | Spørgsmål | Valg |
| --- | --- | --- |
| D1 | Hvilket tal fra de tre kanaler? | **Middel af de kanaler der er udfyldt** |
| D2 | Tærskel på 0–10-skalaen? | **≥ 6,5** |
| D3 | Hvad skal signalet gøre? | **Blokere `fatigueContradicted`** |
| D4 | Pålidelighedsgate? | **≥ 50 % af de seneste 8 sessioner** |

D2 er ikke målt mod data — det er et gæt, valgt parallelt med
`FormGapCalculator.RPE_HARD_THRESHOLD = 6.5f`. Skriv det i KDoc'en, så det ikke senere læses som
et fund.

---

## AC1 — ny ren funktion i `domain/`

Ny fil `domain/WellnessSignal.kt`. Ingen Android-afhængigheder, testbar uden ViewModel — samme
form som `ReadinessAdvisor` og `FormGapCalculator`.

```
fun compute(sessions: List<SessionReadiness>, today: LocalDate): WellnessReading
```

hvor `WellnessReading` bærer `elevated: Boolean` og `reliable: Boolean`.

**Reglen:**

1. Tag de seneste **8** sessioner (`TRAILING_SESSIONS`), samme form som
   `FormGapCalculator.COMPLIANCE_TRAILING_SESSIONS`.
2. **Pålidelighed:** mindst **50 %** af dem skal bære mindst ét af de tre svar. Består den ikke,
   er `reliable = false` og `elevated` er meningsløs — se AC3 for hvad det betyder.
3. **Værdi:** for hver session med mindst ét svar, tag middel af de kanaler der ER udfyldt.
   Derefter middel over de sessioner. En manglende kanal trækker altså ikke ned.
4. `elevated = mean >= 6.5f`.

**Normaliseringen SKAL genbruges, ikke kopieres.** De tre kanaler lægges på 0–10 hvor op = værre,
og reglen står i `ReadinessTrendCalculator:95-102`:

| Kanal | Omregning |
| --- | --- |
| `sessionFatigue` | ingen (allerede 0–10) |
| `lifeStress` | `× FIVE_POINT_TO_TEN` |
| `sleepQuality` | `(6 − v) × FIVE_POINT_TO_TEN` |

`FIVE_POINT_TO_TEN` er i dag `private` i `ReadinessTrendCalculator`. Gør den `internal`, eller
flyt normaliseringen til én delt funktion begge kalder. **Skriv den ikke af.** To definitioner af
samme omregning én fil fra hinanden er CLAUDE.md regel 14's fejlform, og den har kostet denne
kodebase tre gange.

## AC2 — ledningen

`setupReadinessFlow` (`AnalyticsViewModel.kt:593`) henter allerede sessionerne. **Hent dem ikke
igen** — del dem, så grafen og dommen ser samme data.

Wellness-signalet skal ind i den combine, der bygger dommen (~`AnalyticsViewModel.kt:1029`), på
linje med `fatiguePercent`/`fatigueReliable`.

## AC3 — `verdictFor`

To nye parametre, begge med default så eksisterende kald og tests ikke brydes:

```
wellnessElevated: Boolean = false,
wellnessReliable: Boolean = false
```

Ændringen i `ReadinessAdvisor.kt:70-73`:

- `fatigueCorroborated` — uændret.
- `fatigueContradicted` — må **ikke** længere være sand, når wellness er pålidelig og forhøjet.

**Et upålideligt wellness-signal modsiger ikke.** Det holder bare sin påstand tilbage, præcis som
`fatigueReliable` allerede gør. Fravær af bevis er ikke bevis på friskhed —
`verdictFor`s KDoc linje 32-34 siger det allerede om den anden kanal.

## AC4 — den nye gren, og hvorfor den er nødvendig

Blokeres `fatigueContradicted` uden videre, falder REGRESSING igennem til `else`, som siger
**"Deload recommended."** Det ville få appen til at foreskrive deload *oftere* — stik imod den
stående regel fra 2026-08-14: *dommen konstaterer stagnation på øvelsesniveau og anbefaler ikke
deload.*

Indsæt derfor en gren **før** `inHighVolumeBlock`, som rammer når wellness blokerer. Den
konstaterer og foreskriver ikke:

| Felt | Forslag |
| --- | --- |
| tone | `WARN` |
| ikon | `TREND_DOWN` |
| headline | `"REGRESSING — recovery reported low"` |
| detail | `"1RM trend $kg over ${weeks}w, Form Gap only $gap. Your own sleep and stress disagree."` |

**Tegntallene er talt i hånden og skal efterprøves mod testene**, ikke mod hvordan de læser her.
Budgetterne er 35 for headline og 115 for detail, testhåndhævede, og to strenge har allerede
truncated usete (`verdictFor` KDoc `:43-54`).

Grenen må **ikke** påstå fatigue via `fatiguePhrase` — den fyrer netop når Form Gap er lav.

## AC5 — tests

- Begge enige (Form Gap høj, wellness høj)
- Begge lave → `fatigueContradicted` sand som før
- **Wellness høj, Form Gap lav → den nye gren, ikke "try a heavier single"**
- Wellness høj men gate ikke bestået → opfører sig som før
- Ingen wellness-data overhovedet
- `WellnessSignal` selv: gate ved præcis 50 %, session med kun én kanal udfyldt, tom liste,
  omregningen af alle tre kanaler mod `ReadinessTrendCalculator`s egne værdier

## AC6 / AC7

`./gradlew testDebugUnitTest` og `./gradlew assembleDebug`, hver for sig, begge grønne. Tæl
testene i `app/build/test-results/` ved at parse XML-attributterne og skriv tallet i
`docs/baseline.md`.

---

## Fælder

1. **Vinduerne matcher ikke.** Form Gap er 10 dages akut mod 42 dages kronisk; wellness er de
   seneste 8 sessioner. To signaler kan derfor være uenige udelukkende på grund af vinduet.
   **Skriv det i KDoc'en dér hvor sammenligningen sker.** Det er ikke en showstopper, men det er
   ikke selvindlysende for den næste læser.
2. **Rør ikke ordlyden i de eksisterende grene.** Forslag B og C fra PR-09 er fravalgt af ejeren.
3. **Rør ikke telefonen.** Ingen adb, aldrig `connectedAndroidTest` (CLAUDE.md regel 3b).
4. **Ingen ny skærm, intet nyt felt, ingen migration.** Alle data findes.

## Log

Valg og fravalg i `docs/analytics/owner_decisions.md` og `implementation_log.md`.
**Commit ikke uden at blive bedt om det.**
