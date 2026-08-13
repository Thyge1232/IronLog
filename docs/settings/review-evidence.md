# Settings — evidenskrav

Revieweren ejer denne fil. Builderen må læse den, aldrig skrive den.

Alle stier er relative til `docs/settings/`. En runde der lukker uden at hver fil herunder
findes, er ikke lukket.

## Hentet i runde 1 (før)

| Fil | Tilstand |
| --- | --- |
| `screenshots/settings-moerkt-foer.png` | Dark, hele skærmen |
| `screenshots/settings-lyst-foer.png` | Light, hele skærmen |
| `screenshots/settings-tema-menu-foer.png` | Dark, tema-menu åben |
| `screenshots/settings-tema-menu-lyst-foer.png` | Light, tema-menu åben |
| `screenshots/settings-rest-menu-foer.png` | Dark, rest-menu åben (alle seks valg) |
| `dump-moerkt.xml` | Dark, hele skærmen |
| `dump-lyst.xml` | Light, hele skærmen |
| `dump-tema-menu.xml` | Dark, tema-menu åben |
| `dump-rest-menu.xml` | Dark, rest-menu åben |

## Kræves efter implementering

**`dump-efter-runde1.xml`** — Dark, hele skærmen, intet åbent. Bærer AC1, AC2, AC3, AC5 og
AC7. Fire af de syv acceptkriterier kan kun afgøres i tilgængelighedstræet, ikke på et
billede, og det er derfor dumpet står først her.

**`screenshots/settings-moerkt-efter-runde1.png`** — Dark, hele skærmen. Regressionsanker
mod `settings-moerkt-foer.png`.

**`screenshots/settings-lyst-efter-runde1.png`** — Light, hele skærmen. Bærer AC4's
Light-anker og er samtidig det eneste sted S2's symptom er synligt.

**AC4 kræver ét screenshot per `ThemeMode`**, ikke ét samlet — ikonet er hele pointen og det
skal ses i hvert af de tre valg:

| Fil | Tilstand |
| --- | --- |
| `screenshots/settings-tema-system-efter-runde1.png` | Theme = System |
| `screenshots/settings-tema-light-efter-runde1.png` | Theme = Light |
| `screenshots/settings-tema-dark-efter-runde1.png` | Theme = Dark |

**AC6 kræver ét screenshot per ændret række**, taget efter et tryk i labelens midte — altså
i den flade der i dag er død. Ét billede af én række beviser ikke de andre:

| Fil | Beviser |
| --- | --- |
| `screenshots/settings-tryk-theme-efter-runde1.png` | tema-menuen åbnede af et tryk på ordet "Theme" |
| `screenshots/settings-tryk-rest-efter-runde1.png` | rest-menuen åbnede af et tryk på "Default rest" |

**Kontakten er undtaget** ved ejerens afgørelse 2026-08-13 (handoffens §5): den beholder kun
selve kontakten som trykflade. Der kræves derfor ingen `settings-tryk-duck-*.png`, og AC5
lukkes for den række på den skrevne begrundelse i koden.

## Gælder for al evidens

- **Captures hentes friske fra enheden** med `adb exec-out screencap -p`. Konverterede
  billeder tæller ikke; se `docs/START-HER.md` punkt 6.
- **Ejerens tilstand sættes tilbage** efter hver måling der ændrer den (tema, hviletid,
  kontakt), og tilbagestillingen verificeres på et frisk capture — ikke på at knappen blev
  trykket. Ved runde 1's optagelse var tilstanden Dark, 3:00, duck ON.
- **"Never"-tilstanden for backup-datoen kræves ikke.** Den kan ikke nås uden at slette
  ejerens tidsstempel. Den er lukket på token-måling i handoffens §2.
