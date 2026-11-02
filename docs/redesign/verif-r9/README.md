# verif-r9 — efterprøvning af `review9.md`

Skill `verificer-paastand`, 2026-11-02. Mål: `redesign` @ `4015efb1`; `app/` er uændret siden review9's startcommit `b6c8c9c8` (`git diff --stat b6c8c9c8 HEAD -- app/` = tom), så ingen fund er "rettet i kode". Fem læse-agenter (opencode DeepSeek `#max`, gratiskvote → `opencode-go` efter `429`, #122) gav én dom pr. ID; registre pr. område: `A.md`, `B1.md`, `B2.md`, `C.md`, `DE.md`.

## Resultat

| | Sandt nu | Ejerkonflikt | Golden-artefakt | Testdata | Falsk | [UMÅLT] |
|---|---|---|---|---|---|---|
| 124 fund | 113 | 8 | 1 (DS-014) | 1 (UX-007) | 0 | 1 (UI-007) |
| 7 kandidater (K-*) | 4 | — | 2 (K-A-2, K-A-3) | — | 1 (K-B2-3) | — |

P1: LOGIC-001, LOGIC-002, LOGIC-003, UX-001, A11Y-001 sandt nu; LOGIC-004 er ejerkonflikt #76 (A1).

## Målt af Orkestratoren (`ui-measure` `uimeasure.py contrast`, tokens fra `ui/theme/Theme.kt`)

| Fund | Par (lys · mørk) | Resultat |
|---|---|---|
| A11Y-001 | `primary` på `surfaceContainerHighest` | 4,17:1 · 4,27:1 (krav 4,5:1) |
| A11Y-001 rettelse | `onPrimaryContainer`/`primaryContainer` · `onSurface`/`surfaceContainerHighest` | 8,88 · 10,28:1 · 12,89 · 9,92:1 |
| UI-004 | mørk `primaryContainer` mod `surface` · `surfaceContainer` | 1,27:1 · 1,13:1 |
| A11Y-010 | `surfaceContainerHighest` mod `surfaceContainer` | 1,14:1 · 1,34:1 |

Øvrige tal med `tal: Orkestrator måler` i registrene er ikke målt; de er P2/P3 og måles af Orkestratoren, når deres bølge briefes.

## Ejerkonflikter — afgjort [AUTO-BESLUTTET — kræver ejer-review] (#28/#71; `owner_decisions.md` #124)

- **A1 LOGIC-004:** #76 står (deload tæller 0 hårde sæt; cockpittet forklarer). Byg kun: Todays muskelbar viser samme forklaring i deload-uger. Prio P1 → P2.
- **A2 LOGIC-005:** #77 står (planlagte sæt skaleres ikke). Byg kun cockpitteksten "Planned sets follow back-offs, not the multiplier".
- **A3 UX-029:** #35.1 står (bundnav/dato skjules ved udfoldet kort). Ingen ændring.
- **A4 UX-020:** #97 står (Double progression under Custom-genvejene). Byg kun: "HIT" omdøbes, så navnet ikke lover ét sæt til failure.
- **A5 UX-023:** #111 står (FlowRow-dagvælger). Byg kun volumenkortet som én linje.

## Ejerkonflikter — afgjort i interview (#125)

- **I1 DS-007:** farvesemantik i datostribe og sæt-rækker (grøn = færdig ét sted, ufærdig et andet). #64 afgør kun valgt dag (flade, ingen ✓); farverne er uafgjort og ændrer appens visuelle sprog. **Ejer: ens farvesprog bygges.**
- **I2 LOGIC-006:** Progress' "top set" er efter #14/#47 sættet med færrest reps. Review9 foreslår periodens bedste e1RM-sæt. Ændrer en ejerbeslutning. **Ejer: #14 står; kun etiketten tydeliggøres.**
- **I3 DS-012:** DESIGN.md's "fortryd frem for bekræft" mod #66 (Delete exercise kræver bekræftelse). Undo overalt ophæver #66. **Ejer: fortryd overalt; overflow-placeringen fra #66 står.**

## Ikke afgjort

- **UI-007** `[UMÅLT]`: afkortning af vægtsuffiks i øvelseskortet kræver måling på telefon eller golden ved 1,3×.
- **UX-046:** agenten stikprøvede 7 af ~16 grene uden golden; dommen gælder stikprøven.
- **Dialoger kant til kant** (review9 §6 kandidat 8): `[UMÅLT]` til telefonen; B2 og C vurderer det som Robolectric-artefakt.
