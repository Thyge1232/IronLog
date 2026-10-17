# PR-03 — design før implementering

Skrevet 2026-08-14 i `agents/readiness-corroboration`. **Ikke en handoff.** Fire beslutninger
skal træffes af ejeren først, fordi de ændrer hvad appen fortæller brugeren (CLAUDE.md regel 16).

Fundet står i `docs/product-review/2026-08-14-product-review-delta.md` som PR-03, `High`.

---

## Hvad der faktisk er galt

Ikke en manglende beregning. **En manglende ledning.**

| Hvad | Hvor |
| --- | --- |
| De tre målte kanaler gemmes | `PlannedWorkout.kt:24-26` |
| De hentes og beregnes | `AnalyticsViewModel.kt:593` `setupReadinessFlow()` |
| De ender i grafens model producer | `AnalyticsViewModel.kt:602-612` |
| Dommen henter sine tal fra `_kpiData` | `AnalyticsViewModel.kt:557`, `:1036-1037` |

`setupReadinessFlow` er et selvstændigt flow, hvis eneste aftager er kortet. Dommen ser det aldrig.

`ReadinessAdvisor.kt:70-73` afgør i dag alt om fatigue ud fra Form Gap alene:

```kotlin
val fatigueCorroborated = fatigueReliable && fatiguePercent >= NOTABLE_GAP_PERCENT
val fatigueContradicted = fatigueReliable && fatiguePercent < NOTABLE_GAP_PERCENT
```

`ReadinessTrend.kt:33-41` argumenterer selv for hvorfor det er utilstrækkeligt: Form Gap er
**udledt** af e1RM, kvantiseret i ~3 %-trin af rep-tallet, og dens baseline absorberer hvert dyk,
så den falder mod nul præcis når fatigue er vedvarende. De tre kanaler er **målte**. Deres svaghed
er subjektivitet, ikke aritmetik — en anden svaghed, hvilket er hele pointen med at vise dem ved
siden af hinanden. De bekræfter eller modsiger bare aldrig hinanden.

## Kanalernes skala

Alle tre normaliseres til 0–10 hvor **op = værre** (`ReadinessTrendCalculator:95-102`):

| Kanal | Rå | Omregning | Retning |
| --- | --- | --- | --- |
| `sessionFatigue` | 0–10 | ingen | højere = hårdere session |
| `lifeStress` | 1–5 | `× 2` | højere = mere stress |
| `sleepQuality` | 1–5 | `(6 − v) × 2` → sleep debt | højere = værre søvn |

---

## D1 — Hvad siger wellness-signalet?

| Valg | Betydning |
| --- | --- |
| **(a) Middel af de kanaler der er udfyldt** | Robust mod at én kanal springes over. Udjævner en enkelt dårlig nat |
| (b) Værste enkeltkanal | Fanger "sov elendigt, alt andet fint". Slår hurtigere ud |
| (c) Kun `sessionFatigue` | Mest direkte mål for belastningen, men ignorerer livet omkring træningen |

**Anbefaling: (a).** Kortet viser alle tre netop fordi de siger forskellige ting; en dom, der kun
læste én, ville modsige kortet lige over sig.

## D2 — Hvilken tærskel betyder "løfteren rapporterede at have det skidt"?

På 0–10-skalaen. **Dette tal er ikke målt.** Rapporten kender udfyldningsgraden (100 % de seneste
otte uger) men ikke værdierne — det kræver data ejeren ikke har eksporteret.

Til orientering ligger midten af skalaen på 5: søvn 3/5 og stress 3/5 giver begge 6. Et forslag på
**≥ 6,5** ville betyde "dårligere end midt på skalaen i mindst én retning", parallelt med
`FormGapCalculator.RPE_HARD_THRESHOLD = 6.5f`.

**Ejerens tal at sætte.** Sæt det ikke på fornemmelse: mål det mod en backup-eksport først, eller
accepter eksplicit at det er et gæt.

## D3 — Hvad skal signalet gøre? Den egentlige beslutning

| # | Omfang | Hvad det ændrer |
| --- | --- | --- |
| **1** | Mildest | Wellness justerer kun `fatiguePhrase`. Er begge enige, står " with high fatigue (x%)"; er de uenige, falder sætningen væk. **Ingen dom skifter** |
| **2** | Anbefalet | Wellness kan blokere `fatigueContradicted`-grenen |
| **3** | Størst | Wellness bliver et selvstændigt input med egen gren og egen ordlyd |

**Hvorfor 2 anbefales.** `ReadinessAdvisor.kt:148-154` siger i dag, når Form Gap er lav:

> *"Missing peaking, not fatigue — try a heavier single."*

Har løfteren de seneste uger rapporteret elendig søvn og høj stress, er det råd **aktivt forkert**.
Form Gap kan være lav netop fordi baselinen har absorberet et vedvarende dyk — den fejl
`ReadinessTrend`s egen KDoc beskriver. Option 2 forhindrer, at appen anbefaler et tungere single
til en, der har sovet dårligt i tre uger. Det er den eneste af de tre, der stopper en konkret
forkert anbefaling.

Option 3 fravælges: appen har allerede afvist "én samlet readiness score"
(`docs/product-review/`, Do Not Build), og en fjerde dom-gren på samme kort er kognitiv støj.

## D4 — Pålidelighedsgate

Wellness er udfyldt 16 % over hele historikken og 100 % de seneste otte uger. **Uden en gate ville
en dom hvile på tre svar fra 2025.**

Forslag, der genbruger eksisterende former frem for at opfinde nye: mindst **50 %** af de seneste
**8** sessioner skal bære svar — samme tal som `RPE_RELIABLE_THRESHOLD = 50` og
`COMPLIANCE_TRAILING_SESSIONS = 8`. Består den ikke, opfører wellness sig som `fatigueReliable`
= false i dag: den **modsiger ikke**, den holder bare sin påstand tilbage. Fravær af bevis er ikke
bevis på friskhed — det står allerede i `verdictFor`s KDoc linje 32-34.

---

## Fælden ingen af de fire beslutninger fjerner

**Vinduerne er ikke de samme.** Form Gap er 10 dages akut mod 42 dages kronisk
(`FormGapCalculator:46`, `:52`). Wellness ville være de seneste 8 sessioner. To signaler, der
sammenlignes med hinanden på forskellige tidsvinduer, kan være uenige udelukkende på grund af
vinduet — og så beskriver "de modsiger hinanden" et artefakt frem for løfterens tilstand.

Det er ikke en showstopper, men det skal skrives ned i koden, dér hvor sammenligningen sker.
Alternativet er at give wellness de samme 10/42-dages vinduer, hvilket er ærligere og dyrere.
**Også ejerens valg.**

---

## Hvad implementeringen ville koste

1. En ren funktion i `domain/` — `List<SessionReadiness>` → wellness-signal + pålidelighed. Testbar
   uden ViewModel, som `ReadinessAdvisor` selv.
2. Ledningen: wellness-signalet ind i den combine, der bygger dommen (~`AnalyticsViewModel.kt:1030`).
   `setupReadinessFlow` henter allerede dataene; de skal deles frem for hentes igen.
3. To nye parametre på `verdictFor`, brugt i `fatigueCorroborated`/`fatigueContradicted`.
4. Tests: begge enige, begge uenige i hver retning, gate ikke bestået, ingen data overhovedet.
5. Ingen ny skærm, ingen nye felter, ingen migration.

**Ikke bygget. Intet rørt.** Svar på D1–D4, så skriver jeg handoffen.
