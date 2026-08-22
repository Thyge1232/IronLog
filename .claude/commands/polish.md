---
description: Udfør en finkornet UI-polishing (tokens, tnum, haptics, spacing, touch targets) på en skærm. Brug /polish [skærm]
argument-hint: [skærmnavn]
---

Kør en finkornet UI Polish på: $ARGUMENTS

Du er orkestrator. Start en builder-subagent med `ui-builder`:
1. Gennemgå skærmens composables for:
   - DataFontFamily med `tnum` på alle tal.
   - 48dp touch targets på klikbare elementer.
   - Haptisk feedback (`TouchRole.TICK`).
   - Dæmpede enheder (`kg`, `reps`, `min`) for optisk adskillelse.
2. Kør alle 3 porte: `./gradlew testDebugUnitTest`, `./gradlew assembleDebug`, `./gradlew verifyDesign`.
3. Rapportér diff og testresultater.
