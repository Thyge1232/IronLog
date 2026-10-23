# Teoretiske Linser — Frameworks for Træningsanalyse

Dette dokument uddyber de 8 teoretiske linser, der anvendes i `training-product-review`.

> [!IMPORTANT]
> **Regel for anvendelse:**
> - En linse må **kun** nævnes inde i et konkret fund i rapportens Sektion 3 under *"Hvorfor det betyder noget"*.
> - **Maksimalt 1 linse pr. fund.**
> - Linser må **aldrig** danne egne afsnit, teoretiske introduktioner eller dekorative essays. Teori er forklaring, ikke pynt (`AGENTS.md` §3 *Udfordr præmissen*).

---

## 1. Systems Thinking (Systemtænkning)
- **Kernebegreb:** Appen skal vurderes som et sammenhængende dynamisk system frem for en samling af isolerede funktioner. Optimering af én isoleret del (f.eks. en avanceret øvelsesvælger) skaber ingen værdi, hvis den ikke føder data videre til progressionsmotoren eller volumenstyringen.
- **Træningskontekst:** Træning er en adaptiv proces, hvor komponenterne (øvelsesvalg, volumen, intensitet, frekvens, restitution) gensidigt påvirker hinanden. Ændres volumen i én øvelse, påvirker det restitutionen for hele muskelgruppen og tilliggende løft.
- **Analyse i IronLog:** Find lokale suboptimeringer, isolerede datasiloer eller brudte datastrømme mellem `ProgramBuilder`, `Logging` og `Analytics`.

---

## 2. Jobs-To-Be-Done (JTBD)
- **Kernebegreb:** Hvad "hyrer" en erfaren styrkeløfter appen til at udføre? En løfter hyrer ikke en app til at se en pæn graf eller have 500 øvelser i en database; de hyrer appen til at fjerne usikkerhed og tage bedre beslutninger.
- **Træningskontekst:**
  - *Job 1:* "Fortæl mig hvad jeg skal løfte i dag, så jeg opnår progressiv overload uden at gætte."
  - *Job 2:* "Husk præcis hvad jeg gjorde sidst under samme forudsætninger, så jeg ikke skal bladre i historikken med svedige fingre."
  - *Job 3:* "Advar mig hvis jeg er ved at løbe ind i en mur (stagnation/overreach), så jeg kan justere før skaden sker."
  - *Job 4:* "Bekræft om de sidste 8 ugers slid rent faktisk har gjort mig stærkere."
- **Analyse i IronLog:** Identificér funktioner der opfylder et "falsk job" (features skabt for udviklerens skyld) vs. reelle kernejobs for erfarne løftere.

---

## 3. Stimulus-Fatigue-Recovery-Adaptation (SFRA)
- **Kernebegreb:** Enhver træningsbelastning skaber en akut stimulus og inducerer samtidig træthed (fatigue). Først når trætheden aftager og kroppen restituerer, sker der en adaptation (superkompensation), som resulterer i forbedret performance.
- **Træningskontekst:** Træning uden styring af fatigue fører uundgåeligt til plateau eller overtræning. Hvis en app kun tracker volumen og tonnage som "mere er bedre", ignorerer den SFRA-kurven.
- **Analyse i IronLog:** Hvordan håndterer appen fatigue? Registrerer den blot sets/volume (`SetMetricsCalculator`), eller understøtter den styring af restitution via deloads, wellness-signaler (`WellnessSignal.kt`) og volumen-tolerancetærskler (`domain/volume/VolumeTolerance.kt`)?

---

## 4. Progressive Overload (Progressiv Overbelastning)
- **Kernebegreb:** For at skabe fortsat adaptation skal det mekaniske og metaboliske krav gradvist øges over tid.
- **Træningskontekst:** Progressiv overload er ikke udelukkende "flere kilo på stangen". Det manifesterer sig via flere dimensioner:
  1. *Load:* Flere kg ved samme reps/RPE.
  2. *Reps:* Flere gentagelser med samme vægt.
  3. *Sets/Volumen:* Flere effektive sæt inden for restitutionsevnen.
  4. *RIR/RPE:* Samme vægt og reps med lavere anstrengelse (større overskud).
  5. *Densitet/Teknik:* Kortere pauser eller renere kontrol.
- **Analyse i IronLog:** Undersøg om `ProgressionEngine.kt` kun kigger snævert på vægtstigninger, eller om den understøtter variationer som double progression, rep-mål og RPE-adherence (`RpeAdherenceCalculator.kt`).

---

## 5. Feedback Loops (Lukkede vs. Åbne Loops)
- **Kernebegreb:** Et feedback loop består af:
  ```
  [AKTION: Træning] ──► [DATA: Logning] ──► [ANALYSE: Motorer] ──► [SIGNAL: UI] ──► [BESLUTNING: Justering]
         ▲                                                                                   │
         └───────────────────────────────────────────────────────────────────────────────────┘
  ```
  Et loop er **lukket**, hvis signalet fører direkte til en justeret handling i næste cyklus. Det er **åbent (knækket)**, hvis data blot samles op og præsenteres uden vej tilbage til planen.
- **Træningskontekst:** En graf over e1RM er passiv information (åbent loop), hvis den ikke hjælper løfteren med at ændre sit program eller næste uges vægt.
- **Analyse i IronLog:** Find hvor i kæden information stopper. Hvis Analytics viser faldende løft (`BlockOutcome.kt`), er der så en handling, der lader løfteren skifte øvelse eller deloade, eller kræver det manuel navigation og opsætning?

---

## 6. OODA Loop (Observe – Orient – Decide – Act)
- **Kernebegreb:** John Boyds beslutningscyklus. Hurtighed og præcision i beslutninger afhænger af evnen til at orientere sig i observationerne og omsætte dem til handling.
- **Træningskontekst:**
  - *Observe:* Rå data (vægt, reps, RPE, puls, pausetid).
  - *Orient:* Sætte data i kontekst (hvad er normen for uge 3 i denne mesocyklus? Er jeg foran eller bagud?).
  - *Decide:* Vælg respons (bliv på planlagt vægt, backoff med 5%, eller hold længere pause).
  - *Act:* Udfør sættet.
- **Analyse i IronLog:** Mange fitness-apps har en massiv OBSERVE-kapacitet (tonsvis af datafelter), men fejler totalt på ORIENT og DECIDE. Revieweren skal undersøge, om appen hjælper løfteren med at *fortolke* data på splitsekunder.

---

## 7. Goodhart's Law (Målstyringens Fælde)
- **Kernebegreb:** *"When a measure becomes a target, it ceases to be a good measure."*
- **Træningskontekst:**
  - Hvis **tonnage** (vægt × reps) gøres til det primære succesmål, opmuntres løfteren til at akkumulere "junk volume" med lette vægte og høje reps frem for hård, adaptiv styrketræning.
  - Hvis **PR-antal** gøres til et mål, kan det tilskynde til løft med forringet teknik eller jagt på trivielle PR'er (fx 14-rep PR).
  - Hvis **antal træningsdage / streaks** belønnes, frarådes nødvendige hviledage.
- **Analyse i IronLog:** Undersøg om appens metrikker (f.eks. volumen-beregnere eller Readiness) kan skabe perverse incitamenter for en seriøs løfter.

---

## 8. Cognitive Load & Træt Hjerne (Informationsarkitektur)
- **Kernebegreb:** Den mentale båndbredde hos en atlet er en begrænset ressource. Under tung fysisk anstrengelse reduceres arbejdshukommelsen og evnen til kompleks hovedregning drastisk.
- **Træningskontekst:** Efter et tungt dødløft eller squat skal brugeren kunne logge sættet og se næste skridt på under 3 sekunder. Apps der kræver tastaturnavigation, valg mellem 4 dialogbokse eller beregning af procenter ved stangen, fejler i praksis.
- **Analyse i IronLog:** Skeln skarpt mellem UI i den aktive session (`WorkoutSessionComponents`, `WorkoutPageBuilders`) og UI i det reflekterende rum (`AnalyticsScreen`, `ProgramBuilderScreen`). Høj kognitiv load tolereres i Analytics, men er uacceptabel i Log-flowet.
