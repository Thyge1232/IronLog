#!/usr/bin/env bash
# Opret et agent-worktree efter AGENTS.md §3 (regel 19c).
#
#   bash tools/new-worktree.sh <opgave-slug>
#
# Findes fordi:
#  1. Git Bash oversætter stier til `cd` og `cp`, men IKKE i argumenter til `git` selv (`pwd -W` løser det).
#  2. `local.properties` er gitignoreret og maskinspecifik, så et friskt træ skal have den kopieret ind.
set -euo pipefail
[ $# -eq 1 ] || { echo "brug: bash tools/new-worktree.sh <opgave-slug>"; exit 2; }
slug=$1
repo="$(cd "$(dirname "$0")/.." && pwd)"
repo_win="$(cd "$(dirname "$0")/.." && pwd -W)"

# Kun hovedtræet har en .git-mappe; et linket worktree har en .git-fil.
[ -d "$repo/.git" ] || { echo "kør fra hovedtræet ($repo_win er et agent-worktree)"; exit 1; }

# Alle agent-træer samles i én mappe ved siden af repoet (ejer 2026-10-29).
mkdir -p "$repo/../workingtree"
parent_posix="$(cd "$repo/../workingtree" && pwd)"
parent_win="$(cd "$repo/../workingtree" && pwd -W)"
win="$parent_win/ironlog-$slug"
posix="$parent_posix/ironlog-$slug"

git -C "$repo_win" show-ref --verify --quiet "refs/heads/agents/$slug" \
  && { echo "grenen agents/$slug findes allerede — vælg et andet slug"; exit 1; }

git -C "$repo_win" worktree add "$win" -b "agents/$slug" refs/heads/redesign
if [ -f "$repo/local.properties" ]; then
    cp "$repo/local.properties" "$posix/local.properties"
fi

echo
echo "Træ:   $win"
echo "Gren:  agents/$slug  (cuttet fra redesign)"
[ -f "$posix/local.properties" ] && echo "local.properties kopieret."
