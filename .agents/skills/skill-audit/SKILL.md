---
name: skill-audit
description: Gennemgå og ret IronLogs egne skills, når ejeren spørger om de er passende, mangler noget eller skal ændres. Bruger skill-creator til evaluering og kræver SSOT/mirror-check, fil:linje-bevis og en før/efter-tabel. Brug ved “gennemgå skills”, “er skillen rigtig”, “mangler der en skill”, eller når en regelændring skal følge med ind i skills.
---

# Skill-audit (IronLog, Orkestratoren)

En skill er kode, der styrer fremtidige sessioner. Den auditeres som kode: mod en målt præmis, med fil:linje, og med en mirror-check. `skill-creator` er evalueringsmotoren; denne skill er IronLog-wrapperingen.

## Gør dette

1. **Lås præmissen:** hvilken beslutning eller hvilket review ændrer spillereglerne? Citér `AGENTS.md` og `owner_decisions.md`-posten. Er præmissen “autonomt mandat”, er `Go`-gates og 3-spors-loft kandidater til fjernelse.
2. **Inventér kun de relevante skills:** workflow (`planlaegning`, `skriv-brief`, `laeg-agentarbejde-ind`, `levering-og-efterproevning`, `review-gren`, `overlevering`), build/test (`ui-builder`, `domain-builder`, `testing`, `golden-godkendelse`, Compose-skills) og audit/måling (`ux-review`, `ux-qa`, `ui-measure`, `verificer-paastand`, `run-ironlog`). Globale skills som `skill-creator` auditeres ikke.
3. **Læs SSOT og mirror:** `.agents/skills/` er facit; `.claude/skills/` må ikke redigeres direkte. `git diff -- .agents/skills .claude/skills` skal være tom før start.
4. **Spawn tre læse-subagenter:** én pr. gruppe, alle med `FORBUDT: redigere, committe`. De leverer `Skill | passer? | ændring (fil:linje) | mangler`.
5. **Klassificér:** `passer`, `delvist`, `fejler`. Et `fejler` kræver en konkret modstrid eller et manglende trin — ikke en stilpræference.
6. **Evaluer med `skill-creator`:** for hver ændret skill, snapshot den gamle version, lav 2–3 realistiske test-prompts (fx “planlæg en bølge med 6 spor” eller “review denne gren”), kør with/without og gradér. En lille regelrettelse kan nøjes med én dry-run, hvis ændringen er mekanisk.
7. **Ret i SSOT:** redigér `.agents/skills/<navn>/SKILL.md`, kør `bash tools/sync-agent-rules.sh`, derefter `bash tools/sync-agent-rules.sh --check`.
8. **Log regelændringen:** ny `owner_decisions.md`-post med `[AUTO-BESLUTTET — kræver ejer-review]`, og commit skills + mirror + beslutning med eksplicitte filstier.

## Må ikke

- Redigere `.claude/skills/` direkte; det er et spejl.
- Ændre en skill uden at citere den regel eller det review, der begrunder ændringen.
- Genindføre et loft på 3 spor, en `Go`-gate eller “spørg ejeren”, når det autonome mandat gælder.
- Auditere uden at læse skillen fra disk; hukommelse er ikke evidens.
- Bruge `skill-creator` som undskyldning for at springe mirror-checken over.

## Svar

Én tabel `Skill | dom | ændring | mangler`, derefter 3 linjer om det, der ikke kunne afgøres. Skriv hvilke skills der blev ændret, og hvilke der blev udskudt med grund.
