# Review-evidence — program-builder

Ejet af reviewer. Builder må læse, aldrig skrive.
Alle filer lægges i `docs/screens/program-builder/`.

Orchestrator tjekker at HVER fil findes, før qa køres. Mangler én, hentes den først —
en runde der lukker med CANNOT VERIFY er ikke lukket.

## Krævet efter fase 1

| Fil | Dækker | Skal vise |
| --- | --- | --- |
| `program-builder-dag-tryk-x44-efter-fase1.png` | BLD-01, AC1 | Dagen udfoldet efter et tryk ved x=44px (titlens venstrekant) |
| `program-builder-dag-tryk-x200-efter-fase1.png` | BLD-01, AC1 | Dagen udfoldet efter et tryk ved x=200px |
| `program-builder-dag-drag-efter-fase1.png` | BLD-01, AC2 | Rækken løftet under et langt tryk i grebet (drag-elevation synlig) |
| `program-builder-dagmenu-efter-fase1.png` | BLD-02, BLD-07, AC3/AC6 | Dagmenu åben i LIGHT, med dagens navn som overskrift og med det overlappede indhold dæmpet |
| `program-builder-dagmenu-dark-efter-fase1.png` | BLD-07, AC6 | Samme i DARK |
| `program-builder-slet-dialog-efter-fase1.png` | BLD-02, AC3 | Delete Day-dialogen med dagens navn i teksten |
| `window_dump-dag-udfoldet-efter-fase1.xml` | BLD-03, BLD-04, AC4/AC5 | Ingen `NAF="true"`; ingen `content-desc` optræder to gange |
| `program-builder-autosave-status-efter-fase1.png` | BLD-06 | Status ("Saving…" eller "Saved") synlig umiddelbart efter en celleredigering |

**Tre tryk-billeder, ikke ét.** BLD-01 er et hitbox-fund: ét screenshot kan ikke skelne
"virker ved x=44" fra "virker ved x=450", og dumpet kan slet ikke — det har hele tiden
sagt `clickable="true"` på den døde zone.

## Krævet før nogen af dem tages

Al verifikation der rører data — celleredigering til BLD-06, Delete Day-dialogen til
BLD-02 — skal ske på et **andet program end "Upper/Lower Bench"** eller på en emulator.
Det program er aktivt og bruges til træning.

## Ikke krævet

- Kontrast-screenshots. AC7 verificeres med `ui-measure` mod tokens.
- Numpad-tilstanden. Se State-gaps i handoffet.

## Bemærkning til builder

**Kolonnebredder og skriftstørrelser er låst** (handoffets afsnit 1b, ejerbeslutning
2026-08-12). Ingen af ID'erne må løses ved at tage dp eller punkter fra gridet — heller
ikke BLD-05, hvor kun hitboks-inset er åben. Rækkens margin er 7dp ud af 393dp.

Derfor kræves også:

| Fil | Dækker | Skal vise |
| --- | --- | --- |
| `window_dump-dag-udfoldet-efter-fase1.xml` | AC8 | Tekstnodernes `bounds` i gridet uændrede fra handoffets afsnit 2.2 — samme kolonnebredder, samme glyfhøjder |

Er en rettelse kun mulig ved at flytte en kolonne, så stop og spørg. Lever resten af
runden uden den, og lad ID'et blive stående som åbent.
