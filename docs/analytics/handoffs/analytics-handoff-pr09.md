# HANDOFF — analytics · PR-09 (forslag A alene)

Skrevet 2026-08-14 af produktreviewet. **Egen fil frem for en ny version af
`analytics-handoff.md`**, fordi den dækker en hel skærmrunde og stadig er i brug; dette er ét ID.

Denne handoff står i worktreet `agents/readiness-tone`, som er cuttet fra `ux/fase-1` @ `e21c7bd`.
Ejerbeslutningen bag den er committet på `agents/training-product-review` og findes **ikke** i dette
træ — derfor er den gengivet ordret nedenfor. Stol på denne fil, ikke på `docs/analytics/owner_decisions.md`
her, som endnu ikke bærer beslutningen.

---

## Baggrund — hvad ejeren har besluttet

**Stående regel, 2026-08-14:** dommen skal konstatere stagnation på øvelsesniveau og **ikke**
anbefale deload.

**Ejerens ord:** *"Man skal bare på øvelsesniveau konstatere at man stagnerer og ikke direkte
anbefale deload."* Og om den nuværende adfærd: *"det er jo aggressivt at vurdere på baggrund af en
enkelt øvelse."*

Reglen følger af en ældre beslutning samme dag: ét løfts regression må ikke udløse en programbred
deload (PR-05, står i `docs/analytics/owner_decisions.md`). Når signalet ikke rækker til
programskalaen, må udtrykket heller ikke gøre det.

Tre forslag blev forelagt. **Ejeren valgte A alene.**

| # | Forslag | Valg |
| --- | --- | --- |
| **A** | `ReadinessTone.ERROR` → `WARN` på `ReadinessAdvisor.kt:163` | **VALGT** |
| B | Fjern de tre deload-sætninger (`:111`, `:160`, `:165`) | Fravalgt for nu |
| C | Omskriv overskriften `:164` | Fravalgt for nu |

**Konsekvens, som ejeren har accepteret og som du ikke skal "rette":** med A alene er den stående
regel kun halvt indfriet. Ordene "deload recommended" og "Consider a deload" bliver stående. Kun
farven dæmpes. **Rør ikke ordlyden.** Gør du det, implementerer du B og C, som er fravalgt.

---

## Ændringer

### AC1 — tonen på REGRESSING uden for en volumenblok

`app/src/main/java/com/example/mymenuapp/domain/ReadinessAdvisor.kt`, `else`-grenen under
`StagnationStatus.REGRESSING` (linje ~162-166):

`ReadinessTone.ERROR` → `ReadinessTone.WARN`.

Overskrift og detalje er **uændrede**. Ikon `TREND_DOWN` er uændret.

Læg en kommentar over grenen, der siger hvorfor: ét løfts trend må ikke fyre appens eneste røde
tilstand, ejerbeslutning 2026-08-14, og at ordene står tilbage fordi B og C er fravalgt.

### AC2 — `ReadinessTone.ERROR` bliver stående, med begrundelse i koden

Efter AC1 har `ERROR` ingen producent i hele appen. `ReadinessAdvisor.kt:163` var den eneste.

**Slet den ikke.** Skriv i stedet en KDoc på `enum class ReadinessTone`, der forklarer:

- at `ERROR` ikke har nogen producent, og hvorfor (ejerbeslutningen ovenfor),
- at den beholdes fordi den skala den var reserveret til — en dom på tværs af løft — endnu ikke
  findes: `detectStagnation` er per-øvelse og intet aggregerer (åbent fund PR-04),
- at repoets norm ellers er at død kode ryger ud, og at dette er den dokumenterede undtagelse på
  samme fod som `getActualPR`.

Begrundelsen skal stå **i koden**, ikke kun i beslutningsloggen: en oprydning læser koden.
Samme mønster som KotlinDoc'en på `getMeasuredSingle`.

### AC3 — testen der pinner tonen

`app/src/test/java/com/example/mymenuapp/domain/ReadinessAdvisorTest.kt`, testen
`` `regressing outside a volume block is the only ERROR verdict` ``.

**Testens navn påstår præcis det, beslutningen ophæver.** Omdøb den, og lad den assertere `WARN`.
Behold `assertEquals(ReadinessIcon.TREND_DOWN, …)` og `assertTrue(result.detail.contains("Deload
recommended"))` — den sidste er nu vagten mod at nogen implementerer B i smug.

**Tilføj derudover en test, der pinner reglen frem for den ene gren:** ingen gren i `verdictFor`
må returnere `ReadinessTone.ERROR`. Kør den over alle `StagnationStatus.entries` ×
`StagnationTrigger.entries` × `inHighVolumeBlock` true/false × mindst to `fatiguePercent`-værdier
på hver sin side af `FormGapCalculator.NOTABLE_GAP_PERCENT`, så både `fatigueCorroborated`- og
`fatigueContradicted`-grenene rammes.

Uden den test fanges en genindført ERROR i en anden gren først på et screenshot.

---

## Fælder

1. **Rør ikke ordlyden.** Ikke overskriften, ikke prosaen, ikke i nogen af de tre deload-grene.
   B og C er fravalgt, ikke glemt.
2. **Overskrifts- og prosabudgetterne er testhåndhævede** — 35 og 115 tegn, se KDoc'en på
   `verdictFor` linje 43-54. Du ændrer ingen strenge her, så de bør ikke røre sig; går de i
   stykker, har du ændret noget du ikke skulle.
3. **Gren 3 nås når fatigue er høj ELLER upålidelig.** `fatigueContradicted` kræver
   `fatigueReliable`. Skriv ikke noget nogen steder, der påstår høj fatigue i denne gren — KDoc'en
   linje 26-34 dokumenterer den fejl fra dengang appen påstod høj fatigue tre linjer over sin egen
   aflæsning på 1 %.
4. **Rør ikke telefonen.** Ingen adb, ingen `connectedAndroidTest` — den afinstallerer appen og
   slettede ejerens fulde historik 2026-08-12 (CLAUDE.md regel 3b).

---

## Acceptkriterier

| ID | Kriterium |
| --- | --- |
| AC1 | `ReadinessAdvisor.kt`s REGRESSING-`else`-gren returnerer `ReadinessTone.WARN`. Overskrift, detalje og ikon uændrede |
| AC2 | `ReadinessTone.ERROR` findes stadig i enummet, med en KDoc der forklarer fraværet af producent og hvorfor den beholdes |
| AC3 | Testen er omdøbt og asserterer `WARN`; en ny test beviser at ingen gren returnerer `ERROR` |
| AC4 | `./gradlew testDebugUnitTest` grøn. **Tæl testene i `app/build/test-results/` og skriv tallet i `docs/baseline.md`** — baseline er 707 på `ux/fase-1`, og filen noterer selv at et utalt tal er samme fælde tredje gang |
| AC5 | `./gradlew assembleDebug` grøn. Unit-tests kompilerer kun `test`-kildesættet og beviser intet om ressourcer og pakning |
| AC6 | Ingen andre filer ændret. Ingen ordlyd ændret. Ingen enhed rørt |

## Log

Skriv dine valg og fravalg i `docs/analytics/owner_decisions.md` og
`docs/analytics/implementation_log.md` i **dette** træ, som `ui-builder` normalt gør. Noter
eksplicit, at den stående regel kun er halvt indfriet med A alene, så en senere audit ikke
rapporterer det som et overset punkt.

**Commit ikke uden at blive bedt om det.**
