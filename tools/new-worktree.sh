#!/usr/bin/env bash
# Opret et agent-worktree efter CLAUDE.md regel 19c.
#
#   bash tools/new-worktree.sh <opgave-slug>
#
# Findes fordi to ting koster en runde hver gang de gøres i hånden:
#
#  1. Git Bash oversætter stier til `cd` og `cp`, men IKKE i argumenter til `git`
#     selv. `git worktree add /c/IronLog/x` laver mappen under `C:\c\IronLog\x`.
#     Det skete 2026-08-19 og skulle rives ned igen.
#  2. `local.properties` er gitignoreret og maskinspecifik, saa et friskt traee
#     kan ikke bygge foer den er kopieret ind.
set -euo pipefail
[ $# -eq 1 ] || { echo "brug: bash tools/new-worktree.sh <opgave-slug>"; exit 2; }
slug=$1
repo="$(cd "$(dirname "$0")/.." && pwd)"        # POSIX: til cd og cp
repo_win="$(cd "$(dirname "$0")/.." && pwd -W)"  # Windows: git oversaetter ikke MSYS-stier, se punkt 1
[ "$(basename "$repo")" = "repo" ] || { echo "koer fra repo/, ikke fra et agenttraee"; exit 1; }

win="C:/IronLog/$slug"          # git faar Windows-stien
posix="/c/IronLog/$slug"        # alt andet faar POSIX-stien

git -C "$repo_win" show-ref --verify --quiet "refs/heads/agents/$slug" \
  && { echo "grenen agents/$slug findes allerede — vaelg et andet slug"; exit 1; }

git -C "$repo_win" worktree add "$win" -b "agents/$slug" ux/fase-1
cp "$repo/local.properties" "$posix/local.properties"

echo
echo "Traee:  $win"
echo "Gren:   agents/$slug  (cuttet fra ux/fase-1)"
echo "local.properties kopieret."
echo
echo "I agentens prompt: hver bash-kommando skal starte med"
echo "  cd $posix &&"
echo "fordi arbejdsmappen nulstilles mellem kommandoer."
