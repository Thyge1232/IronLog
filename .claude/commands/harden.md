---
description: Udfør en robustheds- og edge-case audit (lange strenge, 4-cifrede tal, 1.3f font scaling) på en skærm. Brug /harden [skærm]
argument-hint: [skærmnavn]
---

Kør en UI-Hardening audit på: $ARGUMENTS

Du er orkestrator. Start en subagent med `ux-review` og Roborazzi:
1. Undersøg skærmen under ekstreme forhold:
   - Lange øvelsesnavne (`maxLines = 1`, `overflow = TextOverflow.Ellipsis`).
   - Ekstrem system font-skalering (`1.3f`).
   - Store 4-cifrede tal (`1000 kg`, `999 min`).
   - Tomme databaser og fejltilstande.
2. Rapportér eventuelle layout-klip eller afskæringer i en handoff.
