# Form Gap — fokuseret feature-audit

Kørsel 2026-08-14. **Ikke en delta-kørsel.** Én feature, ét spørgsmål: skal Form Gap blive?
Rejst af ejeren: *"den er tit meget flad… jeg er ikke rigtig sikker på hvad den fortæller mig…
jeg overvejede at fjerne den."*

**Undersøgt:** `FormGapCalculator.kt` i sin helhed, `ReadinessAdvisor.kt`, `ReadinessTrend.kt`,
`AnalyticsViewModel.kt`s fatigue-flow (`:540-575`, `:1030-1095`), `docs/analytics/owner_decisions.md`.
**Ikke undersøgt:** kortets faktiske udseende på enheden. Ingen enhed rørt, ingen kode skrevet.
**Ikke målt:** hvor ofte kurven faktisk er flad i ejerens data — det kræver en eksport.

---

## 1. Hvorfor den er flad — og det er ikke en fejl

Gappet er **clamped ved nul** (`FormGapCalculator.kt:149`):

```kotlin
val gap = ((chronicMean - acuteMean) / chronicMean * 100.0)
    .coerceAtLeast(0.0)
```

At præstere **over** sin baseline er ikke negativ fatigue — det er bare ikke fatigue. En løfter
i normal fremgang har akut middel ≥ kronisk middel stort set hele tiden, og kurven ligger derfor
i nul. **Fladt betyder "du er ikke i et målbart dyk".** Det er den gode nyhed, tegnet som en
tom graf.

Det er en ærlig konstruktion, men den har en kommunikationsfejl indbygget: den bruger mest plads
på at vise fravær af et problem. Kommentaren `:133-134` argumenterer selv for at *et fraværende
punkt er ærligt, mens et nul ville læse som "målt, og du er fine"* — og så tegner den alligevel
en flad nullinje resten af tiden.

**Ejeren har allerede besluttet noget om dette.** `docs/analytics/owner_decisions.md` A10:
kortet **folder sammen ved flad nul, med grafen på tryk**. Fravalgt dengang: *"skjule det helt."*
En fjernelse nu er altså en genbesøgning af A10, ikke et nyt spørgsmål.

## 2. Hvad den faktisk måler

Ikke en ændringsdetektor. **Et niveau.** Akut vindue på 10 dage mod et kronisk på 42, som
slutter dér hvor det akutte begynder (`:46`, `:52`), så baselinen ikke kan absorbere det dyk den
skal måle. KDoc'en `:27-33` beskriver den tidligere implementation, hvor en rullende EMA blev
opdateret *med* sessionen selv: et fald på 5 % læste 5,0 → 4,1 → 3,4 → 2,8 → 2,3 og forsvandt
under 3 %-linjen mens løfteren stadig var 5 % nede. **Vedvarende fatigue slettede sig selv,
præcis i den tilstand en deload-beslutning afhænger af.**

Den fejl er rettet, og rettelsen er hele grunden til at feltet er svært at forstå: kurven er nu
korrekt flad i de tilfælde, den gamle version fejlagtigt gjorde interessant.

**Opløsningen er én rep.** Med Brzycki er én rep ~3 % af e1RM, så `NOTABLE_GAP_PERCENT = 3f` og
`HIGH_GAP_PERCENT = 7f` er bogstaveligt "én rep under form" og "to reps under form" (`:63-73`).
Signalet har altså tre tilstande i praksis: på form, én rep nede, to reps nede. Groft, men ærligt.

## 3. Hvad der falder med den — og det er mere end grafen

Dette er auditens vigtigste fund. **Grafen og signalet er to ting, og kun den ene generer ejeren.**

`fatiguePercent` og `fatigueReliable` går fra Form Gap ind i `ReadinessAdvisor.verdictFor`
(`AnalyticsViewModel.kt:1092-1093`) og driver `:70-73`:

```kotlin
val fatigueCorroborated = fatigueReliable && fatiguePercent >= NOTABLE_GAP_PERCENT
val fatigueContradicted = fatigueReliable && fatiguePercent < NOTABLE_GAP_PERCENT
```

Fjernes signalet, falder tre ting i Coach's Corner:

| Hvad | Hvor | Konsekvens |
| --- | --- | --- |
| `" with high fatigue (x%)"` | `ReadinessAdvisor.kt:83` | Dommen holder op med at kunne begrunde sin fatigue-påstand |
| `fatigueContradicted`-grenen | `:148-154` | **Den tungeste.** Se nedenfor |
| KPI-flisen | Coach's Corner | Mister sit tal |

`fatigueContradicted`-grenen er den, der siger:

> *"1RM trend −8.1kg over 12w, Form Gap only 1.2%. Missing peaking, not fatigue — try a heavier
> single."*

**Uden Form Gap kan appen ikke længere skelne et peaking-problem fra et restitutionsproblem.**
De to kalder på modsatte svar — tungere single kontra deload — og den skelnen er hele grunden til
at grenen findes. KDoc'en `:26-31` dokumenterer, at appen tidligere påstod høj fatigue tre linjer
over sin egen aflæsning på 1 %, netop fordi den ikke havde tallet.

## 4. Dom

**`SUPPORTING`, ikke `CORE` — men bærende for Coach's Corner.**

Den understøtter én beslutning direkte: *"skal jeg deloade nu?"* (`DELVIST` i Fase 4b), og den er
i dag **det eneste fatigue-signal der når en dom**. De tre målte wellness-kanaler når kun grafen
(PR-03).

Den er ikke `CORE`, fordi ingen beslutning står og falder med *grafen*. Den er ikke
`NICE-TO-HAVE`, fordi et tal, der afgør hvilken af to modsatte anbefalinger appen giver, ikke er
pynt. Og den er ikke `DISTRACTING`, fordi den ikke konkurrerer med et bedre signal — den
konkurrerer med ingenting.

## 5. Tre veje, og de er ikke lige gode

| # | Vej | Vurdering |
| --- | --- | --- |
| **A** | **Fjern grafen, behold beregningen** | **Anbefalet.** Ejerens indvending gælder kortet, ikke tallet. `fatiguePercent` bliver ved med at fodre dommen; den flade kurve, ingen læser, forsvinder. Billigst, og river intet ned |
| B | Behold begge, og kobl wellness på (PR-03) | To signaler med forskellige svagheder — udledt mod målt. Løser ikke fladheden, men gør tallet mere troværdigt |
| C | Fjern begge, lad wellness overtage | Størst. Erstatter et udledt signal med et målt, hvilket er principielt bedre — men wellness er kun udfyldt 16 % over hele historikken, og subjektivitet er en anden svaghed, ikke en mindre |

**A og B udelukker ikke hinanden.** Grafen kan ryge nu, og wellness kobles på bagefter.

## 6. Det her ændrer PR-03's præmis

PR-03 blev formuleret som *"lad de målte kanaler bekræfte eller modsige Form Gap"*. Det
forudsætter, at Form Gap bliver.

Vælger ejeren **C**, er PR-03 ikke længere en anden mening — så **bliver wellness det eneste
fatigue-signal**, og designbeslutningerne D1-D4 i `docs/analytics/pr-03-design.md` skifter
karakter: en tærskel, der kun justerer en sætning, er noget andet end en tærskel, der alene
afgør om appen siger "deload" eller "tag et tungere single". D2's ubesvarede tal går fra
"værd at måle" til "må måles".

**Beslut Form Gap før PR-03.** Det er den ene rækkefølge, der ikke koster dobbeltarbejde.

---

## Spørgsmål til ejeren

1. **Er det grafen eller tallet, der generer?** Auditens hele omdrejningspunkt. Er det grafen,
   er vej A billig og risikofri.
2. **A10 besluttede at kortet folder sammen ved flad nul, og fravalgte at skjule det helt.**
   Virker sammenfoldningen ikke i praksis, eller er den flade tilstand sjældnere end den føles?
   Det kan måles på en eksport frem for på en fornemmelse.
3. **Har du nogensinde set kurven over 3 %?** Hvis nej, er det enten fordi du restituerer godt —
   eller fordi light-day-filteret (`:110-127`) skjuler for meget. Værd at vide hvilken.
