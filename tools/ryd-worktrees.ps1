# Fjern rene, flettede agent-worktrees og deres grene. Kør fra hovedtræet.
# Brug: powershell -File tools/ryd-worktrees.ps1 [-DryRun]
param([switch]$DryRun)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$base = "redesign"

$worktrees = git -C $root worktree list --porcelain | Select-String '^worktree ' | ForEach-Object { $_.Line.Substring(9).Trim() }
$removed = 0

foreach ($wt in $worktrees) {
    if ($wt -eq $root) { continue }
    $branch = (git -C $wt rev-parse --abbrev-ref HEAD 2>$null)
    if (-not $branch -or $branch -notlike 'agents/*') { "springer over: $wt ($branch)"; continue }

    $dirty = git -C $wt status --porcelain
    if ($dirty) { "springer over: $wt har ucommittede aendringer"; continue }

    $unmerged = git -C $root branch --no-merged $base --list $branch
    if ($unmerged) { "springer over: $branch er ikke flettet i $base"; continue }

    if ($DryRun) { "ville fjerne: $wt ($branch)"; continue }

    git -C $root worktree remove $wt
    git -C $root branch -D $branch 2>$null | Out-Null
    "fjernet: $wt ($branch)"
    $removed++
}

if (-not $DryRun) { git -C $root worktree prune }
"faerdig: $removed traeer fjernet"
