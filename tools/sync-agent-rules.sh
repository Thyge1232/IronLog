#!/usr/bin/env bash
#
# AGENTS.md er SSOT for reglerne. CLAUDE.md og GEMINI.md er GENERERET herfra.
# .agents/skills/ er SSOT for projektets skills. .claude/skills/ spejles herfra.
#
# HVORFOR KOPIER OG IKKE POINTERE
#
# Hvert værktøj auto-læser sit eget filnavn og sin egen skill-mappe:
# - Claude Code tager CLAUDE.md og .claude/skills/
# - Gemini/Antigravity tager GEMINI.md og .agents/skills/
# - Codex/Cursor m.fl. tager AGENTS.md
#
# Kopier kan drive. Derfor ejer denne kommando metoden, og `--check` gør drift til en
# byggefejl frem for en overraskelse (`./gradlew checkAgentRulesSync`, del af `verifyDesign`).
#
# BRUG
#   bash tools/sync-agent-rules.sh           regenererer CLAUDE.md, GEMINI.md og .claude/skills/
#   bash tools/sync-agent-rules.sh --check   exit 1 hvis noget er drevet fra SSOT

set -euo pipefail

cd "$(dirname "$0")/.."

SSOT="AGENTS.md"
TARGETS=("CLAUDE.md" "GEMINI.md")
SKILLS_SSOT=".agents/skills"
SKILLS_TARGET=".claude/skills"

if [ ! -f "$SSOT" ]; then
  echo "FEJL: $SSOT findes ikke. Den er SSOT — uden den er der intet at generere fra." >&2
  exit 1
fi

make_header() {
  cat <<EOF
<!-- ============================================================================
     GENERERET FIL — REDIGÉR IKKE HER.

     Kilden er AGENTS.md i repo-roden. Ret der, og kør derefter:
         bash tools/sync-agent-rules.sh

     Denne fil er en byte-identisk kopi af AGENTS.md (bortset fra denne header),
     fordi $1 er det filnavn dette værktøj auto-læser. En rettelse skrevet
     direkte her overlever ikke næste synkronisering, og \`--check\` vil fange den
     som drift i verifyDesign.
     ============================================================================ -->

EOF
}

strip_header() {
  tr -d '\r' < "$1" | awk 'BEGIN{skip=0}
       NR==1 && /^<!-- =+$/ {skip=1}
       skip==1 && /-->$/ {skip=2; next}
       skip==2 && NF==0 {skip=0; next}
       skip==0 {print}
       skip==1 {next}'
}

mode="${1:-sync}"
drift=0

for t in "${TARGETS[@]}"; do
  if [ "$mode" = "--check" ]; then
    if [ ! -f "$t" ]; then
      echo "DRIFT: $t mangler helt." >&2
      drift=1
      continue
    fi
    if ! diff -q <(strip_header "$t") <(tr -d '\r' < "$SSOT") >/dev/null 2>&1; then
      echo "DRIFT: $t er ikke længere identisk med $SSOT." >&2
      echo "       Er rettelsen lavet i $t, så flyt den til $SSOT først." >&2
      echo "       Kør derefter: bash tools/sync-agent-rules.sh" >&2
      drift=1
    fi
  else
    { make_header "$t"; cat "$SSOT"; } > "$t.tmp"
    mv "$t.tmp" "$t"
    echo "  skrevet: $t  ($(wc -l < "$t") linjer)"
  fi
done

# Synkronisér eller tjek .agents/skills/ -> .claude/skills/
rm -rf "$SKILLS_SSOT"/*/__pycache__ "$SKILLS_SSOT"/*/*/__pycache__ \
       "$SKILLS_TARGET"/*/__pycache__ "$SKILLS_TARGET"/*/*/__pycache__ 2>/dev/null || true

if [ "$mode" = "--check" ]; then
  if ! diff -rq "$SKILLS_SSOT" "$SKILLS_TARGET" >/dev/null 2>&1; then
    echo "DRIFT: $SKILLS_TARGET afviger fra $SKILLS_SSOT:" >&2
    diff -rq "$SKILLS_SSOT" "$SKILLS_TARGET" >&2 || true
    echo "       Ret i $SKILLS_SSOT og kør: bash tools/sync-agent-rules.sh" >&2
    drift=1
  fi
else
  rm -rf "$SKILLS_TARGET"
  mkdir -p "$SKILLS_TARGET"
  cp -R "$SKILLS_SSOT"/. "$SKILLS_TARGET"/
  echo "  synkroniseret: $SKILLS_SSOT -> $SKILLS_TARGET"
fi

if [ "$mode" = "--check" ]; then
  if [ "$drift" -eq 0 ]; then
    echo "  CLAUDE.md, GEMINI.md og $SKILLS_TARGET er synkrone med SSOT ($SSOT / $SKILLS_SSOT)."
  else
    exit 1
  fi
fi
