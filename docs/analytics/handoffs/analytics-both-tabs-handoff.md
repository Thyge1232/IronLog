# UX/UI Audit: Analytics Screen (Whole Body & Exercise)

**Dato:** 2026-08-22
**Enhed:** POCO F5 (mba6skkfrwgi4tqw)
**Analytiker:** Senior UX/UI Auditor (IronLog)

---

## 1. Visuelt Hierarki og Informationsarkitektur
* **Kognitiv Belastning (Hicks & Miller's Laws):** Skærmen indeholder en stor mængde data. Fane-opdelingen (Whole Body vs. Exercise) er afgørende for at overholde Millers lov (7±2 elementer ad gangen), men vi skal sikre, at hvert datakort kan aflæses uafhængigt.
* **Glanceability (<2s):** Hovedtal (f.eks. Total Volume, Max 1RM) bør fremstå med en fontstørrelse og vægt, der gør dem aflæselige på under to sekunder.
* **Kontrast:** Tekst og nøgletal skal overholde mindst 7:1 (AAA) i kontrastforhold mod kortenes baggrundsfarve, særligt under træning i skiftende lys.

## 2. Tab 1: Whole Body (Træningsmængde & Frekvens)
* **Heatmap & Frekvens:** Farveskalaen i heatmappet bør have tydelige trin, så intensitetsforskelle ikke flyder sammen. Kontrasten i "hot" zoner er god, men "cold" zoner kræver muligvis en dybere baggrundstone.
* **Session Historik:** Opdelingen af sessioner er tydelig, men scrolling-interaktionen viser, at kortene tager for meget vertikal plads. En mere kompakt liste-visning eller horisontal karusel for seneste uger kan forbedre overblikket.
* **Readiness:** Indikatorer for readiness er vigtige, men de farvekodede cirkler/barer skal suppleres med tekst (tilgængelighed/farveblindhed) for at undgå fejlfortolkninger.

## 3. Tab 2: Exercise (Styrke, 1RM & Nøgleløft)
* **Styrkekurver & Vækst:** Linjediagrammer til 1RM er fine, men de klikbare (touch) datapakker mangler lidt plads. Punkterne skal have et "touch target" på minimum 48x48 dp (Fitts' Law).
* **Nøgleløft (Key Lifts):** Kortene til nøgleløft føles let klodsede på midterste scroll-område. Vi bør fjerne unødig "slop"-grafik og holde fokus på `Current 1RM` og `% Ændring`.

## 4. Ergonomi & Interaktion (Fitts' & Hoober's principper)
* **Thumb Zone (Hoober):** Fane-navigering i toppen kan være svær at nå med én hånd (POCO F5 er en relativt stor enhed). Vi skal tillade swipe-gestures (venstre/højre) for at skifte mellem 'Whole Body' og 'Exercise'.
* **Fitts' Law:** Scroll-områderne fungerer godt, men specifikke knapper for filtrering ("This Week", "Last Month") er p.t. marginalt for små. 

## 5. Anti-Slop Ordlyd (Microcopy)
* Fjern "redundante" overskrifter som *“Your overall body analytics overview”*.
* Skift til handlingsorienteret mikrokopi. 
* Eksempel: Ret "See all details for your workouts" til "Se alle træninger" eller "View Log".

---

## 6. Prioriteret Action-Tabel

| Prioritet | Opgave (Handoff til Dev) | Beskrivelse | Est. (Timer) |
|---|---|---|---|
| **High** | **Swipe Navigation** | Implementér ViewPager2 / swipe-funktionalitet mellem fanerne. | 2 |
| **High** | **Kontrast & Typografi** | Øg kontrasten på sekundær tekst (min 7:1) og forstør nøgletal. | 1.5 |
| **Medium** | **Touch Targets (Grafer)** | Udvid touch-arealet for datapunkter på 1RM graferne til min. 48dp. | 2 |
| **Medium** | **Anti-Slop Clean-up** | Fjern sub-headers der ikke tilføjer værdi. Gør labels kortere. | 1 |
| **Low** | **Heatmap Farveskala** | Justér color-steps på heatmap så der er klar adskillelse mellem low/high intensitet. | 1 |

---
**Status:** Audit gennemført via ADB Scroll-Capture.
