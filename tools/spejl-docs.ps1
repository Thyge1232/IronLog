# Spejl docs/redesign fra redesign-grenen til main (og kontrollér retningen).
# Brug: powershell -File tools/spejl-docs.ps1 [-Fra redesign] [-DryRun]
param([string]$Fra = "redesign", [switch]$DryRun)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$redesign = Join-Path (Split-Path -Parent $root) "ironlog-redesign"

if (-not (Test-Path (Join-Path $redesign ".git"))) {
    throw "redesign-worktree mangler: $redesign (docs/redesign maa kun rettes dér)"
}

$current = git -C $root rev-parse --abbrev-ref HEAD
if ($current -ne "main") { throw "hovedtraeet staar paa '$current', ikke main. Skift gren foerst." }

$dirty = git -C $redesign status --porcelain -- docs/redesign
if ($dirty) { "ADVARSEL: redesign har ucommittede aendringer i docs/redesign:"; $dirty }

if ($DryRun) {
    git -C $redesign log --oneline -1 -- docs/redesign
    "ville kopiere docs/redesign fra $Fra til main"
    return
}

git -C $root checkout $Fra -- docs/redesign
git -C $root add docs/redesign
$staged = git -C $root diff --cached --name-status -- docs/redesign
if (-not $staged) { "ingen forskel: docs/redesign er allerede identisk"; return }
$staged
"Klar til commit. Retningen er $Fra -> main."
