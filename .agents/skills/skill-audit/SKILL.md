---
name: skill-audit
description: Gennemgå og ret IronLogs egne skills, AGENTS.md og arkitekturdocs, når ejeren spørger om de er passende, har modsigelser/forældede data eller skal tilpasses nye modeller og workflows. Kræver SSOT/mirror-check, fil:linje-bevis og en før/efter-tabel.
---

# Skill-audit (IronLog, Koordinator)

En skill er kode, der styrer fremtidige sessioner. Den auditeres mod aktuel kode, `AGENTS.md`, `owner_decisions.md` og en SSOT/mirror-check.

## Gør dette

1. **Lås præmissen:** hvilken beslutning, kodeændring eller nyt workflow ændrer spillereglerne? Citér `AGENTS.md` og relevante poster i `docs/redesign/owner_decisions.md` (fx `#134`, `#141`).
2. **Inventér dynamisk:** list alle mapper i `.agents/skills/` (globale/eksterne skills auditeres ikke) samt `AGENTS.md`, `docs/arkitektur/*`, `docs/START-HER.md` og `tools/`.
3. **Tjek SSOT og mirror før start:** `.agents/skills/` er facit; `.claude/skills/` må ikke redigeres direkte. Kør `"C:\Program Files\Git\bin\bash.exe" tools/sync-agent-rules.sh --check` og `git diff -- .agents/skills .claude/skills`.
4. **Spawn parallelle læse-subagenter** (typisk 3–4 grupper: workflow-skills, build/test-skills, UX/ADB/måle-skills, og `AGENTS.md`/docs/tools), alle med `FORBUDT: redigere, committe`. De tjekker:
   - **Modsigelser & forældede data:** døde `fil:linje`, slettede symboler, gamle grene/pakkenavne (`redesign` / `com.example.ironlog.redesign`), døde regelnumre og forældede test-/golden-tal.
   - **Model- & værktøjsagnostik:** fjern hardcodede modelnavne, gamle CLI-stier og unødigt mikro-bureaukrati uden at miste hårde IronLog-guardrails (telefonens live DB, 1 Gradle, frisk review, RD-R2, `fil:linje`).
5. **Klassificér:** `passer`, `delvist`, `fejler`. Et `fejler` kræver konkret modstrid, forældet faktum eller manglende sikkerhedsregel — ikke stilpræference.
6. **Dry-run / evaluering:** tjek at hver opdateret skill er selvstændig, modsigelsesfri mod `AGENTS.md` og har præcise triggere (brug `skill-creator` hvis tilgængelig, ellers direkte dry-run mod 1–2 realistiske opgaver).
7. **Ret i SSOT & synk mirror:** redigér `.agents/skills/<navn>/SKILL.md`, kør `"C:\Program Files\Git\bin\bash.exe" tools/sync-agent-rules.sh`, derefter `--check` og `.\gradlew.bat checkAgentRulesSync checkDesignSync`.
8. **Log regelændringen:** tilføj post i `docs/redesign/owner_decisions.md` (`[AUTO-BESLUTTET — kræver ejer-review]` eller ejerbeslutning), og commit SSOT + `.claude/skills/` + docs med eksplicitte filstier.

## Må ikke

- Redigere `.claude/skills/` direkte; det er et spejl.
- Ændre en skill uden fil:linje-bevis eller en konkret regel/ændring i koden.
- Auditere uden at læse skillen fra disk.
- Genindføre model-hardcoding, 3-spors-loft eller unødige `Go`-gates hvor mandatet `#28/#29/#71` gælder.

## Svar

Én tabel `Skill/Fil | dom | ændring | udskudt/mangler`, derefter maks. 3 linjer om det, der ikke kunne afgøres.
