#!/usr/bin/env bash
#
# AGENTS.md er SSOT. CLAUDE.md og GEMINI.md er GENERERET herfra.
#
# HVORFOR KOPIER OG IKKE POINTERE
#
# Hvert værktøj auto-læser sit eget filnavn: Claude Code tager CLAUDE.md, Gemini/Antigravity
# tager GEMINI.md, Codex/Cursor m.fl. tager AGENTS.md. Der findes ingen ét fil alle tre
# indlæser af sig selv.
#
# En pointer ("læs CLAUDE.md") er et HÅB om at værktøjet følger linket. Præcis dét kostede
# 2026-08-19: `verifyDesign` stod betinget i to filer og fraværende i CLAUDE.md, så en agent
# der kun læste CLAUDE.md, kørte den aldrig. Reglen fandtes. Den blev bare ikke læst.
#
# Kopier kan drive. Derfor ejer denne kommando metoden, og `--check` gør drift til en
# byggefejl frem for en overraskelse. Samme princip som printTestCount og open-items.sh:
# kommandoen ejer metoden, så den ikke udledes forfra med nye fejl.
#
# BRUG
#   bash tools/sync-agent-rules.sh           regenererer CLAUDE.md og GEMINI.md
#   bash tools/sync-agent-rules.sh --check   exit 1 hvis de er drevet fra AGENTS.md
#
# `--check` er hængt på `verifyDesign` i app/build.gradle.kts, så den ikke kan rådne.

set -euo pipefail

cd "$(dirname "$0")/.."

SSOT="AGENTS.md"
TARGETS=("CLAUDE.md" "GEMINI.md")

if [ ! -f "$SSOT" ]; then
  echo "FEJL: $SSOT findes ikke. Den er SSOT — uden den er der intet at generere fra." >&2
  exit 1
fi

# Headeren skrives ind i kopierne, ikke i SSOT'en. En læser der lander i CLAUDE.md skal
# kunne se på første linje at redigering hører hjemme et andet sted.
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

# Alt efter headeren skal være identisk med SSOT'en. Sammenligningen sker på indholdet
# UDEN header, så headerens egen tekst ikke tæller som drift.
strip_header() {
  # Fjerner den genererede header-blok hvis den er der; ellers passerer filen uændret.
  # Normaliserer CRLF -> LF så awk-mønstre på linjeslut ($0) og diff virker på Windows/MSYS.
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

if [ "$mode" = "--check" ]; then
  if [ "$drift" -eq 0 ]; then
    echo "  CLAUDE.md og GEMINI.md er synkrone med $SSOT."
  else
    exit 1
  fi
fi
