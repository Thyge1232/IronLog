# Review-evidence — program-list

Ejet af reviewer. Builder må læse, aldrig skrive.
Alle filer lægges i `docs/screens/program-list/`.

Orchestrator tjekker at HVER fil findes, før qa køres. Mangler én, hentes den først —
en runde der lukker med CANNOT VERIFY er ikke lukket.

## Krævet efter fase 1

| Fil | Dækker | Skal vise |
| --- | --- | --- |
| `window_dump-efter-fase1.xml` | LST-01, AC1 | Nul `NAF="true"`; FAB-noden har `content-desc` eller `text` = "Create Program" |
| `program-list-default-efter-fase1.png` | LST-03, AC3 | Listen i default-tilstand med den nye Edit-affordance (chevron eller menupunkt) |
| `program-list-menu-efter-fase1.png` | LST-03, AC3 | Rækkemenuen åben, hvis Edit blev lagt i menuen. Udelades kun hvis chevron-vejen blev valgt |

## Ikke krævet

- Kontrast-screenshots. AC4 verificeres med `ui-measure` mod tokens, ikke mod pixels.
- Empty state. Den kan ikke fremkaldes på brugerens enhed uden at tømme databasen.

## Bemærkning til builder

LST-02 er ejerens beslutning og må ikke implementeres uden svar. Kommer der ingen
beslutning, skal ID'et blive stående som AFVENTER EJER i handoffet — ikke lukkes.
