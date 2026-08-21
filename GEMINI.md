# Antigravity Rules for IronLog

This repository uses [CLAUDE.md](CLAUDE.md) as the single source of truth for architectural
guidelines, build commands, and critical rules (e.g. adb safety, dispatcher injection,
Roborazzi testing).

Always follow all rules and guidelines defined in [CLAUDE.md](CLAUDE.md).

## Before you grep the repo

[docs/arkitektur/PROJEKTKORT.md](docs/arkitektur/PROJEKTKORT.md) is the navigation index: every
screen with its ViewModel, dependencies, file paths and tests; the full Hilt graph; the
repository/DAO table; and the pitfalls that cost time (package ≠ directory in three places,
`MIGRATION_40_41` has no file of its own). Read it first — it exists so you do not have to scan
161 source files to find five.

[docs/arkitektur/DATAFLOW-OG-RISICI.md](docs/arkitektur/DATAFLOW-OG-RISICI.md) has the five main
data flows, the hotspots, and the observed architecture risks.

**Both are maintained, not archived.** Land a new `@HiltViewModel`, `@Provides`, Room version or
repository consumer, and the map is updated **in the same commit** — the rule
`docs/agent-preamble.md` §9b applies to it like any other ledger. When map and code disagree,
the code wins; fix the map rather than trusting it.

## Paths

The project lives at `C:\IronLog\`. It moved there on 2026-08-13 and the old `e:\Ironlog\` path
no longer exists — links here are repo-relative on purpose. See `docs/START-HER.md`.
