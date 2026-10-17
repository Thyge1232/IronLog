#!/usr/bin/env bash
#
# AGENTS.md er den eneste, universelle regelfil (SSOT).
# CLAUDE.md og GEMINI.md må IKKE eksistere, da Antigravity ellers indlæser både
# AGENTS.md og GEMINI.md samtidig i <user_rules> (dobbelt tokenforbrug i hver tur).
# .agents/skills/ er SSOT for projektets skills; .claude/skills/ spejles herfra.
#
# BRUG
#   bash tools/sync-agent-rules.sh           synkroniserer .agents/skills/ -> .claude/skills/
#   bash tools/sync-agent-rules.sh --check   exit 1 ved drift eller duplikerede regelfiler

set -euo pipefail

cd "$(dirname "$0")/.."

SSOT="AGENTS.md"
FORBIDDEN_COPIES=("CLAUDE.md" "GEMINI.md")
SKILLS_SSOT=".agents/skills"
SKILLS_TARGET=".claude/skills"

if [ ! -f "$SSOT" ]; then
  echo "FEJL: $SSOT findes ikke. Den er projektets SSOT." >&2
  exit 1
fi

mode="${1:-sync}"
drift=0

for f in "${FORBIDDEN_COPIES[@]}"; do
  if [ -f "$f" ]; then
    if [ "$mode" = "--check" ]; then
      echo "DRIFT: $f findes i roden og forårsager dobbelt-indlæsning i <user_rules>. Kun $SSOT må findes." >&2
      drift=1
    else
      rm -f "$f"
      echo "  fjernet duplikat: $f"
    fi
  fi
done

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
    echo "  $SSOT er eneste regelfil, og $SKILLS_TARGET er synkron med $SKILLS_SSOT."
  else
    exit 1
  fi
fi
